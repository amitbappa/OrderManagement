package com.thinking.orderapplication.ui.address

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
fun AddressEditorRoute(onBack: () -> Unit, onSaved: () -> Unit, viewModel: AddressEditorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedAddress?.id) { if (state.savedAddress != null) onSaved() }
    AddressEditorScreen(state, onBack, viewModel::update, viewModel::setType, viewModel::setDefault, viewModel::save)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressEditorScreen(state: AddressEditorUiState, onBack: () -> Unit, onField: (String, String) -> Unit, onType: (String) -> Unit, onDefault: (Boolean) -> Unit, onSave: () -> Unit) {
    Scaffold(topBar = { TopAppBar(title = { Text(if (state.addressId == null) "Add address" else "Edit address") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }) { padding ->
        if (state.isLoading) Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() } else Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.errorMessage?.let { ErrorContent(it) }; state.validationError?.let { ErrorContent(it) }
            Field("Full name", state.fullName) { onField("fullName", it) }; Field("Phone", state.phone) { onField("phone", it) }; Field("Address line 1", state.addressLine1) { onField("line1", it) }; Field("Address line 2 (optional)", state.addressLine2) { onField("line2", it) }; Field("City", state.city) { onField("city", it) }; Field("State", state.state) { onField("state", it) }; Field("Postal code", state.postalCode) { onField("postal", it) }; Field("Country", state.country) { onField("country", it) }
            Text("Address type"); Row { AddressEditorViewModel.TYPES.forEach { type -> TextButton(onClick = { onType(type) }) { Text(if (state.type == type) "✓ $type" else type) } } }
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(state.defaultAddress, onDefault); Text("Make default") }
            Button(onClick = onSave, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) { Text(if (state.isSaving) "Saving…" else "Save address") }
        }
    }
}

@Composable private fun Field(label: String, value: String, change: (String) -> Unit) { OutlinedTextField(value, change, label = { Text(label) }, modifier = Modifier.fillMaxWidth()) }
