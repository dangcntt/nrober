#!/usr/bin/env python3
"""Build 3 distinct 3-layer BT5 planet aura sets (IDs 315..323, x1..x4 + DataEffect):

- Earth  (gender=0): 315 (Back) / 318 (Front) / 321 (Ground Ring) - Thien Su Bach Kim
- Namek  (gender=1): 316 (Back) / 319 (Front) / 322 (Ground Ring) - Than Long Luc Bao
- Saiyan (gender=2): 317 (Back) / 320 (Front) / 323 (Ground Ring) - Huy Diet Tinh Van

Grid: 3x3 (9 frames) per sheet, logical cell 80x84 (x4 cell 320x336, sheet 960x1008).
Anchor: dx = -40, dy = -74 (y_feet = 296 in x4 cell; tall pointed flame crowns never clip).
Pure Python + Pillow (no numpy dependency).
"""

from __future__ import annotations

import math
import random
import shutil
import struct
from pathlib import Path
from typing import List, Tuple

from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parent.parent
SCRATCH = Path(r"C:\Users\MinhDang\.gemini\antigravity\brain\f23792e7-f48d-4615-ab8e-b940afa34f6b\scratch")
EFFDATA_DIR = ROOT / "data" / "effdata"
EFFECT_DESTS = [ROOT / "data" / "effect"] + ([ROOT / "New" / "data" / "effect"] if (ROOT / "New").exists() else [])

GRID = 3
FRAMES = 9
LOG_W = 80
LOG_H = 84
CELL_W = LOG_W * 4  # 320
CELL_H = LOG_H * 4  # 336
SHEET_DIMS = {
    "x4": (LOG_W * 4 * GRID, LOG_H * 4 * GRID),  # 960x1008
    "x3": (LOG_W * 3 * GRID, LOG_H * 3 * GRID),  # 720x756
    "x2": (LOG_W * 2 * GRID, LOG_H * 2 * GRID),  # 480x504
    "x1": (LOG_W * 1 * GRID, LOG_H * 1 * GRID),  # 240x252
}
FEET_Y = 296  # Logical dy = -74 -> char feet sit at y = 74 * 4 = 296 in x4 cell
CENTER_X = CELL_W // 2  # 160
DX_LOGICAL = -40
DY_LOGICAL = -74
TOP_SAFE_MIN = 16  # Guarantee >= 16px empty margin above flame crown in every x4 frame

PLANETS = [
    {
        "key": "td",
        "name": "Thien Su Bach Kim (Earth BT5)",
        "raw": SCRATCH / "bt5_raw_td.png",
        "back_id": 315,
        "front_id": 318,
        "ring_id": 321,
        "seed": 31501,
        "primary": (255, 224, 128),
        "secondary": (255, 250, 228),
        "accent": (150, 220, 255),
        "ring_style": "angel",
    },
    {
        "key": "nm",
        "name": "Than Long Luc Bao (Namek BT5)",
        "raw": SCRATCH / "bt5_raw_nm.png",
        "back_id": 316,
        "front_id": 319,
        "ring_id": 322,
        "seed": 31602,
        "primary": (46, 240, 150),
        "secondary": (200, 255, 210),
        "accent": (255, 232, 110),
        "ring_style": "dragon",
    },
    {
        "key": "xd",
        "name": "Huy Diet Tinh Van (Saiyan BT5)",
        "raw": SCRATCH / "bt5_raw_xd.png",
        "back_id": 317,
        "front_id": 320,
        "ring_id": 323,
        "seed": 31703,
        "primary": (182, 70, 255),
        "secondary": (245, 226, 255),
        "accent": (255, 86, 175),
        "ring_style": "hakai",
    },
]


def premul_resize(img: Image.Image, new_size: Tuple[int, int]) -> Image.Image:
    nw, nh = new_size
    if nw <= 0 or nh <= 0:
        return img
    return img.convert("RGBa").resize((nw, nh), Image.Resampling.LANCZOS).convert("RGBA")


