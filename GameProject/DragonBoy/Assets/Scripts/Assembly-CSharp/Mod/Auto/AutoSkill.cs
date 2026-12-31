using System;
using System.Collections;
using System.Linq;
using Mod.Constants;
using Mod.R;
using UnityEngine;

namespace Mod.Auto
{
    internal class AutoSkill
    {
        internal static TargetMode targetMode { get; set; } = TargetMode.None;
        internal static bool shouldReviveDeadChars => targetMode != TargetMode.None;

        internal static void setReviveTargetMode(int target)
        {
            targetMode = (TargetMode)target;

            if (shouldReviveDeadChars && Char.myCharz().cgender != CharGender.Namekian)
            {
                targetMode = TargetMode.None;
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo(Strings.youAreNotNamekian + '!', 0);
            }
        }

        private static readonly MyVector reusableEmptyMobVec = new MyVector();
        private static readonly MyVector reusableCharVec = new MyVector();

        internal static void Update()
        {
            if (!shouldReviveDeadChars || GameCanvas.gameTick % Math.Max(1, Mathf.RoundToInt(30f * Time.timeScale)) != 0)
                return;
            Char me = Char.myCharz();
            if (me == null || me.nClass == null || me.nClass.skillTemplates == null || me.nClass.skillTemplates.Length <= 2)
                return;
            if (me.isCharge || me.isFlyAndCharge || me.isStandAndCharge
                || me.isUseSkillAfterCharge || me.isLockMove || me.isWaitMonkey)
                return;
            var deadChar = getDeadCharInMap();
            var skillRescue = me.getSkill(me.nClass.skillTemplates[2]);
            if (deadChar == null || skillRescue == null || !skillRescue.CanUse())
                return;
            if (canHealChar(deadChar) && skillRescue.point <= 1)
                useSkillOn(deadChar, skillRescue);
            else
                Utils.buffMe();
        }

        static bool isValidTarget(Char target)
        {
            switch (targetMode)
            {
                case TargetMode.Everyone:
                    return true;
                case TargetMode.OnlyClanMembers:
                    return target.IsFromMyClan();
                case TargetMode.OnlyPet:
                    return target.IsPet();
                case TargetMode.OnlyMyPet:
                    return target.IsPet() && Char.myCharz().GetPetId() == target.charID;
                default:
                    return false;
            }
        }

        static Char getDeadCharInMap()
        {
            if (GameScr.vCharInMap == null)
                return null;
            int i = 0;
            for (; i < GameScr.vCharInMap.size(); i++)
            {
                var ch = GameScr.vCharInMap.elementAt(i) as Char;
                if (ch != null && isValidTarget(ch) && ch.IsCharDead())
                    return ch;
            }
            Char me = Char.myCharz();
            if (me != null && isValidTarget(me) && me.IsCharDead())
                return me;
            return null;
        }

        static bool canHealChar(Char ch) => ch != null && Char.myCharz() != null && ch.cFlag == Char.myCharz().cFlag;

        static void useSkillOn(Char c, Skill skill)
        {
            Char me = Char.myCharz();
            if (me == null || c == null || skill == null || skill.template == null)
                return;
            Skill prev = me.myskill;
            if (prev != skill)
                Service.gI().selectSkill(skill.template.id);
            reusableEmptyMobVec.removeAllElements();
            reusableCharVec.removeAllElements();
            reusableCharVec.addElement(c);
            Service.gI().sendPlayerAttack(reusableEmptyMobVec, reusableCharVec, -1);
            skill.lastTimeUseThisSkill = mSystem.currentTimeMillis();
            if (prev != null && prev != skill && prev.template != null)
            {
                Service.gI().selectSkill(prev.template.id);
                me.myskill = prev;
            }
        }

        internal enum TargetMode
        {
            None,
            Everyone,
            OnlyClanMembers,
            OnlyPet,
            OnlyMyPet,
        }
    }
}
