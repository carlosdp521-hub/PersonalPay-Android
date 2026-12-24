package com.personalpay.core.ledger

import java.util.UUID

enum class LedgerType { INCOME, EXPENSE }

data class LedgerEntry(
    val id: String = UUID.randomUUID().toString(),
    val type: LedgerType,
    val amountClp: Long,
    val category: String,
    val description: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)


/** Reject invalid financial records before they enter encrypted local storage. */
fun LedgerEntry.validateForStorage() {
    require(id.isNotBlank()) { "El identificador del movimiento no puede estar vacío." }
    require(amountClp > 0L) { "El monto debe ser mayor que cero." }
    require(category.isNotBlank()) { "La categoría no puede estar vacía." }
    require(createdAtEpochMillis >= 0L) { "La fecha del movimiento no es válida." }
}
