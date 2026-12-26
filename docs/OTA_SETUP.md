# Milou OTA setup

Milou checks the latest GitHub Release for `milou.apk`, downloads it over HTTPS, verifies the release asset's SHA-256 digest, checks the package identity and version, and then opens Android's package installer. Android always asks the device owner to approve the install.

## One-time release signing setup

Android only accepts an in-place app update when the new APK is signed with the same private signing key as the installed APK. The existing CI debug APKs use an ephemeral runner debug key, so they cannot be the long-term OTA signing identity.

Create a dedicated release keystore on a trusted computer and keep an encrypted offline backup:

```sh
keytool -genkeypair -v -keystore milou-release.jks -alias milou -keyalg RSA -keysize 4096 -validity 10000
```

Add these four **repository Actions secrets** under GitHub → Settings → Secrets and variables → Actions:

- `MILOU_RELEASE_KEYSTORE_BASE64`: Base64 encoding of the complete `milou-release.jks` file.
- `MILOU_KEYSTORE_PASSWORD`: keystore password.
- `MILOU_KEY_ALIAS`: `milou` (or the alias selected above).
- `MILOU_KEY_PASSWORD`: key password.

For Windows PowerShell, produce the Base64 value with:

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("milou-release.jks"))
```

Never commit the keystore, its passwords, or its Base64 contents to the repository. Losing this key means future in-place updates become impossible.

## First stable installation

The already-distributed debug APK was signed with a different, temporary CI key. Android will reject a stable-key APK as an update to it. The first stable release therefore requires a one-time uninstall/reinstall, which removes Milou's app-private settings/data. Preserve any needed settings before that transition. After the stable-signed build is installed, later releases can update in place.

## Publishing an update

Create and push a version tag such as `v1.0.6` on the feature branch. The OTA release workflow builds a signed APK with a monotonically increasing Android version code and publishes it as `milou.apk` on the GitHub Release. Devices can then use Settings → Milou updates → Check for updates.
