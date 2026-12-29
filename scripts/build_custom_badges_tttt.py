# -*- coding: utf-8 -*-
"""Generate 2 vibrant 8-frame NRO VIP animated titles (NO rectangular box!):
Matching KOL NRO (#226) exact DataEffect binary format (175B):
  n_img=8 (4x2 grid), n_frames=8 (1 part/frame), arr=40 [0x5..7x5], trailer=00 00.

- #324: "Tra Thu Tuoi Tho" (item #1998, icon #31863, data_badges #51)
  x1 frame: 62x38 -> x1=248x76, x2=496x152, x3=744x228, x4=992x304 (dx=-31, dy=-38)
- #325: "Sieu Cap Tra Thu Tuoi Tho" (item #1999, icon #31864, data_badges #52)
  x1 frame: 64x44 -> x1=256x88, x2=512x176, x3=768x264, x4=1024x352 (dx=-32, dy=-44)

Outputs to BOTH data/ and New/data/:
- effdata/DataEffect_324, DataEffect_325
- effect/x{1..4}/ImgEffect_324.png, ImgEffect_325.png
- icon/x{1..4}/31863.png, 31864.png
"""
from __future__ import annotations

import math
import pathlib
import struct
from typing import List, Tuple

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = pathlib.Path(__file__).resolve().parents[1]
FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\segoeuib.ttf")
if not FONT_BOLD.exists():
    FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\arialbd.ttf")


def load_font(size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONT_BOLD), size)


def draw_star4(d: ImageDraw.ImageDraw, cx: float, cy: float, r_out: float, r_in: float, fill: Tuple[int, ...]) -> None:
    pts = []
    for i in range(8):
        ang = -math.pi / 2 + i * math.pi / 4
        r = r_out if i % 2 == 0 else r_in
        pts.append((cx + math.cos(ang) * r, cy + math.sin(ang) * r))
    d.polygon(pts, fill=fill)


def draw_star5(d: ImageDraw.ImageDraw, cx: float, cy: float, r_out: float, r_in: float, fill: Tuple[int, ...]) -> None:
    pts = []
    for i in range(10):
        ang = -math.pi / 2 + i * math.pi / 5
        r = r_out if i % 2 == 0 else r_in
        pts.append((cx + math.cos(ang) * r, cy + math.sin(ang) * r))
    d.polygon(pts, fill=fill)


def vgrad(w: int, h: int, top: Tuple[int, int, int], mid: Tuple[int, int, int], bot: Tuple[int, int, int]) -> Image.Image:
    grad = Image.new("RGBA", (w, h))
    px = grad.load()
    for y in range(h):
        t = y / max(1, h - 1)
        if t < 0.5:
            u = t * 2.0
            c = tuple(int(top[i] + (mid[i] - top[i]) * u) for i in range(3)) + (255,)
        else:
            u = (t - 0.5) * 2.0
            c = tuple(int(mid[i] + (bot[i] - mid[i]) * u) for i in range(3)) + (255,)
        for x in range(w):
            px[x, y] = c
    return grad


