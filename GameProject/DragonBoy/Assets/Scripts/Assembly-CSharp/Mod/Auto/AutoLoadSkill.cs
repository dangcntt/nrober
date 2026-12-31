using System;
using System.Collections.Generic;
using Mod.ModHelper.Menu;
using Mod.ModMenu;

namespace Mod.Auto
{
    /// <summary>
    /// Auto Load Skill Bar + Auto Use Support / Combo Skills.
    /// </summary>
    internal static class AutoLoadSkill
    {
        private const long CHECK_INTERVAL_MS = 300L;
        private const long CAST_GAP_MS = 1000L;

        internal static bool AutoLoadOnLogin { get; set; } = true;
        internal static bool AutoUseSkillEnabled { get; private set; }

        private static readonly HashSet<sbyte> autoSkillIds = new HashSet<sbyte>();
        private static readonly sbyte[] DefaultSupportSkills = { 8, 19, 13, 21, 12 };
        private static readonly MyVector emptyMobVec = new MyVector();
        private static readonly MyVector emptyCharVec = new MyVector();
        private static readonly MyVector targetMobVec = new MyVector();
        private static readonly MyVector targetCharVec = new MyVector();

        private static int lastLoadedCharId = int.MinValue;
        private static int lastLoadedAutoSkillsCharId = int.MinValue;
        private static long lastCheckMs;
        private static long lastCastMs;

        internal static void SetAutoUseState(bool value)
        {
            AutoUseSkillEnabled = value;
            if (value)
            {
                EnsureAutoSkillsLoaded();
                if (autoSkillIds.Count == 0)
                {
                    for (int i = 0; i < DefaultSupportSkills.Length; i++)
                        autoSkillIds.Add(DefaultSupportSkills[i]);
                    SaveAutoSkills();
                }
            }
            if (!ModMenuMain.IsLoadingData && GameScr.info1 != null)
                GameScr.info1.addInfo("Auto dùng skill: " + (AutoUseSkillEnabled ? "BẬT" : "TẮT"), 0);
        }

        internal static void ToggleAutoUse() => SetAutoUseState(!AutoUseSkillEnabled);

        internal static void SaveSkillBarPreset()
        {
            Char me = Char.myCharz();
            if (me == null || GameScr.keySkill == null)
                return;
            string[] parts = new string[GameScr.keySkill.Length];
            for (int i = 0; i < GameScr.keySkill.Length; i++)
            {
                Skill s = GameScr.keySkill[i];
                parts[i] = (s != null && s.template != null) ? s.template.id.ToString() : "-1";
            }
            Rms.saveRMSString("mod_skillbar_" + me.charID, string.Join(",", parts));
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Đã lưu bố cục thanh skill hiện tại!", 0);
        }

        internal static void LoadSkillBarPreset(bool silent = false)
        {
            Char me = Char.myCharz();
            if (me == null || me.vSkillFight == null || me.vSkillFight.size() == 0 || GameScr.keySkill == null || GameScr.onScreenSkill == null)
            {
                if (!silent && GameScr.info1 != null)
                    GameScr.info1.addInfo("Chưa có dữ liệu skill để nạp!", 0);
                return;
            }

            string saved = Rms.loadRMSString("mod_skillbar_" + me.charID);
            bool appliedFromPreset = false;
            if (!string.IsNullOrEmpty(saved))
            {
                string[] parts = saved.Split(',');
                for (int i = 0; i < GameScr.keySkill.Length && i < parts.Length; i++)
                {
                    if (!sbyte.TryParse(parts[i], out sbyte id) || id < 0)
                        continue;
                    Skill found = FindSkillById(me, id);
                    if (found != null)
                    {
                        GameScr.keySkill[i] = found;
                        GameScr.onScreenSkill[i] = found;
                        appliedFromPreset = true;
                    }
                }
            }

            if (!appliedFromPreset)
            {
                for (int i = 0; i < GameScr.keySkill.Length && i < me.vSkillFight.size(); i++)
                {
                    Skill s = (Skill)me.vSkillFight.elementAt(i);
                    if (s == null)
                        continue;
                    if (GameScr.keySkill[i] == null)
                        GameScr.keySkill[i] = s;
                    if (GameScr.onScreenSkill[i] == null)
                        GameScr.onScreenSkill[i] = s;
                }
            }

            if (GameScr.gI() != null)
            {
                GameScr.gI().saveKeySkillToRMS();
                GameScr.gI().saveonScreenSkillToRMS();
            }
            lastLoadedCharId = me.charID;

            if (!silent && GameScr.info1 != null)
                GameScr.info1.addInfo(appliedFromPreset ? "Đã nạp thanh skill đã lưu!" : "Đã nạp thanh skill mặc định!", 0);
        }

