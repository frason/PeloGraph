# Privacy

PeloGraph does not create accounts, collect analytics, show advertising, or upload workout data to a cloud service.

- FTP, maximum heart rate, the configured Grupetto hostname, and display preferences are stored in Android app preferences on the tablet.
- Ride samples and summaries are held in memory for the current session. They are cleared when the app process ends or a new session begins.
- The app uses Android's Internet permission solely to connect to the Grupetto host configured by the rider, on TCP port 8081.
- The DirCon connection is unencrypted. The default `127.0.0.1` connection stays on the same tablet. If a LAN hostname is configured, telemetry travels over that network.
- Android cloud backup is disabled for the app.
- Removing the app removes its saved preferences.

Grupetto, OpenPelo, Android, and Peloton have their own behavior and policies. This document covers PeloGraph only.

If you choose to submit a GitHub issue, its contents may become public. Do not include credentials or personal workout details you do not wish to share.
