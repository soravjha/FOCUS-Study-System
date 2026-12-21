# FOCUS — Study Lockdown Prototype

FOCUS is an Android prototype for reducing distractions during NIOS study sessions. It uses an AccessibilityService to return to the home screen when a non-allowlisted app is opened.

## Allowed apps
- YouTube (all YouTube content remains accessible)
- Google app
- Chrome
- ChatGPT
- WhatsApp
- Telegram
- A PDF reader that handles PDF intents on the device

## Important limitations
- This is a deterrent, not tamper-proof kiosk mode. The user can disable Accessibility access in Android Settings.
- HyperOS battery/background management may stop the service; test on the target tablet.
- YouTube cannot be limited to NIOS lectures by this app. Shorts and entertainment remain accessible.
- Usage access is requested for future reporting, but a study analytics dashboard and reports are not implemented in this prototype.
- Notification muting, scheduled reports, robust reboot recovery, onboarding, and a dedicated PDF-reader selection screen are not implemented.
- Keep Android Settings and system recovery paths accessible. Do not rely on this app for emergency or safety-critical restrictions.

## Build
The GitHub Actions workflow builds a debug APK and uploads it as an artifact. Open Actions, select **Build FOCUS APK**, and download the **FOCUS-debug-apk** artifact from a successful run.

## Install
Download and extract the artifact ZIP, then install `app-debug.apk` on the Xiaomi Pad 6. Android may ask you to allow installation from the browser/file manager. After installation, open FOCUS and enable its Accessibility Service. Grant Usage Access only if needed for future usage reporting.

This is an early prototype. Review and test before relying on it.