package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EditLocation
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.SalonPosition
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumTextField
import com.example.ui.strings.BilingualStrings
import java.util.Locale

/**
 * « Position sur la carte » in the professional's (or merchant's) space: the salon shows on the
 * customers' map only once its position is set. Two ways: the phone's position (standing in the
 * salon), or coordinates typed or pasted from a maps app.
 */
@Composable
fun SalonPositionCard(
    strings: BilingualStrings,
    position: SalonPosition?,
    /** Saves the position; false when it was refused (outside Algeria). */
    onSave: (latitude: Double, longitude: Double) -> Boolean,
    onClear: () -> Unit,
    onProblem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val colors = LocalDzDesignTokens.current.colors
    var locating by remember { mutableStateOf(false) }
    var typing by rememberSaveable { mutableStateOf(false) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var typed by rememberSaveable { mutableStateOf("") }
    var accuracyMeters by remember { mutableStateOf<Int?>(null) }
    val currentOnSave by rememberUpdatedState(onSave)
    val currentOnProblem by rememberUpdatedState(onProblem)

    val locationOff = strings.pick(
        "La localisation du téléphone est désactivée. Activez-la, ou tapez les coordonnées.",
        "خدمة الموقع في الهاتف متوقفة. فعّلها أو اكتب الإحداثيات.",
        "The phone's location is off. Turn it on, or type the coordinates."
    )
    val noFix = strings.pick(
        "Le téléphone n'a pas trouvé sa position. Réessayez près d'une fenêtre, ou tapez les coordonnées.",
        "لم يجد الهاتف موقعه. أعد المحاولة قرب نافذة أو اكتب الإحداثيات.",
        "The phone could not find its position. Try again near a window, or type the coordinates."
    )

    fun locate() {
        locating = true
        val started = requestPhonePosition(context) { location ->
            locating = false
            if (location == null) {
                currentOnProblem(noFix)
            } else if (currentOnSave(location.latitude, location.longitude)) {
                val meters = if (location.hasAccuracy()) location.accuracy.toInt() else null
                accuracyMeters = meters
                typing = false
                // Low accuracy: the card stays open, with the warning and the other ways.
                expanded = meters != null && meters > 100
            }
        }
        if (!started) {
            locating = false
            currentOnProblem(locationOff)
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) {
            locate()
        } else {
            currentOnProblem(
                strings.pick(
                    "Sans l'autorisation de localisation, tapez les coordonnées du salon.",
                    "بدون إذن الموقع، اكتب إحداثيات الصالون.",
                    "Without the location permission, type the salon's coordinates."
                )
            )
        }
    }

    PremiumCard(
        highlighted = position == null,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("salon_position_card")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.LocationOn, contentDescription = null, tint = colors.accentGoldInk, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                strings.pick("Position sur la carte", "الموقع على الخريطة", "Position on the map"),
                fontWeight = FontWeight.Bold,
                color = colors.inkPrimary
            )
        }
        Spacer(modifier = Modifier.padding(top = 4.dp))
        if (position != null && !expanded) {
            // Set: one line, so the professional's tabs stay near the top.
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    strings.pick("Sur la carte : ", "على الخريطة: ", "On the map: ") + formatPosition(position),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("salon_position_value")
                )
                PremiumButton(
                    text = strings.pick("Modifier", "تعديل", "Change"),
                    onClick = { expanded = true },
                    style = PremiumButtonStyle.OUTLINED,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("salon_position_edit_btn")
                )
            }
        } else {
        if (position == null) {
            Text(
                strings.pick(
                    "Pas encore de position : votre salon n'apparaît pas sur la carte des clientes.",
                    "لا يوجد موقع بعد: صالونك لا يظهر على خريطة الزبونات.",
                    "No position yet: your salon does not show on the customers' map."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.statusWarning,
                modifier = Modifier.testTag("salon_position_missing")
            )
        } else {
            Text(
                formatPosition(position),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkPrimary,
                modifier = Modifier.testTag("salon_position_value_full")
            )
            accuracyMeters?.let { meters ->
                Text(
                    if (meters > 100) {
                        strings.pick(
                            "Précision faible (± $meters m). Vérifiez le point sur la carte, ou tapez les coordonnées.",
                            "دقة ضعيفة (± $meters م). تحقق من النقطة على الخريطة أو اكتب الإحداثيات.",
                            "Low accuracy (± $meters m). Check the point on the map, or type the coordinates."
                        )
                    } else {
                        strings.pick("Précision : ± $meters m", "الدقة: ± $meters م", "Accuracy: ± $meters m")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (meters > 100) colors.statusWarning else colors.inkSecondary
                )
            }
        }
        Text(
            strings.pick(
                "Ce point est visible par tout le monde sur la carte, sans votre téléphone ni votre adresse.",
                "هذه النقطة مرئية للجميع على الخريطة، دون هاتفك أو عنوانك.",
                "Everyone can see this point on the map, without your phone or address."
            ),
            style = MaterialTheme.typography.labelSmall,
            color = colors.inkSecondary,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(modifier = Modifier.padding(top = 8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PremiumButton(
                text = if (locating) {
                    strings.pick("Recherche de la position…", "جارٍ تحديد الموقع…", "Finding the position…")
                } else {
                    strings.pick(
                        "Je suis au salon : utiliser ma position",
                        "أنا في الصالون: استخدم موقعي",
                        "I'm at the salon: use my position"
                    )
                },
                leadingIcon = Icons.Default.MyLocation,
                enabled = !locating,
                onClick = {
                    if (hasLocationPermission(context)) {
                        locate()
                    } else {
                        permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                    }
                },
                style = if (position == null) PremiumButtonStyle.PRIMARY else PremiumButtonStyle.OUTLINED,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("salon_position_here_btn")
            )
            if (typing) {
                PremiumTextField(
                    value = typed,
                    onValueChange = { typed = it.take(300) },
                    label = strings.pick("Coordonnées GPS", "إحداثيات GPS", "GPS coordinates"),
                    placeholder = "35.6971, -0.6308",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("salon_position_input")
                )
                Text(
                    strings.pick(
                        "Dans Google Maps, appuyez longtemps sur votre salon : les deux nombres s'affichent en haut. Copiez-les ici.",
                        "في خرائط Google، اضغط مطولاً على صالونك: يظهر رقمان في الأعلى. انسخهما هنا.",
                        "In Google Maps, press and hold on your salon: two numbers show at the top. Copy them here."
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkSecondary
                )
                PremiumButton(
                    text = strings.pick("Enregistrer la position", "حفظ الموقع", "Save the position"),
                    onClick = {
                        val parsed = SalonPosition.parse(typed)
                        if (parsed == null) {
                            currentOnProblem(
                                strings.pick(
                                    "Ces coordonnées ne sont pas en Algérie. Exemple : 35.6971, -0.6308",
                                    "هذه الإحداثيات ليست في الجزائر. مثال: 35.6971, -0.6308",
                                    "These coordinates are not in Algeria. Example: 35.6971, -0.6308"
                                )
                            )
                        } else if (currentOnSave(parsed.latitude, parsed.longitude)) {
                            accuracyMeters = null
                            typing = false
                            typed = ""
                            expanded = false
                        }
                    },
                    style = PremiumButtonStyle.PRIMARY,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("salon_position_save_btn")
                )
            } else {
                PremiumButton(
                    text = strings.pick("Taper les coordonnées", "كتابة الإحداثيات", "Type the coordinates"),
                    leadingIcon = Icons.Default.EditLocation,
                    onClick = { typing = true },
                    style = PremiumButtonStyle.OUTLINED,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("salon_position_type_btn")
                )
            }
            if (position != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PremiumButton(
                        text = strings.pick("Voir le point", "عرض النقطة", "See the point"),
                        onClick = {
                            val p = formatPosition(position).replace(" ", "")
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("geo:$p?q=$p"))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            } catch (_: Exception) {
                                currentOnProblem(
                                    strings.pick(
                                        "Aucune application de cartes sur ce téléphone.",
                                        "لا يوجد تطبيق خرائط على هذا الهاتف.",
                                        "No maps app on this phone."
                                    )
                                )
                            }
                        },
                        style = PremiumButtonStyle.OUTLINED,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("salon_position_view_btn")
                    )
                    PremiumButton(
                        text = strings.pick("Retirer", "إزالة", "Remove"),
                        onClick = {
                            accuracyMeters = null
                            expanded = false
                            onClear()
                        },
                        style = PremiumButtonStyle.OUTLINED,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("salon_position_clear_btn")
                    )
                }
            }
        }
        }
    }
}

/** "35.697100, -0.630800" (always with dots, whatever the phone's language). */
internal fun formatPosition(position: SalonPosition): String =
    String.format(Locale.US, "%.6f, %.6f", position.latitude, position.longitude)
