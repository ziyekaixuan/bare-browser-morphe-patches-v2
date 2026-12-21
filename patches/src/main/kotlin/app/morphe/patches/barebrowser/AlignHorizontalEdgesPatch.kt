package app.morphe.patches.barebrowser

import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.patch.stringOption
import app.morphe.patches.barebrowser.shared.Constants
import app.morphe.patches.barebrowser.shared.ensureAndroidNamespace
import app.morphe.patches.barebrowser.shared.findResourceXmlFiles
import app.morphe.patches.barebrowser.shared.forEachElement
import app.morphe.patches.barebrowser.shared.hasAttrMatching
import app.morphe.patches.barebrowser.shared.setAndroidAttr
import app.morphe.patches.barebrowser.shared.toRelativeResPath

private val ALIGN_TARGET_IDS = listOf(
    "mv_tiles_container",
    "mv_tiles_layout",
    "most_visited_layout",
    "shortcuts_container",
    "shortcuts_card",
    "bottom_toolbar",
    "bottom_toolbar_container",
    "toolbar_buttons",
    "search_box",
    "location_bar",
    "omnibox_container",
)

private val ALIGN_DIMEN_KEYWORDS = listOf(
    "ntp_search_box_horizontal_margin",
    "ntp_tiles_container_margin",
    "mv_tiles_container_margin",
    "mv_tiles_layout_margin",
    "shortcuts_horizontal_margin",
    "bottom_toolbar_horizontal_margin",
    "bottom_toolbar_margin",
    "toolbar_horizontal_margin",
)

@Suppress("unused")
val alignHorizontalEdgesPatch = resourcePatch(
    name = "Align horizontal edges",
    description = "Aligns left and right edges of the NTP shortcuts container and bottom toolbar with the top address bar pill.",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY_BARE_BROWSER)

    val edgeMarginDp by stringOption(
        key = "edgeMarginDp",
        default = "8",
        title = "Edge margin (dp)",
        description = "Horizontal start/end margin in dp applied to align the address bar pill, NTP shortcuts card, and bottom toolbar.",
    )

    execute {
        val marginValue = edgeMarginDp?.trim()?.toIntOrNull()?.coerceIn(0, 48) ?: 8
        val marginDp = "${marginValue}dp"

        val resDir = get("res")
        if (!resDir.exists()) return@execute

        // 1. Align matching layout containers.
        val layoutFiles = findResourceXmlFiles(resDir, "layout")
        for (file in layoutFiles) {
            val relPath = file.toRelativeResPath(resDir)
            try {
                document(relPath).use { doc ->
                    val root = doc.documentElement ?: return@use
                    root.forEachElement { el ->
                        if (el.hasAttrMatching("android:id", ALIGN_TARGET_IDS)) {
                            doc.ensureAndroidNamespace()
                            el.setAndroidAttr("layout_marginStart", marginDp)
                            el.setAndroidAttr("layout_marginEnd", marginDp)
                            el.setAndroidAttr("layout_marginLeft", marginDp)
                            el.setAndroidAttr("layout_marginRight", marginDp)
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // 2. Align matching dimen tokens so dynamically read margins stay consistent.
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
                            if (ALIGN_DIMEN_KEYWORDS.any { dimenName.contains(it) }) {
                                el.textContent = marginDp
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }
}
