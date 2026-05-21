package nro;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.util.Enumeration;
import javax.microedition.lcdui.Image;
import main.GameCanvas;

public final class ImgByName {
   public static MyHashTable a = new MyHashTable("h ImgByName");

   public static void a(String var0, Image var1, byte var2) {
      a.put(var0, new MainImage(var1, var2));
   }

   public static MainImage getImagePath(String var0, MyHashTable var1) {
      MainImage var2;
      if ((var2 = (MainImage)var1.get(var0)) == null) {
         var2 = new MainImage();
         MainImage var3;
         if ((var3 = a(var0)) != null) {
            var2.a = var3.a;
            var2.d = var3.d;
         }

         var1.put(var0, var2);
      }

      var2.b = GameCanvas.timeNow / 1000L;
      if (var2.a == null) {
         --var2.c;
         if (var2.c <= 0) {
            Service.gI().g(var0);
            var2.c = 200;
         }
      }

      return var2;
   }

   private static MainImage a(String var0) {
      byte[] var1;
      if ((var1 = Rms.loadRMS(mGraphics.zoomLevel + "ImgByName_" + var0)) == null) {
         return null;
      } else {
         try {
            MainImage var3;
            (var3 = new MainImage()).d = var1[0];
            var3.a = Image.createImage(var1, 1, var1.length - 1);
            return var3;
         } catch (Exception var3) {
            return null;
         }
      }
   }

   public static void a(String var0, byte var1, byte[] var2) {
      var0 = mGraphics.zoomLevel + "ImgByName_" + var0;
      ByteArrayOutputStream var3 = new ByteArrayOutputStream();
      DataOutputStream var4 = new DataOutputStream(var3);

      try {
         var4.writeByte(var1);

         for(int var6 = 0; var6 < var2.length; ++var6) {
            var4.writeByte(var2[var6]);
         }

         Rms.saveRMS(var0, var3.toByteArray());
         var4.close();
      } catch (Exception var6) {
         var6.printStackTrace();
      }

   }

   public static void a(MyHashTable var0, int var1) {
      MyVector var5 = new MyVector("checkDelHash");
      Enumeration var2 = var0.keys();

      while(var2.hasMoreElements()) {
         String var3 = (String)var2.nextElement();
         MainImage var4 = (MainImage)var0.get(var3);
         if (GameCanvas.timeNow / 1000L - var4.b > 600L) {
            var5.addElement(var3);
         }
      }

      for(int var6 = 0; var6 < var5.size(); ++var6) {
         var0.remove((String)var5.elementAt(var6));
      }

   }
}
