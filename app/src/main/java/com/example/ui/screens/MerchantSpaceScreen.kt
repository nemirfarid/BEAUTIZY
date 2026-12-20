package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlgeriaGeoData
import com.example.data.AlgerianValidation
import com.example.data.ExportedReportResult
import com.example.data.MerchantProductEntity
import com.example.data.MerchantTransactionEntity
import com.example.data.OrderEntity
import com.example.data.SupplierEntity
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.DemoRecordBadge
import com.example.ui.components.PressableScaleCard
import com.example.ui.components.formatDzd
import com.example.ui.factory.CoutureCashflowBarChart
import com.example.ui.factory.CoutureOrderTrackingRibbon
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumBadge
import com.example.ui.factory.PremiumBadgeTone
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumEmptyState
import com.example.ui.factory.PremiumFilterChip
import com.example.ui.factory.PremiumSearchField
import com.example.ui.factory.PremiumSectionHeader
import com.example.ui.factory.PremiumTabBar
import com.example.ui.factory.PremiumTextField
import com.example.ui.strings.BilingualStrings

@Composable
fun MerchantSpaceScreen(
    strings: BilingualStrings,
    products: List<MerchantProductEntity>,
    orders: List<OrderEntity>,
    suppliers: List<SupplierEntity>,
    transactions: List<MerchantTransactionEntity>,
    selectedWilayaCode: Int,
    lastExportedReport: ExportedReportResult?,
    onRecordPosSale: (Map<String, Int>, String, String, Int) -> Unit,
    onAddProduct: (String, String, String, String, Int, Int, Int) -> Unit,
    onAdjustStock: (MerchantProductEntity, Int) -> Unit,
    onUpdateProductPrice: (String, Int) -> Unit,
    onUpdateOrderStatus: (Int, String) -> Unit,
    onAddSupplier: (String, String, Int, String, Int) -> Unit,
    onPaySupplier: (SupplierEntity, Int) -> Unit,
    onAddTransaction: (String, String, String, Int) -> Unit,
    onExportReport: (String) -> Unit,
    onDismissExportPreview: () -> Unit,
    /** The validated merchant's own shop; null shows the demonstration shop as before. */
    shopName: String? = null,
    serverStatusBanner: (@Composable () -> Unit)? = null
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    var selectedTab by remember { mutableIntStateOf(0) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val tabs = listOf(
        strings.merchantTabPos,
        strings.merchantTabStock,
        strings.merchantTabOrders,
        strings.merchantTabSuppliers,
        strings.merchantTabFinances
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .imePadding()
    ) {
        if (!shopName.isNullOrBlank()) {
            Text(
                text = shopName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.inkPrimary,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("merchant_space_shop_name")
            )
        }
        serverStatusBanner?.invoke()
        PremiumTabBar(
            tabs = tabs,
            selectedIndex = selectedTab,
            onSelect = { idx ->
                selectedTab = idx
                feedbackMsg = null
            },
            scrollable = true,
            tabTestTagPrefix = "merchant_tab"
        )

        AnimatedVisibility(visible = feedbackMsg != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(tokens.radius.input),
                color = colors.statusSuccess.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, colors.statusSuccess)
            ) {
                Text(
                    text = feedbackMsg.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.statusSuccess,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }

        when (selectedTab) {
            0 -> MerchantPosTab(
                strings = strings,
                products = products,
                onCheckoutPos = { basket, name, phone, discount ->
                    onRecordPosSale(basket, name, phone, discount)
                    feedbackMsg = strings.posSaleRecordedMsg
                }
            )

            1 -> MerchantStockTab(
                strings = strings,
                products = products,
                onAddProduct = { nFr, nAr, brand, sup, cost, sale, qty ->
                    onAddProduct(nFr, nAr, brand, sup, cost, sale, qty)
                    feedbackMsg = strings.pick(
                        "Produit ajouté au stock.",
                        "تمت إضافة المنتج إلى المخزون بنجاح.",
                        "Product added to stock."
                    )
                },
                onAdjustStock = onAdjustStock,
                onUpdateProductPrice = onUpdateProductPrice
            )

            2 -> MerchantOrdersTab(
                strings = strings,
                orders = orders,
                onUpdateOrderStatus = { id, status ->
                    onUpdateOrderStatus(id, status)
                    feedbackMsg = strings.pick(
                        "Statut commande mis à jour : $status",
                        "تم تحديث حالة الطلب: $status",
                        "Order status updated: $status"
                    )
                }
            )

            3 -> MerchantSuppliersTab(
                strings = strings,
                suppliers = suppliers,
                selectedWilayaCode = selectedWilayaCode,
                onAddSupplier = { name, phone, wCode, spec, bal ->
                    onAddSupplier(name, phone, wCode, spec, bal)
                    feedbackMsg = strings.pick(
                        "Fournisseur enregistré.",
                        "تم حفظ المورد بنجاح.",
                        "Supplier saved."
                    )
                },
                onPaySupplier = { sup, amount ->
                    onPaySupplier(sup, amount)
                    feedbackMsg = strings.pick(
                        "Règlement de ${formatDzd(amount, strings.currencySuffix)} enregistré en dépense.",
                        "تم تسجيل دفع ${formatDzd(amount, strings.currencySuffix)} في المصاريف.",
                        "Payment of ${formatDzd(amount, strings.currencySuffix)} logged as expense."
                    )
                }
            )

            4 -> MerchantFinancesTab(
                strings = strings,
                transactions = transactions,
                orders = orders,
                onAddTransaction = { type, cat, desc, amount ->
                    onAddTransaction(type, cat, desc, amount)
                    feedbackMsg = strings.pick(
                        "Écriture financière enregistrée.",
                        "تم تسجيل العملية المالية.",
                        "Financial entry recorded."
                    )
                },
                onExportReport = onExportReport
            )
        }
    }

    if (lastExportedReport != null) {
        AlertDialog(
            onDismissRequest = onDismissExportPreview,
            containerColor = colors.surfaceElevated,
            titleContentColor = colors.inkPrimary,
            textContentColor = colors.inkPrimary,
            shape = RoundedCornerShape(tokens.radius.sheet),
            title = {
                Text(
                    text = "${strings.exportSavedTitle} (${lastExportedReport.format})",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lastExportedReport.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = lastExportedReport.filePath,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkSecondary
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceBeige,
                        border = if (colors.isDark) BorderStroke(0.75.dp, colors.borderSubtle) else null
                    ) {
                        Text(
                            text = lastExportedReport.contentPreview,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = colors.inkPrimary,
                            modifier = Modifier
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState())
                        )
                    }
                }
            },
            confirmButton = {
                PremiumButton(
                    text = strings.shareReportBtn,
                    leadingIcon = Icons.Default.Share,
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, lastExportedReport.fileName)
                            putExtra(Intent.EXTRA_TEXT, lastExportedReport.contentPreview)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, strings.shareReportBtn))
                    },
                    modifier = Modifier.testTag("share_exported_report_btn")
                )
            },
            dismissButton = {
                PremiumButton(
                    text = strings.closeBtn,
                    onClick = onDismissExportPreview,
                    style = PremiumButtonStyle.SECONDARY,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("close_export_dialog_btn")
                )
            }
        )
    }
}

