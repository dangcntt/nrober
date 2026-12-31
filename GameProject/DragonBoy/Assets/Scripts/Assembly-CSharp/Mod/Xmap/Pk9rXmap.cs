using Mod.ModHelper.CommandMod.Chat;
using Mod.ModHelper.CommandMod.Hotkey;
using Mod.ModHelper.Menu;
using Mod.R;
using System;
using System.Linq;
using System.Threading;

namespace Mod.Xmap
{
    internal class Pk9rXmap
    {
        class XmapChatable: IChatable
        {
            public void onChatFromMe(string text, string to)
            {
                if (int.TryParse(text, out int timeout))
                {
                    if (timeout < 10 || timeout > 300)
                    {
                        GameCanvas.startOKDlg(string.Format(Strings.inputNumberOutOfRange, 10, 300) + '!');
                        return;
                    }
                    else
                    {
                        aStarTimeout = timeout;
                        GameScr.info1.addInfo(Strings.xmapTimeout + ": " + aStarTimeout, 0);
                    }
                }
                else
                {
                    GameCanvas.startOKDlg(Strings.invalidValue + '!');
                    return;
                }
                onCancelChat();
            }

            public void onCancelChat() => ChatTextField.gI().ResetTF();
        }

        internal static bool isUseCapsuleNormal = false;
        internal static bool isUseCapsuleVip = true;
        internal static bool isXmapAStar = false;
        static bool isChangingMap;
        static bool isMovingMyChar;
        internal static int aStarTimeout = 60;

        static Random random = new Random();

        [ChatCommand("xcsdb")]
        internal static void ToggleUseCapsuleVip()
        {
            isUseCapsuleVip = !isUseCapsuleVip;
            GameScr.info1.addInfo(Strings.xmapUseSpecialCapsule + ": " + Strings.OnOffStatus(isUseCapsuleVip), 0);
        }

        [ChatCommand("xcsb")]
        internal static void ToggleUseCapsuleNormal()
        {
            isUseCapsuleNormal = !isUseCapsuleNormal;
            GameScr.info1.addInfo(Strings.xmapUseNormalCapsule + ": " + Strings.OnOffStatus(isUseCapsuleNormal), 0);
        }

        [ChatCommand("xmp"), HotkeyCommand('v')]
        internal static void ShowXmapMenu()
        {
            if (XmapController.gI.IsActing)
            {
                LogMod.writeLine("[xmap][info] Người chơi yêu cầu hủy xmap");

                XmapController.finishXmap();
                GameScr.info1.addInfo(Strings.xmapCanceled, 0);
                return;
            }

            XmapData.LoadGroupMaps();

            new MenuBuilder()
                .setChatPopup(string.Format(Strings.xmapChatPopup, TileMap.mapName, TileMap.mapID))
                .map(XmapData.groups, groupMap =>
                {
                    string caption = groupMap.names[groupMap.names.Length - 1];
                    if (groupMap.names.Length > mResources.language)
                        caption = groupMap.names[mResources.language];
                    return new MenuItem(caption, new MenuAction(() =>
                    {
                        XmapPanel.Show(groupMap.maps);
                    }));
                })
                .addItem(Strings.settings, new MenuAction(ShowXmapSettings))
                .start();
        }

        static void ShowXmapSettings()
        {
            new MenuBuilder()
                .setChatPopup(string.Format(Strings.xmapChatPopup, TileMap.mapName, TileMap.mapID))
                .addItem(Strings.xmapUseNormalCapsule + ": " + Strings.OnOffStatus(isUseCapsuleNormal), new MenuAction(ToggleUseCapsuleNormal))
                .addItem(Strings.xmapUseSpecialCapsule + ": " + Strings.OnOffStatus(isUseCapsuleVip), new MenuAction(ToggleUseCapsuleVip))
                .addItem(Strings.xmapUseAStar + ": " + Strings.OnOffStatus(isXmapAStar), new MenuAction(() =>
                {
                    isXmapAStar = !isXmapAStar;
                    GameScr.info1.addInfo(Strings.xmapUseAStar + ": " + Strings.OnOffStatus(isXmapAStar), 0);
                }))
                .addItem(Strings.xmapEditTimeout, new MenuAction(() =>
                {
                    ChatTextField.gI().strChat = Strings.timeout;
                    ChatTextField.gI().tfChat.name = Strings.timeout + " (10-300s)";
                    ChatTextField.gI().tfChat.setIputType(TField.INPUT_TYPE_NUMERIC);
                    ChatTextField.gI().startChat2(new XmapChatable(), string.Empty);
                    ChatTextField.gI().tfChat.setText(aStarTimeout.ToString());
                }))
                .start();
        }

