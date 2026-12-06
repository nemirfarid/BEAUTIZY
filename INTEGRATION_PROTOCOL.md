# INTEGRATION PROTOCOL — DÉPLOIEMENT PROGRESSIF DANS BEAUTIZY DZ

Ce document précise comment **DZ PREMIUM UI FACTORY V1** s'intégrera progressivement (Phases 2 à 9, **uniquement après autorisation explicite de chaque étape**) dans le projet existant `/app/applet` sans aucune régression.

---

## 1. Périmètre Prévisionnel de la Phase 2 (Design Tokens & Thème Beauty Luxury)

Si et seulement si l'utilisateur autorise la **Phase 2**, les fichiers concernés seront strictement limités à :

### A. Nouveaux fichiers à créer (Zéro impact sur les fichiers existants)
1. `/app/src/main/java/com/example/ui/factory/DzPremiumDesignTokens.kt`
   - Définit `DzThemePreset` (`BEAUTY_LUXURY`, `WARM_LUXE`), `RenderTier` (`LITE`, `BALANCED`, `REALISTIC`), `DzColorTokens`, `DzSpacingTokens`, `DzRadiusTokens`, `DzElevationTokens`, `DzMotionTokens`, `LocalDzDesignTokens` et `LocalDzRenderTier`.
2. `/app/src/main/java/com/example/ui/factory/DzAdaptiveTheme.kt`
   - Fournit `DzAdaptiveTheme(...)` qui branche le thème `BEAUTY_LUXURY` (Nude, Beige, Rose poudré, Pêche, Champagne, Or clair) ou `WARM_LUXE` sur `MaterialTheme` avec direction `RTL`/`LTR` et typographie `Playfair Display` / `Poppins` / `Cairo`.

### B. Fichiers existants susceptibles d'une extension minimale et non destructive (après sauvegarde vérifiée)
1. `/app/src/main/java/com/example/ui/theme/Theme.kt`
   - Extension non destructive pour exposer `LocalDzDesignTokens` et `LocalDzRenderTier` tout en conservant intactes les valeurs et signatures existantes de `BeautizyTheme(...)`.
2. `/app/src/main/java/com/example/data/BeautizyDatabase.kt` (**DataStore uniquement — AUCUNE touche à Room**)
   - Ajout optionnel de 2 clés DataStore (`theme_preset` par défaut `"BEAUTY_LUXURY"`, `render_tier` par défaut `"BALANCED"`).
   - **Garantie absolue :** Aucune modification des 18 `@Entity`, aucune modification de `BeautizyDao`, aucune modification de `version = 3`, aucune modification de `MIGRATION_1_2` / `MIGRATION_2_3`.

### C. Fichiers explicitement INTANGIBLES en Phase 2
- `AlgeriaGeoData.kt`, `TerritorialRegistryImporter.kt`, `BackupRestoreManager.kt`, `RoleSecurityManager.kt`, `RoomTechnicalAuditor.kt`, `OranLaunchManager.kt`, `SyncArchitectureManager.kt`, `ReportExportManager.kt`, `BeautizyCatalog.kt`, tous les écrans `ui/screens/*.kt`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, et toutes les ressources `res/*`.

---

## 2. Séquence d'Intégration des Phases Ultérieures (Sur Autorisation Uniquement)

- **Phase 2 :** Tokens & Thème adaptatif `BEAUTY_LUXURY` + sauvegarde indépendante préalable.
- **Phase 3 :** Bibliothèque des 12 composants `Premium*` dans `com.example.ui.factory`.
- **Phase 4 & 5 :** Écrans Beauty Luxury et interactivité complète (7 catégories beauté, recherche/filtres, fiche produit détaillée, favoris Room, profil, espace pro, paramètres & langues).
- **Phase 6 :** Intégration du rendu 3D PBR réaliste optimisé (évaluation et ajout autorisé de **Google Filament** Apache-2.0 + 1 à 3 objets cosmétiques `.glb` légers `< 500 Ko` sous droits prouvés CC0/propriétaires + IBL studio KTX + fallback 2D `Lite`).
- **Phase 7 :** Tests automatisés unitaires & Robolectric (composants, 3 paliers 3D, RTL/LTR, accessibilité).
- **Phase 8 :** Finalisation de `THIRD_PARTY_NOTICES.md` et du registre des assets avec purge/remplacement de tout asset sans droit commercial établi.
- **Phase 9 :** Sauvegarde SHA-256 finale, comparaison d'empreintes, rapport de performances, et génération d'APK de test **uniquement sur validation explicite**.
