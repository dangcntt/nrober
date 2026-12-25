#!/usr/bin/env python3
"""
True `aura_25`-Style Upward-Surging 16-Frame Dual-Layer Dragon Boy Aura Engine.

Builds ALL 200 NRO assets from our verified Nano Banana paintings (`scratch/aura_raw_{285..294}.png`):
  - Back Layer  IDs 285..294 (layer = 0 behind character):
      Open-bottom inverted-U flame arch (∩) + true DUAL-PHASE continuous UPWARD flow-map
      advection (ZERO sideways wobble — flames rush & leap strictly UPWARD forever!)
  - Front Layer IDs 295..304 (layer = 1 in front of character, matching aura_25_1 & aura_5_1):
      Crisp upward-leaping electric plasma tendrils, energy wisps & rising Ki sparks
      across boots/legs/lower torso (keeping character face crisp & clear!)

NRO DataEffect Spec (uint8-safe <= 255, matching live DataEffect_205):
  - 4x4 grid = 16 distinct silky frames per effect!
  - x1 cell = 62 x 63 px  => x1 sheet = 248 x 252 px (<= 255x255!)
  - x2 cell = 124 x 126 px => x2 sheet = 496 x 504 px
  - x3 cell = 186 x 189 px => x3 sheet = 744 x 756 px
  - x4 cell = 248 x 252 px => x4 sheet = 992 x 1008 px
  - dx = -31, dy = -58 (feet at (124, 232) inside 248x252 x4 cell)
  - arr_len = 16 ([0, 1, 2, ..., 15]), tail = 00 00 => EXACT 215 bytes per DataEffect!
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
ARTIFACT_DIR = Path(r"C:\Users\dangc\.gemini\antigravity\brain\5a7a8e59-a607-4d18-a7a3-e2b71cddfd4e")
ARTIFACT_SCRATCH = ARTIFACT_DIR / "scratch"

COLS, ROWS = 4, 4
N_FRAMES = COLS * ROWS  # 16 distinct frames!
CELL_W1, CELL_H1 = 62, 63
SHEET_W1, SHEET_H1 = COLS * CELL_W1, ROWS * CELL_H1  # 248 x 252 (<= 255!)

CELL_W4, CELL_H4 = CELL_W1 * 4, CELL_H1 * 4  # 248 x 252
SHEET_W4, SHEET_H4 = COLS * CELL_W4, ROWS * CELL_H4  # 992 x 1008

DX1, DY1 = -31, -58
FOOT_X4, FOOT_Y4 = 124, 232  # exact 4x of (-DX1, -DY1)
ARR_FRAMES = list(range(N_FRAMES))  # [0..15] — brand-new frame every tick!

AURAS = [
    {
        "id": 285, "front_id": 295, "badge_id": 41, "code": "UI_SILVER",
        "name": "Hào Quang Bản Năng Vô Cực", "short": "Vô Cực",
        "costume_id": 1878, "costume_name": "CT Gogeta Super UI",
        "costume_icon": 29228, "set_icon": 7852,
        "set_label": "SKH Thần Vũ Trụ Kaio (5/5) / CT UI (#1878, #1885)",
        "parts": {"head": 29228, "body": 29288, "leg": 29304},
        "accent": "#7dd3fc", "accent2": "#e0f2fe", "spark": "#ffffff",
        "open_bottom": True,
        "options": '[{"param":10,"id":50},{"param":10,"id":77},{"param":103,"id":10},{"param":5,"id":14}]',
        "kind": "ui",
    },
    {
        "id": 286, "front_id": 296, "badge_id": 42, "code": "UE_HAKAI",
        "name": "Hào Quang Bản Năng Hủy Diệt", "short": "Hủy Diệt",
        "costume_id": 1894, "costume_name": "CT Vegito CC Ultra Ego",
        "costume_icon": 26224, "set_icon": 6315,
        "set_label": "Set Thần Hủy Diệt (5/5) / CT Ego (#1879, #1886, #1894)",
        "parts": {"head": 26217, "body": 26262, "leg": 26274},
        "accent": "#d946ef", "accent2": "#a855f7", "spark": "#f5d0fe",
        "open_bottom": True,
        "options": '[{"param":12,"id":50},{"param":8,"id":77},{"param":103,"id":8},{"param":6,"id":14}]',
        "kind": "ue",
    },
    {
        "id": 287, "front_id": 297, "badge_id": 43, "code": "SSJ_DIVINE",
        "name": "Hào Quang Siêu Xayda Thần Long", "short": "SSJ Vàng",
        "costume_id": 1891, "costume_name": "CT Vegito CC SSJ3",
        "costume_icon": 26176, "set_icon": 7852,
        "set_label": "SKH Trái Đất 5/5 (Songoku/Kirin/TXH) / CT SSJ1–3",
        "parts": {"head": 26169, "body": 26262, "leg": 26274},
        "accent": "#facc15", "accent2": "#f59e0b", "spark": "#fef9c3",
        "open_bottom": True,
        "options": '[{"param":11,"id":50},{"param":9,"id":77},{"param":103,"id":9},{"param":5,"id":5}]',
        "kind": "gold",
    },
    {
        "id": 288, "front_id": 298, "badge_id": 44, "code": "FROST_EMP",
        "name": "Hào Quang Thần Kiếm Băng Giá", "short": "Băng Giá",
        "costume_id": 1877, "costume_name": "CT Gogeta Super Blue",
        "costume_icon": 29216, "set_icon": 7854,
        "set_label": "SKH Cadic / CadicM (5/5) / CT Blue (#1877, #1884, #1893)",
        "parts": {"head": 29216, "body": 29288, "leg": 29304},
        "accent": "#22d3ee", "accent2": "#38bdf8", "spark": "#ecfeff",
        "open_bottom": True,
        "options": '[{"param":8,"id":50},{"param":12,"id":77},{"param":103,"id":10},{"param":5,"id":94}]',
        "kind": "frost",
    },
    {
        "id": 289, "front_id": 299, "badge_id": 45, "code": "PHOENIX_FIRE",
        "name": "Hào Quang Phượng Hoàng Lửa", "short": "Phượng Hoàng",
        "costume_id": 1892, "costume_name": "CT Vegito CC God",
        "costume_icon": 26200, "set_icon": 4647,
        "set_label": "Full Set Thần Linh (5/5) / CT Vegito God (#1892)",
        "parts": {"head": 26193, "body": 26262, "leg": 26274},
        "accent": "#fb923c", "accent2": "#ef4444", "spark": "#fef08a",
        "open_bottom": True,
        "options": '[{"param":12,"id":50},{"param":8,"id":77},{"param":103,"id":8},{"param":5,"id":5}]',
        "kind": "phoenix",
    },
    {
        "id": 290, "front_id": 300, "badge_id": 46, "code": "DARK_THUNDER",
        "name": "Hào Quang Lôi Thần Hắc Ám", "short": "Lôi Hắc Ám",
        "costume_id": 1881, "costume_name": "CT Gogeta Xeno Base",
        "costume_icon": 29210, "set_icon": 6310,
        "set_label": "Full Set Hủy Diệt (5/5) / CT Xeno/Vegito Base/Vegeta Đen",
        "parts": {"head": 29210, "body": 25685, "leg": 25701},
        "accent": "#22d3ee", "accent2": "#8b5cf6", "spark": "#e0f2fe",
        "open_bottom": False,  # Native open-bottom Nano Banana arch!
        "options": '[{"param":11,"id":50},{"param":8,"id":77},{"param":103,"id":11},{"param":5,"id":14}]',
        "kind": "thunder",
    },
    {
        "id": 291, "front_id": 301, "badge_id": 47, "code": "EMERALD_DRAGON",
        "name": "Hào Quang Long Hồn Ngọc Lục Bảo", "short": "Long Ngọc",
        "costume_id": 1873, "costume_name": "CT Broly Super SSJ3",
        "costume_icon": 28193, "set_icon": 7853,
        "set_label": "SKH Namếc 5/5 (Ốc Tiêu/Picolo/Daimao/Nail) / CT Broly",
        "parts": {"head": 28186, "body": 28194, "leg": 28210},
        "accent": "#4ade80", "accent2": "#10b981", "spark": "#ecfccb",
        "open_bottom": True,
        "options": '[{"param":9,"id":50},{"param":11,"id":77},{"param":103,"id":11},{"param":5,"id":95}]',
        "kind": "dragon",
    },
    {
        "id": 292, "front_id": 302, "badge_id": 48, "code": "ARCHANGEL",
        "name": "Hào Quang Thiên Sứ Thánh Quang", "short": "Thiên Sứ",
        "costume_id": 1888, "costume_name": "CT Ultimate Hearts",
        "costume_icon": 28154, "set_icon": 10165,
        "set_label": "Full Set Thiên Sứ (5/5) / CT Hearts (#1888) / Gohan SSJ2",
        "parts": {"head": 28154, "body": 28156, "leg": 28172},
        "accent": "#fde047", "accent2": "#ffffff", "spark": "#fef9c3",
        "open_bottom": True,
        "options": '[{"param":8,"id":50},{"param":12,"id":77},{"param":103,"id":12},{"param":6,"id":94}]',
        "kind": "angel",
    },
    {
        "id": 293, "front_id": 303, "badge_id": 49, "code": "BLOOD_DEMON",
        "name": "Hào Quang Huyết Ma Chiến Thần", "short": "Huyết Ma",
        "costume_id": 1874, "costume_name": "CT Gogeta Super Base",
        "costume_icon": 29210, "set_icon": 6320,
        "set_label": "SKH Kakarot / Nappa (5/5) / CT Gogeta Super Base (#1874)",
        "parts": {"head": 29210, "body": 29288, "leg": 29304},
        "accent": "#f43f5e", "accent2": "#dc2626", "spark": "#ffe4e6",
        "open_bottom": False,  # Native open-bottom Nano Banana arch!
        "options": '[{"param":13,"id":50},{"param":7,"id":77},{"param":103,"id":7},{"param":7,"id":5}]',
        "kind": "blood",
    },
    {
        "id": 294, "front_id": 304, "badge_id": 50, "code": "COSMIC_NEBULA",
        "name": "Hào Quang Tinh Tú Vũ Trụ", "short": "Vũ Trụ",
        "costume_id": 1880, "costume_name": "CT Gogeta Super UI-Ego",
        "costume_icon": 29240, "set_icon": 29240,
        "set_label": "Full Set +10 (5/5) / CT UI-Ego (#1880, #1887)",
        "parts": {"head": 29240, "body": 29288, "leg": 29304},
        "accent": "#38bdf8", "accent2": "#e879f9", "spark": "#ffffff",
        "open_bottom": False,  # Native open-bottom Nano Banana arch!
        "options": '[{"param":10,"id":50},{"param":10,"id":77},{"param":103,"id":10},{"param":6,"id":5}]',
        "kind": "cosmic",
    },
]

_ICON_CACHE = {}


def hex_rgb(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16))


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
    """Assemble HD real Dragon Boy character anchored at (FOOT_X4=124, FOOT_Y4=232)."""
    def trim(im):
        bb = im.getbbox()
        return im.crop(bb) if bb else im

    leg_t = trim(load_real_icon_x4(parts["leg"]))
    body_t = trim(load_real_icon_x4(parts["body"]))
    head_t = trim(load_real_icon_x4(parts["head"]))

    raw_h = leg_t.height + body_t.height + head_t.height - 40
    target_h = 158
    if raw_h > target_h:
        sc = max(0.50, min(0.84, target_h / raw_h))
        leg_t = leg_t.resize((max(1, int(leg_t.width * sc)), max(1, int(leg_t.height * sc))), Image.LANCZOS)
        body_t = body_t.resize((max(1, int(body_t.width * sc)), max(1, int(body_t.height * sc))), Image.LANCZOS)
        head_t = head_t.resize((max(1, int(head_t.width * sc)), max(1, int(head_t.height * sc))), Image.LANCZOS)

    canvas = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    ly = FOOT_Y4 - 4 - leg_t.height
    lx = FOOT_X4 - leg_t.width // 2
    by = ly - body_t.height + max(10, int(body_t.height * 0.28))
    bx = FOOT_X4 - body_t.width // 2
    is_ssj3_long = head_t.height > 96
    hy = (by - int(head_t.height * 0.56)) if is_ssj3_long else (by - head_t.height + max(14, int(min(head_t.height, 84) * 0.30)))
    hx = FOOT_X4 - head_t.width // 2

    sd = ImageDraw.Draw(canvas)
    sd.ellipse([FOOT_X4 - 34, FOOT_Y4 - 12, FOOT_X4 + 34, FOOT_Y4 + 2], fill=(0, 0, 0, 115))
    canvas.alpha_composite(leg_t, (max(0, lx), max(0, ly)))
    if is_ssj3_long:
        canvas.alpha_composite(head_t, (max(0, hx), max(0, hy)))
        canvas.alpha_composite(body_t, (max(0, bx), max(0, by)))
    else:
        canvas.alpha_composite(body_t, (max(0, bx), max(0, by)))
        canvas.alpha_composite(head_t, (max(0, hx), max(0, hy)))
    return canvas


def smoothstep(e0, e1, x):
    t = np.clip((x - e0) / (e1 - e0 + 1e-6), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def bilinear_sample(arr, sx, sy):
    """Vectorized numpy bilinear sampling for HxWx4 float32 RGBA arrays."""
    h, w, _ = arr.shape
    sx_c = np.clip(sx, 0.0, w - 1.001)
    sy_c = np.clip(sy, 0.0, h - 1.001)
    x0 = np.floor(sx_c).astype(np.int32)
    y0 = np.floor(sy_c).astype(np.int32)
    x1 = np.minimum(x0 + 1, w - 1)
    y1 = np.minimum(y0 + 1, h - 1)
    fx = (sx_c - x0)[..., None]
    fy = (sy_c - y0)[..., None]
    v00 = arr[y0, x0]
    v10 = arr[y0, x1]
    v01 = arr[y1, x0]
    v11 = arr[y1, x1]
    top = v00 * (1.0 - fx) + v10 * fx
    bot = v01 * (1.0 - fx) + v11 * fx
    return top * (1.0 - fy) + bot * fy


def black_key_and_fit(raw_path, open_bottom=True, kind=""):
    """
    Exact additive black-keying + auto-crop + smooth open-bottom inverted-U arch (∩)
    + pointed upward flame-spire crown shaping matching original `aura_25_0` & `aura_5_0`!
    """
    rgb = np.asarray(Image.open(raw_path).convert("RGB"), dtype=np.float32) / 255.0
    max_rgb = np.max(rgb, axis=2)

    # Corner-calibrated background noise floor
    h, w = max_rgb.shape
    bw, bh = max(8, w // 12), max(8, h // 12)
    corners = np.concatenate([
        max_rgb[:bh, :bw].ravel(), max_rgb[:bh, -bw:].ravel(),
        max_rgb[-bh:, :bw].ravel(), max_rgb[-bh:, -bw:].ravel(),
    ])
    floor = float(np.clip(np.percentile(corners, 95) + 0.015, 0.025, 0.095))

    # Tight bbox of luminous aura
    ys, xs = np.where(max_rgb > floor + 0.08)
    y0, y1 = max(0, int(ys.min()) - 24), min(h, int(ys.max()) + 24)
    x0, x1 = max(0, int(xs.min()) - 24), min(w, int(xs.max()) + 24)
    rgb_c = rgb[y0:y1, x0:x1]
    m_c = max_rgb[y0:y1, x0:x1]

    # Additive un-premultiplied luminous alpha -> ZERO black box / dark halo!
    alpha = np.clip((m_c - floor) / (1.0 - floor), 0.0, 1.0)
    alpha = np.clip(np.power(alpha, 0.84) * 1.24, 0.0, 1.0)
    rgb_un = np.clip(rgb_c / np.maximum(alpha[..., None], 0.09), 0.0, 1.0)

    rgba_crop = np.concatenate([rgb_un * 255.0, (alpha * 255.0)[..., None]], axis=-1).astype(np.uint8)
    im_crop = Image.fromarray(rgba_crop, mode="RGBA")

    # Fit centered into x4 cell (248x252) with extra top headroom for sharp pointed flame spires!
    fit_w, fit_h = int(CELL_W4 * 0.88), int(CELL_H4 * 0.78)
    im_crop.thumbnail((fit_w, fit_h), Image.LANCZOS)

    canvas = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    px = (CELL_W4 - im_crop.width) // 2
    py = FOOT_Y4 - im_crop.height - 2
    canvas.alpha_composite(im_crop, (px, max(28, py)))

    arr = np.asarray(canvas, dtype=np.float32) / 255.0
    yy, xx = np.mgrid[0:CELL_H4, 0:CELL_W4].astype(np.float32)
    nx = (xx - FOOT_X4) / (CELL_W4 * 0.5)  # [-1, 1]
    ny = (FOOT_Y4 - yy) / (CELL_H4 * 0.86)  # 0 at feet, ~1 near crown

    # Measure actual top luminous row so pointed flame spires stay tall & NEVER clip!
    lit_rows = np.where(arr[..., 3].max(axis=1) > 0.14)[0]
    top_lit = float(lit_rows[0]) if len(lit_rows) else 38.0
    headroom = max(12.0, top_lit - 8.0)

    # Smooth Dragon Boy flame silhouette: broad heroic shoulders + jagged multi-spire crown (`^ ^ ^`).
    # Keep #289 (phoenix wings) & #292 (angel wings/halo) wide and clean with NO artificial center tent!
    asym_map = {
        "ui": 0.025, "ue": -0.025, "gold": 0.03, "frost": -0.03,
        "phoenix": 0.0, "thunder": -0.02, "dragon": 0.025,
        "angel": 0.0, "blood": 0.03, "cosmic": -0.015,
    }
    asym = asym_map.get(kind, 0.0)
    if kind in ("angel", "phoenix"):
        # Preserve native soaring wings & halo cleanly; only give wingtips a subtle natural upward flame lift!
        taper = 0.05 if kind == "angel" else 0.08
        u_taper = smoothstep(0.62, 1.05, ny)
        inv_scale = np.maximum(0.80, 1.0 - taper * np.power(u_taper, 1.35))
        sx = FOOT_X4 + (xx - FOOT_X4) / inv_scale
        wing_peaks = np.exp(-np.power(np.abs(np.abs(nx) - 0.42) / 0.16, 1.30))
        spire = wing_peaks * smoothstep(0.55, 0.90, ny)
        spire_px = min(10.0 if kind == "angel" else 14.0, headroom * 0.60)
        sy = yy + spire * spire_px
        valley = np.zeros_like(nx)
    else:
        # Broad shoulders up to ny=0.56, then brisk inward flame sweep into 5 sharp jagged spires!
        taper = 0.24
        u_taper = smoothstep(0.56, 1.04, ny)
        inv_scale = np.maximum(0.60, 1.0 - taper * np.power(u_taper, 1.32))
        sx = FOOT_X4 + (xx - FOOT_X4) / inv_scale

        # Sharp cusp peaks (power 1.25 -> razor-pointed anime flame tongues, NOT rounded domes or 1 cone!)
        peak_c = np.exp(-np.power(np.abs(nx - asym) / 0.105, 1.25))
        peak_l = 0.72 * np.exp(-np.power(np.abs(nx + 0.285 + asym * 0.3) / 0.080, 1.25))
        peak_r = 0.68 * np.exp(-np.power(np.abs(nx - 0.295 + asym * 0.3) / 0.080, 1.25))
        peak_fl = 0.45 * np.exp(-np.power(np.abs(np.abs(nx) - 0.49) / 0.070, 1.25))
        # Crisp notched valleys between central, shoulder, and outer flame tongues
        valley_in = np.maximum(
            np.exp(-np.power(np.abs(nx + 0.155) / 0.050, 2.0)),
            np.exp(-np.power(np.abs(nx - 0.165) / 0.050, 2.0)),
        )
        valley_out = np.maximum(
            np.exp(-np.power(np.abs(nx + 0.395) / 0.048, 2.0)),
            np.exp(-np.power(np.abs(nx - 0.400) / 0.048, 2.0)),
        )
        valley = np.maximum(valley_in, 0.70 * valley_out)
        spire_profile = np.clip(peak_c + peak_l + peak_r + peak_fl - 0.30 * valley, 0.0, 1.12)
        spire = spire_profile * smoothstep(0.46, 0.84, ny)
        spire_px = min(30.0, headroom * 0.94)
        sy = yy + spire * spire_px

    # Sample warped RGBA with transparent out-of-bounds fallback (no stretched edge streaks!)
    in_bounds = (sx >= 0.0) & (sx <= CELL_W4 - 1.0) & (sy >= 0.0) & (sy <= CELL_H4 - 1.0)
    arr_warped = bilinear_sample(arr, sx, sy)
    arr_warped[..., 3] *= in_bounds.astype(np.float32)

    # Extra crisp separation right inside the crown valleys so flame tongues read as distinct blazing tips
    if kind not in ("angel", "phoenix"):
        tip_carve = 1.0 - 0.38 * valley * smoothstep(0.66, 0.96, ny)
        arr_warped[..., 3] *= np.clip(tip_carve, 0.40, 1.0)
    arr = arr_warped

    # Optional smooth inverted-U arch opening for paintings that had a closed bottom hoop
    if open_bottom:
        # Clear closed floor arc between boots smoothly (exact aura_25_0 silhouette!)
        open_x = smoothstep(0.18, 0.42, np.abs(nx))
        open_y = smoothstep(0.10, 0.34, ny)
        # Keep flanks strong; only open bottom center
        keep = np.maximum(open_x, open_y)
        arr[..., 3] *= keep

    # Slight vertical crown readability soften behind character face/chest (keeps arch vibrant!)
    torso_dist = np.sqrt((nx / 0.24) ** 2 + ((ny - 0.36) / 0.28) ** 2)
    torso_keep = 0.58 + 0.42 * smoothstep(0.45, 1.05, torso_dist)
    arr[..., 3] *= torso_keep

    # Feather outer border cleanly to alpha=0 (tighter top 3% keeps pointed tips crisp & unclipped!)
    edge_x = smoothstep(0.0, 0.045, xx / CELL_W4) * smoothstep(0.0, 0.045, 1.0 - xx / CELL_W4)
    edge_y = smoothstep(0.0, 0.03, yy / CELL_H4) * smoothstep(0.0, 0.045, 1.0 - yy / CELL_H4)
    arr[..., 3] *= edge_x * edge_y

    return arr  # float32 [0..1] RGBA


def render_upward_back_frames(base_rgba, aura):
    """
    TRUE DUAL-PHASE CONTINUOUS UPWARD FLOW-MAP ADVECTION (16 silky frames):
      - Flames, highlights, and crown licks rush & leap STRAIGHT UPWARD (vy < 0) forever!
      - ZERO sideways horizontal Jell-O oscillation!
      - Cross-faded at half-cycle offset with RMS luminosity compensation so brightness never dips!
    """
    h, w, _ = base_rgba.shape
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    nx = (xx - FOOT_X4) / (w * 0.5)
    ny = np.clip((FOOT_Y4 - yy) / (h * 0.88), 0.0, 1.2)

    # Strictly upward velocity field (negative y in image coords = UPWARD!).
    # Strongest surge along flame flanks & crown spires; sharper inward tip convergence near top peak.
    up_speed = 38.0 + 20.0 * smoothstep(0.15, 0.90, ny)
    # Slight organic variation per vertical flame column (static spatial bias, NO sideways wobble!)
    col_bias = 0.88 + 0.22 * np.sin(nx * 14.0 + aura["id"] * 0.7)
    spire_zone = (
        np.exp(-np.power(np.abs(nx) / 0.15, 1.4))
        + 0.65 * np.exp(-np.power(np.abs(np.abs(nx) - 0.25) / 0.10, 1.4))
    ) * smoothstep(0.42, 0.90, ny)
    vy = -up_speed * col_bias * (1.0 + 0.30 * spire_zone)
    # Slightly stronger inward convergence right at the crown so rising tips stay razor-pointed!
    conv = 8.0 + (4.5 if aura["kind"] in ("angel", "phoenix") else 9.5) * smoothstep(0.72, 1.02, ny)
    vx = -nx * conv * smoothstep(0.35, 1.05, ny)

    accent_rgb = np.array(hex_rgb(aura["accent"]), dtype=np.float32) / 255.0
    spark_rgb = np.array(hex_rgb(aura["spark"]), dtype=np.float32) / 255.0
    rng_const = random.Random(aura["id"] * 73)

    # Pre-seed rising sparks strictly climbing straight UPWARD (x jitter <= 3px!)
    sparks = []
    for i in range(20):
        side = -1 if i % 2 == 0 else 1
        sx0 = FOOT_X4 + side * rng_const.uniform(42, 102)
        sy0 = rng_const.uniform(40, 224)
        rise = rng_const.uniform(110, 165)
        rad = rng_const.uniform(1.6, 3.6)
        phase0 = rng_const.random()
        sparks.append((sx0, sy0, rise, rad, phase0))

    frames = []
    for f in range(N_FRAMES):
        t = f / N_FRAMES  # [0..1)
        p0 = t
        p1 = (t + 0.5) % 1.0

        # Sample strictly LOWER source pixels (y - vy*p? Wait: vy is negative -> y + vy*p samples LOWER?
        # Check sign carefully! If pixel moves UP from y_src=180 to y_dst=140 over time t:
        #   y_dst = y_src - speed*t  =>  y_src = y_dst + speed*t!
        # Since vy = -up_speed < 0, y_src = yy - vy * p = yy + up_speed * p (> yy, i.e., BELOW!). YES!!
        s0 = bilinear_sample(base_rgba, xx - vx * p0, yy - vy * p0)
        s1 = bilinear_sample(base_rgba, xx - vx * p1, yy - vy * p1)

        # Seamless half-phase cosine cross-fade (with slight alpha boost so fire stays blazing!)
        w0 = 0.5 - 0.5 * math.cos(2.0 * math.pi * p0)
        w1 = 1.0 - w0
        # Energy-preserving crossfade factor (avoids dim midpoint!)
        gain = 1.0 / math.sqrt(w0 * w0 + w1 * w1)
        gain = min(1.30, gain)

        # Multiply in premultiplied space so transparent pixels never bleed black
        p_s0 = s0[..., :3] * s0[..., 3:4]
        p_s1 = s1[..., :3] * s1[..., 3:4]
        rgb_mix = (p_s0 * w0 + p_s1 * w1) * gain
        a_mix = np.clip((s0[..., 3] * w0 + s1[..., 3] * w1) * gain * 1.06, 0.0, 1.0)

        # Vertical UPWARD-traveling luminous shimmer wave (phase moves UPWARD as t grows!)
        wave_y = ny * 7.2 - t * 2.0 * math.pi * 2.0
        shimmer = 0.92 + 0.24 * np.power(0.5 + 0.5 * np.sin(wave_y + nx * 1.8), 2.2)
        rgb_mix = rgb_mix * shimmer[..., None]
        # Subtle hot glow crest along rising wave
        crest = np.power(0.5 + 0.5 * np.sin(wave_y), 4.0) * a_mix * 0.22
        rgb_mix += crest[..., None] * spark_rgb[None, None, :]

        # Un-premultiply back cleanly for crisp RGBA
        rgb_out = np.clip(rgb_mix / np.maximum(a_mix[..., None], 0.06), 0.0, 1.0)

        # Re-enforce subtle open-bottom arch clearance so upward flow stays open at feet!
        if aura["open_bottom"]:
            keep = np.maximum(smoothstep(0.16, 0.38, np.abs(nx)), smoothstep(0.08, 0.30, ny))
            a_mix *= keep

        # Re-feather outer border so zero frame-edge clipping (tighter top keeps flame points sharp!)
        edge_x = smoothstep(0.0, 0.04, xx / w) * smoothstep(0.0, 0.04, 1.0 - xx / w)
        edge_y = smoothstep(0.0, 0.025, yy / h) * smoothstep(0.0, 0.04, 1.0 - yy / h)
        a_mix *= edge_x * edge_y

        rgba = np.concatenate([rgb_out * 255.0, (a_mix * 255.0)[..., None]], axis=-1)
        im = Image.fromarray(np.clip(rgba, 0, 255).astype(np.uint8), mode="RGBA")

        # Layer crisp upward-shooting crown & flank embers (strictly vertical leap ↑↑↑!)
        gl = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        cr = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        gd, cd = ImageDraw.Draw(gl), ImageDraw.Draw(cr)
        ac_rgb = hex_rgb(aura["accent"])
        sp_rgb = hex_rgb(aura["spark"])
        for idx_s, (sx0, sy0, rise, rad, ph0) in enumerate(sparks):
            u = (ph0 + t) % 1.0  # 0 -> 1 moving straight UP!
            sy = sy0 - u * rise
            if sy < 14 or sy > h - 14:
                continue
            sx = sx0 + math.sin(u * math.pi * 2.0 + idx_s) * 4.5
            if sx < 14 or sx > w - 14:
                continue
            fade = math.sin(u * math.pi)
            if fade < 0.15:
                continue
            # Tapered glowing teardrop ember (soft halo + bright core, NO blunt vertical tick!)
            rr_g = rad * 1.45
            rr_c = max(0.9, rad * 0.65)
            gd.ellipse([sx - rr_g, sy - rr_g * 1.25, sx + rr_g, sy + rr_g * 1.25], fill=ac_rgb + (int(195 * fade),))
            cd.ellipse([sx - rr_c, sy - rr_c * 1.2, sx + rr_c, sy + rr_c * 1.2], fill=sp_rgb + (int(255 * fade),))
        gl = gl.filter(ImageFilter.GaussianBlur(2.0))
        im = Image.alpha_composite(im, gl)
        im = Image.alpha_composite(im, cr)
        # Strictly zero outer 1-2px border AFTER ember blur so cell_edge_max == 0 always!
        out_arr = np.asarray(im, dtype=np.uint8).copy()
        out_arr[:2, :, 3] = 0
        out_arr[-2:, :, 3] = 0
        out_arr[:, :2, 3] = 0
        out_arr[:, -2:, 3] = 0
        frames.append(Image.fromarray(out_arr, mode="RGBA"))

    return frames


def render_upward_front_frames(aura):
    """
    Front Layer (IDs 295..304, layer = 1 in front of character, matching aura_25_1 & aura_5_1):
      - Delicate upward-leaping glowing electric plasma tendrils & rising sparks
      - Strictly vertical upward movement (↑↑↑) across lower torso, legs & boots
      - Keeps character's face/eyes crisp & unobstructed!
    """
    c1 = hex_rgb(aura["accent"])
    c2 = hex_rgb(aura["accent2"])
    cs = hex_rgb(aura["spark"])
    rng_const = random.Random(aura["front_id"] * 89)
    is_cosmic = aura["kind"] == "cosmic"

    # Pre-seed rising wisps & micro lightning streaks in front of boots/legs/torso
    wisps = []
    for i in range(12):
        # Spread across left/right flanks & lower body (avoid blocking center face y=82..126)
        side = -1 if i % 2 == 0 else 1
        x0 = FOOT_X4 + rng_const.uniform(-58, 58)
        y0 = rng_const.uniform(190, 232)
        rise = rng_const.uniform(90, 148)
        ph0 = rng_const.random()
        ln = rng_const.uniform(14, 28)
        wisps.append((x0, y0, rise, ph0, ln, side))

    frames = []
    for f in range(N_FRAMES):
        t = f / N_FRAMES
        rng_f = random.Random(aura["front_id"] * 131 + f * 19)
        glow_l = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
        core_l = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
        gd, cd = ImageDraw.Draw(glow_l), ImageDraw.Draw(core_l)

        # 1. Upward-leaping plasma flame streaks & sparks (aura_25_1 style!)
        for idx_w, (x0, y0, rise, ph0, ln, side) in enumerate(wisps):
            u = (ph0 + t) % 1.0
            sy = y0 - u * rise
            # Keep character's face & eyes 100% clear!
            if abs(x0 - FOOT_X4) < 42 and sy < 162:
                continue
            fade = math.sin(u * math.pi)
            if fade < 0.14:
                continue
            col = c1 if (idx_w % 2 == 0) else c2
            if is_cosmic:
                col = c1 if x0 < FOOT_X4 else c2
            sx = x0 + math.sin(u * math.pi * 2.0 + idx_w) * 3.5
            pts = [
                (sx + rng_f.uniform(-3, 3), sy + ln * 0.72),
                (sx + rng_f.uniform(-5, 5), sy + ln * 0.36),
                (sx + rng_f.uniform(-3, 3), sy),
            ]
            gd.line(pts, fill=col + (int(220 * fade),), width=4, joint="curve")
            cd.line(pts, fill=cs + (int(255 * fade),), width=2, joint="curve")

        # 2. 2-3 brief upward-crawling electric lightning arcs (boots/legs/flanks, clear of face!)
        n_arcs = 3 if aura["kind"] in ("thunder", "gold", "ue", "cosmic", "blood") else 2
        for k in range(n_arcs):
            u = ((k / n_arcs) + t * 2.0) % 1.0
            fade = math.sin(u * math.pi)
            if fade < 0.35:
                continue
            ax = FOOT_X4 + (-1 if k % 2 == 0 else 1) * rng_f.uniform(22, 62)
            ay_bot = FOOT_Y4 - 12 - u * 64
            ay_top = max(142, ay_bot - rng_f.uniform(24, 42))
            if ay_top >= ay_bot - 10:
                continue
            col = c1 if k % 2 == 0 else c2
            if is_cosmic:
                col = c1 if ax < FOOT_X4 else c2
            pts = [(ax, ay_bot)]
            for s in range(1, 5):
                frac = s / 5.0
                pts.append((ax + rng_f.uniform(-8, 8), ay_bot + (ay_top - ay_bot) * frac))
            pts.append((ax + rng_f.uniform(-5, 5), ay_top))
            gd.line(pts, fill=col + (int(215 * fade),), width=4, joint="curve")
            cd.line(pts, fill=cs + (int(255 * fade),), width=2, joint="curve")

        glow_l = glow_l.filter(ImageFilter.GaussianBlur(2.2))
        out = Image.alpha_composite(glow_l, core_l)
        frames.append(out)
    return frames


def build_data_effect_bytes():
    """Exact NRO DataEffect binary (typeData=0, 16 frames, 4x4, x1=248x252 <= 255, 215 B)."""
    buf = bytearray()
    buf.append(N_FRAMES)  # uint8 n_img = 16
    for i in range(N_FRAMES):
        col = i % COLS
        row = i // COLS
        buf.extend(struct.pack("BBBBB", i, col * CELL_W1, row * CELL_H1, CELL_W1, CELL_H1))
    buf.extend(struct.pack(">H", N_FRAMES))  # uint16 n_frames = 16
    for i in range(N_FRAMES):
        buf.append(1)  # n_parts = 1
        buf.extend(struct.pack(">hhB", DX1, DY1, i))
    buf.extend(struct.pack(">H", len(ARR_FRAMES)))  # arr_len = 16
    for f in ARR_FRAMES:
        buf.extend(struct.pack(">H", f))
    buf.extend(b"\x00\x00")
    return bytes(buf)


def verify_data_effect(b):
    pos = 0
    n_img = b[pos]; pos += 1
    assert n_img == 16
    imgs = []
    for _ in range(n_img):
        iid, x0, y0, w, h = struct.unpack_from("BBBBB", b, pos); pos += 5
        assert 0 <= x0 <= 255 and 0 <= y0 <= 255 and x0 + w <= SHEET_W1 and y0 + h <= SHEET_H1
        imgs.append({"id": iid, "x0": x0, "y0": y0, "w": w, "h": h})
    n_fr, = struct.unpack_from(">H", b, pos); pos += 2
    assert n_fr == 16
    frames = []
    for _ in range(n_fr):
        np_ = b[pos]; pos += 1
        frames.append([dict(zip(("dx", "dy", "imgId"), struct.unpack_from(">hhB", b, pos + 5 * k))) for k in range(np_)])
        pos += 5 * np_
    arr_len, = struct.unpack_from(">H", b, pos); pos += 2
    arr = list(struct.unpack_from(f">{arr_len}H", b, pos)); pos += arr_len * 2
    assert b[pos:] == b"\x00\x00" and len(b) == 215
    return {"n_img": n_img, "imgs": imgs, "frames": frames, "arr": arr, "size": len(b), "hex": b.hex()}


def pack_sheet(frames):
    sheet = Image.new("RGBA", (SHEET_W4, SHEET_H4), (0, 0, 0, 0))
    for f, im in enumerate(frames):
        sheet.paste(im, ((f % COLS) * CELL_W4, (f // COLS) * CELL_H4))
    return sheet


def write_effect_assets(eff_id, sheet4, data_bytes):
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


def build_html_studio(studio_records):
    data_json = json.dumps(studio_records, ensure_ascii=False)
    html = f"""<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="UTF-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0" />
