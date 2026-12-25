#!/usr/bin/env python3
"""
Dragon Boy Authentic Pixel-Art Aura Generator (IDs 285..294) + Real Sprite Mockup Builder.

Replaces blurry/plastic vector gradients with 100% crisp 2D Dragon Boy pixel-art cel-shading:
  - ZERO GaussianBlur!
  - Native x2 resolution: 120x124 per cell, 3x3 sheet = 360x372 px
  - Stepped 3-4 tone anime Ki palette + crisp 1px dark/deep-saturated outer contour
  - Sharp upward-sweeping jagged anime Ki tongues & detached rising pixel embers
  - Pixel-art ground shockwave ring + wind kicks left/right (classic Dragon Boy gồng Ki!)
  - Image.NEAREST scaling to x1 (180x186), x3 (540x558), x4 (720x744)
  - Exact NRO DataEffect binary (142 B, x0,y0,w,h <= 124, dx=-30, dy=-56, arr_len=18, tail=0000)

Also extracts REAL Dragon Boy game sprites directly from `git HEAD:data/icon/x2/<id>.png`
(with fallback to `New/data/icon/x2/<id>.png`) to assemble the 10 REAL standing characters
and display real Costume/Set icons in BOTH:
  - docs/mockups/aura_studio_285_294.html
  - scratch/inline_assets.json (for inline chat artifact)
  - scratch/auras_preview_285_294.png (QA contact sheet)
"""

import base64
import io
import json
import math
import os
import random
import struct
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
ARTIFACT_SCRATCH = Path(
    r"C:\Users\dangc\.gemini\antigravity\brain\5a7a8e59-a607-4d18-a7a3-e2b71cddfd4e\scratch"
)

COLS, ROWS = 3, 3
N_FRAMES = COLS * ROWS  # 9
CELL_W1, CELL_H1 = 60, 62
SHEET_W1, SHEET_H1 = COLS * CELL_W1, ROWS * CELL_H1  # 180 x 186

# Native x2 Dragon Boy pixel-art resolution!
CELL_W2, CELL_H2 = CELL_W1 * 2, CELL_H1 * 2  # 120 x 124
SHEET_W2, SHEET_H2 = COLS * CELL_W2, ROWS * CELL_H2  # 360 x 372

DX1, DY1 = -30, -56
CX, FOOT_Y = 60, 112  # Feet anchor inside x2 cell (exact 2x of (30, 56))
MID_Y = 76
ARR_FRAMES = [f for f in range(N_FRAMES) for _ in (0, 1)]  # 18 entries

