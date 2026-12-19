# Changelog

Version codes are what Google Play tracks. `versionName` stays `1.0.0` for all of these.

## versionCode 15 — build 15 (released 2026-12-18)

- **Keep tag edits on rescan.** Settings, Library has a switch (on by default) that decides whether a rescan keeps in-app tag edits or restores the tags from the file. See `docs/tag-edits.md` for how saving works.
- **Sliders detach on a vertical drag.** `NeonSlider` waits for touch slop before committing. If the gesture turns vertical first, the slider reverts to the value it had when the finger went down and stops consuming, so the panel scrolls instead. A horizontal drag still moves the slider normally. This applies to every slider in the app, since they all use `NeonSlider`.
- **Scroll grab strip.** A full-height strip sits in the gutter between the two settings columns, drawn as a primary-to-secondary gradient bar with a three-dot grip. Dragging it scrolls both columns together, so scrolling never lands on a slider. The earlier per-slider deadzone was removed.
- **Whole UI fades while dragging the backdrop hue.** The settings panel, library and player all fade to 10% opacity while the backdrop hue slider is held and return on release, so the scene is visible while the hue changes. The drag state is hoisted to `NeonPlayerApp` so the main content fades too.
- **Fireflies no longer jump.** Their phase multipliers were 0.8 and 1.2, which did not line up when the animation wrapped from 1 back to 0. They are now 1 and 2, so the motion is continuous across the loop.
- Verified on the Pixel 6 (2026-12-18): grab strip scrolls both columns, sliders hold their value through a vertical drag, the whole UI fades on hue drag, and the keep-edits switch survives an app restart.

## versionCode 14 — build 14

- **Tag editing.** Long-press a track, choose Edit tags, and change title, artist, album, album artist, track number, disc number and year. Up and down arrows save the current track and move to the neighbouring one, so a run of tracks can be tagged without reopening the dialog. A counter shows the position in the library.
- **Forest backdrop.** A black-and-white mystical forest drawn as an alpha mask over a colour layer, so the hue shift and album-art tinting recolour the whole scene. Replaces the earlier hand-drawn vector version.
- Built and checked on the Pixel 6.

## versionCode 13 — build 13

- **Album-art colours now use the real artwork colours.** `ArtPalette.kt` no longer drops low-saturation and dark pixels or forces neon saturation. It clusters pixels in RGB (8 levels per channel), so whites, greys, blacks and teal are picked as they are. The second colour is the next most prominent cluster at least 90 RGB units away. Colours darker than 40% value are lifted to that so they stay visible on the dark UI.
- **Colours from album art for the whole theme.** Under the Custom accent there is a new toggle that recolours the app per track (primary and secondary), crossfading over 600 ms. The hue sliders remain the fallback. New `themeArtColors` setting, string added in all 15 languages.
- Tested by the user on the Pixel 6 with their own albums.

## versionCode 12 — build 12

- **Stage Mode text shrinks to fit instead of being cut off.** New `ui/components/AutoSizeText.kt` keeps the style's font size until the string overflows, then steps down 1sp at a time to a floor (title 16sp, artist 11sp, album 10sp). Applied to the title, artist and album lines in `TrackTextBlock`.
- **Fixed album-art visualizer colours picking a random hue.** `ArtPalette.kt` chose the second accent from every hue bucket 90° or more from the first, including buckets with zero weight, so `maxByOrNull` returned the lowest-index empty bucket — usually around 105°, i.e. green — regardless of the artwork. It now only considers buckets that actually carry weight, falling back to a deterministic +120° rotation when the art has a single hue.
- **New Custom accent.** `AccentMode.CUSTOM` with two hue sliders (0–360°) and a numeric field beside each, so a value can be typed when the slider is awkward. Hues persist as `customHuePrimary` / `customHueSecondary` and feed `paletteFor`, so the whole UI, visualizer and Stage Mode follow the chosen gradient.

## versionCode 11 — build 11

## versionCode 10 — build 10

Long album names are no longer truncated.

- **Album headers wrap fully when expanded.** `GroupedList.kt` capped the title and subtitle at `maxLines = 1` with ellipsis regardless of expansion state, so a long album name was cut off even with the album open. Both now use `maxLines = Int.MAX_VALUE` with `TextOverflow.Clip` when expanded, and keep the single-line ellipsis when collapsed.
- Verified on the Pixel 6 (2026-11-25): "Abominationz (Monoxide) [Explicit]" wraps onto two lines when expanded, with the track-count badge alongside.

## versionCode 9 — build 9

Albums no longer split when a release has several artists.

