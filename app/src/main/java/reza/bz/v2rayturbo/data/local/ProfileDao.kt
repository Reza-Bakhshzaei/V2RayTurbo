package reza.bz.v2rayturbo.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {

    @Query(
        """
        SELECT * FROM server_profiles
        ORDER BY
            CASE WHEN pingMs IS NULL THEN 1 ELSE 0 END ASC,
            pingMs ASC,
            name COLLATE NOCASE ASC
        """
    )
    fun getAllProfiles(): Flow<List<ServerProfileEntity>>

    @Query(
        "SELECT id FROM server_profiles WHERE isSelected = 1 LIMIT 1"
    )
    fun getSelectedProfileId(): Flow<String?>

    @Query(
        """
        UPDATE server_profiles
        SET isSelected = CASE
            WHEN id = :profileId THEN 1
            ELSE 0
        END
        """
    )
    suspend fun setSelectedProfile(profileId: String)

    @Query("SELECT * FROM server_profiles")
    suspend fun getAllProfilesOne(): List<ServerProfileEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertProfileIfNotExists(
        profile: ServerProfileEntity
    ): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ServerProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfiles(profiles: List<ServerProfileEntity>)

    @Query("DELETE FROM server_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: String)

    @Query("DELETE FROM server_profiles")
    suspend fun deleteAllProfiles()

    @Query(
        """
        UPDATE server_profiles
        SET pingMs = :pingMs,
            lastPingAt = :timestamp
        WHERE id = :profileId
        """
    )
    suspend fun updatePing(
        profileId: String,
        pingMs: Long,
        timestamp: Long
    )

    @Query(
        """
        UPDATE server_profiles
        SET pingMs = NULL,
            lastPingAt = NULL
        """
    )
    suspend fun clearAllPings()

    @Query("DELETE FROM server_profiles WHERE id IN (:profileIds)")
    suspend fun deleteProfiles(profileIds: List<String>)

    @Query("""
    DELETE FROM server_profiles
    WHERE subscriptionId = :subscriptionId
""")
    suspend fun deleteProfilesBySubscription(
        subscriptionId: String
    )

    @Query("""
    UPDATE server_profiles
    SET subscriptionId = :subscriptionId
    WHERE id = :profileId
""")
    suspend fun updateSubscriptionOwner(
        profileId: String,
        subscriptionId: String?
    )

    @Query("""
    SELECT * FROM server_profiles
    WHERE subscriptionId = :subscriptionId
""")
    suspend fun getProfilesBySubscription(
        subscriptionId: String
    ): List<ServerProfileEntity>

    @Query("""
    SELECT * FROM server_profiles
    WHERE id = :profileId
    LIMIT 1
""")
    suspend fun getProfileById(
        profileId: String
    ): ServerProfileEntity?

}