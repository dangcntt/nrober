package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;

public final class Small {
   public Image img;
   public int b;
   public int c;
   public int d;

   public Small(Image var1, int var2) {
      this.img = var1;
      this.b = var2;
      this.c = 0;
      this.d = 0;
   }

   public void a(mGraphics var1, int var2, int var3, int var4, int var5) {
      boolean var7 = false;
      var1._drawRegion(this.img, 0, 0, mGraphics.getImageWidth(this.img), mGraphics.getImageHeight(this.img), var2, var3, var4, var5);
      if (GameCanvas.gameTick % 1000 == 0) {
         ++this.c;
         this.d = this.c;
      }

   }

   public void a(mGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8) {
      boolean var10 = false;
      if (mGraphics.getImageWidth(this.img) != 1) {
         var1._drawRegion(this.img, 0, var3 * var6, var6, var7, var2, var4, var5, var8);
         if (GameCanvas.gameTick % 1000 == 0) {
            ++this.c;
            this.d = this.c;
         }
      }

   }
}
