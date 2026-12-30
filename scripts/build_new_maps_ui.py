# -*- coding: utf-8 -*-
"""Generate 32 brand-new Dragon Ball anime cel-shaded scenic props for the 14 new maps:
  - Thap Vo Tan (6): 167, 169, 170, 171, 172, 173
  - Bang Chien (3): 186, 187, 188
  - Vu Tru 6 & Ma Gioi (3): 193, 197, 200
  - Dia Nguc & Ma Vuong (2): 195, 196

Pipeline:
  1. Render each prop at 2x supersampled x4 resolution (8x x1) using layered
     cel-shading, crisp dark anime ink outlines, specular highlights, and subtle
     inner/outer Ki glow.
  2. Downscale cleanly with Lanczos to x4, x3, x2, x1 PNGs (pure alpha, zero
     white halo, zero border-pixel clipping).
  3. Export to BOTH:
       - data/item_bg_temp/x{1..4}/<image_id>.png
       - New/data/item_bg_temp/x{1..4}/<image_id>.png
     (and optionally mirror showcase copies to data/icon/x{1..4}/<icon_id>.png
     if --mirror-icon-base is specified).
  4. Build idempotent scripts/update_new_maps_ui.sql (UTF-8 no BOM, LF, no USE)
     upserting bg_item_template rows matching exact server schema.
  5. Compute exact ground-aligned coordinates from each map's real tile_map_data
     and write binary item_bg_map_data/{mapId} to BOTH data/map/ and New/data/map/.
  6. Render showcase preview PNG + interactive live studio HTML under --preview-dir.
"""
from __future__ import annotations

import argparse
import base64
import io
import json
import math
import pathlib
import random
import struct
from dataclasses import dataclass
from typing import Callable, Dict, List, Optional, Tuple

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = pathlib.Path(__file__).resolve().parents[1]
DATA_MAP = ROOT / "data" / "map"
NEW_MAP = ROOT / "New" / "data" / "map"
SQL_OUT = ROOT / "scripts" / "update_new_maps_ui.sql"

FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\segoeuib.ttf")
if not FONT_BOLD.exists():
    FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\arialbd.ttf")
FONT_REG = pathlib.Path(r"C:\Windows\Fonts\segoeui.ttf")
if not FONT_REG.exists():
    FONT_REG = FONT_BOLD

INK = (20, 14, 34, 255)
INK_WARM = (34, 16, 18, 255)
INK_COLD = (14, 24, 42, 255)

ALL_14_MAPS = [167, 169, 170, 171, 172, 173, 186, 187, 188, 193, 195, 196, 197, 200]


def lerp_c(c1: Tuple[int, ...], c2: Tuple[int, ...], t: float) -> Tuple[int, int, int, int]:
    t = max(0.0, min(1.0, t))
    a1 = c1[3] if len(c1) > 3 else 255
    a2 = c2[3] if len(c2) > 3 else 255
    return (
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
        int(a1 + (a2 - a1) * t),
    )


def add_glow(canvas: Image.Image, draw_fn: Callable[[ImageDraw.ImageDraw], None],
             radius: float = 10.0, strength: float = 0.75) -> None:
    glow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    draw_fn(gd)
    blurred = glow.filter(ImageFilter.GaussianBlur(radius))
    if strength != 1.0:
        arr = np.array(blurred, dtype=np.float32)
        arr[..., 3] = np.clip(arr[..., 3] * strength, 0, 255)
        blurred = Image.fromarray(arr.astype(np.uint8), "RGBA")
    canvas.alpha_composite(blurred)


