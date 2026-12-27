package io.github.io95.automationcentre

import android.content.Context
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlinx.coroutines.flow.Flow

@Entity
data class WallpaperPair(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val lightImagePath: String,
    val darkImagePath: String,
    val active: Boolean = false,
    val author: String? = null,
    val license: String? = null,
)

@Dao
interface WallpaperRepository {
    @Query("SELECT * FROM WallpaperPair ORDER BY id")
    fun pairs(): Flow<List<WallpaperPair>>

    @Query("SELECT * FROM WallpaperPair WHERE active")
    fun activePair(): Flow<WallpaperPair?>

    @Insert
    suspend fun insert(pair: WallpaperPair): Long

    @Query(
        """UPDATE WallpaperPair SET title = :title, description = :description,
        lightImagePath = :lightImagePath, darkImagePath = :darkImagePath WHERE id = :id""",
    )
    suspend fun update(
        id: Long,
        title: String,
        description: String,
        lightImagePath: String,
        darkImagePath: String,
    )

    @Query("DELETE FROM WallpaperPair WHERE id = :id")
    suspend fun delete(id: Long)

    /** One statement, so there is never a moment with two active pairs. An unknown id changes nothing. */
    @Query(
        """UPDATE WallpaperPair SET active = (id = :id)
        WHERE EXISTS (SELECT 1 FROM WallpaperPair WHERE id = :id)""",
    )
    suspend fun activate(id: Long)
}

@Database(entities = [WallpaperPair::class], version = 1)
abstract class WallpaperDatabase : RoomDatabase() {
    abstract fun wallpaperRepository(): WallpaperRepository

    companion object {
        @Volatile
        private var instance: WallpaperDatabase? = null

        /** Shared by app and wallpaper service, otherwise the service would miss changes. */
        fun get(context: Context): WallpaperDatabase = instance ?: synchronized(this) {
            instance ?: open(context).also { instance = it }
        }

        /** Device-protected, so the wallpaper can read it after a restart before the first unlock. */
        internal fun open(context: Context): WallpaperDatabase = Room.databaseBuilder<WallpaperDatabase>(
            context.applicationContext.createDeviceProtectedStorageContext(),
            "wallpapers.db",
        ).setDriver(AndroidSQLiteDriver()).build()
    }
}
