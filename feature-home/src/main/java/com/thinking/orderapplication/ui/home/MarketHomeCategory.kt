package com.thinking.orderapplication.ui.home

/** A MARKET Home shortcut has an editorial identity independent of its displayed name. */
data class MarketHomeCategory(val id: String, val label: String)

internal val marketHomeShortcuts = listOf(
    MarketHomeCategory("vegetables", "Vegetables"),
    MarketHomeCategory("fruits", "Fruits"),
    MarketHomeCategory("fish-meat", "Fish & Meat"),
    MarketHomeCategory("dairy", "Dairy"),
    MarketHomeCategory("snacks", "Snacks"),
    MarketHomeCategory("beverages", "Beverages"),
)

internal fun List<MarketHomeCategory>.marketShortcutsByIdentity(): List<MarketHomeCategory> =
    filter { it.id.isNotBlank() && it.label.isNotBlank() }.distinctBy(MarketHomeCategory::id)

internal data class MarketCategoryArtSource(val x: Int, val y: Int, val width: Int, val height: Int)

internal fun marketCategoryArtSource(id: String, width: Int, height: Int): MarketCategoryArtSource? {
    val cell = when (id) {
        "vegetables" -> 0
        "fruits" -> 1
        "fish-meat" -> 2
        "dairy" -> 3
        "snacks" -> 4
        "beverages" -> 5
        else -> return null
    }
    // The approved sprite is three square cells across and two down.
    val cellWidth = width / 3
    val cellHeight = height / 2
    if (cellWidth <= 0 || cellWidth != cellHeight || width % 3 != 0 || height % 2 != 0) return null
    val x = cellWidth * (cell % 3)
    val y = cellHeight * (cell / 3)
    if (x !in 0..(width - cellWidth) || y !in 0..(height - cellHeight)) return null
    return MarketCategoryArtSource(x, y, cellWidth, cellHeight)
}

internal data class MarketCategoryAnchor(val id: String, val offset: Int, val geometry: String)
internal data class MarketCategoryScrollPosition(val group: Int, val offset: Int)

internal fun marketCategoryPosition(
    groups: List<List<MarketHomeCategory>>,
    anchor: MarketCategoryAnchor?,
    columns: Int,
    stride: Int,
    geometry: String,
): MarketCategoryScrollPosition {
    if (anchor == null) return MarketCategoryScrollPosition(0, 0)
    val groupIndex = groups.indexOfFirst { group -> group.any { it.id == anchor.id } }
    if (groupIndex < 0) return MarketCategoryScrollPosition(0, 0)
    val column = groups[groupIndex].indexOfFirst { it.id == anchor.id } % columns
    val offset = if (anchor.geometry == geometry) anchor.offset else 0
    return MarketCategoryScrollPosition(groupIndex, column * stride + offset.coerceIn(0, stride - 1))
}
