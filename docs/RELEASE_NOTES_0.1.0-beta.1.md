# PeloGraph 0.1.0-beta.1

A first beta of the full-screen ride dashboard for Peloton Bikes using Grupetto.

## Included

- Four live metrics and full-session timelines.
- Seven power zones / five HR zones with live position markers.
- Three-second displayed power, cumulative averages, and a Start/Stop summary.
- Current-only, timeline-only, or combined views, plus visibility checkboxes for every timeline.

## Install

Download `PeloGraph-0.1.0-beta.1.apk`, connect your Bike in OpenPelo, and choose **Install local APK**. Keep Grupetto running with DirCon/network broadcasting enabled. In PeloGraph, enter FTP and maximum HR; leave the host as `127.0.0.1` on the same tablet.

See the repository's `docs/INSTALL.md` for installation, signature verification, and troubleshooting. `SHA256SUMS` is provided alongside the APK.

## Beta limitations

The implementation has been tested on one original PLTN_RB1VO Bike running Android 11. A clean release-APK install, HR relay, reconnection on physical hardware, longer rides, and other Bike/Grupetto versions still need beta coverage. Please report exact model and software versions with issues.

Sessions are memory-only and disappear when the app closes, updates, or Android terminates its process. Keep the app in the foreground while recording. This is an independent project, not affiliated with Peloton.

Early development installs use a different signing key. They cannot be updated in place with this release. Save your settings before following the documented migration steps; no automatic uninstall is performed.
