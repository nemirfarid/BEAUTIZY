package com.example.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.strings.BilingualStrings

/**
 * Asks once before an action that cannot be undone (cancel a booking, delete a service,
 * a team member or a photo). The confirm button names the action; "Keep" closes the dialog.
 */
@Composable
fun ConfirmActionDialog(
    strings: BilingualStrings,
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    testTagPrefix: String = "confirm_action"
) {
    val colors = LocalDzDesignTokens.current.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        modifier = Modifier.testTag("${testTagPrefix}_dialog"),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary
            )
        },
        confirmButton = {
            PremiumButton(
                text = confirmLabel,
                onClick = {
                    onDismiss()
                    onConfirm()
                },
                style = PremiumButtonStyle.DESTRUCTIVE,
                modifier = Modifier.testTag("${testTagPrefix}_confirm_btn")
            )
        },
        dismissButton = {
            PremiumButton(
                text = strings.pick("Garder", "الإبقاء", "Keep"),
                onClick = onDismiss,
                style = PremiumButtonStyle.OUTLINED,
                modifier = Modifier.testTag("${testTagPrefix}_keep_btn")
            )
        }
    )
}

/** Texts for cancelling a booking, shared by the customer and pro screens. */
object ConfirmTexts {
    fun cancelBookingTitle(strings: BilingualStrings) =
        strings.pick("Annuler ce rendez-vous ?", "إلغاء هذا الموعد؟", "Cancel this appointment?")

    fun cancelBookingMessage(strings: BilingualStrings, salon: String, date: String, time: String) =
        strings.pick(
            "Le rendez-vous chez $salon le $date à $time sera annulé. Le créneau sera proposé à d'autres clientes.",
            "سيُلغى الموعد في $salon يوم $date على الساعة $time، ويصبح الوقت متاحًا لزبونات أخريات.",
            "The appointment at $salon on $date at $time will be cancelled and the slot offered to others."
        )

    fun cancelBookingConfirm(strings: BilingualStrings) =
        strings.pick("Annuler le rendez-vous", "إلغاء الموعد", "Cancel appointment")

    fun deleteTitle(strings: BilingualStrings, name: String) =
        strings.pick("Supprimer « $name » ?", "حذف «$name»؟", "Delete \"$name\"?")

    fun deleteMessage(strings: BilingualStrings) =
        strings.pick(
            "Cette suppression est définitive.",
            "هذا الحذف نهائي.",
            "This cannot be undone."
        )

    fun deleteConfirm(strings: BilingualStrings) = strings.pick("Supprimer", "حذف", "Delete")
}
