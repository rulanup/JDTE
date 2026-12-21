"""Hand-designed JDTE sprites drawn in Just Dire Things' slate/teal style (used by generate_jdt_style_textures)."""
import json
import math
import os

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src/main/resources/assets/jdte")


def rgb(value, alpha=255):
    return tuple(int(value[i:i + 2], 16) for i in (1, 3, 5)) + (alpha,)


# JDT machine/tool slate palette, dark -> light.
SLATE = [rgb(c) for c in ("#2a3e45", "#36525b", "#44646c", "#53777e", "#6a9799", "#85b9b4", "#b3e8de",
                          "#ccf4ec", "#e4fff9")]
SCREEN = [rgb(c) for c in ("#14181f", "#1a1d27", "#1f353b", "#2b464e")]
WOOD = [rgb(c) for c in ("#3c2616", "#5e3c22", "#7e5430", "#9c6e40", "#b88a56")]
GOLD = [rgb(c) for c in ("#5a3a16", "#8a5e26", "#b8873a", "#d6ad5e", "#efd79a")]
VIOLET = [rgb(c) for c in ("#2c1838", "#48285a", "#6b3a7e", "#8e52a2", "#b679c8", "#d8a8e6", "#f2dcf8")]
GLOWY = [rgb(c) for c in ("#b89a3a", "#d8bc56", "#ecd478", "#f6e6a0", "#fff4c8", "#ffffff")]
ROSE = [rgb(c) for c in ("#4a1a26", "#74283a", "#a03c50", "#c85a68", "#e48890", "#f6c0c0")]
LIFE_FLUID = [rgb(c) for c in ("#6e2234", "#9a3448", "#c24a5e", "#e06c7a", "#f4a0a8")]
CYAN = [rgb(c) for c in ("#1e4c56", "#2f7884", "#4aa8b0", "#7ccfd0", "#c8f2ee")]
GREEN = [rgb(c) for c in ("#244a1c", "#3c7a2e", "#5ea444", "#8ccc66", "#d0f0b0")]
CLEAR = (0, 0, 0, 0)


# --------------------------------------------------------------------------------------------- helpers

def new(w=16, h=16):
    return Image.new("RGBA", (w, h), CLEAR)


def put(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), c)


