# Build and test

## Reproducible local APK adaptation

Obtain source and APK **from the original author**: [wyc0820/moonlight-touchpad-edition v0.1.4-touchpad](https://github.com/wyc0820/moonlight-touchpad-edition/releases/tag/v0.1.4-touchpad).

The exact supported upstream APK SHA-256 is:

```text
19efc7c4194ffd925e83d3455a1a7afff9c78a72a34aed53e5a232370be1b7f3
```

The build script refuses other APKs. This is a scoped build-time patch of an open-source app, not a generic APK patcher. It preserves upstream native streaming components; existing upstream content in your locally obtained APK is not ours. Review upstream notices before redistributing anything.

Prerequisites: Python 3.9+, JDK 17 or 21 (or ECJ 3.39.0), [Apktool 2.12.1](https://apktool.org/), Android SDK Platform 35 and Build Tools 35 (D8, zipalign, apksigner), Zig with ARM64 Linux musl support. The tablet's architecture must be ARM64. The repository contains no downloads of these tools. Install them separately from their official sources.

Store a private keystore outside this repository (do not reuse a key distributed with somebody else's APK):

```sh
keytool -genkeypair -keystore vivopad-local.jks -alias vivopad-local -keyalg RSA -keysize 2048 -validity 10000
```

Run the local builder, replacing the example paths with your own (the command is one line):

```sh
python tools/build.py --base-apk upstream.apk --apktool apktool.jar --android-jar /path/to/android-35/android.jar --build-tools /path/to/build-tools/35.0.0 --keystore /private/vivopad-local.jks
```

Optional: `--ecj /path/to/ecj.jar` instead of javac; `--zig /path/to/zig`; `--out /path/to/dist`. The signing tool prompts privately for the password. Never embed a password or private key in code, CI logs, or git. Build outputs: `dist/Moonlight-VivoPad2.apk`, `dist/vivopad-reader`, and the install helpers. Use the same key to update the independent package.

The builder decodes only the pinned local APK, applies the two smali integration scripts, compiles the three adapter classes (the NvConnection stub is **not** included in the final DEX), packs the adapter, changes the app ID and label, aligns and signs, and compiles the local reader. The upstream binary is not stored in this repo.

## Build from Java source instead

Clone the upstream fork at the exact version, including its submodules, using the original author's repository. From this repo run:

```sh
python tools/apply-source.py /path/to/moonlight-touchpad-edition
```

The script checks the patch context and stops before writing when the source does not match. Then follow upstream Android Studio/Gradle build instructions for the **nonRoot** release flavor (including SDK/NDK and submodule dependencies). The integration patch was checked against the exact upstream source; full Gradle build was not tested in the release environment. The local APK builder is the validated build path. Compile `native/vivopad-reader.c` separately:

```sh
zig cc -target aarch64-linux-musl -static -O2 -s native/vivopad-reader.c -o vivopad-reader
```

If you prefer less/more acceleration, the two bounded speed parameters `SCROLL_MAX_MULTIPLIER` and the rate cap in `VivoGesture.startFling` are build-time customization points. Start with the verified v2.6 defaults (6.0 and 22.0); changes require rebuilding and regression tests. Contact thresholds, tap handling, and button balancing should not be tuned without tests.

## Regression tests

Run the synthetic tests with a JDK (these deliberately do not require personal recordings):

```sh
python tools/test.py
```

On Windows use `python tools/test.py --skip-native` when no POSIX C compiler is available. If using ECJ, pass `--ecj /path/to/ecj.jar`. The published snapshot passed the synthetic Java gesture and native parser tests, and a complete local APK build with signature and alignment verification using a temporary test key. The new public package has not been re-tested on physical hardware; no additional hardware compatibility is claimed.

The optional replay programs accept locally collected authorized data. Do not commit anyone's raw recordings, screenshots, personal IP addresses, or credentials. See the Java test source for their input format.

For a new device model, open an issue with tablet/keyboard model, OS, sanitized VID/PID, whether the shell can open its exact multitouch input node, and gestures observed. Do not attach raw keyboard events or full device dumps. Device support must preserve exact matching in the Java and C paths; unsupported devices use the existing client's behavior.
