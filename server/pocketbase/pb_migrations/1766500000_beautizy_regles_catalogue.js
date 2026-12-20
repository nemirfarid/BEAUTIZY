/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — règles du catalogue resserrées (revue de code du 20 déc. 2026).
//
// 1. Ajouter ou modifier une prestation, un produit, une photo ou le salon demande une demande
//    pro encore validée (APPROVED). Avant, un pro refusé après coup pouvait continuer à envoyer
//    des photos (5 Mo chacune) : invisibles pour les clientes, mais stockées sur le serveur.
//    Supprimer reste permis : le pro peut toujours faire le ménage dans ce qui est à lui.
// 2. L'activité du salon (HAIR_SALON, BARBER…) doit être celle de sa demande validée. Avant, un
//    commerçant validé pouvait se déclarer « salon de coiffure » et apparaître comme tel sur la
//    carte publique. L'appli envoie déjà l'activité de la demande, ou une valeur vide.
migrate((app) => {
  const signedIn = '@request.auth.id != ""';
  const mineOnly = signedIn + ' && owner = @request.auth.id';
  // Même ligne de proApplications pour toutes les conditions (jointure partagée sans alias).
  const stillApproved = ' && @collection.proApplications.applicant ?= @request.auth.id' +
    ' && @collection.proApplications.status ?= "APPROVED"';
  const ownActivity = ' && (@request.body.activity:isset = false || @request.body.activity = ""' +
    ' || @collection.proApplications.activityType ?= @request.body.activity)';

  const salons = app.findCollectionByNameOrId("salons");
  salons.createRule = salons.createRule + ownActivity;
  salons.updateRule = mineOnly + ' && @request.body.owner:isset = false && @request.body.kind:isset = false' +
    stillApproved + ownActivity;
  app.save(salons);

  for (const name of ["salonServices", "salonProducts", "salonPhotos"]) {
    const c = app.findCollectionByNameOrId(name);
    c.createRule = signedIn + ' && @request.body.owner = @request.auth.id' +
      ' && @collection.salons.owner ?= @request.auth.id' + stillApproved;
    c.updateRule = mineOnly + ' && @request.body.owner:isset = false && @request.body.localKey:isset = false' +
      stillApproved;
    app.save(c);
  }
}, (app) => {
  const signedIn = '@request.auth.id != ""';
  const mineOnly = signedIn + ' && owner = @request.auth.id';
  const salons = app.findCollectionByNameOrId("salons");
  salons.createRule = signedIn + ' && @request.body.owner = @request.auth.id' +
    ' && @collection.proApplications.applicant ?= @request.auth.id' +
    ' && @collection.proApplications.status ?= "APPROVED"' +
    ' && @collection.proApplications.requestedRole ?= @request.body.kind';
  salons.updateRule = mineOnly + ' && @request.body.owner:isset = false && @request.body.kind:isset = false';
  app.save(salons);
  for (const name of ["salonServices", "salonProducts", "salonPhotos"]) {
    const c = app.findCollectionByNameOrId(name);
    c.createRule = signedIn + ' && @request.body.owner = @request.auth.id' +
      ' && @collection.salons.owner ?= @request.auth.id';
    c.updateRule = mineOnly + ' && @request.body.owner:isset = false && @request.body.localKey:isset = false';
    app.save(c);
  }
});
