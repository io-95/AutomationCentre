package io.github.io95.automationcentre

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

class WallpaperPairManager(
    private val repository: WallpaperRepository,
    private val images: ImageStorage,
    private val onLastDeleted: () -> Unit = {},
) {
    val pairs: Flow<List<WallpaperPair>> = repository.pairs()
    val activePair: Flow<WallpaperPair?> = repository.activePair()

    fun pair(id: Long): Flow<WallpaperPair?> = pairs.map { all -> all.find { it.id == id } }

    /** Returns the id. A new pair is never active, see [activate]. */
    suspend fun create(
        title: String,
        description: String,
        lightImagePath: String,
        darkImagePath: String,
        author: String? = null,
        license: String? = null,
    ): Long = repository.insert(
        WallpaperPair(
            title = title,
            description = description,
            lightImagePath = lightImagePath,
            darkImagePath = darkImagePath,
            author = author,
            license = license,
        ),
    )

    /** Also deletes images that the pair no longer uses. */
    suspend fun update(
        id: Long,
        title: String,
        description: String,
        lightImagePath: String,
        darkImagePath: String,
    ) {
        val old = pair(id).first() ?: return
        repository.update(id, title, description, lightImagePath, darkImagePath)
        val replaced = listOf(old.lightImagePath, old.darkImagePath) - setOf(lightImagePath, darkImagePath)
        images.delete(*replaced.toTypedArray())
    }

    /** Also deletes both images. */
    suspend fun delete(pair: WallpaperPair) {
        repository.delete(pair.id)
        images.delete(pair.lightImagePath, pair.darkImagePath)
        if (pairs.first().isEmpty()) onLastDeleted()
    }

    /** Deactivates all other pairs. */
    suspend fun activate(id: Long) = repository.activate(id)

    suspend fun deactivate(id: Long) = repository.deactivate(id)
}
