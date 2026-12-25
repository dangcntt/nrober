#!/usr/bin/env python3
"""
Nano Banana HD Dragon Boy Aura Asset Pipeline (IDs 285..294).

Converts 10 Nano Banana 2D anime VFX aura paintings (`scratch/aura_raw_{285..294}.png`)
into production-ready Dragon Boy (NRO) DataEffect assets with silky-smooth seamless
9-frame fluid animation synthesized via pure numpy vectorized bilinear coordinate remap.

Features:
  1. Corner-calibrated additive black-keying + un-premultiplied luminous RGB (ZERO black box
     or dirty dark halo on both dark Vũ Trụ and bright Đảo Kame / Làng Aru backgrounds).
  2. Tight auto-crop with ~6% transparent padding, centered horizontally & feet-anchored
     inside HD `320 x 336` px x4 cells (`80 x 84` px x1, `240 x 252` x1 sheet <= 255 uint8).
  3. Subtle 4% border feather + gentle center-torso alpha softening so real Dragon Boy
     character sprites read crisply inside every aura.
  4. Seamless circular-time (cos θ, sin θ) pure-numpy bilinear warp + breathing pulse
     (0.985..1.03) + shimmer + per-aura animated embers/stardust/electric sparks.
  5. Writes 100/100 assets (DataEffect 142 B + x1..x4 PNGs) to both `data/` and `New/data/`.
  6. Builds `docs/mockups/aura_studio_285_294.html`, `scratch/inline_assets.json`,
     `scratch/auras_preview_285_294.png` (dark|bright split QA sheet), and
     `scratch/aura_motion_check.png` (Frames 0, 3, 6 for #285, #289, #291).
"""

import base64
import io
import json
import math
import random
import struct
import subprocess
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
ARTIFACT_SCRATCH = Path(
    r"C:\Users\dangc\.gemini\antigravity\brain\5a7a8e59-a607-4d18-a7a3-e2b71cddfd4e\scratch"
)

COLS, ROWS = 3, 3
N_FRAMES = COLS * ROWS  # 9

# HD uint8-safe NRO DataEffect grid (<= 255x255 at x1, matching live DataEffect_205)
CELL_W1, CELL_H1 = 80, 84
SHEET_W1, SHEET_H1 = COLS * CELL_W1, ROWS * CELL_H1  # 240 x 252

# Native x4 cell & sheet resolution
CELL_W4, CELL_H4 = CELL_W1 * 4, CELL_H1 * 4  # 320 x 336
SHEET_W4, SHEET_H4 = COLS * CELL_W4, ROWS * CELL_H4  # 960 x 1008

# Foot anchor: (-40, -76) at x1 => (160, 304) inside 320 x 336 at x4
DX1, DY1 = -40, -76
CX4, FOOT4 = -DX1 * 4, -DY1 * 4  # 160, 304
ARR_FRAMES = [f for f in range(N_FRAMES) for _ in (0, 1)]  # length 18

AURAS = [
    {
        "id": 285, "badge_id": 41, "code": "UI_SILVER",
        "name": "Hào Quang Bản Năng Vô Cực", "short": "Vô Cực",
        "costume_id": 1878, "costume_name": "CT Gogeta Super UI",
        "costume_icon": 29228, "set_icon": 7852,
        "set_label": "SKH Thần Vũ Trụ Kaio (5/5) / CT UI (#1878, #1885)",
        "parts": {"head": 29228, "body": 29288, "leg": 29304},
        "palette": ["#1e3a8a", "#60a5fa", "#bae6fd", "#f0f9ff", "#ffffff"],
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
        "palette": ["#92400e", "#d97706", "#facc15", "#fef08a", "#ffffff"],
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
        "palette": ["#083344", "#0284c7", "#22d3ee", "#a5f3fc", "#ffffff"],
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
        "palette": ["#450a0a", "#dc2626", "#f97316", "#fde047", "#ffffff"],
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
        "palette": ["#1e1b4b", "#4f46e5", "#7c3aed", "#22d3ee", "#f0f9ff"],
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
        "palette": ["#052e16", "#16a34a", "#4ade80", "#bef264", "#f7fee7"],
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
        "palette": ["#78350f", "#eab308", "#fde047", "#fef9c3", "#ffffff"],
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
        "palette": ["#450a0a", "#be123c", "#f43f5e", "#fda4af", "#fff1f2"],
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
        "palette": ["#1e1b4b", "#38bdf8", "#c026d3", "#f0abfc", "#ffffff"],
        "options": '[{"param":10,"id":50},{"param":10,"id":77},{"param":103,"id":10},{"param":6,"id":5}]',
        "kind": "cosmic",
    },
]

