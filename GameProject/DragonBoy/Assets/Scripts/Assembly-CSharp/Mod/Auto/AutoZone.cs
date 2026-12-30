using System;
using Mod.ModMenu;

namespace Mod.Auto
{
    /// <summary>
    /// Auto Zone utilities: find quietest zone, scan zones for live Boss, and auto-avoid PK/strangers.
    /// </summary>
    internal static class AutoZone
    {
        private const long SCAN_INTERVAL_MS = 2200L;
        private const long AVOID_COOLDOWN_MS = 5000L;

        internal static bool IsScanningBoss { get; private set; }
        internal static int AvoidPlayerMode { get; set; } // 0=Off, 1=Avoid PK flag, 2=Avoid all strangers

        private static long lastScanMs;
        private static long lastAvoidMs;
        private static long lastZoneReqMs;
        private static int scanStartZone = -1;
        private static int scanSteps;
        private static bool pendingQuietHop;

        internal static void SetBossScanState(bool value)
        {
            IsScanningBoss = value;
            if (value)
            {
                scanStartZone = TileMap.zoneID;
                scanSteps = 0;
                lastScanMs = 0L;
                if (GameScr.gI() != null && GameScr.gI().zones == null)
                    Service.gI().openUIZone();
            }
            if (!ModMenuMain.IsLoadingData && GameScr.info1 != null)
                GameScr.info1.addInfo("Auto dò khu Boss: " + (IsScanningBoss ? "BẬT" : "TẮT"), 0);
        }

        internal static void ToggleBossScan() => SetBossScanState(!IsScanningBoss);

        internal static void FindQuietestZone()
        {
            if (GameScr.gI() == null || !Session_ME.gI().isConnected())
                return;
            if (GameScr.gI().zones == null || GameScr.gI().numPlayer == null || GameScr.gI().zones.Length == 0)
            {
                pendingQuietHop = true;
                lastZoneReqMs = mSystem.currentTimeMillis();
                Service.gI().openUIZone();
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Đang tải danh sách khu...", 0);
                return;
            }
            DoHopQuietest();
        }

        private static void DoHopQuietest()
        {
            var gs = GameScr.gI();
            int bestZone = -1;
            int bestCount = int.MaxValue;
            int len = Math.Min(gs.zones.Length, gs.numPlayer.Length);
            for (int i = 0; i < len; i++)
            {
                int z = gs.zones[i];
                if (z == TileMap.zoneID)
                    continue;
                int maxP = (gs.maxPlayer != null && i < gs.maxPlayer.Length && gs.maxPlayer[i] > 0) ? gs.maxPlayer[i] : 15;
                if (gs.numPlayer[i] >= maxP)
                    continue;
                if (gs.numPlayer[i] < bestCount)
                {
                    bestCount = gs.numPlayer[i];
                    bestZone = z;
                }
            }
            if (bestZone >= 0)
            {
                Service.gI().requestChangeZone(bestZone, -1);
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Chuyển tới Khu " + bestZone + " (" + bestCount + " người)", 0);
            }
            else if (GameScr.info1 != null)
            {
                GameScr.info1.addInfo("Không tìm thấy khu trống hơn!", 0);
            }
        }

        internal static void Update()
        {
            if (GameCanvas.currentScreen != GameScr.gI() || Char.isLoadingMap)
                return;
            if (!Session_ME.gI().isConnected())
                return;
            long now = mSystem.currentTimeMillis();

            if (pendingQuietHop)
            {
                if (GameScr.gI().zones != null && GameScr.gI().numPlayer != null && GameScr.gI().zones.Length > 0)
                {
                    pendingQuietHop = false;
                    DoHopQuietest();
                }
                else if (now - lastZoneReqMs > 4000L)
                {
                    pendingQuietHop = false;
                }
            }

            if (IsScanningBoss && now - lastScanMs >= SCAN_INTERVAL_MS)
            {
                lastScanMs = now;
                if (GameScr.vCharInMap != null)
                {
                    for (int i = 0; i < GameScr.vCharInMap.size(); i++)
                    {
                        Char c = (Char)GameScr.vCharInMap.elementAt(i);
                        if (c != null && !c.IsCharDead() && Boss.IsBossChar(c))
                        {
                            IsScanningBoss = false;
                            Char.myCharz().charFocus = c;
                            Char.myCharz().mobFocus = null;
                            if (GameScr.info1 != null)
                                GameScr.info1.addInfo("Đã thấy Boss " + c.cName + " tại Khu " + TileMap.zoneID + "!", 0);
                            return;
                        }
                    }
                }
                var gs = GameScr.gI();
                if (gs.zones == null || gs.zones.Length == 0)
                {
                    Service.gI().openUIZone();
                    return;
                }
                scanSteps++;
                if (scanSteps > gs.zones.Length)
                {
                    IsScanningBoss = false;
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo("Đã quét hết " + gs.zones.Length + " khu, chưa thấy Boss!", 0);
                    return;
                }
                int nextIdx = (TileMap.zoneID + 1) % gs.zones.Length;
                if (nextIdx == scanStartZone)
                {
                    IsScanningBoss = false;
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo("Đã quét 1 vòng khu, chưa thấy Boss!", 0);
                    return;
                }
                Service.gI().requestChangeZone(gs.zones[nextIdx], -1);
                return;
            }

            if (AvoidPlayerMode > 0 && now - lastAvoidMs >= AVOID_COOLDOWN_MS && !Utils.IsMyCharHome() && TileMap.mapID != 0 && TileMap.mapID != 7 && TileMap.mapID != 14)
            {
                Char me = Char.myCharz();
                if (me == null || me.IsCharDead() || GameScr.vCharInMap == null)
                    return;
                for (int i = 0; i < GameScr.vCharInMap.size(); i++)
                {
                    Char c = (Char)GameScr.vCharInMap.elementAt(i);
                    if (c == null || c.charID <= 0 || c.charID == me.charID || Boss.IsBossChar(c))
                        continue;
                    bool danger = (AvoidPlayerMode == 2) || (c.cFlag != 0 && c.cFlag != me.cFlag) || c.cTypePk == 5 || c.cTypePk == 3;
                    if (danger)
                    {
                        lastAvoidMs = now;
                        if (GameScr.info1 != null)
                            GameScr.info1.addInfo("Phát hiện " + c.cName + " — tự đổi khu vắng!", 0);
                        FindQuietestZone();
                        return;
                    }
                }
            }
        }
    }
}
