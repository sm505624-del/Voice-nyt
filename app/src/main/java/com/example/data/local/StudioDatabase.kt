package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "saved_takes")
data class SavedTakeEntity(
  @PrimaryKey val id: String,
  val title: String,
  val scriptText: String,
  val modeName: String,
  val moodLabel: String,
  val filePath: String,
  val durationMs: Long,
  val speed: Float,
  val pitch: Float,
  val waveformSerialized: String,
  val createdAtMillis: Long,
) {
  fun waveformBars(): List<Float> =
    waveformSerialized
      .split(",")
      .mapNotNull { it.toFloatOrNull() }
      .ifEmpty { List(32) { 0.2f } }
}

@Dao
interface SavedTakeDao {
  @Query("SELECT * FROM saved_takes ORDER BY createdAtMillis DESC")
  fun observeAll(): Flow<List<SavedTakeEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(take: SavedTakeEntity)

  @Query("DELETE FROM saved_takes WHERE id = :id")
  suspend fun deleteById(id: String)
}

@Database(entities = [SavedTakeEntity::class], version = 1, exportSchema = false)
abstract class StudioDatabase : RoomDatabase() {
  abstract fun savedTakeDao(): SavedTakeDao

  companion object {
    @Volatile private var instance: StudioDatabase? = null

    fun getInstance(context: Context): StudioDatabase =
      instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                StudioDatabase::class.java,
                "toon_dub_studio.db",
              )
              .build()
              .also { instance = it }
        }
  }
}
