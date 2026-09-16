package com.thinking.orderapplication.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.domain.repository.CartRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class CartBadgeViewModel @Inject constructor(
    private val repository: CartRepository,
) : ViewModel() {
    val itemCount: StateFlow<Int> = repository.totalItemCount

    fun refresh() {
        viewModelScope.launch {
            repository.getCart(OrderChannel.FOOD)
            repository.getCart(OrderChannel.MARKET)
        }
    }
}
