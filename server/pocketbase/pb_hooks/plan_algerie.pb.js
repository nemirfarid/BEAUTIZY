/// <reference path="../pb_data/types.d.ts" />
// BEAUTIZY — trouve la derniere edition du plan OpenStreetMap (Protomaps) pour 4-Installer-le-plan-Algerie.bat.
//
//   pocketbase.exe plan-algerie --dir=donnees --migrationsDir=pb_migrations --hooksDir=pb_hooks
//
// Ecrit l'adresse de la derniere edition dans plan-source.txt. Le .bat la passe ensuite a pmtiles.exe,
// qui ne garde que l'Algerie dans pb_public\carte\algerie.pmtiles (sur ce PC, en Algerie).
$app.rootCmd.addCommand(new Command({
  use: "plan-algerie",
  short: "Trouve la derniere edition du plan OpenStreetMap (Protomaps) a telecharger pour l'Algerie",
  run: (cmd, args) => {
    const LISTE = "https://build-metadata.protomaps.dev/builds.json";
    const DEPOT = "https://build.protomaps.com/";
    let res;
    try {
      res = $http.send({ url: LISTE, method: "GET", timeout: 60 });
    } catch (e) {
      console.log("");
      console.log("  Impossible de joindre le site des plans OpenStreetMap.");
      console.log("  Verifiez la connexion Internet de cet ordinateur, puis recommencez.");
      console.log("  (" + e + ")");
      return;
    }
    if (res.statusCode !== 200) {
      console.log("");
      console.log("  Le site des plans OpenStreetMap a repondu " + res.statusCode + ". Recommencez plus tard.");
      return;
    }
    // Les editions s'appellent AAAAMMJJ.pmtiles : on garde la plus recente.
    const texte = toString(res.body);
    const trouvees = texte.match(/\b(\d{8})\.pmtiles\b/g) || [];
    let derniere = "";
    for (const nom of trouvees) if (nom > derniere) derniere = nom;
    if (derniere === "") {
      console.log("");
      console.log("  Aucune edition du plan trouvee. Recommencez plus tard.");
      return;
    }
    const adresse = DEPOT + derniere;
    $os.writeFile("plan-source.txt", adresse, 0o644);
    console.log("");
    console.log("  Derniere edition du plan : " + derniere.substring(6, 8) + "/" + derniere.substring(4, 6) + "/" + derniere.substring(0, 4));
  },
}));
