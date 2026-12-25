#!/usr/bin/env python3
"""
HD `src`-Style Dragon Boy 2D Anime Aura Generator (IDs 285..294) + Real x4 Character Mockup Builder.

Matches the ACTUAL HD hand-drawn 2D anime cel-shaded art style in this repo:
  - ImgEffect_57 / 58: sweeping tapered ground wind-swirl crescents
  - ImgEffect_238 / 252: curved sickle-shaped cel-shaded Ki flame blades & slashes
  - ImgEffect_246 / 60: sharp curved dragon/energy wisps & crisp zig-zag lightning arcs
  - ImgEffect_204 / 205: gleaming 4-point anime star glints & halos
  - data/icon/x4/: smooth anti-aliased HD sprites (ZERO blocky pixelation, ZERO foggy blur!)

Rendering pipeline:
  - Drawn natively at 2x supersampled x4 (480x496 per cell) with smooth cubic Bezier curves
  - Downsampled 2x with Image.LANCZOS -> crisp anti-aliased x4 (240x248 cell, 720x744 sheet)
  - Downsampled cleanly with Image.LANCZOS -> x3 (540x558), x2 (360x372), x1 (180x186)
  - Exact NRO DataEffect binary (142 B, n_img=9, x0,y0,w,h <= 124, dx=-30, dy=-56, arr_len=18, tail=0000)
"""

import base64
import io
import json
import math
import random
import struct
import subprocess
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
ARTIFACT_SCRATCH = Path(
    r"C:\Users\dangc\.gemini\antigravity\brain\5a7a8e59-a607-4d18-a7a3-e2b71cddfd4e\scratch"
)

COLS, ROWS = 3, 3
N_FRAMES = COLS * ROWS  # 9
CELL_W1, CELL_H1 = 60, 62
SHEET_W1, SHEET_H1 = COLS * CELL_W1, ROWS * CELL_H1  # 180 x 186

# Final x4 cell size
CELL_W4, CELL_H4 = CELL_W1 * 4, CELL_H1 * 4  # 240 x 248
SHEET_W4, SHEET_H4 = COLS * CELL_W4, ROWS * CELL_H4  # 720 x 744

# 2x supersampled canvas per cell for razor-smooth anime anti-aliasing!
SS = 2
CW, CH = CELL_W4 * SS, CELL_H4 * SS  # 480 x 496
CX, FOOT_Y = 240, 448  # exact 2x of x4 feet anchor (120, 224)
MID_Y = 304

DX1, DY1 = -30, -56
ARR_FRAMES = [f for f in range(N_FRAMES) for _ in (0, 1)]  # 18 entries

# Palette: (ink_outline, deep_body, mid_bright, hi_cel, white_core)
AURAS = [
    {
        "id": 285, "badge_id": 41, "code": "UI_SILVER",
        "name": "Hào Quang Bản Năng Vô Cực", "short": "Vô Cực",
        "costume_id": 1878, "costume_name": "CT Gogeta Super UI",
        "costume_icon": 29228, "set_icon": 7852,
        "set_label": "SKH Thần Vũ Trụ Kaio (5/5) / CT UI (#1878, #1885)",
        "parts": {"head": 29228, "body": 29288, "leg": 29304},
        "palette": ["#1d4ed8", "#38bdf8", "#a5f3fc", "#f0f9ff", "#ffffff"],
        "options": '[{"param":10,"id":50},{"param":10,"id":77},{"param":103,"id":10},{"param":5,"id":14}]',
        "kind": "ui",
    },
    {
        "id": 286, "badge_id": 42, "code": "UE_HAKAI",
        "name": "Hào Quang Bản Năng Hủy Diệt", "short": "Hủy Diệt",
        "costume_id": 1894, "costume_name": "CT Vegito CC Ultra Ego",
        "costume_icon": 26224, "set_icon": 6315,
        "set_label": "Set Thần Hủy Diệt (5/5) / CT Ego (#1879, #1886, #1894)",
        "parts": {"head": 26217, "body": 26262, "leg": 26274},
        "palette": ["#3b0764", "#9333ea", "#d946ef", "#f5d0fe", "#ffffff"],
        "options": '[{"param":12,"id":50},{"param":8,"id":77},{"param":103,"id":8},{"param":6,"id":14}]',
        "kind": "ue",
    },
    {
        "id": 287, "badge_id": 43, "code": "SSJ_DIVINE",
        "name": "Hào Quang Siêu Xayda Thần Long", "short": "SSJ Vàng",
        "costume_id": 1891, "costume_name": "CT Vegito CC SSJ3",
        "costume_icon": 26176, "set_icon": 7852,
        "set_label": "SKH Trái Đất 5/5 (Songoku/Kirin/TXH) / CT SSJ1–3",
        "parts": {"head": 26169, "body": 26262, "leg": 26274},
        "palette": ["#92400e", "#f59e0b", "#facc15", "#fef08a", "#ffffff"],
        "options": '[{"param":11,"id":50},{"param":9,"id":77},{"param":103,"id":9},{"param":5,"id":5}]',
        "kind": "gold",
    },
    {
        "id": 288, "badge_id": 44, "code": "FROST_EMP",
        "name": "Hào Quang Thần Kiếm Băng Giá", "short": "Băng Giá",
        "costume_id": 1877, "costume_name": "CT Gogeta Super Blue",
        "costume_icon": 29216, "set_icon": 7854,
        "set_label": "SKH Cadic / CadicM (5/5) / CT Blue (#1877, #1884, #1893)",
        "parts": {"head": 29216, "body": 29288, "leg": 29304},
        "palette": ["#0c4a6e", "#0284c7", "#22d3ee", "#bae6fd", "#ffffff"],
        "options": '[{"param":8,"id":50},{"param":12,"id":77},{"param":103,"id":10},{"param":5,"id":94}]',
        "kind": "frost",
    },
    {
        "id": 289, "badge_id": 45, "code": "PHOENIX_FIRE",
        "name": "Hào Quang Phượng Hoàng Lửa", "short": "Phượng Hoàng",
        "costume_id": 1892, "costume_name": "CT Vegito CC God",
        "costume_icon": 26200, "set_icon": 4647,
        "set_label": "Full Set Thần Linh (5/5) / CT Vegito God (#1892)",
        "parts": {"head": 26193, "body": 26262, "leg": 26274},
        "palette": ["#7f1d1d", "#dc2626", "#f97316", "#fde047", "#fffbeb"],
        "options": '[{"param":12,"id":50},{"param":8,"id":77},{"param":103,"id":8},{"param":5,"id":5}]',
        "kind": "phoenix",
    },
    {
        "id": 290, "badge_id": 46, "code": "DARK_THUNDER",
        "name": "Hào Quang Lôi Thần Hắc Ám", "short": "Lôi Hắc Ám",
        "costume_id": 1881, "costume_name": "CT Gogeta Xeno Base",
        "costume_icon": 29210, "set_icon": 6310,
        "set_label": "Full Set Hủy Diệt (5/5) / CT Xeno/Vegito Base/Vegeta Đen",
        "parts": {"head": 29210, "body": 25685, "leg": 25701},
        "palette": ["#0f0728", "#4338ca", "#7c3aed", "#22d3ee", "#f0f9ff"],
        "options": '[{"param":11,"id":50},{"param":8,"id":77},{"param":103,"id":11},{"param":5,"id":14}]',
        "kind": "thunder",
    },
    {
        "id": 291, "badge_id": 47, "code": "EMERALD_DRAGON",
        "name": "Hào Quang Long Hồn Ngọc Lục Bảo", "short": "Long Ngọc",
        "costume_id": 1873, "costume_name": "CT Broly Super SSJ3",
        "costume_icon": 28193, "set_icon": 7853,
        "set_label": "SKH Namếc 5/5 (Ốc Tiêu/Picolo/Daimao/Nail) / CT Broly",
        "parts": {"head": 28186, "body": 28194, "leg": 28210},
        "palette": ["#064e3b", "#059669", "#10b981", "#6ee7b7", "#fef9c3"],
        "options": '[{"param":9,"id":50},{"param":11,"id":77},{"param":103,"id":11},{"param":5,"id":95}]',
        "kind": "dragon",
    },
    {
        "id": 292, "badge_id": 48, "code": "ARCHANGEL",
        "name": "Hào Quang Thiên Sứ Thánh Quang", "short": "Thiên Sứ",
        "costume_id": 1888, "costume_name": "CT Ultimate Hearts",
        "costume_icon": 28154, "set_icon": 10165,
        "set_label": "Full Set Thiên Sứ (5/5) / CT Hearts (#1888) / Gohan SSJ2",
        "parts": {"head": 28154, "body": 28156, "leg": 28172},
        "palette": ["#92400e", "#eab308", "#fef08a", "#ffffff", "#fffbeb"],
        "options": '[{"param":8,"id":50},{"param":12,"id":77},{"param":103,"id":12},{"param":6,"id":94}]',
        "kind": "angel",
    },
    {
        "id": 293, "badge_id": 49, "code": "BLOOD_DEMON",
        "name": "Hào Quang Huyết Ma Chiến Thần", "short": "Huyết Ma",
        "costume_id": 1874, "costume_name": "CT Gogeta Super Base",
        "costume_icon": 29210, "set_icon": 6320,
        "set_label": "SKH Kakarot / Nappa (5/5) / CT Gogeta Super Base (#1874)",
        "parts": {"head": 29210, "body": 29288, "leg": 29304},
        "palette": ["#450a18", "#9f1239", "#e11d48", "#fb7185", "#fff1f2"],
        "options": '[{"param":13,"id":50},{"param":7,"id":77},{"param":103,"id":7},{"param":7,"id":5}]',
        "kind": "blood",
    },
    {
        "id": 294, "badge_id": 50, "code": "COSMIC_NEBULA",
        "name": "Hào Quang Tinh Tú Vũ Trụ", "short": "Vũ Trụ",
        "costume_id": 1880, "costume_name": "CT Gogeta Super UI-Ego",
        "costume_icon": 29240, "set_icon": 29240,
        "set_label": "Full Set +10 (5/5) / CT UI-Ego (#1880, #1887)",
        "parts": {"head": 29240, "body": 29288, "leg": 29304},
        "palette": ["#1e1b4b", "#4f46e5", "#38bdf8", "#e879f9", "#fef08a"],
        "options": '[{"param":10,"id":50},{"param":10,"id":77},{"param":103,"id":10},{"param":6,"id":5}]',
        "kind": "cosmic",
    },
]

