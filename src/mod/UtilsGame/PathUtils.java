package mod.UtilsGame;

import nro.Char;
import nro.IMapObject;
import nro.Item;
import nro.ItemTime;
import nro.MovePoint;
import nro.Service;
import nro.TileMap;

public class PathUtils {
   public static void teleportTo(int x, int y) {
      try {
         Char myChar = Char.myCharz();
         myChar.currentMovePoint = null;
         myChar.cx = x;
         myChar.cy = y;
         Service.gI().charMove();
         if (!isUsingTDLT()) {
            myChar.cx = x;
            myChar.cy = y + 1;
            Service.gI().charMove();
            myChar.cx = x;
            myChar.cy = y;
            Service.gI().charMove();
         }
      } catch (Exception var3) {
         var3.printStackTrace();
      }

   }

   public static void teleportTo(IMapObject obj) {
      teleportTo(obj.getX(), obj.getY());
   }

   public static void teleportTo(int x) {
      teleportTo(x, GetYGround(x));
   }

   public static int GetYGround(int x) {
      int y = 50;

      for(int i = 0; i < 30; ++i) {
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

   public static void moveTo(int x, int y) {
      Char.myCharz().currentMovePoint = new MovePoint(x, y);
   }

   public static void stopMovement() {
      Char myChar = Char.myCharz();
      if (myChar.currentMovePoint != null) {
         myChar.currentMovePoint = null;
         myChar.endMovePointCommand = null;
      }

   }

   public static boolean isMoving() {
      return Char.myCharz().currentMovePoint != null;
   }

   public static boolean isUsingTDLT() {
      return ItemTime.isExistItem(4387);
   }

   public static void useTDLT() {
      if (!ItemTime.isExistItem(4387) && !isUsingTDLT()) {
         Item[] bag = Char.myCharz().arrItemBag;

         for(int i = 0; i < bag.length; ++i) {
            Item item = bag[i];
            if (item != null && item.template.id == 521) {
               Service.gI().useItem((byte)0, (byte)1, (byte)i, (short)-1);
               return;
            }
         }
      }

   }

   public static boolean hasTDLT() {
      Item[] bag = Char.myCharz().arrItemBag;

      for(int i = 0; i < bag.length; ++i) {
         Item item = bag[i];
         if (item != null && item.template.id == 521) {
            return true;
         }
      }

      return false;
   }
}
