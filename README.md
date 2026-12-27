# VivoPad2 Touchpad for Moonlight

[简体中文](README.zh-CN.md)

I bought a magnetic keyboard for my vivo Pad2 so I could leave my laptop at home and work through Moonlight. Streaming worked fine, and so did the keyboard. The touchpad was a different story: two-finger scrolling selected text instead, and dragging was unreliable.

This is the fix I ended up with, based on Moonlight Touchpad Edition. It reads the touchpad's raw input events and handles the gestures on the Android side. There's nothing extra to install on the Windows side besides Sunshine.

## What works

- Cursor movement, left click and two-finger right click
- Press-and-drag and double-tap-and-drag
- Horizontal and vertical two-finger scrolling without cursor drift after the scroll is recognized
- Slow, precise scrolling and faster flicks with inertia (touch again to stop)

## Tested on

- vivo Pad2, OriginOS (Android 15)
- vivo Smart Keyboard 2 (`245a:8276`)
- Windows 11 Home running Sunshine

Other tablets and keyboards haven't been tested. The reader only opens the known touchpad, and the Android shell must have read access to it. No root or SELinux changes are needed on my setup.

## Getting started

There is no prebuilt APK here yet. Follow [BUILD.md](BUILD.md) to build the APK and native reader from the pinned upstream release and sign the APK with your own key.

1. Install [Sunshine](https://github.com/LizardByte/Sunshine) on your PC. On the computer you'll use to set up the tablet, install ADB (Android Platform-Tools) and Python 3.
2. Enable USB debugging on the tablet and authorize that computer.
3. Open `dist/`, then run `Install.cmd` on Windows, or `python3 device.py install` on macOS/Linux.
4. Open the new Moonlight app, pair with your PC and start a Desktop stream.
5. Run `Check.cmd` (or `python3 device.py check`). Once it reports `RAW CONNECTED` and the gestures work, unplug the USB cable.

After a tablet reboot, reconnect USB and run `Activate.cmd` or `python3 device.py activate`. Use `Stop.cmd` or `python3 device.py stop` to stop the reader.

The modified client can coexist with the original Moonlight app. Keep the same signing key when updating it, or Android won't let you install the update over the existing app.

## More

The gesture logic is in [`adapter/`](adapter/) and the native input reader is in [`native/`](native/). If you want to add support for another keyboard, start with [BUILD.md](BUILD.md) and [SECURITY.md](SECURITY.md). Issues with your tablet model, Android version and keyboard VID/PID are welcome; please don't post raw keyboard logs.

Based on [Moonlight Android](https://github.com/moonlight-stream/moonlight-android) and [Moonlight Touchpad Edition v0.1.4 by wyc0820](https://github.com/wyc0820/moonlight-touchpad-edition/releases/tag/v0.1.4-touchpad). Thanks to both projects. Licensed under [GPL-3.0](LICENSE).
