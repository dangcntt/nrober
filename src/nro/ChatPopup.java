package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;
import main.GameMidlet;

public final class ChatPopup extends Effect2 implements IActionListener {
   public int a = 100;
   public int b;
   public int c;
   public String[] d;
   public int e;
   public int f;
   public int g;
   public int h;
   public Npc i;
   private static long B;
   private static long C;
   private int D;
   private String[] E;
   public Command j;
   public Command k;
   public Command l;
   public static ChatPopup currChatPopup;
   public static ChatPopup serverChatPopUp;
   private static String F;
   private static Npc G;
   public byte o = 0;
   public byte p = 0;
   public static Scroll scr;
   private static boolean H;
   private int I;
   private static int J;
   private int K;
   public static int r = 7;
   private int L = 0;
   private int M = 0;
   private int N = 0;
   private Image O;
   public int s;
   public boolean t = false;
   public static int u;
   private int P = 0;
   private int Q = 0;

   public static void a(String var0, Npc var1) {
      F = var0;
      G = var1;
      if (currChatPopup == null) {
         b(F, 100000, G);
         F = null;
         G = null;
      }

   }

   public static void a(String var0, int var1, Npc var2) {
      GameScr.info1.addInfo(var0, 0);
   }

   public static void b(String var0, int var1, Npc var2) {
      GameScr.info1.addInfo(var0, 0);
   }

   public static ChatPopup c(String var0, int var1, Npc var2) {
      Res.outz("ADD POP");
      Res.outz(Char.myCharz().npcFocus != null ? "!null" : "null");
      J = 10;
      ChatPopup var3;
      (var3 = new ChatPopup()).a = GameCanvas.w - 30 - (GameCanvas.menu.showMenu ? GameCanvas.menu.c : 0);
      if (var3.a > 320) {
         var3.a = 320;
      }

      if (var0.length() < 10) {
         var3.a = 64;
      }

      if (GameCanvas.w == 128) {
         var3.a = 128;
      }

      var3.d = mFont.tahoma_7_red.splitFontArray(var0, var3.a - 10);
      var3.b = var1;
      var3.i = var2;
      Char.chatPopup = var3;
      var3.g = 15 - var3.c + var3.d.length * 12 + 10;
      if (var3.g > GameCanvas.h - 80) {
         var3.g = GameCanvas.h - 80;
      }

      Effect2.vEffect2.addElement(var3);
      H = false;
      if (var2 != null && var2.charID == 5) {
         H = true;
         GameScr.info1.addInfo("", 1);
      }

      B = C = mSystem.currentTimeMillis();
      return var3;
   }

   public static ChatPopup a(String var0, int var1, Npc var2, int var3) {
      Res.outz("ADD POP");
      Res.outz(Char.myCharz().npcFocus != null ? "!null" : "null");
      J = 10;
      ChatPopup var4;
      (var4 = new ChatPopup()).a = GameCanvas.w - 30 - (GameCanvas.menu.showMenu ? GameCanvas.menu.c : 0);
      if (var4.a > 320) {
         var4.a = 320;
      }

      if (var0.length() < 10) {
         var4.a = 64;
      }

      if (GameCanvas.w == 128) {
         var4.a = 128;
      }

      var4.d = mFont.tahoma_7_red.splitFontArray(var0, var4.a - 10);
      var4.b = 100000;
      var4.i = var2;
      var4.I = 5820;
      Char.chatPopup = var4;
      var4.g = 15 - var4.c + var4.d.length * 12 + 10;
      if (var4.g > GameCanvas.h - 80) {
         var4.g = GameCanvas.h - 80;
      }

      Effect2.vEffect2.addElement(var4);
      H = false;
      if (var2 != null && var2.charID == 5) {
         H = true;
         GameScr.info1.addInfo("", 1);
      }

      var4.g += 15;
      B = C = mSystem.currentTimeMillis();
      return var4;
   }

