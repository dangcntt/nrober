package mod.UtilsGame;

import mod.UtilsGame.CollectionsLib.ArrayList;
import nro.Char;
import nro.Service;
import nro.mSystem;

public class AstarTele {
   private static AstarTele instance;
   private static final long TELEPORT_INTERVAL = 30;
   private static final int STEP_SIZE = 3;
   private static final int TILE_SIZE = 24;
   private ArrayList currentPath;
   private int pathStep;
   private long lastMoveTime;

   private AstarTele() {
      this.currentPath = null;
      this.pathStep = 0;
      this.lastMoveTime = 0;
   }

   public static AstarTele getInstance() {
      if (instance == null) {
         instance = new AstarTele();
      }
      return instance;
   }

   public static AstarTele gI() {
      return getInstance();
   }

   public void startMovement(Astar.Point start, Astar.Point goal) {
      this.currentPath = Astar.findPath(start, goal);

      if (this.currentPath != null) {
         this.pathStep = 0;
         this.lastMoveTime = mSystem.currentTimeMillis();
      }
   }

   public void update() {
      if (this.currentPath == null) {
         return;
      }

      if (mSystem.currentTimeMillis() - this.lastMoveTime < TELEPORT_INTERVAL) {
         return;
      }

      if (this.pathStep >= this.currentPath.size()) {
         this.reset();
         return;
      }

      int actualStep = this.pathStep + STEP_SIZE;
      if (actualStep > this.currentPath.size() - 1) {
         actualStep = this.currentPath.size() - 1;
      }

      Astar.Point point = (Astar.Point) this.currentPath.get(actualStep);
      this.teleportToTile(point.x, point.y);
      this.pathStep += STEP_SIZE;
      this.lastMoveTime = mSystem.currentTimeMillis();
   }

   private void teleportToTile(int tileX, int tileY) {
      try {
         int pixelX = tileX * TILE_SIZE;
         int pixelY = tileY * TILE_SIZE + TILE_SIZE;

         Char myChar = Char.myCharz();
         if (myChar != null) {
            myChar.currentMovePoint = null;
            myChar.cx = pixelX;
            myChar.cy = pixelY;

            Service service = Service.gI();
            if (service != null) {
               service.charMove();
            }
         }
      } catch (Exception e) {
      }
   }

   public void reset() {
      this.currentPath = null;
      this.pathStep = 0;
      this.lastMoveTime = 0;
   }

   public boolean isMoving() {
      return this.currentPath != null && this.pathStep < this.currentPath.size();
   }
}