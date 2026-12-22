package com.thinking.orderapplication.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MarketHomeCategoryTest {
    @Test fun illustrationsFollowIdentityAcrossReorderAndRename() {
        val expected = listOf(0 to 0, 512 to 0, 1024 to 0, 0 to 512, 512 to 512, 1024 to 512)
        val coordinates = marketHomeShortcuts.zip(expected).associate { (category, point) -> category.id to point }
        marketHomeShortcuts.reversed().map { it.copy(label = "Renamed ${it.label}") }.forEach { category ->
            val (x, y) = coordinates.getValue(category.id)
            assertEquals(MarketCategoryArtSource(x, y, 512, 512), marketCategoryArtSource(category.id, 1536, 1024))
        }
    }

    @Test fun unknownIdentityAndMalformedSpriteUseFallback() {
        assertNull(marketCategoryArtSource("unmapped", 1536, 1024))
        assertNull(marketCategoryArtSource("vegetables", 1536, 512))
        assertNull(marketCategoryArtSource("beverages", 1536, 1023))
        assertNull(marketCategoryArtSource("fish-meat", 0, 1024))
        assertNull(marketCategoryArtSource("fish-meat", -3, 1024))
    }

    @Test fun duplicateIdsKeepFirstValidLabelWhileDuplicateLabelsRetainBothIds() {
        val first = MarketHomeCategory("one", "Shared label")
        val second = MarketHomeCategory("two", first.label)
        val result = listOf(first.copy(label = ""), first, first.copy(label = "Later"), second,
            MarketHomeCategory(" ", "No identity")).marketShortcutsByIdentity()
        assertEquals(listOf(first, second), result)
    }

    @Test fun restoredAnchorKeepsItsReadingPositionAndRebasesChangedGeometry() {
        val categories = marketHomeShortcuts + MarketHomeCategory("grains", "Grains")
        val anchor = MarketCategoryAnchor("fruits", 15, "two-rows")
        assertEquals(MarketCategoryScrollPosition(0, 135),
            marketCategoryPosition(categories.chunked(6), anchor, 3, 120, "two-rows"))
        val reordered = listOf(categories[0], categories.last()) + categories.subList(1, 6)
        assertEquals(MarketCategoryScrollPosition(0, 255),
            marketCategoryPosition(reordered.chunked(6), anchor, 3, 120, "two-rows"))
        assertEquals(MarketCategoryScrollPosition(2, 0),
            marketCategoryPosition(reordered.chunked(1), anchor, 1, 175, "single-row"))
    }

    @Test fun missingAnchorUsesLeadingPositionAndInvalidOffsetIsClamped() {
        val groups = marketHomeShortcuts.drop(1).chunked(6)
        val removed = MarketCategoryAnchor("vegetables", 15, "two-rows")
        assertEquals(MarketCategoryScrollPosition(0, 0), marketCategoryPosition(groups, removed, 3, 120, "two-rows"))
        assertEquals(MarketCategoryScrollPosition(0, 119),
            marketCategoryPosition(groups, removed.copy(id = "fruits", offset = Int.MAX_VALUE), 3, 120, "two-rows"))
        assertEquals(MarketCategoryScrollPosition(0, 0), marketCategoryPosition(emptyList(), removed, 3, 120, "two-rows"))
    }
}
