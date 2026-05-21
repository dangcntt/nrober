package mod.UtilsGame;

import nro.IMapObject;
import nro.Res;

public class MathUtils {
   public static int distance(int x1, int y1, int x2, int y2) {
      int dx = x2 - x1;
      int dy = y2 - y1;
      return (int)Math.sqrt((double)(dx * dx + dy * dy));
   }

   public static int distance(IMapObject mapObject1, IMapObject mapObject2) {
      return Res.distance(mapObject1.getX(), mapObject1.getY(), mapObject2.getX(), mapObject2.getY());
   }

   public static int manhattanDistance(int x1, int y1, int x2, int y2) {
      return abs(x2 - x1) + abs(y2 - y1);
   }

   public static int clamp(int value, int min, int max) {
      if (value < min) {
         return min;
      } else {
         return value > max ? max : value;
      }
   }

   public static float clamp(float value, float min, float max) {
      if (value < min) {
         return min;
      } else {
         return value > max ? max : value;
      }
   }

   public static double lerp(double start, double end, double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return start + (end - start) * t;
   }

   public static boolean inRange(int value, int min, int max) {
      return value >= min && value <= max;
   }

   public static int min(int a, int b) {
      return a < b ? a : b;
   }

   public static int max(int a, int b) {
      return a > b ? a : b;
   }

   public static int abs(int value) {
      return value < 0 ? -value : value;
   }
}
