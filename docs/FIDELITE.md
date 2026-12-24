# Carte de fidélité offerte aux salons inscrits

BEAUTIZY offre à chaque salon et boutique inscrits une carte de fidélité digitale, gratuite.
Tout reste sur le serveur BEAUTIZY (PocketBase, en Algérie) : aucun service extérieur.

## Côté professionnel
Dans l'espace Pro ou Commerçant, la carte « Carte de fidélité » ouvre les réglages :
- **Proposer la carte à mes clientes** (oui / non) ;
- **nombre de passages** pour la récompense, de 3 à 20 (6 par défaut) ;
- **récompense** en texte libre : « Brushing offert », « -20 % sur un soin »…

Le salon doit d'abord être publié sur le serveur. En dessous, la liste des cartes des clientes,
celles qui ont une récompense prête en premier, avec le bouton **Récompense donnée** (après
confirmation, la récompense est retirée de la carte).

## Comment la cliente gagne des tampons
- **Salon** : dans « Demandes des clientes », un rendez-vous confirmé propose **Venue effectuée** le
  jour du rendez-vous ou après. Chaque venue effectuée ajoute un tampon.
- **Boutique** : chaque commande marquée **remise** ajoute un tampon.
- Au nombre de passages choisi, la cliente gagne la récompense et sa carte repart à zéro.
- Si le salon désactive sa carte, les cartes déjà commencées restent visibles, mais plus aucun
  tampon n'est ajouté.

Seul le serveur ajoute des tampons : ni la cliente ni le salon ne peuvent les changer à la main.

## Côté cliente
- Sur la fiche d'un salon qui propose la carte : « Carte de fidélité · 6 visites = Brushing offert ».
- Dans « Mes réservations et commandes », le bouton **Mes cartes de fidélité** montre une carte par
  salon, avec les tampons et la récompense prête à montrer au salon.

## Côté serveur
- Migration `server/pocketbase/pb_migrations/1766700000_beautizy_fidelite.js` : champs
  `loyaltyOn`, `loyaltyStamps`, `loyaltyReward` du salon, état `DONE` des rendez-vous, collection
  `loyaltyCards` (lecture par la cliente et le salon ; création et tampons par le serveur seulement ;
  le salon peut seulement marquer une récompense comme donnée ; pas de suppression).
- Hooks `server/pocketbase/pb_hooks/fidelite.pb.js` et `fidelite.js`, et le hook de mise à jour de
  `reservations_commandes.pb.js` qui ajoute le tampon.
- Test : `server/pocketbase/tests/fidelite_contract.mjs`, lancé par le CI.

Pour l'utiliser sur le PC de test : remplacer les dossiers `pb_migrations` et `pb_hooks` par ceux du
nouveau dossier serveur, puis relancer `2-Demarrer-le-serveur.bat`. Les données existantes sont gardées.

## Pour plus tard (non fait)
- Relance des clientes qui ne reviennent plus, envoi des créneaux libres ou des nouveautés :
  aucun message n'est envoyé aux clientes pour l'instant.
- Tampon pour une cliente venue sans réserver dans l'appli (par exemple en scannant un code au salon).
