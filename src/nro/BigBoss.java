package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;

public final class BigBoss extends Mob implements IMapObject {
   private static Image ad = mSystem.load("/mainImage/shadowBig.png");
   private static EffectData ae;
   public int a;
   public boolean b;
   private int af;
   private int ag;
   private boolean ah;
   private int ai;
   private boolean aj = true;
   private int ak;
   private int al;
   private boolean am;
   private boolean an;
   private int ao;
   private int ap;
   private Char[] aq;
   private int[] ar;
   private byte as;
   private int[] at = new int[]{0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1};
   private int[] au = new int[]{37, 37, 37, 38, 38, 38, 39, 39, 40, 40, 40, 39, 39, 39, 38, 38, 38};
   private int[] av;
   private int[] aw;
   private int[] ax;
   private int[] ay;
   private int[] az;
   private int[] aA;
   private int[] aB;
   private boolean aC;

   public void C() {
      ae = null;
      ae = new EffectData();
      String var1 = "/x" + mGraphics.zoomLevel + "/effectdata/" + 100 + "/data";

      try {
         ae.readData2(var1);
         ae.a = mSystem.loadImage("/effectdata/100/img.png");
      } catch (Exception var3) {
         Service.gI().h(this.templateId);
      }

      this.status = 2;
      this.v = ae.f;
      this.w = ae.g;
   }

   public void setBody(short var1) {
      this.changBody = true;
      this.smallBody = var1;
   }

   public void clearBody() {
      this.changBody = false;
   }

   public BigBoss(int var1, short var2, short var3, int var4, int var5, int var6, int var7) {
      int[] var10000 = new int[]{1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2};
      var10000 = new int[]{1, 1, 2, 2, 3, 3, 2};
      this.av = new int[]{0, 0, 34, 34, 35, 35, 36, 36, 2, 2, 1, 1};
      this.aw = new int[]{0, 0, 0, 4, 4, 6, 6, 9, 9, 10, 10, 13, 13, 15, 15, 17, 17, 19, 19, 21, 21, 23, 23};
      this.ax = new int[]{0, 0, 1, 1, 4, 4, 6, 6, 8, 8, 25, 25, 26, 26, 28, 28, 30, 30, 32, 32, 2, 2, 1, 1};
      this.ay = new int[]{37, 37, 5, 5, 7, 7, 11, 11, 14, 14, 16, 16, 18, 18, 20, 20, 22, 22, 24, 24};
      this.az = new int[]{37, 37, 37, 38, 38, 5, 5, 7, 7, 11, 11, 27, 27, 29, 29, 31, 31, 33, 33, 38, 38};
      this.aA = new int[]{8, 8, 9, 9, 10, 10, 12, 12};
      this.aB = new int[]{0, 0, 1, 1, 4, 4, 6, 6, 8, 8, 25, 25, 26, 26, 28, 28, 30, 30, 32, 32, 2, 2, 1, 1};
      byte[] var13 = new byte[]{-1, 1};
      this.xFirst = this.x = var2 + 20;
      this.yFirst = this.y = var3;
      this.mobId = var1;
      this.hp = var5;
      this.maxHp = var6;
      this.templateId = 70;
      this.U = 100;
      this.updateHp_bar();
      if (var7 == 0) {
         ae = null;
         ae = new EffectData();
         String var9 = "/x" + mGraphics.zoomLevel + "/effectdata/" + 101 + "/data";

         try {
            ae.readData2(var9);
            ae.a = mSystem.loadImage("/effectdata/101/img.png");
         } catch (Exception var12) {
            Service.gI().h(this.templateId);
         }

         this.v = ae.f;
         this.w = ae.g;
      }

      if (var7 == 1) {
         this.C();
      }

      if (var7 == 2) {
         this.C();
         this.b = true;
      }

      this.status = 2;
   }

   public void a(int[] var1) {
      ++this.ak;
      if (this.ak > var1.length - 1) {
         this.ak = 0;
      }

      this.al = var1[this.ak];
   }

   public void updateSuperEff() {
   }

