package com.example.ui.i18n

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import com.example.model.AppLanguage
import java.util.Locale

/**
 * Provides locale-overridden Configuration and Resources to the Compose tree so switching
 * between English and Hindi updates every stringResource() instantly without restarting.
 *
 * IMPORTANT: LocalContext intentionally stays bound to the real Activity Context so
 * rememberLauncherForActivityResult, ModalBottomSheet, LocationServices, and Google AdMob
 * always receive the genuine ComponentActivity without ClassCastException / OEM crashes.
 */
@Composable
fun AppLocaleProvider(
    language: AppLanguage,
    content: @Composable () -> Unit,
) {
    val baseContext = LocalContext.current
    val baseConfig = LocalConfiguration.current

    val localizedState = remember(language, baseConfig, baseContext) {
        val locale = Locale.Builder().setLanguage(language.code).build()
        val updatedConfig = Configuration(baseConfig).apply {
            setLocale(locale)
        }
        val resources = try {
            baseContext.createConfigurationContext(updatedConfig).resources
        } catch (_: Throwable) {
            baseContext.resources
        }
        updatedConfig to resources
    }

    val (config, resources) = localizedState
    CompositionLocalProvider(
        LocalConfiguration provides config,
        LocalResources provides resources,
        content = content,
    )
}
