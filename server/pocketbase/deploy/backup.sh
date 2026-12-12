#!/usr/bin/env bash
# Copie cohérente de la base BEAUTIZY, garde 14 jours.
set -euo pipefail
dest="/opt/beautizy/backups/beautizy-$(date +%F).db"
sqlite3 /opt/beautizy/pb_data/data.db ".backup '$dest'"
gzip -f "$dest"
find /opt/beautizy/backups -name 'beautizy-*.db.gz' -mtime +14 -delete
