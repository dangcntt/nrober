package nro;

import main.GameCanvas;

public final class InfoMe {
   public int[][] charId = new int[3][];
   public Info b = new Info();
   private int j;
   private int k;
   private int l;
   private int m;
   public int cmy;
   private int n;
   private int o;
   private int p;
   public int cmx;
   private int q;
   private int r;
   public boolean isDone;
   public boolean isUpdate = true;
   public int g;
   public int h;
   public Command i;

   public InfoMe() {
      for(int var1 = 0; var1 < this.charId.length; ++var1) {
         this.charId[var1] = new int[3];
      }

   }

   public void a(mGraphics var1) {
      if ((!this.equals(GameScr.info2) || !GameScr.gI().x()) && (!this.equals(GameScr.info2) || GameScr.gI().popUpYesNo == null) && GameScr.bs && (GameCanvas.currentScreen == GameScr.gI() || GameCanvas.currentScreen == CrackBallScr.gI()) && ChatPopup.serverChatPopUp == null && this.isUpdate && !Char.ischangingMap && (!GameCanvas.panel.isShow || !this.equals(GameScr.info2))) {
         var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
         var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
         if (this.b != null) {
            this.b.a(var1, this.cmx, this.cmy, this.j);
         }

         if (this.b.info != null && this.b.info.charInfo == null && this.charId != null) {
            SmallImage.drawSmallImage(var1, this.charId[Char.myCharz().cgender][this.k], this.cmx, this.cmy + 3 + (GameCanvas.gameTick % 10 > 5 ? 1 : 0), this.j == 1 ? 0 : 2, StaticObj.f);
         }

         var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
      }

   }

