using System;
using System.Collections.Generic;
using System.IO;
using System.Linq;
using System.Threading;
using Mod.ModHelper;
using UnityEngine;

namespace Mod.Xmap
{
    internal class XmapData
    {
        const int ID_MAP_SIEU_THI = 84;
        const int ID_MAP_TPVGT = 19;
        const int ID_MAP_TO_COLD = 109;

        internal List<MapNext>[] links;
        internal bool isLoaded;

        internal XmapData()
        {
            int cap = Math.Max(TileMap.mapNames != null ? TileMap.mapNames.Length + 32 : 256, 256);
            links = new List<MapNext>[cap];
            for (int i = 0; i < links.Length; i++)
                links[i] = new List<MapNext>();
        }

        internal void Load()
        {
            try
            {
                LoadLinks();
                LoadLinksAutoWaypoint();
                AddLinksHome();
                LoadLinkSieuThi();
                LoadLinkToCold();
                LoadLinkNhanThoiKhong();
            }
            catch (Exception ex)
            {
                LogMod.writeLine($"[xmap][err] Lỗi khởi tạo dữ liệu Xmap\n{ex}");
            }
            finally
            {
                isLoaded = true;
            }
        }

        #region Groups
        internal static List<GroupMap> groups = new List<GroupMap>();

        static void RemoveMapsHomeInGroupMaps()
        {
            foreach (var groupMap in groups)
            {
                switch (Char.myCharz().cgender)
                {
                    case 0:
                        groupMap.maps.Remove(22);
                        groupMap.maps.Remove(23);
                        break;
                    case 1:
                        groupMap.maps.Remove(21);
                        groupMap.maps.Remove(23);
                        break;
                    default:
                        groupMap.maps.Remove(21);
                        groupMap.maps.Remove(22);
                        break;
                }
            }
        }

        static void LoadGroupMaps(TextReader reader)
        {
            using (reader)
            {
                string textLine;
                string textLine2;
                while ((textLine = reader.ReadLine()) != null)
                {
                    textLine = textLine.Trim();
                    if (textLine.StartsWith("#") || textLine == "")
                        continue;
                    string raw2 = reader.ReadLine();
                    if (raw2 == null)
                        break;
                    textLine2 = raw2.Trim();
                    if (textLine2.Length == 0)
                        continue;
                    string[] textData = textLine2.Split(' ');
                    var data = Array.ConvertAll(textData, int.Parse).ToList();
                    string[] groupNames = textLine.Split('|');
                    if (groups.Any(gM => gM.names.SequenceEqual(groupNames)))
                    {
                        GroupMap groupMap = groups.First(gM => gM.names.SequenceEqual(groupNames));
                        foreach (var item in data)
                        {
                            if (groupMap.maps.Contains(item))
                                continue;
                            groupMap.maps.Add(item);
                        }
                    }
                    else
                        groups.Add(new GroupMap(groupNames, data));
                }
            }
        }

        static void LoadGroupMapsFromFile(string path)
        {
            path = Path.Combine(Utils.GetRootDataPath(), path);
            try
            {
                LoadGroupMaps(new StreamReader(path));
            }
            catch { }
            RemoveMapsHomeInGroupMaps();
        }

        static void LoadGroupMapsFromResource()
        {
            try
            {
                TextAsset textAsset = Resources.Load<TextAsset>("TextData/GroupMapsXmap");
                if (textAsset != null)
                    LoadGroupMaps(new StringReader(textAsset.text));
            }
            catch (Exception e)
            {
                if (GameScr.info1 != null)
                    GameScr.info1.addInfo(e.Message, 0);
            }
            RemoveMapsHomeInGroupMaps();
        }

        internal static void LoadGroupMaps()
        {
            groups.Clear();
            LoadGroupMapsFromResource();
            LoadGroupMapsFromFile("TextData\\GroupMapsXmap.txt");
        }
        #endregion

