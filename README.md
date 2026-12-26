# AutoSkip

An Android TV app that presses the skip button for you: recaps, openings, endings and next-episode previews.

It runs on the TV as an accessibility service. When a supported app shows a button labelled "Skip Intro", "Skip Recap", "Skip Credits" or "Skip Preview", AutoSkip clicks it. There is no screen capture, and the app has no internet permission. Each kind of skip can be switched on or off per app with the remote.

![AutoSkip settings for Crunchyroll, with every kind of skip on](screenshots/crunchyroll.png)

The bar at the top is one episode: dashed parts get skipped, solid parts play. Here recaps are switched off:

![The same screen with recaps off](screenshots/recaps-off.png)

## Install

Download the APK from the [latest release](https://github.com/Naveenxyz/autoskip/releases/latest), turn on network debugging in the TV's developer options, then:

```
adb connect <tv-ip>:5555
adb install -r autoskip-0.1.apk
```

Open AutoSkip on the TV and select the status line at the bottom left to turn the service on in Accessibility settings. If your TV hides that screen, use adb. This replaces any other accessibility services you have on:

```
adb shell settings put secure enabled_accessibility_services dev.autoskip/dev.autoskip.SkipService
adb shell settings put secure accessibility_enabled 1
```

## Supported apps

| App | Status |
|---|---|
| Crunchyroll | Works for openings and recaps on real episodes. Endings and previews use the same code but have not been confirmed on a real episode yet |
| Netflix | Listed, but not expected to work: its TV app does not expose its buttons to accessibility services |

Only English button labels are recognised. Tested on one TV, a Hisense running Android 9. Needs Android 8 or newer.

## Build from source

Needs JDK 17, Android build-tools 34.0.0 and platform android-34. The default paths are Homebrew's on macOS; set `JAVA_HOME` and `ANDROID_HOME` to use others.

```
./build.sh                       # runs the unit test, builds the APKs into build/
./install.sh 192.168.1.50:5555   # your TV's address, with network debugging on
```

`install.sh` also turns on the accessibility service over adb.

## Adding an app

Add its package to `Rules.APPS` in `app/src/dev/autoskip/Rules.java` and to `packageNames` in `app/res/xml/service.xml`. `testplayer/` is a small fake player with skip buttons for trying changes without a streaming app.

Not affiliated with Crunchyroll or Netflix.
