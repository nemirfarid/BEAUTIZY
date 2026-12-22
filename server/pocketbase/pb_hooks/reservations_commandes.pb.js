/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — réservations (salonBookings) et commandes (salonOrders) envoyées par les clientes.
// Les vérifications sont dans reservations_commandes.js (chargé dans chaque fonction : PocketBase
// n'y voit pas le reste de ce fichier). L'administrateur du tableau de bord n'est pas concerné.

onRecordCreateRequest((e) => {
  if (!e.hasSuperuserAuth()) {
    if (!e.auth) throw new UnauthorizedError("Connectez-vous pour réserver.");
    require(`${__hooks}/reservations_commandes.js`).prepareBooking(e.app, e.record, e.auth.id);
  }
  e.next();
}, "salonBookings");

onRecordCreateRequest((e) => {
  if (!e.hasSuperuserAuth()) {
    if (!e.auth) throw new UnauthorizedError("Connectez-vous pour commander.");
    require(`${__hooks}/reservations_commandes.js`).prepareOrder(e.app, e.record, e.auth.id);
  }
  e.next();
}, "salonOrders");

onRecordUpdateRequest((e) => {
  if (!e.hasSuperuserAuth()) {
    if (!e.auth) throw new UnauthorizedError("Connectez-vous.");
    require(`${__hooks}/reservations_commandes.js`).prepareUpdate(e.collection.name, e.record, e.auth.id);
  }
  e.next();
}, "salonBookings", "salonOrders");
