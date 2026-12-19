# NeonPlayer — TODO

Deferred work. Nothing here is in progress; pick items up when there is a reason to cut a new build.

## Open

- [ ] **Save to file is blocked by MediaProvider.** The button, the consent prompt and the write path are in place, but on the Pixel 6 (Android 16) `ContentResolver.update` on a MediaStore audio row is refused: logcat shows `MediaProvider: Ignoring mutation of title/artist/album/track from com.neonplayer`, the update returns 0 rows, and the app shows "This file can't be written to". `MediaStore.createWriteRequest` grants the prompt but does not unlock metadata columns for an app that does not own the file. Options: request MANAGE_EXTERNAL_STORAGE (Play policy risk), or write tags through a SAF tree the user grants and rewrite the file bytes (needs an ID3/FLAC/Vorbis writer). Not released.

- [x] **Verify vc12 on device.** Verified on the Pixel 6 (2026-11-30) after re-pairing on port 46111: (1) Stage Mode auto-sizes long titles — "Skeptik (feat. Blaze Ya Dead Homie, Jamie Madrox & Intrinzik) - Cemetery Home [prod. Intrinzik & Stir Crazy]" and "Intrinzik (feat. Joe Black, THC the Oddity & Skeptik) - Straight to Hell [prod. Stir Crazy & Intrinzik]" both wrap onto two lines at full size with no ellipsis; (2) with "Colors from album art" on, the Underground Hustlin 70 green cover produces green bars and a green NOW PLAYING dot, matching the art instead of the previous hue shift; (3) the Custom accent shows Primary hue and Secondary hue sliders with numeric fields (190 / 315) and the whole UI follows them live.

## Written in versionCode 15 (built, NOT yet verified on the Pixel 6)

- [ ] Scroll grab strip between the two settings columns
- [ ] **Save to file is blocked by MediaProvider.** Added a Storage access toggle (Settings, Library) that opens the All files access page, plus a "Storage access needed" dialog on failure. Verified on the Pixel 6 (2026-12-18): with `MANAGE_EXTERNAL_STORAGE` granted (`Uid mode: allow`), `contentResolver.update` still logs `MediaProvider: Ignoring mutation of title/artist/album/track from com.neonplayer` and MediaStore keeps the old value. The permission alone does not unlock metadata columns. Next step is a SAF folder grant or writing tags directly to the file bytes.
- [x] Sliders revert and release the gesture when the drag turns vertical (all NeonSlider call sites: hue, dim, sensitivity, EQ bands, now-playing)
- [ ] Whole UI fades while dragging the backdrop hue
- [ ] Fireflies loop without jumping

## Done in versionCode 14 (verified on the Pixel 6)

- [x] Tag editing with arrow navigation that saves and advances
- [x] Forest backdrop as an alpha mask over a colour layer

## Done in versionCode 13 (tested by the user on the Pixel 6)

- [x] Album-art colours handle white, black/grey and teal covers
- [x] Custom accent "Colors from album art" toggle recolours the whole theme

## Done in versionCode 12 (verified on the Pixel 6)

- [x] **Stage Mode long names shrink to fit.** `ui/components/AutoSizeText.kt` holds the style size until overflow, then steps down 1sp to a floor (title 16sp, artist 11sp, album 10sp).
- [x] **Album-art colours no longer hue-shift to green.** `ArtPalette.kt` picked the second accent from zero-weight buckets, so `maxByOrNull` returned the lowest-index empty bucket (~105°, green). Now only weighted buckets qualify, with a deterministic +120° fallback.
- [x] **Custom accent with hue sliders and numeric entry.** `AccentMode.CUSTOM`, `customHuePrimary` / `customHueSecondary` persisted, `paletteFor` builds the palette from them.

## Done in versionCode 11 (verified on the Pixel 6)

- [x] **Seam for a future paid theme expansion, without on-disc DLC.** `AppSettings.accent` is now a String id instead of an enum, `domain/expansion/ThemeExpansion.kt` discovers installed add-on packages by the `com.neonplayer.expansion.` prefix and reads their accent from manifest meta-data, and `ui/theme/ExpansionPalette.kt` resolves an id to a palette with a Cyan fallback. Settings renders one chip per installed expansion after the built-in ones. With no add-on installed the UI is unchanged. Verified on the Pixel 6 (2026-11-25): the accent row shows only "Cyan-dominant" and "Magenta-dominant". Contract and Play declaration changes are documented in `docs/premium-theme.md`.

## Done in versionCode 10 (verified on the Pixel 6)

- [x] **Long album names were truncated in the album header.** `GroupedList.kt` capped both the title and subtitle at `maxLines = 1` with ellipsis regardless of expansion state, so long album names were cut off even with the album open. Both now use `maxLines = Int.MAX_VALUE` with `TextOverflow.Clip` when expanded, and keep the single-line ellipsis when collapsed. Verified on the Pixel 6 (2026-11-25): "Abominationz (Monoxide) [Explicit]" wraps onto two lines when expanded, with the track-count badge alongside.

## Done in versionCode 9 (verified on the Pixel 6)