        internal static void ShowMenu()
        {
            Char me = Char.myCharz();
            EnsureAutoSkillsLoaded();
            MenuBuilder mb = new MenuBuilder()
                .addItem("Auto dùng skill:\n" + (AutoUseSkillEnabled ? "BẬT" : "TẮT"), new MenuAction(ToggleAutoUse))
                .addItem("Lưu thanh\nskill hiện tại", new MenuAction(SaveSkillBarPreset))
                .addItem("Nạp thanh\nskill ngay", new MenuAction(() => LoadSkillBarPreset(false)));

            if (me != null && me.vSkillFight != null)
            {
                for (int i = 0; i < me.vSkillFight.size(); i++)
                {
                    Skill s = (Skill)me.vSkillFight.elementAt(i);
                    if (s == null || s.template == null)
                        continue;
                    sbyte sid = s.template.id;
                    string sname = s.template.name;
                    bool on = autoSkillIds.Contains(sid);
                    mb.addItem((on ? "[BẬT] " : "[TẮT] ") + sname, new MenuAction(() =>
                    {
                        if (autoSkillIds.Contains(sid))
                            autoSkillIds.Remove(sid);
                        else
                            autoSkillIds.Add(sid);
                        SaveAutoSkills();
                        if (GameScr.info1 != null)
                            GameScr.info1.addInfo("Auto skill " + sname + ": " + (autoSkillIds.Contains(sid) ? "BẬT" : "TẮT"), 0);
                    }));
                }
            }
            mb.start();
        }

        internal static void Update()
        {
            if (Session_ME.gI() == null || !Session_ME.gI().isConnected())
            {
                lastLoadedCharId = int.MinValue;
                lastLoadedAutoSkillsCharId = int.MinValue;
                lastCheckMs = 0L;
                lastCastMs = 0L;
                return;
            }
            if (GameCanvas.currentScreen != GameScr.gI() || Char.isLoadingMap)
                return;
            Char me = Char.myCharz();
            if (me == null)
                return;

            // Auto load skill bar once per login / character switch
            if (AutoLoadOnLogin && lastLoadedCharId != me.charID && me.vSkillFight != null && me.vSkillFight.size() > 0)
            {
                LoadSkillBarPreset(true);
            }

            if (!AutoUseSkillEnabled || me.IsCharDead() || me.isCharge
                || me.isFlyAndCharge || me.isStandAndCharge || me.isUseSkillAfterCharge
                || me.isLockMove || me.isWaitMonkey)
                return;

            long now = mSystem.currentTimeMillis();
            if (now - lastCheckMs < CHECK_INTERVAL_MS || now - lastCastMs < CAST_GAP_MS)
                return;
            lastCheckMs = now;

            EnsureAutoSkillsLoaded();
            if (autoSkillIds.Count == 0 || me.vSkillFight == null)
                return;

            for (int i = 0; i < me.vSkillFight.size(); i++)
            {
                Skill s = (Skill)me.vSkillFight.elementAt(i);
                if (s == null || s.template == null || !autoSkillIds.Contains(s.template.id))
                    continue;
                // H13: never auto-cast charge/self-destruct skills via single packet
                if (s.template.id == 10 || s.template.id == 11 || s.template.id == 14)
                    continue;
                if (s.template.maxPoint > 0 && s.point <= 0)
                    continue;
                // Skip redundant active self-buffs
                if ((s.template.id == 13 && me.isMonkey != 0)
                    || (s.template.id == 19 && me.protectEff)
                    || (s.template.id == 8 && me.isCharge))
                    continue;
                if (now - s.lastTimeUseThisSkill > s.coolDown)
                    s.paintCanNotUseSkill = false;
                if (s.paintCanNotUseSkill || now - s.lastTimeUseThisSkill <= s.coolDown + 100L)
                    continue;
                if (!HasEnoughMana(me, s))
                    continue;

                bool isSelfBuff = IsSelfBuffSkill(s.template.id);
                if (!isSelfBuff && me.mobFocus == null && me.charFocus == null)
                    continue;

                if (!isSelfBuff)
                {
                    targetMobVec.removeAllElements();
                    targetCharVec.removeAllElements();
                    if (me.mobFocus != null && me.mobFocus.hp > 0 && me.mobFocus.status != 0 && me.mobFocus.status != 1)
                        targetMobVec.addElement(me.mobFocus);
                    else if (me.charFocus != null && !me.charFocus.IsCharDead())
                        targetCharVec.addElement(me.charFocus);

                    if (targetMobVec.size() == 0 && targetCharVec.size() == 0)
                        continue;
                }

                Skill prevSkill = me.myskill;
                if (prevSkill != s)
                {
                    Service.gI().selectSkill(s.template.id);
                    me.myskill = s;
                }

                if (isSelfBuff)
                {
                    sbyte sub = GetSelfBuffSubId(s.template.id);
                    if (sub >= 0)
                        Service.gI().skill_not_focus(sub);
                    else
                        Service.gI().sendPlayerAttack(emptyMobVec, emptyCharVec, -1);
                }
                else
                {
                    Service.gI().sendPlayerAttack(targetMobVec, targetCharVec, -1);
                }

                s.lastTimeUseThisSkill = now;
                lastCastMs = now;

                if (prevSkill != null && prevSkill != s && prevSkill.template != null)
                {
                    Service.gI().selectSkill(prevSkill.template.id);
                    me.myskill = prevSkill;
                }
                return;
            }
        }

