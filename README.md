# Dimmer

A minimal Android app that dims the screen by 80% (adjustable) and back with one tap. Useful when sensitive content is briefly on screen in public or when you don't want to disturb others in a low light environment. You switch it with a **Quick Settings tile** (the buttons in the swipe-down panel).

Download the APK from the releases page, or build it yourself.

<img src="docs/screenshots/setup-screen.png" width="273" alt="Dimmer's setup screen in dark mode with both setup steps marked as done (display over other apps allowed, tile added), notes on limitations and restricted settings, the dimming slider, the version and the language toggle">

## Setup

1. Open Dimmer, tap **Allow display over other apps**, choose Dimmer and allow it.
2. Add the **Dimmer** tile to Quick Settings. On Android 13 and newer, tap **Add tile** in the app and confirm. On older versions, swipe down twice from the top of the screen, tap the pencil icon and drag the tile into the panel.

When a step is done, its button turns pale with a check mark. The permission button stays tappable, to reach the setting again.

Tap the tile to switch between dimmed and normal. Set the amount of dimming in the app; changes apply straight away, also while dimmed.

## Limitations

- **The status bar and navigation bar stay bright.** Android draws other apps' overlays below them.
- **The lock screen isn't dimmed**, including the camera opened from the lock screen (double-press of the power button). Android doesn't show other apps' overlays there. Once the phone is unlocked, the dimming shows again.
- **Some apps hide the dimming while they're open.** Since Android 12 an app can hide other apps' overlays over its own windows (`Window.setHideOverlayWindows`). A banking app tested in 12/2026 ran normally but wasn't dimmed, most likely for this reason.
- **At most 80% on Android 12 and newer.** Android only passes touches through another app's overlay when its opacity is at most 80% (`InputManager.getMaximumObscuringOpacityForTouch`), so Dimmer caps the dimming there. Higher slider values have an effect only on Android 11.

## Source files

| File | Role |
|---|---|
| `app/src/main/java/com/example/dimmer/DimTileService.kt` | Quick Settings tile. Switches the dimming; opens the setup screen if "Display over other apps" isn't allowed yet. Records whether it's in the panel, which Android only reveals in reply to an add request. |
| `app/src/main/java/com/example/dimmer/AppOverlay.kt` | The dim layer: a black window (`TYPE_APPLICATION_OVERLAY`) that lets touches pass through. |
| `app/src/main/java/com/example/dimmer/MainActivity.kt` | Setup screen with instructions, a shortcut to the permission setting, the **Add tile** button (Android 13+), done marks for both steps and the dimming slider. |
| `app/src/main/java/com/example/dimmer/Prefs.kt` | Stored settings: dim amount, whether the tile is added, and setup screen language. |
| `app/src/main/AndroidManifest.xml` | Commented to explain what the app needs. |

There are no library dependencies. `minSdk` is 30 (Android 11).

## Build and install

Build with Android Studio's bundled JDK:

```
JAVA_HOME=~/android-studio/jbr ./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```


## Permissions

Notes from looking into the permissions (10/2026 and 12/2026), so the topic doesn't need re-researching.

### What the app actually requests

- **One permission: "Display over other apps"** (`SYSTEM_ALERT_WINDOW`). It's off until the user allows it in Settings. Dimmer uses it only to draw the black dim layer, which lets touches pass through.
- `BIND_QUICK_SETTINGS_TILE` in the manifest is **not** a permission the app holds. It means only the system can bind to the tile service.
- No internet, storage, accessibility or other permissions.

### Restricted settings

On newer Android versions, "Display over other apps" can be blocked for apps installed outside an app store, e.g. from a downloaded APK: the switch is greyed out or shows "Restricted setting". This happened on the Android 17 test phone. Android 11 has no such rule.

Fix: **Settings > Apps > Dimmer > App info > three-dot menu > Allow restricted settings**, confirm, then allow display over other apps. The menu option only appears after trying to allow it once.

### Why not an accessibility service

Earlier versions drew the dim layer from an accessibility service, switched with the accessibility button or the tile. That layer is a trusted window: it covers the status bar, navigation bar and lock screen, and lets touches pass through at any opacity. It was dropped in 12/2026 because:

- **Banking apps refuse to run** while an accessibility service is on. On the test phone, a banking app wouldn't run while the Dimmer service was on, even with its shortcut off.
- **Play Protect blocks the install.** Google Play Protect's "enhanced fraud protection" blocks apps installed from a browser, messaging app or file manager if they ask for permissions often abused for fraud, accessibility services among them. On the Android 17 test phone, installing the downloaded APK was blocked ("App blocked to protect your device"). Installing with `adb` isn't affected. The overlay-only version installs normally.
- **The "full control" dialog.** Turning on any accessibility service shows "Allow Dimmer to have full control of your device?", listing "View and control screen" and "View and perform actions". The text is the same for every service (Android 11 Settings source, `AccessibilityServiceWarning.java`), so it couldn't be narrowed to what Dimmer used.
- **Android 17 Advanced Protection** reportedly allows only services that declare `isAccessibilityTool="true"`.

A middle way was considered and not built: a tile that turns the accessibility service on only while dimmed. It needs `WRITE_SECURE_SETTINGS`, which can only be granted with `adb`, and the banking app still wouldn't run while dimmed.

### Sources

- [Google Help: Allow restricted settings](https://support.google.com/android/answer/12623953?hl=en-NZ)
- [Google: enhanced protection in Google Play Protect](https://blog.google/intl/en-my/company-news/technology/google-launches-enhanced-protection-in-google/)
- [SecurityWeek: Google announces enhanced fraud protection for Android](https://www.securityweek.com/google-announces-enhanced-fraud-protection-for-android/)
- [The Hacker News: Android 17 Advanced Protection locks accessibility services](https://thehackernews.com/2026/10/android-17-advanced-protection-locks.html)
- [Android Police: Android 17's Advanced Protection mode](https://www.androidpolice.com/advanced-protection-mode-week-test/)
- AOSP: `packages/apps/Settings/.../AccessibilityServiceWarning.java` (android11-release)
- Android SDK sources: `WindowManager.LayoutParams` (overlay layering, untrusted touch rules), `Window.setHideOverlayWindows`, `InputManager.getMaximumObscuringOpacityForTouch`
