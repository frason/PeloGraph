# Beta verification

This is an honest record of coverage, not a claim of broad device compatibility.

## Verified

- Debug implementation installed/launched on an original PLTN_RB1VO Bike, Android API 30.
- Same-tablet connection to Grupetto at 127.0.0.1.
- Separate HR feed on Grupetto v0.0.43 verified against the monitor reading in the overlay.
- Live power/cadence/resistance data; a recorded session with changing power and cadence.
- Start/Stop, summary, graphs, timeline averages, and zone-display layout.
- Current-only, timeline-only, combined mode, hidden-timeline reflow, and empty-timeline state.
- Display preferences restored across process restart.
- Display changes during recording preserve the timer and recorded data, including hidden metrics.
- Automated telemetry decoding, missing HR, malformed frames, rolling-power expiry, weighted averages, missing intervals, boundary values, and stopped-session checks.
- Automated real TCP-client test for fragmented notifications, subscription-only commands, and clean socket shutdown.
- Signed release APK build, release Android lint, certificate and non-debuggable APK checks.

## Still needed from beta testers

- Install and exercise the release-signed APK on a clean tablet installation.
- Physical HR-monitor loss/reconnection; initial live relay is now verified.
- Feed-loss/recovery behavior on a physical Bike, including Grupetto stopping/restarting.
- A longer ride to check heat, redraw performance, and memory use.
- Other Bike generations, firmware versions, and Grupetto versions; record exact versions.
- Installation without the developer's existing tools/configuration.

Sessions are memory-only. App process loss, updates, and app exit clear them by design in this beta.
