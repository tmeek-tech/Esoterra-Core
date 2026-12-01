#!/usr/bin/env python3
"""Lay out the Ponder audit's screenshots a sheet per scene, to look over every scene at a glance.

Run a dev client with ``./gradlew runClient -PponderAudit=shots`` (see src/gametest/.../client/PonderAudit.java) and
join a world; it saves a shot of each scene at each keyframe and at its end to run/ponder-audit/shots. Then:

    python3 tools/ponder_sheets.py [run/ponder-audit] [out dir] [--cols 3] [--width 640]

writes one PNG per scene (frames in order, each labelled with its frame and tick) to <out dir>, by default
run/ponder-audit/sheets.
"""
import argparse
import os
import sys

from PIL import Image, ImageDraw


def main(argv):
    parser = argparse.ArgumentParser(description='Ponder audit shots, a sheet per scene')
    parser.add_argument('root', nargs='?', default='run/ponder-audit')
    parser.add_argument('out', nargs='?')
    parser.add_argument('--cols', type=int, default=3)
    parser.add_argument('--width', type=int, default=640)
    a = parser.parse_args(argv)
    cols, width, root = a.cols, a.width, a.root
    out = a.out or os.path.join(root, 'sheets')
    shots = os.path.join(root, 'shots')
    os.makedirs(out, exist_ok=True)
    made = 0
    for dirpath, _, files in sorted(os.walk(shots)):
        frames = sorted(f for f in files if f.endswith('.png'))
        if not frames:
            continue
        name = os.path.relpath(dirpath, shots).replace(os.sep, '_')
        loaded = []
        for f in frames:
            try:
                loaded.append((f, Image.open(os.path.join(dirpath, f)).convert('RGB')))
            except (OSError, ValueError):
                pass  # a shot still being written, or one replaced by a newer run
        if not loaded:
            continue
        frames, images = [f for f, _ in loaded], [im for _, im in loaded]
        w = width
        h = round(images[0].height * w / images[0].width)
        rows = (len(images) + cols - 1) // cols
        sheet = Image.new('RGB', (cols * w, rows * (h + 18)), (24, 24, 24))
        draw = ImageDraw.Draw(sheet)
        for i, (f, im) in enumerate(zip(frames, images)):
            x, y = (i % cols) * w, (i // cols) * (h + 18)
            sheet.paste(im.resize((w, h), Image.LANCZOS), (x, y + 18))
            draw.text((x + 4, y + 3), f[:-4], fill=(230, 230, 230))
        sheet.save(os.path.join(out, name + '.png'))
        made += 1
    print('%d sheets in %s' % (made, out))


if __name__ == '__main__':
    main(sys.argv[1:])
