package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlgeriaGeoData
import com.example.data.RemotePhoto
import com.example.data.SalonKind
import com.example.data.ServerCatalog
import com.example.data.ServerSalon
import com.example.ui.components.formatDzd
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.strings.BilingualStrings
import java.text.DateFormat
import java.util.Date

/** Home card (test version only) that opens the salons kept on the test server. */
@Composable
fun ServerSalonsEntryCard(strings: BilingualStrings, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalDzDesignTokens.current.colors
    PremiumCard(
        highlighted = true,
        onClick = onOpen,
        contentPadding = PaddingValues(16.dp),
        modifier = modifier.testTag("home_server_salons_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Storefront, contentDescription = null, tint = colors.accentGoldInk)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.pick("Salons et boutiques inscrits", "الصالونات والمتاجر المسجلة", "Registered salons and shops"),
                    color = colors.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.pick(
                        "Les professionnels validés, avec leurs prestations, produits et photos.",
                        "المهنيون المعتمدون مع خدماتهم ومنتجاتهم وصورهم.",
                        "Validated professionals, with their services, products and photos."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
            }
        }
    }
}

/** Where sending the professional's salon to the server stands. */
@Composable
fun CatalogPublishBanner(
    strings: BilingualStrings,
    sending: Boolean,
    sentAtMillis: Long?,
    failed: Boolean,
    onRetry: () -> Unit
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors
    val tone = when {
        failed -> colors.statusWarning
        sending -> colors.inkSecondary
        else -> colors.statusSuccess
    }
    val text = when {
        failed -> strings.pick(
            "Le serveur de test ne répond pas. Vos ajouts restent sur le téléphone et partiront dès qu'il répondra.",
            "خادم الاختبار لا يستجيب. إضافاتك محفوظة على الهاتف وستُرسل عندما يستجيب.",
            "The test server is not answering. Your changes stay on the phone and will be sent once it answers."
        )
        sending -> strings.pick("Envoi au serveur de test…", "جارٍ الإرسال إلى خادم الاختبار…", "Sending to the test server…")
        else -> {
            val time = sentAtMillis?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it)) }.orEmpty()
            strings.pick(
                "Visible par les clientes sur le serveur de test. Envoyé à $time.",
                "مرئي للزبونات على خادم الاختبار. أُرسل على الساعة $time.",
                "Visible to customers on the test server. Sent at $time."
            )
        }
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("catalog_publish_banner"),
        shape = RoundedCornerShape(tokens.radius.input),
        color = tone.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, tone)
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = when {
                    failed -> Icons.Default.CloudOff
                    sending -> Icons.Default.CloudUpload
                    else -> Icons.Default.CloudDone
                },
                contentDescription = null,
                tint = tone,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = colors.inkPrimary, modifier = Modifier.weight(1f))
            if (failed) {
                Spacer(modifier = Modifier.width(8.dp))
                PremiumButton(
                    text = strings.pick("Réessayer", "إعادة المحاولة", "Retry"),
                    onClick = onRetry,
                    style = PremiumButtonStyle.OUTLINED,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("catalog_publish_retry")
                )
            }
        }
    }
}

private fun placeLine(salon: ServerSalon, strings: BilingualStrings): String {
    val wilaya = AlgeriaGeoData.getWilayaByCode(salon.info.wilayaCode)
    return listOf(
        salon.info.communeName,
        "${wilaya.codeStr} - ${strings.pick(wilaya.nameFr, wilaya.nameAr, wilaya.nameEn)}"
    ).filter { it.isNotBlank() }.joinToString(" • ")
}

private fun kindLabel(kind: SalonKind, strings: BilingualStrings): String = when (kind) {
    SalonKind.PROFESSIONAL -> strings.pick("Salon", "صالون", "Salon")
    SalonKind.MERCHANT -> strings.pick("Boutique", "متجر", "Shop")
}

