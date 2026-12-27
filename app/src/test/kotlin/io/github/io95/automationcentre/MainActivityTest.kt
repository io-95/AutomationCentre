package io.github.io95.automationcentre

import android.view.ViewGroup
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @Test
    fun startsAndShowsContent() {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()

        assertEquals(1, activity.findViewById<ViewGroup>(android.R.id.content).childCount)
    }
}
