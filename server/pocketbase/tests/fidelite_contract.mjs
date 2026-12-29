// Vérifie la carte de fidélité (salons.loyalty*, salonBookings DONE, loyaltyCards) sur un PocketBase
// lancé avec server/pocketbase/pb_migrations et pb_hooks.
// Usage : PB_URL=http://127.0.0.1:8090 PB_ADMIN_EMAIL=... PB_ADMIN_PASSWORD=... node fidelite_contract.mjs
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

const run = Date.now().toString(36) + "f";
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
const L = "/api/collections/loyaltyCards/records";

const admin = await call("POST", "/api/collections/_superusers/auth-with-password", { identity: ADMIN_EMAIL, password: ADMIN_PASSWORD });
if (admin.status !== 200) throw new Error("connexion administrateur impossible");

async function validatedSalon(user, kind) {
  const app = await call("POST", A, {
    applicant: user.id, requestedRole: kind, activityType: kind === "MERCHANT" ? "COSMETICS_SHOP" : "HAIR_SALON",
    businessName: "Salon " + kind, contactName: "Test", phone: "+213555123456", wilayaCode: 27,
    communeCode: "2701", address: "1 rue de test", status: "PENDING",
  }, user.token);
  if (app.status !== 200) throw new Error(`demande: ${app.status} ${JSON.stringify(app.json)}`);
  await call("PATCH", `${A}/${app.json.id}`, { status: "APPROVED" }, admin.json.token);
  const salon = await call("POST", S, {
    owner: user.id, kind, name: kind === "MERCHANT" ? "Boutique Lina" : "Salon Yasmine", wilayaCode: 27,
    communeName: "Mostaganem", address: "1 rue de test", phone: "+213555123456", bookingOpen: true,
  }, user.token);
  if (salon.status !== 200) throw new Error(`salon: ${salon.status} ${JSON.stringify(salon.json)}`);
  return salon.json.id;
}

const day = (offset) => new Date(Date.now() + 3600000 + offset * 86400000).toISOString().slice(0, 10);

const pro = await newUser("pro");
const shop = await newUser("boutique");
const client = await newUser("cliente");
const other = await newUser("autre");
const proSalon = await validatedSalon(pro, "PROFESSIONAL");
const shopSalon = await validatedSalon(shop, "MERCHANT");
await call("POST", SV, { owner: pro.id, localKey: "svc_1", nameFr: "Brushing", durationMinutes: 45, priceDzd: 1500, available: true }, pro.token);
await call("POST", PR, { owner: shop.id, localKey: "prod_1", nameFr: "Huile d'argan", salePriceDzd: 2500, inStock: true }, shop.token);

// --- Réglages du salon ---
check("le pro ne peut pas activer sans récompense",
  (await call("PATCH", `${S}/${proSalon}`, { loyaltyOn: true, loyaltyStamps: 3, loyaltyReward: " " }, pro.token)).status >= 400);
check("le pro ne peut pas choisir moins de 3 passages",
  (await call("PATCH", `${S}/${proSalon}`, { loyaltyOn: true, loyaltyStamps: 1, loyaltyReward: "Brushing offert" }, pro.token)).status >= 400);
check("le pro ne peut pas choisir plus de 20 passages",
  (await call("PATCH", `${S}/${proSalon}`, { loyaltyOn: true, loyaltyStamps: 25, loyaltyReward: "Brushing offert" }, pro.token)).status >= 400);
check("une cliente ne règle pas la carte d'un salon",
  (await call("PATCH", `${S}/${proSalon}`, { loyaltyOn: true, loyaltyStamps: 3, loyaltyReward: "Tout gratuit" }, client.token)).status >= 400);

