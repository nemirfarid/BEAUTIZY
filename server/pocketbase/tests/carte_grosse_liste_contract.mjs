// La carte avec une grande liste (fiches fictives importées) : le téléphone la reçoit par pages
// de 1000, comme l'appli (PocketBaseTestServer.listEstablishments). Chaque page doit arriver vite.
// Usage : PB_URL=http://127.0.0.1:8092 ATTENDU=20000 node carte_grosse_liste_contract.mjs
const BASE = (process.env.PB_URL || "http://127.0.0.1:8092").replace(/\/$/, "");
const ATTENDU = parseInt(process.env.ATTENDU || "20000", 10);
let failed = 0;
function check(name, ok, detail = "") {
  if (ok) console.log(`OK   ${name}`);
  else { failed++; console.log(`FAIL ${name} ${detail}`); }
}
async function get(path, token) {
  const t0 = Date.now();
  const res = await fetch(BASE + path, { headers: token ? { Authorization: token } : {} });
  const json = await res.json();
  return { status: res.status, json, ms: Date.now() - t0, bytes: JSON.stringify(json).length };
}

const version = await get("/api/beautizy/carte-version");
check("version de la carte : nombre de fiches", String(version.json.version).startsWith(ATTENDU + "-"), JSON.stringify(version.json));

const run = Date.now().toString(36);
const email = `grosse-${run}@test.beautizy.dz`;
const password = "Motdepasse123";
await fetch(BASE + "/api/collections/users/records", { method: "POST", headers: { "Content-Type": "application/json" },
  body: JSON.stringify({ email, password, passwordConfirm: password, name: "grosse" }) });
const auth = await (await fetch(BASE + "/api/collections/users/auth-with-password", { method: "POST",
  headers: { "Content-Type": "application/json" }, body: JSON.stringify({ identity: email, password }) })).json();

for (const [nom, collection, fields, token] of [
  ["visiteur", "etablissementsCarte", "id,nom,activite,wilaya,wilaya58,commune,latitude,longitude,aConfirmer", null],
  ["compte connecte", "etablissements", "id,nom,activite,adresse,wilaya,wilaya58,commune,latitude,longitude,telephone,aConfirmer", auth.token],
]) {
  let total = 0, pages = 0, lent = 0, octets = 0;
  const t0 = Date.now();
  for (let page = 1; page <= 100; page++) {
    const r = await get(`/api/collections/${collection}/records?perPage=1000&page=${page}&skipTotal=1&fields=${fields}`, token);
    if (r.status !== 200) { check(`${nom} : page ${page}`, false, `${r.status} ${JSON.stringify(r.json).slice(0, 200)}`); break; }
    const items = r.json.items || [];
    total += items.length; pages++; octets += r.bytes; lent = Math.max(lent, r.ms);
    console.log(`     ${nom} page ${page} : ${items.length} fiches en ${r.ms} ms (${Math.round(r.bytes / 1024)} Ko)`);
    if (items.length < 1000) break;
  }
  const duree = Date.now() - t0;
  console.log(`     ${nom} : ${total} fiches, ${pages} pages, ${duree} ms en tout, ${Math.round(octets / 1024)} Ko`);
  check(`${nom} : toute la liste recue`, total === ATTENDU, `${total}`);
  check(`${nom} : chaque page en moins de 5 s`, lent < 5000, `${lent} ms`);
}

if (failed > 0) { console.log(`${failed} echec(s)`); process.exit(1); }
console.log("La grande liste arrive entiere et vite.");
