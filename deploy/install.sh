#!/usr/bin/env bash
# One-shot installer for a fresh Ubuntu server (e.g. Oracle Cloud Always Free).
# Installs Docker, writes deploy/.env with random secrets, opens ports 80/443 and starts
# PostgreSQL + the app + Caddy (HTTPS). Safe to run again: an existing deploy/.env is kept.
#
# Usage (on the server, from the repository root):
#   bash deploy/install.sh you@example.com
set -euo pipefail

ADMIN_EMAIL="${1:-}"
cd "$(dirname "$0")/.."
ENV_FILE=deploy/.env

if ! command -v docker >/dev/null 2>&1; then
  echo "==> Installing Docker"
  sudo apt-get update -y
  sudo apt-get install -y ca-certificates curl
  curl -fsSL https://get.docker.com | sudo sh
fi

if [ ! -f "$ENV_FILE" ]; then
  if [ -z "$ADMIN_EMAIL" ]; then
    echo "Usage: bash deploy/install.sh you@example.com" >&2
    exit 1
  fi
  IP="$(curl -fsS https://api.ipify.org)"
  DOMAIN="${EGA_DOMAIN:-${IP//./-}.sslip.io}"
  ADMIN_PASSWORD="$(openssl rand -base64 18 | tr -d '/+=' | cut -c1-20)"
  umask 077
  cat > "$ENV_FILE" <<EOF
DB_USER=ega
DB_PASSWORD=$(openssl rand -hex 24)
EGA_DEFAULT_TIMEZONE=Europe/Amsterdam
APP_PUBLIC_BASE_URL=https://$DOMAIN
EGA_DOMAIN=$DOMAIN
EGA_COOKIE_SECURE=true
EGA_ADMIN_EMAIL=$ADMIN_EMAIL
EGA_ADMIN_INITIAL_PASSWORD=$ADMIN_PASSWORD
EOF
  echo
  echo "==> First login (shown once; you must change it at first login):"
  echo "    email:    $ADMIN_EMAIL"
  echo "    password: $ADMIN_PASSWORD"
  echo
fi

# Oracle's Ubuntu images block incoming traffic with iptables even when the cloud firewall allows it.
if command -v iptables >/dev/null 2>&1 && sudo iptables -S INPUT 2>/dev/null | grep -q -- "-j REJECT"; then
  echo "==> Opening ports 80 and 443 in iptables"
  for port in 80 443; do
    sudo iptables -C INPUT -p tcp --dport "$port" -m state --state NEW -j ACCEPT 2>/dev/null \
      || sudo iptables -I INPUT 1 -p tcp --dport "$port" -m state --state NEW -j ACCEPT
  done
  if command -v netfilter-persistent >/dev/null 2>&1; then sudo netfilter-persistent save; fi
fi

echo "==> Building and starting (the first build takes several minutes)"
sudo docker compose -f deploy/docker-compose.yml --env-file "$ENV_FILE" --profile https up -d --build

DOMAIN="$(grep '^EGA_DOMAIN=' "$ENV_FILE" | cut -d= -f2)"
echo
echo "==> Done. Open https://$DOMAIN on your phone (the certificate can take a minute on first start)."
echo "    After your first login, remove EGA_ADMIN_INITIAL_PASSWORD from $ENV_FILE."
