package app.morphe.patches.barebrowser.shared

import app.morphe.patcher.patch.Compatibility

/**
 * Shared target metadata for Bare Browser.
 * Tested against Bare Browser v2.2.0 (Chromium 159.0.8154.112).
 */
internal object Constants {
    const val BARE_BROWSER_PACKAGE = "org.barebrowser"
    const val BARE_BROWSER_VERSION = "2.2.0"
    const val CHROMIUM_VERSION = "159.0.8154.112"

    val COMPATIBILITY_BARE_BROWSER = Compatibility(
        name = "Bare Browser",
        packageName = BARE_BROWSER_PACKAGE,
    )
}
