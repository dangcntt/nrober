using Mod.ModHelper.CommandMod.Hotkey;
using Mod.ModMenu;

namespace Mod.Auto
{
    /// <summary>
    /// Auto Revive by Gem (sbyte -16 / wakeUpFromDead):
    /// Matches BE Controller.java:812 &amp; PlayerService.java:304-341:
    /// - Map 51 (DHVT) is blocked by server; home maps (21/22/23) are skipped locally.
    /// - Black Ball War maps (85..91) cost 50,000 gold; all other maps cost 1 gem (luong).
    /// - Yields to AutoGoback if out of currency or after consecutive ignored requests.
    /// </summary>
    internal static class AutoRevive
    {
        private const long CHECK_INTERVAL_MS = 250L;
        private const long DEATH_GRACE_MS = 800L;
        private const long REVIVE_COOLDOWN_MS = 1800L;
        private const long BACKOFF_COOLDOWN_MS = 10000L;
        private const int MAX_CONSECUTIVE_FAILS = 3;
        private const int COST_GEM = 1;
        private const long COST_GOLD_NRSD = 50000L;

        internal static bool IsEnabled { get; private set; }

        private static long lastCheckMs;
        private static long diedAtMs;
        private static long lastReviveReqMs;
        private static int consecutiveFails;
        private static bool notifiedInsufficientCurrency;
        private static int lastMapId = int.MinValue;

        internal static void SetState(bool value)
        {
            IsEnabled = value;
            diedAtMs = 0L;
            consecutiveFails = 0;
            notifiedInsufficientCurrency = false;
            if (!ModMenuMain.IsLoadingData && GameScr.info1 != null)
                GameScr.info1.addInfo("Tự hồi sinh bằng ngọc: " + (IsEnabled ? "BẬT" : "TẮT"), 0);
        }

        [HotkeyCommand('e')]
        internal static void Toggle() => SetState(!IsEnabled);

        internal static bool IsMapBlocked() => TileMap.mapID == 51 || Utils.IsMyCharHome();

        internal static bool IsBlackBallWarMap() => TileMap.mapID >= 85 && TileMap.mapID <= 91;

        private static bool HasEnoughCurrency(Char me)
        {
            if (me == null)
                return false;
            return IsBlackBallWarMap() ? me.xu >= COST_GOLD_NRSD : me.luong >= COST_GEM;
        }

        private static bool CanAttemptRevive(Char me) => me != null && !IsMapBlocked() && HasEnoughCurrency(me);

        internal static bool ShouldSuppressGoback() =>
            IsEnabled && CanAttemptRevive(Char.myCharz()) && consecutiveFails < MAX_CONSECUTIVE_FAILS;

        internal static void Update()
        {
            if (!IsEnabled)
                return;
            if (!Session_ME.gI().isConnected())
            {
                diedAtMs = 0L;
                consecutiveFails = 0;
                return;
            }
            if (GameCanvas.currentScreen != GameScr.gI() || Char.isLoadingMap)
                return;
            Char me = Char.myCharz();
            if (me == null)
                return;

            long now = mSystem.currentTimeMillis();
            if (now - lastCheckMs < CHECK_INTERVAL_MS)
                return;
            lastCheckMs = now;

            if (TileMap.mapID != lastMapId)
            {
                lastMapId = TileMap.mapID;
                diedAtMs = 0L;
                consecutiveFails = 0;
                notifiedInsufficientCurrency = false;
            }

            if (!me.IsCharDead())
            {
                diedAtMs = 0L;
                consecutiveFails = 0;
                if (HasEnoughCurrency(me))
                    notifiedInsufficientCurrency = false;
                return;
            }

            if (IsMapBlocked())
                return;

            if (!HasEnoughCurrency(me))
            {
                if (!notifiedInsufficientCurrency && GameScr.info1 != null)
                {
                    GameScr.info1.addInfo(
                        IsBlackBallWarMap()
                            ? "Auto Hồi Sinh: Không đủ 50.000 vàng (NRSD)!"
                            : "Auto Hồi Sinh: Hết ngọc (cần >= 1 ngọc)!",
                        0);
                    notifiedInsufficientCurrency = true;
                }
                return;
            }

            if (diedAtMs == 0L)
            {
                diedAtMs = now;
                return;
            }
            if (now - diedAtMs < DEATH_GRACE_MS)
                return;

            long cooldown = consecutiveFails >= MAX_CONSECUTIVE_FAILS ? BACKOFF_COOLDOWN_MS : REVIVE_COOLDOWN_MS;
            if (now - lastReviveReqMs < cooldown)
                return;

            Service.gI().wakeUpFromDead();
            lastReviveReqMs = now;
            consecutiveFails++;
        }
    }
}
