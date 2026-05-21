package nro;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.microedition.lcdui.Image;
import main.GameCanvas;

public final class CreateCharScr extends mScreen implements IActionListener {
   public static CreateCharScr a;
   public static boolean b = false;
   private static TField c;
   private static int indexGender;
   private static int e;
   private static int f;
   private static int[][] g = new int[][]{{64, 30, 31}, {9, 29, 32}, {6, 27, 28}};
   private static int[] h = new int[]{2, 13, 8};
   private static int[] i = new int[]{1, 12, 7};
   private int[] j = new int[]{0, 4, 8};
   private int k = 168;
   private int l = 350;
   private int m = 45;
   private int n;
   private int o;

   public static CreateCharScr a() {
      if (a == null) {
         a = new CreateCharScr();
      }

      return a;
   }

   private static void a(byte[] var0) throws IOException {
      for(int var2 = 0; var2 < var0.length; ++var2) {
         InputStream var1 = FireWorkMn.a("/mymap/" + var0[var2]);
         DataInputStream var4 = new DataInputStream(var1);
         MapTemplate.a[var2] = (char)var4.read();
         MapTemplate.b[var2] = (char)var4.read();
         MapTemplate.maps[var2] = new int[var4.available()];

         for(int var3 = 0; var3 < MapTemplate.a[var2] * MapTemplate.b[var2]; ++var3) {
            MapTemplate.maps[var2][var3] = var4.read();
         }

         MapTemplate.f[var2] = new int[MapTemplate.maps[var2].length];
      }

   }

   public void switchToMe() {
      LoginScr.isContinueToLogin = false;
      GameCanvas.menu.showMenu = false;
      GameCanvas.endDlg();
      super.switchToMe();
      indexGender = Res.random(0, 3);
      e = Res.random(0, 3);
      this.doChangeMap();
      Char.isLoadingMap = false;
      if (c != null) {
         c.name = mResources.av;
      }

      ServerListScreen.k = 0;
   }

   private void doChangeMap() {
      TileMap.maps = new int[MapTemplate.maps[indexGender].length];

      for(int var1 = 0; var1 < MapTemplate.maps[indexGender].length; ++var1) {
         TileMap.maps[var1] = MapTemplate.maps[indexGender][var1];
      }

      TileMap.types = MapTemplate.f[indexGender];
      TileMap.pxh = MapTemplate.d[indexGender];
      TileMap.pxw = MapTemplate.c[indexGender];
      TileMap.tileID = MapTemplate.c[indexGender];
      TileMap.tmw = MapTemplate.a[indexGender];
      TileMap.tmh = MapTemplate.b[indexGender];
      TileMap.tileID = this.j[indexGender] + 1;
      TileMap.h();
      GameCanvas.loadBG(this.j[indexGender]);
      GameScr.loadCamera(this.k, this.l);
   }

