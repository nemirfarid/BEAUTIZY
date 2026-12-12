# Serveur BEAUTIZY (hébergé en Algérie)

Ce dossier remplace Firebase. Les comptes, les rendez-vous et les favoris des utilisatrices
sont gardés sur un serveur **PocketBase** installé chez un hébergeur **en Algérie**.
Aucun service Google ne reçoit de données utilisateur.

## Ce qu'il y a ici

- `pb_migrations/` : la structure des données et les règles d'accès.
  - `establishments` : les salons. Lecture publique, écriture par l'administrateur seulement.
  - `appointments` : chaque utilisatrice ne voit que ses rendez-vous. Elle peut en créer
    (statut « À venir ») et les annuler, pas changer le prix ni les supprimer.
  - `favorites` : chaque utilisatrice ne voit et ne supprime que ses favoris.
  - `users` : collection de comptes intégrée à PocketBase (e-mail + mot de passe).
- `tests/contract.mjs` : 31 vérifications des règles, lancées par le CI à chaque envoi.

## Mise en service (quand l'hébergeur est choisi)

1. Louer un VPS Linux chez un hébergeur dont le centre de données est en Algérie.
2. Copier le binaire PocketBase (version 0.40.6) et le dossier `pb_migrations` sur le serveur.
3. Lancer : `./pocketbase serve --http 127.0.0.1:8090 --migrationsDir ./pb_migrations`
   derrière un proxy HTTPS (Caddy ou Nginx) avec un nom de domaine en `.dz` ou `.com.dz`.
4. Ouvrir `https://<domaine>/_/` pour créer le compte administrateur (interface graphique)
   et ajouter les salons.
5. Construire l'app avec l'adresse du serveur :
   `./gradlew assembleRelease -Pbeautizy.backendUrl=https://<domaine>`
   ou, dans GitHub, la variable `BEAUTIZY_BACKEND_URL` pour le workflow « Android release build ».

Sans adresse, l'app fonctionne en **mode local** : tout reste sur le téléphone.

## Sauvegardes

Tout est dans le dossier `pb_data` (base SQLite). Le sauvegarder chaque jour
**sur un autre stockage situé lui aussi en Algérie** (snapshot de l'hébergeur ou second serveur).
PocketBase propose aussi des sauvegardes dans son interface d'administration.

## Limites connues

- La vérification de l'adresse e-mail est désactivée : elle demande un serveur d'envoi
  d'e-mails, à choisir lui aussi en Algérie.
- Le prix d'un rendez-vous est envoyé par le téléphone au moment de la réservation ;
  le serveur le borne (0 à 1 000 000 DA) mais ne le recalcule pas.
- Tant que la collection `establishments` est vide, l'app affiche son catalogue intégré.
- L'assistant beauté (Gemini) est désactivé : il envoyait les questions à Google.