_ICON_CACHE = {}


def load_real_icon_x4(icon_id):
    if icon_id in _ICON_CACHE:
        return _ICON_CACHE[icon_id]
    for zoom in ("x4", "x2"):
        p = ROOT / "New" / "data" / "icon" / zoom / f"{icon_id}.png"
        if p.exists():
            im = Image.open(p).convert("RGBA")
            if zoom == "x2":
                im = im.resize((im.width * 2, im.height * 2), Image.LANCZOS)
            _ICON_CACHE[icon_id] = im
            return im
        r = subprocess.run(["git", "show", f"HEAD:data/icon/{zoom}/{icon_id}.png"], capture_output=True)
        if r.returncode == 0 and r.stdout:
            im = Image.open(io.BytesIO(r.stdout)).convert("RGBA")
            if zoom == "x2":
                im = im.resize((im.width * 2, im.height * 2), Image.LANCZOS)
            _ICON_CACHE[icon_id] = im
            return im
    raise FileNotFoundError(f"Icon {icon_id} not found in x4/x2")


def assemble_real_character_x4(parts):
    """Assemble smooth HD x4 Dragon Boy standing character inside 240x248 cell."""
    def trim(im):
        bb = im.getbbox()
        return im.crop(bb) if bb else im

    leg_t = trim(load_real_icon_x4(parts["leg"]))
    body_t = trim(load_real_icon_x4(parts["body"]))
    head_t = trim(load_real_icon_x4(parts["head"]))

    raw_h = leg_t.height + body_t.height + head_t.height - 40
    if raw_h > 184:
        sc = max(0.54, min(0.88, 184.0 / raw_h))
        leg_t = leg_t.resize((max(1, int(leg_t.width * sc)), max(1, int(leg_t.height * sc))), Image.LANCZOS)
        body_t = body_t.resize((max(1, int(body_t.width * sc)), max(1, int(body_t.height * sc))), Image.LANCZOS)
        head_t = head_t.resize((max(1, int(head_t.width * sc)), max(1, int(head_t.height * sc))), Image.LANCZOS)

    canvas = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    cx4, foot4 = 120, 224
    ly = foot4 - 4 - leg_t.height
    lx = cx4 - leg_t.width // 2

    by = ly - body_t.height + max(12, int(body_t.height * 0.28))
    bx = cx4 - body_t.width // 2

    is_ssj3_long = head_t.height > 110
    if is_ssj3_long:
        hy = by - int(head_t.height * 0.56)
    else:
        hy = by - head_t.height + max(16, int(min(head_t.height, 92) * 0.30))
    hx = cx4 - head_t.width // 2

    sd = ImageDraw.Draw(canvas)
    sd.ellipse([cx4 - 38, foot4 - 14, cx4 + 38, foot4 + 2], fill=(0, 0, 0, 115))

    canvas.alpha_composite(leg_t, (max(0, lx), max(0, ly)))
    if is_ssj3_long:
        canvas.alpha_composite(head_t, (max(0, hx), max(0, hy)))
        canvas.alpha_composite(body_t, (max(0, bx), max(0, by)))
    else:
        canvas.alpha_composite(body_t, (max(0, bx), max(0, by)))
        canvas.alpha_composite(head_t, (max(0, hx), max(0, hy)))
    return canvas


def hex_rgba(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), int(max(0, min(255, a))))


def cubic_bezier(p0, p1, p2, p3, steps=28):
    pts = []
    for i in range(steps + 1):
        t = i / steps
        mt = 1.0 - t
        x = mt**3 * p0[0] + 3*mt**2*t * p1[0] + 3*mt*t**2 * p2[0] + t**3 * p3[0]
        y = mt**3 * p0[1] + 3*mt**2*t * p1[1] + 3*mt*t**2 * p2[1] + t**3 * p3[1]
        pts.append((x, y))
    return pts


def draw_curved_blade(draw, p0, c1, c2, p3, w_base, w_mid, fill, outline=None, outline_w=3, steps=26):
    """
    Draw a razor-smooth curved sickle/flame blade (ImgEffect_238 / 252 / 57 style):
    tapers gracefully from rounded base -> full belly -> needle-sharp curved tip!
    """
    spine = cubic_bezier(p0, c1, c2, p3, steps)
    left, right = [], []
    n = len(spine)
    for i, (x, y) in enumerate(spine):
        t = i / (n - 1)
        x_prev, y_prev = spine[max(0, i - 1)]
        x_next, y_next = spine[min(n - 1, i + 1)]
        tx, ty = x_next - x_prev, y_next - y_prev
        ln = max(1e-3, math.hypot(tx, ty))
        nx, ny = -ty / ln, tx / ln
        # Smooth anime teardrop taper profile
        if t < 0.32:
            w = w_base + (w_mid - w_base) * math.sin((t / 0.32) * (math.pi / 2))
        else:
            w = w_mid * ((1.0 - (t - 0.32) / 0.68) ** 1.35)
        left.append((x + nx * w, y + ny * w))
        right.append((x - nx * w, y - ny * w))
    poly = left + list(reversed(right))
    if outline is not None:
        draw.polygon(poly, fill=outline)
        # Slightly inset inner fill by scaling around spine!
        in_l, in_r = [], []
        for i, (x, y) in enumerate(spine):
            t = i / (n - 1)
            x_prev, y_prev = spine[max(0, i - 1)]
            x_next, y_next = spine[min(n - 1, i + 1)]
            tx, ty = x_next - x_prev, y_next - y_prev
            ln = max(1e-3, math.hypot(tx, ty))
            nx, ny = -ty / ln, tx / ln
            if t < 0.32:
                w = max(0, (w_base + (w_mid - w_base) * math.sin((t / 0.32) * (math.pi / 2))) - outline_w)
            else:
                w = max(0, w_mid * ((1.0 - (t - 0.32) / 0.68) ** 1.35) - outline_w * (1 - t * 0.5))
            in_l.append((x + nx * w, y + ny * w))
            in_r.append((x - nx * w, y - ny * w))
        draw.polygon(in_l + list(reversed(in_r)), fill=fill)
    else:
        draw.polygon(poly, fill=fill)


def draw_anime_flame_lick(draw, bx, by, height, width, curve, c_out, c_deep, c_mid, c_hi, c_core, alpha=235):
    """Draw a multi-tone hand-drawn cel-shaded Dragon Boy anime flame tongue (like ImgEffect_238!)."""
    tip = (bx + curve, by - height)
    c1 = (bx - curve * 0.38, by - height * 0.36)
    c2 = (bx + curve * 0.62, by - height * 0.72)
    draw_curved_blade(draw, (bx, by), c1, c2, tip, width * 0.55, width, hex_rgba(c_deep, alpha), outline=hex_rgba(c_out, alpha), outline_w=3.2)
    # Mid cel body slightly shorter & shifted
    tip2 = (bx + curve * 0.88, by - height * 0.84)
    draw_curved_blade(draw, (bx, by - 4), c1, (bx + curve * 0.5, by - height * 0.62), tip2, width * 0.34, width * 0.66, hex_rgba(c_mid, min(255, alpha + 10)))
    # Crisp bright cel highlight streak
    tip3 = (bx + curve * 0.75, by - height * 0.66)
    draw_curved_blade(draw, (bx, by - 8), (bx - curve * 0.22, by - height * 0.28), (bx + curve * 0.38, by - height * 0.50), tip3, width * 0.16, width * 0.32, hex_rgba(c_hi, min(255, alpha + 15)))
    # Razor white inner glint
    tip4 = (bx + curve * 0.58, by - height * 0.44)
    draw_curved_blade(draw, (bx, by - 12), (bx - curve * 0.1, by - height * 0.2), (bx + curve * 0.2, by - height * 0.34), tip4, width * 0.08, width * 0.15, hex_rgba(c_core, min(255, alpha + 10)))


