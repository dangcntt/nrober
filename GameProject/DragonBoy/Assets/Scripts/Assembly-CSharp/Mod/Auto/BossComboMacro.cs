#if ENABLE_BOSS_COMBO || !PROD_BUILD
using System;
using System.Collections.Generic;
using Mod.ModHelper.Menu;
using Mod.ModMenu;
using UnityEngine;

namespace Mod.Auto
{
    /// <summary>
    /// Configurable Boss-Kill Combo Macro with user-rebindable any-key hotkey.
    /// Chains setup/buff/CC + attack skills in user-defined order, auto-teleports into range,
    /// pops Cuồng nộ (#1150/#381) if available, waits out Boss shield, calibrates live hit damage,
    /// and executes a guaranteed 1-hit lethal finisher when Boss HP enters lethal range.
    /// </summary>
    internal static class BossComboMacro
    {
        private const int DEFAULT_DELAY_MS = 120;
        private const long SHIELD_CHECK_MS = 200L;
        private const short ITEM_CUONG_NO_T1 = 381;
        private const short ITEM_CUONG_NO_T2 = 1150;
        private const short ICON_CUONG_NO_T1 = 2754;
        private const short ICON_CUONG_NO_T2 = 10716;

        internal static readonly List<sbyte> ComboSkillIds = new List<sbyte>();
        internal static bool IsRunning { get; private set; }
        internal static bool IsWaitingForKeyBind { get; private set; }
        internal static KeyCode HotkeyCode { get; private set; } = KeyCode.F1;
        internal static int StepDelayMs { get; set; } = DEFAULT_DELAY_MS;
        internal static bool SmartKsFinish { get; set; } = true;
        internal static bool AutoCuongNo { get; set; } = true;
        internal static bool AutoTeleToBoss { get; set; } = true;

        private static bool prefsLoaded;
        private static int loadedSeqCharId = int.MinValue;

        private static int trackedBossId = int.MinValue;
        private static int trackedMapId = int.MinValue;
        private static string trackedBossName = "";
        private static int lastBossHp = -1;
        private static long lastHitAtMs;
        private static long lastHitRawDmg;
        private static long calibratedDef = -1L;
        private static long calibratedHitCap = -1L;
        private static long lastStepMs;
        private static long lastBuffAttemptMs;
        private static long lastBeanMs;
        private static int stepIndex;
        private static string statusText = "";

        private static readonly MyVector emptyMobVec = new MyVector();
        private static readonly MyVector emptyCharVec = new MyVector();
        private static readonly MyVector targetCharVec = new MyVector();

        internal static void EnsurePrefsLoaded()
        {
            if (!prefsLoaded)
            {
                prefsLoaded = true;
                string keyStr = Rms.loadRMSString("boss_combo_keycode");
                if (!string.IsNullOrEmpty(keyStr) && Enum.TryParse(keyStr, true, out KeyCode kc) && IsBindableKey(kc))
                    HotkeyCode = kc;
                int delay = Rms.loadRMSInt("boss_combo_delay");
                if (delay >= 50 && delay <= 1500)
                    StepDelayMs = delay;
                int ks = Rms.loadRMSInt("boss_combo_smart_ks");
                if (ks >= 0) SmartKsFinish = ks != 0;
                int cn = Rms.loadRMSInt("boss_combo_cn");
                if (cn >= 0) AutoCuongNo = cn != 0;
                int tele = Rms.loadRMSInt("boss_combo_tele");
                if (tele >= 0) AutoTeleToBoss = tele != 0;
            }

            Char me = Char.myCharz();
            if (me != null && loadedSeqCharId != me.charID && me.vSkillFight != null && me.vSkillFight.size() > 0)
            {
                loadedSeqCharId = me.charID;
                ComboSkillIds.Clear();
                string raw = Rms.loadRMSString("boss_combo_seq_" + me.charID);
                if (!string.IsNullOrEmpty(raw))
                {
                    string[] parts = raw.Split(',');
                    for (int i = 0; i < parts.Length; i++)
                    {
                        if (sbyte.TryParse(parts[i], out sbyte id) && FindSkillById(me, id) != null)
                            ComboSkillIds.Add(id);
                    }
                }
                if (ComboSkillIds.Count == 0)
                    LoadSmartPreset(true);
            }
        }

