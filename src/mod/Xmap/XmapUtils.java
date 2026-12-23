package mod.Xmap;

import nro.TileMap;

public class XmapUtils {

   private static boolean hasServerMapGap150() {
      return TileMap.mapNames != null
              && TileMap.mapNames.length > 150
              && TileMap.mapNames[150] != null
              && TileMap.mapNames[150].toLowerCase().indexOf("bóng tối") >= 0;
   }

   public static String getMapNameById(int mapId) {
      if (TileMap.mapNames == null || mapId < 0) {
         return "Map " + mapId;
      }
      int idx = mapId;
      if (hasServerMapGap150()) {
         if (mapId >= 183) {
            idx = mapId - 17;
         } else if (mapId >= 151) {
            idx = mapId - 1;
         }
      }
      if (idx >= 0 && idx < TileMap.mapNames.length && TileMap.mapNames[idx] != null && TileMap.mapNames[idx].length() > 0) {
         return TileMap.mapNames[idx];
      }
      return "Map " + mapId;
   }

   public static int indexToMapId(int index) {
      if (index < 0) {
         return -1;
      }
      if (hasServerMapGap150()) {
         if (index >= 166) {
            return index + 17;
         }
         if (index >= 150) {
            return index + 1;
         }
      }
      return index;
   }

   public static String getMapName(int mapID) {
      String text;
      switch (mapID) {
         case 129:
            text = getMapNameById(mapID) + " 23\n[" + mapID + "]";
            break;
         case 113:
            text = "Siêu hạng\n[" + mapID + "]";
            break;
         default:
            text = getMapNameById(mapID) + "\n[" + mapID + "]";
            break;
      }
      return text;
   }

   public static void loadMapLeft() {
      XmapNavigator.loadMapLeft();
   }

   public static void loadMapCenter() {
      XmapNavigator.loadMapCenter();
   }

   public static void loadMapRight() {
      XmapNavigator.loadMapRight();
   }
}