def draw_ground_wind_swirls(draw, cx, foot_y, phase, c_out, c_main, c_hi, c_core):
    """Draw authentic ImgEffect_57 / ImgEffect_58 tapered swirling wind-energy ribbons around boots!"""
    # Back arc ring
    for k in range(3):
        a0 = phase + k * (2 * math.pi / 3)
        rx, ry = 166 - k * 14, 34 - k * 3
        pts = []
        span = 1.9 + k * 0.18
        for s in range(28):
            t = s / 27.0
            a = a0 + t * span
            pts.append((cx + math.cos(a) * rx, foot_y - 18 + math.sin(a) * ry))
        # Tapered swoosh ribbon along arc
        left, right = [], []
        for i, (x, y) in enumerate(pts):
            t = i / (len(pts) - 1)
            xp, yp = pts[max(0, i - 1)]
            xn, yn = pts[min(len(pts) - 1, i + 1)]
            tx, ty = xn - xp, yn - yp
            ln = max(1e-3, math.hypot(tx, ty))
            nx, ny = -ty / ln, tx / ln
            w = (12.0 - k * 2.0) * math.sin(t * math.pi)
            left.append((x + nx * w, y + ny * w))
            right.append((x - nx * w, y - ny * w))
        draw.polygon(left + list(reversed(right)), fill=hex_rgba(c_out, 210))
        in_l, in_r = [], []
        for i, (x, y) in enumerate(pts):
            t = i / (len(pts) - 1)
            xp, yp = pts[max(0, i - 1)]
            xn, yn = pts[min(len(pts) - 1, i + 1)]
            tx, ty = xn - xp, yn - yp
            ln = max(1e-3, math.hypot(tx, ty))
            nx, ny = -ty / ln, tx / ln
            w = max(0.4, (9.0 - k * 1.6) * math.sin(t * math.pi))
            in_l.append((x + nx * w, y + ny * w))
            in_r.append((x - nx * w, y - ny * w))
        draw.polygon(in_l + list(reversed(in_r)), fill=hex_rgba(c_main if k % 2 == 0 else c_hi, 235))
        # Thin white inner slash
        core_l, core_r = [], []
        for i, (x, y) in enumerate(pts):
            t = i / (len(pts) - 1)
            xp, yp = pts[max(0, i - 1)]
            xn, yn = pts[min(len(pts) - 1, i + 1)]
            tx, ty = xn - xp, yn - yp
            ln = max(1e-3, math.hypot(tx, ty))
            nx, ny = -ty / ln, tx / ln
            w = max(0.2, 3.2 * math.sin(t * math.pi))
            core_l.append((x + nx * w, y + ny * w))
            core_r.append((x - nx * w, y - ny * w))
        draw.polygon(core_l + list(reversed(core_r)), fill=hex_rgba(c_core, 240))

    # Crisp kicking outward wind curls left & right (DBZ power-up ground burst!)
    for side in (-1, 1):
        kick = math.sin(phase + (0 if side < 0 else 1.7)) * 12
        draw_curved_blade(
            draw,
            (cx + side * 86, foot_y - 10),
            (cx + side * 145, foot_y - 18),
            (cx + side * 188, foot_y - 44 + kick),
            (cx + side * 204, foot_y - 68 + kick),
            6, 13, hex_rgba(c_hi, 235), outline=hex_rgba(c_out, 215), outline_w=2.8
        )


def draw_star_glint(draw, x, y, r, color_main, color_core="#ffffff"):
    ri = r * 0.22
    pts = [
        (x, y - r), (x + ri, y - ri), (x + r, y), (x + ri, y + ri),
        (x, y + r), (x - ri, y + ri), (x - r, y), (x - ri, y - ri),
    ]
    draw.polygon(pts, fill=hex_rgba(color_main, 240))
    rc = r * 0.55
    rci = rc * 0.28
    pts_c = [
        (x, y - rc), (x + rci, y - rci), (x + rc, y), (x + rci, y + rci),
        (x, y + rc), (x - rci, y + rci), (x - rc, y), (x - rci, y - rci),
    ]
    draw.polygon(pts_c, fill=hex_rgba(color_core, 255))


def draw_anime_lightning(draw, p0, p1, c_out, c_mid, c_core, rng, segs=7, amp=24, w_out=10, w_mid=5, w_core=2.5):
    x0, y0 = p0
    x1, y1 = p1
    dx, dy = x1 - x0, y1 - y0
    dist = max(1.0, math.hypot(dx, dy))
    nx, ny = -dy / dist, dx / dist
    pts = [(x0, y0)]
    for i in range(1, segs):
        t = i / segs
        off = rng.uniform(-amp, amp) * math.sin(t * math.pi * 0.85 + 0.15)
        pts.append((x0 + dx * t + nx * off, y0 + dy * t + ny * off))
    pts.append((x1, y1))
    draw.line(pts, fill=hex_rgba(c_out, 235), width=int(w_out), joint="curve")
    draw.line(pts, fill=hex_rgba(c_mid, 250), width=int(w_mid), joint="curve")
    draw.line(pts, fill=hex_rgba(c_core, 255), width=int(max(1, w_core)), joint="curve")


def draw_cel_wing(draw, cx, mid_y, phase, c_out, c_deep, c_mid, c_hi, c_core, style="phoenix"):
    flap = math.sin(phase) * 18
    for side in (-1, 1):
        n_feathers = 5
        for k in range(n_feathers):
            t = k / (n_feathers - 1)
            p0 = (cx + side * 42, mid_y + 42 - k * 24)
            span_x = 204 - k * 24
            tip_y = mid_y - 122 + k * 26 + flap * (1.0 - t * 0.45)
            p3 = (cx + side * span_x, max(36, tip_y))
            c1 = (cx + side * (112 - k * 8), mid_y + 18 - k * 28)
            c2 = (cx + side * (174 - k * 16), tip_y + 62)
            col_fill = c_deep if style == "phoenix" else c_hi
            col_in = c_mid if style == "phoenix" else c_core
            draw_curved_blade(draw, p0, c1, c2, p3, 10, 26 - k * 2.5, hex_rgba(col_fill, 238), outline=hex_rgba(c_out, 225), outline_w=3.2)
            p3_in = (cx + side * (span_x * 0.84), tip_y + 18)
            draw_curved_blade(draw, p0, c1, c2, p3_in, 5, 13 - k * 1.4, hex_rgba(col_in, 245))
            if style == "phoenix":
                p3_hi = (cx + side * (span_x * 0.65), tip_y + 34)
                draw_curved_blade(draw, p0, c1, c2, p3_hi, 3, 6.5, hex_rgba(c_core, 240))


