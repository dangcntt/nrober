using System;
using UnityEngine;

namespace Mod.Graphics
{
    /// <summary>
    /// Fixed-timestep visual interpolation layer for 60-144 FPS smoothness.
    /// Bridges the 30 Hz classic game simulation (Fixed Timestep 0.0333s) to display refresh rate
    /// using purely visual screen-pixel offsets without altering simulation state or packets.
    /// </summary>
    internal static class RenderSmooth
    {
        internal static bool Enabled = true;
        internal static int CamPixelOffsetX { get; private set; }
        internal static int CamPixelOffsetY { get; private set; }
        internal static float Alpha { get; private set; } = 1f;

        private static int prevCmx;
        private static int prevCmy;
        private static int prevMapId = int.MinValue;

        internal static void CapturePreTick()
        {
            if (GameCanvas.currentScreen != GameScr.gI() || Char.isLoadingMap)
            {
                prevMapId = int.MinValue;
                return;
            }
            prevCmx = GameScr.cmx;
            prevCmy = GameScr.cmy;
            prevMapId = TileMap.mapID;

            Char me = Char.myCharz();
            if (me != null)
            {
                me.prevRenderX = me.cx;
                me.prevRenderY = me.cy;
                me.hasPrevRender = true;
            }

            if (GameScr.vCharInMap != null)
            {
                int count = GameScr.vCharInMap.size();
                for (int i = 0; i < count; i++)
                {
                    Char c = GameScr.vCharInMap.elementAt(i) as Char;
                    if (c != null)
                    {
                        c.prevRenderX = c.cx;
                        c.prevRenderY = c.cy;
                        c.hasPrevRender = true;
                    }
                }
            }

            if (GameScr.vMob != null)
            {
                int count = GameScr.vMob.size();
                for (int i = 0; i < count; i++)
                {
                    Mob m = GameScr.vMob.elementAt(i) as Mob;
                    if (m != null)
                    {
                        m.prevRenderX = m.x;
                        m.prevRenderY = m.y;
                        m.hasPrevRender = true;
                    }
                }
            }
        }

        internal static void SnapCamera()
        {
            prevCmx = GameScr.cmx;
            prevCmy = GameScr.cmy;
            prevMapId = TileMap.mapID;
            CamPixelOffsetX = 0;
            CamPixelOffsetY = 0;
        }

        internal static void Reset()
        {
            prevMapId = int.MinValue;
            prevCmx = 0;
            prevCmy = 0;
            CamPixelOffsetX = 0;
            CamPixelOffsetY = 0;
            Alpha = 1f;
        }

        internal static void BeginFrame()
        {
            GameScr gs = GameScr.gI();
            if (!Enabled || prevMapId != TileMap.mapID || (gs != null && gs.isChangingCameraMode) || Char.isLoadingMap || Time.timeScale <= 0.01f)
            {
                Alpha = 1f;
                CamPixelOffsetX = 0;
                CamPixelOffsetY = 0;
                return;
            }

            float fdt = Time.fixedDeltaTime > 0.0001f ? Time.fixedDeltaTime : 0.0333333f;
            Alpha = Mathf.Clamp01((Time.time - Time.fixedTime) / fdt);

            int dx = GameScr.cmx - prevCmx;
            int dy = GameScr.cmy - prevCmy;
            if (Math.Abs(dx) <= 96 && Math.Abs(dy) <= 96)
            {
                float inv = 1f - Alpha;
                CamPixelOffsetX = Mathf.RoundToInt(dx * inv * mGraphics.zoomLevel);
                CamPixelOffsetY = Mathf.RoundToInt(dy * inv * mGraphics.zoomLevel);
            }
            else
            {
                CamPixelOffsetX = 0;
                CamPixelOffsetY = 0;
            }
        }

        internal static void GetEntityOffset(bool hasPrev, int prevX, int curX, int prevY, int curY, out int ox, out int oy)
        {
            if (!Enabled || !hasPrev || Alpha >= 0.999f)
            {
                ox = 0;
                oy = 0;
                return;
            }
            int dx = curX - prevX;
            int dy = curY - prevY;
            if ((dx == 0 && dy == 0) || Math.Abs(dx) > 48 || Math.Abs(dy) > 48)
            {
                ox = 0;
                oy = 0;
                return;
            }
            float inv = 1f - Alpha;
            ox = Mathf.RoundToInt(-dx * inv * mGraphics.zoomLevel);
            oy = Mathf.RoundToInt(-dy * inv * mGraphics.zoomLevel);
        }
    }
}