        internal static void SavePrefs()
        {
            Rms.saveRMSString("boss_combo_keycode", HotkeyCode.ToString());
            Rms.saveRMSInt("boss_combo_delay", StepDelayMs);
            Rms.saveRMSInt("boss_combo_smart_ks", SmartKsFinish ? 1 : 0);
            Rms.saveRMSInt("boss_combo_cn", AutoCuongNo ? 1 : 0);
            Rms.saveRMSInt("boss_combo_tele", AutoTeleToBoss ? 1 : 0);
            Char me = Char.myCharz();
            if (me != null)
            {
                List<string> ids = new List<string>(ComboSkillIds.Count);
                for (int i = 0; i < ComboSkillIds.Count; i++)
                    ids.Add(ComboSkillIds[i].ToString());
                Rms.saveRMSString("boss_combo_seq_" + me.charID, string.Join(",", ids));
            }
        }

        internal static void SetHotkey(KeyCode kc)
        {
            if (!IsBindableKey(kc))
                return;
            HotkeyCode = kc;
            IsWaitingForKeyBind = false;
            SavePrefs();
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Đã đặt phím tắt Combo Săn Boss: " + GetHotkeyLabel(), 0);
        }

        internal static string GetHotkeyLabel()
        {
            EnsurePrefsLoaded();
            string s = HotkeyCode.ToString();
            if (s.StartsWith("Alpha") && s.Length == 6) return s.Substring(5);
            if (s.StartsWith("Keypad")) return "Num" + s.Substring(6);
            if (s == "BackQuote") return "`";
            return s;
        }

        internal static void BeginKeyBind()
        {
            EnsurePrefsLoaded();
            IsWaitingForKeyBind = true;
            statusText = "Nhấn phím bất kỳ để gán cho Combo Boss (ESC hủy)...";
            if (GameScr.info1 != null)
                GameScr.info1.addInfo(statusText, 0);
        }

        internal static void CancelKeyBind()
        {
            IsWaitingForKeyBind = false;
            statusText = "";
        }

        internal static bool IsBindableKey(KeyCode kc)
        {
            if (kc >= KeyCode.F1 && kc <= KeyCode.F12) return true;
            if (kc >= KeyCode.A && kc <= KeyCode.Z) return true;
            if (kc >= KeyCode.Alpha0 && kc <= KeyCode.Alpha9) return true;
            if (kc >= KeyCode.Keypad0 && kc <= KeyCode.Keypad9) return true;
            return kc == KeyCode.Tab || kc == KeyCode.BackQuote
                || kc == KeyCode.Insert || kc == KeyCode.Home
                || kc == KeyCode.End || kc == KeyCode.PageUp
                || kc == KeyCode.PageDown;
        }

        internal static bool TryCaptureKeyBind(KeyCode kc)
        {
            if (!IsWaitingForKeyBind)
                return false;
            if (kc == KeyCode.Escape)
            {
                CancelKeyBind();
                return true;
            }
            if (kc == KeyCode.None || kc == KeyCode.LeftShift || kc == KeyCode.RightShift
                || kc == KeyCode.LeftControl || kc == KeyCode.RightControl
                || kc == KeyCode.LeftAlt || kc == KeyCode.RightAlt)
            {
                return true;
            }
            if (IsBindableKey(kc))
            {
                SetHotkey(kc);
                return true;
            }
            return false;
        }

        internal static void LoadSmartPreset(bool silent = false)
        {
            Char me = Char.myCharz();
            if (me == null || me.vSkillFight == null)
                return;
            ComboSkillIds.Clear();
            sbyte[] order;
            if (me.cgender == 0)      // Trái Đất: TDHS, QCKK, Kamejoko, Kaioken, Đấm Dragon
                order = new sbyte[] { 6, 10, 1, 9, 0 };
            else if (me.cgender == 1) // Namếc: Trói, Makankosappo, Liên hoàn, Masenko, Đấm Demon
                order = new sbyte[] { 22, 11, 17, 3, 2 };
            else                      // Xayda: Biến khỉ, Huýt sáo, Trói, Antomic, Đấm Galick
                order = new sbyte[] { 13, 21, 22, 5, 4 };

            for (int i = 0; i < order.Length; i++)
            {
                if (FindSkillById(me, order[i]) != null)
                    ComboSkillIds.Add(order[i]);
            }
            if (ComboSkillIds.Count == 0)
            {
                for (int i = 0; i < me.vSkillFight.size() && ComboSkillIds.Count < 4; i++)
                {
                    Skill s = me.vSkillFight.elementAt(i) as Skill;
                    if (s != null && s.template != null)
                        ComboSkillIds.Add(s.template.id);
                }
            }
            SavePrefs();
            if (!silent && GameScr.info1 != null)
                GameScr.info1.addInfo("Đã nạp Combo gợi ý (" + ComboSkillIds.Count + " skill)!", 0);
        }

