<p align="center">
  <img src="icons/Lume%20Full.svg" width="96" height="96" alt="Lume icon" />
</p>

<h1 align="center">Lume</h1>

<p align="center">
  A redesigned TikTok experience for Android with frosted <strong>Liquid Glass</strong> menus, tablet split-screen layouts, and built-in ad &amp; privacy tweaks.
</p>

<p align="center">
  <a href="https://github.com/WollyDev24/Lume/releases"><strong>Download from Releases</strong></a>
</p>

---

## What It Does

- **Liquid Glass Look** — Replaces TikTok's bottom bar, top feed tabs (*Following* / *For You* & Search), and video progress bar with smooth, frosted glass that softly blurs whatever is playing behind it.
- **Built for Tablets & Samsung DeX** — Moves the navigation bar to a sleek side rail (Auto, Left, Right, or Bottom) and splits your profile page into two clean halves: your info, fading banner, highlights, and tabs on the left, with your full-height video grid on the right.
- **Cleaner, Smarter TikTok** — Hide ads and sponsored posts, download videos, control playback, protect your privacy, customize your feed, and more — all included out of the box.
- **Easy In-App Settings** — Everything lives inside TikTok under **Settings and privacy → Lume**. Search any setting instantly, use the resizable split-screen layout on larger screens, and back up or restore your preferences in one tap.

---

## How to Download & Install

Grab the latest build from the **[Releases page](https://github.com/WollyDev24/Lume/releases)**. Works on **Android 7.0 and newer**.

### For Most People (No Root Required)

1. Uninstall the Play Store version of TikTok first *(Android requires this because the app signature is different)*.
2. Download the latest **non-root** `.apk` from [Releases](https://github.com/WollyDev24/Lume/releases) and tap it to install.
3. Open TikTok → **Profile** → **Menu (`☰`)** → **Settings and privacy** → **Lume**.

### For Rooted Phones & Tablets (LSPosed)

1. Download the **root-xposed** `.apk` from [Releases](https://github.com/WollyDev24/Lume/releases) and install it.
2. Open **LSPosed Manager**, enable **Lume**, and select **TikTok**.
3. Force-close TikTok and open it again.

---

<details>
<summary><strong>Building from source (Developers)</strong></summary>

<br />

#### Requirements
- JDK 17+ and Android SDK
- Host app: TikTok (`com.zhiliaoapp.musically` or `com.ss.android.ugc.trill`)
- Root flavor only: rooted device with **LSPosed** (API 82+)

#### Using `patch.sh`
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

#### Project Structure
- `module/` — Lume Xposed/embedded module (`MainHook`, `LiquidTikTokBar`, `LiquidConfig`, `ProfileSplitHook`, `SettingsHook`, `SettingsActivity`, `LumePatchStore`)
- `patches-core/` — Self-contained bundled TikTok patches and extensions (includes `LumePatches.java` facade)
- `backdrop/` — Liquid Glass Compose backdrop rendering library (from AndroidLiquidGlass)
- `icons/` — Source vector icons (`Lume Full.svg`, `Lume BG.svg`, `Lume FG.svg`, `Lume Mono.svg`)
- `patch.sh` — Unified build & patch script for non-root, glass-only, and root flavors
- `app/` — Upstream sample/catalog components

</details>

---

## Credits & License

- Liquid Glass rendering powered by [Kyant0/AndroidLiquidGlass](https://github.com/Kyant0/AndroidLiquidGlass).
- Bundled patch suite & extensions derived from [SysAdminDoc/hushfeed](https://github.com/SysAdminDoc/hushfeed) (GPL-3.0).
- Non-root APK embedding powered by [JingMatrix/LSPatch](https://github.com/JingMatrix/LSPatch) and [MorpheApp](https://github.com/MorpheApp).
- Repository licensed under the [Apache License 2.0](LICENSE) (see [patches-core/LICENSE](patches-core/LICENSE) for GPL-3.0 terms covering bundled patches).
