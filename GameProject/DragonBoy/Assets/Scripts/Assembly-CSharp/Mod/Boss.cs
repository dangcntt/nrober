using Mod.Graphics;
using Mod.ModHelper.CommandMod.Hotkey;
using Mod.Xmap;
using System;
using System.Collections.Generic;
using System.Linq;
using System.Text.RegularExpressions;
using UnityEngine;

namespace Mod
{
    public class Boss
    {
        public string name;

        public string map;

        public int mapId;

        public int zoneId = -1;

        public DateTime AppearTime;

        public bool isDied;

        public bool isLiveSpawn;

        public string killer;

        // Per-row display cache for zero-GC PaintListBosses
        private string cachedPlainLine;
        private string cachedRichLine;
        private int cachedLineWidth;
        private int cachedLineIndex = -1;
        private long cachedLineSec = -1L;
        private int cachedLineMapId = int.MinValue;
        private bool cachedLineDied;
        private bool cachedLineSameMap;
        private bool cachedLineInMap;
        private int cachedLineZoom = -1;
        private string cachedLineKiller;
        private string cachedLineMap;

        private static readonly Regex GinyuRegex = new Regex(
            "(Tiểu đội trưởng|(Captain|Kapten) Ginyu|Số [1-4]|Jeice|Burter|Recoome|Guldo)",
            RegexOptions.Compiled);

        private static bool IsNamekGinyuMap(int id) => id == 79 || id == 82 || id == 83;

        private static void TrimBossList()
        {
            while (listBosses.Count > MAX_BOSS)
            {
                listBosses.RemoveAt(0);
                if (lastBoss > 0) lastBoss--;
                else lastBoss = -1;
            }
        }

        public static List<Boss> listBosses = new List<Boss>();

        public static bool isEnabled;

        public static bool isDrawLine;

        public static bool isAutoFocus;

        [HotkeyCommand('h')]
        internal static void ToggleNotify()
        {
            isEnabled = !isEnabled;
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Thông báo Boss: " + (isEnabled ? "BẬT" : "TẮT"), 0);
        }

        [HotkeyCommand('d')]
        internal static void ToggleAutoFocus()
        {
            isAutoFocus = !isAutoFocus;
            if (GameScr.info1 != null)
                GameScr.info1.addInfo("Tự trỏ mục tiêu Boss: " + (isAutoFocus ? "BẬT" : "TẮT"), 0);
        }

        public static int distanceBetweenLines = 8;

        static int offset = 0;

        public static int x = 15 - 9;

        public static int y = 0;

        static int maxLength = 0;

        static int lastBoss = -1;

        public static bool isCollapsed;

        public static readonly int MAX_BOSS_DISPLAY = 5;

        static readonly int MAX_BOSS = 100;

        static readonly string LIST_BOSS = "Danh sách Boss";

        static GUIStyle collapsedStyle;

        static GUIStyle cachedRowStyle;

        static GUIStyle cachedTitleStyle;

        static int cachedStyleZoom = -1;

        static void EnsureBossStyles()
        {
            if (cachedRowStyle != null && cachedTitleStyle != null && cachedStyleZoom == mGraphics.zoomLevel)
                return;
            cachedStyleZoom = mGraphics.zoomLevel;
            cachedRowStyle = new GUIStyle(GUI.skin.label)
            {
                alignment = TextAnchor.UpperRight,
                fontSize = 6 * mGraphics.zoomLevel,
                fontStyle = FontStyle.Bold,
                richText = true,
            };
            cachedTitleStyle = new GUIStyle(GUI.skin.label)
            {
                fontSize = 7 * mGraphics.zoomLevel,
                fontStyle = FontStyle.Bold,
                alignment = TextAnchor.UpperRight,
                richText = true
            };
            cachedTitleStyle.normal.textColor = Color.white;
        }

        static int listBossWidth = 0;

        static int titleWidth;

        static int cachedTitleZoom = -1;

        static int offsetX;

        static readonly string[] strBossHasBeenKilled = new string[]
        {
            " mọi người đều ngưỡng mộ.",
            " everyone admired.",
            " semua orang mengagumi.",
            " đã đánh bại và nhận được cải trang thành ",
            " killed and receive disguise of ",
            " membunuh Dan menerima disguise ",
            ": Đã tiêu diệt được ",
            ": defeated ",
            ": mengalahkan ",
        };

        Boss(string name, string map)
        {
            this.name = name;
            this.map = map;
            GetMapId(name, map);
            AppearTime = DateTime.Now;
        }

        internal Boss(string name, string map, int mapId, int zoneId)
        {
            this.name = name;
            this.map = map;
            this.mapId = mapId;
            this.zoneId = zoneId;
            AppearTime = DateTime.Now;
        }

        internal static void ClearLiveSpawns()
        {
            if (listBosses == null)
                return;
            for (int i = 0; i < listBosses.Count; i++)
            {
                if (listBosses[i] != null)
                    listBosses[i].isLiveSpawn = false;
            }
        }

