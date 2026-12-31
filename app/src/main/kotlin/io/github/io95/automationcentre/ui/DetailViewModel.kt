package io.github.io95.automationcentre.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import io.github.io95.automationcentre.AppLocation
import io.github.io95.automationcentre.AutomationCentreApp
import io.github.io95.automationcentre.WallpaperPair
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/** Name of the navigation argument that says which pair a screen is about. */
const val PAIR_ID = "id"

data class PairDetails(val pair: WallpaperPair, val location: AppLocation?)

class DetailViewModel(app: Application, savedState: SavedStateHandle) : AndroidViewModel(app) {
    private val pairManager = (app as AutomationCentreApp).pairManager

    /** Keeps the last state of a deleted pair, so that the screen does not go blank while it closes. */
    val details = combine(
        pairManager.pair(savedState[PAIR_ID]!!).filterNotNull(),
        (app as AutomationCentreApp).settings.location,
        ::PairDetails,
    )

    fun delete(pair: WallpaperPair) {
        // Runs to the end although the screen closes, otherwise the images would stay behind
        viewModelScope.launch(NonCancellable) { pairManager.delete(pair) }
    }
}
