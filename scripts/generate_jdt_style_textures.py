"""Regenerate JDTE material, goo and tool textures in Just Dire Things' art style.

JDT's own sprites (ferricore/blazegold/celestigem/eclipse alloy, tiered coal, goo blocks, wands) are
gradient-mapped onto each JDTE material palette, so shapes, outlines and shading match JDT exactly.
The JDT jar is read from the Gradle cache.

    python -I scripts/generate_jdt_style_textures.py
"""
import glob
import io
import json
import os
import zipfile

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/assets/jdte/textures")
JAR_GLOB = os.path.expanduser(
    "~/.gradle/caches/modules-2/files-2.1/curse.maven/just-dire-things-1002348/*/*/*.jar")


def hexes(*values):
    return [tuple(int(v[i:i + 2], 16) for i in (1, 3, 5)) for v in values]


# Dark -> light ramps.
PALETTES = {
    "rockvein_iron": hexes("#1c2220", "#353f3a", "#56645a", "#7d8f7c", "#a9b9a0", "#d6e0c8", "#f4f8ea"),
    "ashbloom_gold": hexes("#2e1208", "#5e2410", "#9a4418", "#cf6f22", "#eda03a", "#f9cd6a", "#fff3b8"),
    "starprism": hexes("#151c38", "#2a3d6e", "#46679e", "#6e98cc", "#a2c8ec", "#d4ecff", "#ffffff"),
    "tide_etched_alloy": hexes("#1c1222", "#36243e", "#57405e", "#7c6282", "#a588a6", "#cbb0c6", "#eedce8"),
    "flintvein_coal": hexes("#0b0d0b", "#171c17", "#263026", "#3c4836", "#5e6646", "#9a8f52", "#d8c470"),
    "scarlet_ember": hexes("#160404", "#3c0a0a", "#721510", "#ae2c16", "#e05a20", "#fb9a3a", "#ffd878"),
    "starcrown_coal": hexes("#05071a", "#0d1636", "#172a64", "#22489e", "#3478d0", "#6cb6f0", "#c4f0ff"),
    "dusk_eclipse_ember": hexes("#0a0410", "#1e0c30", "#381658", "#5a2488", "#8840c0", "#b878e8", "#ecc8ff"),
    # Goo
    "rockmarrow_goo": hexes("#181b15", "#2c3226", "#46503b", "#677356", "#8f9a76", "#bcc49e", "#e4e8cc"),
    "embercalyx_goo": hexes("#240c04", "#4c1a08", "#80300c", "#b85414", "#e08024", "#f6b44c", "#ffe29a"),
    "starpendant_goo": hexes("#0e1426", "#1c2a48", "#2e4672", "#4a6a9c", "#7496c4", "#a8c6e6", "#e0f0ff"),
    "dusktide_goo": hexes("#160e1c", "#2a1c34", "#44304e", "#64496c", "#8a6890", "#b493b4", "#e0c8dc"),
    "morph_goo": hexes("#061816", "#0c2c2a", "#14484a", "#1e6a6a", "#30948c", "#5ec4b2", "#b2f0de"),
    "pattern_goo": hexes("#1c140c", "#342618", "#523e26", "#745a38", "#9a7c52", "#c2a678", "#ead6aa"),
    "life_goo": hexes("#240a10", "#46141e", "#6e2230", "#9a3644", "#c4565c", "#e48880", "#fcc4b4"),
    "terrain_goo_blank": hexes("#181208", "#2c2214", "#463620", "#644e30", "#866a44", "#ac9062", "#d6be92"),
    "terrain_goo_frost": hexes("#101c2a", "#1e3246", "#344f68", "#52748e", "#7ea0b6", "#b2cede", "#eaf8ff"),
    "terrain_goo_mycelium": hexes("#160e18", "#2a1c2c", "#42304a", "#5e4866", "#7e6684", "#a28ca4", "#d2c2d0"),
    "terrain_goo_reef": hexes("#081a1c", "#0e3036", "#164e52", "#267068", "#3e9680", "#e07a6a", "#ffc0a8"),
    "parasitic_goo": hexes("#0e1406", "#1c280c", "#304214", "#4a621c", "#6a8826", "#9cb63a", "#d6ec7c"),
    "glow_goo": hexes("#3a2404", "#6a4408", "#a06c10", "#d0981c", "#f0c43a", "#fce67a", "#fffbd6"),
    # Devices
    "phase": hexes("#140e1c", "#261c32", "#3a2c4a", "#504064", "#6a5880", "#8a78a0", "#b0a2c2"),
    "tide": hexes("#081620", "#102838", "#1a3e52", "#285870", "#3a768e", "#5a98ae", "#88bccc"),
    "goo_controller": hexes("#141a1c", "#222c30", "#344248", "#4a5c62", "#667a80", "#8a9ea2", "#b6c8ca"),
    "mother_rock": hexes("#3e3e3e", "#5a5a5a", "#787878", "#969696", "#b4b4b4", "#d2d2d2", "#eeeeee"),
    "bio_mother_rock": hexes("#1e1014", "#382026", "#54343a", "#704a50", "#8c6268", "#aa8084", "#cca8aa"),
}

