package com.muzrc.tts.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class AppDestination(val icon: ImageVector) {
    STUDIO(Icons.Rounded.GraphicEq),
    LIBRARY(Icons.Rounded.LibraryMusic),
    SETTINGS(Icons.Rounded.Settings)
}
