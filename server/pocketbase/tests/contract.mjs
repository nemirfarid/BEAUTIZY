// Tests de contrat des règles du serveur BEAUTIZY (PocketBase), sans dépendance (Node >= 18).
// Usage : PB_URL=http://127.0.0.1:8090 PB_ADMIN_EMAIL=... PB_ADMIN_PASSWORD=... node contract.mjs
const base = (process.env.PB_URL || "http://127.0.0.1:8090").replace(/\/$/, "");
let failures = 0;
let passed = 0;

async function call(method, path, { token, body } = {}) {
  const res = await fetch(base + path, {
    method,
    headers: {
      "Content-Type": "application/json",
      ...(token ? { Authorization: token } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  let json = null;
  try { json = await res.json(); } catch (_) {}
  return { status: res.status, json };
}

function check(name, cond, detail = "") {
  if (cond) { passed++; console.log("ok   - " + name); }
  else { failures++; console.log("FAIL - " + name + (detail ? " :: " + detail : "")); }
}

const ok = (r) => r.status >= 200 && r.status < 300;
const stamp = Date.now();

async function register(tag) {
  const email = `${tag}.${stamp}@example.test`;
  const password = "Motdepasse-Test-" + stamp;
  const reg = await call("POST", "/api/collections/users/records", {
    body: { email, password, passwordConfirm: password, name: tag },
  });
  check(`inscription ${tag}`, ok(reg), JSON.stringify(reg.json));
  const auth = await call("POST", "/api/collections/users/auth-with-password", {
    body: { identity: email, password },
  });
  check(`connexion ${tag}`, ok(auth) && auth.json.token, JSON.stringify(auth.json));
  return { token: auth.json.token, id: auth.json.record.id };
}

const admin = await call("POST", "/api/collections/_superusers/auth-with-password", {
  body: { identity: process.env.PB_ADMIN_EMAIL, password: process.env.PB_ADMIN_PASSWORD },
});
check("connexion administrateur", ok(admin), JSON.stringify(admin.json));

// --- Salons ---
const anonList = await call("GET", "/api/collections/establishments/records");
check("salons : lecture publique", ok(anonList));
const estBody = { slug: "est_test_" + stamp, nameFr: "Salon test", wilayaCode: 31, categoryIds: ["cat_coiffure"] };
const anonCreate = await call("POST", "/api/collections/establishments/records", { body: estBody });
check("salons : création refusée sans compte", !ok(anonCreate), String(anonCreate.status));

const a = await register("alice");
const b = await register("bob");

const userCreate = await call("POST", "/api/collections/establishments/records", { token: a.token, body: estBody });
check("salons : création refusée à un utilisateur normal", !ok(userCreate), String(userCreate.status));
const adminCreate = await call("POST", "/api/collections/establishments/records", { token: admin.json.token, body: estBody });
check("salons : création permise à l'administrateur", ok(adminCreate), JSON.stringify(adminCreate.json));
if (ok(adminCreate)) {
  const userUpdate = await call("PATCH", `/api/collections/establishments/records/${adminCreate.json.id}`, {
    token: a.token, body: { nameFr: "Piraté" },
  });
  check("salons : modification refusée à un utilisateur normal", !ok(userUpdate), String(userUpdate.status));
}

// --- Rendez-vous ---
const appt = {
  user: a.id, ticketCode: "VRO-1", establishmentId: "est_oran_vero_akid", serviceId: "srv_1",
  dateLabel: "Sam 30 Nov", timeSlot: "14:00", priceDzd: 8500, status: "UPCOMING", notes: "",
};
const created = await call("POST", "/api/collections/appointments/records", { token: a.token, body: appt });
check("RDV : création pour soi-même", ok(created), JSON.stringify(created.json));
const forOther = await call("POST", "/api/collections/appointments/records", { token: a.token, body: { ...appt, user: b.id } });
check("RDV : création au nom d'un autre refusée", !ok(forOther), String(forOther.status));
const completed = await call("POST", "/api/collections/appointments/records", { token: a.token, body: { ...appt, status: "COMPLETED" } });
check("RDV : création directement « terminé » refusée", !ok(completed), String(completed.status));
const anonAppt = await call("POST", "/api/collections/appointments/records", { body: appt });
check("RDV : création sans compte refusée", !ok(anonAppt), String(anonAppt.status));

const id = created.json?.id;
const bList = await call("GET", "/api/collections/appointments/records", { token: b.token });
check("RDV : un autre utilisateur ne voit pas les RDV d'Alice", ok(bList) && bList.json.items.length === 0, JSON.stringify(bList.json));
const anonApptList = await call("GET", "/api/collections/appointments/records");
check("RDV : rien de visible sans compte", ok(anonApptList) && anonApptList.json.items.length === 0);
const bView = await call("GET", `/api/collections/appointments/records/${id}`, { token: b.token });
check("RDV : lecture directe par un autre refusée", !ok(bView), String(bView.status));
const aList = await call("GET", "/api/collections/appointments/records?sort=-created", { token: a.token });
check("RDV : Alice voit son RDV", ok(aList) && aList.json.items.length === 1);

const priceChange = await call("PATCH", `/api/collections/appointments/records/${id}`, { token: a.token, body: { priceDzd: 1 } });
check("RDV : changement de prix refusé", !ok(priceChange), String(priceChange.status));
const salonChange = await call("PATCH", `/api/collections/appointments/records/${id}`, { token: a.token, body: { establishmentId: "autre" } });
check("RDV : changement de salon refusé", !ok(salonChange), String(salonChange.status));
const toCompleted = await call("PATCH", `/api/collections/appointments/records/${id}`, { token: a.token, body: { status: "COMPLETED" } });
check("RDV : passage à « terminé » refusé", !ok(toCompleted), String(toCompleted.status));
const bCancel = await call("PATCH", `/api/collections/appointments/records/${id}`, { token: b.token, body: { status: "CANCELLED" } });
check("RDV : annulation par un autre refusée", !ok(bCancel), String(bCancel.status));
const cancel = await call("PATCH", `/api/collections/appointments/records/${id}`, { token: a.token, body: { status: "CANCELLED" } });
check("RDV : annulation par Alice permise", ok(cancel) && cancel.json.status === "CANCELLED", JSON.stringify(cancel.json));
const del = await call("DELETE", `/api/collections/appointments/records/${id}`, { token: a.token });
check("RDV : suppression refusée", !ok(del), String(del.status));

// --- Favoris ---
const fav = { user: a.id, establishmentId: "est_oran_vero_akid", establishmentNameFr: "Maison Vero", wilayaCode: 31 };
const favCreated = await call("POST", "/api/collections/favorites/records", { token: a.token, body: fav });
check("favoris : ajout pour soi-même", ok(favCreated), JSON.stringify(favCreated.json));
const dup = await call("POST", "/api/collections/favorites/records", { token: a.token, body: fav });
check("favoris : doublon refusé", !ok(dup), String(dup.status));
const favOther = await call("POST", "/api/collections/favorites/records", { token: b.token, body: fav });
check("favoris : ajout au nom d'un autre refusé", !ok(favOther), String(favOther.status));
const bFavs = await call("GET", "/api/collections/favorites/records", { token: b.token });
check("favoris : un autre ne voit pas ceux d'Alice", ok(bFavs) && bFavs.json.items.length === 0);
const bDel = await call("DELETE", `/api/collections/favorites/records/${favCreated.json?.id}`, { token: b.token });
check("favoris : suppression par un autre refusée", !ok(bDel), String(bDel.status));
const aDel = await call("DELETE", `/api/collections/favorites/records/${favCreated.json?.id}`, { token: a.token });
check("favoris : suppression par Alice permise", ok(aDel), String(aDel.status));

// --- Comptes ---
const bReadsA = await call("GET", `/api/collections/users/records/${a.id}`, { token: b.token });
check("comptes : un utilisateur ne lit pas le compte d'un autre", !ok(bReadsA), String(bReadsA.status));

// --- Type de compte : on demande, seul l'administrateur accorde ---
const pwd = "Motdepasse-Test-" + stamp;
const proReq = await call("POST", "/api/collections/users/records", {
  body: { email: `pro.${stamp}@example.test`, password: pwd, passwordConfirm: pwd, name: "pro", requestedRole: "PROFESSIONAL" },
});
check("type de compte : demande professionnel acceptée", ok(proReq) && proReq.json.requestedRole === "PROFESSIONAL", JSON.stringify(proReq.json));
check("type de compte : la demande n'accorde aucun rôle", ok(proReq) && (proReq.json.approvedRoles || []).length === 0, JSON.stringify(proReq.json));
const selfGrant = await call("POST", "/api/collections/users/records", {
  body: { email: `hack.${stamp}@example.test`, password: pwd, passwordConfirm: pwd, name: "hack", approvedRoles: ["ADMIN"] },
});
check("type de compte : s'accorder un rôle à l'inscription est refusé", !ok(selfGrant), String(selfGrant.status));
const adminReq = await call("POST", "/api/collections/users/records", {
  body: { email: `adm.${stamp}@example.test`, password: pwd, passwordConfirm: pwd, name: "adm", requestedRole: "ADMIN" },
});
check("type de compte : demander « administrateur » est refusé", !ok(adminReq), String(adminReq.status));
const selfUpgrade = await call("PATCH", `/api/collections/users/records/${a.id}`, { token: a.token, body: { approvedRoles: ["PROFESSIONAL"] } });
check("type de compte : s'accorder un rôle plus tard est refusé", !ok(selfUpgrade), String(selfUpgrade.status));
const nameChange = await call("PATCH", `/api/collections/users/records/${a.id}`, { token: a.token, body: { name: "Alice B" } });
check("comptes : changer son propre nom reste permis", ok(nameChange), JSON.stringify(nameChange.json));
if (ok(proReq)) {
  const grant = await call("PATCH", `/api/collections/users/records/${proReq.json.id}`, { token: admin.json.token, body: { approvedRoles: ["PROFESSIONAL"] } });
  check("type de compte : l'administrateur valide la demande", ok(grant) && grant.json.approvedRoles.includes("PROFESSIONAL"), JSON.stringify(grant.json));
}

// --- Administrateur dans l'application (rôle ADMIN accordé par le superuser) ---
const boss = await register("boss");
const makeBoss = await call("PATCH", `/api/collections/users/records/${boss.id}`, { token: admin.json.token, body: { approvedRoles: ["ADMIN"] } });
check("admin app : le superuser accorde ADMIN", ok(makeBoss), JSON.stringify(makeBoss.json));
const aliceSeesOthers = await call("GET", "/api/collections/users/records?perPage=200", { token: a.token });
check("comptes : un utilisateur normal ne voit que lui-même",
  ok(aliceSeesOthers) && aliceSeesOthers.json.items.every((u) => u.id === a.id), JSON.stringify(aliceSeesOthers.json));
const pending = await call("GET", "/api/collections/users/records?perPage=200&filter=" + encodeURIComponent('requestedRole != ""'), { token: boss.token });
check("admin app : voit les demandes en attente",
  ok(pending) && ok(proReq) && pending.json.items.some((u) => u.id === proReq.json.id), JSON.stringify(pending.json));
const merchReq = await call("POST", "/api/collections/users/records", {
  body: { email: `shop.${stamp}@example.test`, password: pwd, passwordConfirm: pwd, name: "shop", requestedRole: "MERCHANT" },
});
if (ok(merchReq)) {
  const grantMerchant = await call("PATCH", `/api/collections/users/records/${merchReq.json.id}`, {
    token: boss.token, body: { approvedRoles: ["MERCHANT"], requestedRole: "" },
  });
  check("admin app : valide une demande Marchand",
    ok(grantMerchant) && grantMerchant.json.approvedRoles.includes("MERCHANT") && !grantMerchant.json.requestedRole,
    JSON.stringify(grantMerchant.json));
  const grantAdmin = await call("PATCH", `/api/collections/users/records/${merchReq.json.id}`, { token: boss.token, body: { approvedRoles: ["MERCHANT", "ADMIN"] } });
  check("admin app : ne peut pas accorder ADMIN", !ok(grantAdmin), String(grantAdmin.status));
  const renameOther = await call("PATCH", `/api/collections/users/records/${merchReq.json.id}`, { token: boss.token, body: { name: "Piraté" } });
  check("admin app : ne peut pas renommer un autre compte", !ok(renameOther), String(renameOther.status));
  const normalGrants = await call("PATCH", `/api/collections/users/records/${merchReq.json.id}`, { token: a.token, body: { approvedRoles: ["PROFESSIONAL"] } });
  check("comptes : un utilisateur normal ne valide rien", !ok(normalGrants), String(normalGrants.status));
}
const boss2 = await register("boss2");
await call("PATCH", `/api/collections/users/records/${boss2.id}`, { token: admin.json.token, body: { approvedRoles: ["ADMIN"] } });
const demote = await call("PATCH", `/api/collections/users/records/${boss2.id}`, { token: boss.token, body: { approvedRoles: [] } });
check("admin app : ne peut pas retirer le rôle d'un autre administrateur", !ok(demote), String(demote.status));
const selfPromote = await call("PATCH", `/api/collections/users/records/${boss.id}`, { token: boss.token, body: { approvedRoles: ["ADMIN", "MERCHANT"] } });
check("admin app : ne change pas ses propres rôles", !ok(selfPromote), String(selfPromote.status));
const bossEst = await call("POST", "/api/collections/establishments/records", {
  token: boss.token, body: { slug: "est_boss_" + stamp, nameFr: "Salon admin", wilayaCode: 16, categoryIds: ["cat_coiffure"] },
});
check("admin app : ajoute un salon", ok(bossEst), JSON.stringify(bossEst.json));
if (ok(bossEst)) {
  const bossEdit = await call("PATCH", `/api/collections/establishments/records/${bossEst.json.id}`, { token: boss.token, body: { phone: "+213 21 00 00 00" } });
  check("admin app : modifie un salon", ok(bossEdit), JSON.stringify(bossEdit.json));
  const aliceDel = await call("DELETE", `/api/collections/establishments/records/${bossEst.json.id}`, { token: a.token });
  check("salons : suppression refusée à un utilisateur normal", !ok(aliceDel), String(aliceDel.status));
  const bossDel = await call("DELETE", `/api/collections/establishments/records/${bossEst.json.id}`, { token: boss.token });
  check("admin app : supprime un salon", ok(bossDel), String(bossDel.status));
}
const unBoss = await call("PATCH", `/api/collections/users/records/${boss.id}`, { token: admin.json.token, body: { approvedRoles: [] } });
const afterRevoke = await call("POST", "/api/collections/establishments/records", {
  token: boss.token, body: { slug: "est_revoked_" + stamp, nameFr: "Trop tard", wilayaCode: 16 },
});
check("admin app : un rôle retiré cesse aussitôt de compter", ok(unBoss) && !ok(afterRevoke), String(afterRevoke.status));

console.log(`\n${passed} ok, ${failures} échec(s)`);
process.exit(failures ? 1 : 0);
