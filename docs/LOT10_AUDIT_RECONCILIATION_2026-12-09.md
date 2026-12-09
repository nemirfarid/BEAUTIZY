# LOT10 — Audit de réconciliation BEAUTIZY

Date : 2026-12-09  
Dépôt : `nemirfarid/BEAUTIZY`  
Branche source auditée : `claude/project-thread-7l36bm`  
Commit source : `f4e90a0d90f67696155e8a4954f4344a57ccbad7`  
Branche de travail créée : `audit/lot10-reconciliation-20261209`

## 1. Périmètre et méthode

Audit en lecture seule du dépôt Android réel : arborescence Git, configuration Gradle, code de réservation B2, ViewModel, passerelle Firestore, règles Firestore, documentation Firebase et workflow CI.

Au moment de l'audit initial, aucun fichier applicatif n'avait été modifié. Les modifications applicatives ultérieures sont isolées dans la section LOT10-B ci-dessous. Aucune configuration Firebase, règle distante, donnée de production ou secret n'a été touché. La branche d'audit a été créée à partir du commit source exact pour isoler les travaux.

## 2. État technique vérifié

- Application Android Kotlin / Jetpack Compose : présente.
- Room : base locale présente avec schémas versionnés et migrations dans le projet.
- Firebase Auth / Firestore : dépendances, code d'intégration et passerelle Firestore présents.
- Source de rôles distante : `roles/{uid}`; l'absence de document, document inactif ou erreur de lecture retombe sur CUSTOMER uniquement.
- Écriture client des rôles interdite dans `firestore.rules`.
- Réservation B2 : `B2BookingEngine`, `FirestoreB2BookingGateway`, transaction Firestore qui écrit réservation et agenda ensemble.
- Le ViewModel crée ensuite une copie locale Room de la réservation confirmée (`recordConfirmedB2Booking`). Cette copie locale n'est pas une seconde réservation serveur : Firestore est la source de vérité pour le B2.
- Les règles Firestore protègent les rôles, les réservations, les agendas et les collections de catalogue.
- Le workflow Android CI est présent. La dernière exécution consultée, run 47869933613, était verte pour les jobs annoncés dans le rapport d'audit.
- Le fichier `app/google-services.json` est volontairement absent/ignoré du dépôt public selon `docs/FIREBASE_SETUP.md`. La CI est conçue pour compiler sans configuration Firebase réelle.

## 3. Écarts et risques prioritaires

### P0 — Configuration Firebase réelle non vérifiée

Le dépôt ne permet pas de confirmer qu'un projet Firebase de production est configuré, que les identifiants Android correspondent, ni que les règles actuelles sont déployées. La configuration locale est volontairement non versionnée. Ne jamais ajouter `google-services.json`, clés privées, keystores ou secrets au dépôt public.

### P0 — Déploiement des règles non confirmé

Les commentaires et la documentation confirment des tests sur émulateur. Ils ne prouvent pas le déploiement sur un projet Firebase réel. Aucun déploiement ne doit être effectué sans sélection explicite du projet, sauvegarde des règles en place et autorisation du propriétaire.

### P1 — Documentation réservation obsolète ou incomplète

`docs/BOOKINGS_SERVER.md` décrit l'ancien modèle `slots/{slotId}` et indique que le modèle serveur n'est pas branché. Le code actuel contient un modèle B2 différent : `professionals`, `services`, `agendas` et `bookings`, avec transaction Firestore. Mettre à jour la documentation pour éviter que les développeurs suivent l'ancien modèle.

### P1 — Gestion du catalogue et des horaires

Dans les règles consultées, les créations/mises à jour des documents `professionals` et `services` sont réservées à ADMIN. Les règles de réservation B2 permettent l'opération atomique sur agenda dans le cadre d'une réservation, mais elles ne constituent pas une interface de gestion complète des horaires et du catalogue par le professionnel. Définir les permissions métier attendues avant de les élargir.

### P1 — Source de vérité et cohérence Room / Firestore

La réservation B2 est confirmée côté Firestore, puis une représentation locale est insérée dans Room. Il faut tester les scénarios d'interruption entre la confirmation serveur et l'écriture Room, les répétitions de callback, le redémarrage de l'application et la synchronisation de l'historique. Ne pas supprimer la copie Room : elle sert à l'affichage local et à l'expérience hors ligne. Ajouter des tests d'idempotence/réconciliation avant modification.

### P1 — Parcours utilisateur réel non validé

La compilation CI et les tests unitaires ne prouvent pas le parcours complet sur appareil. Il manque une validation manuelle sur OPPO A18 : connexion, chargement du catalogue distant, disponibilité, réservation concurrente, annulation, historique et comportement réseau absent.

### P2 — Identité Android

Le module Gradle indique actuellement `applicationId = com.aistudio.beautizydz.vrluxe`. Confirmer l'identifiant final souhaité avant publication ou migration Firebase. Ne pas le modifier au milieu des tests : cela change l'identité de l'application installée et les associations Firebase.

