using System;
using System.Collections.Generic;
using UnityEngine;

namespace Mod.CustomPanel
{
    /// <summary>
    /// H11: Eye button in Panel header toggling a floating Full Character Stats &amp; Active Effects summary.
    /// Aggregates non-zero bonuses from arrItemBody + Intrinsic + Sets + active ItemTime buffs.
    /// </summary>
    internal static class FullStatsPanel
    {
        private const string RMS_KEY = "panel_show_full_stats";
        private const int EYE_LOGICAL_W = 14;
        private const int EYE_LOGICAL_H = 12;

        internal static bool IsOpen { get; private set; }
        private static bool prefLoaded;
        private static long lastCalcMs;
        private enum RowStyle
        {
            Header,
            Active,
            Highlight,
            Normal,
            Muted
        }

        private static readonly List<string> lines = new List<string>(48);
        private static readonly List<RowStyle> rowStyles = new List<RowStyle>(48);

        private static int scrollY;
        private static int maxScrollY;
        private static int cachedCardW = 128;
        private static int lastCardX, lastCardY, lastCardW, lastCardH;
        private static bool isDraggingScroll;
        private static int dragStartPy, dragStartScrollY;

        private static Image eyeImgIdle;
        private static Image eyeImgOpen;
        private static int eyeCachedZoom = -1;

        private static void EnsureLoaded()
        {
            if (prefLoaded) return;
            prefLoaded = true;
            int v = Rms.loadRMSInt(RMS_KEY);
            IsOpen = v == 1;
        }

        internal static void Toggle()
        {
            EnsureLoaded();
            IsOpen = !IsOpen;
            Rms.saveRMSInt(RMS_KEY, IsOpen ? 1 : 0);
            lastCalcMs = 0L;
        }

        private static void GetEyeRect(Panel panel, out int ex, out int ey, out int ew, out int eh)
        {
            ew = EYE_LOGICAL_W;
            eh = EYE_LOGICAL_H;
            ex = panel.X + panel.W - ew - 3;
            ey = 36;
        }

        private static void EnsureEyeImages()
        {
            int zoom = Math.Max(1, mGraphics.zoomLevel);
            if (eyeCachedZoom == zoom
                && eyeImgIdle != null && eyeImgIdle.texture != null
                && eyeImgOpen != null && eyeImgOpen.texture != null)
            {
                return;
            }
            if (eyeImgIdle != null)
            {
                mGraphics.QueueDestroyImage(eyeImgIdle);
                eyeImgIdle = null;
            }
            if (eyeImgOpen != null)
            {
                mGraphics.QueueDestroyImage(eyeImgOpen);
                eyeImgOpen = null;
            }
            int pixW = EYE_LOGICAL_W * zoom;
            int pixH = EYE_LOGICAL_H * zoom;
            eyeImgIdle = BuildEyeImage(pixW, pixH, false);
            eyeImgOpen = BuildEyeImage(pixW, pixH, true);
            eyeCachedZoom = zoom;
        }

        private static Color HexColor(int rgb, float a = 1f)
        {
            return new Color(
                ((rgb >> 16) & 0xFF) / 255f,
                ((rgb >> 8) & 0xFF) / 255f,
                (rgb & 0xFF) / 255f,
                a);
        }

        private static float Clamp01(float v)
        {
            return v < 0f ? 0f : (v > 1f ? 1f : v);
        }

        private static float SmoothStep(float edge0, float edge1, float x)
        {
            float t = Clamp01((x - edge0) / (edge1 - edge0));
            return t * t * (3f - 2f * t);
        }

        private static Color BlendOver(Color dst, Color src)
        {
            float a = src.a + dst.a * (1f - src.a);
            if (a <= 0.0001f) return new Color(0f, 0f, 0f, 0f);
            float r = (src.r * src.a + dst.r * dst.a * (1f - src.a)) / a;
            float g = (src.g * src.a + dst.g * dst.a * (1f - src.a)) / a;
            float b = (src.b * src.a + dst.b * dst.a * (1f - src.a)) / a;
            return new Color(r, g, b, a);
        }

        private static float RoundedBoxSdf(float px, float py, float halfW, float halfH, float r)
        {
            float qx = Math.Abs(px) - (halfW - r);
            float qy = Math.Abs(py) - (halfH - r);
            float ox = qx > 0f ? qx : 0f;
            float oy = qy > 0f ? qy : 0f;
            float outside = (float)Math.Sqrt(ox * ox + oy * oy);
            float inside = Math.Min(Math.Max(qx, qy), 0f);
            return outside + inside - r;
        }

