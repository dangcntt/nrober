package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;

public final class Menu {
   public boolean showMenu;
   public MyVector menuItems;
   public int menuSelectedItem;
   public int c;
   public int d;
   private int g;
   private int h;
   private static int[] i;
   private static int j;
   private static int k;
   private static int l;
   private static int m;
   private Command n;
   private Command o;
   private Command p;
   private static Image q = mSystem.load("/mainImage/myTexture2dbtMenu1.png");
   private static Image r = mSystem.load("/mainImage/myTexture2dbtMenu2.png");
   private boolean s;
   public int e;
   private int t;
   private int u;
   private int v;
   private int[] w;
   private boolean x;
   private boolean y;
   private int z;
   private int A;
   private boolean touch;
   private boolean close;
   private int D;
   private int E;
   private boolean isClose;
   private boolean[] isNotClose;

   public Menu() {
      this.n = new Command(mResources.bv, 0);
      this.o = new Command(mResources.CLOSE, 0, GameCanvas.w - 71, GameCanvas.h - mScreen.ce + 1);
      this.p = null;
      this.w = new int[3];
   }

   public void startAt(MyVector var1, int var2) {
      this.startAt(var1);
      this.s = true;
   }

   public void a(MyVector var1, int var2, int var3) {
      this.startAt(var1);
      this.c = var2;

      for(this.d = var3; this.d + this.h > GameCanvas.h; this.d -= 2) {
      }

   }

   public void startAt(MyVector var1) {
      if (!this.showMenu) {
         this.isClose = false;
         this.touch = false;
         this.close = false;
         this.e = 0;
         if (var1.size() == 1) {
            this.menuSelectedItem = 0;
            Command var2;
            if ((var2 = (Command)var1.elementAt(0)) != null && var2.caption.equals(mResources.cD)) {
               var2.performAction();
               this.showMenu = false;
               InfoDlg.a();
               return;
            }
         }

         SoundMn.gI();
         this.isNotClose = new boolean[var1.size()];

         int var4;
         for(var4 = 0; var4 < this.isNotClose.length; ++var4) {
            this.isNotClose[var4] = false;
         }

         this.s = false;
         ChatPopup.currChatPopup = null;
         Effect2.vEffect2.removeAllElements();
         Effect2.vEffect2Out.removeAllElements();
         InfoDlg.hide();
         if (var1.size() != 0) {
            this.menuItems = var1;
            this.g = 60;
            this.h = 60;

            for(var4 = 0; var4 < var1.size(); ++var4) {
               Command var3;
               (var3 = (Command)var1.elementAt(var4)).isPlaySoundButton = false;
               mFont.tahoma_7_yellow.getWidth(var3.caption);
               var3.c = mFont.tahoma_7_yellow.splitFontArray(var3.caption, this.g - 10);
            }

            i = new int[var1.size()];
            this.c = (GameCanvas.w - var1.size() * this.g) / 2;
            if (this.c <= 0) {
               this.c = 1;
            }

            this.d = GameCanvas.h - this.h - (Paint.a + 1) - 1;
            if (GameCanvas.isTouch) {
               this.d -= 3;
            }

            this.d += 27;

            for(var4 = 0; var4 < i.length; ++var4) {
               i[var4] = GameCanvas.h;
            }

            this.showMenu = true;
            this.menuSelectedItem = 0;
            if ((l = this.menuItems.size() * this.g - GameCanvas.w) < 0) {
               l = 0;
            }

            j = 0;
            k = 0;
            m = 50;
            this.t = var1.size() * this.g - 1;
            if (this.t > GameCanvas.w - 2) {
               this.t = GameCanvas.w - 2;
            }

            if (GameCanvas.isTouch) {
               this.menuSelectedItem = -1;
            }
         }
      }

   }

   public final void doCloseMenu() {
      this.isClose = false;
      this.showMenu = false;
      InfoDlg.hide();
      if (this.close) {
         GameCanvas.panel.CP = null;
         Char.chatPopup = null;
         if (GameCanvas.panel2 != null && GameCanvas.panel2.CP != null) {
            GameCanvas.panel2.CP = null;
         }
      } else if (this.touch) {
         GameCanvas.panel.CP = null;
         if (GameCanvas.panel2 != null && GameCanvas.panel2.CP != null) {
            GameCanvas.panel2.CP = null;
         }

         Command var3;
         if (this.menuSelectedItem >= 0 && (var3 = (Command)this.menuItems.elementAt(this.menuSelectedItem)) != null) {
            SoundMn.gI();
            var3.performAction();
         }
      }

   }

   public final void performSelect() {
      Command command;
      if (GameCanvas.menu.menuSelectedItem >= 0 && (command = (Command)GameCanvas.menu.menuItems.elementAt(GameCanvas.menu.menuSelectedItem)) != null) {
         command.performAction();
      }

   }

