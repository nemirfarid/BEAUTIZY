# BEAUTIZY — Contrat de l'API d'administration centralisée

Version : LOT10-N (contrat et handlers locaux, non déployés)  
Date : 2026-12-09

## 1. Statut et décision d'architecture

Ce document définit le contrat attendu entre l'application Android et un futur backend de confiance. Il ne prétend pas qu'une API existe déjà.

Le dépôt contient aujourd'hui Firebase Authentication, Firestore et des règles testées sur émulateur. Un adaptateur HTTP Admin SDK local existe désormais sous `admin-backend/`; il est limité aux émulateurs et n'est pas déployé. Le code d'administration Android persiste encore localement dans Room et dans `sync_outbox`.

La configuration actuelle du dépôt documente un chemin Firestore compatible avec le plan Spark et indique explicitement « no Cloud Functions ». Le budget projet est de 0 DA. LOT10-E n'ajoute donc ni Cloud Functions, ni service Cloud Run, ni fournisseur d'hébergement payant. Le contrat est préparé sans créer de coût ni exposer une clé de service.

**Règle non négociable :** l'application Android ne reçoit jamais de clé de compte de service et ne modifie jamais directement `roles/{uid}`, `admin_audit_logs`, les comptes Firebase Auth ou les décisions nationales.

## 2. Authentification et autorisation

Chaque requête administrative doit présenter un Firebase ID token dans `Authorization: Bearer <token>`.

Le backend doit :
1. vérifier la signature, l'émetteur, l'audience et l'expiration du token via Firebase Admin Auth ;
2. prendre l'UID acteur exclusivement depuis le token vérifié (jamais depuis le corps HTTP) ;
3. lire `roles/{actorUid}` dans la base Firestore configurée ;
4. exiger `active == true` et `roles` contenant `ADMIN` ;
5. refuser les rôles manquants, inactifs, illisibles ou mal formés ;
6. valider le corps, la cible et le motif avant toute mutation ;
7. enregistrer l'opération dans le journal serveur append-only.

Un rôle local DataStore/Room, un champ `activeRole` fourni par Android, un nom d'administrateur ou un UID envoyé par le client ne sont jamais des preuves d'autorisation.

## 3. Endpoints prévus

Préfixe : `/v1/admin`.

| Méthode et chemin | Objet | Effet serveur requis |
|---|---|---|
| `POST /users/{uid}/suspend` | Suspendre | Verrouiller le rôle Firestore puis désactiver Firebase Auth |
| `POST /users/{uid}/reactivate` | Réactiver | Activer Firebase Auth puis réactiver le rôle Firestore |
| `PUT /users/{uid}/roles` | Attribuer/révoquer un rôle | Modifier le document de rôle, protéger le dernier ADMIN et journaliser avant/après dans une transaction |
| `POST /establishments/{id}/moderation` | Valider/suspendre un établissement | Écrire un état de modération serveur distinct du profil public |
| `PUT /categories/{id}` | Créer/modifier/activer une catégorie | Écrire le catalogue national côté serveur |
| `GET /audit` | Consulter l'historique | Retour paginé, filtré côté serveur, réservé aux ADMIN actifs |
| `GET /operations/{requestId}` | Suivre une opération asynchrone | Retourner PENDING, SUCCEEDED ou FAILED sans réexécuter l'action |

Aucun endpoint ne doit permettre au client de choisir `actorUid`, `actorRole`, `createdAt`, `result` ou un état final d'audit.

## 4. Contrat des mutations

Toutes les mutations utilisent un corps JSON de la forme :

```json
{
  "requestId": "UUID généré côté client",
  "reason": "Justification administrative",
  "expectedVersion": 3,
  "data": {}
}
```

- `requestId` est obligatoire et sert de clé d'idempotence ; sa réutilisation avec un contenu différent est refusée.
- `reason` est obligatoire, longueur 4–500 caractères après trim. Il ne doit pas contenir de secret ni de donnée personnelle non nécessaire.
- `expectedVersion` est utilisé lorsque la ressource possède une version, pour empêcher l'écrasement silencieux d'une décision concurrente.
- `data` dépend de l'opération et doit être validé par liste blanche de champs.

Réponse :

