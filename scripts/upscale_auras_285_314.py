#!/usr/bin/env python3
"""Enlarge 3-layer Aura sprite sheets (ImgEffect_285..314, x1..x4) cleanly inside
their exact 248x252 x4 grid cells without touching DataEffect_285..314 (215 bytes).

- Source: New/data/effect/x4/ImgEffect_{285..314}.png (falls back to data/effect/x4/).
- Back flames (285..294): uniform scale up to 1.18x, shifted slightly toward feet
  so flame crowns never clip and all 16 frames of a sheet share ONE constant scale.
- Front sparks (295..304): uniform scale up to 1.22x anchored at (124, 224).
- Ground rings (305..314): uniform scale up to 1.17x centered at (124, 223).
- Strict 1px transparent outer border (alpha=0) in every x4 cell.
- Premultiplied-alpha LANCZOS scaling prevents dark halos around glowing ki.
- Writes identical verified PNGs to BOTH data/effect/x{1..4}/ AND New/data/effect/x{1..4}/.
"""

from __future__ import annotations

import shutil
from pathlib import Path
from typing import Tuple

import numpy as np
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
SRC_BASE = ROOT / "New" / "data" / "effect" / "x4"
FALLBACK_SRC_BASE = ROOT / "data" / "effect" / "x4"
DEST_BASES = [
    ROOT / "data" / "effect",
    ROOT / "New" / "data" / "effect",
]

GRID = 4
CELL_W = 248
CELL_H = 252
SHEET_DIMS = {
    "x4": (CELL_W * GRID, CELL_H * GRID),  # 992x1008
    "x3": (CELL_W * 3, CELL_H * 3),        # 744x756
    "x2": (CELL_W * 2, CELL_H * 2),        # 496x504
    "x1": (CELL_W, CELL_H),                # 248x252
}
SAFE_MARGIN = 1  # Keep 1px transparent outer border on every x4 cell.


def premul_resize(img: Image.Image, new_size: Tuple[int, int]) -> Image.Image:
    """Resize RGBA image with premultiplied alpha + LANCZOS to avoid dark fringes."""
    nw, nh = new_size
    if nw <= 0 or nh <= 0:
        return img
    arr = np.asarray(img.convert("RGBA"), dtype=np.float32)
    alpha = arr[..., 3:4] / 255.0
    rgb_pm = arr[..., :3] * alpha
    # Pack premultiplied channels via floating-point Pillow images for accurate Lanczos.
    ch_out = []
    for c in range(3):
        ch_im = Image.fromarray(np.clip(rgb_pm[..., c], 0, 255).astype(np.uint8), mode="L")
        ch_out.append(np.asarray(ch_im.resize((nw, nh), Image.Resampling.LANCZOS), dtype=np.float32))
    a_im = Image.fromarray(np.clip(arr[..., 3], 0, 255).astype(np.uint8), mode="L")
    a_res = np.asarray(a_im.resize((nw, nh), Image.Resampling.LANCZOS), dtype=np.float32)

    out = np.zeros((nh, nw, 4), dtype=np.uint8)
    safe_a = np.maximum(a_res / 255.0, 1e-4)
    mask = a_res > 0.5
    for c in range(3):
        unpm = np.where(mask, ch_out[c] / safe_a, 0.0)
        out[..., c] = np.clip(np.rint(unpm), 0, 255).astype(np.uint8)
    out[..., 3] = np.clip(np.rint(a_res), 0, 255).astype(np.uint8)
    return Image.fromarray(out, mode="RGBA")


def union_bbox_of_sheet(sheet: Image.Image) -> Tuple[int, int, int, int] | None:
    """Return union (x0, y0, x1, y1) inclusive-exclusive bbox across all 16 cells."""
    x0, y0, x1, y1 = CELL_W, CELL_H, 0, 0
    found = False
    for r in range(GRID):
        for c in range(GRID):
            cell = sheet.crop((c * CELL_W, r * CELL_H, (c + 1) * CELL_W, (r + 1) * CELL_H))
            bb = cell.getbbox()
            if bb is not None:
                found = True
                x0 = min(x0, bb[0])
                y0 = min(y0, bb[1])
                x1 = max(x1, bb[2])
                y1 = max(y1, bb[3])
    return (x0, y0, x1, y1) if found else None


