#if ENABLE_BOSS_COMBO || !PROD_BUILD
using System;
using System.Collections.Generic;
using Mod.ModHelper.Menu;
using Mod.ModMenu;
using UnityEngine;

namespace Mod.Auto
{
    /// <summary>
    /// Persistent 1-button ARMED Boss-Kill &amp; Guaranteed-KS Combo Engine.
    /// Configure your combo sequence once, press the hotkey (or "Bật KS") even before a Boss spawns,
    /// and it stays armed across zones/deaths/bosses: auto-buffs Cuồng nộ, auto-closes distance,
    /// calibrates live armor / per-hit cap / progressive HP cap / HP drain velocity,
    /// reserves finishers inside the KS window (with anti-stall solo chip), and unleashes a
    /// 25ms lethal combo burst to guarantee the final kill.
    /// </summary>
    internal static class BossComboMacro
    {
        private const int DEFAULT_DELAY_MS = 90;
        private const int LETHAL_BURST_DELAY_MS = 25;
        private const int MAX_COMBO_STEPS = 8;
        private const long SHIELD_CHECK_MS = 160L;
        private const long SOLO_CHIP_IDLE_MS = 1100L;
        private const short ITEM_CUONG_NO_T1 = 381;
        private const short ITEM_CUONG_NO_T2 = 1150;
        private const short ICON_CUONG_NO_T1 = 2754;
        private const short ICON_CUONG_NO_T2 = 10716;

        internal static readonly List<sbyte> ComboSkillIds = new List<sbyte>();
        internal static bool IsRunning { get; private set; }
        internal static bool IsEngagingBoss => IsRunning && trackedBossId != int.MinValue;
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
        private static bool isProgressiveCap;
        private static long hpSampleMs;
        private static int hpSampleVal = -1;
        private static double hpDrainPerSec;
        private static long lastHpDropMs;
        private static long lastStepMs;
        private static long lastBuffAttemptMs;
        private static long lastBeanMs;
        private static int stepIndex;
        private static int statusLevel; // 0=watch, 1=combat, 2=hold-ks, 3=lethal-burst, 4=shield
        private static string statusText = "";
        private static string cachedStatusText = "";
        private static int cachedStatusWidth;
        private static int cachedStatusZoom = -1;
        private static int cacheStatusBossId = int.MinValue;
        private static int cacheStatusBossHp = -1;
        private static long cacheStatusBurst = -1L;
        private static int cacheStatusKind = -1;
        private static int cacheStatusStep = -1;
        private static KeyCode[] cachedBindableKeys;

        private static readonly MyVector emptyMobVec = new MyVector();
        private static readonly MyVector emptyCharVec = new MyVector();
        private static readonly MyVector targetCharVec = new MyVector();

        private static KeyCode[] GetBindableKeys()
        {
            if (cachedBindableKeys != null)
                return cachedBindableKeys;
            Array all = Enum.GetValues(typeof(KeyCode));
            List<KeyCode> list = new List<KeyCode>(64);
            for (int i = 0; i < all.Length; i++)
            {
                KeyCode kc = (KeyCode)all.GetValue(i);
                if (IsBindableKey(kc))
                    list.Add(kc);
            }
            cachedBindableKeys = list.ToArray();
            return cachedBindableKeys;
        }

