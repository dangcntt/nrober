package nro;

import java.io.DataInputStream;
import java.io.IOException;
import javax.microedition.lcdui.Image;

public final class mFont {
   private int K;
   private int height;
   private Image imgFont;
   private String N;
   private int[][] fImages;
   private static String str = " 0123456789+-*='_?.,<>/[]{}!@#$%^&*():aáàảãạâấầẩẫậăắằẳẵặbcdđeéèẻẽẹêếềểễệfghiíìỉĩịjklmnoóòỏõọôốồổỗộơớờởỡợpqrstuúùủũụưứừửữựvxyýỳỷỹỵzwAÁÀẢÃẠĂẰẮẲẴẶÂẤẦẨẪẬBCDĐEÉÈẺẼẸÊẾỀỂỄỆFGHIÍÌỈĨỊJKLMNOÓÒỎÕỌÔỐỒỔỖỘƠỚỜỞỠỢPQRSTUÚÙỦŨỤƯỨỪỬỮỰVXYÝỲỶỸỴZW";
   public static mFont tahoma_7b_red;
   public static mFont tahoma_7b_blue;
   public static mFont tahoma_7b_white;
   public static mFont tahoma_7b_yellow;
   public static mFont tahoma_7b_yellowSmall;
   public static mFont tahoma_7b_dark;
   public static mFont tahoma_7b_green2;
   public static mFont tahoma_7b_green;
   public static mFont tahoma_7b_focus;
   public static mFont tahoma_7b_unfocus;
   public static mFont tahoma_7;
   public static mFont tahoma_7_blue1;
   public static mFont tahoma_7_green2;
   public static mFont tahoma_7_yellow;
   public static mFont tahoma_7_grey;
   public static mFont tahoma_7_red;
   public static mFont tahoma_7_blue;
   public static mFont tahoma_7_green;
   public static mFont tahoma_7_white;
   public static mFont t;
   private static mFont Q;
   private static mFont R;
   private static mFont S;
   public static mFont number_gray;
   private static mFont T;
   public static mFont v;
   public static mFont w;
   public static mFont x;
   public static mFont y;
   public static mFont z;
   public static mFont A;
   public static mFont B;
   public static mFont C;
   public static mFont D;
   public static mFont E;
   public static mFont F;
   public static mFont G;
   public static mFont H;
   public static mFont I;
   public static mFont J;
   private String U;
   public static int LEFT = 0;
   public static int RIGHT = 1;
   public static int CENTER = 2;
   public static int MISS = 4;
   public static int ORANGE = 5;

   private mFont(String var1, String var2, String var3, int var4) {
      try {
         this.N = var1;
         this.K = var4;
         this.U = var2;
         var1 = null;
         this.imgFont = mSystem.load(this.U);
         DataInputStream var9 = null;

         try {
            var9 = new DataInputStream(FireWorkMn.a(var3));
            this.fImages = new int[var9.readShort()][];

            for(int var10 = 0; var10 < this.fImages.length; ++var10) {
               this.fImages[var10] = new int[4];
               this.fImages[var10][0] = var9.readShort();
               this.fImages[var10][1] = var9.readShort();
               this.fImages[var10][2] = var9.readShort();
               this.fImages[var10][3] = var9.readShort();
               int var5 = this.fImages[var10][3];
               this.height = var5;
            }
         } catch (Exception e) {
            try {
               var9.close();
            } catch (IOException var8) {
               var8.printStackTrace();
            }
         }
      } catch (Exception var10) {
         var10.printStackTrace();
         System.out.println("paht data:" + var2);
      }

   }

   public final int getWidth() {
      return this.height;
   }

   public final int getWidth(String var1) {
      int var3 = 0;

      for(int var4 = 0; var4 < var1.length(); ++var4) {
         int var2;
         if ((var2 = this.N.indexOf(var1.charAt(var4))) == -1) {
            var2 = 0;
         }

         var3 += this.fImages[var2][2] + this.K;
      }

      return var3;
   }

   public void drawString(mGraphics var1, String var2, int var3, int var4, int var5) {
      int var6 = var2.length();
      if (var5 == 0) {
         var5 = var3;
      } else if (var5 == 1) {
         var5 = var3 - this.getWidth(var2);
      } else {
         var5 = var3 - (this.getWidth(var2) >> 1);
      }

      for(int var7 = 0; var7 < var6; ++var7) {
         if ((var3 = this.N.indexOf(var2.charAt(var7))) == -1) {
            var3 = 0;
         }

         if (var3 >= 0) {
            var1.drawRegion(this.imgFont, this.fImages[var3][0], this.fImages[var3][1], this.fImages[var3][2], this.fImages[var3][3], 0, var5, var4, 20);
         }

         var5 += this.fImages[var3][2] + this.K;
      }

   }

   public void drawString(mGraphics var1, String var2, int var3, int var4, int var5, mFont var6) {
      int var7 = var2.length();
      if (var5 == 0) {
         var5 = var3;
      } else if (var5 == 1) {
         var5 = var3 - this.getWidth(var2);
      } else {
         var5 = var3 - (this.getWidth(var2) >> 1);
      }

      for(int var8 = 0; var8 < var7; ++var8) {
         if ((var3 = this.N.indexOf(var2.charAt(var8))) == -1) {
            var3 = 0;
         }

         if (var3 >= 0) {
            var1.drawRegion(var6.imgFont, this.fImages[var3][0], this.fImages[var3][1], this.fImages[var3][2], this.fImages[var3][3], 0, var5 + 1, var4, 20);
            var1.drawRegion(var6.imgFont, this.fImages[var3][0], this.fImages[var3][1], this.fImages[var3][2], this.fImages[var3][3], 0, var5, var4 + 1, 20);
            var1.drawRegion(this.imgFont, this.fImages[var3][0], this.fImages[var3][1], this.fImages[var3][2], this.fImages[var3][3], 0, var5, var4, 20);
         }

         var5 += this.fImages[var3][2] + this.K;
      }

   }

