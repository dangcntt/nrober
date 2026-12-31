using Mod.ModHelper.CommandMod.Hotkey;
using UnityEngine;

namespace Mod.Auto
{
    internal class AutoPean
    {
        internal static bool _isAutoRequest;
        internal static bool isAutoRequest 
        {
            get => _isAutoRequest;
            set
            {
                _isAutoRequest = value;
                if (value)
                    HandleSenzuBeans();
            }
        }

        internal static bool _isAutoDonate;
        internal static bool isAutoDonate 
        {
            get => _isAutoDonate;
            set
            {
                _isAutoDonate = value;
                if (value)
                    HandleSenzuBeans();
            }
        }

        internal static bool _isAutoHarvest;
        internal static bool isAutoHarvest
        {
            get => _isAutoHarvest;
            set
            {
                _isAutoHarvest = value;
                if (value)
                    HandleSenzuBeans();
            }
        }

        [HotkeyCommand('p')]
        internal static void ToggleAutoHarvest()
        {
            isAutoHarvest = !isAutoHarvest;
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Auto vặt đậu thần: " + (isAutoHarvest ? "BẬT" : "TẮT"), 0);
        }

        internal static bool isAutoEatPean { get; set; }
        internal static int autoEatHpPct { get; set; } = 30;
        internal static int autoEatMpPct { get; set; } = 20;
        internal static bool isAutoFeedPet { get; set; }

        private static long lastEatCheckMs;
        private static long lastHarvestReqMs;

        internal static void ToggleAutoEatPean()
        {
            isAutoEatPean = !isAutoEatPean;
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Auto ăn đậu theo % HP/KI: " + (isAutoEatPean ? "BẬT" : "TẮT"), 0);
        }

        internal static void Update()
        {
            long now = mSystem.currentTimeMillis();
            if (now - lastEatCheckMs >= 500L)
            {
                lastEatCheckMs = now;
                HandleAutoEat();
            }
            if (Time.timeScale <= 0f)
                return;
            int interval = Mathf.Max(1, Mathf.RoundToInt(60f * Time.timeScale));
            if (GameCanvas.gameTick % interval != 0)
                return;
            HandleSenzuBeans();
        }

        static void HandleAutoEat()
        {
            if (!isAutoEatPean && !isAutoFeedPet)
                return;
            GameScr gs = GameScr.gI();
            if (gs == null || GameCanvas.currentScreen != gs || Char.isLoadingMap)
                return;
            Char me = Char.myCharz();
            if (me == null || me.IsCharDead())
                return;

            bool needEat = false;
            if (isAutoEatPean)
            {
                if (me.cHPFull > 0 && (long)me.cHP * 100L <= (long)me.cHPFull * autoEatHpPct)
                    needEat = true;
                else if (me.cMPFull > 0 && (long)me.cMP * 100L <= (long)me.cMPFull * autoEatMpPct)
                    needEat = true;
            }
            if (!needEat && isAutoFeedPet && me.havePet && Char.myPetz() != null)
            {
                Char pet = Char.myPetz();
                if (pet.cStamina <= 10 || (pet.cHPFull > 0 && (long)pet.cHP * 100L <= (long)pet.cHPFull * 30L))
                    needEat = true;
            }
            if (needEat)
                gs.doUseHP();
        }

        static void HandleSenzuBeans()
        {
            if (isAutoRequest && ClanUtils.CanAskForPeans())
                ClanUtils.RequestPeans();
            if (isAutoDonate && ClanUtils.CanDonatePeans())
                ClanUtils.DonatePeans();
            if (isAutoHarvest)
                HarvestMagicTree();
        }

        internal static void HarvestMagicTree()
        {
            var magicTree = GameScr.gI() != null ? GameScr.gI().magicTree : null;
            if (magicTree == null || !Utils.IsMyCharHome() || magicTree.isUpdate || magicTree.isPeasEffect || magicTree.currPeas == 0)
                return;
            long now = mSystem.currentTimeMillis();
            if (now - lastHarvestReqMs < 2500L)
                return;
            lastHarvestReqMs = now;
            Service.gI().openMenu(4);
            Service.gI().confirmMenu(4, 0);
        }
    }
}
