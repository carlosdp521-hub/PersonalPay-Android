package com.personalpay.core.payment

enum class TransactionStatus {
    CREATED, REQUIRES_CARD_TAP, PROCESSING, APPROVED, DECLINED,
    CANCELLED, PENDING_SETTLEMENT, SETTLED, REFUNDED, FAILED
}

data class Transaction(
    val localId: String,
    val amountMinor: Long,
    val currency: String,
    val status: TransactionStatus,
    val providerTransactionId: String? = null,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
