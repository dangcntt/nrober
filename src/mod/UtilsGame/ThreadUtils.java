package mod.UtilsGame;

public class ThreadUtils {
   public static void sleep(long millis) {
      try {
         Thread.sleep(millis);
      } catch (InterruptedException var3) {
         Thread.currentThread().interrupt();
      }

   }

   public static void runAsync(Runnable task) {
      (new Thread(task)).start();
   }

   public static void runDelayed(final Runnable task, final long delayMillis) {
      (new Thread(new Runnable() {
         public void run() {
            ThreadUtils.sleep(delayMillis);
            task.run();
         }
      })).start();
   }

   public static String getCurrentThreadName() {
      return Thread.currentThread().getName();
   }
}
