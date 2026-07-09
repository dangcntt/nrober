package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Modules.GraphicsReducer;
import mod.UI.BaseUI.BasePanel;
import mod.UI.Components.PanelItem;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.StringUtils;

public final class Panel implements IActionListener, IChatable {
   public boolean isShow;
   public int X;
   public int Y;
   public int W;
   public int H;
   public int ITEM_HEIGHT;
   private int TAB_W;
   private int TAB_W_NEW;
   public int cmtoY;
   public int cmy;
   private int cmdy;
   private int cmvy;
   public int cmyLim;
   private int[] cmyLast;
   private int cmtoX;
   public int cmx;
   private int cmxMap;
   private int cmxLim;
   private int xc1;
   private int cmyMap;
   private int cmxMapLim;
   public static Image imgBantay;
   private static Image imgMap;
   public TabClanIcon tabIcon;
   public MyVector vItemCombine = new MyVector("");
   private int aQ;
   public int friendMoneyGD;
   private boolean aR;
   public boolean isFriendLock;
   private boolean aS;
   public String topName;
   public ChatTextField chatTField;
   public static String p;
   public static short q;
   public static Image imgStar;
   public static Image imgMaxStar;
   public static Image imgStar8;
   public static Image imgNew;
   public static Image imgTienHoa;
   public static Image imgXu;
   public static Image imgTicket;
   public static Image imgLuong;
   private static Image imgUp;
   private static Image imgDown;
   private Command aV;
   public int type;
   public int currentTabIndex;
   public int B;
   private int[] aW;
   public String[][] currentTabName;
   private int[] aY;
   public String[][] mainTabName;
   public String[] mapNames;
   public String[] planetNames;
   public static String[] F;
   public static String[] G;
   private static String[] aZ;
   private static String[] ba;
   public static int graphics;
   public String[][] shopTabName;
   public int[] maxPageShop;
   public int[] currPageShop;
   private static String[][] bb;
   private static String[][] bc;
   private static String[][] bd;
   private static String[][] be;
   private static String[][] bf;
   private static String[][] bg;
   public String[][][] tabName;
   private static byte bh;
   private static byte bi;
   private static byte bj;
   private static byte bk;
   private static byte bl;
   private static byte bm;
   private static byte bn;
   public int hasUse;
   public int currentListLength;
   private int[] bo;
   private static int[] bp;
   private static int[] bq;
   private static int[] br;
   private static int[] bs;
   private static int[] bt;
   private static int[] bu;
   private static int[] bv;
   private static int[] bw;
   private static int[] bx;
   private static int[][] by;
   private static int[][] bz;
   private static int[][] bA;
   private Item bB;
   private Clan bC;
   private ClanMessage bD;
   private Member bE;
   public Clan[] O;
   public MyVector member;
   public MyVector myMember;
   private MyVector bF;
   public MyVector R;
   public MyVector vFriend;
   public MyVector vMyGD;
   public MyVector vFriendGD;
   public MyVector vTop;
   public MyVector vEnemy;
   public MyVector vFlag;
   public MyVector vPlayerMenu_id;
   public Command cmdClose;
   public static int WIDTH_PANEL;
   private int bG;
   public Char charMenu;
   private boolean bH;
   private int typeShop;
   public static boolean ac;
   public int xScroll;
   public int yScroll;
   public int wScroll;
   public int hScroll;
   public ChatPopup CP;
   private int idIcon;
   private int[] bK;
   private int timeShow;
   public boolean ai;
   public int selected;
   private int bM;
   private int bN;
   private boolean bO;
   public boolean ak;
   public boolean isMessage;
   public boolean am;
   private int bP;
   private int bQ;
   private int[] bR;
   private boolean bS;
   private boolean bT;
   private int bU;
   private int bV;
   private int bW;
   private int bX;
   private boolean bY;
   private int bZ;
   private int ca;
   private int cb;
   private int cc;
   private boolean cd;
   private int ce;
   private String[][] cf;
   private String cg;
   public String an;
   private Scroll ch;
   private int ci;
   private int cj;
   private boolean ck;
   private String[] cl;
   private int cm;
   private static long[] cn;
   private int[] co;
   public String[] combineInfo;
   public String[] combineTopInfo;
   private int cp;
   private Item cq;
   public static String aq;
   private int cr;
   private int cs;
   private int ct;
   private int cu;
   private int cv;
   private int cw;
   private int cx;
   private int cy;
   private int cz;
   private int cA;
   private int cB;
   public static boolean ar;
   private boolean isClose;
   private int cD;
   public static MyVector as;
   private static String[] cE;
   public boolean at;
   private int cF;
   private Char cG;
   private boolean cH;
   private boolean cI;
   private boolean cJ;
   private int cK;
   public byte combineSuccess;
   public int idNPC;
   public int xS;
   public int yS;
   private int cL;
   private int cM;
   private int cN;
   private int cO;
   private int cP;
   private int cQ;
   private int[] cR;
   private int[] cS;
   private int[] cT;
   private int[] cU;
   private int cV;
   private int cW;
   private int cX;
   private int cY;
   private int cZ;
   private boolean da;
   private boolean db;
   private boolean dc;
   public boolean ay;
   public short iconID1;
   private short dd;
   public short iconID3;
   private short[] de;
   public String[][] aB;
   private static int[] df;
   private static int dg;
   private static int[][] dh;
   private Image di;
   private Image dj;
   private Image dk;
   private Image dl;
   private byte dm;
   private boolean dn;

   public Panel() {
      this.aV = new Command(mResources.bv, 0);
      this.tabName = new String[][][]{(String[][])null, (String[][])null, bb, bd, be, (String[][])null, (String[][])null, {{""}}, {{""}}, {{""}}, {{""}}, {{""}}, bc, bf, {{""}}, {{""}}, {{""}}, {{""}}, {{""}}, {{""}}, {{""}}, bg, {{""}}, {{""}}, {{""}}, {{""}}, {{""}}, {{""}}};
      this.bF = new MyVector("");
      this.R = new MyVector("");
      this.vFriend = new MyVector("");
      this.vMyGD = new MyVector("");
      this.vFriendGD = new MyVector("");
      this.vTop = new MyVector("");
      this.vEnemy = new MyVector("");
      this.vFlag = new MyVector("");
      this.vPlayerMenu_id = new MyVector("");
      this.bG = 0;
      this.typeShop = -1;
      this.timeShow = 0;
      this.ai = false;
      this.bR = new int[3];
      this.bX = 0;
      this.bY = false;
      this.bZ = GameCanvas.s + this.cmxMap;
      this.ca = GameCanvas.t + this.cmxLim;
      this.cb = -1;
      this.cc = -1;
      this.ce = -1;
      this.cf = new String[][]{mResources.dj, mResources.di};
      this.cg = "";
      this.an = "";
      this.cl = new String[]{mResources.u, mResources.t, mResources.s, mResources.w, mResources.gi, mResources.gj};
      this.cm = 0;
      this.co = new int[]{43520, 14743570, 14155776};
      this.cp = 0;
      this.cq = null;
      this.ct = 140;
      this.cu = -1;
      this.cw = 0;
      this.cx = 0;
      this.combineSuccess = -1;
      this.db = true;
      this.dc = false;
      this.ay = true;
      this.dm = 0;
      this.dn = false;
      this.a();
      this.cmdClose = new Command("", this, 1003, (Object)null);
      this.cmdClose.g = mSystem.load("/mainImage/myTexture2dbtX.png");
      this.cmdClose.p = true;
      this.bB = null;
   }

   public void a() {
      this.bZ = GameCanvas.s + this.cmxMap;
      this.ca = GameCanvas.t + this.cmxLim;
      this.aW = new int[this.tabName.length];

      for(int var1 = 0; var1 < this.aW.length; ++var1) {
         this.aW[var1] = -1;
      }

   }

   private static int G() {
      for(int var0 = 0; var0 < by[TileMap.planetID].length; ++var0) {
         if (TileMap.mapID == by[TileMap.planetID][var0]) {
            return bz[TileMap.planetID][var0];
         }
      }

      return -1;
   }

   private static int H() {
      for(int var0 = 0; var0 < by[TileMap.planetID].length; ++var0) {
         if (TileMap.mapID == by[TileMap.planetID][var0]) {
            return bA[TileMap.planetID][var0];
         }
      }

      return -1;
   }

   private static int I() {
      if (Char.myCharz().taskMaint == null) {
         return -1;
      } else {
         for(int var0 = 0; var0 < by[TileMap.planetID].length; ++var0) {
            if (GameScr.ac[Char.myCharz().taskMaint.index] == by[TileMap.planetID][var0]) {
               return bz[TileMap.planetID][var0];
            }
         }

         return -1;
      }
   }

   private static int J() {
      if (Char.myCharz().taskMaint == null) {
         return -1;
      } else {
         for(int var0 = 0; var0 < by[TileMap.planetID].length; ++var0) {
            if (GameScr.ac[Char.myCharz().taskMaint.index] == by[TileMap.planetID][var0]) {
               return bA[TileMap.planetID][var0];
            }
         }

         return -1;
      }
   }

   public void setType(int var1) {
      this.typeShop = -1;
      this.W = WIDTH_PANEL;
      this.H = GameCanvas.h;
      this.X = 0;
      this.Y = 0;
      this.ITEM_HEIGHT = 24;
      this.bG = var1;
      if (var1 == 0) {
         this.xScroll = 2;
         this.yScroll = 80;
         this.wScroll = this.W - 4;
         this.hScroll = this.H - 96;
         this.cmx = this.wScroll;
         this.cmtoX = 0;
         this.X = 0;
      } else if (var1 == 1) {
         this.wScroll = this.W - 4;
         this.xScroll = GameCanvas.w - this.wScroll;
         this.yScroll = 80;
         this.hScroll = this.H - 96;
         this.X = this.xScroll - 2;
         this.cmx = -(GameCanvas.w + this.W);
         this.cmtoX = GameCanvas.w - this.W;
      }

      this.TAB_W = this.W / 5 - 1;
      this.currentTabIndex = 0;
      this.currentTabName = this.tabName[this.type];
      if (this.currentTabName.length < 5) {
         this.TAB_W += 5;
      }

      this.B = this.xScroll + this.wScroll / 2 - this.currentTabName.length * this.TAB_W / 2;
      this.bo = new int[this.currentTabName.length];
      this.cmyLast = new int[this.currentTabName.length];

      for(var1 = 0; var1 < this.currentTabName.length; ++var1) {
         this.bo[var1] = GameCanvas.isTouch ? -1 : 0;
      }

      if (this.aW[this.type] != -1) {
         this.currentTabIndex = this.aW[this.type];
      }

      if (this.currentTabIndex < 0) {
         this.currentTabIndex = 0;
      }

      if (this.currentTabIndex > this.currentTabName.length - 1) {
         this.currentTabIndex = this.currentTabName.length - 1;
      }

      this.ch = null;
   }

   public void setTypeMapTrans() {
      this.type = 14;
      this.setType(0);
      this.ITEM_HEIGHT = 24;
      this.currentListLength = this.mapNames.length;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      this.cmy = this.cmtoY = 0;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.cmx = this.cmtoX = 0;
   }

   private void K() {
      GameScr.gI();
      if (!GameScr.f() && ar) {
         if (Hint.a(2, 0)) {
            Hint.f = true;
            GameScr.info1.addInfo(mResources.cp, 0);
         }

         if (Hint.a(3, 0)) {
            Hint.h = true;
         }

         this.type = 4;
         this.currentTabName = this.tabName[this.type];
         this.B = this.xScroll + this.wScroll / 2 - this.currentTabName.length * this.TAB_W / 2;
         this.cmx = this.cmtoX = 0;
         if (ar) {
            if (TileMap.s != TileMap.planetID) {
               Res.outz("LOAD TAM HINH");
               if (mGraphics.zoomLevel == 1) {
                  SmallImage.b = null;
                  GameScr.bs = false;
                  System.gc();
               }

               imgMap = mSystem.loadImageRMS("/img/map" + TileMap.planetID + ".png");
               TileMap.s = TileMap.planetID;
            }

            this.cmxMap = G() - this.wScroll / 2;
            this.cmxLim = H() + this.yScroll - (this.yScroll + this.hScroll / 2);
            this.bW = this.cmxMap;
            this.bX = this.cmxLim;
            this.xc1 = 250 - this.wScroll;
            this.cmyMap = 220 - this.hScroll;
            if (this.xc1 < 0) {
               this.xc1 = 0;
            }

            if (this.cmyMap < 0) {
               this.cmyMap = 0;
            }

            for(int var2 = 0; var2 < by[TileMap.planetID].length; ++var2) {
               if (TileMap.mapID == by[TileMap.planetID][var2]) {
                  this.cA = bz[TileMap.planetID][var2] + this.xScroll;
                  this.cB = bA[TileMap.planetID][var2] + this.yScroll + 5;
                  break;
               }
            }

            this.cy = G() + this.xScroll;
            this.cz = H() + this.yScroll;
            I();
            J();
         }
      }

   }

   public void setTypeArchivement() {
      this.currentListLength = Char.myCharz().arrArchive.length;
      this.setType(0);
      this.type = 9;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = 0;
      }

