# FLUTTER / KOTLIN MAPPING — DZ PREMIUM UI FACTORY V1

**Statut du projet `/app/applet` :** Application Android native **Kotlin + Jetpack Compose**.  
Conformément aux règles du projet, aucune migration vers Flutter n'est imposée sur `BEAUTIZY DZ`. Ce document établit la correspondance exacte entre l'implémentation active **Kotlin / Jetpack Compose** et une future déclinaison **Flutter / Dart** afin que **DZ PREMIUM UI FACTORY V1** reste portable et cohérente sur les deux écosystèmes.

---

## 1. Correspondance des Fondations du Système de Design

| Concept DZ Factory | Implémentation Active (Kotlin / Jetpack Compose) | Équivalent Documenté (Flutter / Dart) |
| :--- | :--- | :--- |
| **Design Tokens** | `data class DzDesignTokens` + `staticCompositionLocalOf` | `class DzDesignTokens extends ThemeExtension<DzDesignTokens>` |
| **Palette & Thèmes** | `DzThemePreset` (`BEAUTY_LUXURY`, `WARM_LUXE`) -> `MaterialTheme` | `ThemeData` + `ColorScheme` + `extensions: [DzDesignTokens.beautyLuxury()]` |
| **Typographie FR/AR** | `FontFamily(Font(R.font.playfair_display))`, `poppins`, `cairo` | `TextTheme` avec `fontFamily: isArabic ? 'Cairo' : 'Poppins'` (`pubspec.yaml`) |
| **Direction RTL/LTR** | `CompositionLocalProvider(LocalLayoutDirection provides ...)` | `Directionality(textDirection: isArabic ? TextDirection.rtl : TextDirection.ltr)` |
| **Palier 3D / Perf** | `LocalDzRenderTier` (`LITE`, `BALANCED`, `REALISTIC`) | `InheritedWidget` / `Provider<DzRenderTier>` |
| **Persistance Locale** | Room `2.7.0` + DataStore Preferences `1.1.7` | Drift / sqflite + `shared_preferences` |

---

## 2. Correspondance des 12 Composants Réutilisables

| # | Composant Kotlin / Compose (`ui/factory/`) | Équivalent Flutter (`lib/dz_ui_factory/`) |
| :--- | :--- | :--- |
| 1 | `PremiumButton` | `DzPremiumButton` (`StatelessWidget` + `AnimatedScale`) |
| 2 | `PremiumIconButton` | `DzPremiumIconButton` (`IconButton` + `Badge` + `SizedBox(48, 48)`) |
| 3 | `PremiumCard` | `DzPremiumCard` (`DecoratedBox` + `Material` + `InkWell`) |
| 4 | `PremiumGlassSurface` | `DzPremiumGlassSurface` (`ClipRRect` + `BackdropFilter` conditionnel au `RenderTier`) |
| 5 | `PremiumProductCard` | `DzPremiumProductCard` |
| 6 | `PremiumCategoryTile` | `DzPremiumCategoryTile` |
| 7 | `PremiumAvatar` | `DzPremiumAvatar` (`CircleAvatar` + anneau `BoxDecoration`) |
| 8 | `PremiumSearchField` | `DzPremiumSearchField` (`TextField` + `InputDecoration`) |
| 9 | `PremiumTextField` | `DzPremiumTextField` (`TextFormField`) |
| 10 | `PremiumBadge` | `DzPremiumBadge` (`Container` + `BoxDecoration`) |
| 11 | `PremiumBottomNavigation` | `DzPremiumBottomNavigation` (`NavigationBar` / `NavigationRail`) |
| 12 | `PremiumLoading` | `DzPremiumLoading` (`CircularProgressIndicator` / shimmer conditionnel) |

---

## 3. Correspondance de la Couche Rendu 3D PBR

| Palier | Android Natif (Kotlin / Compose) | Flutter (Équivalent Documenté) |
| :--- | :--- | :--- |
| **Lite (2D)** | `Image` WebP + surfaces 2.5D sans flou | `Image.asset` WebP + `Container` dégradé léger |
| **Balanced (2.5D)** | `Canvas` + `graphicsLayer` + `RenderEffect` (API 31+) | `Transform` + `BackdropFilter` borné |
| **Realistic (3D PBR)** | **Google Filament** (`filament-android` + `gltfio`, Apache-2.0) dans `AndroidView(SurfaceView)` | `thermion_flutter` (Filament, Apache-2.0) ou `flutter_gpu` (expérimental) |

---

## 4. Exportabilité des Jetons (Source Unique de Vérité)

En Phase 2, les valeurs hexadécimales, rayons (`dp`), espacements (`dp`) et durées d'animation (`ms`) seront centralisés dans `DzPremiumDesignTokens.kt` en miroir strict de `DESIGN_SYSTEM_SPECIFICATION.md`, permettant de générer ultérieurement un fichier `dz_tokens.dart` identique au pixel près.
