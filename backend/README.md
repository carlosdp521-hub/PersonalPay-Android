# PersonalPay PSIP backend contract (0.7.0)

This folder documents the server-side integration boundary. It is **not** a live PSIP connector.
A provider-specific adapter can only be implemented after a provider is selected, the contract is signed,
the provider's API specification is supplied, and sandbox credentials are issued.

## Responsibilities
- Hold PSIP API credentials in a server-side secret manager. Never ship them in the Android APK.
- Authenticate the PersonalPay app/user and authorize the beneficiary account.
- Create payment intents with a fixed CLP amount and beneficiary.
- Redirect the payer to the PSIP/bank authorization journey.
- Receive provider webhooks, verify signature + timestamp, reject replays, and persist idempotently.
- Query provider status to reconcile pending/unknown transactions.
- Mark a payment `BANK_CONFIRMED` only after an authenticated provider status response includes a bank transaction reference.
- Keep an immutable audit trail of provider events and state transitions.

## Endpoints expected by Android
See `openapi.yaml`.

## Provider-specific work still required
Implement `PsipProviderAdapter` in the server using the selected provider's official API:
`createPayment`, `getPayment`, `verifyWebhook`, and `list/settlement reconciliation`.
Do not use browser automation, screen scraping, SMS parsing, or customer bank credentials.

## Important
The provider must explicitly accept the PersonalPay use case: personal/non-commercial payments,
third-party Android app integration, and payout to the user's BancoEstado current account.
A commercial-only acquiring contract is not sufficient.


## Request correlation requirement
Every `PaymentIntent` response must include a non-empty `clientRequestId` that exactly
matches the `clientRequestId` supplied by the Android client for that operation.
The Android status mapper rejects missing or mismatched identifiers. The OpenAPI
schema marks this field as required to keep the server contract aligned with that
validation.

This contract change does not activate the integration: the Android UI does not
currently call the gateway or apply provider status results. Treat these endpoints
as an integration boundary until a real provider, backend deployment, credentials,
authorization flow, and end-to-end tests are in place.
