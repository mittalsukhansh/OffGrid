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

Install `offgrid-2.0.0-beta.apk` over the signed 1.1.7 release to keep your
identity, contacts and chat history. The beta uses the same release signing
certificate and application ID. The desktop simulator runs separately from the APK.

The signed 1.1.7 to 2.0.0-beta emulator upgrade is verified before release. Physical radio and three-phone reliability still need field tests.
