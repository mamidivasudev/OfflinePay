# OfflinePay – fixes and changes

## Dual-SIM: ask once, remember
- Single SIM: used silently. No question asked.
- Dual SIM, nothing remembered: a "Choose your bank SIM" dialog appears (first launch, or the first time a
  banking action needs a SIM). "Remember my choice" is ticked by default.
- Remembered choice is saved (SharedPreferences: subscription id, slot, carrier only) and reused by every
  button, the in-app *99# menu and the payment screens. Change it any time from the "Bank SIM" card
  (Home, Services, Pay screens, Payment screen).
- If the remembered SIM is removed or swapped for another carrier, it is forgotten and you are asked again.
  If only the subscription id changed (same slot + carrier) the choice is kept.
- Revoking phone permission does not erase the remembered SIM.
- If the chosen SIM can't be matched to a call account with certainty on a dual-SIM phone, the pre-filled
  dialer opens (system asks) instead of dialling from a guessed SIM.

## Bugs fixed
1. SIM state was not shared: the Home chips and the pop-up used different objects, so the pop-up re-asked every
   time and chips never affected calls. Now one shared store (`SimSelectionStore`).
2. Banking Services screen was unreachable (`onOpenServices` was never used). Added "All services" on Home.
3. Back from a Pay flow opened from Home went to Services. Now returns to where it was opened.
4. Crash risk: `TelephonyManager.networkType` throws on Android 11+ without READ_PHONE_STATE and was called
   before the permission prompt. Now guarded.
5. Dual-SIM phones with the SIM only in slot 2 were reported as "No SIM". Now uses the active-SIM list.
6. Readiness check now looks at the chosen SIM's signal, not just the default SIM, and refreshes itself.
7. Payment screen showed the QR amount twice. Removed the duplicate.
8. Payment screen steps now match what `*99*1*3#` actually opens (Send Money to UPI ID).
9. Scanned payee details are cleared when leaving the payment screen.
10. ML Kit QR scanner is now closed when leaving the scan screen.
11. Mobile field uses the phone keypad (it accepts "+91"); IFSC field accepts A-Z/0-9 only.
12. SIM list is only treated as "none" when it could be read, not when permission is missing.
13. Non-SIM call accounts (SIP etc.) are ignored when choosing the call account.

## Checked against NPCI's published *99# spec (no change needed)
`*99*1*1#` mobile, `*99*1*3#` UPI ID (also used for Scan & Pay), `*99*1*5#` IFSC+account, `*99*3#` balance,
`*99*6*1#` transactions, `*99*2#` request, `*99*7#` UPI PIN, `*99*4#` profile.
Direct shortcuts can still be unsupported by some banks/operators; the "Main Banking Menu" fallback stays.

## New files
`ussd/SimSelectionLogic.kt`, `ussd/SimSelectionStore.kt`, `ui/SimPicker.kt`

## Needed in AndroidManifest.xml (not in the zip, please confirm yours has them)
    <uses-permission android:name="android.permission.CALL_PHONE" />
    <uses-permission android:name="android.permission.READ_PHONE_STATE" />
    <uses-permission android:name="android.permission.CAMERA" />
    <uses-feature android:name="android.hardware.telephony" android:required="false" />
    <uses-feature android:name="android.hardware.camera" android:required="false" />

## What was and was not tested
Tested (Kotlin compiler + stubbed Android, 55 checks): SIM decision/remember/forget/restart logic, readiness
checks, which SIM is dialled, ViewModel SIM flow, validators, QR parser.
NOT tested: the Compose UI and real USSD behaviour. The zip has no Gradle/manifest files, so I could not build
the app. Please build and try on a real dual-SIM phone.
