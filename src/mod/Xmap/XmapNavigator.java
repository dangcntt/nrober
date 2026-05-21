package mod.Xmap;

import mod.UtilsGame.CollectionsLib.ArrayList;
import mod.UtilsGame.PathUtils;
import nro.*;

public class XmapNavigator {

   private static int[] wayPointMapLeft;
   private static int[] wayPointMapCenter;
   private static int[] wayPointMapRight;

   public static void gotoMap(int mapID) {
      Integer key = new Integer(TileMap.mapID);
      if (!XmapData.linkMaps.containsKey(key)) {
         return;
      }

      NextMap nextMap = null;
      NextMap nextMap2 = null;

      ArrayList list = (ArrayList) XmapData.linkMaps.get(key);
      for (int i = 0; i < list.size(); i++) {
         NextMap item = (NextMap) list.get(i);
         if (item.MapID == mapID) {
            if (item.Npc != -1 || item.walk) {
               nextMap = item;
               break;
            }
            if (item.Npc == -1 && item.Index == -1 && !item.walk) {
               nextMap2 = item;
            }
         }
      }

      if (nextMap != null) {
         nextMap.GotoMap();
      } else if (nextMap2 != null) {
         nextMap2.GotoMap();
      }
   }

   public static void loadMapLeft() {
      loadMap(0);
   }

   public static void loadMapCenter() {
      loadMap(2);
   }

   public static void loadMapRight() {
      loadMap(1);
   }

   private static void loadMap(int position) {
      if (XmapData.isNRDMap(TileMap.mapID)) {
         teleportInNRDMap(position);
         return;
      }

      loadWaypointsInMap();

      int targetX = 0;
      int targetY = 0;

      switch (position) {
         case 0:
            if (wayPointMapLeft[0] != 0 && wayPointMapLeft[1] != 0) {
               targetX = wayPointMapLeft[0];
               targetY = wayPointMapLeft[1];
            } else {
               targetX = 60;
               targetY = getYGround(60);
            }
            break;

         case 1:
            if (wayPointMapRight[0] != 0 && wayPointMapRight[1] != 0) {
               targetX = wayPointMapRight[0];
               targetY = wayPointMapRight[1];
            } else {
               targetX = TileMap.pxw - 60;
               targetY = getYGround(TileMap.pxw - 60);
            }
            break;

         case 2:
            if (wayPointMapCenter[0] != 0 && wayPointMapCenter[1] != 0) {
               targetX = wayPointMapCenter[0];
               targetY = wayPointMapCenter[1];
            } else {
               targetX = TileMap.pxw / 2;
               targetY = getYGround(TileMap.pxw / 2);
            }
            break;
      }

      PathUtils.teleportTo(targetX, targetY);

      if (TileMap.mapID != 7 && TileMap.mapID != 14 && TileMap.mapID != 0) {
         Service.gI().requestChangeMap();
      } else {
         Service.gI().getMapOffline();
      }
   }

   private static void loadWaypointsInMap() {
      resetSavedWaypoints();
      int waypointCount = TileMap.vGo.size();

      if (waypointCount == 2) {
         Waypoint wp0 = (Waypoint) TileMap.vGo.elementAt(0);
         Waypoint wp1 = (Waypoint) TileMap.vGo.elementAt(1);

         if ((wp0.maxX < 60 && wp1.maxX < 60) || (wp0.minX > TileMap.pxw - 60 && wp1.minX > TileMap.pxw - 60)) {
            wayPointMapLeft[0] = wp0.minX + 15;
            wayPointMapLeft[1] = wp0.maxY;
            wayPointMapRight[0] = wp1.maxX - 15;
            wayPointMapRight[1] = wp1.maxY;
         }
         else if (wp0.maxX < wp1.maxX) {
            wayPointMapLeft[0] = wp0.minX + 15;
            wayPointMapLeft[1] = wp0.maxY;
            wayPointMapRight[0] = wp1.maxX - 15;
            wayPointMapRight[1] = wp1.maxY;
         } else {
            wayPointMapLeft[0] = wp1.minX + 15;
            wayPointMapLeft[1] = wp1.maxY;
            wayPointMapRight[0] = wp0.maxX - 15;
            wayPointMapRight[1] = wp0.maxY;
         }
         return;
      }

      for (int i = 0; i < waypointCount; i++) {
         Waypoint waypoint = (Waypoint) TileMap.vGo.elementAt(i);

         if (waypoint.maxX < 60) {
            wayPointMapLeft[0] = waypoint.minX + 15;
            wayPointMapLeft[1] = waypoint.maxY;
         } else if (waypoint.minX > TileMap.pxw - 60) {
            wayPointMapRight[0] = waypoint.maxX - 15;
            wayPointMapRight[1] = waypoint.maxY;
         } else {
            wayPointMapCenter[0] = waypoint.minX + 15;
            wayPointMapCenter[1] = waypoint.maxY;
         }
      }
   }

   private static void resetSavedWaypoints() {
      wayPointMapLeft = new int[2];
      wayPointMapCenter = new int[2];
      wayPointMapRight = new int[2];
   }

   public static int getYGround(int x) {
      int y = 50;
      int attempts = 0;

      while (attempts < 30) {
         attempts++;
         y += 24;

         if (TileMap.tileTypeAt(x, y, 2)) {
            if (y % 24 != 0) {
               y -= y % 24;
            }
            break;
         }
      }
      return y;
   }

   private static void teleportInNRDMap(int position) {
      switch (position) {
         case 0:
            PathUtils.teleportTo(60, getYGround(60));
            break;

         case 1:
            PathUtils.teleportTo(TileMap.pxw - 60, getYGround(TileMap.pxw - 60));
            break;

         case 2:
            for (int i = 0; i < GameScr.vNpc.size(); i++) {
               Npc npc = (Npc) GameScr.vNpc.elementAt(i);
               if (npc.template.npcTemplateId >= 30 && npc.template.npcTemplateId <= 36) {
                  Char.myCharz().npcFocus = npc;
                  PathUtils.teleportTo(npc.cx, npc.cy - 3);
                  break;
               }
            }
            break;
      }
   }
}