# Configuration Firebase locale (jamais commitée)

Le dépôt est **public**. Aucun fichier de configuration Firebase n'y est versionné.

## Ce qui fonctionne sans configuration
- Le projet compile et ses tests passent sans `google-services.json` (CI GitHub Actions).
- Sans configuration, Firebase est indisponible : l'application bascule sur le catalogue local
  et la connexion Google renvoie `GoogleSignInNotConfiguredException` au lieu de planter.

## Activer Firebase sur votre poste
1. Console Firebase → Paramètres du projet → Vos applications → Android → télécharger `google-services.json`.
2. Le placer dans `app/google-services.json` (le fichier est ignoré par `.gitignore`).
3. Le plugin `com.google.gms.google-services` génère alors `default_web_client_id`, lu à l'exécution par `AuthManager`.

## Signature
- Debug : `debug.keystore` à la racine est utilisé s'il existe (ignoré par Git), sinon la clé debug Android standard.
- Release : signée uniquement si `KEYSTORE_PATH` (ou `my-upload-key.jks`) existe et si `STORE_PASSWORD` / `KEY_PASSWORD` sont définis dans l'environnement. Sinon l'APK release n'est pas signé.

## Règles Firestore
- Tests : `npm ci && npm run test:rules` (émulateur local, projet fictif `demo-beautizy`, aucun accès à la production).
- **Aucun déploiement** des règles (`firebase deploy`) sans autorisation explicite du propriétaire du projet.
