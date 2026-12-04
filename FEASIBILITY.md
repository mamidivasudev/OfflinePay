# Feasibility notes (milestone 1: *99# one-tap + balance)

## What public Android allows
- `TelephonyManager.sendUssdRequest(String, UssdResponseCallback, Handler)` (API 26+, needs `CALL_PHONE`)
  sends one USSD request and returns one reply or a failure code (`USSD_RETURN_FAILURE`, `USSD_ERROR_SERVICE_UNAVAIL`, newer: `USSD_ERROR_NOT_ALLOWED`).
  Replies are unstructured text decided by the operator.
  https://developer.android.com/reference/android/telephony/TelephonyManager.UssdResponseCallback
- The API exposes no session handle, so an app cannot answer the menu ("1", bank name, PIN) inside the same session.
  Multi-step flows need either the system dialer (user-driven) or an Accessibility service. We do NOT use Accessibility (your rule).

## *99# facts (NPCI)
- Menu includes Send Money, Request Money, Check Balance, My Profile, Pending Requests, Transactions, UPI PIN
  (ICICI FAQ; NPCI product page). Balance requires the UPI PIN.
  https://www.npci.org.in/what-we-do/99/product-overview
  https://icicibank.com/mobile-banking/national-unified-ussd-platform-faqs
- Supported banks/operators: https://www.npci.org.in/99-live-members . Reports say Jio is not supported (community spec, unverified here).
- Direct item shortcuts like `*99*<n>#` appear in a community spec (github.com/librefin-in/nuup-specification), not an NPCI document. Treat as operator-dependent.

## What this milestone does
1. One tap sends `*99#` via `sendUssdRequest` and shows the reply in our UI.

3. The user presses call and types the PIN in the phone's own USSD window. The app never sees the PIN.
4. Fallbacks: failure/timeout shows a clear message and an "open in dialer" button.

## Not verified
Not compiled or run: this environment has no Android SDK and blocks the SDK/Maven hosts. Real-device behaviour per bank/operator is untested.

## Next steps (after balance works)
Send money needs multi-step input; options are the dialer-assisted flow (copy UPI ID/amount) or an authorized integration.

## Update: every menu option is tappable
Each parsed menu line is a button that opens the system dialer with `*99*<n>#` (n from the live menu). The rest of the flow happens in the phone's USSD window.

## Update: Scan + copy + call
- Scan: CameraX + bundled ML Kit QR decoder (offline). Only `upi://pay?` codes are accepted; other content (URLs etc.) is rejected and never opened.
- Result screen shows UPI ID, amount, name (labelled not bank-verified) with Copy buttons; "Call *99#" opens the dialer. User pastes the ID in the system USSD window (paste confirmed working on the tester's phone).
- Untested here: camera scanning on a device, and whether each bank/operator accepts the UPI ID format in USSD.

## Update: on-device test (SBI SIM) and v3 changes
Tester confirmed: scan -> payee screen -> dialer -> SBI `*99#` menu (1 Send Money, 3 Check Balance, 4 My Profile, 5 Pending Requests, 6 Transactions, 7 UPI PIN), input box accepts paste/keyboard.
Added: amount field + Copy amount for QRs without an amount; "Call *99#" now dials directly via ACTION_CALL after the user taps it (falls back to the pre-filled dialer if the phone permission is refused); "Open in dialer instead" button kept.
