namespace Mod.Graphics
{
    /// <summary>
    /// Zero-GC helpers for numeric Skill Cooldown (seconds) &amp; Compact Head HP overlay.
    /// </summary>
    internal static class CombatOverlay
    {
        internal static bool ShowSkillCooldown { get; set; } = true;
        internal static bool ShowHeadHp { get; set; } = true;

        private static readonly string[] IntCache = new string[1000];
        private static readonly string[] DecCache = new string[100]; // 0.0 .. 9.9

        private const int HP_CACHE_SIZE = 8;
        private static readonly long[] hpCacheVals = new long[HP_CACHE_SIZE] { -1, -1, -1, -1, -1, -1, -1, -1 };
        private static readonly string[] hpCacheTexts = new string[HP_CACHE_SIZE];

        static CombatOverlay()
        {
            for (int i = 0; i < IntCache.Length; i++)
                IntCache[i] = i.ToString();
            for (int i = 0; i < DecCache.Length; i++)
                DecCache[i] = (i / 10) + "." + (i % 10);
        }

        internal static string FormatCooldown(long remainMs)
        {
            if (remainMs <= 0L)
                return "";
            if (remainMs < 10000L)
            {
                int tenths = (int)((remainMs + 50L) / 100L);
                if (tenths >= 100)
                    return IntCache[10];
                if (tenths < 1)
                    tenths = 1;
                return DecCache[tenths];
            }
            int secs = (int)((remainMs + 999L) / 1000L);
            if (secs >= IntCache.Length)
                secs = IntCache.Length - 1;
            return IntCache[secs];
        }

        internal static string FormatCompactHp(long hp)
        {
            int slot = (int)(((ulong)hp ^ ((ulong)hp >> 11)) & (HP_CACHE_SIZE - 1));
            if (hpCacheVals[slot] == hp && hpCacheTexts[slot] != null)
                return hpCacheTexts[slot];
            string text;
            if (hp >= 1_000_000_000L)
                text = (hp / 1_000_000_000d).ToString("0.#") + "B";
            else if (hp >= 1_000_000L)
                text = (hp / 1_000_000d).ToString("0.#") + "M";
            else if (hp >= 1_000L)
                text = (hp / 1_000d).ToString("0.#") + "K";
            else
                text = hp.ToString();
            hpCacheVals[slot] = hp;
            hpCacheTexts[slot] = text;
            return text;
        }
    }
}
