package com.thinking.orderapplication.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.domain.channel.ActiveOrderChannel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class CustomerNavigationViewModel @Inject constructor(
    activeOrderChannel: ActiveOrderChannel,
    private val coordinator: ChannelSelectionCoordinator,
) : ViewModel() {
    val activeChannel = activeOrderChannel.channel
    val restorationComplete = activeOrderChannel.restorationComplete
    val navigationCommands = coordinator.navigationCommands

    fun select(channel: com.thinking.orderapplication.config.OrderChannel) {
        viewModelScope.launch { coordinator.select(channel) }
    }

    fun activateCommerceChannel(
        channel: com.thinking.orderapplication.config.OrderChannel,
        navigate: () -> Unit,
    ) {
        viewModelScope.launch {
            coordinator.activateForCommerce(channel)
            navigate()
        }
    }
}
