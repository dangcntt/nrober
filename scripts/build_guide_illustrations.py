# -*- coding: utf-8 -*-
"""Build 6 publication-grade 1200x640 PNG guide infographics for web/images/guides/.

Uses ONLY real in-game icons (New/data/icon/x4 -> x2 -> x1 -> IconNew/) and real
3-layer aura frame-4 sprites (data/effect/x2/ImgEffect_{305..314,285..294,295..304}.png).
Every number, ID, cost, map, NPC, and rate matches the verified fact sheets in scratch/.
"""

import glob
import math
import os
import sys
from pathlib import Path
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "web" / "images" / "guides"
OUT_DIR.mkdir(parents=True, exist_ok=True)

W, H = 1200, 640
FONT_BOLD = (
    r"C:\Windows\Fonts\segoeuib.ttf",
    r"C:\Windows\Fonts\arialbd.ttf",
    "/System/Library/Fonts/Supplemental/Arial Bold.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf",
)
FONT_REG = (
    r"C:\Windows\Fonts\segoeui.ttf",
    r"C:\Windows\Fonts\arial.ttf",
    "/System/Library/Fonts/Supplemental/Arial.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
)
FONT_LIGHT = (
    r"C:\Windows\Fonts\segoeuisl.ttf",
    r"C:\Windows\Fonts\segoeui.ttf",
    r"C:\Windows\Fonts\arial.ttf",
    "/System/Library/Fonts/Supplemental/Arial.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
    "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
)

# Palette — Warm Dragon Ball RPG dark slate-wood + gold accent
BG_TOP = (24, 18, 16)
BG_BOT = (40, 26, 18)
GOLD = (255, 212, 128)
GOLD_SOFT = (255, 212, 128, 72)
GOLD_BRIGHT = (255, 232, 178)
CREAM = (248, 241, 229)
MUTED = (205, 191, 172)
DIM = (158, 144, 128)
CARD_FILL = (255, 248, 234, 17)
CARD_FILL_STRONG = (255, 248, 234, 24)
CARD_INNER = (12, 9, 8, 96)

ORANGE = (249, 115, 22)
AMBER = (245, 158, 11)
EMERALD = (52, 211, 153)
SKY = (56, 189, 248)
VIOLET = (192, 132, 252)
ROSE = (251, 113, 133)

LOADED_ICONS = {}  # icon_id -> resolved relative path
ICON_INDEX_CACHE = None


def fnt(path, size: int) -> ImageFont.FreeTypeFont:
    candidates = path if isinstance(path, (tuple, list)) else (path,)
    for fp in candidates:
        try:
            return ImageFont.truetype(fp, size)
        except Exception:
            pass
    try:
        return ImageFont.load_default(size=size)
    except TypeError:
        return ImageFont.load_default()


def rgba(color, alpha=255):
    if len(color) == 4:
        return color
    return (color[0], color[1], color[2], alpha)


def build_icon_fallback_index():
    global ICON_INDEX_CACHE
    if ICON_INDEX_CACHE is not None:
        return ICON_INDEX_CACHE
    idx = {}
    icon_new = ROOT / "IconNew"
    if icon_new.exists():
        for p in icon_new.rglob("*.png"):
            if p.stem.isdigit():
                idx[int(p.stem)] = p
    ICON_INDEX_CACHE = idx
    return idx


def resolve_icon_path(icon_id: int) -> Path:
    for rel in (
        f"New/data/icon/x4/{icon_id}.png",
        f"New/data/icon/x2/{icon_id}.png",
        f"New/data/icon/x1/{icon_id}.png",
    ):
        p = ROOT / rel
        if p.exists():
            return p
    idx = build_icon_fallback_index()
    if icon_id in idx:
        return idx[icon_id]
    raise FileNotFoundError(f"Icon ID {icon_id} not found in New/data/icon or IconNew")


def load_icon(icon_id: int, max_size: int) -> Image.Image:
    p = resolve_icon_path(icon_id)
    LOADED_ICONS[icon_id] = str(p.relative_to(ROOT)).replace("\\", "/")
    im = Image.open(p).convert("RGBA")
    # Trim excessive transparent padding if any
    bbox = im.getbbox()
    if bbox:
        im = im.crop(bbox)
    w, h = im.size
    scale = min(max_size / max(1, w), max_size / max(1, h))
    nw, nh = max(1, int(round(w * scale))), max(1, int(round(h * scale)))
    # Pixel art looks cleaner with LANCZOS downscale, BICUBIC slight upscale
    resample = Image.LANCZOS if scale <= 1.0 else Image.NEAREST if scale >= 1.8 else Image.BICUBIC
    return im.resize((nw, nh), resample)


