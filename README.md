# OfflinePay (milestone 1)
Scan a shop UPI QR, copy the UPI ID, call *99# and paste it in the phone USSD window. Also shows the *99# menu in-app.

## Build
1. Open this folder in Android Studio (Ladybug or newer). Let it sync and create the Gradle wrapper (or run `gradle wrapper`).
2. Run on a real phone with a SIM (emulators have no USSD). Menu > Build > Build APK(s), or `./gradlew assembleDebug`.
   APK: `app/build/outputs/apk/debug/app-debug.apk`.
3. Unit tests: `./gradlew test`.

## Use
Tap "Open *99# menu", allow the phone permission, use the SIM registered with your bank.
See FEASIBILITY.md for limits.