        private static sbyte GetSelfBuffSubId(sbyte id)
        {
            switch (id)
            {
                case 6: return 0;   // Thái dương hạ san
                case 8: return 1;   // Tái tạo năng lượng
                case 12: return 8;  // Đẻ trứng
                case 13: return 6;  // Biến khỉ
                case 19: return 9;  // Khiên năng lượng
                case 21: return 10; // Huýt sáo
                default: return -1;
            }
        }

        private static bool IsSelfBuffSkill(sbyte id)
        {
            return id == 6 || id == 8 || id == 12 || id == 13 || id == 19 || id == 21;
        }

        private static bool HasEnoughMana(Char me, Skill skill)
        {
            if (skill.template.manaUseType == 1)
                return (long)me.cMP >= (long)me.cMPFull * skill.manaUse / 100L;
            if (skill.template.manaUseType == 2)
                return me.cMP > 0;
            return me.cMP >= skill.manaUse;
        }

        private static Skill FindSkillById(Char me, sbyte id)
        {
            for (int i = 0; i < me.vSkillFight.size(); i++)
            {
                Skill s = (Skill)me.vSkillFight.elementAt(i);
                if (s != null && s.template != null && s.template.id == id)
                    return s;
            }
            return null;
        }

        private static void EnsureAutoSkillsLoaded()
        {
            Char me = Char.myCharz();
            if (me == null || lastLoadedAutoSkillsCharId == me.charID)
                return;
            lastLoadedAutoSkillsCharId = me.charID;
            autoSkillIds.Clear();
            string raw = Rms.loadRMSString("mod_autoskills_" + me.charID);
            if (!string.IsNullOrEmpty(raw))
            {
                string[] parts = raw.Split(',');
                for (int i = 0; i < parts.Length; i++)
                {
                    if (sbyte.TryParse(parts[i], out sbyte id))
                        autoSkillIds.Add(id);
                }
            }
        }

        private static void SaveAutoSkills()
        {
            Char me = Char.myCharz();
            if (me == null)
                return;
            List<string> list = new List<string>(autoSkillIds.Count);
            foreach (sbyte id in autoSkillIds)
                list.Add(id.ToString());
            Rms.saveRMSString("mod_autoskills_" + me.charID, string.Join(",", list));
        }
    }
}