        public static void SyncFromServer(List<Boss> snapshot)
        {
            if (snapshot == null)
                return;
            for (int i = 0; i < snapshot.Count; i++)
            {
                Boss incoming = snapshot[i];
                if (incoming == null || string.IsNullOrEmpty(incoming.name))
                    continue;
                Boss existing = null;
                for (int j = listBosses.Count - 1; j >= 0; j--)
                {
                    Boss cur = listBosses[j];
                    if (cur != null && cur.name == incoming.name && cur.mapId == incoming.mapId && !cur.isDied)
                    {
                        existing = cur;
                        break;
                    }
                }
                if (existing != null)
                {
                    existing.map = incoming.map;
                    if (incoming.zoneId >= 0)
                        existing.zoneId = incoming.zoneId;
                    existing.isDied = false;
                    existing.killer = null;
                }
                else
                {
                    listBosses.Add(incoming);
                }
            }
            TrimBossList();
            getScrollBar(out int scrollBarWidth, out _, out _);
            if (listBosses.Count > MAX_BOSS_DISPLAY && offsetX == 0)
                offsetX = scrollBarWidth;
        }

        private static bool IsGinyuMemberName(string n) => !string.IsNullOrEmpty(n) && GinyuRegex.IsMatch(n);

        private void GetMapId(string name, string map)
        {
            mapId = ResolveMapId(name, map);
        }

        private static int ResolveMapId(string name, string map)
        {
            string m = (map ?? "").Trim();
            string n = (name ?? "").Trim();
            if (m.Equals("Vách núi Aru", StringComparison.OrdinalIgnoreCase))
                return 42;
            else if (m.Equals("Vách núi Moori", StringComparison.OrdinalIgnoreCase))
                return 43;
            else if (m.Equals("Rừng đá", StringComparison.OrdinalIgnoreCase))
            {
                if (n.IndexOf("Rambo", StringComparison.OrdinalIgnoreCase) >= 0
                    || n.IndexOf("Kuku", StringComparison.OrdinalIgnoreCase) >= 0
                    || n.IndexOf("Mập", StringComparison.OrdinalIgnoreCase) >= 0
                    || n.IndexOf("Nappa", StringComparison.OrdinalIgnoreCase) >= 0
                    || n.IndexOf("Fide", StringComparison.OrdinalIgnoreCase) >= 0
                    || n.StartsWith("Số ", StringComparison.OrdinalIgnoreCase)
                    || n.StartsWith("Tiểu đội", StringComparison.OrdinalIgnoreCase))
                    return 77;
                else
                    return 36;
            }
            else if (m.Equals("Trạm tàu vũ trụ", StringComparison.OrdinalIgnoreCase))
            {
                if (n.IndexOf("Namek", StringComparison.OrdinalIgnoreCase) >= 0
                    || n.StartsWith("Số ", StringComparison.OrdinalIgnoreCase)
                    || n.StartsWith("Tiểu đội", StringComparison.OrdinalIgnoreCase))
                    return 25;
                else if (n.IndexOf("Bojack", StringComparison.OrdinalIgnoreCase) >= 0
                    || n.StartsWith("Bujin", StringComparison.OrdinalIgnoreCase)
                    || n.StartsWith("Bido", StringComparison.OrdinalIgnoreCase)
                    || n.StartsWith("Zangya", StringComparison.OrdinalIgnoreCase)
                    || n.StartsWith("Kogu", StringComparison.OrdinalIgnoreCase))
                    return 24;
                else
                    return 24;
            }
            else if (m.Equals("Thành phố Santa", StringComparison.OrdinalIgnoreCase))
                return 126;
            else if (m.Equals("Thánh địa Kaio", StringComparison.OrdinalIgnoreCase))
                return 50;
            else if (m.Equals("Đại hội võ thuật", StringComparison.OrdinalIgnoreCase))
                return 52;
            else if (m.Equals("Ngũ Hành Sơn", StringComparison.OrdinalIgnoreCase))
                return 122;
            else if (m.Equals("Vực Băng Ma Giới", StringComparison.OrdinalIgnoreCase))
                return 197;
            else
                return GetMapID(m);
        }

