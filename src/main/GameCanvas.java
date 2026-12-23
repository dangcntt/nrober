package main;

import java.util.Random;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.Image;
import mod.Auto.Modules.AutoLogin;
import mod.Auto.Modules.GraphicsReducer;
import mod.Core.ModManager;
import nro.BackgroudEffect;
import nro.Char;
import nro.ChatPopup;
import nro.ChatTextField;
import nro.ChooseCharScr;
import nro.ClanMessage;
import nro.Command;
import nro.Controller;
import nro.CrackBallScr;
import nro.CreateCharScr;
import nro.Dialog;
import nro.EffecMn;
import nro.Effect;
import nro.Effect2;
import nro.FireWorkEff;
import nro.GameScr;
import nro.Hint;
import nro.IActionListener;
import nro.InfoDlg;
import nro.InputDlg;
import nro.Item;
import nro.ItemMap;
import nro.LoginScr;
import nro.Menu;
import nro.MsgDlg;
import nro.MyHashTable;
import nro.MyVector;
import nro.Paint;
import nro.Panel;
import nro.PopUp;
import nro.Position;
import nro.RegisterScreen;
import nro.Res;
import nro.Rms;
import nro.ServerListScreen;
import nro.ServerScr;
import nro.Service;
import nro.Session_ME;
import nro.SmallImage;
import nro.SoundMn;
import nro.SplashScr;
import nro.StaticObj;
import nro.TCanvas;
import nro.TileMap;
import nro.Waypoint;
import nro.mFont;
import nro.mGraphics;
import nro.mResources;
import nro.mScreen;
import nro.mSystem;

public final class GameCanvas extends TCanvas implements IActionListener {
   public static boolean lowGraphic = false;
   public static long timeNow = 0L;
   public static boolean c = true;
   public static boolean isLoading;
   public static boolean isTouch = false;
   public static boolean f;
   public static boolean g;
   public static GameCanvas instance;
   public static boolean[] keyPressed = new boolean[14];
   private static boolean[] keyReleased = new boolean[14];
   public static boolean[] keyHold = new boolean[14];
   public static boolean isPointerDown;
   public static boolean isPointerClick;
   public static boolean isPointerJustRelease;
   public static boolean n;
   public static int o;
   public static int p;
   public static int q;
   public static int r;
   public static int s;
   public static int t;
   public static Position[] arrPos = new Position[4];
   public static int gameTick;
   public static int taskTick;
   private static int ao;
   public static boolean x;
   public static boolean y;
   private static long ap;
   private static long aq;
   public static int w;
   public static int h;
   public static int hw;
   public static int hh;
   public static mScreen currentScreen;
   public static Menu menu;
   public static Panel panel;
   public static Panel panel2;
   public static ChooseCharScr H;
   public static LoginScr loginScr;
   public static RegisterScreen J;
   public static Dialog currentDialog;
   public static MsgDlg msgdlg;
   public static Paint M;
   public static Image[] N;
   public static int O;
   private static int ar;
   public static int[] P;
   public static int[] Q;
   private mGraphics as = new mGraphics();
   public static Image[] R;
   public static Image[] S;
   public static MyHashTable T;
   public static MyVector U;
   private static MyVector at;
   private static MyVector au;
   public static MyVector debugSession;
   public static boolean W;
   private static int av;
   private int aw;
   private static boolean ax;
   private static Image ay;
   private static Image az;
   public static Image[] X;
   private static Image[] aA;
   public static int[] Y;
   public static int[] Z;
   private static int aB;
   private static int aC;
   private static int aD;
   private static int aE;
   private static int[] aF;
   private static int[] aG;
   private static int[] aH;
   public static boolean aa;
   private static boolean aI;
   private static int aJ;
   private static Image aK;
   public static int ab;
   public static int ac;
   private static int[] aL;
   public static int[] ad;
   private static int[] aM;
   private static int aN;
   private static int[] aO;
   private static Image aP;
   private static Image aQ;
   private static boolean aR;
   private static long aS;
   public static int keyAsciiPress;
   public static Image af;
   private static int aT;
   private static int aU;
   private long aV = System.currentTimeMillis() + 1000L;
   private long aW = System.currentTimeMillis() + 1000L;
   public static long ag;
   private static String aX;
   private static int aY;
   private static MyVector aZ;
   private int ba = 12;
   public static boolean ah;
   private int[] bb;
   private int[] bc;
   private int[] bd;
   private static int[] be;
   private static Image[] bf;
   private static Image bg;
   private static Image[][] bh;
   public static boolean ai;
   public static ServerListScreen serverScreen;
   public static ServerScr serverScr;
   public static boolean al;
   private boolean bi;
   private static long bj;
   private static int bk;

   public GameCanvas() {
      w = this.getNumGridCellsX();
      h = this.getNumGridCellsY();
      mScreen.ITEM_HEIGHT = mFont.t.getWidth() + 8;
      menu = new Menu();
      panel = new Panel();
      new MyVector("vCurrPopup");
      hw = w / 2;
      hh = h / 2;
      if (this.hasPointerEvents()) {
         isTouch = true;
         if (w >= 240) {
            f = true;
         }

         if (w < 320) {
            g = true;
         }
      }

      msgdlg = new MsgDlg();
      if (h <= 160) {
         Paint.a = 15;
         mScreen.ce = 17;
      }

      instance = this;
      System.gc();
      M = new Paint();
      int var1;
      if (!lowGraphic) {
         if (bh == null) {
            bh = new Image[2][5];

            for(var1 = 0; var1 < 2; ++var1) {
               for(int var3 = 0; var3 < 5; ++var3) {
                  bh[var1][var3] = mSystem.load("/e/d" + var1 + var3 + ".png");
               }
            }
         }

         this.bb = new int[2];
         this.bc = new int[2];
         this.bd = new int[2];
         this.bd[0] = this.bd[1] = -1;
      }

      n();
      bg = mSystem.load("/mainImage/myTexture2df.png");
      if ((var1 = Rms.loadRMSInt("clienttype")) != -1) {
         if (var1 > 7) {
            Rms.saveRMSInt("clienttype", mSystem.typeClient);
         } else {
            mSystem.typeClient = var1;
         }
      }

      if (mSystem.typeClient == 7 && (Rms.loadRMSString("fake") == null || Rms.loadRMSString("fake") == "")) {
         bg = mSystem.load("/mainImage/wait.png");
      }

      at = new MyVector("vDebugUpdate");
      au = new MyVector("vDeBugPait");
      debugSession = new MyVector("vDebugSesion");

      for(var1 = 0; var1 < 3; ++var1) {
         X[var1] = mSystem.load("/mainImage/myTexture2dbd" + var1 + ".png");
      }

      mGraphics.getImageWidth(X[0]);
      mGraphics.getImageHeight(X[0]);
      mGraphics.getImageWidth(X[1]);
      mGraphics.getImageHeight(X[1]);
      Panel.graphics = Rms.loadRMSInt("lowGraphic");
      lowGraphic = Rms.loadRMSInt("lowGraphic") == 1;
      GameScr.bU = Rms.loadRMSInt("serverchat") != 1;
      Char.cU = Rms.loadRMSInt("isPaintAura") == 1;
      Char.cV = Rms.loadRMSInt("isPaintAura2") == 1;

      try {
         ModManager.getInstance();
         ModManager.MainInit();
      } catch (Exception var3) {
         var3.printStackTrace();
      }

      Res.a();
      SmallImage.loadBigImage();
      PopUp.a();
      Panel.WIDTH_PANEL = 176;
      if (176 > w) {
         Panel.WIDTH_PANEL = w;
      }

      serverScreen = new ServerListScreen();
      af = mSystem.load("/mainImage/12+.png");

      for(var1 = 0; var1 < 7; ++var1) {
         R[var1] = mSystem.load("/effectdata/blue/" + var1 + ".png");
         S[var1] = mSystem.load("/effectdata/violet/" + var1 + ".png");
      }

      serverScr = new ServerScr();
      H = new ChooseCharScr();
   }

   public static GameCanvas gI() {
      return instance;
   }

   public static void connect() {
      if (!Session_ME.gI().isConnected()) {
         Session_ME.gI().connect(GameMidlet.IP, GameMidlet.PORT);
      }

   }

   public static void a(String var0, short var1) {
      if (!Session_ME.gI().isConnected()) {
         Session_ME.gI().connect(var0, var1);
      }

   }

   public static void c() {
      if (!Session_ME.gI2().isConnected()) {
         Res.outz("IP2= " + GameMidlet.IP2 + " PORT 2= " + GameMidlet.PORT2);
         Session_ME.gI2().connect(GameMidlet.IP2, GameMidlet.PORT2);
      }

   }

   public static void a(mGraphics var0) {
      var0.translate(-var0.getTranslateX(), -var0.getTranslateY());
      var0.setClip(0, 0, w, h);
   }

