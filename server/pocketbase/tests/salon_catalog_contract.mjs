// Vérifie les règles d'accès des salons, prestations, produits et photos sur un PocketBase lancé
// avec server/pocketbase/pb_migrations et pb_hooks.
// Usage : PB_URL=http://127.0.0.1:8090 PB_ADMIN_EMAIL=... PB_ADMIN_PASSWORD=... node salon_catalog_contract.mjs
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

async function upload(path, fields, fileBytes, fileName, mime, token) {
  const form = new FormData();
  for (const [k, v] of Object.entries(fields)) form.append(k, String(v));
  form.append("image", new Blob([fileBytes], { type: mime }), fileName);
  const headers = {};
  if (token) headers.Authorization = token;
  const res = await fetch(BASE + path, { method: "POST", headers, body: form });
  let json = null;
  try { json = await res.json(); } catch (_) {}
  return { status: res.status, json };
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

const A = "/api/collections/proApplications/records";
const S = "/api/collections/salons/records";
const SV = "/api/collections/salonServices/records";
const PR = "/api/collections/salonProducts/records";
const PH = "/api/collections/salonPhotos/records";

async function apply(user, role) {
  const r = await call("POST", A, {
    applicant: user.id, requestedRole: role, activityType: role === "MERCHANT" ? "COSMETICS_SHOP" : "HAIR_SALON",
    businessName: "Salon " + role, contactName: "Test", phone: "+213555123456", wilayaCode: 31,
    communeCode: "3101", address: "1 rue de test", status: "PENDING",
  }, user.token);
  if (r.status !== 200) throw new Error(`demande: ${r.status} ${JSON.stringify(r.json)}`);
  return r.json.id;
}

const admin = await call("POST", "/api/collections/_superusers/auth-with-password", { identity: ADMIN_EMAIL, password: ADMIN_PASSWORD });
if (admin.status !== 200) throw new Error("connexion administrateur impossible");
const decide = (id, status) => call("PATCH", `${A}/${id}`, { status }, admin.json.token);

const pro = await newUser("pro");
const pending = await newUser("attente");
const shop = await newUser("boutique");
const client = await newUser("cliente");

const proApp = await apply(pro, "PROFESSIONAL");
await apply(pending, "PROFESSIONAL");
const shopApp = await apply(shop, "MERCHANT");
await decide(proApp, "APPROVED");
await decide(shopApp, "APPROVED");

const salon = (owner, extra = {}) => ({
  owner, kind: "PROFESSIONAL", name: "Salon Yasmine", wilayaCode: 31, communeName: "Oran",
  address: "1 rue de test", phone: "+213555123456", openingHours: "09:00 - 19:00",
  workingDays: "Sam,Dim,Lun", bookingOpen: true, ...extra,
});

// --- Salons ---
check("anonyme : création de salon refusée", (await call("POST", S, salon(pro.id))).status >= 400);
check("demande en attente : création de salon refusée", (await call("POST", S, salon(pending.id), pending.token)).status >= 400);
check("cliente sans demande : création de salon refusée", (await call("POST", S, salon(client.id), client.token)).status >= 400);
check("salon au nom d'un autre compte refusé", (await call("POST", S, salon(pending.id), pro.token)).status >= 400);
check("rôle différent de celui validé refusé", (await call("POST", S, salon(pro.id, { kind: "MERCHANT" }), pro.token)).status >= 400);
const proSalon = await call("POST", S, salon(pro.id), pro.token);
check("le pro validé crée son salon", proSalon.status === 200, JSON.stringify(proSalon.json));
check("deuxième salon du même compte refusé", (await call("POST", S, salon(pro.id), pro.token)).status >= 400);
const shopSalon = await call("POST", S, salon(shop.id, { kind: "MERCHANT", name: "Boutique Lina" }), shop.token);
check("le commerçant validé crée sa boutique", shopSalon.status === 200, JSON.stringify(shopSalon.json));

const salonId = proSalon.json?.id;
check("le pro modifie son salon", (await call("PATCH", `${S}/${salonId}`, { name: "Salon Yasmine Oran" }, pro.token)).status === 200);
check("le pro ne peut pas changer son rôle", (await call("PATCH", `${S}/${salonId}`, { kind: "MERCHANT" }, pro.token)).status >= 400);
check("le pro ne peut pas donner son salon", (await call("PATCH", `${S}/${salonId}`, { owner: client.id }, pro.token)).status >= 400);
check("un autre compte ne peut pas modifier le salon", (await call("PATCH", `${S}/${salonId}`, { name: "X" }, client.token)).status >= 400);
check("un autre compte ne peut pas supprimer le salon", (await call("DELETE", `${S}/${salonId}`, null, client.token)).status >= 400);

// --- Prestations ---
const service = (owner, extra = {}) => ({
  owner, localKey: "svc_1", nameFr: "Brushing", nameAr: "تسريح", durationMinutes: 45, priceDzd: 1500, available: true, ...extra,
});
check("prestation sans salon refusée", (await call("POST", SV, service(pending.id), pending.token)).status >= 400);
check("prestation au nom d'un autre compte refusée", (await call("POST", SV, service(shop.id), pro.token)).status >= 400);
const srv = await call("POST", SV, service(pro.id), pro.token);
check("le pro ajoute une prestation", srv.status === 200, JSON.stringify(srv.json));
check("même identifiant de prestation refusé", (await call("POST", SV, service(pro.id), pro.token)).status >= 400);
check("identifiant de prestation invalide refusé", (await call("POST", SV, service(pro.id, { localKey: "../x" }), pro.token)).status >= 400);
const srvId = srv.json?.id;
check("le pro change le prix", (await call("PATCH", `${SV}/${srvId}`, { priceDzd: 1800 }, pro.token)).status === 200);
check("le pro ne peut pas donner la prestation", (await call("PATCH", `${SV}/${srvId}`, { owner: shop.id }, pro.token)).status >= 400);
check("un autre compte ne peut pas changer le prix", (await call("PATCH", `${SV}/${srvId}`, { priceDzd: 1 }, shop.token)).status >= 400);
check("un autre compte ne peut pas supprimer la prestation", (await call("DELETE", `${SV}/${srvId}`, null, shop.token)).status >= 400);

// --- Produits ---
const prod = await call("POST", PR, { owner: shop.id, localKey: "prod_custom_1", nameFr: "Huile d'argan", brand: "DZ", salePriceDzd: 2500, inStock: true }, shop.token);
check("le commerçant ajoute un produit", prod.status === 200, JSON.stringify(prod.json));
check("produit au nom d'un autre compte refusé", (await call("POST", PR, { owner: pro.id, localKey: "p2", nameFr: "X" }, shop.token)).status >= 400);

// --- Photos ---
const png = Buffer.from(
  "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==", "base64");
const photo = await upload(PH, { owner: pro.id, localKey: "photo1", caption: "Ambiance", tag: "Coiffure" }, png, "salon.png", "image/png", pro.token);
check("le pro envoie une photo", photo.status === 200, JSON.stringify(photo.json));
check("un fichier qui n'est pas une image est refusé",
  (await upload(PH, { owner: pro.id, localKey: "photo2" }, Buffer.from("bonjour"), "note.txt", "text/plain", pro.token)).status >= 400);
check("photo au nom d'un autre compte refusée",
  (await upload(PH, { owner: shop.id, localKey: "photo3" }, png, "a.png", "image/png", pro.token)).status >= 400);
check("le pro change la légende", (await call("PATCH", `${PH}/${photo.json?.id}`, { caption: "Nouvelle" }, pro.token)).status === 200);

// --- Lecture par les clientes ---
const anonSalons = await call("GET", S, null, null);
check("un visiteur anonyme ne voit aucun salon", anonSalons.status !== 200 || anonSalons.json.totalItems === 0);
const anonServices = await call("GET", SV, null, null);
check("un visiteur anonyme ne voit aucune prestation", anonServices.status !== 200 || anonServices.json.totalItems === 0);
const seen = await call("GET", `${S}?filter=${encodeURIComponent(`owner="${pro.id}"`)}`, null, client.token);
check("une cliente inscrite voit le salon validé", seen.json?.totalItems === 1, JSON.stringify(seen.json));
const seenSrv = await call("GET", `${SV}?filter=${encodeURIComponent(`owner="${pro.id}"`)}`, null, client.token);
check("une cliente inscrite voit ses prestations", seenSrv.json?.items?.[0]?.priceDzd === 1800, JSON.stringify(seenSrv.json));
const seenPh = await call("GET", `${PH}?filter=${encodeURIComponent(`owner="${pro.id}"`)}`, null, client.token);
const ph = seenPh.json?.items?.[0];
check("une cliente inscrite voit ses photos", !!ph?.image, JSON.stringify(seenPh.json));
if (ph?.image) {
  const file = await fetch(`${BASE}/api/files/salonPhotos/${ph.id}/${ph.image}?thumb=400x400`);
  check("l'image de la photo se télécharge", file.status === 200 && (file.headers.get("content-type") || "").startsWith("image/"));
}

// --- Validation retirée ---
await decide(proApp, "REJECTED");
const hidden = await call("GET", `${S}?filter=${encodeURIComponent(`owner="${pro.id}"`)}`, null, client.token);
check("validation retirée : le salon n'est plus visible", hidden.json?.totalItems === 0, JSON.stringify(hidden.json));
const hiddenSrv = await call("GET", `${SV}?filter=${encodeURIComponent(`owner="${pro.id}"`)}`, null, client.token);
check("validation retirée : les prestations ne sont plus visibles", hiddenSrv.json?.totalItems === 0);
const own = await call("GET", `${S}?filter=${encodeURIComponent(`owner="${pro.id}"`)}`, null, pro.token);
check("le pro voit toujours son salon", own.json?.totalItems === 1);
check("validation retirée : nouvelle prestation refusée",
  (await call("POST", SV, service(pro.id, { localKey: "apres-refus" }), pro.token)).status >= 400);
check("validation retirée : prix non modifiable", (await call("PATCH", `${SV}/${srvId}`, { priceDzd: 1 }, pro.token)).status >= 400);
check("validation retirée : salon non modifiable", (await call("PATCH", `${S}/${salonId}`, { name: "Encore" }, pro.token)).status >= 400);
check("le pro supprime sa prestation", (await call("DELETE", `${SV}/${srvId}`, null, pro.token)).status === 204);

console.log(`\n${passed} réussis, ${failed} échoués`);
if (failed > 0) process.exit(1);