        public static void AddBoss(string chatVip)
        {
            if (string.IsNullOrEmpty(chatVip))
                return;
            string cleaned = chatVip.Trim().TrimStart('!').Trim();
            bool isKillMsg = false;
            for (int k = 0; k < strBossHasBeenKilled.Length; k++)
            {
                if (cleaned.Contains(strBossHasBeenKilled[k]))
                {
                    isKillMsg = true;
                    break;
                }
            }
            if (isKillMsg)
            {
                string work = cleaned;
                for (int k = 0; k < strBossHasBeenKilled.Length; k++)
                    work = work.Replace(strBossHasBeenKilled[k], "|");
                string[] array = work.Split('|');
                if (array.Length < 2)
                    return;
                string killerName = array[0].Trim();
                string bossName = array[1].Trim();
                if (string.IsNullOrEmpty(bossName))
                    return;
                Boss boss = null;
                for (int i = listBosses.Count - 1; i >= 0; i--)
                {
                    Boss b = listBosses[i];
                    if (b == null)
                        continue;
                    if (IsNamekGinyuMap(b.mapId) && IsGinyuMemberName(b.name))
                        continue;
                    if (b.name == bossName && string.IsNullOrEmpty(b.killer))
                    {
                        boss = b;
                        break;
                    }
                }
                if (boss == null)
                {
                    boss = new Boss(bossName, "");
                    listBosses.Add(boss);
                }
                boss.isDied = true;
                boss.killer = killerName;
                TrimBossList();
            }
            else if (cleaned.StartsWith("BOSS ", StringComparison.OrdinalIgnoreCase))
            {
                string work = cleaned.Substring(5).Trim();
                work = work.Replace(" vừa xuất hiện tại ", "|")
                           .Replace(" xuất hiện tại ", "|")
                           .Replace(" appear at ", "|")
                           .Replace(" muncul di ", "|")
                           .Replace(" khu vực ", "|")
                           .Replace(" zone ", "|")
                           .Replace(" zona ", "|");
                string[] array = work.Split('|');
                if (array.Length < 2)
                    return;
                string bossName = array[0].Trim();
                string mapName = array[1].Trim();
                if (string.IsNullOrEmpty(bossName))
                    return;
                // Dedupe duplicate calls from Controller2 + GameScr.chatVip hook within 3s
                for (int i = listBosses.Count - 1; i >= 0; i--)
                {
                    Boss prev = listBosses[i];
                    if (prev != null && !prev.isDied && prev.name == bossName && prev.map == mapName &&
                        (DateTime.Now - prev.AppearTime).TotalSeconds < 3.0)
                    {
                        prev.isLiveSpawn = true;
                        if (array.Length >= 3 && int.TryParse(array[2].Trim(), out int zDup))
                            prev.zoneId = zDup;
                        return;
                    }
                }
                Boss boss = null;
                int mId = ResolveMapId(bossName, mapName);
                bool skipGinyu = IsNamekGinyuMap(mId) && IsGinyuMemberName(bossName);
                if (!skipGinyu)
                {
                    for (int i = listBosses.Count - 1; i >= 0; i--)
                    {
                        Boss b = listBosses[i];
                        if (b != null && string.IsNullOrEmpty(b.map) && b.name == bossName)
                        {
                            boss = b;
                            break;
                        }
                    }
                }
                if (boss == null)
                {
                    boss = new Boss(bossName, mapName);
                    boss.isLiveSpawn = true;
                    listBosses.Add(boss);
                }
                else
                {
                    boss.map = mapName;
                    boss.GetMapId(boss.name, boss.map);
                    boss.isDied = false;
                    boss.isLiveSpawn = true;
                    boss.killer = null;
                    boss.AppearTime = DateTime.Now;
                }
                if (array.Length >= 3 && int.TryParse(array[2].Trim(), out int parsedZone))
                    boss.zoneId = parsedZone;
                TrimBossList();
                getScrollBar(out int scrollBarWidth, out _, out _);
                if (listBosses.Count > MAX_BOSS_DISPLAY && offsetX == 0)
                    offsetX = scrollBarWidth;
            }
        }

        public override string ToString()
        {
            TimeSpan timeSpan = DateTime.Now.Subtract(AppearTime);
            string result = $"{name} - ";
            if (string.IsNullOrEmpty(map))
                result += "chưa biết";
            else
                result += $"{map} [{mapId}]";
            result += " - ";
            if (!isDied)
            {
                int hours = (int)System.Math.Floor((decimal)timeSpan.TotalHours);
                if (hours > 0)
                    result += $"{hours}h";
                if (timeSpan.Minutes > 0)
                    result += $"{timeSpan.Minutes}m";
                result += $"{timeSpan.Seconds}s";
            }
            else
            {
                if (!string.IsNullOrEmpty(killer))
                    result += $"Bị {killer} tiêu diệt";
                else 
                    result += "Đã chết";
            }
            return result;
        }

        public string ToString(bool enableRichText)
        {
            if (!enableRichText)
                return ToString();
            TimeSpan timeSpan = DateTime.Now.Subtract(AppearTime);
            string colorName = "yellow";
            string colorMap = "yellow";
            if (TileMap.mapID == mapId)
            {
                colorName = "orange";
                colorMap = "red";
                if (Utils.FindCharInMap(name) != null)
                    colorName = "red";
            }
            string result = $"<color={colorName}>{name}</color> - ";
            if (string.IsNullOrEmpty(map))
                result += "chưa biết";
            else
                result += $"<color={colorMap}>{map}</color> [<color={colorMap}>{mapId}</color>]";
            result += " - ";
            if (!isDied)
            {
                int hours = (int)System.Math.Floor((decimal)timeSpan.TotalHours);
                if (hours > 0)
                    result += $"<color=orange>{hours}</color>h";
                if (timeSpan.Minutes > 0)
                    result += $"<color=orange>{timeSpan.Minutes}</color>m";
                result += $"<color=orange>{timeSpan.Seconds}</color>s";
            }
            else
            {
                if (!string.IsNullOrEmpty(killer))
                    result += $"Bị <color=orange>{killer}</color> tiêu diệt";
                else
                    result += "Đã chết";
            }
            return result;
        }

