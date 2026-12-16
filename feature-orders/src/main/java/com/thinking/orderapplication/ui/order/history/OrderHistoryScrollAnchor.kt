package com.thinking.orderapplication.ui.order.history

import androidx.compose.foundation.lazy.LazyListState
import com.thinking.orderapplication.domain.model.OrderSummary

internal data class OrderHistoryScrollAnchor(
    val orderId: Long,
    val index: Int,
    val offset: Int,
    val width: Int,
    val fontScale: Float,
    val loadedPages: Int,
) {
    fun target(orders: List<OrderSummary>, width: Int, fontScale: Float): Pair<Int, Int>? {
        if (orders.isEmpty()) return null
        val indexById = orders.indexOfFirst { it.id == orderId }
        if (indexById < 0) return index.coerceAtMost(orders.lastIndex) to 0
        val restoredOffset = offset.takeIf { width == this.width && fontScale == this.fontScale } ?: 0
        return indexById to restoredOffset
    }

    fun save() = longArrayOf(
        orderId, index.toLong(), offset.toLong(), width.toLong(),
        fontScale.toBits().toLong(), loadedPages.toLong(),
    )

    companion object {
        fun restore(saved: LongArray?): OrderHistoryScrollAnchor? {
            if (saved == null || saved.size != 6) return null
            return OrderHistoryScrollAnchor(
                saved[0], saved[1].toInt(), saved[2].toInt(), saved[3].toInt(),
                Float.fromBits(saved[4].toInt()), saved[5].toInt(),
            )
        }
    }
}

internal fun LazyListState.historyAnchor(
    state: OrderHistoryUiState,
    fontScale: Float,
): OrderHistoryScrollAnchor? {
    val layout = layoutInfo
    val item = layout.visibleItemsInfo.firstOrNull {
        it.index >= firstVisibleItemIndex && it.key is Long
    } ?: return null
    val orderId = item.key as Long
    val index = state.orders.indexOfFirst { it.id == orderId }
    if (index < 0 || layout.viewportSize.width == 0) return null
    return OrderHistoryScrollAnchor(
        orderId, index, (-item.offset).coerceAtLeast(0), layout.viewportSize.width, fontScale, state.nextPage,
    )
}
