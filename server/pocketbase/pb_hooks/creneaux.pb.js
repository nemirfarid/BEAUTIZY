/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — créneaux libres d'un salon, pour une prestation et un jour.
// GET /api/beautizy/creneaux/{salon}?day=AAAA-MM-JJ&service=clé
// Réservé aux clientes connectées (comme les fiches). Répond { day, durationMinutes, autoConfirm,
// slots: ["09:00", "09:30", …] } : seulement des heures libres, jamais qui a réservé.
// Calcul dans creneaux.js, que reservations_commandes.js utilise aussi pour refuser un créneau pris.

routerAdd("GET", "/api/beautizy/creneaux/{salon}", (e) => {
  if (!e.auth) throw new UnauthorizedError("Connectez-vous pour voir les créneaux libres.");
  const query = e.request.url.query();
  const result = require(`${__hooks}/creneaux.js`).slotsFor(
    e.app,
    e.request.pathValue("salon"),
    query.get("day"),
    query.get("service")
  );
  e.response.header().set("Cache-Control", "no-store");
  return e.json(200, result);
}, $apis.requireAuth());
