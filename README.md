# Bare Browser Morphe Patches (v2)

Minimal, self-contained Morphe patches bundle for **Bare Browser** (`org.barebrowser` v2.2.0, Chromium `159.0.8154.112`).

Built with:
- Gradle plugin: `software.morphe.patches` `2.3.0` (Gradle Plugin Portal)
- Patcher: `io.github.morpheapp:morphe-patcher` `2.9.0` (Maven Central — **no GitHub token required**)
- Gradle: `8.12` / JDK `21` (Temurin)

## Included Patches

1. **Hide address bar search hint** (`HideAddressBarSearchHintPatch.kt`) — Sets `android:textColorHint="@android:color/transparent"` on `url_bar` / `search_box_text` layouts and styles, clears `android:hint`, and empties matching search-hint strings in `res/values*/strings.xml`. Keeps the search engine icon and right-side icons intact.
2. **Align horizontal edges** (`AlignHorizontalEdgesPatch.kt`) — Aligns left/right edges of the NTP shortcuts card/container and bottom toolbar with the top address bar pill (`edgeMarginDp`, default `8`).
3. **Resize circular shortcut icons** (`ResizeCircularShortcutIconsPatch.kt`) — Scales NTP shortcut icons to 80% (`iconScale`, default `0.8`) and converts shortcut icon backgrounds to circular (`oval`) drawables.
4. **Rounded progress bar** (`RoundedProgressBarPatch.kt`) — Removes the tapered/pointy left tip on the loading progress bar below the top address bar and styles it as a rounded capsule (`3dp` height, `999dp` corner radius, `12dp` horizontal inset).
5. **Match bottom toolbar plus button** (`MatchBottomToolbarPlusButtonPatch.kt`) — Removes the white rounded-square background behind the center `+` (new tab) button in the bottom toolbar and matches sibling buttons using `?attr/selectableItemBackgroundBorderless`.

## Build Locally

```bash
gradle :patches:buildAndroid --no-daemon --stacktrace
```

Output lands in `patches/build/libs/patches-*.mpp`.
