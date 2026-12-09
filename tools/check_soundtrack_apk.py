"""Verify exact private soundtrack assets in an owner APK without extracting them."""
import argparse
import hashlib
import pathlib
import re
import zipfile

def verify(apk, gradle):
    pins = dict(re.findall(r'"(tabletop_0[1-6]\.m4a)"\s+to\s+"([0-9a-f]{64})"', gradle.read_text(encoding="utf-8")))
    expected = {"tabletop_0%d.m4a" % i for i in range(1, 7)}
    if set(pins) != expected:
        raise ValueError("Expected exactly six pinned soundtrack tracks")
    with zipfile.ZipFile(apk) as z:
        entries = [i for i in z.infolist() if i.filename.startswith("assets/soundtrack/") and not i.is_dir()]
        if len(entries) != 6 or {i.filename for i in entries} != {"assets/soundtrack/" + n for n in expected}:
            raise ValueError("Missing, duplicate or unexpected soundtrack assets")
        for entry in entries:
            if entry.compress_type != zipfile.ZIP_STORED:
                raise ValueError("Soundtrack must be stored uncompressed: " + entry.filename)
            with z.open(entry) as stream:
                digest = hashlib.file_digest(stream, "sha256").hexdigest()
            if digest != pins[entry.filename.rsplit("/", 1)[-1]]:
                raise ValueError("Soundtrack checksum mismatch: " + entry.filename)
            print("PASS", entry.filename, entry.file_size, digest)
    print("PASS: exactly six verified offline soundtrack assets")

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("apk", type=pathlib.Path)
    parser.add_argument("--gradle", type=pathlib.Path, default=pathlib.Path(__file__).resolve().parents[1] / "app/build.gradle.kts")
    args = parser.parse_args()
    verify(args.apk, args.gradle)