# Each aura: (outline, dark, mid, bright, core) — 5 crisp cel-shaded Dragon Boy tones!
AURAS = [
    {
        "id": 285, "badge_id": 41, "code": "UI_SILVER",
        "name": "Hào Quang Bản Năng Vô Cực", "short": "Vô Cực",
        "costume_id": 1878, "costume_name": "CT Gogeta Super UI",
        "costume_icon": 29228, "set_icon": 7852,
        "set_label": "SKH Thần Vũ Trụ Kaio (5/5) / CT UI (#1878, #1885)",
        "parts": {"head": (29228, -4, -20), "body": (29288, -4, -9), "leg": (29304, 6, 2)},
        "palette": ["#1e3a8a", "#3b82f6", "#7dd3fc", "#e0f2fe", "#ffffff"],
        "options": '[{"param":10,"id":50},{"param":10,"id":77},{"param":103,"id":10},{"param":5,"id":14}]',
        "kind": "ui",
    },
    {
        "id": 286, "badge_id": 42, "code": "UE_HAKAI",
        "name": "Hào Quang Bản Năng Hủy Diệt", "short": "Hủy Diệt",
        "costume_id": 1894, "costume_name": "CT Vegito CC Ultra Ego",
        "costume_icon": 26224, "set_icon": 6315,
        "set_label": "Set Thần Hủy Diệt (5/5) / CT Ego (#1879, #1886, #1894)",
        "parts": {"head": (26217, -3, -22), "body": (26262, -5, -9), "leg": (26274, 4, 0)},
        "palette": ["#2e1065", "#7e22ce", "#c026d3", "#f0abfc", "#fdf4ff"],
        "options": '[{"param":12,"id":50},{"param":8,"id":77},{"param":103,"id":8},{"param":6,"id":14}]',
        "kind": "ue",
    },
    {
        "id": 287, "badge_id": 43, "code": "SSJ_DIVINE",
        "name": "Hào Quang Siêu Xayda Thần Long", "short": "SSJ Vàng",
        "costume_id": 1891, "costume_name": "CT Vegito CC SSJ3",
        "costume_icon": 26176, "set_icon": 7852,
        "set_label": "SKH Trái Đất 5/5 (Songoku/Kirin/TXH) / CT SSJ1–3",
        "parts": {"head": (26169, -26, -22), "body": (26262, -5, -9), "leg": (26274, 4, 0)},
        "palette": ["#78350f", "#d97706", "#facc15", "#fef08a", "#ffffff"],
        "options": '[{"param":11,"id":50},{"param":9,"id":77},{"param":103,"id":9},{"param":5,"id":5}]',
        "kind": "gold",
    },
    {
        "id": 288, "badge_id": 44, "code": "FROST_EMP",
        "name": "Hào Quang Thần Kiếm Băng Giá", "short": "Băng Giá",
        "costume_id": 1877, "costume_name": "CT Gogeta Super Blue",
        "costume_icon": 29216, "set_icon": 7854,
        "set_label": "SKH Cadic / CadicM (5/5) / CT Blue (#1877, #1884, #1893)",
        "parts": {"head": (29216, -4, -20), "body": (29288, -4, -9), "leg": (29304, 6, 2)},
        "palette": ["#0c4a6e", "#0284c7", "#22d3ee", "#a5f3fc", "#ecfeff"],
        "options": '[{"param":8,"id":50},{"param":12,"id":77},{"param":103,"id":10},{"param":5,"id":94}]',
        "kind": "frost",
    },
    {
        "id": 289, "badge_id": 45, "code": "PHOENIX_FIRE",
        "name": "Hào Quang Phượng Hoàng Lửa", "short": "Phượng Hoàng",
        "costume_id": 1892, "costume_name": "CT Vegito CC God",
        "costume_icon": 26200, "set_icon": 4647,
        "set_label": "Full Set Thần Linh (5/5) / CT Vegito God (#1892)",
        "parts": {"head": (26193, -2, -22), "body": (26262, -5, -9), "leg": (26274, 4, 0)},
        "palette": ["#450a0a", "#b91c1c", "#f97316", "#fde047", "#fffbeb"],
        "options": '[{"param":12,"id":50},{"param":8,"id":77},{"param":103,"id":8},{"param":5,"id":5}]',
        "kind": "phoenix",
    },
    {
        "id": 290, "badge_id": 46, "code": "DARK_THUNDER",
        "name": "Hào Quang Lôi Thần Hắc Ám", "short": "Lôi Hắc Ám",
        "costume_id": 1881, "costume_name": "CT Gogeta Xeno Base",
        "costume_icon": 29210, "set_icon": 6310,
        "set_label": "Full Set Hủy Diệt (5/5) / CT Xeno/Vegito Base/Vegeta Đen",
        "parts": {"head": (29210, -4, -20), "body": (25685, -4, -9), "leg": (25701, 6, 2)},
        "palette": ["#0f0a2c", "#3730a3", "#7c3aed", "#22d3ee", "#e0f2fe"],
        "options": '[{"param":11,"id":50},{"param":8,"id":77},{"param":103,"id":11},{"param":5,"id":14}]',
        "kind": "thunder",
    },
    {
        "id": 291, "badge_id": 47, "code": "EMERALD_DRAGON",
        "name": "Hào Quang Long Hồn Ngọc Lục Bảo", "short": "Long Ngọc",
        "costume_id": 1873, "costume_name": "CT Broly Super SSJ3",
        "costume_icon": 28193, "set_icon": 7853,
        "set_label": "SKH Namếc 5/5 (Ốc Tiêu/Picolo/Daimao/Nail) / CT Broly",
        "parts": {"head": (28186, -17, -29), "body": (28194, -6, -29), "leg": (28210, 0, -1)},
        "palette": ["#022c22", "#047857", "#10b981", "#6ee7b7", "#fef08a"],
        "options": '[{"param":9,"id":50},{"param":11,"id":77},{"param":103,"id":11},{"param":5,"id":95}]',
        "kind": "dragon",
    },
    {
        "id": 292, "badge_id": 48, "code": "ARCHANGEL",
        "name": "Hào Quang Thiên Sứ Thánh Quang", "short": "Thiên Sứ",
        "costume_id": 1888, "costume_name": "CT Ultimate Hearts",
        "costume_icon": 28154, "set_icon": 10165,
        "set_label": "Full Set Thiên Sứ (5/5) / CT Hearts (#1888) / Gohan SSJ2",
        "parts": {"head": (28154, 0, -22), "body": (28156, -8, -21), "leg": (28172, 5, 0)},
        "palette": ["#78350f", "#d97706", "#facc15", "#fef9c3", "#ffffff"],
        "options": '[{"param":8,"id":50},{"param":12,"id":77},{"param":103,"id":12},{"param":6,"id":94}]',
        "kind": "angel",
    },
    {
        "id": 293, "badge_id": 49, "code": "BLOOD_DEMON",
        "name": "Hào Quang Huyết Ma Chiến Thần", "short": "Huyết Ma",
        "costume_id": 1874, "costume_name": "CT Gogeta Super Base",
        "costume_icon": 29210, "set_icon": 6320,
        "set_label": "SKH Kakarot / Nappa (5/5) / CT Gogeta Super Base (#1874)",
        "parts": {"head": (29210, -4, -20), "body": (29288, -4, -9), "leg": (29304, 6, 2)},
        "palette": ["#27030e", "#881337", "#e11d48", "#fb7185", "#ffe4e6"],
        "options": '[{"param":13,"id":50},{"param":7,"id":77},{"param":103,"id":7},{"param":7,"id":5}]',
        "kind": "blood",
    },
    {
        "id": 294, "badge_id": 50, "code": "COSMIC_NEBULA",
        "name": "Hào Quang Tinh Tú Vũ Trụ", "short": "Vũ Trụ",
        "costume_id": 1880, "costume_name": "CT Gogeta Super UI-Ego",
        "costume_icon": 29240, "set_icon": 29240,
        "set_label": "Full Set +10 (5/5) / CT UI-Ego (#1880, #1887)",
        "parts": {"head": (29240, -4, -24), "body": (29288, -4, -9), "leg": (29304, 6, 2)},
        "palette": ["#1e1b4b", "#4f46e5", "#38bdf8", "#e879f9", "#fef08a"],
        "options": '[{"param":10,"id":50},{"param":10,"id":77},{"param":103,"id":10},{"param":6,"id":5}]',
        "kind": "cosmic",
    },
]

_ICON_CACHE = {}


def load_real_icon_x2(icon_id):
    if icon_id in _ICON_CACHE:
        return _ICON_CACHE[icon_id]
    # 1. Local New/data/icon/x2/
    p = ROOT / "New" / "data" / "icon" / "x2" / f"{icon_id}.png"
    if p.exists():
        im = Image.open(p).convert("RGBA")
        _ICON_CACHE[icon_id] = im
        return im
    # 2. Git HEAD:data/icon/x2/
    r = subprocess.run(["git", "show", f"HEAD:data/icon/x2/{icon_id}.png"], capture_output=True)
    if r.returncode == 0 and r.stdout:
        im = Image.open(io.BytesIO(r.stdout)).convert("RGBA")
        _ICON_CACHE[icon_id] = im
        return im
    raise FileNotFoundError(f"Icon {icon_id} not found in New/data/icon/x2 or git HEAD")


