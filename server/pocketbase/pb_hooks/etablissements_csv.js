// BEAUTIZY — lecture du fichier CSV des etablissements (la base du proprietaire de l'appli).
//
// Ce fichier n'est pas un hook (il ne finit pas par .pb.js) : etablissements.pb.js le charge avec
// require(). Il ne touche ni au disque ni a la base, pour pouvoir etre teste a part (Node).
//
// Colonnes reconnues (majuscules, accents, espaces et ordre sans importance) :
//   nom (obligatoire), activite, adresse, wilaya (numero ou nom, 69 wilayas), wilaya58 (ancien
//   numero, facultatif), commune, telephone, site web, a confirmer (oui/non), ref,
//   latitude + longitude, ou une seule colonne gps "35.6971, -0.6308".

const LIMITES = { latMin: 18.9, latMax: 37.3, lngMin: -8.8, lngMax: 12.1 };

const WILAYAS = [
  [1, "Adrar", "أدرار"], [2, "Chlef", "الشلف"], [3, "Laghouat", "الأغواط"], [4, "Oum El Bouaghi", "أم البواقي"],
  [5, "Batna", "باتنة"], [6, "Béjaïa", "بجاية"], [7, "Biskra", "بسكرة"], [8, "Béchar", "بشار"],
  [9, "Blida", "البليدة"], [10, "Bouira", "البويرة"], [11, "Tamanrasset", "تمنراست"], [12, "Tébessa", "تبسة"],
  [13, "Tlemcen", "تلمسان"], [14, "Tiaret", "تيارت"], [15, "Tizi Ouzou", "تيزي وزو"], [16, "Alger", "الجزائر"],
  [17, "Djelfa", "الجلفة"], [18, "Jijel", "جيجل"], [19, "Sétif", "سطيف"], [20, "Saïda", "سعيدة"],
  [21, "Skikda", "سكيكدة"], [22, "Sidi Bel Abbès", "سيدي بلعباس"], [23, "Annaba", "عنابة"], [24, "Guelma", "قالمة"],
  [25, "Constantine", "قسنطينة"], [26, "Médéa", "المدية"], [27, "Mostaganem", "مستغانم"], [28, "M'Sila", "المسيلة"],
  [29, "Mascara", "معسكر"], [30, "Ouargla", "ورقلة"], [31, "Oran", "وهران"], [32, "El Bayadh", "البيض"],
  [33, "Illizi", "إليزي"], [34, "Bordj Bou Arreridj", "برج بوعريريج"], [35, "Boumerdès", "بومرداس"], [36, "El Tarf", "الطارف"],
  [37, "Tindouf", "تندوف"], [38, "Tissemsilt", "تيسمسيلت"], [39, "El Oued", "الوادي"], [40, "Khenchela", "خنشلة"],
  [41, "Souk Ahras", "سوق أهراس"], [42, "Tipaza", "تيبازة"], [43, "Mila", "ميلة"], [44, "Aïn Defla", "عين الدفلى"],
  [45, "Naâma", "النعامة"], [46, "Aïn Témouchent", "عين تموشنت"], [47, "Ghardaïa", "غرداية"], [48, "Relizane", "غليزان"],
  [49, "Timimoun", "تيميمون"], [50, "Bordj Badji Mokhtar", "برج باجي مختار"], [51, "Ouled Djellal", "أولاد جلال"],
  [52, "Béni Abbès", "بني عباس"], [53, "In Salah", "عين صالح"], [54, "In Guezzam", "عين قزام"], [55, "Touggourt", "تقرت"],
  [56, "Djanet", "جانت"], [57, "El M'Ghair", "المغير"], [58, "El Meniaa", "المنيعة"],
  // Loi 26-06 (JO n° 25 du 5 avril 2026) : 11 nouvelles wilayas a partir du 1er janvier 2027.
  [59, "Aflou", "آفلو"], [60, "Barika", "بريكة"], [61, "El Kantara", "القنطرة"], [62, "Bir El Ater", "بئر العاتر"],
  [63, "El Aricha", "العريشة"], [64, "Ksar Chellala", "قصر الشلالة"], [65, "Aïn Ouessara", "عين وسارة"],
  [66, "Messaad", "مسعد"], [67, "Ksar El Boukhari", "قصر البخاري"], [68, "Bou Saâda", "بوسعادة"],
  [69, "El Abiodh Sidi Cheikh", "الأبيض سيدي الشيخ"],
];
const DERNIERE_WILAYA = 69;

