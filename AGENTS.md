# AGENTS.md

Guidance for AI coding agents working in the **LiquidTikTok** repository.

## Repository Overview

LiquidTikTok is an LSPosed / Xposed module (`com.wolly.liquidtiktok`) that replaces TikTok's bottom navigation bar, feed top tab bar, and video seekbar with iOS-style Liquid Glass Compose UI powered by [AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass).

### Key Modules & Files

- `module/` — LiquidTikTok LSPosed module
  - `module/build.gradle.kts` — Module config (`minSdk = 24`, `compileSdk = 37`, `versionCode`/`versionName`)
  - `module/src/main/java/com/wolly/liquidtiktok/MainHook.kt` — `IXposedHookLoadPackage` entry point targeting `com.zhiliaoapp.musically` and `com.ss.android.ugc.trill`; hooks `com.ss.android.ugc.aweme.main.MainActivity`, attaches `PopupWindow` overlays, captures `PixelCopy` + `SurfaceView` backdrops, collapses bottom spacers, and tracks seekbar touches
  - `module/src/main/java/com/wolly/liquidtiktok/LiquidTikTokBar.kt` — Compose UI (`LiquidTikTokBar`, `LiquidTikTokTopBar`, `LiquidTikTokSeekBar`) using `backdrop` (`SliceBackdrop` / `drawBackdrop`)
  - `module/src/main/java/com/wolly/liquidtiktok/LiquidConfig.kt` — Config model, `XSharedPreferences`, and `PrefsProvider` (`content://com.wolly.liquidtiktok.prefs/config`) for live settings updates
  - `module/src/main/java/com/wolly/liquidtiktok/SettingsActivity.kt` — Module settings UI
  - `module/src/main/java/com/wolly/liquidtiktok/Icons.kt` — Fallback vector icons
- `backdrop/` — Liquid Glass Compose rendering library (upstream `AndroidLiquidGlass`)
- `app/`, `androidApp/`, `iosApp/` — Upstream catalog/sample modules

## Build, Install & Debug Commands

Run from the repository root (`LiquidTikTok/`):

```bash
# Build root (Xposed/LSPosed) debug APK
./gradlew :module:assembleRootDebug

# Build root (Xposed/LSPosed) release APK into dist/
./patch.sh --root

# Build non-root embedded module & patch a TikTok APK via JingMatrix/LSPatch into dist/
./patch.sh <path-to-tiktok.apk>

# Build combined Hushfeed (Morphe) + LiquidTikTok (LSPatch) non-root TikTok APK
./patch.sh --hushfeed <path-to-tiktok.apk>

# Options for Hushfeed integration:
#   --hushfeed [dir]            Path to Hushfeed clone (default: ~/hushfeed)
#   --hushfeed-mpp <file>       Use a prebuilt Hushfeed .mpp bundle
#   --hushfeed-rebuild          Force rebuild of Hushfeed .mpp
#   --hushfeed-force            Pass -f to Morphe CLI for version mismatch
#   --hushfeed-options <file>   Pass --options-file to Morphe CLI
#   --hushfeed-exclude <patch>  Exclude a Hushfeed patch (repeatable)

# Build both root Xposed APK and non-root patched TikTok APK
./patch.sh --all <path-to-tiktok.apk>

# Install root debug APK and restart TikTok
adb install -r module/build/outputs/apk/root/debug/module-root-debug.apk
adb shell am force-stop com.zhiliaoapp.musically
adb shell monkey -p com.zhiliaoapp.musically -c android.intent.category.LAUNCHER 1

# Inspect module logs
adb logcat -d -s LiquidTikTok
```

### Flavors & In-App Settings
- `root` (`BuildConfig.IS_NONROOT = false`) — standalone Xposed/LSPosed module with launcher `SettingsActivity` and `PrefsProvider`.
- `nonroot` (`BuildConfig.IS_NONROOT = true`) — embedded module bundled inside TikTok via `patch.sh` (JingMatrix/LSPatch `-l 2`), storing settings in TikTok's `MODE_PRIVATE` `SharedPreferences` (`liquid_tiktok_embedded_prefs`).
- `SettingsHook.kt` adds a **"Patches"** entry in TikTok's Settings screen (`SettingContainerActivity`), opening standalone `SettingsActivity` in `root` mode or an in-app Compose overlay (`useDrawablePreview = false`) in `nonroot` mode.

## Architecture & Important Conventions

1. **Never trust obfuscated 3-letter TikTok resource IDs without validation**
   - IDs such as `oxr`, `oql`, `oqq`, `va8`, `dw4`, `xt7`, `cj3`, `cpb`, `wxz`, `ctn`, `cph`, `kgd`, `kay`, `lkd`, and `lkk` rotate across TikTok versions (`47.4.3`, `47.8.3`, `47.9.3`) and may still resolve to unrelated views in `resources.arsc`.
   - Always validate ID matches structurally (`isValidBottomBar`, `isValidSearchBtn`, `isSpacerLike`, ancestor checks for `oqq`/`va8`) and preserve structural fallbacks (`findBottomBarStructural`, `findSearchBtnStructural`, `collapseBottomSpacers`).
   - Unobfuscated IDs (`view_pager_layout_wrapper`, `viewpager_container`, `video_seek_bar`, `widget_container`, `top_widget_container`) are stable across versions.

2. **Avoid `javaClass == View::class.java` assumptions for TikTok spacers**
   - Some TikTok tabs (e.g., Inbox `cne`) use `View` subclasses or empty containers for bottom spacing. Use capability/type checks (`!is ViewGroup && !is TextView && !is ImageView && !isClickable` or `isSpacerLike`) rather than exact class equality.

3. **Backdrop & Touch Handling**
   - Window `PixelCopy` does not capture `SurfaceView` video layers; `collectIntersectingSurfaceViews` composites `SurfaceView` frames beneath the UI `PixelCopy` bitmap.
   - `seekPopupWindow` is pass-through (`isTouchable = false`); `decorView.dispatchTouchEvent` tracks `ACTION_DOWN` / `ACTION_MOVE` / `ACTION_UP` / `ACTION_CANCEL` around `video_seek_bar` screen bounds so parent gesture interception does not prematurely end the dragging state.

4. **Git Hygiene**
   - `origin` points to `https://github.com/WollyDev24/LiquidTikTok` (`main`); `upstream` points to `https://github.com/Kyant0/AndroidLiquidGlass`.
   - Do not commit `.apk` binaries, `build/` outputs, or `local.properties`.
