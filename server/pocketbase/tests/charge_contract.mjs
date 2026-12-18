// Vérifie les réglages « montée en charge » (docs/MONTEE_EN_CHARGE.md) sur un PocketBase lancé
// avec server/pocketbase/pb_migrations et pb_hooks.
// Usage : PB_URL=http://127.0.0.1:8090 PB_ADMIN_EMAIL=... PB_ADMIN_PASSWORD=... node charge_contract.mjs
const BASE = (process.env.PB_URL || "http://127.0.0.1:8090").replace(/\/$/, "");
const ADMIN_EMAIL = process.env.PB_ADMIN_EMAIL;
const ADMIN_PASSWORD = process.env.PB_ADMIN_PASSWORD;
if (!ADMIN_EMAIL || !ADMIN_PASSWORD) throw new Error("PB_ADMIN_EMAIL et PB_ADMIN_PASSWORD sont requis");

let passed = 0;
let failed = 0;
function check(name, ok, detail = "") {
  if (ok) { passed++; console.log(`OK   ${name}`); }
  else { failed++; console.log(`FAIL ${name} ${detail}`); }
}

async function call(method, path, body, token) {
  const headers = { "Content-Type": "application/json" };
  if (token) headers.Authorization = token;
  const res = await fetch(BASE + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  let json = null;
  try { json = await res.json(); } catch (_) {}
  return { status: res.status, json, headers: res.headers };
}

const run = Date.now().toString(36);
async function newUser(tag) {
  const email = `${tag}-${run}@test.beautizy.dz`;
  const password = "Motdepasse123";
  const created = await call("POST", "/api/collections/users/records", { email, password, passwordConfirm: password, name: tag });
  if (created.status !== 200) throw new Error(`création ${tag}: ${created.status} ${JSON.stringify(created.json)}`);
  const auth = await call("POST", "/api/collections/users/auth-with-password", { identity: email, password });
  if (auth.status !== 200) throw new Error(`connexion ${tag}: ${auth.status}`);
  return { id: auth.json.record.id, token: auth.json.token };
}

const admin = await call("POST", "/api/collections/_superusers/auth-with-password", { identity: ADMIN_EMAIL, password: ADMIN_PASSWORD });
if (admin.status !== 200) throw new Error(`connexion administrateur: ${admin.status}`);
const adminToken = admin.json.token;

// ---------- Réglages ----------
const settings = (await call("GET", "/api/settings", null, adminToken)).json || {};
check("regroupement des écritures activé (50 au plus)", settings.batch?.enabled === true && settings.batch?.maxRequests === 50,
  JSON.stringify(settings.batch));
check("limites de débit activées", settings.rateLimits?.enabled === true);
const labels = (settings.rateLimits?.rules || []).map((r) => r.label);
for (const label of ["*:auth", "*:create", "/api/batch", "/api/", "rapportsErreurs:create"]) {
  check(`limite de débit « ${label} »`, labels.includes(label), JSON.stringify(labels));
}
check("sauvegarde chaque nuit à 3 h, 7 gardées", settings.backups?.cron === "0 3 * * *" && settings.backups?.cronMaxKeep === 7,
  JSON.stringify(settings.backups));
check("journaux gardés 7 jours", settings.logs?.maxDays === 7, JSON.stringify(settings.logs));

// ---------- Index ----------
async function indexes(name) {
  const c = await call("GET", `/api/collections/${name}`, null, adminToken);
  return (c.json?.indexes || []).join("\n");
}
check("index des salons par nom", (await indexes("salons")).includes("idx_salons_name"));
check("index des prestations par propriétaire", (await indexes("salonServices")).includes("idx_salonServices_owner_created"));
check("index des produits par propriétaire", (await indexes("salonProducts")).includes("idx_salonProducts_owner_created"));
check("index des photos par propriétaire", (await indexes("salonPhotos")).includes("idx_salonPhotos_owner_created"));
check("index des demandes pro par statut", (await indexes("proApplications")).includes("idx_proApplications_status_created"));
const photos = await call("GET", "/api/collections/salonPhotos", null, adminToken);
const apercu = (photos.json?.fields || []).find((f) => f.name === "apercu");
check("les photos ont un aperçu léger", apercu?.type === "file" && apercu?.maxSize <= 300 * 1024, JSON.stringify(apercu));

// ---------- Page de santé et version de la carte ----------
const sante = await call("GET", "/api/beautizy/sante");
check("page de santé : 200 et base ok", sante.status === 200 && sante.json?.etat === "ok" && sante.json?.base === "ok",
  `${sante.status} ${JSON.stringify(sante.json)}`);
check("page de santé : ne montre aucune donnée personnelle", !JSON.stringify(sante.json).includes("@"));
const version = await call("GET", "/api/beautizy/carte-version");
check("version de la carte lisible sans compte", version.status === 200 && typeof version.json?.version === "string",
  `${version.status} ${JSON.stringify(version.json)}`);

// ---------- Rapports d'erreurs ----------
const R = "/api/collections/rapportsErreurs/records";
const report = await call("POST", R, { type: "PLANTAGE", message: "Test: contrat", pile: "at test", ecran: "HOME", versionAppli: "test", android: 34, appareil: "CI" });
check("l'appli envoie un rapport sans compte", report.status === 200, `${report.status} ${JSON.stringify(report.json)}`);
const bad = await call("POST", R, { type: "AUTRE", message: "x" });
check("un type inconnu est refusé", bad.status === 400, String(bad.status));
const listAnon = await call("GET", R);
check("personne d'autre ne lit les rapports", listAnon.status === 403, String(listAnon.status));
const user = await newUser("rapport");
const listUser = await call("GET", R, null, user.token);
check("même connecté, on ne lit pas les rapports", listUser.status === 403, String(listUser.status));
if (report.json?.id) {
  const viewUser = await call("GET", `${R}/${report.json.id}`, null, user.token);
  check("ni un rapport précis", viewUser.status === 403 || viewUser.status === 404, String(viewUser.status));
  const del = await call("DELETE", `${R}/${report.json.id}`, null, user.token);
  check("ni ne l'efface", del.status === 403 || del.status === 404, String(del.status));
  const listAdmin = await call("GET", `${R}?filter=(id='${report.json.id}')`, null, adminToken);
  check("l'administrateur lit le rapport", listAdmin.json?.items?.length === 1);
}

// ---------- Écritures regroupées : tout ou rien, avec les mêmes règles ----------
const other = await newUser("autre");
const mix = await call("POST", "/api/batch", {
  requests: [
    { method: "PATCH", url: `/api/collections/users/records/${user.id}`, body: { name: "Changé" } },
    { method: "PATCH", url: `/api/collections/users/records/${other.id}`, body: { name: "Pirate" } },
  ],
}, user.token);
check("un groupe avec une écriture interdite est refusé", mix.status >= 400, String(mix.status));
const me = await call("GET", `/api/collections/users/records/${user.id}`, null, user.token);
check("… et rien du groupe n'est écrit", me.json?.name === "rapport", JSON.stringify(me.json?.name));
const ok = await call("POST", "/api/batch", {
  requests: [{ method: "PATCH", url: `/api/collections/users/records/${user.id}`, body: { name: "Changé" } }],
}, user.token);
check("un groupe permis passe", ok.status === 200 && ok.json?.[0]?.status === 200, `${ok.status} ${JSON.stringify(ok.json)}`);
const tooMany = await call("POST", "/api/batch", {
  requests: Array.from({ length: 51 }, () => ({ method: "PATCH", url: `/api/collections/users/records/${user.id}`, body: { name: "x" } })),
}, user.token);
check("plus de 50 écritures d'un coup sont refusées", tooMany.status === 400, String(tooMany.status));

for (const u of [user, other]) await call("DELETE", `/api/collections/users/records/${u.id}`, null, adminToken);
console.log(`\n${passed} OK, ${failed} en échec`);
if (failed > 0) process.exit(1);
