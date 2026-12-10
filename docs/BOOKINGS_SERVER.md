# Réservations serveur — modèle B2 actuel

Dernière réconciliation : 2026-12-09.

> Ce document décrit le code B2 actuellement présent dans l'application. Il remplace la description historique du premier modèle `slots/{slotId}` écrit par batch. Les règles Firestore et le code doivent rester synchronisés.

## Statut réel

- Le code Android contient `B2BookingEngine` et `FirestoreB2BookingGateway`.
- Le catalogue B2 est chargé depuis Firestore ; le parseur écarte les documents mal formés et ne les remplace pas par le catalogue codé en dur.
- La réservation B2 est écrite dans Firestore via une transaction qui relit l'agenda, vérifie les cellules disponibles, puis écrit le document de réservation et met à jour l'agenda dans la même transaction.
- Après confirmation B2, le ViewModel maintient une projection locale Room pour l'affichage/historique et une projection de compatibilité sous `users/{uid}/appointments/{ticketCode}` pour les écrans qui consomment encore l'ancien flux. Ces projections ne remplacent pas la réservation B2 et ne sont pas la source de vérité métier.
- Les règles Firestore et leurs tests sont présents dans le dépôt. Leur déploiement sur un projet Firebase réel n'est pas établi par ce dépôt.
- Le fichier `app/google-services.json` est volontairement absent du dépôt public. La configuration Firebase locale doit être fournie séparément et ne doit jamais être commitée.

## Modèle Firestore B2

Chemins documentés dans `B2Booking.kt` et `FirestoreB2BookingGateway.kt` :

- `establishments/{estId}/professionals/{proId}` : profil du professionnel, services pris en charge, horaires hebdomadaires, exceptions et état actif.
- `establishments/{estId}/services/{serviceId}` : prestation, durée, prix en DZD et rituels éventuels.
- `establishments/{estId}/agendas/{proId}_{date}` : chaîne `cells` de 288 cellules de cinq minutes (fuseau `Africa/Algiers`) et champ `lastOp`.
- `establishments/{estId}/bookings/{bookingId}` : réservation, client, professionnel, prestation, date, heure, durée, prix, statut et horodatages serveur.

Le moteur limite la réservation à une fenêtre de 30 jours, vérifie que le professionnel réalise la prestation, que la durée tient dans ses heures de travail et que le créneau est encore futur et disponible. Les créneaux proposés sont espacés de 15 minutes ; la grille interne est de cinq minutes.

## Garanties du chemin de réservation

1. L'utilisateur doit être authentifié.
2. Le moteur prépare la réservation à partir du catalogue distant et de l'agenda du professionnel.
3. La passerelle relit l'agenda dans une transaction Firestore.
4. Si les cellules sont déjà occupées ou si l'agenda est invalide, la réservation est refusée.
5. Sinon, le document de réservation et l'agenda sont écrits atomiquement.
6. Les règles Firestore contrôlent la cohérence de l'opération avec `getAfter/existsAfter`.
7. En cas de perte réseau après tentative de commit, le moteur vérifie si la réservation existe avant de déclarer un échec réseau.

L'annulation B2 doit également libérer les cellules de l'agenda et mettre à jour le statut de réservation selon les règles. Une réservation confirmée côté serveur ne doit jamais être présentée comme confirmée si le résultat réseau reste incertain.

## Rôles et administration du catalogue

- Les rôles sont lus dans `roles/{uid}`. Le client ne peut pas créer, modifier ou supprimer ces documents.
- Un document absent, inactif ou illisible ne donne pas de rôle privilégié ; le repli applicatif est CUSTOMER uniquement.
- Dans les règles actuellement versionnées, la création et la modification des documents `professionals` et `services` sont réservées à ADMIN.
- Les règles permettent les opérations d'agenda associées à une réservation B2 valide ; cela ne constitue pas encore une API complète de gestion autonome des horaires par le professionnel.

Toute évolution des permissions doit être accompagnée d'une matrice RBAC et de tests positifs/négatifs sur l'émulateur Firestore. Ne jamais élargir les règles à partir du seul contrôle d'interface Android.

## Ancien modèle : à ne pas réutiliser pour les nouvelles réservations

L'ancien schéma `establishments/{estId}/slots/{slotId}` et la création historique par batch sont conservés dans certaines fonctions/règles pour compatibilité avec des documents existants. Les règles ferment la création de nouvelles réservations selon l'ancien modèle. Ne pas ajouter de nouveau code client sur ce schéma.

## Projections de compatibilité Room / historique

- Room utilise le `ticketCode` pour empêcher l'insertion répétée d'une même réservation B2 dans l'historique local ; les doublons historiques déjà présents ne sont pas supprimés.
- La projection Firestore historique utilise désormais le ticket comme ID de document et une transaction de lecture-avant-création. Une nouvelle tentative du même ticket ne crée pas un document aléatoire supplémentaire ; un ticket réutilisé pour une autre identité de réservation est refusé.
- Les points de fidélité, la notification locale et l'entrée de synchronisation locale ne sont générés que lors de la première insertion Room.
- Lors d'une annulation B2, le serveur libère d'abord les cellules et passe le booking à CANCELLED dans une transaction ; ensuite Room est mis à jour, puis la projection `users/{uid}/appointments/{ticketCode}` est passée à CANCELLED. Un échec de cette dernière mise à jour est signalé à l'utilisateur.
- Ces opérations Room et Firestore ne forment pas une transaction distribuée. Un outbox durable avec reprise automatique reste nécessaire pour garantir la livraison après arrêt brutal de l'application.

## Validation encore nécessaire

- Exécuter les tests des règles sur émulateur après chaque modification des règles.
- Ajouter/maintenir des tests d'intégration pour deux clients concurrents, annulation, reprise après timeout et idempotence.
- Vérifier la cohérence de la projection Room après confirmation distante, redémarrage, nouvelle tentative et annulation.
- Valider le parcours sur appareil Android réel avec une configuration Firebase de test dédiée.
- Confirmer séparément quel projet Firebase est ciblé et si les règles de ce commit y sont déployées.

## Sécurité opérationnelle

Aucun déploiement Firebase n'est autorisé par ce document. Avant tout déploiement : confirmer explicitement le projet cible, sauvegarder les règles distantes existantes, examiner le diff et obtenir l'accord du propriétaire. Ne jamais ajouter de configuration privée, secret ou keystore au dépôt public.