/** The salons and shops kept on the test server. */
@Composable
fun ServerSalonsScreen(
    strings: BilingualStrings,
    signedIn: Boolean,
    loading: Boolean,
    failed: Boolean,
    salons: List<ServerSalon>,
    onRefresh: () -> Unit,
    onOpenSalon: (ServerSalon) -> Unit,
    onOpenAccount: () -> Unit,
    hasMore: Boolean = false,
    loadingMore: Boolean = false,
    onLoadMore: () -> Unit = {}
) {
    val colors = LocalDzDesignTokens.current.colors
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .testTag("server_salons_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!signedIn) {
            item {
                InfoCard(
                    text = strings.pick(
                        "Connectez-vous à votre compte pour voir les salons inscrits.",
                        "سجّلي الدخول إلى حسابك لرؤية الصالونات المسجلة.",
                        "Sign in to your account to see the registered salons."
                    ),
                    buttonText = strings.pick("Se connecter", "تسجيل الدخول", "Sign in"),
                    onClick = onOpenAccount
                )
            }
            return@LazyColumn
        }
        item {
            PremiumButton(
                text = if (loading) strings.pick("Chargement…", "جارٍ التحميل…", "Loading…")
                else strings.pick("Actualiser", "تحديث", "Refresh"),
                onClick = onRefresh,
                enabled = !loading,
                style = PremiumButtonStyle.OUTLINED,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (failed) {
            item {
                InfoCard(
                    text = strings.pick(
                        "Le serveur de test ne répond pas. Vérifiez que l'ordinateur est allumé, que le serveur est démarré et que le téléphone est sur le même Wi-Fi.",
                        "خادم الاختبار لا يستجيب. تأكدي أن الحاسوب مشغّل والخادم يعمل والهاتف على نفس شبكة الواي فاي.",
                        "The test server is not answering. Check that the computer is on, the server is started and the phone is on the same Wi-Fi."
                    ),
                    buttonText = strings.pick("Réessayer", "إعادة المحاولة", "Retry"),
                    onClick = onRefresh
                )
            }
        } else if (!loading && salons.isEmpty()) {
            item {
                Text(
                    text = strings.pick(
                        "Aucun salon pour l'instant. Un salon apparaît ici dès que sa demande est validée.",
                        "لا توجد صالونات حاليًا. يظهر الصالون هنا بمجرد اعتماد طلبه.",
                        "No salon yet. A salon shows here once its request is validated."
                    ),
                    color = colors.inkSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        items(salons, key = { it.id }) { salon ->
            PremiumCard(
                onClick = { onOpenSalon(salon) },
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("server_salon_${salon.id}")
            ) {
                Text(salon.info.name, color = colors.inkPrimary, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = kindLabel(salon.info.kind, strings) + " • " + placeLine(salon, strings),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.accentGoldInk
                )
            }
        }
        if (hasMore) {
            // 20 salons at a time: the next ones are asked only when someone wants to see them.
            item {
                PremiumButton(
                    text = if (loadingMore) strings.pick("Chargement…", "جارٍ التحميل…", "Loading…")
                    else strings.pick("Voir plus de salons", "عرض المزيد من الصالونات", "See more salons"),
                    onClick = onLoadMore,
                    enabled = !loadingMore,
                    style = PremiumButtonStyle.OUTLINED,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("server_salons_more")
                )
            }
        }
    }
}

/** One salon or shop of the test server, as customers see it. */
@Composable
fun ServerSalonDetailScreen(
    strings: BilingualStrings,
    salon: ServerSalon,
    loading: Boolean,
    failed: Boolean,
    catalog: ServerCatalog?,
    photoUrl: (RemotePhoto, Boolean) -> String?,
    loadPicture: suspend (String) -> Bitmap?,
    onRetry: () -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    val info = salon.info
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvasBackground)
            .testTag("server_salon_detail"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PremiumCard(highlighted = true, contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
                Text(info.name, style = MaterialTheme.typography.titleMedium, color = colors.inkPrimary, fontWeight = FontWeight.Bold)
                Text(kindLabel(info.kind, strings) + " • " + placeLine(salon, strings), style = MaterialTheme.typography.bodySmall, color = colors.accentGoldInk)
                Spacer(modifier = Modifier.height(6.dp))
                if (info.address.isNotBlank()) DetailLine(strings.pick("Adresse", "العنوان", "Address"), info.address)
                if (info.phone.isNotBlank()) DetailLine(strings.pick("Téléphone", "الهاتف", "Phone"), info.phone)
                if (info.openingHours.isNotBlank()) DetailLine(strings.pick("Horaires", "أوقات العمل", "Hours"), info.openingHours)
                if (info.workingDays.isNotBlank()) DetailLine(strings.pick("Jours", "الأيام", "Days"), info.workingDays)
                if (info.kind == SalonKind.PROFESSIONAL) {
                    DetailLine(
                        strings.pick("Réservations", "الحجوزات", "Bookings"),
                        if (info.bookingOpen) strings.pick("ouvertes", "مفتوحة", "open") else strings.pick("fermées", "مغلقة", "closed")
                    )
                }
            }
        }
        when {
            loading -> item {
                Text(strings.pick("Chargement…", "جارٍ التحميل…", "Loading…"), color = colors.inkSecondary)
            }
            failed || catalog == null -> item {
                InfoCard(
                    text = strings.pick(
                        "Le serveur de test ne répond pas.",
                        "خادم الاختبار لا يستجيب.",
                        "The test server is not answering."
                    ),
                    buttonText = strings.pick("Réessayer", "إعادة المحاولة", "Retry"),
                    onClick = onRetry
                )
            }
            else -> {
                val services = catalog.services.map { it.value }.filter { it.available }
                if (services.isNotEmpty()) {
                    item { SectionTitle(strings.pick("Prestations", "الخدمات", "Services")) }
                    items(services, key = { "svc_" + it.localKey }) { service ->
                        PremiumCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        strings.pick(service.nameFr, service.nameAr.ifBlank { service.nameFr }, service.nameFr),
                                        color = colors.inkPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text("${service.durationMinutes} min", style = MaterialTheme.typography.labelSmall, color = colors.inkSecondary)
                                }
                                Text(formatDzd(service.priceDzd, strings.currencySuffix), color = colors.accentGoldInk, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                val products = catalog.products.map { it.value }
                if (products.isNotEmpty()) {
                    item { SectionTitle(strings.pick("Produits", "المنتجات", "Products")) }
                    items(products, key = { "prd_" + it.localKey }) { product ->
                        PremiumCard(contentPadding = PaddingValues(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        strings.pick(product.nameFr, product.nameAr.ifBlank { product.nameFr }, product.nameFr),
                                        color = colors.inkPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        listOf(
                                            product.brand,
                                            if (product.inStock) strings.pick("en stock", "متوفر", "in stock")
                                            else strings.pick("en rupture", "غير متوفر", "out of stock")
                                        ).filter { it.isNotBlank() }.joinToString(" • "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (product.inStock) colors.inkSecondary else colors.statusWarning
                                    )
                                }
                                Text(formatDzd(product.salePriceDzd, strings.currencySuffix), color = colors.accentGoldInk, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (catalog.photos.isNotEmpty()) {
                    item { SectionTitle(strings.pick("Photos", "الصور", "Photos")) }
                    items(catalog.photos, key = { "pho_" + it.id }) { photo ->
                        PremiumCard(contentPadding = PaddingValues(0.dp), modifier = Modifier.fillMaxWidth()) {
                            ServerPicture(
                                url = photoUrl(photo, true),
                                load = loadPicture,
                                contentDescription = photo.photo.caption,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            if (photo.photo.caption.isNotBlank() || photo.photo.tag.isNotBlank()) {
                                Text(
                                    text = listOf(photo.photo.caption, photo.photo.tag).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.inkPrimary,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
                if (services.isEmpty() && products.isEmpty() && catalog.photos.isEmpty()) {
                    item {
                        Text(
                            strings.pick(
                                "Ce professionnel n'a encore rien ajouté.",
                                "لم يضف هذا المهني أي شيء بعد.",
                                "This professional has not added anything yet."
                            ),
                            color = colors.inkSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = LocalDzDesignTokens.current.colors.inkPrimary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    val colors = LocalDzDesignTokens.current.colors
    Row {
        Text("$label : ", style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = colors.inkPrimary)
    }
}

@Composable
private fun InfoCard(text: String, buttonText: String, onClick: () -> Unit) {
    val colors = LocalDzDesignTokens.current.colors
    PremiumCard(contentPadding = PaddingValues(16.dp), modifier = Modifier.fillMaxWidth()) {
        Text(text, color = colors.inkPrimary, style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(10.dp))
        PremiumButton(text = buttonText, onClick = onClick, modifier = Modifier.fillMaxWidth())
    }
}