        private static Image BuildEyeImage(int pixW, int pixH, bool open)
        {
            Texture2D tex = new Texture2D(pixW, pixH, TextureFormat.RGBA32, false);
            tex.filterMode = FilterMode.Bilinear;
            tex.wrapMode = TextureWrapMode.Clamp;

            Color[] pixels = new Color[pixW * pixH];
            float aspect = (float)pixW / pixH;
            float borderMargin = 0.05f;
            float halfW = aspect - borderMargin;
            float halfH = 1f - borderMargin;
            float cornerR = 0.30f;
            float pxUnit = 2f / pixH;
            float outlineThickness = Math.Max(0.11f, pxUnit * 1.15f);

            // Button palette (harmonizes with classic NRO golden-amber [X] button)
            Color outlineCol = open ? HexColor(0x05382A) : HexColor(0x3B1E08);
            Color gradTop = open ? HexColor(0x34D399) : HexColor(0xF7C95B);
            Color gradMid = open ? HexColor(0x059669) : HexColor(0xDC8428);
            Color gradBot = open ? HexColor(0x04563F) : HexColor(0x9B4E12);
            Color bevelHi = open ? HexColor(0xA7F3D0, 0.85f) : HexColor(0xFFF2B8, 0.85f);
            Color bevelLo = open ? HexColor(0x023B2C, 0.55f) : HexColor(0x5B2806, 0.55f);
            Color lashCol = open ? HexColor(0x052E24) : HexColor(0x1C1008);
            Color scleraTop = HexColor(0xD6E2EE);
            Color scleraWhite = HexColor(0xFFFFFF);
            Color limbalCol = open ? HexColor(0x064E3B) : HexColor(0x0B3B60);
            Color irisOuter = open ? HexColor(0x10B981) : HexColor(0x0284C7);
            Color irisInner = open ? HexColor(0xFDE047) : HexColor(0x38BDF8);
            Color pupilCol = HexColor(0x0B0F1A);
            Color sparkleMain = HexColor(0xFFFFFF);
            Color sparkleSub = HexColor(0xE0F2FE, 0.92f);
            Color glowCol = open ? HexColor(0x6EE7B7, 0.34f) : HexColor(0xFFE9A8, 0.18f);

            // Almond eye geometry
            float eyeCY = 0.02f;
            float eyeHalfW = aspect * 0.72f;
            float eyeHalfH = 0.51f;
            float irisR = eyeHalfH * 0.84f;
            float pupilR = irisR * 0.45f;
            float sp1X = -0.34f * irisR;
            float sp1Y = -0.30f * irisR;
            float sp1R = 0.21f * irisR;
            float sp2X = 0.30f * irisR;
            float sp2Y = 0.26f * irisR;
            float sp2R = 0.105f * irisR;

            const int SS = 4;
            const float INV_SS = 1f / (SS * SS);

            for (int py = 0; py < pixH; py++)
            {
                int rowIdx = (pixH - 1 - py) * pixW;
                for (int px = 0; px < pixW; px++)
                {
                    float sumR = 0f, sumG = 0f, sumB = 0f, sumA = 0f;

                    for (int sy = 0; sy < SS; sy++)
                    {
                        float fy = py + (sy + 0.5f) / SS;
                        float ny = (fy / pixH) * 2f - 1f; // -1 top, +1 bottom

                        for (int sx = 0; sx < SS; sx++)
                        {
                            float fx = px + (sx + 0.5f) / SS;
                            float nx = ((fx / pixW) * 2f - 1f) * aspect;

                            float dBox = RoundedBoxSdf(nx, ny, halfW, halfH, cornerR);
                            if (dBox > 0f)
                                continue;

                            Color col;
                            if (dBox > -outlineThickness)
                            {
                                col = outlineCol;
                            }
                            else
                            {
                                // Vertical button gradient
                                float gt = Clamp01((ny + halfH - outlineThickness) / (2f * (halfH - outlineThickness)));
                                if (gt < 0.48f)
                                    col = Color.Lerp(gradTop, gradMid, gt / 0.48f);
                                else
                                    col = Color.Lerp(gradMid, gradBot, (gt - 0.48f) / 0.52f);

                                // Subtle top inner glass highlight & bottom bevel shade
                                float innerD = -dBox - outlineThickness;
                                if (innerD < pxUnit * 1.15f)
                                {
                                    if (ny < 0f)
                                    {
                                        float hi = Clamp01((-ny) / 0.9f);
                                        col = BlendOver(col, new Color(bevelHi.r, bevelHi.g, bevelHi.b, bevelHi.a * hi));
                                    }
                                    else
                                    {
                                        float lo = Clamp01(ny / 0.9f);
                                        col = BlendOver(col, new Color(bevelLo.r, bevelLo.g, bevelLo.b, bevelLo.a * lo));
                                    }
                                }

                                // Soft top glass sheen band
                                if (ny < -0.10f)
                                {
                                    float sheen = SmoothStep(-0.10f, -0.78f, ny) * (open ? 0.16f : 0.14f);
                                    col = BlendOver(col, new Color(1f, 1f, 1f, sheen));
                                }

                                // Radial warm/emerald glow behind the eye
                                float dx = nx;
                                float dy = ny - eyeCY;
                                float gDist = (float)Math.Sqrt((dx / (eyeHalfW * 1.15f)) * (dx / (eyeHalfW * 1.15f))
                                    + (dy / (eyeHalfH * 1.4f)) * (dy / (eyeHalfH * 1.4f)));
                                if (gDist < 1f)
                                {
                                    float gf = (1f - gDist);
                                    col = BlendOver(col, new Color(glowCol.r, glowCol.g, glowCol.b, glowCol.a * gf * gf));
                                }

                                // Soft drop shadow beneath lower lid
                                float u = dx / eyeHalfW;
                                float absU = Math.Abs(u);
                                if (absU <= 1.08f)
                                {
                                    float cu = Math.Min(absU, 1f);
                                    float yCurve = eyeHalfH * (1f - cu * cu);
                                    float shadowY = dy - 0.085f;
                                    if (shadowY > -yCurve * 0.4f && shadowY < yCurve + 0.14f && absU < 1.02f)
                                    {
                                        float shEdge = 1f - SmoothStep(yCurve, yCurve + 0.14f, shadowY);
                                        float shSide = 1f - SmoothStep(0.75f, 1.02f, absU);
                                        col = BlendOver(col, new Color(0f, 0f, 0f, 0.28f * shEdge * shSide));
                                    }

                                    // Expressive curved almond eye (vesica piscis / parabola pair)
                                    float yTop = -yCurve;
                                    float yBot = yCurve;
                                    float upperLash = (0.115f * (1f - 0.25f * cu * cu)) + (open ? 0.008f : 0f);
                                    float lowerLash = 0.075f * (1f - 0.30f * cu * cu);

                                    // Tapered outer corners slightly beyond u=1
                                    bool insideOuterRim = absU <= 1.0f && dy >= yTop - upperLash && dy <= yBot + lowerLash;
                                    bool insideWingTip = absU > 1.0f && absU <= 1.07f
                                        && Math.Abs(dy + (absU - 1.0f) * 0.55f) <= (1.07f - absU) * 1.15f;

                                    if (insideOuterRim || insideWingTip)
                                    {
                                        // Default to crisp dark eyelid lash contour
                                        Color eyeCol = lashCol;

                                        // Subtle highlight line along top edge of upper lid
                                        if (absU <= 0.85f && dy >= yTop - upperLash && dy < yTop - upperLash * 0.62f)
                                        {
                                            eyeCol = Color.Lerp(lashCol, bevelHi, 0.30f);
                                        }

                                        // Inside sclera opening
                                        if (absU < 1.0f && dy > yTop && dy < yBot)
                                        {
                                            float span = Math.Max(0.001f, yBot - yTop);
                                            float relY = (dy - yTop) / span; // 0 top lid, 1 bottom lid
                                            float ao = SmoothStep(0f, 0.36f, relY);
                                            eyeCol = Color.Lerp(scleraTop, scleraWhite, ao);

                                            // Iris & pupil clipped inside almond
                                            float dIris = (float)Math.Sqrt(dx * dx + dy * dy);
                                            if (dIris <= irisR)
                                            {
                                                float rNorm = dIris / irisR;
                                                if (rNorm > 0.80f)
                                                {
                                                    eyeCol = Color.Lerp(irisOuter, limbalCol, (rNorm - 0.80f) / 0.20f);
                                                }
                                                else
                                                {
                                                    // Brighter radial inner glow + lower-right crescent
                                                    float gRad = Clamp01(1f - rNorm / 0.80f);
                                                    eyeCol = Color.Lerp(irisOuter, irisInner, gRad * gRad);

                                                    // Subtle lower-right crescent highlight in iris
                                                    if (dy > 0.04f && rNorm > 0.42f && rNorm < 0.78f)
                                                    {
                                                        float angBias = Clamp01((dx * 0.5f + dy * 0.86f) / irisR);
                                                        eyeCol = Color.Lerp(eyeCol, sparkleMain, angBias * 0.38f);
                                                    }
                                                }

                                                // Glossy dark pupil
                                                if (dIris <= pupilR)
                                                {
                                                    eyeCol = pupilCol;
                                                }
                                            }

                                            // Dual specular catchlights
                                            float dSp1 = (float)Math.Sqrt((dx - sp1X) * (dx - sp1X) + (dy - sp1Y) * (dy - sp1Y));
                                            if (dSp1 <= sp1R)
                                            {
                                                eyeCol = sparkleMain;
                                            }
                                            else
                                            {
                                                float dSp2 = (float)Math.Sqrt((dx - sp2X) * (dx - sp2X) + (dy - sp2Y) * (dy - sp2Y));
                                                if (dSp2 <= sp2R)
                                                    eyeCol = BlendOver(eyeCol, sparkleSub);
                                            }
                                        }

                                        col = eyeCol;
                                    }
                                }
                            }

                            sumR += col.r * col.a;
                            sumG += col.g * col.a;
                            sumB += col.b * col.a;
                            sumA += col.a;
                        }
                    }

                    float outA = sumA * INV_SS;
                    if (outA > 0.0001f)
                        pixels[rowIdx + px] = new Color(sumR / sumA, sumG / sumA, sumB / sumA, outA);
                    else
                        pixels[rowIdx + px] = new Color(0f, 0f, 0f, 0f);
                }
            }

            tex.SetPixels(pixels);
            tex.Apply(false, false);

            return new Image
            {
                texture = tex,
                w = pixW,
                h = pixH,
                isOwnedRuntimeTexture = true
            };
        }

