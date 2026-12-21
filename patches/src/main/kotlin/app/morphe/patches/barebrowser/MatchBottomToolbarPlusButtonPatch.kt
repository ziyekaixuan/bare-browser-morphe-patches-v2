package app.morphe.patches.barebrowser

import app.morphe.patcher.patch.resourcePatch
import app.morphe.patches.barebrowser.shared.Constants
import app.morphe.patches.barebrowser.shared.ensureAndroidNamespace
import app.morphe.patches.barebrowser.shared.findResourceXmlFiles
import app.morphe.patches.barebrowser.shared.forEachElement
import app.morphe.patches.barebrowser.shared.hasAttrMatching
import app.morphe.patches.barebrowser.shared.removeAndroidAttr
import app.morphe.patches.barebrowser.shared.setAndroidAttr
import app.morphe.patches.barebrowser.shared.toRelativeResPath
import org.w3c.dom.Element

private val PLUS_BUTTON_IDS = listOf(
    "new_tab_button",
    "bottom_new_tab_button",
    "home_new_tab_button",
    "toolbar_new_tab_button",
    "add_tab_button",
)

private val SIBLING_BUTTON_IDS = listOf(
    "back_button",
    "forward_button",
    "tab_switcher_button",
    "menu_button",
    "home_button",
)

private val PLUS_BUTTON_BG_KEYWORDS = listOf(
    "new_tab_button_bg",
    "new_tab_button_background",
    "bottom_new_tab_bg",
    "toolbar_new_tab_bg",
)

@Suppress("unused")
val matchBottomToolbarPlusButtonPatch = resourcePatch(
    name = "Match bottom toolbar plus button",
    description = "Removes the white rounded-square background behind the center + (new tab) button in the bottom toolbar and matches sibling button styling.",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY_BARE_BROWSER)

    execute {
        val resDir = get("res")
        if (!resDir.exists()) return@execute

        // 1. Copy tint/padding attributes from a sibling bottom toolbar button where present,
        //    and switch the center + button background to ?attr/selectableItemBackgroundBorderless.
        val layoutFiles = findResourceXmlFiles(resDir, "layout")
        for (file in layoutFiles) {
            val fileName = file.nameWithoutExtension.lowercase()
            if (!fileName.contains("bottom") && !fileName.contains("toolbar")) continue

            val relPath = file.toRelativeResPath(resDir)
            try {
                document(relPath).use { doc ->
                    val root = doc.documentElement ?: return@use
                    var siblingTint: String? = null
                    var siblingPadding: String? = null

                    root.forEachElement { el ->
                        if (el.hasAttrMatching("android:id", SIBLING_BUTTON_IDS)) {
                            if (siblingTint.isNullOrEmpty()) {
                                siblingTint = el.getAttribute("app:tint")
                                    .ifEmpty { el.getAttribute("android:tint") }
                                    .ifEmpty { null }
                            }
                            if (siblingPadding.isNullOrEmpty()) {
                                siblingPadding = el.getAttribute("android:padding")
                                    .ifEmpty { null }
                            }
                        }
                    }

                    root.forEachElement { el ->
                        if (el.hasAttrMatching("android:id", PLUS_BUTTON_IDS)) {
                            doc.ensureAndroidNamespace()
                            el.setAndroidAttr("background", "?attr/selectableItemBackgroundBorderless")
                            el.removeAndroidAttr("backgroundTint")
                            el.removeAttribute("app:backgroundTint")
                            el.removeAndroidAttr("elevation")

                            if (!siblingPadding.isNullOrEmpty()) {
                                el.setAndroidAttr("padding", siblingPadding!!)
                            }
                            if (!siblingTint.isNullOrEmpty()) {
                                el.setAttribute("app:tint", siblingTint!!)
                            }
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // 2. Neutralize any dedicated white rounded-square drawable used by the new tab button.
        val drawableFiles = findResourceXmlFiles(resDir, "drawable")
        for (file in drawableFiles) {
            val fileName = file.nameWithoutExtension.lowercase()
            if (PLUS_BUTTON_BG_KEYWORDS.none { fileName.contains(it) }) continue

            val relPath = file.toRelativeResPath(resDir)
            try {
                document(relPath).use { doc ->
                    val root = doc.documentElement ?: return@use
                    root.forEachElement { el ->
                        if (el.tagName == "solid" || el.tagName == "stroke") {
                            doc.ensureAndroidNamespace()
                            el.setAndroidAttr("color", "@android:color/transparent")
                        }
                    }
                }
            } catch (_: Throwable) {
            }
        }

        // 3. Remove hard-coded white card backgrounds on matching button styles.
        val valuesFiles = findResourceXmlFiles(resDir, "values")
        for (file in valuesFiles) {
            if (!file.name.lowercase().contains("style")) continue
            val relPath = file.toRelativeResPath(resDir)
            try {
                document(relPath).use { doc ->
                    val root = doc.documentElement ?: return@use
                    root.forEachElement { el ->
                        if (el.tagName == "style" && el.hasAttrMatching("name", listOf("NewTabButton", "BottomNewTab"))) {
                            val children = el.childNodes
                            for (i in 0 until children.length) {
                                val node = children.item(i)
                                if (node is Element && node.tagName == "item") {
                                    val name = node.getAttribute("name")
                                    if (name == "android:background") {
                                        node.textContent = "?attr/selectableItemBackgroundBorderless"
                                    } else if (name == "android:backgroundTint" || name == "backgroundTint") {
                                        node.textContent = "@android:color/transparent"
                                    }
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
