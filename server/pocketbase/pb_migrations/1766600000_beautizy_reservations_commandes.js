/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — réservations et commandes des clientes inscrites, envoyées au salon ou à la boutique.
//
// Une cliente connectée réserve une prestation ou commande des produits depuis la carte ou la
// fiche du salon. La demande arrive chez le professionnel, qui la confirme ou la refuse.
// Le paiement se fait en espèces, au salon, au retrait ou à la livraison : rien n'est payé en ligne.
//
// - Lecture : la cliente qui a envoyé la demande et le propriétaire du salon, personne d'autre.
// - Création : seulement pour soi-même. Le serveur (pb_hooks/reservations_commandes.pb.js) vérifie
//   le salon, la prestation ou les produits, et remplit lui-même les noms, les prix et le total :
//   l'appli ne peut pas choisir son prix.
// - Modification : seulement le statut, selon qui demande (même fichier de hooks).
// - Suppression : jamais depuis l'appli (l'historique reste chez les deux).
migrate((app) => {
  const users = app.findCollectionByNameOrId("users");
  const salons = app.findCollectionByNameOrId("salons");
  const signedIn = '@request.auth.id != ""';
  const party = signedIn + ' && (customer = @request.auth.id || owner = @request.auth.id)';
  const user = (name) => ({ name, type: "relation", collectionId: users.id, maxSelect: 1, required: true, cascadeDelete: true });
  const text = (name, max, required = false, pattern = "") => ({ name, type: "text", max, required, pattern });
  const dates = () => [
    { name: "created", type: "autodate", onCreate: true, onUpdate: false },
    { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
  ];
  const common = () => [
    user("customer"),
    // Le propriétaire du salon, rempli par le serveur : c'est lui qui reçoit la demande.
    { name: "owner", type: "relation", collectionId: users.id, maxSelect: 1, required: false, cascadeDelete: true },
    { name: "salon", type: "relation", collectionId: salons.id, maxSelect: 1, required: true, cascadeDelete: true },
    text("salonName", 120),
    text("customerName", 80, true),
    text("customerPhone", 40, true),
    text("notes", 300),
  ];

  const bookings = new Collection({
    type: "base",
    name: "salonBookings",
    listRule: party,
    viewRule: party,
    createRule: signedIn + ' && @request.body.customer = @request.auth.id',
    updateRule: party,
    deleteRule: null,
    fields: [
      ...common(),
      text("serviceKey", 60, true, "^[A-Za-z0-9_-]+$"),
      text("serviceName", 120),
      { name: "durationMinutes", type: "number", min: 0, max: 600, onlyInt: true },
      { name: "priceDzd", type: "number", min: 0, max: 10000000, onlyInt: true },
      text("day", 10, true, "^\\d{4}-\\d{2}-\\d{2}$"),
      text("time", 5, true, "^([01]\\d|2[0-3]):[0-5]\\d$"),
      { name: "status", type: "select", values: ["PENDING", "CONFIRMED", "DECLINED", "CANCELLED"], maxSelect: 1 },
      ...dates(),
    ],
    indexes: [
      "CREATE INDEX idx_bookings_owner ON salonBookings (owner)",
      "CREATE INDEX idx_bookings_customer ON salonBookings (customer)",
    ],
  });
  app.save(bookings);

  const orders = new Collection({
    type: "base",
    name: "salonOrders",
    listRule: party,
    viewRule: party,
    createRule: signedIn + ' && @request.body.customer = @request.auth.id',
    updateRule: party,
    deleteRule: null,
    fields: [
      ...common(),
      // L'appli envoie [{ "key": "...", "qty": 2 }] ; le serveur le remplace par les noms et prix.
      { name: "items", type: "json", maxSize: 20000, required: true },
      { name: "totalDzd", type: "number", min: 0, max: 100000000, onlyInt: true },
      { name: "deliveryMode", type: "select", values: ["RETRAIT", "LIVRAISON"], maxSelect: 1, required: true },
      { name: "wilayaCode", type: "number", min: 0, max: 69, onlyInt: true },
      text("commune", 80),
      text("address", 240),
      // Toujours en espèces, à la livraison ou au retrait.
      { name: "payment", type: "select", values: ["CASH"], maxSelect: 1 },
      { name: "status", type: "select", values: ["PENDING", "CONFIRMED", "DECLINED", "CANCELLED", "DELIVERED"], maxSelect: 1 },
      ...dates(),
    ],
    indexes: [
      "CREATE INDEX idx_orders_owner ON salonOrders (owner)",
      "CREATE INDEX idx_orders_customer ON salonOrders (customer)",
    ],
  });
  app.save(orders);
}, (app) => {
  for (const name of ["salonOrders", "salonBookings"]) {
    try { app.delete(app.findCollectionByNameOrId(name)); } catch (_) {}
  }
});