   public void update() {
      if (scr != null) {
         GameScr.info1.isUpdate = false;
         scr.b();
      } else {
         GameScr.info1.isUpdate = true;
      }

      if (GameCanvas.menu.showMenu) {
         this.s = 0;
         this.e = GameCanvas.w / 2 - this.a / 2 - 1;
         this.f = GameCanvas.menu.d - this.g;
      } else {
         this.s = 0;
         if (GameScr.gI().right == null && GameScr.gI().left == null && GameScr.gI().center == null && this.j == null && this.k == null) {
            this.e = GameCanvas.w / 2 - this.a / 2 - 1;
            this.f = GameCanvas.h - 5 - this.g;
         } else {
            this.s = 5;
            this.e = GameCanvas.w / 2 - this.a / 2 - 1;
            this.f = GameCanvas.h - 20 - this.g;
         }
      }

      if (this.b > 0) {
         --this.b;
      }

      if (J > 0) {
         --J;
      } else {
         GameScr.info1.b.e = 0;

         for(int var1 = 0; var1 < GameScr.info1.b.infoWaitToShow.size(); ++var1) {
            if (((InfoItem)GameScr.info1.b.infoWaitToShow.elementAt(var1)).b != 70) {
               ((InfoItem)GameScr.info1.b.infoWaitToShow.elementAt(var1)).b = 10;
            }
         }
      }

      if (this.c > 1) {
         --this.c;
      }

      if (this.i != null && Char.chatPopup != null && Char.chatPopup != this || this.i != null && Char.chatPopup == null || this.b <= 0) {
         Effect2.vEffect2Out.removeElement(this);
         Effect2.vEffect2.removeElement(this);
      }

   }

