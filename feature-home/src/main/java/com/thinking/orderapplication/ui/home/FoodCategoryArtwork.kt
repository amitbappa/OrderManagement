package com.thinking.orderapplication.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.feature.home.R
import com.thinking.orderapplication.ui.common.CustomerChannelIcon
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import kotlin.math.roundToInt

@Composable
fun rememberFoodCategoryArtwork(): ImageBitmap = ImageBitmap.imageResource(R.drawable.bazaarilla_food_categories)

@Composable
fun FoodIllustratedCategory(
    key: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    artwork: ImageBitmap,
    modifier: Modifier = Modifier,
) {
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
        contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            Modifier.widthIn(min = 64.dp, max = 144.dp).heightIn(min = 84.dp).padding(3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (quadrant != null) {
                Canvas(Modifier.size(58.dp).clip(CircleShape).testTag("food-category-art-$key")) {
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
                Surface(Modifier.size(58.dp).testTag("food-category-fallback-$key"), shape = CircleShape, color = MaterialTheme.colorScheme.surface) {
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
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}