def draw_double_outlined_text(
    base: Image.Image,
    text: str,
    cx: int,
    cy: int,
    font: ImageFont.FreeTypeFont,
    top_col: Tuple[int, int, int],
    mid_col: Tuple[int, int, int],
    bot_col: Tuple[int, int, int],
    inner_stroke: Tuple[int, int, int, int],
    outer_stroke: Tuple[int, int, int, int],
    inner_w: int = 3,
    outer_w: int = 6,
    glow_col: Tuple[int, int, int, int] | None = None,
    shine_ratio: float | None = None,
) -> None:
    td = ImageDraw.Draw(base)
    bb = td.textbbox((0, 0), text, font=font, stroke_width=outer_w)
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    tx = int(cx - tw / 2 - bb[0])
    ty = int(cy - th / 2 - bb[1])

    if glow_col is not None:
        gl = Image.new("RGBA", base.size, (0, 0, 0, 0))
        ImageDraw.Draw(gl).text((tx, ty), text, font=font, fill=glow_col, stroke_width=outer_w + 3, stroke_fill=glow_col)
        gl = gl.filter(ImageFilter.GaussianBlur(radius=4))
        base.alpha_composite(gl)

    d = ImageDraw.Draw(base)
    # Shadow
    d.text((tx, ty + 3), text, font=font, fill=(10, 4, 8, 195), stroke_width=outer_w, stroke_fill=(10, 4, 8, 195))
    # Outer stroke
    d.text((tx, ty), text, font=font, fill=outer_stroke, stroke_width=outer_w, stroke_fill=outer_stroke)
    # Inner stroke
    d.text((tx, ty), text, font=font, fill=inner_stroke, stroke_width=inner_w, stroke_fill=inner_stroke)

    # Gradient face masked strictly to glyphs
    mask = Image.new("L", base.size, 0)
    ImageDraw.Draw(mask).text((tx, ty), text, font=font, fill=255)
    grad = vgrad(base.width, base.height, top_col, mid_col, bot_col)
    if shine_ratio is not None:
        sh = Image.new("RGBA", base.size, (0, 0, 0, 0))
        sx = int(-30 + shine_ratio * (base.width + 60))
        ImageDraw.Draw(sh).polygon([
            (sx - 18, base.height),
            (sx + 18, base.height),
            (sx + 52, 0),
            (sx + 16, 0),
        ], fill=(255, 255, 255, 210))
        sh = sh.filter(ImageFilter.GaussianBlur(radius=3))
        grad.alpha_composite(sh)
    base.paste(grad, (0, 0), mask)


def draw_dragon_ball(canvas: Image.Image, cx: float, cy: float, r: int, stars: int = 4, glow_alpha: int = 160) -> None:
    icx, icy = int(cx), int(cy)
    gl = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    gr = int(r * 1.75)
    ImageDraw.Draw(gl).ellipse((icx - gr, icy - gr, icx + gr, icy + gr), fill=(255, 195, 45, glow_alpha))
    gl = gl.filter(ImageFilter.GaussianBlur(radius=4))
    canvas.alpha_composite(gl)

    d = ImageDraw.Draw(canvas)
    d.ellipse((icx - r - 2, icy - r - 2, icx + r + 2, icy + r + 2), fill=(95, 28, 6, 255))
    d.ellipse((icx - r, icy - r, icx + r, icy + r), fill=(245, 138, 12, 255))
    d.ellipse((icx - r + 2, icy - r + 2, icx + r - 2, icy + r - 2), fill=(255, 196, 36, 255))
    # Inner specular highlight
    d.ellipse((icx - int(r * 0.58), icy - int(r * 0.62), icx - int(r * 0.05), icy - int(r * 0.08)), fill=(255, 252, 218, 225))
    # Stars
    sr = max(2.2, r * 0.21)
    if stars == 4:
        pts = [(-0.34, -0.26), (0.34, -0.26), (-0.34, 0.26), (0.34, 0.26)]
    else:
        pts = [(0, 0)] + [(0.48 * math.cos(i * math.pi / 3), 0.48 * math.sin(i * math.pi / 3)) for i in range(6)]
    for ox, oy in pts:
        draw_star5(d, icx + ox * r, icy + oy * r, sr, sr * 0.45, (215, 28, 18, 255))


def draw_ki_ribbon(
    canvas: Image.Image,
    cx: float,
    cy: float,
    rx: float,
    ry: float,
    start_ang: float,
    span_ang: float,
    color_outer: Tuple[int, int, int, int],
    color_core: Tuple[int, int, int, int],
    max_w: float = 10.0,
    steps: int = 30,
) -> None:
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for i in range(steps):
        t0 = i / steps
        t1 = (i + 1) / steps
        a0 = start_ang + t0 * span_ang
        a1 = start_ang + t1 * span_ang
        w_taper = math.sin(t0 * math.pi)
        wo = max(1, int(max_w * (0.2 + 0.8 * w_taper)))
        wc = max(1, int(wo * 0.48))
        p0 = (cx + math.cos(a0) * rx, cy + math.sin(a0) * ry)
        p1 = (cx + math.cos(a1) * rx, cy + math.sin(a1) * ry)
        d.line([p0, p1], fill=color_outer, width=wo)
        d.line([p0, p1], fill=color_core, width=wc)
    layer = layer.filter(ImageFilter.GaussianBlur(radius=0.8))
    canvas.alpha_composite(layer)


