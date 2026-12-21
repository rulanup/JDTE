"""Draw the greenhouse, bio factory and advanced energy transmitter textures.

Greenhouse and bio factory are the single-block versions of the large greenhouse and the life synthesis
vat and share their palettes: cream trim, brass joints and a slate kerb for the greenhouse, dark deck
frame, copper joints and an ivory kerb for the bio factory. Everything is flat shaded with continuous
lines so a field of connected blocks reads as one building. The transmitter keeps JDT's iron body.

    python -I scripts/generate_small_machine_art.py
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/assets/jdte/textures/block")


def c(value, alpha=255):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5)) + (alpha,)


def ramp(*values):
    return [c(v) for v in values]


# large greenhouse
CREAM = ramp("#d8d1bd", "#ece7d8", "#fbf8ef")
BRASS = ramp("#ad7c35", "#d5a64b", "#f0cf78")
SLATE = ramp("#1d262d", "#27323b", "#32404b", "#3f505d")
SOIL = ramp("#36241a", "#452f22", "#563b2b")
WATER = ramp("#1b6a82", "#2589a3", "#48b4c8")
# life synthesis vat
DECK = ramp("#191b21", "#22252c", "#2a2e37", "#333844", "#3d4350")
IVORY = ramp("#b7ad9c", "#cbc2b2", "#e6dfd2", "#f6f2ea")
CRIMSON = ramp("#4a0b16", "#6e1222", "#b3263a", "#d2424f", "#ee6f78")
COPPER = ramp("#a05d34", "#c27b45", "#dd9d63")
# transmitter (JDT iron, celestigem and red)
IRON = ramp("#27272b", "#2d2d32", "#343438", "#3f3e42", "#494848", "#4f4f4f", "#595858", "#676161")
CELESTI = ramp("#238a88", "#2ea7a1", "#37c5bb", "#54e2d1", "#90f8e3", "#d8fbec")
RED = ramp("#4b0d26", "#620f30", "#7f0901", "#aa0f01", "#bf0b01", "#ff0000", "#ff4747", "#ff9a8c")


def img(w=16, h=16):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def fill(im, x0, y0, x1, y1, col):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            im.putpixel((x, y), col)


def ring(im, inset, lit, shaded=None):
    """Paint the square ring `inset` px from the border, top/left in `lit`, bottom/right in `shaded`."""
    lo, hi = inset, 15 - inset
    shaded = shaded or lit
    for i in range(lo, hi + 1):
        im.putpixel((i, hi), shaded)
        im.putpixel((hi, i), shaded)
    for i in range(lo, hi):
        im.putpixel((i, lo), lit)
        im.putpixel((lo, i), lit)


def save(im, name, frametime=None, interpolate=False):
    im.save(os.path.join(OUT, name + ".png"))
    if frametime:
        meta = {"animation": {"frametime": frametime, "interpolate": interpolate}}
        with open(os.path.join(OUT, name + ".png.mcmeta"), "w", newline="\n") as f:
            json.dump(meta, f, indent=2)
            f.write("\n")


def stack(frames):
    out = img(16, 16 * len(frames))
    for i, frame in enumerate(frames):
        out.paste(frame, (0, 16 * i))
    return out


def frame_texture(edge, inner, joint_edge, joint_inner):
    """Only the 2px ring is sampled: the outer line is the block edge, the inner line touches the
    glass. The 2x2 corners are the joints; they sit on top of every post and where two connected
    blocks meet along a wall, right above the glazing bar of the glass."""
    im = img()
    fill(im, 0, 0, 15, 15, inner)
    ring(im, 0, edge)
    for x in (0, 14):
        for y in (0, 14):
            fill(im, x, y, x + 1, y + 1, joint_edge)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        im.putpixel((x, y), joint_inner)
    return im


def glass_texture(tint, bar, transom=None):
    """Flat pane. The outermost pixel is a glazing bar, hidden behind the posts on a lone block and
    forming a 2px bar on the seam between connected blocks (walls and roof alike)."""
    im = img()
    fill(im, 0, 0, 15, 15, tint)
    ring(im, 0, bar)
    if transom:
        fill(im, 0, 7, 15, 7, transom)
    return im


def base_side(underside, border, rows):
    """Rows 13..15 are the visible kerb, the rest is only seen from below."""
    im = img()
    fill(im, 0, 0, 15, 15, underside)
    ring(im, 0, border)
    for y, col in zip((13, 14, 15), rows):
        fill(im, 0, y, 15, y, col)
    return im


# ------------------------------------------------------------------------------------------ greenhouse

def greenhouse():
    save(frame_texture(CREAM[2], CREAM[1], BRASS[2], BRASS[1]), "greenhouse_frame")
    pane = c("#b0e8ec", 46)
    save(glass_texture(pane, CREAM[1], transom=CREAM[1]), "greenhouse_glass")
    save(glass_texture(pane, CREAM[1]), "greenhouse_glass_roof")
    save(base_side(SLATE[1], SLATE[0], [SLATE[3], WATER[2], SLATE[1]]), "greenhouse_soil_side")

    frames = []
    for f in range(4):
        top = img()
        fill(top, 0, 0, 15, 15, SLATE[2])
        ring(top, 1, BRASS[1], BRASS[0])
        # four furrowed beds (crops render at 2..7 and 9..14)
        for bx in (2, 9):
            for by in (2, 9):
                for y in range(by, by + 5):
                    fill(top, bx, y, bx + 4, y, SOIL[(y - by) % 2])
        # irrigation cross, one soft ripple runs from the hub to the rim
        for i in range(2, 14):
            near, far = (WATER[2], WATER[1]) if int(abs(i - 7.5) - f) % 4 == 0 else (WATER[1], WATER[0])
            top.putpixel((7, i), near)
            top.putpixel((8, i), far)
            top.putpixel((i, 7), near)
            top.putpixel((i, 8), far)
        fill(top, 7, 7, 8, 8, BRASS[1])
        top.putpixel((7, 7), BRASS[2])
        frames.append(top)
    save(stack(frames), "greenhouse_soil_top", frametime=6)


# ----------------------------------------------------------------------------------------- bio factory

def bio_factory():
    save(frame_texture(DECK[4], DECK[3], COPPER[2], COPPER[1]), "bio_factory_frame")
    save(glass_texture(c("#d6e8ec", 46), DECK[3]), "bio_factory_glass")
    save(base_side(DECK[1], DECK[0], [IVORY[2], CRIMSON[3], DECK[1]]), "bio_factory_base_side")

    pulse = [CRIMSON[1], CRIMSON[2], CRIMSON[3], CRIMSON[4]]
    frames = []
    for f in range(8):
        t = f / 8 * 2 * math.pi
        top = img()
        # deck, ivory collar, then the culture pad with one slow pulse running outwards
        fill(top, 0, 0, 15, 15, DECK[2])
        ring(top, 1, IVORY[2], IVORY[1])
        ring(top, 2, DECK[0])
        for y in range(3, 13):
            for x in range(3, 13):
                d = max(abs(x - 7.5), abs(y - 7.5)) - 0.5
                heat = 0.5 + 0.5 * math.cos(d * 1.1 - t)
                top.putpixel((x, y), pulse[min(len(pulse) - 1, int(heat * len(pulse)))])
        frames.append(top)
    save(stack(frames), "bio_factory_base_top", frametime=4, interpolate=True)


# ----------------------------------------------------------------------------------------- transmitter

def paint(im, ox, oy, rows, palette):
    for y, row in enumerate(rows):
        for x, key in enumerate(row.split()):
            if key != ".":
                im.putpixel((ox + x, oy + y), palette[key])


def transmitter():
    I, T, R = IRON, CELESTI, RED
    pal = {"0": I[0], "1": I[1], "2": I[2], "3": I[3], "4": I[4], "5": I[5], "6": I[6], "7": I[7],
           "a": T[0], "b": T[1], "c": T[2], "d": T[3], "e": T[4], "f": T[5],
           "r": R[5], "s": R[4], "h": R[6], "k": R[1]}
    im = img(32, 32)
    # core top 6x6: iron bevel, celestigem seat under the cap
    paint(im, 0, 0, ["7 7 5 5 7 5",
                     "7 b d d c 5",
                     "5 d e d c 4",
                     "5 d d c b 4",
                     "7 c c b a 3",
                     "6 5 4 4 3 3"], pal)
    # cap 2x2: sides at (10,0) and (10,2), top at (10,4)
    paint(im, 10, 0, ["f e", "d c", "e d", "c b", "f e", "e d"], pal)
    # plate 10x10 at (12,0): celestigem rim (its 1px sides too), iron deck with red pips
    paint(im, 12, 0, ["f e e d e d d e d c",
                      "e 1 2 0 0 0 0 2 1 b",
                      "e 2 r 2 1 1 2 r 2 b",
                      "d 0 2 1 0 0 1 2 0 b",
                      "e 0 1 0 0 0 0 1 0 a",
                      "d 0 1 0 0 0 0 1 0 b",
                      "d 0 2 1 0 0 1 2 0 a",
                      "e 2 r 2 1 1 2 r 2 b",
                      "d 1 2 0 0 0 0 2 1 a",
                      "c b b a b a a b a a"], pal)
    # foot sides 8x1 at (0,6) and (0,9)
    paint(im, 0, 6, ["3 3 4 3 4 3 3 3"], pal)
    paint(im, 0, 9, ["3 3 3 4 3 3 4 3"], pal)
    # underside 8x8 at (0,12)
    paint(im, 0, 12, ["2 2 1 2 2 1 1 2",
                      "2 0 0 0 0 0 0 2",
                      "1 0 1 0 0 1 0 1",
                      "1 0 0 b c 0 0 2",
                      "2 0 0 a b 0 0 1",
                      "1 0 0 0 0 1 0 1",
                      "2 0 0 0 0 0 0 2",
                      "2 1 1 2 2 1 2 2"], pal)
    # core sides 6x7 at y 20 (fins cover the middle; the collar and both edges show)
    for n, ox in enumerate((0, 6, 12, 18)):
        paint(im, ox, 20, ["7 6 7 7 6 5" if n % 2 == 0 else "6 7 5 6 7 5",
                           "5 5 5 5 5 4",
                           "e d d c d b",
                           "4 3 3 3 3 2",
                           "5 3 3 3 3 2",
                           "4 3 3 3 3 2",
                           "3 3 3 3 3 2"], pal)
        im.putpixel((ox, 24), R[5])
        im.putpixel((ox + 5, 24), R[3])
    save(im, "advanced_energy_transmitter")

    # fins: 4x6 each at (0,0) (4,0) (0,6) (4,6), drawn upside down (uv rotation 180); 5 frames
    glow = [R[0], R[1], c("#8c1636"), c("#be1d2c"), c("#dd1d2c"), R[6], R[7]]
    frames = []
    for f in range(5):
        frame = img()
        for n, (ox, oy) in enumerate(((0, 0), (4, 0), (0, 6), (4, 6))):
            fill(frame, ox, oy, ox + 3, oy + 5, I[1])
            fill(frame, ox, oy, ox, oy + 5, I[3])
            fill(frame, ox + 3, oy, ox + 3, oy + 5, I[2])
            fill(frame, ox, oy, ox + 3, oy, I[1])
            # fin tip
            for i, col in enumerate((T[4], T[5], T[3], T[1])):
                frame.putpixel((ox + i, oy + 5), col)
            for row in range(4):  # row 0 is the bottom of the fin
                if f == 4:
                    level = 2 if row in (1, 2) else 1
                else:
                    head = (f + n % 2) % 4
                    level = {0: 6, 1: 4, 2: 3}.get(head - row, 1 if row < head else 0)
                frame.putpixel((ox + 1, oy + 1 + row), glow[level])
                frame.putpixel((ox + 2, oy + 1 + row), glow[max(0, level - 1)])
        frames.append(frame)
    save(stack(frames), "advanced_energy_transmitter_animation")


if __name__ == "__main__":
    greenhouse()
    bio_factory()
    transmitter()
