# BEAUTIZY — Contrat de synchronisation métier V1 (proposition)

> **Statut : spécification uniquement — non implémentée, non connectée et non activée.**
> Cette spécification ne transforme aucune entrée existante de `sync_outbox`. Elle ne constitue pas une autorisation de transmettre des données. La livraison reste désactivée tant que le serveur, l'authentification, les règles d'accès et les tests d'intégration ne sont pas validés.

## 1. Objectifs et invariants

- Room reste la source de vérité locale.
- Le contrat réseau est distinct de `SyncOutboxEntity` : ne jamais sérialiser une entité Room complète.
- Les anciens `payloadJson` sont des résumés textuels possibles. Ils ne doivent jamais être parsés, convertis ou rejoués automatiquement.
- Aucun appel réseau ne doit être déclenché par cette spécification.
- Une opération n'est transmissible que si son type, sa version et chacun de ses champs sont explicitement autorisés.
- Le serveur déduit l'identité depuis le jeton authentifié et vérifie l'autorisation sur la ressource. Les champs client `actorRole`, `actorUid`, `ownerId` ou équivalents ne sont jamais une preuve d'identité ou de permission.

## 2. Enveloppe proposée

Exemple de forme cible — exemple documentaire seulement, pas un payload actuellement émis par l'application :

```json
{
  "schemaVersion": 1,
  "operationId": "UUID",
  "entity": {
    "type": "category",
    "id": "category-id"
  },
  "operation": "category.upsert",
  "occurredAt": "2026-12-09T18:00:00Z",
  "data": {
    "nameFr": "Exemple",
    "nameAr": "مثال",
    "nameEn": "Example",
    "isActive": true,
    "sortOrder": 10
  }
}
```

Règles de validation :
- `schemaVersion` doit être exactement `1` ; toute version inconnue est rejetée.
- `operationId` doit être un UUID valide et sert de clé d'idempotence, avec unicité vérifiée côté serveur.
- `entity.type`, `operation` et les clés de `data` doivent appartenir à des listes blanches strictes.
- `entity.id` doit être non vide, limité en longueur et validé selon le type de ressource.
- `occurredAt` est informatif ; il ne détermine jamais à lui seul l'ordre d'autorité ou le droit d'écraser une donnée.
- Les champs inconnus sont rejetés (pas ignorés silencieusement).
- Le schéma JSON formel candidat est `app/schemas/sync-payload-v1.schema.json` (JSON Schema Draft 2020-12) ; le serveur devra le valider avec contrôle du format `uuid` et `date-time` activé.
- Les statuts de modération sont limités aux valeurs déjà documentées par Room : `PENDING`, `VERIFIED`, `SUSPENDED`.
- Le validateur Kotlin vérifie des objets typés uniquement ; il ne parse pas encore de JSON brut et ne remplace pas la validation du schéma côté serveur.

## 3. Matrice d'autorisation V1

**Aucune opération n'est activée pour la livraison aujourd'hui.** La matrice ci-dessous décrit le périmètre maximal candidat à une validation ultérieure.

| Opération candidate | Champs candidats | Exclusions et conditions |
|---|---|---|
| `category.upsert` | `nameFr`, `nameAr`, `nameEn`, `isActive`, `sortOrder` | ADMIN vérifié côté serveur ; identifiant contrôlé ; validation des libellés et de l'ordre. |
| `category.toggle` | `isActive` | ADMIN vérifié côté serveur ; ne pas accepter un rôle fourni par le client. |
| `establishment.moderation` | `status` | ADMIN vérifié côté serveur ; motif libre exclu ; contrôle de transition et journal d'audit côté serveur obligatoires. |
| `appointment.create` | **Aucun champ autorisé à ce stade** | Le modèle local contient téléphone, notes et informations de réservation ; définir un modèle minimal et le consentement avant toute transmission. |
| `order.create` | **Aucun champ autorisé à ce stade** | Le modèle contient identité, téléphone, adresse/commune, panier, prix et mode de paiement ; analyse métier et confidentialité requise. |
| `professional.service.upsert` | **Aucun champ autorisé à ce stade** | Le modèle et l'identité de l'établissement propriétaire doivent être définis et autorisés côté serveur. |
| `professional.profile.update` | **Aucun champ autorisé à ce stade** | Téléphone, adresse et nom du propriétaire présents dans le modèle local ; minimisation et contrôle de propriété requis. |
| `merchant.product.upsert` | **Aucun champ autorisé à ce stade** | Le modèle contient coût d'achat, fournisseur et stock ; décider précisément des champs partageables et du périmètre commerçant. |
| Opérations Admin utilisateurs | **Interdites dans ce canal** | Utiliser exclusivement l'API Admin dédiée, authentifiée et auditée ; ne pas les rejouer depuis l'outbox générique. |
| Vente POS | **Aucun champ autorisé à ce stade** | Ne pas transmettre données client, informations de paiement ou données financières avant une spécification distincte. |

