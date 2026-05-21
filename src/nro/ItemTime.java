package nro;

import main.GameCanvas;

public final class ItemTime {
   public short idIcon;
   public int b = 0;
   public int c;
   private long d;
   private long e;
   private boolean f;
   private int g;
   private int h;
   private boolean i;
   private boolean j;
   private String k;
   private int l = 100;

   public ItemTime(short var1, int var2) {
      this.idIcon = var1;
      this.c = var2 / 60;
      this.b = var2 % 60;
      this.g = var2;
      this.h = var2;
      this.d = this.e = System.currentTimeMillis();
      this.f = var1 == 14;
   }

   public ItemTime() {
   }

   public static boolean isExistItem(int var0) {
      for(int var1 = 0; var1 < Char.vItemTime.size(); ++var1) {
         if (((ItemTime)Char.vItemTime.elementAt(var1)).idIcon == var0) {
            return true;
         }
      }

      return false;
   }

   public static boolean isExistMessage(int var0) {
      for(int var1 = 0; var1 < GameScr.textTime.size(); ++var1) {
         if (((ItemTime)GameScr.textTime.elementAt(var1)).idIcon == var0) {
            return true;
         }
      }

      return false;
   }

   public static ItemTime getItemById(int var0) {
      for(int var1 = 0; var1 < Char.vItemTime.size(); ++var1) {
         ItemTime var2;
         if ((var2 = (ItemTime)Char.vItemTime.elementAt(var1)).idIcon == var0) {
            return var2;
         }
      }

      return null;
   }

   public static ItemTime getMessageById(int var0) {
      for(int var1 = 0; var1 < GameScr.textTime.size(); ++var1) {
         ItemTime var2;
         if ((var2 = (ItemTime)GameScr.textTime.elementAt(var1)).idIcon == var0) {
            return var2;
         }
      }

      return null;
   }

   public void initTimeText(byte var1, String var2, int var3) {
      if (var3 == -1) {
         this.j = true;
      } else {
         this.j = false;
      }

      this.i = true;
      this.c = var3 / 60;
      this.b = var3 % 60;
      this.idIcon = (short)var1;
      this.g = var3;
      this.h = var3;
      this.k = var2;
      this.d = this.e = System.currentTimeMillis();
      this.f = this.idIcon == 14;
   }

   public void initTime(int var1, boolean var2) {
      this.c = var1 / 60;
      this.b = var1 % 60;
      this.g = var1;
      this.h = var1;
      this.i = false;
      this.d = this.e = System.currentTimeMillis();
   }

   public void paintText(mGraphics var1, int var2, int var3) {
      if (this.f) {
         if (Char.myCharz() != null) {
            var2 = GameCanvas.w / 2 - 40;
            var3 = GameCanvas.h - 80;
            var1.setColor(8421504);
            var1.fillRect(var2, var3, 80, 2);
            var1.setColor(16777215);
            if (this.l > 0) {
               var1.fillRect(var2, var3, 80 * this.l / 100, 2);
               return;
            }
         }
      } else {
         String var4 = this.c + "'";
         if (this.c <= 0) {
            var4 = this.b + "s";
         }

         if (this.c < 0) {
            var4 = "";
         }

         if (this.j) {
            var4 = "";
         }

         mFont.tahoma_7b_white.drawString(var1, this.k + " " + var4, var2, var3, 0, mFont.tahoma_7b_dark);
      }

   }

   public void update() {
      this.d = System.currentTimeMillis();
      if (this.d - this.e >= 1000L) {
         this.e = System.currentTimeMillis();
         --this.b;
         --this.h;
         if (this.b <= 0) {
            this.b = 60;
            --this.c;
         }

         if (this.g > 0) {
            this.l = this.h * 100 / this.g;
         }
      }

      if (this.c < 0 && !this.i) {
         Char.vItemTime.removeElement(this);
      }

      if (this.c < 0 && this.i && !this.j) {
         GameScr.textTime.removeElement(this);
      }

   }
}