   public void d() {
      if (mSystem.currentTimeMillis() > this.aV) {
         this.aV += 1000L;
         aT = 0;
      }

      ++aT;
      if (U.size() > 0 && aX == null) {
         aX = (String)U.elementAt(0);
         aY = w - 60;
         av = -1;
         U.removeElementAt(0);
      }

      if (gameTick % 5 == 0) {
         timeNow = mSystem.currentTimeMillis();
      }

      if (mSystem.currentTimeMillis() > this.aW) {
         this.aW += 1000L;
         aU = 0;
      }

      ++aU;
      at.removeAllElements();
      long var1 = System.currentTimeMillis();
      if (GameScr.bO) {
         Res.b();
      }

      if (var1 - ap >= 780L && !x) {
         ap = var1;
         x = true;
      } else {
         x = false;
      }

      if (var1 - aq >= 7800L && !y) {
         aq = var1;
         y = true;
      } else {
         y = false;
      }

      if (taskTick > 0) {
         --taskTick;
      }

      if (++gameTick > 10000) {
         if (System.currentTimeMillis() - aS > 20000L && currentScreen == loginScr) {
         }

         gameTick = 0;
      }

      if (currentScreen != null) {
         if (ChatPopup.serverChatPopUp != null) {
            ChatPopup.serverChatPopUp.update();
            ChatPopup.serverChatPopUp.b();
         } else if (ChatPopup.currChatPopup != null) {
            ChatPopup.currChatPopup.update();
            ChatPopup.currChatPopup.b();
         } else if (currentDialog != null) {
            currentDialog.a();
         } else if (menu.showMenu) {
            menu.b();
            menu.a();
         } else if (panel.isShow) {
            panel.B();
            if (b(panel.X, 0, panel.W, panel.H)) {
               W = false;
            }

            if (panel2 != null && panel2.isShow) {
               panel2.B();
               if (b(panel2.X, 0, panel2.W, panel2.H)) {
                  W = true;
               }
            }

            if (panel2 != null) {
               if (W) {
                  panel2.u();
               } else {
                  panel.u();
               }
            } else {
               panel.u();
            }

            if (panel.chatTField != null && panel.chatTField.isShow) {
               panel.t();
            } else if (panel2 != null && panel2.chatTField != null && panel2.chatTField.isShow) {
               panel2.t();
            } else if ((!b(panel.X, 0, panel.W, panel.H) || panel2 == null) && panel2 != null) {
               if (panel2 != null && panel2.isShow && b(panel2.X, 0, panel2.W, panel2.H)) {
                  panel2.u();
               }
            } else {
               panel.u();
            }

            if (b(panel.X + panel.W, 0, w - (panel.W << 1), panel.H) && isPointerJustRelease && panel.ay) {
               panel.hide();
            }
         }

         if (!isLoading) {
            currentScreen.update();
            AutoLogin.gI().update();
            if (currentScreen == GameScr.gI()) {
               ModManager.getInstance().updateAll();
            }
         }

         if (!panel.isShow && ChatPopup.serverChatPopUp == null) {
            currentScreen.updateKey();
         }

         int var4;
         label354: {
            if (Char.myCharz().taskMaint != null && currentScreen == GameScr.c) {
               short var3 = Char.myCharz().taskMaint.taskId;
               int var2 = Char.myCharz().taskMaint.index;
               Hint.j = false;
               Hint.k = 0;
               Hint.c = 0;
               Hint.i = true;
               Hint.m = true;
               if (menu.showMenu && var3 > 0) {
                  Hint.i = false;
               }

               switch (var3) {
                  case 0:
                     if (ChatPopup.currChatPopup == null && Char.myCharz().statusMe != 14) {
                        if (var2 == 0 && TileMap.vGo.size() != 0) {
                           Hint.a = ((Waypoint)TileMap.vGo.elementAt(0)).minX - 100;
                           Hint.b = ((Waypoint)TileMap.vGo.elementAt(0)).minY + 40;
                           Hint.j = true;
                        }

                        if (var2 == 1) {
                           Hint.a(0);
                        }

                        if (var2 == 2) {
                           Hint.clickNpc();
                        }

                        if (var2 == 3) {
                           if (!panel.isShow) {
                              Hint.clickNpc();
                           } else if (panel.currentTabIndex == 0) {
                              if (panel.CP == null) {
                                 Hint.a = panel.xScroll + panel.wScroll / 2;
                                 Hint.b = panel.yScroll + 20;
                              } else if (menu.e != 0) {
                                 Hint.a = panel.xScroll + 25;
                                 Hint.b = panel.yScroll + 60;
                              }
                           } else if (panel.currentTabIndex == 1) {
                              Hint.a = panel.B + 10;
                              Hint.b = 65;
                           }
                        }

                        if (var2 == 4) {
                           if (panel.isShow) {
                              Hint.a = panel.cmdClose.x + 5;
                              Hint.b = panel.cmdClose.y + 5;
                           } else if (menu.showMenu) {
                              Hint.a = w / 2;
                              Hint.b = h - 20;
                           } else {
                              Hint.clickNpc();
                           }
                        }

                        if (var2 == 5) {
                           Hint.clickNpc();
                        }
                        break label354;
                     }

                     Hint.a = w / 2;
                     Hint.b = h - 15;
                     break label354;
                  case 1:
                     if (ChatPopup.currChatPopup == null && Char.myCharz().statusMe != 14) {
                        if (var2 == 0) {
                           if (TileMap.d()) {
                              Hint.a(0);
                           } else {
                              Hint.clickMob();
                           }
                        }

                        if (var2 == 1) {
                           if (!TileMap.d()) {
                              Hint.a(1);
                           } else {
                              Hint.clickNpc();
                           }
                        }
                        break label354;
                     }

                     Hint.a = w / 2;
                     Hint.b = h - 15;
                     break label354;
                  case 2:
                     if (ChatPopup.currChatPopup != null || Char.myCharz().statusMe == 14) {
                        Hint.a = w / 2;
                        Hint.b = h - 15;
                        break label354;
                     }

                     if (var2 == 0) {
                        if (!TileMap.d()) {
                           Hint.f = true;
                        }

                        if (!panel.isShow) {
                           if (!Hint.f) {
                              Hint.a = GameScr.gI().aQ.x;
                              Hint.b = GameScr.gI().aQ.y + 13;
                              Hint.k = 1;
                           } else {
                              if (GameScr.z() == TileMap.mapID) {
                                 if (!Hint.c()) {
                                    Hint.clickMob();
                                 }
                              } else {
                                 Hint.a(0);
                              }

                              if (Hint.f) {
                                 Hint.g = true;
                              }
                           }
                        } else if (!Hint.f) {
                           if (panel.currentTabIndex == 0) {
                              var4 = h > 300 ? 15 : 10;
                              Hint.a = panel.xScroll + panel.wScroll / 2;
                              Hint.b = panel.yScroll + panel.hScroll - var4;
                           } else {
                              Hint.a = panel.B + 10;
                              Hint.b = 65;
                           }
                        } else if (!Hint.g) {
                           Hint.a = panel.cmdClose.x + 5;
                           Hint.b = panel.cmdClose.y + 5;
                        } else {
                           Hint.i = false;
                        }

                        if (Char.myCharz().cMP <= 0) {
                           Hint.a = GameScr.xHP + 5;
                           Hint.b = GameScr.yHP + 13;
                           Hint.j = false;
                        }
                     }

                     if (var2 != 1) {
                        break label354;
                     }
                     break;
                  case 3:
                     if (ChatPopup.currChatPopup == null && Char.myCharz().statusMe != 14) {
                        if (var2 == 0) {
                           if (!panel.isShow) {
                              if (!Hint.h) {
                                 Hint.a = GameScr.gI().aQ.x;
                                 Hint.b = GameScr.gI().aQ.y + 13;
                                 Hint.k = 1;
                              } else {
                                 if (GameScr.z() == TileMap.mapID) {
                                    if (!Hint.c()) {
                                       Hint.clickMob();
                                    }
                                 } else {
                                    Hint.a(0);
                                 }

                                 if (Hint.f) {
                                    Hint.g = true;
                                 }
                              }
                           } else if (!Hint.h) {
                              Hint.a = panel.xScroll + 10 + 108 - 18;
                              Hint.b = 65;
                           } else if (!Hint.g) {
                              Hint.a = panel.cmdClose.x + 5;
                              Hint.b = panel.cmdClose.y + 5;
                           } else {
                              Hint.i = false;
                           }

                           if (Char.myCharz().cMP <= 0) {
                              Hint.a = GameScr.xHP + 5;
                              Hint.b = GameScr.yHP + 13;
                              Hint.j = false;
                           }
                        } else {
                           Hint.i = false;
                           Hint.m = false;
                        }
                        break label354;
                     }

                     Hint.a = w / 2;
                     Hint.b = h - 15;
                     break label354;
                  default:
                     if (Char.myCharz().taskMaint.taskId == 9 && Char.myCharz().taskMaint.index == 2) {
                        for(var4 = 0; var4 < PopUp.vPopups.size(); ++var4) {
                           PopUp var5;
                           if ((var5 = (PopUp)PopUp.vPopups.elementAt(var4)).cy <= 24) {
                              Hint.a = var5.cx + var5.sayWidth / 2;
                              Hint.b = var5.cy + 30;
                              Hint.j = true;
                              Hint.i = false;
                              Hint.m = true;
                              break label354;
                           }
                        }
                     }

                     Hint.i = false;
                     Hint.m = false;
                     break label354;
               }
            }

            Hint.i = false;
            Hint.m = false;
         }

         var4 = Hint.k == 0 ? 2 : -2;
         if (!Hint.e) {
            Hint.l = false;
            if (++Hint.d == 50) {
               Hint.d = 0;
               Hint.e = true;
            }
         } else {
            ++Hint.d;
            if (Hint.c == 0) {
               if (Hint.d == 2) {
                  Hint.a += var4 * 2;
                  Hint.b -= 4;
                  Hint.l = true;
               }

               if (Hint.d == 4) {
                  Hint.a -= var4 * 2;
                  Hint.b += 4;
                  Hint.e = false;
                  Hint.l = false;
                  Hint.d = 0;
               }

               if (Hint.d > 4) {
                  Hint.e = false;
               }
            }

            if (Hint.c == 1) {
               if (Hint.d == 2) {
                  if (isTouch) {
                     GameScr.startFlyText(mResources.cH, Hint.a, Hint.b + 10, 0, 20, 7);
                  }

                  Hint.l = true;
                  Hint.a += var4 * 2;
                  Hint.b -= 4;
               }

               if (Hint.d == 4) {
                  Hint.l = false;
                  Hint.a -= var4;
                  Hint.b += 2;
               }

               if (Hint.d == 6) {
                  Hint.l = true;
                  Hint.a += var4;
                  Hint.b -= 2;
               }

               if (Hint.d == 8) {
                  Hint.l = false;
                  Hint.a -= var4;
                  Hint.b += 2;
               }

               if (Hint.d == 10) {
                  Hint.a -= var4;
                  Hint.b += 2;
                  Hint.e = false;
                  Hint.d = 0;
               }
            }
         }

         SoundMn.gI();
      }

      System.currentTimeMillis();
      InfoDlg.b();
      if (this.bi) {
         this.bi = false;
         doResetToLoginScr(serverScreen);
      }

      if (currentScreen != null && currentScreen instanceof GameScr && (aY += av << 1) - Panel.imgNew.getWidth() <= 60) {
         av = 0;
         ++this.aw;
         if (this.aw > 150) {
            this.aw = 0;
            aX = null;
         }
      }

   }

