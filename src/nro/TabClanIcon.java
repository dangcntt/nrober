package nro;

import main.GameCanvas;

public final class TabClanIcon implements IActionListener {
   int a;
   private int p;
   int b;
   private int q;
   Command c;
   Command d;
   private int r = 24;
   public int e = 0;
   private int s = 50;
   public static Scroll f;
   public int g;
   public int h;
   public int i;
   public int j;
   public boolean k;
   public boolean l;
   public String m;
   private MyVector t = new MyVector("vItems");
   int n;
   int o;

   public void a(boolean var1) {
      Char.myCharz();
      this.k = true;
      this.l = false;
      if (this.l) {
         this.b = 170;
         this.q = 118;
         this.a = GameCanvas.w / 2 - this.b / 2;
         this.p = GameCanvas.h / 2 - this.q / 2;
      } else {
         this.b = 170;
         this.q = 170;
         this.a = GameCanvas.w / 2 - this.b / 2;
         this.p = GameCanvas.h / 2 - this.q / 2;
         if (GameCanvas.h < 240) {
            this.p -= 10;
         }
      }

      this.h = this.a;
      this.g = 0;
      this.e = ClanImage.vClanImage.size();
      if (GameCanvas.isTouch) {
         this.c.x = this.a;
         this.c.y = this.p + this.q + 5;
         this.d.x = this.a + this.b - 68;
         this.d.y = this.p + this.q + 5;
      }

      (f = new Scroll()).a(this.e, this.r, this.a, this.p + this.s, this.b, this.q - this.s, true, 1);
   }

   private void a() {
      this.g = this.a + this.b;
   }

   public TabClanIcon() {
      this.c = new Command(mResources.bv, this, 1, (Object)null);
      this.d = new Command(mResources.CLOSE, this, 2, (Object)null);
   }

   public void a(mGraphics var1) {
      var1.translate(-this.h, 0);
      PopUp.paintPopUp(var1, this.a, this.p - 17, this.b, this.q + 17, -1, true);
      mFont.tahoma_7b_dark.drawString(var1, mResources.dy, this.a + this.b / 2, this.p - 7, 2);
      ClanImage var2;
      if (this.o >= 0 && this.o <= ClanImage.vClanImage.size() - 1 && (var2 = (ClanImage)ClanImage.vClanImage.elementAt(this.o)).idImage != null) {
         Char.myCharz().a(var1, var2.idImage, GameCanvas.w / 2, this.p + 45, 1, false);
      }

      Char.myCharz().a(var1, GameCanvas.w / 2, this.p + 45, 1, Char.myCharz().as, false);
      var1.setClip(this.a, this.p + this.s, this.b, this.q - this.s - 10);
      if (f != null) {
         var1.translate(0, -f.d);
      }

      for(int var7 = 0; var7 < this.e; ++var7) {
         int var3 = this.a + 10;
         int var4;
         if ((var4 = this.p + var7 * this.r + this.s) + this.r - (f != null ? f.d : 0) >= this.p + this.s && var4 - (f != null ? f.d : 0) <= this.p + this.s + this.q) {
            ClanImage var5 = (ClanImage)ClanImage.vClanImage.elementAt(var7);
            mFont var6 = mFont.tahoma_7_grey;
            if (var7 == this.o) {
               var6 = mFont.tahoma_7_blue;
            }

            if (var5.name != null) {
               var6.drawString(var1, var5.name, var3 + 20, var4, 0);
            }

            if (var5.xu > 0) {
               var6.drawString(var1, var5.xu + " " + mResources.bC, var3 + this.b - 20, var4, 1);
            } else if (var5.luong > 0) {
               var6.drawString(var1, var5.luong + " " + mResources.bD, var3 + this.b - 20, var4, 1);
            }

            if (var5.idImage != null) {
               SmallImage.drawSmallImage(var1, var5.idImage[0], var3, var4, 0, 0);
            }
         }
      }

      var1.translate(0, -var1.getTranslateY());
      var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
      Paint.paintCmdBar(var1, this.c, (Command)null, this.d);
   }

   public void perform(int var1, Object var2) {
      if (var1 == 2) {
         this.a();
      }

      if (var1 == 1 && !this.l && this.o >= 0) {
         this.a();
         if (Char.myCharz().clan == null) {
            Service.gI().a((byte)2, (byte)((byte)((ClanImage)ClanImage.vClanImage.elementAt(this.o)).ID), (String)this.m);
            return;
         }

         Service.gI().a((byte)4, (byte)((byte)((ClanImage)ClanImage.vClanImage.elementAt(this.o)).ID), (String)"");
      }

   }
}
