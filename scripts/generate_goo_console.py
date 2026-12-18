#!/usr/bin/env python3
"""Draw the JDT-style goo network console atlas: button strips, icons, medium chips, nine-slice frames, and logo."""

from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent.parent / "src/main/resources/assets/jdte/textures/gui/goo_console.png"


def rgba(value, alpha=255):
    return (value >> 16 & 255, value >> 8 & 255, value & 255, alpha)


def strip(img, row, fill, hi, lo, border_tl, border_br):
    """256x20 horizontal strip matching JDT blankbutton.png bevels and rounded corners."""
    y = row * 20
    for x in range(256):
        for dy in range(20):
            if (x == 0 and dy in (0, 19)) or (x == 255 and dy in (0, 19)):
                continue
            if dy == 0:
                color = border_br if x == 254 else border_tl
            elif dy == 19:
                color = border_br
            elif x == 0:
                color = border_br if dy == 18 else border_tl
            elif x == 255:
                color = border_br
            elif dy == 1:
                color = hi
            elif dy == 18:
                color = lo
            elif x == 1:
                color = lo if dy == 18 else hi
            elif x == 254:
                color = hi if dy == 1 else lo
            else:
                color = fill
            img.putpixel((x, y + dy), rgba(color))


def slice9_panel(img, ox, oy, fill, border_tl, border_br, hi_tl, lo_br, inner_ring=None):
    """24x24 nine-slice with exact JDT background.png 6x6 rounded corner bevel geometry."""
    for dy in range(24):
        for dx in range(24):
            cx = min(dx, 23 - dx)
            cy = min(dy, 23 - dy)
            top = dy < 12
            left = dx < 12
            if cx + cy <= 1:
                continue
            if cx == 0 or cy == 0 or (cx == 1 and cy == 1):
                if top and left:
                    color = border_tl
                elif (not top) and (not left):
                    color = border_br
                elif (cy == 0 or cx == 0) and (top or left):
                    color = border_tl
                else:
                    color = border_br
                if not top and left and dy == 23:
                    color = border_br
                if top and not left and dx == 23:
                    color = border_br
                img.putpixel((ox + dx, oy + dy), rgba(color))
                continue

            if top and left:
                color = hi_tl if (cx in (1, 2) or cy in (1, 2) or (cx == 3 and cy == 3)) else fill
            elif (not top) and (not left):
                color = lo_br if (cx in (1, 2) or cy in (1, 2) or (cx == 3 and cy == 3)) else fill
            elif top and not left:
                if dy == 1 and dx <= 21 or dy == 2 and dx <= 20:
                    color = hi_tl
                elif (dx == 22 or dx == 21) and dy >= 3 or (dy == 1 and dx == 22):
                    color = lo_br
                else:
                    color = fill
            else:
                if dx == 1 and dy <= 21 or dx == 2 and dy <= 20:
                    color = hi_tl
                elif (dy == 22 or dy == 21) and dx >= 3 or (dx == 1 and dy == 22):
                    color = lo_br
                else:
                    color = fill

            if inner_ring is not None and (cx == 1 or cy == 1 or (cx == 2 and cy == 2)):
                color = inner_ring
            img.putpixel((ox + dx, oy + dy), rgba(color))


def slice9_well(img, ox, oy, fill, inner_edge, sh_tl, hi_br, corner):
    """24x24 recessed slot/well matching Minecraft/JDT recessed container geometry."""
    for dy in range(24):
        for dx in range(24):
            if (dx == 23 and dy == 0) or (dx == 0 and dy == 23):
                color = corner
            elif dx == 0 or dy == 0:
                color = sh_tl
            elif dx == 23 or dy == 23:
                color = hi_br
            elif (dx == 22 and dy == 1) or (dx == 1 and dy == 22):
                color = corner
            elif dx == 1 or dy == 1:
                color = inner_edge
            elif dx == 22 or dy == 22:
                color = inner_edge
            else:
                color = fill
            img.putpixel((ox + dx, oy + dy), rgba(color))


