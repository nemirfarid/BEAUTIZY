// Verifie la liste des etablissements de la carte sur un PocketBase lance avec pb_migrations et
// pb_hooks, apres import de tests/etablissements_test.csv (deux fois) par la commande
// « importer-etablissements ».
// Usage : PB_URL=http://127.0.0.1:8090 node etablissements_contract.mjs
const BASE = (process.env.PB_URL || "http://127.0.0.1:8090").replace(/\/$/, "");

let failed = 0;
function check(name, ok, detail = "") {
  if (ok) console.log(`OK   ${name}`);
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
const email = `carte-${run}@test.beautizy.dz`;
const password = "Motdepasse123";
const created = await call("POST", "/api/collections/users/records", { email, password, passwordConfirm: password, name: "carte" });
if (created.status !== 200) throw new Error(`creation compte: ${created.status}`);
const auth = await call("POST", "/api/collections/users/auth-with-password", { identity: email, password });
if (auth.status !== 200) throw new Error(`connexion: ${auth.status}`);
const token = auth.json.token;

const MAP = "/api/collections/etablissementsCarte/records";
const FULL = "/api/collections/etablissements/records";

// Visiteur sans compte : les points de la carte, sans adresse ni telephone.
const guestMap = await call("GET", `${MAP}?perPage=1000&sort=nom`);
check("visiteur : liste de la carte lisible", guestMap.status === 200, String(guestMap.status));
const items = guestMap.json?.items || [];
check("3 fiches (les doublons et les lignes fausses ne sont pas importes)", items.length === 3, JSON.stringify(items.map((i) => i.nom)));
check("visiteur : ni adresse ni telephone", items.every((i) => !("telephone" in i) && !("adresse" in i)), JSON.stringify(items[0]));
check("visiteur : position, activite, wilaya et commune presentes",
  items.every((i) => typeof i.latitude === "number" && typeof i.longitude === "number" && "activite" in i && "wilaya" in i && "commune" in i),
  JSON.stringify(items[0]));

check("visiteur : ancienne wilaya et « a confirmer » presents", items.every((i) => "wilaya58" in i && i.aConfirmer === false), JSON.stringify(items[0]));

const guestFull = await call("GET", `${FULL}?perPage=1000`);
check("visiteur : fiches completes non lisibles",
  guestFull.status >= 400 || (guestFull.json?.items || []).length === 0, `${guestFull.status} ${JSON.stringify(guestFull.json)}`);

// Compte connecte : fiche complete.
const full = await call("GET", `${FULL}?perPage=1000&sort=nom`, null, token);
check("compte connecte : fiches completes lisibles", full.status === 200 && full.json.items.length === 3, String(full.status));
const byRef = Object.fromEntries((full.json?.items || []).map((i) => [i.ref, i]));
check("telephone corrige (0 ajoute)", byRef.T2?.telephone === "0661000002", JSON.stringify(byRef.T2));
check("adresse de la derniere ligne en double", byRef.T1?.adresse === '1 bis rue "de test"; Oran', byRef.T1?.adresse);
check("latitude et longitude inversees corrigees", byRef.T3?.latitude === 36.7401 && byRef.T3?.longitude === 3.0301 && byRef.T3?.wilaya === 16,
  JSON.stringify(byRef.T3));

check("compte connecte : site web et ancienne wilaya", byRef.T3?.wilaya58 === 16 && "siteWeb" in (byRef.T3 || {}), JSON.stringify(byRef.T3));

// Personne d'autre que l'administrateur ne modifie la liste.
const fiche = { cle: "x", nom: "[TEST] Intrus", latitude: 35.7, longitude: -0.6 };
const byUser = await call("POST", FULL, fiche, token);
check("compte connecte : ajout refuse", byUser.status >= 400, String(byUser.status));
const byGuest = await call("POST", FULL, fiche);
check("visiteur : ajout refuse", byGuest.status >= 400, String(byGuest.status));
if (byRef.T1) {
  const edit = await call("PATCH", `${FULL}/${byRef.T1.id}`, { telephone: "0000" }, token);
  check("compte connecte : modification refusee", edit.status >= 400, String(edit.status));
  const del = await call("DELETE", `${FULL}/${byRef.T1.id}`, null, token);
  check("compte connecte : suppression refusee", del.status >= 400, String(del.status));
}

if (failed > 0) { console.log(`${failed} echec(s)`); process.exit(1); }
console.log("Toutes les regles de la carte sont respectees.");
