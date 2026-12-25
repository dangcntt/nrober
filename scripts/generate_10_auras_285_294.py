#!/usr/bin/env python3
"""
Generate 10 brand-new NRO Aura Effect sets (IDs 285..294) matching exact
DataGame.java:341-363 (CMD -66) & Service.java:1958-2060 (CMD -128) specs:
  - data/effdata/DataEffect_{285..294}     + New/data/effdata/DataEffect_{285..294}
  - data/effect/x{1..4}/ImgEffect_*.png    + New/data/effect/x{1..4}/ImgEffect_*.png
  - docs/mockups/aura_studio_285_294.html  (live self-contained HTML5 Studio Viewer)
  - scratch preview contact sheet PNG for visual QA

Anime-grade multi-pass luminous plasma rendering (no hard sticker outlines):
  - Soft outer bloom (wide Gaussian blur)
  - Layered feathered flame shells (saturated base -> electric mid -> white-hot rim)
  - Translucent rising ki streaks & soft hollow center so the NRO character pops
  - Bespoke curved VFX per aura (Hakai orbs, SSJ lightning, crystal crown,
    curved phoenix flame wings, dark thunder arcs, emerald twin dragons,
    angelic sacred circle + halo + curved feathers, blood slashes, cosmic orbits)
"""

import base64
import io
import json
import math
import random
import struct
from pathlib import Path
from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
ARTIFACT_SCRATCH = Path(
    r"C:\Users\dangc\.gemini\antigravity\brain\5a7a8e59-a607-4d18-a7a3-e2b71cddfd4e\scratch"
)

# x1 grid: 3x3 cells of 60x62 => 180x186 px (ALL x0,y0,w,h <= 124 < 127, safe signed & unsigned byte!)
COLS, ROWS = 3, 3
N_FRAMES = COLS * ROWS  # 9
CELL_W1, CELL_H1 = 60, 62
SHEET_W1, SHEET_H1 = COLS * CELL_W1, ROWS * CELL_H1  # 180 x 186

# Render natively at x4 for razor-sharp quality, downsample with LANCZOS for x3/x2/x1
CELL_W4, CELL_H4 = CELL_W1 * 4, CELL_H1 * 4  # 240 x 248
SHEET_W4, SHEET_H4 = COLS * CELL_W4, ROWS * CELL_H4  # 720 x 744

# Player anchor inside x1 cell: dx=-30, dy=-56 => feet at (30, 56) in x1, (120, 224) in x4
DX1, DY1 = -30, -56
CX, FOOT_Y = 120, 224
MID_Y = 148
ARR_FRAMES = [f for f in range(N_FRAMES) for _ in (0, 1)]  # 18 entries: 0,0,1,1,...,8,8

AURAS = [
    {
        "id": 285, "badge_id": 41, "code": "UI_SILVER",
        "name": "Hào Quang Bản Năng Vô Cực",
        "tag": "Ultra Instinct",
        "desc": "Vỏ năng lượng bạc – xanh băng bồng bềnh phát sáng, tia điện vi mô và bụi sao thăng hoa.",
        "palette": ["#bae6fd", "#60a5fa", "#1e3a8a", "#ffffff"],
        "options": '[{"param":10,"id":50},{"param":10,"id":77},{"param":103,"id":10},{"param":5,"id":14}]',
        "kind": "ui",
    },
    {
        "id": 286, "badge_id": 42, "code": "UE_HAKAI",
        "name": "Hào Quang Bản Năng Hủy Diệt",
        "tag": "Ultra Ego",
        "desc": "Ngọn lửa tím hoàng gia – hồng ma mị sắc nhọn cùng 4 quả cầu Hủy Diệt quay quanh.",
        "palette": ["#c084fc", "#ec4899", "#581c87", "#fdf4ff"],
        "options": '[{"param":12,"id":50},{"param":8,"id":77},{"param":103,"id":8},{"param":6,"id":14}]',
        "kind": "ue",
    },
    {
        "id": 287, "badge_id": 43, "code": "SSJ_DIVINE",
        "name": "Hào Quang Siêu Xayda Thần Long",
        "tag": "SSJ Divine Gold",
        "desc": "Cột lửa hoàng kim bùng cháy mãnh liệt, tia sét vàng rực và vòng sóng chấn động dưới chân.",
        "palette": ["#facc15", "#f97316", "#b45309", "#fefce8"],
        "options": '[{"param":11,"id":50},{"param":9,"id":77},{"param":103,"id":9},{"param":5,"id":5}]',
        "kind": "gold",
    },
    {
        "id": 288, "badge_id": 44, "code": "FROST_EMP",
        "name": "Hào Quang Thần Kiếm Băng Giá",
        "tag": "Frost Emperor",
        "desc": "Vòng sương giá kết tinh xanh ngọc, mũi tinh thể băng sắc bén và mảnh băng xoay quanh.",
        "palette": ["#67e8f9", "#06b6d4", "#1e40af", "#ecfeff"],
        "options": '[{"param":8,"id":50},{"param":12,"id":77},{"param":103,"id":10},{"param":5,"id":94}]',
        "kind": "frost",
    },
    {
        "id": 289, "badge_id": 45, "code": "PHOENIX_FIRE",
        "name": "Hào Quang Phượng Hoàng Lửa",
        "tag": "Phoenix Crimson",
        "desc": "Đôi cánh lửa đỏ cam – vàng rực vươn cao từ sau lưng, tàn lửa bay lên và vòng nhiệt nóng chảy.",
        "palette": ["#fb923c", "#ef4444", "#7f1d1d", "#fef08a"],
        "options": '[{"param":12,"id":50},{"param":8,"id":77},{"param":103,"id":8},{"param":5,"id":5}]',
        "kind": "phoenix",
    },
    {
        "id": 290, "badge_id": 46, "code": "DARK_THUNDER",
        "name": "Hào Quang Lôi Thần Hắc Ám",
        "tag": "Dark Thunder",
        "desc": "Xoáy hắc ám tím đen tương phản cao với tia lôi thần xanh lơ – tím rạch ngang cơ thể.",
        "palette": ["#22d3ee", "#9333ea", "#1e1b4b", "#f0f9ff"],
        "options": '[{"param":11,"id":50},{"param":8,"id":77},{"param":103,"id":11},{"param":5,"id":14}]',
        "kind": "thunder",
    },
    {
        "id": 291, "badge_id": 47, "code": "EMERALD_DRAGON",
        "name": "Hào Quang Long Hồn Ngọc Lục Bảo",
        "tag": "Emerald Dragon",
        "desc": "Làn sóng khí công ngọc lục bảo xoắn ốc cùng song long năng lượng quấn quanh chiến binh.",
        "palette": ["#34d399", "#059669", "#064e3b", "#ecfdf5"],
        "options": '[{"param":9,"id":50},{"param":11,"id":77},{"param":103,"id":11},{"param":5,"id":95}]',
        "kind": "dragon",
    },
    {
        "id": 292, "badge_id": 48, "code": "ARCHANGEL",
        "name": "Hào Quang Thiên Sứ Thánh Quang",
        "tag": "Archangel Halo",
        "desc": "Ma trận cổ tự vàng quay dưới chân, vòng hào quang thiên sứ trên đầu và lông vũ ánh sáng.",
        "palette": ["#fde047", "#f59e0b", "#ffffff", "#e0f2fe"],
        "options": '[{"param":8,"id":50},{"param":12,"id":77},{"param":103,"id":12},{"param":6,"id":94}]',
        "kind": "angel",
    },
    {
        "id": 293, "badge_id": 49, "code": "BLOOD_DEMON",
        "name": "Hào Quang Huyết Ma Chiến Thần",
        "tag": "Blood Demon",
        "desc": "Huyết khí đỏ thẫm – đen sắc lẹm, vết chém năng lượng đỏ tươi và vòng máu rung động.",
        "palette": ["#fb7185", "#e11d48", "#4c0519", "#ffe4e6"],
        "options": '[{"param":13,"id":50},{"param":7,"id":77},{"param":103,"id":7},{"param":7,"id":5}]',
        "kind": "blood",
    },
    {
        "id": 294, "badge_id": 50, "code": "COSMIC_NEBULA",
        "name": "Hào Quang Tinh Tú Vũ Trụ",
        "tag": "Cosmic Nebula",
        "desc": "Tinh vân đa sắc chàm – xanh lơ – hồng tím – vàng cùng vành đai hành tinh và sao 4 cánh.",
        "palette": ["#38bdf8", "#c084fc", "#f472b6", "#fef08a"],
        "options": '[{"param":10,"id":50},{"param":10,"id":77},{"param":103,"id":10},{"param":6,"id":5}]',
        "kind": "cosmic",
    },
]


def hex_rgb(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16))


def hex_rgba(h, a=255):
    r, g, b = hex_rgb(h)
    return (r, g, b, int(max(0, min(255, a))))


def screen_add(base, layer):
    """Luminous plasma blend: brightens RGB cleanly where layer alpha > 0 without turning muddy."""
    br, bg, bb, ba = base.split()
    lr, lg, lb, la = layer.split()
    # Premultiply layer RGB by its alpha so zero-alpha pixels add nothing
    lr_p = ImageChops.multiply(lr, la)
    lg_p = ImageChops.multiply(lg, la)
    lb_p = ImageChops.multiply(lb, la)
    # Screen-like soft additive blend keeps saturated hues instead of blowing out to flat white
    nr = ImageChops.add(br, lr_p)
    ng = ImageChops.add(bg, lg_p)
    nb = ImageChops.add(bb, lb_p)
    na = ImageChops.lighter(ba, la)
    # Slight smooth alpha boost when adding glow onto transparent pixels
    return Image.merge("RGBA", (nr, ng, nb, na))


