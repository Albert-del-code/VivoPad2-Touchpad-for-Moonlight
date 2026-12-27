#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-or-later
"""Apply the Java integration and adapter to a clean upstream v0.1.4 checkout."""
from pathlib import Path
import argparse
import shutil
import subprocess

ROOT = Path(__file__).resolve().parents[1]
parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("upstream", type=Path)
args = parser.parse_args()
target = args.upstream.resolve()
dest = target / "app/src/main/java/com/limelight/binding/input/vivopad"
if dest.exists():
    parser.error("Adapter already exists; use a fresh checkout.")
patches = [ROOT / "patches/android-integration.patch", ROOT / "patches/app-identity.patch"]
subprocess.run(["git", "apply", "--check", *map(str, patches)], cwd=target, check=True)
subprocess.run(["git", "apply", *map(str, patches)], cwd=target, check=True)
shutil.copytree(ROOT / "adapter/com/limelight/binding/input/vivopad", dest)
print("Adapter and integration applied. Review the diff before building.")
