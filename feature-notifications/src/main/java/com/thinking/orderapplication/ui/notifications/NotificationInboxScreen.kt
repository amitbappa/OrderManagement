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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.notification.AppNotification

@Composable
fun NotificationBellRoute(
    onClick: () -> Unit,
    viewModel: NotificationBellViewModel = hiltViewModel(),
) {
    val count by viewModel.unreadCount.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(if (count > 0) "Notifications ($count unread)" else "Notifications")
    }
}

@Composable
fun NotificationInboxRoute(
    onBack: () -> Unit,
    onOrder: (AppNotification) -> Unit,
    viewModel: NotificationInboxViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    NotificationInboxScreen(state, onBack, { viewModel.markRead(it, onOrder) },
        viewModel::markAllRead, viewModel::refresh, viewModel::loadMore)
}

@Composable
fun NotificationInboxScreen(
    state: NotificationInboxUiState,
    onBack: () -> Unit,
    onNotification: (AppNotification) -> Unit,
    onReadAll: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
) {
    Scaffold(topBar = {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
            TextButton(onClick = onBack) { Text("Back") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Notifications", style = MaterialTheme.typography.headlineSmall)
                if (state.unreadCount > 0) TextButton(onClick = onReadAll) { Text("Mark all read") }
            }
        }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            NotificationPermissionCard()
            when {
                state.loading -> Box(Modifier.fillMaxSize()) { CircularProgressIndicator() }
                state.error != null && state.notifications.isEmpty() -> Column {
                    Text(state.error); Button(onClick = onRetry) { Text("Try again") }
                }
                state.notifications.isEmpty() -> Text("No notifications yet.")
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
