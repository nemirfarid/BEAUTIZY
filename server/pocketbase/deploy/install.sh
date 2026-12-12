#!/usr/bin/env bash
# Installe le serveur BEAUTIZY (PocketBase + Caddy HTTPS) sur un VPS Debian/Ubuntu en Algérie.
# Usage, en root sur le VPS :  bash install.sh api.mondomaine.dz
# Le domaine doit déjà pointer vers l'adresse IP du VPS.
set -euo pipefail

DOMAIN="${1:?Indiquez le nom de domaine, par exemple api.mondomaine.dz}"
PB_VERSION="0.40.6"
HERE="$(cd "$(dirname "$0")" && pwd)"

apt-get update -y
apt-get install -y unzip curl caddy sqlite3 ufw unattended-upgrades

# Mises à jour de sécurité automatiques du système (Debian/Ubuntu).
# Elles s'installent chaque jour sans redémarrer le serveur ; PocketBase, lui, se met à jour à la main.
cat > /etc/apt/apt.conf.d/20auto-upgrades <<'EOF'
APT::Periodic::Update-Package-Lists "1";
APT::Periodic::Unattended-Upgrade "1";
APT::Periodic::AutocleanInterval "7";
EOF
systemctl enable --now unattended-upgrades

# Utilisateur système dédié, sans connexion possible.
id beautizy >/dev/null 2>&1 || useradd --system --home /opt/beautizy --shell /usr/sbin/nologin beautizy
install -d -o beautizy -g beautizy -m 750 /opt/beautizy /opt/beautizy/pb_data /opt/beautizy/backups

# PocketBase, avec vérification de l'empreinte publiée.
tmp="$(mktemp -d)"
base="https://github.com/pocketbase/pocketbase/releases/download/v${PB_VERSION}"
zip="pocketbase_${PB_VERSION}_linux_amd64.zip"
curl -fsSL -o "$tmp/$zip" "$base/$zip"
curl -fsSL -o "$tmp/checksums.txt" "$base/checksums.txt"
(cd "$tmp" && grep " $zip\$" checksums.txt | sha256sum -c -)
unzip -o -q "$tmp/$zip" pocketbase -d /opt/beautizy
rm -rf "$tmp"

# Structure des données et règles d'accès.
rm -rf /opt/beautizy/pb_migrations
cp -r "$HERE/../pb_migrations" /opt/beautizy/pb_migrations
chown -R beautizy:beautizy /opt/beautizy

# Service PocketBase (écoute seulement en local, Caddy sert le HTTPS).
cp "$HERE/beautizy-pocketbase.service" /etc/systemd/system/
systemctl daemon-reload
systemctl enable --now beautizy-pocketbase

# HTTPS.
sed "s/__DOMAIN__/${DOMAIN}/" "$HERE/Caddyfile" > /etc/caddy/Caddyfile
systemctl reload caddy

# Sauvegarde quotidienne sur le VPS (à copier aussi vers un second stockage en Algérie).
install -m 755 "$HERE/backup.sh" /opt/beautizy/backup.sh
echo "30 3 * * * beautizy /opt/beautizy/backup.sh" > /etc/cron.d/beautizy-backup

# Pare-feu : SSH et HTTPS seulement.
ufw allow OpenSSH
ufw allow 80/tcp
ufw allow 443/tcp
ufw --force enable

echo "Terminé. Mises à jour de sécurité automatiques : activées."
echo "Ouvrez https://${DOMAIN}/_/ pour créer le compte administrateur."
