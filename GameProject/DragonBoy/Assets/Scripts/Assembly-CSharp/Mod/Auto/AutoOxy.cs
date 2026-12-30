using Mod.ModMenu;

namespace Mod.Auto
{
    /// <summary>
    /// Auto use Bình Oxy (#1898 Ma Giới or #1993) on Map 197 (Vực Băng Ma Giới) when Oxy <= 25%.
    /// </summary>
    internal static class AutoOxy
    {
        private const short ITEM_BINH_OXY_MA_GIOI = 1898;
        private const short ITEM_BINH_OXY_LEGACY = 1993;
        private const int MAP_VUC_BANG = 197;
        private const int OXY_THRESHOLD_PCT = 25;
        private const long CHECK_INTERVAL_MS = 1000L;
        private const long USE_COOLDOWN_MS = 5000L;

        internal static bool IsEnabled { get; private set; } = true;

        private static long lastCheckMs;
        private static long lastUseMs;
        private static bool warnedOutOfOxy;

        internal static void SetState(bool value)
        {
            IsEnabled = value;
            warnedOutOfOxy = false;
            if (!ModMenuMain.IsLoadingData && GameScr.info1 != null)
                GameScr.info1.addInfo("Auto Bình Oxy (Map 197): " + (IsEnabled ? "BẬT" : "TẮT"), 0);
        }

        internal static void Toggle() => SetState(!IsEnabled);

        internal static void Update()
        {
            if (!IsEnabled || TileMap.mapID != MAP_VUC_BANG)
            {
                warnedOutOfOxy = false;
                return;
            }
            if (!P2ExpansionHooks.IsOxyActive || P2ExpansionHooks.HasOxyBuff)
            {
                warnedOutOfOxy = false;
                return;
            }
            if (P2ExpansionHooks.CurrentOxyPct > OXY_THRESHOLD_PCT)
            {
                warnedOutOfOxy = false;
                return;
            }

            long now = mSystem.currentTimeMillis();
            if (now - lastCheckMs < CHECK_INTERVAL_MS || now - lastUseMs < USE_COOLDOWN_MS)
                return;
            lastCheckMs = now;

            Char me = Char.myCharz();
            if (me == null || me.IsCharDead() || me.arrItemBag == null)
                return;

            for (int i = 0; i < me.arrItemBag.Length; i++)
            {
                Item it = me.arrItemBag[i];
                if (it != null && it.template != null
                    && (it.template.id == ITEM_BINH_OXY_MA_GIOI || it.template.id == ITEM_BINH_OXY_LEGACY)
                    && it.quantity > 0)
                {
                    Service.gI().useItem(0, 1, (sbyte)i, -1);
                    lastUseMs = now;
                    warnedOutOfOxy = false;
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo("Auto Oxy: Đã dùng Bình Oxy (#" + it.template.id + ")!", 0);
                    return;
                }
            }

            if (!warnedOutOfOxy && GameScr.info1 != null)
            {
                warnedOutOfOxy = true;
                GameScr.info1.addInfo("Auto Oxy: Hết Bình Oxy (#1898/#1993) trong hành trang!", 0);
            }
        }
    }
}