def assemble_real_character_x2(parts_dict):
    """
    Assemble REAL Dragon Boy standing character into a 120x124 RGBA sprite anchored
    at feet (CX=60, FOOT_Y=112), using NRO's real leg -> body -> head stacking logic.
    Notice: sprint4a costume parts have HUGE custom heads (like Broly 100x125 x2),
    so we anchor leg bottom cleanly at FOOT_Y, body bottom slightly overlapping leg top,
    and head bottom cleanly at shoulder/collar — giving faithful crisp NRO proportions!
    """
    leg = load_real_icon_x2(parts_dict["leg"][0])
    body = load_real_icon_x2(parts_dict["body"][0])
    head = load_real_icon_x2(parts_dict["head"][0])

    def trim_rgba(im):
        bb = im.getbbox()
        return im.crop(bb) if bb else im

    leg_t = trim_rgba(leg)
    body_t = trim_rgba(body)
    head_t = trim_rgba(head)

    # Scale huge custom heads/bodies proportionally down ONLY if character exceeds cell height
    # Standard NRO x2 warrior stands ~62–72px tall (inside 120x124 cell!)
    raw_h = leg_t.height + body_t.height + head_t.height - 20
    scale = 1.0
    if raw_h > 92:
        scale = 92.0 / raw_h
        # Wait: prefer gentle clean scaling so Broly stays bulkier than Gogeta!
        scale = max(0.54, min(0.88, scale))
        leg_t = leg_t.resize((max(1, int(leg_t.width * scale)), max(1, int(leg_t.height * scale))), Image.NEAREST)
        body_t = body_t.resize((max(1, int(body_t.width * scale)), max(1, int(body_t.height * scale))), Image.NEAREST)
        head_t = head_t.resize((max(1, int(head_t.width * scale)), max(1, int(head_t.height * scale))), Image.NEAREST)

    canvas = Image.new("RGBA", (CELL_W2, CELL_H2), (0, 0, 0, 0))
    # Stack leg -> body -> head with authentic NRO overlap (feet grounded at FOOT_Y - 2)
    ly = FOOT_Y - 2 - leg_t.height
    lx = CX - leg_t.width // 2

    by = ly - body_t.height + max(6, int(body_t.height * 0.28))
    bx = CX - body_t.width // 2

    # For SSJ3 long-hair heads (Vegito/Broly), anchor from neck/chin depth capped cleanly
    # so long trailing hair stays behind shoulders instead of sliding the face down onto chest!
    head_overlap = max(8, int(min(head_t.height, 46) * 0.30))
    hy = by - head_t.height + head_overlap
    # If SSJ3 hair is super tall (>55px), nudge head slightly down toward face center
    if head_t.height > 55:
        hy = by - int(head_t.height * 0.56)
    hx = CX - head_t.width // 2

    # Subtle ground drop shadow ellipse under boots
    sd = ImageDraw.Draw(canvas)
    sd.ellipse([CX - 18, FOOT_Y - 7, CX + 18, FOOT_Y + 1], fill=(0, 0, 0, 110))

    canvas.alpha_composite(leg_t, (max(0, lx), max(0, ly)))
    # Long SSJ3 hair goes BEHIND torso so chest armor/gi shows cleanly!
    if head_t.height > 55:
        canvas.alpha_composite(head_t, (max(0, hx), max(0, hy)))
        canvas.alpha_composite(body_t, (max(0, bx), max(0, by)))
    else:
        canvas.alpha_composite(body_t, (max(0, bx), max(0, by)))
        canvas.alpha_composite(head_t, (max(0, hx), max(0, hy)))
    return canvas


def hex_rgba(h, a=255):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), int(max(0, min(255, a))))


def add_pixel_outline(img, outline_rgba):
    """Crisp 4-neighbor 1px Dragon Boy sprite contour around non-transparent pixels."""
    w, h = img.size
    px = img.load()
    out = img.copy()
    opx = out.load()
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            if px[x, y][3] == 0:
                if (px[x-1, y][3] > 60 or px[x+1, y][3] > 60 or
                        px[x, y-1][3] > 60 or px[x, y+1][3] > 60):
                    opx[x, y] = outline_rgba
    return out


def spiky_ki_tongue_poly(cx, foot_y, rx, height, phase, n_tongues=13, seed=0.0, lean=0.0):
    """
    Generate authentic asymmetric Dragon Boy / DBZ Ki flame aura polygon:
    organic jagged upward-licking flame tongues (NOT a symmetric pyramid/Christmas tree!).
    """
    pts = []
    steps = n_tongues * 2 + 1
    for i in range(steps):
        u = i / (steps - 1)  # 0 (left foot) -> 0.5 (top) -> 1 (right foot)
        is_tip = (i % 2 == 1)
        side = -1 if u < 0.5 else (1 if u > 0.5 else 0)
        up = math.sin(u * math.pi)
        ang = math.pi + u * math.pi
        # Asymmetric organic phase flicker per tongue
        flick = (
            math.sin(phase * 2 + i * 2.37 + seed) * 0.55
            + math.cos(phase - i * 1.63 + seed * 1.9) * 0.45
        )
        # Tall sweeping licks near top & shoulders, tight fierce flicks near calves
        if is_tip:
            rad_mul = 1.06 + 0.22 * flick + 0.08 * up
            h_mul = 0.96 + 0.17 * flick
        else:
            rad_mul = 0.72 + 0.08 * flick
            h_mul = 0.78 + 0.08 * flick
        # Smooth organic oval silhouette tapering into fierce crown flames
        env_x = 1.0 - 0.42 * (up ** 1.55)
        x = cx + lean * up + math.cos(ang) * rx * env_x * rad_mul + (side * (1.5 + 1.5 * flick) if is_tip else 0)
        y = foot_y - 3 + math.sin(ang) * height * h_mul
        # Subtle upward pull on shoulder flame tips so they sweep UP like real Dragon Ball Ki!
        if is_tip and 0.15 < u < 0.85:
            y -= round(6 + 5 * abs(flick))
        x = round(max(4, min(CELL_W2 - 5, x)))
        y = round(max(4, min(CELL_H2 - 5, y)))
        pts.append((x, y))
    return pts


