package io.github.io95.automationcentre

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class WallpaperPairManagerTest {
    private var database = WallpaperDatabase.open(RuntimeEnvironment.getApplication())
    private val manager get() = WallpaperPairManager(database.wallpaperRepository())

    @After
    fun close() = database.close()

    @Test
    fun createdPairSurvivesReopening() = runBlocking {
        val id = manager.create("Berge", "Alpen", "light.webp", "dark.webp", "Ada", "CC0")

        database.close()
        database = WallpaperDatabase.open(RuntimeEnvironment.getApplication())

        val expected = WallpaperPair(id, "Berge", "Alpen", "light.webp", "dark.webp", false, "Ada", "CC0")
        assertEquals(listOf(expected), manager.pairs.first())
        // Readable for the wallpaper before the first unlock
        val storage = RuntimeEnvironment.getApplication().createDeviceProtectedStorageContext()
        assertTrue(storage.getDatabasePath("wallpapers.db").exists())
    }

    @Test
    fun updateChangesOnlyTheGivenPairAndKeepsItActive() = runBlocking {
        val id = manager.create("Berge", "", "a", "b", "Ada", "CC0")
        val other = manager.create("Meer", "", "c", "d")
        manager.activate(id)

        manager.update(id, "Wald", "Harz", "e", "f")

        assertEquals(
            listOf(
                WallpaperPair(id, "Wald", "Harz", "e", "f", true, "Ada", "CC0"),
                WallpaperPair(other, "Meer", "", "c", "d"),
            ),
            manager.pairs.first(),
        )
    }

    @Test
    fun neverMoreThanOnePairIsActive() = runBlocking {
        val ids = List(3) { manager.create("Paar $it", "", "a", "b") }
        assertEquals(emptyList<Long>(), activeIds())

        for (id in ids + ids.first()) {
            manager.activate(id)
            assertEquals(listOf(id), activeIds())
            assertEquals(id, manager.activePair.first()?.id)
        }

        manager.activate(id = 999)
        assertEquals(listOf(ids.first()), activeIds())
    }

    @Test
    fun deletingTheActivePairLeavesNoneActive() = runBlocking {
        val active = manager.create("Berge", "", "a", "b")
        val other = manager.create("Meer", "", "c", "d")
        manager.activate(active)

        manager.delete(active)

        assertNull(manager.activePair.first())
        assertEquals(listOf(other), manager.pairs.first().map { it.id })
    }

    private suspend fun activeIds() = manager.pairs.first().filter { it.active }.map { it.id }
}
