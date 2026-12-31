using System;
using System.Text;
using Mod.R;

namespace Mod.Xmap
{
    internal class XmapUtils
    {
        internal static int mapCapsuleReturn = -1;

        internal static readonly short ID_ITEM_CAPSULE_VIP = 194;
        internal static readonly short ID_ITEM_CAPSULE_NORMAL = 193;

        internal static readonly int ID_MAP_HOME_BASE = 21;
        internal static readonly int ID_MAP_LANG_BASE = 7;
        internal static readonly int ID_MAP_TTVT_BASE = 24;

        internal static int getX(sbyte type)
        {
            if (TileMap.vGo == null)
                return 0;
            for (int i = 0; i < TileMap.vGo.size(); i++)
            {
                Waypoint waypoint = TileMap.vGo.elementAt(i) as Waypoint;
                if (waypoint == null)
                    continue;
                if (waypoint.maxX < 60 && type == 0)
                    return 15;
                if (waypoint.minX > TileMap.pxw - 60 && type == 2)
                    return Math.Max(15, TileMap.pxw - 15);
            }
            return 0;
        }

        internal static int getY(sbyte type)
        {
            if (TileMap.vGo == null)
                return 0;
            for (int i = 0; i < TileMap.vGo.size(); i++)
            {
                Waypoint waypoint = TileMap.vGo.elementAt(i) as Waypoint;
                if (waypoint == null)
                    continue;
                if (waypoint.maxX < 60 && type == 0)
                    return Math.Max(0, Math.Min(waypoint.maxY, Math.Max(0, TileMap.pxh - TileMap.size)));
                if (waypoint.minX > TileMap.pxw - 60 && type == 2)
                    return Math.Max(0, Math.Min(waypoint.maxY, Math.Max(0, TileMap.pxh - TileMap.size)));
            }
            return 0;
        }

        private static string[] cachedMapNamesRef;
        private static int cachedMapNamesLen = -1;
        private static bool cachedHasGap150;

        private static bool HasServerMapGap150()
        {
            string[] names = TileMap.mapNames;
            if (names == null)
                return false;
            if (ReferenceEquals(names, cachedMapNamesRef) && names.Length == cachedMapNamesLen)
                return cachedHasGap150;
            cachedMapNamesRef = names;
            cachedMapNamesLen = names.Length;
            cachedHasGap150 = names.Length > 150
                && names[150] != null
                && names[150].IndexOf("bóng tối", StringComparison.OrdinalIgnoreCase) >= 0;
            return cachedHasGap150;
        }

        internal static string GetMapNameById(int mapId)
        {
            if (TileMap.mapNames == null || mapId < 0)
                return $"Map {mapId}";
            int idx = mapId;
            if (HasServerMapGap150())
            {
                if (mapId >= 183)
                    idx = mapId - 17;
                else if (mapId >= 151)
                    idx = mapId - 1;
            }
            if (idx >= 0 && idx < TileMap.mapNames.Length && !string.IsNullOrEmpty(TileMap.mapNames[idx]))
                return TileMap.mapNames[idx];
            return $"Map {mapId}";
        }

        internal static int IndexToMapId(int index)
        {
            if (index < 0)
                return -1;
            if (HasServerMapGap150())
            {
                if (index >= 166)
                    return index + 17;
                if (index >= 150)
                    return index + 1;
            }
            return index;
        }

        internal static Waypoint findWaypoint(int idMap)
        {
            if (TileMap.vGo == null)
                return null;
            string targetName = GetMapNameById(idMap);
            for (int i = 0; i < TileMap.vGo.size(); i++)
            {
                Waypoint waypoint = TileMap.vGo.elementAt(i) as Waypoint;
                if (waypoint == null)
                    continue;
                string textPopup = Utils.getTextPopup(waypoint.popup);
                if (textPopup != null && textPopup.Equals(targetName, StringComparison.OrdinalIgnoreCase))
                    return waypoint;
            }
            // Pass 2: alias / partial match (e.g., map 197 "Vực Băng & Biển Sâu Ma Giới" vs waypoint "Vực Băng Ma Giới")
            for (int i = 0; i < TileMap.vGo.size(); i++)
            {
                Waypoint waypoint = TileMap.vGo.elementAt(i) as Waypoint;
                if (waypoint == null)
                    continue;
                string textPopup = Utils.getTextPopup(waypoint.popup);
                if (string.IsNullOrEmpty(textPopup))
                    continue;
                if (idMap == 197 && textPopup.IndexOf("Vực Băng", StringComparison.OrdinalIgnoreCase) >= 0)
                    return waypoint;
                if (textPopup.Length >= 4 && !string.IsNullOrEmpty(targetName)
                    && (targetName.IndexOf(textPopup, StringComparison.OrdinalIgnoreCase) >= 0
                        || textPopup.IndexOf(targetName, StringComparison.OrdinalIgnoreCase) >= 0))
                    return waypoint;
            }
            return null;
        }

