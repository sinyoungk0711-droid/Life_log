package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LifelogDao {
    @Query("SELECT * FROM local_profiles WHERE userId = :userId LIMIT 1")
    fun observeProfile(userId: String): Flow<LocalProfileEntity?>

    @Query("SELECT * FROM local_profiles WHERE userId = :userId LIMIT 1")
    suspend fun getProfile(userId: String): LocalProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: LocalProfileEntity)

    @Query("SELECT * FROM local_posts WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observePosts(userId: String): Flow<List<LocalBlogPostEntity>>

    @Query("SELECT * FROM local_posts WHERE userId = :userId AND id = :postId LIMIT 1")
    suspend fun getPost(userId: String, postId: String): LocalBlogPostEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPost(post: LocalBlogPostEntity)

    @Query("DELETE FROM local_posts WHERE userId = :userId AND id = :postId")
    suspend fun deletePost(userId: String, postId: String)

    @Query("SELECT * FROM local_weekly_reports WHERE userId = :userId ORDER BY createdAtMs DESC")
    fun observeWeeklyReports(userId: String): Flow<List<LocalWeeklyReportEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeeklyReport(report: LocalWeeklyReportEntity)

    @Query("SELECT * FROM local_agent_messages WHERE userId = :userId ORDER BY createdAtMs ASC")
    fun observeAgentMessages(userId: String): Flow<List<LocalAgentMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgentMessage(message: LocalAgentMessageEntity)

    @Query("DELETE FROM local_agent_messages WHERE userId = :userId")
    suspend fun clearAgentMessages(userId: String)

    @Query("SELECT * FROM local_editorial_config WHERE id = 'editorial' LIMIT 1")
    fun observeEditorialConfig(): Flow<LocalEditorialConfigEntity?>

    @Query("SELECT * FROM local_editorial_config WHERE id = 'editorial' LIMIT 1")
    suspend fun getEditorialConfig(): LocalEditorialConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEditorialConfig(config: LocalEditorialConfigEntity)
}
