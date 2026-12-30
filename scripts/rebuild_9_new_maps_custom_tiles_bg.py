# -*- coding: utf-8 -*-
"""Rebuild ALL 9 new maps (167, 186, 187, 188, 193, 195, 196, 197, 200) from scratch:
  - 9 brand-new custom tilesets (tile_id = 43..51, 12 tiles each, x1..x4)
  - 9 brand-new 4-layer seamless parallax backgrounds (bg_id = 34..42, b<bg>0..3, x1..x4)
  - Appends tilesets 43..51 into data/map/tile_set_Info & New/data/map/tile_set_Info (preserves 1..42!)
  - 9 brand-new sculpted multi-platform tile_map_data layouts (NO recycled maps!)
  - Re-aligned item_bg_map_data (using custom props 597..628), eff_map (using 330..339)
  - Idempotent SQL: scripts/rebuild_9_new_maps_custom_all.sql (UTF-8 no BOM, LF, NO USE, NO DELETE)
  - Visual previews in artifact dir:
      * rebuild_9_maps_full_preview.png
      * rebuild_9_maps_studio.html

All binary outputs written byte-identically to BOTH data/ and New/data/.
Note: data/res/x<zoom>/* files use PNG format with NO .png extension (exact NRO convention).
"""
from __future__ import annotations

import base64
import io
import json
import math
import pathlib
import random
import struct
from typing import Callable, Dict, List, Tuple

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = pathlib.Path(__file__).resolve().parents[1]
ARTIFACT_DIR = pathlib.Path(
    r"C:\Users\dangc\.gemini\antigravity\brain\5a7a8e59-a607-4d18-a7a3-e2b71cddfd4e"
)
OUT_ROOTS = [ROOT / "data", ROOT / "New" / "data"]

FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\segoeuib.ttf")
if not FONT_BOLD.exists():
    FONT_BOLD = pathlib.Path(r"C:\Windows\Fonts\arialbd.ttf")
FONT_REG = pathlib.Path(r"C:\Windows\Fonts\segoeui.ttf")
if not FONT_REG.exists():
    FONT_REG = FONT_BOLD


def load_font(sz: int, bold: bool = True) -> ImageFont.FreeTypeFont:
    return ImageFont.truetype(str(FONT_BOLD if bold else FONT_REG), sz)


# NRO collision bitmasks
T_TOP = 2
T_LEFT = 4
T_RIGHT = 8
T_BRIDGE = 1024
T_SOLIDGROUND = 4096

# Exact 9 rebuilt map themes
# (map_id, name, tile_id, bg_id, planet_id, w_tiles, h_tiles, zones, max_p)
MAP_SPECS = [
    (167, "Tháp Vô Tận — Sảnh Chờ", 51, 42, 0, 40, 20, 10, 15),
    (186, "Lãnh Địa Trái Đất", 43, 34, 0, 56, 20, 1, 50),
    (187, "Lãnh Địa Namếc", 44, 35, 1, 56, 20, 1, 50),
    (188, "Lãnh Địa Xayda", 45, 36, 2, 56, 21, 1, 50),
    (193, "Lõi Hủy Diệt U6", 46, 37, 2, 70, 21, 8, 15),
    (195, "Địa Ngục Dung Nham", 49, 40, 2, 70, 20, 8, 15),
    (196, "Lâu Đài Ma Vương", 50, 41, 2, 64, 24, 8, 15),
    (197, "Vực Băng & Biển Sâu Ma Giới", 47, 38, 2, 70, 24, 8, 15),
    (200, "Cung Điện Tối Thượng", 48, 39, 0, 52, 20, 6, 15),
]

# Theme palettes for tilesets 43..51
# Each palette defines distinct cel-shaded Dragon Ball rock/masonry/grass/veins
TILE_PALETTES: Dict[int, Dict[str, Tuple[int, int, int]]] = {
    43: {  # 186 - Earth Fortress
        "top_hi": (118, 224, 104), "top_mid": (58, 168, 72), "top_lo": (34, 112, 48),
        "stone_hi": (214, 184, 128), "stone_mid": (176, 142, 92), "stone_lo": (122, 94, 58),
        "vein": (244, 224, 168), "outline": (42, 34, 22), "accent": (248, 204, 72),
    },
    44: {  # 187 - Namek Sacred Jade
        "top_hi": (88, 238, 198), "top_mid": (32, 182, 148), "top_lo": (18, 120, 98),
        "stone_hi": (82, 162, 152), "stone_mid": (46, 116, 112), "stone_lo": (28, 74, 76),
        "vein": (132, 255, 218), "outline": (14, 42, 44), "accent": (242, 222, 96),
    },
    45: {  # 188 - Saiyan Battle Alloy
        "top_hi": (176, 186, 204), "top_mid": (114, 124, 146), "top_lo": (72, 78, 96),
        "stone_hi": (106, 78, 86), "stone_mid": (74, 52, 62), "stone_lo": (46, 32, 40),
        "vein": (255, 138, 56), "outline": (24, 18, 24), "accent": (255, 92, 68),
    },
    46: {  # 193 - Universe 6 Destruction Core
        "top_hi": (162, 82, 248), "top_mid": (96, 42, 168), "top_lo": (56, 22, 108),
        "stone_hi": (76, 54, 112), "stone_mid": (48, 32, 76), "stone_lo": (26, 16, 46),
        "vein": (255, 92, 236), "outline": (16, 8, 28), "accent": (255, 142, 255),
    },
    47: {  # 197 - Ice Abyss & Deep Sea
        "top_hi": (212, 250, 255), "top_mid": (118, 218, 246), "top_lo": (54, 148, 202),
        "stone_hi": (66, 126, 184), "stone_mid": (38, 82, 136), "stone_lo": (20, 48, 92),
        "vein": (152, 246, 255), "outline": (12, 34, 62), "accent": (92, 234, 255),
    },
    48: {  # 200 - Supreme Celestial Palace
        "top_hi": (255, 252, 234), "top_mid": (248, 214, 112), "top_lo": (198, 152, 54),
        "stone_hi": (242, 244, 252), "stone_mid": (208, 216, 234), "stone_lo": (156, 168, 196),
        "vein": (92, 198, 255), "outline": (68, 56, 36), "accent": (255, 224, 92),
    },
    49: {  # 195 - Volcanic Lava Hell (DARK BASALT + GLOWING LAVA!)
        "top_hi": (255, 138, 46), "top_mid": (132, 54, 38), "top_lo": (68, 28, 24),
        "stone_hi": (78, 48, 46), "stone_mid": (48, 28, 30), "stone_lo": (28, 14, 18),
        "vein": (255, 112, 22), "outline": (18, 8, 10), "accent": (255, 218, 62),
    },
    50: {  # 196 - Demon King Castle
        "top_hi": (128, 92, 168), "top_mid": (76, 48, 108), "top_lo": (44, 28, 68),
        "stone_hi": (66, 56, 86), "stone_mid": (44, 36, 62), "stone_lo": (24, 18, 38),
        "vein": (72, 242, 188), "outline": (14, 10, 22), "accent": (192, 92, 255),
    },
    51: {  # 167 - Endless Tower Sanctuary
        "top_hi": (122, 218, 255), "top_mid": (58, 118, 182), "top_lo": (32, 68, 116),
        "stone_hi": (88, 104, 142), "stone_mid": (56, 68, 102), "stone_lo": (34, 42, 68),
        "vein": (255, 224, 112), "outline": (16, 22, 42), "accent": (118, 242, 255),
    },
}


def save_png_bytes(img: Image.Image) -> bytes:
    buf = io.BytesIO()
    img.save(buf, format="PNG", optimize=True)
    return buf.getvalue()


def write_res(rel_name: str, img_x4: Image.Image) -> None:
    """Write PNG bytes with NO extension to data/res/x{1..4}/ and New/data/res/x{1..4}/."""
    w4, h4 = img_x4.size
    for z in (4, 3, 2, 1):
        if z == 4:
            out_img = img_x4
        else:
            nw = max(1, round(w4 * z / 4))
            nh = max(1, round(h4 * z / 4))
            out_img = img_x4.resize((nw, nh), Image.Resampling.LANCZOS)
        raw = save_png_bytes(out_img)
        for root in OUT_ROOTS:
            d = root / "res" / f"x{z}"
            d.mkdir(parents=True, exist_ok=True)
            (d / rel_name).write_bytes(raw)


