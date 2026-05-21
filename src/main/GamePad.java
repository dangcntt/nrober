package main;

import nro.Char;
import nro.GameScr;
import nro.Res;
import nro.mGraphics;
import nro.mSystem;

public final class GamePad {
   private int e;
   private int f;
   private int g;
   private int h;
   private int i;
   private int j;
   private int R = 28;
   private int l;
   private int m;
   private int n;
   private int o;
   private int p;
   private int q;
   private int r;
   private int s;
   private int t;
   public int a;
   private int u;
   private boolean isGamePad = false;
   public boolean isSmallGamePad;
   public boolean c;
   public boolean d;

   public GamePad() {
      if (GameCanvas.w < 300) {
         this.isSmallGamePad = true;
         this.c = false;
         this.d = false;
      }

      if (GameCanvas.w >= 300 && GameCanvas.w <= 380) {
         this.isSmallGamePad = false;
         this.c = true;
         this.d = false;
      }

      if (GameCanvas.w > 380) {
         this.isSmallGamePad = false;
         this.c = false;
         this.d = true;
      }

      if (!this.d) {
         this.s = 0;
         this.a = GameCanvas.hw;
         this.t = GameCanvas.hh >> 1;
         this.u = GameCanvas.h - 80;
      } else {
         this.s = 0;
         this.a = GameCanvas.hw / 4 * 3 - 20;
         this.t = GameCanvas.hh >> 1;
         this.u = GameCanvas.h;
         if (mSystem.typeClient == 2) {
            this.s = 0;
            this.t = (GameCanvas.h >> 1) + 40;
            this.a = GameCanvas.hw / 4 * 3 - 40;
            this.u = GameCanvas.h;
         }
      }

   }

   public void a() {
      try {
         if (GameScr.isAnalog != 0) {
            if (GameCanvas.isPointerDown && !GameCanvas.isPointerJustRelease) {
               this.m = GameCanvas.q;
               this.n = GameCanvas.r;
               if (this.m >= 0 && this.m <= this.a && this.n >= this.t && this.n <= this.u) {
                  if (!this.isGamePad) {
                     this.e = this.g = this.m;
                     this.f = this.h = this.n;
                  }

                  this.isGamePad = true;
                  this.o = GameCanvas.o - this.e;
                  this.p = GameCanvas.p - this.f;
                  this.q = Res.e(this.o, 2) + Res.e(this.p, 2);
                  this.l = Res.sqrt(this.q);
                  if (Res.g(this.o) > 4 || Res.g(this.p) > 4) {
                     this.r = Res.a(this.o, this.p);
                     if (!GameCanvas.isPointerHoldIn(this.e - this.R, this.f - this.R, 2 * this.R, 2 * this.R)) {
                        if (this.l != 0) {
                           this.h = this.p * this.R / this.l;
                           this.g = this.o * this.R / this.l;
                           this.g += this.e;
                           this.h += this.f;
                           if (!Res.a(this.e - this.R, this.f - this.R, 2 * this.R, 2 * this.R, this.g, this.h)) {
                              this.g = this.i;
                              this.h = this.j;
                           } else {
                              this.i = this.g;
                              this.j = this.h;
                           }
                        } else {
                           this.g = this.i;
                           this.h = this.j;
                        }
                     } else {
                        this.g = GameCanvas.o;
                        this.h = GameCanvas.p;
                     }

                     GameCanvas.clearKeyHold();
                     boolean var1 = true;
                     boolean var10000;
                     if (GameScr.isAnalog == 0) {
                        var10000 = false;
                     } else if (Char.myCharz().statusMe == 3) {
                        var10000 = true;
                     } else {
                        int var5 = 2;

                        while(true) {
                           if (var5 <= 0) {
                              var10000 = true;
                              break;
                           }

                           int var2 = GameCanvas.arrPos[var5].a - GameCanvas.arrPos[var5 - 1].a;
                           int var3 = GameCanvas.arrPos[var5].b - GameCanvas.arrPos[var5 - 1].b;
                           if (Res.g(var2) > 2 && Res.g(var3) > 2) {
                              var10000 = false;
                              break;
                           }

                           --var5;
                        }
                     }

                     if (!var10000) {
                        GameCanvas.clearKeyHold();
                     } else if (this.r <= 360 && this.r >= 340 || this.r >= 0 && this.r <= 20) {
                        GameCanvas.keyHold[6] = true;
                        GameCanvas.keyPressed[6] = true;
                     } else if (this.r > 40 && this.r < 70) {
                        GameCanvas.keyHold[6] = true;
                        GameCanvas.keyPressed[6] = true;
                     } else if (this.r >= 70 && this.r <= 110) {
                        GameCanvas.keyHold[8] = true;
                        GameCanvas.keyPressed[8] = true;
                     } else if (this.r > 110 && this.r < 120) {
                        GameCanvas.keyHold[4] = true;
                        GameCanvas.keyPressed[4] = true;
                     } else if (this.r >= 120 && this.r <= 200) {
                        GameCanvas.keyHold[4] = true;
                        GameCanvas.keyPressed[4] = true;
                     } else if (this.r > 200 && this.r < 250) {
                        GameCanvas.keyHold[2] = true;
                        GameCanvas.keyPressed[2] = true;
                        GameCanvas.keyHold[4] = true;
                        GameCanvas.keyPressed[4] = true;
                     } else if (this.r >= 250 && this.r <= 290) {
                        GameCanvas.keyHold[2] = true;
                        GameCanvas.keyPressed[2] = true;
                     } else if (this.r > 290 && this.r < 340) {
                        GameCanvas.keyHold[2] = true;
                        GameCanvas.keyPressed[2] = true;
                        GameCanvas.keyHold[6] = true;
                        GameCanvas.keyPressed[6] = true;
                     }
                  }
               }
            } else {
               this.g = this.e = 45;
               if (!this.d) {
                  this.h = this.f = GameCanvas.h - 90;
               } else {
                  this.h = this.f = GameCanvas.h - 45;
               }

               this.isGamePad = false;
               GameCanvas.clearKeyHold();
            }
         }
      } catch (Exception var6) {
      }

   }

   public void a(mGraphics var1) {
      if (GameScr.isAnalog != 0) {
         var1.drawImage(GameScr.az, this.e, this.f, 3);
         var1.drawImage(GameScr.aA, this.g, this.h, 3);
      }

   }

   public final boolean b() {
      return GameScr.isAnalog == 0 ? false : this.isGamePad;
   }

   public final boolean c() {
      try {
         if (GameScr.isAnalog == 0) {
            return false;
         } else {
            boolean var1;
            if ((GameCanvas.o < 0 || GameCanvas.o > this.a || GameCanvas.p < this.t || GameCanvas.p > this.u) && GameCanvas.o < GameCanvas.w - 50) {
               var1 = false;
            } else {
               var1 = true;
            }

            return var1;
         }
      } catch (Exception var2) {
         return false;
      }
   }
}