   public void update() {
      if (this.b != null && this.b.infoWaitToShow != null && this.b.infoWaitToShow.size() == 0 && this.cmy != -40) {
         --this.b.f;
         if (this.b.f <= 0) {
            this.cmy = -40;
            this.b.e = 0;
            this.b.infoWaitToShow.removeAllElements();
            this.b.d = null;
            this.b.f = 200;
         }
      }

      if ((!this.equals(GameScr.info2) || GameScr.gI().popUpYesNo == null) && this.isUpdate) {
         if (this.cmy != this.m) {
            this.o = this.m - this.cmy << 2;
            this.n += this.o;
            this.cmy += this.n >> 4;
            this.n &= 15;
         }

         if (this.cmx != this.p) {
            this.r = this.p - this.cmx << 2;
            this.q += this.r;
            this.cmx += this.q >> 4;
            this.q &= 15;
         }

         ++this.l;
         if (this.l == 5) {
            this.l = 0;
            if (this.k == 0) {
               this.k = 1;
            } else {
               this.k = 0;
            }
         }

         if (this.b != null && (this.b == null || this.b.info != null)) {
            if (!this.isDone) {
               if (this.g > 0) {
                  --this.g;
                  if (this.g == 0) {
                     GameCanvas.panel.l();
                     GameCanvas.panel.show();
                  }
               }

               if (GameCanvas.gameTick % 3 == 0) {
                  if (Char.myCharz().cdir == 1) {
                     this.p = Char.myCharz().cx - 20 - GameScr.cmx;
                  }

                  if (Char.myCharz().cdir == -1) {
                     this.p = Char.myCharz().cx + 20 - GameScr.cmx;
                  }

                  if (this.p <= 24) {
                     this.p += this.b.c / 2;
                  }

                  if (this.p >= GameCanvas.w - 24) {
                     this.p -= this.b.c / 2;
                  }

                  this.m = Char.myCharz().cy - 40 - GameScr.cmy;
                  if (this.b.d != null && this.m < (this.b.d.length + 1) * 12 + 10) {
                     this.m = (this.b.d.length + 1) * 12 + 10;
                  }

                  if (this.b.info.charInfo != null) {
                     if (GameCanvas.w - 50 > 155 + this.b.i) {
                        this.p = GameCanvas.w - 60 - this.b.i / 2;
                        this.m = this.b.j + 10;
                     } else {
                        this.p = GameCanvas.w - 20 - this.b.i / 2;
                        this.m = 45 + this.b.j;
                        if (GameCanvas.w > GameCanvas.h || GameCanvas.w < 220) {
                           this.p = GameCanvas.w - 20 - this.b.i / 2;
                           this.m = this.b.j + 10;
                        }
                     }
                  }
               }

               if (this.cmx > Char.myCharz().cx - GameScr.cmx) {
                  this.j = -1;
               } else {
                  this.j = 1;
               }
            }

            if (this.b.info != null) {
               if (this.b.infoWaitToShow.size() > 1) {
                  InfoItem var1;
                  if (this.b.info.f == 0) {
                     ++this.b.e;
                     if (this.b.e >= this.b.info.b) {
                        this.b.e = 0;
                        this.b.infoWaitToShow.removeElementAt(0);
                        var1 = (InfoItem)this.b.infoWaitToShow.firstElement();
                        this.b.info = var1;
                        this.b.c();
                        return;
                     }
                  } else {
                     this.b.info.i = System.currentTimeMillis();
                     if (this.b.info.i - this.b.info.h >= 1000L) {
                        this.b.info.h = System.currentTimeMillis();
                        --this.b.info.f;
                     }

                     if (this.b.info.f == 0) {
                        this.b.infoWaitToShow.removeElementAt(0);
                        if (this.b.infoWaitToShow.size() == 0) {
                           return;
                        }

                        var1 = (InfoItem)this.b.infoWaitToShow.firstElement();
                        this.b.info = var1;
                        this.b.c();
                        return;
                     }
                  }
               } else if (this.b.infoWaitToShow.size() == 1) {
                  if (this.b.info.f == 0) {
                     ++this.b.e;
                     if (this.b.e >= this.b.info.b) {
                        this.isDone = true;
                     }

                     if (this.b.e == this.b.info.b) {
                        this.m = -40;
                        this.p = Char.myCharz().cx - GameScr.cmx + (Char.myCharz().cdir == 1 ? -20 : 20);
                     }

                     if (this.b.e >= this.b.info.b + 20) {
                        this.b.e = 0;
                        this.b.infoWaitToShow.removeAllElements();
                        this.b.d = null;
                        return;
                     }
                  } else {
                     this.b.info.i = System.currentTimeMillis();
                     if (this.b.info.i - this.b.info.h >= 1000L) {
                        this.b.info.h = System.currentTimeMillis();
                        --this.b.info.f;
                     }

                     if (this.b.info.f == 0) {
                        this.isDone = true;
                        this.m = -40;
                        this.p = Char.myCharz().cx - GameScr.cmx + (Char.myCharz().cdir == 1 ? -20 : 20);
                        this.b.e = 0;
                        this.b.infoWaitToShow.removeAllElements();
                        this.b.d = null;
                        this.i = null;
                     }
                  }
               }
            }
         }
      }

   }

   public void a(String var1, Char var2, boolean var3) {
      this.h = var2.charID;
      this.b.addInfo(var1, 3, var2, var3);
      this.isDone = false;
   }

   public void addInfo(String var1, int var2) {
      var1 = Res.changeString(var1);
      if (this.b.infoWaitToShow.size() <= 0 || !var1.equals(((InfoItem)this.b.infoWaitToShow.lastElement()).a)) {
         if (this.b.infoWaitToShow.size() > 10) {
            for(int var3 = 0; var3 < 5; ++var3) {
               this.b.infoWaitToShow.removeElementAt(0);
            }
         }

         this.b.addInfo(var1, var2, (Char)null, false);
         if (this.b.infoWaitToShow.size() == 1) {
            this.cmy = 0;
            this.cmx = Char.myCharz().cx - GameScr.cmx + (Char.myCharz().cdir == 1 ? -20 : 20);
         }

         this.isDone = false;
      }

   }
}
