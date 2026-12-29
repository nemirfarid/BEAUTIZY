// Vérifie les créneaux libres (GET /api/beautizy/creneaux/{salon}) et le refus d'un créneau pris,
// sur un PocketBase lancé avec server/pocketbase/pb_migrations et pb_hooks.
// Usage : PB_URL=http://127.0.0.1:8090 PB_ADMIN_EMAIL=... PB_ADMIN_PASSWORD=... node creneaux_contract.mjs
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
  const email = `${tag}-cr-${run}@test.beautizy.dz`;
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
const B = "/api/collections/salonBookings/records";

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
  return salon.json.id;
}

// Jours et heures d'Algérie (UTC+1, sans heure d'été).
const day = (offset) => new Date(Date.now() + 3600000 + offset * 86400000).toISOString().slice(0, 10);
const weekday = (iso) => new Date(iso + "T12:00:00Z").getUTCDay();
const DAY_NAMES = ["Dim", "Lun", "Mar", "Mer", "Jeu", "Ven", "Sam"];

const pro = await newUser("pro");
const shop = await newUser("boutique");
const client = await newUser("cliente");
const other = await newUser("autre");
const salonId = await validatedSalon(pro, "PROFESSIONAL", { openingHours: "09:00 - 12:00" });
const shopId = await validatedSalon(shop, "MERCHANT");
await call("POST", SV, { owner: pro.id, localKey: "svc_1", nameFr: "Brushing", durationMinutes: 45, priceDzd: 1500, available: true }, pro.token);
await call("POST", SV, { owner: pro.id, localKey: "svc_off", nameFr: "Lissage", durationMinutes: 120, priceDzd: 9000, available: false }, pro.token);

const D = day(2);
const slots = (token, d = D, service = "svc_1", salon = salonId) =>
  call("GET", `/api/beautizy/creneaux/${salon}?day=${d}&service=${service}`, null, token);
const booking = (extra = {}) => ({
  customer: client.id, salon: salonId, serviceKey: "svc_1", day: D, time: "10:00",
  customerName: "Amina", customerPhone: "0555123456", ...extra,
});
const same = (a, b) => JSON.stringify(a) === JSON.stringify(b);

// --- Lecture des créneaux ---
check("anonyme : créneaux refusés", (await slots(null)).status === 401);
const first = await slots(client.token);
check("créneaux d'un salon ouvert de 9 h à 12 h, prestation de 45 min", first.status === 200
  && same(first.json?.slots, ["09:00", "09:30", "10:00", "10:30", "11:00"]), JSON.stringify(first.json));
check("la durée de la prestation est donnée", first.json?.durationMinutes === 45);
check("pas de confirmation automatique par défaut", first.json?.autoConfirm === false);
check("prestation inconnue refusée", (await slots(client.token, D, "svc_99")).status === 400);
check("prestation indisponible refusée", (await slots(client.token, D, "svc_off")).status === 400);
check("une boutique n'a pas de créneaux", (await slots(client.token, D, "svc_1", shopId)).status === 400);
check("date passée refusée", (await slots(client.token, day(-1))).status === 400);
check("date trop lointaine refusée", (await slots(client.token, day(90))).status === 400);
check("salon inconnu", (await slots(client.token, D, "svc_1", "inconnu123")).status === 404);

// --- Un créneau pris n'est plus proposé ni accepté ---
const sent = await call("POST", B, booking(), client.token);
check("la cliente réserve 10 h", sent.status === 200 && sent.json?.status === "PENDING", JSON.stringify(sent.json));
const after = await slots(other.token);
check("10 h prise : 9 h 30, 10 h et 10 h 30 ne sont plus proposées", same(after.json?.slots, ["09:00", "11:00"]), JSON.stringify(after.json));
check("une autre cliente ne prend pas 10 h 15", (await call("POST", B, booking({ customer: other.id, time: "10:15" }), other.token)).status === 400);
check("ni 9 h 30, qui déborde sur 10 h", (await call("POST", B, booking({ customer: other.id, time: "09:30" }), other.token)).status === 400);
check("avant l'ouverture refusé", (await call("POST", B, booking({ customer: other.id, time: "08:00" }), other.token)).status === 400);
check("prestation qui finit après la fermeture refusée", (await call("POST", B, booking({ customer: other.id, time: "11:30" }), other.token)).status === 400);
const eleven = await call("POST", B, booking({ customer: other.id, time: "11:00" }), other.token);
check("11 h reste libre", eleven.status === 200, JSON.stringify(eleven.json));