// Avant activation : une venue ne donne pas de tampon.
// Les rendez-vous du jour sont créés par l'administrateur : une cliente ne peut réserver qu'une
// heure encore à venir (creneaux.js), et le test doit pouvoir tourner à toute heure.
const booking = (extra = {}) => ({
  customer: client.id, owner: pro.id, salon: proSalon, salonName: "Salon Yasmine", serviceKey: "svc_1",
  serviceName: "Brushing", durationMinutes: 45, priceDzd: 1500, status: "PENDING", day: day(0), time: "10:30",
  customerName: "Amina", customerPhone: "0555123456", ...extra,
});
async function visit(extra = {}) {
  const b = await call("POST", B, booking(extra), admin.json.token);
  if (b.status !== 200) throw new Error(`réservation: ${b.status} ${JSON.stringify(b.json)}`);
  const c = await call("PATCH", `${B}/${b.json.id}`, { status: "CONFIRMED" }, pro.token);
  if (c.status !== 200) throw new Error(`confirmation: ${c.status} ${JSON.stringify(c.json)}`);
  return { id: b.json.id, done: await call("PATCH", `${B}/${b.json.id}`, { status: "DONE" }, pro.token) };
}
const before = await visit();
check("le pro marque une venue effectuée", before.done.status === 200, JSON.stringify(before.done.json));
check("carte désactivée : pas de carte créée", (await call("GET", L, null, client.token)).json?.totalItems === 0);

const on = await call("PATCH", `${S}/${proSalon}`, { loyaltyOn: true, loyaltyStamps: 3, loyaltyReward: "  Brushing offert  " }, pro.token);
check("le pro active sa carte (3 passages)", on.status === 200, JSON.stringify(on.json));
check("la récompense est nettoyée", on.json?.loyaltyReward === "Brushing offert");
const seen = await call("GET", `${S}/${proSalon}?fields=loyaltyOn,loyaltyStamps,loyaltyReward`, null, client.token);
check("une cliente inscrite voit la carte du salon", seen.json?.loyaltyOn === true && seen.json?.loyaltyStamps === 3);

// --- Statut DONE ---
const pending = await call("POST", B, booking({ time: "11:00" }), admin.json.token);
check("pas de venue sur une demande en attente",
  (await call("PATCH", `${B}/${pending.json?.id}`, { status: "DONE" }, pro.token)).status >= 400);
const future = await call("POST", B, booking({ day: day(3), time: "11:00" }), admin.json.token);
await call("PATCH", `${B}/${future.json?.id}`, { status: "CONFIRMED" }, pro.token);
check("pas de venue pour un rendez-vous à venir",
  (await call("PATCH", `${B}/${future.json?.id}`, { status: "DONE" }, pro.token)).status >= 400);
const own = await call("POST", B, booking({ time: "12:00" }), admin.json.token);
await call("PATCH", `${B}/${own.json?.id}`, { status: "CONFIRMED" }, pro.token);
check("la cliente ne marque pas sa venue elle-même",
  (await call("PATCH", `${B}/${own.json?.id}`, { status: "DONE" }, client.token)).status >= 400);
check("le pro ne revient pas en arrière après une venue",
  (await call("PATCH", `${B}/${before.id}`, { status: "CANCELLED" }, pro.token)).status >= 400);

// --- Tampons ---
const v1 = await call("PATCH", `${B}/${own.json?.id}`, { status: "DONE" }, pro.token);
check("venue n°1 acceptée", v1.status === 200, JSON.stringify(v1.json));
let cards = await call("GET", L, null, client.token);
let card = cards.json?.items?.[0] || {};
check("la carte est créée au premier passage", cards.json?.totalItems === 1, JSON.stringify(cards.json));
check("1 tampon sur 3", card.stamps === 1 && card.goal === 3, JSON.stringify(card));
check("la carte porte le nom du salon et la récompense", card.salonName === "Salon Yasmine" && card.reward === "Brushing offert");
check("la carte arrive chez le pro", card.owner === pro.id && card.customerName === "Amina");
check("une autre cliente ne voit pas la carte", (await call("GET", L, null, other.token)).json?.totalItems === 0);
check("un visiteur anonyme ne voit rien", (await call("GET", L, null, null)).json?.totalItems !== 1);
check("la cliente ne se donne pas de tampon", (await call("PATCH", `${L}/${card.id}`, { stamps: 2 }, client.token)).status >= 400);
const cheat = await call("PATCH", `${L}/${card.id}`, { stamps: 2, rewardsReady: 5 }, pro.token);
check("le pro ne change pas les tampons à la main", cheat.status === 200 && cheat.json?.stamps === 1 && cheat.json?.rewardsReady === 0, JSON.stringify(cheat.json));
check("personne ne crée une carte depuis l'appli",
  (await call("POST", L, { customer: client.id, owner: pro.id, salon: proSalon, stamps: 3 }, client.token)).status >= 400);
