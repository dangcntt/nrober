#!/usr/bin/env python3
"""
Organic Fluid-Turbulence & Radial-Burst Dragon Boy Aura Generator (IDs 285..294).

Directly modeled on the REAL original NRO auras inspected in `data/img_by_name/x4/`:
  - aura_5 / aura_25  : hollow horseshoe curling plasma flame wisps + fine dust
  - aura_18           : silky vertical flowing updraft Ki streams
  - aura_22 / aura_12 : domain-warped turbulent fBm fire/plasma with white-hot core
  - aura_20           : swirling violet-blue plasma cloud + electric outer filaments
  - aura_7 / aura_30 / aura_35 / aura_86 / aura_93 : fierce 60+ needle radial spiky Ki bursts

ZERO hard black ink outlines. ZERO stiff geometric ground ovals. ZERO polygon stickers!
Pure numpy vectorized multi-octave domain-warped periodic field synthesis + emissive
blackbody color ramps + crisp white-core electric lightning + soft glowing ember motes.

Outputs:
  - data/effdata/DataEffect_{285..294}  + New/data/effdata/DataEffect_{285..294} (142 B)
  - data/effect/x{1..4}/ImgEffect_*.png + New/data/effect/x{1..4}/ImgEffect_*.png
  - docs/mockups/aura_studio_285_294.html (real x4 characters + icons + smooth Atlas)
  - scratch/auras_preview_285_294.png & scratch/inline_assets.json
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
CELL_W1, CELL_H1 = 60, 62
SHEET_W1, SHEET_H1 = COLS * CELL_W1, ROWS * CELL_H1  # 180 x 186

# Native x4 resolution (smooth emissive numpy fields!)
CELL_W4, CELL_H4 = CELL_W1 * 4, CELL_H1 * 4  # 240 x 248
SHEET_W4, SHEET_H4 = COLS * CELL_W4, ROWS * CELL_H4  # 720 x 744

DX1, DY1 = -30, -56
ARR_FRAMES = [f for f in range(N_FRAMES) for _ in (0, 1)]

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

# Precomputed coordinate grid for native x4 cell (240 x 248)
_YY, _XX = np.mgrid[0:CELL_H4, 0:CELL_W4].astype(np.float32)
# Normalized coordinates: X in [-1, 1], Y in [0 (feet bottom) .. 1 (top)]
NX = (_XX - 120.0) / 100.0
NY = (224.0 - _YY) / 206.0
# Center-body polar coordinates centered around warrior's waist/chest
PY_C = (146.0 - _YY) / 106.0  # -0.9 at feet, 0 at waist, +1.3 above head
R_BODY = np.sqrt((NX * 1.12) ** 2 + (PY_C * 0.78) ** 2)
ANG = np.arctan2(PY_C, NX)  # [-pi, pi]

_ICON_CACHE = {}


def hex_arr(h):
    h = h.lstrip("#")
    return np.array([int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16)], dtype=np.float32) / 255.0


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
    hy = (by - int(head_t.height * 0.56)) if is_ssj3_long else (by - head_t.height + max(16, int(min(head_t.height, 92) * 0.30)))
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


def smoothstep(edge0, edge1, x):
    t = np.clip((x - edge0) / (edge1 - edge0 + 1e-6), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def trig_fbm(x, y, phase, octaves=5, seed=0, flow_y=2.0, freq0=2.6):
    """
    Smooth seamless periodic multi-octave pseudo-fBm field using randomly oriented
    plane waves whose time phases advance by exact integer multiples of `phase`
    so frame 0..8 wraps 100% seamlessly like silk!
    """
    rng = random.Random(seed)
    val = np.zeros_like(x, dtype=np.float32)
    amp = 0.52
    norm = 0.0
    freq = freq0
    for o in range(octaves):
        # Sum 3 rotated waves per octave for rich organic isotropy (no grid artifacts!)
        acc = np.zeros_like(x, dtype=np.float32)
        for w_i in range(3):
            theta = rng.uniform(0, 2 * math.pi)
            kx = math.cos(theta) * freq
            ky = math.sin(theta) * freq
            ph0 = rng.uniform(0, 2 * math.pi)
            # Integer temporal cycle ensures exact seamless loop
            k_t = rng.choice((-2, -1, 1, 2))
            adv = flow_y * (o + 1) * 0.45 * phase
            acc += np.sin(kx * x + ky * y - adv + k_t * phase + ph0)
        val += amp * (acc / 3.0)
        norm += amp
        amp *= 0.52
        freq *= 1.92
    return (val / norm) * 0.5 + 0.5  # [0..1]


def warped_flame_field(x, y, phase, seed, warp=1.35, flow=1.8, freq=2.8):
    """Domain-warped turbulent flame field — identical organic curling look to aura_5 / 22 / 25!"""
    qx = trig_fbm(x, y, phase, octaves=4, seed=seed + 11, flow_y=flow, freq0=freq) - 0.5
    qy = trig_fbm(x + 2.3, y - 1.7, phase, octaves=4, seed=seed + 29, flow_y=flow * 1.15, freq0=freq) - 0.5
    rx = trig_fbm(x + warp * qx, y + warp * qy, phase, octaves=4, seed=seed + 47, flow_y=flow * 0.9, freq0=freq * 1.18) - 0.5
    ry = trig_fbm(x + warp * qy + 1.4, y + warp * qx - 0.9, phase, octaves=4, seed=seed + 61, flow_y=flow * 1.2, freq0=freq * 1.18) - 0.5
    f = trig_fbm(x + warp * 0.95 * rx, y + warp * 0.95 * ry, phase, octaves=5, seed=seed + 83, flow_y=flow * 1.35, freq0=freq * 1.35)
    # Sharpen wisps subtly like anime fire tongues
    return np.clip(f * 1.18 - 0.09, 0.0, 1.0)


def radial_burst_field(x, y, phase, seed, n_spikes=32, inner_r=0.22, outer_r=0.92, sharpness=1.6):
    """
    Upward-sweeping fiery spiky Ki burst modeled directly on aura_7 / aura_30 / aura_35 / aura_86 / aura_93!
    Anchor sits below boots so ALL spikes sweep UPWARD & slightly outward (flame crown, NOT bicycle spokes!),
    domain-warped by smooth turbulence so every spike bends organically like real Dragon Ball fire!
    """
    # Anchor BELOW feet (y = -0.25) so spikes fan UPWARD like real aura_30 / aura_35 / aura_86 / aura_93!
    px = x * (1.12 + 0.32 * np.clip(y, 0.0, 1.0))
    py = (y + 0.24) * 0.72
    r = np.sqrt(px * px + py * py)
    ang = np.arctan2(py, px)

    # Organic domain warp bends every spike into curling fiery tongues (no straight ruler spokes!)
    turb = trig_fbm(x * 2.1, y * 2.1, phase, octaves=4, seed=seed + 19, flow_y=1.8, freq0=2.8)
    ang_w = ang + 0.14 * (turb - 0.5)

    # Narrow flame fan centered upward (around +pi/2)
    fan = np.exp(-(((ang - math.pi * 0.5) / 0.85) ** 2))
    bot_cut = smoothstep(-0.08, 0.12, y)

    rng = random.Random(seed)
    ray = np.zeros_like(ang)
    for k in range(3):
        f = n_spikes * (0.55 + k * 0.45)
        ph0 = rng.uniform(0, 2 * math.pi)
        kt = rng.choice((-2, -1, 1, 2))
        w = 0.55 if k == 0 else (0.30 if k == 1 else 0.18)
        ray += w * (0.5 + 0.5 * np.cos(ang_w * f + kt * phase + ph0))
    ray = np.power(np.clip(ray, 0.0, 1.0), min(1.85, sharpness * 0.72))

    # Height profile: dense roaring body at torso/shoulders, fierce jagged spikes rising above head!
    max_r = (0.48 + 0.58 * ray + 0.22 * (turb - 0.5)) * (0.62 + 0.44 * fan)
    body = smoothstep(max_r + 0.04, max_r - 0.20, r)
    # Thick inner fiery flame base + glowing edge needles
    core_shell = smoothstep(0.68, 0.24, np.sqrt((x * 1.45) ** 2 + ((y - 0.36) * 0.92) ** 2)) * (0.55 + 0.65 * turb)
    halo = np.exp(-np.maximum(0, r - max_r * 0.78) ** 2 / 0.045) * 0.34
    return np.clip((body * (0.55 + 0.65 * ray) + core_shell * 0.52 + halo) * bot_cut, 0.0, 1.0)


def updraft_stream_field(x, y, phase, seed, width=0.58, height=1.0):
    """
    Silky vertical flowing plasma updraft streaks modeled directly on aura_18!
    Curves gently around feet and streams upward into soft luminous tips.
    """
    # Pinch slightly toward bottom center and top tip (teardrop/flame silhouette)
    env_w = width * (0.58 + 0.55 * np.sin(np.clip(y / height, 0, 1) * math.pi * 0.92 + 0.08))
    dx = x / np.maximum(0.18, env_w)
    shell = np.exp(-(dx ** 2) * 1.65)
    # Organic vertical streaks drifting upward
    warp = (trig_fbm(x * 1.8, y * 1.4, phase, octaves=3, seed=seed + 7, flow_y=1.6, freq0=2.8) - 0.5) * 0.34
    s1 = 0.5 + 0.5 * np.sin((dx + warp) * 15.0 + 0.6 * np.sin(y * 5.0 - phase * 2))
    s2 = 0.5 + 0.5 * np.sin((dx - warp * 0.8) * 26.0 + 0.8 * np.cos(y * 6.5 - phase * 3))
    streaks = np.power(s1, 2.2) * 0.65 + np.power(s2, 3.0) * 0.45
    # Vertical envelope: bright at bottom, wispy dissolving tips at top
    v_env = smoothstep(-0.04, 0.08, y) * smoothstep(height + 0.05, height * 0.36, y)
    # Jagged top flicker
    tip_n = trig_fbm(x * 3.0, y * 2.0, phase, octaves=3, seed=seed + 31, flow_y=2.2, freq0=3.2)
    top_cut = smoothstep(height * (0.72 + 0.34 * tip_n), height * 0.42, y)
    return np.clip(shell * (0.34 + 0.92 * streaks) * v_env * top_cut, 0.0, 1.0)


def horseshoe_mask(x, y, phase, seed, inner_rx=0.34, inner_ry=0.38, outer_rx=0.76, outer_ry=0.66):
    """
    Open-center horseshoe mask modeled directly on aura_5 & aura_25 so the warrior
    stands cleanly inside curling energy flame wisps!
    """
    ex = x / outer_rx
    ey = (y - 0.40) / outer_ry
    outer_d = np.sqrt(ex * ex + ey * ey)
    # Flame rises taller at top crown
    top_stretch = 0.88 + 0.28 * smoothstep(0.35, 0.95, y)
    outer_env = smoothstep(1.08 * top_stretch, 0.52, outer_d)

    ix = x / inner_rx
    iy = (y - 0.34) / inner_ry
    inner_d = np.sqrt(ix * ix + iy * iy)
    inner_hole = smoothstep(0.55, 1.05, inner_d)

    # Bottom cutoff at feet
    bot = smoothstep(-0.04, 0.08, y)
    return np.clip(outer_env * inner_hole * bot, 0.0, 1.0)


def color_ramp(intensity, hex_stops, alpha_pow=0.92, alpha_gain=1.18):
    """
    Smooth emissive anime/blackbody color ramp:
      stops = [0.00, 0.25, 0.52, 0.78, 1.00] -> palette colors [0..4]
    """
    d = np.clip(intensity, 0.0, 1.0)
    cols = [hex_arr(h) for h in hex_stops]
    pts = [0.0, 0.26, 0.54, 0.80, 1.0]
    rgb = np.zeros(d.shape + (3,), dtype=np.float32)
    for i in range(4):
        p0, p1 = pts[i], pts[i + 1]
        m = (d >= p0) & (d <= p1) if i < 3 else (d >= p0)
        t = np.clip((d - p0) / (p1 - p0 + 1e-6), 0.0, 1.0)
        t = t * t * (3.0 - 2.0 * t)
        for c in range(3):
            rgb[..., c] = np.where(m, cols[i][c] * (1.0 - t) + cols[i + 1][c] * t, rgb[..., c])
    alpha = np.clip(np.power(d, alpha_pow) * alpha_gain, 0.0, 1.0)
    rgba = np.concatenate([rgb * 255.0, (alpha * 255.0)[..., None]], axis=-1)
    return Image.fromarray(np.clip(rgba, 0, 255).astype(np.uint8), mode="RGBA")


def add_glowing_lightning(img, rng, count, color_glow, color_core="#ffffff", r_min=46, r_max=98, width_glow=5, width_core=1.6, tight=True):
    """Delicate crackling electric lightning matching aura_20 / aura_30 / aura_35."""
    glow_l = Image.new("RGBA", img.size, (0, 0, 0, 0))
    core_l = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow_l)
    cd = ImageDraw.Draw(core_l)
    gc = tuple(int(color_glow.lstrip("#")[i:i+2], 16) for i in (0, 2, 4)) + (210,)
    cc = tuple(int(color_core.lstrip("#")[i:i+2], 16) for i in (0, 2, 4)) + (255,)
    cx, cy = 120, 146
    for _ in range(count):
        a0 = rng.uniform(0, 2 * math.pi)
        da = rng.uniform(0.7, 1.6) * rng.choice((-1, 1)) if tight else rng.uniform(1.8, 3.0)
        r0 = rng.uniform(r_min, r_max)
        r1 = rng.uniform(r_min, r_max)
        p0 = (cx + math.cos(a0) * r0 * 0.85, cy + math.sin(a0) * r0 * 1.1)
        p1 = (cx + math.cos(a0 + da) * r1 * 0.85, cy + math.sin(a0 + da) * r1 * 1.1)
        segs = rng.randint(6, 9)
        dx, dy = p1[0] - p0[0], p1[1] - p0[1]
        dist = max(1.0, math.hypot(dx, dy))
        nx, ny = -dy / dist, dx / dist
        pts = [p0]
        for s in range(1, segs):
            t = s / segs
            off = rng.uniform(-14, 14) * math.sin(t * math.pi)
            pts.append((p0[0] + dx * t + nx * off, p0[1] + dy * t + ny * off))
        pts.append(p1)
        gd.line(pts, fill=gc, width=int(width_glow), joint="curve")
        cd.line(pts, fill=cc, width=max(1, int(round(width_core))), joint="curve")
    glow_l = glow_l.filter(ImageFilter.GaussianBlur(2.6))
    out = Image.alpha_composite(img, glow_l)
    return Image.alpha_composite(out, core_l)


def add_soft_embers(img, rng, count, hex_col, core_hex="#ffffff", frame_idx=0, upward=True, sparkle=False):
    glow_l = Image.new("RGBA", img.size, (0, 0, 0, 0))
    core_l = Image.new("RGBA", img.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow_l)
    cd = ImageDraw.Draw(core_l)
    rgb = tuple(int(hex_col.lstrip("#")[i:i+2], 16) for i in (0, 2, 4))
    crgb = tuple(int(core_hex.lstrip("#")[i:i+2], 16) for i in (0, 2, 4))
    for i in range(count):
        base_x = rng.uniform(34, 206)
        base_y = rng.uniform(30, 214)
        shift = (frame_idx / N_FRAMES) * 185.0
        y = (base_y - shift) % 192 + 24 if upward else (base_y + shift * 0.6) % 192 + 24
        x = base_x + math.sin(i * 1.9 + 2 * math.pi * frame_idx / N_FRAMES) * 10
        r = rng.uniform(1.8, 4.2)
        fade = math.sin(((y - 24) / 192.0) * math.pi)
        a_g = int(215 * fade)
        a_c = int(255 * fade)
        if sparkle and i % 2 == 0:
            sr = r * 2.3
            ri = sr * 0.25
            pts = [(x, y-sr),(x+ri,y-ri),(x+sr,y),(x+ri,y+ri),(x,y+sr),(x-ri,y+ri),(x-sr,y),(x-ri,y-ri)]
            gd.polygon(pts, fill=rgb + (a_g,))
            cd.ellipse([x - r*0.5, y - r*0.5, x + r*0.5, y + r*0.5], fill=crgb + (a_c,))
        else:
            gd.ellipse([x - r*1.7, y - r*1.7, x + r*1.7, y + r*1.7], fill=rgb + (a_g,))
            cd.ellipse([x - r*0.65, y - r*0.65, x + r*0.65, y + r*0.65], fill=crgb + (a_c,))
    glow_l = glow_l.filter(ImageFilter.GaussianBlur(2.4))
    out = Image.alpha_composite(img, glow_l)
    return Image.alpha_composite(out, core_l)


def render_organic_aura_frame(aura, frame_idx):
    eff_id = aura["id"]
    kind = aura["kind"]
    pal = aura["palette"]
    phase = 2.0 * math.pi * frame_idx / N_FRAMES
    rng = random.Random(eff_id * 53 + frame_idx * 17)
    rng_const = random.Random(eff_id * 71)  # consistent particle positions across loop

    if kind == "ui":
        # aura_5 + aura_18: hollow horseshoe silver-white curling flame wisps + silky cyan updraft
        turb = warped_flame_field(NX, NY, phase, seed=285, warp=1.45, flow=2.1, freq=3.1)
        hs = horseshoe_mask(NX, NY, phase, seed=285, inner_rx=0.31, inner_ry=0.36, outer_rx=0.78, outer_ry=0.68)
        up = updraft_stream_field(NX, NY, phase, seed=285, width=0.56, height=0.98)
        dens = np.clip(hs * np.power(turb, 0.92) * 1.48 + up * 0.42, 0.0, 1.0)
        img = color_ramp(dens, pal, alpha_pow=0.86, alpha_gain=1.22)
        img = add_soft_embers(img, rng_const, 22, "#bae6fd", "#ffffff", frame_idx, upward=True, sparkle=True)
        img = add_glowing_lightning(img, rng, 2, "#60a5fa", "#ffffff", r_min=44, r_max=88, width_glow=4, width_core=1.3)

    elif kind == "ue":
        # aura_30 + aura_20: royal-purple/magenta spiky burst + turbulent Hakai plasma + Hakai orbs
        burst = radial_burst_field(NX, NY, phase, seed=286, n_spikes=58, inner_r=0.22, outer_r=0.92, sharpness=2.4)
        turb = warped_flame_field(NX, NY, phase, seed=286, warp=1.55, flow=1.9, freq=3.2)
        hs = horseshoe_mask(NX, NY, phase, seed=286, inner_rx=0.22, inner_ry=0.28, outer_rx=0.82, outer_ry=0.70)
        dens = np.clip(burst * 0.85 + hs * turb * 0.95, 0.0, 1.0)
        img = color_ramp(dens, pal, alpha_pow=0.82, alpha_gain=1.28)
        img = add_glowing_lightning(img, rng, 4, "#e879f9", "#ffffff", r_min=46, r_max=96, width_glow=5, width_core=1.5)
        # 4 glowing dark-core Hakai energy orbs
        ol = Image.new("RGBA", img.size, (0, 0, 0, 0))
        od = ImageDraw.Draw(ol)
        for k in range(4):
            a = phase + k * (math.pi / 2)
            ox = 120 + math.cos(a) * 82
            oy = 148 + math.sin(a) * 34 + math.sin(a * 2) * 16
            od.ellipse([ox - 12, oy - 12, ox + 12, oy + 12], fill=(217, 70, 239, 175))
        ol = ol.filter(ImageFilter.GaussianBlur(4.0))
        img = Image.alpha_composite(img, ol)
        od2 = ImageDraw.Draw(img)
        for k in range(4):
            a = phase + k * (math.pi / 2)
            ox = 120 + math.cos(a) * 82
            oy = 148 + math.sin(a) * 34 + math.sin(a * 2) * 16
            od2.ellipse([ox - 6.5, oy - 6.5, ox + 6.5, oy + 6.5], fill=(22, 4, 42, 245), outline=(245, 208, 254, 245), width=2)

    elif kind == "gold":
        # aura_7 + aura_30: classic blazing golden DBZ radial spiky Ki burst + SSJ2 lightning
        burst = radial_burst_field(NX, NY, phase, seed=287, n_spikes=64, inner_r=0.20, outer_r=0.94, sharpness=2.5)
        up = updraft_stream_field(NX, NY, phase, seed=287, width=0.52, height=0.96)
        dens = np.clip(burst * 1.05 + up * 0.35, 0.0, 1.0)
        img = color_ramp(dens, pal, alpha_pow=0.80, alpha_gain=1.30)
        img = add_glowing_lightning(img, rng, 5, "#fde047", "#ffffff", r_min=44, r_max=96, width_glow=5.5, width_core=1.7)
        img = add_soft_embers(img, rng_const, 14, "#facc15", "#ffffff", frame_idx, upward=True)

    elif kind == "frost":
        # aura_18 + aura_25: silky cyan-cobalt flowing updraft Ki streams + icy turquoise wisps
        up = updraft_stream_field(NX, NY, phase, seed=288, width=0.62, height=1.0)
        turb = warped_flame_field(NX, NY, phase, seed=288, warp=1.35, flow=2.2, freq=3.3)
        hs = horseshoe_mask(NX, NY, phase, seed=288, inner_rx=0.28, inner_ry=0.34, outer_rx=0.78, outer_ry=0.68)
        dens = np.clip(up * 1.02 + hs * np.power(turb, 1.1) * 0.85, 0.0, 1.0)
        img = color_ramp(dens, pal, alpha_pow=0.84, alpha_gain=1.24)
        img = add_soft_embers(img, rng_const, 18, "#67e8f9", "#ffffff", frame_idx, upward=True, sparkle=True)

    elif kind == "phoenix":
        # aura_22 + aura_86: rich organic turbulent crimson-orange-gold fire + rising embers
        turb = warped_flame_field(NX, NY, phase, seed=289, warp=1.75, flow=2.5, freq=3.0)
        # Slightly wider fiery teardrop envelope with flickering rising tongues
        w_env = 0.68 * (0.62 + 0.50 * np.sin(np.clip(NY, 0, 1) * math.pi * 0.90))
        d_env = np.exp(-((NX / np.maximum(0.2, w_env)) ** 2) * 1.45)
        v_env = smoothstep(-0.04, 0.08, NY) * smoothstep(1.06, 0.30, NY)
        # Outer flare wing boost left & right
        wings = np.exp(-(((np.abs(NX) - 0.52) / 0.24) ** 2 + ((NY - 0.52) / 0.34) ** 2)) * 0.42
        dens = np.clip((d_env * v_env + wings) * (0.45 + 1.05 * turb), 0.0, 1.0)
        img = color_ramp(dens, pal, alpha_pow=0.78, alpha_gain=1.32)
        img = add_soft_embers(img, rng_const, 24, "#fb923c", "#fef08a", frame_idx, upward=True)

    elif kind == "thunder":
        # aura_25 + aura_20: deep violet-obsidian plasma wisps + bold electric cyan/violet lightning
        turb = warped_flame_field(NX, NY, phase, seed=290, warp=1.65, flow=2.0, freq=3.4)
        hs = horseshoe_mask(NX, NY, phase, seed=290, inner_rx=0.25, inner_ry=0.30, outer_rx=0.80, outer_ry=0.68)
        up = updraft_stream_field(NX, NY, phase, seed=290, width=0.58, height=0.95)
        dens = np.clip(hs * turb * 1.25 + up * 0.42, 0.0, 1.0)
        img = color_ramp(dens, pal, alpha_pow=0.80, alpha_gain=1.28)
        img = add_glowing_lightning(img, rng, 5, "#22d3ee", "#ffffff", r_min=40, r_max=98, width_glow=6.0, width_core=1.8, tight=False)
        img = add_glowing_lightning(img, rng, 3, "#c084fc", "#f5d0fe", r_min=48, r_max=94, width_glow=4.5, width_core=1.3)

    elif kind == "dragon":
        # aura_93 + aura_86: blazing neon-emerald Broly spiky Ki burst + glowing lime energy droplets
        burst = radial_burst_field(NX, NY, phase, seed=291, n_spikes=52, inner_r=0.26, outer_r=0.96, sharpness=2.2)
        turb = warped_flame_field(NX, NY, phase, seed=291, warp=1.40, flow=1.9, freq=3.0)
        dens = np.clip(burst * 0.96 + (1 - smoothstep(0.6, 0.95, R_BODY)) * turb * 0.45, 0.0, 1.0)
        img = color_ramp(dens, pal, alpha_pow=0.80, alpha_gain=1.28)
        img = add_soft_embers(img, rng_const, 18, "#86efac", "#f7fee7", frame_idx, upward=True)
        img = add_glowing_lightning(img, rng, 2, "#bef264", "#ffffff", r_min=48, r_max=92, width_glow=4.0, width_core=1.3)

    elif kind == "angel":
        # aura_5 + aura_18: radiant golden-white updraft Ki streams + soft gleaming angelic halo
        up = updraft_stream_field(NX, NY, phase, seed=292, width=0.60, height=0.98)
        turb = warped_flame_field(NX, NY, phase, seed=292, warp=1.15, flow=1.6, freq=2.8)
        hs = horseshoe_mask(NX, NY, phase, seed=292, inner_rx=0.28, inner_ry=0.35, outer_rx=0.76, outer_ry=0.66)
        dens = np.clip(up * 0.85 + hs * turb * 0.72, 0.0, 1.0)
        img = color_ramp(dens, pal, alpha_pow=0.86, alpha_gain=1.20)
        # Soft luminous golden angelic halo glowing smoothly above head
        hl = Image.new("RGBA", img.size, (0, 0, 0, 0))
        hd = ImageDraw.Draw(hl)
        hd.ellipse([86, 28, 154, 46], outline=(253, 224, 71, 225), width=6)
        hl_glow = hl.filter(ImageFilter.GaussianBlur(4.2))
        hd.ellipse([88, 30, 152, 44], outline=(255, 255, 255, 245), width=2)
        img = Image.alpha_composite(img, hl_glow)
        img = Image.alpha_composite(img, hl)
        img = add_soft_embers(img, rng_const, 20, "#fde047", "#ffffff", frame_idx, upward=False, sparkle=True)

    elif kind == "blood":
        # aura_12 + aura_35: dual-layer fierce crimson outer turbulent fire + razor-sharp scarlet spikes
        burst = radial_burst_field(NX, NY, phase, seed=293, n_spikes=60, inner_r=0.22, outer_r=0.90, sharpness=2.6)
        turb = warped_flame_field(NX, NY, phase, seed=293, warp=1.65, flow=2.3, freq=3.2)
        hs = horseshoe_mask(NX, NY, phase, seed=293, inner_rx=0.24, inner_ry=0.30, outer_rx=0.80, outer_ry=0.68)
        dens = np.clip(burst * 0.88 + hs * turb * 1.05, 0.0, 1.0)
        img = color_ramp(dens, pal, alpha_pow=0.78, alpha_gain=1.32)
        img = add_glowing_lightning(img, rng, 3, "#fb7185", "#fff1f2", r_min=44, r_max=92, width_glow=4.5, width_core=1.4)
        img = add_soft_embers(img, rng_const, 18, "#f43f5e", "#ffe4e6", frame_idx, upward=True)

    elif kind == "cosmic":
        # aura_12 + aura_20: dual-polarity UI silver-cyan (left) & Ultra Ego violet-magenta (right) swirling plasma!
        turb_l = warped_flame_field(NX, NY, phase, seed=294, warp=1.55, flow=2.1, freq=3.2)
        turb_r = warped_flame_field(NX + 1.8, NY - 0.6, phase, seed=394, warp=1.55, flow=2.1, freq=3.2)
        hs = horseshoe_mask(NX, NY, phase, seed=294, inner_rx=0.24, inner_ry=0.30, outer_rx=0.82, outer_ry=0.70)
        burst = radial_burst_field(NX, NY, phase, seed=294, n_spikes=48, inner_r=0.22, outer_r=0.88, sharpness=2.3)
        dl = np.clip(hs * turb_l * 1.25 + burst * 0.50, 0.0, 1.0) * smoothstep(0.28, -0.35, NX)
        dr = np.clip(hs * turb_r * 1.25 + burst * 0.50, 0.0, 1.0) * smoothstep(-0.28, 0.35, NX)
        img_l = color_ramp(dl, ["#0c4a6e", "#0284c7", "#38bdf8", "#bae6fd", "#ffffff"], alpha_pow=0.82, alpha_gain=1.25)
        img_r = color_ramp(dr, ["#3b0764", "#9333ea", "#e879f9", "#f5d0fe", "#ffffff"], alpha_pow=0.82, alpha_gain=1.25)
        img = Image.alpha_composite(img_l, img_r)
        img = add_glowing_lightning(img, rng, 3, "#38bdf8", "#ffffff", r_min=44, r_max=92, width_glow=4.5, width_core=1.4)
        img = add_glowing_lightning(img, rng, 3, "#e879f9", "#ffffff", r_min=44, r_max=92, width_glow=4.5, width_core=1.4)
        img = add_soft_embers(img, rng_const, 20, "#f0abfc", "#ffffff", frame_idx, upward=True, sparkle=True)

    return img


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
        np_ = b[pos]; pos += 1
        frames.append([dict(zip(("dx", "dy", "imgId"), struct.unpack_from(">hhB", b, pos + 5 * k))) for k in range(np_)])
        pos += 5 * np_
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
<title>Dragon Boy Original-Style Aura Studio (#285 – #294)</title>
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
    <h1>Dragon Boy Organic Aura Studio <span class="pill">Chuẩn aura_5/7/12/18/22/30/93</span></h1>
    <p>10 bộ hào quang <b>mượt tự nhiên bằng fBm nhiễu xoáy &amp; tia Ki phóng xạ</b> (không viền cứng, không nhựa), ghép trực tiếp với nhân vật &amp; icon HD <code>data/icon/x4/</code>.</p>
  </div>
  <div class="stats-row">
    <div class="stat-chip">Effect: <b>#285–#294</b></div>
    <div class="stat-chip">Render: <b>x4 Fluid (720×744)</b></div>
    <div class="stat-chip">DataEffect: <b>142 B</b></div>
    <div class="stat-chip">Auto-Aura: <b>Full Set 5/5 + CT VIP</b></div>
  </div>
</header>

<div class="layout">
  <aside class="sidebar">
    <div class="sidebar-title"><span>10 Bộ Hào Quang Mượt Chuẩn Gốc</span><span id="frameIndicator">F0/8</span></div>
    <div class="aura-grid" id="auraGrid"></div>
  </aside>
  <main class="stage-col">
    <section class="stage-card">
      <div class="viewport-wrap">
        <div class="viewport-badge">
          <span class="vchip" id="vBadgeId">ID #285</span>
          <span class="vchip" id="vBadgeCostume">CT #1878</span>
          <span class="vchip">142 B · Fluid HD</span>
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
        <canvas id="atlasCanvas" width="360" height="372"></canvas>
        <div style="font-size:11px;color:var(--muted);margin-top:6px;">Atlas 3×3 thật (<code>ImgEffect_<span id="atlasId">285</span>.png</code>, fluid x4)</div>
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
const state = {{ selected: 0, playing: true, fps: 14, arrIdx: 0, layer: 0, bg: 'space', lastTs: 0, acc: 0 }};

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
  document.getElementById('heroTag').textContent = `Effect #${{a.id}} • Badge #${{a.badge_id}} • Organic Fluid (aura_5/7/12/18/22/30/93)`;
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
    ctx.fillStyle = '#080c18'; ctx.fillRect(0, 0, cv.width, cv.height);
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
    preview = Image.new("RGBA", (tw * 5, th * 2), (10, 14, 24, 255))
    studio_records = []
    inline_records = []

    for idx, aura in enumerate(AURAS):
        eff_id = aura["id"]
        sheet4 = Image.new("RGBA", (SHEET_W4, SHEET_H4), (0, 0, 0, 0))
        frames4 = []
        for f in range(N_FRAMES):
            fr = render_organic_aura_frame(aura, f)
            frames4.append(fr)
            sheet4.paste(fr, ((f % COLS) * CELL_W4, (f // COLS) * CELL_H4))

        # Write crisp smooth LANCZOS PNGs to x1..x4 in BOTH data/ and New/data/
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

        # Quantize lightly ONLY for embedded HTML viewers (real PNGs on disk remain full 32-bit RGBA!)
        sheet4_b64 = img_to_b64(sheet4, quantize_colors=128)
        char4_b64 = img_to_b64(char_x4, quantize_colors=128)
        ct_sm_ic = ct_icon.copy(); ct_sm_ic.thumbnail((64, 64), Image.LANCZOS)
        st_sm_ic = set_icon.copy(); st_sm_ic.thumbnail((64, 64), Image.LANCZOS)
        studio_records.append({
            **{k: v for k, v in aura.items() if k != "parts"},
            "sheet_b64": sheet4_b64, "char_b64": char4_b64,
            "ct_icon_b64": img_to_b64(ct_sm_ic), "set_icon_b64": img_to_b64(st_sm_ic),
            "meta": meta,
        })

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

        tx, ty = (idx % 5) * tw, (idx // 5) * th
        tile = Image.new("RGBA", (tw, th), (12, 16, 26, 255))
        td = ImageDraw.Draw(tile)
        td.rounded_rectangle([6, 6, tw - 6, th - 6], radius=12, fill=(14, 20, 34, 255), outline=(62, 82, 118, 255), width=2)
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
        print(f"Organic Aura #{eff_id} OK | x4={len(sheet4_b64)*3/4/1024:.1f}KB | inline_x2={len(sheet2_q)/1024:.1f}KB")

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