### P2 — Signature de production

Le build release reste non signé si le keystore et ses variables d'environnement ne sont pas fournis. C'est un comportement sûr pour le dépôt public, mais une procédure de signature privée et sauvegardée sera nécessaire avant distribution.

## 4. Décisions recommandées

1. Conserver `main` intact et utiliser la branche d'audit dédiée.
2. Ne pas refaire l'application en HTML : le dépôt Android est la base produit.
3. Ne pas migrer vers un backend PostgreSQL ou auto-hébergé maintenant. D'abord décider si Firebase Spark répond au besoin et au budget ; toute migration backend serait un chantier séparé.
4. Mettre à jour les documents de réservation afin qu'ils décrivent exactement le modèle B2 réellement présent.
5. Ajouter des tests d'intégration de bout en bout autour de la transaction B2 et de sa copie Room.
6. Obtenir la configuration Firebase locale auprès du propriétaire, sans jamais la committer.
7. Tester sur appareil avant de déclarer une fonctionnalité prête.

## 5. Ordre de travail proposé

- LOT10-A : mettre à jour la documentation et cartographier les écrans Android par rôle.
- LOT10-B : tests d'intégration B2 (réservation, concurrence, annulation, retry, Room).
- LOT10-C : revue des permissions professionnelles/établissement et matrice RBAC.
- LOT11 : configuration Firebase locale et validation sur projet de test dédié.
- LOT12 : parcours appareil OPPO A18 et préparation d'un APK debug installable.

## 6. Hors périmètre / non réalisé

- Aucun changement Kotlin/Compose.
- Aucun déploiement Firebase.
- Aucun APK généré ou installé dans ce lot.
- Aucun test sur OPPO A18 effectué.
- Aucun paiement, SMS, notification push ou hébergement de production activé.
- Aucun secret ni fichier de configuration privé ajouté au dépôt.

**Conclusion :** BEAUTIZY possède déjà une application Android substantielle et un socle de réservation Firestore transactionnel. Le travail prioritaire n'est pas une reconstruction, mais la réconciliation de la documentation, les tests de cohérence locale/distante, la validation des rôles et la mise en service contrôlée de Firebase.


## 7. LOT10-B — cohérence de la projection Firestore / Room

Travail ajouté sur cette branche après l'audit initial :

- `BeautizyDao.insertAppointmentIfAbsent` : nouvelle opération Room transactionnelle. Le ticket est recherché puis inséré dans la même transaction ; les callbacks répétés/concurrents ne créent plus de deuxième ligne locale.
- `BeautizyViewModel.recordConfirmedB2Booking` : les points de fidélité, la notification locale et l'opération de synchronisation ne sont produits que lorsque la projection Room est réellement créée. La tentative de projection Firestore reste réexécutable lors d'un rappel du même ticket.
- `FirestoreAppointmentsRepository.createAppointment` : l'identifiant du document de projection est désormais le ticket de réservation, au lieu d'un ID aléatoire. Une transaction lit le document avant création ; une répétition du même ticket et des mêmes champs d'identité devient un succès sans nouvelle écriture. Un ticket réutilisé pour une autre réservation ou un autre utilisateur est refusé.
- `BeautizyViewModel.cancelAppointment` : après validation de l'annulation par la transaction B2 (booking + agenda), le statut local Room est changé puis le document de compatibilité Firestore est mis à jour en CANCELLED. En cas d'échec de cette dernière projection, l'application signale que l'historique cloud reste à synchroniser.
- `Lot2dLifecycleTest` : test Room de répétition simple, de 16 callbacks concurrents et de préservation de doublons historiques.
- `firestore.test.js` : test émulateur du modèle de projection à ID stable, de la répétition idempotente, de l'annulation miroir et de l'isolation entre utilisateurs.
- `.github/workflows/android-ci.yml` : les branches `audit/**` déclenchent désormais le même workflow que `claude/**`, pour permettre la validation isolée de ce chantier.

### Limite restante

Room et Firestore ne partagent pas une transaction distribuée. Cette correction empêche les doublons lors d'une répétition du callback, mais ne garantit pas à elle seule une reprise automatique après arrêt brutal entre l'écriture locale et la projection distante. Pour cette garantie, un outbox durable avec état de livraison/retry doit être testé et raccordé au worker de synchronisation avant mise en production.

### Validation

Les modifications ont été poussées sur la branche isolée. La validation CI doit confirmer la compilation Kotlin, les tests Robolectric et les tests des règles Firestore sur émulateur. Aucun résultat de CI n'est déclaré vert tant qu'une exécution de ce commit n'a pas été récupérée.


## LOT10-C — Audit des permissions Professional / Establishment

### Matrice observée dans les règles actuelles