        internal static int getMapIdFromName(string mapName, string planetName = null)
        {
            if (string.IsNullOrEmpty(mapName) || TileMap.mapNames == null)
                return -1;
            string cleaned = mapName.Trim();
            int offset = Char.myCharz().cgender;
            if (cleaned.Equals(LocalizedString.goHome))
                return ID_MAP_HOME_BASE + offset;
            if (cleaned.Equals(LocalizedString.spaceshipStation))
                return ID_MAP_TTVT_BASE + offset;

            if (cleaned.StartsWith("Về chỗ cũ:", StringComparison.OrdinalIgnoreCase))
            {
                cleaned = cleaned.Substring("Về chỗ cũ:".Length).Trim();
                if (mapCapsuleReturn >= 0 && GetMapNameById(mapCapsuleReturn).Equals(cleaned, StringComparison.OrdinalIgnoreCase))
                    return mapCapsuleReturn;
            }
            else if (LocalizedString.backTo.ContainsReversed(cleaned))
            {
                cleaned = LocalizedString.backTo.Replace(cleaned, "").Trim();
                if (mapCapsuleReturn >= 0 && GetMapNameById(mapCapsuleReturn).Equals(cleaned, StringComparison.OrdinalIgnoreCase))
                    return mapCapsuleReturn;
                if (cleaned == LocalizedString.stoneForest)
                    return -1;
            }

            if (cleaned.Equals("Vách núi Aru", StringComparison.OrdinalIgnoreCase))
                return 42;
            if (cleaned.Equals("Vách núi Moori", StringComparison.OrdinalIgnoreCase))
                return 43;
            if (cleaned.Equals("Rừng đá", StringComparison.OrdinalIgnoreCase))
            {
                if (!string.IsNullOrEmpty(planetName) && planetName.IndexOf("Nappa", StringComparison.OrdinalIgnoreCase) >= 0)
                    return 77;
                return 36;
            }
            if (cleaned.Equals("Trạm tàu vũ trụ", StringComparison.OrdinalIgnoreCase))
            {
                if (!string.IsNullOrEmpty(planetName))
                {
                    if (planetName.IndexOf("Nam", StringComparison.OrdinalIgnoreCase) >= 0)
                        return 25;
                    if (planetName.IndexOf("Xayda", StringComparison.OrdinalIgnoreCase) >= 0
                        || planetName.IndexOf("Saiya", StringComparison.OrdinalIgnoreCase) >= 0)
                        return 26;
                    if (planetName.IndexOf("Trái", StringComparison.OrdinalIgnoreCase) >= 0
                        || planetName.IndexOf("Earth", StringComparison.OrdinalIgnoreCase) >= 0)
                        return 24;
                }
                return ID_MAP_TTVT_BASE + offset;
            }
            if (cleaned.Equals("Thành phố Santa", StringComparison.OrdinalIgnoreCase))
                return 126;
            if (cleaned.Equals("Thánh địa Kaio", StringComparison.OrdinalIgnoreCase))
                return 50;

            for (int i = 0; i < TileMap.mapNames.Length; i++)
                if (TileMap.mapNames[i] != null && cleaned.Equals(TileMap.mapNames[i]))
                    return IndexToMapId(i);
            for (int i = 0; i < TileMap.mapNames.Length; i++)
                if (TileMap.mapNames[i] != null && cleaned.Equals(TileMap.mapNames[i], StringComparison.OrdinalIgnoreCase))
                    return IndexToMapId(i);
            return -1;
        }

        internal static int getIdMapHome(int cgender) => ID_MAP_HOME_BASE + cgender;

        internal static int getIdMapLang(int cgender) => ID_MAP_LANG_BASE * cgender;

        internal static bool hasItemCapsuleVip()
        {
            Char me = Char.myCharz();
            Item[] items = me != null ? me.arrItemBag : null;
            if (items == null)
                return false;
            for (int i = 0; i < items.Length; i++)
                if (items[i] != null && items[i].template != null && items[i].template.id == ID_ITEM_CAPSULE_VIP)
                    return true;
            return false;
        }

        internal static bool hasItemCapsuleNormal()
        {
            Char me = Char.myCharz();
            Item[] items = me != null ? me.arrItemBag : null;
            if (items == null)
                return false;
            for (int i = 0; i < items.Length; i++)
                if (items[i] != null && items[i].template != null && items[i].template.id == ID_ITEM_CAPSULE_NORMAL)
                    return true;
            return false;
        }

        internal static bool hasItemNhanThoiKhong()
        {
            Char me = Char.myCharz();
            Item[] items = me != null ? me.arrItemBag : null;
            if (items == null)
                return false;
            for (int i = 0; i < items.Length; i++)
                if (items[i] != null && items[i].template != null && items[i].template.id == 992)
                    return true;
            return false;
        }
    }
}