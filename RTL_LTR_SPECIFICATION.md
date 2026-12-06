# RTL / LTR SPECIFICATION — BEAUTIZY DZ (FRANÇAIS, ARABE & ANGLAIS)

**Marché cible :** Algérie (bilingue Français / Arabe natif + support Anglais conservé).  
**Manifeste vérifié :** `android:supportsRtl="true"` déjà actif dans `app/src/main/AndroidManifest.xml`.

---

## 1. Règles de Directionnalité (`LayoutDirection`)

| Langue | Code | Direction | Police Titres | Police Corps | Format Devise Algérienne |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **Français** | `fr` | `LayoutDirection.Ltr` | Playfair Display | Poppins | `4 500 DA` |
| **Arabe** | `ar` | `LayoutDirection.Rtl` | Cairo | Cairo | `4 500 د.ج` |
| **Anglais** | `en` | `LayoutDirection.Ltr` | Playfair Display | Poppins | `4 500 DZD` |

---

## 2. Règles d'Implémentation Strictes pour les 12 Composants

1. **Marges et alignements logiques uniquement** :
   - Utiliser exclusivement `padding(start = ..., end = ...)`, `Alignment.CenterStart`, `Alignment.CenterEnd`, `TextAlign.Start`.
   - Interdiction stricte de `AbsoluteAlignment.Left` / `Right` dans les composants métier.
2. **Miroir automatique des icônes directionnelles** :
   - Flèches de retour, chevrons de navigation, envoi : utiliser exclusivement `Icons.AutoMirrored.Filled.*` ou `Icons.AutoMirrored.Outlined.*`.
   - Icônes non directionnelles (étoile de note, cœur favori, horloge, panier, badge vérifié) : **ne doivent pas** être inversées.
3. **Chiffres, téléphones algériens et prix en mode Arabe (RTL)** :
   - Les numéros de téléphone algériens (`+213 558 42 19 80`, `05/06/07...`), codes postaux (`31000`), codes APC (`3101`) et références commandes (`ORD-DZ-...`) doivent rester lisibles de gauche à droite grâce à l'isolation directionnelle Unicode (`\u2066...\u2069`) lorsqu'ils sont intégrés dans une phrase arabe.
   - Les prix utilisent des chiffres arabes occidentaux (`0-9`) conformes à l'usage commercial courant en Algérie (`4 500 د.ج`).
4. **Saisie de texte mixte (`PremiumSearchField`, `PremiumTextField`)** :
   - Le curseur et l'icône loupe s'ancrent automatiquement à droite en Arabe (`RTL`) et à gauche en Français (`LTR`).
   - La recherche filtre simultanément les champs `nameFr`, `nameAr`, `nameEn`, la marque, la wilaya (`codeStr`, `nameFr`, `nameAr`) et la commune.
5. **Contrôles 3D en mode RTL** :
   - Les boutons d'action autour d'un aperçu 3D (zoom, réinitialisation angle, bascule 2D/3D) respectent l'ordre RTL ; le geste tactile horizontal d'orbite reste cohérent avec le mouvement naturel du doigt.

---

## 3. Adaptation Territoriale Algérienne (FR / AR)

- Sélection **Wilaya (58)** et **Commune (référentiel vérifié `AlgeriaGeoData`)** affichée dans la langue active (`31 - Oran` / `31 - وهران`, `Bir El Djir` / `بئر الجير`).
- Transparence linguistique : les emplacements APC sans nom officiel vérifié restent explicitement marqués dans les deux langues (`Nom officiel manquant` / `الاسم الرسمي غير مستكمل`).

---

## 4. Matrice de Validation RTL / LTR (Phase 7)

Chaque écran et chacun des 12 composants `Premium*` sera vérifié selon 5 critères :
1. Bascule instantanée `FR (LTR) -> AR (RTL) -> EN (LTR)` sans crash ni perte d'état.
2. Absence de texte tronqué ou superposé en Arabe (Cairo possède une hauteur de ligne plus généreuse).
3. Absence d'icône flèche inversée dans le mauvais sens.
4. Conservation du format lisible des numéros `+213` et des prix `DA` / `د.ج`.
5. Cibles tactiles >= `48.dp` et descriptions TalkBack disponibles en FR et en AR.
