#!/usr/bin/env python3
"""Generate JDT-style block and item textures for JDTE goo network, cloning, cores, modules, and brushes."""

import math
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/jdte/textures"
BLK = ROOT / "block"
ITM = ROOT / "item"


def rgba(val, alpha=255):
    return (val >> 16 & 255, val >> 8 & 255, val & 255, alpha)


def paint(img, rows, palette, oy=0, ox=0):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), f"Bad sprite size: {len(rows)}"
    for y, line in enumerate(rows):
        for x, ch in enumerate(line):
            if ch in palette:
                c = palette[ch]
                img.putpixel((ox + x, oy + y), c if isinstance(c, tuple) else rgba(c))


def save_strip(path, frames):
    img = Image.new("RGBA", (16, 16 * len(frames)), (0, 0, 0, 0))
    for i, frame in enumerate(frames):
        img.paste(frame, (0, i * 16))
    img.save(path)


# Exact color ramps sampled from Just Dire Things 1.5.7
P = {
    # Ferricore machine casing (blockbreakert1, generatort1)
    "F": 0xE4FFF9,  # highlight
    "f": 0xCCF4EC,  # light
    "c": 0xB3E8DE,  # base
    "m": 0x9CD1C9,  # soft mid
    "s": 0x85B9B4,  # shade
    "d": 0x6A9799,  # deep shade
    "e": 0x5E878B,  # underside mid
    "D": 0x53777E,  # underside dark
    "u": 0x44646C,  # gadget bevel dark
    "U": 0x36525B,  # gadget outline
    # Dark slate / obsidian screen (eclipsealloy, generatort1 top)
    "K": 0x2B464E,
    "k": 0x1F353B,
    "z": 0x36414F,
    "Z": 0x252936,
    "o": 0x1A1D27,
    "O": 0x101118,
    "E": 0x415764,
    "I": 0x596F76,
    "J": 0x6D9195,
    # Blazegold (blazegold_block, polymorphic_catalyst)
    "Y": 0xF6B06D,
    "y": 0xE99053,
    "b": 0xD16E4C,
    "B": 0xAE5653,
    "w": 0x7C3847,
    "W": 0x5E2C3D,
    "N": 0x3E2133,
    # Celestigem (blockbreakert2, pocket_generator_t3)
    "A": 0xD8FBEC,
    "a": 0x90F8E3,
    "t": 0x54E2D1,
    "T": 0x37C5BB,
    "q": 0x2EA7A1,
    "Q": 0x238A88,
    # JDT red accent (blockbreakert1 stripe)
    "R": 0xFF2820,
    "r": 0xBF0B01,
    "x": 0x8F0D09,
    # Crimson bio-fluid / core
    "1": 0xFFD2DC,
    "2": 0xF46B7E,
    "3": 0xD43550,
    "4": 0xA8203A,
    "5": 0x75142B,
    "6": 0x420A19,
    # JDT emerald green (machine_settings_copier screen / life support)
    "G": 0xECFFDA,
    "g": 0xA1FF9C,
    "n": 0x6AD968,
    "v": 0x3AA346,
    "V": 0x236B30,
    # Parasitic goo purple
    "P": 0xF2CEFF,
    "p": 0xD488F0,
    "i": 0xA955CC,
    "j": 0x7C329E,
    "l": 0x501D6A,
    "L": 0x2A0E3A,
    # Paused parasitic goo mauve-slate
    "7": 0x8A7B96,
    "8": 0x6A5C75,
    "9": 0x4C4156,
    "0": 0x322A3A,
    # Glow goo warm amber-gold
    "!": 0xFFF8D0,
    "@": 0xFCE27E,
    "#": 0xEFC043,
    "$": 0xD49324,
    "%": 0xAB6A18,
    "^": 0x784210,
}


def deterministic_noise(x, y, seed=0):
    n = (x * 374761393 + y * 668265263 + seed * 1442695041) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return (n ^ (n >> 16)) / 0xFFFFFFFF