   private boolean c() {
      return !this.isClose && i[i.length - 1] > this.d || this.isClose && i[i.length - 1] < GameCanvas.h;
   }

   public void a() {
      if ((!GameScr.gI().bc || !GameScr.gI().aZ) && this.showMenu && !this.c()) {
         boolean var1 = false;
         if (!GameCanvas.keyPressed[2] && !GameCanvas.keyPressed[4]) {
            if (!GameCanvas.keyPressed[8] && !GameCanvas.keyPressed[6]) {
               if (GameCanvas.keyPressed[5]) {
                  this.z = 2;
               } else if (GameCanvas.keyPressed[12] && !GameScr.gI().u()) {
                  if (this.c()) {
                     return;
                  }

                  if (this.n.e <= 0) {
                     this.z = 2;
                  }

                  SoundMn.gI();
               } else if (!GameScr.gI().u() && !this.s && (GameCanvas.keyPressed[13] || mScreen.a(this.o))) {
                  if (this.c()) {
                     return;
                  }

                  if (!this.close) {
                     this.close = true;
                  }

                  this.isClose = true;
                  SoundMn.gI();
               }
            } else {
               var1 = true;
               ++this.menuSelectedItem;
               if (this.menuSelectedItem > this.menuItems.size() - 1) {
                  this.menuSelectedItem = 0;
               }
            }
         } else {
            var1 = true;
            --this.menuSelectedItem;
            if (this.menuSelectedItem < 0) {
               this.menuSelectedItem = this.menuItems.size() - 1;
            }
         }

         if (var1) {
            if ((j = this.menuSelectedItem * this.g + this.g - GameCanvas.w / 2) > l) {
               j = l;
            }

            if (j < 0) {
               j = 0;
            }

            if (this.menuSelectedItem == this.menuItems.size() - 1 || this.menuSelectedItem == 0) {
               k = j;
            }
         }

         var1 = true;
         if (GameCanvas.panel.CP != null && GameCanvas.panel.CP.t) {
            if (!GameCanvas.isPointerHoldIn(GameCanvas.panel.CP.e, 0, GameCanvas.panel.CP.a + 2, GameCanvas.panel.CP.g)) {
               var1 = true;
            } else {
               var1 = false;
               GameCanvas.panel.CP.b();
            }
         }

         if (!this.s && GameCanvas.isPointerJustRelease && !GameCanvas.b(this.c, this.d, this.t, this.h) && !this.x && !GameScr.gI().u() && var1) {
            if (!this.c()) {
               this.u = this.v = 0;
               this.x = false;
               GameCanvas.clearAllPointerEvent();
               this.isClose = true;
               this.close = true;
               SoundMn.gI();
            }
         } else {
            int var2;
            int var4;
            if (GameCanvas.isPointerDown) {
               if (!this.x && GameCanvas.b(this.c, this.d, this.t, this.h)) {
                  for(var4 = 0; var4 < this.w.length; ++var4) {
                     this.w[0] = GameCanvas.o;
                  }

                  this.v = GameCanvas.o;
                  this.x = true;
                  this.y = this.A != 0;
                  this.A = 0;
               } else if (this.x) {
                  ++this.u;
                  if (this.u > 5 && this.v == GameCanvas.o && !this.y) {
                     this.v = -1000;
                     this.menuSelectedItem = (j + GameCanvas.o - this.c) / this.g;
                  }

                  if ((var4 = GameCanvas.o - this.w[0]) != 0 && this.menuSelectedItem != -1) {
                     this.menuSelectedItem = -1;
                  }

                  for(var2 = this.w.length - 1; var2 > 0; --var2) {
                     this.w[var2] = this.w[var2 - 1];
                  }

                  this.w[0] = GameCanvas.o;
                  if ((j -= var4) < 0) {
                     j = 0;
                  }

                  if (j > l) {
                     j = l;
                  }

                  if (k < 0 || k > l) {
                     var4 /= 2;
                  }

                  k -= var4;
               }
            }

            if (GameCanvas.isPointerJustRelease && this.x) {
               var4 = GameCanvas.o - this.w[0];
               GameCanvas.isPointerJustRelease = false;
               if (Res.g(var4) < 20 && Res.g(GameCanvas.o - this.v) < 20 && !this.y) {
                  this.A = 0;
                  j = k;
                  this.v = -1000;
                  this.menuSelectedItem = (j + GameCanvas.o - this.c) / this.g;
                  this.u = 0;
                  this.z = 10;
               } else if (this.menuSelectedItem != -1 && this.u > 5) {
                  this.u = 0;
                  this.z = 1;
               } else if (this.menuSelectedItem == -1 && !this.y) {
                  if (k < 0) {
                     j = 0;
                  } else if (k > l) {
                     j = l;
                  } else {
                     byte var3;
                     if ((var2 = GameCanvas.o - this.w[0] + (this.w[0] - this.w[1]) + (this.w[1] - this.w[2])) > 10) {
                        var3 = 10;
                     } else if (var2 < -10) {
                        var3 = -10;
                     } else {
                        var3 = 0;
                     }

                     this.A = -var3 * 100;
                  }
               }

               this.x = false;
               this.u = 0;
               GameCanvas.isPointerJustRelease = false;
            }

            GameCanvas.clearKeyPressed();
            GameCanvas.clearKeyHold();
         }
      }

   }

