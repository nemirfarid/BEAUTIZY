# LOT10-F — Noyau de domaine des opérations Admin

**Statut : module local de référence et tests Node.js ; ce n'est pas une API HTTP ni un backend Firebase Admin SDK.**

Ce module isole les invariants qui doivent rester vrais quel que soit l'hébergement :
- validation stricte du contrat et du motif ;
- liste fermée des actions administratives ;
- empreinte SHA-256 de la requête normalisée ;
- réservation idempotente par requestId ;
- refus de réutiliser une clé avec un contenu différent ;
- transitions terminales immuables (PENDING vers SUCCEEDED ou FAILED) ;
- champs acteur, résultat et horodatages réservés au serveur.

## Exécution locale

Depuis la racine du dépôt :

```bash
node --test admin-backend/test/admin-operation.test.js
```

Aucune connexion Firebase, clé, compte de service, réseau ou service payant n'est requis.

## Limites explicites

Le module ne vérifie pas un Firebase ID token, ne lit pas `roles/{uid}`, ne désactive pas Firebase Auth, n'écrit pas dans Firestore et ne constitue pas une barrière de sécurité à lui seul. L'appelant futur devra exécuter les mutations dans un backend de confiance, contrôler le rôle ADMIN côté serveur et persister atomiquement la réservation d'idempotence et l'entrée d'audit. Les opérations multi-systèmes (Auth + Firestore) nécessiteront une saga durable avec reprise après crash.

**Ne pas brancher ce module à l'application Android ni afficher une réussite distante avant l'implémentation et les tests du backend réel.**