- **Album name now wins over artist when grouping.** `LibraryRepository.albums()` grouped by `"album|albumArtist"`, and `groupArtist` falls back to the per-track artist when the `albumArtist` tag is missing. A multi-artist album without that tag therefore produced one album entry per track artist. Grouping is now by album name first, and a group is only split when more than one distinct non-blank `albumArtist` is present — so genuinely different albums that share a name stay apart.
- **Album artist label falls back to "Various Artists"** when no track carries an `albumArtist` tag and the track artists differ. New string `album_various_artists`, translated into all 14 locales.
- Verified on the Pixel 6 (2026-11-25): "Year Of The Sword (Bonus…)" shows 10 tracks and "Year Of The Sword [CD1]" shows 19 tracks, both labelled "Various Artists" — merged rather than fragmented. Two genuinely different albums sharing a name ("Phenomenon" by Thousand Foot Krutch and an untagged "Phenomenon") correctly stay apart.
- **Restored the "colors taken from the album art" listing claim.** It was removed in the previous audit as unimplemented, which was wrong: `ui/visualizer/ArtPalette.kt` extracts two accents from the artwork via Coil and `StageScreen` uses them when Settings → Colors from album art is on.

## versionCode 8 — build 8

Targets the two Play Console edge-to-edge warnings that survived build 6.

- **"Edge-to-edge may not display for all users"** — Play's scanner looks for a direct `enableEdgeToEdge()` call in the dex. R8 was inlining it into `MainActivity.onCreate`, so the call was invisible and the warning fired even though the app called it. `proguard-rules.pro` now keeps `androidx.activity.EdgeToEdge`, `EdgeToEdgeKt` and `EdgeToEdgeApi*`, which blocks the inlining. Verified in the built APK: `enableEdgeToEdge` and the `EdgeToEdgeApi23/26/28/29/30/35` classes are present in `classes.dex`.
- **"Deprecated APIs or parameters for edge-to-edge"** — Play listed four locations on release 7: `mj0.b`, `oj0.b`, `qj0.b`, `u2.m`. Resolved through `mapping.txt` and `dexdump`, all four are inside `androidx.activity`'s `enableEdgeToEdge()`: `mj0` = `EdgeToEdgeImpl`, `oj0` = `EdgeToEdgeApi29`, `qj0` = `EdgeToEdgeApi35` (the `setStatusBarColor`/`setNavigationBarColor` callers), and `u2.m` is the synthetic outline invoked by `EdgeToEdgeApi28.adjustLayoutInDisplayCutoutMode` to set `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`. None of the four is app code. The app's own deprecated `SHORT_EDGES` usage was removed in this build (`applyCutoutMode()` and `themes.xml` now use `always`), but the warning cannot clear while `enableEdgeToEdge()` is called, because AndroidX supplies the same constant internally. Google documents this case as advisory.
- Verified on the Pixel 6: installs and launches with no crashes, insets and cutout rendering unchanged.

## versionCode 7 — build 7

Fixes from tester feedback.

- **The keyboard no longer covers the search field.** The root content in `NeonPlayerApp` now applies `imePadding()`, so the library panel and its filter field stay above the keyboard instead of being pushed behind it. Verified on the Pixel 6: the field is fully visible with the keyboard open and typed text renders with the cursor.
- **The repeat button is no longer clipped.** `TransportRow` needs 318dp but the now-playing panel is about 289dp wide in landscape, so the last button fell off the panel edge. The row now measures its available width with `BoxWithConstraints` and scales all six buttons down proportionally (never below 62%) when it would overflow. Verified on the Pixel 6: shuffle, previous, play, stop, next and repeat all render.

## versionCode 6 — build 6

Fixes from the Play Console release warnings and tester reports.

