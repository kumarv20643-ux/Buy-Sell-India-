package com.example.ui.i18n

import android.content.Context
import android.content.ContextWrapper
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
 * Provides a locale-overridden Context, Configuration, and Resources to the Compose tree
 * so switching between English and Hindi updates every stringResource() instantly without
 * restarting the Activity.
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
        val configContext = baseContext.createConfigurationContext(updatedConfig)
        // Wrap Activity context so Intents (startActivity) and system services keep working cleanly
        val wrappedContext = object : ContextWrapper(configContext) {
            override fun getSystemService(name: String): Any? {
                return super.getSystemService(name) ?: baseContext.getSystemService(name)
            }

            override fun startActivity(intent: android.content.Intent?) {
                if (intent != null) baseContext.startActivity(intent)
            }

            override fun startActivity(intent: android.content.Intent?, options: android.os.Bundle?) {
                if (intent != null) baseContext.startActivity(intent, options)
            }
        }
        Triple(updatedConfig, wrappedContext, configContext.resources)
    }

    val (config, context, resources) = localizedState
    CompositionLocalProvider(
        LocalConfiguration provides config,
        LocalContext provides context,
        LocalResources provides resources,
        content = content,
    )
}
