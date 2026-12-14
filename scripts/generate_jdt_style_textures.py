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
import sys
import zipfile

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src/main/resources/assets/jdte/textures")
JAR_GLOB = os.path.expanduser(
    "~/.gradle/caches/modules-2/files-2.1/curse.maven/just-dire-things-1002348/*/*/*.jar")


def hexes(*values):
    return [tuple(int(v[i:i + 2], 16) for i in (1, 3, 5)) for v in values]


# Dark -> light ramps.
PALETTES = {
    "rockvein_iron": hexes("#1c2220", "#353f3a", "#56645a", "#7d8f7c", "#a9b9a0", "#d6e0c8", "#f4f8ea"),
    "ashbloom_gold": hexes("#2a160e", "#4c2816", "#74401f", "#9a5a2a", "#bd7c3c", "#d6a060", "#ead0a0"),
    "starprism": hexes("#151c38", "#2a3d6e", "#46679e", "#6e98cc", "#a2c8ec", "#d4ecff", "#ffffff"),
    "tide_etched_alloy": hexes("#1c1222", "#36243e", "#57405e", "#7c6282", "#a588a6", "#cbb0c6", "#eedce8"),
    "flintvein_coal": hexes("#0f1010", "#1b1d1c", "#2a2d2b", "#3d413d", "#565a52", "#76765f", "#9a9472"),
    "scarlet_ember": hexes("#140b0e", "#26121a", "#3e1c23", "#5e2a28", "#87392c", "#ab5038", "#c9785a"),
    "starcrown_coal": hexes("#0b0f1c", "#141c30", "#1f2c48", "#2e4264", "#425c84", "#6080a6", "#8fa8c8"),
    "dusk_eclipse_ember": hexes("#0e0a12", "#1a1222", "#281c34", "#3a2848", "#4f3862", "#6a4f80", "#8c74a0"),
    # Goo
    "rockmarrow_goo": hexes("#181b15", "#2c3226", "#46503b", "#677356", "#8f9a76", "#bcc49e", "#e4e8cc"),
    "embercalyx_goo": hexes("#22100a", "#3e1e12", "#5e2e1a", "#80442a", "#a2603c", "#c28456", "#dcae84"),
    "starpendant_goo": hexes("#0e1426", "#1c2a48", "#2e4672", "#4a6a9c", "#7496c4", "#a8c6e6", "#e0f0ff"),
    "dusktide_goo": hexes("#160e1c", "#2a1c34", "#44304e", "#64496c", "#8a6890", "#b493b4", "#e0c8dc"),
    "morph_goo": hexes("#0a1716", "#132826", "#1e3e3b", "#2c5653", "#40726b", "#5e9289", "#8cb8ad"),
    "pattern_goo": hexes("#1c140c", "#342618", "#523e26", "#745a38", "#9a7c52", "#c2a678", "#ead6aa"),
    "life_goo": hexes("#1e0c10", "#3a161c", "#5a2430", "#7c3844", "#9c5058", "#bc7474", "#d8a0a0"),
    "terrain_goo_blank": hexes("#181208", "#2c2214", "#463620", "#644e30", "#866a44", "#ac9062", "#d6be92"),
    "terrain_goo_frost": hexes("#101c2a", "#1e3246", "#344f68", "#52748e", "#7ea0b6", "#b2cede", "#eaf8ff"),
    "terrain_goo_mycelium": hexes("#160e18", "#2a1c2c", "#42304a", "#5e4866", "#7e6684", "#a28ca4", "#d2c2d0"),
    "terrain_goo_reef": hexes("#0c1a1c", "#14302f", "#1e4844", "#2c605a", "#3e7a70", "#6a948a", "#a8b8ac"),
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
    "cyan": hexes("#24606a", "#3e9aa2", "#7ccfd0", "#d4f4f2"),
    "teal": hexes("#1e5a52", "#348a7a", "#6cc0a8", "#cceee0"),
    "green": hexes("#2e5a22", "#4e8a36", "#86bc5e", "#d6f0c0"),
    "violet": hexes("#462a66", "#74509c", "#a888cc", "#e8dcf4"),
    "amber": hexes("#6a3e16", "#a0662a", "#d29a50", "#f4e2b4"),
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
    for name in ["life_goo",
                 "terrain_goo_blank", "terrain_goo_frost", "terrain_goo_mycelium", "terrain_goo_reef"]:
        save(goo_strip(jdt, PALETTES[name]), "block", name, meta)


def mother_rocks(jdt):
    # Base is tinted by MineralGrowthColors, so keep it a light neutral stone.
    stone = gradient_map(jdt.image("block/gooblock_tier1_dead"), PALETTES["mother_rock"])
    save(stone, "block", "mineral_mother_rock")
    save(gradient_map(jdt.image("block/gooblock_tier1_dead"), PALETTES["bio_mother_rock"]), "block",
         "bio_mother_rock")


from jdte_sprites import devices, tools, goo_patches, clone_items  # noqa: E402


def main():
    jdt = Jdt()
    materials(jdt)
    goo(jdt)
    mother_rocks(jdt)
    devices(jdt)
    tools(jdt)
    goo_patches(jdt)
    clone_items(jdt)


if __name__ == "__main__":
    main()
