package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.BuildingPlacementEntity
import com.example.data.local.NexoraDatabase
import com.example.data.local.NexoraRepository
import com.example.domain.model.NexoraCatalog
import com.example.domain.model.ResourceType
import com.example.domain.model.SkyBloomWorldData
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NexoraGameplayTest {

    private lateinit var db: NexoraDatabase
    private lateinit var repo: NexoraRepository

    @Before
    fun setup() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(app, NexoraDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = NexoraRepository(db.nexoraDao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `catalog has 5 regions and 8 original creatures`() {
        assertEquals(5, NexoraCatalog.regions.size)
        assertEquals(8, NexoraCatalog.creatures.size)
        assertEquals(6, SkyBloomWorldData.landmarks.size)
    }

    @Test
    fun `world walkability respects void chasms, jumps, and built skybridges`() {
        // Tile (2, 13) is VOID outside Sunpetal Landing
        assertFalse(SkyBloomWorldData.isWalkableAt(2.5f, 13.5f, 0f, emptySet()))
        // Jumping over void is allowed mid-air
        assertTrue(SkyBloomWorldData.isWalkableAt(2.5f, 13.5f, 0.45f, emptySet()))
        // Placing a Skybridge makes the void tile walkable on foot
        assertTrue(SkyBloomWorldData.isWalkableAt(2.5f, 13.5f, 0f, setOf(2 to 13)))
        // Sunpetal Landing center is walkable
        assertTrue(SkyBloomWorldData.isWalkableAt(6.5f, 13.5f, 0f, emptySet()))
    }

    @Test
    fun `local Room save seeds defaults and persists buildings and resources`() = runTest {
        val initial = repo.getSnapshot()
        assertEquals(8, initial.creatures.size)
        assertEquals(4, initial.inventory.find { it.resourceType == ResourceType.TIMBER.name }?.amount)

        val placedId = repo.placeBuilding(
            BuildingPlacementEntity(buildingType = "EXPLORER_CABIN", gridX = 18, gridY = 17, rotationDeg = 90)
        )
        assertTrue(placedId > 0)

        repo.setInventoryAmount(ResourceType.NEXA_CRYSTAL, 12)
        val after = repo.getSnapshot()
        assertEquals(1, after.buildings.size)
        assertEquals(12, after.inventory.find { it.resourceType == ResourceType.NEXA_CRYSTAL.name }?.amount)
        assertNotNull(SkyBloomWorldData.findNearestLandmark(18.5f, 18.0f))
    }
}