   public CreateCharScr() {
      try {
         if (!GameCanvas.lowGraphic) {
            byte[] var1 = new byte[]{39, 40, 41};
            if (!GameCanvas.lowGraphic) {
               try {
                  for(int var3 = 0; var3 < var1.length; ++var3) {
                     InputStream var2 = FireWorkMn.a("/mymap/mapTable" + var1[var3]);
                     DataInputStream var14;
                     short var4 = (var14 = new DataInputStream(var2)).readShort();
                     MapTemplate.g[var3] = new MyVector("MapTemplate.vCurrItem[a] ");

                     for(int var5 = 0; var5 < var4; ++var5) {
                        short var6 = var14.readShort();
                        short var7 = var14.readShort();
                        short var8 = var14.readShort();
                        if (TileMap.a(var6) != null) {
                           BgItem var9 = TileMap.a(var6);
                           BgItem var10;
                           (var10 = new BgItem()).a = var6;
                           var10.c = var9.c;
                           var10.f = var9.f;
                           var10.g = var9.g;
                           var10.d = var7 * TileMap.size;
                           var10.e = var8 * TileMap.size;
                           var10.h = var9.h;
                           MapTemplate.g[var3].addElement(var10);
                           if (!BgItem.k.containsKey(String.valueOf(var10.c))) {
                              Image var15;
                              try {
                                 var15 = mSystem.load("/mapBackGround/" + var10.c + ".png");
                                 BgItem.k.put(String.valueOf(var10.c), var15);
                              } catch (Exception e) {
                                 if ((var15 = mSystem.loadImage("/mapBackGround/" + var10.c + ".png")) == null) {
                                    var15 = Image.createRGBImage(new int[]{-2013265920}, 1, 1, true);
                                    Service.gI().c(var10.c);
                                 }

                                 BgItem.k.put(String.valueOf(var10.c), var15);
                              }

                              BgItem.m.addElement(String.valueOf(var10.c));
                           }

                           if (!BgItem.a(String.valueOf(var10.c))) {
                              BgItem.l.addElement(String.valueOf(var10.c));
                           }
                        }
                     }
                  }
               } catch (Exception var15) {
                  var15.printStackTrace();
               }
            }
         }

         a(new byte[]{39, 40, 41});
      } catch (Exception var16) {
         var16.printStackTrace();
      }

      if (GameCanvas.w <= 200) {
         GameScr.d(128, 100);
         GameScr.bK = (GameCanvas.w - 128) / 2;
         GameScr.bJ = 10;
         this.l += 15;
         this.m -= 15;
      }

      indexGender = 1;
      (c = new TField()).width = GameCanvas.loginScr.tfUser.width;
      if (GameCanvas.w < 200) {
         c.width = 60;
      }

      c.height = 26;
      if (GameCanvas.w < 200) {
         c.a = GameScr.bK + 45;
         c.b = GameScr.bJ + 12;
      } else {
         c.a = GameCanvas.w / 2 - c.width / 2;
         c.b = 35;
      }

      if (!GameCanvas.isTouch) {
         c.isFocus = true;
      }

      c.setIputType(0);
      c.name = mResources.av;
      if (c.getText().equals("@")) {
         c.setText(GameCanvas.loginScr.tfUser.getText().substring(0, GameCanvas.loginScr.tfUser.getText().indexOf("@")));
      }

      indexGender = 1;
      e = 0;
      super.center = new Command(mResources.by, this, 8000, (Object)null);
      super.left = new Command(mResources.bz, this, 8001, (Object)null);
      if (!GameCanvas.isTouch) {
         super.right = c.j;
      }

   }

   public void keyPress(int var1) {
      c.keyPress(var1);
   }

   public void update() {
      ++this.n;
      if (this.n > 30) {
         this.n = 0;
      }

      if (this.n % 15 < 5) {
         this.o = 0;
      } else {
         this.o = 1;
      }

      c.update();
      if (f != 0) {
         c.isFocus = false;
      }

   }

   public void updateKey() {
      if (GameCanvas.keyPressed[2] && --f < 0) {
         f = mResources.aJ.length - 1;
      }

      if (GameCanvas.keyPressed[8] && ++f >= mResources.aJ.length) {
         f = 0;
      }

      if (f == 0) {
         if (!GameCanvas.isTouch) {
            super.right = c.j;
         }

         c.update();
      }

      if (f == 1) {
         if (GameCanvas.keyPressed[4]) {
            if (--indexGender < 0) {
               indexGender = mResources.aK.length - 1;
            }

            this.doChangeMap();
         }

         if (GameCanvas.keyPressed[6]) {
            if (++indexGender > mResources.aK.length - 1) {
               indexGender = 0;
            }

            this.doChangeMap();
         }

         super.right = null;
      }

      if (f == 2) {
         if (GameCanvas.keyPressed[4] && --e < 0) {
            e = mResources.fm[0].length - 1;
         }

         if (GameCanvas.keyPressed[6] && ++e > mResources.fm[0].length - 1) {
            e = 0;
         }

         super.right = null;
      }

      if (GameCanvas.isPointerJustRelease) {
         byte var1 = 110;
         byte var2 = 60;
         if (GameCanvas.w > GameCanvas.h) {
            var1 = 100;
            var2 = 40;
         }

         if (GameCanvas.isPointerHoldIn(GameCanvas.w / 2 - 117, 15, 234, 80)) {
            f = 0;
            c.isFocus = true;
         }

         int var3;
         if (GameCanvas.isPointerHoldIn(GameCanvas.w / 2 - 117, var1 - 30, 234, var2 + 5)) {
            f = 1;
            var3 = indexGender;
            if ((indexGender = (GameCanvas.o - (GameCanvas.w / 2 - 117)) / 78) < 0) {
               indexGender = 0;
            }

            if (indexGender > mResources.aK.length - 1) {
               indexGender = mResources.aK.length - 1;
            }

            if (var3 != indexGender) {
               this.doChangeMap();
            }
         }

         if (GameCanvas.isPointerHoldIn(GameCanvas.w / 2 - 117, var1 - 30 + var2 + 5, 234, 65)) {
            f = 2;
            var3 = e;
            if ((e = (GameCanvas.o - (GameCanvas.w / 2 - 117)) / 78) < 0) {
               e = 0;
            }

            if (e > mResources.fm[0].length - 1) {
               e = mResources.fm[0].length - 1;
            }

            if (var3 != f) {
               this.doChangeMap();
            }
         }
      }

      super.updateKey();
      GameCanvas.clearKeyHold();
      GameCanvas.clearKeyPressed();
   }

