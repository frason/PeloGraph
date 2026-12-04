# Changelog

## 0.1.0-beta.2

- Fix missing HR on Grupetto versions that send Heart Rate Measurement separately from Indoor Bike Data.
- Support both 8-bit and 16-bit HR notifications and continue supporting embedded HR.
- Retry the optional HR subscription when a monitor is connected after app startup.
- Expire HR and bike metrics independently so neither feed keeps stale readings alive.
- Verified live HR on an original Bike with Grupetto v0.0.43.

## 0.1.0-beta.1

First beta candidate:

- Live power, heart rate, cadence, and resistance from Grupetto's local DirCon feed.
- Current-only, timeline-only, and combined dashboard views.
- Per-timeline visibility with saved preferences and changes during recording.
- Start/Stop session timer and full-session graphs with average values.
- Seven power zones, five heart-rate zones, zone-position markers, and three-second displayed power.
- Session summary with averages, maximums, and zone durations.
- Automatic connection retry and missing-reading gaps.

Known limits: one original Bike tested; no saved history, export, or reliable background recording; heart-rate relay and broader device compatibility still need physical beta testing.
