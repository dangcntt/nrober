using System;
using Mod.Graphics;
using Mod.ModMenu;
using UnityEngine;

namespace Mod.Auto
{
    /// <summary>
    /// Auto KS Boss (1-Hit): estimates guaranteed minimum damage against Boss HP & defense
    /// (matching BE NPoint.getDameAttack + NPoint.subDameInjureWithDeff), calibrates from observed
    /// hits, skips shielded bosses, and fires a single lethal strike when boss.cHP <= oneHitDmg.
    /// Requires account activation (active = 1) or Admin.
    /// </summary>
    internal static class AutoKsBoss
    {
        internal static bool IsEnabled { get; private set; }

        private static readonly MyVector emptyMobVec = new MyVector();
        private static readonly MyVector targetCharVec = new MyVector();

        // Live calibration state per boss charID
        private static int trackedBossId = int.MinValue;
        private static int lastTrackedBossHp = -1;
        private static long lastOurAttackAtMs = 0L;
        private static long lastOurAttackRawDmg = 0L;
        private static long calibratedDef = -1L;
        private static long calibratedHitCap = -1L;
        private static long lastStrikeMs = 0L;

        // Cached HUD line (zero allocation unless state changes)
        private static int hudBossId = int.MinValue;
        private static int hudBossHp = -1;
        private static long hudOneHit = -1L;
        private static int hudState = -1; // 0=wait, 1=shield, 2=strike, 3=no-skill
        private static string hudText = "";
        private static int hudWidth = 0;

        internal static bool CanEnable() => DynamicLinkManager.IsAccountActivated;

        internal static void ResetCalibration()
        {
            trackedBossId = int.MinValue;
            lastTrackedBossHp = -1;
            lastOurAttackAtMs = 0L;
            lastOurAttackRawDmg = 0L;
            calibratedDef = -1L;
            calibratedHitCap = -1L;
            hudBossId = int.MinValue;
            hudBossHp = -1;
            hudOneHit = -1L;
            hudState = -1;
        }

        internal static void SetState(bool value)
        {
            if (value && !CanEnable())
            {
                IsEnabled = false;
                ResetCalibration();
                GameScr.info1.addInfo("Auto KS Boss yêu cầu tài khoản đã kích hoạt (active = 1)!", 0);
                return;
            }
            if (IsEnabled == value)
                return;
            IsEnabled = value;
            ResetCalibration();
            GameScr.info1.addInfo("Auto KS Boss (1-Hit): " + (IsEnabled ? "BẬT" : "TẮT"), 0);
        }

        internal static void Toggle() => SetState(!IsEnabled);

        private static bool IsAttackSkillId(int templateId)
        {
            switch (templateId)
            {
                case 0:  // Đấm Dragon
                case 1:  // Kamejoko
                case 2:  // Đấm Demon
                case 3:  // Masenko
                case 4:  // Đấm Galick
                case 5:  // Antomic
                case 9:  // Kaioken
                case 11: // Makankosappo
                case 17: // Liên hoàn
                    return true;
                default:
                    return false;
            }
        }

        private static bool HasEnoughMana(Char me, Skill skill)
        {
            if (me == null || skill == null || skill.template == null)
                return false;
            if (skill.template.manaUseType == 1)
                return (long)me.cMP >= (long)me.cMPFull * skill.manaUse / 100L;
            if (skill.template.manaUseType == 2)
                return me.cMP > 0;
            return me.cMP >= skill.manaUse;
        }

        /// <summary>
        /// Guaranteed minimum raw damage matching BE NPoint.getDameAttack (low-roll 95%).
        /// </summary>
        internal static long EstimateRawSkillDamage(Char me, Skill skill)
        {
            if (me == null || skill == null || skill.template == null)
                return 0L;
            long raw;
            if (skill.template.id == 11) // Makankosappo scales with MP max
            {
                raw = (long)me.cMPFull * skill.damage / 100L;
            }
            else
            {
                long baseDmg = Math.Max(0L, (long)me.cDamFull);
                raw = (skill.damage > 0) ? (baseDmg * skill.damage / 100L) : baseDmg;
            }
            // Only assume crit when guaranteed (crit >= 100)
            if (me.cCriticalFull >= 100)
                raw *= 2L;
            // Conservative low-roll (-5% variance matching BE NPoint.getDameAttack)
            raw = raw * 95L / 100L;
            if (raw > int.MaxValue)
                raw = int.MaxValue;
            return Math.Max(0L, raw);
        }

