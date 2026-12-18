#!/usr/bin/env python3
"""Generate batch-2 JDT-style assets: mineral mother rocks & amethyst-style clusters, phase/tide gates,
pattern/restore goo, 5 solar panel tiers, block sampler, memory chip, warm light torch, thunderstorm upgrade,
GUI icons, and JDT-harmonized Large Mineral Extractor textures."""

import math
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/jdte/textures"
BLK = ROOT / "block"
ITM = ROOT / "item"
GUI = ROOT / "gui"


def rgba(val, alpha=255):
    return (val >> 16 & 255, val >> 8 & 255, val & 255, alpha)


def paint(img, rows, palette, oy=0, ox=0):
    for y, line in enumerate(rows):
        for x, ch in enumerate(line):
            if ch in palette:
                c = palette[ch]
                img.putpixel((ox + x, oy + y), c if isinstance(c, tuple) else rgba(c))


def save_strip(path, frames):
    img = Image.new("RGBA", (frames[0].width, frames[0].height * len(frames)), (0, 0, 0, 0))
    for i, fr in enumerate(frames):
        img.paste(fr, (0, i * fr.height))
    img.save(path)


def noise(x, y, seed=0):
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return (n ^ (n >> 16)) / 0xFFFFFFFF


def lerp_rgb(a, b, t):
    t = max(0.0, min(1.0, t))
    ar, ag, ab = a >> 16 & 255, a >> 8 & 255, a & 255
    br, bg, bb = b >> 16 & 255, b >> 8 & 255, b & 255
    return int(ar + (br - ar) * t) << 16 | int(ag + (bg - ag) * t) << 8 | int(ab + (bb - ab) * t)


def swirled(ramp, seed=0.0, phase=0.0, shift=0.0):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    n = len(ramp)
    for y in range(16):
        for x in range(16):
            u, v = x / 16.0 * math.tau, y / 16.0 * math.tau
            w = (
                math.sin(u + v + phase)
                + 0.42 * math.sin(2 * u - v + seed)
                + 0.25 * math.cos(u - 2 * v + seed * 1.6 + phase)
                + 0.14 * (noise(x, y, int(seed * 97)) - 0.5)
                + shift
            )
            t = max(0.0, min(0.999, (w + 1.55) / 3.10))
            img.putpixel((x, y), rgba(ramp[int(t * n)]))
    return img


# Exact JDT 1.5.7 material ramps
FERRICORE = [0x36525B, 0x44646C, 0x53777E, 0x6A9799, 0x85B9B4, 0x9CD1C9, 0xB3E8DE, 0xCCF4EC, 0xE4FFF9]
BLAZEGOLD = [0x23131B, 0x311E29, 0x3E2133, 0x5E2C3D, 0x7C3847, 0xAE5653, 0xD16E4C, 0xE99053, 0xF6B06D]
CELESTIGEM = [0x113638, 0x1A5456, 0x238A88, 0x2EA7A1, 0x37C5BB, 0x54E2D1, 0x90F8E3, 0xD8FBEC]
ECLIPSE = [0x0A0C12, 0x101118, 0x1A1D27, 0x252936, 0x2C3141, 0x36414F, 0x415764, 0x596F76, 0x6D9195]


# ---------------------------------------------------------------------------
# 1. Mineral mother rocks & vanilla MC budding-amethyst-style crystal clusters
# ---------------------------------------------------------------------------

