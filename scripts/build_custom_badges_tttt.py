# -*- coding: utf-8 -*-
"""Generate 2 crisp, zero-bleed 8-frame NRO VIP animated titles:
Matching KOL NRO (#226) exact DataEffect binary format (175B):
  n_img=8 (4x2 grid), n_frames=8 (1 part/frame), arr=40 [0x5..7x5], trailer=00 00.

Eliminates the flat yellow bar / UV seam bleed by:
  1. Replacing flat-bottomed flames with sculpted curved crescent SSJ fire plumes.
  2. Increasing cell canvas slightly within DataEffect byte limits (<=255).
  3. Enforcing a strict alpha==0 safe border (>=10px at x4, >=2px at x1) on all 4 sides!

- #324: "Tra Thu Tuoi Tho" (item #1998, icon #31863, data_badges #51)
  x1 frame: 62x42 -> x4 sheet: 992x336 (dx=-31, dy=-42)
- #325: "Sieu Cap Tra Thu Tuoi Tho" (item #1999, icon #31864, data_badges #52)
  x1 frame: 63x48 -> x4 sheet: 1008x384 (dx=-31, dy=-48)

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


def enforce_safe_border(img: Image.Image, pad: int = 10) -> Image.Image:
    """Hard-zero alpha outside [pad .. w-pad, pad .. h-pad] with a soft 4px inner feather
    so neighboring atlas cells NEVER bleed across UV seams in Unity bilinear sampling."""
    w, h = img.size
    mask = Image.new("L", (w, h), 0)
    px = mask.load()
    feather = 4
    for y in range(pad, h - pad):
        dy = min(y - pad, (h - pad - 1) - y)
        ay = 1.0 if dy >= feather else (dy + 1) / (feather + 1)
        for x in range(pad, w - pad):
            dx = min(x - pad, (w - pad - 1) - x)
            ax = 1.0 if dx >= feather else (dx + 1) / (feather + 1)
            px[x, y] = int(255 * min(ax, ay))
    r, g, b, a = img.split()
    a_px = a.load()
    m_px = mask.load()
    for y in range(h):
        for x in range(w):
            a_px[x, y] = (a_px[x, y] * m_px[x, y]) // 255
    return Image.merge("RGBA", (r, g, b, a))


def draw_metallic_text(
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
        ImageDraw.Draw(gl).text((tx, ty), text, font=font, fill=glow_col, stroke_width=outer_w + 2, stroke_fill=glow_col)
        base.alpha_composite(gl.filter(ImageFilter.GaussianBlur(radius=3.5)))

    d = ImageDraw.Draw(base)
    # 3D drop shadow
    d.text((tx, ty + 3), text, font=font, fill=(10, 4, 12, 220), stroke_width=outer_w, stroke_fill=(10, 4, 12, 220))
    # Outer stroke
    d.text((tx, ty), text, font=font, fill=outer_stroke, stroke_width=outer_w, stroke_fill=outer_stroke)
    # Inner stroke
    d.text((tx, ty), text, font=font, fill=inner_stroke, stroke_width=inner_w, stroke_fill=inner_stroke)

    # Gradient face with crisp white top bevel + animated diagonal gleam
    mask = Image.new("L", base.size, 0)
    ImageDraw.Draw(mask).text((tx, ty), text, font=font, fill=255)
    grad = vgrad(base.width, base.height, top_col, mid_col, bot_col)

    # Top inner highlight band
    hi = Image.new("RGBA", base.size, (0, 0, 0, 0))
    ImageDraw.Draw(hi).rectangle((tx - 4, ty, tx + tw + 4, ty + max(6, int(th * 0.24))), fill=(255, 255, 255, 95))
    grad.alpha_composite(hi)

    if shine_ratio is not None:
        sh = Image.new("RGBA", base.size, (0, 0, 0, 0))
        sx = int(tx - 20 + shine_ratio * (tw + 40))
        ImageDraw.Draw(sh).polygon([
            (sx - 12, base.height),
            (sx + 10, base.height),
            (sx + 38, 0),
            (sx + 16, 0),
        ], fill=(255, 255, 255, 220))
        grad.alpha_composite(sh.filter(ImageFilter.GaussianBlur(radius=2.2)))

    base.paste(grad, (0, 0), mask)


def draw_dragon_ball(canvas: Image.Image, cx: float, cy: float, r: int, stars: int = 4, glow_alpha: int = 135) -> None:
    icx, icy = int(cx), int(cy)
    gl = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    gr = int(r * 1.48)
    ImageDraw.Draw(gl).ellipse((icx - gr, icy - gr, icx + gr, icy + gr), fill=(255, 195, 55, glow_alpha))
    canvas.alpha_composite(gl.filter(ImageFilter.GaussianBlur(radius=2.8)))

    d = ImageDraw.Draw(canvas)
    d.ellipse((icx - r - 2, icy - r - 2, icx + r + 2, icy + r + 2), fill=(80, 20, 4, 255))
    d.ellipse((icx - r, icy - r, icx + r, icy + r), fill=(238, 122, 10, 255))
    d.ellipse((icx - r + 2, icy - r + 2, icx + r - 2, icy + r - 2), fill=(255, 198, 42, 255))
    # Inner bottom rim light
    d.arc((icx - r + 2, icy - r + 2, icx + r - 2, icy + r - 2), start=25, end=155, fill=(255, 238, 130, 190), width=2)
    # Glossy top-left specular
    d.ellipse((icx - int(r * 0.56), icy - int(r * 0.60), icx - int(r * 0.04), icy - int(r * 0.08)), fill=(255, 254, 228, 240))
    sr = max(2.2, r * 0.21)
    if stars == 4:
        pts = [(-0.34, -0.26), (0.34, -0.26), (-0.34, 0.26), (0.34, 0.26)]
    else:
        pts = [(0, 0)] + [(0.48 * math.cos(i * math.pi / 3), 0.48 * math.sin(i * math.pi / 3)) for i in range(6)]
    for ox, oy in pts:
        draw_star5(d, icx + ox * r, icy + oy * r, sr, sr * 0.44, (205, 20, 18, 255))


def draw_ki_ribbon(
    canvas: Image.Image,
    cx: float,
    cy: float,
    rx: float,
    ry: float,
    start_ang: float,
    span_ang: float,
    color_outer: Tuple[int, int, int, int],
    color_mid: Tuple[int, int, int, int],
    color_core: Tuple[int, int, int, int],
    max_w: float = 11.0,
    steps: int = 34,
) -> None:
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    for i in range(steps):
        t0 = i / steps
        t1 = (i + 1) / steps
        a0 = start_ang + t0 * span_ang
        a1 = start_ang + t1 * span_ang
        taper = math.sin(t0 * math.pi)
        wo = max(1, int(max_w * (0.15 + 0.85 * taper)))
        wm = max(1, int(wo * 0.72))
        wc = max(1, int(wo * 0.36))
        p0 = (cx + math.cos(a0) * rx, cy + math.sin(a0) * ry)
        p1 = (cx + math.cos(a1) * rx, cy + math.sin(a1) * ry)
        d.line([p0, p1], fill=color_outer, width=wo)
        d.line([p0, p1], fill=color_mid, width=wm)
        d.line([p0, p1], fill=color_core, width=wc)
    canvas.alpha_composite(layer.filter(ImageFilter.GaussianBlur(radius=0.6)))


def draw_lightning(
    canvas: Image.Image,
    pts: List[Tuple[float, float]],
    glow_col: Tuple[int, int, int, int],
    core_col: Tuple[int, int, int, int] = (255, 255, 255, 255),
    w: int = 3,
) -> None:
    gl = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    ImageDraw.Draw(gl).line(pts, fill=glow_col, width=w + 4, joint="curve")
    canvas.alpha_composite(gl.filter(ImageFilter.GaussianBlur(radius=1.8)))
    d = ImageDraw.Draw(canvas)
    d.line(pts, fill=glow_col, width=w + 1, joint="curve")
    d.line(pts, fill=core_col, width=max(1, w - 1), joint="curve")


def draw_curved_flame_plumes(canvas: Image.Image, cx: int, cy: int, fi: int) -> None:
    """Cel-shaded curved Super Saiyan flame plumes radiating around the title.
    NO flat horizontal baseline — each flame tapers organically to sharp tips."""
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    # Symmetrical curved flame wisps (angle deg, dist, len, base_w, curl)
    specs = [
        (-158, 70, 34, 15, -10), (-132, 66, 38, 17, -8), (-106, 56, 34, 16, -4),
        (-90, 50, 38, 18, 0),
        (-74, 56, 34, 16, 4), (-48, 66, 38, 17, 8), (-22, 70, 34, 15, 10),
        (165, 68, 26, 13, 8), (15, 68, 26, 13, -8),
    ]
    for i, (deg, dist, length, bw, curl) in enumerate(specs):
        ph = fi * (math.pi / 4) + i * 0.9
        scale = 0.84 + 0.24 * math.sin(ph)
        rad = math.radians(deg)
        # Elliptical anchor around the text mass
        rx, ry = 1.24, 0.72
        ax = cx + math.cos(rad) * dist * rx
        ay = cy + math.sin(rad) * dist * ry
        dx = math.cos(rad)
        dy = math.sin(rad)
        nx, ny = -dy, dx
        tip_x = ax + dx * length * scale + nx * (curl + math.sin(ph * 1.4) * 5)
        tip_y = ay + dy * length * scale + ny * (curl * 0.4)
        mid_x = ax + dx * length * 0.48 * scale + nx * (curl * 0.45)
        mid_y = ay + dy * length * 0.48 * scale
        # Outer crimson tongue
        d.polygon([
            (ax + nx * bw * 0.55, ay + ny * bw * 0.55),
            (mid_x + nx * bw * 0.62, mid_y + ny * bw * 0.62),
            (tip_x, tip_y),
            (mid_x - nx * bw * 0.52, mid_y - ny * bw * 0.52),
            (ax - nx * bw * 0.55, ay - ny * bw * 0.55),
        ], fill=(228, 52, 16, 225))
        # Mid molten orange tongue
        d.polygon([
            (ax + nx * bw * 0.34, ay + ny * bw * 0.34),
            (mid_x + nx * bw * 0.36, mid_y + ny * bw * 0.36),
            (tip_x - dx * 4, tip_y - dy * 4),
            (mid_x - nx * bw * 0.30, mid_y - ny * bw * 0.30),
            (ax - nx * bw * 0.34, ay - ny * bw * 0.34),
        ], fill=(255, 168, 22, 240))
        # Inner bright golden-white core
        d.polygon([
            (ax + nx * bw * 0.16, ay + ny * bw * 0.16),
            (mid_x + nx * bw * 0.15, mid_y + ny * bw * 0.15),
            (ax + dx * length * 0.62 * scale + nx * curl * 0.5, ay + dy * length * 0.62 * scale),
            (mid_x - nx * bw * 0.15, mid_y - ny * bw * 0.15),
            (ax - nx * bw * 0.16, ay - ny * bw * 0.16),
        ], fill=(255, 250, 175, 245))

    # Subtle radial warm bloom (clipped softly so it never forms a line)
    gl = layer.filter(ImageFilter.GaussianBlur(radius=2.6))
    canvas.alpha_composite(gl)
    canvas.alpha_composite(layer)


def build_badge_324_frame(w: int, h: int, fi: int) -> Image.Image:
    """#324 'TRẢ THÙ TUỔI THƠ' — SSJ2 Curved Flame + Golden Ki Helix + 4-Star Dragon Ball."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    cx, cy = w // 2, h // 2 + 2
    ang = fi * (2 * math.pi / 8)

    # 1. Sculpted curved SSJ flame plumes (NO flat horizontal bar!)
    draw_curved_flame_plumes(img, cx, cy, fi)

    # 2. Orbiting golden Ki ribbon (back arc)
    rx, ry = 88, 34
    draw_ki_ribbon(
        img, cx, cy, rx, ry,
        start_ang=ang + math.pi * 0.88, span_ang=math.pi * 1.08,
        color_outer=(220, 48, 14, 215),
        color_mid=(255, 168, 28, 235),
        color_core=(255, 252, 200, 245),
        max_w=10.5,
    )

    # Orbiting 4-star Dragon Ball (back half)
    bx = cx + math.cos(ang) * rx
    by = cy + math.sin(ang) * ry
    ball_in_front = math.sin(ang) >= 0
    if not ball_in_front:
        draw_dragon_ball(img, bx, by, r=12, stars=4, glow_alpha=125)

    # 3. Bold 2-line metallic NRO VIP typography
    shine = fi / 7.0
    draw_metallic_text(
        img, "TRẢ THÙ", cx, cy - 19, load_font(39),
        top_col=(255, 254, 218), mid_col=(255, 192, 42), bot_col=(232, 54, 16),
        inner_stroke=(125, 20, 8, 255), outer_stroke=(38, 6, 4, 255),
        inner_w=3, outer_w=6, glow_col=(255, 128, 24, 120), shine_ratio=shine,
    )
    draw_metallic_text(
        img, "TUỔI THƠ", cx, cy + 20, load_font(37),
        top_col=(255, 255, 245), mid_col=(255, 224, 72), bot_col=(255, 124, 16),
        inner_stroke=(148, 24, 8, 255), outer_stroke=(38, 6, 4, 255),
        inner_w=3, outer_w=6, glow_col=(255, 175, 32, 120), shine_ratio=min(1.0, shine + 0.14),
    )

    # 4. Front Ki sweep + dragon ball (front half)
    draw_ki_ribbon(
        img, cx, cy + 2, rx - 3, ry - 3,
        start_ang=ang - 0.58, span_ang=math.pi * 0.72,
        color_outer=(255, 92, 16, 215),
        color_mid=(255, 210, 58, 235),
        color_core=(255, 255, 228, 250),
        max_w=8.5,
    )
    if ball_in_front:
        draw_dragon_ball(img, bx, by, r=14, stars=4, glow_alpha=155)

    # 5. Crisp SSJ2 lightning arcs
    if fi % 2 == 0:
        draw_lightning(img, [(cx - 94, cy + 12), (cx - 82, cy - 4), (cx - 90, cy - 18), (cx - 76, cy - 34)], (255, 212, 52, 240), w=2)
    else:
        draw_lightning(img, [(cx + 94, cy + 12), (cx + 82, cy - 4), (cx + 90, cy - 18), (cx + 76, cy - 34)], (255, 225, 72, 240), w=2)
    if fi in (1, 5):
        draw_lightning(img, [(cx - 28, cy - 50), (cx - 10, cy - 42), (cx - 18, cy - 32)], (255, 246, 155, 225), w=2)
    if fi in (3, 7):
        draw_lightning(img, [(cx + 28, cy + 44), (cx + 12, cy + 36), (cx + 18, cy + 26)], (255, 246, 155, 225), w=2)

    # 6. Floating embers & twinkling diamond stars (strictly inside safe zone)
    d = ImageDraw.Draw(img)
    embers = [
        (cx - 72, cy - 34 - (fi % 4) * 4, 3),
        (cx + 68, cy - 32 - ((fi + 2) % 4) * 4, 2.5),
        (cx - 40, cy - 44 - ((fi + 1) % 3) * 3, 2.5),
        (cx + 42, cy - 42 - ((fi + 3) % 3) * 3, 2.5),
    ]
    for ex, ey, er in embers:
        d.ellipse((ex - er, ey - er, ex + er, ey + er), fill=(255, 232, 110, 230))

    sp = [
        (cx - 86, cy - 34, 9), (cx + 86, cy - 32, 9),
        (cx - 82, cy + 34, 8), (cx + 82, cy + 32, 8),
        (cx, cy - 52, 9.5), (cx - 44, cy + 44, 7), (cx + 44, cy + 44, 7),
    ]
    for i, (sx, sy, sr) in enumerate(sp):
        ph = (i + fi) % 8
        if ph in (0, 1, 4):
            sc = 1.15 if ph == 0 else (0.72 if ph == 1 else 0.92)
            draw_star4(d, sx, sy, sr * sc, sr * sc * 0.24, (255, 253, 212, 255))

    return enforce_safe_border(img, pad=10)