| Acteur / capacité | Établissement | Catalogue professionnels/services | Réservations / agenda |
|---|---|---|---|
| CUSTOMER (rôle absent ou explicite) | Lecture publique ; aucune écriture | Lecture publique | Créer sa réservation ; lire ses réservations ; annuler selon les règles B2 |
| PROFESSIONAL avec établissement dans `establishmentIds` | Modifier uniquement les établissements associés ; champs de réputation protégés | Aucune écriture directe ; catalogue réservé à ADMIN | Lire et gérer les réservations de son établissement ; agenda modifié uniquement dans l'opération atomique BOOK/RELEASE |
| PROFESSIONAL sans `establishmentIds` | Aucune écriture tenant | Aucune écriture | Aucun droit de gestion tenant |
| ESTABLISHMENT | Rôle non reconnu par les helpers d'autorisation actuels ; aucune écriture tenant | Aucune écriture | Aucun droit de gestion tenant |
| ADMIN actif | Écriture globale contrôlée par validation des champs | Créer / modifier ; suppression interdite | Gestion administrative selon les règles B2 |

### Conclusions et risques

- `ownsEstablishment()` exige actuellement le rôle `PROFESSIONAL` actif et l'identifiant d'établissement dans `roles/{uid}.establishmentIds`. Le compte professionnel sert donc aussi de détenteur opérationnel des droits de l'établissement.
- Il n'existe pas de modèle autonome `ESTABLISHMENT` avec propriétaire, membres, délégation ou gestion des employés. Lui donner des droits aujourd'hui serait une extension de sécurité non spécifiée.
- Les documents `professionals/{proId}` et `services/{serviceId}` sont lisibles publiquement et modifiables uniquement par ADMIN. Les suppressions sont refusées pour tous.
- Les agendas sont lisibles uniquement par utilisateur authentifié. Les écritures sont encadrées par l'opération de réservation ou d'annulation, avec vérification des cellules et du document de réservation dans le même batch.
- Les mises à jour d'établissement valident la forme complète du document. Le professionnel associé ne peut pas modifier `rating` ni `reviewCount`.
- Le schéma ne lie pas encore explicitement un UID à un `proId` individuel ; il autorise la gestion au niveau établissement via `establishmentIds`. Toute future gestion par professionnel individuel devra ajouter et tester ce lien.

### Tests de régression ajoutés

- Un rôle `ESTABLISHMENT` avec `establishmentIds` ne reçoit pas implicitement les droits d'écriture.
- Un rôle `PROFESSIONAL` sans `establishmentIds` ne peut pas modifier un établissement.
- Le professionnel lié conserve l'accès à son établissement, mais pas à un établissement tiers.
- Un compte `ESTABLISHMENT` ne peut pas modifier les documents professionnels ou services.

### Décision de sécurité

Aucun assouplissement des règles Firestore dans LOT10-C. Avant d'ajouter un rôle propriétaire d'établissement, définir le modèle de tenant (propriétaire UID, membres, professionnels, délégations, suspension, transfert et révocation), puis écrire les tests positifs et négatifs correspondants. Aucune règle n'a été déployée en production.


## LOT10-D — Audit Administration et opérations sensibles

### Matrice des opérations observées

| Opération | Contrôle applicatif | Persistance observée | Limite |
|---|---|---|---|
| Modération établissement | ADMIN + motif d'au moins 4 caractères | Room + journal Room + outbox | Aucun endpoint d'administration distant raccordé |
| Suspension / réactivation utilisateur | ADMIN ; motif désormais obligatoire | Room + journal Room + outbox | Ne modifie pas le compte Firebase Auth ni le rôle distant |
| Vérification / révocation du badge utilisateur | ADMIN ; motif désormais obligatoire | Room + journal Room + outbox | Ne prouve pas une vérification d'identité réelle |
| Ajout / activation de catégorie | ADMIN | Room + journal Room + outbox | Motif de décision pas encore obligatoire ; pas de publication distante |
| Lecture des journaux admin | ADMIN via contrôle local | Room | Journal modifiable/supprimable par un appareil compromis ; pas de preuve WORM |
| Restauration de sauvegarde locale | Validation du JSON ; remplacement destructif exige confirmation explicite ; l'appel ViewModel transmet maintenant la base Room pour transaction atomique | Room local | Fonction de restauration de données locales, pas une action d'administration serveur |

### Corrections réalisées dans LOT10-D

- Les fonctions `adminToggleUserStatus` et `adminToggleUserVerified` exigent maintenant un motif transmis au contrôle `checkAdminModerationAction`.
- L'écran Admin demande ce motif avant de confirmer la suspension/réactivation ou le changement de badge ; moins de quatre caractères ne permet pas de confirmer.
- Le motif est enregistré dans la ligne d'audit locale et inclus dans le résumé de l'opération outbox.
- L'appel applicatif de restauration transmet maintenant l'instance `BeautizyDatabase` à `BackupRestoreManager`, activant le `withTransaction` déjà prévu par le gestionnaire : une interruption/exception pendant une restauration ne laisse pas une restauration partielle.
- Les tests Robolectric couvrent : ADMIN autorisé avec motif valide, refus d'un motif vide ou trop court, refus d'un CUSTOMER, et refus d'un rôle ADMIN actif qui n'est pas dans la liste des rôles autorisés.
- Aucun appel de production Firebase Auth, aucun changement de rôle distant et aucune règle Firestore de production n'ont été ajoutés.

