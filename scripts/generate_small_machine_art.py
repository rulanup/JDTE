"""Draw the greenhouse, bio factory and advanced energy transmitter textures.

Greenhouse follows the large greenhouse (cream trim, brass, slate kerb), bio factory follows the
life synthesis vat (ivory panel, dark deck, crimson light, copper), transmitter keeps JDT's UV atlas.

    python -I scripts/generate_small_machine_art.py
"""
import json
import math
import os
import random

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/assets/jdte/textures/block")


def c(value, alpha=255):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5)) + (alpha,)


def img(w=16, h=16):
    return Image.new("RGBA", (w, h), (0, 0, 0, 0))


def fill(im, x0, y0, x1, y1, col):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            im.putpixel((x, y), col)


def noise(im, x0, y0, x1, y1, shades, seed):
    rng = random.Random(seed)
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            im.putpixel((x, y), rng.choice(shades))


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


def frame_texture(light, mid, dark, cap, collar, lamp=None):
    """Only the 2px outer ring is sampled: rows 0-1 beams, cols 0-1/14-15 posts (v 0..12)."""
    im = img()
    noise(im, 0, 0, 15, 15, [light, mid, mid], 7)
    fill(im, 0, 0, 15, 0, light)
    fill(im, 0, 1, 15, 1, dark)
    fill(im, 0, 14, 15, 14, dark)
    fill(im, 0, 15, 15, 15, light)
    for x_out, x_in in ((0, 1), (15, 14)):
        fill(im, x_out, 2, x_out, 13, light)
        fill(im, x_in, 2, x_in, 13, dark)
        # collar just above the base
        fill(im, x_out, 11, x_out, 12, collar[2])
        fill(im, x_in, 11, x_in, 12, collar[0])
        im.putpixel((x_out, 11), collar[1])
        if lamp:
            im.putpixel((x_out, 5), lamp[0])
            im.putpixel((x_out, 6), lamp[2])
            im.putpixel((x_out, 7), lamp[0])
            im.putpixel((x_in, 6), lamp[1])
        # corner caps
        for y_out, y_in in ((0, 1), (15, 14)):
            im.putpixel((x_out, y_out), cap[2])
            im.putpixel((x_in, y_out), cap[1])
            im.putpixel((x_out, y_in), cap[1])
            im.putpixel((x_in, y_in), cap[0])
    return im


# ------------------------------------------------------------------------------------------ greenhouse

CREAM = [c("#d8d1bd"), c("#ece7d8"), c("#fbf8ef")]
BRASS = [c("#ad7c35"), c("#d5a64b"), c("#f0cf78"), c("#fff1bd")]
SLATE = [c("#1d262d"), c("#27323b"), c("#32404b"), c("#3f505d"), c("#4e6272")]
SOIL = [c("#281a12"), c("#36241a"), c("#452f22"), c("#563b2b"), c("#6b4b37")]
WATER = [c("#1e4c56"), c("#2f7884"), c("#4aa8b0"), c("#7ccfd0"), c("#c8f2ee")]
LEAF = [c("#3c7a2e"), c("#5ea444"), c("#8ccc66")]


