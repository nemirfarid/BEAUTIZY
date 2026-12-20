/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — commande d'import de la liste des etablissements pour la carte.
//
//   pocketbase.exe importer-etablissements mon-fichier.csv --dir=donnees --migrationsDir=pb_migrations --hooksDir=pb_hooks
//
// 3-Importer-mes-etablissements.bat la lance pour vous (glisser le fichier CSV sur le .bat).
// Reimporter le meme fichier met les fiches a jour (colonne "ref", sinon nom + position) sans les doubler.
// Un rapport est ecrit dans rapport-import.txt, a cote du fichier .bat.
$app.rootCmd.addCommand(new Command({
  use: "importer-etablissements [fichier.csv]",
  short: "Importe la liste des etablissements de beaute (CSV) pour la carte BEAUTIZY",
  run: (cmd, args) => {
    // Les commandes ne voient pas le reste du fichier : le lecteur CSV est charge ici.
    const csv = require(`${__hooks}/etablissements_csv.js`);
    const fichier = args.length > 0 ? String(args[0]) : "etablissements.csv";

    let texte;
    try {
      texte = toString($os.readFile(fichier));
    } catch (e) {
      console.log("");
      console.log("  Fichier introuvable ou illisible : " + fichier);
      console.log("  Glissez votre fichier CSV sur 3-Importer-mes-etablissements.bat,");
      console.log("  ou nommez-le etablissements.csv et placez-le dans ce dossier.");
      return;
    }

    $app.runAllMigrations();
    const res = csv.analyser(texte);
    const collection = $app.findCollectionByNameOrId("etablissements");
    const erreurs = [];
    let nouvelles = 0;
    let misesAJour = 0;

    $app.runInTransaction((tx) => {
      for (const fiche of res.valides) {
        let record = null;
        try { record = tx.findFirstRecordByData("etablissements", "cle", fiche.cle); } catch (_) { record = null; }
        const nouvelle = record === null;
        if (nouvelle) record = new Record(collection);
        for (const champ of ["cle", "ref", "nom", "activite", "adresse", "wilaya", "wilaya58", "commune", "latitude", "longitude", "telephone", "siteWeb", "aConfirmer"]) {
          record.set(champ, fiche[champ]);
        }
        try {
          tx.save(record);
          if (nouvelle) nouvelles++; else misesAJour++;
        } catch (e) {
          erreurs.push({ ligne: fiche.ligne, motif: "refusee par le serveur (" + fiche.nom + ") : " + e });
        }
      }
    });

    const texteRapport = csv.rapport(fichier, res, nouvelles, misesAJour, erreurs);
    let rapportEcrit = true;
    try { $os.writeFile("rapport-import.txt", texteRapport, 0o644); } catch (_) { rapportEcrit = false; }

    console.log("");
    console.log("  Import termine.");
    console.log("  Nouvelles fiches    : " + nouvelles);
    console.log("  Fiches mises a jour : " + misesAJour);
    console.log("  Lignes refusees     : " + (res.refusees.length + erreurs.length));
    if (res.remarques.length > 0) console.log("  Remarques           : " + res.remarques.length);
    console.log("");
    if (rapportEcrit) console.log("  Le detail est dans rapport-import.txt (dans ce dossier).");
    else console.log(texteRapport);
  },
}));