def draw_seraph_wings(canvas: Image.Image, cx: int, cy: int, fi: int) -> None:
    """Multi-tiered cel-shaded golden-diamond seraphic wings with smooth 8-frame flap."""
    flap = math.sin(fi * math.pi / 4) * 7
    c_gold = (255, 222, 78, 255) if fi % 2 == 0 else (165, 245, 255, 255)
    c_mid = (168, 92, 255, 255) if fi % 2 == 0 else (255, 198, 72, 255)
    c_low = (96, 228, 255, 255) if fi % 2 == 0 else (218, 108, 255, 255)
    outline = (34, 12, 68, 255)

    gl = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(gl)
    for s in (-1, 1):
        bx = cx + s * 54
        gd.polygon([(bx, cy - 10), (bx + s * 52, cy - 36 - flap), (bx + s * 38, cy - 4)], fill=c_gold)
        gd.polygon([(bx, cy + 2), (bx + s * 46, cy - 8 - flap * 0.5), (bx + s * 30, cy + 14)], fill=c_mid)
        gd.polygon([(bx, cy + 12), (bx + s * 34, cy + 18 + flap * 0.35), (bx + s * 18, cy + 28)], fill=c_low)
    canvas.alpha_composite(gl.filter(ImageFilter.GaussianBlur(radius=2.5)))

    d = ImageDraw.Draw(canvas)
    for s in (-1, 1):
        bx = cx + s * 54
        # Tier 1: upper primary wing blade
        d.polygon([(bx, cy - 10), (bx + s * 52, cy - 36 - flap), (bx + s * 44, cy - 16 - flap * 0.4), (bx + s * 34, cy - 4)], fill=c_gold, outline=outline)
        d.line([(bx + s * 6, cy - 8), (bx + s * 44, cy - 30 - flap)], fill=(255, 255, 245, 220), width=2)
        # Tier 2: middle feather blade
        d.polygon([(bx, cy + 2), (bx + s * 46, cy - 8 - flap * 0.5), (bx + s * 36, cy + 8 - flap * 0.2), (bx + s * 28, cy + 14)], fill=c_mid, outline=outline)
        # Tier 3: lower feather tip
        d.polygon([(bx, cy + 12), (bx + s * 34, cy + 18 + flap * 0.35), (bx + s * 24, cy + 26 + flap * 0.2), (bx + s * 16, cy + 28)], fill=c_low, outline=outline)


