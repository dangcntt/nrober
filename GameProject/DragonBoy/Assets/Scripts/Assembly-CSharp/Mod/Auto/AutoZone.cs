using System;
using Mod.ModMenu;

namespace Mod.Auto
{
    /// <summary>
    /// Auto Zone utilities: find quietest zone, scan zones for live Boss, and auto-avoid PK/strangers.
    /// Synced with BE ChangeMapService cooldown (20s normal / 10s with TDLT #521 icon 4387).
    /// </summary>
    internal static class AutoZone
    {
        private const short ID_ICON_TDLT = 4387;
        private const long COOLDOWN_NORMAL_MS = 20500L;
        private const long COOLDOWN_TDLT_MS = 10500L;

        internal static bool IsScanningBoss { get; private set; }
        internal static int AvoidPlayerMode { get; set; } // 0=Off, 1=Avoid PK flag, 2=Avoid all strangers

        private static long lastScanMs;
        private static long lastAvoidMs;
        private static long nextAllowedZoneChangeMs;
        private static long lastCooldownToastMs;
        private static long lastZoneReqMs;
        private static int scanStartZone = -1;
        private static int scanSteps;
        private static int lastMapId = int.MinValue;
        private static bool pendingQuietHop;

        internal static bool HasTdltActive() => ItemTime.isExistItem(ID_ICON_TDLT) || GameScr.isAutoPlay;

        internal static long GetZoneCooldownMs() => HasTdltActive() ? COOLDOWN_TDLT_MS : COOLDOWN_NORMAL_MS;

        internal static int GetRemainingCooldownSeconds()
        {
            if (DynamicLinkManager.IsAdmin)
                return 0;
            long rem = nextAllowedZoneChangeMs - mSystem.currentTimeMillis();
            return rem > 0L ? Math.Max(1, (int)((rem + 999L) / 1000L)) : 0;
        }

        internal static bool TryGateManualOrAutoZoneChange(int zoneId)
        {
            if (zoneId < 0)
                return true;
            long now = mSystem.currentTimeMillis();
            if (zoneId == TileMap.zoneID)
            {
                InfoDlg.hide();
                if (now - lastCooldownToastMs >= 1000L)
                {
                    lastCooldownToastMs = now;
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo(mResources.ZONE_HERE, 0);
                }
                return false;
            }
            if (!DynamicLinkManager.IsAdmin)
            {
                if (now < nextAllowedZoneChangeMs)
                {
                    InfoDlg.hide();
                    if (now - lastCooldownToastMs >= 900L)
                    {
                        lastCooldownToastMs = now;
                        int waitSec = Math.Max(1, (int)((nextAllowedZoneChangeMs - now + 999L) / 1000L));
                        string suffix = HasTdltActive() ? " (TĐLT: 10s)" : " (20s)";
                        if (GameScr.info1 != null)
                            GameScr.info1.addInfo("Chưa thể đổi khu! Chờ thêm " + waitSec + "s" + suffix, 0);
                    }
                    return false;
                }
                MarkZoneChangeCooldown(now);
            }
            return true;
        }

        private static void MarkZoneChangeCooldown(long now)
        {
            lastScanMs = now;
            lastAvoidMs = now;
            nextAllowedZoneChangeMs = now + GetZoneCooldownMs();
        }

        internal static bool OnServerZoneCooldownMessage(string text)
        {
            if (string.IsNullOrEmpty(text)
                || text.IndexOf("Chưa thể chuyển khu vực lúc này", StringComparison.OrdinalIgnoreCase) < 0)
            {
                return false;
            }
            int secs = 0;
            int idx = -1;
            for (int i = 0; i < text.Length; i++)
            {
                if (text[i] >= '0' && text[i] <= '9')
                {
                    idx = i;
                    break;
                }
            }
            if (idx >= 0)
            {
                int val = 0;
                for (int i = idx; i < text.Length && text[i] >= '0' && text[i] <= '9'; i++)
                {
                    val = val * 10 + (text[i] - '0');
                    if (val > 60) break;
                }
                if (val >= 1 && val <= 60)
                    secs = val;
            }
            long backoffMs = secs > 0 ? (secs + 1L) * 1000L : GetZoneCooldownMs();
            long now = mSystem.currentTimeMillis();
            lastScanMs = now;
            lastAvoidMs = now;
            nextAllowedZoneChangeMs = Math.Max(nextAllowedZoneChangeMs, now + backoffMs);
            return IsScanningBoss || AvoidPlayerMode > 0;
        }