   public void paint(mGraphics var1) {
      if (!GameScr.gI().bc || !GameScr.gI().aZ) {
         GameCanvas.a(var1);
         int var2 = this.e;
         int var3 = this.f;
         int var4 = this.a + 2;
         int var5 = this.g;
         if (var2 > 0 && var3 > 0 || GameCanvas.panel.isShow) {
            PopUp.paintPopUp(var1, var2, var3, var4, var5, 16777215, false);
            byte var6;
            if (this.i != null) {
               if (GameCanvas.gameTick % 10 > 2) {
                  var6 = 0;
               } else {
                  var6 = 1;
               }

               SmallImage.drawSmallImage(var1, this.i.avatar, this.e + 14, this.f + var6, 0, StaticObj.BOTTOM_LEFT);
            }

            if (this.I != 0) {
               if (GameCanvas.gameTick % 10 > 2) {
                  var6 = 0;
               } else {
                  var6 = 1;
               }

               SmallImage.drawSmallImage(var1, this.I, this.e + var4 / 2, this.f + this.g - 15 + var6, 0, StaticObj.f);
            }

            if (scr != null) {
               var1.setClip(var2, var3, var4, var5 - 16);
               var1.translate(0, -scr.d);
            }

            int var14 = 0;
            int var7 = 0;
            if (this.t) {
               var14 = var1.getTranslateX();
               var7 = var1.getTranslateY();
               var1.setClip(var2, var3 + 1, var4, var5 - 17);
               var1.translate(0, -u);
            }

            int var8 = -1;

            int var9;
            for(var9 = 0; var9 < this.d.length; ++var9) {
               if (this.d[var9].startsWith("--")) {
                  var1.setColor(0);
                  var1.fillRect(var2 + 10, this.f + this.c + var9 * 12 + 6, var4 - 20, 1);
               } else {
                  mFont var10 = mFont.tahoma_7;
                  int var11 = 2;
                  String var12 = this.d[var9];
                  int var16;
                  String[] var15;
                  if (this.d[var9].startsWith("|")) {
                     if ((var15 = Res.a(this.d[var9], "|", 0)).length == 3) {
                        var12 = var15[2];
                     }

                     if (var15.length == 4) {
                        var12 = var15[3];
                        var11 = Integer.parseInt(var15[2]);
                     }

                     var8 = var16 = Integer.parseInt(var15[1]);
                  } else {
                     var16 = var8;
                  }

                  switch (var16) {
                     case -1:
                        var10 = mFont.tahoma_7;
                        break;
                     case 0:
                        var10 = mFont.tahoma_7b_dark;
                        break;
                     case 1:
                        var10 = mFont.tahoma_7b_green;
                        break;
                     case 2:
                        var10 = mFont.tahoma_7b_blue;
                        break;
                     case 3:
                        var10 = mFont.tahoma_7_red;
                        break;
                     case 4:
                        var10 = mFont.tahoma_7_green;
                        break;
                     case 5:
                        var10 = mFont.tahoma_7_blue;
                     case 6:
                     default:
                        break;
                     case 7:
                        var10 = mFont.tahoma_7b_red;
                        break;
                     case 8:
                        var10 = mFont.tahoma_7b_yellow;
                        break;
                     case 9:
                        var10 = mFont.tahoma_7b_yellow;
                  }

                  if (this.d[var9].startsWith("<")) {
                     var15 = Res.a(Res.a(this.d[var9], "<", 0)[1], ">", 1);
                     if (this.K == 0) {
                        this.K = Integer.parseInt(var15[1]);
                     } else if ((B = mSystem.currentTimeMillis()) - C >= 1000L) {
                        C = B;
                        --this.K;
                     }

                     var12 = this.K + " " + var15[2];
                     var10.drawString(var1, var12, this.e + this.a / 2, this.f + this.c + var9 * 12 - this.s + 12, var11);
                  } else {
                     if (var11 == 2) {
                        var10.drawString(var1, var12, this.e + this.a / 2, this.f + this.c + var9 * 12 - this.s + 12, var11);
                     }

                     if (var11 == 1) {
                        var10.drawString(var1, var12, this.e + this.a - 5, this.f + this.c + var9 * 12 - this.s + 12, var11);
                     }
                  }
               }
            }

            if (this.t) {
               GameCanvas.a(var1);
               var1.translate(var14, var7);
            }

            if (this.p > 4) {
               this.M = (this.p + 1) / 2;
               this.L = this.p - this.M;

               for(var9 = 0; var9 < this.M; ++var9) {
                  var1.drawImage(Panel.imgMaxStar, var2 + var4 / 2 - this.M * 20 / 2 + var9 * 20 + mGraphics.getImageWidth(Panel.imgMaxStar), var3 + var5 - 17, 3);
               }

               for(var9 = 0; var9 < this.L; ++var9) {
                  var1.drawImage(Panel.imgMaxStar, var2 + var4 / 2 - this.L * 20 / 2 + var9 * 20 + mGraphics.getImageWidth(Panel.imgMaxStar), var3 + var5 - 8, 3);
               }

               if (this.o > 0) {
                  this.O = Panel.imgStar;
                  if (this.o < this.M) {
                     for(var9 = 0; var9 < this.o; ++var9) {
                        var1.drawImage(this.O, var2 + var4 / 2 - this.M * 20 / 2 + var9 * 20 + mGraphics.getImageWidth(this.O), var3 + var5 - 17, 3);
                     }
                  } else {
                     this.N = this.o - this.M;

                     for(var9 = 0; var9 < this.M; ++var9) {
                        var1.drawImage(this.O, var2 + var4 / 2 - this.M * 20 / 2 + var9 * 20 + mGraphics.getImageWidth(this.O), var3 + var5 - 17, 3);
                     }

                     for(var9 = 0; var9 < this.N; ++var9) {
                        if (var9 + this.M >= r) {
                           this.O = Panel.imgStar8;
                        }

                        var1.drawImage(this.O, var2 + var4 / 2 - this.L * 20 / 2 + var9 * 20 + mGraphics.getImageWidth(this.O), var3 + var5 - 8, 3);
                     }
                  }
               }
            } else {
               for(var9 = 0; var9 < this.p; ++var9) {
                  var1.drawImage(Panel.imgMaxStar, var2 + var4 / 2 - this.p * 20 / 2 + var9 * 20 + mGraphics.getImageWidth(Panel.imgMaxStar), var3 + var5 - 13, 3);
               }

               if (this.o > 0) {
                  for(var9 = 0; var9 < this.o; ++var9) {
                     var1.drawImage(Panel.imgStar, var2 + var4 / 2 - this.p * 20 / 2 + var9 * 20 + mGraphics.getImageWidth(Panel.imgStar), var3 + var5 - 13, 3);
                  }
               }
            }

            var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
            var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
            if (this.j != null) {
               Paint.paintCmdBar(var1, (Command)null, this.j, (Command)null);
            }

            if (this.k != null) {
               Paint.paintCmdBar(var1, this.k, (Command)null, this.l);
            }
         }
      }

   }