def compute_transform(
    eff_id: int, bbox: Tuple[int, int, int, int]
) -> Tuple[float, float, float, float, float]:
    """Return (scale, anchor_x, anchor_y, shift_x, shift_y) guaranteed to fit inside safe cell."""
    bx0, by0, bx1, by1 = bbox
    bw = bx1 - bx0
    bh = by1 - by0
    safe_w = CELL_W - 2 * SAFE_MARGIN  # 246
    safe_h = CELL_H - 2 * SAFE_MARGIN  # 250

    if 285 <= eff_id <= 294:
        target_scale = 1.18
        ax = (bx0 + bx1) / 2.0
        ay = float(by1)
        dest_cx = CELL_W / 2.0
        dest_by = float(CELL_H - SAFE_MARGIN - 2)  # 249, closer to feet
    elif 295 <= eff_id <= 304:
        target_scale = 1.22
        ax = 124.0
        ay = 224.0
        dest_cx = 124.0
        dest_by = None
    else:  # 305..314
        target_scale = 1.17
        ax = (bx0 + bx1) / 2.0
        ay = (by0 + by1) / 2.0
        dest_cx = CELL_W / 2.0
        dest_by = None

    max_fit = min(safe_w / bw, safe_h / bh)
    scale = min(target_scale, max_fit)
    # Prevent shrinking or microscopic no-op rounding noise
    if scale < 1.005:
        return (1.0, ax, ay, 0.0, 0.0)

    # Project union bbox with (scale, ax, ay)
    nx0 = ax + (bx0 - ax) * scale
    nx1 = ax + (bx1 - ax) * scale
    ny0 = ay + (by0 - ay) * scale
    ny1 = ay + (by1 - ay) * scale

    # Horizontal centering nudge if needed to stay strictly inside [SAFE_MARGIN, CELL_W - SAFE_MARGIN]
    if 285 <= eff_id <= 294 or 305 <= eff_id <= 314:
        ncx = (nx0 + nx1) / 2.0
        dx = dest_cx - ncx
    else:
        dx = 0.0
    nx0 += dx
    nx1 += dx
    if nx0 < SAFE_MARGIN:
        dx += SAFE_MARGIN - nx0
    if nx1 > CELL_W - SAFE_MARGIN:
        dx -= nx1 - (CELL_W - SAFE_MARGIN)

    # Vertical nudge: keep flame base close to feet (without clipping top spires)
    dy = 0.0
    if dest_by is not None:
        # Try shifting base down toward dest_by, but never push ny0 above SAFE_MARGIN
        desired_dy = dest_by - ny1
        dy = desired_dy
    ny0 += dy
    ny1 += dy
    if ny0 < SAFE_MARGIN:
        dy += SAFE_MARGIN - ny0
    if ny1 > CELL_H - SAFE_MARGIN:
        dy -= ny1 - (CELL_H - SAFE_MARGIN)

    return (scale, ax, ay, dx, dy)


