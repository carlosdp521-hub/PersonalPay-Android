# PSIP integration test matrix

| Case | Expected result |
|---|---|
| Create intent with valid amount | `AWAITING_AUTHORIZATION` and provider reference |
| Duplicate clientRequestId | Same intent returned; no second transfer |
| Payer cancels authorization | `REJECTED` or provider-defined cancelled state |
| Provider reports processing | `PROCESSING` |
| Signed confirmation with matching amount and bank reference | `BANK_CONFIRMED` |
| Confirmation missing bank reference | `UNKNOWN`, never confirmed |
| Invalid webhook signature | HTTP 401; no state change |
| Duplicate webhook event ID | Idempotent no-op |
| Out-of-order pending after confirmed | Confirmed state retained |
| Provider API timeout | `UNKNOWN`/`PROCESSING`; retry safely |
| Reconciliation finds no matching settlement | Remains pending/unknown |
| Amount or beneficiary mismatch | Quarantine for manual review; never confirmed |
| Payout to BancoEstado unsupported | Do not enable provider for production |
