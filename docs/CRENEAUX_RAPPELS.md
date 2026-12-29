# Créneaux libres et rappels de rendez-vous

## Ce qui change pour la cliente

- Dans le formulaire de réservation, elle ne voit que les **créneaux libres** du jour choisi,
  calculés par le serveur avec les horaires, les jours de travail du salon et la durée de la prestation.
- Un créneau déjà pris n'est plus proposé, et le serveur le refuse si deux clientes réservent en même temps.
- Si le salon a choisi la **confirmation automatique**, le rendez-vous est confirmé tout de suite.
- Quand un rendez-vous est confirmé, le téléphone pose deux **rappels** : la veille à 19 h et 2 h avant.
  Ils sont posés sur le téléphone lui-même (aucun service de notification étranger : rien ne sort d'Algérie).
  Un rendez-vous annulé, refusé ou passé perd ses rappels à la prochaine actualisation de « Mes réservations ».
- Sans réponse du serveur, le formulaire revient à l'ancienne « heure souhaitée », avec un bouton Réessayer.

## Ce qui change pour le salon

Dans « Demandes des clientes », une carte **Réservation en ligne** permet de régler :

- **Confirmer automatiquement** (désactivé par défaut) ;
- **Clientes reçues en même temps** (1 par défaut, 20 au plus).

## Serveur (PocketBase)

| Fichier | Rôle |
|---|---|
| `pb_migrations/1766800000_beautizy_creneaux.js` | champs `seats` et `autoConfirm` des salons, index `(salon, day)` des réservations |
| `pb_hooks/creneaux.js` | calcul des créneaux libres et vérification d'une nouvelle réservation |
| `pb_hooks/creneaux.pb.js` | `GET /api/beautizy/creneaux/{salon}?day=AAAA-MM-JJ&service=clé` (compte connecté) |
| `pb_hooks/reservations_commandes.js` | refuse un créneau pris, hors horaires ou trop proche ; applique la confirmation automatique |

Règles : pas de 30 min, réservation au moins 60 min à l'avance, jusqu'à 60 jours.
Une réservation en attente, confirmée ou faite occupe sa place ; annulée ou refusée, elle la libère.

Tests : `server/pocketbase/tests/creneaux_contract.mjs` (lancé par le CI),
`app/src/test/java/com/example/CreneauxEtRappelsTest.kt`.

## À faire sur le serveur de test

Copier les nouveaux fichiers `pb_migrations` et `pb_hooks` sur la machine du serveur PocketBase,
puis le redémarrer : la migration ajoute les deux champs au démarrage.
