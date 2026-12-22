package com.muzrc.tts

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.muzrc.tts.ui.AppShell
import com.muzrc.tts.ui.MainViewModel
import com.muzrc.tts.ui.i18n.LocalAppStrings
import com.muzrc.tts.ui.i18n.stringsFor
import com.muzrc.tts.ui.theme.SuaraTTSTheme

class MainActivity : ComponentActivity() {

    private lateinit var mainViewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mainViewModel = ViewModelProvider(
            this,
            MainViewModel.Factory(application)
        )[MainViewModel::class.java]

        setContent {
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()

            SuaraTTSTheme(themeMode = settings.themeMode) {
                CompositionLocalProvider(LocalAppStrings provides stringsFor(settings.language)) {
                    AppShell(viewModel = mainViewModel)
                }
            }
        }
    }
}
