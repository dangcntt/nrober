package mod.UtilsGame;

import nro.TileMap;
import mod.UtilsGame.CollectionsLib.ArrayList;
import mod.UtilsGame.CollectionsLib.HashMap;

public class Astar {

   private static int heuristic(int x1, int y1, int x2, int y2) {
      int dx = Math.abs(x1 - x2);
      int dy = Math.abs(y1 - y2);

      int straightCost = 10;
      int diagonalCost = 14;
      int minDist = Math.min(dx, dy);

      return straightCost * (dx + dy) + (diagonalCost - 2 * straightCost) * minDist;
   }

   public static ArrayList findPath(Point start, Point goal) {
      if (!canWalk(start.x, start.y)) {
         start = findNearestWalkable(start.x, start.y);
         if (start == null) {
            return null;
         }
      }

      if (!canWalk(goal.x, goal.y)) {
         goal = findNearestWalkable(goal.x, goal.y);
         if (goal == null) {
            return null;
         }
      }

      PriorityQueue openList = new PriorityQueue(new DefaultComparator());
      HashMap closedSet = new HashMap();
      HashMap openMap = new HashMap();

      Point startNode = new Point(start.x, start.y);
      startNode.gCost = 0;
      startNode.hCost = heuristic(start.x, start.y, goal.x, goal.y);

      openList.add(startNode);
      openMap.put(new Integer(startNode.hashCode()), startNode);

      int[] dx = new int[]{0, 1, 0, -1, 1, 1, -1, -1};
      int[] dy = new int[]{-1, 0, 1, 0, -1, 1, -1, 1};
      int[] costs = new int[]{10, 10, 10, 10, 14, 14, 14, 14};

      while (!openList.isEmpty()) {
         Point current = (Point) openList.poll();
         openMap.remove(new Integer(current.hashCode()));

         if (current.x == goal.x && current.y == goal.y) {
            return reconstructPath(current);
         }

         closedSet.put(new Integer(current.hashCode()), current);

         for (int i = 0; i < 8; i++) {
            int newX = current.x + dx[i];
            int newY = current.y + dy[i];

            if (newX < 0 || newY < 0 || newX >= TileMap.tmw || newY >= TileMap.tmh) {
               continue;
            }

            if (!canWalk(newX, newY)) {
               continue;
            }

            if (i >= 4) {
               if (!canWalk(current.x + dx[i], current.y) ||
                       !canWalk(current.x, current.y + dy[i])) {
                  continue;
               }
            }

            Integer neighborHash = new Integer(newX * 10000 + newY);

            if (closedSet.containsKey(neighborHash)) {
               continue;
            }

            int tentativeGCost = current.gCost + costs[i];
            Point existingNode = (Point) openMap.get(neighborHash);

            if (existingNode == null) {
               Point newNode = new Point(newX, newY);
               newNode.gCost = tentativeGCost;
               newNode.hCost = heuristic(newX, newY, goal.x, goal.y);
               newNode.parent = current;
               openList.add(newNode);
               openMap.put(neighborHash, newNode);
            } else if (tentativeGCost < existingNode.gCost) {
               existingNode.gCost = tentativeGCost;
               existingNode.parent = current;
               openList.clear();
               ArrayList values = openMap.values();
               for (int j = 0; j < values.size(); j++) {
                  openList.add(values.get(j));
               }
            }
         }
      }

      return null;
   }

   private static ArrayList reconstructPath(Point endNode) {
      ArrayList path = new ArrayList();

      for (Point node = endNode; node != null; node = node.parent) {
         path.add(0, new Point(node.x, node.y));
      }

      return path;
   }

   private static boolean canWalk(int x, int y) {
      if (x < 0 || y < 0 || x >= TileMap.tmw || y >= TileMap.tmh) {
         return false;
      }

      int tileType = TileMap.tileTypeAt(x, y);
      if (tileType != 0) {
         return false;
      }

      if (y > 0) {
         int tileAbove = TileMap.tileTypeAt(x, y - 1);
         if (tileAbove != 0) {
            return false;
         }
      }

      int[] checkDx = new int[]{-1, 1, 0, 0};
      int[] checkDy = new int[]{0, 0, -1, 1};
      int[] blockedTypes = new int[]{4, 8, 64, 8192, 8200, 8196, 8204};

      for (int i = 0; i < 4; i++) {
         int adjX = x + checkDx[i];
         int adjY = y + checkDy[i];

         if (adjX >= 0 && adjY >= 0 && adjX < TileMap.tmw && adjY < TileMap.tmh) {
            int adjType = TileMap.tileTypeAt(adjX, adjY);

            for (int j = 0; j < blockedTypes.length; j++) {
               if (adjType == blockedTypes[j]) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static Point findNearestWalkable(int x, int y) {
      for (int radius = 1; radius <= 5; radius++) {
         for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
               if (Math.abs(dx) == radius || Math.abs(dy) == radius) {
                  int newX = x + dx;
                  int newY = y + dy;

                  if (canWalk(newX, newY)) {
                     return new Point(newX, newY);
                  }
               }
            }
         }
      }

      return null;
   }

   public static class Point {
      public int x;
      public int y;
      public int gCost;
      public int hCost;
      public Point parent;

      public Point(int x, int y) {
         this.x = x;
         this.y = y;
         this.gCost = 0;
         this.hCost = 0;
         this.parent = null;
      }

      public Point(int x, int y, int gCost, int hCost, Point parent) {
         this.x = x;
         this.y = y;
         this.gCost = gCost;
         this.hCost = hCost;
         this.parent = parent;
      }

      public int fCost() {
         return this.gCost + this.hCost;
      }

      public boolean equals(Object obj) {
         if (!(obj instanceof Point)) {
            return false;
         }
         Point other = (Point) obj;
         return this.x == other.x && this.y == other.y;
      }

      public int hashCode() {
         return this.x * 10000 + this.y;
      }
   }

   private static class PriorityQueue {
      private ArrayList items;
      private Comparator comparator;

      PriorityQueue(Comparator comp) {
         this.items = new ArrayList();
         this.comparator = comp;
      }

      void add(Object item) {
         this.items.add(item);
      }

      Object poll() {
         if (this.items.isEmpty()) {
            return null;
         }

         int minIndex = 0;
         for (int i = 1; i < this.items.size(); i++) {
            if (this.comparator.compare(this.items.get(i), this.items.get(minIndex)) < 0) {
               minIndex = i;
            }
         }

         return this.items.remove(minIndex);
      }

      boolean isEmpty() {
         return this.items.isEmpty();
      }

      void clear() {
         this.items.clear();
      }
   }

   private static class DefaultComparator implements Comparator {
      public int compare(Object o1, Object o2) {
         Point p1 = (Point) o1;
         Point p2 = (Point) o2;

         int f1 = p1.fCost();
         int f2 = p2.fCost();

         if (f1 < f2) return -1;
         if (f1 > f2) return 1;

         if (p1.hCost < p2.hCost) return -1;
         if (p1.hCost > p2.hCost) return 1;

         return 0;
      }
   }

   private interface Comparator {
      int compare(Object o1, Object o2);
   }
}