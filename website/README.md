# TAAGC Digital Services Website

This directory is reserved for the public VTU website recovered from the existing Vercel production deployment.

## Repository layout

- `../lib/` — Flutter Android application (preserved).
- `../functions/` — Firebase Functions backend (preserved).
- `./src/` — recovered website source, including customer pages, admin portal, assets, styles, and browser-side modules.

## Security requirements

- Never commit provider API keys, wallet credentials, administrator passwords, private keys, or service-account JSON.
- Browser-delivered configuration may contain Firebase's public web app identifiers only; enforce access with Firebase Security Rules and server-side authorization.
- Provider credentials must be stored in server-side environment configuration and accessed only by trusted backend functions.
- Rotate credentials previously exposed in deployed browser JavaScript before enabling live VTU transactions.

## Deployment

The website must be deployed from this repository only after the recovered source has been reviewed, secrets removed, and Firebase/API integration verified. Keep the Android app and backend build workflows unchanged.