        internal static void EnsurePrefsLoaded()
        {
            if (!prefsLoaded)
            {
                prefsLoaded = true;
                string keyStr = Rms.loadRMSString("boss_combo_keycode");
                if (!string.IsNullOrEmpty(keyStr) && Enum.TryParse(keyStr, true, out KeyCode kc) && IsBindableKey(kc))
                    HotkeyCode = kc;
                int delay = Rms.loadRMSInt("boss_combo_delay");
                if (delay >= 50 && delay <= 1000)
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
            if (me.cgender == 0)      // Trái Đất: TDHS, DCTT, Thôi miên, Kamejoko, Kaioken, Đấm Dragon
                order = new sbyte[] { 6, 20, 22, 1, 9, 0 };
            else if (me.cgender == 1) // Namếc: Socola, Đẻ trứng, Liên hoàn, Masenko, Đấm Demon
                order = new sbyte[] { 18, 12, 17, 3, 2 };
            else                      // Xayda: Biến khỉ, Huýt sáo, Trói, Antomic, Đấm Galick
                order = new sbyte[] { 13, 21, 23, 5, 4 };

            for (int i = 0; i < order.Length && ComboSkillIds.Count < 5; i++)
            {
                Skill s = FindSkillById(me, order[i]);
                if (s != null && s.template != null && (s.template.maxPoint == 0 || s.point > 0))
                    ComboSkillIds.Add(order[i]);
            }
            if (ComboSkillIds.Count == 0)
            {
                for (int i = 0; i < me.vSkillFight.size() && ComboSkillIds.Count < 4; i++)
                {
                    Skill s = me.vSkillFight.elementAt(i) as Skill;
                    if (s != null && s.template != null && (s.template.maxPoint == 0 || s.point > 0)
                        && s.template.id != 10 && s.template.id != 11 && s.template.id != 14)
                        ComboSkillIds.Add(s.template.id);
                }
            }
            SavePrefs();
            if (!silent && GameScr.info1 != null)
                GameScr.info1.addInfo("Đã nạp Combo gợi ý (" + ComboSkillIds.Count + " skill)!", 0);
        }

        internal static void AddSkillToCombo(sbyte skillId)
        {
            EnsurePrefsLoaded();
            if (ComboSkillIds.Count >= MAX_COMBO_STEPS)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Combo Boss tối đa " + MAX_COMBO_STEPS + " bước!", 0);
                return;
            }
            ComboSkillIds.Add(skillId);
            SavePrefs();
        }

        internal static void RemoveSkillAt(int index)
        {
            EnsurePrefsLoaded();
            if (index >= 0 && index < ComboSkillIds.Count)
            {
                ComboSkillIds.RemoveAt(index);
                SavePrefs();
            }
        }

        internal static void ClearCombo()
        {
            EnsurePrefsLoaded();
            ComboSkillIds.Clear();
            SavePrefs();
        }

        internal static void AdjustDelay(int deltaMs)
        {
            EnsurePrefsLoaded();
            StepDelayMs = Math.Max(50, Math.Min(1000, StepDelayMs + deltaMs));
            SavePrefs();
        }

