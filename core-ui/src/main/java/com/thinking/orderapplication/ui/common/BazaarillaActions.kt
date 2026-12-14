package com.thinking.orderapplication.ui.common

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@Composable
fun BazaarillaPrimaryButton(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.heightIn(min = BazaarillaDesign.touchTarget),
        shape = BazaarillaDesign.controlShape,
        contentPadding = PaddingValues(horizontal = BazaarillaDesign.spacingMedium, vertical = BazaarillaDesign.spacingSmall),
        content = content,
    )
}

@Composable
fun BazaarillaOutlinedAction(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = BazaarillaDesign.controlShape,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = BazaarillaDesign.touchTarget),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content,
    )
}