def sprite(img, ox, oy, rows, palette):
    for dy, line in enumerate(rows):
        for dx, ch in enumerate(line):
            if ch in palette:
                img.putpixel((ox + dx, oy + dy), rgba(palette[ch]))


# Authentic palette sampled from Just Dire Things 1.5.7 GUI textures
PALETTE = {
    "k": 0x353535,  # JDT button dark outline
    "d": 0x4A4A4A,  # dark charcoal
    "m": 0x5E5E5E,  # JDT mid-dark gray
    "s": 0x8B8B8B,  # Minecraft/JDT slot gray
    "l": 0xA8A8A8,  # JDT button shade
    "w": 0xEEEEEE,  # JDT button highlight
    "W": 0xFFFFFF,  # pure highlight
    # JDT greens (active.png, add.png, pullitems.png)
    "g": 0x37703B,
    "G": 0x4E8F46,
    "h": 0x7AC25F,
    # JDT reds (inactive.png, remove.png, senditems.png, direction-none.png)
    "r": 0x61202D,
    "R": 0x812B37,
    "q": 0xC1424B,
    # JDT ambers / golds (filter-item.png)
    "o": 0xB04E23,
    "O": 0xC77528,
    "y": 0xDEA83C,
    "Y": 0xF2C963,
    # Fluid blue
    "b": 0x225B8C,
    "B": 0x3B9EDB,
    "c": 0x7FD0F7,
    # Chemical / parasitic goo purple
    "p": 0x5B2D7A,
    "P": 0x9B54BE,
    "v": 0xC98EE8,
    # Goo controller teal
    "t": 0x246B62,
    "T": 0x46A89B,
    "e": 0x84DDD0,
}