   public static void doResetToLoginScr(mScreen var0) {
      try {
         Char.isLoadingMap = false;
         Char.ischangingMap = false;
         SoundMn.gI();
         LoginScr.isContinueToLogin = false;
         TileMap.bgType = 0;
         TileMap.lastType = 0;
         Char.clearMyChar();
         GameScr.clearGameScr();
         GameScr.resetAllvector();
         InfoDlg.hide();
         GameScr.info1.b.a();
         GameScr.info2.b.a();
         GameScr.info2.i = null;
         ChatPopup.currChatPopup = null;
         Controller.isStopReadMessage = false;
         GameScr.loadCamera(-1, -1);
         GameScr.textTime.removeAllElements();
         GameScr.cmx = 100;
         panel.currentTabIndex = 0;
         panel.selected = isTouch ? -1 : 0;
         panel.a();
         panel2 = null;
         GameScr.bs = true;
         ClanMessage.vMessage.removeAllElements();
         GameScr.A.removeAllElements();
         GameScr.B.removeAllElements();
         GameScr.C.removeAllElements();
         TileMap.v.removeAllElements();
         BackgroudEffect.a.removeAllElements();
         EffecMn.a.removeAllElements();
         Effect.l.removeAllElements();
         menu.showMenu = false;
         panel.isShow = false;
         panel.vItemCombine.removeAllElements();
         if (panel.tabIcon != null) {
            panel.tabIcon.k = false;
         }

         Session_ME.gI().close();
         Session_ME.gI2().close();
         var0.switchToMe();
      } catch (Exception var2) {
      }

      ServerListScreen.v = true;
      ServerListScreen.k = 0;
      ServerListScreen.t = -1;
      ServerListScreen.loadScreen = true;
   }

   private static void a(mGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      var0.setColor(var1);
      if ((var1 = GameScr.cmy) > h) {
         var1 = h;
      }

      var0.fillRect(0, var3 - (var6 != 0 ? var1 >> var6 : 0), var4, var5 + (var6 != 0 ? var1 >> var6 : 0));
   }

   private static void a(mGraphics var0, int var1, int var2, int var3, int var4) {
      try {
         int var5;
         if ((var5 = var1 - 1) == N.length - 1 && (GameScr.gI().isRongThanXuatHien || GameScr.gI().bQ)) {
            var0.setColor(GameScr.gI().bd);
            var0.fillRect(0, 0, w, h);
            if (ab == 2 || ab == 4 || ab == 7) {
               d(var0);
               e(var0);
            }

            if (GameScr.gI().bQ && !lowGraphic) {
               FireWorkEff.a(var0);
            }

            return;
         }

         if (N != null && N[var5] != null) {
            if (aG[var5] != 0) {
               int[] var10000 = aG;
               var10000[var5] += aH[var5];
            }

            int var6;
            if ((var6 = GameScr.cmy) > h) {
               var6 = h;
            }

            int var7;
            if (aF[var5] != 0) {
               for(var7 = -((GameScr.cmx + aG[var5] >> aF[var5]) % P[var5]); var7 < GameScr.d; var7 += P[var5]) {
                  var0.drawImage(N[var5], var7, aL[var5] - (var2 > 0 ? var6 >> var2 : 0), 0);
               }
            } else {
               for(var7 = 0; var7 < GameScr.d; var7 += P[var5]) {
                  var0.drawImage(N[var5], var7, aL[var5] - (var2 > 0 ? var6 >> var2 : 0), 0);
               }
            }

            if (var3 != -1) {
               if (var5 == aN - 1) {
                  a(var0, var3, 0, -(var6 >> var2), GameScr.d, aL[var5], var2);
               } else {
                  a(var0, var3, 0, aL[var5 - 1] + Q[var5 - 1], GameScr.d, aL[var5] - (aL[var5 - 1] + Q[var5 - 1]), var2);
               }
            }

            if (var4 != -1) {
               if (var5 == 0) {
                  a(var0, var4, 0, aL[var5] + Q[var5], GameScr.d, GameScr.e - (aL[var5] + Q[var5]), var2);
               } else {
                  a(var0, var4, 0, aL[var5] + Q[var5], GameScr.d, aL[var5 - 1] - (aL[var5] + Q[var5]) + 80, var2);
               }
            }

            if (currentScreen == GameScr.c) {
               if (var1 == 1 && ab == 11 && TileMap.bgType == 0) {
                  var0.drawImage(az, -(GameScr.cmx >> aF[0]) + 400, aL[0] + 30 - (var6 >> 2), StaticObj.c);
               }

               if (var1 == 1 && ab == 13) {
                  var0.drawImage(N[1], -(GameScr.cmx >> aF[0]) + 200, aL[0] - (var6 >> 3) + 30, 0);
                  var0.drawRegion(N[1], 0, 0, P[1], Q[1], 2, -(GameScr.cmx >> aF[0]) + 200 + P[1], aL[0] - (var6 >> 3) + 30, 0);
               }

               if (var1 == 3 && TileMap.mapID == 1) {
                  for(var7 = 0; var7 < TileMap.pxh / mGraphics.getImageHeight(aP); ++var7) {
                     var0.drawImage(aP, -(GameScr.cmx >> aF[2]) + 300, var7 * mGraphics.getImageHeight(aP) - (var6 >> 3), 0);
                  }
               }
            }

            var7 = -(GameScr.cmx + aG[var5] >> aF[var5]);
            EffecMn.a(var0, var7, aL[var5] + Q[var5] - (var6 >> var2), var5);
            return;
         }
      } catch (Exception var8) {
         var8.printStackTrace();
      }

   }

   private static void d(mGraphics var0) {
      if (ay != null) {
         var0.drawImage(ay, aB, aC, 0);
      }

      if (aa) {
         if (gameTick % 200 == 0) {
            aI = true;
         }

         if (aI) {
            if (++aJ == 10) {
               aJ = 0;
               aI = false;
            }

            if (aJ % 2 == 0) {
               var0.setColor(16777215);
               var0.fillRect(0, 0, w, h);
            }
         }
      }

   }

   private static void e(mGraphics var0) {
      if (az != null) {
         var0.drawImage(az, aD, aE, 0);
      }

   }

   public static void b(mGraphics var0) {
      if (mSystem.typeClient == 5) {
         int var1;
         if (aK == null) {
            var1 = TileMap.bgID % 2 == 0 ? 2 : 1;
            aK = mSystem.load("/bg/bg_ios_" + var1 + ".png");
         } else {
            var0.setColor(0);
            var0.fillRect(0, 0, w, h);

            for(var1 = 0; var1 < 3; ++var1) {
               var0.drawImage(aK, aK.getWidth() * var1, h / 2, 3);
            }
         }
      }

   }