# Per-aura fluid motion & secondary VFX profiles
# (Nano Banana art already paints crisp anime lightning — avoid flat zigzag lines over art/characters!)
MOTION_CFG = {
    "ui":      {"wx": 6.8, "wy": 5.4, "pulse": 0.020, "spark_n": 0, "spark_c": "#60a5fa", "spark_core": "#ffffff", "ember_n": 24, "ember_c": "#bae6fd", "ember_core": "#ffffff", "upward": True,  "sparkle": True},
    "ue":      {"wx": 8.4, "wy": 6.8, "pulse": 0.024, "spark_n": 0, "spark_c": "#e879f9", "spark_core": "#ffffff", "ember_n": 22, "ember_c": "#d946ef", "ember_core": "#f5d0fe", "upward": True,  "sparkle": True},
    "gold":    {"wx": 8.0, "wy": 6.8, "pulse": 0.023, "spark_n": 0, "spark_c": "#fde047", "spark_core": "#ffffff", "ember_n": 22, "ember_c": "#facc15", "ember_core": "#fef9c3", "upward": True,  "sparkle": True},
    "frost":   {"wx": 6.2, "wy": 5.4, "pulse": 0.018, "spark_n": 0, "spark_c": "#38bdf8", "spark_core": "#f0f9ff", "ember_n": 24, "ember_c": "#67e8f9", "ember_core": "#ffffff", "upward": True,  "sparkle": True},
    "phoenix": {"wx": 8.8, "wy": 7.6, "pulse": 0.024, "spark_n": 0, "spark_c": "#fb923c", "spark_core": "#fef08a", "ember_n": 28, "ember_c": "#fb923c", "ember_core": "#fef08a", "upward": True,  "sparkle": False},
    "thunder": {"wx": 8.0, "wy": 6.4, "pulse": 0.023, "spark_n": 0, "spark_c": "#22d3ee", "spark_core": "#ffffff", "ember_n": 20, "ember_c": "#67e8f9", "ember_core": "#f5d0fe", "upward": True,  "sparkle": True},
    "dragon":  {"wx": 8.4, "wy": 7.0, "pulse": 0.023, "spark_n": 0, "spark_c": "#a3e635", "spark_core": "#ffffff", "ember_n": 26, "ember_c": "#4ade80", "ember_core": "#f7fee7", "upward": True,  "sparkle": False},
    "angel":   {"wx": 5.6, "wy": 4.6, "pulse": 0.017, "spark_n": 0, "spark_c": "#fde047", "spark_core": "#ffffff", "ember_n": 24, "ember_c": "#fde047", "ember_core": "#ffffff", "upward": False, "sparkle": True},
    "blood":   {"wx": 8.6, "wy": 7.2, "pulse": 0.024, "spark_n": 0, "spark_c": "#fb7185", "spark_core": "#fff1f2", "ember_n": 26, "ember_c": "#f43f5e", "ember_core": "#ffe4e6", "upward": True,  "sparkle": False},
    "cosmic":  {"wx": 7.6, "wy": 6.0, "pulse": 0.022, "spark_n": 0, "spark_c": "#38bdf8", "spark_core": "#ffffff", "ember_n": 28, "ember_c": "#f0abfc", "ember_core": "#ffffff", "upward": True,  "sparkle": True},
}

_YY, _XX = np.mgrid[0:CELL_H4, 0:CELL_W4].astype(np.float32)
_ICON_CACHE = {}