ICONS_A = {
    "PIN": [
        "................",
        ".......kk.......",
        "......kmmk......",
        "....kk.kk.kk....",
        "...kmdkkkkdmk...",
        "..kmk..gg..kmk..",
        "..kmd.ghhg.dmk..",
        ".kmmk.ghGg.kmmk.",
        ".kmmk.gGGg.kmmk.",
        "..kmd.gGGg.dmk..",
        "..kmk..gg..kmk..",
        "...kmdkkkkdmk...",
        "....kk.kk.kk....",
        "......kmmk......",
        ".......kk.......",
        "................",
    ],
    "ALL": [
        "................",
        "..kkkkk..kkkkk..",
        ".kmsssmkkmsssmk.",
        ".kmkWkmkkmkWkmk.",
        ".kmkkkmkkmkdkmk.",
        ".kssssskksssssk.",
        "..kkkkk..kkkkk..",
        "................",
        "..kkkkk..kkkkk..",
        ".kmsssmkkmsssmk.",
        ".kmkWkmkkmkWkmk.",
        ".kmkdkmkkmkdkmk.",
        ".kssssskksssssk.",
        "..kkkkk..kkkkk..",
        "................",
        "................",
    ],
    "EYE": [
        "................",
        "................",
        "................",
        ".....kkkkkk.....",
        "...kkwWWWWwkk...",
        "..kwWskbbksWwk..",
        ".kwWskbBBcksWwk.",
        ".kWWskBkkBksWWk.",
        ".kWWskbBBcksWWk.",
        "..kwWskbbksWwk..",
        "...kkwWWWWwkk...",
        ".....kkkkkk.....",
        "................",
        "................",
        "................",
        "................",
    ],
    "CLOSE": [
        "................",
        "................",
        "................",
        "...rr......rr...",
        "..rqRr....rqRr..",
        "...rqRr..rqRr...",
        "....rqRrrqRr....",
        ".....rqRqRr.....",
        ".....rRqqRr.....",
        "....rqRrrqRr....",
        "...rqRr..rqRr...",
        "..rRRr....rRRr..",
        "...rr......rr...",
        "................",
        "................",
        "................",
    ],
    "EDIT": [
        "................",
        "...........kk...",
        "..........kqqk..",
        ".........kqRRk..",
        "........kYYyk...",
        ".......kYyOk....",
        "......kYyOk.....",
        ".....kYyOk......",
        "....kYyOk.......",
        "...kYyOk........",
        "..kssOk.........",
        "..kssk..........",
        "..kkk...........",
        "................",
        "................",
        "................",
    ],
    "SEARCH": [
        "................",
        "................",
        "....kkkkkk......",
        "...kmWWWWmk.....",
        "..kmWccccWmk....",
        "..kmWcBBcWmk....",
        "..kmWcBBcWmk....",
        "..kmWccccWmk....",
        "...kmWWWWmk.....",
        "....kkkkkkmk....",
        ".........kmOk...",
        "..........kmOk..",
        "...........kOk..",
        "............kk..",
        "................",
        "................",
    ],
    "DOWN": [
        "................",
        "................",
        "................",
        "................",
        "................",
        "..kkkkkkkkkkkk..",
        "..kwwwwwwwwwwk..",
        "...kllllllllk...",
        "....kssssssk....",
        ".....kmmmmk.....",
        "......kddk......",
        ".......kk.......",
        "................",
        "................",
        "................",
        "................",
    ],
    "LEFT": [
        "................",
        "................",
        ".........kk.....",
        "........kwk.....",
        ".......kwlk.....",
        "......kwlsk.....",
        ".....kwlsmk.....",
        "....kwlsmdk.....",
        "....kwlsmdk.....",
        ".....kwlsmk.....",
        "......kwlsk.....",
        ".......kwlk.....",
        "........kwk.....",
        ".........kk.....",
        "................",
        "................",
    ],
    "RIGHT": [
        "................",
        "................",
        ".....kk.........",
        ".....kwk........",
        ".....klwk.......",
        ".....kslwk......",
        ".....kmslwk.....",
        ".....kdmslwk....",
        ".....kdmslwk....",
        ".....kmslwk.....",
        ".....kslwk......",
        ".....klwk.......",
        ".....kwk........",
        ".....kk.........",
        "................",
        "................",
    ],
    "INPUT": [
        "................",
        ".......gg.......",
        "......ghGg......",
        "......ghGg......",
        "......ghGg......",
        "....ggghGggg....",
        "...ghhhhhGGgg...",
        "....ghhGGGGg....",
        ".....ghGGGg.....",
        "......gGGg......",
        ".......gg.......",
        ".kkkkkkkkkkkkkk.",
        ".ksssswwwwssssk.",
        ".kmmmmmmmmmmmmk.",
        "..kkkkkkkkkkkk..",
        "................",
    ],
    "OUTPUT": [
        "................",
        "..kkkkkkkkkkkk..",
        ".ksssswwwwssssk.",
        ".kmmmmmmmmmmmmk.",
        ".kkkkkkkkkkkkkk.",
        ".......rr.......",
        "......rqRr......",
        ".....rqqqRRr....",
        "....rqqqRRRr....",
        "...rqqRRRRRRr...",
        "....rrrqqrrr....",
        "......rqRr......",
        "......rqRr......",
        "......rqRr......",
        ".......rr.......",
        "................",
    ],
    "ROUTE": [
        "................",
        "...........kkkk.",
        "..........kYyyOk",
        "........kkkyyOkk",
        ".......kdk.kkkk.",
        ".kkkk..kdk......",
        "kWsssk.kdk......",
        "ksYYskkkdk......",
        "ksOosk.kdk......",
        "ksmmmk.kdk......",
        ".kkkk..kdk.kkkk.",
        "........kkkyyOkk",
        "..........kYyyOk",
        "...........kkkk.",
        "................",
        "................",
    ],
    "RANK": [
        "................",
        "................",
        "..kkkkkkkkkkkk..",
        "..khhhhhhhhhgk..",
        "..kGGGGGGGGGgk..",
        "................",
        "..kkkkkkkkk.....",
        "..kYYYYYYOk.....",
        "..kOOOOOOok.....",
        "................",
        "..kkkkkk........",
        "..kBBBBk........",
        "..kbbbbk........",
        "................",
        "................",
        "................",
    ],
    "PLUS": [
        "................",
        "................",
        "................",
        "......gggg......",
        "......ghhg......",
        "......ghGg......",
        "...gggghGgggg...",
        "...ghhhhhGGgg...",
        "...gGGGGGGGGg...",
        "...ggggGGgggg...",
        "......gGGg......",
        "......gGGg......",
        "......gggg......",
        "................",
        "................",
        "................",
    ],
    "ARRANGE": [
        "................",
        ".....kkkkkk.....",
        ".....kWWWWk.....",
        ".....kllllk.....",
        ".....kssssk.....",
        "......kmmk......",
        "..kkkkkkkkkkkk..",
        "..km..kmmk..mk..",
        "..km..kmmk..mk..",
        ".kkkk.kkkk.kkkk.",
        ".kYYk.khhk.kBBk.",
        ".kOok.kGGk.kbbk.",
        ".kkkk.kkkk.kkkk.",
        "................",
        "................",
        "................",
    ],
    "WARN": [
        "................",
        ".......kk.......",
        "......kYYk......",
        "......kYYk......",
        ".....kYkkYk.....",
        ".....kYkkYk.....",
        "....kYykkYyk....",
        "....kYykkYyk....",
        "...kYyYkkYyYk...",
        "...kYyYyyYyYk...",
        "..kYyYOkkOYyYk..",
        "..kYYyOkkOyYYk..",
        ".kYYYYOOOOYYYYk.",
        ".kkkkkkkkkkkkkk.",
        "................",
        "................",
    ],
}

