/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — demandes d'espace Professionnel / Commerçant (PocketBase >= 0.23).
//
// Chaque compte peut ENVOYER une seule demande, toujours « en attente » (PENDING).
// Seul l'administrateur du serveur (superuser, dans le tableau de bord /_/) change le statut
// en APPROVED ou REJECTED. L'app ne calcule les espaces ouverts qu'à partir de ce statut :
// rien de ce qui est tapé sur le téléphone ne donne un rôle.
migrate((app) => {
  const users = app.findCollectionByNameOrId("users");
  const mine = '@request.auth.id != "" && applicant = @request.auth.id';
  const text = (name, max, required = false) => ({ name, type: "text", max, required });
  const noDecisionFromPhone =
    ' && @request.body.decisionReason:isset = false' +
    ' && @request.body.decidedAt:isset = false';

  const proApplications = new Collection({
    type: "base",
    name: "proApplications",
    // Chacun ne voit que sa propre demande. Le superuser voit tout (il ignore les règles).
    listRule: mine,
    viewRule: mine,
    // Une demande se crée pour soi-même, toujours en attente, sans décision.
    createRule: '@request.auth.id != "" && @request.body.applicant = @request.auth.id' +
      ' && @request.body.status = "PENDING"' + noDecisionFromPhone,
    // Après un refus seulement, le demandeur peut la renvoyer : elle repasse en attente
    // et le motif du refus est effacé. Il ne peut jamais l'accepter lui-même.
    updateRule: mine + ' && status = "REJECTED"' +
      ' && @request.body.status = "PENDING"' +
      ' && @request.body.applicant:isset = false' +
      ' && (@request.body.decisionReason:isset = false || @request.body.decisionReason = "")' +
      ' && @request.body.decidedAt:isset = false',
    deleteRule: null,
    fields: [
      { name: "applicant", type: "relation", collectionId: users.id, maxSelect: 1, required: true, cascadeDelete: true },
      { name: "requestedRole", type: "select", values: ["PROFESSIONAL", "MERCHANT"], maxSelect: 1, required: true },
      text("activityType", 40, true),
      text("businessName", 120, true),
      text("contactName", 80, true),
      text("phone", 40, true),
      { name: "wilayaCode", type: "number", min: 1, max: 58, onlyInt: true, required: true },
      text("communeCode", 10, true),
      text("address", 240, true),
      text("tradeRegisterNumber", 40),
      text("message", 500),
      { name: "status", type: "select", values: ["PENDING", "APPROVED", "REJECTED"], maxSelect: 1, required: true },
      text("decisionReason", 300),
      { name: "decidedAt", type: "date" },
      { name: "created", type: "autodate", onCreate: true, onUpdate: false },
      { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
    ],
    indexes: [
      "CREATE UNIQUE INDEX idx_proApplications_applicant ON proApplications (applicant)",
      "CREATE INDEX idx_proApplications_status ON proApplications (status)",
    ],
  });
  app.save(proApplications);
}, (app) => {
  try { app.delete(app.findCollectionByNameOrId("proApplications")); } catch (_) {}
});