def render_hd_aura_frame(aura, frame_idx):
    eff_id = aura["id"]
    kind = aura["kind"]
    c_out, c_deep, c_mid, c_hi, c_core = aura["palette"]
    phase = 2.0 * math.pi * frame_idx / N_FRAMES
    rng = random.Random(eff_id * 137 + frame_idx * 23)

    img = Image.new("RGBA", (CW, CH), (0, 0, 0, 0))

    # --- Pass 0: Very subtle crisp radiant halo behind flames (NOT foggy plastic!) ---
    glow = Image.new("RGBA", (CW, CH), (0, 0, 0, 0))
    gld = ImageDraw.Draw(glow)
    gld.ellipse([CX - 148, 86, CX + 148, FOOT_Y - 6], fill=hex_rgba(c_mid, 78))
    gld.ellipse([CX - 102, 128, CX + 102, FOOT_Y - 12], fill=hex_rgba(c_hi, 65))
    glow = glow.filter(ImageFilter.GaussianBlur(22))
    img = Image.alpha_composite(img, glow)

    layer = Image.new("RGBA", (CW, CH), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)

    # --- Pass 1: Back signature wings / crystal crown ---
    if kind == "phoenix":
        draw_cel_wing(d, CX, MID_Y - 8, phase, c_out, c_deep, c_mid, c_hi, c_core, "phoenix")
    elif kind == "angel":
        draw_cel_wing(d, CX, MID_Y - 4, phase, c_out, c_deep, c_mid, c_hi, c_core, "angel")
    elif kind == "frost":
        for i in range(9):
            ang = math.radians(-168 + i * 19.5)
            pulse = 1.0 + 0.08 * math.sin(phase + i * 1.1)
            r0, r1 = 84, (186 if i % 2 == 0 else 148) * pulse
            bx, by = CX + math.cos(ang) * r0, MID_Y + 24 + math.sin(ang) * r0 * 0.85
            tx, ty = CX + math.cos(ang) * r1, MID_Y + 24 + math.sin(ang) * r1 * 1.02
            nx, ny = -math.sin(ang) * 18, math.cos(ang) * 18
            d.polygon([(bx + nx, by + ny), (tx, ty), (bx - nx, by - ny)], fill=hex_rgba(c_deep, 225), outline=hex_rgba(c_out, 240))
            d.polygon([(bx + nx * 0.45, by + ny * 0.45), (tx, ty), (bx - nx * 0.45, by - ny * 0.45)], fill=hex_rgba(c_mid, 240))
            d.polygon([(bx, by), (tx, ty), (bx - nx * 0.35, by - ny * 0.35)], fill=hex_rgba(c_core, 245))

    # --- Pass 2: Hand-drawn cluster of curved cel-shaded anime Ki flame licks (ImgEffect_238 / 252 style!) ---
    flame_specs = [
        # (x_offset, height, width, base_curve, phase_off)
        (-112, 232, 34, -38, 0.0),
        ( 112, 232, 34,  38, 1.5),
        ( -84, 310, 40, -28, 0.7),
        (  84, 310, 40,  28, 2.2),
        ( -48, 368, 42, -16, 1.1),
        (  48, 368, 42,  16, 2.9),
        (   0, 398, 44,   8, 1.8),
        ( -96, 165, 28, -44, 2.5),
        (  96, 165, 28,  44, 0.4),
    ]
    for xoff, ht, wd, crv, po in flame_specs:
        flick = math.sin(phase * 2 + po) * 0.11 + math.cos(phase - po * 1.4) * 0.06
        draw_anime_flame_lick(
            d,
            CX + xoff + math.sin(phase + po) * 7,
            FOOT_Y - 12,
            ht * (1.0 + flick),
            wd,
            crv + math.sin(phase + po) * 14,
            c_out, c_deep, c_mid, c_hi, c_core,
            alpha=220
        )

    # --- Pass 3: Ground swirling wind-energy ribbons (ImgEffect_57 / 58 style!) ---
    draw_ground_wind_swirls(d, CX, FOOT_Y, phase, c_out, c_mid, c_hi, c_core)

    # --- Pass 4: Detached curved rising anime energy wisps ---
    for i in range(7):
        side = -1 if i % 2 == 0 else 1
        t = (i / 7.0 + frame_idx / N_FRAMES) % 1.0
        fade = math.sin(t * math.pi)
        if fade < 0.38:
            continue
        wx = CX + side * (98 + math.sin(i * 1.7 + phase) * 44)
        wy = FOOT_Y - 40 - t * 340
        wh = 34 + (i % 3) * 14
        wc = side * (16 + (i % 2) * 12)
        draw_curved_blade(
            d, (wx, wy), (wx - wc * 0.4, wy - wh * 0.45), (wx + wc * 0.6, wy - wh * 0.8),
            (wx + wc, max(16, wy - wh)), 4, 11, hex_rgba(c_hi, int(240 * fade)),
            outline=hex_rgba(c_out, int(225 * fade)), outline_w=2.0
        )

    # --- Pass 5: Signature anime VFX motifs per aura ---
    if kind == "ui":
        for i in range(10):
            t = (i / 10.0 + frame_idx / N_FRAMES) % 1.0
            sx = CX + math.sin(i * 2.1 + phase) * 155
            sy = FOOT_Y - 42 - t * 365
            draw_star_glint(d, sx, sy, 14 if i % 2 == 0 else 9, c_mid, c_core)
        for k in range(3):
            a = phase + k * 2.1
            draw_anime_lightning(d, (CX + math.cos(a) * 116, MID_Y + math.sin(a) * 72),
                                 (CX + math.cos(a + 0.9) * 134, MID_Y - 96 + math.sin(a) * 60),
                                 c_out, c_mid, c_core, rng, segs=6, amp=18, w_out=7, w_mid=3.5, w_core=2)

    elif kind == "ue":
        # 4 Cel-shaded Hakai destruction spheres with curved magenta comet swooshes!
        for k in range(4):
            a = phase + k * (math.pi / 2)
            ox = CX + math.cos(a) * 164
            oy = MID_Y + math.sin(a) * 68 + math.sin(a * 2) * 32
            ta = a - 0.55
            tx = CX + math.cos(ta) * 164
            ty = MID_Y + math.sin(ta) * 68 + math.sin(ta * 2) * 32
            draw_curved_blade(d, (tx, ty), ((tx + ox)/2, (ty + oy)/2 - 18), (ox - 6, oy), (ox, oy),
                              2, 16, hex_rgba(c_mid, 215), outline=hex_rgba(c_out, 195), outline_w=2)
            d.ellipse([ox - 24, oy - 24, ox + 24, oy + 24], fill=hex_rgba(c_mid, 240), outline=hex_rgba(c_out, 255), width=4)
            d.ellipse([ox - 16, oy - 16, ox + 16, oy + 16], fill=(22, 4, 42, 255), outline=hex_rgba(c_hi, 255), width=3)
            d.ellipse([ox - 11, oy - 12, ox - 4, oy - 5], fill=hex_rgba(c_core, 210))

    elif kind == "gold":
        for k in range(5):
            side = -1 if k % 2 == 0 else 1
            draw_anime_lightning(d, (CX + side * rng.uniform(76, 152), rng.uniform(62, 195)),
                                 (CX + side * rng.uniform(90, 178), rng.uniform(310, 428)),
                                 c_out, c_mid, c_core, rng, segs=7, amp=26, w_out=10, w_mid=5, w_core=2.4)
        for i in range(6):
            sx = CX + (-1 if i % 2 == 0 else 1) * rng.randint(92, 166)
            sy = rng.randint(80, 390)
            draw_star_glint(d, sx, sy, 12, c_mid, c_core)

    elif kind == "frost":
        for k in range(6):
            a = phase + k * (2 * math.pi / 6)
            sx = CX + math.cos(a) * 168
            sy = MID_Y + math.sin(a * 2) * 58 + math.sin(a) * 34
            ca, sa = math.cos(a * 0.6), math.sin(a * 0.6)
            raw = [(0, -26), (11, 0), (0, 26), (-11, 0)]
            pts = [(sx + px * ca - py * sa, sy + px * sa + py * ca) for px, py in raw]
            d.polygon(pts, fill=hex_rgba(c_mid, 240), outline=hex_rgba(c_out, 255))
            pts_in = [(sx + px * ca * 0.5 - py * sa * 0.5, sy + px * sa * 0.5 + py * ca * 0.5) for px, py in raw]
            d.polygon(pts_in, fill=hex_rgba(c_core, 245))
        for i in range(8):
            draw_star_glint(d, CX + math.sin(i * 2.5 + phase) * 150, 72 + ((i * 54 + frame_idx * 42) % 350), 11, c_hi, c_core)

    elif kind == "phoenix":
        for i in range(12):
            t = (i / 12.0 + frame_idx / N_FRAMES) % 1.0
            sx = CX + math.sin(i * 2.3 + phase) * (66 + 128 * t)
            sy = FOOT_Y - 34 - t * 380
            draw_curved_blade(d, (sx, sy), (sx + 6, sy - 10), (sx - 4, sy - 20), (sx, sy - 26),
                              5, 9, hex_rgba(c_hi if i % 2 == 0 else c_mid, int(245 * math.sin(t * math.pi))),
                              outline=hex_rgba(c_out, int(220 * math.sin(t * math.pi))), outline_w=1.8)

    elif kind == "thunder":
        for k in range(6):
            a = phase + k * (math.pi / 3)
            c_m = c_hi if k % 2 == 0 else "#e879f9"
            draw_anime_lightning(d, (CX + math.cos(a) * 168, rng.uniform(52, 165)),
                                 (CX - math.cos(a) * 124, rng.uniform(310, 428)),
                                 c_out, c_m, c_core, rng, segs=7, amp=30, w_out=12, w_mid=6, w_core=2.5)

    elif kind == "dragon":
        # Twin coiled cel-shaded emerald dragon ribbons (ImgEffect_246 / 59 style!)
        for d_idx in range(2):
            off = d_idx * math.pi
            pts = []
            for s in range(36):
                u = s / 35.0
                ang = off + phase + u * 2.35 * math.pi
                rad = 168 * (1 - 0.14 * u)
                pts.append((CX + math.cos(ang) * rad, FOOT_Y - 38 - u * 316))
            d.line(pts, fill=hex_rgba(c_out, 245), width=28, joint="curve")
            d.line(pts, fill=hex_rgba(c_deep, 250), width=22, joint="curve")
            d.line(pts, fill=hex_rgba(c_mid, 250), width=14, joint="curve")
            d.line(pts, fill=hex_rgba(c_hi, 250), width=6, joint="curve")
            hx, hy = pts[-1]
            px0, py0 = pts[-3]
            ah = math.atan2(hy - py0, hx - px0)
            ca, sa = math.cos(ah), math.sin(ah)
            head = [
                (hx + ca * 36, hy + sa * 36),
                (hx + ca * 6 - sa * 18, hy + sa * 6 + ca * 18),
                (hx - ca * 22 - sa * 24, hy - sa * 22 + ca * 24),
                (hx - ca * 10, hy - sa * 10),
                (hx - ca * 22 + sa * 24, hy - sa * 22 - ca * 24),
                (hx + ca * 6 + sa * 18, hy + sa * 6 - ca * 18),
            ]
            d.polygon(head, fill=hex_rgba(c_mid, 255), outline=hex_rgba(c_out, 255))
            d.ellipse([hx + ca*8 - 5, hy + sa*8 - 5, hx + ca*8 + 5, hy + sa*8 + 5], fill=hex_rgba("#fef08a", 255))

    elif kind == "angel":
        # Sacred golden rune circle + floating gleaming golden halo above head!
        for off in (0.0, math.pi / 3):
            tri = [(CX + math.cos(phase + off + k * 2 * math.pi / 3) * 162,
                    FOOT_Y - 18 + math.sin(phase + off + k * 2 * math.pi / 3) * 28) for k in range(3)]
            d.polygon(tri, outline=hex_rgba(c_mid, 240))
        d.ellipse([CX - 70, 50, CX + 70, 86], outline=hex_rgba(c_out, 240), width=16)
        d.ellipse([CX - 68, 52, CX + 68, 84], outline=hex_rgba(c_deep, 255), width=10)
        d.ellipse([CX - 66, 54, CX + 66, 82], outline=hex_rgba(c_mid, 255), width=6)
        d.ellipse([CX - 64, 56, CX + 64, 80], outline=hex_rgba(c_core, 255), width=2)
        for i in range(9):
            t = (i / 9.0 + frame_idx / N_FRAMES) % 1.0
            draw_star_glint(d, CX + math.sin(i * 1.9 + phase) * 168, 68 + t * 320, 12, c_mid, c_core)

    elif kind == "blood":
        # Sweeping curved crimson crescent energy slashes (ImgEffect_252 style!)
        for k in range(3):
            a0 = phase + k * (2 * math.pi / 3)
            pts = []
            for s in range(20):
                a = a0 + (s / 19.0) * 1.65
                pts.append((CX + math.cos(a) * 150, MID_Y - 16 + math.sin(a) * 86))
            left, right = [], []
            for i, (x, y) in enumerate(pts):
                t = i / (len(pts) - 1)
                xp, yp = pts[max(0, i - 1)]
                xn, yn = pts[min(len(pts) - 1, i + 1)]
                tx, ty = xn - xp, yn - yp
                ln = max(1e-3, math.hypot(tx, ty))
                nx, ny = -ty / ln, tx / ln
                w = 18 * math.sin(t * math.pi)
                left.append((x + nx * w, y + ny * w))
                right.append((x - nx * w, y - ny * w))
            d.polygon(left + list(reversed(right)), fill=hex_rgba(c_out, 240))
            in_l, in_r = [], []
            for i, (x, y) in enumerate(pts):
                t = i / (len(pts) - 1)
                xp, yp = pts[max(0, i - 1)]
                xn, yn = pts[min(len(pts) - 1, i + 1)]
                tx, ty = xn - xp, yn - yp
                ln = max(1e-3, math.hypot(tx, ty))
                nx, ny = -ty / ln, tx / ln
                w = max(0.5, 13 * math.sin(t * math.pi))
                in_l.append((x + nx * w, y + ny * w))
                in_r.append((x - nx * w, y - ny * w))
            d.polygon(in_l + list(reversed(in_r)), fill=hex_rgba(c_mid, 250))
            co_l, co_r = [], []
            for i, (x, y) in enumerate(pts):
                t = i / (len(pts) - 1)
                xp, yp = pts[max(0, i - 1)]
                xn, yn = pts[min(len(pts) - 1, i + 1)]
                tx, ty = xn - xp, yn - yp
                ln = max(1e-3, math.hypot(tx, ty))
                nx, ny = -ty / ln, tx / ln
                w = max(0.2, 4.5 * math.sin(t * math.pi))
                co_l.append((x + nx * w, y + ny * w))
                co_r.append((x - nx * w, y - ny * w))
            d.polygon(co_l + list(reversed(co_r)), fill=hex_rgba(c_core, 255))

    elif kind == "cosmic":
        # Two sleek tilted planetary orbit arcs + crisp 4-point star sparkles
        for tilt, col, spd in [(0.34, c_mid, 1.0), (-0.42, c_hi, -1.0)]:
            pts = []
            for s in range(60):
                a = s / 60 * 2 * math.pi
                ox, oy = math.cos(a) * 188, math.sin(a) * 48
                pts.append((CX + ox * math.cos(tilt) - oy * math.sin(tilt),
                            MID_Y + ox * math.sin(tilt) + oy * math.cos(tilt)))
            d.line(pts + [pts[0]], fill=hex_rgba(c_out, 220), width=10)
            d.line(pts + [pts[0]], fill=hex_rgba(col, 245), width=4)
            pa = phase * spd + (0.6 if tilt > 0 else 2.8)
            ox, oy = math.cos(pa) * 188, math.sin(pa) * 48
            px = CX + ox * math.cos(tilt) - oy * math.sin(tilt)
            py = MID_Y + ox * math.sin(tilt) + oy * math.cos(tilt)
            draw_star_glint(d, px, py, 20, col, c_core)
        for i in range(10):
            ang = i * 2.399 + phase
            draw_star_glint(d, CX + math.cos(ang) * 142, MID_Y + math.sin(ang) * 136, 13 if i % 2 == 0 else 9, [c_mid, c_hi, c_core][i % 3], "#ffffff")

    img = Image.alpha_composite(img, layer)
    # 2x supersampled LANCZOS downsample -> silky smooth HD x4 sprite!
    return img.resize((CELL_W4, CELL_H4), Image.LANCZOS)


