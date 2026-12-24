/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — réservations (salonBookings) et commandes (salonOrders) envoyées par les clientes.
// Les vérifications sont dans reservations_commandes.js (chargé dans chaque fonction : PocketBase
// n'y voit pas le reste de ce fichier). L'administrateur du tableau de bord n'est pas concerné
// par les vérifications, mais ses changements de statut donnent aussi les tampons de fidélité.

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
  // Carte de fidélité : un rendez-vous « venue effectuée » ou une commande remise vaut un tampon.
  const fidelite = require(`${__hooks}/fidelite.js`);
  const due = fidelite.stampDue(e.collection.name, String(e.record.original().get("status")), String(e.record.get("status")));
  e.next();
  if (due) {
    try {
      fidelite.addStamp(e.app, e.record);
    } catch (err) {
      // Le changement de statut est déjà enregistré : le tampon manqué est noté dans les journaux.
      e.app.logger().error("Tampon de fidélité non ajouté", "record", e.record.id, "error", String(err));
    }
  }
}, "salonBookings", "salonOrders");
