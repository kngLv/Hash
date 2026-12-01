package com.hash.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.hash.database.entity.CrashLogEntity
import com.hash.database.entity.CrashLogSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface CrashLogDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(log: CrashLogEntity)

    @Query("SELECT id, timestamp, kind, name, message FROM crash_log ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<CrashLogSummary>>

    @Query("SELECT stackTrace FROM crash_log WHERE id = :id")
    suspend fun getStackTrace(id: String): String?
}