def build_data_effect_bytes():
    buf = bytearray()
    buf.append(N_FRAMES)
    for i in range(N_FRAMES):
        buf.extend(struct.pack("BBBBB", i, (i % COLS) * CELL_W1, (i // COLS) * CELL_H1, CELL_W1, CELL_H1))
    buf.extend(struct.pack(">H", N_FRAMES))
    for i in range(N_FRAMES):
        buf.append(1)
        buf.extend(struct.pack(">hhB", DX1, DY1, i))
    buf.extend(struct.pack(">H", len(ARR_FRAMES)))
    for f in ARR_FRAMES:
        buf.extend(struct.pack(">H", f))
    buf.extend(b"\x00\x00")
    return bytes(buf)


def verify_data_effect(b):
    pos = 0
    n_img = b[pos]; pos += 1
    imgs = []
    for _ in range(n_img):
        iid, x0, y0, w, h = struct.unpack_from("BBBBB", b, pos); pos += 5
        assert x0 <= 127 and y0 <= 127 and w <= 127 and h <= 127
        imgs.append({"id": iid, "x0": x0, "y0": y0, "w": w, "h": h})
    n_fr, = struct.unpack_from(">H", b, pos); pos += 2
    frames = []
    for _ in range(n_fr):
        np = b[pos]; pos += 1
        frames.append([dict(zip(("dx", "dy", "imgId"), struct.unpack_from(">hhB", b, pos + 5 * k))) for k in range(np)])
        pos += 5 * np
    arr_len, = struct.unpack_from(">H", b, pos); pos += 2
    arr = list(struct.unpack_from(f">{arr_len}H", b, pos)); pos += arr_len * 2
    assert b[pos:] == b"\x00\x00"
    return {"n_img": n_img, "imgs": imgs, "frames": frames, "arr": arr, "size": len(b), "hex": b.hex()}


def img_to_b64(im, quantize_colors=0):
    buf = io.BytesIO()
    if quantize_colors > 0:
        im = im.quantize(colors=quantize_colors, method=Image.FASTOCTREE, dither=0)
    im.save(buf, format="PNG", optimize=True)
    return base64.b64encode(buf.getvalue()).decode("ascii")


def load_vn_font(size):
    for fp in (r"C:\Windows\Fonts\segoeuib.ttf", r"C:\Windows\Fonts\segoeui.ttf", r"C:\Windows\Fonts\arial.ttf"):
        try:
            return ImageFont.truetype(fp, size)
        except Exception:
            pass
    return ImageFont.load_default()


def build_html_studio(aura_records):
    data_json = json.dumps(aura_records, ensure_ascii=False)
    html = f"""<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Dragon Boy HD Aura Studio — 10 Hào Quang Chuẩn src (#285 – #294)</title>
<style>
  :root {{
    --bg: #080c16; --panel: #0f1628; --panel2: #151e34;
    --border: rgba(148, 163, 184, 0.18); --text: #f1f5f9;
    --muted: #94a3b8; --accent: #38bdf8; --gold: #fbbf24; --radius: 14px;
  }}
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  body {{
    font-family: 'Segoe UI', system-ui, sans-serif;
    background: radial-gradient(circle at 18% 12%, #131e3a 0%, #070a12 58%, #04060b 100%);
    color: var(--text); min-height: 100vh; padding: 16px;
  }}
  header {{
    max-width: 1440px; margin: 0 auto 14px;
    display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px;
    background: var(--panel); border: 1px solid var(--border); border-radius: var(--radius); padding: 14px 20px;
  }}
  header h1 {{ font-size: 19px; font-weight: 800; display: flex; align-items: center; gap: 10px; }}
  .pill {{ font-size: 11px; font-weight: 700; padding: 3px 9px; border-radius: 999px; background: #0284c7; color: #fff; }}
  header p {{ font-size: 12.5px; color: var(--muted); margin-top: 3px; }}
  .stats-row {{ display: flex; gap: 8px; flex-wrap: wrap; }}
  .stat-chip {{ font-size: 11.5px; padding: 5px 10px; border-radius: 8px; background: rgba(255,255,255,0.04); border: 1px solid var(--border); color: #cbd5e1; }}
  .stat-chip b {{ color: var(--gold); }}
  .layout {{ max-width: 1440px; margin: 0 auto; display: grid; grid-template-columns: 390px 1fr; gap: 14px; }}
  @media (max-width: 1020px) {{ .layout {{ grid-template-columns: 1fr; }} }}
  .sidebar {{
    background: var(--panel); border: 1px solid var(--border); border-radius: var(--radius);
    padding: 12px; display: flex; flex-direction: column; gap: 10px;
    max-height: calc(100vh - 110px); overflow-y: auto;
  }}
  .sidebar-title {{ font-size: 12px; font-weight: 700; color: var(--muted); text-transform: uppercase; display: flex; justify-content: space-between; }}
  .aura-grid {{ display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }}
  .aura-card {{
    background: var(--panel2); border: 1px solid var(--border); border-radius: 12px; padding: 8px; cursor: pointer; transition: 0.14s;
  }}
  .aura-card:hover {{ border-color: rgba(56,189,248,0.55); }}
  .aura-card.active {{ border-color: var(--accent); box-shadow: 0 0 0 1px var(--accent); background: #162444; }}
  .aura-card canvas {{ width: 100%; height: 118px; display: block; border-radius: 8px; background: #0a1020; }}
  .card-top {{ display: flex; justify-content: space-between; font-size: 10.5px; color: var(--muted); margin-top: 5px; }}
  .card-id {{ font-weight: 800; color: var(--gold); }}
  .card-name {{ font-size: 11.5px; font-weight: 700; margin-top: 2px; line-height: 1.25; }}
  .card-icons {{ display: flex; align-items: center; gap: 5px; margin-top: 5px; }}
  .card-icons img {{ width: 22px; height: 22px; object-fit: contain; background: rgba(0,0,0,0.35); border-radius: 4px; border: 1px solid rgba(255,255,255,0.1); padding: 1px; }}
  .stage-col {{ display: flex; flex-direction: column; gap: 14px; }}
  .stage-card {{ background: var(--panel); border: 1px solid var(--border); border-radius: var(--radius); padding: 16px; display: grid; grid-template-columns: 1fr 310px; gap: 16px; }}
  @media (max-width: 1200px) {{ .stage-card {{ grid-template-columns: 1fr; }} }}
  .viewport-wrap {{ position: relative; border-radius: 12px; overflow: hidden; border: 1px solid var(--border); background: #060910; display: flex; align-items: center; justify-content: center; }}
  .viewport-badge {{ position: absolute; top: 10px; left: 10px; display: flex; gap: 6px; z-index: 2; }}
  .vchip {{ font-size: 11px; padding: 4px 8px; border-radius: 6px; background: rgba(6,9,18,0.82); border: 1px solid rgba(255,255,255,0.15); }}
  #mainCanvas {{ width: 100%; height: 440px; display: block; }}
  .controls {{ display: flex; flex-direction: column; gap: 10px; }}
  .hero-name {{ font-size: 17px; font-weight: 800; line-height: 1.25; }}
  .hero-tag {{ font-size: 12px; color: var(--accent); font-weight: 700; margin-top: 2px; }}
  .bind-box {{
    background: rgba(56,189,248,0.08); border: 1px solid rgba(56,189,248,0.3);
    border-radius: 10px; padding: 9px 10px; display: flex; flex-direction: column; gap: 6px;
  }}
  .bind-row {{ display: flex; align-items: center; gap: 8px; font-size: 12px; }}
  .bind-row img {{ width: 32px; height: 32px; object-fit: contain; background: #080d1a; border: 1px solid var(--border); border-radius: 6px; padding: 2px; }}
  .ctrl-group {{ background: var(--panel2); border: 1px solid var(--border); border-radius: 10px; padding: 10px; }}
  .ctrl-label {{ font-size: 11px; font-weight: 700; color: var(--muted); text-transform: uppercase; margin-bottom: 6px; display: flex; justify-content: space-between; }}
  .btn-row {{ display: flex; flex-wrap: wrap; gap: 5px; }}
  button.ctrl-btn {{
    flex: 1; min-width: 52px; padding: 6px 8px; border-radius: 7px; border: 1px solid var(--border);
    background: rgba(255,255,255,0.04); color: #e2e8f0; font-size: 11.5px; font-weight: 600; cursor: pointer;
  }}
  button.ctrl-btn.active {{ background: #0284c7; border-color: #38bdf8; color: #fff; }}
  input[type=range] {{ width: 100%; accent-color: #38bdf8; cursor: pointer; }}
  .inspector {{ background: var(--panel); border: 1px solid var(--border); border-radius: var(--radius); padding: 14px 16px; display: grid; grid-template-columns: 280px 1fr; gap: 16px; }}
  @media (max-width: 960px) {{ .inspector {{ grid-template-columns: 1fr; }} }}
  .atlas-box {{ background: #060910; border: 1px solid var(--border); border-radius: 10px; padding: 8px; text-align: center; }}
  .atlas-box canvas {{ width: 100%; height: auto; border-radius: 6px; background: repeating-conic-gradient(#121826 0% 25%, #0c101b 0% 50%) 50% / 14px 14px; }}
  .code-panel {{ display: flex; flex-direction: column; gap: 8px; }}
  .code-box {{ background: #060910; border: 1px solid var(--border); border-radius: 9px; padding: 9px 11px; font-family: Consolas, monospace; font-size: 11.5px; color: #bae6fd; word-break: break-all; line-height: 1.45; }}
  .code-head {{ display: flex; justify-content: space-between; align-items: center; font-size: 11px; font-weight: 700; color: var(--muted); margin-bottom: 4px; }}
  .copy-btn {{ font-size: 10.5px; padding: 3px 8px; border-radius: 5px; border: 1px solid var(--border); background: rgba(56,189,248,0.14); color: #7dd3fc; cursor: pointer; font-weight: 700; }}
  .toast {{ position: fixed; right: 20px; bottom: 20px; padding: 9px 14px; border-radius: 8px; background: #059669; color: #fff; font-size: 12.5px; font-weight: 700; opacity: 0; transition: 0.2s; pointer-events: none; }}
  .toast.show {{ opacity: 1; }}
</style>
</head>
<body>
<header>
  <div>
    <h1>Dragon Boy HD Aura Studio <span class="pill">Chuẩn src x4 + Icon Thật</span></h1>
    <p>10 bộ hào quang 2D anime mượt sắc nét (<b>#285–#294</b>) theo đúng nét vẽ <code>ImgEffect_57/58/238/246/252</code> trong repo, ghép trực tiếp với nhân vật &amp; icon HD <code>data/icon/x4/</code>.</p>
  </div>
  <div class="stats-row">
    <div class="stat-chip">Effect: <b>#285–#294</b></div>
    <div class="stat-chip">Render: <b>x4 HD (720×744)</b></div>
    <div class="stat-chip">DataEffect: <b>142 B</b></div>
    <div class="stat-chip">Auto-Aura: <b>Full Set 5/5 + CT VIP</b></div>
  </div>
</header>

<div class="layout">
  <aside class="sidebar">
    <div class="sidebar-title"><span>10 Bộ Hào Quang HD Chuẩn src</span><span id="frameIndicator">F0/8</span></div>
    <div class="aura-grid" id="auraGrid"></div>
  </aside>
  <main class="stage-col">
    <section class="stage-card">
      <div class="viewport-wrap">
        <div class="viewport-badge">
          <span class="vchip" id="vBadgeId">ID #285</span>
          <span class="vchip" id="vBadgeCostume">CT #1878</span>
          <span class="vchip">142 B · HD x4</span>
        </div>
        <canvas id="mainCanvas" width="760" height="440"></canvas>
      </div>
      <div class="controls">
        <div>
          <div class="hero-name" id="heroName"></div>
          <div class="hero-tag" id="heroTag"></div>
        </div>
        <div class="bind-box">
          <div style="font-size:11px;font-weight:700;color:#7dd3fc;text-transform:uppercase;">Gắn tự động trong game</div>
          <div class="bind-row">
            <img id="bindCtIcon" alt="CT" />
            <div><b id="bindCtName"></b><div style="font-size:11px;color:#94a3b8;">Slot 5 (Cải trang)</div></div>
          </div>
          <div class="bind-row">
            <img id="bindSetIcon" alt="Set" />
            <div><b id="bindSetLabel"></b><div style="font-size:11px;color:#94a3b8;">Tự bật khi mặc đủ 5/5 món</div></div>
          </div>
        </div>
        <div class="ctrl-group">
          <div class="ctrl-label"><span>Playback</span><span id="fpsLabel">14 FPS</span></div>
          <div class="btn-row" style="margin-bottom:8px;">
            <button class="ctrl-btn active" id="playBtn">⏸ Dừng</button>
            <button class="ctrl-btn" id="prevBtn">◀ Frame</button>
            <button class="ctrl-btn" id="nextBtn">Frame ▶</button>
          </div>
          <input type="range" id="fpsRange" min="4" max="24" value="14" />
        </div>
        <div class="ctrl-group">
          <div class="ctrl-label"><span>Layer (CMD -128)</span></div>
          <div class="btn-row" id="layerBtns">
            <button class="ctrl-btn active" data-l="0">0: Sau NV</button>
            <button class="ctrl-btn" data-l="1">1: Trước NV</button>
          </div>
        </div>
        <div class="ctrl-group">
          <div class="ctrl-label"><span>Nền bản đồ</span></div>
          <div class="btn-row" id="bgBtns">
            <button class="ctrl-btn active" data-bg="kame">Đảo Kame</button>
            <button class="ctrl-btn" data-bg="aru">Làng Aru</button>
            <button class="ctrl-btn" data-bg="arena">Võ Đài</button>
            <button class="ctrl-btn" data-bg="space">Vũ Trụ</button>
            <button class="ctrl-btn" data-bg="grid">Caro</button>
          </div>
        </div>
      </div>
    </section>
    <section class="inspector">
      <div class="atlas-box">
        <canvas id="atlasCanvas" width="360" height="372"></canvas>
        <div style="font-size:11px;color:var(--muted);margin-top:6px;">Atlas 3×3 thật (<code>ImgEffect_<span id="atlasId">285</span>.png</code>, HD x4 smooth)</div>
      </div>
      <div class="code-panel">
        <div class="code-box"><div class="code-head"><span>Lệnh test trong game (FeatureTestCommands.java)</span><button class="copy-btn" data-copy="cmd">Copy</button></div><div id="cmdText"></div></div>
        <div class="code-box"><div class="code-head"><span>SQL data_badges (Badge #<span id="sqlBadgeId"></span>)</span><button class="copy-btn" data-copy="sql">Copy</button></div><div id="sqlText"></div></div>
        <div class="code-box"><div class="code-head"><span>Binary Hex — DataEffect_<span id="hexId"></span> (142 B, tail=0000)</span><button class="copy-btn" data-copy="hex">Copy</button></div><div id="hexText" style="color:#a7f3d0;"></div></div>
      </div>
    </section>
  </main>
</div>
<div class="toast" id="toast">Đã copy!</div>

<script>
const AURAS = {data_json};
const state = {{ selected: 0, playing: true, fps: 14, arrIdx: 0, layer: 0, bg: 'kame', lastTs: 0, acc: 0 }};

const effImgs = AURAS.map(a => {{ const i = new Image(); i.src = 'data:image/png;base64,' + a.sheet_b64; return i; }});
const charImgs = AURAS.map(a => {{ const i = new Image(); i.src = 'data:image/png;base64,' + a.char_b64; return i; }});

const cardCanvases = [];
const auraGrid = document.getElementById('auraGrid');
AURAS.forEach((a, idx) => {{
  const card = document.createElement('div');
  card.className = 'aura-card' + (idx === 0 ? ' active' : '');
  card.innerHTML = `
    <canvas width="160" height="118"></canvas>
    <div class="card-top"><span class="card-id">#${{a.id}}</span><span>Badge #${{a.badge_id}}</span></div>
    <div class="card-name">${{a.short}} • ${{a.costume_name.replace('CT ','')}}</div>
    <div class="card-icons">
      <img src="data:image/png;base64,${{a.ct_icon_b64}}" title="${{a.costume_name}}" />
      <img src="data:image/png;base64,${{a.set_icon_b64}}" title="${{a.set_label}}" />
      <span style="font-size:10px;color:#94a3b8;">CT #${{a.costume_id}}</span>
    </div>`;
  card.onclick = () => selectAura(idx);
  auraGrid.appendChild(card);
  cardCanvases.push(card.querySelector('canvas'));
}});

function showToast(m) {{ const t = document.getElementById('toast'); t.textContent = m; t.classList.add('show'); setTimeout(() => t.classList.remove('show'), 1200); }}

function selectAura(idx) {{
  state.selected = idx;
  document.querySelectorAll('.aura-card').forEach((el, i) => el.classList.toggle('active', i === idx));
  const a = AURAS[idx];
  document.getElementById('heroName').textContent = a.name;
  document.getElementById('heroTag').textContent = `Effect #${{a.id}} • Badge #${{a.badge_id}} • HD Dragon Boy (src)`;
  document.getElementById('vBadgeId').textContent = `ID #${{a.id}}`;
  document.getElementById('vBadgeCostume').textContent = `CT #${{a.costume_id}}`;
  document.getElementById('bindCtIcon').src = 'data:image/png;base64,' + a.ct_icon_b64;
  document.getElementById('bindCtName').textContent = `${{a.costume_name}} (#${{a.costume_id}})`;
  document.getElementById('bindSetIcon').src = 'data:image/png;base64,' + a.set_icon_b64;
  document.getElementById('bindSetLabel').textContent = a.set_label;
  document.getElementById('atlasId').textContent = a.id;
  document.getElementById('sqlBadgeId').textContent = a.badge_id;
  document.getElementById('hexId').textContent = a.id;
  document.getElementById('cmdText').textContent = `aura ${{a.id}} ${{state.layer}}`;
  document.getElementById('sqlText').textContent = `INSERT INTO data_badges (id, idEffect, idItem, NAME, Options) VALUES (${{a.badge_id}}, ${{a.id}}, 0, '${{a.name}}', '${{a.options}}');`;
  document.getElementById('hexText').textContent = a.meta.hex.match(/.{{1,2}}/g).join(' ');
}}

function drawBackground(ctx, w, h, kind) {{
  if (kind === 'grid') {{
    const s = 18;
    for (let y = 0; y < h; y += s) for (let x = 0; x < w; x += s) {{
      ctx.fillStyle = ((x / s + y / s) % 2 === 0) ? '#141b2d' : '#0d1322';
      ctx.fillRect(x, y, s, s);
    }}
    return;
  }}
  const g = ctx.createLinearGradient(0, 0, 0, h);
  if (kind === 'kame') {{ g.addColorStop(0,'#0ea5e9'); g.addColorStop(0.55,'#38bdf8'); g.addColorStop(0.57,'#0284c7'); g.addColorStop(0.76,'#0369a1'); g.addColorStop(0.77,'#f3cf86'); g.addColorStop(1,'#c78f3c'); }}
  else if (kind === 'aru') {{ g.addColorStop(0,'#1d4ed8'); g.addColorStop(0.56,'#7dd3fc'); g.addColorStop(0.58,'#22c55e'); g.addColorStop(1,'#15803d'); }}
  else if (kind === 'arena') {{ g.addColorStop(0,'#1e3a8a'); g.addColorStop(0.58,'#60a5fa'); g.addColorStop(0.60,'#cbd5e1'); g.addColorStop(1,'#64748b'); }}
  else {{ g.addColorStop(0,'#040713'); g.addColorStop(0.65,'#0b1229'); g.addColorStop(1,'#1e1b4b'); }}
  ctx.fillStyle = g; ctx.fillRect(0, 0, w, h);
  if (kind === 'space') {{
    ctx.fillStyle = 'rgba(255,255,255,0.75)';
    for (let i = 0; i < 40; i++) ctx.fillRect((i*197)%w, (i*83)%(h*0.72), i%3===0?2:1, i%3===0?2:1);
  }}
}}

function drawFrame(ctx, effImg, charImg, meta, frameIdx, cx, footY, x4Scale, layer) {{
  ctx.imageSmoothingEnabled = true;
  ctx.imageSmoothingQuality = 'high';
  const sp = meta.imgs[frameIdx];
  const sx = sp.x0 * 4, sy = sp.y0 * 4, sw = sp.w * 4, sh = sp.h * 4;
  const dw = sw * x4Scale, dh = sh * x4Scale;
  const dx = cx - dw / 2;
  const dy = footY - 224 * x4Scale;
  if (layer === 0) {{
    if (effImg.complete) ctx.drawImage(effImg, sx, sy, sw, sh, dx, dy, dw, dh);
    if (charImg.complete) ctx.drawImage(charImg, dx, dy, dw, dh);
  }} else {{
    if (charImg.complete) ctx.drawImage(charImg, dx, dy, dw, dh);
    if (effImg.complete) ctx.drawImage(effImg, sx, sy, sw, sh, dx, dy, dw, dh);
  }}
}}

function renderAll() {{
  const a = AURAS[state.selected];
  const fIdx = a.meta.arr[state.arrIdx];
  AURAS.forEach((au, i) => {{
    const cv = cardCanvases[i], ctx = cv.getContext('2d');
    ctx.fillStyle = '#0a1020'; ctx.fillRect(0, 0, cv.width, cv.height);
    drawFrame(ctx, effImgs[i], charImgs[i], au.meta, au.meta.arr[state.arrIdx], cv.width/2, cv.height - 6, 0.50, state.layer);
  }});
  const mc = document.getElementById('mainCanvas'), mctx = mc.getContext('2d');
  drawBackground(mctx, mc.width, mc.height, state.bg);
  drawFrame(mctx, effImgs[state.selected], charImgs[state.selected], a.meta, fIdx, mc.width/2, mc.height - 46, 1.50, state.layer);

  const ac = document.getElementById('atlasCanvas'), actx = ac.getContext('2d');
  actx.imageSmoothingEnabled = true;
  actx.clearRect(0, 0, ac.width, ac.height);
  if (effImgs[state.selected].complete) actx.drawImage(effImgs[state.selected], 0, 0, ac.width, ac.height);
  for (let i = 0; i < 9; i++) {{
    const sp = a.meta.imgs[i];
    const x = sp.x0 * 2, y = sp.y0 * 2, w = sp.w * 2, h = sp.h * 2;
    actx.strokeStyle = i === fIdx ? '#fbbf24' : 'rgba(255,255,255,0.22)';
    actx.lineWidth = i === fIdx ? 3 : 1;
    actx.strokeRect(x, y, w, h);
    actx.fillStyle = i === fIdx ? '#fbbf24' : 'rgba(255,255,255,0.75)';
    actx.font = 'bold 11px monospace'; actx.fillText('F' + i, x + 4, y + 13);
  }}
  document.getElementById('frameIndicator').textContent = `F${{fIdx}}/8`;
}}

function tick(ts) {{
  if (!state.lastTs) state.lastTs = ts;
  const dt = (ts - state.lastTs) / 1000; state.lastTs = ts;
  if (state.playing) {{
    state.acc += dt;
    const step = 1 / state.fps;
    while (state.acc >= step) {{ state.acc -= step; state.arrIdx = (state.arrIdx + 1) % 18; }}
  }}
  renderAll();
  requestAnimationFrame(tick);
}}

document.getElementById('playBtn').onclick = (e) => {{ state.playing = !state.playing; e.target.textContent = state.playing ? '⏸ Dừng' : '▶ Phát'; e.target.classList.toggle('active', state.playing); }};
document.getElementById('prevBtn').onclick = () => {{ state.playing = false; document.getElementById('playBtn').textContent = '▶ Phát'; state.arrIdx = (state.arrIdx + 17) % 18; }};
document.getElementById('nextBtn').onclick = () => {{ state.playing = false; document.getElementById('playBtn').textContent = '▶ Phát'; state.arrIdx = (state.arrIdx + 1) % 18; }};
document.getElementById('fpsRange').oninput = (e) => {{ state.fps = +e.target.value; document.getElementById('fpsLabel').textContent = state.fps + ' FPS'; }};
document.querySelectorAll('#layerBtns button').forEach(b => b.onclick = () => {{ state.layer = +b.dataset.l; document.querySelectorAll('#layerBtns button').forEach(x => x.classList.toggle('active', x === b)); document.getElementById('cmdText').textContent = `aura ${{AURAS[state.selected].id}} ${{state.layer}}`; }});
document.querySelectorAll('#bgBtns button').forEach(b => b.onclick = () => {{ state.bg = b.dataset.bg; document.querySelectorAll('#bgBtns button').forEach(x => x.classList.toggle('active', x === b)); }});
document.querySelectorAll('.copy-btn').forEach(b => b.onclick = () => {{
  const map = {{ cmd: 'cmdText', sql: 'sqlText', hex: 'hexText' }};
  navigator.clipboard?.writeText(document.getElementById(map[b.dataset.copy]).textContent).then(() => showToast('Đã copy!'));
}});

selectAura(0);
requestAnimationFrame(tick);
</script>
</body>
</html>
"""
    out_path = ROOT / "docs" / "mockups" / "aura_studio_285_294.html"
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(html, encoding="utf-8")
    return out_path


def main():
    ARTIFACT_SCRATCH.mkdir(parents=True, exist_ok=True)
    f_title = load_vn_font(13)
    f_sub = load_vn_font(11)

    data_bytes = build_data_effect_bytes()
    meta = verify_data_effect(data_bytes)
    print(f"DataEffect verified: {meta['size']} bytes, x0/y0 <= 124")

    tw, th = 276, 310
    preview = Image.new("RGBA", (tw * 5, th * 2), (10, 14, 26, 255))
    studio_records = []
    inline_records = []

    for idx, aura in enumerate(AURAS):
        eff_id = aura["id"]
        sheet4 = Image.new("RGBA", (SHEET_W4, SHEET_H4), (0, 0, 0, 0))
        frames4 = []
        for f in range(N_FRAMES):
            fr = render_hd_aura_frame(aura, f)
            frames4.append(fr)
            sheet4.paste(fr, ((f % COLS) * CELL_W4, (f // COLS) * CELL_H4))

        # Write smooth LANCZOS-scaled PNGs at x1, x2, x3, x4 in BOTH data/ and New/data/
        for z in (4, 3, 2, 1):
            img_z = sheet4 if z == 4 else sheet4.resize((SHEET_W1 * z, SHEET_H1 * z), Image.LANCZOS)
            for base_dir in (ROOT / "data", ROOT / "New" / "data"):
                out_png = base_dir / "effect" / f"x{z}" / f"ImgEffect_{eff_id}.png"
                out_png.parent.mkdir(parents=True, exist_ok=True)
                img_z.save(out_png, format="PNG", optimize=True)

        for base_dir in (ROOT / "data", ROOT / "New" / "data"):
            out_dat = base_dir / "effdata" / f"DataEffect_{eff_id}"
            out_dat.parent.mkdir(parents=True, exist_ok=True)
            out_dat.write_bytes(data_bytes)

        char_x4 = assemble_real_character_x4(aura["parts"])
        ct_icon = load_real_icon_x4(aura["costume_icon"])
        set_icon = load_real_icon_x4(aura["set_icon"])

        # Studio gets crisp quantized x4 sheets (tiny file size, razor-sharp HD!)
        sheet4_b64 = img_to_b64(sheet4, quantize_colors=128)
        char4_b64 = img_to_b64(char_x4, quantize_colors=128)
        ct_sm_ic = ct_icon.copy(); ct_sm_ic.thumbnail((64, 64), Image.LANCZOS)
        st_sm_ic = set_icon.copy(); st_sm_ic.thumbnail((64, 64), Image.LANCZOS)
        ct_b64 = img_to_b64(ct_sm_ic)
        set_b64 = img_to_b64(st_sm_ic)

        studio_records.append({
            **{k: v for k, v in aura.items() if k != "parts"},
            "sheet_b64": sheet4_b64,
            "char_b64": char4_b64,
            "ct_icon_b64": ct_b64,
            "set_icon_b64": set_b64,
            "meta": meta,
        })

        # Inline chat artifact gets smooth HD x2 sprites (quantized 96 colors -> crisp & fast!)
        sheet2_q = img_to_b64(sheet4.resize((SHEET_W1 * 2, SHEET_H1 * 2), Image.LANCZOS), quantize_colors=96)
        char2_q = img_to_b64(char_x4.resize((CELL_W1 * 2, CELL_H1 * 2), Image.LANCZOS), quantize_colors=96)
        ct_i = ct_icon.copy(); ct_i.thumbnail((48, 48), Image.LANCZOS)
        st_i = set_icon.copy(); st_i.thumbnail((48, 48), Image.LANCZOS)
        inline_records.append({
            "id": eff_id, "badge_id": aura["badge_id"], "short": aura["short"],
            "name": aura["name"], "costume_id": aura["costume_id"],
            "costume_name": aura["costume_name"], "set_label": aura["set_label"],
            "color": aura["palette"][2],
            "sheet2_b64": sheet2_q, "char2_b64": char2_q,
            "ct_b64": img_to_b64(ct_i, quantize_colors=64),
            "set_b64": img_to_b64(st_i, quantize_colors=64),
        })

        # Compose QA contact sheet tile on smooth Đảo Kame-toned dark-blue backdrop
        tx, ty = (idx % 5) * tw, (idx // 5) * th
        tile = Image.new("RGBA", (tw, th), (12, 18, 34, 255))
        td = ImageDraw.Draw(tile)
        td.rounded_rectangle([6, 6, tw - 6, th - 6], radius=12, fill=(22, 42, 74, 255), outline=(72, 102, 148, 255), width=2)
        tile.alpha_composite(frames4[2], (18, 8))
        tile.alpha_composite(char_x4, (18, 8))
        ct_t = ct_icon.copy(); ct_t.thumbnail((28, 28), Image.LANCZOS)
        st_t = set_icon.copy(); st_t.thumbnail((28, 28), Image.LANCZOS)
        td.rectangle([tw - 40, 14, tw - 12, 42], fill=(8, 13, 26, 220), outline=(96, 165, 250, 220))
        tile.alpha_composite(ct_t, (tw - 40 + (28 - ct_t.width)//2, 14 + (28 - ct_t.height)//2))
        td.rectangle([tw - 40, 46, tw - 12, 74], fill=(8, 13, 26, 220), outline=(251, 191, 36, 220))
        tile.alpha_composite(st_t, (tw - 40 + (28 - st_t.width)//2, 46 + (28 - st_t.height)//2))
        td.text((14, 262), f"#{eff_id} {aura['short']} · {aura['costume_name']}", fill=(251, 191, 36, 255), font=f_title)
        td.text((14, 282), aura["set_label"], fill=(226, 232, 240, 255), font=f_sub)
        preview.alpha_composite(tile, (tx, ty))
        print(f"HD Aura #{eff_id} OK | x4={len(sheet4_b64)*3/4/1024:.1f}KB | inline_x2={len(sheet2_q)/1024:.1f}KB")

    preview_path = ARTIFACT_SCRATCH / "auras_preview_285_294.png"
    preview.convert("RGB").save(preview_path, format="PNG")
    inline_path = ARTIFACT_SCRATCH / "inline_assets.json"
    inline_path.write_text(json.dumps(inline_records, ensure_ascii=False), encoding="utf-8")
    html_path = build_html_studio(studio_records)
    print(f"Preview PNG: {preview_path}")
    print(f"Inline JSON: {inline_path} ({inline_path.stat().st_size/1024:.1f} KB)")
    print(f"HTML Studio: {html_path} ({html_path.stat().st_size/1024:.1f} KB)")


if __name__ == "__main__":
    main()
