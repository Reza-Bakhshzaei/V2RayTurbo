package reza.bz.v2rayturbo.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {

    @Query("""
        SELECT * FROM subscriptions
        ORDER BY name COLLATE NOCASE ASC
    """)
    fun getAll(): Flow<List<SubscriptionEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(subscription: SubscriptionEntity)

    @Query("""
        UPDATE subscriptions
        SET lastUpdatedAt = :timestamp
        WHERE id = :id
    """)
    suspend fun updateLastUpdated(
        id: String,
        timestamp: Long
    )

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM subscriptions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SubscriptionEntity?

    @Query("""
    UPDATE subscriptions
    SET profileHashes = :profileHashes
    WHERE id = :id
""")
    suspend fun updateProfileHashes(
        id: String,
        profileHashes: String
    )
}