package com.thinking.orderapplication.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImageUrlResolverTest {
    @Test
    fun `image resolver handles relative absolute blank and null paths`() {
        val base = "http://10.0.2.2:8080/"
        assertEquals("http://10.0.2.2:8080/images/a.png", resolveImageUrl("/images/a.png", base))
        assertEquals("https://cdn.example/a.png", resolveImageUrl("https://cdn.example/a.png", base))
        assertNull(resolveImageUrl("  ", base))
        assertNull(resolveImageUrl(null, base))
    }
}
