# Agents IA testeurs

Trois agents IA testent l'APK de test de BEAUTIZY, chacun sur son propre émulateur Android :

| Profil | Langue | Téléphone |
|---|---|---|
| samira | français (fr-DZ), Oran | petit téléphone, Android 11 |
| amina | arabe (ar-DZ), droite à gauche, police 130 %, Mostaganem | Pixel 6, Android 13 |
| yanis | anglais, mode sombre, Alger | Pixel 7, Android 14 |

Outil : [Mobile Agent Testers](https://github.com/pierridotite/mobile-agent-testers) (MIT), pris à un commit précis
(voir `TOOL_SHA` dans `.github/workflows/agent-testers.yml`).

## Données

- Les captures d'écran et le texte des écrans partent chez Anthropic (Claude), hors d'Algérie.
  On teste donc seulement l'APK de test : salons et commandes [DÉMO] fictifs, sans serveur, sans Firebase.
- Les rapports restent dans ce dépôt privé, 14 jours.

## Ajouter la clé (une fois, sur github.com)

1. Ouvre le dépôt BEAUTIZY, onglet **Settings**.
2. Dans le menu de gauche : **Secrets and variables**, puis **Actions**.
3. **New repository secret**. Nom : `ANTHROPIC_API_KEY`. Valeur : ta clé API Claude. **Add secret**.

(Autre choix : un secret `CLAUDE_CODE_OAUTH_TOKEN` avec le jeton de ton abonnement Claude.)

## Lire les rapports

Onglet **Actions**, ouvre l'exécution « Agents IA testeurs », puis en bas, sous **Artifacts** :
`rapport-samira`, `rapport-amina`, `rapport-yanis`. Dans chaque zip : `report.md` (en français) et les captures numérotées.

## Coût d'un essai

- Minutes GitHub Actions (Linux) : environ 45 à 75 minutes pour les 3 profils.
- Claude : au plus 1 dollar par agent (réglable), souvent 0,15 à 0,55 dollar avec Sonnet.