def make_mineral_mother_rock_and_clusters():
    # Grayscale crystalline geode base (tinted by MineralGrowthColors tint 0: stone/deepslate)
    rock_rows = [
        "1233321455212231",
        "2334232321223322",
        "2221232122122122",
        "1222254223321222",
        "3242122243211223",
        "3453221242124422",
        "5553322121224222",
        "3332234222542222",
        "2232232221422232",
        "3334221121233443",
        "2345212442124322",
        "2322123422222222",
        "2342244223542232",
        "2333442223432242",
        "2233322234322234",
        "1223332245322343",
    ]
    rock_pal = {"1": 0x7A7A7A, "2": 0x9E9E9E, "3": 0xBDBDBD, "4": 0xDADADA, "5": 0xF2F2F2}
    rock = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    paint(rock, rock_rows, rock_pal)
    rock.save(BLK / "mineral_mother_rock.png")

    # Vanilla budding-amethyst-style bright X-shaped crystal buds (tinted by tint 1: ore color!)
    veins_rows = [
        ".......ab.......",
        ".......cd.......",
        ".....a...b......",
        ".....c...d..a...",
        "............b...",
        "..b......c..b...",
        "..a..a...d..a...",
        "....b...a.......",
        "....d...c.......",
        "........d...a...",
        "..a..a......b...",
        "..b..b..c...c...",
        "........d.......",
        "...a........b...",
        "...c...a....a...",
        ".......c........",
    ]
    # Exact crisp 4-cluster diamond/X star buds matching budding_amethyst.png distribution
    veins = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for cx, cy in ((3, 3), (11, 4), (4, 11), (12, 12)):
        # Crisp bright crystal cross with diagonal sheen
        veins.putpixel((cx, cy), rgba(0xFFFFFF))
        veins.putpixel((cx - 1, cy), rgba(0xDFDFDF))
        veins.putpixel((cx + 1, cy), rgba(0xC8C8C8))
        veins.putpixel((cx, cy - 1), rgba(0xEFEFEF))
        veins.putpixel((cx, cy + 1), rgba(0xB8B8B8))
        veins.putpixel((cx - 1, cy - 1), rgba(0xA4A4A4))
        veins.putpixel((cx + 1, cy + 1), rgba(0x909090))
    # Two tiny secondary mineral flecks for richness
    for fx, fy, col in ((7, 1, 0xD8D8D8), (8, 1, 0xB8B8B8), (1, 8, 0xC8C8C8), (8, 8, 0xE8E8E8), (7, 14, 0xCCCCCC)):
        veins.putpixel((fx, fy), rgba(col))
    veins.save(BLK / "mineral_mother_rock_veins.png")

    # Vanilla MC Amethyst Bud/Cluster silhouette templates (digits 1..6 dark->highlight)
    small_bud = [
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "........3.......",
        ".......353......",
        "....44323344....",
        "...3532212353...",
        "...2311331132...",
    ]
    medium_bud = [
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "........4.......",
        ".......454......",
        "...54..454.45...",
        "...4542343454...",
        "...4333233334...",
        "...3221232123...",
        "...2111331112...",
    ]
    large_bud = [
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        "........5.......",
        ".......554......",
        "......55644.....",
        "......43432.....",
        "..64..33432.46..",
        "..464.33422464..",
        "..435323323534..",
        "..333432324333..",
        "...3221232123...",
        "...2111341112...",
    ]
    full_cluster = [
        "................",
        ".......4........",
        "......454.......",
        ".....44534......",
        "....4445334.....",
        "....4566434.....",
        "....3444333.....",
        "....3344332.....",
        "554..334332..455",
        "4554.334332.4554",
        "4364423343.44634",
        "4335323342334334",
        ".43343233234334.",
        "..433332323334..",
        "...3322142233...",
        "...2111341112...",
    ]

    # Bright neutral grayscale ramp for dynamic tintindex: 1 clusters
    gray_ramp = {"1": 0x7A7A7A, "2": 0x999999, "3": 0xBABABA, "4": 0xD8D8D8, "5": 0xEFEFEF, "6": 0xFFFFFF}
    for name, rows in [
        ("mineral_crystal_small_bud.png", small_bud),
        ("mineral_crystal_medium_bud.png", medium_bud),
        ("mineral_crystal_large_bud.png", large_bud),
        ("mineral_crystal_cluster.png", full_cluster),
    ]:
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        paint(im, rows, gray_ramp)
        im.save(BLK / name)

    # 4 Fixed raw mineral clusters (untinted amethyst-cluster style, exact mineral palettes!)
    fixed_ramps = {
        "raw_ashbloom_gold_cluster.png": {"1": 0x422214, "2": 0x723F1F, "3": 0xA0602D, "4": 0xBE7E3E, "5": 0xD7A364, "6": 0xF5E0B0},
        "raw_rockvein_iron_cluster.png": {"1": 0x272F2C, "2": 0x4F5C53, "3": 0x6E7F6F, "4": 0x94A58F, "5": 0xCFDAC2, "6": 0xF4F8EA},
        "raw_starprism_cluster.png": {"1": 0x1F2B51, "2": 0x405E94, "3": 0x5F85BA, "4": 0x89B1DC, "5": 0xCCE6FC, "6": 0xFFFFFF},
        "raw_tide_etched_alloy_cluster.png": {"1": 0x2B1C32, "2": 0x4C3754, "3": 0x715877, "4": 0x937796, "5": 0xBDA1BA, "6": 0xF2E2EC},
    }
    for fn, ramp in fixed_ramps.items():
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        paint(im, full_cluster, ramp)
        im.save(BLK / fn)


