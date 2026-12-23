# TAAGC DIGITAL SERVICES

TAAGC-owned VTU customer platform for Nigeria, operated by TRIPLE A-AHAL GLOBAL CONCEPT (TAAGC).

## Primary application

The responsive website is the primary customer application. Source files are in `website/`.

- Customer registration and sign-in
- Customer profile
- Airtime and mobile-data test requests
- Electricity and TV test request forms
- Request history and notifications
- Customer support messages

Website: https://vtu.taagc.site  
Company: https://taagc.site  
Support: admin@taagc.site  
Location: Bauchi, Nigeria

## Backend

Firebase project: `devadvance`

- Firebase Authentication (Email/Password)
- Firestore customer profiles, support requests, history and notifications
- Firebase callable function `createTestServiceRequest` in `europe-west1`
- Firestore security rules in `firestore.rules`
- Cloud Functions source in `functions/`

## Launch safety

Service requests currently run in test mode only. No customer payment is taken and no VTU provider is contacted. Do not add provider API keys, wallet credentials, admin passwords, or service-account keys to client-side files or Git. Live transactions require approved provider/payment integrations, server-side secrets, idempotency, ledger controls, reconciliation, audit logs and operational monitoring.

## Deployment

Vercel serves the website from the `website/` root directory and deploys from `main`. Firebase Functions and Firestore rules are maintained separately at repository root.