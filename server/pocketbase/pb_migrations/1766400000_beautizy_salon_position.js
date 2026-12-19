/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — position GPS des salons et boutiques, pour les afficher sur la carte.
//
// Le professionnel validé met lui-même la position de son salon dans son espace (position
// actuelle du téléphone, ou coordonnées tapées). Sans position, le salon n'est pas sur la carte.
//
// - salons : latitude et longitude (0 = pas de position), et l'activité de la demande validée
//   (HAIR_SALON, BARBER…) pour l'icône de la carte. Seul le propriétaire les modifie
//   (règle de mise à jour déjà en place).
// - salonsCarte : les salons validés qui ont une position, sans adresse ni téléphone, lisible par
//   tout le monde, comme etablissementsCarte. Les comptes connectés lisent la fiche complète dans
//   salons (règle déjà en place : seulement les demandes encore validées).
migrate((app) => {
  const salons = app.findCollectionByNameOrId("salons");
  // Bornes larges de l'Algérie ; 0 (pas de position) reste accepté pour un champ facultatif.
  salons.fields.add(new NumberField({ name: "latitude", min: 18.9, max: 37.3 }));
  salons.fields.add(new NumberField({ name: "longitude", min: -8.8, max: 12.1 }));
  salons.fields.add(new TextField({ name: "activity", max: 40, pattern: "^[A-Z_]*$" }));
  app.save(salons);

  const carte = new Collection({
    type: "view",
    name: "salonsCarte",
    listRule: "",
    viewRule: "",
    viewQuery:
      "SELECT s.id, s.owner, s.kind, s.name, s.activity, s.wilayaCode, s.communeName, s.latitude, s.longitude" +
      " FROM salons s" +
      " WHERE s.latitude != 0 AND s.longitude != 0" +
      " AND EXISTS (SELECT 1 FROM proApplications p WHERE p.applicant = s.owner AND p.status = 'APPROVED')",
  });
  app.save(carte);
}, (app) => {
  try { app.delete(app.findCollectionByNameOrId("salonsCarte")); } catch (_) {}
  const salons = app.findCollectionByNameOrId("salons");
  for (const name of ["latitude", "longitude", "activity"]) salons.fields.removeByName(name);
  app.save(salons);
});
