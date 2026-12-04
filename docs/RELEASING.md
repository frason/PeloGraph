# Maintainer release procedure

## Signing identity

Create a key once with `python3 scripts/create-signing-key.py`. It creates a PKCS#12 keystore and signing properties in the ignored `.release/` directory, with restrictive filesystem permissions. It refuses to overwrite existing signing material.

Back up both files together in secure storage before distributing the first release. They are required for future in-place updates. Never commit, attach, print, or upload the keystore/passwords as release assets.

Gradle loads signing values from `.release/signing.properties`, or from these environment variables:

- `PELOGRAPH_KEYSTORE`
- `PELOGRAPH_STORE_PASSWORD`
- `PELOGRAPH_KEY_ALIAS`
- `PELOGRAPH_KEY_PASSWORD`

The keystore path is resolved relative to the project root unless absolute. Environment values override the local properties. CI builds debug/unsigned release artifacts only; the private signing key is not provided to pull requests.

## Build and verify

1. Update `versionCode` and `versionName` in `app/build.gradle`; keep the versioned APK filename in `scripts/build-release.sh` aligned.
2. Run `./scripts/build-release.sh`. It runs core/protocol checks, Android lint, and a release build, then writes the signed APK and checksums to `dist/`.
3. Verify with the Android SDK's `apksigner verify --verbose --print-certs dist/PeloGraph-VERSION.apk`.
4. Use `aapt dump badging` to confirm the expected package/version and absence of `application-debuggable`.
5. Complete or explicitly document the outstanding items in [beta verification](BETA_CHECKLIST.md).
6. Confirm the chosen source license and review the exact tracked file list. Personal screenshots, local configuration, and signing material must not be published.
7. Tag the verified source commit. Create a prerelease with the versioned APK, `SHA256SUMS`, and the matching release notes. Do not label an early beta as stable/latest.

GitHub CI builds and tests the code but does not automatically publish. Publication is an explicit maintainer action.

## Development-to-release migration

The first development builds used Android's debug key with package `com.pelograph`. The official release uses a dedicated release key with that same package name. Android rejects an in-place replacement across those identities. Do not automatically uninstall a development install: its settings and current session would be lost. See [the user migration instructions](INSTALL.md#updating).
