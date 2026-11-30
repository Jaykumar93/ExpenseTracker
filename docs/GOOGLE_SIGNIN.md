# Google sign-in setup

Tide's sign-in is **optional**. It shows your Google name and email in the app and nothing else: there is no Tide server, so nothing is verified remotely and nothing is locked behind it. You can skip it and every feature works.

Sign-in uses Google's Credential Manager. It needs a **Web client ID** from the Google Cloud console. Creating one is free and takes about ten minutes.

## What you will create
| Item | Purpose |
|---|---|
| Google Cloud project | Holds the sign-in settings. |
| OAuth consent screen | What Google shows when you sign in. |
| **Android** OAuth client | Tells Google which app (package `com.tide`) and which signing key may sign in. |
| **Web application** OAuth client | Its client ID is the value Tide uses as `googleWebClientId`. |

## Steps
Use a browser signed in to the Google account you want to use.

### 1. Create a project
1. Open console.cloud.google.com.
2. Click the project picker at the top, then **New project**.
3. Name it `Tide` and click **Create**. Make sure it is selected afterwards.

### 2. Set up the consent screen
This may be called **Google Auth Platform**.
1. Go to **APIs & Services**, then **OAuth consent screen**, and click **Get started**.
2. App name `Tide`. User support email: your email address.
3. Audience: **External**. Contact email: your email address. Accept the terms and click **Create**.
4. Open **Audience** and add your own Google account under **Test users**. Without this, Google blocks the sign-in with "access blocked".
5. Leave the app in **Testing**. You do not need to publish it.

### 3. Find the SHA-1 of your signing key
The Android client is tied to the key that signs the APK. For a debug build, that is the debug keystore. In PowerShell (use the `keytool` that comes with your JDK):
```powershell
keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android
```
Copy the line that starts with `SHA1:`. The debug key is different on every laptop, so repeat this on each machine you build on.

### 4. Create the Android client
1. **APIs & Services**, then **Credentials**, then **Create credentials**, then **OAuth client ID**.
2. Application type: **Android**. Name: `Tide Android`.
3. Package name: `com.tide`
4. SHA-1 certificate fingerprint: paste the value from step 3.
5. Click **Create**. You do not need to copy anything from this client.

### 5. Create the Web client
1. **Create credentials**, then **OAuth client ID** again.
2. Application type: **Web application**. Name: `Tide web`.
3. Leave the redirect and origin fields empty and click **Create**.
4. Copy the **Client ID**. It looks like `123456789-abcdefg.apps.googleusercontent.com`.
5. Do not use or share the client secret. Tide does not need it.

### 6. Give the client ID to the build
Open `local.properties` in the repo root (it is git-ignored, so it is never committed) and add one line:
```properties
googleWebClientId=123456789-abcdefg.apps.googleusercontent.com
```
Rebuild and reinstall:
```powershell
.\gradlew.bat :app:assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
The value is compiled into the app as `BuildConfig.GOOGLE_WEB_CLIENT_ID`. If you change it, rebuild.

### 7. Try it
Open Tide. On the Welcome screen tap **Sign in with Google** and pick your account. Your name and email then show under **Settings, Account**. To see the Welcome screen again, clear the app's data in Android Settings.

## Troubleshooting
| Symptom | Cause and fix |
|---|---|
| "Google sign-in isn't set up in this build yet" | `googleWebClientId` is missing or empty in `local.properties`, or you did not rebuild. |
| Sign-in fails right after setup | Google can take from a few minutes to a couple of hours to accept a new client. Wait and try again. |
| "Access blocked" or "app not verified" | Your account is not listed under **Audience, Test users**. Add it. |
| "No Google account found on this phone" | Add a Google account in Android Settings, Accounts, then try again. |
| Sign-in sheet never appears | The phone needs Google Play services. Update it, and check the phone has internet. |
| Works on one laptop, fails on another | The SHA-1 differs per debug keystore. Add another **Android** client with that laptop's SHA-1 under the same package name. |
| Works in debug, fails in a release build | A release APK is signed with a different key. Create another **Android** client with the release key's SHA-1. |
| Wrong client type | The value in `local.properties` must be the **Web application** client ID, not the Android one. |

## Privacy
- Tide stores only your name and email on the phone, in its settings file. It does not store a Google token.
- Signing out in Settings, Account clears them from the phone.
- The only copy that leaves the phone is Android's Auto Backup to your own Google backup, if you have Google backup switched on.
- Never commit `local.properties`, a keystore, or a client secret.
