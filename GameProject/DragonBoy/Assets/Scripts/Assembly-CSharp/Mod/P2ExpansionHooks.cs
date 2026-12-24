using System;
using System.Globalization;
using Mod.Xmap;
using UnityEngine;

namespace Mod
{
    /// <summary>
    /// Hooks cho giai đoạn P2 (Vũ Trụ 6 & Ma Giới):
    /// - Mũi tên chỉ đường nhấp nháy tới Waypoint / mục tiêu.
    /// - Thanh hơi thở (Oxy) dưới biển.
    /// - Lệnh chat test nhanh trên local (p2scale, p2aura, p2shadow, p2badge, p2breath, p2arrow, p2reset, p2help).
    /// </summary>
    internal static class P2ExpansionHooks
    {
        internal static bool ForceShowNearestWaypoint;
        internal static bool ExplicitTargetActive;
        internal static int ExplicitTargetX;
        internal static int ExplicitTargetY;
        internal static string ExplicitTargetLabel = "Mục tiêu";

        internal static float BreathCurrent;
        internal static float BreathMax;
        internal static bool ManualBodyScaleOverride;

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
            if (mapId != 197 && BreathMax > 0f)
                SetBreath(0f, 0f);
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
            PaintUnderwaterBreath(g);
            PaintGuidanceArrow(g);
        }

        private static void PaintUnderwaterBreath(mGraphics g)
        {
            if (BreathMax <= 0f)
                return;
            float ratio = Mathf.Clamp01(BreathCurrent / BreathMax);
            int barW = 110;
            int barH = 10;
            int bx = (GameCanvas.w - barW) / 2;
            int by = 48;

            g.setColor(0x0B1622, 0.78f);
            g.fillRect(bx - 2, by - 2, barW + 4, barH + 4);
            g.setColor(0x335577, 0.9f);
            g.drawRect(bx - 2, by - 2, barW + 3, barH + 3);

            int fillRgb;
            if (ratio > 0.5f)
                fillRgb = 0x2CE6FF; // Cyan
            else if (ratio > 0.25f)
                fillRgb = 0xFFC845; // Amber
            else
                fillRgb = ((GameCanvas.gameTick / 6) % 2 == 0) ? 0xFF4252 : 0xFF8C42; // Pulsing red

            int fillW = (int)(barW * ratio);
            if (fillW > 0)
            {
                g.setColor(fillRgb, 0.95f);
                g.fillRect(bx, by, fillW, barH);
            }
            string txt = "Oxy: " + (int)Math.Round(ratio * 100f) + "%";
            mFont.tahoma_7b_white.drawString(g, txt, bx + barW / 2, by - 11, mFont.CENTER);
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