def smoothstep(edge0, edge1, x):
    t = np.clip((x - edge0) / (edge1 - edge0 + 1e-6), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def make_border_feather_mask(h, w, frac=0.04):
    """Smoothly taper outer 4% border on all 4 sides to exact alpha=0."""
    mx = max(2.0, w * frac)
    my = max(2.0, h * frac)
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    fx = smoothstep(0.0, mx, xx) * smoothstep(0.0, mx, (w - 1.0) - xx)
    fy = smoothstep(0.0, my, yy) * smoothstep(0.0, my, (h - 1.0) - yy)
    return fx * fy


BORDER_MASK4 = make_border_feather_mask(CELL_H4, CELL_W4, frac=0.04)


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
    raise FileNotFoundError(f"Icon {icon_id} not found")


def assemble_real_character_x4(parts):
    """Assemble real HD x4 Dragon Boy character aligned to (CX4=160, FOOT4=304)."""
    def trim(im):
        bb = im.getbbox()
        return im.crop(bb) if bb else im

    leg_t = trim(load_real_icon_x4(parts["leg"]))
    body_t = trim(load_real_icon_x4(parts["body"]))
    head_t = trim(load_real_icon_x4(parts["head"]))

    raw_h = leg_t.height + body_t.height + head_t.height - 40
    target_h = 192.0  # crisp real NRO x4 warrior proportion inside 320x336 aura
    if raw_h > target_h:
        sc = max(0.56, min(0.92, target_h / raw_h))
        leg_t = leg_t.resize((max(1, int(leg_t.width * sc)), max(1, int(leg_t.height * sc))), Image.LANCZOS)
        body_t = body_t.resize((max(1, int(body_t.width * sc)), max(1, int(body_t.height * sc))), Image.LANCZOS)
        head_t = head_t.resize((max(1, int(head_t.width * sc)), max(1, int(head_t.height * sc))), Image.LANCZOS)

    canvas = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    ly = FOOT4 - 4 - leg_t.height
    lx = CX4 - leg_t.width // 2
    by = ly - body_t.height + max(12, int(body_t.height * 0.28))
    bx = CX4 - body_t.width // 2
    is_ssj3_long = head_t.height > 110
    hy = (
        (by - int(head_t.height * 0.56))
        if is_ssj3_long
        else (by - head_t.height + max(16, int(min(head_t.height, 92) * 0.30)))
    )
    hx = CX4 - head_t.width // 2

    sd = ImageDraw.Draw(canvas)
    sd.ellipse([CX4 - 42, FOOT4 - 13, CX4 + 42, FOOT4 + 4], fill=(0, 0, 0, 120))
    canvas.alpha_composite(leg_t, (max(0, lx), max(0, ly)))
    if is_ssj3_long:
        canvas.alpha_composite(head_t, (max(0, hx), max(0, hy)))
        canvas.alpha_composite(body_t, (max(0, bx), max(0, by)))
    else:
        canvas.alpha_composite(body_t, (max(0, bx), max(0, by)))
        canvas.alpha_composite(head_t, (max(0, hx), max(0, hy)))
    return canvas


def key_and_fit_raw_aura(raw_path):
    """
    Additive black-keying + tight crop + un-premultiplied luminous RGB fit into 320x336 x4.
    Returns (base_rgba_float[H,W,4] in [0..1], stats_dict).
    """
    raw_im = Image.open(raw_path).convert("RGB")
    rgb = np.asarray(raw_im, dtype=np.float32) / 255.0
    rh, rw = rgb.shape[:2]
    max_rgb = rgb.max(axis=-1)

    # 1. Detect dark background floor from the 4 outer corner bands
    cw = max(12, int(rw * 0.10))
    ch = max(12, int(rh * 0.08))
    corners = np.concatenate([
        max_rgb[:ch, :cw].ravel(),
        max_rgb[:ch, -cw:].ravel(),
        max_rgb[-ch:, :cw].ravel(),
        max_rgb[-ch:, -cw:].ravel(),
    ])
    raw_floor = float(np.percentile(corners, 95))
    floor = float(np.clip(raw_floor, 0.02, 0.10))

    # 2. Smooth luminous alpha + un-premultiply RGB so bright/dark maps both glow cleanly
    norm_rgb = np.clip((max_rgb - floor) / (1.0 - floor), 0.0, 1.0)
    alpha = np.clip(np.power(norm_rgb, 0.85) * 1.22, 0.0, 1.0)
    # Softly remove negligible haze just above floor to prevent faint rectangular tint on bright sky
    alpha *= smoothstep(0.0, 0.075, alpha)
    rgb_un = np.clip(rgb / np.maximum(alpha[..., None], 0.08), 0.0, 1.0)
    rgb_un = np.where(alpha[..., None] > 0.002, rgb_un, 0.0)

    # 3. Tight bounding box of visible aura pixels (ignore isolated 1-2 px dust)
    bright_mask = alpha > 0.10
    row_cnt = bright_mask.sum(axis=1)
    col_cnt = bright_mask.sum(axis=0)
    ys = np.where(row_cnt >= 3)[0]
    xs = np.where(col_cnt >= 3)[0]
    if len(ys) == 0 or len(xs) == 0:
        ys = np.where(alpha.max(axis=1) > 0.02)[0]
        xs = np.where(alpha.max(axis=0) > 0.02)[0]

    y_min, y_max = int(ys[0]), int(ys[-1])
    x_min, x_max = int(xs[0]), int(xs[-1])
    bw = x_max - x_min + 1
    bh = y_max - y_min + 1

    # Add ~6% transparent padding (padded with zero if extending outside raw frame)
    pad_x = max(8, int(round(bw * 0.06)))
    pad_y = max(8, int(round(bh * 0.06)))
    cx0, cy0 = x_min - pad_x, y_min - pad_y
    cx1, cy1 = x_max + 1 + pad_x, y_max + 1 + pad_y
    cw_crop, ch_crop = cx1 - cx0, cy1 - cy0

    rgba_full = np.concatenate([rgb_un, alpha[..., None]], axis=-1)
    cropped = np.zeros((ch_crop, cw_crop, 4), dtype=np.float32)

    sx0, sy0 = max(0, cx0), max(0, cy0)
    sx1, sy1 = min(rw, cx1), min(rh, cy1)
    dx0, dy0 = sx0 - cx0, sy0 - cy0
    cropped[dy0:dy0 + (sy1 - sy0), dx0:dx0 + (sx1 - sx0)] = rgba_full[sy0:sy1, sx0:sx1]

    # 4. Resize premultiplied RGBA cleanly via LANCZOS into usable region inside 320x336
    # Reserve ~4.5% top margin & ~4.5% bottom margin so crown and base never clip
    usable_w = int(round(CELL_W4 * 0.90))   # 288
    usable_h = int(round(CELL_H4 * 0.90))   # 302
    scale = min(usable_w / cw_crop, usable_h / ch_crop)
    new_w = max(1, int(round(cw_crop * scale)))
    new_h = max(1, int(round(ch_crop * scale)))

    # Premultiply before Pillow LANCZOS resampling to eliminate dark edge bleed
    pm = np.empty_like(cropped)
    pm[..., :3] = cropped[..., :3] * cropped[..., 3:4]
    pm[..., 3] = cropped[..., 3]
    pm_im = Image.fromarray(np.clip(pm * 255.0, 0, 255).astype(np.uint8), mode="RGBA")
    pm_rs = np.asarray(pm_im.resize((new_w, new_h), Image.LANCZOS), dtype=np.float32) / 255.0

    # Place horizontally centered, vertically anchored so aura base sits cleanly near bottom
    canvas_pm = np.zeros((CELL_H4, CELL_W4, 4), dtype=np.float32)
    paste_x = (CELL_W4 - new_w) // 2
    bottom_anchor = CELL_H4 - 14  # y=322 (14px margin above bottom edge, feet at y=304)
    paste_y = max(12, bottom_anchor - new_h)
    if paste_y + new_h > CELL_H4 - 10:
        paste_y = max(10, (CELL_H4 - new_h) // 2)
    canvas_pm[paste_y:paste_y + new_h, paste_x:paste_x + new_w] = pm_rs

    # Un-premultiply back to straight RGBA float
    a_out = canvas_pm[..., 3]
    rgb_out = np.clip(canvas_pm[..., :3] / np.maximum(a_out[..., None], 1e-4), 0.0, 1.0)

    # 5. Softly dial down center torso alpha ONLY if overly solid, keeping outer flames fiery!
    torso_d = np.sqrt(((_XX - CX4) / 48.0) ** 2 + ((_YY - (FOOT4 - 92.0)) / 78.0) ** 2)
    torso_mask = smoothstep(1.05, 0.25, torso_d)
    excess = smoothstep(0.42, 0.90, a_out)
    a_out = a_out * (1.0 - 0.28 * torso_mask * excess)

    # 6. Gently feather outer 4% border to exact alpha=0
    a_out = a_out * BORDER_MASK4
    rgb_out = np.where(a_out[..., None] > 0.002, rgb_out, 0.0)

    out = np.concatenate([rgb_out, a_out[..., None]], axis=-1)
    edge_max = float(max(a_out[0, :].max(), a_out[-1, :].max(), a_out[:, 0].max(), a_out[:, -1].max()))
    stats = {
        "raw_wh": (rw, rh),
        "raw_floor": raw_floor,
        "floor": floor,
        "bbox": (x_min, y_min, bw, bh),
        "fit_wh": (new_w, new_h),
        "edge_max": edge_max,
    }
    return out, stats


def bilinear_sample_premul(pm, src_x, src_y):
    """Pure-numpy vectorized bilinear sampler on premultiplied RGBA float array [H, W, 4]."""
    h, w = pm.shape[:2]
    x0 = np.floor(src_x).astype(np.int32)
    y0 = np.floor(src_y).astype(np.int32)
    fx = (src_x - x0)[..., None]
    fy = (src_y - y0)[..., None]

    x0c = np.clip(x0, 0, w - 1)
    x1c = np.clip(x0 + 1, 0, w - 1)
    y0c = np.clip(y0, 0, h - 1)
    y1c = np.clip(y0 + 1, 0, h - 1)

    valid = ((src_x >= 0.0) & (src_x <= w - 1.0) & (src_y >= 0.0) & (src_y <= h - 1.0))[..., None].astype(np.float32)
    c00 = pm[y0c, x0c]
    c10 = pm[y0c, x1c]
    c01 = pm[y1c, x0c]
    c11 = pm[y1c, x1c]

    top = c00 * (1.0 - fx) + c10 * fx
    bot = c01 * (1.0 - fx) + c11 * fx
    return (top * (1.0 - fy) + bot * fy) * valid


def add_electric_sparks(img, rng, count, glow_hex, core_hex):
    if count <= 0:
        return img
    glow_l = Image.new("RGBA", img.size, (0, 0, 0, 0))
    core_l = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow_l)
    cd = ImageDraw.Draw(core_l)
    gc = tuple(int(glow_hex.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4)) + (215,)
    cc = tuple(int(core_hex.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4)) + (255,)
    cy = 188
    for _ in range(count):
        a0 = rng.uniform(0, 2 * math.pi)
        da = rng.uniform(0.55, 1.35) * rng.choice((-1, 1))
        r0 = rng.uniform(68, 128)
        r1 = rng.uniform(72, 132)
        p0 = (CX4 + math.cos(a0) * r0 * 0.85, cy + math.sin(a0) * r0 * 1.05)
        p1 = (CX4 + math.cos(a0 + da) * r1 * 0.85, cy + math.sin(a0 + da) * r1 * 1.05)
        segs = rng.randint(5, 8)
        dx, dy = p1[0] - p0[0], p1[1] - p0[1]
        dist = max(1.0, math.hypot(dx, dy))
        nx, ny = -dy / dist, dx / dist
        pts = [p0]
        for s in range(1, segs):
            t = s / segs
            off = rng.uniform(-16, 16) * math.sin(t * math.pi)
            pts.append((p0[0] + dx * t + nx * off, p0[1] + dy * t + ny * off))
        pts.append(p1)
        gd.line(pts, fill=gc, width=5, joint="curve")
        cd.line(pts, fill=cc, width=2, joint="curve")
    glow_l = glow_l.filter(ImageFilter.GaussianBlur(2.6))
    return Image.alpha_composite(Image.alpha_composite(img, glow_l), core_l)


def add_floating_embers(img, rng_const, count, hex_col, core_hex, frame_idx, upward=True, sparkle=False):
    if count <= 0:
        return img
    glow_l = Image.new("RGBA", img.size, (0, 0, 0, 0))
    core_l = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow_l)
    cd = ImageDraw.Draw(core_l)
    rgb = tuple(int(hex_col.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4))
    crgb = tuple(int(core_hex.lstrip("#")[i:i + 2], 16) for i in (0, 2, 4))
    t_frac = frame_idx / float(N_FRAMES)
    theta = 2.0 * math.pi * t_frac
    span_y = 266.0
    top_y = 28.0
    for i in range(count):
        base_x = rng_const.uniform(34, CELL_W4 - 34)
        base_y = rng_const.uniform(top_y, top_y + span_y)
        speed = 1 if i % 3 != 0 else 2
        shift = t_frac * span_y * (0.65 if not upward else 1.0) * (1.0 if speed == 1 else 0.5)
        y = (base_y - shift - top_y) % span_y + top_y if upward else (base_y + shift - top_y) % span_y + top_y
        x = base_x + math.sin(i * 2.1 + theta) * 11.0
        r = rng_const.uniform(1.9, 4.4)
        fade = math.sin(((y - top_y) / span_y) * math.pi)
        twinkle = 0.68 + 0.32 * math.sin(theta * 2.0 + i * 1.37)
        a_g = int(np.clip(215 * fade * twinkle, 0, 255))
        a_c = int(np.clip(255 * fade * twinkle, 0, 255))
        if sparkle and i % 2 == 0:
            sr = r * 2.4
            ri = sr * 0.24
            pts = [
                (x, y - sr), (x + ri, y - ri), (x + sr, y), (x + ri, y + ri),
                (x, y + sr), (x - ri, y + ri), (x - sr, y), (x - ri, y - ri),
            ]
            gd.polygon(pts, fill=rgb + (a_g,))
            cd.ellipse([x - r * 0.52, y - r * 0.52, x + r * 0.52, y + r * 0.52], fill=crgb + (a_c,))
        else:
            gd.ellipse([x - r * 1.85, y - r * 1.85, x + r * 1.85, y + r * 1.85], fill=rgb + (a_g,))
            cd.ellipse([x - r * 0.65, y - r * 0.65, x + r * 0.65, y + r * 0.65], fill=crgb + (a_c,))
    glow_l = glow_l.filter(ImageFilter.GaussianBlur(2.3))
    return Image.alpha_composite(Image.alpha_composite(img, glow_l), core_l)


