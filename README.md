<p align="center">
  <img src="icons/Lume%20Full.svg" width="96" height="96" alt="Lume icon" />
</p>

<h1 align="center">Lume</h1>

<p align="center">
  Liquid Glass UI, tablet &amp; DeX split-pane layouts, and self-contained TikTok patches — available both as a <strong>non-root patched APK</strong> (via LSPatch) and as a <strong>root Xposed / LSPosed module</strong>.
</p>

---

## Features

### Liquid Glass UI
- **Floating Navigation Bar & Tablet Side Rail**
  - Real-time backdrop blur, lens refraction, chromatic aberration, and elastic mercury stretch transitions.
  - Adaptive orientation: bottom pill bar on phones, vertical side rail (`Auto`, `Left`, `Right`, or `Bottom`) on tablets and DeX.
  - Stays visible behind the Quick Panel and unfocused desktop windows.
  - `0.5×` hardware-downscaled `PixelCopy` with direct zero-copy fast path (when no `SurfaceView` intersects) and `SurfaceView` video layer compositing for responsive blur while scrolling.
  - Native TikTok icon extraction, profile photo avatar support, haptic ticks, configurable notification badge modes (*Intro → Dot*, *Counter*, *Dot*), and Home tab re-tap refresh guard.
- **Liquid Glass Top Feed Bar**
  - Matching frosted glass capsules behind *Following* / *For You* and the *Search* button.
- **Liquid Glass Video Seekbar**
  - Minimal resting track that expands into a refractive glass droplet while scrubbing.

### Tablet & DeX Optimizations
- **Split-Pane Profile Layout**
  - Left pane: profile info, top-anchored radial-fade banner, toolbar buttons, fading Highlights strip, and a horizontal sidebar tab rail synced live with TikTok's profile tabs.
  - Right pane: clean, full-height video grid with dead top spacing removed.
- **Adaptive Launcher Icon**
  - Custom `Lume` vector icons with `BG`, `FG`, and `Mono` layers for Android themed icons.

### Material You Expressive Settings UI
- Opens right inside TikTok via the **`Lume ›`** entry in *Settings and privacy* (no separate app or duplicate settings row).
- **Responsive 2-Pane Split Layout** on screens `≥ 720dp` with an interactive **draggable resize handle** (persisted ratio, double-tap to reset).
- **Right-Pane Material You Dialogs** (`Choice`, `Checklist`, `Text/Number Input`, `Backup Export/Import`, `Confirm`) keep the left sidebar visible and usable.
- **Unified Live Search** across Liquid Glass options and all bundled patch categories.
- **Native JSON Backup & Restore** (*Data & Diagnostics → Backup & Restore*) with Export (Copy/Share), Import (Paste & validate), Undo Last Restore, and Reset All Patch Settings.
- **About Tab** displaying app/build info, host TikTok version, and open-source credits.

### Self-Contained Bundled Patches (`patches-core/`)
- Feed filtering, ad & sponsored post removal, downloads, playback controls, privacy guards, region/SIM options, comments, inbox, share tools, interface tweaks, screen time, and diagnostics — bundled directly in this repository with no external repo required.
- The legacy competing glass navigation bar has been removed so Lume's Liquid Glass bar is the single navigation UI.

---

## Requirements

- **Android**: 7.0+ (`minSdk 24`)
- **Host App**: TikTok (`com.zhiliaoapp.musically` or `com.ss.android.ugc.trill`)
- **Build Environment**: JDK 17+ / Android SDK (for building from source via `patch.sh`)
- **Root flavor only**: Rooted device with **LSPosed** (API 82+)

---

## Building with `patch.sh`

Run from the repository root:

```bash
# Build self-contained non-root patched TikTok APK (uses bundled ./patches-core)
./patch.sh <path-to-tiktok.apk>

# Force rebuild of the bundled patches-core .mpp before patching
./patch.sh --rebuild-patches <path-to-tiktok.apk>

# Non-root build with Liquid Glass UI only (skip bundled patches-core)
./patch.sh --glass-only <path-to-tiktok.apk>

# Build standalone root Xposed / LSPosed release APK into dist/
./patch.sh --root

# Build both root APK and non-root patched TikTok APK
./patch.sh --all <path-to-tiktok.apk>

# Build and install directly via adb (optional -s <serial>)
./patch.sh --install -s <serial> <path-to-tiktok.apk>
```

Outputs are written to `dist/`:
- Non-root: `dist/<tiktok>-Lume-v<version>-nonroot.apk`
- Glass-only: `dist/<tiktok>-Lume-GlassOnly-v<version>-nonroot.apk`
- Root: `dist/Lume-v<version>-root-xposed.apk`

For quick root debug builds:
```bash
./gradlew :module:assembleRootDebug
```

---

## Installation

### Non-Root (Patched APK)
1. Build with `./patch.sh <path-to-tiktok.apk>`.
2. Install the output APK from `dist/` (note: switching from an official Play Store APK requires uninstalling it first due to signature differences).
3. Open TikTok → **Profile** → **Menu** → **Settings and privacy** → **`Lume ›`**.

### Root (LSPosed / Xposed)
1. Build with `./patch.sh --root` (or `./gradlew :module:assembleRootDebug`) and install the APK.
2. Open **LSPosed Manager** → **Modules** → enable **Lume** and check **TikTok** in its scope.
3. Force-stop TikTok and reopen it.
4. Customize live from the **Lume** launcher app or inside TikTok's *Settings and privacy*.

---

## Project Structure

- `module/` — Lume Xposed/embedded module (`MainHook`, `LiquidTikTokBar`, `LiquidConfig`, `ProfileSplitHook`, `SettingsHook`, `SettingsActivity`, `LumePatchStore`)
- `patches-core/` — Self-contained bundled TikTok patches and extensions (includes `LumePatches.java` facade)
- `backdrop/` — Liquid Glass Compose backdrop rendering library (from AndroidLiquidGlass)
- `icons/` — Source vector icons (`Lume Full.svg`, `Lume BG.svg`, `Lume FG.svg`, `Lume Mono.svg`)
- `patch.sh` — Unified build & patch script for non-root, glass-only, and root flavors
- `app/` — Upstream sample/catalog components

---

## Credits & License

- Liquid Glass rendering powered by [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass).
- Bundled patch suite & extensions derived from [SysAdminDoc/hushfeed](https://github.com/SysAdminDoc/hushfeed) (GPL-3.0).
- Non-root APK embedding powered by [JingMatrix/LSPatch](https://github.com/JingMatrix/LSPatch) and [MorpheApp](https://github.com/MorpheApp).
- Repository licensed under the [Apache License 2.0](LICENSE) (see `patches-core/LICENSE` for GPL-3.0 terms covering bundled patches).
