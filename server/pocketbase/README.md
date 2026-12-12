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

## Mise en service chez ICOSNET (hébergeur choisi)

À commander par le propriétaire du projet (rien n'est commandé automatiquement) :
- un **VPS Linux ICOSNET**, offre « VPS S » (1 vCPU, 4 Go, 80 Go) suffisante pour démarrer,
  système Debian 12 ou Ubuntu 24.04, centre de données Alger ou Oran ;
- un **nom de domaine** (par exemple `api.<votre-nom>.dz`) qui pointe vers l'adresse IP du VPS.

Installation, une fois connecté en root au VPS :
1. Copier ce dossier `server/pocketbase` sur le VPS.
2. Lancer `bash deploy/install.sh api.<votre-nom>.dz`.
   Le script installe PocketBase 0.40.6 (empreinte vérifiée), le service système,
   le HTTPS avec Caddy, une sauvegarde quotidienne, le pare-feu (SSH et HTTPS seulement)
   et les mises à jour de sécurité automatiques du système (`unattended-upgrades`).
3. Ouvrir `https://api.<votre-nom>.dz/_/` pour créer le compte administrateur du serveur.
4. Construire l'app avec cette adresse :
   `./gradlew assembleRelease -Pbeautizy.backendUrl=https://api.<votre-nom>.dz`
   ou, dans GitHub, la variable `BEAUTIZY_BACKEND_URL` pour le workflow « Android release build ».

Sans adresse, l'app fonctionne en **mode local** : tout reste sur le téléphone.
Le certificat HTTPS est délivré par une autorité publique (Let's Encrypt) : aucune donnée
des utilisatrices ne lui est envoyée.

## Gérer BEAUTIZY depuis le téléphone

1. Créer son propre compte dans l'app (comme une cliente).
2. Dans `https://api.<votre-nom>.dz/_/`, collection `users`, ouvrir ce compte et ajouter
   `ADMIN` dans le champ `approvedRoles`. C'est le seul endroit où ce rôle se donne.
3. Se reconnecter dans l'app : l'écran Admin a un onglet **Serveur** qui permet de
   valider ou refuser les demandes d'espace Marchand / Professionnel, et d'ajouter ou
   supprimer des salons.

Le serveur vérifie chaque action (migration `1765590000_beautizy_app_admin.js`) :
un administrateur de l'app ne peut ni donner le rôle ADMIN, ni changer ses propres rôles,
ni modifier le nom ou l'e-mail d'un compte. Retirer `ADMIN` d'un compte l'arrête tout de suite.

## Mises à jour

- Système (Debian/Ubuntu) : correctifs de sécurité installés automatiquement chaque jour.
- PocketBase : mise à jour manuelle, après lecture des notes de version, en changeant
  `PB_VERSION` et en relançant l'installation (faire une sauvegarde avant).

## Sauvegardes

Tout est dans le dossier `pb_data` (base SQLite). `deploy/backup.sh` en fait une copie chaque jour
à 3 h 30 sur le VPS (14 jours gardés). Copier aussi ces sauvegardes **sur un autre stockage situé
en Algérie** (snapshot ICOSNET ou second serveur).
PocketBase propose aussi des sauvegardes dans son interface d'administration.

## Limites connues

- La vérification de l'adresse e-mail est désactivée : elle demande un serveur d'envoi
  d'e-mails, à choisir lui aussi en Algérie.
- Le prix d'un rendez-vous est envoyé par le téléphone au moment de la réservation ;
  le serveur le borne (0 à 1 000 000 DA) mais ne le recalcule pas.
- Tant que la collection `establishments` est vide, l'app affiche son catalogue intégré.
- L'assistant beauté (Gemini) est désactivé : il envoyait les questions à Google.
