package com.thinking.orderapplication.data.remote.dto

// Mirrors Phase 2 DiscoveryDtos.java. A preview is deliberately not a full variants collection.
data class DiscoveryCategoryDto(val key: String, val kind: String, val label: String,
    val labelLocale: String, val defaultResultKind: String, val supportedResultKinds: List<String>, val dishScope: String)
data class DiscoveryMetadataDto(val channel: String, val taxonomyRevision: Long, val locale: String,
    val locationMode: String, val categories: List<DiscoveryCategoryDto>)
data class DiscoveryQueryDto(val channel: String, val categoryKey: String, val resultKind: String,
    val sort: String, val itemAvailability: String?)
data class DiscoveryPaginationDto(val limit: Int, val hasNext: Boolean, val nextCursor: String?, val snapshotMaxId: Long?)
data class DiscoveryWarningDto(val code: String, val storeIds: List<Long>)
data class DiscoveryResultsDto<T>(val query: DiscoveryQueryDto, val taxonomyRevision: Long,
    val evaluatedAt: String, val dataStatus: String, val warnings: List<DiscoveryWarningDto>,
    val items: List<T>, val page: DiscoveryPaginationDto)
data class DiscoveryVariantDto(val id: Long, val productId: Long, val name: String,
    val quantityValue: String, val unitType: String, val price: String, val stock: Int,
    val defaultVariant: Boolean, val active: Boolean, val available: Boolean, val version: Long)
data class DiscoveryProductDto(val id: Long, val storeId: Long, val storeName: String,
    val orderChannel: String, val name: String, val description: String?, val imageUrl: String?,
    val productType: String, val menuCategoryId: Long, val menuCategoryName: String,
    val active: Boolean, val available: Boolean, val customizable: Boolean,
    val defaultVariantId: Long?, val referencePrice: String, val activeVariantCount: Int,
    val variantPreview: DiscoveryVariantDto?)
data class DiscoveryMerchantDto(val id: Long, val name: String, val orderChannel: String,
    val currency: String, val available: Boolean?, val customerMessage: String)
data class DiscoveryPriceDto(val amount: String, val currency: String, val variantId: Long?, val kind: String)
data class DiscoveryAvailabilityDto(val itemAvailable: Boolean, val hasOrderableVariant: Boolean,
    val storeStatus: String, val serviceability: String, val browseOnly: Boolean)
data class DiscoveryMatchDto(val categoryKey: String, val basis: String)
data class DiscoveryDishDto(val product: DiscoveryProductDto, val merchant: DiscoveryMerchantDto,
    val displayPrice: DiscoveryPriceDto, val availability: DiscoveryAvailabilityDto, val match: DiscoveryMatchDto)
data class DiscoveryRestaurantDto(val store: StoreResponseDto, val match: DiscoveryMatchDto,
    val serviceability: String, val availabilityStatus: String)