        public static int Paint(int _y, mGraphics g)
        {
            if (!isEnabled || listBosses.Count <= 0) return getSpaceOccupied();

            maxLength = 0;
            y = _y;

            if (!isCollapsed)
            {
                PaintListBosses(g);
                PaintScroll(g);
            }

            PaintRect(g);

            return getSpaceOccupied();
        }

        private void EnsureRowCache(int rowIndex, long elapsedSec, bool sameMap, bool inMap)
        {
            if (cachedLineZoom == mGraphics.zoomLevel
                && cachedLineIndex == rowIndex
                && cachedLineSec == elapsedSec
                && cachedLineMapId == mapId
                && cachedLineDied == isDied
                && cachedLineSameMap == sameMap
                && cachedLineInMap == inMap
                && cachedLineKiller == killer
                && cachedLineMap == map
                && cachedPlainLine != null
                && cachedRichLine != null)
                return;

            cachedLineZoom = mGraphics.zoomLevel;
            cachedLineIndex = rowIndex;
            cachedLineSec = elapsedSec;
            cachedLineMapId = mapId;
            cachedLineDied = isDied;
            cachedLineSameMap = sameMap;
            cachedLineInMap = inMap;
            cachedLineKiller = killer;
            cachedLineMap = map;

            string prefix = (rowIndex + 1) + ". ";
            cachedPlainLine = prefix + ToString();
            cachedRichLine = prefix + ToString(true);
            EnsureBossStyles();
            cachedLineWidth = Utils.getWidth(cachedRowStyle, cachedPlainLine);
        }

        static void PaintListBosses(mGraphics g)
        {
            int start = 0;
            if (listBosses.Count > MAX_BOSS_DISPLAY)
                start = listBosses.Count - MAX_BOSS_DISPLAY;
            offset = Mathf.Clamp(offset, 0, Math.Max(0, listBosses.Count - MAX_BOSS_DISPLAY));
            EnsureBossStyles();
            long nowTicks = DateTime.Now.Ticks;
            for (int i = start - offset; i < listBosses.Count - offset; i++)
            {
                if (i < 0 || i >= listBosses.Count)
                    continue;
                Boss boss = listBosses[i];
                if (boss == null)
                    continue;
                long elapsedSec = boss.isDied ? -1L : Math.Max(0L, (nowTicks - boss.AppearTime.Ticks) / TimeSpan.TicksPerSecond);
                bool sameMap = TileMap.mapID == boss.mapId;
                bool inMap = sameMap && Utils.FindCharInMap(boss.name) != null;
                boss.EnsureRowCache(i, elapsedSec, sameMap, inMap);
                maxLength = Math.Max(boss.cachedLineWidth, maxLength);
            }
            FillBackground(g);
            int xDraw = GameCanvas.w - (x + offsetX) - maxLength;
            for (int i = start - offset; i < listBosses.Count - offset; i++)
            {
                if (i < 0 || i >= listBosses.Count)
                    continue;
                int slot = i - start + offset;
                if (slot < 0 || slot >= MAX_BOSS_DISPLAY)
                    continue;
                Boss boss = listBosses[i];
                if (boss == null)
                    continue;
                int yDraw = y + distanceBetweenLines * slot;
                g.setColor(new Color(.2f, .2f, .2f, .4f));
                if (boss.isDied)
                    g.setColor(new Color(.2f, .2f, .2f, .2f));
                if (GameCanvas.isMouseFocus(xDraw, yDraw, maxLength, 7))
                    g.setColor(new Color(.2f, .2f, .2f, .7f));
                g.fillRect(xDraw, yDraw + 1, maxLength, 7);
                if (GameCanvas.isMouseFocus(xDraw, yDraw, maxLength, 7))
                    CustomGraphics.fillRect(xDraw + 1, yDraw + 7, (maxLength - 2) * mGraphics.zoomLevel + 2, 1, Color.white);
                g.drawString(boss.cachedRichLine, -(x + offsetX), mGraphics.zoomLevel - 3 + yDraw, cachedRowStyle);
            }
        }

        static void PaintScroll(mGraphics g)
        {
            if (listBosses.Count > MAX_BOSS_DISPLAY)
            {
                getButtonUp(out int buttonUpX, out int buttonUpY);
                getButtonDown(out int buttonDownX, out int buttonDownY);
                getScrollBar(out int scrollBarWidth, out int scrollBarHeight, out int scrollBarThumbHeight);
                g.setColor(new Color(.2f, .2f, .2f, .4f));
                g.fillRect(buttonUpX, buttonUpY, 9, scrollBarHeight + 6 * 2);
                g.drawRegion(Mob.imgHP, 0, (offset < listBosses.Count - MAX_BOSS_DISPLAY ? 24 : 54), 9, 6, 1, buttonUpX, buttonUpY, 0);
                g.drawRegion(Mob.imgHP, 0, (offset > 0 ? 24 : 54), 9, 6, 0, buttonDownX, buttonDownY, 0);
                //draw thumb
                g.setColor(new Color(.2f, .2f, .2f, .7f));
                g.fillRect(buttonUpX, buttonUpY + 6 + Mathf.CeilToInt((float)scrollBarHeight / listBosses.Count * (listBosses.Count - offset - MAX_BOSS_DISPLAY)), scrollBarWidth, scrollBarThumbHeight);
                g.setColor(new Color(.7f, .7f, 0f, 1f));
                g.drawRect(buttonUpX, buttonUpY + 6 + Mathf.CeilToInt((float)scrollBarHeight / listBosses.Count * (listBosses.Count - offset - MAX_BOSS_DISPLAY)), scrollBarWidth - 1, scrollBarThumbHeight - 1);
            }
        }

