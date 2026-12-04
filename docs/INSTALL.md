# Install and troubleshoot PeloGraph

## Requirements

- A tablet running Android 7.0 / API 24 or newer, with sideloading available.
- Grupetto installed, reading the bike's sensors, and broadcasting through DirCon on TCP port 8081.
- OpenPelo connected through authorized Android debugging for installation.

The beta has been tested on one original Bike (PLTN_RB1VO, Android API 30). Other models and firmware combinations remain unverified. Heart-rate relay through the separate network HR characteristic was verified with Grupetto v0.0.43. This is a verified combination, not a minimum-version claim.

PeloGraph's installation does not require a firmware reset. Follow OpenPelo's current connection instructions for your existing setup; do not reset your Bike just to install this APK.

## Download and verify

Use the APK attached to the tagged GitHub release, rather than a CI debug artifact. Download `SHA256SUMS` from the same release to check the downloaded file:

```sh
# macOS
shasum -a 256 -c SHA256SUMS
# Linux
sha256sum -c SHA256SUMS
```

The release-signing certificate's SHA-256 fingerprint is:

```
5ab8e994f3724cab2051c466d39fb2dddb1719260f0c5e1687423e96194d3f14
```

A checksum detects file corruption; Android's signing certificate establishes continuity between app updates.

## Install using OpenPelo

1. Enable the Bike's existing Android debugging connection and connect it in OpenPelo.
2. Choose **Install local APK** and select the release APK.
3. Open **PeloGraph** from your app launcher.
4. Enter your FTP in watts and your maximum heart rate in BPM.
5. Keep the host at `127.0.0.1` when Grupetto is running on the same Bike.
6. Enable DirCon/network broadcasting in Grupetto and connect your HR monitor there.

For Android 11 wireless debugging, a previous pairing may be reused. The connection port shown on the main Wireless debugging screen is distinct from the pairing port and is not always 5555. See [OpenPelo's connection guide](https://github.com/doudar/Openpelo#connect-a-device).

## Troubleshooting

| Symptom | Check |
| --- | --- |
| OpenPelo shows no device | This is an ADB connection issue. Enable debugging and check pairing/connection ports. Receiving Grupetto telemetry does not authorize app installation. |
| Connecting / Connection lost | Keep Grupetto running with network broadcasting enabled. Confirm it supports DirCon on port 8081. Use `127.0.0.1` on the Bike; use the Bike's LAN address only from a separate test device. |
| HR is a dash | Connect the monitor in Grupetto, confirm it shows HR there, and verify your Grupetto build relays HR in its network feed. |
| Grupetto covers the dashboard | Collapse its overlay. Stopping Grupetto can stop the readings. |
| No timelines selected | Enable one or more Timeline metrics in Settings, or select Current only. |
| Session disappeared | Sessions are intentionally memory-only in this beta. App restarts, updates, or process termination clear them. |
| App update is rejected | Verify package/signature compatibility. A development APK and the official beta have different signing certificates. |

## Updating

Future releases signed with the same release key can update the installed release app and preserve settings. Stop your session before updating; the session itself is not saved.

**Switching from an early development build:** Android will not accept the public release as an in-place update because it has a different signing key. Record your FTP, maximum HR, and display preferences before uninstalling the development version and installing the release. Uninstalling clears app settings. No automated uninstall is performed by our release scripts.

## First-ride check

Confirm that power/cadence change while pedaling, resistance follows the Bike, and HR appears when your monitor is connected. Check that readings continue with PeloGraph full-screen. Record a short session, stop, and review its summary before relying on a longer session.
