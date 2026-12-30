package io.ferventio.shared.ui.locale

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidedValue
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

internal actual object LocalFerventioAppLocale {
    @Composable
    actual infix fun provides(value: String?): ProvidedValue<*> {
        val system = LocalConfiguration.current
        val config = if (value == null) system else Configuration(system).apply {
            setLocale(Locale.forLanguageTag(value))
        }
        return localizedConfiguration(config)
    }
}

// Compose Resources reads Locale.current independently of the Android resource configuration.
// Use the app's resolved locale for both without mutating the Activity's resources.
fun localizedConfiguration(configuration: Configuration): ProvidedValue<Configuration> {
    val locale = configuration.locales[0]
    if (Locale.getDefault() != locale) Locale.setDefault(locale)
    return LocalConfiguration.provides(configuration)
}
