package nro;

import javax.microedition.lcdui.Image;

public final class MainImage {
   public Image a;
   public long b = -1L;
   public int c = 0;
   public byte d = 1;

   public MainImage() {
      mSystem.currentTimeMillis();
   }

   public MainImage(Image var1, byte var2) {
      mSystem.currentTimeMillis();
      this.a = var1;
      this.b = 0L;
      this.d = var2;
   }
}
