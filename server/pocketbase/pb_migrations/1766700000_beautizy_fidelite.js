/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — carte de fidélité offerte aux salons et boutiques inscrits.
//
// Le professionnel l'active dans son espace : nombre de passages (3 à 20) et récompense
// (« Brushing offert »…). Ensuite, chaque rendez-vous qu'il marque comme « venue effectuée » et
// chaque commande qu'il marque comme remise ajoute un tampon sur la carte de la cliente. Au bout
// du nombre de passages, la cliente gagne la récompense, que le pro marque comme utilisée.
// Tout reste sur le serveur BEAUTIZY (en Algérie) : aucun service extérieur.
//
// - salons : loyaltyOn, loyaltyStamps, loyaltyReward (modifiés par le propriétaire, règle déjà
//   en place ; vérifiés par pb_hooks/fidelite.pb.js).
// - salonBookings.status : nouvel état DONE (« venue effectuée »), posé par le pro sur un
//   rendez-vous confirmé du jour ou passé.
// - loyaltyCards : une carte par cliente et par salon. Lecture : la cliente et le propriétaire du
//   salon. Création et tampons : le serveur seulement. Le propriétaire peut seulement marquer une
//   récompense comme utilisée (pb_hooks/fidelite.js). Pas de suppression depuis l'appli.
migrate((app) => {
  const users = app.findCollectionByNameOrId("users");
  const salons = app.findCollectionByNameOrId("salons");
  salons.fields.add(new BoolField({ name: "loyaltyOn" }));
  // 0 = pas encore réglé (accepté pour un champ facultatif).
  salons.fields.add(new NumberField({ name: "loyaltyStamps", min: 3, max: 20, onlyInt: true }));
  salons.fields.add(new TextField({ name: "loyaltyReward", max: 120 }));
  app.save(salons);

  const bookings = app.findCollectionByNameOrId("salonBookings");
  const status = bookings.fields.getByName("status");
  status.values = ["PENDING", "CONFIRMED", "DECLINED", "CANCELLED", "DONE"];
  app.save(bookings);

  const signedIn = '@request.auth.id != ""';
  const party = signedIn + ' && (customer = @request.auth.id || owner = @request.auth.id)';
  const user = (name) => ({ name, type: "relation", collectionId: users.id, maxSelect: 1, required: true, cascadeDelete: true });
  const count = (name, max) => ({ name, type: "number", min: 0, max, onlyInt: true });
  const cards = new Collection({
    type: "base",
    name: "loyaltyCards",
    listRule: party,
    viewRule: party,
    createRule: null,
    updateRule: signedIn + ' && owner = @request.auth.id',
    deleteRule: null,
    fields: [
      user("customer"),
      user("owner"),
      { name: "salon", type: "relation", collectionId: salons.id, maxSelect: 1, required: true, cascadeDelete: true },
      { name: "salonName", type: "text", max: 120 },
      { name: "customerName", type: "text", max: 80 },
      // Tampons depuis la dernière récompense, sur un objectif de « goal » passages.
      count("stamps", 20),
      count("goal", 20),
      { name: "reward", type: "text", max: 120 },
      // Récompenses gagnées pas encore utilisées, et déjà utilisées.
      count("rewardsReady", 1000),
      count("rewardsUsed", 100000),
      count("totalStamps", 100000),
      { name: "lastStampAt", type: "date" },
      { name: "created", type: "autodate", onCreate: true, onUpdate: false },
      { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
    ],
    indexes: [
      "CREATE UNIQUE INDEX idx_loyalty_customer_salon ON loyaltyCards (customer, salon)",
      "CREATE INDEX idx_loyalty_owner ON loyaltyCards (owner)",
    ],
  });
  app.save(cards);
}, (app) => {
  try { app.delete(app.findCollectionByNameOrId("loyaltyCards")); } catch (_) {}
  const bookings = app.findCollectionByNameOrId("salonBookings");
  bookings.fields.getByName("status").values = ["PENDING", "CONFIRMED", "DECLINED", "CANCELLED"];
  app.save(bookings);
  const salons = app.findCollectionByNameOrId("salons");
  for (const name of ["loyaltyOn", "loyaltyStamps", "loyaltyReward"]) salons.fields.removeByName(name);
  app.save(salons);
});
