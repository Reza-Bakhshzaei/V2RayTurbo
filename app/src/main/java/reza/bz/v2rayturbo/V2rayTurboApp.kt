
package reza.bz.v2rayturbo

import android.app.Application
import androidx.room.Room
import reza.bz.v2rayturbo.data.local.V2RayDatabase
import reza.bz.v2rayturbo.data.repository.ProfileRepositoryImpl
import reza.bz.v2rayturbo.data.repository.SubscriptionRepositoryImpl
import reza.bz.v2rayturbo.domain.repository.ProfileRepository
import reza.bz.v2rayturbo.domain.repository.SubscriptionRepository

class V2RayTurboApp : Application() {

    private val database by lazy {
        Room.databaseBuilder(
            applicationContext,
            V2RayDatabase::class.java,
            "v2ray_turbo.db"
        )
            .addMigrations(
                V2RayDatabase.MIGRATION_1_2,
                V2RayDatabase.MIGRATION_2_3,
                V2RayDatabase.MIGRATION_3_4,
                V2RayDatabase.MIGRATION_4_5,
                V2RayDatabase.MIGRATION_5_6,
                V2RayDatabase.MIGRATION_6_7,
                V2RayDatabase.MIGRATION_7_8,
                V2RayDatabase.MIGRATION_8_9
            )
            .build()
    }

    val profileRepository: ProfileRepository by lazy {
        ProfileRepositoryImpl(database.profileDao())
    }

    val subscriptionRepository: SubscriptionRepository by lazy {
        SubscriptionRepositoryImpl(database.subscriptionDao())
    }
}
