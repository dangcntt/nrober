using System;
using System.Collections.Generic;
using System.Globalization;
using Mod.Xmap;
using UnityEngine;

namespace Mod
{
    /// <summary>
    /// Hooks cho giai đoạn P2 (Vũ Trụ 6 & Ma Giới) và cmd 120 sub 4/5/6 (Oxy, BP/Quest Toast & Badge, Tháp Vô Tận):
    /// - Mũi tên chỉ đường nhấp nháy tới Waypoint / mục tiêu.
    /// - Thanh hơi thở (Oxy) dưới biển (local preview hoặc server-driven qua sub 4).
    /// - Pill HUD Tháp Vô Tận (sub 6) và Toast/Badge Hộ Chiếu - Nhiệm vụ ngày (sub 5).
    /// - Lệnh chat test nhanh trên local (p2scale, p2aura, p2shadow, p2badge, p2breath, p2arrow, p2reset, p2help).
    /// </summary>
    internal static class P2ExpansionHooks
    {
        private struct HudToast
        {
            public string Title;
            public string Body;
            public short IconId;
            public long ExpireAtMs;
            public int DurationMs;
        }

        internal static bool ForceShowNearestWaypoint;
        internal static bool ExplicitTargetActive;
        internal static int ExplicitTargetX;
        internal static int ExplicitTargetY;
        internal static string ExplicitTargetLabel = "Mục tiêu";

        internal static float BreathCurrent;
        internal static float BreathMax;
        internal static bool ManualBodyScaleOverride;

        internal static bool IsOxyActive => _oxyActive;
        internal static int CurrentOxyPct => _oxyPct;
        internal static bool HasOxyBuff => _oxyBuff1898;

        // Server-driven Oxy HUD (cmd 120 sub 4)
        private static bool _oxyServerDriven;
        private static bool _oxyActive;
        private static int _oxyPct = 100;
        private static int _oxyBuffTtlSec;
        private static long _oxyBuffSyncAtMs;
        private static bool _oxySafePlatform;
        private static bool _oxySuffocating;
        private static bool _oxyBuff1898;

        // Server-driven Endless Tower HUD (cmd 120 sub 6)
        private static bool _towerActive;
        private static int _towerFloor;
        private static int _towerTimerSec;
        private static long _towerTimerSyncMs;
        private static int _towerBossHpPct = -1;
        private static byte _towerFlags;

        // Server-driven BP / Quest Toast Queue (cmd 120 sub 5)
        private static readonly Queue<HudToast> _toastQueue = new Queue<HudToast>(4);
        private static bool _hasActiveToast;
        private static HudToast _activeToast;

        internal static void ResetServerHudState()
        {
            _oxyServerDriven = false;
            _oxyActive = false;
            _oxyPct = 100;
            _oxyBuffTtlSec = 0;
            _oxySafePlatform = false;
            _oxySuffocating = false;
            _oxyBuff1898 = false;

            _towerActive = false;
            _towerFloor = 0;
            _towerTimerSec = 0;
            _towerBossHpPct = -1;
            _towerFlags = 0;

            _toastQueue.Clear();
            _hasActiveToast = false;
            ExplicitTargetActive = false;
            ForceShowNearestWaypoint = false;
            ManualBodyScaleOverride = false;
            BreathCurrent = 0f;
            BreathMax = 0f;
        }

        internal static void SyncOxyFromServer(bool active, int oxyPct, int buffTtlSec, byte flags)
        {
            _oxyServerDriven = true;
            _oxyActive = active;
            _oxyPct = Mathf.Clamp(oxyPct, 0, 100);
            _oxyBuffTtlSec = Math.Max(0, buffTtlSec);
            _oxyBuffSyncAtMs = mSystem.currentTimeMillis();
            _oxySafePlatform = (flags & 0x01) != 0;
            _oxySuffocating = (flags & 0x02) != 0;
            _oxyBuff1898 = (flags & 0x04) != 0;
            if (active)
            {
                BreathMax = 100f;
                BreathCurrent = _oxyPct;
            }
            else
            {
                BreathMax = 0f;
                BreathCurrent = 0f;
            }
        }

