#!/usr/bin/env python3
"""Capture redesigned home and all three courses from immutable QA2342."""
import hashlib
import json
import os
from pathlib import Path
import re
import struct
import subprocess
import time
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parents[2]
PKG = "com.playereden.gridmates.crossroads.qa"
ACTIVITY = PKG + "/com.playereden.gridmates.crossroads.MainActivity"
EVIDENCE = ROOT / "qa-evidence"
EVIDENCE.mkdir(exist_ok=True)
SIGNER = "75cc3c896247d71fbd51f7a3ed41f90c8218a8a5a70df8c0f6b494b5cc23d419"
ATLAS = "assets/art/v1/environment_atlas_v2.png"
ATLAS_SHA = "af0763732805ac85c2eba4ac17184c03bd2354248adbd4ad0a7e8264b929a4c1"
BUILDS = [("next", 2342, "b60508a81791e39b3a305bf5870a6fdc5b9f9ba1")]

def call(*args, timeout=120):
    result = subprocess.run(args, text=True, capture_output=True,
                            check=True, timeout=timeout)
    return result.stdout


def adb(*args, timeout=120):
    return call("adb", *args, timeout=timeout)


def sha256(path):
    h = hashlib.sha256()
    with path.open("rb") as source:
        for chunk in iter(lambda: source.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def tree():
    # UIAutomator may report a transient idle-state error without writing a
    # file. Never reuse a stale dump or treat missing XML as a passing check.
    remote = "/sdcard/crossroads-window.xml"
    last_error = None
    for attempt in range(4):
        try:
            adb("shell", "rm", "-f", remote)
            adb("shell", "uiautomator", "dump", remote, timeout=45)
            xml = adb("shell", "cat", remote, timeout=15)
            return ET.fromstring(xml)
        except (subprocess.CalledProcessError, subprocess.TimeoutExpired,
                ET.ParseError) as error:
            last_error = error
            print("UI XML retrieval retry", attempt + 1, repr(error), flush=True)
            time.sleep(2)
    raise AssertionError("Unable to retrieve fresh Android window XML") from last_error


def label_of(node):
    return (node.attrib.get("text", "") + " " +
            node.attrib.get("content-desc", "")).strip()


def touch_bounds(node):
    match = re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",
                         node.attrib.get("bounds", ""))
    if not match:
        return None
    x1, y1, x2, y2 = map(int, match.groups())
    if x2 <= x1 or y2 <= y1:
        return None
    return (str((x1 + x2) // 2), str((y1 + y2) // 2))


def tap_required(label):
    for _ in range(8):
        ui = tree()
        # Do not dismiss application crashes or ANRs.
        # Dismiss only the system's harmless first-use immersive-mode hint,
        # never a crash or ANR, and never a gameplay confirmation.
        for node in ui.iter("node"):
            if (node.attrib.get("resource-id") == "android:id/ok" and
                    node.attrib.get("text", "").strip().lower() == "got it" and
                    node.attrib.get("package") == "android"):
                coords = touch_bounds(node)
                assert coords
                adb("shell", "input", "tap", *coords)
                time.sleep(1)
                break
        else:
            candidates = [
                n for n in ui.iter("node")
                if label.lower() in label_of(n).lower() and touch_bounds(n)
            ]
            if candidates:
                coords = touch_bounds(candidates[-1])
                adb("shell", "input", "tap", *coords)
                time.sleep(2)
                print("Tapped:", label)
                return
        time.sleep(1)
    texts = [label_of(n) for n in tree().iter("node") if label_of(n)]
    raise AssertionError(f"Can't find Android control {label!r}: {texts[-35:]}")


def visible(label):
    return any(label.lower() in label_of(n).lower() for n in tree().iter("node"))


def checkpoint_hash():
    raw = adb("shell", "run-as", PKG, "cat",
              "shared_prefs/crossroads_qa_profile_v1.xml")
    values = {
        n.attrib["name"]: n.text if n.tag == "string" else n.attrib.get("value")
        for n in ET.fromstring(raw) if "name" in n.attrib
    }
    checkpoint = values.get("active_match_checkpoint_v1")
    assert checkpoint, "Fresh installed game didn't create a real match"
    state = json.loads(checkpoint)
    assert state.get("formatVersion") == 1
    assert state["boardId"].startswith("woodland_")
    return hashlib.sha256(checkpoint.encode()).hexdigest()


def capture(name):
    dest = EVIDENCE / f"{name}.png"
    with dest.open("wb") as out:
        subprocess.run(["adb", "exec-out", "screencap", "-p"],
                       stdout=out, check=True, timeout=90)
    data = dest.read_bytes()
    assert len(data) > 40000, f"Tiny/blank screenshot: {dest}"
    assert data[:8] == b"\x89PNG\r\n\x1a\n"
    width, height = struct.unpack(">II", data[16:24])
    assert width >= 320 and height >= 500, (width, height)
    print("Capture", name, width, height, len(data), sha256(dest))
    return {"path": dest.name, "sha256": sha256(dest),
            "width": width, "height": height, "bytes": len(data)}



def verify_build(folder, code, source):
    path = ROOT / "qa-archives" / folder / f"GridMates-Crossroads-QA-{code}.apk"
    receipt = json.loads((path.parent / "GridMates-Crossroads-QA-receipt.json").read_text())
    assert receipt["sha256"] == sha256(path)
    assert receipt["version_code"] == code
    assert receipt["application_id"] == PKG
    assert receipt["channel"] == "public-test-only-qa"
    assert receipt["source_commit"] == source, receipt["source_commit"]
    assert receipt["signer_cert_sha256"] == SIGNER
    sdk = Path(os.environ.get("ANDROID_HOME") or os.environ["ANDROID_SDK_ROOT"])
    signer = sdk / "build-tools/35.0.0/apksigner"
    verified = call(str(signer), "verify", "--print-certs", str(path))
    assert SIGNER in verified.lower(), verified
    with zipfile.ZipFile(path) as archive:
        data = archive.read(ATLAS)
        assert hashlib.sha256(data).hexdigest() == ATLAS_SHA
        assert data[:8] == b"\x89PNG\r\n\x1a\n"
        assert struct.unpack(">II", data[16:24]) == (1024, 1024)
        assert data[24:26] == bytes([8, 6]), "Expected 8-bit RGBA"
    return path, receipt


def launch():
    result = adb("shell", "am", "start", "-W", "-n", ACTIVITY)
    assert "Status: ok" in result, result
    time.sleep(4)


def select_overhead():
    tap_required("Match options")
    if visible("Woven board art: Storybook (QA)"):
        tap_required("Woven board art: Storybook (QA)")
    else:
        assert visible("Woven board art: Overhead (QA)")
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
    time.sleep(2)


def capture_pair(prefix, screens):
    tap_required("Full map")
    time.sleep(2)
    screens[prefix + "_full_map"] = capture(prefix + "_full_map")
    tap_required("Close")
    time.sleep(2)
    screens[prefix + "_live"] = capture(prefix + "_live")



(apk, receipt), = [verify_build(*b) for b in BUILDS]
assert "Success" in adb("install", str(apk))
screens = {}
for name, label, expected_board in [
    ("brookside", "Brookside Dash, Quick", "woodland_brookside_quick"),
    ("woven", "Woven Trail, Classic", "woodland_woven_trail"),
    ("cedarwood", "Cedarwood Expedition, Long", "woodland_cedarwood_long"),
]:
    # Disposable emulator and QA-only package; never operate on owner data.
    adb("shell", "am", "force-stop", PKG)
    assert "Success" in adb("shell", "pm", "clear", PKG)
    launch()
    if name == "brookside":
        assert visible("START RACE")
        screens["home"] = capture("home")
    tap_required(label)
    tap_required("START RACE")
    time.sleep(4)
    saved = checkpoint_hash()
    raw = adb("shell", "run-as", PKG, "cat",
              "shared_prefs/crossroads_qa_profile_v1.xml")
    state = json.loads(next(n.text for n in ET.fromstring(raw)
                            if n.attrib.get("name") == "active_match_checkpoint_v1"))
    assert state["boardId"].startswith(expected_board), state["boardId"]
    capture_pair(name, screens)
    assert checkpoint_hash() == saved
    if name == "brookside":
        tap_required("Player 1,")
        assert visible("TRAVELER 1"), "Traveler details did not open"
        screens["traveler_details"] = capture("traveler_details")
        adb("shell", "input", "keyevent", "KEYCODE_BACK")
        time.sleep(1)
        assert not visible("TRAVELER 1"), "Traveler details did not close"
        assert checkpoint_hash() == saved, "Traveler inspection changed saved match"
    (EVIDENCE / "atlas_v2_review.json").write_text(json.dumps({
        "status": "CAPTURED_FOR_VISUAL_REVIEW",
        "candidate": receipt,
        "apk_atlas_sha256": ATLAS_SHA,
        "screenshots": screens,
        "real_device_accepted": False,
        "human_art_approved": False
    }, indent=2) + "\n")
assert len(screens) == 8
print("UI-14E: home, traveler inspection and six actual board captures; visual approval pending")
