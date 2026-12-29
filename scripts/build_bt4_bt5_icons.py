#!/usr/bin/env python3
"""Generate crisp DragonBoy-native BT4 (Tím Vũ Trụ) & BT5 Mẫu C (Bạch Kim Thánh Quang)
icons at all 4 game resolutions (x1..x4) and write identically to:
  - data/icon/x{1..4}/<id>.png
  - New/data/icon/x{1..4}/<id>.png
  - web/images/icons_x4/<id>.png

Icon IDs allocated (verified free across nro_dev_latest.sql & scripts/*.sql):
  29322 -> #1930 Bông tai Porata cấp 4 (Tím Vũ Trụ,         20/40/60/80)
  29323 -> #1931 Mảnh vỡ BT4           (Tím Vũ Trụ,         24/48/72/96)
  29324 -> #1933 Bông tai Porata cấp 5 (Bạch Kim Thánh+Halo, 20/40/60/80)
  29325 -> #1934 Mảnh vỡ BT5           (Bạch Kim Thánh,      24/48/72/96)
  29326 -> #1935 Khóa 2 Dòng BT5       (Đá Bạch Kim Vàng,    24/48/72/96)
"""
from __future__ import annotations

import math
import pathlib
from typing import Tuple

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = pathlib.Path(r"d:\Game\SRCGAME")
SRC_X4 = ROOT / "New" / "data" / "icon" / "x4"
OUT_ROOTS = [ROOT / "data" / "icon", ROOT / "New" / "data" / "icon"]
WEB_OUT = ROOT / "web" / "images" / "icons_x4"


def apply_ramp(t: np.ndarray, stops: list[Tuple[float, Tuple[int, int, int]]]) -> np.ndarray:
    t = np.clip(t, 0.0, 1.0)
    out = np.zeros((*t.shape, 3), dtype=np.float32)
    for i in range(len(stops) - 1):
        t0, c0 = stops[i]
        t1, c1 = stops[i + 1]
        m = (t >= t0) & (t <= t1) if i < len(stops) - 2 else (t >= t0)
        frac = np.clip((t - t0) / max(1e-6, (t1 - t0)), 0.0, 1.0)[..., None]
        out = np.where(m[..., None], np.array(c0, np.float32) * (1.0 - frac) + np.array(c1, np.float32) * frac, out)
    return out


def premult_resize(im: Image.Image, size: Tuple[int, int]) -> Image.Image:
    arr = np.array(im.convert("RGBA"), dtype=np.float32)
    a = arr[..., 3:4] / 255.0
    pm = np.dstack([arr[..., :3] * a, arr[..., 3]])
    rsz = Image.fromarray(np.clip(pm, 0, 255).astype(np.uint8), "RGBA").resize(size, Image.Resampling.LANCZOS)
    rarr = np.array(rsz, dtype=np.float32)
    ra = rarr[..., 3:4] / 255.0
    rgb = np.where(ra > 1e-4, rarr[..., :3] / np.maximum(ra, 1e-4), 0.0)
    return Image.fromarray(np.dstack([np.clip(rgb, 0, 255), np.clip(rarr[..., 3], 0, 255)]).astype(np.uint8), "RGBA")


def draw_4pt_star(draw: ImageDraw.ImageDraw, cx: float, cy: float, r_out: float, r_in: float, color: Tuple[int, int, int, int]) -> None:
    pts = []
    for k in range(8):
        ang = k * math.pi / 4.0 - math.pi / 2.0
        rad = r_out if k % 2 == 0 else r_in
        pts.append((cx + math.cos(ang) * rad, cy + math.sin(ang) * rad))
    draw.polygon(pts, fill=color)


def draw_halo_ring(layer: Image.Image, cx: float, cy: float, rx: float, ry: float, color: Tuple[int, int, int, int], width: int = 3) -> None:
    d = ImageDraw.Draw(layer)
    d.ellipse([cx - rx, cy - ry, cx + rx, cy + ry], outline=(28, 18, 6, 230), width=width + 2)
    d.ellipse([cx - rx, cy - ry, cx + rx, cy + ry], outline=color, width=width)


