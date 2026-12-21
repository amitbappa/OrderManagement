package com.thinking.orderapplication.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.core.ui.R
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BazaarillaScreenHeader(
    title: String,
    navigation: @Composable () -> Unit = {},
    reflowTitle: Boolean = false,
    titleReflowWidth: Dp = 280.dp,
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(Modifier.background(MaterialTheme.colorScheme.background).windowInsetsPadding(windowInsets)) {
        if (reflowTitle) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val fontScale = LocalDensity.current.fontScale
                // Reserve room for the title and its actions as type scales up.
                val stackTitle = maxWidth < titleReflowWidth * fontScale
                if (stackTitle) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = BazaarillaDesign.screenInset)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            navigation()
                            Spacer(Modifier.weight(1f))
                            actions()
                        }
                        Text(
                            title,
                            Modifier.padding(bottom = BazaarillaDesign.spacingSmall).semantics { heading() },
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                } else {
                    HeaderRow(title, navigation, actions, Modifier.semantics { heading() })
                }
            }
        } else {
            HeaderRow(title, navigation, actions)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun HeaderRow(
    title: String,
    navigation: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    titleModifier: Modifier = Modifier,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp)
            .padding(horizontal = BazaarillaDesign.screenInset, vertical = BazaarillaDesign.spacingSmall),
        horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        navigation()
        Text(title, titleModifier.weight(1f), style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground)
        actions()
    }
}

@Composable
fun BazaarillaUpdatesAction(onClick: () -> Unit) {
    BazaarillaOutlinedAction(onClick = onClick, modifier = Modifier.size(BazaarillaDesign.touchTarget)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Notifications, contentDescription = stringResource(R.string.bazaarilla_updates))
        }
    }
}

@Composable
fun BazaarillaBackAction(label: String, onBack: () -> Unit) {
    TextButton(onClick = onBack, modifier = Modifier.heightIn(min = BazaarillaDesign.touchTarget)) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(BazaarillaDesign.compactIconSize))
        Spacer(Modifier.width(BazaarillaDesign.spacingExtraSmall))
        Text(label)
    }
}
