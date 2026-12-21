"""Draw the greenhouse, bio factory and advanced energy transmitter art.

Greenhouse and bio factory are the single-block versions of the large greenhouse and the life synthesis
vat and share their palettes, drawn the way JDT draws machines: a kerb with a dark band and a light
stripe, bevelled casing in two close tones, ringed top plates. Detail is structural (piers, clamps,
glazing bars, light bars) and symmetric, so a field of connected blocks stays tidy. The script also
writes their models and blockstates. The transmitter keeps JDT's iron body.

    python -I scripts/generate_small_machine_art.py
"""
import json
import math
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/jdte")
OUT = os.path.join(ASSETS, "textures/block")


def c(value, alpha=255):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5)) + (alpha,)


def ramp(*values):
    return [c(v) for v in values]


# large greenhouse
CREAM = ramp("#bfb7a0", "#d8d1bd", "#ece7d8", "#fbf8ef")
BRASS = ramp("#8a5f26", "#ad7c35", "#d5a64b", "#f0cf78", "#fff1bd")
SLATE = ramp("#1d262d", "#27323b", "#32404b", "#3f505d", "#4e6272")
SOIL = ramp("#281a12", "#36241a", "#452f22", "#563b2b")
WATER = ramp("#1b6a82", "#2589a3", "#48b4c8", "#a6ecf2")
# life synthesis vat
DECK = ramp("#191b21", "#22252c", "#2a2e37", "#333844", "#3d4350", "#4a5160")
IVORY = ramp("#b7ad9c", "#cbc2b2", "#e6dfd2", "#f6f2ea")
CRIMSON = ramp("#4a0b16", "#6e1222", "#b3263a", "#d2424f", "#ee6f78", "#ffbabe")
COPPER = ramp("#5a2f1c", "#a05d34", "#c27b45", "#dd9d63", "#f2c48e")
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