        internal static void Info(string text)
        {
            if (XmapController.gI.IsActing)
            {
                if (LocalizedString.xmapCantGoHereKeywords.Any(lS => lS == text))
                {
                    XmapController.finishXmap();
                    GameScr.info1.addInfo(Strings.xmapCanceled, 0);
                }
                else if (text == LocalizedString.errorOccurred)
                    MoveMyChar(XmapUtils.getX(2), XmapUtils.getY(2));
            }
        }

        internal static void FixBlackScreen()
        {
            Controller.gI().loadCurrMap(0);
            Service.gI().finishLoadMap();
            Char.isLoadingMap = false;
        }

        internal static bool CanUseCapsuleNormal()
        {
            Char me = Char.myCharz();
            return isUseCapsuleNormal && me != null && !me.IsCharDead() && XmapUtils.hasItemCapsuleNormal();
        }

        internal static bool CanUseCapsuleVip()
        {
            Char me = Char.myCharz();
            return isUseCapsuleVip && me != null && !me.IsCharDead() && XmapUtils.hasItemCapsuleVip();
        }

        internal static int GetMapIdFromPanelXmap(string mapName)
        {
            return int.Parse(mapName.Split(':')[0]);
        }

        internal static void NextMap(MapNext mapNext)
        {
            switch (mapNext.type)
            {
                case TypeMapNext.AutoWaypoint:
                    NextMapAutoWaypoint(mapNext);
                    break;
                case TypeMapNext.NpcMenu:
                    NextMapNpcMenu(mapNext);
                    break;
                case TypeMapNext.NpcPanel:
                    NextMapNpcPanel(mapNext);
                    break;
                case TypeMapNext.Position:
                    NextMapPosition(mapNext);
                    break;
                case TypeMapNext.Capsule:
                    NextMapCapsule(mapNext);
                    break;
                case TypeMapNext.UseItem:
                    NextMapUseItem(mapNext);
                    break;
            }
        }

        internal static void NextMapAutoWaypoint(MapNext mapNext)
        {
            var waypoint = XmapUtils.findWaypoint(mapNext.to);
            if (waypoint == null)
            {
                XmapController.finishXmap();
                GameScr.info1.addInfo(Strings.xmapCantFindWay + "!", 0);
                return;
            }
            ChangeMap(waypoint);
        }