        internal static void PaintEyeButton(mGraphics g, Panel panel)
        {
            EnsureLoaded();
            EnsureEyeImages();
            GetEyeRect(panel, out int ex, out int ey, out int ew, out int eh);
            Image img = IsOpen ? eyeImgOpen : eyeImgIdle;
            if (img != null && img.texture != null)
            {
                g.drawImage(img, ex, ey);
            }
            else
            {
                g.setColor(IsOpen ? 0x059669 : 0xDC8428, 0.95f);
                g.fillRect(ex, ey, ew, eh);
                g.setColor(IsOpen ? 0x6EE7B7 : 0xFFF2B8, 0.95f);
                g.drawRect(ex, ey, ew - 1, eh - 1);
            }
        }

        internal static bool HandleEyeClick(Panel panel)
        {
            EnsureLoaded();
            if (GameCanvas.isPointerJustRelease)
            {
                GetEyeRect(panel, out int ex, out int ey, out int ew, out int eh);
                if (GameCanvas.isPointer(ex - 2, ey - 2, ew + 4, eh + 4))
                {
                    Toggle();
                    isDraggingScroll = false;
                    GameCanvas.isPointerJustRelease = false;
                    GameCanvas.isPointerClick = false;
                    GameCanvas.clearAllPointerEvent();
                    return true;
                }
            }

            // Scroll support when FullStatsPanel is open and overflows vertically
            if (!IsOpen || maxScrollY <= 0 || lastCardW <= 0)
            {
                isDraggingScroll = false;
                return false;
            }

            bool inCard = GameCanvas.px >= lastCardX && GameCanvas.px <= lastCardX + lastCardW
                && GameCanvas.py >= lastCardY && GameCanvas.py <= lastCardY + lastCardH;
            bool mouseInCard = GameCanvas.pxMouse >= lastCardX && GameCanvas.pxMouse <= lastCardX + lastCardW
                && GameCanvas.pyMouse >= lastCardY && GameCanvas.pyMouse <= lastCardY + lastCardH;

            if (mouseInCard)
            {
                float wheel = Input.mouseScrollDelta.y;
                if (Math.Abs(wheel) > 0.01f)
                {
                    scrollY -= (int)(wheel * 22f);
                    if (scrollY < 0) scrollY = 0;
                    if (scrollY > maxScrollY) scrollY = maxScrollY;
                }
            }

            if (GameCanvas.isPointerDown && inCard && !isDraggingScroll)
            {
                isDraggingScroll = true;
                dragStartPy = GameCanvas.py;
                dragStartScrollY = scrollY;
            }

            if (isDraggingScroll)
            {
                if (GameCanvas.isPointerDown || GameCanvas.isPointerMove)
                {
                    int delta = GameCanvas.py - dragStartPy;
                    scrollY = dragStartScrollY - delta;
                    if (scrollY < 0) scrollY = 0;
                    if (scrollY > maxScrollY) scrollY = maxScrollY;
                    if (Math.Abs(delta) > 3)
                    {
                        GameCanvas.isPointerClick = false;
                        return true;
                    }
                }
                else
                {
                    isDraggingScroll = false;
                }
            }

            return false;
        }

