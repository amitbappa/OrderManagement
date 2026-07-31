package com.thinking.orderapplication.ui.address

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.domain.model.Address
import com.thinking.orderapplication.ui.common.ErrorContent

@Composable
fun AddressManagementRoute(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    viewModel: AddressListViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    AddressManagementScreen(state, onBack, onAdd, onEdit,
        onRetry = { viewModel.loadAddresses() }, onRefresh = { viewModel.loadAddresses(true) },
        onDelete = viewModel::requestDelete, onSetDefault = viewModel::setDefault,
        onDismissDelete = viewModel::dismissDelete, onConfirmDelete = viewModel::confirmDelete)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressManagementScreen(
    state: AddressListUiState,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: (Address) -> Unit,
    onSetDefault: (Long) -> Unit,
    onDismissDelete: () -> Unit,
    onConfirmDelete: () -> Unit,
) {
    Scaffold(topBar = { TopAppBar(title = { Text("Addresses") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }, actions = { TextButton(onClick = onRefresh) { Text("Refresh") } }) }, floatingActionButton = { FloatingActionButton(onClick = onAdd) { Text("Add") } }) { padding ->
        when {
            state.isLoading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state.errorMessage != null && state.addresses.isEmpty() -> Column(Modifier.fillMaxSize().padding(padding), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { ErrorContent(state.errorMessage); Button(onClick = onRetry) { Text("Retry") } }
            state.addresses.isEmpty() -> Column(Modifier.fillMaxSize().padding(padding), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { Text("No saved addresses."); Button(onClick = onAdd, modifier = Modifier.padding(top = 12.dp)) { Text("Add address") } }
            else -> LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                state.errorMessage?.let { item { ErrorContent(it) } }
                items(state.addresses, key = { it.id }) { address -> AddressCard(address, state.deletingAddressId == address.id, state.settingDefaultId == address.id, { onEdit(address.id) }, { onDelete(address) }, { onSetDefault(address.id) }) }
            }
        }
    }
    state.pendingDelete?.let { AlertDialog(onDismissRequest = onDismissDelete, title = { Text("Delete address?") }, text = { Text("The backend will choose a replacement default when necessary.") }, confirmButton = { TextButton(onClick = onConfirmDelete) { Text("Delete") } }, dismissButton = { TextButton(onClick = onDismissDelete) { Text("Cancel") } }) }
}

@Composable
private fun AddressCard(address: Address, deleting: Boolean, settingDefault: Boolean, onEdit: () -> Unit, onDelete: () -> Unit, onDefault: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onEdit)) { Column(Modifier.padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(address.fullName, style = MaterialTheme.typography.titleMedium); Text(address.type) }
        if (address.isDefault) Text("Default", color = MaterialTheme.colorScheme.primary)
        Text(address.phone); Text(address.addressLine1); address.addressLine2?.let { Text(it) }; Text("${address.city}, ${address.state} ${address.postalCode}"); Text(address.country)
        Row { TextButton(onClick = onEdit) { Text("Edit") }; if (!address.isDefault) TextButton(onClick = onDefault, enabled = !settingDefault) { Text(if (settingDefault) "Setting…" else "Set default") }; TextButton(onClick = onDelete, enabled = !deleting) { Text(if (deleting) "Deleting…" else "Delete") } }
    } }
}