        internal static void SyncTowerHud(bool active, int floor, int timerSec, int bossHpPct, byte flags)
        {
            _towerActive = active;
            _towerFloor = Math.Max(0, floor);
            _towerTimerSec = Math.Max(0, timerSec);
            _towerTimerSyncMs = mSystem.currentTimeMillis();
            _towerBossHpPct = bossHpPct;
            _towerFlags = flags;
        }

        internal static void EnqueueToast(string title, string body, short iconId, int durationMs)
        {
            if (_toastQueue.Count >= 3)
                _toastQueue.Dequeue();
            _toastQueue.Enqueue(new HudToast
            {
                Title = title ?? string.Empty,
                Body = body ?? string.Empty,
                IconId = iconId,
                DurationMs = durationMs > 500 ? durationMs : 3500,
                ExpireAtMs = 0L
            });
        }

        internal static void OnMapLoaded(int mapId)
        {
            if (!ManualBodyScaleOverride)
            {
                float targetScale = (mapId >= 194 && mapId <= 200) ? 0.72f : 1f;
                if (Char.myCharz() != null)
                    Char.myCharz().setBodyScale(targetScale);
                if (Char.myPetz() != null)
                    Char.myPetz().setBodyScale(targetScale);
            }
            if (mapId != 197)
            {
                _oxyActive = false;
                if (BreathMax > 0f)
                    SetBreath(0f, 0f);
            }
            if (mapId != 167 && (mapId < 169 || mapId > 173))
                _towerActive = false;

            Cmd120ExtHandler.OnMapLoaded(mapId);
        }

        internal static void SetGuidanceTarget(int worldX, int worldY, string label)
        {
            ExplicitTargetActive = true;
            ExplicitTargetX = worldX;
            ExplicitTargetY = worldY;
            ExplicitTargetLabel = string.IsNullOrEmpty(label) ? "Mục tiêu" : label;
        }

        internal static void ClearGuidanceTarget()
        {
            ExplicitTargetActive = false;
        }

        internal static void SetBreath(float current, float max)
        {
            BreathMax = max;
            BreathCurrent = Mathf.Clamp(current, 0f, Math.Max(0f, max));
        }

        internal static void Paint(mGraphics g)
        {
            if (g == null || GameCanvas.currentScreen != GameScr.instance)
                return;
            PaintTowerHud(g);
            PaintUnderwaterBreath(g);
            PaintToastsAndBadge(g);
            PaintGuidanceArrow(g);
        }

        internal static void UpdateTouch()
        {
            if (GameCanvas.currentScreen != GameScr.instance || ChatTextField.gI().isShow || GameCanvas.menu.showMenu || !GameCanvas.isPointerClick)
                return;
            bool hasBadge = Cmd120ExtHandler.BpClaimableTotal > 0;
            bool clicked = false;
            if (hasBadge)
            {
                int bw = 54, bh = 16;
                int bx = GameCanvas.w - bw - 8, by = 68;
                if (GameCanvas.isPointerHoldIn(bx, by, bw, bh))
                    clicked = true;
            }
            if (!clicked && _hasActiveToast)
            {
                int tw = 176, th = 36;
                int tx = GameCanvas.w - tw - 8;
                int ty = hasBadge ? 88 : 68;
                if (GameCanvas.isPointerHoldIn(tx, ty, tw, th))
                    clicked = true;
            }
            if (clicked)
            {
                string url = DynamicLinkManager.CurrentLink.TrimEnd('/') + "/ho-chieu.php";
                Application.OpenURL(url);
                GameCanvas.isPointerJustDown = false;
                GameScr.gI().isPointerDowning = false;
                GameCanvas.clearAllPointerEvent();
            }
        }

