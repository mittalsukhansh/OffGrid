# OffGrid 1.1.6 experimental release evidence

Published 28 November 2026 from source `36d210e670fca10b31ab687749e9d45d17d9bca3`. Code 116 keeps the existing
application ID and pinned certificate, Room schema 7 and protocol 5.

- Build, lint, 91 JVM tests, six host checks and API 30 Android integration tests
  passed. The host TLS prototype also passed. [Source CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/46144783493)
- The published 1.1.5 APK was upgraded in place to 1.1.6 on the emulator.
  Identity, verified contacts, nicknames and encrypted history were preserved.
  [Signed upgrade](https://github.com/mittalsukhansh/OffGrid/actions/runs/46145276686)
- The public APK matched the signed source, package, version, certificate and
  SHA-256 `678e065aed380118ce274c5309184e3848254112cfc49160a39d549a4608fbc0`. [Release](https://github.com/mittalsukhansh/OffGrid/releases/tag/v1.1.6)

[Manifest](manifest.json), [upgrade transcript](upgrade.txt),
[checksum](SHA256SUMS), [signature](signature.txt).

WhatsApp, picker-provider behavior and Bluetooth recovery still need physical
phone checks. The connected-session prototype is separate from the Android app.
