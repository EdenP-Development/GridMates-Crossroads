"""Verify Crossroads V2 archives; optionally stage candidate files outside the runtime."""
import argparse
import hashlib
import io
import json
import re
import zipfile
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[1] / "design/art/imports/v2"
PACKS = [
    ("vegetation", 4, 526931, "691d8a6fed71209ea31ce61bc48cf0f3b5d92b5bb90c7296775488ed8275f551", 0),
    ("ground-obstacles", 16, 1985686, "e8859b02ec8ca7df218909c831b0cc72ceeed10750823cdf02e112244b3cf92f", 0),
    ("structures-travelers", 20, 3283593, "dc6ff2fb6a998b8c426bd3e8d3ef4433fece6a67b46229403372259e1eae4d2b", 10),
    ("essential-ui", 47, 6895840, "e65d81a4cadeb32d54c4c85b2d344129b5f50582bb126a8766d5f1d14d0241a7", 20),
]

def require(ok, message):
    if not ok:
        raise ValueError(message)

def digest(data):
    return hashlib.sha256(data).hexdigest()

def verify(root):
    catalog, images = [], {}
    for pack, count, length, checksum, parts in PACKS:
        if parts:
            expected = [root / pack / f"part-{i:02d}.bin" for i in range(parts)]
            require(set((root / pack).iterdir()) == set(expected), pack + ": part inventory")
            chunks = [p.read_bytes() for p in expected]
            require(all(len(c) == 360000 for c in chunks[:-1]), pack + ": part lengths")
            data = b"".join(chunks)
        else:
            data = (root / (pack + ".zip")).read_bytes()
        require(len(data) == length and digest(data) == checksum, pack + ": archive fingerprint")
        with zipfile.ZipFile(io.BytesIO(data)) as z:
            infos = z.infolist()
            require(len(infos) == count + 1 and sum(x.file_size for x in infos) < 64 * 1024 * 1024, pack + ": archive limits")
            require(all(x.file_size < 8 * 1024 * 1024 for x in infos), pack + ": member limit")
            require(z.testzip() is None, pack + ": CRC")
            manifest = json.loads(z.read("manifest.json"))
            assets = manifest["assets"]
            require(len(assets) == count, pack + ": manifest count")
            names = [a["file"] for a in assets]
            require(len(set(names)) == count and set(z.namelist()) == set(names + ["manifest.json"]), pack + ": member set")
            for a in assets:
                key, name = a["id"], a["file"]
                require(re.fullmatch(r"[a-z0-9_]+", key) and name == key + ".png" and key not in images, pack + ": asset identity")
                raw = z.read(name)
                require(digest(raw) == a["sha256"], key + ": member hash")
                with Image.open(io.BytesIO(raw)) as im:
                    require(im.format == "PNG" and im.mode == "RGBA" and list(im.size) == a["size"] and max(im.size) <= 2048, key + ": image contract")
                    im.load()
                    alpha = im.getchannel("A")
                    bounds = alpha.getbbox()
                    require(bounds is not None and bounds[0] > 0 and bounds[1] > 0 and bounds[2] < im.width and bounds[3] < im.height, key + ": transparent gutter")
                    if "alpha_bounds" in a:
                        require(list(bounds) == a["alpha_bounds"], key + ": alpha bounds")
                images[key] = raw
                catalog.append(dict(a, pack=pack, archive_sha256=checksum, runtime_approved=False))
        print(f"{pack}: {count} verified")
    require(len(images) == 87, "total count")
    return catalog, images

def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument("--source", type=Path, default=ROOT)
    p.add_argument("--stage", type=Path, help="new, non-runtime candidate directory")
    args = p.parse_args()
    catalog, images = verify(args.source)
    if args.stage:
        dest = args.stage.resolve()
        repo = Path(__file__).resolve().parents[1]
        require(not dest.is_relative_to(repo / "app"), "do not stage into Android runtime")
        dest.mkdir(parents=True, exist_ok=False)
        for key, raw in images.items():
            (dest / (key + ".png")).write_bytes(raw)
        (dest / "catalog.json").write_text(json.dumps({"version": 2, "assets": catalog}, indent=2) + "\n", encoding="utf-8")
    print("87 candidates verified; runtime approval separate")

if __name__ == "__main__":
    main()
