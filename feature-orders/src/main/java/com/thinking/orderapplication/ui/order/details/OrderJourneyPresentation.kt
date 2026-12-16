package com.thinking.orderapplication.ui.order.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.ui.common.BazaarillaPanel
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
internal fun orderIdentitySurface(channel: OrderChannel): Color =
    if (channel == OrderChannel.MARKET) BazaarillaDesign.marketSupportingSurface else MaterialTheme.colorScheme.primaryContainer

@Composable
internal fun OrderJourneyGroup(
    styled: Boolean,
    divider: Boolean = false,
    container: Color = MaterialTheme.colorScheme.surface,
    content: @Composable () -> Unit,
) {
    if (styled) {
        BazaarillaPanel(Modifier.fillMaxWidth(), containerColor = container) {
            Column(
                Modifier.fillMaxWidth().padding(BazaarillaDesign.screenInset),
                verticalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
                content = { ProvideTextStyle(MaterialTheme.typography.bodyMedium, content) },
            )
        }
    } else {
        if (divider) HorizontalDivider(Modifier.padding(vertical = 20.dp))
        content()
    }
}

@Composable
internal fun OrderJourneyHeading(label: String) {
    Text(label, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
}

@Composable
internal fun OrderJourneyTextAction(label: String, styled: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = if (styled) Modifier.heightIn(min = BazaarillaDesign.touchTarget) else Modifier,
    ) { Text(label) }
}

@Composable
internal fun OrderAmountRow(label: String, value: String, styled: Boolean, total: Boolean = false) {
    val typography = if (total) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.bodyMedium
    if (!styled) {
        Text("$label: $value", style = if (total) typography else MaterialTheme.typography.bodyLarge)
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        if (maxWidth < 190.dp * LocalDensity.current.fontScale) {
            Column {
                Text(label, style = typography)
                Text(value, style = typography)
            }
        } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall)) {
            Text(label, Modifier.weight(1f), style = typography)
            Text(value, Modifier.weight(0.6f), style = typography, textAlign = TextAlign.End)
        }
    }
}
