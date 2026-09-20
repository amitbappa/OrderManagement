package com.thinking.orderapplication.ui.profile

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileFormattingTest {
    @Test
    fun memberSinceFormatsLocalBackendTimestampWithoutRawTechnicalValue() {
        assertEquals("Member since Sep 2026", formatMemberSince("2026-09-14T11:47:40.545735"))
    }

    @Test
    fun memberSinceOmitsInvalidTimestamp() {
        assertNull(formatMemberSince("not-a-date"))
    }
}