        internal static void PaintWorldOverlay(mGraphics g)
        {
            if (g == null || GameCanvas.currentScreen != GameScr.instance)
                return;
            int mapId = TileMap.mapID;
            var redLvl = Mod.Graphics.GraphicsReducer.Level;
            bool minimalMode = GameCanvas.lowGraphic || redLvl >= Mod.Graphics.ReduceGraphicsLevel.Level3;
            if (minimalMode && mapId != 197)
                return;

            // PaintWorldOverlay is invoked after GameScr.paint translates g into world coords (-cmx, -cmy).
            // Reset translation to screen space while preserving caller state so overlays never drift off-screen.
            int savedTx = g.translateX;
            int savedTy = g.translateY;
            bool savedIsTranslate = g.isTranslate;
            g.translateX = 0;
            g.translateY = 0;
            g.isTranslate = false;

            try
            {
                // Map 197: Deep ocean translucent water + layered diagonal caustics + wave crest at world y = 392
                if (mapId == 197)
                {
                    int zoom = Math.Max(1, mGraphics.zoomLevel);
                    int sy = 392 - GameScr.cmy + (Mod.Graphics.RenderSmooth.CamPixelOffsetY / zoom);
                    if (sy < GameCanvas.h)
                    {
                        int top = Math.Max(0, sy);
                        int height = GameCanvas.h - top;
                        if (minimalMode)
                        {
                            // Zero-cost water boundary readability on low-end / UltraAFK devices
                            g.setColor(0x063B63, 0.24f);
                            g.fillRect(0, top, GameCanvas.w, height);
                            if (sy >= -2 && sy <= GameCanvas.h)
                            {
                                g.setColor(0x7DD3FC, 0.55f);
                                g.fillRect(0, sy, GameCanvas.w, 1);
                            }
                            return;
                        }
                        int midH = height / 2;
                        g.setColor(0x084B7A, 0.22f);
                        g.fillRect(0, top, GameCanvas.w, midH);
                        g.setColor(0x042B4A, 0.30f);
                        g.fillRect(0, top + midH, GameCanvas.w, height - midH);

                        // Soft layered diagonal caustic rays (zero-GC)
                        if (redLvl < Mod.Graphics.ReduceGraphicsLevel.Level2)
                        {
                            int t = GameCanvas.gameTick;
                            int shift = (t / 2) % 88;
                            int stepH = 20;
                            int maxRayH = Math.Min(height, 120);
                            for (int rx = -96 + shift; rx < GameCanvas.w + 96; rx += 88)
                            {
                                for (int band = 0; band * stepH < maxRayH; band++)
                                {
                                    int by = top + band * stepH;
                                    int bh = Math.Min(stepH, maxRayH - band * stepH);
                                    int slant = band * 5;
                                    float alpha = 0.08f - band * 0.011f;
                                    if (alpha <= 0.01f)
                                        break;
                                    g.setColor(0x5EEAD4, alpha);
                                    g.fillRect(rx + slant, by, 12 - band, bh);
                                    g.setColor(0xBAE6FD, alpha * 0.55f);
                                    g.fillRect(rx + slant + 22, by, 6, bh);
                                }
                            }
                        }

                        // Shimmering multi-tone water surface wave segments locked to world y = 392
                        if (sy >= -8 && sy <= GameCanvas.h)
                        {
                            int waveShift = (GameCanvas.gameTick * 2) % 24;
                            for (int wx = -24 + waveShift; wx < GameCanvas.w + 24; wx += 24)
                            {
                                int dy = ((wx + GameCanvas.gameTick) / 12) % 2 == 0 ? 0 : 1;
                                g.setColor(0x38BDF8, 0.36f);
                                g.fillRect(wx - 2, sy + dy + 2, 20, 2);
                                g.setColor(0x7DD3FC, 0.58f);
                                g.fillRect(wx, sy + dy, 16, 2);
                                g.setColor(0xE0F2FE, 0.72f);
                                g.fillRect(wx + 3, sy + dy - 1, 8, 1);
                            }
                        }
                    }
                    if (Char.myCharz() != null && Char.myCharz().cy > 392)
                    {
                        g.setColor(0x0C5F8C, 0.10f);
                        g.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
                    }
                    return;
                }

                if (redLvl >= Mod.Graphics.ReduceGraphicsLevel.Level2)
                    return;

                // Subtle atmosphere polish (<= 12% opacity) for the other 8 rebuilt maps
                if (mapId == 195) // Địa Ngục Dung Nham
                {
                    g.setColor(0xFF4500, 0.09f);
                    g.fillRect(0, GameCanvas.h - 90, GameCanvas.w, 90);
                    g.setColor(0xFDBA74, 0.45f);
                    int t = GameCanvas.gameTick;
                    for (int i = 0; i < 8; i++)
                    {
                        int ex = ((i * 73 + t / 2) % Math.Max(1, GameCanvas.w));
                        int ey = GameCanvas.h - ((t + i * 37) % 140);
                        g.fillRect(ex, ey, 2, 2);
                    }
                }
                else if (mapId == 193) // Lõi Hủy Diệt U6
                {
                    g.setColor(0x7C3AED, 0.06f);
                    g.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
                    int pulse = GameCanvas.gameTick % 240;
                    if (pulse < 8)
                    {
                        g.setColor(0xE879F9, 0.07f);
                        g.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
                    }
                }
                else if (mapId == 196) // Lâu Đài Ma Vương
                {
                    g.setColor(0x991B1B, 0.06f);
                    g.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
                    int t = GameCanvas.gameTick;
                    for (int i = 0; i < 6; i++)
                    {
                        int fx = (i * 97 + t / 3) % Math.Max(1, GameCanvas.w);
                        int fy = 40 + ((i * 53 + (int)(Mathf.Sin((t + i * 20) * 0.08f) * 18f)) % Math.Max(40, GameCanvas.h - 80));
                        g.setColor(i % 2 == 0 ? 0x4ADE80 : 0xC084FC, 0.50f);
                        g.fillRect(fx, fy, 2, 2);
                    }
                }
                else if (mapId == 200 || mapId == 167) // Cung Điện Tối Thượng / Sảnh Tháp Vô Tận
                {
                    g.setColor(mapId == 200 ? 0xFDE047 : 0x38BDF8, 0.06f);
                    int shift = (GameCanvas.gameTick / 4) % 120;
                    for (int rx = -120 + shift; rx < GameCanvas.w + 120; rx += 120)
                    {
                        g.fillRect(rx, 0, 22, GameCanvas.h / 2);
                        g.fillRect(rx + 14, GameCanvas.h / 3, 18, GameCanvas.h / 2);
                    }
                }
                else if (mapId >= 186 && mapId <= 188) // Bang Chiến 3 Hành Tinh
                {
                    int col = mapId == 186 ? 0xFACC15 : (mapId == 187 ? 0x34D399 : 0xF87171);
                    g.setColor(col, 0.05f);
                    g.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
                }
            }
            finally
            {
                g.translateX = savedTx;
                g.translateY = savedTy;
                g.isTranslate = savedIsTranslate;
            }
        }

