# BEAUTIZY — État réel et trajectoire de synchronisation

> **État au 9 décembre 2026 : fonctionnement local uniquement.** Ce document distingue ce qui existe dans le dépôt de ce qui reste une architecture future. Aucun serveur de synchronisation n'est actuellement connecté ou déployé.

## 1. Source de vérité et stockage local

- Room reste la source de vérité de l'application Android.
- La base existante conserve son nom de fichier `beautizy_dz_room.db` pour préserver la compatibilité avec les installations déjà utilisées.
- Le schéma Room courant est en **version 4** et déclare **18 entités**.
- La migration 2 → 3 ajoute la table `sync_outbox`. La migration 3 → 4 ajoute des index de performance. Ces migrations ne suppriment ni ne réécrivent les enregistrements existants.
- DataStore conserve les préférences de l'application.

Ne pas renommer la base, supprimer des tables, réinitialiser Room ou remplacer les migrations existantes dans le cadre d'un travail de synchronisation.

## 2. Contrat réel de la file locale

La table `sync_outbox` est représentée par `SyncOutboxEntity` dans `BeautizyDatabase.kt` :

| Champ | Type / rôle |
|---|---|
| `uuid` | Identifiant de l'opération |
| `entityType` | Type d'entité concernée |
| `entityStableId` | Identifiant métier local |
| `operation` | Nature de la mutation |
| `payloadJson` | Texte associé à l'opération |
| `syncStatus` | État de suivi |
| `actorRole` | Rôle déclaré par le code appelant |
| `createdAt`, `updatedAt` | Horodatages locaux en millisecondes |
| `conflictNote` | Note de suivi |

Les états définis dans le code sont exactement :

- `LOCAL_ONLY` : mutation conservée localement, sans serveur configuré.
- `PENDING_SYNC` : mutation destinée à une synchronisation future, si un appelant configure explicitement ce mode.
- `SYNCED` : état disponible dans le modèle, mais aucune livraison distante Android n'est actuellement implémentée.
- `CONFLICT` : état disponible dans le modèle, sans moteur de résolution distant opérationnel.

Le gestionnaire `SyncArchitectureManager.enqueueLocalOperation` utilise `LOCAL_ONLY` par défaut. Le helper `initialSyncStatus(isRemoteConfigured)` ne choisit `PENDING_SYNC` que si la configuration distante est explicitement vraie. Les appels administratifs actuellement audités utilisent l'overload local et n'activent pas ce mode distant.

**Attention au contenu :** malgré son nom, le champ `payloadJson` reçoit aussi des résumés textuels dans certains appels administratifs (par exemple `"Nom -> statut (motif)"`). Ces contenus ne doivent pas être interprétés comme des documents JSON structurés ni rejoués automatiquement sur un serveur.

## 3. Passerelle et capacités réellement présentes

Le code définit l'interface `RemoteSyncGateway` et l'objet `OfflineLocalSyncGateway`.

La passerelle hors ligne :
- indique explicitement `isRemoteServerConnected = false` ;
- ne réalise aucun appel réseau ;
- retourne zéro opération envoyée ;
- indique que les opérations restent conservées localement.

Le DAO expose :
- `getAllSyncOutboxItems()` ;
- `upsertSyncOutboxItem(...)` ;
- `updateSyncOutboxStatus(...)` ;
- `purgeSyncedOutboxItems()`.

Le code contient également `resolveConflictPreserveLocal(...)`, une fonction de décision qui préserve une modification locale en conflit. Elle ne constitue pas, à elle seule, un moteur de synchronisation ou de fusion : aucun cycle de téléchargement distant, d'envoi, de reprise, ni de résolution de conflit n'est actuellement raccordé.

### Fonctions non implémentées

L'audit du dépôt n'a pas identifié de `SyncWorker`, de tâche WorkManager, de client REST de synchronisation ou de dispatcher qui livre les éléments de la file à un serveur. La propriété `selfHostedArchitectureSpec` dans le code est une liste de routes envisagées, pas une API active.

En conséquence, à ce stade :
- aucune route `/api/v1/sync/*` n'est disponible ;
- aucun serveur Ktor, FastAPI ou PostgreSQL n'est installé ou configuré par ce code ;
- aucun protocole JWT de synchronisation, RLS PostgreSQL, PUSH/DELTA ou webhook de paiement n'est implémenté ;
- aucune opération ne doit être annoncée comme synchronisée.

## 4. Ne pas confondre avec le backend d'administration LOT10

Le dossier `admin-backend` contient un adaptateur HTTP Node.js séparé, utilisant Firebase Admin SDK. Il expose des routes d'administration documentées dans `admin-backend/README.md`, notamment la suspension/réactivation de comptes, la gestion des rôles, la modération d'établissements, les catégories et la lecture d'audit.

Ce backend :
- est destiné aux émulateurs locaux dans l'état actuel du projet ;
- n'est pas un serveur générique de synchronisation de l'outbox ;
- n'est pas encore raccordé aux actions Admin du ViewModel Android ;
- n'est ni hébergé ni configuré pour la production.

Le client Android `AdminApiClient` est une fondation de transport, volontairement non injectée dans les ViewModels tant qu'une URL HTTPS réelle, un projet Firebase de test, une politique App Check et les tests d'intégration ne sont pas approuvés.

## 5. Étapes nécessaires avant toute synchronisation réelle

1. Définir un contrat versionné de synchronisation distinct des routes Admin LOT10.
2. Remplacer les résumés textuels par des payloads structurés, validés et versionnés ; définir précisément les données autorisées à quitter l'appareil.
3. Définir l'authentification, l'autorisation par propriétaire/établissement, la protection anti-rejeu et l'idempotence côté serveur.
4. Implémenter et tester un client réseau Android et un worker de livraison avec reprise, backoff, annulation et gestion des conflits.
5. Tester les migrations et la reprise sur une copie de données Room existantes ; ne jamais purger une opération non confirmée.
6. Valider le backend dans un environnement de test isolé avant toute configuration de production.

Aucune de ces étapes ne doit modifier `main`, supprimer les données Room existantes, activer des appels réseau implicites ou introduire un service payant sans validation explicite.

## 6. Références de code vérifiées

- `app/src/main/java/com/example/data/SyncArchitectureManager.kt`
- `app/src/main/java/com/example/data/BeautizyDatabase.kt`
- `app/src/main/java/com/example/ui/viewmodel/BeautizyViewModel.kt`
- `app/src/main/java/com/example/data/admin/AdminApiClient.kt`
- `admin-backend/README.md`

**Conclusion :** BEAUTIZY possède une base locale et une file persistante de suivi des mutations. Il ne possède pas encore de synchronisation distante opérationnelle. La priorité est de préserver cette vérité dans le code et l'interface, puis de concevoir le contrat et le worker avant de connecter un serveur.
