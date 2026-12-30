# -*- coding: utf-8 -*-
"""Build 12 custom 8-frame animated DataEffect sprites (330..341),
extract classic eff_map.rar (0..110), generate eff_map files for all 14 new maps
(167,169,170,171,172,173,186,187,188,193,195,196,197,200), and render BOTH:
  - map_animations_preview.png
  - map197_ocean_and_drowning_studio.html

All binary outputs are written byte-identically to BOTH data/ and New/data/.
Never touches existing IDs 0..325, 31863-31864, 31870-31882, or item_bg_temp 500-531.
"""
from __future__ import annotations

import base64
import hashlib
import io
import math
import os
import pathlib
import shutil
import struct
import subprocess
import tempfile
from typing import Callable, Dict, List, Tuple

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = pathlib.Path(__file__).resolve().parents[1]
ARTIFACT_DIR = pathlib.Path(
    r"C:\Users\dangc\.gemini\antigravity\brain\5a7a8e59-a607-4d18-a7a3-e2b71cddfd4e"
)
FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\segoeuib.ttf")
if not FONT_BOLD.exists():
    FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\arialbd.ttf")
FONT_REG = pathlib.Path(r"C:\Windows\Fonts\segoeui.ttf")
if not FONT_REG.exists():
    FONT_REG = FONT_BOLD

OUT_ROOTS = [ROOT / "data", ROOT / "New" / "data"]
SS = 2  # draw at 2x of x4 (= 8x of x1) for ultra-crisp cel-shaded anti-aliasing
INK = (12, 18, 32, 255)


def load_font(size: int, bold: bool = True) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONT_BOLD if bold else FONT_REG), size)


def encode_data_effect_8frame(fw: int, fh: int, dx: int, dy: int) -> bytes:
    """Exact NRO 8-frame 4x2 atlas DataEffect binary format (175B)."""
    assert fw * 4 <= 255 and fh * 2 <= 255, f"atlas exceeds byte bounds: {fw*4}x{fh*2}"
    out = bytearray()
    out.append(8)
    for iid in range(8):
        col = iid % 4
        row = iid // 4
        out.extend(struct.pack(">BBBBB", iid, col * fw, row * fh, fw, fh))
    out.extend(struct.pack(">h", 8))
    for iid in range(8):
        out.append(1)
        out.extend(struct.pack(">hhB", dx, dy, iid))
    arr = []
    for iid in range(8):
        arr.extend([iid] * 5)
    out.extend(struct.pack(">h", len(arr)))
    for v in arr:
        out.extend(struct.pack(">h", v))
    out.extend(b"\x00\x00")
    assert len(out) == 175
    return bytes(out)


def encode_eff_map(entries: List[Tuple[str, str]]) -> bytes:
    """Big-endian short count + pairs of UTF strings (matches Zone.mapInfo)."""
    out = bytearray(struct.pack(">H", len(entries)))
    for k, v in entries:
        kb = k.encode("utf-8")
        vb = v.encode("utf-8")
        out.extend(struct.pack(">H", len(kb)))
        out.extend(kb)
        out.extend(struct.pack(">H", len(vb)))
        out.extend(vb)
    return bytes(out)


def enforce_safe_border(img: Image.Image, pad_px: int) -> Image.Image:
    """Hard-zero alpha outside safe inset so Unity bilinear sampling never bleeds UV seams."""
    w, h = img.size
    mask = Image.new("L", (w, h), 0)
    px = mask.load()
    feather = max(2, pad_px // 2)
    for y in range(pad_px, h - pad_px):
        dy = min(y - pad_px, (h - pad_px - 1) - y)
        ay = 1.0 if dy >= feather else (dy + 1) / (feather + 1)
        for x in range(pad_px, w - pad_px):
            dx = min(x - pad_px, (w - pad_px - 1) - x)
            ax = 1.0 if dx >= feather else (dx + 1) / (feather + 1)
            px[x, y] = int(255 * min(ax, ay))
    r, g, b, a = img.split()
    ap = a.load()
    mp = mask.load()
    for y in range(h):
        for x in range(w):
            ap[x, y] = (ap[x, y] * mp[x, y]) // 255
    return Image.merge("RGBA", (r, g, b, a))


def add_glow(canvas: Image.Image, draw_fn: Callable[[ImageDraw.ImageDraw], None], radius: float) -> None:
    gl = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    draw_fn(ImageDraw.Draw(gl))
    canvas.alpha_composite(gl.filter(ImageFilter.GaussianBlur(radius=radius)))


def draw_star4(d: ImageDraw.ImageDraw, cx: float, cy: float, r_out: float, r_in: float, fill: Tuple[int, ...]) -> None:
    pts = []
    for i in range(8):
        ang = -math.pi / 2 + i * math.pi / 4
        r = r_out if i % 2 == 0 else r_in
        pts.append((cx + math.cos(ang) * r, cy + math.sin(ang) * r))
    d.polygon(pts, fill=fill)


def draw_bubble(d: ImageDraw.ImageDraw, cx: float, cy: float, r: float, alpha: int = 230, tint=(180, 245, 255)) -> None:
    if r < 1.5:
        return
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(tint[0], tint[1], tint[2], int(alpha * 0.42)), outline=(230, 252, 255, alpha), width=max(2, int(r * 0.16)))
    # Crescent gloss
    hr = r * 0.34
    d.ellipse((cx - r * 0.48 - hr * 0.5, cy - r * 0.48 - hr * 0.5, cx - r * 0.48 + hr * 0.9, cy - r * 0.48 + hr * 0.9), fill=(255, 255, 255, min(255, alpha + 15)))


def draw_fish_sprite(
    canvas: Image.Image,
    cx: float,
    cy: float,
    scale: float,
    body_top: Tuple[int, int, int],
    body_bot: Tuple[int, int, int],
    fin_col: Tuple[int, int, int],
    stripe_col: Tuple[int, int, int],
    facing: int,
    phase: float,
) -> None:
    """Crisp Dragon Ball cel-shaded fish."""
    d = ImageDraw.Draw(canvas)
    s = scale
    f = facing  # +1 right, -1 left
    wag = math.sin(phase) * 7.5 * s
    ow = max(2, int(3.0 * s))

    # Tail fin (behind body)
    tail_pts = [
        (cx - f * 24 * s, cy),
        (cx - f * 46 * s, cy - 17 * s + wag * 0.8),
        (cx - f * 37 * s, cy + wag * 0.3),
        (cx - f * 46 * s, cy + 17 * s + wag * 0.8),
    ]
    d.polygon(tail_pts, fill=fin_col + (255,), outline=INK, width=ow)

    # Dorsal & ventral fins
    dorsal = [
        (cx - f * 12 * s, cy - 14 * s),
        (cx - f * 3 * s, cy - 28 * s + math.sin(phase + 0.8) * 2.5 * s),
        (cx + f * 12 * s, cy - 14 * s),
    ]
    d.polygon(dorsal, fill=fin_col + (255,), outline=INK, width=ow)
    ventral = [
        (cx - f * 8 * s, cy + 12 * s),
        (cx - f * 14 * s, cy + 23 * s),
        (cx + f * 4 * s, cy + 13 * s),
    ]
    d.polygon(ventral, fill=fin_col + (255,), outline=INK, width=ow)

    # Body oval
    rx, ry = 28 * s, 16 * s
    d.ellipse((cx - rx, cy - ry, cx + rx, cy + ry), fill=body_top + (255,), outline=INK, width=ow)
    # Lower belly highlight
    d.chord((cx - rx + ow, cy - ry + 6 * s, cx + rx - ow, cy + ry - ow), start=0, end=180, fill=body_bot + (255,))
    # Vertical anime stripes
    for sx_off in (-8, 4):
        sx = cx + f * sx_off * s
        d.line([(sx, cy - ry + ow + 1), (sx - f * 3 * s, cy + ry - ow - 1)], fill=stripe_col + (230,), width=max(2, int(4.5 * s)))
    # Top glossy specular rim
    d.arc((cx - rx + 6 * s, cy - ry + 3 * s, cx + rx - 6 * s, cy + 2 * s), start=200, end=340, fill=(255, 255, 240, 215), width=max(2, int(2.6 * s)))
    # Pectoral side fin
    pfin = [
        (cx + f * 2 * s, cy + 2 * s),
        (cx - f * 12 * s, cy + 10 * s + wag * 0.4),
        (cx - f * 10 * s, cy - 1 * s),
    ]
    d.polygon(pfin, fill=fin_col + (245,), outline=INK, width=max(2, int(2.0 * s)))
    # Eye
    ex, ey = cx + f * 15 * s, cy - 3 * s
    er = 5.5 * s
    d.ellipse((ex - er, ey - er, ex + er, ey + er), fill=(255, 255, 255, 255), outline=INK, width=max(2, int(2.0 * s)))
    pr = 2.7 * s
    d.ellipse((ex + f * 1.2 * s - pr, ey - pr, ex + f * 1.2 * s + pr, ey + pr), fill=(12, 16, 28, 255))
    d.ellipse((ex + f * 0.2 * s - 1.2 * s, ey - 2.3 * s, ex + f * 0.2 * s + 1.2 * s, ey - 0.1 * s), fill=(255, 255, 255, 255))
    # Cute mouth curve
    mx, my = cx + f * 24 * s, cy + 3 * s
    d.arc((mx - 5 * s, my - 3 * s, mx + 5 * s, my + 4 * s), start=10 if f > 0 else 100, end=140 if f > 0 else 200, fill=INK, width=max(2, int(2.0 * s)))


# ============================================================
# 12 CUSTOM 8-FRAME ANIMATED EFFECT RENDERERS (drawn at 2x of x4)
# ============================================================

