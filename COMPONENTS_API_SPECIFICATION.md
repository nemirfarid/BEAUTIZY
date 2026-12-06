# COMPONENTS API SPECIFICATION — DZ PREMIUM UI FACTORY V1

Spécification contractuelle des **12 composants réutilisables** de la bibliothèque `com.example.ui.factory`.  
Chaque composant respecte les règles suivantes :
- Aucune couleur hexadécimale codée en dur (consommation exclusive de `LocalDzDesignTokens.current`).
- Support natif **RTL / LTR** (`Arrangement.spacedBy`, `padding(start, end)`, `Icons.AutoMirrored`).
- Accessibilité : `contentDescription` obligatoire, `minimumInteractiveComponentSize >= 48.dp`, `semantics` d'état.
- Testabilité : paramètre `testTag: String` explicite sur chaque composant.
- Adaptation au palier de performance (`RenderTier`: `LITE`, `BALANCED`, `REALISTIC`).

---

## 1. `PremiumButton`
- **Variants :** `PRIMARY_GOLD`, `SECONDARY_ROSE`, `OUTLINED_CHAMPAGNE`, `GHOST`.
- **Signature Kotlin/Compose :**
```kotlin
@Composable
fun PremiumButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: PremiumButtonVariant = PremiumButtonVariant.PRIMARY_GOLD,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    testTag: String = "premium_button"
)
```
- **Comportement :** Effet ressort `0.97f`, hauteur minimale `50.dp`, indicateur de chargement intégré sans redimensionnement brusque.

## 2. `PremiumIconButton`
- **Signature :**
```kotlin
@Composable
fun PremiumIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: PremiumIconButtonStyle = PremiumIconButtonStyle.SATIN,
    badgeCount: Int = 0,
    enabled: Boolean = true,
    testTag: String = "premium_icon_button"
)
```
- **Comportement :** Boîte tactile `48.dp`, pastille de notification optionnelle, miroir automatique en RTL si icône directionnelle.

## 3. `PremiumCard`
- **Signature :**
```kotlin
@Composable
fun PremiumCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    elevationStyle: PremiumElevation = PremiumElevation.SOFT,
    highlighted: Boolean = false,
    testTag: String = "premium_card",
    content: @Composable ColumnScope.() -> Unit
)
```
- **Comportement :** Surface satinée Beauty Luxury, bordure champagne, interaction tactile `0.97f` uniquement si `onClick != null`.

## 4. `PremiumGlassSurface`
- **Signature :**
```kotlin
@Composable
fun PremiumGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    renderTier: RenderTier = LocalDzRenderTier.current,
    testTag: String = "premium_glass_surface",
    content: @Composable BoxScope.() -> Unit
)
```
- **Comportement :** Effet 2.5D verre dépoli contrôlé (avec filet spéculaire champagne). En palier `LITE`, bascule automatiquement vers une surface translucide sans blur coûteux.

## 5. `PremiumProductCard`
- **Signature :**
```kotlin
@Composable
fun PremiumProductCard(
    title: String,
    brand: String,
    priceDzd: Int,
    currencySuffix: String,
    imageRes: Int,
    isFavorite: Boolean,
    isDemoRecord: Boolean,
    has3dPreview: Boolean,
    onCardClick: () -> Unit,
    onFavoriteClick: () -> Unit,
    onAddToCartClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "premium_product_card"
)
```
- **Comportement :** Affiche toujours un badge clair `DÉMO` / `تجريبي` si `isDemoRecord == true`, prix formaté en DZD (`4 500 DA` / `4 500 د.ج`), badge discret `3D` si un modèle PBR est consultable dans la fiche détaillée (jamais de rendu 3D actif dans la carte de liste).

## 6. `PremiumCategoryTile`
- **Signature :**
```kotlin
@Composable
fun PremiumCategoryTile(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentStyle: CategoryAccentStyle = CategoryAccentStyle.CHAMPAGNE,
    testTag: String = "premium_category_tile"
)
```
- **Catégories Beauty Luxury cibles (7) :** Soins du visage, Maquillage, Cheveux, Parfums, Onglerie, Bien-être, Accessoires.

## 7. `PremiumAvatar`
- **Signature :**
```kotlin
@Composable
fun PremiumAvatar(
    initials: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    imageRes: Int? = null,
    sizeDp: Dp = 48.dp,
    isVerified: Boolean = false,
    testTag: String = "premium_avatar"
)
```
- **Comportement :** Anneau champagne fin, repli élégant sur initiales typographiques si aucune photo locale, pastille vérifiée uniquement pour les comptes/établissements réellement validés.

## 8. `PremiumSearchField`
- **Signature :**
```kotlin
@Composable
fun PremiumSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onFilterClick: (() -> Unit)? = null,
    onClearClick: () -> Unit = { onQueryChange("") },
    testTag: String = "premium_search_field"
)
```
- **Comportement :** Recherche temps réel FR/AR/EN, bouton d'effacement accessible `48.dp`, bouton filtres optionnel.

## 9. `PremiumTextField`
- **Signature :**
```kotlin
@Composable
fun PremiumTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    errorText: String? = null,
    helperText: String? = null,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    testTag: String = "premium_text_field"
)
```
- **Comportement :** Bordures champagne/rose poudré au focus, validation d'erreur explicite (ex. téléphone algérien `+213` / `05-06-07`), alignement automatique `TextAlign.Start` en RTL/LTR.

## 10. `PremiumBadge`
- **Signature :**
```kotlin
@Composable
fun PremiumBadge(
    text: String,
    tone: PremiumBadgeTone = PremiumBadgeTone.CHAMPAGNE, // CHAMPAGNE, ROSE, VERIFIED, DEMO, WARNING, ERROR
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    testTag: String = "premium_badge"
)
```

## 11. `PremiumBottomNavigation`
- **Signature :**
```kotlin
@Composable
fun PremiumBottomNavigation(
    items: List<PremiumNavItem>,
    selectedId: String,
    onItemSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "premium_bottom_nav"
)
```
- **Comportement :** Barre flottante satinée avec indicateur capsule or clair/rose poudré, prise en charge `WindowInsets.navigationBars`, bascule en `NavigationRail` sur écrans `Medium`/`Expanded`.

## 12. `PremiumLoading`
- **Signature :**
```kotlin
@Composable
fun PremiumLoading(
    modifier: Modifier = Modifier,
    mode: PremiumLoadingMode = PremiumLoadingMode.SHIMMER_CARD, // SPINNER_GOLD, SHIMMER_CARD, INLINE_DOTS
    label: String? = null,
    renderTier: RenderTier = LocalDzRenderTier.current,
    testTag: String = "premium_loading"
)
```
- **Comportement :** En mode `LITE`, affiche un fond satiné statique léger sans animation de gradient lourde pour préserver la batterie et le CPU.
