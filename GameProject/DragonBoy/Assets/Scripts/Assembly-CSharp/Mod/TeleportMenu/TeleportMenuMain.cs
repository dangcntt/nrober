using Mod.CustomPanel;
using Mod.ModHelper.CommandMod.Chat;
using Mod.ModHelper.CommandMod.Hotkey;
using Mod.ModHelper.Menu;
using Mod.R;
using System;
using System.Collections.Generic;
using System.Linq;
using System.Threading;
using UnityEngine;

namespace Mod.TeleportMenu
{
    internal class TeleportMenuMain
    {
        class TeleportMenuChatable : IChatable
        {
            public void onChatFromMe(string text, string to)
            {
                if (string.IsNullOrEmpty(text) || to != Strings.teleportMenuInputCharIDTextFieldName)
                {
                    onCancelChat();
                    return;
                }
                try
                {
                    int charId = int.Parse(text);
                    if (charId < 0)
                    {
                        GameCanvas.startOKDlg(string.Format(Strings.inputNumberMustBeBiggerThanOrEqual, 0) + '!');
                        return;
                    }
                    listTeleportChars.Add(new TeleportChar(charId));
                    SaveData();
                    GameScr.info1.addInfo(string.Format(Strings.teleportMenuAddedCharacterWithID, charId) + '!', 0);

                }
                catch
                {
                    GameCanvas.startOKDlg(Strings.invalidValue + '!');
                }
                ChatTextField.gI().ResetTF();
                SortList();
            }

            public void onCancelChat() => ChatTextField.gI().ResetTF();
        }

        internal static List<TeleportChar> listTeleportChars = new List<TeleportChar>();
        static List<TeleportChar> listTeleportChars_orderByName = new List<TeleportChar>();
        static TeleportStatus currentTeleportStatus;
        static bool isDataLoaded, isAutoTeleportTo;
        static TeleportChar charAutoTeleportTo;

        static long lastTimeAutoTeleportTo;
        static bool isChangeDisguise;
        static int previousDisguiseId = -1;

