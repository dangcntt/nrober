package mod.DataBase;

public interface DataStore {
   void saveInt(String var1, int var2);

   int loadInt(String var1, int var2);

   void saveLong(String var1, long var2);

   long loadLong(String var1, long var2);

   void saveString(String var1, String var2);

   String loadString(String var1, String var2);

   void saveBoolean(String var1, boolean var2);

   boolean loadBoolean(String var1, boolean var2);

   void clear();
}