def fill(img, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(img, x, y, c)


def bevel(img, x0, y0, x1, y1, light, mid, dark, outline=None):
    fill(img, x0, y0, x1, y1, mid)
    for x in range(x0, x1 + 1):
        put(img, x, y0, light)
        put(img, x, y1, dark)
    for y in range(y0, y1 + 1):
        put(img, x0, y, light)
        put(img, x1, y, dark)
    if outline:
        for x in range(x0, x1 + 1):
            put(img, x, y0 - 1, outline)
            put(img, x, y1 + 1, outline)
        for y in range(y0, y1 + 1):
            put(img, x0 - 1, y, outline)
            put(img, x1 + 1, y, outline)


def art(img, rows, colors, ox=0, oy=0):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in colors:
                put(img, ox + x, oy + y, colors[ch])


def outline(img, color, inner=True):
    """Darken the outer ring of an opaque shape (JDT items have a dark 1px rim)."""
    src = img.copy()
    for y in range(img.height):
        for x in range(img.width):
            if src.getpixel((x, y))[3] == 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if not (0 <= nx < img.width and 0 <= ny < img.height) or src.getpixel((nx, ny))[3] == 0:
                    img.putpixel((x, y), color)
                    break
    return img


def diagonal(img, u0, u1, half, shade, ramp, edge=None):
    """Fill the band of a bottom-left -> top-right tool. u runs along the tool, v across it."""
    for y in range(16):
        for x in range(16):
            u, v = x - y, x + y - 15
            if u0 <= u <= u1 and abs(v) <= half(u):
                img.putpixel((x, y), shade(u, v, ramp))
    return img


def tool_shade(u, v, ramp):
    return ramp[3] if v < 0 else ramp[2] if v == 0 else ramp[1]


def save_png(img, kind, name, mcmeta=None):
    path = os.path.join(ASSETS, "textures", kind, name + ".png")
    img.save(path, optimize=True)
    meta = path + ".mcmeta"
    if mcmeta is not None:
        with open(meta, "w", newline="\n") as f:
            f.write(json.dumps(mcmeta, indent=2) + "\n")
    elif os.path.exists(meta):
        os.remove(meta)


def save_model(kind, name, data):
    with open(os.path.join(ASSETS, "models", kind, name + ".json"), "w", newline="\n") as f:
        f.write(json.dumps(data, indent=2) + "\n")


def stack(frames):
    out = new(16, 16 * len(frames))
    for i, f in enumerate(frames):
        out.paste(f, (0, 16 * i))
    return out


def recolor(img, mapping):
    out = img.copy()
    px = out.load()
    for y in range(out.height):
        for x in range(out.width):
            key = "#%02x%02x%02x" % px[x, y][:3]
            if px[x, y][3] and key in mapping:
                px[x, y] = rgb(mapping[key], px[x, y][3])
    return out


# --------------------------------------------------------------------------------------------- JDT casing

JDT_RED_TO = lambda accent: {"#ff0000": accent[3], "#bf0b01": accent[2], "#aa0f01": accent[1]}


def hexes(ramp):
    return ["#%02x%02x%02x" % c[:3] for c in ramp]


def casing_side(jdt, accent):
    """JDT T1 machine side (generator) with its signal stripe recoloured, emboss removed for a free panel."""
    side = recolor(jdt.image("block/clickert1_side"), JDT_RED_TO(hexes(accent)))
    # Blank the face below the stripe band (rows 4..14) into a smooth JDT panel.
    for y in range(5, 15):
        for x in range(1, 15):
            put(side, x, y, SLATE[6])
    for x in range(1, 15):
        put(side, x, 4, SLATE[7])
        put(side, x, 14, SLATE[5])
    for y in range(4, 15):
        put(side, 0, y, SLATE[5])
        put(side, 15, y, SLATE[4])
    return side


def casing_bottom(jdt):
    return recolor(jdt.image("block/generatort1_bottom"), {})


# --------------------------------------------------------------------------------------------- goo controller

def goo_controller(jdt):
    v = hexes(VIOLET)
    side = casing_side(jdt, VIOLET[1:5])
    # Node-editor screen: three goo nodes wired together.
    bevel(side, 2, 6, 10, 13, SLATE[3], SCREEN[1], SLATE[7])
    fill(side, 3, 7, 9, 12, SCREEN[1])
    for x, y in ((4, 8), (8, 8), (6, 11)):
        fill(side, x - 1, y - 1, x, y, VIOLET[4])
        put(side, x - 1, y - 1, VIOLET[6])
    for x in range(5, 7):
        put(side, x, 8, CYAN[3])
    for y in range(9, 11):
        put(side, 4, y, CYAN[2])
        put(side, 7, y, CYAN[2])
    # Status column.
    bevel(side, 12, 6, 13, 13, SLATE[3], SCREEN[2], SLATE[7])
    for y, c in ((7, GREEN[3]), (9, VIOLET[4]), (11, CYAN[3])):
        put(side, 12, y, c)
        put(side, 13, y, c)
    save_png(side, "block", "goo_controller_side")

    top = recolor(jdt.image("block/clickert1_top"), {
        "#ff0000": v[4], "#bf0b01": v[3], "#aa0f01": v[2], "#e4fff9": "#d8a8e6", "#353940": "#48285a",
        "#26292e": "#2c1838"})
    # Goo conduits leaving the hub on all four sides.
    for i in range(0, 4):
        for a, b in ((7, i), (8, i), (7, 15 - i), (8, 15 - i), (i, 7), (i, 8), (15 - i, 7), (15 - i, 8)):
            put(top, a, b, VIOLET[3] if (a + b) % 2 else VIOLET[4])
    save_png(top, "block", "goo_controller_top")
    save_png(casing_bottom(jdt), "block", "goo_controller_bottom")
    save_model("block", "goo_controller", {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {"top": "jdte:block/goo_controller_top", "bottom": "jdte:block/goo_controller_bottom",
                     "side": "jdte:block/goo_controller_side"}})
    path = os.path.join(ASSETS, "textures/block/goo_controller.png")
    if os.path.exists(path):
        os.remove(path)


# --------------------------------------------------------------------------------------------- goo terminal

def goo_terminal():
    img = new()
    # antenna with a goo-violet signal tip
    put(img, 11, 0, VIOLET[5])
    put(img, 11, 1, SLATE[1])
    bevel(img, 3, 3, 12, 14, SLATE[7], SLATE[6], SLATE[4], SLATE[1])
    for x, y in ((2, 2), (13, 2), (2, 15), (13, 15)):
        put(img, x, y, CLEAR)
    put(img, 11, 2, SLATE[1])
    # screen
    fill(img, 4, 4, 11, 9, SLATE[2])
    fill(img, 5, 5, 10, 8, SCREEN[1])
    fill(img, 5, 5, 6, 6, VIOLET[4])
    put(img, 5, 5, VIOLET[6])
    fill(img, 9, 7, 10, 8, GREEN[3])
    put(img, 9, 7, GREEN[4])
    for x, y in ((7, 6), (8, 6), (8, 7)):
        put(img, x, y, CYAN[3])
    # keypad
    for y in (11, 12):
        for x in range(4, 12):
            put(img, x, y, SLATE[3] if (x + y) % 2 else SLATE[5])
    put(img, 10, 13, GREEN[3])
    put(img, 11, 13, VIOLET[4])
    save_png(img, "item", "goo_terminal")


# --------------------------------------------------------------------------------------------- brushes / sampler

def brush(name, bristle, drip):
    img = new()
    wood = lambda u, v, r: WOOD[0] if abs(v) >= 2 else (WOOD[3] if v < 0 else WOOD[2])
    diagonal(img, -14, -1, lambda u: 1 if u > -13 else 0.5, wood, WOOD)
    metal = lambda u, v, r: SLATE[1] if abs(v) >= 3 else (SLATE[7] if v < 0 else SLATE[5])
    diagonal(img, 0, 2, lambda u: 2, metal, SLATE)

    def hair(u, v, r):
        if abs(v) >= hairwidth(u):
            return bristle[1]
        if (u + v) % 4 == 0:
            return bristle[2]
        return bristle[4] if v < 0 else bristle[3]

    hairwidth = lambda u: 3 if u < 9 else (2 if u < 11 else 1)
    diagonal(img, 3, 12, hairwidth, hair, bristle)
    for x, y in drip:
        put(img, x, y, bristle[3])
    put(img, drip[-1][0], drip[-1][1], bristle[4])
    save_png(img, "item", name)


def block_sampler():
    img = new()
    grip = lambda u, v, r: SLATE[1] if abs(v) >= 1 and u % 2 == 0 else (SLATE[3] if v <= 0 else SLATE[2])
    diagonal(img, -14, -6, lambda u: 1, grip, SLATE)
    tube = lambda u, v, r: SLATE[1] if abs(v) >= 2 else (SLATE[7] if v < 0 else SLATE[5])
    diagonal(img, -5, 7, lambda u: 2, tube, SLATE)
    # glass window holding the core sample: grass, dirt and stone layers
    layers = {-3: "#5e8c3a", -2: "#7a5a3a", -1: "#7a5a3a", 0: "#8c6a46", 1: "#8a8a8a", 2: "#6f6f6f", 3: "#8a8a8a",
              4: "#9a9a9a"}
    for y in range(16):
        for x in range(16):
            u, v = x - y, x + y - 15
            if u in layers and abs(v) <= 1:
                c = rgb(layers[u])
                put(img, x, y, tuple(min(255, ch + 30) for ch in c[:3]) + (255,) if v < 0 else c)
    # cutting tip with a cyan sensing ring
    ring = lambda u, v, r: CYAN[3] if v <= 0 else CYAN[2]
    diagonal(img, 8, 8, lambda u: 2, ring, CYAN)
    bit = lambda u, v, r: SLATE[1] if abs(v) >= 1 else SLATE[6]
    diagonal(img, 9, 13, lambda u: 1 if u < 12 else 0, bit, SLATE)
    save_png(img, "item", "block_sampler")


# --------------------------------------------------------------------------------------------- glass gates

def ctm_atlas(tile_fn):
    atlas = new(64, 64)
    for tile in range(16):
        atlas.paste(tile_fn(tile), ((tile & 3) * 16, (tile >> 2) * 16))
    return atlas


def glass_tile(tile, interior, frame_light, frame_dark, rim, dashed=False):
    """bit0 top, bit1 right, bit2 bottom, bit3 left = linked (no border on that side)."""
    top, right, bottom, left = (not tile & 1), (not tile & 2), (not tile & 4), (not tile & 8)
    img = new()
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), interior(x, y))
    def border(x, y, color, along):
        if not dashed or along % 4 < 2:
            img.putpixel((x, y), color)
    for i in range(16):
        if top:
            border(i, 0, frame_light, i)
            if not dashed:
                img.putpixel((i, 1), rim) if 0 < i < 15 or True else None
        if left:
            border(0, i, frame_light, i)
            if not dashed:
                img.putpixel((1, i), rim)
        if bottom:
            border(i, 15, frame_dark, i)
        if right:
            border(15, i, frame_dark, i)
    # re-apply outer frame over the inner rim where sides meet
    for i in range(16):
        if top:
            border(i, 0, frame_light, i)
        if left:
            border(0, i, frame_light, i)
        if bottom:
            border(i, 15, frame_dark, i)
        if right:
            border(15, i, frame_dark, i)
    return img


