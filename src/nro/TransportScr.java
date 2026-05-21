package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;

public final class TransportScr extends mScreen implements IActionListener {
   private static TransportScr f;
   private static Image g = mSystem.load("/mainImage/myTexture2dfutherShip.png");
   private static Image h = mSystem.load("/mainImage/taungam.png");
   public byte a;
   private int i = 5;
   private int[] j;
   private int[] k;
   private int[] l;
   private int[] m;
   private int n;
   private int o = 20;
   public short b;
   public short c;
   public long d;
   public long e;
   private boolean p;
   private boolean q;
   private int r;

   public TransportScr() {
      this.j = new int[this.o];
      this.k = new int[this.o];

      int var1;
      for(var1 = 0; var1 < this.o; ++var1) {
         this.j[var1] = Res.random(0, GameCanvas.w);
         this.k[var1] = var1 * (GameCanvas.h / this.o);
      }

      this.l = new int[this.o];
      this.m = new int[this.o];

      for(var1 = 0; var1 < this.o; ++var1) {
         this.l[var1] = Res.random(0, GameCanvas.w);
         this.m[var1] = var1 * (GameCanvas.h / this.o);
      }

   }

   public static TransportScr gI() {
      if (f == null) {
         f = new TransportScr();
      }

      return f;
   }

   public void switchToMe() {
      this.p = false;
      this.q = false;
      if (Char.myCharz().checkLuong() > 0 && this.a == 0) {
         super.center = new Command(mResources.fX, this, 1, (Object)null);
      } else {
         super.center = null;
      }

      this.r = 0;
      super.switchToMe();
   }

   public void paint(mGraphics var1) {
      var1.setColor(this.a == 0 ? 0 : 3056895);
      var1.fillRect(0, 0, GameCanvas.w, GameCanvas.h);

      int var2;
      for(var2 = 0; var2 < this.o; ++var2) {
         var1.setColor(this.a == 0 ? 14802654 : 11140863);
         var1.fillRect(this.j[var2], this.k[var2], 10, 2);
      }

      if (this.a == 0) {
         var1.drawRegion(g, 0, 0, 72, 95, 7, this.n + this.r, GameCanvas.h / 2, 3);
      }

      if (this.a == 1) {
         var1.drawRegion(h, 0, 0, 144, 79, 2, this.n + this.r, GameCanvas.h / 2, 3);
      }

      for(var2 = 0; var2 < this.o; ++var2) {
         var1.setColor(this.a == 0 ? 14935011 : 7536127);
         var1.fillRect(this.l[var2], this.m[var2], 18, 3);
      }

      super.paint(var1);
   }

   public void update() {
      if (this.a == 0) {
         if (!this.p) {
            this.r = GameCanvas.w / 2 * this.b / this.c;
         }
      } else {
         this.r += 2;
      }

      Controller.isStopReadMessage = false;
      this.n = (((GameCanvas.w / 2 + this.n) / 2 + this.n) / 2 + this.n) / 2;
      if (this.a == 1) {
         this.n = 0;
      }

      int[] var10000;
      int var1;
      for(var1 = 0; var1 < this.o; ++var1) {
         var10000 = this.j;
         var10000[var1] -= this.i / 2;
         if (this.j[var1] < -20) {
            this.j[var1] = GameCanvas.w;
         }
      }

      for(var1 = 0; var1 < this.o; ++var1) {
         var10000 = this.l;
         var10000[var1] -= this.i;
         if (this.l[var1] < -20) {
            this.l[var1] = GameCanvas.w;
         }
      }

      if (GameCanvas.gameTick % 3 == 0) {
         this.i += this.p ? 2 : 1;
      }

      if (this.i > (this.p ? 80 : 25)) {
         this.i = this.p ? 80 : 25;
      }

      this.e = System.currentTimeMillis();
      if (this.e - this.d >= 1000L) {
         ++this.b;
         this.d = this.e;
      }

      if (this.p) {
         this.r += 3;
      }

      if (this.r >= GameCanvas.w / 2 + 30 && !this.q) {
         this.q = true;
         Service.gI().transportNow();
      }

      super.update();
   }

   public void updateKey() {
      super.updateKey();
   }

   public void perform(int var1, Object var2) {
      if (var1 == 1) {
         GameCanvas.startYesNoDlg(mResources.fY, new Command(mResources.YES, this, 2, (Object)null), new Command(mResources.NO, this, 3, (Object)null));
      }

      if (var1 == 2 && Char.myCharz().checkLuong() > 0) {
         this.p = true;
         GameCanvas.endDlg();
         super.center = null;
      }

      if (var1 == 3) {
         GameCanvas.endDlg();
      }

   }
}