- [x] **Multi-artist albums no longer split per artist.** `LibraryRepository.albums()` grouped by `"album|albumArtist"`, and `groupArtist` falls back to the per-track artist when the `albumArtist` tag is missing, so a multi-artist album without that tag produced one entry per track artist. Grouping is now by album name first, splitting only when more than one distinct non-blank `albumArtist` is present. Verified on the Pixel 6 (2026-11-25): "Year Of The Sword (Bonus…)" shows 10 tracks and "Year Of The Sword [CD1]" shows 19 tracks, both labelled "Various Artists" — merged, not fragmented. Two genuinely different albums that share a name ("Phenomenon" by Thousand Foot Krutch and an untagged "Phenomenon") correctly stay apart.
- [x] **"Various Artists" label** when no track carries an `albumArtist` tag and the track artists differ. New string `album_various_artists`, translated into all 14 locales.

## Won't fix — Play Console edge-to-edge warnings

Both warnings are advisory ("User experience"), do not block review or rollout, and cannot both be cleared at once.

- **"Edge-to-edge may not display for all users"** asks for a visible `enableEdgeToEdge()` call in the dex. R8 inlines the Kotlin extension into `MainActivity.onCreate`, so the scanner cannot see it. `-keep` rules in `app/proguard-rules.pro` did not prevent the inlining; `dexdump` on the vc8 bundle shows no `ComponentActivity.enableEdgeToEdge` method, only the `enableEdgeToEdge$lambda$1` name.
- **"Deprecated APIs or parameters for edge-to-edge"** narrowed from four locations on vc7 (`mj0.b`, `oj0.b`, `qj0.b`, `u2.m`) to one on vc8: `u2.m`. Disassembly shows `u2.m` is `const/4 v0, #1` followed by `setLayoutInDisplayCutoutMode`, i.e. `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` set by `androidx.activity.EdgeToEdgeApi28.adjustLayoutInDisplayCutoutMode` — inside `enableEdgeToEdge()` itself.

The two are mutually exclusive: clearing the second means dropping `enableEdgeToEdge()` for `WindowCompat.setDecorFitsSystemWindows(window, false)`, which brings the first back because Play's scanner does not recognise that call. Insets are genuinely handled (`WindowInsets.safeDrawing` on the main content, `imePadding()` on the root), verified visually on the Pixel 6, so there is no user-facing defect behind either warning. Leave both.

## Done in versionCode 7 (verified on the Pixel 6)

- [x] **Keyboard covers the search field.** Reported by a tester: "The keyboard covers the text field making it hard to see what to type." The root content in `NeonPlayerApp` now applies `imePadding()`. Verified: the filter field stays fully visible with the keyboard open and typed text renders with the cursor.
- [x] **Missing button in the now-playing transport row.** Reported by the same tester. `TransportRow` needs 318dp but the panel is about 289dp wide in landscape, so the repeat button was clipped off the right edge. The row now measures with `BoxWithConstraints` and scales all six buttons proportionally (floor 62%) when it would overflow. Verified: all six buttons render.

## Done in versionCode 8 (verified on the Pixel 6)

- [x] **Play Console still reported both edge-to-edge warnings on build 7.** "Edge-to-edge may not display for all users" fired because R8 inlined `enableEdgeToEdge()` into `MainActivity.onCreate`, so Play's dex scanner could not see the call; `proguard-rules.pro` now keeps `androidx.activity.EdgeToEdge*` to block the inlining, and the built APK contains `enableEdgeToEdge` plus the `EdgeToEdgeApi*` classes. "Deprecated APIs or parameters" — removed the deprecated `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` from `applyCutoutMode()` and switched the theme's cutout mode from `shortEdges` to `always`. The remaining `setStatusBarColor`/`setNavigationBarColor` refs are inside `enableEdgeToEdge()` itself (AndroidX) and are advisory per Google. Confirming the warnings clear needs a Play upload.

## Done in versionCode 6 (verified on the Pixel 6)

- [x] **Playback error popup on app launch.** `restoreQueue()` re-added saved queue entries without checking the media URI was still readable, so a stale entry raised `ERROR_CODE_IO_NO_PERMISSION` and surfaced as a "Source error" popup. Restored tracks are now filtered through `isReadable()` on the IO dispatcher. Verified: `state=ERROR` count 0 and no `ExoPlayerImplInternal` exceptions after a cold start.
- [x] **Library scroll position is lost when leaving Stage Mode.** The main content is wrapped in a `SaveableStateHolder` in `NeonPlayerApp`, so the lazy list states survive while Stage Mode is composed. Verified: the album list stayed on the same four rows after entering and leaving Stage Mode.
- [x] **Library tab row clips on narrower screens.** `NeonTabs` no longer scrolls horizontally; tabs share the width by label length, letter spacing is 0.8sp, and single-line ellipsis is the last resort. Verified: SONGS ALBUMS ARTISTS PLAYLISTS FOLDERS all render in full.
- [x] **Glass and flat icon previews in Settings were inert.** Both had `onClick = {}` at SettingsScreen.kt:211 and :217; they now set `glassIcons` and show an active tint. The `NeonSwitch` above them always worked.
- [x] **Play Console "For your next release" warnings.**
  - [x] *Edge-to-edge may not display for all users.* `enableEdgeToEdge()` is called at `MainActivity.kt:69` and the main content already applies `WindowInsets.safeDrawing`.
  - [x] *Deprecated APIs or parameters for edge-to-edge.* Removed `android:statusBarColor` and `android:navigationBarColor` from `res/values/themes.xml`.
  - [x] *Remove resizability and orientation restrictions for large screen devices.* Removed `android:screenOrientation="sensorLandscape"` from `AndroidManifest.xml`; the runtime lock from `AppSettings.orientation` (default `LANDSCAPE`) still applies on phones.

