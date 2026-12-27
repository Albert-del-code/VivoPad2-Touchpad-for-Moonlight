#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Local ADB install/activation for the locally signed VivoPad2 edition."""
from pathlib import Path
import argparse
import re
import subprocess
import sys
import time

PKG = "com.limelight.vivopad2edition"
BASE = Path(__file__).resolve().parent

def adb(*args, capture=False, check=True):
    return subprocess.run(["adb", *map(str, args)], check=check, text=True,
                          stdout=subprocess.PIPE if capture else None,
                          stderr=subprocess.PIPE if capture else None)

def activation(push=True):
    user = adb("shell", "am", "get-current-user", capture=True).stdout.strip()
    if not re.fullmatch(r"\d+", user):
        raise RuntimeError("Could not identify current tablet user.")
    auth = f"/storage/emulated/{user}/Android/data/{PKG}/files/vivopad-auth"
    adb("shell", "am", "start", "-n", PKG + "/com.limelight.PcView")
    for _ in range(15):
        if adb("shell", "test", "-r", auth, check=False).returncode == 0:
            break
        time.sleep(1)
    else:
        raise RuntimeError("Auth file is unavailable. Open the newly installed app and leave it unlocked.")
    adb("shell", "pkill", "-x", "vivopad-reader", check=False, capture=True)
    if push:
        reader = BASE / "vivopad-reader"
        if not reader.is_file():
            raise RuntimeError("Missing locally built reader. Run this from the dist directory.")
        adb("push", reader, "/data/local/tmp/vivopad-reader")
        adb("shell", "chmod", "700", "/data/local/tmp/vivopad-reader")
    adb("shell", "/data/local/tmp/vivopad-reader", "--daemon", auth)
    time.sleep(1)
    adb("shell", "pidof", "vivopad-reader")
    print("Reader ready. Start streaming Desktop. Confirm RAW CONNECTED with check.")

def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("action", choices=("install", "activate", "stop", "check"))
    a = parser.parse_args()
    adb("get-state")
    if a.action == "install":
        apk = BASE / "Moonlight-VivoPad2.apk"
        if not apk.is_file():
            raise RuntimeError("Missing locally built APK. Run this from the dist directory.")
        adb("shell", "am", "force-stop", PKG, check=False)
        adb("install", "-r", apk)
        activation()
    elif a.action == "activate":
        activation()
    elif a.action == "stop":
        adb("shell", "pkill", "-x", "vivopad-reader", check=False)
        print("Local reader stopped; apps and pairing data are unchanged.")
    elif a.action == "check":
        adb("shell", "pidof", "vivopad-reader", check=False)
        res = adb("logcat", "-d", "-s", "VivoRawBridge:I", "*:S", capture=True, check=False)
        lines = [s for s in res.stdout.splitlines() if "RAW CONNECTED:" in s or "RAW DISCONNECTED:" in s]
        print(lines[-1] if lines else "No connection status yet. Enter a Desktop stream.")

if __name__ == "__main__":
    try:
        main()
    except (subprocess.CalledProcessError, OSError, RuntimeError) as exc:
        print("Action failed:", exc, file=sys.stderr)
        sys.exit(1)