def paste_icon_badge(
    canvas: Image.Image,
    icon_id: int,
    cx: int,
    cy: int,
    box_size: int = 44,
    accent=GOLD,
    radius: int = 9,
    pad: int = 5,
    bg_alpha: int = 128,
):
    overlay = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    od = ImageDraw.Draw(overlay)
    x0, y0 = cx - box_size // 2, cy - box_size // 2
    x1, y1 = x0 + box_size, y0 + box_size
    od.rounded_rectangle(
        (x0, y0, x1, y1),
        radius=radius,
        fill=(14, 10, 9, bg_alpha),
        outline=rgba(accent, 115),
        width=1,
    )
    canvas.alpha_composite(overlay)
    ic = load_icon(icon_id, box_size - pad * 2)
    canvas.alpha_composite(ic, (cx - ic.width // 2, cy - ic.height // 2))


def make_base_canvas(accent_glow=AMBER) -> Image.Image:
    base = Image.new("RGBA", (W, H), BG_TOP + (255,))
    # Smooth vertical gradient
    px = base.load()
    for y in range(H):
        t = y / (H - 1)
        r = int(BG_TOP[0] + (BG_BOT[0] - BG_TOP[0]) * t)
        g = int(BG_TOP[1] + (BG_BOT[1] - BG_TOP[1]) * t)
        b = int(BG_TOP[2] + (BG_BOT[2] - BG_TOP[2]) * t)
        for x in range(W):
            px[x, y] = (r, g, b, 255)

    # Subtle golden radial glow top-left & warm glow bottom-right
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((-200, -260, 760, 340), fill=rgba(GOLD, 32))
    gd.ellipse((700, 330, 1400, 820), fill=rgba(accent_glow, 22))
    glow = glow.filter(ImageFilter.GaussianBlur(90))
    base.alpha_composite(glow)

    # Subtle dot texture
    dots = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    dd = ImageDraw.Draw(dots)
    for y in range(18, H, 28):
        for x in range(18, W, 28):
            dd.point((x, y), fill=(255, 224, 168, 12))
    base.alpha_composite(dots)

    # Outer crisp subtle frame border
    frame = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    fd = ImageDraw.Draw(frame)
    fd.rounded_rectangle((8, 8, W - 9, H - 9), radius=14, outline=(255, 212, 128, 42), width=1)
    base.alpha_composite(frame)
    return base


def draw_header_and_footer(
    canvas: Image.Image,
    kicker: str,
    title: str,
    subtitle: str,
    badge_text: str,
    badge_accent=GOLD,
    left_note: str = "",
):
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)

    # Top accent line
    d.line((28, 92, W - 28, 92), fill=(255, 212, 128, 65), width=1)
    # Small gold bar beside kicker
    d.rounded_rectangle((28, 22, 32, 36), radius=2, fill=rgba(badge_accent, 235))
    d.text((40, 20), kicker.upper(), font=fnt(FONT_BOLD, 11), fill=rgba(badge_accent, 230))
    d.text((28, 34), title, font=fnt(FONT_BOLD, 28), fill=rgba(GOLD, 255))
    d.text((28, 69), subtitle, font=fnt(FONT_LIGHT, 13), fill=rgba(MUTED, 240))

    # Right header pill badge
    bf = fnt(FONT_BOLD, 12)
    bb = d.textbbox((0, 0), badge_text, font=bf)
    bw = bb[2] - bb[0] + 26
    bh = 28
    bx1 = W - 28
    bx0 = bx1 - bw
    by0 = 31
    d.rounded_rectangle(
        (bx0, by0, bx1, by0 + bh),
        radius=14,
        fill=rgba(badge_accent, 34),
        outline=rgba(badge_accent, 145),
        width=1,
    )
    d.text((bx0 + 13, by0 + 6), badge_text, font=bf, fill=rgba(GOLD_BRIGHT, 255))

    # Footer bar
    d.line((28, H - 30, W - 28, H - 30), fill=(255, 212, 128, 36), width=1)
    if left_note:
        d.text((28, H - 23), left_note, font=fnt(FONT_LIGHT, 10), fill=rgba(DIM, 225))
    wm = "Trả Thù Tuổi Thơ  ·  Cẩm Nang Minh Họa Chính Thức"
    wf = fnt(FONT_BOLD, 10)
    wbb = d.textbbox((0, 0), wm, font=wf)
    d.text((W - 28 - (wbb[2] - wbb[0]), H - 23), wm, font=wf, fill=rgba(GOLD, 185))

    canvas.alpha_composite(ov)


def draw_card(
    canvas: Image.Image,
    box,
    accent=GOLD,
    radius=12,
    fill=CARD_FILL,
    border_alpha=72,
    top_bar=True,
    tint_alpha=0,
):
    x0, y0, x1, y1 = box
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    d.rounded_rectangle((x0, y0, x1, y1), radius=radius, fill=fill, outline=rgba(GOLD, border_alpha), width=1)
    if tint_alpha > 0:
        d.rounded_rectangle((x0 + 1, y0 + 1, x1 - 1, y1 - 1), radius=radius - 1, fill=rgba(accent, tint_alpha))
    if top_bar:
        d.rounded_rectangle((x0 + 12, y0 + 1, x1 - 12, y0 + 4), radius=2, fill=rgba(accent, 215))
    canvas.alpha_composite(ov)


def draw_pill(
    canvas: Image.Image,
    x: int,
    y: int,
    text: str,
    accent=GOLD,
    font_size=10,
    pad_x=8,
    pad_y=3,
    fill_alpha=36,
    text_color=None,
):
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    font = fnt(FONT_BOLD, font_size)
    bb = d.textbbox((0, 0), text, font=font)
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    pw, ph = tw + pad_x * 2, th + pad_y * 2 + 2
    d.rounded_rectangle(
        (x, y, x + pw, y + ph),
        radius=ph // 2,
        fill=rgba(accent, fill_alpha),
        outline=rgba(accent, 140),
        width=1,
    )
    tc = text_color if text_color else rgba(GOLD_BRIGHT, 255)
    d.text((x + pad_x, y + pad_y - bb[1] + 1), text, font=font, fill=tc)
    canvas.alpha_composite(ov)
    return pw, ph


def wrap_lines(draw: ImageDraw.ImageDraw, text: str, font: ImageFont.FreeTypeFont, max_w: int):
    words = text.split()
    lines = []
    cur = ""
    for w in words:
        cand = w if not cur else cur + " " + w
        bb = draw.textbbox((0, 0), cand, font=font)
        if bb[2] - bb[0] <= max_w:
            cur = cand
        else:
            if cur:
                lines.append(cur)
            cur = w
    if cur:
        lines.append(cur)
    return lines


def draw_rich_bullets(
    canvas: Image.Image,
    x: int,
    y: int,
    max_w: int,
    max_y: int,
    items,
    accent=GOLD,
    font_size=11,
    line_gap=4,
    item_gap=5,
    tag="bullets",
):
    """items: list of (label_bold_optional, body_text) tuples."""
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    f_reg = fnt(FONT_REG, font_size)
    f_bold = fnt(FONT_BOLD, font_size)
    cy = y
    line_h = font_size + line_gap

    for label, body in items:
        dot_y = cy + font_size // 2 + 1
        d.ellipse((x, dot_y - 2, x + 5, dot_y + 3), fill=rgba(accent, 230))
        tx = x + 11
        avail = max_w - 11
        if label:
            full = f"{label} {body}".strip()
            lines = wrap_lines(d, full, f_reg, avail)
            for li, line in enumerate(lines):
                if li == 0 and line.startswith(label):
                    d.text((tx, cy), label, font=f_bold, fill=rgba(GOLD_BRIGHT, 255))
                    lw = d.textbbox((0, 0), label, font=f_bold)[2]
                    rest = line[len(label):]
                    d.text((tx + lw, cy), rest, font=f_reg, fill=rgba(CREAM, 238))
                elif li == 0:
                    # label slightly wider or split
                    d.text((tx, cy), line, font=f_reg, fill=rgba(CREAM, 238))
                else:
                    d.text((tx, cy), line, font=f_reg, fill=rgba(CREAM, 238))
                cy += line_h
        else:
            lines = wrap_lines(d, body, f_reg, avail)
            for line in lines:
                d.text((tx, cy), line, font=f_reg, fill=rgba(CREAM, 238))
                cy += line_h
        cy += item_gap

    if cy - item_gap > max_y:
        print(f"  [WARN OVERFLOW] {tag}: end_y={cy - item_gap} > max_y={max_y}")
    canvas.alpha_composite(ov)
    return cy


def draw_wrapped_text(
    canvas: Image.Image,
    x: int,
    y: int,
    max_w: int,
    text: str,
    font: ImageFont.FreeTypeFont,
    color=CREAM,
    line_gap=4,
    max_y=None,
    tag="text",
    align="left",
):
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    lines = wrap_lines(d, text, font, max_w)
    cy = y
    size = getattr(font, "size", 11)
    for line in lines:
        tw = d.textbbox((0, 0), line, font=font)[2]
        lx = x if align == "left" else x + (max_w - tw) // 2
        d.text((lx, cy), line, font=font, fill=rgba(color, 245))
        cy += size + line_gap
    if max_y is not None and cy - line_gap > max_y:
        print(f"  [WARN OVERFLOW] {tag}: end_y={cy - line_gap} > max_y={max_y}")
    canvas.alpha_composite(ov)
    return cy


def draw_arrow_chevron(canvas: Image.Image, cx: int, cy: int, color=GOLD, size=9):
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    pts = [
        (cx - size // 2, cy - size),
        (cx + size // 2, cy),
        (cx - size // 2, cy + size),
    ]
    d.line(pts, fill=rgba(color, 220), width=3, joint="curve")
    canvas.alpha_composite(ov)


def composite_aura_frame4(aura_id: int, size: int = 128) -> Image.Image:
    """Real 3-layer aura composition from data/effect/x2/ImgEffect_{ring,back,front}.png frame 4."""
    ring_id = aura_id + 20   # 305..314
    back_id = aura_id        # 285..294
    front_id = aura_id + 10  # 295..304
    base = Image.new("RGBA", (124, 126), (0, 0, 0, 0))
    for eid in (ring_id, back_id, front_id):
        p = ROOT / f"data/effect/x2/ImgEffect_{eid}.png"
        if not p.exists():
            raise FileNotFoundError(f"Missing aura sprite: {p}")
        sheet = Image.open(p).convert("RGBA")
        frame4 = sheet.crop((0, 126, 124, 252))
        base.alpha_composite(frame4)
    return base.resize((size, int(round(size * 126 / 124))), Image.LANCZOS)


# ============================================================================
# 1. guide_newbie_roadmap.png
# ============================================================================
def build_newbie_roadmap():
    c = make_base_canvas(EMERALD)
    draw_header_and_footer(
        c,
        kicker="Cẩm Nang Tân Thủ",
        title="LỘ TRÌNH TÂN THỦ: 0 SỨC MẠNH → PHÁ ĐẢO NHIỆM VỤ",
        subtitle="3 Hành tinh • Chuỗi 35 Nhiệm vụ chính đang mở (NV 0–35) • NV Phụ Bò Mộng • Thành Tích & Quà Tân Thủ 7 Ngày",
        badge_text="NV 0 → 35 • LIVE",
        badge_accent=EMERALD,
        left_note="Nguồn: PlayerDAO.java · TaskService.java · NewbieMentorService.java · event_config.properties (MAX_ACTIVE_MAIN_TASK=35)",
    )

    stages = [
        (
            "CHẶNG 1",
            "Khởi Tạo 3 Hành Tinh",
            "0 → 2K SM",
            EMERALD,
            [241, 1089, 930],
            [
                ("Trái Đất:", "Map 39/21/0 · HP 200, KI 100"),
                ("Namếc:", "Map 40/22/7 · HP 100, KI 200"),
                ("Xayda:", "Map 41/23/14 · SĐ gốc 15"),
                ("Khởi đầu:", "2K Vàng · 10K Ngọc · 2K SM"),
                ("Túi đồ:", "10× Đậu thần c5 (#63)"),
                ("Rương đồ:", "Rada c1 (#12) · Đậu lv1"),
                ("Kỹ năng:", "Mở sẵn chiêu đánh Lv1"),
            ],
        ),
        (
            "CHẶNG 2",
            "NV 0–12 · Làm Quen",
            "2K → 600K SM",
            SKY,
            [643, 737, 1087],
            [
                ("NV 0–3:", "Mộc nhân, 10 Đùi gà, Đứa bé"),
                ("NV 4–6:", "Thử thách riêng 3 hành tinh"),
                ("NV 7:", "16K SM + 75× Capsule (#193)"),
                ("NV 8:", "40K SM · Tìm NR 7 sao"),
                ("NV 9–10:", "Bái sư · 200K SM + Sách SK"),
                ("NV 11:", "Tăng sức mạnh tới 600K SM"),
                ("NV 12:", "Xin phép về báo Quy Lão"),
            ],
        ),
        (
            "CHẶNG 3",
            "NV 13–20 · Bang & TĐST",
            "600K → 600M SM",
            AMBER,
            [425, 932, 4028],
            [
                ("NV 13:", "Gia nhập / lập Bang hội"),
                ("NV 14–15:", "Quái bang (x2 nếu ≥2 TV/khu)"),
                ("NV 16:", "Tambourine, Drum, Akkuman"),
                ("NV 17:", "Gặp Cui tại map 19"),
                ("NV 18:", "Nappa 500 → Thằn lằn 100"),
                ("NV 19:", "Kuku · Mập Đầu Đinh · Rambo"),
                ("NV 20:", "600M SM · Tiểu Đội Sát Thủ"),
            ],
        ),
        (
            "CHẶNG 4",
            "NV 21–28 · Fide & Xên",
            "2B → 10B+ SM",
            ORANGE,
            [2759, 421, 4028],
            [
                ("NV 21:", "2B SM · Fide Đại Ca (3 pha)"),
                ("NV 22–24:", "Ca Lích · Android 19/20/13–15"),
                ("NV 25:", "Pic/Poc/KK (5M SM, 50 ngọc)"),
                ("NV 26:", "Xên BH (10M SM, 100 ngọc)"),
                ("NV 27:", "50× Capsule kì bí · SBH"),
                ("NV 28:", "Mabư (30M SM, 200 ngọc, 1 TV)"),
                ("Mở TV:", "Hoàn thành NV Fide / Xên"),
            ],
        ),
        (
            "CHẶNG 5",
            "NV 29–35 · Endgame",
            "20B → 110B SM",
            VIOLET,
            [4028, 932, 1088],
            [
                ("NV 29:", "20B · Cooler (2 TV, 200 ngọc)"),
                ("NV 30:", "30B · Black Goku (3 TV, 300n)"),
                ("NV 31:", "45B · SSJ Broly (3 TV, 500n)"),
                ("NV 32:", "60B · Baby 3 pha (5 TV, 500n)"),
                ("NV 33:", "75B · Cumber & Fu (5 TV, 1Kn)"),
                ("NV 34:", "95B · Cell Max/B.Fide (8 TV)"),
                ("NV 35:", "110B · Dark King Fu (10 TV)"),
            ],
        ),
    ]

    gap = 18
    x_start = 28
    cw = (W - x_start * 2 - gap * 4) // 5  # 214px
    y0, y1 = 108, 444

    for i, (step, heading, power_tag, accent, icons, bullets) in enumerate(stages):
        cx0 = x_start + i * (cw + gap)
        cx1 = cx0 + cw
        draw_card(c, (cx0, y0, cx1, y1), accent=accent, tint_alpha=9)

        # Pill & power range
        pw, _ = draw_pill(c, cx0 + 12, y0 + 13, step, accent=accent, font_size=10, pad_x=7, pad_y=2)
        ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(ov)
        pf = fnt(FONT_BOLD, 10)
        pbb = d.textbbox((0, 0), power_tag, font=pf)
        d.text((cx1 - 12 - (pbb[2] - pbb[0]), y0 + 16), power_tag, font=pf, fill=rgba(accent, 240))
        d.text((cx0 + 12, y0 + 41), heading, font=fnt(FONT_BOLD, 14), fill=rgba(GOLD_BRIGHT, 255))
        d.line((cx0 + 12, y0 + 66, cx1 - 12, y0 + 66), fill=rgba(accent, 55), width=1)
        c.alpha_composite(ov)

        # Row of 3 real in-game icons
        ic_y = y0 + 96
        total_ic_w = len(icons) * 44 + (len(icons) - 1) * 10
        ic_x0 = cx0 + (cw - total_ic_w) // 2 + 22
        for j, iid in enumerate(icons):
            paste_icon_badge(c, iid, ic_x0 + j * 54, ic_y, box_size=42, accent=accent)

        # Bullets
        draw_rich_bullets(
            c,
            cx0 + 12,
            y0 + 129,
            cw - 24,
            y1 - 12,
            bullets,
            accent=accent,
            font_size=11,
            line_gap=4,
            item_gap=6,
            tag=f"newbie_stage_{i+1}",
        )

        if i < 4:
            draw_arrow_chevron(c, cx1 + gap // 2, (y0 + y1) // 2, color=GOLD, size=8)

    # Bottom 3 side-system cards
    by0, by1 = 462, 594
    bgap = 16
    bw3 = (W - 28 * 2 - bgap * 2) // 3
    side_cards = [
        (
            "NHIỆM VỤ PHỤ · BÒ MỘNG",
            "Map 47 & 84",
            AMBER,
            11238,
            [
                ("Lượt ngày:", "Tối đa 10 lượt/ngày (59 mẫu quái & vàng)"),
                ("Độ khó:", "Dễ · Bình thường · Khó (thưởng 5K–50K vàng)"),
                ("Phần thưởng:", "Bí ngô HSD 30d + tiến độ Huy hiệu Nông Dân"),
            ],
        ),
        (
            "NHIỆM VỤ BANG · DR. DRIEF",
            "Map 153",
            SKY,
            7100,
            [
                ("Lượt ngày:", "Tối đa 5 nhiệm vụ/ngày (ngẫu nhiên 5 bậc)"),
                ("Phần thưởng:", "10 / 20 / 30 / 40 / 50 Capsule Bang"),
                ("Ghi nhận:", "Cộng đồng thời Điểm thành viên & Quỹ Bang"),
            ],
        ),
        (
            "THÀNH TÍCH & TÂN THỦ 7 NGÀY",
            "20 Mốc • 14 Ngày",
            EMERALD,
            15293,
            [
                ("Thành tích:", "20 mốc thưởng Ngọc xanh (tối đa 50K/mốc)"),
                ("Tân thủ 7N:", "Tổng 7.6M vàng + 1,230 ngọc khóa (opt 30)"),
                ("Tốt nghiệp:", "Chạm mốc 15B SM nhận Rương #1981 & Vé #1906"),
            ],
        ),
    ]
    for i, (title, tag, accent, icon_id, items) in enumerate(side_cards):
        sx0 = 28 + i * (bw3 + bgap)
        sx1 = sx0 + bw3
        draw_card(c, (sx0, by0, sx1, by1), accent=accent, tint_alpha=7)
        paste_icon_badge(c, icon_id, sx0 + 34, by0 + 36, box_size=44, accent=accent)
        ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(ov)
        d.text((sx0 + 66, by0 + 18), title, font=fnt(FONT_BOLD, 12), fill=rgba(GOLD_BRIGHT, 255))
        d.text((sx0 + 66, by0 + 36), tag, font=fnt(FONT_LIGHT, 11), fill=rgba(accent, 235))
        c.alpha_composite(ov)
        draw_rich_bullets(
            c,
            sx0 + 14,
            by0 + 66,
            bw3 - 26,
            by1 - 8,
            items,
            accent=accent,
            font_size=10,
            line_gap=3,
            item_gap=4,
            tag=f"newbie_side_{i+1}",
        )

    out = OUT_DIR / "guide_newbie_roadmap.png"
    c.convert("RGB").save(out, "PNG", optimize=True)
    return out


# ============================================================================
# 2. guide_boss_atlas.png
# ============================================================================
def build_boss_atlas():
    c = make_base_canvas(ORANGE)
    draw_header_and_footer(
        c,
        kicker="Bách Khoa Săn Boss",
        title="BÁCH KHOA SĂN BOSS & 4 SIÊU BOSS THẦN GIỚI",
        subtitle="Boss Cốt Truyện • BigBoss & Lễ Hội • Tháp Vô Tận 100T • Boss Bang 7 Tầng • World Boss Co-Op • 3 Map Mới 193/197/200",
        badge_text="TOP 3 SÁT THƯƠNG",
        badge_accent=ORANGE,
        left_note="Set Thần Hủy Diệt: 4p xuyên né Boss · 5p +35% ST & phá khiên x2  |  Lưu ý: cờ FEATURE_UPGRADE_PLUS_10 / BT4 / ĐTS kiểm tra event_config.properties",
    )

    # Top row: 4-tier ladder
    tiers = [
        (
            "TẦNG 1 · CỐT TRUYỆN",
            "Map Thường → 163",
            EMERALD,
            [4812, 425],
            [
                ("Đầu game:", "Kuku / Đầu Đinh / Rambo (0.5–1.5M)"),
                ("TĐST/Fide:", "TĐST 25–50M · Fide 10→30M (80)"),
                ("Xên/SBH:", "Xên 50→150M · SBH 150→200M"),
                ("Cooler:", "200→500M (110) · Black 0.5→2B"),
                ("Endgame:", "Cumber/Baby/Broly/Fu/Cell Max"),
                ("DK Fu:", "Map 163 · 2B HP · 2–3 TV"),
            ],
        ),
        (
            "TẦNG 2 · BIGBOSS & LỄ",
            "Sự Kiện Theo Giờ",
            AMBER,
            [2164, 15359],
            [
                ("Hirudegarn:", "1% HP/đòn · 3 pha · 20% Trứng #568"),
                ("Drop hiếm:", "20% Bình #1795 · 2.5% Áo TL"),
                ("Gấu Tướng:", "Giảm 95% ST · chia 50 Capsule"),
                ("Mabư 12/14h:", "Kid Bư kết liễu = Quả Cầu KK"),
                ("Golden Frieza:", "21h map 6 · trần 50M · CT #629"),
                ("Lễ Hội:", "Noel · Trung Thu · Halloween"),
            ],
        ),
        (
            "TẦNG 3 · THÁP & BANG",
            "100 Tầng • 7 Tầng",
            SKY,
            [11564, 11617],
            [
                ("Tháp Vô Tận:", "Map 167–173 · Party ≤4 · 3+2 vé"),
                ("F10 → F100:", "HP 25M → 2.05B · Khiên F50+"),
                ("Trần & Quà:", "Trần 6M (F70+) · Xu #1911"),
                ("Boss Bang 7T:", "Map 153 · 2 lượt/d · 120s/lượt"),
                ("Tổng 47B HP:", "Stage 1 (1B) → Stage 7 (20B)"),
                ("Điều kiện:", "Bang ≥2 ngày · ≥1% / 50M dmg"),
            ],
        ),
        (
            "TẦNG 4 · WORLD BOSS",
            "T3 / T5 / CN · 20:30",
            VIOLET,
            [11617, 1418],
            [
                ("Liên Khu:", "Map 105–110 · 20:30–21:00 (30p)"),
                ("5 Boss xoay:", "Broly, Janemba, Zamasu, Omega"),
                ("9 Khiên:", "Bật mỗi 10% HP (90% → 10%)"),
                ("Trần & Aura:", "4.5M · Heroic <15B +100% HP"),
                ("4 Bậc Rương:", "Đồng/Bạc/Vàng/HT (#1968–71)"),
                ("Chống AFK:", "≥10 hit · Xu #1977 (0 TV)"),
            ],
        ),
    ]

    gap = 14
    x0 = 28
    cw = (W - 28 * 2 - gap * 3) // 4
    y0, y1 = 108, 356
    for i, (label, sub, accent, icons, items) in enumerate(tiers):
        cx0 = x0 + i * (cw + gap)
        cx1 = cx0 + cw
        draw_card(c, (cx0, y0, cx1, y1), accent=accent, tint_alpha=8)
        draw_pill(c, cx0 + 12, y0 + 12, label, accent=accent, font_size=10, pad_x=7, pad_y=2)
        paste_icon_badge(c, icons[0], cx1 - 68, y0 + 30, box_size=36, accent=accent, pad=4)
        paste_icon_badge(c, icons[1], cx1 - 28, y0 + 30, box_size=36, accent=accent, pad=4)
        ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(ov)
        d.text((cx0 + 12, y0 + 40), sub, font=fnt(FONT_LIGHT, 11), fill=rgba(MUTED, 235))
        d.line((cx0 + 12, y0 + 60, cx1 - 12, y0 + 60), fill=rgba(accent, 55), width=1)
        c.alpha_composite(ov)
        draw_rich_bullets(
            c,
            cx0 + 12,
            y0 + 70,
            cw - 24,
            y1 - 8,
            items,
            accent=accent,
            font_size=11,
            line_gap=3,
            item_gap=6,
            tag=f"boss_tier_{i+1}",
        )

    # Bottom spotlight header
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    d.rounded_rectangle((28, 370, 32, 386), radius=2, fill=rgba(ROSE, 240))
    d.text((40, 369), "CỤM 3 MAP MỞ RỘNG (193 / 197 / 200) — 4 SIÊU BOSS THẦN GIỚI", font=fnt(FONT_BOLD, 13), fill=rgba(GOLD_BRIGHT, 255))
    d.text((470, 371), "•  Tự rời map sau 15p trống người  •  Rơi Túi NR Băng #1895 & Cải Trang VIP", font=fnt(FONT_LIGHT, 11), fill=rgba(MUTED, 230))
    c.alpha_composite(ov)

    # 4 Super Boss portrait cards + real map banner preview on far right inside header strip
    super_bosses = [
        (
            "ULTIMATE HEARTS",
            "Map 193 · ID -963",
            SKY,
            28154,
            "1.8B HP  •  30p hồi sinh",
            [
                ("Trần 1 đòn:", "4.0M gốc (vỡ khiên x1.5)"),
                ("Cơ chế:", "≤30% HP Khiên 40 hit (lọt 25%)"),
                ("Aura 3 lớp:", "#290 → #292 (Thánh Quang)"),
                ("Drop:", "2–3 TV · 35% NR Băng · CT #1888"),
            ],
        ),
        (
            "BROLY SUPER (3 PHA)",
            "Map 197 · ID -960",
            EMERALD,
            14787,
            "0.9 → 1.4 → 1.9B HP  •  30p",
            [
                ("Trần 1 đòn:", "3.5M gốc · Rơi đồ ở Pha 3"),
                ("Cơ chế:", "Cần Bình Oxy #1993 tại Map 197"),
                ("Aura 3 lớp:", "#291 → #287 → #291 → #286"),
                ("Drop:", "2–4 TV · 50% NR Băng · CT #1871–73"),
            ],
        ),
        (
            "GOGETA UI-EGO",
            "Map 200 · ID -961",
            VIOLET,
            29233,
            "2.0B HP  •  45p hồi sinh",
            [
                ("Trần 1 đòn:", "4.5M gốc · Đổi thế mỗi 20s"),
                ("Cơ chế:", "Thế UI né 25% (THD ≥4p xuyên)"),
                ("Aura 3 lớp:", "#285 (Vô Cực) → #294 (Tinh Tú)"),
                ("Drop:", "3–5 TV · 50% NR Băng · CT #1879/80"),
            ],
        ),
        (
            "VEGITO ULTRA EGO",
            "Map 200 · ID -962",
            ROSE,
            26192,
            "2.1B HP  •  45p hồi sinh",
            [
                ("Trần 1 đòn:", "4.5M gốc · Đòn đánh 210K"),
                ("Cơ chế:", "≤35% HP Khiên Tím 35 hit"),
                ("Aura 3 lớp:", "#288 (Băng) → #286 (Hủy Diệt)"),
                ("Drop:", "3–5 TV · 50% NR Băng · CT #1893/94"),
            ],
        ),
    ]

    sy0, sy1 = 396, 560
    sw = (W - 28 * 2 - gap * 3) // 4
    for i, (bname, meta, accent, ic_id, stat, bullets) in enumerate(super_bosses):
        bx0 = 28 + i * (sw + gap)
        bx1 = bx0 + sw
        draw_card(c, (bx0, sy0, bx1, sy1), accent=accent, tint_alpha=11)
        paste_icon_badge(c, ic_id, bx0 + 38, sy0 + 38, box_size=56, accent=accent, radius=11, pad=4, bg_alpha=155)
        ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(ov)
        d.text((bx0 + 74, sy0 + 13), bname, font=fnt(FONT_BOLD, 12), fill=rgba(GOLD_BRIGHT, 255))
        d.text((bx0 + 74, sy0 + 31), meta, font=fnt(FONT_LIGHT, 10), fill=rgba(accent, 240))
        d.text((bx0 + 74, sy0 + 47), stat, font=fnt(FONT_BOLD, 10), fill=rgba(CREAM, 235))
        d.line((bx0 + 12, sy0 + 72, bx1 - 12, sy0 + 72), fill=rgba(accent, 60), width=1)
        c.alpha_composite(ov)
        draw_rich_bullets(
            c,
            bx0 + 12,
            sy0 + 80,
            sw - 22,
            sy1 - 6,
            bullets,
            accent=accent,
            font_size=10,
            line_gap=3,
            item_gap=4,
            tag=f"super_boss_{i+1}",
        )

    # Bottom summary ribbon (flag note + framed banner_maps thumbnail)
    ry0, ry1 = 570, 602
    draw_card(c, (28, ry0, W - 28, ry1), accent=GOLD, radius=8, top_bar=False, tint_alpha=6)
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    d.text(
        (44, ry0 + 8),
        "CT VIP Boss 193/197/200: 5–6% Vĩnh Viễn / 15–18% HSD 7 ngày  •  Gogeta & Vegito rơi thêm Mảnh BT4 (#1931), Khóa BT4 (#1932) & Mảnh ĐTS (#1955–59) khi bật cờ  •  BXH Top 3 Sát Thương tự in khi Boss gục!",
        font=fnt(FONT_REG, 11),
        fill=rgba(GOLD_BRIGHT, 240),
    )
    c.alpha_composite(ov)

    out = OUT_DIR / "guide_boss_atlas.png"
    c.convert("RGB").save(out, "PNG", optimize=True)
    return out


# ============================================================================
# 3. guide_combine_equipment.png
# ============================================================================
def build_combine_equipment():
    c = make_base_canvas(AMBER)
    draw_header_and_footer(
        c,
        kicker="Hệ Thống Nâng Cấp & Rèn Đồ",
        title="SƠ ĐỒ ĐẬP ĐỒ · PHA LÊ · SKH · THIÊN SỨ · GIÁP CẤP 6",
        subtitle="NPC Bà Hạt Mít (Map 5) • Whis (Map 154) • Bulma Tương Lai — Tỉ lệ, nguyên liệu & Pity đối chiếu trực tiếp từ mã nguồn",
        badge_text="9 SAO • +10 • GIÁP C6",
        badge_accent=AMBER,
        left_note="Nguồn: src/combine/*.java · CraftingBatchService.java · SkhPityService.java · Giáp Tập Luyện C6 (#1904, icon 29321)",
    )

    # Top row: 3 cards (Pha Lê Hóa & Ép Sao | Cường Hóa Lỗ & Đánh Bóng | Nâng Cấp +0 -> +10)
    gap = 16
    cw3 = (W - 28 * 2 - gap * 2) // 3
    y0, y1 = 108, 356

    top_cards = [
        (
            "1. PHA LÊ HÓA & ÉP SAO (1–9 SAO)",
            "Bà Hạt Mít · Map 5",
            SKY,
            [3887, 3888, 3892, 425],
            [
                ("Tối đa:", "9 sao pha lê (opt 107) trên trang bị"),
                ("Tỉ lệ gốc:", "50 / 20 / 10 / 5 / 1 / 0.7 / 0.5 / 0.1 / 0.1%"),
                ("Vàng / Ngọc:", "5M → 300M vàng  ·  1 → 9 ngọc/lần"),
                ("Ép sao:", "100% thành công · Phí 10 ngọc mọi cấp"),
                ("Cộng dồn:", "Lỗ 1–7 cộng dồn · Lỗ 8–9 tách dòng riêng"),
                ("Lưu ý:", "Hỗ trợ đập nhanh x1 / x10 / x100 lần"),
            ],
        ),
        (
            "2. CƯỜNG HÓA LỖ 8–9 & ĐÁNH BÓNG",
            "Bà Hạt Mít · Map 5",
            EMERALD,
            [11759, 12139, 12140, 12181],
            [
                ("Lỗ sao 8–9:", "1 Hematite + 1 Dùi đục + 500M vàng (50%)"),
                ("Nâng SPL C2:", "1 SPL C1 + 1 Hematite + 200M + 10 ngọc (50%)"),
                ("Đánh bóng:", "2 SPL C2 + 1 Đá mài + 100M (100% → Lấp lánh)"),
                ("Hiệu ứng:", "SPL Lấp lánh +1 param mọi dòng chỉ số"),
                ("Tạo Hematite:", "5 SPL C1 (#441–447) + 50M vàng (100%)"),
                ("Đá ép thường:", "HP/KI +5%, SĐ +3%, Giảm ST/Né +2%"),
            ],
        ),
        (
            "3. NÂNG CẤP TRANG BỊ (+0 → +10)",
            "Bà Hạt Mít · Pity Crafting 2.0",
            ORANGE,
            [1417, 1416, 9406, 10195],
            [
                ("Đá theo món:", "#220–224 (Áo/Quần/Găng/Giày/Rada)"),
                ("Tỉ lệ gốc:", "80 / 50 / 20 / 10 / 7 / 5 / 3 / 2 / 1.5 / 1%"),
                ("Hard Pity:", "+7: 45  ·  +8: 65  ·  +9: 90  ·  +10: 120 lần"),
                ("Đá Bảo Vệ:", "Chống rớt +3/+5/+7 · Bắt buộc +9 (1) / +10 (2)"),
                ("Mốc +9→+10:", "5 Đá +10 (#1960) + 500M + 2 ĐBV (bật cờ)"),
                ("Tăng/Giảm:", "Mỗi bậc +10% chỉ số chính (rớt -11%)"),
            ],
        ),
    ]

    for i, (title, sub, accent, icons, items) in enumerate(top_cards):
        cx0 = 28 + i * (cw3 + gap)
        cx1 = cx0 + cw3
        draw_card(c, (cx0, y0, cx1, y1), accent=accent, tint_alpha=8)
        ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(ov)
        d.text((cx0 + 14, y0 + 13), title, font=fnt(FONT_BOLD, 13), fill=rgba(GOLD_BRIGHT, 255))
        d.text((cx0 + 14, y0 + 32), sub, font=fnt(FONT_LIGHT, 11), fill=rgba(accent, 235))
        d.line((cx0 + 12, y0 + 54, cx1 - 12, y0 + 54), fill=rgba(accent, 55), width=1)
        c.alpha_composite(ov)

        for j, iid in enumerate(icons):
            paste_icon_badge(c, iid, cx0 + 40 + j * 52, y0 + 84, box_size=42, accent=accent)

        draw_rich_bullets(
            c,
            cx0 + 14,
            y0 + 116,
            cw3 - 26,
            y1 - 10,
            items,
            accent=accent,
            font_size=11,
            line_gap=3,
            item_gap=6,
            tag=f"combine_top_{i+1}",
        )

    # Bottom row: 2 wide cards (SKH & Chuyển Hóa | Thiên Sứ · ĐTS · Giáp Tập Luyện 6)
    by0, by1 = 374, 594
    bw2 = (W - 28 * 2 - gap) // 2

    # Card 4: SKH 5/5 & Chuyển Hóa
    lx0, lx1 = 28, 28 + bw2
    draw_card(c, (lx0, by0, lx1, by1), accent=VIOLET, tint_alpha=8)
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    d.text((lx0 + 16, by0 + 13), "4. SET KÍCH HOẠT (SKH 5/5) & CHUYỂN HÓA TRANG BỊ", font=fnt(FONT_BOLD, 14), fill=rgba(GOLD_BRIGHT, 255))
    d.text((lx0 + 16, by0 + 33), "Bà Hạt Mít · Map 5  •  Phân Rã, Tái Tạo Capsule & Pity Rương Hủy Diệt", font=fnt(FONT_LIGHT, 11), fill=rgba(VIOLET, 235))
    d.line((lx0 + 14, by0 + 55, lx1 - 14, by0 + 55), fill=rgba(VIOLET, 55), width=1)
    c.alpha_composite(ov)

    skh_icons = [4647, 13633, 13560, 9109, 10165]
    for j, iid in enumerate(skh_icons):
        paste_icon_badge(c, iid, lx0 + 42 + j * 56, by0 + 84, box_size=42, accent=VIOLET)
        if j in (0, 2):
            draw_arrow_chevron(c, lx0 + 70 + j * 56, by0 + 84, color=GOLD, size=6)

    draw_rich_bullets(
        c,
        lx0 + 16,
        by0 + 116,
        bw2 - 30,
        by1 - 10,
        [
            ("Phân rã SKH:", "1 đồ SKH + 2B vàng → 1 Khoáng tái chế (#1656, 100%)"),
            ("Tái tạo Capsule:", "3× #1656 + 1 Capsule vỡ (#1634) + 2B vàng → Capsule tự chọn (#1655)"),
            ("Pity SKH Hủy Diệt:", "25 mảnh → Rương #1910 (khóa opt 30) · Gốc 12%, soft 11, hard 15"),
            ("Chuyển hóa:", "Đồ ≥+4 → Thần Linh (2B vàng hoặc 5K ngọc, 100%) · +1.1^cấp"),
        ],
        accent=VIOLET,
        font_size=11,
        line_gap=4,
        item_gap=6,
        tag="combine_skh",
    )

    # Card 5: Thiên Sứ · Đại Thiên Sứ · Giáp Tập Luyện Cấp 6 (HIGHLIGHT!)
    rx0, rx1 = lx1 + gap, W - 28
    draw_card(c, (rx0, by0, rx1, by1), accent=GOLD, tint_alpha=10)
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    d.text((rx0 + 16, by0 + 13), "5. THIÊN SỨ · ĐẠI THIÊN SỨ · GIÁP TẬP LUYỆN CẤP 6", font=fnt(FONT_BOLD, 14), fill=rgba(GOLD_BRIGHT, 255))
    d.text((rx0 + 16, by0 + 33), "Whis (Map 154) & Bulma Tương Lai  •  Nâng Cấp Endgame", font=fnt(FONT_LIGHT, 11), fill=rgba(GOLD, 235))
    d.line((rx0 + 14, by0 + 55, rx1 - 14, by0 + 55), fill=rgba(GOLD, 60), width=1)
    c.alpha_composite(ov)

    # Left half bullets: Thiên Sứ & ĐTS
    draw_rich_bullets(
        c,
        rx0 + 16,
        by0 + 68,
        bw2 - 208,
        by1 - 10,
        [
            ("Thiên Sứ (Whis):", "1 CT Vip + 999 Mảnh TS + Đá NC + Đá MM + 10M vàng (≥90% + 1–3 dòng)"),
            ("Đại Thiên Sứ:", "1 Đồ TS + 999 Mảnh ĐTS + 10 TV → +15% base stats (100%, khóa opt 30)"),
            ("Giáp C5 → C6:", "3× Giáp C5 (#1869) + 10,000 ngọc → 50% ra Giáp C6 (#1904, xịt mất 3 giáp + 10K ngọc)"),
            ("Hiệu ứng C6:", "+60% SĐ khi cất túi (C5: +50%) · Mặc tăng def & pha lê hóa"),
        ],
        accent=GOLD,
        font_size=11,
        line_gap=3,
        item_gap=6,
        tag="combine_ts_giap6",
    )

    # Right showcase sub-panel: Giáp C5 -> Giáp C6 (real icon 29321!)
    px0, py0, px1, py1 = rx1 - 182, by0 + 66, rx1 - 14, by1 - 14
    draw_card(c, (px0, py0, px1, py1), accent=EMERALD, radius=10, fill=(10, 8, 7, 150), border_alpha=120, tint_alpha=12)
    draw_pill(c, px0 + 18, py0 + 10, "GIÁP CẤP 6 MỚI", accent=EMERALD, font_size=10, pad_x=8, pad_y=2)
    paste_icon_badge(c, 16897, px0 + 38, py0 + 68, box_size=46, accent=MUTED, pad=4)
    draw_arrow_chevron(c, px0 + 78, py0 + 68, color=EMERALD, size=7)
    paste_icon_badge(c, 29321, px0 + 124, py0 + 68, box_size=58, accent=EMERALD, radius=11, pad=4, bg_alpha=185)
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    sub1 = "C5 (+50%) → C6 (+60%)"
    sub2 = "Icon #29321 · Item #1904"
    f1 = fnt(FONT_BOLD, 11)
    f2 = fnt(FONT_LIGHT, 10)
    w1 = d.textbbox((0, 0), sub1, font=f1)[2]
    w2 = d.textbbox((0, 0), sub2, font=f2)[2]
    d.text((px0 + (px1 - px0 - w1) // 2, py0 + 105), sub1, font=f1, fill=rgba(EMERALD, 250))
    d.text((px0 + (px1 - px0 - w2) // 2, py0 + 122), sub2, font=f2, fill=rgba(MUTED, 230))
    c.alpha_composite(ov)

    out = OUT_DIR / "guide_combine_equipment.png"
    c.convert("RGB").save(out, "PNG", optimize=True)
    return out


# ============================================================================
# 4. guide_porata_bt1_bt4.png
# ============================================================================
def build_porata_guide():
    c = make_base_canvas(VIOLET)
    draw_header_and_footer(
        c,
        kicker="Hệ Thống Hợp Thể Vĩnh Viễn",
        title="LỘ TRÌNH BÔNG TAI PORATA: CẤP 1 → 2 → 3 → 4",
        subtitle="Nguyên liệu nâng cấp, chi phí thực tế, tỉ lệ mở chỉ số, mã typeFusion & cơ chế Khóa Chỉ Số BT4 (#1932)",
        badge_text="BT1 → BT4 • CHÍNH XÁC",
        badge_accent=VIOLET,
        left_note="Nguồn: NangCapBongTai*.java · NangChiSoBongTai*.java · NPoint.java  |  Lưu ý: BT4 cần cờ FEATURE_BT4=true & kiểm tra bản vá HOP_THE_PORATA4",
    )

    tiers = [
        (
            "BẬC 1",
            "Porata Cấp 1 (#454)",
            "HOP_THE_PORATA (6)",
            EMERALD,
            3896,
            [],
            [
                ("Nguồn gốc:", "Cửa hàng / Quà Tân Thủ D3 (7d)"),
                ("Cơ chế:", "Hợp thể vĩnh viễn cùng đệ tử"),
                ("Bonus Uub/Beer/Jiren:", "+35% chỉ số hợp thể"),
                ("Bonus Đệ Black:", "+25% chỉ số hợp thể"),
                ("Chờ tách:", "5 giây sau khi tách hợp thể"),
                ("Chỉ số riêng:", "Không mở dòng (cần lên BT2+)"),
            ],
            "MỞ KHÓA HỢP THỂ CƠ BẢN",
        ),
        (
            "BẬC 2",
            "Porata Cấp 2 (#921)",
            "HOP_THE_PORATA2 (8)",
            SKY,
            7993,
            [(8618, "Mảnh"), (8619, "Hồn"), (8620, "Đá XL")],
            [
                ("Lên cấp:", "1× BT1 + 9,999 Mảnh #933"),
                ("Phí & Tỉ lệ:", "200M vàng + 1K ngọc · 50%"),
                ("Khi thất bại:", "Mất vàng, ngọc & 99 mảnh #933"),
                ("Mở CS (1 dòng):", "200 Hồn #934 + 1 Đá #935 + 1K ngọc"),
                ("Tỉ lệ & Biên độ:", "45% thành công · +5% → +15%"),
                ("Lưu ý code:", "Thực tế thu 200 Hồn (text cũ ghi 99)"),
            ],
            "TỈ LỆ: 50%  •  1 DÒNG 5–15%",
        ),
        (
            "BẬC 3",
            "Porata Cấp 3 (#1819)",
            "HOP_THE_PORATA3 (9)",
            AMBER,
            15614,
            [(15613, "Mảnh c3"), (8619, "Hồn"), (8620, "Đá XL")],
            [
                ("Lên cấp:", "1× BT2 + 20,000 Mảnh #1820"),
                ("Phí & Tỉ lệ:", "200M vàng + 1K ngọc · 50%"),
                ("Khi thất bại:", "Mất vàng, ngọc & 200 mảnh #1820"),
                ("Mở CS (2 dòng):", "99 Hồn #934 + 1 Đá #935 + 1K ngọc"),
                ("Tỉ lệ & Biên độ:", "30% thành công · +5% → +15%"),
                ("Lưu ý code:", "Thực tế thu 99 Hồn (text cũ ghi 199)"),
            ],
            "TỈ LỆ: 50%  •  2 DÒNG 5–15%",
        ),
        (
            "BẬC 4",
            "Porata Cấp 4 (#1930)",
            "HOP_THE_PORATA4 (11)",
            VIOLET,
            15614,
            [(15613, "Mảnh 4"), (8620, "Khóa 4")],
            [
                ("Lên cấp:", "1× BT3 + 30,000 Mảnh #1931"),
                ("Phí & Tỉ lệ:", "500M vàng + 2K ngọc · 40%"),
                ("Thất bại:", "Mất vàng, ngọc, 300 mảnh"),
                ("Mở CS:", "99 Hồn + 2 Đá XL + 2K ngọc · 35%"),
                ("2–3 dòng:", "35% 3d / 65% 2d · +8%→18%"),
                ("Khóa #1932:", "Giữ 1 dòng max · KHÔNG mất"),
            ],
            "TỈ LỆ: 40%  •  TỚI 3 DÒNG 8–18%",
        ),
    ]

    gap = 20
    cw = (W - 28 * 2 - gap * 3) // 4
    y0, y1 = 108, 456

    for i, (tier, title, fusion_str, accent, main_icon, mats, items, footer_tag) in enumerate(tiers):
        cx0 = 28 + i * (cw + gap)
        cx1 = cx0 + cw
        draw_card(c, (cx0, y0, cx1, y1), accent=accent, tint_alpha=10)
        draw_pill(c, cx0 + 14, y0 + 13, tier, accent=accent, font_size=10, pad_x=8, pad_y=2)
        ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(ov)
        d.text((cx0 + 14, y0 + 40), title, font=fnt(FONT_BOLD, 15), fill=rgba(GOLD_BRIGHT, 255))
        d.text((cx0 + 14, y0 + 61), fusion_str, font=fnt(FONT_REG, 10), fill=rgba(accent, 235))
        d.line((cx0 + 12, y0 + 79, cx1 - 12, y0 + 79), fill=rgba(accent, 58), width=1)
        c.alpha_composite(ov)

        # Big main earring icon
        paste_icon_badge(c, main_icon, cx0 + 48, y0 + 118, box_size=62, accent=accent, radius=12, pad=6, bg_alpha=165)

        # Material icons strip next to main earring
        if mats:
            mx = cx0 + 106
            for mid, mlabel in mats:
                paste_icon_badge(c, mid, mx, y0 + 112, box_size=36, accent=GOLD, radius=8, pad=4, bg_alpha=130)
                ov2 = Image.new("RGBA", (W, H), (0, 0, 0, 0))
                d2 = ImageDraw.Draw(ov2)
                mf = fnt(FONT_REG, 9)
                mbb = d2.textbbox((0, 0), mlabel, font=mf)
                d2.text((mx - (mbb[2] - mbb[0]) // 2, y0 + 134), mlabel, font=mf, fill=rgba(MUTED, 230))
                c.alpha_composite(ov2)
                mx += 48
        else:
            ov2 = Image.new("RGBA", (W, H), (0, 0, 0, 0))
            d2 = ImageDraw.Draw(ov2)
            d2.text((cx0 + 90, y0 + 102), "Nguyên bản", font=fnt(FONT_BOLD, 12), fill=rgba(EMERALD, 235))
            d2.text((cx0 + 90, y0 + 120), "Chưa cần mảnh vỡ", font=fnt(FONT_LIGHT, 10), fill=rgba(MUTED, 225))
            c.alpha_composite(ov2)

        # Bullets
        draw_rich_bullets(
            c,
            cx0 + 14,
            y0 + 158,
            cw - 26,
            y1 - 42,
            items,
            accent=accent,
            font_size=11,
            line_gap=4,
            item_gap=6,
            tag=f"porata_t{i+1}",
        )

        # Bottom summary strip inside card
        ov3 = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d3 = ImageDraw.Draw(ov3)
        d3.rounded_rectangle((cx0 + 12, y1 - 34, cx1 - 12, y1 - 10), radius=6, fill=rgba(accent, 34), outline=rgba(accent, 110), width=1)
        tf = fnt(FONT_BOLD, 10)
        tbb = d3.textbbox((0, 0), footer_tag, font=tf)
        d3.text((cx0 + (cw - (tbb[2] - tbb[0])) // 2, y1 - 28), footer_tag, font=tf, fill=rgba(GOLD_BRIGHT, 255))
        c.alpha_composite(ov3)

        if i < 3:
            draw_arrow_chevron(c, cx1 + gap // 2, (y0 + y1) // 2, color=GOLD, size=9)

    # Bottom 2 info panels: Stat Pool + Khóa Chỉ Số & Drop Source
    py0, py1 = 474, 594
    pw_left = 684
    draw_card(c, (28, py0, 28 + pw_left, py1), accent=GOLD, tint_alpha=7)
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    d.text((44, py0 + 12), "POOL CHỈ SỐ NGẪU NHIÊN KHI MỞ / TẨY PORATA (BT2 – BT4)", font=fnt(FONT_BOLD, 12), fill=rgba(GOLD_BRIGHT, 255))
    c.alpha_composite(ov)

    chips = [
        ("HP % (#77)", SKY),
        ("HP/30s (#80)", SKY),
        ("KI % (#103)", EMERALD),
        ("KI/30s (#81)", EMERALD),
        ("Sức Đánh % (#50)", ORANGE),
        ("Giáp % (#94)", AMBER),
        ("SĐ Chí Mạng % (#5)", ROSE),
        ("BT4 THÊM: Chí Mạng % (#14)", VIOLET),
    ]
    cx, cy = 44, py0 + 38
    for label, acc in chips:
        pw, ph = draw_pill(c, cx, cy, label, accent=acc, font_size=10, pad_x=10, pad_y=4, fill_alpha=38)
        cx += pw + 8
        if cx > 28 + pw_left - 180:
            cx = 44
            cy += ph + 8

    # Right panel: Drop source & lock tip
    rx0, rx1 = 28 + pw_left + 16, W - 28
    draw_card(c, (rx0, py0, rx1, py1), accent=VIOLET, tint_alpha=9)
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    d.text((rx0 + 16, py0 + 12), "NGUỒN RƠI MẢNH BT4 & KHÓA #1932", font=fnt(FONT_BOLD, 12), fill=rgba(GOLD_BRIGHT, 255))
    c.alpha_composite(ov)
    draw_rich_bullets(
        c,
        rx0 + 16,
        py0 + 36,
        rx1 - rx0 - 30,
        py1 - 8,
        [
            ("Map 200:", "Gogeta UI-Ego & Vegito Ultra Ego (khi bật cờ FEATURE_BT4)"),
            ("Tỉ lệ:", "40% Mảnh #1931 (x5–15, opt 31) · 15% Khóa #1932"),
            ("Mẹo giữ opt:", "BT4 giữ opt 30 khóa GD · Nên dùng Khóa #1932 khi đã ra 1 dòng 15–18%!"),
        ],
        accent=VIOLET,
        font_size=10,
        line_gap=3,
        item_gap=5,
        tag="porata_source",
    )

    out = OUT_DIR / "guide_porata_bt1_bt4.png"
    c.convert("RGB").save(out, "PNG", optimize=True)
    return out


# ============================================================================
# 5. guide_dungeons_pvp_pet.png
# ============================================================================
def build_dungeons_pvp_pet():
    c = make_base_canvas(SKY)
    draw_header_and_footer(
        c,
        kicker="Hệ Sinh Thái Chiến Đấu & Endgame",
        title="ĐỆ TỬ · NGỌC RỒNG · 5 PHÓ BẢN BANG & ĐẤU TRƯỜNG",
        subtitle="6 loại Đệ tử & Tiến Hóa 2.0 • 4 bộ Ngọc Rồng • 5 Phó Bản Bang Hội • PvP, Tháp Vô Tận, Bang Chiến & Chuyển Sinh",
        badge_text="PET 2.0 • 5 PB • CS5",
        badge_accent=SKY,
        left_note="Nguồn: PetService.java · PetEvolutionService.java · SummonDragon*.java · BlackBallWarService.java · ClanWarService.java · AscensionService.java",
    )

    gap_x, gap_y = 16, 14
    qw = (W - 28 * 2 - gap_x) // 2
    qh = (594 - 108 - gap_y) // 2  # 236px

    quads = [
        (
            28, 108,
            "1. HỆ THỐNG ĐỆ TỬ & TIẾN HÓA 2.0",
            "6 loại thật • Duyên Phận Lv10 • Thức Tỉnh Chiêu 5",
            EMERALD,
            [2164, 15359, 7101],
            [
                ("6 loại Đệ:", "Thường, Mabư, Uub, Kid Beer, Kid Jiren, Black Goku (không có Đệ Broly)"),
                ("Mở skill & Hakai:", "S2 150M · S3 1.5B · S4 20B · S5 40B · Uub/Jiren/Black Hakai 5%"),
                ("Tiến Hóa 2.0:", "T1 40B (+8%, slot 7–8) · T2 80B (+16%, -15% sta) · T3 120B (+25%, S5 Lv5)"),
                ("Chi phí Tiến Hóa:", "T1: 40 TV+1Kn+50 Hồn · T2: 100 TV+2.5Kn+120 · T3: 200 TV+5Kn+250"),
                ("Duyên Phận Lv1–10:", "Cap 500 EXP/ngày · Lv5 +5% hợp thể · Lv10 +10% & tự hồi sinh PvE"),
                ("Thức tỉnh & Aura:", "S5: -6% CD & +5% ST/cấp · Lệnh 'aura pet on|off' đồng bộ 3 lớp"),
            ],
        ),
        (
            28 + qw + gap_x, 108,
            "2. BỐN BỘ NGỌC RỒNG",
            "Rồng Thần • NR Băng • NR Namek • NR Sao Đen",
            AMBER,
            [419, 8579, 2280, 7337],
            [
                ("Rồng Thần 1–7s:", "Map 0/7/14 · CD 10p · 1s: 2B vàng, 10K ngọc, 200M SM, +2% CM"),
                ("NR Băng (#1895):", "Mở 7 ô trống nhận 925–931 · 5 điều ước (đổi S3–4, nội tại, CT 90d, +10%)"),
                ("NR Namek (353–359):", "Gom đủ 7 viên tại Map 7 cùng bang → 1–20 NR3s hoặc Pet Hổ (#942)"),
                ("NR Sao Đen:", "20:00–21:00 (nhặt 20:30, giữ 5p thắng) · Buff 22h + 1 TV tại Map 85"),
                ("Buff 7 Sao Đen:", "1s +21% SĐ · 2s +35% HP · 3s +35% Hút · 4s +35% PST · 5s +35% CM"),
                ("Buff 6–7 Sao Đen:", "6s +40% KI tối đa · 7s +14% Né đòn · Mua x3/x5/x7 bằng 10/30/50M vàng"),
            ],
        ),
        (
            28, 108 + qh + gap_y,
            "3. NĂM PHÓ BẢN BANG HỘI",
            "Doanh Trại • BĐKB • Khí Gas • Rắn Độc • Mị Nương",
            ORANGE,
            [5428, 422, 4028],
            [
                ("Doanh Trại (53–62):", "≥1 ngày bang · 1/ngày · 30p · NPC Độc Nhãn rơi NR 14–20 (1/500)"),
                ("BĐ Kho Báu (135–137):", "Tốn #611 · Cấp 1–110 · 30p · Trung Úy Xanh Lơ (kỷ lục bang)"),
                ("Khí Gas HĐ (147–152):", "Bang chủ · ≥2 ngày · 3 lần/ngày · Boss Dr. Lychee (HP 15M×cấp)"),
                ("Rắn Độc (143–144):", "≥2 ngày bang · CD 7 ngày/người · 6 Saibamen + Nadic + Cadich"),
                ("Mị Nương (183–185):", "T7/CN · Bang chủ · ≥5 TV · 50 Capsule bang · 1 lần/ngày"),
                ("Cơ chế Mị Nương:", "Nước dâng 30s (-60% HP) · Chúa Tể Thành Cổ rơi CT & Đá +10"),
            ],
        ),
        (
            28 + qw + gap_x, 108 + qh + gap_y,
            "4. ĐẤU TRƯỜNG PvP & ENDGAME",
            "VĐST • ĐHVT • Siêu Hạng • Bang Chiến • Chuyển Sinh",
            VIOLET,
            [2265, 11614, 11564, 15293],
            [
                ("Võ Đài BHM (112):", "5 vòng (Dracula → Thỏ) · Vô địch nhận Vệ tinh #342–345 (30d)"),
                ("ĐHVT 23 & Liên SV:", "12 vòng (129) · 5 hạng 8–23h (51): 50 ngọc + 5 đá #220–224"),
                ("Siêu Hạng (113):", "Top 1 +100 ngọc/d · Top 2–10 +20 · Top 11–100 +5 · Top 1000 +1"),
                ("Tháp 100T & Hộ Chiếu:", "3+2 vé/ngày · Mốc F50/F100 · Vé Hộ Chiếu VIP #1835 (30d)"),
                ("Bang Chiến (T3/5/CN):", "21:15–22:00 · Map 186–188 · 300/120 Xu + Badge #29 (+5% EXP/Vàng)"),
                ("Chuyển Sinh CS1–CS5:", "120B SM → +2..+10% trần chỉ số, +3% CM, 20 điểm Thiên Phú"),
            ],
        ),
    ]

    for idx, (qx0, qy0, title, sub, accent, icons, items) in enumerate(quads):
        qx1, qy1 = qx0 + qw, qy0 + qh
        draw_card(c, (qx0, qy0, qx1, qy1), accent=accent, tint_alpha=8)
        ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(ov)
        d.text((qx0 + 16, qy0 + 12), title, font=fnt(FONT_BOLD, 14), fill=rgba(GOLD_BRIGHT, 255))
        d.text((qx0 + 16, qy0 + 32), sub, font=fnt(FONT_LIGHT, 11), fill=rgba(accent, 235))
        d.line((qx0 + 14, qy0 + 54, qx1 - 14, qy0 + 54), fill=rgba(accent, 55), width=1)
        c.alpha_composite(ov)

        # Icons aligned top-right of each quadrant header
        ix = qx1 - 30
        for iid in reversed(icons):
            paste_icon_badge(c, iid, ix, qy0 + 30, box_size=36, accent=accent, radius=8, pad=4)
            ix -= 42

        draw_rich_bullets(
            c,
            qx0 + 16,
            qy0 + 64,
            qw - 30,
            qy1 - 8,
            items,
            accent=accent,
            font_size=11,
            line_gap=3,
            item_gap=6,
            tag=f"quad_{idx+1}",
        )

    out = OUT_DIR / "guide_dungeons_pvp_pet.png"
    c.convert("RGB").save(out, "PNG", optimize=True)
    return out


# ============================================================================
# 6. guide_aura_3_layers.png
# ============================================================================
def build_aura_3_layers():
    c = make_base_canvas(ROSE)
    draw_header_and_footer(
        c,
        kicker="Hệ Thống Hào Quang 3 Lớp Chính Thức",
        title="TRỌN BỘ 10 HÀO QUANG 3 LỚP KHÔNG CÁNH (#285–#314)",
        subtitle="Frame 4 thực tế trích xuất từ data/effect/x2/ImgEffect_{ring,back,front}.png • Tùy biến miễn phí tại Tủ Hào Quang (NPC Santa)",
        badge_text="10 BỘ • 3 LỚP • 16 FRAME",
        badge_accent=GOLD,
        left_note="Nguồn: Service.java (L2398–2680) · add_10_custom_auras_285_294.sql · Thiết kế lại không cánh cho #289 & #292",
    )

    auras = [
        (285, 41, "Bản Năng Vô Cực", SKY, "Gogeta UI · SKH Kaio · Top 2 SH", False),
        (286, 42, "Bản Năng Hủy Diệt", VIOLET, "Ultra Ego · Full Set Thần Hủy Diệt", False),
        (287, 43, "Siêu Xayda Thần Long", AMBER, "SSJ1/3 · SKH Trái Đất · Top 3 SH", False),
        (288, 44, "Thần Kiếm Băng Giá", (103, 232, 249), "Blue · SKH Cadic / CadicM", False),
        (289, 45, "Phượng Hoàng Lửa", ORANGE, "Vegito God · Full Set Thần Linh", True),
        (290, 46, "Lôi Thần Hắc Ám", (167, 139, 250), "Base VIP · Full Set Hủy Diệt", False),
        (291, 47, "Long Hồn Ngọc Lục Bảo", EMERALD, "Broly Super · SKH Namếc", False),
        (292, 48, "Thiên Sứ Thánh Quang", (253, 224, 71), "Hearts / Gohan · Full Thiên Sứ", True),
        (293, 49, "Huyết Ma Chiến Thần", ROSE, "SKH Kakarot · Huyết Chiến <30% HP", False),
        (294, 50, "Tinh Tú Vũ Trụ", (125, 211, 252), "UI-Ego · Full +10 · Top 1 SH", False),
    ]

    cols, rows = 5, 2
    gap_x, gap_y = 14, 14
    cw = (W - 28 * 2 - gap_x * (cols - 1)) // cols  # 217px
    ch = 204
    y_top = 108

    for idx, (aid, badge_id, name, accent, source, is_new_wingless) in enumerate(auras):
        col = idx % cols
        row = idx // cols
        x0 = 28 + col * (cw + gap_x)
        y0 = y_top + row * (ch + gap_y)
        x1 = x0 + cw
        y1 = y0 + ch

        draw_card(
            c,
            (x0, y0, x1, y1),
            accent=accent,
            border_alpha=135 if is_new_wingless else 75,
            tint_alpha=13 if is_new_wingless else 7,
        )

        # Top badges row: #id and Badge #xx (or KHÔNG CÁNH tag)
        draw_pill(c, x0 + 10, y0 + 9, f"#{aid}", accent=accent, font_size=10, pad_x=7, pad_y=2)
        if is_new_wingless:
            draw_pill(c, x1 - 92, y0 + 9, "KHÔNG CÁNH", accent=ORANGE if aid == 289 else GOLD, font_size=9, pad_x=6, pad_y=2, fill_alpha=58)
        else:
            ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
            d = ImageDraw.Draw(ov)
            bt = f"Badge #{badge_id}"
            bf = fnt(FONT_REG, 9)
            bw = d.textbbox((0, 0), bt, font=bf)[2]
            d.text((x1 - 10 - bw, y0 + 13), bt, font=bf, fill=rgba(DIM, 235))
            c.alpha_composite(ov)

        # Subtle dark radial stage behind the real aura sprite
        stage = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        sd = ImageDraw.Draw(stage)
        scx, scy = x0 + cw // 2, y0 + 86
        sd.ellipse((scx - 62, scy - 52, scx + 62, scy + 52), fill=(8, 6, 6, 150))
        sd.ellipse((scx - 42, scy - 34, scx + 42, scy + 34), fill=rgba(accent, 34))
        stage = stage.filter(ImageFilter.GaussianBlur(10))
        c.alpha_composite(stage)

        # Composite REAL 3-layer frame-4 aura sprite!
        aura_im = composite_aura_frame4(aid, size=116)
        c.alpha_composite(aura_im, (scx - aura_im.width // 2, y0 + 26))

        # Subtle center anchor mark so ground ring & front lightning read naturally
        ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(ov)
        nf = fnt(FONT_BOLD, 12)
        nbb = d.textbbox((0, 0), name, font=nf)
        d.text((x0 + (cw - (nbb[2] - nbb[0])) // 2, y0 + 146), name, font=nf, fill=rgba(GOLD_BRIGHT, 255))

        # Layer trio code
        trio = f"Vòng #{aid+20} · Sau #{aid} · Trước #{aid+10}"
        tf = fnt(FONT_REG, 9)
        tbb = d.textbbox((0, 0), trio, font=tf)
        d.text((x0 + (cw - (tbb[2] - tbb[0])) // 2, y0 + 165), trio, font=tf, fill=rgba(accent, 235))

        # Unlock source
        sf = fnt(FONT_LIGHT, 10)
        sbb = d.textbbox((0, 0), source, font=sf)
        d.text((x0 + (cw - (sbb[2] - sbb[0])) // 2, y0 + 181), source, font=sf, fill=rgba(MUTED, 235))
        c.alpha_composite(ov)

    # Bottom 3-layer architecture strip + Santa Wardrobe callout
    by0, by1 = 542, 598
    draw_card(c, (28, by0, W - 28, by1), accent=GOLD, radius=10, top_bar=False, tint_alpha=9)

    layers = [
        ("LỚP 1 · VÒNG ĐẤT", "#305–#314  (layer 0)", SKY),
        ("LỚP 2 · LỬA SAU", "#285–#294  (layer 0)", ORANGE),
        ("LỚP 3 · SÉT TRƯỚC", "#295–#304  (layer 1)", EMERALD),
    ]
    lx = 46
    for i, (lt, ld, lacc) in enumerate(layers):
        ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(ov)
        d.rounded_rectangle((lx, by0 + 10, lx + 178, by1 - 10), radius=7, fill=rgba(lacc, 28), outline=rgba(lacc, 130), width=1)
        d.text((lx + 12, by0 + 15), lt, font=fnt(FONT_BOLD, 10), fill=rgba(GOLD_BRIGHT, 255))
        d.text((lx + 12, by0 + 30), ld, font=fnt(FONT_REG, 10), fill=rgba(lacc, 240))
        c.alpha_composite(ov)
        lx += 186
        if i < 2:
            draw_arrow_chevron(c, lx + 7, (by0 + by1) // 2, color=GOLD, size=6)
            lx += 20

    # Right summary text: Santa Wardrobe
    ov = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    d.line((lx + 10, by0 + 12, lx + 10, by1 - 12), fill=rgba(GOLD, 80), width=1)
    d.text((lx + 26, by0 + 12), "TỦ HÀO QUANG TẠI NPC SANTA (MIỄN PHÍ · TỰ LƯU VĨNH VIỄN)", font=fnt(FONT_BOLD, 11), fill=rgba(GOLD_BRIGHT, 255))
    d.text(
        (lx + 26, by0 + 30),
        "Chọn Bộ 1–10  •  Mix & Match tự do 3 lớp  •  Huyết Chiến <30% HP (#293)  •  Đồng bộ Đệ tử: aura pet on|off",
        font=fnt(FONT_REG, 10),
        fill=rgba(CREAM, 238),
    )
    c.alpha_composite(ov)

    out = OUT_DIR / "guide_aura_3_layers.png"
    c.convert("RGB").save(out, "PNG", optimize=True)
    return out


def main():
    builders = [
        build_newbie_roadmap,
        build_boss_atlas,
        build_combine_equipment,
        build_porata_guide,
        build_dungeons_pvp_pet,
        build_aura_3_layers,
    ]
    print(f"Generating {len(builders)} guide infographics into {OUT_DIR} ...")
    outputs = []
    for fn in builders:
        out = fn()
        im = Image.open(out)
        sz = out.stat().st_size
        print(f"  [OK] {out.name}: {im.size[0]}x{im.size[1]} | {sz:,} bytes ({sz/1024:.1f} KB)")
        assert im.size == (W, H), f"Wrong dimensions for {out.name}: {im.size}"
        assert sz > 50_000, f"File too small: {out.name} ({sz} bytes)"
        outputs.append((out, sz))

    print(f"\nLoaded {len(LOADED_ICONS)} unique real in-game icons:")
    for iid in sorted(LOADED_ICONS):
        print(f"  icon {iid:5d} -> {LOADED_ICONS[iid]}")
    print("\nAll 6 infographics built & verified cleanly!")


if __name__ == "__main__":
    main()