### Limites critiques avant mise en production

1. Les fonctions de modération écrivent actuellement dans Room et dans `sync_outbox`. Le gateway présent est `OfflineLocalSyncGateway` et annonce explicitement qu'aucun serveur distant n'est connecté. L'interface ne doit donc pas présenter ces opérations comme une suspension réelle d'un compte Firebase ou une validation nationale déjà publiée.
2. Le journal `admin_audit_logs` est local. Il n'est pas immuable, signé par un serveur ou centralisé ; il ne constitue pas une preuve juridique résistante à la compromission du téléphone.
3. Le changement de statut local d'un utilisateur ne révoque pas ses tokens Firebase Auth et ne désactive pas `roles/{uid}`. Il faut un backend de confiance pour appliquer ces effets de manière atomique et traçable.
4. L'ajout et l'activation des catégories restent des opérations locales sans motif obligatoire. Leur publication distante et leur contrôle de doublon doivent être conçus avant activation multi-appareils.
5. Le rôle ADMIN côté Firestore reste accordé hors client ; les écritures des documents `roles/{uid}` sont refusées depuis l'application. Ne pas créer d'écran client permettant de s'auto-attribuer ADMIN.
6. Les catégories nationales restent locales et leurs changements n'exigent pas encore de motif administratif. Cette exigence doit être ajoutée avant la publication multi-appareils.

### Décision LOT10-D

Les actions locales de suspension/vérification sont mieux tracées et protégées par un motif, mais la console nationale ne doit pas être considérée comme opérationnelle en production tant que l'API d'administration, la révocation distante, le journal central append-only et la synchronisation idempotente ne sont pas implémentés et testés. Aucun déploiement ni fusion vers `main`.


## LOT10-E — Préparation de l'administration centralisée

### Décision technique et contrainte de coût

Le dépôt configure actuellement Firestore sur un chemin documenté Spark et le commentaire historique de réservation précise « no Cloud Functions ». Le budget projet est de 0 DA. LOT10-E n'ajoute donc pas Cloud Functions, Cloud Run, un service hébergé ni un déploiement payant. Aucun compte de service ni secret n'est présent dans le dépôt.

Cette décision évite de livrer une API fictive ou de créer une dépendance payante non autorisée. Le backend Admin SDK reste à construire après décision explicite sur l'hébergement et son coût.

### Modifications effectives

1. `firestore.rules` : ajout de `admin_audit_logs/{logId}`. Les utilisateurs ADMIN actifs peuvent lire les entrées ; tous les clients, même ADMIN, sont refusés en création, modification et suppression. Le backend Admin SDK sera le seul écrivain privilégié prévu.
2. `firestore.test.js` : test LOT10-E couvrant la lecture ADMIN, le refus CUSTOMER/PRO/non authentifié, le refus d'écriture/modification/suppression par un ADMIN client et la perte de lecture après désactivation du rôle ADMIN.
3. `docs/ADMIN_API_CONTRACT.md` : contrat de l'API, vérification du Firebase ID token, contrôle du rôle serveur, opérations, idempotence, journal central, suspension sous forme de saga récupérable, erreurs et étapes de migration Android.

### Contrôles de conception obligatoires

- L'UID acteur provient uniquement du token vérifié ; jamais du corps HTTP.
- L'ADMIN est contrôlé sur `roles/{uid}` côté serveur avec `active == true`.
- Les documents de rôles ne sont jamais modifiables depuis Android.
- Le journal central est append-only pour les clients et lisible uniquement par ADMIN actif.
- La suspension doit coordonner le verrouillage Firestore et Firebase Auth ; ces deux systèmes ne partagent pas de transaction, donc une opération idempotente avec reprise est obligatoire.
- L'API doit empêcher la révocation du dernier ADMIN actif et refuser les demandes rejouées avec le même identifiant mais un contenu différent.

### Limites et statut

- Le backend Admin SDK et les endpoints HTTP ne sont pas encore implémentés.
- La suspension/réactivation réelle Firebase Auth n'est pas encore reliée à l'application.
- Le catalogue national et les décisions de modération ne sont pas encore publiés par un serveur.
- Android conserve le comportement local honnêtement signalé.
- La règle d'audit et son test sont versionnés, mais doivent encore être validés par CI.
- Aucune règle n'a été déployée, aucun service distant créé, aucune donnée de production modifiée et aucun merge vers `main`.

**Statut LOT10-E : contrat d'architecture préparé + contrôle d'accès du journal central implémenté ; backend distant non implémenté/non déployé.**


## LOT10-F — Noyau local des opérations administratives

### Modifications effectives

