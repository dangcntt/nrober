package nro;

import main.GameCanvas;

public final class ClanMessage implements IActionListener {
   public int id;
   public int type;
   public int playerId;
   public String playerName;
   public long e;
   public String[] f;
   public byte g;
   public byte h;
   private int m;
   public int recieve;
   public int maxCap;
   public String[] k;
   public static MyVector vMessage = new MyVector("v Message");

   public static void a(ClanMessage var0, int var1, boolean var2) {
      for(int var3 = 0; var3 < vMessage.size(); ++var3) {
         ClanMessage var4;
         if ((var4 = (ClanMessage)vMessage.elementAt(var3)).id == var0.id) {
            vMessage.removeElement(var4);
            if (!var2) {
               vMessage.insertElementAt(var0, var3);
               return;
            }

            vMessage.insertElementAt(var0, 0);
            return;
         }

         if (var4.maxCap != 0 && var4.recieve == var4.maxCap) {
            vMessage.removeElement(var4);
         }
      }

      if (var1 == -1) {
         vMessage.addElement(var0);
      } else {
         vMessage.insertElementAt(var0, 0);
      }

      if (vMessage.size() > 20) {
         vMessage.removeElementAt(vMessage.size() - 1);
      }

   }

   public void a(mGraphics var1, int var2, int var3) {
      mFont var4 = mFont.tahoma_7b_dark;
      if (this.h == 0) {
         var4 = mFont.tahoma_7b_red;
      } else if (this.h == 1) {
         var4 = mFont.tahoma_7b_green;
      } else if (this.h == 2) {
         var4 = mFont.tahoma_7b_green2;
      }

      if (this.type == 0) {
         var4.drawString(var1, this.playerName, var2 + 3, var3 + 1, 0);
         if (this.g == 0) {
            mFont.tahoma_7_grey.drawString(var1, this.f[0] + (this.f.length > 1 ? "..." : ""), var2 + 3, var3 + 11, 0);
         } else {
            mFont.tahoma_7_red.drawString(var1, this.f[0] + (this.f.length > 1 ? "..." : ""), var2 + 3, var3 + 11, 0);
         }

         mFont.tahoma_7_grey.drawString(var1, NinjaUtil.getTimeAgo(this.m) + " " + mResources.dI, var2 + GameCanvas.panel.wScroll - 3, var3 + 1, 1);
      }

      if (this.type == 1) {
         var4.drawString(var1, this.playerName + " (" + this.recieve + "/" + this.maxCap + ")", var2 + 3, var3 + 1, 0);
         mFont.tahoma_7_blue.drawString(var1, mResources.cW + " " + NinjaUtil.getTimeAgo(this.m) + " " + mResources.dI, var2 + 3, var3 + 11, 0);
      }

      if (this.type == 2) {
         var4.drawString(var1, this.playerName, var2 + 3, var3 + 1, 0);
         mFont.tahoma_7_blue.drawString(var1, mResources.dz, var2 + 3, var3 + 11, 0);
      }

   }

   public void perform(int var1, Object var2) {
   }

   public void a() {
      if (this.e != 0L) {
         this.m = (int)(System.currentTimeMillis() / 1000L - this.e);
      }

   }
}