```json
{
  "requestId": "UUID",
  "status": "PENDING | SUCCEEDED | FAILED",
  "serverTimestamp": "timestamp ISO-8601",
  "message": "Résultat localisable et non sensible"
}
```

Les erreurs utilisent des codes stables : `UNAUTHENTICATED`, `PERMISSION_DENIED`, `INVALID_ARGUMENT`, `NOT_FOUND`, `ALREADY_EXISTS`, `FAILED_PRECONDITION`, `CONFLICT`, `INTERNAL`.

## 5. Modèle du journal central

Collection : `admin_audit_logs/{requestId}`.

Pour la modération d'établissement, l'état opérationnel est conservé séparément dans `establishment_moderation/{establishmentId}` (`status`, `version`, `reason`, `actorUid`, `updatedAt`). Les valeurs admises sont `PENDING`, `VERIFIED`, `SUSPENDED`. Le document public `establishments/{id}` n'est pas modifié par cette opération.

Champs minimaux :
- `schemaVersion` : entier ;
- `requestId` : UUID idempotent ;
- `action` : enum autorisée ;
- `actorUid` : UID extrait du token vérifié ;
- `targetType` et `targetId` ;
- `reason` : motif validé ;
- `before` et `after` : projection minimale des champs modifiés, sans secrets ;
- `status` : `PENDING`, `SUCCEEDED`, `FAILED` ;
- `createdAt`, `completedAt` : horodatages serveur ;
- `failureCode` : code technique non sensible en cas d'échec.

Les clients ADMIN actifs peuvent lire le journal. Aucun client, y compris ADMIN, ne peut créer, modifier ou supprimer une entrée. Seul le backend Admin SDK écrit dans cette collection. Les règles Firestore ne peuvent pas contraindre le code privilégié Admin SDK : les tests unitaires backend et la revue du serveur seront donc indispensables.

## 6. Suspension : séquence récupérable obligatoire

Firebase Auth et Firestore ne partagent pas une transaction distribuée. L'opération doit être traitée comme une saga idempotente :

1. Créer une opération `PENDING` et réserver son `requestId`.
2. Vérifier que l'acteur est encore ADMIN actif.
3. Vérifier la cible et interdire les cas dangereux (auto-suspension du dernier ADMIN, cible inexistante, demande contradictoire).
4. Pour suspendre : marquer `roles/{targetUid}.active = false` afin que les règles Firestore retirent les droits privilégiés, puis désactiver le compte Firebase Auth avec Admin SDK.
5. Pour réactiver : vérifier la décision et restaurer explicitement les droits précédents autorisés ; ne jamais réactiver automatiquement un rôle supprimé ou révoqué.
6. Finaliser le journal `SUCCEEDED` ou `FAILED`. Une tâche de reprise doit reprendre les opérations `PENDING` après crash.
7. Retourner l'état réel au client ; ne jamais afficher « suspendu » avant confirmation serveur.

L'ordre exact des étapes et la politique de reprise doivent être testés avec des pannes simulées. Les opérations d'attribution de rôles suivent le même principe et doivent empêcher la révocation du dernier ADMIN actif.

## 7. Règles Firestore préparées dans LOT10-E

Chemin `admin_audit_logs/{logId}` :
- lecture individuelle et liste : ADMIN actif uniquement ;
- création, modification et suppression depuis un client : toujours refusées.

Les documents `roles/{uid}` restent non modifiables par les clients. Les fonctions serveur Admin SDK seront le seul chemin applicatif prévu pour leur évolution après mise en place et validation du backend.

## 8. Migration Android

L'application ne doit pas basculer vers une fausse réussite distante. L'adaptateur à venir doit exposer les états suivants :
- `LOCAL_ONLY` : décision enregistrée localement, serveur non configuré ;
- `PENDING_SYNC` : demande en attente d'envoi ;
- `PENDING_SERVER` : serveur a accepté la demande, résultat final non confirmé ;
- `SUCCEEDED` : serveur a confirmé et retourné l'opération ;
- `FAILED` : serveur a refusé ou échoué ; conserver le motif d'erreur sans effacer la trace.

Tant que l'API n'est pas déployée et testée, l'interface doit continuer d'indiquer clairement que les actions sont locales. Ne pas consommer la file d'attente générique pour exécuter des opérations administratives sensibles sans signature, idempotence et validation serveur.

