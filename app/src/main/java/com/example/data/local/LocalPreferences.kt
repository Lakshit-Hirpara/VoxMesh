package com.example.data.local

import android.content.Context
import com.example.data.model.AudioSettings
import com.example.data.model.MeshCrypto
import com.example.data.model.OperatorProfile
import java.util.UUID
import kotlin.random.Random

class LocalPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("voxmesh_prefs", Context.MODE_PRIVATE)

    fun getOperatorProfile(): OperatorProfile {
        var nodeId = prefs.getString(KEY_NODE_ID, null)
        if (nodeId.isNullOrBlank()) {
            nodeId = UUID.randomUUID().toString().take(12)
            prefs.edit().putString(KEY_NODE_ID, nodeId).apply()
        }
        var number = prefs.getString(KEY_OPERATOR_NUMBER, null)
        if (number.isNullOrBlank()) {
            number = "VM-${Random.nextInt(1000, 9999)}"
            prefs.edit().putString(KEY_OPERATOR_NUMBER, number).apply()
        }
        return OperatorProfile(
            nodeId = nodeId,
            callsign = prefs.getString(KEY_CALLSIGN, "UNIT-${number.takeLast(2)}") ?: "UNIT-01",
            operatorNumber = number,
            avatarEmoji = prefs.getString(KEY_AVATAR_EMOJI, "👷") ?: "👷",
            role = prefs.getString(KEY_ROLE, "Field Engineer") ?: "Field Engineer",
            zone = prefs.getString(KEY_ZONE, "Assembly Line A") ?: "Assembly Line A",
            status = prefs.getString(KEY_STATUS, "STANDBY") ?: "STANDBY",
            isOnboarded = prefs.getBoolean(KEY_ONBOARDED, false),
        )
    }

    fun saveOperatorProfile(profile: OperatorProfile) {
        prefs.edit()
            .putString(KEY_NODE_ID, profile.nodeId)
            .putString(KEY_CALLSIGN, profile.callsign.trim().ifBlank { "UNIT-01" })
            .putString(KEY_OPERATOR_NUMBER, profile.operatorNumber)
            .putString(KEY_AVATAR_EMOJI, profile.avatarEmoji)
            .putString(KEY_ROLE, profile.role)
            .putString(KEY_ZONE, profile.zone.trim().ifBlank { "Sector A" })
            .putString(KEY_STATUS, profile.status)
            .putBoolean(KEY_ONBOARDED, profile.isOnboarded)
            .apply()
    }

    fun getAudioSettings(): AudioSettings {
        return AudioSettings(
            voxEnabled = prefs.getBoolean(KEY_VOX_ENABLED, false),
            voxThresholdDb = prefs.getFloat(KEY_VOX_THRESHOLD, -28f),
            noiseGateEnabled = prefs.getBoolean(KEY_NOISE_GATE, true),
            rogerBeepEnabled = prefs.getBoolean(KEY_ROGER_BEEP, true),
            latchModeEnabled = prefs.getBoolean(KEY_LATCH_MODE, false),
            volumeKeyPttEnabled = prefs.getBoolean(KEY_VOL_PTT, true),
            speakerphoneEnabled = prefs.getBoolean(KEY_SPEAKERPHONE, true),
            micGain = prefs.getFloat(KEY_MIC_GAIN, 1.25f),
        )
    }

    fun saveAudioSettings(settings: AudioSettings) {
        prefs.edit()
            .putBoolean(KEY_VOX_ENABLED, settings.voxEnabled)
            .putFloat(KEY_VOX_THRESHOLD, settings.voxThresholdDb)
            .putBoolean(KEY_NOISE_GATE, settings.noiseGateEnabled)
            .putBoolean(KEY_ROGER_BEEP, settings.rogerBeepEnabled)
            .putBoolean(KEY_LATCH_MODE, settings.latchModeEnabled)
            .putBoolean(KEY_VOL_PTT, settings.volumeKeyPttEnabled)
            .putBoolean(KEY_SPEAKERPHONE, settings.speakerphoneEnabled)
            .putFloat(KEY_MIC_GAIN, settings.micGain)
            .apply()
    }

    fun getActiveChannelId(): Int = prefs.getInt(KEY_ACTIVE_CHANNEL, 1)

    fun setActiveChannelId(channelId: Int) {
        prefs.edit().putInt(KEY_ACTIVE_CHANNEL, channelId).apply()
    }

    fun isPinEnabled(): Boolean = !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank()

    fun setPin(pin: String) {
        if (pin.isBlank()) {
            prefs.edit().remove(KEY_PIN_HASH).apply()
        } else {
            prefs.edit().putString(KEY_PIN_HASH, MeshCrypto.hashPin(pin)).apply()
        }
    }

    fun verifyPin(pin: String): Boolean {
        val stored = prefs.getString(KEY_PIN_HASH, null) ?: return true
        return stored == MeshCrypto.hashPin(pin)
    }

    companion object {
        private const val KEY_NODE_ID = "node_id"
        private const val KEY_CALLSIGN = "callsign"
        private const val KEY_OPERATOR_NUMBER = "operator_number"
        private const val KEY_AVATAR_EMOJI = "avatar_emoji"
        private const val KEY_ROLE = "role"
        private const val KEY_ZONE = "zone"
        private const val KEY_STATUS = "status"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_VOX_ENABLED = "vox_enabled"
        private const val KEY_VOX_THRESHOLD = "vox_threshold"
        private const val KEY_NOISE_GATE = "noise_gate"
        private const val KEY_ROGER_BEEP = "roger_beep"
        private const val KEY_LATCH_MODE = "latch_mode"
        private const val KEY_VOL_PTT = "vol_ptt"
        private const val KEY_SPEAKERPHONE = "speakerphone"
        private const val KEY_MIC_GAIN = "mic_gain"
        private const val KEY_ACTIVE_CHANNEL = "active_channel"
        private const val KEY_PIN_HASH = "pin_hash"
    }
}