def phase_interior(open_):
    def f(x, y):
        d = (x + y) % 16
        if open_:
            if d == 3 and (x - y) % 4 == 0:
                return (214, 196, 255, 120)
            return (160, 140, 210, 22)
        if d == 3 and (x < 9):
            return (226, 214, 255, 160)
        if d == 4 and (x < 8):
            return (196, 180, 244, 115)
        if d == 12 and 9 <= x <= 13:
            return (214, 200, 255, 130)
        if (x, y) in ((12, 3), (3, 12)):
            return (244, 238, 255, 190)
        return (150, 128, 205, 72)
    return f


def tide_interior(open_):
    def wave(x):
        return round(1.2 * math.sin(2 * math.pi * x / 16))
    def f(x, y):
        w = (y - wave(x)) % 8
        if open_:
            if w == 4 and x % 4 < 2:
                return (170, 232, 240, 120)
            return (80, 160, 190, 22)
        if w == 4:
            return (182, 238, 244, 165)
        if w == 5:
            return (120, 200, 220, 115)
        return (60, 140, 175, 78)
    return f


def gates():
    specs = {
        "phase_block": (phase_interior, rgb("#d8cdf2"), rgb("#6c5a92"), (176, 158, 226, 150)),
        "tide_gate": (tide_interior, rgb("#bfe6ee"), rgb("#2f6f86"), (130, 200, 218, 150)),
    }
    for name, (interior, light, dark, rim) in specs.items():
        for open_ in (False, True):
            suffix = "_open" if open_ else ""
            fl = light if not open_ else light[:3] + (210,)
            fd = dark if not open_ else dark[:3] + (210,)
            make = lambda t: glass_tile(t, interior(open_), fl, fd, rim, dashed=open_)
            save_png(make(0), "block", name + suffix)
            save_png(ctm_atlas(make), "block", name + suffix + "_connected")
            save_model("block", name + suffix, {
                "parent": "minecraft:block/cube_all", "render_type": "minecraft:translucent",
                "textures": {"all": f"jdte:block/{name}{suffix}"}})


