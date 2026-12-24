import os
import struct
import zipfile
import zlib


def decode_png_rgba(data):
    assert data[:8] == b"\x89PNG\r\n\x1a\n"
    pos = 8
    idat = bytearray()
    w = h = col = 0
    while pos < len(data):
        ln, ct = struct.unpack(">I4s", data[pos:pos + 8])
        chunk = data[pos + 8:pos + 8 + ln]
        pos += 12 + ln
        if ct == b"IHDR":
            w, h, bd, col, comp, flt, inter = struct.unpack(">IIBBBBB", chunk)
            assert bd == 8 and col == 6 and inter == 0, f"Unexpected PNG format: bd={bd} col={col}"
        elif ct == b"IDAT":
            idat.extend(chunk)
    raw = zlib.decompress(bytes(idat))
    stride = w * 4
    rows = []
    idx = 0
    for _ in range(h):
        flt = raw[idx]
        idx += 1
        row = bytearray(raw[idx:idx + stride])
        idx += stride
        prev = rows[-1] if rows else bytearray(stride)
        for x in range(stride):
            a = row[x - 4] if x >= 4 else 0
            b = prev[x]
            c = prev[x - 4] if x >= 4 else 0
            if flt == 1:
                row[x] = (row[x] + a) & 255
            elif flt == 2:
                row[x] = (row[x] + b) & 255
            elif flt == 3:
                row[x] = (row[x] + ((a + b) >> 1)) & 255
            elif flt == 4:
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pr = a if (pa <= pb and pa <= pc) else (b if pb <= pc else c)
                row[x] = (row[x] + pr) & 255
        rows.append(row)
    return w, h, rows


def encode_png_rgba(w, h, rows):
    def chunk(ctype, payload):
        return (
            struct.pack(">I", len(payload))
            + ctype
            + payload
            + struct.pack(">I", zlib.crc32(ctype + payload) & 0xFFFFFFFF)
        )

    raw = bytearray()
    for row in rows:
        raw.append(0)
        raw.extend(row)
    ihdr = struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)
    return (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", ihdr)
        + chunk(b"IDAT", zlib.compress(bytes(raw), 9))
        + chunk(b"IEND", b"")
    )


def set_px(rows, tx, ty, px, py, rgba):
    o = (tx * 16 + px) * 4
    rows[ty * 16 + py][o:o + 4] = bytes(rgba)


def clear_tile(rows, tile_idx):
    tx, ty = tile_idx & 15, tile_idx >> 4
    for py in range(16):
        for px in range(16):
            set_px(rows, tx, ty, px, py, (0, 0, 0, 0))


# Classic Minecraft palette
RED_DARK = (132, 22, 22, 255)
RED_MID = (168, 28, 28, 255)
RED_LIGHT = (194, 38, 38, 255)
RED_HI = (208, 52, 52, 255)

WHITE_DARK = (198, 196, 188, 255)
WHITE_MID = (224, 222, 215, 255)
WHITE_LIGHT = (242, 240, 236, 255)
WHITE_HI = (252, 252, 250, 255)

WOOD_DARK = (92, 62, 32, 255)
WOOD_MID = (128, 89, 49, 255)
WOOD_LIGHT = (156, 112, 64, 255)
WOOD_HI = (176, 130, 78, 255)
OUTLINE = (54, 36, 18, 255)


def red_wool(x, y):
    h = (x * 7 + y * 13 + (x ^ y) * 5) & 7
    if h == 0:
        return RED_DARK
    if h in (1, 2, 3):
        return RED_MID
    if h in (4, 5, 6):
        return RED_LIGHT
    return RED_HI


def wood_grain(x, y):
    h = (x * 3 + y * 11) & 3
    if h == 0:
        return WOOD_DARK
    if h == 1:
        return WOOD_MID
    if h == 2:
        return WOOD_LIGHT
    return WOOD_HI