<title>Dragon Boy Dual-Layer Upward Aura Studio — 16 Frames (#285–#294 + #295–#304)</title>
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
  .inspector {{ background: var(--panel); border: 1px solid var(--border); border-radius: var(--radius); padding: 14px 16px; display: grid; grid-template-columns: 310px 1fr; gap: 16px; }}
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
    <h1>Dragon Boy Upward Dual-Layer Aura Studio <span class="pill">16 Frames ↑↑↑ (285–294 + 295–304)</span></h1>
    <p>Chuẩn dáng vòm mở đáy <code>∩</code> của <code>aura_25_0 + aura_25_1</code>, lửa cuộn <b>bùng thẳng lên trên</b> mượt liên tục qua <b>16 frame</b> (<code>4×4</code>, <code>215 B</code>) + lớp tia điện/lửa phía trước nhân vật.</p>
  </div>
  <div class="stats-row">
    <div class="stat-chip">Back: <b>#285–#294</b></div>
    <div class="stat-chip">Front: <b>#295–#304</b></div>
    <div class="stat-chip">Frames: <b>16 (4×4)</b></div>
    <div class="stat-chip">DataEffect: <b>215 B</b></div>
  </div>
</header>

<div class="layout">
  <aside class="sidebar">
    <div class="sidebar-title"><span>10 Bộ Hào Quang Kép (↑↑↑)</span><span id="frameIndicator">F0/15</span></div>
    <div class="aura-grid" id="auraGrid"></div>
  </aside>
  <main class="stage-col">
    <section class="stage-card">
      <div class="viewport-wrap">
        <div class="viewport-badge">
          <span class="vchip" id="vBadgeId">ID #285 + #295</span>
          <span class="vchip" id="vBadgeCostume">CT #1878</span>
          <span class="vchip">16 Frames · 215 B</span>
        </div>
        <canvas id="mainCanvas" width="760" height="440"></canvas>
      </div>
      <div class="controls">
        <div>
          <div class="hero-name" id="heroName"></div>
          <div class="hero-tag" id="heroTag"></div>
        </div>
        <div class="bind-box">
          <div style="font-size:11px;font-weight:700;color:#7dd3fc;text-transform:uppercase;">Gắn tự động 2 lớp trong game</div>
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
          <div class="ctrl-label"><span>Playback (16 frames ↑↑↑)</span><span id="fpsLabel">20 FPS</span></div>
          <div class="btn-row" style="margin-bottom:8px;">
            <button class="ctrl-btn active" id="playBtn">⏸ Dừng</button>
            <button class="ctrl-btn" id="prevBtn">◀ Frame</button>
            <button class="ctrl-btn" id="nextBtn">Frame ▶</button>
          </div>
          <input type="range" id="fpsRange" min="6" max="30" value="20" />
        </div>
        <div class="ctrl-group">
          <div class="ctrl-label"><span>Chế độ lớp (Dual-Layer)</span></div>
          <div class="btn-row" id="layerBtns">
            <button class="ctrl-btn active" data-mode="dual">Kép (0+1)</button>
            <button class="ctrl-btn" data-mode="back">Sau (0)</button>
            <button class="ctrl-btn" data-mode="front">Trước (1)</button>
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
        <canvas id="atlasCanvas" width="372" height="378"></canvas>
        <div style="font-size:11px;color:var(--muted);margin-top:6px;">Atlas 4×4 (<code>ImgEffect_<span id="atlasId">285</span>.png</code>, 16 frames)</div>
      </div>
      <div class="code-panel">
        <div class="code-box"><div class="code-head"><span>Lệnh test trong game (bật kép 2 lớp)</span><button class="copy-btn" data-copy="cmd">Copy</button></div><div id="cmdText"></div></div>
        <div class="code-box"><div class="code-head"><span>SQL data_badges (Badge #<span id="sqlBadgeId"></span>)</span><button class="copy-btn" data-copy="sql">Copy</button></div><div id="sqlText"></div></div>
        <div class="code-box"><div class="code-head"><span>Binary Hex — DataEffect_<span id="hexId"></span> (215 B, tail=0000)</span><button class="copy-btn" data-copy="hex">Copy</button></div><div id="hexText" style="color:#a7f3d0;"></div></div>
      </div>
    </section>
  </main>
</div>
<div class="toast" id="toast">Đã copy!</div>

<script>
const AURAS = {data_json};
const state = {{ selected: 0, playing: true, fps: 20, fIdx: 0, mode: 'dual', bg: 'space', lastTs: 0, acc: 0 }};

const backImgs  = AURAS.map(a => {{ const i = new Image(); i.src = 'data:image/png;base64,' + a.back_b64; return i; }});
const frontImgs = AURAS.map(a => {{ const i = new Image(); i.src = 'data:image/png;base64,' + a.front_b64; return i; }});
const charImgs  = AURAS.map(a => {{ const i = new Image(); i.src = 'data:image/png;base64,' + a.char_b64; return i; }});

const cardCanvases = [];
const auraGrid = document.getElementById('auraGrid');
AURAS.forEach((a, idx) => {{
  const card = document.createElement('div');
  card.className = 'aura-card' + (idx === 0 ? ' active' : '');
  card.innerHTML = `
    <canvas width="160" height="118"></canvas>
    <div class="card-top"><span class="card-id">#${{a.id}}+${{a.front_id}}</span><span>Badge #${{a.badge_id}}</span></div>
    <div class="card-name">${{a.short}} • ${{a.costume_name.replace('CT ','')}}</div>
    <div class="card-icons">
      <img src="data:image/png;base64,${{a.ct_icon_b64}}" title="${{a.costume_name}}" />
      <img src="data:image/png;base64,${{a.set_icon_b64}}" title="${{a.set_label}}" />
      <span style="font-size:10px;color:#94a3b8;">16F ↑↑↑</span>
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
  document.getElementById('heroTag').textContent = `Back #${{a.id}} + Front #${{a.front_id}} • 16 Frames ↑↑↑`;
  document.getElementById('vBadgeId').textContent = `ID #${{a.id}} + #${{a.front_id}}`;
  document.getElementById('vBadgeCostume').textContent = `CT #${{a.costume_id}}`;
  document.getElementById('bindCtIcon').src = 'data:image/png;base64,' + a.ct_icon_b64;
  document.getElementById('bindCtName').textContent = `${{a.costume_name}} (#${{a.costume_id}})`;
  document.getElementById('bindSetIcon').src = 'data:image/png;base64,' + a.set_icon_b64;
  document.getElementById('bindSetLabel').textContent = a.set_label;
  document.getElementById('atlasId').textContent = state.mode === 'front' ? a.front_id : a.id;
  document.getElementById('sqlBadgeId').textContent = a.badge_id;
  document.getElementById('hexId').textContent = a.id;
  document.getElementById('cmdText').textContent = `aura ${{a.id}}`;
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

function drawDual(ctx, backImg, frontImg, charImg, fIdx, cx, footY, scale, mode) {{
  ctx.imageSmoothingEnabled = true; ctx.imageSmoothingQuality = 'high';
  const col = fIdx % 4, row = Math.floor(fIdx / 4);
  const sw = 248, sh = 252;
  const sx = col * sw, sy = row * sh;
  const dw = sw * scale, dh = sh * scale;
  const dx = cx - dw / 2, dy = footY - 232 * scale;
  if ((mode === 'dual' || mode === 'back') && backImg.complete) ctx.drawImage(backImg, sx, sy, sw, sh, dx, dy, dw, dh);
  if (charImg.complete) ctx.drawImage(charImg, dx, dy, dw, dh);
  if ((mode === 'dual' || mode === 'front') && frontImg.complete) ctx.drawImage(frontImg, sx, sy, sw, sh, dx, dy, dw, dh);
}}

function renderAll() {{
  const a = AURAS[state.selected];
  AURAS.forEach((au, i) => {{
    const cv = cardCanvases[i], ctx = cv.getContext('2d');
    ctx.fillStyle = '#080c18'; ctx.fillRect(0, 0, cv.width, cv.height);
    drawDual(ctx, backImgs[i], frontImgs[i], charImgs[i], state.fIdx, cv.width/2, cv.height - 6, 0.44, state.mode);
  }});
  const mc = document.getElementById('mainCanvas'), mctx = mc.getContext('2d');
  drawBackground(mctx, mc.width, mc.height, state.bg);
  drawDual(mctx, backImgs[state.selected], frontImgs[state.selected], charImgs[state.selected], state.fIdx, mc.width/2, mc.height - 34, 1.56, state.mode);

  const ac = document.getElementById('atlasCanvas'), actx = ac.getContext('2d');
  actx.imageSmoothingEnabled = true;
  actx.clearRect(0, 0, ac.width, ac.height);
  const srcAtlas = state.mode === 'front' ? frontImgs[state.selected] : backImgs[state.selected];
  if (srcAtlas.complete) actx.drawImage(srcAtlas, 0, 0, ac.width, ac.height);
  const cw = ac.width / 4, ch = ac.height / 4;
  for (let i = 0; i < 16; i++) {{
    const x = (i % 4) * cw, y = Math.floor(i / 4) * ch;
    actx.strokeStyle = i === state.fIdx ? '#fbbf24' : 'rgba(255,255,255,0.20)';
    actx.lineWidth = i === state.fIdx ? 3 : 1;
    actx.strokeRect(x, y, cw, ch);
    actx.fillStyle = i === state.fIdx ? '#fbbf24' : 'rgba(255,255,255,0.72)';
    actx.font = 'bold 11px monospace'; actx.fillText('F' + i, x + 4, y + 13);
  }}
  document.getElementById('frameIndicator').textContent = `F${{state.fIdx}}/15`;
}}

function tick(ts) {{
  if (!state.lastTs) state.lastTs = ts;
  const dt = (ts - state.lastTs) / 1000; state.lastTs = ts;
  if (state.playing) {{
    state.acc += dt;
    const step = 1 / state.fps;
    while (state.acc >= step) {{ state.acc -= step; state.fIdx = (state.fIdx + 1) % 16; }}
  }}
  renderAll();
  requestAnimationFrame(tick);
}}

document.getElementById('playBtn').onclick = (e) => {{ state.playing = !state.playing; e.target.textContent = state.playing ? '⏸ Dừng' : '▶ Phát'; e.target.classList.toggle('active', state.playing); }};
document.getElementById('prevBtn').onclick = () => {{ state.playing = false; document.getElementById('playBtn').textContent = '▶ Phát'; state.fIdx = (state.fIdx + 15) % 16; }};
document.getElementById('nextBtn').onclick = () => {{ state.playing = false; document.getElementById('playBtn').textContent = '▶ Phát'; state.fIdx = (state.fIdx + 1) % 16; }};
document.getElementById('fpsRange').oninput = (e) => {{ state.fps = +e.target.value; document.getElementById('fpsLabel').textContent = state.fps + ' FPS'; }};
document.querySelectorAll('#layerBtns button').forEach(b => b.onclick = () => {{
  state.mode = b.dataset.mode;
  document.querySelectorAll('#layerBtns button').forEach(x => x.classList.toggle('active', x === b));
  const a = AURAS[state.selected];
  document.getElementById('atlasId').textContent = state.mode === 'front' ? a.front_id : a.id;
}});
document.querySelectorAll('#bgBtns button').forEach(b => b.onclick = () => {{
  state.bg = b.dataset.bg;
  document.querySelectorAll('#bgBtns button').forEach(x => x.classList.toggle('active', x === b));
}});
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


def make_split_bg(w, h):
    """Left half Vũ Trụ (dark), right half Đảo Kame (bright sky/sea/sand)."""
    im = Image.new("RGBA", (w, h), (8, 12, 24, 255))
    d = ImageDraw.Draw(im)
    mid = w // 2
    d.rectangle([0, 0, mid, h], fill=(6, 10, 22, 255))
    for i in range(18):
        d.point(((i * 53) % mid, (i * 37) % int(h * 0.72)), fill=(220, 235, 255, 190))
    d.rectangle([mid, 0, w, int(h * 0.56)], fill=(68, 184, 242, 255))
    d.rectangle([mid, int(h * 0.56), w, int(h * 0.79)], fill=(3, 126, 186, 255))
    d.rectangle([mid, int(h * 0.79), w, h], fill=(238, 200, 134, 255))
    d.line([(mid, 0), (mid, h)], fill=(255, 255, 255, 80), width=1)
    return im


def main():
    ARTIFACT_SCRATCH.mkdir(parents=True, exist_ok=True)
    f_title = load_vn_font(13)
    f_sub = load_vn_font(11)
    f_chip = load_vn_font(10)

    data_bytes = build_data_effect_bytes()
    meta = verify_data_effect(data_bytes)
    print(f"DataEffect verified: {meta['size']} B | 16 frames (4x4) | x1 sheet {SHEET_W1}x{SHEET_H1} | dx={DX1}, dy={DY1}")

    tw, th = 276, 314
    preview = Image.new("RGBA", (tw * 5, th * 2), (10, 14, 24, 255))
    motion_picks = {285: None, 289: None, 291: None, 294: None}
    studio_records = []
    inline_records = []

    for idx, aura in enumerate(AURAS):
        eff_id = aura["id"]
        front_id = aura["front_id"]
        raw_path = ARTIFACT_SCRATCH / f"aura_raw_{eff_id}.png"
        assert raw_path.exists(), f"Missing {raw_path}"

        base_rgba = black_key_and_fit(raw_path, open_bottom=aura["open_bottom"], kind=aura["kind"])
        back_frames = render_upward_back_frames(base_rgba, aura)
        front_frames = render_upward_front_frames(aura)

        back_sheet = pack_sheet(back_frames)
        front_sheet = pack_sheet(front_frames)

        write_effect_assets(eff_id, back_sheet, data_bytes)
        write_effect_assets(front_id, front_sheet, data_bytes)

        char_x4 = assemble_real_character_x4(aura["parts"])
        ct_icon = load_real_icon_x4(aura["costume_icon"])
        set_icon = load_real_icon_x4(aura["set_icon"])

        # Capture motion frames 0, 4, 8, 12 for motion QA strip
        if eff_id in motion_picks:
            motion_picks[eff_id] = (aura, [back_frames[k] for k in (0, 4, 8, 12)], [front_frames[k] for k in (0, 4, 8, 12)], char_x4)

        # Studio records (quantized x4 992x1008 for crisp fast HTML loading)
        ct_s = ct_icon.copy(); ct_s.thumbnail((64, 64), Image.LANCZOS)
        st_s = set_icon.copy(); st_s.thumbnail((64, 64), Image.LANCZOS)
        studio_records.append({
            **{k: v for k, v in aura.items() if k not in ("parts", "open_bottom")},
            "back_b64": img_to_b64(back_sheet, quantize_colors=96),
            "front_b64": img_to_b64(front_sheet, quantize_colors=48),
            "char_b64": img_to_b64(char_x4, quantize_colors=96),
            "ct_icon_b64": img_to_b64(ct_s),
            "set_icon_b64": img_to_b64(st_s),
            "meta": meta,
        })

        # Inline widget records (smooth quantized x2 496x504 sheets)
        ct_i = ct_icon.copy(); ct_i.thumbnail((48, 48), Image.LANCZOS)
        st_i = set_icon.copy(); st_i.thumbnail((48, 48), Image.LANCZOS)
        b2 = img_to_b64(back_sheet.resize((SHEET_W1 * 2, SHEET_H1 * 2), Image.LANCZOS), quantize_colors=64)
        f2 = img_to_b64(front_sheet.resize((SHEET_W1 * 2, SHEET_H1 * 2), Image.LANCZOS), quantize_colors=32)
        c2 = img_to_b64(char_x4.resize((CELL_W1 * 2, CELL_H1 * 2), Image.LANCZOS), quantize_colors=64)
        inline_records.append({
            "id": eff_id, "front_id": front_id, "badge_id": aura["badge_id"],
            "short": aura["short"], "name": aura["name"],
            "costume_id": aura["costume_id"], "costume_name": aura["costume_name"],
            "set_label": aura["set_label"], "color": aura["accent"],
            "back2_b64": b2, "front2_b64": f2, "char2_b64": c2,
            "ct_b64": img_to_b64(ct_i, quantize_colors=48),
            "set_b64": img_to_b64(st_i, quantize_colors=48),
        })

        # Compose 5x2 split dark/bright QA tile (showing BOTH Back + Character + Front!)
        bg_tile = make_split_bg(tw - 12, 256)
        tile = Image.new("RGBA", (tw, th), (12, 16, 28, 255))
        tile.alpha_composite(bg_tile, (6, 6))
        td = ImageDraw.Draw(tile)
        td.rounded_rectangle([6, 6, tw - 6, th - 6], radius=10, outline=(62, 82, 118, 255), width=2)
        ox = (tw - CELL_W4) // 2
        oy = 8
        tile.alpha_composite(back_frames[4], (ox, oy))
        tile.alpha_composite(char_x4, (ox, oy))
        tile.alpha_composite(front_frames[4], (ox, oy))
        # Labels
        td.rectangle([10, 10, 56, 26], fill=(0, 0, 0, 175))
        td.text((14, 12), "Vũ Trụ", fill=(241, 245, 249, 255), font=f_chip)
        td.rectangle([tw - 66, 10, tw - 10, 26], fill=(0, 0, 0, 175))
        td.text((tw - 61, 12), "Đảo Kame", fill=(241, 245, 249, 255), font=f_chip)
        ct_t = ct_icon.copy(); ct_t.thumbnail((26, 26), Image.LANCZOS)
        st_t = set_icon.copy(); st_t.thumbnail((26, 26), Image.LANCZOS)
        td.rectangle([10, 32, 38, 60], fill=(8, 13, 26, 220), outline=(96, 165, 250, 220))
        tile.alpha_composite(ct_t, (10 + (28 - ct_t.width)//2, 32 + (28 - ct_t.height)//2))
        td.rectangle([10, 64, 38, 92], fill=(8, 13, 26, 220), outline=(251, 191, 36, 220))
        tile.alpha_composite(st_t, (10 + (28 - st_t.width)//2, 64 + (28 - st_t.height)//2))
        td.text((12, 268), f"#{eff_id}+{front_id} {aura['short']} · {aura['costume_name']}", fill=(251, 191, 36, 255), font=f_title)
        td.text((12, 288), aura["set_label"], fill=(226, 232, 240, 255), font=f_sub)
        preview.alpha_composite(tile, ((idx % 5) * tw, (idx // 5) * th))
        print(f"16F Aura #{eff_id}+{front_id} OK | inline back+front={(len(b2)+len(f2))/1024:.1f}KB")

    # Build 4x4 motion verification strip: rows = #285, #289, #291, #294 | cols = F0, F4, F8, F12
    mw, mh = 256, 276
    motion = Image.new("RGBA", (mw * 4, mh * 4), (8, 12, 22, 255))
    md = ImageDraw.Draw(motion)
    for ri, eid in enumerate((285, 289, 291, 294)):
        au, bfs, ffs, ch = motion_picks[eid]
        for ci, fnum in enumerate((0, 4, 8, 12)):
            x, y = ci * mw, ri * mh
            md.rectangle([x + 3, y + 3, x + mw - 3, y + mh - 3], fill=(10, 15, 28, 255), outline=(55, 76, 112, 255))
            motion.alpha_composite(bfs[ci], (x + 4, y + 20))
            motion.alpha_composite(ch, (x + 4, y + 20))
            motion.alpha_composite(ffs[ci], (x + 4, y + 20))
            md.text((x + 10, y + 6), f"#{eid}+{au['front_id']} {au['short']} · F{fnum}/15 ↑", fill=(251, 191, 36, 255), font=f_sub)

    preview_path = ARTIFACT_SCRATCH / "auras_preview_285_294.png"
    motion_path = ARTIFACT_SCRATCH / "aura_upward_motion.png"
    inline_path = ARTIFACT_SCRATCH / "inline_assets.json"
    preview.convert("RGB").save(preview_path, format="PNG")
    motion.convert("RGB").save(motion_path, format="PNG")
    inline_path.write_text(json.dumps(inline_records, ensure_ascii=False), encoding="utf-8")
    html_path = build_html_studio(studio_records)
    print(f"Preview PNG: {preview_path}")
    print(f"Motion PNG:  {motion_path}")
    print(f"Inline JSON: {inline_path} ({inline_path.stat().st_size/1024:.1f} KB)")
    print(f"HTML Studio: {html_path} ({html_path.stat().st_size/1024:.1f} KB)")


if __name__ == "__main__":
    main()