        static void PaintRect(mGraphics g)
        {
            getScrollBar(out int scrollBarWidth, out _, out _);
            if (listBosses.Count <= MAX_BOSS_DISPLAY)
                scrollBarWidth = 0;
            int w = maxLength + 5 + (scrollBarWidth > 0 ? (scrollBarWidth + 2) : 0);
            int h = distanceBetweenLines * Math.Min(MAX_BOSS_DISPLAY, listBosses.Count) + 7;
            EnsureBossStyles();
            if (cachedTitleZoom != mGraphics.zoomLevel || titleWidth == 0)
            {
                cachedTitleZoom = mGraphics.zoomLevel;
                titleWidth = Utils.getWidth(cachedTitleStyle, LIST_BOSS);
            }
            g.setColor(new Color(.2f, .2f, .2f, .7f));
            g.fillRect(GameCanvas.w - (x + offsetX) - titleWidth + scrollBarWidth, y - distanceBetweenLines, titleWidth, 8);
            if (GameCanvas.isMouseFocus(GameCanvas.w - (x + offsetX) - titleWidth + scrollBarWidth, y - distanceBetweenLines, titleWidth, 8))
            {
                g.setColor(cachedTitleStyle.normal.textColor);
                g.fillRect(GameCanvas.w - (x + offsetX) - titleWidth + scrollBarWidth, y - 1, titleWidth - 1, 1);
            }
            g.drawString(LIST_BOSS, -(x + offsetX) + scrollBarWidth, y - distanceBetweenLines - 2, cachedTitleStyle);
            getCollapseButton(out int collapseButtonX, out int collapseButtonY);
            g.drawRegion(Mob.imgHP, 0, 18, 9, 6, (isCollapsed ? 5 : 4), collapseButtonX, collapseButtonY, 0);
            if (isCollapsed || listBosses.Count <= 0)
                return;
            g.setColor(Color.yellow);
            g.fillRect(GameCanvas.w - (x + offsetX) - maxLength - 3, y - 5, w - titleWidth - 9 - (scrollBarWidth > 0 ? 2 : 0), 1);
            g.fillRect(GameCanvas.w - (x + offsetX) + scrollBarWidth, y - 5, 3 + (scrollBarWidth > 0 ? 1 : 0), 1);
            g.fillRect(GameCanvas.w - (x + offsetX) - maxLength - 3, y - 5, 1, h);
            g.fillRect(GameCanvas.w - (x + offsetX) - maxLength - 3 + w, y - 5, 1, h + 1);
            g.fillRect(GameCanvas.w - (x + offsetX) - maxLength - 3, y - 5 + h, w + 1, 1);
        }

        private static void FillBackground(mGraphics g)
        {
            if (!isCollapsed && listBosses.Count > 0)
            {
                g.setColor(new Color(0, 0, 0, .075f));
                getScrollBar(out int scrollBarWidth, out _, out _);
                if (listBosses.Count <= MAX_BOSS_DISPLAY)
                    scrollBarWidth = 0;
                int w = maxLength + 5 + (scrollBarWidth > 0 ? (scrollBarWidth + 2) : 0);
                int h = distanceBetweenLines * Math.Min(MAX_BOSS_DISPLAY, listBosses.Count) + 7;
                g.fillRect(GameCanvas.w - (x + offsetX) - maxLength - 3, y - 5, w, h);
            }
        }

        static int GetMapID(string mapName)
        {
            if (string.IsNullOrEmpty(mapName) || TileMap.mapNames == null)
                return -1;
            string trimmed = mapName.Trim();
            for (int i = 0; i < TileMap.mapNames.Length; i++)
            {
                if (TileMap.mapNames[i] != null && TileMap.mapNames[i].Equals(trimmed))
                    return XmapUtils.IndexToMapId(i);
            }
            for (int i = 0; i < TileMap.mapNames.Length; i++)
            {
                if (TileMap.mapNames[i] != null && TileMap.mapNames[i].Equals(trimmed, StringComparison.OrdinalIgnoreCase))
                    return XmapUtils.IndexToMapId(i);
            }
            return -1;
        }

