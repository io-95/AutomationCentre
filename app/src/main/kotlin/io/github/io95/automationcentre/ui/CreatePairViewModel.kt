package io.github.io95.automationcentre.ui

import android.app.Application
import android.net.Uri
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.SavedStateHandleSaveableApi
import androidx.lifecycle.viewmodel.compose.saveable
import io.github.io95.automationcentre.AutomationCentreApp
import io.github.io95.automationcentre.ImageStorage
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Creates a pair, or edits the one whose id was passed as [PAIR_ID].
 * Inputs are saved, because Android may stop the app while the photo picker is open.
 */
@OptIn(SavedStateHandleSaveableApi::class)
class CreatePairViewModel(app: Application, private val savedState: SavedStateHandle) : AndroidViewModel(app) {
    private val images = ImageStorage(app)
    private val pairManager = (app as AutomationCentreApp).pairManager

    val title = savedState.saveable("title", saver = TextFieldState.Saver) { TextFieldState() }
    val description = savedState.saveable("description", saver = TextFieldState.Saver) { TextFieldState() }
    val light = ImageSlot(savedState, "light")
    val dark = ImageSlot(savedState, "dark")

    private val id: Long? = savedState[PAIR_ID]
    val isNew = id == null

    /** The images the edited pair already has, they stay until the changes are saved. */
    private val originals get() = savedState.get<Array<String>>(ORIGINALS).orEmpty()

    /** False until the values of the edited pair are there. */
    var ready by mutableStateOf(isNew || ORIGINALS in savedState)
        private set

    private var saving by mutableStateOf(false)

    /** Id of the pair once it is stored. Saved, otherwise the images of the pair would count as copies without one. */
    private var savedId by savedState.saveable("savedId") { mutableStateOf<Long?>(null) }
    val saved get() = savedId != null

    val canSave get() = !saving && !saved && light.isReady && dark.isReady && title.text.isNotBlank()

    init {
        if (!ready) viewModelScope.launch {
            val pair = pairManager.pair(id!!).first() ?: return@launch
            title.setTextAndPlaceCursorAtEnd(pair.title)
            description.setTextAndPlaceCursorAtEnd(pair.description)
            light.path = pair.lightImagePath
            dark.path = pair.darkImagePath
            savedState[ORIGINALS] = arrayOf(pair.lightImagePath, pair.darkImagePath)
            ready = true
        }
    }

    fun save() {
        if (!canSave) return
        saving = true
        viewModelScope.launch(NonCancellable) {
            val title = title.text.trim().toString()
            val description = description.text.trim().toString()
            savedId = if (id == null) {
                pairManager.create(title, description, light.path!!, dark.path!!)
            } else {
                pairManager.update(id, title, description, light.path!!, dark.path!!)
                id
            }
        }
    }

    fun activate() {
        val id = savedId ?: return
        viewModelScope.launch(NonCancellable) { pairManager.activate(id) }
    }

    /** Copies that belong to no pair are deleted when the screen closes. */
    override fun onCleared() {
        if (!saving && !saved) deleteCopies(light.path, dark.path)
    }

    // Own scope, because viewModelScope is already cancelled when the screen closes
    private fun deleteCopies(vararg paths: String?) {
        val copies = paths.filterNotNull() - originals.toSet()
        CoroutineScope(Dispatchers.IO).launch { images.delete(*copies.toTypedArray()) }
    }

    inner class ImageSlot(savedState: SavedStateHandle, key: String) {
        var path by savedState.saveable(key) { mutableStateOf<String?>(null) }
            internal set
        var copying by mutableStateOf(false)
            private set
        var unusable by mutableStateOf(false)
            private set

        val isReady get() = path != null && !copying

        fun choose(uri: Uri) {
            if (copying || saving) return
            copying = true
            viewModelScope.launch {
                try {
                    // Runs to the end even if the screen closes, so that the copy can be deleted
                    val copy = withContext(NonCancellable) { images.copy(uri) }
                    if (isActive) {
                        deleteCopies(path)
                        path = copy
                    } else {
                        deleteCopies(copy)
                    }
                } catch (_: IOException) {
                    unusable = true
                } finally {
                    copying = false
                }
            }
        }

        fun dismissUnusable() {
            unusable = false
        }
    }

    private companion object {
        const val ORIGINALS = "originals"
    }
}
