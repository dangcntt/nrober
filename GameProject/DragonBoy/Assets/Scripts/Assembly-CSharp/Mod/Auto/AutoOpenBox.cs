using System.Collections.Generic;
using Mod.ModHelper.Menu;

namespace Mod.Auto
{
    /// <summary>
    /// Auto Open Box / Capsule / Chest continuously until exhausted or inventory is full.
    /// </summary>
    internal static class AutoOpenBox
    {
        private const long OPEN_INTERVAL_MS = 450L;

        internal static bool IsRunning { get; private set; }
        internal static short TargetTemplateId { get; private set; } = -1;

        private static long lastOpenMs;
        private static string targetName = "";

        internal static void Stop(string msg = null)
        {
            if (!IsRunning)
                return;
            IsRunning = false;
            TargetTemplateId = -1;
            if (!string.IsNullOrEmpty(msg) && GameScr.info1 != null)
                GameScr.info1.addInfo(msg, 0);
        }

        internal static void ShowMenu()
        {
            Char me = Char.myCharz();
            if (me == null || me.arrItemBag == null)
                return;

            MenuBuilder mb = new MenuBuilder();
            if (IsRunning)
                mb.addItem("Dừng mở\n" + targetName, new MenuAction(() => Stop("Auto Mở Hộp: Đã dừng!")));

            Dictionary<short, int> counts = new Dictionary<short, int>();
            Dictionary<short, string> names = new Dictionary<short, string>();
            for (int i = 0; i < me.arrItemBag.Length; i++)
            {
                Item it = me.arrItemBag[i];
                if (it == null || it.template == null || it.quantity <= 0)
                    continue;
                short id = it.template.id;
                if (counts.ContainsKey(id))
                    counts[id] += it.quantity;
                else
                {
                    counts[id] = it.quantity;
                    names[id] = it.template.name;
                }
            }

            if (counts.Count == 0)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Hành trang trống!", 0);
                return;
            }

            foreach (var kv in counts)
            {
                short id = kv.Key;
                string nm = names[id];
                int qty = kv.Value;
                mb.addItem(nm + "\n(x" + qty + ")", new MenuAction(() =>
                {
                    TargetTemplateId = id;
                    targetName = nm;
                    IsRunning = true;
                    lastOpenMs = 0L;
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo("Auto Mở Hộp: " + nm + " (x" + qty + ")", 0);
                }));
            }
            mb.start();
        }

        internal static void Update()
        {
            if (!IsRunning || TargetTemplateId < 0)
                return;
            if (GameCanvas.currentScreen != GameScr.gI() || !Session_ME.gI().isConnected())
            {
                Stop();
                return;
            }
            if (Char.isLoadingMap)
                return;
            Char me = Char.myCharz();
            if (me == null || me.IsCharDead() || me.arrItemBag == null)
                return;

            long now = mSystem.currentTimeMillis();
            if (now - lastOpenMs < OPEN_INTERVAL_MS)
                return;
            lastOpenMs = now;

            int freeSlots = 0;
            int foundIdx = -1;
            for (int i = 0; i < me.arrItemBag.Length; i++)
            {
                Item it = me.arrItemBag[i];
                if (it == null)
                    freeSlots++;
                else if (foundIdx < 0 && it.template != null && it.template.id == TargetTemplateId && it.quantity > 0)
                    foundIdx = i;
            }

            if (foundIdx < 0)
            {
                Stop("Auto Mở Hộp: Đã mở hết " + targetName + "!");
                return;
            }
            if (freeSlots <= 0)
            {
                Stop("Auto Mở Hộp: Hành trang đã đầy!");
                return;
            }
            Service.gI().useItem(0, 1, (sbyte)foundIdx, -1);
        }
    }
}
