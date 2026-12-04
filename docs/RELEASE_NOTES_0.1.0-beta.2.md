# PeloGraph 0.1.0-beta.2

Fixes heart rate missing from PeloGraph while it is visible in Grupetto.

Some Grupetto versions send HR over a separate Heart Rate Measurement characteristic rather than including it in Indoor Bike Data. PeloGraph now subscribes to both formats. The fix was verified on an original Bike with Grupetto v0.0.43, where the dashboard matched Grupetto's live HR reading.

## Changes

- Separate 8-bit and 16-bit heart-rate notifications are supported.
- Bike metrics continue working when the optional HR service is unavailable.
- The optional HR subscription retries when a monitor becomes available after startup.
- HR and bike data expire independently, preventing stale readings from being kept alive by another sensor.

## Update

Stop your session, then install `PeloGraph-0.1.0-beta.2.apk` using OpenPelo. This release uses the same signing identity as public beta 1, so it updates that release in place and preserves settings. Sessions remain memory-only and are cleared by an update.

Early development installs still use a different signing key; see the [migration instructions](https://github.com/frason/PeloGraph/blob/main/docs/INSTALL.md#updating). This release remains an early beta with limited device coverage. Physical monitor reconnection and other Bike/Grupetto versions still need testing.
