package mod.UtilsGame;

import nro.mSystem;

public class TimeUtils {
   public static long currentTimeMillis() {
      return mSystem.currentTimeMillis();
   }

   public static boolean hasElapsed(long startTime, long duration) {
      return currentTimeMillis() - startTime >= duration;
   }

   public static void sleep(long millis) {
      try {
         Thread.sleep(millis);
      } catch (InterruptedException var3) {
         Thread.currentThread().interrupt();
      }

   }

   public static String formatTime(long millis) {
      long seconds = millis / 1000L;
      long minutes = seconds / 60L;
      long hours = minutes / 60L;
      String h = String.valueOf(hours);
      String m = String.valueOf(minutes % 60L);
      String s = String.valueOf(seconds % 60L);
      if (m.length() == 1) {
         m = "0" + m;
      }

      if (s.length() == 1) {
         s = "0" + s;
      }

      return h + ":" + m + ":" + s;
   }
}