      this.selected = GameCanvas.isTouch ? -1 : 0;
   }

   public void d() {
      this.type = 17;
      this.setType(1);
      this.e();
      this.typeShop = 2;
      this.currentTabIndex = 0;
   }

   public void e() {
      this.ITEM_HEIGHT = 24;
      this.currentListLength = Char.myCharz().arrItemShop[4].length;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.selected = GameCanvas.isTouch ? -1 : 0;
   }

   public void setTypeBodyOnly() {
      this.type = 7;
      this.setType(1);
      this.setTabInventory(true);
      this.currentTabIndex = 0;
   }

   public void a(InfoItem var1) {
      this.bF.insertElementAt(var1, 0);
      if (this.bF.size() > 20) {
         this.bF.removeElementAt(this.bF.size() - 1);
      }

   }

   public void g() {
      this.ITEM_HEIGHT = 24;
      this.currentListLength = this.R.size();
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.selected = GameCanvas.isTouch ? -1 : 0;
   }

   public void h() {
      this.type = 18;
      this.setType(0);
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.currentListLength = this.vFlag.size();
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      if (this.selected > this.currentListLength - 1) {
         this.selected = this.currentListLength - 1;
      }

      this.cmx = this.cmtoX = 0;
   }

   public void a(Char var1) {
      this.type = 10;
      this.setType(0);
      this.g();
      this.charMenu = var1;
   }

   public void setTypeFriend() {
      this.type = 11;
      this.setType(0);
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.setTabFriend();
   }

   public void setTypeEnemy() {
      this.type = 16;
      this.setType(0);
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.currentListLength = this.vEnemy.size();
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      if (this.selected > this.currentListLength - 1) {
         this.selected = this.currentListLength - 1;
      }

      this.cmx = this.cmtoX = 0;
   }

   public void setTypeTop(byte var1) {
      this.type = 15;
      this.setType(0);
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.currentListLength = this.vTop.size();
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      if (this.selected > this.currentListLength - 1) {
         this.selected = this.currentListLength - 1;
      }

      this.cmx = this.cmtoX = 0;
      this.bH = var1 != 0;
   }

   public void setTabFriend() {
      this.currentListLength = this.vFriend.size();
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      if (this.selected > this.currentListLength - 1) {
         this.selected = this.currentListLength - 1;
      }

      this.cmx = this.cmtoX = 0;
   }

   public void l() {
      this.type = 8;
      this.setType(0);
      this.ITEM_HEIGHT = 24;
      this.x();
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.currentTabIndex = 0;
   }

   public void a(int var1) {
      this.type = 1;
      this.setType(0);
      this.y();
      this.currentTabIndex = 0;
      this.typeShop = var1;
   }

   public void m() {
      this.type = 2;
      if (GameCanvas.w > 2 * WIDTH_PANEL) {
         bb = new String[][]{mResources.cd};
      } else {
         bb = new String[][]{mResources.cd, mResources.ce};
      }

      this.tabName[2] = bb;
      this.setType(0);
      if (this.currentTabIndex == 0) {
         this.T();
      }

      if (this.currentTabIndex == 1) {
         this.setTabInventory(true);
      }

      if (GameCanvas.w > 2 * WIDTH_PANEL) {
         (GameCanvas.panel2 = new Panel()).tabName[7] = new String[][]{{""}};
         GameCanvas.panel2.setTypeBodyOnly();
         GameCanvas.panel2.show();
      }

   }

   public void setTypeCombine() {
      this.type = 12;
      if (GameCanvas.w > 2 * WIDTH_PANEL) {
         bc = new String[][]{mResources.cf};
      } else {
         bc = new String[][]{mResources.cf, mResources.ce};
      }

      this.tabName[this.type] = bc;
      this.setType(0);
      if (this.currentTabIndex == 0) {
         this.setTabCombine();
      }

      if (this.currentTabIndex == 1) {
         this.setTabInventory(true);
      }

      if (GameCanvas.w > 2 * WIDTH_PANEL) {
         (GameCanvas.panel2 = new Panel()).tabName[7] = new String[][]{{""}};
         GameCanvas.panel2.setTypeBodyOnly();
         GameCanvas.panel2.show();
      }

      this.combineSuccess = -1;
      this.ay = true;
   }

   public void setTabCombine() {
      this.currentListLength = this.vItemCombine.size() + 1;
      this.ITEM_HEIGHT = 24;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 9;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.selected = GameCanvas.isTouch ? -1 : 0;
   }

   private void L() {
      this.type = 22;
      this.setType(0);
      this.currentListLength = ba.length;
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.cmx = this.cmtoX = 0;
   }

   public void setTypePetMain() {
      this.type = 21;
      if (GameCanvas.panel2 != null) {
         bg = mResources.aP;
      } else {
         bg = mResources.aO;
      }

      this.tabName[21] = bg;
      if (Char.myCharz().cgender == 1) {
         this.cl = new String[]{mResources.u, mResources.t, mResources.s, mResources.w, mResources.gi, mResources.gj};
      } else {
         this.cl = new String[]{mResources.u, mResources.t, mResources.s, mResources.w, mResources.gi};
      }

      this.setType(2);
      if (this.currentTabIndex == 0) {
         this.U();
      }

      if (this.currentTabIndex == 1) {
         this.P();
      }

      if (this.currentTabIndex == 2) {
         this.setTabInventory(true);
      }

   }

   public void setTypeMain() {
      this.type = 0;
      this.setType(0);
      if (this.currentTabIndex == 1) {
         this.setTabInventory(true);
      }

      if (this.currentTabIndex == 2) {
         this.setTabSkill();
      }

      if (this.currentTabIndex == 3) {
         if (this.mainTabName.length == 4) {
            this.setTabTool();
         } else {
            this.setTabClans();
         }
      }

      if (this.currentTabIndex == 4) {
         this.setTabTool();
      }

   }

   public void setTypeZone() {
      this.type = 3;
      this.setType(0);
      this.S();
      this.cmx = this.cmtoX = 0;
   }

   private void b(Item var1) {
      this.CP = new ChatPopup();
      String var3 = "";
      if (var1.template.gender != Char.myCharz().cgender) {
         if (var1.template.gender == 0) {
            var3 = var3 + "\n|7|1|" + mResources.cq;
         } else if (var1.template.gender == 1) {
            var3 = var3 + "\n|7|1|" + mResources.cr;
         } else if (var1.template.gender == 2) {
            var3 = var3 + "\n|7|1|" + mResources.cs;
         }
      }

      String var2 = "";
      if (var1.itemOption != null) {
         for(int var4 = 0; var4 < var1.itemOption.length; ++var4) {
            if (var1.itemOption[var4].optionTemplate.id == 72) {
               var2 = " [+" + var1.itemOption[var4].param + "]";
            }
         }
      }

      boolean var6 = false;
      int var5;
      if (var1.itemOption != null) {
         for(var5 = 0; var5 < var1.itemOption.length; ++var5) {
            if (var1.itemOption[var5].optionTemplate.id == 41) {
               var6 = true;
               if (var1.itemOption[var5].param == 1) {
                  var3 = var3 + "|0|1|" + var1.template.name + var2;
               }

               if (var1.itemOption[var5].param == 2) {
                  var3 = var3 + "|2|1|" + var1.template.name + var2;
               }

               if (var1.itemOption[var5].param == 3) {
                  var3 = var3 + "|8|1|" + var1.template.name + var2;
               }

               if (var1.itemOption[var5].param == 4) {
                  var3 = var3 + "|7|1|" + var1.template.name + var2;
               }
            }
         }
      }

      if (!var6) {
         var3 = var3 + "|0|1|" + var1.template.name + var2;
      }

      if (var1.itemOption != null) {
         for(var5 = 0; var5 < var1.itemOption.length; ++var5) {
            if (var1.itemOption[var5].optionTemplate.name.startsWith("$")) {
               var2 = NinjaUtil.replace(var1.itemOption[var5].optionTemplate.name, "$", "");
               if (var1.itemOption[var5].param == 1) {
                  var3 = var3 + "\n|1|1|" + var2;
               }

               if (var1.itemOption[var5].param == 0) {
                  var3 = var3 + "\n|0|1|" + var2;
               }
            } else if (!(var2 = var1.itemOption[var5].getOptionString()).equals("") && var1.itemOption[var5].optionTemplate.id != 72) {
               if (var1.itemOption[var5].optionTemplate.id == 102) {
                  this.CP.o = (byte)var1.itemOption[var5].param;
                  Res.outz("STAR SLOT= " + this.CP.o);
               } else if (var1.itemOption[var5].optionTemplate.id == 107) {
                  this.CP.p = (byte)var1.itemOption[var5].param;
                  Res.outz("STAR SLOT= " + this.CP.p);
               } else {
                  var3 = var3 + "\n|1|1|" + var2;
               }
            }
         }
      }

      if (this.bB.template.strRequire > 1) {
         String var7 = mResources.pow_request + ": " + this.bB.template.strRequire;
         if ((long)this.bB.template.strRequire > Char.myCharz().cPower) {
            var3 = var3 + "\n|3|1|" + var7;
            var3 = var3 + "\n|3|1|" + mResources.cu + ": " + Char.myCharz().cPower;
         } else {
            var3 = var3 + "\n|6|1|" + var7;
         }
      } else {
         var3 = var3 + "\n|6|1|";
      }

      this.bB.compare = this.getCompare(this.bB);
      var3 = var3 + "\n--";
      var3 = var3 + "\n|6|" + var1.template.description;
      if (!var1.z.equals("")) {
         if (!var1.template.description.equals("")) {
            var3 = var3 + "\n--";
         }

         var3 = var3 + "\n|2|" + var1.z;
      }

      if (this.CP.p > 0) {
         var3 = var3 + "\n\n";
      }

      this.a(this.CP, var3);
      this.idIcon = var1.template.iconID;
      this.bK = null;
      this.cG = null;
   }

   private void a(ChatPopup var1, String var2) {
      var1.t = false;
      var1.a = 180;
      var1.e = 3 + this.X - (this.X == 0 ? 0 : Res.g(var1.a - this.W) + 8);
      var1.d = mFont.tahoma_7_red.splitFontArray(var2, var1.a - 10);
      var1.b = 10000000;
      var1.i = null;
      var1.c = 7;
      var1.g = 15 - var1.c + var1.d.length * 12 + 10;
      if (var1.g > GameCanvas.h - 80) {
         var1.g = GameCanvas.h - 80;
         var1.h = var1.d.length * 12 - var1.g + 17;
         if (var1.h < 0) {
            var1.h = 0;
         }

         ChatPopup.u = 0;
         var1.t = true;
      }

      for(var1.f = GameCanvas.menu.d - var1.g; var1.f < 10; ++GameCanvas.menu.d) {
         ++var1.f;
      }

      var1.s = 10;
   }

   private void a(ClanMessage var1) {
      this.CP = new ChatPopup();
      String var2 = "|0|" + var1.playerName;
      var2 = var2 + "\n|1|" + Member.a(var1.h);

      int var3;
      for(var3 = 0; var3 < this.myMember.size(); ++var3) {
         Member var4 = (Member)this.myMember.elementAt(var3);
         if (var1.playerId == var4.ID) {
            var2 = var2 + "\n|5|" + mResources.cR + ": " + var4.l;
            var2 = var2 + "\n|5|" + mResources.cS + ": " + var4.k;
            var2 = var2 + "\n|4|" + mResources.cU + ": " + var4.i + mResources.cX;
            var2 = var2 + "\n|4|" + mResources.cV + ": " + var4.j + mResources.cX;
            this.bK = new int[]{var4.b, var4.d, var4.e};
            break;
         }
      }

      var2 = var2 + "\n--";

      for(var3 = 0; var3 < var1.f.length; ++var3) {
         var2 = var2 + "\n" + var1.f[var3];
      }

      if (var1.type == 1) {
         var2 = var2 + "\n|6|" + mResources.cY + " " + var1.recieve + "/" + var1.maxCap;
      }

      this.a(this.CP, var2);
      this.cG = null;
   }

   private void a(Member var1) {
      String var2 = "|0|1|" + var1.f;
      String var3 = "\n|2|1|";
      if (var1.g == 0) {
         var3 = "\n|7|1|";
      }

      if (var1.g == 1) {
         var3 = "\n|1|1|";
      }

      if (var1.g == 2) {
         var3 = "\n|0|1|";
      }

      var2 = var2 + var3 + Member.a(var1.g);
      var2 = var2 + "\n|2|1|" + mResources.power + ": " + var1.h;
      var2 = var2 + "\n--";
      var2 = var2 + "\n|5|" + mResources.cR + ": " + var1.l;
      var2 = var2 + "\n|5|" + mResources.cS + ": " + var1.k;
      var2 = var2 + "\n|4|" + mResources.cU + ": " + var1.i + mResources.cX;
      var2 = var2 + "\n|4|" + mResources.cV + ": " + var1.j + mResources.cX;
      var2 = var2 + "\n|6|" + mResources.da + ": " + var1.m;
      this.CP = new ChatPopup();
      this.a(this.CP, var2);
      this.bK = new int[]{var1.b, var1.d, var1.e};
      this.bB = null;
      this.cG = null;
   }

   private void a(Clan var1) {
      try {
         String var2 = "|0|" + var1.c;
         String[] var3 = mFont.tahoma_7_green.splitFontArray(var1.d, this.wScroll - 60);

         for(int var4 = 0; var4 < var3.length; ++var4) {
            var2 = var2 + "\n|2|" + var3[var4];
         }

         var2 = var2 + "\n--";
         var2 = var2 + "\n|7|" + mResources.db + ": " + var1.i;
         var2 = var2 + "\n|1|" + mResources.dd + ": " + var1.f;
         var2 = var2 + "\n|4|" + mResources.de + ": " + var1.g + "/" + var1.h;
         var2 = var2 + "\n|4|" + mResources.dn + ": " + var1.j;
         var2 = var2 + "\n|4|" + mResources._do + ": " + NinjaUtil.a(var1.e);
         this.CP = new ChatPopup();
         this.a(this.CP, var2);
         this.idIcon = ClanImage.getClanImage((short)var1.b).idImage[0];
         this.bB = null;
      } catch (Exception var5) {
         var5.printStackTrace();
      }

   }

   private void a(SkillTemplate var1, Skill var2, Skill var3) {
      String var4 = "|0|" + var1.name;

      for(int var5 = 0; var5 < var1.description.length; ++var5) {
         var4 = var4 + "\n|4|" + var1.description[var5];
      }

      var4 = var4 + "\n--";
      if (var2 != null) {
         var4 = var4 + "\n|2|" + mResources.fa + ": " + var2.point;
         var4 = var4 + "\n|5|" + NinjaUtil.replace(var1.damInfo, "#", String.valueOf(var2.k));
         var4 = var4 + "\n|5|" + mResources.fb + var2.manaUse + (var1.manaUseType == 1 ? "%" : "");
         var4 = var4 + "\n|5|" + mResources.fc + ": " + var2.a() + "s";
         var4 = var4 + "\n--";
         if (var2.point == var1.maxPoint) {
            var4 = var4 + "\n|0|" + mResources.fd;
         } else {
            if (!var2.template.isSkillSpec()) {
               var4 = var4 + "\n|1|" + mResources.fe + Res.a(var3.d) + " " + mResources.ff;
            }

            var4 = var4 + "\n|4|" + NinjaUtil.replace(var1.damInfo, "#", String.valueOf(var3.k));
         }
      } else {
         var4 = var4 + "\n|2|" + mResources.fg;
         var4 = var4 + "\n|1|" + mResources.fh + Res.a(var3.d) + " " + mResources.ff;
         var4 = var4 + "\n|4|" + NinjaUtil.replace(var1.damInfo, "#", String.valueOf(var3.k));
         var4 = var4 + "\n|4|" + mResources.fb + var3.manaUse + (var1.manaUseType == 1 ? "%" : "");
         var4 = var4 + "\n|4|" + mResources.fc + ": " + var3.a() + "s";
      }

      this.bB = null;
      this.bK = null;
      this.cG = null;
      this.CP = new ChatPopup();
      this.a(this.CP, var4);
      this.idIcon = 0;
   }

   public void show() {
      if (GameCanvas.isTouch) {
         this.cmdClose.x = 156;
         this.cmdClose.y = 3;
      } else {
         this.cmdClose.x = GameCanvas.w - 19;
         this.cmdClose.y = GameCanvas.h - 19;
      }

      this.cmdClose.isPlaySoundButton = false;
      ChatPopup.currChatPopup = null;
      InfoDlg.hide();
      this.timeShow = 20;
      this.isShow = true;
      this.isClose = false;
      SoundMn.gI();
      if (this.isTypeShop()) {
         Char.myCharz().setPartOld();
      }

   }

   public void t() {
      if (this.chatTField != null && this.chatTField.isShow) {
         if (this.chatTField.d != null && (GameCanvas.keyPressed[12] || mScreen.a(this.chatTField.d)) && this.chatTField.d != null) {
            this.chatTField.d.performAction();
         }

         if (this.chatTField.e != null && (GameCanvas.keyPressed[13] || mScreen.a(this.chatTField.e)) && this.chatTField.e != null) {
            this.chatTField.e.performAction();
         }

         if (this.chatTField.center != null && (GameCanvas.keyPressed[5] || mScreen.a(this.chatTField.center)) && this.chatTField.center != null) {
            this.chatTField.center.performAction();
         }

         if (this.chatTField.isShow && GameCanvas.keyAsciiPress != 0) {
            this.chatTField.keyPressed(GameCanvas.keyAsciiPress);
            GameCanvas.keyAsciiPress = 0;
         }

         GameCanvas.clearKeyHold();
         GameCanvas.clearKeyPressed();
      }

   }

   public void u() {
      if ((this.chatTField == null || !this.chatTField.isShow) && GameCanvas.panel.ay && !InfoDlg.a) {
         if (this.tabIcon != null && this.tabIcon.k) {
            TabClanIcon var7;
            if ((var7 = this.tabIcon).c != null && (GameCanvas.keyPressed[12] || mScreen.a(var7.c))) {
               var7.c.performAction();
            }

            if (var7.d != null && (GameCanvas.keyPressed[13] || mScreen.a(var7.d))) {
               var7.d.performAction();
            }

            if (!var7.l) {
               if (TabClanIcon.f == null) {
                  return;
               }

               if (GameCanvas.isTouch) {
                  TabClanIcon.f.a();
                  var7.n = TabClanIcon.f.n;
               }

               if (GameCanvas.keyPressed[2]) {
                  GameCanvas.keyPressed[2] = false;
                  --var7.n;
                  if (var7.n < 0) {
                     var7.n = var7.e - 1;
                  }

                  TabClanIcon.f.a(var7.n * TabClanIcon.f.o);
               }

               if (GameCanvas.keyPressed[8]) {
                  GameCanvas.keyPressed[8] = false;
                  ++var7.n;
                  if (var7.n > var7.e - 1) {
                     var7.n = 0;
                  }

                  TabClanIcon.f.a(var7.n * TabClanIcon.f.o);
               }

               if (var7.n != -1) {
                  var7.o = var7.n;
               }
            }

            GameCanvas.clearKeyHold();
            GameCanvas.clearKeyPressed();
         } else if (!this.isClose && this.isShow) {
            if (this.cmdClose.isPointerPressInside()) {
               this.cmdClose.performAction();
            } else {
               if (GameCanvas.keyPressed[13]) {
                  if (this.type != 4) {
                     this.hide();
                     return;
                  }

                  this.setTypeMain();
                  this.cmx = this.cmtoX = 0;
               }

               if (GameCanvas.keyPressed[12] || GameCanvas.keyPressed[5]) {
                  if (this.aV.e > 0) {
                     this.perform(this.aV.e, this.aV.n);
                  } else {
                     this.bU = 2;
                  }
               }

               if (this.equals(GameCanvas.panel) && GameCanvas.panel2 == null && GameCanvas.isPointerJustRelease && !GameCanvas.b(this.X, 0, this.W, this.H) && !this.bS) {
                  this.hide();
               } else {
                  int var2;
                  int var3;
                  if (!this.bO) {
                     Panel var1 = this;
                     if ((this.ch == null || !this.ch.m) && !this.bS) {
                        boolean var10000;
                        label511: {
                           var2 = this.currentTabIndex;
                           if (this.dm > 0) {
                              if (this.currentTabName.length > 1) {
                                 if (this.selected == 0) {
                                    var10000 = true;
                                    break label511;
                                 }
                              } else if (this.selected >= 0) {
                                 var10000 = true;
                                 break label511;
                              }
                           }

                           var10000 = false;
                        }

                        if (!var10000) {
                           if (GameCanvas.keyPressed[6]) {
                              if (this.aw()) {
                                 if (this.selected >= 0) {
                                    this.ax();
                                 } else {
                                    ++this.currentTabIndex;
                                    if (this.currentTabIndex >= this.currentTabName.length) {
                                       if (GameCanvas.panel2 != null) {
                                          this.currentTabIndex = this.currentTabName.length - 1;
                                          GameCanvas.W = true;
                                       } else {
                                          this.currentTabIndex = 0;
                                       }
                                    }

                                    this.selected = this.bo[this.currentTabIndex];
                                    this.aW[this.type] = this.currentTabIndex;
                                 }
                              } else {
                                 ++this.currentTabIndex;
                                 if (this.currentTabIndex >= this.currentTabName.length) {
                                    if (GameCanvas.panel2 != null) {
                                       this.currentTabIndex = this.currentTabName.length - 1;
                                       GameCanvas.W = true;
                                    } else {
                                       this.currentTabIndex = 0;
                                    }
                                 }

                                 this.selected = this.bo[this.currentTabIndex];
                                 this.aW[this.type] = this.currentTabIndex;
                              }
                           }

                           if (GameCanvas.keyPressed[4]) {
                              --this.currentTabIndex;
                              if (this.currentTabIndex < 0) {
                                 this.currentTabIndex = this.currentTabName.length - 1;
                              }

                              if (GameCanvas.W) {
                                 GameCanvas.W = false;
                              }

                              this.selected = this.bo[this.currentTabIndex];
                              this.aW[this.type] = this.currentTabIndex;
                           }
                        }

                        this.ce = -1;

                        for(var3 = 0; var3 < var1.currentTabName.length; ++var3) {
                           if (GameCanvas.b(var1.B + var3 * var1.TAB_W, 52, var1.TAB_W - 1, 25)) {
                              var1.ce = var3;
                              if (GameCanvas.isPointerJustRelease) {
                                 var1.currentTabIndex = var3;
                                 var1.aW[var1.type] = var3;
                                 GameCanvas.isPointerJustRelease = false;
                                 var1.selected = var1.bo[var1.currentTabIndex];
                                 if (var2 == var1.currentTabIndex && var1.bV == 0) {
                                    var1.cmtoY = 0;
                                    var1.selected = GameCanvas.isTouch ? -1 : 0;
                                 }
                                 break;
                              }
                           }
                        }

                        if (var2 != var1.currentTabIndex) {
                           var1.dm = 0;
                           SoundMn.gI();
                           switch (var1.type) {
                              case 0:
                                 if (var1.currentTabIndex == 0) {
                                    var1.cmxMapLim = 0;
                                 }

                                 if (var1.currentTabIndex == 1) {
                                    var1.setTabInventory(true);
                                 }

                                 if (var1.currentTabIndex == 2) {
                                    var1.setTabSkill();
                                 }

                                 if (var1.currentTabIndex == 3) {
                                    if (var1.mainTabName.length > 4) {
                                       var1.setTabClans();
                                    } else {
                                       var1.setTabTool();
                                    }
                                 }

                                 if (var1.currentTabIndex == 4) {
                                    var1.setTabTool();
                                 }
                                 break;
                              case 1:
                                 var1.y();
                                 break;
                              case 2:
                                 if (var1.currentTabIndex == 0) {
                                    var1.T();
                                 }

                                 if (var1.currentTabIndex == 1) {
                                    var1.setTabInventory(true);
                                 }
                                 break;
                              case 3:
                                 var1.S();
                              case 4:
                              case 5:
                              case 6:
                              case 7:
                              case 8:
                              case 9:
                              case 10:
                              case 11:
                              case 14:
                              case 15:
                              case 16:
                              case 17:
                              case 18:
                              case 19:
                              case 20:
                              case 22:
                              case 23:
                              case 24:
                              default:
                                 break;
                              case 12:
                                 if (var1.currentTabIndex == 0) {
                                    var1.setTabCombine();
                                 }

                                 if (var1.currentTabIndex == 1) {
                                    var1.setTabInventory(true);
                                 }
                                 break;
                              case 13:
                                 if (var1.currentTabIndex == 0) {
                                    if (var1.equals(GameCanvas.panel)) {
                                       var1.setTabInventory(true);
                                    } else if (var1.equals(GameCanvas.panel2)) {
                                       var1.setTabGiaoDich(false);
                                    }
                                 }

                                 if (var1.currentTabIndex == 1) {
                                    var1.setTabGiaoDich(true);
                                 }

                                 if (var1.currentTabIndex == 2) {
                                    var1.setTabGiaoDich(false);
                                 }
                                 break;
                              case 21:
                                 if (var1.currentTabIndex == 0) {
                                    var1.U();
                                 }

                                 if (var1.currentTabIndex == 1) {
                                    var1.P();
                                 }

                                 if (var1.currentTabIndex == 2) {
                                    var1.setTabInventory(true);
                                 }
                                 break;
                              case 25:
                                 var1.av();
                           }

                           var1.selected = var1.bo[var1.currentTabIndex];
                        }
                     }
                  }

                  int var4;
                  switch (this.type) {
                     case 0:
                        if (this.currentTabIndex == 0) {
                           if (GameCanvas.keyHold[2]) {
                              this.cmxMapLim -= 5;
                           }

                           if (GameCanvas.keyHold[8]) {
                              this.cmxMapLim += 5;
                           }

                           if (this.cmxMapLim < 0) {
                              this.cmxMapLim = 0;
                           }

                           if ((var2 = this.cv * 12 - (this.hScroll - 60)) < 0) {
                              var2 = 0;
                           }

                           if (this.cmxMapLim > var2) {
                              this.cmxMapLim = var2;
                           }

                           if (this.ch != null) {
                              if (!GameCanvas.isTouch) {
                                 this.ch.d = this.cmxMapLim;
                              }

                              this.ch.a();
                           }

                           var3 = this.xScroll + this.wScroll / 2 - 35;
                           var4 = GameCanvas.h > 300 ? 20 : 15;
                           var2 = this.yScroll + this.hScroll - var4 - 15;
                           var4 = GameCanvas.o;
                           int var5 = GameCanvas.p;
                           this.cc = -1;
                           if (ar) {
                              GameScr.gI();
                              if (!GameScr.e() && var4 >= var3 && var4 <= var3 + 70 && var5 >= var2 && var5 <= var2 + 30 && (this.ch == null || !this.ch.m)) {
                                 this.cc = 1;
                                 if (GameCanvas.isPointerJustRelease) {
                                    SoundMn.gI();
                                    this.bU = 2;
                                    GameCanvas.clearAllPointerEvent();
                                 }
                              }
                           }

                           GameCanvas.clearKeyPressed();
                           return;
                        }

                        if (this.currentTabIndex == 1) {
                           this.ay();
                        }

                        if (this.currentTabIndex == 2) {
                           this.O();
                        }

                        if (this.currentTabIndex == 3) {
                           if (this.mainTabName.length == 4) {
                              this.O();
                           } else {
                              this.O();
                              if (this.aY != null) {
                                 if (GameCanvas.keyPressed[4]) {
                                    this.bD = this.X();
                                    --this.bM;
                                    if (this.selected == 0 && this.bM < 0) {
                                       this.bM = this.aY.length - 1;
                                    }

                                    if (this.selected > 1 && this.isMessage && this.bD.k != null && this.bM < 0) {
                                       this.bM = this.bD.k.length - 1;
                                    }
                                 } else if (GameCanvas.keyPressed[6]) {
                                    this.bD = this.X();
                                    ++this.bM;
                                    if (this.selected == 0 && this.bM > this.aY.length - 1) {
                                       this.bM = 0;
                                    }

                                    if (this.selected > 1 && this.isMessage && this.bD.k != null && this.bM > this.bD.k.length - 1) {
                                       this.bM = 0;
                                    }
                                 }
                              }
                           }
                        }

                        if (this.currentTabIndex != 4) {
                           break;
                        }
                     case 20:
                        this.O();
                        break;
                     case 1:
                     case 17:
                     case 25:
                        if (this.currentTabIndex < this.currentTabName.length - (GameCanvas.panel2 != null ? 0 : 1) && this.type != 17) {
                           this.O();
                        } else if (this.typeShop == 0) {
                           this.ay();
                        } else {
                           this.O();
                        }
                        break;
                     case 2:
                        this.ay();
                        break;
                     case 3:
                     case 26:
                        this.O();
                        break;
                     case 4:
                        if (GameCanvas.keyHold[2]) {
                           this.cB -= 5;
                           this.cmxLim = this.cB - (this.yScroll + this.hScroll / 2);
                           if (this.cB < this.yScroll) {
                              this.cB = this.yScroll;
                           }
                        }

                        if (GameCanvas.keyHold[8]) {
                           this.cB += 5;
                           this.cmxLim = this.cB - (this.yScroll + this.hScroll / 2);
                           if (this.cB > this.yScroll + 200) {
                              this.cB = this.yScroll + 200;
                           }
                        }

                        if (GameCanvas.keyHold[4]) {
                           this.cA -= 5;
                           this.cmxMap = this.cA - this.wScroll / 2;
                           if (this.cA < 16) {
                              this.cA = 16;
                           }
                        }

                        if (GameCanvas.keyHold[6]) {
                           this.cA += 5;
                           this.cmxMap = this.cA - this.wScroll / 2;
                           if (this.cA > 250) {
                              this.cA = 250;
                           }
                        }

                        if (GameCanvas.isPointerDown) {
                           this.bS = true;
                           if (!this.bY) {
                              this.bW = this.cmxMap;
                              this.bX = this.cmxLim;
                              this.bY = true;
                           }

                           this.cmxMap = this.bW + (GameCanvas.s - GameCanvas.o);
                           this.cmxLim = this.bX + (GameCanvas.t - GameCanvas.p);
                        }

                        if (GameCanvas.isPointerJustRelease) {
                           this.bY = false;
                           GameCanvas.s = GameCanvas.o;
                           GameCanvas.t = GameCanvas.p;
                           this.bZ = GameCanvas.s + this.cmxMap;
                           this.ca = GameCanvas.t + this.cmxLim;
                        }

                        if (GameCanvas.isPointerClick) {
                           this.bS = false;
                        }

                        if (this.cmxMap < 0) {
                           this.cmxMap = 0;
                        }

                        if (this.cmxMap > this.xc1) {
                           this.cmxMap = this.xc1;
                        }

                        if (this.cmxLim < 0) {
                           this.cmxLim = 0;
                        }

                        if (this.cmxLim > this.cmyMap) {
                           this.cmxLim = this.cmyMap;
                        }

                        GameCanvas.clearKeyPressed();
                        return;
                     case 5:
                     case 6:
                     case 22:
                     default:
                        break;
                     case 7:
                        this.ay();
                        break;
                     case 8:
                        this.O();
                        break;
                     case 9:
                        this.O();
                        break;
                     case 10:
                        this.O();
                        break;
                     case 11:
                     case 16:
                        this.O();
                        break;
                     case 12:
                        if (this.currentTabIndex == 0) {
                           this.O();
                           this.cb = -1;
                           if (this.selected == this.vItemCombine.size() && GameCanvas.isPointerClick) {
                              GameCanvas.isPointerClick = false;
                              this.cb = 1;
                           }
                        }

                        if (this.currentTabIndex == 1) {
                           this.O();
                        }
                        break;
                     case 13:
                        if (this.currentTabIndex == 0) {
                           if (this.equals(GameCanvas.panel)) {
                              this.ay();
                           }

                           if (this.equals(GameCanvas.panel2)) {
                              this.O();
                           }
                        }

                        if (this.currentTabIndex == 1 || this.currentTabIndex == 2) {
                           this.O();
                        }
                        break;
                     case 14:
                        this.O();
                        break;
                     case 15:
                        this.O();
                        break;
                     case 18:
                        this.O();
                        break;
                     case 19:
                        this.O();
                        break;
                     case 21:
                        if (this.currentTabIndex == 0) {
                           this.O();
                        }

                        if (this.currentTabIndex == 1) {
                           this.O();
                        }

                        if (this.currentTabIndex == 2) {
                           this.O();
                        }
                        break;
                     case 23:
                     case 24:
                        this.O();
                        break;
                     case 27:
                        this.O();
                  }

                  GameCanvas.clearKeyHold();

                  for(var4 = 0; var4 < GameCanvas.keyPressed.length; ++var4) {
                     GameCanvas.keyPressed[var4] = false;
                  }
               }
            }
         }
      }

   }

   public void setTabGiaoDich(boolean var1) {
      this.currentListLength = var1 ? this.vMyGD.size() + 3 : this.vFriendGD.size() + 3;
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

   }

   public void setTypeGiaoDich(Char var1) {
      this.type = 13;
      this.tabName[this.type] = bf;
      this.aS = false;
      this.aR = false;
      this.isFriendLock = false;
      this.vMyGD.removeAllElements();
      this.vFriendGD.removeAllElements();
      this.aQ = 0;
      this.friendMoneyGD = 0;
      if (GameCanvas.w > 2 * WIDTH_PANEL) {
         (GameCanvas.panel2 = new Panel()).type = 13;
         GameCanvas.panel2.tabName[this.type] = new String[][]{mResources.ci};
         GameCanvas.panel2.setType(1);
         GameCanvas.panel2.setTabGiaoDich(false);
         GameCanvas.panel.tabName[this.type] = new String[][]{mResources.ce, mResources.ch};
         GameCanvas.panel2.show();
         GameCanvas.panel2.charMenu = var1;
      }

      if (this.equals(GameCanvas.panel)) {
         this.setType(0);
      }

      if (this.currentTabIndex == 0) {
         this.setTabInventory(true);
      }

      if (this.currentTabIndex == 1) {
         this.setTabGiaoDich(true);
      }

      if (this.currentTabIndex == 2) {
         this.setTabGiaoDich(false);
      }

      this.charMenu = var1;
   }

   private void a(mGraphics var1, boolean var2) {
      var1.setColor(16711680);
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      MyVector var3 = var2 ? this.vMyGD : this.vFriendGD;

      for(int var4 = 0; var4 < this.currentListLength; ++var4) {
         int var5 = this.xScroll + 36;
         int var6 = this.yScroll + var4 * this.ITEM_HEIGHT;
         int var7 = this.wScroll - 36;
         int var8 = this.ITEM_HEIGHT - 1;
         int var9 = this.xScroll;
         int var10 = this.yScroll + var4 * this.ITEM_HEIGHT;
         int var11 = this.ITEM_HEIGHT - 1;
         if (var6 - this.cmy <= this.yScroll + this.hScroll && var6 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            if (var4 == this.currentListLength - 1) {
               if (var2) {
                  var1.setColor(15196114);
                  var1._fillRect(var9, var6, this.wScroll, var8);
                  if (!this.aR) {
                     if (!this.isFriendLock) {
                        mFont.tahoma_7_grey.drawString(var1, mResources.dT + mResources.dL, this.xScroll + this.wScroll / 2, var6 + var8 / 2 - 4, 2);
                     } else {
                        mFont.tahoma_7_grey.drawString(var1, mResources.dT + mResources.dN, this.xScroll + this.wScroll / 2, var6 + var8 / 2 - 4, 2);
                     }
                  } else if (this.isFriendLock) {
                     var1.setColor(15196114);
                     var1._fillRect(var9, var6, this.wScroll, var8);
                     var1.drawImage(var4 == this.selected ? GameScr.imgLbtn2 : GameScr.imgLbtnFocus2, this.xScroll + this.wScroll - 5, var6 + 2, StaticObj.TOP_RIGHT);
                     (var4 == this.selected ? mFont.tahoma_7b_green2 : mFont.tahoma_7b_dark).drawString(var1, mResources.dS, this.xScroll + this.wScroll - 22, var6 + 7, 2);
                     mFont.tahoma_7_grey.drawString(var1, mResources.dT + mResources.dN, this.xScroll + 5, var6 + var8 / 2 - 4, 0);
                  } else {
                     mFont.tahoma_7_grey.drawString(var1, mResources.dT + mResources.dL, this.xScroll + this.wScroll / 2, var6 + var8 / 2 - 4, 2);
                  }
               }
            } else if (var4 == this.currentListLength - 2) {
               if (var2) {
                  var1.setColor(15196114);
                  var1._fillRect(var9, var6, this.wScroll, var8);
                  if (!this.aS) {
                     if (!this.aR) {
                        var1.drawImage(var4 == this.selected ? GameScr.imgLbtn2 : GameScr.imgLbtnFocus2, this.xScroll + this.wScroll - 5, var6 + 2, StaticObj.TOP_RIGHT);
                        (var4 == this.selected ? mFont.tahoma_7b_green2 : mFont.tahoma_7b_dark).drawString(var1, mResources.dV, this.xScroll + this.wScroll - 22, var6 + 7, 2);
                        mFont.tahoma_7_grey.drawString(var1, mResources.dU + mResources.dL, this.xScroll + 5, var6 + var8 / 2 - 4, 0);
                     } else {
                        var1.drawImage(var4 == this.selected ? GameScr.imgLbtn2 : GameScr.imgLbtnFocus2, this.xScroll + this.wScroll - 5, var6 + 2, StaticObj.TOP_RIGHT);
                        (var4 == this.selected ? mFont.tahoma_7b_green2 : mFont.tahoma_7b_dark).drawString(var1, mResources.bu, this.xScroll + this.wScroll - 22, var6 + 7, 2);
                        mFont.tahoma_7_grey.drawString(var1, mResources.dU + mResources.dN, this.xScroll + 5, var6 + var8 / 2 - 4, 0);
                     }
                  }
               } else if (!this.isFriendLock) {
                  mFont.tahoma_7b_dark.drawString(var1, mResources.dM, this.xScroll + this.wScroll / 2, var6 + var8 / 2 - 4, 2);
               } else {
                  mFont.tahoma_7b_dark.drawString(var1, mResources.dO, this.xScroll + this.wScroll / 2, var6 + var8 / 2 - 4, 2);
               }
            } else {
               mGraphics var10000;
               int var10001;
               if (var4 == this.currentListLength - 3) {
                  if (this.aR) {
                     var10000 = var1;
                     var10001 = 13748667;
                  } else {
                     var10000 = var1;
                     var10001 = var4 == this.selected ? 16383818 : 15196114;
                  }

                  var10000.setColor(var10001);
                  var1._fillRect(var5, var6, var7, var8);
                  if (this.aR) {
                     var10000 = var1;
                     var10001 = 13748667;
                  } else {
                     var10000 = var1;
                     var10001 = var4 == this.selected ? 7300181 : 9993045;
                  }

                  var10000.setColor(var10001);
                  var1._fillRect(var9, var10, 34, var11);
                  var1.drawImage(imgTienHoa, var9 + 17, var10 + var11 / 2, 3);
                  mFont.tahoma_7_green2.drawString(var1, NinjaUtil.getMoneys((long)(var2 ? this.aQ : this.friendMoneyGD)) + " " + mResources.bC, var5 + 5, var6 + 11, 0);
                  mFont.tahoma_7_green.drawString(var1, mResources.dW, var5 + 5, var6, 0);
               } else {
                  if (var3.size() == 0) {
                     return;
                  }

                  if (this.aR) {
                     var10000 = var1;
                     var10001 = 13748667;
                  } else {
                     var10000 = var1;
                     var10001 = var4 == this.selected ? 16383818 : 15196114;
                  }

                  var10000.setColor(var10001);
                  var1._fillRect(var5, var6, var7, var8);
                  if (this.aR) {
                     var10000 = var1;
                     var10001 = 13748667;
                  } else {
                     var10000 = var1;
                     var10001 = var4 == this.selected ? 9541120 : 9993045;
                  }

                  var10000.setColor(var10001);
                  Item var14;
                  if ((var14 = (Item)var3.elementAt(var4)) != null) {
                     for(var8 = 0; var8 < var14.itemOption.length; ++var8) {
                        byte var12;
                        if (var14.itemOption[var8].optionTemplate.id == 72 && var14.itemOption[var8].param > 0 && f(var12 = g(var14.itemOption[var8].param)) != -1) {
                           if (this.aR) {
                              var10000 = var1;
                              var10001 = 13748667;
                           } else {
                              var10000 = var1;
                              int var10002 = this.selected;
                              var10001 = f(var12);
                           }

                           var10000.setColor(var10001);
                        }
                     }
                  }

                  var1._fillRect(var9, var10, 34, var11);
                  if (var14 != null) {
                     String var15 = "";
                     mFont var17 = mFont.tahoma_7_green2;
                     if (var14.itemOption != null) {
                        for(int var13 = 0; var13 < var14.itemOption.length; ++var13) {
                           if (var14.itemOption[var13].optionTemplate.id == 72) {
                              var15 = " [+" + var14.itemOption[var13].param + "]";
                           }

                           if (var14.itemOption[var13].optionTemplate.id == 41) {
                              if (var14.itemOption[var13].param == 1) {
                                 var17 = h(0);
                              } else if (var14.itemOption[var13].param == 2) {
                                 var17 = h(2);
                              } else if (var14.itemOption[var13].param == 3) {
                                 var17 = h(8);
                              } else if (var14.itemOption[var13].param == 4) {
                                 var17 = h(7);
                              }
                           }
                        }
                     }

                     var17.drawString(var1, var14.template.name + var15, var5 + 5, var6 + 1, 0);
                     String var18 = "";
                     if (var14.itemOption != null) {
                        if (var14.itemOption.length > 0 && var14.itemOption[0] != null) {
                           var18 = var18 + var14.itemOption[0].getOptionString();
                        }

                        mFont var16 = mFont.tahoma_7_blue;
                        if (var14.compare < 0 && var14.template.type != 5) {
                           var16 = mFont.tahoma_7_red;
                        }

                        if (var14.itemOption.length > 1) {
                           for(int var19 = 1; var19 < var14.itemOption.length; ++var19) {
                              if (var14.itemOption[var19] != null && var14.itemOption[var19].optionTemplate.id != 102 && var14.itemOption[var19].optionTemplate.id != 107) {
                                 var18 = var18 + "," + var14.itemOption[var19].getOptionString();
                              }
                           }
                        }

                        var16.drawString(var1, var18, var5 + 5, var6 + 11, 0);
                     }

                     SmallImage.drawSmallImage(var1, var14.template.iconID, var9 + 17, var10 + var11 / 2, 0, 3);
                     if (var14.itemOption != null) {
                        for(var8 = 0; var8 < var14.itemOption.length; ++var8) {
                           this.a(var1, var14.itemOption[var8].optionTemplate.id, var9, var10, var11);
                        }

                        for(var8 = 0; var8 < var14.itemOption.length; ++var8) {
                           a(var1, var14.itemOption[var8].optionTemplate.id, var14.itemOption[var8].param, var9, var10, 34, var11);
                        }
                     }

                     if (var14.quantity > 1) {
                        mFont.tahoma_7_yellow.drawString(var1, "" + var14.quantity, var9 + 34, var10 + var11 - mFont.tahoma_7_yellow.getWidth(), 1);
                     }
                  }
               }
            }
         }
      }

      this.paintScrollArrow(var1);
   }

   private void M() {
      this.bO = false;
      if (this.type == 0 && this.mainTabName.length == 5 && this.currentTabIndex == 3) {
         this.bO = false;
         int var1;
         if (this.selected == 0) {
            this.aY = new int[this.cf.length];

            for(var1 = 0; var1 < this.aY.length; this.aY[var1] = var1++) {
            }

            if (!this.am) {
               this.bO = true;
               return;
            }
         } else if (this.selected != 1) {
            if (this.ak) {
               return;
            }

            if (this.selected > 0) {
               this.aY = new int[1];

               for(var1 = 0; var1 < this.aY.length; this.aY[var1] = var1++) {
               }

               this.bO = true;
            }
         }
      }

   }

   private void N() {
      try {
         if (this.type == 0 && this.currentTabIndex == 3 && this.mainTabName.length == 5) {
            if (this.selected == -1) {
               return;
            }

            int var1 = 0;
            if (this.selected == 0) {
               var1 = this.xScroll + this.wScroll / 2 - this.cf.length * this.TAB_W / 2;
               this.bM = (GameCanvas.o - var1) / this.TAB_W;
            } else {
               this.bD = this.X();
               if (this.bD != null && this.bD.k != null) {
                  var1 = this.xScroll + this.wScroll - 2 - this.bD.k.length * 40;
                  this.bM = (GameCanvas.o - var1) / 40;
               }
            }

            if (GameCanvas.o < var1) {
               this.bM = -1;
               return;
            }
         }
      } catch (Exception var2) {
         var2.printStackTrace();
      }

   }

   private void O() {
      if (this.currentListLength > 0) {
         boolean var1 = false;
         if (GameCanvas.keyPressed[2]) {
            var1 = true;
            --this.selected;
            if (this.type == 24) {
               this.selected -= 2;
               if (this.selected < 0) {
                  this.selected = 0;
               }
            } else if (this.selected < 0) {
               if (this.equals(GameCanvas.panel) && this.typeShop == 2 && this.currentTabIndex <= 3 && this.maxPageShop[this.currentTabIndex] > 1) {
                  InfoDlg.a();
                  if (this.currPageShop[this.currentTabIndex] <= 0) {
                     Service.gI().a((byte)4, -1, (byte)this.currentTabIndex, this.maxPageShop[this.currentTabIndex] - 1, -1);
                     return;
                  }

                  Service.gI().a((byte)4, -1, (byte)this.currentTabIndex, this.currPageShop[this.currentTabIndex] - 1, -1);
                  return;
               }

               this.selected = this.currentListLength - 1;
               if (this.bO) {
                  this.selected = -1;
               }

               if (this.dm > 0) {
                  this.selected = -1;
               }
            }

            this.bo[this.currentTabIndex] = this.selected;
            this.bM = 0;
            this.M();
         } else if (GameCanvas.keyPressed[8]) {
            var1 = true;
            ++this.selected;
            if (this.type == 24) {
               this.selected += 2;
               if (this.selected > this.currentListLength - 1) {
                  this.selected = this.currentListLength - 1;
               }
            } else if (this.selected > this.currentListLength - 1) {
               if (this.equals(GameCanvas.panel) && this.typeShop == 2 && this.currentTabIndex <= 3 && this.maxPageShop[this.currentTabIndex] > 1) {
                  InfoDlg.a();
                  if (this.currPageShop[this.currentTabIndex] >= this.maxPageShop[this.currentTabIndex] - 1) {
                     Service.gI().a((byte)4, -1, (byte)this.currentTabIndex, 0, -1);
                     return;
                  }

                  Service.gI().a((byte)4, -1, (byte)this.currentTabIndex, this.currPageShop[this.currentTabIndex] + 1, -1);
                  return;
               }

               this.selected = 0;
            }

            this.bo[this.currentTabIndex] = this.selected;
            this.bM = 0;
            this.M();
         }

         if (var1) {
            this.cmtoY = this.selected * this.ITEM_HEIGHT - this.hScroll / 2;
            if (this.cmtoY > this.cmyLim) {
               this.cmtoY = this.cmyLim;
            }

            if (this.cmtoY < 0) {
               this.cmtoY = 0;
            }

            this.cmy = this.cmtoY;
         }

         int var2;
         int var3;
         if (GameCanvas.isPointerDown) {
            this.cd = false;
            if (!this.bS && GameCanvas.b(this.xScroll, this.yScroll, this.wScroll, this.hScroll)) {
               for(var3 = 0; var3 < this.bR.length; ++var3) {
                  this.bR[0] = GameCanvas.p;
               }

               this.bQ = GameCanvas.p;
               this.bS = true;
               this.bT = this.bV != 0;
               this.bV = 0;
            } else if (this.bS) {
               ++this.bP;
               if (this.bP > 5 && this.bQ == GameCanvas.p && !this.bT) {
                  this.bQ = -1000;
                  this.selected = (this.cmtoY + GameCanvas.p - this.yScroll) / this.ITEM_HEIGHT;
                  if (this.selected >= this.currentListLength) {
                     this.selected = -1;
                  }

                  this.N();
               }

               if ((var3 = GameCanvas.p - this.bR[0]) != 0 && this.selected != -1) {
                  this.selected = -1;
                  this.bM = -1;
               }

               for(var2 = this.bR.length - 1; var2 > 0; --var2) {
                  this.bR[var2] = this.bR[var2 - 1];
               }

               this.bR[0] = GameCanvas.p;
               this.cmtoY -= var3;
               if (this.cmtoY < 0) {
                  this.cmtoY = 0;
               }

               if (this.cmtoY > this.cmyLim) {
                  this.cmtoY = this.cmyLim;
               }

               if (this.cmy < 0 || this.cmy > this.cmyLim) {
                  var3 /= 2;
               }

               this.cmy -= var3;
            }
         }

         if (GameCanvas.isPointerJustRelease && this.bS) {
            this.cd = true;
            var3 = GameCanvas.p - this.bR[0];
            GameCanvas.isPointerJustRelease = false;
            if (Res.g(var3) < 20 && Res.g(GameCanvas.p - this.bQ) < 20 && !this.bT) {
               this.bV = 0;
               this.cmtoY = this.cmy;
               this.bQ = -1000;
               this.selected = (this.cmtoY + GameCanvas.p - this.yScroll) / this.ITEM_HEIGHT;
               if (this.selected >= this.currentListLength) {
                  this.selected = -1;
               }

               this.N();
               this.bP = 0;
               this.bU = 10;
               SoundMn.gI();
            } else if (this.selected != -1 && this.bP > 5) {
               this.bP = 0;
               this.bU = 1;
            } else if (this.selected == -1 && !this.bT) {
               if (this.cmy < 0) {
                  this.cmtoY = 0;
               } else if (this.cmy > this.cmyLim) {
                  this.cmtoY = this.cmyLim;
               } else {
                  byte var4;
                  if ((var2 = GameCanvas.p - this.bR[0] + (this.bR[0] - this.bR[1]) + (this.bR[1] - this.bR[2])) > 10) {
                     var4 = 10;
                  } else if (var2 < -10) {
                     var4 = -10;
                  } else {
                     var4 = 0;
                  }

                  this.bV = -var4 * 100;
               }
            }

            if ((this.aw() || this.type == 13) && GameCanvas.p < this.yScroll + 21) {
               this.selected = 0;
               this.ax();
            }

            this.bS = false;
            this.bP = 0;
            GameCanvas.isPointerJustRelease = false;
         }
      }

   }

   private void P() {
      this.currentListLength = this.cl.length;
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

   }

   private void setTabTool() {
      SoundMn.gI();
      SoundMn.f();
      this.currentListLength = F.length;
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

   }

   public void initTabClans() {
      if (this.ak) {
         this.currentListLength = this.O == null ? 2 : this.O.length + 2;
         this.cg = mResources.dp;
      } else if (this.am) {
         this.an = "";
         this.currentListLength = (this.member == null ? this.myMember.size() : this.member.size()) + 2;
         this.cg = mResources.de + " " + (this.bC != null ? this.bC.c : Char.myCharz().clan.c);
      } else if (this.isMessage) {
         this.currentListLength = ClanMessage.vMessage.size() + 2;
         this.cg = mResources.ad;
         this.an = "";
      }

      if (Char.myCharz().clan == null) {
         this.cf = new String[][]{mResources.dj, mResources.di};
      } else if (!this.am) {
         if (this.myMember.size() > 1) {
            this.cf = new String[][]{mResources.dg, mResources.dm, mResources.df};
         } else {
            this.cf = new String[][]{mResources.df};
         }
      } else if (Char.myCharz().aj > 0) {
         this.cf = new String[][]{mResources.ae, mResources.dh};
      } else if (this.myMember.size() > 1) {
         this.cf = new String[][]{mResources.ae, mResources.dh, mResources.dk, mResources.dl};
      } else {
         this.cf = new String[][]{mResources.ae, mResources.dk, mResources.dl};
      }

      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

   }

   public void setTabClans() {
      GameScr.aV = false;
      this.ITEM_HEIGHT = 24;
      if (this.bo != null && this.bo[3] == 0) {
         this.bo[3] = -1;
      }

      this.currentListLength = 2;
      if (Char.myCharz().clan != null) {
         this.isMessage = true;
         this.am = false;
         this.ak = false;
      } else {
         this.isMessage = false;
         this.am = false;
         this.ak = true;
      }

      if (Char.myCharz().clan != null) {
         this.currentListLength = ClanMessage.vMessage.size() + 2;
      }

      this.initTabClans();
      this.bM = -1;
      if (this.chatTField == null) {
         this.chatTField = new ChatTextField();
         this.chatTField.tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
         this.chatTField.a();
         this.chatTField.parentScreen = GameCanvas.panel;
      }

      if (Char.myCharz().clan == null) {
         this.an = mResources.dJ;
         Service.gI().a("");
      }

      this.selected = this.bo[this.currentTabIndex];
      if (GameCanvas.isTouch) {
         this.selected = -1;
      }

   }

   public void x() {
      this.currentListLength = this.bF.size() + 1;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.cmx = this.cmtoX = 0;
   }

   public void y() {
      this.ITEM_HEIGHT = 24;
      if (this.currentTabIndex == this.currentTabName.length - 1 && GameCanvas.panel2 == null && this.typeShop != 2) {
         this.currentListLength = this.i(Char.myCharz().arrItemBody.length + Char.myCharz().arrItemBag.length);
      } else {
         this.currentListLength = Char.myCharz().arrItemShop[this.currentTabIndex].length;
      }

      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.selected = GameCanvas.isTouch ? -1 : 0;
   }

   private void setTabSkill() {
      this.ITEM_HEIGHT = 30;
      this.currentListLength = Char.myCharz().nClass.b.length + 6;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmyLim;
      }

      this.selected = GameCanvas.isTouch ? -1 : 0;
   }

   private void S() {
      this.ITEM_HEIGHT = 24;
      this.currentListLength = GameScr.gI().zones.length;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      this.cmy = this.cmtoY = 0;
      this.selected = GameCanvas.isTouch ? -1 : 0;
   }

   private void T() {
      this.currentListLength = this.i(Char.myCharz().arrItemBox.length);
      this.ITEM_HEIGHT = 24;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 9;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.selected = GameCanvas.isTouch ? -1 : 0;
   }

   private void U() {
      this.ITEM_HEIGHT = 30;
      Item[] var1 = Char.myPetz().arrItemBody;
      Skill[] var2 = Char.myPetz().arrPetSkill;
      this.currentListLength = var1.length + var2.length;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = 0;
      }

      this.selected = GameCanvas.isTouch ? -1 : 0;
   }

   private void setTabInventory(boolean var1) {
      this.currentListLength = this.i(Char.myCharz().arrItemBody.length + Char.myCharz().arrItemBag.length);
      this.ITEM_HEIGHT = 24;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = 0;
      }

      if (var1) {
         this.selected = GameCanvas.isTouch ? -1 : 0;
      }

   }

   private void V() {
      if (this.timeShow > 0) {
         --this.timeShow;
      }

      if (this.cd && this.equals(GameCanvas.panel) && this.typeShop == 2 && this.maxPageShop[this.currentTabIndex] > 1) {
         if (this.cmy < -50) {
            InfoDlg.a();
            this.cd = false;
            if (this.currPageShop[this.currentTabIndex] <= 0) {
               Service.gI().a((byte)4, -1, (byte)this.currentTabIndex, this.maxPageShop[this.currentTabIndex] - 1, -1);
            } else {
               Service.gI().a((byte)4, -1, (byte)this.currentTabIndex, this.currPageShop[this.currentTabIndex] - 1, -1);
            }
         } else if (this.cmy > this.cmyLim + 50) {
            this.cd = false;
            InfoDlg.a();
            if (this.currPageShop[this.currentTabIndex] >= this.maxPageShop[this.currentTabIndex] - 1) {
               Service.gI().a((byte)4, -1, (byte)this.currentTabIndex, 0, -1);
            } else {
               Service.gI().a((byte)4, -1, (byte)this.currentTabIndex, this.currPageShop[this.currentTabIndex] + 1, -1);
            }
         }
      }

      if (this.cmx != this.cmtoX && !this.bS) {
         this.ci = this.cmtoX - this.cmx << 2;
         this.cj += this.ci;
         this.cmx += this.cj >> 3;
         this.cj &= 15;
      }

      if (Math.abs(this.cmtoX - this.cmx) < 10) {
         this.cmx = this.cmtoX;
      }

      if (this.isClose) {
         this.isClose = false;
         this.cmtoX = this.wScroll;
      }

      if (this.cmtoX >= this.wScroll - 10 && this.cmx >= this.wScroll - 10 && this.bG == 0) {
         this.isShow = false;
         this.Z();
         if (this.cH) {
            this.cH = false;
            if (Char.myCharz().cHP > 0 && Char.myCharz().statusMe != 14) {
               InfoDlg.a();
               if (this.type == 3) {
                  Service.gI().requestChangeZone(this.selected);
               } else if (this.type == 14) {
                  Service.gI().requestMapSelect(this.selected);
               }
            }
         }

         if (this.ck) {
            this.ck = false;
            int var1 = this.R.size() - this.vPlayerMenu_id.size();
            if (Char.myCharz().charFocus != null) {
               if (this.selected - var1 < 0) {
                  Char.myCharz().charFocus.M = this.selected;
               } else {
                  Char.myCharz().charFocus.M = Short.parseShort((String)this.vPlayerMenu_id.elementAt(this.selected - var1));
               }
            }

            ((Command)this.R.elementAt(this.selected)).performAction();
         }

         this.R.removeAllElements();
         this.charMenu = null;
      }

      if (this.bV != 0 && !this.bS) {
         this.cmtoY += this.bV / 100;
         if (this.cmtoY < 0) {
            this.cmtoY = 0;
         } else if (this.cmtoY > this.cmyLim) {
            this.cmtoY = this.cmyLim;
         } else {
            this.cmy = this.cmtoY;
         }

         this.bV = this.bV * 9 / 10;
         if (this.bV < 100 && this.bV > -100) {
            this.bV = 0;
         }
      }

      if (this.cmy != this.cmtoY && !this.bS) {
         this.cmvy = this.cmtoY - this.cmy << 2;
         this.cmdy += this.cmvy;
         this.cmy += this.cmdy >> 4;
         this.cmdy &= 15;
      }

      this.cmyLast[this.currentTabIndex] = this.cmy;
   }

   private void b(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      var1.setColor(0);
      if (this.currentListLength != 0) {
         int var2;
         if ((var2 = (this.cmy + this.hScroll) / 24 + 1) < this.hScroll / 24 + 1) {
            var2 = this.hScroll / 24 + 1;
         }

         if (var2 > this.currentListLength) {
            var2 = this.currentListLength;
         }

         int var3;
         if ((var3 = this.cmy / 24) >= var2) {
            var3 = var2 - 1;
         }

         if (var3 < 0) {
            var3 = 0;
         }

         for(var3 = var3; var3 < var2; ++var3) {
            int var4 = this.xScroll;
            int var5 = this.yScroll + var3 * this.ITEM_HEIGHT;
            int var6 = this.ITEM_HEIGHT - 1;
            int var7 = this.xScroll + 24;
            int var8 = this.yScroll + var3 * this.ITEM_HEIGHT;
            int var9 = this.wScroll - 24;
            int var10 = this.ITEM_HEIGHT - 1;
            var1.setColor(var3 == this.selected ? 16383818 : 15196114);
            var1.fillRect(var7, var8, var9, var10);
            var1.setColor(var3 == this.selected ? 9541120 : 9993045);
            var1.fillRect(var4, var5, 24, var6);
            TopInfo var12;
            if ((var12 = (TopInfo)this.vTop.elementAt(var3)).headICON != -1) {
               SmallImage.drawSmallImage(var1, var12.headICON, var4, var5, 0, 0);
            } else {
               Rms var11 = GameScr.x[var12.headID];
               SmallImage.drawSmallImage(var1, var11.a[Char.CharInfo[0][0][0]].a, var4 + var11.a[Char.CharInfo[0][0][0]].b, var5 + var10 - 1, 0, 36);
            }

            var1.setClip(this.xScroll, this.yScroll + this.cmy, this.wScroll, this.hScroll);
            if (var12.pId != Char.myCharz().charID) {
               mFont.tahoma_7b_green.drawString(var1, var12.name, var7 + 5, var8, 0);
            } else {
               mFont.tahoma_7b_red.drawString(var1, var12.name, var7 + 5, var8, 0);
            }

            mFont.tahoma_7_blue.drawString(var1, var12.info, var7 + var9 - 5, var8 + 11, 1);
            mFont.tahoma_7_green2.drawString(var1, mResources.bK + ": " + var12.rank, var7 + 5, var8 + 11, 0);
         }

         this.paintScrollArrow(var1);
      }

   }

   public void a(mGraphics var1) {
      var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
      var1.translate(-this.cmx, 0);
      var1.translate(this.X, 0);
      Panel var2;
      int var4;
      mGraphics var8;
      Panel var7;
      if (GameCanvas.panel.combineSuccess != -1) {
         if (this.equals(GameCanvas.panel)) {
            mGraphics var3 = var1;
            var2 = this;
            GameScr.gI();
            GameScr.b(var1);
            var8 = var1;
            var7 = this;
            var1.translate(-GameScr.cmx, -GameScr.cmy);
            int var16;
            if (this.cW < 3) {
               for(var16 = 0; var16 < GameScr.vNpc.size(); ++var16) {
                  Npc var19;
                  if ((var19 = (Npc)GameScr.vNpc.elementAt(var16)).template.npcTemplateId == var7.idNPC) {
                     var19.a(var8);
                     if (var19.chatInfo != null) {
                        var19.chatInfo.a(var8, var19.cx, var19.cy - var19.ch - GameCanvas.ac, var19.cdir);
                     }
                  }
               }
            }

            GameCanvas.a(var8);
            if (GameCanvas.gameTick % 4 == 0) {
               var8.drawImage(ItemMap.imageFlare, var7.xS - 5, var7.yS + 15, 33);
               var8.drawImage(ItemMap.imageFlare, var7.xS + 5, var7.yS + 15, 33);
               var8.drawImage(ItemMap.imageFlare, var7.xS, var7.yS + 15, 33);
            }

            for(var16 = 0; var16 < Effect2.vEffect3.size(); ++var16) {
               ((Effect2)Effect2.vEffect3.elementAt(var16)).paint(var8);
            }

            if (GameCanvas.gameTick % 4 == 0) {
               var1.drawImage(ItemMap.imageFlare, this.xS, this.yS + 15, 33);
            }

            if (this.cW == 0) {
               for(var4 = 0; var4 < var2.cS.length; ++var4) {
                  SmallImage.drawSmallImage(var3, var2.iconID1, var2.xS, var2.yS, 0, 3);
                  if (var2.dc) {
                     SmallImage.drawSmallImage(var3, var2.dd, var2.cT[var4], var2.cU[var4], 0, 3);
                  }
               }

               return;
            }

            if (this.cW == 1) {
               if (this.dc) {
                  for(var4 = 0; var4 < var2.cS.length; ++var4) {
                     SmallImage.drawSmallImage(var3, var2.iconID1, var2.cT[0], var2.cU[0], 0, 3);
                     SmallImage.drawSmallImage(var3, var2.dd, var2.cT[1], var2.cU[1], 0, 3);
                  }

                  return;
               }

               SmallImage.drawSmallImage(var1, this.iconID3, this.xS, this.yS, 0, 3);
            } else if (this.cW == 2) {
               if (this.dc) {
                  for(var4 = 0; var4 < var2.cS.length; ++var4) {
                     SmallImage.drawSmallImage(var3, var2.iconID1, var2.cT[var4], var2.cU[var4], 0, 3);
                  }

                  return;
               }

               SmallImage.drawSmallImage(var1, this.iconID3, this.xS, this.yS, 0, 3);
            } else if (this.cW == 3) {
               if (!this.dc) {
                  SmallImage.drawSmallImage(var1, this.iconID3, this.xS, this.yS, 0, 3);
               } else {
                  SmallImage.drawSmallImage(var1, this.iconID1, this.xS, this.yS, 0, 3);
               }
            } else {
               if (this.cW != 4) {
                  return;
               }

               if (this.dc) {
                  for(var4 = 0; var4 < var2.de.length; ++var4) {
                     SmallImage.drawSmallImage(var3, var2.de[var4], var2.cT[var4], var2.cU[var4], 0, 3);
                  }

                  return;
               }

               if (this.iconID3 == -1) {
                  return;
               }

               SmallImage.drawSmallImage(var1, this.iconID3, this.xS, this.yS, 0, 3);
            }
         }
      } else {
         Paint.paintFrameSimple(this.X, 0, this.W, this.H, var1);
         var2 = this;
         var1.setClip(this.X + 1, 0, this.W - 2, this.yScroll - 2);
         var1.setColor(9993045);
         var1.fillRect(this.X, 0, this.W - 2, 50);
         int var5;
         switch (this.type) {
            case 0:
               if (this.currentTabIndex == 0) {
                  SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
                  this.A(var1);
               }

               if (this.currentTabIndex == 1) {
                  SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
                  this.C(var1);
               }

               if (this.currentTabIndex == 2) {
                  SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
                  mFont.tahoma_7_white.drawString(var1, "Top " + Char.myCharz().w, this.X + 45 + (this.W - 50) / 2, 2, 2);
                  mFont.tahoma_7_yellow.drawString(var1, mResources.eF, this.X + 45 + (this.W - 50) / 2, 14, 2);
                  mFont.tahoma_7_white.drawString(var1, NinjaUtil.getMoneys(Char.myCharz().cTiemNang), this.X + (GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0) + 45 + (this.W - 50) / 2, 26, 2);
                  mFont.tahoma_7_yellow.drawString(var1, mResources.bL + ": " + NinjaUtil.getMoneys(Char.myCharz().cNangdong), this.X + (GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0) + 45 + (this.W - 50) / 2, 38, 2);
               }

               if (this.currentTabIndex == 3) {
                  if (this.mainTabName.length == 5) {
                     if (Char.myCharz().clan == null) {
                        SmallImage.drawSmallImage(var1, Char.myCharz().d(), 25, 50, 0, 33);
                        mFont.tahoma_7b_white.drawString(var1, mResources.dq, (this.wScroll - 50) / 2 + 50, 20, 2);
                     } else {
                        Clan var13;
                        if (!this.am) {
                           if ((var13 = Char.myCharz().clan) != null) {
                              SmallImage.drawSmallImage(var1, Char.myCharz().d(), 25, 50, 0, 33);
                              mFont.tahoma_7b_white.drawString(var1, var13.c, 60, 4, 0, mFont.tahoma_7b_dark);
                              mFont.tahoma_7_yellow.drawString(var1, mResources.eG + ": " + var13.f, 60, 16, 0, mFont.tahoma_7_grey);
                              mFont.tahoma_7_yellow.drawString(var1, mResources.cT + ": " + var13.k, 60, 27, 0, mFont.tahoma_7_grey);
                              mFont.tahoma_7_yellow.drawString(var1, mResources.dn + ": " + var13.j, 60, 38, 0, mFont.tahoma_7_grey);
                              TextInfo.a(var1, var13.d, 60, 38, this.wScroll - 70, this.ITEM_HEIGHT, mFont.tahoma_7_yellow);
                           }
                        } else {
                           var13 = this.bC != null ? this.bC : Char.myCharz().clan;
                           SmallImage.drawSmallImage(var1, Char.myCharz().d(), 25, 50, 0, 33);
                           mFont.tahoma_7b_white.drawString(var1, var13.c, 60, 4, 0, mFont.tahoma_7b_dark);
                           mFont.tahoma_7_yellow.drawString(var1, mResources.de + ": " + var13.g + "/" + var13.h, 60, 16, 0, mFont.tahoma_7_grey);
                           mFont.tahoma_7_yellow.drawString(var1, mResources.db + ": " + var13.i, 60, 27, 0, mFont.tahoma_7_grey);
                           TextInfo.a(var1, var13.d, 60, 38, this.wScroll - 70, this.ITEM_HEIGHT, mFont.tahoma_7_yellow);
                        }
                     }
                  } else {
                     SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
                     z(var1);
                  }
               }

               if (this.currentTabIndex != 4) {
                  break;
               }
            case 22:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               z(var1);
               break;
            case 1:
               if (this.currentTabIndex == this.currentTabName.length - 1 && GameCanvas.panel2 == null) {
                  SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               } else if (Char.myCharz().npcFocus != null) {
                  int var10002 = this.X + 25;
                  SmallImage.drawSmallImage(var1, Char.myCharz().npcFocus.avatar, var10002, 50, 0, 33);
               }

               if (this.currentTabIndex == this.currentTabName.length - 1 && GameCanvas.panel2 == null) {
                  this.A(var1);
               } else if (this.selected < 0) {
                  if (this.typeShop != 2) {
                     mFont.tahoma_7_white.drawString(var1, mResources.eq, this.X + 60, 14, 0);
                     mFont.tahoma_7_white.drawString(var1, aq, this.X + 60, 26, 0);
                  } else {
                     mFont.tahoma_7_white.drawString(var1, mResources.eq, this.X + 60, 5, 0);
                     mFont.tahoma_7_white.drawString(var1, aq, this.X + 60, 17, 0);
                     mFont.tahoma_7_white.drawString(var1, mResources.fM + " " + (this.currPageShop[this.currentTabIndex] + 1) + "/" + this.maxPageShop[this.currentTabIndex], this.X + 60, 29, 0);
                  }
               } else {
                  Item var11;
                  if (this.currentTabIndex >= 0 && this.currentTabIndex <= Char.myCharz().arrItemShop.length - 1 && this.selected >= 0 && this.selected <= Char.myCharz().arrItemShop[this.currentTabIndex].length - 1 && (var11 = Char.myCharz().arrItemShop[this.currentTabIndex][this.selected]) != null) {
                     if (this.equals(GameCanvas.panel) && this.currentTabIndex <= 3 && this.typeShop == 2) {
                        mFont.tahoma_7b_white.drawString(var1, mResources.fM + " " + (this.currPageShop[this.currentTabIndex] + 1) + "/" + this.maxPageShop[this.currentTabIndex], this.X + 55, 4, 0);
                     }

                     mFont.tahoma_7b_white.drawString(var1, var11.template.name, this.X + 55, 24, 0);
                     String var9 = mResources.pow_request + " " + Res.a((long)var11.template.strRequire);
                     if ((long)var11.template.strRequire > Char.myCharz().cPower) {
                        mFont.tahoma_7_yellow.drawString(var1, var9, this.X + 55, 35, 0);
                     } else {
                        mFont.tahoma_7_green.drawString(var1, var9, this.X + 55, 35, 0);
                     }
                  }
               }
               break;
            case 2:
               if (this.currentTabIndex == 0) {
                  SmallImage.drawSmallImage(var1, 526, this.X + 25, 50, 0, 33);
                  String var10 = mResources.cv + ": " + this.hasUse + "/" + Char.myCharz().arrItemBox.length + " " + mResources.cw;
                  mFont.tahoma_7b_white.drawString(var1, mResources.cc, 60, 4, 0);
                  mFont.tahoma_7_yellow.drawString(var1, var10, 60, 16, 0);
               }

               if (this.currentTabIndex == 1) {
                  SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
                  this.C(var1);
               }
               break;
            case 3:
               SmallImage.drawSmallImage(var1, 561, this.X + 25, 50, 0, 33);
               mFont.tahoma_7b_white.drawString(var1, mResources.ck + " " + TileMap.zoneID, 60, 4, 0, mFont.tahoma_7b_dark);
               mFont.tahoma_7_yellow.drawString(var1, TileMap.mapName, 60, 16, 0, mFont.tahoma_7_grey);
               mFont.tahoma_7b_white.drawString(var1, String.valueOf(TileMap.zoneID), 25, 27, 2);
               break;
            case 4:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               B(var1);
            case 5:
            case 6:
            default:
               break;
            case 7:
            case 17:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               this.A(var1);
               break;
            case 8:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               this.A(var1);
               break;
            case 9:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               this.A(var1);
               break;
            case 10:
               if (this.charMenu != null) {
                  SmallImage.drawSmallImage(var1, this.charMenu.d(), this.X + 25, 50, 0, 33);
                  this.a(var1, this.charMenu);
               }
               break;
            case 11:
            case 16:
            case 23:
            case 24:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               this.A(var1);
               break;
            case 12:
               if (this.currentTabIndex == 0) {
                  var4 = 1410;

                  for(var5 = 0; var5 < GameScr.vNpc.size(); ++var5) {
                     Npc var6;
                     if ((var6 = (Npc)GameScr.vNpc.elementAt(var5)).template.npcTemplateId == var2.idNPC) {
                        var4 = var6.avatar;
                     }
                  }

                  SmallImage.drawSmallImage(var1, var4, var2.X + 25, 50, 0, 33);
                  var8 = var1;
                  var7 = var2;
                  if (var2.combineTopInfo != null) {
                     for(var4 = 0; var4 < var7.combineTopInfo.length; ++var4) {
                        mFont.tahoma_7_white.drawString(var8, var7.combineTopInfo[var4], var7.X + 45 + (var7.W - 50) / 2, 5 + var4 * 14, 2);
                     }
                  }
               }

               if (var2.currentTabIndex == 1) {
                  SmallImage.drawSmallImage(var1, Char.myCharz().d(), var2.X + 25, 50, 0, 33);
                  var2.A(var1);
               }
               break;
            case 13:
               if (this.currentTabIndex == 0 || this.currentTabIndex == 1) {
                  if (this.equals(GameCanvas.panel)) {
                     SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
                     mFont.tahoma_7_yellow.drawString(var1, mResources.eo, 60, 4, 0, mFont.tahoma_7_grey);
                     mFont.tahoma_7_yellow.drawString(var1, mResources.dP, 60, 16, 0, mFont.tahoma_7_grey);
                     mFont.tahoma_7_yellow.drawString(var1, mResources.dQ, 60, 27, 0, mFont.tahoma_7_grey);
                     mFont.tahoma_7_yellow.drawString(var1, mResources.dR, 60, 38, 0, mFont.tahoma_7_grey);
                  }

                  if (this.equals(GameCanvas.panel2) && this.charMenu != null) {
                     SmallImage.drawSmallImage(var1, this.charMenu.d(), this.X + 25, 50, 0, 33);
                     this.a(var1, this.charMenu);
                  }
               }

               if (this.currentTabIndex == 2 && this.charMenu != null) {
                  SmallImage.drawSmallImage(var1, this.charMenu.d(), this.X + 25, 50, 0, 33);
                  this.a(var1, this.charMenu);
               }
               break;
            case 14:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               B(var1);
               break;
            case 15:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               this.A(var1);
               break;
            case 18:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               this.A(var1);
               break;
            case 19:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               z(var1);
               break;
            case 20:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               z(var1);
               break;
            case 21:
               if (this.currentTabIndex == 0) {
                  SmallImage.drawSmallImage(var1, Char.myPetz().d(), this.X + 25, 50, 0, 33);
                  mFont.tahoma_7_yellow.drawString(var1, mResources.power + ": " + NinjaUtil.getMoneys(Char.myPetz().cPower), this.X + 60, 4, 0, mFont.tahoma_7_grey);
                  if (Char.myPetz().cPower > 0L) {
                     mFont.tahoma_7_yellow.drawString(var1, Char.myPetz().me ? Char.myPetz().c() : Char.myPetz().currStrLevel, this.X + 60, 16, 0, mFont.tahoma_7_grey);
                  }

                  if (Char.myPetz().cDamFull > 0) {
                     mFont.tahoma_7_yellow.drawString(var1, mResources.eW + ": " + Char.myPetz().cDamFull, this.X + 60, 27, 0, mFont.tahoma_7_grey);
                  }

                  if (Char.myPetz().cMaxStamina > 0) {
                     mFont.tahoma_7_yellow.drawString(var1, mResources.eY, this.X + 60, 38, 0, mFont.tahoma_7_grey);
                     var1.drawImage(GameScr.aF, this.X + 100, 41, 0);
                     var4 = Char.myPetz().cStamina * mGraphics.getImageWidth(GameScr.aE) / Char.myPetz().cMaxStamina;
                     var1.setClip(100, this.X + 41, var4, 20);
                     var1.drawImage(GameScr.aE, this.X + 100, 41, 0);
                  }

                  var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
               }

               if (this.currentTabIndex == 1) {
                  SmallImage.drawSmallImage(var1, Char.myPetz().d(), this.X + 25, 50, 0, 33);
                  mFont.tahoma_7b_white.drawString(var1, "HP: " + Char.myPetz().cHP + "/" + Char.myPetz().cHPFull, this.X + 60, 4, 0, mFont.tahoma_7b_dark);
                  mFont.tahoma_7b_white.drawString(var1, "MP: " + Char.myPetz().cMP + "/" + Char.myPetz().cMPFull, this.X + 60, 16, 0, mFont.tahoma_7b_dark);
                  mFont.tahoma_7_yellow.drawString(var1, mResources.eZ + ": " + Char.myPetz().cCriticalFull + "   " + mResources.eX + ": " + Char.myPetz().cDefull, this.X + 60, 27, 0, mFont.tahoma_7_grey);
                  mFont.tahoma_7_yellow.drawString(var1, mResources.v + ": " + this.cl[Char.myPetz().petStatus], this.X + 60, 38, 0, mFont.tahoma_7_grey);
               }

               if (this.currentTabIndex == 2) {
                  SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
                  this.C(var1);
               }
               break;
            case 25:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               this.A(var1);
               break;
            case 26:
               SmallImage.drawSmallImage(var1, 561, this.X + 25, 50, 0, 33);
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               this.A(var1);
               break;
            case 27:
               SmallImage.drawSmallImage(var1, Char.myCharz().d(), this.X + 25, 50, 0, 33);
               z(var1);
         }

         if (this.type != 13 || this.currentTabIndex != 2 && !this.equals(GameCanvas.panel2)) {
            var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
            var1.setColor(11837316);
            var1.fillRect(this.X + 1, this.H - 15, this.W - 2, 14);
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, this.H - 15, this.W - 2, 1);
            var1.drawImage(imgTienHoa, this.X + 11, this.H - 7, 3);
            var1.drawImage(imgTicket, this.X + 75, this.H - 8, 3);
            int var10003 = this.X + 24;
            int var10004 = this.H - 13;
            mFont.tahoma_7_yellow.drawString(var1, Char.myCharz().xuStr, var10003, var10004, 0, mFont.tahoma_7_grey);
            var10003 = this.X + 85;
            var10004 = this.H - 13;
            mFont.tahoma_7_yellow.drawString(var1, Char.myCharz().luongStr, var10003, var10004, 0, mFont.tahoma_7_grey);
            var1.drawImage(imgLuong, this.X + 130, this.H - 8, 3);
            var10003 = this.X + 140;
            var10004 = this.H - 13;
            mFont.tahoma_7_yellow.drawString(var1, Char.myCharz().luongKhoaStr, var10003, var10004, 0, mFont.tahoma_7_grey);
         }

         this.y(var1);
         switch (this.type) {
            case 0:
               if (this.currentTabIndex == 0) {
                  this.E(var1);
               }

               if (this.currentTabIndex == 1) {
                  this.paintInventory(var1);
               }

               if (this.currentTabIndex == 2) {
                  this.j(var1);
               }

               if (this.currentTabIndex == 3) {
                  if (this.mainTabName.length == 4) {
                     this.g(var1);
                  } else {
                     this.u(var1);
                  }
               }

               if (this.currentTabIndex == 4) {
                  this.g(var1);
               }
               break;
            case 1:
               this.c(var1);
               break;
            case 2:
               if (this.currentTabIndex == 0) {
                  this.paintBox(var1);
               }

               if (this.currentTabIndex == 1) {
                  this.paintInventory(var1);
               }
               break;
            case 3:
               this.paintZone(var1);
               break;
            case 4:
               this.paintMap(var1);
            case 5:
            case 6:
            case 22:
            default:
               break;
            case 7:
               this.paintInventory(var1);
               break;
            case 8:
               this.p(var1);
               break;
            case 9:
               this.v(var1);
               break;
            case 10:
               this.t(var1);
               break;
            case 11:
               this.s(var1);
               break;
            case 12:
               if (this.currentTabIndex == 0) {
                  this.w(var1);
               }

               if (this.currentTabIndex == 1) {
                  this.paintInventory(var1);
               }
               break;
            case 13:
               if (this.currentTabIndex == 0) {
                  if (this.equals(GameCanvas.panel)) {
                     this.paintInventory(var1);
                  } else {
                     this.a(var1, false);
                  }
               }

               if (this.currentTabIndex == 1) {
                  this.a(var1, true);
               }

               if (this.currentTabIndex == 2) {
                  this.a(var1, false);
               }
               break;
            case 14:
               this.k(var1);
               break;
            case 15:
               this.b(var1);
               break;
            case 16:
               this.r(var1);
               break;
            case 17:
               this.c(var1);
               break;
            case 18:
               this.q(var1);
               break;
            case 19:
               this.F(var1);
               break;
            case 20:
               this.G(var1);
               break;
            case 21:
               if (this.currentTabIndex == 0) {
                  this.paintPetInventory(var1);
               }

               if (this.currentTabIndex == 1) {
                  this.d(var1);
               }

               if (this.currentTabIndex == 2) {
                  this.paintInventory(var1);
               }
               break;
            case 23:
               this.i(var1);
               break;
            case 24:
               this.h(var1);
               break;
            case 25:
               this.n(var1);
               break;
            case 26:
               this.l(var1);
               break;
            case 27:
               BasePanel.paint(var1);
         }

         GameScr.c(var1);
         if (this.CP != null && this.CP.d != null) {
            this.CP.paint(var1);
            var4 = this.CP.e + 13;
            var5 = this.CP.f + 11;
            if (this.type == 15) {
               var4 += 5;
               var5 += 26;
            }

            if (this.type == 0 && this.currentTabIndex == 3) {
               if (this.ak) {
                  var4 -= 5;
               } else if (this.bK != null || this.cG != null) {
                  var4 = this.CP.e + 21;
                  var5 = this.CP.f + 40;
               }
            }

            if (this.bK != null) {
               Rms var12 = GameScr.x[this.bK[0]];
               Rms var15 = GameScr.x[this.bK[1]];
               Rms var18 = GameScr.x[this.bK[2]];
               SmallImage.drawSmallImage(var1, var12.a[Char.CharInfo[0][0][0]].a, var4 + Char.CharInfo[0][0][1] + var12.a[Char.CharInfo[0][0][0]].b, var5 - Char.CharInfo[0][0][2] + var12.a[Char.CharInfo[0][0][0]].c, 0, 0);
               SmallImage.drawSmallImage(var1, var15.a[Char.CharInfo[0][1][0]].a, var4 + Char.CharInfo[0][1][1] + var15.a[Char.CharInfo[0][1][0]].b, var5 - Char.CharInfo[0][1][2] + var15.a[Char.CharInfo[0][1][0]].c, 0, 0);
               SmallImage.drawSmallImage(var1, var18.a[Char.CharInfo[0][2][0]].a, var4 + Char.CharInfo[0][2][1] + var18.a[Char.CharInfo[0][2][0]].b, var5 - Char.CharInfo[0][2][2] + var18.a[Char.CharInfo[0][2][0]].c, 0, 0);
            } else if (this.cG != null) {
               this.cG.a(var1, var4 + 5, var5 + 25, 1, 0, true);
            } else if (this.idIcon != -1) {
               SmallImage.drawSmallImage(var1, this.idIcon, var4, var5, 0, 3);
            }

            if (this.bB != null && this.bB.template.type != 5) {
               if (this.bB.compare > 0) {
                  var1.drawImage(imgUp, var4 - 7, var5 + 13, 3);
                  mFont.tahoma_7b_green.drawString(var1, String.valueOf(Res.g(this.bB.compare)), var4 + 1, var5 + 8, 0);
               } else if (this.bB.compare < 0 && this.bB.compare != -1) {
                  var1.drawImage(imgDown, var4 - 7, var5 + 13, 3);
                  mFont.tahoma_7b_red.drawString(var1, String.valueOf(Res.g(this.bB.compare)), var4 + 1, var5 + 8, 0);
               }
            }
         }

         if (this.cmx == this.cmtoX) {
            this.cmdClose.a(var1);
         }

         if (this.tabIcon != null && this.tabIcon.k) {
            this.tabIcon.a(var1);
         }

         var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
         var1.translate(this.X, 0);
         var1.translate(-this.cmx, 0);
      }

   }

   private void c(mGraphics var1) {
      try {
         if (this.type == 1 && this.currentTabIndex == this.currentTabName.length - 1 && GameCanvas.panel2 == null && this.typeShop != 2) {
            this.paintInventory(var1);
         } else {
            var1.setColor(16711680);
            var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
            if (this.typeShop == 2 && this.equals(GameCanvas.panel)) {
               if (this.currentTabIndex <= 3 && GameCanvas.isTouch) {
                  if (this.cmy < -50) {
                     GameCanvas.a(this.xScroll + this.wScroll / 2, this.yScroll + 30, var1);
                  } else if (this.cmy < 0) {
                     mFont.tahoma_7_grey.drawString(var1, mResources.fN, this.xScroll + this.wScroll / 2, this.yScroll + 15, 2);
                  } else if (this.cmyLim >= 0) {
                     if (this.cmy > this.cmyLim + 50) {
                        GameCanvas.a(this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll - 30, var1);
                     } else if (this.cmy > this.cmyLim) {
                        mFont.tahoma_7_grey.drawString(var1, mResources.fO, this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll - 25, 2);
                     }
                  }
               }

               if (Char.myCharz().arrItemShop[this.currentTabIndex].length == 0 && this.type != 17) {
                  mFont.tahoma_7_grey.drawString(var1, mResources.fP, this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll / 2 - 10, 2);
                  return;
               }
            }

            var1.translate(0, -this.cmy);
            Item[] var2 = Char.myCharz().arrItemShop[this.currentTabIndex];
            if (this.typeShop == 2 && (this.currentTabIndex == 4 || this.type == 17) && (var2 = Char.myCharz().arrItemShop[4]).length == 0) {
               mFont.tahoma_7_grey.drawString(var1, mResources.fP, this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll / 2 - 10, 2);
            } else {
               int var3 = var2.length;

               for(int var4 = 0; var4 < var3; ++var4) {
                  int var5 = this.xScroll + 26;
                  int var6 = this.yScroll + var4 * this.ITEM_HEIGHT;
                  int var7 = this.wScroll - 26;
                  int var8 = this.ITEM_HEIGHT - 1;
                  int var9 = this.xScroll;
                  int var10 = this.yScroll + var4 * this.ITEM_HEIGHT;
                  int var11 = this.ITEM_HEIGHT - 1;
                  if (var6 - this.cmy <= this.yScroll + this.hScroll && var6 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
                     var1.setColor(var4 == this.selected ? 16383818 : 15196114);
                     var1._fillRect(var5, var6, var7, var8);
                     var1.setColor(var4 == this.selected ? 9541120 : 9993045);
                     var1._fillRect(var9, var10, 24, var11);
                     Item var17;
                     if ((var17 = var2[var4]) != null) {
                        String var12 = "";
                        mFont var13 = mFont.tahoma_7_green2;
                        if (var17.B != 0 && this.typeShop == 2 && this.currentTabIndex <= 3 && !this.equals(GameCanvas.panel2)) {
                           var13 = mFont.tahoma_7b_green;
                        }

                        if (var17.itemOption != null) {
                           for(int var14 = 0; var14 < var17.itemOption.length; ++var14) {
                              if (var17.itemOption[var14].optionTemplate.id == 72) {
                                 var12 = " [+" + var17.itemOption[var14].param + "]";
                              }

                              if (var17.itemOption[var14].optionTemplate.id == 41) {
                                 if (var17.itemOption[var14].param == 1) {
                                    var13 = h(0);
                                 } else if (var17.itemOption[var14].param == 2) {
                                    var13 = h(2);
                                 } else if (var17.itemOption[var14].param == 3) {
                                    var13 = h(8);
                                 } else if (var17.itemOption[var14].param == 4) {
                                    var13 = h(7);
                                 }
                              }
                           }
                        }

                        var13.drawString(var1, var17.template.name + var12, var5 + 5, var6 + 1, 0);
                        String var19 = "";
                        if (var17.itemOption != null && var17.itemOption.length > 0) {
                           if (var17.itemOption[0] != null && var17.itemOption[0].optionTemplate.id != 102 && var17.itemOption[0].optionTemplate.id != 107) {
                              var19 = var19 + var17.itemOption[0].getOptionString();
                           }

                           mFont var18 = mFont.tahoma_7_blue;
                           if (var17.compare < 0 && var17.template.type != 5) {
                              var18 = mFont.tahoma_7_red;
                           }

                           if (this.typeShop == 2 && var17.itemOption.length > 1 && var17.v != -1) {
                              var19 = var19;
                           }

                           if (this.typeShop != 2 || this.typeShop == 2 && var17.v <= 1) {
                              var18.drawString(var1, var19, var5 + 5, var6 + 11, 0);
                           }
                        }

                        if (var17.s > 0) {
                           SmallImage.drawSmallImage(var1, var17.u, var5 + var7 - 7, var6 + 9, 0, 3);
                           mFont.tahoma_7b_blue.drawString(var1, Res.a((long)var17.s), var5 + var7 - 15, var6 + 1, 1);
                        }

                        if (var17.n != 0 || var17.p != 0) {
                           if (this.typeShop != 2 && var17.j == 0L) {
                              if (var17.n > 0 && var17.p > 0) {
                                 if (var17.n > 0) {
                                    var1.drawImage(imgTienHoa, var5 + var7 - 7, var6 + 7, 3);
                                    mFont.tahoma_7b_yellow.drawString(var1, Res.a((long)var17.n), var5 + var7 - 15, var6 + 1, 1);
                                 }

                                 if (var17.p > 0) {
                                    var1.drawImage(imgTicket, var5 + var7 - 7, var6 + 7 + 11, 3);
                                    mFont.tahoma_7b_green.drawString(var1, Res.a((long)var17.p), var5 + var7 - 15, var6 + 12, 1);
                                 }
                              } else {
                                 if (var17.n > 0) {
                                    var1.drawImage(imgTienHoa, var5 + var7 - 7, var6 + 7, 3);
                                    mFont.tahoma_7b_yellow.drawString(var1, Res.a((long)var17.n), var5 + var7 - 15, var6 + 1, 1);
                                 }

                                 if (var17.p > 0) {
                                    var1.drawImage(imgTicket, var5 + var7 - 7, var6 + 7, 3);
                                    mFont.tahoma_7b_green.drawString(var1, Res.a((long)var17.p), var5 + var7 - 15, var6 + 1, 1);
                                 }
                              }
                           }

                           if (this.typeShop == 2 && this.currentTabIndex <= 3 && !this.equals(GameCanvas.panel2)) {
                              if (var17.n > 0 && var17.p > 0) {
                                 if (var17.n > 0) {
                                    var1.drawImage(imgTienHoa, var5 + var7 - 7, var6 + 7, 3);
                                    if (Char.myCharz().gold < (long)var17.n) {
                                       var13 = mFont.tahoma_7b_red;
                                    } else {
                                       var13 = mFont.tahoma_7b_yellow;
                                    }

                                    var13.drawString(var1, Res.b((long)var17.n), var5 + var7 - 15, var6 + 1, 1);
                                 }

                                 if (var17.p > 0) {
                                    var1.drawImage(imgTicket, var5 + var7 - 7, var6 + 7 + 11, 3);
                                    if (Char.myCharz().luong < var17.p) {
                                       var13 = mFont.tahoma_7b_red;
                                    } else {
                                       var13 = mFont.tahoma_7b_green;
                                    }

                                    var13.drawString(var1, Res.b((long)var17.p), var5 + var7 - 15, var6 + 12, 1);
                                 }
                              } else {
                                 if (var17.n > 0) {
                                    var1.drawImage(imgTienHoa, var5 + var7 - 7, var6 + 7, 3);
                                    if (Char.myCharz().gold < (long)var17.n) {
                                       var13 = mFont.tahoma_7b_red;
                                    } else {
                                       var13 = mFont.tahoma_7b_yellow;
                                    }

                                    var13.drawString(var1, Res.b((long)var17.n), var5 + var7 - 15, var6 + 1, 1);
                                 }

                                 if (var17.p > 0) {
                                    var1.drawImage(imgTicket, var5 + var7 - 7, var6 + 7, 3);
                                    if (Char.myCharz().luong < var17.p) {
                                       var13 = mFont.tahoma_7b_red;
                                    } else {
                                       var13 = mFont.tahoma_7b_green;
                                    }

                                    var13.drawString(var1, Res.b((long)var17.p), var5 + var7 - 15, var6 + 1, 1);
                                 }

                                 try {
                                    var13 = mFont.tahoma_7b_green;
                                    if (!Char.myCharz().cName.equals(var17.H)) {
                                       var13 = mFont.tahoma_7b_green;
                                    }

                                    var13.drawString(var1, var17.H, var5 + var7, var6 + 1 + mFont.tahoma_7b_red.getWidth(), 1);
                                 } catch (Exception e) {
                                 }
                              }
                           }
                        }

                        SmallImage.drawSmallImage(var1, var17.template.iconID, var9 + 12, var10 + var11 / 2, 0, 3);
                        if (var17.quantity > 1) {
                           mFont.tahoma_7_yellow.drawString(var1, "" + var17.quantity, var9 + 24, var10 + var11 - mFont.tahoma_7_yellow.getWidth(), 1);
                        }

                        if (var17.C && GameCanvas.gameTick % 10 > 5) {
                           var1.drawImage(imgNew, var9 + 12, var6 + 19, 3);
                        }
                     }

                     if (this.typeShop == 2 && (this.equals(GameCanvas.panel2) || this.currentTabIndex == 4) && var17.v != 0) {
                        if (var17.v == 1) {
                           mFont.tahoma_7_green.drawString(var1, mResources.fJ, var5 + var7 - 5, var6 + 1, 1);
                           if (var17.n != -1) {
                              var1.drawImage(imgTienHoa, var5 + var7 - 7, var6 + 19, 3);
                              mFont.tahoma_7b_yellow.drawString(var1, Res.b((long)var17.n), var5 + var7 - 15, var6 + 13, 1);
                           } else if (var17.p != -1) {
                              var1.drawImage(imgLuong, var5 + var7 - 7, var6 + 17, 3);
                              mFont.tahoma_7b_red.drawString(var1, Res.b((long)var17.p), var5 + var7 - 15, var6 + 11, 1);
                           }
                        } else if (var17.v == 2) {
                           mFont.tahoma_7b_blue.drawString(var1, mResources.fK, var5 + var7 - 5, var6 + 1, 1);
                           if (var17.n != -1) {
                              var1.drawImage(imgTienHoa, var5 + var7 - 7, var6 + 17, 3);
                              mFont.tahoma_7b_yellow.drawString(var1, Res.b((long)var17.n), var5 + var7 - 15, var6 + 11, 1);
                           } else if (var17.p != -1) {
                              var1.drawImage(imgLuong, var5 + var7 - 7, var6 + 17, 3);
                              mFont.tahoma_7b_red.drawString(var1, Res.b((long)var17.p), var5 + var7 - 15, var6 + 11, 1);
                           }
                        }
                     }

                     this.cm = 7;
                  }
               }

               this.cm = 8;
               this.paintScrollArrow(var1);
               this.cm = 9;
            }
         }
      } catch (Exception var18) {
         var18.printStackTrace();
         System.out.println("tt >>:" + this.cm);
      }

   }

   private void d(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);

      for(int var2 = 0; var2 < this.cl.length; ++var2) {
         int var3 = this.xScroll;
         int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var5 = this.wScroll - 1;
         int var6 = this.ITEM_HEIGHT - 1;
         if (var4 - this.cmy <= this.yScroll + this.hScroll && var4 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1.fillRect(var3, var4, var5, var6);
            mFont.tahoma_7b_dark.drawString(var1, this.cl[var2], this.xScroll + this.wScroll / 2, var4 + 6, 2);
         }
      }

      this.paintScrollArrow(var1);
   }

   private void paintPetInventory(mGraphics var1) {
      var1.setColor(16711680);
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      Item[] var2 = Char.myPetz().arrItemBody;
      Skill[] var3 = Char.myPetz().arrPetSkill;

      for(int var4 = 0; var4 < var2.length + var3.length; ++var4) {
         boolean var5 = var4 < var2.length;
         int var7 = var4 - var2.length;
         int var8 = this.xScroll + 36;
         int var9 = this.yScroll + var4 * this.ITEM_HEIGHT;
         int var10 = this.wScroll - 36;
         int var11 = this.ITEM_HEIGHT - 1;
         int var12 = this.xScroll;
         int var13 = this.yScroll + var4 * this.ITEM_HEIGHT;
         int var14 = this.ITEM_HEIGHT - 1;
         if (var9 - this.cmy <= this.yScroll + this.hScroll && var9 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            Item var6 = var5 ? var2[var4] : null;
            var1.setColor(var4 == this.selected ? 16383818 : (var5 ? 15196114 : 15723751));
            var1._fillRect(var8, var9, var10, var11);
            var1.setColor(var4 == this.selected ? 9541120 : (var5 ? 9993045 : 11837316));
            if (var6 != null) {
               for(var10 = 0; var10 < var6.itemOption.length; ++var10) {
                  byte var19;
                  if (var6.itemOption[var10].optionTemplate.id == 72 && var6.itemOption[var10].param > 0 && f(var19 = g(var6.itemOption[var10].param)) != -1) {
                     int var10002 = this.selected;
                     var1.setColor(f(var19));
                  }
               }
            }

            var1._fillRect(var12, var13, 34, var14);
            if (var6 != null && var6.isSelect && GameCanvas.panel.type == 12) {
               var1.setColor(var4 == this.selected ? 7040779 : 6047789);
               var1._fillRect(var12, var13, 34, var14);
            }

            if (var6 == null) {
               if (!var5) {
                  Skill var21 = var3[var7];
                  var1.drawImage(GameScr.imgSkill, var12 + 17, var13 + var14 / 2, 3);
                  if (var21.template != null) {
                     mFont.tahoma_7_blue.drawString(var1, var21.template.name, var8 + 5, var9 + 1, 0);
                     mFont.tahoma_7_green2.drawString(var1, mResources.dn + ": " + var21.point, var8 + 5, var9 + 11, 0);
                     SmallImage.drawSmallImage(var1, var21.template.iconId, var12 + 17, var13 + var14 / 2, 0, 3);
                  } else {
                     mFont.tahoma_7_green2.drawString(var1, var21.moreInfo, var8 + 5, var9 + 5, 0);
                     SmallImage.drawSmallImage(var1, GameScr.y[98].a[0].c, var12 + 17, var13 + var14 / 2, 0, 3);
                  }
               }
            } else {
               String var18 = "";
               mFont var20 = mFont.tahoma_7_green2;
               if (var6.itemOption != null) {
                  for(int var15 = 0; var15 < var6.itemOption.length; ++var15) {
                     if (var6.itemOption[var15].optionTemplate.id == 72) {
                        var18 = " [+" + var6.itemOption[var15].param + "]";
                     }

                     String optionString = var6.itemOption[var15].getOptionString();
                     if (optionString != null && StringUtils.contains(optionString, "Hạn sử dụng")) {
                        int startIndex = optionString.indexOf("Hạn sử dụng");
                        String text3 = optionString.substring(startIndex);
                        text3 = StringUtils.replaceAll(text3, "Hạn sử dụng", "");
                        text3 = StringUtils.replaceAll(text3, "ngày", "");
                        text3 = text3.trim();
                        var18 = "[" + text3 + "D]";
                     } else if (var6.itemOption[var15].optionTemplate.id == 107) {
                        mFont.tahoma_7.drawString(var1, String.valueOf(var6.itemOption[var15].param), var12 + 154, var13 + 3, 0);
                        var1.drawImage(imgStar8, mFont.tahoma_7.getWidth("") + var12 + 160, var13 + 4, 0);
                        GraphicsReducer.gI().paintInfoOption(var1, var6, var12 + 170, var13 + 15);
                     }

                     if (var6.itemOption[var15].optionTemplate.id == 41) {
                        if (var6.itemOption[var15].param == 1) {
                           var20 = h(0);
                        } else if (var6.itemOption[var15].param == 2) {
                           var20 = h(2);
                        } else if (var6.itemOption[var15].param == 3) {
                           var20 = h(8);
                        } else if (var6.itemOption[var15].param == 4) {
                           var20 = h(7);
                        }
                     }
                  }
               }

               var20.drawString(var1, GraphicsReducer.NameItem(var6) + var18, var8 + 5, var9 + 1, 0);
               String var22 = "";
               if (var6.itemOption != null) {
                  if (var6.itemOption.length > 0 && var6.itemOption[0] != null && var6.itemOption[0].optionTemplate.id != 102 && var6.itemOption[0].optionTemplate.id != 107) {
                     var22 = var22 + var6.itemOption[0].getOptionString();
                  }

                  mFont var16 = mFont.tahoma_7_blue;
                  if (var6.compare < 0 && var6.template.type != 5) {
                     var16 = mFont.tahoma_7_red;
                  }

                  var16.drawString(var1, var22, var8 + 5, var9 + 11, 0);
               }

               SmallImage.drawSmallImage(var1, var6.template.iconID, var12 + 17, var13 + var14 / 2, 0, 3);
               if (var6.itemOption != null) {
                  int var17;
                  for(var17 = 0; var17 < var6.itemOption.length; ++var17) {
                     this.a(var1, var6.itemOption[var17].optionTemplate.id, var12, var13, var14);
                  }

                  for(var17 = 0; var17 < var6.itemOption.length; ++var17) {
                     a(var1, var6.itemOption[var17].optionTemplate.id, var6.itemOption[var17].param, var12, var13, 34, var14);
                  }
               }

               if (var6.quantity > 1) {
                  mFont.tahoma_7_yellow.drawString(var1, "" + var6.quantity, var12 + 34, var13 + var14 - mFont.tahoma_7_yellow.getWidth(), 1);
               }
            }
         }
      }

      this.paintScrollArrow(var1);
   }

   public void paintScrollArrow(mGraphics var1) {
      var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
      if (this.cmy > 24 && this.currentListLength > 0 || this.equals(GameCanvas.panel) && this.typeShop == 2 && this.maxPageShop[this.currentTabIndex] > 1) {
         var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 1, this.xScroll + this.wScroll - 12, this.yScroll + 3, 0);
      }

      if (this.cmy < this.cmyLim && this.currentListLength > 0 || this.equals(GameCanvas.panel) && this.typeShop == 2 && this.maxPageShop[this.currentTabIndex] > 1) {
         var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 0, this.xScroll + this.wScroll - 12, this.yScroll + this.hScroll - 8, 0);
      }

   }

   private void g(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);

      for(int var2 = 0; var2 < F.length; ++var2) {
         int var3 = this.xScroll;
         int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var5 = this.wScroll - 1;
         int var6 = this.ITEM_HEIGHT - 1;
         if (var4 - this.cmy <= this.yScroll + this.hScroll && var4 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1.fillRect(var3, var4, var5, var6);
            mFont.tahoma_7b_dark.drawString(var1, F[var2], this.xScroll + this.wScroll / 2, var4 + 6, 2);
            if (F[var2].equals(mResources.bR)) {
               for(var5 = 0; var5 < as.size(); ++var5) {
                  if (!((GameInfo)as.elementAt(var5)).d) {
                     if (GameCanvas.gameTick % 20 > 10) {
                        var1.drawImage(imgNew, var3 + 10, var4 + 10, 3);
                     }
                     break;
                  }
               }
            }
         }
      }

      this.paintScrollArrow(var1);
   }

   private void h(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);

      for(int var2 = 0; var2 < cE.length; ++var2) {
         int var3;
         if ((var3 = this.yScroll + var2 * 15) - this.cmy <= this.yScroll + this.hScroll && var3 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            mFont.tahoma_7b_dark.drawString(var1, cE[var2], this.xScroll + 5, var3 + 6, 0);
         }
      }

      this.paintScrollArrow(var1);
   }

   private void i(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);

      for(int var2 = 0; var2 < as.size(); ++var2) {
         GameInfo var3 = (GameInfo)as.elementAt(var2);
         int var4 = this.xScroll;
         int var5 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var6 = this.wScroll - 1;
         int var7 = this.ITEM_HEIGHT - 1;
         if (var5 - this.cmy <= this.yScroll + this.hScroll && var5 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1.fillRect(var4, var5, var6, var7);
            mFont.tahoma_7b_dark.drawString(var1, var3.a, this.xScroll + this.wScroll / 2, var5 + 6, 2);
            if (!var3.d && GameCanvas.gameTick % 20 > 10) {
               var1.drawImage(imgNew, var4 + 10, var5 + 10, 3);
            }
         }
      }

      this.paintScrollArrow(var1);
   }

   private void j(mGraphics var1) {
      var1.setColor(16711680);
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      int var2 = Char.myCharz().nClass.b.length;

      for(int var3 = 0; var3 < var2 + 6; ++var3) {
         int var4 = this.xScroll + 30;
         int var5 = this.yScroll + var3 * this.ITEM_HEIGHT;
         int var6 = this.wScroll - 30;
         int var7 = this.ITEM_HEIGHT - 1;
         int var8 = this.xScroll;
         int var9 = this.yScroll + var3 * this.ITEM_HEIGHT;
         if (var5 - this.cmy <= this.yScroll + this.hScroll && var5 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            var1.setColor(var3 == this.selected ? 16383818 : 15196114);
            if (var3 == 5) {
               var1.setColor(var3 == this.selected ? 16776068 : 16765060);
            }

            var1.fillRect(var4, var5, var6, var7);
            var1.drawImage(GameScr.imgSkill, var8, var9, 0);
            String var16;
            if (var3 == 0) {
               SmallImage.drawSmallImage(var1, 567, var8 + 4, var9 + 4, 0, 0);
               var16 = mResources.eU + " " + mResources.ek + ": " + NinjaUtil.getMoneys((long)Char.myCharz().cHPGoc);
               mFont.tahoma_7b_blue.drawString(var1, var16, var4 + 5, var5 + 3, 0);
               mFont.tahoma_7_green2.drawString(var1, NinjaUtil.getMoneys((long)(Char.myCharz().cHPGoc + 1000)) + " " + mResources.ff + ": " + mResources.eH + " " + Char.myCharz().hpFrom1000TiemNang, var4 + 5, var5 + 15, 0);
            }

            if (var3 == 1) {
               SmallImage.drawSmallImage(var1, 569, var8 + 4, var9 + 4, 0, 0);
               var16 = mResources.eV + " " + mResources.ek + ": " + NinjaUtil.getMoneys((long)Char.myCharz().cMPGoc);
               mFont.tahoma_7b_blue.drawString(var1, var16, var4 + 5, var5 + 3, 0);
               mFont.tahoma_7_green2.drawString(var1, NinjaUtil.getMoneys((long)(Char.myCharz().cMPGoc + 1000)) + " " + mResources.ff + ": " + mResources.eH + " " + Char.myCharz().mpFrom1000TiemNang, var4 + 5, var5 + 15, 0);
            }

            if (var3 == 2) {
               SmallImage.drawSmallImage(var1, 568, var8 + 4, var9 + 4, 0, 0);
               var16 = mResources.eW + " " + mResources.ek + ": " + NinjaUtil.getMoneys((long)Char.myCharz().cDamGoc);
               mFont.tahoma_7b_blue.drawString(var1, var16, var4 + 5, var5 + 3, 0);
               mFont.tahoma_7_green2.drawString(var1, NinjaUtil.getMoneys((long)(Char.myCharz().cDamGoc * 100)) + " " + mResources.ff + ": " + mResources.eH + " " + Char.myCharz().damFrom1000TiemNang, var4 + 5, var5 + 15, 0);
            }

            if (var3 == 3) {
               SmallImage.drawSmallImage(var1, 721, var8 + 4, var9 + 4, 0, 0);
               var16 = mResources.eX + " " + mResources.ek + ": " + NinjaUtil.getMoneys((long)Char.myCharz().cDefGoc);
               mFont.tahoma_7b_blue.drawString(var1, var16, var4 + 5, var5 + 3, 0);
               mFont.tahoma_7_green2.drawString(var1, NinjaUtil.getMoneys((long)(500000 + Char.myCharz().cDefGoc * 100000)) + " " + mResources.ff + ": " + mResources.eH + " " + Char.myCharz().defFrom1000TiemNang, var4 + 5, var5 + 15, 0);
            }

            if (var3 == 4) {
               SmallImage.drawSmallImage(var1, 719, var8 + 4, var9 + 4, 0, 0);
               var16 = mResources.eZ + " " + mResources.ek + ": " + Char.myCharz().cCriticalGoc + "%";
               int var10;
               if ((var10 = Char.myCharz().cCriticalGoc) > cn.length - 1) {
                  var10 = cn.length - 1;
               }

               long var11 = cn[var10];
               mFont.tahoma_7b_blue.drawString(var1, var16, var4 + 5, var5 + 3, 0);
               mFont.tahoma_7_green2.drawString(var1, Res.b(var11) + " " + mResources.ff + ": " + mResources.eH + " " + Char.myCharz().criticalFrom1000Tiemnang, var4 + 5, var5 + 15, 0);
            }

            if (var3 == 5) {
               if (p != null) {
                  SmallImage.drawSmallImage(var1, q, var8 + 4, var9 + 4, 0, 0);
                  String[] var17 = mFont.tahoma_7.splitFontArray(p, 120);

                  for(int var19 = 0; var19 < var17.length; ++var19) {
                     mFont.tahoma_7_green2.drawString(var1, var17[var19], var4 + 5, var5 + 3 + var19 * 12, 0);
                  }
               } else {
                  mFont.tahoma_7_green2.drawString(var1, "", var4 + 5, var5 + 9, 0);
               }
            }

            if (var3 >= 6) {
               var7 = var3 - 6;
               SkillTemplate var21 = Char.myCharz().nClass.b[var7];
               SmallImage.drawSmallImage(var1, var21.iconId, var8 + 4, var9 + 4, 0, 0);
               Skill var20;
               Skill var12;
               if ((var12 = Char.myCharz().getSkill(var21)) != null) {
                  mFont.tahoma_7b_blue.drawString(var1, var21.name, var4 + 5, var5 + 3, 0);
                  mFont.tahoma_7_blue.drawString(var1, mResources.dn + ": " + var12.point, var4 + var6 - 5, var5 + 3, 1);
                  if (var12.point == var21.maxPoint) {
                     mFont.tahoma_7_green2.drawString(var1, mResources.fd, var4 + 5, var5 + 15, 0);
                  } else if (var12.template.isSkillSpec()) {
                     String var18 = mResources.proficiency + ": ";
                     int var14 = mFont.tahoma_7_green2.getWidth(var18) + var4 + 5;
                     int var15 = var5 + 15;
                     mFont.tahoma_7_green2.drawString(var1, var18, var4 + 5, var15, 0);
                     mFont var10000 = mFont.tahoma_7_green2;
                     StringBuffer var10002 = new StringBuffer("(");
                     String var10003;
                     if (var12.m / 10 >= 100) {
                        var10003 = "MAX";
                     } else if (var12.m % 10 == 0) {
                        var10003 = var12.m / 10 + "%";
                     } else {
                        var7 = var12.m % 10;
                        var10003 = var12.m / 10 + "." + var7 % 10 + "%";
                     }

                     var10000.drawString(var1, var10002.append(var10003).append(")").toString(), var4 + var6 - 5, var15, 1);
                     var15 += 4;
                     var1.setColor(7169134);
                     var1.fillRect(var14, var15, 50, 5);
                     var4 = var12.m * 50 / 1000;
                     var1.setColor(11992374);
                     var1.fillRect(var14, var15, var4, 5);
                  } else {
                     var20 = var21.skills[var12.point];
                     mFont.tahoma_7_green2.drawString(var1, mResources.dn + " " + (var12.point + 1) + " " + mResources.el + " " + Res.b(var20.d) + " " + mResources.ff, var4 + 5, var5 + 15, 0);
                  }
               } else {
                  var20 = var21.skills[0];
                  mFont.tahoma_7b_green.drawString(var1, var21.name, var4 + 5, var5 + 3, 0);
                  mFont.tahoma_7_green2.drawString(var1, mResources.em + " " + Res.b(var20.d) + " " + mResources.eE, var4 + 5, var5 + 15, 0);
               }
            }
         }
      }

      this.paintScrollArrow(var1);
   }

   private void k(mGraphics var1) {
      var1.setColor(16711680);
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);

      for(int var2 = 0; var2 < this.mapNames.length; ++var2) {
         int var3 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var4 = this.ITEM_HEIGHT - 1;
         if (var3 - this.cmy <= this.yScroll + this.hScroll && var3 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1.fillRect(this.xScroll, var3, this.wScroll, var4);
            mFont.tahoma_7b_blue.drawString(var1, this.mapNames[var2], 5, var3 + 1, 0);
            mFont.tahoma_7_grey.drawString(var1, this.planetNames[var2], 5, var3 + 11, 0);
         }
      }

      this.paintScrollArrow(var1);
   }

   private void l(mGraphics var1) {
      var1.setColor(16711680);
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      String[] var2 = NapTien.b;
      String[] var3 = NapTien.c;

      for(int var4 = 0; var4 < var3.length; ++var4) {
         int var5 = this.xScroll;
         int var6 = this.yScroll + var4 * this.ITEM_HEIGHT;
         int var7 = this.wScroll;
         int var8 = this.ITEM_HEIGHT - 1;
         int var9 = this.xScroll;
         if (var6 - this.cmy <= this.yScroll + this.hScroll && var6 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            var1.setColor(var4 == this.selected ? 16383818 : 15196114);
            var1._fillRect(var5, var6, var7, var8);
            mFont.tahoma_7_grey.drawString(var1, var2[var4], var9 + 5, var6 + 6, 0);
            mFont.tahoma_7_grey.drawString(var1, var3[var4], var5 + var7 - 2, var6 + 6, 1);
         }
      }

      this.paintScrollArrow(var1);
   }

   private void paintZone(mGraphics var1) {
      var1.setColor(16711680);
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      int[] var2 = GameScr.gI().zones;
      int[] var3 = GameScr.gI().S;

      for(int var4 = 0; var4 < var3.length; ++var4) {
         int var5 = this.xScroll + 36;
         int var6 = this.yScroll + var4 * this.ITEM_HEIGHT;
         int var7 = this.wScroll - 36;
         int var8 = this.ITEM_HEIGHT - 1;
         int var9 = this.xScroll;
         int var10 = this.yScroll + var4 * this.ITEM_HEIGHT;
         int var11 = this.ITEM_HEIGHT - 1;
         if (var6 - this.cmy <= this.yScroll + this.hScroll && var6 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            var1.setColor(var4 == this.selected ? 16383818 : 15196114);
            var1._fillRect(var5, var6, var7, var8);
            var1.setColor(this.co[var3[var4]]);
            var1._fillRect(var9, var10, 34, var11);
            if (var2[var4] != -1) {
               if (var3[var4] != 1) {
                  mFont.tahoma_7_yellow.drawString(var1, String.valueOf(var2[var4]), var9 + 17, var6 + 6, 2);
               } else {
                  mFont.tahoma_7_grey.drawString(var1, String.valueOf(var2[var4]), var9 + 17, var6 + 6, 2);
               }

               mFont.tahoma_7_green2.drawString(var1, GameScr.gI().numPlayer[var4] + "/" + GameScr.gI().U[var4], var5 + 5, var6 + 6, 0);
            }

            if (GameScr.gI().X[var4] != null) {
               mFont.tahoma_7_grey.drawString(var1, GameScr.gI().X[var4] + "(Top " + GameScr.gI().V[var4] + ")", var5 + var7 - 2, var6 + 1, 1);
               mFont.tahoma_7_grey.drawString(var1, GameScr.gI().Y[var4] + "(Top " + GameScr.gI().W[var4] + ")", var5 + var7 - 2, var6 + 11, 1);
            }
         }
      }

      this.paintScrollArrow(var1);
   }

   private void n(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      var1.setColor(0);
      if (this.currentListLength != 0) {
         int var2;
         if ((var2 = (this.cmy + this.hScroll) / 24 + 1) < this.hScroll / 24 + 1) {
            var2 = this.hScroll / 24 + 1;
         }

         if (var2 > this.currentListLength) {
            var2 = this.currentListLength;
         }

         int var3;
         if ((var3 = this.cmy / 24) >= var2) {
            var3 = var2 - 1;
         }

         if (var3 < 0) {
            var3 = 0;
         }

         for(var3 = var3; var3 < var2; ++var3) {
            int var4 = this.xScroll;
            int var5 = this.yScroll + var3 * this.ITEM_HEIGHT;
            int var6 = this.ITEM_HEIGHT - 1;
            int var7 = this.xScroll + 24;
            int var8 = this.yScroll + var3 * this.ITEM_HEIGHT;
            int var9 = this.wScroll - 24;
            int var10 = this.ITEM_HEIGHT - 1;
            var1.setColor(var3 == this.selected ? 16383818 : 15196114);
            var1._fillRect(var7, var8, var9, var10);
            var1.setColor(var3 == this.selected ? 9541120 : 9993045);
            var1._fillRect(var4, var5, 24, var6);
            SmallImage.drawSmallImage(var1, Char.myCharz().aL[this.currentTabIndex][var3], var4 + 12, var5 + var6 / 2, 0, 3);
            String[] var11 = mFont.tahoma_7_grey.splitFontArray(Char.myCharz().infoSpeacialSkill[this.currentTabIndex][var3], 140);

            for(var5 = 0; var5 < var11.length; ++var5) {
               mFont.tahoma_7_grey.drawString(var1, var11[var5], var7 + 5, var8 + 1 + var5 * 11, 0);
            }
         }

         this.paintScrollArrow(var1);
      }

   }

   private void paintBox(mGraphics var1) {
      var1.setColor(16711680);
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);

      try {
         Item[] var2 = Char.myCharz().arrItemBox;
         this.currentListLength = this.i(var2.length);
         int var3 = var2.length / 20 + (var2.length % 20 > 0 ? 1 : 0);
         this.TAB_W_NEW = this.wScroll / var3;

         for(int var4 = 0; var4 < this.currentListLength; ++var4) {
            int var5 = this.xScroll + 36;
            int var6 = this.yScroll + var4 * this.ITEM_HEIGHT;
            int var7 = this.wScroll - 36;
            int var8 = this.ITEM_HEIGHT - 1;
            int var9 = this.xScroll;
            int var10 = this.yScroll + var4 * this.ITEM_HEIGHT;
            int var11 = this.ITEM_HEIGHT - 1;
            if (var6 - this.cmy <= this.yScroll + this.hScroll && var6 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
               if (var4 == 0) {
                  for(var7 = 0; var7 < var3; ++var7) {
                     var8 = var7 == this.bN && this.selected == 0 ? (GameCanvas.gameTick % 10 < 7 ? -1 : 0) : 0;
                     var1.setColor(var7 == this.bN ? 16383818 : 15723751);
                     var1.fillRect(this.xScroll + var7 * this.TAB_W_NEW, var6 + 9 + var8, this.TAB_W_NEW - 1, 14);
                     mFont.tahoma_7_grey.drawString(var1, "" + var7, this.xScroll + var7 * this.TAB_W_NEW + this.TAB_W_NEW / 2, this.yScroll + 11 + var8, 2);
                  }
               } else {
                  var1.setColor(var4 == this.selected ? 16383818 : 15196114);
                  var1.fillRect(var5, var6, var7, var8);
                  var1.setColor(var4 == this.selected ? 9541120 : 9993045);
                  var7 = c(var4, this.bN);
                  Item var15;
                  if ((var15 = var2[var7]) != null) {
                     for(var7 = 0; var7 < var15.itemOption.length; ++var7) {
                        byte var12;
                        if (var15.itemOption[var7].optionTemplate.id == 72 && var15.itemOption[var7].param > 0 && f(var12 = g(var15.itemOption[var7].param)) != -1) {
                           int var10002 = this.selected;
                           var1.setColor(f(var12));
                        }
                     }
                  }

                  var1._fillRect(var9, var10, 34, var11);
                  if (var15 != null) {
                     String var16 = "";
                     mFont var18 = mFont.tahoma_7_green2;
                     if (var15.itemOption != null) {
                        for(int var13 = 0; var13 < var15.itemOption.length; ++var13) {
                           if (var15.itemOption[var13].optionTemplate.id == 72) {
                              var16 = " [+" + var15.itemOption[var13].getOptionString() + "]";
                           }

                           String optionString = var15.itemOption[var13].getOptionString();
                           if (optionString != null && optionString.contains("Hạn sử dụng")) {
                              int startIndex = optionString.indexOf("Hạn sử dụng");
                              String text3 = optionString.substring(startIndex);
                              text3 = text3.replace("Hạn sử dụng", "");
                              text3 = text3.replace("ngày", "");
                              text3 = text3.trim();
                              var16 = "[" + text3 + "D]";
                           } else if (var15.itemOption[var13].optionTemplate.id == 107) {
                              mFont.tahoma_7.drawString(var1, String.valueOf(var15.itemOption[var13].param), var9 + 154, var10 + 1, 0);
                              var1.drawImage(imgStar8, mFont.tahoma_7.getWidth("") + var9 + 160, var10 + 2, 0);
                              GraphicsReducer.gI().paintInfoOption(var1, var15, var9 + 170, var10 + 12);
                           }

                           if (var15.itemOption[var13].optionTemplate.id == 41) {
                              if (var15.itemOption[var13].param == 1) {
                                 var18 = h(0);
                              } else if (var15.itemOption[var13].param == 2) {
                                 var18 = h(2);
                              } else if (var15.itemOption[var13].param == 3) {
                                 var18 = h(8);
                              } else if (var15.itemOption[var13].param == 4) {
                                 var18 = h(7);
                              }
                           }
                        }
                     }

                     var18.drawString(var1, GraphicsReducer.NameItem(var15) + var16, var5 + 5, var6 + 1, 0);
                     String var19 = "";
                     if (var15.itemOption != null) {
                        if (var15.itemOption.length > 0 && var15.itemOption[0] != null) {
                           var19 = var19 + var15.itemOption[0].getOptionString();
                        }

                        mFont var17 = mFont.tahoma_7_blue;
                        if (var15.compare < 0 && var15.template.type != 5) {
                           var17 = mFont.tahoma_7_red;
                        }

                        var17.drawString(var1, var19, var5 + 5, var6 + 11, 0);
                     }

                     SmallImage.drawSmallImage(var1, var15.template.iconID, var9 + 17, var10 + var11 / 2, 0, 3);
                     if (var15.itemOption != null) {
                        for(var7 = 0; var7 < var15.itemOption.length; ++var7) {
                           this.a(var1, var15.itemOption[var7].optionTemplate.id, var9, var10, var11);
                        }

                        for(var7 = 0; var7 < var15.itemOption.length; ++var7) {
                           a(var1, var15.itemOption[var7].optionTemplate.id, var15.itemOption[var7].param, var9, var10, 34, var11);
                        }
                     }

                     if (var15.quantity > 1) {
                        mFont.tahoma_7_yellow.drawString(var1, "" + var15.quantity, var9 + 34, var10 + var11 - mFont.tahoma_7_yellow.getWidth(), 1);
                     }
                  }
               }
            }
         }
      } catch (Exception var19) {
      }

      this.paintScrollArrow(var1);
   }

   private Member W() {
      if (this.selected < 2) {
         return null;
      } else if (this.selected > (this.member != null ? this.member.size() : this.myMember.size()) + 1) {
         return null;
      } else {
         return this.member != null ? (Member)this.member.elementAt(this.selected - 2) : (Member)this.myMember.elementAt(this.selected - 2);
      }
   }

   private ClanMessage X() {
      if (this.selected < 2) {
         return null;
      } else {
         return this.selected > ClanMessage.vMessage.size() + 1 ? null : (ClanMessage)ClanMessage.vMessage.elementAt(this.selected - 2);
      }
   }

   private Clan Y() {
      if (this.selected < 2) {
         return null;
      } else {
         return this.selected > this.O.length + 1 ? null : this.O[this.selected - 2];
      }
   }

   private void p(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      var1.setColor(0);
      if (this.bF.size() == 0) {
         mFont.tahoma_7_green2.drawString(var1, mResources.af, this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll / 2 - mFont.tahoma_7.getWidth() / 2 + 24, 2);
      }

      for(int var2 = 0; var2 < this.currentListLength; ++var2) {
         int var3 = this.xScroll;
         int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var5 = this.ITEM_HEIGHT - 1;
         int var6 = this.xScroll + 24;
         int var7 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var8 = this.wScroll - 24;
         int var9 = this.ITEM_HEIGHT - 1;
         if (var2 == 0) {
            var1.setColor(15196114);
            var1._fillRect(var3, var7, this.wScroll, var9);
            var1.drawImage(var2 == this.selected ? GameScr.imgLbtn2 : GameScr.imgLbtnFocus2, this.xScroll + this.wScroll - 5, var7 + 2, StaticObj.TOP_RIGHT);
            (var2 == this.selected ? mFont.tahoma_7b_green2 : mFont.tahoma_7b_dark).drawString(var1, this.at ? mResources.ft : mResources.fu, this.xScroll + this.wScroll - 22, var7 + 7, 2);
            mFont.tahoma_7_grey.drawString(var1, this.at ? mResources.fw : mResources.fx, this.xScroll + 5, var7 + var9 / 2 - 4, 0);
         } else {
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1._fillRect(var6, var7, var8, var9);
            var1.setColor(var2 == this.selected ? 9541120 : 9993045);
            var1._fillRect(var3, var4, 24, var5);
            InfoItem var10;
            if ((var10 = (InfoItem)this.bF.elementAt(var2 - 1)).charInfo.headICON != -1) {
               SmallImage.drawSmallImage(var1, var10.charInfo.headICON, var3, var4, 0, 0);
            } else {
               Rms var11 = GameScr.x[var10.charInfo.head];
               SmallImage.drawSmallImage(var1, var11.a[Char.CharInfo[0][0][0]].a, var3 + var11.a[Char.CharInfo[0][0][0]].b, var4 + var11.a[Char.CharInfo[0][0][0]].c, 0, 0);
            }

            var1.setClip(this.xScroll, this.yScroll + this.cmy, this.wScroll, this.hScroll);
            mFont.tahoma_7b_green2.drawString(var1, var10.charInfo.cName, var6 + 5, var7, 0);
            if (!var10.d) {
               mFont.tahoma_7_blue.drawString(var1, Res.a(var10.a, "|", 0)[2], var6 + 5, var7 + 11, 0);
            } else {
               mFont.tahoma_7_red.drawString(var1, Res.a(var10.a, "|", 0)[2], var6 + 5, var7 + 11, 0);
            }
         }
      }

      this.paintScrollArrow(var1);
   }

   private void q(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      var1.setColor(0);

      for(int var2 = 0; var2 < this.currentListLength; ++var2) {
         int var3 = this.xScroll + 26;
         int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var5 = this.wScroll - 26;
         int var6 = this.ITEM_HEIGHT - 1;
         int var7 = this.xScroll;
         int var8 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var9 = this.ITEM_HEIGHT - 1;
         if (var4 - this.cmy <= this.yScroll + this.hScroll && var4 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1._fillRect(var3, var4, var5, var6);
            var1.setColor(var2 == this.selected ? 9541120 : 9993045);
            var1._fillRect(var7, var8, 24, var9);
            Item var11;
            if ((var11 = (Item)this.vFlag.elementAt(var2)) != null) {
               mFont.tahoma_7_green2.drawString(var1, var11.template.name, var3 + 5, var4 + 1, 0);
               String var12 = "";
               if (var11.itemOption != null && var11.itemOption.length > 0) {
                  if (var11.itemOption[0] != null && var11.itemOption[0].optionTemplate.id != 102 && var11.itemOption[0].optionTemplate.id != 107) {
                     var12 = var12 + var11.itemOption[0].getOptionString();
                  }

                  mFont.tahoma_7_blue.drawString(var1, var12, var3 + 5, var4 + 11, 0);
                  SmallImage.drawSmallImage(var1, var11.template.iconID, var7 + 12, var8 + var9 / 2, 0, 3);
               }
            }
         }
      }

      this.paintScrollArrow(var1);
   }

   private void r(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      var1.setColor(0);
      if (this.currentListLength == 0) {
         mFont.tahoma_7_green2.drawString(var1, mResources.fB, this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll / 2 - mFont.tahoma_7.getWidth() / 2, 2);
      } else {
         for(int var2 = 0; var2 < this.currentListLength; ++var2) {
            int var3 = this.xScroll;
            int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
            int var5 = this.ITEM_HEIGHT - 1;
            int var6 = this.xScroll + 24;
            int var7 = this.yScroll + var2 * this.ITEM_HEIGHT;
            int var8 = this.wScroll - 24;
            int var9 = this.ITEM_HEIGHT - 1;
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1._fillRect(var6, var7, var8, var9);
            var1.setColor(var2 == this.selected ? 9541120 : 9993045);
            var1._fillRect(var3, var4, 24, var5);
            InfoItem var10;
            if ((var10 = (InfoItem)this.vEnemy.elementAt(var2)).charInfo.headICON != -1) {
               SmallImage.drawSmallImage(var1, var10.charInfo.headICON, var3, var4, 0, 0);
            } else {
               Rms var11 = GameScr.x[var10.charInfo.head];
               SmallImage.drawSmallImage(var1, var11.a[Char.CharInfo[0][0][0]].a, var3 + var11.a[Char.CharInfo[0][0][0]].b, var4 + 3 + var11.a[Char.CharInfo[0][0][0]].c, 0, 0);
            }

            var1.setClip(this.xScroll, this.yScroll + this.cmy, this.wScroll, this.hScroll);
            if (var10.isOnline) {
               mFont.tahoma_7b_green.drawString(var1, var10.charInfo.cName, var6 + 5, var7, 0);
               mFont.tahoma_7_blue.drawString(var1, var10.a, var6 + 5, var7 + 11, 0);
            } else {
               mFont.tahoma_7_grey.drawString(var1, var10.charInfo.cName, var6 + 5, var7, 0);
               mFont.tahoma_7_grey.drawString(var1, var10.a, var6 + 5, var7 + 11, 0);
            }
         }

         this.paintScrollArrow(var1);
      }

   }

   private void s(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      var1.setColor(0);
      if (this.currentListLength == 0) {
         mFont.tahoma_7_green2.drawString(var1, mResources.bO, this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll / 2 - mFont.tahoma_7.getWidth() / 2, 2);
      } else {
         for(int var2 = 0; var2 < this.currentListLength; ++var2) {
            int var3 = this.xScroll;
            int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
            int var5 = this.ITEM_HEIGHT - 1;
            int var6 = this.xScroll + 24;
            int var7 = this.yScroll + var2 * this.ITEM_HEIGHT;
            int var8 = this.wScroll - 24;
            int var9 = this.ITEM_HEIGHT - 1;
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1._fillRect(var6, var7, var8, var9);
            var1.setColor(var2 == this.selected ? 9541120 : 9993045);
            var1._fillRect(var3, var4, 24, var5);
            InfoItem var10;
            if ((var10 = (InfoItem)this.vFriend.elementAt(var2)).charInfo.headICON != -1) {
               SmallImage.drawSmallImage(var1, var10.charInfo.headICON, var3, var4, 0, 0);
            } else {
               Rms var11 = GameScr.x[var10.charInfo.head];
               SmallImage.drawSmallImage(var1, var11.a[Char.CharInfo[0][0][0]].a, var3 + var11.a[Char.CharInfo[0][0][0]].b, var4 + 3 + var11.a[Char.CharInfo[0][0][0]].c, 0, 0);
            }

            var1.setClip(this.xScroll, this.yScroll + this.cmy, this.wScroll, this.hScroll);
            if (var10.isOnline) {
               mFont.tahoma_7b_green.drawString(var1, var10.charInfo.cName, var6 + 5, var7, 0);
               mFont.tahoma_7_blue.drawString(var1, var10.a, var6 + 5, var7 + 11, 0);
            } else {
               mFont.tahoma_7_grey.drawString(var1, var10.charInfo.cName, var6 + 5, var7, 0);
               mFont.tahoma_7_grey.drawString(var1, var10.a, var6 + 5, var7 + 11, 0);
            }
         }

         this.paintScrollArrow(var1);
      }

   }

   private void t(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);

      for(int var2 = 0; var2 < this.R.size(); ++var2) {
         int var3 = this.xScroll;
         int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var5 = this.wScroll - 1;
         int var6 = this.ITEM_HEIGHT - 1;
         if (var4 - this.cmy <= this.yScroll + this.hScroll && var4 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            Command var7 = (Command)this.R.elementAt(var2);
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1._fillRect(var3, var4, var5, var6);
            if (var7.o.equals("")) {
               mFont.tahoma_7b_dark.drawString(var1, var7.caption, this.xScroll + this.wScroll / 2, var4 + 6, 2);
            } else {
               mFont.tahoma_7b_dark.drawString(var1, var7.caption, this.xScroll + this.wScroll / 2, var4 + 1, 2);
               mFont.tahoma_7b_dark.drawString(var1, var7.o, this.xScroll + this.wScroll / 2, var4 + 11, 2);
            }
         }
      }

      this.paintScrollArrow(var1);
   }

   private void u(mGraphics var1) {
      try {
         var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
         var1.translate(-this.cmx, -this.cmy);
         var1.setColor(0);
         int var2 = this.xScroll + this.wScroll / 2 - this.cf.length * this.TAB_W / 2;
         int var3;
         if (this.currentListLength == 2) {
            mFont.tahoma_7_green2.drawString(var1, this.an, this.xScroll + this.wScroll / 2, this.yScroll + 24 + this.hScroll / 2 - mFont.tahoma_7.getWidth() / 2, 2);
            if (this.isMessage && this.myMember.size() == 1) {
               for(var3 = 0; var3 < mResources.dr.length; ++var3) {
                  mFont.tahoma_7b_dark.drawString(var1, mResources.dr[var3], this.xScroll + this.wScroll / 2, this.yScroll + 24 + this.hScroll / 2 - mResources.dr.length * 12 / 2 + var3 * 12, 2);
               }
            }
         }

         if (this.isMessage) {
            this.currentListLength = ClanMessage.vMessage.size() + 2;
         }

         for(var3 = 0; var3 < this.currentListLength; ++var3) {
            int var4 = this.xScroll;
            int var5 = this.yScroll + var3 * this.ITEM_HEIGHT;
            int var6 = this.ITEM_HEIGHT - 1;
            int var7 = this.xScroll + 24;
            int var8 = this.yScroll + var3 * this.ITEM_HEIGHT;
            int var9 = this.wScroll - 24;
            int var10 = this.ITEM_HEIGHT - 1;
            if (var8 - this.cmy <= this.yScroll + this.hScroll && var8 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
               int var11;
               if (var3 == 0) {
                  for(var6 = 0; var6 < this.cf.length; ++var6) {
                     var1.setColor(var6 == this.bM && var3 == this.selected ? 16383818 : 15723751);
                     var1._fillRect(var2 + var6 * this.TAB_W, var8, this.TAB_W - 1, 23);

                     for(var11 = 0; var11 < this.cf[var6].length; ++var11) {
                        mFont.tahoma_7_grey.drawString(var1, this.cf[var6][var11], var2 + var6 * this.TAB_W + this.TAB_W / 2, this.yScroll + var11 * 11, 2);
                     }
                  }
               } else if (var3 == 1) {
                  var1.setColor(var3 == this.selected ? 16383818 : 15196114);
                  var1._fillRect(this.xScroll, var8, this.wScroll, var10);
                  if (this.cg != null) {
                     mFont.tahoma_7b_dark.drawString(var1, this.cg, this.xScroll + this.wScroll / 2, var8 + 6, 2);
                  }
               } else if (this.ak) {
                  if (this.O != null && this.O.length != 0) {
                     var1.setColor(var3 == this.selected ? 16383818 : 15196114);
                     var1._fillRect(var7, var8, var9, var10);
                     var1.setColor(var3 == this.selected ? 9541120 : 9993045);
                     var1._fillRect(var4, var5, 24, var6);
                     if (ClanImage.isExistClanImage(this.O[var3 - 2].b)) {
                        if (ClanImage.getClanImage((short)this.O[var3 - 2].b).idImage != null) {
                           SmallImage.createImage(var1, ClanImage.getClanImage((short)this.O[var3 - 2].b).idImage[0], var4 + 12, var5 + var6 / 2, 0, StaticObj.f);
                        }
                     } else {
                        ClanImage var15;
                        (var15 = new ClanImage()).ID = this.O[var3 - 2].b;
                        if (!ClanImage.isExistClanImage(var15.ID)) {
                           ClanImage.getClanImage(var15);
                        }
                     }

                     String var16 = this.O[var3 - 2].c.length() > 17 ? this.O[var3 - 2].c.substring(0, 17) + "..." : this.O[var3 - 2].c;
                     mFont.tahoma_7b_green2.drawString(var1, var16, var7 + 5, var8, 0);
                     mFont.tahoma_7_blue.drawString(var1, this.O[var3 - 2].d, var7 + 5, var8 + 11, 0);
                     mFont.tahoma_7_green2.drawString(var1, this.O[var3 - 2].g + "/" + this.O[var3 - 2].h, var7 + var9 - 5, var8, 1);
                  }
               } else {
                  ClanMessage var13;
                  if (this.am) {
                     var1.setColor(var3 == this.selected ? 16383818 : 15196114);
                     var1._fillRect(var7, var8, var9, var10);
                     var1.setColor(var3 == this.selected ? 9541120 : 9993045);
                     var1._fillRect(var4, var5, 24, var6);
                     var13 = null;
                     Member var14;
                     if ((var14 = this.member != null ? (Member)this.member.elementAt(var3 - 2) : (Member)this.myMember.elementAt(var3 - 2)).c != -1) {
                        SmallImage.drawSmallImage(var1, var14.c, var4, var5, 0, 0);
                     } else {
                        Rms var17 = GameScr.x[var14.b];
                        SmallImage.drawSmallImage(var1, var17.a[Char.CharInfo[0][0][0]].a, var4 + var17.a[Char.CharInfo[0][0][0]].b, var5 + 3 + var17.a[Char.CharInfo[0][0][0]].c, 0, 0);
                     }

                     var1.setClip(this.xScroll, this.yScroll + this.cmy, this.wScroll, this.hScroll);
                     mFont var18 = mFont.tahoma_7b_dark;
                     if (var14.g == 0) {
                        var18 = mFont.tahoma_7b_red;
                     } else if (var14.g == 1) {
                        var18 = mFont.tahoma_7b_green;
                     } else if (var14.g == 2) {
                        var18 = mFont.tahoma_7b_green2;
                     }

                     var18.drawString(var1, var14.f, var7 + 5, var8, 0);
                     mFont.tahoma_7_blue.drawString(var1, mResources.power + ": " + var14.h, var7 + 5, var8 + 11, 0);
                     SmallImage.drawSmallImage(var1, 7223, var7 + var9 - 7, var8 + 12, 0, 3);
                     mFont.tahoma_7_green2.drawString(var1, "" + var14.l, var7 + var9 - 15, var8 + 6, 1);
                  } else if (this.isMessage && ClanMessage.vMessage.size() != 0) {
                     var13 = (ClanMessage)ClanMessage.vMessage.elementAt(var3 - 2);
                     var1.setColor(var3 == this.selected && var13.k == null ? 16383818 : 15196114);
                     var1._fillRect(var4, var5, var9 + 24, var10);
                     var13.a(var1, var4, var5);
                     if (var13.k != null) {
                        var11 = this.xScroll + this.wScroll - 2 - var13.k.length * 40;

                        for(var4 = 0; var4 < var13.k.length; ++var4) {
                           if (var4 == this.bM && var3 == this.selected) {
                              var1.drawImage(GameScr.imgLbtn2, var11 + var4 * 40 + 20, var8 + var10 / 2, StaticObj.f);
                              mFont.tahoma_7b_green2.drawString(var1, var13.k[var4], var11 + var4 * 40 + 20, var8 + 6, 2);
                           } else {
                              var1.drawImage(GameScr.imgLbtnFocus2, var11 + var4 * 40 + 20, var8 + var10 / 2, StaticObj.f);
                              mFont.tahoma_7b_dark.drawString(var1, var13.k[var4], var11 + var4 * 40 + 20, var8 + 6, 2);
                           }
                        }
                     }
                  }
               }
            }
         }

         this.paintScrollArrow(var1);
      } catch (Exception var14) {
         var14.printStackTrace();
      }

   }

   private void v(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      var1.setColor(0);
      if (this.currentListLength == 0) {
         mFont.tahoma_7_green2.drawString(var1, mResources.fo, this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll / 2 - mFont.tahoma_7.getWidth() / 2, 2);
      } else if (Char.myCharz().arrArchive != null && Char.myCharz().arrArchive.length == this.currentListLength) {
         for(int var2 = 0; var2 < this.currentListLength; ++var2) {
            int var3 = this.xScroll;
            int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
            int var5 = this.wScroll;
            int var6 = this.ITEM_HEIGHT - 1;
            Archivement var7 = Char.myCharz().arrArchive[var2];
            var1.setColor(var2 == this.selected && (!var7.isRecieve && !var7.isFinish || var7.isRecieve && var7.isFinish) ? 16383818 : 15196114);
            var1._fillRect(var3, var4, var5, var6);
            if (var7 != null) {
               if (!var7.isFinish) {
                  mFont.tahoma_7.drawString(var1, var7.info1, var3 + 5, var4, 0);
                  mFont.tahoma_7_green.drawString(var1, var7.money + " " + mResources.bE, var3 + var5 - 5, var4, 1);
                  mFont.tahoma_7_red.drawString(var1, var7.info2, var3 + 5, var4 + 11, 0);
               } else if (var7.isFinish && !var7.isRecieve) {
                  mFont.tahoma_7.drawString(var1, var7.info1, var3 + 5, var4, 0);
                  mFont.tahoma_7_blue.drawString(var1, mResources.fp + var7.money + " " + mResources.bE, var3 + 5, var4 + 11, 0);
                  if (var2 == this.selected) {
                     mFont.tahoma_7b_green2.drawString(var1, mResources.cn, var3 + var5 - 20, var4 + 6, 2);
                     mFont.tahoma_7b_dark.drawString(var1, mResources.cn, var3 + var5 - 20, var4 + 6, 2);
                  } else {
                     var1.drawImage(GameScr.imgLbtnFocus2, var3 + var5 - 20, var4 + var6 / 2, StaticObj.f);
                     mFont.tahoma_7b_dark.drawString(var1, mResources.cn, var3 + var5 - 20, var4 + 6, 2);
                  }
               } else if (var7.isFinish && var7.isRecieve) {
                  mFont.tahoma_7_green.drawString(var1, var7.info1, var3 + 5, var4, 0);
                  mFont.tahoma_7_green.drawString(var1, var7.info2, var3 + 5, var4 + 11, 0);
               }
            }
         }

         this.paintScrollArrow(var1);
      }

   }

   private void w(mGraphics var1) {
      var1.setColor(16711680);
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);
      int var2;
      if (this.vItemCombine.size() == 0) {
         if (this.combineInfo != null) {
            for(var2 = 0; var2 < this.combineInfo.length; ++var2) {
               mFont.tahoma_7b_dark.drawString(var1, this.combineInfo[var2], this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll / 2 - this.combineInfo.length * 14 / 2 + var2 * 14 + 5, 2);
            }
         }
      } else {
         for(var2 = 0; var2 < this.vItemCombine.size() + 1; ++var2) {
            int var3 = this.xScroll + 36;
            int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
            int var5 = this.wScroll - 36;
            int var6 = this.ITEM_HEIGHT - 1;
            int var7 = this.xScroll;
            int var8 = this.yScroll + var2 * this.ITEM_HEIGHT;
            int var9 = this.ITEM_HEIGHT - 1;
            if (var4 - this.cmy <= this.yScroll + this.hScroll && var4 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
               if (var2 == this.vItemCombine.size()) {
                  if (this.vItemCombine.size() > 0) {
                     if (!GameCanvas.isTouch && var2 == this.selected) {
                        var1.setColor(16383818);
                        var1._fillRect(var7, var4, this.wScroll, var6 + 2);
                     }

                     if (var2 == this.selected && this.cb == 1 || !GameCanvas.isTouch && var2 == this.selected) {
                        var1.drawImage(GameScr.imgLbtnFocus, this.xScroll + this.wScroll / 2, var4 + var6 / 2 + 1, StaticObj.f);
                        mFont.tahoma_7b_green2.drawString(var1, mResources.cx, this.xScroll + this.wScroll / 2, var4 + var6 / 2 - 4, 2);
                     } else {
                        var1.drawImage(GameScr.imgLbtn, this.xScroll + this.wScroll / 2, var4 + var6 / 2 + 1, StaticObj.f);
                        mFont.tahoma_7b_dark.drawString(var1, mResources.cx, this.xScroll + this.wScroll / 2, var4 + var6 / 2 - 4, 2);
                     }
                  }
               } else {
                  var1.setColor(var2 == this.selected ? 16383818 : 15196114);
                  var1._fillRect(var3, var4, var5, var6);
                  var1.setColor(var2 == this.selected ? 9541120 : 9993045);
                  Item var12;
                  if ((var12 = (Item)this.vItemCombine.elementAt(var2)) != null) {
                     for(var6 = 0; var6 < var12.itemOption.length; ++var6) {
                        byte var10;
                        if (var12.itemOption[var6].optionTemplate.id == 72 && var12.itemOption[var6].param > 0 && f(var10 = g(var12.itemOption[var6].param)) != -1) {
                           int var10002 = this.selected;
                           var1.setColor(f(var10));
                        }
                     }
                  }

                  var1._fillRect(var7, var8, 34, var9);
                  if (var12 != null) {
                     String var13 = "";
                     mFont var15 = mFont.tahoma_7_green2;
                     if (var12.itemOption != null) {
                        for(int var11 = 0; var11 < var12.itemOption.length; ++var11) {
                           if (var12.itemOption[var11].optionTemplate.id == 72) {
                              var13 = " [+" + var12.itemOption[var11].param + "]";
                           }

                           if (var12.itemOption[var11].optionTemplate.id == 41) {
                              if (var12.itemOption[var11].param == 1) {
                                 var15 = h(0);
                              } else if (var12.itemOption[var11].param == 2) {
                                 var15 = h(2);
                              } else if (var12.itemOption[var11].param == 3) {
                                 var15 = h(8);
                              } else if (var12.itemOption[var11].param == 4) {
                                 var15 = h(7);
                              }
                           }
                        }
                     }

                     var15.drawString(var1, var12.template.name + var13, var3 + 5, var4 + 1, 0);
                     String var16 = "";
                     if (var12.itemOption != null) {
                        if (var12.itemOption.length > 0 && var12.itemOption[0] != null && var12.itemOption[0].optionTemplate.id != 102 && var12.itemOption[0].optionTemplate.id != 107) {
                           var16 = var16 + var12.itemOption[0].getOptionString();
                        }

                        mFont var14 = mFont.tahoma_7_blue;
                        if (var12.compare < 0 && var12.template.type != 5) {
                           var14 = mFont.tahoma_7_red;
                        }

                        if (var12.itemOption.length > 1) {
                           for(int var17 = 1; var17 < var12.itemOption.length; ++var17) {
                              if (var12.itemOption[var17] != null && var12.itemOption[var17].optionTemplate.id != 102 && var12.itemOption[var17].optionTemplate.id != 107) {
                                 var16 = var16 + "," + var12.itemOption[var17].getOptionString();
                              }
                           }
                        }

                        var14.drawString(var1, var16, var3 + 5, var4 + 11, 0);
                     }

                     SmallImage.drawSmallImage(var1, var12.template.iconID, var7 + 17, var8 + var9 / 2, 0, 3);
                     if (var12.itemOption != null) {
                        for(var6 = 0; var6 < var12.itemOption.length; ++var6) {
                           this.a(var1, var12.itemOption[var6].optionTemplate.id, var7, var8, var9);
                        }

                        for(var6 = 0; var6 < var12.itemOption.length; ++var6) {
                           a(var1, var12.itemOption[var6].optionTemplate.id, var12.itemOption[var6].param, var7, var8, 34, var9);
                        }
                     }

                     if (var12.quantity > 1) {
                        mFont.tahoma_7_yellow.drawString(var1, "" + var12.quantity, var7 + 34, var8 + var9 - mFont.tahoma_7_yellow.getWidth(), 1);
                     }
                  }
               }
            }
         }

         this.paintScrollArrow(var1);
      }

   }

   private void paintInventory(mGraphics var1) {
      var1.setColor(16711680);
      Item[] var2 = Char.myCharz().arrItemBody;
      Item[] var3 = Char.myCharz().arrItemBag;
      this.currentListLength = this.i(var2.length + var3.length);
      int var4 = (var2.length + var3.length) / 20 + ((var2.length + var3.length) % 20 > 0 ? 1 : 0);
      this.TAB_W_NEW = this.wScroll / var4;

      int var5;
      int var6;
      int var7;
      int var8;
      for(var5 = 0; var5 < var4; ++var5) {
         var6 = var5 == this.bN && this.selected == 0 ? (GameCanvas.gameTick % 10 < 7 ? -1 : 0) : 0;
         var1.setColor(var5 == this.bN ? 16383818 : 15723751);
         var1.fillRect(this.xScroll + var5 * this.TAB_W_NEW, var6 + 89 - 10, this.TAB_W_NEW - 1, 21);
         if (var5 == this.bN) {
            var1.setColor(13524492);
            var7 = this.xScroll + var5 * this.TAB_W_NEW;
            var8 = var6 + 89 - 10 + 21;
            var1.fillRect(var7, var8 - 3, this.TAB_W_NEW - 1, 3);
         }

         mFont.tahoma_7_grey.drawString(var1, "" + (var5 + 1), this.xScroll + var5 * this.TAB_W_NEW + this.TAB_W_NEW / 2, var6 + 91 - 10, 2);
      }

      var1.setClip(this.xScroll, this.yScroll + 21, this.wScroll, this.hScroll - 21);
      var1.translate(0, -this.cmy);

      try {
         for(var5 = 1; var5 < this.currentListLength; ++var5) {
            var6 = this.xScroll + 36;
            var7 = this.yScroll + var5 * this.ITEM_HEIGHT;
            var8 = this.wScroll - 36;
            var4 = this.ITEM_HEIGHT - 1;
            int var9 = this.xScroll;
            int var10 = this.yScroll + var5 * this.ITEM_HEIGHT;
            int var11 = this.ITEM_HEIGHT - 1;
            if (var7 - this.cmy <= this.yScroll + this.hScroll && var7 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
               boolean var12 = a(var5, this.bN, Char.myCharz().arrItemBody);
               int var13 = c(var5, this.bN);
               int var14 = b(var5, this.bN, Char.myCharz().arrItemBody);
               var1.setColor(var5 == this.selected ? 16383818 : (var12 ? 15196114 : 15723751));
               var1._fillRect(var6, var7, var8, var4);
               var1.setColor(var5 == this.selected ? 9541120 : (var12 ? 9993045 : 11837316));
               Item var16;
               if ((var16 = var12 ? var2[var13] : var3[var14]) != null) {
                  for(var8 = 0; var8 < var16.itemOption.length; ++var8) {
                     byte var19;
                     if (var16.itemOption[var8].optionTemplate.id == 72 && var16.itemOption[var8].param > 0 && f(var19 = g(var16.itemOption[var8].param)) != -1) {
                        int var10002 = this.selected;
                        var1.setColor(f(var19));
                     }
                  }
               }

               var1._fillRect(var9, var10, 34, var11);
               if (var16 != null && var16.isSelect && GameCanvas.panel.type == 12) {
                  var1.setColor(var5 == this.selected ? 7040779 : 6047789);
                  var1._fillRect(var9, var10, 34, var11);
               }

               if (var16 != null) {
                  String var17 = "";
                  mFont var20 = mFont.tahoma_7_green2;
                  String var21;
                  if (var16.itemOption != null) {
                     for(var13 = 0; var13 < var16.itemOption.length; ++var13) {
                        if (var16.itemOption[var13].optionTemplate.id == 72) {
                           var17 = " [+" + var16.itemOption[var13].param + "]";
                        }

                        String optionStr = var16.itemOption[var13].getOptionString();
                        if (optionStr != null && StringUtils.contains(optionStr, "Hạn sử dụng")) {
                           int startIndex = optionStr.indexOf("Hạn sử dụng");
                           String text3 = optionStr.substring(startIndex);
                           text3 = StringUtils.replaceAll(text3, "Hạn sử dụng", "");
                           text3 = StringUtils.replaceAll(text3, "ngày", "");
                           text3 = text3.trim();
                           var17 = "[" + text3 + "D]";
                        } else if (var16.itemOption[var13].optionTemplate.id == 107) {
                           mFont.tahoma_7.drawString(var1, String.valueOf(var16.itemOption[var13].param), var9 + 154, var10 + 1, 0);
                           var1.drawImage(imgStar8, mFont.tahoma_7.getWidth("") + var9 + 160, var10 + 2, 0);
                           GraphicsReducer.gI().paintInfoOption(var1, var16, var9 + 170, var10 + 12);
                        }

                        if (var16.itemOption[var13].optionTemplate.id == 41) {
                           if (var16.itemOption[var13].param == 1) {
                              var20 = h(0);
                           } else if (var16.itemOption[var13].param == 2) {
                              var20 = h(2);
                           } else if (var16.itemOption[var13].param == 3) {
                              var20 = h(8);
                           } else if (var16.itemOption[var13].param == 4) {
                              var20 = h(7);
                           }
                        }
                     }
                  }

                  var20.drawString(var1, GraphicsReducer.NameItem(var16) + var17, var6 + 5, var7 + 1, 0);
                  var21 = "";
                  if (var16.itemOption != null) {
                     if (var16.itemOption.length > 0 && var16.itemOption[0] != null && var16.itemOption[0].optionTemplate.id != 102 && var16.itemOption[0].optionTemplate.id != 107) {
                        var21 = var21 + var16.itemOption[0].getOptionString();
                     }

                     mFont var18 = mFont.tahoma_7_blue;
                     if (var16.compare < 0 && var16.template.type != 5) {
                        var18 = mFont.tahoma_7_red;
                     }

                     var18.drawString(var1, var21, var6 + 5, var7 + 11, 0);
                  }

                  SmallImage.drawSmallImage(var1, var16.template.iconID, var9 + 17, var10 + var11 / 2, 0, 3);
                  if (var16.itemOption != null) {
                     for(var8 = 0; var8 < var16.itemOption.length; ++var8) {
                        this.a(var1, var16.itemOption[var8].optionTemplate.id, var9, var10, var11);
                     }

                     for(var8 = 0; var8 < var16.itemOption.length; ++var8) {
                        a(var1, var16.itemOption[var8].optionTemplate.id, var16.itemOption[var8].param, var9, var10, 34, var11);
                     }
                  }

                  if (var16.quantity > 1) {
                     mFont.tahoma_7_yellow.drawString(var1, "" + var16.quantity, var9 + 34, var10 + var11 - mFont.tahoma_7_yellow.getWidth(), 1);
                  }
               }
            }
         }
      } catch (Exception var21) {
      }

      this.paintScrollArrow(var1);
   }

   private void y(mGraphics var1) {
      if (this.type != 23 && this.type != 24) {
         if (this.type == 20) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.ap, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 22) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.p, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 19) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.bT, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 18) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.bQ, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 13 && this.equals(GameCanvas.panel2)) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.cm, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 12 && GameCanvas.panel2 != null) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.cx, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 11) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.bM, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 16) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.bN, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 15) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, this.topName, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 2 && GameCanvas.panel2 != null) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.cc, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 9) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.fq, this.xScroll + this.wScroll / 2, 59, 2);
         } else if (this.type == 3) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.aG, this.B + this.TAB_W / 2, 59, 2);
         } else if (this.type == 26) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.D, this.B + this.TAB_W / 2, 59, 2);
         } else if (this.type == 14) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            mFont.tahoma_7b_dark.drawString(var1, mResources.fv, this.B + this.TAB_W / 2, 59, 2);
         } else if (this.type == 4) {
            mFont.tahoma_7b_dark.drawString(var1, mResources.cl, this.B + this.TAB_W / 2, 59, 2);
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
         } else if (this.type == 7) {
            mFont.tahoma_7b_dark.drawString(var1, mResources.fr, this.B + this.TAB_W / 2, 59, 2);
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
         } else if (this.type == 17) {
            mFont.tahoma_7b_dark.drawString(var1, mResources.fC, this.B + this.TAB_W / 2, 59, 2);
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
         } else if (this.type == 8) {
            mFont.tahoma_7b_dark.drawString(var1, mResources.ad, this.B + this.TAB_W / 2, 59, 2);
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
         } else if (this.type == 10) {
            mFont.tahoma_7b_dark.drawString(var1, mResources.fs, this.B + this.TAB_W / 2, 59, 2);
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
         } else if (this.type == 27) {
            var1.setColor(13524492);
            var1.fillRect(this.X + 1, 78, this.W - 2, 1);
            String title = BasePanel.getCurrentTitle();
            mFont.tahoma_7b_dark.drawString(var1, title, this.xScroll + this.wScroll / 2, 59, 2);
            String subtitle = BasePanel.getCurrentSubtitle();
            if (!StringUtils.isEmpty(subtitle)) {
               mFont.tahoma_7b_dark.drawString(var1, subtitle, this.xScroll + this.wScroll / 2, 71, 2);
            }
         } else {
            if (this.currentTabIndex == 3 && this.mainTabName.length != 4) {
               var1.translate(-this.cmx, 0);
            }

            for(int var2 = 0; var2 < this.currentTabName.length; ++var2) {
               var1.setColor(var2 == this.currentTabIndex ? 6805896 : 16773296);
               PopUp.paintPopUp(var1, this.B + var2 * this.TAB_W, 52, this.TAB_W - 1, 25, var2 == this.currentTabIndex ? 1 : 0, true);
               if (var2 == this.ce) {
                  var1.drawImage(ItemMap.imageFlare, this.B + var2 * this.TAB_W + this.TAB_W / 2, 62, 3);
               }

               mFont var3 = var2 == this.currentTabIndex ? mFont.tahoma_7_green2 : mFont.tahoma_7_grey;
               if (!this.currentTabName[var2][1].equals("")) {
                  var3.drawString(var1, this.currentTabName[var2][0], this.B + var2 * this.TAB_W + this.TAB_W / 2, 53, 2);
                  var3.drawString(var1, this.currentTabName[var2][1], this.B + var2 * this.TAB_W + this.TAB_W / 2, 64, 2);
               } else {
                  var3.drawString(var1, this.currentTabName[var2][0], this.B + var2 * this.TAB_W + this.TAB_W / 2, 59, 2);
               }

               if (this.type == 0 && this.currentTabName.length == 5 && GameScr.aV && GameCanvas.gameTick % 4 == 0) {
                  var1.drawImage(ItemMap.imageFlare, this.B + 3 * this.TAB_W + this.TAB_W / 2, 77, 33);
               }
            }

            var1.setColor(13524492);
            var1.fillRect(1, 78, this.W - 2, 1);
         }
      } else {
         var1.setColor(13524492);
         var1.fillRect(this.X + 1, 78, this.W - 2, 1);
         mFont.tahoma_7b_dark.drawString(var1, mResources.bR, this.xScroll + this.wScroll / 2, 59, 2);
      }

   }

   private static void z(mGraphics var0) {
      mFont.tahoma_7b_white.drawString(var0, "NRO v237", 60, 4, 0, mFont.tahoma_7b_dark);
      mFont.tahoma_7_yellow.drawString(var0, mResources.ao + ": " + Char.myCharz().cName, 60, 16, 0, mFont.tahoma_7_grey);
      if (GameCanvas.loginScr.tfUser.getText().equals("")) {
         String var10000 = mResources.gh;
      } else {
         GameCanvas.loginScr.tfUser.getText();
      }

      mFont.tahoma_7_yellow.drawString(var0, mResources.aq + " " + ServerListScreen.a[ServerListScreen.ipSelect], 60, 27, 0, mFont.tahoma_7_grey);
   }

   private void A(mGraphics var1) {
      this.a(var1, Char.myCharz());
   }

   private void a(mGraphics var1, Char var2) {
      mFont.tahoma_7b_white.drawString(var1, (GameScr.isNewMember != 1 ? "" : "       ") + var2.cName, this.X + 60, 4, 0, mFont.tahoma_7b_dark);
      if (GameScr.isNewMember == 1) {
         SmallImage.drawSmallImage(var1, 5427, this.X + 55, 4, 0, 0);
      }

      if (var2.cMaxStamina > 0) {
         mFont.tahoma_7_yellow.drawString(var1, mResources.eY, this.X + 60, 16, 0, mFont.tahoma_7_grey);
         var1.drawImage(GameScr.aF, this.X + 95, 19, 0);
         int var3 = var2.cStamina * mGraphics.getImageWidth(GameScr.aE) / var2.cMaxStamina;
         var1.setClip(95, this.X + 19, var3, 20);
         var1.drawImage(GameScr.aE, this.X + 95, 19, 0);
      }

      var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
      if (var2.cPower > 0L) {
         mFont.tahoma_7_yellow.drawString(var1, var2.me ? var2.c() : var2.currStrLevel, this.X + 60, 27, 0, mFont.tahoma_7_grey);
      }

      mFont.tahoma_7_yellow.drawString(var1, mResources.power + ": " + NinjaUtil.getMoneys(var2.cPower), this.X + 60, 38, 0, mFont.tahoma_7_grey);
   }

   public final int getCompare(Item var1) {
      if (var1 == null) {
         return -1;
      } else if (!var1.b()) {
         return 0;
      } else if (var1.itemOption == null) {
         return -1;
      } else {
         ItemOption var2;
         if ((var2 = var1.itemOption[0]).optionTemplate.id == 22) {
            var2.optionTemplate = GameScr.gI().iOptionTemplates[6];
            var2.param *= 1000;
         }

         if (var2.optionTemplate.id == 23) {
            var2.optionTemplate = GameScr.gI().iOptionTemplates[7];
            var2.param *= 1000;
         }

         Item var3 = null;

         int var4;
         for(var4 = 0; var4 < Char.myCharz().arrItemBody.length; ++var4) {
            Item var5 = Char.myCharz().arrItemBody[var4];
            if (var2.optionTemplate.id == 22) {
               var2.optionTemplate = GameScr.gI().iOptionTemplates[6];
               var2.param *= 1000;
            }

            if (var2.optionTemplate.id == 23) {
               var2.optionTemplate = GameScr.gI().iOptionTemplates[7];
               var2.param *= 1000;
            }

            if (var5 != null && var5.itemOption != null && var5.template.type == var1.template.type) {
               var3 = var5;
               break;
            }
         }

         if (var3 == null) {
            Res.outz("5");
            return var2.param;
         } else {
            if (var3 != null && var3.itemOption != null) {
               var4 = var2.param - var3.itemOption[0].param;
            } else {
               var4 = var2.param;
            }

            return var4;
         }
      }
   }

   private static void B(mGraphics var0) {
      mFont.tahoma_7b_white.drawString(var0, mResources.aK[TileMap.planetID], 60, 4, 0);
      String var1 = "";
      if (TileMap.mapID >= 135 && TileMap.mapID <= 138) {
         var1 = " " + mResources.m + TileMap.zoneID;
      }

      mFont.tahoma_7_yellow.drawString(var0, TileMap.mapName + var1, 60, 16, 0);
      mFont.tahoma_7b_white.drawString(var0, mResources.fn + ": ", 60, 27, 0);
      if (GameScr.z() >= 0 && GameScr.z() <= TileMap.mapNames.length - 1) {
         mFont.tahoma_7_yellow.drawString(var0, TileMap.mapNames[GameScr.z()], 60, 38, 0);
      } else {
         mFont.tahoma_7_yellow.drawString(var0, mResources.ep, 60, 38, 0);
      }

   }

   private void C(mGraphics var1) {
      mFont.tahoma_7_yellow.drawString(var1, mResources.eU + ": " + Char.myCharz().cHP + " / " + Char.myCharz().cHPFull, this.X + 60, 2, 0, mFont.tahoma_7_grey);
      mFont.tahoma_7_yellow.drawString(var1, mResources.eV + ": " + Char.myCharz().cMP + " / " + Char.myCharz().cMPFull, this.X + 60, 14, 0, mFont.tahoma_7_grey);
      mFont.tahoma_7_yellow.drawString(var1, mResources.eW + ": " + Char.myCharz().cDamFull, this.X + 60, 26, 0, mFont.tahoma_7_grey);
      mFont.tahoma_7_yellow.drawString(var1, mResources.eX + ": " + Char.myCharz().cDefull + ", " + mResources.eZ + ": " + Char.myCharz().cCriticalFull + "%", this.X + 60, 38, 0, mFont.tahoma_7_grey);
   }

   private void paintMap(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(-this.cmxMap, -this.cmxLim);
      var1.drawImage(imgMap, this.xScroll, this.yScroll, 0);
      int var2 = Char.myCharz().head;
      Rms var7 = GameScr.x[var2];
      SmallImage.drawSmallImage(var1, var7.a[Char.CharInfo[0][0][0]].a, this.cy, this.cz + 5, 0, 3);
      byte var8 = 2;
      if (this.cy <= 40) {
         var8 = 0;
      }

      if (this.cy >= 220) {
         var8 = 1;
      }

      mFont.tahoma_7b_yellow.drawString(var1, TileMap.mapName, this.cy, this.cz - 12, var8, mFont.tahoma_7_grey);
      int var3 = -1;
      int var4;
      if (GameScr.z() != -1) {
         for(var4 = 0; var4 < by[TileMap.planetID].length; ++var4) {
            if (by[TileMap.planetID][var4] == GameScr.z()) {
               var3 = var4;
               break;
            }

            var3 = 4;
         }

         if (GameCanvas.gameTick % 4 > 0) {
            var1.drawImage(ItemMap.imageFlare, this.xScroll + bz[TileMap.planetID][var3], this.yScroll + bA[TileMap.planetID][var3], 3);
         }
      }

      int var5;
      int var6;
      if (!GameCanvas.isTouch) {
         var1.drawImage(imgBantay, this.cA, this.cB, StaticObj.TOP_RIGHT);

         for(var4 = 0; var4 < bz[TileMap.planetID].length; ++var4) {
            var5 = bz[TileMap.planetID][var4] + this.xScroll;
            var6 = bA[TileMap.planetID][var4] + this.yScroll;
            if (Res.a(var5 - 15, var6 - 15, 30, 30, this.cA, this.cB)) {
               var8 = 2;
               if (var5 <= 20) {
                  var8 = 0;
               }

               if (var5 >= 220) {
                  var8 = 1;
               }

               mFont.tahoma_7b_yellow.drawString(var1, TileMap.mapNames[by[TileMap.planetID][var4]], var5, var6 - 12, var8, mFont.tahoma_7_grey);
               break;
            }
         }
      } else if (!this.bY) {
         for(var4 = 0; var4 < bz[TileMap.planetID].length; ++var4) {
            var5 = bz[TileMap.planetID][var4] + this.xScroll;
            var6 = bA[TileMap.planetID][var4] + this.yScroll;
            if (Res.a(var5 - 15, var6 - 15, 30, 30, this.bZ, this.ca)) {
               var8 = 2;
               if (var5 <= 30) {
                  var8 = 0;
               }

               if (var5 >= 220) {
                  var8 = 1;
               }

               var1.drawImage(imgBantay, var5, var6, StaticObj.TOP_RIGHT);
               mFont.tahoma_7b_yellow.drawString(var1, TileMap.mapNames[by[TileMap.planetID][var4]], var5, var6 - 12, var8, mFont.tahoma_7_grey);
               break;
            }
         }
      }

      var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
      if (var3 != -1) {
         if (bz[TileMap.planetID][var3] + this.xScroll < this.cmxMap) {
            var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 5, this.xScroll + 5, this.yScroll + this.hScroll / 2 - 4, 0);
         }

         if (this.cmxMap + this.wScroll < bz[TileMap.planetID][var3] + this.xScroll) {
            var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 6, this.xScroll + this.wScroll - 5, this.yScroll + this.hScroll / 2 - 4, StaticObj.TOP_RIGHT);
         }

         if (bA[TileMap.planetID][var3] < this.cmxLim) {
            var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 1, this.xScroll + this.wScroll / 2, this.yScroll + 5, StaticObj.a);
         }

         if (bA[TileMap.planetID][var3] > this.cmxLim + this.hScroll) {
            var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 0, this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll - 5, StaticObj.c);
         }
      }

   }

   private void E(mGraphics var1) {
      int var2 = GameCanvas.h > 300 ? 20 : 15;
      if (ar) {
         GameScr.gI();
         if (!GameScr.e()) {
            GameScr.gI();
            if (!GameScr.f()) {
               var1.drawImage(this.cc == 1 ? GameScr.imgLbtnFocus : GameScr.imgLbtn, this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll - var2, 3);
               mFont.tahoma_7b_dark.drawString(var1, mResources.cl, this.xScroll + this.wScroll / 2, this.yScroll + this.hScroll - (var2 + 5), 2);
            }
         }
      }

      this.cr = this.xScroll + 5;
      this.cs = this.yScroll + 14;
      this.cx = this.cs;
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll - 35);
      if (this.ch != null) {
         if (this.ch.d > 0) {
            var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 1, this.xScroll + this.wScroll - 12, this.yScroll + 3, 0);
         }

         if (this.ch.d < this.ch.l) {
            var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 0, this.xScroll + this.wScroll - 12, this.yScroll + this.hScroll - 45, 0);
         }

         var1.translate(0, -this.ch.d);
      }

      this.cv = 0;
      boolean var3 = false;
      int var4;
      int var10;
      String var9;
      if (Char.myCharz().taskMaint != null) {
         for(var4 = 0; var4 < Char.myCharz().taskMaint.names.length; ++var4) {
            mFont.tahoma_7_grey.drawString(var1, Char.myCharz().taskMaint.names[var4], this.xScroll + this.wScroll / 2, this.cx - 5 + var4 * 12, 2);
            ++this.cv;
         }

         this.cx += (Char.myCharz().taskMaint.names.length - 1) * 12;
         var4 = 0;

         for(var10 = 0; var10 < Char.myCharz().taskMaint.subNames.length; ++var10) {
            mFont var11;
            if (Char.myCharz().taskMaint.subNames[var10] != null) {
               label187: {
                  var4 = var10;
                  var9 = "- " + Char.myCharz().taskMaint.subNames[var10];
                  mGraphics var10001;
                  String var10002;
                  int var10003;
                  int var10004;
                  mFont var10000;
                  if (Char.myCharz().taskMaint.counts[var10] != -1) {
                     if (Char.myCharz().taskMaint.index == var10) {
                        if (Char.myCharz().taskMaint.counts[var10] != 1) {
                           var9 = var9 + " (" + Char.myCharz().taskMaint.count + "/" + Char.myCharz().taskMaint.counts[var10] + ")";
                        }

                        if (Char.myCharz().taskMaint.count != Char.myCharz().taskMaint.counts[var10]) {
                           var11 = mFont.tahoma_7_grey;
                           if (!var3) {
                              var3 = true;
                              (var11 = mFont.tahoma_7_blue).drawString(var1, var9, this.cr + 5 + (var11 == mFont.tahoma_7_blue && GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0), this.cx += 12, 0);
                           } else {
                              var11.drawString(var1, "- ...", this.cr + 5 + (var11 == mFont.tahoma_7_blue && GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0), this.cx += 12, 0);
                           }
                           break label187;
                        }

                        var10000 = mFont.tahoma_7;
                        var10001 = var1;
                        var10002 = var9;
                        var10003 = this.cr;
                        var10004 = 5;
                     } else {
                        if (Char.myCharz().taskMaint.index <= var10) {
                           if (Char.myCharz().taskMaint.counts[var10] != 1) {
                              var9 = var9 + " 0/" + Char.myCharz().taskMaint.counts[var10];
                           }

                           var11 = mFont.tahoma_7_grey;
                           if (!var3) {
                              var3 = true;
                              (var11 = mFont.tahoma_7_blue).drawString(var1, var9, this.cr + 5 + (var11 == mFont.tahoma_7_blue && GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0), this.cx += 12, 0);
                           } else {
                              var11.drawString(var1, "- ...", this.cr + 5 + (var11 == mFont.tahoma_7_blue && GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0), this.cx += 12, 0);
                           }
                           break label187;
                        }

                        if (Char.myCharz().taskMaint.counts[var10] != 1) {
                           var9 = var9 + " (" + Char.myCharz().taskMaint.counts[var10] + "/" + Char.myCharz().taskMaint.counts[var10] + ")";
                        }

                        var10000 = mFont.tahoma_7_white;
                        var10001 = var1;
                        var10002 = var9;
                        var10003 = this.cr;
                        var10004 = 5;
                     }
                  } else if (Char.myCharz().taskMaint.index > var10) {
                     var10000 = mFont.tahoma_7_white;
                     var10001 = var1;
                     var10002 = var9;
                     var10003 = this.cr;
                     var10004 = 5;
                  } else {
                     var11 = mFont.tahoma_7_grey;
                     if (!var3) {
                        var3 = true;
                        (var11 = mFont.tahoma_7_blue).drawString(var1, var9, this.cr + 5 + (var11 == mFont.tahoma_7_blue && GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0), this.cx += 12, 0);
                        break label187;
                     }

                     var10000 = var11;
                     var10001 = var1;
                     var10002 = "- ...";
                     var10003 = this.cr + 5;
                     var10004 = var11 == mFont.tahoma_7_blue && GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0;
                  }

                  var10000.drawString(var10001, var10002, var10003 + var10004, this.cx += 12, 0);
               }

               ++this.cv;
            } else if (Char.myCharz().taskMaint.index <= var10) {
               var9 = "- " + Char.myCharz().taskMaint.subNames[var4];
               var11 = mFont.tahoma_7_grey;
               if (!var3) {
                  var3 = true;
                  var11 = mFont.tahoma_7_blue;
               }

               var11.drawString(var1, var9, this.cr + 5 + (var11 == mFont.tahoma_7_blue && GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0), this.cx += 12, 0);
            }
         }

         this.cx += 5;

         for(var10 = 0; var10 < Char.myCharz().taskMaint.details.length; ++var10) {
            mFont.tahoma_7_green2.drawString(var1, Char.myCharz().taskMaint.details[var10], this.cr + 5, this.cx += 12, 0);
            ++this.cv;
         }
      } else {
         var4 = GameScr.z();
         var10 = GameScr.A();
         if (var4 != -3 && var10 != -3) {
            if (Char.myCharz().taskMaint == null && Char.myCharz().ctaskId == 9 && Char.myCharz().nClass.a == 0) {
               var9 = mResources.aY;
            } else {
               if (var10 < 0 || var4 < 0) {
                  return;
               }

               var9 = mResources.aV[0] + Npc.npcTemplates[var10].name + mResources.aV[1] + TileMap.mapNames[var4] + mResources.aV[2];
            }
         } else {
            var9 = mResources.aV[3];
         }

         String[] var7 = mFont.tahoma_7_white.splitFontArray(var9, 150);

         for(int var8 = 0; var8 < var7.length; ++var8) {
            if (var8 == 0) {
               mFont.tahoma_7_white.drawString(var1, var7[var8], this.cr + 5, this.cx = this.cs, 0);
            } else {
               mFont.tahoma_7_white.drawString(var1, var7[var8], this.cr + 5, this.cx += 12, 0);
            }
         }
      }

      if (this.ch == null) {
         this.ch = new Scroll();
         this.ch.a(this.cv, 12, this.xScroll, this.yScroll, this.wScroll, this.hScroll - var2 - 40, true, 1);
      }

   }

   private void Z() {
      for(int var1 = 0; var1 < this.vItemCombine.size(); ++var1) {
         ((Item)this.vItemCombine.elementAt(var1)).isSelect = false;
      }

      this.vItemCombine.removeAllElements();
   }

   public void hideNow() {
      if (this.timeShow > 0) {
         this.isClose = false;
      } else {
         if (this.isTypeShop()) {
            Char.myCharz().X();
         }

         if (this.chatTField != null && this.type == 13 && this.chatTField.isShow) {
            this.chatTField = null;
         }

         if (this.type == 13 && !this.aS) {
            Service.gI().giaodich((byte)3, -1, (byte)-1, -1);
         }

         Res.outz("HIDE PANELLLLLLLLLLLLLLLLLLLLLL");
         SoundMn.gI();
         GameScr.bs = true;
         TileMap.s = -1;
         imgMap = null;
         System.gc();
         this.bO = false;
         this.isClose = true;
         this.Z();
         Hint.clickNpc();
         GameCanvas.panel2 = null;
         GameCanvas.clearAllPointerEvent();
         GameCanvas.clearKeyPressed();
         this.bP = this.bQ = 0;
         this.bS = false;
         this.isShow = false;
         if ((Char.myCharz().cHP <= 0 || Char.myCharz().statusMe == 14 || Char.myCharz().statusMe == 5) && Char.myCharz().meDead) {
            Command var1 = new Command(mResources.aW[0], 11038, GameScr.gI());
            GameScr.gI().center = var1;
            Char.myCharz().cHP = 0;
         }
      }

   }

   public void hide() {
      if (this.timeShow > 0) {
         this.isClose = false;
      } else {
         if (this.isTypeShop()) {
            Char.myCharz().X();
         }

         if (this.chatTField != null && this.type == 13 && this.chatTField.isShow) {
            this.chatTField = null;
         }

         if (this.type == 13 && !this.aS) {
            Service.gI().giaodich((byte)3, -1, (byte)-1, -1);
         }

         if (this.type == 15) {
            Service.gI().v(-1);
         }

         SoundMn.gI();
         GameScr.bs = true;
         TileMap.s = -1;
         if (imgMap != null) {
            imgMap = null;
         }

         System.gc();
         this.bO = false;
         if (this.type != 4) {
            if (this.type == 24) {
               this.ah();
            } else if (this.type == 23) {
               this.setTypeMain();
            } else if (this.type != 3 && this.type != 14) {
               if (this.type != 18 && this.type != 19 && this.type != 20 && this.type != 21) {
                  if (this.type != 8 && this.type != 11 && this.type != 16) {
                     this.isClose = true;
                  } else {
                     this.at();
                     this.cmx = this.cmtoX = 0;
                  }
               } else {
                  this.setTypeMain();
                  this.cmx = this.cmtoX = 0;
               }
            } else if (this.cH) {
               this.isClose = true;
            } else {
               this.setTypeMain();
               this.cmx = this.cmtoX = 0;
            }
         } else {
            this.setTypeMain();
            this.cmx = this.cmtoX = 0;
         }

         Hint.clickNpc();
         GameCanvas.panel2 = null;
         GameCanvas.clearAllPointerEvent();
         GameCanvas.clearKeyPressed();
         GameCanvas.W = false;
         this.bP = this.bQ = 0;
         this.bS = false;
         if ((Char.myCharz().cHP <= 0 || Char.myCharz().statusMe == 14 || Char.myCharz().statusMe == 5) && Char.myCharz().meDead) {
            Command var1 = new Command(mResources.aW[0], 11038, GameScr.gI());
            GameScr.gI().center = var1;
            Char.myCharz().cHP = 0;
         }
      }

   }

   public void B() {
      if (this.chatTField != null && this.chatTField.isShow) {
         this.chatTField.c();
      } else if (this.cI) {
         ++this.cK;
         if (this.cK == 10) {
            this.cK = 0;
            this.cI = false;
            this.chatTField.tfChat.setText("");
            this.chatTField.strChat = mResources.fF + " ";
            this.chatTField.tfChat.name = mResources.ec;
            this.chatTField.to = "";
            this.chatTField.isShow = true;
            this.chatTField.tfChat.setIputType(1);
            this.chatTField.tfChat.b(10);
            if (GameCanvas.isTouch) {
               this.chatTField.tfChat.a();
            }
         }
      } else if (this.cJ) {
         ++this.cK;
         if (this.cK == 10) {
            this.cK = 0;
            this.cJ = false;
            this.chatTField.tfChat.setText("");
            this.chatTField.strChat = mResources.fG + "  ";
            this.chatTField.tfChat.name = mResources.ec;
            this.chatTField.to = "";
            this.chatTField.isShow = true;
            this.chatTField.tfChat.setIputType(1);
            this.chatTField.tfChat.b(10);
            if (GameCanvas.isTouch) {
               this.chatTField.tfChat.a();
            }
         }
      } else {
         if (this.ch != null) {
            this.ch.b();
         }

         if (this.tabIcon != null && this.tabIcon.k) {
            TabClanIcon var19 = this.tabIcon;
            if (TabClanIcon.f != null) {
               TabClanIcon.f.b();
            }

            if (var19.h != var19.g) {
               var19.i = var19.g - var19.h << 2;
               var19.j += var19.i;
               var19.h += var19.j >> 3;
               var19.j &= 15;
            }

            if (Math.abs(var19.g - var19.h) < 10) {
               var19.h = var19.g;
            }

            if (var19.h >= var19.a + var19.b - 10 && var19.g >= var19.a + var19.b - 10) {
               var19.k = false;
            }
         } else {
            this.V();
            if (this.bU > 0) {
               --this.bU;
               if (this.bU == 0) {
                  this.bo[this.currentTabIndex] = this.selected;
                  MyVector var2;
                  Item var21;
                  switch (this.type) {
                     case 0:
                        Panel var1 = this;

                        try {
                           if (var1.currentTabIndex == 0) {
                              var1.K();
                           }

                           if (var1.currentTabIndex == 1) {
                              var1.ae();
                           }

                           if (var1.currentTabIndex == 2 && var1.selected >= 0) {
                              if (Char.myCharz().statusMe == 14) {
                                 GameCanvas.startOKDlg(mResources.can_not_do_when_die);
                              } else if (var1.selected != 0 && var1.selected != 1 && var1.selected != 2 && var1.selected != 3 && var1.selected != 4 && var1.selected != 5) {
                                 int var24 = var1.selected - 6;
                                 SkillTemplate var6 = Char.myCharz().nClass.b[var24];
                                 Skill var22 = Char.myCharz().getSkill(var6);
                                 Skill var23 = null;
                                 MyVector var26 = new MyVector("");
                                 if (var22 != null) {
                                    if (var22.point == var6.maxPoint) {
                                       var26.addElement(new Command(mResources.cz, var1, 9003, var22.template));
                                       var26.addElement(new Command(mResources.CLOSE, 2));
                                    } else {
                                       var23 = var6.skills[var22.point];
                                       var26.addElement(new Command(mResources.cx, var1, 9002, var23));
                                       var26.addElement(new Command(mResources.cz, var1, 9003, var22.template));
                                    }
                                 } else {
                                    var23 = var6.skills[0];
                                    var26.addElement(new Command(mResources.fi, var1, 9004, var23));
                                 }

                                 GameCanvas.menu.a(var26, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                 var1.a(var6, var22, var23);
                              } else {
                                 label612: {
                                    long var5 = Char.myCharz().cTiemNang;
                                    int var20 = Char.myCharz().cHPGoc;
                                    int var4 = Char.myCharz().cMPGoc;
                                    int var7 = Char.myCharz().cDamGoc;
                                    int var8 = Char.myCharz().cDefGoc;
                                    Char.myCharz();
                                    MyVector var11;
                                    if (var1.selected == 0) {
                                       if (var5 < (long)(Char.myCharz().cHPGoc + 1000)) {
                                          GameCanvas.c(mResources.eJ + Char.myCharz().cTiemNang + mResources.eK + (Char.myCharz().cHPGoc + 1000));
                                          break label612;
                                       }

                                       if (var5 > (long)var20 && var5 < (long)(10 * (2 * (var20 + 1000) + 180) / 2)) {
                                          GameCanvas.startYesNoDlg(mResources.eL + (var20 + 1000) + mResources.eM + Char.myCharz().hpFrom1000TiemNang + mResources.eN, new Command(mResources.eI, var1, 9000, (Object)null), new Command(mResources.bu, var1, 4007, (Object)null));
                                          break label612;
                                       }

                                       if (var5 >= (long)(10 * (2 * (var20 + 1000) + 180) / 2) && var5 < (long)(100 * (2 * (var20 + 1000) + 1980) / 2)) {
                                          (var11 = new MyVector("")).addElement(new Command(mResources.eI + "\n" + Char.myCharz().hpFrom1000TiemNang + mResources.eU + "\n-" + Res.b((long)(var20 + 1000)), var1, 9000, (Object)null));
                                          var11.addElement(new Command(mResources.eI + "\n" + 10 * Char.myCharz().hpFrom1000TiemNang + mResources.eU + "\n-" + Res.b((long)(10 * (2 * (var20 + 1000) + 180) / 2)), var1, 9006, (Object)null));
                                          GameCanvas.menu.a(var11, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                          var1.d(var1.selected);
                                       }

                                       if (var5 >= (long)(100 * (2 * (var20 + 1000) + 1980) / 2)) {
                                          (var11 = new MyVector("")).addElement(new Command(mResources.eI + "\n" + Char.myCharz().hpFrom1000TiemNang + mResources.eU + "\n-" + Res.b((long)(var20 + 1000)), var1, 9000, (Object)null));
                                          var11.addElement(new Command(mResources.eI + "\n" + 10 * Char.myCharz().hpFrom1000TiemNang + mResources.eU + "\n-" + Res.b((long)(10 * (2 * (var20 + 1000) + 180) / 2)), var1, 9006, (Object)null));
                                          var11.addElement(new Command(mResources.eI + "\n" + 100 * Char.myCharz().hpFrom1000TiemNang + mResources.eU + "\n-" + Res.b((long)(100 * (2 * (var20 + 1000) + 1980) / 2)), var1, 9007, (Object)null));
                                          GameCanvas.menu.a(var11, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                          var1.d(var1.selected);
                                       }
                                    }

                                    if (var1.selected == 1) {
                                       if (Char.myCharz().cTiemNang < (long)(Char.myCharz().cMPGoc + 1000)) {
                                          GameCanvas.startOKDlg(mResources.eJ + Char.myCharz().cTiemNang + mResources.eK + (Char.myCharz().cMPGoc + 1000));
                                          break label612;
                                       }

                                       if (var5 > (long)var4 && var5 < (long)(10 * (2 * (var4 + 1000) + 180) / 2)) {
                                          GameCanvas.startYesNoDlg(mResources.eL + (var4 + 1000) + mResources.eM + Char.myCharz().mpFrom1000TiemNang + mResources.eO, new Command(mResources.eI, var1, 9000, (Object)null), new Command(mResources.bu, var1, 4007, (Object)null));
                                          break label612;
                                       }

                                       if (var5 >= (long)(10 * (2 * (var4 + 1000) + 180) / 2) && var5 < (long)(100 * (2 * (var4 + 1000) + 1980) / 2)) {
                                          (var11 = new MyVector("")).addElement(new Command(mResources.eI + "\n" + Char.myCharz().mpFrom1000TiemNang + mResources.eV + "\n-" + Res.b((long)(var20 + 1000)), var1, 9000, (Object)null));
                                          var11.addElement(new Command(mResources.eI + "\n" + 10 * Char.myCharz().mpFrom1000TiemNang + mResources.eV + "\n-" + Res.b((long)(10 * (2 * (var20 + 1000) + 180) / 2)), var1, 9006, (Object)null));
                                          GameCanvas.menu.a(var11, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                          var1.d(var1.selected);
                                       }

                                       if (var5 >= (long)(100 * (2 * (var4 + 1000) + 1980) / 2)) {
                                          (var11 = new MyVector("")).addElement(new Command(mResources.eI + "\n" + Char.myCharz().mpFrom1000TiemNang + mResources.eV + "\n-" + Res.b((long)(var4 + 1000)), var1, 9000, (Object)null));
                                          var11.addElement(new Command(mResources.eI + "\n" + 10 * Char.myCharz().mpFrom1000TiemNang + mResources.eV + "\n-" + Res.b((long)(10 * (2 * (var4 + 1000) + 180) / 2)), var1, 9006, (Object)null));
                                          var11.addElement(new Command(mResources.eI + "\n" + 100 * Char.myCharz().mpFrom1000TiemNang + mResources.eV + "\n-" + Res.b((long)(100 * (2 * (var4 + 1000) + 1980) / 2)), var1, 9007, (Object)null));
                                          GameCanvas.menu.a(var11, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                          var1.d(var1.selected);
                                       }
                                    }

                                    if (var1.selected == 2) {
                                       if (Char.myCharz().cTiemNang < (long)(Char.myCharz().cDamGoc * Char.myCharz().cB)) {
                                          GameCanvas.startOKDlg(mResources.eJ + Char.myCharz().cTiemNang + mResources.eK + var7 * 100);
                                          break label612;
                                       }

                                       if (var5 > (long)var7 && var5 < (long)(10 * (var7 * 2 + 9) / 2 * Char.myCharz().cB)) {
                                          GameCanvas.startYesNoDlg(mResources.eL + var7 * 100 + mResources.eM + Char.myCharz().damFrom1000TiemNang + mResources.eP, new Command(mResources.eI, var1, 9000, (Object)null), new Command(mResources.bu, var1, 4007, (Object)null));
                                          break label612;
                                       }

                                       if (var5 >= (long)(10 * (var7 * 2 + 9) / 2 * Char.myCharz().cB) && var5 < (long)(100 * (var7 * 2 + 99) / 2 * Char.myCharz().cB)) {
                                          (var11 = new MyVector("")).addElement(new Command(mResources.eI + "\n" + Char.myCharz().damFrom1000TiemNang + "\n" + mResources.eW + "\n-" + Res.b((long)(var7 * 100)), var1, 9000, (Object)null));
                                          var11.addElement(new Command(mResources.eI + "\n" + 10 * Char.myCharz().damFrom1000TiemNang + "\n" + mResources.eW + "\n-" + Res.b((long)(10 * (var7 * 2 + 9) / 2 * Char.myCharz().cB)), var1, 9006, (Object)null));
                                          GameCanvas.menu.a(var11, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                          var1.d(var1.selected);
                                       }

                                       if (var5 >= (long)(100 * (var7 * 2 + 99) / 2 * Char.myCharz().cB)) {
                                          (var11 = new MyVector("")).addElement(new Command(mResources.eI + "\n" + Char.myCharz().damFrom1000TiemNang + "\n" + mResources.eW + "\n-" + Res.b((long)(var7 * 100)), var1, 9000, (Object)null));
                                          var11.addElement(new Command(mResources.eI + "\n" + 10 * Char.myCharz().damFrom1000TiemNang + "\n" + mResources.eW + "\n-" + Res.b((long)(10 * (var7 * 2 + 9) / 2 * Char.myCharz().cB)), var1, 9006, (Object)null));
                                          var11.addElement(new Command(mResources.eI + "\n" + 100 * Char.myCharz().damFrom1000TiemNang + "\n" + mResources.eW + "\n-" + Res.b((long)(100 * (var7 * 2 + 99) / 2 * Char.myCharz().cB)), var1, 9007, (Object)null));
                                          GameCanvas.menu.a(var11, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                          var1.d(var1.selected);
                                       }
                                    }

                                    long var27;
                                    if (var1.selected == 3) {
                                       if (Char.myCharz().cTiemNang < (long)('썐' + Char.myCharz().cDefGoc * 1000)) {
                                          GameCanvas.startOKDlg(mResources.eJ + NinjaUtil.getMoneys(Char.myCharz().cTiemNang) + mResources.eK + NinjaUtil.getMoneys((long)('썐' + Char.myCharz().cDefGoc * 1000)));
                                       } else {
                                          var27 = 1L * (long)(2 * (var8 + 5)) / 2L * 100000L;
                                          long var13 = 10L * (long)(2 * (var8 + 5) + 9) / 2L * 100000L;
                                          long var15 = 100L * (long)(2 * (var8 + 5) + 99) / 2L * 100000L;
                                          mResources.eL = mResources.eI;
                                          (var2 = new MyVector("")).addElement(new Command(mResources.eL + "\n1 " + mResources.eX + "\n" + Res.b(var27), var1, 9000, (Object)null));
                                          var2.addElement(new Command(mResources.eL + "\n10 " + mResources.eX + "\n" + Res.b(var13), var1, 9006, (Object)null));
                                          var2.addElement(new Command(mResources.eL + "\n100 " + mResources.eX + "\n" + Res.b(var15), var1, 9007, (Object)null));
                                          GameCanvas.menu.a(var2, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                          var1.d(var1.selected);
                                       }
                                    } else if (var1.selected == 4) {
                                       int var28;
                                       if ((var28 = Char.myCharz().cCriticalGoc) > cn.length - 1) {
                                          var28 = cn.length - 1;
                                       }

                                       var27 = cn[var28];
                                       if (Char.myCharz().cTiemNang < var27) {
                                          GameCanvas.startOKDlg(mResources.eJ + Res.b(Char.myCharz().cTiemNang) + mResources.eK + Res.b(var27));
                                       } else {
                                          GameCanvas.startYesNoDlg(mResources.eL + Res.a(var27) + mResources.eM + Char.myCharz().criticalFrom1000Tiemnang + mResources.eQ, new Command(mResources.eI, var1, 9000, (Object)null), new Command(mResources.bu, var1, 4007, (Object)null));
                                       }
                                    } else if (var1.selected == 5) {
                                       Service.gI().a((byte)0);
                                    }
                                 }
                              }
                           }

                           if (var1.currentTabIndex == 3) {
                              if (var1.mainTabName.length == 4) {
                                 var1.ag();
                              } else {
                                 var1.bK = null;
                                 var1.cG = null;
                                 if (var1.selected < 0) {
                                    var1.bM = -1;
                                 } else {
                                    MyVector var25;
                                    if (Char.myCharz().clan == null) {
                                       if (var1.selected == 0) {
                                          if (var1.bM == 0) {
                                             var1.chatTField.strChat = mResources.ds;
                                             var1.chatTField.tfChat.name = mResources.dt;
                                             var1.chatTField.to = "";
                                             var1.chatTField.isShow = true;
                                             var1.chatTField.tfChat.isFocus = true;
                                             var1.chatTField.tfChat.setIputType(0);
                                             if (GameCanvas.isTouch) {
                                                var1.chatTField.tfChat.a();
                                             }
                                          } else if (var1.bM == 1) {
                                             InfoDlg.a();
                                             var1.chatTField.strChat = mResources.dv;
                                             var1.chatTField.tfChat.name = mResources.ds;
                                             var1.chatTField.to = "";
                                             var1.chatTField.isShow = true;
                                             var1.chatTField.tfChat.setIputType(0);
                                             if (GameCanvas.isTouch) {
                                                var1.chatTField.tfChat.a();
                                             }

                                             Service.gI().a((byte)1, (byte)-1, (String)((String)null));
                                          }
                                       } else if (var1.selected != -1) {
                                          if (var1.selected == 1) {
                                             if (var1.ak) {
                                                Service.gI().a("");
                                             } else if (var1.am && var1.bC != null) {
                                                GameCanvas.startYesNoDlg(mResources.dx + var1.bC.c, new Command(mResources.YES, var1, 4000, var1.bC), new Command(mResources.NO, var1, 4005, var1.bC));
                                             }
                                          } else if (var1.ak) {
                                             var1.bC = var1.Y();
                                             if (var1.bC != null) {
                                                (var25 = new MyVector("")).addElement(new Command(mResources.dz, var1, 4000, var1.bC));
                                                var25.addElement(new Command(mResources.dA, var1, 4001, var1.bC));
                                                GameCanvas.menu.a(var25, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                                var1.a(var1.Y());
                                             }
                                          } else if (var1.am) {
                                             var1.bE = var1.W();
                                             if (var1.bE != null) {
                                                (var25 = new MyVector("")).addElement(new Command(mResources.CLOSE, var1, 8000, var1.bC));
                                                GameCanvas.menu.a(var25, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                                GameCanvas.menu.a(var25, 0, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                                var1.a(var1.bE);
                                             }
                                          }
                                       }
                                    } else if (var1.selected == 0) {
                                       if (var1.isMessage) {
                                          if (var1.bM == 0) {
                                             if (var1.myMember.size() > 1) {
                                                var1.chatTField.strChat = mResources.du;
                                                var1.chatTField.tfChat.name = mResources.bp;
                                                var1.chatTField.to = "";
                                                var1.chatTField.isShow = true;
                                                var1.chatTField.tfChat.isFocus = true;
                                                var1.chatTField.tfChat.setIputType(0);
                                                if (GameCanvas.isTouch) {
                                                   var1.chatTField.tfChat.a();
                                                }
                                             } else {
                                                var1.member = null;
                                                var1.ak = false;
                                                var1.am = true;
                                                var1.isMessage = false;
                                                var1.currentListLength = var1.myMember.size() + 2;
                                                var1.initTabClans();
                                             }
                                          }

                                          if (var1.bM == 1) {
                                             Service.gI().clanMessage(1, (String)null, -1);
                                          }

                                          if (var1.bM == 2) {
                                             var1.member = null;
                                             var1.ak = false;
                                             var1.am = true;
                                             var1.isMessage = false;
                                             var1.currentListLength = var1.myMember.size() + 2;
                                             var1.initTabClans();
                                             var1.M();
                                          }
                                       } else if (var1.am) {
                                          if (var1.bM == 0) {
                                             var1.ak = false;
                                             var1.am = false;
                                             var1.isMessage = true;
                                             var1.currentListLength = ClanMessage.vMessage.size() + 2;
                                             var1.initTabClans();
                                          }

                                          if (var1.bM == 1) {
                                             if (var1.myMember.size() > 1) {
                                                Service.gI().b();
                                             } else {
                                                var1.ai();
                                             }
                                          }

                                          if (var1.bM == 2) {
                                             if (var1.myMember.size() > 1) {
                                                var1.ai();
                                             } else {
                                                Service.gI().a((byte)3, (byte)-1, (String)((String)null));
                                             }
                                          }

                                          if (var1.bM == 3) {
                                             Service.gI().a((byte)3, (byte)-1, (String)((String)null));
                                          }
                                       }
                                    } else if (var1.selected == 1) {
                                       if (var1.ak) {
                                          Service.gI().a("");
                                       }
                                    } else if (var1.ak) {
                                       var1.bC = var1.Y();
                                       if (var1.bC != null) {
                                          (var25 = new MyVector("")).addElement(new Command(mResources.dA, var1, 4001, var1.bC));
                                          GameCanvas.menu.a(var25, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                          var1.a(var1.Y());
                                       }
                                    } else if (var1.am) {
                                       Res.outz("TOI DAY 1");
                                       var1.bE = var1.W();
                                       if (var1.bE != null) {
                                          var25 = new MyVector("");
                                          Res.outz("TOI DAY 2");
                                          if (var1.member != null) {
                                             var25.addElement(new Command(mResources.CLOSE, var1, 8000, (Object)null));
                                             Res.outz("TOI DAY 3");
                                          } else if (var1.myMember != null) {
                                             Res.outz("TOI DAY 4");
                                             Res.outz("my role= " + Char.myCharz().aj);
                                             if (Char.myCharz().charID == var1.bE.ID || Char.myCharz().aj == 2) {
                                                var25.addElement(new Command(mResources.CLOSE, var1, 8000, var1.bE));
                                             }

                                             if (Char.myCharz().aj < 2 && Char.myCharz().charID != var1.bE.ID) {
                                                Res.outz("TOI DAY");
                                                if (var1.bE.g == 0 || var1.bE.g == 1) {
                                                   var25.addElement(new Command(mResources.CLOSE, var1, 8000, var1.bE));
                                                }

                                                if (var1.bE.g == 2) {
                                                   var25.addElement(new Command(mResources.dB, var1, 5002, var1.bE));
                                                }

                                                if (Char.myCharz().aj == 0) {
                                                   var25.addElement(new Command(mResources.dC, var1, 5001, var1.bE));
                                                   if (var1.bE.g == 1) {
                                                      var25.addElement(new Command(mResources.dD, var1, 5003, var1.bE));
                                                   }
                                                }
                                             }

                                             if (Char.myCharz().aj < var1.bE.g) {
                                                var25.addElement(new Command(mResources.dE, var1, 5004, var1.bE));
                                             }
                                             var25.addElement(new Command(mResources.den, var1, 8005, var1.bE.ID));
                                          }

                                          GameCanvas.menu.a(var25, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                          var1.a(var1.bE);
                                       }
                                    } else if (var1.isMessage) {
                                       var1.bD = var1.X();
                                       if (var1.bD != null) {
                                          if (var1.bD.type == 0) {
                                             (var25 = new MyVector("")).addElement(new Command(mResources.CLOSE, var1, 8000, var1.bD));
                                             (var25 = new MyVector("")).addElement(new Command(mResources.den, var1, 8005, var1.bD.playerId));
                                             GameCanvas.menu.a(var25, var1.X, (var1.selected + 1) * var1.ITEM_HEIGHT - var1.cmy + var1.yScroll);
                                             var1.a(var1.bD);
                                          } else if (var1.bD.type == 1) {
                                             if (var1.bD.playerId != Char.myCharz().charID && var1.bM != -1) {
                                                Service.gI().clanDonate(var1.bD.id);
                                             }
                                          } else if (var1.bD.type == 2 && var1.bD.k != null) {
                                             if (var1.bM == 0) {
                                                Service.gI().a(var1.bD.id, (byte)1);
                                             } else if (var1.bM == 1) {
                                                Service.gI().a(var1.bD.id, (byte)0);
                                             }
                                          }
                                       }
                                    }

                                    if (GameCanvas.isTouch) {
                                       var1.bM = -1;
                                       var1.selected = -1;
                                    }
                                 }
                              }
                           }

                           if (var1.currentTabIndex == 4) {
                              var1.ag();
                           }
                        } catch (Exception var17) {
                           var17.printStackTrace();
                        }
                        break;
                     case 1:
                     case 17:
                        this.bB = null;
                        if (this.selected < 0) {
                           break;
                        }

                        var2 = new MyVector("");
                        if (this.currentTabIndex < this.currentTabName.length - (GameCanvas.panel2 != null ? 0 : 1) && this.type != 17) {
                           this.bB = Char.myCharz().arrItemShop[this.currentTabIndex][this.selected];
                           if (this.bB != null) {
                              if (this.bB.y) {
                                 if (this.bB.s > 0) {
                                    var2.addElement(new Command(mResources.ev + "\n" + Res.b((long)this.bB.s), this, 3005, this.bB));
                                 }
                              } else if (this.typeShop == 4) {
                                 var2.addElement(new Command(mResources.cn, this, 30001, this.bB));
                                 var2.addElement(new Command(mResources.bj, this, 30002, this.bB));
                                 var2.addElement(new Command(mResources.co, this, 30003, this.bB));
                              } else if (this.bB.n == 0 && this.bB.p == 0) {
                                 if (this.bB.j != 0L) {
                                    var2.addElement(new Command(mResources.eu + "\n" + Res.a(this.bB.j) + " \n" + mResources.ff, this, 3004, this.bB));
                                 } else {
                                    var2.addElement(new Command(mResources.cn + "\n" + mResources.en, this, 3000, this.bB));
                                 }
                              } else if (this.typeShop == 8) {
                                 if (this.bB.n > 0) {
                                    var2.addElement(new Command(mResources.ev + "\n" + Res.b((long)this.bB.n) + "\n" + mResources.bC, this, 30001, this.bB));
                                 }

                                 if (this.bB.p > 0) {
                                    var2.addElement(new Command(mResources.ev + "\n" + Res.b((long)this.bB.p) + "\n" + mResources.bD, this, 30002, this.bB));
                                 }
                              } else if (this.typeShop != 2) {
                                 if (this.bB.n > 0) {
                                    var2.addElement(new Command(mResources.ev + "\n" + Res.b((long)this.bB.n) + "\n" + mResources.bC, this, 3000, this.bB));
                                 }

                                 if (this.bB.p > 0) {
                                    var2.addElement(new Command(mResources.ev + "\n" + Res.b((long)this.bB.p) + "\n" + mResources.bD, this, 3001, this.bB));
                                 }
                              } else {
                                 if (this.bB.n != -1) {
                                    var2.addElement(new Command(mResources.ev + "\n" + Res.b((long)this.bB.n) + "\n" + mResources.bC, this, 10016, this.bB));
                                 }

                                 if (this.bB.p != -1) {
                                    var2.addElement(new Command(mResources.ev + "\n" + Res.b((long)this.bB.p) + "\n" + mResources.bD, this, 10017, this.bB));
                                 }
                              }
                           }
                        } else if (this.typeShop == 0) {
                           if (this.selected == 0) {
                              this.a(Char.myCharz().arrItemBody.length + Char.myCharz().arrItemBag.length, false);
                           } else {
                              this.bB = null;
                              if (!a(this.selected, this.bN, Char.myCharz().arrItemBody)) {
                                 if ((var21 = Char.myCharz().arrItemBag[b(this.selected, this.bN, Char.myCharz().arrItemBody)]) != null) {
                                    this.bB = var21;
                                 }
                              } else if ((var21 = Char.myCharz().arrItemBody[c(this.selected, this.bN)]) != null) {
                                 this.bB = var21;
                              }

                              if (this.bB != null) {
                                 var2.addElement(new Command(mResources.ea, this, 3002, this.bB));
                              }
                           }
                        } else {
                           if (this.type == 17) {
                              this.bB = Char.myCharz().arrItemShop[4][this.selected];
                           } else {
                              this.bB = Char.myCharz().arrItemShop[this.currentTabIndex][this.selected];
                           }

                           if (this.bB.v == 0) {
                              if (this.bB.isHaveOption(87)) {
                                 var2.addElement(new Command(mResources.fE, this, 10013, this.bB));
                              } else {
                                 var2.addElement(new Command(mResources.fD, this, 10012, this.bB));
                              }
                           } else if (this.bB.v == 1) {
                              var2.addElement(new Command(mResources.fH, this, 10014, this.bB));
                              var2.addElement(new Command(mResources.fL, this, 10018, this.bB));
                           } else if (this.bB.v == 2) {
                              var2.addElement(new Command(mResources.fI, this, 10015, this.bB));
                           }
                        }

                        if (this.bB != null) {
                           Char.myCharz().a(this.bB.D, this.bB.E, this.bB.F, this.bB.G);
                           GameCanvas.menu.a(var2, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
                           this.b(this.bB);
                        } else {
                           this.CP = null;
                        }
                        break;
                     case 2:
                        this.ao();
                        break;
                     case 3:
                        this.an();
                        break;
                     case 4:
                        if (imgMap != null) {
                           imgMap = null;
                        }

                        TileMap.s = -1;
                        System.gc();
                        SmallImage.loadBigRMS();
                        this.setTypeMain();
                        this.cmx = this.cmtoX = 0;
                     case 5:
                     case 6:
                     case 22:
                     case 24:
                     case 25:
                     default:
                        break;
                     case 7:
                        if (this.equals(GameCanvas.panel2) && GameCanvas.panel.type == 2) {
                           this.ao();
                           return;
                        }

                        this.ae();
                        break;
                     case 8:
                        this.am();
                        break;
                     case 9:
                        this.ad();
                        break;
                     case 10:
                        if (this.selected != -1) {
                           this.ck = true;
                           this.hide();
                        }
                        break;
                     case 11:
                        this.ak();
                        break;
                     case 12:
                        this.ac();
                        break;
                     case 13:
                        this.ab();
                        break;
                     case 14:
                        this.an();
                        break;
                     case 15:
                        this.aa();
                        break;
                     case 16:
                        this.aj();
                        break;
                     case 18:
                        this.al();
                        break;
                     case 19:
                        this.as();
                        break;
                     case 20:
                        this.au();
                        break;
                     case 21:
                        if (this.currentTabIndex == 0) {
                           if (this.selected == -1 || this.selected > Char.myPetz().arrItemBody.length - 1) {
                              break;
                           }

                           var2 = new MyVector("");
                           var21 = Char.myPetz().arrItemBody[this.selected];
                           this.bB = var21;
                           if (this.bB != null) {
                              var2.addElement(new Command(mResources.dY, this, 2006, this.bB));
                              GameCanvas.menu.a(var2, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
                              this.b(this.bB);
                           } else {
                              this.CP = null;
                           }
                        }

                        if (this.currentTabIndex == 1 && this.selected != -1) {
                           if (this.selected == 5) {
                              GameCanvas.startYesNoDlg(mResources.q, new Command(mResources.YES, 888351), new Command(mResources.NO, 2001));
                           } else {
                              Service.gI().petStatus((byte)this.selected);
                              if (this.selected < 4) {
                                 Char.myPetz().petStatus = (byte)this.selected;
                              }
                           }
                        }

                        if (this.currentTabIndex == 2) {
                           this.ae();
                        }
                        break;
                     case 23:
                        if (this.selected != -1) {
                           this.cD = this.selected;
                           ((GameInfo)as.elementAt(this.cD)).d = true;
                           Rms.saveRMSInt(String.valueOf(((GameInfo)as.elementAt(this.cD)).c), 1);
                           String var3 = ((GameInfo)as.elementAt(this.cD)).b;
                           cE = mFont.tahoma_7_grey.splitFontArray(var3, this.wScroll - 40);
                           this.currentListLength = cE.length;
                           this.ITEM_HEIGHT = 16;
                           this.selected = GameCanvas.isTouch ? -1 : 0;
                           this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
                           if (this.cmyLim < 0) {
                              this.cmyLim = 0;
                           }

                           if (this.cmy < 0) {
                              this.cmy = this.cmtoY = 0;
                           }

                           if (this.cmy > this.cmyLim) {
                              this.cmy = this.cmtoY = this.cmyLim;
                           }

                           this.type = 24;
                           this.setType(0);
                        }
                        break;
                     case 26:
                        if (this.selected != -1) {
                           GameCanvas.panel.hide();
                        }
                        break;
                     case 27:
                        if (this.selected != -1) {
                           SettingPanel.handleSelection(this.selected);
                        }
                  }
               }
            }

            for(int var18 = 0; var18 < ClanMessage.vMessage.size(); ++var18) {
               ((ClanMessage)ClanMessage.vMessage.elementAt(var18)).a();
            }

            this.ap();
         }
      }

   }

   private void aa() {
      if (this.selected >= -1) {
         if (this.bH) {
            Service.gI().a(this.topName, (byte)this.selected);
         } else {
            MyVector var1;
            (var1 = new MyVector("")).addElement(new Command(mResources.aL[0], this, 9999, (TopInfo)this.vTop.elementAt(this.selected)));
            GameCanvas.menu.a(var1, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
            TopInfo var2 = (TopInfo)this.vTop.elementAt(this.selected);
            String var3 = "|0|1|" + var2.name;
            var3 = var3 + "\n|1|Top " + var2.rank;
            var3 = var3 + "\n|1|" + var2.info;
            var3 = var3 + "\n|2|" + var2.info2;
            this.CP = new ChatPopup();
            this.a(this.CP, var3);
            this.bK = new int[]{var2.headID, var2.leg, var2.body};
            this.bB = null;
            this.cG = null;
         }
      }

   }

   private void ab() {
      if (this.currentTabIndex == 0 && this.equals(GameCanvas.panel)) {
         this.ae();
      } else {
         MyVector var1;
         if (this.currentTabIndex == 0 && this.equals(GameCanvas.panel2) || this.currentTabIndex == 2) {
            if (this.equals(GameCanvas.panel2)) {
               this.bB = (Item)GameCanvas.panel2.vFriendGD.elementAt(this.selected);
            } else {
               this.bB = (Item)GameCanvas.panel.vFriendGD.elementAt(this.selected);
            }

            Res.outz("toi day select= " + this.selected);
            (var1 = new MyVector("")).addElement(new Command(mResources.CLOSE, this, 8000, this.bB));
            if (this.bB != null) {
               GameCanvas.menu.a(var1, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
               this.b(this.bB);
            } else {
               this.CP = null;
            }
         }

         if (this.currentTabIndex == 1) {
            if (this.selected == this.currentListLength - 3) {
               if (this.aR) {
                  return;
               }

               if (this.chatTField == null) {
                  this.chatTField = new ChatTextField();
                  this.chatTField.tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
                  this.chatTField.a();
                  this.chatTField.parentScreen = GameCanvas.panel;
               }

               this.chatTField.strChat = mResources.eb;
               this.chatTField.tfChat.name = mResources.ec;
               this.chatTField.to = "";
               this.chatTField.isShow = true;
               this.chatTField.tfChat.setIputType(1);
               this.chatTField.tfChat.b(10);
               if (GameCanvas.isTouch) {
                  this.chatTField.tfChat.a();
               }
            } else if (this.selected == this.currentListLength - 2) {
               if (!this.aS) {
                  this.aR = !this.aR;
                  if (this.aR) {
                     Service.gI().giaodich((byte)5, -1, (byte)-1, -1);
                  } else {
                     this.hide();
                     InfoDlg.a();
                     Service.gI().giaodich((byte)3, -1, (byte)-1, -1);
                  }
               } else {
                  this.aS = false;
               }
            } else if (this.selected == this.currentListLength - 1) {
               if (this.aR && !this.aS && this.isFriendLock) {
                  GameCanvas.startYesNoDlg(mResources.et, new Command(mResources.YES, this, 7002, (Object)null), new Command(mResources.NO, this, 4005, (Object)null));
               }
            } else {
               if (this.aR) {
                  return;
               }

               this.bB = (Item)GameCanvas.panel.vMyGD.elementAt(this.selected);
               (var1 = new MyVector("")).addElement(new Command(mResources.CLOSE, this, 8000, this.bB));
               if (this.bB != null) {
                  GameCanvas.menu.a(var1, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
                  this.b(this.bB);
               } else {
                  this.CP = null;
               }
            }
         }

         if (GameCanvas.isTouch) {
            this.selected = -1;
         }
      }

   }

   private void ac() {
      if (this.currentTabIndex == 0) {
         if (this.selected == -1) {
            return;
         }

         if (this.vItemCombine.size() == 0) {
            return;
         }

         if (this.selected == this.vItemCombine.size()) {
            this.cb = -1;
            this.selected = GameCanvas.isTouch ? -1 : 0;
            InfoDlg.a();
            Service.gI().a((byte)1, this.vItemCombine);
            return;
         }

         if (this.selected > this.vItemCombine.size() - 1) {
            return;
         }

         this.bB = (Item)GameCanvas.panel.vItemCombine.elementAt(this.selected);
         MyVector var1;
         (var1 = new MyVector("")).addElement(new Command(mResources.dX, this, 6001, this.bB));
         if (this.bB != null) {
            GameCanvas.menu.a(var1, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
            this.b(this.bB);
         } else {
            this.CP = null;
         }
      }

      if (this.currentTabIndex == 1) {
         this.ae();
      }

   }

   private void ad() {
      if (this.selected >= 0 && Char.myCharz().arrArchive[this.selected].isFinish && !Char.myCharz().arrArchive[this.selected].isRecieve) {
         if (!GameCanvas.isTouch) {
            Service.gI().b(this.selected);
            return;
         }

         if (GameCanvas.o > this.xScroll + this.wScroll - 40) {
            Service.gI().b(this.selected);
         }
      }

   }

   private void ae() {
      Res.outz("fire inventory");
      if (Char.myCharz().statusMe == 14) {
         GameCanvas.startOKDlg(mResources.can_not_do_when_die);
      } else if (this.selected != -1) {
         if (this.selected == 0) {
            this.a(Char.myCharz().arrItemBody.length + Char.myCharz().arrItemBag.length, false);
         } else {
            this.bB = null;
            MyVector var1 = new MyVector("");
            Item var2;
            if (!a(this.selected, this.bN, Char.myCharz().arrItemBody)) {
               if ((var2 = Char.myCharz().arrItemBag[b(this.selected, this.bN, Char.myCharz().arrItemBody)]) != null) {
                  this.bB = var2;
                  if (GameCanvas.panel.type == 12) {
                     var1.addElement(new Command(mResources.ex, this, 6000, this.bB));
                  } else if (GameCanvas.panel.type == 13) {
                     var1.addElement(new Command(mResources.ey, this, 7000, this.bB));
                  } else if (var2.b()) {
                     var1.addElement(new Command(mResources.bl, this, 2000, this.bB));
                     if (Char.myCharz().havePet) {
                        var1.addElement(new Command(mResources.dZ, this, 2005, this.bB));
                     }
                  } else {
                     var1.addElement(new Command(mResources.bl, this, 2001, this.bB));
                  }

                  if (this.bB.template.id != 457 && this.bG != 1) {
                     if (PanelItem.gI().isAutoUsing(this.bB.template.id)) {
                        var1.addElement(new Command("Ngưng Auto\nSử Dụng", PanelItem.gI(), 2, new Integer(this.bB.template.id)));
                     } else {
                        var1.addElement(new Command("Auto\nSử Dụng", PanelItem.gI(), 1, new PanelItem.AutoItem(this.bB.template.id, this.bB.template.name)));
                     }
                  }
               }
            } else if ((var2 = Char.myCharz().arrItemBody[c(this.selected, this.bN)]) != null) {
               this.bB = var2;
               var1.addElement(new Command(mResources.dX, this, 2002, this.bB));
               if (this.bB.b() && GameCanvas.panel.equals(this)) {
                  String fullName = this.bB.getFullName();
                  boolean inSet1 = PanelItem.gI().equipSet1.contains(fullName);
                  boolean inSet2 = PanelItem.gI().equipSet1.contains(fullName);
                  if (!inSet1 && !inSet2) {
                     var1.addElement(new Command("Thêm Vào\nSet 1", PanelItem.gI(), 4, this.bB));
                     var1.addElement(new Command("Thêm Vào\nSet 2", PanelItem.gI(), 5, this.bB));
                  } else if (inSet1 && !inSet2) {
                     var1.addElement(new Command("Xóa Khỏi\nSet 1", PanelItem.gI(), 6, this.bB));
                     var1.addElement(new Command("Thêm Vào\nSet 2", PanelItem.gI(), 5, this.bB));
                  } else if (!inSet1 && inSet2) {
                     var1.addElement(new Command("Thêm Vào\nSet 1", PanelItem.gI(), 4, this.bB));
                     var1.addElement(new Command("Xóa Khỏi\nSet 2", PanelItem.gI(), 7, this.bB));
                  } else if (inSet1 && inSet2) {
                     var1.addElement(new Command("Xóa Khỏi\nSet 1", PanelItem.gI(), 6, this.bB));
                     var1.addElement(new Command("Xóa Khỏi\nSet 2", PanelItem.gI(), 7, this.bB));
                  }
               }
            }

            if (this.bB != null) {
               Char.myCharz().a(this.bB.D, this.bB.E, this.bB.F, this.bB.G);
               if (GameCanvas.panel.type != 12 && GameCanvas.panel.type != 13) {
                  if (this.bG == 0) {
                     var1.addElement(new Command(mResources.dY, this, 2003, this.bB));
                  }

                  if (this.bG == 1) {
                     var1.addElement(new Command(mResources.ea, this, 3002, this.bB));
                  }
               }

               GameCanvas.menu.a(var1, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
               this.b(this.bB);
            } else {
               this.CP = null;
            }
         }
      }

   }

   private void af() {
      this.hide();
      if (RadarScr.list == null || RadarScr.list.size() == 0) {
         Service.gI().b((int)0, (int)-1);
      }

      RadarScr.a().switchToMe();
   }

   private void ag() {
      Res.outz("selected doFireTool trong Panel:" + this.selected);
      if (this.selected >= 0) {
         if (SoundMn.a && this.selected == F.length - 1) {
            Service.gI().w();
         } else {
            LoginScr var10000;
            if (!Char.myCharz().havePet) {
               switch (this.selected) {
                  case 0:
                     this.af();
                     return;
                  case 1:
                     Service.gI().openMenu(54);
                     return;
                  case 2:
                     this.ah();
                     return;
                  case 3:
                     Service.gI().getFlag((byte)0, (byte)-1);
                     InfoDlg.a();
                     return;
                  case 4:
                     if (Char.myCharz().statusMe == 14) {
                        GameCanvas.startOKDlg(mResources.can_not_do_when_die);
                        return;
                     }

                     Service.gI().openUIZone();
                     return;
                  case 5:
                     GameCanvas.endDlg();
                     if (Char.myCharz().checkLuong() < 5) {
                        GameCanvas.startOKDlg(mResources.ez);
                        return;
                     }

                     if (this.chatTField == null) {
                        this.chatTField = new ChatTextField();
                        this.chatTField.tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
                        this.chatTField.a();
                        this.chatTField.parentScreen = GameCanvas.panel;
                     }

                     this.chatTField.strChat = mResources.eA;
                     this.chatTField.tfChat.name = mResources.bp;
                     this.chatTField.to = "";
                     this.chatTField.isShow = true;
                     this.chatTField.tfChat.setIputType(0);
                     if (GameCanvas.isTouch) {
                        this.chatTField.tfChat.a();
                        return;
                     }
                     break;
                  case 6:
                     this.at();
                     return;
                  case 7:
                     this.ar();
                     return;
                  case 8:
                     LoginScr.backToRegister();
                     return;
                  case 9:
                     var10000 = GameCanvas.loginScr;
                     if (LoginScr.isLogin2) {
                        SoundMn.gI();
                        SoundMn.h();
                        return;
                     }
                     break;
                  default:
                     return;
               }
            } else {
               switch (this.selected) {
                  case 0:
                     this.af();
                     return;
                  case 1:
                     Service.gI().openMenu(54);
                     return;
                  case 2:
                     this.ah();
                     return;
                  case 3:
                     InfoDlg.a();
                     Service.gI().petInfo();
                     this.timeShow = 20;
                     if (GameCanvas.w > 2 * WIDTH_PANEL) {
                        (GameCanvas.panel2 = new Panel()).tabName[7] = new String[][]{{""}};
                        GameCanvas.panel2.setTypeBodyOnly();
                        GameCanvas.panel2.show();
                        GameCanvas.panel.setTypePetMain();
                        GameCanvas.panel.show();
                     } else {
                        GameCanvas.panel.setTypePetMain();
                        GameCanvas.panel.show();
                     }

                     return;
                  case 4:
                     Service.gI().getFlag((byte)0, (byte)-1);
                     InfoDlg.a();
                     return;
                  case 5:
                     if (Char.myCharz().statusMe == 14) {
                        GameCanvas.startOKDlg(mResources.can_not_do_when_die);
                        return;
                     }

                     Service.gI().openUIZone();
                     return;
                  case 6:
                     GameCanvas.endDlg();
                     if (Char.myCharz().checkLuong() < 5) {
                        GameCanvas.startOKDlg(mResources.ez);
                        return;
                     }

                     if (this.chatTField == null) {
                        this.chatTField = new ChatTextField();
                        this.chatTField.tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
                        this.chatTField.a();
                        this.chatTField.parentScreen = GameCanvas.panel;
                     }

                     this.chatTField.strChat = mResources.eA;
                     this.chatTField.tfChat.name = mResources.bp;
                     this.chatTField.to = "";
                     this.chatTField.isShow = true;
                     this.chatTField.tfChat.setIputType(0);
                     if (GameCanvas.isTouch) {
                        this.chatTField.tfChat.a();
                        return;
                     }
                     break;
                  case 7:
                     this.at();
                     return;
                  case 8:
                     this.ar();
                     return;
                  case 9:
                     LoginScr.backToRegister();
                     return;
                  case 10:
                     var10000 = GameCanvas.loginScr;
                     if (LoginScr.isLogin2) {
                        SoundMn.gI();
                        SoundMn.h();
                     }
               }
            }
         }
      }

   }

   private void ah() {
      this.currentListLength = as.size();
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.type = 23;
      this.setType(0);
   }

   private void ai() {
      this.chatTField.strChat = mResources.dw;
      this.chatTField.tfChat.name = mResources.dw;
      this.chatTField.to = "";
      this.chatTField.isShow = true;
      this.chatTField.tfChat.isFocus = true;
      this.chatTField.tfChat.setIputType(0);
      if (GameCanvas.isTouch) {
         this.chatTField.tfChat.a();
      }

   }

   public void C() {
      if (this.tabIcon == null) {
         this.tabIcon = new TabClanIcon();
      }

      this.tabIcon.m = this.chatTField.tfChat.getText();
      this.tabIcon.a(false);
      this.chatTField.isShow = false;
   }

   private void b(InfoItem var1) {
      String var2 = "|0|1|" + var1.charInfo.cName;
      var2 = var2 + "\n";
      if (var1.isOnline) {
         var2 = var2 + "|4|1|" + mResources.cM;
      } else {
         var2 = var2 + "|3|1|" + mResources.cN;
      }

      var2 = var2 + "\n--";
      var2 = var2 + "\n|5|" + mResources.power + ": " + var1.a;
      this.CP = new ChatPopup();
      this.a(this.CP, var2);
      this.cG = var1.charInfo;
      this.bB = null;
   }

   private void aj() {
      if (this.selected >= 0 && this.vEnemy.size() != 0) {
         MyVector var1 = new MyVector("");
         this.cF = this.selected;
         var1.addElement(new Command(mResources.bq, this, 10000, (InfoItem)this.vEnemy.elementAt(this.cF)));
         var1.addElement(new Command(mResources.bj, this, 10001, (InfoItem)this.vEnemy.elementAt(this.cF)));
         var1.addElement(new Command(mResources.den, this, 8004, (InfoItem)this.vEnemy.elementAt(this.cF)));
         GameCanvas.menu.a(var1, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
         this.b((InfoItem)this.vEnemy.elementAt(this.selected));
      }

   }

   private void ak() {
      if (this.selected >= 0 && this.vFriend.size() != 0) {
         MyVector var1 = new MyVector("");
         this.cF = this.selected;
         var1.addElement(new Command(mResources.bp, this, 8001, (InfoItem)this.vFriend.elementAt(this.cF)));
         var1.addElement(new Command(mResources.bj, this, 8002, (InfoItem)this.vFriend.elementAt(this.cF)));
         var1.addElement(new Command(mResources.den, this, 8004, (InfoItem)this.vFriend.elementAt(this.cF)));
         GameCanvas.menu.a(var1, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
         this.b((InfoItem)this.vFriend.elementAt(this.selected));
      }

   }

   private void al() {
      if (this.selected >= 0) {
         MyVector var1 = new MyVector("");
         this.cF = this.selected;
         var1.addElement(new Command(mResources.bQ, this, 10030, (Object)null));
         var1.addElement(new Command(mResources.bz, this, 10031, (Object)null));
         GameCanvas.menu.a(var1, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
      }

   }

   private void am() {
      if (this.selected == 0) {
         this.at = !this.at;
         Rms.saveRMSInt("viewchat", this.at ? 1 : 0);
         if (GameCanvas.isTouch) {
            this.selected = -1;
         }
      } else if (this.selected >= 0 && this.bF.size() != 0) {
         MyVector var1 = new MyVector("");
         this.cF = this.selected - 1;
         var1.addElement(new Command(mResources.bp, this, 8001, (InfoItem)this.bF.elementAt(this.cF)));
         var1.addElement(new Command(mResources.cO, this, 8003, (InfoItem)this.bF.elementAt(this.cF)));
         var1.addElement(new Command(mResources.den, this, 8004, (InfoItem)this.bF.elementAt(this.cF)));
         GameCanvas.menu.a(var1, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
         InfoItem var2 = (InfoItem)this.bF.elementAt(this.selected - 1);
         String var3 = "|0|1|" + var2.charInfo.cName;
         var3 = var3 + "\n";
         var3 = var3 + "\n--";
         var3 = var3 + "\n|5|" + Res.a(var2.a, "|", 0)[2];
         this.CP = new ChatPopup();
         this.a(this.CP, var3);
         this.cG = var2.charInfo;
         this.bB = null;
      }

   }

   private void d(int var1) {
      String var2 = "";
      int var3 = 0;
      if (this.selected == 0) {
         var3 = Char.myCharz().cHPGoc + 1000;
      }

      if (this.selected == 1) {
         var3 = Char.myCharz().cMPGoc + 1000;
      }

      if (this.selected == 2) {
         var3 = Char.myCharz().cDamGoc * Char.myCharz().cB;
      }

      if (this.selected == 3) {
         var3 = 500000 + Char.myCharz().cDefGoc * 100000;
      }

      var2 = var2 + "|5|2|" + mResources.bl + " " + var3 + " " + mResources.ff;
      if (var1 == 0) {
         var2 = var2 + "\n|5|2|" + mResources.fj;
      }

      if (var1 == 1) {
         var2 = var2 + "\n|5|2|" + mResources.fk;
      }

      if (var1 == 2) {
         var2 = var2 + "\n|5|2|" + mResources.fl;
      }

      if (var1 == 3) {
         var2 = var2 + "\n|5|2|" + mResources.fl;
      }

      this.bB = null;
      this.bK = null;
      this.cG = null;
      this.idIcon = -1;
      this.CP = new ChatPopup();
      this.a(this.CP, var2);
   }

   private void an() {
      if (this.selected != -1) {
         Res.outz("FIRE ZONE");
         this.cH = true;
         GameCanvas.panel.hide();
      }

   }

   public void a(int var1, int var2) {
      this.CP.d[this.CP.d.length - 1] = mResources.cY + " " + var1 + "/" + var2;
   }

   private void ao() {
      if (this.selected >= 0) {
         this.bB = null;
         MyVector var1 = new MyVector("");
         byte var2;
         if (this.currentTabIndex == 0 && !this.equals(GameCanvas.panel2)) {
            if (this.selected == 0) {
               this.a(Char.myCharz().arrItemBox.length, false);
            } else {
               var2 = (byte)c(this.selected, this.bN);
               Item var3;
               if ((var3 = Char.myCharz().arrItemBox[var2]) != null) {
                  if (this.ai) {
                     var1.addElement(new Command(mResources.dX, this, 1000, var3));
                     var1.addElement(new Command(mResources.bl, this, 2010, var3));
                  } else if (var3.b()) {
                     var1.addElement(new Command(mResources.dX, this, 1000, var3));
                  } else {
                     var1.addElement(new Command(mResources.dX, this, 1000, var3));
                  }

                  this.bB = var3;
               }
            }
         }

         if (this.currentTabIndex == 1 || this.equals(GameCanvas.panel2)) {
            if (this.selected == 0) {
               this.a(Char.myCharz().arrItemBody.length + Char.myCharz().arrItemBag.length, true);
            } else {
               Item[] var4 = Char.myCharz().arrItemBody;
               Item var5;
               if (!a(this.selected, this.bN, var4)) {
                  var2 = (byte)b(this.selected, this.bN, var4);
                  if ((var5 = Char.myCharz().arrItemBag[var2]) != null) {
                     var1.addElement(new Command(mResources.cB, this, 1001, var5));
                     if (var5.b()) {
                        var1.addElement(new Command(mResources.bl, this, 2000, var5));
                     } else {
                        var1.addElement(new Command(mResources.bl, this, 2001, var5));
                     }

                     this.bB = var5;
                  }
               } else if ((var5 = Char.myCharz().arrItemBody[c(this.selected, this.bN)]) != null) {
                  var1.addElement(new Command(mResources.cC, this, 1002, var5));
                  this.bB = var5;
               }
            }
         }

         if (this.bB != null) {
            Char.myCharz().a(this.bB.D, this.bB.E, this.bB.F, this.bB.G);
            if (this.ai) {
               var1.addElement(new Command(mResources.dY, this, 2011, this.bB));
            }

            GameCanvas.menu.a(var1, this.X, (this.selected + 1) * this.ITEM_HEIGHT - this.cmy + this.yScroll);
            this.b(this.bB);
         } else {
            this.CP = null;
         }

         this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      }

   }

   public void a(byte var1, String var2, byte var3, byte var4) {
      GameCanvas.endDlg();
      ItemObject var5;
      (var5 = new ItemObject()).c = var1;
      var5.a = var4;
      var5.b = var3;
      GameCanvas.startYesNoDlg(var2, new Command(mResources.YES, this, 2004, var5), new Command(mResources.NO, this, 4005, (Object)null));
   }

   public void a(byte var1, String var2, short var3) {
      ItemObject var4;
      (var4 = new ItemObject()).c = var1;
      var4.a = var3;
      GameCanvas.startYesNoDlg(var2, new Command(mResources.YES, this, 3003, var4), new Command(mResources.NO, this, 4005, (Object)null));
   }

   public void perform(int var1, Object var2) {
      Res.outz("perform trong Panel:" + var1);
      if (var1 == 9999) {
         TopInfo var3 = (TopInfo)var2;
         Service.gI().v(var3.pId);
      }

      if (var1 == 170391) {
         Rms.clearAll();
         if (mGraphics.zoomLevel > 1) {
            Rms.saveRMSInt("levelScreenKN", 1);
         } else {
            Rms.saveRMSInt("levelScreenKN", 0);
         }

         GameMidlet.instance.exit();
      }

      Item var6;
      if (var1 == 6001) {
         (var6 = (Item)var2).isSelect = false;
         GameCanvas.panel.vItemCombine.removeElement(var6);
         if (GameCanvas.panel.currentTabIndex == 0) {
            GameCanvas.panel.setTabCombine();
         }
      }

      int var4;
      if (var1 == 6000) {
         var6 = (Item)var2;

         for(var4 = 0; var4 < GameCanvas.panel.vItemCombine.size(); ++var4) {
            if (((Item)GameCanvas.panel.vItemCombine.elementAt(var4)).template.id == var6.template.id) {
               GameCanvas.startOKDlg(mResources.ei);
               return;
            }
         }

         var6.isSelect = true;
         GameCanvas.panel.vItemCombine.addElement(var6);
         if (GameCanvas.panel.currentTabIndex == 0) {
            GameCanvas.panel.setTabCombine();
         }
      }

      if (var1 == 7000) {
         if (this.aR) {
            GameCanvas.startOKDlg(mResources.ej);
            return;
         }

         var6 = (Item)var2;

         for(var4 = 0; var4 < GameCanvas.panel.vMyGD.size(); ++var4) {
            if (((Item)GameCanvas.panel.vMyGD.elementAt(var4)).indexUI == var6.indexUI) {
               GameCanvas.startOKDlg(mResources.ei);
               return;
            }
         }

         if (var6.quantity > 1) {
            if (this.chatTField == null) {
               this.chatTField = new ChatTextField();
               this.chatTField.tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
               this.chatTField.a();
               this.chatTField.parentScreen = GameCanvas.panel;
            }

            this.chatTField.strChat = mResources.ef;
            this.chatTField.tfChat.name = mResources.eg;
            this.chatTField.to = "";
            this.chatTField.isShow = true;
            this.chatTField.tfChat.setIputType(1);
            if (GameCanvas.isTouch) {
               this.chatTField.tfChat.a();
            }

            return;
         }

         var6.isSelect = true;
         Item var8;
         (var8 = new Item()).template = var6.template;
         var8.itemOption = var6.itemOption;
         var8.indexUI = var6.indexUI;
         GameCanvas.panel.vMyGD.addElement(var8);
         Service.gI().giaodich((byte)2, -1, (byte)var8.indexUI, var8.quantity);
      }

      if (var1 == 7001) {
         (var6 = (Item)var2).isSelect = false;
         GameCanvas.panel.vMyGD.removeElement(var6);
         if (GameCanvas.panel.currentTabIndex == 1) {
            GameCanvas.panel.setTabGiaoDich(true);
         }

         Service.gI().giaodich((byte)4, -1, (byte)var6.indexUI, -1);
      }

      if (var1 == 7002) {
         this.aS = true;
         GameCanvas.endDlg();
         Service.gI().giaodich((byte)7, -1, (byte)-1, -1);
         this.hide();
      }

      InfoItem var7;
      if (var1 == 8003) {
         var7 = (InfoItem)var2;
         Service.gI().friend((byte)1, var7.charInfo.charID);
      }

      if (var1 == 8002) {
         var7 = (InfoItem)var2;
         Service.gI().friend((byte)2, var7.charInfo.charID);
      }

      if (var1 == 8004) {
         var7 = (InfoItem)var2;
         Service.gI().a(var7.charInfo.charID);
      }

      if (var1 == 8005) {
         Service.gI().a((int)var2);
      }

      if (var1 == 8001) {
         Res.outz("chat player");
         var7 = (InfoItem)var2;
         if (this.chatTField == null) {
            this.chatTField = new ChatTextField();
            this.chatTField.tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
            this.chatTField.a();
            this.chatTField.parentScreen = GameCanvas.panel;
         }

         this.chatTField.strChat = mResources.chat_player;
         this.chatTField.tfChat.name = mResources.cQ + " " + var7.charInfo.cName;
         this.chatTField.to = "";
         this.chatTField.isShow = true;
         this.chatTField.tfChat.isFocus = true;
         this.chatTField.tfChat.setIputType(0);
         if (GameCanvas.isTouch) {
            this.chatTField.tfChat.a();
         }
      }

      if (var1 == 1000) {
         Service.gI().getItem((byte)0, (byte)c(this.selected, this.bN));
      }

      byte var10;
      if (var1 == 1001) {
         var10 = (byte)b(this.selected, this.bN, Char.myCharz().arrItemBody);
         Service.gI().getItem(bi, var10);
      }

      if (var1 == 1003) {
         this.hide();
      }

      if (var1 == 1002) {
         Service.gI().getItem(bj, (byte)c(this.selected, this.bN));
      }

      if (var1 == 2011) {
         Service.gI().useItem((byte)1, (byte)2, (byte)c(this.selected, this.bN), (short)-1);
      }

      if (var1 == 2010) {
         Service.gI().useItem((byte)0, (byte)2, (byte)c(this.selected, this.bN), (short)-1);
         if ((var6 = (Item)var2) != null && (var6.template.id == 193 || var6.template.id == 194)) {
            GameCanvas.panel.hide();
         }
      }

      byte var9;
      if (var1 == 2000) {
         Item[] var12 = Char.myCharz().arrItemBody;
         var9 = (byte)b(this.selected, this.bN, var12);
         Service.gI().getItem(bk, var9);
      }

      boolean var13;
      byte var5;
      if (var1 == 2001) {
         Res.outz("use item");
         var6 = (Item)var2;
         if (!(var13 = a(this.selected, this.bN, Char.myCharz().arrItemBody))) {
            var5 = (byte)b(this.selected, this.bN, Char.myCharz().arrItemBody);
         } else {
            var5 = (byte)c(this.selected, this.bN);
         }

         Service.gI().useItem((byte)0, (byte)(var13 ? 0 : 1), var5, (short)-1);
         if (var6.template.id == 193 || var6.template.id == 194) {
            GameCanvas.panel.hide();
         }
      }

      if (var1 == 2002) {
         Service.gI().getItem(bl, (byte)c(this.selected, this.bN));
      }

      if (var1 == 2003) {
         Res.outz("remove item");
         if (!(var13 = a(this.selected, this.bN, Char.myCharz().arrItemBody))) {
            var9 = (byte)b(this.selected, this.bN, Char.myCharz().arrItemBody);
         } else {
            var9 = (byte)c(this.selected, this.bN);
         }

         Service.gI().useItem((byte)1, (byte)(var13 ? 0 : 1), var9, (short)-1);
      }

      ItemObject var14;
      if (var1 == 2004) {
         GameCanvas.endDlg();
         var9 = (byte)(var14 = (ItemObject)var2).b;
         var5 = (byte)var14.a;
         Service.gI().useItem((byte)(var14.c == 0 ? 3 : 2), var9, var5, (short)-1);
      }

      if (var1 == 2005) {
         var10 = (byte)b(this.selected, this.bN, Char.myCharz().arrItemBody);
         Service.gI().getItem(bm, var10);
      }

      if (var1 == 2006) {
         Char.myPetz();
         var9 = (byte)this.selected;
         Service.gI().getItem(bn, var9);
      }

      if (var1 == 30001) {
         Res.outz("nhan do");
         Service.gI().buyItem((byte)0, this.selected, 0);
      }

      if (var1 == 30002) {
         Res.outz("xoa do");
         Service.gI().buyItem((byte)1, this.selected, 0);
      }

      if (var1 == 30003) {
         Res.outz("nhan tat");
         Service.gI().buyItem((byte)2, this.selected, 0);
      }

      if (var1 == 3000) {
         Res.outz("mua do");
         var6 = (Item)var2;
         Service.gI().buyItem((byte)0, var6.template.id, 0);
      }

      if (var1 == 3001) {
         var6 = (Item)var2;
         GameCanvas.msgdlg.b();
         Service.gI().buyItem((byte)1, var6.template.id, 0);
      }

      if (var1 == 3002) {
         GameCanvas.endDlg();
         if (!(var13 = a(this.selected, this.bN, Char.myCharz().arrItemBody))) {
            var9 = (byte)b(this.selected, this.bN, Char.myCharz().arrItemBody);
         } else {
            var9 = (byte)c(this.selected, this.bN);
         }

         Service.gI().saleItem((byte)0, (byte)(var13 ? 0 : 1), (short)var9);
      }

      if (var1 == 3003) {
         GameCanvas.endDlg();
         var14 = (ItemObject)var2;
         Service.gI().saleItem((byte)1, (byte)var14.c, (short)var14.a);
      }

      if (var1 == 3004) {
         var6 = (Item)var2;
         Service.gI().buyItem((byte)3, var6.template.id, 0);
      }

      if (var1 == 3005) {
         Res.outz("mua do");
         var6 = (Item)var2;
         Service.gI().buyItem((byte)3, var6.template.id, 0);
      }

      Clan var15;
      if (var1 == 4000 && (var15 = (Clan)var2) != null) {
         GameCanvas.endDlg();
         Service.gI().clanMessage(2, (String)null, var15.a);
      }

      if (var1 == 4001 && (var15 = (Clan)var2) != null) {
         InfoDlg.a();
         this.an = mResources.aA;
         Service.gI().e(var15.a);
      }

      if (var1 == 4005) {
         GameCanvas.endDlg();
      }

      if (var1 == 4007) {
         GameCanvas.endDlg();
      }

      if (var1 == 4006) {
         ClanMessage var16 = (ClanMessage)var2;
         Service.gI().clanDonate(var16.id);
      }

      Member var17;
      if (var1 == 5001) {
         var17 = (Member)var2;
         Service.gI().b((int)var17.ID, (byte)0);
      }

      if (var1 == 5002) {
         var17 = (Member)var2;
         Service.gI().b((int)var17.ID, (byte)1);
      }

      if (var1 == 5003) {
         var17 = (Member)var2;
         Service.gI().b((int)var17.ID, (byte)2);
      }

      if (var1 == 5004) {
         var17 = (Member)var2;
         Service.gI().b(var17.ID, (byte)-1);
      }

      if (var1 == 9000) {
         Service.gI().upPotential(this.selected, 1);
         GameCanvas.endDlg();
         InfoDlg.a();
      }

      if (var1 == 9006) {
         Service.gI().upPotential(this.selected, 10);
         GameCanvas.endDlg();
         InfoDlg.a();
      }

      if (var1 == 9007) {
         Service.gI().upPotential(this.selected, 100);
         GameCanvas.endDlg();
         InfoDlg.a();
      }

      Skill var18;
      if (var1 == 9002) {
         if ((var18 = (Skill)var2).template.isSkillSpec()) {
            GameCanvas.startOKDlg(mResources.updSkill);
         } else {
            GameCanvas.startOKDlg(mResources.eR + var18.d + mResources.eS + var18.moreInfo + mResources.eT);
         }
      }

      if (var1 == 9003) {
         if (GameCanvas.isTouch) {
            GameScr.gI();
            GameScr.a((SkillTemplate)var2);
         } else {
            GameScr.gI();
            GameScr.b((SkillTemplate)var2);
         }
      }

      if (var1 == 9004) {
         if ((var18 = (Skill)var2).template.isSkillSpec()) {
            GameCanvas.startOKDlg(mResources.learnSkill);
         } else {
            GameCanvas.startOKDlg(mResources.eR + var18.d + mResources.eS + var18.moreInfo + mResources.eT);
         }
      }

      if (var1 == 10000) {
         var7 = (InfoItem)var2;
         Service.gI().b((byte)1, (int)var7.charInfo.charID);
         GameCanvas.panel.hideNow();
      }

      if (var1 == 10001) {
         var7 = (InfoItem)var2;
         Service.gI().b((byte)2, (int)var7.charInfo.charID);
         InfoDlg.a();
      }

      if (var1 == 10012) {
         if (this.chatTField == null) {
            this.chatTField = new ChatTextField();
            this.chatTField.tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
            this.chatTField.a();
            this.chatTField.parentScreen = GameCanvas.panel2 == null ? GameCanvas.panel : GameCanvas.panel2;
         }

         this.chatTField.tfChat.setIputType(1);
         this.chatTField.tfChat.setText("");
         if (this.bB.quantity == 1) {
            this.chatTField.strChat = mResources.fF;
            this.chatTField.tfChat.name = mResources.ec;
         } else {
            this.chatTField.strChat = mResources.eg + " ";
            this.chatTField.tfChat.name = mResources.eg;
         }

         this.chatTField.tfChat.b(10);
         this.chatTField.to = "";
         this.chatTField.isShow = true;
         this.chatTField.tfChat.setIputType(1);
         if (GameCanvas.isTouch) {
            this.chatTField.tfChat.a();
         }
      }

      if (var1 == 10013) {
         if (this.chatTField == null) {
            this.chatTField = new ChatTextField();
            this.chatTField.tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
            this.chatTField.a();
            this.chatTField.parentScreen = GameCanvas.panel2 == null ? GameCanvas.panel : GameCanvas.panel2;
         }

         this.chatTField.tfChat.setIputType(1);
         this.chatTField.tfChat.setText("");
         if (this.bB.quantity == 1) {
            this.chatTField.strChat = mResources.fG;
            this.chatTField.tfChat.name = mResources.ec;
         } else {
            this.chatTField.strChat = mResources.eg + "  ";
            this.chatTField.tfChat.name = mResources.eg;
         }

         this.chatTField.to = "";
         this.chatTField.isShow = true;
         this.chatTField.tfChat.setIputType(1);
         if (GameCanvas.isTouch) {
            this.chatTField.tfChat.a();
         }
      }

      if (var1 == 10014) {
         var6 = (Item)var2;
         Service.gI().a((byte)1, var6.itemId, (byte)-1, -1, -1);
         InfoDlg.a();
      }

      if (var1 == 10015) {
         var6 = (Item)var2;
         Service.gI().a((byte)2, var6.itemId, (byte)-1, -1, -1);
         InfoDlg.a();
      }

      if (var1 == 10016) {
         var6 = (Item)var2;
         Service.gI().a((byte)3, var6.itemId, (byte)0, var6.n, -1);
         InfoDlg.a();
      }

      if (var1 == 10017) {
         var6 = (Item)var2;
         Service.gI().a((byte)3, var6.itemId, (byte)1, var6.p, -1);
         InfoDlg.a();
      }

      if (var1 == 10018) {
         var6 = (Item)var2;
         Service.gI().a((byte)5, var6.itemId, (byte)-1, -1, -1);
         InfoDlg.a();
      }

      if (var1 == 10019) {
         Session_ME.gI().close();
         Rms.saveRMSString("acc", "");
         Rms.saveRMSString("pass", "");
         GameCanvas.loginScr.tfPass.setText("");
         GameCanvas.loginScr.tfUser.setText("");
         LoginScr var10000 = GameCanvas.loginScr;
         LoginScr.isLogin2 = false;
         GameCanvas.loginScr.switchToMe();
         GameCanvas.endDlg();
         this.hide();
      }

      if (var1 == 10020) {
         GameCanvas.endDlg();
      }

      if (var1 == 10030) {
         Service.gI().getFlag((byte)1, (byte)this.selected);
         GameCanvas.panel.hideNow();
      }

      if (var1 == 10031) {
         Session_ME.gI().close();
      }

      if (var1 == 11000) {
         Service.gI().a((byte)0, this.bB.itemId, (byte)1, this.bB.t, 1);
         GameCanvas.endDlg();
      }

      if (var1 == 11001) {
         Service.gI().a((byte)0, this.bB.itemId, (byte)1, this.bB.t, this.bB.i);
         GameCanvas.endDlg();
      }

      if (var1 == 11002) {
         this.chatTField.isShow = false;
         GameCanvas.endDlg();
      }

   }

   public void onChatFromMe(String var1, String var2) {
      if (this.chatTField.tfChat.getText() != null && !this.chatTField.tfChat.getText().equals("") && !var1.equals("") && var1 != null) {
         if (this.chatTField.strChat.equals(mResources.ds)) {
            InfoDlg.a();
            this.chatTField.isShow = false;
            Service.gI().a(var1);
         } else if (this.chatTField.strChat.equals(mResources.du)) {
            InfoDlg.a();
            this.chatTField.isShow = false;
            Service.gI().clanMessage(0, var1, -1);
         } else if (this.chatTField.strChat.equals(mResources.dv)) {
            if (this.chatTField.tfChat.getText() == "") {
               GameScr.info1.addInfo(mResources.dF, 0);
            } else {
               if (this.tabIcon == null) {
                  this.tabIcon = new TabClanIcon();
               }

               this.tabIcon.m = this.chatTField.tfChat.getText();
               this.tabIcon.a(false);
               this.chatTField.isShow = false;
            }
         } else if (this.chatTField.strChat.equals(mResources.dw)) {
            if (this.chatTField.tfChat.getText() == "") {
               GameScr.info1.addInfo(mResources.dG, 0);
            } else {
               Service.gI().a((byte)4, (byte)((byte)Char.myCharz().clan.b), (String)this.chatTField.tfChat.getText());
               this.chatTField.isShow = false;
            }
         } else {
            int var7;
            if (this.chatTField.strChat.equals(mResources.fV)) {
               try {
                  var7 = Integer.parseInt(this.chatTField.tfChat.getText());
                  this.chatTField.isShow = false;
                  this.chatTField.tfChat.setIputType(0);
                  this.hide();
                  if (this.chatTField.tfChat.getText().length() == 6 && !this.chatTField.tfChat.getText().equals("")) {
                     Service.gI().w(var7);
                     this.chatTField.isShow = false;
                     this.chatTField.tfChat.setIputType(0);
                     this.hide();
                  } else {
                     GameCanvas.startOKDlg(mResources.fW);
                  }
               } catch (Exception e) {
                  GameCanvas.startOKDlg(mResources.R);
               }
            } else if (this.chatTField.strChat.equals(mResources.eA)) {
               if (!this.chatTField.tfChat.getText().equals("")) {
                  Service.gI().chatGlobal(this.chatTField.tfChat.getText());
                  this.chatTField.isShow = false;
                  this.hide();
               }
            } else if (this.chatTField.strChat.equals(mResources.chat_player)) {
               this.chatTField.isShow = false;
               InfoItem var8 = null;
               if (this.type == 8) {
                  var8 = (InfoItem)this.bF.elementAt(this.cF);
               } else if (this.type == 11) {
                  var8 = (InfoItem)this.vFriend.elementAt(this.cF);
               }

               if (var8.charInfo.charID != Char.myCharz().charID) {
                  Service.gI().chatPlayer(var1, var8.charInfo.charID);
               }
            } else if (this.chatTField.strChat.equals(mResources.ef)) {
               try {
                  var7 = Integer.parseInt(this.chatTField.tfChat.getText());
               } catch (Exception var6) {
                  GameCanvas.startOKDlg(mResources.eh);
                  this.chatTField.isShow = false;
                  this.chatTField.tfChat.setIputType(0);
                  return;
               }

               if (var7 > 0 && var7 <= this.bB.quantity) {
                  this.bB.isSelect = true;
                  Item var6;
                  (var6 = new Item()).template = this.bB.template;
                  var6.quantity = var7;
                  var6.indexUI = this.bB.indexUI;
                  var6.itemOption = this.bB.itemOption;
                  GameCanvas.panel.vMyGD.addElement(var6);
                  Service.gI().giaodich((byte)2, -1, (byte)var6.indexUI, var6.quantity);
                  this.chatTField.isShow = false;
                  this.chatTField.tfChat.setIputType(0);
               } else {
                  GameCanvas.startOKDlg(mResources.eh);
                  this.chatTField.isShow = false;
                  this.chatTField.tfChat.setIputType(0);
               }
            } else if (this.chatTField.strChat == mResources.eb) {
               try {
                  var7 = Integer.parseInt(this.chatTField.tfChat.getText());
               } catch (Exception var5) {
                  GameCanvas.startOKDlg(mResources.ed);
                  this.chatTField.isShow = false;
                  this.chatTField.tfChat.setIputType(0);
                  return;
               }

               if ((long)var7 > Char.myCharz().gold) {
                  GameCanvas.startOKDlg(mResources.ee);
                  this.chatTField.isShow = false;
                  this.chatTField.tfChat.setIputType(0);
               } else {
                  this.aQ = var7;
                  Service.gI().giaodich((byte)2, -1, (byte)-1, var7);
                  this.chatTField.isShow = false;
                  this.chatTField.tfChat.setIputType(0);
               }
            } else if (this.chatTField.strChat.equals(mResources.fF)) {
               Service.gI().a((byte)0, this.bB.itemId, (byte)0, Integer.parseInt(this.chatTField.tfChat.getText()), 1);
               this.chatTField.isShow = false;
            } else if (this.chatTField.strChat.equals(mResources.fF + " ")) {
               Service.gI().a((byte)0, this.bB.itemId, (byte)0, Integer.parseInt(this.chatTField.tfChat.getText()), this.bB.i);
               this.chatTField.isShow = false;
            } else if (this.chatTField.strChat.equals(mResources.fG)) {
               this.e(0);
               this.chatTField.isShow = false;
            } else if (this.chatTField.strChat.equals(mResources.fG + "  ")) {
               this.e(1);
               this.chatTField.isShow = false;
            } else if (this.chatTField.strChat.equals(mResources.eg + " ")) {
               this.bB.i = Integer.parseInt(this.chatTField.tfChat.getText());
               if (this.bB.i > this.bB.quantity) {
                  GameCanvas.startOKDlg(mResources.eh);
               } else {
                  this.cI = true;
                  this.chatTField.isShow = false;
               }
            } else if (this.chatTField.strChat.equals(mResources.eg + "  ")) {
               this.bB.i = Integer.parseInt(this.chatTField.tfChat.getText());
               if (this.bB.i > this.bB.quantity) {
                  GameCanvas.startOKDlg(mResources.eh);
                  return;
               }

               this.cJ = true;
               this.chatTField.isShow = false;
            }
         }
      } else {
         this.chatTField.isShow = false;
      }

   }

   public void onCancelChat() {
      this.chatTField.tfChat.setIputType(0);
   }

   public void setCombineEff(int var1) {
      this.cW = var1;
      this.cL = 90;
      Item var2;
      if (this.cW == 0) {
         this.cP = 5;
         this.cM = this.cN = 90;
         this.cV = 2;

         for(var1 = 0; var1 < this.vItemCombine.size(); ++var1) {
            if ((var2 = (Item)this.vItemCombine.elementAt(var1)) != null) {
               if (var2.template.type == 14) {
                  this.dd = var2.template.iconID;
               } else {
                  this.iconID1 = var2.template.iconID;
               }
            }
         }
      } else if (this.cW == 1) {
         this.cP = 2;
         this.cM = this.cN = 0;
         this.cV = 1;

         for(var1 = 0; var1 < this.vItemCombine.size(); ++var1) {
            if ((var2 = (Item)this.vItemCombine.elementAt(var1)) != null) {
               if (var1 == 0) {
                  this.iconID1 = var2.template.iconID;
               } else {
                  this.dd = var2.template.iconID;
               }
            }
         }
      } else if (this.cW == 2) {
         this.cP = 7;
         this.cM = this.cN = 25;
         this.cV = 1;

         for(var1 = 0; var1 < this.vItemCombine.size(); ++var1) {
            if ((var2 = (Item)this.vItemCombine.elementAt(var1)) != null) {
               this.iconID1 = var2.template.iconID;
            }
         }
      } else if (this.cW == 3) {
         this.xS = GameCanvas.hw;
         this.yS = GameCanvas.hh;
         this.cP = 1;
         this.cM = this.cN = 1;
         this.cV = 4;

         for(var1 = 0; var1 < this.vItemCombine.size(); ++var1) {
            if ((var2 = (Item)this.vItemCombine.elementAt(var1)) != null) {
               this.iconID1 = var2.template.iconID;
            }
         }
      } else if (this.cW == 4) {
         this.cP = this.vItemCombine.size();
         this.de = new short[this.cP];
         this.cM = this.cN = 25;
         this.cV = 1;

         for(var1 = 0; var1 < this.vItemCombine.size(); ++var1) {
            if ((var2 = (Item)this.vItemCombine.elementAt(var1)) != null) {
               this.de[var1] = var2.template.iconID;
            }
         }
      }

      this.cQ = 1;
      this.da = true;
      this.ay = false;
      this.db = false;
      this.cO = 360 / this.cP;
      this.cR = new int[this.cP];
      this.cS = new int[this.cP];
      this.cT = new int[this.cP];
      this.cU = new int[this.cP];
      this.aq();
      this.dc = true;
      this.cX = 10;
      this.cY = 30;
      this.cZ = 10;
      this.a(this.idNPC, mResources.B);
   }

   private void ap() {
      --this.cX;
      if (this.cX < 0) {
         this.cX = 0;
      }

      --this.cY;
      if (this.cY < 0) {
         this.cY = 0;
      }

      if (this.cX == 0) {
         if (!this.db) {
            if (this.cV > 0) {
               if (this.combineSuccess != -1) {
                  if (this.cW == 3) {
                     if (GameCanvas.gameTick % 10 == 0) {
                        EffecMn.addEff(new Effect(21, this.xS - 10, this.yS + 25, 4, 1, 1));
                        --this.cV;
                     }
                  } else {
                     if (GameCanvas.gameTick % 2 == 0) {
                        if (this.da) {
                           if (this.cQ < 40) {
                              this.cQ += 2;
                           }
                        } else if (this.cQ > 10) {
                           this.cQ -= 2;
                        }
                     }

                     if (this.cY == 0) {
                        if (this.da) {
                           if (this.cL > 0) {
                              this.cL -= 5;
                           } else if (GameCanvas.gameTick % 10 == 0) {
                              this.da = false;
                              --this.cV;
                              this.cY = 5;
                              this.cZ = 10;
                           }
                        } else if (this.cL < 90) {
                           this.cL += 5;
                        } else if (GameCanvas.gameTick % 10 == 0) {
                           this.da = true;
                           this.cY = 10;
                        }
                     }

                     this.cM = this.cN;
                     this.cM -= this.cQ;
                     if (this.cM >= 360) {
                        this.cM -= 360;
                     }

                     if (this.cM < 0) {
                        this.cM += 360;
                     }

                     this.cN = this.cM;
                     this.aq();
                  }
               }
            } else if (GameCanvas.gameTick % 20 == 0) {
               this.db = true;
            }

            if (GameCanvas.gameTick % 20 == 0) {
               if (this.cW != 3) {
                  ServerEffect2.a(132, this.xS, this.yS, 2);
               }

               ServerEffect2.a(114, this.xS, this.yS + 20, 2);
               return;
            }
         } else if (this.db) {
            if (this.combineSuccess == 1) {
               if (this.cZ == 10) {
                  EffecMn.addEff(new Effect(22, this.xS - 3, this.yS + 25, 4, 1, 1));
               }

               --this.cZ;
               if (this.cZ < 0) {
                  this.cZ = 0;
               }

               if (this.cL < 300) {
                  this.cL = Res.g(this.cL + 10);
                  if (this.cL == 20) {
                     this.a(this.idNPC, mResources.C);
                  }
               } else if (GameCanvas.gameTick % 20 == 0) {
                  if (GameCanvas.w > 2 * WIDTH_PANEL) {
                     (GameCanvas.panel2 = new Panel()).tabName[7] = new String[][]{{""}};
                     GameCanvas.panel2.setTypeBodyOnly();
                     GameCanvas.panel2.show();
                  }

                  this.combineSuccess = -1;
                  this.ay = true;
                  if (this.cW == 4) {
                     GameCanvas.panel.hideNow();
                  }
               }

               this.aq();
               return;
            }

            if (this.combineSuccess == 0) {
               if (this.cZ == 10) {
                  if (this.cW == 2) {
                     EffecMn.addEff(new Effect(20, this.xS - 3, this.yS + 15, 4, 2, 1));
                  } else {
                     EffecMn.addEff(new Effect(21, this.xS - 10, this.yS + 25, 4, 1, 1));
                  }

                  this.a(this.idNPC, mResources.E);
                  this.dc = false;
               }

               if (!this.dc) {
                  --this.cZ;
                  if (this.cZ < -50) {
                     this.cZ = -50;
                     if (this.cW < 3 && GameCanvas.w > 2 * WIDTH_PANEL) {
                        (GameCanvas.panel2 = new Panel()).tabName[7] = new String[][]{{""}};
                        GameCanvas.panel2.setTypeBodyOnly();
                        GameCanvas.panel2.show();
                     }

                     this.combineSuccess = -1;
                     this.ay = true;
                     if (this.cW == 4) {
                        GameCanvas.panel.hideNow();
                     }
                  }
               }
            }
         }
      }

   }

   private void aq() {
      for(int var1 = 0; var1 < this.cS.length; ++var1) {
         if (this.cM >= 360) {
            this.cM -= 360;
         }

         if (this.cM < 0) {
            this.cM += 360;
         }

         this.cS[var1] = Res.g(this.cL * Res.a(this.cM) / 1024);
         this.cR[var1] = Res.g(this.cL * Res.b(this.cM) / 1024);
         if (this.cM < 90) {
            this.cT[var1] = this.xS + this.cR[var1];
            this.cU[var1] = this.yS - this.cS[var1];
         } else if (this.cM >= 90 && this.cM < 180) {
            this.cT[var1] = this.xS - this.cR[var1];
            this.cU[var1] = this.yS - this.cS[var1];
         } else if (this.cM >= 180 && this.cM < 270) {
            this.cT[var1] = this.xS - this.cR[var1];
            this.cU[var1] = this.yS + this.cS[var1];
         } else {
            this.cT[var1] = this.xS + this.cR[var1];
            this.cU[var1] = this.yS + this.cS[var1];
         }

         this.cM -= this.cO;
      }

   }

   private void a(int var1, String var2) {
      if (this.cW < 3) {
         for(int var3 = 0; var3 < GameScr.vNpc.size(); ++var3) {
            Npc var4;
            if ((var4 = (Npc)GameScr.vNpc.elementAt(var3)).template.npcTemplateId == var1) {
               var4.a(var2);
            }
         }
      }

   }

   private void ar() {
      this.type = 19;
      this.setType(0);
      SoundMn.gI();
      SoundMn.g();
      this.currentListLength = G.length;
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.cmx = this.cmtoX = 0;
   }

   private void F(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);

      for(int var2 = 0; var2 < G.length; ++var2) {
         int var3 = this.xScroll;
         int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var5 = this.wScroll - 1;
         int var6 = this.ITEM_HEIGHT - 1;
         if (var4 - this.cmy <= this.yScroll + this.hScroll && var4 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1.fillRect(var3, var4, var5, var6);
            mFont.tahoma_7b_dark.drawString(var1, G[var2], this.xScroll + 25, var4 + 6, 0);
         }
      }

      this.paintScrollArrow(var1);
   }

   private void as() {
      if (this.selected >= 0) {
         switch (this.selected) {
            case 0:
               SoundMn.gI().b();
               return;
            case 1:
               SoundMn.gI().e();
               return;
            case 2:
               return;
            case 3:
               SoundMn.gI().d();
               return;
            case 4:
               SoundMn.gI().c();
            case 5:
         }
      }

   }

   private void at() {
      this.type = 20;
      this.setType(0);
      if (mSystem.typeClient == 5) {
         aZ = new String[]{mResources.fU, mResources.bM, mResources.bN, mResources.ad};
         if (GameScr.canAutoPlay) {
            aZ = new String[]{mResources.fU, mResources.bM, mResources.bN, mResources.ad, mResources.p};
         }
      } else {
         aZ = new String[]{mResources.fU, mResources.bM, mResources.bN, mResources.ad, mResources.fQ};
         if (GameScr.canAutoPlay) {
            aZ = new String[]{mResources.fU, mResources.bM, mResources.bN, mResources.ad, mResources.fQ, mResources.p};
         }

         if ((mSystem.typeClient == 2 || mSystem.typeClient == 7) && mResources.language != 2) {
            aZ = new String[]{mResources.fU, mResources.bM, mResources.bN, mResources.ad, mResources.fQ};
            if (GameScr.canAutoPlay) {
               aZ = new String[]{mResources.fU, mResources.bM, mResources.bN, mResources.ad, mResources.fQ, mResources.p};
            }
         }
      }

      this.currentListLength = aZ.length;
      this.ITEM_HEIGHT = 24;
      this.selected = GameCanvas.isTouch ? -1 : 0;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.cmx = this.cmtoX = 0;
   }

   private void G(mGraphics var1) {
      var1.setClip(this.xScroll, this.yScroll, this.wScroll, this.hScroll);
      var1.translate(0, -this.cmy);

      for(int var2 = 0; var2 < aZ.length; ++var2) {
         int var3 = this.xScroll;
         int var4 = this.yScroll + var2 * this.ITEM_HEIGHT;
         int var5 = this.wScroll - 1;
         int var6 = this.ITEM_HEIGHT - 1;
         if (var4 - this.cmy <= this.yScroll + this.hScroll && var4 - this.cmy >= this.yScroll - this.ITEM_HEIGHT) {
            var1.setColor(var2 == this.selected ? 16383818 : 15196114);
            var1.fillRect(var3, var4, var5, var6);
            mFont.tahoma_7b_dark.drawString(var1, aZ[var2], this.xScroll + this.wScroll / 2, var4 + 6, 2);
         }
      }

      this.paintScrollArrow(var1);
   }

   private void au() {
      if (this.selected >= 0) {
         switch (this.selected) {
            case 0:
               GameCanvas.endDlg();
               if (this.chatTField == null) {
                  this.chatTField = new ChatTextField();
                  this.chatTField.tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
                  this.chatTField.a();
                  this.chatTField.parentScreen = GameCanvas.panel;
               }

               this.chatTField.tfChat.setText("");
               this.chatTField.strChat = mResources.fV;
               this.chatTField.tfChat.name = mResources.fV;
               this.chatTField.to = "";
               this.chatTField.isShow = true;
               this.chatTField.tfChat.isFocus = true;
               this.chatTField.tfChat.setIputType(1);
               if (GameCanvas.isTouch) {
                  this.chatTField.tfChat.a();
                  return;
               }
               break;
            case 1:
               Service.gI().friend((byte)0, -1);
               InfoDlg.a();
               return;
            case 2:
               Service.gI().b((byte)0, (int)-1);
               InfoDlg.a();
               return;
            case 3:
               this.l();
               if (this.chatTField == null) {
                  this.chatTField = new ChatTextField();
                  this.chatTField.tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
                  this.chatTField.a();
                  this.chatTField.parentScreen = GameCanvas.panel;
                  return;
               }
               break;
            case 4:
               if (mResources.language == 2) {
                  String var1 = "http://dragonball.indonaga.com/coda/?username=" + GameCanvas.loginScr.tfUser.getText();
                  this.hideNow();

                  try {
                     GameMidlet.instance.platformRequest(var1);
                     return;
                  } catch (Exception var3) {
                     var3.toString();
                     return;
                  }
               }

               this.hideNow();
               if (Char.myCharz().taskMaint.taskId <= 10) {
                  GameCanvas.startOKDlg(mResources.fR);
                  return;
               }

               MoneyCharge.gI().switchToMe();
               return;
            case 5:
               this.L();
         }
      }

   }

   public void E() {
      this.type = 25;
      this.setType(0);
      this.av();
      this.currentTabIndex = 0;
   }

   private void av() {
      this.ITEM_HEIGHT = 24;
      this.currentListLength = Char.myCharz().infoSpeacialSkill[this.currentTabIndex].length;
      this.cmyLim = this.currentListLength * this.ITEM_HEIGHT - this.hScroll;
      if (this.cmyLim < 0) {
         this.cmyLim = 0;
      }

      this.cmy = this.cmtoY = this.cmyLast[this.currentTabIndex];
      if (this.cmy < 0) {
         this.cmy = this.cmtoY = 0;
      }

      if (this.cmy > this.cmyLim) {
         this.cmy = this.cmtoY = this.cmyLim;
      }

      this.selected = GameCanvas.isTouch ? -1 : 0;
   }

   public final boolean isTypeShop() {
      return this.type == 1;
   }

   private void e(int var1) {
      try {
         this.bB.t = Integer.parseInt(this.chatTField.tfChat.getText());
      } catch (Exception var4) {
         GameCanvas.startOKDlg(mResources.ed);
         this.chatTField.isShow = false;
         return;
      }

      Command var4 = new Command(mResources.YES, this, var1 == 0 ? 11000 : 11001, (Object)null);
      Command var2 = new Command(mResources.NO, this, 11002, (Object)null);
      GameCanvas.startYesNoDlg(mResources.notiRuby, var4, var2);
   }

   private static int f(int var0) {
      switch (var0) {
         case 1:
            return 2786816;
         case 2:
            return 7078041;
         case 3:
            return 12537346;
         case 4:
            return 1269146;
         case 5:
            return 13279744;
         case 6:
            return 11599872;
         default:
            return -1;
      }
   }

   private static byte g(int var0) {
      if (var0 < 0) {
         return 0;
      } else {
         switch (var0) {
            case 0:
            case 1:
            case 2:
            case 3:
            case 4:
            case 5:
            case 6:
            case 7:
            case 8:
               return 0;
            case 9:
               return 4;
            case 10:
               return 1;
            case 11:
               return 5;
            case 12:
               return 3;
            case 13:
               return 2;
            default:
               return 6;
         }
      }
   }

   private static mFont h(int var0) {
      mFont var1 = mFont.tahoma_7;
      switch (var0) {
         case -1:
            var1 = mFont.tahoma_7;
            break;
         case 0:
            var1 = mFont.tahoma_7b_dark;
            break;
         case 1:
            var1 = mFont.tahoma_7b_green;
            break;
         case 2:
            var1 = mFont.tahoma_7b_blue;
            break;
         case 3:
            var1 = mFont.tahoma_7_red;
            break;
         case 4:
            var1 = mFont.tahoma_7_green;
            break;
         case 5:
            var1 = mFont.tahoma_7_blue;
         case 6:
         default:
            break;
         case 7:
            var1 = mFont.tahoma_7b_red;
            break;
         case 8:
            var1 = mFont.tahoma_7b_yellow;
      }

      return var1;
   }

   private void a(mGraphics var1, int var2, int var3, int var4, int var5) {
      if (var2 == 34) {
         if (this.di != null) {
            var1.drawImage(this.di, var3, var4 + var5 - this.di.getHeight(), 0);
         } else {
            this.di = mSystem.load("/mainImage/o_0.png");
         }

         if (this.dj != null) {
            var1.drawImage(this.dj, var3, var4 + var5 - this.dj.getHeight(), 0);
         } else {
            this.dj = mSystem.load("/mainImage/o_1.png");
         }
      } else if (var2 == 35) {
         if (this.di != null) {
            var1.drawImage(this.di, var3, var4 + var5 - this.di.getHeight(), 0);
         } else {
            this.di = mSystem.load("/mainImage/o_0.png");
         }

         if (this.dk != null) {
            var1.drawImage(this.dk, var3, var4 + var5 - this.dk.getHeight(), 0);
         } else {
            this.dk = mSystem.load("/mainImage/o_2.png");
         }
      } else if (var2 == 36) {
         if (this.di != null) {
            var1.drawImage(this.di, var3, var4 + var5 - this.di.getHeight(), 0);
         } else {
            this.di = mSystem.load("/mainImage/o_0.png");
         }

         if (this.dl != null) {
            var1.drawImage(this.dl, var3, var4 + var5 - this.dl.getHeight(), 0);
            return;
         }

         this.dl = mSystem.load("/mainImage/o_3.png");
      }

   }

   private static void a(mGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      if (var1 == 102 && var2 > ChatPopup.r) {
         byte var19 = g(var2);
         var2 -= ChatPopup.r;
         int var10000 = var3;
         int var10001 = var4;
         mGraphics var22 = var0;
         byte var21 = var19;
         var4 = var2;
         var3 = var6;
         byte var20 = 34;
         var1 = var10001;
         int var18 = var10000;

         try {
            int var7 = ((var20 << 1) + (var3 << 1)) / var4;
            dg = df.length;
            if (var4 > 4) {
               dg = 2;
            }

            for(int var8 = 0; var8 < var4; ++var8) {
               for(int var9 = 0; var9 < dg; ++var9) {
                  int var10 = df[var9] > 1 ? (df[var9] >> 1) + 1 : 1;
                  var10001 = var7 * var8;
                  int var13 = GameCanvas.gameTick - (var9 << 2);
                  int var12;
                  int var11 = var18 + ((var12 = (var13 + var10001) % ((var20 << 1) + (var3 << 1))) >= 0 && var12 < var20 ? var12 % var20 : (var20 <= var12 && var12 < var20 + var3 ? var20 - var10 : (var20 + var3 <= var12 && var12 < (var20 << 1) + var3 ? var20 - (var12 - var3) % var20 - var10 : 0)));
                  var10001 = var7 * var8;
                  var13 = GameCanvas.gameTick - (var9 << 2);
                  var10 = var1 + ((var12 = (var13 + var10001) % ((var20 << 1) + (var3 << 1))) >= 0 && var12 < var20 ? 0 : (var20 <= var12 && var12 < var20 + var3 ? var12 % var20 : (var20 + var3 <= var12 && var12 < (var20 << 1) + var3 ? var3 - var10 : var3 - (var12 - (var20 << 1)) % var3 - var10)));
                  var22.setColor(dh[var21][var9]);
                  var22.fillRect(var11, var10, df[var9], df[var9]);
               }
            }

            return;
         } catch (Exception e) {
         }
      }

   }

   public static mFont b(int var0, int var1) {
      switch (var0) {
         case 0:
            return mFont.tahoma_7b_white;
         case 1:
            return mFont.tahoma_7b_green;
         case 2:
         default:
            return mFont.tahoma_7b_white;
         case 3:
            return mFont.F;
         case 4:
            return mFont.tahoma_7b_blue;
         case 5:
            return mFont.tahoma_7b_yellow;
         case 6:
            return mFont.tahoma_7b_red;
         case 7:
            return mFont.tahoma_7b_dark;
      }
   }

   private static boolean a(int var0, int var1, Item[] var2) {
      var0 = var0 - 1 + var1 * 20;
      return var1 == 0 ? var0 < var2.length : false;
   }

   private static int c(int var0, int var1) {
      return var0 - 1 + var1 * 20;
   }

   private static int b(int var0, int var1, Item[] var2) {
      return var0 - 1 + var1 * 20 - var2.length;
   }

   private boolean aw() {
      return this.type == 0 && this.currentTabIndex == 1 || this.type == 7 && this.currentTabIndex == 0;
   }

   private void ax() {
      if (this.selected >= 0) {
         if (GameCanvas.keyPressed[4]) {
            --this.bN;
            if (this.bN < 0) {
               this.bN = 0;
               if (GameCanvas.W) {
                  GameCanvas.W = false;
                  GameCanvas.panel.selected = 0;
                  return;
               }
            }
         } else if (GameCanvas.keyPressed[6]) {
            ++this.bN;
            if (this.bN > this.dm - 1) {
               this.bN = this.dm - 1;
               if (GameCanvas.panel2 != null) {
                  GameCanvas.W = true;
                  GameCanvas.panel2.selected = 0;
               }
            }
         }
      }

   }

   private void ay() {
      this.O();
      if (this.selected == 0) {
         this.ax();
      }

   }

   private int i(int var1) {
      int var2 = 20;
      int var3 = var1 / 20 + (var1 % 20 > 0 ? 1 : 0);
      this.dm = (byte)var3;
      if (this.bN > var3 - 1) {
         this.bN = var3 - 1;
      }

      if (var1 % 20 > 0 && this.bN == var3 - 1) {
         var2 = var1 % 20;
      }

      ++var2;
      return var2;
   }

   private void a(int var1, boolean var2) {
      var1 = var1 / 20 + (var1 % 20 > 0 ? 1 : 0);
      int var3 = this.xScroll;
      this.bN = (GameCanvas.o - var3) / this.TAB_W_NEW;
      if (this.bN > var1 - 1) {
         this.bN = var1 - 1;
      }

      if (GameCanvas.o < var3) {
         this.bN = 0;
      }

      this.setTabInventory(var2);
   }

   static {
      imgMap = mSystem.load("/img/map" + TileMap.planetID + ".png");
      imgBantay = mSystem.load("/mainImage/myTexture2dbantay.png");
      mSystem.load("/mainImage/myTexture2dbtX.png");
      imgTienHoa = mSystem.load("/mainImage/myTexture2dimgMoney.png");
      imgTicket = mSystem.load("/mainImage/myTexture2dimgDiamond.png");
      imgLuong = mSystem.load("/mainImage/luongkhoa.png");
      imgUp = mSystem.load("/mainImage/myTexture2dup.png");
      imgDown = mSystem.load("/mainImage/myTexture2ddown.png");
      imgStar = mSystem.load("/mainImage/star.png");
      imgMaxStar = mSystem.load("/mainImage/starE.png");
      imgStar8 = mSystem.load("/mainImage/star8.png");
      imgNew = mSystem.load("/mainImage/new.png");
      imgXu = mSystem.load("/mainImage/ticket12.png");
      F = new String[]{mResources.bR, mResources.bQ, mResources.aF, mResources.bP, mResources.ap, mResources.bT, mResources.T};
      G = new String[]{GameCanvas.ai ? mResources.fz : mResources.fA, mResources.bU, mResources.H, mGraphics.zoomLevel > 1 ? mResources.bY : mResources.bX};
      aZ = new String[]{mResources.fU, mResources.bM, mResources.bN, mResources.ad, mResources.fQ};
      ba = new String[]{mResources.o};
      graphics = 0;
      bb = new String[][]{mResources.cd, mResources.ce};
      bc = new String[][]{mResources.cf, mResources.ce};
      bd = new String[][]{mResources.cj};
      be = new String[][]{mResources.cg};
      bf = new String[][]{mResources.ce, mResources.ch, mResources.ci};
      bg = mResources.aO;
      bh = 0;
      bi = 1;
      bj = 3;
      bk = 4;
      bl = 5;
      bm = 6;
      bn = 7;
      bp = new int[]{21, 0, 1, 2, 24, 3, 4, 5, 6, 27, 28, 29, 30, 42, 47, 46};
      bq = new int[]{39, 42, 105, 93, 61, 93, 142, 165, 210, 100, 165, 220, 233, 10, 125, 125};
      br = new int[]{28, 60, 48, 96, 88, 131, 136, 95, 32, 200, 189, 167, 120, 110, 20, 20};
      bs = new int[]{22, 7, 8, 9, 25, 11, 12, 13, 10, 31, 32, 33, 34, 43};
      bt = new int[]{55, 30, 93, 80, 24, 149, 219, 220, 233, 170, 148, 195, 148, 10};
      bu = new int[]{136, 84, 69, 34, 25, 42, 32, 110, 192, 70, 106, 156, 210, 57};
      bv = new int[]{23, 14, 15, 16, 26, 17, 18, 20, 19, 35, 36, 37, 38, 44};
      bw = new int[]{90, 95, 144, 234, 231, 122, 176, 158, 205, 54, 105, 159, 231, 27};
      bx = new int[]{10, 43, 20, 36, 69, 87, 112, 167, 160, 151, 173, 207, 194, 29};
      by = new int[][]{bp, bs, bv};
      bz = new int[][]{bq, bt, bw};
      bA = new int[][]{br, bu, bx};
      WIDTH_PANEL = 240;
      ac = false;
      cn = new long[]{50000000L, 250000000L, 1250000000L, 5000000000L, 15000000000L, 30000000000L, 45000000000L, 60000000000L, 75000000000L, 90000000000L, 110000000000L, 130000000000L, 150000000000L, 170000000000L};
      int[] var10000 = new int[]{2327248, 8982199, 16713222};
      var10000 = new int[]{4583423, 16719103, 16714764};
      aq = "";
      ar = true;
      as = new MyVector("");
      df = new int[]{2, 1, 1};
      dg = 1;
      dh = new int[][]{{16777215, 15000805, 13487823, 11711155, 9671828, 7895160}, {61952, 58624, 52224, 45824, 39168, 32768}, {13500671, 12058853, 10682572, 9371827, 7995545, 6684800}, {16744192, 15037184, 13395456, 11753728, 10046464, 8404992}, {37119, 33509, 28108, 24499, 21145, 17536}, {16776192, 15063040, 12635136, 11776256, 10063872, 8290304}, {16711680, 15007744, 13369344, 11730944, 10027008, 8388608}};
   }
}
