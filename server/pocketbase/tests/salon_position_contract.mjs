// Vérifie la position GPS des salons et la carte publique des salons (salonsCarte) sur un
// PocketBase lancé avec server/pocketbase/pb_migrations et pb_hooks.
// Usage : PB_URL=http://127.0.0.1:8090 PB_ADMIN_EMAIL=... PB_ADMIN_PASSWORD=... node salon_position_contract.mjs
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
  return { status: res.status, json };
}

const run = Date.now().toString(36);
async function newUser(tag) {
  const email = `${tag}-pos-${run}@test.beautizy.dz`;
  const password = "Motdepasse123";
  const created = await call("POST", "/api/collections/users/records", { email, password, passwordConfirm: password, name: tag });
  if (created.status !== 200) throw new Error(`création ${tag}: ${created.status} ${JSON.stringify(created.json)}`);
  const auth = await call("POST", "/api/collections/users/auth-with-password", { identity: email, password });
  if (auth.status !== 200) throw new Error(`connexion ${tag}: ${auth.status}`);
  return { id: auth.json.record.id, token: auth.json.token };
}

const A = "/api/collections/proApplications/records";
const S = "/api/collections/salons/records";
const MAP = "/api/collections/salonsCarte/records";

async function apply(user, role) {
  const r = await call("POST", A, {
    applicant: user.id, requestedRole: role, activityType: role === "MERCHANT" ? "COSMETICS_SHOP" : "HAIR_SALON",
    businessName: "Salon " + role, contactName: "Test", phone: "+213555123456", wilayaCode: 27,
    communeCode: "2701", address: "1 rue de test", status: "PENDING",
  }, user.token);
  if (r.status !== 200) throw new Error(`demande: ${r.status} ${JSON.stringify(r.json)}`);
  return r.json.id;
}

const admin = await call("POST", "/api/collections/_superusers/auth-with-password", { identity: ADMIN_EMAIL, password: ADMIN_PASSWORD });
if (admin.status !== 200) throw new Error("connexion administrateur impossible");
const decide = (id, status) => call("PATCH", `${A}/${id}`, { status }, admin.json.token);

const pro = await newUser("pro");
const shop = await newUser("boutique");
const other = await newUser("autre");
const proApp = await apply(pro, "PROFESSIONAL");
const shopApp = await apply(shop, "MERCHANT");
await decide(proApp, "APPROVED");
await decide(shopApp, "APPROVED");

const salon = (owner, extra = {}) => ({
  owner, kind: "PROFESSIONAL", name: "Salon Position " + run, wilayaCode: 27, communeName: "Sidi Ali",
  address: "1 rue de test", phone: "+213555123456", bookingOpen: true, ...extra,
});

const onMap = async (id) => {
  const r = await call("GET", `${MAP}?perPage=500&filter=${encodeURIComponent(`id="${id}"`)}`);
  return { status: r.status, item: r.json?.items?.[0] ?? null };
};

// --- Sans position ---
const created = await call("POST", S, salon(pro.id, { activity: "HAIR_SALON" }), pro.token);
check("salon créé sans position", created.status === 200, JSON.stringify(created.json));
const salonId = created.json?.id;
const noPos = await onMap(salonId);
check("carte publique lisible sans compte", noPos.status === 200, String(noPos.status));
check("salon sans position absent de la carte", noPos.item === null);

// --- Position ---
check("le pro met la position de son salon",
  (await call("PATCH", `${S}/${salonId}`, { latitude: 36.1015, longitude: 0.4192 }, pro.token)).status === 200);
check("position hors d'Algérie refusée",
  (await call("PATCH", `${S}/${salonId}`, { latitude: 48.85, longitude: 2.35 }, pro.token)).status >= 400);
check("activité au mauvais format refusée",
  (await call("PATCH", `${S}/${salonId}`, { activity: "<b>x</b>" }, pro.token)).status >= 400);
check("un autre compte ne peut pas déplacer le salon",
  (await call("PATCH", `${S}/${salonId}`, { latitude: 35.7, longitude: -0.6 }, other.token)).status >= 400);

const shown = await onMap(salonId);
check("salon validé avec position sur la carte publique", shown.item !== null, JSON.stringify(shown));
check("position gardée", shown.item?.latitude === 36.1015 && shown.item?.longitude === 0.4192, JSON.stringify(shown.item));
check("activité sur la carte", shown.item?.activity === "HAIR_SALON");
check("carte publique sans adresse", shown.item && !("address" in shown.item));
check("carte publique sans téléphone", shown.item && !("phone" in shown.item));
check("carte publique non modifiable",
  (await call("POST", MAP, { name: "X" }, other.token)).status >= 400);

const full = await call("GET", `${S}/${salonId}`, null, other.token);
check("compte connecté : fiche complète avec position", full.json?.latitude === 36.1015 && full.json?.phone === "+213555123456");

// --- Boutique ---
const shopSalon = await call("POST", S, salon(shop.id, { kind: "MERCHANT", name: "Boutique " + run, activity: "COSMETICS_SHOP", latitude: 35.6971, longitude: -0.6308 }), shop.token);
check("boutique créée avec sa position", shopSalon.status === 200, JSON.stringify(shopSalon.json));
check("boutique sur la carte", (await onMap(shopSalon.json?.id)).item?.kind === "MERCHANT");
check("la boutique ne peut pas se dire salon de coiffure",
  (await call("PATCH", `${S}/${shopSalon.json?.id}`, { activity: "HAIR_SALON" }, shop.token)).status >= 400);
check("activité vide acceptée", (await call("PATCH", `${S}/${shopSalon.json?.id}`, { activity: "" }, shop.token)).status === 200);
check("la boutique garde l'activité de sa demande",
  (await call("PATCH", `${S}/${shopSalon.json?.id}`, { activity: "COSMETICS_SHOP" }, shop.token)).status === 200);

// --- Position retirée ---
check("le pro retire la position", (await call("PATCH", `${S}/${salonId}`, { latitude: 0, longitude: 0 }, pro.token)).status === 200);
check("salon sans position retiré de la carte", (await onMap(salonId)).item === null);
await call("PATCH", `${S}/${salonId}`, { latitude: 36.1015, longitude: 0.4192 }, pro.token);

// --- Validation retirée ---
await decide(proApp, "REJECTED");
check("validation retirée : salon retiré de la carte", (await onMap(salonId)).item === null);

console.log(`\n${passed} réussis, ${failed} échoués`);
if (failed > 0) process.exit(1);
