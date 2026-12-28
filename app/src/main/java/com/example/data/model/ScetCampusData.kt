package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ElectricSky
import com.example.ui.theme.LavenderPop
import com.example.ui.theme.MintSignal
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SunbeamYellow
import com.example.ui.theme.VoltLime
import java.util.ArrayDeque

/**
 * Real-inspired 3D architectural layout & navigation graph for
 * Sarvajanik College of Engineering & Technology (SCET), Athwalines, Surat.
 * Coordinates are normalized world meters centered around the main courtyard (0, 0).
 */
enum class BuildingShape {
    BOX,
    L_WING,
    DOME,
    COURT,
    PARK,
}

data class ScetBuilding(
    val id: String,
    val shortName: String,
    val fullName: String,
    val category: String,
    val x: Float,      // world X (-100..100)
    val y: Float,      // world Y (-100..100)
    val width: Float,  // footprint X
    val depth: Float,  // footprint Y
    val height: Float, // extruded 3D height
    val floors: Int,
    val shape: BuildingShape = BuildingShape.BOX,
    val recommendedChannelId: Int = 1,
    val accentColor: Color = VoltLime,
    val description: String,
    val highlights: List<String>,
    val neighborIds: List<String>,
)

data class CampusMission(
    val id: String,
    val title: String,
    val category: String,
    val buildingId: String,
    val hint: String,
    val rewardPts: Int,
    val isCompleted: Boolean = false,
)

object ScetCampusData {

