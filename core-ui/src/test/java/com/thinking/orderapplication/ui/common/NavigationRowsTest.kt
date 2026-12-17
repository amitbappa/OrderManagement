package com.thinking.orderapplication.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationRowsTest {
    @Test fun `all measured labels and touch targets fit the full row`() {
        assertEquals(listOf(0..4), navigationRows(listOf(49, 59, 60, 64, 55), 352, 8, 48))
    }

    @Test fun `one long selected label causes stable three plus two placement`() {
        assertEquals(listOf(0..2, 3..4), navigationRows(listOf(49, 59, 60, 65, 55), 352, 8, 48))
    }

    @Test fun `short labels cannot make subminimum targets fit`() {
        assertEquals(listOf(0..2, 3..4), navigationRows(List(5) { 30 }, 239, 0, 48))
    }
}
