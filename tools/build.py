#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Assemble the scoped adapter against a pinned, locally supplied upstream APK.
No downloads, no device changes, no signing secrets on the command line.
"""
from pathlib import Path
import argparse
import hashlib
import shutil
import subprocess
import sys
import tempfile

ROOT = Path(__file__).resolve().parents[1]
EXPECTED_SHA = "19efc7c4194ffd925e83d3455a1a7afff9c78a72a34aed53e5a232370be1b7f3"

def run(*args):
    subprocess.run([str(x) for x in args], check=True)

def existing(path):
    p = Path(path).expanduser().resolve()
    if not p.exists():
        raise argparse.ArgumentTypeError(f"Not found: {p}")
    return p

def executable(path):
    p = Path(path)
    if sys.platform == "win32" and p.with_suffix(".exe").exists():
        return p.with_suffix(".exe")
    return p

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--base-apk", type=existing, required=True)
    p.add_argument("--apktool", type=existing, required=True, help="Apktool 2.12.1 JAR")
    p.add_argument("--android-jar", type=existing, required=True, help="SDK platform android-35/android.jar")
    p.add_argument("--build-tools", type=existing, required=True, help="Android SDK build-tools directory")
    p.add_argument("--keystore", type=existing, required=True, help="Your own signing keystore; password is prompted privately by apksigner")
    p.add_argument("--ecj", type=existing, help="Optional ECJ JAR; otherwise use javac from JDK")
    p.add_argument("--zig", default="zig", help="Zig executable (ARM64 native reader)")
    p.add_argument("--out", type=Path, default=ROOT / "dist")
    a = p.parse_args()
    if hashlib.sha256(a.base_apk.read_bytes()).hexdigest() != EXPECTED_SHA:
        p.error("Unsupported base APK checksum. Get the exact v0.1.4-touchpad release from the upstream author. Do not patch arbitrary APKs.")
    out = a.out.expanduser().resolve()
    out.mkdir(parents=True, exist_ok=True)
    d8 = a.build_tools / "lib" / "d8.jar"
    apksigner = a.build_tools / "lib" / "apksigner.jar"
    zipalign = executable(a.build_tools / "zipalign")
    for tool in (d8, apksigner, zipalign):
        if not tool.is_file():
            p.error(f"Missing build tool: {tool}")
    with tempfile.TemporaryDirectory(prefix="vivopad-build-") as tmp:
        w = Path(tmp)
        decoded, compiled, dex = [w / n for n in ("decoded", "compiled", "dex")]
        compiled.mkdir()
        dex.mkdir()
        run("java", "-jar", a.apktool, "d", "-r", "-f", a.base_apk, "-o", decoded)
        run(sys.executable, ROOT / "tools/patch_apk_smali.py", decoded)
        run(sys.executable, ROOT / "tools/patch-v2.py", decoded)
        built = w / "patched.apk"
        run("java", "-jar", a.apktool, "b", decoded, "-o", built)
        adapter_sources = sorted((ROOT / "adapter").rglob("*.java"))
        stub = ROOT / "tools/stub/com/limelight/nvstream/NvConnection.java"
        compiler = ["java", "-jar", a.ecj] if a.ecj else ["javac"]
        run(*compiler, "-source", "8", "-target", "8", "-proc:none", "-cp", a.android_jar,
            "-d", compiled, stub, *adapter_sources)
        classes = sorted((compiled / "com/limelight/binding/input/vivopad").glob("*.class"))
        run("java", "-cp", d8, "com.android.tools.r8.D8", "--release", "--min-api", "21",
            "--lib", a.android_jar, "--classpath", compiled, "--output", dex, *classes)
        unsigned, parallel, aligned = [w / n for n in ("unsigned.apk", "parallel.apk", "aligned.apk")]
        run(sys.executable, ROOT / "tools/repack.py", a.base_apk, built, dex / "classes.dex", unsigned)
        run(sys.executable, ROOT / "tools/parallel-package.py", unsigned, parallel)
        run(zipalign, "-P", "16", "-f", "4", parallel, aligned)
        signed = w / "Moonlight-VivoPad2.apk"
        # apksigner asks for the keystore password without revealing it in process arguments.
        run("java", "-jar", apksigner, "sign", "--ks", a.keystore,
            "--v4-signing-enabled", "false", "--out", signed, aligned)
        run("java", "-jar", apksigner, "verify", "--print-certs", signed)
        run(zipalign, "-c", "-P", "16", "4", signed)
        reader = w / "vivopad-reader"
        run(a.zig, "cc", "-target", "aarch64-linux-musl", "-static", "-O2", "-s",
            ROOT / "native/vivopad-reader.c", "-o", reader)
        for src in (signed, reader):
            shutil.copy2(src, out / src.name)
        for script in (ROOT / "scripts").glob("*.cmd"):
            shutil.copy2(script, out / script.name)
        shutil.copy2(ROOT / "tools/device.py", out / "device.py")
        print(f"Built local installation files in {out}")
        print("SHA-256:", hashlib.sha256((out / "Moonlight-VivoPad2.apk").read_bytes()).hexdigest())

if __name__ == "__main__":
    main()