def build_earring(orb_stops, hoop_stops, ink_tint, core_glow, halo=False, diamond=True) -> Image.Image:
    base = Image.open(SRC_X4 / "15614.png").convert("RGBA")
    arr = np.array(base, dtype=np.float32)
    r, g, b, a = arr[..., 0], arr[..., 1], arr[..., 2], arr[..., 3]
    lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
    sat = np.maximum(np.maximum(r, g), b) - np.minimum(np.minimum(r, g), b)
    yy = np.arange(arr.shape[0])[:, None]
    vis = a > 20
    is_cyan = vis & ((b - r) > 25) & ((g - r) > 15)
    is_orb_spec = vis & (yy >= 45) & (lum > 0.70) & (sat <= 45)
    orb_m = is_cyan | is_orb_spec
    ink_m = vis & (lum < 0.15) & (~is_cyan)
    hoop_m = vis & (~orb_m) & (~ink_m)

    out_rgb = arr[..., :3].copy()
    out_rgb = np.where(orb_m[..., None], apply_ramp(np.clip((lum - 0.14) / 0.80, 0, 1), orb_stops), out_rgb)
    out_rgb = np.where(hoop_m[..., None], apply_ramp(np.clip((lum - 0.15) / 0.78, 0, 1), hoop_stops), out_rgb)
    out_rgb = np.where(ink_m[..., None], out_rgb * 0.25 + np.array(ink_tint, np.float32) * 0.75, out_rgb)
    res = Image.fromarray(np.dstack([np.clip(out_rgb, 0, 255), a]).astype(np.uint8), "RGBA")

    big = res.resize((160, 160), Image.Resampling.NEAREST)
    orb_2x = Image.fromarray((orb_m.astype(np.uint8) * 255), "L").resize((160, 160), Image.Resampling.NEAREST)

    glow = Image.new("RGBA", (160, 160), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    for cx, cy in [(39, 128), (123, 120)]:
        gd.ellipse([cx - 20, cy - 20, cx + 20, cy + 20], fill=(*core_glow, 115))
        gd.ellipse([cx - 12, cy - 12, cx + 12, cy + 12], fill=(255, 255, 255, 130))
        if diamond:
            draw_4pt_star(gd, cx, cy, 17, 5, (255, 255, 255, 240))
    glow = glow.filter(ImageFilter.GaussianBlur(radius=3.5))
    cg = Image.new("RGBA", (160, 160), (0, 0, 0, 0))
    cg.paste(glow, (0, 0), orb_2x)
    big = Image.alpha_composite(big, cg)

    det = Image.new("RGBA", (160, 160), (0, 0, 0, 0))
    dd = ImageDraw.Draw(det)
    for cx, cy in [(39, 128), (123, 120)]:
        if diamond:
            draw_4pt_star(dd, cx, cy, 13, 3.5, (255, 255, 255, 235))
        dd.ellipse([cx - 11, cy - 17, cx + 1, cy - 5], fill=(255, 255, 255, 215))
    dc = Image.new("RGBA", (160, 160), (0, 0, 0, 0))
    dc.paste(det, (0, 0), orb_2x)
    big = Image.alpha_composite(big, dc)

    if halo:
        hl = Image.new("RGBA", (160, 160), (0, 0, 0, 0))
        draw_halo_ring(hl, 42, 16, 20, 6, (255, 232, 128, 255), width=3)
        draw_halo_ring(hl, 122, 11, 20, 6, (255, 232, 128, 255), width=3)
        big = Image.alpha_composite(hl, big)

    am = big.split()[3].filter(ImageFilter.GaussianBlur(radius=4.5))
    al = Image.new("RGBA", (160, 160), (*core_glow, 0))
    al.putalpha(am.point(lambda p: int(p * 0.38)))
    return premult_resize(Image.alpha_composite(al, big), (80, 80))


def build_shard(shard_stops, core_stops, ink_rgb, star_rgb) -> Image.Image:
    base = Image.open(SRC_X4 / "15613.png").convert("RGBA")
    arr = np.array(base, dtype=np.float32)
    r, g, b, a = arr[..., 0], arr[..., 1], arr[..., 2], arr[..., 3]
    h, w = a.shape
    yy, xx = np.mgrid[0:h, 0:w]
    dist = np.sqrt((xx - w / 2.0) ** 2 + (yy - h / 2.0) ** 2)
    lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
    vis = a > 12
    is_core = vis & (dist < 21.0)
    is_ink = vis & (lum < 0.14) & (~is_core)
    is_sh = vis & (~is_core) & (~is_ink)

    out_rgb = arr[..., :3].copy()
    out_rgb = np.where(is_sh[..., None], apply_ramp(np.clip((lum - 0.10) / 0.85, 0, 1), shard_stops), out_rgb)
    out_rgb = np.where(is_core[..., None], apply_ramp(np.clip(lum, 0, 1), core_stops), out_rgb)
    out_rgb = np.where(is_ink[..., None], np.array(ink_rgb, np.float32), out_rgb)
    res = Image.fromarray(np.dstack([np.clip(out_rgb, 0, 255), a]).astype(np.uint8), "RGBA")

    big = res.resize((192, 192), Image.Resampling.NEAREST)
    ov = Image.new("RGBA", (192, 192), (0, 0, 0, 0))
    draw_4pt_star(ImageDraw.Draw(ov), 94, 96, 28, 7, (*star_rgb, 245))
    return premult_resize(Image.alpha_composite(big, ov), (96, 96))


def build_lock_stone_bt5() -> Image.Image:
    """Recolor official Đá xanh lam (8620.png, 96x96) into Bạch Kim Ánh Vàng Khóa 2 Dòng BT5."""
    base = Image.open(SRC_X4 / "8620.png").convert("RGBA")
    arr = np.array(base, dtype=np.float32)
    r, g, b, a = arr[..., 0], arr[..., 1], arr[..., 2], arr[..., 3]
    lum = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
    vis = a > 12
    is_ink = vis & (lum < 0.15)
    stops = [
        (0.00, (92, 68, 22)),
        (0.32, (196, 162, 68)),
        (0.62, (238, 232, 192)),
        (0.84, (206, 240, 255)),
        (1.00, (255, 255, 255)),
    ]
    out_rgb = arr[..., :3].copy()
    out_rgb = np.where((vis & (~is_ink))[..., None], apply_ramp(np.clip((lum - 0.10) / 0.85, 0, 1), stops), out_rgb)
    out_rgb = np.where(is_ink[..., None], np.array([34, 24, 10], np.float32), out_rgb)
    res = Image.fromarray(np.dstack([np.clip(out_rgb, 0, 255), a]).astype(np.uint8), "RGBA")

    # Twin starlight lock sparkles representing "Khóa 2 Dòng"
    big = res.resize((192, 192), Image.Resampling.NEAREST)
    ov = Image.new("RGBA", (192, 192), (0, 0, 0, 0))
    od = ImageDraw.Draw(ov)
    draw_4pt_star(od, 74, 78, 22, 6, (255, 244, 178, 245))
    draw_4pt_star(od, 122, 114, 18, 5, (230, 248, 255, 240))
    return premult_resize(Image.alpha_composite(big, ov), (96, 96))


def export_icon_all_res(icon_id: int, img_x4: Image.Image) -> None:
    w4, h4 = img_x4.size
    sizes = {
        "x1": (w4 // 4, h4 // 4),
        "x2": (w4 // 2, h4 // 2),
        "x3": ((w4 * 3) // 4, (h4 * 3) // 4),
        "x4": (w4, h4),
    }
    for res_name, sz in sizes.items():
        rendered = img_x4 if res_name == "x4" else premult_resize(img_x4, sz)
        for root_dir in OUT_ROOTS:
            out_dir = root_dir / res_name
            out_dir.mkdir(parents=True, exist_ok=True)
            rendered.save(out_dir / f"{icon_id}.png", "PNG", optimize=True)
    WEB_OUT.mkdir(parents=True, exist_ok=True)
    img_x4.save(WEB_OUT / f"{icon_id}.png", "PNG", optimize=True)
    print(f"Exported icon {icon_id}: x1={sizes['x1']} x2={sizes['x2']} x3={sizes['x3']} x4={sizes['x4']} -> data/, New/, web/")


def main() -> int:
    bt4_earring = build_earring(
        orb_stops=[(0.0, (18, 8, 52)), (0.32, (68, 28, 152)), (0.62, (132, 62, 238)), (0.85, (92, 208, 255)), (1.0, (242, 252, 255))],
        hoop_stops=[(0.0, (34, 24, 58)), (0.35, (96, 82, 138)), (0.68, (186, 174, 224)), (1.0, (252, 244, 255))],
        ink_tint=(12, 8, 28),
        core_glow=(125, 110, 255),
        halo=False,
        diamond=True,
    )
    bt4_shard = build_shard(
        shard_stops=[(0.0, (22, 8, 56)), (0.32, (74, 30, 160)), (0.64, (148, 72, 245)), (0.86, (108, 212, 255)), (1.0, (248, 252, 255))],
        core_stops=[(0.0, (68, 22, 152)), (0.40, (150, 95, 255)), (0.78, (168, 235, 255)), (1.0, (255, 255, 255))],
        ink_rgb=(14, 8, 30),
        star_rgb=(210, 245, 255),
    )
    bt5_earring = build_earring(
        orb_stops=[(0.0, (32, 92, 148)), (0.30, (86, 178, 235)), (0.58, (182, 236, 255)), (0.84, (255, 245, 205)), (1.0, (255, 255, 255))],
        hoop_stops=[(0.0, (124, 92, 34)), (0.36, (218, 186, 98)), (0.72, (255, 242, 186)), (1.0, (255, 255, 245))],
        ink_tint=(36, 24, 10),
        core_glow=(255, 238, 155),
        halo=True,
        diamond=True,
    )
    bt5_shard = build_shard(
        shard_stops=[(0.0, (88, 68, 28)), (0.30, (112, 184, 232)), (0.60, (212, 242, 255)), (0.85, (255, 238, 178)), (1.0, (255, 255, 255))],
        core_stops=[(0.0, (198, 146, 38)), (0.40, (255, 218, 96)), (0.78, (255, 248, 210)), (1.0, (255, 255, 255))],
        ink_rgb=(36, 24, 10),
        star_rgb=(255, 252, 224),
    )
    bt5_lock = build_lock_stone_bt5()

    export_icon_all_res(29322, bt4_earring)
    export_icon_all_res(29323, bt4_shard)
    export_icon_all_res(29324, bt5_earring)
    export_icon_all_res(29325, bt5_shard)
    export_icon_all_res(29326, bt5_lock)
    print("DONE: 5 icon sets (20 game PNGs + 5 web x4 PNGs) generated cleanly.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