   public void a(mGraphics var1) {
      if (!GameScr.gI().bc || !GameScr.gI().aZ) {
         var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
         var1.translate(-k, 0);

         for(int var2 = 0; var2 < this.menuItems.size(); ++var2) {
            if (var2 == this.menuSelectedItem) {
               var1.drawImage(r, this.c + var2 * this.g + 1, i[var2] + 1, 0);
            } else {
               var1.drawImage(q, this.c + var2 * this.g + 1, i[var2] + 1, 0);
            }

            Command var3;
            String[] var4;
            if ((var4 = (var3 = (Command)this.menuItems.elementAt(var2)).c) == null) {
               var4 = new String[]{((Command)this.menuItems.elementAt(var2)).caption};
            }

            int var5 = i[var2] + (this.h - var4.length * 14) / 2 + 1;

            for(int var6 = 0; var6 < var4.length; ++var6) {
               if (var2 == this.menuSelectedItem) {
                  mFont.tahoma_7b_green2.drawString(var1, var4[var6], this.c + var2 * this.g + this.g / 2, var5 + var6 * 14, 2);
               } else if (var3.a) {
                  mFont.tahoma_7b_red.drawString(var1, var4[var6], this.c + var2 * this.g + this.g / 2, var5 + var6 * 14, 2);
               } else {
                  mFont.tahoma_7b_dark.drawString(var1, var4[var6], this.c + var2 * this.g + this.g / 2, var5 + var6 * 14, 2);
               }
            }
         }

         var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
      }

   }

   public void b() {
      if (this.A != 0 && !this.x) {
         if ((j += this.A / 100) < 0) {
            j = 0;
         } else if (j > l) {
            j = l;
         } else {
            k = j;
         }

         this.A = this.A * 9 / 10;
         if (this.A < 100 && this.A > -100) {
            this.A = 0;
         }
      }

      if (k != j && !this.x) {
         this.D = j - k << 2;
         this.E += this.D;
         k += this.E >> 4;
         this.E &= 15;
      }

      int[] var10000;
      int var1;
      int var2;
      Command var3;
      if (!this.isClose) {
         ++this.e;

         for(var1 = 0; var1 < i.length; ++var1) {
            if (i[var1] > this.d) {
               if ((var2 = i[var1] - this.d >> 1) <= 0) {
                  var2 = 1;
               }

               if (this.e > var1) {
                  var10000 = i;
                  var10000[var1] -= var2;
               }
            }
         }

         if (i[i.length - 1] <= this.d) {
            this.e = 0;
         }
      } else {
         ++this.e;

         for(var1 = 0; var1 < i.length; ++var1) {
            if (i[var1] < GameCanvas.h) {
               if ((var2 = (GameCanvas.h - i[var1] >> 1) + 2) <= 0) {
                  var2 = 1;
               }

               if (this.e > var1) {
                  var10000 = i;
                  var10000[var1] += var2;
               }
            }
         }

         if (i[i.length - 1] >= GameCanvas.h) {
            this.e = 0;
            this.isClose = false;
            this.showMenu = false;
            InfoDlg.hide();
            if (this.close) {
               GameCanvas.panel.CP = null;
               Char.chatPopup = null;
               if (GameCanvas.panel2 != null && GameCanvas.panel2.CP != null) {
                  GameCanvas.panel2.CP = null;
               }
            } else if (this.touch) {
               GameCanvas.panel.CP = null;
               if (GameCanvas.panel2 != null && GameCanvas.panel2.CP != null) {
                  GameCanvas.panel2.CP = null;
               }

               if (this.menuSelectedItem >= 0 && (var3 = (Command)this.menuItems.elementAt(this.menuSelectedItem)) != null) {
                  SoundMn.gI();
                  var3.performAction();
               }
            }
         }
      }

      if (m != 0 && (m >>= 1) < 0) {
         m = 0;
      }

      if (!this.c() && this.z > 0) {
         --this.z;
         if (this.z == 0) {
            if (this.menuSelectedItem >= 0 && !this.isNotClose[this.menuSelectedItem]) {
               this.isClose = true;
               this.touch = true;
               GameCanvas.panel.CP = null;
               return;
            }

            InfoDlg.hide();
            if (this.menuSelectedItem >= 0 && (var3 = (Command)this.menuItems.elementAt(this.menuSelectedItem)) != null) {
               var3.performAction();
            }
         }
      }

   }
}