   public void a(mGraphics var1, int var2) {
      int var3 = this.e;
      int var4 = this.f;
      int var5 = this.a;
      int var6 = var1.getTranslateX();
      int var7 = var1.getTranslateY();
      var1.translate(0, -var2);
      if (var3 > 0 && var4 > 0 || GameCanvas.panel.isShow) {
         var2 = -1;

         for(var4 = 0; var4 < this.d.length; ++var4) {
            if (this.d[var4].startsWith("--")) {
               var1.setColor(16777215);
               var1.fillRect(var3 + 10, this.f + this.c + var4 * 12 - 6, var5 - 20, 1);
            } else {
               mFont var8 = mFont.tahoma_7_white;
               int var9 = 2;
               String var10 = this.d[var4];
               int var13;
               String[] var12;
               if (this.d[var4].startsWith("|")) {
                  if ((var12 = Res.a(this.d[var4], "|", 0)).length == 3) {
                     var10 = var12[2];
                  }

                  if (var12.length == 4) {
                     var10 = var12[3];
                     var9 = Integer.parseInt(var12[2]);
                  }

                  var2 = var13 = Integer.parseInt(var12[1]);
               } else {
                  var13 = var2;
               }

               switch (var13) {
                  case -1:
                     var8 = mFont.tahoma_7_white;
                     break;
                  case 0:
                     var8 = mFont.tahoma_7b_white;
                     break;
                  case 1:
                     var8 = mFont.tahoma_7b_green;
                     break;
                  case 2:
                     var8 = mFont.tahoma_7b_red;
               }

               if (this.d[var4].startsWith("<")) {
                  var12 = Res.a(Res.a(this.d[var4], "<", 0)[1], ">", 1);
                  if (this.K == 0) {
                     this.K = Integer.parseInt(var12[1]);
                  } else if ((B = mSystem.currentTimeMillis()) - C >= 1000L) {
                     C = B;
                     --this.K;
                  }

                  var10 = this.K + " " + var12[2];
                  var8.drawString(var1, var10, this.e + this.a / 2, this.f + this.c + var4 * 12 - this.s, var9);
               } else {
                  if (var9 == 2) {
                     var8.drawString(var1, var10, this.e + this.a / 2, this.f + this.c + var4 * 12 - this.s, var9);
                  }

                  if (var9 == 1) {
                     var8.drawString(var1, var10, this.e + this.a - 5, this.f + this.c + var4 * 12 - this.s, var9);
                  }
               }
            }
         }

         GameCanvas.a(var1);
         var1.translate(var6, var7);
      }

   }

   private void a(int var1) {
      if ((u += var1 * 12) < 0) {
         u = 0;
      }

      if (u > this.h) {
         u = this.h;
      }

   }

