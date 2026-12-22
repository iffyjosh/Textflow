# TextFlow Android Reader — alpha source

This is an early Android AccessibilityService prototype. It collects text exposed through Android's accessibility tree while enabled. It is not yet a complete release app: the floating Play/Pause/Resume/Finish controls, robust deduplication/message boundaries, export UI, OCR fallback, and device testing remain to be implemented.

## Build

GitHub Actions can build a debug APK from the **Actions** tab using the workflow `Build TextFlow Android APK`.

## Privacy and limitations

The service can read content exposed by the active app to Android accessibility. Some apps/screens do not expose all text. This prototype stores capture text in the app's private internal storage and does not upload it. Enable the service only when you intentionally want to capture screen text. Review captured content before sharing.