def draw_detached_ki_wisps(draw, cx, foot_y, phase, seed, c_out, c_mid, c_hi):
    """Add crisp detached upward-licking anime flame wisps around the aura perimeter."""
    rng = random.Random(int(seed * 97) + int(round(phase * 10)))
    for k in range(6):
        side = -1 if k % 2 == 0 else 1
        t = (k / 6.0 + phase / (2 * math.pi)) % 1.0
        wx = round(cx + side * (22 + (1 - t * 0.45) * rng.randint(10, 22)))
        wy = round(foot_y - 12 - t * 84)
        wh = rng.randint(8, 15)
        ww = rng.randint(3, 5)
        tilt = side * rng.randint(1, 4)
        poly = [
            (wx - ww, wy),
            (wx + tilt, wy - wh),
            (wx + ww, wy - 2),
            (wx + tilt // 2, wy + 3),
        ]
        draw.polygon(poly, fill=c_mid, outline=c_out)
        draw.line([(wx, wy - 1), (wx + tilt // 2, wy - wh + 3)], fill=c_hi, width=1)


def draw_pixel_bolt(draw, p0, p1, c_out, c_core, rng, segs=6, amp=7):
    x0, y0 = p0
    x1, y1 = p1
    dx, dy = x1 - x0, y1 - y0
    dist = max(1.0, math.hypot(dx, dy))
    nx, ny = -dy / dist, dx / dist
    pts = [(round(x0), round(y0))]
    for i in range(1, segs):
        t = i / segs
        off = rng.uniform(-amp, amp)
        pts.append((round(x0 + dx * t + nx * off), round(y0 + dy * t + ny * off)))
    pts.append((round(x1), round(y1)))
    draw.line(pts, fill=c_out, width=3)
    draw.line(pts, fill=c_core, width=1)


def draw_pixel_sparkle(draw, x, y, r, color):
    x, y, r = round(x), round(y), max(1, round(r))
    draw.line([(x - r, y), (x + r, y)], fill=color, width=1)
    draw.line([(x, y - r), (x, y + r)], fill=color, width=1)
    if r >= 3:
        draw.point((x, y), fill=(255, 255, 255, 255))


def draw_pixel_diamond(draw, x, y, rx, ry, fill, outline):
    x, y = round(x), round(y)
    pts = [(x, y - ry), (x + rx, y), (x, y + ry), (x - rx, y)]
    draw.polygon(pts, fill=fill, outline=outline)


def draw_pixel_wing_pair(draw, cx, mid_y, phase, c_out, c_mid, c_hi, c_core, style="phoenix"):
    flap = round(math.sin(phase) * 4)
    for side in (-1, 1):
        # 4 stepped sharp feather blades sweeping upward and outward (Dragon Boy pixel style)
        for k in range(4):
            y_base = mid_y + 10 - k * 5
            x_base = cx + side * 12
            span_x = 50 - k * 6
            y_tip = mid_y - (32 - k * 7) + flap + (2 if k % 2 else 0)
            x_tip = cx + side * span_x
            mid_x = cx + side * (span_x * 0.62)
            mid_y_pt = y_base - 10 + flap // 2
            blade = [
                (round(x_base), round(y_base + 4)),
                (round(mid_x), round(mid_y_pt + 6)),
                (round(x_tip), round(y_tip)),
                (round(mid_x), round(mid_y_pt - 5)),
                (round(x_base), round(y_base - 4)),
            ]
            draw.polygon(blade, fill=c_mid if style == "phoenix" else c_hi, outline=c_out)
            inner = [
                (round(x_base + side * 3), round(y_base + 1)),
                (round(mid_x), round(mid_y_pt)),
                (round(x_tip - side * 5), round(y_tip + 3)),
                (round(mid_x), round(mid_y_pt - 3)),
            ]
            draw.polygon(inner, fill=c_hi if style == "phoenix" else c_core)


def render_pixel_aura_frame(aura, frame_idx):
    eff_id = aura["id"]
    kind = aura["kind"]
    c0, c1, c2, c3, c4 = [hex_rgba(x, 255) for x in aura["palette"]]
    phase = 2.0 * math.pi * frame_idx / N_FRAMES
    rng = random.Random(eff_id * 131 + frame_idx * 19)

    # Layer A: Main cel-shaded Ki flame body (semi-transparent where needed so map shows nicely)
    ki = Image.new("RGBA", (CELL_W2, CELL_H2), (0, 0, 0, 0))
    kd = ImageDraw.Draw(ki)

    n_tongues = {"ui": 14, "angel": 12, "dragon": 13, "cosmic": 13, "frost": 14}.get(kind, 15)

    # Optional back wings / crystal crown behind flame
    if kind == "phoenix":
        draw_pixel_wing_pair(kd, CX, MID_Y - 2, phase, c0, c1, c2, c3, "phoenix")
    elif kind == "angel":
        draw_pixel_wing_pair(kd, CX, MID_Y, phase, c0, c2, c3, c4, "angel")
    elif kind == "frost":
        for i in range(7):
            ang = math.radians(-165 + i * 25)
            pulse = 1.0 + 0.08 * math.sin(phase + i)
            r0, r1 = 22, round((48 if i % 2 == 0 else 40) * pulse)
            bx, by = CX + math.cos(ang) * r0, MID_Y + 4 + math.sin(ang) * r0 * 0.85
            tx, ty = CX + math.cos(ang) * r1, MID_Y + 4 + math.sin(ang) * r1 * 1.02
            nx, ny = -math.sin(ang) * 5, math.cos(ang) * 5
            kd.polygon([(round(bx+nx), round(by+ny)), (round(tx), round(ty)), (round(bx-nx), round(by-ny))],
                       fill=(c2[0], c2[1], c2[2], 230), outline=c0)
            kd.polygon([(round(bx+nx*0.3), round(by+ny*0.3)), (round(tx), round(ty)), (round(bx-nx*0.3), round(by-ny*0.3))],
                       fill=(c4[0], c4[1], c4[2], 235))

    # Outer saturated sharp anime Ki layer (semi-translucent so real map shows through!)
    p_outer = spiky_ki_tongue_poly(CX, FOOT_Y, 41, 90, phase, n_tongues=n_tongues, seed=eff_id * 0.3)
    kd.polygon(p_outer, fill=(c1[0], c1[1], c1[2], 195))

    # Mid bright cel-shaded band
    p_mid = spiky_ki_tongue_poly(CX, FOOT_Y - 1, 33, 79, phase + 0.6, n_tongues=n_tongues - 2, seed=eff_id * 0.9)
    kd.polygon(p_mid, fill=(c2[0], c2[1], c2[2], 215))

    # Inner highlight band
    p_in = spiky_ki_tongue_poly(CX, FOOT_Y - 2, 24, 65, phase + 1.2, n_tongues=max(7, n_tongues - 4), seed=eff_id * 1.5)
    kd.polygon(p_in, fill=(c3[0], c3[1], c3[2], 185))

    # Crisp detached rising flame wisps around the perimeter (authentic DBZ/NRO Ki energy!)
    draw_detached_ki_wisps(kd, CX, FOOT_Y, phase, eff_id * 0.7, (c0[0], c0[1], c0[2], 235), (c2[0], c2[1], c2[2], 225), c4)

    # Crisp vertical white-hot Dragon Boy Ki flare streaks rising from ground
    for k in range(6):
        u = (k / 5.0) - 0.5
        t = (frame_idx / N_FRAMES + k * 0.21) % 1.0
        sx = round(CX + u * 44)
        y0 = round(FOOT_Y - 6 - t * 14)
        y1 = round(y0 - (22 + (1 - abs(u)) * 30))
        kd.polygon([(sx - 2, y0), (sx, max(12, y1)), (sx + 2, y0)], fill=(c4[0], c4[1], c4[2], 195))

    # Clean Dragon Boy pixel hollow window in the chest/face area so the REAL sprite reads razor-sharp!
    hollow_d = ImageDraw.Draw(ki)
    hollow_d.ellipse([CX - 15, MID_Y - 22, CX + 15, MID_Y + 20], fill=(0, 0, 0, 0))

    # Add crisp 1px dark/deep-saturated Dragon Boy pixel contour around the Ki flames!
    ki = add_pixel_outline(ki, (c0[0], c0[1], c0[2], 240))

    # Layer B: Ground shockwave ring & wind kicks (classic Dragon Boy gồng Ki!)
    gd = ImageDraw.Draw(ki)
    pr = round(math.sin(phase) * 2)
    gd.ellipse([CX - 43 - pr, FOOT_Y - 11, CX + 43 + pr, FOOT_Y + 3], outline=c0, width=3)
    gd.ellipse([CX - 42 - pr, FOOT_Y - 10, CX + 42 + pr, FOOT_Y + 2], outline=c2, width=1)
    gd.ellipse([CX - 34, FOOT_Y - 8, CX + 34, FOOT_Y], outline=c4, width=1)
    # Outward jagged wind-gust dust kicks left & right of boots
    for side in (-1, 1):
        kick = round(math.sin(phase + (0 if side < 0 else 1.6)) * 3)
        kx = CX + side * (36 + kick)
        gd.polygon([
            (kx, FOOT_Y - 2),
            (kx + side * 12, FOOT_Y - 6),
            (kx + side * 7, FOOT_Y - 12),
            (kx + side * 15, FOOT_Y - 13),
            (kx + side * 2, FOOT_Y - 7),
        ], fill=(c3[0], c3[1], c3[2], 235), outline=c0)

    # Layer C: Signature crisp pixel-art motif per Aura
    if kind == "ui":
        # Silver/cyan `+` star motes & micro UI electric ticks
        for i in range(10):
            t = (i / 10.0 + frame_idx / N_FRAMES) % 1.0
            sx = CX + math.sin(i * 2.1 + phase) * 38
            sy = FOOT_Y - 8 - t * 94
            draw_pixel_sparkle(gd, sx, sy, 3 if i % 2 == 0 else 2, c4 if i % 2 == 0 else c2)
        for k in range(2):
            a = phase + k * 2.9
            draw_pixel_bolt(gd, (CX + math.cos(a) * 30, MID_Y + math.sin(a) * 18),
                            (CX + math.cos(a + 0.9) * 34, MID_Y - 22 + math.sin(a) * 16),
                            c1, c4, rng, segs=5, amp=5)

    elif kind == "ue":
        # 4 Orbiting purple-black Hakai destruction spheres (pixel-art crisp!)
        for k in range(4):
            a = phase + k * (math.pi / 2)
            for tr in range(3, 0, -1):
                ta = a - tr * 0.22
                tx = round(CX + math.cos(ta) * 40)
                ty = round(MID_Y + math.sin(ta) * 16 + math.sin(ta * 2) * 8)
                rr = 4 - tr
                gd.ellipse([tx - rr, ty - rr, tx + rr, ty + rr], fill=c2)
            ox = round(CX + math.cos(a) * 40)
            oy = round(MID_Y + math.sin(a) * 16 + math.sin(a * 2) * 8)
            gd.ellipse([ox - 6, oy - 6, ox + 6, oy + 6], fill=c2, outline=c0, width=1)
            gd.ellipse([ox - 4, oy - 4, ox + 4, oy + 4], fill=(22, 4, 42, 255), outline=c4, width=1)

    elif kind == "gold":
        # Classic Dragon Boy SSJ golden pixel lightning + flying pebbles
        for k in range(4):
            side = -1 if k % 2 == 0 else 1
            draw_pixel_bolt(gd, (CX + side * rng.randint(18, 36), rng.randint(18, 48)),
                            (CX + side * rng.randint(24, 44), rng.randint(76, 108)),
                            c1, c4, rng, segs=6, amp=7)
        for i in range(6):
            t = (i / 6.0 + frame_idx / N_FRAMES) % 1.0
            px = round(CX + (-1 if i % 2 == 0 else 1) * (28 + (i % 3) * 8))
            py = round(FOOT_Y - 6 - t * 62)
            gd.rectangle([px, py, px + 2, py + 2], fill=c3, outline=c0)

    elif kind == "frost":
        for k in range(6):
            a = phase + k * (2 * math.pi / 6)
            sx = CX + math.cos(a) * 42
            sy = MID_Y + math.sin(a * 2) * 15 + math.sin(a) * 10
            draw_pixel_diamond(gd, sx, sy, 3, 6, fill=c3, outline=c0)
        for i in range(8):
            t = (i / 8.0 + frame_idx / N_FRAMES) % 1.0
            draw_pixel_sparkle(gd, CX + math.sin(i * 2.5 + phase) * 38, FOOT_Y - 12 - t * 88, 2, c4)

    elif kind == "phoenix":
        for i in range(10):
            t = (i / 10.0 + frame_idx / N_FRAMES) % 1.0
            ex = round(CX + math.sin(i * 2.3 + phase) * (16 + 34 * t))
            ey = round(FOOT_Y - 8 - t * 94)
            col = c3 if i % 2 == 0 else c2
            gd.polygon([(ex, ey - 3), (ex + 2, ey), (ex, ey + 3), (ex - 2, ey)], fill=col, outline=c0)

    elif kind == "thunder":
        for k in range(5):
            a = phase + k * (2 * math.pi / 5)
            c_hi = c4 if k % 2 == 0 else hex_rgba("#f0abfc")
            c_gl = c3 if k % 2 == 0 else c2
            draw_pixel_bolt(gd, (CX + math.cos(a) * 42, rng.randint(16, 44)),
                            (CX - math.cos(a) * 32, rng.randint(76, 108)),
                            c_gl, c_hi, rng, segs=6, amp=8)

    elif kind == "dragon":
        # Twin emerald Dragon Boy dragon coils with crisp pixel outlines & yellow eyes!
        for d_idx in range(2):
            off = d_idx * math.pi
            pts = []
            for s in range(20):
                u = s / 19.0
                ang = off + phase + u * 2.4 * math.pi
                rad = 42 * (1 - 0.14 * u)
                pts.append((round(CX + math.cos(ang) * rad), round(FOOT_Y - 10 - u * 80)))
            gd.line(pts, fill=c0, width=7)
            gd.line(pts, fill=c2, width=5)
            gd.line(pts, fill=c3, width=2)
            hx, hy = pts[-1]
            px0, py0 = pts[-3]
            ang_h = math.atan2(hy - py0, hx - px0)
            ca, sa = math.cos(ang_h), math.sin(ang_h)
            snout = [
                (round(hx + ca * 9), round(hy + sa * 9)),
                (round(hx - sa * 5), round(hy + ca * 5)),
                (round(hx - ca * 5), round(hy - sa * 5)),
                (round(hx + sa * 5), round(hy - ca * 5)),
            ]
            gd.polygon(snout, fill=c2, outline=c0)
            gd.rectangle([round(hx + ca * 2 - 1), round(hy + sa * 2 - 1),
                          round(hx + ca * 2 + 1), round(hy + sa * 2 + 1)], fill=c4)

    elif kind == "angel":
        # Sacred golden pixel hexagram under feet + crisp golden halo over head
        for off in (0.0, math.pi / 3):
            tri = [(round(CX + math.cos(phase + off + k * 2 * math.pi / 3) * 40),
                    round(FOOT_Y - 4 + math.sin(phase + off + k * 2 * math.pi / 3) * 7)) for k in range(3)]
            gd.polygon(tri, outline=c3)
        gd.ellipse([CX - 17, 13, CX + 17, 22], outline=c0, width=4)
        gd.ellipse([CX - 16, 14, CX + 16, 21], outline=c2, width=2)
        gd.ellipse([CX - 15, 15, CX + 15, 20], outline=c4, width=1)
        for i in range(6):
            t = (i / 6.0 + frame_idx / N_FRAMES) % 1.0
            draw_pixel_sparkle(gd, CX + math.sin(i * 1.9 + phase) * 42, 20 + t * 82, 2, c4)

    elif kind == "blood":
        # Sharp crimson pixel crescent slashes (ImgEffect_252 style!)
        for k in range(3):
            a = phase + k * (2 * math.pi / 3)
            sx = round(CX + math.cos(a) * 32)
            sy = round(MID_Y - 8 + math.sin(a) * 20)
            gd.arc([sx - 16, sy - 9, sx + 16, sy + 9], start=math.degrees(a), end=math.degrees(a) + 125, fill=c0, width=5)
            gd.arc([sx - 15, sy - 8, sx + 15, sy + 8], start=math.degrees(a) + 6, end=math.degrees(a) + 119, fill=c2, width=3)
            gd.arc([sx - 14, sy - 7, sx + 14, sy + 7], start=math.degrees(a) + 14, end=math.degrees(a) + 112, fill=c4, width=1)
        for i in range(6):
            t = (i / 6.0 + frame_idx / N_FRAMES) % 1.0
            dx = round(CX + math.cos(i * 2.5 + phase) * 34)
            dy = round(FOOT_Y - 8 - t * 84)
            gd.rectangle([dx, dy, dx + 2, dy + 3], fill=c2, outline=c0)

    elif kind == "cosmic":
        # Crisp pixel tilted galaxy rings + 4-point twinkling pixel stars
        for tilt, col, spd in [(0.34, c2, 1.0), (-0.42, c3, -1.0)]:
            pts = []
            for s in range(36):
                a = s / 36 * 2 * math.pi
                ox, oy = math.cos(a) * 46, math.sin(a) * 12
                pts.append((round(CX + ox * math.cos(tilt) - oy * math.sin(tilt)),
                            round(MID_Y + ox * math.sin(tilt) + oy * math.cos(tilt))))
            gd.line(pts + [pts[0]], fill=c0, width=3)
            gd.line(pts + [pts[0]], fill=col, width=1)
            pa = phase * spd + (0.6 if tilt > 0 else 2.8)
            ox, oy = math.cos(pa) * 46, math.sin(pa) * 12
            px = round(CX + ox * math.cos(tilt) - oy * math.sin(tilt))
            py = round(MID_Y + ox * math.sin(tilt) + oy * math.cos(tilt))
            gd.ellipse([px - 4, py - 4, px + 4, py + 4], fill=c4, outline=c0)
            gd.ellipse([px - 2, py - 2, px + 2, py + 2], fill=col)
        for i in range(8):
            ang = i * 2.399 + phase
            draw_pixel_sparkle(gd, CX + math.cos(ang) * 36, MID_Y + math.sin(ang) * 34, 3 if i % 2 == 0 else 2, c4 if i % 2 == 0 else c2)

    return ki


def build_data_effect_bytes():
    buf = bytearray()
    buf.append(N_FRAMES)
    for i in range(N_FRAMES):
        col = i % COLS
        row = i // COLS
        x0 = col * CELL_W1
        y0 = row * CELL_H1
        buf.extend(struct.pack("BBBBB", i, x0, y0, CELL_W1, CELL_H1))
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
    assert n_img == N_FRAMES
    imgs = []
    for _ in range(n_img):
        iid, x0, y0, w, h = struct.unpack_from("BBBBB", b, pos); pos += 5
        assert x0 <= 127 and y0 <= 127 and w <= 127 and h <= 127
        imgs.append({"id": iid, "x0": x0, "y0": y0, "w": w, "h": h})
    n_fr, = struct.unpack_from(">H", b, pos); pos += 2
    frames = []
    for _ in range(n_fr):
        np = b[pos]; pos += 1
        parts = [dict(zip(("dx", "dy", "imgId"), struct.unpack_from(">hhB", b, pos + 5 * k))) for k in range(np)]
        pos += 5 * np
        frames.append(parts)
    arr_len, = struct.unpack_from(">H", b, pos); pos += 2
    arr = list(struct.unpack_from(f">{arr_len}H", b, pos)); pos += arr_len * 2
    assert b[pos:] == b"\x00\x00"
    return {"n_img": n_img, "imgs": imgs, "frames": frames, "arr": arr, "size": len(b), "hex": b.hex()}


def img_to_b64(im, quantize=False):
    buf = io.BytesIO()
    if quantize:
        im = im.quantize(colors=64, method=Image.FASTOCTREE, dither=0)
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
<title>Dragon Boy Aura Studio — 10 Hào Quang Pixel-Art (#285 – #294) + Set/CT Thật</title>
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
  canvas, img.pix {{ image-rendering: pixelated; image-rendering: crisp-edges; }}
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
    <h1>Dragon Boy Aura Studio <span class="pill">Pixel-Art Chuẩn Game + Icon Thật</span></h1>
    <p>10 bộ hào quang pixel-art cel-shaded (<b>#285–#294</b>) không mờ nhựa, ghép trực tiếp với <b>nhân vật &amp; icon cải trang/set đồ thật</b> trích từ repo <code>data/icon/x2/</code>.</p>
  </div>
  <div class="stats-row">
    <div class="stat-chip">Effect: <b>#285–#294</b></div>
    <div class="stat-chip">Scale: <b>NEAREST pixel-art</b></div>
    <div class="stat-chip">DataEffect: <b>142 B</b></div>
    <div class="stat-chip">Auto-Aura: <b>Full Set 5/5 + CT VIP</b></div>
  </div>
</header>

<div class="layout">
  <aside class="sidebar">
    <div class="sidebar-title"><span>10 Bộ Hào Quang Dragon Boy</span><span id="frameIndicator">F0/8</span></div>
    <div class="aura-grid" id="auraGrid"></div>
  </aside>
  <main class="stage-col">
    <section class="stage-card">
      <div class="viewport-wrap">
        <div class="viewport-badge">
          <span class="vchip" id="vBadgeId">ID #285</span>
          <span class="vchip" id="vBadgeCostume">CT #1878</span>
          <span class="vchip">142 B · Pixel-Art</span>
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
            <img class="pix" id="bindCtIcon" alt="CT" />
            <div><b id="bindCtName"></b><div style="font-size:11px;color:#94a3b8;">Slot 5 (Cải trang)</div></div>
          </div>
          <div class="bind-row">
            <img class="pix" id="bindSetIcon" alt="Set" />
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
        <div style="font-size:11px;color:var(--muted);margin-top:6px;">Atlas 3×3 thật (<code>ImgEffect_<span id="atlasId">285</span>.png</code>, x2 native pixel-art)</div>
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
      <img class="pix" src="data:image/png;base64,${{a.ct_icon_b64}}" title="${{a.costume_name}}" />
      <img class="pix" src="data:image/png;base64,${{a.set_icon_b64}}" title="${{a.set_label}}" />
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
  document.getElementById('heroTag').textContent = `Effect #${{a.id}} • Badge #${{a.badge_id}} • Pixel-Art Dragon Boy`;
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

function drawFrame(ctx, effImg, charImg, meta, frameIdx, cx, footY, x2Scale, layer) {{
  ctx.imageSmoothingEnabled = false;
  const sp = meta.imgs[frameIdx];
  const sx = sp.x0 * 2, sy = sp.y0 * 2, sw = sp.w * 2, sh = sp.h * 2;
  const dw = sw * x2Scale, dh = sh * x2Scale;
  const dx = Math.round(cx - dw / 2);
  const dy = Math.round(footY - 112 * x2Scale);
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
    drawFrame(ctx, effImgs[i], charImgs[i], au.meta, au.meta.arr[state.arrIdx], cv.width/2, cv.height - 6, 1.0, state.layer);
  }});
  const mc = document.getElementById('mainCanvas'), mctx = mc.getContext('2d');
  drawBackground(mctx, mc.width, mc.height, state.bg);
  drawFrame(mctx, effImgs[state.selected], charImgs[state.selected], a.meta, fIdx, mc.width/2, mc.height - 46, 3.0, state.layer);

  const ac = document.getElementById('atlasCanvas'), actx = ac.getContext('2d');
  actx.imageSmoothingEnabled = false;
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

    # Contact sheet preview: 5x2 tiles showing REAL Dragon Boy characters + pixel-art auras at 2x scale
    tw, th = 276, 310
    preview = Image.new("RGBA", (tw * 5, th * 2), (10, 14, 26, 255))
    studio_records = []
    inline_records = []

    for idx, aura in enumerate(AURAS):
        eff_id = aura["id"]
        sheet2 = Image.new("RGBA", (SHEET_W2, SHEET_H2), (0, 0, 0, 0))
        frames2 = []
        for f in range(N_FRAMES):
            fr = render_pixel_aura_frame(aura, f)
            frames2.append(fr)
            sheet2.paste(fr, ((f % COLS) * CELL_W2, (f // COLS) * CELL_H2))

        # Write crisp NEAREST-scaled PNGs at x1, x2, x3, x4 in BOTH data/ and New/data/
        for z in (1, 2, 3, 4):
            img_z = sheet2 if z == 2 else sheet2.resize((SHEET_W1 * z, SHEET_H1 * z), Image.NEAREST)
            for base_dir in (ROOT / "data", ROOT / "New" / "data"):
                out_png = base_dir / "effect" / f"x{z}" / f"ImgEffect_{eff_id}.png"
                out_png.parent.mkdir(parents=True, exist_ok=True)
                img_z.save(out_png, format="PNG", optimize=True)

        for base_dir in (ROOT / "data", ROOT / "New" / "data"):
            out_dat = base_dir / "effdata" / f"DataEffect_{eff_id}"
            out_dat.parent.mkdir(parents=True, exist_ok=True)
            out_dat.write_bytes(data_bytes)

        # Assemble REAL Dragon Boy character & real item icons from git HEAD / New
        char_x2 = assemble_real_character_x2(aura["parts"])
        ct_icon = load_real_icon_x2(aura["costume_icon"])
        set_icon = load_real_icon_x2(aura["set_icon"])

        sheet2_b64 = img_to_b64(sheet2, quantize=False)
        char_b64 = img_to_b64(char_x2, quantize=False)
        ct_b64 = img_to_b64(ct_icon, quantize=False)
        set_b64 = img_to_b64(set_icon, quantize=False)

        studio_records.append({
            **{k: v for k, v in aura.items() if k != "parts"},
            "sheet_b64": sheet2_b64,
            "char_b64": char_b64,
            "ct_icon_b64": ct_b64,
            "set_icon_b64": set_b64,
            "meta": meta,
        })

        # Compact quantized x1-based records for inline chat artifact!
        sheet1_q = img_to_b64(sheet2.resize((SHEET_W1, SHEET_H1), Image.NEAREST), quantize=True)
        char1_q = img_to_b64(char_x2.resize((CELL_W1, CELL_H1), Image.NEAREST), quantize=True)
        ct1_q = img_to_b64(ct_icon.resize((24, 24), Image.NEAREST), quantize=True)
        set1_q = img_to_b64(set_icon.resize((24, 24), Image.NEAREST), quantize=True)
        inline_records.append({
            "id": eff_id, "badge_id": aura["badge_id"], "short": aura["short"],
            "name": aura["name"], "costume_id": aura["costume_id"],
            "costume_name": aura["costume_name"], "set_label": aura["set_label"],
            "color": aura["palette"][2],
            "sheet1_b64": sheet1_q, "char1_b64": char1_q,
            "ct_b64": ct1_q, "set_b64": set1_q,
        })

        # Compose QA contact sheet tile on Đảo Kame-like dark-blue backdrop so contour pops
        tx, ty = (idx % 5) * tw, (idx // 5) * th
        tile = Image.new("RGBA", (tw, th), (12, 18, 34, 255))
        td = ImageDraw.Draw(tile)
        td.rounded_rectangle([6, 6, tw - 6, th - 6], radius=12, fill=(22, 42, 74, 255), outline=(72, 102, 148, 255), width=2)
        # Paste 2x scaled pixel-art aura + REAL assembled Dragon Boy character (240x248!)
        fr_big = frames2[2].resize((CELL_W2 * 2, CELL_H2 * 2), Image.NEAREST)
        ch_big = char_x2.resize((CELL_W2 * 2, CELL_H2 * 2), Image.NEAREST)
        tile.alpha_composite(fr_big, (18, 8))
        tile.alpha_composite(ch_big, (18, 8))
        # Real costume & set icon badges in top-right corner
        ct_sm = ct_icon.copy(); ct_sm.thumbnail((28, 28), Image.NEAREST)
        st_sm = set_icon.copy(); st_sm.thumbnail((28, 28), Image.NEAREST)
        td.rectangle([tw - 40, 14, tw - 12, 42], fill=(8, 13, 26, 220), outline=(96, 165, 250, 220))
        tile.alpha_composite(ct_sm, (tw - 40 + (28 - ct_sm.width)//2, 14 + (28 - ct_sm.height)//2))
        td.rectangle([tw - 40, 46, tw - 12, 74], fill=(8, 13, 26, 220), outline=(251, 191, 36, 220))
        tile.alpha_composite(st_sm, (tw - 40 + (28 - st_sm.width)//2, 46 + (28 - st_sm.height)//2))
        # Labels
        td.text((14, 262), f"#{eff_id} {aura['short']} · {aura['costume_name']}", fill=(251, 191, 36, 255), font=f_title)
        td.text((14, 282), aura["set_label"], fill=(226, 232, 240, 255), font=f_sub)
        preview.alpha_composite(tile, (tx, ty))
        print(f"Aura #{eff_id} OK | x2 PNG={len(sheet2_b64)*3/4/1024:.1f}KB | char={len(char_b64)*3/4/1024:.1f}KB | inline={len(sheet1_q)/1024:.1f}KB")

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
