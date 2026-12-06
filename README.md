# Universal Voice Assistant

An Android voice-assistant starter designed for Android phones from different manufacturers.

## Current MVP
- Tap-to-talk voice recognition through the speech service installed on the device
- Persian and English command phrases and spoken replies
- Open supported apps: YouTube, WhatsApp, Telegram, Chrome and Camera
- Open Android Settings
- Web search
- Battery percentage
- Flashlight toggle, when the device supports it and permission is granted

## Build
GitHub Actions builds a debug APK on pushes to the configured branches or when manually started from the Actions tab.

## Compatibility
Minimum Android version: Android 8.0 (API 26). Available speech languages and device controls depend on the Android version, manufacturer, installed apps, and speech services. This initial version is tap-to-talk; it does not provide an always-listening wake word or unrestricted system control.

Application ID: com.universalvoiceassistant
