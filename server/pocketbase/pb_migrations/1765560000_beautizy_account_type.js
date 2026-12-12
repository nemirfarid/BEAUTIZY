/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — type de compte choisi à l'inscription.
// Chacun peut DEMANDER un espace professionnel ou commerçant (requestedRole),
// mais seul un administrateur peut l'ACCORDER (approvedRoles). Aucun compte ne
// peut se donner lui-même un rôle, et « administrateur » ne se demande pas.
migrate((app) => {
  const users = app.findCollectionByNameOrId("users");

  users.fields.add(new SelectField({
    name: "requestedRole",
    values: ["PROFESSIONAL", "MERCHANT"],
    maxSelect: 1,
  }));
  users.fields.add(new SelectField({
    name: "approvedRoles",
    values: ["PROFESSIONAL", "MERCHANT", "ADMIN"],
    maxSelect: 3,
  }));

  const noSelfGrant = "@request.body.approvedRoles:isset = false";
  users.createRule = noSelfGrant;
  // Un utilisateur modifie son propre compte, sans toucher aux rôles accordés ;
  // une demande déjà envoyée ne peut plus être changée par lui (l'admin la traite).
  users.updateRule = "id = @request.auth.id && " + noSelfGrant +
    " && @request.body.requestedRole:isset = false";

  app.save(users);
}, (app) => {
  const users = app.findCollectionByNameOrId("users");
  users.fields.removeByName("requestedRole");
  users.fields.removeByName("approvedRoles");
  users.createRule = "";
  users.updateRule = "id = @request.auth.id";
  app.save(users);
});
