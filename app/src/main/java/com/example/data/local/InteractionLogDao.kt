package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.InteractionType
import com.example.data.model.UserInteractionLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface InteractionLogDao {
    @Query("SELECT * FROM user_interaction_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<UserInteractionLogEntity>>

    @Query("SELECT * FROM user_interaction_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentLogs(limit: Int = 100): Flow<List<UserInteractionLogEntity>>

    @Query("SELECT * FROM user_interaction_logs WHERE interactionType = :type ORDER BY timestamp DESC")
    fun getLogsByType(type: InteractionType): Flow<List<UserInteractionLogEntity>>

    @Query("SELECT * FROM user_interaction_logs WHERE promptText LIKE '%' || :query || '%' OR responseText LIKE '%' || :query || '%' OR triggerSource LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchLogs(query: String): Flow<List<UserInteractionLogEntity>>

    @Query("SELECT COUNT(*) FROM user_interaction_logs")
    fun getTotalLogsCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM user_interaction_logs WHERE isSuccess = 1")
    fun getSuccessfulLogsCount(): Flow<Int>

    @Query("SELECT AVG(latencyMs) FROM user_interaction_logs WHERE latencyMs > 0")
    fun getAverageLatencyMs(): Flow<Double?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: UserInteractionLogEntity): Long

    @Query("DELETE FROM user_interaction_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM user_interaction_logs")
    suspend fun clearAllLogs()

    @Query("DELETE FROM user_interaction_logs WHERE timestamp < :cutoffTimestamp")
    suspend fun deleteOldLogs(cutoffTimestamp: Long)
}
