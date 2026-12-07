package com.thinking.orderapplication.domain.model

import com.thinking.orderapplication.config.OrderChannel
import java.math.BigDecimal

enum class OrderStatus { CREATED, CONFIRMED, SHIPPED, DELIVERED, CANCELLED, UNKNOWN }
enum class OrderType { FOOD_ORDER, MARKET_ORDER, UNKNOWN }

data class OrderAddressSnapshot(
    val fullName: String?, val phone: String?, val addressLine1: String?,
    val addressLine2: String?, val city: String?, val state: String?,
    val postalCode: String?, val country: String?,
    val latitude: Double? = null, val longitude: Double? = null,
)

data class OrderPriceBreakdown(
    val itemTotal: BigDecimal,
    val optionTotal: BigDecimal,
    val deliveryFee: BigDecimal,
    val handlingFee: BigDecimal,
    val tax: BigDecimal,
    val discount: BigDecimal,
    val payableAmount: BigDecimal,
    val discountedMerchandiseSubtotal: BigDecimal = itemTotal.add(optionTotal).subtract(discount),
    val platformFee: BigDecimal = BigDecimal.ZERO,
)

data class AppliedPromotion(
    val code: String,
    val name: String,
    val discountType: String,
    val percentageValue: BigDecimal?,
    val fixedAmount: BigDecimal?,
    val discountAmount: BigDecimal,
    val currency: String,
)

data class SelectedOptionSnapshot(
    val optionId: Long?, val groupName: String?, val optionName: String?,
    val additionalPrice: BigDecimal?,
)

data class Order(
    val id: Long,
    val orderNumber: String,
    val status: String,
    val totalAmount: BigDecimal,
    val createdAt: String?,
    val items: List<OrderItem>,
    val mappedStatus: OrderStatus = OrderStatus.UNKNOWN,
    val orderChannel: OrderChannel = OrderChannel.UNKNOWN,
    val rawOrderChannel: String? = null,
    val orderType: OrderType = OrderType.UNKNOWN,
    val rawOrderType: String? = null,
    val storeId: Long? = null,
    val storeName: String? = null,
    val storeType: StoreType = StoreType.UNKNOWN,
    val rawStoreType: String? = null,
    val shippingAddress: OrderAddressSnapshot? = null,
    val priceBreakdown: OrderPriceBreakdown? = null,
    val deliveryInstructions: String? = null,
    val estimatedPreparationMinutes: Int? = null,
    val storeFulfillmentStatus: StoreFulfillmentStatus = StoreFulfillmentStatus.LEGACY_UNTRACKED,
    val currency: String = "INR",
    val paymentMethod: PaymentMethod? = null,
    val paymentStatus: PaymentStatus? = null,
    val deliveryStatus: RiderDeliveryStatus = RiderDeliveryStatus.UNKNOWN,
    val originalSubtotal: BigDecimal? = null,
    val appliedPromotion: AppliedPromotion? = null,
    val taxName: String = "Tax",
    val taxRate: BigDecimal = BigDecimal.ZERO,
    val receiptNumber: String? = null,
    val deliveryPin: String? = null,
    val deliveryMethod: String? = null,
)

data class OrderItem(
    val productName: String,
    val quantity: Int,
    val price: BigDecimal,
    val productId: Long? = null,
    val variantId: Long? = null,
    val variantName: String? = null,
    val imageUrl: String? = null,
    val quantityValue: BigDecimal? = null,
    val unitType: UnitType = UnitType.UNKNOWN,
    val rawUnitType: String? = null,
    val unitPrice: BigDecimal = price,
    val optionTotal: BigDecimal = BigDecimal.ZERO,
    val lineTotal: BigDecimal = price.multiply(BigDecimal(quantity)),
    val selectedOptions: List<SelectedOptionSnapshot> = emptyList(),
    val id: Long? = null,
)

data class OrderSummary(
    val id: Long,
    val orderNumber: String,
    val status: String,
    val totalAmount: BigDecimal,
    val createdAt: String?,
    val mappedStatus: OrderStatus = OrderStatus.UNKNOWN,
    val orderChannel: OrderChannel = OrderChannel.UNKNOWN,
    val rawOrderChannel: String? = null,
    val orderType: OrderType = OrderType.UNKNOWN,
    val storeName: String? = null,
    val payableAmount: BigDecimal = totalAmount,
    val storeFulfillmentStatus: StoreFulfillmentStatus = StoreFulfillmentStatus.LEGACY_UNTRACKED,
    val currency: String = "INR",
    val paymentMethod: PaymentMethod? = null,
    val paymentStatus: PaymentStatus? = null,
    val deliveryStatus: RiderDeliveryStatus = RiderDeliveryStatus.UNKNOWN,
)

data class OrderPage(
    val orders: List<OrderSummary>,
    val page: Int,
    val totalPages: Int,
    val totalElements: Long,
    val isLast: Boolean,
)

data class CheckoutSupplyTax(
    val merchandiseTax: BigDecimal,
    val lines: List<CheckoutSupplyLine>,
    val platformFeeTax: BigDecimal? = null,
    val deliveryTax: BigDecimal? = null,
)

data class CheckoutSupplyLine(
    val productId: Long,
    val pricingBasis: String,
    val treatment: String,
    val tax: BigDecimal,
)

data class SupplyRefundSummary(
    val confirmedAmount: BigDecimal,
    val refunds: List<CustomerSupplyRefund>,
    val historicalRefundUnderReview: Boolean = false,
)

data class CustomerSupplyRefund(
    val id: String,
    val status: String,
    val gross: BigDecimal,
    val currency: String,
)

data class CheckoutPreview(
    val storeName: String?,
    val storeType: StoreType,
    val items: List<CartItem>,
    val address: OrderAddressSnapshot?,
    val priceBreakdown: OrderPriceBreakdown,
    val estimatedPreparationMinutes: Int?,
    val availablePaymentMethods: List<String>,
    val appliedPromotion: AppliedPromotion? = null,
    val currency: String = "INR",
    val storeAvailability: StoreAvailability? = null,
    val quotedPaymentMethod: String? = null,
    val codAvailabilityReason: String? = null,
    val deliveryOwner: String? = null,
    val deliveryProviderName: String? = null,
    val quoteVersion: String? = null,
    val supplyTax: CheckoutSupplyTax? = null,
)

data class OrderStatusHistoryEntry(
    val status: OrderStatus,
    val rawStatus: String?,
    val createdAt: String?,
)

data class ShipmentTracking(
    val id: Long,
    val orderId: Long,
    val trackingNumber: String?,
    val carrier: String?,
    val shippedAt: String?,
    val deliveredAt: String?,
)