def draw_sacred_halo(canvas: Image.Image, cx: int, cy: int, r: int, fi: int) -> None:
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=(120, 232, 255, 215), width=4)
    d.ellipse((cx - r + 6, cy - r + 6, cx + r - 6, cy + r - 6), outline=(255, 218, 78, 210), width=3)
    rot = fi * (math.pi / 8)
    for i in range(8):
        a = rot + i * (math.pi / 4)
        p0 = (cx + math.cos(a) * (r - 10), cy + math.sin(a) * (r - 10))
        p1 = (cx + math.cos(a) * (r + 9), cy + math.sin(a) * (r + 9))
        d.line([p0, p1], fill=(255, 248, 195, 225), width=3)
    canvas.alpha_composite(layer.filter(ImageFilter.GaussianBlur(radius=1.5)))
    canvas.alpha_composite(layer)


def build_badge_325_frame(w: int, h: int, fi: int) -> Image.Image:
    """#325 'SIÊU CẤP TRẢ THÙ TUỔI THƠ' — Ultra Instinct x Ultra Ego Seraphic VIP."""
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    cx, cy = w // 2, h // 2 + 8
    ang = fi * (2 * math.pi / 8)
    pulse = 0.5 + 0.5 * math.sin(ang)

    # 1. Soft inner cosmic nebula (kept well inside borders!)
    aura = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ad = ImageDraw.Draw(aura)
    ad.ellipse((cx - 88, cy - 52, cx + 88, cy + 48), fill=(118, 44, 225, int(115 + 38 * pulse)))
    ad.ellipse((cx - 60, cy - 36, cx + 60, cy + 36), fill=(62, 214, 255, int(85 + 32 * (1 - pulse))))
    img.alpha_composite(aura.filter(ImageFilter.GaussianBlur(radius=7.5)))

    draw_sacred_halo(img, cx, cy - 4, r=50, fi=fi)
    draw_seraph_wings(img, cx, cy - 2, fi=fi)

    # 2. Dual spiraling Ki vortex (back arcs)
    rx, ry = 88, 36
    draw_ki_ribbon(
        img, cx, cy, rx, ry,
        start_ang=ang + math.pi, span_ang=math.pi,
        color_outer=(142, 42, 245, 220),
        color_mid=(218, 102, 255, 235),
        color_core=(255, 238, 255, 245),
        max_w=10.5,
    )
    draw_ki_ribbon(
        img, cx, cy, rx, ry,
        start_ang=ang, span_ang=math.pi,
        color_outer=(28, 175, 245, 220),
        color_mid=(110, 235, 255, 235),
        color_core=(245, 255, 255, 250),
        max_w=10.0,
    )

    # Twin orbiting Dragon Balls (4-star & 7-star)
    b1x, b1y, b1f = cx + math.cos(ang) * rx, cy + math.sin(ang) * ry, math.sin(ang) >= 0
    b2x, b2y, b2f = cx + math.cos(ang + math.pi) * rx, cy + math.sin(ang + math.pi) * ry, math.sin(ang + math.pi) >= 0
    if not b1f:
        draw_dragon_ball(img, b1x, b1y, r=11, stars=4, glow_alpha=120)
    if not b2f:
        draw_dragon_ball(img, b2x, b2y, r=11, stars=7, glow_alpha=120)

    # 3. Ornate Royal Crown above SIÊU CẤP
    d = ImageDraw.Draw(img)
    cy_cr = cy - 60
    crown_pts = [
        (cx - 26, cy_cr + 9), (cx - 31, cy_cr - 5), (cx - 13, cy_cr + 2),
        (cx, cy_cr - 15),
        (cx + 13, cy_cr + 2), (cx + 31, cy_cr - 5), (cx + 26, cy_cr + 9),
    ]
    d.polygon(crown_pts, fill=(255, 218, 62, 255), outline=(52, 18, 6, 255))
    d.line([(cx - 22, cy_cr + 5), (cx + 22, cy_cr + 5)], fill=(255, 250, 200, 240), width=2)
    gem_col = (120, 250, 255, 255) if fi % 2 == 0 else (255, 110, 225, 255)
    d.polygon([(cx, cy_cr - 9), (cx + 6, cy_cr - 1), (cx, cy_cr + 6), (cx - 6, cy_cr - 1)],
              fill=gem_col, outline=(255, 255, 255, 255))

    # 4. 3-tier iridescent prismatic VIP typography
    shine = fi / 7.0
    if fi % 4 in (0, 1):
        t_top, t_mid, t_bot = (255, 255, 245), (255, 222, 74), (255, 108, 228)
    else:
        t_top, t_mid, t_bot = (235, 255, 255), (118, 232, 255), (255, 214, 72)

    draw_metallic_text(
        img, "SIÊU CẤP", cx, cy - 38, load_font(22),
        top_col=(255, 255, 255), mid_col=(135, 242, 255), bot_col=(255, 212, 68),
        inner_stroke=(68, 22, 130, 255), outer_stroke=(18, 6, 40, 255),
        inner_w=2, outer_w=5, glow_col=(120, 230, 255, 135), shine_ratio=shine,
    )
    sd_star = ImageDraw.Draw(img)
    star_col = (255, 232, 85, 255) if fi % 2 == 0 else (165, 248, 255, 255)
    for sx_off in (-66, 66):
        draw_star5(sd_star, cx + sx_off, cy - 38, 8.5, 3.8, (28, 10, 56, 255))
        draw_star5(sd_star, cx + sx_off, cy - 38, 6.4, 2.8, star_col)

    draw_metallic_text(
        img, "TRẢ THÙ", cx, cy - 5, load_font(40),
        top_col=t_top, mid_col=t_mid, bot_col=t_bot,
        inner_stroke=(74, 18, 126, 255), outer_stroke=(16, 4, 38, 255),
        inner_w=3, outer_w=6, glow_col=(185, 105, 255, 135), shine_ratio=shine,
    )
    draw_metallic_text(
        img, "TUỔI THƠ", cx, cy + 33, load_font(38),
        top_col=(255, 255, 245), mid_col=(255, 222, 72), bot_col=(118, 232, 255),
        inner_stroke=(84, 20, 126, 255), outer_stroke=(16, 4, 38, 255),
        inner_w=3, outer_w=6, glow_col=(86, 214, 255, 135), shine_ratio=min(1.0, shine + 0.14),
    )

    # 5. Front Ki stream + front dragon balls
    draw_ki_ribbon(
        img, cx, cy + 2, rx - 3, ry - 4,
        start_ang=ang - 0.52, span_ang=math.pi * 0.65,
        color_outer=(62, 206, 255, 225),
        color_mid=(165, 248, 255, 240),
        color_core=(255, 255, 255, 250),
        max_w=8.0,
    )
    if b1f:
        draw_dragon_ball(img, b1x, b1y, r=13, stars=4, glow_alpha=155)
    if b2f:
        draw_dragon_ball(img, b2x, b2y, r=13, stars=7, glow_alpha=155)

    # 6. Dual UI cyan + UE magenta lightning bolts
    if fi % 2 == 0:
        draw_lightning(img, [(cx - 98, cy + 12), (cx - 86, cy - 8), (cx - 94, cy - 24), (cx - 78, cy - 42)], (95, 235, 255, 245), w=2)
        draw_lightning(img, [(cx + 96, cy - 16), (cx + 84, cy + 6), (cx + 94, cy + 22), (cx + 78, cy + 38)], (225, 88, 255, 240), w=2)
    else:
        draw_lightning(img, [(cx + 98, cy + 12), (cx + 86, cy - 8), (cx + 94, cy - 24), (cx + 78, cy - 42)], (95, 235, 255, 245), w=2)
        draw_lightning(img, [(cx - 96, cy - 16), (cx - 84, cy + 6), (cx - 94, cy + 22), (cx - 78, cy + 38)], (225, 88, 255, 240), w=2)

    # 7. Prism sparkles strictly inside safe zone
    d = ImageDraw.Draw(img)
    sp = [
        (cx - 90, cy - 52, 10), (cx + 90, cy - 50, 10),
        (cx - 84, cy + 48, 9), (cx + 84, cy + 46, 9),
        (cx - 48, cy - 60, 8), (cx + 48, cy - 58, 8),
        (cx, cy + 56, 8.5), (cx - 44, cy + 54, 7.5),
    ]
    for i, (sx, sy, sr) in enumerate(sp):
        ph = (i + fi) % 8
        if ph in (0, 2, 5):
            col = (255, 252, 210, 255) if ph == 0 else (155, 248, 255, 255) if ph == 2 else (255, 165, 250, 255)
            sc = 1.15 if ph == 0 else 0.85
            draw_star4(d, sx, sy, sr * sc, sr * sc * 0.24, col)

    return enforce_safe_border(img, pad=10)


