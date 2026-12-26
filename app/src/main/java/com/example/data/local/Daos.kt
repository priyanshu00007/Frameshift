package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaItemDao {
    @Query("SELECT * FROM media_items ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE id = :id")
    suspend fun getById(id: Long): MediaItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: MediaItemEntity): Long

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM media_items")
    suspend fun clearAll()
}

@Dao
interface ConversionJobDao {
    @Query("SELECT * FROM conversion_jobs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ConversionJobEntity>>

    @Query("SELECT * FROM conversion_jobs WHERE status = 'COMPLETED' ORDER BY completedAt DESC")
    fun observeCompleted(): Flow<List<ConversionJobEntity>>

    @Query("SELECT * FROM conversion_jobs WHERE id = :id")
    suspend fun getById(id: Long): ConversionJobEntity?

    @Query("SELECT * FROM conversion_jobs WHERE status = 'QUEUED' ORDER BY createdAt ASC")
    suspend fun getQueuedJobs(): List<ConversionJobEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(job: ConversionJobEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(jobs: List<ConversionJobEntity>): List<Long>

    @Update
    suspend fun update(job: ConversionJobEntity)

    @Query("UPDATE conversion_jobs SET status = :status, progress = :progress, errorMessage = :error WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, progress: Int, error: String?)

    @Query("UPDATE conversion_jobs SET progress = :progress WHERE id = :id AND status = 'PROCESSING'")
    suspend fun updateProgress(id: Long, progress: Int)

    @Query(
        """
        UPDATE conversion_jobs
        SET status = 'COMPLETED', progress = 100, outputPath = :outputPath, outputName = :outputName,
            outputSizeBytes = :outputSizeBytes, outputWidth = :outputWidth, outputHeight = :outputHeight,
            outputDurationMs = :outputDurationMs, errorMessage = NULL, completedAt = :completedAt
        WHERE id = :id
        """
    )
    suspend fun markCompleted(
        id: Long,
        outputPath: String,
        outputName: String,
        outputSizeBytes: Long,
        outputWidth: Int,
        outputHeight: Int,
        outputDurationMs: Long,
        completedAt: Long,
    )

    @Query("DELETE FROM conversion_jobs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM conversion_jobs WHERE status IN ('COMPLETED', 'CANCELLED')")
    suspend fun clearFinished()

    @Query("DELETE FROM conversion_jobs")
    suspend fun clearAll()
}

@Dao
interface ExportPresetDao {
    @Query("SELECT * FROM export_presets ORDER BY isBuiltIn DESC, id ASC")
    fun observeAll(): Flow<List<ExportPresetEntity>>

    @Query("SELECT COUNT(*) FROM export_presets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: ExportPresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(presets: List<ExportPresetEntity>)

    @Query("DELETE FROM export_presets WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomById(id: Long)
}
