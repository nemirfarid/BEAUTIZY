/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — page de santé, version de la liste de la carte et nettoyage automatique.

// Page de santé : http://ADRESSE:8090/api/beautizy/sante
// Répond 200 quand le serveur et sa base répondent, 503 sinon. Un outil de surveillance
// (ou un navigateur) peut l'ouvrir toutes les minutes. Elle ne montre aucune donnée personnelle.
routerAdd("GET", "/api/beautizy/sante", (e) => {
  const start = Date.now();
  try {
    const row = new DynamicModel({ n: 0 });
    $app.db().newQuery("SELECT COUNT(*) AS n FROM etablissements").one(row);
    return e.json(200, {
      etat: "ok",
      base: "ok",
      etablissements: row.n,
      dureeMs: Date.now() - start,
      heure: new Date().toISOString(),
    });
  } catch (err) {
    return e.json(503, { etat: "panne", base: "injoignable", heure: new Date().toISOString() });
  }
});

// Version de la liste de la carte : le téléphone garde la liste et ne la retélécharge que si
// cette version a changé (nouvel import, fiche modifiée ou supprimée). Le calcul est gardé
// 30 secondes en mémoire : mille téléphones qui ouvrent la carte ne font qu'un seul calcul.
routerAdd("GET", "/api/beautizy/carte-version", (e) => {
  const store = $app.store();
  const kept = store.get("beautizy.carteVersion");
  let version;
  if (kept && Date.now() - kept.at < 30000) {
    version = kept.version;
  } else {
    const row = new DynamicModel({ n: 0, dernier: "" });
    $app.db()
      .newQuery("SELECT COUNT(*) AS n, COALESCE(MAX(updated), '') AS dernier FROM etablissements")
      .one(row);
    version = row.n + "-" + row.dernier;
    store.set("beautizy.carteVersion", { version: version, at: Date.now() });
  }
  e.response.header().set("Cache-Control", "no-cache");
  return e.json(200, { version: version });
});

// Chaque nuit à 4 h (après la sauvegarde de 3 h) : les rapports d'erreurs de plus de 30 jours
// sont effacés. Les journaux du serveur, eux, sont effacés par PocketBase après 7 jours.
cronAdd("nettoyage-rapports", "0 4 * * *", () => {
  const limit = new Date(Date.now() - 30 * 24 * 3600 * 1000).toISOString().replace("T", " ");
  $app.db()
    .newQuery("DELETE FROM rapportsErreurs WHERE created < {:limit}")
    .bind({ limit: limit })
    .execute();
});
