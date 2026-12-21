# FOCUS — NIOS Study Companion (Android)

FOCUS is an early Android study companion for the Xiaomi Pad 6. It combines an Accessibility-based app gate with a manual subject-session timer and Android's Usage Access report.

## Allowed apps
- YouTube (the entire app is allowed; Shorts and entertainment are not filtered)
- Google app
- Chrome
- ChatGPT
- WhatsApp
- Telegram
- PDF reader apps registered to open PDF files on the device

Android Settings, system UI, launcher, permission installer, dialer, phone and emergency components are also exempted so the tablet remains recoverable and emergency functions remain available.

## Features in this build
- Sends non-allowlisted apps to the Home screen when the FOCUS Accessibility Service is enabled.
- Manual study-session timer for Physics, Chemistry, Mathematics, English and Data Entry.
- Daily subject totals stored locally on the tablet.
- Last-24-hours app-usage report using Android Usage Access.
- No account sign-in, cloud sync, analytics upload or internet permission is requested.

## Install on Xiaomi Pad 6
1. Download the `FOCUS-debug-apk` artifact ZIP from the latest successful run in the repository's **Actions** tab.
2. Extract the ZIP and open `app-debug.apk` on the tablet.
3. If Android blocks installation, allow **Install unknown apps** for the browser or file manager you used, then retry.
4. Open FOCUS.
5. Tap **Enable app blocking (Accessibility)**. In Android/HyperOS Accessibility settings, open **Downloaded apps / Installed apps → FOCUS app blocker** and enable it.
6. Return to FOCUS and tap **Enable usage access** if you want the last-24-hours usage report.
7. Test by opening a non-allowlisted app. It should be sent to Home.

## Important limitations — read before relying on it
- This is not Device Owner / kiosk mode and is not tamper-proof. Anyone using the tablet can disable the Accessibility Service in Settings.
- HyperOS battery/background management can interrupt services. Set FOCUS to **No restrictions** in the app battery settings if HyperOS offers that option, and test after reboot. This does not guarantee uninterrupted operation.
- YouTube is allowed as a whole application. FOCUS cannot distinguish NIOS lectures from Shorts, recommendations or entertainment videos.
- The subject timer measures the time between manually pressing Start and Stop. It cannot verify that you were genuinely studying during that interval.
- Usage Access reports app foreground time over the previous 24 hours; it does not classify YouTube watch history by subject.
- The app has not been physically tested on the user's Xiaomi Pad 6. Test the allowlist, PDF reader, phone/emergency access and recovery before depending on it.
- Keep Android Settings and emergency calling accessible. Do not use this prototype for safety-critical restrictions.

## Build
GitHub Actions builds a debug APK on each push to `main`. Open **Actions → Build FOCUS APK → latest successful run → Artifacts → FOCUS-debug-apk**.

Package ID: `com.sorav.focus`