        private static void PaintUnderwaterBreath(mGraphics g)
        {
            if (_oxyServerDriven && !_oxyActive)
                return;
            if (BreathMax <= 0f && !_oxyServerDriven)
                return;

            float ratio = _oxyServerDriven
                ? Mathf.Clamp01(_oxyPct / 100f)
                : Mathf.Clamp01(BreathCurrent / Math.Max(1f, BreathMax));
            int pct = (int)Math.Round(ratio * 100f);

            int buffRemainSec = 0;
            if (_oxyServerDriven && _oxyBuff1898 && _oxyBuffTtlSec > 0)
            {
                long elapsedSec = Math.Max(0L, (mSystem.currentTimeMillis() - _oxyBuffSyncAtMs) / 1000L);
                buffRemainSec = Math.Max(0, _oxyBuffTtlSec - (int)elapsedSec);
            }
            bool hasBuff = _oxyServerDriven && _oxyBuff1898 && buffRemainSec > 0;
            bool criticalLow = !hasBuff && ((_oxyServerDriven && _oxySuffocating) || pct <= 25);

            // Pulsing screen-edge warning vignette on low/zero oxygen (H9 4-stage spec)
            if (criticalLow)
            {
                bool blink = (GameCanvas.gameTick / 6) % 2 == 0;
                int vCol = pct == 0 ? 0xFF4052 : (blink ? 0xFF8036 : 0x38BDF8);
                float vAlpha = pct == 0 ? (blink ? 0.55f : 0.25f) : (blink ? 0.35f : 0.14f);
                g.setColor(vCol, vAlpha);
                g.fillRect(0, 0, GameCanvas.w, 4);
                g.fillRect(0, GameCanvas.h - 4, GameCanvas.w, 4);
                g.fillRect(0, 4, 4, GameCanvas.h - 8);
                g.fillRect(GameCanvas.w - 4, 4, 4, GameCanvas.h - 8);
            }

            int shakeX = (criticalLow && (GameCanvas.gameTick % 4 < 2)) ? 1 : 0;
            int barW = 152;
            int barH = 11;
            int bx = (GameCanvas.w - barW) / 2 + shakeX;
            bool twoRowSkills = GameScr.xS != null && GameScr.yS != null && GameScr.yS.Length > 5
                && GameScr.yS[GameScr.yS.Length - 1] < GameScr.ySkill;
            int by = GameCanvas.h - (twoRowSkills ? 96 : 68);

            int borderRgb = hasBuff ? 0x22C55E : (pct == 0 ? 0xFF4052 : (pct <= 25 ? 0xFF8036 : (pct <= 50 ? 0xFFD248 : 0x38D6FF)));

            g.setColor(0x0B1622, 0.84f);
            g.fillRect(bx - 2, by - 2, barW + 4, barH + 4);
            g.setColor(borderRgb, 0.95f);
            g.drawRect(bx - 2, by - 2, barW + 3, barH + 3);

            int fillRgb;
            if (hasBuff)
                fillRgb = 0x22C55E;
            else if (pct == 0)
                fillRgb = ((GameCanvas.gameTick / 4) % 2 == 0) ? 0xFF4052 : 0x991B1B;
            else if (pct <= 25)
                fillRgb = ((GameCanvas.gameTick / 5) % 2 == 0) ? 0xFF8036 : 0xEF4444;
            else if (pct <= 50)
                fillRgb = 0xFFD248;
            else
                fillRgb = 0x3EE094;

            int fillW = hasBuff ? barW : (int)(barW * ratio);
            if (fillW > 0)
            {
                g.setColor(fillRgb, 0.95f);
                g.fillRect(bx, by, fillW, barH);
            }

            string txt;
            if (hasBuff)
            {
                int mm = buffRemainSec / 60;
                int ss = buffRemainSec % 60;
                txt = "Miễn mất Oxy: " + mm + ":" + (ss < 10 ? "0" : "") + ss;
            }
            else if (pct == 0)
                txt = "NGUY KỊCH! Oxy: 0%";
            else if (pct <= 25)
                txt = "NGẠT NƯỚC! Oxy: " + pct + "%";
            else if (_oxyServerDriven && _oxySafePlatform)
                txt = "▲ Hồi Oxy: " + pct + "%";
            else if (pct <= 50)
                txt = "Sặc nước · Oxy: " + pct + "%";
            else
                txt = "Oxy: " + pct + "%";
            mFont.tahoma_7b_white.drawString(g, txt, bx + barW / 2, by - 11, mFont.CENTER);
        }

