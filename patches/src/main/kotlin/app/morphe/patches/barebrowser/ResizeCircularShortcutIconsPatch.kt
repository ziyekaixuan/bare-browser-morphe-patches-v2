package app.morphe.patches.barebrowser

import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.patch.stringOption
import app.morphe.patches.barebrowser.shared.Constants
import app.morphe.patches.barebrowser.shared.ensureAndroidNamespace
import app.morphe.patches.barebrowser.shared.findResourceXmlFiles
import app.morphe.patches.barebrowser.shared.forEachElement
import app.morphe.patches.barebrowser.shared.hasAttrMatching
import app.morphe.patches.barebrowser.shared.removeChildElements
import app.morphe.patches.barebrowser.shared.setAndroidAttr
import app.morphe.patches.barebrowser.shared.toRelativeResPath
import kotlin.math.roundToInt

private val SHORTCUT_ICON_IDS = listOf(
    "tile_view_icon",
    "shortcut_icon",
    "mv_tile_icon",
    "most_visited_icon",
)

private val SHORTCUT_BG_DRAWABLE_KEYWORDS = listOf(
    "tile_icon_background",
    "shortcut_icon_bg",
    "shortcut_background",
    "mv_tile_background",
    "tile_view_icon_background",
)

private val SHORTCUT_SIZE_DIMENS = listOf(
    "tile_view_icon_size",
    "tile_view_icon_min_size",
    "shortcut_icon_size",
    "mv_tile_icon_size",
)

private val DP_PATTERN = Regex("^(\\d+(?:\\.\\d+)?)dp$")

@Suppress("unused")
val resizeCircularShortcutIconsPatch = resourcePatch(
    name = "Resize circular shortcut icons",
    description = "Scales NTP shortcut icons (default 80%) and converts their background drawables to clean adaptive circles (oval).",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY_BARE_BROWSER)

    val iconScale by stringOption(
        key = "iconScale",
        default = "0.8",
        title = "Icon scale",
        description = "Scale factor for NTP shortcut icons (e.g. 0.8 for 80%).",
    )

    execute {
        val scale = iconScale?.trim()?.toDoubleOrNull()?.coerceIn(0.3, 1.5) ?: 0.8
        val scaleStr = scale.toString()

        val resDir = get("res")
        if (!resDir.exists()) return@execute

        // 1. Scale shortcut icon views in NTP tile layouts.
        val layoutFiles = findResourceXmlFiles(resDir, "layout")
        for (file in layoutFiles) {
            val relPath = file.toRelativeResPath(resDir)
            try {
                document(relPath).use { doc ->
                    val root = doc.documentElement ?: return@use
                    root.forEachElement { el ->
                        if (el.hasAttrMatching("android:id", SHORTCUT_ICON_IDS)) {
                            doc.ensureAndroidNamespace()
                            el.setAndroidAttr("scaleX", scaleStr)
                            el.setAndroidAttr("scaleY", scaleStr)
                            el.setAndroidAttr("scaleType", "fitCenter")
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // 2. Convert shortcut icon background drawables to oval and strip <corners>.
        val drawableFiles = findResourceXmlFiles(resDir, "drawable")
        for (file in drawableFiles) {
            val fileName = file.nameWithoutExtension.lowercase()
            if (SHORTCUT_BG_DRAWABLE_KEYWORDS.none { fileName.contains(it) }) continue

            val relPath = file.toRelativeResPath(resDir)
            try {
                document(relPath).use { doc ->
                    val root = doc.documentElement ?: return@use
                    root.forEachElement { el ->
                        if (el.tagName == "shape") {
                            doc.ensureAndroidNamespace()
                            el.setAndroidAttr("shape", "oval")
                            el.removeChildElements("corners")
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // 3. Scale matching shortcut icon dimensions in dimens.xml.
        val valuesFiles = findResourceXmlFiles(resDir, "values")
        for (file in valuesFiles) {
            if (!file.name.lowercase().contains("dimen")) continue
            val relPath = file.toRelativeResPath(resDir)
            try {
                document(relPath).use { doc ->
                    val root = doc.documentElement ?: return@use
                    root.forEachElement { el ->
                        if (el.tagName == "dimen") {
                            val dimenName = el.getAttribute("name").lowercase()
                            if (SHORTCUT_SIZE_DIMENS.any { dimenName.contains(it) }) {
                                val match = DP_PATTERN.matchEntire(el.textContent.trim())
                                if (match != null) {
                                    val origDp = match.groupValues[1].toDouble()
                                    val scaledDp = (origDp * scale).roundToInt().coerceAtLeast(12)
                                    el.textContent = "${scaledDp}dp"
                                }
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }
}