   public static void paintBackground(mGraphics var0) {
      if (GraphicsReducer.isOn()) {
         var0.setColor(5263440);
         var0.fillRect(0, 0, w, h);
      } else {
         if (!aR) {
            var0.setColor(0);
            var0.fillRect(0, 0, w, h);
         }

         if (!Char.isLoadingMap) {
            int var1 = GameScr.d;
            var0.translate(-var0.getTranslateX(), -var0.getTranslateY());

            try {
               int var2;
               if (ax && !lowGraphic) {
                  if (currentScreen == GameScr.gI()) {
                     if (TileMap.mapID == 137 || TileMap.mapID == 115 || TileMap.mapID == 117 || TileMap.mapID == 118 || TileMap.mapID == 120 || TileMap.isMapDouble) {
                        var0.setColor(0);
                        var0.fillRect(0, 0, w, h);
                        return;
                     }

                     if (TileMap.mapID == 138) {
                        var0.setColor(6776679);
                        var0.fillRect(0, 0, w, h);
                        return;
                     }
                  }

                  if (ab == 0) {
                     a(var0, 4, 6, ad[3], aM[3]);
                     a(var0, 3, 4, -1, aM[2]);
                     a(var0, 2, 3, -1, aM[1]);
                     a(var0, 1, 2, -1, aM[0]);
                     return;
                  }

                  if (ab == 1) {
                     a(var0, 4, 6, -1, -1);
                     a(var0, 3, 3, -1, -1);
                     a(var0, ad[2], 0, -(GameScr.cmy >> 5), var1, aL[2], 5);
                     a(var0, aM[2], 0, aL[2] + Q[2] - (GameScr.cmy >> 3), var1, 70, 3);
                     a(var0, 2, 2, -1, -1);
                     a(var0, 1, 1, -1, aM[0]);
                     return;
                  }

                  if (ab == 2) {
                     a(var0, 5, 10, ad[4], aM[4]);
                     a(var0, 4, 8, -1, ad[2]);
                     a(var0, 3, 5, -1, aM[2]);
                     a(var0, 2, 2, -1, aM[1]);
                     a(var0, 1, 1, -1, aM[0]);
                     return;
                  }

                  if (ab == 3) {
                     var2 = GameScr.cmy - (325 - GameScr.g);
                     var0.translate(0, -var2);
                     a(var0, !GameScr.gI().isRongThanXuatHien && !GameScr.gI().bQ ? ad[2] : GameScr.gI().bd, 0, var2 - (GameScr.cmy >> 3), var1, aL[2] - var2 + (GameScr.cmy >> 3) + 100, 2);
                     a(var0, 3, 2, -1, aM[2]);
                     a(var0, 2, 0, -1, -1);
                     a(var0, 1, 0, -1, aM[0]);
                     var0.translate(0, -var0.getTranslateY());
                     return;
                  }

                  if (ab == 4) {
                     a(var0, 4, 7, ad[3], -1);
                     a(var0, 3, 3, -1, mGraphics.zoomLevel > 1 ? aM[2] : ad[1]);
                     a(var0, 2, 2, ad[1], aM[1]);
                     a(var0, 1, 1, -1, aM[0]);
                     return;
                  }

                  if (ab == 5) {
                     a(var0, 4, 15, ad[3], -1);
                     d(var0);
                     var0.translate(100, 10);
                     d(var0);
                     var0.translate(-100, -10);
                     e(var0);
                     a(var0, 3, 10, -1, -1);
                     a(var0, 2, 6, -1, -1);
                     a(var0, 1, 4, -1, -1);
                     var0.translate(0, 27);
                     a(var0, 1, 2, -1, -1);
                     var0.translate(0, 20);
                     a(var0, 1, 2, -1, aM[0]);
                     var0.translate(-var0.getTranslateX(), -var0.getTranslateY());
                     return;
                  }

                  if (ab == 6) {
                     a(var0, 5, 10, ad[4], aM[4]);
                     d(var0);
                     e(var0);
                     var0.translate(60, 40);
                     e(var0);
                     var0.translate(-60, -40);
                     a(var0, 4, 7, -1, aM[3]);
                     BackgroudEffect.e(var0);
                     a(var0, 3, 4, -1, -1);
                     a(var0, 2, 3, -1, aM[1]);
                     a(var0, 1, 2, -1, aM[0]);
                     return;
                  }

                  if (ab == 7) {
                     a(var0, 4, 6, ad[3], aM[3]);
                     a(var0, 3, 5, -1, -1);
                     a(var0, 2, 4, -1, -1);
                     a(var0, 1, 3, -1, aM[0]);
                     return;
                  }

                  if (ab != 8) {
                     if (ab == 9) {
                        a(var0, 4, 8, ad[3], aM[3]);
                        d(var0);
                        e(var0);
                        var0.translate(-80, 20);
                        e(var0);
                        var0.translate(80, -20);
                        BackgroudEffect.e(var0);
                        a(var0, 3, 5, -1, -1);
                        a(var0, 2, 3, -1, -1);
                        a(var0, 1, 2, -1, aM[0]);
                        return;
                     }

                     if (ab == 10) {
                        var2 = GameScr.cmy - (380 - GameScr.g);
                        var0.translate(0, -var2);
                        a(var0, GameScr.gI().isRongThanXuatHien ? GameScr.gI().bd : ad[1], 0, var2 - (GameScr.cmy >> 2), var1, aL[1] - var2 + (GameScr.cmy >> 2) + 100, 2);
                        a(var0, 2, 2, -1, aM[1]);
                        d(var0);
                        e(var0);
                        a(var0, 1, 0, -1, -1);
                        var0.translate(0, -var0.getTranslateY());
                        return;
                     }

                     if (ab == 11) {
                        a(var0, 3, 6, ad[2], aM[2]);
                        d(var0);
                        a(var0, 2, 3, -1, aM[1]);
                        a(var0, 1, 2, -1, aM[0]);
                        return;
                     }

                     if (ab == 12) {
                        var0.setColor(9161471);
                        var0.fillRect(0, 0, w, h);
                        a(var0, 3, 4, -1, 14417919);
                        a(var0, 2, 3, -1, 14417919);
                        a(var0, 1, 2, -1, 14417919);
                        return;
                     }

                     if (ab == 13) {
                        var0.setColor(15268088);
                        var0.fillRect(0, 0, w, h);
                        a(var0, 1, 5, -1, 15268088);
                        return;
                     }

                     if (ab == 15) {
                        var0.setColor(2631752);
                        var0.fillRect(0, 0, w, h);
                        a(var0, 2, 3, -1, aM[1]);
                        a(var0, 1, 2, -1, aM[0]);
                        return;
                     }

                     if (ab != 16) {
                        if (ab == 19) {
                           a(var0, 5, 10, ad[4], aM[4]);
                           a(var0, 4, 8, -1, ad[2]);
                           a(var0, 3, 5, -1, aM[2]);
                           a(var0, 2, 2, -1, aM[1]);
                           a(var0, 1, 1, -1, aM[0]);
                           return;
                        }

                        a(var0, aM[3], 0, aL[3] + Q[3], GameScr.d, aL[2] + Q[2], 6);
                        a(var0, 4, 6, ad[3], aM[3]);
                        d(var0);
                        a(var0, 3, 4, -1, aM[2]);
                        a(var0, 2, 3, -1, aM[1]);
                        a(var0, 1, 2, -1, aM[0]);
                        return;
                     }

                     a(var0, 4, 6, ad[3], aM[3]);

                     for(var2 = 0; var2 < aA.length; ++var2) {
                        var0.drawImage(aA[var2], Y[var2], Z[var2], 33);
                     }

                     a(var0, 3, 4, -1, aM[2]);
                     a(var0, 2, 3, -1, aM[1]);
                     a(var0, 1, 2, -1, aM[0]);
                     return;
                  }

                  a(var0, 4, 8, ad[3], aM[3]);
                  d(var0);
                  e(var0);
                  a(var0, 3, 4, -1, aM[2]);
                  a(var0, 2, 2, -1, aM[1]);
                  if ((TileMap.mapID < 92 || TileMap.mapID > 96) && TileMap.mapID != 51 && TileMap.mapID != 52 || currentScreen == loginScr) {
                     a(var0, 1, 1, -1, aM[0]);
                     return;
                  }
               } else {
                  var0.setColor(2315859);
                  var0.fillRect(0, 0, w, h);
                  if (aQ != null) {
                     for(var2 = -((GameScr.cmx >> 2) % mGraphics.getImageWidth(aQ)); var2 < GameScr.d; var2 += mGraphics.getImageWidth(aQ)) {
                        var0.drawImage(aQ, var2, (GameScr.cmy >> 3) + h / 2 - 50, 0);
                     }

                     var0.setColor(5084791);
                     var0.fillRect(0, (GameScr.cmy >> 3) + h / 2 - 50 + mGraphics.getImageHeight(aQ), var1, h);
                     return;
                  }
               }
            } catch (Exception var3) {
               var0.setColor(0);
               var0.fillRect(0, 0, w, h);
            }
         }

      }
   }

   private static void b(int var0) {
      try {
         int var1 = GameScr.g;
         switch (var0) {
            case 0:
               aL[0] = var1 - Q[0] + 70;
               aL[1] = aL[0] - Q[1] + 20;
               aL[2] = aL[1] - Q[2] + 30;
               aL[3] = aL[2] - Q[3] + 50;
               return;
            case 1:
               aL[0] = var1 - Q[0] + 120;
               aL[1] = aL[0] - Q[1] + 40;
               aL[2] = aL[1] - 90;
               aL[3] = aL[2] - 25;
               return;
            case 2:
               aL[0] = var1 - Q[0] + 150;
               aL[1] = aL[0] - Q[1] - 60;
               aL[2] = aL[1] - Q[2] - 40;
               aL[3] = aL[2] - Q[3] - 10;
               aL[4] = aL[3] - Q[4];
               return;
            case 3:
               aL[0] = var1 - Q[0] + 10;
               aL[1] = aL[0] + 80;
               aL[2] = aL[1] - Q[2] - 10;
               return;
            case 4:
               aL[0] = var1 - Q[0] + 130;
               aL[1] = aL[0] - Q[1];
               aL[2] = aL[1] - Q[2] - 20;
               aL[3] = aL[1] - Q[2] - 80;
               return;
            case 5:
               aL[0] = var1 - Q[0] + 40;
               aL[1] = aL[0] - Q[1] + 10;
               aL[2] = aL[1] - Q[2] + 15;
               aL[3] = aL[2] - Q[3] + 50;
               return;
            case 6:
               aL[0] = var1 - Q[0] + 100;
               aL[1] = aL[0] - Q[1] - 30;
               aL[2] = aL[1] - Q[2] + 10;
               aL[3] = aL[2] - Q[3] + 15;
               aL[4] = aL[3] - Q[4] + 15;
               return;
            case 7:
               aL[0] = var1 - Q[0] + 20;
               aL[1] = aL[0] - Q[1] + 15;
               aL[2] = aL[1] - Q[2] + 20;
               aL[3] = aL[1] - Q[2] - 10;
               return;
            case 8:
               aL[0] = var1 - 103 + 150;
               if (TileMap.mapID == 103) {
                  int[] var10000 = aL;
                  var10000[0] -= 100;
               }

               aL[1] = aL[0] - Q[1] - 10;
               aL[2] = aL[1] - Q[2] + 40;
               aL[3] = aL[2] - Q[3] + 10;
               return;
            case 9:
               aL[0] = var1 - Q[0] + 100;
               aL[1] = aL[0] - Q[1] + 22;
               aL[2] = aL[1] - Q[2] + 50;
               aL[3] = aL[2] - Q[3];
               return;
            case 10:
               aL[0] = var1 - Q[0] - 45;
               aL[1] = aL[0] - Q[1] - 10;
               return;
            case 11:
               aL[0] = var1 - Q[0] + 60;
               aL[1] = aL[0] - Q[1] + 5;
               aL[2] = aL[1] - Q[2] - 15;
               return;
            case 12:
               aL[0] = var1 + 40;
               aL[1] = aL[0] - 40;
               aL[2] = aL[1] - 40;
               return;
            case 13:
               aL[0] = var1 - 80;
               aL[1] = aL[0];
               return;
            case 14:
            case 17:
            case 18:
            default:
               aL[0] = var1 - Q[0] + 75;
               aL[1] = aL[0] - Q[1] + 50;
               aL[2] = aL[1] - Q[2] + 50;
               aL[3] = aL[2] - Q[3] + 90;
               return;
            case 15:
               aL[0] = var1 - 20;
               aL[1] = aL[0] - 80;
               return;
            case 16:
               aL[0] = var1 - Q[0] + 75;
               aL[1] = aL[0] - Q[1] + 50;
               aL[2] = aL[1] - Q[2] + 50;
               aL[3] = aL[2] - Q[3] + 90;
               return;
            case 19:
               aL[0] = var1 - Q[0] + 150;
               aL[1] = aL[0] - Q[1] - 60;
               aL[2] = aL[1] - Q[2] - 40;
               aL[3] = aL[2] - Q[3] - 10;
               aL[4] = aL[3] - Q[4];
         }
      } catch (Exception var3) {
         for(var0 = 0; var0 < aL.length; ++var0) {
            aL[var0] = 1;
         }
      }

   }

