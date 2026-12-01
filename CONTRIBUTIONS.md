# Credits and contributions

The app was first published at [vikramaditya19/OffGrid](https://github.com/vikramaditya19/OffGrid)
and developed further in [mittalsukhansh/OffGrid](https://github.com/mittalsukhansh/OffGrid).
[NOTICE.md](NOTICE.md) records where the code came from and its licence status.

## Team contributions

Taken from the commit history, which is the detailed record. Dates are in 2026.

| Contributor | Registration / Roll No. | Work | Where to look |
| --- | --- | --- | --- |
| Vikramaditya | `1024030315` | **12 October to 5 November:** first Bluetooth mesh app, then end-to-end encryption, messages to a chosen recipient and the mesh service structure. **17 November:** new chat screen design, and a change to the relay scheduler and inventory exchange, with tests | Commits up to `ea860f6`; `6f73602`, `35e842e` |
| Sukhansh Mittal | `1024030318` | **15 to 28 November:** split the app into transport, relay, protocol and storage parts. Encrypted saved history, signed packets, delivery receipts, QR contacts, replay protection and identity backup. Local Wi-Fi, Wi-Fi Direct and faster Bluetooth transfer. Private unsend, resumable media, conversations, nicknames, avatars and chat archives. Relay queue fixes, automated checks, signed releases and documents | `app/`, `.github/workflows/`, `docs/` |
| Ishjaap Singh | `1024030327` | **1 December:** desktop mesh simulator with a visual demo, load test up to 2,000 simulated phones, experiments on what limits delivery, a comparison of resending and flooding against the app, and desktop runs of 78 of the app's unit tests | `simulator/` |

In the commit history, Vikramaditya appears as `vikramaditya19`, Sukhansh Mittal as
`mittalsukhansh` and Ishjaap Singh as `Vennictus`. The earliest history also has commits under
`v1kk`.

## What has been checked

| Claim | Evidence | Status |
| --- | --- | --- |
| The simulator's own tests pass | `simulator/run-tests.cmd`, 11 tests | Passed on a Windows PC with JDK 25 |
| 78 of the app's 91 unit tests pass on desktop | `simulator/run-app-tests.cmd` | Passed on a Windows PC with JDK 25 |
| The other 13 unit tests on desktop | Need Bouncy Castle or the Android SDK | Not run with the desktop script |
| The app's automated build and checks | GitHub Actions run for commit `1b02067`, 28 November | Passed on GitHub |
| Relay rules hold under simulated load | `simulator/results/summary.md` | Simulation only |
| Bluetooth or Wi-Fi works reliably between real phones | None | Not tested for this document |
