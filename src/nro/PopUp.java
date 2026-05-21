package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;

public final class PopUp {
   public static MyVector vPopups = new MyVector("vPopups");
   public int sayWidth = 100;
   private int sayRun;
   public String[] says;
   public int cx;
   public int cy;
   public int cw;
   public int ch;
   public boolean isWayPoint = false;
   private int m = 0;
   private int n;
   public Command command;
   public boolean isPaint = true;
   public boolean k = false;
   private static Image o;
   private static Image p;
   private static Image q;
   private static Image r;

   public static void a() {
      if (o == null) {
         o = mSystem.load("/mainImage/myTexture2dbd3.png");
      }

      if (q == null) {
         q = mSystem.load("/mainImage/myTexture2dimgPopup.png");
      }

      if (r == null) {
         r = mSystem.load("/mainImage/myTexture2dimgPopup2.png");
      }

      if (p == null && mSystem.typeClient == 1) {
         p = mSystem.load("/mainImage/portal.png");
      }

   }

   public PopUp(String var1, int var2, int var3) {
      if (var1.length() < 10) {
         this.sayWidth = 60;
      }

      if (GameCanvas.w == 128) {
         this.sayWidth = 128;
      }

      this.says = mFont.tahoma_7b_dark.splitFontArray(var1, this.sayWidth - 10);
      this.sayRun = 7;
      this.cx = var2 - this.sayWidth / 2 - 1;
      this.cy = var3 - 15 + this.sayRun - this.says.length * 12 - 10;
      this.cw = this.sayWidth + 2;

      for(this.ch = (this.says.length + 1) * 12 + 1; this.cw % 10 != 0; ++this.cw) {
      }

      while(this.ch % 10 != 0) {
         ++this.ch;
      }

      if (var2 >= 0 && var2 <= 24) {
         this.cx += this.cw / 2 + 30;
      }

      if (var2 <= TileMap.tmw * 24 && var2 >= TileMap.tmw * 24 - 24) {
         this.cx -= this.cw / 2 + 6;
      }

      while(this.cx <= 30) {
         this.cx += 2;
      }

      while(this.cx + this.cw >= TileMap.tmw * 24 - 30) {
         this.cx -= 2;
      }

   }

   public void a(String[] var1, int var2, int var3) {
      this.sayWidth = 0;

      for(int var4 = 0; var4 < var1.length; ++var4) {
         if (this.sayWidth < mFont.tahoma_7b_dark.getWidth(var1[var4])) {
            this.sayWidth = mFont.tahoma_7b_dark.getWidth(var1[var4]);
         }
      }

      this.sayWidth += 20;
      this.says = var1;
      this.sayRun = 7;
      this.cx = var2 - this.sayWidth / 2 - 1;
      this.cy = var3 - 15 + this.sayRun - this.says.length * 12 - 10;
      this.cw = this.sayWidth + 2;

      for(this.ch = (this.says.length + 1) * 12 + 1; this.cw % 10 != 0; ++this.cw) {
      }

      while(this.ch % 10 != 0) {
         ++this.ch;
      }

      if (var2 >= 0 && var2 <= 24) {
         this.cx += this.cw / 2 + 30;
      }

      if (var2 <= TileMap.tmw * 24 && var2 >= TileMap.tmw * 24 - 24) {
         this.cx -= this.cw / 2 + 6;
      }

      while(this.cx <= 30) {
         this.cx += 2;
      }

      while(this.cx + this.cw >= TileMap.tmw * 24 - 30) {
         this.cx -= 2;
      }

   }

   public static void addPopUp(PopUp var0) {
      vPopups.addElement(var0);
   }

   public static void paintPopUp(mGraphics var0, int var1, int var2, int var3, int var4, int var5, boolean var6) {
      if (!var6) {
         var0.setColor(0);
         var0.fillRect(var1 + 6, var2, var3 - 14 + 1, var4);
         var0.fillRect(var1, var2 + 6, var3, var4 - 12 + 1);
         var0.setColor(var5);
         var0.fillRect(var1 + 6, var2 + 1, var3 - 12, var4 - 2);
         var0.fillRect(var1 + 1, var2 + 6, var3 - 2, var4 - 12);
         var0.drawRegion(o, 0, 0, 7, 6, 0, var1, var2, 0);
         var0.drawRegion(o, 0, 0, 7, 6, 2, var1 + var3 - 7, var2, 0);
         var0.drawRegion(o, 0, 0, 7, 6, 6, var1, var2 + var4 - 7, 0);
         var0.drawRegion(o, 0, 0, 7, 6, 3, var1 + var3 - 7, var2 + var4 - 6, 0);
      } else {
         Image var10 = var5 == 1 ? r : q;
         var0.drawRegion(var10, 0, 0, 10, 10, 0, var1, var2, 0);
         var0.drawRegion(var10, 0, 20, 10, 10, 0, var1 + var3 - 10, var2, 0);
         var0.drawRegion(var10, 0, 50, 10, 10, 0, var1, var2 + var4 - 10, 0);
         var0.drawRegion(var10, 0, 70, 10, 10, 0, var1 + var3 - 10, var2 + var4 - 10, 0);
         int var7 = (var3 - 20) % 10 == 0 ? (var3 - 20) / 10 : (var3 - 20) / 10 + 1;
         int var8 = (var4 - 20) % 10 == 0 ? (var4 - 20) / 10 : (var4 - 20) / 10 + 1;

         int var9;
         for(var9 = 0; var9 < var7; ++var9) {
            var0.drawRegion(var10, 0, 10, 10, 10, 0, var1 + 10 + var9 * 10, var2, 0);
         }

         for(var9 = 0; var9 < var8; ++var9) {
            var0.drawRegion(var10, 0, 30, 10, 10, 0, var1, var2 + 10 + var9 * 10, 0);
         }

         for(var9 = 0; var9 < var7; ++var9) {
            var0.drawRegion(var10, 0, 60, 10, 10, 0, var1 + 10 + var9 * 10, var2 + var4 - 10, 0);
         }

         for(var9 = 0; var9 < var8; ++var9) {
            var0.drawRegion(var10, 0, 40, 10, 10, 0, var1 + var3 - 10, var2 + 10 + var9 * 10, 0);
         }

         var0.setColor(var5 == 1 ? 12052656 : 16770503);
         var0.fillRect(var1 + 10, var2 + 10, var3 - 20, var4 - 20);
      }

   }