def machine_base(accent_row, seed=1):
    """Build JDT blockbreakert1-authentic 16x16 Ferricore machine side casing."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    hi, mid, lo = accent_row
    for y in range(16):
        for x in range(16):
            r = deterministic_noise(x, y, seed)
            if y == 0:
                c = P["F"] if r > 0.55 else P["f"]
            elif y == 1:
                c = P["f"] if x in (0, 15) else (P["f"] if r > 0.82 else P["c"])
            elif y == 2:
                c = P["s"] if r > 0.35 else P["d"]
            elif y == 3:
                c = hi if r > 0.65 else (mid if r > 0.25 else lo)
            elif y == 4:
                c = P["s"] if r > 0.45 else P["d"]
            elif y == 15:
                c = P["d"]
            elif y == 14:
                c = P["s"] if r > 0.25 else P["d"]
            elif x in (0, 15):
                c = P["f"] if y < 8 and r > 0.5 else (P["c"] if y < 10 else P["s"])
            elif y == 13:
                c = P["m"] if r > 0.35 else P["s"]
            elif y == 5:
                c = P["f"] if r > 0.62 else P["c"]
            else:
                c = P["c"] if r > 0.32 else (P["f"] if r > 0.90 else P["m"])
            img.putpixel((x, y), rgba(c))
    return img


def machine_bottom(corner_tint=None, seed=1):
    """Exact JDT blockbreakert1_bottom.png steel underside with optional tiny tier rivets."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for y in range(16):
        for x in range(16):
            r = deterministic_noise(x, y, seed)
            ring = min(x, y, 15 - x, 15 - y)
            if ring == 0:
                c = P["d"]
            elif ring == 1:
                c = P["D"] if r > 0.38 else P["e"]
            elif ring == 2:
                c = P["s"] if r > 0.18 else P["m"]
            else:
                c = P["D"] if r > 0.58 else P["e"]
            img.putpixel((x, y), rgba(c))
    if corner_tint is not None:
        for cx, cy in ((2, 2), (13, 2), (2, 13), (13, 13)):
            img.putpixel((cx, cy), rgba(corner_tint))
    return img