        internal static void Paint(mGraphics g, Panel panel)
        {
            EnsureLoaded();
            if (!IsOpen || panel == null || !panel.isShow)
                return;
            if (panel.type != 0 && panel.type != 3 && panel.type != 13)
                return;
            if (Char.myCharz() == null)
                return;

            int maxCardW = Math.Min(172, Math.Max(114, GameCanvas.w - panel.W - 10));
            long now = mSystem.currentTimeMillis();
            if (now - lastCalcMs >= 500L || lines.Count == 0)
            {
                lastCalcMs = now;
                RebuildLines(Char.myCharz(), maxCardW - 12);
                int widestW = 0;
                try
                {
                    widestW = mFont.tahoma_7b_yellow.getWidth("TỔNG HIỆU ỨNG");
                    for (int i = 0; i < lines.Count; i++)
                    {
                        int lw = GetRowFont(rowStyles[i]).getWidth(lines[i]);
                        if (lw > widestW) widestW = lw;
                    }
                }
                catch
                {
                    widestW = maxCardW - 14;
                }
                cachedCardW = Math.Min(maxCardW, Math.Max(94, widestW + 14));
            }

            int lineH = 10;
            int headerH = 17;
            int maxPh = Math.Max(120, GameCanvas.h - 40);
            int contentH = lines.Count * lineH + 4;
            int ph = Math.Min(maxPh, headerH + contentH + 2);
            int viewH = ph - headerH - 4;
            maxScrollY = Math.Max(0, contentH - viewH);
            int pw = Math.Min(maxCardW, cachedCardW + (maxScrollY > 0 ? 4 : 0));
            int px = panel.X + panel.W + 4;
            if (px + pw > GameCanvas.w - 4)
                px = Math.Max(4, GameCanvas.w - pw - 4);
            int py = Math.Max(32, panel.Y + 4);

            lastCardX = px;
            lastCardY = py;
            lastCardW = pw;
            lastCardH = ph;

            if (scrollY < 0) scrollY = 0;
            if (scrollY > maxScrollY) scrollY = maxScrollY;

            // Card background & classic golden frame
            g.setColor(0x0B1220, 0.93f);
            g.fillRect(px, py, pw, ph);
            g.setColor(0xF59E0B, 0.90f);
            g.drawRect(px, py, pw - 1, ph - 1);
            g.setColor(0x2D1B0E, 0.96f);
            g.fillRect(px + 1, py + 1, pw - 2, headerH - 1);
            mFont.tahoma_7b_yellow.drawString(g, "TỔNG HIỆU ỨNG", px + pw / 2, py + 3, mFont.CENTER);

            // Clipped scrollable list body
            g.setClip(px + 2, py + headerH + 1, pw - 4, viewH);
            int baseRy = py + headerH + 3 - scrollY;
            int viewTop = py + headerH;
            int viewBot = py + ph - 2;
            for (int i = 0; i < lines.Count; i++)
            {
                int ry = baseRy + i * lineH;
                if (ry + lineH < viewTop) continue;
                if (ry > viewBot) break;
                mFont f = GetRowFont(rowStyles[i]);
                f.drawString(g, lines[i], px + 6, ry, mFont.LEFT);
            }
            g.setClip(0, 0, GameCanvas.w, GameCanvas.h);

            // Thin golden vertical scrollbar when content overflows
            if (maxScrollY > 0)
            {
                int trackX = px + pw - 4;
                int trackY = py + headerH + 2;
                int trackH = Math.Max(16, viewH - 2);
                g.setColor(0x1E293B, 0.85f);
                g.fillRect(trackX, trackY, 2, trackH);
                int thumbH = Math.Max(14, trackH * viewH / Math.Max(1, contentH));
                int thumbY = trackY + (trackH - thumbH) * scrollY / Math.Max(1, maxScrollY);
                g.setColor(0xF59E0B, 0.95f);
                g.fillRect(trackX, thumbY, 2, thumbH);
            }
        }