   public void a(int var1) {
      this.n = 10;
   }

   public static void a(mGraphics var0) {
      for(int var1 = 0; var1 < vPopups.size(); ++var1) {
         PopUp var10000 = (PopUp)vPopups.elementAt(var1);
         mGraphics var3 = var0;
         PopUp var2 = var10000;
         if (var10000.isPaint && var10000.says != null && ChatPopup.currChatPopup == null && !var10000.k) {
            int var4;
            int var5;
            if (mSystem.typeClient == 1) {
               var4 = var10000.cx;
               var5 = var10000.cy - GameCanvas.ac;
               var0.setClip(var4, var5, var10000.cw, var10000.ch);
               var0.drawImage(p, var4, var5, 0);
               if (var10000.cw > 70) {
                  var0.drawImage(p, var4 + 70, var5, 0);
               }

               if (var10000.ch > 30) {
                  var0.drawImage(p, var4, var5 + 30, 0);
                  if (var10000.cw > 70) {
                     var0.drawImage(p, var4 + 70, var5 + 30, 0);
                  }
               }

               var0.setClip(GameScr.cmx, GameScr.cmy, GameCanvas.w, GameCanvas.h);
            } else {
               int var10002 = var10000.cy - GameCanvas.ac;
               boolean var9 = var10000.n != 0;
               int var8 = var10000.ch;
               int var7 = var10000.cw;
               var5 = var10000.cx;
               if (var9) {
                  var0.fillRect(var5, var10002, var7, var8, 16777215);
               } else {
                  var0.fillRect(var5, var10002, var7, var8, 0);
               }
            }

            for(var4 = 0; var4 < var2.says.length; ++var4) {
               (var2.n == 0 ? mFont.tahoma_7b_white : mFont.tahoma_7b_green2).drawString(var3, var2.says[var4], var2.cx + var2.cw / 2, var2.cy + (var2.ch / 2 - var2.says.length * 12 / 2) + var4 * 12 - GameCanvas.ac, 2);
            }
         }
      }

   }

   public static void b() {
      for(int var0 = 0; var0 < vPopups.size(); ++var0) {
         PopUp var1 = (PopUp)vPopups.elementAt(var0);
         if (Char.myCharz().taskMaint != null && Char.myCharz().taskMaint.taskId == 0) {
            if (var1.cx + var1.cw >= GameScr.cmx && var1.cx <= GameCanvas.w + GameScr.cmx && var1.cy + var1.ch >= GameScr.cmy && var1.cy <= GameCanvas.h + GameScr.cmy) {
               var1.k = false;
            } else {
               var1.k = true;
            }
         }

         if (Char.myCharz().taskMaint == null || Char.myCharz().taskMaint != null && Char.myCharz().taskMaint.taskId != 0) {
            if (var1.cx + var1.cw / 2 >= Char.myCharz().cx - 100 && var1.cx + var1.cw / 2 <= Char.myCharz().cx + 100 && var1.cy + var1.ch >= GameScr.cmy && var1.cy <= GameCanvas.h + GameScr.cmy) {
               var1.k = false;
            } else {
               var1.k = true;
            }
         }

         if (var1.n > 0) {
            --var1.n;
            if (var1.n == 0 && var1.command != null) {
               var1.command.performAction();
            }
         }

         if (var1.isWayPoint) {
            if (Char.myCharz().taskMaint != null) {
               if (Char.myCharz().taskMaint.taskId == 0) {
                  if (Char.myCharz().taskMaint.index == 0) {
                     var1.isPaint = false;
                  }

                  if (Char.myCharz().taskMaint.index == 1) {
                     var1.isPaint = true;
                  }

                  if (Char.myCharz().taskMaint.index > 1 && Char.myCharz().taskMaint.index < 6) {
                     var1.isPaint = false;
                  }
               } else if (!var1.isPaint) {
                  ++var1.m;
                  if (var1.m == 50) {
                     var1.isPaint = true;
                  }
               }
            } else if (!var1.isPaint) {
               Hint.i = false;
               ++var1.m;
               if (var1.m == 50) {
                  var1.isPaint = true;
                  Hint.i = true;
               }
            }
         }
      }

   }
}