def synthesize_animated_frame(base_rgba, aura, frame_idx):
    """
    Pure-numpy seamless circular-time fluid turbulence warp + breathing pulse (0.985..1.03)
    + gentle shimmer + animated embers/stardust/sparks.
    """
    cfg = MOTION_CFG[aura["kind"]]
    theta = 2.0 * math.pi * frame_idx / float(N_FRAMES)
    phase_seed = aura["id"] * 0.73

    # Normalized height: 0 near feet, 1 near flame crown tips
    h_norm = np.clip((312.0 - _YY) / 292.0, 0.0, 1.0)
    # Calm anchor near feet, lively curling wave motion toward upper flame tips
    flow_env = 0.14 + 0.86 * smoothstep(0.03, 0.82, h_norm)
    # Subtle radial emphasis so inner hollow contour stays graceful & clean
    rad_env = 0.45 + 0.55 * smoothstep(18.0, 118.0, np.abs(_XX - CX4))
    env = flow_env * rad_env

    # Periodic breathing pulse in [0.985 .. 1.030] centered on 1.0075
    amp_p = cfg["pulse"]
    pulse = 1.0075 + amp_p * math.sin(theta)
    inv_scale = 1.0 / pulse

    # Source coordinates before turbulence (anchored at feet CX4, FOOT4)
    sx = CX4 + (_XX - CX4) * inv_scale
    sy = FOOT4 + (_YY - FOOT4) * inv_scale

    # Periodic circular-time upward curl & wave turbulence displacement
    dx_w = (
        np.sin(_YY * 0.034 + theta + phase_seed) * cfg["wx"]
        + np.cos(_YY * 0.068 - 2.0 * theta + _XX * 0.021 + phase_seed) * (cfg["wx"] * 0.48)
    ) * env
    # Vertical component includes upward travelling wave phase (sin(k*y + theta) travels UP)
    dy_w = (
        np.cos(_XX * 0.036 + theta - phase_seed) * (cfg["wy"] * 0.55)
        + np.sin(_YY * 0.052 + theta + _XX * 0.015 + phase_seed) * cfg["wy"]
    ) * env

    src_x = sx + dx_w
    src_y = sy + dy_w

    # Premultiply before bilinear remap to keep luminous edges clean
    pm = np.empty_like(base_rgba)
    pm[..., :3] = base_rgba[..., :3] * base_rgba[..., 3:4]
    pm[..., 3] = base_rgba[..., 3]

    warped_pm = bilinear_sample_premul(pm, src_x, src_y)

    # Travelling luminous shimmer wave rising from base to tips
    shimmer = 1.0 + (0.075 * np.sin(_YY * 0.042 + theta * 2.0 + _XX * 0.018 + phase_seed)) * flow_env
    warped_pm[..., :3] = np.clip(warped_pm[..., :3] * shimmer[..., None], 0.0, 1.0)
    warped_pm[..., 3] = np.clip(warped_pm[..., 3] * (0.96 + 0.06 * math.cos(theta)), 0.0, 1.0)

    # Un-premultiply back to straight RGBA
    a_w = warped_pm[..., 3] * BORDER_MASK4
    rgb_w = np.clip(warped_pm[..., :3] / np.maximum(warped_pm[..., 3:4], 1e-4), 0.0, 1.0)
    rgb_w = np.where(a_w[..., None] > 0.002, rgb_w, 0.0)

    rgba_u8 = np.concatenate([rgb_w * 255.0, (a_w * 255.0)[..., None]], axis=-1)
    frame_im = Image.fromarray(np.clip(rgba_u8, 0, 255).astype(np.uint8), mode="RGBA")

    # Add crisp living particles & flickering sparks per aura kind
    rng_const = random.Random(aura["id"] * 131 + 17)
    rng_frame = random.Random(aura["id"] * 53 + frame_idx * 97)
    frame_im = add_floating_embers(
        frame_im, rng_const, cfg["ember_n"], cfg["ember_c"], cfg["ember_core"],
        frame_idx, upward=cfg["upward"], sparkle=cfg["sparkle"],
    )
    if cfg["spark_n"] > 0:
        spark_hex = cfg["spark_c"]
        if aura["kind"] == "cosmic":
            # Dual polarity: cyan & magenta sparks
            frame_im = add_electric_sparks(frame_im, rng_frame, 2, "#38bdf8", "#ffffff")
            frame_im = add_electric_sparks(frame_im, rng_frame, 2, "#e879f9", "#ffffff")
        else:
            frame_im = add_electric_sparks(frame_im, rng_frame, cfg["spark_n"], spark_hex, cfg["spark_core"])

    # Re-apply outer 4% border feather so zero particle ever clips cell edge
    arr_f = np.asarray(frame_im, dtype=np.float32)
    arr_f[..., 3] *= BORDER_MASK4
    return Image.fromarray(np.clip(arr_f, 0, 255).astype(np.uint8), mode="RGBA")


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
    assert len(b) == 142, f"Expected 142 bytes, got {len(b)}"
    pos = 0
    n_img = b[pos]; pos += 1
    assert n_img == N_FRAMES
    imgs = []
    for _ in range(n_img):
        iid, x0, y0, w, h = struct.unpack_from("BBBBB", b, pos); pos += 5
        assert 0 <= x0 <= 255 and 0 <= y0 <= 255 and 0 < w <= 255 and 0 < h <= 255
        assert x0 + w <= SHEET_W1 and y0 + h <= SHEET_H1
        imgs.append({"id": iid, "x0": x0, "y0": y0, "w": w, "h": h})
    n_fr, = struct.unpack_from(">H", b, pos); pos += 2
    assert n_fr == N_FRAMES
    frames = []
    for _ in range(n_fr):
        np_ = b[pos]; pos += 1
        frames.append([dict(zip(("dx", "dy", "imgId"), struct.unpack_from(">hhB", b, pos + 5 * k))) for k in range(np_)])
        pos += 5 * np_
    arr_len, = struct.unpack_from(">H", b, pos); pos += 2
    assert arr_len == len(ARR_FRAMES)
    arr = list(struct.unpack_from(f">{arr_len}H", b, pos)); pos += arr_len * 2
    assert b[pos:] == b"\x00\x00", f"Bad trailing bytes: {b[pos:].hex()}"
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


