# TAAGC VTU Android Applications

TAAGC-owned VTU platform for Nigeria, operated by TRIPLE A-AHAL GLOBAL CONCEPT (TAAGC).

## Applications

This repository is maintained as an Android-first project with two separate native applications:

- **Customer app:** registration/sign-in, customer dashboard, service requests, wallet experience, activity and support.
- **Admin app:** secure staff access, operations dashboard, customer/request management, transaction oversight and audit activity.

Android source:
- Customer app: `android/app/`
- Admin app: `android/adminApp/`

Both applications share the Firebase backend but must retain separate native interfaces and role-based access controls.

## Backend

Firebase project: `devadvance`

- Firebase Authentication
- Firestore customer profiles, support requests, history and notifications
- Firebase callable function `createTestServiceRequest` in `europe-west1`
- Firestore security rules in `firestore.rules`
- Cloud Functions source in `functions/`

## Launch safety

Service requests currently run in test mode only. No customer payment is taken and no VTU provider is contacted. Wallet funding, debits and live fulfilment must not be represented as active until approved payment/provider integrations, server-side secrets, idempotency, ledger controls, reconciliation, audit logs and operational monitoring are implemented and tested.

Admin operations must remain protected by Firebase Authentication, verified staff roles and server-side authorization. Never place admin credentials, provider API keys, wallet secrets or service-account keys in client-side files or Git.

## Build

GitHub Actions workflow `.github/workflows/android-apk.yml` builds two separate debug APK artifacts:
- `taagc-vtu-customer-apk`
- `taagc-vtu-admin-apk`

The workflow builds APKs only. It does not deploy the applications.
