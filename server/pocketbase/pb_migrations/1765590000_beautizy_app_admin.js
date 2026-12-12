/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — administrateur dans l'application.
// Un compte dont approvedRoles contient « ADMIN » (accordé seulement depuis le
// tableau de bord du serveur, par le superuser) peut, depuis l'app :
//   - voir les comptes et leurs demandes d'espace (Marchand / Professionnel) ;
//   - accorder ou retirer Marchand et Professionnel aux autres comptes ;
//   - ajouter, modifier et supprimer des salons.
// Il ne peut PAS accorder « ADMIN », ni modifier un autre administrateur, ni
// changer le nom ou l'e-mail d'un autre compte. Le rôle est relu en base à
// chaque requête : un rôle retiré cesse aussitôt de compter.
migrate((app) => {
  const isAppAdmin = '(@request.auth.collectionName = "users" && @request.auth.approvedRoles:each ?= "ADMIN")';
  const self = "id = @request.auth.id && @request.body.approvedRoles:isset = false" +
    " && @request.body.requestedRole:isset = false";
  const adminOnOthers = isAppAdmin +
    " && id != @request.auth.id" +
    ' && approvedRoles:each != "ADMIN"' +
    ' && (@request.body.approvedRoles:isset = false || @request.body.approvedRoles:each != "ADMIN")' +
    " && @request.body.name:isset = false" +
    " && @request.body.email:isset = false" +
    " && @request.body.verified:isset = false";

  const users = app.findCollectionByNameOrId("users");
  users.listRule = "id = @request.auth.id || " + isAppAdmin;
  users.viewRule = "id = @request.auth.id || " + isAppAdmin;
  users.updateRule = "(" + self + ") || (" + adminOnOthers + ")";
  app.save(users);

  const establishments = app.findCollectionByNameOrId("establishments");
  establishments.createRule = isAppAdmin;
  establishments.updateRule = isAppAdmin;
  establishments.deleteRule = isAppAdmin;
  app.save(establishments);
}, (app) => {
  const users = app.findCollectionByNameOrId("users");
  users.listRule = "id = @request.auth.id";
  users.viewRule = "id = @request.auth.id";
  users.updateRule = "id = @request.auth.id && @request.body.approvedRoles:isset = false" +
    " && @request.body.requestedRole:isset = false";
  app.save(users);

  const establishments = app.findCollectionByNameOrId("establishments");
  establishments.createRule = null;
  establishments.updateRule = null;
  establishments.deleteRule = null;
  app.save(establishments);
});