- **Launch no longer shows a playback error.** `restoreQueue()` re-added saved queue entries without checking the media URI was still readable, so a stale entry raised `ERROR_CODE_IO_NO_PERMISSION` on launch and surfaced as a "Source error" popup. Restored tracks are now filtered through `isReadable()` on the IO dispatcher and unreadable ones are dropped silently. Verified on the Pixel 6: `state=ERROR` count 0 and no `ExoPlayerImplInternal` exceptions after a cold start.
- **Library scroll position survives Stage Mode.** The main content now sits inside a `SaveableStateHolder` in `NeonPlayerApp`, so the lazy list states are retained while Stage Mode is composed. Verified on the Pixel 6: the album list stayed on the same four rows after entering and leaving Stage Mode.
- **Library tab row always fits.** `NeonTabs` no longer scrolls horizontally; tabs share the width by label length, with letter spacing reduced to 0.8sp and single-line ellipsis as a last resort. Verified on the Pixel 6: SONGS ALBUMS ARTISTS PLAYLISTS FOLDERS all render in full.
- **Edge-to-edge deprecations removed.** Dropped `android:statusBarColor` and `android:navigationBarColor` from `themes.xml`; `enableEdgeToEdge()` already handles both.
- **Orientation restriction removed from the manifest.** `android:screenOrientation="sensorLandscape"` is gone, so Android 16 large-screen devices are no longer forced. The runtime lock from `AppSettings.orientation` (default `LANDSCAPE`) still applies, so behaviour on phones is unchanged.
- **Glass and flat icon previews in Settings are tappable.** Both had `onClick = {}`; they now set `glassIcons` and show an active tint.

## versionCode 5 — build 5

The UI is now translatable, with a language picker in Settings.

- **Every user-facing string moved out of Kotlin into `res/values/strings.xml`** — about 180 `string` and `plurals` entries covering the library, Now Playing, Stage Mode, equalizer, backdrops, playlists, settings and the toast messages. Enum labels (`AccentMode`, `VisualizerStyle`, `StageLayout`, `OrientationLock`, `ReplayGainMode`, `SortOrder`, `LibraryTab`) are now resolved through `ui/components/EnumLabels.kt` instead of hardcoded `label` properties.
- **14 translations ship in the APK**: Spanish, Portuguese (Brazil), French, German, Italian, Russian, Polish, Turkish, Hindi, Indonesian, Chinese (Traditional), Chinese (Simplified), Japanese and Korean. Language names are always shown in their own language and are marked `translatable="false"`.
- **Settings → Language** offers *System default* plus the 15 languages. The default is the system language, so nothing changes for existing users. The choice is stored in `AppSettings.language` and mirrored into SharedPreferences by `data/settings/AppLocale.kt`, which `MainActivity.attachBaseContext` applies before any resource is resolved; a change recreates the activity so the whole UI switches immediately.
- Verified on the Pixel 6 (2026-11-24): tapping through the languages in Settings → Language swaps the UI text immediately.

## versionCode 4 — build 4

Fixes a backdrop bug found on the Pixel 6 after build 3.

- **Fixed: switching video backdrops killed video playback until an app restart.** The `AndroidView` hosting the video surface only ran its factory once, so after a switch the `PlayerView` still pointed at the released player and nothing rendered. The view is now keyed on the video URI with `update`/`onRelease`, so the new player is bound on every switch.
- Verified on the Pixel 6 by switching Neon Horizon → Sunset Drift → Grid Run → Neon Horizon and into Stage Mode, measuring frame movement in the backdrop area each time (0.6–2.2 before, 0.000 after a switch on build 3).

## versionCode 3 — build 3

First round of fixes from the TODO list. All verified on the Pixel 6.

- **Backdrop thumbnails are now real poster frames.** Previously every video tile fell back to the static synthwave image because Coil cannot decode a frame from an APK asset URI. Frames are extracted with `MediaMetadataRetriever` from `assets.openFd(...)` and cached as JPGs in `cacheDir`.
- **Video backdrops loop.** `STATE_ENDED` now seeks to 0 and resumes, and the lifecycle observer resumes playback on `ON_START` instead of leaving the player ended.
- **Backdrops picker shows the kind of each tile.** A small `VIDEO` (cyan) or `STILL` (magenta) pill sits in the bottom-left corner.
- **Library tabs no longer clip.** The Folders tab rendered as "FOL" at the right edge; tab spacing and letter spacing were tightened so all five fit.
- **Visualizer idle state.** Paused playback drew every band at its minimum height, which read as a row of dots. Bands below a small floor are now skipped and a faint baseline is drawn instead.
- **Settings → About shows the real build.** Reads `BuildConfig.VERSION_NAME` / `VERSION_CODE`, so it displays `NeonPlayer 1.0.0 (build 3)` instead of a hardcoded "1.0".

## versionCode 2 — build 2

- **Landscape is declared optional.** The activity is still locked to landscape, but the manifest no longer tells Play the app requires a landscape screen, so tablets, Chromebooks and desktop-window devices are not filtered out.
- No behaviour changes.

## versionCode 1 — build 1

- First release: landscape two-pane library and Now Playing, Stage Mode with four layouts, visualizers fed by a PCM audio processor, equalizer with presets, playlists with M3U import/export, queue with drag reorder, glass or flat icons, static and video backdrops, background playback with notification and lock-screen controls.
