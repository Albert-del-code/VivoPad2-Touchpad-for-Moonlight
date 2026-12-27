# Changelog

## v2.6 (initial public source snapshot)

- Fine-tuned the accelerated wheel response of v2.5: maximum gain 7 → 6; inertia rate cap 25 → 22. Bounded 1050 ms coast; slow motion and single-finger/drag behavior unchanged.
- v2.6 was accepted in a real vivo Pad2 + Smart Keyboard 2 remote desktop test. Offline recorded input replay verified no movement for completed two-finger gestures and unchanged single-finger/button events. Other device models are untested.
- The public adaptation removes verbose fallback event logging and provides a pinned local build script, a source integration patch, generic install/activation/stop helpers, bilingual documentation and synthetic tests. The public build procedure is checked separately; the private test APK is not distributed.
- The source-only project contains no private signing keys, device logs, diagnostic recordings, payment QR images or fixed host address.

## Earlier iterations

- v2.5: velocity-sensitive scrolling, improved staggered-release handling, two-finger rejoin without centroid jump, longer bounded inertia.
- v2.4: guard against initial one-finger movement during two-finger gesture; exact-device raw reader authentication and independent app identity.
- v2.0–2.3: raw multitouch bridge, button and drag behavior, variable scroll gain and early scroll response.