def render_330_wave(fi: int, w: int, h: int) -> Image.Image:
    """Sóng Biển Ma Giới (x1: 62x32) — seamless rolling turquoise ocean wave ribbon."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    pad = 16

    def gl_fn(gd: ImageDraw.ImageDraw) -> None:
        pts = [(pad, h - 20)]
        for x in range(pad, w - pad + 1, 8):
            nx = (x - pad) / max(1, w - 2 * pad)
            y = h - 78 - 34 * (0.5 + 0.5 * math.sin(nx * 2.0 * math.pi - t))
            pts.append((x, y))
        pts.append((w - pad, h - 20))
        gd.polygon(pts, fill=(32, 210, 255, 110))
    add_glow(img, gl_fn, radius=10)

    # Smooth continuous ocean wave layers (no hard box outline on left/right/bottom)
    layers = [
        ((10, 92, 162, 215), 74, 34, 2.0, 1.3, None),
        ((20, 174, 232, 235), 56, 38, 2.0, 0.0, (238, 253, 255, 250)),
        ((76, 228, 255, 220), 34, 22, 3.0, -0.8, (255, 255, 255, 200)),
    ]
    for fill_col, base_h, amp, freq, phase_off, foam_col in layers:
        layer = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        pts = [(pad, h - 18)]
        crest = []
        for x in range(pad, w - pad + 1, 5):
            nx = (x - pad) / max(1, w - 2 * pad)
            wave = math.sin(nx * freq * math.pi - t + phase_off)
            curl = math.sin(nx * freq * 2.0 * math.pi - t * 2 + phase_off) * 0.18
            y = h - 22 - base_h - amp * (0.5 + 0.5 * (wave + curl))
            pts.append((x, y))
            crest.append((x, y))
        pts.append((w - pad, h - 18))
        ld.polygon(pts, fill=fill_col)
        if foam_col is not None and len(crest) > 2:
            ld.line(crest, fill=INK[:3] + (165,), width=10)
            ld.line(crest, fill=foam_col, width=7)
            for i in range(4, len(crest) - 4, 9):
                fx, fy = crest[i]
                br = 6 + 3 * math.sin(t + i * 0.5)
                ld.ellipse((fx - br, fy - br * 0.7, fx + br, fy + br * 0.5), fill=(250, 255, 255, 235))
        # Feather left/right/bottom edges smoothly so waves tile continuously
        r, g, b, a = layer.split()
        ap = a.load()
        for y in range(h):
            by_fade = 1.0 if y < h - 42 else max(0.0, (h - 18 - y) / 24.0)
            for x in range(w):
                if x < pad + 38:
                    bx_fade = max(0.0, (x - pad) / 38.0)
                elif x > w - pad - 38:
                    bx_fade = max(0.0, (w - pad - x) / 38.0)
                else:
                    bx_fade = 1.0
                ap[x, y] = int(ap[x, y] * bx_fade * by_fade)
        img.alpha_composite(Image.merge("RGBA", (r, g, b, a)))

    # Flying spray droplets above crests
    d = ImageDraw.Draw(img)
    for k in range(6):
        ph = (fi * 0.125 + k * 0.19) % 1.0
        sx = pad + 55 + k * 72 + math.sin(ph * math.pi) * 22
        sy = h - 122 - math.sin(ph * math.pi) * 52
        if 24 < sx < w - 24 and 22 < sy < h - 26:
            draw_bubble(d, sx, sy, 5 + 4 * (1 - ph), alpha=int(235 * (1 - ph * 0.5)))

    return img


def render_331_fish(fi: int, w: int, h: int) -> Image.Image:
    """Đàn Cá Biển Sâu (x1: 60x36) — 3 colorful swimming fish."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    cx, cy = w * 0.5, h * 0.5

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 170, cy - 88, cx + 170, cy + 88), fill=(56, 224, 255, 65))
    add_glow(img, gl, radius=12)

    # Trailing bubble trail
    d = ImageDraw.Draw(img)
    for k in range(4):
        bx = cx - 95 + k * 24 + math.sin(t + k) * 10
        by = cy - 42 + (k * 28) % 80 - math.sin(t + k * 1.3) * 8
        draw_bubble(d, bx, by, 5 + (k % 2) * 3, alpha=215)

    # Back small neon-blue fish
    draw_fish_sprite(
        img,
        cx - 72 + math.sin(t + 1.2) * 14,
        cy + 42 + math.cos(t + 1.2) * 10,
        scale=1.18,
        body_top=(46, 204, 255),
        body_bot=(170, 245, 255),
        fin_col=(255, 226, 78),
        stripe_col=(18, 92, 178),
        facing=1,
        phase=t * 2 + 1.0,
    )
    # Top small coral-pink fish
    draw_fish_sprite(
        img,
        cx - 18 + math.cos(t + 0.5) * 18,
        cy - 48 + math.sin(t + 0.5) * 9,
        scale=1.22,
        body_top=(255, 98, 148),
        body_bot=(255, 212, 224),
        fin_col=(255, 198, 62),
        stripe_col=(188, 36, 92),
        facing=1,
        phase=t * 2 + 2.4,
    )
    # Main hero golden-orange fish
    draw_fish_sprite(
        img,
        cx + 42 + math.sin(t) * 16,
        cy + 6 + math.cos(t) * 11,
        scale=1.92,
        body_top=(255, 148, 28),
        body_bot=(255, 236, 170),
        fin_col=(255, 86, 40),
        stripe_col=(255, 252, 238),
        facing=1,
        phase=t * 2,
    )
    return img


def render_332_shrimp(fi: int, w: int, h: int) -> Image.Image:
    """Tôm Hùm Biển Sâu (x1: 56x36) — coral-red darting shrimp/lobster with waving antennae."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    bob_x = math.sin(t) * 18
    bob_y = math.cos(t * 2) * 8
    cx, cy = w * 0.5 + bob_x, h * 0.52 + bob_y
    flex = math.sin(t * 2) * 11

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 125, cy - 66, cx + 125, cy + 66), fill=(255, 128, 72, 70))
    add_glow(img, gl, radius=10)

    d = ImageDraw.Draw(img)
    # Long graceful waving antennae
    for i, (ay_off, amp) in enumerate([(-18, 22), (-4, 14)]):
        pts = []
        for k in range(8):
            u = k / 7.0
            ax = cx + 68 + u * 86
            ay = cy - 16 + ay_off * u - u * u * 36 + math.sin(t * 2 + u * 4 + i) * amp * u
            pts.append((ax, ay))
        d.line(pts, fill=INK, width=9)
        d.line(pts, fill=(255, 212, 132, 255), width=4)

    # Tail fan
    tx, ty = cx - 96, cy + 12 + flex * 1.1
    for ang_deg in (-36, 0, 36):
        ang = math.radians(180 + ang_deg)
        p1 = (tx, ty)
        p2 = (tx + math.cos(ang - 0.35) * 42, ty + math.sin(ang - 0.35) * 28)
        p3 = (tx + math.cos(ang + 0.35) * 42, ty + math.sin(ang + 0.35) * 28)
        d.polygon([p1, p2, p3], fill=(238, 62, 54, 255), outline=INK, width=5)

    # Swimming legs
    for i in range(4):
        lx = cx - 54 + i * 28
        ly = cy + 18
        sw = math.sin(t * 2 + i * 0.9) * 10
        d.line([(lx, ly), (lx - 10 + sw, ly + 30), (lx - 2 + sw, ly + 44)], fill=INK, width=8)
        d.line([(lx, ly), (lx - 10 + sw, ly + 30), (lx - 2 + sw, ly + 44)], fill=(255, 138, 86, 255), width=4)

    # Segmented curved abdomen
    segs = [
        (cx - 72, cy + 6 + flex * 0.8, 22, 18),
        (cx - 46, cy - 4 + flex * 0.45, 26, 23),
        (cx - 18, cy - 12 + flex * 0.2, 30, 27),
        (cx + 12, cy - 14, 34, 31),
    ]
    for sx, sy, rx, ry in segs:
        d.ellipse((sx - rx, sy - ry, sx + rx, sy + ry), fill=(255, 92, 62, 255), outline=INK, width=6)
        d.chord((sx - rx + 6, sy - 2, sx + rx - 6, sy + ry - 4), start=0, end=180, fill=(255, 198, 138, 255))
        d.arc((sx - rx + 6, sy - ry + 6, sx + rx - 6, sy + 6), start=200, end=340, fill=(255, 240, 210, 230), width=4)

    # Head carapace + rostrum spike
    d.polygon([
        (cx + 22, cy - 38), (cx + 88, cy - 26), (cx + 68, cy - 6),
        (cx + 78, cy + 12), (cx + 18, cy + 16), (cx + 10, cy - 24),
    ], fill=(242, 68, 48, 255), outline=INK, width=6)
    d.arc((cx + 26, cy - 32, cx + 70, cy - 8), start=190, end=340, fill=(255, 235, 200, 220), width=4)

    # Front pincers / claws
    c_off = math.sin(t * 2) * 8
    d.line([(cx + 46, cy + 10), (cx + 78, cy + 28 + c_off), (cx + 104, cy + 18 + c_off)], fill=INK, width=10)
    d.line([(cx + 46, cy + 10), (cx + 78, cy + 28 + c_off), (cx + 104, cy + 18 + c_off)], fill=(255, 118, 72, 255), width=5)
    d.ellipse((cx + 92, cy + 4 + c_off, cx + 126, cy + 32 + c_off), fill=(255, 76, 52, 255), outline=INK, width=5)
    d.line([(cx + 108, cy + 18 + c_off), (cx + 124, cy + 14 + c_off)], fill=INK, width=4)

    # Cute anime eye on stalk
    ex, ey = cx + 62, cy - 24
    d.ellipse((ex - 9, ey - 9, ex + 9, ey + 9), fill=(255, 255, 255, 255), outline=INK, width=4)
    d.ellipse((ex - 2, ey - 5, ex + 7, ey + 4), fill=INK)
    d.ellipse((ex + 1, ey - 4, ex + 4, ey - 1), fill=(255, 255, 255, 255))

    # Tiny dart bubbles behind tail
    for k in range(2):
        draw_bubble(d, tx - 30 - k * 24, ty - 16 + k * 22 - fi * 2 % 16, 7 - k * 2, alpha=210)

    return img


def render_333_crab(fi: int, w: int, h: int) -> Image.Image:
    """Cua Đáy Biển (x1: 54x36) — crimson-orange crab scuttling with snapping claws."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    scuttle = math.sin(t) * 20
    cx, cy = w * 0.5 + scuttle, h * 0.62 + abs(math.sin(t * 2)) * -7
    snap = abs(math.sin(t * 2)) * 16

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 110, cy - 42, cx + 110, cy + 56), fill=(255, 110, 48, 65))
    add_glow(img, gl, radius=10)

    d = ImageDraw.Draw(img)
    # Subtle seabed shadow ellipse
    d.ellipse((cx - 88, h - 54, cx + 88, h - 30), fill=(8, 22, 42, 130))

    # 3 pairs of scuttling legs
    for side in (-1, 1):
        for i in range(3):
            step = math.sin(t * 2 + i * 1.4 + (0 if side > 0 else math.pi)) * 10
            bx = cx + side * (44 + i * 12)
            by = cy + 6 + i * 8
            kx = cx + side * (86 + i * 14)
            ky = cy - 4 + i * 14 + step * 0.6
            fx = cx + side * (102 + i * 14) + step * 0.4
            fy = h - 42 + step * 0.3
            pts = [(bx, by), (kx, ky), (fx, min(h - 34, fy))]
            d.line(pts, fill=INK, width=13)
            d.line(pts, fill=(238, 72, 42, 255), width=6)

    # Raised big snapping claws!
    for side in (-1, 1):
        lift = math.sin(t * 2 + (0 if side < 0 else 1.5)) * 12
        sx, sy = cx + side * 48, cy - 18
        ex, ey = cx + side * 86, cy - 46 + lift
        d.line([(sx, sy), (ex, ey)], fill=INK, width=15)
        d.line([(sx, sy), (ex, ey)], fill=(255, 96, 48, 255), width=8)
        # Claw pincers
        ccx, ccy = cx + side * 90, cy - 68 + lift
        d.pieslice((ccx - 30, ccy - 28, ccx + 30, ccy + 28), start=300 - snap if side > 0 else 200 - snap, end=240 - snap if side > 0 else 140 - snap, fill=(255, 72, 38, 255), outline=INK, width=6)
        d.ellipse((ccx - 12, ccy - 16, ccx + 4, ccy - 4), fill=(255, 224, 152, 180))

    # Wide rounded shell
    d.ellipse((cx - 72, cy - 36, cx + 72, cy + 44), fill=(246, 76, 42, 255), outline=INK, width=7)
    d.chord((cx - 64, cy + 2, cx + 64, cy + 38), start=0, end=180, fill=(255, 198, 128, 255))
    # Shell shine & cute shell ridges
    d.arc((cx - 48, cy - 26, cx + 48, cy + 8), start=200, end=340, fill=(255, 232, 186, 235), width=6)
    d.line([(cx - 18, cy - 14), (cx, cy - 24), (cx + 18, cy - 14)], fill=(178, 32, 24, 210), width=4)

    # Tall goofy eyes on stalks
    for side in (-1, 1):
        ex, ey = cx + side * 24, cy - 48
        d.line([(cx + side * 20, cy - 30), (ex, ey)], fill=INK, width=9)
        d.line([(cx + side * 20, cy - 30), (ex, ey)], fill=(246, 76, 42, 255), width=4)
        d.ellipse((ex - 12, ey - 12, ex + 12, ey + 12), fill=(255, 255, 255, 255), outline=INK, width=5)
        d.ellipse((ex - 5, ey - 5, ex + 5, ey + 5), fill=INK)
        d.ellipse((ex - 3, ey - 5, ex + 1, ey - 1), fill=(255, 255, 255, 255))

    # Happy grin
    d.arc((cx - 18, cy - 2, cx + 18, cy + 16), start=15, end=165, fill=INK, width=4)
    return img