# ---------------------------------------------------------------------------
# 2. Phase Block, Tide Gate (16-tile connected 4x4 atlases), Pattern & Restore Goo
# ---------------------------------------------------------------------------

def draw_gate_tile(connected_mask, open_state, mode):
    """Draw one 16x16 face of Phase Block (purple/eclipse) or Tide Gate (celestigem/water).
    Bit 0 = top, 1 = right, 2 = bottom, 3 = left (matches ConnectedPhaseModel.tile())."""
    t = bool(connected_mask & 1)
    r = bool(connected_mask & 2)
    b = bool(connected_mask & 4)
    l = bool(connected_mask & 8)
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    if mode == "phase":
        edge, edge_hi, corner, glass, rib, glow = (
            (0x3E2F5A, 0xA882E0, 0x252936, (108, 76, 168, 128), (168, 124, 232, 165), (222, 198, 255, 220))
            if not open_state
            else (0x3A2E52, 0x7F61B0, 0x252936, (92, 68, 138, 28), (156, 118, 214, 70), (206, 178, 250, 150))
        )
    else:
        edge, edge_hi, corner, glass, rib, glow = (
            (0x1D5C63, 0x54E2D1, 0x36525B, (46, 146, 166, 132), (118, 218, 228, 175), (208, 252, 248, 225))
            if not open_state
            else (0x1D525B, 0x3BA6A0, 0x36525B, (46, 132, 148, 26), (92, 188, 198, 65), (176, 242, 236, 145))
        )
    for y in range(16):
        for x in range(16):
            on_top = y == 0 and not t
            on_bot = y == 15 and not b
            on_left = x == 0 and not l
            on_right = x == 15 and not r
            inner_top = y == 1 and not t
            inner_bot = y == 14 and not b
            inner_left = x == 1 and not l
            inner_right = x == 14 and not r
            # Corner metal bracket rivets (only on unjoined corners)
            if (x < 3 and not l and y < 3 and not t) or (x > 12 and not r and y < 3 and not t) or \
               (x < 3 and not l and y > 12 and not b) or (x > 12 and not r and y > 12 and not b):
                is_rivet = (x in (1, 14) and y in (1, 14))
                img.putpixel((x, y), glow if is_rivet else rgba(corner if (x in (0, 15) or y in (0, 15)) else edge_hi))
                continue
            if on_top or on_bot or on_left or on_right:
                # Subtle dashed frame when open so players see passable phase boundary
                if open_state and ((x + y) % 4 == 2):
                    img.putpixel((x, y), (0, 0, 0, 0))
                else:
                    img.putpixel((x, y), rgba(edge))
            elif inner_top or inner_bot or inner_left or inner_right:
                if open_state:
                    img.putpixel((x, y), glass)
                else:
                    img.putpixel((x, y), rgba(edge_hi))
            else:
                if open_state:
                    img.putpixel((x, y), glass)
                elif mode == "phase":
                    # Crisp phase energy lattice + diagonal specular sheen
                    if (x == y and x in (4, 5, 10, 11)) or (x + y == 15 and x in (5, 10)):
                        img.putpixel((x, y), glow)
                    elif (x + y) in (7, 8, 22):
                        img.putpixel((x, y), rib)
                    elif x in (7, 8) and y in (7, 8):
                        img.putpixel((x, y), glow)
                    else:
                        img.putpixel((x, y), glass)
                else:
                    # Horizontal water-sluice louver ribs + diagonal glass glint
                    if y in (4, 8, 12):
                        img.putpixel((x, y), rib)
                    elif (x + y) in (6, 15):
                        img.putpixel((x, y), glow if (x % 4 == 2) else rib)
                    else:
                        img.putpixel((x, y), glass)
    return img


def make_phase_and_tide():
    for mode, prefix in (("phase", "phase_block"), ("tide", "tide_gate")):
        for open_state, suffix in ((False, ""), (True, "_open")):
            draw_gate_tile(0, open_state, mode).save(BLK / f"{prefix}{suffix}.png")
            atlas = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
            for mask in range(16):
                tile = draw_gate_tile(mask, open_state, mode)
                atlas.paste(tile, ((mask & 3) * 16, (mask >> 2) * 16))
            atlas.save(BLK / f"{prefix}{suffix}_connected.png")


