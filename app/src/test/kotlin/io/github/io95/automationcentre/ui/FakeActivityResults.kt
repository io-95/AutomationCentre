package io.github.io95.automationcentre.ui

import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.app.ActivityOptionsCompat

/** Answers every system dialog, such as photo picker or permission, at once with [result]. */
class FakeActivityResults(private val onRequest: (Any?) -> Unit = {}, private val result: () -> Any?) : ActivityResultRegistryOwner {
    override val activityResultRegistry = object : ActivityResultRegistry() {
        override fun <I, O> onLaunch(
            requestCode: Int,
            contract: ActivityResultContract<I, O>,
            input: I,
            options: ActivityOptionsCompat?,
        ) {
            onRequest(input)
            dispatchResult(requestCode, result())
        }
    }
}