def draw_lightning(
    canvas: Image.Image,
    pts: List[Tuple[float, float]],
    glow_col: Tuple[int, int, int, int],
    core_col: Tuple[int, int, int, int] = (255, 255, 255, 255),
    w: int = 3,
) -> None:
    gl = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(gl)
    gd.line(pts, fill=glow_col, width=w + 4, joint="curve")
    gl = gl.filter(ImageFilter.GaussianBlur(radius=2))
    canvas.alpha_composite(gl)
    d = ImageDraw.Draw(canvas)
    d.line(pts, fill=glow_col, width=w + 1, joint="curve")
    d.line(pts, fill=core_col, width=max(1, w - 1), joint="curve")


def draw_flames_back(canvas: Image.Image, cx: int, base_y: int, frame_idx: int, w_span: int, h_max: int, palette: Tuple[Tuple[int, int, int], Tuple[int, int, int], Tuple[int, int, int]]) -> None:
    gl = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(gl)
    n_tongues = 11
    for i in range(n_tongues):
        frac = (i / (n_tongues - 1)) - 0.5
        tx = cx + frac * w_span
        phase = frame_idx * (math.pi / 4) + i * 1.15
        height = h_max * (0.58 + 0.42 * (1.0 - abs(frac) * 1.45)) * (0.8 + 0.28 * math.sin(phase))
        sway = math.sin(phase * 1.3) * 10
        bw = 16 + 6 * math.cos(phase)
        pts = [
            (tx - bw, base_y + 10),
            (tx - bw * 0.45 + sway * 0.4, base_y - height * 0.55),
            (tx + sway, base_y - height),
            (tx + bw * 0.45 + sway * 0.4, base_y - height * 0.55),
            (tx + bw, base_y + 10),
        ]
        gd.polygon(pts, fill=palette[0] + (215,))
        inner_pts = [
            (tx - bw * 0.55, base_y + 6),
            (tx + sway * 0.7, base_y - height * 0.78),
            (tx + bw * 0.55, base_y + 6),
        ]
        gd.polygon(inner_pts, fill=palette[1] + (230,))
    gl = gl.filter(ImageFilter.GaussianBlur(radius=3))
    canvas.alpha_composite(gl)

    # Crisp inner flame tips
    d = ImageDraw.Draw(canvas)
    for i in range(0, n_tongues, 2):
        frac = (i / (n_tongues - 1)) - 0.5
        tx = cx + frac * w_span
        phase = frame_idx * (math.pi / 4) + i * 1.15
        height = h_max * (0.5 + 0.35 * (1.0 - abs(frac) * 1.4)) * (0.75 + 0.25 * math.sin(phase))
        sway = math.sin(phase * 1.3) * 8
        d.polygon([
            (tx - 7, base_y),
            (tx + sway, base_y - height * 0.85),
            (tx + 7, base_y),
        ], fill=palette[2] + (195,))


