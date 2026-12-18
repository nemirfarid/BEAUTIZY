# PocketBase : version utilisée et où suivre les mises à jour

Le serveur de BEAUTIZY est **PocketBase**, en version **0.40.6** (PC de test, test
automatique sur GitHub, puis VPS ICOSNET).

## PocketBase a quitté GitHub

Depuis le **26 octobre 2026**, le dépôt GitHub `pocketbase/pocketbase` est archivé.
Les nouvelles versions ne sortent plus sur GitHub, mais sur le site de son auteur :

- Documentation officielle (liens de téléchargement à jour) : https://pocketbase.io/docs/
- Liste des versions : https://ganigeorgiev.com/pocketbase/pocketbase/releases
- Journal des changements : https://ganigeorgiev.com/pocketbase/pocketbase/files/CHANGELOG.md
- Adresse des fichiers :
  `https://ganigeorgiev.com/meta/pocketbase/pocketbase/download/vX.Y.Z/pocketbase_X.Y.Z_<système>.zip`

Les alertes GitHub (« Watch », Dependabot) ne signalent donc plus les nouvelles versions :
il faut regarder ces pages.

## Test automatique

Le travail `pocketbase-test-server` de `.github/workflows/android-ci.yml` télécharge
PocketBase depuis le site de l'auteur. Pour une ancienne version absente de ce site, il
reprend la version archivée sur GitHub et l'écrit en avertissement. C'est le cas de
0.40.6 : vérifié le 18 décembre 2026, le site répond « introuvable » pour 0.40.6 mais
fournit bien 0.43.3. Dans les deux cas,
le fichier doit avoir l'empreinte SHA-256 notée dans le workflow (`PB_LINUX_SHA256`,
`PB_WINDOWS_SHA256`), sinon le test échoue.

## Passer à une nouvelle version

1. Lire le journal des changements entre 0.40.6 et la nouvelle version (migrations,
   hooks JavaScript, API).
2. Télécharger les fichiers Linux et Windows de la nouvelle version et calculer leur
   SHA-256 (sur Windows : `certutil -hashfile fichier.zip SHA256`).
3. Changer `PB_VERSION`, `PB_LINUX_SHA256` et `PB_WINDOWS_SHA256` dans le workflow, et la
   version citée dans `server/pocketbase/test-pc/LISEZ-MOI.txt`.
4. Vérifier que tous les tests passent avant de fusionner dans `main`.