        private static void PaintTowerHud(mGraphics g)
        {
            if (!_towerActive)
                return;

            long elapsedSec = Math.Max(0L, (mSystem.currentTimeMillis() - _towerTimerSyncMs) / 1000L);
            int remainSec = (_towerFlags & 0x02) != 0 ? _towerTimerSec : Math.Max(0, _towerTimerSec - (int)elapsedSec);
            int mm = remainSec / 60;
            int ss = remainSec % 60;

            int pillW = 192;
            int pillH = (_towerBossHpPct >= 0) ? 30 : 22;
            int px = (GameCanvas.w - pillW) / 2;
            int py = 44;
            Char focus = Char.myCharz() != null ? Char.myCharz().charFocus : null;
            if (Mod.CharEffect.CharEffectMain.isEnabled && focus != null)
                py = (focus.charEffectTime != null && focus.charEffectTime.HasAnyEffect()) ? 98 : 64;

            bool isLowTime = remainSec <= 30;
            bool isBoss = (_towerFlags & 0x04) != 0 || _towerBossHpPct >= 0;

            g.setColor(0x0B1622, 0.82f);
            g.fillRect(px, py, pillW, pillH);
            g.setColor(isLowTime ? 0xEF4444 : (isBoss ? 0xF59E0B : 0x38BDF8), 0.92f);
            g.drawRect(px, py, pillW - 1, pillH - 1);

            string title = "Tháp T" + _towerFloor + " · " + mm + ":" + (ss < 10 ? "0" : "") + ss;
            if ((_towerFlags & 0x08) != 0)
                title += " ✓";
            else if (isBoss && _towerBossHpPct >= 0)
                title += " · Boss " + _towerBossHpPct + "%";

            mFont font = isLowTime ? mFont.tahoma_7b_yellow : mFont.tahoma_7b_white;
            font.drawString(g, title, px + pillW / 2, py + 4, mFont.CENTER);

            if (_towerBossHpPct >= 0)
            {
                int hpW = pillW - 16;
                int hpX = px + 8;
                int hpY = py + 20;
                g.setColor(0x2A1215, 0.95f);
                g.fillRect(hpX, hpY, hpW, 5);
                int fw = (int)(hpW * Mathf.Clamp01(_towerBossHpPct / 100f));
                if (fw > 0)
                {
                    g.setColor(0xEF4444, 0.95f);
                    g.fillRect(hpX, hpY, fw, 5);
                }
            }

            if (Cmd120ExtHandler.TowerModCount > 0)
            {
                int chipW = 30;
                int totalW = Cmd120ExtHandler.TowerModCount * (chipW + 3) - 3;
                int cx = px + (pillW - totalW) / 2;
                int cy = py + pillH + 2;
                for (int i = 0; i < Cmd120ExtHandler.TowerModCount; i++)
                {
                    g.setColor(0x1E293B, 0.85f);
                    g.fillRect(cx, cy, chipW, 11);
                    g.setColor(0x64748B, 0.8f);
                    g.drawRect(cx, cy, chipW - 1, 10);
                    mFont.tahoma_7_white.drawString(g, "M" + Cmd120ExtHandler.TowerModIds[i], cx + chipW / 2, cy, mFont.CENTER);
                    cx += chipW + 3;
                }
            }
        }

