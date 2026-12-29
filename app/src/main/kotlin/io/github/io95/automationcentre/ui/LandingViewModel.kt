package io.github.io95.automationcentre.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.io95.automationcentre.AutomationCentreApp
import io.github.io95.automationcentre.WallpaperPair
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch

class LandingViewModel(app: Application) : AndroidViewModel(app) {
    private val pairManager = (app as AutomationCentreApp).pairManager

    val pairs = pairManager.pairs

    fun setActive(pair: WallpaperPair, active: Boolean) {
        viewModelScope.launch { if (active) pairManager.activate(pair.id) else pairManager.deactivate(pair.id) }
    }

    fun delete(pair: WallpaperPair) {
        // Runs to the end even if the app closes, otherwise the images would stay behind
        viewModelScope.launch(NonCancellable) { pairManager.delete(pair) }
    }
}