def make_pattern_and_restore_goo():
    # Pattern Goo: warm JDT ochre-bronze swirling marbling + glowing blueprint cyan trace nodes (4 frames)
    pat_ramp = [0x261B12, 0x422F1C, 0x634729, 0x8C663A, 0xB88B4E, 0xDFB874]
    dorm_ramp = [0x1F1C19, 0x332E29, 0x4A433B, 0x61594E, 0x7A7063, 0x918677]
    swirled(dorm_ramp, seed=3.7).save(BLK / "pattern_goo_dormant.png")

    side_frames = []
    top_frames = []
    for f in range(4):
        ph = f * math.tau / 4.0
        pulse = 0.5 + 0.5 * math.sin(ph)
        s = swirled(pat_ramp, seed=3.7, phase=ph)
        # Subtle cyan blueprint grid corner marks & glowing horizontal band trace
        trace = lerp_rgb(0x2EA7A1, 0x90F8E3, pulse)
        for x in (0, 1, 14, 15):
            s.putpixel((x, 7), rgba(trace))
            s.putpixel((x, 8), rgba(0x238A88))
        for p in ((3, 3), (12, 3), (3, 12), (12, 12)):
            s.putpixel(p, rgba(trace if f in (0, 2) else 0x54E2D1))
        side_frames.append(s)

        t = swirled(pat_ramp, seed=7.1, phase=ph)
        # Geometric blueprint diamond + core node on top face
        diamond = [
            (7, 4), (8, 4), (6, 5), (9, 5), (5, 6), (10, 6),
            (4, 7), (11, 7), (4, 8), (11, 8), (5, 9), (10, 9),
            (6, 10), (9, 10), (7, 11), (8, 11),
        ]
        for dx, dy in diamond:
            t.putpixel((dx, dy), rgba(0x238A88 if (dx + dy) % 2 else trace))
        for cx, cy in ((7, 7), (8, 7), (7, 8), (8, 8)):
            t.putpixel((cx, cy), rgba(0xD8FBEC if pulse > 0.45 else 0x54E2D1))
        for cx, cy in ((2, 2), (13, 2), (2, 13), (13, 13)):
            t.putpixel((cx, cy), rgba(0x37C5BB))
        top_frames.append(t)
    save_strip(BLK / "pattern_goo_side.png", side_frames)
    save_strip(BLK / "pattern_goo_top.png", top_frames)

    # Pattern Restore Goo: silky pearl-quartz & cool celestigem rewind marbling (dedicated textures!)
    res_ramp = [0x4B6066, 0x6D888F, 0x94B2B8, 0xB8D2D6, 0xD8E8EB, 0xF2F9FA]
    res_dorm_ramp = [0x43484A, 0x5C6264, 0x787F82, 0x969C9E, 0xB3B8BA, 0xCCD0D1]
    swirled(res_dorm_ramp, seed=9.4).save(BLK / "pattern_restore_goo_dormant.png")

    rside = swirled(res_ramp, seed=9.4)
    # Recessed rewind groove band in JDT Ferricore/Celestigem
    for x in range(16):
        rside.putpixel((x, 2), rgba(0x36525B))
        rside.putpixel((x, 3), rgba(0x54E2D1 if x % 2 == 0 else 0x37C5BB))
        rside.putpixel((x, 12), rgba(0x37C5BB if x % 2 == 0 else 0x2EA7A1))
        rside.putpixel((x, 13), rgba(0x36525B))
    rside.save(BLK / "pattern_restore_goo_side.png")

    rtop = swirled(res_ramp, seed=4.8)
    # Crisp circular rewind/restore arrow motif on top face
    rewind = [
        "................",
        "................",
        ".....ttttt......",
        "....taaaaat.....",
        "...ta.....at....",
        "..ta..q.....t...",
        "..t..qaq....t...",
        "..t.qaaaq.......",
        "..t..qaq....t...",
        "..ta..q.....t...",
        "...ta.....at....",
        "....taaaaat.....",
        ".....ttttt......",
        "................",
        "................",
        "................",
    ]
    paint(rtop, rewind, {"t": 0x238A88, "a": 0x54E2D1, "q": 0x36525B})
    rtop.putpixel((7, 7), rgba(0xD8FBEC))
    rtop.putpixel((8, 7), rgba(0xD8FBEC))
    rtop.save(BLK / "pattern_restore_goo_top.png")


# ---------------------------------------------------------------------------
# 3. 5 Distinct Solar Panel Tiers (top + side + bottom)
# ---------------------------------------------------------------------------

