package io.github.io95.automationcentre

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.io95.automationcentre.ui.AppNavigation
import io.github.io95.automationcentre.ui.AppTheme
import io.github.io95.automationcentre.ui.isDark

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settings = (application as AutomationCentreApp).settings
        setContent {
            // Nothing is drawn until the design is known, otherwise the wrong one would flash
            val design by settings.appDesign.collectAsStateWithLifecycle(initialValue = null)
            val known = design ?: return@setContent
            val dark = known.isDark()
            LaunchedEffect(dark) { styleSystemBars(dark) }
            AppTheme(known) {
                // The window behind follows the system, not the chosen design
                Surface(Modifier.fillMaxSize()) { AppNavigation(settings) }
            }
        }
    }

    /** Same colors as the default of [enableEdgeToEdge], which only knows the system design. */
    private fun styleSystemBars(dark: Boolean) = enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
        navigationBarStyle = SystemBarStyle.auto(
            lightScrim = Color.argb(0xe6, 0xff, 0xff, 0xff),
            darkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b),
        ) { dark },
    )
}
