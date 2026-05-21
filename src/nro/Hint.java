package nro;

import main.GameCanvas;

public final class Hint {
   public static int a;
   public static int b;
   public static int c;
   public static int d;
   public static boolean e;
   public static boolean f;
   public static boolean g;
   public static boolean h;
   public static boolean i;
   public static boolean j;
   public static int k;
   public static boolean l;
   public static boolean m;

   public static boolean a(int var0, int var1) {
      return Char.myCharz().taskMaint != null && Char.myCharz().taskMaint.taskId == var0 && Char.myCharz().taskMaint.index == 0;
   }

   public static void clickNpc() {
      if (GameCanvas.panel.isShow) {
         i = false;
      }

      if (GameScr.v() != null) {
         a = GameScr.v().cx;
         b = GameScr.v().cy;
         k = 0;
         j = true;
         c = GameCanvas.isTouch ? 1 : 0;
      }

   }

   public static void a(int var0) {
      if (!GameCanvas.panel.isShow && PopUp.vPopups.size() - 1 >= var0) {
         PopUp var1;
         a = (var1 = (PopUp)PopUp.vPopups.elementAt(var0)).cx + var1.sayWidth / 2;
         b = var1.cy + 30;
         if (!var1.k && var1.isPaint) {
            i = true;
         } else {
            i = false;
         }

         c = 0;
         j = true;
         k = 0;
         if (!GameCanvas.isTouch) {
            i = false;
         }
      }

   }

   public static void clickMob() {
      c = 1;
      if (GameCanvas.panel.isShow) {
         i = false;
      }

      boolean var0 = false;

      int var1;
      for(var1 = 0; var1 < GameScr.vMob.size(); ++var1) {
         if (((Mob)GameScr.vMob.elementAt(var1)).f) {
            var0 = true;
            break;
         }
      }

      for(var1 = 0; var1 < GameScr.vMob.size(); ++var1) {
         Mob var2;
         if ((var2 = (Mob)GameScr.vMob.elementAt(var1)).f) {
            a = var2.x;
            b = var2.y + 5;
            j = true;
            if (var2.status == 0) {
               var2.f = false;
               return;
            }
            break;
         }

         if (!var0) {
            if (var2.status != 0) {
               var2.f = true;
               return;
            }

            var2.f = false;
         }
      }

   }

   public static boolean c() {
      if (GameCanvas.panel.isShow) {
         i = false;
      }

      for(int var0 = 0; var0 < GameScr.vItemMap.size(); ++var0) {
         ItemMap var1;
         if ((var1 = (ItemMap)GameScr.vItemMap.elementAt(var0)).playerId == Char.myCharz().charID && var1.template.id == 73) {
            c = 1;
            a = var1.x;
            b = var1.y + 5;
            j = true;
            return true;
         }
      }

      return false;
   }
}
