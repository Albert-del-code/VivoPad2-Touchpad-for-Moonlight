# vivo Pad2 Touchpad for Moonlight

[简体中文](README.zh-CN.md) · [Build guide](BUILD.md) · [Changelog](CHANGELOG.md)

This patch adds two-finger scrolling, right-click and drag gestures to [Moonlight for Android](https://github.com/moonlight-stream/moonlight-android) on the vivo Pad2. The Android client handles the gestures locally and sends mouse events to your existing [Sunshine](https://github.com/LizardByte/Sunshine) host.

The only supported hardware is the **vivo Pad2 with the vivo Smart Keyboard 2** (`245a:8276`). Tested on OriginOS (Android 15) with a Windows 11 Home host.

> [!IMPORTANT]
> The touchpad reader runs through ADB without root. After each tablet reboot, reconnect the tablet to a computer and activate the reader again. You can unplug the USB cable once the reader is running.

## Installation

This repository ships source and patches only. Follow the [build guide](BUILD.md) to patch [Moonlight Touchpad Edition v0.1.4](https://github.com/wyc0820/moonlight-touchpad-edition/releases/tag/v0.1.4-touchpad), sign the APK and compile `vivopad-reader`. The patched client installs alongside the original Moonlight app.

1. Install Python 3 and [Android Platform-Tools](https://developer.android.com/tools/releases/platform-tools) on your computer. Check that `adb devices` runs in your terminal.
2. Enable USB debugging on the tablet, connect it over USB and authorize the computer. The tablet should appear in `adb devices` with the status `device`.
3. Run the install command below from the generated `dist/` directory. The installer also starts the reader.
4. Pair the patched client with your PC and start a **Desktop** stream. Run the connection check and look for `RAW CONNECTED` before testing gestures.

| Task | Windows | macOS / Linux |
| --- | --- | --- |
| Install or update | `Install.cmd` | `python3 device.py install` |
| Activate after reboot | `Activate.cmd` | `python3 device.py activate` |
| Check connection | `Check.cmd` | `python3 device.py check` |
| Stop the reader | `Stop.cmd` | `python3 device.py stop` |

Keep the signing key from your first build. Android requires the same key for updates.

## Gestures

| Touchpad input | Desktop action |
| --- | --- |
| Move one finger | Move the pointer |
| Tap with one or two fingers | Left-click or right-click, respectively |
| Press and drag, or double-tap and drag without lifting on the second tap | Move a window or select text |
| Slide two fingers vertically or horizontally | Scroll along that axis |
| Flick with two fingers and lift | Keep scrolling until the motion slows to a stop. Touch again to stop immediately. |

## Why a separate reader?

On this keyboard, Moonlight can interpret a two-finger scroll as a left-button drag. Even when scrolling works, one finger often lands or lifts slightly before the other. Those brief moments of single-finger motion can move the pointer out of the window after a few swipes.

[`vivopad-reader`](native/vivopad-reader.c) reads contact counts, positions and button state directly from the touchpad. [`VivoGesture`](adapter/com/limelight/binding/input/vivopad/VivoGesture.java) buffers the first 34 ms of pointer motion to allow a second finger to land. Once scrolling starts, lifting one finger before the other leaves the pointer in place.

The reader matches only the keyboard listed above. If the Android shell cannot read its touchpad, the client falls back to standard mouse input. See [Security](SECURITY.md) for details.

## License

Based on [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) and [wyc0820/moonlight-touchpad-edition](https://github.com/wyc0820/moonlight-touchpad-edition). Licensed under [GPL-3.0](LICENSE).
