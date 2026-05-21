package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;
import mod.UtilsGame.GameUtils;

public final class Teleport {
   public static MyVector vTeleport = new MyVector("vTeleport");
   public int x;
   public int y;
   private int f;
   public int type;
   public boolean isMe;
   public int y2;
   public int id;
   private int j;
   private int k;
   private static Image[] l = new Image[5];
   private static Image m;
   public boolean isUp;
   public boolean isDown;
   private boolean p = false;
   public boolean e;
   private boolean q;
   private int r;
   private int s = 1;
   private int t;
   private int u;
   private boolean v;
   private boolean w;
   public Char newChar;

   public Teleport(int var1, int var2, int var3, int var4, int var5, boolean var6, int var7) {
      this.x = var1;
      this.y = 5;
      this.y2 = var2;
      Res.outz("TELEPORT x= " + var1 + " y= " + var2 + " type= " + var5);
      this.f = var3;
      this.type = var5;
      this.isMe = var6;
      this.j = var4;
      this.k = var7;
      this.r = 0;
      var2 = 0;

      while(var2 < 100) {
         ++var2;
         this.y2 += 12;
         if (TileMap.tileTypeAt(var1, this.y2, 2)) {
            if (this.y2 % 24 != 0) {
               this.y2 -= this.y2 % 24;
            }
            break;
         }
      }

      Res.outz("Y2= " + this.y2 + "--------------------------------------------------------------");
      this.isDown = true;
      this.isUp = false;
      if (this.k > 2) {
         this.y2 += 4;
         if (l[3] == null) {
            l[3] = mSystem.loadImage("/mainImage/myTexture2dmaybay4a.png");
         }

         if (l[4] == null) {
            l[4] = mSystem.loadImage("/mainImage/myTexture2dmaybay4b.png");
         }

         if (m == null) {
            m = mSystem.loadImage("/mainImage/hole.png");
         }
      } else if (l[var7] == null) {
         l[var7] = mSystem.load("/mainImage/myTexture2dmaybay" + (var7 + 1) + ".png");
      }

      if (var1 > GameScr.cmx && var1 < GameScr.cmx + GameCanvas.w && this.y2 > 100) {
         SoundMn.gI();
         SoundMn.gI();
         this.p = true;
         SoundMn.gI();
      }

   }

   public static void addTeleport(Teleport var0) {
      vTeleport.addElement(var0);
   }

   public void a(mGraphics var1) {
      if (this.k > 2 && this.v) {
         var1.drawImage(m, this.x, this.y2 + 20, StaticObj.c);
      }

   }

   public void b(mGraphics var1) {
      if (!Char.isLoadingMap && this.x >= GameScr.cmx && this.x <= GameScr.cmx + GameCanvas.w) {
         Rms var2 = GameScr.x[this.f];
         byte var3 = 0;
         byte var4 = 0;
         if (this.k == 0) {
            var3 = 15;
            var4 = 40;
         }

         if (this.k == 1) {
            var3 = 7;
            var4 = 55;
         }

         if (this.k == 2) {
            var3 = 18;
            var4 = 52;
         }

         if (this.q && this.k < 3) {
            SmallImage.drawSmallImage(var1, var2.a[Char.CharInfo[0][0][0]].a, this.x + (this.j == 1 ? var3 : -var3), this.y - var4, this.j == 1 ? 0 : 2, StaticObj.a);
         }

         if (this.k < 3) {
            var1.drawRegion(l[this.k], 0, 0, mGraphics.getImageWidth(l[this.k]), mGraphics.getImageHeight(l[this.k]), this.j == 1 ? 2 : 0, this.x, this.y, StaticObj.c);
         } else if (this.isDown) {
            if (this.r > 10) {
               var1.drawRegion(l[4], 0, 0, mGraphics.getImageWidth(l[4]), mGraphics.getImageHeight(l[4]), this.j == 1 ? 2 : 0, this.j == 1 ? this.x - 11 : this.x + 11, this.y + 2, StaticObj.c);
            } else {
               var1.drawRegion(l[3], 0, 0, mGraphics.getImageWidth(l[3]), mGraphics.getImageHeight(l[3]), this.j == 1 ? 2 : 0, this.x, this.y, StaticObj.c);
            }
         } else if (this.r < 20) {
            var1.drawRegion(l[4], 0, 0, mGraphics.getImageWidth(l[4]), mGraphics.getImageHeight(l[4]), this.j == 1 ? 2 : 0, this.j == 1 ? this.x - 11 : this.x + 11, this.y + 2, StaticObj.c);
         } else {
            var1.drawRegion(l[3], 0, 0, mGraphics.getImageWidth(l[3]), mGraphics.getImageHeight(l[3]), this.j == 1 ? 2 : 0, this.x, this.y, StaticObj.c);
         }
      }

   }

