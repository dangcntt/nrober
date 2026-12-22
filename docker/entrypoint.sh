#!/usr/bin/env bash
set -euo pipefail

PROJECT_PATH="/workspace/GameProject/DragonBoy"
BUILD_TARGET="${BUILD_TARGET:-StandaloneWindows64}"
CUSTOM_BUILD_PATH="${CUSTOM_BUILD_PATH:-/workspace/Builds/Win64/DragonBoy.exe}"
SCRIPTING_BACKEND="${SCRIPTING_BACKEND:-}"
BUILD_VERSION="${BUILD_VERSION:-1.0.0}"
ANDROID_VERSION_CODE="${ANDROID_VERSION_CODE:-1}"

if [[ -z "${SCRIPTING_BACKEND}" ]]; then
  if [[ "${BUILD_TARGET}" == "iOS" || "${BUILD_TARGET}" == "Android" ]]; then
    SCRIPTING_BACKEND="IL2CPP"
  else
    SCRIPTING_BACKEND="Mono2x"
  fi
fi

mkdir -p "$(dirname "${CUSTOM_BUILD_PATH}")"
mkdir -p /root/.local/share/unity3d/Unity

AUTH_ARGS=()
if [[ -f /license/Unity_lic.ulf ]]; then
  cp /license/Unity_lic.ulf /root/.local/share/unity3d/Unity/Unity_lic.ulf
  echo "[unity-docker] Using license file /license/Unity_lic.ulf"
elif [[ -n "${UNITY_LICENSE:-}" ]]; then
  printf '%s' "${UNITY_LICENSE}" > /root/.local/share/unity3d/Unity/Unity_lic.ulf
  echo "[unity-docker] Using license from UNITY_LICENSE env"
elif [[ -n "${UNITY_EMAIL:-}" && -n "${UNITY_PASSWORD:-}" ]]; then
  AUTH_ARGS+=(-username "${UNITY_EMAIL}" -password "${UNITY_PASSWORD}")
  if [[ -n "${UNITY_SERIAL:-}" ]]; then
    AUTH_ARGS+=(-serial "${UNITY_SERIAL}")
  fi
  echo "[unity-docker] Using Unity account credentials"
else
  echo "[unity-docker] ERROR: No Unity license provided." >&2
  echo "  Place Unity_lic.ulf in ./docker/license/Unity_lic.ulf or set UNITY_LICENSE / UNITY_EMAIL+UNITY_PASSWORD in .env.docker." >&2
  exit 1
fi

EXTRA_ARGS=()
if [[ "${BUILD_TARGET}" == "Android" ]]; then
  [[ -n "${ANDROID_KEYSTORE_NAME:-}" ]] && EXTRA_ARGS+=(-androidKeystoreName "${ANDROID_KEYSTORE_NAME}")
  [[ -n "${ANDROID_KEYSTORE_PASS:-}" ]] && EXTRA_ARGS+=(-androidKeystorePass "${ANDROID_KEYSTORE_PASS}")
  [[ -n "${ANDROID_KEYALIAS_NAME:-}" ]] && EXTRA_ARGS+=(-androidKeyaliasName "${ANDROID_KEYALIAS_NAME}")
  [[ -n "${ANDROID_KEYALIAS_PASS:-}" ]] && EXTRA_ARGS+=(-androidKeyaliasPass "${ANDROID_KEYALIAS_PASS}")
  [[ -n "${ANDROID_TARGET_SDK_VERSION:-}" ]] && EXTRA_ARGS+=(-androidTargetSdkVersion "${ANDROID_TARGET_SDK_VERSION}")
fi

echo "[unity-docker] Building target=${BUILD_TARGET} backend=${SCRIPTING_BACKEND} out=${CUSTOM_BUILD_PATH}"

set +e
xvfb-run --auto-servernum --server-args='-screen 0 640x480x24' \
  unity-editor \
    -batchmode \
    -nographics \
    -quit \
    -projectPath "${PROJECT_PATH}" \
    -buildTarget "${BUILD_TARGET}" \
    -executeMethod UnityBuilderAction.BuildScript.Build \
    -customBuildPath "${CUSTOM_BUILD_PATH}" \
    -scriptingBackend "${SCRIPTING_BACKEND}" \
    -buildVersion "${BUILD_VERSION}" \
    -androidVersionCode "${ANDROID_VERSION_CODE}" \
    "${AUTH_ARGS[@]}" \
    "${EXTRA_ARGS[@]}" \
    -logFile /dev/stdout
EXIT_CODE=$?
set -e

if [[ ${EXIT_CODE} -ne 0 ]]; then
  echo "[unity-docker] Build FAILED with exit code ${EXIT_CODE}" >&2
  exit "${EXIT_CODE}"
fi

echo "[unity-docker] Build SUCCEEDED -> ${CUSTOM_BUILD_PATH}"