# --------------------------------------------------------------------------------------------- glow / parasitic goo

def veins(seed_paths, pulse_frame=None, palette=VIOLET, paused=False):
    """Tendrils radiating from the centre to the edges; a pulse travels outwards along them."""
    img = new()
    for path in seed_paths:
        for d, (x, y) in enumerate(path):
            c = palette[2] if d % 3 else palette[3]
            if pulse_frame is not None and (d - pulse_frame * 2) % 8 in (0, 1):
                c = palette[5]
            put(img, x, y, c)
            # vein shadow below/right gives a little depth on the flat mat
            if img.getpixel((min(x + 1, 15), y))[3] == 0:
                put(img, x + 1, y, palette[1])
    return img


VEIN_PATHS = [
    [(8, 8), (8, 7), (9, 6), (9, 5), (10, 4), (10, 3), (11, 2), (12, 1), (12, 0)],
    [(8, 8), (9, 8), (10, 9), (11, 9), (12, 10), (13, 10), (14, 11), (15, 12)],
    [(8, 8), (7, 9), (7, 10), (6, 11), (6, 12), (5, 13), (5, 14), (4, 15)],
    [(8, 8), (7, 8), (6, 7), (5, 7), (4, 6), (3, 6), (2, 5), (1, 5), (0, 4)],
    [(10, 4), (11, 4), (12, 5), (13, 5), (14, 6)],
    [(6, 12), (5, 11), (4, 11), (3, 12), (2, 12)],
    [(4, 6), (4, 5), (3, 4), (3, 3), (2, 2)],
    [(12, 10), (12, 11), (12, 12), (11, 13), (11, 14)],
]