        public static bool IsBossChar(Char ch)
        {
            if (ch == null || ch.isDie || ch.cHP <= 0 || ch.isPet || ch.isMiniPet)
                return false;
            if (ch.cTypePk == 5)
                return true;
            if (ch.charID < 0 && !string.IsNullOrEmpty(ch.cName))
            {
                for (int i = 0; i < listBosses.Count; i++)
                {
                    Boss b = listBosses[i];
                    if (b != null && !b.isDied && b.name == ch.cName)
                        return true;
                }
            }
            return false;
        }

        public static void GoToBoss(Boss b)
        {
            if (b == null)
                return;
            if (b.isDied)
            {
                GameScr.info1.addInfo("Boss " + b.name + " đã " + (string.IsNullOrEmpty(b.killer) ? "chết" : ("bị " + b.killer + " tiêu diệt")) + "!", 0);
                return;
            }
            if (b.mapId < 0 && !string.IsNullOrEmpty(b.map))
                b.GetMapId(b.name, b.map);
            if (b.mapId >= 0 && TileMap.mapID != b.mapId)
            {
                if (XmapController.gI.IsActing)
                    XmapController.finishXmap();
                XmapController.start(b.mapId);
                GameScr.info1.addInfo("Đang đi tới " + b.name + " (" + b.map + ")", 0);
                return;
            }
            if (TileMap.mapID == b.mapId)
            {
                if (GameScr.vCharInMap != null)
                {
                    for (int j = 0; j < GameScr.vCharInMap.size(); j++)
                    {
                        Char ch = GameScr.vCharInMap.elementAt(j) as Char;
                        if (ch != null && ch.cName == b.name)
                        {
                            Char.myCharz().deFocusNPC();
                            Char.myCharz().itemFocus = null;
                            Char.myCharz().mobFocus = null;
                            Char.myCharz().charFocus = ch;
                            Utils.TeleportMyChar(ch);
                            GameScr.info1.addInfo("Đã dịch chuyển tới " + b.name, 0);
                            return;
                        }
                    }
                }
                GameScr.info1.addInfo("Boss không có trong khu hiện tại! Hãy đổi khu [M] để tìm.", 0);
            }
            else
            {
                GameScr.info1.addInfo("Chưa xác định được ID map của " + b.name + "!", 0);
            }
        }

        public static void ClearDeadBosses()
        {
            listBosses.RemoveAll(b => b == null || b.isDied);
            offset = 0;
            lastBoss = -1;
        }

        public static void ClearAllBosses()
        {
            listBosses.Clear();
            offset = 0;
            lastBoss = -1;
        }

        public static string FormatElapsed(Boss b)
        {
            if (b == null)
                return "";
            TimeSpan ts = DateTime.Now.Subtract(b.AppearTime);
            int hours = (int)Math.Floor(ts.TotalHours);
            if (hours > 0)
                return $"{hours}h {ts.Minutes:D2}m";
            if (ts.Minutes > 0)
                return $"{ts.Minutes}m {ts.Seconds:D2}s";
            return $"{Math.Max(0, ts.Seconds)}s";
        }

        public static void PaintBossLines(mGraphics g)
        {
            if (!isDrawLine || g == null || GameScr.vCharInMap == null || Session_ME.gI() == null || !Session_ME.gI().isConnected())
                return;
            Char me = Char.myCharz();
            if (me == null)
                return;
            int mx = me.cx - GameScr.cmx;
            int my = me.cy - GameScr.cmy - 15;
            for (int i = 0; i < GameScr.vCharInMap.size(); i++)
            {
                Char ch = GameScr.vCharInMap.elementAt(i) as Char;
                if (!IsBossChar(ch))
                    continue;
                int bx = ch.cx - GameScr.cmx;
                int by = ch.cy - GameScr.cmy - 15;
                g.setColor(ch == me.charFocus ? Color.red : new Color(1f, 0.55f, 0.1f, 0.9f));
                g.drawLine(mx, my, bx, by);
            }
        }