def machine_top(hi, mid, lo, core_hi, core_mid, seed=1):
    """Exact JDT generatort1_top.png concentric beveled frame with tier-colored ring & port."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    for y in range(16):
        for x in range(16):
            r = deterministic_noise(x, y, seed)
            ring = min(x, y, 15 - x, 15 - y)
            if ring == 0:
                c = P["F"] if r > 0.52 else P["f"]
            elif ring == 1:
                c = P["s"] if r > 0.45 else P["d"]
            elif ring == 2:
                c = P["K"] if r > 0.48 else P["k"]
            elif ring == 3:
                c = hi if r > 0.72 else (mid if r > 0.28 else lo)
            elif ring == 4:
                c = P["K"] if r > 0.45 else P["k"]
            elif ring == 5:
                c = P["s"] if r > 0.40 else P["c"]
            elif ring == 6:
                c = core_mid if r > 0.35 else core_hi
            else:
                c = core_hi if (x == 7 and y == 7) else (P["F"] if r > 0.6 else core_mid)
            img.putpixel((x, y), rgba(c))
    # Subtle JDT corner highlights (like generatort1_top.png)
    for cx, cy in ((3, 3), (12, 3), (3, 12), (12, 12)):
        img.putpixel((cx, cy), rgba(lo))
    return img


def make_goo_controller():
    side = machine_base((P["p"], P["i"], P["j"]), seed=11)
    # Recessed dark obsidian screen (9x5 inner pixels) showing 3 crisp nodes + cyan links
    overlay = [
        "................",
        "................",
        "................",
        "................",
        "................",
        ".KKKKKKKKKKK.K..",
        ".KOOOOOOOOOKKgK.",
        ".KOiO...OpOK.K..",
        ".KOOtaaatOOKKpK.",
        ".KOOOOtOOOOK.K..",
        ".KOOOOPOOOOKKaK.",
        ".KOOOOOOOOOK.K..",
        ".kZZZZZZZZZk.k..",
        "..sssssssss.....",
        "................",
        "................",
    ]
    paint(side, overlay, P)
    # Crisp 1px screen corner glint + glowing purple node cores
    side.putpixel((2, 6), rgba(P["Z"]))
    side.putpixel((3, 7), rgba(P["P"]))
    side.putpixel((8, 7), rgba(P["P"]))
    side.putpixel((6, 10), rgba(P["p"]))
    side.save(BLK / "goo_controller_side.png")

    top = machine_top(P["p"], P["i"], P["j"], P["P"], P["i"], seed=12)
    # Cross bus conduits linking sides into the central controller core
    for d in (0, 1, 2, 13, 14, 15):
        for w in (7, 8):
            col = P["p"] if d in (1, 14) else P["i"]
            top.putpixel((w, d), rgba(col if w == 7 else P["j"]))
            top.putpixel((d, w), rgba(col if w == 7 else P["j"]))
    top.putpixel((7, 7), rgba(P["P"]))
    top.putpixel((8, 7), rgba(P["p"]))
    top.putpixel((7, 8), rgba(P["p"]))
    top.putpixel((8, 8), rgba(P["j"]))
    top.save(BLK / "goo_controller_top.png")

    machine_bottom(P["j"], seed=13).save(BLK / "goo_controller_bottom.png")


def make_clone_chamber():
    frames = []
    # Bubble positions gently ascend across 4 frames
    bubbles = [
        [(6, 11), (10, 8)],
        [(6, 9), (10, 7)],
        [(5, 8), (10, 11)],
        [(6, 12), (9, 9)],
    ]
    for f in range(4):
        img = machine_base((P["R"], P["r"], P["x"]), seed=21)
        # Wide centered JDT bio-tank glass window with clean humanoid clone silhouette
        tank = [
            "................",
            "................",
            "................",
            "................",
            "................",
            "....KKKKKKKK....",
            "...K54333345K...",
            "...K43266234K...",
            "...K43666634K...",
            "...K43266234K...",
            "...K43366334K...",
            "...K53633635K...",
            "...k54444445k...",
            "....ssssssss....",
            "................",
            "................",
        ]
        paint(img, tank, P)
        # Subtle glass reflection along top-left corner of viewport
        img.putpixel((4, 6), rgba(P["1"]))
        img.putpixel((5, 6), rgba(P["2"]))
        img.putpixel((4, 7), rgba(P["2"]))
        # Gentle breathing pulse on humanoid torso & head edge
        if f in (1, 2):
            img.putpixel((7, 8), rgba(P["5"]))
            img.putpixel((8, 8), rgba(P["5"]))
            img.putpixel((7, 9), rgba(P["5"]))
            img.putpixel((8, 9), rgba(P["5"]))
            img.putpixel((6, 8), rgba(P["2"]))
            img.putpixel((9, 8), rgba(P["2"]))
        # Rising bio-bubbles
        for bx, by in bubbles[f]:
            img.putpixel((bx, by), rgba(P["1"]))
        # Clean JDT casing side pips (spaced 1px off the tank bezel)
        img.putpixel((1, 8), rgba(P["K"]))
        img.putpixel((1, 9), rgba(P["r"] if f % 2 == 0 else P["R"]))
        img.putpixel((14, 8), rgba(P["K"]))
        img.putpixel((14, 9), rgba(P["a"] if f in (1, 2) else P["Q"]))
        frames.append(img)
    save_strip(BLK / "clone_chamber_side.png", frames)
    machine_top(P["R"], P["r"], P["x"], P["1"], P["3"], seed=22).save(BLK / "clone_chamber_top.png")
    machine_bottom(P["r"], seed=23).save(BLK / "clone_chamber_bottom.png")


def make_clone_life_support():
    # 8-frame smooth connected ECG heartbeat waveform across monitor x=7..13
    ecg_wave = [0, 0, 1, 2, -1, 0, 0, 0, 0, 0, 0, 0]
    frames = []
    for f in range(8):
        img = machine_base((P["g"], P["n"], P["V"]), seed=31)
        panel = [
            "................",
            "................",
            "................",
            "................",
            "................",
            "..KK..KKKKKKKK..",
            "..KoK.KOOOOOOK..",
            "..K4K.KOOOOOOK..",
            "..K2K.KOOOOOOK..",
            "..K3K.KOOOOOOK..",
            "..K4K.kZZZZZZk..",
            "..K5K..KYYYYbK..",
            "..kKk..kbbbbwk..",
            "...s....sssss...",
            "................",
            "................",
        ]
        paint(img, panel, P)
        # Subtle pulsing bio fluid gauge on the left
        if f in (0, 1, 7):
            img.putpixel((3, 7), rgba(P["1"]))
            img.putpixel((3, 8), rgba(P["2"]))
        elif f in (2, 3, 6):
            img.putpixel((3, 7), rgba(P["O"]))
            img.putpixel((3, 8), rgba(P["1"]))
            img.putpixel((3, 9), rgba(P["2"]))
        else:
            img.putpixel((3, 7), rgba(P["2"]))
            img.putpixel((3, 8), rgba(P["3"]))
        img.putpixel((3, 10), rgba(P["2"]))
        # Connected ECG vitals line inside monitor (x=7..13, baseline y=8)
        prev_y = None
        for dx in range(7):
            idx = (dx + (f * 3) // 2) % len(ecg_wave)
            wy = max(6, min(9, 8 - ecg_wave[idx]))
            img.putpixel((7 + dx, 8), rgba(0x163820))
            if prev_y is not None and abs(wy - prev_y) > 1:
                step = 1 if wy > prev_y else -1
                for my in range(prev_y + step, wy, step):
                    img.putpixel((7 + dx, my), rgba(P["v"]))
            col = P["G"] if ecg_wave[idx] >= 2 else (P["g"] if ecg_wave[idx] != 0 else P["n"])
            img.putpixel((7 + dx, wy), rgba(col))
            prev_y = wy
        img.putpixel((12, 11), rgba(P["g"] if f < 4 else P["n"]))
        img.putpixel((13, 11), rgba(P["K"]))
        frames.append(img)
    save_strip(BLK / "clone_life_support_side.png", frames)
    machine_top(P["g"], P["n"], P["V"], P["G"], P["n"], seed=32).save(BLK / "clone_life_support_top.png")
    machine_bottom(P["v"], seed=33).save(BLK / "clone_life_support_bottom.png")


def swirled_goo(ramp, seed=0, phase=0.0, brightness_shift=0.0):
    """Seamless tileable 16x16 JDT gooblock_tier*-style diagonal marbled ribbons."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
    n = len(ramp)
    for y in range(16):
        for x in range(16):
            u = x / 16.0 * math.tau
            v = y / 16.0 * math.tau
            # Tileable diagonal ribbon wave matching JDT gooblock_tier3.png
            wave = (
                math.sin(u + v + phase)
                + 0.42 * math.sin(2.0 * u - v + seed)
                + 0.25 * math.cos(u - 2.0 * v + seed * 1.7 + phase)
                + 0.14 * (deterministic_noise(x, y, int(seed * 100)) - 0.5)
                + brightness_shift
            )
            t = max(0.0, min(0.999, (wave + 1.55) / 3.10))
            img.putpixel((x, y), rgba(ramp[int(t * n)]))
    return img