def draw_terrain_beds(rows):
    # Tile 134 (6, 8): Bed Foot Top (x=0 is foot edge, x=15 connects to head)
    tx, ty = 134 & 15, 134 >> 4
    clear_tile(rows, 134)
    for py in range(16):
        for px in range(16):
            if px == 0:
                c = WOOD_DARK if (py == 0 or py == 15) else WOOD_MID
            elif px == 1:
                c = WOOD_MID if (py == 0 or py == 15) else WOOD_LIGHT
            elif py == 0 or py == 15:
                c = RED_DARK
            elif py == 1 or py == 14:
                c = RED_MID
            else:
                c = red_wool(px, py)
            set_px(rows, tx, ty, px, py, c)

    # Tile 135 (7, 8): Bed Head Top (x=0 connects to foot, x=15 is head edge)
    tx, ty = 135 & 15, 135 >> 4
    clear_tile(rows, 135)
    for py in range(16):
        for px in range(16):
            if px == 15:
                c = WOOD_DARK if (py == 0 or py == 15) else WOOD_MID
            elif px == 14:
                c = WOOD_MID if (py == 0 or py == 15) else WOOD_LIGHT
            elif px <= 4:
                if py == 0 or py == 15:
                    c = RED_DARK
                elif py == 1 or py == 14:
                    c = RED_MID
                else:
                    c = red_wool(px + 16, py)
            elif px == 5:
                c = RED_DARK if (py == 0 or py == 15) else WHITE_DARK
            elif px == 6:
                c = WHITE_DARK if (py == 0 or py == 15) else WHITE_MID
            else:
                # Pillow area px in 7..13
                if py == 0 or py == 15:
                    c = WHITE_DARK
                elif px == 7 or px == 13 or py == 1 or py == 14:
                    c = WHITE_MID
                elif (px in (9, 10, 11) and py in (4, 5, 6, 7, 8, 9, 10, 11)):
                    c = WHITE_HI if ((px + py) & 1) == 0 else WHITE_LIGHT
                else:
                    c = WHITE_LIGHT
            set_px(rows, tx, ty, px, py, c)

    # Tile 149 (5, 9): Bed Foot End (py=7..15 visible, py=0..6 transparent)
    tx, ty = 149 & 15, 149 >> 4
    clear_tile(rows, 149)
    for py in range(7, 16):
        for px in range(16):
            if py <= 9:
                if px <= 1 or px >= 14:
                    c = WOOD_DARK if py == 7 else WOOD_MID
                else:
                    c = RED_MID if py == 7 else (RED_LIGHT if py == 8 else RED_DARK)
            elif py <= 12:
                if py == 10:
                    c = WOOD_LIGHT if (px > 1 and px < 14) else WOOD_MID
                elif py == 11:
                    c = wood_grain(px, py)
                else:
                    c = WOOD_DARK
            else:
                # Legs py=13..15
                if px <= 2 or px >= 13:
                    c = WOOD_DARK if (px in (0, 2, 13, 15) or py == 15) else WOOD_MID
                else:
                    c = (0, 0, 0, 0)
            set_px(rows, tx, ty, px, py, c)

    # Tile 150 (6, 9): Bed Foot Side (px=0 is foot end, px=15 toward head)
    tx, ty = 150 & 15, 150 >> 4
    clear_tile(rows, 150)
    for py in range(7, 16):
        for px in range(16):
            if py <= 9:
                if px <= 1:
                    c = WOOD_DARK if py == 7 else WOOD_MID
                else:
                    c = red_wool(px, py) if py < 9 else RED_DARK
            elif py <= 12:
                if py == 10:
                    c = WOOD_LIGHT
                elif py == 11:
                    c = wood_grain(px, py)
                else:
                    c = WOOD_DARK
            else:
                if px <= 2:
                    c = WOOD_DARK if (px in (0, 2) or py == 15) else WOOD_MID
                else:
                    c = (0, 0, 0, 0)
            set_px(rows, tx, ty, px, py, c)

    # Tile 151 (7, 9): Bed Head Side (px=0 toward foot, px=15 is head end)
    tx, ty = 151 & 15, 151 >> 4
    clear_tile(rows, 151)
    for py in range(7, 16):
        for px in range(16):
            if py <= 9:
                if px >= 14:
                    c = WOOD_DARK if py == 7 else WOOD_MID
                elif px <= 4:
                    c = red_wool(px + 16, py) if py < 9 else RED_DARK
                elif px == 5:
                    c = WHITE_DARK
                else:
                    c = WHITE_LIGHT if py == 7 else (WHITE_MID if py == 8 else WHITE_DARK)
            elif py <= 12:
                if py == 10:
                    c = WOOD_LIGHT
                elif py == 11:
                    c = wood_grain(px, py)
                else:
                    c = WOOD_DARK
            else:
                if px >= 13:
                    c = WOOD_DARK if (px in (13, 15) or py == 15) else WOOD_MID
                else:
                    c = (0, 0, 0, 0)
            set_px(rows, tx, ty, px, py, c)

    # Tile 152 (8, 9): Bed Head End (py=7..15 visible, py=0..6 transparent)
    tx, ty = 152 & 15, 152 >> 4
    clear_tile(rows, 152)
    for py in range(7, 16):
        for px in range(16):
            if py <= 12:
                if px == 0 or px == 15 or py == 7 or py == 12:
                    c = WOOD_DARK
                elif py == 8 or py == 9:
                    c = WOOD_LIGHT if (2 <= px <= 13) else WOOD_MID
                else:
                    c = wood_grain(px, py)
            else:
                if px <= 2 or px >= 13:
                    c = WOOD_DARK if (px in (0, 2, 13, 15) or py == 15) else WOOD_MID
                else:
                    c = (0, 0, 0, 0)
            set_px(rows, tx, ty, px, py, c)