        internal static void NextMapNpcMenu(MapNext mapNext)
        {
            var npcId = mapNext.info[0];
            if (npcId == 38)
            {
                var flag = false;
                int vNpcSize = GameScr.vNpc != null ? GameScr.vNpc.size() : 0;
                for (int i = 0; i < vNpcSize; i++)
                {
                    var npc = GameScr.vNpc.elementAt(i) as Npc;
                    if (npc != null && npc.template != null && npc.template.npcTemplateId == npcId)
                    {
                        flag = true;
                        break;
                    }
                }
                if (!flag)
                {
                    Waypoint waypoint;
                    if (TileMap.mapID == 27 || TileMap.mapID == 29)
                        waypoint = XmapUtils.findWaypoint(28);
                    else
                    {
                        if (random.Next(27, 29) == 27)
                            waypoint = XmapUtils.findWaypoint(27);
                        else
                            waypoint = XmapUtils.findWaypoint(29);
                    }
                    if (waypoint == null)
                    {
                        XmapController.finishXmap();
                        GameScr.info1.addInfo(Strings.xmapCantFindWay + "!", 0);
                        return;
                    }
                    ChangeMap(waypoint);
                    return;
                }
            }
            // Dynamic label-scanning fallback for GokuSSJ (60) / Whis (56) -> Map 193 / 195
            // so Xmap stays accurate even if BE toggles FEATURE_NEW_MAPS_193_200 off.
            if ((npcId == 60 || npcId == 56) && (mapNext.to == 193 || mapNext.to == 195))
            {
                string targetTag = "(map " + mapNext.to + ")";
                if (GameCanvas.menu != null && GameCanvas.menu.showMenu && GameCanvas.menu.menuItems != null)
                {
                    for (int i = 0; i < GameCanvas.menu.menuItems.size(); i++)
                    {
                        Command cmd = GameCanvas.menu.menuItems.elementAt(i) as Command;
                        if (cmd == null || string.IsNullOrEmpty(cmd.caption))
                            continue;
                        string norm = cmd.caption.Replace("\n", " ").Replace("\r", " ").ToLowerInvariant();
                        bool matched = norm.Contains(targetTag)
                            || (mapNext.to == 193 && norm.Contains("vũ trụ 6"))
                            || (mapNext.to == 195 && norm.Contains("địa ngục"));
                        if (matched)
                        {
                            Service.gI().confirmMenu((short)npcId, (sbyte)i);
                            GameCanvas.menu.doCloseMenu();
                            Char.chatPopup = null;
                            pendingLabelNpcId = -1;
                            pendingLabelMapTo = -1;
                            pendingLabelOpenedAtMs = 0L;
                            return;
                        }
                    }
                }
                long nowMs = mSystem.currentTimeMillis();
                bool waitingThis = pendingLabelNpcId == npcId && pendingLabelMapTo == mapNext.to;
                if (!waitingThis || nowMs - pendingLabelOpenedAtMs > 1500L)
                {
                    pendingLabelNpcId = npcId;
                    pendingLabelMapTo = mapNext.to;
                    pendingLabelOpenedAtMs = nowMs;
                    Service.gI().openMenu(npcId);
                    return;
                }
                if (nowMs - pendingLabelOpenedAtMs < 1200L)
                    return;
                pendingLabelNpcId = -1;
                pendingLabelMapTo = -1;
                pendingLabelOpenedAtMs = 0L;
                if (GameCanvas.menu != null && GameCanvas.menu.showMenu)
                    GameCanvas.menu.doCloseMenu();
                XmapController.finishXmap();
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo("Không tìm thấy tùy chọn tới Map " + mapNext.to + " (có thể đang bị khóa)!", 0);
                return;
            }
            // Osin (44) map 52 -> 165 requires Bình hút năng lượng (#1795) in bag for select=1 menu slot.
            if (npcId == 44 && TileMap.mapID == 52 && mapNext.to == 165)
            {
                bool hasEnergyJar = false;
                Char me = Char.myCharz();
                if (me != null && me.arrItemBag != null)
                {
                    for (int i = 0; i < me.arrItemBag.Length; i++)
                    {
                        Item it = me.arrItemBag[i];
                        if (it != null && it.template != null && it.template.id == 1795 && it.quantity > 0)
                        {
                            hasEnergyJar = true;
                            break;
                        }
                    }
                }
                if (!hasEnergyJar)
                {
                    XmapController.finishXmap();
                    if (GameScr.info1 != null)
                        GameScr.info1.addInfo("Cần có Bình hút năng lượng (#1795) để tới Sa mạc hoang vu!", 0);
                    return;
                }
            }
            Service.gI().openMenu(npcId);
            for (int i = 1; i < mapNext.info.Length; i++)
            {
                int select = mapNext.info[i];
                Service.gI().confirmMenu((short)npcId, (sbyte)select);
            }
            Char.chatPopup = null;
        }

        private static int pendingLabelNpcId = -1;
        private static int pendingLabelMapTo = -1;
        private static long pendingLabelOpenedAtMs = 0L;

        internal static void ResetPendingState()
        {
            pendingLabelNpcId = -1;
            pendingLabelMapTo = -1;
            pendingLabelOpenedAtMs = 0L;
            isChangingMap = false;
            isMovingMyChar = false;
        }

        internal static void NextMapNpcPanel(MapNext mapNext)
        {
            var idNpc = mapNext.info[0];
            var selectMenu = mapNext.info[1];
            var selectPanel = mapNext.info[2];
            Service.gI().openMenu(idNpc);
            Service.gI().confirmMenu((short)idNpc, (sbyte)selectMenu);
            Service.gI().requestMapSelect(selectPanel);
        }

