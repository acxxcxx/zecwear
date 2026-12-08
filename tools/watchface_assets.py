"""Draws the bitmap assets of the zecwear watch faces.

Watch Face Format hands are bitmaps, so this script draws them from plain shapes (white,
tinted in the watch face XML). Run it from the repository root after changing a shape:
`python tools/watchface_assets.py`. Needs Pillow. The preview images are screenshots of the
watch faces on the Wear OS emulator, not drawn here.
"""

from pathlib import Path

from PIL import Image, ImageDraw

SCALE = 4  # draw large, then shrink, for smooth edges
WHITE = (255, 255, 255, 255)


def smooth(width, height, draw_fn):
    """Draws at SCALE times the size with draw_fn(draw, s) and returns the shrunk image."""
    big = Image.new("RGBA", (width * SCALE, height * SCALE), (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(big), SCALE)
    return big.resize((width, height), Image.LANCZOS)


def hand(width, height, bar_width, length):
    """A rounded bar from the top down to the pivot at `length`, with a short tail below."""

    def draw(d, s):
        left = (width - bar_width) / 2 * s
        d.rounded_rectangle(
            [left, 0, left + bar_width * s, height * s],
            radius=bar_width * s / 2,
            fill=WHITE,
        )
        cx, cy = width / 2 * s, length * s
        r = bar_width * 0.9 * s
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=WHITE)

    return smooth(width, height, draw)


def main():
    root = Path(__file__).resolve().parent.parent
    ledger = root / "watchface-ledger/src/main/res/drawable-nodpi"
    hand(24, 150, 14, 130).save(ledger / "hand_hour.png")
    hand(16, 210, 10, 190).save(ledger / "hand_minute.png")
    hand(8, 230, 3, 200).save(ledger / "hand_second.png")


if __name__ == "__main__":
    main()
