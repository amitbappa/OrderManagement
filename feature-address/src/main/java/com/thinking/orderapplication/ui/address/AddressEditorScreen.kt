package com.thinking.orderapplication.ui.address

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationListener
import android.location.LocationManager
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thinking.orderapplication.ui.common.ErrorContent

@Composable
fun AddressEditorRoute(onBack: () -> Unit, onSaved: (Long) -> Unit, viewModel: AddressEditorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            captureLocation(context, viewModel)
        } else {
            viewModel.locationUnavailable("Precise location permission was denied. You can save the address, but precise Rider arrival verification may require coordinates.")
        }
    }
    LaunchedEffect(state.savedAddress?.id) { state.savedAddress?.id?.let(onSaved) }
    AddressEditorScreen(state, onBack, viewModel::update, viewModel::setType, viewModel::setDefault, viewModel::save) {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            captureLocation(context, viewModel)
        } else {
            permission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
        }
    }
}

private fun captureLocation(context: Context, viewModel: AddressEditorViewModel) {
    if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
        viewModel.locationUnavailable("Location permission is needed to add a precise delivery location.")
        return
    }
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
        viewModel.locationUnavailable("Turn on device location, then try again. Your address text can still be saved.")
        return
    }
    val handler = Handler(Looper.getMainLooper())
    var completed = false
    val listener = object : LocationListener {
        override fun onLocationChanged(location: android.location.Location) {
            if (completed) return
            completed = true
            manager.removeUpdates(this)
            if (location.accuracy <= 100f && location.latitude in -90.0..90.0 && location.longitude in -180.0..180.0) {
                viewModel.setLocation(location.latitude, location.longitude)
            } else {
                viewModel.locationUnavailable("Location accuracy is too low. Move to an open area and try again.")
            }
        }
    }
    try {
        manager.requestSingleUpdate(LocationManager.GPS_PROVIDER, listener, Looper.getMainLooper())
        handler.postDelayed({
            if (!completed) {
                completed = true
                manager.removeUpdates(listener)
                viewModel.locationUnavailable("Location timed out. Try again, or save the address text without coordinates.")
            }
        }, 20_000)
    } catch (_: SecurityException) {
        viewModel.locationUnavailable("Location permission is needed to add a precise delivery location.")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressEditorScreen(state: AddressEditorUiState, onBack: () -> Unit, onField: (String, String) -> Unit, onType: (String) -> Unit, onDefault: (Boolean) -> Unit, onSave: () -> Unit, onUseCurrentLocation: () -> Unit = {}) {
    Scaffold(topBar = { TopAppBar(title = { Text(if (state.addressId == null) "Add address" else "Edit address") }, navigationIcon = { TextButton(onClick = onBack) { Text("Back") } }) }) { padding ->
        if (state.isLoading) Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() } else Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            state.errorMessage?.let { ErrorContent(it) }; state.validationError?.let { ErrorContent(it) }
            Field("Full name", state.fullName) { onField("fullName", it) }; Field("Phone", state.phone) { onField("phone", it) }; Field("Address line 1", state.addressLine1) { onField("line1", it) }; Field("Address line 2 (optional)", state.addressLine2) { onField("line2", it) }; Field("City", state.city) { onField("city", it) }; Field("State", state.state) { onField("state", it) }; Field("Postal code", state.postalCode) { onField("postal", it) }; Field("Country", state.country) { onField("country", it) }
            Text("Address type"); Row { AddressEditorViewModel.TYPES.forEach { type -> TextButton(onClick = { onType(type) }) { Text(if (state.type == type) "✓ $type" else type) } } }
            Text("Location")
            Text(if (state.latitude != null && state.longitude != null) "✓ Precise delivery location added" else "Precise location not added")
            Text("Used to help your delivery partner find your delivery location.")
            state.locationMessage?.let { Text(it) }
            OutlinedButton(onClick = onUseCurrentLocation) { Text("Use current location") }
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(state.defaultAddress, onDefault); Text("Make default") }
            Button(onClick = onSave, enabled = !state.isSaving, modifier = Modifier.fillMaxWidth()) { Text(if (state.isSaving) "Saving…" else "Save address") }
        }
    }
}

@Composable private fun Field(label: String, value: String, change: (String) -> Unit) { OutlinedTextField(value, change, label = { Text(label) }, modifier = Modifier.fillMaxWidth()) }
