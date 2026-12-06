package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Style
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.factory.PremiumFilterChip
import com.example.ui.strings.BilingualStrings

data class FirestoreBeautyCategoryOption(
    val id: String?,
    val labelFr: String,
    val labelAr: String,
    val labelEn: String,
    val icon: ImageVector
)

val DefaultFirestoreBeautyCategories: List<FirestoreBeautyCategoryOption> = listOf(
    FirestoreBeautyCategoryOption(
        id = null,
        labelFr = "Toutes",
        labelAr = "الكل",
        labelEn = "All",
        icon = Icons.Default.AutoAwesome
    ),
    FirestoreBeautyCategoryOption(
        id = "cat_coiffure",
        labelFr = "Coiffure",
        labelAr = "الشعر",
        labelEn = "Hair",
        icon = Icons.Default.ContentCut
    ),
    FirestoreBeautyCategoryOption(
        id = "cat_visage",
        labelFr = "Soins Visage",
        labelAr = "العناية بالبشرة",
        labelEn = "Skin Care",
        icon = Icons.Default.Face
    ),
    FirestoreBeautyCategoryOption(
        id = "cat_onglerie",
        labelFr = "Onglerie",
        labelAr = "الأظافر",
        labelEn = "Nails",
        icon = Icons.Default.Brush
    ),
    FirestoreBeautyCategoryOption(
        id = "cat_hammam",
        labelFr = "Hammam & Spa",
        labelAr = "حمام وسبا",
        labelEn = "Spa",
        icon = Icons.Default.Spa
    ),
    FirestoreBeautyCategoryOption(
        id = "cat_mariage",
        labelFr = "Mariée",
        labelAr = "العرائس",
        labelEn = "Bridal",
        icon = Icons.Default.Favorite
    ),
    FirestoreBeautyCategoryOption(
        id = "cat_barbier",
        labelFr = "Barbier",
        labelAr = "حلاقة رجالية",
        labelEn = "Barber",
        icon = Icons.Default.Style
    )
)

/**
 * Reusable horizontal beauty category filter list for Firestore-backed salon search results.
 */
@Composable
fun FirestoreCategoryFilterList(
    selectedCategoryId: String?,
    onCategorySelected: (String?) -> Unit,
    strings: BilingualStrings,
    modifier: Modifier = Modifier,
    categories: List<FirestoreBeautyCategoryOption> = DefaultFirestoreBeautyCategories
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("firestore_category_filter_list"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(horizontal = 2.dp)
    ) {
        items(
            items = categories,
            key = { it.id ?: "all_categories" }
        ) { category ->
            val isSelected = selectedCategoryId == category.id
            val testTag = if (category.id == null) {
                "firestore_category_chip_all"
            } else {
                "firestore_category_chip_${category.id}"
            }
            PremiumFilterChip(
                selected = isSelected,
                onClick = {
                    val nextId = if (category.id != null && isSelected) null else category.id
                    onCategorySelected(nextId)
                },
                label = strings.pick(category.labelFr, category.labelAr, category.labelEn),
                leadingIcon = category.icon,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
