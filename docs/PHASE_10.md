# Phase 10: Final APK and installation

## 1. Install the finished APK on a Samsung Galaxy A36

The names below can differ a little between One UI versions. The search field at the top of the Settings app finds most of them.

1. Send `SmartFocusAI-1.1.0.apk` to the phone and tap it in **My Files**.
2. If Samsung blocks it: **Settings** > **Security and privacy** > **Auto Blocker** > off. Turn it on again after the installation.
3. Allow **My Files** to install apps when Android asks, then tap **Install**. If Play Protect warns about an unknown app, that is because it does not come from the Play Store.
4. Open SmartFocus AI and tap **Open Android settings** on the first card. Turn on **Usage Access** for SmartFocus AI.
5. Back in the app, follow the card **Next step**: choose your apps, then turn on detection under **Installed apps**.
6. If the switch is grey or Android says *Restricted setting*: in SmartFocus, tap **Open App info** > three dots at the top right > **Allow restricted settings**. The three dots offer this only *after* you tried to turn the switch on once.
7. **Settings** > **Apps** > **SmartFocus AI** > **Battery** > **Unrestricted**.
8. In SmartFocus, open the gear icon and turn on **Judge video titles** if you want it.

**Already have an earlier version?** The new APK installs over the APK files I sent earlier and keeps your history. If you installed the app from Android Studio, the key is different and Android says *App not installed*. Then uninstall the old one first; its history is lost.

## 2. Build the APK yourself

In the terminal of Android Studio:

```bash
./gradlew assembleRelease
```

The file appears in `app/build/outputs/apk/release/app-release.apk`.

## 3. Your own signing key (recommended if you give the app to others)

Android only accepts an update that is signed with the same key. Without your own key, the build uses the debug key of the computer, which is fine for your own phone.

1. In Android Studio: **Build** > **Generate Signed App Bundle or APK** > **APK** > **Create new**. Save the key as `smartfocus.jks` in the `SmartFocusAI` folder.
2. Create a file `keystore.properties` in the same folder:

```properties
storeFile=smartfocus.jks
storePassword=your password
keyAlias=key0
keyPassword=your password
```

3. Run `assembleRelease` again. Your key is now used.
4. Keep a copy of both files in a safe place, and never share them. If you lose the key, you cannot update the app any more.

Before publishing on the Play Store: Google has strict rules for apps that use the accessibility service, and asks for a declaration and a privacy policy.

## 4. Common errors

| Problem | Solution |
|---|---|
| *App not installed* | The installed version has a different key. Uninstall it first. |
| *Keystore was tampered with, or password was incorrect* | Check the passwords in `keystore.properties`. |
| Detection is off after an update or restart | Open the accessibility settings and turn it on again. Check that battery use is **Unrestricted**. |

## 5. Files

There is no new source code in this phase. The signing configuration is in `app/build.gradle.kts`, which is listed in [PHASE_9.md](PHASE_9.md).
