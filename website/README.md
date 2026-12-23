# TAAGC Digital Services Website

The primary customer application is now the responsive web app in this directory.

## Files
- `index.html` — customer portal shell
- `styles.css` — responsive TAAGC navy and metallic-gold interface
- `app.js` — Firebase Authentication, Firestore customer profile/support/history/notifications and test-request callable integration
- `manifest.webmanifest`, `icon.svg`, `sw.js` — installable PWA metadata, app icon and offline static shell

## Firebase
Uses the existing Firebase project `devadvance`. Browser configuration contains only Firebase client configuration. Authentication uses Email/Password; customer records follow the existing Firestore rules. The callable request function is `createTestServiceRequest` in `europe-west1`.

## Safety
All service requests remain test-only. No payment is collected and no live provider is contacted. Do not add provider credentials, wallet secrets, admin passwords, or service-account keys to browser files or Git.

## Website capabilities
- Installable on supported Android and desktop browsers.
- Static application shell can be loaded from cache when offline; account authentication and Firebase actions still require internet access.
- Customers can mark notifications as read.
- Unverified users can resend verification email or refresh verification status.
- Customers can request a password-reset email from the sign-in screen.

## Deployment
Vercel project `taagc-data` is configured with Root Directory `website` and deploys from `main`. Firebase Functions and Firestore rules remain at repository root and are deployed separately.