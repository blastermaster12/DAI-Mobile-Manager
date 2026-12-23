# ARES

ARES is a native Android personal assistant project. The Android app includes a Hindi speech input/output interface, a voice-first interface, selected Android intents, optional accessibility-based screen reading/navigation, app launching, AI chat and natural speech through a secure gateway, and private on-device chat history.

## Android APK

GitHub Actions builds a debug APK on pushes to `main`. Open the latest successful **Build ARES APK** workflow and download the artifact named `ARES-debug-apk`.

## ARES AI gateway (backend scaffold)

The `server/` directory contains an optional Node.js gateway for an OpenAI-compatible chat-completions provider.

The gateway:
- Keeps the provider API key on the server; never put it in the Android APK or Git repository.
- Validates message roles and sizes, limits conversation context, and rate-limits requests.
- Does not persist chat messages on the server.
- Exposes `GET /health`, `POST /v1/chat`, and `POST /v1/speech`.
- Accepts optional screen text only when the user explicitly asks ARES to explain the current screen; it is limited to 3,500 characters, treated as untrusted reference data, and is not stored by the gateway.

### Deploy

1. Sign in to a hosting provider that supports the included Render Blueprint, then create a new Blueprint deployment from this repository using `server/render.yaml`.
2. Set the server environment variables in the hosting dashboard:
   - `AI_BASE_URL`: provider's OpenAI-compatible API base URL (without a trailing slash).
   - `AI_API_KEY`: private API key from that provider.
   - `AI_MODEL`: a model enabled for that provider account.
   - `ALLOWED_ORIGIN`: `*` for the native mobile app, or a specific trusted origin if using a web client.
3. Wait for the service to deploy and confirm `/health` returns `status: "ok"` and `configured: true`.

A provider account/API key and hosting account may have costs or usage limits. Do not share API keys in chat or commit them to this repository. The Android app can connect to this gateway through the in-app AI Setup screen. Set the gateway URL to your deployed HTTPS service URL.

## Safety

ARES uses Accessibility only after the user manually enables its service in Android Settings. Screen text is read only after an explicit request; it is sent to the configured AI gateway only for that request. The service does not continuously collect or upload screen content, capture screenshots, or intentionally read passwords. Taps on labels associated with sending, deleting, payments, purchases, or other consequential actions require an in-app confirmation. Phone calls open the system dialer and remain user-confirmed. ARES is software, not a conscious or human entity. Android may limit which apps can be discovered or controlled, and app-specific UI changes can affect accessibility actions.
