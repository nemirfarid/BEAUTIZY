# BEAUTIZY — préparer l'appli à des milliers d'utilisatrices

Branche `fix/charge-milliers`. Rien n'est dans `main` tant que NEMIR n'a pas dit oui.

Rappel du cadre : aucune donnée hors d'Algérie, pas de mise en ligne pour l'instant. Le serveur
est PocketBase (Go + SQLite), aujourd'hui sur le PC de test, demain sur le VPS ICOSNET.
BEAUTIZY n'utilise **ni Vercel ni Supabase** : les points qui les citent sont adaptés.

## Les 20 points

| # | Demande | Ce qui a été fait |
|---|---|---|
| 1 | Index | Index ajoutés sur ce qui est filtré ou trié : salons par nom ; prestations, produits, photos par propriétaire + date ; demandes pro par statut + date ; établissements par date de mise à jour. Vérifiés par `charge_contract.mjs`. |
| 2 | Pagination par 20 | La liste des salons arrive 20 par 20 (bouton « Voir plus de salons »). Les autres listes étaient déjà par pages ; `skipTotal=1` partout pour éviter de recompter toute la table. |
| 3 | N+1 | Publication d'un salon : une requête par prestation/produit remplacée par des **écritures groupées** (50 par envoi, tout ou rien). Lecture d'un catalogue : 4 lectures en parallèle au lieu de 4 à la suite. Si le serveur refuse les groupes, l'appli revient seule à l'ancien mode. |
| 4 | Pool de connexions | Côté serveur, PocketBase garde déjà un pool vers SQLite. Côté téléphone, les connexions HTTP ne sont plus fermées après chaque requête : elles sont réutilisées. |
| 5 | Seulement les colonnes utiles | Chaque lecture demande ses champs (`fields=`) : plus de colonnes inutiles qui voyagent. |
| 6 | Images WebP | Les photos partent du téléphone en **WebP** (−48 % mesuré sur une photo type) avec un **aperçu de 400 px** à part (≤ 300 Ko). Mesure faite : les vignettes que PocketBase fabrique lui-même sortent en PNG, 7 fois plus lourdes qu'en JPEG ; l'aperçu fait par le téléphone les remplace. |
| 7 | CDN | **Pas de CDN étranger** (Cloudflare, etc. = données hors d'Algérie). À la place, chez ICOSNET : nginx devant PocketBase, avec cache des photos et compression gzip. Réglage à faire au moment du VPS (voir plus bas). |
| 8 | Cache | La liste de la carte (20 000 fiches) reste sur le téléphone et n'est retéléchargée que si sa **version** change (nouvel import). La version elle-même est calculée une fois toutes les 30 s côté serveur. |
| 9 | Tâches de fond | Pas d'e-mails ni de rapports lourds aujourd'hui. Le nettoyage nocturne et la sauvegarde tournent en tâches planifiées du serveur, pas pendant une requête. À reprendre le jour où des e-mails existent. |
| 10 | Timeout + nouvel essai | Chaque appel au serveur a un délai (10 s). Les lectures sont réessayées 2 fois (0,5 s puis 1,5 s, avec un peu de hasard) sur coupure réseau ou serveur saturé (429, 502-504). Les écritures ne sont **jamais** réessayées seules (pas de doublon). Après une panne, les téléphones reviennent étalés (15 s, 30 s, 60 s… 2 min max). L'assistant IA avait déjà un délai et un modèle de secours. |
| 11 | Sentry | **Sentry.io est hébergé à l'étranger**, donc pas installé. À la place : l'appli enregistre ses plantages et les envoie au serveur BEAUTIZY (collection `rapportsErreurs`, lisible seulement par l'administrateur, sans e-mail ni nom). Si plus tard tu veux un vrai tableau de suivi, **GlitchTip** (compatible Sentry, logiciel libre) peut tourner sur le VPS ICOSNET. |
| 12 | Continuer sans un service | Serveur absent : l'appli garde ses données locales (Room) et la carte gardée en mémoire. Assistant IA en panne : message d'erreur, le reste marche. Serveur qui ne connaît pas encore les groupes ou la version de carte : retour automatique à l'ancien mode. |
| 13 | Page de santé | `GET /api/beautizy/sante` : 200 et `"etat":"ok"` si la base répond, 503 sinon. Aucune donnée personnelle. |
| 14 | Sauvegardes | Chaque nuit à 3 h, 7 gardées (`donnees\backups`). Essai de restauration : **`5-Essayer-une-sauvegarde.bat`** (double-clic), qui ouvre la sauvegarde dans un dossier à part sur `http://127.0.0.1:8091/_/` sans toucher aux vraies données. À copier de temps en temps sur une clé USB gardée chez toi. |
| 15 | Test de charge 1000 | `server/pocketbase/charge/test-de-charge.mjs` (refuse toute adresse en ligne). Résultats plus bas. |
| 16 | Plafond de dépenses Vercel/Supabase | **Ne s'applique pas** (ni Vercel ni Supabase). Voir « Facture » plus bas. |
| 17 | Cache de l'IA | Une même question (casse, espaces et ponctuation ignorés) reçoit la réponse gardée sur le téléphone pendant 24 h (50 questions max) : pas de nouvel appel payant. |
| 18 | Nettoyage automatique | Journaux du serveur effacés après 7 jours ; rapports d'erreurs après 30 jours (chaque nuit à 4 h) ; 7 sauvegardes gardées. |
| 19 | Temps réel ciblé | La liste des établissements (Firestore) n'est plus en temps réel : lue une fois, 500 max. Le temps réel reste seulement là où il sert : rendez-vous et favoris (200 max chacun), suivi de la demande pro. Côté serveur de test, la demande pro est relue toutes les 15 s seulement quand elle est en attente, toutes les minutes sinon. |
| 20 | Revue finale | Plus bas, du plus grave au moins grave. |

Protection ajoutée en plus : **limites de débit** par adresse (connexion 2 / 3 s, création 20 / 5 s,
rapports d'erreurs 10 / min, écritures groupées 3 / s, reste de l'API 300 / 10 s). Elles ne
s'appliquent pas depuis le PC lui-même (127.0.0.1), pour que les tests automatiques passent.

## Test de charge (point 15)

Fait sur une machine de test (4 cœurs, le serveur et les 1000 clientes fictives sur la même
machine), 20 000 établissements, 200 salons, 1000 comptes fictifs. Chaque cliente : connexion,
liste des salons, prestations d'un salon, ouverture de la carte 3 fois sur 10, téléchargement
complet de la carte 1 fois sur 10, 1 à 3 s de lecture entre deux écrans.

| Clientes en même temps | Requêtes/s | 95 % des réponses en moins de | Erreurs |
|---|---|---|---|
| 100 | 131 | 29 ms | 0 % |
| 300 | 376 | 105 ms | 0 % |
| 600 | 416 | 1,3 s | 0 % |
| 1000 | 381 | 3,5 s | 0 % |

**Où ça casse** : le serveur plafonne vers **400 requêtes/s**. Il tient 300 clientes actives
sans peine, devient lent à 600, et à 1000 il ne tombe pas (0 erreur) mais répond en 3 à 5 s.
Le premier écran qui souffre est la **connexion** (11 s en médiane à 1000), puis la **liste des
salons** (3,6 s).

Pour le relancer : `node test-de-charge.mjs --preparer --url http://127.0.0.1:8090 --admin ... --mdp ...`
puis `node test-de-charge.mjs --url http://127.0.0.1:8090`. Uniquement sur un serveur de test.

## Facture (point 16)

- **ICOSNET** : prix fixe par mois, pas de facture qui s'envole. Rien à plafonner.
- **Firebase (Google)** : l'appli contient encore Firebase (connexion, Firestore, assistant IA).
  Une alerte de budget n'existe que sur l'offre payante « Blaze ». Si un jour tu y passes :
  1. Ouvre la console Google Cloud, menu **Facturation**, puis **Budgets et alertes**.
  2. **Créer un budget**, choisis le projet BEAUTIZY, mets un montant (par exemple 1 000 DA).
  3. Coche les alertes à 50 %, 90 % et 100 %, et ton e-mail. Enregistre.
  Une alerte prévient, elle **n'arrête pas** la dépense. Je n'ai rien changé, ni créé de compte.
- **Assistant IA** : il passe par Gemini (Google), donc **les questions sortent d'Algérie** et
  chaque question coûte. Le cache du point 17 limite les répétitions.

## À faire au moment du VPS ICOSNET

1. nginx devant PocketBase : gzip (la carte passe de 3,2 Mo à environ 0,7 Mo), cache des
   photos (`/api/files/`), HTTPS.
2. Dans PocketBase, Settings > Application, partie « Trusted proxy » : en-tête **`X-Real-IP`**.
   Sans ce réglage, toutes les clientes paraissent venir de nginx (127.0.0.1) et **les limites
   de débit ne protègent plus rien**.
3. Copier les sauvegardes hors du VPS, en Algérie (clé USB, second serveur ICOSNET).
4. Surveiller la page de santé toutes les minutes (par exemple Uptime Kuma, libre, installé
   sur le même hébergeur algérien).

## Point 20 — ce qui casse en premier si la charge est multipliée par 100

Du plus grave au moins grave :

1. **Un seul petit serveur, une seule base, aucune copie en direct.** Tout BEAUTIZY tient sur
   un processus et un fichier SQLite. S'il s'arrête, tout s'arrête ; si le disque lâche, les
   sauvegardes du même disque partent avec. À 100 fois la charge, le plafond mesuré
   (≈ 400 requêtes/s) est dépassé de loin. Suite : un VPS plus puissant, sauvegardes copiées
   ailleurs chaque jour, et un second serveur prêt à reprendre.
2. **La connexion.** Le mot de passe est volontairement lent à vérifier (sécurité). 1000
   connexions en même temps = 11 à 19 s d'attente. Atténué : limite de 2 tentatives / 3 s par
   adresse, et la session reste 7 jours sur le téléphone. Une vague de connexions (après une
   mise à jour qui déconnecte tout le monde, par exemple) reste le premier point de rupture.
3. **Limites de débit derrière nginx.** Si le réglage « proxy headers » est oublié au moment
   du VPS, il n'y a plus aucune protection contre un téléphone ou un robot qui boucle.
4. **La liste des salons.** Sa règle de visibilité (salon visible si la demande du pro est
   validée) fait une jointure à chaque lecture : c'est la lecture la plus lente du test. Suite
   proposée : un champ « validé » sur le salon, mis à jour par le serveur quand
   l'administrateur décide, pour une simple recherche par index. Non fait ici, car il touche
   une règle de sécurité : à faire dans une branche à part, avec tests.
5. **Les photos servies par PocketBase lui-même.** Chaque affichage passe par le serveur.
   L'aperçu WebP divise le poids, mais sans cache nginx les photos prendront le dessus sur le
   reste.
6. **Premier téléchargement de la carte.** 20 000 fiches = 20 requêtes et 3,2 Mo par
   téléphone à la première visite (0,7 Mo avec gzip). Le cache par version évite la suite,
   mais un lancement public ferait arriver tout le monde « première fois » le même jour.
7. **L'assistant IA.** Coût proportionnel au nombre de questions, quotas Google, et données
   hors d'Algérie. Le cache est par téléphone, pas partagé.
8. **Rapports d'erreurs ouverts à tous.** Nécessaire (une appli plantée n'est pas connectée),
   mais un robot peut en envoyer. Limité à 10 / min par adresse, 8 Ko chacun, effacés à 30 jours.
9. **Code Firestore encore présent.** Rendez-vous et favoris en temps réel : sans effet
   aujourd'hui (rien n'est en ligne), mais à retirer ou plafonner avant toute mise en ligne
   sur Firebase, sinon chaque cliente garde des écoutes ouvertes et le coût suit.
10. **Croissance des tables.** Journaux et rapports sont nettoyés ; les demandes pro et les
    catalogues ne le sont pas, ce qui est normal, mais la base grossit avec chaque photo.
    Surveiller la place disque du VPS.