    val buildings: List<ScetBuilding> = listOf(
        ScetBuilding(
            id = "gate",
            shortName = "Main Gate",
            fullName = "SCET Main Gate · Dr. R.K. Desai Marg",
            category = "Entry",
            x = 0f, y = 78f,
            width = 28f, depth = 12f, height = 8f, floors = 1,
            recommendedChannelId = 1,
            accentColor = SunbeamYellow,
            description = "Primary Athwalines entrance across from Jawaharlal Nehru Udhyan (Chaupaty).",
            highlights = listOf("Security Desk", "Visitor Check-in", "Wi-Fi Relay 01"),
            neighborIds = listOf("admin", "park", "arch"),
        ),
        ScetBuilding(
            id = "park",
            shortName = "Nehru Park",
            fullName = "Jawaharlal Nehru Udhyan Edge",
            category = "Landmark",
            x = -62f, y = 80f,
            width = 48f, depth = 24f, height = 3f, floors = 0,
            shape = BuildingShape.PARK,
            recommendedChannelId = 2,
            accentColor = MintSignal,
            description = "Lush green garden boundary across Athwalines road.",
            highlights = listOf("Open Assembly Zone", "Emergency Muster"),
            neighborIds = listOf("gate", "arch"),
        ),
        ScetBuilding(
            id = "admin",
            shortName = "Admin Block",
            fullName = "Main Academic & Admin Block",
            category = "Admin",
            x = 0f, y = 40f,
            width = 44f, depth = 22f, height = 34f, floors = 4,
            shape = BuildingShape.BOX,
            recommendedChannelId = 5,
            accentColor = SunbeamYellow,
            description = "Principal office, examination cell, and Applied Science & Humanities wings.",
            highlights = listOf("Command Desk", "Elevator Access", "Student Cell"),
            neighborIds = listOf("gate", "tifac", "library", "arch", "ec"),
        ),
        ScetBuilding(
            id = "arch",
            shortName = "Arch & Design",
            fullName = "School of Architecture (IDPT-SCET)",
            category = "Studio",
            x = -54f, y = 32f,
            width = 28f, depth = 30f, height = 28f, floors = 3,
            shape = BuildingShape.BOX,
            recommendedChannelId = 1,
            accentColor = LavenderPop,
            description = "MITRAJ architecture studios, design exhibition gallery, and drafting labs.",
            highlights = listOf("Design Studios", "Exhibition Hall", "Model Workshop"),
            neighborIds = listOf("gate", "admin", "comp", "park"),
        ),
        ScetBuilding(
            id = "tifac",
            shortName = "TIFAC Hall",
            fullName = "TIFAC CORE Seminar Hall",
            category = "Scathon Hub",
            x = 54f, y = 34f,
            width = 30f, depth = 22f, height = 26f, floors = 2,
            shape = BuildingShape.BOX,
            recommendedChannelId = 1,
            accentColor = VoltLime,
            description = "Air-conditioned 200+ seat auditorium equipped with AV systems — Scathon main venue.",
            highlights = listOf("200+ Seating", "Main Pitch Stage", "Offline LAN Hub"),
            neighborIds = listOf("admin", "ec", "library", "sports"),
        ),
        ScetBuilding(
            id = "library",
            shortName = "Library",
            fullName = "Central Library (SOUL 3.0)",
            category = "Academic",
            x = 0f, y = -2f,
            width = 32f, depth = 26f, height = 30f, floors = 3,
            shape = BuildingShape.BOX,
            recommendedChannelId = 2,
            accentColor = ElectricSky,
            description = "Central hub housing 62,000+ books, print journals, and digital reading rooms.",
            highlights = listOf("62,000+ Volumes", "Digital Lab", "Quiet Zone"),
            neighborIds = listOf("admin", "tifac", "comp", "ec", "dome", "canteen"),
        ),
        ScetBuilding(
            id = "comp",
            shortName = "CE / IT / AI",
            fullName = "Computer, IT & AI-DS Engineering Block",
            category = "Tech Block",
            x = -54f, y = -14f,
            width = 32f, depth = 32f, height = 42f, floors = 5,
            shape = BuildingShape.BOX,
            recommendedChannelId = 1,
            accentColor = ElectricSky,
            description = "Multi-story Computer Engineering, IT, MCA, and AI & Data Science computing labs.",
            highlights = listOf("AI-DS Lab", "MCA Wing", "High-Speed Mesh"),
            neighborIds = listOf("arch", "library", "dome", "chem"),
        ),
        ScetBuilding(
            id = "ec",
            shortName = "EC / Elec",
            fullName = "EC, Electrical & IC Engineering Block",
            category = "Engineering",
            x = 50f, y = -10f,
            width = 28f, depth = 26f, height = 36f, floors = 4,
            shape = BuildingShape.BOX,
            recommendedChannelId = 3,
            accentColor = SunbeamYellow,
            description = "Electronics, Communication, Electrical power labs, and IC Seminar Hall.",
            highlights = listOf("IC Seminar Hall", "RF Comm Lab", "Substation Relay"),
            neighborIds = listOf("admin", "tifac", "library", "mech", "sports"),
        ),
        ScetBuilding(
            id = "dome",
            shortName = "SCET Dome",
            fullName = "SCET Dome & Open-Air Theater",
            category = "Landmark",
            x = -4f, y = -46f,
            width = 36f, depth = 30f, height = 32f, floors = 1,
            shape = BuildingShape.DOME,
            recommendedChannelId = 4,
            accentColor = VoltLime,
            description = "Iconic SCET Dome hosting VERVE, Kshitij, cultural fests, and campus broadcasts.",
            highlights = listOf("VERVE Stage", "Acoustic Canopy", "Central Beacon"),
            neighborIds = listOf("library", "comp", "canteen", "mech", "chem"),
        ),
        ScetBuilding(
            id = "canteen",
            shortName = "Canteen",
            fullName = "Campus Cafeteria & Stationery Store",
            category = "Amenities",
            x = 38f, y = -52f,
            width = 26f, depth = 22f, height = 14f, floors = 1,
            shape = BuildingShape.BOX,
            recommendedChannelId = 3,
            accentColor = SignalCoral,
            description = "Subsidized student cafeteria, break lounge, stationery & Xerox center.",
            highlights = listOf("Food & Chai", "Xerox Center", "Team Meetup"),
            neighborIds = listOf("library", "dome", "mech", "sports"),
        ),
        ScetBuilding(
            id = "chem",
            shortName = "Chemical",
            fullName = "Chemical Engineering & Process Block",
            category = "Engineering",
            x = -54f, y = -60f,
            width = 30f, depth = 24f, height = 30f, floors = 3,
            shape = BuildingShape.BOX,
            recommendedChannelId = 2,
            accentColor = MintSignal,
            description = "Chemical process labs, safety wing, and 100-seat Chemical Seminar Hall.",
            highlights = listOf("Safety Protocol", "Chem Hall", "Hazmat Check"),
            neighborIds = listOf("comp", "dome"),
        ),
        ScetBuilding(
            id = "mech",
            shortName = "Mech & Civil",
            fullName = "Mechanical & Civil Engineering Workshop",
            category = "Industry 5.0",
            x = 24f, y = -82f,
            width = 46f, depth = 20f, height = 22f, floors = 2,
            shape = BuildingShape.BOX,
            recommendedChannelId = 3,
            accentColor = SunbeamYellow,
            description = "Heavy manufacturing bays, CNC machinery, CAD labs & structural testing hall.",
            highlights = listOf("Industry 5.0 Floor", "CNC Workshop", "Safety First"),
            neighborIds = listOf("dome", "canteen", "ec"),
        ),
        ScetBuilding(
            id = "sports",
            shortName = "Sports Ground",
            fullName = "SCET Open Playground & Courts",
            category = "Recreation",
            x = 84f, y = -28f,
            width = 24f, depth = 64f, height = 2f, floors = 0,
            shape = BuildingShape.COURT,
            recommendedChannelId = 4,
            accentColor = MintSignal,
            description = "Open cricket, volleyball & event staging ground on the east campus wing.",
            highlights = listOf("Emergency Helipad", "Cricket Pitch", "Volleyball Court"),
            neighborIds = listOf("tifac", "ec", "canteen"),
        ),
    )