def build_badge_324_frame(w: int, h: int, fi: int) -> Image.Image:
    """#324 'TRẢ THÙ TUỔI THƠ' — 8-frame fiery Super Saiyan Ki + orbiting 4-star dragon ball (NO box!)."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    cx, cy = w // 2, h // 2 + 8
    ang = fi * (2 * math.pi / 8)

    # 1. Flickering Super Saiyan flame aura behind text
    draw_flames_back(
        img, cx, cy + 28, fi, w_span=196, h_max=98,
        palette=((235, 58, 16), (255, 165, 22), (255, 245, 150)),
    )

    # 2. Orbiting golden Ki ribbon (back arc: sin < 0)
    rx, ry = 98, 42
    draw_ki_ribbon(img, cx, cy, rx, ry, start_ang=ang + math.pi * 0.9, span_ang=math.pi * 1.05,
                   color_outer=(255, 110, 18, 210), color_core=(255, 246, 175, 235), max_w=13)

    # Dragon ball behind text on frames 4..7
    bx = cx + math.cos(ang) * rx
    by = cy + math.sin(ang) * ry
    ball_in_front = math.sin(ang) >= 0
    if not ball_in_front:
        draw_dragon_ball(img, bx, by, r=14, stars=4, glow_alpha=145)

    # 3. Bold 2-line NRO cartoon Vietnamese text (NO rectangular box!)
    shine = (fi / 7.0)
    f1 = load_font(44)
    f2 = load_font(42)
    draw_double_outlined_text(
        img, "TRẢ THÙ", cx, cy - 22, f1,
        top_col=(255, 252, 200), mid_col=(255, 185, 38), bot_col=(235, 58, 18),
        inner_stroke=(125, 20, 8, 255), outer_stroke=(42, 8, 4, 255),
        inner_w=3, outer_w=6, glow_col=(255, 120, 20, 130), shine_ratio=shine,
    )
    draw_double_outlined_text(
        img, "TUỔI THƠ", cx, cy + 22, f2,
        top_col=(255, 255, 240), mid_col=(255, 224, 72), bot_col=(255, 128, 16),
        inner_stroke=(155, 28, 10, 255), outer_stroke=(42, 8, 4, 255),
        inner_w=3, outer_w=6, glow_col=(255, 180, 35, 130), shine_ratio=min(1.0, shine + 0.12),
    )

    # 4. Front Ki ribbon sweep + orbiting dragon ball (when in front)
    draw_ki_ribbon(img, cx, cy + 4, rx - 4, ry - 4, start_ang=ang - 0.55, span_ang=math.pi * 0.72,
                   color_outer=(255, 145, 20, 215), color_core=(255, 255, 215, 245), max_w=10)
    if ball_in_front:
        draw_dragon_ball(img, bx, by, r=16, stars=4, glow_alpha=185)

    # 5. Crackling golden Ki lightning bolts cycling every frame
    if fi % 2 == 0:
        draw_lightning(img, [(cx - 108, cy + 12), (cx - 94, cy - 8), (cx - 102, cy - 18), (cx - 86, cy - 36)], (255, 210, 45, 235), w=2)
    else:
        draw_lightning(img, [(cx + 106, cy + 14), (cx + 94, cy - 6), (cx + 104, cy - 20), (cx + 88, cy - 38)], (255, 220, 65, 235), w=2)
    if fi in (1, 5):
        draw_lightning(img, [(cx - 28, cy - 52), (cx - 12, cy - 44), (cx - 18, cy - 34)], (255, 240, 120, 220), w=2)
    if fi in (3, 7):
        draw_lightning(img, [(cx + 32, cy + 42), (cx + 16, cy + 34), (cx + 22, cy + 24)], (255, 240, 120, 220), w=2)

    # 6. Twinkling golden-white sparkles
    d = ImageDraw.Draw(img)
    sp = [
        (cx - 96, cy - 36, 10), (cx + 98, cy - 34, 9),
        (cx - 88, cy + 38, 8), (cx + 92, cy + 36, 10),
        (cx, cy - 58, 11), (cx - 50, cy + 48, 7), (cx + 52, cy - 50, 8),
    ]
    for i, (sx, sy, sr) in enumerate(sp):
        ph = (i + fi) % 8
        if ph in (0, 1, 4):
            sc = 1.15 if ph == 0 else (0.7 if ph == 1 else 0.9)
            draw_star4(d, sx, sy, sr * sc, sr * sc * 0.26, (255, 252, 205, 255))
    return img


def draw_divine_wings(canvas: Image.Image, cx: int, cy: int, fi: int) -> None:
    flap = math.sin(fi * math.pi / 4) * 10
    col_a = (255, 215, 72, 240) if fi % 2 == 0 else (140, 238, 255, 240)
    col_b = (165, 92, 255, 235) if fi % 2 == 0 else (255, 196, 68, 235)
    gl = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(gl)
    for s in (-1, 1):
        bx = cx + s * 66
        gd.polygon([(bx, cy - 10), (bx + s * 56, cy - 42 - flap), (bx + s * 42, cy - 4)], fill=col_a)
        gd.polygon([(bx, cy + 4), (bx + s * 52, cy - 10 - flap * 0.5), (bx + s * 34, cy + 16)], fill=col_b)
        gd.polygon([(bx, cy + 14), (bx + s * 38, cy + 18 + flap * 0.3), (bx + s * 20, cy + 32)], fill=col_a)
    gl = gl.filter(ImageFilter.GaussianBlur(radius=3))
    canvas.alpha_composite(gl)
    d = ImageDraw.Draw(canvas)
    for s in (-1, 1):
        bx = cx + s * 66
        d.polygon([(bx, cy - 10), (bx + s * 56, cy - 42 - flap), (bx + s * 42, cy - 4)], fill=col_a, outline=(38, 14, 72, 255))
        d.polygon([(bx, cy + 4), (bx + s * 52, cy - 10 - flap * 0.5), (bx + s * 34, cy + 16)], fill=col_b, outline=(38, 14, 72, 255))
        d.polygon([(bx, cy + 14), (bx + s * 38, cy + 18 + flap * 0.3), (bx + s * 20, cy + 32)], fill=col_a, outline=(38, 14, 72, 255))


def draw_rotating_halo(canvas: Image.Image, cx: int, cy: int, r: int, fi: int) -> None:
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    # Soft outer divine ring
    d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=(145, 225, 255, 195), width=5)
    d.ellipse((cx - r + 7, cy - r + 7, cx + r - 7, cy + r - 7), outline=(255, 215, 78, 175), width=3)
    # Rotating radial light spokes
    rot = fi * (math.pi / 8)
    for i in range(8):
        a = rot + i * (math.pi / 4)
        p0 = (cx + math.cos(a) * (r - 12), cy + math.sin(a) * (r - 12))
        p1 = (cx + math.cos(a) * (r + 12), cy + math.sin(a) * (r + 12))
        d.line([p0, p1], fill=(255, 245, 185, 210), width=4)
    layer = layer.filter(ImageFilter.GaussianBlur(radius=2))
    canvas.alpha_composite(layer)


def build_badge_325_frame(w: int, h: int, fi: int) -> Image.Image:
    """#325 'SIÊU CẤP TRẢ THÙ TUỔI THƠ' — 8-frame Ultra Instinct x Ultra Ego cosmic winged title (NO box!)."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    cx, cy = w // 2, h // 2 + 12
    ang = fi * (2 * math.pi / 8)
    pulse = 0.5 + 0.5 * math.sin(ang)

    # 1. Cosmic violet-cyan glow aura + rotating divine halo + flapping wings
    aura = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ad = ImageDraw.Draw(aura)
    ad.ellipse((cx - 108, cy - 68, cx + 108, cy + 62), fill=(120, 48, 225, int(115 + 45 * pulse)))
    ad.ellipse((cx - 72, cy - 46, cx + 72, cy + 44), fill=(65, 210, 255, int(80 + 40 * (1 - pulse))))
    aura = aura.filter(ImageFilter.GaussianBlur(radius=10))
    img.alpha_composite(aura)

    draw_rotating_halo(img, cx, cy - 4, r=58, fi=fi)
    draw_divine_wings(img, cx, cy - 4, fi=fi)

    # 2. Dual spiraling Ki streams (back arcs)
    rx, ry = 100, 44
    draw_ki_ribbon(img, cx, cy, rx, ry, start_ang=ang + math.pi, span_ang=math.pi,
                   color_outer=(165, 65, 255, 220), color_core=(255, 220, 255, 235), max_w=13)
    draw_ki_ribbon(img, cx, cy, rx, ry, start_ang=ang, span_ang=math.pi,
                   color_outer=(55, 215, 255, 220), color_core=(240, 255, 255, 240), max_w=12)

    # Twin orbiting Dragon Balls (4-star & 7-star, 180 deg apart)
    b1x, b1y, b1f = cx + math.cos(ang) * rx, cy + math.sin(ang) * ry, math.sin(ang) >= 0
    b2x, b2y, b2f = cx + math.cos(ang + math.pi) * rx, cy + math.sin(ang + math.pi) * ry, math.sin(ang + math.pi) >= 0
    if not b1f:
        draw_dragon_ball(img, b1x, b1y, r=13, stars=4, glow_alpha=145)
    if not b2f:
        draw_dragon_ball(img, b2x, b2y, r=13, stars=7, glow_alpha=145)

    # 3. Radiant golden crown resting above SIÊU CẤP
    d = ImageDraw.Draw(img)
    cy_cr = cy - 66
    crown_pts = [
        (cx - 28, cy_cr + 10), (cx - 34, cy_cr - 6), (cx - 14, cy_cr + 2),
        (cx, cy_cr - 17),
        (cx + 14, cy_cr + 2), (cx + 34, cy_cr - 6), (cx + 28, cy_cr + 10),
    ]
    d.polygon(crown_pts, fill=(255, 218, 65, 255), outline=(58, 22, 8, 255))
    gem_col = (120, 250, 255, 255) if fi % 2 == 0 else (255, 110, 225, 255)
    d.polygon([(cx, cy_cr - 10), (cx + 7, cy_cr - 1), (cx, cy_cr + 7), (cx - 7, cy_cr - 1)],
              fill=gem_col, outline=(255, 255, 255, 255))

    # 4. 3-tier bold NRO VIP Vietnamese typography (animated iridescent gradient!)
    shine = fi / 7.0
    if fi % 4 in (0, 1):
        t_top, t_mid, t_bot = (255, 255, 245), (255, 220, 72), (255, 115, 225)
    else:
        t_top, t_mid, t_bot = (235, 255, 255), (125, 232, 255), (255, 215, 78)

    draw_double_outlined_text(
        img, "SIÊU CẤP", cx, cy - 42, load_font(24),
        top_col=(255, 255, 255), mid_col=(135, 242, 255), bot_col=(255, 212, 68),
        inner_stroke=(68, 22, 130, 255), outer_stroke=(18, 6, 40, 255),
        inner_w=2, outer_w=5, glow_col=(120, 230, 255, 150), shine_ratio=shine,
    )
    # Vector 5-point stars flanking SIÊU CẤP (no font tofu glyph!)
    sd_star = ImageDraw.Draw(img)
    star_col = (255, 232, 85, 255) if fi % 2 == 0 else (165, 248, 255, 255)
    for sx_off in (-72, 72):
        draw_star5(sd_star, cx + sx_off, cy - 42, 9.5, 4.2, (28, 10, 56, 255))
        draw_star5(sd_star, cx + sx_off, cy - 42, 7.2, 3.1, star_col)
    draw_double_outlined_text(
        img, "TRẢ THÙ", cx, cy - 6, load_font(44),
        top_col=t_top, mid_col=t_mid, bot_col=t_bot,
        inner_stroke=(78, 20, 128, 255), outer_stroke=(18, 6, 40, 255),
        inner_w=3, outer_w=6, glow_col=(185, 105, 255, 145), shine_ratio=shine,
    )
    draw_double_outlined_text(
        img, "TUỔI THƠ", cx, cy + 36, load_font(42),
        top_col=(255, 255, 245), mid_col=(255, 222, 72), bot_col=(125, 232, 255),
        inner_stroke=(88, 22, 128, 255), outer_stroke=(18, 6, 40, 255),
        inner_w=3, outer_w=6, glow_col=(90, 215, 255, 145), shine_ratio=min(1.0, shine + 0.14),
    )

    # 5. Front Ki ribbons + front orbiting dragon balls
    draw_ki_ribbon(img, cx, cy + 4, rx - 2, ry - 4, start_ang=ang - 0.5, span_ang=math.pi * 0.65,
                   color_outer=(90, 230, 255, 225), color_core=(255, 255, 255, 250), max_w=9)
    if b1f:
        draw_dragon_ball(img, b1x, b1y, r=15, stars=4, glow_alpha=190)
    if b2f:
        draw_dragon_ball(img, b2x, b2y, r=15, stars=7, glow_alpha=190)

    # 6. Dual Ultra Instinct cyan + Ultra Ego magenta lightning arcs
    if fi % 2 == 0:
        draw_lightning(img, [(cx - 116, cy + 16), (cx - 102, cy - 10), (cx - 112, cy - 28), (cx - 92, cy - 52)], (95, 235, 255, 245), w=2)
        draw_lightning(img, [(cx + 114, cy - 18), (cx + 100, cy + 6), (cx + 110, cy + 26), (cx + 90, cy + 48)], (225, 88, 255, 240), w=2)
    else:
        draw_lightning(img, [(cx + 116, cy + 14), (cx + 102, cy - 12), (cx + 112, cy - 30), (cx + 92, cy - 54)], (95, 235, 255, 245), w=2)
        draw_lightning(img, [(cx - 114, cy - 16), (cx - 100, cy + 8), (cx - 110, cy + 28), (cx - 90, cy + 48)], (225, 88, 255, 240), w=2)

    # 7. Rising cosmic star glints & diamonds
    d = ImageDraw.Draw(img)
    sp = [
        (cx - 104, cy - 56, 12), (cx + 106, cy - 54, 11),
        (cx - 92, cy + 54, 10), (cx + 96, cy + 52, 10),
        (cx - 56, cy - 70, 9), (cx + 58, cy - 68, 9),
        (cx, cy + 64, 10), (cx - 48, cy + 62, 8),
    ]
    for i, (sx, sy, sr) in enumerate(sp):
        ph = (i + fi) % 8
        if ph in (0, 2, 5):
            col = (255, 252, 210, 255) if ph == 0 else (155, 248, 255, 255) if ph == 2 else (255, 165, 250, 255)
            sc = 1.2 if ph == 0 else 0.85
            draw_star4(d, sx, sy, sr * sc, sr * sc * 0.25, col)
    return img


