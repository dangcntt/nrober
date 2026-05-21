package nro;

public class Task {
   public int index;
   public short[] counts;
   public short taskId;
   public String[] names;
   public String[] details;
   public String[] subNames;
   public String[] contentInfo;
   public short count;

   public Task(short var1, byte var2, String var3, String var4, String[] var5, short[] var6, short var7, String[] var8) {
      this.taskId = var1;
      this.index = var2;
      this.names = mFont.tahoma_7b_green2.splitFontArray(var3, Panel.WIDTH_PANEL - 20);
      this.details = mFont.tahoma_7.splitFontArray(var4, Panel.WIDTH_PANEL - 20);
      this.subNames = var5;
      this.counts = var6;
      this.count = var7;
      this.contentInfo = var8;
   }

   public Task() {
   }
}