def flame_polygon(cx, foot_y, rx, height, phase, spikes=14, jag=0.22, seed=0.0, pinch=0.60, lean=0.0):
    """Seamless periodic Dragon Ball flame silhouette with sharp upward energy licks."""
    pts = []
    steps = 112
    for i in range(steps):
        ang = (i / steps) * 2 * math.pi
        ca, sa = math.cos(ang), math.sin(ang)
        up = (1.0 - sa) * 0.5  # 0 at bottom, 1 at top
        # Combine exact integer frequencies for seamless 0..8 loop
        lick = (
            max(0.0, math.sin(spikes * ang + phase * 2 + seed)) ** 1.6 * 0.72
            + math.sin((spikes // 2 + 3) * ang - phase * 3 + seed * 1.4) * 0.30
            + math.sin(4 * ang + phase + seed * 0.7) * 0.16
        )
        amp = jag * (0.18 + 1.05 * (up ** 1.15))
        width_scale = (1.0 - (1.0 - pinch) * (up ** 1.65)) * (0.94 + 0.12 * math.sin(up * math.pi))
        sway = math.sin(phase + up * 4.2 + seed) * 4.5 * up + lean * up
        x = cx + sway + ca * rx * width_scale * (1.0 + amp * lick)
        y = foot_y - up * height * (1.0 + (0.06 + 0.12 * (up ** 1.7)) * lick)
        x = max(8.0, min(CELL_W4 - 8.0, x))
        y = max(8.0, min(CELL_H4 - 6.0, y))
        pts.append((x, y))
    return pts


def apply_vertical_alpha_fade(img, foot_y, top_y, bottom_alpha=1.0, top_alpha=0.18):
    """Smooth vertical gradient mask so flame bottoms blaze strongly & tips dissolve like real ki."""
    w, h = img.size
    grad = Image.new("L", (1, h), 255)
    for y in range(h):
        if y >= foot_y:
            t = 0.0
        elif y <= top_y:
            t = 1.0
        else:
            t = (foot_y - y) / max(1.0, foot_y - top_y)
        # Keep bright through lower 68%, feather gently in top 32%
        a = bottom_alpha * (1.0 - t * 0.25) if t < 0.68 else bottom_alpha * (0.83 - ((t - 0.68) / 0.32) * (0.83 - top_alpha))
        grad.putpixel((0, y), int(max(0, min(255, a * 255))))
    mask = grad.resize((w, h), Image.NEAREST)
    r, g, b, a = img.split()
    return Image.merge("RGBA", (r, g, b, ImageChops.multiply(a, mask)))


def hollow_center(img, cx, cy, rx, ry, strength=0.62):
    """Smoothly soften alpha inside torso so the warrior stands IN the aura cleanly."""
    mask = Image.new("L", img.size, 255)
    md = ImageDraw.Draw(mask)
    md.ellipse([cx - rx, cy - ry, cx + rx, cy + ry], fill=int(255 * (1.0 - strength)))
    mask = mask.filter(ImageFilter.GaussianBlur(18))
    r, g, b, a = img.split()
    return Image.merge("RGBA", (r, g, b, ImageChops.multiply(a, mask)))


def draw_curved_plume(draw, base, tip, ctrl1, ctrl2, w_base, w_tip, fill):
    """Draw a smooth cubic Bezier tapered feather/flame plume."""
    left, right = [], []
    steps = 18
    for i in range(steps + 1):
        t = i / steps
        mt = 1 - t
        px = mt**3 * base[0] + 3*mt**2*t*ctrl1[0] + 3*mt*t**2*ctrl2[0] + t**3 * tip[0]
        py = mt**3 * base[1] + 3*mt**2*t*ctrl1[1] + 3*mt*t**2*ctrl2[1] + t**3 * tip[1]
        # Tangent
        tx = 3*mt**2*(ctrl1[0]-base[0]) + 6*mt*t*(ctrl2[0]-ctrl1[0]) + 3*t**2*(tip[0]-ctrl2[0])
        ty = 3*mt**2*(ctrl1[1]-base[1]) + 6*mt*t*(ctrl2[1]-ctrl1[1]) + 3*t**2*(tip[1]-ctrl2[1])
        ln = max(1e-3, math.hypot(tx, ty))
        nx, ny = -ty / ln, tx / ln
        w = (w_base * (1 - t) + w_tip * t) * math.sin(min(1.0, t * 1.15) * math.pi * 0.85 + 0.15)
        left.append((px + nx * w, py + ny * w))
        right.append((px - nx * w, py - ny * w))
    draw.polygon(left + list(reversed(right)), fill=fill)


def draw_jagged_bolt(layer, p0, p1, color_core, color_glow, rng, segs=7, amp=13, w_core=2, w_glow=6):
    glow_l = Image.new("RGBA", layer.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow_l)
    core_l = Image.new("RGBA", layer.size, (0, 0, 0, 0))
    cd = ImageDraw.Draw(core_l)
    x0, y0 = p0
    x1, y1 = p1
    dx, dy = x1 - x0, y1 - y0
    dist = max(1.0, math.hypot(dx, dy))
    nx, ny = -dy / dist, dx / dist
    pts = [(x0, y0)]
    for i in range(1, segs):
        t = i / segs
        off = rng.uniform(-amp, amp) * math.sin(t * math.pi)
        pts.append((x0 + dx * t + nx * off, y0 + dy * t + ny * off))
    pts.append((x1, y1))
    gd.line(pts, fill=color_glow, width=w_glow, joint="curve")
    glow_l = glow_l.filter(ImageFilter.GaussianBlur(4.0))
    cd.line(pts, fill=color_core, width=w_core, joint="curve")
    out = screen_add(layer, glow_l)
    return screen_add(out, core_l)


def draw_four_point_star(draw, x, y, r, color, inner_ratio=0.26):
    ri = r * inner_ratio
    pts = [
        (x, y - r), (x + ri, y - ri),
        (x + r, y), (x + ri, y + ri),
        (x, y + r), (x - ri, y + ri),
        (x - r, y), (x - ri, y - ri),
    ]
    draw.polygon(pts, fill=color)


def draw_diamond(draw, x, y, rx, ry, fill, outline=None, angle=0.0):
    ca, sa = math.cos(angle), math.sin(angle)
    raw = [(0, -ry), (rx, 0), (0, ry), (-rx, 0)]
    pts = [(x + px * ca - py * sa, y + px * sa + py * ca) for px, py in raw]
    draw.polygon(pts, fill=fill, outline=outline)


def draw_ground_ring(layer, cx, cy, rx, ry, color, width=5, alpha=210, dash=False, phase=0.0):
    d = ImageDraw.Draw(layer)
    bbox = [cx - rx, cy - ry, cx + rx, cy + ry]
    if not dash:
        d.ellipse(bbox, outline=hex_rgba(color, alpha), width=width)
    else:
        for k in range(12):
            a0 = (k * 30 + math.degrees(phase)) % 360
            d.arc(bbox, start=a0, end=a0 + 16, fill=hex_rgba(color, alpha), width=width)


def render_aura_frame(aura, frame_idx):
    eff_id = aura["id"]
    kind = aura["kind"]
    p0, p1, p2, p3 = aura["palette"]
    phase = 2.0 * math.pi * frame_idx / N_FRAMES
    rng = random.Random(eff_id * 101 + frame_idx * 17)

    canvas = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))

    # --- Pass 1: Wide outer radiant aura bloom (deep saturated color) ---
    outer = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    od = ImageDraw.Draw(outer)
    spikes = {"ui": 11, "ue": 15, "gold": 17, "frost": 13, "phoenix": 13, "thunder": 16, "dragon": 11, "angel": 9, "blood": 17, "cosmic": 11}[kind]
    jag = {"ui": 0.16, "angel": 0.12, "cosmic": 0.15, "dragon": 0.19, "frost": 0.25}.get(kind, 0.26)
    pts_out = flame_polygon(CX, FOOT_Y + 4, 80, 206, phase, spikes=spikes, jag=jag, seed=eff_id * 0.3, pinch=0.58)
    od.polygon(pts_out, fill=hex_rgba(p2, 205))
    pts_mid_glow = flame_polygon(CX, FOOT_Y + 2, 68, 192, phase + 0.55, spikes=spikes, jag=jag * 1.1, seed=eff_id * 0.8, pinch=0.58)
    od.polygon(pts_mid_glow, fill=hex_rgba(p1, 210))
    outer = outer.filter(ImageFilter.GaussianBlur(14))
    outer = apply_vertical_alpha_fade(outer, FOOT_Y, 14, bottom_alpha=1.0, top_alpha=0.30)
    canvas = Image.alpha_composite(canvas, outer)

    # --- Pass 2: Signature curved wings / crystal spires ---
    wings = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    wd = ImageDraw.Draw(wings)

    if kind == "phoenix":
        for side in (-1, 1):
            flap = math.sin(phase) * 9
            # 6 graceful curved blazing feathers forming real phoenix wing arcs!
            for k in range(6):
                t = k / 5.0
                base = (CX + side * 14, MID_Y + 22 - k * 6)
                spread_x = 104 - k * 9
                tip_y = MID_Y - 12 - (1 - t) * 86 + flap * (1.0 - t * 0.45)
                tip = (CX + side * spread_x, max(22, tip_y))
                ctrl1 = (CX + side * (46 - k * 2), MID_Y + 12 - k * 14)
                ctrl2 = (CX + side * (86 - k * 8), tip_y + 22)
                col_outer = p1 if k % 2 == 0 else p0
                draw_curved_plume(wd, base, tip, ctrl1, ctrl2, 14 - k * 1.0, 1.5, hex_rgba(col_outer, 215))
                # Incandescent yellow-white inner feather spine
                tip_in = (CX + side * (spread_x * 0.82), tip_y + 10)
                draw_curved_plume(wd, base, tip_in, ctrl1, ctrl2, 6.5 - k * 0.5, 0.8, hex_rgba(p3, 215))
        wings_glow = wings.filter(ImageFilter.GaussianBlur(7))
        canvas = screen_add(canvas, wings_glow)
        canvas = Image.alpha_composite(canvas, wings)

    elif kind == "angel":
        for side in (-1, 1):
            lift = math.sin(phase) * 7
            for k in range(6):
                t = k / 5.0
                base = (CX + side * 16, MID_Y + 16 - k * 7)
                spread_x = 106 - k * 10
                tip_y = MID_Y - 4 - (1 - t) * 78 + lift * (1.0 - t * 0.4)
                tip = (CX + side * spread_x, max(36, tip_y))
                ctrl1 = (CX + side * (50 - k * 3), MID_Y + 4 - k * 12)
                ctrl2 = (CX + side * (84 - k * 8), tip_y + 18)
                draw_curved_plume(wd, base, tip, ctrl1, ctrl2, 12.5 - k * 0.9, 1.8, hex_rgba(p2, 200))
                draw_curved_plume(wd, base, (CX + side * (spread_x * 0.86), tip_y + 6), ctrl1, ctrl2, 5.5, 0.6, hex_rgba(p0, 195))
        canvas = screen_add(canvas, wings.filter(ImageFilter.GaussianBlur(6)))
        canvas = Image.alpha_composite(canvas, wings)

    elif kind == "frost":
        for i in range(10):
            ang_deg = -170 + i * (160 / 9)
            ang = math.radians(ang_deg)
            pulse = 1.0 + 0.08 * math.sin(phase + i * 1.1)
            r0, r1 = 42, (98 if i % 2 == 0 else 80) * pulse
            bx, by = CX + math.cos(ang) * r0, MID_Y + 12 + math.sin(ang) * r0 * 0.85
            tx, ty = CX + math.cos(ang) * r1, MID_Y + 12 + math.sin(ang) * r1 * 1.08
            nx, ny = -math.sin(ang) * 9, math.cos(ang) * 9
            wd.polygon([(bx + nx, by + ny), (tx, ty), (bx - nx, by - ny)], fill=hex_rgba(p0, 195))
            wd.polygon([(bx + nx * 0.35, by + ny * 0.35), (tx, ty), (bx - nx * 0.35, by - ny * 0.35)], fill=hex_rgba(p3, 215))
        canvas = screen_add(canvas, wings.filter(ImageFilter.GaussianBlur(5)))
        canvas = Image.alpha_composite(canvas, wings)

    # --- Pass 3: Soft translucent layered plasma flames (ZERO hard outlines!) ---
    flame_a = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    fa_d = ImageDraw.Draw(flame_a)
    pts_a = flame_polygon(CX, FOOT_Y, 64, 186, phase, spikes=spikes, jag=jag * 1.08, seed=eff_id * 1.1, pinch=0.56)
    fa_d.polygon(pts_a, fill=hex_rgba(p0, 185))
    flame_a = apply_vertical_alpha_fade(flame_a.filter(ImageFilter.GaussianBlur(5.0)), FOOT_Y, 24, bottom_alpha=0.95, top_alpha=0.14)
    # Rising internal ki ribbons inside the flame shell
    ribbons = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    rd = ImageDraw.Draw(ribbons)
    for k in range(11):
        u = (k / 10.0) - 0.5  # -0.5 .. +0.5
        t_anim = (frame_idx / N_FRAMES + k * 0.17) % 1.0
        bx = CX + u * 106
        by = FOOT_Y - 4 - t_anim * 18
        top_y = max(24, by - (110 + (1 - abs(u) * 1.7) * 76) * (0.85 + 0.15 * math.sin(phase + k)))
        ctrl1 = (bx + u * 18 + math.sin(phase + k) * 9, (by + top_y) * 0.65)
        ctrl2 = (CX + u * 44 - math.sin(phase + k * 1.3) * 10, top_y + 30)
        draw_curved_plume(rd, (bx, by), (CX + u * 30, top_y), ctrl1, ctrl2, 11.0, 0.8, hex_rgba(p3 if k % 2 == 0 else p0, 155))
    ribbons = ribbons.filter(ImageFilter.GaussianBlur(3.2))
    ribbons = apply_vertical_alpha_fade(ribbons, FOOT_Y, 20, bottom_alpha=0.90, top_alpha=0.05)

    # Crisp rim highlight (blurred luminous shell, NOT a flat 1px line!)
    rim = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    rmd = ImageDraw.Draw(rim)
    pts_rim = flame_polygon(CX, FOOT_Y - 1, 56, 174, phase + 0.35, spikes=spikes, jag=jag * 0.92, seed=eff_id * 1.7, pinch=0.60)
    rmd.line(pts_rim + [pts_rim[0]], fill=hex_rgba(p3, 195), width=4)
    rim = apply_vertical_alpha_fade(rim.filter(ImageFilter.GaussianBlur(2.6)), FOOT_Y, 26, bottom_alpha=0.95, top_alpha=0.18)

    body_ki = screen_add(flame_a, ribbons)
    body_ki = screen_add(body_ki, rim)
    # Softly recess center torso so Saiyan silhouette pops cleanly!
    body_ki = hollow_center(body_ki, CX, MID_Y + 6, 30, 52, strength=0.62)
    canvas = screen_add(canvas, body_ki)

    # --- Pass 4: Luminous ground energy ring / sacred circle / halo ---
    ground = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    gd = ImageDraw.Draw(ground)
    pulse_r = math.sin(phase) * 5.0
    draw_ground_ring(ground, CX, FOOT_Y - 6, 86 + pulse_r, 17 + pulse_r * 0.2, p0, width=7, alpha=170)
    draw_ground_ring(ground, CX, FOOT_Y - 6, 68 + pulse_r * 0.5, 13, p3, width=3, alpha=235)
    draw_ground_ring(ground, CX, FOOT_Y - 6, 98 - pulse_r * 0.5, 20, p1, width=3, alpha=190, dash=True, phase=phase)

    if kind == "angel":
        rx, ry = 82, 18
        for tri_off in (0.0, math.pi / 3):
            tri = [
                (CX + math.cos(phase + tri_off + k * 2 * math.pi / 3) * rx,
                 FOOT_Y - 6 + math.sin(phase + tri_off + k * 2 * math.pi / 3) * ry)
                for k in range(3)
            ]
            gd.polygon(tri, outline=hex_rgba(p0, 225))
        # Floating golden halo above head
        gd.ellipse([CX - 34, 28, CX + 34, 46], outline=hex_rgba(p0, 240), width=7)
        gd.ellipse([CX - 30, 30, CX + 30, 44], outline=hex_rgba(p2, 255), width=2)

    if kind == "cosmic":
        for tilt, col, spd in [(0.34, p0, 1.0), (-0.42, p2, -1.0)]:
            pts = []
            for s in range(72):
                a = s / 72 * 2 * math.pi
                ox, oy = math.cos(a) * 94, math.sin(a) * 26
                pts.append((CX + ox * math.cos(tilt) - oy * math.sin(tilt),
                            MID_Y + ox * math.sin(tilt) + oy * math.cos(tilt)))
            gd.line(pts + [pts[0]], fill=hex_rgba(col, 205), width=3)
            pa = phase * spd + (0.6 if tilt > 0 else 2.8)
            ox, oy = math.cos(pa) * 94, math.sin(pa) * 26
            px = CX + ox * math.cos(tilt) - oy * math.sin(tilt)
            py = MID_Y + ox * math.sin(tilt) + oy * math.cos(tilt)
            gd.ellipse([px - 8, py - 8, px + 8, py + 8], fill=hex_rgba(p3, 255))
            gd.ellipse([px - 4, py - 4, px + 4, py + 4], fill=hex_rgba(col, 255))

    canvas = screen_add(canvas, ground.filter(ImageFilter.GaussianBlur(4.5)))
    canvas = Image.alpha_composite(canvas, ground)

    # --- Pass 5: High-impact foreground signature VFX ---
    fx = Image.new("RGBA", (CELL_W4, CELL_H4), (0, 0, 0, 0))
    fd = ImageDraw.Draw(fx)

    if kind == "ui":
        for i in range(22):
            t = (i / 22.0 + frame_idx / N_FRAMES) % 1.0
            sx = CX + math.sin(i * 2.1 + phase) * (26 + 58 * (1 - t * 0.35))
            sy = FOOT_Y - 12 - t * 194
            r = 2.6 + (i % 3) * 1.5
            col = hex_rgba(p3 if i % 2 == 0 else p0, int(255 * math.sin(t * math.pi)))
            draw_four_point_star(fd, sx, sy, r * 1.8, col)
        for k in range(3):
            a0 = phase + k * 2.1
            sp0 = (CX + math.cos(a0) * 56, MID_Y + math.sin(a0) * 52)
            sp1 = (CX + math.cos(a0 + 0.85) * 66, MID_Y - 30 + math.sin(a0) * 42)
            canvas = draw_jagged_bolt(canvas, sp0, sp1, hex_rgba(p3, 255), hex_rgba(p0, 200), rng, segs=6, amp=9, w_core=2, w_glow=6)

    elif kind == "ue":
        # 4 Orbiting glowing Hakai destruction orbs with smooth fading comet tails
        for k in range(4):
            a = phase + k * (math.pi / 2)
            for tr in range(7, 0, -1):
                ta = a - tr * 0.11
                tx = CX + math.cos(ta) * 78
                ty = MID_Y + 4 + math.sin(ta) * 32 + math.sin(ta * 2) * 14
                rr = max(2, 11 - tr * 1.3)
                fd.ellipse([tx - rr, ty - rr, tx + rr, ty + rr], fill=hex_rgba(p1, max(0, 200 - tr * 26)))
            ox = CX + math.cos(a) * 78
            oy = MID_Y + 4 + math.sin(a) * 32 + math.sin(a * 2) * 14
            fd.ellipse([ox - 13, oy - 13, ox + 13, oy + 13], fill=hex_rgba(p1, 235))
            fd.ellipse([ox - 8.5, oy - 8.5, ox + 8.5, oy + 8.5], fill=hex_rgba("#190330", 255), outline=hex_rgba(p3, 255), width=2)
        for i in range(14):
            t = (i / 14.0 + frame_idx / N_FRAMES) % 1.0
            sx = CX + math.cos(i * 1.9 + phase) * 70
            sy = FOOT_Y - 14 - t * 186
            fd.ellipse([sx - 3, sy - 3, sx + 3, sy + 3], fill=hex_rgba(p3, int(240 * math.sin(t * math.pi))))

    elif kind == "gold":
        for k in range(5):
            side = -1 if k % 2 == 0 else 1
            y0 = rng.uniform(44, 118)
            y1 = rng.uniform(164, 218)
            x0 = CX + side * rng.uniform(34, 74)
            x1 = CX + side * rng.uniform(44, 88)
            canvas = draw_jagged_bolt(canvas, (x0, y0), (x1, y1), hex_rgba(p3, 255), hex_rgba(p0, 225), rng, segs=7, amp=13, w_core=2, w_glow=7)
        for i in range(12):
            t = (i / 12.0 + frame_idx / N_FRAMES) % 1.0
            lx = CX + math.sin(i * 3.1 + 0.5) * 66
            ly = FOOT_Y - 10 - t * 190
            fd.line([(lx, ly), (lx, ly - 18)], fill=hex_rgba(p3, int(235 * math.sin(t * math.pi))), width=3)

    elif kind == "frost":
        for k in range(6):
            a = phase + k * (2 * math.pi / 6)
            sx = CX + math.cos(a) * 82
            sy = MID_Y + math.sin(a * 2) * 30 + math.sin(a) * 18
            draw_diamond(fd, sx, sy, 6, 14, fill=hex_rgba(p0, 235), outline=hex_rgba(p3, 255), angle=a * 0.7)
        for i in range(14):
            t = (i / 14.0 + frame_idx / N_FRAMES) % 1.0
            sx = CX + math.sin(i * 2.7 + phase) * 72
            sy = FOOT_Y - 18 - t * 180
            draw_four_point_star(fd, sx, sy, 6.0, hex_rgba(p3, int(245 * math.sin(t * math.pi))))

    elif kind == "phoenix":
        for i in range(24):
            t = (i / 24.0 + frame_idx / N_FRAMES) % 1.0
            sx = CX + math.sin(i * 2.3 + phase) * (32 + 66 * t)
            sy = FOOT_Y - 10 - t * 198
            rr = 2.4 + (i % 3) * 1.4
            fd.ellipse([sx - rr, sy - rr, sx + rr, sy + rr], fill=hex_rgba(p3 if i % 3 == 0 else p0, int(255 * math.sin(t * math.pi))))

    elif kind == "thunder":
        for k in range(6):
            col_c = p3 if k % 2 == 0 else "#f5d0fe"
            col_g = p0 if k % 2 == 0 else p1
            a0 = phase + k * (math.pi / 3)
            p_start = (CX + math.cos(a0) * 84, 42 + (k % 3) * 38)
            p_end = (CX - math.cos(a0) * 64 + rng.uniform(-16, 16), FOOT_Y - rng.uniform(12, 54))
            canvas = draw_jagged_bolt(canvas, p_start, p_end, hex_rgba(col_c, 255), hex_rgba(col_g, 230), rng, segs=8, amp=16, w_core=3, w_glow=8)

    elif kind == "dragon":
        # Twin emerald double-helix dragon-soul ribbons with tapered bodies & fierce dragon heads
        for d_idx in range(2):
            base_off = d_idx * math.pi
            prev = None
            pts_rib = []
            for s in range(34):
                u = s / 33.0
                ang = base_off + phase + u * 2.5 * math.pi
                rad = 80 * (1.0 - 0.16 * u)
                x = CX + math.cos(ang) * rad
                y = FOOT_Y - 16 - u * 168
                pts_rib.append((x, y, u, ang))
            # Outer soft body glow
            for i in range(1, len(pts_rib)):
                x0, y0, u0, _ = pts_rib[i - 1]
                x1, y1, u1, _ = pts_rib[i]
                w = max(2, int((2.5 + u1 * 13) * math.sin(min(1.0, (1 - u1) * 3.0 + 0.15) * math.pi * 0.5)))
                col = hex_rgba(p0 if u1 < 0.72 else p3, int(90 + u1 * 165))
                fd.line([(x0, y0), (x1, y1)], fill=col, width=w, joint="curve")
            # Dragon head diamond-snout facing forward along tangent
            hx, hy, _, hang = pts_rib[-1]
            px0, py0, _, _ = pts_rib[-3]
            ang_h = math.atan2(hy - py0, hx - px0)
            ca, sa = math.cos(ang_h), math.sin(ang_h)
            snout = [
                (hx + ca * 18, hy + sa * 18),
                (hx - sa * 9, hy + ca * 9),
                (hx - ca * 8 - sa * 11, hy - sa * 8 + ca * 11),
                (hx - ca * 4, hy - sa * 4),
                (hx - ca * 8 + sa * 11, hy - sa * 8 - ca * 11),
                (hx + sa * 9, hy - ca * 9),
            ]
            fd.polygon(snout, fill=hex_rgba(p0, 250), outline=hex_rgba(p3, 255))
            # Glowing eyes
            ex = hx + ca * 5 - sa * 3
            ey = hy + sa * 5 + ca * 3
            fd.ellipse([ex - 2.4, ey - 2.4, ex + 2.4, ey + 2.4], fill=hex_rgba("#fef08a", 255))

    elif kind == "angel":
        for i in range(14):
            t = (i / 14.0 + frame_idx / N_FRAMES) % 1.0
            sx = CX + math.sin(i * 1.8 + phase) * 80
            sy = 34 + t * 184
            alpha = int(245 * math.sin(t * math.pi))
            draw_diamond(fd, sx, sy, 3.2, 9.0, fill=hex_rgba(p2, alpha), outline=hex_rgba(p0, alpha), angle=math.sin(phase + i) * 0.6)
            if i % 3 == 0:
                draw_four_point_star(fd, sx, sy - 6, 5.5, hex_rgba(p0, alpha))

    elif kind == "blood":
        for k in range(4):
            a = phase + k * (math.pi / 2)
            sx = CX + math.cos(a) * 66
            sy = MID_Y - 22 + math.sin(a) * 44
            fd.arc([sx - 30, sy - 16, sx + 30, sy + 16], start=math.degrees(a), end=math.degrees(a) + 128, fill=hex_rgba(p1, 240), width=6)
            fd.arc([sx - 28, sy - 14, sx + 28, sy + 14], start=math.degrees(a) + 10, end=math.degrees(a) + 116, fill=hex_rgba(p3, 240), width=2)
        for i in range(16):
            t = (i / 16.0 + frame_idx / N_FRAMES) % 1.0
            sx = CX + math.cos(i * 2.5 + phase) * 64
            sy = FOOT_Y - 12 - t * 182
            fd.ellipse([sx - 3.5, sy - 5, sx + 3.5, sy + 5], fill=hex_rgba(p0, int(240 * math.sin(t * math.pi))))

    elif kind == "cosmic":
        for i in range(18):
            ang = i * 2.399 + phase
            rad = 44 + (i % 4) * 14
            sx = CX + math.cos(ang) * rad
            sy = MID_Y + math.sin(ang) * 72
            r = 4.6 + 3.8 * abs(math.sin(phase + i))
            draw_four_point_star(fd, sx, sy, r, hex_rgba([p0, p1, p2, p3][i % 4], 245))

    canvas = screen_add(canvas, fx.filter(ImageFilter.GaussianBlur(3.4)))
    canvas = Image.alpha_composite(canvas, fx)
    return canvas


