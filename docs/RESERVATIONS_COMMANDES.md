# Fiches réservées aux membres, réservation et achat directs

## Ce que voit un visiteur sans compte
- Les listes et la carte montrent qu'un établissement existe : son nom, son activité (icône), sa commune et, sur sa fiche, sa photo principale.
- Tout le reste est réservé aux membres : prestations et prix, produits, photos, équipe, horaires, adresse, téléphone, itinéraire.
- À la place, une carte « Réservé aux membres » propose « Créer mon compte » ou « J'ai déjà un compte ».
- Réserver (y compris depuis le profil d'une coiffeuse ou une ancienne réservation) et passer commande au panier demandent aussi un compte.

## Ce que voit une cliente inscrite
Sur la fiche du salon et sur la carte (en touchant une épingle) :
- adresse, téléphone, horaires, boutons Appeler et Itinéraire ;
- les prestations avec durée et prix, et un bouton **Réserver** pour chacune ;
- les produits avec prix, stock, quantité (− / +) et un bouton **Commander** ;
- un bouton « Mes réservations et commandes » (aussi dans l'onglet Rendez-vous).

Les établissements de la base nationale qui ne sont pas encore inscrits sur BEAUTIZY n'ont ni prestations ni produits en ligne : la carte le dit et propose de les appeler.

## Réserver
Jour (14 prochains jours), heure souhaitée (9 h – 18 h 30), nom, téléphone et un message facultatif. La demande arrive **en attente** chez le salon, qui la confirme ou la refuse. La cliente paie au salon, en espèces.

## Acheter
Retrait en boutique ou livraison (wilaya, commune, adresse). **Paiement en espèces** au retrait ou à la livraison : rien n'est payé dans l'appli. La boutique appelle pour confirmer et annoncer les frais de livraison.

## Côté professionnel
Dans l'espace Pro ou Commerçant, la carte « Demandes des clientes » affiche le nombre de demandes en attente et ouvre la liste, avec le nom et le téléphone de la cliente :
- rendez-vous : Confirmer, Refuser, puis Annuler si besoin ;
- commandes : Confirmer, Refuser, puis « Marquer comme remise » ou Annuler.

## Côté serveur (PocketBase, sur le PC en Algérie)
- Migration `server/pocketbase/pb_migrations/1766600000_beautizy_reservations_commandes.js` : collections `salonBookings` et `salonOrders`. Lecture par la cliente et par le propriétaire du salon seulement ; aucune suppression depuis l'appli.
- Hooks `server/pocketbase/pb_hooks/reservations_commandes.pb.js` et `reservations_commandes.js` : le serveur vérifie le salon (demande pro encore validée, réservations ouvertes), la prestation ou les produits (disponibles, en stock), la date (aujourd'hui à 60 jours), le téléphone, au plus 5 demandes en attente par salon et par cliente. Il remplit lui-même le nom de la prestation, les prix et le total : l'appli n'envoie que des identifiants. Seul le statut peut changer ensuite, dans le sens permis à chacun.
- Test : `server/pocketbase/tests/reservations_commandes_contract.mjs` (50 vérifications), lancé par le CI.

Pour l'utiliser sur le PC de test : remplacer les dossiers `pb_migrations` et `pb_hooks` par ceux du nouveau dossier serveur, puis relancer `2-Demarrer-le-serveur.bat`. Les données existantes sont gardées.