        internal static string GetSequenceSummary()
        {
            EnsurePrefsLoaded();
            if (ComboSkillIds.Count == 0)
                return "(Chưa chọn skill)";
            Char me = Char.myCharz();
            List<string> names = new List<string>(ComboSkillIds.Count);
            for (int i = 0; i < ComboSkillIds.Count; i++)
            {
                Skill s = me != null ? FindSkillById(me, ComboSkillIds[i]) : null;
                names.Add((i + 1) + ". " + (s != null && s.template != null ? s.template.name : ("Skill #" + ComboSkillIds[i])));
            }
            return string.Join(" → ", names);
        }

        internal static void ShowConfigMenu()
        {
            EnsurePrefsLoaded();
            Char me = Char.myCharz();
            MenuBuilder mb = new MenuBuilder()
                .addItem((IsRunning ? "Dừng Combo\n" : "Chạy Combo\n") + "[" + GetHotkeyLabel() + "]", new MenuAction(ToggleRun))
                .addItem("Đổi phím tắt\n[" + GetHotkeyLabel() + "]", new MenuAction(BeginKeyBind))
                .addItem("Nạp Combo\ngợi ý", new MenuAction(() => LoadSmartPreset(false)))
                .addItem("Xóa hết\nthứ tự", new MenuAction(() =>
                {
                    ComboSkillIds.Clear();
                    SavePrefs();
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo("Đã xóa danh sách skill Combo Boss!", 0);
                }));

            if (me != null && me.vSkillFight != null)
            {
                for (int i = 0; i < me.vSkillFight.size(); i++)
                {
                    Skill s = me.vSkillFight.elementAt(i) as Skill;
                    if (s == null || s.template == null)
                        continue;
                    sbyte sid = s.template.id;
                    string sname = s.template.name;
                    int idx = ComboSkillIds.IndexOf(sid);
                    string prefix = idx >= 0 ? ("[" + (idx + 1) + "] ") : "[+] ";
                    mb.addItem(prefix + sname, new MenuAction(() =>
                    {
                        int cur = ComboSkillIds.IndexOf(sid);
                        if (cur >= 0)
                            ComboSkillIds.RemoveAt(cur);
                        else
                            ComboSkillIds.Add(sid);
                        SavePrefs();
                        if (GameScr.info1 != null)
                            GameScr.info1.addInfo("Combo Boss: " + GetSequenceSummary(), 0);
                    }));
                }
            }
            mb.start();
        }

        internal static void HandleInput()
        {
            EnsurePrefsLoaded();
            if (IsWaitingForKeyBind)
            {
                if (Input.GetKeyDown(KeyCode.Escape))
                {
                    CancelKeyBind();
                    return;
                }
                foreach (KeyCode kc in Enum.GetValues(typeof(KeyCode)))
                {
                    if (IsBindableKey(kc) && Input.GetKeyDown(kc))
                    {
                        SetHotkey(kc);
                        return;
                    }
                }
                return;
            }

            if (!Input.GetKeyDown(HotkeyCode))
                return;
            if (!(GameCanvas.currentScreen is GameScr))
                return;
            if (ChatTextField.gI().isShow || CyberModUI.IsOpen || Char.isLoadingMap || (GameCanvas.menu != null && GameCanvas.menu.showMenu))
                return;

            ToggleRun();
        }

        internal static void ToggleRun()
        {
            if (IsRunning)
                Stop("Combo Săn Boss: Đã dừng!");
            else
                Start();
        }