def make_solar_panels():
    tiers = [
        # (name, frame_ramp, cell_dark, cell_mid, cell_hi, grid_col, accent, core_col, animated)
        ("concentrated", FERRICORE, 0x1A2E52, 0x264882, 0x4E80C8, 0x9CD1C9, 0xE4FFF9, 0x6AA8FF, False),
        ("stellar_fusion", BLAZEGOLD, 0x4A1D12, 0x993E18, 0xF08B2B, 0xF6B06D, 0xFFE699, 0xFFF2B0, True),
        ("singularity", CELESTIGEM, 0x0F1C2A, 0x1A3B52, 0x2E748C, 0x54E2D1, 0xD8FBEC, 0x90F8E3, True),
        ("dimensional_collapse", ECLIPSE, 0x18102B, 0x382061, 0x7A42B8, 0x6D9195, 0xC98EE8, 0x54E2D1, True),
        ("creative", [0x1C142B, 0x33244A, 0x4D366B, 0x8C6B32, 0xC99F45, 0xF2D479, 0xFFF4BF, 0xFFFFFF],
         0x182644, 0x2E5C9A, 0x65C8F5, 0xF2D479, 0xFFFFFF, 0xFF9EEB, True),
    ]
    for name, frame, c0, c1, c2, grid, acc, core, anim in tiers:
        nf = 4 if anim else 1
        top_frames = []
        for f in range(nf):
            im = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
            ph = f * math.tau / nf
            for y in range(16):
                for x in range(16):
                    ring = min(x, y, 15 - x, 15 - y)
                    if ring == 0:
                        col = frame[-2] if (x + y < 16) else frame[2]
                        if (x in (0, 1, 14, 15)) and (y in (0, 1, 14, 15)):
                            col = frame[-1] if (x < 2 and y < 2) else frame[1]
                    elif ring == 1:
                        col = frame[3] if (x == 1 or y == 1) else frame[-3]
                    elif x in (5, 10) or y in (5, 10):
                        col = grid
                    else:
                        # Glossy diagonal photovoltaic sheen pulsing gently if animated
                        glint = math.sin((x + y) * 0.42 - ph) * 0.5 + 0.5
                        if name == "creative":
                            hue = (x * 0.35 + y * 0.25 + ph) % math.tau
                            r = int(128 + 115 * math.sin(hue))
                            g = int(128 + 115 * math.sin(hue + 2.09))
                            b = int(128 + 115 * math.sin(hue + 4.18))
                            col = (r << 16) | (g << 8) | b
                        else:
                            col = lerp_rgb(c0, c2 if glint > 0.72 else c1, 0.35 + 0.55 * glint)
                        # Corner photovoltaic busbar sparkle
                        if x in (2, 13) and y in (2, 13):
                            col = acc
                    im.putpixel((x, y), rgba(col))
            # Central tier power nexus on higher tiers
            if name in ("singularity", "dimensional_collapse", "creative", "stellar_fusion"):
                pulse = 0.5 + 0.5 * math.sin(ph)
                c_hi = lerp_rgb(core, 0xFFFFFF, 0.5 * pulse)
                for cx, cy in ((7, 7), (8, 7), (7, 8), (8, 8)):
                    im.putpixel((cx, cy), rgba(c_hi if (cx == 7 and cy == 7) else grid if (name == "stellar_fusion" and cx != cy) else core))
            top_frames.append(im)
        save_strip(BLK / f"solar_{name}_top.png", top_frames)
        if anim:
            (BLK / f"solar_{name}_top.png.mcmeta").write_text('{\n  "animation": {\n    "frametime": 6,\n    "interpolate": true\n  }\n}\n', encoding="utf-8")

        # Crisp 16x16 side texture (top 4 rows visible on 0..4 slab!)
        side = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
        for y in range(16):
            for x in range(16):
                if y == 0:
                    col = frame[-1] if x % 4 != 0 else frame[-2]
                elif y == 1:
                    col = core if (x in (3, 4, 11, 12)) else frame[3]
                elif y == 2:
                    col = grid if (x in (6, 7, 8, 9)) else frame[2]
                elif y == 3:
                    col = frame[1]
                else:
                    col = frame[1] if min(x, 15 - x) == 0 else frame[2]
                side.putpixel((x, y), rgba(col))
        side.save(BLK / f"solar_{name}_side.png")


# ---------------------------------------------------------------------------
# 4. Tools, Chips, Torch, Upgrade Card, GUI Icons
# ---------------------------------------------------------------------------

