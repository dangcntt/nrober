package mod.Xmap;

import mod.UtilsGame.CollectionsLib.ArrayList;
import mod.UtilsGame.CollectionsLib.LinkedList;
import mod.UtilsGame.CollectionsLib.HashMap;
import nro.Char;
import nro.ItemTime;
import nro.TileMap;

public class XmapPathfinder {

   private static class PathNode {
      int[] path;

      PathNode(int[] path) {
         this.path = path;
      }
   }

   public static int[] findWay(int mapID) {
      ArrayList validPaths = new ArrayList();
      LinkedList queue = new LinkedList();
      HashMap visited = new HashMap();

      int[] startPath = new int[]{TileMap.mapID};
      queue.add(new PathNode(startPath));
      visited.put(new Integer(TileMap.mapID), Boolean.TRUE);

      long cPower = Char.myCharz().cPower;
      boolean canGoCold = Char.myCharz().taskMaint.taskId > 30;

      while (!queue.isEmpty()) {
         PathNode node = (PathNode) queue.removeFirst();
         int[] currentPath = node.path;
         int currentMap = currentPath[currentPath.length - 1];

         if (currentMap == mapID) {
            if (isValidPath(currentPath, cPower, canGoCold)) {
               validPaths.add(currentPath);
            }
         } else {
            Integer currentKey = new Integer(currentMap);
            if (!XmapData.linkMaps.containsKey(currentKey)) {
               continue;
            }

            ArrayList nextMaps = (ArrayList) XmapData.linkMaps.get(currentKey);
            for (int i = 0; i < nextMaps.size(); i++) {
               NextMap nextMap = (NextMap) nextMaps.get(i);
               int nextMapID = nextMap.MapID;
               Integer nextKey = new Integer(nextMapID);

               if (currentMap == 19 && nextMapID == 109 && !canGoCold) {
                  if (!visited.containsKey(nextKey)) {
                     visited.put(nextKey, Boolean.TRUE);
                     int[] newPath = appendToPath(currentPath, nextMapID);
                     queue.add(new PathNode(newPath));
                  }
               }
               else if (!visited.containsKey(nextKey) &&
                       (canGoCold || nextMapID < 105 || nextMapID > 110)) {
                  visited.put(nextKey, Boolean.TRUE);
                  int[] newPath = appendToPath(currentPath, nextMapID);
                  queue.add(new PathNode(newPath));
               }
            }
         }
      }

      int shortestLength = Integer.MAX_VALUE;
      int[] result = null;
      for (int i = 0; i < validPaths.size(); i++) {
         int[] path = (int[]) validPaths.get(i);
         if (path.length < shortestLength) {
            shortestLength = path.length;
            result = path;
         }
      }
      return result;
   }

   private static boolean isValidPath(int[] path, long cPower, boolean canGoCold) {
      if (hasWayGoFutureAndBack(path)) {
         return false;
      }

      if (!canGoCold && hasWayGoToColdMap(path)) {
         return false;
      }

      for (int i = 0; i < path.length; i++) {
         int mapId = path[i];
         if (mapId != 155 && mapId >= 153 && mapId <= 159 && cPower < 4000000000L) {
            return false;
         }

         if ((mapId == 155 || mapId == 166) && cPower < 60000000000L) {
            return false;
         }

         for (int j = 0; j < XmapData.idMapsTuongLai.length; j++) {
            if (Char.myCharz().taskMaint.taskId <= 24 && mapId == XmapData.idMapsTuongLai[j]) {
               return false;
            }
         }
      }

      return true;
   }

   private static boolean hasWayGoFutureAndBack(int[] ways) {
      for (int i = 1; i < ways.length - 1; i++) {
         if (ways[i] == 102 && ways[i + 1] == 24 && (ways[i - 1] == 27 || ways[i - 1] == 28 || ways[i - 1] == 29)) {
            return true;
         }
      }
      return false;
   }

   private static boolean hasWayGoToColdMap(int[] ways) {
      for (int i = 0; i < ways.length; i++) {
         if (ways[i] >= 105 && ways[i] <= 110) {
            return true;
         }
      }
      return false;
   }

   private static int[] appendToPath(int[] path, int newMapID) {
      int[] newPath = new int[path.length + 1];
      System.arraycopy(path, 0, newPath, 0, path.length);
      newPath[path.length] = newMapID;
      return newPath;
   }

   public static String getErrorMessage(int mapID) {
      long currentPower = Char.myCharz().cPower;
      boolean hasError = false;
      String result = "";

      if (mapID == 154 && currentPower < 40000000000L) {
         result = "Yêu cầu sức mạnh tối thiểu cho map 154: 40,000,000,000.";
         hasError = true;
      } else if (mapID == 155 && currentPower < 60000000000L) {
         result = "Yêu cầu sức mạnh tối thiểu cho map 155: 60,000,000,000.";
         hasError = true;
      } else if (mapID == 166 && currentPower < 60000000000L) {
         result = "Yêu cầu sức mạnh tối thiểu cho map 166: 60,000,000,000.";
         hasError = true;
      } else if (mapID >= 153 && mapID <= 159 && mapID != 155 && currentPower < 40000000000L) {
         result = "Yêu cầu sức mạnh tối thiểu cho map " + mapID + ": 40,000,000,000.";
         hasError = true;
      }

      if (!hasError && XmapData.isFutureMap(mapID) && Char.myCharz().taskMaint.taskId <= 24) {
         result = "Hãy hoàn thành nhiệm vụ để vào map " + mapID + ".";
         hasError = true;
      }

      if (!hasError) {
         boolean requiresClan = false;

         for (int i = 0; i < XmapData.idMapsKhiGas.length; i++) {
            if (mapID == XmapData.idMapsKhiGas[i]) {
               requiresClan = true;
               break;
            }
         }

         if (!requiresClan) {
            for (int i = 0; i < XmapData.idMapsManhVoBT.length; i++) {
               if (mapID == XmapData.idMapsManhVoBT[i]) {
                  requiresClan = true;
                  break;
               }
            }
         }

         if (!requiresClan && mapID >= 53 && mapID <= 62) {
            requiresClan = true;
         }

         if (requiresClan && Char.myCharz().clan == null) {
            result = "Cần có bang hội để vào map " + mapID + ".";
            hasError = true;
         }
      }

      if (!hasError && mapID == 160 && !ItemTime.isExistItem(992)) {
         result = "Không có Nhẫn thời không!";
         hasError = true;
      }

      if (!hasError) {
         result = "Không thể tìm thấy đường đi từ map " + TileMap.mapID + " đến map " + mapID + ".";
      }

      return result;
   }
}