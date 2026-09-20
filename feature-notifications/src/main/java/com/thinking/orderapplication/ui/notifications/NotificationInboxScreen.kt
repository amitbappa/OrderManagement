package com.thinking.orderapplication.ui.notifications

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.notification.AppNotification
import com.thinking.orderapplication.feature.notifications.R

@Composable
fun NotificationInboxRoute(
    onOrder: (AppNotification) -> Unit,
    viewModel: NotificationInboxViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    NotificationInboxScreen(state, { viewModel.markRead(it, onOrder) },
        viewModel::markAllRead, viewModel::refresh, viewModel::loadMore)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationInboxScreen(
    state: NotificationInboxUiState,
    onNotification: (AppNotification) -> Unit,
    onReadAll: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.updates_title)) },
            actions = {
                if (state.unreadCount > 0) TextButton(onClick = onReadAll) { Text("Mark all read") }
            },
        )
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            NotificationPermissionCard()
            when {
                state.loading -> Box(Modifier.fillMaxSize()) { CircularProgressIndicator() }
                state.error != null && state.notifications.isEmpty() -> Column {
                    Text(state.error); Button(onClick = onRetry) { Text("Try again") }
                }
                state.notifications.isEmpty() -> Text(stringResource(R.string.no_updates_yet))
                else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.notifications, key = AppNotification::id) { notification ->
                        Card(
                            Modifier.fillMaxWidth().clickable { onNotification(notification) },
                            colors = CardDefaults.cardColors(containerColor = if (notification.read)
                                MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer),
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(notification.type.displayTitle(), style = MaterialTheme.typography.titleMedium)
                                Text(notification.body)
                                if (!notification.read) Text("Unread", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    if (!state.lastPage) item {
                        Button(onClick = onLoadMore, enabled = !state.loadingMore, modifier = Modifier.fillMaxWidth()) {
                            Text(if (state.loadingMore) "Loading…" else "Load more")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationPermissionCard() {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    var requested by remember { mutableStateOf(false) }
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it; requested = true
    }
    if (shouldOfferNotificationPermission(Build.VERSION.SDK_INT, granted, requested)) {
        Card(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Get order updates", style = MaterialTheme.typography.titleMedium)
                Text("Enable notifications for delivery and payment status changes.")
                Button(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Enable") }
            }
        }
    }
}
