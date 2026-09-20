package com.thinking.orderapplication.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.repository.CartRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class CartBadgeViewModel @Inject constructor(
    private val repository: CartRepository,
) : ViewModel() {
    val itemCount: StateFlow<Int> = repository.totalItemCount
    val preferredChannel: StateFlow<OrderChannel?> = combine(
        repository.cart(OrderChannel.FOOD),
        repository.cart(OrderChannel.MARKET),
    ) { food, market ->
        val foodCount = food?.items.orEmpty().sumOf { it.quantity }
        val marketCount = market?.items.orEmpty().sumOf { it.quantity }
        when {
            foodCount == 0 && marketCount == 0 -> null
            marketCount > foodCount -> OrderChannel.MARKET
            else -> OrderChannel.FOOD
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun refresh() {
        viewModelScope.launch {
            repository.getCart(OrderChannel.FOOD)
            repository.getCart(OrderChannel.MARKET)
        }
    }
}
