/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — salon (ou boutique), prestations, produits et photos des professionnels validés.
//
// Le téléphone du pro envoie ici ce qu'il a ajouté dans son espace, pour que les clientes
// inscrites le voient. Les données restent sur le serveur (le PC du test, en Algérie).
//
// - Seul un compte dont la demande pro est APPROVED crée son salon, avec le rôle validé.
// - Chacun ne modifie que ce qui est à lui (owner = son compte), sans pouvoir le donner à un autre.
// - Lecture : comptes connectés seulement, et seulement les salons dont la demande est encore
//   validée (le propriétaire voit toujours les siens).
// - Le prix d'achat, le fournisseur et le stock exact d'un commerçant ne sont jamais envoyés.
migrate((app) => {
  const users = app.findCollectionByNameOrId("users");
  const signedIn = '@request.auth.id != ""';
  // Même ligne de proApplications pour toutes les conditions (jointure partagée sans alias).
  const approvedOwner = '@collection.proApplications.applicant ?= owner' +
    ' && @collection.proApplications.status ?= "APPROVED"';
  const visible = signedIn + ' && (owner = @request.auth.id || (' + approvedOwner + '))';
  const mineOnly = signedIn + ' && owner = @request.auth.id';
  const ownerUnchanged = ' && @request.body.owner:isset = false';
  const text = (name, max, required = false) => ({ name, type: "text", max, required });
  const owner = () => ({ name: "owner", type: "relation", collectionId: users.id, maxSelect: 1, required: true, cascadeDelete: true });
  const dates = () => [
    { name: "created", type: "autodate", onCreate: true, onUpdate: false },
    { name: "updated", type: "autodate", onCreate: true, onUpdate: true },
  ];

  const salons = new Collection({
    type: "base",
    name: "salons",
    listRule: visible,
    viewRule: visible,
    // Un seul salon par compte, créé pour soi-même, avec le rôle que l'administrateur a validé.
    createRule: signedIn + ' && @request.body.owner = @request.auth.id' +
      ' && @collection.proApplications.applicant ?= @request.auth.id' +
      ' && @collection.proApplications.status ?= "APPROVED"' +
      ' && @collection.proApplications.requestedRole ?= @request.body.kind',
    updateRule: mineOnly + ownerUnchanged + ' && @request.body.kind:isset = false',
    deleteRule: mineOnly,
    fields: [
      owner(),
      { name: "kind", type: "select", values: ["PROFESSIONAL", "MERCHANT"], maxSelect: 1, required: true },
      text("name", 120, true),
      { name: "wilayaCode", type: "number", min: 1, max: 58, onlyInt: true, required: true },
      text("communeName", 80),
      text("address", 240),
      text("phone", 40),
      text("openingHours", 60),
      text("workingDays", 60),
      { name: "bookingOpen", type: "bool" },
      ...dates(),
    ],
    indexes: [
      "CREATE UNIQUE INDEX idx_salons_owner ON salons (owner)",
      "CREATE INDEX idx_salons_wilaya ON salons (wilayaCode)",
    ],
  });
  app.save(salons);

  // Prestations, produits et photos : on n'en ajoute qu'après avoir créé son propre salon.
  const childRules = {
    listRule: visible,
    viewRule: visible,
    createRule: signedIn + ' && @request.body.owner = @request.auth.id' +
      ' && @collection.salons.owner ?= @request.auth.id',
    updateRule: mineOnly + ownerUnchanged + ' && @request.body.localKey:isset = false',
    deleteRule: mineOnly,
  };
  // localKey : l'identifiant de l'élément sur le téléphone du pro, pour le retrouver.
  const localKey = () => ({ name: "localKey", type: "text", max: 60, required: true, pattern: "^[A-Za-z0-9_-]+$" });

  const services = new Collection({
    type: "base",
    name: "salonServices",
    ...childRules,
    fields: [
      owner(),
      localKey(),
      text("nameFr", 120, true),
      text("nameAr", 120),
      { name: "durationMinutes", type: "number", min: 5, max: 600, onlyInt: true, required: true },
      { name: "priceDzd", type: "number", min: 0, max: 10000000, onlyInt: true },
      { name: "available", type: "bool" },
      ...dates(),
    ],
    indexes: ["CREATE UNIQUE INDEX idx_salonServices_key ON salonServices (owner, localKey)"],
  });
  app.save(services);

  const products = new Collection({
    type: "base",
    name: "salonProducts",
    ...childRules,
    fields: [
      owner(),
      localKey(),
      text("nameFr", 120, true),
      text("nameAr", 120),
      text("brand", 80),
      { name: "salePriceDzd", type: "number", min: 0, max: 10000000, onlyInt: true },
      { name: "inStock", type: "bool" },
      ...dates(),
    ],
    indexes: ["CREATE UNIQUE INDEX idx_salonProducts_key ON salonProducts (owner, localKey)"],
  });
  app.save(products);

  const photos = new Collection({
    type: "base",
    name: "salonPhotos",
    ...childRules,
    fields: [
      owner(),
      localKey(),
      text("caption", 120),
      text("tag", 40),
      {
        name: "image",
        type: "file",
        maxSelect: 1,
        maxSize: 5 * 1024 * 1024,
        mimeTypes: ["image/jpeg", "image/png", "image/webp"],
        thumbs: ["400x400"],
        required: true,
      },
      ...dates(),
    ],
    indexes: ["CREATE UNIQUE INDEX idx_salonPhotos_key ON salonPhotos (owner, localKey)"],
  });
  app.save(photos);
}, (app) => {
  for (const name of ["salonPhotos", "salonProducts", "salonServices", "salons"]) {
    try { app.delete(app.findCollectionByNameOrId(name)); } catch (_) {}
  }
});