def pod_texture(palette):
    img = new()
    for y in range(16):
        for x in range(16):
            n = (x * 7 + y * 13) % 11
            c = palette[3] if n < 5 else palette[4] if n < 8 else palette[2]
            if (x + 2 * y) % 9 == 0:
                c = palette[5]
            img.putpixel((x, y), c)
    return img


def parasitic_goo():
    grey = [rgb(c) for c in ("#26222a", "#38323e", "#4c4454", "#615868", "#776e80", "#948aa0", "#b4acbe")]
    frames = [veins(VEIN_PATHS, f) for f in range(4)]
    save_png(stack(frames), "block", "parasitic_goo_veins", {"animation": {"frametime": 4}})
    save_png(veins(VEIN_PATHS, None, grey), "block", "parasitic_goo_veins_paused")
    save_png(pod_texture(VIOLET), "block", "parasitic_goo")
    save_png(pod_texture(grey), "block", "parasitic_goo_paused")
    for suffix in ("", "_paused"):
        save_model("block", "parasitic_goo" + suffix, splat_model(
            f"jdte:block/parasitic_goo_veins{suffix}", f"jdte:block/parasitic_goo{suffix}",
            [([5, 0, 6], [11, 1, 10]), ([6, 0, 5], [10, 1, 11]), ([6.5, 1, 6.5], [9.5, 2, 9.5]),
             ([2, 0, 11], [4, 1, 13]), ([12, 0, 3], [14, 1, 5])], emissive=False))
    # item: a lump of violet goo threaded with glowing veins
    item = new()
    for y in range(16):
        for x in range(16):
            d = math.hypot((x - 7.5) / 1.1, (y - 8.5) / 0.95) + 0.6 * math.sin(x * 1.7) * math.cos(y * 1.3)
            if d <= 6.0:
                lit = math.hypot(x - 5.5, y - 5.5)
                put(item, x, y, VIOLET[4] if lit < 2.5 else VIOLET[3] if d < 4.8 else VIOLET[2])
    for x, y in ((7, 8), (8, 8), (9, 7), (10, 6), (6, 9), (5, 10), (8, 9), (9, 10), (10, 11), (6, 7), (5, 6)):
        put(item, x, y, VIOLET[6] if (x + y) % 3 == 0 else VIOLET[5])
    for x, y in ((5, 4), (4, 5)):
        put(item, x, y, VIOLET[6])
    outline(item, VIOLET[0])
    save_png(item, "item", "parasitic_goo")
    save_model("item", "parasitic_goo", {"parent": "minecraft:item/generated",
                                         "textures": {"layer0": "jdte:item/parasitic_goo"}})