## 9. Conditions avant connexion ou production

- Choisir et financer explicitement un hébergement backend compatible avec le budget ; aucun service payant n'est activé dans LOT10-E.
- Confirmer le projet Firebase et l'ID de base de données cible ; le dépôt public ne contient ni `google-services.json`, ni compte de service.
- Implémenter les handlers Admin SDK et leurs tests d'intégration avec Auth/Firestore Emulator.
- Ajouter tests de refus : token absent/invalide, rôle non ADMIN, rôle inactif, acteur suspendu, dernier ADMIN, UID cible falsifié, champs interdits, double requête, crash à chaque étape.
- Vérifier la politique de conservation, l'accès, l'export et la sauvegarde des journaux.
- Faire valider le coût et la sécurité avant tout déploiement.
- Aucun secret dans GitHub, aucune clé de service dans l'APK, aucune écriture privilégiée depuis Android.

**Statut LOT10-K :** les routes locales suspend/reactivate/roles/moderation et les tests simulés sont présents dans `admin-backend/`. Les tests réels Auth+Firestore Emulator, l'API hébergée, la synchronisation Android et tout déploiement restent à faire.


## Gestion du catalogue national

`PUT /v1/admin/categories/{id}` reçoit `data` avec exactement les champs `nameFr`, `nameAr`, `nameEn`, `isActive`, `sortOrder`. `expectedVersion` est obligatoire (0 à la création, version courante à la modification). Les données sont enregistrées dans `admin_categories/{id}`, avec version, opération idempotente et audit immuable dans une transaction. Les catégories Room et le catalogue client ne sont pas encore synchronisés avec cette collection.

## Consultation paginée des audits

`GET /v1/admin/audit` est réservé à un ADMIN authentifié. Paramètres : `limit` (1–100), `cursor`, filtres exacts `action`, `actorUid`, `targetType`, `targetId`, `status`, bornes ISO `from` et `to`. Tri : `createdAt` décroissant puis identifiant décroissant. Réponse : `items`, `nextCursor`, `scanned`. Les champs de sortie sont explicitement autorisés ; aucune route de modification/suppression d'audit n'est exposée. Chaque requête est limitée à 1 000 documents parcourus.

## Protection des requêtes (LOT10-O)

- Limiteur à fenêtre fixe en mémoire : 120 requêtes/IP et 60 requêtes/UID ADMIN sur 60 secondes par défaut ; paramètres configurables par variables d'environnement.
- Réponse de dépassement : HTTP 429, code `RATE_LIMITED`, en-tête `Retry-After`.
- Limiteur par processus uniquement : pas de coordination entre instances, pas de persistance après redémarrage.
- App Check facultatif dans l'adaptateur, activé par `REQUIRE_APP_CHECK=true`. Si activé, l'en-tête `X-Firebase-AppCheck` est obligatoire et validé par Firebase Admin avant l'authentification Firebase. Les échecs sont bloquants.
- L'entrée emulator-only le laisse désactivé par défaut ; le SDK Emulator Auth/Firestore ne fournit pas d'émulateur App Check. Les tests unitaires vérifient le refus des jetons manquants/invalides via un vérificateur simulé, pas un vrai jeton App Check.


## LOT10-P — Concurrence et pagination

- Deux demandes concurrentes identiques avec le même identifiant de requête doivent produire une seule version de catégorie, une opération et une entrée d'audit, tout en répondant de façon idempotente.
- Deux modifications concurrentes avec la même version attendue doivent avoir un seul gagnant ; l'autre doit recevoir un conflit HTTP 409.
- La pagination d'audit est testée avec des horodatages identiques : le tri secondaire par identifiant de document doit permettre de parcourir chaque entrée une seule fois.
- Les curseurs base64url malformés ou non canoniques sont refusés avant toute requête sur la collection d'audit.
- Ces scénarios sont des tests d'intégration Firebase Auth + Firestore Emulator ; ils ne constituent pas encore une validation de charge ou de production.


### Protection du dernier administrateur

Le scénario Emulator lance simultanément deux suspensions réciproques entre deux administrateurs actifs. Une seule doit réussir ; l'autre identité doit rester active, ce qui vérifie la protection contre la révocation simultanée de tous les administrateurs.

