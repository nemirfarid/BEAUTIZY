// BEAUTIZY — test de charge du serveur PocketBase (jamais sur le serveur réel).
//
// Simule des clientes qui ouvrent l'appli en même temps : connexion, liste des salons (20 par
// page), prestations d'un salon, suivi de la demande pro, version de la carte et, pour une partie
// d'entre elles, la liste complète de la carte (première visite). Le nombre d'utilisatrices monte
// par paliers (100, 300, 600, 1000 par défaut) et le script dit à quel palier le serveur décroche.
//
// 1) Préparer un serveur de TEST avec des données (une seule fois) :
//      node test-de-charge.mjs --preparer --url http://127.0.0.1:8090 --admin ci@x.test --mdp ...
// 2) Lancer le test :
//      node test-de-charge.mjs --url http://127.0.0.1:8090
//    Options : --paliers 100,300,600,1000  --duree 30 (secondes par palier)  --carte 0.1
//
// Le script refuse toute adresse qui n'est pas sur ce PC ou le réseau de la maison (127.x, 10.x,
// 172.16-31.x, 192.168.x), pour ne jamais charger un serveur en ligne.
// Depuis ce PC (127.0.0.1), les limites de débit ne s'appliquent pas : on mesure le serveur lui-même.

const args = Object.fromEntries(
  process.argv.slice(2).reduce((acc, a, i, all) => {
    if (a.startsWith("--")) acc.push([a.slice(2), all[i + 1] && !all[i + 1].startsWith("--") ? all[i + 1] : "1"]);
    return acc;
  }, [])
);
const BASE = (args.url || "http://127.0.0.1:8090").replace(/\/$/, "");
const host = new URL(BASE).hostname.replace(/^\[|\]$/g, "");
const local = host === "localhost" || host === "::1" || /^127\./.test(host) || /^10\./.test(host) ||
  /^192\.168\./.test(host) || /^172\.(1[6-9]|2\d|3[01])\./.test(host);
if (!local) {
  console.error(`Refusé : ${host} n'est pas sur ce PC ni sur le réseau de la maison. Ce test ne vise jamais un serveur en ligne.`);
  process.exit(2);
}

const PASSWORD = "ChargeTest2026";
const CLIENTS = Number(args.clientes || 1000);
const PROS = Number(args.pros || 200);