        /// <summary>
        /// Estimates Boss defense matching BE NPoint.subDameInjureWithDeff.
        /// Uses boss.cDefull when synced, else live-calibrated defense, else HP-tier estimate.
        /// </summary>
        internal static long EstimateBossDefense(Char boss, long rawDmg)
        {
            if (boss == null)
                return 0L;
            if (boss.cDefull > 0)
                return boss.cDefull;
            if (trackedBossId == boss.charID && calibratedDef >= 0L)
                return calibratedDef;
            long hpMax = boss.cHPFull > 0 ? boss.cHPFull : boss.cHP;
            long tierDef;
            if (hpMax <= 50_000_000L)
                tierDef = 2_000L;
            else if (hpMax <= 500_000_000L)
                tierDef = 50_000L;
            else
                tierDef = 150_000L;
            if (rawDmg > 0L && tierDef > rawDmg / 5L)
                return rawDmg / 5L;
            return tierDef;
        }

        private static long ComputeOneHitDamage(Char me, Char boss, Skill skill)
        {
            long rawMin = EstimateRawSkillDamage(me, skill);
            long def = EstimateBossDefense(boss, rawMin);
            long eff = Math.Max(1L, rawMin - def);
            if (trackedBossId == boss.charID && calibratedHitCap > 0L && eff > calibratedHitCap)
                eff = calibratedHitCap;
            return eff;
        }

        private static Skill SelectBestKsSkill(Char me, Char boss, out long bestOneHitDmg)
        {
            bestOneHitDmg = 0L;
            if (me == null || boss == null)
                return null;
            long now = mSystem.currentTimeMillis();
            Skill best = null;
            MyVector list = me.vSkillFight;
            if (list != null)
            {
                for (int i = 0; i < list.size(); i++)
                {
                    Skill sk = list.elementAt(i) as Skill;
                    if (sk == null || sk.template == null || !IsAttackSkillId(sk.template.id))
                        continue;
                    if (sk.template.maxPoint > 0 && sk.point <= 0)
                        continue;
                    if (sk.paintCanNotUseSkill || !HasEnoughMana(me, sk))
                        continue;
                    if (now - sk.lastTimeUseThisSkill < sk.coolDown)
                        continue;
                    long dmg = ComputeOneHitDamage(me, boss, sk);
                    if (dmg > bestOneHitDmg || (dmg == bestOneHitDmg && sk == me.myskill))
                    {
                        bestOneHitDmg = dmg;
                        best = sk;
                    }
                }
            }
            if (best == null && me.myskill != null && me.myskill.template != null
                && IsAttackSkillId(me.myskill.template.id)
                && HasEnoughMana(me, me.myskill)
                && now - me.myskill.lastTimeUseThisSkill >= me.myskill.coolDown)
            {
                best = me.myskill;
                bestOneHitDmg = ComputeOneHitDamage(me, boss, best);
            }
            return best;
        }

        private static Char FindTargetBoss(Char me)
        {
            if (me != null && Boss.IsBossChar(me.charFocus))
                return me.charFocus;
            if (GameScr.vCharInMap == null)
                return null;
            Char lowest = null;
            for (int i = 0; i < GameScr.vCharInMap.size(); i++)
            {
                Char ch = GameScr.vCharInMap.elementAt(i) as Char;
                if (!Boss.IsBossChar(ch))
                    continue;
                if (lowest == null || ch.cHP < lowest.cHP)
                    lowest = ch;
            }
            return lowest;
        }