        #region Manual Links
        void LoadLinks(TextReader reader)
        {
            using (reader)
            {
                string textLine;
                while ((textLine = reader.ReadLine()) != null)
                {
                    textLine = textLine.Trim();
                    if (textLine.StartsWith("#") || textLine.Equals(""))
                        continue;
                    var data = Array.ConvertAll(textLine.Split(' '), int.Parse);
                    if (data.Length < 3)
                        continue;
                    var mapStart = data[0];
                    var to = data[1];
                    var typeMapNext = (TypeMapNext)data[2];
                    var lenInfo = data.Length - 3;
                    var info = new int[lenInfo];
                    Array.Copy(data, 3, info, 0, lenInfo);
                    if (mapStart >= 0 && mapStart < links.Length && to >= 0 && to < links.Length)
                        links[mapStart].Add(new MapNext(mapStart, to, typeMapNext, info));
                }
            }
        }

        void LoadLinksFromFile(string path)
        {
            path = Path.Combine(Utils.GetRootDataPath(), path);
            try
            {
                LoadLinks(new StreamReader(path));
            }
            catch (Exception e)
            {
                LogMod.writeLine($"[xmap][error] Lỗi đọc links từ tệp {path}\n{e}");
            }
        }

        void LoadLinksFromResource()
        {
            TextAsset textAsset = Resources.Load<TextAsset>("TextData/LinkMapsXmap");
            if (textAsset != null)
                LoadLinks(new StringReader(textAsset.text));
        }

        void LoadLinks()
        {
            LoadLinksFromResource();
            LoadLinksFromFile("TextData\\LinkMapsXmap.txt");
        }

        internal void LoadLinkMapCapsule()
        {
            short itemId;
            if (Pk9rXmap.CanUseCapsuleVip())
            {
                LogMod.writeLine($"[xmap][dbg] Sử dụng capsule đặc biệt");
                itemId = XmapUtils.ID_ITEM_CAPSULE_VIP;
            }
            else if (Pk9rXmap.CanUseCapsuleNormal())
            {
                LogMod.writeLine($"[xmap][dbg] Sử dụng capsule thường");
                itemId = XmapUtils.ID_ITEM_CAPSULE_NORMAL;
            }
            else
                return;

            var mapStart = TileMap.mapID;
            if (mapStart < 0 || mapStart >= links.Length)
                return;

            MainThreadDispatcher.Dispatch(() =>
            {
                if (GameCanvas.panel != null)
                {
                    GameCanvas.panel.mapNames = null;
                    GameCanvas.panel.planetNames = null;
                }
                Service.gI().useItem(0, 1, -1, itemId);
            });

            int waited = 0;
            while (waited < 1500 && XmapController.gI.IsActing)
            {
                var panelNow = GameCanvas.panel;
                if (panelNow != null && panelNow.mapNames != null && panelNow.mapNames.Length > 0)
                    break;
                Thread.Sleep(50);
                waited += 50;
            }

            var panel = GameCanvas.panel;
            var mapNamesSrc = panel != null ? panel.mapNames : null;
            var planetNamesSrc = panel != null ? panel.planetNames : null;
            if (mapNamesSrc == null || mapNamesSrc.Length == 0)
                return;
            var mapNames = (string[])mapNamesSrc.Clone();
            var planetNames = planetNamesSrc != null ? (string[])planetNamesSrc.Clone() : null;

            var length = mapNames.Length;
            for (int select = 0; select < length; select++)
            {
                string planet = (planetNames != null && select < planetNames.Length) ? planetNames[select] : null;
                var to = XmapUtils.getMapIdFromName(mapNames[select], planet);
                if (to >= 0 && to < links.Length && to != mapStart)
                    links[mapStart].Add(new MapNext(mapStart, to, TypeMapNext.Capsule, info: new int[] { select }));
            }
        }
        #endregion