   public void paint(mGraphics var1) {
      if (!Char.isLoadingMap) {
         GameCanvas.paintBackground(var1);
         var1.translate(-GameScr.cmx, -GameScr.cmy);
         int var2;
         if (!GameCanvas.lowGraphic) {
            for(var2 = 0; var2 < MapTemplate.g[indexGender].size(); ++var2) {
               BgItem var3;
               if ((var3 = (BgItem)MapTemplate.g[indexGender].elementAt(var2)).c != -1 && var3.h == 1) {
                  var3.a(var1);
               }
            }
         }

         if (mSystem.typeClient == 5) {
            GameCanvas.b(var1);
         } else {
            TileMap.paintOutTilemap(var1);
         }

         byte var8 = 30;
         if (GameCanvas.w == 128) {
            var8 = 20;
         }

         int var9 = g[indexGender][e];
         int var4 = h[indexGender];
         int var5 = i[indexGender];
         var1.drawImage(TileMap.x, this.k, this.l + this.m, 3);
         Rms var10 = GameScr.x[var9];
         Rms var11 = GameScr.x[var4];
         Rms var12 = GameScr.x[var5];
         SmallImage.drawSmallImage(var1, var10.a[Char.CharInfo[this.o][0][0]].a, this.k + Char.CharInfo[this.o][0][1] + var10.a[Char.CharInfo[this.o][0][0]].b, this.l - Char.CharInfo[this.o][0][2] + var10.a[Char.CharInfo[this.o][0][0]].c + this.m, 0, 0);
         SmallImage.drawSmallImage(var1, var11.a[Char.CharInfo[this.o][1][0]].a, this.k + Char.CharInfo[this.o][1][1] + var11.a[Char.CharInfo[this.o][1][0]].b, this.l - Char.CharInfo[this.o][1][2] + var11.a[Char.CharInfo[this.o][1][0]].c + this.m, 0, 0);
         SmallImage.drawSmallImage(var1, var12.a[Char.CharInfo[this.o][2][0]].a, this.k + Char.CharInfo[this.o][2][1] + var12.a[Char.CharInfo[this.o][2][0]].b, this.l - Char.CharInfo[this.o][2][2] + var12.a[Char.CharInfo[this.o][2][0]].c + this.m, 0, 0);
         int var6;
         if (!GameCanvas.lowGraphic) {
            for(var6 = 0; var6 < MapTemplate.g[indexGender].size(); ++var6) {
               BgItem var7;
               if ((var7 = (BgItem)MapTemplate.g[indexGender].elementAt(var6)).c != -1 && var7.h == 3) {
                  var7.a(var1);
               }
            }
         }

         var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
         if (GameCanvas.w < 200) {
            Paint.paintFrame(GameScr.bK, GameScr.bJ, GameScr.bL, GameScr.bM, var1);
            SmallImage.drawSmallImage(var1, var10.a[Char.CharInfo[0][0][0]].a, GameCanvas.w / 2 + Char.CharInfo[0][0][1] + var10.a[Char.CharInfo[0][0][0]].b, GameScr.bJ + 30 + var8 * 3 - Char.CharInfo[0][0][2] + var10.a[Char.CharInfo[0][0][0]].c + this.m, 0, 0);
            SmallImage.drawSmallImage(var1, var11.a[Char.CharInfo[0][1][0]].a, GameCanvas.w / 2 + Char.CharInfo[0][1][1] + var11.a[Char.CharInfo[0][1][0]].b, GameScr.bJ + 30 + var8 * 3 - Char.CharInfo[0][1][2] + var11.a[Char.CharInfo[0][1][0]].c + this.m, 0, 0);
            SmallImage.drawSmallImage(var1, var12.a[Char.CharInfo[0][2][0]].a, GameCanvas.w / 2 + Char.CharInfo[0][2][1] + var12.a[Char.CharInfo[0][2][0]].b, GameScr.bJ + 30 + var8 * 3 - Char.CharInfo[0][2][2] + var12.a[Char.CharInfo[0][2][0]].c + this.m, 0, 0);

            for(var6 = 0; var6 < mResources.aJ.length; ++var6) {
               if (f == var6) {
                  var1.drawRegion(GameScr.arrow, 0, 0, 13, 16, 2, GameScr.bK + 10 + (GameCanvas.gameTick % 7 > 3 ? 1 : 0), GameScr.bJ + 35 + var6 * var8, StaticObj.f);
                  var1.drawRegion(GameScr.arrow, 0, 0, 13, 16, 0, GameScr.bK + GameScr.bL - 10 - (GameCanvas.gameTick % 7 > 3 ? 1 : 0), GameScr.bJ + 35 + var6 * var8, StaticObj.f);
               }

               mFont.tahoma_7b_dark.drawString(var1, mResources.aJ[var6], GameScr.bK + 20, GameScr.bJ + 30 + var6 * var8, 0);
            }

            mFont.tahoma_7b_dark.drawString(var1, mResources.aK[indexGender], GameScr.bK + 70, GameScr.bJ + 30 + var8 * 1, 0);
            mFont.tahoma_7b_dark.drawString(var1, mResources.fm[indexGender][e], GameScr.bK + 55, GameScr.bJ + 30 + var8 * 2, 0);
         } else {
            byte var13 = 110;
            byte var14 = 60;
            if (GameCanvas.w > GameCanvas.h) {
               var13 = 100;
               var14 = 45;
            }

            for(var2 = 0; var2 < 3; ++var2) {
               if (var2 != indexGender) {
                  var1.drawImage(GameScr.imgLbtn, GameCanvas.w / 2 - 78 + var2 * 78, var13, 3);
               } else {
                  if (f == 1) {
                     var1.drawRegion(GameScr.arrow, 0, 0, 13, 16, 4, GameCanvas.w / 2 - 78 + var2 * 78, var13 - 20 + (GameCanvas.gameTick % 7 > 3 ? 1 : 0), StaticObj.f);
                  }

                  var1.drawImage(GameScr.imgLbtnFocus, GameCanvas.w / 2 - 78 + var2 * 78, var13, 3);
               }

               mFont.tahoma_7b_dark.drawString(var1, mResources.aK[var2], GameCanvas.w / 2 - 78 + var2 * 78, var13 - 5, 2);
            }

            for(var2 = 0; var2 < 3; ++var2) {
               if (var2 != e) {
                  var1.drawImage(GameScr.imgLbtn, GameCanvas.w / 2 - 78 + var2 * 78, var13 + var14, 3);
               } else {
                  if (f == 2) {
                     var1.drawRegion(GameScr.arrow, 0, 0, 13, 16, 4, GameCanvas.w / 2 - 78 + var2 * 78, var13 + var14 - 20 + (GameCanvas.gameTick % 7 > 3 ? 1 : 0), StaticObj.f);
                  }

                  var1.drawImage(GameScr.imgLbtnFocus, GameCanvas.w / 2 - 78 + var2 * 78, var13 + var14, 3);
               }

               mFont.tahoma_7b_dark.drawString(var1, mResources.fm[indexGender][var2], GameCanvas.w / 2 - 78 + var2 * 78, var13 + var14 - 5, 2);
            }

            if (f == 0) {
               var1.drawRegion(GameScr.arrow, 0, 0, 13, 16, 4, GameCanvas.w / 2, 20 + (GameCanvas.gameTick % 7 > 3 ? 1 : 0), StaticObj.f);
            }
         }

         c.paint(var1);
         var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
         mFont.tahoma_7b_white.drawString(var1, mResources.server + " " + LoginScr.serverName, 5, 5, 0, mFont.tahoma_7b_dark);
         super.paint(var1);
      }

   }

   public void perform(int var1, Object var2) {
      switch (var1) {
         case 8000:
            if (c.getText().equals("")) {
               GameCanvas.startOKDlg(mResources.ar);
               return;
            } else if (c.getText().length() < 5) {
               GameCanvas.startOKDlg(mResources.as);
               return;
            } else {
               if (c.getText().length() > 15) {
                  GameCanvas.startOKDlg(mResources.at);
                  return;
               }

               InfoDlg.a();
               Service.gI().a(c.getText(), indexGender, g[indexGender][e]);
               return;
            }
         case 8001:
            LoginScr var10000 = GameCanvas.loginScr;
            if (LoginScr.isLogin2) {
               GameCanvas.startYesNoDlg(mResources.fS, new Command(mResources.YES, this, 10019, (Object)null), new Command(mResources.NO, this, 10020, (Object)null));
               return;
            }

            Session_ME.gI().close();
            GameCanvas.serverScreen.switchToMe();
            return;
         case 10019:
            Session_ME.gI().close();
            GameCanvas.endDlg();
            GameCanvas.serverScreen.switchToMe();
         default:
            return;
         case 10020:
            GameCanvas.endDlg();
      }
   }
}
