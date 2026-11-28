package cz.ap7mt.eatit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cz.ap7mt.eatit.ui.inventory.InventoryScreen
import cz.ap7mt.eatit.ui.theme.EatITTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EatITTheme {
                InventoryScreen(onOpenSettings = {})
            }
        }
    }
}