        internal static void NextMapPosition(MapNext mapNext)
        {
            if (mapNext.info == null || mapNext.info.Length < 2 || Char.isLoadingMap)
                return;
            var xPos = mapNext.info[0];
            var yPos = mapNext.info[1];
            if (TileMap.pxw > 32 && TileMap.pxh > TileMap.size)
            {
                xPos = Math.Max(16, Math.Min(xPos, TileMap.pxw - 16));
                yPos = Math.Max(0, Math.Min(yPos, TileMap.pxh - TileMap.size));
            }
            MoveMyChar(xPos, yPos);
            if (Utils.Distance(Char.myCharz().cx, Char.myCharz().cy, xPos, yPos) <= TileMap.size)
            {
                Service.gI().requestChangeMap();
                Service.gI().getMapOffline();
            }
        }

        private static long lastUseItemNavMs = 0L;

        internal static void NextMapUseItem(MapNext mapNext)
        {
            if (mapNext.info == null || mapNext.info.Length < 1 || Char.isLoadingMap)
                return;
            long nowMs = mSystem.currentTimeMillis();
            if (nowMs - lastUseItemNavMs < 6000L)
                return;
            lastUseItemNavMs = nowMs;
            Service.gI().useItem(0, 1, -1, (short)mapNext.info[0]);
        }

        internal static void NextMapCapsule(MapNext mapNext)
        {
            XmapUtils.mapCapsuleReturn = TileMap.mapID;
            var select = mapNext.info[0];
            Service.gI().requestMapSelect(select);
        }

        static void MoveMyChar(int x, int y)
        {
            if (Char.isLoadingMap || TileMap.size <= 0)
                return;
            if (TileMap.pxw > 32 && TileMap.pxh > TileMap.size)
            {
                x = Math.Max(16, Math.Min(x, TileMap.pxw - 16));
                y = Math.Max(0, Math.Min(y, TileMap.pxh - TileMap.size));
            }
            if (isXmapAStar)
            {
                if (isMovingMyChar)
                    return;
                isMovingMyChar = true;
                new Thread(() =>
                {
                    try
                    {
                        long startTime = mSystem.currentTimeMillis();
                        int size = TileMap.size;
                        Tile start = new Tile(Char.myCharz().cx / size, Char.myCharz().cy / size - 1);
                        Tile destination = new Tile(x / size, y / size);
                        var path = XmapAStar.FindPath(start, destination);
                        if (path.Count == 0)
                        {
                            XmapController.finishXmap();
                            GameScr.info1.addInfo(Strings.xmapCantFindWay, 0);
                            isMovingMyChar = false;
                            return;
                        }
                        while (path.Count > 0)
                        {
                            if (!XmapController.gI.IsActing || Char.myCharz() == null)
                                break;
                            if (mSystem.currentTimeMillis() - startTime > aStarTimeout * 1000)
                            {
                                isMovingMyChar = false;
                                return;
                            }
                            var tile = path.Pop();
                            int sleep = 0;
                            int xEnd = tile.x * size;
                            int yEnd = tile.y * size;
                            Char.myCharz().currentMovePoint = new MovePoint(xEnd, yEnd);
                            while (Utils.Distance(Char.myCharz().cx, Char.myCharz().cy, xEnd, yEnd) > size * 2)
                            {
                                if (!XmapController.gI.IsActing || Char.myCharz() == null)
                                    break;
                                if (mSystem.currentTimeMillis() - startTime > aStarTimeout * 1000)
                                {
                                    isMovingMyChar = false;
                                    return;
                                }
                                if (sleep % 500 == 0)
                                {
                                    if (sleep >= 2000)
                                    {
                                        xEnd = tile.x * size + random.Next(size / -2, size / 2);
                                        yEnd = tile.y * size + random.Next(size / -2, size / 2);
                                        sleep = 0;
                                    }
                                    if (Char.myCharz().currentMovePoint == null || Char.myCharz().currentMovePoint.xEnd != xEnd || Char.myCharz().currentMovePoint.yEnd != yEnd)
                                        Char.myCharz().currentMovePoint = new MovePoint(xEnd, yEnd);
                                }
                                Thread.Sleep(100);
                                sleep += 100;
                            }
                        }
                        Thread.Sleep(500);
                    }
                    catch (Exception ex) { UnityEngine.Debug.LogException(ex); }
                    isMovingMyChar = false;
                })
                { IsBackground = true }.Start();
            }
            else
                Utils.TeleportMyChar(x, y);
        }

