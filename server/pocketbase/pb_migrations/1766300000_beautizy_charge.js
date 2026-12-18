/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — réglages pour tenir quand des milliers de personnes utilisent l'appli en même temps.
//
// Index : chaque liste que le téléphone demande (filtre ou tri) trouve ses lignes sans relire
// toute la table.
// Envoi groupé (« batch ») : le téléphone du pro envoie toutes ses prestations et tous ses
// produits modifiés en une seule requête, au lieu d'une requête par élément.
// Limites par adresse IP : un téléphone (ou un robot) ne peut pas saturer le serveur à lui seul.
// L'ordinateur du serveur lui-même (127.0.0.1) n'est pas limité, pour l'administrateur et les tests.
// Sauvegarde automatique chaque nuit à 3 h (7 dernières gardées) et journaux gardés 7 jours.
// rapportsErreurs : les erreurs de l'appli, gardées sur ce serveur (en Algérie), à la place
// d'un service étranger comme Sentry.
migrate((app) => {
  const addIndexes = (name, indexes) => {
    const c = app.findCollectionByNameOrId(name);
    c.indexes = c.indexes.concat(indexes);
    app.save(c);
  };
  // Liste des salons, triée par nom.
  addIndexes("salons", ["CREATE INDEX idx_salons_name ON salons (name)"]);
  // Catalogue d'un pro : filtré par propriétaire, trié par date d'ajout.
  addIndexes("salonServices", ["CREATE INDEX idx_salonServices_owner_created ON salonServices (owner, created)"]);
  addIndexes("salonProducts", ["CREATE INDEX idx_salonProducts_owner_created ON salonProducts (owner, created)"]);
  addIndexes("salonPhotos", ["CREATE INDEX idx_salonPhotos_owner_created ON salonPhotos (owner, created)"]);
  // Tableau de bord : demandes « en attente », les plus anciennes d'abord.
  addIndexes("proApplications", ["CREATE INDEX idx_proApplications_status_created ON proApplications (status, created)"]);
  // Carte : la version de la liste (nombre de fiches et dernière modification).
  addIndexes("etablissements", ["CREATE INDEX idx_etablissements_updated ON etablissements (updated)"]);

  // Photos : le téléphone envoie la photo en WebP et, à côté, une petite copie WebP pour les listes.
  // (La petite copie que PocketBase fabrique lui-même à partir d'un WebP est un PNG, bien plus lourd.)
  const photos = app.findCollectionByNameOrId("salonPhotos");
  photos.fields.add(new FileField({
    name: "apercu",
    maxSelect: 1,
    maxSize: 300 * 1024,
    mimeTypes: ["image/webp", "image/jpeg"],
  }));
  app.save(photos);

  const reports = new Collection({
    type: "base",
    name: "rapportsErreurs",
    // Tout le monde peut envoyer un rapport (une erreur peut arriver avant la connexion),
    // dans la limite de 10 par minute et par adresse IP. Seul l'administrateur les lit.
    listRule: null,
    viewRule: null,
    createRule: "",
    updateRule: null,
    deleteRule: null,
    fields: [
      { name: "type", type: "select", values: ["PLANTAGE", "ERREUR"], maxSelect: 1, required: true },
      { name: "message", type: "text", max: 500 },
      { name: "pile", type: "text", max: 8000 },
      { name: "ecran", type: "text", max: 80 },
      { name: "versionAppli", type: "text", max: 40 },
      { name: "android", type: "number", min: 0, max: 100, onlyInt: true },
      { name: "appareil", type: "text", max: 80 },
      { name: "created", type: "autodate", onCreate: true, onUpdate: false },
    ],
    indexes: ["CREATE INDEX idx_rapportsErreurs_created ON rapportsErreurs (created)"],
  });
  app.save(reports);

  const settings = app.settings();
  unmarshal({
    batch: { enabled: true, maxRequests: 50, timeout: 10 },
    rateLimits: {
      enabled: true,
      excludedIPs: ["127.0.0.1", "::1"],
      rules: [
        { label: "*:auth", duration: 3, maxRequests: 2 },
        { label: "*:create", duration: 5, maxRequests: 20 },
        { label: "rapportsErreurs:create", duration: 60, maxRequests: 10 },
        { label: "/api/batch", duration: 1, maxRequests: 3 },
        { label: "/api/", duration: 10, maxRequests: 300 },
      ],
    },
    backups: { cron: "0 3 * * *", cronMaxKeep: 7 },
    logs: { maxDays: 7 },
  }, settings);
  app.save(settings);
}, (app) => {
  try { app.delete(app.findCollectionByNameOrId("rapportsErreurs")); } catch (_) {}
  try {
    const photos = app.findCollectionByNameOrId("salonPhotos");
    photos.fields.removeByName("apercu");
    app.save(photos);
  } catch (_) {}
  const drop = {
    salons: "idx_salons_name",
    salonServices: "idx_salonServices_owner_created",
    salonProducts: "idx_salonProducts_owner_created",
    salonPhotos: "idx_salonPhotos_owner_created",
    proApplications: "idx_proApplications_status_created",
    etablissements: "idx_etablissements_updated",
  };
  for (const [name, index] of Object.entries(drop)) {
    try {
      const c = app.findCollectionByNameOrId(name);
      c.indexes = c.indexes.filter((i) => !i.includes(index));
      app.save(c);
    } catch (_) {}
  }
  const settings = app.settings();
  unmarshal({
    batch: { enabled: false, maxRequests: 50, timeout: 3 },
    rateLimits: { enabled: false, excludedIPs: [] },
    backups: { cron: "", cronMaxKeep: 3 },
    logs: { maxDays: 5 },
  }, settings);
  app.save(settings);
});