def build_icon_31863(size: int = 128) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx = cy = size // 2
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((10, 10, size - 10, size - 10), fill=(255, 130, 25, 125))
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(radius=6)))
    d = ImageDraw.Draw(img)
    d.polygon([(cx - 26, cy + 28), (cx - 10, cy + 28), (cx - 20, size - 6), (cx - 34, size - 14)], fill=(195, 28, 22, 255), outline=(72, 18, 10, 255))
    d.polygon([(cx + 10, cy + 28), (cx + 26, cy + 28), (cx + 34, size - 14), (cx + 20, size - 6)], fill=(195, 28, 22, 255), outline=(72, 18, 10, 255))
    d.ellipse((16, 12, size - 16, size - 20), fill=(72, 22, 8, 255))
    d.ellipse((20, 16, size - 20, size - 24), fill=(255, 204, 62, 255))
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((28, 24, size - 28, size - 32), fill=255)
    img.paste(vgrad(size, size, (235, 58, 30), (168, 18, 20), (105, 8, 14)), (0, 0), mask)
    draw_dragon_ball(img, cx, 46, 20, stars=4, glow_alpha=170)
    draw_double_outlined_text(img, "TT", cx, 80, load_font(30), (255, 255, 225), (255, 215, 70), (255, 130, 18), (95, 20, 10, 255), (40, 8, 4, 255), 2, 4)
    draw_star4(ImageDraw.Draw(img), 94, 24, 11, 3, (255, 250, 205, 255))
    return img