check("personne ne supprime une carte", (await call("DELETE", `${L}/${card.id}`, null, pro.token)).status >= 400);
check("pas de récompense à utiliser trop tôt",
  (await call("PATCH", `${L}/${card.id}`, { rewardsUsed: 1 }, pro.token)).status >= 400);

await visit({ time: "13:00" });
await visit({ time: "14:00" });
card = (await call("GET", `${L}/${card.id}`, null, client.token)).json || {};
check("au 3e passage : récompense gagnée et carte remise à zéro", card.stamps === 0 && card.rewardsReady === 1 && card.totalStamps === 3, JSON.stringify(card));
check("la cliente n'utilise pas sa récompense elle-même",
  (await call("PATCH", `${L}/${card.id}`, { rewardsUsed: 1 }, client.token)).status >= 400);
const used = await call("PATCH", `${L}/${card.id}`, { rewardsUsed: 1 }, pro.token);
check("le pro marque la récompense comme utilisée", used.status === 200 && used.json?.rewardsReady === 0 && used.json?.rewardsUsed === 1, JSON.stringify(used.json));
check("pas deux fois la même récompense", (await call("PATCH", `${L}/${card.id}`, { rewardsUsed: 1 }, pro.token)).status === 200
  && (await call("GET", `${L}/${card.id}`, null, pro.token)).json?.rewardsUsed === 1);
check("pas de récompense en plus", (await call("PATCH", `${L}/${card.id}`, { rewardsUsed: 2 }, pro.token)).status >= 400);

// --- Commandes remises (boutiques) ---
await call("PATCH", `${S}/${shopSalon}`, { loyaltyOn: true, loyaltyStamps: 5, loyaltyReward: "Un savon offert" }, shop.token);
const o = await call("POST", O, {
  customer: client.id, salon: shopSalon, items: [{ key: "prod_1", qty: 1 }], deliveryMode: "RETRAIT",
  customerName: "Amina", customerPhone: "0555123456",
}, client.token);
await call("PATCH", `${O}/${o.json?.id}`, { status: "CONFIRMED" }, shop.token);
const handed = await call("PATCH", `${O}/${o.json?.id}`, { status: "DELIVERED" }, shop.token);
check("la boutique remet la commande", handed.status === 200);
cards = await call("GET", `${L}?sort=created`, null, client.token);
check("la cliente a deux cartes", cards.json?.totalItems === 2, JSON.stringify(cards.json));
const shopCard = (cards.json?.items || []).find((c) => c.salon === shopSalon) || {};
check("une commande remise vaut un tampon", shopCard.stamps === 1 && shopCard.goal === 5);
check("le pro du salon ne voit pas la carte de la boutique", (await call("GET", L, null, pro.token)).json?.totalItems === 1);

// --- Carte désactivée ensuite ---
await call("PATCH", `${S}/${proSalon}`, { loyaltyOn: false }, pro.token);
await visit({ time: "15:00" });
card = (await call("GET", `${L}/${card.id}`, null, client.token)).json || {};
check("carte désactivée : plus de nouveau tampon, la carte reste", card.stamps === 0 && card.totalStamps === 3);

console.log(`\n${passed} réussis, ${failed} échoués`);
if (failed > 0) process.exit(1);
