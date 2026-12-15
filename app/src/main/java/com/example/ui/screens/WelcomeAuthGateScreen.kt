package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.factory.LocalDzDesignTokens
import com.example.ui.factory.PremiumButton
import com.example.ui.factory.PremiumButtonStyle
import com.example.ui.strings.BilingualStrings

/**
 * Welcome screen shown at launch to visitors who have no account yet.
 * Three choices: sign in, create an account, or browse without an account.
 * Browsing as a guest hides personal details and salon contacts until the
 * customer registers (see [com.example.data.CustomerAccessPolicy]).
 */
@Composable
fun WelcomeAuthGateScreen(
    strings: BilingualStrings,
    onSignIn: () -> Unit,
    onRegister: () -> Unit,
    onBrowseAsGuest: () -> Unit,
    modifier: Modifier = Modifier,
    onProRegistration: (() -> Unit)? = null
) {
    val tokens = LocalDzDesignTokens.current
    val colors = tokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp)
            .testTag("welcome_auth_gate"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "BEAUTIZY",
                style = MaterialTheme.typography.headlineLarge,
                color = colors.inkPrimary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = strings.pick(
                    "Bienvenue",
                    "مرحباً بك",
                    "Welcome"
                ),
                style = MaterialTheme.typography.titleLarge,
                color = colors.inkPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = strings.pick(
                    "Connectez-vous ou créez votre compte pour réserver et voir les coordonnées des salons.",
                    "سجّلي الدخول أو أنشئي حسابك للحجز ورؤية معلومات الاتصال بالصالونات.",
                    "Sign in or create your account to book and see salon contact details."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(12.dp))

            PremiumButton(
                text = strings.pick("Se connecter", "تسجيل الدخول", "Sign in"),
                onClick = onSignIn,
                style = PremiumButtonStyle.PRIMARY,
                leadingIcon = Icons.AutoMirrored.Filled.Login,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_sign_in_btn")
            )
            PremiumButton(
                text = strings.pick("Créer un compte", "إنشاء حساب", "Create an account"),
                onClick = onRegister,
                style = PremiumButtonStyle.SECONDARY,
                leadingIcon = Icons.Filled.PersonAdd,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_register_btn")
            )
            PremiumButton(
                text = strings.pick(
                    "Continuer sans compte",
                    "المتابعة بدون حساب",
                    "Continue without an account"
                ),
                onClick = onBrowseAsGuest,
                style = PremiumButtonStyle.OUTLINED,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_guest_btn")
            )
            if (onProRegistration != null) {
                PremiumButton(
                    text = strings.pick(
                        "Je suis un professionnel",
                        "أنا مهني",
                        "I am a professional"
                    ),
                    onClick = onProRegistration,
                    style = PremiumButtonStyle.OUTLINED,
                    leadingIcon = Icons.Filled.Storefront,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("welcome_pro_btn")
                )
            }
            Text(
                text = strings.pick(
                    "Sans compte, vous pouvez parcourir les salons et la boutique, mais les numéros et adresses restent cachés.",
                    "بدون حساب يمكنك تصفح الصالونات والمتجر، لكن الأرقام والعناوين تبقى مخفية.",
                    "Without an account you can browse salons and the shop, but phone numbers and addresses stay hidden."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
