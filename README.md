# AutoSkip

An Android TV app that presses the skip button for you: recaps, openings, endings and next-episode previews.

It runs on the TV as an accessibility service. When a supported app shows a button labelled "Skip Intro", "Skip Recap", "Skip Credits" or "Skip Preview", AutoSkip clicks it. There is no screen capture, and the app has no internet permission. Each kind of skip can be switched on or off per app with the remote.

![AutoSkip settings for Crunchyroll, with every kind of skip on](screenshots/crunchyroll.png)

The bar at the top is one episode: dashed parts get skipped, solid parts play. Here recaps are switched off:

![The same screen with recaps off](screenshots/recaps-off.png)

## Install

You need a TV, stick or box that runs **Android TV or Google TV**, Android 8 or newer. If it has the Google Play Store on it, it almost certainly does. Samsung (Tizen), LG (webOS), Roku and Apple TV won't work.

You don't need a computer. It takes about 10 minutes, once.

### 1. Get the Downloader app

On the TV, open the **Play Store**, search for **Downloader by AFTVnews** and install it. It's a free app for downloading files on a TV.

### 2. Let it install apps

Open the TV's **Settings** and find **Unknown sources** or **Install unknown apps**. It's usually in one of these places:

- **Device Preferences → Security & restrictions → Unknown sources**
- **Apps → Security & restrictions → Unknown sources**
- **Privacy → Security & restrictions → Unknown sources**

Switch **Downloader** on.

### 3. Install AutoSkip

Open **Downloader**, type this address and select **Go**:

```
github.com/Naveenxyz/autoskip/releases/download/v0.1/autoskip-0.1.apk
```

When the download finishes, select **Install**. Typing is easier with the Google TV app on your phone, which has a remote with a keyboard.

### 4. Turn it on

Installing isn't enough: Android makes you switch this kind of app on yourself.

1. Open the TV's **Settings → Device Preferences → Accessibility**. On some TVs it's **Settings → System → Accessibility**.
2. Select **AutoSkip**, then **Enable**.
3. Select **OK** when it asks "Use AutoSkip?"

**About that warning:** Android shows the same one for every accessibility app, saying it can read what's on screen and what you type. AutoSkip needs this to find the skip button. It only looks for skip buttons in the apps listed below, and it has no internet permission, so it can't send anything anywhere. The code is all here if you want to check.

### 5. Watch something

Open **AutoSkip** from your apps. The bottom left should say **Ready to skip**. Choose what to skip, then play an episode in Crunchyroll. You don't need to open AutoSkip again.

### If something goes wrong

- **AutoSkip can't be switched on, or says "Restricted setting":** Android 13 and newer can block this for apps from outside the Play Store. Try **Settings → Apps → AutoSkip** and look for **Allow restricted settings**. If your TV doesn't have that option, use the computer method below.
- **It says "AutoSkip can't run yet":** repeat step 4.
- **Nothing gets skipped:** AutoSkip can only press a button that's there. If Crunchyroll doesn't show "Skip Intro" for that episode, there's nothing to press. Crunchyroll also has to be in English.
- **It stopped working:** switch it off and on again in step 4.

To remove it, uninstall AutoSkip like any other app.

<details>
<summary><b>Installing from a computer instead (adb)</b></summary>

Download the APK from the [latest release](https://github.com/Naveenxyz/autoskip/releases/latest). On the TV, turn on developer options and network (or USB) debugging, then run:

```
adb connect <tv-ip>:5555
adb install -r autoskip-0.1.apk
```

Then do step 4 on the TV, or use these commands. They replace any other accessibility services you have on:

```
adb shell settings put secure enabled_accessibility_services dev.autoskip/dev.autoskip.SkipService
adb shell settings put secure accessibility_enabled 1
```

</details>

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