def _draw_masonry_block(d: ImageDraw.ImageDraw, S: int, p: Dict[str, Tuple[int, int, int]], variant: int, glowing: bool = False) -> None:
    """Crisp seamless cel-shaded masonry/rock interior block."""
    d.rectangle((0, 0, S - 1, S - 1), fill=p["stone_mid"] + (255,))
    # Ashlar brick courses (seamless horizontally & vertically)
    bh = S // 2
    out = p["outline"] + (220,)
    for row in range(2):
        y0 = row * bh
        offset = 0 if row == 0 else S // 2
        for col in range(-1, 3):
            x0 = col * S + offset
            # Slight brick bevel shading
            d.rectangle((x0 + 3, y0 + 3, x0 + S - 4, y0 + bh - 4), fill=p["stone_mid"] + (255,))
            d.rectangle((x0 + 3, y0 + 3, x0 + S - 4, y0 + 10), fill=p["stone_hi"] + (210,))
            d.rectangle((x0 + 3, y0 + bh - 10, x0 + S - 4, y0 + bh - 4), fill=p["stone_lo"] + (220,))
            # Mortar line
            d.rectangle((x0, y0, x0 + S - 1, y0 + bh - 1), outline=out, width=3)

    if variant == 5:
        # Subtle organic anime stone fissures / glowing veins (no repetitive X-grid!)
        vc = p["vein"] + (195,)
        ac = p["accent"] + (210,)
        d.line([(S * 0.22, S * 0.08), (S * 0.36, S * 0.38), (S * 0.30, S * 0.62), (S * 0.48, S * 0.90)], fill=vc, width=3)
        if glowing:
            d.line([(S * 0.36, S * 0.38), (S * 0.64, S * 0.50), (S * 0.78, S * 0.74)], fill=ac, width=2)
        d.ellipse((S * 0.68 - 3, S * 0.24 - 3, S * 0.68 + 3, S * 0.24 + 3), fill=ac, outline=out, width=1)


