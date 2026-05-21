package nro;

import main.GameCanvas;

public final class InputDlg extends Dialog {
   private String[] e;
   public TField a;
   private int f = 40;

   public InputDlg() {
      if (GameCanvas.w <= 176) {
         this.f = 10;
      }

      this.a = new TField();
      this.a.a = this.f + 10;
      this.a.b = GameCanvas.h - mScreen.ITEM_HEIGHT - 43;
      this.a.width = GameCanvas.w - 2 * (this.f + 10);
      this.a.height = mScreen.ITEM_HEIGHT + 2;
      this.a.isFocus = true;
      super.right = this.a.j;
   }

   public void a(String var1, Command var2, int var3) {
      this.a.setText("");
      this.a.setIputType(var3);
      this.e = mFont.t.splitFontArray(var1, GameCanvas.w - (this.f << 1));
      super.left = new Command(mResources.CLOSE, GameCanvas.gI(), 8882, (Object)null);
      super.center = var2;
      GameCanvas.currentDialog = this;
   }

   public void a(mGraphics var1) {
      GameCanvas.M.paintCmdBar(var1, this.f, GameCanvas.h - 77 - mScreen.ce, GameCanvas.w - (this.f << 1), 69, this.e);
      this.a.paint(var1);
      super.a(var1);
   }

   public void a(int var1) {
      this.a.keyPress(var1);
      super.a(var1);
   }

   public void a() {
      this.a.update();
      super.a();
   }
}