def poly_cel(d: ImageDraw.ImageDraw, pts: List[Tuple[float, float]],
             base: Tuple[int, int, int, int], light: Tuple[int, int, int, int],
             shadow: Tuple[int, int, int, int], outline: Tuple[int, int, int, int] = INK,
             w: int = 5, light_dir: str = "left") -> None:
    d.polygon(pts, fill=base)
    xs = [p[0] for p in pts]
    ys = [p[1] for p in pts]
    mx = sum(xs) / len(xs)
    my = sum(ys) / len(ys)
    mask = Image.new("L", d._image.size, 0)
    ImageDraw.Draw(mask).polygon(pts, fill=255)
    shade = Image.new("RGBA", d._image.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(shade)
    if light_dir == "left":
        sd.rectangle((min(xs), min(ys), mx - (max(xs) - min(xs)) * 0.08, max(ys)), fill=light)
        sd.rectangle((mx + (max(xs) - min(xs)) * 0.14, min(ys), max(xs), max(ys)), fill=shadow)
    else:
        sd.rectangle((min(xs), min(ys), max(xs), my - (max(ys) - min(ys)) * 0.10), fill=light)
        sd.rectangle((min(xs), my + (max(ys) - min(ys)) * 0.16, max(xs), max(ys)), fill=shadow)
    d._image.paste(shade, (0, 0), mask)
    d.line(pts + [pts[0]], fill=outline, width=w, joint="curve")


def draw_star(d: ImageDraw.ImageDraw, cx: float, cy: float, r_out: float, r_in: float,
              pts_n: int = 5, fill=(255, 215, 70, 255), outline=INK, width: int = 2,
              angle_off: float = -math.pi / 2) -> None:
    pts = []
    for i in range(pts_n * 2):
        r = r_out if i % 2 == 0 else r_in
        ang = angle_off + i * math.pi / pts_n
        pts.append((cx + math.cos(ang) * r, cy + math.sin(ang) * r))
    d.polygon(pts, fill=fill, outline=outline)
    if width > 0:
        d.line(pts + [pts[0]], fill=outline, width=width, joint="curve")


def draw_flame(canvas: Image.Image, cx: float, base_y: float, w: float, h: float,
               outer_c, mid_c, core_c, glow_c, s: float = 1.0, seed: int = 0) -> None:
    rng = random.Random(seed)
    add_glow(canvas, lambda gd: gd.ellipse(
        (cx - w * 0.72, base_y - h * 0.95, cx + w * 0.72, base_y + h * 0.15),
        fill=(*glow_c[:3], 175)
    ), radius=18 * s, strength=0.85)
    d = ImageDraw.Draw(canvas)
    # Outer flame tongue
    outer_pts = [
        (cx - w * 0.42, base_y),
        (cx - w * 0.56, base_y - h * 0.30),
        (cx - w * 0.34, base_y - h * 0.62),
        (cx - w * 0.18 + rng.uniform(-3, 3) * s, base_y - h * 0.48),
        (cx, base_y - h * 1.02),
        (cx + w * 0.20, base_y - h * 0.56),
        (cx + w * 0.42, base_y - h * 0.66),
        (cx + w * 0.55, base_y - h * 0.28),
        (cx + w * 0.42, base_y),
    ]
    d.polygon(outer_pts, fill=outer_c)
    d.line(outer_pts + [outer_pts[0]], fill=INK, width=max(3, int(4 * s)), joint="curve")
    # Mid flame
    mid_pts = [
        (cx - w * 0.28, base_y - h * 0.04),
        (cx - w * 0.36, base_y - h * 0.30),
        (cx - w * 0.12, base_y - h * 0.58),
        (cx + w * 0.04, base_y - h * 0.80),
        (cx + w * 0.24, base_y - h * 0.44),
        (cx + w * 0.34, base_y - h * 0.26),
        (cx + w * 0.26, base_y - h * 0.04),
    ]
    d.polygon(mid_pts, fill=mid_c)
    # Core flame
    d.ellipse((cx - w * 0.16, base_y - h * 0.38, cx + w * 0.16, base_y - h * 0.04), fill=core_c)
    # Rising sparks
    for i in range(4):
        sx = cx + rng.uniform(-0.42, 0.42) * w
        sy = base_y - h * rng.uniform(0.65, 1.12)
        sr = rng.uniform(2.2, 4.2) * s
        d.ellipse((sx - sr, sy - sr, sx + sr, sy + sr), fill=core_c)


def new_super(wx1: int, hx1: int) -> Tuple[Image.Image, ImageDraw.ImageDraw, int, int]:
    """Create 8x x1 (2x supersampled x4) RGBA canvas for crisp anime linework."""
    W, H = wx1 * 8, hx1 * 8
    im = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    return im, ImageDraw.Draw(im), W, H


def draw_fluted_column_body(d: ImageDraw.ImageDraw, x0: float, y0: float, x1: float, y1: float,
                            base, light, shadow, outline=INK, lw=5, flutes=3) -> None:
    d.rectangle((x0, y0, x1, y1), fill=base)
    cw = x1 - x0
    d.rectangle((x0, y0, x0 + cw * 0.28, y1), fill=light)
    d.rectangle((x1 - cw * 0.30, y0, x1, y1), fill=shadow)
    for i in range(1, flutes + 1):
        fx = x0 + cw * (i / (flutes + 1))
        d.line((fx, y0 + 10, fx, y1 - 10), fill=lerp_c(shadow, outline, 0.45), width=max(2, lw - 2))
    d.rectangle((x0, y0, x1, y1), outline=outline, width=lw)


# =============================================================================
# THEME 1: THAP VO TAN (Celestial Arcane Jade / Gold / Storm / Void)
# =============================================================================

def render_tw_pillar(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Stepped pedestal base
    poly_cel(d, [(cx - 108, H - 18), (cx + 108, H - 18), (cx + 96, H - 56), (cx - 96, H - 56)],
             (102, 114, 138, 255), (146, 162, 192, 255), (60, 68, 88, 255), w=6)
    poly_cel(d, [(cx - 88, H - 56), (cx + 88, H - 56), (cx + 76, H - 96), (cx - 76, H - 96)],
             (126, 138, 166, 255), (176, 190, 218, 255), (76, 86, 110, 255), w=6)
    # Gold collar ring bottom
    poly_cel(d, [(cx - 78, H - 96), (cx + 78, H - 96), (cx + 74, H - 118), (cx - 74, H - 118)],
             (234, 184, 58, 255), (255, 232, 138, 255), (168, 116, 22, 255), w=5)
    # Main fluted shaft
    draw_fluted_column_body(d, cx - 64, 146, cx + 64, H - 118,
                            (138, 152, 182, 255), (198, 212, 236, 255), (78, 88, 118, 255), lw=6, flutes=3)
    # Glowing cyan rune glyphs down shaft
    add_glow(im, lambda gd: gd.rounded_rectangle((cx - 18, 200, cx + 18, H - 160), radius=10,
                                                 fill=(46, 232, 255, 160)), radius=14, strength=0.7)
    d = ImageDraw.Draw(im)
    for ry in (220, 310, 400, 490):
        pts = [(cx, ry - 26), (cx + 22, ry), (cx, ry + 26), (cx - 22, ry)]
        d.polygon(pts, fill=(84, 244, 255, 255), outline=(14, 96, 128, 255))
        d.line(pts + [pts[0]], fill=(14, 72, 102, 255), width=3)
        d.ellipse((cx - 7, ry - 7, cx + 7, ry + 7), fill=(224, 255, 255, 255))
    # Gold collar ring top + ornate capital
    poly_cel(d, [(cx - 82, 118), (cx + 82, 118), (cx + 72, 148), (cx - 72, 148)],
             (234, 184, 58, 255), (255, 234, 140, 255), (168, 116, 22, 255), w=5)
    poly_cel(d, [(cx - 102, 68), (cx + 102, 68), (cx + 84, 118), (cx - 84, 118)],
             (126, 140, 168, 255), (186, 200, 226, 255), (72, 82, 108, 255), w=6)
    # Top glowing crystal cap
    add_glow(im, lambda gd: gd.ellipse((cx - 36, 14, cx + 36, 86), fill=(64, 238, 255, 190)), radius=14)
    d = ImageDraw.Draw(im)
    poly_cel(d, [(cx, 16), (cx + 30, 48), (cx, 78), (cx - 30, 48)],
             (54, 212, 248, 255), (186, 252, 255, 255), (18, 118, 168, 255), w=5)
    return im


def render_tw_arch(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Shadowed archway backdrop glow
    add_glow(im, lambda gd: gd.rounded_rectangle((cx - 135, 160, cx + 135, H - 18), radius=120,
                                                 fill=(44, 218, 255, 110)), radius=24, strength=0.75)
    d = ImageDraw.Draw(im)
    # Left & right stout sanctuary pillars
    for side in (-1, 1):
        px = cx + side * 168
        poly_cel(d, [(px - 66, H - 16), (px + 66, H - 16), (px + 58, H - 62), (px - 58, H - 62)],
                 (102, 114, 140, 255), (156, 172, 200, 255), (58, 66, 88, 255), w=6)
        draw_fluted_column_body(d, px - 48, 196, px + 48, H - 62,
                                (144, 158, 186, 255), (206, 218, 240, 255), (82, 92, 120, 255), lw=6, flutes=2)
        d.rectangle((px - 56, 182, px + 56, 208), fill=(232, 182, 54, 255), outline=INK, width=5)
        d.rectangle((px - 56, H - 82, px + 56, H - 56), fill=(232, 182, 54, 255), outline=INK, width=5)
        # Pillar cyan rune dots
        for ry in (260, 340, 420):
            d.polygon([(px, ry - 18), (px + 14, ry), (px, ry + 18), (px - 14, ry)],
                      fill=(74, 240, 255, 255), outline=(14, 72, 102, 255), width=3)
    # Curved Dragon Ball sanctuary arch span
    poly_cel(d, [
        (cx - 246, 190), (cx - 216, 118), (cx - 120, 74), (cx, 56),
        (cx + 120, 74), (cx + 216, 118), (cx + 246, 190),
        (cx + 132, 190), (cx + 100, 146), (cx, 126), (cx - 100, 146), (cx - 132, 190)
    ], (148, 162, 190, 255), (212, 224, 246, 255), (84, 96, 124, 255), w=6, light_dir="top")
    # Golden dragon brow trim along top of arch
    d.line([(cx - 240, 184), (cx - 208, 120), (cx - 118, 78), (cx, 62),
            (cx + 118, 78), (cx + 208, 120), (cx + 240, 184)],
           fill=(242, 196, 68, 255), width=18, joint="curve")
    d.line([(cx - 240, 184), (cx - 208, 120), (cx - 118, 78), (cx, 62),
            (cx + 118, 78), (cx + 208, 120), (cx + 240, 184)],
           fill=INK, width=5, joint="curve")
    # Top golden crest + glowing orb
    poly_cel(d, [(cx - 72, 86), (cx - 42, 24), (cx, 48), (cx + 42, 24), (cx + 72, 86)],
             (238, 188, 56, 255), (255, 238, 152, 255), (168, 116, 22, 255), w=5, light_dir="top")
    add_glow(im, lambda gd: gd.ellipse((cx - 44, 62, cx + 44, 150), fill=(62, 240, 255, 220)), radius=18)
    d = ImageDraw.Draw(im)
    d.ellipse((cx - 30, 76, cx + 30, 136), fill=(72, 238, 255, 255), outline=INK, width=5)
    d.ellipse((cx - 16, 86, cx - 2, 102), fill=(230, 255, 255, 255))
    return im


def render_tw_banner(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Pedestal socket
    poly_cel(d, [(cx - 52, H - 16), (cx + 52, H - 16), (cx + 40, H - 56), (cx - 40, H - 56)],
             (102, 114, 140, 255), (156, 172, 200, 255), (60, 68, 90, 255), w=6)
    # Golden spear shaft
    d.rectangle((cx - 10, 54, cx + 10, H - 52), fill=(232, 182, 58, 255), outline=INK, width=5)
    # Spear finial
    poly_cel(d, [(cx, 12), (cx + 22, 54), (cx, 72), (cx - 22, 54)],
             (255, 222, 92, 255), (255, 248, 198, 255), (186, 126, 22, 255), w=5)
    # Crossbar
    d.rounded_rectangle((cx - 86, 98, cx + 86, 122), radius=10,
                        fill=(232, 182, 58, 255), outline=INK, width=5)
    d.ellipse((cx - 98, 96, cx - 72, 124), fill=(255, 226, 112, 255), outline=INK, width=4)
    d.ellipse((cx + 72, 96, cx + 98, 124), fill=(255, 226, 112, 255), outline=INK, width=4)
    # Waving royal indigo-teal pennant cloth
    cloth = [
        (cx - 72, 122), (cx + 72, 122), (cx + 78, 250), (cx + 66, 378),
        (cx, 446), (cx - 66, 378), (cx - 78, 250)
    ]
    poly_cel(d, cloth, (36, 72, 148, 255), (62, 124, 212, 255), (20, 42, 96, 255), w=6)
    # Gold border trim
    inner = [
        (cx - 56, 138), (cx + 56, 138), (cx + 62, 250), (cx + 52, 366),
        (cx, 420), (cx - 52, 366), (cx - 62, 250)
    ]
    d.line(inner + [inner[0]], fill=(248, 206, 80, 255), width=8, joint="curve")
    # Glowing emblem star
    add_glow(im, lambda gd: gd.ellipse((cx - 42, 210, cx + 42, 294), fill=(84, 240, 255, 190)), radius=14)
    d = ImageDraw.Draw(im)
    draw_star(d, cx, 252, 42, 19, pts_n=4, fill=(104, 244, 255, 255), outline=INK, width=4)
    d.ellipse((cx - 10, 242, cx + 10, 262), fill=(255, 248, 200, 255))
    # Bottom tassel
    d.polygon([(cx - 12, 444), (cx + 12, 444), (cx + 18, 488), (cx - 18, 488)],
              fill=(242, 188, 56, 255), outline=INK, width=4)
    return im


def render_tw_brazier(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Flame first behind front lip
    draw_flame(im, cx, 206, 138, 178,
               (32, 168, 248, 255), (104, 244, 255, 255), (235, 255, 255, 255),
               (44, 224, 255, 255), s=1.0, seed=11)
    d = ImageDraw.Draw(im)
    # Bowl
    poly_cel(d, [(cx - 98, 188), (cx + 98, 188), (cx + 70, 256), (cx - 70, 256)],
             (196, 148, 48, 255), (250, 212, 108, 255), (124, 84, 22, 255), w=6)
    d.rounded_rectangle((cx - 108, 174, cx + 108, 200), radius=10,
                        fill=(238, 192, 68, 255), outline=INK, width=5)
    # Glowing gem on bowl front
    d.ellipse((cx - 18, 206, cx + 18, 242), fill=(68, 238, 255, 255), outline=INK, width=4)
    d.ellipse((cx - 8, 212, cx + 2, 224), fill=(224, 255, 255, 255))
    # Pedestal stem
    poly_cel(d, [(cx - 46, 256), (cx + 46, 256), (cx + 36, 316), (cx - 36, 316)],
             (108, 118, 142, 255), (162, 176, 204, 255), (62, 70, 92, 255), w=6)
    # Stepped base
    poly_cel(d, [(cx - 78, H - 16), (cx + 78, H - 16), (cx + 62, 316), (cx - 62, 316)],
             (126, 138, 166, 255), (186, 200, 228, 255), (72, 82, 108, 255), w=6)
    d.rectangle((cx - 68, H - 28, cx + 68, H - 14), fill=(214, 166, 52, 255), outline=INK, width=4)
    return im


def render_tw_rune(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Floating jade aura halo
    add_glow(im, lambda gd: gd.ellipse((cx - 88, 70, cx + 88, 246), outline=(56, 252, 186, 200), width=14),
             radius=14, strength=0.85)
    d = ImageDraw.Draw(im)
    d.ellipse((cx - 82, 78, cx + 82, 242), outline=(92, 255, 200, 230), width=8)
    # Cracked obelisk base
    poly_cel(d, [(cx - 94, H - 16), (cx + 94, H - 16), (cx + 78, H - 72), (cx - 78, H - 72)],
             (86, 102, 118, 255), (132, 152, 174, 255), (50, 62, 76, 255), w=6)
    # Tapered stone body
    obelisk = [(cx, 32), (cx + 56, 104), (cx + 72, H - 72), (cx - 72, H - 72), (cx - 56, 104)]
    poly_cel(d, obelisk, (104, 122, 138, 255), (158, 178, 198, 255), (58, 70, 86, 255), w=6)
    # Glowing emerald rune etchings
    add_glow(im, lambda gd: (
        gd.line([(cx, 120), (cx, 320)], fill=(48, 255, 178, 220), width=12),
        gd.line([(cx - 32, 170), (cx + 32, 170)], fill=(48, 255, 178, 220), width=10),
        gd.polygon([(cx, 200), (cx + 34, 246), (cx, 292), (cx - 34, 246)], outline=(48, 255, 178, 220), width=10),
    ), radius=10, strength=0.85)
    d = ImageDraw.Draw(im)
    d.line([(cx, 120), (cx, 326)], fill=(156, 255, 220, 255), width=8)
    d.line([(cx - 32, 168), (cx + 32, 168)], fill=(156, 255, 220, 255), width=7)
    d.line([(cx, 200), (cx + 34, 246), (cx, 292), (cx - 34, 246), (cx, 200)],
           fill=(186, 255, 232, 255), width=7)
    # Side floating jade shards
    for sx, sy in ((cx - 98, 198), (cx + 96, 146)):
        poly_cel(d, [(sx, sy - 26), (sx + 18, sy), (sx, sy + 26), (sx - 18, sy)],
                 (56, 232, 172, 255), (186, 255, 232, 255), (20, 124, 92, 255), w=4)
    return im


def render_tw_wind_spire(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Stepped rock base
    poly_cel(d, [(cx - 104, H - 16), (cx + 104, H - 16), (cx + 82, H - 96), (cx - 82, H - 96)],
             (88, 118, 132, 255), (138, 176, 196, 255), (48, 68, 82, 255), w=6)
    # Tapered spiral stone spire
    spire = [(cx, 24), (cx + 42, 180), (cx + 76, H - 96), (cx - 76, H - 96), (cx - 42, 180)]
    poly_cel(d, spire, (118, 152, 168, 255), (182, 218, 232, 255), (62, 86, 102, 255), w=6)
    # Diagonal turquoise wind-carved bands
    for ry, rw in ((190, 46), (290, 62), (390, 76), (485, 86)):
        d.line([(cx - rw, ry + 18), (cx + rw, ry - 18)], fill=(54, 238, 224, 255), width=14)
        d.line([(cx - rw, ry + 18), (cx + rw, ry - 18)], fill=INK, width=4)
    # Swirling wind cyclone rings around spire
    add_glow(im, lambda gd: (
        gd.arc((cx - 128, 128, cx + 128, 236), 160, 380, fill=(92, 252, 242, 210), width=16),
        gd.arc((cx - 144, 266, cx + 144, 384), 170, 370, fill=(92, 252, 242, 190), width=16),
    ), radius=10, strength=0.8)
    d = ImageDraw.Draw(im)
    d.arc((cx - 122, 134, cx + 122, 226), 150, 375, fill=(176, 255, 250, 245), width=10)
    d.arc((cx - 138, 276, cx + 138, 372), 165, 375, fill=(138, 252, 244, 235), width=10)
    d.arc((cx - 102, 412, cx + 102, 492), 160, 360, fill=(186, 255, 252, 215), width=8)
    # Top glowing turquoise orb
    add_glow(im, lambda gd: gd.ellipse((cx - 40, 12, cx + 40, 92), fill=(80, 255, 240, 220)), radius=14)
    d = ImageDraw.Draw(im)
    d.ellipse((cx - 24, 24, cx + 24, 72), fill=(154, 255, 248, 255), outline=INK, width=4)
    return im


def render_tw_dark_totem(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Jagged obsidian base
    poly_cel(d, [(cx - 98, H - 16), (cx + 98, H - 16), (cx + 80, H - 82), (cx - 80, H - 82)],
             (54, 42, 74, 255), (92, 72, 122, 255), (28, 20, 42, 255), w=6)
    # Main jagged monolith
    body = [(cx - 14, 48), (cx + 52, 108), (cx + 68, 280), (cx + 58, H - 82),
            (cx - 58, H - 82), (cx - 72, 290), (cx - 54, 118)]
    poly_cel(d, body, (62, 48, 86, 255), (108, 84, 146, 255), (32, 22, 48, 255), w=6)
    # Floating violet shard above apex
    add_glow(im, lambda gd: gd.polygon([(cx, 12), (cx + 28, 52), (cx, 92), (cx - 28, 52)],
                                       fill=(218, 72, 255, 220)), radius=14)
    d = ImageDraw.Draw(im)
    poly_cel(d, [(cx, 16), (cx + 24, 52), (cx, 84), (cx - 24, 52)],
             (212, 72, 255, 255), (255, 194, 255, 255), (118, 24, 162, 255), w=5)
    # Glowing eye sigil in chest
    add_glow(im, lambda gd: gd.ellipse((cx - 46, 178, cx + 46, 252), fill=(224, 64, 255, 210)), radius=14)
    d = ImageDraw.Draw(im)
    eye = [(cx - 46, 216), (cx, 180), (cx + 46, 216), (cx, 252)]
    d.polygon(eye, fill=(242, 104, 255, 255), outline=INK, width=5)
    d.ellipse((cx - 16, 198, cx + 16, 234), fill=(32, 12, 48, 255))
    d.ellipse((cx - 6, 204, cx + 6, 226), fill=(255, 232, 255, 255))
    # Cracks glowing magenta
    for seg in ([(cx - 26, 270), (cx - 8, 326), (cx - 24, 396)],
                [(cx + 22, 290), (cx + 12, 356), (cx + 32, 426)]):
        d.line(seg, fill=(214, 72, 255, 255), width=7)
    # Side horn blades
    for side in (-1, 1):
        poly_cel(d, [(cx + side * 56, 152), (cx + side * 98, 120), (cx + side * 64, 226)],
                 (84, 62, 114, 255), (132, 102, 172, 255), (38, 26, 56, 255), w=5)
    return im


def render_tw_boss_throne(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Dramatic dark-gold & violet cosmic halo behind throne
    add_glow(im, lambda gd: gd.ellipse((cx - 210, 62, cx + 210, 442), fill=(176, 58, 255, 115)),
             radius=26, strength=0.8)
    d = ImageDraw.Draw(im)
    # Winged obsidian backrest fins
    for side in (-1, 1):
        wing = [
            (cx + side * 72, 240), (cx + side * 268, 92), (cx + side * 238, 204),
            (cx + side * 282, 246), (cx + side * 212, 316), (cx + side * 238, 396),
            (cx + side * 124, 446), (cx + side * 72, 420)
        ]
        poly_cel(d, wing, (56, 42, 78, 255), (104, 78, 142, 255), (28, 20, 42, 255), w=6)
        # Gold edge accent
        d.line([(cx + side * 78, 242), (cx + side * 264, 96), (cx + side * 236, 202)],
               fill=(242, 194, 66, 255), width=10, joint="curve")
    # Main high throne backrest
    poly_cel(d, [(cx - 118, 490), (cx - 134, 152), (cx, 54), (cx + 134, 152), (cx + 118, 490)],
             (72, 54, 98, 255), (124, 94, 162, 255), (38, 26, 56, 255), w=7)
    # Inner velvet crimson-purple cushion
    poly_cel(d, [(cx - 88, 470), (cx - 98, 180), (cx, 102), (cx + 98, 180), (cx + 88, 470)],
             (118, 28, 96, 255), (168, 48, 142, 255), (68, 14, 58, 255), w=5)
    # Blazing crown crystal above throne
    add_glow(im, lambda gd: gd.polygon([(cx, 14), (cx + 52, 82), (cx, 156), (cx - 52, 82)],
                                       fill=(255, 206, 68, 220)), radius=18)
    d = ImageDraw.Draw(im)
    poly_cel(d, [(cx, 18), (cx + 42, 82), (cx, 144), (cx - 42, 82)],
             (255, 198, 52, 255), (255, 248, 182, 255), (186, 112, 18, 255), w=5)
    # Armrests with gold dragon heads
    for side in (-1, 1):
        poly_cel(d, [(cx + side * 86, 372), (cx + side * 178, 372),
                     (cx + side * 190, 502), (cx + side * 86, 502)],
                 (228, 178, 52, 255), (255, 232, 134, 255), (154, 104, 18, 255), w=6)
        d.ellipse((cx + side * 144 - 16, 384, cx + side * 144 + 16, 416),
                  fill=(228, 68, 255, 255), outline=INK, width=4)
    # Stepped throne dais
    poly_cel(d, [(cx - 246, H - 16), (cx + 246, H - 16), (cx + 224, H - 76), (cx - 224, H - 76)],
             (96, 86, 118, 255), (146, 132, 176, 255), (52, 44, 68, 255), w=6)
    poly_cel(d, [(cx - 208, H - 76), (cx + 208, H - 76), (cx + 186, H - 142), (cx - 186, H - 142)],
             (118, 104, 144, 255), (176, 158, 208, 255), (64, 54, 84, 255), w=6)
    # Center red-gold carpet strip
    d.polygon([(cx - 84, H - 16), (cx + 84, H - 16), (cx + 68, H - 142), (cx - 68, H - 142)],
              fill=(164, 28, 72, 255), outline=(242, 196, 68, 255), width=6)
    return im


# =============================================================================
# THEME 2: BANG CHIEN (3-Faction Earth / Namek / Saiyan)
# =============================================================================

def _draw_faction_banner(wx1: int, hx1: int, cloth_base, cloth_light, cloth_shadow,
                         trim_c, orb_c, orb_hi, emblem: str) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Heavy stone socket
    poly_cel(d, [(cx - 62, H - 16), (cx + 62, H - 16), (cx + 46, H - 64), (cx - 46, H - 64)],
             (118, 122, 132, 255), (172, 178, 192, 255), (68, 72, 82, 255), w=6)
    # Shaft
    d.rectangle((cx - 12, 58, cx + 12, H - 60), fill=trim_c, outline=INK, width=5)
    # Spear head
    poly_cel(d, [(cx, 12), (cx + 26, 62), (cx, 82), (cx - 26, 62)],
             trim_c, (255, 248, 200, 255), lerp_c(trim_c, INK, 0.35), w=5)
    # Crossbar
    d.rounded_rectangle((cx - 102, 108, cx + 102, 136), radius=12, fill=trim_c, outline=INK, width=5)
    # Split-tail war pennant
    cloth = [
        (cx - 88, 136), (cx + 88, 136), (cx + 96, 300), (cx + 82, 472),
        (cx + 28, 412), (cx, 444), (cx - 28, 412), (cx - 82, 472), (cx - 96, 300)
    ]
    poly_cel(d, cloth, cloth_base, cloth_light, cloth_shadow, w=6)
    # Inner trim line
    inner = [
        (cx - 70, 154), (cx + 70, 154), (cx + 76, 296), (cx + 66, 434),
        (cx + 26, 388), (cx, 414), (cx - 26, 388), (cx - 66, 434), (cx - 76, 296)
    ]
    d.line(inner + [inner[0]], fill=trim_c, width=8, joint="curve")
    # Glowing faction emblem
    add_glow(im, lambda gd: gd.ellipse((cx - 56, 214, cx + 56, 326), fill=(*orb_c[:3], 185)), radius=14)
    d = ImageDraw.Draw(im)
    if emblem == "dragonball":
        d.ellipse((cx - 48, 222, cx + 48, 318), fill=orb_c, outline=INK, width=5)
        d.ellipse((cx - 32, 234, cx - 10, 256), fill=orb_hi)
        for sx, sy in ((cx - 14, 256), (cx + 14, 256), (cx - 14, 284), (cx + 14, 284)):
            draw_star(d, sx, sy, 10, 5, fill=(214, 34, 24, 255), outline=INK, width=1)
    elif emblem == "namek":
        d.ellipse((cx - 48, 222, cx + 48, 318), fill=orb_c, outline=INK, width=5)
        d.arc((cx - 32, 238, cx + 32, 302), 20, 290, fill=orb_hi, width=10)
        d.ellipse((cx - 12, 258, cx + 12, 282), fill=(255, 244, 158, 255), outline=INK, width=3)
    else:  # saiyan crest
        crest = [(cx, 214), (cx + 46, 268), (cx + 22, 326), (cx, 304), (cx - 22, 326), (cx - 46, 268)]
        poly_cel(d, crest, orb_c, orb_hi, lerp_c(orb_c, INK, 0.45), w=5)
        d.polygon([(cx, 234), (cx + 18, 268), (cx, 292), (cx - 18, 268)],
                  fill=(255, 236, 128, 255), outline=INK, width=3)
    return im


def render_cw_td_banner(w, h):
    return _draw_faction_banner(w, h, (34, 98, 206, 255), (68, 156, 246, 255), (18, 52, 126, 255),
                                (244, 198, 66, 255), (255, 168, 32, 255), (255, 236, 168, 255), "dragonball")


def render_cw_nm_banner(w, h):
    return _draw_faction_banner(w, h, (26, 142, 92, 255), (62, 206, 138, 255), (14, 82, 52, 255),
                                (236, 206, 86, 255), (56, 244, 196, 255), (218, 255, 242, 255), "namek")


def render_cw_xd_banner(w, h):
    return _draw_faction_banner(w, h, (176, 32, 46, 255), (232, 68, 78, 255), (96, 16, 28, 255),
                                (244, 192, 62, 255), (255, 194, 48, 255), (255, 244, 178, 255), "saiyan")


def render_cw_td_statue(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Marble pedestal
    poly_cel(d, [(cx - 126, H - 16), (cx + 126, H - 16), (cx + 108, H - 86), (cx - 108, H - 86)],
             (156, 166, 184, 255), (218, 226, 242, 255), (98, 108, 126, 255), w=6)
    poly_cel(d, [(cx - 98, H - 86), (cx + 98, H - 86), (cx + 86, H - 220), (cx - 86, H - 220)],
             (176, 186, 204, 255), (232, 238, 250, 255), (116, 126, 146, 255), w=6)
    # Gold plaque
    d.rounded_rectangle((cx - 56, H - 186, cx + 56, H - 126), radius=10,
                        fill=(238, 188, 58, 255), outline=INK, width=5)
    draw_star(d, cx, H - 156, 22, 10, fill=(255, 108, 36, 255), outline=INK, width=3)
    # Golden aura behind bust
    add_glow(im, lambda gd: gd.ellipse((cx - 122, 62, cx + 122, 342), fill=(86, 188, 255, 130)), radius=20)
    d = ImageDraw.Draw(im)
    # Armored hero torso bust
    poly_cel(d, [(cx - 98, H - 220), (cx - 118, 272), (cx - 64, 212),
                 (cx + 64, 212), (cx + 118, 272), (cx + 98, H - 220)],
             (184, 194, 214, 255), (238, 244, 255, 255), (118, 128, 148, 255), w=6)
    # Chest V-plate emblem
    d.polygon([(cx - 48, 232), (cx + 48, 232), (cx + 28, 314), (cx, 336), (cx - 28, 314)],
              fill=(54, 138, 232, 255), outline=INK, width=4)
    # Head
    d.ellipse((cx - 48, 118, cx + 48, 220), fill=(214, 220, 234, 255), outline=INK, width=6)
    # Iconic spiky anime hair silhouette!
    hair = [
        (cx - 58, 158), (cx - 116, 128), (cx - 68, 112), (cx - 92, 56),
        (cx - 34, 86), (cx, 18), (cx + 38, 86), (cx + 94, 54),
        (cx + 68, 110), (cx + 118, 132), (cx + 58, 158),
        (cx + 42, 128), (cx, 142), (cx - 42, 128)
    ]
    poly_cel(d, hair, (196, 206, 224, 255), (246, 250, 255, 255), (126, 136, 156, 255), w=5)
    # Golden warrior headband
    d.rectangle((cx - 48, 134, cx + 48, 154), fill=(244, 198, 62, 255), outline=INK, width=4)
    # Glowing eyes
    d.rectangle((cx - 26, 168, cx - 10, 178), fill=(68, 212, 255, 255))
    d.rectangle((cx + 10, 168, cx + 26, 178), fill=(68, 212, 255, 255))
    return im


def render_cw_td_fort(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Main curved Capsule-style fortified wall (balanced proportions, circular emblem!)
    wall = [(42, H - 18), (W - 42, H - 18), (W - 52, 118), (W - 110, 68),
            (110, 68), (52, 118)]
    poly_cel(d, wall, (206, 218, 236, 255), (246, 250, 255, 255), (128, 142, 170, 255), w=6, light_dir="top")
    # Blue armored band
    d.rectangle((56, 152, W - 56, 224), fill=(38, 118, 224, 255), outline=INK, width=5)
    # Crisp rivets spaced symmetrically away from center Capsule crest
    for rx in (104, 154, W - 154, W - 104):
        d.ellipse((rx - 9, 179, rx + 9, 197), fill=(248, 206, 72, 255), outline=INK, width=3)
    # Symmetrical battlements across top
    for bx in (cx - 134, cx, cx + 134):
        poly_cel(d, [(bx - 36, 70), (bx + 36, 70), (bx + 28, 26), (bx - 28, 26)],
                 (224, 234, 248, 255), (255, 255, 255, 255), (144, 160, 188, 255), w=5)
    # True circular Capsule logo emblem centered cleanly
    d.ellipse((cx - 48, 140, cx + 48, 236), fill=(255, 255, 255, 255), outline=INK, width=5)
    d.pieslice((cx - 35, 153, cx + 35, 223), 180, 360, fill=(40, 122, 226, 255))
    d.pieslice((cx - 35, 153, cx + 35, 223), 0, 180, fill=(255, 176, 38, 255))
    d.ellipse((cx - 12, 176, cx + 12, 200), fill=(255, 255, 255, 255), outline=INK, width=3)
    # Lower ground stone trim
    d.rectangle((36, H - 52, W - 36, H - 16), fill=(96, 114, 142, 255), outline=INK, width=5)
    return im


def render_cw_nm_totem(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Mossy stone pedestal
    poly_cel(d, [(cx - 118, H - 16), (cx + 118, H - 16), (cx + 96, H - 86), (cx - 96, H - 86)],
             (54, 132, 108, 255), (96, 192, 156, 255), (28, 76, 62, 255), w=6)
    # Tiered carved emerald Namekian totem
    body = [(cx - 78, H - 86), (cx - 88, 220), (cx - 58, 142),
            (cx + 58, 142), (cx + 88, 220), (cx + 78, H - 86)]
    poly_cel(d, body, (46, 148, 122, 255), (94, 212, 176, 255), (22, 86, 70, 255), w=6)
    # Ancient spiral reliefs
    for cy_r in (260, 385, 495):
        d.arc((cx - 46, cy_r - 36, cx + 46, cy_r + 36), 0, 280, fill=(214, 248, 142, 255), width=12)
        d.ellipse((cx - 10, cy_r - 10, cx + 10, cy_r + 10), fill=(98, 255, 214, 255), outline=INK, width=3)
    # Winged cradle prongs
    for side in (-1, 1):
        poly_cel(d, [(cx + side * 46, 168), (cx + side * 124, 96), (cx + side * 98, 194)],
                 (228, 196, 74, 255), (255, 238, 152, 255), (154, 118, 28, 255), w=5)
    # Giant glowing Namekian Dragon Sphere on top!
    add_glow(im, lambda gd: gd.ellipse((cx - 88, 16, cx + 88, 192), fill=(255, 198, 48, 225)), radius=20)
    d = ImageDraw.Draw(im)
    d.ellipse((cx - 64, 34, cx + 64, 162), fill=(255, 168, 28, 255), outline=INK, width=6)
    d.ellipse((cx - 42, 50, cx - 10, 82), fill=(255, 242, 178, 255))
    draw_star(d, cx + 6, 102, 22, 10, fill=(212, 32, 22, 255), outline=INK, width=2)
    return im


def render_cw_nm_shrine(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Stepped base
    poly_cel(d, [(32, H - 16), (W - 32, H - 16), (W - 58, H - 72), (58, H - 72)],
             (56, 138, 112, 255), (102, 198, 162, 255), (28, 82, 66, 255), w=6)
    # Shrine pillars & dark arched interior
    d.rectangle((92, 196, W - 92, H - 72), fill=(20, 56, 54, 255), outline=INK, width=5)
    for px in (106, W - 106):
        draw_fluted_column_body(d, px - 26, 186, px + 26, H - 72,
                                (168, 212, 192, 255), (222, 248, 236, 255), (96, 146, 128, 255), lw=5, flutes=2)
    # Glowing altar orb inside shrine
    add_glow(im, lambda gd: gd.ellipse((cx - 56, 224, cx + 56, 336), fill=(72, 255, 206, 200)), radius=16)
    d = ImageDraw.Draw(im)
    d.ellipse((cx - 32, 248, cx + 32, 312), fill=(116, 255, 222, 255), outline=INK, width=4)
    # Iconic Namekian domed jade roof + antenna spires
    dome = [(54, 202), (96, 108), (cx, 62), (W - 96, 108), (W - 54, 202)]
    poly_cel(d, dome, (42, 184, 134, 255), (106, 238, 186, 255), (18, 106, 78, 255), w=6, light_dir="top")
    d.rounded_rectangle((40, 184, W - 40, 212), radius=10, fill=(232, 206, 86, 255), outline=INK, width=5)
    # Antenna spires
    for sx, top_y in ((cx, 14), (cx - 102, 58), (cx + 102, 58)):
        d.line([(sx, top_y + 18), (sx, 112)], fill=INK, width=10)
        d.ellipse((sx - 16, top_y, sx + 16, top_y + 32), fill=(255, 214, 72, 255), outline=INK, width=4)
    return im


def render_cw_xd_pillar(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Heavy spiked base
    poly_cel(d, [(cx - 154, H - 16), (cx + 154, H - 16), (cx + 118, H - 102), (cx - 118, H - 102)],
             (66, 58, 74, 255), (112, 98, 126, 255), (34, 28, 42, 255), w=6)
    # Brutalist trapezoidal Saiyan iron fortress tower
    tower = [(cx - 98, H - 102), (cx - 116, 240), (cx - 72, 112),
             (cx + 72, 112), (cx + 116, 240), (cx + 98, H - 102)]
    poly_cel(d, tower, (82, 70, 92, 255), (138, 118, 152, 255), (42, 34, 50, 255), w=6)
    # Diagonal crimson-gold Saiyan armor plates
    for py in (220, 340, 460):
        poly_cel(d, [(cx - 104, py - 24), (cx + 104, py - 24), (cx + 88, py + 24), (cx - 88, py + 24)],
                 (168, 34, 48, 255), (226, 68, 78, 255), (96, 18, 28, 255), w=5)
        d.line([(cx - 92, py + 22), (cx + 92, py + 22)], fill=(242, 192, 62, 255), width=7)
    # Side battle spikes
    for side in (-1, 1):
        for sy in (176, 304, 434):
            poly_cel(d, [(cx + side * 98, sy - 22), (cx + side * 168, sy - 58), (cx + side * 98, sy + 22)],
                     (224, 176, 52, 255), (255, 228, 126, 255), (138, 92, 18, 255), w=5)
    # Glowing crimson beacon core at apex
    add_glow(im, lambda gd: gd.ellipse((cx - 74, 16, cx + 74, 164), fill=(255, 58, 76, 225)), radius=20)
    d = ImageDraw.Draw(im)
    poly_cel(d, [(cx - 64, 112), (cx, 18), (cx + 64, 112)],
             (236, 48, 66, 255), (255, 168, 148, 255), (128, 16, 28, 255), w=5)
    d.ellipse((cx - 22, 62, cx + 22, 106), fill=(255, 244, 196, 255), outline=INK, width=4)
    return im


# =============================================================================
# THEME 3: VU TRU 6 & MA GIOI (Hakai Crystals / Ice Abyss / Supreme Palace)
# =============================================================================

def render_u6_crystal(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    add_glow(im, lambda gd: gd.ellipse((cx - 122, 72, cx + 122, 422), fill=(214, 52, 255, 160)), radius=22)
    d = ImageDraw.Draw(im)
    # Rear small crystals
    for side, ox, oy, ch in ((-1, -76, 246, 210), (1, 78, 224, 232)):
        pts = [(cx + ox, H - 56), (cx + ox - 38, H - 150), (cx + ox + side * 14, oy),
               (cx + ox + 42, H - 156)]
        poly_cel(d, pts, (162, 44, 224, 255), (242, 142, 255, 255), (84, 18, 134, 255), w=5)
    # Main towering faceted Hakai crystal
    main = [(cx - 66, H - 48), (cx - 82, 238), (cx, 24), (cx + 84, 222), (cx + 66, H - 48)]
    poly_cel(d, main, (196, 54, 246, 255), (255, 178, 255, 255), (104, 18, 158, 255), w=6)
    # Crisp inner anime facet lines
    d.line([(cx, 24), (cx - 14, 250), (cx - 66, H - 48)], fill=(255, 224, 255, 230), width=6)
    d.line([(cx, 24), (cx + 18, 250), (cx + 66, H - 48)], fill=(96, 16, 148, 200), width=5)
    # Dark cosmic rock base
    poly_cel(d, [(cx - 122, H - 16), (cx + 122, H - 16), (cx + 96, H - 72), (cx - 96, H - 72)],
             (54, 38, 72, 255), (96, 68, 126, 255), (26, 18, 38, 255), w=6)
    # Specular star glint
    draw_star(d, cx - 24, 178, 26, 7, pts_n=4, fill=(255, 250, 255, 255), outline=(255, 188, 255, 255), width=0)
    return im


def render_u6_pylon(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Cosmic metallic base
    poly_cel(d, [(cx - 118, H - 16), (cx + 118, H - 16), (cx + 94, H - 86), (cx - 94, H - 86)],
             (68, 52, 88, 255), (118, 92, 148, 255), (36, 24, 52, 255), w=6)
    # Floating metallic frame pillars
    for side in (-1, 1):
        poly_cel(d, [(cx + side * 42, H - 86), (cx + side * 86, H - 86),
                     (cx + side * 68, 128), (cx + side * 32, 128)],
                 (88, 68, 112, 255), (154, 124, 188, 255), (42, 30, 58, 255), w=6)
    # Blazing vertical Hakai energy conduit core!
    add_glow(im, lambda gd: gd.rectangle((cx - 32, 146, cx + 32, H - 96), fill=(242, 64, 255, 215)), radius=18)
    d = ImageDraw.Draw(im)
    d.rectangle((cx - 18, 150, cx + 18, H - 96), fill=(255, 156, 255, 255), outline=(146, 22, 184, 255), width=4)
    d.rectangle((cx - 6, 150, cx + 6, H - 96), fill=(255, 246, 255, 255))
    # Floating Champa-style cube rings around pylon
    for ry, rw in ((198, 112), (344, 124), (492, 108)):
        d.rounded_rectangle((cx - rw, ry - 14, cx + rw, ry + 14), radius=8,
                            fill=(234, 188, 68, 255), outline=INK, width=5)
    # Top destruction diamond crown
    add_glow(im, lambda gd: gd.polygon([(cx, 12), (cx + 62, 74), (cx, 136), (cx - 62, 74)],
                                       fill=(242, 58, 255, 225)), radius=16)
    d = ImageDraw.Draw(im)
    poly_cel(d, [(cx, 18), (cx + 50, 74), (cx, 128), (cx - 50, 74)],
             (216, 48, 242, 255), (255, 182, 255, 255), (112, 14, 148, 255), w=5)
    return im


def render_u6_ring_altar(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Giant cosmic ring halo
    add_glow(im, lambda gd: gd.ellipse((cx - 178, 32, cx + 178, 388), outline=(232, 68, 255, 220), width=28),
             radius=20)
    d = ImageDraw.Draw(im)
    d.ellipse((cx - 166, 44, cx + 166, 376), outline=(146, 44, 196, 255), width=28)
    d.ellipse((cx - 166, 44, cx + 166, 376), outline=(255, 178, 255, 255), width=8)
    d.ellipse((cx - 180, 30, cx + 180, 390), outline=INK, width=5)
    d.ellipse((cx - 152, 58, cx + 152, 362), outline=INK, width=5)
    # Floating Destruction Core orb in center
    add_glow(im, lambda gd: gd.ellipse((cx - 88, 122, cx + 88, 298), fill=(255, 78, 244, 215)), radius=20)
    d = ImageDraw.Draw(im)
    d.ellipse((cx - 64, 146, cx + 64, 274), fill=(214, 42, 236, 255), outline=INK, width=6)
    d.ellipse((cx - 42, 162, cx - 8, 196), fill=(255, 222, 255, 255))
    # Stepped altar dais
    poly_cel(d, [(cx - 216, H - 16), (cx + 216, H - 16), (cx + 182, H - 86), (cx - 182, H - 86)],
             (66, 52, 86, 255), (112, 88, 142, 255), (34, 24, 48, 255), w=6)
    poly_cel(d, [(cx - 164, H - 86), (cx + 164, H - 86), (cx + 132, H - 134), (cx - 132, H - 134)],
             (226, 178, 56, 255), (255, 232, 136, 255), (148, 102, 18, 255), w=5)
    return im


def render_fr_ice_spire(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    add_glow(im, lambda gd: gd.ellipse((cx - 122, 48, cx + 122, 490), fill=(96, 224, 255, 130)), radius=22)
    d = ImageDraw.Draw(im)
    # Flanking sharp glacial shards
    poly_cel(d, [(cx - 136, H - 18), (cx - 102, 286), (cx - 34, H - 18)],
             (86, 186, 232, 255), (192, 244, 255, 255), (32, 92, 148, 255), w=5, outline=INK_COLD)
    poly_cel(d, [(cx + 38, H - 18), (cx + 108, 244), (cx + 138, H - 18)],
             (72, 174, 224, 255), (186, 242, 255, 255), (26, 78, 132, 255), w=5, outline=INK_COLD)
    # Tall central glacial spire
    spire = [(cx - 98, H - 18), (cx - 64, 256), (cx + 4, 22), (cx + 76, 248), (cx + 98, H - 18)]
    poly_cel(d, spire, (108, 212, 248, 255), (218, 250, 255, 255), (38, 112, 174, 255), w=6, outline=INK_COLD)
    # Facet highlight planes
    d.polygon([(cx + 4, 22), (cx - 16, 290), (cx - 64, 256)], fill=(232, 253, 255, 225))
    d.line([(cx + 4, 22), (cx - 16, 290), (cx - 48, H - 18)], fill=(240, 255, 255, 240), width=6)
    d.line([(cx + 4, 22), (cx + 22, 310), (cx + 58, H - 18)], fill=(28, 92, 148, 200), width=5)
    # Frosty snow drift at base
    d.pieslice((cx - 148, H - 56, cx + 148, H + 28), 180, 360,
               fill=(232, 248, 255, 255), outline=INK_COLD, width=5)
    return im


def render_fr_ice_vent(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Billowing glowing frost vapor plume with crisp anime cloud puffs
    add_glow(im, lambda gd: gd.ellipse((cx - 134, 24, cx + 134, 212), fill=(112, 234, 255, 190)), radius=20)
    d = ImageDraw.Draw(im)
    puffs = [
        (-60, 134, 58, 46, (158, 234, 255, 240)),
        (60, 122, 54, 48, (144, 226, 255, 240)),
        (0, 88, 76, 62, (218, 252, 255, 248)),
        (-16, 56, 44, 32, (242, 255, 255, 245)),
    ]
    for ox, oy, rx, ry, col in puffs:
        d.ellipse((cx + ox - rx - 4, oy - ry - 4, cx + ox + rx + 4, oy + ry + 4), fill=INK_COLD)
    for ox, oy, rx, ry, col in puffs:
        d.ellipse((cx + ox - rx, oy - ry, cx + ox + rx, oy + ry), fill=col)
    # Inner anime cel-highlight swoosh on cloud top
    d.arc((cx - 52, 34, cx + 48, 112), 195, 325, fill=(255, 255, 255, 255), width=8)
    # Frosted dark basalt vent crater
    crater = [(cx - 166, H - 18), (cx - 116, 198), (cx - 62, 180), (cx + 62, 180),
              (cx + 116, 198), (cx + 166, H - 18)]
    poly_cel(d, crater, (64, 82, 114, 255), (114, 142, 182, 255), (34, 44, 68, 255), w=6, outline=INK_COLD)
    # Glowing icy inner rim
    d.ellipse((cx - 88, 164, cx + 88, 206), fill=(124, 242, 255, 255), outline=INK_COLD, width=5)
    d.ellipse((cx - 54, 174, cx + 54, 196), fill=(224, 255, 255, 255))
    # Frost caps along outer ridges
    d.polygon([(cx - 122, 198), (cx - 64, 176), (cx - 42, 212), (cx - 102, 236)],
              fill=(228, 249, 255, 255), outline=INK_COLD, width=4)
    d.polygon([(cx + 122, 198), (cx + 64, 176), (cx + 42, 212), (cx + 102, 236)],
              fill=(214, 244, 255, 255), outline=INK_COLD, width=4)
    return im


def render_fr_abyss_arch(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    add_glow(im, lambda gd: gd.ellipse((cx - 112, 146, cx + 112, 342), fill=(52, 246, 224, 145)), radius=24)
    d = ImageDraw.Draw(im)
    # Ribbed frozen stone-ice arch pillars
    for side in (-1, 1):
        px = cx + side * 182
        poly_cel(d, [(px - 72, H - 16), (px + 72, H - 16), (px + 62, 192), (px - 62, 192)],
                 (66, 92, 128, 255), (126, 168, 214, 255), (32, 48, 76, 255), w=6, outline=INK_COLD)
        # Jagged frost spikes on outer edge
        for sy in (242, 368, 496):
            poly_cel(d, [(px + side * 52, sy - 22), (px + side * 116, sy - 58), (px + side * 56, sy + 26)],
                     (126, 222, 250, 255), (222, 252, 255, 255), (42, 118, 172, 255), w=4, outline=INK_COLD)
    # Arch top span
    arch = [
        (cx - 268, 206), (cx - 228, 108), (cx - 118, 48), (cx, 30),
        (cx + 118, 48), (cx + 228, 108), (cx + 268, 206),
        (cx + 132, 206), (cx + 96, 134), (cx, 112), (cx - 96, 134), (cx - 132, 206)
    ]
    poly_cel(d, arch, (78, 112, 152, 255), (168, 218, 248, 255), (36, 56, 88, 255), w=6, light_dir="top", outline=INK_COLD)
    # Hanging icicles under arch!
    for ix, ilen in ((-88, 86), (-36, 118), (22, 92), (76, 108)):
        poly_cel(d, [(cx + ix - 16, 130), (cx + ix + 16, 130), (cx + ix, 130 + ilen)],
                 (142, 232, 255, 255), (232, 254, 255, 255), (46, 132, 186, 255), w=4, outline=INK_COLD)
    # Hanging eerie teal lantern at keystone
    d.line([(cx, 116), (cx, 178)], fill=INK_COLD, width=8)
    add_glow(im, lambda gd: gd.ellipse((cx - 48, 172, cx + 48, 268), fill=(52, 255, 224, 225)), radius=16)
    d = ImageDraw.Draw(im)
    d.ellipse((cx - 24, 186, cx + 24, 246), fill=(128, 255, 236, 255), outline=INK_COLD, width=5)
    d.rectangle((cx - 26, 174, cx + 26, 192), fill=(52, 68, 92, 255), outline=INK_COLD, width=4)
    return im


def render_sp_gold_pillar(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Radiant Grand-Priest halo behind capital
    add_glow(im, lambda gd: gd.ellipse((cx - 102, 18, cx + 102, 222), outline=(255, 228, 104, 230), width=16),
             radius=16)
    d = ImageDraw.Draw(im)
    d.ellipse((cx - 90, 30, cx + 90, 210), outline=(255, 236, 132, 245), width=10)
    # Stepped white-gold palace base
    poly_cel(d, [(cx - 126, H - 16), (cx + 126, H - 16), (cx + 108, H - 68), (cx - 108, H - 68)],
             (232, 230, 242, 255), (255, 255, 255, 255), (168, 162, 188, 255), w=6)
    d.rectangle((cx - 102, H - 96, cx + 102, H - 68), fill=(244, 198, 66, 255), outline=INK, width=5)
    # Ivory marble shaft
    draw_fluted_column_body(d, cx - 68, 176, cx + 68, H - 96,
                            (236, 234, 246, 255), (255, 255, 255, 255), (174, 168, 196, 255), lw=6, flutes=3)
    # Gold collar bands + lotus ornament
    for by in (256, 442):
        d.rounded_rectangle((cx - 78, by - 14, cx + 78, by + 14), radius=8,
                            fill=(248, 202, 68, 255), outline=INK, width=5)
    # Lotus petal capital
    poly_cel(d, [(cx - 116, 104), (cx - 64, 176), (cx + 64, 176), (cx + 116, 104), (cx, 126)],
             (246, 202, 66, 255), (255, 244, 168, 255), (176, 122, 24, 255), w=6)
    # Radiant blue-gold royal crystal gem
    d.polygon([(cx, 72), (cx + 32, 118), (cx, 162), (cx - 32, 118)],
              fill=(72, 206, 255, 255), outline=INK, width=5)
    d.polygon([(cx, 84), (cx - 14, 118), (cx, 140)], fill=(214, 248, 255, 255))
    return im


def render_sp_relic_orb(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Golden halo rings
    add_glow(im, lambda gd: gd.ellipse((cx - 118, 28, cx + 118, 264), fill=(255, 224, 92, 210)), radius=22)
    d = ImageDraw.Draw(im)
    # Winged white-gold chalice pedestal
    for side in (-1, 1):
        poly_cel(d, [(cx + side * 48, 298), (cx + side * 158, 176), (cx + side * 136, 264),
                     (cx + side * 168, 286), (cx + side * 78, 344)],
                 (244, 202, 72, 255), (255, 246, 178, 255), (174, 122, 24, 255), w=5)
    poly_cel(d, [(cx - 96, H - 16), (cx + 96, H - 16), (cx + 76, H - 68), (cx - 76, H - 68)],
             (234, 232, 246, 255), (255, 255, 255, 255), (168, 162, 192, 255), w=6)
    poly_cel(d, [(cx - 38, H - 68), (cx + 38, H - 68), (cx + 58, 316), (cx - 58, 316)],
             (244, 200, 68, 255), (255, 244, 168, 255), (172, 118, 22, 255), w=6)
    # Levitating golden cosmic sphere
    d.ellipse((cx - 88, 56, cx + 88, 232), fill=(255, 212, 58, 255), outline=INK, width=6)
    d.ellipse((cx - 64, 72, cx - 12, 124), fill=(255, 252, 218, 255))
    d.arc((cx - 118, 112, cx + 118, 186), 190, 350, fill=(255, 250, 192, 255), width=10)
    d.arc((cx - 118, 112, cx + 118, 186), 10, 170, fill=(255, 234, 122, 255), width=10)
    draw_star(d, cx + 18, 148, 32, 11, pts_n=4, fill=(255, 255, 232, 255), outline=(255, 216, 86, 255), width=0)
    return im


# =============================================================================
# THEME 4: DIA NGUC & MA VUONG (Hellfire Lava & Demon King Citadel)
# =============================================================================

def render_hl_lava_geyser(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Erupting anime lava column glow
    add_glow(im, lambda gd: gd.ellipse((cx - 116, 16, cx + 116, 446), fill=(255, 96, 22, 195)), radius=24)
    d = ImageDraw.Draw(im)
    # Towering jagged magma plume
    plume = [
        (cx - 56, H - 96), (cx - 72, 320), (cx - 42, 176), (cx - 88, 112),
        (cx - 24, 96), (cx, 22), (cx + 28, 92), (cx + 96, 118),
        (cx + 48, 192), (cx + 76, 336), (cx + 56, H - 96)
    ]
    d.polygon(plume, fill=(238, 62, 18, 255))
    d.line(plume + [plume[0]], fill=INK_WARM, width=6, joint="curve")
    inner_plume = [
        (cx - 32, H - 96), (cx - 40, 320), (cx - 14, 168), (cx, 72),
        (cx + 22, 178), (cx + 42, 326), (cx + 32, H - 96)
    ]
    d.polygon(inner_plume, fill=(255, 196, 44, 255))
    d.ellipse((cx - 22, 210, cx + 22, 420), fill=(255, 248, 172, 255))
    # Flying magma droplets
    for dx, dy, r in ((-106, 210, 14), (104, 186, 16), (-86, 62, 10), (96, 72, 12)):
        d.ellipse((cx + dx - r, dy - r, cx + dx + r, dy + r), fill=(255, 134, 26, 255), outline=INK_WARM, width=4)
    # Cracked volcanic rock crater base
    base = [(cx - 148, H - 16), (cx - 102, H - 122), (cx - 44, H - 142),
            (cx + 44, H - 142), (cx + 102, H - 122), (cx + 148, H - 16)]
    poly_cel(d, base, (58, 38, 42, 255), (104, 66, 68, 255), (28, 16, 20, 255), w=6, outline=INK_WARM)
    # Glowing lava fissure seams on rock
    d.line([(cx - 42, H - 118), (cx - 66, H - 62), (cx - 48, H - 18)], fill=(255, 132, 24, 255), width=9)
    d.line([(cx + 36, H - 126), (cx + 58, H - 72), (cx + 34, H - 18)], fill=(255, 152, 28, 255), width=8)
    return im


def render_hl_obsidian_arch(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    add_glow(im, lambda gd: gd.ellipse((cx - 142, 142, cx + 142, 412), fill=(255, 78, 18, 110)), radius=24)
    d = ImageDraw.Draw(im)
    # Left & right jagged obsidian volcanic pillars
    for side in (-1, 1):
        px = cx + side * 188
        col = [(px - 76, H - 16), (px - 62, 206), (px + 62, 188), (px + 76, H - 16)]
        poly_cel(d, col, (48, 36, 48, 255), (92, 68, 86, 255), (24, 16, 26, 255), w=6, outline=INK_WARM)
        # Lava veins
        d.line([(px - 18, 224), (px + 12, 342), (px - 16, 488)], fill=(255, 118, 22, 255), width=9)
        d.line([(px - 18, 224), (px + 12, 342), (px - 16, 488)], fill=(255, 226, 98, 255), width=3)
        # Jagged horn crest
        poly_cel(d, [(px + side * 42, 198), (px + side * 116, 92), (px + side * 66, 252)],
                 (58, 42, 56, 255), (104, 74, 92, 255), (24, 16, 26, 255), w=5, outline=INK_WARM)
    # Arch top volcanic span
    arch = [
        (cx - 274, 212), (cx - 232, 108), (cx - 118, 52), (cx, 30),
        (cx + 118, 52), (cx + 232, 108), (cx + 274, 212),
        (cx + 132, 212), (cx + 96, 138), (cx, 118), (cx - 96, 138), (cx - 132, 212)
    ]
    poly_cel(d, arch, (52, 38, 50, 255), (102, 74, 88, 255), (24, 16, 26, 255), w=6, light_dir="top", outline=INK_WARM)
    # Glowing lava rune keystone
    add_glow(im, lambda gd: gd.polygon([(cx, 48), (cx + 42, 92), (cx, 136), (cx - 42, 92)],
                                       fill=(255, 96, 20, 220)), radius=14)
    d = ImageDraw.Draw(im)
    d.polygon([(cx, 54), (cx + 30, 92), (cx, 128), (cx - 30, 92)],
              fill=(255, 138, 26, 255), outline=INK_WARM, width=4)
    d.polygon([(cx, 72), (cx + 14, 92), (cx, 112), (cx - 14, 92)], fill=(255, 242, 148, 255))
    return im


def render_hl_skull_brazier(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    draw_flame(im, cx, 218, 144, 192,
               (232, 42, 24, 255), (255, 152, 28, 255), (255, 248, 178, 255),
               (255, 96, 22, 255), s=1.0, seed=27)
    d = ImageDraw.Draw(im)
    # Horned iron bowl
    for side in (-1, 1):
        poly_cel(d, [(cx + side * 86, 218), (cx + side * 126, 156), (cx + side * 74, 256)],
                 (168, 146, 128, 255), (228, 208, 186, 255), (96, 78, 66, 255), w=4, outline=INK_WARM)
    poly_cel(d, [(cx - 98, 202), (cx + 98, 202), (cx + 68, 278), (cx - 68, 278)],
             (58, 48, 56, 255), (104, 88, 98, 255), (28, 22, 28, 255), w=6, outline=INK_WARM)
    # Stylized glowing demon emblem eyes on bowl
    d.ellipse((cx - 34, 222, cx - 10, 248), fill=(255, 118, 24, 255), outline=INK_WARM, width=3)
    d.ellipse((cx + 10, 222, cx + 34, 248), fill=(255, 118, 24, 255), outline=INK_WARM, width=3)
    # Pedestal & base
    poly_cel(d, [(cx - 42, 278), (cx + 42, 278), (cx + 36, 336), (cx - 36, 336)],
             (48, 38, 48, 255), (88, 72, 86, 255), (24, 18, 24, 255), w=6, outline=INK_WARM)
    poly_cel(d, [(cx - 86, H - 16), (cx + 86, H - 16), (cx + 62, 336), (cx - 62, 336)],
             (62, 48, 58, 255), (108, 86, 98, 255), (30, 22, 28, 255), w=6, outline=INK_WARM)
    return im


def render_hl_spike_rock(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    add_glow(im, lambda gd: gd.ellipse((cx - 118, H - 94, cx + 118, H - 22), fill=(255, 96, 22, 195)), radius=14)
    d = ImageDraw.Draw(im)
    # Three sharp cel-shaded volcanic basalt crags with crisp warm rim-lights
    poly_cel(d, [(cx - 148, H - 20), (cx - 114, 128), (cx - 34, H - 20)],
             (72, 46, 56, 255), (138, 86, 92, 255), (34, 20, 28, 255), w=6, outline=INK_WARM)
    poly_cel(d, [(cx + 28, H - 20), (cx + 120, 148), (cx + 150, H - 20)],
             (66, 42, 52, 255), (128, 80, 86, 255), (32, 18, 26, 255), w=6, outline=INK_WARM)
    poly_cel(d, [(cx - 88, H - 20), (cx - 8, 36), (cx + 94, H - 20)],
             (84, 52, 60, 255), (156, 102, 102, 255), (38, 22, 30, 255), w=6, outline=INK_WARM)
    # Glowing magma seam splitting center rock
    d.line([(cx - 10, 152), (cx + 12, 248), (cx - 16, H - 20)], fill=(255, 118, 22, 255), width=16)
    d.line([(cx - 10, 152), (cx + 12, 248), (cx - 16, H - 20)], fill=(255, 238, 128, 255), width=6)
    # Rim highlights so dark rocks pop cleanly on hellfire backdrops
    d.line([(cx - 82, H - 26), (cx - 10, 44)], fill=(255, 168, 92, 210), width=5)
    d.line([(cx - 142, H - 26), (cx - 114, 134)], fill=(255, 148, 76, 185), width=4)
    return im


def render_dm_gate(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Blazing purple-crimson demon portal energy inside gate!
    add_glow(im, lambda gd: gd.rounded_rectangle((cx - 156, 222, cx + 156, H - 18), radius=128,
                                                 fill=(206, 42, 255, 190)), radius=24)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((cx - 142, 244, cx + 142, H - 18), radius=120,
                        fill=(58, 16, 78, 255), outline=INK, width=6)
    # Inner glowing vortex rings
    d.ellipse((cx - 98, 296, cx + 98, 578), fill=(128, 24, 168, 220))
    d.ellipse((cx - 56, 356, cx + 56, 518), fill=(242, 92, 255, 220))
    # Iron portcullis bars
    for bx in range(int(cx - 108), int(cx + 112), 54):
        d.line([(bx, 272), (bx, H - 22)], fill=(28, 20, 34, 255), width=12)
    # Massive spiked gothic stone frame
    for side in (-1, 1):
        px = cx + side * 204
        poly_cel(d, [(px - 78, H - 16), (px + 78, H - 16), (px + 66, 132), (px - 66, 132)],
                 (58, 42, 68, 255), (108, 78, 126, 255), (28, 18, 36, 255), w=6)
        # Crown horn spires on towers
        poly_cel(d, [(px - 72, 138), (px, 24), (px + 72, 138)],
                 (142, 28, 58, 255), (206, 58, 88, 255), (72, 12, 32, 255), w=6)
        # Amber slit window
        d.polygon([(px, 202), (px + 18, 268), (px, 324), (px - 18, 268)],
                  fill=(255, 166, 36, 255), outline=INK, width=4)
    # Arch lintel + horned demon crest
    poly_cel(d, [(cx - 266, 260), (cx - 224, 136), (cx, 88), (cx + 224, 136),
                 (cx + 266, 260), (cx + 148, 260), (cx, 184), (cx - 148, 260)],
             (66, 46, 78, 255), (118, 84, 138, 255), (30, 20, 38, 255), w=6, light_dir="top")
    # Giant glowing demonic jewel crest
    add_glow(im, lambda gd: gd.ellipse((cx - 56, 86, cx + 56, 198), fill=(255, 58, 92, 230)), radius=16)
    d = ImageDraw.Draw(im)
    d.polygon([(cx, 92), (cx + 42, 142), (cx, 192), (cx - 42, 142)],
              fill=(242, 42, 86, 255), outline=INK, width=5)
    d.polygon([(cx, 114), (cx + 16, 142), (cx, 170), (cx - 16, 142)], fill=(255, 212, 224, 255))
    return im


def render_dm_lantern(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Iron base
    poly_cel(d, [(cx - 58, H - 16), (cx + 58, H - 16), (cx + 36, H - 72), (cx - 36, H - 72)],
             (54, 48, 62, 255), (96, 86, 112, 255), (26, 22, 32, 255), w=6)
    # Twisted iron pole curving up & over
    d.line([(cx - 16, H - 68), (cx - 26, 240), (cx - 12, 92), (cx + 42, 54), (cx + 56, 108)],
           fill=INK, width=28, joint="curve")
    d.line([(cx - 16, H - 68), (cx - 26, 240), (cx - 12, 92), (cx + 42, 54), (cx + 56, 108)],
           fill=(88, 76, 104, 255), width=16, joint="curve")
    # Glowing cyan-emerald ghostly soul lantern!
    lx, ly = cx + 48, 178
    add_glow(im, lambda gd: gd.ellipse((lx - 76, ly - 82, lx + 76, ly + 82), fill=(62, 255, 206, 225)), radius=20)
    d = ImageDraw.Draw(im)
    poly_cel(d, [(lx - 42, ly - 46), (lx + 42, ly - 46), (lx + 34, ly + 46), (lx - 34, ly + 46)],
             (76, 242, 202, 255), (206, 255, 244, 255), (22, 138, 118, 255), w=5)
    # Lantern cap & base
    poly_cel(d, [(lx - 52, ly - 44), (lx, ly - 78), (lx + 52, ly - 44)],
             (48, 40, 58, 255), (96, 82, 112, 255), (24, 18, 30, 255), w=5)
    d.rounded_rectangle((lx - 42, ly + 44, lx + 42, ly + 62), radius=6,
                        fill=(48, 40, 58, 255), outline=INK, width=4)
    # Inner bright soul orb
    d.ellipse((lx - 18, ly - 24, lx + 18, ly + 18), fill=(240, 255, 252, 255))
    return im


def render_dm_spire(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Base plinth
    poly_cel(d, [(cx - 108, H - 16), (cx + 108, H - 16), (cx + 88, H - 96), (cx - 88, H - 96)],
             (62, 34, 52, 255), (108, 58, 86, 255), (30, 14, 26, 255), w=6)
    # Tall gothic dark-crimson citadel tower
    poly_cel(d, [(cx - 72, H - 96), (cx - 64, 240), (cx + 64, 240), (cx + 72, H - 96)],
             (74, 34, 56, 255), (132, 62, 92, 255), (38, 14, 30, 255), w=6)
    # Horned parapet balcony
    poly_cel(d, [(cx - 102, 244), (cx - 118, 188), (cx - 72, 212), (cx + 72, 212),
                 (cx + 118, 188), (cx + 102, 244)],
             (54, 28, 46, 255), (96, 52, 78, 255), (26, 12, 24, 255), w=5)
    # Tall spiked needle roof
    poly_cel(d, [(cx - 68, 216), (cx, 18), (cx + 68, 216)],
             (138, 26, 54, 255), (212, 56, 86, 255), (66, 10, 28, 255), w=6)
    # Glowing amber gothic windows
    for wy in (312, 462):
        add_glow(im, lambda gd, y=wy: gd.ellipse((cx - 32, y - 46, cx + 32, y + 46),
                                                 fill=(255, 168, 36, 190)), radius=12)
        d = ImageDraw.Draw(im)
        d.polygon([(cx, wy - 44), (cx + 22, wy), (cx, wy + 44), (cx - 22, wy)],
                  fill=(255, 196, 56, 255), outline=INK, width=5)
        d.polygon([(cx, wy - 26), (cx + 10, wy), (cx, wy + 26), (cx - 10, wy)],
                  fill=(255, 248, 188, 255))
    return im


def render_dm_sword_stone(wx1: int, hx1: int) -> Image.Image:
    im, d, W, H = new_super(wx1, hx1)
    cx = W / 2
    # Glowing purple rune aura radiating from blade
    add_glow(im, lambda gd: gd.ellipse((cx - 98, 72, cx + 98, 362), fill=(218, 56, 255, 145)), radius=20)
    d = ImageDraw.Draw(im)
    # Tilted giant greatsword blade planted into stone
    blade = [(cx - 30, 142), (cx + 30, 142), (cx + 38, 336), (cx - 38, 336)]
    poly_cel(d, blade, (142, 152, 178, 255), (222, 232, 250, 255), (72, 78, 102, 255), w=6)
    # Glowing rune line down blade fuller
    d.line([(cx, 156), (cx, 316)], fill=(238, 86, 255, 255), width=10)
    # Spiked demon crossguard
    guard = [(cx - 118, 128), (cx - 56, 158), (cx, 172), (cx + 56, 158),
             (cx + 118, 128), (cx + 68, 112), (cx, 122), (cx - 68, 112)]
    poly_cel(d, guard, (226, 174, 52, 255), (255, 232, 132, 255), (144, 96, 18, 255), w=5)
    # Hilt & ruby pommel
    d.rectangle((cx - 14, 52, cx + 14, 120), fill=(116, 26, 56, 255), outline=INK, width=5)
    d.ellipse((cx - 24, 18, cx + 24, 62), fill=(242, 46, 92, 255), outline=INK, width=5)
    d.ellipse((cx - 10, 26, cx + 2, 40), fill=(255, 214, 224, 255))
    # Cracked rune stone mound
    stone = [(cx - 134, H - 16), (cx - 102, H - 118), (cx - 46, H - 148),
             (cx + 54, H - 142), (cx + 112, H - 112), (cx + 134, H - 16)]
    poly_cel(d, stone, (68, 56, 82, 255), (118, 98, 142, 255), (34, 26, 44, 255), w=6)
    # Glowing fracture cracks emanating from sword
    d.line([(cx - 18, H - 138), (cx - 58, H - 72), (cx - 34, H - 18)], fill=(218, 66, 255, 255), width=8)
    d.line([(cx + 22, H - 138), (cx + 62, H - 82), (cx + 46, H - 18)], fill=(218, 66, 255, 255), width=8)
    return im


# =============================================================================
# PROP REGISTRY (32 distinct props across 4 themes)
# =============================================================================

@dataclass(frozen=True)
class PropSpec:
    key: str
    theme: str
    label: str
    wx1: int
    hx1: int
    layer: int
    sink_px: int
    renderer: Callable[[int, int], Image.Image]


PROP_SPECS: List[PropSpec] = [
    # Theme 1: Thap Vo Tan (0..7)
    PropSpec("tw_pillar", "tower", "Trụ Cổ Tháp Vô Tận", 36, 88, 1, 6, render_tw_pillar),
    PropSpec("tw_arch", "tower", "Cổng Đá Khởi Nguồn", 72, 76, 1, 6, render_tw_arch),
    PropSpec("tw_banner", "tower", "Cờ Hiệu Vô Tận", 28, 72, 1, 4, render_tw_banner),
    PropSpec("tw_brazier", "tower", "Lò Lửa Linh Khí", 32, 48, 2, 4, render_tw_brazier),
    PropSpec("tw_rune", "tower", "Bia Cổ Phù Văn", 34, 56, 2, 4, render_tw_rune),
    PropSpec("tw_wind_spire", "tower", "Tháp Cuồng Phong", 40, 82, 1, 6, render_tw_wind_spire),
    PropSpec("tw_dark_totem", "tower", "Cột Hắc Ám", 34, 70, 1, 6, render_tw_dark_totem),
    PropSpec("tw_boss_throne", "tower", "Ngai Boss Tối Cao", 80, 86, 1, 6, render_tw_boss_throne),
    # Theme 2: Bang Chien (8..15)
    PropSpec("cw_td_banner", "clanwar", "Cờ Bang Trái Đất", 34, 78, 1, 4, render_cw_td_banner),
    PropSpec("cw_td_statue", "clanwar", "Tượng Chiến Binh TĐ", 48, 76, 1, 6, render_cw_td_statue),
    PropSpec("cw_td_fort", "clanwar", "Lũy Thành Trái Đất", 66, 42, 1, 6, render_cw_td_fort),
    PropSpec("cw_nm_banner", "clanwar", "Cờ Bang Namếc", 34, 78, 1, 4, render_cw_nm_banner),
    PropSpec("cw_nm_totem", "clanwar", "Trụ Rồng Namếc", 44, 84, 1, 6, render_cw_nm_totem),
    PropSpec("cw_nm_shrine", "clanwar", "Đài Đá Namek", 58, 54, 1, 6, render_cw_nm_shrine),
    PropSpec("cw_xd_banner", "clanwar", "Cờ Bang Xayda", 34, 78, 1, 4, render_cw_xd_banner),
    PropSpec("cw_xd_pillar", "clanwar", "Pháo Đài Xayda", 54, 84, 1, 6, render_cw_xd_pillar),
    # Theme 3: Vu Tru 6 & Ma Gioi (16..23)
    PropSpec("u6_crystal", "u6", "Tinh Thể Hủy Diệt", 40, 68, 2, 6, render_u6_crystal),
    PropSpec("u6_pylon", "u6", "Cột Lõi Vũ Trụ 6", 38, 90, 1, 6, render_u6_pylon),
    PropSpec("u6_ring_altar", "u6", "Đài Lõi Hakai", 64, 56, 1, 6, render_u6_ring_altar),
    PropSpec("fr_ice_spire", "u6", "Mũi Băng Vực Sâu", 42, 84, 1, 8, render_fr_ice_spire),
    PropSpec("fr_ice_vent", "u6", "Miệng Phun Khí Băng", 52, 44, 2, 6, render_fr_ice_vent),
    PropSpec("fr_abyss_arch", "u6", "Cổng Băng Ma Giới", 76, 78, 1, 6, render_fr_abyss_arch),
    PropSpec("sp_gold_pillar", "u6", "Trụ Cung Điện", 40, 96, 1, 6, render_sp_gold_pillar),
    PropSpec("sp_relic_orb", "u6", "Thánh Tích Tối Thượng", 46, 62, 2, 4, render_sp_relic_orb),
    # Theme 4: Dia Nguc & Ma Vuong (24..31)
    PropSpec("hl_lava_geyser", "hell", "Cột Dung Nham", 44, 78, 2, 6, render_hl_lava_geyser),
    PropSpec("hl_obsidian_arch", "hell", "Vòm Đá Hắc Diện", 78, 76, 1, 6, render_hl_obsidian_arch),
    PropSpec("hl_skull_brazier", "hell", "Lò Hồn Địa Ngục", 34, 52, 2, 4, render_hl_skull_brazier),
    PropSpec("hl_spike_rock", "hell", "Đá Núi Lửa Sắc", 46, 48, 1, 6, render_hl_spike_rock),
    PropSpec("dm_gate", "hell", "Cổng Thành Ma Vương", 82, 92, 1, 6, render_dm_gate),
    PropSpec("dm_lantern", "hell", "Đèn Lồng Linh Hồn", 28, 68, 2, 4, render_dm_lantern),
    PropSpec("dm_spire", "hell", "Tháp Nhọn Ma Vương", 38, 94, 1, 6, render_dm_spire),
    PropSpec("dm_sword_stone", "hell", "Ma Kiếm Cắm Đá", 40, 60, 2, 6, render_dm_sword_stone),
]

PROP_BY_KEY: Dict[str, PropSpec] = {p.key: p for p in PROP_SPECS}

# Map metadata & curated non-blocking layouts: (prop_key, tile_x)
# Coordinates automatically snap vertically to each map's real tile_map_data surface!
MAP_LAYOUTS: Dict[int, dict] = {
    167: {
        "name": "Tháp Vô Tận — Sảnh Chờ", "theme": "tower",
        "sky": ((22, 44, 92), (82, 146, 206)), "ground": (66, 86, 114),
        "props": [
            ("tw_arch", 6), ("tw_banner", 3), ("tw_brazier", 9),
            ("tw_pillar", 11), ("tw_pillar", 19), ("tw_brazier", 21),
            ("tw_arch", 24), ("tw_banner", 27),
        ],
    },
    169: {
        "name": "Tháp Vô Tận — Tầng Khởi Nguồn", "theme": "tower",
        "sky": ((24, 52, 86), (92, 168, 178)), "ground": (68, 108, 86),
        "props": [
            ("tw_arch", 6), ("tw_banner", 10), ("tw_rune", 14), ("tw_pillar", 19),
            ("tw_brazier", 23), ("tw_rune", 29), ("tw_pillar", 34),
            ("tw_brazier", 38), ("tw_banner", 43), ("tw_arch", 46),
        ],
    },
    170: {
        "name": "Tháp Vô Tận — Tầng Cuồng Phong", "theme": "tower",
        "sky": ((18, 66, 98), (112, 208, 224)), "ground": (88, 124, 138),
        "props": [
            ("tw_wind_spire", 6), ("tw_banner", 10), ("tw_rune", 15),
            ("tw_pillar", 20), ("tw_wind_spire", 25), ("tw_rune", 30),
            ("tw_banner", 34), ("tw_wind_spire", 37),
        ],
    },
    171: {
        "name": "Tháp Vô Tận — Tầng Hắc Ám", "theme": "tower",
        "sky": ((18, 12, 34), (58, 32, 88)), "ground": (52, 46, 68),
        "props": [
            ("tw_dark_totem", 6), ("tw_brazier", 11), ("tw_pillar", 17),
            ("tw_rune", 24), ("tw_dark_totem", 31), ("tw_brazier", 38),
            ("tw_dark_totem", 45), ("tw_rune", 52), ("tw_pillar", 58),
            ("tw_brazier", 63), ("tw_dark_totem", 66),
        ],
    },
    172: {
        "name": "Tháp Vô Tận — Tầng Thử Thách", "theme": "tower",
        "sky": ((22, 36, 72), (116, 152, 198)), "ground": (148, 174, 204),
        "props": [
            ("tw_pillar", 6), ("tw_banner", 12), ("tw_rune", 18), ("tw_brazier", 24),
            ("tw_pillar", 31), ("tw_rune", 38), ("tw_pillar", 45),
            ("tw_brazier", 52), ("tw_banner", 58), ("tw_pillar", 64),
        ],
    },
    173: {
        "name": "Tháp Vô Tận — Đài Boss", "theme": "tower",
        "sky": ((28, 16, 46), (86, 42, 92)), "ground": (78, 66, 94),
        "props": [
            ("tw_pillar", 8), ("tw_banner", 14), ("tw_brazier", 20),
            ("tw_pillar", 26), ("tw_brazier", 31), ("tw_boss_throne", 36),
            ("tw_brazier", 41), ("tw_pillar", 46), ("tw_brazier", 52),
            ("tw_banner", 58), ("tw_pillar", 63),
        ],
    },
    186: {
        "name": "Lãnh Địa Trái Đất", "theme": "clanwar",
        "sky": ((46, 126, 218), (158, 224, 255)), "ground": (78, 158, 68),
        "props": [
            ("cw_td_banner", 6), ("cw_td_fort", 11), ("cw_td_statue", 18),
            ("cw_td_banner", 24), ("cw_td_fort", 31), ("cw_td_statue", 38),
            ("cw_td_banner", 44), ("cw_td_fort", 47),
        ],
    },
    187: {
        "name": "Lãnh Địa Namếc", "theme": "clanwar",
        "sky": ((22, 118, 92), (124, 224, 188)), "ground": (52, 156, 112),
        "props": [
            ("cw_nm_banner", 6), ("cw_nm_shrine", 12), ("cw_nm_totem", 20),
            ("cw_nm_banner", 26), ("cw_nm_shrine", 33), ("cw_nm_totem", 41),
            ("cw_nm_banner", 46),
        ],
    },
    188: {
        "name": "Lãnh Địa Xayda", "theme": "clanwar",
        "sky": ((64, 34, 48), (186, 102, 72)), "ground": (118, 92, 82),
        "props": [
            ("cw_xd_banner", 6), ("cw_xd_pillar", 12), ("cw_xd_banner", 20),
            ("cw_xd_pillar", 28), ("cw_xd_banner", 35), ("cw_xd_pillar", 43),
            ("cw_xd_banner", 48),
        ],
    },
    193: {
        "name": "Lõi Hủy Diệt U6", "theme": "u6",
        "sky": ((24, 12, 46), (112, 34, 134)), "ground": (58, 42, 76),
        "props": [
            ("u6_crystal", 7), ("u6_pylon", 13), ("u6_crystal", 19),
            ("u6_ring_altar", 27), ("u6_pylon", 35), ("u6_crystal", 42),
            ("u6_ring_altar", 50), ("u6_pylon", 57), ("u6_crystal", 63),
        ],
    },
    195: {
        "name": "Địa Ngục Dung Nham", "theme": "hell",
        "sky": ((46, 12, 16), (164, 52, 22)), "ground": (78, 42, 36),
        "props": [
            ("hl_obsidian_arch", 8), ("hl_spike_rock", 14), ("hl_lava_geyser", 21),
            ("hl_skull_brazier", 27), ("dm_sword_stone", 34), ("hl_lava_geyser", 41),
            ("hl_obsidian_arch", 49), ("hl_skull_brazier", 55), ("hl_spike_rock", 61),
            ("hl_lava_geyser", 64),
        ],
    },
    196: {
        "name": "Lâu Đài Ma Vương", "theme": "hell",
        "sky": ((22, 10, 32), (82, 24, 62)), "ground": (62, 44, 68),
        "props": [
            ("dm_spire", 6), ("dm_lantern", 11), ("hl_obsidian_arch", 17),
            ("hl_skull_brazier", 23), ("dm_gate", 30), ("hl_skull_brazier", 37),
            ("dm_sword_stone", 43), ("dm_lantern", 48), ("dm_spire", 54),
        ],
    },
    197: {
        "name": "Vực Băng & Biển Sâu Ma Giới", "theme": "u6",
        "sky": ((14, 38, 68), (74, 166, 212)), "ground": (96, 164, 202),
        "props": [
            ("fr_ice_spire", 7), ("fr_ice_vent", 14), ("fr_abyss_arch", 22),
            ("fr_ice_spire", 30), ("fr_ice_vent", 37), ("fr_ice_spire", 44),
            ("fr_abyss_arch", 52), ("fr_ice_vent", 59), ("fr_ice_spire", 64),
        ],
    },
    200: {
        "name": "Cung Điện Tối Thượng", "theme": "u6",
        "sky": ((38, 28, 86), (176, 148, 224)), "ground": (214, 210, 232),
        "props": [
            ("sp_gold_pillar", 7), ("tw_brazier", 12), ("sp_relic_orb", 16),
            ("sp_gold_pillar", 21), ("sp_relic_orb", 26), ("tw_brazier", 30),
            ("sp_gold_pillar", 35),
        ],
    },
}


def find_ground_row(map_id: int, tx: int) -> int:
    b = (DATA_MAP / "tile_map_data" / str(map_id)).read_bytes()
    w, h = b[0], b[1]
    grid = b[2:2 + w * h]
    col = max(1, min(w - 2, tx))
    # Search downward for the main ground transition (prefer lower walkable floor for stepped maps)
    transitions = []
    for y in range(3, h):
        if grid[y * w + col] != 0 and grid[(y - 1) * w + col] == 0:
            transitions.append(y)
    if transitions:
        return transitions[0] if map_id not in (172, 173, 197) else transitions[-1]
    # Neighbor fallback
    for delta in (1, -1, 2, -2, 3, -3):
        nc = col + delta
        if 0 <= nc < w:
            for y in range(3, h):
                if grid[y * w + nc] != 0 and grid[(y - 1) * w + nc] == 0:
                    return y
    return max(4, h - 5)


def img_to_b64(img: Image.Image) -> str:
    buf = io.BytesIO()
    img.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def clean_edge_fade(img: Image.Image, margin: int = 2) -> Image.Image:
    """Keep crisp interior alpha while fading outer glow fringe to strictly 0 at canvas borders."""
    arr = np.array(img, dtype=np.float32)
    h, w, _ = arr.shape
    mask_y = np.ones(h, dtype=np.float32)
    mask_x = np.ones(w, dtype=np.float32)
    for i in range(margin):
        t = i / float(max(1, margin))
        mask_y[i] = t
        mask_y[h - 1 - i] = t
        mask_x[i] = t
        mask_x[w - 1 - i] = t
    arr[..., 3] *= (mask_y[:, None] * mask_x[None, :])
    return Image.fromarray(np.clip(arr, 0, 255).astype(np.uint8), "RGBA")


def trim_safety_check(img: Image.Image, label: str) -> Tuple[int, float]:
    """Ensure clean alpha borders & no white halo."""
    arr = np.array(img)
    h, w, _ = arr.shape
    alpha = arr[..., 3]
    border_nz = int(
        (alpha[0, :] > 20).sum() + (alpha[-1, :] > 20).sum()
        + (alpha[:, 0] > 20).sum() + (alpha[:, -1] > 20).sum()
    )
    visible = alpha > 40
    if visible.any():
        rgb = arr[..., :3][visible]
        white_edge = (
            (rgb[:, 0] > 245) & (rgb[:, 1] > 245) & (rgb[:, 2] > 245)
        ).sum() / max(1, len(rgb))
    else:
        white_edge = 0.0
    if border_nz > 0:
        print(f"  [WARN] {label}: border_nz={border_nz}")
    return border_nz, float(white_edge)


def build_preview_png(rendered_x4: Dict[str, Image.Image], out_path: pathlib.Path) -> None:
    W, H = 1600, 1280
    sheet = Image.new("RGBA", (W, H), (13, 15, 28, 255))
    d = ImageDraw.Draw(sheet)
    ft = ImageFont.truetype(str(FONT_BOLD), 26)
    fh = ImageFont.truetype(str(FONT_BOLD), 18)
    fs = ImageFont.truetype(str(FONT_REG), 12)
    fb = ImageFont.truetype(str(FONT_BOLD), 12)

    d.rectangle((0, 0, W, 64), fill=(24, 22, 46, 255))
    d.text((28, 16), "NRO MAP UI REDESIGN — 32 CUSTOM DRAGON BALL ANIME PROPS  |  14 NEW MAPS",
           font=ft, fill=(255, 218, 92, 255))
    d.line((0, 64, W, 64), fill=(86, 178, 255, 255), width=2)

    themes = [
        ("tower", "THÁP VÔ TẬN (167, 169–173)", (88, 224, 255, 255),
         (22, 36, 72), (62, 118, 156), (62, 74, 98),
         [("tw_arch", 90), ("tw_banner", 205), ("tw_brazier", 275), ("tw_boss_throne", 415),
          ("tw_brazier", 555), ("tw_wind_spire", 640), ("tw_dark_totem", 730)]),
        ("clanwar", "BANG CHIẾN 3 HÀNH TINH (186–188)", (118, 238, 156, 255),
         (34, 92, 146), (118, 198, 222), (76, 128, 86),
         [("cw_td_banner", 75), ("cw_td_fort", 190), ("cw_td_statue", 315),
          ("cw_nm_totem", 435), ("cw_nm_shrine", 545), ("cw_xd_pillar", 655), ("cw_xd_banner", 740)]),
        ("u6", "VŨ TRỤ 6 & MA GIỚI (193, 197, 200)", (232, 122, 255, 255),
         (26, 16, 54), (108, 48, 146), (64, 52, 92),
         [("u6_crystal", 75), ("u6_pylon", 160), ("u6_ring_altar", 275),
          ("fr_ice_spire", 390), ("fr_ice_vent", 475), ("fr_abyss_arch", 595),
          ("sp_gold_pillar", 705), ("sp_relic_orb", 760)]),
        ("hell", "ĐỊA NGỤC & MA VƯƠNG (195, 196)", (255, 126, 68, 255),
         (44, 14, 24), (146, 48, 28), (64, 38, 44),
         [("hl_obsidian_arch", 100), ("hl_lava_geyser", 215), ("hl_skull_brazier", 295),
          ("dm_gate", 425), ("dm_lantern", 535), ("dm_sword_stone", 615),
          ("hl_spike_rock", 695), ("dm_spire", 755)]),
    ]

    # Top half: 4 rows x 8 props = 32-prop catalog grid (clean dark-checker transparency backdrop)
    y_grid = 80
    cw, ch = 186, 134
    for ri, (tkey, title, accent, *_) in enumerate(themes):
        tprops = [p for p in PROP_SPECS if p.theme == tkey]
        ry = y_grid + ri * (ch + 34)
        d.text((28, ry), title, font=fh, fill=accent)
        for ci, p in enumerate(tprops):
            cx0 = 28 + ci * (cw + 8)
            cy0 = ry + 26
            d.rounded_rectangle((cx0, cy0, cx0 + cw, cy0 + ch), radius=10,
                                fill=(22, 26, 44, 255), outline=(58, 66, 98, 255), width=1)
            # Subtle checkerboard strip so transparency reads clearly
            sp = rendered_x4[p.key]
            avail_w, avail_h = cw - 20, ch - 30
            ratio = min(avail_w / sp.width, avail_h / sp.height)
            nw, nh = max(1, int(sp.width * ratio)), max(1, int(sp.height * ratio))
            thumb = sp.resize((nw, nh), Image.Resampling.LANCZOS)
            sheet.alpha_composite(thumb, (cx0 + (cw - nw) // 2, cy0 + (ch - 22 - nh) // 2 + 4))
            lbl = p.label if len(p.label) <= 22 else p.label[:21] + "…"
            d.text((cx0 + 8, cy0 + ch - 20), lbl, font=fs, fill=(214, 222, 244, 255))

    # Bottom half: 2x2 Mock Scenic Map Previews (showing ground alignment & theme cohesion!)
    mock_y0 = 766
    mw, mh = 760, 232
    for idx, (tkey, title, accent, sky_top, sky_bot, gnd, scene) in enumerate(themes):
        col = idx % 2
        row = idx // 2
        mx0 = 28 + col * (mw + 24)
        my0 = mock_y0 + row * (mh + 22)
        scene_im = Image.new("RGBA", (mw, mh), (*sky_top, 255))
        # Sky vertical gradient
        arr = np.zeros((mh, mw, 4), dtype=np.uint8)
        for y in range(mh):
            t = y / max(1, mh - 1)
            c = lerp_c((*sky_top, 255), (*sky_bot, 255), t)
            arr[y, :, :] = c
        scene_im = Image.fromarray(arr, "RGBA")
        sd = ImageDraw.Draw(scene_im)
        # Subtle horizon glow & ground band
        gy = mh - 42
        sd.rectangle((0, gy, mw, mh), fill=(*gnd, 255))
        sd.rectangle((0, gy, mw, gy + 6), fill=(*lerp_c((*gnd, 255), (255, 255, 255, 255), 0.25)[:3], 255))
        # Draw layer 1 then layer 2 props aligned flush to ground gy!
        for target_layer in (1, 2):
            for pkey, px in scene:
                ps = PROP_BY_KEY[pkey]
                if ps.layer != target_layer:
                    continue
                sp = rendered_x4[pkey]
                scale = 0.34 if pkey not in ("tw_boss_throne", "dm_gate", "tw_arch", "fr_abyss_arch", "hl_obsidian_arch") else 0.36
                nw = max(1, int(sp.width * scale))
                nh = max(1, int(sp.height * scale))
                thumb = sp.resize((nw, nh), Image.Resampling.LANCZOS)
                # Clamp x cleanly inside scene preview
                px_draw = max(6, min(mw - nw - 6, int(px * (mw / 820.0)) - nw // 2))
                py_draw = gy - nh + int(ps.sink_px * 1.4)
                scene_im.alpha_composite(thumb, (px_draw, py_draw))
        # Rounded frame + title badge
        sd.rounded_rectangle((1, 1, mw - 2, mh - 2), radius=10, outline=accent, width=2)
        sd.rounded_rectangle((10, 10, 320, 34), radius=6, fill=(10, 12, 24, 210))
        sd.text((18, 14), title, font=fb, fill=accent)
        sheet.alpha_composite(scene_im, (mx0, my0))

    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_path, "PNG")
    print(f"Saved preview PNG: {out_path} ({W}x{H})")


def build_studio_html(rendered_x1: Dict[str, Image.Image], rendered_x4: Dict[str, Image.Image],
                      img_base: int, bg_base: int, out_path: pathlib.Path) -> None:
    props_json = []
    for i, p in enumerate(PROP_SPECS):
        props_json.append({
            "bgId": bg_base + i,
            "imgId": img_base + i,
            "key": p.key,
            "theme": p.theme,
            "label": p.label,
            "wx1": p.wx1,
            "hx1": p.hx1,
            "layer": p.layer,
            "src": img_to_b64(rendered_x4[p.key]),
        })
    maps_json = []
    for mid in ALL_14_MAPS:
        b = (DATA_MAP / "tile_map_data" / str(mid)).read_bytes()
        w, h = b[0], b[1]
        cfg = MAP_LAYOUTS[mid]
        placed = []
        for pkey, tx in cfg["props"]:
            ps = PROP_BY_KEY[pkey]
            gy = find_ground_row(mid, tx)
            placed.append({"key": pkey, "tx": tx, "gy": gy, "layer": ps.layer, "sink": ps.sink_px})
        maps_json.append({
            "id": mid, "name": cfg["name"], "theme": cfg["theme"],
            "w": w, "h": h, "sky": cfg["sky"], "ground": cfg["ground"],
            "placed": placed,
        })

    html = f"""<!doctype html>
<html lang="vi">
<head>
<meta charset="utf-8">
<title>NRO Map UI Redesign Studio — 14 New Maps &amp; 32 Props</title>
<style>
  :root {{ --bg:#0d1020; --panel:#161b33; --line:#2b355c; --gold:#ffd95e; --cyan:#59dcff; --txt:#e9efff; --muted:#9aa9cc; }}
  * {{ box-sizing:border-box; }}
  body {{ margin:0; font-family:Segoe UI,Arial,sans-serif; background:var(--bg); color:var(--txt); padding:20px; }}
  h1 {{ margin:0 0 6px; font-size:22px; color:var(--gold); }}
  .sub {{ color:var(--muted); font-size:13px; margin-bottom:16px; }}
  .tabs {{ display:flex; flex-wrap:wrap; gap:8px; margin-bottom:14px; }}
  button {{ background:#1f2747; color:var(--txt); border:1px solid var(--line); border-radius:8px; padding:7px 12px; cursor:pointer; font-size:12px; }}
  button.active {{ background:#2c4d8a; border-color:var(--cyan); color:#fff; font-weight:600; }}
  .stage {{ border:2px solid var(--line); border-radius:12px; overflow:hidden; margin-bottom:18px; position:relative; }}
  .scene {{ width:100%; height:300px; position:relative; overflow-x:auto; overflow-y:hidden; }}
  .ground {{ position:absolute; left:0; right:0; bottom:0; height:64px; }}
  .prop {{ position:absolute; image-rendering:auto; pointer-events:none; }}
  .grid {{ display:grid; grid-template-columns:repeat(auto-fill, minmax(156px,1fr)); gap:10px; }}
  .card {{ background:var(--panel); border:1px solid var(--line); border-radius:10px; padding:10px; text-align:center; }}
  .checker {{ height:106px; display:flex; align-items:center; justify-content:center; border-radius:8px;
    background:repeating-conic-gradient(#1f2642 0% 25%, #161b30 0% 50%) 50% / 14px 14px; margin-bottom:8px; }}
  .checker img {{ max-width:92%; max-height:92%; }}
  .meta {{ font-size:11px; color:var(--muted); margin-top:3px; }}
</style>
</head>
<body>
<h1>NRO Map UI Redesign Studio — 32 Dragon Ball Props &amp; 14 Maps</h1>
<div class="sub">Interactive preview comparing all 4 themes, exact ground-snapped placements from real tile_map_data, and clean transparent x4 sprites.</div>
<div class="tabs" id="mapTabs"></div>
<div class="stage"><div class="scene" id="scene"></div></div>
<div class="tabs" id="themeTabs">
  <button class="active" data-theme="all">Tất cả (32)</button>
  <button data-theme="tower">Tháp Vô Tận (8)</button>
  <button data-theme="clanwar">Bang Chiến (8)</button>
  <button data-theme="u6">Vũ Trụ 6 &amp; Ma Giới (8)</button>
  <button data-theme="hell">Địa Ngục &amp; Ma Vương (8)</button>
</div>
<div class="grid" id="grid"></div>
<script>
const PROPS = {json.dumps(props_json, ensure_ascii=False)};
const MAPS = {json.dumps(maps_json, ensure_ascii=False)};
const byKey = Object.fromEntries(PROPS.map(p => [p.key, p]));

const mapTabs = document.getElementById('mapTabs');
const scene = document.getElementById('scene');
function showMap(id) {{
  const m = MAPS.find(x => x.id === id);
  document.querySelectorAll('#mapTabs button').forEach(b => b.classList.toggle('active', Number(b.dataset.id) === id));
  const [st, sb] = m.sky, g = m.ground;
  const worldW = Math.max(960, m.w * 20);
  scene.style.background = `linear-gradient(rgb(${{st}}), rgb(${{sb}}))`;
  scene.innerHTML = `<div style="position:relative;width:${{worldW}}px;height:100%">
    <div style="position:sticky;left:12px;top:10px;display:inline-block;background:rgba(10,12,24,.78);padding:5px 10px;border-radius:6px;font-size:12px;color:#ffd95e;z-index:9">
      Map #${{m.id}} — ${{m.name}} (${{m.w}}x${{m.h}} tiles, ${{m.placed.length}} props)
    </div>
    <div class="ground" style="background:linear-gradient(rgb(${{g}}), #1a1e2e);border-top:4px solid rgba(255,255,255,.28)"></div>
  </div>`;
  const inner = scene.firstElementChild;
  const scale = 1.65;
  for (const l of [1, 2]) {{
    for (const pl of m.placed) {{
      if (pl.layer !== l) continue;
      const p = byKey[pl.key];
      const img = document.createElement('img');
      img.className = 'prop';
      img.src = p.src;
      const pw = p.wx1 * scale, ph = p.hx1 * scale;
      img.style.width = pw + 'px';
      img.style.height = ph + 'px';
      img.style.left = (pl.tx * 20 - pw / 2) + 'px';
      img.style.bottom = (64 - pl.sink * 1.1) + 'px';
      img.style.zIndex = String(l);
      inner.appendChild(img);
    }}
  }}
}}
MAPS.forEach((m, i) => {{
  const b = document.createElement('button');
  b.textContent = `#${{m.id}}`;
  b.dataset.id = m.id;
  b.title = m.name;
  b.onclick = () => showMap(m.id);
  mapTabs.appendChild(b);
}});
showMap(173);

const grid = document.getElementById('grid');
function showTheme(t) {{
  document.querySelectorAll('#themeTabs button').forEach(b => b.classList.toggle('active', b.dataset.theme === t));
  grid.innerHTML = '';
  PROPS.filter(p => t === 'all' || p.theme === t).forEach(p => {{
    const c = document.createElement('div');
    c.className = 'card';
    c.innerHTML = `<div class="checker"><img src="${{p.src}}" alt="${{p.label}}"></div>
      <div style="font-size:12px;font-weight:600">${{p.label}}</div>
      <div class="meta">bg_id=${{p.bgId}} | img=${{p.imgId}} | L${{p.layer}} | ${{p.wx1}}×${{p.hx1}}</div>`;
    grid.appendChild(c);
  }});
}}
document.querySelectorAll('#themeTabs button').forEach(b => b.onclick = () => showTheme(b.dataset.theme));
showTheme('all');
</script>
</body>
</html>"""
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(html, encoding="utf-8", newline="\n")
    print(f"Saved studio HTML: {out_path}")


def write_sql(bg_base: int, img_base: int) -> None:
    lines = [
        "-- ============================================================================",
        "-- Redesign scenic Map UI props for 14 new maps:",
        "--   Thap Vo Tan (6): 167, 169, 170, 171, 172, 173",
        "--   Bang Chien  (3): 186, 187, 188",
        "--   Vu Tru 6 & Ma Gioi (3): 193, 197, 200",
        "--   Dia Nguc & Ma Vuong (2): 195, 196",
        f"-- Adds 32 bg_item_template rows: id={bg_base}..{bg_base + len(PROP_SPECS) - 1}, image_id={img_base}..{img_base + len(PROP_SPECS) - 1}.",
        "-- Paired with data/item_bg_temp/x{1..4}/*.png and data/map/item_bg_map_data/*.",
        "-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, LF, ZERO USE statements.",
        "-- ============================================================================",
        "",
        "SET NAMES utf8mb4;",
        "",
        "INSERT INTO `bg_item_template` (`id`, `image_id`, `layer`, `dx`, `dy`) VALUES",
    ]
    vals = []
    for i, p in enumerate(PROP_SPECS):
        bg_id = bg_base + i
        img_id = img_base + i
        # Center horizontally on tile column (+12); dy computed per prop height mod 24 so
        # tile_y = (ground_y_px + sink_px - h_x1) // 24 places bottom flush on ground!
        dx = 12 - (p.wx1 // 2)
        dy = (p.sink_px - p.hx1) % 24
        comment = f" -- {p.key} ({p.label}, {p.wx1}x{p.hx1})"
        sep = "," if i < len(PROP_SPECS) - 1 else ""
        vals.append(f"  ({bg_id}, {img_id}, {p.layer}, {dx}, {dy}){sep}{comment}")
    lines.extend(vals)
    lines.extend([
        "ON DUPLICATE KEY UPDATE",
        "  `image_id` = VALUES(`image_id`),",
        "  `layer` = VALUES(`layer`),",
        "  `dx` = VALUES(`dx`),",
        "  `dy` = VALUES(`dy`);",
        "",
    ])
    SQL_OUT.write_bytes("\n".join(lines).encode("utf-8"))
    print(f"Wrote SQL: {SQL_OUT} ({len(PROP_SPECS)} rows)")


def write_map_binaries(bg_base: int) -> None:
    key_to_bgid = {p.key: bg_base + i for i, p in enumerate(PROP_SPECS)}
    for mid in ALL_14_MAPS:
        cfg = MAP_LAYOUTS[mid]
        entries: List[Tuple[int, int, int]] = []
        for pkey, tx in cfg["props"]:
            ps = PROP_BY_KEY[pkey]
            gy = find_ground_row(mid, tx)
            top_px = gy * 24 + ps.sink_px - ps.hx1
            ty = top_px // 24
            entries.append((key_to_bgid[pkey], tx, ty))
        buf = bytearray()
        buf.extend(struct.pack(">h", len(entries)))
        for bg_id, tx, ty in entries:
            buf.extend(struct.pack(">hhh", bg_id, tx, ty))
        for base in (DATA_MAP, NEW_MAP):
            out = base / "item_bg_map_data" / str(mid)
            out.parent.mkdir(parents=True, exist_ok=True)
            out.write_bytes(bytes(buf))
        print(f"  Map {mid:3d}: {len(entries):2d} props ({len(buf):3d} bytes) -> data/map & New/data/map")


def main() -> None:
    ap = argparse.ArgumentParser()
    ap.add_argument("--img-base", type=int, default=500)
    ap.add_argument("--bg-base", type=int, default=597)
    ap.add_argument("--mirror-icon-base", type=int, default=0,
                    help="If >0, also mirror x1..x4 PNGs to data/icon & New/data/icon starting at this ID")
    ap.add_argument("--preview-only", action="store_true")
    ap.add_argument("--preview-dir", type=str,
                    default=r"C:\Users\dangc\.gemini\antigravity\brain\ffa0e86b-dd9f-4ef9-abf9-a008a671699a")
    args = ap.parse_args()

    rendered_x4: Dict[str, Image.Image] = {}
    rendered_x1: Dict[str, Image.Image] = {}
    print(f"Rendering {len(PROP_SPECS)} Dragon Ball anime scenic props...")
    for i, p in enumerate(PROP_SPECS):
        hi = p.renderer(p.wx1, p.hx1)
        hi = clean_edge_fade(hi, margin=14)
        im_x4 = clean_edge_fade(hi.resize((p.wx1 * 4, p.hx1 * 4), Image.Resampling.LANCZOS), margin=4)
        im_x3 = clean_edge_fade(hi.resize((p.wx1 * 3, p.hx1 * 3), Image.Resampling.LANCZOS), margin=3)
        im_x2 = clean_edge_fade(hi.resize((p.wx1 * 2, p.hx1 * 2), Image.Resampling.LANCZOS), margin=2)
        im_x1 = clean_edge_fade(hi.resize((p.wx1 * 1, p.hx1 * 1), Image.Resampling.LANCZOS), margin=1)
        trim_safety_check(im_x4, p.key)
        rendered_x4[p.key] = im_x4
        rendered_x1[p.key] = im_x1

        if not args.preview_only:
            img_id = args.img_base + i
            for base in (ROOT / "data" / "item_bg_temp", ROOT / "New" / "data" / "item_bg_temp"):
                for z, im in ((1, im_x1), (2, im_x2), (3, im_x3), (4, im_x4)):
                    zdir = base / f"x{z}"
                    zdir.mkdir(parents=True, exist_ok=True)
                    im.save(zdir / f"{img_id}.png", "PNG")
            if args.mirror_icon_base > 0:
                icon_id = args.mirror_icon_base + i
                for base in (ROOT / "data" / "icon", ROOT / "New" / "data" / "icon"):
                    for z, im in ((1, im_x1), (2, im_x2), (3, im_x3), (4, im_x4)):
                        zdir = base / f"x{z}"
                        zdir.mkdir(parents=True, exist_ok=True)
                        im.save(zdir / f"{icon_id}.png", "PNG")

    pdir = pathlib.Path(args.preview_dir)
    build_preview_png(rendered_x4, pdir / "map_ui_redesign_preview.png")
    build_studio_html(rendered_x1, rendered_x4, args.img_base, args.bg_base, pdir / "map_ui_studio.html")

    if not args.preview_only:
        write_sql(args.bg_base, args.img_base)
        write_map_binaries(args.bg_base)
        print("DONE exporting all sprites, SQL, and map binaries.")
    else:
        print("Preview-only complete (no repo asset/SQL/map files written yet).")


if __name__ == "__main__":
    main()