## Done in versionCode 5 (verified on the Pixel 6)

- [x] **UI was English-only and hardcoded in Kotlin.** All user-facing text now lives in `res/values/strings.xml` (about 180 `string`/`plurals` entries) and 14 locale folders: `values-es`, `values-pt-rBR`, `values-fr`, `values-de`, `values-it`, `values-ru`, `values-pl`, `values-tr`, `values-hi`, `values-id`, `values-zh-rTW`, `values-zh-rCN`, `values-ja`, `values-ko`.
- [x] **No way to pick a language.** Settings → Language now lists *System default* plus the 15 languages. `AppSettings.language` (empty = system) is persisted by `SettingsRepository`, mirrored into SharedPreferences by `data/settings/AppLocale.kt`, applied in `MainActivity.attachBaseContext`, and a change recreates the activity.
- [x] Verified on the Pixel 6 (2026-11-24): tapping through the languages in Settings → Language swaps the UI text immediately.

## Done in versionCode 3 and 4 (verified on the Pixel 6)

- [x] **Folders tab is clipped** in the landscape library tab row (rendered as "FOL" at the right edge in vc2). Fixed in `ui/components/Inputs.kt`: `NeonTabs` row spacing 14dp → 10dp and tab label letter spacing 1.2sp, so all five tabs fit without clipping.
- [x] **Visualizer idle state looked like a dotted line.** Fixed in `ui/visualizer/Visualizer.kt`: `drawBars` skips bands below a 0.015 floor and draws a single faint baseline when the level is ~0, instead of minimum-height bars. Not a seek-bar bug — the seek bar renders correctly.
- [x] **All three bundled video thumbnails looked identical** in the Backdrops picker. Fixed in `ui/backdrop/BackdropCatalog.kt`: `BackdropOption` carries `assetFile`, and `posterFor(context, assetFile)` extracts a frame with `MediaMetadataRetriever` from `assets.openFd(...)` and caches it as a JPG in `cacheDir`. `BackdropThumbnail` (`ui/backdrop/Backdrop.kt`) loads that poster via `AsyncImage(File(path))` on the IO dispatcher and only falls back to `StaticBackdrop` if extraction fails.
- [x] **Video backdrop played once and then stopped**, including in Stage Mode. Fixed in `ui/backdrop/Backdrop.kt`: `VideoBackdrop` now has a player listener (`STATE_ENDED` → `seekTo(0)` + `play()`, `onRenderedFirstFrame` → `rendered = true`, `onPlayerError` → `rendered = false`) plus a lifecycle observer that pauses on `ON_STOP` and resumes on `ON_START`. Looping confirmed in the main player and in Stage Mode.
- [x] **Settings → About showed a hardcoded "NeonPlayer 1.0".** Fixed in `ui/settings/SettingsScreen.kt`: reads `BuildConfig.VERSION_NAME` / `VERSION_CODE` (with `buildFeatures.buildConfig = true`), so it now shows `NeonPlayer 1.0.0 (build 3)`.
- [x] **Backdrops picker gave no hint whether a tile is a picture or a video.** Added a small `STILL` / `VIDEO` pill in the bottom-start corner of every tile in `ui/settings/BackdropPickerScreen.kt` (cyan for video, magenta for still).
- [x] **Switching backdrops froze every video until an app restart** (reported on the Pixel 6, vc3). Fixed in `ui/backdrop/Backdrop.kt`: the `AndroidView` factory only runs once, so after a switch the `PlayerView` still held the old, released player and nothing rendered. The view is now keyed on the URI with `update = { it.player = exo }` and `onRelease = { it.player = null }`, and the `viewHolder` state was removed. Verified by switching Neon Horizon → Sunset Drift → Grid Run → Neon Horizon and back into Stage Mode, each confirmed moving by frame diff.

## Play Store

- [ ] Data safety form (no data collected or shared).
- [ ] Content rating questionnaire (Utility/Productivity, all "No" → ESRB Everyone / PEGI 3).
- [ ] Target audience: 13–15, 16–17, 18+ only; no under-13 boxes.
- [ ] Ads declaration: No.
- [ ] Closed testing (Alpha): add 12 testers and keep them opted in for 14 continuous days, then apply for production.

## Known limitations (documented, not planned)

- Crossfade is fade-out/fade-in, not an overlapping mix.
- "Edit tags" displays tags but does not write them back.
- Visualizer can lead the audio by roughly 100–200 ms.
