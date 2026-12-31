package io.github.io95.automationcentre.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.io95.automationcentre.AppDesign
import io.github.io95.automationcentre.AutomationCentreApp
import kotlinx.coroutines.launch

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = (app as AutomationCentreApp).settings

    val appDesign = settings.appDesign
    val askOnZoneChange = settings.askOnZoneChange

    fun setAppDesign(design: AppDesign) {
        viewModelScope.launch { settings.setAppDesign(design) }
    }

    fun setAskOnZoneChange(ask: Boolean) {
        viewModelScope.launch { settings.setAskOnZoneChange(ask) }
    }
}
