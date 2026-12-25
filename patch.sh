#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
TOOLS_DIR="$ROOT_DIR/tools"
DIST_DIR="$ROOT_DIR/dist"

LSPATCH_VERSION="canary-492"
LSPATCH_JAR_NAME="lspatch-v1.2-492-release.jar"
LSPATCH_URL="https://github.com/JingMatrix/LSPatch/releases/download/${LSPATCH_VERSION}/${LSPATCH_JAR_NAME}"
LSPATCH_JAR="$TOOLS_DIR/lspatch.jar"

MORPHE_VERSION="v2.8.0"
MORPHE_JAR_NAME="morphe-desktop-2.8.0-all.jar"
MORPHE_URL="https://github.com/MorpheApp/morphe-desktop/releases/download/${MORPHE_VERSION}/${MORPHE_JAR_NAME}"
MORPHE_JAR="$TOOLS_DIR/morphe-desktop.jar"

MODE="nonroot"
INPUT_APK=""
OUTPUT_PATH=""
INSTALL=0
ADB_SERIAL=""
KEYSTORE=""
KS_PASS=""
KS_ALIAS=""
KS_KEY_PASS=""
DEBUGGABLE=0

USE_HUSHFEED=1
HUSHFEED_DIR="$ROOT_DIR/patches-core"
HUSHFEED_MPP=""
HUSHFEED_REBUILD=0
HUSHFEED_FORCE=0
HUSHFEED_OPTIONS=""
HUSHFEED_EXCLUDES=()

usage() {
  cat <<EOF
Usage:
  ./patch.sh [options] <tiktok.apk>        Build self-contained Lume TikTok APK into dist/
  ./patch.sh --root [options]              Build standalone Xposed/LSPosed (root) release APK into dist/
  ./patch.sh --all [options] <tiktok.apk>  Build both root APK and non-root patched TikTok APK

Options:
  --root                       Build only the root (Xposed/LSPosed) flavor APK
  --all                        Build both root APK and non-root patched TikTok APK
  --glass-only                 Skip bundled patches-core and embed only Liquid Glass UI
  --rebuild-patches            Force rebuilding patches-core .mpp bundle even if one exists
  --hushfeed [dir]             (Legacy alias) Override patches directory (default: ./patches-core)
  --hushfeed-mpp <file>        Use a prebuilt .mpp bundle directly (skips building patches-core)
  --hushfeed-rebuild           (Legacy alias) Force rebuilding patches-core .mpp bundle
  --hushfeed-force             Pass -f (--force) to Morphe CLI for non-matching TikTok versions
  --hushfeed-options <file>    Pass --options-file <file> to Morphe CLI
  --hushfeed-exclude <patch>   Exclude a patch by name (repeatable)
  -o, --output <path>          Custom output path for the patched APK (non-root mode)
  --install                    Install output APK via adb after building
  -s <serial>                  Target adb device serial (used with --install)
  --keystore <path>            Custom signing keystore for LSPatch
  --ks-pass <pass>             Keystore password
  --ks-alias <alias>           Key alias
  --ks-key-pass <pass>         Key password
  --debuggable                 Build patched APK with debuggable flag
  -h, --help                   Show this help message
EOF
}

while [[ $# -gt 0 ]]; do
  case "$1" in
    --root)
      MODE="root"
      shift
      ;;
    --all)
      MODE="all"
      shift
      ;;
    --glass-only)
      USE_HUSHFEED=0
      shift
      ;;
    --rebuild-patches)
      USE_HUSHFEED=1
      HUSHFEED_REBUILD=1
      shift
      ;;
    --hushfeed)
      USE_HUSHFEED=1
      if [[ $# -ge 2 && -n "${2:-}" && "${2:-}" != -* && -d "${2:-}" ]]; then
        HUSHFEED_DIR="$2"
        shift 2
      else
        HUSHFEED_DIR="${HUSHFEED_DIR:-$ROOT_DIR/patches-core}"
        shift
      fi
      ;;
    --hushfeed-mpp)
      USE_HUSHFEED=1
      HUSHFEED_MPP="${2:-}"
      shift 2
      ;;
    --hushfeed-rebuild)
      USE_HUSHFEED=1
      HUSHFEED_REBUILD=1
      shift
      ;;
    --hushfeed-force)
      USE_HUSHFEED=1
      HUSHFEED_FORCE=1
      shift
      ;;
    --hushfeed-options)
      USE_HUSHFEED=1
      HUSHFEED_OPTIONS="${2:-}"
      shift 2
      ;;
    --hushfeed-exclude)
      USE_HUSHFEED=1
      HUSHFEED_EXCLUDES+=("${2:-}")
      shift 2
      ;;
    -o|--output)
      OUTPUT_PATH="${2:-}"
      shift 2
      ;;
    --install)
      INSTALL=1
      shift
      ;;
    -s)
      ADB_SERIAL="${2:-}"
      shift 2
      ;;
    --keystore)
      KEYSTORE="${2:-}"
      shift 2
      ;;
    --ks-pass)
      KS_PASS="${2:-}"
      shift 2
      ;;
    --ks-alias)
      KS_ALIAS="${2:-}"
      shift 2
      ;;
    --ks-key-pass)
      KS_KEY_PASS="${2:-}"
      shift 2
      ;;
    --debuggable)
      DEBUGGABLE=1
      shift
      ;;
    -h|--help)
      usage
      exit 0
      ;;
    -*)
      echo "Unknown option: $1" >&2
      usage >&2
      exit 1
      ;;
    *)
      if [[ -z "$INPUT_APK" ]]; then
        INPUT_APK="$1"
      else
        echo "Unexpected positional argument: $1" >&2
        usage >&2
        exit 1
      fi
      shift
      ;;
  esac
