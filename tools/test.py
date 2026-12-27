#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Run synthetic gesture and native parser checks without a device."""
from pathlib import Path
import argparse
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
p = argparse.ArgumentParser(description=__doc__)
p.add_argument("--ecj", type=Path, help="Optional ECJ JAR instead of javac")
p.add_argument("--skip-native", action="store_true", help="Skip POSIX native parser test on Windows")
a = p.parse_args()
with tempfile.TemporaryDirectory() as directory:
    d = Path(directory)
    compiler = ["java", "-jar", str(a.ecj.resolve())] if a.ecj else ["javac"]
    subprocess.run([*compiler, "-source", "8", "-target", "8", "-proc:none", "-d", str(d),
                    str(ROOT / "adapter/com/limelight/binding/input/vivopad/VivoGesture.java"),
                    str(ROOT / "tests/FlickReplay.java"), str(ROOT / "tests/DriftReplay.java")], check=True)
    subprocess.run(["java", "-cp", str(d), "FlickReplay"], check=True)
    subprocess.run(["java", "-cp", str(d), "DriftReplay", "new"], check=True)
    if not a.skip_native:
        subprocess.run(["cc", "-O2", "-Wall", "-Wextra", str(ROOT / "tests/test-reader.c"), "-o", str(d / "test-reader")], check=True)
        fixture = """0 3 47 0
0 3 57 1
0 3 53 100
0 3 54 200
0 0 0 0
10 3 47 1
10 3 57 2
10 3 53 300
10 3 54 400
10 0 0 0
15 1 272 1
15 0 0 0
20 1 272 0
20 1 330 0
20 0 0 0
25 0 3 0
26 1 330 0
26 0 0 0
"""
        r = subprocess.run([str(d / "test-reader")], input=fixture, text=True, capture_output=True, check=True)
        expected = ["F 1000 1 100.000 200.000 0", "F 1010 2 200.000 300.000 0",
                    "F 1015 2 200.000 300.000 1", "F 1020 0 0.000 0.000 0",
                    "C", "F 1026 0 0.000 0.000 0"]
        assert r.stdout.splitlines() == expected, r.stdout
        print("Native parser: centroid, button, all-fingers-up, SYN_DROPPED PASS")
