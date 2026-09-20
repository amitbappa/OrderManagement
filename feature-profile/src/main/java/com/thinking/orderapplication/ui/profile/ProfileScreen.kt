package com.thinking.orderapplication.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.common.ErrorContent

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
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileScreen(state, onBack, onAddresses, onOrders, onWishlist, onLogout,
        onRetry = { viewModel.loadProfile() }, onRefresh = { viewModel.loadProfile(true) },
        onEdit = viewModel::startEditing, onCancel = viewModel::cancelEditing,
        onName = viewModel::updateName, onEmail = viewModel::updateEmail,
        onPhone = viewModel::updatePhone, onSave = viewModel::saveProfile,
        onDeleteAccount = viewModel::beginAccountDeletion, onBecomeSeller = onBecomeSeller,
        showTopLevelBack = showTopLevelBack, showOrderHistory = showOrderHistory)
    if (state.deletionState == AccountDeletionUiState.Confirming ||
        state.deletionState == AccountDeletionUiState.Submitting
    ) {
        DeleteAccountDialog(
            submitting = state.deletionState == AccountDeletionUiState.Submitting,
            error = state.deletionError,
            onDismiss = viewModel::cancelAccountDeletion,
            onConfirm = viewModel::deleteAccount,
        )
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
) {
    Scaffold(topBar = { TopAppBar(
        title = { Text("Profile") },
        navigationIcon = {
            if (showTopLevelBack) TextButton(onClick = onBack) { Text("Back") }
        },
        actions = { TextButton(onClick = onRefresh) { Text("Refresh") } },
    ) }) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.profile == null -> Column(Modifier.fillMaxSize().padding(padding).padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { ErrorContent(state.errorMessage ?: "Profile unavailable."); Button(onClick = onRetry) { Text("Retry") } }
            else -> Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.successMessage?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
                state.errorMessage?.let { ErrorContent(it) }
                if (state.isEditing) {
                    OutlinedTextField(state.name, onName, label = { Text("Name") }, modifier = Modifier.fillMaxWidth()); state.nameError?.let { ErrorContent(it) }
                    OutlinedTextField(state.email, onEmail, label = { Text("Email") }, modifier = Modifier.fillMaxWidth()); state.emailError?.let { ErrorContent(it) }
                    OutlinedTextField(state.phone, onPhone, label = { Text("Phone") }, modifier = Modifier.fillMaxWidth()); state.phoneError?.let { ErrorContent(it) }
                    Button(onClick = onSave, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) { Text(if (state.isSaving) "Saving…" else "Save profile") }
                    TextButton(onClick = onCancel, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
                } else {
                    Text(state.profile.name, style = MaterialTheme.typography.headlineMedium)
                    Text("Email: ${state.profile.email}"); Text("Phone: ${state.profile.phone}"); Text("Role: ${state.profile.role}"); Text("User ID: ${state.profile.id}")
                    state.profile.createdAt?.let { Text("Created: $it") }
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
    }
}

@Composable
private fun DeleteAccountDialog(
    submitting: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!submitting) { password = ""; onDismiss() } },
        title = { Text("Delete FoodNest account?") },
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
