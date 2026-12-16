package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.TestServerState
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.factory.PremiumCard
import com.example.ui.factory.PremiumTextField
import com.example.ui.strings.BilingualStrings

/**
 * Test builds only: where to type the address of the test server running on a computer of the
 * same Wi-Fi (server/pocketbase/test-pc). The published app does not show this card.
 */
@Composable
fun TestServerCard(
    strings: BilingualStrings,
    state: TestServerState,
    onSave: (String) -> Unit,
    onClear: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val colors = LocalDzDesignTokens.current.colors
    var address by remember(state.serverUrl) {
        mutableStateOf(state.serverUrl.removePrefix("http://"))
    }
    PremiumCard(
        contentPadding = PaddingValues(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("test_server_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = strings.pick("Serveur de test", "خادم التجربة", "Test server"),
                style = MaterialTheme.typography.titleMedium,
                color = colors.inkPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = when {
                    !state.isActive -> strings.pick(
                        "Version de test : tapez l'adresse affichée par la fenêtre du serveur sur l'ordinateur (même Wi-Fi).",
                        "نسخة تجريبية: اكتبي العنوان الظاهر في نافذة الخادم على الحاسوب (نفس شبكة Wi-Fi).",
                        "Test build: type the address shown by the server window on the computer (same Wi-Fi)."
                    )
                    state.user == null -> strings.pick(
                        "Relié au serveur de test. Créez votre compte ou connectez-vous.",
                        "متصل بخادم التجربة. أنشئي حسابك أو سجلي الدخول.",
                        "Connected to the test server. Create your account or sign in."
                    )
                    else -> strings.pick(
                        "Relié au serveur de test, connectée en tant que ${state.user.email}.",
                        "متصل بخادم التجربة، الحساب ${state.user.email}.",
                        "Connected to the test server as ${state.user.email}."
                    )
                },
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                modifier = Modifier.testTag("test_server_status")
            )
            PremiumTextField(
                value = address,
                onValueChange = { address = it.trim().take(120) },
                label = strings.pick("Adresse du serveur (ex. 192.168.1.15:8090)", "عنوان الخادم (مثال 192.168.1.15:8090)", "Server address (e.g. 192.168.1.15:8090)"),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.testTag("test_server_address_input")
            )
            PremiumButton(
                text = strings.pick("Enregistrer et tester", "حفظ واختبار", "Save and test"),
                leadingIcon = Icons.Default.Dns,
                onClick = { onSave(address) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("test_server_save_btn")
            )
            if (state.isActive && state.user == null) {
                PremiumButton(
                    text = strings.pick("Créer mon compte ou me connecter", "إنشاء حساب أو تسجيل الدخول", "Create my account or sign in"),
                    leadingIcon = Icons.Default.Person,
                    onClick = onOpenAccount,
                    style = PremiumButtonStyle.OUTLINED,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_server_account_btn")
                )
            }
            if (state.isActive) {
                PremiumButton(
                    text = strings.pick("Ne plus utiliser le serveur de test", "إيقاف استخدام خادم التجربة", "Stop using the test server"),
                    onClick = onClear,
                    style = PremiumButtonStyle.OUTLINED,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("test_server_clear_btn")
                )
            }
        }
    }
}
