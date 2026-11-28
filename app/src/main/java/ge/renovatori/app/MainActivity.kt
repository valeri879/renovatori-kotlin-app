package ge.renovatori.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ge.renovatori.app.ui.RenovatoriApp
import ge.renovatori.app.ui.theme.RenovatoriTheme
import ge.renovatori.app.ui.theme.ThemeStore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preference by ThemeStore.preference.collectAsStateWithLifecycle()
            val dark = preference.isDark(isSystemInDarkTheme())
            // System bar icons follow the chosen theme, not the system one (they'd vanish on a forced theme).
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }
            RenovatoriTheme(darkTheme = dark) {
                RenovatoriApp()
            }
        }
    }
}