        private static mFont GetRowFont(RowStyle style)
        {
            switch (style)
            {
                case RowStyle.Header: return mFont.tahoma_7b_blue;
                case RowStyle.Active: return mFont.tahoma_7_green2;
                case RowStyle.Highlight: return mFont.tahoma_7_yellow;
                case RowStyle.Muted: return mFont.tahoma_7_grey;
                default: return mFont.tahoma_7_white;
            }
        }

        private static void Add(string s, RowStyle style = RowStyle.Normal)
        {
            lines.Add(s);
            rowStyles.Add(style);
        }

        private static void AddWrapped(string text, RowStyle style, int maxWidthPx)
        {
            if (string.IsNullOrEmpty(text)) return;
            try
            {
                string[] wrapped = mFont.tahoma_7_white.splitFontArray(text, Math.Max(80, maxWidthPx));
                if (wrapped != null && wrapped.Length > 0)
                {
                    for (int i = 0; i < wrapped.Length; i++)
                    {
                        if (!string.IsNullOrEmpty(wrapped[i]))
                            Add(wrapped[i], style);
                    }
                    return;
                }
            }
            catch { }
            Add(text, style);
        }

        private static string FormatCompact(long val)
        {
            if (val >= 1000000000L) return (val / 1000000000.0).ToString("0.##") + "B";
            if (val >= 1000000L) return (val / 1000000.0).ToString("0.##") + "M";
            if (val >= 1000L) return (val / 1000.0).ToString("0.#") + "K";
            return val.ToString();
        }

        private static readonly StatTotals cachedTotals = new StatTotals();
        private static readonly HashSet<string> cachedSetOnItem = new HashSet<string>();
        private static readonly List<string> cachedSpecials = new List<string>(16);

        private sealed class StatTotals
        {
            public long hpAdd, mpAdd, dameAdd, defAdd, hpHoiAdd, mpHoiAdd;
            public int tlSd, tlSdcm, tlMob, tlSpeed, tlXgc, tlXgcc, tlChinhXac, xChuong;
            public int tlHp, tlMp, tlDef, tlHutHp, tlHutMp, tlHutHpMob, tlHutXq;
            public int tlPst, tlNe, tlHoiHp, tlHoiMp, voHieuChuong, tlHpGiamODo;
            public int tlGold, tlTnsm, tlTnsmPet;
            public int tlSexyDame, mpHoiCute, hoiDongDoi, tlBom;
            public bool khangLanh, khangTdhs, voHinh, tanHinh, teleport, lamCham, hoaDa, doSpl, subSd;
            public int tinhAn, nguyetAn, nhatAn, ltdb;
            public int godCount, dhdCount, plus10Count, worldCupCount;
            public readonly Dictionary<string, int> setCounts = new Dictionary<string, int>();
            public readonly Dictionary<string, string> setDescs = new Dictionary<string, string>();

