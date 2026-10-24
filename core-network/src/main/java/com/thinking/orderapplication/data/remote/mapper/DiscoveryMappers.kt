package com.thinking.orderapplication.data.remote.mapper

import com.thinking.orderapplication.config.OrderChannel
import com.thinking.orderapplication.data.remote.dto.*
import com.thinking.orderapplication.domain.model.*

fun DiscoveryMetadataDto.toDiscoveryDomain(): DiscoveryMetadata {
    require(channel == "FOOD" && taxonomyRevision >= 0 && locationMode == "NOT_EVALUATED")
    val mapped = categories.map { c ->
        require(c.key.matches(Regex("[a-z][a-z0-9-]*")) && c.label.isNotBlank() && c.labelLocale.isNotBlank())
        val kinds = c.supportedResultKinds.map(DiscoveryResultKind::valueOf).distinct()
        val default = DiscoveryResultKind.valueOf(c.defaultResultKind)
        require(default in kinds && c.kind in setOf("ALL", "DISH_FAMILY", "CUISINE"))
        DiscoveryCategory(c.key, c.label, c.labelLocale, c.kind, default, kinds, c.dishScope)
    }
    require(mapped.distinctBy { it.key }.size == mapped.size && mapped.any { it.key == "all" && it.kind == "ALL" })
    return DiscoveryMetadata(taxonomyRevision, mapped)
}

fun DiscoveryResultsDto<*>.validateDiscovery(key: String, kind: DiscoveryResultKind) {
    require(query.channel == "FOOD" && query.categoryKey == key && query.resultKind == kind.name && query.sort == "ID_DESC")
    require(query.itemAvailability == if (kind == DiscoveryResultKind.DISHES) "ANY" else null)
    require(taxonomyRevision >= 0 && dataStatus in setOf("COMPLETE", "PARTIAL"))
    require(page.limit == 20 && items.size <= 20 && page.hasNext == !page.nextCursor.isNullOrBlank())
}

fun DiscoveryDishDto.toDiscoveryDomain(key: String): DiscoveryDish {
    val p = product
    require(p.id > 0 && p.storeId == merchant.id && p.storeName == merchant.name && p.active)
    require(p.orderChannel == "FOOD" && merchant.orderChannel == "FOOD" && match.categoryKey == key)
    require(displayPrice.currency == merchant.currency && displayPrice.currency.matches(Regex("[A-Z]{3}")))
    require(displayPrice.kind in setOf("VARIANT", "REFERENCE") && availability.storeStatus in setOf("AVAILABLE", "UNAVAILABLE", "UNKNOWN"))
    require(availability.serviceability == "NOT_EVALUATED" && availability.itemAvailable == p.available)
    val amount = displayPrice.amount.toBigDecimal().also { require(it.signum() >= 0) }
    val preview = p.variantPreview?.let { v ->
        require(v.productId == p.id && v.id > 0 && v.active && v.available && v.stock > 0)
        require(displayPrice.kind == "VARIANT" && displayPrice.variantId == v.id && amount.compareTo(v.price.toBigDecimal()) == 0)
        ProductVariant(v.id, v.productId, v.name, "", v.quantityValue.toBigDecimal(),
            UnitType.entries.firstOrNull { it.name == v.unitType } ?: UnitType.UNKNOWN, v.unitType,
            v.price.toBigDecimal(), v.stock, v.defaultVariant, v.active, v.available, null, null, displayPrice.currency)
    }
    require(availability.hasOrderableVariant == (preview != null) && p.activeVariantCount >= if (preview == null) 0 else 1)
    require(preview != null || (displayPrice.kind == "REFERENCE" && displayPrice.variantId == null && amount.compareTo(p.referencePrice.toBigDecimal()) == 0))
    // Even contradictory/unknown future merchant state must never be rendered as orderable.
    val browseOnly = availability.browseOnly || !p.available || preview == null || availability.storeStatus != "AVAILABLE" || merchant.available != true
    val summary = Product(p.id, p.name, p.description, p.referencePrice.toBigDecimal(), preview?.stock ?: 0,
        null, null, p.active, p.storeId, p.storeName, OrderChannel.FOOD, "FOOD", p.menuCategoryId,
        p.menuCategoryName, p.productType.toProductType(), p.productType, p.imageUrl, p.available,
        p.customizable, p.defaultVariantId, listOfNotNull(preview), currency = displayPrice.currency)
    return DiscoveryDish(summary, amount, displayPrice.currency, displayPrice.kind, merchant.customerMessage,
        availability.storeStatus, browseOnly, preview != null, p.activeVariantCount)
}

fun DiscoveryRestaurantDto.toDiscoveryDomain(key: String): DiscoveryRestaurant {
    val mapped = store.toDomain()
    require(mapped.id > 0 && mapped.active && mapped.orderChannel == OrderChannel.FOOD && mapped.type == StoreType.RESTAURANT)
    require(match.categoryKey == key && availabilityStatus in setOf("AVAILABLE", "UNAVAILABLE", "UNKNOWN") && serviceability == "NOT_EVALUATED")
    // StoreCard receives an explicit unknown label rather than falling back to acceptingOrders.
    require(availabilityStatus != "AVAILABLE" || mapped.availability?.available == true)
    require(availabilityStatus != "UNAVAILABLE" || mapped.availability?.available == false)
    return DiscoveryRestaurant(mapped, availabilityStatus)
}
