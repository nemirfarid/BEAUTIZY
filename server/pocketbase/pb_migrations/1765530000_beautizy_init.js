/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — schéma du serveur hébergé en Algérie (PocketBase >= 0.23).
// Remplace Firestore : salons (lecture publique, écriture admin seulement),
// rendez-vous et favoris (chaque utilisateur ne voit et ne modifie que les siens).
migrate((app) => {
  const users = app.findCollectionByNameOrId("users");
  const owner = '@request.auth.id != "" && user = @request.auth.id';
  const autodates = [
    { name: "created", type: "autodate", onCreate: true, onUpdate: false },
    { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
  ];
  const text = (name, max, required = false) => ({ name, type: "text", max, required });

  const establishments = new Collection({
    type: "base",
    name: "establishments",
    // Lecture publique ; création/modification/suppression : administrateur (superuser) seulement.
    listRule: "",
    viewRule: "",
    createRule: null,
    updateRule: null,
    deleteRule: null,
    fields: [
      text("slug", 80, true),
      text("nameFr", 160, true), text("nameAr", 160), text("nameEn", 160),
      text("taglineFr", 200), text("taglineAr", 200), text("taglineEn", 200),
      { name: "wilayaCode", type: "number", min: 1, max: 58, onlyInt: true, required: true },
      text("communeNameFr", 120), text("communeNameAr", 120), text("communeNameEn", 120),
      text("addressFr", 240), text("addressAr", 240), text("addressEn", 240),
      text("openingHoursFr", 120), text("openingHoursAr", 120), text("openingHoursEn", 120),
      { name: "categoryIds", type: "json", maxSize: 2000 },
      { name: "rating", type: "number", min: 0, max: 5 },
      { name: "reviewCount", type: "number", min: 0, onlyInt: true },
      text("phone", 40),
      { name: "startingPriceDzd", type: "number", min: 0, max: 10000000, onlyInt: true },
      text("heroDrawableKey", 80),
      ...autodates,
    ],
    indexes: [
      "CREATE UNIQUE INDEX idx_establishments_slug ON establishments (slug)",
      "CREATE INDEX idx_establishments_wilaya ON establishments (wilayaCode)",
    ],
  });
  app.save(establishments);

  const appointments = new Collection({
    type: "base",
    name: "appointments",
    listRule: owner,
    viewRule: owner,
    // Un rendez-vous se crée pour soi-même, toujours « à venir ».
    createRule: '@request.auth.id != "" && @request.body.user = @request.auth.id && @request.body.status = "UPCOMING"',
    // Seule modification permise : annuler. Prix, salon, prestation et propriétaire sont verrouillés.
    updateRule: owner +
      ' && @request.body.user:isset = false' +
      ' && @request.body.priceDzd:isset = false' +
      ' && @request.body.establishmentId:isset = false' +
      ' && @request.body.serviceId:isset = false' +
      ' && (@request.body.status:isset = false || @request.body.status = "CANCELLED")',
    deleteRule: null,
    fields: [
      { name: "user", type: "relation", collectionId: users.id, maxSelect: 1, required: true, cascadeDelete: true },
      text("ticketCode", 40, true),
      text("establishmentId", 80, true),
      text("establishmentNameFr", 120), text("establishmentNameAr", 120), text("establishmentNameEn", 120),
      text("serviceId", 80, true),
      text("serviceNameFr", 120), text("serviceNameAr", 120), text("serviceNameEn", 120),
      text("stylistNameFr", 80), text("stylistNameAr", 80),
      text("dateLabel", 60), text("timeSlot", 30),
      { name: "priceDzd", type: "number", min: 0, max: 1000000, onlyInt: true },
      { name: "status", type: "select", values: ["UPCOMING", "COMPLETED", "CANCELLED"], maxSelect: 1, required: true },
      text("notes", 300),
      ...autodates,
    ],
    indexes: ["CREATE INDEX idx_appointments_user ON appointments (user)"],
  });
  app.save(appointments);

  const favorites = new Collection({
    type: "base",
    name: "favorites",
    listRule: owner,
    viewRule: owner,
    createRule: '@request.auth.id != "" && @request.body.user = @request.auth.id',
    updateRule: null,
    deleteRule: owner,
    fields: [
      { name: "user", type: "relation", collectionId: users.id, maxSelect: 1, required: true, cascadeDelete: true },
      text("establishmentId", 80, true),
      text("establishmentNameFr", 120), text("establishmentNameAr", 120), text("establishmentNameEn", 120),
      text("communeNameFr", 120), text("communeNameAr", 120), text("communeNameEn", 120),
      { name: "wilayaCode", type: "number", min: 1, max: 58, onlyInt: true },
      { name: "rating", type: "number", min: 0, max: 5 },
      { name: "reviewCount", type: "number", min: 0, onlyInt: true },
      { name: "startingPriceDzd", type: "number", min: 0, max: 10000000, onlyInt: true },
      text("heroDrawableKey", 80),
      ...autodates,
    ],
    indexes: ["CREATE UNIQUE INDEX idx_favorites_user_est ON favorites (user, establishmentId)"],
  });
  app.save(favorites);
}, (app) => {
  for (const name of ["favorites", "appointments", "establishments"]) {
    try { app.delete(app.findCollectionByNameOrId(name)); } catch (_) {}
  }
});