        static void ChangeMap(Waypoint waypoint)
        {
            if (waypoint == null || Char.isLoadingMap || TileMap.size <= 0)
                return;
            if (isXmapAStar)
            {
                if (isChangingMap)
                    return;
                isChangingMap = true;
                new Thread(() =>
                {
                    try
                    {
                        int size = TileMap.size;
                        Tile start = new Tile(Char.myCharz().cx / size, Char.myCharz().cy / size - 1);
                        Tile destination = new Tile(waypoint.GetXInsideMap() / size, waypoint.minY / size);
                        var path = XmapAStar.FindPath(start, destination);
                        if (path.Count == 0)
                        {
                            XmapController.finishXmap();
                            GameScr.info1.addInfo(Strings.xmapCantFindWay, 0);
                            isChangingMap = false;
                            return;
                        }
                        long startTime = mSystem.currentTimeMillis();
                        int mapId = TileMap.mapID;
                        while (path.Count > 0)
                        {
                            if (!XmapController.gI.IsActing)
                                break;
                            if (TileMap.mapID != mapId)
                                break;
                            if (mSystem.currentTimeMillis() - startTime > aStarTimeout * 1000)
                            {
                                Utils.ChangeMap(waypoint);
                                isChangingMap = false;
                                return;
                            }
                            var tile = path.Pop();
                            int sleep = 0;
                            int xEnd = tile.x * size;
                            int yEnd = tile.y * size;
                            Char.myCharz().currentMovePoint = new MovePoint(xEnd, yEnd);
                            while (Utils.Distance(Char.myCharz().cx, Char.myCharz().cy, xEnd, yEnd) > size * 2)
                            {
                                if (!XmapController.gI.IsActing)
                                    break;
                                if (TileMap.mapID != mapId)
                                    break;
                                if (mSystem.currentTimeMillis() - startTime > aStarTimeout * 1000)
                                {
                                    Utils.ChangeMap(waypoint);
                                    isChangingMap = false;
                                    return;
                                }
                                if (sleep % 500 == 0)
                                {
                                    if (sleep >= 1500)
                                    {
                                        int mutation;
                                        do
                                            mutation = random.Next(-2, 3);
                                        while (mutation == 0);
                                        xEnd = tile.x * size + mutation * size / 2;
                                        do
                                            mutation = random.Next(-2, 3);
                                        while (mutation == 0);
                                        yEnd = tile.y * size + mutation * size / 2;
                                    }
                                    if (sleep >= 5000)
                                    {
                                        start = new Tile(Char.myCharz().cx / size, Char.myCharz().cy / size - 1);
                                        path = XmapAStar.FindPath(start, destination);
                                        if (path.Count == 0)
                                        {
                                            XmapController.finishXmap();
                                            GameScr.info1.addInfo(Strings.xmapCantFindWay, 0);
                                            isChangingMap = false;
                                            return;
                                        }
                                        sleep = 0;
                                        break;
                                    }
                                    if (Char.myCharz().currentMovePoint == null || Char.myCharz().currentMovePoint.xEnd != xEnd || Char.myCharz().currentMovePoint.yEnd != yEnd)
                                        Char.myCharz().currentMovePoint = new MovePoint(xEnd, yEnd);
                                }
                                Thread.Sleep(100);
                                sleep += 100;
                            }
                        }
                        if (Char.myCharz() != null
                            && Utils.Distance(Char.myCharz().cx, Char.myCharz().cy, waypoint.GetXInsideMap(), waypoint.minY) <= size * 2
                            && waypoint.popup != null && waypoint.popup.command != null)
                            waypoint.popup.command.performAction();
                        Thread.Sleep(500);
                        //Utils.requestChangeMap(waypoint);
                    }
                    catch (Exception ex) { UnityEngine.Debug.LogException(ex); }
                    isChangingMap = false;
                })
                { IsBackground = true }.Start();
            }
            else
                Utils.ChangeMap(waypoint);
        }
    }
}
