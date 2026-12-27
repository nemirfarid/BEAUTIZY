package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.strings.BilingualStrings

/**
 * One way to say "the server did not answer" everywhere: an icon, what happened, what to do,
 * and the "Réessayer" button right under the message (not somewhere else on the screen).
 * The text is a polite live region, so TalkBack reads it out when it appears.
 */
@Composable
fun ServerProblemNotice(
    strings: BilingualStrings,
    modifier: Modifier = Modifier,
    message: String = serverProblemText(strings),
    retrying: Boolean = false,
    onRetry: (() -> Unit)? = null
) {
    val colors = LocalDzDesignTokens.current.colors
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceCard, shape)
            .border(1.dp, colors.statusWarning, shape)
            .padding(14.dp)
            .testTag("server_problem_notice"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.WifiOff,
                contentDescription = null,
                tint = colors.statusWarning,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkPrimary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        if (onRetry != null) {
            PremiumButton(
                text = if (retrying) strings.pick("Chargement…", "جارٍ التحميل…", "Loading…")
                else strings.pick("Réessayer", "إعادة المحاولة", "Try again"),
                onClick = onRetry,
                enabled = !retrying,
                style = PremiumButtonStyle.OUTLINED,
                leadingIcon = Icons.Filled.Refresh,
                modifier = Modifier.fillMaxWidth().testTag("server_problem_retry")
            )
        }
    }
}

/** The usual words when the server does not answer a list or a page. */
fun serverProblemText(strings: BilingualStrings): String = strings.pick(
    "Le serveur ne répond pas. Vérifiez votre connexion, puis réessayez.",
    "الخادم لا يستجيب. تحققي من الاتصال ثم أعيدي المحاولة.",
    "The server is not answering. Check your connection, then try again."
)

/**
 * A short message inside a form (a booking or an order that could not be sent, a field to fix).
 * Read out by TalkBack as soon as it appears, so a customer who cannot see the screen knows why
 * nothing happened. A sending error goes under the form's title, which never scrolls away.
 */
@Composable
fun FormProblemText(text: String, modifier: Modifier = Modifier) {
    val colors = LocalDzDesignTokens.current.colors
    Text(
        text = text,
        color = colors.statusError,
        style = MaterialTheme.typography.bodySmall,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Assertive }
    )
}

/**
 * The top of a list read from the server: "Actualiser" when it is shown, a small turning ring
 * with "Chargement…" while it loads (a greyed button alone did not say that something was
 * happening).
 */
@Composable
fun RefreshOrLoading(
    strings: BilingualStrings,
    loading: Boolean,
    onRefresh: () -> Unit,
    buttonTag: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalDzDesignTokens.current.colors
    if (loading) {
        val label = strings.pick("Chargement…", "جارٍ التحميل…", "Loading…")
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
                .testTag("list_loading")
                .semantics { contentDescription = label },
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = colors.accentLightGold,
                strokeWidth = 2.dp
            )
            Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.inkSecondary)
        }
    } else {
        PremiumButton(
            text = strings.pick("Actualiser", "تحديث", "Refresh"),
            onClick = onRefresh,
            style = PremiumButtonStyle.OUTLINED,
            modifier = modifier.fillMaxWidth().testTag(buttonTag)
        )
    }
}
