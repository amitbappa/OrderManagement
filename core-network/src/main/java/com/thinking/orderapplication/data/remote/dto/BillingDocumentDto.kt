package com.thinking.orderapplication.data.remote.dto

import java.math.BigDecimal

data class BillingMetadataDto(
    val obligationId: Long,
    val type: String,
    val status: String,
    val issuer: String,
    val documentId: Long?,
    val number: String?,
    val synthetic: Boolean,
)

data class BillingDocumentDto(
    val metadata: BillingMetadataDto,
    val issuedOn: String,
    val frozen: BillingFrozenDto,
)

data class BillingFrozenDto(val legal: BillingLegalDto, val totals: BillingTotalsDto)
data class BillingLegalDto(val issuer: BillingIssuerDto, val currency: String, val originalDocumentNumber: String?)
data class BillingIssuerDto(val name: String?, val legalName: String?)
data class BillingTotalsDto(val gross: BigDecimal)
