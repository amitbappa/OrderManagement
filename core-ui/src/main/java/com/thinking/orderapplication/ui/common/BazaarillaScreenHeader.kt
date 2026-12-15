package com.thinking.orderapplication.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.ui.unit.dp
import com.thinking.orderapplication.core.ui.R
import com.thinking.orderapplication.ui.theme.BazaarillaDesign

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BazaarillaScreenHeader(
    title: String,
    navigation: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(Modifier.background(MaterialTheme.colorScheme.background).windowInsetsPadding(TopAppBarDefaults.windowInsets)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp)
                .padding(horizontal = BazaarillaDesign.screenInset, vertical = BazaarillaDesign.spacingSmall),
            horizontalArrangement = Arrangement.spacedBy(BazaarillaDesign.spacingSmall),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            navigation()
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            actions()
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
