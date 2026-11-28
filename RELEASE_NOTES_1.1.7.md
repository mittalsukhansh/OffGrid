# OffGrid 1.1.7 experimental

- Conversations show names, avatars, message previews, time and unread counts.
- Broadcast lives in the chat list. New chat opens the contact picker.
- My profile groups the avatar, name, QR, share link, full ID and contact details.
- Six original illustrated avatars can be shared in signed profiles. The compatible
  link in Contact details carries keys and name for older versions.
- Add contacts by QR, link or full ID. ID entry waits for authenticated discovery
  if the keys are unavailable. Fingerprint verification remains a separate action.

Install over your existing signed APK. The mesh packet format and Room schema
remain compatible. The new profile QR and link can carry an avatar, and older
versions need the compatible link instead.