1. Ajout de `admin-backend/src/admin-operation.js`, module Node.js sans dépendance externe qui normalise une demande administrative, limite les actions à une liste explicite, exige un UUID v4 et un motif de 4 à 500 caractères, rejette les champs d'audit réservés au serveur et calcule une empreinte SHA-256.
2. Ajout de `admin-backend/test/admin-operation.test.js` : tests des entrées invalides, de l'idempotence, du conflit en cas de réutilisation d'une clé avec un autre contenu, et des transitions terminales.
3. Ajout de `admin-backend/README.md` qui définit précisément les capacités et les limites du module.
4. Extension de `.github/workflows/android-ci.yml` par un job isolé `Admin domain invariants (local only)` exécutant les tests Node intégrés sans Firebase, sans secrets et sans service distant.

### Invariants testés

- Un requestId identique et une empreinte identique retournent l'opération existante sans créer une deuxième opération.
- Le même requestId associé à un contenu différent est refusé.
- Seules les actions administratives explicitement énumérées sont acceptées.
- Le client ne peut pas fournir actorUid, actorRole, createdAt, completedAt, status ou result dans les données métier.
- Une opération passe de PENDING à SUCCEEDED ou FAILED ; un état terminal ne peut pas être réécrit par une autre transition.
- Une répétition identique d'une transition terminale est sans effet.

### Limites critiques

Ce noyau est un composant de domaine local, pas une API ni une barrière de sécurité autonome. Il ne vérifie pas le Firebase ID token, ne lit pas le rôle ADMIN, ne persiste rien dans Firestore, ne désactive pas Firebase Auth et ne reprend pas les opérations après crash. Le backend de confiance devra intégrer ces invariants avec des transactions persistantes et une saga durable.

### Validation

Le job CI dédié est ajouté, mais sa validation sur le commit final reste en attente de l'exécution GitHub Actions. Les résultats des anciens runs ne valident pas ce code. Aucun déploiement, secret, service payant ou merge vers `main`.

**Statut LOT10-F : noyau de domaine et tests ajoutés ; validation CI en attente ; aucun backend distant opérationnel.**


## LOT10-G — Premier adaptateur HTTP Firebase Admin (émulateurs uniquement)

### Code ajouté

- `admin-backend/src/admin-http.js` : serveur HTTP Node natif avec `GET /health` et `POST /v1/admin/users/:uid/suspend`.
- `admin-backend/src/index.js` : point d'entrée Firebase Admin SDK qui refuse de démarrer si les émulateurs Auth et Firestore ne sont pas configurés ou si l'ID projet ne commence pas par `demo-`. Écoute uniquement sur `127.0.0.1`.
- `admin-backend/package.json` : dépendance isolée `firebase-admin` version 13.4.0.
- `admin-backend/test/admin-http.test.js` : smoke test HTTP local du health-check et du refus de route inconnue.
- CI : installation isolée des dépendances du backend et exécution des tests du package.

### Contrôles du flux de suspension

- Vérification du Firebase ID token avec contrôle de révocation.
- UID acteur issu exclusivement du token vérifié.
- Contrôle du rôle ADMIN actif avant traitement et nouvelle vérification dans la transaction.
- Refus de l'auto-suspension et protection contre la suspension du dernier ADMIN actif.
- Réservation idempotente dans `admin_operations` ; une même clé avec une autre empreinte est refusée.
- Verrouillage du rôle Firestore avant désactivation Firebase Auth (fail closed).
- En cas d'échec Auth, le compte reste verrouillé côté règles et l'opération reste PENDING ; répétition de la même requête peut reprendre l'étape Auth.
- Création du document `admin_audit_logs/{requestId}` seulement après succès, sans mise à jour ultérieure du document d'audit.

### Limites et risques résiduels

Ce n'est pas un service de production. Le point d'entrée est explicitement bloqué hors émulateurs. Le flux n'a pas encore de worker durable, de limitation de débit, de validation App Check, de politique complète de reprise/compensation, ni de tests d'intégration Auth+Firestore Emulator. Les routes de réactivation, attribution/révocation de rôles, modération, catalogue et pagination d'audit ne sont pas implémentées. Le client Android n'est pas connecté.

### Validation

La CI doit encore valider le package et les changements sur le commit final. Aucun secret, compte de service, projet Firebase réel, déploiement, dépense ou merge vers `main`.

**Statut LOT10-G : adaptateur backend de suspension écrit et verrouillé en mode émulateur ; non validé en intégration et non prêt pour production.**


### Complément LOT10-G — Tests HTTP de refus

Deux tests HTTP supplémentaires couvrent maintenant le refus d'un token invalide/révoqué avant tout accès Firestore et le refus d'un utilisateur authentifié qui ne possède pas le rôle ADMIN actif. Ces tests utilisent des dépendances simulées et ne remplacent pas encore les tests d'intégration avec les émulateurs Auth et Firestore.

Le workflow CI installe le package isolé `admin-backend` puis exécute l'ensemble de ses tests Node. La validation du dernier commit reste à obtenir.


## LOT10-H — Reprise des suspensions en attente

### Correctif de traçabilité

