package app.morphe.patches.barebrowser

import app.morphe.patcher.patch.resourcePatch
import app.morphe.patches.barebrowser.shared.Constants
import app.morphe.patches.barebrowser.shared.ensureAndroidNamespace
import app.morphe.patches.barebrowser.shared.findResourceXmlFiles
import app.morphe.patches.barebrowser.shared.forEachElement
import app.morphe.patches.barebrowser.shared.hasAttrMatching
import app.morphe.patches.barebrowser.shared.setAndroidAttr
import app.morphe.patches.barebrowser.shared.toRelativeResPath
import org.w3c.dom.Element

private val HINT_VIEW_IDS = listOf(
    "url_bar",
    "search_box_text",
    "search_box_hint",
    "location_bar_hint",
)

private val HINT_STYLE_NAMES = listOf(
    "UrlBar",
    "Omnibox",
    "SearchBox",
    "LocationBar",
    "TextAppearance.SearchBox",
)

private val HINT_STRING_KEYS = setOf(
    "search_box_text",
    "search_or_type_web_address",
    "search_or_type_url",
    "omnibox_empty_hint",
    "omnibox_search_hint",
    "ntp_search_hint",
    "search_with_google",
    "search_with_format",
    "search_in_google",
    "url_bar_hint",
)

private val HINT_STRING_SUBSTRINGS = listOf(
    "search or type",
    "search with",
    "在 Google",
    "搜索或输入",
)

@Suppress("unused")
val hideAddressBarSearchHintPatch = resourcePatch(
    name = "Hide address bar search hint",
    description = "Hides the search placeholder text inside the top address bar on NTP while keeping the search engine and right-side icons.",
    default = true,
) {
    compatibleWith(Constants.COMPATIBILITY_BARE_BROWSER)

    execute {
        val resDir = get("res")
        if (!resDir.exists()) return@execute

        // 1. Force transparent hint color & clear android:hint on matching layout views.
        val layoutFiles = findResourceXmlFiles(resDir, "layout")
        for (file in layoutFiles) {
            val relPath = file.toRelativeResPath(resDir)
            try {
                document(relPath).use { doc ->
                    val root = doc.documentElement ?: return@use
                    var modified = false

                    root.forEachElement { el ->
                        if (el.hasAttrMatching("android:id", HINT_VIEW_IDS)) {
                            doc.ensureAndroidNamespace()
                            el.setAndroidAttr("textColorHint", "@android:color/transparent")
                            el.setAndroidAttr("hint", "")
                            modified = true
                        }
                    }

                    if (!modified) return@use
                }
            } catch (_: Throwable) {
                // Skip unreadable or non-standard XML files safely.
            }
        }

        // 2. Apply android:textColorHint="@android:color/transparent" on relevant styles.
        val valuesFiles = findResourceXmlFiles(resDir, "values")
        for (file in valuesFiles) {
            val name = file.name.lowercase()
            val relPath = file.toRelativeResPath(resDir)

            if (name.contains("style") || name.contains("theme")) {
                try {
                    document(relPath).use { doc ->
                        val root = doc.documentElement ?: return@use
                        root.forEachElement { el ->
                            if (el.tagName == "style" && el.hasAttrMatching("name", HINT_STYLE_NAMES)) {
                                var foundItem = false
                                val children = el.childNodes
                                for (i in 0 until children.length) {
                                    val node = children.item(i)
                                    if (node is Element && node.tagName == "item") {
                                        val itemName = node.getAttribute("name")
                                        if (itemName == "android:textColorHint") {
                                            node.textContent = "@android:color/transparent"
                                            foundItem = true
                                        } else if (itemName == "android:hint") {
                                            node.textContent = ""
                                        }
                                    }
                                }
                                if (!foundItem) {
                                    val item = doc.createElement("item")
                                    item.setAttribute("name", "android:textColorHint")
                                    item.textContent = "@android:color/transparent"
                                    el.appendChild(item)
                                }
                            }
                        }
                    }
                } catch (_: Throwable) {
                }
            }

            // 3. Clear matching placeholder strings in strings.xml.
            if (name.startsWith("strings") && name.endsWith(".xml")) {
                try {
                    document(relPath).use { doc ->
                        val root = doc.documentElement ?: return@use
                        root.forEachElement { el ->
                            if (el.tagName == "string") {
                                val key = el.getAttribute("name")
                                val text = el.textContent ?: ""
                                if (key in HINT_STRING_KEYS || HINT_STRING_SUBSTRINGS.any { text.contains(it, ignoreCase = true) }) {
                                    el.textContent = ""
                                }
                            }
                        }
                    }
                } catch (_: Throwable) {
                }
            }
        }
    }
}
