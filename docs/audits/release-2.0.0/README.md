# OffGrid 2.0.0 beta release evidence

Published as a GitHub prerelease from source `9fa74e32a5f26bd295867ebd323784d758c7a837`. Android version
`2.0.0-beta`, code 200, keeps the application ID, pinned certificate,
Room schema 7 and mesh protocol 5.

- Android source checks passed build, lint, 91 JVM tests, nine host checks and
  Android runtime tests. Local JUnit also passed all 11 desktop simulator tests.
  [Source CI](https://github.com/mittalsukhansh/OffGrid/actions/runs/46584376042)
- The signed API 30 update used the published 1.1.7 APK. Identity, verified
  contacts, nicknames and encrypted history survived installation in place.
  [Signed upgrade](https://github.com/mittalsukhansh/OffGrid/actions/runs/46585007840)
- The downloaded APK matched the published checksum, signing certificate,
  embedded source, package and version. SHA-256 `54e7f41cc057322be9078e857e360dc9f600addfbe6950064b629657e35ebce1`.
  [Beta release](https://github.com/mittalsukhansh/OffGrid/releases/tag/v2.0.0)

[Manifest](manifest.json), [upgrade transcript](upgrade.txt),
[checksum](SHA256SUMS), [signature report](signature.txt).

The simulator runs on a desktop JDK. Its alternate delivery methods and
simulated results apply to the simulator. Physical radio and relay tests
remain open.
