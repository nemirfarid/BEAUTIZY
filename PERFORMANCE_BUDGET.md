# PERFORMANCE BUDGET — BEAUTIZY DZ & DZ PREMIUM UI FACTORY V1

**Objectif :** Garantir une application fluide (60 fps), rapide au démarrage et économe en RAM/batterie sur le parc réel de smartphones Android en Algérie (y compris les appareils d'entrée de gamme avec 2 à 3 Go de RAM, Android 7.0+ / API 24+).

---

## 1. Distinction Environnement Cloud vs Poste Utilisateur

- Les métriques relevées en Phase 0 (`503 Go` disque libre, `12 Go` RAM totale / `6,8 Go` disponible, `Linux 4.19.0-gvisor amd64`) concernent **uniquement le conteneur Linux distant de Google AI Studio** hébergeant `/app/applet`.
- Elles **ne représentent pas** les caractéristiques de l'ordinateur Windows de l'utilisateur ni celles des téléphones Android cibles.
- En conséquence, toute tâche sur le conteneur (téléchargement, ajout de dépendance, compilation Gradle) reste strictement contrôlée, séquentielle et soumise à validation.

---

## 2. Budget de Performances Android (Téléphones Cibles)

| Indicateur | Cible `LITE` (Entrée de gamme) | Cible `BALANCED` (Milieu de gamme) | Cible `REALISTIC` (Haut de gamme) |
| :--- | :--- | :--- | :--- |
| **Démarrage à froid (Cold Start)** | `< 1 800 ms` | `< 1 300 ms` | `< 1 000 ms` |
| **Fréquence d'images UI** | `>= 55 fps` (zéro blur / zéro 3D) | `60 fps` stable | `60 fps` (UI + viewport 3D unique) |
| **Mémoire vive (PSS App)** | `< 110 Mo` | `< 160 Mo` | `< 240 Mo` (avec 1 scène PBR active) |
| **Mémoire graphique 3D (VRAM)** | `0 Mo` (moteur non chargé) | `0 Mo` par défaut (`< 35 Mo` à la demande) | `< 60 Mo` (1 modèle actif max) |
| **Poids d'un modèle 3D (`.glb`)** | Non chargé (fallback 2D) | `< 350 Ko` (Draco + textures KTX2) | `< 500 Ko` (Draco + textures KTX2) |
| **Poids d'un HDRI IBL (`.ktx`)** | Non chargé | `< 200 Ko` | `< 250 Ko` |
| **Poids d'une image raster 2D** | `< 120 Ko` (WebP) | `< 150 Ko` (WebP) | `< 180 Ko` (WebP) |
| **Taille totale de l'APK** | `< 22 Mo` (objectif cible) | `< 22 Mo` | `< 25 Mo` max avec 3D PBR |

---

## 3. Constat Actuel de l'Audit (Baseline Phase 0)

| Catégorie d'Assets Existants | Mesure Réelle Actuelle | Évaluation par Rapport au Budget |
| :--- | :--- | :--- |
| **Polices (`res/font/*.ttf`, 3 fichiers)** | **102 Ko** (`cairo.ttf` 33 Ko, `playfair_display.ttf` 53 Ko, `poppins.ttf` 16 Ko) | **Conforme** (très léger). |
| **Images raster (`res/drawable/img_*.jpg`, 5 fichiers)** | **3,8 Mo** (entre `577 Ko` et `831 Ko` par JPG) | **Hors budget cible (`> 150 Ko`/image)** : nécessitera une optimisation WebP / remplacement par assets optimisés à droits vérifiés lors des phases ultérieures autorisées. |
| **Modèles 3D / Textures PBR** | **0 octet** (aucun asset 3D installé) | **Conforme** (aucun téléchargement massif non autorisé). |

---

## 4. Règles d'Optimisation Strictes

1. **Chargement 3D strictement à la demande (`Lazy 3D Mount`)** : Jamais de vue Filament/OpenGL à l'intérieur d'un `LazyColumn` ou `LazyVerticalGrid`. Maximum **1 seul viewport 3D actif** dans toute l'application.
2. **Détection automatique du palier matériel (`DeviceTierDetector`)** : Basée sur `ActivityManager.MemoryInfo.totalMem`, `ActivityManager.isLowRamDevice`, niveau d'API Android et support OpenGL ES 3.0+, avec possibilité pour l'utilisateur de forcer un palier inférieur (`Lite`) dans Paramètres.
3. **Zéro flou GPU sur les listes défilantes** : Les surfaces `PremiumGlassSurface` dans les listes utilisent des translucidités composées légères ; le flou `RenderEffect` (API 31+) est réservé aux surfaces fixes (en-tête, modal, fiche produit).
4. **Stabilité des recompositions Compose** : Utilisation de classes `@Immutable` pour les jetons et modèles d'affichage, `remember` et `derivedStateOf` sur les filtres catalogue.