        [ChatCommand("tele"), HotkeyCommand('z')]
        internal static void ShowMenu()
        {
            var menuBuilder = new MenuBuilder();
            menuBuilder.addItem(listTeleportChars.Count > 0,
                    Strings.teleportMenuOpenSavedCharList, new MenuAction(() => ShowListChars(TeleportStatus.TeleportTo)));
            Char ch;
            Char focus = Char.myCharz().charFocus;
            if (focus != null && focus.IsNormalChar())
                ch = focus;
            else
                ch = Char.myCharz().ClosestChar(70, true);

            if (ch != null)
            {
                var teleportChar = new TeleportChar(ch);
                menuBuilder.addItem(!listTeleportChars.Contains(teleportChar),
                    $"{Strings.add}\n{teleportChar.Name}\n[{teleportChar.ID}]", new MenuAction(() =>
                    {
                        listTeleportChars.Insert(0, teleportChar);
                        SaveData();
                        GameScr.info1.addInfo(string.Format(Strings.teleportMenuCharacterAdded, teleportChar) + '!', 0);
                    }));
            }

            if (focus != null && focus.IsNormalChar())
            {
                var teleportChar = new TeleportChar(focus);
                menuBuilder.addItem(listTeleportChars.Contains(teleportChar) && ((isAutoTeleportTo && charAutoTeleportTo != teleportChar) || !isAutoTeleportTo),
                    $"{Strings.delete}\n{teleportChar.Name}\n[{teleportChar.ID}]", new MenuAction(() =>
                    {
                        if (!isAutoTeleportTo || teleportChar == charAutoTeleportTo)
                        {
                            GameScr.info1.addInfo(Strings.teleportMenuCantRemoveTargetChar + '!', 0);
                            return;
                        }

                        listTeleportChars.Remove(teleportChar);
                        SaveData();
                        GameScr.info1.addInfo(string.Format(Strings.teleportMenuCharacterRemoved, teleportChar) + '!', 0);
                    }));
            }
            menuBuilder.addItem(listTeleportChars.Count > 0, isAutoTeleportTo ? Strings.teleportMenuStopTeleporting : Strings.teleportMenuSelectTarget, new MenuAction(() =>
                {
                    if (!isAutoTeleportTo)
                    {
                        ShowListChars(TeleportStatus.AutoTeleportTo);
                        return;
                    }
                    isAutoTeleportTo = false;
                    GameScr.info1.addInfo(string.Format(Strings.teleportMenuStopTeleportToTarget, charAutoTeleportTo) + '!', 0);
                    charAutoTeleportTo = null;
                }))
            .addItem(Strings.teleportMenuAddCharacterByID, new MenuAction(() =>
            {
                ChatTextField.gI().strChat = "";
                ChatTextField.gI().tfChat.name = Strings.teleportMenuInputCharIDTextFieldHint;
                ChatTextField.gI().tfChat.setIputType(TField.INPUT_TYPE_NUMERIC);
                ChatTextField.gI().startChat2(new TeleportMenuChatable(), Strings.teleportMenuInputCharIDTextFieldName);
            }))
            .addItem(GameScr.vCharInMap.size() > 1,
                Strings.teleportMenuAddEveryoneInZone, new MenuAction(() =>
                {
                    for (int i = 0; i < GameScr.vCharInMap.size(); i++)
                    {
                        Char ch = (Char)GameScr.vCharInMap.elementAt(i);
                        if (ch.IsNormalChar(false, false))
                        {
                            TeleportChar teleportChar1 = new TeleportChar(ch);
                            if (!listTeleportChars.Contains(teleportChar1))
                                listTeleportChars.Add(teleportChar1);
                        }
                    }
                    SaveData();
                    GameScr.info1.addInfo(Strings.teleportMenuEveryoneAdded + '!', 0);
                }));
            if (listTeleportChars.Count > 0)
            {
                menuBuilder
                    .addItem(Strings.teleportMenuRemoveCharacter, new MenuAction(() => ShowListChars(TeleportStatus.Delete)))
                    .addItem(Strings.deleteAll, new MenuAction(() =>
                    {
                        for (int i = listTeleportChars.Count - 1; i >= 0; i--)
                        {
                            if (listTeleportChars[i] != charAutoTeleportTo)
                                listTeleportChars.RemoveAt(i);
                        }
                        SaveData();
                        GameScr.info1.addInfo(Strings.teleportMenuCleared + '!', 0);
                    }));
            }
            menuBuilder.start();
        }

        internal static void LoadData()
        {
            try
            {
                if (isDataLoaded)
                    return;
                foreach (string str in Utils.LoadDataString($"teleport_list_{GameMidlet.IP}_{GameMidlet.PORT}").Split('|'))
                {
                    try
                    {
                        if (!string.IsNullOrEmpty(str))
                        {
                            string[] s = str.Split(',');
                            if (s.Length < 3)
                                continue;
                            TeleportChar teleportChar = new TeleportChar(s[0], int.Parse(s[1]), long.Parse(s[2]));
                            if (listTeleportChars.Contains(teleportChar)) 
                                continue;
                            listTeleportChars.Add(teleportChar);
                        }
                    }
                    catch { }
                }
                isDataLoaded = true;
            }
            catch (Exception) { }
        }

        internal static void SaveData()
        {
            var sb = new System.Text.StringBuilder(listTeleportChars.Count * 24);
            for (int i = 0; i < listTeleportChars.Count; i++)
            {
                TeleportChar teleportChar = listTeleportChars[i];
                if (teleportChar == null)
                    continue;
                sb.Append(teleportChar.Name).Append(',').Append(teleportChar.ID).Append(',').Append(teleportChar.LastTimeTeleportTo).Append('|');
            }
            Utils.SaveData($"teleport_list_{GameMidlet.IP}_{GameMidlet.PORT}", sb.ToString());
        }