        internal static void Stop(string msg = null)
        {
            IsRunning = false;
            trackedBossId = int.MinValue;
            trackedMapId = int.MinValue;
            trackedBossName = "";
            lastBossHp = -1;
            calibratedDef = -1L;
            calibratedHitCap = -1L;
            stepIndex = 0;
            statusText = "";
            if (!string.IsNullOrEmpty(msg) && GameScr.info1 != null)
                GameScr.info1.addInfo(msg, 0);
        }

        internal static void Start()
        {
            EnsurePrefsLoaded();
            Char me = Char.myCharz();
            if (me == null || me.IsCharDead())
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Combo Boss: Nhân vật chưa sẵn sàng!", 0);
                return;
            }
            Char boss = FindTargetBoss(me);
            if (boss == null)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Combo Boss: Không có Boss còn sống trong khu!", 0);
                return;
            }
            if (ComboSkillIds.Count == 0)
                LoadSmartPreset(true);

            IsRunning = true;
            trackedBossId = boss.charID;
            trackedMapId = TileMap.mapID;
            trackedBossName = boss.cName;
            lastBossHp = boss.cHP;
            lastHitAtMs = 0L;
            calibratedDef = -1L;
            calibratedHitCap = -1L;
            stepIndex = 0;
            lastStepMs = 0L;
            me.charFocus = boss;
            me.mobFocus = null;
            statusText = "Bắt đầu Combo → " + boss.cName;
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Combo Boss [" + GetHotkeyLabel() + "] → " + boss.cName, 0);
        }

        internal static void Update()
        {
            EnsurePrefsLoaded();
            if (!IsRunning)
                return;
            if (!(GameCanvas.currentScreen is GameScr) || Char.isLoadingMap || Char.ischangingMap)
                return;
            if (TileMap.mapID != trackedMapId)
            {
                Stop("Combo Boss: Đã dừng (đổi map)");
                return;
            }
            Char me = Char.myCharz();
            if (me == null || me.IsCharDead())
            {
                Stop("Combo Boss: Đã dừng (nhân vật chết)");
                return;
            }

            Char boss = FindCharById(trackedBossId);
            if (boss == null)
                boss = FindTargetBoss(me);
            if (boss == null || boss.IsCharDead())
            {
                Stop("Combo Săn Boss: Đã hạ gục " + trackedBossName + "!");
                return;
            }

            long now = mSystem.currentTimeMillis();
            if (lastBossHp > boss.cHP && boss.cHP > 0 && lastHitAtMs > 0L && now - lastHitAtMs <= 500L && lastHitRawDmg > 0L)
            {
                long hpDrop = (long)lastBossHp - boss.cHP;
                long diff = lastHitRawDmg - hpDrop;
                if (diff >= 0L && diff <= lastHitRawDmg)
                    calibratedDef = (calibratedDef < 0L) ? diff : Math.Max(calibratedDef, diff);
                if (boss.cHPFull > 0 && hpDrop > 0L && hpDrop <= boss.cHPFull / 5L && hpDrop * 2L < lastHitRawDmg)
                    calibratedHitCap = hpDrop;
            }
            lastBossHp = boss.cHP;

            // Keep locked on Boss
            me.charFocus = boss;
            me.mobFocus = null;

            // Optional Cuồng nộ (#1150 / #381)
            if (AutoCuongNo && now - lastBuffAttemptMs > 3000L && !ItemTime.isExistItem(ICON_CUONG_NO_T1) && !ItemTime.isExistItem(ICON_CUONG_NO_T2))
            {
                lastBuffAttemptMs = now;
                int cnIdx = FindBagIndex(me.arrItemBag, ITEM_CUONG_NO_T2);
                if (cnIdx < 0) cnIdx = FindBagIndex(me.arrItemBag, ITEM_CUONG_NO_T1);
                if (cnIdx >= 0)
                    Service.gI().useItem(0, 1, (sbyte)cnIdx, -1);
            }

            // Wait out Boss shield
            if (boss.protectEff)
            {
                if (now - lastStepMs >= SHIELD_CHECK_MS)
                {
                    lastStepMs = now;
                    statusText = "Chờ khiên Boss tắt (" + boss.cName + ")...";
                }
                return;
            }

            if (now - lastStepMs < StepDelayMs)
                return;

            // 1. Check guaranteed lethal finisher first
            Skill bestFinisher = null;
            long bestFinisherDmg = 0L;
            for (int i = 0; i < ComboSkillIds.Count; i++)
            {
                Skill s = FindSkillById(me, ComboSkillIds[i]);
                if (s == null || !IsAttackSkill(s.template.id))
                    continue;
                if (!IsSkillReady(me, s, now))
                    continue;
                long eff = ComputeEffectiveDmg(me, boss, s);
                if (eff > bestFinisherDmg)
                {
                    bestFinisherDmg = eff;
                    bestFinisher = s;
                }
            }
            if (bestFinisher == null && me.vSkillFight != null)
            {
                for (int i = 0; i < me.vSkillFight.size(); i++)
                {
                    Skill s = me.vSkillFight.elementAt(i) as Skill;
                    if (s == null || s.template == null || !IsAttackSkill(s.template.id) || !IsSkillReady(me, s, now))
                        continue;
                    long eff = ComputeEffectiveDmg(me, boss, s);
                    if (eff > bestFinisherDmg)
                    {
                        bestFinisherDmg = eff;
                        bestFinisher = s;
                    }
                }
            }

            if (bestFinisher != null && boss.cHP <= bestFinisherDmg)
            {
                CastSkillOnBoss(me, boss, bestFinisher, now, true);
                statusText = "1-HIT KẾT LIỄU: " + bestFinisher.template.name + "!";
                return;
            }

            // 2. Smart KS hold window when Boss HP <= 2x finisher
            if (SmartKsFinish && bestFinisherDmg > 0L && boss.cHP <= bestFinisherDmg * 2L)
            {
                statusText = "Canh 1-Hit KS (" + boss.cHP + " / " + bestFinisherDmg + ")";
                return;
            }

            // 3. Execute configured combo sequence
            int count = ComboSkillIds.Count;
            for (int k = 0; k < count; k++)
            {
                int idx = (stepIndex + k) % count;
                Skill s = FindSkillById(me, ComboSkillIds[idx]);
                if (s == null || s.template == null)
                    continue;
                if (s.paintCanNotUseSkill || now - s.lastTimeUseThisSkill < s.coolDown + 40L)
                    continue;
                if (!HasEnoughMana(me, s))
                {
                    if (now - lastBeanMs >= 1200L)
                    {
                        lastBeanMs = now;
                        GameScr.gI().doUseHP();
                    }
                    continue;
                }
                stepIndex = (idx + 1) % count;
                CastSkillOnBoss(me, boss, s, now, false);
                statusText = "Combo [" + (idx + 1) + "/" + count + "]: " + s.template.name;
                return;
            }

            // 4. Fallback: cast any ready attack skill while combo skills cool down
            if (bestFinisher != null)
            {
                CastSkillOnBoss(me, boss, bestFinisher, now, false);
                statusText = "Spam chờ hồi chiêu: " + bestFinisher.template.name;
            }
        }

        private static void CastSkillOnBoss(Char me, Char boss, Skill s, long now, bool isFinisher)
        {
            bool selfBuff = IsSelfBuffSkill(s.template.id);
            if (!selfBuff && AutoTeleToBoss)
            {
                int maxRange = IsMeleeSkill(s.template.id) ? 45 : 240;
                if (Res.distance(me.cx, me.cy, boss.cx, boss.cy) > maxRange)
                {
                    int tx = boss.cx + (me.cx <= boss.cx ? -24 : 24);
                    tx = Math.Max(24, Math.Min(Math.Max(24, TileMap.pxw - 24), tx));
                    int ty = boss.cy;
                    me.currentMovePoint = null;
                    Utils.TeleportMyChar(tx, ty);
                    me.cdir = (boss.cx >= me.cx) ? 1 : -1;
                }
            }

            Service.gI().selectSkill(s.template.id);
            me.myskill = s;
            if (selfBuff)
            {
                Service.gI().sendPlayerAttack(emptyMobVec, emptyCharVec, -1);
            }
            else
            {
                targetCharVec.removeAllElements();
                targetCharVec.addElement(boss);
                Service.gI().sendPlayerAttack(emptyMobVec, targetCharVec, -1);
                lastHitAtMs = now;
                lastHitRawDmg = AutoKsBoss.EstimateRawSkillDamage(me, s);
            }
            s.lastTimeUseThisSkill = now;
            lastStepMs = now;
        }

        internal static void PaintStatus(mGraphics g)
        {
            if ((!IsRunning && !IsWaitingForKeyBind) || string.IsNullOrEmpty(statusText))
                return;
            int w = mFont.tahoma_7_yellow.getWidth(statusText) + 16;
            int x = (GameCanvas.w - w) / 2;
            int y = GameCanvas.h - 74;
            g.setColor(0x0B1220, 0.85f);
            g.fillRect(x, y, w, 18);
            g.setColor(IsWaitingForKeyBind ? 0x38BDF8 : 0xF59E0B, 0.9f);
            g.drawRect(x, y, w, 18);
            mFont.tahoma_7_yellow.drawString(g, statusText, GameCanvas.w / 2, y + 3, mFont.CENTER);
        }

        private static long ComputeEffectiveDmg(Char me, Char boss, Skill s)
        {
            long rawMin = AutoKsBoss.EstimateRawSkillDamage(me, s);
            long def = calibratedDef >= 0L ? calibratedDef : AutoKsBoss.EstimateBossDefense(boss, rawMin);
            long eff = Math.Max(1L, rawMin - def);
            if (calibratedHitCap > 0L && eff > calibratedHitCap)
                eff = calibratedHitCap;
            return eff;
        }

        private static bool IsSkillReady(Char me, Skill s, long now)
        {
            if (s == null || s.template == null) return false;
            if (s.template.maxPoint > 0 && s.point <= 0) return false;
            if (s.paintCanNotUseSkill || !HasEnoughMana(me, s)) return false;
            return now - s.lastTimeUseThisSkill >= s.coolDown;
        }

        private static bool HasEnoughMana(Char me, Skill skill)
        {
            if (skill.template.manaUseType == 1)
                return (long)me.cMP >= (long)me.cMPFull * skill.manaUse / 100L;
            if (skill.template.manaUseType == 2)
                return me.cMP > 0;
            return me.cMP >= skill.manaUse;
        }

        private static bool IsSelfBuffSkill(sbyte id) =>
            id == 6 || id == 8 || id == 12 || id == 13 || id == 19 || id == 21;

        private static bool IsAttackSkill(sbyte id) =>
            id == 0 || id == 1 || id == 2 || id == 3 || id == 4 || id == 5 || id == 9 || id == 10 || id == 11 || id == 17;

        private static bool IsMeleeSkill(sbyte id) =>
            id == 0 || id == 2 || id == 4 || id == 9 || id == 17;

        private static Skill FindSkillById(Char me, sbyte id)
        {
            if (me == null || me.vSkillFight == null) return null;
            for (int i = 0; i < me.vSkillFight.size(); i++)
            {
                Skill s = me.vSkillFight.elementAt(i) as Skill;
                if (s != null && s.template != null && s.template.id == id)
                    return s;
            }
            return null;
        }

        private static int FindBagIndex(Item[] bag, short templateId)
        {
            if (bag == null) return -1;
            for (int i = 0; i < bag.Length; i++)
            {
                Item it = bag[i];
                if (it != null && it.template != null && it.template.id == templateId && it.quantity > 0)
                    return i;
            }
            return -1;
        }

        private static Char FindCharById(int charId)
        {
            if (GameScr.vCharInMap == null) return null;
            for (int i = 0; i < GameScr.vCharInMap.size(); i++)
            {
                Char c = GameScr.vCharInMap.elementAt(i) as Char;
                if (c != null && c.charID == charId)
                    return c;
            }
            return null;
        }

        private static Char FindTargetBoss(Char me)
        {
            if (me != null && Boss.IsBossChar(me.charFocus) && !me.charFocus.IsCharDead())
                return me.charFocus;
            if (GameScr.vCharInMap == null) return null;
            Char lowest = null;
            for (int i = 0; i < GameScr.vCharInMap.size(); i++)
            {
                Char c = GameScr.vCharInMap.elementAt(i) as Char;
                if (!Boss.IsBossChar(c) || c.IsCharDead()) continue;
                if (lowest == null || c.cHP < lowest.cHP)
                    lowest = c;
            }
            return lowest;
        }
    }
}
#endif
