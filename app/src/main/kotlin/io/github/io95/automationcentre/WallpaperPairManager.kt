package io.github.io95.automationcentre

import kotlinx.coroutines.flow.Flow

class WallpaperPairManager(private val repository: WallpaperRepository, private val images: ImageStorage) {
    val pairs: Flow<List<WallpaperPair>> = repository.pairs()
    val activePair: Flow<WallpaperPair?> = repository.activePair()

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

    suspend fun update(
        id: Long,
        title: String,
        description: String,
        lightImagePath: String,
        darkImagePath: String,
    ) = repository.update(id, title, description, lightImagePath, darkImagePath)

    /** Also deletes both images. */
    suspend fun delete(pair: WallpaperPair) {
        repository.delete(pair.id)
        images.delete(pair.lightImagePath, pair.darkImagePath)
    }

    /** Deactivates all other pairs. */
    suspend fun activate(id: Long) = repository.activate(id)

    suspend fun deactivate(id: Long) = repository.deactivate(id)
}