GLOW = {
    "cyan": hexes("#1a6a72", "#2eb2b8", "#6ef2ec", "#e0fffa"),
    "teal": hexes("#126058", "#22a08a", "#5ee0c0", "#d0fff0"),
    "green": hexes("#2a6a12", "#4ea81c", "#8ee83a", "#e4ffb8"),
    "violet": hexes("#4a1a78", "#8a3ad0", "#c888ff", "#f4e0ff"),
    "amber": hexes("#7a3a08", "#c06a12", "#f6a82a", "#fff0a0"),
}

MATERIALS = {
    # name: (raw item, ingot item or None, ingot name, block, cluster ore)
    "rockvein_iron": ("raw_ferricore", "ferricore_ingot", "rockvein_iron_ingot", "ferricore_block", "raw_ferricore_ore"),
    "ashbloom_gold": ("raw_blazegold", "blazegold_ingot", "ashbloom_gold_ingot", "blazegold_block", "raw_blazegold_ore"),
    "starprism": ("raw_ferricore", "ferricore_ingot", "starprism_ingot", "celestigem_block", "raw_celestigem_ore"),
    "tide_etched_alloy": ("raw_eclipsealloy", "eclipsealloy_ingot", "tide_etched_alloy_ingot", "eclipsealloy_block",
                          "raw_eclipsealloy_ore"),
}
COALS = {
    # name: (item name, tier)
    "flintvein_coal": ("flintvein_coal", 1),
    "scarlet_ember": ("scarlet_ember", 2),
    "starcrown_coal": ("starcrown_coal", 3),
    "dusk_eclipse_ember": ("dusk_eclipse_ember", 4),
}
GOOS = ["rockmarrow_goo", "embercalyx_goo", "starpendant_goo", "dusktide_goo", "morph_goo", "pattern_goo"]


class Jdt:
    def __init__(self):
        jars = sorted(glob.glob(JAR_GLOB))
        if not jars:
            raise SystemExit("Just Dire Things jar not found in the Gradle cache; run ./gradlew compileJava first")
        self.zip = zipfile.ZipFile(jars[-1])

    def image(self, path):
        data = self.zip.read(f"assets/justdirethings/textures/{path}.png")
        return Image.open(io.BytesIO(data)).convert("RGBA")

    def text(self, path):
        return self.zip.read(f"assets/justdirethings/textures/{path}").decode()


def lum(pixel):
    r, g, b = pixel[:3]
    return 0.299 * r + 0.587 * g + 0.114 * b


def ramp(palette, t):
    t = min(max(t, 0.0), 1.0) * (len(palette) - 1)
    i = min(int(t), len(palette) - 2)
    f = t - i
    a, b = palette[i], palette[i + 1]
    return tuple(round(a[k] + (b[k] - a[k]) * f) for k in range(3))


