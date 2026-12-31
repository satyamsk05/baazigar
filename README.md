# Baazigar

Clean native Java Android app (Material 3 / Pixel style) with GitHub-powered in-app updates.

## Push an update
Edit `update.json` and push to `main`:

```json
{
  "versionCode": 2,
  "versionName": "1.0.1",
  "title": "Update available",
  "message": "Your update message here",
  "apkUrl": "https://github.com/satyamsk05/baazigar/releases/latest/download/app-debug.apk",
  "forceUpdate": false
}
```

- GitHub Actions builds `app-debug.apk` with the new version and publishes it to Releases (`latest`).
- Installed apps detect the higher `versionCode` and show the update pop-up directly.
- Set `"forceUpdate": true` to hide the `Later` button.

## Optional: consistent APK signing across CI builds
To allow installing CI-built updates directly over older installs without uninstalling, add a base64-encoded keystore as the GitHub repository secret `DEBUG_KEYSTORE_BASE64`:

```bash
base64 -i ~/.android/debug.keystore | pbcopy
```
