using Mod.ModHelper.Menu;
using Mod.ModMenu;

namespace Mod.Auto
{
    /// <summary>
    /// Auto Use Buff Items matched to BE UseItem.java &amp; ItemTimeService.java.
    /// Prefers Tier 2 item if available in bag; skips when either Tier 1 or Tier 2 icon is active.
    /// </summary>
    internal static class AutoItemBuff
    {
        private struct BuffEntry
        {
            public readonly string Name;
            public readonly short ItemIdT1;
            public readonly short IconT1;
            public readonly short ItemIdT2;
            public readonly short IconT2;
            public BuffEntry(string name, short id1, short icon1, short id2, short icon2)
            {
                Name = name;
                ItemIdT1 = id1;
                IconT1 = icon1;
                ItemIdT2 = id2;
                IconT2 = icon2;
            }
        }

        private static readonly BuffEntry[] Buffs =
        {
            new BuffEntry("Cuồng nộ", 381, 2754, 1150, 10716),
            new BuffEntry("Bổ huyết", 382, 2755, 1152, 10714),
            new BuffEntry("Bổ khí", 383, 2756, 1151, 10715),
            new BuffEntry("Giáp xên", 384, 2757, 1153, 10712),
            new BuffEntry("Ẩn danh", 385, 2760, 1154, 10717),
            new BuffEntry("Máy dò", 379, 2758, -1, -1),
        };

        private const int DEFAULT_MASK = 0x0F; // Cuồng nộ, Bổ huyết, Bổ khí, Giáp xên
        private const long CHECK_INTERVAL_MS = 1500L;
        private const long RETRY_BACKOFF_MS = 6000L;

        internal static bool IsEnabled { get; private set; }
        private static int mask = DEFAULT_MASK;
        private static bool maskLoaded;
        private static long lastCheckMs;
        private static readonly long[] lastTryMs = new long[Buffs.Length];

        internal static void SetState(bool value)
        {
            IsEnabled = value;
            for (int i = 0; i < lastTryMs.Length; i++)
                lastTryMs[i] = 0L;
            if (!ModMenuMain.IsLoadingData && GameScr.info1 != null)
                GameScr.info1.addInfo("Auto dùng vật phẩm Buff: " + (IsEnabled ? "BẬT" : "TẮT"), 0);
        }

        internal static void Toggle() => SetState(!IsEnabled);

        internal static void ShowMenu()
        {
            EnsureMaskLoaded();
            MenuBuilder mb = new MenuBuilder()
                .addItem("Auto Buff:\n" + (IsEnabled ? "BẬT" : "TẮT"), new MenuAction(Toggle));

            for (int i = 0; i < Buffs.Length; i++)
            {
                int idx = i;
                bool on = (mask & (1 << idx)) != 0;
                mb.addItem((on ? "[BẬT] " : "[TẮT] ") + Buffs[idx].Name, new MenuAction(() =>
                {
                    mask ^= (1 << idx);
                    Rms.saveRMSInt("auto_item_buff_mask", mask);
                    bool nowOn = (mask & (1 << idx)) != 0;
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo("Auto Buff " + Buffs[idx].Name + ": " + (nowOn ? "BẬT" : "TẮT"), 0);
                }));
            }
            mb.start();
        }

        internal static void Update()
        {
            if (!IsEnabled || GameCanvas.currentScreen != GameScr.gI() || Char.isLoadingMap)
                return;
            if (!Session_ME.gI().isConnected())
                return;
            Char me = Char.myCharz();
            if (me == null || me.IsCharDead() || me.arrItemBag == null)
                return;

            long now = mSystem.currentTimeMillis();
            if (now - lastCheckMs < CHECK_INTERVAL_MS)
                return;
            lastCheckMs = now;

            EnsureMaskLoaded();

            for (int i = 0; i < Buffs.Length; i++)
            {
                if ((mask & (1 << i)) == 0)
                    continue;
                BuffEntry b = Buffs[i];
                if (ItemTime.isExistItem(b.IconT1) || (b.IconT2 > 0 && ItemTime.isExistItem(b.IconT2)))
                {
                    lastTryMs[i] = 0L;
                    continue;
                }
                if (lastTryMs[i] != 0L && now - lastTryMs[i] < RETRY_BACKOFF_MS)
                    continue;

                int bagIdx = -1;
                if (b.ItemIdT2 > 0)
                    bagIdx = FindBagIndex(me.arrItemBag, b.ItemIdT2);
                if (bagIdx < 0)
                    bagIdx = FindBagIndex(me.arrItemBag, b.ItemIdT1);

                if (bagIdx >= 0)
                {
                    lastTryMs[i] = now;
                    Service.gI().useItem(0, 1, (sbyte)bagIdx, -1);
                    return; // one item per tick
                }
            }
        }

        private static int FindBagIndex(Item[] bag, short templateId)
        {
            for (int i = 0; i < bag.Length; i++)
            {
                Item it = bag[i];
                if (it != null && it.template != null && it.template.id == templateId && it.quantity > 0)
                    return i;
            }
            return -1;
        }

        private static void EnsureMaskLoaded()
        {
            if (maskLoaded)
                return;
            maskLoaded = true;
            int saved = Rms.loadRMSInt("auto_item_buff_mask");
            if (saved >= 0)
                mask = saved;
        }
    }
}