            public void Reset()
            {
                hpAdd = mpAdd = dameAdd = defAdd = hpHoiAdd = mpHoiAdd = 0L;
                tlSd = tlSdcm = tlMob = tlSpeed = tlXgc = tlXgcc = tlChinhXac = xChuong = 0;
                tlHp = tlMp = tlDef = tlHutHp = tlHutMp = tlHutHpMob = tlHutXq = 0;
                tlPst = tlNe = tlHoiHp = tlHoiMp = voHieuChuong = tlHpGiamODo = 0;
                tlGold = tlTnsm = tlTnsmPet = 0;
                tlSexyDame = mpHoiCute = hoiDongDoi = tlBom = 0;
                khangLanh = khangTdhs = voHinh = tanHinh = teleport = lamCham = hoaDa = doSpl = subSd = false;
                tinhAn = nguyetAn = nhatAn = ltdb = 0;
                godCount = dhdCount = plus10Count = worldCupCount = 0;
                setCounts.Clear();
                setDescs.Clear();
            }
        }

        private static string GetSetFamilyName(int optionId)
        {
            switch (optionId)
            {
                case 129:
                case 141: return "Set Songoku";
                case 127:
                case 139: return "Set Thiên Xin Hăng";
                case 128:
                case 140: return "Set Kirin";
                case 131:
                case 143: return "Set Ốc Tiêu";
                case 132:
                case 144: return "Set Pikkoro ĐMV";
                case 130:
                case 142: return "Set Picolo";
                case 135:
                case 138: return "Set Nappa";
                case 133:
                case 136: return "Set Kakarot";
                case 134:
                case 137: return "Set Cadic";
                case 233:
                case 234: return "Set Gohan";
                case 251:
                case 252:
                case 253:
                case 254: return "Set Thần Hủy Diệt";
                case 245:
                case 246:
                case 247:
                case 248: return "Set Thần Vũ Trụ Kaio";
                case 237:
                case 238:
                case 239:
                case 240: return "Set Nail";
                case 241:
                case 242:
                case 243:
                case 244: return "Set Cadic M";
                default: return null;
            }
        }

        private static bool IsSetEffectOption(int optionId)
        {
            return (optionId >= 136 && optionId <= 144)
                || optionId == 234
                || (optionId >= 238 && optionId <= 240)
                || (optionId >= 242 && optionId <= 244)
                || (optionId >= 246 && optionId <= 248)
                || (optionId >= 252 && optionId <= 254);
        }

        private static void AccumulateOptions(Item it, StatTotals st, bool isBodySlot0To4)
        {
            if (it == null) return;

            if (it.template != null)
            {
                int tid = it.template.id;
                if (tid >= 592 && tid <= 594)
                    st.teleport = true;
                if (tid == 966 || tid == 982 || tid == 983 || tid == 883 || tid == 904)
                    st.worldCupCount++;
                if (isBodySlot0To4 && tid >= 555 && tid <= 567)
                    st.godCount++;
            }

            if (it.itemOption == null) return;

            bool countedDhd = false;
            bool countedPlus10 = false;
            HashSet<string> countedSetOnItem = null;
            if (isBodySlot0To4)
            {
                cachedSetOnItem.Clear();
                countedSetOnItem = cachedSetOnItem;
            }

            for (int j = 0; j < it.itemOption.Length; j++)
            {
                ItemOption op = it.itemOption[j];
                if (op == null || op.optionTemplate == null) continue;
                int id = op.optionTemplate.id;
                int p = op.param;

                switch (id)
                {
                    case 0: st.dameAdd += p; break;
                    case 2: st.hpAdd += (long)p * 1000L; st.mpAdd += (long)p * 1000L; break;
                    case 3: st.voHieuChuong += p; break;
                    case 5: st.tlSdcm += p; break;
                    case 6: st.hpAdd += p; break;
                    case 7: st.mpAdd += p; break;
                    case 8: st.tlHutXq += p; break;
                    case 16:
                    case 114:
                    case 148: st.tlSpeed += p; break;
                    case 18: st.tlChinhXac += p; break;
                    case 19: st.tlMob += p; break;
                    case 21:
                        if (isBodySlot0To4 && p == 80 && !countedDhd) { st.dhdCount++; countedDhd = true; }
                        break;
                    case 22: st.hpAdd += (long)p * 1000L; break;
                    case 23: st.mpAdd += (long)p * 1000L; break;
                    case 24: st.lamCham = true; break;
                    case 25: st.tanHinh = true; break;
                    case 26: st.hoaDa = true; break;
                    case 27: st.hpHoiAdd += p; break;
                    case 28: st.mpHoiAdd += p; break;
                    case 33: st.teleport = true; break;
                    case 34: st.tinhAn++; break;
                    case 35: st.nguyetAn++; break;
                    case 36: st.nhatAn++; break;
                    case 47: st.defAdd += p; break;
                    case 48: st.hpAdd += p; st.mpAdd += p; break;
                    case 49:
                    case 50:
                    case 147: st.tlSd += p; break;
                    case 72:
                        if (isBodySlot0To4 && p >= 10 && !countedPlus10) { st.plus10Count++; countedPlus10 = true; }
                        break;
                    case 77: st.tlHp += p; break;
                    case 80: st.tlHoiHp += p; break;
                    case 81: st.tlHoiMp += p; break;
                    case 88:
                    case 101: st.tlTnsm += p; break;
                    case 94: st.tlDef += p; break;
                    case 95: st.tlHutHp += p; break;
                    case 96: st.tlHutMp += p; break;
                    case 97: st.tlPst += p; break;
                    case 98: st.tlXgc += p; break;
                    case 99: st.tlXgcc += p; break;
                    case 100: st.tlGold += p; break;
                    case 103: st.tlMp += p; break;
                    case 104: st.tlHutHpMob += p; break;
                    case 105: st.voHinh = true; break;
                    case 106: st.khangLanh = true; break;
                    case 108:
                    case 111: st.tlNe += p; break;
                    case 109: st.tlHpGiamODo += p; break;
                    case 110: st.doSpl = true; break;
                    case 116: st.khangTdhs = true; break;
                    case 117:
                    case 226:
                        if (p > st.tlSexyDame) st.tlSexyDame = p;
                        break;
                    case 153: st.tlBom += p; break;
                    case 156:
                        st.subSd = true;
                        st.tlTnsm += p;
                        st.tlGold += p;
                        break;
                    case 159:
                        if (p > st.xChuong) st.xChuong = p;
                        break;
                    case 160: st.tlTnsmPet += p; break;
                    case 162: st.mpHoiCute += p; break;
                    case 173: st.hoiDongDoi += p; break;
                    case 211: st.ltdb++; break;
                }

                if (isBodySlot0To4)
                {
                    string setName = GetSetFamilyName(id);
                    if (setName != null)
                    {
                        if (!countedSetOnItem.Contains(setName))
                        {
                            countedSetOnItem.Add(setName);
                            st.setCounts[setName] = st.setCounts.TryGetValue(setName, out int cnt) ? cnt + 1 : 1;
                        }
                        if (IsSetEffectOption(id) && !st.setDescs.ContainsKey(setName))
                        {
                            string desc = op.getOptionString();
                            if (!string.IsNullOrEmpty(desc))
                            {
                                desc = desc.Trim();
                                if (desc.StartsWith("$")) desc = desc.Substring(1).Trim();
                                st.setDescs[setName] = desc;
                            }
                        }
                    }
                }
            }
        }

