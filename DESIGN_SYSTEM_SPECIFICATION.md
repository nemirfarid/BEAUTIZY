# DESIGN SYSTEM SPECIFICATION — DZ PREMIUM UI FACTORY V1

**Thème prioritaire :** `BEAUTY_LUXURY` (Clair satiné & Sombre velouté)  
**Thème secondaire préservé :** `WARM_LUXE` (Existant dans `Color.kt` / `Theme.kt`)  
**Extensibilité :** Architecture à jetons (`DzDesignTokens`) permettant l'ajout futur d'autres identités (ex. `CLINICAL_DERMA`, `ORIENTAL_GOLD`) sans réécrire aucun des 12 composants.

---

## 1. Palette de Couleurs — Thème Prioritaire `BEAUTY_LUXURY`

### 1.1. Mode Clair Satiné (Défaut Beauty Luxury)

| Token | Hex | Rôle Visuel | Contraste WCAG AA (sur Surface) |
| :--- | :--- | :--- | :--- |
| `blCanvasNude` | `#FAF5F0` | Fond principal ivoire/nude chaud | Base |
| `blSurfaceBeige` | `#F4EAE1` | Surfaces secondaires, conteneurs doux | Base secondaire |
| `blSurfaceCard` | `#FFFDFB` | Cartes satinées haute lisibilité | Base carte |
| `blPowderRose` | `#E6B8B8` | Accent doux rose poudré (badges, halos, états sélectionnés) | Décoratif / Conteneur |
| `blPowderRoseDeep` | `#9E5A5E` | Texte/icône rose poudré accessible | >= 5.1:1 sur `#FFFDFB` |
| `blPeachSilk` | `#F3CDBB` | Reflet pêche soyeux (dégradés subtils, chips) | Décoratif / Conteneur |
| `blChampagne` | `#EBDAC3` | Métal champagne doux (bordures verre, séparateurs) | Décoratif |
| `blLightGold` | `#D8B76E` | Or clair lumineux (CTA secondaires, étoiles, reflets) | Accent |
| `blGoldAccessible` | `#8F6B24` | Or profond pour textes/labels sur fond clair | >= 4.7:1 sur `#FFFDFB` |
| `blInkPrimary` | `#241C19` | Texte principal brun-espresso doux | >= 14.5:1 sur `#FAF5F0` |
| `blInkSecondary` | `#63534C` | Texte secondaire, métadonnées, sous-titres | >= 6.8:1 sur `#FAF5F0` |
| `blGlassFill` | `#B8FFFDFB` | Surface verre dépoli (72% opacité) | Superposition contrôlée |
| `blGlassBorder` | `#80EBDAC3` | Bordure spéculaire verre champagne | Contour 1.dp |
| `blSuccess` | `#2E7D5B` | Validation, stock disponible, statut vérifié | >= 5.0:1 |
| `blWarning` | `#B4691E` | Alerte stock bas, dossier en attente | >= 4.5:1 |
| `blError` | `#B83B3B` | Erreur formulaire, rupture, annulation | >= 5.5:1 |

### 1.2. Mode Sombre Velouté (`BEAUTY_LUXURY_DARK`)

| Token | Hex | Rôle Visuel |
| :--- | :--- | :--- |
| `blDarkCanvas` | `#181312` | Fond sombre velours chaud |
| `blDarkSurface` | `#231C1A` | Surface carte sombre satinée |
| `blDarkElevated` | `#2F2522` | Modales, barres flottantes |
| `blDarkRoseAccent` | `#EABFC0` | Accent rose poudré lumineux |
| `blDarkGoldAccent` | `#E3C683` | Or clair lumineux haute visibilité |
| `blDarkInkPrimary` | `#FAF4EE` | Texte principal ivoire |
| `blDarkInkSecondary` | `#C7B6AD` | Texte secondaire |

---

## 2. Typographie Adaptative (FR / EN / AR)

Toutes les polices sont embarquées localement dans `res/font/` (aucun appel réseau Google Fonts au démarrage).

| Rôle Typographique | Latin (`fr`, `en`) | Arabe (`ar` RTL) | Taille / Interligne | Graisse |
| :--- | :--- | :--- | :--- | :--- |
| `displayLarge` | Playfair Display | Cairo | `30.sp` / `38.sp` | SemiBold / Bold |
| `headlineMedium` | Playfair Display | Cairo | `22.sp` / `30.sp` | SemiBold |
| `titleLarge` | Playfair Display | Cairo | `19.sp` / `26.sp` | Bold |
| `titleMedium` | Poppins | Cairo | `16.sp` / `23.sp` | SemiBold |
| `bodyLarge` | Poppins | Cairo | `15.sp` / `22.sp` | Normal |
| `bodyMedium` | Poppins | Cairo | `13.5.sp` / `20.sp` | Normal |
| `labelLarge` | Poppins | Cairo | `13.sp` / `18.sp` | SemiBold |
| `labelSmall` | Poppins | Cairo | `11.sp` / `15.sp` | Medium |

> **Règle d'accessibilité typographique :** Toutes les dimensions utilisent exclusivement `sp` afin de respecter le facteur d'échelle système (`fontScale` jusqu'à `1.5x` sans troncature critique).

---

## 3. Espacements, Formes, Rayons, Ombres et Matières

### 3.1. Grille d'Espacement (`DzSpacing` — base `4.dp` / `8.dp`)
- `xxs = 4.dp`, `xs = 8.dp`, `sm = 12.dp`, `md = 16.dp`, `lg = 24.dp`, `xl = 32.dp`, `xxl = 48.dp`.
- Marges latérales écran : `16.dp` (Compact), `24.dp` (Medium), `32.dp` (Expanded avec `widthIn(max = 840.dp)`).
- Cible tactile minimale obligatoire : **`48.dp x 48.dp`**.

### 3.2. Formes & Rayons (`DzRadius`)
- `badge = 8.dp`
- `input = 14.dp`
- `button = 16.dp`
- `card = 20.dp`
- `sheet = 28.dp`
- `pill = 999.dp`

### 3.3. Élévations, Ombres Douces & Matières (`DzSurfaceStyle`)
- **Matière Satinée (`Satin`)** : Dégradé diagonal très subtil (`#FFFDFB` -> `#F7EFE7`) + bordure champagne `1.dp` (`alpha = 0.55f`) + ombre chaude douce (`ambientColor = #241C19` à 8%).
- **Verre Réaliste (`Glass`)** :
  - Palier `Lite` : surface translucide ivoire sans flou GPU (`alpha = 0.90f`) + filet supérieur lumineux `1.dp`.
  - Palier `Balanced` / `Realistic` (API 31+) : flou de fond contrôlé (`blur = 12.dp` sur surface statique uniquement, jamais sur éléments défilants) + reflet spéculaire champagne.
- **Animations (`DzMotion`)** :
  - Pression tactile : ressort doux (`scale = 0.97f`, `dampingRatio = 0.75f`, `stiffness = 400f`).
  - Transitions d'état : `220ms` (`FastOutSlowInEasing`), désactivées automatiquement si l'utilisateur active la réduction des animations système.