ICONS_B = {
    "BOLT": [
        "................",
        ".........kkkk...",
        "........kYYyk...",
        ".......kYyOk....",
        "......kYyOk.....",
        ".....kYyOk......",
        "....kYYYYYyk....",
        "....kOyyyyOk....",
        ".......kYyOk....",
        "......kYyOk.....",
        ".....kYyOk......",
        "....kYyOk.......",
        "...kOook........",
        "...kkkk.........",
        "................",
        "................",
    ],
    "TRASH": [
        "................",
        "......kkkk......",
        "..kkkkrrrrkkkk..",
        "..kqqqqRRrrrrk..",
        "..kkkkkkkkkkkk..",
        "...kssWssWssk...",
        "...ksdksskdsk...",
        "...ksdksskdsk...",
        "...ksdksskdsk...",
        "...ksdksskdsk...",
        "...ksdksskdsk...",
        "...ksssmmsssk...",
        "...kmmmmmmmmk...",
        "....kkkkkkkk....",
        "................",
        "................",
    ],
    "COPY": [
        "................",
        "..kkkkkkkk......",
        "..kWWWWWWk......",
        "..kWssssWk......",
        "..kWsWWkkkkkkkk.",
        "..kWssskWWWWWWk.",
        "..kWsWskWssssWk.",
        "..kWssskWsWWsWk.",
        "..kWssskWssssWk.",
        "..kkkkkkWsWWsWk.",
        ".......kWssssWk.",
        ".......kllllllk.",
        ".......kkkkkkkk.",
        "................",
        "................",
        "................",
    ],
    "PASTE": [
        "................",
        ".....kkkkkk.....",
        "..kkkoYYYYokkk..",
        "..kOykWWWWkyOk..",
        "..kOykllllkyOk..",
        "..kOykWssWkyOk..",
        "..kOykllllkyOk..",
        "..kOykWssWkyOk..",
        "..kOykllllkyOk..",
        "..kOykWsklkyOk..",
        "..kOykllllkyOk..",
        "..kOokkkkkkoOk..",
        "..koOOOOOOOOok..",
        "...kkkkkkkkkk...",
        "................",
        "................",
    ],
    "FILTER": [
        "................",
        "................",
        ".kkkkkkkkkkkkkk.",
        ".kWWWWllllllssk.",
        "..kYyyOOOOOook..",
        "...kYyyOOOOok...",
        "....kYyyOOok....",
        ".....kYyOok.....",
        "......kYYk......",
        "......kYOk......",
        "......kYOk......",
        "......kYOk......",
        "......kOok......",
        ".......kk.......",
        "................",
        "................",
    ],
    "HUB": [
        "................",
        "................",
        ".kkk........kkk.",
        ".kTk..kkkk..kTk.",
        ".kTekkPPPPkkeTkk",
        "...kkkPvvPkkk...",
        ".....kPvvPk.....",
        ".....kPppPk.....",
        "...kkkPppPkkk...",
        ".kTekkPPPPkkeTkk",
        ".kTk..kkkk..kTk.",
        ".kkk........kkk.",
        "................",
        "................",
        "................",
        "................",
    ],
    "CHECK": [
        "................",
        "................",
        "................",
        "............gg..",
        "...........ghhg.",
        "..........ghhGg.",
        ".........ghhGGg.",
        "..gg....ghhGGg..",
        ".ghhg..ghhGGg...",
        "..ghhgghhGGg....",
        "...ghhhGGGg.....",
        "....gGGGGg......",
        ".....gggg.......",
        "................",
        "................",
        "................",
    ],
    "LOCK": [
        "................",
        "......kkkk......",
        ".....kWssWk.....",
        "....kWs..sWk....",
        "....kWs..sWk....",
        "...kkkkkkkkkk...",
        "...kYYYYYYYYk...",
        "...kYyykkYyOk...",
        "...kYyykkYyOk...",
        "...kYyYkkOYOk...",
        "...kYyOOOOyOk...",
        "...koOOOOOOok...",
        "...kkkkkkkkkk...",
        "................",
        "................",
        "................",
    ],
}

