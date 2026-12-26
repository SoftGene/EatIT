package cz.ap7mt.eatit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import cz.ap7mt.eatit.ui.EatItApp
import cz.ap7mt.eatit.ui.theme.EatITTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super: it swaps the starting theme from the manifest for Theme.EatIT.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EatITTheme {
                EatItApp()
            }
        }
    }
}