def build_icon_31863(size: int = 128) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx = cy = size // 2
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((12, 12, size - 12, size - 12), fill=(255, 130, 25, 125))
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(radius=5)))
    d = ImageDraw.Draw(img)
    d.polygon([(cx - 26, cy + 28), (cx - 10, cy + 28), (cx - 20, size - 8), (cx - 34, size - 16)], fill=(195, 28, 22, 255), outline=(72, 18, 10, 255))
    d.polygon([(cx + 10, cy + 28), (cx + 26, cy + 28), (cx + 34, size - 16), (cx + 20, size - 8)], fill=(195, 28, 22, 255), outline=(72, 18, 10, 255))
    d.ellipse((16, 12, size - 16, size - 20), fill=(72, 22, 8, 255))
    d.ellipse((20, 16, size - 20, size - 24), fill=(255, 204, 62, 255))
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((28, 24, size - 28, size - 32), fill=255)
    img.paste(vgrad(size, size, (235, 58, 30), (168, 18, 20), (105, 8, 14)), (0, 0), mask)
    draw_dragon_ball(img, cx, 46, 20, stars=4, glow_alpha=155)
    draw_metallic_text(img, "TT", cx, 80, load_font(30), (255, 255, 225), (255, 215, 70), (255, 130, 18), (95, 20, 10, 255), (40, 8, 4, 255), 2, 4)
    draw_star4(ImageDraw.Draw(img), 94, 24, 11, 3, (255, 250, 205, 255))
    return img


