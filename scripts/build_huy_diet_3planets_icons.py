# -*- coding: utf-8 -*-
"""Extract, cleanly cut out, contour-polish, and export 13 brand-new
God of Destruction (Huy Diet #650-#662) equipment icons (31870..31882)
across x1/x2/x3/x4 to BOTH data/icon/ and New/data/icon/.

Also generates:
  1. huy_diet_3planets_comparison.png (BEFORE 6310-6323 vs AFTER 31870-31882)
  2. huy_diet_3planets_studio.html (Interactive offline Live Studio Mockup)
"""
from __future__ import annotations

import base64
import collections
import io
import json
import pathlib
from typing import Dict, List, Tuple

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = pathlib.Path(__file__).resolve().parents[1]
CONV_DIR = pathlib.Path(r"C:\Users\dangc\.gemini\antigravity\brain\5a7a8e59-a607-4d18-a7a3-e2b71cddfd4e")
SCRATCH = CONV_DIR / "scratch"
FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\segoeuib.ttf")
if not FONT_BOLD.exists():
    FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\arialbd.ttf")
FONT_REG = pathlib.Path(r"C:\Windows\Fonts\segoeui.ttf")
if not FONT_REG.exists():
    FONT_REG = FONT_BOLD

# (item_id, new_icon_id, old_icon_id, (w_x1, h_x1), slot_label, base_src_key, quadrant)
ICON_SPECS = [
    # Trai Dat (Earth)
    (650, 31870, 6315, (22, 16), "Áo Hủy Diệt TĐ", "td", (0, 0)),
    (651, 31871, 6316, (16, 14), "Quần Hủy Diệt TĐ", "td", (1, 0)),
    (657, 31872, 6318, (16, 16), "Găng Hủy Diệt TĐ", "td", (0, 1)),
    (658, 31873, 6317, (16, 14), "Giầy Hủy Diệt TĐ", "td", (1, 1)),
    # Namek
    (652, 31874, 6320, (22, 16), "Áo Hủy Diệt NM", "nm", (0, 0)),
    (653, 31875, 6321, (16, 14), "Quần Hủy Diệt NM", "nm", (1, 0)),
    (659, 31876, 6318, (16, 16), "Găng Hủy Diệt NM", "nm", (0, 1)),
    (660, 31877, 6322, (16, 14), "Giầy Hủy Diệt NM", "nm", (1, 1)),
    # Xayda
    (654, 31878, 6310, (22, 16), "Áo Hủy Diệt XD", "xd", (0, 0)),
    (655, 31879, 6311, (16, 14), "Quần Hủy Diệt XD", "xd", (1, 0)),
    (661, 31880, 6318, (16, 16), "Găng Hủy Diệt XD", "xd", (0, 1)),
    (662, 31881, 6312, (16, 14), "Giầy Hủy Diệt XD", "xd", (1, 1)),
    # Nhan chung
    (656, 31882, 6323, (15, 13), "Nhẫn Hủy Diệt", "ring", None),
]


def is_bg_white(r: int, g: int, b: int, thresh: int = 232) -> bool:
    return r >= thresh and g >= thresh and b >= thresh and (max(r, g, b) - min(r, g, b)) <= 24