def render_334_squid(fi: int, w: int, h: int) -> Image.Image:
    """Mực Phát Quang Ma Giới (x1: 52x44) — glowing violet-cyan squid pulsing upward."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    pulse = math.sin(t)
    cx, cy = w * 0.5, h * 0.44 - pulse * 20
    sq_w = 1.0 - pulse * 0.12
    sq_h = 1.0 + pulse * 0.10

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 108, cy - 110, cx + 108, cy + 118), fill=(116, 224, 255, 85))
        gd.ellipse((cx - 72, cy - 90, cx + 72, cy + 36), fill=(216, 98, 255, 110))
    add_glow(img, gl, radius=14)

    d = ImageDraw.Draw(img)

    # Flowing undulating tentacles (drawn first behind head)
    tent_defs = [(-44, 128, 0.0), (-22, 112, 0.9), (0, 122, 1.8), (22, 112, 2.7), (44, 128, 3.6)]
    for tx_off, length, ph_off in tent_defs:
        pts = []
        for k in range(10):
            u = k / 9.0
            px = cx + tx_off * (0.7 + 0.55 * u) + math.sin(t * 2 - u * 4.2 + ph_off) * (18 * u)
            py = cy + 36 + u * length
            pts.append((px, py))
        d.line(pts, fill=INK, width=16)
        col = (146, 86, 246, 255) if abs(tx_off) > 20 else (68, 214, 255, 255)
        d.line(pts, fill=col, width=9)
        d.line(pts, fill=(210, 248, 255, 180), width=3)

    # Side triangular fins
    for side in (-1, 1):
        flap = math.sin(t + 0.4) * 10
        d.polygon([
            (cx + side * 46 * sq_w, cy - 42),
            (cx + side * (98 + flap), cy - 66),
            (cx + side * 56 * sq_w, cy - 8),
        ], fill=(82, 218, 255, 240), outline=INK, width=6)

    # Mantle bell body
    mw, mh = 58 * sq_w, 84 * sq_h
    bell = [
        (cx, cy - mh * 1.18),
        (cx + mw * 0.95, cy - mh * 0.35),
        (cx + mw * 0.85, cy + 44),
        (cx - mw * 0.85, cy + 44),
        (cx - mw * 0.95, cy - mh * 0.35),
    ]
    d.polygon(bell, fill=(148, 62, 238, 255), outline=INK, width=7)
    # Bioluminescent cyan-pink inner dome
    d.ellipse((cx - mw * 0.62, cy - mh * 0.82, cx + mw * 0.62, cy + 12), fill=(192, 108, 255, 220))
    # Glowing diamond spots
    for sx, sy, sr in [(0, -48, 12), (-24, -18, 8), (24, -18, 8)]:
        draw_star4(d, cx + sx, cy + sy, sr * (1.0 + 0.15 * pulse), sr * 0.38, (142, 252, 255, 250))

    # Expressive luminous anime eyes
    for side in (-1, 1):
        ex, ey = cx + side * 22, cy + 18
        d.ellipse((ex - 13, ey - 14, ex + 13, ey + 14), fill=(255, 255, 255, 255), outline=INK, width=5)
        d.ellipse((ex - 6, ey - 7, ex + 6, ey + 7), fill=(20, 218, 255, 255))
        d.ellipse((ex - 3, ey - 4, ex + 3, ey + 4), fill=INK)
        d.ellipse((ex - 5, ey - 8, ex + 1, ey - 2), fill=(255, 255, 255, 255))

    return img


def render_335_bubbles(fi: int, w: int, h: int) -> Image.Image:
    """Luồng Bọt Khí Đáy Biển (x1: 36x60) — rising shimmering oxygen bubble column."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    cx = w * 0.5

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 72, 48, cx + 72, h - 42), fill=(96, 232, 255, 60))
    add_glow(img, gl, radius=10)

    d = ImageDraw.Draw(img)
    specs = [
        (0.00, -14, 18), (0.14, 16, 12), (0.28, -4, 22), (0.43, 22, 15),
        (0.57, -22, 14), (0.71, 6, 20), (0.85, -10, 11), (0.94, 18, 17),
    ]
    for base_u, x_off, br in specs:
        u = (base_u + fi / 8.0) % 1.0
        by = (h - 52) - u * (h - 104)
        bx = cx + x_off + math.sin(u * 4.5 * math.pi + x_off * 0.2) * 18
        fade = math.sin(u * math.pi) ** 0.45
        alpha = int(245 * fade)
        r = br * (0.72 + 0.45 * u)
        draw_bubble(d, bx, by, r, alpha=alpha, tint=(150, 245, 255))
        if int(u * 8) % 3 == 0 and alpha > 120:
            draw_star4(d, bx + r * 0.7, by - r * 0.7, 7, 2.2, (235, 255, 255, alpha))
    return img


def flame_poly(cx: float, by: float, width: float, height: float, t: float, phase: float = 0.0) -> List[Tuple[float, float]]:
    """Curved organic flickering anime flame silhouette."""
    left = []
    right = []
    steps = 12
    for i in range(steps + 1):
        u = i / steps
        # Tear-drop width envelope with gentle licking wave
        env = math.sin(u * math.pi) ** 0.62 * (1.0 - 0.55 * (u ** 1.6))
        sway = math.sin(t * 2 + u * 4.2 + phase) * width * 0.24 * u
        y = by - u * height
        lx = cx - width * 0.5 * env + sway - math.sin(u * 6.0 - t * 2) * width * 0.08 * (1 - u * 0.4)
        rx = cx + width * 0.5 * env + sway + math.cos(u * 5.2 - t * 2) * width * 0.08 * (1 - u * 0.4)
        left.append((lx, y))
        right.append((rx, y))
    return left + list(reversed(right))


