# DZ PREMIUM UI FACTORY V1 — ARCHITECTURE POUR BEAUTIZY DZ

**Projet :** BEAUTIZY DZ (`/app/applet`)  
**Technologie active vérifiée :** Android natif — Kotlin (`2.4.21`), Jetpack Compose (BOM `2024.09.00`), Material 3, Room (`2.7.0`, v3 / 18 tables), DataStore Preferences (`1.1.7`).  
**Budget :** 0 DA (zéro API payante, zéro carte bancaire, zéro abonnement obligatoire).  
**Indépendance vérifiée :** `/app/applet` est le projet indépendant `BEAUTIZY DZ` (`applicationId = com.aistudio.beautizydz.vrluxe`, `beautizy_dz_room.db`). Audit `grep` confirmant **0 occurrence** et **0 réutilisation** de code, base de données, logo ou asset de l'ancien projet `BEAUTY DZ`.

---

## 1. Vision & Séparation des Responsabilités

**DZ PREMIUM UI FACTORY V1** est conçu comme une **couche UI modulaire, découplée et réutilisable** qui s'insère au-dessus de l'architecture MVVM existante de `BEAUTIZY DZ` sans jamais modifier ni réinitialiser les couches de données (`Room`, `DataStore`, `RoleSecurityManager`, `BackupRestoreManager`, `AlgeriaGeoData`).

```
+-------------------------------------------------------------------------+
|                     ÉCRANS BEAUTIZY DZ (Feature Layer)                  |
|  Accueil | Catalogue | Catégories | Produit | Recherche | Favoris | Pro |
+------------------------------------+------------------------------------+
                                     |
                                     v
+-------------------------------------------------------------------------+
|               DZ PREMIUM UI FACTORY V1 (ui/factory/)                    |
|  1. Design Tokens        : DzPremiumDesignTokens.kt (Couleurs/Spacing)  |
|  2. Adaptive Theme Engine: DzAdaptiveTheme.kt (Beauty Luxury / Warm)    |
|  3. Component Library    : 12 Composants Premium* (RTL/LTR + A11y)      |
|  4. 3D Rendering Layer   : Dz3dSurfaceHost.kt (Lite / Balanced / PBR)   |
+------------------------------------+------------------------------------+
                                     |
                                     v
+-------------------------------------------------------------------------+
|            COUCHE DOMAINE & PERSISTANCE EXISTANTE (INCHANGÉE)           |
|  BeautizyViewModel | Room v3 (18 tables) | DataStore | AlgeriaGeoData   |
+-------------------------------------------------------------------------+
```

---

## 2. Architecture du Rendu 3D Réaliste — Distinction Stricte des 4 Niveaux Techniques

Pour éviter toute confusion technique, **DZ PREMIUM UI FACTORY V1** sépare formellement quatre catégories de rendu graphique. Un simple dégradé ou une ombre Jetpack Compose **ne sera jamais qualifié de moteur 3D PBR**.

