package com.muzrc.tts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.muzrc.tts.ui.AppShell
import com.muzrc.tts.ui.i18n.AppLanguage
import com.muzrc.tts.ui.i18n.LocalAppStrings
import com.muzrc.tts.ui.i18n.stringsFor
import com.muzrc.tts.ui.theme.SuaraTTSTheme
import com.muzrc.tts.ui.theme.ThemeMode

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            var themeMode by rememberSaveable { mutableStateOf(ThemeMode.SYSTEM) }
            var language by rememberSaveable { mutableStateOf(AppLanguage.fromCode(null)) }

            SuaraTTSTheme(themeMode = themeMode) {
                CompositionLocalProvider(LocalAppStrings provides stringsFor(language)) {
                    AppShell(
                        themeMode = themeMode,
                        onThemeModeChange = { themeMode = it },
                        language = language,
                        onLanguageChange = { language = it }
                    )
                }
            }
        }
    }
}
