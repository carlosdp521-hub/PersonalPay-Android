# Reconciliation rules

1. Each client request ID is unique and idempotent.
2. A webhook is not trusted until the provider adapter validates its signature, timestamp and event ID.
3. Duplicate event IDs are ignored after the first successful persistence.
4. Out-of-order events cannot downgrade a final state (`CONFIRMED`, `REJECTED`, `EXPIRED`).
5. `BANK_CONFIRMED` requires a provider status query or verified provider event, matching amount/currency/beneficiary, and a non-empty bank transaction reference.
6. If provider status is unavailable, retain `UNKNOWN` or `PROCESSING`; never infer success from a screenshot, payer report or redirect return.
7. Run scheduled reconciliation for pending/unknown transactions and compare provider references and settlement records.
8. Store an append-only audit record for every state transition, including source (`WEBHOOK`, `STATUS_QUERY`, `SETTLEMENT_FILE`) and timestamp.
9. Handle reversals/refunds as separate transactions; do not silently change a confirmed payment to rejected.
10. BancoEstado account payout/settlement must be explicitly supported by the provider contract. Payment authorization does not guarantee immediate payout.
