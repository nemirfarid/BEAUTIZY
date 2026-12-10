package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlgeriaGeoData
import com.example.data.WilayaInfo
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumFilterChip
import com.example.ui.factory.PremiumSearchField
import com.example.ui.strings.BilingualStrings

private val FeaturedWilayaCodes = listOf(31, 16, 25, 13, 23, 6, 19)

/**
 * Reusable search & 58-wilaya territorial filter bar for Firestore-backed salons.
 * Filters by salon name, commune/address, and any of the 58 official Algerian wilayas.
 */
@Composable
fun FirestoreSalonSearchBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedWilayaCode: Int?,
    onWilayaSelected: (Int?) -> Unit,
    strings: BilingualStrings,
    modifier: Modifier = Modifier,
    resultsCount: Int? = null,
    hasExtraActiveFilter: Boolean = false,
    extraFilterSummary: String? = null,
    onResetFilters: () -> Unit = {
        onSearchQueryChange("")
        onWilayaSelected(null)
    }
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    var showWilayaSheet by remember { mutableStateOf(false) }

    val selectedWilaya: WilayaInfo? = remember(selectedWilayaCode) {
        selectedWilayaCode?.let { AlgeriaGeoData.getWilayaByCode(it) }
    }

    val quickWilayaCodes = remember(selectedWilayaCode) {
        buildList {
            if (selectedWilayaCode != null && selectedWilayaCode !in FeaturedWilayaCodes) {
                add(selectedWilayaCode)
            }
            addAll(FeaturedWilayaCodes)
        }.distinct()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PremiumSearchField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = strings.pick(
                    "Nom du salon, commune ou wilaya (01-58)...",
                    "اسم الصالون، البلدية أو الولاية (01-58)...",
                    "Salon name, city or wilaya (01-58)..."
                ),
                clearContentDescription = strings.pick(
                    "Effacer la recherche",
                    "مسح البحث",
                    "Clear search"
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("firestore_salon_search_input")
            )

            Surface(
                shape = RoundedCornerShape(tokens.radius.pill),
                color = if (selectedWilaya != null) colors.accentLightGold else colors.surfaceCard,
                border = BorderStroke(
                    width = if (selectedWilaya != null) 1.dp else 0.8.dp,
                    color = if (selectedWilaya != null) colors.accentGoldTrim else colors.borderSubtle
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(tokens.radius.pill))
                    .clickable { showWilayaSheet = true }
                    .testTag("firestore_wilaya_picker_btn")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = strings.pick(
                            "Choisir parmi les 58 wilayas",
                            "اختر من بين 58 ولاية",
                            "Choose from 58 wilayas"
                        ),
                        tint = if (selectedWilaya != null) colors.onGoldCta else colors.accentGoldInk,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = selectedWilaya?.codeStr ?: "58",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedWilaya != null) colors.onGoldCta else colors.inkPrimary
                    )
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "all_58") {
                PremiumFilterChip(
                    selected = selectedWilayaCode == null,
                    onClick = { onWilayaSelected(null) },
                    label = strings.pick("58 Wilayas", "58 ولاية", "All 58 Wilayas"),
                    modifier = Modifier.testTag("firestore_wilaya_chip_all")
                )
            }

            items(quickWilayaCodes, key = { it }) { code ->
                val wilaya = AlgeriaGeoData.getWilayaByCode(code)
                val isSelected = selectedWilayaCode == code
                PremiumFilterChip(
                    selected = isSelected,
                    onClick = {
                        onWilayaSelected(if (isSelected) null else code)
                    },
                    label = "${wilaya.codeStr} - ${strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn)}",
                    modifier = Modifier.testTag("firestore_wilaya_chip_${wilaya.codeStr}")
                )
            }

            item(key = "more_58_sheet") {
                PremiumFilterChip(
                    selected = false,
                    onClick = { showWilayaSheet = true },
                    label = strings.pick("Toutes (58)...", "كل الولايات...", "More (58)..."),
                    leadingIcon = Icons.Default.Tune,
                    modifier = Modifier.testTag("firestore_wilaya_more_chip")
                )
            }
        }

        val hasActiveFilter = searchQuery.isNotBlank() || selectedWilayaCode != null || hasExtraActiveFilter
        if (resultsCount != null || hasActiveFilter) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val territorySummary = if (selectedWilaya != null) {
                    "${selectedWilaya.codeStr} - ${strings.pick(selectedWilaya.nameFr, selectedWilaya.nameAr, selectedWilaya.nameEn)}"
                } else {
                    strings.pick("58 Wilayas", "58 ولاية", "58 Wilayas")
                }
                val combinedFilterSummary = if (!extraFilterSummary.isNullOrBlank()) {
                    "$territorySummary • $extraFilterSummary"
                } else {
                    territorySummary
                }
                val countLabel = if (resultsCount != null) {
                    strings.pick(
                        "$resultsCount salon(s) • $combinedFilterSummary",
                        "$resultsCount صالون • $combinedFilterSummary",
                        "$resultsCount salon(s) • $combinedFilterSummary"
                    )
                } else {
                    combinedFilterSummary
                }
                Text(
                    text = countLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.inkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                if (hasActiveFilter) {
                    TextButton(
                        onClick = onResetFilters,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("firestore_clear_filters_btn"),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            tint = colors.accentGoldInk,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.pick("Réinitialiser", "إعادة ضبط", "Reset"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showWilayaSheet) {
        All58WilayasPickerSheet(
            selectedWilayaCode = selectedWilayaCode,
            strings = strings,
            onSelectWilaya = { code ->
                onWilayaSelected(code)
                showWilayaSheet = false
            },
            onDismiss = { showWilayaSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun All58WilayasPickerSheet(
    selectedWilayaCode: Int?,
    strings: BilingualStrings,
    onSelectWilaya: (Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var wilayaQuery by remember { mutableStateOf("") }

    val filteredWilayas = remember(wilayaQuery) {
        val q = wilayaQuery.trim().lowercase()
        if (q.isEmpty()) {
            AlgeriaGeoData.allWilayas
        } else {
            AlgeriaGeoData.allWilayas.filter { w ->
                w.codeStr.contains(q) ||
                    w.code.toString() == q ||
                    w.nameFr.lowercase().contains(q) ||
                    w.nameAr.lowercase().contains(q) ||
                    w.nameEn.lowercase().contains(q)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surfaceElevated,
        contentColor = colors.inkPrimary,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        modifier = Modifier.testTag("firestore_wilaya_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.pick(
                    "Rechercher dans les 58 Wilayas",
                    "البحث في 58 ولاية جزائرية",
                    "Search across 58 Algerian Wilayas"
                ),
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
                fontWeight = FontWeight.Bold
            )

            PremiumSearchField(
                value = wilayaQuery,
                onValueChange = { wilayaQuery = it },
                placeholder = strings.searchWilayaHint,
                clearContentDescription = strings.pick("Effacer", "مسح", "Clear"),
                modifier = Modifier.testTag("firestore_wilaya_sheet_search")
            )

            Surface(
                shape = RoundedCornerShape(tokens.radius.card),
                color = if (selectedWilayaCode == null) colors.accentChampagne.copy(alpha = 0.35f) else colors.surfaceCard,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (selectedWilayaCode == null) colors.accentGoldTrim else colors.borderSubtle
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(tokens.radius.card))
                    .clickable { onSelectWilaya(null) }
                    .testTag("firestore_wilaya_option_all")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = strings.pick(
                            "Toutes les 58 Wilayas d'Algérie",
                            "جميع الولايات الجزائرية (58 ولاية)",
                            "All 58 Algerian Wilayas"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.inkPrimary
                    )
                    if (selectedWilayaCode == null) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = colors.accentGoldInk,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .testTag("firestore_wilaya_sheet_list"),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(filteredWilayas, key = { it.code }) { wilaya ->
                    val isSelected = selectedWilayaCode == wilaya.code
                    Surface(
                        shape = RoundedCornerShape(tokens.radius.card),
                        color = if (isSelected) colors.accentChampagne.copy(alpha = 0.38f) else colors.surfaceCard,
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 0.7.dp,
                            color = if (isSelected) colors.accentGoldTrim else colors.borderSubtle
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(tokens.radius.card))
                            .clickable { onSelectWilaya(wilaya.code) }
                            .testTag("firestore_wilaya_option_${wilaya.codeStr}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(tokens.radius.pill),
                                color = if (isSelected) colors.accentLightGold else colors.surfaceBeige
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = wilaya.codeStr,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) colors.onGoldCta else colors.accentGoldInk
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (strings.isArabic) {
                                        "${wilaya.nameFr} • ${wilaya.totalOfficialCommunes} ${strings.officialCommunesCountLabel}"
                                    } else {
                                        "${wilaya.nameAr} • ${wilaya.totalOfficialCommunes} ${strings.officialCommunesCountLabel}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.inkSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = colors.accentGoldInk,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
