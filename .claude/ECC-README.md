# Pièces reprises d'Everything Claude Code (ECC)

Ces fichiers viennent du dépôt `affaan-m/everything-claude-code`, version 2.2.3
(commit 88e768f, 23 décembre 2026), licence MIT (voir `ECC-LICENSE`).
Ils sont copiés sans modification. Ce sont uniquement des fichiers texte pour
Claude Code : aucun hook, aucun script et aucune dépendance ne sont ajoutés,
et rien ne change dans la compilation de l'application.

| Fichier | Rôle |
| :--- | :--- |
| `agents/kotlin-reviewer.md` + `commands/kotlin-review.md` | Revue Kotlin / Compose / coroutines (`/kotlin-review`), signale sans réécrire |
| `agents/kotlin-build-resolver.md` + `commands/gradle-build.md` | Réparation d'une compilation Gradle cassée (`/gradle-build`), changements minimaux |
| `rules/kotlin/*.md` | Règles style, patterns, sécurité Android, tests, chargées pour les fichiers `.kt` / `.kts` |
| `skills/kotlin-coroutines-flows/` | StateFlow, annulation, tests de coroutines |
| `skills/accessibility/` | Accessibilité Android (TalkBack, contraste, taille des cibles) |

Limites connues :
- Les fichiers citent d'autres pièces ECC non reprises (`security-reviewer`,
  `/kotlin-test`, `/kotlin-build`, `skills/kotlin-patterns`, `rules/common/*`).
  Pour la sécurité, utiliser la revue de sécurité déjà en place.
- `/kotlin-review` propose `detekt` et `ktlintCheck`, qui ne sont pas configurés
  dans ce projet ; la revue se fait alors sans eux.
- `rules/kotlin/hooks.md` n'est pas repris, car il décrit des hooks non installés.
