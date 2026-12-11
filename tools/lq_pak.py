#!/usr/bin/env python3
"""LibreQuake PAK dosyalarini TyrQuake icin hazirlar.

- gfx/colormap.lmp 16384 bayt geliyor; orijinal Quake'te sonunda 1 bayt daha
  (parlak renk sayisi, 32) var ve TyrQuake 16385 bayt istiyor. Bu bayti ekler.
- TyrQuake'in kullanmadigi buyuk dosyalari (modern motorlar icin yuksek
  cozunurluklu dokular, .lit/.ent vb.) istenirse atar, boylece uygulama kuculur.

Kullanim: lq_pak.py giris.pak cikis.pak [--strip]
"""
import struct
import sys

# TyrQuake'in hic okumadigi uzantilar (yalniz modern motorlar kullanir)
STRIP_EXT = (".tga", ".png", ".jpg", ".jpeg", ".dds", ".ktx", ".ent", ".vis", ".rtlights",
             ".shader", ".mtr", ".fmf", ".md3", ".iqm", ".skin", ".loc", ".cfg.fte")
STRIP_DIRS = ("textures/", "gfx/env/", "progs/glow_", "particles/", "scripts/",
              "shaders/", "glsl/", "hlsl/")


def read_pak(path):
    with open(path, "rb") as f:
        data = f.read()
    magic, off, ln = struct.unpack_from("<4sii", data, 0)
    if magic != b"PACK":
        raise SystemExit(path + ": PAK degil")
    files = []
    for i in range(ln // 64):
        name, pos, size = struct.unpack_from("<56sii", data, off + i * 64)
        name = name.split(b"\0")[0].decode("latin-1")
        files.append((name, data[pos:pos + size]))
    return files


def keep(name, strip):
    if not strip:
        return True
    low = name.lower()
    if low.endswith(STRIP_EXT):
        return False
    return not any(low.startswith(d) for d in STRIP_DIRS)


def main():
    src, dst = sys.argv[1], sys.argv[2]
    strip = "--strip" in sys.argv
    files = read_pak(src)
    out = []
    dropped = 0
    for name, blob in files:
        if not keep(name, strip):
            dropped += len(blob)
            continue
        if name.lower() == "gfx/colormap.lmp" and len(blob) == 16384:
            blob = blob + bytes([32])
            print("colormap.lmp duzeltildi (16385 bayt)")
        out.append((name, blob))
    body = bytearray()
    table = bytearray()
    pos = 12
    for name, blob in out:
        nb = name.encode("latin-1")
        if len(nb) > 55:
            raise SystemExit("isim cok uzun: " + name)
        table += struct.pack("<56sii", nb, pos, len(blob))
        body += blob
        pos += len(blob)
    with open(dst, "wb") as f:
        f.write(struct.pack("<4sii", b"PACK", pos, len(table)))
        f.write(body)
        f.write(table)
    print("%s: %d dosya, %.1f MB (%.1f MB atildi)" % (dst, len(out), pos / 1048576, dropped / 1048576))


if __name__ == "__main__":
    main()