@Composable
private fun MerchantPosTab(
    strings: BilingualStrings,
    products: List<MerchantProductEntity>,
    onCheckoutPos: (Map<String, Int>, String, String, Int) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val basket = remember { mutableStateMapOf<String, Int>() }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("+213 5") }
    var discountInput by remember { mutableStateOf("0") }

    val stockMap = products.associateBy { it.productId }
    val subtotal = basket.entries.sumOf { (id, qty) -> (stockMap[id]?.salePriceDzd ?: 0) * qty }
    val discount = (discountInput.toIntOrNull() ?: 0).coerceIn(0, subtotal)
    val netTotal = (subtotal - discount).coerceAtLeast(0)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PremiumCard(
                elevated = true,
                highlighted = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PointOfSale,
                                contentDescription = null,
                                tint = colors.accentGoldInk
                            )
                            Text(
                                text = strings.merchantTabPos,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = formatDzd(netTotal, strings.currencySuffix),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (basket.isNotEmpty()) {
                        HorizontalDivider(color = colors.borderSubtle)
                        basket.forEach { (prodId, qty) ->
                            val prod = stockMap[prodId]
                            if (prod != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${qty}x ${strings.pick(prod.nameFr, prod.nameAr, prod.nameEn)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.inkPrimary,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        PremiumButton(
                                            text = "-",
                                            onClick = {
                                                if (qty <= 1) basket.remove(prodId) else basket[prodId] = qty - 1
                                            },
                                            style = PremiumButtonStyle.SECONDARY,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                        PremiumButton(
                                            text = "+",
                                            onClick = {
                                                if (qty < prod.stockQuantity) basket[prodId] = qty + 1
                                            },
                                            style = PremiumButtonStyle.OUTLINED,
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumTextField(
                            value = customerName,
                            onValueChange = { customerName = it },
                            label = strings.fullNameLabel,
                            modifier = Modifier.weight(1f)
                        )
                        PremiumTextField(
                            value = discountInput,
                            onValueChange = { discountInput = it.filter { c -> c.isDigit() } },
                            label = strings.posDiscountLabel,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(124.dp)
                        )
                    }
                    PremiumTextField(
                        value = customerPhone,
                        onValueChange = { customerPhone = it },
                        label = strings.phoneLabel,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.posSubtotalLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = formatDzd(subtotal, strings.currencySuffix),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    PremiumButton(
                        text = strings.posCheckoutBtn,
                        onClick = {
                            if (basket.isNotEmpty()) {
                                onCheckoutPos(basket.toMap(), customerName.trim(), customerPhone.trim(), discount)
                                basket.clear()
                                discountInput = "0"
                                customerName = ""
                            }
                        },
                        enabled = basket.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pos_checkout_btn")
                    )
                }
            }
        }

        item {
            PremiumSectionHeader(
                eyebrow = strings.pick("POS CAISSE BOUTIQUE", "نقطة البيع", "POS REGISTER"),
                title = strings.pick(
                    "Catalogue Caisse POS",
                    "كتالوج صندوق البيع",
                    "POS Register Catalog"
                ),
                subtitle = strings.pick(
                    "Touchez un produit pour l'ajouter au ticket POS",
                    "اضغط على أي منتج لإضافته إلى فاتورة الصندوق",
                    "Tap a product to add to POS ticket"
                )
            )
        }

        items(products, key = { it.productId }) { prod ->
            val inBasket = basket[prod.productId] ?: 0
            val lowStock = prod.stockQuantity <= prod.minStockAlert
            PressableScaleCard(
                onClick = {
                    if (inBasket < prod.stockQuantity) {
                        basket[prod.productId] = inBasket + 1
                    }
                },
                testTagName = "pos_product_card_${prod.productId}"
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.pick(prod.nameFr, prod.nameAr, prod.nameEn),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${prod.sku} • ${strings.inStockLabel}: ${prod.stockQuantity}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (lowStock) colors.statusError else colors.inkSecondary,
                            fontWeight = if (lowStock) FontWeight.SemiBold else FontWeight.Normal
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formatDzd(prod.salePriceDzd, strings.currencySuffix),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold
                        )
                        if (inBasket > 0) {
                            PremiumBadge(
                                text = "x$inBasket",
                                tone = PremiumBadgeTone.SUCCESS
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantStockTab(
    strings: BilingualStrings,
    products: List<MerchantProductEntity>,
    onAddProduct: (String, String, String, String, Int, Int, Int) -> Unit,
    onAdjustStock: (MerchantProductEntity, Int) -> Unit,
    onUpdateProductPrice: (String, Int) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    var nameFr by remember { mutableStateOf("") }
    var nameAr by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var supplier by remember { mutableStateOf("") }
    var costDzd by remember { mutableStateOf("1800") }
    var saleDzd by remember { mutableStateOf("3200") }
    var qty by remember { mutableStateOf("12") }
    var stockQuery by remember { mutableStateOf("") }
    var lowStockOnly by remember { mutableStateOf(false) }

    val lowStockCount = products.count { it.stockQuantity <= it.minStockAlert }
    val filteredProducts = remember(products, stockQuery, lowStockOnly) {
        val q = stockQuery.trim().lowercase()
        products.filter { prod ->
            val matchesQuery = q.isBlank() ||
                prod.nameFr.lowercase().contains(q) ||
                prod.nameAr.contains(q) ||
                prod.nameEn.lowercase().contains(q) ||
                prod.sku.lowercase().contains(q) ||
                prod.brand.lowercase().contains(q)
            val matchesStock = !lowStockOnly || prod.stockQuantity <= prod.minStockAlert
            matchesQuery && matchesStock
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PremiumCard(
                elevated = true,
                highlighted = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = colors.accentGoldInk
                        )
                        Text(
                            text = strings.addProductTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    PremiumTextField(
                        value = nameFr,
                        onValueChange = { nameFr = it },
                        label = strings.serviceNameFrHint,
                        modifier = Modifier.testTag("merchant_product_name_input")
                    )
                    PremiumTextField(
                        value = nameAr,
                        onValueChange = { nameAr = it },
                        label = strings.serviceNameArHint
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumTextField(
                            value = brand,
                            onValueChange = { brand = it },
                            label = strings.pick("Marque", "العلامة", "Brand"),
                            modifier = Modifier.weight(1f)
                        )
                        PremiumTextField(
                            value = supplier,
                            onValueChange = { supplier = it },
                            label = strings.merchantTabSuppliers,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PremiumTextField(
                            value = costDzd,
                            onValueChange = { costDzd = it.filter { c -> c.isDigit() } },
                            label = strings.pick("Achat DA", "الشراء", "Cost"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        PremiumTextField(
                            value = saleDzd,
                            onValueChange = { saleDzd = it.filter { c -> c.isDigit() } },
                            label = strings.pick("Vente DA", "البيع", "Sale"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        PremiumTextField(
                            value = qty,
                            onValueChange = { qty = it.filter { c -> c.isDigit() } },
                            label = strings.pick("Qté", "الكمية", "Qty"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    PremiumButton(
                        text = strings.addProductTitle,
                        leadingIcon = Icons.Default.Add,
                        onClick = {
                            if (nameFr.isNotBlank()) {
                                onAddProduct(
                                    nameFr.trim(),
                                    nameAr.ifBlank { nameFr.trim() },
                                    brand.trim(),
                                    supplier.trim(),
                                    costDzd.toIntOrNull() ?: 1800,
                                    saleDzd.toIntOrNull() ?: 3200,
                                    qty.toIntOrNull() ?: 10
                                )
                                nameFr = ""
                                nameAr = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("merchant_add_product_btn")
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PremiumSearchField(
                    value = stockQuery,
                    onValueChange = { stockQuery = it },
                    placeholder = strings.pick(
                        "Rechercher SKU, produit ou marque...",
                        "ابحث بالرمز أو المنتج أو العلامة...",
                        "Search SKU, product or brand..."
                    ),
                    modifier = Modifier.testTag("merchant_stock_search_input")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PremiumFilterChip(
                        selected = !lowStockOnly,
                        label = strings.pick(
                            "Tout (${products.size})",
                            "الكل (${products.size})",
                            "All (${products.size})"
                        ),
                        onClick = { lowStockOnly = false }
                    )
                    PremiumFilterChip(
                        selected = lowStockOnly,
                        label = strings.pick(
                            "Stock critique ($lowStockCount)",
                            "مخزون منخفض ($lowStockCount)",
                            "Low stock ($lowStockCount)"
                        ),
                        onClick = { lowStockOnly = !lowStockOnly },
                        modifier = Modifier.testTag("merchant_stock_low_only_chip")
                    )
                }
            }
        }

        if (filteredProducts.isEmpty()) {
            item {
                PremiumEmptyState(
                    icon = Icons.Default.Inventory2,
                    title = strings.pick("Aucun article correspondant", "لا توجد منتجات مطابقة", "No matching inventory items"),
                    subtitle = strings.pick(
                        "Modifiez la recherche ou désactivez le filtre stock critique.",
                        "عدّل البحث أو أظهر جميع المنتجات.",
                        "Adjust your search query or show all stock items."
                    )
                )
            }
        }

        items(filteredProducts, key = { it.productId }) { prod ->
            val lowStock = prod.stockQuantity <= prod.minStockAlert
            PremiumCard(
                highlighted = lowStock,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.pick(prod.nameFr, prod.nameAr, prod.nameEn),
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${prod.sku} • ${prod.brand} • ${prod.supplierName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkSecondary
                            )
                        }
                        if (lowStock) {
                            Spacer(modifier = Modifier.width(8.dp))
                            PremiumBadge(
                                text = strings.stockLowAlertBadge,
                                tone = PremiumBadgeTone.ERROR,
                                leadingIcon = Icons.Default.Warning
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${formatDzd(prod.salePriceDzd, strings.currencySuffix)} • Stock: ${prod.stockQuantity}",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            PremiumButton(
                                text = "-1",
                                onClick = { onAdjustStock(prod, -1) },
                                style = PremiumButtonStyle.SECONDARY,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("stock_dec_${prod.productId}")
                            )
                            PremiumButton(
                                text = "+1",
                                onClick = { onAdjustStock(prod, 1) },
                                style = PremiumButtonStyle.OUTLINED,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("stock_inc_${prod.productId}")
                            )
                            PremiumButton(
                                text = "+10",
                                onClick = { onAdjustStock(prod, 10) },
                                style = PremiumButtonStyle.PRIMARY,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            )
                            PremiumButton(
                                text = "+200 DA",
                                onClick = { onUpdateProductPrice(prod.productId, prod.salePriceDzd + 200) },
                                style = PremiumButtonStyle.SECONDARY,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantOrdersTab(
    strings: BilingualStrings,
    orders: List<OrderEntity>,
    onUpdateOrderStatus: (Int, String) -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    var statusFilter by remember { mutableStateOf("ALL") }
    var orderToCancel by remember { mutableStateOf<OrderEntity?>(null) }
    orderToCancel?.let { order ->
        ConfirmActionDialog(
            strings = strings,
            title = strings.pick(
                "Annuler la commande ${order.orderCode} ?",
                "إلغاء الطلب ${order.orderCode}؟",
                "Cancel order ${order.orderCode}?"
            ),
            message = strings.pick(
                "La commande de ${order.customerName} passera en « annulée ».",
                "سيصبح طلب ${order.customerName} «ملغى».",
                "${order.customerName}'s order will be marked as cancelled."
            ),
            confirmLabel = strings.pick("Annuler la commande", "إلغاء الطلب", "Cancel order"),
            onConfirm = { onUpdateOrderStatus(order.id, "CANCELLED") },
            onDismiss = { orderToCancel = null },
            testTagPrefix = "merchant_cancel_order_${order.id}"
        )
    }
    val statusTabs = listOf("ALL", "PENDING", "CONFIRMED", "SHIPPED", "DELIVERED")
    val filteredOrders = remember(orders, statusFilter) {
        if (statusFilter == "ALL") orders else orders.filter { it.status == statusFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(statusTabs) { st ->
                    val label = when (st) {
                        "ALL" -> strings.filterAll
                        "PENDING" -> strings.orderPending
                        "CONFIRMED" -> strings.orderConfirmed
                        "SHIPPED" -> strings.orderShipped
                        "DELIVERED" -> strings.orderDelivered
                        else -> st
                    }
                    PremiumFilterChip(
                        label = label,
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        modifier = Modifier.testTag("merchant_orders_filter_$st")
                    )
                }
            }
        }

        if (filteredOrders.isEmpty()) {
            item {
                PremiumEmptyState(
                    icon = Icons.Default.LocalShipping,
                    title = strings.merchantTabOrders,
                    subtitle = strings.pick(
                        "Aucune commande pour ce statut. Passez une vente POS ou une commande Boutique.",
                        "لا توجد طلبات مسجلة لهذه الحالة.",
                        "No orders in this status. Record a POS sale or Marketplace order."
                    )
                )
            }
        } else {
            items(filteredOrders, key = { it.id }) { order ->
                val statusLabel = when (order.status) {
                    "PENDING" -> strings.orderPending
                    "CONFIRMED" -> strings.orderConfirmed
                    "SHIPPED" -> strings.orderShipped
                    "DELIVERED" -> strings.orderDelivered
                    else -> strings.statusCancelled
                }
                val statusTone = when (order.status) {
                    "DELIVERED" -> PremiumBadgeTone.SUCCESS
                    "CANCELLED" -> PremiumBadgeTone.ERROR
                    else -> PremiumBadgeTone.GOLD
                }
                PremiumCard(
                    highlighted = order.status == "PENDING" || order.status == "CONFIRMED",
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${order.orderCode} • ${order.source}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            PremiumBadge(
                                text = statusLabel,
                                tone = statusTone
                            )
                        }
                        Text(
                            text = "${order.customerName} (${order.customerPhone}) — W.${order.wilayaCode} ${order.communeName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkPrimary
                        )
                        Text(
                            text = order.itemsSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = "${formatDzd(order.totalDzd, strings.currencySuffix)} • ${order.paymentMethod}",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Bold
                        )
                        if (order.status != "CANCELLED") {
                            CoutureOrderTrackingRibbon(
                                status = order.status,
                                stepLabels = listOf(
                                    strings.orderPending,
                                    strings.orderConfirmed,
                                    strings.orderShipped,
                                    strings.orderDelivered
                                ),
                                modifier = Modifier.testTag("merchant_order_tracking_${order.id}")
                            )
                        }
                        if (order.status != "DELIVERED" && order.status != "CANCELLED") {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                val nextStatus = when (order.status) {
                                    "PENDING" -> "CONFIRMED"
                                    "CONFIRMED" -> "SHIPPED"
                                    else -> "DELIVERED"
                                }
                                val nextStatusLabel = when (nextStatus) {
                                    "CONFIRMED" -> strings.orderConfirmed
                                    "SHIPPED" -> strings.orderShipped
                                    else -> strings.orderDelivered
                                }
                                PremiumButton(
                                    text = strings.pick("Annuler la commande", "إلغاء الطلب", "Cancel order"),
                                    style = PremiumButtonStyle.DESTRUCTIVE,
                                    onClick = { orderToCancel = order },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("merchant_cancel_order_btn_${order.id}")
                                )
                                PremiumButton(
                                    text = strings.pick("Marquer : $nextStatusLabel", "تحديد: $nextStatusLabel", "Mark: $nextStatusLabel"),
                                    style = PremiumButtonStyle.PRIMARY,
                                    onClick = { onUpdateOrderStatus(order.id, nextStatus) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    modifier = Modifier.testTag("order_advance_${order.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantSuppliersTab(
    strings: BilingualStrings,
    suppliers: List<SupplierEntity>,
    selectedWilayaCode: Int,
    onAddSupplier: (String, String, Int, String, Int) -> Unit,
    onPaySupplier: (SupplierEntity, Int) -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+213 5") }
    var specialty by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("15000") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PremiumCard(
                elevated = true,
                highlighted = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Storefront,
                            contentDescription = null,
                            tint = colors.accentGoldInk
                        )
                        Text(
                            text = strings.supplierAddTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    PremiumTextField(
                        value = name,
                        onValueChange = { name = it; errorMsg = null },
                        label = strings.pick("Raison sociale", "اسم المورد", "Supplier Name")
                    )
                    PremiumTextField(
                        value = phone,
                        onValueChange = { phone = it; errorMsg = null },
                        label = strings.phoneLabel,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumTextField(
                            value = specialty,
                            onValueChange = { specialty = it },
                            label = strings.pick("Gamme / Produits", "التخصص", "Specialty"),
                            modifier = Modifier.weight(1f)
                        )
                        PremiumTextField(
                            value = balance,
                            onValueChange = { balance = it.filter { c -> c.isDigit() } },
                            label = strings.pick("Solde dû DA", "الرصيد د.ج", "Balance DZD"),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(124.dp)
                        )
                    }
                    if (errorMsg != null) {
                        Text(
                            text = errorMsg.orEmpty(),
                            color = colors.statusError,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    PremiumButton(
                        text = strings.supplierAddTitle,
                        onClick = {
                            when {
                                name.isBlank() -> errorMsg = strings.authErrorRequiredFields
                                !AlgerianValidation.isValidAlgerianPhone(phone) -> errorMsg = strings.authErrorInvalidPhone
                                else -> {
                                    onAddSupplier(
                                        name.trim(),
                                        AlgerianValidation.formatAlgerianPhone(phone),
                                        selectedWilayaCode,
                                        specialty.ifBlank { "Cosmétiques DZ" },
                                        balance.toIntOrNull() ?: 0
                                    )
                                    name = ""
                                    specialty = ""
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("merchant_add_supplier_btn")
                    )
                }
            }
        }

        items(suppliers, key = { it.id }) { sup ->
            val wilaya = AlgeriaGeoData.getWilayaByCode(sup.wilayaCode)
            PremiumCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = sup.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.inkPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            if (sup.isDemoRecord) DemoRecordBadge(strings.demoBadge)
                        }
                        Text(
                            text = "${sup.phone} • ${wilaya.codeStr} ${strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.accentGoldInk,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = sup.specialty,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                        Text(
                            text = "${strings.pick("Solde dû", "الرصيد المستحق", "Balance Due")}: ${formatDzd(sup.balanceDzd, strings.currencySuffix)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sup.balanceDzd > 0) colors.statusError else colors.statusSuccess,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (sup.balanceDzd > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        PremiumButton(
                            text = strings.supplierPayBtn,
                            onClick = { onPaySupplier(sup, 5000.coerceAtMost(sup.balanceDzd)) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier.testTag("supplier_pay_btn_${sup.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantFinancesTab(
    strings: BilingualStrings,
    transactions: List<MerchantTransactionEntity>,
    orders: List<OrderEntity>,
    onAddTransaction: (String, String, String, Int) -> Unit,
    onExportReport: (String) -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    var txDesc by remember { mutableStateOf("") }
    var txAmount by remember { mutableStateOf("2500") }

    val totalRevenue = transactions.filter { it.type == "REVENUE" }.sumOf { it.amountDzd }
    val totalExpenses = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amountDzd }
    val netBalance = totalRevenue - totalExpenses
    val validOrders = orders.filter { it.status != "CANCELLED" }
    val avgOrderDzd = if (validOrders.isEmpty()) 0 else validOrders.sumOf { it.totalDzd } / validOrders.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("merchant_finances_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FinanceKpiMini(
                    title = strings.financeRevenueLabel,
                    value = formatDzd(totalRevenue, strings.currencySuffix),
                    color = colors.statusSuccess,
                    modifier = Modifier.weight(1f)
                )
                FinanceKpiMini(
                    title = strings.financeExpenseLabel,
                    value = formatDzd(totalExpenses, strings.currencySuffix),
                    color = colors.statusError,
                    modifier = Modifier.weight(1f)
                )
                FinanceKpiMini(
                    title = strings.financeNetProfitLabel,
                    value = formatDzd(netBalance, strings.currencySuffix),
                    color = colors.accentGoldInk,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PremiumButton(
                        text = strings.exportCsvBtn,
                        leadingIcon = Icons.Default.FileDownload,
                        style = PremiumButtonStyle.PRIMARY,
                        onClick = { onExportReport("CSV") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_csv_btn")
                    )
                    PremiumButton(
                        text = strings.exportTxtBtn,
                        leadingIcon = Icons.Default.FileDownload,
                        style = PremiumButtonStyle.OUTLINED,
                        onClick = { onExportReport("TXT") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_txt_btn")
                    )
                }
                PremiumButton(
                    text = strings.pick("Clôture Z de Caisse du Jour", "إغلاق الصندوق اليومي Z", "Daily POS Z-Closure Report"),
                    leadingIcon = Icons.Default.PointOfSale,
                    style = PremiumButtonStyle.SECONDARY,
                    onClick = { onExportReport("Z_REPORT") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("merchant_close_z_btn")
                )
            }
        }

        item {
            CoutureCashflowBarChart(
                revenueDzd = totalRevenue,
                expensesDzd = totalExpenses,
                netDzd = netBalance,
                revenueLabel = strings.financeRevenueLabel,
                expenseLabel = strings.financeExpenseLabel,
                netLabel = strings.financeNetProfitLabel,
                currencySuffix = strings.currencySuffix,
                modifier = Modifier.testTag("merchant_cashflow_chart")
            )
        }

        item {
            PremiumCard(
                contentPadding = PaddingValues(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("merchant_avg_basket_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.pick("Panier Moyen (${validOrders.size} cmd.)", "متوسط الطلب", "Avg. Basket (${validOrders.size})"),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.inkPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatDzd(avgOrderDzd, strings.currencySuffix),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.accentGoldInk,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item {
            PremiumCard(
                elevated = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = colors.accentGoldInk
                        )
                        Text(
                            text = strings.pick("Nouvelle écriture", "عملية مالية جديدة", "New Financial Entry"),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    PremiumTextField(
                        value = txDesc,
                        onValueChange = { txDesc = it },
                        label = strings.pick("Libellé (ex: Loyer, Vente comptoir)", "وصف العملية المالية", "Entry Description")
                    )
                    PremiumTextField(
                        value = txAmount,
                        onValueChange = { txAmount = it.filter { c -> c.isDigit() } },
                        label = strings.servicePriceDzdHint,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PremiumButton(
                            text = strings.financeAddRevenueBtn,
                            style = PremiumButtonStyle.PRIMARY,
                            onClick = {
                                val amt = txAmount.toIntOrNull() ?: 0
                                if (amt > 0) {
                                    onAddTransaction("REVENUE", "Recette Manuelle", txDesc.ifBlank { "Encaissement" }, amt)
                                    txDesc = ""
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("finance_add_revenue_btn")
                        )
                        PremiumButton(
                            text = strings.financeAddExpenseBtn,
                            style = PremiumButtonStyle.DESTRUCTIVE,
                            onClick = {
                                val amt = txAmount.toIntOrNull() ?: 0
                                if (amt > 0) {
                                    onAddTransaction("EXPENSE", "Dépense Manuelle", txDesc.ifBlank { "Charge boutique" }, amt)
                                    txDesc = ""
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("finance_add_expense_btn")
                        )
                    }
                }
            }
        }

        items(transactions, key = { it.id }) { tx ->
            val isRev = tx.type == "REVENUE"
            PremiumCard(contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = tx.category,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${tx.referenceCode} • ${tx.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${if (isRev) "+" else "-"}${formatDzd(tx.amountDzd, strings.currencySuffix)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (isRev) colors.statusSuccess else colors.statusError,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun FinanceKpiMini(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceElevated,
        shadowElevation = if (colors.isDark) 0.dp else 1.5.dp,
        border = if (colors.isDark) BorderStroke(0.75.dp, color.copy(alpha = 0.45f)) else null
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.dp)
                    .background(color, RoundedCornerShape(999.dp))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = color,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
