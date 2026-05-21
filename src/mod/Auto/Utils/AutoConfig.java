package mod.Auto.Utils;

import mod.DataBase.RmsStore;

public class AutoConfig {
   private static final RmsStore store = RmsStore.getInstance();

   public static boolean loadBool(String key, boolean def) {
      return store.loadBoolean(key, def);
   }

   public static int loadInt(String key, int def) {
      return store.loadInt(key, def);
   }

   public static String loadString(String key, String def) {
      return store.loadString(key, def);
   }

   public static void saveBool(String key, boolean value) {
      store.saveBoolean(key, value);
   }

   public static void saveInt(String key, int value) {
      store.saveInt(key, value);
   }

   public static void saveString(String key, String value) {
      store.saveString(key, value);
   }

   public static long loadLong(String key, long def) {
      return store.loadLong(key, def);
   }

   public static void saveLong(String key, long value) {
      store.saveLong(key, value);
   }
}
