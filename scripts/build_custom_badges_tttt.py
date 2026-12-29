# -*- coding: utf-8 -*-
"""Generate 2 custom animated NRO titles (Danh Hieu):
- #324: "Tra Thu Tuoi Tho" (item #2000, icon #31863, data_badges #51)
  x1 frame: 76x22, 2x2 sheet -> x1=152x44, x2=304x88, x3=456x132, x4=608x176
- #325: "Sieu Cap Tra Thu Tuoi Tho" (item #2001, icon #31864, data_badges #52)
  x1 frame: 96x26, 2x2 sheet -> x1=192x52, x2=384x104, x3=576x156, x4=768x208

Outputs to BOTH data/ and New/data/:
- effdata/DataEffect_324, DataEffect_325
- effect/x{1..4}/ImgEffect_324.png, ImgEffect_325.png
- icon/x{1..4}/31863.png, 31864.png
"""
from __future__ import annotations

import math
import pathlib
import struct
from typing import Tuple

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = pathlib.Path(__file__).resolve().parents[1]
FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\segoeuib.ttf")
if not FONT_BOLD.exists():
    FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\arialbd.ttf")


def load_font(size: int) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONT_BOLD), size)


def draw_star4(draw: ImageDraw.ImageDraw, cx: float, cy: float, r_outer: float, r_inner: float, fill: Tuple[int, ...]) -> None:
    pts = []
    for i in range(8):
        ang = -math.pi / 2 + i * math.pi / 4
        r = r_outer if i % 2 == 0 else r_inner
        pts.append((cx + math.cos(ang) * r, cy + math.sin(ang) * r))
    draw.polygon(pts, fill=fill)


def draw_star5(draw: ImageDraw.ImageDraw, cx: float, cy: float, r_outer: float, r_inner: float, fill: Tuple[int, ...]) -> None:
    pts = []
    for i in range(10):
        ang = -math.pi / 2 + i * math.pi / 5
        r = r_outer if i % 2 == 0 else r_inner
        pts.append((cx + math.cos(ang) * r, cy + math.sin(ang) * r))
    draw.polygon(pts, fill=fill)


def vertical_gradient_mask(w: int, h: int, top: Tuple[int, int, int], mid: Tuple[int, int, int], bot: Tuple[int, int, int]) -> Image.Image:
    grad = Image.new("RGBA", (w, h))
    px = grad.load()
    for y in range(h):
        t = y / max(1, h - 1)
        if t < 0.5:
            u = t * 2.0
            r = int(top[0] + (mid[0] - top[0]) * u)
            g = int(top[1] + (mid[1] - top[1]) * u)
            b = int(top[2] + (mid[2] - top[2]) * u)
        else:
            u = (t - 0.5) * 2.0
            r = int(mid[0] + (bot[0] - mid[0]) * u)
            g = int(mid[1] + (bot[1] - mid[1]) * u)
            b = int(mid[2] + (bot[2] - mid[2]) * u)
        for x in range(w):
            px[x, y] = (r, g, b, 255)
    return grad


def fit_text_font(draw: ImageDraw.ImageDraw, text: str, max_w: int, start_size: int) -> ImageFont.FreeTypeFont:
    sz = start_size
    while sz > 12:
        f = load_font(sz)
        bb = draw.textbbox((0, 0), text, font=f)
        if (bb[2] - bb[0]) <= max_w:
            return f
        sz -= 1
    return load_font(12)