def make_parasitic_goo():
    active_ramp = [P["L"], P["l"], P["j"], P["i"], P["p"], P["P"]]
    paused_ramp = [0x1D1721, P["0"], P["9"], P["8"], P["7"], 0xA696B0]
    swirled_goo(active_ramp, seed=2.3).save(BLK / "parasitic_goo.png")
    swirled_goo(paused_ramp, seed=2.3).save(BLK / "parasitic_goo_paused.png")

    # Branching organic veins radiating symmetrically to all 4 borders
    vein_map = [
        "......bb........",
        "......ba...b....",
        ".....ba...bab...",
        ".bb..ba..bab....",
        ".babbab.baab..b.",
        "..babaababb..ba.",
        "...baaaabb..bab.",
        "....baaaab.baa..",
        "...baaaaaaaab...",
        "..bab.baaaab....",
        ".bab..babaab.bb.",
        ".b...baab.babb..",
        "....bab...babb..",
        "...bab...ba..b..",
        "....b....ba.....",
        ".........bb.....",
    ]
    # Build 4 animated frames with an outward pulsing sheen wave from (7.5, 7.5)
    vein_frames = []
    for f in range(4):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        for y in range(16):
            for x in range(16):
                ch = vein_map[y][x]
                if ch == ".":
                    continue
                dist = math.hypot(x - 7.5, y - 7.5)
                pulse = math.sin(dist * 0.9 - f * math.tau / 4.0)
                if ch == "b":
                    col = P["l"] if pulse > 0.35 else P["L"]
                else:
                    col = P["P"] if pulse > 0.65 else (P["p"] if pulse > 0.1 else (P["i"] if pulse > -0.45 else P["j"]))
                img.putpixel((x, y), rgba(col))
        vein_frames.append(img)
    save_strip(BLK / "parasitic_goo_veins.png", vein_frames)

    paused_veins = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            ch = vein_map[y][x]
            if ch == "b":
                paused_veins.putpixel((x, y), rgba(0x231C28))
            elif ch == "a":
                paused_veins.putpixel((x, y), rgba(P["8"] if (x + y) % 3 == 0 else P["9"]))
    paused_veins.save(BLK / "parasitic_goo_veins_paused.png")

    # Item: chunky glossy swirled parasitic goo dollop (JDT polymorphic_catalyst silhouette)
    blob = [
        "................",
        "................",
        "......LLLL......",
        "....LLljjjLL....",
        "...LljipppjiL...",
        "..LljippPPpiL...",
        "..LjipPPpiijjL..",
        ".LljiPPpiijjllL.",
        ".LljippiijjlllL.",
        ".LLljiijjlljLL..",
        "..LLljjlllljL...",
        "...LLllllllL....",
        "....LLlljLL.....",
        "......LLL.......",
        "................",
        "................",
    ]
    itm = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(itm, blob, P)
    itm.save(ITM / "parasitic_goo.png")


