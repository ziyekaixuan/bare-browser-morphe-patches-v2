package app.morphe.patches.barebrowser.shared

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File

internal const val ANDROID_NS = "http://schemas.android.com/apk/res/android"

/**
 * Recursively iterates over all Element nodes inside [this].
 */
internal fun Element.forEachElement(action: (Element) -> Unit) {
    action(this)
    val children = childNodes
    for (i in 0 until children.length) {
        val child = children.item(i)
        if (child.nodeType == Node.ELEMENT_NODE) {
            (child as Element).forEachElement(action)
        }
    }
}

/**
 * Collects all XML files inside matching resource subdirectories under [resDir].
 * Example: [dirPrefixes] = "layout" matches `layout`, `layout-v21`, `layout-land`, etc.
 */
internal fun findResourceXmlFiles(resDir: File, vararg dirPrefixes: String): List<File> {
    if (!resDir.exists() || !resDir.isDirectory) return emptyList()
    return resDir.listFiles()
        ?.filter { dir ->
            dir.isDirectory && dirPrefixes.any { prefix ->
                dir.name == prefix || dir.name.startsWith("$prefix-")
            }
        }
        ?.flatMap { dir ->
            dir.walkTopDown()
                .filter { it.isFile && it.extension.equals("xml", ignoreCase = true) }
                .toList()
        }
        ?.sortedBy { it.absolutePath }
        ?: emptyList()
}

/**
 * Returns the relative APK path (e.g. `res/layout/foo.xml`) from [resDir].
 */
internal fun File.toRelativeResPath(resDir: File): String {
    val rel = relativeTo(resDir).invariantSeparatorsPath
    return "res/$rel"
}

/**
 * Checks if an attribute value contains any of [tokens] (case-insensitive).
 */
internal fun Element.hasAttrMatching(attrName: String, tokens: Collection<String>): Boolean {
    val raw = getAttribute(attrName).lowercase()
    if (raw.isEmpty()) return false
    return tokens.any { raw.contains(it.lowercase()) }
}

/**
 * Sets an `android:` attribute using the proper namespace when available.
 */
internal fun Element.setAndroidAttr(localName: String, value: String) {
    if (ownerDocument.documentElement.hasAttribute("xmlns:android")) {
        setAttributeNS(ANDROID_NS, "android:$localName", value)
    } else {
        setAttribute("android:$localName", value)
    }
}

/**
 * Removes an `android:` attribute regardless of whether it was stored with namespace URI.
 */
internal fun Element.removeAndroidAttr(localName: String) {
    removeAttributeNS(ANDROID_NS, localName)
    removeAttribute("android:$localName")
}

/**
 * Ensures the root element declares `xmlns:android` before adding namespaced attributes.
 */
internal fun Document.ensureAndroidNamespace() {
    val root = documentElement ?: return
    if (!root.hasAttribute("xmlns:android")) {
        root.setAttribute("xmlns:android", ANDROID_NS)
    }
}

/**
 * Removes all direct child elements with the given [tagName].
 */
internal fun Element.removeChildElements(tagName: String): Int {
    val toRemove = mutableListOf<Node>()
    val children = childNodes
    for (i in 0 until children.length) {
        val node = children.item(i)
        if (node.nodeType == Node.ELEMENT_NODE && (node as Element).tagName == tagName) {
            toRemove.add(node)
        }
    }
    toRemove.forEach { removeChild(it) }
    return toRemove.size
}

/**
 * Finds or creates a direct child element with [tagName] on [this].
 */
internal fun Element.getOrCreateChild(tagName: String): Element {
    val children = childNodes
    for (i in 0 until children.length) {
        val node = children.item(i)
        if (node.nodeType == Node.ELEMENT_NODE && (node as Element).tagName == tagName) {
            return node as Element
        }
    }
    return ownerDocument.createElement(tagName).also { appendChild(it) }
}