def mottle(im, x0, y0, x1, y1, main, other, seed=0):
    """JDT casing shading: short horizontal dashes of a neighbouring tone."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            dash = ((x + y * 3) // 2 * 7 + y * 13 + seed) * 2654435761 >> 11
            im.putpixel((x, y), other if dash % 4 == 0 else main)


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


# ---------------------------------------------------------------------------------------- shared parts
# Frame atlas: rows 0..2 roof beam, rows 3..6 kerb, rows 7..15 x 0..2 corner post (x 0 is the corner).

def frame_atlas(casing, band, stripe, joint, kerb_lip):
    """casing: 4 tones dark..light, band: 2 dark tones, stripe: 2 light tones, joint: 4 tones dark..light."""
    im = img()
    # beam: lit lip, body, shadow line; clamps at both ends sit above the posts and the seam bars
    fill(im, 0, 0, 15, 0, casing[3])
    mottle(im, 0, 1, 15, 1, casing[2], casing[3], 3)
    fill(im, 0, 2, 15, 2, casing[1])
    for x in (0, 1, 14, 15):
        for y, tone in enumerate((joint[3], joint[2], joint[1])):
            im.putpixel((x, y), tone)
    # kerb: lip, dark band, light stripe, foot; piers at both ends carry the posts
    mottle(im, 0, 3, 15, 3, kerb_lip[1], kerb_lip[0], 5)
    fill(im, 0, 4, 15, 4, band[0])
    mottle(im, 0, 5, 15, 5, stripe[0], stripe[1], 9)
    mottle(im, 0, 6, 15, 6, band[0], band[1], 2)
    for x0 in (0, 13):
        fill(im, x0, 3, x0 + 2, 3, joint[3])
        fill(im, x0, 4, x0 + 2, 5, joint[2])
        fill(im, x0, 6, x0 + 2, 6, joint[1])
    for x in (3, 12):
        fill(im, x, 4, x, 6, band[0])
    # post: lit corner edge, body, shaded inner edge
    fill(im, 0, 7, 0, 15, casing[3])
    mottle(im, 1, 7, 1, 15, casing[2], casing[3], 4)
    fill(im, 2, 7, 2, 15, casing[1])
    return im


def underside(casing, dark):
    im = img()
    mottle(im, 0, 0, 15, 15, casing[1], casing[0], 6)
    ring(im, 0, dark)
    ring(im, 2, casing[2], dark)
    return im


def element(start, end, faces):
    out = {"from": start, "to": end, "faces": {}}
    for face, (texture, uv, cull) in faces.items():
        out["faces"][face] = {"uv": uv, "texture": "#" + texture}
        if cull:
            out["faces"][face]["cullface"] = face
    return out


def turned(el, quarter):
    """Rotate a side-face-only element clockwise around the block centre, like blockstate `y`."""
    order = ["north", "east", "south", "west"]
    (x0, y0, z0), (x1, y1, z1) = el["from"], el["to"]
    faces = el["faces"]
    for _ in range(quarter):
        x0, z0, x1, z1 = 16 - z1, x0, 16 - z0, x1
        rotated = {}
        for face, data in faces.items():
            data = dict(data)
            if "cullface" in data:
                data["cullface"] = order[(order.index(data["cullface"]) + 1) % 4]
            rotated[order[(order.index(face) + 1) % 4]] = data
        faces = rotated
    return {"from": [x0, y0, z0], "to": [x1, y1, z1], "faces": faces}


def write_json(path, data):
    with open(os.path.join(ASSETS, path), "w", newline="\n") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def models(name, base_side, base_top):
    """4px kerb, 3px corner posts, 1px glass walls and a 3px roof plate; walls and posts drop out
    towards connected neighbours."""
    sides = ("north", "east", "south", "west")
    core = [
        element([0, 0, 0], [16, 4, 16], dict(
            {"down": ("base_side", [0, 0, 16, 16], True), "up": ("base_top", [0, 0, 16, 16], False)},
            **{side: ("frame", [0, 3, 16, 7], True) for side in sides})),
        element([0, 13, 0], [16, 16, 16], dict(
            {"up": ("roof", [0, 0, 16, 16], True), "down": ("roof", [0, 0, 16, 16], False)},
            **{side: ("frame", [0, 0, 16, 3], True) for side in sides})),
    ]

    def wall(x0, x1):
        return [element([x0, 4, 0], [x1, 13, 1], {"north": ("glass", [16 - x1, 0, 16 - x0, 9], True),
                                                   "south": ("glass", [x0, 0, x1, 9], False)})]

    post = [element([0, 4, 0], [3, 13, 3], {"north": ("frame", [3, 7, 0, 16], True),
                                            "west": ("frame", [0, 7, 3, 16], True),
                                            "south": ("frame", [0, 7, 3, 16], False),
                                            "east": ("frame", [3, 7, 0, 16], False)})]
    parts = {"core": core, "boundary": wall(3, 13), "post": post,
             "wall_cap_left": wall(0, 3), "wall_cap_right": wall(13, 16)}
    textures = {"frame": f"jdte:block/{name}_frame", "base_side": f"jdte:block/{base_side}",
                "base_top": f"jdte:block/{base_top}", "glass": f"jdte:block/{name}_glass",
                "roof": f"jdte:block/{name}_roof", "particle": f"jdte:block/{name}_frame"}
    component = {"parent": "minecraft:block/block", "render_type": "minecraft:translucent", "textures": textures}
    write_json(f"models/block/{name}_connected_component.json", component)
    for part, elements in parts.items():
        write_json(f"models/block/{name}_connected_{part}.json",
                   {"parent": f"jdte:block/{name}_connected_component", "elements": elements})
    lone = list(core)
    for quarter in range(4):
        lone += [turned(el, quarter) for el in parts["boundary"] + post]
    write_json(f"models/block/{name}.json", dict(component, elements=lone))

    def apply(part, quarter):
        out = {"model": f"jdte:block/{name}_connected_{part}"}
        if quarter:
            out["y"] = quarter * 90
        return out

    multipart = [{"apply": apply("core", 0)}]
    for q, side in enumerate(sides):
        multipart.append({"when": {f"connect_{side}": "false"}, "apply": apply("boundary", q)})
    for q, side in enumerate(sides):
        left, right = sides[(q + 3) % 4], sides[(q + 1) % 4]
        multipart.append({"when": {f"connect_{side}": "false", f"connect_{left}": "false"}, "apply": apply("post", q)})
        multipart.append({"when": {f"connect_{side}": "false", f"connect_{left}": "true"},
                          "apply": apply("wall_cap_left", q)})
        multipart.append({"when": {f"connect_{side}": "false", f"connect_{right}": "true"},
                          "apply": apply("wall_cap_right", q)})
    write_json(f"blockstates/{name}.json", {"multipart": multipart})


# ------------------------------------------------------------------------------------------ greenhouse

def greenhouse():
    save(frame_atlas(CREAM, SLATE[0:2], [WATER[2], WATER[3]], BRASS[0:4], SLATE[3:5]), "greenhouse_frame")
    save(underside(SLATE[1:4], SLATE[0]), "greenhouse_soil_side")
    pane, glint = c("#b0e8ec", 46), c("#d2f8fa", 120)

    # wall: rows 0..8 are visible; seam bars at both ends, a mullion and a transom split four panes
    glass = img()
    fill(glass, 0, 0, 15, 15, pane)
    fill(glass, 0, 3, 15, 3, CREAM[2])
    for x, tone in ((0, CREAM[2]), (7, CREAM[3]), (8, CREAM[1]), (15, CREAM[2])):
        fill(glass, x, 0, x, 15, tone)
    for ox in (2, 10):
        for i in range(3):
            glass.putpixel((ox + i, 7 - i), glint)
    save(glass, "greenhouse_glass")

    # roof: cream rim, glazing cross, brass bosses on the corners and the crossing
    roof = img()
    fill(roof, 0, 0, 15, 15, pane)
    ring(roof, 0, CREAM[3], CREAM[2])
    ring(roof, 1, CREAM[2], CREAM[1])
    fill(roof, 7, 2, 7, 13, CREAM[3])
    fill(roof, 8, 2, 8, 13, CREAM[1])
    fill(roof, 2, 7, 13, 7, CREAM[3])
    fill(roof, 2, 8, 13, 8, CREAM[1])
    for ox, oy in ((2, 5), (9, 5), (2, 12), (9, 12)):
        for i in range(3):
            roof.putpixel((ox + i, oy - i), glint)
    for x0, y0 in ((0, 0), (14, 0), (0, 14), (14, 14), (7, 7)):
        fill(roof, x0, y0, x0 + 1, y0 + 1, BRASS[2])
        roof.putpixel((x0, y0), BRASS[3])
        roof.putpixel((x0 + 1, y0 + 1), BRASS[1])
    save(roof, "greenhouse_roof")

    frames = []
    for f in range(4):
        top = img()
        ring(top, 0, SLATE[3], SLATE[1])
        ring(top, 1, BRASS[2], BRASS[1])
        # four furrowed beds (crops render at 2..7 and 9..14)
        for bx in (2, 9):
            for by in (2, 9):
                for y in range(by, by + 5):
                    if (y - by) % 2:
                        fill(top, bx, y, bx + 4, y, SOIL[0])
                    else:
                        mottle(top, bx, y, bx + 4, y, SOIL[2], SOIL[3], 1)
        # irrigation cross, one ripple runs from the hub to the rim
        for i in range(2, 14):
            near, far = (WATER[3], WATER[2]) if int(abs(i - 7.5) - f) % 4 == 0 else (WATER[2], WATER[1])
            top.putpixel((7, i), near)
            top.putpixel((8, i), far)
            top.putpixel((i, 7), near)
            top.putpixel((i, 8), far)
        fill(top, 7, 7, 8, 8, BRASS[2])
        top.putpixel((7, 7), BRASS[4])
        top.putpixel((8, 8), BRASS[1])
        frames.append(top)
    save(stack(frames), "greenhouse_soil_top", frametime=6)
    models("greenhouse", "greenhouse_soil_side", "greenhouse_soil_top")


# ----------------------------------------------------------------------------------------- bio factory

def bio_factory():
    frame = frame_atlas(DECK[1:5], DECK[0:2], [CRIMSON[3], CRIMSON[4]], COPPER[0:4], IVORY[1:3])
    # status light bar in the beam, ivory inlay on the posts (the vat's wall panels)
    fill(frame, 4, 1, 11, 1, DECK[0])
    fill(frame, 5, 1, 10, 1, CRIMSON[3])
    fill(frame, 7, 1, 8, 1, CRIMSON[5])
    fill(frame, 1, 9, 1, 13, IVORY[2])
    frame.putpixel((1, 9), IVORY[3])
    frame.putpixel((1, 13), IVORY[0])
    save(frame, "bio_factory_frame")
    save(underside(DECK[1:4], DECK[0]), "bio_factory_base_side")
    pane, glint = c("#d6e8ec", 46), c("#ffffff", 110)

    glass = img()
    fill(glass, 0, 0, 15, 15, pane)
    fill(glass, 0, 0, 0, 15, DECK[3])
    fill(glass, 15, 0, 15, 15, DECK[3])
    for x, y in ((3, 7), (4, 6), (5, 5), (6, 4), (7, 3), (10, 3), (11, 2), (12, 1)):
        glass.putpixel((x, y), glint)
    save(glass, "bio_factory_glass")

    # roof: JDT top plate with a viewing hatch
    roof = img()
    mottle(roof, 0, 0, 15, 15, DECK[3], DECK[4], 8)
    ring(roof, 0, DECK[5], DECK[2])
    ring(roof, 1, DECK[0])
    ring(roof, 2, IVORY[3], IVORY[1])
    ring(roof, 3, DECK[0])
    fill(roof, 4, 4, 11, 11, pane)
    for x, y in ((5, 9), (6, 8), (7, 7), (9, 6), (10, 5)):
        roof.putpixel((x, y), glint)
    for x0, y0 in ((0, 0), (14, 0), (0, 14), (14, 14)):
        fill(roof, x0, y0, x0 + 1, y0 + 1, COPPER[2])
        roof.putpixel((x0, y0), COPPER[3])
        roof.putpixel((x0 + 1, y0 + 1), COPPER[1])
    save(roof, "bio_factory_roof")

    frames = []
    for f in range(8):
        t = f / 8 * 2 * math.pi
        top = img()
        # deck lip, trench, ivory collar, then the culture pool bubbling in 2px cells
        mottle(top, 0, 0, 15, 15, DECK[3], DECK[4], 8)
        ring(top, 1, DECK[0])
        ring(top, 2, IVORY[3], IVORY[1])
        ring(top, 3, DECK[0])
        for y in range(4, 12):
            for x in range(4, 12):
                cell = (x // 2 * 5 + y // 2 * 3) % 8
                heat = 0.5 + 0.5 * math.sin(t + cell * math.pi / 4)
                top.putpixel((x, y), CRIMSON[1 + min(3, int(heat * 4))])
        frames.append(top)
    save(stack(frames), "bio_factory_base_top", frametime=4, interpolate=True)
    models("bio_factory", "bio_factory_base_side", "bio_factory_base_top")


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
