package app.morphe.patches.barebrowser

import app.morphe.patcher.patch.resourcePatch
import app.morphe.patches.barebrowser.shared.Constants
import app.morphe.patches.barebrowser.shared.ensureAndroidNamespace
import app.morphe.patches.barebrowser.shared.findResourceXmlFiles
import app.morphe.patches.barebrowser.shared.forEachElement
import app.morphe.patches.barebrowser.shared.hasAttrMatching
import app.morphe.patches.barebrowser.shared.removeChildElements
import app.morphe.patches.barebrowser.shared.setAndroidAttr
import app.morphe.patches.barebrowser.shared.toRelativeResPath

private const val CAPSULE_HEIGHT_DP = "3dp"
private const val CAPSULE_RADIUS_DP = "999dp"
private const val CAPSULE_INSET_DP = "12dp"

private val PROGRESS_VIEW_IDS = listOf(
    "toolbar_progress_bar",
    "progress_bar",
    "load_progress",
    "page_load_progress",
)

private val PROGRESS_DRAWABLE_KEYWORDS = listOf(
    "progress_bar",
    "load_progress",
    "toolbar_progress",
    "progress_drawable",
)

private val PROGRESS_DIMEN_NAMES = listOf(
    "toolbar_progress_bar_height",
    "progress_bar_height",
)

@Suppress("unused")
val roundedProgressBarPatch = resourcePatch(
    name = "Rounded progress bar",
    description = "Removes the tapered left tip on the loading progress bar below the address bar and styles it as a 3dp rounded capsule with 12dp horizontal inset.",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY_BARE_BROWSER)

    execute {
        val resDir = get("res")
        if (!resDir.exists()) return@execute

        // 1. Update progress bar height and horizontal inset inside layout files.
        val layoutFiles = findResourceXmlFiles(resDir, "layout")
        for (file in layoutFiles) {
            val relPath = file.toRelativeResPath(resDir)
            try {
                document(relPath).use { doc ->
                    val root = doc.documentElement ?: return@use
                    root.forEachElement { el ->
                        if (el.hasAttrMatching("android:id", PROGRESS_VIEW_IDS)) {
                            doc.ensureAndroidNamespace()
                            el.setAndroidAttr("layout_height", CAPSULE_HEIGHT_DP)
                            el.setAndroidAttr("layout_marginStart", CAPSULE_INSET_DP)
                            el.setAndroidAttr("layout_marginEnd", CAPSULE_INSET_DP)
                            el.setAndroidAttr("layout_marginLeft", CAPSULE_INSET_DP)
                            el.setAndroidAttr("layout_marginRight", CAPSULE_INSET_DP)
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // 2. Replace tapered progress bar drawable shapes with rounded rectangles (999dp radius).
        val drawableFiles = findResourceXmlFiles(resDir, "drawable")
        for (file in drawableFiles) {
            val fileName = file.nameWithoutExtension.lowercase()
            if (PROGRESS_DRAWABLE_KEYWORDS.none { fileName.contains(it) }) continue

            val relPath = file.toRelativeResPath(resDir)
            try {
                document(relPath).use { doc ->
                    val root = doc.documentElement ?: return@use
                    root.forEachElement { el ->
                        if (el.tagName == "shape") {
                            doc.ensureAndroidNamespace()
                            el.setAndroidAttr("shape", "rectangle")
                            el.removeChildElements("corners")
                            val corners = doc.createElement("corners")
                            corners.setAndroidAttr("radius", CAPSULE_RADIUS_DP)
                            corners.setAndroidAttr("topLeftRadius", CAPSULE_RADIUS_DP)
                            corners.setAndroidAttr("bottomLeftRadius", CAPSULE_RADIUS_DP)
                            corners.setAndroidAttr("topRightRadius", CAPSULE_RADIUS_DP)
                            corners.setAndroidAttr("bottomRightRadius", CAPSULE_RADIUS_DP)
                            el.appendChild(corners)
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // 3. Normalize progress bar height dimensions.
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
                            if (PROGRESS_DIMEN_NAMES.any { dimenName.contains(it) }) {
                                el.textContent = CAPSULE_HEIGHT_DP
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }
    }
}
