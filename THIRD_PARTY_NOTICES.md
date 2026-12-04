# Third-party notices

## Runtime

PeloGraph's APK uses Android platform APIs and does not bundle third-party runtime libraries, Grupetto's app, or OpenPelo's app.

PeloGraph implements a read-only client for the DirCon/FTMS telemetry interface. Compatibility was investigated using the following upstream protocol implementations:

- [Grupetto's DirCon framing](https://github.com/doudar/grupetto/blob/develop/app/src/main/java/com/spop/poverlay/dircon/DirConMessage.kt)
- [Grupetto's Indoor Bike Data encoding](https://github.com/doudar/grupetto/blob/develop/app/src/main/java/com/spop/poverlay/ble/FitnessMachineData.kt)

Grupetto and OpenPelo are separate projects and are not distributed with PeloGraph. Any license applied to PeloGraph's original code does not grant rights to those projects, Android, or Peloton trademarks.

## Build tools

The Gradle wrapper is distributed under the Apache License 2.0. Its scripts retain the upstream copyright and license headers. See [the included license](docs/GRADLE-LICENSE.txt).

The Android SDK, Android Gradle Plugin, JDK, and CI actions are separately obtained build tools with their respective licenses. They are not bundled in the APK.