| Catégorie | Nature Technique Exacte | Technologie Android (0 DA) | Usage dans BEAUTIZY DZ |
| :--- | :--- | :--- | :--- |
| **1. Effets 2.5D procéduraux** | Dégradés multi-couches, ombres portées douces, verre dépoli (`RenderEffect` API 31+ / alpha translucide API 24-30), parallaxe légère et micro-élévation. | Jetpack Compose `Canvas` / `Brush` / `graphicsLayer` (natif, 0 dépendance). | Surfaces UI (`PremiumGlassSurface`, `PremiumCard`), boutons satinés, fallback de niveau `Lite` et transitions de niveau `Balanced`. |
| **2. Objets 3D géométriques** | Maillages polygonaux réels (`vertices`, `normals`, `UVs`, `tangents`) au format **glTF 2.0 / GLB** compressés Draco (`< 500 Ko` par objet) avec rotation orbitale interactive. | **Google Filament** (`filament-android` + `gltfio-android`, Apache-2.0) via `SurfaceView` / `TextureView` chargé **strictement à la demande**. | Objets cosmétiques en volume (flacon parfum, pot crème, sérum pipette) sur la **Fiche produit détaillée** et le **Hero Accueil** uniquement. |
| **3. Matériaux PBR (Physically Based Rendering)** | Modèle physique réel : `baseColor`, `metallic`, `roughness`, `ior` (verre ~1.52), `transmission` (transparence réfractive du verre), `clearcoat` (laque/céramique vernie), `sheen` (surface satinée) et `normalMap`. | Shaders PBR natifs de **Google Filament** (OpenGL ES 3.0 / Vulkan) sur matériaux glTF 2.0 (`KHR_materials_transmission`, `KHR_materials_clearcoat`, `KHR_materials_ior`). | Verre de flacon parfumerie, métal or champagne brossé, céramique mate/nacrée, fini satiné Beauty Luxury. |
| **4. Éclairage et reflets réalistes** | **IBL (Image-Based Lighting)** à partir d'une carte d'environnement HDRI studio pré-filtrée au format **KTX** (`< 250 Ko`), lumière directionnelle studio douce + ombres portées temps réel (PCF shadow map) et reflets spéculaires contrôlés. | **Google Filament** (`IndirectLight`, `LightManager.Type.DIRECTIONAL`, shadow plane). | Scène studio cosmétique douce (tons champagne/ivoire/rose poudré) sans surcharge GPU. |

### 2.1. Paliers Adaptatifs de Rendu (Tiering Matériel)

- **`RenderTier.LITE` (Appareils modestes / RAM <= 3 Go / API < 28 / GPU faible)** :
  - **Aucune scène 3D active** ; aucun moteur OpenGL/Filament initialisé.
  - Fallback 2D haute précision : visuels optimisés WebP + effets 2.5D légers (zéro `RenderEffect` blur coûteux).
- **`RenderTier.BALANCED` (Appareils milieu de gamme)** :
  - Effets 2.5D fluides (verre translucide contrôlé, parallaxe/élévation légère, animations 60 fps).
  - Fallback 2D par défaut dans les listes ; activation 3D uniquement sur demande explicite de l'utilisateur dans la fiche produit.
- **`RenderTier.REALISTIC` (Appareils compatibles OpenGL ES 3.0+ / Vulkan et RAM >= 4 Go)** :
  - Chargement **paresseux (lazy)** du moteur **Filament PBR** sur un seul viewport dédié à la fois (jamais dans une `LazyColumn` / `LazyVerticalGrid`).
  - Libération immédiate (`destroyRenderer`, `destroyScene`, `destroyAsset`) dès que l'écran quitte la composition (`DisposableEffect`).
- **Règle d'or UI native** : Les textes, boutons, champs de saisie, cartes de listes, filtres et barres de navigation restent **100 % natifs Jetpack Compose** dans tous les paliers.

---

## 3. Décisions Architecturales Clés

1. **Conservation de Kotlin / Jetpack Compose** : Le projet `/app/applet` est natif Kotlin/Compose ; aucune migration destructive vers Flutter n'est exécutée. Les contrats de tokens et d'API sont documentés en parallèle pour Flutter dans `FLUTTER_KOTLIN_MAPPING.md`.
2. **Coexistence des thèmes sans rupture** : Ajout du thème prioritaire **Beauty Luxury** (Nude, Beige, Rose poudré, Pêche, Champagne, Or clair) via un sélecteur de thème adaptatif (`DzThemePreset.BEAUTY_LUXURY` / `DzThemePreset.WARM_LUXE`) tout en conservant `Vero*` pour la rétrocompatibilité des écrans existants.
3. **Isolation stricte des données** : Aucune modification du schéma Room v3 (18 tables) ni des migrations `MIGRATION_1_2` / `MIGRATION_2_3`. Les préférences d'apparence (preset de thème et palier de rendu 3D) seront stockées uniquement en tant que nouvelles clés optionnelles DataStore avec valeurs par défaut sûres.
4. **Données fictives clairement identifiées** : Tout produit ou salon de démonstration Beauty Luxury conserve un marquage visible `DÉMO` (`isDemoRecord = true`) tant que des données commerciales réelles ne sont pas validées.
