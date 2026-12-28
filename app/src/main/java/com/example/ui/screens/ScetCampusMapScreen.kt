package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CampusMission
import com.example.data.model.DiscoveredPeer
import com.example.data.model.NetworkTelemetry
import com.example.data.model.OperatorProfile
import com.example.data.model.ScetBuilding
import com.example.data.model.ScetCampusData
import com.example.ui.components.BrutalBadge
import com.example.ui.components.BrutalCard
import com.example.ui.components.BrutalPillButton
import com.example.ui.theme.ClayMapGround
import com.example.ui.theme.ClayMapPark
import com.example.ui.theme.ClayMapRoad
import com.example.ui.theme.InkBlack
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SoftCream
import com.example.ui.theme.SunbeamYellow
import com.example.ui.theme.VoltLime
import com.example.ui.theme.VoltLimeDeep
import com.example.ui.theme.VoltLimeSoft
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class ScreenPoint(val x: Float, val y: Float, val depth: Float)

/**
 * Interactive 3D Isometric Clay Campus Map of SCET Surat (Sarvajanik College of Engineering & Technology)
 * inspired directly by Screenshot 1 (Rift Flora — Tianyi Ye) + Screenshot 2 Neo-Brutalist polish.
 */
@Composable
fun ScetCampusMapScreen(
    profile: OperatorProfile,
    peers: List<DiscoveredPeer>,
    telemetry: NetworkTelemetry,
    currentBuildingId: String,
    selectedBuildingId: String?,
    routeTargetId: String?,
    missions: List<CampusMission>,
    onSelectBuilding: (String?) -> Unit,
    onNavigateToBuilding: (String) -> Unit,
    onClearRoute: () -> Unit,
    onCheckInBuilding: (ScetBuilding) -> Unit,
    onTuneChannelAndTalk: (Int) -> Unit,
    onDirectPttPeer: (DiscoveredPeer) -> Unit,
) {
    var yawDeg by remember { mutableFloatStateOf(-36f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(-32f) }
    var autoOrbit by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var sheetExpanded by remember { mutableStateOf(true) }

    // Smooth optional 3D turntable orbit
    LaunchedEffect(autoOrbit) {
        while (autoOrbit) {
            yawDeg = (yawDeg + 0.55f) % 360f
            delay(16L)
        }
    }

    val routePath = remember(currentBuildingId, routeTargetId) {
        if (routeTargetId != null) ScetCampusData.findShortestPath(currentBuildingId, routeTargetId)
        else emptyList()
    }
    val walkMeters = remember(routePath) { ScetCampusData.estimateWalkMeters(routePath) }
    val selectedBuilding = remember(selectedBuildingId) {
        selectedBuildingId?.let { ScetCampusData.byId(it) }
    }
    val currentBuilding = remember(currentBuildingId) {
        ScetCampusData.byId(currentBuildingId) ?: ScetCampusData.buildings.first()
    }

    val infinite = rememberInfiniteTransition(label = "campus_anim")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Restart),
        label = "beacon_pulse",
    )
    val dashOffset by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 40f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
        label = "route_dash",
    )

    val completedCount = missions.count { it.isCompleted }
    val progressRatio = if (missions.isEmpty()) 0f else completedCount.toFloat() / missions.size

    // Cache projected building centers for accurate tap hit-testing
    val projectedCenters = remember { mutableMapOf<String, Offset>() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ClayMapGround),
    ) {
        // FULL-BLEED 3D ISOMETRIC CLAY MAP CANVAS
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, rotation ->
                        autoOrbit = false
                        panX = (panX + pan.x).coerceIn(-360f, 360f)
                        panY = (panY + pan.y).coerceIn(-360f, 360f)
                        zoom = (zoom * gestureZoom).coerceIn(0.65f, 2.2f)
                        yawDeg = (yawDeg + rotation * 0.6f) % 360f
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { tapOffset ->
                        val hit = projectedCenters.entries
                            .minByOrNull { hypot(it.value.x - tapOffset.x, it.value.y - tapOffset.y) }
                        if (hit != null && hypot(hit.value.x - tapOffset.x, hit.value.y - tapOffset.y) < 95f) {
                            onSelectBuilding(hit.key)
                            sheetExpanded = true
                        }
                    }
                },
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f + panX
            val cy = h * 0.36f + panY
            val scale = (minOf(w, h) / 235f) * zoom
            val yawRad = Math.toRadians(yawDeg.toDouble())
            val cosY = cos(yawRad).toFloat()
            val sinY = sin(yawRad).toFloat()
            val tilt = 0.56f // Apple/architectural clay isometric angle

            fun project(wx: Float, wy: Float, wz: Float = 0f): ScreenPoint {
                val rx = wx * cosY - wy * sinY
                val ry = wx * sinY + wy * cosY
                val sx = cx + rx * scale
                val sy = cy + ry * scale * tilt - wz * scale * 0.85f
                return ScreenPoint(sx, sy, ry)
            }

            // Soft architectural radial glow background
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFF3F6F8), ClayMapGround, Color(0xFFD5DCE2)),
                    center = Offset(cx, cy),
                    radius = maxOf(w, h) * 0.85f,
                )
            )

            // Campus base slab (floating 3D diorama platform!)
            val slabHalfX = 112f
            val slabHalfY = 104f
            val slabDepth = 10f
            val s0 = project(-slabHalfX, -slabHalfY, 0f)
            val s1 = project(slabHalfX, -slabHalfY, 0f)
            val s2 = project(slabHalfX, slabHalfY, 0f)
            val s3 = project(-slabHalfX, slabHalfY, 0f)
            val b1 = project(slabHalfX, -slabHalfY, -slabDepth)
            val b2 = project(slabHalfX, slabHalfY, -slabDepth)
            val b3 = project(-slabHalfX, slabHalfY, -slabDepth)

            val topSlab = Path().apply {
                moveTo(s0.x, s0.y); lineTo(s1.x, s1.y); lineTo(s2.x, s2.y); lineTo(s3.x, s3.y); close()
            }
            drawPath(topSlab, color = Color(0xFFECEFF2))
            drawPath(topSlab, color = Color(0xFFC6CFD7), style = Stroke(width = 1.4.dp.toPx()))

            // Visible slab skirt sides
            val frontLeft = Path().apply {
                moveTo(s3.x, s3.y); lineTo(s2.x, s2.y); lineTo(b2.x, b2.y); lineTo(b3.x, b3.y); close()
            }
            val frontRight = Path().apply {
                moveTo(s2.x, s2.y); lineTo(s1.x, s1.y); lineTo(b1.x, b1.y); lineTo(b2.x, b2.y); close()
            }
            drawPath(frontLeft, color = Color(0xFFCBD2DA))
            drawPath(frontRight, color = Color(0xFFB5BFC9))

            // Main road: Dr. R.K. Desai Marg (Athwalines) along south edge
            val r0 = project(-112f, 62f, 0.2f)
            val r1 = project(112f, 62f, 0.2f)
            val r2 = project(112f, 74f, 0.2f)
            val r3 = project(-112f, 74f, 0.2f)
            val roadPath = Path().apply {
                moveTo(r0.x, r0.y); lineTo(r1.x, r1.y); lineTo(r2.x, r2.y); lineTo(r3.x, r3.y); close()
            }
            drawPath(roadPath, color = ClayMapRoad)
            // Center road dashed stripe
            drawLine(
                color = PureWhite.copy(alpha = 0.85f),
                start = Offset((r0.x + r3.x) / 2f, (r0.y + r3.y) / 2f),
                end = Offset((r1.x + r2.x) / 2f, (r1.y + r2.y) / 2f),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f)),
            )

            // Subtle walkway grid lines between connected SCET buildings
            val drawnEdges = mutableSetOf<String>()
            ScetCampusData.buildings.forEach { b ->
                b.neighborIds.forEach { nid ->
                    val edgeKey = listOf(b.id, nid).sorted().joinToString("-")
                    if (drawnEdges.add(edgeKey)) {
                        val n = ScetCampusData.byId(nid) ?: return@forEach
                        val pA = project(b.x, b.y, 0.4f)
                        val pB = project(n.x, n.y, 0.4f)
                        drawLine(
                            color = Color(0xFFD5DCE3),
                            start = Offset(pA.x, pA.y),
                            end = Offset(pB.x, pB.y),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            // Depth-sorted 3D extruded buildings (Painter's algorithm)
            val sortedBuildings = ScetCampusData.buildings.sortedBy { b ->
                project(b.x, b.y, 0f).depth
            }

            projectedCenters.clear()

            sortedBuildings.forEach { b ->
                val isSelected = b.id == selectedBuildingId
                val isCurrent = b.id == currentBuildingId
                val isTarget = b.id == routeTargetId
                val hw = b.width / 2f
                val hd = b.depth / 2f

                // Footprint corners
                val baseCorners = listOf(
                    project(b.x - hw, b.y - hd, 0f),
                    project(b.x + hw, b.y - hd, 0f),
                    project(b.x + hw, b.y + hd, 0f),
                    project(b.x - hw, b.y + hd, 0f),
                )
                val topCorners = listOf(
                    project(b.x - hw, b.y - hd, b.height),
                    project(b.x + hw, b.y - hd, b.height),
                    project(b.x + hw, b.y + hd, b.height),
                    project(b.x - hw, b.y + hd, b.height),
                )

                val centerTop = project(b.x, b.y, b.height)
                projectedCenters[b.id] = Offset(centerTop.x, centerTop.y)

                // Soft architectural drop shadow on ground plane
                val sh = b.height * 0.35f
                val shPath = Path().apply {
                    val sC = listOf(
                        project(b.x - hw + sh * 0.5f, b.y - hd + sh * 0.25f, 0.2f),
                        project(b.x + hw + sh * 0.7f, b.y - hd + sh * 0.25f, 0.2f),
                        project(b.x + hw + sh * 0.7f, b.y + hd + sh * 0.3f, 0.2f),
                        project(b.x - hw + sh * 0.5f, b.y + hd + sh * 0.3f, 0.2f),
                    )
                    moveTo(sC[0].x, sC[0].y); lineTo(sC[1].x, sC[1].y); lineTo(sC[2].x, sC[2].y); lineTo(sC[3].x, sC[3].y); close()
                }
                drawPath(shPath, color = Color(0xFF8B98A6).copy(alpha = 0.22f))

                when (b.shape) {
                    com.example.data.model.BuildingShape.PARK -> {
                        val turf = Path().apply {
                            moveTo(topCorners[0].x, topCorners[0].y); lineTo(topCorners[1].x, topCorners[1].y)
                            lineTo(topCorners[2].x, topCorners[2].y); lineTo(topCorners[3].x, topCorners[3].y); close()
                        }
                        drawPath(turf, color = ClayMapPark)
                        drawPath(turf, color = Color(0xFF8FB884), style = Stroke(1.2.dp.toPx()))
                        // Tiny clay park trees
                        listOf(-14f to -4f, -2f to 4f, 12f to -3f, 6f to 6f).forEach { (tx, ty) ->
                            val tp = project(b.x + tx, b.y + ty, 6f)
                            drawCircle(Color(0xFF79AD6C), radius = 5.5f * scale * 0.5f + 3f, center = Offset(tp.x, tp.y))
                            drawCircle(Color(0xFFA6D496), radius = 3.2f * scale * 0.5f + 1.5f, center = Offset(tp.x - 1.5f, tp.y - 1.5f))
                        }
                    }

                    com.example.data.model.BuildingShape.COURT -> {
                        val court = Path().apply {
                            moveTo(topCorners[0].x, topCorners[0].y); lineTo(topCorners[1].x, topCorners[1].y)
                            lineTo(topCorners[2].x, topCorners[2].y); lineTo(topCorners[3].x, topCorners[3].y); close()
                        }
                        drawPath(court, color = Color(0xFFD0E3CC))
                        drawPath(court, color = Color(0xFF8FB884), style = Stroke(1.4.dp.toPx()))
                        val midL = project(b.x - hw + 2f, b.y, 2.2f)
                        val midR = project(b.x + hw - 2f, b.y, 2.2f)
                        drawLine(PureWhite, Offset(midL.x, midL.y), Offset(midR.x, midR.y), 1.5.dp.toPx())
                    }

                    else -> {
                        // Draw only front-facing side walls sorted back-to-front
                        data class Wall(val i: Int, val j: Int, val avgDepth: Float, val shade: Color)
                        val walls = listOf(
                            Wall(0, 1, (baseCorners[0].depth + baseCorners[1].depth) / 2f, Color(0xFFD7DEE5)),
                            Wall(1, 2, (baseCorners[1].depth + baseCorners[2].depth) / 2f, Color(0xFFC2CCD6)),
                            Wall(2, 3, (baseCorners[2].depth + baseCorners[3].depth) / 2f, Color(0xFFCFD6DF)),
                            Wall(3, 0, (baseCorners[3].depth + baseCorners[0].depth) / 2f, Color(0xFFE0E5EB)),
                        ).sortedBy { it.avgDepth }

                        val wallBorder = when {
                            isSelected || isTarget -> InkBlack
                            isCurrent -> VoltLimeDeep
                            else -> Color(0xFF9EA9B5).copy(alpha = 0.55f)
                        }
                        walls.forEach { wInfo ->
                            val wp = Path().apply {
                                moveTo(baseCorners[wInfo.i].x, baseCorners[wInfo.i].y)
                                lineTo(baseCorners[wInfo.j].x, baseCorners[wInfo.j].y)
                                lineTo(topCorners[wInfo.j].x, topCorners[wInfo.j].y)
                                lineTo(topCorners[wInfo.i].x, topCorners[wInfo.i].y)
                                close()
                            }
                            val tintedWall = when {
                                isTarget -> wInfo.shade.copy(red = (wInfo.shade.red * 0.9f + 0.08f).coerceAtMost(1f))
                                isSelected -> wInfo.shade.copy(blue = (wInfo.shade.blue * 0.9f + 0.06f).coerceAtMost(1f))
                                else -> wInfo.shade
                            }
                            drawPath(wp, color = tintedWall)
                            drawPath(wp, color = wallBorder, style = Stroke(if (isSelected || isTarget) 1.5.dp.toPx() else 0.7.dp.toPx()))
                        }

                        // Rooftop sunlit plane
                        val roofColor = when {
                            isCurrent -> VoltLimeSoft
                            isTarget -> VoltLime
                            isSelected -> SunbeamYellow
                            b.id == "tifac" -> Color(0xFFF3FBE0)
                            else -> PureWhite
                        }
                        val roofPath = Path().apply {
                            moveTo(topCorners[0].x, topCorners[0].y); lineTo(topCorners[1].x, topCorners[1].y)
                            lineTo(topCorners[2].x, topCorners[2].y); lineTo(topCorners[3].x, topCorners[3].y); close()
                        }
                        drawPath(roofPath, color = roofColor)
                        drawPath(
                            roofPath,
                            color = if (isSelected || isTarget || isCurrent) InkBlack else Color(0xFFAAB5C0),
                            style = Stroke(if (isSelected || isTarget) 2.dp.toPx() else 0.9.dp.toPx()),
                        )

                        // Sculpted SCET Dome Hemisphere on top of the Dome landmark!
                        if (b.shape == com.example.data.model.BuildingShape.DOME) {
                            val domeR = (b.width * 0.44f) * scale
                            val domeCenter = project(b.x, b.y, b.height + 2f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(PureWhite, Color(0xFFD5DEE5), Color(0xFFAEB9C5)),
                                    center = Offset(domeCenter.x - domeR * 0.25f, domeCenter.y - domeR * 0.35f),
                                    radius = domeR * 1.15f,
                                ),
                                radius = domeR,
                                center = Offset(domeCenter.x, domeCenter.y - domeR * 0.18f),
                            )
                            drawCircle(
                                color = if (isSelected || isTarget) InkBlack else Color(0xFF8C9AA8),
                                radius = domeR,
                                center = Offset(domeCenter.x, domeCenter.y - domeR * 0.18f),
                                style = Stroke(if (isSelected || isTarget) 2.dp.toPx() else 1.dp.toPx()),
                            )
                        } else if (b.floors >= 2) {
                            // Subtle architectural rooftop skylight accent
                            val sk = listOf(
                                project(b.x - hw * 0.45f, b.y - hd * 0.35f, b.height + 0.3f),
                                project(b.x + hw * 0.45f, b.y - hd * 0.35f, b.height + 0.3f),
                                project(b.x + hw * 0.45f, b.y + hd * 0.35f, b.height + 0.3f),
                                project(b.x - hw * 0.45f, b.y + hd * 0.35f, b.height + 0.3f),
                            )
                            val skPath = Path().apply {
                                moveTo(sk[0].x, sk[0].y); lineTo(sk[1].x, sk[1].y); lineTo(sk[2].x, sk[2].y); lineTo(sk[3].x, sk[3].y); close()
                            }
                            drawPath(skPath, color = if (isSelected || isTarget) InkBlack.copy(alpha = 0.08f) else Color(0xFFEDF1F5))
                        }
                    }
                }
            }

            // GLOWING ELECTRIC-LIME NAVIGATION ROUTE (Screenshot 1 signature!)
            if (routePath.size >= 2) {
                val navPath = Path().apply {
                    routePath.forEachIndexed { idx, node ->
                        val p = project(node.x, node.y, node.height + 3f)
                        if (idx == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
                    }
                }
                // Soft glow backing
                drawPath(
                    path = navPath,
                    color = VoltLime.copy(alpha = 0.45f),
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round),
                )
                // Crisp dark ink dashed spine
                drawPath(
                    path = navPath,
                    color = InkBlack,
                    style = Stroke(
                        width = 4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), dashOffset),
                    ),
                )
                // Vibrant electric lime dashed top stroke
                drawPath(
                    path = navPath,
                    color = VoltLime,
                    style = Stroke(
                        width = 2.6.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), dashOffset),
                    ),
                )
                // Waypoint dots along route
                routePath.forEach { node ->
                    val p = project(node.x, node.y, node.height + 3f)
                    drawCircle(InkBlack, radius = 6.dp.toPx(), center = Offset(p.x, p.y))
                    drawCircle(VoltLime, radius = 4.dp.toPx(), center = Offset(p.x, p.y))
                }
            }

            // Pulsing beacon ring over current user building & target destination
            listOf(currentBuildingId to VoltLime, routeTargetId to SunbeamYellow).forEach { (id, color) ->
                val b = id?.let { ScetCampusData.byId(it) } ?: return@forEach
                val p = project(b.x, b.y, b.height + 5f)
                drawCircle(
                    color = color.copy(alpha = (1f - pulse) * 0.65f),
                    radius = (10f + pulse * 26f).dp.toPx(),
                    center = Offset(p.x, p.y),
                    style = Stroke(width = 2.dp.toPx()),
                )
                drawCircle(InkBlack, radius = 9.dp.toPx(), center = Offset(p.x, p.y))
                drawCircle(color, radius = 6.5.dp.toPx(), center = Offset(p.x, p.y))
            }
        }

        // FLOATING BUILDING LABEL CHIPS & LIVE PEER AVATARS (over 3D roofs)
        ScetCampusData.buildings.forEach { b ->
            val p = projectedCenters[b.id]
            val peersHere = peers.filter { it.isOnline && ScetCampusData.findByZoneText(it.zone)?.id == b.id }
            val isImportant = b.id == selectedBuildingId || b.id == routeTargetId || b.id == currentBuildingId || b.id == "tifac" || b.id == "dome" || peersHere.isNotEmpty()
            if (p != null && isImportant) {
                val density = androidx.compose.ui.platform.LocalDensity.current
                val xDp = with(density) { p.x.toDp() }
                val yDp = with(density) { p.y.toDp() }
                Box(
                    modifier = Modifier
                        .padding(start = (xDp - 44.dp).coerceAtLeast(0.dp), top = (yDp - 44.dp).coerceAtLeast(0.dp))
                        .clickable {
                            onSelectBuilding(b.id)
                            sheetExpanded = true
                        },
                ) {
                    val chipBg = when {
                        b.id == routeTargetId -> VoltLime
                        b.id == currentBuildingId -> InkBlack
                        b.id == selectedBuildingId -> SunbeamYellow
                        else -> PureWhite.copy(alpha = 0.94f)
                    }
                    val chipFg = if (b.id == currentBuildingId) VoltLime else InkBlack
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(chipBg)
                            .border(1.2.dp, InkBlack, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        if (peersHere.isNotEmpty()) {
                            Text(peersHere.first().avatarEmoji, fontSize = 11.sp)
                            Spacer(Modifier.width(3.dp))
                        }
                        Text(
                            text = b.shortName,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = chipFg,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // TOP HEADER OVERLAY (clean frosted Apple-style capsules!)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrutalCard(
                    backgroundColor = PureWhite.copy(alpha = 0.96f),
                    cornerRadius = 50.dp,
                    shadowOffset = 2.dp,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (telemetry.isLanReady) VoltLime else SignalCoral)
                                .border(1.dp, InkBlack, CircleShape),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "SCET Surat · 3D",
                                style = MaterialTheme.typography.labelLarge,
                                color = InkBlack,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Athwalines · ${peers.count { it.isOnline }} mesh peers",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                            )
                        }
                    }
                }

                BrutalBadge(
                    label = if (routePath.size >= 2) "$walkMeters m" else "OFFLINE",
                    backgroundColor = if (routePath.size >= 2) VoltLime else SunbeamYellow,
                    dotColor = if (routePath.size >= 2) InkBlack else null,
                )
            }

            AnimatedVisibility(visible = showSearchBar) {
                BrutalCard(
                    backgroundColor = PureWhite,
                    cornerRadius = 18.dp,
                    shadowOffset = 2.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search SCET Dome, TIFAC, Library...") },
                            singleLine = true,
                            trailingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            searchQuery = ""
                                            showSearchBar = false
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close search")
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        val matches = ScetCampusData.buildings.filter {
                            searchQuery.isBlank() || it.fullName.contains(searchQuery, true) || it.shortName.contains(searchQuery, true)
                        }.take(4)
                        Spacer(Modifier.height(6.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(matches) { b ->
                                BrutalBadge(
                                    label = b.shortName,
                                    backgroundColor = VoltLimeSoft,
                                    modifier = Modifier.clickable {
                                        onSelectBuilding(b.id)
                                        onNavigateToBuilding(b.id)
                                        showSearchBar = false
                                        searchQuery = ""
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // FLOATING RIGHT-SIDE 3D MAP TOOL STACK (Screenshot 1 signature!)
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp, bottom = 120.dp),
        ) {
            MapToolCircle(icon = Icons.Rounded.Search, desc = "Search") {
                showSearchBar = !showSearchBar
            }
            MapToolCircle(
                icon = Icons.Rounded.ViewInAr,
                desc = "Auto-orbit 3D",
                active = autoOrbit,
            ) {
                autoOrbit = !autoOrbit
            }
            MapToolCircle(icon = Icons.Rounded.RotateRight, desc = "Rotate 45°") {
                autoOrbit = false
                yawDeg = (yawDeg + 45f) % 360f
            }
            MapToolCircle(icon = Icons.Rounded.Add, desc = "Zoom in") {
                zoom = (zoom + 0.2f).coerceAtMost(2.2f)
            }
            MapToolCircle(icon = Icons.Rounded.Remove, desc = "Zoom out") {
                zoom = (zoom - 0.2f).coerceAtLeast(0.65f)
            }
            MapToolCircle(icon = Icons.Rounded.MyLocation, desc = "Recenter") {
                autoOrbit = false
                panX = 0f; panY = -32f; zoom = 1.0f; yawDeg = -36f
            }
        }

        // APPLE-STYLE ROUNDED WHITE BOTTOM SHEET (Screenshot 1 Mission & Building Detail!)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 620.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            BrutalCard(
                backgroundColor = PureWhite,
                cornerRadius = 28.dp,
                shadowOffset = 3.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    // Drag handle
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(42.dp)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFD0D5DD))
                            .clickable { sheetExpanded = !sheetExpanded },
                    )
                    Spacer(Modifier.height(10.dp))

                    AnimatedContent(
                        targetState = selectedBuilding,
                        transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                        label = "sheet_content",
                    ) { b ->
                        if (b != null) {
                            // SELECTED BUILDING DETAIL (Screenshot 1 panel 3!)
                            BuildingDetailSheet(
                                building = b,
                                isCurrent = b.id == currentBuildingId,
                                isRouted = b.id == routeTargetId,
                                walkMeters = walkMeters,
                                peersHere = peers.filter { it.isOnline && ScetCampusData.findByZoneText(it.zone)?.id == b.id },
                                onBack = { onSelectBuilding(null) },
                                onNavigate = { onNavigateToBuilding(b.id) },
                                onClearRoute = onClearRoute,
                                onCheckIn = { onCheckInBuilding(b) },
                                onTuneAndTalk = { onTuneChannelAndTalk(b.recommendedChannelId) },
                                onDirectPttPeer = onDirectPttPeer,
                            )
                        } else {
                            // CAMPUS MISSIONS OVERVIEW (Screenshot 1 panel 2!)
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = "Campus Mission",
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = InkBlack,
                                        )
                                        Text(
                                            text = "You are at ${currentBuilding.shortName} · Tap any 3D block",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted,
                                        )
                                    }
                                    BrutalBadge(
                                        label = "$completedCount/${missions.size} DONE",
                                        backgroundColor = if (completedCount == missions.size) VoltLime else SunbeamYellow,
                                    )
                                }

                                // Electric Lime Progress Bar (straight from Screenshot 1!)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(SoftCream)
                                        .border(1.2.dp, InkBlack, RoundedCornerShape(50)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progressRatio.coerceAtLeast(0.06f))
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(VoltLime),
                                    )
                                }

                                if (sheetExpanded) {
                                    LazyColumn(
                                        modifier = Modifier.height(152.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        contentPadding = PaddingValues(vertical = 2.dp),
                                    ) {
                                        items(missions, key = { it.id }) { m ->
                                            val b = ScetCampusData.byId(m.buildingId)
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (m.isCompleted) VoltLimeSoft else SoftCream)
                                                    .border(1.dp, if (m.isCompleted) VoltLimeDeep else Color(0xFFDADDE3), RoundedCornerShape(14.dp))
                                                    .clickable {
                                                        onSelectBuilding(m.buildingId)
                                                        onNavigateToBuilding(m.buildingId)
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (m.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.Explore,
                                                    contentDescription = null,
                                                    tint = if (m.isCompleted) VoltLimeDeep else InkBlack,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = m.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = InkBlack,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = "${m.category} · ${b?.shortName ?: "SCET"}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = InkMuted,
                                                    )
                                                }
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(if (m.isCompleted) VoltLime else PureWhite)
                                                        .border(1.dp, InkBlack, CircleShape),
                                                ) {
                                                    Icon(
                                                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                                        contentDescription = "Navigate",
                                                        tint = InkBlack,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuildingDetailSheet(
    building: ScetBuilding,
    isCurrent: Boolean,
    isRouted: Boolean,
    walkMeters: Int,
    peersHere: List<DiscoveredPeer>,
    onBack: () -> Unit,
    onNavigate: () -> Unit,
    onClearRoute: () -> Unit,
    onCheckIn: () -> Unit,
    onTuneAndTalk: () -> Unit,
    onDirectPttPeer: (DiscoveredPeer) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SoftCream)
                    .border(1.2.dp, InkBlack, CircleShape)
                    .clickable(onClick = onBack),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = InkBlack, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = building.fullName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${building.category} · ${if (building.floors > 0) "${building.floors} floors" else "Open ground"} · CH-0${building.recommendedChannelId}",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                )
            }
            if (isRouted && walkMeters > 0) {
                BrutalBadge(label = "$walkMeters m", backgroundColor = VoltLime)
            }
        }

        Text(
            text = building.description,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(building.highlights) { tag ->
                BrutalBadge(label = tag, backgroundColor = SoftCream)
            }
        }

        if (peersHere.isNotEmpty()) {
            HorizontalDivider(color = Color(0xFFE5E7EB))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(peersHere, key = { it.nodeId }) { peer ->
                    BrutalBadge(
                        label = "${peer.avatarEmoji} ${peer.callsign} · PTT",
                        backgroundColor = VoltLimeSoft,
                        modifier = Modifier.clickable { onDirectPttPeer(peer) },
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BrutalPillButton(
                backgroundColor = if (isCurrent) VoltLime else SunbeamYellow,
                shadowOffset = 2.dp,
                onClick = if (isRouted) onCheckIn else onNavigate,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("campus_navigate_btn"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (isCurrent || isRouted) Icons.Rounded.CheckCircle else Icons.Rounded.Navigation,
                        contentDescription = null,
                        tint = InkBlack,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            isCurrent -> "CHECKED IN"
                            isRouted -> "CHECK IN HERE"
                            else -> "ROUTE 3D"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                    )
                }
            }
            BrutalPillButton(
                backgroundColor = InkBlack,
                shadowColor = VoltLimeDeep,
                shadowOffset = 2.dp,
                onClick = {
                    if (isRouted) onClearRoute()
                    onTuneAndTalk()
                },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("campus_talk_btn"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Mic, contentDescription = null, tint = VoltLime, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "CH-0${building.recommendedChannelId} TALK",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                    )
                }
            }
        }
    }
}

@Composable
private fun MapToolCircle(
    icon: ImageVector,
    desc: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) VoltLime else PureWhite.copy(alpha = 0.96f),
        shadowElevation = 3.dp,
        modifier = Modifier
            .size(48.dp)
            .border(1.3.dp, InkBlack, CircleShape),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = desc, tint = InkBlack, modifier = Modifier.size(20.dp))
        }
    }
}
