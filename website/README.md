# TAAGC Digital Services Website

The primary customer application is now the responsive web app in this directory.

## Files
- `index.html` — customer portal shell
- `styles.css` — responsive TAAGC navy and metallic-gold interface
- `app.js` — Firebase Authentication, Firestore customer profile/support/history/notifications and test-request callable integration

## Firebase
Uses the existing Firebase project `devadvance`. Browser configuration contains only Firebase client configuration. Authentication uses Email/Password; customer records follow the existing Firestore rules. The callable request function is `createTestServiceRequest` in `europe-west1`.

## Safety
All service requests remain test-only. No payment is collected and no live provider is contacted. Do not add provider credentials, wallet secrets, admin passwords, or service-account keys to browser files or Git.

## Deployment
Set the Vercel project's Root Directory to `website` and deploy from the `main` branch. Firebase Functions and Firestore rules remain at repository root and are deployed separately.