def black_key_aura(raw: Image.Image) -> Image.Image:
    """Convert black-background VFX painting into clean premultiplied-ready RGBA aura."""
    im = raw.convert("RGBA")
    w, h = im.size
    out = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    src = im.load()
    dst = out.load()

    for y in range(h):
        for x in range(w):
            r, g, b, _ = src[x, y]
            mx = max(r, g, b)
            lum = 0.299 * r + 0.587 * g + 0.114 * b
            strength = max(mx, lum)
            if strength <= 18:
                continue
            # Smooth ramp removes dark box edges while keeping bright anime flames crisp
            t = min(1.0, (strength - 18.0) / 170.0)
            alpha_f = t ** 0.78
            # Mild edge boost so flames stay vibrant over bright game maps
            boost = min(1.0 / max(alpha_f, 0.35), 1.65)
            nr = min(255, int(round(r * boost)))
            ng = min(255, int(round(g * boost)))
            nb = min(255, int(round(b * boost)))
            na = min(255, int(round(alpha_f * 255.0)))
            dst[x, y] = (nr, ng, nb, na)

    # Trim empty padding cleanly so we place the flame arch precisely around feet
    bb = out.getbbox()
    if bb is None:
        raise RuntimeError("Black-keyed aura image is empty!")
    return out.crop(bb)


def build_base_back_cell(keyed_crop: Image.Image, palette: dict) -> Image.Image:
    """Fit trimmed aura arch into 320x336 cell with >= 22px top headroom and feet centered."""
    cw, ch = keyed_crop.size
    max_w = CELL_W - 44  # 276px max width (generous side padding)
    max_h = 286  # y = 26..312 (top headroom 26px, wraps cleanly below feet at 296)
    scale = min(max_w / cw, max_h / ch)
    nw = max(1, int(round(cw * scale)))
    nh = max(1, int(round(ch * scale)))
    fitted = premul_resize(keyed_crop, (nw, nh))

    cell = Image.new("RGBA", (CELL_W, CELL_H), (0, 0, 0, 0))
    px = (CELL_W - nw) // 2
    bottom_target = 312
    py = max(TOP_SAFE_MIN + 6, bottom_target - nh)
    if py + nh > CELL_H - 4:
        py = CELL_H - 4 - nh
    cell.alpha_composite(fitted, (px, py))

    # Subtle bottom-center feet fade so ground ring reads cleanly underneath
    p = cell.load()
    for y in range(304, CELL_H):
        fade = max(0.0, 1.0 - (y - 304) / 20.0)
        for x in range(CELL_W):
            r, g, b, a = p[x, y]
            if a > 0:
                na = int(round(a * fade))
                p[x, y] = (r, g, b, na) if na > 0 else (0, 0, 0, 0)

    # Guarantee faint outer glow silhouette stays bright on both dark & bright sky maps
    glow = cell.filter(ImageFilter.GaussianBlur(radius=3.5))
    gp = glow.load()
    pr, pg, pb = palette["primary"]
    for y in range(TOP_SAFE_MIN, CELL_H - 4):
        for x in range(4, CELL_W - 4):
            gr, gg, gb, ga = gp[x, y]
            if ga > 0:
                gp[x, y] = (int(gr * 0.65 + pr * 0.35), int(gg * 0.65 + pg * 0.35), int(gb * 0.65 + pb * 0.35), min(140, int(ga * 0.55)))
    combined = Image.new("RGBA", (CELL_W, CELL_H), (0, 0, 0, 0))
    combined.alpha_composite(glow)
    combined.alpha_composite(cell)

    # Enforce strict outer margin + TOP_SAFE_MIN
    bb = combined.getbbox()
    if bb and bb[1] < TOP_SAFE_MIN:
        shift = TOP_SAFE_MIN - bb[1]
        shifted = Image.new("RGBA", (CELL_W, CELL_H), (0, 0, 0, 0))
        shifted.alpha_composite(combined.crop((0, 0, CELL_W, CELL_H - shift)), (0, shift))
        combined = shifted
    return combined


