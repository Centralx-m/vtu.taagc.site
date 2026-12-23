# TAAGC Digital Services — Backend Foundation

Firebase project: `devadvance`

## Included

- Firebase Functions v2 callable endpoint: `createTestServiceRequest`
- Authenticated customer requests stored under
  `customers/{uid}/serviceRequests/{requestId}`
- Server-side validation for service, recipient, network and amount
- Automated validation tests

## Current safety boundary

This endpoint records a **test request only**. It does not:
- debit or credit a wallet;
- accept or verify a payment;
- call a VTU provider;
- vend airtime/data or pay a utility bill;
- represent a successful purchase.

The endpoint explicitly records `liveProcessing: false`,
`paymentTaken: false`, and `providerContacted: false`.

## Deployment prerequisites

1. Confirm the Firebase project is `devadvance`.
2. Enable billing required by Firebase Cloud Functions (Blaze plan).
3. Install Firebase CLI and authenticate as an authorized project administrator.
4. From the repository root, run `firebase deploy --only functions,firestore:rules`.

Before live transactions are enabled, implement and independently test:
- approved payment gateway integration and signed webhook verification;
- at least two contracted VTU provider adapters and a fallback provider;
- server-side pricing and margin controls;
- idempotency, transaction state machine and reconciliation;
- immutable wallet ledger and role-based administration;
- audit logging, fraud controls, monitoring and incident procedures.

Never commit provider secrets, payment secret keys, service-account private keys,
or production credentials to this repository or the mobile application.