def build_icon_31864(size: int = 128) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx = size // 2
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((6, 10, size - 6, size - 10), fill=(155, 92, 255, 150))
    ImageDraw.Draw(glow).ellipse((24, 14, size - 24, size - 34), fill=(255, 220, 95, 105))
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(radius=6)))
    d = ImageDraw.Draw(img)
    for s in (-1, 1):
        d.polygon([(cx + s * 34, 54), (cx + s * 59, 34), (cx + s * 50, 62)], fill=(255, 222, 95, 255), outline=(45, 20, 82, 255))
        d.polygon([(cx + s * 32, 64), (cx + s * 54, 68), (cx + s * 36, 86)], fill=(140, 232, 255, 255), outline=(45, 20, 82, 255))
    d.ellipse((18, 22, size - 18, size - 14), fill=(28, 12, 54, 255))
    d.ellipse((22, 26, size - 22, size - 18), fill=(255, 215, 82, 255))
    d.ellipse((27, 31, size - 27, size - 23), fill=(232, 240, 255, 255))
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((31, 35, size - 31, size - 27), fill=255)
    img.paste(vgrad(size, size, (112, 48, 215), (52, 20, 118), (18, 10, 48)), (0, 0), mask)
    crown_pts = [(cx - 28, 36), (cx - 33, 16), (cx - 14, 26), (cx, 6), (cx + 14, 26), (cx + 33, 16), (cx + 28, 36)]
    d = ImageDraw.Draw(img)
    d.polygon(crown_pts, fill=(255, 218, 72, 255), outline=(72, 32, 8, 255))
    d.polygon([(cx, 15), (cx + 7, 25), (cx, 33), (cx - 7, 25)], fill=(125, 248, 255, 255), outline=(255, 255, 255, 255))
    draw_double_outlined_text(img, "SC", cx, 71, load_font(34), (255, 255, 240), (255, 215, 72), (125, 232, 255), (72, 22, 122, 255), (20, 6, 42, 255), 2, 5)
    draw_star4(ImageDraw.Draw(img), 24, 22, 10, 2.8, (185, 248, 255, 255))
    draw_star4(ImageDraw.Draw(img), 104, 22, 10, 2.8, (255, 250, 210, 255))
    return img