def flood_fill_white_bg(img: Image.Image) -> Image.Image:
    """Remove contiguous white background via border BFS + gentle fringe defringe."""
    rgba = img.convert("RGBA")
    w, h = rgba.size
    px = rgba.load()
    visited = bytearray(w * h)
    q = collections.deque()

    def push(x: int, y: int) -> None:
        idx = y * w + x
        if visited[idx]:
            return
        r, g, b, a = px[x, y]
        if a == 0 or is_bg_white(r, g, b, 224):
            visited[idx] = 1
            q.append((x, y))

    for x in range(w):
        push(x, 0)
        push(x, h - 1)
    for y in range(h):
        push(0, y)
        push(w - 1, y)

    while q:
        x, y = q.popleft()
        px[x, y] = (0, 0, 0, 0)
        if x > 0:
            push(x - 1, y)
        if x + 1 < w:
            push(x + 1, y)
        if y > 0:
            push(x, y - 1)
        if y + 1 < h:
            push(x, y + 1)

    # Clear small trapped interior white holes (e.g. inside ring loop) if pure white
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            r, g, b, a = px[x, y]
            if a > 0 and r >= 246 and g >= 246 and b >= 246:
                # only clear if neighbors are dark/outline or already transparent
                nb_trans = sum(
                    1 for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1))
                    if px[nx, ny][3] == 0
                )
                if nb_trans >= 1:
                    px[x, y] = (0, 0, 0, 0)

    # Anti-alias halo defringe: soften near-white edge pixels touching alpha==0
    for y in range(1, h - 1):
        for x in range(1, w - 1):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            if r > 205 and g > 205 and b > 205 and (max(r, g, b) - min(r, g, b)) < 28:
                nb_trans = sum(
                    1 for nx, ny in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1))
                    if px[nx, ny][3] == 0
                )
                if nb_trans > 0:
                    lum = (r + g + b) / 3.0
                    new_a = int(max(0, min(255, (242 - lum) * 6.5)))
                    px[x, y] = (r, g, b, min(a, new_a))

    return rgba


def trim_alpha(img: Image.Image, alpha_thresh: int = 16) -> Image.Image:
    w, h = img.size
    px = img.load()
    xs, ys = [], []
    for y in range(h):
        for x in range(w):
            if px[x, y][3] >= alpha_thresh:
                xs.append(x)
                ys.append(y)
    if not xs:
        return img
    return img.crop((min(xs), min(ys), max(xs) + 1, max(ys) + 1))


def add_crisp_contour(img: Image.Image, color=(18, 8, 28, 255)) -> Image.Image:
    r, g, b, a = img.split()
    dilated = a.filter(ImageFilter.MaxFilter(3))
    bg = Image.new("RGBA", img.size, color)
    out = Image.new("RGBA", img.size, (0, 0, 0, 0))
    out.paste(bg, (0, 0), dilated)
    out.alpha_composite(img)
    return out


