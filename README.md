# VivoPad2 Touchpad for Moonlight

[简体中文](README.zh-CN.md) · GPL-3.0

A small, unofficial Android-client adapter for using the vivo Pad2 magnetic keyboard with Moonlight/Sunshine. It is intended for desktop productivity as well as streaming: editing documents, browsing, selecting text and dragging windows without carrying a separate mouse.

The v2.6 gesture engine was tested on a vivo Pad2 with the vivo Smart Keyboard 2 and OriginOS (Android 15). It is a compatibility layer, **not** a replacement for OriginOS's system touchpad driver, and not affiliated with vivo, Moonlight, or Sunshine.

## Features

- Single-finger cursor movement, tap/click and physical press-and-drag.
- Two-finger right click and vertical/horizontal scrolling.
- Double-tap-and-hold dragging.
- Velocity-sensitive scrolling: slow scrolling remains precise; quick flicks accelerate and coast with bounded exponential decay. A new touch cancels inertia.
- Two-finger scrolling suppresses cursor movement once the gesture is recognized.
- Uses the device's reported coordinate bounds and display rotation; optional manual rotation override.
- Keeps the original client's streaming/codec/network behavior. No subscription or separate Windows input daemon.

## Compatibility

| Component | Status |
| --- | --- |
| vivo Pad2 + vivo Smart Keyboard 2 (VID 245a / PID 8276) | Tested on the original device |
| OriginOS / Android 15 with ADB shell access to the exact touchpad | Tested |
| Sunshine + Windows 11 Home | Tested |
| Other tablets, keyboards, Android versions or remote hosts | Unverified |

The raw reader matches the known vendor/product and exact touchpad name, checks multitouch capability, and opens the input node read-only. It intentionally does **not** scan arbitrary keyboards for events, request root, change SELinux, or grab the device. Unsupported hardware must be explicitly reviewed and added to both device matchers; do not disable matching to make a device work. If the OS forbids shell access to the touchpad, the raw mode is unavailable. Normal Moonlight input handling remains available.

## Installation

This initial public project is **source-only**. Build a local APK and reader following [BUILD.md](BUILD.md). We do not redistribute the private test APK, upstream donation images, user recordings, or signing credentials.

1. Install [Sunshine](https://github.com/LizardByte/Sunshine) on the host and ensure it works with Moonlight.
2. Enable USB debugging on your own tablet; connect it by USB and authorize your computer. Install Android SDK Platform-Tools and Python 3. Use only a trusted computer.
3. Follow the build guide. In the resulting `dist/` folder, on Windows run `Install.cmd`, or on any platform run `python device.py install` (use `python3` when appropriate).
4. Start the custom Moonlight app. Manually add your own host address, and pair once using the PIN shown by Moonlight and Sunshine's pairing page. The independent app ID is `com.limelight.vivopad2edition`. Your other Moonlight app is not removed.
5. Open Desktop and run `Check.cmd` or `python device.py check`. **RAW CONNECTED** indicates the exact-device raw path is active. Test gestures before unplugging USB.
6. After tablet reboot, reconnect USB and execute `Activate.cmd` or `python device.py activate`. To stop the raw reader, run `Stop.cmd` or `python device.py stop`.

Use the same local signing key for subsequent upgrades to preserve pairing. Do not uninstall existing apps just to fix a signature mismatch; a differently signed copy cannot replace an existing installation. Only one raw-reader instance can be active.

For access away from home, use a trusted private network (such as Tailscale). This project never includes a fixed host IP or requires opening Sunshine ports to the public Internet.

## How it works

```text
Known physical multitouch device
  -> local shell reader (read-only evdev, exact device only)
  -> authenticated 127.0.0.1 loopback connection
  -> Android gesture state machine
  -> Moonlight high-resolution wheel and mouse events
  -> Sunshine host
```

The reader obtains bounds and reports coherent contact-centroid frames. The adapter forwards gestures only in the focused stream. Touchpad gestures are independent of video bitrate or the host's remote-access software. Browser and desktop applications implement their own scrolling animation, so the visual result may differ from native tablet apps.

## Repository layout

- `adapter/`: v2.6 gesture engine and Android integration classes.
- `native/`: read-only local device reader.
- `patches/`: source integration and independent APK identity.
- `tools/`: local build, source patching and ADB helpers.
- `scripts/`: Windows entry points.
- `tests/`: synthetic checks and optional replay utilities.

See [BUILD.md](BUILD.md), [SECURITY.md](SECURITY.md) and [CHANGELOG.md](CHANGELOG.md).

## Credits and license

Based on [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) and the [Moonlight Touchpad Edition v0.1.4 fork by wyc0820](https://github.com/wyc0820/moonlight-touchpad-edition/releases/tag/v0.1.4-touchpad). Thanks to their contributors. This repository publishes the changes and build instructions under [GPL-3.0](LICENSE), preserving upstream notices. For a locally built APK, the exact upstream release plus the patches and build scripts are needed to reconstruct the modified program; anyone who redistributes a binary must also satisfy the corresponding-source requirements and all applicable third-party notices. No upstream payment QR code or binary is included here.