def splat_model(flat, lump, lumps, emissive):
    """A thin mat (cutout plane) plus a few low lumps; stays within the 2-pixel tall AmethystCluster box."""
    elements = [{
        "from": [0, 0.1, 0], "to": [16, 0.1, 16],
        "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#flat"},
                  "down": {"uv": [0, 0, 16, 16], "texture": "#flat"}}}]
    for a, b in lumps:
        faces = {d: {"texture": "#lump"} for d in ("up", "north", "south", "east", "west")}
        elements.append({"from": a, "to": b, "faces": faces})
    if emissive:
        for e in elements:
            e["neoforge_data"] = {"block_light": 15, "sky_light": 15}
    return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "ambientocclusion": False,
            "textures": {"flat": flat, "lump": lump, "particle": lump}, "elements": elements}


def glow_goo():
    frames_flat, frames_lump = [], []
    for f in range(4):
        flat = new()
        lump = new()
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - 7.5, y - 7.5) + 0.9 * math.sin(x * 1.3 + y * 0.7)
                if d <= 7.2:
                    c = GLOWY[1] if d > 6.2 else GLOWY[2] if d > 4.5 else GLOWY[3]
                    put(flat, x, y, c)
                n = (x * 5 + y * 3 + f * 4) % 16
                put(lump, x, y, GLOWY[5] if n == 0 else GLOWY[4] if n < 5 else GLOWY[3])
        # drifting sparkles on the mat
        for i, (x, y) in enumerate(((4, 5), (10, 4), (11, 10), (5, 11), (8, 8))):
            if (i + f) % 2 == 0 and flat.getpixel((x, y))[3]:
                put(flat, x, y, GLOWY[5])
        frames_flat.append(flat)
        frames_lump.append(lump)
    save_png(stack(frames_flat), "block", "glow_goo_mat", {"animation": {"frametime": 8, "interpolate": True}})
    save_png(stack(frames_lump), "block", "glow_goo", {"animation": {"frametime": 8, "interpolate": True}})
    save_model("block", "glow_goo", splat_model(
        "jdte:block/glow_goo_mat", "jdte:block/glow_goo",
        [([5, 0, 6], [11, 1, 10]), ([6, 0, 5], [10, 1, 11]), ([3, 0, 10], [5, 0.5, 12]),
         ([11, 0, 4], [13, 0.5, 6])], emissive=True))
    # item: a glowing droplet with sparkles
    item = new()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, (y - 9) * 1.05)
            tip = y < 9 and abs(x - 7.5) <= (y - 2) * 0.7
            if d <= 4.6 or tip:
                lit = math.hypot(x - 6, y - 7.5)
                put(item, x, y, GLOWY[5] if lit < 1.1 else GLOWY[4] if lit < 2.4 else GLOWY[3] if d < 3.6 else GLOWY[2])
    outline(item, GLOWY[0])
    for x, y in ((2, 4), (13, 3), (13, 12), (2, 13)):
        put(item, x, y, GLOWY[4])
    save_png(item, "item", "glow_goo")
    save_model("item", "glow_goo", {"parent": "minecraft:item/generated",
                                    "textures": {"layer0": "jdte:item/glow_goo"}})


# --------------------------------------------------------------------------------------------- clone line

