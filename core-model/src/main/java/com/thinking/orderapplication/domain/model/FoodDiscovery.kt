package com.thinking.orderapplication.domain.model

import java.math.BigDecimal

enum class DiscoveryResultKind { DISHES, RESTAURANTS }
data class DiscoveryCategory(val key: String, val label: String, val labelLocale: String,
    val kind: String, val defaultResultKind: DiscoveryResultKind,
    val supportedResultKinds: List<DiscoveryResultKind>, val dishScope: String)
data class DiscoveryMetadata(val taxonomyRevision: Long, val categories: List<DiscoveryCategory>)
// Summaries are presentation only; Product Details reloads the full product before ordering.
data class DiscoveryDish(val product: Product, val amount: BigDecimal, val currency: String,
    val priceKind: String, val merchantMessage: String, val storeStatus: String,
    val browseOnly: Boolean, val hasOrderableVariant: Boolean, val activeVariantCount: Int)
data class DiscoveryRestaurant(val store: Store, val availabilityStatus: String)
data class DiscoveryPage(val taxonomyRevision: Long, val dishes: List<DiscoveryDish> = emptyList(),
    val restaurants: List<DiscoveryRestaurant> = emptyList(), val partial: Boolean,
    val warningCodes: List<String>, val hasNext: Boolean, val nextCursor: String?)