// --- Plusieurs clientes en même temps ---
check("une cliente ne change pas le nombre de places", (await call("PATCH", `${S}/${salonId}`, { seats: 3 }, client.token)).status >= 400);
check("pas plus de 20 places", (await call("PATCH", `${S}/${salonId}`, { seats: 30 }, pro.token)).status >= 400);
const two = await call("PATCH", `${S}/${salonId}`, { seats: 2 }, pro.token);
check("le pro reçoit 2 clientes en même temps", two.status === 200 && two.json?.seats === 2, JSON.stringify(two.json));
check("avec 2 places, 10 h est de nouveau proposée", (await slots(other.token)).json?.slots?.includes("10:00"));
const second = await call("POST", B, booking({ customer: other.id, time: "10:00" }), other.token);
check("une deuxième cliente prend 10 h", second.status === 200, JSON.stringify(second.json));
check("une troisième non", !(await slots(other.token)).json?.slots?.includes("10:00"));

// --- Un rendez-vous annulé ou refusé libère la place ---
await call("PATCH", `${B}/${sent.json?.id}`, { status: "CANCELLED" }, client.token);
check("annulé : 10 h libre de nouveau", (await slots(client.token)).json?.slots?.includes("10:00"));
await call("PATCH", `${B}/${second.json?.id}`, { status: "DECLINED" }, pro.token);
await call("PATCH", `${S}/${salonId}`, { seats: 1 }, pro.token);
check("refusé : 10 h libre aussi avec une seule place", (await slots(client.token)).json?.slots?.includes("10:00"));

// --- Jours de travail ---
const closedName = DAY_NAMES[(weekday(D) + 1) % 7];
await call("PATCH", `${S}/${salonId}`, { workingDays: closedName }, pro.token);
const closed = await slots(client.token);
check("jour non travaillé : aucun créneau", closed.status === 200 && same(closed.json?.slots, []), JSON.stringify(closed.json));
check("jour non travaillé : réservation refusée", (await call("POST", B, booking({ time: "09:00" }), client.token)).status === 400);
await call("PATCH", `${S}/${salonId}`, { workingDays: DAY_NAMES[weekday(D)] + "," + closedName }, pro.token);
check("jour travaillé : créneaux de retour", (await slots(client.token)).json?.slots?.length > 0);

// --- Confirmation automatique ---
check("une cliente n'active pas la confirmation automatique",
  (await call("PATCH", `${S}/${salonId}`, { autoConfirm: true }, client.token)).status >= 400);
await call("PATCH", `${S}/${salonId}`, { autoConfirm: true }, pro.token);
check("les créneaux annoncent la confirmation automatique", (await slots(client.token)).json?.autoConfirm === true);
const auto = await call("POST", B, booking({ time: "09:00", status: "PENDING" }), client.token);
check("confirmation automatique : le rendez-vous arrive confirmé", auto.status === 200 && auto.json?.status === "CONFIRMED", JSON.stringify(auto.json));
check("confirmation automatique : le créneau reste vérifié",
  (await call("POST", B, booking({ customer: other.id, time: "09:00" }), other.token)).status === 400);
await call("PATCH", `${S}/${salonId}`, { autoConfirm: false }, pro.token);

// --- Aujourd'hui : pas d'heure passée ni trop proche ---
await call("PATCH", `${S}/${salonId}`, { openingHours: "00:00 - 23:59", workingDays: "" }, pro.token);
const now = new Date(Date.now() + 3600000);
const nowMinutes = now.getUTCHours() * 60 + now.getUTCMinutes();
if (nowMinutes + 15 + 45 <= 23 * 60 + 59) {
  const soon = nowMinutes + 15;
  const hhmm = String(Math.floor(soon / 60)).padStart(2, "0") + ":" + String(soon % 60).padStart(2, "0");
  check("aujourd'hui : une heure trop proche est refusée",
    (await call("POST", B, booking({ day: day(0), time: hhmm }), client.token)).status === 400);
  const today = await slots(client.token, day(0));
  check("aujourd'hui : aucun créneau dans l'heure qui vient", today.status === 200
    && (today.json?.slots || []).every((t) => Number(t.slice(0, 2)) * 60 + Number(t.slice(3)) >= nowMinutes + 60), JSON.stringify(today.json));
}

console.log(`\n${passed} réussis, ${failed} échoués`);
if (failed > 0) process.exit(1);