def draw_gradient_text(
    base: Image.Image,
    text: str,
    cx: int,
    cy: int,
    font: ImageFont.FreeTypeFont,
    top_col: Tuple[int, int, int],
    bot_col: Tuple[int, int, int],
    outline_col: Tuple[int, int, int, int],
    stroke_w: int = 3,
    glow_col: Tuple[int, int, int, int] | None = None,
) -> None:
    tmp_draw = ImageDraw.Draw(base)
    bb = tmp_draw.textbbox((0, 0), text, font=font, stroke_width=stroke_w)
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    tx = int(cx - tw / 2 - bb[0])
    ty = int(cy - th / 2 - bb[1])

    if glow_col is not None:
        glow = Image.new("RGBA", base.size, (0, 0, 0, 0))
        gd = ImageDraw.Draw(glow)
        gd.text((tx, ty), text, font=font, fill=glow_col, stroke_width=stroke_w + 2, stroke_fill=glow_col)
        glow = glow.filter(ImageFilter.GaussianBlur(radius=3))
        base.alpha_composite(glow)

    # Drop shadow + solid dark outline
    sd = ImageDraw.Draw(base)
    sd.text((tx, ty + 2), text, font=font, fill=(10, 5, 5, 210), stroke_width=stroke_w, stroke_fill=(10, 5, 5, 210))
    sd.text((tx, ty), text, font=font, fill=outline_col, stroke_width=stroke_w, stroke_fill=outline_col)

    # Gradient fill masked to glyphs
    mask = Image.new("L", base.size, 0)
    md = ImageDraw.Draw(mask)
    md.text((tx, ty), text, font=font, fill=255)
    grad = vertical_gradient_mask(base.width, base.height, top_col, (
        (top_col[0] + bot_col[0]) // 2,
        (top_col[1] + bot_col[1]) // 2,
        (top_col[2] + bot_col[2]) // 2,
    ), bot_col)
    base.paste(grad, (0, 0), mask)


