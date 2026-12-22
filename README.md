# ARES

ARES is a native Android personal assistant project. The Android app currently includes a Hindi speech input/output interface, safe Android intents for selected actions, basic local command handling, and private on-device chat history.

## Android APK

GitHub Actions builds a debug APK on pushes to `main`. Open the latest successful **Build ARES APK** workflow and download the artifact named `ARES-debug-apk`.

## ARES AI gateway (backend scaffold)

The `server/` directory contains an optional Node.js gateway for an OpenAI-compatible chat-completions provider.

The gateway:
- Keeps the provider API key on the server; never put it in the Android APK or Git repository.
- Validates message roles and sizes, limits conversation context, and rate-limits requests.
- Does not persist chat messages on the server.
- Exposes `GET /health` and `POST /v1/chat`.

### Deploy

1. Sign in to a hosting provider that supports the included Render Blueprint, then create a new Blueprint deployment from this repository using `server/render.yaml`.
2. Set the server environment variables in the hosting dashboard:
   - `AI_BASE_URL`: provider's OpenAI-compatible API base URL (without a trailing slash).
   - `AI_API_KEY`: private API key from that provider.
   - `AI_MODEL`: a model enabled for that provider account.
   - `ALLOWED_ORIGIN`: `*` for the native mobile app, or a specific trusted origin if using a web client.
3. Wait for the service to deploy and confirm `/health` returns `status: "ok"` and `configured: true`.

A provider account/API key and hosting account may have costs or usage limits. Do not share API keys in chat or commit them to this repository. The Android app is **not connected to this gateway yet**; that integration is a separate next step and requires the deployed HTTPS service URL.

## Safety

ARES only launches supported Android intents for device actions. Sensitive actions such as placing a phone call remain user-confirmed in the system dialer. ARES is software, not a conscious or human entity.