        static void ShowListChars(TeleportStatus status)
        {
            var menuBuilder = new MenuBuilder();
            int i = 0;
            int count = listTeleportChars.Count;
            while (menuBuilder.menuItems.Count < (count < 5 ? count : 5))
            {
                TeleportChar teleportChar = listTeleportChars.ElementAt(i);
                i++;
                if (status == TeleportStatus.Delete)
                {
                    if (teleportChar == charAutoTeleportTo)
                    {
                        count--;
                        continue;
                    }
                    menuBuilder.addItem($"{teleportChar.Name}\n[{teleportChar.ID}]", new MenuAction(() =>
                    {
                        listTeleportChars.Remove(teleportChar);
                        SaveData();
                        GameScr.info1.addInfo(string.Format(Strings.teleportMenuCharacterRemoved, teleportChar) + '!', 0);
                    }));
                }
                else
                {
                    menuBuilder.addItem($"{teleportChar.Name}\n[{teleportChar.ID}]", new MenuAction(() =>
                    {
                        GameScr.info1.addInfo(string.Format(Strings.teleportMenuTeleportingToCharacter, teleportChar) + "...", 0);
                        TeleportToPlayer(teleportChar.ID);
                        teleportChar.LastTimeTeleportTo = mSystem.currentTimeMillis();
                    }));
                }
            }
            menuBuilder.addItem(listTeleportChars.Count > 5,
                Strings.more + "...", new MenuAction(() =>
                {
                    currentTeleportStatus = status;
                    showTeleportCharListPanel();
                }));
            menuBuilder.start();
            if (menuBuilder.menuItems.Count <= 0)
                GameScr.info1.addInfo(Strings.teleportMenuNoRemovableChar + '!', 0);
        }

        static void showTeleportCharListPanel()
        {
            SortList();
            CustomPanelMenu.Show(new CustomPanelMenuConfig()
            {
                SetTabAction = SetTabTeleportListPanel, 
                DoFireItemAction = DoFireTeleportListPanel, 
                PaintTabHeaderAction = PaintTabHeader, 
                PaintAction = PaintTeleportListPanel
            });
        }

