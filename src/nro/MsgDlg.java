package nro;

import main.GameCanvas;

public final class MsgDlg extends Dialog {
   private String[] e;
   public boolean a;
   private int f;
   private int g = 35;
   private long h = -1L;

   public MsgDlg() {
      if (GameCanvas.w <= 176) {
         this.g = 10;
      }

      if (GameCanvas.w > 320) {
         this.g = 80;
      }

   }

   public void b() {
      this.setInfo(mResources.aA, (Command)null, (Command)null, (Command)null);
      GameCanvas.currentDialog = this;
      this.h = mSystem.currentTimeMillis() + 5000L;
   }

   public void c() {
      GameCanvas.currentDialog = this;
      this.h = -1L;
   }

   public void a(String var1) {
      this.e = mFont.t.splitFontArray(var1, GameCanvas.w - ((this.g << 1) + 20));
      this.f = 80;
      if (this.e.length >= 5) {
         this.f = this.e.length * mFont.t.getWidth() + 20;
      }

   }

   public void setInfo(String var1, Command var2, Command var3, Command var4) {
      this.e = mFont.t.splitFontArray(var1, GameCanvas.w - ((this.g << 1) + 20));
      super.left = var2;
      super.center = var3;
      super.right = var4;
      this.f = 80;
      if (this.e.length >= 5) {
         this.f = this.e.length * mFont.t.getWidth() + 20;
      }

      if (GameCanvas.isTouch) {
         if (var2 != null) {
            super.left.x = GameCanvas.w / 2 - 68 - 5;
            super.left.y = GameCanvas.h - 50;
         }

         if (var4 != null) {
            super.right.x = GameCanvas.w / 2 + 5;
            super.right.y = GameCanvas.h - 50;
         }

         if (var3 != null) {
            super.center.x = GameCanvas.w / 2 - 35;
            super.center.y = GameCanvas.h - 50;
         }
      }

      this.a = false;
      this.h = -1L;
   }

   public void a(mGraphics var1) {
      var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
      if (!LoginScr.isContinueToLogin) {
         int var2 = GameCanvas.h - this.f - 38;
         int var3 = GameCanvas.w - (this.g << 1);
         Paint.paintCmdBar(this.g, var2, var3, this.f, var1);
         var2 = var2 + (this.f - this.e.length * mFont.t.getWidth()) / 2 - 2;
         if (this.a) {
            var2 += 8;
            GameCanvas.a(GameCanvas.hw, var2 - 12, var1);
         }

         var3 = 0;

         for(var2 = var2; var3 < this.e.length; var2 += mFont.t.getWidth()) {
            mFont.tahoma_7b_dark.drawString(var1, this.e[var3], GameCanvas.hw, var2, 2);
            ++var3;
         }

         super.a(var1);
      }

   }

   public void a() {
      super.a();
      if (this.h != -1L && mSystem.currentTimeMillis() > this.h) {
         GameCanvas.endDlg();
      }

   }
}
