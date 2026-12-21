// Fabrique un fichier CSV de fiches FICTIVES (noms et numéros inventés) pour tester la carte avec
// une grande liste, comme celle du propriétaire (environ 20 000 établissements).
// Usage : node generer_etablissements_fictifs.mjs sortie.csv 20000
import { writeFileSync } from "node:fs";

const sortie = process.argv[2] || "etablissements_fictifs.csv";
const n = parseInt(process.argv[3] || "20000", 10);
const activites = ["Coiffure", "Barbier", "Institut de beauté", "Spa", "Parfumerie", "Onglerie", "Maquillage", "Hammam"];
const lignes = ["ref;nom;activite;adresse;wilaya;wilaya58;commune;latitude;longitude;telephone;site_web;a_confirmer"];
let graine = 42;
const hasard = () => { graine = (graine * 1103515245 + 12345) % 2147483648; return graine / 2147483648; };
for (let i = 1; i <= n; i++) {
  const w = 1 + Math.floor(hasard() * 69);
  const w58 = w <= 58 ? w : 17;
  const lat = (27 + hasard() * 9.5).toFixed(6);
  const lng = (-1.5 + hasard() * 9).toFixed(6);
  const tel = "05" + String(10000000 + i).slice(-8);
  lignes.push(`F${i};[TEST] Salon fictif ${i};${activites[i % activites.length]};;${w};${w58};Commune ${w};${lat};${lng};${tel};;oui`);
}
writeFileSync(sortie, "\uFEFF" + lignes.join("\r\n") + "\r\n", "utf8");
console.log(`${n} fiches fictives écrites dans ${sortie}`);