done

if [[ "$MODE" != "root" && -z "$INPUT_APK" ]]; then
  echo "Error: <tiktok.apk> is required for non-root patching." >&2
  usage >&2
  exit 1
fi

if [[ -n "$INPUT_APK" && ! -f "$INPUT_APK" ]]; then
  echo "Error: Input APK not found: $INPUT_APK" >&2
  exit 1
fi

if [[ "$USE_HUSHFEED" -eq 1 ]]; then
  if [[ -n "$HUSHFEED_MPP" ]]; then
    if [[ ! -f "$HUSHFEED_MPP" ]]; then
      echo "Error: Hushfeed .mpp bundle not found: $HUSHFEED_MPP" >&2
      exit 1
    fi
  else
    HUSHFEED_DIR="${HUSHFEED_DIR:-$HOME/hushfeed}"
    if [[ ! -d "$HUSHFEED_DIR" ]]; then
      echo "Error: Hushfeed repo directory not found: $HUSHFEED_DIR" >&2
      exit 1
    fi
  fi
  if [[ -n "$HUSHFEED_OPTIONS" && ! -f "$HUSHFEED_OPTIONS" ]]; then
    echo "Error: Hushfeed options file not found: $HUSHFEED_OPTIONS" >&2
    exit 1
  fi
fi

# Resolve a working JDK 21+ for Gradle (falls back if ~/.gradle/gradle.properties points to a missing JBR)
GRADLE_JAVA_ARGS=()
if [[ -n "${JAVA_HOME:-}" && -d "${JAVA_HOME:-}" && -x "${JAVA_HOME:-}/bin/java" ]]; then
  GRADLE_JAVA_ARGS+=("-Dorg.gradle.java.home=${JAVA_HOME}")
elif [[ -x "$HOME/.jdks/jdk-21/bin/java" ]]; then
  GRADLE_JAVA_ARGS+=("-Dorg.gradle.java.home=$HOME/.jdks/jdk-21")
fi

# Pick java binary for LSPatch & Morphe CLI
JAVA_BIN="java"
if [[ -n "${JAVA_HOME:-}" && -x "${JAVA_HOME:-}/bin/java" ]]; then
  JAVA_BIN="${JAVA_HOME}/bin/java"
elif [[ -x "$HOME/.jdks/jdk-21/bin/java" ]]; then
  JAVA_BIN="$HOME/.jdks/jdk-21/bin/java"
fi

mkdir -p "$DIST_DIR"

PATCH_TMP="$TOOLS_DIR/patch_out"
MORPHE_TMP="$TOOLS_DIR/morphe_tmp"
cleanup() {
  rm -rf "$MORPHE_TMP" "$PATCH_TMP"
}
trap cleanup EXIT

ensure_lspatch() {
  mkdir -p "$TOOLS_DIR"
  if [[ ! -f "$LSPATCH_JAR" ]]; then
    echo "[*] Downloading JingMatrix/LSPatch (${LSPATCH_JAR_NAME})..."
    curl -fSL "$LSPATCH_URL" -o "$LSPATCH_JAR.tmp"
    mv "$LSPATCH_JAR.tmp" "$LSPATCH_JAR"
  fi
}