def greenhouse():
    save(frame_texture(CREAM[2], CREAM[1], CREAM[0], BRASS, BRASS), "greenhouse_frame")

    glass = img()
    fill(glass, 0, 0, 15, 15, c("#d6f2ea", 50))
    noise(glass, 0, 7, 15, 15, [c("#d6f2ea", 46), c("#cceee4", 58), c("#d6f2ea", 52)], 3)
    # transom with small top lights above it, one big pane below
    fill(glass, 0, 5, 15, 5, CREAM[2])
    fill(glass, 0, 6, 15, 6, c("#a19982", 130))
    for x in (5, 10):
        fill(glass, x, 0, x, 4, CREAM[1])
        glass.putpixel((x, 5), BRASS[2])
    for x, y in ((3, 13), (4, 12), (5, 11), (6, 10), (7, 9), (10, 13), (11, 12), (12, 11)):
        glass.putpixel((x, y), c("#ffffff", 125))
    for x, y in ((2, 3), (3, 2), (7, 3), (8, 2), (12, 3), (13, 2)):
        glass.putpixel((x, y), c("#ffffff", 110))
    save(glass, "greenhouse_glass")

    side = img()
    # slate bricks (down face); rows 13-15 are the visible kerb
    for y in range(16):
        for x in range(16):
            seam = y % 4 == 3 or (x + (4 if (y // 4) % 2 else 0)) % 8 == 7
            side.putpixel((x, y), SLATE[1] if seam else random.Random(x * 31 + y).choice(SLATE[2:4]))
    for x in range(16):
        side.putpixel((x, 13), BRASS[3] if x % 8 == 0 else BRASS[2] if x % 2 == 0 else BRASS[1])
        side.putpixel((x, 14), WATER[3] if x % 8 in (2, 3, 4, 5) else SLATE[3])
        side.putpixel((x, 15), SLATE[0])
    save(side, "greenhouse_soil_side")

    frames = []
    for f in range(4):
        top = img()
        fill(top, 0, 0, 15, 15, SLATE[3])
        for i in range(16):
            for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
                top.putpixel((x, y), SLATE[4] if i % 4 == 0 else SLATE[2])
        # four tilled beds (crops render at 2..7 and 9..14)
        for bx in (1, 9):
            for by in (1, 9):
                for y in range(by, by + 6):
                    for x in range(bx, bx + 6):
                        rng = random.Random(x * 17 + y * 5)
                        ridge = (y - by) % 2 == 0
                        top.putpixel((x, y), rng.choice(SOIL[3:5] if ridge else SOIL[0:2]))
                top.putpixel((bx + 1, by + 2), LEAF[1])
                top.putpixel((bx + 4, by + 4), LEAF[2])
                top.putpixel((bx + 3, by), LEAF[0])
        # irrigation cross with a brass hub
        for i in range(1, 15):
            for a, b in ((7, 8),):
                shade = WATER[1 + ((i + f) % 4 == 0) + ((i + f) % 4 in (0, 1))]
                top.putpixel((a, i), shade)
                top.putpixel((b, i), WATER[1] if (i + f) % 4 else WATER[4])
                top.putpixel((i, a), WATER[1] if (i - f) % 4 else WATER[4])
                top.putpixel((i, b), shade)
        fill(top, 7, 7, 8, 8, BRASS[2])
        top.putpixel((7, 7), BRASS[3])
        top.putpixel((8, 8), BRASS[1])
        frames.append(top)
    save(stack(frames), "greenhouse_soil_top", frametime=6)


# ----------------------------------------------------------------------------------------- bio factory

IVORY = [c("#cbc2b2"), c("#e6dfd2"), c("#f6f2ea")]
DECK = [c("#191b21"), c("#22252c"), c("#2a2e37"), c("#333844"), c("#3d4350"), c("#4a5160")]
CRIMSON = [c("#6e1222"), c("#b3263a"), c("#d2424f"), c("#ee6f78"), c("#ffbabe")]
COPPER = [c("#a05d34"), c("#c27b45"), c("#f2c48e")]


def bio_factory():
    frame = frame_texture(IVORY[2], IVORY[1], IVORY[0], [DECK[2], DECK[4], DECK[5]], COPPER,
                          lamp=[CRIMSON[2], CRIMSON[3], CRIMSON[4]])
    for y in (1, 14):  # status light bar on every beam
        fill(frame, 6, y, 9, y, CRIMSON[2])
        frame.putpixel((7, y), CRIMSON[4])
        frame.putpixel((8, y), CRIMSON[3])
    for x in (1, 14):
        frame.putpixel((x, 8), CRIMSON[2])
    save(frame, "bio_factory_frame")

    glass = img()
    noise(glass, 0, 0, 15, 15, [c("#d6e8ec", 40), c("#d6e8ec", 46), c("#e4d6de", 50)], 5)
    # containment band at the top, field dots below
    fill(glass, 0, 3, 15, 3, DECK[4])
    fill(glass, 0, 4, 15, 4, c("#191b21", 110))
    for x in range(1, 16, 4):
        glass.putpixel((x, 3), CRIMSON[3])
        glass.putpixel((x + 1, 3), CRIMSON[1])
    for y in (7, 11):
        for x in range(1 + (y == 11) * 2, 16, 4):
            glass.putpixel((x, y), c("#ffbabe", 95))
    for x, y in ((3, 13), (4, 12), (5, 11), (6, 10), (10, 9), (11, 8), (12, 7), (13, 6)):
        glass.putpixel((x, y), c("#ffffff", 120))
    save(glass, "bio_factory_glass")

    side = img()
    noise(side, 0, 0, 15, 15, DECK[1:4], 11)
    for x in range(16):
        side.putpixel((x, 13), IVORY[2] if x % 8 else IVORY[0])
        lit = x % 8 in (1, 2, 5, 6)
        side.putpixel((x, 14), (CRIMSON[4] if x % 4 == 1 else CRIMSON[2]) if lit else DECK[3])
        side.putpixel((x, 15), DECK[0])
    save(side, "bio_factory_base_side")

    frames = []
    for f in range(8):
        pulse = 0.5 - 0.5 * math.cos(f / 8 * 2 * math.pi)
        top = img()
        noise(top, 0, 0, 15, 15, DECK[1:3], 13)
        for i in range(16):
            for x, y in ((i, 0), (i, 15), (0, i), (15, i)):
                top.putpixel((x, y), DECK[4] if i % 5 else DECK[5])
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
            top.putpixel((x, y), COPPER[2])
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5)
                if 5.0 <= d < 6.1:
                    top.putpixel((x, y), COPPER[2] if x + y < 12 else COPPER[1] if x + y < 19 else COPPER[0])
                elif 4.0 <= d < 5.0:
                    top.putpixel((x, y), DECK[0])
                elif d < 4.0:
                    # ring of light travelling outward over a dark red pad
                    wave = 1.0 - min(1.0, abs(d - pulse * 4.0) / 1.3)
                    level = min(4, int(round(wave * 3 + (d < 1.2) * (1 + pulse))))
                    top.putpixel((x, y), CRIMSON[level])
        frames.append(top)
    save(stack(frames), "bio_factory_base_top", frametime=3, interpolate=True)


# ----------------------------------------------------------------------------------------- transmitter

S = [c("#161a21"), c("#1d222b"), c("#262c37"), c("#2d343f"), c("#38414e"), c("#45505f"), c("#5d6a7c")]
CY = [c("#14434a"), c("#1b5b63"), c("#26747a"), c("#45beb5"), c("#88f6eb"), c("#e4fff9")]
GD = [c("#8a5e26"), c("#d5a64b"), c("#f0cf78"), c("#fff1bd")]


def transmitter():
    im = img(32, 32)
    # core top 6x6 at (0,0): bevel, cyan ring around the crystal seat
    fill(im, 0, 0, 5, 5, S[4])
    fill(im, 0, 0, 5, 0, S[6]); fill(im, 0, 0, 0, 5, S[5])
    fill(im, 0, 5, 5, 5, S[2]); fill(im, 5, 0, 5, 5, S[2])
    fill(im, 1, 1, 4, 4, CY[3])
    for x, y in ((1, 1), (4, 1), (1, 4), (4, 4)):
        im.putpixel((x, y), GD[2])
    fill(im, 2, 2, 3, 3, CY[1])
    # crystal cap 2x2: sides (10,0) and (10,2), top (10,4)
    for oy in (0, 2):
        im.putpixel((10, oy), CY[5]); im.putpixel((11, oy), CY[4])
        im.putpixel((10, oy + 1), CY[4]); im.putpixel((11, oy + 1), CY[3])
    im.putpixel((10, 4), CY[5]); im.putpixel((11, 4), CY[5])
    im.putpixel((10, 5), CY[5]); im.putpixel((11, 5), CY[4])
    # plate 10x10 at (12,0): gold rim (also its 1px sides), slate deck with cyan pips
    fill(im, 12, 0, 21, 9, GD[1])
    for i in range(10):
        rim = GD[3] if i in (0, 9) else S[2] if i in (4, 5) else GD[2] if i % 2 else GD[1]
        im.putpixel((12 + i, 0), rim); im.putpixel((12 + i, 9), rim if i in (0, 9, 4, 5) else GD[0])
        im.putpixel((12, i), rim); im.putpixel((21, i), rim if i in (0, 9, 4, 5) else GD[0])
    fill(im, 13, 1, 20, 8, S[4])
    fill(im, 13, 1, 20, 1, S[5]); fill(im, 13, 1, 13, 8, S[5])
    fill(im, 13, 8, 20, 8, S[3]); fill(im, 20, 1, 20, 8, S[3])
    for a, b in ((16, 1), (17, 1), (16, 8), (17, 8), (13, 4), (13, 5), (20, 4), (20, 5)):
        im.putpixel((a, b), CY[4])
    for a, b in ((13, 1), (20, 1), (13, 8), (20, 8)):
        im.putpixel((a, b), S[6])
    fill(im, 14, 2, 19, 7, S[1])
    # foot sides 8x1 at (0,6) and (0,9)
    for oy in (6, 9):
        for i, col in enumerate((S[2], S[4], S[5], CY[3], CY[4], S[5], S[4], S[2])):
            im.putpixel((i, oy), col)
    # underside 8x8 at (0,12)
    fill(im, 0, 12, 7, 19, S[1])
    fill(im, 1, 13, 6, 18, S[3])
    fill(im, 2, 14, 5, 17, S[2])
    for a, b in ((1, 13), (6, 13), (1, 18), (6, 18)):
        im.putpixel((a, b), GD[1])
    fill(im, 3, 15, 4, 16, CY[2])
    # core sides 6x7 at y 20, x 0/6/12/18 (fins cover the middle; edges and top band show)
    for ox in (0, 6, 12, 18):
        fill(im, ox, 20, ox + 5, 26, S[3])
        fill(im, ox, 20, ox + 5, 20, GD[1])
        im.putpixel((ox, 20), GD[3]); im.putpixel((ox + 5, 20), GD[0])
        im.putpixel((ox + 2, 20), GD[2]); im.putpixel((ox + 3, 20), GD[2])
        fill(im, ox, 21, ox, 26, S[5]); fill(im, ox + 5, 21, ox + 5, 26, S[2])
        for y, col in ((22, CY[4]), (23, CY[3]), (24, CY[3]), (25, CY[2])):
            im.putpixel((ox + 2, y), col); im.putpixel((ox + 3, y), col)
        im.putpixel((ox, 23), CY[4]); im.putpixel((ox + 5, 23), CY[3])
        fill(im, ox, 26, ox + 5, 26, S[1])
    save(im, "advanced_energy_transmitter")

    # fins: 4x6 each at (0,0) (4,0) (0,6) (4,6), drawn upside down (uv rotation 180); 5 frames
    frames = []
    for f in range(5):
        frame = img()
        for n, (ox, oy) in enumerate(((0, 0), (4, 0), (0, 6), (4, 6))):
            fill(frame, ox, oy, ox + 3, oy + 5, S[3])
            fill(frame, ox, oy, ox, oy + 5, S[5])
            fill(frame, ox + 3, oy, ox + 3, oy + 5, S[2])
            fill(frame, ox, oy, ox + 3, oy, S[1])
            fill(frame, ox, oy + 5, ox + 3, oy + 5, GD[1])
            frame.putpixel((ox, oy + 5), GD[3]); frame.putpixel((ox + 3, oy + 5), GD[0])
            for row in range(4):
                if f == 4:
                    col = CY[2] if row in (1, 2) else CY[1]
                else:
                    head = (f + n % 2) % 4
                    col = CY[5] if row == head else CY[4] if row == head - 1 else \
                        CY[3] if row == head - 2 else CY[1]
                frame.putpixel((ox + 1, oy + 1 + row), col)
                frame.putpixel((ox + 2, oy + 1 + row), col)
        frames.append(frame)
    save(stack(frames), "advanced_energy_transmitter_animation")


if __name__ == "__main__":
    greenhouse()
    bio_factory()
    transmitter()
