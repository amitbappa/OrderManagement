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
    viewModel: ProfileViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ProfileScreen(state, onBack, onAddresses, onOrders, onWishlist, onLogout,
        onRetry = { viewModel.loadProfile() }, onRefresh = { viewModel.loadProfile(true) },
        onEdit = viewModel::startEditing, onCancel = viewModel::cancelEditing,
        onName = viewModel::updateName, onEmail = viewModel::updateEmail,
        onPhone = viewModel::updatePhone, onSave = viewModel::saveProfile)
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
) {
    Scaffold(topBar = { TopAppBar(title = { Text("Profile") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }, actions = { TextButton(onClick = onRefresh) { Text("Refresh") } }) }) { padding ->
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
                Button(onClick = onOrders, modifier = Modifier.fillMaxWidth()) { Text("Order history") }
                Button(onClick = onWishlist, modifier = Modifier.fillMaxWidth()) { Text("Wishlist") }
                TextButton(onClick = onLogout, modifier = Modifier.fillMaxWidth()) { Text("Logout") }
            }
        }
    }
}
