// Vérifie les réservations (salonBookings) et commandes (salonOrders) sur un PocketBase lancé avec
// server/pocketbase/pb_migrations et pb_hooks.
// Usage : PB_URL=http://127.0.0.1:8090 PB_ADMIN_EMAIL=... PB_ADMIN_PASSWORD=... node reservations_commandes_contract.mjs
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
const B = "/api/collections/salonBookings/records";
const O = "/api/collections/salonOrders/records";

const admin = await call("POST", "/api/collections/_superusers/auth-with-password", { identity: ADMIN_EMAIL, password: ADMIN_PASSWORD });
if (admin.status !== 200) throw new Error("connexion administrateur impossible");

async function validatedSalon(user, kind, extra = {}) {
  const app = await call("POST", A, {
    applicant: user.id, requestedRole: kind, activityType: kind === "MERCHANT" ? "COSMETICS_SHOP" : "HAIR_SALON",
    businessName: "Salon " + kind, contactName: "Test", phone: "+213555123456", wilayaCode: 27,
    communeCode: "2701", address: "1 rue de test", status: "PENDING",
  }, user.token);
  if (app.status !== 200) throw new Error(`demande: ${app.status} ${JSON.stringify(app.json)}`);
  await call("PATCH", `${A}/${app.json.id}`, { status: "APPROVED" }, admin.json.token);
  const salon = await call("POST", S, {
    owner: user.id, kind, name: kind === "MERCHANT" ? "Boutique Lina" : "Salon Yasmine", wilayaCode: 27,
    communeName: "Mostaganem", address: "1 rue de test", phone: "+213555123456", bookingOpen: true, ...extra,
  }, user.token);
  if (salon.status !== 200) throw new Error(`salon: ${salon.status} ${JSON.stringify(salon.json)}`);
  return { appId: app.json.id, salonId: salon.json.id };
}

const day = (offset) => new Date(Date.now() + 3600000 + offset * 86400000).toISOString().slice(0, 10);

const pro = await newUser("pro");
const shop = await newUser("boutique");
const client = await newUser("cliente");
const other = await newUser("autre");

const proSalon = await validatedSalon(pro, "PROFESSIONAL");
const shopSalon = await validatedSalon(shop, "MERCHANT");
await call("POST", SV, { owner: pro.id, localKey: "svc_1", nameFr: "Brushing", nameAr: "تسريح", durationMinutes: 45, priceDzd: 1500, available: true }, pro.token);
await call("POST", SV, { owner: pro.id, localKey: "svc_2", nameFr: "Coloration", durationMinutes: 90, priceDzd: 4000, available: false }, pro.token);
await call("POST", PR, { owner: shop.id, localKey: "prod_1", nameFr: "Huile d'argan", brand: "DZ", salePriceDzd: 2500, inStock: true }, shop.token);
await call("POST", PR, { owner: shop.id, localKey: "prod_2", nameFr: "Savon noir", salePriceDzd: 600, inStock: true }, shop.token);
await call("POST", PR, { owner: shop.id, localKey: "prod_3", nameFr: "Masque", salePriceDzd: 900, inStock: false }, shop.token);

// --- Réservations ---
const booking = (extra = {}) => ({
  customer: client.id, salon: proSalon.salonId, serviceKey: "svc_1", day: day(2), time: "10:30",
  customerName: "Amina", customerPhone: "0555 12 34 56", notes: "", ...extra,
});
check("anonyme : réservation refusée", (await call("POST", B, booking())).status >= 400);
check("réservation au nom d'une autre cliente refusée", (await call("POST", B, booking(), other.token)).status >= 400);
check("le pro ne réserve pas dans son propre salon",
  (await call("POST", B, booking({ customer: pro.id }), pro.token)).status >= 400);
check("prestation inconnue refusée", (await call("POST", B, booking({ serviceKey: "svc_99" }), client.token)).status >= 400);
check("prestation indisponible refusée", (await call("POST", B, booking({ serviceKey: "svc_2" }), client.token)).status >= 400);
check("date passée refusée", (await call("POST", B, booking({ day: day(-1) }), client.token)).status >= 400);
check("date trop lointaine refusée", (await call("POST", B, booking({ day: day(90) }), client.token)).status >= 400);
check("heure invalide refusée", (await call("POST", B, booking({ time: "25:00" }), client.token)).status >= 400);
check("téléphone manquant refusé", (await call("POST", B, booking({ customerPhone: "12" }), client.token)).status >= 400);
check("une boutique ne prend pas de rendez-vous",
  (await call("POST", B, booking({ salon: shopSalon.salonId }), client.token)).status >= 400);

const sent = await call("POST", B, booking({ priceDzd: 1, status: "CONFIRMED", owner: other.id, serviceName: "Faux" }), client.token);
check("la cliente envoie une réservation", sent.status === 200, JSON.stringify(sent.json));
const b = sent.json || {};
check("le prix vient du salon, pas de l'appli", b.priceDzd === 1500, String(b.priceDzd));
check("le nom de la prestation vient du salon", b.serviceName === "Brushing");
check("la demande arrive en attente", b.status === "PENDING");
check("la demande arrive chez le propriétaire du salon", b.owner === pro.id);

const proList = await call("GET", B, null, pro.token);
check("le pro voit la réservation", proList.json?.totalItems === 1, JSON.stringify(proList.json));
const otherList = await call("GET", B, null, other.token);
check("une autre cliente ne voit rien", otherList.json?.totalItems === 0);
const anonList = await call("GET", B, null, null);
check("un visiteur anonyme ne voit rien", anonList.status !== 200 || anonList.json.totalItems === 0);