// Nom de colonne (normalise) -> champ.
const COLONNES = {
  ref: ["ref", "reference", "id", "identifiant"],
  nom: ["nom", "name", "etablissement", "nometablissement", "nomdeletablissement", "enseigne", "raisonsociale", "اسم", "الاسم", "اسمالمؤسسة"],
  activite: ["activite", "activites", "activity", "type", "categorie", "specialite", "النشاط"],
  adresse: ["adresse", "address", "العنوان"],
  wilaya: ["wilaya", "codewilaya", "wilayacode", "numerowilaya", "wilaya69", "الولاية"],
  wilaya58: ["wilaya58", "anciennewilaya", "wilaya58code"],
  siteWeb: ["siteweb", "site", "web", "siteinternet", "website", "الموقع"],
  aConfirmer: ["aconfirmer", "aconfirmerparlesalon", "aconfirmerparletablissement", "nonconfirme"],
  commune: ["commune", "communes", "apc", "البلدية"],
  latitude: ["latitude", "lat"],
  longitude: ["longitude", "lng", "lon", "long"],
  gps: ["gps", "coordonnees", "coordonneesgps", "coordinates", "position", "localisation", "geolocalisation", "الاحداثيات"],
  telephone: ["telephone", "tel", "phone", "mobile", "portable", "numero", "numerotelephone", "numerodetelephone", "الهاتف"],
};

const ACCENTS = {
  "à": "a", "â": "a", "ä": "a", "á": "a", "ã": "a", "å": "a", "ç": "c", "é": "e", "è": "e", "ê": "e", "ë": "e",
  "î": "i", "ï": "i", "í": "i", "ì": "i", "ô": "o", "ö": "o", "ó": "o", "ò": "o", "ù": "u", "û": "u", "ü": "u",
  "ú": "u", "ÿ": "y", "ñ": "n", "œ": "oe", "æ": "ae", "أ": "ا", "إ": "ا", "آ": "ا",
};

