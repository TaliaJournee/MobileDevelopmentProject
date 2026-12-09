package edu.ap.dakaniktochniwegsmijten.data.store

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import edu.ap.dakaniktochniwegsmijten.data.local.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FavoriteStoreDaoTest {

    @Test
    fun removingOneStoreKeepsTheOtherStoreWithTheSameName() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .build()

        try {
            val dao = database.favoriteStoreDao()
            val north = FavoriteStore(
                storeId = "north",
                name = "Corner Shop",
                address = "North Street 1",
                addedAt = 100L
            )
            val south = FavoriteStore(
                storeId = "south",
                name = "Corner Shop",
                address = "South Street 2",
                addedAt = 200L
            )

            dao.add(north)
            dao.add(south)
            assertEquals(listOf(south, north), dao.observeFavorites().first())

            dao.remove(south.storeId)
            assertEquals(listOf(north), dao.observeFavorites().first())
        } finally {
            database.close()
        }
    }
}