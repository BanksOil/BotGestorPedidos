#!/usr/bin/env bash
set -euo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: $0 /path/to/backend.jar"
  exit 1
fi

SOURCE_JAR="$1"
TARGET_DIR="/opt/pedidos-backend/current"
TARGET_JAR="$TARGET_DIR/backend.jar"
BACKUP_JAR="$TARGET_DIR/backend.jar.bak"

if [[ ! -f "$SOURCE_JAR" ]]; then
  echo "File not found: $SOURCE_JAR"
  exit 1
fi

echo "==> Stopping service"
sudo systemctl stop pedidos-backend

if [[ -f "$TARGET_JAR" ]]; then
  echo "==> Backing up previous jar"
  sudo cp "$TARGET_JAR" "$BACKUP_JAR"
fi

echo "==> Deploying new jar"
sudo cp "$SOURCE_JAR" "$TARGET_JAR"
sudo chown pedidos:pedidos "$TARGET_JAR"

echo "==> Starting service"
sudo systemctl start pedidos-backend
sudo systemctl status pedidos-backend --no-pager
