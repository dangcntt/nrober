package nro;

import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;

public final class mGraphics {
   public Graphics graphics;
   public static int zoomLevel = 1;

   public void fillArg(int var1, int var2, int var3, int var4, int var5, int var6) {
      var1 *= zoomLevel;
      var2 *= zoomLevel;
      var3 *= zoomLevel;
      var4 *= zoomLevel;
      this.graphics.fillArc(var1, var2, var3, var4, 0, 360);
   }

   public void drawImage(Image var1, int var2, int var3, int var4) {
      if (var1 != null) {
         var2 *= zoomLevel;
         var3 *= zoomLevel;
         this.graphics.drawImage(var1, var2, var3, var4);
      }

   }

   public void drawImage(Image var1, float var2, float var3, int var4) {
      float var6 = var3;
      if (var1 != null) {
         var3 = var2 * (float)zoomLevel;
         var6 *= (float)zoomLevel;
         this.graphics.drawImage(var1, (int)var3, (int)var6, var4);
      }

   }

   public void drawLine(int var1, int var2, int var3, int var4) {
      var1 *= zoomLevel;
      var2 *= zoomLevel;
      var3 *= zoomLevel;
      var4 *= zoomLevel;
      this.graphics.drawLine(var1, var2, var3, var4);
   }

   public void fillRect(int var1, int var2, int var3, int var4, int var5) {
      var1 *= zoomLevel;
      var2 *= zoomLevel;
      var3 *= zoomLevel;
      var4 *= zoomLevel;
      this.graphics.setColor(var5);
      this.graphics.fillRect(var1, var2, var3, var4);
   }

   public void _fillRect(int var1, int var2, int var3, int var4) {
      this.fillRect(var1, var2, var3, var4);
   }

   public void drawRect(int var1, int var2, int var3, int var4) {
      this.fillRect(var1, var2, 1, var4);
      this.fillRect(var1 + var3, var2, 1, var4);
      this.fillRect(var1, var2, var3, 1);
      this.fillRect(var1, var2 + var4, var3 + 1, 1);
   }

   public void drawRegion(Image var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8, int var9) {
      if (var1 != null) {
         var7 *= zoomLevel;
         var8 *= zoomLevel;
         var2 *= zoomLevel;
         var3 *= zoomLevel;
         var4 *= zoomLevel;
         var5 *= zoomLevel;
         this.graphics.drawRegion(var1, var2, var3, var4, var5, var6, var7, var8, var9);
      }

   }

   public void _drawRegion(Image var1, int var2, int var3, int var4, int var5, int var6, int var7, int var8, int var9) {
      if (var1 != null) {
         this.drawRegion(var1, 0, var3, var4, var5, var6, var7, var8, var9);
      }

   }

   public void fillTrans(Image var1, int var2, int var3, int var4, int var5) {
      for(var2 = 0; var2 < var4 / getImageWidth(var1) + 1; ++var2) {
         for(var3 = 0; var3 < var5 / getImageHeight(var1) + 1; ++var3) {
            this.graphics.drawImage(var1, 0 + var2 * getImageWidth(var1), 0 + var3 * getImageHeight(var1), 0);
         }
      }

   }

   public static int blendColor(float image, int var1, int var2) {
      Res.outz("blend color");
      image = (float)(var2 >> 16 & 255);
      float var3 = (float)(var2 >> 8 & 255);
      float var4 = (float)(var2 & 255);
      image *= 0.4F;
      var3 *= 0.4F;
      var4 *= 0.4F;
      if (image > 255.0F) {
         image = 255.0F;
      }

      if (image < 0.0F) {
         image = 0.0F;
      }

      if (var3 > 255.0F) {
         var3 = 255.0F;
      }

      if (var3 < 0.0F) {
         var3 = 0.0F;
      }

      if (var4 < 0.0F) {
         var4 = 0.0F;
      }

      if (var4 > 255.0F) {
         var4 = 255.0F;
      }

      return -16777216 | (int)image << 16 | (int)var3 << 8 | (int)var4 & 255;
   }

   public void fillRect(int var1, int var2, int var3, int var4) {
      var1 *= zoomLevel;
      var2 *= zoomLevel;
      var3 *= zoomLevel;
      var4 *= zoomLevel;
      this.graphics.fillRect(var1, var2, var3, var4);
   }

   public final int getTranslateX() {
      return this.graphics.getTranslateX() / zoomLevel;
   }

   public final int getTranslateY() {
      return this.graphics.getTranslateY() / zoomLevel;
   }

   public void setClip(int var1, int var2, int var3, int var4) {
      var1 *= zoomLevel;
      var2 *= zoomLevel;
      var3 *= zoomLevel;
      var4 *= zoomLevel;
      this.graphics.setClip(var1, var2, var3, var4);
   }

   public final int getClipX() {
      return this.graphics.getClipX();
   }

   public final int getClipY() {
      return this.graphics.getClipY();
   }

   public final int e() {
      return this.graphics.getClipWidth();
   }

   public final int f() {
      return this.graphics.getClipHeight();
   }

   public void setColor(int var1) {
      this.graphics.setColor(var1);
   }

   public void translate(int var1, int var2) {
      var1 *= zoomLevel;
      var2 *= zoomLevel;
      this.graphics.translate(var1, var2);
   }

   public static int getImageWidth(Image image) {
      return image.getWidth() / zoomLevel;
   }

   public static int getImageHeight(Image image) {
      return image.getHeight() / zoomLevel;
   }

   public static int getRealImageWidth(Image image) {
      return image.getWidth();
   }

   public static int getRealImageHeight(Image image) {
      return image.getHeight();
   }
}
