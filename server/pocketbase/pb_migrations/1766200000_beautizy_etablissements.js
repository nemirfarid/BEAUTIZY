/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — établissements de beauté affichés sur la carte (la base du propriétaire de l'appli).
//
// La liste est importée par l'administrateur avec 3-Importer-mes-etablissements.bat
// (commande « importer-etablissements » de pb_hooks/etablissements.pb.js). Elle reste sur le
// serveur (le PC du test, en Algérie).
//
// - etablissements : la fiche complète. Lecture réservée aux comptes connectés, parce que
//   l'adresse et le téléphone sont réservés aux inscrits. Écriture : administrateur seulement.
// - etablissementsCarte : la même liste sans adresse ni téléphone, lisible par tout le monde,
//   pour placer les points sur la carte.
migrate((app) => {
  const signedIn = '@request.auth.id != ""';
  const text = (name, max, required = false) => ({ name, type: "text", max, required });

  const etablissements = new Collection({
    type: "base",
    name: "etablissements",
    listRule: signedIn,
    viewRule: signedIn,
    createRule: null,
    updateRule: null,
    deleteRule: null,
    fields: [
      // Clé de la ligne : la colonne « ref » du fichier, sinon le nom et la position.
      // Réimporter le même fichier met à jour les fiches au lieu de les doubler.
      text("cle", 200, true),
      text("ref", 80),
      text("nom", 160, true),
      text("activite", 120),
      text("adresse", 300),
      { name: "wilaya", type: "number", min: 0, max: 58, onlyInt: true },
      text("commune", 100),
      { name: "latitude", type: "number", min: 18.9, max: 37.3, required: true },
      { name: "longitude", type: "number", min: -8.8, max: 12.1, required: true },
      text("telephone", 60),
      { name: "created", type: "autodate", onCreate: true, onUpdate: false },
      { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
    ],
    indexes: [
      "CREATE UNIQUE INDEX idx_etablissements_cle ON etablissements (cle)",
      "CREATE INDEX idx_etablissements_wilaya ON etablissements (wilaya)",
    ],
  });
  app.save(etablissements);

  const carte = new Collection({
    type: "view",
    name: "etablissementsCarte",
    listRule: "",
    viewRule: "",
    viewQuery: "SELECT id, nom, activite, wilaya, commune, latitude, longitude FROM etablissements",
  });
  app.save(carte);
}, (app) => {
  for (const name of ["etablissementsCarte", "etablissements"]) {
    try { app.delete(app.findCollectionByNameOrId(name)); } catch (_) {}
  }
});
