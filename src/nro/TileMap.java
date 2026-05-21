package nro;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.microedition.lcdui.Image;
import main.GameCanvas;
import main.GameMidlet;

public final class TileMap {
   public static int tmw;
   public static int tmh;
   public static int pxw;
   public static int pxh;
   public static int tileID;
   private static int I = -1;
   public static int[] maps;
   public static int[] types;
   private static Image[] J;
   private static Image K;
   private static Image L;
   public static Image h;
   private static Image M;
   private static Image N;
   public static byte size = 24;
   private static int O;
   private static int P;
   private static int Q;
   private static int R;
   public static boolean isMapDouble = false;
   public static String mapName = "";
   public static int mapID;
   public static int m = -1;
   public static int zoneID;
   public static int bgID;
   public static int bgType;
   public static int lastType = -1;
   public static byte planetID;
   public static byte s = -1;
   public static MyVector vGo = new MyVector("vGO");
   public static MyVector u = new MyVector("vItemBg");
   public static MyVector v = new MyVector("vCurrItem");
   public static String[] mapNames;
   public static Image x = mSystem.load("/mainImage/myTexture2dbong.png");
   private static int[] S;
   public static int[][] tileType;
   public static int[][][] tileIndex;
   public static Image A;
   public static int B;
   public static int C;
   public static int D;
   public static int E;
   public static int F;
   public static int G;
   public static int H;

   public static boolean a() {
      return mapID == 51 || mapID == 103 || mapID == 112 || mapID == 113 || mapID == 129 || mapID == 130;
   }

   public static boolean b() {
      return mapID == 39 || mapID == 40 || mapID == 41;
   }

   public static boolean c() {
      return GameScr.bY != null && mapID == GameScr.bY.l;
   }

   public static BgItem a(int var0) {
      for(int var1 = 0; var1 < u.size(); ++var1) {
         BgItem var2;
         if ((var2 = (BgItem)u.elementAt(var1)).a == var0) {
            return var2;
         }
      }

      return null;
   }

   public static boolean d() {
      for(int var0 = 0; var0 < S.length; ++var0) {
         if (mapID == S[var0]) {
            return true;
         }
      }

      return false;
   }