        #region Auto Links
        void LoadLinksAutoWaypoint(TextReader reader)
        {
            using (reader)
            {
                string textLine;
                while ((textLine = reader.ReadLine()) != null)
                {
                    textLine = textLine.Trim();
                    if (textLine.StartsWith("#") || textLine.Equals(""))
                        continue;
                    var data = Array.ConvertAll(textLine.Split(' '), int.Parse);

                    int length = data.Length;
                    for (int i = 0; i < length; i++)
                    {
                        var mapStart = data[i];
                        if (mapStart < 0 || mapStart >= links.Length)
                            continue;
                        if (i != 0 && data[i - 1] >= 0 && data[i - 1] < links.Length)
                            links[mapStart].Add(new MapNext(mapStart, to: data[i - 1], TypeMapNext.AutoWaypoint, new int[0]));
                        if (i != length - 1 && data[i + 1] >= 0 && data[i + 1] < links.Length)
                            links[mapStart].Add(new MapNext(mapStart, to: data[i + 1], TypeMapNext.AutoWaypoint, new int[0]));
                    }
                }
            }
        }

        void LoadLinksAutoWaypointFromResource()
        {
            try
            {
                TextAsset textAsset = Resources.Load<TextAsset>("TextData/AutoLinkMapsWaypoint");
                if (textAsset != null)
                    LoadLinksAutoWaypoint(new StringReader(textAsset.text));
            }
            catch (Exception e)
            {
                LogMod.writeLine($"[xmap][error] Lỗi đọc links autowaypoint từ resource\n{e}");
            }
        }

        void LoadLinksAutoWaypointFromFile(string path)
        {
            path = Path.Combine(Utils.GetRootDataPath(), path);
            try
            {
                LoadLinksAutoWaypoint(new StreamReader(path));
            }
            catch (Exception e)
            {
                LogMod.writeLine($"[xmap][error] Lỗi đọc links autowaypoint từ tệp {path}\n{e}");
            }
        }

        void LoadLinksAutoWaypoint()
        {
            LoadLinksAutoWaypointFromResource();
            LoadLinksAutoWaypointFromFile("TextData\\AutoLinkMapsWaypoint.txt");
        }

        void AddLinksHome()
        {
            if (Char.myCharz() == null)
                return;
            int cgender = Char.myCharz().cgender;
            int mapHome = XmapUtils.getIdMapHome(cgender);
            int mapLang = XmapUtils.getIdMapLang(cgender);
            links[mapHome].Add(new MapNext(mapHome, mapLang, TypeMapNext.AutoWaypoint, null));
            links[mapLang].Add(new MapNext(mapLang, mapHome, TypeMapNext.AutoWaypoint, null));
        }

        void LoadLinkSieuThi()
        {
            if (Char.myCharz() == null)
                return;
            const int npcId = 10;
            const int select = 0;
            int offset = Char.myCharz().cgender;
            int mapTTVT = XmapUtils.ID_MAP_TTVT_BASE + offset;
            int[] info = new int[] { npcId, select };
            links[ID_MAP_SIEU_THI].Add(new MapNext(ID_MAP_SIEU_THI, mapTTVT, TypeMapNext.NpcMenu, info));
        }

        void LoadLinkToCold()
        {
            const int npcId = 12;
            const int select = 0;
            int[] info = new int[] { npcId, select };
            links[ID_MAP_TPVGT].Add(new MapNext(ID_MAP_TPVGT, ID_MAP_TO_COLD, TypeMapNext.NpcMenu, info));
        }

        void LoadLinkNhanThoiKhong()
        {
            if (!XmapUtils.hasItemNhanThoiKhong())
                return;
            int curMap = TileMap.mapID;
            int[] info = new int[] { 992 };
            if (curMap >= 0 && curMap < links.Length && (curMap < 160 || curMap > 163))
                links[curMap].Add(new MapNext(curMap, 160, TypeMapNext.UseItem, info));
            for (int m = 160; m <= 163; m++)
            {
                if (m < links.Length)
                    links[m].Add(new MapNext(m, 80, TypeMapNext.UseItem, info));
            }
        }
        #endregion

        //void addLinkMap(int idMapStart, int idMapNext, TypeMapNext type, int[] info)
        //{
        //    links[idMapStart].Add(new(idMapNext, type, info));
        //}
    }
}