ensure_morphe() {
  mkdir -p "$TOOLS_DIR"
  if [[ ! -f "$MORPHE_JAR" ]]; then
    echo "[*] Downloading Morphe CLI (${MORPHE_JAR_NAME})..."
    curl -fSL "$MORPHE_URL" -o "$MORPHE_JAR.tmp"
    mv "$MORPHE_JAR.tmp" "$MORPHE_JAR"
  fi
}

build_hushfeed_mpp() {
  if [[ -n "$HUSHFEED_MPP" ]]; then
    return 0
  fi
  local existing
  existing="$(find "$HUSHFEED_DIR/patches/build/release" -maxdepth 1 -name 'patches-*.mpp' -type f 2>/dev/null | sort -V | tail -n1 || true)"
  if [[ -n "$existing" && "$HUSHFEED_REBUILD" -eq 0 ]]; then
    HUSHFEED_MPP="$existing"
    echo "[*] Using existing Hushfeed bundle: $HUSHFEED_MPP"
    return 0
  fi
  echo "[*] Building Hushfeed .mpp bundle in $HUSHFEED_DIR..."
  local android_sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
  if [[ -z "$android_sdk" && -f "$ROOT_DIR/local.properties" ]]; then
    android_sdk="$(grep -E '^sdk\.dir=' "$ROOT_DIR/local.properties" | head -n1 | cut -d= -f2- | sed 's/\\:/:/g' || true)"
  fi
  if [[ -z "$android_sdk" && -d "$HOME/Android/Sdk" ]]; then
    android_sdk="$HOME/Android/Sdk"
  fi
  (cd "$HUSHFEED_DIR" && ANDROID_HOME="$android_sdk" ANDROID_SDK_ROOT="$android_sdk" ./gradlew "${GRADLE_JAVA_ARGS[@]}" :patches:generatePatchesList :patches:buildAndroid)
  HUSHFEED_MPP="$(find "$HUSHFEED_DIR/patches/build/release" -maxdepth 1 -name 'patches-*.mpp' -type f 2>/dev/null | sort -V | tail -n1 || true)"
  if [[ -z "$HUSHFEED_MPP" || ! -f "$HUSHFEED_MPP" ]]; then
    echo "Error: Failed to locate built Hushfeed .mpp bundle under $HUSHFEED_DIR/patches/build/release" >&2
    exit 1
  fi
  echo "[+] Built Hushfeed bundle: $HUSHFEED_MPP"
}