/** Minuscules, sans accents, espaces simples. */
function normaliser(valeur) {
  let s = String(valeur == null ? "" : valeur).toLowerCase();
  let out = "";
  for (let i = 0; i < s.length; i++) {
    const c = s.charAt(i);
    out += ACCENTS[c] !== undefined ? ACCENTS[c] : c;
  }
  return out.replace(/[’'`\-_.]/g, " ").replace(/\s+/g, " ").trim();
}

/** Nom de colonne sans rien d'autre que des lettres et des chiffres. */
function cleColonne(nom) {
  return normaliser(String(nom).replace(/^\uFEFF/, "")).replace(/[^a-z0-9\u0600-\u06FF]/g, "");
}

const WILAYA_PAR_NOM = (() => {
  const m = {};
  for (const [code, fr, ar] of WILAYAS) {
    m[normaliser(fr)] = code;
    m[normaliser(ar)] = code;
  }
  m["algiers"] = 16; m["alger centre"] = 16; m["el djazair"] = 16; m["bejaia"] = 6; m["msila"] = 28;
  m["sidi bel abbes"] = 22; m["tizi ouzou"] = 15; m["ain defla"] = 44; m["ain temouchent"] = 46;
  m["brika"] = 60; m["ain oussera"] = 65; m["ain ouessara"] = 65; m["bou saada"] = 68; m["ksar el boukhari"] = 67;
  m["el abiodh sidi cheikh"] = 69; m["el abiod sidi cheikh"] = 69; m["ksar chellala"] = 64; m["el kantara"] = 61;
  return m;
})();

/** "31", "31 - Oran", "Oran", "وهران" -> 31 ; null si inconnue. [max] : 69 (defaut) ou 58 (ancien decoupage). */
function wilayaDe(valeur, max) {
  const limite = max || DERNIERE_WILAYA;
  const s = normaliser(valeur);
  if (!s) return null;
  const debut = /^(\d{1,2})(\D|$)/.exec(s);
  let n = null;
  if (debut) n = parseInt(debut[1], 10);
  else if (WILAYA_PAR_NOM[s] !== undefined) n = WILAYA_PAR_NOM[s];
  return n !== null && n >= 1 && n <= limite ? n : null;
}

/** "oui", "1", "vrai", "x", "نعم" -> true. */
function ouiDe(valeur) {
  return ["oui", "o", "yes", "y", "1", "vrai", "true", "x", "a confirmer", "نعم"].indexOf(normaliser(valeur)) >= 0;
}

/** Separateur le plus frequent dans la premiere ligne (hors guillemets). */
function separateurDe(texte) {
  const compte = { ";": 0, ",": 0, "\t": 0 };
  let guillemets = false;
  for (let i = 0; i < texte.length; i++) {
    const c = texte.charAt(i);
    if (c === '"') guillemets = !guillemets;
    else if (!guillemets && (c === "\n" || c === "\r")) break;
    else if (!guillemets && compte[c] !== undefined) compte[c]++;
  }
  let meilleur = ";";
  for (const sep of [";", "\t", ","]) if (compte[sep] > compte[meilleur]) meilleur = sep;
  return meilleur;
}

/** Decoupe le texte CSV en lignes de cellules (guillemets "" acceptes, retours a la ligne dans les guillemets). */
function lireCsv(texte, sep) {
  const lignes = [];
  let ligne = [];
  let cellule = "";
  let guillemets = false;
  for (let i = 0; i < texte.length; i++) {
    const c = texte.charAt(i);
    if (guillemets) {
      if (c === '"') {
        if (texte.charAt(i + 1) === '"') { cellule += '"'; i++; } else guillemets = false;
      } else cellule += c;
    } else if (c === '"' && cellule.trim() === "") {
      guillemets = true;
      cellule = "";
    } else if (c === sep) {
      ligne.push(cellule); cellule = "";
    } else if (c === "\n" || c === "\r") {
      if (c === "\r" && texte.charAt(i + 1) === "\n") i++;
      ligne.push(cellule); cellule = "";
      lignes.push(ligne); ligne = [];
    } else cellule += c;
  }
  if (cellule !== "" || ligne.length > 0) { ligne.push(cellule); lignes.push(ligne); }
  return lignes;
}

/** "35,6971" ou " 35.6971 " -> 35.6971 ; NaN si ce n'est pas un nombre. */
function nombreDe(valeur) {
  const s = String(valeur == null ? "" : valeur).replace(/\s/g, "").replace(",", ".");
  if (!/^[-+]?\d+(\.\d+)?$/.test(s)) return NaN;
  return parseFloat(s);
}

/** "35.6971, -0.6308", "35,6971;-0,6308", lien de carte "…@35.69,-0.63,17z" -> [lat, lng]. */
function gpsDe(valeur) {
  const s = String(valeur == null ? "" : valeur);
  const tous = s.match(/[-+]?\d+(?:[.,]\d+)?/g) || [];
  const decimaux = tous.filter((x) => /[.,]/.test(x));
  const choix = decimaux.length >= 2 ? decimaux : tous;
  if (choix.length < 2) return null;
  return [nombreDe(choix[0]), nombreDe(choix[1])];
}

function enAlgerie(lat, lng) {
  return lat >= LIMITES.latMin && lat <= LIMITES.latMax && lng >= LIMITES.lngMin && lng <= LIMITES.lngMax;
}

/** Excel enleve souvent le 0 du debut : 550123456 -> 0550123456. */
function telephoneDe(valeur) {
  const s = String(valeur == null ? "" : valeur).trim();
  if (/^[567]\d{8}$/.test(s) || /^[234]\d{7}$/.test(s)) return { valeur: "0" + s, corrige: true };
  return { valeur: s, corrige: false };
}

function couper(valeur, max) {
  const s = String(valeur == null ? "" : valeur).trim().replace(/\s+/g, " ");
  return s.length > max ? s.substring(0, max) : s;
}

/**
 * Lit tout le fichier. Renvoie :
 *   valides   : fiches pretes a enregistrer (avec leur numero de ligne et leur cle)
 *   refusees  : [{ ligne, motif }]
 *   remarques : avertissements (fichier, colonnes, corrections)
 */
function analyser(texte) {
  const res = { valides: [], refusees: [], remarques: [], colonnes: {}, ignorees: [], lignesLues: 0, separateur: ";" };
  texte = String(texte == null ? "" : texte).replace(/^\uFEFF/, "");
  if (texte.indexOf("\uFFFD") >= 0) {
    res.remarques.push("Des lettres sont illisibles : enregistrez le fichier avec Excel en \"CSV UTF-8\".");
  }
  res.separateur = separateurDe(texte);
  const lignes = lireCsv(texte, res.separateur);
  if (lignes.length === 0) {
    res.remarques.push("Le fichier est vide.");
    return res;
  }

  const entetes = lignes[0];
  const index = {};
  entetes.forEach((titre, i) => {
    const cle = cleColonne(titre);
    if (!cle) return;
    for (const champ of Object.keys(COLONNES)) {
      if (COLONNES[champ].indexOf(cle) >= 0 && index[champ] === undefined) {
        index[champ] = i;
        res.colonnes[champ] = String(titre).replace(/^\uFEFF/, "").trim();
        return;
      }
    }
    res.ignorees.push(String(titre).trim());
  });

  if (index.nom === undefined) res.remarques.push("Colonne \"nom\" introuvable : aucune fiche ne peut etre importee.");
  const aLatLng = index.latitude !== undefined && index.longitude !== undefined;
  if (!aLatLng && index.gps === undefined) {
    res.remarques.push("Colonnes \"latitude\" et \"longitude\" (ou \"gps\") introuvables : aucune fiche ne peut etre placee sur la carte.");
  }

  const vues = {};
  let telephonesCorriges = 0;
  let inverses = 0;
  for (let n = 1; n < lignes.length; n++) {
    const cellules = lignes[n];
    const numero = n + 1; // numero de ligne dans Excel
    if (cellules.every((c) => String(c).trim() === "")) continue;
    res.lignesLues++;
    const lire = (champ) => (index[champ] === undefined ? "" : String(cellules[index[champ]] == null ? "" : cellules[index[champ]]).trim());

    const nom = couper(lire("nom"), 160);
    if (!nom) { res.refusees.push({ ligne: numero, motif: "nom vide" }); continue; }

    let lat = NaN;
    let lng = NaN;
    if (aLatLng && (lire("latitude") !== "" || lire("longitude") !== "")) {
      lat = nombreDe(lire("latitude"));
      lng = nombreDe(lire("longitude"));
    } else if (index.gps !== undefined) {
      const p = gpsDe(lire("gps"));
      if (p) { lat = p[0]; lng = p[1]; }
    }
    if (isNaN(lat) || isNaN(lng)) { res.refusees.push({ ligne: numero, motif: "coordonnees GPS manquantes ou illisibles (" + nom + ")" }); continue; }
    if (!enAlgerie(lat, lng)) {
      if (enAlgerie(lng, lat)) { const t = lat; lat = lng; lng = t; inverses++; }
      else { res.refusees.push({ ligne: numero, motif: "position hors d'Algerie : " + lat + ", " + lng + " (" + nom + ")" }); continue; }
    }

    const wilayaTexte = lire("wilaya");
    const wilaya = wilayaDe(wilayaTexte);
    if (wilayaTexte !== "" && wilaya === null) res.remarques.push("Ligne " + numero + " : wilaya \"" + wilayaTexte + "\" inconnue (fiche importee sans wilaya).");

    const ancienneTexte = lire("wilaya58");
    const wilaya58 = wilayaDe(ancienneTexte, 58);
    if (ancienneTexte !== "" && wilaya58 === null) res.remarques.push("Ligne " + numero + " : ancienne wilaya \"" + ancienneTexte + "\" inconnue.");

    const tel = telephoneDe(lire("telephone"));
    if (tel.corrige) telephonesCorriges++;

    const ref = couper(lire("ref"), 80);
    const cle = (ref
      ? "ref:" + normaliser(ref)
      : "nom:" + normaliser(nom) + "@" + lat.toFixed(5) + "," + lng.toFixed(5)).substring(0, 200);
    if (vues[cle] !== undefined) {
      res.remarques.push("Ligne " + numero + " : meme etablissement que la ligne " + vues[cle] + " (la derniere est gardee).");
      res.valides = res.valides.filter((v) => v.cle !== cle);
    }
    vues[cle] = numero;

    res.valides.push({
      ligne: numero,
      cle: cle,
      ref: ref,
      nom: nom,
      activite: couper(lire("activite"), 120),
      adresse: couper(lire("adresse"), 300),
      wilaya: wilaya === null ? 0 : wilaya,
      // Sans colonne wilaya58, une wilaya de 1 a 58 garde son numero sur l'ancien decoupage.
      wilaya58: wilaya58 !== null ? wilaya58 : (wilaya !== null && wilaya <= 58 && index.wilaya58 === undefined ? wilaya : 0),
      commune: couper(lire("commune"), 100),
      latitude: Math.round(lat * 1e6) / 1e6,
      longitude: Math.round(lng * 1e6) / 1e6,
      telephone: couper(tel.valeur, 60),
      siteWeb: couper(lire("siteWeb"), 300),
      aConfirmer: ouiDe(lire("aConfirmer")),
    });
  }
  if (inverses > 0) res.remarques.push(inverses + " fiche(s) avaient la latitude et la longitude inversees : corrige automatiquement.");
  if (telephonesCorriges > 0) res.remarques.push(telephonesCorriges + " numero(s) de telephone sans le 0 du debut : 0 ajoute.");
  return res;
}

/** Texte du rapport rapport-import.txt. */
function rapport(fichier, res, nouvelles, misesAJour, erreurs) {
  const l = [];
  l.push("BEAUTIZY - rapport d'import des etablissements");
  l.push("Fichier : " + fichier);
  l.push("");
  l.push("Lignes lues        : " + res.lignesLues);
  l.push("Nouvelles fiches   : " + nouvelles);
  l.push("Fiches mises a jour: " + misesAJour);
  l.push("Lignes refusees    : " + (res.refusees.length + erreurs.length));
  l.push("");
  const reconnues = Object.keys(res.colonnes).map((k) => k + " = \"" + res.colonnes[k] + "\"");
  l.push("Colonnes reconnues : " + (reconnues.length ? reconnues.join(", ") : "aucune"));
  if (res.ignorees.length) l.push("Colonnes ignorees  : " + res.ignorees.join(", "));
  if (res.remarques.length) {
    l.push("");
    l.push("REMARQUES");
    res.remarques.slice(0, 300).forEach((r) => l.push("- " + r));
    if (res.remarques.length > 300) l.push("- ... et " + (res.remarques.length - 300) + " autres");
  }
  const toutes = res.refusees.concat(erreurs).sort((a, b) => a.ligne - b.ligne);
  if (toutes.length) {
    l.push("");
    l.push("LIGNES REFUSEES (a corriger dans le fichier, puis reimporter)");
    toutes.slice(0, 1000).forEach((r) => l.push("- ligne " + r.ligne + " : " + r.motif));
    if (toutes.length > 1000) l.push("- ... et " + (toutes.length - 1000) + " autres");
  }
  return l.join("\r\n") + "\r\n";
}

module.exports = { analyser, rapport, wilayaDe, ouiDe, gpsDe, nombreDe, separateurDe, lireCsv, normaliser };