def make_glow_goo():
    glow_ramp = [0x9E6015, 0xC4811E, P["$"], P["#"], P["@"], P["!"]]
    frames = [
        swirled_goo(glow_ramp, seed=5.1, phase=f * math.tau / 4.0, brightness_shift=0.14 * math.sin(f * math.tau / 4.0) + 0.28)
        for f in range(4)
    ]
    save_strip(BLK / "glow_goo.png", frames)

    # Balanced rounded organic glowing amber pool (4 shimmering frames)
    mat_frames = []
    for f in range(4):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        ph = f * math.tau / 4.0
        for y in range(16):
            for x in range(16):
                dx, dy = x - 7.5, y - 7.5
                ang = math.atan2(dy, dx)
                dist = math.hypot(dx, dy)
                edge = 5.6 + 0.55 * math.sin(ang * 4.0 + 0.4) + 0.42 * math.cos(ang * 3.0 - 0.9) + 0.22 * math.sin(ph + ang)
                if dist > edge:
                    continue
                if dist > edge - 0.95:
                    col = 0x9E6015 if dist > edge - 0.35 else 0xC4811E
                else:
                    shimmer = 0.5 * math.sin(x * 0.7 + y * 0.7 + ph) + 0.3 * math.cos(dist * 0.9 - ph)
                    if dist < 2.4 and shimmer > -0.25:
                        col = P["!"]
                    elif dist < 3.8 + 0.55 * shimmer:
                        col = P["@"]
                    elif shimmer > 0.12:
                        col = P["#"]
                    else:
                        col = P["$"]
                img.putpixel((x, y), rgba(col))
        mat_frames.append(img)
    save_strip(BLK / "glow_goo_mat.png", mat_frames)

    # Item: chunky rounded luminous amber-gold dollop matching JDT polymorphic_catalyst & parasitic_goo
    drop = [
        "................",
        "............!... ",
        "......%%%%......",
        "....%%#$$#%%....",
        "...%#$@!!@#$%...",
        "..%#$@!!!@@#$%..",
        "..%#@!!@@#$$#%..",
        ".%%#@!@@#$$%%%..",
        ".%$#@@#$$%%^%%..",
        ".%%$$#$$%%%^^...",
        "..%%$$%%%%^^...@",
        "...%%%%%^^^.....",
        "....%%^^^%%.....",
        "..@...%%%.......",
        "................",
        "................",
    ]
    drop[1] = "............!..."
    itm = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(itm, drop, P)
    itm.save(ITM / "glow_goo.png")


