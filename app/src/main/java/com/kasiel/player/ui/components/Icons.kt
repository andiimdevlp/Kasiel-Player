package com.kasiel.player.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Ícones desenhados em SVG path e convertidos para ImageVector.
 * São traços finos de 2 px, alinhados ao design system Kasiel — e não custam
 * uma dependência de ícones inteira no APK.
 */
object KasielIcons {

    private fun icon(name: String, build: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(build).build()

    private fun ImageVector.Builder.stroke(d: String, width: Float = 2f) = addPath(
        pathData = addPathNodes(d),
        stroke = SolidColor(Color.Black),
        strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
    )

    private fun ImageVector.Builder.fill(d: String) = addPath(
        pathData = addPathNodes(d),
        fill = SolidColor(Color.Black),
    )

    val Play: ImageVector by lazy {
        icon("Play") { fill("M7 4.4v15.2a1.4 1.4 0 0 0 2.14 1.19l11.1-7.6a1.4 1.4 0 0 0 0-2.38L9.14 3.21A1.4 1.4 0 0 0 7 4.4Z") }
    }

    val Pause: ImageVector by lazy {
        icon("Pause") {
            fill("M7.5 4h2A1.5 1.5 0 0 1 11 5.5v13A1.5 1.5 0 0 1 9.5 20h-2A1.5 1.5 0 0 1 6 18.5v-13A1.5 1.5 0 0 1 7.5 4Z")
            fill("M14.5 4h2A1.5 1.5 0 0 1 18 5.5v13A1.5 1.5 0 0 1 16.5 20h-2A1.5 1.5 0 0 1 13 18.5v-13A1.5 1.5 0 0 1 14.5 4Z")
        }
    }

    val SkipNext: ImageVector by lazy {
        icon("SkipNext") {
            fill("M5 5.1v13.8a1.3 1.3 0 0 0 2 1.1l9.6-6.9a1.3 1.3 0 0 0 0-2.2L7 4A1.3 1.3 0 0 0 5 5.1Z")
            fill("M17 4.5h2A1.5 1.5 0 0 1 20.5 6v12a1.5 1.5 0 0 1-1.5 1.5h-2A1.5 1.5 0 0 1 15.5 18V6A1.5 1.5 0 0 1 17 4.5Z")
        }
    }

    val SkipPrevious: ImageVector by lazy {
        icon("SkipPrevious") {
            fill("M19 5.1v13.8a1.3 1.3 0 0 1-2 1.1L7.4 13.1a1.3 1.3 0 0 1 0-2.2L17 4a1.3 1.3 0 0 1 2 1.1Z")
            fill("M5 4.5h2A1.5 1.5 0 0 1 8.5 6v12A1.5 1.5 0 0 1 7 19.5H5A1.5 1.5 0 0 1 3.5 18V6A1.5 1.5 0 0 1 5 4.5Z")
        }
    }

    val Repeat: ImageVector by lazy {
        icon("Repeat") {
            stroke("M17 2l4 4-4 4")
            stroke("M3 11V9a4 4 0 0 1 4-4h14")
            stroke("M7 22l-4-4 4-4")
            stroke("M21 13v2a4 4 0 0 1-4 4H3")
        }
    }

    val RepeatOne: ImageVector by lazy {
        icon("RepeatOne") {
            stroke("M17 2l4 4-4 4")
            stroke("M3 11V9a4 4 0 0 1 4-4h14")
            stroke("M7 22l-4-4 4-4")
            stroke("M21 13v2a4 4 0 0 1-4 4H3")
            stroke("M11 10h1v4")
        }
    }

    val Shuffle: ImageVector by lazy {
        icon("Shuffle") {
            stroke("M2 18h1.4c1.3 0 2.5-.6 3.3-1.7l6.1-8.6c.8-1.1 2-1.7 3.3-1.7H22")
            stroke("m18 2 4 4-4 4")
            stroke("M2 6h1.9c1.5 0 2.9.9 3.6 2.2")
            stroke("M22 18h-5.9c-1.3 0-2.6-.7-3.3-1.8l-.5-.8")
            stroke("m18 14 4 4-4 4")
        }
    }

    val Queue: ImageVector by lazy {
        icon("Queue") {
            stroke("M3 6h12")
            stroke("M3 12h9")
            stroke("M3 18h9")
            fill("M17 9.2v5.6a1 1 0 0 0 1.55.83l4.2-2.8a1 1 0 0 0 0-1.66l-4.2-2.8A1 1 0 0 0 17 9.2Z")
        }
    }

    val Folder: ImageVector by lazy {
        icon("Folder") {
            stroke("M20 20a2 2 0 0 0 2-2V8a2 2 0 0 0-2-2h-7.9a2 2 0 0 1-1.69-.9L9.6 3.9A2 2 0 0 0 7.93 3H4a2 2 0 0 0-2 2v13a2 2 0 0 0 2 2Z")
        }
    }

    val MusicNote: ImageVector by lazy {
        icon("MusicNote") {
            stroke("M9 18V5l12-2v13")
            fill("M6 21a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z")
            fill("M18 19a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z")
        }
    }

    val Playlist: ImageVector by lazy {
        icon("Playlist") {
            stroke("M3 6h10")
            stroke("M3 12h7")
            stroke("M3 18h7")
            stroke("M17 4v10")
            fill("M14.5 17.5a2.5 2.5 0 1 0 0-5 2.5 2.5 0 0 0 0 5Z")
            stroke("M21 8h-4")
        }
    }

    val Sort: ImageVector by lazy {
        icon("Sort") {
            stroke("M7 4v16")
            stroke("m3 8 4-4 4 4")
            stroke("M17 20V4")
            stroke("m13 16 4 4 4-4")
        }
    }

    val CloudDownload: ImageVector by lazy {
        icon("CloudDownload") {
            stroke("M12 13v8")
            stroke("m8 17 4 4 4-4")
            stroke("M4.393 15.269A7 7 0 1 1 15.71 8h1.79a4.5 4.5 0 0 1 2.436 8.284")
        }
    }

    val Equalizer: ImageVector by lazy {
        icon("Equalizer") {
            stroke("M5 21v-6")
            stroke("M5 9V3")
            stroke("M12 21v-9")
            stroke("M12 6V3")
            stroke("M19 21v-4")
            stroke("M19 11V3")
            fill("M5 12a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3Z")
            fill("M12 9a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3Z")
            fill("M19 14a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3Z")
        }
    }

    val ChevronDown: ImageVector by lazy {
        icon("ChevronDown") { stroke("m6 9 6 6 6-6", 2.2f) }
    }

    val ChevronUp: ImageVector by lazy {
        icon("ChevronUp") { stroke("m18 15-6-6-6 6", 2.2f) }
    }

    val ChevronLeft: ImageVector by lazy {
        icon("ChevronLeft") { stroke("m15 18-6-6 6-6", 2.2f) }
    }

    val ChevronRight: ImageVector by lazy {
        icon("ChevronRight") { stroke("m9 18 6-6-6-6", 2.2f) }
    }

    val MoreVertical: ImageVector by lazy {
        icon("MoreVertical") {
            fill("M12 7.5a1.75 1.75 0 1 0 0-3.5 1.75 1.75 0 0 0 0 3.5Z")
            fill("M12 13.75a1.75 1.75 0 1 0 0-3.5 1.75 1.75 0 0 0 0 3.5Z")
            fill("M12 20a1.75 1.75 0 1 0 0-3.5 1.75 1.75 0 0 0 0 3.5Z")
        }
    }

    val Heart: ImageVector by lazy {
        icon("Heart") {
            fill("M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z")
        }
    }

    val HeartOutline: ImageVector by lazy {
        icon("HeartOutline") {
            stroke("M19 14c1.49-1.46 3-3.21 3-5.5A5.5 5.5 0 0 0 16.5 3c-1.76 0-3 .5-4.5 2-1.5-1.5-2.74-2-4.5-2A5.5 5.5 0 0 0 2 8.5c0 2.3 1.5 4.05 3 5.5l7 7Z")
        }
    }

    val Trash: ImageVector by lazy {
        icon("Trash") {
            stroke("M3 6h18")
            stroke("M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6")
            stroke("M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2")
            stroke("M10 11v6")
            stroke("M14 11v6")
        }
    }

    val Plus: ImageVector by lazy {
        icon("Plus") { stroke("M5 12h14"); stroke("M12 5v14") }
    }

    val Check: ImageVector by lazy {
        icon("Check") { stroke("M20 6 9 17l-5-5", 2.2f) }
    }

    val Close: ImageVector by lazy {
        icon("Close") { stroke("M18 6 6 18", 2.2f); stroke("m6 6 12 12", 2.2f) }
    }

    val Search: ImageVector by lazy {
        icon("Search") {
            stroke("M11 19a8 8 0 1 0 0-16 8 8 0 0 0 0 16Z")
            stroke("m21 21-4.3-4.3")
        }
    }

    val Settings: ImageVector by lazy {
        icon("Settings") {
            stroke("M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2Z", 1.8f)
            stroke("M12 15.5a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7Z", 1.8f)
        }
    }

    val Refresh: ImageVector by lazy {
        icon("Refresh") {
            stroke("M21 12a9 9 0 1 1-2.64-6.36")
            stroke("M21 3v6h-6")
        }
    }

    val Download: ImageVector by lazy {
        icon("Download") {
            stroke("M12 3v12")
            stroke("m7 10 5 5 5-5")
            stroke("M5 21h14")
        }
    }

    val ArrowBack: ImageVector by lazy {
        icon("ArrowBack") {
            stroke("M19 12H5")
            stroke("m12 19-7-7 7-7")
        }
    }

    val Edit: ImageVector by lazy {
        icon("Edit") {
            stroke("M21.174 6.812a1 1 0 0 0-3.986-3.987L3.842 16.174a2 2 0 0 0-.5.83l-1.321 4.352a.5.5 0 0 0 .623.622l4.353-1.32a2 2 0 0 0 .83-.497Z", 1.8f)
            stroke("m15 5 4 4", 1.8f)
        }
    }

    val Layers: ImageVector by lazy {
        icon("Layers") {
            stroke("m12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83Z")
            stroke("m22 12.5-9.17 4.16a2 2 0 0 1-1.66 0L2 12.5")
            stroke("m22 17.5-9.17 4.16a2 2 0 0 1-1.66 0L2 17.5")
        }
    }

    val WifiOff: ImageVector by lazy {
        icon("WifiOff") {
            stroke("M12 20h.01")
            stroke("M8.5 16.4a5 5 0 0 1 7 0")
            stroke("M5 12.9a10 10 0 0 1 4.2-2.5")
            stroke("M2 8.8a15 15 0 0 1 4.2-2.4")
            stroke("M22 8.8a15 15 0 0 0-7.7-3.4")
            stroke("M16.8 13.8a10 10 0 0 1 2.2 1.1")
            stroke("m2 2 20 20")
        }
    }
}
