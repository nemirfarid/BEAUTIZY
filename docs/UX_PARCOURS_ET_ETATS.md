# Parcours et états des écrans (BEAUTIZY)

Règles communes pour que chaque écran dise toujours où en est la cliente ou le pro,
et comment s'en sortir. Elles complètent la direction artistique (couleurs, polices),
qui est traitée à part.

## Parcours principaux

| Parcours | Étapes | Informations minimales à l'écran |
|---|---|---|
| Cliente : trouver un salon | Carte ou liste → fiche → prestations | Nom, activité, commune ; le reste après inscription |
| Cliente : réserver | Prestation → jour → heure → nom et téléphone → envoyer | Prix, durée, « paiement au salon, en espèces » |
| Cliente : commander | Produits et quantités → retrait ou livraison → envoyer | Total estimé, mode de paiement en espèces |
| Cliente : suivre | Mes demandes, Mes cartes de fidélité | Statut de chaque demande, tampons |
| Pro : répondre | Demandes des clientes → confirmer, proposer une autre heure, marquer « Venue effectuée » | Jour, heure, prestation, téléphone de la cliente |
| Pro : fidélité | Carte de fidélité → réglage → cartes des clientes | Nombre de tampons, récompense |

## Les quatre états

1. **Chargement** : le bouton qui lance le chargement passe à « Chargement… » et se désactive.
2. **Vide** : une phrase qui dit pourquoi c'est vide et quoi faire ensuite (jamais un écran blanc).
3. **Erreur serveur** : `ServerProblemNotice` (icône, message, bouton « Réessayer » juste dessous).
   TalkBack lit le message dès qu'il apparaît.
4. **Succès** : un message qui dit ce qui a été fait et ce qui se passe ensuite
   (« Le salon va la confirmer »).

## Formulaires (réservation, commande)

- Un champ manquant est signalé sous le formulaire avec `FormProblemText`, lu par TalkBack.
- Si l'envoi échoue, le formulaire **reste ouvert avec ce que la cliente a saisi**, et le
  message d'erreur s'affiche sous le titre du formulaire, qui reste visible même quand on fait
  défiler (un message en bas de l'écran serait caché derrière le formulaire).
  Rien n'est perdu : il suffit d'appuyer à nouveau sur « Envoyer la demande ».
- Fermer le formulaire efface le message d'erreur.

## Toucher, arabe, petits téléphones

- Toute zone à toucher fait au moins 48 dp (boutons +/− des quantités, fermer et actualiser
  sur la carte).
- Les boutons d'icône disent ce qu'ils font **et sur quoi** (« Plus : Huile d'argan »).
- L'arabe passe de droite à gauche par le thème ; les flèches utilisent les icônes
  `AutoMirrored`. Ne jamais forcer `LayoutDirection.Ltr` sauf pour l'animation d'intro.

## Critères d'acceptation

- [ ] Coupure réseau sur « Mes demandes » et « Carte de fidélité » : message + « Réessayer » visibles sans faire défiler.
- [ ] Serveur coupé pendant l'envoi d'une réservation : le formulaire reste ouvert, saisie conservée, message lisible.
- [ ] Les boutons +/− des produits se touchent du pouce sans toucher le voisin.
- [ ] Mêmes écrans en arabe : texte aligné à droite, icônes dans le bon sens.