## LOT10-Q — Audit de préparation à l'intégration Android

Date : 2026-12-09

### Constat vérifié dans le code

- `AdminModerationScreen` reçoit des listes issues des flux Room pour les catégories et le journal d'audit.
- Les actions Android `adminToggleUserStatus`, `adminToggleUserVerified`, `adminAddCategory` et `adminToggleCategory` écrivent dans Room, ajoutent un enregistrement à `admin_audit_logs` local et déposent une opération dans `sync_outbox`.
- Ces actions ne font pas d'appel HTTP vers `admin-backend`.
- L'API backend reste limitée à l'émulateur et n'a ni URL hébergée ni configuration de production.
- Le modèle Room `AdminAuditLogEntity` est un journal local (horodatage local, libellés et notes) ; il ne constitue pas une copie du schéma serveur `admin_audit_logs/{requestId}`.
- Le endpoint serveur de catégories écrit dans `admin_categories/{id}`, mais aucun mécanisme de projection/synchronisation vers Room ou `BeautizyCatalog` n'a été trouvé dans ce flux.

### Correction de vérité de l'interface

Les messages de confirmation après modération d'établissement et création de catégorie indiquent maintenant explicitement que l'enregistrement est local et que la synchronisation serveur n'est pas disponible. Le message de statut utilisateur indiquait déjà un traitement administratif local.

### Matrice d'intégration

| Domaine | Android actuel | Backend local | État |
|---|---|---|---|
| Authentification ADMIN | Session Firebase + vérification de rôle distante existante | Token Firebase vérifié, rôle relu côté serveur | Partiellement raccordé ; aucun client HTTP Admin |
| Suspension utilisateur | Room + outbox | Route suspend + Auth/Firestore Emulator | Non connecté |
| Vérification utilisateur | Room + outbox | Aucun endpoint de vérification métier dédié | Non couvert |
| Modération établissement | Room + outbox | Route de modération locale | Non connecté |
| Catégories | Room + outbox | Route versionnée `admin_categories` | Non connecté ; aucune projection catalogue |
| Journal d'audit | Room local | GET paginé `/v1/admin/audit` | Deux modèles distincts, non synchronisés |
| Reprise des opérations | Outbox locale générique | Opération idempotente + worker de suspension non planifié | Non raccordé |

### Décision de sécurité

Ne pas brancher les boutons Android sur une URL inventée, ne pas marquer une opération comme distante après une écriture Room, et ne pas envoyer l'outbox générique au backend sans adaptateur typé, idempotence, version attendue et mapping d'état explicite. Les statuts locaux et distants doivent rester séparés.

### Conditions avant intégration réelle

1. Définir un contrat Kotlin typé (requête/réponse/erreur) et un client HTTP avec Firebase ID token frais.
2. Ajouter une gestion d'état `LOCAL_ONLY`, `PENDING_SERVER`, `SUCCEEDED`, `FAILED` sans confondre Room et Firestore.
3. Définir le mapping entre `AdminAuditLogEntity` local et l'audit serveur, sans fusionner les deux sources.
4. Ajouter des tests Android de refus hors-ligne, token expiré, 401/403/409/429, timeout et reprise idempotente.
5. Choisir et valider explicitement l'hébergement et le projet Firebase avant toute URL de production.
6. Ajouter un endpoint dédié de vérification de professionnel/établissement si cette action doit être administrative côté serveur ; la modération actuelle n'est pas une vérification documentaire.

Aucune intégration HTTP, aucun changement de schéma Room, aucun déploiement et aucune fusion ne sont réalisés dans LOT10-Q.

## LOT10-R — Transport Android isolé (non activé)

Un premier transport Kotlin typé a été ajouté dans `app/src/main/java/com/example/data/admin/AdminApiClient.kt`.

### Capacités présentes
- Obtention d'un Firebase ID token frais via Firebase Auth (`getIdToken(true)`) pour chaque requête.
- Ajout de l'en-tête Bearer ; fournisseur App Check injectable et en-tête `X-Firebase-AppCheck` si fourni.
- Transport HTTP asynchrone sur Dispatchers.IO, délais de connexion/lecture bornés et fermeture de connexion.
- Refus des URL HTTP non locales ; HTTPS requis hors émulateur local.
- Routes exposées : suspension, réactivation, attribution de rôles, modération d'établissement, catégories et lecture paginée des audits.
- Erreurs structurées pour 401, 403, 404, 409, 429, erreurs réseau et réponse invalide ; lecture de `Retry-After`.
- Validation locale du motif (4–500 caractères) et de la limite de pagination (1–100).
- Permission Android INTERNET déclarée.

