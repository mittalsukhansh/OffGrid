# OffGrid 1.1.7 experimental release evidence

Published 28 November 2026 from source `4fd75ee2695648b342d3f180cc1c648f69ede698`. Version code 117 keeps the
application ID, pinned certificate, Room schema 7 and mesh protocol 5.

- Source CI passed build, lint, 91 JVM tests, six host checks and Android runtime
  tests, including the profile and conversation UI. [Source CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/46148500327)
- The signed emulator update used the actual published 1.1.6 APK and preserved
  identity, verified contacts, nicknames and encrypted history. [Upgrade workflow](https://github.com/mittalsukhansh/OffGrid/actions/runs/46148884243)
- The downloaded APK matched the embedded source, package, version, certificate
  and SHA-256 `2d447a438bf07d28d9038464abcf6212b17e2c569131debf8f37923342553c63`. [Release](https://github.com/mittalsukhansh/OffGrid/releases/tag/v1.1.7)

[Manifest](manifest.json), [upgrade transcript](upgrade.txt), [checksum](SHA256SUMS),
[signature report](signature.txt).

Physical QR scanning, WhatsApp sharing and full-ID discovery still need phone checks.