def make_split_qa_tile(w, h):
    """Left half: deep space Vũ Trụ. Right half: bright Đảo Kame sky + sea + beach."""
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    t = yy / max(1.0, h - 1.0)
    rgb = np.zeros((h, w, 3), dtype=np.float32)

    # Dark Vũ Trụ left
    dark_top = np.array([7.0, 12.0, 28.0])
    dark_bot = np.array([24.0, 22.0, 62.0])
    dark_grad = dark_top[None, None, :] * (1.0 - t[:, :, None]) + dark_bot[None, None, :] * t[:, :, None]

    # Bright Đảo Kame right (sky -> ocean -> sand)
    sky = np.array([56.0, 189.0, 248.0])[None, None, :] * (1.0 - t[:, :, None]) + np.array([186.0, 230.0, 253.0])[None, None, :] * t[:, :, None]
    sea = np.array([2.0, 132.0, 199.0])[None, None, :]
    sand = np.array([243.0, 207.0, 134.0])[None, None, :]
    bright = np.where(t[:, :, None] < 0.62, sky, np.where(t[:, :, None] < 0.77, sea, sand))

    left_mask = (xx < w * 0.5)[:, :, None]
    rgb = np.where(left_mask, dark_grad, bright)
    tile = Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8), mode="RGB").convert("RGBA")

    td = ImageDraw.Draw(tile)
    # Subtle stars on dark side
    rng = random.Random(42)
    for _ in range(18):
        sx = rng.randint(12, w // 2 - 12)
        sy = rng.randint(12, int(h * 0.68))
        td.ellipse([sx, sy, sx + 2, sy + 2], fill=(255, 255, 255, 190))
    # Subtle split divider line
    td.line([(w // 2, 0), (w // 2, h - 52)], fill=(255, 255, 255, 90), width=1)
    # Bottom dark caption bar
    td.rectangle([0, h - 52, w, h], fill=(8, 12, 22, 235))
    td.line([(0, h - 52), (w, h - 52)], fill=(71, 85, 105, 255), width=1)
    return tile


def build_html_studio(aura_records):
    data_json = json.dumps(aura_records, ensure_ascii=False)
    html = f"""<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Dragon Boy HD Aura Studio (#285 – #294 · Nano Banana 320×336)</title>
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
    max-width: 1460px; margin: 0 auto 14px;
    display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px;
    background: var(--panel); border: 1px solid var(--border); border-radius: var(--radius); padding: 14px 20px;
  }}
  header h1 {{ font-size: 19px; font-weight: 800; display: flex; align-items: center; gap: 10px; }}
  .pill {{ font-size: 11px; font-weight: 700; padding: 3px 9px; border-radius: 999px; background: #0284c7; color: #fff; }}
  header p {{ font-size: 12.5px; color: var(--muted); margin-top: 3px; }}
  .stats-row {{ display: flex; gap: 8px; flex-wrap: wrap; }}
  .stat-chip {{ font-size: 11.5px; padding: 5px 10px; border-radius: 8px; background: rgba(255,255,255,0.04); border: 1px solid var(--border); color: #cbd5e1; }}
  .stat-chip b {{ color: var(--gold); }}
  .layout {{ max-width: 1460px; margin: 0 auto; display: grid; grid-template-columns: 396px 1fr; gap: 14px; }}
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
  .aura-card canvas {{ width: 100%; height: 128px; display: block; border-radius: 8px; background: #0a1020; }}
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
  #mainCanvas {{ width: 100%; height: 460px; display: block; }}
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
  .inspector {{ background: var(--panel); border: 1px solid var(--border); border-radius: var(--radius); padding: 14px 16px; display: grid; grid-template-columns: 288px 1fr; gap: 16px; }}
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
    <h1>Dragon Boy HD Aura Studio <span class="pill">Nano Banana VFX · 320×336 x4</span></h1>
    <p>10 bộ hào quang <b>anime VFX độ nét cao (80×84 x1 → 320×336 x4, dx=-40, dy=-76)</b> tách nền cộng sáng không viền đen, ghép trực tiếp nhân vật &amp; icon HD <code>data/icon/x4/</code>.</p>
  </div>
  <div class="stats-row">
    <div class="stat-chip">Effect: <b>#285–#294</b></div>
    <div class="stat-chip">Sheet x1: <b>240×252</b></div>
    <div class="stat-chip">Sheet x4: <b>960×1008</b></div>
    <div class="stat-chip">DataEffect: <b>142 B (dx=-40, dy=-76)</b></div>
  </div>
</header>

<div class="layout">
  <aside class="sidebar">
    <div class="sidebar-title"><span>10 Bộ Hào Quang HD Nano Banana</span><span id="frameIndicator">F0/8</span></div>
    <div class="aura-grid" id="auraGrid"></div>
  </aside>
  <main class="stage-col">
    <section class="stage-card">
      <div class="viewport-wrap">
        <div class="viewport-badge">
          <span class="vchip" id="vBadgeId">ID #285</span>
          <span class="vchip" id="vBadgeCostume">CT #1878</span>
          <span class="vchip">142 B · 80×84 x1 / 320×336 x4</span>
        </div>
        <canvas id="mainCanvas" width="760" height="460"></canvas>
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
            <button class="ctrl-btn active" data-bg="space">Vũ Trụ</button>
            <button class="ctrl-btn" data-bg="kame">Đảo Kame</button>
            <button class="ctrl-btn" data-bg="aru">Làng Aru</button>
            <button class="ctrl-btn" data-bg="arena">Võ Đài</button>
            <button class="ctrl-btn" data-bg="grid">Caro</button>
          </div>
        </div>
      </div>
    </section>
    <section class="inspector">
      <div class="atlas-box">
        <canvas id="atlasCanvas" width="360" height="378"></canvas>
        <div style="font-size:11px;color:var(--muted);margin-top:6px;">Atlas 3×3 HD (<code>ImgEffect_<span id="atlasId">285</span>.png</code>, 960×1008 x4)</div>
      </div>
      <div class="code-panel">
        <div class="code-box"><div class="code-head"><span>Lệnh test trong game (FeatureTestCommands.java)</span><button class="copy-btn" data-copy="cmd">Copy</button></div><div id="cmdText"></div></div>
        <div class="code-box"><div class="code-head"><span>SQL data_badges (Badge #<span id="sqlBadgeId"></span>)</span><button class="copy-btn" data-copy="sql">Copy</button></div><div id="sqlText"></div></div>
        <div class="code-box"><div class="code-head"><span>Binary Hex — DataEffect_<span id="hexId"></span> (142 B, tail=0000, dx=-40, dy=-76)</span><button class="copy-btn" data-copy="hex">Copy</button></div><div id="hexText" style="color:#a7f3d0;"></div></div>
      </div>
    </section>
  </main>
</div>
<div class="toast" id="toast">Đã copy!</div>

<script>
const AURAS = {data_json};
const state = {{ selected: 0, playing: true, fps: 14, arrIdx: 0, layer: 0, bg: 'space', lastTs: 0, acc: 0 }};

const effImgs = AURAS.map(a => {{ const i = new Image(); i.src = 'data:image/png;base64,' + a.sheet_b64; return i; }});
const charImgs = AURAS.map(a => {{ const i = new Image(); i.src = 'data:image/png;base64,' + a.char_b64; return i; }});

const cardCanvases = [];
const auraGrid = document.getElementById('auraGrid');
AURAS.forEach((a, idx) => {{
  const card = document.createElement('div');
  card.className = 'aura-card' + (idx === 0 ? ' active' : '');
  card.innerHTML = `
    <canvas width="160" height="128"></canvas>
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
  document.getElementById('heroTag').textContent = `Effect #${{a.id}} • Badge #${{a.badge_id}} • HD 80×84 x1 / 320×336 x4`;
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
  const dy = footY - {FOOT4} * x4Scale;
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
    ctx.fillStyle = '#080c18'; ctx.fillRect(0, 0, cv.width, cv.height);
    drawFrame(ctx, effImgs[i], charImgs[i], au.meta, au.meta.arr[state.arrIdx], cv.width/2, cv.height - 10, 0.365, state.layer);
  }});
  const mc = document.getElementById('mainCanvas'), mctx = mc.getContext('2d');
  drawBackground(mctx, mc.width, mc.height, state.bg);
  drawFrame(mctx, effImgs[state.selected], charImgs[state.selected], a.meta, fIdx, mc.width/2, mc.height - 44, 1.18, state.layer);

  const ac = document.getElementById('atlasCanvas'), actx = ac.getContext('2d');
  actx.imageSmoothingEnabled = true;
  actx.clearRect(0, 0, ac.width, ac.height);
  if (effImgs[state.selected].complete) actx.drawImage(effImgs[state.selected], 0, 0, ac.width, ac.height);
  for (let i = 0; i < 9; i++) {{
    const sp = a.meta.imgs[i];
    const x = sp.x0 * 1.5, y = sp.y0 * 1.5, w = sp.w * 1.5, h = sp.h * 1.5;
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
    missing = [a["id"] for a in AURAS if not (ARTIFACT_SCRATCH / f"aura_raw_{a['id']}.png").exists()]
    if missing:
        raise FileNotFoundError(f"Missing raw Nano Banana PNGs: {missing}")

    f_title = load_vn_font(13)
    f_sub = load_vn_font(11)
    f_badge = load_vn_font(10)

    data_bytes = build_data_effect_bytes()
    meta = verify_data_effect(data_bytes)
    print(f"DataEffect verified: {meta['size']} bytes | x1 sheet {SHEET_W1}x{SHEET_H1} | x4 sheet {SHEET_W4}x{SHEET_H4} | dx={DX1}, dy={DY1}")

    tw, th = 340, 392
    preview = Image.new("RGBA", (tw * 5, th * 2), (8, 12, 22, 255))
    studio_records = []
    inline_records = []
    motion_frames = {}  # id -> (frames4, char_x4)

    for idx, aura in enumerate(AURAS):
        eff_id = aura["id"]
        raw_path = ARTIFACT_SCRATCH / f"aura_raw_{eff_id}.png"
        base_rgba, stats = key_and_fit_raw_aura(raw_path)

        sheet4 = Image.new("RGBA", (SHEET_W4, SHEET_H4), (0, 0, 0, 0))
        frames4 = []
        for f in range(N_FRAMES):
            fr = synthesize_animated_frame(base_rgba, aura, f)
            frames4.append(fr)
            sheet4.paste(fr, ((f % COLS) * CELL_W4, (f // COLS) * CELL_H4))

        # Write crisp full-32bit RGBA LANCZOS PNGs to x1..x4 in BOTH data/ and New/data/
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

        if eff_id in (285, 289, 291):
            motion_frames[eff_id] = (frames4, char_x4)

        # Quantize lightly ONLY for embedded HTML viewer & inline JSON (disk PNGs stay full 32-bit RGBA!)
        sheet4_b64 = img_to_b64(sheet4, quantize_colors=128)
        char4_b64 = img_to_b64(char_x4, quantize_colors=128)
        ct_sm_ic = ct_icon.copy(); ct_sm_ic.thumbnail((64, 64), Image.LANCZOS)
        st_sm_ic = set_icon.copy(); st_sm_ic.thumbnail((64, 64), Image.LANCZOS)
        studio_records.append({
            **{k: v for k, v in aura.items() if k != "parts"},
            "sheet_b64": sheet4_b64,
            "char_b64": char4_b64,
            "ct_icon_b64": img_to_b64(ct_sm_ic),
            "set_icon_b64": img_to_b64(st_sm_ic),
            "meta": meta,
        })

        # Keep inline_assets.json lean (~500–900 KB) with quantized x2 (480x504 sheet, 160x168 cell)
        sheet2_q = img_to_b64(sheet4.resize((SHEET_W1 * 2, SHEET_H1 * 2), Image.LANCZOS), quantize_colors=48)
        char2_q = img_to_b64(char_x4.resize((CELL_W1 * 2, CELL_H1 * 2), Image.LANCZOS), quantize_colors=64)
        ct_i = ct_icon.copy(); ct_i.thumbnail((48, 48), Image.LANCZOS)
        st_i = set_icon.copy(); st_i.thumbnail((48, 48), Image.LANCZOS)
        inline_records.append({
            "id": eff_id, "badge_id": aura["badge_id"], "short": aura["short"],
            "name": aura["name"], "costume_id": aura["costume_id"],
            "costume_name": aura["costume_name"], "set_label": aura["set_label"],
            "color": aura["palette"][2],
            "sheet2_b64": sheet2_q, "char2_b64": char2_q,
            "ct_b64": img_to_b64(ct_i, quantize_colors=48),
            "set_b64": img_to_b64(st_i, quantize_colors=48),
        })

        # Render 5x2 split Dark (Vũ Trụ) | Bright (Đảo Kame) QA preview tile
        tx, ty = (idx % 5) * tw, (idx // 5) * th
        tile = make_split_qa_tile(tw, th)
        td = ImageDraw.Draw(tile)
        ox = (tw - CELL_W4) // 2
        oy = 4
        tile.alpha_composite(frames4[2], (ox, oy))
        tile.alpha_composite(char_x4, (ox, oy))

        # Background badges
        td.rounded_rectangle([8, 8, 58, 24], radius=4, fill=(6, 10, 22, 195))
        td.text((13, 10), "Vũ Trụ", fill=(203, 213, 225, 255), font=f_badge)
        td.rounded_rectangle([tw - 66, 8, tw - 8, 24], radius=4, fill=(6, 10, 22, 185))
        td.text((tw - 61, 10), "Đảo Kame", fill=(186, 230, 253, 255), font=f_badge)

        # Costume & Set icon swatches (top-left below badge)
        ct_t = ct_icon.copy(); ct_t.thumbnail((28, 28), Image.LANCZOS)
        st_t = set_icon.copy(); st_t.thumbnail((28, 28), Image.LANCZOS)
        td.rectangle([8, 30, 38, 60], fill=(8, 13, 26, 220), outline=(96, 165, 250, 220))
        tile.alpha_composite(ct_t, (8 + (30 - ct_t.width) // 2, 30 + (30 - ct_t.height) // 2))
        td.rectangle([8, 64, 38, 94], fill=(8, 13, 26, 220), outline=(251, 191, 36, 220))
        tile.alpha_composite(st_t, (8 + (30 - st_t.width) // 2, 64 + (30 - st_t.height) // 2))

        td.text((10, th - 45), f"#{eff_id} {aura['short']} · {aura['costume_name']}", fill=(251, 191, 36, 255), font=f_title)
        td.text((10, th - 24), aura["set_label"], fill=(226, 232, 240, 255), font=f_sub)
        td.rectangle([0, 0, tw - 1, th - 1], outline=(51, 65, 85, 255), width=1)
        preview.alpha_composite(tile, (tx, ty))

        print(
            f"Aura #{eff_id} OK | raw={stats['raw_wh'][0]}x{stats['raw_wh'][1]} floor={stats['floor']:.3f} "
            f"fit={stats['fit_wh'][0]}x{stats['fit_wh'][1]} edge={stats['edge_max']:.4f} | "
            f"x4_b64={len(sheet4_b64)/1024:.1f}KB inline_x2_b64={len(sheet2_q)/1024:.1f}KB"
        )

    # Save 5x2 preview contact sheet
    preview_path = ARTIFACT_SCRATCH / "auras_preview_285_294.png"
    preview.convert("RGB").save(preview_path, format="PNG")

    # Save 3x3 motion verification strip: Frames 0, 3, 6 for #285, #289, #291
    mw, mh = CELL_W4 + 16, CELL_H4 + 34
    motion_sheet = Image.new("RGBA", (mw * 3, mh * 3), (8, 12, 22, 255))
    md = ImageDraw.Draw(motion_sheet)
    for row_i, eff_id in enumerate((285, 289, 291)):
        frames4, char_x4 = motion_frames[eff_id]
        aura_name = next(a["short"] for a in AURAS if a["id"] == eff_id)
        for col_i, f_idx in enumerate((0, 3, 6)):
            x0, y0 = col_i * mw, row_i * mh
            md.rounded_rectangle([x0 + 4, y0 + 4, x0 + mw - 4, y0 + mh - 4], radius=10, fill=(10, 16, 30, 255), outline=(56, 78, 114, 255), width=1)
            motion_sheet.alpha_composite(frames4[f_idx], (x0 + 8, y0 + 26))
            motion_sheet.alpha_composite(char_x4, (x0 + 8, y0 + 26))
            md.text((x0 + 12, y0 + 8), f"#{eff_id} {aura_name} · Frame {f_idx}", fill=(251, 191, 36, 255), font=f_title)
    motion_path = ARTIFACT_SCRATCH / "aura_motion_check.png"
    motion_sheet.convert("RGB").save(motion_path, format="PNG")

    # Save inline_assets.json & check size
    inline_path = ARTIFACT_SCRATCH / "inline_assets.json"
    inline_path.write_text(json.dumps(inline_records, ensure_ascii=False), encoding="utf-8")

    # Save HTML Studio
    html_path = build_html_studio(studio_records)

    print(f"Preview PNG: {preview_path} ({preview_path.stat().st_size/1024:.1f} KB)")
    print(f"Motion  PNG: {motion_path} ({motion_path.stat().st_size/1024:.1f} KB)")
    print(f"Inline JSON: {inline_path} ({inline_path.stat().st_size/1024:.1f} KB)")
    print(f"HTML Studio: {html_path} ({html_path.stat().st_size/1024:.1f} KB)")


if __name__ == "__main__":
    main()
