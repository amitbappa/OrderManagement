package com.thinking.orderapplication.domain.model

import com.thinking.orderapplication.config.OrderChannel
import java.math.BigDecimal

enum class StoreType { MARKET, RESTAURANT, GROCERY, MEAT_SHOP, FISH_MARKET, UNKNOWN }
enum class ProductType { PREPARED_FOOD, VEGETABLE, FRUIT, FISH, MEAT, GROCERY, BEVERAGE, DAIRY, UNKNOWN }
enum class UnitType { PIECE, GRAM, KILOGRAM, MILLILITRE, LITRE, PACKET, BOX, DOZEN, PORTION, UNKNOWN }
enum class StoreAvailabilityReason { AVAILABLE, OUTSIDE_BUSINESS_HOURS, TEMPORARILY_UNAVAILABLE, MANUALLY_CLOSED, SPECIAL_CLOSURE, NOT_ACCEPTING_ORDERS, INVALID_SCHEDULE, UNKNOWN }

data class BusinessHourInterval(
    val openTime: String,
    val closeTime: String,
    val overnight: Boolean,
)

data class StoreAvailability(
    val available: Boolean,
    val reason: StoreAvailabilityReason,
    val timeZone: String,
    val currentLocalDateTime: String?,
    val currentDayHours: List<BusinessHourInterval>,
    val closesAt: String?,
    val nextOpenAt: String?,
    val temporaryUnavailableUntil: String?,
    val customerMessage: String,
)

data class Store(
    val id: Long,
    val code: String,
    val name: String,
    val type: StoreType,
    val rawType: String,
    val description: String?,
    val imageUrl: String?,
    val active: Boolean,
    val acceptingOrders: Boolean,
    val minimumOrderAmount: BigDecimal,
    val deliveryFee: BigDecimal,
    val handlingFee: BigDecimal,
    val estimatedPreparationMinutes: Int,
    val createdAt: String?,
    val updatedAt: String?,
    val orderChannel: OrderChannel = OrderChannel.UNKNOWN,
    val rawOrderChannel: String? = null,
    val currency: String = "INR",
    val timeZone: String = "Asia/Kolkata",
    val availability: StoreAvailability? = null,
)

data class Category(
    val id: Long,
    val storeId: Long,
    val storeName: String,
    val name: String,
    val description: String?,
    val imageUrl: String?,
    val displayOrder: Int,
    val active: Boolean,
    val createdAt: String?,
    val updatedAt: String?,
    val orderChannel: OrderChannel = OrderChannel.UNKNOWN,
    val rawOrderChannel: String? = null,
)

data class ProductVariant(
    val id: Long,
    val productId: Long,
    val name: String,
    val sku: String,
    val quantityValue: BigDecimal,
    val unitType: UnitType,
    val rawUnitType: String,
    val price: BigDecimal,
    val stock: Int,
    val isDefault: Boolean,
    val active: Boolean,
    val available: Boolean,
    val createdAt: String?,
    val updatedAt: String?,
    val currency: String = runCatching { java.util.Currency.getInstance(java.util.Locale.getDefault()).currencyCode }
        .getOrElse { java.util.Currency.getInstance(java.util.Locale("en", "IN")).currencyCode },
) {
    val canOrder: Boolean get() = active && available && stock > 0

    val displayLabel: String
        get() = name.takeIf { it.isNotBlank() && !it.equals("Default", true) }
            ?: "${quantityValue.stripTrailingZeros().toPlainString()} ${unitType.shortLabel}"

    val selectionLabel: String
        get() = buildString {
            append(displayLabel)
            append(" — ").append(currencyCodeSymbol(currency))
            append(price.stripTrailingZeros().toPlainString())
            if (!canOrder) append(" — Out of stock")
        }
}

private fun currencyCodeSymbol(code: String): String = code.trim().uppercase().let { normalized ->
    runCatching { java.util.Currency.getInstance(normalized).getSymbol(java.util.Locale.getDefault()) }
        .getOrElse { java.util.Currency.getInstance(normalized).getSymbol(java.util.Locale("en", "IN")) }
        .takeIf { symbol: String -> symbol.isNotBlank() && symbol != normalized } ?: normalized
}

val StoreType.displayLabel: String get() = when (this) {
    StoreType.MARKET -> "Market"
    StoreType.RESTAURANT -> "Restaurant"
    StoreType.GROCERY -> "Grocery"
    StoreType.MEAT_SHOP -> "Meat shop"
    StoreType.FISH_MARKET -> "Fish market"
    StoreType.UNKNOWN -> "Store"
}

val ProductType.displayLabel: String get() = name.lowercase().replace('_', ' ')
    .replaceFirstChar { it.uppercase() }

val UnitType.shortLabel: String get() = when (this) {
    UnitType.GRAM -> "g"
    UnitType.KILOGRAM -> "kg"
    UnitType.MILLILITRE -> "ml"
    UnitType.LITRE -> "L"
    UnitType.PIECE -> "piece"
    UnitType.PACKET -> "packet"
    UnitType.BOX -> "box"
    UnitType.DOZEN -> "dozen"
    UnitType.PORTION -> "portion"
    UnitType.UNKNOWN -> "unit"
}

data class ProductPage(
    val products: List<Product>,
    val pageNumber: Int,
    val pageSize: Int,
    val totalElements: Long,
    val totalPages: Int,
    val first: Boolean,
    val last: Boolean,
    val empty: Boolean,
)
