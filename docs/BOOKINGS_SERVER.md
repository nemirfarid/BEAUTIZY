# Réservations côté serveur (préparation LOT 2, gratuite, sans Cloud Functions)

Statut : **règles et tests prêts, non déployés, non branchés dans l'app.** L'app continue d'écrire
les RDV client dans `users/{uid}/appointments` (inchangé).

## Modèle
- `establishments/{estId}/bookings/{bookingId}` : `customerUid`, `ticketCode`, `serviceId`, `serviceNameFr?`,
  `slotId`, `dateLabel`, `timeSlot`, `priceDzd`, `status`, `notes?`, `createdAt`, `updatedAt`.
- `establishments/{estId}/slots/{slotId}` (ex. `2026-12-10_14-00`) : `bookingId`, `customerUid`, `createdAt`.

## Garanties vérifiées par les règles (tests émulateur)
- **Anti double réservation** : la réservation et son créneau sont écrits dans le **même batch** ; un créneau
  existant ne peut être ni recréé ni modifié, donc un second client échoue.
- Création uniquement par le client lui-même, au statut `UPCOMING`, avec un créneau qui pointe sur cette réservation.
- Lecture : le client (ses réservations), le **PRO propriétaire** (`establishmentIds` de `roles/{uid}`) ou un ADMIN.
- Client : peut seulement **annuler** une réservation à venir. PRO propriétaire / ADMIN : **terminer** ou annuler.
- Prix, ticket, service, créneau, client et date de création : **non modifiables**. Aucune suppression de réservation.
- Un créneau peut être libéré (supprimé) par son client, le PRO propriétaire ou un ADMIN.

## Limites connues (sans serveur payant)
- Pas de vérification que le créneau correspond aux horaires d'ouverture ni à la durée du service.
- Le compteur d'avis / note n'est pas recalculé côté serveur.
- Brancher l'app sur ce modèle (écriture en batch, écran PRO) : à faire dans un lot ultérieur, après votre accord.
