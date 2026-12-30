# PopDock

Open one app, or a whole group, in Android Bubbles.

![PopDock main screen and settings (design preview)](preview.png)

*Design preview, not a device screenshot.*

## Features

- Open apps in floating Bubbles
- Groups: Quick launch, Work and Play, each with Open all and Close all
- App search
- Edge handle for quick access
- Auto, Light and Dark appearance (Android 12+)
- Themed icon (Android 13+)

## Requirements

Android 11 or newer. Some apps may open blank or full screen instead of in a Bubble.

## Install

1. Open the **Actions** tab and pick the latest successful build.
2. Download **PopDock-apk** (you need to be signed in to GitHub) and unzip it.
3. Install `app-debug.apk`.
4. Open PopDock, allow notifications, then allow bubbles in **Settings → Bubble settings**.

## Build

GitHub Actions builds the APK from `PopDock.zip` on every push. Signing uses the `KEYSTORE_BASE64` repository secret.
