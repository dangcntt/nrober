using System;
using Mod.ModHelper;
using Mod.ModHelper.CommandMod.Chat;
using Mod.ModHelper.CommandMod.Hotkey;
using Mod.PickMob;
using Mod.R;

namespace Mod.Auto
{
    internal class AutoSendAttack : ThreadActionUpdate<AutoSendAttack>
    {
        private static readonly MyVector reusableMobVec = new MyVector();
        private static readonly MyVector reusableCharVec = new MyVector();

        internal override int Interval => 100;

        protected override void update()
        {
            var myChar = Char.myCharz();
            if (myChar == null || Char.isLoadingMap || Char.ischangingMap || myChar.IsCharDead())
                return;
            // Never interfere with charge skills, move-lock states, or monkey transform wait
            if (myChar.isFlyAndCharge || myChar.isStandAndCharge || myChar.isUseSkillAfterCharge
                || myChar.isLockMove || myChar.isWaitMonkey)
                return;
            // Hold auto-attack during BossComboMacro or inside final KS window (or when Boss is shielded)
#if ENABLE_BOSS_COMBO || !PROD_BUILD
            if (BossComboMacro.IsEngagingBoss || AutoKsBoss.ShouldHoldAutoAttack(myChar.charFocus))
#else
            if (AutoKsBoss.ShouldHoldAutoAttack(myChar.charFocus))
#endif
                return;

            var myskill = myChar.myskill;
            if (myskill == null || myskill.template == null)
                return;
            // Never auto-fire QCKK (10), Makankosappo (11), or Tự Sát (14) — they require charge/multi-packet flow
            if (myskill.template.id == 10 || myskill.template.id == 11 || myskill.template.id == 14)
                return;
            if (myskill.template.manaUseType == 1)
            {
                if ((long)myChar.cMP < (long)myChar.cMPFull * myskill.manaUse / 100L)
                    return;
            }
            else if (myskill.template.manaUseType != 2 && myChar.cMP < myskill.manaUse)
            {
                return;
            }

            reusableMobVec.removeAllElements();
            reusableCharVec.removeAllElements();
            if (myChar.mobFocus != null && myChar.mobFocus.hp > 0 && myChar.mobFocus.status != 0 && myChar.mobFocus.status != 1)
                reusableMobVec.addElement(myChar.mobFocus);
            else if (myChar.charFocus != null && !myChar.charFocus.isDie && myChar.charFocus.cHP > 0)
                reusableCharVec.addElement(myChar.charFocus);

            if (reusableMobVec.size() > 0 || reusableCharVec.size() > 0)
            {
                long currentTimeMillis = mSystem.currentTimeMillis();
                if (currentTimeMillis - myskill.lastTimeUseThisSkill > myskill.coolDown)
                {
                    Service.gI().sendPlayerAttack(reusableMobVec, reusableCharVec, -1); // type = -1 -> auto
                    myskill.lastTimeUseThisSkill = currentTimeMillis;
                }
            }
        }

        [ChatCommand("ak"), HotkeyCommand('a')]
        internal static void toggleAutoAttack()
        {
            if (!gI.IsActing && Pk9rPickMob.IsTanSat)
                Pk9rPickMob.SetSlaughter(false);
            gI.toggle();
            if (GameScr.info1 != null)
                GameScr.info1.addInfo(Strings.autoAttack + ": " + (gI.IsActing ? mResources.ON : mResources.OFF) + '!', 0);
        }
    }
}
