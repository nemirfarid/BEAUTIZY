/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — liste des établissements : 69 wilayas (loi 26-06, en vigueur le 1er janvier 2027),
// site web, et fiche « à confirmer par l'établissement ».
//
// - wilaya     : numéro de 1 à 69 (nouveau découpage).
// - wilaya58   : numéro sur l'ancien découpage (1 à 58), pour l'appli tant qu'elle n'affiche que 58 wilayas.
// - siteWeb    : site de l'établissement.
// - aConfirmer : fiche ajoutée depuis la base du propriétaire de l'appli, pas encore confirmée par
//   l'établissement lui-même (il peut la corriger ou demander qu'elle soit retirée).
// La vue publique etablissementsCarte reste sans adresse ni téléphone.
migrate((app) => {
  const etablissements = app.findCollectionByNameOrId("etablissements");
  const wilaya = etablissements.fields.getByName("wilaya");
  wilaya.max = 69;
  etablissements.fields.add(new NumberField({ name: "wilaya58", min: 0, max: 58, onlyInt: true }));
  etablissements.fields.add(new TextField({ name: "siteWeb", max: 300 }));
  etablissements.fields.add(new BoolField({ name: "aConfirmer" }));
  app.save(etablissements);

  const carte = app.findCollectionByNameOrId("etablissementsCarte");
  carte.viewQuery =
    "SELECT id, nom, activite, wilaya, wilaya58, commune, latitude, longitude, aConfirmer FROM etablissements";
  app.save(carte);
}, (app) => {
  const carte = app.findCollectionByNameOrId("etablissementsCarte");
  carte.viewQuery = "SELECT id, nom, activite, wilaya, commune, latitude, longitude FROM etablissements";
  app.save(carte);

  const etablissements = app.findCollectionByNameOrId("etablissements");
  for (const name of ["wilaya58", "siteWeb", "aConfirmer"]) etablissements.fields.removeByName(name);
  etablissements.fields.getByName("wilaya").max = 58;
  app.save(etablissements);
});