def build_icon_31864(size: int = 128) -> Image.Image:
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx = size // 2
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((8, 12, size - 8, size - 12), fill=(155, 92, 255, 145))
    ImageDraw.Draw(glow).ellipse((24, 14, size - 24, size - 34), fill=(255, 220, 95, 105))
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(radius=5)))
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
    draw_metallic_text(img, "SC", cx, 71, load_font(34), (255, 255, 240), (255, 215, 72), (125, 232, 255), (72, 22, 122, 255), (20, 6, 42, 255), 2, 5)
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


def verify_zero_edge_bleed(sheet: Image.Image, cols: int, rows: int, pad: int, label: str) -> None:
    cw, ch = sheet.width // cols, sheet.height // rows
    px = sheet.load()
    max_edge = 0
    for r in range(rows):
        for c in range(cols):
            x0, y0 = c * cw, r * ch
            for x in range(cw):
                for p in range(pad):
                    max_edge = max(max_edge, px[x0 + x, y0 + p][3], px[x0 + x, y0 + ch - 1 - p][3])
            for y in range(ch):
                for p in range(pad):
                    max_edge = max(max_edge, px[x0 + p, y0 + y][3], px[x0 + cw - 1 - p, y0 + y][3])
    assert max_edge == 0, f"{label}: edge alpha bleed detected ({max_edge}) within pad={pad}"