   public static boolean b(int var0) {
      if (var0 != 156 && var0 != 330 && var0 != 345 && var0 != 334) {
         if (mapID != 54 && mapID != 55 && mapID != 56 && mapID != 57 && mapID != 58 && mapID != 59 && mapID != 103) {
            int var1 = 0;

            for(int var2 = 0; var2 < v.size(); ++var2) {
               if (((BgItem)v.elementAt(var2)).a == var0) {
                  ++var1;
               }
            }

            if (var1 > 2) {
               return true;
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static void e() {
      if (K == null) {
         K = mSystem.loadImageRMS("/tWater/wtf.png");
      }

      if (L == null) {
         L = mSystem.loadImageRMS("/tWater/twtf.png");
      }

      if (h == null) {
         h = mSystem.loadImageRMS("/tWater/wts.png");
      }

      if (M == null) {
         M = mSystem.loadImageRMS("/tWater/wtsN.png");
      }

      if (N == null) {
         N = mSystem.loadImageRMS("/tWater/wtsN2.png");
      }

      System.gc();
   }

   public static void c(int var0) {
      pxh = tmh * size;
      pxw = tmw * size;
      --var0;

      try {
         for(int var1 = 0; var1 < tmw * tmh; ++var1) {
            for(int var2 = 0; var2 < tileType[var0].length; ++var2) {
               int[] var10001 = tileIndex[var0][var2];
               int var5 = tileType[var0][var2];
               int[] var4 = var10001;
               int var3 = var1;

               for(int var6 = 0; var6 < var4.length; ++var6) {
                  if (maps[var3] == var4[var6]) {
                     int[] var10000 = types;
                     var10000[var3] |= var5;
                     break;
                  }
               }
            }
         }
      } catch (Exception var9) {
         System.out.println("Error Load Map");
         var9.printStackTrace();
         GameMidlet.instance.exit();
      }

   }

   public static boolean isInAirMap() {
      return mapID == 45 || mapID == 46 || mapID == 48;
   }

   public static boolean g() {
      return isMapDouble || mapID == 45 || mapID == 46 || mapID == 48 || mapID == 51 || mapID == 52 || mapID == 103 || mapID == 112 || mapID == 113 || mapID == 115 || mapID == 117 || mapID == 118 || mapID == 119 || mapID == 120 || mapID == 121 || mapID == 125 || mapID == 129 || mapID == 130;
   }

   public static void paintTile(mGraphics var0, int var1, int var2, int var3) {
      try {
         if (J == null) {
            return;
         }

         if (J.length != 1) {
            var0.drawImage(J[var1], var2 * size, var3 * size, 0);
            return;
         }

         var0.drawRegion(J[0], 0, var1 * size, size, size, 0, var2 * size, var3 * size, 0);
      } catch (Exception var5) {
      }

   }

   private static void a(mGraphics var0, int var1, int var2, int var3, int var4) {
      try {
         if (J != null) {
            if (J.length == 1) {
               var0.drawRegion(J[0], 0, var1 * 24, 24, 24, 0, var2, var3, 0);
            } else {
               var0.drawImage(J[var1], var2, var3, 0);
            }
         }
      } catch (Exception var6) {
      }

   }

   public static void paintOutTilemap(mGraphics var0) {
      try {
         if (Char.isLoadingMap) {
            return;
         }

         GameScr.gI();
         GameScr.paintBgItem(var0, 1);

         int var1;
         int var2;
         int var3;
         for(var1 = GameScr.gssx; var1 < GameScr.gssxe; ++var1) {
            for(var2 = GameScr.gssy; var2 < GameScr.gssye; ++var2) {
               if (var1 != 0 && var1 != tmw - 1) {
                  var3 = maps[var2 * tmw + var1] - 1;
                  if ((tileTypeAt(var1, var2) & 256) != 256) {
                     if ((tileTypeAt(var1, var2) & 32) == 32) {
                        var0.drawRegion(K, 0, 24 * (GameCanvas.gameTick % 8 >> 1), 24, 24, 0, var1 * size, var2 * size, 0);
                     } else if ((tileTypeAt(var1, var2) & 128) == 128) {
                        var0.drawRegion(L, 0, 24 * (GameCanvas.gameTick % 8 >> 1), 24, 24, 0, var1 * size, var2 * size, 0);
                     } else if (tileID != 13 || var3 == -1) {
                        if (tileID == 2 && (tileTypeAt(var1, var2) & 512) == 512 && var3 != -1) {
                           a(var0, var3, var1 * size, var2 * size, 24);
                           a(var0, var3, var1 * size, var2 * size + 1, 24);
                        }

                        if ((tileTypeAt(var1, var2) & 16) == 16) {
                           P = (O = var1 * size - GameScr.cmx) - GameScr.f;
                           Q = (R = (size - 2) * P / size) + GameScr.f;
                           a(var0, var3, Q + GameScr.cmx, var2 * size, 24);
                        } else if ((tileTypeAt(var1, var2) & 512) == 512) {
                           if (var3 != -1) {
                              a(var0, var3, var1 * size, var2 * size, 24);
                              a(var0, var3, var1 * size, var2 * size + 1, 24);
                           }
                        } else if (var3 != -1) {
                           paintTile(var0, var3, var1, var2);
                        }
                     }
                  }
               }
            }
         }

         if (GameScr.cmx < 24) {
            for(var1 = GameScr.gssy; var1 < GameScr.gssye; ++var1) {
               if ((var2 = maps[var1 * tmw + 1] - 1) != -1) {
                  paintTile(var0, var2, 0, var1);
               }
            }
         }

         if (GameScr.cmx > GameScr.cmxLim) {
            var1 = tmw - 2;

            for(var2 = GameScr.gssy; var2 < GameScr.gssye; ++var2) {
               if ((var3 = maps[var2 * tmw + var1] - 1) != -1) {
                  paintTile(var0, var3, var1 + 1, var2);
               }
            }

            return;
         }
      } catch (Exception var4) {
      }

   }

   private static boolean i() {
      return mapID != 54 && mapID != 55 && mapID != 56 && mapID != 57 && mapID != 138 && mapID != 167;
   }

   public static void paintTilemap(mGraphics var0) {
      if (!GameCanvas.lowGraphic) {
         try {
            for(int var1 = GameScr.gssx; var1 < GameScr.gssxe; ++var1) {
               for(int var2 = GameScr.gssy; var2 < GameScr.gssye; ++var2) {
                  if ((tileTypeAt(var1, var2) & 64) == 64) {
                     Image var3;
                     if (tileID == 5) {
                        var3 = M;
                     } else if (tileID == 8) {
                        var3 = N;
                     } else {
                        var3 = h;
                     }

                     if (!i()) {
                        var0.drawRegion(var3, 0, 0, 24, 24, 0, var1 * size, var2 * size - 1, 0);
                        var0.drawRegion(var3, 0, 0, 24, 24, 0, var1 * size, var2 * size - 3, 0);
                     }

                     var0.drawRegion(var3, 0, (GameCanvas.gameTick % 8 >> 2) * 24, 24, 24, 0, var1 * size, var2 * size - 12, 0);
                     if (H == 0 && i()) {
                        H = var2 * size - 12;
                        int var5 = 16777215;
                        if (GameCanvas.ab == 2) {
                           var5 = 10871287;
                        } else if (GameCanvas.ab == 4) {
                           var5 = 8111470;
                        } else if (GameCanvas.ab == 7) {
                           var5 = 5693125;
                        } else if (GameCanvas.ab == 19) {
                           var5 = 16711680;
                        }

                        BackgroudEffect.a(var5, H + 15);
                     }
                  }
               }
            }

            BackgroudEffect.b(var0);
         } catch (Exception var5) {
         }
      }

   }

   public static void loadMapFromResource(int var0) throws IOException {
      InputStream var2 = FireWorkMn.a("/mymap/" + var0);
      DataInputStream var3;
      tmw = (char)(var3 = new DataInputStream(var2)).read();
      tmh = (char)var3.read();
      maps = new int[var3.available()];

      for(int var1 = 0; var1 < tmw * tmh; ++var1) {
         maps[var1] = (char)var3.read();
      }

      types = new int[maps.length];
   }

   public static final int tileTypeAt(int var0, int var1) {
      try {
         return types[var1 * tmw + var0];
      } catch (Exception var3) {
         return 1000;
      }
   }

   public static final int tileTypeAtPixel(int var0, int var1) {
      try {
         return types[var1 / size * tmw + var0 / size];
      } catch (Exception var3) {
         return 1000;
      }
   }

   public static final boolean tileTypeAt(int var0, int var1, int var2) {
      try {
         return (types[var1 / size * tmw + var0 / size] & var2) == var2;
      } catch (Exception var4) {
         return false;
      }
   }

   public static void b(int var0, int var1, int var2) {
      int[] var10000 = types;
      int var10001 = var1 / size * tmw + var0 / size;
      var10000[var10001] |= 512;
   }

   public static void c(int var0, int var1, int var2) {
      int[] var10000 = types;
      int var10001 = var1 / size * tmw + var0 / size;
      var10000[var10001] &= -513;
   }

   public static final int e(int var0) {
      return var0 / size * size;
   }

   public static final int f(int var0) {
      return var0 / size * size;
   }

   public static void h() {
      System.gc();
      if (I != tileID) {
         int var0;
         if (mSystem.typeClient != 5 && mSystem.typeClient != 3 && mSystem.typeClient != 8) {
            if (mSystem.loadImageRMS("/t/" + tileID + "$1.png") != null) {
               Rms.DeleteStorage("x" + mGraphics.zoomLevel + "t" + tileID);
               J = new Image[100];

               for(var0 = 0; var0 < J.length; ++var0) {
                  J[var0] = mSystem.loadImageRMS("/t/" + tileID + "$" + (var0 + 1) + ".png");
               }
            } else {
               Image var1;
               if ((var1 = mSystem.loadImageRMS("/t/" + tileID + ".png")) != null) {
                  (J = new Image[1])[0] = var1;
               }
            }
         } else if (mGraphics.zoomLevel == 1) {
            (J = new Image[1])[0] = mSystem.loadImage("/t/" + tileID + ".png");
         } else {
            J = new Image[100];

            for(var0 = 0; var0 < J.length; ++var0) {
               J[var0] = mSystem.loadImage("/t/" + tileID + "/" + (var0 + 1) + ".png");
            }
         }

         I = tileID;
      }

   }

   public static Waypoint isEnterWayPoint() {
      for(int i = 0; i < vGo.size(); ++i) {
         int cX = Char.myCharz().cx;
         int cY = Char.myCharz().cy;
         Waypoint wp = (Waypoint)vGo.elementAt(i);
         if (cX >= wp.minX && cX <= wp.maxX && cY >= wp.minY && cY <= wp.maxY) {
            return wp;
         }
      }

      return null;
   }

   public static int GetMapEndX() {
      return pxw;
   }

   public static int GetMapEndY() {
      return pxh;
   }

   static {
      new MyVector("vObject");
      S = new int[]{21, 22, 23, 39, 40, 41};
      int[] var10000 = new int[]{21, 22, 23, 24, 25, 26};
      var10000 = new int[]{0, 7, 14};
      A = mSystem.load("/bg/light.png");
      var10000 = new int[]{5257738, 8807192};
      H = 0;
   }
}
