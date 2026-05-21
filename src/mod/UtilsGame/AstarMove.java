package mod.UtilsGame;

import nro.Char;
import nro.MovePoint;
import nro.TileMap;
import mod.UtilsGame.CollectionsLib.ArrayList;

public class AstarMove {
   private static AstarMove instance;
   private static final int TILE_OFFSET = 24;
   private static final int MAX_OPTIMIZE_DISTANCE = 5;
   private ArrayList cachedPath = null;
   private int currentIndex = 0;
   private int goalX = 0;
   private int goalY = 0;

   private AstarMove() {
   }

   public static AstarMove getInstance() {
      if (instance == null) {
         instance = new AstarMove();
      }
      return instance;
   }

   public static AstarMove gI() {
      return getInstance();
   }

   public void startMovement(Astar.Point start, Astar.Point goal) {
      ArrayList path = Astar.findPath(start, goal);

      if (path != null && path.size() > 0) {
         this.cachedPath = this.optimizePath(path);
         this.currentIndex = 0;
         this.goalX = goal.x * TileMap.size + TILE_OFFSET;
         this.goalY = goal.y * TileMap.size + TILE_OFFSET;
      } else {
         this.reset();
      }
   }

   public void update() {
      if (this.cachedPath == null || Char.myCharz() == null) {
         return;
      }

      if (this.currentIndex >= this.cachedPath.size()) {
         this.reset();
         return;
      }

      int tileSize = TileMap.size;
      int currentX = Char.myCharz().cx;
      int currentY = Char.myCharz().cy;

      Astar.Point nextPoint = (Astar.Point) this.cachedPath.get(this.currentIndex);
      int targetX = nextPoint.x * tileSize + TILE_OFFSET;
      int targetY = nextPoint.y * tileSize + TILE_OFFSET;

      Char.myCharz().currentMovePoint = new MovePoint(targetX, targetY);

      int distance = MathUtils.distance(currentX, currentY, targetX, targetY);
      if (distance <= tileSize) {
         this.currentIndex++;
      }
   }

   private ArrayList optimizePath(ArrayList path) {
      if (path == null || path.size() <= 2) {
         return path;
      }

      ArrayList optimized = new ArrayList();
      optimized.add(path.get(0));

      for (int i = 1; i < path.size() - 1; i++) {
         Astar.Point prev = (Astar.Point) optimized.get(optimized.size() - 1);
         Astar.Point curr = (Astar.Point) path.get(i);
         Astar.Point next = (Astar.Point) path.get(i + 1);

         int distToPrev = Math.abs(curr.x - prev.x) + Math.abs(curr.y - prev.y);

         if (!this.isStraightLine(prev, curr, next) || distToPrev > MAX_OPTIMIZE_DISTANCE) {
            optimized.add(curr);
         }
      }

      optimized.add(path.get(path.size() - 1));
      return optimized;
   }

   private boolean isStraightLine(Astar.Point a, Astar.Point b, Astar.Point c) {
      int crossProduct = (b.x - a.x) * (c.y - a.y) - (b.y - a.y) * (c.x - a.x);
      return crossProduct == 0;
   }

   public void reset() {
      this.cachedPath = null;
      this.currentIndex = 0;
      this.goalX = 0;
      this.goalY = 0;
   }

   public boolean isMoving() {
      return this.cachedPath != null && this.currentIndex < this.cachedPath.size();
   }
}