def make_items_and_icons():
    # Block Sampler: sleek JDT handheld scanner-pipette tool
    sampler_rows = [
        ".............AA.",
        "............AtA.",
        "...........AtQA.",
        "..........QaaQ..",
        ".........QtTQ...",
        "........wYyb....",
        ".......wYbYw....",
        "......UcfcsU....",
        ".....UcmcsU.....",
        "....UcsdsU......",
        "...UcsdsU.......",
        "..UcsEU.........",
        ".UcDUU..........",
        ".UdU............",
        ".UU.............",
        "................",
    ]
    pal = {
        "A": 0xD8FBEC, "a": 0x90F8E3, "t": 0x54E2D1, "T": 0x37C5BB, "Q": 0x238A88,
        "Y": 0xF6B06D, "y": 0xE99053, "b": 0xD16E4C, "w": 0x7C3847,
        "f": 0xCCF4EC, "c": 0xB3E8DE, "m": 0x9CD1C9, "s": 0x85B9B4, "d": 0x6A9799,
        "D": 0x53777E, "E": 0x44646C, "U": 0x36525B,
    }
    bs = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(bs, sampler_rows, pal)
    bs.putpixel((13, 0), rgba(0x54E2D1))
    bs.save(ITM / "block_sampler.png")

    # Memory Chip: sleek JDT beveled precision IC cartridge with gold contact pins
    chip_rows = [
        "................",
        "...UUUUUUUUUU...",
        "..UFFFFFFFFFFU..",
        "..UcsdsdsdsdsU..",
        ".YUcKKKKKKKKcUY.",
        ".bUcKOOOOOOKcUb.",
        "..UcKOaAAaOKcU..",
        ".YUcKOtTTtOKcUY.",
        ".bUcKOQaaQOKcUb.",
        "..UcKOOOOOOKcU..",
        ".YUcKZZZZZZKcUY.",
        ".bUcsggggYsscUb.",
        "..UcssssssssdU..",
        "...UUUYwYwYUU...",
        "......w.w.w.....",
        "................",
    ]
    chip_pal = dict(pal)
    chip_pal.update({"F": 0xE4FFF9, "K": 0x2B464E, "O": 0x101118, "Z": 0x252936, "g": 0xA1FF9C})
    mc = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(mc, chip_rows, chip_pal)
    mc.save(ITM / "memory_chip.png")

    # Warm Light Torch (on + off): metallic Ferricore/Blazegold sconce + soft glowing amber-peach flame
    torch_on = [
        "................",
        "................",
        "................",
        "................",
        ".......@@.......",
        "......@!!@......",
        "......@!#@......",
        "......YbbY......",
        "......wdsW......",
        ".......cs.......",
        ".......md.......",
        ".......cs.......",
        ".......md.......",
        ".......su.......",
        ".......DU.......",
        ".......UU.......",
    ]
    torch_off = [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".......zz.......",
        "......zEEz......",
        "......wbbW......",
        "......wdsW......",
        ".......cs.......",
        ".......md.......",
        ".......cs.......",
        ".......md.......",
        ".......su.......",
        ".......DU.......",
        ".......UU.......",
    ]
    tpal = dict(pal)
    tpal.update({"!": 0xFFF8D8, "@": 0xFFD470, "#": 0xF09B3E, "W": 0x5E2C3D, "z": 0x415764, "E": 0x252936})
    for fn, rows in (("warm_light_torch.png", torch_on), ("warm_light_torch_off.png", torch_off)):
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        paint(im, rows, tpal)
        im.save(BLK / fn)

    # Thunderstorm Upgrade Card (exact JDTE overclock_upgrade.png card frame + storm cloud & lightning!)
    upg_rows = [
        "................",
        "...1111111112...",
        "..133333333332..",
        ".13444444444452.",
        ".13466666666452.",
        ".13467889976452.",
        ".134689AAB86452.",
        ".13468AAAA86452.",
        ".134667CC766452.",
        ".13466CDDC66452.",
        ".134666CD666452.",
        ".1346666E666452.",
        ".23444444444452.",
        "..25o5o5o5o552..",
        "...2222222222...",
        "................",
    ]
    upal = {
        "1": 0x5D5D5D, "2": 0x343434, "3": 0xEBEBEB, "4": 0xD5D5D5, "5": 0xA6A6A6, "o": 0x8F8F8F,
        "6": 0x1E263B, "7": 0x2D3956, "8": 0x4A5B7A, "9": 0x7689AA, "A": 0xB8CAE2, "B": 0xE2EEFC,
        "C": 0x54E2D1, "D": 0xFFF278, "E": 0xFFB830,
    }
    upg = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(upg, upg_rows, upal)
    upg.save(ITM / "thunderstorm_upgrade.png")

    # Warm Light GUI icons (16x16 JDT-style warm_fade & warm_uniform)
    for fn, heights in (("warm_fade.png", [11, 9, 7, 5, 3]), ("warm_uniform.png", [9, 9, 9, 9, 9])):
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for i, h in enumerate(heights):
            x0 = 1 + i * 3
            for y in range(13 - h, 14):
                im.putpixel((x0, y), rgba(0xFFF3B0 if y == 13 - h else (0xF2BA49 if y < 11 else 0xC97D20)))
                im.putpixel((x0 + 1, y), rgba(0xE89D2C if y < 12 else 0x8F5114))
        im.save(GUI / fn)

    # Custom JDT-style icons for Charged Lightning Rod render & sound toggles
    eye_rows = [
        "................",
        "................",
        "................",
        ".....kkkkkk.....",
        "...kkWWAAWWkk...",
        "..kWWAaTTaAWWk..",
        ".kWWAaTkkTaAWWk.",
        ".kWWATk!!kTAWWk.",
        ".kWWAaTkkTaAWWk.",
        "..kWWAaTTaAWWk..",
        "...kkWWAAWWkk...",
        ".....kkkkkk.....",
        "................",
        "................",
        "................",
        "................",
    ]
    snd_rows = [
        "................",
        "................",
        "........kk......",
        ".......kWWk..T..",
        "......kWsskk..T.",
        "..kkkkWsssWk.T.T",
        "..kWssWsssWk.T.T",
        "..kWssWsssWk.T.T",
        "..kWssWsssWk.T.T",
        "..kkkkWsssWk.T.T",
        "......kWsskk..T.",
        ".......kWWk..T..",
        "........kk......",
        "................",
        "................",
        "................",
    ]
    icon_pal = {"k": 0x2B464E, "W": 0xE4FFF9, "s": 0x85B9B4, "A": 0x90F8E3, "a": 0x54E2D1, "T": 0x2EA7A1, "!": 0xFFF278}
    for fn, rows in (("rod_render.png", eye_rows), ("rod_sound.png", snd_rows)):
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        paint(im, rows, icon_pal)
        im.save(GUI / fn)


