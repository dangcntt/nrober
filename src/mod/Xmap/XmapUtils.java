package mod.Xmap;

import nro.TileMap;

public class XmapUtils {

   public static String getMapName(int mapID) {
      String text;
      switch (mapID) {
         case 129:
            text = TileMap.mapNames[mapID] + " 23\n[" + mapID + "]";
            break;
         case 113:
            text = "Siêu hạng\n[" + mapID + "]";
            break;
         default:
            text = TileMap.mapNames[mapID] + "\n[" + mapID + "]";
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