Le flux HTTP conserve désormais l'UID de l'administrateur initiateur dans l'opération réservée. Si un autre ADMIN reprend la même requête, le journal garde l'initiateur d'origine et ajoute `completedByUid` pour distinguer l'exécutant de la reprise. Cela évite une attribution d'action trompeuse.

### Worker de reprise ajouté

- `admin-backend/src/pending-suspension-worker.js` : primitive de traitement par lots (1 à 100 opérations) des seules opérations `PENDING` de type `USER_SUSPEND`.
- Répète `Firebase Auth updateUser(disabled: true)`, opération idempotente.
- Finalise ensuite l'opération dans une transaction Firestore et crée un journal immuable si celui-ci n'existe pas.
- Si Firebase Auth échoue, l'opération reste `PENDING`; aucune entrée de succès n'est écrite.
- Une opération déjà terminée est ignorée.
- Une erreur sur une opération n'interrompt pas le lot ; elle est rapportée avec un code d'erreur sans divulguer de données sensibles.

### Tests ajoutés

`admin-backend/test/pending-suspension-worker.test.js` vérifie la reprise, l'attribution originale, l'absence de faux succès en cas d'échec Auth, l'absence de double journal et l'idempotence d'une opération terminée.

Le script `npm test` existant inclut automatiquement ces tests. Le job CI doit les exécuter avec les autres tests du package.

### Limites

Le worker est une fonction appelable par un futur ordonnanceur de confiance, pas un ordonnanceur lui-même. Il n'est pas encore déclenché automatiquement, et aucune intégration réelle aux émulateurs n'a été exécutée. Il ne traite que les suspensions. Aucune route Android ou production n'est connectée.

**Statut LOT10-H : primitive de reprise et tests ajoutés ; validation CI du commit final en attente.**


## LOT10-I — Réactivation sécurisée d'un compte

### Endpoint

`POST /v1/admin/users/:uid/reactivate`

### Ordre de sécurité

1. Vérifie le token Firebase et le rôle ADMIN actif.
2. Réserve une opération idempotente et un verrou `pendingAdminOperationId` dans le document de rôle.
3. Active Firebase Auth (`disabled: false`) pendant que le rôle Firestore reste inactif.
4. Revalide l'administrateur, le verrou et l'empreinte de l'opération dans une transaction.
5. Réactive le rôle Firestore et crée une entrée d'audit immuable.

En cas d'échec Auth, le rôle reste inactif, l'opération reste PENDING et le verrou empêche une deuxième opération concurrente. Une reprise doit réutiliser le même requestId et le même contenu. Si Auth a été activé mais que la transaction finale échoue, le rôle reste inactif et la reprise peut terminer la transaction.

### Tests

- Réactivation réussie : activation Auth, activation du rôle et journal d'audit.
- Échec Auth : rôle toujours inactif, opération PENDING, aucun audit de succès.

### Limites

Aucune attribution/révocation de rôle ADMIN ou de rôle métier n'est encore exposée par l'API. Aucun test Auth+Firestore Emulator réel, déploiement ou branchement Android n'a été effectué.

**Statut LOT10-I : endpoint de réactivation et tests simulés ajoutés ; CI du commit final en attente.**


## LOT10-J — Gestion transactionnelle des rôles

### Modèle confirmé

Les seuls rôles persistés autorisés par `docs/ROLES_ADMIN.md` sont `PROFESSIONAL`, `MERCHANT` et `ADMIN`. `CUSTOMER` reste implicite. Les portées tenant restent des données distinctes : `establishmentIds` et `merchantShopIds`.

### Endpoint ajouté

`PUT /v1/admin/users/:uid/roles`

Corps attendu : `requestId`, `reason`, `expectedVersion` (facultatif), et `data: { operation: GRANT|REVOKE, role: PROFESSIONAL|MERCHANT|ADMIN }`.

- Refuse les changements de rôle sur son propre UID.
- Refuse les rôles inconnus et les documents de rôle mal formés.
- Revalide l'ADMIN actif dans la transaction.
- Protège le dernier ADMIN actif.
- Vérifie `expectedVersion` lorsqu'il est fourni et incrémente `adminVersion`.
- Préserve `active`, `establishmentIds` et `merchantShopIds` ; accorder un rôle ne réactive jamais un compte suspendu.
- Écrit la mutation, l'opération idempotente et un audit `before/after` immuable dans la même transaction Firestore.

### Tests ajoutés

`admin-backend/test/admin-role-management.test.js` couvre l'attribution, la révocation ciblée, le dernier ADMIN, l'auto-modification, le refus de CUSTOMER et la préservation d'un compte suspendu.

### Limites

Tests simulés uniquement à ce stade. Les tests d'intégration Auth+Firestore Emulator, la planification des reprises, les rôles branchés à l'interface Android, la gestion des associations tenant et le déploiement restent à faire.

**Statut LOT10-J : handler et tests simulés ajoutés ; CI du commit final en attente.**

- Avant mutation, le handler vérifie aussi l'existence du compte cible dans Firebase Auth et refuse toute attribution à un compte Auth désactivé. Ce contrôle n'active jamais le compte.