   public void b() {
      if (this.t) {
         if (GameCanvas.keyPressed[8]) {
            GameCanvas.keyPressed[8] = false;
            this.a(1);
         }

         if (GameCanvas.keyPressed[2]) {
            GameCanvas.keyPressed[2] = false;
            this.a(-1);
         }

         if (GameCanvas.isPointerHoldIn(this.e, 0, this.a + 2, this.g)) {
            if (GameCanvas.n) {
               if (this.Q == 0) {
                  this.Q = GameCanvas.p;
               }

               this.P = this.Q - GameCanvas.p;
               if (this.P != 0) {
                  u += this.P;
                  this.Q = GameCanvas.p;
               }

               if (u < 0) {
                  u = 0;
               }

               if (u > this.h) {
                  u = this.h;
               }
            } else {
               this.Q = 0;
               this.Q = 0;
            }
         }
      }

      if (scr != null) {
         if (GameCanvas.isTouch) {
            scr.a();
         }

         Scroll var10000;
         if (GameCanvas.keyHold[2]) {
            var10000 = scr;
            var10000.b -= 12;
            if (scr.b < 0) {
               scr.b = 0;
            }
         }

         if (GameCanvas.keyHold[8]) {
            GameCanvas.keyPressed[8] = false;
            var10000 = scr;
            var10000.b += 12;
            if (scr.b > scr.l) {
               scr.b = scr.l;
            }
         }
      }

      if (GameCanvas.keyPressed[5] || mScreen.a(GameCanvas.currentScreen.center)) {
         GameCanvas.keyPressed[5] = false;
         mScreen.keyTouch = -1;
         if (this.j != null) {
            this.j.performAction();
         } else if (this.k != null) {
            this.k.performAction();
         } else if (this.l != null) {
            this.l.performAction();
         }
      }

      if (scr == null || !scr.m) {
         if (this.k != null && (GameCanvas.keyPressed[12] || GameCanvas.keyPressed[5] || mScreen.a(this.k))) {
            GameCanvas.keyPressed[12] = false;
            GameCanvas.keyPressed[5] = false;
            GameCanvas.isPointerClick = false;
            GameCanvas.isPointerJustRelease = false;
            this.k.performAction();
            mScreen.keyTouch = -1;
         }

         if (this.l != null && (GameCanvas.keyPressed[13] || mScreen.a(this.l))) {
            GameCanvas.keyPressed[13] = false;
            GameCanvas.isPointerClick = false;
            GameCanvas.isPointerJustRelease = false;
            this.l.performAction();
            mScreen.keyTouch = -1;
         }
      }

   }

   public void perform(int var1, Object var2) {
      if (var1 == 1000) {
         try {
            GameMidlet.instance.platformRequest((String)var2);
         } catch (Exception var5) {
            var5.printStackTrace();
         }

         GameMidlet.instance.notifyDestroyed();
         GameCanvas.endDlg();
      }

      if (var1 == 1001) {
         scr = null;
         Char.chatPopup = null;
         serverChatPopUp = null;
         GameScr.info1.isUpdate = true;
         Char.isLockKey = false;
         if (H) {
            GameScr.info1.b.e = 0;
            GameScr.info1.b.info.b = 10;
         }
      }

      if (var1 == 8000) {
         if (J > 0) {
            return;
         }

         int var5 = currChatPopup.D;
         ++var5;
         if (var5 >= currChatPopup.E.length) {
            Char.chatPopup = null;
            currChatPopup = null;
            GameScr.info1.isUpdate = true;
            Char.isLockKey = false;
            if (F != null) {
               b(F, 100000, G);
               F = null;
               G = null;
               return;
            }

            if (H) {
               GameScr.info1.b.e = 0;

               for(var1 = 0; var1 < GameScr.info1.b.infoWaitToShow.size(); ++var1) {
                  if (((InfoItem)GameScr.info1.b.infoWaitToShow.elementAt(var1)).b == 10000000) {
                     ((InfoItem)GameScr.info1.b.infoWaitToShow.elementAt(var1)).b = 10;
                  }
               }
            }

            return;
         }

         ChatPopup var4;
         (var4 = c(currChatPopup.E[var5], currChatPopup.b, currChatPopup.i)).D = var5;
         var4.E = currChatPopup.E;
         var4.j = currChatPopup.j;
         currChatPopup = var4;
      }

   }
}