# ---------------------------------------------------------------------------
# 5. Re-palette & crisp-harmonize Large Mineral Extractor textures to JDT
# ---------------------------------------------------------------------------

def remap_pixel(r, g, b, a):
    if a == 0:
        return (0, 0, 0, 0)
    # Detect hue families cleanly so Eclipse Alloy, Blazegold, Celestigem, and Ferricore align with JDT
    mx, mn = max(r, g, b), min(r, g, b)
    sat = mx - mn
    lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0

    # Translucent glass pixels stay clean frosted JDT glass-slate
    if a < 200:
        c = lerp_rgb(0x415764, 0xCCF4EC, max(0.0, min(1.0, (lum - 0.35) * 1.8)))
        return rgba(c, a)

    # Warm gold/copper/peach -> exact JDT Blazegold ramp
    if r > b + 35 and r >= g and sat > 45 and not (g < 85 and r > 200):
        t = max(0.0, min(1.0, (lum - 0.18) / 0.65))
        return rgba(lerp_rgb(BLAZEGOLD[3], BLAZEGOLD[-1], t), a)

    # Bright cyan/aqua -> exact JDT Celestigem ramp
    if b > r + 40 and g > r + 35 and sat > 55:
        t = max(0.0, min(1.0, (lum - 0.25) / 0.62))
        return rgba(lerp_rgb(CELESTIGEM[2], CELESTIGEM[-1], t), a)

    # Cool blue/gray/dark steel -> exact JDT Eclipse Alloy ramp
    if sat < 42 or (b >= r and b >= g - 15 and sat < 75):
        t = max(0.0, min(1.0, (lum - 0.04) / 0.72))
        idx = t * (len(ECLIPSE) - 1)
        lo = int(idx)
        hi = min(len(ECLIPSE) - 1, lo + 1)
        return rgba(lerp_rgb(ECLIPSE[lo], ECLIPSE[hi], idx - lo), a)

    return (r, g, b, a)


def recolor_file(path):
    im = Image.open(path).convert("RGBA")
    px = im.load()
    for y in range(im.height):
        for x in range(im.width):
            px[x, y] = remap_pixel(*px[x, y])
    im.save(path)