        internal static void SetBossScanState(bool value)
        {
            IsScanningBoss = value;
            if (value)
            {
                lastMapId = TileMap.mapID;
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
                long now = mSystem.currentTimeMillis();
                if (!pendingQuietHop || now - lastZoneReqMs >= 1500L)
                {
                    pendingQuietHop = true;
                    lastZoneReqMs = now;
                    Service.gI().openUIZone();
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo("Đang tải danh sách khu...", 0);
                }
                return;
            }
            DoHopQuietest();
        }

        private static void DoHopQuietest()
        {
            long now = mSystem.currentTimeMillis();
            if (!DynamicLinkManager.IsAdmin && now < nextAllowedZoneChangeMs)
            {
                int waitSec = Math.Max(1, (int)((nextAllowedZoneChangeMs - now + 999L) / 1000L));
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Chờ thêm " + waitSec + "s để đổi khu...", 0);
                return;
            }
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

        private static int FindZoneIndex(int[] zones, int zoneId)
        {
            if (zones == null)
                return -1;
            for (int i = 0; i < zones.Length; i++)
            {
                if (zones[i] == zoneId)
                    return i;
            }
            return -1;
        }

        internal static void Update()
        {
            if (GameCanvas.currentScreen != GameScr.gI() || !Session_ME.gI().isConnected())
            {
                IsScanningBoss = false;
                pendingQuietHop = false;
                return;
            }
            if (Char.isLoadingMap)
                return;
            if (TileMap.mapID != lastMapId)
            {
                lastMapId = TileMap.mapID;
                pendingQuietHop = false;
                IsScanningBoss = false;
                scanSteps = 0;
            }
            long now = mSystem.currentTimeMillis();
            long cooldownMs = GetZoneCooldownMs();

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

            if (IsScanningBoss)
            {
                // Always check current zone immediately for a live Boss before waiting on hop cooldown
                Char meScan = Char.myCharz();
                if (meScan != null && GameScr.vCharInMap != null)
                {
                    for (int i = 0; i < GameScr.vCharInMap.size(); i++)
                    {
                        Char c = (Char)GameScr.vCharInMap.elementAt(i);
                        if (c != null && !c.IsCharDead() && Boss.IsBossChar(c))
                        {
                            IsScanningBoss = false;
                            meScan.charFocus = c;
                            meScan.mobFocus = null;
                            if (GameScr.info1 != null)
                                GameScr.info1.addInfo("Đã thấy Boss " + c.cName + " tại Khu " + TileMap.zoneID + "!", 0);
                            return;
                        }
                    }
                }
                if (now >= nextAllowedZoneChangeMs && now - lastScanMs >= cooldownMs)
                {
                    var gs = GameScr.gI();
                    if (gs == null || gs.zones == null || gs.zones.Length == 0)
                    {
                        lastScanMs = now;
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
                    int curIdx = FindZoneIndex(gs.zones, TileMap.zoneID);
                    int nextIdx = curIdx >= 0 ? (curIdx + 1) % gs.zones.Length : 0;
                    int nextZoneId = gs.zones[nextIdx];
                    if (nextZoneId == scanStartZone)
                    {
                        IsScanningBoss = false;
                        if (GameScr.info1 != null)
                            GameScr.info1.addInfo("Đã quét 1 vòng khu, chưa thấy Boss!", 0);
                        return;
                    }
                    Service.gI().requestChangeZone(nextZoneId, -1);
                    return;
                }
            }

            if (AvoidPlayerMode > 0 && now >= nextAllowedZoneChangeMs && now - lastAvoidMs >= cooldownMs && !Utils.IsMyCharHome() && TileMap.mapID != 0 && TileMap.mapID != 7 && TileMap.mapID != 14)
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
