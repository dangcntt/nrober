package nro;

import main.GameCanvas;

public final class InfoDlg {
   public static boolean a;
   private static String c;
   private static String d;
   private static int e;
   public static boolean b;

   public static void a(String var0, String var1, int var2) {
      if (var0 != null) {
         a = true;
         c = var0;
         d = var1;
         e = var2;
      }

   }

   public static void a() {
      a(mResources.aA, (String)null, 1000);
      b = true;
   }

   public static void a(mGraphics var0) {
      if (a && (!b || e <= 4990)) {
         Paint.paintCmdBar(GameCanvas.hw - 75, 10, 150, 55, var0);
         if (b) {
            GameCanvas.a(GameCanvas.hw - mFont.t.getWidth(c) / 2 - 10, 38, var0);
            mFont.t.drawString(var0, c, GameCanvas.hw + 5, 31, 2);
         } else if (d != null) {
            mFont.t.drawString(var0, c, GameCanvas.hw, 23, 2);
            mFont.tahoma_7_green2.drawString(var0, d, GameCanvas.hw, 40, 2);
         } else {
            mFont.t.drawString(var0, c, GameCanvas.hw, 31, 2);
         }
      }

   }

   public static void b() {
      if (e > 0 && --e == 0) {
         hide();
      }

   }

   public static void hide() {
      c = "";
      d = null;
      b = false;
      e = 0;
      a = false;
   }
}
