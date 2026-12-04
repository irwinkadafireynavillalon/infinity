#!/usr/bin/env bash
# Infinity - Weekly data updater for Taller and Orchestrator (200 MB)
# Place a URL in the environment variable INF_UPDATE_URL (e.g., a zip file).
# The script downloads the archive, extracts it into the data directories,
# and removes the archive. It is intended to be run by a weekly cron job.

set -euo pipefail

BASE_DIR=$(cd "$(dirname "$0")" && pwd)
DATA_DIR_TALLER="${BASE_DIR}/../taller/data"
DATA_DIR_ORCHE="${BASE_DIR}/../data"
URL="${INF_UPDATE_URL:-}"   # Must be set externally

if [[ -z "$URL" ]]; then
  echo "[update_weekly] INF_UPDATE_URL not set – nothing to download."
  exit 0
fi

TMP_ARCH="/tmp/infinity_update_$(date +%s).zip"

echo "[update_weekly] Downloading $URL ..."
wget -O "$TMP_ARCH" "$URL"

echo "[update_weekly] Extracting to $DATA_DIR_TALLER ..."
unzip -o "$TMP_ARCH" -d "$DATA_DIR_TALLER"

echo "[update_weekly] Extracting to $DATA_DIR_ORCHE ..."
unzip -o "$TMP_ARCH" -d "$DATA_DIR_ORCHE"

rm -f "$TMP_ARCH"

echo "[update_weekly] Update complete."