def make_module(path, strip_hi, strip_mid, strip_lo, emblem, emblem_pal, tier="ferricore"):
    """Unified JDT expansion card/module silhouette matching machine_settings_copier & template_*."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    if tier == "eclipse":
        body = [
            "...UUUUUUUUUU...",
            "..UJIIIIIIIJEU..",
            "..UEssssssssEU..",
            "..UEOOOOOOOOEU..",
            "..UEEooooooEEU..",
            "..UEOooooooOEU..",
            "..UEOooooooOEU..",
            "..UEOooooooOEU..",
            "..UEOooooooOEU..",
            "..UEOooooooOEU..",
            "..UEOOOOOOOOEU..",
            "..UEzEEEEEEzEU..",
            "...UUUOOOOOUUU..",
            "....WYWYWYWYW...",
            ".....w.w.w.w....",
            "................",
        ]
        # Replace bottom teeth symmetrically
        body[13] = "...UWYUYWUYWU..."
        body[14] = "....w..w..w....."
        # Clean eclipse casing palette
        mod_pal = dict(P)
        mod_pal["s"] = strip_mid
        mod_pal["U"] = P["O"]
        mod_pal["J"] = P["J"]
        mod_pal["I"] = P["I"]
        mod_pal["E"] = P["E"]
        mod_pal["z"] = P["z"]
        paint(img, body, mod_pal)
        for x in range(4, 12):
            img.putpixel((x, 2), rgba(strip_hi if x < 8 else strip_mid))
        img.putpixel((12, 2), rgba(strip_lo))
        img.putpixel((3, 2), rgba(strip_mid))
        # Subtle blazegold corner bolts
        img.putpixel((3, 11), rgba(P["y"]))
        img.putpixel((12, 11), rgba(P["y"]))
    else:
        body = [
            "...UUUUUUUUUU...",
            "..UFFFFFFFFFFU..",
            "..UcDDDDDDDDdU..",
            "..UcKKKKKKKKcU..",
            "..UcKooooooKcU..",
            "..UcKooooooKcU..",
            "..UcKooooooKcU..",
            "..UcKooooooKcU..",
            "..UcKooooooKcU..",
            "..UcKooooooKcU..",
            "..UckZZZZZZkcU..",
            "..UcssssssssdU..",
            "...UUUUUUUUUU...",
            "....Nb.Nb.Nb....",
            "....Nw.Nw.Nw....",
            "................",
        ]
        mod_pal = dict(P)
        mod_pal["D"] = strip_mid
        mod_pal["d"] = strip_lo
        paint(img, body, mod_pal)
        # Bevel highlight across tier strip
        for x in range(4, 12):
            img.putpixel((x, 2), rgba(strip_hi if x < 8 else strip_mid))
        img.putpixel((3, 2), rgba(strip_hi))
        img.putpixel((12, 2), rgba(strip_lo))
        # Clean JDT bottom status pips
        img.putpixel((4, 11), rgba(strip_hi))
        img.putpixel((5, 11), rgba(strip_mid))
        img.putpixel((11, 11), rgba(P["u"]))
        # Bottom pins cleanly shaded like gold card contacts
        for px in (4, 7, 10):
            img.putpixel((px, 13), rgba(P["Y"]))
            img.putpixel((px + 1, 13), rgba(P["y"]))
            img.putpixel((px, 14), rgba(P["w"]))
            img.putpixel((px + 1, 14), rgba(P["N"]))
    # Paint 6x6 central emblem inside dark obsidian window (x=5..10, y=4..9)
    for dy, row in enumerate(emblem):
        for dx, ch in enumerate(row):
            if ch in emblem_pal:
                img.putpixel((5 + dx, 4 + dy), rgba(emblem_pal[ch]))
    img.save(path)


def make_modules():
    make_module(
        ITM / "life_support_module.png",
        P["g"], P["n"], P["V"],
        [
            ".22.2.",
            "212323",
            "223344",
            ".3344.",
            "..45..",
            "......",
        ],
        P,
    )
    make_module(
        ITM / "recovery_module.png",
        P["Y"], P["y"], P["w"],
        [
            "..YY..",
            ".Y!yY.",
            "Yg!Yg.",
            ".bYYb.",
            ".byyb.",
            "..bb..",
        ],
        P,
    )
    make_module(
        ITM / "harvest_module.png",
        P["a"], P["T"], P["Q"],
        [
            "...YYg",
            "..YygV",
            "..yYn.",
            ".YbV..",
            ".bV...",
            "w.....",
        ],
        P,
    )
    make_module(
        ITM / "player_clone_module.png",
        P["A"], P["a"], P["Q"],
        [
            "..Aa..",
            "..at..",
            ".AttT.",
            "..tT..",
            ".T..q.",
            ".q..Q.",
        ],
        P,
        tier="eclipse",
    )


def make_cores():
    # Basic Consciousness Core: Blazegold containment cage around faceted crimson bio-gem
    basic = [
        "................",
        "......WWWW......",
        ".....WYyyYW.....",
        "....WYw55wYW....",
        "...WYw4124wYW...",
        "..WYw412234wYW..",
        ".WYw52233345wYW.",
        ".WYw53333445wYW.",
        ".WYw53444455wYW.",
        "..WYw544455wYW..",
        "...WYw5555wYW...",
        "....WNbwwbNW....",
        ".....NWbbWN.....",
        "......NNNN......",
        "................",
        "................",
    ]
    c1 = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(c1, basic, P)
    # 4 crisp blazegold cardinal energy prongs
    for px, py, col in [(7, 1, P["Y"]), (8, 1, P["y"]), (7, 14, P["b"]), (8, 14, P["w"]),
                        (1, 7, P["Y"]), (1, 8, P["y"]), (14, 7, P["b"]), (14, 8, P["w"])]:
        c1.putpixel((px, py), rgba(col))
    c1.save(ITM / "consciousness_core.png")

    # Advanced Consciousness Core: Eclipse Alloy + Celestigem star core
    adv = [
        ".......aA.......",
        "......OaaO......",
        "....OOJttJOO....",
        "...OJEQAAQEJO...",
        "..OJZQAtTaQZJO..",
        "..OEQaATTaTQEO..",
        ".OJEQaAttTqQEJO.",
        "AaEQAttTTqqqQEAa",
        "aAEQQtttqqQQQEAA",
        ".OJEQQqqqqQQEJO.",
        "..OEQQQQQQQQEO..",
        "..OIZQQQQQQZIO..",
        "...OIEZZZZIEO...",
        "....OOEEEEOO....",
        "......OQQO......",
        ".......aa.......",
    ]
    # Soften extreme outer points to clean balanced 16x16 silhouette
    adv[7] = ".aEZQAtTTqQZEAa."
    adv[8] = ".aEZQqtqqqQZEAa."
    c2 = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(c2, adv, P)
    # Match top-left facet specular highlight with consciousness_core
    c2.putpixel((6, 5), rgba(P["A"]))
    c2.putpixel((7, 5), rgba(P["A"]))
    c2.putpixel((6, 6), rgba(P["a"]))
    # Tiny glowing blazegold accent studs at diagonals
    for cx, cy in ((3, 3), (12, 3), (3, 12), (12, 12)):
        c2.putpixel((cx, cy), rgba(P["Y"]))
    c2.save(ITM / "advanced_consciousness_core.png")


def make_brush(path, tip_ramp):
    """Handheld JDT-style goo brush: Ferricore/slate handle + Blazegold ferrule + swirled dripping goo head."""
    r0, r1, r2, r3, r4, r5 = tip_ramp
    pal = dict(P)
    pal.update({"%": r0, "$": r1, "#": r2, "@": r3, "!": r4, "*": r5})
    rows = [
        "..........%%....",
        ".........%##%...",
        "........%#@!#%..",
        ".......%#@*!#%..",
        "......%$@!!@#%..",
        "......%$#@@#$%..",
        "......wWYb$$%%..",
        ".....wYbYw%%%...",
        "....Ucmduw..#...",
        "...UcsmU........",
        "..UcsdU.........",
        ".UcsdU..........",
        ".UdsU...........",
        ".UUU............",
        "................",
        "................",
    ]
    # Adjust brush tip nicely onto the diagonal ferrule with a clean hanging droplet
    rows = [
        "...........%%...",
        ".........%%$%%..",
        "........%$#@!#%.",
        "........%#@*!#%.",
        ".......%$#@!@#%.",
        "......wY%$####%.",
        ".....wYbY%$$%%..",
        "....UcbwYw..%#..",
        "...Ucsduw...%...",
        "..UcsdU.........",
        ".UcsdU..........",
        ".UdsU...........",
        ".UUU............",
        "................",
        "................",
        "................",
    ]
    # Center the diagonal from bottom-left (1,14) to top-right (14,1) like time_wand / ferricore_wrench!
    rows = [
        "................",
        "...........%%...",
        ".........%%$#%..",
        "........%$#@*!%.",
        ".......%$#@!!#%.",
        ".......%$#@@#$%.",
        "......wY%$$###%.",
        ".....wYbY%$%$%..",
        "....UcswYw..#*..",
        "...Ucmduw...%...",
        "..UcsdU.........",
        ".UcsdU..........",
        ".UdsU...........",
        "UcsU............",
        "UUU.............",
        "................",
    ]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(img, rows, pal)
    img.save(path)


def make_terminal():
    """Handheld JDT-style portable goo terminal matching machine_settings_copier & pocket_generator."""
    rows = [
        "..........UpU...",
        "..........UaU...",
        "...UUUUUUUUkUU..",
        "..UFFFFFFFFFFcU.",
        "..UcKKKKKKKKKcU.",
        "..UcKOOOOOOOKcU.",
        "..UcKOiO..OpOKcU",
        "..UcKOOtaatOOKcU",
        "..UcKOOOOtOOOKcU",
        "..UcKOOOOPOOOKcU",
        "..UckZZZZZZZkcU.",
        "..Ucg.Y.sddsscU.",
        "..UcsmssdsdsscU.",
        "..UcssssssssdcU.",
        "...UUUUUUUUUUU..",
        "................",
    ]
    # Keep screen edge strictly symmetric on rows 6..9 (width 16)
    rows[6] = "..UcKOiO.OpOKcU."
    rows[7] = "..UcKOOtaatOKcU."
    rows[8] = "..UcKOOOtOOOKcU."
    rows[9] = "..UcKOOOPOOOKcU."
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    paint(img, rows, P)
    # Soft antenna glow tip & screen corner sheen + crisp node cores
    img.putpixel((11, 0), rgba(P["P"]))
    img.putpixel((11, 1), rgba(P["t"]))
    img.putpixel((5, 5), rgba(P["Z"]))
    img.putpixel((6, 6), rgba(P["P"]))
    img.putpixel((10, 6), rgba(P["P"]))
    img.putpixel((8, 9), rgba(P["p"]))
    # Tiny crisp green & amber LED indicators
    img.putpixel((4, 11), rgba(P["g"]))
    img.putpixel((5, 11), rgba(P["v"]))
    img.putpixel((7, 11), rgba(P["Y"]))
    img.putpixel((8, 11), rgba(P["b"]))
    img.save(ITM / "goo_terminal.png")


def main():
    make_goo_controller()
    make_clone_chamber()
    make_clone_life_support()
    make_parasitic_goo()
    make_glow_goo()
    make_modules()
    make_cores()
    make_brush(ITM / "goo_brush.png", [P["L"], P["l"], P["j"], P["i"], P["p"], P["P"]])
    make_brush(ITM / "glow_goo_brush.png", [P["^"], P["%"], P["$"], P["#"], P["@"], P["!"]])
    make_terminal()
    print("Generated all 26 JDT-style textures.")


if __name__ == "__main__":
    main()
