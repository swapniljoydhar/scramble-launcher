package com.scramble.launcher

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.scramble.launcher.data.database.NotificationMetadataEntity
import com.scramble.launcher.data.database.ScrambleDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NotificationMetadataDaoTest {

    @Test
    fun incrementStoresOnlyPackageCountAndTimestamps() = runBlocking {
        val database = inMemoryDatabase()
        try {
            val dao = database.notificationMetadataDao()

            dao.incrementMetadata("example.app", 100L)
            dao.incrementMetadata("example.app", 250L)

            assertEquals(
                listOf(NotificationMetadataEntity("example.app", count = 2, firstTimestamp = 100L, lastTimestamp = 250L)),
                dao.getPackagesWithUnreadNotifications().first()
            )
        } finally {
            database.close()
        }
    }

    @Test
    fun clearingDeliveredPackagesRemovesTheirMetadata() = runBlocking {
        val database = inMemoryDatabase()
        try {
            val dao = database.notificationMetadataDao()
            dao.incrementMetadata("example.one", 100L)
            dao.incrementMetadata("example.two", 200L)

            dao.clearMetadataForPackages(listOf("example.one"))

            assertEquals(
                listOf(NotificationMetadataEntity("example.two", count = 1, firstTimestamp = 200L, lastTimestamp = 200L)),
                dao.getPackagesWithUnreadNotifications().first()
            )
        } finally {
            database.close()
        }
    }

    private fun inMemoryDatabase() = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        ScrambleDatabase::class.java
    ).build()
}
