package com.thinking.orderapplication.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.feature.home.R
import com.thinking.orderapplication.ui.common.CustomerChannelIcon
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

@Composable
fun rememberFoodCategoryArtwork(): ImageBitmap = ImageBitmap.imageResource(R.drawable.bazaarilla_food_categories)

@Composable
private fun foodCategoryTileWidth(): Dp = (70.dp * LocalDensity.current.fontScale).coerceIn(70.dp, 144.dp)

@Composable
fun RevealSelectedFoodCategory(row: LazyListState, selectedKey: String, selectedIndex: Int) {
    var revealedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val tileWidth = foodCategoryTileWidth()
    val tileWidthPx = with(LocalDensity.current) { tileWidth.roundToPx() }
    LaunchedEffect(selectedKey, selectedIndex, tileWidthPx) {
        if (selectedIndex < 0 || revealedKey == selectedKey) return@LaunchedEffect
        val layout = snapshotFlow { row.layoutInfo }.first { it.totalItemsCount > selectedIndex && it.visibleItemsInfo.isNotEmpty() }
        val visible = layout.visibleItemsInfo
        val selectedVisible = visible.any {
            it.index == selectedIndex && it.offset < layout.viewportEndOffset && it.offset + it.size > layout.viewportStartOffset
        }
        if (!selectedVisible) {
            // Reveal from the trailing edge when moving forward. LazyRow handles RTL and end clamping.
            val trailingOffset = (layout.viewportEndOffset - layout.afterContentPadding - tileWidthPx).coerceAtLeast(0)
            row.animateScrollToItem(selectedIndex, if (selectedIndex > visible.last().index) -trailingOffset else 0)
        }
        revealedKey = selectedKey
    }
}

@Composable
fun FoodIllustratedCategory(
    key: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    artwork: ImageBitmap,
    modifier: Modifier = Modifier,
) {
    val standardScale = LocalDensity.current.fontScale <= 1f
    val quadrant = when (key) {
        "biryani" -> IntOffset(0, 0)
        "pizza" -> IntOffset(1, 0)
        "bengali" -> IntOffset(0, 1)
        "chinese" -> IntOffset(1, 1)
        else -> null
    }
    Surface(
        modifier = modifier.clip(BazaarillaDesign.controlShape)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        shape = BazaarillaDesign.controlShape,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
        color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer,
        contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
    ) {
        Column(
            Modifier.width(foodCategoryTileWidth()).heightIn(min = 84.dp).padding(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (quadrant != null) {
                Canvas(Modifier.size(56.dp).clip(CircleShape).testTag("food-category-art-$key")) {
                    val half = IntSize(artwork.width / 2, artwork.height / 2)
                    drawImage(
                        image = artwork,
                        srcOffset = IntOffset(half.width * quadrant.x, half.height * quadrant.y),
                        srcSize = half,
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        filterQuality = FilterQuality.Medium,
                    )
                }
            } else {
                Surface(Modifier.size(56.dp).testTag("food-category-fallback-$key"), shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
                    Box(contentAlignment = Alignment.Center) {
                        if (key == "all") {
                            val color = MaterialTheme.colorScheme.primary
                            Canvas(Modifier.size(BazaarillaDesign.iconSize)) {
                                val cell = size.width * 0.28f
                                val gap = size.width * 0.16f
                                val inset = (size.width - 2 * cell - gap) / 2
                                repeat(4) { index ->
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(inset + index % 2 * (cell + gap), inset + index / 2 * (cell + gap)),
                                        size = Size(cell, cell),
                                        cornerRadius = CornerRadius(1.dp.toPx()),
                                        style = Stroke(1.5.dp.toPx()),
                                    )
                                }
                            }
                        } else {
                            CustomerChannelIcon(OrderChannel.FOOD, contentDescription = null)
                        }
                    }
                }
            }
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center,
                minLines = if (standardScale) 2 else 1,
                maxLines = if (standardScale) 2 else Int.MAX_VALUE,
                overflow = if (standardScale) TextOverflow.Ellipsis else TextOverflow.Clip,
            )
        }
    }
}