   public void a() {
      GameUtils.XoaTauBay(this);
      if (this.k > 2 && this.e && this.y != -80) {
         if (this.isDown && this.r == 0) {
            if (GameCanvas.gameTick % 3 == 0) {
               ServerEffect.a(1, this.x, this.y, 1, 0);
            }
         } else if (this.isUp && GameCanvas.gameTick % 3 == 0) {
            ServerEffect.a(1, this.x, this.y + 16, 1, 1);
         }
      }

      ++this.t;
      if (this.t > 3) {
         this.t = 0;
      }

      int var1;
      if (this.isDown) {
         this.e = true;
         this.q = this.type != 0;
         if (this.k < 3) {
            if ((var1 = this.y2 - this.y >> 3) <= 0) {
               var1 = 1;
               this.e = false;
            }

            this.y += var1;
         } else {
            if (GameCanvas.gameTick % 2 == 0) {
               ++this.s;
            }

            if (this.y2 - this.y < this.s) {
               this.y = this.y2;
               this.e = false;
            } else {
               this.y += this.s;
            }
         }

         if (this.isMe && this.type == 1 && Char.myCharz().isTeleport) {
            Char.myCharz().cx = this.x;
            Char.myCharz().cy = this.y - 30;
            Char.myCharz().statusMe = 4;
            GameScr.cmtoX = this.x - GameScr.f;
            GameScr.cmtoY = this.y - GameScr.g - 1;
            GameScr.info1.isUpdate = false;
         }

         if (GameScr.findCharInMap(this.id) != null && !this.isMe && this.type == 1 && GameScr.findCharInMap(this.id).isTeleport) {
            GameScr.findCharInMap(this.id).cx = this.x;
            GameScr.findCharInMap(this.id).cy = this.y - 30;
            GameScr.findCharInMap(this.id).statusMe = 4;
         }

         if (Res.g(this.y - this.y2) < 50 && TileMap.tileTypeAt(this.x, this.y, 2)) {
            this.v = true;
            if (this.k < 3) {
               SoundMn.gI();
               if (this.y % 24 != 0) {
                  this.y -= this.y % 24;
               }

               ++this.r;
               if (this.r > 10) {
                  this.r = 0;
                  this.isDown = false;
                  this.isUp = true;
                  this.e = false;
               }

               if (this.type == 1) {
                  if (this.isMe) {
                     Char.myCharz().isTeleport = false;
                  } else if (GameScr.findCharInMap(this.id) != null) {
                     GameScr.findCharInMap(this.id).isTeleport = false;
                  }

                  this.q = false;
               }
            } else {
               this.y = this.y2;
               if (!this.w) {
                  ServerEffect.a(92, this.x + 4, this.y + 14, 1, 0);
                  GameScr.bt = 10;
                  this.w = true;
               }

               ++this.r;
               if (this.r > 30) {
                  this.r = 0;
                  this.isDown = false;
                  this.isUp = true;
                  this.e = false;
               }

               if (this.type == 1) {
                  if (this.isMe) {
                     Char.myCharz().isTeleport = false;
                  } else if (GameScr.findCharInMap(this.id) != null) {
                     GameScr.findCharInMap(this.id).isTeleport = false;
                  }

                  this.q = false;
               }
            }
         }
      } else if (this.isUp) {
         ++this.r;
         if (this.r > 30) {
            if ((var1 = this.y2 + 24 - this.y >> 3) > 30) {
               var1 = 30;
            }

            this.y -= var1;
            this.e = true;
         } else {
            if (this.r == 14 && this.p) {
               SoundMn.gI();
            }

            if (this.r > 0 && this.type == 0) {
               if (this.isMe) {
                  Char.myCharz().isTeleport = false;
                  if (Char.myCharz().statusMe != 14) {
                     Char.myCharz().statusMe = 3;
                  }

                  Char.myCharz().cvy = -3;
               } else if (GameScr.findCharInMap(this.id) != null) {
                  GameScr.findCharInMap(this.id).isTeleport = false;
                  if (GameScr.findCharInMap(this.id).statusMe != 14) {
                     GameScr.findCharInMap(this.id).statusMe = 3;
                  }

                  GameScr.findCharInMap(this.id).cvy = -3;
               }

               this.q = false;
            }

            if (this.r > 12 && this.type == 0) {
               if (this.isMe) {
                  Char.myCharz().isTeleport = true;
               } else if (GameScr.findCharInMap(this.id) != null) {
                  GameScr.findCharInMap(this.id).cx = this.x;
                  GameScr.findCharInMap(this.id).cy = this.y;
                  GameScr.findCharInMap(this.id).isTeleport = true;
               }

               this.q = true;
            }
         }

         if (this.isMe) {
            if (this.type == 0) {
               GameScr.cmtoX = this.x - GameScr.f;
               GameScr.cmtoY = this.y - GameScr.g - 1;
            }

            if (this.type == 1) {
               GameScr.info1.isUpdate = true;
            }
         }

         if (this.y <= -80) {
            if (this.isMe && this.type == 0) {
               Controller.isStopReadMessage = false;
               Char.ischangingMap = true;
            }

            if (!this.isMe && this.newChar != null && this.type == 0) {
               GameScr.vCharInMap.removeElement(this.newChar);
            }

            if (this.k < 3) {
               vTeleport.removeElement(this);
            } else {
               this.y = -80;
               ++this.u;
               if (this.u > 80) {
                  this.u = 0;
                  vTeleport.removeElement(this);
               }
            }
         }
      }

      if (this.e && this.k < 3 && Res.g(this.y - this.y2) <= 50 && GameCanvas.gameTick % 5 == 0) {
         EffecMn.addEff(new Effect(19, this.x, this.y2 + 20, 2, 1, -1));
      }

   }
}
