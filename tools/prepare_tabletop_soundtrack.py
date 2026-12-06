"""Reconstruct the owner-approved runtime transfer, following the Sudoku archive recipe."""
import hashlib
import pathlib
import zipfile
import io

root = pathlib.Path(__file__).resolve().parents[1]
source = root / "design/audio/tabletop-transfer"
parts = sorted(source.glob("part-*.bin"))
expected_size = 13548650
part_size = 750000
count = (expected_size + part_size - 1) // part_size
if [p.name for p in parts] != [f"part-{i:02}.bin" for i in range(1, count + 1)]:
    raise ValueError("Incomplete approved Tabletop Strategy runtime transfer")
for index, part in enumerate(parts):
    if part.stat().st_size != min(part_size, expected_size - index * part_size):
        raise ValueError("Incorrect soundtrack transfer part size")
data = b"".join(p.read_bytes() for p in parts)
if len(data) != expected_size or hashlib.sha256(data).hexdigest() != "e8f5c886cedb81881d23a4a8075ed33aa803ff9be77ffa2d58bc276099875fcd":
    raise ValueError("Runtime archive fingerprint mismatch")
with zipfile.ZipFile(io.BytesIO(data)) as archive:
    if archive.testzip() is not None:
        raise ValueError("Runtime ZIP CRC failed")
out = root / "build/tabletop-transfer/runtime.zip"
out.parent.mkdir(parents=True, exist_ok=True)
out.write_bytes(data)
print("Verified approved Tabletop Strategy runtime archive; Gradle verifies individual tracks.")