   public final String[] splitFontArray(String var1, int var2) {
      int var3 = var2;
      String var10 = var1;
      mFont var8 = this;
      MyVector var4 = new MyVector("vLine");
      String var5 = "";

      for(int var6 = 0; var6 < var10.length(); ++var6) {
         if (var10.charAt(var6) != '\n' && var10.charAt(var6) != '\b') {
            var5 = var5 + var10.charAt(var6);
            if (var8.getWidth(var5) > var3) {
               int var7;
               for(var7 = var5.length() - 1; var7 >= 0 && var5.charAt(var7) != ' '; --var7) {
               }

               if (var7 < 0) {
                  var7 = var5.length() - 1;
               }

               var4.addElement(var5.substring(0, var7));
               var6 = var6 - (var5.length() - var7) + 1;
               var5 = "";
            }

            if (var6 == var10.length() - 1 && !var5.trim().equals("")) {
               var4.addElement(var5);
            }
         } else {
            var4.addElement(var5);
            var5 = "";
         }
      }

      MyVector var9 = var4;
      String[] var11 = new String[var4.size()];

      for(var3 = 0; var3 < var9.size(); ++var3) {
         var11[var3] = var9.elementAt(var3).toString();
      }

      return var11;
   }

   public void b(mGraphics var1, String var2, int var3, int var4, int var5) {
      this.drawString(var1, var2, var3, var4, 2);
   }

   public void b(mGraphics var1, String var2, int var3, int var4, int var5, mFont var6) {
      this.drawString(var1, var2, var3, var4, var5, var6);
   }

   static {
      tahoma_7b_red = new mFont(str, "/myfont/tahoma_7b_red.png", "/myfont/tahoma_7b", 0);
      tahoma_7b_blue = new mFont(str, "/myfont/tahoma_7b_blue.png", "/myfont/tahoma_7b", 0);
      tahoma_7b_white = new mFont(str, "/myfont/tahoma_7b_white.png", "/myfont/tahoma_7b", 0);
      tahoma_7b_yellow = new mFont(str, "/myfont/tahoma_7b_yellow.png", "/myfont/tahoma_7b", 0);
      tahoma_7b_yellowSmall = new mFont(str, "/myfont/tahoma_7b_yellow.png", "/myfont/tahoma_7b", 0);
      tahoma_7b_dark = new mFont(str, "/myfont/tahoma_7b_brown.png", "/myfont/tahoma_7b", 0);
      tahoma_7b_green2 = new mFont(str, "/myfont/tahoma_7b_green2.png", "/myfont/tahoma_7b", 0);
      tahoma_7b_green = new mFont(str, "/myfont/tahoma_7b_green.png", "/myfont/tahoma_7b", 0);
      tahoma_7b_focus = new mFont(str, "/myfont/tahoma_7b_focus.png", "/myfont/tahoma_7b", 0);
      tahoma_7b_unfocus = new mFont(str, "/myfont/tahoma_7b_unfocus.png", "/myfont/tahoma_7b", 0);
      tahoma_7 = new mFont(str, "/myfont/tahoma_7.png", "/myfont/tahoma_7", 0);
      tahoma_7_blue1 = new mFont(str, "/myfont/tahoma_7_blue1.png", "/myfont/tahoma_7", 0);
      tahoma_7_green2 = new mFont(str, "/myfont/tahoma_7_green2.png", "/myfont/tahoma_7", 0);
      tahoma_7_yellow = new mFont(str, "/myfont/tahoma_7_yellow.png", "/myfont/tahoma_7", 0);
      tahoma_7_grey = new mFont(str, "/myfont/tahoma_7_grey.png", "/myfont/tahoma_7", 0);
      tahoma_7_red = new mFont(str, "/myfont/tahoma_7_red.png", "/myfont/tahoma_7", 0);
      tahoma_7_blue = new mFont(str, "/myfont/tahoma_7_blue.png", "/myfont/tahoma_7", 0);
      tahoma_7_green = new mFont(str, "/myfont/tahoma_7_green.png", "/myfont/tahoma_7", 0);
      tahoma_7_white = new mFont(str, "/myfont/tahoma_7_white.png", "/myfont/tahoma_7", 0);
      t = new mFont(str, "/myfont/tahoma_8b.png", "/myfont/tahoma_8b", -1);
      Q = new mFont(" 0123456789+-", "/myfont/number_yellow.png", "/myfont/number", 0);
      R = new mFont(" 0123456789+-", "/myfont/number_red.png", "/myfont/number", 0);
      S = new mFont(" 0123456789+-", "/myfont/number_green.png", "/myfont/number", 0);
      number_gray = new mFont(" 0123456789+-", "/myfont/number_gray.png", "/myfont/number", 0);
      T = new mFont(" 0123456789+-", "/myfont/number_orange.png", "/myfont/number", 0);
      v = R;
      w = tahoma_7b_white;
      x = Q;
      y = S;
      z = T;
      A = tahoma_7_blue1;
      B = tahoma_7_red;
      C = tahoma_7_yellow;
      D = tahoma_7_green;
      E = tahoma_7_grey;
      F = tahoma_7_yellow;
      G = tahoma_7b_green2;
      H = tahoma_7_white;
      I = tahoma_7b_green;
      J = tahoma_7_blue1;
   }
}
