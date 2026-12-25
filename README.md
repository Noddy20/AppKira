# AppKira

An Android app that force stops the apps you do not want running in the background.

Inspired by [SuperFreezZ](https://gitlab.com/SuperFreezZ/SuperFreezZ), built with Kotlin and Jetpack Compose.

## Features

- A stop mode for each app: **Always**, **When Inactive** (not used for 1 hour to 7 days) or **Never**
- User apps start as **When Inactive** with an interval of 3 days, system apps as **Never**. The default for user apps can
  be changed in the settings
- Stop all pending apps at once: from the app, a launcher shortcut or when the screen turns off
- Tap an app to stop just that one, long press it to open its app info
- Search and sort the apps, optionally including system apps, the launcher and AppKira itself

## How apps are stopped

AppKira uses the first of these that is available:

1. **Root**: `am force-stop`
2. **Accessibility service**: presses "Force stop" and "OK" in the system settings for you
3. **Manually**: opens the app info of each app, you press the buttons

## Good to know

- Needs Android 7 or newer.
- Usage access is required to know which apps are inactive. Without it, no app counts as inactive.
- When AppKira is not installed from an app store, Android 13+ may block its accessibility service as a restricted
  setting. Open the app info of AppKira and choose "Allow restricted settings" from the menu.
- Stopping when the screen turns off needs Android 9+ and the accessibility service. It does not work once the device
  is locked with a PIN, pattern or password, so turn off "Power button instantly locks" in the system settings.
- Stopping apps you use often can cost more battery than it saves.

## Build

```
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest :app:lintKotlin
```

## Releases

Raise `versionCode` and `versionName` in `app/build.gradle.kts`, merge to `main`, then push the matching tag:

```
git tag v1.0 && git push origin v1.0
```

The [release workflow](.github/workflows/release.yml) builds the signed APK and creates the GitHub release. The signing
secrets it needs are listed at the top of that file.

## License

Copyright (C) 2021-2026 Naresh Nath

AppKira is free software: you can redistribute it and/or modify it under the terms of the GNU General Public License as
published by the Free Software Foundation, either version 3 of the License, or (at your option) any later version. See
[LICENSE](LICENSE).

The idea and parts of the explanatory texts come from [SuperFreezZ](https://gitlab.com/SuperFreezZ/SuperFreezZ) by Hocuri,
licensed under GPL-3.0-or-later.
