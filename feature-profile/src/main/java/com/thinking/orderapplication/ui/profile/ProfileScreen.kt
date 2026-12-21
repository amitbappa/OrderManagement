package com.thinking.orderapplication.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.model.UserProfile
import com.thinking.orderapplication.ui.common.BazaarillaBackAction
import com.thinking.orderapplication.ui.common.BazaarillaScreenHeader
import com.thinking.orderapplication.ui.common.BazaarillaUpdatesAction
import com.thinking.orderapplication.ui.theme.BazaarillaDesign
import com.thinking.orderapplication.ui.theme.BazaarillaTheme
import com.thinking.orderapplication.ui.common.CustomerActionRow
import com.thinking.orderapplication.ui.common.CustomerLeadingIcon
import com.thinking.orderapplication.ui.common.CustomerSectionHeader
import com.thinking.orderapplication.ui.common.ErrorContent
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ProfileRoute(
    onBack: () -> Unit,
    onAddresses: () -> Unit,
    onOrders: () -> Unit,
    onWishlist: () -> Unit,
    onLogout: () -> Unit,
    onBecomeSeller: (() -> Unit)? = null,
    showTopLevelBack: Boolean = true,
    showOrderHistory: Boolean = true,
    customerRootStyle: Boolean = false,
    onUpdates: (() -> Unit)? = null,
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileScreen(state, onBack, onAddresses, onOrders, onWishlist, onLogout,
        onRetry = { viewModel.loadProfile() }, onRefresh = { viewModel.loadProfile(true) },
        onEdit = viewModel::startEditing, onCancel = viewModel::cancelEditing,
        onName = viewModel::updateName, onEmail = viewModel::updateEmail,
        onPhone = viewModel::updatePhone, onSave = viewModel::saveProfile,
        onDeleteAccount = viewModel::beginAccountDeletion, onBecomeSeller = onBecomeSeller,
        showTopLevelBack = showTopLevelBack, showOrderHistory = showOrderHistory,
        customerRootStyle = customerRootStyle, onUpdates = onUpdates)
    if (state.deletionState == AccountDeletionUiState.Confirming ||
        state.deletionState == AccountDeletionUiState.Submitting
    ) {
        BazaarillaTheme(enabled = customerRootStyle) { DeleteAccountDialog(
            combinedCustomer = customerRootStyle,
            submitting = state.deletionState == AccountDeletionUiState.Submitting,
            error = state.deletionError,
            onDismiss = viewModel::cancelAccountDeletion,
            onConfirm = viewModel::deleteAccount,
        ) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    state: ProfileUiState,
    onBack: () -> Unit,
    onAddresses: () -> Unit,
    onOrders: () -> Unit,
    onWishlist: () -> Unit,
    onLogout: () -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
    onName: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPhone: (String) -> Unit,
    onSave: () -> Unit,
    onDeleteAccount: () -> Unit = {},
    onBecomeSeller: (() -> Unit)? = null,
    showTopLevelBack: Boolean = true,
    showOrderHistory: Boolean = true,
    customerRootStyle: Boolean = false,
    onUpdates: (() -> Unit)? = null,
) = BazaarillaTheme(enabled = customerRootStyle) {
    val content: @Composable (PaddingValues) -> Unit = { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.profile == null -> Column(Modifier.fillMaxSize().padding(padding)
                .then(if (customerRootStyle) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { ErrorContent(state.errorMessage ?: "Profile unavailable."); Button(onClick = onRetry) { Text("Retry") } }
            else -> if (customerRootStyle) {
                CustomerProfileContent(
                    state = state,
                    profile = state.profile,
                    onAddresses = onAddresses,
                    onWishlist = onWishlist,
                    onLogout = onLogout,
                    onEdit = onEdit,
                    onCancel = onCancel,
                    onName = onName,
                    onEmail = onEmail,
                    onPhone = onPhone,
                    onSave = onSave,
                    onDeleteAccount = onDeleteAccount,
                    onBecomeSeller = onBecomeSeller,
                    modifier = Modifier.padding(padding),
                )
            } else {
                LegacyProfileContent(
                    state = state,
                    profile = state.profile,
                    onAddresses = onAddresses,
                    onOrders = onOrders,
                    onWishlist = onWishlist,
                    onLogout = onLogout,
                    onEdit = onEdit,
                    onCancel = onCancel,
                    onName = onName,
                    onEmail = onEmail,
                    onPhone = onPhone,
                    onSave = onSave,
                    onDeleteAccount = onDeleteAccount,
                    onBecomeSeller = onBecomeSeller,
                    showOrderHistory = showOrderHistory,
                    modifier = Modifier.padding(padding),
                )
            }
        }
    }
    if (customerRootStyle) {
        Column(Modifier.fillMaxSize()) {
            BazaarillaScreenHeader(
                title = "Profile", reflowTitle = true, titleReflowWidth = 200.dp,
                windowInsets = WindowInsets(0),
                navigation = { if (showTopLevelBack) BazaarillaBackAction("Back", onBack) },
                actions = {
                    IconButton(onClick = onRefresh, modifier = Modifier.size(BazaarillaDesign.touchTarget)) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh profile", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    onUpdates?.let { BazaarillaUpdatesAction(it) }
                },
            )
            Box(Modifier.weight(1f)) { content(PaddingValues(0.dp)) }
        }
    } else {
        Scaffold(topBar = { TopAppBar(
            title = { Text("Profile") },
            navigationIcon = { if (showTopLevelBack) TextButton(onClick = onBack) { Text("Back") } },
            actions = { TextButton(onClick = onRefresh) { Text("Refresh") } },
        ) }, content = content)
    }
}

@Composable
private fun CustomerProfileContent(
    state: ProfileUiState,
    profile: UserProfile,
    onAddresses: () -> Unit,
    onWishlist: () -> Unit,
    onLogout: () -> Unit,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
    onName: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPhone: (String) -> Unit,
    onSave: () -> Unit,
    onDeleteAccount: () -> Unit,
    onBecomeSeller: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        state.successMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        state.errorMessage?.let { ErrorContent(it) }
        if (state.isEditing) {
            ProfileEditor(state, onName, onEmail, onPhone, onSave, onCancel)
            return@Column
        }
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CustomerLeadingIcon(
                    imageVector = Icons.Filled.AccountCircle,
                    contentDescription = "Profile",
                    containerSize = 56.dp,
                    iconSize = 30.dp,
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(profile.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        profile.email,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    formatMemberSince(profile.createdAt)?.let { joined ->
                        Text(
                            joined,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        CustomerSectionHeader("Account", Modifier.padding(top = 4.dp))
        CustomerActionRow(
            title = "Edit profile",
            supportingText = "Name, email and phone",
            icon = Icons.Filled.Edit,
            iconContentDescription = null,
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface,
        )
        CustomerActionRow(
            title = "Addresses",
            supportingText = "Saved delivery locations",
            icon = Icons.Filled.LocationOn,
            iconContentDescription = null,
            onClick = onAddresses,
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface,
        )
        CustomerActionRow(
            title = "Wishlist",
            supportingText = "Saved products",
            icon = Icons.Filled.FavoriteBorder,
            iconContentDescription = null,
            onClick = onWishlist,
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface,
        )
        onBecomeSeller?.let { action ->
            CustomerActionRow(
                title = "Become a seller",
                supportingText = "Apply to sell on Bazaarilla",
                icon = Icons.Filled.Home,
                iconContentDescription = null,
                onClick = action,
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface,
            )
        }
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        CustomerSectionHeader("Session")
        CustomerActionRow(
            title = "Logout",
            icon = Icons.AutoMirrored.Filled.ExitToApp,
            iconContentDescription = null,
            onClick = onLogout,
            showChevron = false,
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface,
        )
        CustomerActionRow(
            title = "Delete account",
            supportingText = "Permanently remove this account",
            icon = Icons.Filled.Delete,
            iconContentDescription = null,
            onClick = onDeleteAccount,
            showChevron = false,
            contentColor = MaterialTheme.colorScheme.error,
            iconTint = MaterialTheme.colorScheme.error,
            iconContainerColor = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }
}

@Composable
private fun LegacyProfileContent(
    state: ProfileUiState,
    profile: UserProfile,
    onAddresses: () -> Unit,
    onOrders: () -> Unit,
    onWishlist: () -> Unit,
    onLogout: () -> Unit,
    onEdit: () -> Unit,
    onCancel: () -> Unit,
    onName: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPhone: (String) -> Unit,
    onSave: () -> Unit,
    onDeleteAccount: () -> Unit,
    onBecomeSeller: (() -> Unit)?,
    showOrderHistory: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.successMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
        state.errorMessage?.let { ErrorContent(it) }
        if (state.isEditing) {
            ProfileEditor(state, onName, onEmail, onPhone, onSave, onCancel)
        } else {
            Text(profile.name, style = MaterialTheme.typography.headlineMedium)
            Text("Email: ${profile.email}"); Text("Phone: ${profile.phone}"); Text("Role: ${profile.role}"); Text("User ID: ${profile.id}")
            profile.createdAt?.let { Text("Created: $it") }
            Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) { Text("Edit profile") }
        }
        HorizontalDivider()
        Button(onClick = onAddresses, modifier = Modifier.fillMaxWidth()) { Text("Manage addresses") }
        if (showOrderHistory) Button(onClick = onOrders, modifier = Modifier.fillMaxWidth()) { Text("Order history") }
        Button(onClick = onWishlist, modifier = Modifier.fillMaxWidth()) { Text("Wishlist") }
        onBecomeSeller?.let { action -> Button(onClick = action, modifier = Modifier.fillMaxWidth()) { Text("Become a seller") } }
        TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Logout") }
        TextButton(
            onClick = onDeleteAccount,
            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Delete account") }
    }
}

@Composable
private fun ProfileEditor(
    state: ProfileUiState,
    onName: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPhone: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    OutlinedTextField(state.name, onName, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
    state.nameError?.let { ErrorContent(it) }
    OutlinedTextField(state.email, onEmail, label = { Text("Email") }, modifier = Modifier.fillMaxWidth())
    state.emailError?.let { ErrorContent(it) }
    OutlinedTextField(state.phone, onPhone, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth())
    state.phoneError?.let { ErrorContent(it) }
    Button(onClick = onSave, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
        Text(if (state.isSaving) "Saving…" else "Save profile")
    }
    TextButton(onClick = onCancel, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) {
        Text("Cancel")
    }
}

internal fun formatMemberSince(value: String?): String? {
    if (value.isNullOrBlank()) return null
    val match = DATE_PREFIX.matchEntire(value.take(7)) ?: return null
    val year = match.groupValues[1].toIntOrNull() ?: return null
    val month = match.groupValues[2].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    val monthLabel = Month.of(month).getDisplayName(TextStyle.SHORT, Locale.getDefault())
    return "Member since $monthLabel $year"
}

private val DATE_PREFIX = Regex("(\\d{4})-(\\d{2})")

@Composable
private fun DeleteAccountDialog(
    combinedCustomer: Boolean,
    submitting: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!submitting) { password = ""; onDismiss() } },
        title = { Text(if (combinedCustomer) "Delete Bazaarilla account?" else "Delete FoodNest account?") },
        containerColor = if (combinedCustomer) MaterialTheme.colorScheme.surface else AlertDialogDefaults.containerColor,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("This deletes your shared Food and Market login. Carts, wishlist, addresses, and reviews will be removed. Some detached transaction records may be retained for order, business, or legal obligations. Your previous account cannot be restored.")
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Current password") },
                    enabled = !submitting,
                    singleLine = true,
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                )
                error?.let { ErrorContent(it) }
            }
        },
        confirmButton = {
            Button(
                onClick = { val submitted = password; password = ""; onConfirm(submitted) },
                enabled = !submitting,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) { Text(if (submitting) "Deleting…" else "Permanently delete") }
        },
        dismissButton = { TextButton(onClick = { password = ""; onDismiss() }, enabled = !submitting) { Text("Cancel") } },
    )
}