def gradient_map(image, palette, lo=None, hi=None, gamma=1.0):
    """Map luminance onto a palette. lo/hi default to the image's own opaque range."""
    image = image.copy()
    px = image.load()
    values = [lum(px[x, y]) for y in range(image.height) for x in range(image.width) if px[x, y][3] > 0]
    if not values:
        return image
    lo = min(values) if lo is None else lo
    hi = max(values) if hi is None else hi
    span = max(hi - lo, 1)
    for y in range(image.height):
        for x in range(image.width):
            p = px[x, y]
            if p[3] == 0:
                continue
            t = ((lum(p) - lo) / span) ** gamma
            px[x, y] = ramp(palette, t) + (p[3],)
    return image


def save(image, kind, name, mcmeta=None):
    path = os.path.join(OUT, kind, name + ".png")
    image.save(path, optimize=True)
    meta = path + ".mcmeta"
    if mcmeta is not None:
        with open(meta, "w", newline="\n") as f:
            f.write(json.dumps(mcmeta, indent=2) + "\n")
    elif os.path.exists(meta):
        os.remove(meta)


def put(image, x, y, color):
    if 0 <= x < image.width and 0 <= y < image.height:
        image.putpixel((x, y), tuple(color) + (255,) if len(color) == 3 else tuple(color))


def draw(image, rows, colors, ox=0, oy=0):
    """Paint a small sprite: rows of characters, '.' is skipped, other chars index into colors."""
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != "." and ch != " ":
                put(image, ox + x, oy + y, colors[ch])