def make_lme_textures():
    # First harmonize existing structured textures (preserving exact UV & alpha masks!)
    for fn in [
        "large_mineral_extractor_alloy.png",
        "large_mineral_extractor_back.png",
        "large_mineral_extractor_bed.png",
        "large_mineral_extractor_belt.png",
        "large_mineral_extractor_belt_run.png",
        "large_mineral_extractor_deck.png",
        "large_mineral_extractor_front.png",
        "large_mineral_extractor_gold.png",
        "large_mineral_extractor_motor.png",
        "large_mineral_extractor_motor_run.png",
        "large_mineral_extractor_pit.png",
        "large_mineral_extractor_pit_wall.png",
        "large_mineral_extractor_rock.png",
        "large_mineral_extractor_roof.png",
        "large_mineral_extractor_side.png",
        "large_mineral_extractor_tank_glass.png",
    ]:
        recolor_file(BLK / fn)

    # Crisp JDT Ferricore helical drill bit
    drill = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for y in range(16):
        for x in range(16):
            band = (x + y) % 4
            col = [FERRICORE[2], FERRICORE[4], FERRICORE[6], FERRICORE[8]][band]
            drill.putpixel((x, y), rgba(col))
    drill.save(BLK / "large_mineral_extractor_drill.png")

    # Crisp JDT Celestigem diamond-cut drill tip
    tip = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for y in range(16):
        for x in range(16):
            d = (x + y) % 4
            col = [CELESTIGEM[3], CELESTIGEM[5], CELESTIGEM[6], CELESTIGEM[7]][d if (x - y) % 4 < 2 else (3 - d)]
            tip.putpixel((x, y), rgba(col))
    tip.save(BLK / "large_mineral_extractor_drill_tip.png")

    # JDT Eclipse Alloy + warm Blazegold hazard stripes (8px repeat clean bevel)
    haz = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for y in range(16):
        for x in range(16):
            s = (x + y) % 8
            col = 0xE99053 if s in (1, 2) else (0xF6B06D if s == 0 else (0xAE5653 if s == 3 else 0x1A1D27))
            haz.putpixel((x, y), rgba(col))
    haz.save(BLK / "large_mineral_extractor_hazard.png")

    # Warm luminous amber light strip (smooth glow, zero white speckle noise)
    light = swirled([0xAB6A18, 0xD49324, 0xEFC043, 0xFCE27E, 0xFFF8D0], seed=1.9, shift=0.3)
    light.save(BLK / "large_mineral_extractor_light.png")

    # Animated Celestigem conduits (vertical + horizontal, 8 frames = 16x128)
    cv_frames = []
    ch_frames = []
    for f in range(8):
        fv = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
        fh = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
        for y in range(16):
            for x in range(16):
                wv = math.sin((y / 16.0 - f / 8.0) * math.tau)
                fv.putpixel((x, y), rgba(CELESTIGEM[min(7, max(2, int(4.5 + 2.5 * wv)))]))
                wh = math.sin((x / 16.0 - f / 8.0) * math.tau)
                fh.putpixel((x, y), rgba(CELESTIGEM[min(7, max(2, int(4.5 + 2.5 * wh)))]))
        cv_frames.append(fv)
        ch_frames.append(fh)
    save_strip(BLK / "large_mineral_extractor_conduit.png", cv_frames)
    save_strip(BLK / "large_mineral_extractor_conduit_h.png", ch_frames)

    # Animated JDT Time Fluid (8 frames = 16x128) & XP/Bio Fluid (8 frames = 16x128)
    time_ramp = [0x174D8C, 0x2278C4, 0x3BA2E6, 0x6FD0F7, 0xB8F0FF]
    xp_ramp = [0x225E24, 0x389432, 0x60C742, 0x9CE862, 0xDBFFAA]
    save_strip(BLK / "large_mineral_extractor_fluid_time.png",
               [swirled(time_ramp, seed=2.7, phase=f * math.tau / 8.0) for f in range(8)])
    save_strip(BLK / "large_mineral_extractor_fluid_xp.png",
               [swirled(xp_ramp, seed=6.3, phase=f * math.tau / 8.0) for f in range(8)])


def main():
    make_mineral_mother_rock_and_clusters()
    make_phase_and_tide()
    make_pattern_and_restore_goo()
    make_solar_panels()
    make_items_and_icons()
    make_lme_textures()
    print("Generated all batch-2 textures.")


if __name__ == "__main__":
    main()