def sample_cloth_shades(trows, color_idx):
    tile = 64 + (color_idx & 15)
    tx, ty = tile & 15, tile >> 4
    rs, gs, bs = 0, 0, 0
    cnt = 0
    for py in range(2, 14):
        for px in range(2, 14):
            o = (tx * 16 + px) * 4
            row = trows[ty * 16 + py]
            rs += row[o]
            gs += row[o + 1]
            bs += row[o + 2]
            cnt += 1
    r, g, b = rs // cnt, gs // cnt, bs // cnt
    light = (min(255, int(r * 1.08)), min(255, int(g * 1.08)), min(255, int(b * 1.08)), 255)
    mid = (max(0, int(r * 0.84)), max(0, int(g * 0.84)), max(0, int(b * 0.84)), 255)
    return light, mid


def draw_bed_item_icon_at(rows, tile_idx, blanket_light, blanket_mid):
    sprite = [
        "................",
        "................",
        "................",
        ".........oo.....",
        ".......ooWWoo...",
        "......oWWWWWWo..",
        ".....oWWRRRWWOo.",
        "....oRRRRRRWWOo.",
        "...oRRRRRRWWOo..",
        "..oRRRRRRWWoo...",
        ".oORRRRRRWOo....",
        ".oOORRRRWOOo....",
        ".oOOoOOoOOo.....",
        ".oOo.oo.oOo.....",
        "..o......o......",
        "................",
    ]
    palette = {
        ".": (0, 0, 0, 0),
        "o": OUTLINE,
        "O": WOOD_MID,
        "R": blanket_light,
        "W": WHITE_LIGHT,
    }
    tx, ty = tile_idx & 15, tile_idx >> 4
    clear_tile(rows, tile_idx)
    for py, line in enumerate(sprite):
        for px, ch in enumerate(line):
            c = palette[ch]
            if ch == "R" and ((px + py) & 1) == 0:
                c = blanket_mid
            elif ch == "W" and py >= 7:
                c = WHITE_MID
            elif ch == "O" and py >= 12:
                c = WOOD_DARK
            set_px(rows, tx, ty, px, py, c)


def draw_bed_item_icon(rows, trows):
    # Tile 45 (col 13, row 2): classic red bed icon (color 0)
    draw_bed_item_icon_at(rows, 45, RED_LIGHT, RED_MID)
    # Tiles 144..159 (row 9): all 16 Indev wool colors sampled directly from terrain.png tiles 64..79
    for color_idx in range(16):
        if color_idx == 0:
            light, mid = RED_LIGHT, RED_MID
        else:
            light, mid = sample_cloth_shades(trows, color_idx)
        draw_bed_item_icon_at(rows, 144 + color_idx, light, mid)


def main():
    os.makedirs("resources/gui", exist_ok=True)
    os.makedirs("workspace/minecraft/src/gui", exist_ok=True)
    os.makedirs("workspace/minecraft/bin/gui", exist_ok=True)

    with zipfile.ZipFile("workspace/jars/minecraft.jar", "r") as zf:
        terrain_raw = zf.read("terrain.png")
        items_raw = zf.read("gui/items.png")

    tw, th, trows = decode_png_rgba(terrain_raw)
    draw_terrain_beds(trows)
    terrain_out = encode_png_rgba(tw, th, trows)

    iw, ih, irows = decode_png_rgba(items_raw)
    draw_bed_item_icon(irows, trows)
    items_out = encode_png_rgba(iw, ih, irows)

    for dest in ("resources/terrain.png", "workspace/minecraft/src/terrain.png", "workspace/minecraft/bin/terrain.png"):
        with open(dest, "wb") as f:
            f.write(terrain_out)
    for dest in ("resources/gui/items.png", "workspace/minecraft/src/gui/items.png", "workspace/minecraft/bin/gui/items.png"):
        with open(dest, "wb") as f:
            f.write(items_out)

    print("Patched terrain.png and gui/items.png successfully!")


if __name__ == "__main__":
    main()
