#!/usr/bin/env python3
"""Verify the installed APKs and capture setup for an OffGrid field test."""
import argparse
import datetime
import hashlib
import json
import re
import subprocess
import tempfile
from pathlib import Path

PACKAGE = "io.github.mittalsukhansh.offgrid"
TESTS = {
    "AB": ["qr-profile", "whatsapp-link", "full-id", "gallery-photo",
           "ble-gatt", "ble-coc", "wifi-direct", "radio-recovery"],
    "ABC": ["relay-control-with-b-off", "relay-ab-c", "relay-screen-off"],
}


def digest(path):
    hasher = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            hasher.update(chunk)
    return hasher.hexdigest()


def adb(serial, *args):
    return subprocess.run(
        ["adb", "-s", serial, *args], check=True, capture_output=True,
        text=True, timeout=45
    ).stdout.strip()


def inspect_phone(label, serial, expected_hash):
    def prop(name):
        return adb(serial, "shell", "getprop", name)

    if any(prop(name) == "1" for name in ("ro.kernel.qemu", "ro.boot.qemu")):
        raise ValueError(f"Phone {label} is an emulator")
    api = int(prop("ro.build.version.sdk"))
    if api < 26:
        raise ValueError(f"Phone {label} uses API {api}. OffGrid requires API 26 or newer")
    parts = adb(serial, "shell", "pm", "path", PACKAGE).splitlines()
    if len(parts) != 1 or not re.fullmatch(r"package:/[^\s]+\.apk", parts[0]):
        raise ValueError(f"Install the standalone OffGrid release APK on phone {label}")
    with tempfile.TemporaryDirectory(prefix="offgrid-field-") as tmp:
        installed = Path(tmp) / "installed.apk"
        adb(serial, "pull", parts[0].removeprefix("package:"), str(installed))
        if digest(installed) != expected_hash:
            raise ValueError(f"Phone {label} has a different APK from --apk")
    return {"label": label, "model": prop("ro.product.model"),
            "manufacturer": prop("ro.product.manufacturer"), "api": api,
            "android": prop("ro.build.version.release"), "installedApkMatches": True}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--phone", action="append", required=True, metavar="LABEL=ADB_SERIAL")
    parser.add_argument("--apk", type=Path, required=True, help="Published standalone APK")
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    devices = {}
    for item in args.phone:
        label, sep, serial = item.partition("=")
        if not sep or label not in "ABC" or len(label) != 1 or label in devices or not serial or serial in devices.values():
            parser.error("Use distinct phones labelled A and B, with C for a relay test")
        devices[label] = serial
    labels = "".join(sorted(devices))
    if labels not in TESTS:
        parser.error("Provide phones A and B, or A, B and C")

    try:
        expected = digest(args.apk)
    except OSError:
        parser.error("Cannot read the specified APK")
    phones = []
    for label in labels:
        try:
            phones.append(inspect_phone(label, devices[label], expected))
        except ValueError as error:
            parser.error(str(error))
        except (subprocess.SubprocessError, OSError):
            parser.error(f"Could not inspect phone {label}. Check adb authorization and APK installation")
    cases = TESTS["AB"] + (TESTS["ABC"] if labels == "ABC" else [])
    report = {"schema": 2, "capturedUtc": datetime.datetime.now(datetime.timezone.utc).isoformat(),
              "apkSha256": expected, "phones": phones, "status": "SETUP_ONLY_NOT_TESTED",
              "results": [{"case": case, "outcome": "NOT_RUN", "observations": ""} for case in cases]}
    args.output.parent.mkdir(parents=True, exist_ok=True)
    try:
        with args.output.open("x", encoding="utf-8") as out:
            json.dump(report, out, indent=2)
            out.write("\n")
    except FileExistsError:
        parser.error("Output already exists. Choose a new file to preserve the earlier record")
    print(f"Wrote verified setup to {args.output}. Field cases are marked NOT_RUN.")


if __name__ == "__main__":
    main()
