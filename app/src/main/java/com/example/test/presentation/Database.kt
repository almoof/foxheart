package com.example.test.presentation

import androidx.room.*

@Entity(tableName = "meltdown_events")
data class MeltdownEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val sessionId: Int,
    val secondsSinceAppStart: Long,
    val heartRate: Int,
    val riskLevel: String,
    val startHr: Int,
    val endHr: Int,
    val hrChangePercent: Float,
    val latitude: Double,
    val longitude: Double,
    val realTimestamp: Long,
    val hrHistory: String // НОВОЕ ПОЛЕ: Храним пульс через запятую для графика
)

@Dao
interface MeltdownDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: MeltdownEntity)

    @Query("SELECT MAX(sessionId) FROM meltdown_events")
    suspend fun getMaxSessionId(): Int?

    @Query("SELECT * FROM meltdown_events ORDER BY id DESC")
    suspend fun getAllEvents(): List<MeltdownEntity>

    @Query("DELETE FROM meltdown_events")
    suspend fun clearAll()
}

// УВЕЛИЧИЛИ ВЕРСИЮ ДО 2
@Database(entities = [MeltdownEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun meltdownDao(): MeltdownDao
}