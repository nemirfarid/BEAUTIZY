/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — créneaux libres et confirmation automatique.
//
// - salons.seats : nombre de clientes que le salon reçoit en même temps (1 à 20 ; 0 = pas encore
//   réglé, compté comme 1). Modifié par le propriétaire (règle déjà en place).
// - salons.autoConfirm : vrai quand le salon accepte tout seul une réservation sur un créneau libre.
// - Index sur salonBookings (salon, day) : le calcul des créneaux lit les rendez-vous d'un jour.
// Le calcul et les vérifications sont dans pb_hooks/creneaux.js.
migrate((app) => {
  const salons = app.findCollectionByNameOrId("salons");
  salons.fields.add(new NumberField({ name: "seats", min: 0, max: 20, onlyInt: true }));
  salons.fields.add(new BoolField({ name: "autoConfirm" }));
  app.save(salons);

  const bookings = app.findCollectionByNameOrId("salonBookings");
  bookings.indexes = bookings.indexes.concat(["CREATE INDEX idx_bookings_salon_day ON salonBookings (salon, day)"]);
  app.save(bookings);
}, (app) => {
  const bookings = app.findCollectionByNameOrId("salonBookings");
  bookings.indexes = bookings.indexes.filter((i) => i.indexOf("idx_bookings_salon_day") < 0);
  app.save(bookings);
  const salons = app.findCollectionByNameOrId("salons");
  for (const name of ["seats", "autoConfirm"]) salons.fields.removeByName(name);
  app.save(salons);
});
