package uz.zargar.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import uz.zargar.app.navigation.ZargarApp
import uz.zargar.app.ui.studio.StudioViewModel
import uz.zargar.app.ui.theme.ZargarTheme

class MainActivity : ComponentActivity() {
    /** One studio per activity, so the design survives moving between studio screens. */
    private val studio: StudioViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ZargarApplication).container
        setContent { ZargarTheme { ZargarApp(container, studio) } }
    }
}
