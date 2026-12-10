package `in`.bwrcart.core

import `in`.bwrcart.core.config.BackendConfig
import `in`.bwrcart.core.geo.GeoUtils
import `in`.bwrcart.core.model.BoundaryPointDto
import `in`.bwrcart.core.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreLogicTest {

    private val baruaSagarPolygon = listOf(
        BoundaryPointDto(25.4150, 78.6950),
        BoundaryPointDto(25.4150, 78.7800),
        BoundaryPointDto(25.3350, 78.7800),
        BoundaryPointDto(25.3350, 78.6950)
    )

    @Test
    fun `point inside Barua Sagar polygon returns true`() {
        assertTrue(GeoUtils.isPointInPolygon(25.3778, 78.7364, baruaSagarPolygon))
    }

    @Test
    fun `point outside Barua Sagar polygon returns false`() {
        // Jhansi Junction (~22 km west)
        assertFalse(GeoUtils.isPointInPolygon(25.4484, 78.5685, baruaSagarPolygon))
    }

    @Test
    fun `polygon with fewer than 3 points returns false`() {
        assertFalse(GeoUtils.isPointInPolygon(25.3778, 78.7364, baruaSagarPolygon.take(2)))
    }

    @Test
    fun `straight line distance is non-negative and clearly labeled direct`() {
        val km = GeoUtils.straightLineDistanceKm(25.3778, 78.7364, 25.3878, 78.7464)
        assertTrue(km in 1.2..1.8)
        val formatted = GeoUtils.formatStraightLineDistance(25.3778, 78.7364, 25.3878, 78.7464)
        assertTrue(formatted.endsWith("km (direct)"))
    }

    @Test
    fun `stale location detection flags old timestamps`() {
        assertTrue(GeoUtils.isLocationStale("2020-01-01T00:00:00Z"))
        assertTrue(GeoUtils.isLocationStale(null))
    }

    @Test
    fun `backend config rejects placeholder anon key`() {
        val placeholder = BackendConfig("https://drvnmwrgioobwhtcsccx.supabase.co", "YOUR_SUPABASE_ANON_KEY")
        assertFalse(placeholder.isConfigured)

        val real = BackendConfig("https://drvnmwrgioobwhtcsccx.supabase.co", "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.real")
        assertTrue(real.isConfigured)
    }

    @Test
    fun `user roles parse strictly`() {
        assertEquals(UserRole.CUSTOMER, UserRole.fromDb("customer"))
        assertEquals(UserRole.RIDER, UserRole.fromDb("rider"))
        assertEquals(UserRole.ADMIN, UserRole.fromDb("admin"))
        assertEquals(null, UserRole.fromDb("unknown"))
    }
}