def module(name, accent, icon, icon_colors):
    img = new()
    bevel(img, 3, 1, 12, 13, SLATE[7], SLATE[6], SLATE[4], SLATE[1])
    for x in range(4, 12):
        put(img, x, 2, accent[3])
    put(img, 4, 2, accent[4])
    fill(img, 4, 4, 11, 10, SLATE[2])
    fill(img, 5, 5, 10, 9, SCREEN[1])
    art(img, icon, icon_colors, 5, 5)
    for x in (4, 6, 8, 10):
        put(img, x, 14, GOLD[3])
        put(img, x + 1, 14, GOLD[1])
        put(img, x, 15, GOLD[2])
    save_png(img, "item", name)


def clone_modules():
    r = {"a": ROSE[2], "b": ROSE[3], "c": ROSE[5]}
    module("life_support_module", ROSE, [
        "aa..aa",
        "accaba",
        "ababba",
        ".abba.",
        "..aa..",
    ], r)
    o = [rgb(c) for c in ("#5a2a14", "#8a4422", "#b8643a", "#d88a56", "#f2c08e")]
    module("recovery_module", o, [
        "w....w",
        "a....a",
        "a.yy.a",
        "ab..ba",
        ".bbbb.",
    ], {"w": SLATE[8], "a": o[3], "b": o[2], "y": GOLD[4]})
    module("harvest_module", GREEN, [
        "...yY.",
        "..yYy.",
        ".yYy..",
        ".gy...",
        "g.....",
    ], {"y": GOLD[3], "Y": GOLD[4], "g": GREEN[2]})


def memory_chip():
    img = new()
    art(img, [
        "....aaaaaaa.....",
        "...abbbbbbba....",
        "..abccccccba....",
        "..abcddddcba....",
        "..abcdeedcba....",
        "..abcdeedcba....",
        "..abcddddcba....",
        "..abccccccba....",
        "..abffffffba....",
        "..abfggggfba....",
        "..abffffffba....",
        "..abbbbbbbba....",
        "..ahihihihia....",
        "..ahihihihia....",
        "...aaaaaaaa.....",
    ], {"a": SLATE[0], "b": SLATE[3], "c": SCREEN[1], "d": CYAN[1], "e": CYAN[4], "f": SLATE[5],
        "g": SLATE[2], "h": GOLD[3], "i": GOLD[1]}, 2, 1)
    save_png(img, "item", "memory_chip")


def core(name, orb, metal, ring_full):
    img = new()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            ang = math.degrees(math.atan2(y - 7.5, x - 7.5)) % 90
            if 5.2 <= d <= 6.6 and (ring_full or abs(ang - 45) < 22):
                put(img, x, y, metal[3] if (x + y) < 15 else metal[2])
            if d <= 4.4:
                lit = math.hypot(x - 6, y - 6)
                c = orb[4] if lit < 1.2 else orb[3] if lit < 2.6 else orb[2] if d < 3.6 else orb[1]
                put(img, x, y, c)
    # swirl of consciousness inside the orb
    for x, y in ((8, 9), (9, 8), (9, 9), (7, 10), (6, 9)):
        put(img, x, y, orb[4] if (x + y) % 2 else orb[3])
    outline(img, orb[0] if not ring_full else metal[0])
    if ring_full:
        for x, y in ((7, 1), (14, 7), (8, 14), (1, 8)):
            put(img, x, y, CYAN[4])
    save_png(img, "item", name)


