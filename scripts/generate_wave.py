"""Generate the Wave touch effect: an original water ripple drawn from code.

Requested in issue #9 as a nostalgic liquid ripple. No firmware or third-party
artwork is used: every frame is computed here, so the effect carries no external
source hash.

Three soft rings leave the sensor one after another. Each ring is a Gaussian band
whose radius eases out, with a small angular wobble so it reads as water rather
than a perfect circle, and a faint caustic shimmer inside the band. Color runs from
a white crest to cyan. 24 frames at a 30fps source cadence play over 0.8 seconds at
120fps, like Aqua and Orbit, and the sequence ends on a generated transparent frame.
"""
import json

import numpy as np
from PIL import Image

from import_orbit import CANVAS, CATALOG, PREVIEWS, animation, png, preview

TAG = 'wave'
FRAMES = 24
RINGS = 3
DELAY = 0.22          # start of each ring, as a fraction of the effect
MAX_RADIUS = 118      # keeps the outer ring inside the shared 240 footprint
CREST = np.array([235, 252, 255], dtype=np.float32)
WATER = np.array([40, 190, 255], dtype=np.float32)


def ease_out(t):
    return 1 - (1 - t) ** 3


def frame(progress):
    half = CANVAS / 2
    y, x = np.mgrid[0:CANVAS, 0:CANVAS].astype(np.float32) + 0.5 - half
    radius = np.hypot(x, y)
    angle = np.arctan2(y, x)
    alpha = np.zeros((CANVAS, CANVAS), np.float32)
    crest = np.zeros((CANVAS, CANVAS), np.float32)
    for ring in range(RINGS):
        local = (progress - ring * DELAY) / (1 - (RINGS - 1) * DELAY)
        if local <= 0 or local >= 1:
            continue
        center = 18 + (MAX_RADIUS - 18) * ease_out(local)
        wobble = (1.1 * np.sin(4 * angle + 9 * local + ring) + 0.5 * np.sin(7 * angle - 5 * local)) * (0.4 + local)
        width = 5 + 9 * local
        band = np.exp(-((radius - center - wobble) / width) ** 2)
        strength = (1 - local) ** 1.4 * (1 if ring == 0 else 0.8)
        shimmer = 0.9 + 0.1 * np.sin(13 * angle + 31 * local + 3 * ring)
        alpha = np.maximum(alpha, band * strength * shimmer)
        # The leading edge of each band is its brightest, whitest part.
        crest = np.maximum(crest, np.exp(-((radius - center - wobble - width * 0.35) / (width * 0.45)) ** 2) * strength)
    color = WATER[None, None, :] + (CREST - WATER)[None, None, :] * np.clip(crest, 0, 1)[..., None]
    rgba = np.dstack([color, np.clip(alpha, 0, 1)[..., None] * 255])
    # Drop the invisible tail so frame bounds stay tight.
    rgba[rgba[..., 3] < 3] = 0
    return Image.fromarray(np.round(rgba).astype(np.uint8), 'RGBA')


def main():
    frames = [frame((index + 1) / (FRAMES + 1)) for index in range(FRAMES)]
    frames.append(Image.new('RGBA', (CANVAS, CANVAS), (0, 0, 0, 0)))
    document = animation(frames, 'Wave')
    (CATALOG / f'animations_{TAG}.json').write_text(json.dumps(document, separators=(',', ':')))
    (PREVIEWS / f'animations_{TAG}.png').write_bytes(png(preview(document)))
    index_path = CATALOG / 'index.json'
    index = json.loads(index_path.read_text())
    index['animations'] = [entry for entry in index['animations'] if entry['tag'] != TAG]
    index['animations'].append({'tag': TAG, 'file': f'animations_{TAG}.json',
                                'frames': len(document['assets']), 'terminal_frame': 'generated-transparent',
                                'generated': 'scripts/generate_wave.py'})
    index_path.write_text(json.dumps(index, indent=2) + '\n')
    print(f"Wave: {FRAMES} frames + transparent ending, {document['op'] / document['fr']:.2f}s at "
          f"{document['fr']}fps, {(CATALOG / f'animations_{TAG}.json').stat().st_size / 1024:.0f} KB")


if __name__ == '__main__':
    main()
