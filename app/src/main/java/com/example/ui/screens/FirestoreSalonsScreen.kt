package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Establishment
import com.example.data.FirestoreEstablishmentRepository
import com.example.data.filterEstablishments
import com.example.ui.components.DefaultFirestoreBeautyCategories
import com.example.ui.components.FirestoreCategoryFilterList
import com.example.ui.components.FirestoreSalonSearchBar
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumEmptyState
import com.example.ui.strings.BilingualStrings

@Composable
fun FirestoreSalonsScreen(
    strings: BilingualStrings,
    onOpenEstablishment: (String) -> Unit,
    establishmentsOverride: List<Establishment>? = null,
    searchQuery: String? = null,
    onSearchQueryChange: ((String) -> Unit)? = null,
    selectedWilayaCode: Int? = null,
    onWilayaSelected: ((Int?) -> Unit)? = null,
    selectedCategoryId: String? = null,
    onCategorySelected: ((String?) -> Unit)? = null,
    onResetFilters: (() -> Unit)? = null,
    favoriteSalonIds: Set<String> = emptySet(),
    onToggleFavorite: ((Establishment) -> Unit)? = null
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val context = LocalContext.current

    var internalSearchQuery by remember { mutableStateOf("") }
    var internalSelectedWilayaCode by remember { mutableStateOf<Int?>(null) }
    var internalSelectedCategoryId by remember { mutableStateOf<String?>(null) }
    var internalFavoriteIds by remember(favoriteSalonIds) { mutableStateOf(favoriteSalonIds) }

    val activeFavoriteIds = if (onToggleFavorite != null) favoriteSalonIds else internalFavoriteIds
    val handleToggleFavorite: (Establishment) -> Unit = { est ->
        if (onToggleFavorite != null) {
            onToggleFavorite(est)
        } else {
            internalFavoriteIds = if (est.id in internalFavoriteIds) {
                internalFavoriteIds - est.id
            } else {
                internalFavoriteIds + est.id
            }
        }
    }

    val activeSearchQuery = searchQuery ?: internalSearchQuery
    val activeWilayaCode = if (onWilayaSelected != null) selectedWilayaCode else internalSelectedWilayaCode
    val activeCategoryId = if (onCategorySelected != null) selectedCategoryId else internalSelectedCategoryId

    val handleQueryChange: (String) -> Unit = { updated ->
        if (onSearchQueryChange != null) {
            onSearchQueryChange(updated)
        } else {
            internalSearchQuery = updated
        }
    }
    val handleWilayaChange: (Int?) -> Unit = { code ->
        if (onWilayaSelected != null) {
            onWilayaSelected(code)
        } else {
            internalSelectedWilayaCode = code
        }
    }
    val handleCategoryChange: (String?) -> Unit = { catId ->
        if (onCategorySelected != null) {
            onCategorySelected(catId)
        } else {
            internalSelectedCategoryId = catId
        }
    }
    val handleResetFilters: () -> Unit = {
        if (onResetFilters != null) {
            onResetFilters()
        } else {
            handleQueryChange("")
            handleWilayaChange(null)
            handleCategoryChange(null)
        }
    }

    val (rawEstablishments, hasLoaded) = if (establishmentsOverride != null) {
        establishmentsOverride to true
    } else {
        val repository = remember { FirestoreEstablishmentRepository(context) }
        LaunchedEffect(Unit) {
            repository.seedSampleEstablishmentsIfNeeded()
        }
        val state by produceState(
            initialValue = emptyList<Establishment>() to false,
            key1 = repository,
            key2 = activeWilayaCode,
            key3 = activeCategoryId
        ) {
            repository.observeEstablishmentsFiltered(
                wilayaCode = activeWilayaCode,
                categoryId = activeCategoryId
            ).collect { list ->
                value = list to true
            }
        }
        state
    }

    val displayedEstablishments = remember(rawEstablishments, activeSearchQuery, activeWilayaCode, activeCategoryId) {
        filterEstablishments(
            establishments = rawEstablishments,
            query = activeSearchQuery,
            wilayaCode = activeWilayaCode,
            categoryId = activeCategoryId
        )
    }

    val activeCategoryLabel = remember(activeCategoryId, strings) {
        DefaultFirestoreBeautyCategories.find { it.id != null && it.id == activeCategoryId }
            ?.let { strings.pick(it.labelFr, it.labelAr, it.labelEn) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .imePadding()
            .padding(16.dp)
    ) {
        Text(
            text = strings.pick("SALONS CLOUD (FIRESTORE)", "الصالونات السحابية", "CLOUD SALONS (FIRESTORE)"),
            style = MaterialTheme.typography.labelMedium,
            color = colors.accentGoldInk,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = strings.pick(
                "Établissements de beauté synchronisés en temps réel depuis Firestore",
                "المؤسسات المتزامنة في الوقت الفعلي من قاعدة بيانات Firestore",
                "Real-time synchronized beauty establishments from Firestore"
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))

        FirestoreCategoryFilterList(
            selectedCategoryId = activeCategoryId,
            onCategorySelected = handleCategoryChange,
            strings = strings
        )

        Spacer(modifier = Modifier.height(10.dp))

        FirestoreSalonSearchBar(
            searchQuery = activeSearchQuery,
            onSearchQueryChange = handleQueryChange,
            selectedWilayaCode = activeWilayaCode,
            onWilayaSelected = handleWilayaChange,
            strings = strings,
            resultsCount = if (hasLoaded) displayedEstablishments.size else null,
            hasExtraActiveFilter = activeCategoryId != null,
            extraFilterSummary = activeCategoryLabel,
            onResetFilters = handleResetFilters
        )

        Spacer(modifier = Modifier.height(12.dp))

        when {
            !hasLoaded && displayedEstablishments.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = colors.accentGoldInk)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = strings.pick("Chargement des salons cloud...", "جاري تحميل الصالونات...", "Loading cloud salons..."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            displayedEstablishments.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("firestore_salons_empty_state"),
                    contentAlignment = Alignment.TopCenter
                ) {
                    PremiumEmptyState(
                        icon = Icons.Default.Search,
                        title = strings.pick(
                            "Aucun salon trouvé dans cette wilaya",
                            "لم يتم العثور على صالون في هذه الولاية",
                            "No salons found for this search"
                        ),
                        subtitle = strings.pick(
                            "Essayez un autre nom de salon, commune ou sélectionnez parmi les 58 wilayas.",
                            "جرب اسم صالون أو بلدية أخرى أو اختر من بين 58 ولاية.",
                            "Try another salon name, city, or choose from all 58 wilayas."
                        ),
                        actionLabel = strings.pick("Afficher les 58 wilayas", "عرض كل الولايات (58)", "Show all 58 wilayas"),
                        onActionClick = handleResetFilters,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            else -> {
                val listState = rememberLazyListState()
                LaunchedEffect(activeSearchQuery, activeWilayaCode, activeCategoryId) {
                    if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
                        listState.scrollToItem(0)
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("firestore_salons_lazy_column"),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 32.dp)
                ) {
                    items(displayedEstablishments, key = { it.id }) { est ->
                        FirestoreSalonCard(
                            establishment = est,
                            strings = strings,
                            onClick = { onOpenEstablishment(est.id) },
                            isFavorite = est.id in activeFavoriteIds,
                            onToggleFavorite = { handleToggleFavorite(est) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FirestoreSalonCard(
    establishment: Establishment,
    strings: BilingualStrings,
    onClick: () -> Unit,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    Card(
        onClick = onClick,
        shape = RoundedCornerShape(tokens.radius.card),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceCard),
        elevation = CardDefaults.cardElevation(defaultElevation = tokens.elevation.softCard),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("firestore_salon_card_${establishment.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                Image(
                    painter = painterResource(id = establishment.heroImageRes),
                    contentDescription = establishment.nameFr,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (onToggleFavorite != null) {
                    Surface(
                        shape = CircleShape,
                        color = if (isFavorite) {
                            colors.accentGoldInk.copy(alpha = 0.94f)
                        } else {
                            colors.surfaceElevated.copy(alpha = 0.90f)
                        },
                        border = BorderStroke(
                            width = 0.85.dp,
                            color = if (isFavorite) colors.accentGoldInk else colors.borderSubtle.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    ) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("firestore_salon_fav_btn_${establishment.id}")
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (isFavorite) {
                                    strings.pick("Retirer des favoris", "إزالة من المفضلة", "Remove from favorites")
                                } else {
                                    strings.pick("Ajouter aux favoris", "إضافة إلى المفضلة", "Save to favorites")
                                },
                                tint = if (isFavorite) colors.onGoldCta else colors.inkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(tokens.radius.pill))
                        .background(colors.surfaceElevated.copy(alpha = 0.9f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = colors.accentGoldInk,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = String.format("%.1f", establishment.rating),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "(${establishment.reviewCount})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.pick(establishment.nameFr, establishment.nameAr, establishment.nameEn),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    if (establishment.isVerifiedDemo) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = strings.verifiedBadge,
                            tint = colors.accentGoldInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = strings.pick(establishment.taglineFr, establishment.taglineAr, establishment.taglineEn),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                    maxLines = 2
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = colors.accentGoldInk,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${establishment.communeNameFr} (Wilaya ${establishment.wilayaCode})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkSecondary
                        )
                    }

                    Text(
                        text = "${strings.startingFromLabel} ${establishment.startingPriceDzd} ${strings.currencySuffix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