Les noms de catégories d'opérations dans ce tableau sont des noms de contrat proposés. Ils ne correspondent pas à des opérations déjà implémentées ou acceptées par un serveur.

## 4. Champs interdits par défaut

Ne pas transmettre dans le canal générique V1 :
- téléphone, e-mail, adresse postale, nom complet ou identifiant personnel ;
- notes libres, motifs de modération, commentaires, descriptions non validées ;
- données de paiement, références sensibles, secrets, jetons ou identifiants de session ;
- coûts d'achat, soldes fournisseurs, données financières internes ;
- rôle ou permission déclarés par l'application cliente ;
- entité Room complète, objet de sauvegarde, journaux locaux ou contenu brut de `payloadJson`.

Une donnée exclue ne peut être réintroduite qu'après justification, minimisation, validation juridique et fonctionnelle, définition d'une politique de conservation et tests dédiés.

## 5. Contrôles serveur obligatoires

1. Authentifier chaque requête avec un jeton vérifié (signature, audience, émetteur, expiration et révocation selon la politique retenue).
2. Déduire l'utilisateur du jeton ; ignorer toute identité ou tout rôle déclarés dans le corps.
3. Autoriser chaque opération sur la ressource ciblée (propriétaire/établissement ou rôle Admin vérifié).
4. Valider le schéma strictement, rejeter les clés inconnues, les valeurs hors plage et les tailles excessives.
5. Appliquer l'idempotence sur `operationId` et stocker le résultat associé pour rendre les reprises sûres.
6. Refuser les transitions d'état non autorisées et les mises à jour obsolètes ; définir une stratégie de conflit explicite.
7. Journaliser les opérations sensibles sans recopier les données personnelles dans les logs.
8. Protéger le transport HTTPS, limiter le débit et appliquer une politique de rétention/suppression.
9. Ne confirmer une opération comme synchronisée qu'après une réponse serveur authentifiée et persistée.

## 6. Compatibilité avec l'outbox Room existante

- Ne pas changer le schéma Room v4, le nom `beautizy_dz_room.db`, les migrations ni les enregistrements existants dans le cadre de cette étape.
- Ne pas interpréter rétroactivement `payloadJson`.
- Les lignes historiques `LOCAL_ONLY` restent locales.
- Le statut `PENDING_SYNC` ne doit pas être considéré comme une preuve de livraison ; aucun worker de livraison Android n'est actuellement raccordé.
- Une future migration devra créer une représentation structurée additive et versionnée, accompagnée de tests de migration sur copie de base.
- La conversion d'une ancienne ligne ne pourra être faite qu'à partir de la source métier locale vérifiée, jamais à partir de son résumé textuel.

## 7. Conditions de sortie avant implémentation

- Schémas JSON formels et tests de conformité côté client et serveur.
- Décision documentée sur les données personnelles et consentements applicables.
- Projet Firebase/backend de test isolé, règles d'autorisation et comptes de test.
- Tests d'authentification, autorisation inter-comptes, idempotence, rejeu, conflit, reprise et révocation.
- Worker Android avec backoff, contraintes réseau, annulation et conservation des opérations non confirmées.
- Vérification de compatibilité sur une copie de base Room existante.
- Approbation explicite avant configuration de production ou activation réseau.

## 8. État d'implémentation

| Élément | État |
|---|---|
| Outbox Room locale | Présente |
| Résumés historiques dans `payloadJson` | Présents ; non sérialisables |
| Contrat V1 décrit ici | Spécification + schéma JSON formel candidat ; non activé |
| Modèle/validateur Kotlin typé V1 | Présent ; ne parse pas le JSON brut |
| Endpoint générique de synchronisation | Absent |
| Worker/dispatcher Android | Absent |
| Livraison distante | Désactivée |
| Tests de conformité JSON Schema | Ajoutés (`test-sync-schema.js`) ; validation Draft 2020-12 réussie en CI run #208 (tentative 2) |

**Conclusion :** cette proposition définit une frontière de sécurité et un périmètre de travail. Elle ne rend aucune donnée synchronisable tant que les champs autorisés et les contrôles côté serveur ne sont pas effectivement implémentés et testés.