def render_336_flame(fi: int, w: int, h: int) -> Image.Image:
    """Ngọn Lửa Linh Khí (x1: 44x56) — organic swirling arcane cyan-gold flame & sparks."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    cx, by = w * 0.5, h - 50

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 115, by - 270, cx + 115, by + 20), fill=(48, 212, 255, 118))
        gd.ellipse((cx - 68, by - 195, cx + 68, by + 12), fill=(255, 218, 76, 98))
    add_glow(img, gl, radius=16)

    d = ImageDraw.Draw(img)
    # Side flame tongues
    for side, ph, ht in [(-34, 1.1, 165), (34, 2.7, 175)]:
        d.polygon(flame_poly(cx + side, by - 10, 56, ht, t, ph), fill=(26, 168, 255, 230), outline=INK, width=5)
    # Main curved cyan flame
    d.polygon(flame_poly(cx, by, 148, 290, t, 0.0), fill=(36, 198, 255, 250), outline=INK, width=6)
    # Mid golden core
    d.polygon(flame_poly(cx, by - 4, 96, 218, t, 0.6), fill=(255, 216, 72, 250))
    # White-hot heart
    d.polygon(flame_poly(cx, by - 8, 52, 134, t, 1.2), fill=(255, 255, 230, 255))

    # Rising sparks
    for k in range(6):
        u = (k * 0.17 + fi / 8.0) % 1.0
        sx = cx + math.sin(t + k * 2.1) * 66
        sy = by - 78 - u * 245
        sr = 8 * (1.0 - u * 0.45)
        draw_star4(d, sx, sy, sr, sr * 0.30, (255, 250, 198, int(255 * (1 - u * 0.55))))
    return img


def render_337_hakai(fi: int, w: int, h: int) -> Image.Image:
    """Vòng Xoáy Lõi Hủy Diệt U6 (x1: 58x58) — rotating purple-magenta Hakai vortex."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    cx, cy = w * 0.5, h * 0.5

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 170, cy - 170, cx + 170, cy + 170), fill=(186, 42, 255, 115))
        gd.ellipse((cx - 95, cy - 95, cx + 95, cy + 95), fill=(255, 92, 238, 130))
    add_glow(img, gl, radius=18)

    d = ImageDraw.Draw(img)
    # 3 rotating spiral crescent ribbons
    for i in range(3):
        a0 = t + i * (2 * math.pi / 3)
        pts = []
        for k in range(16):
            u = k / 15.0
            r = 160 - u * 110
            a = a0 + u * 2.2
            pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
        d.line(pts, fill=INK, width=22)
        d.line(pts, fill=(178, 52, 255, 245), width=14)
        d.line(pts, fill=(255, 152, 255, 255), width=5)

    # Central Hakai orb
    pulse = 1.0 + 0.08 * math.sin(t * 2)
    r_orb = 58 * pulse
    d.ellipse((cx - r_orb, cy - r_orb, cx + r_orb, cy + r_orb), fill=(64, 14, 118, 255), outline=(255, 128, 255, 255), width=7)
    d.ellipse((cx - r_orb * 0.58, cy - r_orb * 0.58, cx + r_orb * 0.58, cy + r_orb * 0.58), fill=(255, 212, 255, 255))

    # Orbiting energy lightning diamonds
    for i in range(4):
        a = -t * 1.5 + i * math.pi / 2
        px, py = cx + math.cos(a) * 145, cy + math.sin(a) * 145
        draw_star4(d, px, py, 16, 5, (255, 198, 255, 255))
    return img


def render_338_lava(fi: int, w: int, h: int) -> Image.Image:
    """Cột Dung Nham Phun Trào (x1: 50x60) — bubbling magma geyser with flying molten drops."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    cx, by = w * 0.5, h - 48
    erupt = 0.72 + 0.28 * math.sin(t * 2)

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 115, by - 310 * erupt, cx + 115, by + 18), fill=(255, 96, 18, 125))
    add_glow(img, gl, radius=16)

    d = ImageDraw.Draw(img)
    # Dark obsidian crater lip
    d.polygon([
        (cx - 88, by + 8), (cx - 64, by - 38), (cx - 28, by - 22),
        (cx + 28, by - 22), (cx + 64, by - 38), (cx + 88, by + 8),
    ], fill=(42, 26, 30, 255), outline=INK, width=6)

    # Outer molten crimson column
    ph = 290 * erupt
    sw = math.sin(t) * 16
    col_pts = [
        (cx - 46, by - 20), (cx - 58, by - 110), (cx - 72 + sw, by - ph + 45),
        (cx - 32 + sw, by - ph - 12), (cx + 32 + sw, by - ph - 8),
        (cx + 72 + sw, by - ph + 45), (cx + 58, by - 110), (cx + 46, by - 20),
    ]
    d.polygon(col_pts, fill=(238, 62, 20, 250), outline=INK, width=6)

    # Inner bright orange & yellow core
    mid = [
        (cx - 28, by - 22), (cx - 36, by - 108), (cx + sw * 0.8, by - ph + 28),
        (cx + 36, by - 108), (cx + 28, by - 22),
    ]
    d.polygon(mid, fill=(255, 168, 32, 250))
    inner = [
        (cx - 14, by - 24), (cx - 16, by - 88), (cx + sw * 0.5, by - ph + 86),
        (cx + 16, by - 88), (cx + 14, by - 24),
    ]
    d.polygon(inner, fill=(255, 246, 178, 255))

    # Splattering lava droplets arcing out
    for k in range(6):
        side = -1 if k % 2 == 0 else 1
        u = ((k * 0.19 + fi / 8.0) % 1.0)
        dx = side * (24 + u * (95 + (k % 3) * 12))
        dy = by - 120 - math.sin(u * math.pi) * (205 - (k % 3) * 28)
        r = 12 - u * 5
        d.ellipse((cx + dx - r, dy - r, cx + dx + r, dy + r), fill=(255, 192, 42, 255), outline=INK, width=4)
    return img


def render_339_ghost_bats(fi: int, w: int, h: int) -> Image.Image:
    """Ma Hỏa & Dơi Ma Giới (x1: 56x52) — curved emerald-violet soul flame + 2 fluttering demon bats."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    cx, by = w * 0.5, h - 52

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 118, by - 245, cx + 118, by + 20), fill=(68, 255, 186, 112))
        gd.ellipse((cx - 72, by - 185, cx + 72, by + 12), fill=(182, 92, 255, 92))
    add_glow(img, gl, radius=15)

    d = ImageDraw.Draw(img)
    # Organic eerie emerald-violet soul flames
    d.polygon(flame_poly(cx - 38, by - 6, 56, 145, t, 1.5), fill=(154, 72, 242, 225), outline=INK, width=5)
    d.polygon(flame_poly(cx + 38, by - 6, 56, 152, t, 3.0), fill=(154, 72, 242, 225), outline=INK, width=5)
    d.polygon(flame_poly(cx, by, 146, 250, t, 0.0), fill=(46, 226, 168, 245), outline=INK, width=6)
    d.polygon(flame_poly(cx, by - 4, 82, 168, t, 0.8), fill=(214, 255, 240, 255))

    # 2 fuller fluttering demon bats circling above
    for idx, (ox, oy, sc) in enumerate([(-112, -214, 1.15), (108, -242, 0.98)]):
        bx = cx + ox + math.sin(t + idx * 2.5) * 24
        by_b = by + oy + math.cos(t * 2 + idx) * 18
        flap = math.sin(t * 2 + idx * 1.4) * 24 * sc
        wing_pts = [
            (bx - 10 * sc, by_b - 6 * sc),
            (bx - 36 * sc, by_b - 30 * sc + flap),
            (bx - 56 * sc, by_b - 6 * sc + flap * 1.1),
            (bx - 38 * sc, by_b + 16 * sc + flap * 0.5),
            (bx - 18 * sc, by_b + 6 * sc),
            (bx, by_b + 18 * sc),
            (bx + 18 * sc, by_b + 6 * sc),
            (bx + 38 * sc, by_b + 16 * sc + flap * 0.5),
            (bx + 56 * sc, by_b - 6 * sc + flap * 1.1),
            (bx + 36 * sc, by_b - 30 * sc + flap),
            (bx + 10 * sc, by_b - 6 * sc),
        ]
        d.polygon(wing_pts, fill=(46, 22, 78, 255), outline=(210, 108, 255, 255), width=5)
        d.ellipse((bx - 14 * sc, by_b - 14 * sc, bx + 14 * sc, by_b + 12 * sc), fill=(62, 28, 98, 255), outline=INK, width=3)
        d.ellipse((bx - 7 * sc, by_b - 4 * sc, bx - 2 * sc, by_b + 2 * sc), fill=(255, 92, 128, 255))
        d.ellipse((bx + 2 * sc, by_b - 4 * sc, bx + 7 * sc, by_b + 2 * sc), fill=(255, 92, 128, 255))
    return img