        private static void PaintToastsAndBadge(mGraphics g)
        {
            long now = mSystem.currentTimeMillis();

            // Claimable BP / Daily Quest badge (Top-Right)
            if (Cmd120ExtHandler.BpClaimableTotal > 0)
            {
                string badgeTxt = Cmd120ExtHandler.BpClaimableTotal > 99 ? "Quà: 99+" : ("Quà: " + Cmd120ExtHandler.BpClaimableTotal);
                int bw = 54;
                int bh = 16;
                int bx = GameCanvas.w - bw - 8;
                int by = 68;
                g.setColor(0x991B1B, 0.90f);
                g.fillRect(bx, by, bw, bh);
                g.setColor(0xF87171, 0.95f);
                g.drawRect(bx, by, bw - 1, bh - 1);
                mFont.tahoma_7b_white.drawString(g, badgeTxt, bx + bw / 2, by + 2, mFont.CENTER);
            }

            if (_hasActiveToast && now >= _activeToast.ExpireAtMs)
                _hasActiveToast = false;
            if (!_hasActiveToast && _toastQueue.Count > 0)
            {
                _activeToast = _toastQueue.Dequeue();
                _activeToast.ExpireAtMs = now + _activeToast.DurationMs;
                _hasActiveToast = true;
            }
            if (!_hasActiveToast)
                return;

            int tw = 176;
            int th = 36;
            int tx = GameCanvas.w - tw - 8;
            int ty = (Cmd120ExtHandler.BpClaimableTotal > 0) ? 88 : 68;

            g.setColor(0x0F172A, 0.88f);
            g.fillRect(tx, ty, tw, th);
            g.setColor(0xF59E0B, 0.95f);
            g.drawRect(tx, ty, tw - 1, th - 1);
            g.fillRect(tx, ty, 3, th);

            if (!string.IsNullOrEmpty(_activeToast.Title))
                mFont.tahoma_7b_yellow.drawString(g, _activeToast.Title, tx + 8, ty + 4, mFont.LEFT);
            if (!string.IsNullOrEmpty(_activeToast.Body))
                mFont.tahoma_7_white.drawString(g, _activeToast.Body, tx + 8, ty + 18, mFont.LEFT);
        }

