using Mod.ModMenu;

namespace Mod.Auto
{
    /// <summary>
    /// Auto Combine / Star Upgrade at Bà Hạt Mít (runs only while Panel.TYPE_COMBINE is open).
    /// </summary>
    internal static class AutoCombine
    {
        private const long CHECK_INTERVAL_MS = 900L;

        internal static bool IsEnabled { get; private set; }
        internal static int TargetStar { get; set; } = 0; // 0 = liên tục, 1..10 = dừng khi đạt N sao (option 107)

        private static long lastActionMs;

        internal static void SetState(bool value)
        {
            IsEnabled = value;
            lastActionMs = 0L;
            if (!ModMenuMain.IsLoadingData && GameScr.info1 != null)
                GameScr.info1.addInfo("Auto Đập Đồ / Ép Sao: " + (IsEnabled ? "BẬT" : "TẮT"), 0);
        }

        internal static void Toggle() => SetState(!IsEnabled);

        internal static void Stop(string msg = null)
        {
            if (!IsEnabled)
                return;
            IsEnabled = false;
            if (!string.IsNullOrEmpty(msg) && GameScr.info1 != null)
                GameScr.info1.addInfo(msg, 0);
        }

        internal static void Update()
        {
            if (!IsEnabled)
                return;
            if (GameCanvas.currentScreen != GameScr.gI() || !Session_ME.gI().isConnected())
            {
                Stop();
                return;
            }
            if (GameCanvas.panel == null || !GameCanvas.panel.isShow || GameCanvas.panel.type != Panel.TYPE_COMBINE)
                return;
            if (!GameCanvas.panel.isDoneCombine || InfoDlg.isShow)
                return;

            long now = mSystem.currentTimeMillis();
            if (now - lastActionMs < CHECK_INTERVAL_MS)
                return;
            lastActionMs = now;

            if (GameCanvas.panel.vItemCombine == null || GameCanvas.panel.vItemCombine.size() == 0)
            {
                Stop("Auto Đập Đồ: Chưa có vật phẩm trong ô nâng cấp!");
                return;
            }

            if (TargetStar > 0)
            {
                Item mainItem = (Item)GameCanvas.panel.vItemCombine.elementAt(0);
                if (mainItem != null && mainItem.itemOption != null)
                {
                    for (int i = 0; i < mainItem.itemOption.Length; i++)
                    {
                        ItemOption opt = mainItem.itemOption[i];
                        if (opt != null && opt.optionTemplate != null && opt.optionTemplate.id == 107 && opt.param >= TargetStar)
                        {
                            Stop("Auto Đập Đồ: Đã đạt " + opt.param + " sao!");
                            return;
                        }
                    }
                }
            }

            if (GameCanvas.menu != null && GameCanvas.menu.showMenu)
            {
                Npc focus = Char.myCharz() != null ? Char.myCharz().npcFocus : null;
                bool isBaHatMit = focus == null || focus.template == null || focus.template.npcTemplateId == 21;
                bool hasItems = GameCanvas.menu.menuItems != null && GameCanvas.menu.menuItems.size() > 0;
                if (isBaHatMit && hasItems)
                {
                    Service.gI().confirmMenu(21, 0);
                    GameCanvas.menu.showMenu = false;
                }
            }
            else
            {
                Service.gI().combine(1, GameCanvas.panel.vItemCombine);
            }
        }
    }
}
