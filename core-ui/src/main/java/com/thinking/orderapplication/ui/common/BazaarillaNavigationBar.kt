package com.thinking.orderapplication.ui.common

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun BazaarillaNavigationBar(
    labels: List<String>,
    bazaarilla: Boolean,
    minimumItemWidths: List<Dp> = emptyList(),
    item: @Composable RowScope.(index: Int, labelLines: Int) -> Unit,
) {
    val spacing = if (bazaarilla) 0.dp else 8.dp
    val style = MaterialTheme.typography.labelMedium
    val selectedStyle = style.copy(fontWeight = FontWeight.SemiBold)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val gap = with(density) { spacing.roundToPx() }
    val minTarget = with(density) { 48.dp.roundToPx() }
    Surface(
        modifier = Modifier.focusGroup().semantics {
            isTraversalGroup = true
            traversalIndex = 1f
        },
        color = if (bazaarilla) MaterialTheme.colorScheme.surface else NavigationBarDefaults.containerColor,
    ) {
        Column(Modifier.selectableGroup()) {
            if (bazaarilla) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            BoxWithConstraints(Modifier.fillMaxWidth().windowInsetsPadding(NavigationBarDefaults.windowInsets)) {
                val width = constraints.maxWidth
                val widths = labels.mapIndexed { index, label ->
                    val iconWidth = minimumItemWidths.getOrNull(index)?.let { with(density) { it.roundToPx() } } ?: 0
                    maxOf(measurer.measure(label, style).size.width, measurer.measure(label, selectedStyle).size.width, iconWidth)
                }
                val rows = navigationRows(widths, width, gap, minTarget)
                Column {
                    rows.forEach { indices ->
                        val slot = (width - gap * (indices.count() - 1)) / indices.count()
                        val labelConstraints = Constraints(maxWidth = slot.coerceAtLeast(1))
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            indices.forEach { index ->
                                key(index) {
                                    val label = labels[index]
                                    val lines = maxOf(
                                        measurer.measure(label, style, constraints = labelConstraints).lineCount,
                                        measurer.measure(label, selectedStyle, constraints = labelConstraints).lineCount,
                                    )
                                    item(index, lines)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun navigationRows(
    widths: List<Int>,
    available: Int,
    gap: Int,
    minTarget: Int,
): List<IntRange> {
    if (widths.isEmpty()) return emptyList()
    val oneRowSlot = (available - (widths.size - 1) * gap) / widths.size
    if (oneRowSlot >= minTarget && widths.all { it <= oneRowSlot }) return listOf(widths.indices)
    return widths.indices.chunked((widths.size + 1) / 2).map { it.first()..it.last() }
}

@Composable
fun bazaarillaNavigationItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = MaterialTheme.colorScheme.primary,
    selectedTextColor = MaterialTheme.colorScheme.primary,
    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
)
