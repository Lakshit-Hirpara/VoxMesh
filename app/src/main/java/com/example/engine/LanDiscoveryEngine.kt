package com.example.engine

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import com.example.data.model.DiscoveredPeer
import com.example.data.model.MeshConstants
import com.example.data.model.NetworkTelemetry
import com.example.data.model.OperatorProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.util.concurrent.ConcurrentHashMap

/**
 * Dual-engine zero-internet peer discovery:
 * 1) UDP directed subnet + global broadcast beacons (port 45454)
 * 2) Android NSD / mDNS service registration & discovery (_voxmesh._udp.)
 * Plus active RTT PING/PONG latency probes and real network telemetry.
 */
class LanDiscoveryEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager

    private var multicastLock: WifiManager.MulticastLock? = null
    private var socket: DatagramSocket? = null
    private var listenJob: Job? = null
    private var beaconJob: Job? = null
    private var pruneJob: Job? = null

    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var isStarted = false

    private val peerMap = ConcurrentHashMap<String, DiscoveredPeer>()
    private val pendingPings = ConcurrentHashMap<String, Long>()

    @Volatile
    private var currentProfile: OperatorProfile = OperatorProfile()

    @Volatile
    private var currentChannelId: Int = 1

    private val _peers = MutableStateFlow<List<DiscoveredPeer>>(emptyList())
    val peers: StateFlow<List<DiscoveredPeer>> = _peers.asStateFlow()

    private val _telemetry = MutableStateFlow(NetworkTelemetry())
    val telemetry: StateFlow<NetworkTelemetry> = _telemetry.asStateFlow()

    fun updateIdentity(profile: OperatorProfile, channelId: Int) {
        currentProfile = profile
        currentChannelId = channelId
        if (isStarted) {
            scope.launch { sendBeacon() }
        }
    }

    fun start(profile: OperatorProfile, channelId: Int) {
        currentProfile = profile
        currentChannelId = channelId
        if (isStarted) {
            refreshNetworkInfo()
            scope.launch { sendBeacon() }
            return
        }
        isStarted = true

        acquireMulticastLock()
        refreshNetworkInfo()

        listenJob = scope.launch { runUdpListener() }
        beaconJob = scope.launch {
            while (isActive) {
                refreshNetworkInfo()
                sendBeacon()
                delay(MeshConstants.BEACON_INTERVAL_MS)
            }
        }
        pruneJob = scope.launch {
            while (isActive) {
                pruneStalePeers()
                delay(2500L)
            }
        }
        startMdns()
    }

    fun triggerManualScan() {
        refreshNetworkInfo()
        scope.launch {
            sendBeacon()
            delay(250L)
            peerMap.values.forEach { pingPeer(it.ipAddress) }
            sendBeacon()
        }
    }

    fun pingPeer(ipAddress: String) {
        scope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                val pingId = "${currentProfile.nodeId}-$now"
                pendingPings[pingId] = now
                val payload = JSONObject().apply {
                    put("type", "PING")
                    put("pingId", pingId)
                    put("nodeId", currentProfile.nodeId)
                    put("ts", now)
                }.toString().toByteArray(Charsets.UTF_8)
                sendUdpBytes(payload, InetAddress.getByName(ipAddress))
            }
        }
    }

    fun recordAudioPacketStat(bytes: Int, isTx: Boolean) {
        _telemetry.update {
            if (isTx) it.copy(packetsTx = it.packetsTx + 1, bytesLanLocal = it.bytesLanLocal + bytes)
            else it.copy(packetsRx = it.packetsRx + 1, bytesLanLocal = it.bytesLanLocal + bytes)
        }
    }

    fun getBroadcastTargets(): List<String> {
        val targets = mutableSetOf<String>()
        val info = _telemetry.value
        if (info.subnetBroadcast.isNotBlank() && info.subnetBroadcast != "0.0.0.0") {
            targets.add(info.subnetBroadcast)
        }
        targets.add("255.255.255.255")
        return targets.toList()
    }

    fun stop() {
        isStarted = false
        listenJob?.cancel()
        beaconJob?.cancel()
        pruneJob?.cancel()
        stopMdns()
        runCatching { socket?.close() }
        socket = null
        releaseMulticastLock()
    }

    private suspend fun runUdpListener() {
        runCatching {
            val s = DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                bind(InetSocketAddress(MeshConstants.DISCOVERY_PORT))
            }
            socket = s
            _telemetry.update { it.copy(udpDiscoveryActive = true) }

            val buffer = ByteArray(2048)
            while (scope.isActive && !s.isClosed) {
                val packet = DatagramPacket(buffer, buffer.size)
                s.receive(packet)
                val senderIp = packet.address.hostAddress ?: continue
                if (senderIp == _telemetry.value.localIp) continue

                val text = String(packet.data, packet.offset, packet.length, Charsets.UTF_8)
                handleIncomingPacket(text, senderIp)
            }
        }.onFailure {
            _telemetry.update { it.copy(udpDiscoveryActive = false) }
        }
    }

    private fun handleIncomingPacket(jsonText: String, senderIp: String) {
        runCatching {
            val obj = JSONObject(jsonText)
            val type = obj.optString("type", "")
            val remoteId = obj.optString("nodeId", "")
            if (remoteId.isBlank() || remoteId == currentProfile.nodeId) return

            when (type) {
                "BEACON" -> {
                    val existing = peerMap[remoteId]
                    val source = when {
                        existing == null -> "UDP"
                        existing.discoverySource.contains("mDNS") -> "UDP+mDNS"
                        else -> "UDP"
                    }
                    val peer = DiscoveredPeer(
                        nodeId = remoteId,
                        callsign = obj.optString("callsign", "PEER"),
                        operatorNumber = obj.optString("operatorNumber", "VM-0000"),
                        avatarEmoji = obj.optString("avatarEmoji", "📡"),
                        role = obj.optString("role", "Operator"),
                        zone = obj.optString("zone", "LAN"),
                        ipAddress = senderIp,
                        audioPort = obj.optInt("audioPort", MeshConstants.AUDIO_PORT),
                        channelId = obj.optInt("channelId", 1),
                        batteryPct = obj.optInt("batteryPct", -1),
                        status = obj.optString("status", "STANDBY"),
                        rttMs = existing?.rttMs ?: 0,
                        discoverySource = source,
                        lastSeenMs = System.currentTimeMillis(),
                        isOnline = true,
                    )
                    peerMap[remoteId] = peer
                    publishPeers()
                    _telemetry.update {
                        it.copy(
                            packetsRx = it.packetsRx + 1,
                            bytesLanLocal = it.bytesLanLocal + jsonText.length,
                        )
                    }
                    // Measure RTT on first sight
                    if (existing == null || existing.rttMs == 0) {
                        pingPeer(senderIp)
                    }
                }

                "PING" -> {
                    val pong = JSONObject().apply {
                        put("type", "PONG")
                        put("pingId", obj.optString("pingId", ""))
                        put("nodeId", currentProfile.nodeId)
                    }.toString().toByteArray(Charsets.UTF_8)
                    scope.launch {
                        runCatching { sendUdpBytes(pong, InetAddress.getByName(senderIp)) }
                    }
                }

                "PONG" -> {
                    val pingId = obj.optString("pingId", "")
                    val sentAt = pendingPings.remove(pingId) ?: return
                    val rtt = (System.currentTimeMillis() - sentAt).toInt().coerceIn(1, 999)
                    peerMap[remoteId]?.let { existing ->
                        peerMap[remoteId] = existing.copy(rttMs = rtt, lastSeenMs = System.currentTimeMillis())
                        publishPeers()
                    }
                }
            }
        }
    }

    private fun sendBeacon() {
        val profile = currentProfile
        if (profile.nodeId.isBlank()) return
        val localIp = _telemetry.value.localIp
        if (localIp == "0.0.0.0") return

        val json = JSONObject().apply {
            put("type", "BEACON")
            put("nodeId", profile.nodeId)
            put("callsign", profile.callsign)
            put("operatorNumber", profile.operatorNumber)
            put("avatarEmoji", profile.avatarEmoji)
            put("role", profile.role)
            put("zone", profile.zone)
            put("channelId", currentChannelId)
            put("audioPort", MeshConstants.AUDIO_PORT)
            put("batteryPct", readBatteryPercent())
            put("status", profile.status)
        }.toString().toByteArray(Charsets.UTF_8)

        getBroadcastTargets().forEach { target ->
            runCatching {
                sendUdpBytes(json, InetAddress.getByName(target))
                _telemetry.update {
                    it.copy(
                        packetsTx = it.packetsTx + 1,
                        bytesLanLocal = it.bytesLanLocal + json.size,
                        lastScanMs = System.currentTimeMillis(),
                    )
                }
            }
        }
    }

    private fun sendUdpBytes(bytes: ByteArray, address: InetAddress) {
        val activeSocket = socket ?: DatagramSocket().apply { broadcast = true }
        val packet = DatagramPacket(bytes, bytes.size, address, MeshConstants.DISCOVERY_PORT)
        activeSocket.send(packet)
        if (activeSocket !== socket) activeSocket.close()
    }

    private fun pruneStalePeers() {
        val now = System.currentTimeMillis()
        var changed = false
        val iterator = peerMap.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            val age = now - entry.value.lastSeenMs
            when {
                age > MeshConstants.PEER_REMOVE_MS -> {
                    iterator.remove()
                    changed = true
                }
                age > MeshConstants.PEER_STALE_MS && entry.value.isOnline -> {
                    peerMap[entry.key] = entry.value.copy(isOnline = false, status = "STALE")
                    changed = true
                }
            }
        }
        if (changed) publishPeers()
    }

    private fun publishPeers() {
        _peers.value = peerMap.values
            .sortedWith(compareByDescending<DiscoveredPeer> { it.isOnline }.thenBy { it.callsign })
    }

    private fun refreshNetworkInfo() {
        var foundIp = "0.0.0.0"
        var foundBroadcast = "255.255.255.255"
        var isHotspot = false
        var ifaceName = ""

        runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (ni in interfaces) {
                if (!ni.isUp || ni.isLoopback) continue
                val name = ni.name.lowercase()
                val looksWireless = name.startsWith("wlan") || name.startsWith("ap") ||
                    name.startsWith("swlan") || name.startsWith("p2p") || name.startsWith("eth")
                for (ia in ni.interfaceAddresses) {
                    val addr = ia.address
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        val bcast = ia.broadcast?.hostAddress ?: deriveSubnetBroadcast(ip)
                        if (looksWireless || foundIp == "0.0.0.0") {
                            foundIp = ip
                            foundBroadcast = bcast
                            ifaceName = ni.name
                            isHotspot = name.startsWith("ap") || name.startsWith("swlan") ||
                                ip.startsWith("192.168.43.") || ip.startsWith("192.168.49.")
                            if (looksWireless) break
                        }
                    }
                }
            }
        }

        val wifiConnected = runCatching {
            val network = connectivityManager?.activeNetwork
            val caps = connectivityManager?.getNetworkCapabilities(network)
            caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }.getOrDefault(false) || (foundIp != "0.0.0.0" && !isHotspot)

        @Suppress("DEPRECATION")
        val linkSpeed = runCatching {
            wifiManager?.connectionInfo?.linkSpeed ?: 0
        }.getOrDefault(0).coerceAtLeast(0)

        val label = when {
            isHotspot -> "Local Hotspot ($ifaceName)"
            wifiConnected && foundIp != "0.0.0.0" -> "Local Wi-Fi ($ifaceName)"
            else -> "No Local Wi-Fi / Hotspot"
        }

        _telemetry.update {
            it.copy(
                isWifiConnected = wifiConnected,
                isHotspotActive = isHotspot,
                localIp = foundIp,
                subnetBroadcast = foundBroadcast,
                networkLabel = label,
                linkSpeedMbps = linkSpeed,
            )
        }
    }

    private fun deriveSubnetBroadcast(ip: String): String {
        val parts = ip.split(".")
        return if (parts.size == 4) "${parts[0]}.${parts[1]}.${parts[2]}.255" else "255.255.255.255"
    }

    private fun readBatteryPercent(): Int {
        return runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) (level * 100) / scale else -1
        }.getOrDefault(-1)
    }

    private fun startMdns() {
        val manager = nsdManager ?: return
        runCatching {
            val serviceInfo = NsdServiceInfo().apply {
                serviceName = "${MeshConstants.MDNS_SERVICE_NAME_PREFIX}${currentProfile.nodeId.take(6)}"
                serviceType = MeshConstants.MDNS_SERVICE_TYPE
                port = MeshConstants.DISCOVERY_PORT
            }
            registrationListener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) {
                    _telemetry.update { it.copy(mdnsDiscoveryActive = true) }
                }
                override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                    _telemetry.update { it.copy(mdnsDiscoveryActive = false) }
                }
                override fun onServiceUnregistered(info: NsdServiceInfo) {}
                override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
            }
            manager.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, registrationListener)

            discoveryListener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {
                    _telemetry.update { it.copy(mdnsDiscoveryActive = true) }
                }
                override fun onServiceFound(service: NsdServiceInfo) {
                    if (service.serviceType.contains("voxmesh") &&
                        !service.serviceName.endsWith(currentProfile.nodeId.take(6))
                    ) {
                        runCatching {
                            @Suppress("DEPRECATION")
                            manager.resolveService(service, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                                override fun onServiceResolved(info: NsdServiceInfo) {
                                    val ip = info.host?.hostAddress ?: return
                                    if (ip == _telemetry.value.localIp) return
                                    // Trigger immediate UDP handshake to pull full operator profile
                                    pingPeer(ip)
                                    scope.launch {
                                        runCatching {
                                            val beacon = JSONObject().apply {
                                                put("type", "BEACON")
                                                put("nodeId", currentProfile.nodeId)
                                                put("callsign", currentProfile.callsign)
                                                put("operatorNumber", currentProfile.operatorNumber)
                                                put("avatarEmoji", currentProfile.avatarEmoji)
                                                put("role", currentProfile.role)
                                                put("zone", currentProfile.zone)
                                                put("channelId", currentChannelId)
                                                put("audioPort", MeshConstants.AUDIO_PORT)
                                                put("batteryPct", readBatteryPercent())
                                                put("status", currentProfile.status)
                                            }.toString().toByteArray(Charsets.UTF_8)
                                            sendUdpBytes(beacon, InetAddress.getByName(ip))
                                        }
                                    }
                                }
                            })
                        }
                    }
                }
                override fun onServiceLost(service: NsdServiceInfo) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            }
            manager.discoverServices(
                MeshConstants.MDNS_SERVICE_TYPE,
                NsdManager.PROTOCOL_DNS_SD,
                discoveryListener,
            )
        }
    }

    private fun stopMdns() {
        val manager = nsdManager ?: return
        runCatching { registrationListener?.let { manager.unregisterService(it) } }
        runCatching { discoveryListener?.let { manager.stopServiceDiscovery(it) } }
        registrationListener = null
        discoveryListener = null
    }

    private fun acquireMulticastLock() {
        runCatching {
            val lock = wifiManager?.createMulticastLock("VoxMeshMulticastLock")?.apply {
                setReferenceCounted(false)
                acquire()
            }
            multicastLock = lock
        }
    }

    private fun releaseMulticastLock() {
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
    }
}
