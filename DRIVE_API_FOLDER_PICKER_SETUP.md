# Ice Cream House Manager V19 — Fire HD 10 browser-based Google Drive authorization

This version replaces the Google Play services-based authorization call with AppAuth's external-browser authorization-code + PKCE flow. It is designed to avoid requiring Google Play services for the OAuth step. The existing Drive API folder browser, upload/download, offline bill queue, and billing UI are retained.

## Before building

### 1. Google Cloud Console

Use the same Cloud project and the existing Android OAuth client for package `com.icecreamhouse.manager`.

1. Confirm **Google Drive API** is enabled.
2. Keep the same account listed under **Google Auth Platform → Audience → Test users** while testing.
3. Open **Google Auth Platform → Clients**, open the existing **Android** OAuth client, and look under **Advanced settings** for **Custom URI scheme**. Enable it if the option is available, then save. Google disables custom URI scheme authorization by default for Android clients, so this is a required configuration for this redirect approach.
4. Do not create a Web application OAuth client for this version, and do not add a web redirect URI. This implementation uses the existing Android client ID and a client-ID-derived custom redirect URI.
5. Keep the requested Drive scope available: `https://www.googleapis.com/auth/drive`.

Google's Cloud Console may take a short time to apply client changes. If the Custom URI scheme option is unavailable or Google rejects the authorization request, stop and capture the exact error; do not create random credentials or redirect URIs.

### 2. Add your existing Android OAuth client ID to the source

Open the root `gradle.properties` file and replace:

`driveOAuthClientId=REPLACE_WITH_ANDROID_OAUTH_CLIENT_ID`

with the **full client ID** shown on the existing Android OAuth client page, normally ending in `.apps.googleusercontent.com`.

The client ID is not a client secret. Never add a client secret or Google password to this app or repository.

The app constructs the redirect URI from that client ID in this form:

`com.googleusercontent.apps.CLIENT_ID_PREFIX:/oauth2redirect`

The matching app redirect scheme is added through AppAuth's manifest placeholder. Do not manually type the redirect URI into a Web client.

### 3. Build and test

Use GitHub Actions to build the APK. This project is source code only; the APK must still be built and tested on the actual Fire HD 10.

Test in this order:
1. Browser opens when tapping **Sign in & choose Google Drive folder**.
2. Google login/consent returns to the app.
3. Real Drive folders appear in the in-app folder browser.
4. Select a test folder and sync a test bill.
5. Verify the file in Google Drive, then test restore.
6. Restart the tablet and test sync again.

Do not use live sales data until these tests pass. Authorization can fail if the OAuth client, signing details, test-user status, scope consent, or redirect restrictions are not accepted by Google. This change has not been tested on the physical Fire tablet yet.

## Important limits

- This is file-based sync, not a real-time multi-device database. Avoid creating/editing bills on two devices at the same time.
- Testing-mode authorizations for sensitive/restricted scopes can expire under Google's testing rules.
- The access/refresh token values are kept in the app's private preferences. Protect the tablet with a device lock and do not share the app's local data.
- A successful GitHub build does not prove Fire OS compatibility; the tablet test is required.