def encode_data_effect_8frame(fw: int, fh: int, dx: int, dy: int) -> bytes:
    """Matches KOL NRO (#226) exact binary format (175B):
    n_img=8 (4x2 grid, x<=255, y<=255), n_frames=8 (1 part/frame),
    arr=40 [0x5..7x5], trailer=00 00.
    """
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
    return bytes(out)


def save_sheet_and_data(eid: int, fw_x1: int, fh_x1: int, dx: int, dy: int, builder) -> None:
    cw, ch = fw_x1 * 4, fh_x1 * 4
    sheet_x4 = Image.new("RGBA", (cw * 4, ch * 2), (0, 0, 0, 0))
    for i in range(8):
        col = i % 4
        row = i // 4
        sheet_x4.paste(builder(cw, ch, i), (col * cw, row * ch))
    dat = encode_data_effect_8frame(fw_x1, fh_x1, dx, dy)
    for base in (ROOT / "data", ROOT / "New" / "data"):
        (base / "effdata").mkdir(parents=True, exist_ok=True)
        (base / "effdata" / f"DataEffect_{eid}").write_bytes(dat)
        for z in (4, 3, 2, 1):
            zdir = base / "effect" / f"x{z}"
            zdir.mkdir(parents=True, exist_ok=True)
            img = sheet_x4 if z == 4 else sheet_x4.resize((fw_x1 * 4 * z, fh_x1 * 2 * z), Image.Resampling.LANCZOS)
            img.save(zdir / f"ImgEffect_{eid}.png", "PNG")
    print(f"Badge #{eid}: DataEffect={len(dat)}B sheet_x4={sheet_x4.size} frame_x1=({fw_x1}x{fh_x1})")


def save_icon(icon_id: int, img_x4: Image.Image) -> None:
    for base in (ROOT / "data", ROOT / "New" / "data"):
        for z in (4, 3, 2, 1):
            zdir = base / "icon" / f"x{z}"
            zdir.mkdir(parents=True, exist_ok=True)
            sz = 32 * z
            img = img_x4 if z == 4 else img_x4.resize((sz, sz), Image.Resampling.LANCZOS)
            img.save(zdir / f"{icon_id}.png", "PNG")
    print(f"Icon #{icon_id}: saved x1..x4")


def main() -> None:
    save_sheet_and_data(324, 62, 38, -31, -38, build_badge_324_frame)
    save_sheet_and_data(325, 63, 44, -31, -44, build_badge_325_frame)
    save_icon(31863, build_icon_31863(128))
    save_icon(31864, build_icon_31864(128))


if __name__ == "__main__":
    main()
