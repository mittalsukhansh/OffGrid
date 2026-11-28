# OffGrid 1.1.6 experimental

- Share signed contact links through WhatsApp and other Android share targets.
  Copy a received link into Add contact or share its text to OffGrid.
- Choose photos and videos with Android's picker and per-item access.
- Block identities on this phone or limit incoming messages to added contacts.
- Export encrypted chat history and available media as a separate archive.
  Restore the matching identity first and stop the mesh.
- Recover from missing Bluetooth state broadcasts and retry GATT registration.
  Ignore callbacks from closed transport sessions after restart.

Room schema 7 and wire protocol 5 remain compatible with the preceding release.
The isolated TLS session prototype lives in the repository for review. Physical
radio recovery and WhatsApp behavior still need device checks.