        private static void PaintGuidanceArrow(mGraphics g)
        {
            bool show = ForceShowNearestWaypoint || ExplicitTargetActive || (XmapController.gI != null && XmapController.gI.IsActing);
            if (!show || Char.myCharz() == null)
                return;

            int tx, ty;
            string label;
            if (ExplicitTargetActive)
            {
                tx = ExplicitTargetX;
                ty = ExplicitTargetY;
                label = ExplicitTargetLabel;
            }
            else
            {
                Waypoint best = FindNearestWaypoint(Char.myCharz().cx, Char.myCharz().cy);
                if (best == null)
                    return;
                tx = (best.minX + best.maxX) / 2;
                ty = (best.minY + best.maxY) / 2;
                label = best.popup != null && best.popup.says != null && best.popup.says.Length > 0
                    ? best.popup.says[0]
                    : "Cổng dịch chuyển";
            }

            // Blink gently
            bool bright = (GameCanvas.gameTick / 10) % 2 == 0;
            int sx = tx - GameScr.cmx;
            int sy = ty - GameScr.cmy - 18;
            int margin = 28;
            int drawX = Math.Max(margin, Math.Min(GameCanvas.w - margin, sx));
            int drawY = Math.Max(margin + 18, Math.Min(GameCanvas.h - margin - 20, sy));
            int bob = (GameCanvas.gameTick / 4) % 4;
            drawY -= bob;

            int dx = tx - Char.myCharz().cx;
            int dy = ty - Char.myCharz().cy;
            int dist = (int)Math.Sqrt(dx * dx + dy * dy);

            int rgb = bright ? 0xFFD84A : 0x38D9FF;
            // Simple crisp downward chevron indicator (zero Texture2D alloc)
            g.setColor(0x0B1622, 0.72f);
            g.fillRect(drawX - 8, drawY - 12, 16, 12);
            g.setColor(rgb, 1f);
            g.fillRect(drawX - 6, drawY - 10, 12, 2);
            g.fillRect(drawX - 4, drawY - 8, 8, 2);
            g.fillRect(drawX - 2, drawY - 6, 4, 2);
            g.fillRect(drawX - 1, drawY - 4, 2, 2);

            string caption = label + " (" + (dist / 24) + "m)";
            mFont.tahoma_7b_yellow.drawString(g, caption, drawX, drawY - 24, mFont.CENTER);
        }

        private static Waypoint FindNearestWaypoint(int cx, int cy)
        {
            if (TileMap.vGo == null || TileMap.vGo.size() == 0)
                return null;
            Waypoint best = null;
            long bestDistSq = long.MaxValue;
            for (int i = 0; i < TileMap.vGo.size(); i++)
            {
                Waypoint wp = TileMap.vGo.elementAt(i) as Waypoint;
                if (wp == null)
                    continue;
                int wx = (wp.minX + wp.maxX) / 2;
                int wy = (wp.minY + wp.maxY) / 2;
                long dx = wx - cx;
                long dy = wy - cy;
                long d2 = dx * dx + dy * dy;
                if (d2 < bestDistSq)
                {
                    bestDistSq = d2;
                    best = wp;
                }
            }
            return best;
        }

