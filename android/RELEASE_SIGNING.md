# Lucky Lake Catch — release signing

Version: **1.0.0** (build **1**)

## Keystore

| Field | Value |
|---|---|
| File | `android/app/luckylakecatch-release.jks` |
| Alias | `luckylakecatch` |
| Store password | `LakeCatch2026!` |
| Key password | `LakeCatch2026!` |
| Validity | 10 000 days |

Credentials are also stored in `android/key.properties` (gitignored).

## Build commands

From `android/`:

```bat
set JAVA_HOME=D:\App\Utils\Android Studio\jbr
gradlew.bat assembleRelease bundleRelease
```

## Output

- APK: `android/app/build/outputs/apk/release/app-release.apk`
- AAB: `android/app/build/outputs/bundle/release/app-release.aab`

Keep the JKS file and passwords safe — you need them for every Play Store update.