def save_sheet_and_data(eid: int, fw_x1: int, fh_x1: int, dx: int, dy: int, builder) -> None:
    cw, ch = fw_x1 * 4, fh_x1 * 4
    sheet_x4 = Image.new("RGBA", (cw * 4, ch * 2), (0, 0, 0, 0))
    for i in range(8):
        col = i % 4
        row = i // 4
        cell = builder(cw, ch, i)
        sheet_x4.paste(cell, (col * cw, row * ch))
    verify_zero_edge_bleed(sheet_x4, 4, 2, pad=10, label=f"#{eid}_x4")

    dat = encode_data_effect_8frame(fw_x1, fh_x1, dx, dy)
    for base in (ROOT / "data", ROOT / "New" / "data"):
        (base / "effdata").mkdir(parents=True, exist_ok=True)
        (base / "effdata" / f"DataEffect_{eid}").write_bytes(dat)
        for z in (4, 3, 2, 1):
            zdir = base / "effect" / f"x{z}"
            zdir.mkdir(parents=True, exist_ok=True)
            img = sheet_x4 if z == 4 else sheet_x4.resize((fw_x1 * 4 * z, fh_x1 * 2 * z), Image.Resampling.LANCZOS)
            if z < 4:
                # Re-assert strict zero border at lower zooms after Lanczos resampling
                zw, zh = fw_x1 * z, fh_x1 * z
                zpad = max(2, z * 2)
                cleaned = Image.new("RGBA", img.size, (0, 0, 0, 0))
                for i in range(8):
                    c, r = i % 4, i // 4
                    sub = img.crop((c * zw, r * zh, (c + 1) * zw, (r + 1) * zh))
                    cleaned.paste(enforce_safe_border(sub, pad=zpad), (c * zw, r * zh))
                img = cleaned
            img.save(zdir / f"ImgEffect_{eid}.png", "PNG")
    print(f"Badge #{eid}: DataEffect={len(dat)}B sheet_x4={sheet_x4.size} frame_x1=({fw_x1}x{fh_x1}) ZERO_BLEED_OK")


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
    save_sheet_and_data(324, 62, 42, -31, -42, build_badge_324_frame)
    save_sheet_and_data(325, 63, 48, -31, -48, build_badge_325_frame)
    save_icon(31863, build_icon_31863(128))
    save_icon(31864, build_icon_31864(128))


if __name__ == "__main__":
    main()
