# OffGrid 2.0.0 beta

## New since 1.1.7

- Desktop mesh simulator in `simulator/`. It runs the app's relay code on up to 2,000
  simulated phones, with a visual demo, load tests and a comparison of delivery
  methods. It needs only a JDK.
- Resend-until-receipt and flooding delivery, in the simulator only.
- A start-here page, a team contributions table and notes on the Java concepts used.
- A fix for a QR code test that could fail at random.

## The Android app

App features are the same as in 1.1.7. The version is now `2.0.0-beta`, code 200.

## About the APK

This is a debug build from GitHub Actions. It installs as **OffGrid Debug**, beside
any signed release, with its own data and contacts. It cannot update the signed 1.x
releases. A later debug build may only install after removing this one, which deletes
its data.

This release has not had new testing on physical phones.