        internal static void Update()
        {
            if (Time.timeScale <= 0f || GameCanvas.currentScreen != GameScr.gI() || !Session_ME.gI().isConnected())
                return;
            int tick60 = Mathf.Max(1, Mathf.RoundToInt(60f * Time.timeScale));
            if (GameCanvas.gameTick % tick60 == 0)
            {
                for (int i = 0; i < listTeleportChars.Count; i++)
                {
                    TeleportChar teleportChar = listTeleportChars[i];
                    if (teleportChar == null || teleportChar.Name != "no name")
                        continue;
                    Char c = GameScr.findCharInMap(teleportChar.ID);
                    if (c == null)
                        continue;
                    teleportChar.Name = c.cName;
                }
            }
            if (isAutoTeleportTo && charAutoTeleportTo != null)
            {
                bool isCharInMap = false;
                if (GameScr.vCharInMap != null)
                {
                    for (int i = 0; i < GameScr.vCharInMap.size(); i++)
                    {
                        Char c = (Char)GameScr.vCharInMap.elementAt(i);
                        if (c != null && c.charID == charAutoTeleportTo.ID)
                        {
                            isCharInMap = true;
                            break;
                        }
                    }
                }
                int tick30 = Mathf.Max(1, Mathf.RoundToInt(30f * Time.timeScale));
                if (GameCanvas.gameTick % tick30 == 0)
                {
                    if (isCharInMap && previousDisguiseId != -1 && !isChangeDisguise)
                    {
                        int targetPrevDisguise = previousDisguiseId;
                        isChangeDisguise = true;
                        new Thread(() =>
                        {
                            try
                            {
                                const int MAX_ATTEMPTS = 6;
                                for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++)
                                {
                                    Char me = Char.myCharz();
                                    if (me == null || me.arrItemBag == null || me.arrItemBody == null || me.arrItemBody.Length <= 5)
                                        break;
                                    Item equipped = me.arrItemBody[5];
                                    if (equipped != null && equipped.template != null && equipped.template.id == targetPrevDisguise)
                                        break;
                                    int bagIdx = -1;
                                    for (int j = 0; j < me.arrItemBag.Length; j++)
                                    {
                                        Item item = me.arrItemBag[j];
                                        if (item != null && item.template != null && item.template.id == targetPrevDisguise)
                                        {
                                            bagIdx = j;
                                            break;
                                        }
                                    }
                                    if (bagIdx < 0)
                                        break;
                                    sbyte sendIdx = (sbyte)bagIdx;
                                    Mod.ModHelper.MainThreadDispatcher.Dispatch(() => Service.gI().getItem(4, sendIdx));
                                    Thread.Sleep(500);
                                }
                            }
                            finally
                            {
                                previousDisguiseId = -1;
                                isChangeDisguise = false;
                            }
                        })
                        { IsBackground = true }.Start();
                    }
                }
                if (!isCharInMap && isAutoTeleportTo && mSystem.currentTimeMillis() - lastTimeAutoTeleportTo >= 2000)
                {
                    lastTimeAutoTeleportTo = mSystem.currentTimeMillis();
                    int targetCharId = charAutoTeleportTo.ID;
                    if (previousDisguiseId == -1 && !isChangeDisguise)
                    {
                        isChangeDisguise = true;
                        new Thread(() =>
                        {
                            try
                            {
                                Char me = Char.myCharz();
                                if (me != null && me.arrItemBag != null && me.arrItemBody != null && me.arrItemBody.Length > 5)
                                {
                                    Item body5 = me.arrItemBody[5];
                                    bool wearingYardrat = body5 != null && body5.template != null
                                        && body5.template.id >= 592 && body5.template.id <= 594;
                                    if (!wearingYardrat)
                                    {
                                        if (body5 != null && body5.template != null)
                                            previousDisguiseId = body5.template.id;
                                        const int MAX_ATTEMPTS = 6;
                                        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++)
                                        {
                                            me = Char.myCharz();
                                            if (me == null || me.arrItemBag == null || me.arrItemBody == null || me.arrItemBody.Length <= 5)
                                                break;
                                            body5 = me.arrItemBody[5];
                                            if (body5 != null && body5.template != null && body5.template.id >= 592 && body5.template.id <= 594)
                                                break;
                                            int bagIdx = -1;
                                            for (int i = 0; i < me.arrItemBag.Length; i++)
                                            {
                                                Item item = me.arrItemBag[i];
                                                if (item != null && item.template != null && item.template.id >= 592 && item.template.id <= 594)
                                                {
                                                    bagIdx = i;
                                                    break;
                                                }
                                            }
                                            if (bagIdx < 0)
                                                break;
                                            sbyte sendIdx = (sbyte)bagIdx;
                                            Mod.ModHelper.MainThreadDispatcher.Dispatch(() => Service.gI().getItem(4, sendIdx));
                                            Thread.Sleep(300);
                                        }
                                    }
                                }
                                Mod.ModHelper.MainThreadDispatcher.Dispatch(() => TeleportToPlayer(targetCharId, false));
                            }
                            finally
                            {
                                isChangeDisguise = false;
                            }
                        })
                        { IsBackground = true }.Start();
                    }
                    charAutoTeleportTo.LastTimeTeleportTo = mSystem.currentTimeMillis();
                }
            }
        }

        static void SortList()
        {
            listTeleportChars_orderByName = listTeleportChars.OrderBy(tC => tC.Name).ToList();
            listTeleportChars = listTeleportChars.OrderBy(tC => -tC.LastTimeTeleportTo).ToList();
        }

        internal static void SetTabTeleportListPanel(Panel panel)
        {
            SetTabPanelTemplates.setTabListTemplate(panel, listTeleportChars);
        }

        internal static void DoFireTeleportListPanel(Panel panel)
        {
            listTeleportChars_orderByName = listTeleportChars.OrderBy(tC => tC.Name).ToList();
            if (panel.selected < 0)
                return;
            string str = "";
            Action action = null;
            var teleportChar = listTeleportChars_orderByName[panel.selected];

            switch (currentTeleportStatus)
            {
                case TeleportStatus.TeleportTo:
                    str = Strings.goTo;
                    action = () =>
                    {
                        GameScr.info1.addInfo(string.Format(Strings.teleportMenuTeleportingToCharacter, teleportChar) + "...", 0);
                        TeleportToPlayer(teleportChar.ID);
                        teleportChar.LastTimeTeleportTo = mSystem.currentTimeMillis();
                    };
                    break;
                case TeleportStatus.Delete:
                    str = Strings.delete;
                    action = () =>
                    {
                        if (teleportChar != charAutoTeleportTo)
                        {
                            listTeleportChars.Remove(teleportChar);
                            SaveData();
                            GameScr.info1.addInfo(string.Format(Strings.teleportMenuCharacterRemoved, teleportChar) + '!', 0);
                            showTeleportCharListPanel();
                        }
                        else 
                            GameCanvas.startOKDlg(Strings.teleportMenuCantRemoveTargetChar + '!');
                    };
                    break;
                case TeleportStatus.AutoTeleportTo:
                    str = Strings.teleportMenuAutoTeleportTo;
                    action = () =>
                    {
                        charAutoTeleportTo = teleportChar;
                        isAutoTeleportTo = true;
                        lastTimeAutoTeleportTo = 0L;
                        previousDisguiseId = -1;
                        isChangeDisguise = false;
                        currentTeleportStatus = TeleportStatus.TeleportTo;
                        if (GameScr.info1 != null)
                            GameScr.info1.addInfo(string.Format(Strings.teleportMenuTeleportingToCharacter, teleportChar) + "...", 0);
                    };
                    break;
            }

            new MenuBuilder()
                .addItem(str, new MenuAction(action))
                .setPos(panel.X, (panel.selected + 1) * panel.ITEM_HEIGHT - panel.cmy + panel.yScroll)
                .start();

            panel.cp = new ChatPopup();
            panel.cp.isClip = false;
            panel.cp.sayWidth = 180;
            panel.cp.cx = 3 + panel.X - (panel.X != 0 ? Res.abs(panel.cp.sayWidth - panel.W) + 8 : 0);
            panel.cp.says = mFont.tahoma_7_red.splitFontArray("|0|2|" + listTeleportChars_orderByName[panel.selected].Name + "\n|6|ID: " + listTeleportChars_orderByName[panel.selected].ID, panel.cp.sayWidth - 10);
            panel.cp.delay = 10000000;
            panel.cp.c = null;
            panel.cp.sayRun = 7;
            panel.cp.ch = 15 - panel.cp.sayRun + panel.cp.says.Length * 12 + 10;
            if (panel.cp.ch > GameCanvas.h - 80)
            {
                panel.cp.ch = GameCanvas.h - 80;
                panel.cp.lim = panel.cp.says.Length * 12 - panel.cp.ch + 17;
                if (panel.cp.lim < 0)
                    panel.cp.lim = 0;
                ChatPopup.cmyText = 0;
                panel.cp.isClip = true;
            }
            panel.cp.cy = GameCanvas.menu.menuY - panel.cp.ch;
            while (panel.cp.cy < 10)
            {
                panel.cp.cy++;
                GameCanvas.menu.menuY++;
            }
            panel.cp.mH = 0;
            panel.cp.strY = 10;
        }

        static void PaintTabHeader(Panel panel, mGraphics g)
        {
            PaintPanelTemplates.PaintTabHeaderTemplate(panel, g, Strings.teleportMenuCharacterList);
        }

        internal static void PaintTeleportListPanel(Panel panel, mGraphics g)
        {
            PaintPanelTemplates.PaintCollectionCaptionAndDescriptionTemplate(panel, g, listTeleportChars_orderByName,
                c => c.Name, c => $"ID: {c.ID}");
        }

        static void TeleportToPlayer(int charId, bool isAutoUseYardrat = true)
        {
            GameEvents.OnGotoPlayer(charId, isAutoUseYardrat);
        }

        internal enum TeleportStatus
        {
            TeleportTo,
            Delete,
            AutoTeleportTo
        }
    }
}