# Medium chips ordered to match GooRoute.Medium: ITEM, ENERGY, FLUID, CHEMICAL
CHIPS = [
    (0x353535, 0xDEA83C, 0xF2C963, 0xB04E23, [
        "........",
        ".kkkkkk.",
        ".kWssWk.",
        ".kskksk.",
        ".kskksk.",
        ".kssssk.",
        ".kkkkkk.",
        "........",
    ]),
    (0x353535, 0xC1424B, 0xDF6A72, 0x812B37, [
        "....kk..",
        "...kWk..",
        "..kWk...",
        ".kWWWWk.",
        "...kWk..",
        "..kWk...",
        ".kk.....",
        "........",
    ]),
    (0x353535, 0x3B9EDB, 0x7FD0F7, 0x225B8C, [
        "...kk...",
        "..kWWk..",
        "..kWsk..",
        ".kWssWk.",
        ".kWWWWk.",
        ".kWWWWk.",
        "..kkkk..",
        "........",
    ]),
    (0x353535, 0x9B54BE, 0xC98EE8, 0x5B2D7A, [
        "..kkkk..",
        "...kWk..",
        "...kWk..",
        "..kWWk..",
        ".kWWWWk.",
        ".kWWWWk.",
        ".kWWWWk.",
        "..kkkk..",
    ]),
]

# 20x20 emblem inspired by goo_controller_side.png (3 purple nodes + cyan links + 3 indicator LEDs)
LOGO = [
    "....................",
    "....................",
    "....................",
    ".ppppp......ppppp...",
    ".pvvPPp.TT.pvvPPp.g.",
    ".pvPPPpTeeTpvPPPpgGg",
    ".pPPPPp.TT.pPPPPp.g.",
    "..pppp..ee..pppp....",
    "...TT...ee...TT...p.",
    "....TT..ee..TT...pPp",
    ".....TTppppTT.....p.",
    ".....pvvvPPp........",
    ".....pvPPPPp......B.",
    ".....pPPPPpp.....bBb",
    "......ppppp.......B.",
    "....................",
    "....................",
    "....................",
    "....................",
    "....................",
]


