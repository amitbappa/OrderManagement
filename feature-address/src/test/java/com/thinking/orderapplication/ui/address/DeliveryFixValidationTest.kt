package com.thinking.orderapplication.ui.address

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeliveryFixValidationTest {
    @Test fun `recent accurate GPS fix with valid coordinates is accepted`() {
        assertTrue(usableDeliveryFix(true, 20f, 2_000, 22.5726, 88.3639))
    }

    @Test fun `missing accuracy stale fix or bad coordinates are rejected`() {
        assertFalse(usableDeliveryFix(false, 0f, 1_000, 22.5726, 88.3639))
        assertFalse(usableDeliveryFix(true, 101f, 1_000, 22.5726, 88.3639))
        assertFalse(usableDeliveryFix(true, 20f, 30_001, 22.5726, 88.3639))
        assertFalse(usableDeliveryFix(true, 20f, 1_000, 91.0, 88.3639))
        assertFalse(usableDeliveryFix(true, 20f, 1_000, 22.5726, Double.NaN))
    }
}