def upscale_sheet(sheet: Image.Image, eff_id: int) -> Tuple[Image.Image, Tuple[int, int, int, int], Tuple[int, int, int, int], float]:
    bbox = union_bbox_of_sheet(sheet)
    if bbox is None:
        return sheet.copy(), (0, 0, 0, 0), (0, 0, 0, 0), 1.0

    scale, ax, ay, dx, dy = compute_transform(eff_id, bbox)
    if scale <= 1.005:
        return sheet.copy(), bbox, bbox, 1.0

    out_sheet = Image.new("RGBA", (CELL_W * GRID, CELL_H * GRID), (0, 0, 0, 0))
    for r in range(GRID):
        for c in range(GRID):
            cell = sheet.crop((c * CELL_W, r * CELL_H, (c + 1) * CELL_W, (r + 1) * CELL_H))
            cbb = cell.getbbox()
            if cbb is None:
                continue
            cx0, cy0, cx1, cy1 = cbb
            crop = cell.crop(cbb)
            # Compute scaled destination bounds inside cell using consistent sheet-wide scale & anchor
            dest_x0 = int(round(ax + (cx0 - ax) * scale + dx))
            dest_y0 = int(round(ay + (cy0 - ay) * scale + dy))
            dest_x1 = int(round(ax + (cx1 - ax) * scale + dx))
            dest_y1 = int(round(ay + (cy1 - ay) * scale + dy))
            # Strict clamp inside [SAFE_MARGIN, CELL_W/H - SAFE_MARGIN]
            nw = max(1, dest_x1 - dest_x0)
            nh = max(1, dest_y1 - dest_y0)
            scaled = premul_resize(crop, (nw, nh))
            px0 = max(SAFE_MARGIN, min(CELL_W - SAFE_MARGIN - nw, dest_x0))
            py0 = max(SAFE_MARGIN, min(CELL_H - SAFE_MARGIN - nh, dest_y0))
            # Re-verify no cell-border leak
            if px0 + scaled.width > CELL_W - SAFE_MARGIN:
                scaled = scaled.crop((0, 0, CELL_W - SAFE_MARGIN - px0, scaled.height))
            if py0 + scaled.height > CELL_H - SAFE_MARGIN:
                scaled = scaled.crop((0, 0, scaled.width, CELL_H - SAFE_MARGIN - py0))
            out_sheet.alpha_composite(scaled, (px0, py0))

    after_bbox = union_bbox_of_sheet(out_sheet) or (0, 0, 0, 0)
    # Final safety assertion: 1px outer border in x4 cells is strictly alpha==0
    return out_sheet, bbox, after_bbox, scale


def main() -> int:
    for base in DEST_BASES:
        for zoom in SHEET_DIMS:
            (base / zoom).mkdir(parents=True, exist_ok=True)

    count = 0
    for eff_id in range(285, 315):
        src_path = SRC_BASE / f"ImgEffect_{eff_id}.png"
        if not src_path.exists():
            src_path = FALLBACK_SRC_BASE / f"ImgEffect_{eff_id}.png"
        if not src_path.exists():
            raise FileNotFoundError(f"Missing source aura sheet: ImgEffect_{eff_id}.png")

        src_im = Image.open(src_path).convert("RGBA")
        if src_im.size != SHEET_DIMS["x4"]:
            raise ValueError(f"{src_path} expected {SHEET_DIMS['x4']}, got {src_im.size}")

        x4_out, before_bb, after_bb, scale = upscale_sheet(src_im, eff_id)

        # Verify every x4 cell keeps clean 1px transparent outer border
        arr = np.asarray(x4_out)
        for r in range(GRID):
            for c in range(GRID):
                cell_a = arr[r * CELL_H:(r + 1) * CELL_H, c * CELL_W:(c + 1) * CELL_W, 3]
                if cell_a[0, :].max() > 0 or cell_a[-1, :].max() > 0 or cell_a[:, 0].max() > 0 or cell_a[:, -1].max() > 0:
                    raise RuntimeError(f"Border pixel leaked in ImgEffect_{eff_id} cell ({r},{c})")

        # Render x4, x3, x2, x1 cleanly and write to primary dest, then byte-copy to mirror dest
        primary = DEST_BASES[0]
        mirrors = DEST_BASES[1:]
        for zoom, dims in SHEET_DIMS.items():
            out_im = x4_out if zoom == "x4" else premul_resize(x4_out, dims)
            out_file = primary / zoom / f"ImgEffect_{eff_id}.png"
            out_im.save(out_file, format="PNG", optimize=True)
            # Re-open & verify Pillow integrity + exact dimensions
            with Image.open(out_file) as v:
                v.load()
                if v.size != dims:
                    raise RuntimeError(f"Dimension mismatch {out_file}: {v.size} != {dims}")
            for mbase in mirrors:
                mirror_file = mbase / zoom / f"ImgEffect_{eff_id}.png"
                shutil.copy2(out_file, mirror_file)

        print(
            f"ImgEffect_{eff_id}: scale={scale:.3f}x  "
            f"before={before_bb} ({before_bb[2]-before_bb[0]}x{before_bb[3]-before_bb[1]})  "
            f"after={after_bb} ({after_bb[2]-after_bb[0]}x{after_bb[3]-after_bb[1]})"
        )
        count += 1

    print(f"DONE: updated {count}/30 aura sheets across x1..x4 in both data/effect/ and New/data/effect/.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
