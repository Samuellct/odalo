package io.github.samuellct.odalo.data.trip

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripPermissionStatusTest {
    @Test
    fun missingKeepsTheSetupOrder() {
        val status = TripPermissionStatus(setOf(TripPermission.LOCATION, TripPermission.BATTERY))

        assertEquals(
            listOf(TripPermission.NEARBY_DEVICES, TripPermission.BACKGROUND_LOCATION, TripPermission.NOTIFICATIONS),
            status.missing,
        )
        assertFalse(status.complete)
    }

    @Test
    fun completeWhenEverythingIsGranted() {
        assertTrue(TripPermissionStatus(TripPermission.entries.toSet()).complete)
    }

    @Test
    fun backgroundLocationWaitsForLocationWhileInUse() {
        val none = TripPermissionStatus(emptySet())
        val located = TripPermissionStatus(setOf(TripPermission.LOCATION))

        assertFalse(none.canAsk(TripPermission.BACKGROUND_LOCATION))
        assertTrue(none.canAsk(TripPermission.NOTIFICATIONS))
        assertTrue(located.canAsk(TripPermission.BACKGROUND_LOCATION))
    }
}
