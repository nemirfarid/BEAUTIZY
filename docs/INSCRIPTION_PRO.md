# Inscription des professionnels et commerçants

## Ce que fait l'application
- Bouton « Je suis un professionnel » sur l'écran d'accueil, et « Je suis un professionnel ou un commerçant » dans Profil.
- Formulaire : professionnel de la beauté ou commerçant, type d'activité, nom du salon ou de la boutique, responsable, téléphone algérien, wilaya et commune (liste ONS), adresse, registre de commerce et message (facultatifs).
- Sans connexion Google, la demande reste **sur le téléphone** (« pas encore envoyée ») et part toute seule après la connexion Google.
- Une fois envoyée, la demande est **en attente**. Seul un administrateur peut la valider ou la refuser, avec un motif. Après un refus, la personne corrige et renvoie.
- L'espace Pro ou Commerçant s'ouvre **uniquement** quand le serveur dit « validée ». Rien de ce qui est tapé ou enregistré sur le téléphone ne donne un rôle.

## Côté serveur (Firestore aujourd'hui)
- `proApplications/{uid}` : la demande. Le propriétaire ne peut écrire qu'une demande « PENDING », sans décision. Seul un administrateur peut passer le statut à « APPROVED » ou « REJECTED », avec un motif, sans modifier ce que la personne a tapé.
- `admins/{uid}` : la liste des administrateurs. Personne ne peut s'y ajouter depuis l'application.
- Les règles sont dans `firestore.rules` et testées par `firestore.test.js` (job « Firestore security rules tests » du CI).

### Étapes à faire une fois, à la souris, dans la console Firebase
1. **Publier les règles** : Firestore Database > onglet « Règles » > coller le contenu de `firestore.rules` > « Publier ».
2. **Se déclarer administrateur** : se connecter une fois dans l'application avec Google, puis dans Authentication > Users copier son « User UID ». Dans Firestore Database > Données > « Commencer une collection » : ID de collection `admins`, ID du document = l'UID copié, un champ `note` (texte) avec par exemple « NEMIR ». Enregistrer.
3. Dans l'application : Profil > Administration > onglet « Demandes pro ».

## Mot de passe
L'écran « Créer un compte » vérifie le mot de passe (masqué, bouton œil, confirmation, 8 caractères avec lettre et chiffre) mais **ne l'enregistre et ne l'envoie nulle part** : la connexion se fait aujourd'hui avec Google seulement. Il deviendra utile avec le serveur PocketBase hébergé en Algérie (connexion par e-mail et mot de passe, mot de passe gardé chiffré par le serveur).

## Plus tard : PocketBase en Algérie
La branche `data-dz/backend-algerie` prévoit déjà `requestedRole` et `approvedRoles` sur les comptes, modifiables seulement par un administrateur. Le même écran pourra écrire vers PocketBase au lieu de Firestore, avec la même règle : le rôle ne vient que de la décision de l'administrateur sur le serveur.