### Limites explicites
- Le client n'est injecté dans aucun ViewModel et aucun bouton ne l'appelle.
- Aucune URL backend n'est configurée ou inventée.
- Aucun App Check provider concret n'est branché ; le fournisseur est injecté ultérieurement après choix du projet Firebase et validation des builds debug/release.
- Aucun mapping automatique de la file Room `sync_outbox` vers les opérations administratives n'est réalisé.
- Les réponses d'erreur serveur sont lues sous forme `code` / `message`; le contrat exact doit être aligné sur les handlers avant activation.
- Les tests de compilation Android et tests HTTP simulés restent à exécuter en CI ; l'ajout du fichier ne prouve pas la compilation.

### Conditions avant activation
1. Ajouter des tests unitaires/HTTP simulés couvrant succès, jeton absent/expiré, App Check, 401/403/404/409/429, timeout et corps malformé.
2. Vérifier le schéma réel des erreurs et des réponses pour chaque route dans `admin-http.js`.
3. Ajouter une configuration d'endpoint par build, impossible à activer en release sans HTTPS et configuration validée.
4. Créer un fournisseur App Check Firebase concret et tester le vrai flux de jeton.
5. Introduire une couche Repository qui conserve explicitement `LOCAL_ONLY` et `PENDING_SERVER`, puis effectuer une réconciliation contrôlée.
6. Compiler et tester sur CI avant tout raccordement UI.

LOT10-R ajoute uniquement une fondation de transport ; il ne constitue ni une intégration fonctionnelle, ni une validation de production.


### LOT10-S — alignement du contrat de transport Android (en cours)

- Le backend HTTP renvoie les erreurs sous la forme `{ error, message }`, et non `{ code, message }`. Le client Android lit désormais `error` en priorité, avec compatibilité de repli sur `code`.
- Les réponses de modération/catégorie peuvent renvoyer `version`; le modèle Android expose maintenant cette valeur facultative.
- Les segments de chemin encodent les espaces en `%20` (et non en `+`, réservé aux formulaires/query strings).
- Le CI du commit LOT10-R a confirmé `assembleDebug`, compilation Release, et tests unitaires Android réussis. Les tests Node du backend ont échoué : 6 tests de modération d'établissement et 1 test de pagination d'audit présentent des erreurs; correction nécessaire avant validation globale. Les règles Firestore locales ont réussi. Le lint était encore en cours au dernier relevé.
- Ces corrections de contrat ne branchent toujours pas le client aux ViewModels et n'activent aucun endpoint de production.


### LOT10-T — correction du validateur de modération et des tests HTTP

- Cause des réponses HTTP 400 : le normaliseur générique rejetait le champ `status` dans tous les objets `data`, alors que `ESTABLISHMENT_MODERATE` utilise légitimement `data.status`. Le normaliseur ne bloque plus ce champ métier; le handler de modération conserve la validation stricte de l'énumération `PENDING | VERIFIED | SUSPENDED` et refuse les autres clés.
- Ajout d'un test unitaire couvrant explicitement `data.status: VERIFIED` pour l'action `ESTABLISHMENT_MODERATE`.
- Correction des tests d'intégration : les assertions de statut utilisent `response.clone().text()` afin de ne pas consommer le corps avant `response.json()`. Cela corrige les échecs « Body is unusable: Body has already been read » dans la pagination et les autres scénarios.
- Le code et les tests sont commités sur la branche d'audit uniquement. Une nouvelle exécution CI sur le dernier commit reste nécessaire; aucun résultat vert n'est revendiqué à ce stade.

- Durcissement complémentaire LOT10-T : le normaliseur applique désormais une liste blanche de clés par action (aucune donnée supplémentaire pour suspension/réactivation; `operation/role` pour les rôles; `status` pour modération; champs déclarés pour les catégories). Le champ `status` n'est donc pas accepté globalement.