   public void update() {
      if (this.i()) {
         BigBoss var1 = this;
         byte var2 = TileMap.size;
         this.af = this.x;
         this.ai = 0;
         if (this.ag > 0 && !TileMap.tileTypeAt(this.af, this.ag, 2)) {
            if (TileMap.tileTypeAt(this.af / var2, this.ag / var2) == 0) {
               this.ah = true;
            } else if (TileMap.tileTypeAt(this.af / var2, this.ag / var2) != 0 && !TileMap.tileTypeAt(this.af, this.ag, 2)) {
               this.af = this.x;
               this.ag = this.y;
               this.ah = false;
            }

            while(var1.ah && var1.ai < 10) {
               ++var1.ai;
               var1.ag += 24;
               if (TileMap.tileTypeAt(var1.af, var1.ag, 2)) {
                  if (var1.ag % 24 != 0) {
                     var1.ag -= var1.ag % 24;
                  }
                  break;
               }
            }
         }

         switch (this.status) {
            case 0:
            case 1:
               this.a(this.b ? this.au : this.at);
               if (GameCanvas.gameTick % 5 == 0) {
                  ServerEffect.addServerEffect(167, Res.random(this.x - 30, this.x + 30), Res.random(this.getY() + 20, this.getY() + 40), 1);
               }

               if (this.x != this.xFirst || this.y != this.yFirst) {
                  this.x += (this.xFirst - this.x) / 4;
                  this.y += (this.yFirst - this.y) / 4;
               }
               break;
            case 2:
               this.a(this.b ? this.au : this.at);
               if (this.x != this.xFirst || this.y != this.yFirst) {
                  this.x += (this.xFirst - this.x) / 4;
                  this.y += (this.yFirst - this.y) / 4;
               }

               return;
            case 3:
               this.f();
               return;
            case 4:
               this.timeStatus = 0;
               if (this.am) {
                  ++this.ao;
                  this.y -= this.ao;
                  this.a(this.aA);
                  if (this.y <= -500) {
                     this.am = false;
                     this.an = true;
                     this.ao = 0;
                  }
               }

               if (this.an) {
                  this.x = this.a;
                  this.ao += 2;
                  this.y += this.ao;
                  this.a(this.aB);
                  if (this.y > this.yFirst) {
                     this.y = this.yFirst;
                     this.an = false;
                     this.ao = 0;
                     this.status = 2;
                     GameScr.bt = 10;
                     this.aC = true;
                  }
               }

               return;
            case 5:
               this.timeStatus = 0;
               return;
            case 6:
               this.timeStatus = 0;
               ++this.q;
               this.y += this.q;
               if (this.y >= this.yFirst) {
                  this.y = this.yFirst;
                  this.q = 0;
                  this.status = 5;
                  return;
               }
               break;
            case 7:
               return;
         }
      }

   }

   public void d() {
   }

   public void setAttack(Char var1) {
      this.D = var1;
      this.q = 0;
      this.r = 0;
      this.status = 3;
      this.ak = 0;
      this.dir = var1.cx > this.x ? 1 : -1;
      int var2 = var1.cx;
      int var3 = var1.cy;
      if (Res.g(var2 - this.x) < this.v << 1 && Res.g(var3 - this.y) < this.w << 1) {
         if (this.x < var2) {
            this.x = var2 - this.v;
         } else {
            this.x = var2 + this.v;
         }

         this.s = 0;
      } else {
         this.s = 1;
      }

   }

   final boolean isSpecial() {
      return this.templateId >= 58 && this.templateId <= 65 || this.templateId == 67 || this.templateId == 68;
   }

   public void D() {
      this.status = 4;
      this.am = true;
   }

   public void setAttack(Char[] var1, int[] var2, byte var3) {
      this.aq = var1;
      this.ar = var2;
      this.as = var3;
      this.ak = 0;
      if (var3 < 3) {
         this.status = 3;
      }

      if (var3 == 3) {
         this.am = true;
         this.status = 4;
      }

      if (var3 == 4) {
         for(int var4 = 0; var4 < this.aq.length; ++var4) {
            this.aq[var4].doInjure(this.ar[var4], 0, false, false);
         }
      }

      if (var3 == 7) {
         this.status = 3;
      }

   }

   public void f() {
      if (this.as == 7) {
         if (this.ak > 8) {
            this.ak = 8;
         }

         this.a(this.av);
         if (GameCanvas.gameTick % 4 == 0) {
            ServerEffect.addServerEffect(70, this.x + (this.dir == 1 ? 15 : -15), this.y - 40, 1);
         }
      }

      int var1;
      if (this.as == 0) {
         if (this.ak == this.av.length - 1) {
            this.status = 2;
         }

         this.dir = this.x < this.aq[0].cx ? 1 : -1;
         this.a(this.av);
         if (this.ak == 8) {
            for(var1 = 0; var1 < this.aq.length; ++var1) {
               MonsterDart.addMonsterDart(this.x + (this.dir == 1 ? 45 : -45), this.y - 30, true, this.ar[var1], 0, this.aq[var1], 24);
            }
         }
      }

      if (this.as == 1) {
         if (this.ak == (this.b ? this.ay.length - 1 : this.aw.length - 1)) {
            this.status = 2;
         }

         this.dir = this.x < this.aq[0].cx ? 1 : -1;
         this.a(this.b ? this.ay : this.aw);
         this.x += (this.aq[0].cx - this.x) / 4;
         this.y += (this.aq[0].cy - this.y) / 4;
         if (this.ak == 18) {
            for(var1 = 0; var1 < this.aq.length; ++var1) {
               this.aq[var1].doInjure(this.ar[var1], 0, false, false);
               ServerEffect.addServerEffect(102, this.aq[var1].cx, this.aq[var1].cy, 1);
            }
         }
      }

      if (this.as == 2) {
         if (this.ak == (this.b ? this.az.length - 1 : this.ax.length - 1)) {
            this.status = 2;
         }

         this.dir = this.x < this.aq[0].cx ? 1 : -1;
         this.a(this.b ? this.az : this.ax);
         if (this.ak == 13) {
            GameScr.bt = 10;
            this.aC = true;

            for(var1 = 0; var1 < this.aq.length; ++var1) {
               this.aq[var1].doInjure(this.ar[var1], 0, false, false);
            }
         }
      }

   }