def build_tileset(tile_id: int) -> List[Image.Image]:
    """Generate 12 crisp 96x96 (x4 = 4x24px) tiles for tile_id."""
    p = TILE_PALETTES[tile_id]
    glowing = tile_id in (44, 45, 46, 47, 49, 50, 51)
    S = 96  # x4 size (x1 = 24px!)
    out = p["outline"] + (255,)
    tiles_x4: List[Image.Image] = []

    def make_top(left_cap: bool, right_cap: bool) -> Image.Image:
        img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        _draw_masonry_block(d, S, p, 4, glowing)
        # Carve upper corners transparently if cap
        top_band = 30
        if left_cap:
            d.rectangle((0, 0, 12, S), fill=(0, 0, 0, 0))
            d.rounded_rectangle((6, 0, S + 24, S + 16), radius=18, fill=p["stone_mid"] + (255,), outline=out, width=4)
        if right_cap:
            d.rectangle((S - 12, 0, S, S), fill=(0, 0, 0, 0))
            d.rounded_rectangle((-24, 0, S - 6, S + 16), radius=18, fill=p["stone_mid"] + (255,), outline=out, width=4)
        # Top cap rim (grass / marble / lava crust / ice / alloy!)
        x0 = 4 if left_cap else 0
        x1 = S - 4 if right_cap else S
        d.rounded_rectangle((x0, 0, x1, top_band + 8), radius=10 if (left_cap or right_cap) else 0, fill=p["top_lo"] + (255,))
        d.rectangle((x0 + (2 if left_cap else 0), 4, x1 - (2 if right_cap else 0), top_band - 2), fill=p["top_mid"] + (255,))
        d.rectangle((x0 + (2 if left_cap else 0), 4, x1 - (2 if right_cap else 0), 14), fill=p["top_hi"] + (255,))
        # Scalloped overhanging lip / drips for organic anime feel
        for i in range(4):
            cx = 12 + i * 24
            if (left_cap and cx < 14) or (right_cap and cx > S - 14):
                continue
            d.pieslice((cx - 12, top_band - 10, cx + 12, top_band + 18), start=0, end=180, fill=p["top_mid"] + (255,), outline=out, width=3)
        # Crisp top edge ink
        d.line([(x0, 2), (x1, 2)], fill=out, width=4)
        if left_cap:
            d.line([(4, 2), (4, S - 1)], fill=out, width=4)
        if right_cap:
            d.line([(S - 5, 2), (S - 5, S - 1)], fill=out, width=4)
        # Glowing vein accent along trim for fantasy/volcanic themes
        if glowing:
            d.line([(x0 + 6, 17), (x1 - 6, 17)], fill=p["vein"] + (235,), width=3)
        return img

    def make_bridge(left_cap: bool, right_cap: bool) -> Image.Image:
        img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        x0 = 6 if left_cap else 0
        x1 = S - 6 if right_cap else S
        # Sleek floating ledge / ornate bridge (height ~56px with tapered underside)
        rad = 14 if (left_cap or right_cap) else 0
        d.rounded_rectangle((x0, 2, x1, 56), radius=rad, fill=p["stone_mid"] + (255,), outline=out, width=4)
        d.rectangle((x0 + (4 if left_cap else 0), 4, x1 - (4 if right_cap else 0), 26), fill=p["top_mid"] + (255,))
        d.rectangle((x0 + (4 if left_cap else 0), 4, x1 - (4 if right_cap else 0), 13), fill=p["top_hi"] + (255,))
        d.line([(x0 + 2, 26), (x1 - 2, 26)], fill=out, width=3)
        # Decorative carved tooth/corbel underside
        for i in range(3):
            ux = 14 + i * 28
            if x0 + 6 <= ux <= x1 - 14:
                d.polygon([(ux, 54), (ux + 12, 70), (ux + 24, 54)], fill=p["stone_lo"] + (255,), outline=out, width=3)
        if glowing:
            d.line([(x0 + 6, 39), (x1 - 6, 39)], fill=p["vein"] + (240,), width=4)
        return img

    # 1: Top center
    tiles_x4.append(make_top(False, False))
    # 2: Top left corner
    tiles_x4.append(make_top(True, False))
    # 3: Top right corner
    tiles_x4.append(make_top(False, True))

    # 4: Solid core
    t4 = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    _draw_masonry_block(ImageDraw.Draw(t4), S, p, 4, glowing)
    tiles_x4.append(t4)

    # 5: Solid core variant (veined/cracked/glowing)
    t5 = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    _draw_masonry_block(ImageDraw.Draw(t5), S, p, 5, glowing)
    tiles_x4.append(t5)

    # 6: Left vertical cliff wall
    t6 = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d6 = ImageDraw.Draw(t6)
    _draw_masonry_block(d6, S, p, 4, glowing)
    d6.rectangle((0, 0, 8, S), fill=(0, 0, 0, 0))
    d6.rectangle((8, 0, 18, S), fill=p["stone_hi"] + (240,))
    d6.line([(8, 0), (8, S - 1)], fill=out, width=5)
    tiles_x4.append(t6)

    # 7: Right vertical cliff wall
    t7 = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d7 = ImageDraw.Draw(t7)
    _draw_masonry_block(d7, S, p, 4, glowing)
    d7.rectangle((S - 8, 0, S, S), fill=(0, 0, 0, 0))
    d7.rectangle((S - 18, 0, S - 8, S), fill=p["stone_lo"] + (255,))
    d7.line([(S - 9, 0), (S - 9, S - 1)], fill=out, width=5)
    tiles_x4.append(t7)

    # 8, 9, 10: Bridge/platform center, left, right
    tiles_x4.append(make_bridge(False, False))
    tiles_x4.append(make_bridge(True, False))
    tiles_x4.append(make_bridge(False, True))

    # 11: Non-blocking ornate support pillar underneath platforms (so nothing floats!)
    t11 = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d11 = ImageDraw.Draw(t11)
    d11.rectangle((22, 0, S - 22, S), fill=p["stone_lo"] + (225,), outline=out, width=4)
    d11.rectangle((30, 0, 44, S), fill=p["stone_hi"] + (165,))
    d11.rectangle((54, 0, S - 28, S), fill=p["stone_mid"] + (200,))
    if glowing:
        d11.rectangle((45, 0, 51, S), fill=p["vein"] + (210,))
    # Fluted horizontal ring accent
    d11.rectangle((16, S // 2 - 7, S - 16, S // 2 + 7), fill=p["stone_mid"] + (245,), outline=out, width=3)
    tiles_x4.append(t11)

    # 12: Outer map boundary wall
    t12 = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d12 = ImageDraw.Draw(t12)
    _draw_masonry_block(d12, S, p, 5, glowing)
    d12.rectangle((0, 0, S - 1, S - 1), outline=out, width=5)
    tiles_x4.append(t12)

    for idx, im in enumerate(tiles_x4, start=1):
        write_res(f"{tile_id}${idx}", im)
    return tiles_x4


def _seamless_ridge(w: int, base_y: int, amp: float, freqs: List[Tuple[int, float, float]]) -> List[float]:
    """Generate a perfectly periodic horizontal silhouette so parallax tiles seamlessly."""
    ys = []
    for x in range(w):
        ang = 2.0 * math.pi * x / w
        y = base_y
        for k, a, ph in freqs:
            y -= amp * a * math.sin(k * ang + ph)
        ys.append(y)
    return ys


def build_parallax_bg(bg_id: int) -> List[Image.Image]:
    """Generate 4 seamless parallax layers b<bg_id>0..3 (at x4, scaled cleanly to x1..x3).
    Note NRO layer order: layer 3 is farthest sky, layer 0 is nearest horizon.
    """
    # x4 dimensions (x2 = 416x268, 416x200, 416x160, 416x128)
    W = 832
    H3, H2, H1, H0 = 536, 400, 320, 256

    themes = {
        34: {  # Map 186 - Earth Sunset Citadel
            "sky_top": (48, 128, 224), "sky_mid": (132, 198, 248), "sky_bot": (255, 222, 168),
            "l2": (72, 134, 152), "l1": (54, 138, 92), "l0": (38, 118, 62),
            "accent": (255, 232, 146), "mode": "earth",
        },
        35: {  # Map 187 - Namek Triple-Sun Emerald
            "sky_top": (64, 198, 172), "sky_mid": (132, 236, 206), "sky_bot": (212, 252, 224),
            "l2": (48, 156, 138), "l1": (36, 146, 112), "l0": (22, 118, 86),
            "accent": (255, 248, 192), "mode": "namek",
        },
        36: {  # Map 188 - Planet Vegeta Crimson Night
            "sky_top": (42, 18, 52), "sky_mid": (118, 34, 62), "sky_bot": (196, 78, 58),
            "l2": (78, 36, 56), "l1": (58, 28, 44), "l0": (38, 20, 32),
            "accent": (255, 162, 92), "mode": "vegeta",
        },
        37: {  # Map 193 - Universe 6 Hakai Void
            "sky_top": (18, 8, 38), "sky_mid": (62, 18, 102), "sky_bot": (146, 38, 168),
            "l2": (52, 24, 86), "l1": (36, 16, 62), "l0": (24, 12, 42),
            "accent": (255, 112, 242), "mode": "hakai",
        },
        38: {  # Map 197 - Ice Abyss & Deep Sea Aurora
            "sky_top": (8, 22, 52), "sky_mid": (16, 68, 118), "sky_bot": (36, 158, 198),
            "l2": (28, 92, 148), "l1": (20, 74, 128), "l0": (14, 52, 96),
            "accent": (112, 255, 226), "mode": "ocean_ice",
        },
        39: {  # Map 200 - Supreme Celestial Palace
            "sky_top": (58, 146, 238), "sky_mid": (152, 214, 255), "sky_bot": (255, 236, 178),
            "l2": (224, 216, 198), "l1": (244, 226, 168), "l0": (214, 176, 88),
            "accent": (255, 246, 198), "mode": "palace",
        },
        40: {  # Map 195 - Volcanic Lava Hell (DARK VOLCANIC SKY!)
            "sky_top": (32, 8, 12), "sky_mid": (112, 22, 16), "sky_bot": (226, 82, 22),
            "l2": (64, 20, 18), "l1": (44, 14, 14), "l0": (28, 10, 12),
            "accent": (255, 196, 46), "mode": "hell",
        },
        41: {  # Map 196 - Demon King Blood-Moon Castle
            "sky_top": (18, 10, 32), "sky_mid": (48, 22, 68), "sky_bot": (118, 38, 72),
            "l2": (38, 22, 54), "l1": (28, 18, 42), "l0": (18, 12, 28),
            "accent": (255, 88, 126), "mode": "castle",
        },
        42: {  # Map 167 - Endless Tower Astral Cosmos
            "sky_top": (12, 24, 58), "sky_mid": (32, 68, 138), "sky_bot": (88, 168, 228),
            "l2": (36, 66, 118), "l1": (26, 48, 92), "l0": (18, 34, 68),
            "accent": (146, 242, 255), "mode": "tower",
        },
    }
    th = themes[bg_id]
    mode = th["mode"]
    rng = random.Random(bg_id * 997)

    # Layer 3: Seamless sky gradient + celestial bodies/aurora/stars
    b3 = Image.new("RGBA", (W, H3), (0, 0, 0, 255))
    d3 = ImageDraw.Draw(b3)
    for y in range(H3):
        u = y / max(1, H3 - 1)
        if u < 0.55:
            t = u / 0.55
            c = tuple(int(th["sky_top"][i] + (th["sky_mid"][i] - th["sky_top"][i]) * t) for i in range(3))
        else:
            t = (u - 0.55) / 0.45
            c = tuple(int(th["sky_mid"][i] + (th["sky_bot"][i] - th["sky_mid"][i]) * t) for i in range(3))
        d3.line([(0, y), (W, y)], fill=c + (255,))

    # Celestial embellishments
    if mode in ("vegeta", "hakai", "castle", "tower", "ocean_ice", "hell"):
        for _ in range(56):
            sx, sy = rng.randint(12, W - 12), rng.randint(12, int(H3 * 0.65))
            sr = rng.choice([2, 2, 3, 4])
            col = (255, 192, 92, 210) if mode == "hell" else (240, 250, 255, rng.randint(120, 240))
            d3.ellipse((sx - sr, sy - sr, sx + sr, sy + sr), fill=col)

    ov3 = Image.new("RGBA", (W, H3), (0, 0, 0, 0))
    od3 = ImageDraw.Draw(ov3)
    if mode == "namek":
        for mx, my, mr in [(200, 140, 42), (420, 110, 34), (620, 165, 28)]:
            od3.ellipse((mx - mr - 14, my - mr - 14, mx + mr + 14, my + mr + 14), fill=(255, 255, 210, 95))
            od3.ellipse((mx - mr, my - mr, mx + mr, my + mr), fill=(255, 252, 224, 240))
    elif mode in ("vegeta", "castle", "hakai"):
        mx, my, mr = W // 2, 165, 76
        od3.ellipse((mx - mr - 28, my - mr - 28, mx + mr + 28, my + mr + 28), fill=th["accent"] + (75,))
        mcol = (255, 86, 98, 235) if mode == "castle" else (208, 92, 255, 235) if mode == "hakai" else (255, 152, 82, 235)
        od3.ellipse((mx - mr, my - mr, mx + mr, my + mr), fill=mcol)
        if mode == "hakai":
            od3.arc((mx - 128, my - 26, mx + 128, my + 26), start=0, end=360, fill=(255, 186, 255, 210), width=8)
    elif mode == "ocean_ice":
        # Shimmering aurora ribbons
        for ai, ay in enumerate([130, 185]):
            pts = [(x, ay + math.sin(2 * math.pi * x / W * 2 + ai) * 32) for x in range(0, W + 1, 16)]
            od3.line(pts, fill=(82, 255, 214, 95) if ai == 0 else (112, 198, 255, 85), width=28)
    elif mode == "hell":
        # Rising glowing magma haze at bottom + glowing crimson sun behind smoke
        od3.ellipse((340, 210, 500, 370), fill=(255, 112, 28, 125))
        od3.ellipse((368, 238, 472, 342), fill=(255, 186, 56, 175))
    elif mode == "palace":
        # Celestial golden halo sun rays
        cx, cy = W // 2, 150
        for i in range(8):
            ang = i * math.pi / 4
            p1 = (cx + math.cos(ang - 0.14) * 340, cy + math.sin(ang - 0.14) * 340)
            p2 = (cx + math.cos(ang + 0.14) * 340, cy + math.sin(ang + 0.14) * 340)
            od3.polygon([(cx, cy), p1, p2], fill=(255, 248, 196, 38))
        od3.ellipse((cx - 56, cy - 56, cx + 56, cy + 56), fill=(255, 252, 226, 230))
    elif mode == "tower":
        # Colossal distant Endless Tower silhouette piercing clouds
        od3.polygon([(W // 2 - 42, H3), (W // 2 - 22, 60), (W // 2, 20), (W // 2 + 22, 60), (W // 2 + 42, H3)], fill=(62, 126, 198, 160))
        od3.arc((W // 2 - 110, 120, W // 2 + 110, 168), start=0, end=360, fill=(138, 248, 255, 170), width=6)
    elif mode == "earth":
        # Soft sunlit clouds (periodic)
        for cx, cy, cw, ch in [(160, 170, 150, 44), (560, 140, 180, 50), (800, 210, 120, 36)]:
            od3.ellipse((cx - cw // 2, cy - ch // 2, cx + cw // 2, cy + ch // 2), fill=(255, 252, 244, 140))
    b3.alpha_composite(ov3.filter(ImageFilter.GaussianBlur(radius=6)))

    # Helper to draw seamless mountain/silhouette layer with spires/volcanoes/castles
    def make_ridge_layer(H: int, base_y: int, amp: float, freqs: List[Tuple[int, float, float]], fill: Tuple[int, int, int], alpha: int, extra_fn: Callable[[ImageDraw.ImageDraw], None] | None = None) -> Image.Image:
        img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        ys = _seamless_ridge(W, base_y, amp, freqs)
        poly = [(x, ys[x]) for x in range(W)] + [(W - 1, H), (0, H)]
        d.polygon(poly, fill=fill + (alpha,))
        # Top atmospheric rim highlight
        rim = [(x, ys[x]) for x in range(0, W, 4)]
        rim_col = tuple(min(255, fill[i] + 38) for i in range(3)) + (min(255, alpha),)
        d.line(rim, fill=rim_col, width=4)
        if extra_fn:
            extra_fn(d)
        return img

    def extra_l2(d: ImageDraw.ImageDraw) -> None:
        if mode == "hell":
            # Erupting volcanic cones with glowing lava rivers!
            for vx in (208, 624):
                d.polygon([(vx - 110, H2), (vx - 26, 95), (vx + 26, 95), (vx + 110, H2)], fill=(48, 16, 16, 255))
                d.ellipse((vx - 28, 86, vx + 28, 108), fill=(255, 118, 22, 255))
                d.line([(vx, 98), (vx - 18, 220), (vx - 6, H2)], fill=(255, 146, 32, 235), width=7)
                d.line([(vx + 6, 98), (vx + 22, 240), (vx + 14, H2)], fill=(255, 92, 22, 225), width=5)
        elif mode == "castle":
            # Gothic spire silhouettes
            for cx in (180, 416, 650):
                d.rectangle((cx - 28, 110, cx + 28, H2), fill=(24, 14, 38, 255))
                d.polygon([(cx - 34, 112), (cx, 38), (cx + 34, 112)], fill=(36, 18, 56, 255))
                d.ellipse((cx - 7, 152, cx + 7, 174), fill=(255, 92, 138, 220))
        elif mode == "palace":
            for sx in (150, 416, 680):
                d.rectangle((sx - 24, 130, sx + 24, H2), fill=(248, 244, 232, 245))
                d.polygon([(sx - 30, 132), (sx, 68), (sx + 30, 132)], fill=(248, 206, 86, 245))
        elif mode == "namek":
            for tx in (130, 380, 660):
                d.rectangle((tx - 8, 140, tx + 8, H2), fill=(32, 132, 108, 230))
                d.ellipse((tx - 46, 96, tx + 46, 158), fill=(42, 188, 148, 230))
        elif mode == "vegeta":
            for dx in (210, 610):
                d.pieslice((dx - 68, 146, dx + 68, 270), start=180, end=360, fill=(68, 36, 54, 245))
                d.rectangle((dx - 52, 198, dx + 52, 212), fill=(255, 118, 56, 220))

    def extra_l1(d: ImageDraw.ImageDraw) -> None:
        if mode == "ocean_ice":
            # Translucent glacier icebergs
            for ix in (140, 430, 700):
                d.polygon([(ix - 64, H1), (ix - 18, 96), (ix + 22, 132), (ix + 68, H1)], fill=(66, 192, 232, 210))
                d.polygon([(ix - 18, 96), (ix + 8, H1), (ix + 22, 132)], fill=(192, 248, 255, 175))
        elif mode == "hell":
            # Jagged dark magma fissures in midground
            for fx in (120, 350, 560, 740):
                d.line([(fx, 180), (fx + 14, 240), (fx - 6, H1)], fill=(255, 128, 26, 210), width=5)
        elif mode == "hakai":
            for mx in (160, 460, 720):
                d.polygon([(mx - 22, H1), (mx - 12, 110), (mx + 12, 92), (mx + 22, H1)], fill=(44, 18, 76, 235))
                d.line([(mx, 118), (mx, H1 - 40)], fill=(255, 98, 238, 200), width=4)

    b2 = make_ridge_layer(H2, 210, 58, [(2, 0.7, 0.2), (5, 0.35, 1.1)], th["l2"], 235, extra_l2)
    b1 = make_ridge_layer(H1, 160, 46, [(3, 0.65, 0.7), (6, 0.3, 2.0)], th["l1"], 242, extra_l1)
    b0 = make_ridge_layer(H0, 128, 30, [(2, 0.55, 1.4), (7, 0.28, 0.3)], th["l0"], 248, None)

    layers = [b0, b1, b2, b3]
    for li, im in enumerate(layers):
        write_res(f"b{bg_id}{li}", im)
    return layers


def build_tile_set_info() -> None:
    """Append tileset definitions 43..51 to data/map/tile_set_Info while preserving 1..42."""
    src_path = ROOT / "data" / "map" / "tile_set_Info"
    raw = bytearray(src_path.read_bytes())
    orig_n = raw[0]
    assert orig_n >= 42, f"Unexpected tile_set_Info count: {orig_n}"

    # If already extended to 51 (idempotent re-run), trim back to 42 first by parsing
    pos = 1
    offsets = [1]
    for s in range(orig_n):
        n_types = raw[pos]; pos += 1
        for _ in range(n_types):
            pos += 4
            cnt = raw[pos]; pos += 1 + cnt
        offsets.append(pos)
    base = bytearray(raw[:offsets[42]])
    base[0] = 51  # 1..42 + 43..51

    # Standard flags for each new tileset (43..51)
    groups = [
        (T_TOP, [1, 2, 3, 8, 9, 10]),
        (T_LEFT, [2, 6, 12]),
        (T_RIGHT, [3, 7, 12]),
        (T_BRIDGE, [8, 9, 10]),
        (T_SOLIDGROUND, [4, 5]),
    ]
    for _tid in range(43, 52):
        base.append(len(groups))
        for flag, idxs in groups:
            base.extend(struct.pack(">iB", flag, len(idxs)))
            base.extend(bytes(idxs))

    out_bytes = bytes(base)
    for root in OUT_ROOTS:
        # Write exact case `tile_set_Info` matching existing repo file
        (root / "map" / "tile_set_Info").write_bytes(out_bytes)
    print(f"  Updated tile_set_Info: n_sets=51, size={len(out_bytes)}B (was {len(raw)}B)")


# ============================================================
# SCULPTED MULTI-PLATFORM TERRAIN BUILDER
# ============================================================

def empty_grid(w: int, h: int) -> List[List[int]]:
    g = [[0] * w for _ in range(h)]
    # Outer boundary wall (tile 12) on col 0 and col w-1
    for r in range(h):
        g[r][0] = 12
        g[r][w - 1] = 12
    return g


def fill_solid_block(g: List[List[int]], x0: int, x1: int, y_top: int, seed: int = 1) -> None:
    """Fill a grounded terrain slab from y_top down to bottom row with rounded corners & cliff walls."""
    h, w = len(g), len(g[0])
    rng = random.Random(seed)
    x0 = max(1, x0); x1 = min(w - 2, x1)
    if x0 > x1:
        return
    for x in range(x0, x1 + 1):
        if x == x0 and x0 > 1:
            g[y_top][x] = 2
        elif x == x1 and x1 < w - 2:
            g[y_top][x] = 3
        else:
            g[y_top][x] = 1
        for r in range(y_top + 1, h):
            if x == x0 and x0 > 1:
                g[r][x] = 6
            elif x == x1 and x1 < w - 2:
                g[r][x] = 7
            else:
                g[r][x] = 5 if rng.random() < 0.14 else 4


def add_bridge(g: List[List[int]], x0: int, x1: int, y: int, pillars: List[int] | None = None) -> None:
    """Add an elevated platform/bridge with tapered ends & optional support pillars to ground."""
    h, w = len(g), len(g[0])
    for x in range(max(1, x0), min(w - 2, x1) + 1):
        if x == x0:
            g[y][x] = 9
        elif x == x1:
            g[y][x] = 10
        else:
            g[y][x] = 8
    if pillars:
        for px in pillars:
            if 1 <= px <= w - 2:
                for r in range(y + 1, h):
                    if g[r][px] != 0:
                        break
                    g[r][px] = 11


def build_all_9_terrains() -> Dict[int, List[List[int]]]:
    grids: Dict[int, List[List[int]]] = {}

    # 167: Endless Tower Sanctuary (40x20, floor r=15 -> y=360, dais r=12 -> y=288)
    g = empty_grid(40, 20)
    fill_solid_block(g, 1, 38, 15, 167)
    add_bridge(g, 13, 26, 12, pillars=[14, 25])
    add_bridge(g, 4, 9, 11, pillars=[6])
    add_bridge(g, 30, 35, 11, pillars=[33])
    grids[167] = g

    # 186: Earth War Bastion (56x20, courtyard r=15 -> y=360, ramparts r=11 -> y=264)
    g = empty_grid(56, 20)
    fill_solid_block(g, 1, 54, 15, 186)
    fill_solid_block(g, 1, 10, 12, 1861)
    fill_solid_block(g, 45, 54, 12, 1862)
    add_bridge(g, 18, 37, 11, pillars=[20, 28, 35])
    add_bridge(g, 12, 16, 13, pillars=[14])
    add_bridge(g, 39, 43, 13, pillars=[41])
    grids[186] = g

    # 187: Namek Sacred Sanctuary (56x20, terraces r=15 -> 13 -> 10)
    g = empty_grid(56, 20)
    fill_solid_block(g, 1, 54, 15, 187)
    fill_solid_block(g, 16, 39, 13, 1871)
    add_bridge(g, 22, 33, 10, pillars=[23, 32])
    add_bridge(g, 6, 13, 11, pillars=[9])
    add_bridge(g, 42, 49, 11, pillars=[46])
    grids[187] = g

    # 188: Saiyan Royal Fortress (56x21, deck r=16 -> y=384, upper catwalks r=11)
    g = empty_grid(56, 21)
    fill_solid_block(g, 1, 54, 16, 188)
    add_bridge(g, 6, 21, 11, pillars=[8, 19])
    add_bridge(g, 34, 49, 11, pillars=[36, 47])
    add_bridge(g, 23, 32, 9, pillars=[24, 31])
    grids[188] = g

    # 193: Universe 6 Destruction Core (70x21, floor r=16 -> y=384, ledges r=12 & r=10)
    g = empty_grid(70, 21)
    fill_solid_block(g, 1, 68, 16, 193)
    fill_solid_block(g, 1, 14, 12, 1931)
    fill_solid_block(g, 55, 68, 12, 1932)
    add_bridge(g, 20, 32, 12, pillars=[22, 30])
    add_bridge(g, 37, 49, 12, pillars=[39, 47])
    add_bridge(g, 29, 40, 9, pillars=[34])
    grids[193] = g

    # 195: Volcanic Lava Hell (70x20, dark basalt ridges r=15 -> y=360, obsidian bridge r=12)
    g = empty_grid(70, 20)
    fill_solid_block(g, 1, 20, 14, 1951)
    fill_solid_block(g, 21, 46, 16, 1952)  # Lava canyon lane!
    fill_solid_block(g, 47, 68, 14, 1953)
    add_bridge(g, 24, 43, 12, pillars=[27, 34, 40])
    add_bridge(g, 8, 18, 10, pillars=[13])
    add_bridge(g, 51, 62, 10, pillars=[56])
    grids[195] = g

    # 196: Demon King Castle (64x24, grand courtyard r=19 -> y=456, parapets r=14, throne r=11)
    g = empty_grid(64, 24)
    fill_solid_block(g, 1, 62, 19, 196)
    fill_solid_block(g, 1, 11, 15, 1961)
    fill_solid_block(g, 52, 62, 15, 1962)
    add_bridge(g, 15, 25, 14, pillars=[17, 23])
    add_bridge(g, 38, 48, 14, pillars=[40, 46])
    add_bridge(g, 26, 37, 11, pillars=[28, 35])
    grids[196] = g

    # 197: Ice Abyss & Deep Sea (70x24) — SAFE high ice shelves y<=384, DEEP ocean floor r=19 (y=456)!
    g = empty_grid(70, 24)
    fill_solid_block(g, 1, 68, 19, 197)  # Deep ocean seabed at y=456 (drains Oxy!)
    fill_solid_block(g, 1, 12, 13, 1971)  # Safe left ice cliff y=312 (recovers Oxy!)
    fill_solid_block(g, 57, 68, 13, 1972)  # Safe right ice cliff y=312 (recovers Oxy!)
    # Stepping safe ice bridges at y=288 (r=12) and y=216 (r=9)
    add_bridge(g, 18, 28, 12, pillars=[23])
    add_bridge(g, 31, 40, 9, pillars=[35])
    add_bridge(g, 43, 52, 12, pillars=[47])
    grids[197] = g

    # 200: Supreme Celestial Palace (52x20, floor r=15 -> y=360, elevated central stage r=11)
    g = empty_grid(52, 20)
    fill_solid_block(g, 1, 50, 15, 200)
    fill_solid_block(g, 14, 37, 11, 2001)
    add_bridge(g, 6, 12, 13, pillars=[9])
    add_bridge(g, 39, 45, 13, pillars=[42])
    add_bridge(g, 19, 32, 8, pillars=[21, 30])
    grids[200] = g

    for mid, grid in grids.items():
        h, w = len(grid), len(grid[0])
        out = bytearray([w, h])
        for r in range(h):
            out.extend(bytes(grid[r]))
        for root in OUT_ROOTS:
            d = root / "map" / "tile_map_data"
            d.mkdir(parents=True, exist_ok=True)
            (d / str(mid)).write_bytes(bytes(out))
    print(f"  Sculpted & wrote {len(grids)} custom tile_map_data files.")
    return grids


def surface_row_at(grid: List[List[int]], tx: int) -> int:
    """Return topmost walkable T_TOP row at tile column tx (searching from top)."""
    h, w = len(grid), len(grid[0])
    tx = max(1, min(w - 2, tx))
    for r in range(1, h):
        if grid[r][tx] in (1, 2, 3, 8, 9, 10):
            return r
    return h - 3


def lowest_surface_row_at(grid: List[List[int]], tx: int) -> int:
    """Return lowest walkable T_TOP row at tile column tx (main floor!)."""
    h, w = len(grid), len(grid[0])
    tx = max(1, min(w - 2, tx))
    found = h - 3
    for r in range(1, h):
        if grid[r][tx] in (1, 2, 3, 8, 9, 10):
            found = r
    return found


def write_item_bg(mid: int, items: List[Tuple[int, int, int]]) -> None:
    out = bytearray(struct.pack(">H", len(items)))
    for tpl_id, tx, ty in items:
        out.extend(struct.pack(">hhh", tpl_id, tx, ty))
    for root in OUT_ROOTS:
        d = root / "map" / "item_bg_map_data"
        d.mkdir(parents=True, exist_ok=True)
        (d / str(mid)).write_bytes(bytes(out))


def write_eff_map(mid: int, entries: List[Tuple[str, str]]) -> None:
    out = bytearray(struct.pack(">H", len(entries)))
    for k, v in entries:
        kb, vb = k.encode("utf-8"), v.encode("utf-8")
        out.extend(struct.pack(">H", len(kb))); out.extend(kb)
        out.extend(struct.pack(">H", len(vb))); out.extend(vb)
    for root in OUT_ROOTS:
        d = root / "map" / "eff_map"
        d.mkdir(parents=True, exist_ok=True)
        (d / str(mid)).write_bytes(bytes(out))


def align_props_effects_and_sql(grids: Dict[int, List[List[int]]]) -> Tuple[Dict[int, List[Tuple[int, int, int]]], Dict[int, List[Tuple[str, str]]], Dict[int, List[Tuple[int, int, int, int, int]]]]:
    """Place props (597..628), effects (330..339), waypoints & mobs cleanly on sculpted T_TOP rows."""
    # Props placed by (tpl_id, tile_x, use_lowest_floor_bool)
    prop_specs = {
        167: [(598, 6, True), (599, 10, True), (600, 15, False), (604, 19, False), (600, 24, False), (599, 29, True), (598, 33, True), (601, 20, True)],
        186: [(605, 5, False), (607, 13, True), (606, 20, False), (605, 27, False), (606, 35, False), (607, 42, True), (605, 50, False), (600, 28, True)],
        187: [(608, 5, True), (610, 10, False), (609, 19, True), (608, 24, False), (609, 31, False), (610, 45, False), (608, 50, True), (600, 28, True)],
        188: [(611, 5, True), (612, 12, False), (611, 23, False), (612, 28, False), (611, 35, False), (612, 43, False), (611, 50, True), (621, 28, True)],
        193: [(613, 6, False), (614, 17, True), (615, 26, False), (613, 34, False), (615, 43, False), (614, 52, True), (613, 62, False), (614, 34, True)],
        195: [(622, 6, False), (624, 13, False), (621, 25, True), (623, 30, False), (621, 34, True), (623, 38, False), (621, 43, True), (624, 53, False), (622, 61, False)],
        196: [(627, 5, False), (626, 14, True), (623, 19, False), (625, 31, False), (623, 42, False), (626, 48, True), (627, 57, False), (628, 31, True)],
        197: [(618, 5, False), (616, 10, False), (617, 23, False), (616, 35, False), (617, 47, False), (616, 58, False), (618, 63, False), (616, 20, True), (616, 48, True)],
        200: [(619, 6, True), (600, 10, True), (619, 17, True), (620, 25, False), (619, 34, True), (600, 41, True), (619, 45, True), (620, 25, True)],
    }
    bg_items_by_map: Dict[int, List[Tuple[int, int, int]]] = {}
    for mid, plist in prop_specs.items():
        g = grids[mid]
        items = []
        for tpl_id, tx, low in plist:
            ty = lowest_surface_row_at(g, tx) if low else surface_row_at(g, tx)
            # NRO item_bg_map_data stores anchor tile (x, y-3 for tall props)
            items.append((tpl_id, tx, max(1, ty - 3)))
        bg_items_by_map[mid] = items
        write_item_bg(mid, items)

    # Ambient + animated eff_map aligned precisely to sculpted rows!
    eff_by_map: Dict[int, List[Tuple[str, str]]] = {
        167: [("beff", "13"), ("eff", "336.2.360.288"), ("eff", "336.2.600.288"), ("eff", "336.2.480.360")],
        186: [("beff", "13"), ("beff", "14"), ("eff", "1.2.380.240.-1.180.0.55.90"), ("eff", "1.2.940.240.-1.180.0.55.90"), ("eff", "336.2.672.360")],
        187: [("beff", "2"), ("eff", "336.2.288.264"), ("eff", "336.2.672.240"), ("eff", "336.2.1056.264")],
        188: [("beff", "6"), ("eff", "336.2.336.264"), ("eff", "336.2.672.216"), ("eff", "336.2.1008.264"), ("eff", "338.2.672.384")],
        193: [("beff", "6"), ("eff", "337.2.300.240"), ("eff", "337.2.640.232"), ("eff", "337.2.1020.232"), ("eff", "337.2.1380.240")],
        195: [("beff", "6"), ("eff", "338.2.320.336"), ("eff", "338.2.600.384"), ("eff", "338.2.820.384"), ("eff", "338.2.1030.384"), ("eff", "338.2.1360.336")],
        196: [("beff", "11"), ("eff", "339.2.280.360"), ("eff", "338.2.480.336"), ("eff", "339.2.768.264"), ("eff", "338.2.1040.336"), ("eff", "339.2.1260.360")],
        # MAP 197: Waves right at waterline y=392, sea creatures swimming in ocean y=402..448, crabs & bubbles on seabed y=456!
        197: [
            ("beff", "11"),
            ("eff", "330.3.200.392"), ("eff", "330.3.440.392"), ("eff", "330.3.680.392"),
            ("eff", "330.3.920.392"), ("eff", "330.3.1160.392"), ("eff", "330.3.1400.392"),
            ("eff", "4.3.340.396.-1.35"), ("eff", "4.3.820.396.-1.40"), ("eff", "4.3.1280.396.-1.30"),
            ("eff", "331.2.360.418"), ("eff", "331.3.640.432"), ("eff", "331.2.940.414"), ("eff", "331.3.1220.428"),
            ("eff", "332.2.480.440"), ("eff", "332.2.1020.442"), ("eff", "332.2.1300.438"),
            ("eff", "333.2.380.456"), ("eff", "333.2.780.456"), ("eff", "333.2.1140.456"), ("eff", "333.2.1360.456"),
            ("eff", "334.2.560.412"), ("eff", "334.2.1080.416"),
            ("eff", "335.3.330.456"), ("eff", "335.3.700.456"), ("eff", "335.3.980.456"), ("eff", "335.3.1290.456"),
        ],
        200: [("beff", "13"), ("eff", "336.2.288.312"), ("eff", "336.2.624.192"), ("eff", "336.2.960.312")],
    }
    for mid, elist in eff_by_map.items():
        write_eff_map(mid, elist)

    # Waypoints + mobs verified on EXACT T_TOP rows
    def mob_row(mid: int, specs: List[Tuple[int, int, int, int, bool]]) -> List[Tuple[int, int, int, int, int]]:
        """specs: (mob_id, level, hp, tx, use_lowest_floor)"""
        g = grids[mid]
        out = []
        for mob_id, lv, hp, tx, low in specs:
            ry = lowest_surface_row_at(g, tx) if low else surface_row_at(g, tx)
            out.append((mob_id, lv, hp, tx * 24 + 12, ry * 24))
        return out

    mobs_by_map: Dict[int, List[Tuple[int, int, int, int, int]]] = {
        167: [],  # Lobby safe zone
        186: mob_row(186, [(82,1,25000000,12,True),(83,1,25000000,20,True),(84,1,25000000,28,True),(82,1,25000000,36,True),(83,1,25000000,43,True),(84,1,25000000,27,False)]),
        187: mob_row(187, [(78,1,25000000,12,True),(80,1,25000000,20,True),(81,1,25000000,28,True),(78,1,25000000,36,True),(80,1,25000000,44,True),(81,1,25000000,27,False)]),
        188: mob_row(188, [(79,1,25000000,12,True),(86,1,25000000,20,True),(87,1,25000000,28,True),(79,1,25000000,36,True),(86,1,25000000,44,True),(87,1,25000000,27,False)]),
        193: mob_row(193, [(92,1,32000000,8,False),(99,1,18000000,18,True),(104,1,38000000,26,False),(92,1,32000000,34,True),(99,1,18000000,43,False),(104,1,38000000,52,True),(104,1,38000000,61,False),(99,1,18000000,34,False)]),
        195: mob_row(195, [(94,1,40000000,10,True),(96,1,42000000,24,True),(105,1,38000000,30,False),(106,1,36000000,38,True),(94,1,40000000,44,True),(96,1,42000000,54,True),(105,1,38000000,60,True),(106,1,36000000,34,False)]),
        196: mob_row(196, [(102,1,44000000,8,False),(97,1,46000000,18,True),(98,1,46000000,24,True),(102,1,44000000,32,True),(97,1,46000000,32,False),(98,1,46000000,43,False),(97,1,46000000,49,True),(98,1,46000000,56,False)]),
        197: mob_row(197, [(107,1,36000000,16,True),(108,1,34000000,24,True),(101,1,20000000,32,True),(107,1,36000000,23,False),(108,1,34000000,35,False),(101,1,20000000,42,True),(108,1,34000000,47,False),(101,1,20000000,52,True)]),
        200: mob_row(200, [(88,1,45000000,8,True),(89,1,45000000,18,True),(100,1,25000000,25,False),(88,1,45000000,33,True),(89,1,45000000,43,True),(100,1,25000000,25,True)]),
    }

    waypoints_by_map = {
        167: [],
        186: [["Về Đảo Kamê", 0, 240, 48, 288, 0, 0, 5, 600, 384]],
        187: [["Về Đảo Kamê", 0, 312, 48, 360, 0, 0, 5, 600, 384]],
        188: [["Về Đảo Kamê", 0, 336, 48, 384, 0, 0, 5, 600, 384]],
        193: [
            ["Hành tinh Bill", 0, 240, 48, 288, 0, 0, 154, 600, 312],
            ["Vực Băng Ma Giới", 1632, 240, 1680, 288, 0, 0, 197, 120, 312],
        ],
        195: [
            ["Hành tinh Bill", 0, 288, 48, 336, 0, 0, 154, 600, 312],
            ["Lâu Đài Ma Vương", 1632, 288, 1680, 336, 0, 0, 196, 120, 360],
        ],
        196: [
            ["Địa Ngục Dung Nham", 0, 312, 48, 360, 0, 0, 195, 1560, 336],
        ],
        197: [
            ["Lõi Hủy Diệt U6", 0, 264, 48, 312, 0, 0, 193, 1560, 288],
            ["Cung Điện Tối Thượng", 1632, 264, 1680, 312, 0, 0, 200, 120, 360],
        ],
        200: [
            ["Vực Băng Ma Giới", 0, 312, 72, 360, 0, 0, 197, 1560, 312],
        ],
    }

    # Emit idempotent UTF-8 no-BOM LF SQL
    lines = [
        "-- ============================================================================",
        "-- Rebuild ALL 9 new maps with brand-new custom tilesets (43..51),",
        "-- 4-layer seamless parallax backgrounds (34..42), sculpted terrains,",
        "-- re-aligned custom props (597..628), animations (330..339), portals & mobs.",
        "-- Paired with DataGame.vsMap = 12, DataGame.vsRes = 2, tile_set_Info (51 sets).",
        "-- Idempotent (ON DUPLICATE KEY UPDATE), UTF-8 no BOM, LF, ZERO USE/DELETE.",
        "-- ============================================================================",
        "",
        "SET NAMES utf8mb4;",
        "",
        "INSERT INTO `map_template` (`id`,`NAME`,`zones`,`max_player`,`data`,`type`,`planet_id`,`bg_type`,`tile_id`,`bg_id`,`waypoints`,`mobs`,`npcs`,`is_map_double`) VALUES",
    ]
    rows_sql = []
    for mid, name, tile_id, bg_id, planet_id, w, h, zones, max_p in MAP_SPECS:
        data_s = f"[0,{planet_id},0,{tile_id},{bg_id}]"
        wp_s = json.dumps(waypoints_by_map[mid], ensure_ascii=False, separators=(",", ":"))
        mb_s = json.dumps([list(m) for m in mobs_by_map[mid]], ensure_ascii=False, separators=(",", ":"))
        esc_name = name.replace("'", "\\'")
        esc_wp = wp_s.replace("'", "\\'")
        rows_sql.append(
            f"  ({mid},'{esc_name}',{zones},{max_p},'{data_s}',0,{planet_id},0,{tile_id},{bg_id},'{esc_wp}','{mb_s}','[]',0)"
        )
    lines.append(",\n".join(rows_sql))
    lines.extend([
        "ON DUPLICATE KEY UPDATE",
        "  `NAME` = VALUES(`NAME`),",
        "  `data` = VALUES(`data`),",
        "  `planet_id` = VALUES(`planet_id`),",
        "  `bg_type` = VALUES(`bg_type`),",
        "  `tile_id` = VALUES(`tile_id`),",
        "  `bg_id` = VALUES(`bg_id`),",
        "  `waypoints` = VALUES(`waypoints`),",
        "  `mobs` = VALUES(`mobs`),",
        "  `is_map_double` = VALUES(`is_map_double`);",
        "",
    ])
    sql_path = ROOT / "scripts" / "rebuild_9_new_maps_custom_all.sql"
    sql_path.write_text("\n".join(lines), encoding="utf-8", newline="\n")
    print(f"  Wrote SQL: {sql_path} ({sql_path.stat().st_size}B)")
    return bg_items_by_map, eff_by_map, mobs_by_map


def render_map_scene(
    mid: int,
    name: str,
    grid: List[List[int]],
    tiles_x4: List[Image.Image],
    bg_layers_x4: List[Image.Image],
    bg_items: List[Tuple[int, int, int]],
    mobs: List[Tuple[int, int, int, int, int]],
    out_w: int = 620,
    out_h: int = 290,
) -> Image.Image:
    """Compose a rich preview render using real generated tiles, 4-layer parallax BG & props."""
    h_t, w_t = len(grid), len(grid[0])
    # Work at x1 logical resolution (24px per tile) then scale neatly
    pw, ph = w_t * 24, h_t * 24
    scene = Image.new("RGBA", (pw, ph), (0, 0, 0, 255))

    # Draw parallax layers back-to-front (3 -> 2 -> 1 -> 0) tiled horizontally
    for li, target_y_ratio in [(3, 0.0), (2, 0.28), (1, 0.44), (0, 0.56)]:
        lay = bg_layers_x4[li]
        lw, lh = max(1, lay.width // 4), max(1, lay.height // 4)
        lay1 = lay.resize((lw, lh), Image.Resampling.LANCZOS)
        y0 = int(ph * target_y_ratio)
        if li == 3:
            # Stretch sky layer vertically to cover full height cleanly
            sky = lay1.resize((pw, ph), Image.Resampling.LANCZOS)
            scene.alpha_composite(sky, (0, 0))
        else:
            x = 0
            while x < pw:
                scene.alpha_composite(lay1, (x, max(0, ph - lh - int((1.0 - target_y_ratio) * 140))))
                x += lw

    # Map 197 translucent deep-sea water overlay between y=392 and bottom!
    if mid == 197:
        ov = Image.new("RGBA", (pw, ph), (0, 0, 0, 0))
        od = ImageDraw.Draw(ov)
        od.rectangle((0, 392, pw, ph), fill=(12, 108, 178, 118))
        od.line([(0, 392), (pw, 392)], fill=(142, 246, 255, 225), width=4)
        scene.alpha_composite(ov)

    # Render sculpted tiles
    tiles_x1 = [t.resize((24, 24), Image.Resampling.LANCZOS) for t in tiles_x4]
    for r in range(h_t):
        for c in range(w_t):
            idx = grid[r][c]
            if 1 <= idx <= len(tiles_x1):
                scene.alpha_composite(tiles_x1[idx - 1], (c * 24, r * 24))

    # Overlay custom props from data/item_bg_temp/x1/ (fallback New/data/ when sparse-excluded)
    for tpl_id, tx, ty in bg_items:
        img_id = tpl_id - 97  # 597 -> 500
        fp = ROOT / "data" / "item_bg_temp" / "x1" / f"{img_id}.png"
        if not fp.is_file():
            fp = ROOT / "New" / "data" / "item_bg_temp" / "x1" / f"{img_id}.png"
        if fp.is_file():
            pim = Image.open(fp).convert("RGBA")
            py = (ty + 3) * 24 - pim.height + 6
            px = tx * 24 + 12 - pim.width // 2
            scene.alpha_composite(pim, (px, max(0, py)))

    def paste_eff(eid: int, ex: int, ey: int, sw: int) -> None:
        ep = ROOT / "data" / "effect" / "x2" / f"ImgEffect_{eid}.png"
        if not ep.is_file():
            ep = ROOT / "New" / "data" / "effect" / "x2" / f"ImgEffect_{eid}.png"
        if ep.is_file():
            sh = Image.open(ep).convert("RGBA")
            fw, fh = sh.width // 4, sh.height // 2
            fr = sh.crop((0, 0, fw, fh))
            nh = max(1, int(sw * fh / fw))
            fr = fr.resize((sw, nh), Image.Resampling.LANCZOS)
            scene.alpha_composite(fr, (ex - sw // 2, ey - nh // 2))

    # Rich animated effect previews matching eff_map placement!
    if mid == 197:
        for eid, ex, ey, sw in [
            (330, 260, 392, 180), (330, 480, 392, 180), (330, 700, 392, 180),
            (330, 920, 392, 180), (330, 1140, 392, 180), (330, 1360, 392, 180),
            (331, 420, 422, 86), (331, 960, 422, 86),
            (332, 610, 440, 68), (332, 1170, 440, 68),
            (333, 450, 446, 62), (333, 840, 446, 62), (333, 1260, 446, 62),
            (334, 720, 418, 62), (334, 1080, 420, 62),
            (335, 360, 426, 40), (335, 780, 426, 40), (335, 1220, 426, 40),
        ]:
            paste_eff(eid, ex, ey, sw)
    elif mid == 195:
        for ex, ey in [(320, 304), (600, 352), (820, 352), (1030, 352), (1360, 304)]:
            paste_eff(338, ex, ey, 68)
    elif mid == 193:
        for ex, ey in [(300, 232), (640, 224), (1020, 224), (1380, 232)]:
            paste_eff(337, ex, ey, 72)
    elif mid == 196:
        for ex, ey in [(280, 336), (768, 240), (1260, 336)]:
            paste_eff(339, ex, ey, 64)
        for ex, ey in [(480, 308), (1040, 308)]:
            paste_eff(338, ex, ey, 58)
    elif mid in (167, 200):
        pts = [(360, 260), (600, 260), (480, 332)] if mid == 167 else [(288, 286), (624, 166), (960, 286)]
        for ex, ey in pts:
            paste_eff(336, ex, ey, 48)

    # Mob position indicators (subtle glowing orange/red dots)
    md = ImageDraw.Draw(scene)
    for _, _, _, mx, my in mobs:
        md.ellipse((mx - 7, my - 14, mx + 7, my), fill=(255, 92, 62, 235), outline=(255, 255, 255, 235), width=2)

    return scene.resize((out_w, out_h), Image.Resampling.LANCZOS)


def build_previews(
    grids: Dict[int, List[List[int]]],
    tiles_map: Dict[int, List[Image.Image]],
    bgs_map: Dict[int, List[Image.Image]],
    bg_items_by_map: Dict[int, List[Tuple[int, int, int]]],
    mobs_by_map: Dict[int, List[Tuple[int, int, int, int, int]]],
) -> None:
    W, H = 1920, 1080
    canvas = Image.new("RGBA", (W, H), (8, 12, 24, 255))
    d = ImageDraw.Draw(canvas)
    d.rectangle((0, 0, W, 74), fill=(14, 22, 42, 255))
    d.line([(0, 74), (W, 74)], fill=(56, 198, 255, 255), width=3)
    d.text((28, 18), "REBUILD HOÀN TOÀN 9 MAP MỚI — 9 TILESET (43..51) + 9 PARALLAX BG (34..42) + ĐỊA HÌNH MỚI", font=load_font(28), fill=(230, 248, 255, 255))

    cw, ch = 608, 304
    gx0, gy0, gap = 32, 96, 16
    studio_cards = []
    for idx, (mid, name, tile_id, bg_id, planet_id, w, h, zones, max_p) in enumerate(MAP_SPECS):
        col, row = idx % 3, idx // 3
        x0 = gx0 + col * (cw + gap)
        y0 = gy0 + row * (ch + gap)
        scene = render_map_scene(mid, name, grids[mid], tiles_map[tile_id], bgs_map[bg_id], bg_items_by_map[mid], mobs_by_map[mid], cw - 8, ch - 44)
        d.rounded_rectangle((x0, y0, x0 + cw, y0 + ch), radius=12, fill=(16, 24, 44, 255), outline=(66, 148, 208, 230), width=2)
        canvas.alpha_composite(scene, (x0 + 4, y0 + 4))
        d.text((x0 + 12, y0 + ch - 33), f"Map {mid} · {name}", font=load_font(16), fill=(224, 244, 255, 255))
        d.text((x0 + cw - 196, y0 + ch - 31), f"tile={tile_id} · bg={bg_id} · {w}×{h}", font=load_font(13, False), fill=(138, 198, 238, 255))

        buf = io.BytesIO()
        render_map_scene(mid, name, grids[mid], tiles_map[tile_id], bgs_map[bg_id], bg_items_by_map[mid], mobs_by_map[mid], 960, 420).save(buf, format="PNG", optimize=True)
        studio_cards.append({
            "id": mid, "name": name, "tile_id": tile_id, "bg_id": bg_id,
            "size": f"{w}×{h} ({w*24}×{h*24}px)",
            "mobs": len(mobs_by_map[mid]), "props": len(bg_items_by_map[mid]),
            "src": "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii"),
        })

    out_png = ARTIFACT_DIR / "rebuild_9_maps_full_preview.png"
    out_png.parent.mkdir(parents=True, exist_ok=True)
    canvas.save(out_png, format="PNG")
    print(f"  Saved 9-map sheet PNG: {out_png}")

    # Interactive HTML explorer
    cards_html = "\n".join(
        f'''<div class="card">
          <img src="{c['src']}" alt="Map {c['id']}" onclick="openFull(this.src, 'Map {c['id']} — {c['name']}')" />
          <div class="meta">
            <strong>Map {c['id']} — {c['name']}</strong>
            <span>tile_id={c['tile_id']} · bg_id={c['bg_id']} · {c['size']} · {c['props']} prop · {c['mobs']} quái</span>
          </div>
        </div>''' for c in studio_cards
    )
    html = f"""<!DOCTYPE html>
<html lang="vi"><head><meta charset="utf-8"><title>9 Map Mới Rebuild — Custom Tilesets 43..51 &amp; BG 34..42</title>
<style>
*{{box-sizing:border-box;margin:0;padding:0}}
body{{background:#070d1b;color:#e6f4ff;font-family:'Segoe UI',system-ui,sans-serif;padding:20px}}
h1{{font-size:22px;color:#58dcff;margin-bottom:6px}}
.sub{{font-size:13px;color:#8cb4d6;margin-bottom:18px}}
.grid{{display:grid;grid-template-columns:repeat(auto-fill,minmax(460px,1fr));gap:16px}}
.card{{background:#0f1b33;border:1px solid #264f7d;border-radius:14px;overflow:hidden}}
.card img{{display:block;width:100%;height:auto;cursor:zoom-in}}
.meta{{padding:10px 14px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:6px}}
.meta strong{{font-size:14px;color:#dff4ff}}
.meta span{{font-size:12px;color:#8cb4d6}}
#lb{{display:none;position:fixed;inset:0;background:rgba(4,8,18,0.92);z-index:99;align-items:center;justify-content:center;flex-direction:column;padding:20px}}
#lb img{{max-width:96vw;max-height:84vh;border:2px solid #38d6ff;border-radius:12px}}
#lb div{{margin-top:10px;color:#dff4ff;font-weight:700}}
</style></head><body>
<h1>9 Map Mới Rebuild Hoàn Toàn — Tileset 43..51 &amp; Parallax BG 34..42</h1>
<div class="sub">Bấm vào từng bản đồ để phóng to. Toàn bộ nền, khối đá, trụ đỡ và bố cục được tạo mới 100% — không còn dùng lại nền map cũ.</div>
<div class="grid">{cards_html}</div>
<div id="lb" onclick="this.style.display='none'"><img id="lbi"><div id="lbt"></div></div>
<script>function openFull(s,t){{document.getElementById('lbi').src=s;document.getElementById('lbt').textContent=t;document.getElementById('lb').style.display='flex';}}</script>
</body></html>"""
    out_html = ARTIFACT_DIR / "rebuild_9_maps_studio.html"
    out_html.write_text(html, encoding="utf-8")
    print(f"  Saved interactive HTML: {out_html} ({len(html)//1024}KB)")


def main() -> None:
    print("1) Building 9 custom tilesets (43..51, 12 tiles x 4 zooms = 432 files)...")
    tiles_map = {tid: build_tileset(tid) for tid in range(43, 52)}

    print("2) Building 9 seamless 4-layer parallax backgrounds (34..42, 36 layers x 4 zooms = 144 files)...")
    bgs_map = {bid: build_parallax_bg(bid) for bid in range(34, 43)}

    print("3) Appending tilesets 43..51 to tile_set_Info...")
    build_tile_set_info()

    print("4) Sculpting 9 brand-new tile_map_data terrains...")
    grids = build_all_9_terrains()

    print("5) Re-aligning item_bg_map_data, eff_map, waypoints, mobs & SQL...")
    bg_items, _eff, mobs = align_props_effects_and_sql(grids)

    print("6) Rendering 9-map visual previews...")
    build_previews(grids, tiles_map, bgs_map, bg_items, mobs)
    print("ALL DONE!")


if __name__ == "__main__":
    main()
