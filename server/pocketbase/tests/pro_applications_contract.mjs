// Vérifie les règles d'accès des demandes pro sur un PocketBase lancé avec
// server/pocketbase/pb_migrations et pb_hooks.
// Usage : PB_URL=http://127.0.0.1:8090 PB_ADMIN_EMAIL=... PB_ADMIN_PASSWORD=... node pro_applications_contract.mjs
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

const draft = (applicant, extra = {}) => ({
  applicant,
  requestedRole: "PROFESSIONAL",
  activityType: "HAIR_SALON",
  businessName: "Salon Yasmine",
  contactName: "Yasmine B.",
  phone: "+213555123456",
  wilayaCode: 16,
  communeCode: "1601",
  address: "12 rue Didouche Mourad",
  tradeRegisterNumber: "",
  message: "",
  status: "PENDING",
  ...extra,
});

const C = "/api/collections/proApplications/records";
const a = await newUser("a");
const b = await newUser("b");

check("anonyme : création refusée", (await call("POST", C, draft(a.id))).status >= 400);
check("création directement APPROVED refusée", (await call("POST", C, draft(a.id, { status: "APPROVED" }), a.token)).status >= 400);
check("création au nom d'un autre compte refusée", (await call("POST", C, draft(b.id), a.token)).status >= 400);
check("création avec un motif de décision refusée", (await call("POST", C, draft(a.id, { decisionReason: "ok" }), a.token)).status >= 400);
check("création avec rôle ADMIN refusée", (await call("POST", C, draft(a.id, { requestedRole: "ADMIN" }), a.token)).status >= 400);

const created = await call("POST", C, draft(a.id), a.token);
check("création en attente acceptée", created.status === 200, JSON.stringify(created.json));
const recId = created.json?.id;
check("deuxième demande du même compte refusée", (await call("POST", C, draft(a.id), a.token)).status >= 400);

check("le demandeur ne peut pas s'accepter lui-même", (await call("PATCH", `${C}/${recId}`, { status: "APPROVED" }, a.token)).status >= 400);
check("le demandeur ne peut pas modifier une demande en attente", (await call("PATCH", `${C}/${recId}`, { businessName: "Autre" }, a.token)).status >= 400);
check("le demandeur ne peut pas supprimer sa demande", (await call("DELETE", `${C}/${recId}`, null, a.token)).status >= 400);

const listB = await call("GET", C, null, b.token);
check("un autre compte ne voit pas la demande", listB.status === 200 && listB.json.totalItems === 0, JSON.stringify(listB.json));
const listAnon = await call("GET", C, null, null);
check("un visiteur anonyme ne voit rien", listAnon.status !== 200 || listAnon.json.totalItems === 0);
check("un autre compte ne peut pas l'accepter", (await call("PATCH", `${C}/${recId}`, { status: "APPROVED" }, b.token)).status >= 400);

const listA = await call("GET", `${C}?filter=${encodeURIComponent(`applicant="${a.id}"`)}`, null, a.token);
check("le demandeur voit sa demande en attente", listA.json?.items?.[0]?.status === "PENDING");

const admin = await call("POST", "/api/collections/_superusers/auth-with-password", { identity: ADMIN_EMAIL, password: ADMIN_PASSWORD });
check("connexion de l'administrateur du serveur", admin.status === 200);
const adminToken = admin.json?.token;

const approved = await call("PATCH", `${C}/${recId}`, { status: "APPROVED" }, adminToken);
check("l'administrateur accepte la demande", approved.status === 200, JSON.stringify(approved.json));
const afterApprove = await call("GET", `${C}/${recId}`, null, a.token);
check("le demandeur lit APPROVED", afterApprove.json?.status === "APPROVED");
check("la date de décision est remplie par le serveur", !!afterApprove.json?.decidedAt);
check("renvoi impossible après acceptation", (await call("PATCH", `${C}/${recId}`, { status: "PENDING" }, a.token)).status >= 400);

await call("PATCH", `${C}/${recId}`, { status: "REJECTED", decisionReason: "Adresse incomplète" }, adminToken);
check("le demandeur ne peut pas passer de REJECTED à APPROVED", (await call("PATCH", `${C}/${recId}`, { status: "APPROVED" }, a.token)).status >= 400);
check("renvoi qui garde le motif refusé",
  (await call("PATCH", `${C}/${recId}`, { status: "PENDING", decisionReason: "Je garde" }, a.token)).status >= 400);
const resent = await call("PATCH", `${C}/${recId}`, { ...draft(a.id), applicant: undefined, decisionReason: "", address: "12 rue Didouche Mourad, Alger-Centre" }, a.token);
check("renvoi après refus accepté", resent.status === 200, JSON.stringify(resent.json));
check("renvoi : statut en attente, date de décision effacée", resent.json?.status === "PENDING" && !resent.json?.decidedAt);

console.log(`\n${passed} vérifications réussies, ${failed} en échec`);
process.exit(failed === 0 ? 0 : 1);