        internal static bool TryHandleChatCommand(string text)
        {
            if (string.IsNullOrEmpty(text))
                return false;
            string trimmed = text.Trim();
            if (!trimmed.StartsWith("p2", StringComparison.OrdinalIgnoreCase))
                return false;

            string[] parts = trimmed.Split(new[] { ' ' }, StringSplitOptions.RemoveEmptyEntries);
            string cmd = parts[0].ToLowerInvariant();
            Char me = Char.myCharz();

            switch (cmd)
            {
                case "p2help":
                    GameScr.info1.addInfo("Test: p2scale 0.65 | p2aura 0..5 | p2shadow 0..3 | p2badge 0..5 | p2breath 0..100 | p2arrow | p2snow | p2reset", 0);
                    return true;

                case "p2scale":
                    if (parts.Length >= 2 && float.TryParse(parts[1], NumberStyles.Float, CultureInfo.InvariantCulture, out float sc))
                    {
                        ManualBodyScaleOverride = true;
                        if (me != null) me.setBodyScale(sc);
                        if (Char.myPetz() != null) Char.myPetz().setBodyScale(sc);
                        GameScr.info1.addInfo("P2 bodyScale = " + sc.ToString("0.00", CultureInfo.InvariantCulture), 0);
                    }
                    else
                        GameScr.info1.addInfo("Dùng: p2scale 0.65 (0.45..1.50)", 0);
                    return true;

                case "p2aura":
                    if (parts.Length >= 2 && int.TryParse(parts[1], out int auraTier))
                    {
                        Char.debugRadarAuraTierOverride = auraTier;
                        if (me != null && auraTier >= 0 && me.idAuraEff < 0)
                            me.idAuraEff = 0; // Ensure aura slot renders for preview if none equipped
                        GameScr.info1.addInfo("P2 Radar Aura tier = " + auraTier + " (-1 = tự động)", 0);
                    }
                    else
                        GameScr.info1.addInfo("Dùng: p2aura 0..5 hoặc -1", 0);
                    return true;

                case "p2shadow":
                    if (parts.Length >= 2 && int.TryParse(parts[1], out int st))
                    {
                        Char.debugAfterimageStyleOverride = st;
                        if (me != null && st >= 0)
                        {
                            for (int i = 0; i < 3; i++)
                                me.createShadow(me.cx - i * 18 * me.cdir, me.cy, 20 + i * 5, st);
                        }
                        GameScr.info1.addInfo("P2 Afterimage style = " + st + " (0=Sao đen,1=Whis,2=Halloween,3=Noel,-1=auto)", 0);
                    }
                    else
                        GameScr.info1.addInfo("Dùng: p2shadow 0..3 hoặc -1", 0);
                    return true;

                case "p2badge":
                    if (parts.Length >= 2 && int.TryParse(parts[1], out int bt))
                    {
                        Char.debugBadgeTierOverride = bt;
                        GameScr.info1.addInfo("P2 Badge ring tier = " + bt + " (-1 = tự động)", 0);
                    }
                    else
                        GameScr.info1.addInfo("Dùng: p2badge 0..5 hoặc -1", 0);
                    return true;

                case "p2breath":
                    if (parts.Length >= 2 && float.TryParse(parts[1], NumberStyles.Float, CultureInfo.InvariantCulture, out float br))
                    {
                        _oxyServerDriven = false;
                        if (br <= 0f)
                            SetBreath(0f, 0f);
                        else
                            SetBreath(br, 100f);
                        GameScr.info1.addInfo("P2 Oxy = " + br.ToString("0", CultureInfo.InvariantCulture) + "%", 0);
                    }
                    else
                        GameScr.info1.addInfo("Dùng: p2breath 0..100 (0 = ẩn)", 0);
                    return true;

                case "p2arrow":
                    ForceShowNearestWaypoint = !ForceShowNearestWaypoint;
                    GameScr.info1.addInfo("P2 Mũi tên chỉ đường: " + (ForceShowNearestWaypoint ? "BẬT" : "TẮT"), 0);
                    return true;

                case "p2snow":
                    bool removedSnow = RemoveSnowEffects();
                    if (!removedSnow)
                    {
                        BackgroudEffect.addEffect(BackgroudEffect.TYPE_SNOW);
                        GameScr.info1.addInfo("P2 Tuyết Noel: BẬT", 0);
                    }
                    else
                    {
                        GameScr.info1.addInfo("P2 Tuyết Noel: TẮT", 0);
                    }
                    return true;

                case "p2reset":
                    ManualBodyScaleOverride = false;
                    if (me != null) me.setBodyScale(1f);
                    if (Char.myPetz() != null) Char.myPetz().setBodyScale(1f);
                    Char.debugRadarAuraTierOverride = -1;
                    Char.debugAfterimageStyleOverride = -1;
                    Char.debugBadgeTierOverride = -1;
                    SetBreath(0f, 0f);
                    ForceShowNearestWaypoint = false;
                    RemoveSnowEffects();
                    ClearGuidanceTarget();
                    GameScr.info1.addInfo("Đã reset toàn bộ preview P2 về mặc định.", 0);
                    return true;

                default:
                    return false;
            }
        }

        private static bool RemoveSnowEffects()
        {
            if (BackgroudEffect.vBgEffect == null)
                return false;
            bool removed = false;
            for (int i = BackgroudEffect.vBgEffect.size() - 1; i >= 0; i--)
            {
                BackgroudEffect eff = BackgroudEffect.vBgEffect.elementAt(i) as BackgroudEffect;
                if (eff != null && eff.typeEff == BackgroudEffect.TYPE_SNOW)
                {
                    BackgroudEffect.vBgEffect.removeElementAt(i);
                    removed = true;
                }
            }
            return removed;
        }
    }
}