apply_hushfeed() {
  local src_apk="$1"
  local dst_apk="$2"
  ensure_morphe
  build_hushfeed_mpp

  rm -rf "$MORPHE_TMP"
  mkdir -p "$MORPHE_TMP"

  local morphe_args=(
    patch
    -p "$HUSHFEED_MPP"
    -o "$dst_apk"
    -t "$MORPHE_TMP/work"
  )
  if [[ "$HUSHFEED_FORCE" -eq 1 ]]; then
    morphe_args+=(-f)
  fi
  if [[ -n "$HUSHFEED_OPTIONS" ]]; then
    morphe_args+=(--options-file "$HUSHFEED_OPTIONS")
  fi
  if [[ ${#HUSHFEED_EXCLUDES[@]} -gt 0 ]]; then
    for ex in "${HUSHFEED_EXCLUDES[@]}"; do
      morphe_args+=(-d "$ex")
    done
  fi
  morphe_args+=("$src_apk")

  echo "[*] Stage 1/2: Applying Hushfeed patches ($(basename "$HUSHFEED_MPP")) to $(basename "$src_apk")..."
  "$JAVA_BIN" -Xmx3g -jar "$MORPHE_JAR" "${morphe_args[@]}"

  if [[ ! -f "$dst_apk" ]]; then
    echo "Error: Morphe CLI did not produce output APK: $dst_apk" >&2
    exit 1
  fi
  echo "[+] Hushfeed-patched intermediate APK ready: $dst_apk"
}

adb_cmd() {
  if [[ -n "$ADB_SERIAL" ]]; then
    adb -s "$ADB_SERIAL" "$@"
  else
    adb "$@"
  fi
}

VERSION_NAME="$(grep -E 'versionName\s*=' "$ROOT_DIR/module/build.gradle.kts" | head -n1 | sed -E 's/.*"([^"]+)".*/\1/')"
[[ -n "$VERSION_NAME" ]] || VERSION_NAME="dev"

ROOT_OUT="$DIST_DIR/Lume-v${VERSION_NAME}-root-xposed.apk"

if [[ "$MODE" == "root" || "$MODE" == "all" ]]; then
  echo "[*] Building root (Xposed/LSPosed) release APK..."
  (cd "$ROOT_DIR" && ./gradlew "${GRADLE_JAVA_ARGS[@]}" :module:assembleRootRelease)
  ROOT_SRC="$ROOT_DIR/module/build/outputs/apk/root/release/module-root-release.apk"
  cp -f "$ROOT_SRC" "$ROOT_OUT"
  echo "[+] Root Xposed APK: $ROOT_OUT"
fi

if [[ "$MODE" == "nonroot" || "$MODE" == "all" ]]; then
  STAGE_INPUT_APK="$INPUT_APK"
  OUT_LABEL="Lume-v${VERSION_NAME}-nonroot"

  if [[ "$USE_HUSHFEED" -eq 1 ]]; then
    mkdir -p "$TOOLS_DIR"
    HUSHFEED_INTERMEDIATE="$TOOLS_DIR/patches-core-unsigned.apk"
    rm -f "$HUSHFEED_INTERMEDIATE"
    apply_hushfeed "$INPUT_APK" "$HUSHFEED_INTERMEDIATE"
    STAGE_INPUT_APK="$HUSHFEED_INTERMEDIATE"
  else
    OUT_LABEL="Lume-GlassOnly-v${VERSION_NAME}-nonroot"
  fi

  ensure_lspatch

  echo "[*] Building non-root embedded module release APK..."
  (cd "$ROOT_DIR" && ./gradlew "${GRADLE_JAVA_ARGS[@]}" :module:assembleNonrootRelease)
  NONROOT_MOD_APK="$ROOT_DIR/module/build/outputs/apk/nonroot/release/module-nonroot-release.apk"

  rm -rf "$PATCH_TMP"
  mkdir -p "$PATCH_TMP"

  LSPATCH_ARGS=(
    "$STAGE_INPUT_APK"
    -o "$PATCH_TMP"
    -m "$NONROOT_MOD_APK"
    -l 2
    -f
  )
  if [[ -n "$KEYSTORE" ]]; then
    LSPATCH_ARGS+=(-k "$KEYSTORE" "$KS_PASS" "$KS_ALIAS" "$KS_KEY_PASS")
  fi
  if [[ "$DEBUGGABLE" -eq 1 ]]; then
    LSPATCH_ARGS+=(-d)
  fi

  if [[ "$USE_HUSHFEED" -eq 1 ]]; then
    echo "[*] Stage 2/2: Embedding Lume (non-root, -l 2) via LSPatch..."
  else
    echo "[*] Patching $(basename "$STAGE_INPUT_APK") with Lume (embedded, non-root, -l 2)..."
  fi
  "$JAVA_BIN" -jar "$LSPATCH_JAR" "${LSPATCH_ARGS[@]}"

  PATCHED_FILE="$(find "$PATCH_TMP" -maxdepth 1 -name '*.apk' -type f | head -n1)"
  if [[ -z "$PATCHED_FILE" || ! -f "$PATCHED_FILE" ]]; then
    echo "Error: LSPatch did not produce an output APK in $PATCH_TMP" >&2
    exit 1
  fi

  if [[ -n "$OUTPUT_PATH" ]]; then
    NONROOT_OUT="$OUTPUT_PATH"
    mkdir -p "$(dirname "$NONROOT_OUT")"
  else
    BASE_NAME="$(basename "$INPUT_APK" .apk)"
    NONROOT_OUT="$DIST_DIR/${BASE_NAME}-${OUT_LABEL}.apk"
  fi
  mv -f "$PATCHED_FILE" "$NONROOT_OUT"
  rm -rf "$PATCH_TMP"
  if [[ "$USE_HUSHFEED" -eq 1 ]]; then
    rm -f "$TOOLS_DIR/hushfeed-unsigned.apk"
  fi
  echo "[+] Non-root patched TikTok APK: $NONROOT_OUT"
fi

if [[ "$INSTALL" -eq 1 ]]; then
  if [[ "$MODE" == "root" ]]; then
    echo "[*] Installing root Xposed APK via adb..."
    adb_cmd install -r "$ROOT_OUT"
  elif [[ "$MODE" == "nonroot" || "$MODE" == "all" ]]; then
    echo "[*] Installing non-root patched TikTok APK via adb..."
    echo "    Note: If official TikTok is installed, Android requires uninstalling it first due to different signature."
    adb_cmd install -r "$NONROOT_OUT"
  fi
fi

echo "[✓] Done!"