def build_data_effect_bytes():
    buf = bytearray()
    buf.append(N_FRAMES)
    for i in range(N_FRAMES):
        col = i % COLS
        row = i // COLS
        x0 = col * CELL_W1  # 0, 60, 120 (all <= 124 < 127!)
        y0 = row * CELL_H1  # 0, 62, 124 (all <= 124 < 127!)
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
        assert x0 + w <= SHEET_W1 and y0 + h <= SHEET_H1
        imgs.append({"id": iid, "x0": x0, "y0": y0, "w": w, "h": h})
    n_fr, = struct.unpack_from(">H", b, pos); pos += 2
    assert n_fr == N_FRAMES
    frames = []
    for _ in range(n_fr):
        np = b[pos]; pos += 1
        parts = []
        for _ in range(np):
            dx, dy, iid = struct.unpack_from(">hhB", b, pos); pos += 5
            parts.append({"dx": dx, "dy": dy, "imgId": iid})
        frames.append(parts)
    arr_len, = struct.unpack_from(">H", b, pos); pos += 2
    arr = list(struct.unpack_from(f">{arr_len}H", b, pos)); pos += arr_len * 2
    tail = b[pos:]
    assert tail == b"\x00\x00"
    return {"n_img": n_img, "imgs": imgs, "frames": frames, "arr": arr, "size": len(b), "hex": b.hex()}