   public void g() {
   }

   public final boolean h() {
      if (this.x < GameScr.cmx) {
         return false;
      } else if (this.x > GameScr.cmx + GameScr.d) {
         return false;
      } else if (this.y < GameScr.cmy) {
         return false;
      } else if (this.y > GameScr.cmy + GameScr.e + 30) {
         return false;
      } else {
         return this.status != 0;
      }
   }

   public final boolean i() {
      return this.status != 0;
   }

   public final boolean checkIsBoss() {
      return this.isBoss || this.levelBoss > 0;
   }

   public void a(mGraphics var1) {
      if (ae != null && !this.Y) {
         if (this.M) {
            if (!this.changBody) {
               ae.a(var1, this.al, this.N, this.O, this.dir == 1 ? 0 : 1, 2);
            } else {
               SmallImage.drawSmallImage(var1, this.smallBody, this.N, this.O, this.dir == 1 ? 0 : 2, 33);
            }
         } else {
            if (this.aj && this.status != 0) {
               var1.drawImage(ad, this.af, this.yFirst, 3);
               var1.setClip(GameScr.cmx, GameScr.cmy - GameCanvas.ac, GameScr.d, GameScr.e + 2 * GameCanvas.ac);
            }

            var1.translate(0, GameCanvas.ac);
            if (!this.changBody) {
               ae.a(var1, this.al, this.x, this.y, this.dir == 1 ? 0 : 1, 2);
            } else {
               SmallImage.drawSmallImage(var1, this.smallBody, this.x, this.y - 9, this.dir == 1 ? 0 : 2, 33);
            }

            var1.translate(0, -GameCanvas.ac);
            int var2 = mGraphics.getImageWidth(this.X);
            int var3 = mGraphics.getImageHeight(this.X);
            int var4 = var2;
            int var6 = this.x - var2;
            int var7 = this.y - this.w - 5;
            int var5;
            if ((var5 = (var2 << 1) * this.V / 100) > var2) {
               if ((var5 -= var2) <= 0) {
                  var5 = 0;
               }
            } else {
               var4 = var5;
               var5 = 0;
            }

            var1.drawImage(GameScr.aI, var6, var7, 20);
            var1.drawImage(GameScr.aI, var6 + var2, var7, 20);
            var1.drawRegion(this.X, 0, 0, var4, var3, 0, var6, var7, 20);
            var1.drawRegion(this.X, 0, 0, var5, var3, 0, var6 + var2, var7, 20);
            if (this.aC) {
               ++this.ap;
               EffecMn.addEff(new Effect(this.as == 2 ? 19 : 22, this.x + this.ap * 50, this.y + 25, 2, 1, -1));
               EffecMn.addEff(new Effect(this.as == 2 ? 19 : 22, this.x - this.ap * 50, this.y + 25, 2, 1, -1));
               if (this.ap == 50) {
                  this.ap = 0;
                  this.aC = false;
               }
            }
         }
      }

   }

   public void startDie() {
      this.hp = 0;
      this.hp = 0;
      this.status = 1;
      this.q = -3;
      this.r = -this.dir;
      this.s = 0;
   }

   public void attackOtherMob(Mob var1) {
      this.D = null;
      this.q = 0;
      this.r = 0;
      this.status = 3;
      this.ak = 0;
      this.dir = var1.x > this.x ? 1 : -1;
      int var2 = var1.x;
      int var3 = var1.y;
      if (Res.g(var2 - this.x) < this.v << 1 && Res.g(var3 - this.y) < this.w << 1) {
         if (this.x < var2) {
            this.x = var2 - this.v;
         } else {
            this.x = var2 + this.v;
         }

         this.s = 0;
      } else {
         this.s = 1;
      }

   }

   public final int getX() {
      return this.x;
   }

   public final int getY() {
      return this.b ? this.y - 20 : this.y - 60;
   }

   public final int getH() {
      return 40;
   }

   public final int getW() {
      return 60;
   }

   public void stopMoving() {
      if (this.status == 5) {
         this.status = 2;
         this.q = this.r = this.s = 0;
      }

   }

   public final boolean isInvisible() {
      return this.status == 0 || this.status == 1;
   }

   public void r() {
      if (this.j != 0) {
         this.j = 0;
      }

   }

   public void s() {
   }

   public void t() {
   }
}