check("la cliente ne peut pas confirmer elle-même",
  (await call("PATCH", `${B}/${b.id}`, { status: "CONFIRMED" }, client.token)).status >= 400);
check("une autre cliente ne peut pas annuler", (await call("PATCH", `${B}/${b.id}`, { status: "CANCELLED" }, other.token)).status >= 400);
const confirmed = await call("PATCH", `${B}/${b.id}`, { status: "CONFIRMED", priceDzd: 5 }, pro.token);
check("le pro confirme", confirmed.status === 200, JSON.stringify(confirmed.json));
check("le pro ne change pas le prix en confirmant", confirmed.json?.priceDzd === 1500);
check("le pro ne peut pas revenir en attente", (await call("PATCH", `${B}/${b.id}`, { status: "PENDING" }, pro.token)).status >= 400);
check("la cliente annule un rendez-vous confirmé", (await call("PATCH", `${B}/${b.id}`, { status: "CANCELLED" }, client.token)).status === 200);
check("personne ne supprime une réservation", (await call("DELETE", `${B}/${b.id}`, null, client.token)).status >= 400);

const second = await call("POST", B, booking({ time: "15:00" }), client.token);
check("le pro refuse une demande", (await call("PATCH", `${B}/${second.json?.id}`, { status: "DECLINED" }, pro.token)).status === 200);

await call("PATCH", `${S}/${proSalon.salonId}`, { bookingOpen: false }, pro.token);
check("réservations fermées : demande refusée", (await call("POST", B, booking({ time: "16:00" }), client.token)).status >= 400);
await call("PATCH", `${S}/${proSalon.salonId}`, { bookingOpen: true }, pro.token);

for (let i = 0; i < 5; i++) {
  const r = await call("POST", B, booking({ customer: other.id, time: `1${i}:00` }), other.token);
  if (r.status !== 200) check(`demande ${i + 1} d'une autre cliente`, false, JSON.stringify(r.json));
}
check("pas plus de 5 demandes en attente par salon", (await call("POST", B, booking({ customer: other.id, time: "17:00" }), other.token)).status >= 400);

// --- Commandes ---
const order = (extra = {}) => ({
  customer: client.id, salon: shopSalon.salonId, items: [{ key: "prod_1", qty: 2 }, { key: "prod_2", qty: 1 }],
  deliveryMode: "LIVRAISON", wilayaCode: 27, commune: "Sidi Ali", address: "Cité 100 logements",
  customerName: "Amina", customerPhone: "0555123456", ...extra,
});
check("anonyme : commande refusée", (await call("POST", O, order())).status >= 400);
check("commande vide refusée", (await call("POST", O, order({ items: [] }), client.token)).status >= 400);
check("produit en rupture refusé", (await call("POST", O, order({ items: [{ key: "prod_3", qty: 1 }] }), client.token)).status >= 400);
check("produit d'une autre boutique refusé", (await call("POST", O, order({ items: [{ key: "svc_1", qty: 1 }] }), client.token)).status >= 400);
check("quantité invalide refusée", (await call("POST", O, order({ items: [{ key: "prod_1", qty: 0 }] }), client.token)).status >= 400);
check("produit en double refusé",
  (await call("POST", O, order({ items: [{ key: "prod_1", qty: 1 }, { key: "prod_1", qty: 1 }] }), client.token)).status >= 400);
check("livraison sans adresse refusée", (await call("POST", O, order({ address: "" }), client.token)).status >= 400);

const placed = await call("POST", O, order({ totalDzd: 1, items: [{ key: "prod_1", qty: 2, priceDzd: 1 }, { key: "prod_2", qty: 1 }] }), client.token);
check("la cliente passe commande", placed.status === 200, JSON.stringify(placed.json));
const o = placed.json || {};
check("le total vient des prix de la boutique", o.totalDzd === 2 * 2500 + 600, String(o.totalDzd));
check("les lignes portent le nom et le prix", Array.isArray(o.items) && o.items[0]?.name === "Huile d'argan" && o.items[0]?.priceDzd === 2500);
check("paiement en espèces", o.payment === "CASH");
check("la commande arrive chez la boutique", o.owner === shop.id);
const pickup = await call("POST", O, order({ deliveryMode: "RETRAIT", address: "" }), client.token);
check("retrait en boutique accepté sans adresse", pickup.status === 200, JSON.stringify(pickup.json));

check("la boutique voit les commandes", (await call("GET", O, null, shop.token)).json?.totalItems === 2);
check("le pro du salon ne voit pas ces commandes", (await call("GET", O, null, pro.token)).json?.totalItems === 0);
check("la cliente ne peut pas marquer livré", (await call("PATCH", `${O}/${o.id}`, { status: "DELIVERED" }, client.token)).status >= 400);
check("la boutique confirme", (await call("PATCH", `${O}/${o.id}`, { status: "CONFIRMED" }, shop.token)).status === 200);
check("la cliente ne peut plus annuler une commande confirmée",
  (await call("PATCH", `${O}/${o.id}`, { status: "CANCELLED" }, client.token)).status >= 400);
const delivered = await call("PATCH", `${O}/${o.id}`, { status: "DELIVERED", totalDzd: 1 }, shop.token);
check("la boutique marque livré", delivered.status === 200);
check("le total ne change pas", delivered.json?.totalDzd === 5600);
check("la cliente annule une commande en attente", (await call("PATCH", `${O}/${pickup.json?.id}`, { status: "CANCELLED" }, client.token)).status === 200);

await call("PATCH", `${A}/${shopSalon.appId}`, { status: "REJECTED" }, admin.json.token);
check("validation retirée : plus de commande", (await call("POST", O, order(), client.token)).status >= 400);

console.log(`\n${passed} réussis, ${failed} échoués`);
if (failed > 0) process.exit(1);