        private static Item FindPorataFusionItem(Char me)
        {
            if (me == null || !me.isFusion || me.arrItemBag == null)
                return null;
            int[] tiers = { 1933, 1930, 1819, 921 };
            for (int t = 0; t < tiers.Length; t++)
            {
                for (int i = 0; i < me.arrItemBag.Length; i++)
                {
                    Item it = me.arrItemBag[i];
                    if (it != null && it.template != null && it.template.id == tiers[t])
                        return it;
                }
            }
            return null;
        }

        private static void AddSetLine(string name, int count, string desc, int maxWidthPx)
        {
            bool full = count >= 5;
            string line = name + ": " + count + "/5" + (full ? " [KÍCH HOẠT]" : "");
            Add(line, full ? RowStyle.Highlight : RowStyle.Active);
            if (full && !string.IsNullOrEmpty(desc))
                AddWrapped("  ↳ " + desc, RowStyle.Normal, maxWidthPx);
        }

        private static void RebuildLines(Char me, int maxWidthPx)
        {
            lines.Clear();
            rowStyles.Clear();

            StatTotals st = cachedTotals;
            st.Reset();
            if (me.arrItemBody != null)
            {
                for (int i = 0; i < me.arrItemBody.Length; i++)
                {
                    Item it = me.arrItemBody[i];
                    if (it != null)
                        AccumulateOptions(it, st, i >= 0 && i <= 4);
                }
            }

            Item porataItem = FindPorataFusionItem(me);
            if (porataItem != null)
                AccumulateOptions(porataItem, st, false);

            // 1. Attack
            Add("— TẤN CÔNG —", RowStyle.Header);
            Add("Sức đánh: +" + st.tlSd + "% | SĐ CM: +" + st.tlSdcm + "%",
                (st.tlSd > 0 || st.tlSdcm > 0) ? RowStyle.Active : RowStyle.Muted);
            Add("Chí mạng: " + me.cCriticalFull + "% | Đ.quái: +" + st.tlMob + "%",
                (me.cCriticalFull > 0 || st.tlMob > 0) ? RowStyle.Normal : RowStyle.Muted);
            Add("Tốc chạy: +" + st.tlSpeed + "% | C.xác: +" + st.tlChinhXac + "%",
                (st.tlSpeed > 0 || st.tlChinhXac > 0) ? RowStyle.Active : RowStyle.Muted);
            if (st.tlXgc > 0 || st.tlXgcc > 0)
                Add("Xuyên giáp C: " + st.tlXgc + "% | CC: " + st.tlXgcc + "%", RowStyle.Active);
            if (st.xChuong > 0)
                Add("xChưởng: x" + st.xChuong, RowStyle.Highlight);

            // 3. Survival / Lifesteal / Reflect (ALWAYS shown!)
            Add("— HÚT / PHẢN / SINH TỒN —", RowStyle.Header);
            Add("HP: +" + st.tlHp + "% | KI: +" + st.tlMp + "% | Giáp: +" + st.tlDef + "%",
                (st.tlHp > 0 || st.tlMp > 0 || st.tlDef > 0) ? RowStyle.Active : RowStyle.Muted);
            Add("Hút HP: " + st.tlHutHp + "% | Hút KI: " + st.tlHutMp + "%",
                (st.tlHutHp > 0 || st.tlHutMp > 0) ? RowStyle.Active : RowStyle.Muted);
            Add("Hút HP quái: " + st.tlHutHpMob + "% | Hút XQ: " + st.tlHutXq + "%",
                (st.tlHutHpMob > 0 || st.tlHutXq > 0) ? RowStyle.Active : RowStyle.Muted);
            Add("Phản ST: " + st.tlPst + "% | Né đòn: " + st.tlNe + "%",
                (st.tlPst > 0 || st.tlNe > 0) ? RowStyle.Active : RowStyle.Muted);
            Add("Hồi HP/30s: " + st.tlHoiHp + "% | KI/30s: " + st.tlHoiMp + "%",
                (st.tlHoiHp > 0 || st.tlHoiMp > 0) ? RowStyle.Active : RowStyle.Muted);
            if (st.hpHoiAdd > 0 || st.mpHoiAdd > 0)
                Add("Hồi cố định: HP+" + FormatCompact(st.hpHoiAdd) + " KI+" + FormatCompact(st.mpHoiAdd), RowStyle.Normal);
            if (st.voHieuChuong > 0 || st.tlHpGiamODo > 0)
                Add("VH chưởng: " + st.voHieuChuong + "% | Ở dơ: -" + st.tlHpGiamODo + "%", RowStyle.Normal);

            // 4. Farm
            Add("— FARM & RƠI ĐỒ —", RowStyle.Header);
            Add("Vàng rơi: +" + st.tlGold + "% | TNSM: +" + st.tlTnsm + "%",
                (st.tlGold > 0 || st.tlTnsm > 0) ? RowStyle.Active : RowStyle.Muted);
            if (st.tlTnsmPet > 0)
                Add("TNSM Đệ tử: +" + st.tlTnsmPet + "%", RowStyle.Active);

            // 5. Equipped Sets & Ấn
            Add("— SET TRANG BỊ & ẤN —", RowStyle.Header);
            bool anySet = false;
            foreach (var kv in st.setCounts)
            {
                anySet = true;
                st.setDescs.TryGetValue(kv.Key, out string desc);
                AddSetLine(kv.Key, kv.Value, desc, maxWidthPx);
            }
            if (st.godCount > 0) { anySet = true; AddSetLine("Set Thần Linh", st.godCount, null, maxWidthPx); }
            if (st.dhdCount > 0) { anySet = true; AddSetLine("Set Hủy Diệt", st.dhdCount, null, maxWidthPx); }
            if (st.plus10Count > 0) { anySet = true; AddSetLine("Set Full +10", st.plus10Count, null, maxWidthPx); }
            if (st.worldCupCount > 0) { anySet = true; AddSetLine("Set World Cup", st.worldCupCount, null, maxWidthPx); }
            if (st.tinhAn > 0) { anySet = true; Add("Tinh Ấn: " + st.tinhAn + "/5", st.tinhAn >= 5 ? RowStyle.Highlight : RowStyle.Active); }
            if (st.nguyetAn > 0) { anySet = true; Add("Nguyệt Ấn: " + st.nguyetAn + "/5", st.nguyetAn >= 5 ? RowStyle.Highlight : RowStyle.Active); }
            if (st.nhatAn > 0) { anySet = true; Add("Nhật Ấn: " + st.nhatAn + "/5", st.nhatAn >= 5 ? RowStyle.Highlight : RowStyle.Active); }
            if (st.ltdb > 0) { anySet = true; Add("Lý Tưởng Đặc Biệt: " + st.ltdb, RowStyle.Active); }
            if (!anySet)
                Add("Chưa mặc set kích hoạt", RowStyle.Muted);

            // 6. Special passives
            Add("— HIỆU ỨNG ĐẶC BIỆT —", RowStyle.Header);
            List<string> specials = cachedSpecials;
            specials.Clear();
            if (st.khangLanh) specials.Add("Kháng lạnh");
            if (st.khangTdhs) specials.Add("Kháng TDHS");
            if (st.voHinh) specials.Add("Vô hình");
            if (st.tanHinh) specials.Add("Tàn hình");
            if (st.teleport) specials.Add("DCTT");
            if (st.lamCham) specials.Add("Làm chậm");
            if (st.hoaDa) specials.Add("Hóa đá");
            if (st.doSpl) specials.Add("Dò SPL");
            if (st.tlSexyDame > 0) specials.Add("Đẹp +" + st.tlSexyDame + "% SĐ");
            if (st.mpHoiCute > 0) specials.Add("Cute +" + st.mpHoiCute + "% KI/s");
            if (st.hoiDongDoi > 0) specials.Add("Hồi ĐĐ +" + st.hoiDongDoi + "%");
            if (st.tlBom > 0) specials.Add("Nổ " + st.tlBom + "%");
            if (st.subSd) specials.Add("Giảm 50% SĐ/HP/KI");
            if (specials.Count > 0)
                AddWrapped(string.Join(", ", specials), RowStyle.Highlight, maxWidthPx);
            else
                Add("Chưa có hiệu ứng đặc biệt", RowStyle.Muted);
        }
    }
}
