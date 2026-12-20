// Tests du lecteur CSV des etablissements (pb_hooks/etablissements_csv.js), sans serveur.
// Usage : node server/pocketbase/tests/etablissements_csv_test.mjs
import { createRequire } from "node:module";
import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { dirname, join } from "node:path";

const here = dirname(fileURLToPath(import.meta.url));
const csv = createRequire(import.meta.url)(join(here, "../pb_hooks/etablissements_csv.js"));

let failed = 0;
function check(name, ok, detail = "") {
  if (ok) console.log(`OK   ${name}`);
  else { failed++; console.log(`FAIL ${name} ${detail}`); }
}

const res = csv.analyser(readFileSync(join(here, "etablissements_test.csv"), "utf8"));
const byRef = Object.fromEntries(res.valides.map((v) => [v.ref, v]));
check("separateur point-virgule", res.separateur === ";");
check("3 fiches valides, sans doublon", res.valides.length === 3, JSON.stringify(res.valides.map((v) => v.ref)));
check("2 lignes refusees (hors Algerie, sans GPS)", res.refusees.length === 2 && res.refusees[0].ligne === 5 && res.refusees[1].ligne === 6, JSON.stringify(res.refusees));
check("virgule decimale lue", byRef.T1 && byRef.T1.latitude === 35.7001 && byRef.T1.longitude === -0.6301);
check("derniere ligne en double gardee, guillemets lus", byRef.T1 && byRef.T1.adresse === '1 bis rue "de test"; Oran', byRef.T1 && byRef.T1.adresse);
check("wilaya par nom", byRef.T2 && byRef.T2.wilaya === 31);
check("wilaya \"16 - Alger\"", byRef.T3 && byRef.T3.wilaya === 16);
check("0 ajoute au telephone", byRef.T2 && byRef.T2.telephone === "0661000002");
check("latitude et longitude inversees corrigees", byRef.T3 && byRef.T3.latitude === 36.7401 && byRef.T3.longitude === 3.0301);
check("colonnes avec accents reconnues", res.colonnes.activite === "Activité" && res.colonnes.telephone === "Téléphone");

const gps = csv.analyser("nom,gps,activite\n\"Salon X\",\"35.6971, -0.6308\",coiffure\nSalon Y,pas de gps,coiffure\n");
check("colonne gps unique (separateur virgule)", gps.valides.length === 1 && gps.valides[0].latitude === 35.6971 && gps.valides[0].longitude === -0.6308, JSON.stringify(gps));
check("ligne sans gps refusee", gps.refusees.length === 1 && gps.refusees[0].ligne === 3);

const tab = csv.analyser("الاسم\tالنشاط\tالولاية\tlat\tlng\nصالون\tحلاقة\tوهران\t35.7\t-0.6\n");
check("titres arabes et tabulations", tab.valides.length === 1 && tab.valides[0].nom === "صالون" && tab.valides[0].wilaya === 31, JSON.stringify(tab));

const sansNom = csv.analyser("activite;latitude;longitude\ncoiffure;35.7;-0.6\n");
check("colonne nom manquante signalee", sansNom.valides.length === 0 && sansNom.remarques.some((r) => r.indexOf("nom") >= 0));

const casse = csv.analyser("nom;latitude;longitude\nSalon\uFFFD;35.7;-0.6\n");
check("mauvais encodage signale", casse.remarques.some((r) => r.indexOf("CSV UTF-8") >= 0));

check("lien de carte", JSON.stringify(csv.gpsDe("https://maps.example/@35.69,-0.63,17z")) === "[35.69,-0.63]");
check("wilaya inconnue", csv.wilayaDe("Paris") === null && csv.wilayaDe("70") === null && csv.wilayaDe("Béjaïa") === 6);
check("69 wilayas", csv.wilayaDe("59") === 59 && csv.wilayaDe("Bou Saâda") === 68 && csv.wilayaDe("65 - Aïn Ouessara") === 65 && csv.wilayaDe("59", 58) === null);

const nouv = csv.analyser("ref;nom;wilaya;wilaya58;latitude;longitude;site web;a confirmer\nN1;Salon Sud;68;28;35.21;4.17;https://exemple.dz;oui\nN2;Salon Oran;31;;35.7;-0.6;;non\nN3;Salon X;65;99;35.45;2.9;;\n");
const byNouv = Object.fromEntries(nouv.valides.map((v) => [v.ref, v]));
check("nouvelle wilaya et ancienne wilaya lues", byNouv.N1 && byNouv.N1.wilaya === 68 && byNouv.N1.wilaya58 === 28, JSON.stringify(byNouv.N1));
check("site web et a confirmer lus", byNouv.N1 && byNouv.N1.siteWeb === "https://exemple.dz" && byNouv.N1.aConfirmer === true && byNouv.N2.aConfirmer === false && byNouv.N3.aConfirmer === false);
check("ancienne wilaya vide : 0 quand la colonne existe", byNouv.N2 && byNouv.N2.wilaya58 === 0);
check("ancienne wilaya inconnue signalee", byNouv.N3 && byNouv.N3.wilaya58 === 0 && nouv.remarques.some((r) => r.indexOf("ancienne wilaya") >= 0));
check("sans colonne wilaya58, l'ancien numero suit la wilaya", byRef.T2 && byRef.T2.wilaya58 === 31 && byRef.T2.aConfirmer === false);

const r = csv.rapport("x.csv", res, 3, 0, []);
check("rapport", r.indexOf("Lignes refusees    : 2") >= 0 && r.indexOf("ligne 5 : position hors d'Algerie") >= 0, r);

if (failed > 0) { console.log(`${failed} echec(s)`); process.exit(1); }
console.log("Tous les tests du lecteur CSV passent.");