## LOT10-K — Modération administrative des établissements

### Modèle observé et décision

L'écran Android utilise les états `PENDING`, `VERIFIED` et `SUSPENDED`. Les établissements publics Firestore sont décrits par `FirestoreEstablishmentDoc` et ne possèdent pas de champ de modération. Les données de modération de l'écran national sont actuellement locales à Room.

Pour ne pas modifier la structure du profil public ni confondre les données de démo Room avec les vrais documents Firestore, le backend écrit l'état de décision dans une collection distincte : `establishment_moderation/{establishmentId}`.

### Endpoint ajouté

`POST /v1/admin/establishments/:id/moderation`

- Authentifie l'acteur et revalide le rôle ADMIN actif dans la transaction.
- Vérifie que le document public `establishments/{id}` existe.
- N'accepte que `PENDING`, `VERIFIED`, `SUSPENDED` et un motif obligatoire.
- Vérifie `expectedVersion` lorsqu'il est fourni, puis incrémente la version.
- Écrit l'état de modération séparé, l'opération idempotente et le journal immuable avant/après dans une transaction Firestore.
- Ne modifie pas le profil public et ne prétend pas vérifier les documents réglementaires : il enregistre la décision de l'administrateur.

### Tests ajoutés

Huit tests HTTP simulés couvrent la validation et la traçabilité, les états/champs interdits, l'établissement inexistant, la version obsolète, le rôle ADMIN inactif, les enregistrements mal formés et l'idempotence (y compris le refus de réutiliser une clé avec un autre contenu).

### Limites

Le client Android n'est pas connecté à cette route. Les documents de modération ne sont pas encore intégrés aux lectures publiques ni à l'écran national. Aucun test Auth+Firestore Emulator réel n'a été exécuté. Les contrôles de pièces justificatives et les politiques de recours restent à concevoir.

**Statut LOT10-K : endpoint et tests simulés ajoutés ; validation CI du commit final en attente.**


## LOT10-L — Tests d'intégration Firebase Auth + Firestore Emulator

### Ajouts

- Nouveau fichier `admin-backend/test/admin-emulator.integration.test.js`.
- Démarrage de l'application Admin SDK sur un projet strictement `demo-beautizy-admin`, sans compte de service.
- Authentification réelle via l'émulateur Auth et vérification des ID tokens par le serveur HTTP.
- Trois scénarios d'intégration : modération avec transaction et audit, refus d'un utilisateur non ADMIN, suspension puis réactivation avec vérification de l'état Auth et Firestore.
- Configuration locale de l'émulateur Auth sur `127.0.0.1:9099`.
- Commande racine `npm run test:admin-emulator`.
- Job CI séparé `Admin integration (Auth + Firestore emulators)`.

### Limites de validation

Le code des tests et le job CI sont ajoutés. Le premier workflow de cette révision est encore en attente ; aucune réussite d'exécution n'est revendiquée à ce stade. Les tests utilisent uniquement des comptes et documents synthétiques dans les émulateurs. Aucun environnement Firebase de production n'est ciblé.

**Statut LOT10-L : suite d'intégration et automatisation CI ajoutées ; résultat d'exécution en attente.**


## LOT10-M — Gestion serveur du catalogue national

### Modèle observé

L'écran national manipule `AdminCategoryEntity` avec les champs `id`, `nameFr`, `nameAr`, `nameEn`, `isActive` et `sortOrder`. Les modifications existantes sont locales à Room et ajoutent des opérations à la Sync Outbox. Aucune collection Firestore de catégories nationales n'était définie par le modèle examiné.

### Endpoint ajouté

`PUT /v1/admin/categories/:id`

- Création ou mise à jour dans `admin_categories/{id}`.
- Validation stricte des trois noms, du booléen `isActive` et de `sortOrder`.
- `expectedVersion` obligatoire, avec incrément de version.
- Vérification du rôle ADMIN actif dans la transaction.
- Opération idempotente et journal d'audit immuable avant/après dans la même transaction.
- Refus des documents existants mal formés et des versions obsolètes.

### Tests

Cinq tests HTTP simulés couvrent création, modification, versions obsolètes, document mal formé, entrées invalides et idempotence. Le test d'intégration Firebase couvre aussi création puis désactivation d'une catégorie dans les émulateurs.

### Limites

Le client Android continue d'utiliser Room et la Sync Outbox. La nouvelle collection `admin_categories` n'est pas encore branchée à `BeautizyCatalog`, aux filtres publics ou à l'écran Admin. Aucune publication visible par les clients n'est revendiquée.

**Statut LOT10-M : endpoint serveur, tests simulés et scénario Auth+Firestore Emulator ajoutés ; CI en attente de validation.**


## LOT10-N — Consultation paginée des journaux d'audit

