# Attribution et révocation des rôles (Firestore `roles/{uid}`)

Décision du 06/12/2026 : les rôles PRO, MARCHAND et ADMIN sont stockés côté serveur dans
le document Firestore `roles/{uid}`. Budget 0 DA, compatible plan **Spark** gratuit, aucune Cloud Function.

## Principes
- Sans document `roles/{uid}` (ou avec `active` ≠ `true`), l'utilisateur est **CUSTOMER** uniquement.
- **Aucun accès ADMIN par défaut**, ni en local ni côté serveur.
- Les règles Firestore interdisent toute création, modification ou suppression de `roles/**`
  depuis l'application, **y compris pour un admin connecté dans l'app**. Les écritures privilégiées doivent passer par la console Firebase ou un backend Admin SDK de confiance ; le nouvel adaptateur LOT10-J reste local aux émulateurs et n'est pas déployé.
- Un utilisateur ne peut lire que son propre document ; un ADMIN actif peut lire tous les documents.
- L'application relit le document à chaque connexion et à chaque démarrage ; à la déconnexion,
  la session repasse en CUSTOMER uniquement.

## Format du document
Collection `roles`, identifiant du document = **UID Firebase Auth** de l'utilisateur.

| Champ | Type | Exemple | Rôle |
|---|---|---|---|
| `roles` | tableau de chaînes | `["PROFESSIONAL"]` | Valeurs admises : `PROFESSIONAL`, `MERCHANT`, `ADMIN` (`CUSTOMER` est toujours implicite) |
| `active` | booléen | `true` | `false` suspend immédiatement tous les rôles |
| `establishmentIds` | tableau de chaînes | `["est_oran_vero_akid"]` | Salons que ce PRO peut modifier (côté serveur) |
| `merchantShopIds` | tableau de chaînes | `["shop_vero_botanica_dz"]` | Boutiques du MARCHAND |
| `note` | chaîne (facultatif) | `"Validé le 06/12 par NEMIR"` | Traçabilité manuelle |

## Attribution et révocation

Le modèle officiel reste limité à `PROFESSIONAL`, `MERCHANT` et `ADMIN` ; `CUSTOMER` est implicite. Le backend local LOT10-J expose `PUT /v1/admin/users/{uid}/roles` avec une opération `GRANT` ou `REVOKE`. Il interdit les changements sur son propre compte, protège le dernier ADMIN actif, conserve les associations existantes et écrit l'opération ainsi que l'audit dans une transaction Firestore. Il ne modifie pas `establishmentIds` ni `merchantShopIds`.

Tant que ce backend n'est pas hébergé et validé avec les émulateurs, utiliser uniquement la procédure manuelle ci-dessous sur un projet de test autorisé.

## Attribuer un rôle (console Firebase)
1. Console Firebase → **Authentication** → onglet Utilisateurs → copier l'**UID** de la personne.
2. **Firestore Database** → sélectionner la base nommée du projet → **Démarrer une collection** `roles`
   (ou ouvrir la collection existante).
3. **Ajouter un document** avec comme ID l'UID copié, puis les champs du tableau ci-dessus.
4. La personne se déconnecte puis se reconnecte dans l'app (ou relance l'app) : l'espace apparaît.

## Révoquer un rôle
- **Retirer un rôle précis** : modifier le tableau `roles` dans le document.
- **Tout suspendre immédiatement** : passer `active` à `false` (les règles refusent aussitôt les écritures).
- **Supprimer** le document : l'utilisateur redevient CUSTOMER.
Les règles serveur s'appliquent dès la modification ; l'interface de l'app se met à jour à la prochaine connexion/relance.

## Ce que vérifient les règles serveur (`firestore.rules`)
- `establishments` : création réservée à un ADMIN actif ; modification par un ADMIN, ou par un PRO
  uniquement sur les `establishmentIds` de son document, **sans pouvoir toucher `rating` ni `reviewCount`**.
- `roles/**` : aucune écriture client.
- Rendez-vous : création uniquement au statut `UPCOMING` ; le client ne peut que reprogrammer ou annuler
  un RDV à venir, jamais le marquer `COMPLETED` ni rouvrir un RDV annulé.

Tests : `npm ci && npm run test:rules` (émulateur local, projet fictif `demo-beautizy`).

## Déploiement des règles
**Ne pas déployer** sans l'autorisation explicite du propriétaire. Une fois autorisé, et seulement après
avoir créé au moins un document `roles/{uid}` ADMIN pour le propriétaire :
`firebase deploy --only firestore:rules --project <id-du-projet>`.
Attention : dès le déploiement, plus aucun compte non ADMIN ne pourra créer de salon dans `establishments`.