        public static void UpdateTouch()
        {
            if (lastBoss != -1 && mSystem.currentTimeMillis() - Utils.GetLastTimePress() > 200)
                lastBoss = -1;
            if (!isEnabled)
                return;
            if (!GameCanvas.isTouch || ChatTextField.gI().isShow || GameCanvas.menu.showMenu)
                return;
            getCollapseButton(out int collapseButtonX, out int collapseButtonY);
            getScrollBar(out int scrollBarWidth, out int scrollBarHeight, out _);
            if (GameCanvas.isPointerHoldIn(collapseButtonX, collapseButtonY, 6, 9) || GameCanvas.isMouseFocus(GameCanvas.w - (x + offsetX) - titleWidth + scrollBarWidth, y - distanceBetweenLines, titleWidth, 8))
            {
                GameCanvas.isPointerJustDown = false;
                GameScr.gI().isPointerDowning = false;
                if (GameCanvas.isPointerClick)
                    isCollapsed = !isCollapsed;
                GameCanvas.clearAllPointerEvent();
                return;
            }
            if (isCollapsed)
                return;
            int start = 0;
            if (listBosses.Count > MAX_BOSS_DISPLAY)
                start = listBosses.Count - MAX_BOSS_DISPLAY;
            offset = Mathf.Clamp(offset, 0, Math.Max(0, listBosses.Count - MAX_BOSS_DISPLAY));
            for (int i = start - offset; i < listBosses.Count - offset; i++)
            {
                if (i < 0 || i >= listBosses.Count)
                    continue;
                Boss bItem = listBosses[i];
                if (bItem == null)
                    continue;
                if (GameCanvas.isPointerHoldIn(GameCanvas.w - (x + offsetX) - maxLength, y + 1 + distanceBetweenLines * (i - start + offset), maxLength, 7))
                {
                    GameCanvas.isPointerJustDown = false;
                    GameScr.gI().isPointerDowning = false;
                    if (GameCanvas.isPointerClick)
                    {
                        if (bItem.isDied)
                            GameScr.info1.addInfo($"Boss đã {(string.IsNullOrEmpty(bItem.killer) ? "chết" : $"bị {bItem.killer} tiêu diệt")}!", 0);
                        else
                        {
                            if (lastBoss == i && mSystem.currentTimeMillis() - Utils.GetLastTimePress() <= 200)
                            {
                                if (bItem.mapId >= 0 && TileMap.mapID != bItem.mapId)
                                {
                                    if (XmapController.gI.IsActing)
                                        XmapController.finishXmap();
                                    XmapController.start(bItem.mapId);
                                    lastBoss = -1;
                                    return;
                                }
                            }
                            else
                                lastBoss = i;
                            if (TileMap.mapID == bItem.mapId && GameScr.vCharInMap != null)
                            {
                                int j = 0;
                                for (; j < GameScr.vCharInMap.size(); j++)
                                {
                                    Char ch = GameScr.vCharInMap.elementAt(j) as Char;
                                    if (ch != null && ch.cName == bItem.name)
                                    {
                                        Char.myCharz().deFocusNPC();
                                        Char.myCharz().itemFocus = null;
                                        Char.myCharz().mobFocus = null;
                                        if (Char.myCharz().charFocus != ch)
                                            Char.myCharz().charFocus = ch;
                                        else
                                            Utils.TeleportMyChar(ch);
                                        break;
                                    }
                                }
                                if (j == GameScr.vCharInMap.size())
                                {
                                    GameScr.info1.addInfo("Boss không có trong khu hiện tại!", 0);
                                }
                            }
                        }
                    }
                    GameCanvas.clearAllPointerEvent();
                    return;
                }
            }
            if (listBosses.Count > MAX_BOSS_DISPLAY)
            {
                getButtonUp(out int buttonUpX, out int buttonUpY);
                if (GameCanvas.isPointerMove && GameCanvas.isPointerDown && GameCanvas.isPointerHoldIn(buttonUpX, buttonUpY, scrollBarWidth, scrollBarHeight))
                {
                    float increment = scrollBarHeight / (float)listBosses.Count;
                    float newOffset = (GameCanvas.pyMouse - buttonUpY) / increment;
                    if (float.IsNaN(newOffset))
                        return;
                    offset = Mathf.Clamp(listBosses.Count - Mathf.RoundToInt(newOffset), 0, listBosses.Count - MAX_BOSS_DISPLAY);
                    return;
                }
                if (GameCanvas.isPointerHoldIn(buttonUpX, buttonUpY, 9, 6))
                {
                    GameCanvas.isPointerJustDown = false;
                    GameScr.gI().isPointerDowning = false;
                    if (GameCanvas.isPointerClick)
                    {
                        if (offset + MAX_BOSS_DISPLAY <= listBosses.Count - MAX_BOSS_DISPLAY)
                            offset += MAX_BOSS_DISPLAY;
                        else if (offset < listBosses.Count - MAX_BOSS_DISPLAY)
                            offset++;
                    }
                    GameCanvas.clearAllPointerEvent();
                    return;
                }
                getButtonDown(out int buttonDownX, out int buttonDownY);
                if (GameCanvas.isPointerHoldIn(buttonDownX, buttonDownY, 9, 6))
                {
                    GameCanvas.isPointerJustDown = false;
                    GameScr.gI().isPointerDowning = false;
                    if (GameCanvas.isPointerClick)
                    {
                        if (offset - MAX_BOSS_DISPLAY >= 0)
                            offset -= MAX_BOSS_DISPLAY;
                        else if (offset > 0)
                            offset--;
                    }
                    GameCanvas.clearAllPointerEvent();
                    return;
                }
            }
        }