def chamber_textures(jdt):
    """Clone chamber: JDT casing with a tall glass vat of life fluid and a forming body."""
    frames = []
    for f in range(4):
        side = casing_side(jdt, ROSE[1:5])
        bevel(side, 3, 5, 12, 14, SLATE[3], LIFE_FLUID[2], SLATE[7])
        fill(side, 4, 6, 11, 13, LIFE_FLUID[2])
        for y in range(6, 14):
            put(side, 4, y, LIFE_FLUID[3])
        art(side, [
            "..aa..",
            "..aa..",
            ".aaaa.",
            "a.aa.a",
            "..aa..",
            ".a..a.",
            ".a..a.",
        ], {"a": LIFE_FLUID[0]}, 5, 6)
        for i, (x, y0) in enumerate(((5, 13), (10, 12), (9, 13))):
            y = 6 + (y0 - 6 - f * 2 - i) % 8
            put(side, x, y, LIFE_FLUID[4])
        frames.append(side)
    save_png(stack(frames), "block", "clone_chamber_side", {"animation": {"frametime": 6}})
    top = recolor(jdt.image("block/clickert1_top"), {
        "#ff0000": "#e06c7a", "#bf0b01": "#c24a5e", "#aa0f01": "#9a3448", "#e4fff9": "#f4a0a8",
        "#353940": "#9a3448", "#26292e": "#6e2234"})
    save_png(top, "block", "clone_chamber_top")
    save_png(casing_bottom(jdt), "block", "clone_chamber_bottom")
    cube("clone_chamber")


def life_support_textures(jdt):
    frames = []
    heartbeat = [0, 0, 0, -1, 1, -2, 0, 0]
    for f in range(8):
        side = casing_side(jdt, GREEN[1:5])
        # life fluid gauge
        bevel(side, 2, 5, 3, 13, SLATE[3], LIFE_FLUID[2], SLATE[7])
        fill(side, 2, 5, 3, 7, SCREEN[2])
        fill(side, 2, 8, 3, 13, LIFE_FLUID[2])
        put(side, 2, 8, LIFE_FLUID[4])
        # vitals monitor with a scrolling heartbeat
        bevel(side, 6, 5, 13, 10, SLATE[3], SCREEN[1], SLATE[7])
        fill(side, 7, 6, 12, 9, SCREEN[1])
        for x in range(7, 13):
            put(side, x, 8 + heartbeat[(x + f) % 8], GREEN[3])
        # energy bar and link lamp
        for x in range(6, 14):
            put(side, x, 12, rgb("#d6ad5e") if x < 6 + (f % 4) + 4 else SCREEN[2])
        put(side, 13, 13, CYAN[3] if f % 2 else CYAN[1])
        frames.append(side)
    save_png(stack(frames), "block", "clone_life_support_side", {"animation": {"frametime": 3}})
    top = recolor(jdt.image("block/clickert1_top"), {
        "#ff0000": "#8ccc66", "#bf0b01": "#5ea444", "#aa0f01": "#3c7a2e", "#e4fff9": "#c8f2ee",
        "#353940": "#2f7884", "#26292e": "#1e4c56"})
    save_png(top, "block", "clone_life_support_top")
    save_png(casing_bottom(jdt), "block", "clone_life_support_bottom")
    cube("clone_life_support")


def cube(name):
    save_model("block", name, {
        "parent": "minecraft:block/cube_bottom_top",
        "textures": {"top": f"jdte:block/{name}_top", "bottom": f"jdte:block/{name}_bottom",
                     "side": f"jdte:block/{name}_side"}})
    path = os.path.join(ASSETS, f"textures/block/{name}.png")
    if os.path.exists(path):
        os.remove(path)


# --------------------------------------------------------------------------------------------- entry points

def devices(jdt):
    gates()
    goo_controller(jdt)


def tools(jdt):
    goo_terminal()
    brush("goo_brush", VIOLET[1:], [(13, 7), (13, 8)])
    brush("glow_goo_brush", GLOWY, [(13, 7), (13, 8)])
    block_sampler()


def goo_patches(jdt):
    glow_goo()
    parasitic_goo()


def clone_items(jdt):
    clone_modules()
    memory_chip()
    core("consciousness_core", ROSE, GOLD, False)
    core("advanced_consciousness_core", CYAN, [rgb(c) for c in ("#2c2034", "#5a4466", "#8a7096", "#b49cc0", "#ddd0e4")],
         True)
    chamber_textures(jdt)
    life_support_textures(jdt)
