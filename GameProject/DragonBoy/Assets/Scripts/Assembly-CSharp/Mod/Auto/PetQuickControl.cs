using Mod.ModHelper.Menu;

namespace Mod.Auto
{
    /// <summary>
    /// Quick Pet Status Control (0=Đi theo, 1=Bảo vệ, 2=Tấn công, 3=Về nhà, 4=Hợp thể).
    /// </summary>
    internal static class PetQuickControl
    {
        private static readonly string[] Labels = { "Đi theo", "Bảo vệ", "Tấn công", "Về nhà", "Hợp thể" };
        private static int lastStatus = 0;

        internal static void SetStatus(sbyte status)
        {
            Char me = Char.myCharz();
            if (me == null || !me.havePet)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Bạn chưa có đệ tử!", 0);
                return;
            }
            if (status == 4)
            {
                sbyte porataIdx = Utils.getIndexItemBagByPriority(1933, 1930, 1819, 921, 454);
                Utils.usePorata();
                if (porataIdx >= 0 && GameScr.info1 != null)
                    GameScr.info1.addInfo("Đệ tử: Hợp thể (Porata)", 0);
                return;
            }
            if (status < 0 || status > 3)
                return;
            lastStatus = status;
            Service.gI().petStatus(status);
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Đệ tử: " + Labels[status], 0);
        }

        internal static void CycleStatus()
        {
            int next = (lastStatus + 1) % 4;
            SetStatus((sbyte)next);
        }

        internal static void ShowMenu()
        {
            Char me = Char.myCharz();
            if (me == null || !me.havePet)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Bạn chưa có đệ tử!", 0);
                return;
            }
            new MenuBuilder()
                .addItem("Đi theo", new MenuAction(() => SetStatus(0)))
                .addItem("Bảo vệ", new MenuAction(() => SetStatus(1)))
                .addItem("Tấn công", new MenuAction(() => SetStatus(2)))
                .addItem("Về nhà", new MenuAction(() => SetStatus(3)))
                .addItem("Hợp thể\n(Porata)", new MenuAction(() => SetStatus(4)))
                .start();
        }
    }
}