async function call(method, path, body, token) {
  const headers = { "Content-Type": "application/json" };
  if (token) headers.Authorization = token;
  const res = await fetch(BASE + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  const text = await res.text();
  let json = null;
  try { json = JSON.parse(text); } catch (_) {}
  return { status: res.status, json, bytes: text.length };
}

// ---------------------------------------------------------------- Préparation
async function prepare() {
  if (!args.admin || !args.mdp) throw new Error("--admin et --mdp (compte administrateur du serveur de TEST) sont requis");
  const admin = await call("POST", "/api/collections/_superusers/auth-with-password", { identity: args.admin, password: args.mdp });
  if (admin.status !== 200) throw new Error(`connexion administrateur : ${admin.status}`);
  const T = admin.json.token;
  async function batch(requests) {
    for (let i = 0; i < requests.length; i += 50) {
      const r = await call("POST", "/api/batch", { requests: requests.slice(i, i + 50) }, T);
      if (r.status !== 200) throw new Error(`groupe refusé : ${r.status} ${JSON.stringify(r.json).slice(0, 300)}`);
    }
  }
  const already = await call("GET", "/api/collections/users/records?perPage=1&filter=" + encodeURIComponent('email~"@charge.beautizy.test"'), null, T);
  if ((already.json?.totalItems || 0) > 0) { console.log("Données de test déjà présentes."); return; }

  console.log(`Création de ${CLIENTS} clientes et ${PROS} pros (fictives)…`);
  const users = (prefix, n) => Array.from({ length: n }, (_, i) => ({
    method: "POST", url: "/api/collections/users/records",
    body: { id: `${prefix}${String(i).padStart(15 - prefix.length, "0")}`, email: `${prefix}${i}@charge.beautizy.test`,
      password: PASSWORD, passwordConfirm: PASSWORD, name: `${prefix} ${i}`, verified: true },
  }));
  await batch(users("cl", CLIENTS));
  await batch(users("pro", PROS));
  const proId = (i) => `pro${String(i).padStart(12, "0")}`;
  const reqs = [];
  for (let i = 0; i < PROS; i++) {
    reqs.push({ method: "POST", url: "/api/collections/proApplications/records", body: {
      applicant: proId(i), requestedRole: "PROFESSIONAL", activityType: "HAIR_SALON", businessName: `Salon test ${i}`,
      contactName: "Test", phone: "0550000000", wilayaCode: 1 + (i % 58), communeCode: "1601", address: "rue de test",
      status: "APPROVED" } });
    reqs.push({ method: "POST", url: "/api/collections/salons/records", body: {
      owner: proId(i), kind: "PROFESSIONAL", name: `Salon test ${String(i).padStart(4, "0")}`, wilayaCode: 1 + (i % 58),
      communeName: "Alger", bookingOpen: true } });
    for (let s = 0; s < 8; s++) {
      reqs.push({ method: "POST", url: "/api/collections/salonServices/records", body: {
        owner: proId(i), localKey: `svc_${i}_${s}`, nameFr: `Prestation ${s}`, durationMinutes: 30, priceDzd: 1000 + s * 100, available: true } });
    }
  }
  await batch(reqs);
  console.log("Salons et prestations créés.");
  // Fichier d'établissements fictifs pour la carte, à importer avec importer-etablissements.
  const n = Number(args.etablissements || 20000);
  const { writeFileSync } = await import("node:fs");
  const lines = ["Ref;Nom;Activité;Adresse;Wilaya;Commune;Latitude;Longitude;Téléphone"];
  for (let i = 0; i < n; i++) {
    const lat = (35 + Math.random() * 1.6).toFixed(5);   // bande nord, dans l'Algérie
    const lon = (-0.8 + Math.random() * 8).toFixed(5);
    lines.push(`CH${i};[TEST] Salon charge ${i};Coiffure dame;${i} rue de test;${1 + (i % 48)};Commune ${i % 300};${lat};${lon};0550${String(i).padStart(6, "0")}`);
  }
  writeFileSync("etablissements-charge.csv", "\ufeff" + lines.join("\n") + "\n");
  console.log(`Fichier etablissements-charge.csv écrit (${n} lignes fictives) : importer-le comme un fichier d'établissements.`);
}

// ---------------------------------------------------------------- Mesures
const stats = new Map();
function record(name, ms, ok, bytes) {
  let s = stats.get(name);
  if (!s) stats.set(name, (s = { times: [], errors: 0, bytes: 0 }));
  s.times.push(ms);
  s.bytes += bytes;
  if (!ok) s.errors++;
}
async function timed(name, method, path, body, token) {
  const t0 = performance.now();
  try {
    const r = await call(method, path, body, token);
    record(name, performance.now() - t0, r.status >= 200 && r.status < 300, r.bytes);
    return r;
  } catch (e) {
    record(name, performance.now() - t0, false, 0);
    return { status: 0, json: null };
  }
}
const pct = (sorted, p) => sorted.length ? sorted[Math.min(sorted.length - 1, Math.floor(sorted.length * p))] : 0;
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

// ---------------------------------------------------------------- Une utilisatrice
const tokens = new Map();
async function user(i, until, mapShare) {
  const email = `cl${i % CLIENTS}@charge.beautizy.test`;
  let token = tokens.get(email);
  if (!token) {
    const auth = await timed("connexion", "POST", "/api/collections/users/auth-with-password", { identity: email, password: PASSWORD });
    token = auth.json?.token;
    if (!token) return;
    tokens.set(email, token);
  }
  const uid = `cl${String(i % CLIENTS).padStart(13, "0")}`;
  // À l'ouverture de l'appli : où en est ma demande pro (une fois ; l'appli la relit ensuite
  // toutes les minutes au plus quand il n'y a pas de demande).
  await timed("suivi demande pro *", "GET",
    `/api/collections/proApplications/records?perPage=1&skipTotal=1&filter=${encodeURIComponent(`applicant="${uid}"`)}`, null, token);
  while (Date.now() < until) {
    const page = 1 + Math.floor(Math.random() * 5);
    const salons = await timed("salons (20)", "GET",
      `/api/collections/salons/records?perPage=20&page=${page}&skipTotal=1&sort=name,id&fields=id,owner,kind,name,wilayaCode,communeName,bookingOpen`, null, token);
    const pick = salons.json?.items?.[Math.floor(Math.random() * (salons.json?.items?.length || 1))];
    if (pick) {
      await timed("prestations d'un salon", "GET",
        `/api/collections/salonServices/records?perPage=200&skipTotal=1&sort=created&fields=id,localKey,nameFr,nameAr,durationMinutes,priceDzd,available&filter=${encodeURIComponent(`owner="${pick.owner}"`)}`,
        null, token);
    }
    if (Math.random() < 0.3) {
      // Ouvre la carte : demande la version ; la liste n'est téléchargée qu'à la première visite.
      await timed("version carte", "GET", "/api/beautizy/carte-version");
      if (Math.random() < mapShare) {
        for (let p = 1; p <= 100; p++) {
          const r = await timed("carte complète (1000/page)", "GET",
            `/api/collections/etablissementsCarte/records?perPage=1000&page=${p}&skipTotal=1&fields=id,nom,activite,wilaya,commune,latitude,longitude`);
          if (!r.json?.items || r.json.items.length < 1000) break;
        }
      }
    }
    await sleep(1000 + Math.random() * 2000); // temps de lecture entre deux écrans
  }
}

async function loadTest() {
  const levels = (args.paliers || "100,300,600,1000").split(",").map(Number);
  const seconds = Number(args.duree || 30);
  const mapShare = Number(args.carte ?? 0.1);
  const health = await call("GET", "/api/beautizy/sante");
  if (health.status !== 200) throw new Error(`serveur pas prêt : ${health.status}`);
  console.log(`Serveur ${BASE} · ${health.json?.etablissements ?? "?"} établissements sur la carte`);
  console.log(`Paliers : ${levels.join(", ")} utilisatrices · ${seconds} s chacun · ${Math.round(mapShare * 100)} % ouvrent la carte complète\n`);
  const summary = [];
  for (const n of levels) {
    stats.clear();
    const until = Date.now() + seconds * 1000;
    const t0 = Date.now();
    await Promise.all(Array.from({ length: n }, (_, i) => user(i, until, mapShare)));
    const elapsed = (Date.now() - t0) / 1000;
    let total = 0, errors = 0;
    const all = [];
    console.log(`== ${n} utilisatrices en même temps ==`);
    console.log("écran".padEnd(28) + "req".padStart(7) + "  médiane   p95      p99    erreurs");
    for (const [name, s] of stats) {
      const t = s.times.sort((a, b) => a - b);
      total += t.length; errors += s.errors; if (!name.endsWith("*")) all.push(...t);
      console.log(name.padEnd(28) + String(t.length).padStart(7) +
        `${pct(t, 0.5).toFixed(0).padStart(8)} ms${pct(t, 0.95).toFixed(0).padStart(6)} ms${pct(t, 0.99).toFixed(0).padStart(6)} ms` +
        `${(100 * s.errors / t.length).toFixed(1).padStart(7)} %`);
    }
    all.sort((a, b) => a - b);
    const row = { n, rps: total / elapsed, p95: pct(all, 0.95), errPct: total ? 100 * errors / total : 100 };
    summary.push(row);
    console.log(`→ ${row.rps.toFixed(0)} requêtes/s, p95 ${row.p95.toFixed(0)} ms, ${row.errPct.toFixed(2)} % d'erreurs\n`);
    await sleep(3000);
  }
  const broken = summary.find((r) => r.p95 > 2000 || r.errPct > 1);
  console.log("* Une liste vide filtrée est volontairement retardée par PocketBase (protection contre les devinettes) : ce n'est pas de la charge.");
  console.log(broken
    ? `Le serveur décroche à ${broken.n} utilisatrices (p95 ${broken.p95.toFixed(0)} ms, ${broken.errPct.toFixed(2)} % d'erreurs).`
    : `Le serveur tient jusqu'à ${summary.at(-1).n} utilisatrices (p95 < 2 s, moins de 1 % d'erreurs).`);
}

if (args.preparer) await prepare(); else await loadTest();
