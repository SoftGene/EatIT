package cz.ap7mt.eatit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import coil3.ImageLoader
import cz.ap7mt.eatit.ui.EatItApp
import cz.ap7mt.eatit.ui.components.LocalImageLoader
import cz.ap7mt.eatit.ui.theme.EatITTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var imageLoader: ImageLoader

    override fun onCreate(savedInstanceState: Bundle?) {
        // Before super: it swaps the starting theme from the manifest for Theme.EatIT.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EatITTheme {
                CompositionLocalProvider(LocalImageLoader provides imageLoader) {
                    EatItApp()
                }
            }
        }
    }
}
