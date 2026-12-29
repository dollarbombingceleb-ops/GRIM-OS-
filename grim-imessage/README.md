# GRIM iMessage

Native Android SMS-first messaging client with an iOS-inspired Liquid Glass interface.

## Initial build scope
- Native Android / Jetpack Compose UI
- SMS permission and default-SMS-role onboarding
- SMS inbox and sent-message conversation view
- Send SMS using Android telephony
- APK build through GitHub Actions

Internet messaging, group chat, cloud sync, media messaging, read receipts and typing indicators require a configured messaging backend and are not represented as active in this initial build.

## Build
GitHub Actions builds a debug APK. Run the workflow manually or push changes under grim-imessage/. Tag a release as grim-imessage-v1.0.0 to publish an APK release asset.


## Build verification
The APK workflow is configured to run on changes in this directory. The current source is an early SMS send-screen prototype; it is not yet a complete SMS inbox/default-handler or internet messaging client. Do not describe this build as full iMessage compatibility.