def render_340_choking(fi: int, w: int, h: int) -> Image.Image:
    """Sặc Nước / Thiếu Oxy (Mốc 26%–50%, x1: 48x54) — frantic air bubbles & splash droplets."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    cx, cy = w * 0.5, h * 0.56

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 122, cy - 130, cx + 122, cy + 100), fill=(48, 198, 255, 88))
    add_glow(img, gl, radius=13)

    d = ImageDraw.Draw(img)
    # Subtle water warning halo arc around character head
    a_start = (fi * 35) % 360
    d.arc((cx - 102, cy - 110, cx + 102, cy + 72), start=a_start, end=a_start + 135, fill=(108, 232, 255, 220), width=10)
    d.arc((cx - 102, cy - 110, cx + 102, cy + 72), start=(a_start + 185) % 360, end=(a_start + 305) % 360, fill=(255, 212, 72, 200), width=7)

    # Bursting frantically rising bubbles
    b_defs = [
        (0.00, -52, 20), (0.16, 48, 18), (0.31, -22, 26), (0.48, 26, 22),
        (0.62, -68, 15), (0.76, 66, 16), (0.89, 2, 24),
    ]
    for base_u, x_off, br in b_defs:
        u = (base_u + fi / 8.0) % 1.0
        bx = cx + x_off + math.sin(t + x_off * 0.1) * 14
        by = (cy + 88) - u * 230
        alpha = int(250 * (math.sin(u * math.pi) ** 0.45))
        draw_bubble(d, bx, by, br * (0.8 + 0.35 * u), alpha=alpha, tint=(145, 242, 255))

    # Amber/cyan warning exclamation teardrop above
    pulse = 1.0 + 0.16 * math.sin(t * 2)
    ex, ey = cx, cy - 134
    r = 18 * pulse
    d.ellipse((ex - r, ey - r, ex + r, ey + r), fill=(255, 198, 42, 245), outline=INK, width=5)
    d.line([(ex, ey - r * 0.52), (ex, ey + r * 0.18)], fill=INK, width=6)
    d.ellipse((ex - 3.5, ey + r * 0.32, ex + 3.5, ey + r * 0.62), fill=INK)
    return img


def render_341_drowning(fi: int, w: int, h: int) -> Image.Image:
    """Ngạt Nước Nguy Kịch (Mốc 0%–25%, x1: 56x58) — swirling dark-blue vortex + choking bubbles + danger pulse."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    t = fi / 8.0 * 2.0 * math.pi
    cx, cy = w * 0.5, h * 0.54
    pulse = 0.5 + 0.5 * math.sin(t * 2)

    def gl(gd: ImageDraw.ImageDraw) -> None:
        gd.ellipse((cx - 175, cy - 170, cx + 175, cy + 165), fill=(16, 108, 255, 115))
        gd.ellipse((cx - 122, cy - 120, cx + 122, cy + 120), fill=(255, 48, 72, int(65 + 75 * pulse)))
    add_glow(img, gl, radius=18)

    d = ImageDraw.Draw(img)
    # Swirling dark-ocean choking vortex rings
    for i in range(4):
        a0 = -t * 1.4 + i * math.pi / 2
        pts = []
        for k in range(14):
            u = k / 13.0
            r = 152 - u * 80
            a = a0 + u * 2.0
            pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r * 0.88))
        d.line(pts, fill=INK, width=20)
        d.line(pts, fill=(18, 128, 255, 240), width=12)
        d.line(pts, fill=(148, 242, 255, 245), width=4)

    # Crimson danger pulsing outer ring
    rr = 148 + pulse * 14
    d.ellipse((cx - rr, cy - rr * 0.9, cx + rr, cy + rr * 0.9), outline=(255, 56, 82, int(130 + 115 * pulse)), width=8)

    # Heavy choking bubbles exploding outward & up
    for k in range(9):
        u = ((k * 0.11 + fi / 8.0) % 1.0)
        ang = k * 0.72 + t * 0.5
        bx = cx + math.cos(ang) * (54 + u * 72)
        by = cy + 64 - u * 206
        if 34 < bx < w - 34 and 34 < by < h - 34:
            draw_bubble(d, bx, by, 13 + (k % 3) * 6, alpha=int(245 * (1 - u * 0.35)), tint=(168, 242, 255))

    # Flashing crimson "!" warning badge at top
    ey = cy - 134 - pulse * 6
    d.polygon([
        (cx, ey - 32), (cx + 30, ey + 20), (cx - 30, ey + 20),
    ], fill=(255, 52, 68, 255), outline=INK, width=6)
    d.line([(cx, ey - 14), (cx, ey + 4)], fill=(255, 255, 255, 255), width=7)
    d.ellipse((cx - 4, ey + 8, cx + 4, ey + 15), fill=(255, 255, 255, 255))
    return img


# Effect specs: (id, name, fw_x1, fh_x1, dx_x1, dy_x1, renderer)
EFFECT_SPECS: List[Tuple[int, str, int, int, int, int, Callable[[int, int, int], Image.Image]]] = [
    (330, "Sóng Biển Ma Giới", 62, 32, -31, -24, render_330_wave),
    (331, "Đàn Cá Biển Sâu", 60, 36, -30, -18, render_331_fish),
    (332, "Tôm Hùm Biển Sâu", 56, 36, -28, -18, render_332_shrimp),
    (333, "Cua Đáy Biển", 54, 36, -27, -30, render_333_crab),
    (334, "Mực Phát Quang", 52, 44, -26, -22, render_334_squid),
    (335, "Bọt Khí Đáy Biển", 36, 60, -18, -56, render_335_bubbles),
    (336, "Ngọn Lửa Linh Khí", 44, 56, -22, -50, render_336_flame),
    (337, "Lõi Hủy Diệt U6", 58, 58, -29, -29, render_337_hakai),
    (338, "Dung Nham Phun", 50, 60, -25, -54, render_338_lava),
    (339, "Ma Hỏa & Dơi", 56, 52, -28, -46, render_339_ghost_bats),
    (340, "Sặc Nước (26-50%)", 48, 54, -24, -66, render_340_choking),
    (341, "Ngạt Nước (0-25%)", 56, 58, -28, -68, render_341_drowning),
]


def extract_classic_eff_maps() -> int:
    rar_path = ROOT / "data" / "map" / "eff_map" / "eff_map.rar"
    assert rar_path.is_file(), f"Missing {rar_path}"
    extracted = 0
    with tempfile.TemporaryDirectory() as td:
        subprocess.run(["tar", "-xf", str(rar_path), "-C", td], check=True)
        for name in sorted(os.listdir(td), key=lambda x: (not x.isdigit(), int(x) if x.isdigit() else x)):
            src = pathlib.Path(td) / name
            if not src.is_file():
                continue
            raw = src.read_bytes()
            for root in OUT_ROOTS:
                dst_dir = root / "map" / "eff_map"
                dst_dir.mkdir(parents=True, exist_ok=True)
                (dst_dir / name).write_bytes(raw)
            extracted += 1
    return extracted