def generate_back_sheet(palette: dict) -> Image.Image:
    raw = Image.open(palette["raw"])
    keyed = black_key_aura(raw)
    base = build_base_back_cell(keyed, palette)
    base_bb = base.getbbox()
    if base_bb is None:
        raise RuntimeError(f"Empty base back cell for {palette['key']}")

    rng = random.Random(palette["seed"])
    # Create persistent upward-rising motes seeded per planet
    motes = []
    for _ in range(18):
        side = -1 if rng.random() < 0.5 else 1
        mx = CENTER_X + side * rng.uniform(54, 118)
        my0 = rng.uniform(80, 290)
        mr = rng.uniform(2.5, 5.5)
        speed = rng.uniform(26, 62)
        motes.append((mx, my0, mr, speed, rng.random()))

    sheet = Image.new("RGBA", SHEET_DIMS["x4"], (0, 0, 0, 0))
    pr, pg, pb = palette["primary"]
    sr, sg, sb = palette["secondary"]
    ar, ag, ab = palette["accent"]

    for i in range(FRAMES):
        r, c = divmod(i, GRID)
        theta = 2.0 * math.pi * i / FRAMES
        sx = 1.0 + 0.032 * math.sin(theta)
        sy = 1.0 + 0.042 * math.cos(theta - 0.4)
        flip = (i % 2 == 1)
        src = base.transpose(Image.Transpose.FLIP_LEFT_RIGHT) if flip else base
        src_crop = src.crop(src.getbbox())
        sw, sh = src_crop.size
        nw = min(CELL_W - 6, max(1, int(round(sw * sx))))
        nh = min(CELL_H - TOP_SAFE_MIN - 4, max(1, int(round(sh * sy))))
        scaled = premul_resize(src_crop, (nw, nh))

        frame = Image.new("RGBA", (CELL_W, CELL_H), (0, 0, 0, 0))
        dx_wave = int(round(2.5 * math.sin(theta * 2.0)))
        px = max(2, min(CELL_W - 2 - nw, (CELL_W - nw) // 2 + dx_wave))
        py = max(TOP_SAFE_MIN, min(CELL_H - 4 - nh, 312 - nh - int(round(3.0 * (0.5 + 0.5 * math.sin(theta))))))
        frame.alpha_composite(scaled, (px, py))

        # Slight pulsing brightness (clean, subtle energy breathing)
        pulse = 0.94 + 0.09 * (0.5 + 0.5 * math.sin(theta * 2.0))
        if abs(pulse - 1.0) > 0.01:
            fp = frame.load()
            for y in range(TOP_SAFE_MIN, CELL_H):
                for x in range(CELL_W):
                    cr, cg, cb, ca = fp[x, y]
                    if ca > 0:
                        fp[x, y] = (
                            min(255, int(round(cr * pulse))),
                            min(255, int(round(cg * pulse))),
                            min(255, int(round(cb * pulse))),
                            ca,
                        )

        # Floating planet-colored energy motes rising smoothly in a loop
        mote_layer = Image.new("RGBA", (CELL_W, CELL_H), (0, 0, 0, 0))
        md = ImageDraw.Draw(mote_layer)
        for mx, my0, mr, speed, phase in motes:
            prog = (i / FRAMES + phase) % 1.0
            yy = my0 - prog * speed
            if yy < TOP_SAFE_MIN + 8 or yy > CELL_H - 12:
                continue
            xx = mx + math.sin(theta + phase * 6.28) * 6.0
            alpha = int(round(220 * math.sin(prog * math.pi)))
            if alpha <= 10:
                continue
            col = (sr, sg, sb, alpha) if phase < 0.4 else ((ar, ag, ab, alpha) if phase > 0.72 else (pr, pg, pb, alpha))
            md.ellipse((xx - mr * 1.8, yy - mr * 1.8, xx + mr * 1.8, yy + mr * 1.8), fill=(col[0], col[1], col[2], alpha // 3))
            md.ellipse((xx - mr, yy - mr, xx + mr, yy + mr), fill=col)
            md.ellipse((xx - mr * 0.45, yy - mr * 0.45, xx + mr * 0.45, yy + mr * 0.45), fill=(255, 255, 255, alpha))
        frame.alpha_composite(mote_layer)

        # Strict outer border clear
        clear_border(frame, 1, TOP_SAFE_MIN)
        sheet.alpha_composite(frame, (c * CELL_W, r * CELL_H))

    return sheet


def draw_bolt(draw: ImageDraw.ImageDraw, x0: float, y0: float, x1: float, y1: float, rng: random.Random, color: Tuple[int, int, int, int], width_outer: int, width_core: int):
    segs = rng.randint(4, 6)
    pts = [(x0, y0)]
    for s in range(1, segs):
        t = s / float(segs)
        jx = rng.uniform(-11, 11)
        jy = rng.uniform(-5, 5)
        pts.append((x0 + (x1 - x0) * t + jx, y0 + (y1 - y0) * t + jy))
    pts.append((x1, y1))
    draw.line(pts, fill=(color[0], color[1], color[2], int(color[3] * 0.42)), width=width_outer, joint="curve")
    draw.line(pts, fill=color, width=max(2, width_core), joint="curve")
    draw.line(pts, fill=(255, 255, 255, min(255, int(color[3] * 0.95))), width=max(1, width_core // 2), joint="curve")


def generate_front_sheet(palette: dict) -> Image.Image:
    """9-frame crackling front lightning & star sparks orbiting the character without blocking face."""
    sheet = Image.new("RGBA", SHEET_DIMS["x4"], (0, 0, 0, 0))
    pr, pg, pb = palette["primary"]
    sr, sg, sb = palette["secondary"]
    ar, ag, ab = palette["accent"]

    for i in range(FRAMES):
        r, c = divmod(i, GRID)
        rng = random.Random(palette["seed"] + 1000 + i * 73)
        glow_layer = Image.new("RGBA", (CELL_W, CELL_H), (0, 0, 0, 0))
        gd = ImageDraw.Draw(glow_layer)
        crisp_layer = Image.new("RGBA", (CELL_W, CELL_H), (0, 0, 0, 0))
        cd = ImageDraw.Draw(crisp_layer)

        # 5 crackling lightning arcs distributed along left/right flanks & lower body
        bolt_count = 5 + (i % 2)
        for b in range(bolt_count):
            side = -1 if (b % 2 == 0) else 1
            x0 = CENTER_X + side * rng.uniform(34, 88)
            y0 = rng.uniform(96, 265)
            dx = side * rng.uniform(-18, 22)
            dy = rng.uniform(28, 72) * (1 if rng.random() < 0.7 else -1)
            x1 = max(24, min(CELL_W - 24, x0 + dx))
            y1 = max(68, min(FEET_Y + 6, y0 + dy))
            col = (ar, ag, ab, 235) if b == 0 else ((sr, sg, sb, 235) if b % 3 == 1 else (pr, pg, pb, 240))
            draw_bolt(gd, x0, y0, x1, y1, rng, col, 9, 4)
            draw_bolt(cd, x0, y0, x1, y1, rng, col, 5, 2)

        # Sharp 4-point energy glints around shoulders & torso edge
        for _ in range(8):
            side = -1 if rng.random() < 0.5 else 1
            sx = CENTER_X + side * rng.uniform(46, 114)
            sy = rng.uniform(86, 280)
            sz = rng.uniform(5, 11)
            col = (sr, sg, sb, 245) if rng.random() < 0.55 else (ar, ag, ab, 235)
            cd.polygon([(sx, sy - sz), (sx + sz * 0.25, sy - sz * 0.25), (sx + sz, sy), (sx + sz * 0.25, sy + sz * 0.25),
                        (sx, sy + sz), (sx - sz * 0.25, sy + sz * 0.25), (sx - sz, sy), (sx - sz * 0.25, sy - sz * 0.25)],
                       fill=col)
            cd.ellipse((sx - 2, sy - 2, sx + 2, sy + 2), fill=(255, 255, 255, 255))

        glow_layer = glow_layer.filter(ImageFilter.GaussianBlur(radius=2.6))
        frame = Image.new("RGBA", (CELL_W, CELL_H), (0, 0, 0, 0))
        frame.alpha_composite(glow_layer)
        frame.alpha_composite(crisp_layer)
        clear_border(frame, 1, 1)
        sheet.alpha_composite(frame, (c * CELL_W, r * CELL_H))

    return sheet


def generate_ring_sheet(palette: dict) -> Image.Image:
    """9-frame rotating 2D perspective ground magic circle (ellipse centered at FEET_Y)."""
    # Render top-down circular sigil at high resolution then squash to perspective ellipse
    D = 264
    rad = D // 2
    sigil_base = Image.new("RGBA", (D, D), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sigil_base)
    pr, pg, pb = palette["primary"]
    sr, sg, sb = palette["secondary"]
    ar, ag, ab = palette["accent"]
    style = palette["ring_style"]

    # Outer dark backing ring for contrast against bright grass/ground
    sd.ellipse((6, 6, D - 6, D - 6), outline=(10, 12, 18, 175), width=14)
    sd.ellipse((12, 12, D - 12, D - 12), fill=(pr // 5, pg // 5, pb // 5, 72))

    # Double luminous perimeter rings
    sd.ellipse((10, 10, D - 10, D - 10), outline=(pr, pg, pb, 245), width=6)
    sd.ellipse((24, 24, D - 24, D - 24), outline=(sr, sg, sb, 225), width=3)
    sd.ellipse((44, 44, D - 44, D - 44), outline=(ar, ag, ab, 210), width=3)
    sd.ellipse((86, 86, D - 86, D - 86), outline=(sr, sg, sb, 210), width=3)

    if style == "angel":
        # 8-point celestial star + cardinal rays
        for k in range(8):
            ang = math.radians(k * 45)
            ang2 = math.radians(k * 45 + 135)
            x1, y1 = rad + math.cos(ang) * 106, rad + math.sin(ang) * 106
            x2, y2 = rad + math.cos(ang2) * 106, rad + math.sin(ang2) * 106
            sd.line([(x1, y1), (x2, y2)], fill=(sr, sg, sb, 225), width=3)
            # Outer diamond nodes
            nx, ny = rad + math.cos(ang) * 114, rad + math.sin(ang) * 114
            sd.ellipse((nx - 5, ny - 5, nx + 5, ny + 5), fill=(255, 255, 255, 255))
        for k in range(16):
            ang = math.radians(k * 22.5)
            ox, oy = rad + math.cos(ang) * 90, rad + math.sin(ang) * 90
            ix, iy = rad + math.cos(ang) * 108, rad + math.sin(ang) * 108
            sd.line([(ox, oy), (ix, iy)], fill=(ar, ag, ab, 200), width=2)
    elif style == "dragon":
        # Namekian dragon rune ring: 7 glowing dragon spheres + interlocking triangle sigil
        for k in range(7):
            ang = math.radians(k * (360.0 / 7.0))
            nx, ny = rad + math.cos(ang) * 98, rad + math.sin(ang) * 98
            sd.ellipse((nx - 9, ny - 9, nx + 9, ny + 9), fill=(ar, ag, ab, 240), outline=(sr, sg, sb, 255), width=2)
            sd.ellipse((nx - 3, ny - 3, nx + 3, ny + 3), fill=(255, 255, 255, 245))
        for offset in (0, 60):
            pts = [(rad + math.cos(math.radians(offset + k * 120)) * 86,
                    rad + math.sin(math.radians(offset + k * 120)) * 86) for k in range(3)]
            sd.polygon(pts, outline=(pr, pg, pb, 240), width=4)
        for k in range(14):
            ang = math.radians(k * (360.0 / 14.0))
            sd.line([(rad + math.cos(ang) * 108, rad + math.sin(ang) * 108),
                     (rad + math.cos(ang) * 120, rad + math.sin(ang) * 120)], fill=(sr, sg, sb, 230), width=3)
    else:
        # Hakai 6-point destruction crest + fierce outer ticks
        for offset in (0, 30):
            pts = [(rad + math.cos(math.radians(offset + k * 60)) * 88,
                    rad + math.sin(math.radians(offset + k * 60)) * 88) for k in range(6)]
            sd.polygon(pts, outline=(pr, pg, pb, 235) if offset == 0 else (ar, ag, ab, 220), width=4)
        for k in range(6):
            ang = math.radians(k * 60)
            sd.line([(rad + math.cos(ang) * 44, rad + math.sin(ang) * 44),
                     (rad + math.cos(ang) * 122, rad + math.sin(ang) * 122)], fill=(sr, sg, sb, 235), width=4)
            nx, ny = rad + math.cos(ang) * 112, rad + math.sin(ang) * 112
            sd.ellipse((nx - 6, ny - 6, nx + 6, ny + 6), fill=(ar, ag, ab, 255))
        for k in range(18):
            ang = math.radians(k * 20)
            sd.line([(rad + math.cos(ang) * 102, rad + math.sin(ang) * 102),
                     (rad + math.cos(ang) * 118, rad + math.sin(ang) * 118)], fill=(pr, pg, pb, 200), width=2)

    glow = sigil_base.filter(ImageFilter.GaussianBlur(radius=3.0))
    sigil = Image.new("RGBA", (D, D), (0, 0, 0, 0))
    sigil.alpha_composite(glow)
    sigil.alpha_composite(sigil_base)

    # Squash into 256x54 perspective ellipse, rotating 40 deg per frame (exact 360 loop!)
    rw, rh = 256, 54
    sheet = Image.new("RGBA", SHEET_DIMS["x4"], (0, 0, 0, 0))
    for i in range(FRAMES):
        r, c = divmod(i, GRID)
        rot = sigil.rotate(i * (360.0 / FRAMES), resample=Image.Resampling.BICUBIC)
        flat = premul_resize(rot, (rw, rh))
        frame = Image.new("RGBA", (CELL_W, CELL_H), (0, 0, 0, 0))
        frame.alpha_composite(flat, (CENTER_X - rw // 2, FEET_Y - rh // 2))
        clear_border(frame, 1, 1)
        sheet.alpha_composite(frame, (c * CELL_W, r * CELL_H))

    return sheet


def clear_border(img: Image.Image, margin: int, top_min: int) -> None:
    w, h = img.size
    p = img.load()
    for y in range(h):
        for x in range(w):
            if y < top_min or y >= h - margin or x < margin or x >= w - margin:
                p[x, y] = (0, 0, 0, 0)


def write_data_effect(eff_id: int) -> Path:
    """Write standard NRO b62=0 DataEffect binary (9 imgInfo 80x84, dx=-40, dy=-74)."""
    out = bytearray()
    out.append(FRAMES)  # numImgInfo = 9
    for i in range(FRAMES):
        r, c = divmod(i, GRID)
        x0 = c * LOG_W
        y0 = r * LOG_H
        out.extend(bytes([i, x0, y0, LOG_W, LOG_H]))

    out.extend(struct.pack(">h", FRAMES))  # numFrames = 9
    for j in range(FRAMES):
        out.append(1)  # 1 sprite part per frame
        out.extend(struct.pack(">hhb", DX_LOGICAL, DY_LOGICAL, j))

    # arrFrame: 18 entries holding each frame 2 ticks for smooth ~15fps at 60fps loop
    seq = []
    for j in range(FRAMES):
        seq.extend([j, j])
    out.extend(struct.pack(">h", len(seq)))
    for v in seq:
        out.extend(struct.pack(">h", v))

    EFFDATA_DIR.mkdir(parents=True, exist_ok=True)
    path = EFFDATA_DIR / f"DataEffect_{eff_id}"
    path.write_bytes(bytes(out))
    return path


def save_sheet_all_zooms(eff_id: int, x4_sheet: Image.Image, is_back: bool) -> None:
    # Strict assertions: 9/9 non-empty cells, >= 1px transparent border, top_y >= TOP_SAFE_MIN for back flames
    for i in range(FRAMES):
        r, c = divmod(i, GRID)
        cell = x4_sheet.crop((c * CELL_W, r * CELL_H, (c + 1) * CELL_W, (r + 1) * CELL_H))
        bb = cell.getbbox()
        if bb is None:
            raise RuntimeError(f"Empty frame in ImgEffect_{eff_id} cell ({r},{c})")
        if bb[0] < 1 or bb[1] < 1 or bb[2] > CELL_W - 1 or bb[3] > CELL_H - 1:
            raise RuntimeError(f"Border leak in ImgEffect_{eff_id} cell ({r},{c}): {bb}")
        if is_back and bb[1] < TOP_SAFE_MIN:
            raise RuntimeError(f"Top crown too close/clipped in ImgEffect_{eff_id} cell ({r},{c}): top_y={bb[1]}")

    primary = EFFECT_DESTS[0]
    mirrors = EFFECT_DESTS[1:]
    for zoom, dims in SHEET_DIMS.items():
        (primary / zoom).mkdir(parents=True, exist_ok=True)
        out_im = x4_sheet if zoom == "x4" else premul_resize(x4_sheet, dims)
        out_file = primary / zoom / f"ImgEffect_{eff_id}.png"
        out_im.save(out_file, format="PNG", optimize=True)
        with Image.open(out_file) as v:
            v.load()
            if v.size != dims:
                raise RuntimeError(f"Size mismatch {out_file}: {v.size} != {dims}")
        for m in mirrors:
            (m / zoom).mkdir(parents=True, exist_ok=True)
            shutil.copy2(out_file, m / zoom / f"ImgEffect_{eff_id}.png")


def main() -> int:
    for p in PLANETS:
        if not p["raw"].exists():
            raise FileNotFoundError(f"Missing raw artwork: {p['raw']}")

    for p in PLANETS:
        print(f"Building {p['name']}...")
        back_sheet = generate_back_sheet(p)
        front_sheet = generate_front_sheet(p)
        ring_sheet = generate_ring_sheet(p)

        save_sheet_all_zooms(p["back_id"], back_sheet, is_back=True)
        save_sheet_all_zooms(p["front_id"], front_sheet, is_back=False)
        save_sheet_all_zooms(p["ring_id"], ring_sheet, is_back=False)

        for eid in (p["back_id"], p["front_id"], p["ring_id"]):
            dp = write_data_effect(eid)
            print(f"  -> #{eid}: x1..x4 OK, {dp.name} ({dp.stat().st_size} B)")

    print("DONE: Built all 3 BT5 planet aura sets (IDs 315..323, 36 PNGs + 9 DataEffect files).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
