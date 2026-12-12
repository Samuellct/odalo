package io.github.samuellct.odalo.data.trip

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TriggerDeviceTest {
    @Test
    fun matchesTheChosenDeviceWhateverTheCase() {
        assertTrue(isTriggerDevice("AA:BB:CC:DD:EE:FF", "aa:bb:cc:dd:ee:ff"))
    }

    @Test
    fun ignoresAnotherDevice() {
        assertFalse(isTriggerDevice("11:22:33:44:55:66", "AA:BB:CC:DD:EE:FF"))
    }

    @Test
    fun ignoresEverythingUntilADeviceIsChosen() {
        assertFalse(isTriggerDevice("AA:BB:CC:DD:EE:FF", null))
        assertFalse(isTriggerDevice(null, null))
    }
}
