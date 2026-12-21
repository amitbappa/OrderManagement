package com.thinking.orderapplication.ui.notifications

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.notification.AppNotification
import com.thinking.orderapplication.domain.notification.NotificationType
import com.thinking.orderapplication.feature.notifications.R
import com.thinking.orderapplication.ui.common.CustomerLeadingIcon
import com.thinking.orderapplication.ui.common.BazaarillaBackAction
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun NotificationInboxRoute(
    onOrder: (AppNotification) -> Unit,
    onBack: (() -> Unit)? = null,
    viewModel: NotificationInboxViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    NotificationInboxScreen(state, { viewModel.markRead(it, onOrder) },
        viewModel::markAllRead, viewModel::refresh, viewModel::loadMore, onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationInboxScreen(
    state: NotificationInboxUiState,
    onNotification: (AppNotification) -> Unit,
    onReadAll: () -> Unit,
    onRetry: () -> Unit,
    onLoadMore: () -> Unit,
    onBack: (() -> Unit)? = null,
) = BazaarillaTheme(enabled = onBack != null) {
    val readAll: @Composable () -> Unit = {
        if (state.unreadCount > 0) TextButton(onClick = onReadAll,
            modifier = Modifier.heightIn(min = BazaarillaDesign.touchTarget)) { Text("Mark all read") }
    }
    val content: @Composable (PaddingValues) -> Unit = { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "permission") { NotificationPermissionCard(bazaarilla = onBack != null) }
            when {
                state.loading -> item(key = "loading") {
                    Box(Modifier.fillParentMaxHeight(0.5f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                state.error != null && state.notifications.isEmpty() -> item(key = "error") {
                    Column(Modifier.fillParentMaxHeight(0.5f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(state.error, color = MaterialTheme.colorScheme.error)
                        Button(onClick = onRetry, modifier = Modifier.padding(top = 12.dp)) { Text("Try again") }
                    }
                }
                state.notifications.isEmpty() -> item(key = "empty") {
                    Box(Modifier.fillParentMaxHeight(0.5f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text(stringResource(R.string.no_updates_yet), style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                else -> {
                    items(state.notifications, key = AppNotification::id) { notification ->
                        NotificationRow(notification, expandText = onBack != null) { onNotification(notification) }
                    }
                    if (!state.lastPage) item(key = "load-more") {
                        TextButton(onClick = onLoadMore, enabled = !state.loadingMore, modifier = Modifier.fillMaxWidth()) {
                            Text(if (state.loadingMore) "Loading…" else "Load more")
                        }
                    }
                }
            }
        }
    }
    if (onBack != null) {
        Column(Modifier.fillMaxSize()) {
            BazaarillaScreenHeader(
                title = stringResource(R.string.updates_title),
                navigation = { BazaarillaBackAction("Back", onBack) },
                reflowTitle = true, titleReflowWidth = 320.dp, windowInsets = WindowInsets(0),
                actions = { readAll() },
            )
            Box(Modifier.weight(1f)) { content(PaddingValues(0.dp)) }
        }
    } else {
        Scaffold(topBar = {
            TopAppBar(title = { Text(stringResource(R.string.updates_title)) }, actions = { readAll() })
        }, content = content)
    }
}

@Composable
private fun NotificationRow(
    notification: AppNotification,
    expandText: Boolean,
    onClick: () -> Unit,
) {
    val title = notification.type.displayTitle()
    val visual = notification.type.visual()
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (notification.read) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            },
        ),
    ) {
        ListItem(
            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
            leadingContent = {
                CustomerLeadingIcon(
                    imageVector = visual,
                    contentDescription = title,
                )
            },
            headlineContent = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (notification.read) FontWeight.Medium else FontWeight.Bold,
                    maxLines = if (expandText) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = notification.body,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = if (expandText) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatUpdateTime(notification.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!notification.read) {
                        Box(
                            Modifier
                                .padding(end = 6.dp)
                                .size(8.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                .semantics { contentDescription = "Unread" },
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open update",
                    )
                }
            },
        )
    }
}

private fun NotificationType.visual(): ImageVector = when (this) {
    NotificationType.CUSTOMER_RIDER_ASSIGNED,
    NotificationType.CUSTOMER_ORDER_PICKED_UP,
    NotificationType.CUSTOMER_ORDER_OUT_FOR_DELIVERY,
    NotificationType.CUSTOMER_ORDER_SHIPPED -> Icons.AutoMirrored.Filled.Send

    NotificationType.CUSTOMER_PAYMENT_SUCCESS,
    NotificationType.CUSTOMER_COD_COLLECTED -> Icons.Filled.CheckCircle

    NotificationType.CUSTOMER_PAYMENT_FAILED -> Icons.Filled.Warning

    NotificationType.CUSTOMER_REFUND_PROCESSED,
    NotificationType.CUSTOMER_PARTIAL_REFUND_INITIATED,
    NotificationType.CUSTOMER_PARTIAL_REFUND_COMPLETED,
    NotificationType.CUSTOMER_PARTIAL_REFUND_FAILED -> Icons.Filled.Refresh

    NotificationType.CUSTOMER_ISSUE_SUBMITTED,
    NotificationType.CUSTOMER_ISSUE_UNDER_REVIEW,
    NotificationType.CUSTOMER_ISSUE_RESOLVED,
    NotificationType.CUSTOMER_ISSUE_REJECTED -> Icons.Filled.Person

    NotificationType.SELLER_APPLICATION_SUBMITTED,
    NotificationType.SELLER_APPLICATION_UNDER_REVIEW,
    NotificationType.SELLER_APPLICATION_APPROVED,
    NotificationType.SELLER_APPLICATION_REJECTED -> Icons.Filled.Home

    NotificationType.UNKNOWN -> Icons.Filled.Info
    else -> Icons.AutoMirrored.Filled.List
}

internal fun formatUpdateTime(
    value: String,
    now: Instant = Instant.now(),
    zoneId: ZoneId = ZoneId.systemDefault(),
): String {
    val created = parseNotificationInstant(value, zoneId) ?: return "Recently"
    val elapsed = Duration.between(created, now)
    if (!elapsed.isNegative) {
        return when {
            elapsed.toMinutes() < 1 -> "Just now"
            elapsed.toHours() < 1 -> "${elapsed.toMinutes()} min ago"
            elapsed.toDays() < 1 -> "${elapsed.toHours()} hr ago"
            elapsed.toDays() < 7 -> "${elapsed.toDays()} d ago"
            else -> DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
                .withZone(zoneId)
                .format(created)
        }
    }
    return DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()).withZone(zoneId).format(created)
}

private fun parseNotificationInstant(value: String, zoneId: ZoneId): Instant? =
    runCatching { Instant.parse(value) }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
        ?: runCatching { LocalDateTime.parse(value).atZone(zoneId).toInstant() }.getOrNull()

@Composable
private fun NotificationPermissionCard(bazaarilla: Boolean) {
    if (Build.VERSION.SDK_INT < 33) return
    val context = LocalContext.current
    // The permission card now scrolls with the inbox. Keep the existing prompt
    // result when the lazy item leaves and re-enters the visible viewport.
    var requested by rememberSaveable { mutableStateOf(false) }
    var granted by rememberSaveable {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it; requested = true
    }
    if (shouldOfferNotificationPermission(Build.VERSION.SDK_INT, granted, requested)) {
        Card(Modifier.fillMaxWidth().padding(bottom = 12.dp),
            colors = if (bazaarilla) CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                else CardDefaults.cardColors()) {
            Column(Modifier.padding(16.dp)) {
                Text("Get order updates", style = MaterialTheme.typography.titleMedium)
                Text("Enable notifications for delivery and payment status changes.")
                Button(onClick = { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Enable") }
            }
        }
    }
}