def build_all_effects() -> Dict[int, List[Image.Image]]:
    preview_frames: Dict[int, List[Image.Image]] = {}
    for eid, name, fw1, fh1, dx1, dy1, fn in EFFECT_SPECS:
        data_bytes = encode_data_effect_8frame(fw1, fh1, dx1, dy1)
        for root in OUT_ROOTS:
            ed = root / "effdata"
            ed.mkdir(parents=True, exist_ok=True)
            (ed / f"DataEffect_{eid}").write_bytes(data_bytes)

        fw4, fh4 = fw1 * 4, fh1 * 4
        sheet_x4 = Image.new("RGBA", (fw4 * 4, fh4 * 2), (0, 0, 0, 0))
        frames_x4: List[Image.Image] = []
        for fi in range(8):
            hi = fn(fi, fw4 * SS, fh4 * SS)
            f4 = hi.resize((fw4, fh4), Image.Resampling.LANCZOS)
            f4 = enforce_safe_border(f4, pad_px=8)
            frames_x4.append(f4)
            sheet_x4.paste(f4, ((fi % 4) * fw4, (fi // 4) * fh4))
        preview_frames[eid] = frames_x4

        for zoom in (4, 3, 2, 1):
            if zoom == 4:
                out_img = sheet_x4
            else:
                out_img = sheet_x4.resize((fw1 * zoom * 4, fh1 * zoom * 2), Image.Resampling.LANCZOS)
            buf = io.BytesIO()
            out_img.save(buf, format="PNG", optimize=True)
            png_bytes = buf.getvalue()
            for root in OUT_ROOTS:
                od = root / "effect" / f"x{zoom}"
                od.mkdir(parents=True, exist_ok=True)
                (od / f"ImgEffect_{eid}.png").write_bytes(png_bytes)
        print(f"  Built DataEffect_{eid} ({name}): x1={fw1}x{fh1}, x4={fw4*4}x{fh4*2}, data={len(data_bytes)}B")
    return preview_frames


def build_new_eff_maps() -> Dict[int, List[Tuple[str, str]]]:
    """Generate eff_map binary files for all 14 new maps based on actual geometry."""
    layouts: Dict[int, List[Tuple[str, str]]] = {
        # Tháp Vô Tận (6 maps)
        167: [  # 720x480, ground y=312
            ("beff", "13"),
            ("eff", "336.2.150.312"),
            ("eff", "336.2.570.312"),
            ("eff", "336.3.360.296.-1.2"),
        ],
        169: [  # 1248x576, ground y=384
            ("beff", "13"),
            ("eff", "336.2.210.384"),
            ("eff", "336.2.620.384"),
            ("eff", "336.2.1030.384"),
        ],
        170: [  # 960x480, ground y=288/336
            ("beff", "6"),
            ("eff", "336.2.180.288"),
            ("eff", "336.2.500.336"),
            ("eff", "336.2.790.288"),
        ],
        171: [  # 1680x528, ground y=384
            ("beff", "11"),
            ("eff", "337.2.360.280"),
            ("eff", "336.2.640.384"),
            ("eff", "337.2.980.272"),
            ("eff", "336.2.1320.384"),
        ],
        172: [  # 1680x576, ground y=384
            ("beff", "11"),
            ("eff", "336.2.220.384"),
            ("eff", "336.2.600.384"),
            ("eff", "336.2.1020.384"),
            ("eff", "336.2.1420.384"),
        ],
        173: [  # 1680x528, Boss throne
            ("beff", "6"),
            ("eff", "336.2.340.360"),
            ("eff", "337.2.840.232"),
            ("eff", "336.2.1340.360"),
            ("eff", "337.3.520.280"),
            ("eff", "337.3.1160.280"),
        ],
        # Bang Chiến (3 maps)
        186: [  # 1248x480, ground y=336 (Trái Đất)
            ("beff", "13"),
            ("beff", "14"),
            ("eff", "1.2.320.300.-1.180.0.55.90"),
            ("eff", "1.2.920.300.-1.180.0.55.90"),
            ("eff", "336.2.624.336"),
        ],
        187: [  # 1248x480, ground y=264 (Namếc)
            ("beff", "2"),
            ("eff", "336.2.260.264"),
            ("eff", "336.2.624.264"),
            ("eff", "336.2.980.264"),
        ],
        188: [  # 1248x504, ground y=312 (Xayda)
            ("beff", "6"),
            ("eff", "336.2.240.312"),
            ("eff", "336.2.624.312"),
            ("eff", "336.2.1000.312"),
            ("eff", "338.2.430.312"),
            ("eff", "338.2.820.312"),
        ],
        # Vũ Trụ 6 & Ma Giới
        193: [  # 1680x504, Lõi Hủy Diệt U6
            ("beff", "6"),
            ("eff", "337.2.290.248"),
            ("eff", "337.2.680.236"),
            ("eff", "337.2.1060.248"),
            ("eff", "337.2.1420.236"),
        ],
        195: [  # 1680x480, Địa Ngục Dung Nham
            ("beff", "6"),
            ("eff", "338.2.210.336"),
            ("eff", "338.2.520.336"),
            ("eff", "338.2.880.336"),
            ("eff", "338.2.1210.336"),
            ("eff", "338.2.1500.336"),
        ],
        196: [  # 1440x600, Lâu Đài Ma Vương
            ("beff", "11"),
            ("eff", "339.2.240.432"),
            ("eff", "338.2.490.432"),
            ("eff", "339.2.740.432"),
            ("eff", "338.2.990.432"),
            ("eff", "339.2.1230.432"),
        ],
        # MAP 197: VỰC BĂNG & BIỂN SÂU MA GIỚI (1680x576, shelf y<=384, seabed y=408..432)
        197: [
            ("beff", "11"),
            # Rolling ocean waves across surface/mid-water
            ("eff", "330.3.160.408"),
            ("eff", "330.3.410.408"),
            ("eff", "330.3.660.408"),
            ("eff", "330.3.910.408"),
            ("eff", "330.3.1160.408"),
            ("eff", "330.3.1410.408"),
            ("eff", "330.3.1580.408"),
            # Classic ocean foam accents
            ("eff", "4.3.290.412.-1.35"),
            ("eff", "4.3.780.412.-1.40"),
            ("eff", "4.3.1280.412.-1.30"),
            # Swimming fish schools
            ("eff", "331.2.260.340"),
            ("eff", "331.3.560.376"),
            ("eff", "331.2.860.332"),
            ("eff", "331.3.1180.372"),
            ("eff", "331.2.1480.344"),
            # Swimming deep-sea shrimp / lobsters
            ("eff", "332.2.390.396"),
            ("eff", "332.2.940.398"),
            ("eff", "332.2.1350.392"),
            # Scuttling seabed crabs
            ("eff", "333.2.280.408"),
            ("eff", "333.2.720.408"),
            ("eff", "333.2.1210.408"),
            ("eff", "333.2.1520.408"),
            # Bioluminescent squids
            ("eff", "334.2.500.348"),
            ("eff", "334.2.1060.352"),
            ("eff", "334.2.1420.340"),
            # Rising oxygen bubble streams from seabed vents
            ("eff", "335.3.190.412"),
            ("eff", "335.3.620.412"),
            ("eff", "335.3.860.412"),
            ("eff", "335.3.1150.412"),
            ("eff", "335.3.1490.412"),
        ],
        200: [  # 960x480, Cung Điện Tối Thượng
            ("beff", "13"),
            ("eff", "336.2.210.288"),
            ("eff", "336.2.480.336"),
            ("eff", "336.2.750.288"),
        ],
    }

    for mid, entries in layouts.items():
        raw = encode_eff_map(entries)
        for root in OUT_ROOTS:
            d = root / "map" / "eff_map"
            d.mkdir(parents=True, exist_ok=True)
            (d / str(mid)).write_bytes(raw)
    print(f"  Generated eff_map for {len(layouts)} new maps (Map 197 has {len(layouts[197])} ambient entries!)")
    return layouts


def draw_mock_character(d: ImageDraw.ImageDraw, cx: int, cy: int) -> None:
    """Simple chibi Dragon Ball silhouette hero for drowning effect demo."""
    # Gi & boots
    d.rounded_rectangle((cx - 18, cy + 6, cx + 18, cy + 40), radius=8, fill=(238, 118, 28, 255), outline=INK, width=3)
    d.rectangle((cx - 18, cy + 16, cx + 18, cy + 24), fill=(32, 92, 212, 255), outline=INK, width=2)
    d.ellipse((cx - 16, cy + 36, cx - 2, cy + 48), fill=(34, 86, 198, 255), outline=INK, width=2)
    d.ellipse((cx + 2, cy + 36, cx + 16, cy + 48), fill=(34, 86, 198, 255), outline=INK, width=2)
    # Head
    d.ellipse((cx - 18, cy - 28, cx + 18, cy + 8), fill=(255, 212, 178, 255), outline=INK, width=3)
    # Spiky hair
    d.polygon([
        (cx - 22, cy - 10), (cx - 32, cy - 24), (cx - 16, cy - 24), (cx - 18, cy - 42),
        (cx - 2, cy - 30), (cx + 12, cy - 44), (cx + 14, cy - 26), (cx + 30, cy - 24),
        (cx + 20, cy - 10),
    ], fill=(24, 28, 42, 255), outline=INK, width=2)
    # Eyes
    d.ellipse((cx - 9, cy - 12, cx - 3, cy - 6), fill=INK)
    d.ellipse((cx + 3, cy - 12, cx + 9, cy - 6), fill=INK)


def build_preview_png(frames_map: Dict[int, List[Image.Image]]) -> pathlib.Path:
    W, H = 1920, 1280
    canvas = Image.new("RGBA", (W, H), (10, 16, 30, 255))
    d = ImageDraw.Draw(canvas)

    # Header bar
    d.rectangle((0, 0, W, 86), fill=(16, 26, 48, 255))
    d.line([(0, 86), (W, 86)], fill=(56, 198, 255, 255), width=3)
    d.text((34, 22), "NRO MAP ANIMATIONS (330..341)  |  BIỂN SÂU MAP 197 & HIỆU ỨNG NGẠT NƯỚC", font=load_font(30), fill=(230, 248, 255, 255))

    # Top grid: 12 effects (6 cols x 2 rows)
    f_lbl = load_font(17)
    f_sub = load_font(14, bold=False)
    cell_w, cell_h = 296, 250
    gx0, gy0 = 40, 112
    gap_x, gap_y = 16, 16
    for idx, (eid, name, fw1, fh1, _, _, _) in enumerate(EFFECT_SPECS):
        col, row = idx % 6, idx // 6
        x0 = gx0 + col * (cell_w + gap_x)
        y0 = gy0 + row * (cell_h + gap_y)
        d.rounded_rectangle((x0, y0, x0 + cell_w, y0 + cell_h), radius=14, fill=(18, 28, 52, 255), outline=(56, 138, 198, 220), width=2)
        # Proper alpha-composited radial glow backdrop (fixes flat grey!)
        bg_ov = Image.new("RGBA", (cell_w, cell_h), (0, 0, 0, 0))
        ImageDraw.Draw(bg_ov).ellipse((36, 20, cell_w - 36, cell_h - 56), fill=(36, 84, 148, 115))
        canvas.alpha_composite(bg_ov.filter(ImageFilter.GaussianBlur(radius=14)), (x0, y0))
        fr = frames_map[eid][2]  # vibrant mid-motion frame
        # Fit nicely inside 248x164
        scale = min(244 / fr.width, 162 / fr.height)
        tw, th = max(1, int(fr.width * scale)), max(1, int(fr.height * scale))
        disp = fr.resize((tw, th), Image.Resampling.LANCZOS)
        canvas.alpha_composite(disp, (x0 + (cell_w - tw) // 2, y0 + 18 + (168 - th) // 2))
        d.text((x0 + 16, y0 + cell_h - 56), f"#{eid}  {name}", font=f_lbl, fill=(195, 240, 255, 255))
        d.text((x0 + 16, y0 + cell_h - 32), f"8 frames · x1: {fw1}×{fh1}", font=f_sub, fill=(138, 178, 212, 255))

    # Bottom Diorama Left: Map 197 Underwater Ocean Life (1180 x 560)
    dx0, dy0, dw, dh = 40, 668, 1180, 560
    scene = Image.new("RGBA", (dw, dh), (0, 0, 0, 0))
    sd = ImageDraw.Draw(scene)
    for y in range(dh):
        u = y / dh
        r = int(8 + u * 6)
        g = int(42 + (1 - u) * 58)
        b = int(102 + (1 - u) * 82)
        sd.line([(0, y), (dw, y)], fill=(r, g, b, 255))
    # Soft alpha-composited sun shafts from surface (fixes solid white stripes!)
    shaft_ov = Image.new("RGBA", (dw, dh), (0, 0, 0, 0))
    shd = ImageDraw.Draw(shaft_ov)
    for sx in (140, 440, 760, 1000):
        shd.polygon([(sx, 0), (sx + 92, 0), (sx + 210, dh), (sx - 30, dh)], fill=(120, 232, 255, 24))
    scene.alpha_composite(shaft_ov.filter(ImageFilter.GaussianBlur(radius=6)))
    # Seabed floor
    sd.rectangle((0, dh - 96, dw, dh), fill=(20, 42, 78, 255))
    sd.rectangle((0, dh - 102, dw, dh - 90), fill=(68, 198, 242, 255))
    # Continuous overlapping ocean waves rolling along surface line
    for i, wx in enumerate((130, 350, 570, 790, 1010, 1180)):
        wv = frames_map[330][(i * 2) % 8].resize((290, 144), Image.Resampling.LANCZOS)
        scene.alpha_composite(wv, (wx - 145, 72))
    # Bubble streams
    for i, bx in enumerate((110, 430, 740, 1030)):
        bb = frames_map[335][(i * 2 + 1) % 8].resize((104, 174), Image.Resampling.LANCZOS)
        scene.alpha_composite(bb, (bx - 52, dh - 266))
    # Fish schools
    for i, (fx, fy, fw) in enumerate([(260, 260, 210), (690, 235, 190), (960, 300, 220)]):
        fi_img = frames_map[331][(i * 3) % 8].resize((fw, int(fw * 0.6)), Image.Resampling.LANCZOS)
        scene.alpha_composite(fi_img, (fx - fw // 2, fy - int(fw * 0.3)))
    # Squids
    for i, (qx, qy) in enumerate([(480, 275), (860, 250)]):
        sq = frames_map[334][(i * 3 + 1) % 8].resize((132, 112), Image.Resampling.LANCZOS)
        scene.alpha_composite(sq, (qx - 66, qy - 56))
    # Shrimp
    for i, (rx, ry) in enumerate([(340, 395), (780, 385)]):
        sh = frames_map[332][(i * 2) % 8].resize((156, 100), Image.Resampling.LANCZOS)
        scene.alpha_composite(sh, (rx - 78, ry - 50))
    # Seabed crabs
    for i, cx_c in enumerate((210, 580, 960)):
        cr = frames_map[333][(i * 2 + 1) % 8].resize((132, 88), Image.Resampling.LANCZOS)
        scene.alpha_composite(cr, (cx_c - 66, dh - 170))
    # Title pill
    sd.rounded_rectangle((20, 18, 560, 62), radius=12, fill=(10, 20, 42, 210), outline=(64, 218, 255, 255), width=2)
    sd.text((38, 28), "MAP 197 — VỰC BĂNG & BIỂN SÂU MA GIỚI", font=load_font(20), fill=(210, 248, 255, 255))
    # Border clip
    mask = Image.new("L", (dw, dh), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, dw, dh), radius=18, fill=255)
    canvas.paste(scene, (dx0, dy0), mask)
    d.rounded_rectangle((dx0, dy0, dx0 + dw, dy0 + dh), radius=18, outline=(72, 218, 255, 255), width=3)

    # Bottom Right: 4-Stage Drowning Demo (638 x 560)
    px0, py0, pw, ph = 1242, 668, 638, 560
    d.rounded_rectangle((px0, py0, px0 + pw, py0 + ph), radius=18, fill=(14, 24, 46, 255), outline=(255, 118, 92, 240), width=3)
    d.text((px0 + 24, py0 + 20), "CƠ CHẾ NGẠT NƯỚC 4 MỐC (MAP 197)", font=load_font(22), fill=(255, 232, 210, 255))

    stages = [
        ("Mốc 0: Oxy 51–100%", "Bình thường", None, (62, 224, 148)),
        ("Mốc 1: Oxy 26–50%", "Sặc nước (#340) + Chat cảnh báo", 340, (255, 210, 72)),
        ("Mốc 2: Oxy 1–25%", "Ngạt (#341) + Chậm + -2% HP", 341, (255, 128, 54)),
        ("Mốc 3: Oxy 0%", "Nguy kịch (#341) + -5% HP/tick", 341, (255, 64, 82)),
    ]
    for i, (title, desc, eff_id, col) in enumerate(stages):
        sc, sr = i % 2, i // 2
        bx = px0 + 22 + sc * 304
        by = py0 + 70 + sr * 236
        d.rounded_rectangle((bx, by, bx + 288, by + 216), radius=14, fill=(12, 34, 62, 255), outline=col + (255,), width=2)
        draw_mock_character(d, bx + 144, by + 106)
        if eff_id is not None:
            ef = frames_map[eff_id][2 if i < 3 else 5].resize((146, 154), Image.Resampling.LANCZOS)
            canvas.alpha_composite(ef, (bx + 144 - 73, by + 10))
        d.text((bx + 14, by + 162), title, font=load_font(16), fill=col + (255,))
        d.text((bx + 14, by + 186), desc, font=load_font(13, bold=False), fill=(214, 232, 252, 255))

    out_path = ARTIFACT_DIR / "map_animations_preview.png"
    out_path.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out_path, format="PNG")
    print(f"  Saved preview PNG: {out_path}")
    return out_path


def build_studio_html(frames_map: Dict[int, List[Image.Image]]) -> pathlib.Path:
    """Interactive animated HTML studio with live Map 197 ocean scene + Oxy 0-100% slider."""
    sheets_b64: Dict[int, Dict[str, object]] = {}
    for eid, name, fw1, fh1, _, _, _ in EFFECT_SPECS:
        # Pack lightweight crisp x2 sheets for fast browser rendering
        fw, fh = fw1 * 2, fh1 * 2
        strip = Image.new("RGBA", (fw * 8, fh), (0, 0, 0, 0))
        for fi in range(8):
            strip.paste(frames_map[eid][fi].resize((fw, fh), Image.Resampling.LANCZOS), (fi * fw, 0))
        buf = io.BytesIO()
        strip.save(buf, format="PNG", optimize=True)
        sheets_b64[eid] = {
            "name": name,
            "fw": fw,
            "fh": fh,
            "src": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii"),
        }

    import json
    data_json = json.dumps(sheets_b64, ensure_ascii=False)
    html = f"""<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Map 197 — Biển Sâu Ma Giới & Hiệu Ứng Ngạt Nước Studio</title>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  body {{ background: #070d1b; color: #e6f4ff; font-family: 'Segoe UI', system-ui, sans-serif; padding: 20px; }}
  h1 {{ font-size: 22px; color: #58dcff; margin-bottom: 6px; }}
  .sub {{ font-size: 13px; color: #90b8d8; margin-bottom: 16px; }}
  .stage-wrap {{ position: relative; max-width: 1120px; margin: 0 auto 20px; border: 2px solid #2ab4e8; border-radius: 16px; overflow: hidden; box-shadow: 0 18px 48px rgba(0,180,255,0.16); }}
  canvas {{ display: block; width: 100%; height: auto; background: #062854; }}
  .controls {{ max-width: 1120px; margin: 0 auto 24px; background: #0f1b33; border: 1px solid #244a75; border-radius: 14px; padding: 16px 20px; display: flex; flex-wrap: wrap; gap: 18px; align-items: center; }}
  .slider-box {{ flex: 1 1 320px; }}
  .slider-box label {{ font-size: 14px; font-weight: 700; display: flex; justify-content: space-between; margin-bottom: 6px; }}
  input[type=range] {{ width: 100%; accent-color: #38d6ff; cursor: pointer; }}
  .btns button {{ background: #17345e; color: #e6f4ff; border: 1px solid #2d6fa3; border-radius: 8px; padding: 7px 12px; cursor: pointer; font-weight: 600; margin-right: 6px; }}
  .btns button:hover {{ background: #1f4c85; }}
  .stage-badge {{ padding: 8px 14px; border-radius: 10px; font-weight: 700; font-size: 13px; border: 1px solid; }}
  .grid {{ max-width: 1120px; margin: 0 auto; display: grid; grid-template-columns: repeat(auto-fill, minmax(170px, 1fr)); gap: 12px; }}
  .card {{ background: #0f1b33; border: 1px solid #244a75; border-radius: 12px; padding: 10px; text-align: center; }}
  .card canvas {{ width: 128px; height: 96px; margin: 0 auto 6px; background: radial-gradient(circle, #183a68 0%, #0b162a 75%); border-radius: 8px; }}
  .card .title {{ font-size: 12px; font-weight: 700; color: #d8f4ff; }}
  .card .meta {{ font-size: 11px; color: #84a8ca; }}
</style>
</head>
<body>
  <div style="max-width:1120px;margin:0 auto;">
    <h1>Map 197 — Biển Sâu Ma Giới & Hiệu Ứng Ngạt Nước (Live 8-Frame Studio)</h1>
    <div class="sub">Preview thực tế 12 sprite DataEffect #330–#341 (sóng biển, cá, tôm, cua, mực, bọt khí, lửa linh khí, Hakai, dung nham, ma hỏa, sặc nước & ngạt nước).</div>
  </div>
  <div class="stage-wrap">
    <canvas id="scene" width="1120" height="480"></canvas>
  </div>
  <div class="controls">
    <div class="slider-box">
      <label><span>Thanh Oxy Map 197</span><span id="oxyVal">100%</span></label>
      <input id="oxySlider" type="range" min="0" max="100" value="100" />
    </div>
    <div class="btns">
      <button onclick="setOxy(100)">100% An toàn</button>
      <button onclick="setOxy(45)">45% Sặc nước</button>
      <button onclick="setOxy(20)">20% Ngạt nặng</button>
      <button onclick="setOxy(0)">0% Nguy kịch</button>
    </div>
    <div id="stageBadge" class="stage-badge">Mốc 0 — Bình thường</div>
  </div>
  <div class="grid" id="grid"></div>

<script>
const SHEETS = {data_json};
const imgs = {{}};
let loaded = 0;
const keys = Object.keys(SHEETS);
keys.forEach(k => {{
  const im = new Image();
  im.onload = () => {{ loaded++; if (loaded === keys.length) start(); }};
  im.src = SHEETS[k].src;
  imgs[k] = im;
}});

const slider = document.getElementById('oxySlider');
const oxyVal = document.getElementById('oxyVal');
const badge = document.getElementById('stageBadge');
function setOxy(v) {{ slider.value = v; updateHud(); }}
function getStage(v) {{
  if (v > 50) return {{ lvl: 0, label: 'Mốc 0 — Bình thường', col: '#3ee094', chat: '', eff: null }};
  if (v > 25) return {{ lvl: 1, label: 'Mốc 1 — Sặc nước (#340)', col: '#ffd248', chat: 'Ọc... ọc... sắp hết oxy rồi!', eff: 340 }};
  if (v > 0) return {{ lvl: 2, label: 'Mốc 2 — Ngạt nặng (#341 · Chậm · -2% HP)', col: '#ff8036', chat: 'Khụ... khụ... ngạt nước quá!!', eff: 341 }};
  return {{ lvl: 3, label: 'Mốc 3 — Nguy kịch (#341 · Chậm · -5% HP)', col: '#ff4052', chat: 'Ức... không thở được nữa...', eff: 341 }};
}}
function updateHud() {{
  const v = +slider.value;
  oxyVal.textContent = v + '%';
  const st = getStage(v);
  badge.textContent = st.label;
  badge.style.color = st.col;
  badge.style.borderColor = st.col;
  badge.style.background = st.col + '22';
}}
slider.addEventListener('input', updateHud);
updateHud();

function drawSprite(ctx, id, fi, x, y, w, h) {{
  const meta = SHEETS[id];
  const im = imgs[id];
  if (!im) return;
  ctx.drawImage(im, (fi % 8) * meta.fw, 0, meta.fw, meta.fh, x - w/2, y - h/2, w, h);
}}

function start() {{
  const grid = document.getElementById('grid');
  const cards = [];
  keys.forEach(k => {{
    const div = document.createElement('div');
    div.className = 'card';
    const cv = document.createElement('canvas');
    cv.width = 160; cv.height = 120;
    const t = document.createElement('div'); t.className = 'title'; t.textContent = '#' + k + ' ' + SHEETS[k].name;
    const m = document.createElement('div'); m.className = 'meta'; m.textContent = '8 frames · x2 strip';
    div.appendChild(cv); div.appendChild(t); div.appendChild(m);
    grid.appendChild(div);
    cards.push({{ id: k, ctx: cv.getContext('2d') }});
  }});

  const sc = document.getElementById('scene').getContext('2d');
  let tick = 0;
  function loop() {{
    tick++;
    const fi = Math.floor(tick / 6) % 8;
    const t = tick * 0.025;
    const oxy = +slider.value;
    const st = getStage(oxy);

    // Ocean gradient
    const g = sc.createLinearGradient(0, 0, 0, 480);
    g.addColorStop(0, '#0a5e96');
    g.addColorStop(0.28, '#0b4478');
    g.addColorStop(1, '#071b3d');
    sc.fillStyle = g;
    sc.fillRect(0, 0, 1120, 480);

    // Sun shafts
    sc.fillStyle = 'rgba(130,235,255,0.06)';
    [120, 420, 740, 960].forEach((sx, i) => {{
      const sway = Math.sin(t + i) * 18;
      sc.beginPath();
      sc.moveTo(sx + sway, 0); sc.lineTo(sx + 80 + sway, 0);
      sc.lineTo(sx + 160, 480); sc.lineTo(sx - 20, 480);
      sc.closePath(); sc.fill();
    }});

    // Safe shelf marker line y<=384
    sc.fillStyle = 'rgba(60, 220, 180, 0.14)';
    sc.fillRect(0, 0, 1120, 88);
    sc.strokeStyle = 'rgba(100, 245, 220, 0.55)';
    sc.setLineDash([8, 6]);
    sc.beginPath(); sc.moveTo(0, 88); sc.lineTo(1120, 88); sc.stroke();
    sc.setLineDash([]);
    sc.fillStyle = '#a8ffea'; sc.font = 'bold 12px Segoe UI';
    sc.fillText('Bệ băng an toàn (y <= 384): Hồi +20% Oxy/tick', 18, 24);

    // Seabed floor
    sc.fillStyle = '#18305a'; sc.fillRect(0, 412, 1120, 68);
    sc.fillStyle = '#3dc8f5'; sc.fillRect(0, 408, 1120, 6);

    // Animated waves
    for (let i = 0; i < 6; i++) drawSprite(sc, 330, (fi + i) % 8, 95 + i * 190, 96, 220, 112);
    // Bubble vents
    [110, 390, 720, 1000].forEach((bx, i) => drawSprite(sc, 335, (fi + i * 2) % 8, bx, 336, 84, 140));
    // Swimming fish schools
    drawSprite(sc, 331, fi, (220 + tick * 0.7) % 1260 - 70, 200 + Math.sin(t) * 16, 172, 102);
    drawSprite(sc, 331, (fi + 3) % 8, (760 + tick * 0.55) % 1260 - 70, 270 + Math.cos(t) * 14, 148, 88);
    // Squids
    drawSprite(sc, 334, (fi + 1) % 8, 340 + Math.sin(t * 0.8) * 32, 235 + Math.cos(t) * 18, 112, 95);
    drawSprite(sc, 334, (fi + 4) % 8, 880 + Math.cos(t * 0.7) * 28, 210 + Math.sin(t) * 18, 102, 86);
    // Shrimp
    drawSprite(sc, 332, fi, 260 + Math.sin(t * 1.1) * 40, 335, 134, 86);
    drawSprite(sc, 332, (fi + 3) % 8, 810 + Math.cos(t) * 36, 326, 128, 82);
    // Crabs on seabed
    drawSprite(sc, 333, fi, 210 + Math.sin(t * 0.9) * 35, 376, 118, 78);
    drawSprite(sc, 333, (fi + 2) % 8, 660 + Math.cos(t * 0.8) * 42, 376, 118, 78);
    drawSprite(sc, 333, (fi + 5) % 8, 970 + Math.sin(t * 0.7) * 25, 376, 110, 74);

    // Demo hero in center
    const hx = 560, hy = 250 + Math.sin(t * 1.4) * 5;
    sc.fillStyle = '#ee761c'; sc.strokeStyle = '#0c1220'; sc.lineWidth = 3;
    sc.beginPath(); sc.roundRect(hx - 18, hy + 6, 36, 34, 8); sc.fill(); sc.stroke();
    sc.fillStyle = '#205cd4'; sc.fillRect(hx - 18, hy + 16, 36, 8);
    sc.fillStyle = '#ffd4b2'; sc.beginPath(); sc.arc(hx, hy - 10, 18, 0, Math.PI * 2); sc.fill(); sc.stroke();
    sc.fillStyle = '#181c2a'; sc.beginPath();
    sc.moveTo(hx - 20, hy - 12); sc.lineTo(hx - 30, hy - 26); sc.lineTo(hx - 14, hy - 26);
    sc.lineTo(hx - 14, hy - 44); sc.lineTo(hx, hy - 30); sc.lineTo(hx + 12, hy - 44);
    sc.lineTo(hx + 14, hy - 26); sc.lineTo(hx + 28, hy - 24); sc.lineTo(hx + 18, hy - 12);
    sc.closePath(); sc.fill();
    if (st.eff) {{
      drawSprite(sc, st.eff, fi, hx, hy - 22, st.eff === 341 ? 156 : 138, st.eff === 341 ? 162 : 154);
    }}
    if (st.chat) {{
      sc.fillStyle = 'rgba(255,255,255,0.95)'; sc.strokeStyle = st.col; sc.lineWidth = 2;
      sc.beginPath(); sc.roundRect(hx - 118, hy - 110, 236, 30, 8); sc.fill(); sc.stroke();
      sc.fillStyle = '#101828'; sc.font = 'bold 12px Segoe UI'; sc.textAlign = 'center';
      sc.fillText(st.chat, hx, hy - 90);
      sc.textAlign = 'left';
    }}

    // Live Oxy bar on HUD
    sc.fillStyle = 'rgba(8,18,36,0.84)'; sc.strokeStyle = st.col; sc.lineWidth = 2;
    sc.beginPath(); sc.roundRect(840, 16, 260, 44, 10); sc.fill(); sc.stroke();
    sc.fillStyle = '#dbeeff'; sc.font = 'bold 12px Segoe UI'; sc.fillText('OXY MAP 197: ' + oxy + '%', 854, 33);
    sc.fillStyle = '#182b48'; sc.fillRect(854, 41, 232, 11);
    sc.fillStyle = st.col; sc.fillRect(854, 41, 232 * oxy / 100, 11);

    // Subtle red vignette on critical drowning
    if (st.lvl >= 2) {{
      const a = st.lvl === 3 ? (0.14 + 0.12 * Math.sin(t * 5)) : 0.08;
      sc.strokeStyle = `rgba(255, 48, 72, ${{a + 0.25}})`;
      sc.lineWidth = 28;
      sc.strokeRect(0, 0, 1120, 480);
    }}

    // Small cards
    cards.forEach(c => {{
      const m = SHEETS[c.id];
      c.ctx.clearRect(0, 0, 160, 120);
      const scale = Math.min(136 / m.fw, 98 / m.fh);
      drawSprite(c.ctx, c.id, fi, 80, 60, m.fw * scale, m.fh * scale);
    }});

    requestAnimationFrame(loop);
  }}
  loop();
}}
</script>
</body>
</html>
"""
    out_path = ARTIFACT_DIR / "map197_ocean_and_drowning_studio.html"
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(html, encoding="utf-8")
    print(f"  Saved interactive HTML: {out_path} ({len(html)//1024}KB)")
    return out_path


def main() -> None:
    print("1) Extracting classic eff_map.rar (0..110)...")
    n_classic = extract_classic_eff_maps()
    print(f"   Extracted {n_classic} classic eff_map files into data/ and New/data/.")

    print("2) Building 12 custom 8-frame DataEffect animations (330..341)...")
    frames_map = build_all_effects()

    print("3) Generating eff_map files for 14 new maps...")
    build_new_eff_maps()

    print("4) Rendering visual previews...")
    build_preview_png(frames_map)
    build_studio_html(frames_map)
    print("DONE!")


if __name__ == "__main__":
    main()
