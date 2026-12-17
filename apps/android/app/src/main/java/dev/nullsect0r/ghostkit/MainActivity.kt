package dev.nullsect0r.ghostkit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import dev.nullsect0r.ghostkit.ui.HomeScreen
import dev.nullsect0r.ghostkit.ui.theme.GhostKitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { GhostKitTheme { HomeScreen() } }
    }
}
