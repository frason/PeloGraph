# PeloGraph

**A live ride dashboard for your Peloton Bike.**

PeloGraph turns Grupetto's sensor feed into large current readings and full-session graphs. Start the timer, ride, and review your effort when you stop.

**Status: 0.1.0-beta.1 — early beta, tested on one original Bike running Android 11.**

## What it does

- Power, heart rate, cadence, and resistance at a glance.
- Seven power zones based on your FTP and five heart-rate zones based on your maximum HR.
- Zone-position markers and a three-second rolling power display.
- Full-session graphs with average values; power and HR also have running-average lines.
- Start/Stop recording and a summary of averages, maximums, and time in zones.
- Three views: **Current + timeline**, **Current only**, and **Timeline only**.
- Checkboxes to hide individual timelines, with preferences saved between launches.
- Demo mode for trying the dashboard without a connected bike.

## Install the beta

1. Download `PeloGraph-0.1.0-beta.1.apk` from [Releases](https://github.com/frason/PeloGraph/releases).
2. Have [Grupetto](https://github.com/doudar/grupetto) installed and reading your Bike's sensors. Enable its **DirCon / network broadcasting** feature. Older versions may not provide this feed or relay HR.
3. Connect your Bike to [OpenPelo](https://github.com/doudar/Openpelo), choose **Install local APK**, and select the downloaded file.
4. Open **PeloGraph** on the Bike. Enter your FTP and maximum HR in Settings. Leave the host as **127.0.0.1** when both apps run on the same tablet.
5. Connect your HR monitor in Grupetto. Collapse its overlay if it covers the dashboard, keeping Grupetto running.
6. Tap **Start session**. Tap **Stop session** to freeze the graphs and open **Session summary**.

Your computer is only needed for installation. It is not needed during rides.

PeloGraph requires Android 7.0 / API 24 or later. That is a build requirement, not a claim that every Peloton tablet is supported. Bike+, Tread, other tablet generations, and other firmware versions have not been verified.

See [installation and troubleshooting](docs/INSTALL.md) for connection issues and updates.

## Customize the screen

In Settings, select a view and the timelines you want to see. Remaining graphs fill the available space. All four current readings remain available, and hiding a timeline does not stop recording its data.

You can change the display during a session. Sensor and zone settings are locked until you stop. If all timelines are unchecked, the timeline area shows a prompt to select metrics.

## Before your first ride

- **Sessions are temporary.** Closing the app, updating it, or Android terminating its process clears the session. History and export are not included in this beta.
- **Keep PeloGraph in the foreground.** Reliable background recording is not supported.
- **Grupetto supplies the readings.** Heart rate is optional and shows a dash when it is absent; it is never treated as zero.
- **Missing readings make gaps.** The app retries its connection and excludes missing data from averages and zone totals.
- **No bike controls.** PeloGraph subscribes to telemetry; it does not send resistance or workout-control commands.

The large power number uses the mean of samples received during the preceding three seconds. Graphs, session averages, and zone totals use unsmoothed readings sampled about once per second. [Calculation details](docs/METRICS.md).

## Privacy

No accounts, analytics, advertising, or cloud uploads. Settings stay on the tablet; session data stays in app memory. The only app network connection is to the Grupetto host configured in Settings. [Privacy details](PRIVACY.md).

## Report a beta issue

Open a [bug report](https://github.com/frason/PeloGraph/issues/new?template=bug_report.yml). Include the PeloGraph version, tablet model, Android version, Grupetto version, and steps to reproduce. Avoid including account credentials or personal workout data.

## Build from source

Requires JDK 17+ and Android SDK Platform 35 / Build Tools 35.0.0. Configure `ANDROID_HOME` or an untracked `local.properties` file with `sdk.dir`.

```sh
./scripts/test-core.sh
./gradlew :app:assembleDebug :app:lintDebug
```

Debug output: `app/build/outputs/apk/debug/app-debug.apk`.

For a signed beta build, see [release instructions](docs/RELEASING.md). Debug builds and official release builds use different signing keys; they cannot update one another in place.

## Credits

PeloGraph is a separate app that depends on Grupetto for telemetry. Thanks to the [Grupetto](https://github.com/doudar/grupetto) and [OpenPelo](https://github.com/doudar/Openpelo) projects. [Third-party notices](THIRD_PARTY_NOTICES.md).

This project is independent of Peloton Interactive and is not affiliated with or endorsed by Peloton.

## License

PeloGraph's original source code is available under the [MIT License](LICENSE). Third-party build tools retain their own licenses.
