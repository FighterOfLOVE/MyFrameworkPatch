#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Pack one or more BMP files into Unisoc logo.bin (GZ multi-frame)."""
import argparse
import gzip
import os
import struct
import sys
import tempfile

# logo partition is 8MB; keep packed payload under that with margin
MAX_LOGO_IMG_SIZE = 7 * 1024 * 1024


def pack_bmps(bmp_paths, out_path):
    frames = []
    with tempfile.TemporaryDirectory() as tmp:
        for i, src in enumerate(bmp_paths):
            gz_path = os.path.join(tmp, "%02d.bmp.gz" % i)
            with open(src, "rb") as fin, gzip.open(gz_path, "wb") as fout:
                fout.write(fin.read())
            with open(gz_path, "rb") as f:
                frames.append(f.read())

    total = sum(len(f) for f in frames)
    if total > MAX_LOGO_IMG_SIZE:
        raise SystemExit(
            "error: packed size %d exceeds MAX %d" % (total, MAX_LOGO_IMG_SIZE)
        )

    with open(out_path, "wb") as out:
        out.write(struct.pack("<BBH", ord("G"), ord("Z"), len(frames)))
        for _ in range(5):
            out.write(struct.pack("<I", 0))
        for data in frames:
            out.write(struct.pack("<I", len(data)))
        for data in frames:
            out.write(data)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("-i", "--input", required=True, help="BMP file or directory of BMPs")
    ap.add_argument("-o", "--output", required=True, help="output logo.bin path")
    ap.add_argument(
        "--frames",
        type=int,
        default=4,
        help="if input is a single BMP, replicate to N frames (default 4; bootloader uses index)",
    )
    args = ap.parse_args()

    if os.path.isdir(args.input):
        bmps = sorted(
            os.path.join(args.input, f)
            for f in os.listdir(args.input)
            if f.lower().endswith(".bmp")
        )
        if not bmps:
            raise SystemExit("no bmp in %s" % args.input)
    else:
        if not os.path.isfile(args.input):
            raise SystemExit("input not found: %s" % args.input)
        bmps = [args.input] * max(1, args.frames)

    os.makedirs(os.path.dirname(os.path.abspath(args.output)) or ".", exist_ok=True)
    pack_bmps(bmps, args.output)
    print("mk_ota_logo: wrote %s from %d frame(s), first=%s" % (args.output, len(bmps), bmps[0]))


if __name__ == "__main__":
    main()
