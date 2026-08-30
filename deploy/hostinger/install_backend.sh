#!/usr/bin/env bash
set -euo pipefail

APP_USER="pedidos"
APP_GROUP="pedidos"
APP_ROOT="/opt/pedidos-backend"
CURRENT_DIR="$APP_ROOT/current"
SHARED_DIR="$APP_ROOT/shared"
SERVICE_NAME="pedidos-backend"
SERVICE_FILE="$SERVICE_NAME.service"

echo "==> Installing system packages"
sudo apt update
sudo apt install -y openjdk-17-jre-headless nginx mysql-server

echo "==> Creating application user and folders"
if ! id -u "$APP_USER" >/dev/null 2>&1; then
  sudo useradd --system --home "$APP_ROOT" --shell /usr/sbin/nologin "$APP_USER"
fi

sudo mkdir -p "$CURRENT_DIR" "$SHARED_DIR"
sudo chown -R "$APP_USER:$APP_GROUP" "$APP_ROOT"

echo "==> Done"
echo "Next steps:"
echo "1. Run MySQL setup with: sudo mysql < deploy/hostinger/mysql_setup.sql"
echo "2. Create env file at: $SHARED_DIR/backend.env"
echo "3. Upload backend.jar to: $CURRENT_DIR/backend.jar"
echo "4. Copy $SERVICE_FILE to /etc/systemd/system/"
echo "5. Configure Nginx with pedidos-backend.nginx.conf"
