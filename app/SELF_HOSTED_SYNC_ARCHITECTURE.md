# BEAUTIZY DZ — Architecture Technique de Synchronisation Auto-Hébergeable (0 DA)

Ce document décrit l'architecture technique complète, gratuite et auto-hébergeable (0 DA, sans carte bancaire ni service cloud commercial obligatoire) permettant de connecter l'application Android **BEAUTIZY DZ** à un serveur centralisé optionnel, tout en maintenant un fonctionnement **100 % autonome hors ligne** par défaut.

---

## 1. Principes Fondamentaux

1. **Autonomie Hors Ligne Absolue (Offline-First)** :
   - L'application Android utilise **Room (version 3, 18 tables)** et **DataStore** comme source de vérité locale.
   - Aucune fonctionnalité Client, Professionnel, Commerçant ou Administration ne dépend d'une connexion réseau.
2. **File Persistante Locale (`sync_outbox`)** :
   - Chaque création ou modification métier enregistre une entrée dans la table Room `sync_outbox` (`SyncOutboxEntity`).
   - Chaque entrée possède :
     - `entityUuid` : identifiant universel unique (`UUID v4`) stable entre appareils.
     - `entityTable` : nom de la table Room concernée (`appointments`, `orders`, `merchant_products`, `establishment_moderation`, etc.).
     - `localRecordKey` : clé primaire ou clé métier locale (`ticketCode`, `orderCode`, `sku`, `establishmentId`).
     - `operationType` : `UPSERT` ou `DELETE`.
     - `payloadJson` : état JSON complet de l'enregistrement avec métadonnées de version.
     - `syncStatus` : `LOCAL_ONLY`, `PENDING_SYNC`, `SYNCED`, `CONFLICT_LOCAL_WINS`.
     - `updatedAtMillis` : horodatage monotone local de la modification.
3. **Passerelle Découplée (`RemoteSyncGateway`)** :
   - Le moteur `SyncArchitectureManager` communique exclusivement via l'interface Kotlin `RemoteSyncGateway`.
   - Par défaut, `LocalOnlySyncGateway` est actif (`isRemoteConfigured() == false`), garantissant zéro appel réseau sortant non sollicité.

---

## 2. Pile Serveur Gratuite et Auto-Hébergeable (0 DA)

L'ensemble de la pile serveur repose sur des composants **100 % Open Source** déployables sur n'importe quel serveur local (PC de bureau, mini-serveur en Algérie, Raspberry Pi ou VPS auto-hébergé) via Docker Compose :

| Composant | Technologie Open Source | Licence | Coût | Rôle |
| :--- | :--- | :--- | :--- | :--- |
| **API Backend** | **Kotlin Ktor Server** (ou **Python FastAPI**) | Apache 2.0 / MIT | 0 DA | Exposition des endpoints REST `/api/v1/sync/*` et `/api/v1/auth/*` |
| **Base de Données** | **PostgreSQL 16** | PostgreSQL License | 0 DA | Stockage relationnel ACID des 18 tables miroirs avec Row-Level Security (RLS) |
| **Authentification** | **JWT Ed25519 / HMAC-SHA256** + Argon2id | Open Source | 0 DA | Sessions signées par rôle (`CUSTOMER`, `PROFESSIONAL`, `MERCHANT`, `ADMIN`) |
| **Reverse Proxy / TLS** | **Caddy Server** (ou **Nginx** + Let's Encrypt) | Apache 2.0 | 0 DA | Chiffrement TLS 1.3 automatique |

---

## 3. Protocole de Synchronisation Bidirectionnelle

### 3.1. Envoi des Modifications Locales (`PUSH` — `SyncOutboxEntity`)

1. L'application lit les entrées `sync_outbox` ayant `syncStatus IN ('LOCAL_ONLY', 'PENDING_SYNC')` par ordre croissant de `updatedAtMillis`.
2. Elle envoie un lot JSON signé au point de terminaison `POST /api/v1/sync/push` :

```json
{
  "deviceId": "dz-oran-device-01",
  "actorRole": "MERCHANT",
  "ownedScopeId": "shop_oran_1",
  "mutations": [
    {
      "entityUuid": "sync_merchant_products_SKU-ORAN-01",
      "entityTable": "merchant_products",
      "localRecordKey": "SKU-ORAN-01",
      "operationType": "UPSERT",
      "updatedAtMillis": 1735689600000,
      "payloadJson": "{\"sku\":\"SKU-ORAN-01\",\"stockQuantity\":18,\"salePriceDzd\":3200}"
    }
  ]
}
```

3. Le serveur vérifie le jeton JWT et l'appartenance (`ownedScopeId`), applique la transaction PostgreSQL et retourne pour chaque `entityUuid` :
   - `ACK_SYNCED` avec le timestamp serveur, ou
   - `CONFLICT_DETECTED` avec la version serveur (`remoteUpdatedAtMillis`, `remotePayloadJson`).

### 3.2. Stratégie de Résolution des Conflits Sans Perte (`SyncArchitectureManager.resolveConflictPreservingLocal`)

Lorsqu'un conflit est détecté entre la modification locale hors ligne et une version distante :
- **Conservation Prioritaire du Travail Local** : la modification locale de l'utilisateur n'est **jamais écrasée silencieusement**.
- Si `localItem.updatedAtMillis >= remoteUpdatedAtMillis`, la version locale gagne (`CONFLICT_LOCAL_WINS`) et est republiée.
- Si la version distante est plus récente, l'enregistrement local est conservé avec l'état `CONFLICT_LOCAL_WINS` et une copie de sauvegarde du payload distant est journalisée afin que le gérant ou l'administrateur puisse valider la fusion.

---

## 4. Renforcement de la Sécurité Côté Serveur (Complément de `RoleSecurityManager`)

Une fois le serveur centralisé activé :
1. **Isolation Client (`CUSTOMER`)** : PostgreSQL filtre toutes les requêtes `appointments` et `orders` sur `customer_phone = current_setting('app.current_user_phone')`.
2. **Isolation Professionnel (`PROFESSIONAL`)** : toute écriture sur `custom_services`, `pro_clients`, `pro_inventory` est rejetée si `salon_id != current_setting('app.owned_establishment_id')`.
3. **Isolation Commerçant (`MERCHANT`)** : toute modification de stock (`merchant_products`) ou lecture de bilan (`merchant_transactions`) est restreinte au `shop_id` du commerçant authentifié.
4. **Journal d'Audit Administratif Immuable (`ADMIN`)** : la table `admin_audit_logs` côté PostgreSQL interdit tout `UPDATE` ou `DELETE` (`REVOKE UPDATE, DELETE ON admin_audit_logs FROM PUBLIC`) et exige une contrainte `CHECK (char_length(trim(notes)) >= 4)`.
