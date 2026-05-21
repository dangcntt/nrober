package nro;

import main.GameCanvas;

public final class PopUpYesNo implements IActionListener {
   public Command a;
   private Command b;
   private String[] c;
   private int d;
   private int e;
   private int f = 120;
   private int g;
   private int h;
   private long i;
   private long j;

   public void setPopUp(String var1, Command var2, Command var3) {
      this.c = new String[]{var1};
      this.g = 29;
      this.a = var2;
      this.b = var3;
      this.a.g = this.b.g = GameScr.imgNut;
      this.a.h = this.b.h = GameScr.imgNutF;
      this.a.k = mGraphics.getImageWidth(var2.g);
      this.b.k = mGraphics.getImageWidth(var2.g);
      this.a.l = mGraphics.getImageHeight(var2.g);
      this.b.l = mGraphics.getImageHeight(var2.g);
      this.i = System.currentTimeMillis();
      this.h = this.c[0].length() / 3;
      if (this.h < 15) {
         this.h = 15;
      }

      TextInfo.reset();
   }

   public void paint(mGraphics var1) {
      PopUp.paintPopUp(var1, this.d, this.e, this.f, this.g + (!GameCanvas.isTouch ? 10 : 0), 16777215, false);
      if (this.c != null) {
         TextInfo.a(var1, this.c[0], this.d + 5, this.e + this.g / 2 - (GameCanvas.isTouch ? 4 : 6), this.f - 10, this.g, mFont.tahoma_7);
         if (GameCanvas.isTouch) {
            this.a.a(var1);
            mFont.tahoma_7_yellow.drawString(var1, String.valueOf(this.h), this.a.x + this.a.k / 2, this.a.y + this.a.l + 5, 2, mFont.tahoma_7_grey);
            return;
         }

         if (TField.g) {
            mFont.tahoma_7b_blue.drawString(var1, mResources.cJ + this.h + ")", this.d + this.f / 2, this.e + this.g, 2);
            return;
         }

         mFont.tahoma_7b_blue.drawString(var1, mResources.cK + this.h + ")", this.d + this.f / 2, this.e + this.g, 2);
      }

   }

   public void a() {
      if (this.c != null) {
         this.d = GameCanvas.w - 5 - this.f;
         this.e = 45;
         if (GameCanvas.w - 50 > 155 + this.f) {
            this.d = GameCanvas.w - 55 - this.f;
            this.e = 5;
         }

         this.a.x = this.d - 35;
         this.a.y = this.e;
         this.j = System.currentTimeMillis();
         Res.outz("curr - last= " + (this.j - this.i));
         if (this.j - this.i >= 1000L) {
            this.i = System.currentTimeMillis();
            --this.h;
         }

         if (this.h == 0) {
            GameScr.gI().popUpYesNo = null;
         }
      }

   }

   public void perform(int var1, Object var2) {
   }
}