   public static void loadBG(int var0) {
      try {
         aR = true;
         if (ab == 12) {
            BackgroudEffect.f = TileMap.pxh - 100;
         } else {
            BackgroudEffect.f = TileMap.pxh - 160;
         }

         Res.outz("load bg id= " + var0 + "map ID= " + TileMap.mapID);
         BackgroudEffect.a();
         c(var0);
         if ((TileMap.m != var0 || TileMap.lastType != TileMap.bgType) && var0 != -1) {
            ac = 12;
            TileMap.m = (byte)var0;
            TileMap.lastType = (byte)TileMap.bgType;
            aF = new int[]{1, 2, 3, 7, 8};
            aG = new int[5];
            aH = new int[5];
            ab = var0;
            aa = false;
            N = null;
            ay = null;
            aP = null;
            switch (ab) {
               case 0:
                  aP = mSystem.loadImageRMS("/bg/caycot.png");
                  aF = new int[]{1, 3, 5, 7};
                  aN = 4;
                  if (TileMap.bgType == 2) {
                     ac = 8;
                  }
                  break;
               case 1:
                  ac = 7;
                  aN = 4;
                  break;
               case 2:
                  aG = new int[]{0, 0, 1, 0, 0};
                  aH = new int[]{0, 0, 2, 0, 0};
                  aN = 5;
                  break;
               case 3:
                  aN = 3;
                  break;
               case 4:
                  BackgroudEffect.a(3);
                  aG = new int[]{0, 1, 0, 0, 0};
                  aH = new int[]{0, 1, 0, 0, 0};
                  aN = 4;
                  break;
               case 5:
                  aN = 4;
                  break;
               case 6:
                  aG = new int[]{1, 0, 0, 0, 0};
                  aH = new int[]{2, 0, 0, 0, 0};
                  aN = 5;
                  break;
               case 7:
                  aN = 4;
                  break;
               case 8:
                  ac = 8;
                  aN = 4;
                  break;
               case 9:
                  BackgroudEffect.a(9);
                  aN = 4;
                  break;
               case 10:
                  aN = 2;
                  break;
               case 11:
                  ac = 7;
                  aF[2] = 0;
                  aN = 3;
                  break;
               case 12:
                  aG = new int[]{1, 1, 0, 0, 0};
                  aH = new int[]{2, 1, 0, 0, 0};
                  aN = 3;
                  break;
               case 13:
                  aN = 2;
                  break;
               case 14:
               case 17:
               case 18:
               default:
                  aF = new int[]{1, 3, 5, 7};
                  aN = 4;
                  break;
               case 15:
                  Res.outz("HELL");
                  aN = 2;
                  break;
               case 16:
                  aF = new int[]{1, 3, 5, 7};
                  aN = 4;
                  break;
               case 19:
                  aG = new int[]{0, 2, 1, 0, 0};
                  aH = new int[]{0, 2, 1, 0, 0};
                  aN = 5;
            }

            int[] var2;
            if (var0 <= 16) {
               O = StaticObj.g[ab];
            } else {
               try {
                  String var1 = "/bg/b" + ab + 3 + ".png";
                  if (TileMap.bgType != 0) {
                     var1 = "/bg/b" + ab + 3 + "-" + TileMap.bgType + ".png";
                  }

                  var2 = new int[1];
                  Image var3;
                  (var3 = mSystem.loadImageRMS(var1)).getRGB(var2, 0, 1, mGraphics.getRealImageWidth(var3) / 2, 0, 1, 1);
                  O = var2[0];
               } catch (Exception var5) {
                  O = StaticObj.g[StaticObj.g.length - 1];
               }
            }

            ad = new int[StaticObj.g.length];
            aM = new int[StaticObj.g.length];

            int var6;
            for(var6 = 0; var6 < StaticObj.g.length; ++var6) {
               ad[var6] = StaticObj.g[var6];
               aM[var6] = StaticObj.g[var6];
            }

            if (lowGraphic) {
               aQ = mSystem.loadImageRMS("/bg/b63.png");
            } else {
               N = new Image[aN];
               P = new int[aN];
               Q = new int[aN];
               aM = new int[aN];
               ad = new int[aN];
               if (TileMap.bgType == 100) {
                  N[0] = mSystem.loadImageRMS("/bg/b100.png");
                  N[1] = mSystem.loadImageRMS("/bg/b100.png");
                  N[2] = mSystem.loadImageRMS("/bg/b82-1.png");
                  N[3] = mSystem.loadImageRMS("/bg/b93.png");

                  for(var6 = 0; var6 < aN; ++var6) {
                     if (N[var6] != null) {
                        var2 = new int[1];
                        N[var6].getRGB(var2, 0, 1, mGraphics.getRealImageWidth(N[var6]) / 2, 0, 1, 1);
                        ad[var6] = var2[0];
                        var2 = new int[1];
                        N[var6].getRGB(var2, 0, 1, mGraphics.getRealImageWidth(N[var6]) / 2, mGraphics.getRealImageHeight(N[var6]) - 1, 1, 1);
                        aM[var6] = var2[0];
                        P[var6] = mGraphics.getImageWidth(N[var6]);
                        Q[var6] = mGraphics.getImageHeight(N[var6]);
                     } else if (aN > 1) {
                        N[var6] = mSystem.loadImageRMS("/bg/b" + ab + "0.png");
                        P[var6] = mGraphics.getImageWidth(N[var6]);
                        Q[var6] = mGraphics.getImageHeight(N[var6]);
                     }
                  }
               } else {
                  for(var6 = 0; var6 < aN; ++var6) {
                     String var7 = "/bg/b" + ab + var6 + ".png";
                     if (TileMap.bgType != 0) {
                        var7 = "/bg/b" + ab + var6 + "-" + TileMap.bgType + ".png";
                     }

                     N[var6] = mSystem.loadImageRMS(var7);
                     if (N[var6] != null) {
                        int[] var8 = new int[1];
                        N[var6].getRGB(var8, 0, 1, mGraphics.getRealImageWidth(N[var6]) / 2, 0, 1, 1);
                        ad[var6] = var8[0];
                        var8 = new int[1];
                        N[var6].getRGB(var8, 0, 1, mGraphics.getRealImageWidth(N[var6]) / 2, mGraphics.getRealImageHeight(N[var6]) - 1, 1, 1);
                        aM[var6] = var8[0];
                        P[var6] = mGraphics.getImageWidth(N[var6]);
                        Q[var6] = mGraphics.getImageHeight(N[var6]);
                     } else if (aN > 1) {
                        N[var6] = mSystem.loadImageRMS("/bg/b" + ab + "0.png");
                        P[var6] = mGraphics.getImageWidth(N[var6]);
                        Q[var6] = mGraphics.getImageHeight(N[var6]);
                     }
                  }
               }

               b(ab);
               Res.outz("5");
               Y = new int[]{GameScr.d / 2 - 40, GameScr.d / 2 + 40, GameScr.d / 2 - 100, GameScr.d / 2 - 80, GameScr.d / 2 - 120};
               Z = new int[]{130, 100, 150, 140, 80};
               aA = null;
               if (ab != 0) {
                  if (ab == 2) {
                     ay = mSystem.loadImageRMS("/bg/sun0.png");
                     aB = GameScr.d / 2 + 50;
                     aC = aL[4] - 40;
                     TileMap.h = mSystem.loadImageRMS("/tWater/wts");
                  } else if (ab == 19) {
                     TileMap.h = mSystem.loadImageRMS("/tWater/water_flow_32");
                  } else if (ab == 4) {
                     ay = mSystem.loadImageRMS("/bg/sun2.png");
                     aB = GameScr.d / 2 + 30;
                     aC = aL[3];
                  } else if (ab == 7) {
                     ay = mSystem.loadImageRMS("/bg/sun3" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     az = mSystem.loadImageRMS("/bg/sun4" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     aB = GameScr.d - GameScr.d / 3;
                     aC = aL[3] - 80;
                     aD = aB - 100;
                     aE = aL[3] - 30;
                  } else if (ab == 6) {
                     ay = mSystem.loadImageRMS("/bg/sun5" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     az = mSystem.loadImageRMS("/bg/sun6" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     aB = GameScr.d - GameScr.d / 3;
                     aC = aL[4];
                     aD = aB - 100;
                     aE = aL[4] + 20;
                  } else if (var0 == 5) {
                     ay = mSystem.loadImageRMS("/bg/sun8" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     az = mSystem.loadImageRMS("/bg/sun7" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     aB = GameScr.d / 2 - 50;
                     aC = aL[3] + 20;
                     aD = GameScr.d / 2 + 20;
                     aE = aL[3] - 30;
                  } else if (ab == 8 && TileMap.mapID < 90) {
                     ay = mSystem.loadImageRMS("/bg/sun9" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     az = mSystem.loadImageRMS("/bg/sun10" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     aB = GameScr.d / 2 - 30;
                     aC = aL[3] + 60;
                     aD = GameScr.d / 2 + 20;
                     aE = aL[3] + 10;
                  } else if (var0 == 9) {
                     ay = mSystem.loadImageRMS("/bg/sun11" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     az = mSystem.loadImageRMS("/bg/sun12" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     aB = GameScr.d - GameScr.d / 3;
                     aC = aL[4] + 20;
                     aD = aB - 80;
                     aE = aL[4] + 40;
                  } else if (var0 == 10) {
                     ay = mSystem.loadImageRMS("/bg/sun13" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     az = mSystem.loadImageRMS("/bg/sun14" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     aB = GameScr.d - GameScr.d / 3;
                     aC = aL[1] - 30;
                     aD = aB - 80;
                     aE = aL[1];
                  } else if (var0 == 11) {
                     ay = mSystem.loadImageRMS("/bg/sun15" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     az = mSystem.loadImageRMS("/bg/b113" + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                     aB = GameScr.d / 2 - 30;
                     aC = aL[2] - 30;
                  } else if (var0 == 12) {
                     Z = new int[]{200, 170, 220, 150, 250};
                  } else if (var0 != 16) {
                     if (var0 == 19) {
                        aG = new int[]{0, 2, 1, 0, 0};
                        aH = new int[]{0, 2, 1, 0, 0};
                        aN = 5;
                     } else {
                        ay = null;
                        az = null;
                        ay = mSystem.loadImageRMS("/bg/sun" + var0 + (TileMap.bgType == 0 ? "" : "-" + TileMap.bgType) + ".png");
                        aB = GameScr.d - GameScr.d / 3;
                        aC = aL[2] - 30;
                     }
                  } else {
                     Y = new int[]{90, 170, 250, 320, 400, 450, 500};
                     Z = new int[]{aL[2] + 5, aL[2] - 20, aL[2] - 50, aL[2] - 30, aL[2] - 50, aL[2], aL[2] - 40};
                     aA = new Image[7];

                     for(var6 = 0; var6 < aA.length; ++var6) {
                        short var9 = 160;
                        if (var6 == 1 || var6 == 3) {
                           var9 = 161;
                        }

                        aA[var6] = mSystem.loadImageRMS("/bg/sun" + var9 + ".png");
                     }
                  }
               }

               ax = false;
               ax = true;
            }
         }
      } catch (Exception var6) {
         aR = false;
      }
   }

   private static void c(int var0) {
      for(int var1 = 0; var1 < aO.length; ++var1) {
         if (var0 == aO[var1] && Res.random(0, 2) == 0) {
            BackgroudEffect.a(0);
            return;
         }
      }

   }

   public void keyPressed(int var1) {
      aS = System.currentTimeMillis();
      if (var1 >= 48 && var1 <= 57 || var1 >= 65 && var1 <= 122 || var1 == 10 || var1 == 8 || var1 == 13 || var1 == 32 || var1 == 31) {
         keyAsciiPress = var1;
      }

      if (currentDialog != null) {
         currentDialog.a(var1);
         keyAsciiPress = 0;
      } else {
         currentScreen.keyPress(var1);
         switch (var1) {
            case -39:
            case -2:
               if (currentScreen instanceof GameScr || currentScreen instanceof CrackBallScr) {
                  Char.myCharz();
               }

               keyHold[8] = true;
               keyPressed[8] = true;
               return;
            case -38:
            case -1:
               if (currentScreen instanceof GameScr || currentScreen instanceof CrackBallScr) {
                  Char.myCharz();
               }

               keyHold[2] = true;
               keyPressed[2] = true;
               return;
            case -22:
            case -7:
               keyHold[13] = true;
               keyPressed[13] = true;
               return;
            case -21:
            case -6:
               keyHold[12] = true;
               keyPressed[12] = true;
               return;
            case -5:
            case 10:
               if (currentScreen instanceof GameScr || currentScreen instanceof CrackBallScr) {
                  Char.myCharz();
               }

               keyHold[5] = true;
               keyPressed[5] = true;
               return;
            case -4:
               if (currentScreen instanceof GameScr || currentScreen instanceof CrackBallScr) {
                  Char.myCharz();
               }

               keyHold[6] = true;
               keyPressed[6] = true;
               return;
            case -3:
               if (currentScreen instanceof GameScr || currentScreen instanceof CrackBallScr) {
                  Char.myCharz();
               }

               keyHold[4] = true;
               keyPressed[4] = true;
               return;
            case 35:
               keyHold[11] = true;
               keyPressed[11] = true;
               return;
            case 42:
               keyHold[10] = true;
               keyPressed[10] = true;
               return;
            case 48:
               keyHold[0] = true;
               keyPressed[0] = true;
               return;
            case 49:
               if (currentScreen == CrackBallScr.a || currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
                  keyHold[1] = true;
                  keyPressed[1] = true;
               }

               return;
            case 50:
               if (currentScreen == CrackBallScr.a || currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
                  keyHold[2] = true;
                  keyPressed[2] = true;
               }

               return;
            case 51:
               if (currentScreen == CrackBallScr.a || currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
                  keyHold[3] = true;
                  keyPressed[3] = true;
               }

               return;
            case 52:
               if (currentScreen == CrackBallScr.a || currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
                  keyHold[4] = true;
                  keyPressed[4] = true;
               }

               return;
            case 53:
               if (currentScreen == CrackBallScr.a || currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
                  keyHold[5] = true;
                  keyPressed[5] = true;
               }
            case -37:
            case -36:
            case -35:
            case -34:
            case -33:
            case -32:
            case -31:
            case -30:
            case -29:
            case -28:
            case -27:
            case -26:
            case -25:
            case -24:
            case -23:
            case -20:
            case -19:
            case -18:
            case -17:
            case -16:
            case -15:
            case -14:
            case -13:
            case -12:
            case -11:
            case -10:
            case -9:
            case -8:
            case 0:
            case 1:
            case 2:
            case 3:
            case 4:
            case 5:
            case 6:
            case 7:
            case 8:
            case 9:
            case 11:
            case 12:
            case 13:
            case 14:
            case 15:
            case 16:
            case 17:
            case 18:
            case 19:
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
            case 25:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            case 36:
            case 37:
            case 38:
            case 39:
            case 40:
            case 41:
            case 43:
            case 44:
            case 45:
            case 46:
            case 47:
            default:
               return;
            case 54:
               if (currentScreen == CrackBallScr.a || currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
                  keyHold[6] = true;
                  keyPressed[6] = true;
               }

               return;
            case 55:
               keyHold[7] = true;
               keyPressed[7] = true;
               return;
            case 56:
               if (currentScreen == CrackBallScr.a || currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
                  keyHold[8] = true;
                  keyPressed[8] = true;
               }

               return;
            case 57:
               keyHold[9] = true;
               keyPressed[9] = true;
         }
      }

   }

   public void keyReleased(int var1) {
      keyAsciiPress = 0;
      switch (var1) {
         case -39:
         case -2:
            keyHold[8] = false;
            return;
         case -38:
         case -1:
            keyHold[2] = false;
            return;
         case -22:
         case -7:
            keyHold[13] = false;
            keyReleased[13] = true;
            return;
         case -21:
         case -6:
            keyHold[12] = false;
            keyReleased[12] = true;
            return;
         case -5:
         case 10:
            keyHold[5] = false;
            keyReleased[5] = true;
            return;
         case -4:
            keyHold[6] = false;
            return;
         case -3:
            keyHold[4] = false;
            return;
         case 35:
            keyHold[11] = false;
            keyReleased[11] = true;
            return;
         case 42:
            keyHold[10] = false;
            keyReleased[10] = true;
            return;
         case 48:
            keyHold[0] = false;
            keyReleased[0] = true;
            return;
         case 49:
            if (currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
               keyHold[1] = false;
               keyReleased[1] = true;
            }

            return;
         case 50:
            if (currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
               keyHold[2] = false;
               keyReleased[2] = true;
            }

            return;
         case 51:
            if (currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
               keyHold[3] = false;
               keyReleased[3] = true;
            }

            return;
         case 52:
            if (currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
               keyHold[4] = false;
               keyReleased[4] = true;
            }

            return;
         case 53:
            if (currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
               keyHold[5] = false;
               keyReleased[5] = true;
            }
         case -37:
         case -36:
         case -35:
         case -34:
         case -33:
         case -32:
         case -31:
         case -30:
         case -29:
         case -28:
         case -27:
         case -26:
         case -25:
         case -24:
         case -23:
         case -20:
         case -19:
         case -18:
         case -17:
         case -16:
         case -15:
         case -14:
         case -13:
         case -12:
         case -11:
         case -10:
         case -9:
         case -8:
         case 0:
         case 1:
         case 2:
         case 3:
         case 4:
         case 5:
         case 6:
         case 7:
         case 8:
         case 9:
         case 11:
         case 12:
         case 13:
         case 14:
         case 15:
         case 16:
         case 17:
         case 18:
         case 19:
         case 20:
         case 21:
         case 22:
         case 23:
         case 24:
         case 25:
         case 26:
         case 27:
         case 28:
         case 29:
         case 30:
         case 31:
         case 32:
         case 33:
         case 34:
         case 36:
         case 37:
         case 38:
         case 39:
         case 40:
         case 41:
         case 43:
         case 44:
         case 45:
         case 46:
         case 47:
         default:
            return;
         case 54:
            if (currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
               keyHold[6] = false;
               keyReleased[6] = true;
            }

            return;
         case 55:
            keyHold[7] = false;
            keyReleased[7] = true;
            return;
         case 56:
            if (currentScreen == GameScr.c && c && !ChatTextField.gI().isShow) {
               keyHold[8] = false;
               keyReleased[8] = true;
            }

            return;
         case 57:
            keyHold[9] = false;
            keyReleased[9] = true;
      }
   }

   public void onDrag(int var1, int var2) {
      if (Res.g(var1 - s) >= 10 || Res.g(var2 - t) >= 10) {
         isPointerClick = false;
         isPointerDown = true;
         n = true;
      }

      o = var1;
      p = var2;
      if (++ar > 3) {
         ar = 0;
      }

      arrPos[ar] = new Position(var1, var2);
   }

   public void onPress(int var1, int var2) {
      isPointerJustRelease = false;
      ah = true;
      isPointerDown = true;
      isPointerClick = true;
      n = false;
      aS = System.currentTimeMillis();
      q = var1;
      r = var2;
      s = var1;
      t = var2;
      o = var1;
      p = var2;
   }

   public void onRelease(int var1, int var2) {
      isPointerDown = false;
      isPointerJustRelease = true;
      n = false;
      mScreen.keyTouch = -1;
      o = var1;
      p = var2;
   }

   public static boolean isPointerHoldIn(int var0, int var1, int var2, int var3) {
      if (!isPointerDown && !isPointerJustRelease) {
         return false;
      } else {
         return o >= var0 && o <= var0 + var2 && p >= var1 && p <= var1 + var3;
      }
   }

   public static void clearKeyPressed() {
      for(int var0 = 0; var0 < 14; ++var0) {
         keyPressed[var0] = false;
      }

      isPointerJustRelease = false;
   }

   public static void clearKeyHold() {
      for(int var0 = 0; var0 < 14; ++var0) {
         keyHold[var0] = false;
      }

   }

   public void paint(Graphics var1) {
      this.as.graphics = var1;
      au.removeAllElements();
      if (currentScreen != null) {
         currentScreen.paint(this.as);
      }

      this.as.translate(-this.as.getTranslateX(), -this.as.getTranslateY());
      this.as.setClip(0, 0, w, h);
      if (panel.isShow) {
         panel.a(this.as);
         if (panel2 != null && panel2.isShow) {
            panel2.a(this.as);
         }

         if (panel.chatTField != null && panel.chatTField.isShow) {
            panel.chatTField.a(this.as);
         }

         if (panel2 != null && panel2.chatTField != null && panel2.chatTField.isShow) {
            panel2.chatTField.a(this.as);
         }
      }

      if (GameScr.bO) {
         Res.a(this.as);
      }

      InfoDlg.a(this.as);
      if (currentDialog != null) {
         currentDialog.a(this.as);
      } else if (menu.showMenu) {
         menu.a(this.as);
      }

      GameScr.info1.a(this.as);
      GameScr.info2.a(this.as);
      if (GameScr.gI().popUpYesNo != null) {
         GameScr.gI().popUpYesNo.paint(this.as);
      }

      if (ChatPopup.currChatPopup != null) {
         ChatPopup.currChatPopup.paint(this.as);
      }

      mGraphics var9 = this.as;
      if (ChatPopup.serverChatPopUp == null && !Char.myCharz().isTeleport1 && !Char.myCharz().isTeleport) {
         mGraphics var2 = var9;

         try {
            if (Hint.m && (Hint.a <= GameScr.cmx || Hint.a >= GameScr.cmx + GameScr.d || Hint.b <= GameScr.cmy || Hint.b >= GameScr.cmy + GameScr.e) && gameTick % 10 >= 5 && ChatPopup.currChatPopup == null && ChatPopup.serverChatPopUp == null && !panel.isShow && Hint.j) {
               int var3 = Hint.a - Char.myCharz().cx;
               int var4 = Hint.b - Char.myCharz().cy;
               int var5 = 0;
               int var6 = 0;
               byte var7 = 0;
               if (var3 > 0 && var4 >= 0) {
                  if (Res.g(var3) >= Res.g(var4)) {
                     var5 = GameScr.d - 10;
                     var6 = GameScr.e / 2 + 30;
                     if (isTouch) {
                        var6 = GameScr.e / 2 + 10;
                     }

                     var7 = 0;
                  } else {
                     var5 = GameScr.d / 2;
                     var6 = GameScr.e - 10;
                     var7 = 5;
                  }
               } else if (var3 >= 0 && var4 < 0) {
                  if (Res.g(var3) >= Res.g(var4)) {
                     var5 = GameScr.d - 10;
                     var6 = GameScr.e / 2 + 30;
                     if (isTouch) {
                        var6 = GameScr.e / 2 + 10;
                     }

                     var7 = 0;
                  } else {
                     var5 = GameScr.d / 2;
                     var6 = 10;
                     var7 = 6;
                  }
               }

               if (var3 < 0 && var4 >= 0) {
                  if (Res.g(var3) >= Res.g(var4)) {
                     var5 = 10;
                     var6 = GameScr.e / 2 + 30;
                     if (isTouch) {
                        var6 = GameScr.e / 2 + 10;
                     }

                     var7 = 3;
                  } else {
                     var5 = GameScr.d / 2;
                     var6 = GameScr.e - 10;
                     var7 = 5;
                  }
               } else if (var3 <= 0 && var4 < 0) {
                  if (Res.g(var3) >= Res.g(var4)) {
                     var5 = 10;
                     var6 = GameScr.e / 2 + 30;
                     if (isTouch) {
                        var6 = GameScr.e / 2 + 10;
                     }

                     var7 = 3;
                  } else {
                     var5 = GameScr.d / 2;
                     var6 = 10;
                     var7 = 6;
                  }
               }

               GameScr.c(var2);
               var2.drawRegion(GameScr.arrow, 0, 0, 13, 16, var7, var5, var6, StaticObj.f);
            }
         } catch (Exception e) {
         }

         if (menu.e == 0 && Hint.i && ChatPopup.scr == null && !Char.ischangingMap && currentScreen == GameScr.gI() && (!panel.isShow || panel.cmx == 0)) {
            if (Hint.j) {
               var9.translate(-GameScr.cmx, -GameScr.cmy);
            }

            if (Hint.k == 0) {
               var9.drawImage(Panel.imgBantay, Hint.a - 15, Hint.b, 0);
            }

            if (Hint.k == 1) {
               var9.drawRegion(Panel.imgBantay, 0, 0, 14, 16, 2, Hint.a + 15, Hint.b, StaticObj.TOP_RIGHT);
            }

            if (Hint.l) {
               var9.drawImage(ItemMap.imageFlare, Hint.a, Hint.b, 3);
            }

            var9.translate(-var9.getTranslateX(), -var9.getTranslateY());
         }
      }

      if (ChatPopup.serverChatPopUp != null) {
         ChatPopup.serverChatPopUp.paint(this.as);
      }

      int var10;
      for(var10 = 0; var10 < Effect2.vEffect2.size(); ++var10) {
         Effect2 var11;
         if ((var11 = (Effect2)Effect2.vEffect2.elementAt(var10)) instanceof ChatPopup && !var11.equals(ChatPopup.currChatPopup) && !var11.equals(ChatPopup.serverChatPopUp)) {
            var11.paint(this.as);
         }
      }

      String var12;
      if (Char.isLoadingMap || LoginScr.isContinueToLogin || ServerListScreen.l) {
         var9 = this.as;
         var12 = "";
         a(var9);
         var9.setColor(0);
         var9.fillRect(0, 0, w, h);
         var9.drawImage(LoginScr.j, w / 2, h / 2 - 24, StaticObj.c);
         a(hw, h / 2 + 24, var9);
         mFont.tahoma_7b_white.drawString(var9, mResources.aA + (LoginScr.k > 0 ? " " + LoginScr.k + "s" : var12), w / 2, h / 2, 2);
         if (bk > 0 && LoginScr.k <= 0) {
            Char.isLoadingMap = true;
            if (mSystem.currentTimeMillis() - bj >= 1000L) {
               if (--bk == 0) {
                  bk = 15;
               }

               bj = mSystem.currentTimeMillis();
            }
         }

         if (mSystem.currentTimeMillis() > ag) {
            ag = mSystem.currentTimeMillis() + 30000L;
            if (currentScreen != null) {
               if (currentScreen instanceof GameScr) {
                  GameScr.gI().switchToMe();
               } else if (!(currentScreen instanceof SplashScr) && currentScreen instanceof LoginScr) {
                  instance.bi = true;
               }
            }
         }
      }

      a(this.as);
      EffecMn.d(this.as);
      if (al && !isLoading) {
         if (currentScreen == loginScr || currentScreen == serverScreen || currentScreen == serverScr) {
            this.as.drawImage(af, 5, 5, 0);
         }

         if (currentScreen == CreateCharScr.a) {
            this.as.drawImage(af, 5, 20, 0);
         }
      }

      for(var10 = 0; var10 < aZ.size(); ++var10) {
         var12 = (String)aZ.elementAt(var10);
         mFont.tahoma_7b_red.drawString(this.as, var12, w, h - this.ba - var10 * this.ba, 1);
         mFont.tahoma_7b_white.drawString(this.as, var12, w - 1, h - this.ba - var10 * this.ba - 1, 1);
      }

      a(this.as);
      var10 = h / 4;
      if (currentScreen != null && currentScreen instanceof GameScr && aX != null) {
         this.as.setClip(60, var10, w - 120, mFont.tahoma_7_white.getWidth() + 2);
         mFont.tahoma_7_grey.drawString(this.as, aX, aY, var10 + 1, 0);
         mFont.tahoma_7_yellow.drawString(this.as, aX, aY, var10, 0);
         this.as.setClip(0, 0, w, h);
      }

   }

   public static void endDlg() {
      currentDialog = null;
      InfoDlg.hide();
   }

   public static void startOKDlg(String var0) {
      msgdlg.setInfo(var0, (Command)null, new Command(mResources.OK, instance, 8882, (Object)null), (Command)null);
      currentDialog = msgdlg;
   }

   public static void startWaitDlg(String var0) {
      msgdlg.setInfo(var0, (Command)null, new Command(mResources.bu, instance, 8882, (Object)null), (Command)null);
      currentDialog = msgdlg;
      msgdlg.a = true;
   }

   public static void c(String var0) {
      msgdlg.setInfo(var0, (Command)null, new Command(mResources.bu, instance, 8882, (Object)null), (Command)null);
      currentDialog = msgdlg;
      msgdlg.a = true;
   }

   public static void startWaitDlg() {
      Char.isLoadingMap = true;
   }

   public static void startOK(String var0, int var1, Object var2) {
      msgdlg.setInfo(var0, (Command)null, new Command(mResources.OK, instance, var1, (Object)null), (Command)null);
      msgdlg.c();
   }

   public static void startYesNoDlg(String var0, Command var1, Command var2) {
      msgdlg.setInfo(var0, var1, (Command)null, var2);
      msgdlg.c();
   }

   public void sizeChanged(int var1, int var2) {
   }

   public final boolean a(int var1, int var2, int var3) {
      if (lowGraphic) {
         return false;
      } else {
         var1 = var1 == 1 ? 0 : 1;
         if (this.bd[var1] != -1) {
            return false;
         } else {
            this.bd[var1] = 0;
            this.bb[var1] = var2;
            this.bc[var1] = var3;
            return true;
         }
      }
   }

   private static void n() {
      if (!lowGraphic) {
         bf = new Image[3];

         for(int var0 = 0; var0 < 3; ++var0) {
            bf[var0] = mSystem.load("/e/w" + var0 + ".png");
         }

         (be = new int[2])[0] = be[1] = -1;
      }

   }

   public void i() {
      if (!lowGraphic) {
         try {
            for(int var1 = 0; var1 < 2; ++var1) {
               if (this.bd[var1] != -1) {
                  int var10003 = this.bd[var1]++;
                  if (this.bd[var1] >= 5) {
                     this.bd[var1] = -1;
                  }

                  if (var1 == 0) {
                     var10003 = this.bb[var1]--;
                  } else {
                     var10003 = this.bb[var1]++;
                  }

                  var10003 = this.bc[var1]--;
               }
            }
         } catch (Exception var3) {
         }
      }

   }

   public static boolean d(int var0, int var1) {
      if (var0 < GameScr.cmx) {
         return false;
      } else if (var0 > GameScr.cmx + GameScr.d) {
         return false;
      } else if (var1 < GameScr.cmy) {
         return false;
      } else {
         return var1 <= GameScr.cmy + GameScr.e + 30;
      }
   }

   public static void a(int var0, int var1, mGraphics var2) {
      int var3 = ao % (mSystem.typeClient == 7 ? 8 : 9);
      if (++ao == 1000) {
         ao = 0;
      }

      var2.drawRegion(bg, 0, var3 << 4, 16, 16, 0, var0, var1, 3);
   }

   public void resetToLoginScrz() {
      this.bi = true;
   }

   public static boolean b(int var0, int var1, int var2, int var3) {
      if (!isPointerDown && !isPointerJustRelease) {
         return false;
      } else {
         return o >= var0 && o <= var0 + var2 && p >= var1 && p <= var1 + var3;
      }
   }

   public void perform(int var1, Object var2) {
      String var9;
      short var15;
      switch (var1) {
         case 999:
            currentDialog = null;
            InfoDlg.hide();
            return;
         case 8881:
            var9 = (String)var2;

            try {
               GameMidlet.instance.platformRequest(var9);
            } catch (Exception var17) {
               var17.printStackTrace();
            }

            currentDialog = null;
            return;
         case 8882:
            InfoDlg.hide();
            currentDialog = null;
            ServerListScreen.v = false;
            ServerListScreen.k = 0;
            return;
         case 8883:
            currentDialog = null;
            InfoDlg.hide();
            Controller.isLoadingData = false;
            ServerListScreen.stopDownload = false;
            ServerListScreen.s = false;
            ServerListScreen.demPercent = 0;
            ServerListScreen.percent = 0;
            ServerListScreen.bigOk = false;
            ServerListScreen.loadScreen = false;
            if (serverScreen == null) {
               serverScreen = new ServerListScreen();
            }

            if (!Session_ME.gI().isConnected()) {
               serverScreen.switchToMe();
               connect();
            } else {
               serverScreen.show2();
            }
            return;
         case 8884:
            currentDialog = null;
            InfoDlg.hide();
            loginScr.switchToMe();
            return;
         case 8885:
            GameMidlet.instance.exit();
            return;
         case 8886:
            currentDialog = null;
            InfoDlg.hide();
            var9 = (String)var2;
            Service.gI().c(var9);
            return;
         case 8887:
            currentDialog = null;
            InfoDlg.hide();
            var1 = (Integer)var2;
            Service.gI().m(var1);
            return;
         case 8888:
            var1 = (Integer)var2;
            Service.gI().n(var1);
            currentDialog = null;
            InfoDlg.hide();
            return;
         case 8889:
            var9 = (String)var2;
            currentDialog = null;
            InfoDlg.hide();
            Service.gI().d(var9);
            return;
         case 9000:
            currentDialog = null;
            InfoDlg.hide();
            SplashScr.imgLogo = null;
            SmallImage.loadBigRMS();
            System.gc();
            ServerListScreen.bigOk = true;
            ServerListScreen.loadScreen = true;
            GameScr.gI().loadGameScr();
            if (currentScreen != loginScr) {
               serverScreen.switchToMe2();
               return;
            }
            break;
         case 9999:
            currentDialog = null;
            InfoDlg.hide();
            connect();
            Service.gI().setClientType();
            loginScr.doLogin();
            return;
         case 10000:
            currentDialog = null;
            InfoDlg.hide();
            return;
         case 10001:
            currentDialog = null;
            InfoDlg.hide();
            return;
         case 88810:
            var1 = (Integer)var2;
            currentDialog = null;
            InfoDlg.hide();
            Service.gI().k(var1);
            return;
         case 88811:
            currentDialog = null;
            InfoDlg.hide();
            Service.gI().i();
            return;
         case 88814:
            Item[] var17 = (Item[])((Item[])var2);
            currentDialog = null;
            InfoDlg.hide();
            Service.gI().a(var17);
            return;
         case 88815:
            return;
         case 88817:
            ChatPopup.c("", 1, Char.myCharz().npcFocus);
            Service.gI().menu(Char.myCharz().npcFocus.template.npcTemplateId, menu.menuSelectedItem, 0);
            return;
         case 88818:
            var15 = (Short)var2;
            Service.gI().textBoxId(var15, ((InputDlg)null).a.getText());
            currentDialog = null;
            InfoDlg.hide();
            return;
         case 88819:
            var15 = (Short)var2;
            Service.gI().b(var15);
            return;
         case 88820:
            String[] var14 = (String[])((String[])var2);
            if (Char.myCharz().npcFocus == null) {
               return;
            }

            Integer var11 = new Integer(menu.menuSelectedItem);
            if (var14.length <= 1) {
               ChatPopup.c("", 1, Char.myCharz().npcFocus);
               Service.gI().menu(Char.myCharz().npcFocus.template.npcTemplateId, var11, 0);
               return;
            }

            MyVector var13 = new MyVector("vSub");

            for(int var16 = 0; var16 < var14.length - 1; ++var16) {
               var13.addElement(new Command(var14[var16 + 1], instance, 88821, var11));
            }

            menu.startAt(var13);
            return;
         case 88821:
            Integer var3 = (Integer)var2;
            ChatPopup.c("", 1, Char.myCharz().npcFocus);
            Service.gI().menu(Char.myCharz().npcFocus.template.npcTemplateId, var3, menu.menuSelectedItem);
            return;
         case 88822:
            ChatPopup.c("", 1, Char.myCharz().npcFocus);
            Service.gI().menu(Char.myCharz().npcFocus.template.npcTemplateId, menu.menuSelectedItem, 0);
            return;
         case 88823:
            startOKDlg(mResources.K);
            return;
         case 88824:
            startOKDlg(mResources.L);
            return;
         case 88825:
            c(mResources.M);
            return;
         case 88826:
            c(mResources.N);
            return;
         case 88827:
            startOKDlg(mResources.O);
            return;
         case 88828:
            startOKDlg(mResources.P);
            return;
         case 88829:
            String var4;
            if ((var4 = ((InputDlg)null).a.getText()).equals("")) {
               return;
            }

            Service.gI().b(var4, (Integer)var2);
            InfoDlg.a();
            return;
         case 88836:
            ((InputDlg)null).a.b(6);
            return;
         case 88837:
            var9 = ((InputDlg)null).a.getText();
            currentDialog = null;
            InfoDlg.hide();

            try {
               Service.gI().s(Integer.parseInt(var9.trim()));
               return;
            } catch (Exception var16) {
               return;
            }
         case 88839:
            var9 = ((InputDlg)null).a.getText();
            currentDialog = null;
            InfoDlg.hide();
            if (var9.length() >= 6 && !var9.equals("")) {
               try {
                  String var10002 = var9;
                  var9 = null;
                  boolean var12 = true;
                  var1 = 888391;
                  var9 = mResources.ag;
                  msgdlg.setInfo(var9, new Command(mResources.YES, instance, 888391, var10002), new Command("", instance, 888391, var10002), new Command(mResources.NO, instance, 8882, (Object)null));
                  msgdlg.c();
                  return;
               } catch (Exception e) {
                  startOKDlg(mResources.R);
                  return;
               }
            }

            startOKDlg(mResources.Q);
            return;
         case 101024:
            currentDialog = null;
            InfoDlg.hide();
            return;
         case 101025:
            currentDialog = null;
            InfoDlg.hide();
            if (ServerListScreen.loadScreen) {
               serverScreen.switchToMe();
               return;
            }

            serverScreen.show2();
            break;
         case 888361:
            var9 = ((InputDlg)null).a.getText();
            currentDialog = null;
            InfoDlg.hide();
            if (var9.length() >= 6 && !var9.equals("")) {
               try {
                  Service.gI().q(Integer.parseInt(var9));
                  return;
               } catch (Exception e) {
                  startOKDlg(mResources.R);
                  return;
               }
            }

            startOKDlg(mResources.Q);
            return;
         case 888391:
            var9 = (String)var2;
            currentDialog = null;
            InfoDlg.hide();
            Service.gI().r(Integer.parseInt(var9));
            return;
         case 888392:
            Service.gI().menu(4, menu.menuSelectedItem, 0);
            return;
         case 888393:
            loginScr.doLogin();
            return;
         case 888394:
            currentDialog = null;
            InfoDlg.hide();
            return;
         case 888395:
            if (!currentScreen.equals(SplashScr.a) && !currentScreen.equals(serverScreen)) {
               loginScr.switchToMe();
            } else {
               serverScreen.switchToMe();
            }

            currentDialog = null;
            InfoDlg.hide();
            return;
         case 888396:
            currentDialog = null;
            InfoDlg.hide();
            return;
         case 888397:
            currentDialog = null;
            InfoDlg.hide();
            return;
      }

   }

   public static void clearAllPointerEvent() {
      isPointerClick = false;
      isPointerDown = false;
      ah = false;
      isPointerJustRelease = false;
      GameScr.gI().aT = 0L;
      GameScr.gI().aS = false;
   }

   public static void debug(String s, int type) {
   }

   static {
      new Object();
      ar = 0;
      R = new Image[7];
      S = new Image[7];
      T = new MyHashTable("");
      U = new MyVector("");
      av = -1;
      X = new Image[3];
      aA = new Image[3];
      ab = -1;
      aL = new int[5];
      aN = 0;
      aO = new int[]{1, 4, 11};
      int[] var10000 = new int[]{-1};
      aS = 0L;
      new MyVector("vFlyText");
      aT = 0;
      aY = w - 60;
      aZ = new MyVector("");
      ah = false;
      new Random();
      ai = true;
      bk = 15;
   }
}