        internal static string GetSkillShortName(Char me, sbyte skillId)
        {
            Skill s = me != null ? FindSkillById(me, skillId) : null;
            if (s != null && s.template != null && !string.IsNullOrEmpty(s.template.name))
                return s.template.name;
            return "Skill #" + skillId;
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
                KeyCode[] keys = GetBindableKeys();
                for (int i = 0; i < keys.Length; i++)
                {
                    KeyCode kc = keys[i];
                    if (Input.GetKeyDown(kc))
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

        internal static void ResetBossTracking()
        {
            trackedBossId = int.MinValue;
            trackedMapId = int.MinValue;
            trackedBossName = "";
            lastBossHp = -1;
            lastHitAtMs = 0L;
            lastHitRawDmg = 0L;
            calibratedDef = -1L;
            calibratedHitCap = -1L;
            isProgressiveCap = false;
            hpSampleMs = 0L;
            hpSampleVal = -1;
            hpDrainPerSec = 0.0;
            lastHpDropMs = 0L;
            stepIndex = 0;
            cacheStatusKind = -1;
            cacheStatusBossId = int.MinValue;
            cacheStatusBossHp = -1;
            cacheStatusBurst = -1L;
            cacheStatusStep = -1;
        }

        internal static void ToggleRun()
        {
            if (IsRunning)
                Stop("Combo KS Boss: Đã TẮT!");
            else
                Start();
        }

        internal static void Stop(string msg = null)
        {
            IsRunning = false;
            ResetBossTracking();
            statusLevel = 0;
            statusText = "";
            if (!string.IsNullOrEmpty(msg) && GameScr.info1 != null)
                GameScr.info1.addInfo(msg, 0);
        }

        internal static void Start()
        {
            EnsurePrefsLoaded();
            Char me = Char.myCharz();
            if (me != null && ComboSkillIds.Count == 0)
                LoadSmartPreset(true);

            IsRunning = true;
            ResetBossTracking();
            lastStepMs = 0L;

            Char boss = (me != null && !me.IsCharDead()) ? FindTargetBoss(me) : null;
            if (boss != null)
            {
                LockOntoBoss(me, boss, mSystem.currentTimeMillis());
                statusLevel = 1;
                statusText = "COMBO KS [" + GetHotkeyLabel() + "] → " + boss.cName;
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Đã BẬT Combo KS Boss [" + GetHotkeyLabel() + "] → " + boss.cName, 0);
            }
            else
            {
                statusLevel = 0;
                statusText = "COMBO KS [" + GetHotkeyLabel() + "]: Đang canh Boss trong khu...";
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Đã BẬT Combo KS Boss [" + GetHotkeyLabel() + "] — Tự động xả combo & KS khi gặp Boss!", 0);
            }
        }

        private static void LockOntoBoss(Char me, Char boss, long now)
        {
            trackedBossId = boss.charID;
            trackedMapId = TileMap.mapID;
            trackedBossName = boss.cName;
            lastBossHp = boss.cHP;
            lastHitAtMs = 0L;
            lastHitRawDmg = 0L;
            calibratedDef = -1L;
            calibratedHitCap = -1L;
            isProgressiveCap = false;
            hpSampleMs = now;
            hpSampleVal = boss.cHP;
            hpDrainPerSec = 0.0;
            lastHpDropMs = now;
            stepIndex = 0;
            if (me != null)
            {
                me.charFocus = boss;
                me.mobFocus = null;
            }
        }

        internal static string GetEstimatedBurstLabel()
        {
            EnsurePrefsLoaded();
            Char me = Char.myCharz();
            if (me == null || ComboSkillIds.Count == 0)
                return "Chưa chọn skill Combo";
            long total = 0L;
            uint seenMask = 0u;
            bool nextCrit = false;
            for (int i = 0; i < ComboSkillIds.Count; i++)
            {
                sbyte id = ComboSkillIds[i];
                if (id < 0 || id >= 32) continue;
                uint bit = 1u << id;
                if ((seenMask & bit) != 0u) continue;
                Skill s = FindSkillById(me, id);
                if (s == null || s.template == null || (s.template.maxPoint > 0 && s.point <= 0)) continue;
                if (!IsAttackSkill(id) && !IsNewSkill(id)) continue;
                seenMask |= bit;
                long raw = AutoKsBoss.EstimateRawSkillDamage(me, s);
                if (nextCrit && me.cCriticalFull < 100)
                {
                    raw *= 2L;
                    nextCrit = false;
                }
                total += raw;
                if (id == 20) nextCrit = true;
            }
            if (total <= 0L)
                return "Combo chưa có chiêu gây sát thương";
            return "Ước tính 1 lượt Combo: ~" + Utils.FormatWithSIPrefix(total) + " dmg";
        }

        internal static void Update()
        {
            EnsurePrefsLoaded();
            if (!IsRunning)
                return;
            if (Session_ME.gI() == null || !Session_ME.gI().isConnected())
            {
                ResetBossTracking();
                loadedSeqCharId = int.MinValue;
                statusLevel = 0;
                statusText = "";
                return;
            }
            if (!(GameCanvas.currentScreen is GameScr) || Char.isLoadingMap || Char.ischangingMap)
                return;

            Char me = Char.myCharz();
            if (me == null || me.IsCharDead())
            {
                if (trackedBossId != int.MinValue)
                    ResetBossTracking();
                statusLevel = 0;
                statusText = "COMBO KS [" + GetHotkeyLabel() + "]: Chờ hồi sinh...";
                return;
            }
            // H13: never interrupt active charge/transform states
            if (me.isFlyAndCharge || me.isStandAndCharge || me.isUseSkillAfterCharge || me.isLockMove || me.isWaitMonkey)
                return;

            if (trackedMapId != int.MinValue && TileMap.mapID != trackedMapId)
                ResetBossTracking();

            long now = mSystem.currentTimeMillis();
            Char boss = (trackedBossId != int.MinValue) ? FindCharById(trackedBossId) : null;
            if (boss == null || boss.IsCharDead())
            {
                string prevDiedName = trackedBossName;
                if (trackedBossId != int.MinValue)
                {
                    ResetBossTracking();
                    if (!string.IsNullOrEmpty(prevDiedName) && GameScr.info1 != null)
                        GameScr.info1.addInfo("Combo KS: Đã xong " + prevDiedName + " — tiếp tục canh Boss!", 0);
                }
                boss = FindTargetBoss(me);
                if (boss == null)
                {
                    statusLevel = 0;
                    statusText = "COMBO KS [" + GetHotkeyLabel() + "]: Đang canh Boss trong khu...";
                    return;
                }
                LockOntoBoss(me, boss, now);
            }

            // Live calibration of armor, per-hit cap, progressive HP cap, and HP drain velocity
            if (lastBossHp > 0 && boss.cHP > lastBossHp + (boss.cHPFull > 0 ? boss.cHPFull / 5 : 10000))
            {
                // Boss healed significantly (phase change) — reset live calibration & drain velocity
                calibratedDef = -1L;
                calibratedHitCap = -1L;
                isProgressiveCap = false;
                lastHitAtMs = 0L;
                hpDrainPerSec = 0.0;
                hpSampleMs = now;
                hpSampleVal = boss.cHP;
            }
            else if (lastBossHp > boss.cHP && boss.cHP > 0)
            {
                long hpDrop = (long)lastBossHp - boss.cHP;
                lastHpDropMs = now;
                if (hpSampleVal <= 0 || hpSampleMs <= 0L)
                {
                    hpSampleVal = lastBossHp;
                    hpSampleMs = now;
                }
                else if (now - hpSampleMs >= 250L)
                {
                    double dtMs = Math.Max(1L, now - hpSampleMs);
                    double rate = (hpSampleVal - boss.cHP) * 1000.0 / dtMs;
                    hpDrainPerSec = rate > 0.0 ? (hpDrainPerSec * 0.4 + rate * 0.6) : hpDrainPerSec * 0.5;
                    hpSampleMs = now;
                    hpSampleVal = boss.cHP;
                }
                if (lastHitAtMs > 0L && now - lastHitAtMs <= 450L && lastHitRawDmg > 0L)
                {
                    long progEst = boss.cHPFull > 0 ? CalcProgressiveCap(lastBossHp, boss.cHPFull) : 0L;
                    if (progEst > 0L && hpDrop * 2L < lastHitRawDmg && Math.Abs(hpDrop - progEst) <= Math.Max(50L, progEst / 5L))
                        isProgressiveCap = true;
                    if (boss.cHPFull > 0 && hpDrop > 0L && hpDrop <= boss.cHPFull / 5L && hpDrop * 2L < lastHitRawDmg)
                        calibratedHitCap = (calibratedHitCap <= 0L) ? hpDrop : Math.Min(calibratedHitCap, hpDrop);
                    else if (lastHitRawDmg > hpDrop)
                        calibratedDef = (calibratedDef < 0L) ? (lastHitRawDmg - hpDrop) : Math.Max(calibratedDef, lastHitRawDmg - hpDrop);
                    lastHitAtMs = 0L;
                }
            }
            else if (now - lastHpDropMs > 900L && hpDrainPerSec > 0.0)
            {
                hpDrainPerSec = 0.0;
                hpSampleMs = now;
                hpSampleVal = boss.cHP;
            }
            lastBossHp = boss.cHP;

            // Keep locked on Boss
            me.charFocus = boss;
            me.mobFocus = null;

            // Auto-bean when HP <= 25%
            if (me.cHPFull > 0 && me.cHP <= me.cHPFull / 4 && now - lastBeanMs >= 1200L)
            {
                lastBeanMs = now;
                GameScr.gI().doUseHP();
            }

            // Optional Cuồng nộ (#1150 / #381)
            if (AutoCuongNo && now - lastBuffAttemptMs > 3000L && !ItemTime.isExistItem(ICON_CUONG_NO_T1) && !ItemTime.isExistItem(ICON_CUONG_NO_T2))
            {
                lastBuffAttemptMs = now;
                int cnIdx = FindBagIndex(me.arrItemBag, ITEM_CUONG_NO_T2);
                if (cnIdx < 0) cnIdx = FindBagIndex(me.arrItemBag, ITEM_CUONG_NO_T1);
                if (cnIdx >= 0)
                    Service.gI().useItem(0, 1, (sbyte)cnIdx, -1);
            }

            EstimateComboPower(me, boss, now, out Skill bestOneHitSkill, out long bestOneHitDmg, out long comboBurstDmg, out long refBurstDmg);

            // Phase 1: Boss Shield — pre-position close & hold all skills
            if (boss.protectEff)
            {
                EnsureCloseToBoss(me, boss, 36);
                if (now - lastStepMs >= SHIELD_CHECK_MS)
                {
                    lastStepMs = now;
                    statusLevel = 4;
                    long shieldBurst = refBurstDmg > 0L ? refBurstDmg : bestOneHitDmg;
                    if (cacheStatusKind != 4 || cacheStatusBossId != boss.charID || cacheStatusBurst != shieldBurst)
                    {
                        cacheStatusKind = 4;
                        cacheStatusBossId = boss.charID;
                        cacheStatusBurst = shieldBurst;
                        statusText = "Chờ khiên tắt: " + boss.cName + " | Burst " + Utils.FormatWithSIPrefix(shieldBurst);
                    }
                }
                return;
            }

            // Phase 2: Zero-Latency Lethal KS Burst
            long leadHp = (hpDrainPerSec > 0.0 && bestOneHitDmg > 0L)
                ? Math.Min(bestOneHitDmg * 6L / 10L, (long)(hpDrainPerSec * 0.16))
                : 0L;
            bool lethalNow = (comboBurstDmg > 0L && boss.cHP <= comboBurstDmg)
                || (bestOneHitDmg > 0L && (long)boss.cHP - leadHp <= bestOneHitDmg);

            if (lethalNow)
            {
                if (now - lastStepMs < LETHAL_BURST_DELAY_MS)
                    return;
                EnsureCloseToBoss(me, boss, 36);

                Skill lethalSkill = null;
                if (bestOneHitSkill != null && boss.cHP <= bestOneHitDmg)
                {
                    lethalSkill = bestOneHitSkill;
                }
                else
                {
                    long bestLethalDmg = -1L;
                    for (int i = 0; i < ComboSkillIds.Count; i++)
                    {
                        sbyte sid = ComboSkillIds[i];
                        if (!IsAttackSkill(sid) && !IsNewSkill(sid)) continue;
                        Skill s = FindSkillById(me, sid);
                        if (s == null || !IsSkillReady(me, s, now)) continue;
                        long effDmg = ComputeEffectiveDmg(me, boss, s, false);
                        if (effDmg > bestLethalDmg)
                        {
                            bestLethalDmg = effDmg;
                            lethalSkill = s;
                        }
                    }
                    if (lethalSkill == null)
                        lethalSkill = bestOneHitSkill;
                }
                if (lethalSkill != null)
                {
                    CastSkillOnBoss(me, boss, lethalSkill, now, true);
                    statusLevel = 3;
                    if (cacheStatusKind != 3 || cacheStatusBossId != boss.charID || cacheStatusBossHp != boss.cHP)
                    {
                        cacheStatusKind = 3;
                        cacheStatusBossId = boss.charID;
                        cacheStatusBossHp = boss.cHP;
                        statusText = "★ KS KẾT LIỄU: " + boss.cName + " | HP " + Utils.FormatWithSIPrefix(boss.cHP) + " ★";
                    }
                    return;
                }
            }

            // Phase 3: Smart KS Hold & Reserve Window (<= 2.5x full combo burst)
            if (SmartKsFinish && refBurstDmg > 0L && boss.cHP <= refBurstDmg * 5L / 2L)
            {
                EnsureCloseToBoss(me, boss, 36);
                statusLevel = 2;
                long holdBurst = comboBurstDmg > 0L ? comboBurstDmg : refBurstDmg;
                if (cacheStatusKind != 2 || cacheStatusBossId != boss.charID || cacheStatusBossHp != boss.cHP || cacheStatusBurst != holdBurst)
                {
                    cacheStatusKind = 2;
                    cacheStatusBossId = boss.charID;
                    cacheStatusBossHp = boss.cHP;
                    cacheStatusBurst = holdBurst;
                    statusText = "CANH KS [" + GetHotkeyLabel() + "]: " + boss.cName
                        + " | HP " + Utils.FormatWithSIPrefix(boss.cHP)
                        + " / Burst " + Utils.FormatWithSIPrefix(holdBurst);
                }

                // Pop configured pre-finish buffs now so they are active before Phase 2
                for (int i = 0; i < ComboSkillIds.Count; i++)
                {
                    sbyte sid = ComboSkillIds[i];
                    if (sid != 13 && sid != 21 && sid != 6 && sid != 19) continue;
                    if ((sid == 13 && me.isMonkey != 0) || (sid == 19 && me.protectEff)) continue;
                    Skill buff = FindSkillById(me, sid);
                    if (buff != null && IsSkillReady(me, buff, now))
                    {
                        if (now - lastStepMs >= StepDelayMs)
                            CastSkillOnBoss(me, boss, buff, now, false);
                        return;
                    }
                }

                // Anti-stall solo chip if nobody else is lowering Boss HP
                if (now - lastHpDropMs >= SOLO_CHIP_IDLE_MS && now - lastStepMs >= Math.Max(220, StepDelayMs))
                {
                    Skill chip = FindWeakestReadyAttack(me, boss, bestOneHitSkill);
                    if (chip != null)
                        CastSkillOnBoss(me, boss, chip, now, false);
                }
                return;
            }

            if (now - lastStepMs < StepDelayMs)
                return;

            // Phase 4: Normal Combo Sequence (Boss HP > 2.5x combo burst)
            statusLevel = 1;
            int count = ComboSkillIds.Count;
            for (int k = 0; k < count; k++)
            {
                int idx = (stepIndex + k) % count;
                Skill s = FindSkillById(me, ComboSkillIds[idx]);
                if (s == null || s.template == null)
                    continue;
                if (s.template.maxPoint > 0 && s.point <= 0)
                    continue;
                // H13: never fire 3-packet charge/self-destruct skills via single packet
                if (s.template.id == 10 || s.template.id == 11 || s.template.id == 14)
                    continue;
                if (s.template.id == 9 && me.cHP <= me.cHPFull / 10)
                    continue;
                // Skip redundant active self-buffs
                if ((s.template.id == 13 && me.isMonkey != 0)
                    || (s.template.id == 19 && me.protectEff)
                    || (s.template.id == 8 && me.isCharge))
                    continue;
                if (s.paintCanNotUseSkill || now - s.lastTimeUseThisSkill < s.coolDown + 15L)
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
                if (cacheStatusKind != 1 || cacheStatusStep != idx)
                {
                    cacheStatusKind = 1;
                    cacheStatusStep = idx;
                    statusText = "Combo [" + (idx + 1) + "/" + count + "]: " + s.template.name;
                }
                return;
            }

            // Fallback: cast any ready attack skill while combo skills cool down
            if (bestOneHitSkill != null)
            {
                CastSkillOnBoss(me, boss, bestOneHitSkill, now, false);
                if (cacheStatusKind != 5 || cacheStatusStep != bestOneHitSkill.template.id)
                {
                    cacheStatusKind = 5;
                    cacheStatusStep = bestOneHitSkill.template.id;
                    statusText = "Spam chờ hồi chiêu: " + bestOneHitSkill.template.name;
                }
            }
        }

        private static void EnsureCloseToBoss(Char me, Char boss, int maxDist)
        {
            if (!AutoTeleToBoss || me == null || boss == null)
                return;
            if (Res.distance(me.cx, me.cy, boss.cx, boss.cy) > maxDist)
            {
                int tx = boss.cx + (me.cx <= boss.cx ? -24 : 24);
                tx = Math.Max(24, Math.Min(Math.Max(24, TileMap.pxw - 24), tx));
                int ty = boss.cy;
                if (!boss.isFly)
                {
                    int gy = Utils.GetYGroundNear(tx, boss.cy);
                    if (gy > 0 && gy < TileMap.pxh)
                        ty = gy;
                }
                ty = Math.Max(24, Math.Min(Math.Max(24, TileMap.pxh - 24), ty));
                if (Math.Abs(me.cx - tx) > 24 || Math.Abs(me.cy - ty) > 18)
                {
                    me.currentMovePoint = null;
                    Utils.TeleportMyChar(tx, ty);
                }
            }
            me.cdir = (boss.cx >= me.cx) ? 1 : -1;
        }

        private static void EstimateComboPower(Char me, Char boss, long now, out Skill bestOneHitSkill, out long bestOneHitDmg, out long comboBurstDmg, out long refBurstDmg)
        {
            bestOneHitSkill = null;
            bestOneHitDmg = 0L;
            comboBurstDmg = 0L;
            refBurstDmg = 0L;

            uint seenReady = 0u;
            uint seenRef = 0u;
            bool nextReadyCrit = false;
            bool nextRefCrit = false;

            for (int i = 0; i < ComboSkillIds.Count; i++)
            {
                sbyte sid = ComboSkillIds[i];
                if (sid < 0 || sid >= 32 || (!IsAttackSkill(sid) && !IsNewSkill(sid))) continue;
                Skill s = FindSkillById(me, sid);
                if (s == null || s.template == null || (s.template.maxPoint > 0 && s.point <= 0)) continue;
                uint bit = 1u << sid;
                if ((seenRef & bit) == 0u)
                {
                    seenRef |= bit;
                    long effRef = ComputeEffectiveDmg(me, boss, s, nextRefCrit);
                    if (nextRefCrit && me.cCriticalFull < 100) nextRefCrit = false;
                    refBurstDmg += effRef;
                    if (sid == 20) nextRefCrit = true;
                }
                if ((seenReady & bit) == 0u && IsSkillReady(me, s, now))
                {
                    seenReady |= bit;
                    long eff = ComputeEffectiveDmg(me, boss, s, nextReadyCrit);
                    if (nextReadyCrit && me.cCriticalFull < 100) nextReadyCrit = false;
                    comboBurstDmg += eff;
                    if (eff > bestOneHitDmg)
                    {
                        bestOneHitDmg = eff;
                        bestOneHitSkill = s;
                    }
                    if (sid == 20) nextReadyCrit = true;
                }
            }

            if (bestOneHitSkill == null && me.vSkillFight != null)
            {
                for (int i = 0; i < me.vSkillFight.size(); i++)
                {
                    Skill s = me.vSkillFight.elementAt(i) as Skill;
                    if (s == null || s.template == null || (!IsAttackSkill(s.template.id) && !IsNewSkill(s.template.id)) || !IsSkillReady(me, s, now))
                        continue;
                    long eff = ComputeEffectiveDmg(me, boss, s, false);
                    if (eff > bestOneHitDmg)
                    {
                        bestOneHitDmg = eff;
                        bestOneHitSkill = s;
                    }
                }
            }
            if (refBurstDmg <= 0L)
                refBurstDmg = bestOneHitDmg;
        }

        private static Skill FindWeakestReadyAttack(Char me, Char boss, Skill reserveBest)
        {
            if (me == null || me.vSkillFight == null) return null;
            Skill weakest = null;
            long weakestDmg = long.MaxValue;
            long now = mSystem.currentTimeMillis();
            for (int i = 0; i < me.vSkillFight.size(); i++)
            {
                Skill s = me.vSkillFight.elementAt(i) as Skill;
                if (s == null || s.template == null || (!IsAttackSkill(s.template.id) && !IsNewSkill(s.template.id)) || !IsSkillReady(me, s, now))
                    continue;
                if (reserveBest != null && s.template.id == reserveBest.template.id)
                    continue;
                long eff = ComputeEffectiveDmg(me, boss, s, false);
                if (eff < weakestDmg)
                {
                    weakestDmg = eff;
                    weakest = s;
                }
            }
            return weakest ?? reserveBest;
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
                    if (!boss.isFly)
                    {
                        int gy = Utils.GetYGroundNear(tx, boss.cy);
                        if (gy > 0 && gy < TileMap.pxh)
                            ty = gy;
                    }
                    if (Math.Abs(me.cx - tx) > 24 || Math.Abs(me.cy - ty) > 18)
                    {
                        me.currentMovePoint = null;
                        Utils.TeleportMyChar(tx, ty);
                    }
                    me.cdir = (boss.cx >= me.cx) ? 1 : -1;
                }
            }

            if (me.myskill != s)
            {
                Service.gI().selectSkill(s.template.id);
                me.myskill = s;
            }
            if (!selfBuff)
                me.cdir = (boss.cx >= me.cx) ? 1 : -1;
            if (selfBuff)
            {
                sbyte sub;
                switch (s.template.id)
                {
                    case 6: sub = 0; break;  // Thái dương hạ san
                    case 8: sub = 1; break;  // Tái tạo năng lượng
                    case 12: sub = 8; break; // Đẻ trứng
                    case 13: sub = 6; break; // Biến khỉ
                    case 19: sub = 9; break; // Khiên năng lượng
                    case 21: sub = 10; break;// Huýt sáo
                    default: sub = -1; break;
                }
                if (sub >= 0)
                    Service.gI().skill_not_focus(sub);
                else
                    Service.gI().sendPlayerAttack(emptyMobVec, emptyCharVec, -1);
            }
            else if (IsNewSkill(s.template.id))
            {
                Service.gI().new_skill_not_focus(s.template.id, (sbyte)me.cdir, (short)boss.cx, (short)boss.cy);
                lastHitAtMs = now;
                lastHitRawDmg = AutoKsBoss.EstimateRawSkillDamage(me, s);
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
            if (cachedStatusText != statusText || cachedStatusZoom != mGraphics.zoomLevel)
            {
                cachedStatusText = statusText;
                cachedStatusZoom = mGraphics.zoomLevel;
                cachedStatusWidth = mFont.tahoma_7_yellow.getWidth(statusText) + 16;
            }
            int w = cachedStatusWidth;
            int x = (GameCanvas.w - w) / 2;
            int y = GameCanvas.h - 74;
            g.setColor(0x0B1220, 0.88f);
            g.fillRect(x, y, w, 18);
            int borderColor;
            mFont font;
            if (IsWaitingForKeyBind || statusLevel == 0)
            {
                borderColor = 0x38BDF8;
                font = mFont.tahoma_7_white;
            }
            else if (statusLevel == 3)
            {
                borderColor = 0xEF4444;
                font = mFont.tahoma_7b_red;
            }
            else if (statusLevel == 2 || statusLevel == 4)
            {
                borderColor = 0xF59E0B;
                font = mFont.tahoma_7_yellow;
            }
            else
            {
                borderColor = 0x22C55E;
                font = mFont.tahoma_7b_green2;
            }
            g.setColor(borderColor, 0.95f);
            g.drawRect(x, y, w, 18);
            font.drawString(g, statusText, GameCanvas.w / 2, y + 3, mFont.CENTER);
        }

        private static long CalcProgressiveCap(long curHp, long maxHp)
        {
            if (curHp <= 0L || maxHp <= 0L) return 1L;
            long clamped = Math.Min(curHp, maxHp);
            long pctPermille = 15L + (35L * clamped) / maxHp;
            long prog = (clamped * pctPermille) / 1000L;
            long floor = Math.Max(1L, maxHp / 300L);
            return Math.Min(clamped, Math.Min((long)int.MaxValue, Math.Max(floor, prog)));
        }

        private static long ComputeEffectiveDmg(Char me, Char boss, Skill s, bool forceGuaranteedCrit = false)
        {
            long rawMin = AutoKsBoss.EstimateRawSkillDamage(me, s);
            if (forceGuaranteedCrit && me.cCriticalFull < 100)
                rawMin *= 2L;
            long def = calibratedDef >= 0L ? calibratedDef : AutoKsBoss.EstimateBossDefense(boss, rawMin);
            long eff = Math.Max(1L, rawMin - def);
            if (calibratedHitCap > 0L && eff > calibratedHitCap)
                eff = calibratedHitCap;
            if (isProgressiveCap && boss != null && boss.cHPFull > 0)
            {
                long progCap = CalcProgressiveCap(boss.cHP, boss.cHPFull);
                if (eff > progCap)
                    eff = progCap;
            }
            return eff;
        }

        private static bool IsSkillReady(Char me, Skill s, long now)
        {
            if (s == null || s.template == null) return false;
            if (s.template.maxPoint > 0 && s.point <= 0) return false;
            if (s.template.id == 9 && me.cHP <= me.cHPFull / 10) return false;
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

        private static bool IsNewSkill(sbyte id) =>
            id == 24 || id == 25 || id == 26;

        private static bool IsSelfBuffSkill(sbyte id) =>
            id == 6 || id == 8 || id == 12 || id == 13 || id == 19 || id == 21;

        private static bool IsAttackSkill(sbyte id) =>
            id == 0 || id == 1 || id == 2 || id == 3 || id == 4 || id == 5 || id == 9 || id == 17 || id == 20
            || id == 27 || id == 28 || id == 32 || id == 34 || id == 35
            || id == 36 || id == 37 || id == 39 || id == 40 || id == 41 || id == 43 || id == 44;

        private static bool IsMeleeSkill(sbyte id) =>
            id == 0 || id == 2 || id == 4 || id == 9 || id == 17 || id == 27 || id == 36;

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