        public static void Update()
        {
            if (GameCanvas.gameTick % 6 == 0)
            {
                for (int i = listBosses.Count - 1; i >= 0; i--)
                {
                    Boss boss = listBosses[i];
                    if (boss != null && boss.mapId == TileMap.mapID && !Char.isLoadingMap && GameScr.vCharInMap != null)
                    {
                        int j = 0;
                        for (; j < GameScr.vCharInMap.size(); j++)
                        {
                            Char ch = GameScr.vCharInMap.elementAt(j) as Char;
                            if (ch != null && ch.cName == boss.name)
                            {
                                if (boss.zoneId == -1)
                                    boss.zoneId = TileMap.zoneID;
                                if (ch.isDie || ch.cHP == 0)
                                    boss.isDied = true;
                                break;
                            }
                        }
                        if (boss.zoneId == TileMap.zoneID && !Char.ischangingMap && GameScr.vCharInMap.size() > 0 && j == GameScr.vCharInMap.size())
                            boss.isDied = true;
                    }
                }
                // Auto-discover any live boss directly visible in current zone
                if (GameCanvas.currentScreen is GameScr && !Char.isLoadingMap && GameScr.vCharInMap != null)
                {
                    for (int j = 0; j < GameScr.vCharInMap.size(); j++)
                    {
                        Char ch = GameScr.vCharInMap.elementAt(j) as Char;
                        if (!IsBossChar(ch) || string.IsNullOrEmpty(ch.cName))
                            continue;
                        bool exists = false;
                        for (int k = listBosses.Count - 1; k >= 0; k--)
                        {
                            Boss b = listBosses[k];
                            if (b != null && !b.isDied && b.name == ch.cName && b.mapId == TileMap.mapID)
                            {
                                if (b.zoneId == -1) b.zoneId = TileMap.zoneID;
                                exists = true;
                                break;
                            }
                        }
                        if (!exists)
                        {
                            listBosses.Add(new Boss(ch.cName, TileMap.mapName ?? "", TileMap.mapID, TileMap.zoneID));
                            TrimBossList();
                        }
                    }
                }
            }
            if (isAutoFocus && GameCanvas.currentScreen is GameScr && !Char.isLoadingMap && GameScr.vCharInMap != null)
            {
                Char me = Char.myCharz();
                if (me != null && !IsBossChar(me.charFocus))
                {
                    Char closest = null;
                    double bestDist = double.MaxValue;
                    for (int j = 0; j < GameScr.vCharInMap.size(); j++)
                    {
                        Char ch = GameScr.vCharInMap.elementAt(j) as Char;
                        if (!IsBossChar(ch))
                            continue;
                        double d = Utils.Distance(me.cx, me.cy, ch.cx, ch.cy);
                        if (d < bestDist)
                        {
                            bestDist = d;
                            closest = ch;
                        }
                    }
                    if (closest != null)
                    {
                        me.deFocusNPC();
                        me.itemFocus = null;
                        me.mobFocus = null;
                        me.charFocus = closest;
                    }
                }
            }
            if (isEnabled && !isCollapsed && GameCanvas.isMouseFocus(GameCanvas.w - (x + offsetX) - maxLength, y + 1, maxLength, 8 * MAX_BOSS_DISPLAY))
            {
                if (GameCanvas.pXYScrollMouse > 0)
                    if (offset < listBosses.Count - MAX_BOSS_DISPLAY)
                        offset++;
                if (GameCanvas.pXYScrollMouse < 0)
                    if (offset > 0)
                        offset--;
            }
        }

        static void getButtonUp(out int buttonUpX, out int buttonUpY)
        {
            buttonUpX = GameCanvas.w - (x + offsetX) + 2;
            buttonUpY = y + 1;
        }

        static void getButtonDown(out int buttonDownX, out int buttonDownY)
        {
            buttonDownX = GameCanvas.w - (x + offsetX) + 2;
            buttonDownY = y + 2 + distanceBetweenLines * (MAX_BOSS_DISPLAY - 1);
        }

        static void getScrollBar(out int scrollBarWidth, out int scrollBarHeight, out int scrollBarThumbHeight)
        {
            scrollBarWidth = 9;
            scrollBarHeight = MAX_BOSS_DISPLAY * distanceBetweenLines - 1 - 6 * 2;
            scrollBarThumbHeight = listBosses.Count > 0 ? Mathf.CeilToInt((float)MAX_BOSS_DISPLAY / listBosses.Count * scrollBarHeight) : 0;
        }

        static void getCollapseButton(out int collapseButtonX, out int collapseButtonY)
        {
            getScrollBar(out int scrollBarWidth, out _, out _);
            if (listBosses.Count <= MAX_BOSS_DISPLAY)
                scrollBarWidth = 0;
            collapseButtonX = GameCanvas.w - (x + offsetX) - titleWidth + scrollBarWidth - 8;
            collapseButtonY = y - distanceBetweenLines + 1;
        }

        public static void setState(bool value) => isEnabled = value;

        internal static int getSpaceOccupied()
        {
            if (!isEnabled || listBosses.Count <= 0) return 0;

            byte border = 5;
            byte titleH = 7;

            return isCollapsed
                ? distanceBetweenLines
                : titleH + border + distanceBetweenLines * Mathf.Clamp(listBosses.Count, 0, MAX_BOSS_DISPLAY);
        }

        // [ChatCommand("testboss")]
        // public static void Test()
        // {
        //     for (int i = 0; i < 10; i++)
        //     {
        //         GameEvents.OnChatVip("BOSS Vũ Đăng vừa xuất hiện tại Đảo Kamê khu vực 10");
        //     }
        // }
    }
}