def fit_to_canvas(img: Image.Image, tw: int, th: int, pad: int = 2) -> Image.Image:
    trimmed = trim_alpha(img)
    aw = max(1, tw - pad * 2)
    ah = max(1, th - pad * 2)
    ratio = min(aw / trimmed.width, ah / trimmed.height)
    nw = max(1, int(round(trimmed.width * ratio)))
    nh = max(1, int(round(trimmed.height * ratio)))
    resized = trimmed.resize((nw, nh), Image.Resampling.LANCZOS)
    canvas = Image.new("RGBA", (tw, th), (0, 0, 0, 0))
    canvas.paste(resized, ((tw - nw) // 2, (th - nh) // 2), resized)
    return canvas


def img_to_b64(img: Image.Image) -> str:
    buf = io.BytesIO()
    img.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def main() -> None:
    sources = {
        "td": SCRATCH / "hd_raw_td.png",
        "nm": SCRATCH / "hd_raw_nm.png",
        "xd": SCRATCH / "hd_raw_xd.png",
        "ring": SCRATCH / "hd_raw_ring.png",
    }
    for k, p in sources.items():
        if not p.exists():
            raise FileNotFoundError(f"Missing raw image: {p}")

    raw_imgs = {k: Image.open(p).convert("RGBA") for k, p in sources.items()}
    exported_x4: Dict[int, Image.Image] = {}
    exported_x2: Dict[int, Image.Image] = {}
    exported_x1: Dict[int, Image.Image] = {}

    for item_id, icon_id, old_id, (wx1, hx1), label, src_key, quad in ICON_SPECS:
        src = raw_imgs[src_key]
        if quad is not None:
            qx, qy = quad
            hw, hh = src.width // 2, src.height // 2
            crop = src.crop((qx * hw, qy * hh, (qx + 1) * hw, (qy + 1) * hh))
        else:
            crop = src.copy()

        cut = flood_fill_white_bg(crop)
        im_x4 = fit_to_canvas(cut, wx1 * 4, hx1 * 4, pad=2)
        im_x4 = add_crisp_contour(im_x4, color=(18, 8, 28, 235))
        im_x4 = fit_to_canvas(im_x4, wx1 * 4, hx1 * 4, pad=1)

        im_x3 = im_x4.resize((wx1 * 3, hx1 * 3), Image.Resampling.LANCZOS)
        im_x2 = im_x4.resize((wx1 * 2, hx1 * 2), Image.Resampling.LANCZOS)
        im_x1 = im_x4.resize((wx1 * 1, hx1 * 1), Image.Resampling.LANCZOS)

        for base in (ROOT / "data" / "icon", ROOT / "New" / "data" / "icon"):
            for z, im in ((1, im_x1), (2, im_x2), (3, im_x3), (4, im_x4)):
                zdir = base / f"x{z}"
                zdir.mkdir(parents=True, exist_ok=True)
                im.save(zdir / f"{icon_id}.png", "PNG")

        exported_x4[icon_id] = im_x4
        exported_x2[icon_id] = im_x2
        exported_x1[icon_id] = im_x1
        print(f"Exported #{item_id} -> icon #{icon_id} x4={im_x4.size} x1={im_x1.size}")

    # Build Comparison Sheet PNG
    build_comparison_png(exported_x4)
    # Build Interactive Live Studio HTML
    build_studio_html(exported_x4, exported_x2, exported_x1)


def build_comparison_png(exported_x4: Dict[int, Image.Image]) -> None:
    W, H = 1320, 760
    sheet = Image.new("RGBA", (W, H), (14, 15, 28, 255))
    d = ImageDraw.Draw(sheet)
    fb = ImageFont.truetype(str(FONT_BOLD), 24)
    fm = ImageFont.truetype(str(FONT_BOLD), 16)
    fs = ImageFont.truetype(str(FONT_REG), 13)

    d.rectangle((0, 0, W, 68), fill=(26, 20, 48, 255))
    d.text((28, 18), "3 BỘ TRANG BỊ HỦY DIỆT MỚI (#650–#662)  |  SO SÁNH CŨ (6310–6323) vs MỚI (31870–31882)", font=fb, fill=(255, 215, 92, 255))

    rows = [
        ("TRÁI ĐẤT (Hakai Lam Ngọc)", (58, 175, 255, 255), [
            (650, 6315, 31870, "Áo"), (651, 6316, 31871, "Quần"),
            (657, 6318, 31872, "Găng"), (658, 6317, 31873, "Giầy"), (656, 6323, 31882, "Nhẫn"),
        ]),
        ("NAMEK (Hakai Lục Bảo)", (72, 232, 150, 255), [
            (652, 6320, 31874, "Áo"), (653, 6321, 31875, "Quần"),
            (659, 6318, 31876, "Găng"), (660, 6322, 31877, "Giầy"), (656, 6323, 31882, "Nhẫn"),
        ]),
        ("XAYDA (Hakai Huyết Lôi)", (255, 92, 112, 255), [
            (654, 6310, 31878, "Áo"), (655, 6311, 31879, "Quần"),
            (661, 6318, 31880, "Găng"), (662, 6312, 31881, "Giầy"), (656, 6323, 31882, "Nhẫn"),
        ]),
    ]

    for ri, (title, accent, items) in enumerate(rows):
        y0 = 92 + ri * 218
        d.rounded_rectangle((22, y0, W - 22, y0 + 200), radius=14, fill=(22, 24, 42, 255), outline=accent, width=2)
        d.text((40, y0 + 12), title, font=fm, fill=accent)
        d.text((W - 220, y0 + 14), "CŨ  →  MỚI (x4)", font=fs, fill=(180, 188, 215, 255))

        for ci, (item_id, old_id, new_id, slot_name) in enumerate(items):
            x0 = 40 + ci * 250
            # Card
            d.rounded_rectangle((x0, y0 + 44, x0 + 234, y0 + 186), radius=10, fill=(32, 34, 56, 255), outline=(72, 76, 110, 255), width=1)
            d.text((x0 + 12, y0 + 50), f"{slot_name} #{item_id}", font=fm, fill=(255, 255, 255, 255))

            # Old icon
            old_p = ROOT / "New" / "data" / "icon" / "x4" / f"{old_id}.png"
            if old_p.exists():
                oi = Image.open(old_p).convert("RGBA")
                oi.thumbnail((68, 68), Image.Resampling.LANCZOS)
                sheet.paste(oi, (x0 + 16 + (68 - oi.width) // 2, y0 + 82 + (68 - oi.height) // 2), oi)
            d.text((x0 + 30, y0 + 158), f"#{old_id}", font=fs, fill=(165, 165, 185, 255))

            # Arrow
            d.text((x0 + 96, y0 + 104), "→", font=fb, fill=(255, 215, 92, 255))

            # New icon (glow box)
            d.rounded_rectangle((x0 + 126, y0 + 74, x0 + 220, y0 + 156), radius=8, fill=(48, 36, 78, 255), outline=accent, width=1)
            ni = exported_x4[new_id].copy()
            ni.thumbnail((82, 74), Image.Resampling.LANCZOS)
            sheet.paste(ni, (x0 + 132 + (82 - ni.width) // 2, y0 + 78 + (74 - ni.height) // 2), ni)
            d.text((x0 + 150, y0 + 158), f"#{new_id}", font=fs, fill=(255, 232, 128, 255))

    out_path = CONV_DIR / "huy_diet_3planets_comparison.png"
    sheet.save(out_path, "PNG")
    print(f"SAVED COMPARISON: {out_path}")


def build_studio_html(
    x4: Dict[int, Image.Image],
    x2: Dict[int, Image.Image],
    x1: Dict[int, Image.Image],
) -> None:
    def load_old_b64(iid: int, zoom: int) -> str:
        p = ROOT / "New" / "data" / "icon" / f"x{zoom}" / f"{iid}.png"
        if p.exists():
            return img_to_b64(Image.open(p).convert("RGBA"))
        return ""

    data = []
    stats_map = {
        650: ("Áo Hủy Diệt", 0, ["Giáp+3421", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        651: ("Quần Hủy Diệt", 0, ["HP+304K", "+32767 HP/30s", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        657: ("Găng Hủy Diệt", 0, ["Tấn công+21778", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        658: ("Giầy Hủy Diệt", 0, ["KI+243K", "+32767 KI/30s", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        652: ("Áo Hủy Diệt", 1, ["Giáp+3110", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        653: ("Quần Hủy Diệt", 1, ["HP+273K", "+32767 HP/30s", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        659: ("Găng Hủy Diệt", 1, ["Tấn công+20222", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        660: ("Giầy Hủy Diệt", 1, ["KI+273K", "+32767 KI/30s", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        654: ("Áo Hủy Diệt", 2, ["Giáp+4043", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        655: ("Quần Hủy Diệt", 2, ["HP+243K", "+32767 HP/30s", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        661: ("Găng Hủy Diệt", 2, ["Tấn công+23334", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        662: ("Giầy Hủy Diệt", 2, ["KI+258K", "+32767 KI/30s", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
        656: ("Nhẫn Hủy Diệt", 3, ["Chí mạng+50%", "Yêu cầu sức mạnh 5 tỉ", "Cấp 10", "Sức đánh+27%", "9 Sao Pha Lê", "Cường hóa tới ô sao pha lê 9", "Set Thần Hủy Diệt"]),
    }

    for item_id, new_id, old_id, _, label, src_key, _ in ICON_SPECS:
        name, gen, opts = stats_map[item_id]
        data.append({
            "itemId": item_id,
            "newId": new_id,
            "oldId": old_id,
            "label": label,
            "name": name,
            "planet": src_key,
            "opts": opts,
            "newImg": {1: img_to_b64(x1[new_id]), 2: img_to_b64(x2[new_id]), 4: img_to_b64(x4[new_id])},
            "oldImg": {1: load_old_b64(old_id, 1), 2: load_old_b64(old_id, 2), 4: load_old_b64(old_id, 4)},
        })

    html = f"""<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="UTF-8">
<title>Live Studio — 3 Bộ Trang Bị Hủy Diệt Mới (#650–#662)</title>
<style>
  :root {{
    --bg:#0b0c18; --card:#141629; --border:rgba(168,125,255,.32);
    --gold:#ffd659; --cyan:#54d8ff; --emerald:#48e596; --crimson:#ff5e78; --violet:#b87aff;
  }}
  * {{ box-sizing:border-box; margin:0; padding:0; }}
  body {{
    font-family:'Segoe UI',system-ui,sans-serif; background:radial-gradient(circle at 20% 0%,#1f143c 0%,var(--bg) 55%);
    color:#eef1ff; min-height:100vh; padding:24px;
  }}
  .wrap {{ max-width:1180px; margin:0 auto; }}
  header {{ display:flex; flex-wrap:wrap; justify-content:space-between; align-items:center; gap:14px; margin-bottom:20px; }}
  h1 {{ font-size:22px; background:linear-gradient(90deg,#ffd659,#ff8fd4,#64e0ff); -webkit-background-clip:text; -webkit-text-fill-color:transparent; }}
  .sub {{ font-size:13px; color:#a4adc8; margin-top:4px; }}
  .controls {{ display:flex; flex-wrap:wrap; gap:8px; }}
  button {{
    border:1px solid var(--border); background:#1c1f38; color:#e6e9ff; padding:8px 14px; border-radius:10px;
    cursor:pointer; font-weight:600; font-size:13px; transition:.18s;
  }}
  button:hover {{ border-color:var(--gold); }}
  button.active {{ background:linear-gradient(135deg,#6735d8,#b446ff); border-color:#ffd659; color:#fff; }}
  .grid {{ display:grid; grid-template-columns:1.25fr .9fr; gap:18px; align-items:start; }}
  @media(max-width:900px) {{ .grid {{ grid-template-columns:1fr; }} }}
  .panel {{
    background:rgba(20,22,41,.92); border:1px solid var(--border); border-radius:16px; padding:18px;
    box-shadow:0 16px 40px rgba(0,0,0,.45);
  }}
  .nro-bag {{
    background:#d6b88e; border:4px solid #6b3d1e; border-radius:12px; padding:10px;
    box-shadow:inset 0 0 0 2px #f2dfc2;
  }}
  .nro-head {{
    background:#533219; color:#ffe07d; padding:6px 10px; border-radius:6px; font-weight:700; font-size:14px;
    margin-bottom:8px; display:flex; justify-content:space-between;
  }}
  .nro-row {{
    display:flex; align-items:center; gap:12px; background:#e7d2b1; border:2px solid #9f7146;
    border-radius:8px; padding:8px 10px; margin-bottom:7px; cursor:pointer; transition:.15s;
  }}
  .nro-row:hover, .nro-row.sel {{ background:#fff1c9; border-color:#ff9d00; transform:translateX(3px); }}
  .icon-box {{
    width:72px; height:64px; display:flex; align-items:center; justify-content:center;
    background:linear-gradient(135deg,#251b3f,#15182e); border-radius:8px;
    border:2px solid #ffd659; position:relative; flex-shrink:0;
  }}
  .icon-box.old {{ border-color:#666; background:#2b2b34; }}
  .icon-box img {{ image-rendering:pixelated; max-width:94%; max-height:92%; }}
  .badge-lvl {{
    position:absolute; right:3px; bottom:2px; font-size:10px; font-weight:800; color:#ffe05a;
    text-shadow:0 1px 2px #000;
  }}
  .row-name {{ font-weight:800; color:#2b1507; font-size:14px; }}
  .row-opt {{ color:#0a58a8; font-size:12px; font-weight:600; margin-top:2px; }}
  .cmp-row {{ display:grid; grid-template-columns:repeat(5,1fr); gap:10px; margin-top:16px; }}
  .cmp-card {{
    background:#1b1d34; border:1px solid rgba(255,255,255,.1); border-radius:10px; padding:10px; text-align:center;
    cursor:pointer;
  }}
  .cmp-card.sel {{ border-color:var(--gold); }}
  .cmp-card img {{ max-height:56px; max-width:100%; }}
  .tooltip {{
    background:linear-gradient(180deg,#1a1728,#0f0d1b); border:2px solid var(--gold); border-radius:12px; padding:18px;
  }}
  .tt-top {{ display:flex; gap:14px; align-items:center; margin-bottom:14px; }}
  .tt-icon {{
    width:92px; height:84px; background:radial-gradient(circle,#43267a,#141122); border:2px solid var(--gold);
    border-radius:12px; display:flex; align-items:center; justify-content:center;
  }}
  .tt-icon img {{ max-width:88%; max-height:86%; }}
  .tt-title {{ font-size:19px; font-weight:800; color:#ffe27a; }}
  .tt-meta {{ font-size:12px; color:#a4adc8; margin-top:3px; }}
  .opt-line {{ font-size:13px; padding:4px 0; border-bottom:1px dashed rgba(255,255,255,.08); }}
  .opt-stat {{ color:#73d6ff; font-weight:600; }}
  .opt-skh {{ color:#ffd966; font-weight:700; }}
  .opt-desc {{ color:#c9b2ff; font-size:12px; margin-top:10px; line-height:1.55; }}
</style>
</head>
<body>
<div class="wrap">
  <header>
    <div>
      <h1>LIVE STUDIO — 3 BỘ TRANG BỊ HỦY DIỆT MỚI (#650–#662)</h1>
      <div class="sub">Icon mới hoàn toàn <b>#31870–#31882</b> (đủ x1/x2/x3/x4) · Phôi Hủy Diệt <b>+10</b> · +20% MAX · <b>9 Sao SĐ</b></div>
    </div>
    <div class="controls">
      <button class="active" data-p="td">Trái Đất</button>
      <button data-p="nm">Namek</button>
      <button data-p="xd">Xayda</button>
      <button id="toggleMode" class="active">Chế độ: MỚI (#31870–#31882)</button>
      <button data-z="1">1×</button>
      <button data-z="2">2×</button>
      <button class="active" data-z="4">4×</button>
    </div>
  </header>

  <div class="grid">
    <div class="panel">
      <div class="nro-bag">
        <div class="nro-head"><span id="bagTitle">Hành Trang — Set Hủy Diệt Trái Đất (+10)</span><span>5/5 · Lôi Thần Hắc Ám</span></div>
        <div id="bagRows"></div>
      </div>
      <div class="cmp-row" id="cmpRow"></div>
    </div>
    <div class="panel">
      <div class="tooltip" id="tooltipBox"></div>
    </div>
  </div>
</div>
<script>
const ITEMS = {json.dumps(data, ensure_ascii=False)};
const TITLES = {{ td:'Trái Đất (Hakai Lam Ngọc)', nm:'Namek (Hakai Lục Bảo)', xd:'Xayda (Hakai Huyết Lôi)' }};
let planet = 'td', zoom = 4, showNew = true, selId = 650;

function getSet() {{
  return ITEMS.filter(x => x.planet === planet || x.planet === 'ring');
}}
function render() {{
  const set = getSet();
  if (!set.some(x => x.itemId === selId)) selId = set[0].itemId;
  document.getElementById('bagTitle').textContent = 'Hành Trang — ' + TITLES[planet];
  const bagRows = document.getElementById('bagRows');
  bagRows.innerHTML = set.map(it => {{
    const src = showNew ? it.newImg[zoom] : it.oldImg[zoom];
    const idShown = showNew ? it.newId : it.oldId;
    return `<div class="nro-row ${{it.itemId===selId?'sel':''}}" onclick="selId=${{it.itemId}};render()">
      <div class="icon-box ${{showNew?'':'old'}}"><img src="${{src}}" style="transform:scale(${{zoom===1?1.8:1}})"><span class="badge-lvl">+10</span></div>
      <div>
        <div class="row-name">${{it.name}} <small style="color:#774b24">(#${{it.itemId}} · icon #${{idShown}})</small></div>
        <div class="row-opt">${{it.opts[0]}} · ${{it.opts[3]}} · ${{it.opts[4]}}</div>
      </div>
    </div>`;
  }}).join('');

  document.getElementById('cmpRow').innerHTML = set.map(it => `
    <div class="cmp-card ${{it.itemId===selId?'sel':''}}" onclick="selId=${{it.itemId}};render()">
      <img src="${{it.oldImg[4]}}" style="opacity:.7"><div style="font-size:10px;color:#888">#${{it.oldId}}</div>
      <div style="color:#ffd659;font-size:12px">↓</div>
      <img src="${{it.newImg[4]}}"><div style="font-size:10px;color:#ffd659;font-weight:700">#${{it.newId}}</div>
    </div>`).join('');

  const cur = set.find(x => x.itemId === selId);
  const src = showNew ? cur.newImg[4] : cur.oldImg[4];
  document.getElementById('tooltipBox').innerHTML = `
    <div class="tt-top">
      <div class="tt-icon"><img src="${{src}}"></div>
      <div>
        <div class="tt-title">${{cur.label}} [+10]</div>
        <div class="tt-meta">Item #${{cur.itemId}} · Icon cũ #${{cur.oldId}} → Icon mới <b style="color:#ffd659">#${{cur.newId}}</b></div>
      </div>
    </div>
    ${{cur.opts.map(o => `<div class="opt-line ${{o.startsWith('Set ')?'opt-skh':'opt-stat'}}">${{o}}</div>`).join('')}}
    <div class="opt-desc">
      <b style="color:#ffd659">[2 món]</b> +5% chí mạng, +15% sát thương chí mạng<br>
      <b style="color:#ffd659">[4 món]</b> +25% sát thương chí mạng, bỏ qua né đòn Boss<br>
      <b style="color:#ffd659">[5 món]</b> Xuyên 50% khiên Boss, phá khiên x2, +35% ST lên Boss + <b>Hào quang Lôi Thần Hắc Ám</b>
    </div>
  `;
}}

document.querySelectorAll('[data-p]').forEach(b => b.onclick = () => {{
  document.querySelectorAll('[data-p]').forEach(x => x.classList.remove('active'));
  b.classList.add('active'); planet = b.dataset.p; render();
}});
document.querySelectorAll('[data-z]').forEach(b => b.onclick = () => {{
  document.querySelectorAll('[data-z]').forEach(x => x.classList.remove('active'));
  b.classList.add('active'); zoom = +b.dataset.z; render();
}});
document.getElementById('toggleMode').onclick = (e) => {{
  showNew = !showNew;
  e.target.textContent = showNew ? 'Chế độ: MỚI (#31870–#31882)' : 'Chế độ: CŨ (#6310–#6323)';
  e.target.classList.toggle('active', showNew);
  render();
}};
render();
</script>
</body>
</html>
"""
    out = CONV_DIR / "huy_diet_3planets_studio.html"
    out.write_text(html, encoding="utf-8")
    print(f"SAVED STUDIO HTML: {out}")


if __name__ == "__main__":
    main()