def frames(image):
    return [image.crop((0, i * image.width, image.width, (i + 1) * image.width))
            for i in range(image.height // image.width)]


def stack(parts):
    out = Image.new("RGBA", (parts[0].width, parts[0].height * len(parts)))
    for i, part in enumerate(parts):
        out.paste(part, (0, i * part.height))
    return out


# --------------------------------------------------------------------------------------------- materials

def materials(jdt):
    for name, (raw, ingot, ingot_name, block, ore) in MATERIALS.items():
        pal = PALETTES[name]
        save(gradient_map(jdt.image(f"item/{raw}"), pal), "item", f"raw_{name}")
        save(gradient_map(jdt.image(f"item/{ingot}"), pal), "item", ingot_name)
        save(gradient_map(jdt.image(f"block/{block}"), pal), "block", f"{name}_block")
        save(gradient_map(jdt.image(f"block/{ore}"), pal), "block", f"raw_{name}_cluster")
    for name, (item, tier) in COALS.items():
        pal = PALETTES[name]
        save(gradient_map(jdt.image(f"item/coal_t{tier}"), pal), "item", item)
        save(gradient_map(jdt.image(f"block/coalblock_t{tier}"), pal), "block", f"{name}_block")
        save(gradient_map(jdt.image(f"block/raw_coal_t{tier}_ore"), pal), "block", f"raw_{name}_cluster")


# --------------------------------------------------------------------------------------------- goo

def goo_strip(jdt, palette):
    """JDT's living goo animation (4 frames) gradient-mapped with one shared range so frames stay stable."""
    source = jdt.image("block/gooblock_tier1")
    values = [lum(source.getpixel((x, y))) for y in range(source.height) for x in range(source.width)
              if source.getpixel((x, y))[3] > 0]
    return gradient_map(source, palette, min(values), max(values))


def dormant(jdt, palette):
    dull = [tuple(round(c * 0.55 + sum(col) / 3 * 0.25) for c in col) for col in palette]
    return gradient_map(jdt.image("block/gooblock_tier1_dead"), dull)


def goo_mcmeta(jdt):
    return json.loads(jdt.text("block/gooblock_tier1.png.mcmeta"))


# A small glowing gem pressed into the top face; its colour tells the catalyst goos apart from above.
EMBLEM = ["..a...", ".aba..", "abcba.", ".aba..", "..a...", "......"]
EMBLEM_GLOW = {
    "rockmarrow_goo": "green", "embercalyx_goo": "teal", "starpendant_goo": "cyan",
    "dusktide_goo": "violet", "morph_goo": "amber", "pattern_goo": "cyan",
}


def goo(jdt):
    meta = goo_mcmeta(jdt)
    for name in GOOS:
        pal = PALETTES[name]
        side = goo_strip(jdt, pal)
        save(side, "block", f"{name}_side", meta)
        glow = GLOW[EMBLEM_GLOW[name]]
        tops = []
        for i, frame in enumerate(frames(side)):
            frame = frame.copy()
            pulse = [glow[0], glow[1 + (i % 2)], glow[2 + (i % 2)]]
            draw(frame, EMBLEM, {"a": glow[0], "b": pulse[1], "c": pulse[2]}, 6, 6)
            tops.append(frame)
        save(stack(tops), "block", f"{name}_top", meta)
        save(dormant(jdt, pal), "block", f"{name}_dormant")
    for name in ["life_goo", "parasitic_goo", "glow_goo",
                 "terrain_goo_blank", "terrain_goo_frost", "terrain_goo_mycelium", "terrain_goo_reef"]:
        save(goo_strip(jdt, PALETTES[name]), "block", name, meta)
    save(dormant(jdt, PALETTES["parasitic_goo"]), "block", "parasitic_goo_paused")


def mother_rocks(jdt):
    # Base is tinted by MineralGrowthColors, so keep it a light neutral stone.
    stone = gradient_map(jdt.image("block/gooblock_tier1_dead"), PALETTES["mother_rock"])
    save(stone, "block", "mineral_mother_rock")
    save(gradient_map(jdt.image("block/gooblock_tier1_dead"), PALETTES["bio_mother_rock"]), "block",
         "bio_mother_rock")


# --------------------------------------------------------------------------------------------- devices

def framed_panel(jdt, palette):
    """JDT metal block frame (eclipse alloy) recoloured: bevelled border + inset panel."""
    return gradient_map(jdt.image("block/eclipsealloy_block"), palette)


def border_mask(size=16):
    return lambda x, y: x < 2 or y < 2 or x >= size - 2 or y >= size - 2


def connected(base, panel_fill, open_center):
    """4x4 atlas indexed by ConnectedPhaseModel: bit0 top, bit1 right, bit2 bottom, bit3 left linked."""
    atlas = Image.new("RGBA", (64, 64))
    for tile in range(16):
        top, right, bottom, left = (tile >> 0) & 1, (tile >> 1) & 1, (tile >> 2) & 1, (tile >> 3) & 1
        img = base.copy()
        for y in range(16):
            for x in range(16):
                linked = (top and y < 2) or (bottom and y >= 14) or (left and x < 2) or (right and x >= 14)
                corner = (x < 2 or x >= 14) and (y < 2 or y >= 14)
                if not linked:
                    continue
                if corner:
                    # keep a corner post only where both touching sides are unlinked
                    vertical = (y < 2 and top) or (y >= 14 and bottom)
                    horizontal = (x < 2 and left) or (x >= 14 and right)
                    if not (vertical and horizontal):
                        continue
                img.putpixel((x, y), panel_fill(x, y))
        atlas.paste(img, ((tile & 3) * 16, (tile >> 2) * 16))
    return atlas


def gate(jdt, name, palette, glow, emblem):
    panel = framed_panel(jdt, palette)
    closed = panel.copy()
    draw(closed, emblem, {"a": glow[0], "b": glow[1], "c": glow[2], "d": glow[3]}, 3, 3)
    fill = lambda x, y: closed.getpixel((4 + (x % 8), 4 + (y % 8)))
    save(closed, "block", name)
    save(connected(closed, lambda x, y: panel.getpixel((7, 7)), False), "block", f"{name}_connected")
    # Open state: only the frame remains, with glowing corner studs.
    opened = Image.new("RGBA", (16, 16))
    inside = border_mask()
    for y in range(16):
        for x in range(16):
            if inside(x, y):
                opened.putpixel((x, y), panel.getpixel((x, y)))
    for x, y in [(1, 1), (14, 1), (1, 14), (14, 14)]:
        opened.putpixel((x, y), glow[2] + (255,))
    save(opened, "block", f"{name}_open")
    save(connected(opened, lambda x, y: (0, 0, 0, 0), True), "block", f"{name}_open_connected")


PHASE_EMBLEM = [
    "..........",
    "....aa....",
    "...abba...",
    "..abccba..",
    ".abcddcba.",
    ".abcddcba.",
    "..abccba..",
    "...abba...",
    "....aa....",
    "..........",
]
TIDE_EMBLEM = [
    "..........",
    "..........",
    ".bb...bb..",
    "bccb.bccb.",
    "a..bcb..bc",
    "..........",
    ".bb...bb..",
    "bccb.bccb.",
    "a..bcb..bc",
    "..........",
]
CONTROLLER = [
    "....aa....",
    "...abba...",
    "..ab..ba..",
    ".ab.cc.ba.",
    "ab.cddc.ba",
    "ab.cddc.ba",
    ".ab.cc.ba.",
    "..ab..ba..",
    "...abba...",
    "....aa....",
]


def devices(jdt):
    gate(jdt, "phase_block", PALETTES["phase"], GLOW["cyan"], PHASE_EMBLEM)
    gate(jdt, "tide_gate", PALETTES["tide"], GLOW["teal"], TIDE_EMBLEM)
    controller = framed_panel(jdt, PALETTES["goo_controller"])
    g = GLOW["green"]
    draw(controller, CONTROLLER, {"a": g[0], "b": g[1], "c": g[2], "d": g[3]}, 3, 3)
    save(controller, "block", "goo_controller")


def tools(jdt):
    # Brushes: JDT time wand body with a goo-coloured bristle head instead of the crystal.
    wand = jdt.image("item/time_wand")
    for name, head in [("goo_brush", PALETTES["rockmarrow_goo"]), ("glow_goo_brush", PALETTES["glow_goo"])]:
        img = wand.copy()
        px = img.load()
        for y in range(16):
            for x in range(16):
                p = px[x, y]
                if p[3] and p[1] > p[0] + 20 and p[1] > p[2] + 20:  # green crystal pixels
                    t = (lum(p) - 40) / 200
                    px[x, y] = ramp(head, 0.35 + t * 0.65) + (p[3],)
        save(img, "item", name)
    # Terminal: JDT machine settings copier body, goo-green screen.
    copier = jdt.image("item/machine_settings_copier")
    px = copier.load()
    for y in range(16):
        for x in range(16):
            p = px[x, y]
            if p[3] and p[1] > p[0] + 25 and p[1] > p[2] + 10:
                px[x, y] = ramp(GLOW["green"], (lum(p) - 60) / 170) + (p[3],)
    save(copier, "item", "goo_terminal")
    # Block sampler: JDT polymorphic wand recoloured slate with a cyan sampling tip.
    sampler = gradient_map(jdt.image("item/polymorphic_wand"), PALETTES["goo_controller"])
    tip = jdt.image("item/polymorphic_wand")
    spx, tpx = sampler.load(), tip.load()
    for y in range(16):
        for x in range(16):
            p = tpx[x, y]
            if p[3] and x + (15 - y) >= 22:  # upper-right head
                spx[x, y] = ramp(GLOW["cyan"], lum(p) / 255) + (p[3],)
    save(sampler, "item", "block_sampler")


def main():
    jdt = Jdt()
    materials(jdt)
    goo(jdt)
    mother_rocks(jdt)
    devices(jdt)
    tools(jdt)


if __name__ == "__main__":
    main()