def main():
    for name, rows in list(ICONS_A.items()) + list(ICONS_B.items()):
        assert len(rows) == 16 and all(len(r) == 16 for r in rows), f"Invalid icon dimensions: {name}"
    assert len(LOGO) == 20 and all(len(r) == 20 for r in LOGO)

    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    # NORMAL, ACTIVE, HOVER, DISABLED, DARK, INSET, WARN
    strip(img, 0, 0xD8D8D8, 0xEEEEEE, 0xA8A8A8, 0x5E5E5E, 0x353535)
    strip(img, 1, 0xB8DFA8, 0xDDF2D4, 0x84BC6E, 0x37703B, 0x234726)
    strip(img, 2, 0xEAEAEA, 0xFFFFFF, 0xBDBDBD, 0x4E8F46, 0x2E5B29)
    strip(img, 3, 0xB4B4B4, 0xC4C4C4, 0x9E9E9E, 0x7A7A7A, 0x5A5A5A)
    strip(img, 4, 0xB8B8B8, 0x9F9F9F, 0xD4D4D4, 0x6A6A6A, 0x464646)
    strip(img, 5, 0x8B8B8B, 0x555555, 0xCCCCCC, 0x373737, 0xFFFFFF)
    strip(img, 6, 0xEBC6C8, 0xF7E0E1, 0xCC8A8F, 0x812B37, 0x61202D)

    for bank, icons in enumerate((ICONS_A, ICONS_B)):
        for index, rows in enumerate(icons.values()):
            sprite(img, index * 16, 144 + bank * 16, rows, PALETTE)

    for index, (border, fill, hi, lo, rows) in enumerate(CHIPS):
        ox = index * 12
        for dy in range(10):
            for dx in range(10):
                if dx in (0, 9) and dy in (0, 9):
                    continue
                if dx in (0, 9) or dy in (0, 9):
                    color = border
                elif dx == 1 or dy == 1:
                    color = hi
                elif dx == 8 or dy == 8:
                    color = lo
                else:
                    color = fill
                img.putpixel((ox + dx, 176 + dy), rgba(color))
        sprite(img, ox + 1, 177, rows, {"k": 0x2E2B2B, "W": 0xFFFFFF, "s": 0xEEEEEE})

    # Connector: dark ring around a white tintable core.
    sprite(img, 64, 176, [
        "..kkkk..",
        ".kWWWWk.",
        "kWWWWWWk",
        "kWWWWWWk",
        "kWWWWWWk",
        "kWWWWWWk",
        ".kWWWWk.",
        "..kkkk..",
    ], {"k": 0x2E2B2B, "W": 0xFFFFFF})

    # PANEL, NODE, SELECTED, FAULT, HOVER, HUB, FRAME, WELL
    slice9_panel(img, 0 * 24, 192, 0xC6C6C6, 0x000000, 0x000000, 0xFFFFFF, 0x555555)
    slice9_panel(img, 1 * 24, 192, 0xD4D4D4, 0x2B2B2B, 0x2B2B2B, 0xFFFFFF, 0x6E6E6E)
    slice9_panel(img, 2 * 24, 192, 0xD4D4D4, 0x1F4322, 0x1F4322, 0x7AC25F, 0x37703B, 0x4E8F46)
    slice9_panel(img, 3 * 24, 192, 0xE2CBCB, 0x47151E, 0x47151E, 0xD4636B, 0x61202D, 0xC1424B)
    slice9_panel(img, 4 * 24, 192, 0xE2E2E2, 0x000000, 0x000000, 0xFFFFFF, 0x5E5E5E)
    slice9_panel(img, 5 * 24, 192, 0xFFFFFF, 0x2E2B2B, 0x2E2B2B, 0xFFFFFF, 0xB8B8B8)
    slice9_panel(img, 6 * 24, 192, 0xC6C6C6, 0x000000, 0x000000, 0xFFFFFF, 0x555555)
    slice9_well(img, 7 * 24, 192, 0x6A6A6A, 0x525252, 0x373737, 0xFFFFFF, 0x8B8B8B)

    # Logo: JDT recessed slot holding the Goo Controller three-node emblem.
    slice9_well(img, 0, 224, 0x263136, 0x374A4E, 0x373737, 0xFFFFFF, 0x8B8B8B)
    sprite(img, 2, 226, LOGO, PALETTE)
    img.save(OUT)


if __name__ == "__main__":
    main()