        internal static void Update()
        {
            if (!IsEnabled)
                return;
            if (!CanEnable())
            {
                IsEnabled = false;
                ResetCalibration();
                return;
            }
            if (!(GameCanvas.currentScreen is GameScr) || Char.isLoadingMap || Char.ischangingMap)
                return;
            Char me = Char.myCharz();
            if (me == null || me.IsCharDead() || me.isCharge)
                return;

            Char boss = FindTargetBoss(me);
            if (boss == null)
            {
                trackedBossId = int.MinValue;
                lastTrackedBossHp = -1;
                hudBossId = int.MinValue;
                return;
            }

            long now = mSystem.currentTimeMillis();
            if (trackedBossId != boss.charID)
            {
                trackedBossId = boss.charID;
                lastTrackedBossHp = boss.cHP;
                calibratedDef = -1L;
                calibratedHitCap = -1L;
                lastOurAttackAtMs = 0L;
            }
            else if (lastTrackedBossHp > boss.cHP && boss.cHP > 0)
            {
                long hpDrop = (long)lastTrackedBossHp - boss.cHP;
                if (lastOurAttackAtMs > 0L && now - lastOurAttackAtMs <= 500L && lastOurAttackRawDmg > hpDrop)
                {
                    long diff = lastOurAttackRawDmg - hpDrop;
                    // Calibrate observed armor only within sane bounds
                    if (diff >= 0L && diff <= lastOurAttackRawDmg)
                        calibratedDef = (calibratedDef < 0L) ? diff : Math.Max(calibratedDef, diff);
                    // Detect hard per-hit cap (e.g., 5% or 10% max HP bosses)
                    if (boss.cHPFull > 0 && hpDrop > 0L && hpDrop <= boss.cHPFull / 5L && hpDrop * 2L < lastOurAttackRawDmg)
                        calibratedHitCap = hpDrop;
                    lastOurAttackAtMs = 0L;
                }
                lastTrackedBossHp = boss.cHP;
            }
            else
            {
                lastTrackedBossHp = boss.cHP;
            }

            // Lock focus onto the boss
            if (me.charFocus != boss)
            {
                me.deFocusNPC();
                me.itemFocus = null;
                me.mobFocus = null;
                me.charFocus = boss;
            }

            Skill bestSkill = SelectBestKsSkill(me, boss, out long oneHitDmg);
            int state;
            if (boss.protectEff)
                state = 1; // shielded
            else if (bestSkill == null)
                state = 3; // no ready skill
            else if (boss.cHP > 0 && boss.cHP <= oneHitDmg)
                state = 2; // lethal strike window!
            else
                state = 0; // waiting

            UpdateHudCache(boss, oneHitDmg, state);

            if (state != 2)
                return;
            if (now - lastStrikeMs < 180L)
                return;

            int range = Math.Max(60, Math.Min(bestSkill.dx > 0 ? bestSkill.dx : 120, 140));
            if (Utils.Distance(me.cx, me.cy, boss.cx, boss.cy) > range)
                Utils.TeleportMyChar(boss);

            if (me.myskill != bestSkill && bestSkill.template != null)
            {
                Service.gI().selectSkill(bestSkill.template.id);
                me.myskill = bestSkill;
            }

            emptyMobVec.removeAllElements();
            targetCharVec.removeAllElements();
            targetCharVec.addElement(boss);
            Service.gI().sendPlayerAttack(emptyMobVec, targetCharVec, -1);

            bestSkill.lastTimeUseThisSkill = now;
            lastStrikeMs = now;
            lastOurAttackAtMs = now;
            lastOurAttackRawDmg = EstimateRawSkillDamage(me, bestSkill);
        }

        private static void UpdateHudCache(Char boss, long oneHitDmg, int state)
        {
            if (boss.charID == hudBossId && boss.cHP == hudBossHp && oneHitDmg == hudOneHit && state == hudState)
                return;
            hudBossId = boss.charID;
            hudBossHp = boss.cHP;
            hudOneHit = oneHitDmg;
            hudState = state;
            string statusTxt;
            switch (state)
            {
                case 1: statusTxt = "KHIÊN"; break;
                case 2: statusTxt = "RA ĐÒN!"; break;
                case 3: statusTxt = "HỒI CHIÊU"; break;
                default: statusTxt = "Chờ"; break;
            }
            string name = string.IsNullOrEmpty(boss.cName) ? "Boss" : boss.cName;
            hudText = "[KS] " + name + " | HP: " + Utils.FormatWithSIPrefix(boss.cHP)
                + " / 1-Hit: " + Utils.FormatWithSIPrefix((int)Math.Min(int.MaxValue, oneHitDmg))
                + " | " + statusTxt;
            hudWidth = mFont.tahoma_7b_yellow.getWidth(hudText) + 10;
        }

        internal static void PaintStatus(mGraphics g)
        {
            if (!IsEnabled || g == null || hudBossId == int.MinValue)
                return;
            if (HideGameUI.isEnabled || CyberModUI.IsOpen || ChatTextField.gI().isShow)
                return;
            if (!(GameCanvas.currentScreen is GameScr) || Char.isLoadingMap)
                return;
            int w = Math.Max(120, hudWidth);
            int h = 15;
            int x = (GameCanvas.w - w) / 2;
            int y = GameCanvas.h - 76;
            g.setColor(new Color(0.05f, 0.08f, 0.14f, 0.78f));
            g.fillRect(x, y, w, h);
            mFont font = hudState == 2 ? mFont.tahoma_7b_red : (hudState == 1 ? mFont.tahoma_7b_blue : mFont.tahoma_7b_yellow);
            font.drawString(g, hudText, x + 5, y + 2, mFont.LEFT, mFont.tahoma_7b_dark);
        }
    }
}