def draw_dragon_ball(canvas: Image.Image, cx: int, cy: int, r: int, pulse: float = 1.0) -> None:
    glow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gr = int(r * (1.55 + 0.25 * pulse))
    gd.ellipse((cx - gr, cy - gr, cx + gr, cy + gr), fill=(255, 210, 60, int(110 + 55 * pulse)))
    glow = glow.filter(ImageFilter.GaussianBlur(radius=3))
    canvas.alpha_composite(glow)

    d = ImageDraw.Draw(canvas)
    d.ellipse((cx - r - 2, cy - r - 2, cx + r + 2, cy + r + 2), fill=(110, 45, 5, 255))
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=(255, 165, 15, 255))
    d.ellipse((cx - r + 2, cy - r + 2, cx + r - 3, cy + r - 3), fill=(255, 210, 45, 255))
    # Highlight crescent
    d.ellipse((cx - r // 2 - 2, cy - r // 2 - 2, cx + 1, cy + 1), fill=(255, 250, 215, 210))
    # 4 mini crimson stars
    sr = max(2.2, r * 0.22)
    off = r * 0.34
    for sx, sy in [(cx - off, cy - off * 0.7), (cx + off, cy - off * 0.7), (cx - off, cy + off * 0.7), (cx + off, cy + off * 0.7)]:
        draw_star5(d, sx, sy, sr, sr * 0.45, (215, 35, 20, 255))


def apply_gleam(canvas: Image.Image, box_mask: Image.Image, pos_ratio: float, alpha: int = 120) -> None:
    w, h = canvas.size
    gleam = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    gd = ImageDraw.Draw(gleam)
    x_center = int(-40 + pos_ratio * (w + 80))
    bw = 30
    gd.polygon([
        (x_center - bw, h),
        (x_center + bw, h),
        (x_center + bw + 44, 0),
        (x_center - bw + 44, 0),
    ], fill=(255, 252, 220, alpha))
    gd.polygon([
        (x_center - bw // 3, h),
        (x_center + bw // 3, h),
        (x_center + bw // 3 + 44, 0),
        (x_center - bw // 3 + 44, 0),
    ], fill=(255, 255, 255, min(220, alpha + 70)))
    gleam = gleam.filter(ImageFilter.GaussianBlur(radius=4))
    empty = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    clipped = Image.composite(gleam, empty, box_mask)
    canvas.alpha_composite(clipped)


def build_badge_324_frame(cell_w: int, cell_h: int, frame_idx: int) -> Image.Image:
    """'Tra Thu Tuoi Tho' — Crimson/Gold metallic plaque + 4-star dragon ball + sweep gleam."""
    img = Image.new("RGBA", (cell_w, cell_h), (0, 0, 0, 0))
    px, py_top, py_bot = 14, 18, cell_h - 6
    rect = (px, py_top, cell_w - px, py_bot)
    rad = 14

    # Soft outer golden-red glow
    pulse = 0.5 + 0.5 * math.sin(frame_idx * math.pi / 2)
    glow = Image.new("RGBA", (cell_w, cell_h), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.rounded_rectangle((px - 3, py_top - 3, cell_w - px + 3, py_bot + 3), radius=rad + 3, fill=(255, 110, 20, int(90 + 45 * pulse)))
    glow = glow.filter(ImageFilter.GaussianBlur(radius=4))
    img.alpha_composite(glow)

    d = ImageDraw.Draw(img)
    # Dark outer rim
    d.rounded_rectangle((px - 2, py_top - 2, cell_w - px + 2, py_bot + 2), radius=rad + 2, fill=(75, 22, 8, 255))
    # Gold outer frame
    d.rounded_rectangle(rect, radius=rad, fill=(245, 190, 58, 255))
    # Inner bevel
    inner = (px + 4, py_top + 4, cell_w - px - 4, py_bot - 4)
    d.rounded_rectangle(inner, radius=rad - 3, fill=(130, 30, 12, 255))

    # Crimson-to-burnt-orange gradient fill inside plaque
    mask = Image.new("L", (cell_w, cell_h), 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle((px + 6, py_top + 6, cell_w - px - 6, py_bot - 6), radius=rad - 5, fill=255)
    grad = vertical_gradient_mask(cell_w, cell_h, (220, 48, 32), (165, 18, 24), (110, 10, 16))
    img.paste(grad, (0, 0), mask)

    # Top gloss band
    gloss = Image.new("RGBA", (cell_w, cell_h), (0, 0, 0, 0))
    gld = ImageDraw.Draw(gloss)
    gld.rounded_rectangle((px + 9, py_top + 8, cell_w - px - 9, (py_top + py_bot) // 2), radius=6, fill=(255, 220, 175, 52))
    img.alpha_composite(gloss)

    # Animated diagonal gleam across plaque
    gleam_pos = [0.16, 0.44, 0.72, 0.94][frame_idx]
    apply_gleam(img, mask, gleam_pos, alpha=110)

    # Small side corner gold rivets
    d = ImageDraw.Draw(img)
    cy_mid = (py_top + py_bot) // 2
    for rx in [px + 12, cell_w - px - 12]:
        d.ellipse((rx - 3, cy_mid - 3, rx + 3, cy_mid + 3), fill=(255, 232, 120, 255), outline=(110, 50, 8, 255), width=1)

    # Vietnamese title text
    text = "Trả Thù Tuổi Thơ"
    font = fit_text_font(d, text, cell_w - 64, 34)
    draw_gradient_text(
        img,
        text,
        cx=cell_w // 2,
        cy=(py_top + py_bot) // 2 + 2,
        font=font,
        top_col=(255, 252, 215),
        bot_col=(255, 198, 52),
        outline_col=(72, 14, 10, 255),
        stroke_w=3,
        glow_col=(255, 145, 25, 120),
    )

    # Top centered 4-star dragon ball crest + mini wing accents
    cx = cell_w // 2
    cy_crest = py_top - 2
    d = ImageDraw.Draw(img)
    for side in (-1, 1):
        d.polygon([
            (cx + side * 12, cy_crest + 2),
            (cx + side * 28, cy_crest - 8),
            (cx + side * 22, cy_crest + 6),
        ], fill=(255, 210, 72, 255), outline=(120, 52, 8, 255))
    draw_dragon_ball(img, cx, cy_crest, 11, pulse=pulse)

    # Animated border sparkles (4 positions cycling across frames)
    sparkles = [
        (px + 20, py_top + 6, 8),
        (cell_w - px - 22, py_bot - 8, 7),
        (px + 42, py_bot - 6, 6),
        (cell_w - px - 46, py_top + 5, 8),
    ]
    d = ImageDraw.Draw(img)
    for i, (sx, sy, sr) in enumerate(sparkles):
        phase = (i + frame_idx) % 4
        if phase in (0, 2):
            scale = 1.0 if phase == 0 else 0.65
            draw_star4(d, sx, sy, sr * scale, sr * scale * 0.28, (255, 252, 210, 255))
    return img


def build_badge_325_frame(cell_w: int, cell_h: int, frame_idx: int) -> Image.Image:
    """'Sieu Cap Tra Thu Tuoi Tho' — Royal Cosmic Purple/Platinum/Gold winged crown banner."""
    img = Image.new("RGBA", (cell_w, cell_h), (0, 0, 0, 0))
    px, py_top, py_bot = 28, 24, cell_h - 8
    rect = (px, py_top, cell_w - px, py_bot)
    rad = 16
    pulse = 0.5 + 0.5 * math.sin(frame_idx * math.pi / 2)
    cy_mid = (py_top + py_bot) // 2

    # Aura halo behind entire winged badge
    halo = Image.new("RGBA", (cell_w, cell_h), (0, 0, 0, 0))
    hd = ImageDraw.Draw(halo)
    hd.rounded_rectangle((px - 10, py_top - 6, cell_w - px + 10, py_bot + 6), radius=rad + 8, fill=(140, 82, 255, int(95 + 55 * pulse)))
    hd.ellipse((cell_w // 2 - 46, py_top - 22, cell_w // 2 + 46, py_top + 18), fill=(255, 220, 85, int(95 + 55 * pulse)))
    halo = halo.filter(ImageFilter.GaussianBlur(radius=6))
    img.alpha_composite(halo)

    # Energy wings flanking left and right
    d = ImageDraw.Draw(img)
    wing_col_outer = (255, 220, 95, 255) if frame_idx % 2 == 0 else (195, 245, 255, 255)
    wing_col_inner = (155, 95, 255, 255) if frame_idx % 2 == 0 else (255, 195, 70, 255)
    for side in (-1, 1):
        bx = px + 6 if side == -1 else cell_w - px - 6
        # Upper feather
        d.polygon([
            (bx, cy_mid - 14),
            (bx + side * 24, cy_mid - 26 - int(3 * pulse)),
            (bx + side * 14, cy_mid - 4),
        ], fill=wing_col_outer, outline=(52, 24, 92, 255))
        # Mid feather
        d.polygon([
            (bx, cy_mid - 4),
            (bx + side * 26, cy_mid - 4),
            (bx + side * 12, cy_mid + 8),
        ], fill=wing_col_inner, outline=(52, 24, 92, 255))
        # Lower feather
        d.polygon([
            (bx, cy_mid + 6),
            (bx + side * 18, cy_mid + 16),
            (bx + side * 6, cy_mid + 18),
        ], fill=wing_col_outer, outline=(52, 24, 92, 255))

    # Dark cosmic outer border + platinum/gold double bevel
    d.rounded_rectangle((px - 3, py_top - 3, cell_w - px + 3, py_bot + 3), radius=rad + 3, fill=(28, 12, 54, 255))
    d.rounded_rectangle(rect, radius=rad, fill=(255, 215, 88, 255))
    d.rounded_rectangle((px + 3, py_top + 3, cell_w - px - 3, py_bot - 3), radius=rad - 2, fill=(235, 242, 255, 255))
    d.rounded_rectangle((px + 5, py_top + 5, cell_w - px - 5, py_bot - 5), radius=rad - 4, fill=(66, 26, 125, 255))

    # Royal cosmic indigo -> deep violet -> obsidian gradient
    mask = Image.new("L", (cell_w, cell_h), 0)
    md = ImageDraw.Draw(mask)
    md.rounded_rectangle((px + 7, py_top + 7, cell_w - px - 7, py_bot - 7), radius=rad - 5, fill=255)
    grad = vertical_gradient_mask(cell_w, cell_h, (98, 42, 196), (48, 20, 108), (18, 10, 48))
    img.paste(grad, (0, 0), mask)

    # Subtle cyan cosmic sheen top band
    sheen = Image.new("RGBA", (cell_w, cell_h), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sheen)
    sd.rounded_rectangle((px + 10, py_top + 9, cell_w - px - 10, cy_mid - 1), radius=8, fill=(135, 225, 255, 58))
    img.alpha_composite(sheen)

    # Animated prismatic/gold energy wave gleam
    gleam_pos = [0.12, 0.38, 0.66, 0.92][frame_idx]
    apply_gleam(img, mask, gleam_pos, alpha=145)

    # Crisp gold-white Vietnamese title text
    d = ImageDraw.Draw(img)
    text = "Siêu Cấp Trả Thù Tuổi Thơ"
    font = fit_text_font(d, text, cell_w - 86, 28)
    draw_gradient_text(
        img,
        text,
        cx=cell_w // 2,
        cy=cy_mid + 1,
        font=font,
        top_col=(255, 255, 240),
        bot_col=(255, 210, 72),
        outline_col=(26, 8, 52, 255),
        stroke_w=3,
        glow_col=(115, 215, 255, 130),
    )

    # Top radiant golden crown + diamond gem
    cx = cell_w // 2
    cy_c = py_top - 1
    d = ImageDraw.Draw(img)
    crown_pts = [
        (cx - 24, cy_c + 4),
        (cx - 28, cy_c - 10),
        (cx - 12, cy_c - 3),
        (cx, cy_c - 19),
        (cx + 12, cy_c - 3),
        (cx + 28, cy_c - 10),
        (cx + 24, cy_c + 4),
    ]
    d.polygon(crown_pts, fill=(255, 215, 65, 255), outline=(72, 32, 8, 255))
    # Diamond center gem on crown
    gem_col = (120, 245, 255, 255) if frame_idx % 2 == 0 else (255, 120, 210, 255)
    d.polygon([(cx, cy_c - 13), (cx + 6, cy_c - 5), (cx, cy_c + 1), (cx - 6, cy_c - 5)], fill=gem_col, outline=(255, 255, 255, 255))
    # Small orbs on crown tips
    for ox, oy in [(cx - 28, cy_c - 10), (cx, cy_c - 19), (cx + 28, cy_c - 10)]:
        d.ellipse((ox - 3, oy - 3, ox + 3, oy + 3), fill=(255, 252, 210, 255))

    # Cosmic star glints cycling across 4 frames
    stars = [
        (px + 22, py_top + 6, 10),
        (cell_w - px - 22, py_top + 8, 9),
        (px + 68, py_bot - 6, 8),
        (cell_w - px - 68, py_bot - 6, 8),
        (cx - 58, py_top - 2, 7),
        (cx + 58, py_top - 2, 7),
    ]
    for i, (sx, sy, sr) in enumerate(stars):
        ph = (i + frame_idx) % 4
        if ph in (0, 2):
            col = (255, 252, 210, 255) if ph == 0 else (175, 245, 255, 255)
            sc = 1.05 if ph == 0 else 0.72
            draw_star4(d, sx, sy, sr * sc, sr * sc * 0.26, col)
    return img


def build_icon_31863(size: int = 128) -> Image.Image:
    """Icon #31863: Fiery crimson-gold medal + 4-star dragon ball + 'TT' badge."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx = cy = size // 2

    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((10, 10, size - 10, size - 10), fill=(255, 130, 25, 120))
    glow = glow.filter(ImageFilter.GaussianBlur(radius=6))
    img.alpha_composite(glow)

    d = ImageDraw.Draw(img)
    # Ribbon tails below medal
    d.polygon([(cx - 26, cy + 28), (cx - 10, cy + 28), (cx - 20, size - 6), (cx - 34, size - 14)], fill=(195, 28, 22, 255), outline=(72, 18, 10, 255))
    d.polygon([(cx + 10, cy + 28), (cx + 26, cy + 28), (cx + 34, size - 14), (cx + 20, size - 6)], fill=(195, 28, 22, 255), outline=(72, 18, 10, 255))

    # Medal rim
    d.ellipse((16, 12, size - 16, size - 20), fill=(72, 22, 8, 255))
    d.ellipse((20, 16, size - 20, size - 24), fill=(255, 204, 62, 255))
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((28, 24, size - 28, size - 32), fill=255)
    img.paste(vertical_gradient_mask(size, size, (235, 58, 30), (168, 18, 20), (105, 8, 14)), (0, 0), mask)

    draw_dragon_ball(img, cx, 46, 20, pulse=0.8)
    draw_gradient_text(
        img, "TT", cx=cx, cy=79, font=load_font(30),
        top_col=(255, 255, 225), bot_col=(255, 198, 45),
        outline_col=(72, 12, 10, 255), stroke_w=3,
    )
    draw_star4(ImageDraw.Draw(img), 94, 24, 11, 3, (255, 250, 205, 255))
    return img


def build_icon_31864(size: int = 128) -> Image.Image:
    """Icon #31864: Cosmic royal purple-platinum-gold winged crown emblem + 'SC' badge."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    cx = size // 2

    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((6, 10, size - 6, size - 10), fill=(155, 92, 255, 145))
    gd.ellipse((24, 14, size - 24, size - 34), fill=(255, 220, 95, 100))
    glow = glow.filter(ImageFilter.GaussianBlur(radius=6))
    img.alpha_composite(glow)

    d = ImageDraw.Draw(img)
    # Winged crest sides
    for side in (-1, 1):
        d.polygon([
            (cx + side * 34, 54),
            (cx + side * 59, 34),
            (cx + side * 50, 62),
        ], fill=(255, 222, 95, 255), outline=(45, 20, 82, 255))
        d.polygon([
            (cx + side * 32, 64),
            (cx + side * 54, 68),
            (cx + side * 36, 86),
        ], fill=(140, 232, 255, 255), outline=(45, 20, 82, 255))

    # Royal shield/medal
    d.ellipse((18, 22, size - 18, size - 14), fill=(28, 12, 54, 255))
    d.ellipse((22, 26, size - 22, size - 18), fill=(255, 215, 82, 255))
    d.ellipse((27, 31, size - 27, size - 23), fill=(232, 240, 255, 255))
    mask = Image.new("L", (size, size), 0)
    ImageDraw.Draw(mask).ellipse((31, 35, size - 31, size - 27), fill=255)
    img.paste(vertical_gradient_mask(size, size, (112, 48, 215), (52, 20, 118), (18, 10, 48)), (0, 0), mask)

    # Golden crown resting on top
    crown_pts = [
        (cx - 28, 36), (cx - 33, 16), (cx - 14, 26),
        (cx, 6),
        (cx + 14, 26), (cx + 33, 16), (cx + 28, 36),
    ]
    d = ImageDraw.Draw(img)
    d.polygon(crown_pts, fill=(255, 218, 72, 255), outline=(72, 32, 8, 255))
    d.polygon([(cx, 15), (cx + 7, 25), (cx, 33), (cx - 7, 25)], fill=(125, 248, 255, 255), outline=(255, 255, 255, 255))

    draw_gradient_text(
        img, "SC", cx=cx, cy=71, font=load_font(34),
        top_col=(255, 255, 240), bot_col=(255, 208, 68),
        outline_col=(24, 8, 50, 255), stroke_w=3,
        glow_col=(125, 225, 255, 130),
    )
    draw_star4(ImageDraw.Draw(img), 24, 22, 10, 2.8, (185, 248, 255, 255))
    draw_star4(ImageDraw.Draw(img), 104, 22, 10, 2.8, (255, 250, 210, 255))
    return img


def encode_data_effect_4frame(frame_w_x1: int, frame_h_x1: int, dx: int, dy: int) -> bytes:
    """Matches DataEffect_247 binary format exactly:
    n_img=4 (2x2 grid), n_frames=4 (1 part/frame), arr_len=16 [0,0,0,0..3,3,3,3], trailer 00 00.
    """
    out = bytearray()
    out.append(4)  # n_img
    coords = [
        (0, 0, 0),
        (1, frame_w_x1, 0),
        (2, 0, frame_h_x1),
        (3, frame_w_x1, frame_h_x1),
    ]
    for iid, x, y in coords:
        out.extend(struct.pack(">BBBBB", iid, x, y, frame_w_x1, frame_h_x1))
    out.extend(struct.pack(">h", 4))  # n_frames
    for iid in range(4):
        out.append(1)  # n_parts
        out.extend(struct.pack(">hhB", dx, dy, iid))
    arr = [0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3]
    out.extend(struct.pack(">h", len(arr)))
    for v in arr:
        out.extend(struct.pack(">h", v))
    out.extend(b"\x00\x00")
    return bytes(out)


def save_sheet_and_data(eid: int, frame_w_x1: int, frame_h_x1: int, dx: int, dy: int, builder) -> None:
    cell_w_x4, cell_h_x4 = frame_w_x1 * 4, frame_h_x1 * 4
    sheet_x4 = Image.new("RGBA", (cell_w_x4 * 2, cell_h_x4 * 2), (0, 0, 0, 0))
    positions = [(0, 0), (cell_w_x4, 0), (0, cell_h_x4), (cell_w_x4, cell_h_x4)]
    for i, (px, py) in enumerate(positions):
        sheet_x4.paste(builder(cell_w_x4, cell_h_x4, i), (px, py))

    dat = encode_data_effect_4frame(frame_w_x1, frame_h_x1, dx, dy)
    for base in (ROOT / "data", ROOT / "New" / "data"):
        effdata_dir = base / "effdata"
        effdata_dir.mkdir(parents=True, exist_ok=True)
        (effdata_dir / f"DataEffect_{eid}").write_bytes(dat)
        for zoom in (4, 3, 2, 1):
            zdir = base / "effect" / f"x{zoom}"
            zdir.mkdir(parents=True, exist_ok=True)
            img = sheet_x4 if zoom == 4 else sheet_x4.resize(
                (frame_w_x1 * 2 * zoom, frame_h_x1 * 2 * zoom),
                Image.Resampling.LANCZOS,
            )
            img.save(zdir / f"ImgEffect_{eid}.png", "PNG")
    print(f"Badge #{eid}: DataEffect={len(dat)}B sheet_x4={sheet_x4.size} frame_x1=({frame_w_x1}x{frame_h_x1})")


def save_icon(icon_id: int, img_x4: Image.Image) -> None:
    for base in (ROOT / "data", ROOT / "New" / "data"):
        for zoom in (4, 3, 2, 1):
            zdir = base / "icon" / f"x{zoom}"
            zdir.mkdir(parents=True, exist_ok=True)
            sz = 32 * zoom
            img = img_x4 if zoom == 4 else img_x4.resize((sz, sz), Image.Resampling.LANCZOS)
            img.save(zdir / f"{icon_id}.png", "PNG")
    print(f"Icon #{icon_id}: saved x1..x4 to data/ and New/data/")


def main() -> None:
    save_sheet_and_data(324, 76, 22, -38, -22, build_badge_324_frame)
    save_sheet_and_data(325, 96, 26, -48, -26, build_badge_325_frame)
    save_icon(31863, build_icon_31863(128))
    save_icon(31864, build_icon_31864(128))


if __name__ == "__main__":
    main()