def draw_warrior_silhouette(draw, cx, foot_y, scale=1.0):
    s = scale
    draw.polygon([(cx - 14*s, foot_y), (cx - 4*s, foot_y), (cx - 6*s, foot_y - 16*s), (cx - 15*s, foot_y - 14*s)], fill=(26, 38, 68, 255))
    draw.polygon([(cx + 4*s, foot_y), (cx + 14*s, foot_y), (cx + 15*s, foot_y - 14*s), (cx + 6*s, foot_y - 16*s)], fill=(26, 38, 68, 255))
    draw.polygon([(cx - 16*s, foot_y - 14*s), (cx - 3*s, foot_y - 14*s), (cx, foot_y - 42*s), (cx - 14*s, foot_y - 46*s)], fill=(234, 108, 28, 255))
    draw.polygon([(cx + 3*s, foot_y - 14*s), (cx + 16*s, foot_y - 14*s), (cx + 14*s, foot_y - 46*s), (cx, foot_y - 42*s)], fill=(220, 96, 22, 255))
    draw.rectangle([cx - 14*s, foot_y - 52*s, cx + 14*s, foot_y - 45*s], fill=(32, 68, 168, 255))
    draw.polygon([(cx - 16*s, foot_y - 52*s), (cx + 16*s, foot_y - 52*s), (cx + 21*s, foot_y - 84*s), (cx - 21*s, foot_y - 84*s)], fill=(238, 114, 30, 255))
    draw.polygon([(cx - 8*s, foot_y - 84*s), (cx + 8*s, foot_y - 84*s), (cx, foot_y - 68*s)], fill=(32, 68, 168, 255))
    draw.polygon([(cx - 21*s, foot_y - 84*s), (cx - 30*s, foot_y - 58*s), (cx - 21*s, foot_y - 54*s), (cx - 14*s, foot_y - 72*s)], fill=(246, 198, 158, 255))
    draw.polygon([(cx + 21*s, foot_y - 84*s), (cx + 30*s, foot_y - 58*s), (cx + 21*s, foot_y - 54*s), (cx + 14*s, foot_y - 72*s)], fill=(246, 198, 158, 255))
    draw.rectangle([cx - 30*s, foot_y - 62*s, cx - 21*s, foot_y - 56*s], fill=(32, 68, 168, 255))
    draw.rectangle([cx + 21*s, foot_y - 62*s, cx + 30*s, foot_y - 56*s], fill=(32, 68, 168, 255))
    draw.ellipse([cx - 14*s, foot_y - 114*s, cx + 14*s, foot_y - 84*s], fill=(246, 198, 158, 255))
    draw.rectangle([cx - 8*s, foot_y - 101*s, cx - 3*s, foot_y - 98*s], fill=(20, 20, 30, 255))
    draw.rectangle([cx + 3*s, foot_y - 101*s, cx + 8*s, foot_y - 98*s], fill=(20, 20, 30, 255))
    hair = [
        (cx - 15*s, foot_y - 106*s), (cx - 28*s, foot_y - 114*s),
        (cx - 16*s, foot_y - 118*s), (cx - 22*s, foot_y - 134*s),
        (cx - 6*s, foot_y - 122*s), (cx, foot_y - 144*s),
        (cx + 8*s, foot_y - 122*s), (cx + 22*s, foot_y - 133*s),
        (cx + 16*s, foot_y - 118*s), (cx + 29*s, foot_y - 112*s),
        (cx + 14*s, foot_y - 104*s),
    ]
    draw.polygon(hair, fill=(22, 24, 34, 255))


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
<title>NRO Aura Studio — 10 Bộ Hào Quang Mới (#285 – #294)</title>
<style>
  :root {{
    --bg: #070a12;
    --panel: #0e1424;
    --panel2: #141c31;
    --border: rgba(148, 163, 184, 0.16);
    --text: #eef2ff;
    --muted: #94a3b8;
    --accent: #38bdf8;
    --gold: #fbbf24;
    --radius: 14px;
  }}
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  body {{
    font-family: 'Segoe UI', system-ui, -apple-system, sans-serif;
    background: radial-gradient(circle at 18% 12%, #131e3a 0%, #070a12 52%, #05070d 100%);
    color: var(--text); min-height: 100vh; padding: 16px;
  }}
  header {{
    max-width: 1440px; margin: 0 auto 14px;
    display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px;
    background: linear-gradient(135deg, rgba(20,28,49,0.92), rgba(11,16,30,0.92));
    border: 1px solid var(--border); border-radius: var(--radius); padding: 14px 20px;
    box-shadow: 0 10px 30px rgba(0,0,0,0.45);
  }}
  header h1 {{ font-size: 20px; font-weight: 800; letter-spacing: 0.2px; display: flex; align-items: center; gap: 10px; }}
  header h1 .pill {{
    font-size: 11px; font-weight: 700; padding: 3px 9px; border-radius: 999px;
    background: linear-gradient(90deg, #0284c7, #6366f1); color: #fff; text-transform: uppercase;
  }}
  header p {{ font-size: 12.5px; color: var(--muted); margin-top: 3px; }}
  .stats-row {{ display: flex; gap: 8px; flex-wrap: wrap; }}
  .stat-chip {{
    font-size: 11.5px; padding: 6px 10px; border-radius: 8px;
    background: rgba(255,255,255,0.04); border: 1px solid var(--border); color: #cbd5e1;
  }}
  .stat-chip b {{ color: var(--gold); }}
  .layout {{
    max-width: 1440px; margin: 0 auto;
    display: grid; grid-template-columns: 380px 1fr; gap: 14px;
  }}
  @media (max-width: 1020px) {{ .layout {{ grid-template-columns: 1fr; }} }}
  .sidebar {{
    background: var(--panel); border: 1px solid var(--border); border-radius: var(--radius);
    padding: 12px; display: flex; flex-direction: column; gap: 10px;
    max-height: calc(100vh - 110px); overflow-y: auto;
  }}
  .sidebar-title {{ font-size: 12px; font-weight: 700; color: var(--muted); text-transform: uppercase; letter-spacing: 0.8px; padding: 0 4px; display: flex; justify-content: space-between; }}
  .aura-grid {{ display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }}
  .aura-card {{
    background: var(--panel2); border: 1px solid var(--border); border-radius: 12px;
    padding: 8px; cursor: pointer; transition: 0.16s ease;
  }}
  .aura-card:hover {{ border-color: rgba(56,189,248,0.55); transform: translateY(-1px); }}
  .aura-card.active {{
    border-color: var(--accent);
    box-shadow: 0 0 0 1px var(--accent), 0 8px 24px rgba(56,189,248,0.22);
    background: linear-gradient(180deg, #172342, #10192f);
  }}
  .aura-card canvas {{
    width: 100%; height: 112px; display: block; border-radius: 8px;
    background: radial-gradient(circle at 50% 65%, #19223a 0%, #090d18 100%);
  }}
  .card-meta {{ margin-top: 6px; }}
  .card-top {{ display: flex; justify-content: space-between; align-items: center; font-size: 10.5px; color: var(--muted); }}
  .card-id {{ font-weight: 800; color: var(--gold); }}
  .card-name {{ font-size: 11.5px; font-weight: 700; color: #f1f5f9; margin-top: 2px; line-height: 1.25; }}
  .swatches {{ display: flex; gap: 3px; margin-top: 4px; }}
  .sw {{ width: 12px; height: 5px; border-radius: 3px; }}
  .stage-col {{ display: flex; flex-direction: column; gap: 14px; }}
  .stage-card {{
    background: var(--panel); border: 1px solid var(--border); border-radius: var(--radius);
    padding: 16px; display: grid; grid-template-columns: 1fr 290px; gap: 16px;
  }}
  @media (max-width: 1200px) {{ .stage-card {{ grid-template-columns: 1fr; }} }}
  .viewport-wrap {{
    position: relative; border-radius: 12px; overflow: hidden;
    border: 1px solid var(--border); background: #060910;
    display: flex; align-items: center; justify-content: center; min-height: 440px;
  }}
  .viewport-badge {{ position: absolute; top: 10px; left: 10px; display: flex; gap: 6px; z-index: 2; }}
  .vchip {{
    font-size: 11px; padding: 4px 8px; border-radius: 6px;
    background: rgba(6,9,18,0.78); border: 1px solid rgba(255,255,255,0.14); backdrop-filter: blur(6px);
  }}
  #mainCanvas {{ width: 100%; height: 440px; display: block; }}
  .controls {{ display: flex; flex-direction: column; gap: 11px; }}
  .hero-name {{ font-size: 18px; font-weight: 800; color: #fff; line-height: 1.25; }}
  .hero-tag {{ font-size: 12px; color: var(--accent); font-weight: 700; margin-top: 2px; }}
  .hero-desc {{ font-size: 12.5px; color: #cbd5e1; line-height: 1.45; }}
  .ctrl-group {{ background: var(--panel2); border: 1px solid var(--border); border-radius: 10px; padding: 10px; }}
  .ctrl-label {{ font-size: 11px; font-weight: 700; color: var(--muted); text-transform: uppercase; letter-spacing: 0.6px; margin-bottom: 6px; display: flex; justify-content: space-between; }}
  .btn-row {{ display: flex; flex-wrap: wrap; gap: 5px; }}
  button.ctrl-btn {{
    flex: 1; min-width: 50px; padding: 6px 8px; border-radius: 7px; border: 1px solid var(--border);
    background: rgba(255,255,255,0.04); color: #e2e8f0; font-size: 11.5px; font-weight: 600;
    cursor: pointer; transition: 0.14s;
  }}
  button.ctrl-btn:hover {{ background: rgba(56,189,248,0.14); }}
  button.ctrl-btn.active {{ background: #0284c7; border-color: #38bdf8; color: #fff; }}
  input[type=range] {{ width: 100%; accent-color: #38bdf8; cursor: pointer; }}
  .toggle-line {{ display: flex; align-items: center; gap: 8px; font-size: 12px; color: #cbd5e1; margin-top: 5px; cursor: pointer; }}
  .toggle-line input {{ accent-color: #38bdf8; }}
  .inspector {{
    background: var(--panel); border: 1px solid var(--border); border-radius: var(--radius);
    padding: 14px 16px; display: grid; grid-template-columns: 280px 1fr; gap: 16px;
  }}
  @media (max-width: 960px) {{ .inspector {{ grid-template-columns: 1fr; }} }}
  .atlas-box {{ background: #060910; border: 1px solid var(--border); border-radius: 10px; padding: 8px; text-align: center; }}
  .atlas-box canvas {{ width: 100%; height: auto; border-radius: 6px; background: repeating-conic-gradient(#121826 0% 25%, #0c101b 0% 50%) 50% / 14px 14px; }}
  .atlas-cap {{ font-size: 11px; color: var(--muted); margin-top: 6px; }}
  .code-panel {{ display: flex; flex-direction: column; gap: 8px; }}
  .code-box {{
    background: #060910; border: 1px solid var(--border); border-radius: 9px; padding: 9px 11px;
    font-family: Consolas, ui-monospace, monospace; font-size: 11.5px; color: #bae6fd;
    word-break: break-all; line-height: 1.45;
  }}
  .code-head {{ display: flex; justify-content: space-between; align-items: center; font-size: 11px; font-weight: 700; color: var(--muted); margin-bottom: 4px; }}
  .copy-btn {{
    font-size: 10.5px; padding: 3px 8px; border-radius: 5px; border: 1px solid var(--border);
    background: rgba(56,189,248,0.14); color: #7dd3fc; cursor: pointer; font-weight: 700;
  }}
  .copy-btn:hover {{ background: rgba(56,189,248,0.28); }}
  .toast {{
    position: fixed; right: 20px; bottom: 20px; padding: 9px 14px; border-radius: 8px;
    background: #059669; color: #fff; font-size: 12.5px; font-weight: 700;
    opacity: 0; transform: translateY(10px); transition: 0.2s; pointer-events: none; z-index: 99;
  }}
  .toast.show {{ opacity: 1; transform: translateY(0); }}
</style>
</head>
<body>
<header>
  <div>
    <h1>NRO Aura Studio <span class="pill">Live DataEffect Renderer</span></h1>
    <p>10 bộ hào quang mới (<b>#285 – #294</b>) render trực tiếp từ đúng byte nhị phân <code>DataEffect_&lt;id&gt;</code> &amp; sprite sheet <code>ImgEffect_&lt;id&gt;.png</code> (x1–x4) theo chuẩn <code>DataGame.java</code> (CMD -66 / CMD -128).</p>
  </div>
  <div class="stats-row">
    <div class="stat-chip">Effect ID: <b>285–294</b></div>
    <div class="stat-chip">Badge ID: <b>41–50</b></div>
    <div class="stat-chip">Grid: <b>3×3 (9 frames)</b></div>
    <div class="stat-chip">Sheet x1: <b>180×186 px</b> (&le;127 byte-safe)</div>
    <div class="stat-chip">DataEffect: <b>142 B</b> (tail <code>00 00</code>)</div>
  </div>
</header>

<div class="layout">
  <aside class="sidebar">
    <div class="sidebar-title"><span>Danh sách 10 Hào Quang</span><span id="frameIndicator">Frame 0/8</span></div>
    <div class="aura-grid" id="auraGrid"></div>
  </aside>

  <main class="stage-col">
    <section class="stage-card">
      <div class="viewport-wrap">
        <div class="viewport-badge">
          <span class="vchip" id="vBadgeId">ID #285</span>
          <span class="vchip" id="vBadgeZoom">Zoom x4 (720×744)</span>
          <span class="vchip" id="vBadgeSize">DataEffect: 142 B</span>
        </div>
        <canvas id="mainCanvas" width="760" height="440"></canvas>
      </div>

      <div class="controls">
        <div>
          <div class="hero-name" id="heroName"></div>
          <div class="hero-tag" id="heroTag"></div>
          <p class="hero-desc" id="heroDesc" style="margin-top:4px;"></p>
        </div>

        <div class="ctrl-group">
          <div class="ctrl-label"><span>Playback</span><span id="fpsLabel">18 FPS</span></div>
          <div class="btn-row" style="margin-bottom:8px;">
            <button class="ctrl-btn active" id="playBtn">⏸ Tạm dừng</button>
            <button class="ctrl-btn" id="prevBtn">◀ Frame</button>
            <button class="ctrl-btn" id="nextBtn">Frame ▶</button>
          </div>
          <input type="range" id="fpsRange" min="4" max="30" value="18" />
          <div class="ctrl-label" style="margin-top:8px;"><span>Frame Scrubber (arrFrame)</span><span id="scrubLabel">idx 0 → frame 0</span></div>
          <input type="range" id="scrubRange" min="0" max="17" value="0" />
        </div>

        <div class="ctrl-group">
          <div class="ctrl-label"><span>Mô phỏng độ phân giải</span></div>
          <div class="btn-row" id="zoomBtns">
            <button class="ctrl-btn" data-z="1">x1</button>
            <button class="ctrl-btn" data-z="2">x2</button>
            <button class="ctrl-btn" data-z="3">x3</button>
            <button class="ctrl-btn active" data-z="4">x4</button>
          </div>
        </div>

        <div class="ctrl-group">
          <div class="ctrl-label"><span>Layer (CMD -128)</span></div>
          <div class="btn-row" id="layerBtns">
            <button class="ctrl-btn active" data-l="0">0: Sau nhân vật</button>
            <button class="ctrl-btn" data-l="1">1: Trước nhân vật</button>
          </div>
        </div>

        <div class="ctrl-group">
          <div class="ctrl-label"><span>Nền bản đồ</span></div>
          <div class="btn-row" id="bgBtns">
            <button class="ctrl-btn active" data-bg="space">Vũ Trụ</button>
            <button class="ctrl-btn" data-bg="kame">Đảo Kame</button>
            <button class="ctrl-btn" data-bg="arena">Võ Đài</button>
            <button class="ctrl-btn" data-bg="aru">Làng Aru</button>
            <button class="ctrl-btn" data-bg="grid">Caro</button>
          </div>
          <label class="toggle-line"><input type="checkbox" id="chkChar" checked /> Hiện nhân vật mẫu (Saiyan)</label>
          <label class="toggle-line"><input type="checkbox" id="chkAnchor" /> Hiện tâm chân (cx, cy) &amp; khung dx/dy</label>
        </div>
      </div>
    </section>

    <section class="inspector">
      <div class="atlas-box">
        <canvas id="atlasCanvas" width="360" height="372"></canvas>
        <div class="atlas-cap">Sprite Sheet 3×3 (<code>ImgEffect_<span id="atlasId">285</span>.png</code>) — viền vàng = cell đang phát</div>
      </div>
      <div class="code-panel">
        <div class="code-box">
          <div class="code-head"><span>Lệnh test trong game (FeatureTestCommands.java)</span><button class="copy-btn" data-copy="cmd">Copy lệnh</button></div>
          <div id="cmdText">aura 285 0</div>
        </div>
        <div class="code-box">
          <div class="code-head"><span>SQL data_badges (Badge #<span id="sqlBadgeId">41</span>)</span><button class="copy-btn" data-copy="sql">Copy SQL</button></div>
          <div id="sqlText"></div>
        </div>
        <div class="code-box">
          <div class="code-head"><span>Binary Hex Dump — DataEffect_<span id="hexId">285</span> (<span id="hexBytes">142</span> bytes, tail=0000)</span><button class="copy-btn" data-copy="hex">Copy Hex</button></div>
          <div id="hexText" style="color:#a7f3d0;"></div>
        </div>
      </div>
    </section>
  </main>
</div>

<div class="toast" id="toast">Đã copy!</div>

<script>
const AURAS = {data_json};

const state = {{
  selected: 0, playing: true, fps: 18, arrIdx: 0, zoom: 4, layer: 0,
  bg: 'space', showChar: true, showAnchor: false, lastTs: 0, acc: 0
}};

const images = AURAS.map(a => {{
  const img = new Image();
  img.src = 'data:image/png;base64,' + a.sheet_b64;
  return img;
}});

const cardCanvases = [];
const auraGrid = document.getElementById('auraGrid');
AURAS.forEach((a, idx) => {{
  const card = document.createElement('div');
  card.className = 'aura-card' + (idx === 0 ? ' active' : '');
  card.innerHTML = `
    <canvas width="170" height="112"></canvas>
    <div class="card-meta">
      <div class="card-top"><span class="card-id">#${{a.id}}</span><span>Badge #${{a.badge_id}}</span></div>
      <div class="card-name">${{a.name.replace('Hào Quang ', '')}}</div>
      <div class="swatches">${{a.palette.map(c => `<span class="sw" style="background:${{c}}"></span>`).join('')}}</div>
    </div>`;
  card.onclick = () => selectAura(idx);
  auraGrid.appendChild(card);
  cardCanvases.push(card.querySelector('canvas'));
}});

function showToast(msg) {{
  const t = document.getElementById('toast');
  t.textContent = msg; t.classList.add('show');
  setTimeout(() => t.classList.remove('show'), 1400);
}}

function selectAura(idx) {{
  state.selected = idx;
  document.querySelectorAll('.aura-card').forEach((el, i) => el.classList.toggle('active', i === idx));
  const a = AURAS[idx];
  document.getElementById('heroName').textContent = a.name;
  document.getElementById('heroTag').textContent = `${{a.tag}} • Effect #${{a.id}} • Badge #${{a.badge_id}}`;
  document.getElementById('heroDesc').textContent = a.desc;
  document.getElementById('vBadgeId').textContent = `ID #${{a.id}}`;
  document.getElementById('vBadgeSize').textContent = `DataEffect: ${{a.meta.size}} B`;
  document.getElementById('atlasId').textContent = a.id;
  document.getElementById('sqlBadgeId').textContent = a.badge_id;
  document.getElementById('hexId').textContent = a.id;
  document.getElementById('hexBytes').textContent = a.meta.size;
  document.getElementById('cmdText').textContent = `aura ${{a.id}} ${{state.layer}}`;
  document.getElementById('sqlText').textContent =
    `INSERT INTO data_badges (id, idEffect, idItem, NAME, Options) VALUES (${{a.badge_id}}, ${{a.id}}, 0, '${{a.name}}', '${{a.options}}');`;
  document.getElementById('hexText').textContent = a.meta.hex.match(/.{{1,2}}/g).join(' ');
}}

function drawBackground(ctx, w, h, kind) {{
  if (kind === 'grid') {{
    const s = 18;
    for (let y = 0; y < h; y += s) for (let x = 0; x < w; x += s) {{
      ctx.fillStyle = ((x / s + y / s) % 2 === 0) ? '#141a29' : '#0d121d';
      ctx.fillRect(x, y, s, s);
    }}
    return;
  }}
  const g = ctx.createLinearGradient(0, 0, 0, h);
  if (kind === 'kame') {{
    g.addColorStop(0, '#0ea5e9'); g.addColorStop(0.54, '#38bdf8');
    g.addColorStop(0.56, '#0284c7'); g.addColorStop(0.76, '#0369a1');
    g.addColorStop(0.77, '#f5d08a'); g.addColorStop(1, '#d99b43');
  }} else if (kind === 'space') {{
    g.addColorStop(0, '#030611'); g.addColorStop(0.65, '#0b1026'); g.addColorStop(1, '#1e1b4b');
  }} else if (kind === 'arena') {{
    g.addColorStop(0, '#1e3a8a'); g.addColorStop(0.58, '#60a5fa');
    g.addColorStop(0.60, '#cbd5e1'); g.addColorStop(1, '#64748b');
  }} else {{
    g.addColorStop(0, '#1d4ed8'); g.addColorStop(0.55, '#7dd3fc');
    g.addColorStop(0.57, '#22c55e'); g.addColorStop(1, '#15803d');
  }}
  ctx.fillStyle = g; ctx.fillRect(0, 0, w, h);
  if (kind === 'space') {{
    ctx.fillStyle = 'rgba(255,255,255,0.75)';
    for (let i = 0; i < 42; i++) ctx.fillRect((i * 197) % w, (i * 89) % (h * 0.72), (i % 3 === 0 ? 2 : 1), (i % 3 === 0 ? 2 : 1));
  }}
  if (kind === 'arena') {{
    ctx.strokeStyle = 'rgba(255,255,255,0.22)'; ctx.lineWidth = 2;
    for (let i = 1; i < 8; i++) {{ ctx.beginPath(); ctx.moveTo(0, h * 0.6 + i * 24); ctx.lineTo(w, h * 0.6 + i * 24); ctx.stroke(); }}
  }}
  ctx.fillStyle = 'rgba(0,0,0,0.34)';
  ctx.beginPath(); ctx.ellipse(w / 2, h * 0.80, 74, 14, 0, 0, Math.PI * 2); ctx.fill();
}}

function drawSaiyan(ctx, cx, footY, s) {{
  ctx.save();
  ctx.fillStyle = '#1b2644';
  ctx.fillRect(cx - 16*s, footY - 15*s, 11*s, 15*s);
  ctx.fillRect(cx + 5*s, footY - 15*s, 11*s, 15*s);
  ctx.fillStyle = '#e11d48';
  ctx.fillRect(cx - 16*s, footY - 5*s, 11*s, 3*s);
  ctx.fillRect(cx + 5*s, footY - 5*s, 11*s, 3*s);
  ctx.fillStyle = '#ea6c1c';
  ctx.beginPath();
  ctx.moveTo(cx - 17*s, footY - 15*s); ctx.lineTo(cx - 3*s, footY - 15*s);
  ctx.lineTo(cx, footY - 44*s); ctx.lineTo(cx + 3*s, footY - 15*s);
  ctx.lineTo(cx + 17*s, footY - 15*s); ctx.lineTo(cx + 15*s, footY - 48*s);
  ctx.lineTo(cx - 15*s, footY - 48*s); ctx.closePath(); ctx.fill();
  ctx.fillStyle = '#1d4ed8'; ctx.fillRect(cx - 15*s, footY - 54*s, 30*s, 7*s);
  ctx.fillStyle = '#f97316';
  ctx.beginPath();
  ctx.moveTo(cx - 16*s, footY - 54*s); ctx.lineTo(cx + 16*s, footY - 54*s);
  ctx.lineTo(cx + 22*s, footY - 86*s); ctx.lineTo(cx - 22*s, footY - 86*s);
  ctx.closePath(); ctx.fill();
  ctx.fillStyle = '#1d4ed8';
  ctx.beginPath(); ctx.moveTo(cx - 9*s, footY - 86*s); ctx.lineTo(cx + 9*s, footY - 86*s); ctx.lineTo(cx, footY - 68*s); ctx.closePath(); ctx.fill();
  ctx.fillStyle = '#f6c69e';
  ctx.fillRect(cx - 28*s, footY - 82*s, 9*s, 26*s);
  ctx.fillRect(cx + 19*s, footY - 82*s, 9*s, 26*s);
  ctx.fillStyle = '#1d4ed8';
  ctx.fillRect(cx - 28*s, footY - 64*s, 9*s, 6*s);
  ctx.fillRect(cx + 19*s, footY - 64*s, 9*s, 6*s);
  ctx.fillStyle = '#f6c69e';
  ctx.beginPath(); ctx.arc(cx, footY - 101*s, 14*s, 0, Math.PI * 2); ctx.fill();
  ctx.fillStyle = '#111827';
  ctx.fillRect(cx - 8*s, footY - 103*s, 5*s, 3*s);
  ctx.fillRect(cx + 3*s, footY - 103*s, 5*s, 3*s);
  ctx.fillStyle = '#141724';
  ctx.beginPath();
  ctx.moveTo(cx - 15*s, footY - 106*s); ctx.lineTo(cx - 29*s, footY - 114*s);
  ctx.lineTo(cx - 16*s, footY - 118*s); ctx.lineTo(cx - 23*s, footY - 135*s);
  ctx.lineTo(cx - 6*s, footY - 122*s); ctx.lineTo(cx, footY - 145*s);
  ctx.lineTo(cx + 7*s, footY - 122*s); ctx.lineTo(cx + 23*s, footY - 134*s);
  ctx.lineTo(cx + 16*s, footY - 118*s); ctx.lineTo(cx + 30*s, footY - 112*s);
  ctx.lineTo(cx + 14*s, footY - 104*s); ctx.closePath(); ctx.fill();
  ctx.restore();
}}

function drawAuraFromDataEffect(ctx, img, meta, frameIdx, cx, footY, scale) {{
  if (!img.complete) return;
  for (const pt of meta.frames[frameIdx]) {{
    const sp = meta.imgs[pt.imgId];
    ctx.drawImage(img, sp.x0 * 4, sp.y0 * 4, sp.w * 4, sp.h * 4,
      cx + pt.dx * scale, footY + pt.dy * scale, sp.w * scale, sp.h * scale);
  }}
}}

function renderAll() {{
  const a = AURAS[state.selected];
  const frameIdx = a.meta.arr[state.arrIdx];
  AURAS.forEach((au, i) => {{
    const cv = cardCanvases[i], ctx = cv.getContext('2d');
    const bg = ctx.createRadialGradient(cv.width/2, cv.height*0.65, 6, cv.width/2, cv.height*0.55, 86);
    bg.addColorStop(0, '#1e2948'); bg.addColorStop(1, '#080c16');
    ctx.fillStyle = bg; ctx.fillRect(0, 0, cv.width, cv.height);
    drawAuraFromDataEffect(ctx, images[i], au.meta, au.meta.arr[state.arrIdx], cv.width/2, cv.height*0.90, 1.54);
    drawSaiyan(ctx, cv.width/2, cv.height*0.90, 0.56);
  }});
  const mc = document.getElementById('mainCanvas'), mctx = mc.getContext('2d');
  drawBackground(mctx, mc.width, mc.height, state.bg);
  const cx = mc.width / 2, footY = mc.height * 0.81, renderScale = 5.4;
  const img = images[state.selected];
  mctx.imageSmoothingEnabled = state.zoom !== 1;
  if (state.layer === 0) {{
    drawAuraFromDataEffect(mctx, img, a.meta, frameIdx, cx, footY, renderScale);
    if (state.showChar) drawSaiyan(mctx, cx, footY, 1.85);
  }} else {{
    if (state.showChar) drawSaiyan(mctx, cx, footY, 1.85);
    drawAuraFromDataEffect(mctx, img, a.meta, frameIdx, cx, footY, renderScale);
  }}
  if (state.showAnchor) {{
    const pt = a.meta.frames[frameIdx][0], sp = a.meta.imgs[pt.imgId];
    mctx.strokeStyle = '#38bdf8'; mctx.setLineDash([6,4]); mctx.lineWidth = 1.5;
    mctx.strokeRect(cx + pt.dx * renderScale, footY + pt.dy * renderScale, sp.w * renderScale, sp.h * renderScale);
    mctx.setLineDash([]);
    mctx.strokeStyle = '#ef4444'; mctx.lineWidth = 2;
    mctx.beginPath(); mctx.moveTo(cx - 12, footY); mctx.lineTo(cx + 12, footY);
    mctx.moveTo(cx, footY - 12); mctx.lineTo(cx, footY + 12); mctx.stroke();
    mctx.fillStyle = '#fecaca'; mctx.font = 'bold 12px monospace';
    mctx.fillText(`anchor(0,0) | dx=${{pt.dx}}, dy=${{pt.dy}} | cell=${{sp.w}}x${{sp.h}}`, cx + 16, footY + 16);
  }}
  const ac = document.getElementById('atlasCanvas'), actx = ac.getContext('2d');
  actx.clearRect(0, 0, ac.width, ac.height);
  if (img.complete) actx.drawImage(img, 0, 0, ac.width, ac.height);
  for (let i = 0; i < 9; i++) {{
    const sp = a.meta.imgs[i];
    const x = sp.x0 * 2, y = sp.y0 * 2, w = sp.w * 2, h = sp.h * 2;
    actx.strokeStyle = i === frameIdx ? '#fbbf24' : 'rgba(255,255,255,0.18)';
    actx.lineWidth = i === frameIdx ? 3 : 1;
    actx.strokeRect(x + (i===frameIdx?1.5:0), y + (i===frameIdx?1.5:0), w - (i===frameIdx?3:0), h - (i===frameIdx?3:0));
    actx.fillStyle = i === frameIdx ? '#fbbf24' : 'rgba(255,255,255,0.65)';
    actx.font = 'bold 11px monospace'; actx.fillText('F' + i, x + 5, y + 14);
  }}
  document.getElementById('frameIndicator').textContent = `Frame ${{frameIdx}}/8`;
  document.getElementById('scrubLabel').textContent = `idx ${{state.arrIdx}} → frame ${{frameIdx}}`;
  document.getElementById('scrubRange').value = state.arrIdx;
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

document.getElementById('playBtn').onclick = (e) => {{
  state.playing = !state.playing;
  e.target.textContent = state.playing ? '⏸ Tạm dừng' : '▶ Phát';
  e.target.classList.toggle('active', state.playing);
}};
document.getElementById('prevBtn').onclick = () => {{ state.playing = false; document.getElementById('playBtn').textContent = '▶ Phát'; state.arrIdx = (state.arrIdx + 17) % 18; }};
document.getElementById('nextBtn').onclick = () => {{ state.playing = false; document.getElementById('playBtn').textContent = '▶ Phát'; state.arrIdx = (state.arrIdx + 1) % 18; }};
document.getElementById('fpsRange').oninput = (e) => {{ state.fps = +e.target.value; document.getElementById('fpsLabel').textContent = state.fps + ' FPS'; }};
document.getElementById('scrubRange').oninput = (e) => {{ state.playing = false; document.getElementById('playBtn').textContent = '▶ Phát'; state.arrIdx = +e.target.value; }};
document.getElementById('chkChar').onchange = (e) => state.showChar = e.target.checked;
document.getElementById('chkAnchor').onchange = (e) => state.showAnchor = e.target.checked;
document.querySelectorAll('#zoomBtns button').forEach(b => b.onclick = () => {{
  state.zoom = +b.dataset.z;
  document.querySelectorAll('#zoomBtns button').forEach(x => x.classList.toggle('active', x === b));
  document.getElementById('vBadgeZoom').textContent = `Zoom x${{state.zoom}} (${{180*state.zoom}}×${{186*state.zoom}})`;
}});
document.querySelectorAll('#layerBtns button').forEach(b => b.onclick = () => {{
  state.layer = +b.dataset.l;
  document.querySelectorAll('#layerBtns button').forEach(x => x.classList.toggle('active', x === b));
  document.getElementById('cmdText').textContent = `aura ${{AURAS[state.selected].id}} ${{state.layer}}`;
}});
document.querySelectorAll('#bgBtns button').forEach(b => b.onclick = () => {{
  state.bg = b.dataset.bg;
  document.querySelectorAll('#bgBtns button').forEach(x => x.classList.toggle('active', x === b));
}});
document.querySelectorAll('.copy-btn').forEach(b => b.onclick = () => {{
  const map = {{ cmd: 'cmdText', sql: 'sqlText', hex: 'hexText' }};
  navigator.clipboard?.writeText(document.getElementById(map[b.dataset.copy]).textContent)
    .then(() => showToast('Đã copy ' + b.dataset.copy.toUpperCase() + '!'));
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
    aura_records = []
    f_title = load_vn_font(13)
    f_sub = load_vn_font(11)

    tile_w, tile_h = 260, 298
    preview = Image.new("RGBA", (tile_w * 5, tile_h * 2), (8, 12, 24, 255))

    data_bytes = build_data_effect_bytes()
    meta = verify_data_effect(data_bytes)
    print(f"Verified DataEffect binary: {meta['size']} bytes, n_img={meta['n_img']}, n_frames={len(meta['frames'])}, arr_len={len(meta['arr'])}, max x0/y0=120/124")

    for idx, aura in enumerate(AURAS):
        eff_id = aura["id"]
        sheet4 = Image.new("RGBA", (SHEET_W4, SHEET_H4), (0, 0, 0, 0))
        frames4 = []
        for f in range(N_FRAMES):
            fr = render_aura_frame(aura, f)
            frames4.append(fr)
            col = f % COLS
            row = f // COLS
            sheet4.paste(fr, (col * CELL_W4, row * CELL_H4))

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

        buf = io.BytesIO()
        sheet4.save(buf, format="PNG", optimize=True)
        b64 = base64.b64encode(buf.getvalue()).decode("ascii")
        aura_records.append({**aura, "sheet_b64": b64, "meta": meta})

        tx = (idx % 5) * tile_w
        ty = (idx // 5) * tile_h
        tile = Image.new("RGBA", (tile_w, tile_h), (8, 12, 24, 255))
        td = ImageDraw.Draw(tile)
        td.rounded_rectangle([6, 6, tile_w - 6, tile_h - 6], radius=12, fill=(10, 15, 30, 255), outline=(56, 75, 110, 255), width=2)
        tile.alpha_composite(frames4[2], dest=(10, 8))
        draw_warrior_silhouette(td, 130, 232, scale=0.82)
        td.text((14, 252), f"#{eff_id}  {aura['tag']}", fill=(251, 191, 36, 255), font=f_title)
        td.text((14, 272), f"Badge #{aura['badge_id']} · {aura['name'].replace('Hào Quang ', '')}", fill=(226, 232, 240, 255), font=f_sub)
        preview.alpha_composite(tile, dest=(tx, ty))
        print(f"Generated Aura #{eff_id} ({aura['tag']}): x4 PNG = {len(buf.getvalue())/1024:.1f} KB")

    preview_path = ARTIFACT_SCRATCH / "auras_preview_285_294.png"
    preview.convert("RGB").save(preview_path, format="PNG")
    html_path = build_html_studio(aura_records)
    print(f"Preview contact sheet: {preview_path}")
    print(f"HTML Studio Viewer:    {html_path} ({html_path.stat().st_size/1024:.1f} KB)")


if __name__ == "__main__":
    main()