    val defaultMissions: List<CampusMission> = listOf(
        CampusMission(
            id = "m_tifac",
            title = "Check in at TIFAC CORE Hall",
            category = "Scathon Hub",
            buildingId = "tifac",
            hint = "Main competition pitch venue — switch to CH-01 and run radio check.",
            rewardPts = 200,
        ),
        CampusMission(
            id = "m_dome",
            title = "Verify SCET Dome Relay Link",
            category = "Mesh Beacon",
            buildingId = "dome",
            hint = "Walk to the central dome courtyard and scan LAN peers.",
            rewardPts = 150,
        ),
        CampusMission(
            id = "m_mech",
            title = "Inspect Industry 5.0 Workshop",
            category = "Safety Check",
            buildingId = "mech",
            hint = "Test offline PTT through thick workshop walls with zero cellular.",
            rewardPts = 250,
        ),
        CampusMission(
            id = "m_library",
            title = "Quiet Zone Ping · Central Library",
            category = "Text Comms",
            buildingId = "library",
            hint = "Send a silent preset message instead of voice in the reading hall.",
            rewardPts = 120,
        ),
    )

    fun byId(id: String): ScetBuilding? = buildings.firstOrNull { it.id == id }

    fun findByZoneText(zoneText: String): ScetBuilding? {
        val lower = zoneText.lowercase()
        return buildings.firstOrNull { b ->
            lower.contains(b.id) ||
                lower.contains(b.shortName.lowercase()) ||
                b.fullName.lowercase().split(" ").any { word -> word.length > 4 && lower.contains(word) }
        }
    }

    /**
     * Breadth-first shortest walkway path across the SCET campus graph.
     */
    fun findShortestPath(startId: String, targetId: String): List<ScetBuilding> {
        if (startId == targetId) return listOfNotNull(byId(startId))
        val map = buildings.associateBy { it.id }
        val queue = ArrayDeque<List<String>>()
        val visited = mutableSetOf(startId)
        queue.add(listOf(startId))

        while (queue.isNotEmpty()) {
            val path = queue.removeFirst()
            val last = path.last()
            val node = map[last] ?: continue
            for (next in node.neighborIds) {
                if (next == targetId) {
                    return (path + next).mapNotNull { map[it] }
                }
                if (visited.add(next)) {
                    queue.add(path + next)
                }
            }
        }
        return listOfNotNull(map[startId], map[targetId])
    }

    fun estimateWalkMeters(path: List<ScetBuilding>): Int {
        if (path.size < 2) return 0
        var total = 0.0
        for (i in 0 until path.size - 1) {
            val dx = (path[i + 1].x - path[i].x).toDouble()
            val dy = (path[i + 1].y - path[i].y).toDouble()
            total += kotlin.math.sqrt(dx * dx + dy * dy) * 2.1
        }
        return total.toInt().coerceAtLeast(15)
    }
}