- Route `GET /v1/admin/audit`, protégée par vérification du token Firebase et du rôle ADMIN actif.
- Pagination par curseur opaque, tri chronologique décroissant avec départage par ID.
- Filtres exacts : action, acteur, type/cible, statut et bornes de date ISO.
- Limite de page 1–100, balayage plafonné à 1 000 documents par requête.
- Projection de sortie sur une liste blanche de champs ; aucune mutation d'audit n'est exposée.
- Test HTTP : un token invalide est rejeté avant toute lecture Firestore.
- Test Firebase Emulator : pagination, filtre acteur et filtre action sur de vrais documents Firestore synthétiques.

**Limite :** aucun test de charge ni contrôle de débit n'est ajouté ; les index Firestore requis par le tri doivent être vérifiés lors de l'exécution sur l'émulateur et avant tout déploiement.


## LOT10-O — Protection des requêtes administratives

### Limitation de débit

- Fenêtre fixe en mémoire par IP et par UID ADMIN vérifié.
- Valeurs par défaut : 120 requêtes/IP et 60 requêtes/administrateur sur 60 secondes.
- Variables : `ADMIN_RATE_WINDOW_MS`, `ADMIN_RATE_IP_LIMIT`, `ADMIN_RATE_UID_LIMIT`.
- Réponse HTTP 429 avec `Retry-After`.
- Nettoyage des anciennes entrées lorsque la table dépasse 10 000 clés.

### App Check

- Option `REQUIRE_APP_CHECK=true`.
- Vérification de `X-Firebase-AppCheck` par Firebase Admin avant la vérification du token Firebase Auth.
- Refus fail-closed si le jeton manque ou est invalide ; refus au démarrage si le vérificateur n'est pas configuré.
- L'environnement emulator-only garde cette option désactivée par défaut, car les émulateurs Auth/Firestore ne fournissent pas de jetons App Check.

### Tests ajoutés

Quatre tests unitaires : dépassement de quota IP et Retry-After, quota UID avant lecture Firestore, refus d'un App Check absent ou invalide et refus de démarrer sans vérificateur.

### Limites

Le limiteur est en mémoire et par processus ; une production multi-instance devra utiliser un proxy/API gateway ou un stockage partagé avec quotas atomiques. Les tests App Check utilisent un vérificateur simulé : un vrai jeton et une validation sur environnement de staging restent nécessaires. Aucun déploiement n'est effectué.

**Statut LOT10-O : garde-fous locaux ajoutés ; CI en attente de validation.**


## LOT10-P — Concurrence, idempotence et pagination

### Tests Emulator ajoutés

1. **Idempotence concurrente :** deux requêtes simultanées identiques de création de catégorie, avec le même requestId, doivent laisser une catégorie en version 1 et une seule opération/audit.
2. **Conflit optimiste :** deux modifications concurrentes avec le même expectedVersion doivent produire exactement un succès et un HTTP 409 ; la catégorie passe uniquement à la version 2.
3. **Pagination à horodatages égaux :** quatre entrées d'audit ayant le même createdAt sont parcourues par pages de deux ; aucun doublon ni perte, ordre secondaire déterministe par ID.
4. **Curseur invalide :** les caractères hors base64url et les encodages non canoniques sont rejetés avant la lecture de la collection d'audit.

### Durcissement du curseur

Le décodage du curseur vérifie désormais l'alphabet base64url et le réencodage canonique, en plus de contrôler l'identifiant de document et l'existence de l'entrée d'audit.

### Statut

Les scénarios sont ajoutés aux tests unitaires et Firebase Emulator. **Non validés tant que la CI du commit courant n'est pas terminée avec succès.** Aucun déploiement, aucune fusion dans main.

5. **Protection du dernier ADMIN :** deux administrateurs actifs tentent simultanément de se suspendre l'un l'autre. Le résultat attendu est exactement un succès HTTP 200 et un refus HTTP 403 ; une identité Auth et son rôle Firestore doivent rester actifs.

## Addendum — Validation consolidée du 9 décembre 2026

Le run GitHub Actions **#208** (commit `2b55886cf48a5f8443218fea01e697e1c906f7f5`, tentative 2) est terminé avec la conclusion **success**. Les quatre jobs sont verts :

- Build Android : `assembleDebug`, compilation Release, tests JVM/Robolectric et Lint.
- Schéma de synchronisation : validation JSON Schema Draft 2020-12 et tests des règles Firestore sur émulateur.
- Intégration Admin : Firebase Auth + Firestore Emulator.
- Invariants du domaine Admin : tests locaux Node.js.

Le premier échec Android du même run était une erreur de résolution du plugin Gradle Kotlin Compose ; le relancement du job a réussi sans changement de version Kotlin ni modification de code pour contourner cette erreur.

Cette validation confirme uniquement les contrôles automatisés exécutés en CI. Elle ne prouve pas un déploiement Firebase, une connexion à un backend de production, une livraison distante de l'outbox, une signature de production, ni un test physique sur OPPO A18. Aucun merge vers `main` n'a été effectué ; `main` reste sur `913158a6a500cd932b8ec5a9cb7b44d620b1c0ba`.
