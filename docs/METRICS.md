# Metric calculations

## Sources and units

PeloGraph subscribes to Grupetto's DirCon service on TCP 8081 and the FTMS Indoor Bike Data characteristic (`2AD2`), plus the optional Heart Rate Measurement characteristic (`2A37`). It reads power (W), heart rate (BPM), cadence (RPM), and resistance (whole bike levels, displayed as %). Grupetto's resistance encoding is specific to this integration; PeloGraph is not a general FTMS trainer client.

## Current display

Power uses the arithmetic mean of valid received samples in the preceding three seconds. Its number, zone color, and zone-position marker use that same result. HR, cadence, and resistance show the latest reading. A sensor that is absent or stale is displayed as a dash.

Bike and HR notifications expire independently after three seconds. HR can arrive embedded in the bike packet or through the separate characteristic. A missing optional HR service does not interrupt bike metrics; subscription is retried periodically so a monitor can connect after startup. After that, readings are missing until the feed resumes. Rolling power also expires individual samples after three seconds.

## Recording and averages

The UI samples the latest unsmoothed values approximately once per second. The monotonic Android clock supplies elapsed session time. Averages are time-weighted, holding the preceding valid sample until the next sample, with a maximum contribution of three seconds per interval. Missing values do not contribute to either the integral or its valid-time denominator. Valid zero power and cadence do contribute.

Power and HR dashed lines show the cumulative average from Start to each plotted point. The average at the left of every timeline and in the summary covers that metric's valid recording intervals. Maximums come from recorded samples, not every incoming packet. Stop includes the final partial interval in the numeric summary.

## Zones

| Power zone | % of FTP |
| --- | --- |
| 1 | up to 55 |
| 2 | above 55 through 75 |
| 3 | above 75 through 90 |
| 4 | above 90 through 105 |
| 5 | above 105 through 120 |
| 6 | above 120 through 150 |
| 7 | above 150 |

| HR zone | % of maximum HR |
| --- | --- |
| 1 | up to 65 |
| 2 | above 65 through 75 |
| 3 | above 75 through 85 |
| 4 | above 85 through 95 |
| 5 | above 95 |

Exact boundaries belong to the lower zone. Zone totals use the unsmoothed recorded metric, so a three-second power display can briefly show a different zone from a sharp change in the recorded data.

Gauge segments are equal-width for readability. The marker interpolates between the current zone's numerical limits. Power zone 7 is open-ended; its marker reaches the right edge at 175% FTP. HR's final segment reaches its right edge at maximum HR. Numeric readings are not capped.

References: [Peloton power zones](https://www.onepeloton.com/blog/power-zone-training), [Peloton HR zones](https://www.onepeloton.com/blog/cycling-heart-rate-zones).
