package nro;

import java.util.Random;
import java.util.Vector;
import javax.microedition.lcdui.Image;
import main.GameCanvas;
import mod.Auto.Modules.AutoPets;
import mod.Auto.Modules.GraphicsReducer;

public class Char implements IMapObject {
   public String xuStr;
   public String luongStr;
   public String luongKhoaStr;
   public boolean isMask;
   public boolean isTeleport;
   public boolean isTeleport1;
   private int a;
   private int b;
   private int c;
   public boolean isNhapThe;
   public PetFollow petFollow;
   public int w = 0;
   public static ChatPopup chatPopup;
   public long cPower;
   public Info chatInfo;
   public byte petStatus;
   public int cx = 24;
   public int cy = 24;
   public int cvx;
   public int cvy;
   public int cp1;
   public int cp2;
   public int cp3;
   public int statusMe = 5;
   public int cdir = 1;
   public int charID;
   public int cgender;
   public int ctaskId;
   public int M;
   public int N;
   public int cspeed = 4;
   public int cDamFull;
   public int cDefull;
   public int cCriticalFull;
   public int S;
   public int cMP;
   public int cHP;
   private int e;
   public int eff5BuffHp;
   public int eff5BuffMp;
   public int cHPFull;
   public int cMPFull;
   public long Z;
   public long cTiemNang;
   public long cNangdong;
   public int ac;
   public boolean ad;
   public boolean ae;
   public boolean af;
   public String cName = "";
   public int ah;
   public Clan clan;
   public byte aj;
   public int cw = 22;
   public int ch = 32;
   public int chw = 11;
   public int chh = 16;
   public Command cmdMenu;
   public boolean ao = true;
   public boolean cmtoChar;
   public boolean me;
   public boolean ar;
   private boolean g;
   public int as;
   private int h;
   public long gold;
   public int au;
   public int luong;
   public int luongKhoa;
   public NClass nClass;
   public Command endMovePointCommand;
   public MyVector vSkill = new MyVector("vSkill");
   public MyVector vSkillFight = new MyVector("vSkillFight");
   public MyVector aB = new MyVector("vEff char");
   public Skill myskill;
   public Task taskMaint;
   private boolean i = true;
   public Archivement[] arrArchive;
   public Item[] arrItemBag;
   public Item[] arrItemBox;
   public Item[] arrItemBody;
   public Skill[] arrPetSkill;
   public Item[][] arrItemShop;
   public String[][] infoSpeacialSkill;
   public short[][] aL;
   public byte cPk;
   public byte cTypePk;
   public int avatar;
   public int skillTemplateId;
   public Mob mobFocus;
   public Mob mobMe;
   public int tMobMeBorn;
   public Npc npcFocus;
   public Char charFocus;
   public ItemMap itemFocus;
   public MyVector focus = new MyVector("focus");
   public Mob[] aX;
   public Char[] aY;
   public short[] aZ;
   public int ba = -9999;
   public int bb = -9999;
   private byte j;
   public boolean bc;
   public boolean isShadown = true;
   public MyVector be = new MyVector("taskOrders");
   public int cStamina;
   public static short[] idHead;
   public static short[] idAvatar;
   public String[] bi;
   public String currStrLevel;
   private static Image k = mSystem.load("/mainImage/myTexture2dat-trai-dat.png");
   private static Image l = mSystem.load("/mainImage/myTexture2dmat-namek.png");
   public boolean isFreez = false;
   public boolean isCharge;
   public int bm;
   public int freezSeconds;
   public long bo;
   private long m;
   public long bp;
   public boolean bq;
   public static Vector vItemTime = new Vector();
   public static short bs = 30000;
   public short bt = 0;
   public boolean bu;
   public boolean bv;
   public boolean bw;
   public boolean bx;
   private static Image n = mSystem.load("/mainImage/myTexture2dthucuoi10.png");
   private static Image dc = mSystem.load("/mainImage/myTexture2dthucuoi20.png");
   private static Image dd = mSystem.load("/mainImage/myTexture2dthucuoi21.png");
   private static Image de = mSystem.load("/mainImage/myTexture2dthucuoi30.png");
   private static Image df = mSystem.load("/mainImage/myTexture2dthucuoi11.png");
   private static Image dg = mSystem.load("/mainImage/myTexture2dthucuoi22.png");
   private static Image dh = mSystem.load("/mainImage/myTexture2dthucuoi23.png");
   private static Image di = mSystem.load("/mainImage/myTexture2dthucuoi31.png");
   private static Image dj = mSystem.load("/mainImage/myTexture2drong.png");
   private static Image dk = mSystem.load("/mainImage/myTexture2dcanhrong.png");
   private byte[] dl = new byte[]{0, 0, 1, 1, 2, 2, 1, 1};
   private int dm;
   private int dn;
   private int _do;
   private int dp;
   private int dq;
   private int dr;
   private int ds;
   private int dt;
   private int du;
   private int dv;
   private int dw;
   private boolean dx;
   private boolean dy;
   private boolean dz;
   public byte cFlag;
   public int flagImage;
   public short bA;
   public short bB;
   public static final int[][][] CharInfo;
   private static Char myChar;
   private static Char myPet;
   private int dC;
   public int cxSend;
   public int cySend;
   public MyVector bF = new MyVector("vMovePoints");
   public static boolean ischangingMap;
   public static boolean isLockKey;
   public static boolean isLoadingMap;
   public boolean isLockMove;
   String bK;
   short bL;
   short bM;
   short bN;
   private long dD;
   private long dE;
   public boolean havePet = true;
   public MovePoint currentMovePoint;
   public int bQ;
   private Effect dF = null;
   private Effect dG = null;
   private int dH;
   private boolean dI;
   private boolean dJ;
   public boolean isHide;
   private boolean dK;
   private int dL;
   int bS;
   private int dM;
   private int dN;
   private int dO;
   private int[] dP = new int[]{1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 2, 2, 2};
   private String dQ = "mount_";
   public int headICON = -1;
   public int head;
   public int leg;
   public int body;
   public int bag;
   public int bY;
   private int indexEff = -1;
   public int indexEffTask = -1;
   private EffectCharPaint eff;
   public EffectCharPaint effTask;
   public int cb;
   private int dT;
   private int dU;
   private int dV;
   private int dW;
   private int dX;
   private int dY;
   private int dZ;
   private int ea;
   private int eb;
   private EffectCharPaint eff0 = null;
   private EffectCharPaint eff1 = null;
   private EffectCharPaint eff2 = null;
   public Arrow arr = null;
   public PlayerDart dart = null;
   public boolean isCreateDark = false;
   public SkillPaint skillPaint;
   public SkillPaint skillPaintRandomPaint;
   private EffectPaint[] ef;
   private int eg;
   private byte eh;
   public boolean isUseSkillAfterCharge = false;
   public boolean isFlyAndCharge = false;
   public boolean isStandAndCharge = false;
   private int ei;
   private int ej = 0;
   private boolean ek;
   boolean ck;
   private long el = 0L;
   private int em;
   private boolean en;
   private boolean eo;
   private int ep = 24;
   private int eq = 24;
   private Image er;
   public boolean isPet;
   public boolean isMiniPet;
   public int xSd;
   public int ySd;
   private int eu = 0;
   private Rms ev;
   private Rms ew;
   private Rms ex;
   private int ey = 32;
   private int ez;
   private int eA = 0;
   public static boolean cn;
   private Char eB;
   private Mob eC;
   public short co;
   public short cp;
   public int cDamGoc;
   public int cHPGoc;
   public int cMPGoc;
   public int cDefGoc;
   public int cCriticalGoc;
   public byte hpFrom1000TiemNang;
   public byte mpFrom1000TiemNang;
   public byte damFrom1000TiemNang;
   public byte defFrom1000TiemNang = 1;
   public byte criticalFrom1000Tiemnang = 1;
   public short cMaxStamina;
   public short cB;
   public byte isMonkey;
   public boolean cD;
   public boolean isWaitMonkey = false;
   public boolean meDead;
   public int holdEffID;
   public boolean holder;
   public boolean protectEff;
   private boolean eD = true;
   private boolean isSetPos = false;
   private int eF = 0;
   private short eG;
   private short eH;
   private byte eI;
   boolean isFusion;
   int tFusion;
   public boolean huytSao;
   public boolean blindEff;
   public boolean cN;
   public boolean sleepEff;
   public boolean cP;
   public int cQ = 100;
   public int cR;
   private int eJ = -1;
   private int eK = -1;
   private int eL = -1;
   private int eM = -1;
   private MyVector vEff = new MyVector("vEff");
   private static FrameImage eO;
   private int eP = 0;
   private long eQ;
   private int[] eR = new int[]{-1, -1, -1, -1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, -1, -1, -1, -1};
   private int[] eS = new int[]{-1, -1, -1, -1, 0, 0, 1, 1, 1, 0, 0, 1, 1, 1, 0, 0, 1, 1, 1, -1, -1, -1, -1};
   private int[] eT = new int[]{-1, -1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, 1, 1, 0, 0, -1, -1};
   public static int[][] cS;
   private int eU = 0;
   private String eV = "aura_";
   public short idAuraEff = -1;
   public static boolean cU;
   public static boolean cV;
   private FrameImage eW;
   private FrameImage eX;
   private String eY = "set_eff_";
   public short idEff_Set_Item = -1;
   private FrameImage eZ;
   private FrameImage fa;
   private FrameImage fb;
   private FrameImage fc;
   private String fd = "hat_sau_";
   private String fe = "hat_truoc_";
   private String ff = "ngang_";
   public short idHat = -1;
   private static int[][] fg;
   public boolean cY;
   private boolean fh;
   private long fi;
   private byte fj = 0;
   private short fk;
   private byte[] fl;
   private byte[] fm;
   private byte[] fn;
   private int fo = 0;
   private int fp = 0;
   private Point fq;
   private long fr;
   public boolean cZ = false;
   private short fs;
   public int da;
   public int db;
   private FrameImage ft = null;

   public void applyCharLevelPercent() {
      try {
         long var1 = 1L;
         long var3 = 0L;
         int var5 = 0;

         for(int var6 = GameScr.Q.length - 1; var6 >= 0; --var6) {
            if (this.cPower >= GameScr.Q[var6]) {
               if (var6 == GameScr.Q.length - 1) {
                  var1 = 1L;
               } else {
                  var1 = GameScr.Q[var6 + 1] - GameScr.Q[var6];
               }

               var3 = this.cPower - GameScr.Q[var6];
               var5 = var6;
               break;
            }
         }

         this.S = var5;
         this.Z = (long)((int)(var3 * 10000L / var1));
      } catch (Exception var7) {
      }

   }

   private int aa() {
      return this.myskill != null ? this.myskill.dx : 0;
   }

   private int ab() {
      return this.myskill != null ? this.myskill.dy : 0;
   }

   public static void taskAction(boolean var0) {
      Task var1;
      String var2;
      if ((var2 = (var1 = myCharz().taskMaint).contentInfo[var1.index]) != null && !var2.equals("")) {
         if (var2.startsWith("#")) {
            var2 = NinjaUtil.replace(var2, "#", "");
            Npc var3 = new Npc(5, 0, -100, -100, 5, GameScr.info1.charId[myCharz().cgender][2]);
            var3.cx = var3.cy = -100;
            var3.avatar = GameScr.info1.charId[myCharz().cgender][2];
            var3.charID = 5;
            if (GameCanvas.currentScreen == GameScr.c) {
               ChatPopup.a(var2, var3);
            }
         } else if (var0) {
            GameScr.info1.addInfo(var2, 0);
         }
      }

      GameScr.isHaveSelectSkill = true;
      Res.outz("TASKx " + myCharz().taskMaint.taskId);
      if (myCharz().taskMaint.taskId <= 2) {
         myCharz().ao = false;
      } else {
         myCharz().ao = true;
      }

      GameScr.gI().left = null;
      if (var1.taskId == 0) {
         Hint.f = false;
         Hint.h = false;
         GameScr.gI().right = null;
         GameScr.isHaveSelectSkill = false;
         GameScr.gI().left = null;
         if (var1.index < 4) {
            MagicTree.j = false;
            GameScr.isPaintRada = -1;
         }

         if (var1.index == 4) {
            GameScr.isPaintRada = 1;
            MagicTree.j = true;
         }

         if (var1.index >= 5) {
            GameScr.gI().right = GameScr.gI().cmdFocus;
         }
      }

      if (var1.taskId == 1) {
         GameScr.isHaveSelectSkill = true;
      }

      if (var1.taskId > 0) {
         GameScr.gI().right = GameScr.gI().cmdFocus;
         GameScr.gI().left = GameScr.gI().aQ;
      }

      if (var1.taskId >= 0) {
         Panel.ar = true;
      } else {
         Panel.ar = false;
      }

      if (var1.taskId < 12) {
         GameCanvas.panel.mainTabName = mResources.aM;
      } else {
         GameCanvas.panel.mainTabName = mResources.aN;
      }

      GameCanvas.panel.tabName[0] = GameCanvas.panel.mainTabName;
      if (myChar.taskMaint.taskId > 10) {
         Rms.saveRMSString("fake", "aa");
      }

   }

   public final String c() {
      String var1;
      if ((var1 = this.bi[this.S] + "+" + this.Z / 100L + "." + this.Z % 100L + "%").length() > 23 && var1.indexOf("cấp ") >= 0) {
         var1 = Res.a(var1, "cấp ", "c");
      }

      return var1;
   }

   public final int d() {
      int var1 = this.head;

      for(int var2 = 0; var2 < idHead.length; ++var2) {
         if (var1 == idHead[var2]) {
            return idAvatar[var2];
         }
      }

      return -1;
   }

   public void setPowerInfo(String var1, short var2, short var3, short var4) {
      this.bL = var2;
      this.bK = var1;
      this.bM = var3;
      this.bN = var4;
      Res.outz("sc= " + var4 + " max= " + var3);
      this.dD = this.dE = System.currentTimeMillis();
   }

   public void a(String var1) {
      AutoPets.gI().addInfo(var1, this);
      if (this.chatInfo == null) {
         this.chatInfo = new Info();
      }

      this.chatInfo.addInfo(var1, 0, (Char)null, false);
      Res.outz("ad info");
   }

   public Char() {
      this.statusMe = 6;
   }

   public static Char myCharz() {
      if (myChar == null) {
         (myChar = new Char()).me = true;
         myChar.cmtoChar = true;
      }

      return myChar;
   }

   public static Char myPetz() {
      if (myPet == null) {
         (myPet = new Char()).me = false;
      }

      return myPet;
   }

   public static void clearMyChar() {
      myChar = null;
   }

   public void h() {
      try {
         MyVector var1 = new MyVector("items");

         int var2;
         Item var3;
         for(var2 = 0; var2 < this.arrItemBox.length; ++var2) {
            if ((var3 = this.arrItemBox[var2]) != null && var3.template.isUpToUp && !var3.x) {
               var1.addElement(var3);
            }
         }

         int var7;
         for(var2 = 0; var2 < var1.size(); ++var2) {
            if ((var3 = (Item)var1.elementAt(var2)) != null) {
               for(var7 = var2 + 1; var7 < var1.size(); ++var7) {
                  Item var5;
                  if ((var5 = (Item)var1.elementAt(var7)) != null && var3.template.equals(var5.template) && var3.k == var5.k) {
                     var3.quantity += var5.quantity;
                     this.arrItemBox[var5.indexUI] = null;
                     var1.setElementAt((Object)null, var7);
                  }
               }
            }
         }

         for(var2 = 0; var2 < this.arrItemBox.length; ++var2) {
            if (this.arrItemBox[var2] != null) {
               for(var7 = 0; var7 <= var2; ++var7) {
                  if (this.arrItemBox[var7] == null) {
                     this.arrItemBox[var7] = this.arrItemBox[var2];
                     this.arrItemBox[var7].indexUI = var7;
                     this.arrItemBox[var2] = null;
                     break;
                  }
               }
            }
         }
      } catch (Exception var6) {
         var6.printStackTrace();
         Res.outz("Char.boxSort()");
      }

   }

   public final Skill getSkill(SkillTemplate var1) {
      for(int var2 = 0; var2 < this.vSkill.size(); ++var2) {
         if (((Skill)this.vSkill.elementAt(var2)).template.id == var1.id) {
            return (Skill)this.vSkill.elementAt(var2);
         }
      }

      return null;
   }

   public final Waypoint i() {
      Task var1;
      if ((var1 = myChar.taskMaint) != null && var1.taskId == 0 && var1.index < 6) {
         return null;
      } else {
         int var5 = TileMap.vGo.size();

         for(byte var2 = 0; var2 < var5; ++var2) {
            Waypoint var3 = (Waypoint)TileMap.vGo.elementAt(var2);
            if (PopUp.vPopups.size() >= var5 && !((PopUp)PopUp.vPopups.elementAt(var2)).isPaint) {
               return null;
            }

            if (this.cx >= var3.minX && this.cx <= var3.maxX && this.cy >= var3.minY && this.cy <= var3.maxY && var3.isEnter && var3.isOffline) {
               return var3;
            }
         }

         return null;
      }
   }

   public final Waypoint j() {
      Task var1;
      if ((var1 = myChar.taskMaint) != null && var1.taskId == 0 && var1.index < 6) {
         return null;
      } else {
         int var5 = TileMap.vGo.size();

         for(byte var2 = 0; var2 < var5; ++var2) {
            Waypoint var3 = (Waypoint)TileMap.vGo.elementAt(var2);
            if (PopUp.vPopups.size() >= var5 && !((PopUp)PopUp.vPopups.elementAt(var2)).isPaint) {
               return null;
            }

            if (this.cx >= var3.minX && this.cx <= var3.maxX && this.cy >= var3.minY && this.cy <= var3.maxY && var3.isEnter && !var3.isOffline) {
               return var3;
            }
         }

         return null;
      }
   }

   private boolean ac() {
      if (TileMap.isInAirMap() && this.cy >= TileMap.pxh - 48) {
         return true;
      } else if (!this.isTeleport && !this.isTeleport1) {
         int var1 = TileMap.vGo.size();

         for(byte var2 = 0; var2 < var1; ++var2) {
            Waypoint var3 = (Waypoint)TileMap.vGo.elementAt(var2);
            if ((TileMap.mapID == 47 || TileMap.isInAirMap()) && this.cy <= var3.minY + var3.maxY && this.cx > var3.minX && this.cx < var3.maxX) {
               if (TileMap.isInAirMap() && this.cTypePk != 0) {
                  return false;
               }

               return true;
            }

            if (this.cx >= var3.minX && this.cx <= var3.maxX && this.cy >= var3.minY && this.cy <= var3.maxY && !var3.isEnter) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public void a() {
      if (this.cZ) {
         this.as = 23;
         ++this.fs;
         if (this.fs > 150) {
            this.cZ = false;
         }
      } else {
         this.fs = 0;
         if (!this.isHide && !this.ck) {
            if (this.petFollow != null) {
               if (GameCanvas.gameTick % 3 == 0) {
                  if (myCharz().cdir == 1) {
                     this.petFollow.h = this.cx - 20;
                  }

                  if (myCharz().cdir == -1) {
                     this.petFollow.h = this.cx + 20;
                  }

                  this.petFollow.d = this.cy - 40;
                  if (this.petFollow.i > this.cx) {
                     this.petFollow.b = -1;
                  } else {
                     this.petFollow.b = 1;
                  }

                  if (this.petFollow.h < 100) {
                     this.petFollow.h = 100;
                  }

                  if (this.petFollow.h > TileMap.pxw - 100) {
                     this.petFollow.h = TileMap.pxw - 100;
                  }
               }

               PetFollow var1;
               PetFollow var2;
               if ((var2 = var1 = this.petFollow).e != var2.d) {
                  var2.g = var2.d - var2.e << 2;
                  var2.f += var2.g;
                  var2.e += var2.f >> 4;
                  var2.f &= 15;
               }

               if (var2.i != var2.h) {
                  var2.k = var2.h - var2.i << 2;
                  var2.j += var2.k;
                  var2.i += var2.j >> 4;
                  var2.j &= 15;
               }

               if (GameCanvas.gameTick % 3 == 0) {
                  var1.c = var1.o[var1.p];
                  ++var1.p;
               }

               if (var1.p >= var1.o.length) {
                  var1.p = 0;
               }
            }

            if (!this.me && this.cHP <= 0 && this.ah != -100 && this.statusMe != 14 && this.statusMe != 5) {
               this.a((short)this.cx, (short)this.cy);
            }

            int var4;
            if (this.dI) {
               ++this.dH;
               if (this.dH == 20) {
                  this.dH = 0;
                  this.dI = false;
               }
            } else if (this.cR > this.cHP) {
               if ((var4 = this.cR - this.cHP >> 1) <= 0) {
                  var4 = 1;
               }

               this.cR -= var4;
            } else {
               this.cR = this.cHP;
            }

            if (this.bN != 0) {
               this.dE = System.currentTimeMillis();
               if (this.dE - this.dD >= 1000L) {
                  this.dD = System.currentTimeMillis();
                  --this.bN;
               }
            }

            if (this.cY) {
               if (GameCanvas.timeNow > this.fi || this.statusMe == 14 || this.statusMe == 5) {
                  this.fi = 0L;
                  this.cY = false;
               }

               if (this.fp == 0) {
                  if (this.fh && this.fo < 20) {
                     this.cvy = -3;
                     this.cy += this.cvy;
                  }

                  if (this.fl.length == 1) {
                     this.as = this.fl[0];
                  } else if (this.fo > this.fl.length - 1) {
                     this.as = this.fl[this.fl.length - 1];
                  } else {
                     this.as = this.fl[this.fo];
                  }
               } else if (this.fp == 1) {
                  this.as = this.fm[this.fo % this.fm.length];
                  if (mSystem.currentTimeMillis() - this.fr > 0L) {
                     this.a(2, (short)0, (Point)null, (short)0, (short)0, (byte)0, (Point[])null, (byte)0);
                  }

                  if (this.fo % 5 == 0) {
                     GameScr.bt = 5;
                  }

                  if (this.fj == 1 && this.fo < 10 && !TileMap.tileTypeAt(this.cx - (this.chw + 1) * this.cdir, this.cy, this.cdir == 1 ? 8 : 4)) {
                     this.cx -= this.cdir;
                  }
               } else if (this.fp == 2) {
                  if (this.fn.length == 1) {
                     this.as = this.fn[0];
                  } else if (this.fo > this.fn.length - 1) {
                     this.as = this.fn[this.fn.length - 1];
                  } else {
                     this.as = this.fn[this.fo];
                  }

                  if (this.fh) {
                     this.cvx = this.cvy = 0;
                     this.statusMe = 4;
                  }

                  this.cY = false;
               }

               ++this.fo;
               if (this.isShadown) {
                  this.H();
               }
            } else {
               if (this.sleepEff && GameCanvas.gameTick % 10 == 0) {
                  EffecMn.addEff(new Effect(41, this.cx, this.cy, 3, 1, 1));
               }

               if (this.huytSao) {
                  this.huytSao = false;
                  EffecMn.addEff(new Effect(39, this.cx, this.cy, 3, 3, 1));
               }

               if (this.blindEff && GameCanvas.gameTick % 5 == 0) {
                  ServerEffect.addServerEffect(113, (Char)this, 1);
               }

               if (this.protectEff) {
                  var4 = this.ey + 73;
                  if (GameCanvas.gameTick % 5 == 0) {
                     this.dF = new Effect(33, this.cx, var4, 3, 3, 1);
                  }

                  if (this.dF != null) {
                     this.dF.a();
                     this.dF.f = this.cx;
                     this.dF.g = var4;
                  }
               }

               int var7;
               if (this.eD) {
                  String var6;
                  if (this.dG == null && (var6 = (String)GameCanvas.T.get(String.valueOf(this.charID))) != null) {
                     String[] var5;
                     short var3 = Short.parseShort((var5 = Res.a(var6.trim(), ",", 0))[0]);
                     var7 = Short.parseShort(var5[1]);
                     this.dG = new Effect(var3, this.cx, this.ey + 73, 1, -1, -1);
                     this.dG.k = (long)(var7 * 1000) + mSystem.currentTimeMillis();
                  }

                  if (this.dG != null) {
                     this.dG.a();
                     this.dG.f = this.cx;
                     this.dG.g = this.ey;
                     if (this.dG.k <= mSystem.currentTimeMillis()) {
                        this.dG = null;
                        GameCanvas.T.remove(String.valueOf(this.charID));
                     }
                  }
               }

               if (this.charFocus != null && this.charFocus.cy < 0) {
                  this.charFocus = null;
               }

               if (this.isFusion) {
                  ++this.tFusion;
               }

               if (this.isNhapThe && GameCanvas.gameTick % 25 == 0) {
                  ServerEffect.addServerEffect(114, (Char)this, 1);
               }

               if (this.isSetPos) {
                  ++this.eF;
                  if (this.eF == 1) {
                     this.eF = 0;
                     this.isSetPos = false;
                     this.cx = this.eG;
                     this.cy = this.eH;
                     this.cp1 = this.cp2 = this.cp3 = 0;
                     Res.outz("set pox x= " + this.eG + " y= " + this.eH);
                     if (this.eI == 1) {
                        if (this.me) {
                           this.cxSend = this.cx;
                           this.cySend = this.cy;
                        }

                        this.currentMovePoint = null;
                        this.cN = false;
                        ServerEffect.addServerEffect(173, this.cx, this.cy, 1);
                     } else {
                        ServerEffect.addServerEffect(60, this.cx, this.cy, 1);
                     }

                     if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) == 2) {
                        this.statusMe = 1;
                        return;
                     }

                     this.statusMe = 4;
                  }
               } else {
                  if (this.me && this.statusMe == 10 && this.as == 8 && this.dM > 20 && GameCanvas.gameTick % 20 == 0) {
                     SoundMn.gI();
                  }

                  if (this.skillPaint != null && this.D() != null && this.cb < this.D().length) {
                     boolean var10000;
                     label1056: {
                        if (this.skillPaint != null) {
                           if (this.skillPaint.a >= 0 && this.skillPaint.a <= 6) {
                              var10000 = true;
                              break label1056;
                           }

                           if (this.skillPaint.a >= 14 && this.skillPaint.a <= 20) {
                              var10000 = true;
                              break label1056;
                           }

                           if (this.skillPaint.a >= 28 && this.skillPaint.a <= 34) {
                              var10000 = true;
                              break label1056;
                           }

                           if (this.skillPaint.a >= 63 && this.skillPaint.a <= 69) {
                              var10000 = true;
                              break label1056;
                           }
                        }

                        var10000 = false;
                     }

                     if (var10000 && (this.me || !this.me && this.cx >= GameScr.cmx && this.cx <= GameScr.cmx + GameCanvas.w) && GameCanvas.gameTick % 5 == 0) {
                        if (this.as != 9 && this.as != 10 && this.as != 11) {
                           SoundMn.gI();
                        } else {
                           SoundMn.gI();
                        }
                     }
                  }

                  if (!this.cP) {
                     long var14;
                     if (this.isFreez) {
                        if (GameCanvas.gameTick % 5 == 0) {
                           ServerEffect.addServerEffect(113, this.cx, this.cy, 1);
                        }

                        this.as = 23;
                        if ((var14 = System.currentTimeMillis()) - this.bp >= 1000L) {
                           --this.freezSeconds;
                           this.bp = var14;
                           if (this.freezSeconds < 0) {
                              this.isFreez = false;
                              this.bm = 0;
                              if (this.me) {
                                 myCharz().isLockMove = false;
                                 GameScr.gI().aX = 0;
                                 GameScr.gI().aY = false;
                              }
                           }
                        }

                        if (TileMap.tileTypeAt(this.cx / TileMap.size, this.cy / TileMap.size) == 0) {
                           ++this.dM;
                           ++this.dL;
                           this.bS += !this.dK ? 1 : -1;
                           if (this.dL == 10) {
                              this.dL = 0;
                              this.dK = !this.dK;
                           }
                        }
                     } else if (this.isWaitMonkey) {
                        this.isLockMove = true;
                        this.as = 17;
                        if (GameCanvas.gameTick % 5 == 0) {
                           ServerEffect.addServerEffect(154, this.cx, this.cy - 10, 2);
                        }

                        if (GameCanvas.gameTick % 5 == 0) {
                           ServerEffect.addServerEffect(1, this.cx, this.cy + 10, 1);
                        }

                        ++this.ej;
                        if (this.ej == 500) {
                           this.isWaitMonkey = false;
                           this.isLockMove = false;
                        }
                     } else {
                        boolean var12;
                        if (this.isStandAndCharge) {
                           ++this.ej;
                           var12 = !TileMap.tileTypeAt(myCharz().cx, myCharz().cy, 2);
                           this.ad();
                           this.ag();
                           this.aZ = null;
                           this.currentMovePoint = null;
                           this.as = 17;
                           if (var12 && this.cgender != 2) {
                              this.as = 12;
                           }

                           if (this.cgender == 2) {
                              if (GameCanvas.gameTick % 3 == 0) {
                                 ServerEffect.addServerEffect(154, this.cx, this.cy - this.ch / 2 + 10, 1);
                              }

                              if (GameCanvas.gameTick % 5 == 0) {
                                 ServerEffect.addServerEffect(114, this.cx + Res.random(-20, 20), this.cy + Res.random(-20, 20), 1);
                              }
                           }

                           if (this.cgender == 1 && GameCanvas.gameTick % 2 == 0) {
                              if (this.cdir == 1) {
                                 ServerEffect.addServerEffect(70, this.cx - 18, this.cy - this.ch / 2 + 8, 1);
                                 ServerEffect.addServerEffect(70, this.cx + 23, this.cy - this.ch / 2 + 15, 1);
                              } else {
                                 ServerEffect.addServerEffect(70, this.cx + 18, this.cy - this.ch / 2 + 8, 1);
                                 ServerEffect.addServerEffect(70, this.cx - 23, this.cy - this.ch / 2 + 15, 1);
                              }
                           }

                           this.m = System.currentTimeMillis();
                           if (this.m - this.bo > (long)this.bm || this.m - this.bo > 10000L) {
                              this.C();
                              if (this.me) {
                                 GameScr.gI().auto = 0;
                                 if (this.cgender == 2) {
                                    myCharz().b(GameScr.sks[myCharz().myskill.skillId], !var12 ? 0 : 1);
                                    Service.gI().skill_not_focus((byte)8);
                                 }

                                 if (this.cgender == 1) {
                                    this.isCreateDark = true;
                                    myCharz().setSkillPaint(GameScr.sks[myCharz().myskill.skillId], !var12 ? 0 : 1);
                                 }
                              } else if (this.cgender == 2) {
                                 this.b(GameScr.sks[this.skillTemplateId], !var12 ? 0 : 1);
                              }

                              Res.outz("24234234234 status= " + this.statusMe + " hp= " + this.cHP);
                              if (this.cgender == 2 && this.statusMe != 14 && this.statusMe != 5) {
                                 Res.outz("ASDSADSD");
                                 GameScr.gI().b(this.cx, this.cy);
                              }
                           }

                           ++this.ej;
                           if (this.ej == 500) {
                              this.C();
                           }
                        } else if (this.isFlyAndCharge) {
                           this.ad();
                           this.ag();
                           this.aZ = null;
                           this.currentMovePoint = null;
                           ++this.ei;
                           if (TileMap.tileTypeAt(this.cx, this.cy - this.ch, 8192)) {
                              this.C();
                           } else {
                              if (this.ei == 20) {
                                 this.bo = System.currentTimeMillis();
                              }

                              if (this.ei > 20) {
                                 this.m = System.currentTimeMillis();
                                 if (this.m - this.bo <= (long)this.bm && this.m - this.bo <= 10000L) {
                                    this.as = 32;
                                    if (this.cgender == 0 && GameCanvas.gameTick % 3 == 0) {
                                       ServerEffect.addServerEffect(153, this.cx, this.cy - this.ch, 2);
                                    }

                                    ++this.ej;
                                    if (this.ej == 500) {
                                       this.C();
                                    }
                                 } else {
                                    this.isFlyAndCharge = false;
                                    if (this.me) {
                                       this.isCreateDark = true;
                                       var12 = TileMap.tileTypeAt(myCharz().cx, myCharz().cy, 2);
                                       this.isUseSkillAfterCharge = true;
                                       myCharz().setSkillPaint(GameScr.sks[myCharz().myskill.skillId], var12 ? 0 : 1);
                                    }
                                 }
                              } else {
                                 if (this.statusMe != 14) {
                                    this.statusMe = 3;
                                 }

                                 this.cvy = -3;
                                 this.cy += this.cvy;
                                 this.as = 7;
                              }
                           }
                        } else {
                           if (this.me && GameCanvas.isTouch) {
                              if (this.charFocus != null && this.charFocus.charID >= 0 && this.charFocus.cx > 100 && this.charFocus.cx < TileMap.pxw - 100 && this.j() == null && this.i() == null && !this.I() && TileMap.mapID != 51 && TileMap.mapID != 52 && GameCanvas.panel.R.size() > 0 && GameScr.gI().popUpYesNo == null) {
                                 var4 = Math.abs(this.cx - this.charFocus.cx);
                                 var7 = Math.abs(this.cy - this.charFocus.cy);
                                 if (var4 < 60 && var7 < 40) {
                                    if (this.cmdMenu == null) {
                                       this.cmdMenu = new Command(mResources.bh, 11111);
                                       this.cmdMenu.isPlaySoundButton = false;
                                    }

                                    this.cmdMenu.x = this.charFocus.cx - GameScr.cmx;
                                    this.cmdMenu.y = this.charFocus.cy - this.charFocus.ch - 30 - GameScr.cmy;
                                 } else {
                                    this.cmdMenu = null;
                                 }
                              } else {
                                 this.cmdMenu = null;
                              }
                           }

                           if (this.isShadown) {
                              this.H();
                           }

                           if (!this.isTeleport) {
                              if (this.chatInfo != null) {
                                 this.chatInfo.b();
                              }

                              if (this.c > 0) {
                                 --this.c;
                              }

                              if (this.j > 0 && GameCanvas.gameTick % 2 == 0) {
                                 --this.j;
                                 if (this.j == 30 || this.j == 60) {
                                    this.j = 0;
                                 }
                              }

                              this.ag();
                              int var9;
                              if (this.mobMe != null) {
                                 if (this.tMobMeBorn != 0) {
                                    --this.tMobMeBorn;
                                 }

                                 if (this.tMobMeBorn == 0) {
                                    this.mobMe.xFirst = this.cdir == 1 ? this.cx - 30 : this.cx + 30;
                                    this.mobMe.yFirst = this.cy - 60;
                                    var7 = this.mobMe.xFirst - this.mobMe.x;
                                    var9 = this.mobMe.yFirst - this.mobMe.y;
                                    Mob var15 = this.mobMe;
                                    var15.x += var7 / 4;
                                    var15 = this.mobMe;
                                    var15.y += var9 / 4;
                                    this.mobMe.dir = this.cdir;
                                 }
                              }

                              if (this.arr != null) {
                                 this.arr.a();
                              }

                              if (this.dart != null) {
                                 this.dart.a();
                              }

                              this.ad();
                              if (this.holdEffID != 0) {
                                 if (GameCanvas.gameTick % 5 == 0) {
                                    EffecMn.addEff(new Effect(32, this.cx, this.cy + 24, 3, 5, 1));
                                 }
                              } else if (!this.blindEff && !this.sleepEff) {
                                 if (this.holder) {
                                    if (this.eB != null && (this.eB.statusMe == 14 || this.eB.statusMe == 5)) {
                                       this.P();
                                    }

                                    if (this.eC != null && this.eC.status == 1) {
                                       this.P();
                                    }

                                    if (this.me && this.statusMe == 2 && this.currentMovePoint != null) {
                                       this.holder = false;
                                       this.eB = null;
                                       this.eC = null;
                                    }

                                    if (TileMap.tileTypeAt(this.cx, this.cy, 2)) {
                                       this.as = 16;
                                    } else {
                                       this.as = 31;
                                    }
                                 } else {
                                    if (this.cHP > 0) {
                                       for(var4 = 0; var4 < this.aB.size(); ++var4) {
                                          EffectChar var10 = (EffectChar)this.aB.elementAt(var4);
                                          if (GameCanvas.x) {
                                             this.cHP += var10.a;
                                             this.cMP += var10.a;
                                          }
                                       }

                                       if (this.eff5BuffHp > 0 && GameCanvas.y) {
                                          this.cHP += this.eff5BuffHp;
                                       }

                                       if (this.eff5BuffMp > 0 && GameCanvas.y) {
                                          this.cMP += this.eff5BuffMp;
                                       }

                                       if (this.cHP > this.cHPFull) {
                                          this.cHP = this.cHPFull;
                                       }

                                       if (this.cMP > this.cMPFull) {
                                          this.cMP = this.cMPFull;
                                       }
                                    }

                                    if (this.cmtoChar) {
                                       GameScr.cmtoX = this.cx - GameScr.f;
                                       GameScr.cmtoY = this.cy - GameScr.g - 1;
                                       if (!GameCanvas.f) {
                                          GameScr.cmtoX += GameScr.i * this.cdir;
                                       }
                                    }

                                    this.h = (this.h + 1) % 100;
                                    if (this.me) {
                                       if (this.charFocus != null && !GameScr.vCharInMap.contains(this.charFocus)) {
                                          this.charFocus = null;
                                       }

                                       if (this.cx < 10) {
                                          this.cvx = 0;
                                          this.cx = 10;
                                       } else if (this.cx > TileMap.pxw - 10) {
                                          this.cx = TileMap.pxw - 10;
                                          this.cvx = 0;
                                       }

                                       if (this.me && !ischangingMap && this.ac()) {
                                          Service.gI().charMove();
                                          if (TileMap.b()) {
                                             Service.gI().getMapOffline();
                                             ischangingMap = true;
                                          } else {
                                             Service.gI().requestChangeMap();
                                          }

                                          isLockKey = true;
                                          ischangingMap = true;
                                          GameCanvas.clearKeyHold();
                                          GameCanvas.clearKeyPressed();
                                          InfoDlg.a();
                                          return;
                                       }

                                       if (this.statusMe != 4 && Res.g(this.cx - this.cxSend) + Res.g(this.cy - this.cySend) >= 70 && this.cy - this.cySend <= 0 && this.me) {
                                          Service.gI().charMove();
                                       }

                                       if (this.isLockMove) {
                                          this.currentMovePoint = null;
                                       }

                                       if (this.currentMovePoint != null) {
                                          if (c(this.cx - this.currentMovePoint.xEnd) <= 16 && c(this.cy - this.currentMovePoint.yEnd) <= 16) {
                                             this.cx = (this.currentMovePoint.xEnd + this.cx) / 2;
                                             this.cy = this.currentMovePoint.yEnd;
                                             this.currentMovePoint = null;
                                             GameScr.c.aU = false;
                                             this.ae();
                                             this.cvx = this.cvy = 0;
                                             if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) == 2) {
                                                this.statusMe = 1;
                                             } else {
                                                this.ao();
                                                this.au();
                                             }

                                             Service.gI().charMove();
                                          } else {
                                             this.cdir = this.currentMovePoint.xEnd > this.cx ? 1 : -1;
                                             if (TileMap.tileTypeAt(this.cx, this.cy, 2)) {
                                                this.statusMe = 2;
                                                if (this.currentMovePoint != null) {
                                                   this.cvx = this.cspeed * this.cdir;
                                                   this.cvy = 0;
                                                }

                                                if (c(this.cx - this.currentMovePoint.xEnd) <= 10) {
                                                   if (this.currentMovePoint.yEnd > this.cy) {
                                                      if (this.currentMovePoint.yEnd > this.cy) {
                                                         var12 = false;
                                                         byte var11;
                                                         if (this.cdir == 1) {
                                                            var11 = 1;
                                                         } else {
                                                            var11 = -1;
                                                         }

                                                         for(var9 = 0; var9 < 2; ++var9) {
                                                            if (TileMap.tileTypeAt(this.currentMovePoint.xEnd + this.chw * var11, this.cy + this.chh * var9, 2)) {
                                                               var12 = true;
                                                               break;
                                                            }
                                                         }

                                                         if (var12) {
                                                            this.currentMovePoint = null;
                                                            GameScr.c.aU = false;
                                                            this.statusMe = 1;
                                                            this.cvx = this.cvy = 0;
                                                            this.ae();
                                                         } else {
                                                            SoundMn.gI();
                                                            this.cx = this.currentMovePoint.xEnd;
                                                            this.statusMe = 10;
                                                            this.cvy = -5;
                                                            this.cvx = 0;
                                                            Res.outz("Jum lun");
                                                         }
                                                      }
                                                   } else {
                                                      SoundMn.gI();
                                                      this.cx = this.currentMovePoint.xEnd;
                                                      this.statusMe = 10;
                                                      this.cvy = -5;
                                                      this.cvx = 0;
                                                   }
                                                }

                                                if (this.cdir == 1) {
                                                   if (TileMap.tileTypeAt(this.cx + this.chw, this.cy - this.chh, 4)) {
                                                      this.cvx = this.cspeed * this.cdir;
                                                      this.statusMe = 10;
                                                      this.cvy = -5;
                                                   }
                                                } else if (TileMap.tileTypeAt(this.cx - this.chw - 1, this.cy - this.chh, 8)) {
                                                   this.cvx = this.cspeed * this.cdir;
                                                   this.statusMe = 10;
                                                   this.cvy = -5;
                                                }
                                             } else {
                                                if (this.currentMovePoint.yEnd < this.cy + 10) {
                                                   this.statusMe = 10;
                                                   this.cvy = -5;
                                                   if (c(this.cy - this.currentMovePoint.yEnd) <= 10) {
                                                      this.cy = this.currentMovePoint.yEnd;
                                                      this.cvy = 0;
                                                   }

                                                   if (c(this.cx - this.currentMovePoint.xEnd) <= 10) {
                                                      this.cvx = 0;
                                                   } else {
                                                      this.cvx = this.cspeed * this.cdir;
                                                   }
                                                } else if (TileMap.tileTypeAt(this.cx, this.cy, 2)) {
                                                   this.currentMovePoint = null;
                                                   GameScr.c.aU = false;
                                                   this.statusMe = 1;
                                                   this.cvx = this.cvy = 0;
                                                   this.ae();
                                                } else {
                                                   if (this.statusMe == 10 || this.statusMe == 2) {
                                                      this.cvy = 0;
                                                   }

                                                   this.statusMe = 4;
                                                }

                                                if (this.currentMovePoint.yEnd > this.cy) {
                                                   if (this.cdir == 1) {
                                                      if (TileMap.tileTypeAt(this.cx + this.chw, this.cy - this.chh, 4)) {
                                                         this.cvx = this.cvy = 0;
                                                         this.statusMe = 4;
                                                         this.currentMovePoint = null;
                                                         GameScr.c.aU = false;
                                                         this.ae();
                                                      }
                                                   } else if (TileMap.tileTypeAt(this.cx - this.chw - 1, this.cy - this.chh, 8)) {
                                                      this.cvx = this.cvy = 0;
                                                      this.statusMe = 4;
                                                      this.currentMovePoint = null;
                                                      GameScr.c.aU = false;
                                                      this.ae();
                                                   }
                                                }
                                             }
                                          }
                                       }
                                    } else {
                                       this.af();
                                       if (this.statusMe == 1 || this.statusMe == 6) {
                                          label1157: {
                                             var12 = false;
                                             if (this.currentMovePoint != null) {
                                                if (c(this.currentMovePoint.xEnd - this.cx) < 17 && c(this.currentMovePoint.yEnd - this.cy) < 25) {
                                                   this.cx = this.currentMovePoint.xEnd;
                                                   this.cy = this.currentMovePoint.yEnd;
                                                   this.currentMovePoint = null;
                                                   if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) == 2) {
                                                      this.statusMe = 1;
                                                      this.cp3 = 0;
                                                      GameCanvas.gI().a(-1, this.cx - -8, this.cy);
                                                      GameCanvas.gI().a(1, this.cx - 8, this.cy);
                                                   } else {
                                                      this.statusMe = 4;
                                                      this.cvy = 0;
                                                      this.cp1 = 0;
                                                   }

                                                   var12 = true;
                                                   break label1157;
                                                }

                                                if (this.ez != 10 && this.as != 8 || this.bF.size() <= 0) {
                                                   if (this.cy == this.currentMovePoint.yEnd) {
                                                      if (this.cx != this.currentMovePoint.xEnd) {
                                                         this.cx = (this.cx + this.currentMovePoint.xEnd) / 2;
                                                         this.as = GameCanvas.gameTick % 5 + 2;
                                                      }
                                                   } else if (this.cy < this.currentMovePoint.yEnd) {
                                                      this.as = 12;
                                                      this.cx = (this.cx + this.currentMovePoint.xEnd) / 2;
                                                      if (this.cvy < 0) {
                                                         this.cvy = 0;
                                                      }

                                                      this.cy += this.cvy;
                                                      if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) == 2) {
                                                         GameCanvas.gI().a(-1, this.cx - -8, this.cy);
                                                         GameCanvas.gI().a(1, this.cx - 8, this.cy);
                                                      }

                                                      ++this.cvy;
                                                      if (this.cvy > 16) {
                                                         this.cy = (this.cy + this.currentMovePoint.yEnd) / 2;
                                                      }
                                                   } else {
                                                      this.as = 7;
                                                      this.cx = (this.cx + this.currentMovePoint.xEnd) / 2;
                                                      this.cy = (this.cy + this.currentMovePoint.yEnd) / 2;
                                                   }
                                                   break label1157;
                                                }
                                             }

                                             var12 = true;
                                          }

                                          if (var12 && this.bF.size() > 0) {
                                             this.currentMovePoint = (MovePoint)this.bF.firstElement();
                                             this.bF.removeElementAt(0);
                                             if (this.currentMovePoint.c == 2) {
                                                if ((TileMap.tileTypeAtPixel(this.cx, this.cy + 12) & 2) != 2) {
                                                   this.statusMe = 10;
                                                   this.cp1 = 0;
                                                   this.cp2 = 0;
                                                   this.cvx = -(this.cx - this.currentMovePoint.xEnd) / 10;
                                                   this.cvy = -(this.cy - this.currentMovePoint.yEnd) / 10;
                                                   if (this.cx - this.currentMovePoint.xEnd > 0) {
                                                      this.cdir = -1;
                                                   } else if (this.cx - this.currentMovePoint.xEnd < 0) {
                                                      this.cdir = 1;
                                                   }
                                                } else {
                                                   this.statusMe = 2;
                                                   if (this.cx - this.currentMovePoint.xEnd > 0) {
                                                      this.cdir = -1;
                                                   } else if (this.cx - this.currentMovePoint.xEnd < 0) {
                                                      this.cdir = 1;
                                                   }

                                                   this.cvx = this.cspeed * this.cdir;
                                                   this.cvy = 0;
                                                }
                                             } else if (this.currentMovePoint.c == 3) {
                                                if ((TileMap.tileTypeAtPixel(this.cx, this.cy + 23) & 2) != 2) {
                                                   this.statusMe = 10;
                                                   this.cp1 = 0;
                                                   this.cp2 = 0;
                                                   this.cvx = -(this.cx - this.currentMovePoint.xEnd) / 10;
                                                   this.cvy = -(this.cy - this.currentMovePoint.yEnd) / 10;
                                                   if (this.cx - this.currentMovePoint.xEnd > 0) {
                                                      this.cdir = -1;
                                                   } else if (this.cx - this.currentMovePoint.xEnd < 0) {
                                                      this.cdir = 1;
                                                   }
                                                } else {
                                                   this.statusMe = 3;
                                                   GameCanvas.gI().a(-1, this.cx - -8, this.cy);
                                                   GameCanvas.gI().a(1, this.cx - 8, this.cy);
                                                   if (this.cx - this.currentMovePoint.xEnd > 0) {
                                                      this.cdir = -1;
                                                   } else if (this.cx - this.currentMovePoint.xEnd < 0) {
                                                      this.cdir = 1;
                                                   }

                                                   this.cvx = c(this.cx - this.currentMovePoint.xEnd) / 10 * this.cdir;
                                                   this.cvy = -10;
                                                }
                                             } else if (this.currentMovePoint.c == 4) {
                                                this.statusMe = 4;
                                                if (this.cx - this.currentMovePoint.xEnd > 0) {
                                                   this.cdir = -1;
                                                } else if (this.cx - this.currentMovePoint.xEnd < 0) {
                                                   this.cdir = 1;
                                                }

                                                this.cvx = c(this.cx - this.currentMovePoint.xEnd) / 9 * this.cdir;
                                                this.cvy = 0;
                                             } else {
                                                this.cx = this.currentMovePoint.xEnd;
                                                this.cy = this.currentMovePoint.yEnd;
                                                this.currentMovePoint = null;
                                             }
                                          }
                                       }
                                    }

                                    switch (this.statusMe) {
                                       case 1:
                                          this.ar = false;
                                          this.g = false;
                                          this.cvx = 0;
                                          this.cvy = 0;
                                          ++this.cp1;
                                          if (this.cp1 > 30) {
                                             this.cp1 = 0;
                                          }

                                          if (this.cp1 % 15 < 5) {
                                             this.as = 0;
                                          } else {
                                             this.as = 1;
                                          }

                                          this.ax();
                                          if (!this.me) {
                                             ++this.cp3;
                                             if (this.cp3 > 50) {
                                                this.cp3 = 0;
                                                this.currentMovePoint = null;
                                             }
                                          }

                                          this.ak();
                                          if (this.me && GameScr.vCharInMap.size() != 0 && TileMap.mapID == 50) {
                                             Char var13;
                                             if (!(var13 = (Char)GameScr.vCharInMap.elementAt(0)).dJ) {
                                                if (var13.statusMe != 2) {
                                                   var13.b(this.cx - 45, this.cy, 0);
                                                }

                                                System.currentTimeMillis();
                                                if (Res.g(this.cx - 45 - var13.cx) <= 10) {
                                                   var13.dJ = true;
                                                }
                                             } else {
                                                if (var13.statusMe != 2) {
                                                   var13.b(this.cx + 45, this.cy, 0);
                                                }

                                                System.currentTimeMillis();
                                                if (Res.g(this.cx + 45 - var13.cx) <= 10) {
                                                   var13.dJ = false;
                                                }
                                             }

                                             if (GameCanvas.gameTick % 100 == 0) {
                                                var13.a("Cắc cùm cum");
                                             }
                                          }
                                          break;
                                       case 2:
                                          this.al();
                                          break;
                                       case 3:
                                          this.an();
                                          break;
                                       case 4:
                                          this.ap();
                                          break;
                                       case 5:
                                          this.isFreez = false;
                                          if (this.isCharge) {
                                             this.isCharge = false;
                                             SoundMn.gI();
                                             Service.gI().skill_not_focus((byte)3);
                                          }

                                          ++this.cp1;
                                          this.cx += (this.cp2 - this.cx) / 4;
                                          if (this.cp1 > 7) {
                                             this.cy += (this.cp3 - this.cy) / 4;
                                          } else {
                                             this.cy += this.cp1 - 10;
                                          }

                                          if (Res.g(this.cp2 - this.cx) < 4 && Res.g(this.cp3 - this.cy) < 10) {
                                             this.cx = this.cp2;
                                             this.cy = this.cp3;
                                             this.statusMe = 14;
                                             if (this.me) {
                                                GameScr.gI().q();
                                                Service.gI().charMove();
                                             }
                                          }

                                          this.as = 23;
                                          break;
                                       case 6:
                                          if (this.eh <= 0) {
                                             this.as = 0;
                                          } else if (this.ez == 10) {
                                             this.cx += this.cvx;
                                          } else if (this.as <= 1) {
                                             ++this.cp1;
                                             if (this.cp1 > 6) {
                                                this.as = 0;
                                             } else {
                                                this.as = 1;
                                             }

                                             if (this.cp1 > 10) {
                                                this.cp1 = 0;
                                             }
                                          }

                                          if (this.as != 7 && this.as != 12 && (TileMap.tileTypeAtPixel(this.cx, this.cy + 1) & 2) != 2) {
                                             this.cvx = 0;
                                             this.cvy = 0;
                                             this.statusMe = 4;
                                             this.as = 7;
                                          }

                                          if (!this.me) {
                                             ++this.cp3;
                                             if (this.cp3 > 10) {
                                                if ((TileMap.tileTypeAtPixel(this.cx, this.cy + 1) & 2) != 2) {
                                                   this.cy += 5;
                                                } else {
                                                   this.as = 0;
                                                }
                                             }

                                             if (this.cp3 > 50) {
                                                this.cp3 = 0;
                                                this.currentMovePoint = null;
                                             }
                                          }
                                       case 7:
                                       case 8:
                                       case 11:
                                       case 13:
                                       case 15:
                                       default:
                                          break;
                                       case 9:
                                          this.aj();
                                          break;
                                       case 10:
                                          this.aq();
                                          break;
                                       case 12:
                                          this.ai();
                                          break;
                                       case 14:
                                          ++this.cp1;
                                          if (this.cp1 > 30) {
                                             this.cp1 = 0;
                                          }

                                          if (this.cp1 % 15 < 5) {
                                             this.as = 0;
                                          } else {
                                             this.as = 1;
                                          }
                                          break;
                                       case 16:
                                          this.ah();
                                    }

                                    if (this.eh > 0) {
                                       this.as = 23;
                                       --this.eh;
                                    }

                                    if (this.co != 0 || this.cp != 0) {
                                       this.a(this.co, this.cp);
                                       this.co = 0;
                                       this.cp = 0;
                                    }

                                    if (this.aZ != null) {
                                       if (this.aZ[0] == 0) {
                                          ++this.aZ[0];
                                          ServerEffect.addServerEffect(60, (Char)this, 1);
                                       } else if (this.aZ[0] < 10) {
                                          ++this.aZ[0];
                                       } else {
                                          this.cx = this.aZ[1];
                                          this.cy = this.aZ[2];
                                          this.aZ = null;
                                          ServerEffect.addServerEffect(60, (Char)this, 1);
                                          if (this.me) {
                                             if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) != 2) {
                                                this.statusMe = 4;
                                                myCharz().b(GameScr.sks[38], 1);
                                             } else {
                                                Service.gI().charMove();
                                                myCharz().b(GameScr.sks[38], 0);
                                             }
                                          }
                                       }
                                    }

                                    if (this.statusMe != 10) {
                                       this.bS = 0;
                                    }

                                    if (this.isCharge) {
                                       this.as = 17;
                                       if (GameCanvas.gameTick % 4 == 0) {
                                          ServerEffect.addServerEffect(1, this.cx, this.cy + GameCanvas.ac, 1);
                                       }

                                       if (this.me && (var14 = System.currentTimeMillis()) - this.bo >= 1000L) {
                                          Res.outz("%= " + this.myskill.k);
                                          this.bo = var14;
                                          this.cHP += this.cHPFull * this.myskill.k / 100;
                                          this.cMP += this.cMPFull * this.myskill.k / 100;
                                          if (this.cHP < this.cHPFull) {
                                             GameScr.startFlyText("+" + this.cHPFull * this.myskill.k / 100 + " " + mResources.eU, this.cx, this.cy - this.ch - 20, 0, -1, 9);
                                          }

                                          if (this.cMP < this.cMPFull) {
                                             GameScr.startFlyText("+" + this.cMPFull * this.myskill.k / 100 + " " + mResources.eV, this.cx, this.cy - this.ch - 20, 0, -2, 10);
                                          }

                                          Service.gI().skill_not_focus((byte)2);
                                       }
                                    }

                                    if (this.bq) {
                                       if (this.me) {
                                          isLockKey = true;
                                          this.statusMe = 3;
                                          this.cvy = -8;
                                          if (this.cy <= TileMap.pxh - 240) {
                                             this.bq = false;
                                             isLockKey = false;
                                             this.statusMe = 4;
                                          }
                                       } else {
                                          this.statusMe = 3;
                                          this.cvy = -8;
                                          if (this.cy <= TileMap.pxh - 240) {
                                             this.cvy = 0;
                                             this.bq = false;
                                             this.cvy = 0;
                                             this.statusMe = 1;
                                          }
                                       }
                                    }

                                    this.ar();
                                    this.az();
                                    if (this.head == 934) {
                                       if (GameCanvas.timeNow - this.eQ > 0L) {
                                          ++this.eP;
                                          if (this.eP > this.eT.length - 1) {
                                             this.eP = 0;
                                             this.eQ = GameCanvas.timeNow + (long)Res.random(2000, 3500);
                                             this.eT = this.eS;
                                             if (Res.rnd(2) == 0) {
                                                this.eT = this.eR;
                                             }
                                          }
                                       } else {
                                          this.eP = 0;
                                       }
                                    }

                                    this.aA();
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

   }

   private void ad() {
      if (this.ef != null) {
         for(int var1 = 0; var1 < this.ef.length; ++var1) {
            if (this.ef[var1] != null) {
               if (this.ef[var1].b != null) {
                  if (!this.ef[var1].e) {
                     this.ef[var1].b.d();
                     this.ef[var1].b.Z = this;
                     if (this.me) {
                        myCharz();
                        myCharz();
                        boolean var2 = true;
                        (new Random()).nextInt(11);
                     }

                     int var3 = this.ef[var1].b.w >> 1;
                     if (this.ef[var1].b.isBigBoss()) {
                        var3 = this.ef[var1].b.getY() + 20;
                     }

                     GameScr.a(this.ef[var1].b.x, this.ef[var1].b.y - var3, this.cdir);
                     this.ef[var1].e = true;
                  }
               } else if (this.ef[var1].c != null && !this.ef[var1].e) {
                  if (this.ef[var1].c.charID >= 0) {
                     this.ef[var1].c.K();
                  }

                  GameScr.a(this.ef[var1].c.cx, this.ef[var1].c.cy - (this.ef[var1].c.ch >> 1), this.cdir);
                  this.ef[var1].e = true;
               }

               ++this.ef[var1].a;
               if (this.ef[var1].a >= this.ef[var1].d.a.length) {
                  this.ef[var1] = null;
               }
            }
         }
      }

      if (this.indexEffTask >= 0 && this.effTask != null && GameCanvas.gameTick % 2 == 0) {
         ++this.indexEffTask;
         if (this.indexEffTask >= this.effTask.a.length) {
            this.indexEffTask = -1;
            this.effTask = null;
         }
      }

   }

   private void ae() {
      if (this.endMovePointCommand != null) {
         Command var1 = this.endMovePointCommand;
         this.endMovePointCommand = null;
         var1.performAction();
      }

   }

   private void af() {
      if (GameCanvas.gameTick % 20 == 0 && this.charID >= 0) {
         this.i = true;

         int var1;
         for(var1 = 0; var1 < GameScr.vCharInMap.size(); ++var1) {
            Char var2 = null;

            try {
               var2 = (Char)GameScr.vCharInMap.elementAt(var1);
            } catch (Exception var5) {
            }

            if (var2 != null && !var2.equals(this) && (var2.cy == this.cy && Res.g(var2.cx - this.cx) < 35 || this.cy - var2.cy < 32 && this.cy - var2.cy > 0 && Res.g(var2.cx - this.cx) < 24)) {
               this.i = false;
            }
         }

         for(var1 = 0; var1 < GameScr.vNpc.size(); ++var1) {
            Npc var5 = null;

            try {
               var5 = (Npc)GameScr.vNpc.elementAt(var1);
            } catch (Exception var4) {
            }

            if (var5 != null && var5.cy == this.cy && Res.g(var5.cx - this.cx) < 24) {
               this.i = false;
            }
         }
      }

   }

   private void ag() {
      if (this.statusMe != 14 && this.statusMe != 5) {
         if (this.skillPaint != null && (this.charFocus != null && this.c(this.charFocus) && this.charFocus.statusMe == 14 || this.mobFocus != null && this.mobFocus.status == 0)) {
            if (!this.me) {
               if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) == 2) {
                  this.statusMe = 1;
               } else {
                  this.statusMe = 6;
               }

               this.cp3 = 0;
            }

            this.cb = 0;
            this.skillPaint = null;
            this.skillPaintRandomPaint = null;
            this.eff0 = this.eff1 = this.eff2 = null;
            this.dT = this.dU = this.dV = 0;
            this.mobFocus = null;
            this.charFocus = null;
            this.ef = null;
            this.currentMovePoint = null;
            this.arr = null;
            if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) != 2) {
               this.bQ = 5;
            }
         }

         if (this.skillPaint != null && this.arr == null && this.D() != null && this.cb >= this.D().length) {
            if (!this.me) {
               if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) == 2) {
                  this.statusMe = 1;
               } else {
                  this.statusMe = 6;
               }

               this.cp3 = 0;
            }

            this.cb = 0;
            this.skillPaint = null;
            this.skillPaintRandomPaint = null;
            this.eff0 = this.eff1 = this.eff2 = null;
            this.dT = this.dU = this.dV = 0;
            this.arr = null;
            if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) != 2) {
               this.bQ = 5;
            }
         }

         SkillInfoPaint[] var1;
         if ((var1 = this.D()) != null && this.cb >= 0 && this.cb <= var1.length - 1) {
            if (var1[this.cb].b != 0) {
               this.eff0 = GameScr.y[var1[this.cb].b - 1];
               this.dT = this.dW = this.dZ = 0;
            }

            if (var1[this.cb].e != 0) {
               this.eff1 = GameScr.y[var1[this.cb].e - 1];
               this.dU = this.dX = this.ea = 0;
            }

            if (var1[this.cb].h != 0) {
               this.eff2 = GameScr.y[var1[this.cb].h - 1];
               this.dV = this.dY = this.eb = 0;
            }

            int var3 = this.cb;
            if (var1 != null && var1[var3] != null && var3 >= 0 && var3 <= var1.length - 1 && var1[var3].k != 0) {
               int var4;
               if ((var4 = var1[var3].k) >= 100) {
                  Object var10000;
                  if (this.mobFocus == null) {
                     var10000 = this.charFocus;
                  } else {
                     var10000 = this.mobFocus;
                  }

                  if (var10000 != null) {
                     int var6 = Res.g(((IMapObject)var10000).getX() - this.cx);
                     int var7 = Res.g(((IMapObject)var10000).getY() - this.cy);
                     byte var10;
                     if (var6 > var7 * 4) {
                        var10 = 0;
                     } else {
                        if (((IMapObject)var10000).getY() < this.cy) {
                           var10 = -3;
                        } else {
                           var10 = 3;
                        }

                        BigBoss var9;
                        if (var10000 instanceof BigBoss && (var9 = (BigBoss)var10000).b) {
                           var10 = -20;
                        }
                     }

                     this.dart = new PlayerDart(this, var4 - 100, this.skillPaintRandomPaint, this.cx + (var1[var3].l - 10) * this.cdir, this.cy + var1[var3].m + var10);
                     if (this.myskill != null) {
                        if (this.myskill.template.id == 1) {
                           SoundMn.gI();
                        } else if (this.myskill.template.id == 3) {
                           SoundMn.gI();
                        } else if (this.myskill.template.id == 5) {
                           SoundMn.gI();
                        } else if (this.myskill.template.id == 11) {
                           SoundMn.gI();
                        }
                     }
                  } else if (this.isFlyAndCharge || this.isUseSkillAfterCharge) {
                     this.C();
                  }
               } else {
                  this.arr = new Arrow(this, GameScr.v[var4 - 1]);
                  this.arr.a = 10;
                  this.arr.b = this.cx + var1[var3].l;
                  this.arr.c = this.cy + var1[var3].m;
               }
            }

            if ((this.mobFocus != null || !this.me && this.charFocus != null || this.me && this.charFocus != null && (this.c(this.charFocus) || this.y()) && this.arr == null && this.dart == null) && this.cb == var1.length - 1) {
               this.E();
            }

            if (!this.me) {
               Object var8 = null;
               if (this.mobFocus != null) {
                  var8 = this.mobFocus;
               } else if (this.charFocus != null) {
                  var8 = this.charFocus;
               }

               if (var8 != null) {
                  if (Res.g(((IMapObject)var8).getX() - this.cx) < 10) {
                     if (((IMapObject)var8).getX() > this.cx) {
                        this.cx -= 10;
                     } else {
                        this.cx += 10;
                     }
                  }

                  if (((IMapObject)var8).getX() > this.cx) {
                     this.cdir = 1;
                     return;
                  }

                  this.cdir = -1;
               }
            }
         }
      }

   }

   public void setResetPoint(int var1, int var2) {
      InfoDlg.hide();
      Res.outz("REST POINT x= " + var1 + " y= " + var2);
      this.currentMovePoint = null;
      if (this.cy - var2 == 0) {
         this.cx = var1;
         ischangingMap = false;
         isLockKey = false;
      } else {
         this.statusMe = 16;
         this.cp2 = var1;
         this.cp3 = var2;
         this.cp1 = 0;
         myCharz().cxSend = var1;
         myCharz().cySend = var2;
      }

   }

   private void ah() {
      InfoDlg.hide();
      GameCanvas.clearAllPointerEvent();
      this.currentMovePoint = null;
      ++this.cp1;
      this.cx += (this.cp2 - this.cx) / 4;
      if (this.cp1 > 7) {
         this.cy += (this.cp3 - this.cy) / 4;
      } else {
         this.cy += this.cp1 - 10;
      }

      if (Res.g(this.cp2 - this.cx) < 4 && Res.g(this.cp3 - this.cy) < 10) {
         this.cx = this.cp2;
         this.cy = this.cp3;
         this.statusMe = 1;
         this.cp3 = 0;
         ischangingMap = false;
         Service.gI().charMove();
      }

      this.as = 23;
   }

   private void ai() {
      this.dM = 0;
      ++this.cp1;
      if (this.cdir == 1) {
         if ((TileMap.tileTypeAtPixel(this.cx + this.chw, this.cy - this.chh) & 4) == 4) {
            this.cvx = 0;
         }
      } else if ((TileMap.tileTypeAtPixel(this.cx - this.chw, this.cy - this.chh) & 8) == 8) {
         this.cvx = 0;
      }

      if (this.cy > this.ch && TileMap.tileTypeAt(this.cx, this.cy - this.ch + 24, 8192)) {
         if (!TileMap.tileTypeAt(this.cx, this.cy, 2)) {
            this.statusMe = 4;
            this.cp1 = 0;
            this.cp2 = 0;
            this.cvy = 1;
         } else {
            this.cy = TileMap.e(this.cy);
         }
      }

      this.cx += this.cvx;
      this.cy += this.cvy;
      if (this.cy < 0) {
         this.cy = this.cvy = 0;
      }

      if (this.cvy == 0) {
         if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) != 2) {
            this.statusMe = 4;
            this.cvx = (this.cspeed >> 1) * this.cdir;
            this.cp1 = this.cp2 = 0;
         }
      } else if (this.cvy < 0) {
         ++this.cvy;
         if (this.cvy == 0) {
            this.cvy = 1;
         }
      } else {
         if (this.cvy < 20 && this.cp1 % 5 == 0) {
            ++this.cvy;
         }

         if (this.cvy > 3) {
            this.cvy = 3;
         }

         if ((TileMap.tileTypeAtPixel(this.cx, this.cy + 3) & 2) == 2 && this.cy <= TileMap.f(this.cy + 3)) {
            this.cvx = this.cvy = 0;
            this.cy = TileMap.f(this.cy + 3);
         }
      }

      if (this.cvx > 0) {
         --this.cvx;
      } else if (this.cvx < 0) {
         ++this.cvx;
      }

   }

   private void aj() {
      this.isFreez = false;
      if (this.isCharge) {
         this.isCharge = false;
         SoundMn.gI();
         Service.gI().skill_not_focus((byte)3);
      }

      this.cx += this.cvx * this.cdir;
      this.cy += this.dC;
      ++this.dC;
      if (this.cp1 == 0) {
         this.as = 7;
      } else {
         this.as = 23;
      }

      if (this.dC == -3) {
         this.as = 8;
      } else if (this.dC == -2) {
         this.as = 9;
      } else if (this.dC == -1) {
         this.as = 10;
      } else if (this.dC == 0) {
         this.as = 11;
      }

      if (this.dC == 0) {
         this.statusMe = 6;
         this.cp3 = 0;
         ((MovePoint)this.bF.firstElement()).c = 4;
         this.cp1 = 0;
         this.cvy = 1;
      }

   }

   public void hide() {
      this.isHide = true;
      EffecMn.addEff(new Effect(107, this.cx, this.cy + 25, 3, 15, 1));
   }

   public void r() {
      this.isHide = false;
      EffecMn.addEff(new Effect(107, this.cx, this.cy + 25, 3, 10, 1));
   }

   private void ak() {
      if (!GameCanvas.panel.isShow && !this.cD && !this.isFusion && !this.isSetPos && !this.isPet && !this.isMiniPet && !GameCanvas.lowGraphic && this.isMonkey != 1) {
         if (this.me) {
            if (!cU && this.idAuraEff >= 0) {
               return;
            }
         } else if (this.idAuraEff >= 0) {
            return;
         }

         ++this.dM;
         if (this.S < 14) {
            if (this.S >= 9 && !GameCanvas.lowGraphic && (this.dM == 40 || this.dM == 50)) {
               GameCanvas.gI().a(-1, this.cx - -8, this.cy);
               GameCanvas.gI().a(1, this.cx - 8, this.cy);
               this.e(1);
            }

            if (this.dM > 50 && this.S >= 9) {
               if (this.cgender == 0) {
                  if (GameCanvas.gameTick % 25 == 0) {
                     ServerEffect.addServerEffect(114, (Char)this, 1);
                  }

                  if (this.S >= 13 && GameCanvas.gameTick % 4 == 0) {
                     ServerEffect.addServerEffect(132, (Char)this, 1);
                  }
               }

               if (this.cgender == 1) {
                  if (GameCanvas.gameTick % 4 == 0) {
                     ServerEffect.addServerEffect(132, (Char)this, 1);
                  }

                  if (this.S >= 13 && GameCanvas.gameTick % 7 == 0) {
                     ServerEffect.addServerEffect(131, (Char)this, 1);
                  }
               }

               if (this.cgender == 2) {
                  if (GameCanvas.gameTick % 7 == 0) {
                     ServerEffect.addServerEffect(131, (Char)this, 1);
                  }

                  if (this.S >= 13 && GameCanvas.gameTick % 25 == 0) {
                     ServerEffect.addServerEffect(114, (Char)this, 1);
                  }
               }
            }
         }
      }

   }

   private void al() {
      int var1 = this.isMonkey == 1 && !this.me ? 2 : 1;
      if (this.cx >= GameScr.cmx && this.cx <= GameScr.cmx + GameCanvas.w) {
         if (this.isMonkey == 0) {
            SoundMn.gI();
         } else {
            SoundMn.gI();
         }
      }

      this.dM = 0;
      this.isFreez = false;
      if (this.isCharge) {
         this.isCharge = false;
         SoundMn.gI();
         Service.gI().skill_not_focus((byte)3);
      }

      int var2 = 0;
      if (!this.me && this.currentMovePoint != null) {
         var2 = c(this.cx - this.currentMovePoint.xEnd);
      }

      ++this.cp1;
      if (this.cp1 >= 10) {
         this.cp1 = 0;
         this.N = 0;
      }

      this.as = (this.cp1 >> 1) + 2;
      if ((TileMap.tileTypeAtPixel(this.cx, this.cy - 1) & 64) == 64) {
         this.cx += this.cvx * var1 >> 1;
      } else {
         this.cx += this.cvx * var1;
      }

      if (this.cdir == 1) {
         if (TileMap.tileTypeAt(this.cx + this.chw, this.cy - this.chh, 4)) {
            if (this.me) {
               this.cvx = 0;
               this.cx = TileMap.f(this.cx + this.chw) - this.chw;
            } else {
               this.am();
            }
         }
      } else if (TileMap.tileTypeAt(this.cx - this.chw - 1, this.cy - this.chh, 8)) {
         if (this.me) {
            this.cvx = 0;
            this.cx = TileMap.f(this.cx - this.chw - 1) + TileMap.size + this.chw;
         } else {
            this.am();
         }
      }

      if (this.me) {
         if (this.cvx > 0) {
            --this.cvx;
         } else if (this.cvx < 0) {
            ++this.cvx;
         } else {
            if (this.cx - this.cxSend != 0 && this.me) {
               Service.gI().charMove();
            }

            this.statusMe = 1;
            this.N = 0;
         }
      }

      if ((TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) != 2) {
         if (this.me) {
            if (this.cx - this.cxSend != 0 || this.cy - this.cySend != 0) {
               Service.gI().charMove();
            }

            this.as = 7;
            this.statusMe = 4;
            this.bQ = 0;
            this.cvx = 3 * this.cdir;
            this.cp2 = 0;
         } else {
            this.am();
         }
      }

      if (!this.me && this.currentMovePoint != null && c(this.cx - this.currentMovePoint.xEnd) > var2) {
         this.am();
      }

      GameCanvas.gI().a(this.cdir, this.cx - (this.cdir << 3), this.cy);
      this.ax();
      this.e(2);
   }

   private void am() {
      this.statusMe = 6;
      this.cp3 = 0;
      this.cvx = 0;
      this.cvy = 0;
      this.cp1 = this.cp2 = 0;
   }

   private static int c(int var0) {
      return var0 > 0 ? var0 : -var0;
   }

   private void an() {
      this.at();
      this.e(3);
      this.dM = 0;
      this.isFreez = false;
      if (this.isCharge) {
         this.isCharge = false;
         SoundMn.gI();
         Service.gI().skill_not_focus((byte)3);
      }

      this.cx += this.cvx;
      this.cy += this.cvy;
      if (this.cy < 0) {
         this.cy = 0;
         this.cvy = -1;
      }

      ++this.cvy;
      if (this.cvy > 0) {
         this.cvy = 0;
      }

      if (!this.me && this.currentMovePoint != null) {
         label96: {
            int var1;
            if ((var1 = this.currentMovePoint.xEnd - this.cx) > 0) {
               if (this.cvx > var1) {
                  this.cvx = var1;
               }

               if (this.cvx >= 0) {
                  break label96;
               }
            } else if (var1 < 0) {
               if (this.cvx < var1) {
                  this.cvx = var1;
               }

               if (this.cvx <= 0) {
                  break label96;
               }
            }

            this.cvx = var1;
         }
      }

      if (this.cdir == 1) {
         if ((TileMap.tileTypeAtPixel(this.cx + this.chw, this.cy - 1) & 4) == 4 && this.cx <= TileMap.f(this.cx + this.chw) + 12) {
            this.cx = TileMap.f(this.cx + this.chw) - this.chw;
            this.cvx = 0;
         }
      } else if ((TileMap.tileTypeAtPixel(this.cx - this.chw, this.cy - 1) & 8) == 8 && this.cx >= TileMap.f(this.cx - this.chw) + 12) {
         this.cx = TileMap.f(this.cx + 24 - this.chw) + this.chw;
         this.cvx = 0;
      }

      if (this.cvy == 0) {
         if (this.me) {
            this.ao();
         } else {
            this.am();
         }
      }

      if (this.me && !ischangingMap && this.ac()) {
         Service.gI().charMove();
         if (TileMap.b()) {
            ischangingMap = true;
            Service.gI().getMapOffline();
         } else {
            Service.gI().requestChangeMap();
         }

         isLockKey = true;
         ischangingMap = true;
         GameCanvas.clearKeyHold();
         GameCanvas.clearKeyPressed();
         InfoDlg.a();
      } else {
         if (this.statusMe != 16 && (TileMap.tileTypeAt(this.cx, this.cy - this.ch + 24, 8192) || this.cy < 0)) {
            this.statusMe = 4;
            this.cp1 = 0;
            this.cp2 = 0;
            this.cvy = 1;
            this.bQ = 0;
            if (this.cy < 0) {
               this.cy = 0;
            }

            this.cy = TileMap.e(this.cy + 25);
            GameCanvas.clearKeyHold();
         }

         if (this.cp3 < 0) {
            ++this.cp3;
         }

         this.as = 7;
         if (!this.me && this.currentMovePoint != null && this.cy < this.currentMovePoint.yEnd) {
            this.am();
         }
      }

   }

   private void ao() {
      this.e = this.cy;
      this.cp1 = 0;
      this.cp2 = 0;
      this.statusMe = 10;
      this.cvx = this.cdir << 2;
      this.cvy = 0;
      this.cy = TileMap.e(this.cy) + 12;
      if (this.me && (this.cx - this.cxSend != 0 || this.cy - this.cySend != 0) && (Res.g(myCharz().cx - myCharz().cxSend) > 96 || Res.g(myCharz().cy - myCharz().cySend) > 24)) {
         Service.gI().charMove();
      }

   }

   private void ap() {
      if (!this.holder) {
         this.dM = 0;
         if (this.cy + 4 >= TileMap.pxh) {
            this.statusMe = 1;
            if (this.me) {
               SoundMn.gI();
            }

            this.cvx = this.cvy = 0;
            this.cp3 = 0;
         } else {
            if (this.cy % 24 == 0 && (TileMap.tileTypeAtPixel(this.cx, this.cy) & 2) == 2) {
               this.bQ = 0;
               if (this.me) {
                  if (this.cy - this.cySend > 0 || this.cx - this.cxSend != 0 || this.cy - this.cySend < 0) {
                     Service.gI().charMove();
                  }

                  this.cvx = this.cvy = 0;
                  this.cp1 = this.cp2 = 0;
                  this.statusMe = 1;
                  this.cp3 = 0;
                  return;
               }

               this.am();
               this.as = 0;
               GameCanvas.gI().a(-1, this.cx - -8, this.cy);
               GameCanvas.gI().a(1, this.cx - 8, this.cy);
               this.e(1);
            }

            if (this.bQ > 0) {
               --this.bQ;
               if (this.bQ % 10 > 5) {
                  ++this.cy;
               } else {
                  --this.cy;
               }
            } else {
               if (this.cvy < -4) {
                  this.as = 7;
               } else {
                  this.as = 12;
               }

               this.cx += this.cvx;
               if (!this.me && this.currentMovePoint != null) {
                  label142: {
                     int var1;
                     if ((var1 = this.currentMovePoint.xEnd - this.cx) > 0) {
                        if (this.cvx > var1) {
                           this.cvx = var1;
                        }

                        if (this.cvx >= 0) {
                           break label142;
                        }
                     } else if (var1 < 0) {
                        if (this.cvx < var1) {
                           this.cvx = var1;
                        }

                        if (this.cvx <= 0) {
                           break label142;
                        }
                     }

                     this.cvx = var1;
                  }
               }

               ++this.cvy;
               if (this.cvy > 8) {
                  this.cvy = 8;
               }

               if (this.skillPaintRandomPaint == null) {
                  this.cy += this.cvy;
               }

               if (this.cdir == 1) {
                  if ((TileMap.tileTypeAtPixel(this.cx + this.chw, this.cy - 1) & 4) == 4 && this.cx <= TileMap.f(this.cx + this.chw) + 12) {
                     this.cx = TileMap.f(this.cx + this.chw) - this.chw;
                     this.cvx = 0;
                  }
               } else if ((TileMap.tileTypeAtPixel(this.cx - this.chw, this.cy - 1) & 8) == 8 && this.cx >= TileMap.f(this.cx - this.chw) + 12) {
                  this.cx = TileMap.f(this.cx + 24 - this.chw) + this.chw;
                  this.cvx = 0;
               }

               if (this.cvy > 3 && (this.e == 0 || this.e <= TileMap.e(this.cy + 3)) && (TileMap.tileTypeAtPixel(this.cx, this.cy + 3) & 2) == 2) {
                  if (this.me) {
                     this.e = 0;
                     this.cvx = this.cvy = 0;
                     this.cp1 = this.cp2 = 0;
                     this.cy = TileMap.f(this.cy + 3);
                     this.statusMe = 1;
                     if (this.me) {
                        SoundMn.gI();
                     }

                     this.cp3 = 0;
                     GameCanvas.gI().a(-1, this.cx - -8, this.cy);
                     GameCanvas.gI().a(1, this.cx - 8, this.cy);
                     this.e(1);
                     if (this.cy - this.cySend > 0) {
                        if (this.me) {
                           Service.gI().charMove();
                           return;
                        }
                     } else if ((this.cx - this.cxSend != 0 || this.cy - this.cySend < 0) && this.me) {
                        Service.gI().charMove();
                        return;
                     }
                  } else {
                     this.am();
                     this.cy = TileMap.f(this.cy + 3);
                     this.as = 0;
                     GameCanvas.gI().a(-1, this.cx - -8, this.cy);
                     GameCanvas.gI().a(1, this.cx - 8, this.cy);
                     this.e(1);
                  }
               } else {
                  this.as = 12;
                  if (!this.me) {
                     if ((TileMap.tileTypeAtPixel(this.cx, this.cy + 1) & 2) == 2) {
                        this.as = 0;
                     }

                     if (this.currentMovePoint != null && this.cy > this.currentMovePoint.yEnd) {
                        this.am();
                     }
                  }
               }
            }
         }
      }

   }

   private void aq() {
      int var1 = this.isMonkey == 1 && !this.me ? 2 : 1;
      this.at();
      if (this.statusMe == 16 || !TileMap.tileTypeAt(this.cx, this.cy - this.ch + 24, 8192) && this.cy >= 0) {
         int var2 = this.cy;
         ++this.cp1;
         if (this.cp1 >= 9) {
            this.cp1 = 0;
            if (!this.me) {
               this.cvx = this.cvy = 0;
            }

            this.N = 0;
         }

         this.as = 8;
         if (Res.g(this.cvx) <= 4 && this.me) {
            if (this.currentMovePoint != null) {
               int var3 = c(this.cx - this.currentMovePoint.xEnd);
               int var4 = c(this.cy - this.currentMovePoint.yEnd);
               if (var3 > var4 * 10) {
                  this.as = 8;
               } else if (var3 > var4 && var3 > 48 && var4 > 32) {
                  this.as = 8;
               } else {
                  this.as = 7;
               }
            } else {
               if (this.cvy < 0) {
                  this.cvy = 0;
               }

               if (this.cvy > 16) {
                  this.cvy = 16;
               }

               this.as = 7;
            }
         }

         if (!this.me) {
            if (c(this.cvx) < 2) {
               this.cvx = (this.cdir << 1) * var1;
            }

            if (this.cvy != 0) {
               this.as = 7;
            }

            if (c(this.cvx) <= 2) {
               ++this.cp2;
               if (this.cp2 > 32) {
                  this.statusMe = 4;
                  this.cvx = 0;
                  this.cvy = 0;
               }
            }
         }

         if (this.cdir == 1) {
            if (TileMap.tileTypeAt(this.cx + this.chw, this.cy - 1, 4)) {
               this.cvx = 0;
               this.cx = TileMap.f(this.cx + this.chw) - this.chw;
               if (this.cvy == 0) {
                  this.currentMovePoint = null;
               }
            }
         } else if (TileMap.tileTypeAt(this.cx - this.chw - 1, this.cy - 1, 8)) {
            this.cvx = 0;
            this.cx = TileMap.f(this.cx - this.chw - 1) + TileMap.size + this.chw;
            if (this.cvy == 0) {
               this.currentMovePoint = null;
            }
         }

         this.cx += this.cvx * var1;
         this.cy += this.cvy * var1;
         if (!this.dy && var2 - this.cy == 0) {
            ++this.dM;
            ++this.dL;
            this.bS += !this.dK ? 1 : -1;
            if (this.dL == 10) {
               this.dL = 0;
               this.dK = !this.dK;
            }

            if (this.dM > 20) {
               this.bQ = 10;
               if (GameCanvas.gameTick % 3 == 0) {
                  ServerEffect.a(111, this.cx + (this.cdir == 1 ? -17 : 27), this.cy + this.bS + 13, 1, this.cdir != 1 ? 2 : 0);
               }
            }
         }

         if (this.me) {
            if (this.cvx > 0) {
               --this.cvx;
            } else if (this.cvx < 0) {
               ++this.cvx;
            } else if (this.cvy == 0) {
               this.statusMe = 4;
               this.au();
               Service.gI().charMove();
            }

            if ((TileMap.tileTypeAtPixel(this.cx, this.cy + 20) & 2) == 2 || (TileMap.tileTypeAtPixel(this.cx, this.cy + 40) & 2) == 2) {
               if (this.cvy == 0) {
                  this.bQ = 0;
               }

               this.e = 0;
               this.cvx = this.cvy = 0;
               this.cp1 = this.cp2 = 0;
               this.statusMe = 4;
               this.e(3);
            }

            if (c(this.cx - this.cxSend) > 96 || c(this.cy - this.cySend) > 24) {
               Service.gI().charMove();
            }
         }
      } else {
         if (this.cy - this.ch < 0) {
            this.cy = this.ch;
         }

         this.as = 7;
         this.statusMe = 4;
         this.cvx = 0;
         this.cp2 = 0;
         this.currentMovePoint = null;
      }

   }

   private void ar() {
      ++this.dm;
      if (this.dm > this.dl.length - 1) {
         this.dm = 0;
      }

      ++this.dn;
      if (this.dn > 1000) {
         this.dn = 0;
      }

      if (this.dx && !this.dy) {
         this.dr = this.cy;
         if (this._do == 0) {
            if (this.dq - this.cx >= this.dw) {
               this.dq -= this.dw;
               return;
            }

            this.dq = this.cx;
            this.dy = true;
            this.dz = false;
            return;
         }

         if (this._do == 2) {
            if (this.cx - this.dq >= this.dw) {
               this.dq += this.dw;
               return;
            }

            this.dq = this.cx;
            this.dy = true;
            this.dz = false;
            return;
         }
      } else {
         if (this.dy) {
            if ((this.statusMe == 14 || this.ySd - this.cy < 24) && this.ySd - this.cy < 24 && !this.dz) {
               this.dx = false;
               this.dy = false;
               this.dz = true;
               this.dv = 0;
            }

            if (this.cp1 % 15 < 5) {
               this.as = 0;
            } else {
               this.as = 1;
            }

            this._do = this.cdir;
            this.ak();
            if (this._do < 0) {
               this._do = 0;
               this.ds = -20;
            } else if (this._do == 1) {
               this._do = 2;
               this.ds = -30;
               if (this.bw) {
                  this.ds = -38;
               }
            }

            if (this.D() != null) {
               this.dt = -15;
            } else {
               this.dt = -17;
            }

            this.dr = this.cy;
            this.dq = this.cx;
            return;
         }

         if (this.dz) {
            if (this._do == 0) {
               if (this.dq > GameScr.cmx - 100) {
                  this.dq -= 20;
                  return;
               }

               this.dx = false;
               this.dy = false;
               this.dz = false;
               return;
            }

            if (this._do == 2) {
               if (this.dq < GameScr.cmx + GameCanvas.w + 50) {
                  this.dq += 20;
                  return;
               }

               this.dx = false;
               this.dy = false;
               this.dz = false;
               return;
            }
         } else if (!this.dx || !this.dy || !this.dz) {
            this.dq = GameScr.cmx - 100;
            this.dr = GameScr.cmy - 100;
         }
      }

   }

   private static void as() {
      if (Mob.arrMobTemplate[50].data == null) {
         Mob.arrMobTemplate[50].data = new EffectData();
         String var0 = "/Mob/50";
         if ("".getClass().getResourceAsStream(var0) != null) {
            Mob.arrMobTemplate[50].data.a(var0 + "/data");
            Mob.arrMobTemplate[50].data.a = mSystem.load(var0 + "/img.png");
         } else {
            Service.gI().h(50);
         }

         Mob.K.addElement("50");
      }

   }

   public void checkFrameTick(int[] var1) {
      ++this.dN;
      if (this.dN > var1.length - 1) {
         this.dN = 0;
      }

      this.dO = var1[this.dN];
   }

   public void b(mGraphics var1) {
      if (this.dq > GameScr.cmx && this.dq < GameScr.cmx + GameCanvas.w) {
         FrameImage var2;
         if (this.me) {
            if (this.dz || this.dx || this.dy) {
               if (this.bt >= bs) {
                  if ((var2 = mSystem.d(this.dQ + (this.bt - bs) + "_1")) != null) {
                     var2.a(this.dn / 2 % var2.c, this.dq, this.dr + this.bS, this._do, 3, var1);
                  }

                  return;
               }

               if (this.bx) {
                  this.checkFrameTick(this.dP);
                  if (Mob.arrMobTemplate[50] != null && Mob.arrMobTemplate[50].data != null) {
                     Mob.arrMobTemplate[50].data.a(var1, this.dO, this.dq + (this.cdir == 1 ? -8 : 8), this.dr + 35, this.cdir == 1 ? 0 : 1, 0);
                     return;
                  }

                  as();
                  return;
               }

               if (this.bw) {
                  var1.drawRegion(dj, 0, this.dl[this.dm] * 60, 60, 60, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                  return;
               }

               if (this.dp == 0) {
                  if (!this.bv) {
                     var1.drawRegion(n, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                     return;
                  }

                  var1.drawRegion(df, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                  return;
               }

               if (this.dp == 1) {
                  if (!this.bv) {
                     var1.drawRegion(dd, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                     return;
                  }

                  var1.drawRegion(dh, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                  return;
               }
            }
         } else if (!this.me) {
            if (this.bt >= bs) {
               if ((var2 = mSystem.d(this.dQ + (this.bt - bs) + "_1")) != null) {
                  var2.a(this.dn / 2 % var2.c, this.dq, this.dr + this.bS, this._do, 3, var1);
               }

               return;
            }

            if (this.bx) {
               this.checkFrameTick(this.dP);
               if (Mob.arrMobTemplate[50] != null && Mob.arrMobTemplate[50].data != null) {
                  Mob.arrMobTemplate[50].data.a(var1, this.dO, this.dq + (this.cdir == 1 ? -8 : 8), this.dr + 35, this.cdir == 1 ? 0 : 1, 0);
                  return;
               }

               as();
               return;
            }

            if (this.bw) {
               var1.drawRegion(dj, 0, this.dl[this.dm] * 60, 60, 60, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
               return;
            }

            if (this.dy) {
               if (this.dp == 0) {
                  if (!this.bv) {
                     var1.drawRegion(n, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                     return;
                  }

                  var1.drawRegion(df, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                  return;
               }

               if (this.dp == 1) {
                  if (!this.bv) {
                     var1.drawRegion(dd, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                     return;
                  }

                  var1.drawRegion(dh, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
               }
            }
         }
      }

   }

   private void at() {
      int var3;
      if (this.me) {
         boolean var2 = false;
         var3 = -1;
         Item[] var4 = this.arrItemBody;

         for(int var5 = 0; var5 < var4.length; ++var5) {
            if (var4[var5] != null && (var4[var5].template.type == 24 || var4[var5].template.type == 23)) {
               if (var4[var5].template.part >= 0) {
                  var3 = (short)(bs + var4[var5].template.part);
               } else {
                  var3 = var4[var5].template.id;
               }

               var2 = true;
               break;
            }
         }

         this.bv = false;
         this.bx = false;
         this.bw = false;
         this.bt = -1;
         if (var3 != 349 && var3 != 350 && var3 != 351) {
            if (var3 == 396) {
               this.bw = true;
            } else if (var3 == 532) {
               this.bx = true;
            } else if (var3 >= bs) {
               this.bt = (short)var3;
            }
         } else {
            this.bv = true;
         }

         this.bu = var2;
         if (TileMap.a()) {
            this.bu = false;
         }
      }

      if (this.bu) {
         if (this.ySd - this.cy <= 20) {
            this.du = this.cx;
         }

         if (this.dv < 100) {
            this.dv = Res.g(this.du - this.cx);
         }

         if (this.dv >= 70 && this.ySd - this.cy > 30 && !this.dx && !this.dz) {
            int var7 = this.cgender;
            var3 = this.cdir;
            int var6 = this.charID;
            this._do = var3;
            this.dp = var7;
            this.dw = 30;
            if (this._do < 0) {
               this._do = 0;
               this.dq = GameScr.cmx + GameCanvas.w + 50;
               this.ds = -20;
            } else if (this._do == 1) {
               this._do = 2;
               this.dq = GameScr.cmx - 100;
               this.ds = -30;
            }

            this.dt = -17;
            this.dr = this.cy;
            this.dm = 0;
            this.dn = 0;
            this.dy = false;
            this.dz = false;
            this.dx = true;
         }
      }

   }

   private void au() {
      boolean var1 = true;

      for(int var2 = 0; var2 < 150; var2 += 24) {
         if ((TileMap.tileTypeAtPixel(this.cx, this.cy + var2) & 2) == 2 || this.cy + var2 > TileMap.tmh * TileMap.size - 24) {
            var1 = false;
            break;
         }
      }

      if (var1) {
         this.bQ = 40;
      }

   }

   public void setDefaultPart() {
      this.setDefaultWeapon();
      this.setDefaultBody();
      this.setDefaultLeg();
   }

   public void setDefaultWeapon() {
      if (this.cgender == 0) {
         this.bY = 0;
      }

   }

   public void setDefaultBody() {
      if (this.cgender == 0) {
         this.body = 57;
      } else if (this.cgender == 1) {
         this.body = 59;
      } else if (this.cgender == 2) {
         this.body = 57;
      }

   }

   public void setDefaultLeg() {
      if (this.cgender == 0) {
         this.leg = 58;
      } else if (this.cgender == 1) {
         this.leg = 60;
      } else if (this.cgender == 2) {
         this.leg = 58;
      }

   }

   public final boolean w() {
      return this.myskill != null && this.myskill.template.isUseAlone();
   }

   public final boolean x() {
      return this.myskill != null && this.myskill.template.isSkillSpec();
   }

   public final boolean y() {
      return this.myskill != null && this.myskill.template.isBuffToPlayer();
   }

   public final boolean z() {
      return !this.isUseSkillAfterCharge && this.myskill != null && (this.myskill.template.id == 10 || this.myskill.template.id == 11);
   }

   public void setSkillPaint(SkillPaint var1, int var2) {
      this.ek = false;
      if (!this.cP && (!this.me || this.myskill.template.id != 9 || this.cHP > this.cHPFull / 10)) {
         if (this.me) {
            if (this.mobFocus == null && this.charFocus == null) {
               this.C();
            }

            if (this.mobFocus != null && (this.mobFocus.status == 1 || this.mobFocus.status == 0)) {
               this.C();
            }

            if (this.charFocus != null && (this.charFocus.statusMe == 14 || this.charFocus.statusMe == 5)) {
               this.C();
            }

            if (this.myskill.template.id == 23) {
               if (this.charFocus != null && this.charFocus.holdEffID != 0) {
                  return;
               }

               if (this.mobFocus != null && this.mobFocus.j != 0) {
                  return;
               }

               if (this.holdEffID != 0) {
                  return;
               }
            }

            if (this.sleepEff || this.blindEff) {
               return;
            }
         }

         if ((!this.me || this.dart == null) && !TileMap.d()) {
            long var3 = System.currentTimeMillis();
            if (this.me) {
               if (this.y() && this.charFocus == null) {
                  return;
               }

               if (var3 - this.myskill.lastTimeUseThisSkill < (long)this.myskill.coolDown) {
                  this.myskill.paintCanNotUseSkill = true;
                  return;
               }

               this.myskill.lastTimeUseThisSkill = var3;
               if (this.myskill.template.manaUseType == 2) {
                  this.cMP = 1;
               } else if (this.myskill.template.manaUseType != 1) {
                  this.cMP -= this.myskill.manaUse;
               } else {
                  this.cMP -= this.myskill.manaUse * this.cMPFull / 100;
               }

               --myCharz().cStamina;
               GameScr.gI().bA = true;
               GameScr.gI().bz = 0;
               if (this.cMP < 0) {
                  this.cMP = 0;
               }
            }

            if (this.me) {
               if (this.myskill.template.id == 7) {
                  SoundMn.gI();
               }

               if (this.myskill.template.id == 6) {
                  Service.gI().skill_not_focus((byte)0);
                  GameScr.gI().aZ = true;
                  SoundMn.gI();
               }

               if (this.myskill.template.id == 8) {
                  if (!this.isCharge) {
                     SoundMn.gI();
                     Service.gI().skill_not_focus((byte)1);
                     this.isCharge = true;
                     this.bo = this.m = System.currentTimeMillis();
                  } else {
                     Service.gI().skill_not_focus((byte)3);
                     this.isCharge = false;
                     SoundMn.gI();
                  }
               }

               if (this.myskill.template.id == 13) {
                  if (this.isMonkey != 0) {
                     GameScr.gI().auto = 0;
                     return;
                  }

                  if (this.isCreateDark) {
                     return;
                  }

                  SoundMn.gI();
                  Service.gI().skill_not_focus((byte)6);
                  this.ej = 0;
                  this.isWaitMonkey = true;
                  return;
               }

               if (this.myskill.template.id == 14) {
                  SoundMn.gI();
                  Service.gI().skill_not_focus((byte)7);
                  this.b(true);
               }

               if (this.myskill.template.id == 21) {
                  Service.gI().skill_not_focus((byte)10);
                  return;
               }

               if (this.myskill.template.id == 12) {
                  Service.gI().skill_not_focus((byte)8);
               }

               if (this.myskill.template.id == 19) {
                  Service.gI().skill_not_focus((byte)9);
                  return;
               }
            }

            if (this.isMonkey == 1 && var1.a >= 35 && var1.a <= 41) {
               var1 = GameScr.sks[106];
            }

            if (var1.a >= 128 && var1.a <= 134) {
               var1 = GameScr.sks[var1.a - 65];
               if (this.charFocus != null) {
                  this.cx = this.charFocus.cx;
                  this.cy = this.charFocus.cy;
                  this.currentMovePoint = null;
               }

               if (this.mobFocus != null) {
                  this.cx = this.mobFocus.x;
                  this.cy = this.mobFocus.y;
                  this.currentMovePoint = null;
               }

               ServerEffect.addServerEffect(60, this.cx, this.cy, 1);
               this.cN = true;
            }

            if (var1.a >= 107 && var1.a <= 113) {
               var1 = GameScr.sks[var1.a - 44];
               EffecMn.addEff(new Effect(23, this.cx, this.cy + this.ch / 2, 3, 2, 1));
            }

            this.b(var1, var2);
         }
      }

   }

   public static void A() {
      GameScr.gI().auto = 0;
      myCharz().setSkillPaint(GameScr.sks[myCharz().myskill.skillId], TileMap.tileTypeAt(myCharz().cx, myCharz().cy, 2) ? 0 : 1);
   }

   public void B() {
      if (this.me && (this.isFreez || this.isTeleport1)) {
         GameScr.gI().auto = 0;
      } else {
         long var1 = System.currentTimeMillis();
         if (this.me && var1 - this.myskill.lastTimeUseThisSkill < (long)this.myskill.coolDown) {
            this.myskill.paintCanNotUseSkill = true;
         } else {
            if (this.myskill.template.id == 10) {
               this.b(false);
            }

            if (this.myskill.template.id == 11) {
               this.b(true);
            }
         }
      }

   }

   public void C() {
      this.isFlyAndCharge = false;
      this.isStandAndCharge = false;
      this.isUseSkillAfterCharge = false;
      this.isCreateDark = false;
      if (this.me && this.statusMe != 14 && this.statusMe != 5) {
         this.isLockMove = false;
      }

      GameScr.gI().auto = 0;
   }

   public void b(boolean var1) {
      if (!this.isCreateDark) {
         GameScr.gI().auto = 0;
         if (var1) {
            if (!this.isStandAndCharge) {
               this.ej = 0;
               this.bm = 50000;
               this.ei = 0;
               this.bo = System.currentTimeMillis();
               if (this.me) {
                  this.isLockMove = true;
                  if (this.cgender == 1) {
                     Service.gI().skill_not_focus((byte)4);
                  }
               }

               if (this.cgender == 1) {
                  SoundMn.gI();
               }

               this.isStandAndCharge = true;
               return;
            }
         } else if (!this.isFlyAndCharge) {
            if (this.me) {
               GameScr.gI().auto = 0;
               this.isLockMove = true;
               Service.gI().skill_not_focus((byte)4);
            }

            this.isUseSkillAfterCharge = false;
            this.ej = 0;
            this.isFlyAndCharge = true;
            this.ei = 0;
            this.bm = 50000;
         }
      }

   }

   public void b(SkillPaint var1, int var2) {
      this.skillPaint = var1;
      int var3;
      if (var1.a >= 0 && var1.a <= 6) {
         if ((var3 = Res.random(0, var1.a + 4) - 1) < 0) {
            var3 = 0;
         }

         if (var3 > 6) {
            var3 = 6;
         }

         this.skillPaintRandomPaint = GameScr.sks[var3];
      } else if (var1.a >= 14 && var1.a <= 20) {
         if ((var3 = Res.random(0, var1.a - 14 + 4) - 1) < 0) {
            var3 = 0;
         }

         if (var3 > 6) {
            var3 = 6;
         }

         this.skillPaintRandomPaint = GameScr.sks[var3 + 14];
      } else if (var1.a >= 28 && var1.a <= 34) {
         if ((var3 = Res.random(0, (this.isMonkey == 1 ? 105 : var1.a) - (this.isMonkey == 1 ? 105 : 28) + 4) - 1) < 0) {
            var3 = 0;
         }

         if (var3 > 6) {
            var3 = 6;
         }

         if (this.isMonkey == 1) {
            var3 = 0;
         }

         this.skillPaintRandomPaint = GameScr.sks[var3 + (this.isMonkey == 1 ? 105 : 28)];
      } else if (var1.a >= 63 && var1.a <= 69) {
         if ((var3 = Res.random(0, var1.a - 63 + 4) - 1) < 0) {
            var3 = 0;
         }

         if (var3 > 6) {
            var3 = 6;
         }

         this.skillPaintRandomPaint = GameScr.sks[var3 + 63];
      } else if (var1.a >= 107 && var1.a <= 109) {
         if ((var3 = Res.random(0, var1.a - 107 + 4) - 1) < 0) {
            var3 = 0;
         }

         if (var3 > 6) {
            var3 = 6;
         }

         this.skillPaintRandomPaint = GameScr.sks[var3 + 107];
      } else {
         this.skillPaintRandomPaint = var1;
      }

      this.eg = var2;
      this.cb = 0;
      this.dT = this.dU = this.dV = this.dW = this.dX = this.dY = this.dZ = this.ea = this.eb = 0;
      this.eff0 = null;
      this.eff1 = null;
      this.eff2 = null;
      this.cvy = 0;
   }

   public final SkillInfoPaint[] D() {
      if (this.skillPaint == null) {
         return null;
      } else if (this.skillPaintRandomPaint == null) {
         return null;
      } else {
         return this.eg == 0 ? this.skillPaintRandomPaint.c : this.skillPaintRandomPaint.d;
      }
   }

   public void E() {
      SkillPaint var1;
      if (this.me) {
         var1 = this.skillPaintRandomPaint;
         if (this.dart != null) {
            var1 = this.dart.a;
         }

         if (var1 != null) {
            MyVector var2 = new MyVector("vMob");
            MyVector var3 = new MyVector("vChar");
            if (this.charFocus != null) {
               var3.addElement(this.charFocus);
            } else if (this.mobFocus != null) {
               var2.addElement(this.mobFocus);
            }

            this.ef = new EffectPaint[var2.size() + var3.size()];

            int var4;
            for(var4 = 0; var4 < var2.size(); ++var4) {
               this.ef[var4] = new EffectPaint();
               this.ef[var4].d = GameScr.y[var1.b - 1];
               if (!this.w()) {
                  this.ef[var4].b = (Mob)var2.elementAt(var4);
               }
            }

            for(var4 = 0; var4 < var3.size(); ++var4) {
               this.ef[var4 + var2.size()] = new EffectPaint();
               this.ef[var4 + var2.size()].d = GameScr.y[var1.b - 1];
               this.ef[var4 + var2.size()].c = (Char)var3.elementAt(var4);
            }

            byte var6 = 0;
            if (this.mobFocus != null) {
               var6 = 1;
            } else if (this.charFocus != null) {
               var6 = 2;
            }

            if (var2.size() == 0 && var3.size() == 0) {
               this.C();
            }

            if (this.me && !this.w() && !this.ek) {
               Service.gI().sendPlayerAttack(var2, var3, var6);
               this.ek = true;
               return;
            }
         }
      } else {
         var1 = this.skillPaintRandomPaint;
         if (this.dart != null) {
            var1 = this.dart.a;
         }

         if (var1 != null) {
            int var5;
            if (this.aX != null) {
               this.ef = new EffectPaint[this.aX.length];

               for(var5 = 0; var5 < this.aX.length; ++var5) {
                  this.ef[var5] = new EffectPaint();
                  this.ef[var5].d = GameScr.y[var1.b - 1];
                  this.ef[var5].b = this.aX[var5];
               }

               this.aX = null;
               return;
            }

            if (this.aY != null) {
               this.ef = new EffectPaint[this.aY.length];

               for(var5 = 0; var5 < this.aY.length; ++var5) {
                  this.ef[var5] = new EffectPaint();
                  this.ef[var5].d = GameScr.y[var1.b - 1];
                  this.ef[var5].c = this.aY[var5];
               }

               this.aY = null;
            }
         }
      }

   }

   public final boolean F() {
      if (this.cx < GameScr.cmx) {
         return true;
      } else {
         return this.cx > GameScr.cmx + GameScr.d;
      }
   }

   public final boolean G() {
      if (this.cy < GameScr.cmy) {
         return false;
      } else if (this.cy > GameScr.cmy + GameScr.e + 30) {
         return false;
      } else if (this.F()) {
         return false;
      } else if (this.isSetPos) {
         return false;
      } else {
         return !this.isFusion;
      }
   }

   public void a(int var1, int var2, int var3) {
      this.a = var1;
      this.b = var2;
      this.c = 10;
   }

   public void c(boolean var1) {
      this.ck = var1;
   }

   public void a(mGraphics var1) {
      if (!GraphicsReducer.paintCharSimple(this, var1)) {
         if (!this.isHide) {
            if (this.cZ) {
               this.g(var1);
            } else if (this.ck) {
               if (this.cmtoChar) {
                  GameScr.cmtoX = this.cx - GameScr.f;
                  GameScr.cmtoY = this.cy - GameScr.g - 1;
                  if (!GameCanvas.f) {
                     GameScr.cmtoX += GameScr.i * this.cdir;
                  }
               }
            } else if (this.G()) {
               int var4;
               int var5;
               int var6;
               if (this.petFollow != null) {
                  PetFollow var2 = this.petFollow;
                  var4 = 32;
                  var5 = 32;
                  var6 = GameCanvas.gameTick % 10 > 5 ? 1 : 0;
                  if (var2.l > 0) {
                     var4 = var2.m;
                     var5 = var2.n;
                     var6 = 0;
                  }

                  SmallImage.drawSmallImage(var1, var2.a, var2.c, var2.i, var2.e + 3 + var6, var4, var5, var2.b == 1 ? 0 : 2, StaticObj.f);
               }

               FrameImage var10;
               if (this.dq > GameScr.cmx && this.dq < GameScr.cmx + GameCanvas.w) {
                  if (this.me) {
                     if (this.dz || this.dx || this.dy) {
                        if (this.bt >= bs) {
                           if ((var10 = mSystem.d(this.dQ + (this.bt - bs) + "_0")) != null) {
                              var10.a(this.dn / 2 % var10.c, this.dq, this.dr + this.bS, this._do, 3, var1);
                           }
                        } else if (!this.bx) {
                           if (this.bw) {
                              var1.drawRegion(dk, 0, this.dl[this.dm] * 60, 60, 60, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                           } else if (this.dp == 2) {
                              if (!this.bv) {
                                 var1.drawRegion(de, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                              } else {
                                 var1.drawRegion(di, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                              }
                           } else if (this.dp == 1) {
                              if (!this.bv) {
                                 var1.drawRegion(dc, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                              } else {
                                 var1.drawRegion(dg, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                              }
                           }
                        }
                     }
                  } else if (!this.me) {
                     if (this.bt >= bs) {
                        if ((var10 = mSystem.d(this.dQ + (this.bt - bs) + "_0")) != null) {
                           var10.a(this.dn / 2 % var10.c, this.dq, this.dr + this.bS, this._do, 3, var1);
                        }
                     } else if (!this.bx) {
                        if (this.bw) {
                           var1.drawRegion(dk, 0, this.dl[this.dm] * 60, 60, 60, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                        } else if (this.dy) {
                           if (this.dp == 2) {
                              if (!this.bv) {
                                 var1.drawRegion(de, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                              } else {
                                 var1.drawRegion(di, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                              }
                           } else if (this.dp == 1) {
                              if (!this.bv) {
                                 var1.drawRegion(dc, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                              } else {
                                 var1.drawRegion(dg, 0, this.dl[this.dm] * 40, 50, 40, this._do, this.dq + this.ds, this.dr + this.dt + this.bS, 0);
                              }
                           }
                        }
                     }
                  }
               }

               if ((!TileMap.isInAirMap() || this.cy < TileMap.pxh - 48) && !this.isTeleport) {
                  if (this.holder && GameCanvas.gameTick % 2 == 0) {
                     var1.setColor(16185600);
                     if (this.eB != null) {
                        var1.drawLine(this.cx, this.cy - this.ch / 2, this.eB.cx, this.eB.cy - this.eB.ch / 2);
                     }

                     if (this.eC != null) {
                        var1.drawLine(this.cx, this.cy - this.ch / 2, this.eC.x, this.eC.y - this.eC.w / 2);
                     }
                  }

                  Small var12;
                  label564: {
                     if (this.me) {
                        if (!cU && this.idAuraEff >= 0) {
                           break label564;
                        }
                     } else if (this.idAuraEff >= 0) {
                        break label564;
                     }

                     if (cV && (this.statusMe == 1 || this.statusMe == 6) && !GameCanvas.panel.isShow && mSystem.currentTimeMillis() - this.el > 0L && !this.cD && this.S >= 16) {
                        short var9 = 7598;
                        if (this.S >= 19) {
                           var9 = 7676;
                        }

                        if (this.S >= 22) {
                           var9 = 7677;
                        }

                        if (this.S >= 25) {
                           var9 = 7678;
                        }

                        if (var9 != -1) {
                           if ((var12 = SmallImage.imgNew[var9]) == null) {
                              SmallImage.createImage(var9);
                           } else {
                              var4 = GameCanvas.gameTick / 4 % 4 * (mGraphics.getImageHeight(var12.img) / 4);
                              var1.drawRegion(var12.img, 0, var4, mGraphics.getImageWidth(var12.img), mGraphics.getImageHeight(var12.img) / 4, 0, this.cx, this.cy + 2, 33);
                           }
                        }
                     }
                  }

                  if ((!this.me || !cU) && this.idAuraEff >= 0 && (this.statusMe == 1 || this.statusMe == 6) && !GameCanvas.panel.isShow && mSystem.currentTimeMillis() - this.el > 0L && (var10 = mSystem.d(this.eV + this.idAuraEff + "_0")) != null) {
                     var10.a(GameCanvas.gameTick / 4 % var10.c, this.cx, this.cy, this.cdir == 1 ? 0 : 2, 33, var1);
                  }

                  this.h(var1);
                  if (this.idEff_Set_Item != -1) {
                     if (this.eW != null) {
                        this.eW.a(GameCanvas.gameTick / 4 % this.eW.c, this.cx, this.cy + 3, this.cdir == 1 ? 0 : 2, 33, var1);
                     } else {
                        this.eW = mSystem.d(this.eY + this.idEff_Set_Item + "_0");
                     }
                  }

                  this.e(var1);
                  if (this.c > 0) {
                     if (GameCanvas.gameTick % 2 == 0) {
                        this.a(var1, this.a, this.b, this.cdir, 25, true);
                     } else if (this.c > 5) {
                        this.a(var1, this.a, this.b, this.cdir, 7, true);
                     }
                  }

                  if (this.G() || this.skillPaint == null || this.skillPaint.a >= 70 && this.skillPaint.a <= 76 || this.skillPaint.a >= 77 && this.skillPaint.a <= 83) {
                     if (this.statusMe != 15 && (this.aZ == null || this.aZ[0] <= 0)) {
                        Rms var11 = GameScr.x[this.h(this.head)];
                        var5 = CharInfo[this.as][0][2] - var11.a[CharInfo[this.as][0][0]].c + 5;
                        boolean var14;
                        if ((!this.bc || this.me) && (this.me || TileMap.mapID != 113 || this.cy < 360)) {
                           if (this.me) {
                              var5 += 5;
                              this.a(var1, this.cx, this.cy - var5 + 3);
                           } else {
                              boolean var13 = myChar.clan != null && this.ah == myChar.clan.a;
                              var14 = this.cTypePk == 3 || this.cTypePk == 5;
                              boolean var7 = this.cTypePk == 4;
                              if (this.cName.startsWith("$")) {
                                 this.cName = this.cName.substring(1);
                                 this.isPet = true;
                              }

                              if (this.cName.startsWith("#")) {
                                 this.cName = this.cName.substring(1);
                                 this.isMiniPet = true;
                              }

                              if (myCharz().charFocus != null && myCharz().charFocus.equals(this)) {
                                 var5 += 5;
                                 this.a(var1, this.cx, this.cy - var5 + 3);
                              }

                              var5 += mFont.tahoma_7.getWidth();
                              mFont var8 = mFont.H;
                              if (!this.isPet && !this.isMiniPet) {
                                 if (var14) {
                                    var8 = mFont.B;
                                 } else if (var7) {
                                    var8 = mFont.C;
                                 } else if (var13) {
                                    var8 = mFont.D;
                                 }
                              } else {
                                 var8 = mFont.J;
                              }

                              if ((this.i || var14 || var7) && !var13) {
                                 if (mSystem.typeClient == 1) {
                                    var8.drawString(var1, this.cName, this.cx, this.cy - var5, 2, mFont.E);
                                 } else if (this.charID == -83) {
                                    var8.drawString(var1, this.cName, this.cx, this.cy - var5, 2, mFont.E);
                                 } else {
                                    var8.drawString(var1, this.cName, this.cx, this.cy - var5, 2);
                                 }

                                 var5 += mFont.tahoma_7.getWidth();
                              }

                              if (var13) {
                                 if (myCharz().charFocus != null && myCharz().charFocus.equals(this)) {
                                    var8.drawString(var1, this.cName, this.cx, this.cy - var5, 2, mFont.E);
                                 } else if (this.charFocus == null) {
                                    var8.drawString(var1, this.cName, this.cx - 10, this.cy - var5 + 3, 0, mFont.tahoma_7_grey);
                                    this.a(var1, this.cx - 16, this.cy - var5 + 10);
                                 }
                              }
                           }
                        }

                        if (this.skillPaint == null || this.D() == null || this.cb >= this.D().length) {
                           this.g(var1);
                        }

                        if (this.arr != null) {
                           this.arr.a(var1);
                        }

                        if (this.dart != null) {
                           this.dart.a(var1);
                        }

                        this.f(var1);
                        this.b(var1);
                        if (this.idEff_Set_Item != -1) {
                           if (this.eX != null) {
                              this.eX.a(GameCanvas.gameTick / 4 % this.eX.c, this.cx, this.cy + 8, this.cdir == 1 ? 0 : 2, 33, var1);
                           } else {
                              this.eX = mSystem.d(this.eY + this.idEff_Set_Item + "_1");
                           }
                        }

                        label570: {
                           if (this.me) {
                              if (!cU && this.idAuraEff >= 0) {
                                 break label570;
                              }
                           } else if (this.idAuraEff >= 0) {
                              break label570;
                           }

                           if (cV) {
                              if (this.statusMe != 1 && this.statusMe != 6) {
                                 this.el = mSystem.currentTimeMillis() + 1500L;
                                 this.en = true;
                                 this.eo = true;
                              } else if (!GameCanvas.panel.isShow && mSystem.currentTimeMillis() - this.el > 0L) {
                                 if (this.cD) {
                                    if (GameCanvas.gameTick % 2 == 0) {
                                       ++this.em;
                                    }

                                    if (this.em > 6) {
                                       this.em = 0;
                                    }

                                    var1.drawImage(GameCanvas.S[this.em], this.cx, this.cy + 9, 33);
                                 } else {
                                    if (this.S >= 14 && !GameCanvas.lowGraphic) {
                                       var14 = false;
                                       if (mSystem.currentTimeMillis() - this.el > -1000L && this.en) {
                                          var14 = true;
                                          this.en = false;
                                       }

                                       if (mSystem.currentTimeMillis() - this.el > -500L && this.eo) {
                                          var14 = true;
                                          this.eo = false;
                                       }

                                       if (var14) {
                                          GameCanvas.gI().a(-1, this.cx - -8, this.cy);
                                          GameCanvas.gI().a(1, this.cx - 8, this.cy);
                                          this.e(1);
                                       }
                                    }

                                    if (this.S == 14) {
                                       if (GameCanvas.gameTick % 2 == 0) {
                                          ++this.em;
                                       }

                                       if (this.em > 6) {
                                          this.em = 0;
                                       }

                                       var1.drawImage(GameCanvas.R[this.em], this.cx, this.cy + 9, 33);
                                    } else if (this.S == 15) {
                                       if (GameCanvas.gameTick % 2 == 0) {
                                          ++this.em;
                                       }

                                       if (this.em > 6) {
                                          this.em = 0;
                                       }

                                       var1.drawImage(GameCanvas.S[this.em], this.cx, this.cy + 9, 33);
                                    } else if (this.S >= 16) {
                                       short var16 = -1;
                                       if (this.S >= 16 && this.S < 22) {
                                          var16 = 7599;
                                       }

                                       if (var16 != -1) {
                                          if ((var12 = SmallImage.imgNew[7599]) == null) {
                                             SmallImage.createImage(7599);
                                          } else {
                                             var4 = GameCanvas.gameTick / 4 % 4 * (mGraphics.getImageHeight(var12.img) / 4);
                                             var1.drawRegion(var12.img, 0, var4, mGraphics.getImageWidth(var12.img), mGraphics.getImageHeight(var12.img) / 4, 0, this.cx, this.cy + 2, 33);
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }

                        if ((!this.me || cU) && this.idAuraEff >= 0) {
                           if (this.statusMe != 1 && this.statusMe != 6) {
                              this.el = mSystem.currentTimeMillis() + 1500L;
                              this.en = true;
                              this.eo = true;
                           } else if (!GameCanvas.panel.isShow && !GameCanvas.lowGraphic) {
                              var14 = false;
                              if (mSystem.currentTimeMillis() - this.el > -1000L && this.en) {
                                 var14 = true;
                                 this.en = false;
                              }

                              if (mSystem.currentTimeMillis() - this.el > -500L && this.eo) {
                                 var14 = true;
                                 this.eo = false;
                              }

                              if (var14) {
                                 GameCanvas.gI().a(-1, this.cx - -8, this.cy);
                                 GameCanvas.gI().a(1, this.cx - 8, this.cy);
                                 this.e(1);
                              }

                              FrameImage var15;
                              if (mSystem.currentTimeMillis() - this.el > 0L && (var15 = mSystem.d(this.eV + this.idAuraEff + "_1")) != null) {
                                 var15.a(GameCanvas.gameTick / 4 % var15.c, this.cx, this.cy + 2, this.cdir == 1 ? 0 : 2, 33, var1);
                              }
                           }
                        }

                        this.i(var1);
                        if (!this.cY && this.bA != 0 && this.bB != 0 && this.statusMe != 14) {
                           byte var17 = 0;
                           var5 = this.cx - 30;
                           var6 = this.cy - 15;
                           if (Res.g(this.cy - this.bB) > 150) {
                              if (this.cy > this.bB) {
                                 var17 = 7;
                                 var5 = this.cx;
                                 var6 = this.cy - 15 - 60;
                              } else {
                                 var17 = 5;
                                 var5 = this.cx;
                                 var6 = this.cy - 15 + 60;
                              }
                           } else if (this.cx > this.bA) {
                              var17 = 2;
                           } else if (this.cx <= this.bA) {
                              var5 = this.cx + 30;
                           }

                           if (GameCanvas.gameTick % 10 >= 5) {
                              if (Res.g(this.cx - this.bA) > 100) {
                                 var1.drawRegion(GameScr.arrow, 0, 0, 13, 16, var17, var5, var6, StaticObj.f);
                                 return;
                              }

                              var1.drawImage(Panel.imgBantay, this.bA, this.bB - 60 + -10, 0);
                           }
                        }
                     }
                  } else {
                     if (this.skillPaint != null) {
                        this.cb = this.D().length;
                        this.skillPaint = null;
                     }

                     this.ef = null;
                     this.eff = null;
                     this.effTask = null;
                     this.indexEff = -1;
                     this.indexEffTask = -1;
                  }
               }
            }
         }

      }
   }

   private void e(mGraphics var1) {
      for(int var2 = 0; var2 < this.vEff.size(); ++var2) {
         Effect var3;
         if ((var3 = (Effect)this.vEff.elementAt(var2)).a >= 201) {
            var3.a(var1);
         }
      }

   }

   private void f(mGraphics var1) {
      if (this.ef != null) {
         for(int var2 = 0; var2 < this.ef.length; ++var2) {
            if (this.ef[var2] != null) {
               if (this.ef[var2].b != null) {
                  int var3 = this.ef[var2].b.y;
                  if (this.ef[var2].b instanceof BigBoss) {
                     var3 = this.ef[var2].b.y - 60;
                  }

                  if (this.ef[var2].b instanceof BigBoss2) {
                     var3 = this.ef[var2].b.y - 50;
                  }

                  if (this.ef[var2].b instanceof BachTuoc) {
                     var3 = this.ef[var2].b.y - 40;
                  }

                  SmallImage.drawSmallImage(var1, this.ef[var2].a(), this.ef[var2].b.x, var3, 0, 33);
               } else if (this.ef[var2].c != null) {
                  SmallImage.drawSmallImage(var1, this.ef[var2].a(), this.ef[var2].c.cx, this.ef[var2].c.cy, 0, 33);
               }
            }
         }
      }

      if (this.indexEffTask >= 0 && this.effTask != null) {
         SmallImage.drawSmallImage(var1, this.effTask.a[this.indexEffTask].c, this.cx + this.effTask.a[this.indexEffTask].a, this.cy + this.effTask.a[this.indexEffTask].b, 0, 3);
      }

   }

   public void a(mGraphics var1, int var2, int var3) {
      int var4;
      if ((var4 = this.cHP * 100 / this.cHPFull / 10 - 1) < 0) {
         var4 = 0;
      }

      if (var4 > 9) {
         var4 = 9;
      }

      if (!this.me) {
         var1.drawRegion(Mob.imgHP, 0, 6 * (9 - var4), 9, 6, 0, var2, var3, 3);
      }

      if (this.cTypePk != 0 || myCharz().cFlag != 0 && this.cFlag != 0 && (this.cFlag == 8 || myCharz().cFlag == 8 || this.cFlag != myCharz().cFlag)) {
         this.ep = (int)((long)this.cHP * 100L / (long)this.cHPFull * (long)this.eq) / 100;
         if ((var4 = (int)((long)this.cHP * 100L / (long)this.cHPFull)) < 30) {
            this.er = GameScr.aG;
         } else if (var4 < 60) {
            this.er = GameScr.aH;
         } else {
            this.er = GameScr.aJ;
         }

         int var5 = mGraphics.getImageWidth(GameScr.aG);
         int var6 = mGraphics.getImageHeight(GameScr.aG);
         var4 = var5 * var4 / 100;
         var1.drawImage(GameScr.aI, var2 - (var5 >> 1), var3 - 1, 20);
         if (this.ep >= 5 || GameCanvas.gameTick % 6 < 3) {
            var1.drawRegion(this.er, 0, 0, var4, var6, 0, var2 - (var5 >> 1), var3 - 1, 20);
         }
      }

   }

   public void c(mGraphics var1) {
      if (!this.ck && this.head != 377 && this.leg != 471 && !this.isTeleport && !this.bq) {
         byte var2 = TileMap.size;
         if ((TileMap.mapID < 114 || TileMap.mapID > 120) && TileMap.mapID != 127 && TileMap.mapID != 128 && !TileMap.tileTypeAt(this.xSd + var2 / 2, this.ySd + 1, 4)) {
            if (TileMap.tileTypeAt((this.xSd - var2 / 2) / var2, (this.ySd + 1) / var2) == 0) {
               var1.setClip(this.xSd / var2 * var2, (this.ySd - 30) / var2 * var2, 100, 100);
            } else if (TileMap.tileTypeAt((this.xSd + var2 / 2) / var2, (this.ySd + 1) / var2) == 0) {
               var1.setClip(this.xSd / var2 * var2, (this.ySd - 30) / var2 * var2, var2, 100);
            } else if (TileMap.tileTypeAt(this.xSd - var2 / 2, this.ySd + 1, 8)) {
               var1.setClip(this.xSd / 24 * var2, (this.ySd - 30) / var2 * var2, var2, 100);
            }
         }

         var1.drawImage(TileMap.x, this.xSd, this.ySd, 3);
         var1.setClip(GameScr.cmx, GameScr.cmy - GameCanvas.ac, GameScr.d, GameScr.e + 2 * GameCanvas.ac);
      }

   }

   public void H() {
      int var1 = 0;
      this.xSd = this.cx;
      if (TileMap.tileTypeAt(this.cx, this.cy, 2)) {
         this.ySd = this.cy;
      } else {
         this.ySd = this.cy;

         while(var1 < 30) {
            ++var1;
            this.ySd += 24;
            if (TileMap.tileTypeAt(this.xSd, this.ySd, 2)) {
               if (this.ySd % 24 != 0) {
                  this.ySd -= this.ySd % 24;
                  return;
               }
               break;
            }
         }
      }

   }

   private void g(mGraphics var1) {
      if (!GraphicsReducer.isOn()) {
         try {
            if (this.cZ) {
               this.a(var1, this.da, this.db, this.cdir, this.as, false);
            } else if (this.bc) {
               if (this.me) {
                  if (GameCanvas.gameTick % 50 != 48 && GameCanvas.gameTick % 50 != 90) {
                     SmallImage.drawSmallImage(var1, 1195, this.cx, this.cy - 18, 0, 3);
                  } else {
                     SmallImage.drawSmallImage(var1, 1196, this.cx, this.cy - 18, 0, 3);
                  }

                  return;
               }
            } else {
               this.a(var1, this.cx, this.cy + this.bS, this.cdir, this.as, true);
            }
         } catch (Exception var3) {
         }

      }
   }

   public void a(mGraphics var1, short[] var2, int var3, int var4, int var5, boolean var6) {
      byte var7 = 0;
      byte var8 = 0;
      if (this.statusMe == 6) {
         var7 = 8;
         var8 = 17;
      }

      if (this.statusMe == 1) {
         if (this.cp1 % 15 < 5) {
            var7 = 8;
            var8 = 17;
         } else {
            var7 = 8;
            var8 = 18;
         }
      }

      if (this.statusMe == 2) {
         if (this.as <= 3) {
            var7 = 7;
            var8 = 17;
         } else {
            var7 = 7;
            var8 = 18;
         }
      }

      if (this.statusMe == 3 || this.statusMe == 9) {
         var7 = 5;
         var8 = 20;
      }

      if (this.statusMe == 4) {
         if (this.as == 8) {
            var7 = 5;
            var8 = 16;
         } else {
            var7 = 5;
            var8 = 20;
         }
      }

      if (this.statusMe == 10) {
         if (this.as == 8) {
            var7 = 0;
            var8 = 23;
         } else {
            var7 = 5;
            var8 = 22;
         }
      }

      if (this.eh > 0) {
         var7 = 5;
         var8 = 18;
      }

      if (this.skillPaint != null && this.D() != null && this.cb < this.D().length) {
         var7 = -1;
         var8 = 17;
      }

      ++this.eu;
      if (this.eu > 10000) {
         this.eu = 0;
      }

      byte var9 = (byte)(this.eu / 4 % var2.length);
      if (!var6) {
         if (var2.length == 2) {
            var9 = 1;
         }

         if (var2.length == 3) {
            if (var2[2] >= 0) {
               var9 = 2;
               if (GameCanvas.gameTick % 10 > 5) {
                  var9 = 1;
               }
            } else {
               var9 = 1;
            }
         }
      } else if (var2.length > 1 && (var9 == 0 || var9 == 1) && this.statusMe != 1 && this.statusMe != 6) {
         this.eu = 0;
         var9 = 0;
         if (GameCanvas.gameTick % 10 > 5) {
            var9 = 1;
         }
      }

      SmallImage.drawSmallImage(var1, var2[var9], var3 + (var5 == 1 ? -var7 : var7), var4 - var8, var5 == 1 ? 0 : 2, StaticObj.f);
   }

   public final boolean a(int var1) {
      Rms var2 = GameScr.x[this.head];
      Rms var3 = GameScr.x[this.leg];
      Rms var4 = GameScr.x[this.body];

      for(int var5 = 0; var5 < CharInfo.length; ++var5) {
         if (var1 == var2.a[CharInfo[var5][0][0]].a) {
            return true;
         }

         if (var1 == var3.a[CharInfo[var5][1][0]].a) {
            return true;
         }

         if (var1 == var4.a[CharInfo[var5][2][0]].a) {
            return true;
         }
      }

      return false;
   }

   public void a(mGraphics var1, int var2, int var3, int var4) {
      Rms var5 = GameScr.x[this.head];
      SmallImage.drawSmallImage(var1, var5.a[CharInfo[0][0][0]].a, var2, var3, 0, 10);
   }

   public void b(mGraphics var1, int var2, int var3, int var4) {
      Rms var5 = GameScr.x[this.head];
      SmallImage.drawSmallImage(var1, var5.a[CharInfo[0][0][0]].a, var2 + CharInfo[0][0][1] + var5.a[CharInfo[0][0][0]].b - 3, var3 + 3, var4, 36);
   }

   public void a(mGraphics var1, int var2, int var3, int var4, int var5, boolean var6) {
      this.ev = GameScr.x[this.head];
      this.ew = GameScr.x[this.leg];
      this.ex = GameScr.x[this.body];
      if (this.bag >= 0 && this.statusMe != 14) {
         if (!ClanImage.idImages.containsKey(String.valueOf(this.bag))) {
            ClanImage.idImages.put(String.valueOf(this.bag), new ClanImage());
            Service.gI().f((byte)this.bag);
         } else {
            ClanImage var7;
            if ((var7 = (ClanImage)ClanImage.idImages.get(String.valueOf(this.bag))).idImage != null && var6) {
               this.a(var1, var7.idImage, var2, var3, var4, true);
            }
         }
      }

      byte var18 = 2;
      byte var17 = 24;
      int var8 = StaticObj.TOP_RIGHT;
      byte var9 = -1;
      if (var4 == 1) {
         var18 = 0;
         var17 = 0;
         var8 = 0;
         var9 = 1;
      }

      Rms var15;
      int var10003;
      int var11;
      if (this.statusMe == 14) {
         if (GameCanvas.gameTick % 4 > 0) {
            var1.drawImage(ItemMap.imageFlare, var2, var3 - this.ch - 11, 3);
         }

         var10003 = 0;
         if (this.head == 89 || this.head == 457 || this.head == 460 || this.head == 461 || this.head == 462 || this.head == 463 || this.head == 464 || this.head == 465 || this.head == 466) {
            var10003 = 15;
         }

         SmallImage.drawSmallImage(var1, 834, var2, var3 - CharInfo[var5][2][2] + this.ex.a[CharInfo[var5][2][0]].c - 2 + var10003, var18, StaticObj.a);
         SmallImage.drawSmallImage(var1, 79, var2, var3 - this.ch - 8, 0, 33);
         SmallImage.drawSmallImage(var1, this.ev.a[CharInfo[var5][0][0]].a, var2 + (CharInfo[var5][0][1] + this.ev.a[CharInfo[var5][0][0]].b) * var9, var3 - CharInfo[var5][0][2] + this.ev.a[CharInfo[var5][0][0]].c, var18, var17);
         this.b(var1, var5, var3 - CharInfo[var5][2][2] + this.ex.a[CharInfo[var5][2][0]].c);
         if (g(this.head)) {
            var15 = GameScr.x[this.h(this.head)];
            SmallImage.drawSmallImage(var1, var15.a[CharInfo[var5][0][0]].a, var2 + (CharInfo[var5][0][1] + var15.a[CharInfo[var5][0][0]].b) * var9, var3 - CharInfo[var5][0][2] + var15.a[CharInfo[var5][0][0]].c, var18, var17);
         } else {
            SmallImage.drawSmallImage(var1, this.ev.a[CharInfo[var5][0][0]].a, var2 + (CharInfo[var5][0][1] + this.ev.a[CharInfo[var5][0][0]].b) * var9, var3 - CharInfo[var5][0][2] + this.ev.a[CharInfo[var5][0][0]].c, var18, var17);
         }

         int var12 = var3 - CharInfo[var5][2][2] + this.ex.a[CharInfo[var5][2][0]].c;
         var11 = var5;
         mGraphics var10 = var1;
         Char var16 = this;

         try {
            if (var16.idHat != -1) {
               if (i(var11)) {
                  if (var16.fc != null) {
                     var16.fc.a(GameCanvas.gameTick / 4 % var16.fc.c, var16.cx + fg[var11][0] * (var16.cdir == 1 ? 1 : -1), var12 + fg[var11][1], var16.cdir == 1 ? 0 : 2, 33, var10);
                  } else {
                     var16.fc = mSystem.d(var16.fe + var16.ff + var16.idHat);
                  }
               } else if (var16.fa != null) {
                  var16.fa.a(GameCanvas.gameTick / 4 % var16.fa.c, var16.cx + fg[var11][0] * (var16.cdir == 1 ? 1 : -1), var12 + fg[var11][1], var16.cdir == 1 ? 0 : 2, 33, var10);
               } else {
                  var16.fa = mSystem.d(var16.fe + var16.idHat);
               }
            }
         } catch (Exception e) {
         }

         this.a(var1, var2 + (CharInfo[var5][0][1] + this.ev.a[CharInfo[var5][0][0]].b) * var9, var3 - CharInfo[var5][0][2] + this.ev.a[CharInfo[var5][0][0]].c, var18, var17);
      } else {
         this.b(var1, var5, var3 - CharInfo[var5][2][2] + this.ex.a[CharInfo[var5][2][0]].c);
         if (g(this.head)) {
            var15 = GameScr.x[this.h(this.head)];
            SmallImage.drawSmallImage(var1, var15.a[CharInfo[var5][0][0]].a, var2 + (CharInfo[var5][0][1] + var15.a[CharInfo[var5][0][0]].b) * var9, var3 - CharInfo[var5][0][2] + var15.a[CharInfo[var5][0][0]].c, var18, var17);
         } else {
            SmallImage.drawSmallImage(var1, this.ev.a[CharInfo[var5][0][0]].a, var2 + (CharInfo[var5][0][1] + this.ev.a[CharInfo[var5][0][0]].b) * var9, var3 - CharInfo[var5][0][2] + this.ev.a[CharInfo[var5][0][0]].c, var18, var17);
         }

         SmallImage.drawSmallImage(var1, this.ew.a[CharInfo[var5][1][0]].a, var2 + (CharInfo[var5][1][1] + this.ew.a[CharInfo[var5][1][0]].b) * var9, var3 - CharInfo[var5][1][2] + this.ew.a[CharInfo[var5][1][0]].c, var18, var17);
         SmallImage.drawSmallImage(var1, this.ex.a[CharInfo[var5][2][0]].a, var2 + (CharInfo[var5][2][1] + this.ex.a[CharInfo[var5][2][0]].b) * var9, var3 - CharInfo[var5][2][2] + this.ex.a[CharInfo[var5][2][0]].c, var18, var17);
         this.a(var1, var2 + (CharInfo[var5][0][1] + this.ev.a[CharInfo[var5][0][0]].b) * var9, var3 - CharInfo[var5][0][2] + this.ev.a[CharInfo[var5][0][0]].c, var18, var17);
      }

      this.ch = this.isMonkey != 1 && !this.isFusion ? CharInfo[0][0][2] + this.ev.a[CharInfo[0][0][0]].c + 10 : 60;
      var4 = Res.g(this.ev.a[CharInfo[var5][0][0]].c) >= 22 ? (this.ev.a[CharInfo[var5][0][0]].c < 0 ? this.ev.a[CharInfo[var5][0][0]].c + 5 : this.ev.a[CharInfo[var5][0][0]].c - 5) : this.ev.a[CharInfo[var5][0][0]].c;
      this.ey = var3 - CharInfo[var5][0][2] + var4;
      if (this.statusMe == 1 && this.charID > 0 && !this.isMask && !this.z() && !this.isWaitMonkey && this.skillPaint == null && var5 != 23 && this.bag < 0 && ((GameCanvas.gameTick + this.charID) % 30 == 0 || this.isFreez)) {
         var1.drawImage(this.cgender == 1 ? l : k, var2 + var9 * -2, var3 - 32 + (this.cgender == 1 ? 10 : 11) - var5, var8);
      }

      if (this.dF != null) {
         this.dF.a(var1);
      }

      if (this.dG != null) {
         this.dG.a(var1);
      }

      boolean var10004;
      if (this.cdir == 1) {
         if (this.cFlag != 0 && this.cFlag != -1) {
            var11 = this.cx - 10;
            var10003 = this.cy - this.ch;
            var10004 = this.me;
            SmallImage.drawSmallImage(var1, this.flagImage, var11, var10003 - 30 + (GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0), 2, 0);
            return;
         }
      } else if (this.cFlag != 0 && this.cFlag != -1) {
         var10003 = this.cy - this.ch;
         var10004 = this.me;
         SmallImage.drawSmallImage(var1, this.flagImage, this.cx, var10003 - 30 + (GameCanvas.gameTick % 20 > 10 ? GameCanvas.gameTick % 4 / 2 : 0), 0, 0);
      }

   }

   public void d(mGraphics var1) {
      this.dM = 0;
      SkillInfoPaint[] var2 = this.D();
      this.as = var2[this.cb].a;
      this.g(var1);
      if (this.cdir == 1) {
         if (this.eff0 != null) {
            if (this.dW == 0) {
               this.dW = var2[this.cb].c;
            }

            if (this.dZ == 0) {
               this.dZ = var2[this.cb].d;
            }

            SmallImage.drawSmallImage(var1, this.eff0.a[this.dT].c, this.cx + this.dW + this.eff0.a[this.dT].a, this.cy + this.dZ + this.eff0.a[this.dT].b, 0, 3);
            ++this.dT;
            if (this.dT >= this.eff0.a.length) {
               this.eff0 = null;
               this.dT = this.dW = this.dZ = 0;
            }
         }

         if (this.eff1 != null) {
            if (this.dX == 0) {
               this.dX = var2[this.cb].f;
            }

            if (this.ea == 0) {
               this.ea = var2[this.cb].g;
            }

            SmallImage.drawSmallImage(var1, this.eff1.a[this.dU].c, this.cx + this.dX + this.eff1.a[this.dU].a, this.cy + this.ea + this.eff1.a[this.dU].b, 0, 3);
            ++this.dU;
            if (this.dU >= this.eff1.a.length) {
               this.eff1 = null;
               this.dU = this.dX = this.ea = 0;
            }
         }

         if (this.eff2 != null) {
            if (this.dY == 0) {
               this.dY = var2[this.cb].i;
            }

            if (this.eb == 0) {
               this.eb = var2[this.cb].j;
            }

            SmallImage.drawSmallImage(var1, this.eff2.a[this.dV].c, this.cx + this.dY + this.eff2.a[this.dV].a, this.cy + this.eb + this.eff2.a[this.dV].b, 0, 3);
            ++this.dV;
            if (this.dV >= this.eff2.a.length) {
               this.eff2 = null;
               this.dV = this.dY = this.eb = 0;
            }
         }
      } else {
         if (this.eff0 != null) {
            if (this.dW == 0) {
               this.dW = var2[this.cb].c;
            }

            if (this.dZ == 0) {
               this.dZ = var2[this.cb].d;
            }

            SmallImage.drawSmallImage(var1, this.eff0.a[this.dT].c, this.cx - this.dW - this.eff0.a[this.dT].a, this.cy + this.dZ + this.eff0.a[this.dT].b, 2, 3);
            ++this.dT;
            if (this.dT >= this.eff0.a.length) {
               this.eff0 = null;
               this.dT = 0;
               this.dW = 0;
               this.dZ = 0;
            }
         }

         if (this.eff1 != null) {
            if (this.dX == 0) {
               this.dX = var2[this.cb].f;
            }

            if (this.ea == 0) {
               this.ea = var2[this.cb].g;
            }

            SmallImage.drawSmallImage(var1, this.eff1.a[this.dU].c, this.cx - this.dX - this.eff1.a[this.dU].a, this.cy + this.ea + this.eff1.a[this.dU].b, 2, 3);
            ++this.dU;
            if (this.dU >= this.eff1.a.length) {
               this.eff1 = null;
               this.dU = 0;
               this.dX = 0;
               this.ea = 0;
            }
         }

         if (this.eff2 != null) {
            if (this.dY == 0) {
               this.dY = var2[this.cb].i;
            }

            if (this.eb == 0) {
               this.eb = var2[this.cb].j;
            }

            SmallImage.drawSmallImage(var1, this.eff2.a[this.dV].c, this.cx - this.dY - this.eff2.a[this.dV].a, this.cy + this.eb + this.eff2.a[this.dV].b, 2, 3);
            ++this.dV;
            if (this.dV >= this.eff2.a.length) {
               this.eff2 = null;
               this.dV = 0;
               this.dY = 0;
               this.eb = 0;
            }
         }
      }

      ++this.cb;
   }

   public void b(int var1, int var2, int var3) {
      if (var3 != 1 && Res.g(var1 - this.cx) <= 100 && Res.g(var2 - this.cy) <= 300) {
         byte var7 = 0;
         byte var4 = 0;
         int var5 = var1 - this.cx;
         int var6 = var2 - this.cy;
         if (var5 == 0 && var6 == 0) {
            var4 = 1;
            this.cp3 = 0;
         } else if (var6 == 0) {
            var4 = 2;
            if (var5 > 0) {
               var7 = 1;
            }

            if (var5 < 0) {
               var7 = -1;
            }
         } else if (var6 != 0) {
            if (var6 < 0) {
               var4 = 3;
            }

            if (var6 > 0) {
               var4 = 4;
            }

            if (var5 < 0) {
               var7 = -1;
            }

            if (var5 > 0) {
               var7 = 1;
            }
         }

         this.bF.addElement(new MovePoint(var1, var2, var4, var7));
         if (this.statusMe != 6) {
            this.ez = this.statusMe;
         }

         this.statusMe = 6;
         this.cp3 = 0;
      } else {
         this.a((int)this.cx, (int)this.cy, (int)10);
         this.cx = var1;
         this.cy = var2;
         this.bF.removeAllElements();
         this.statusMe = 6;
         this.cp3 = 0;
         this.currentMovePoint = null;
         this.as = 25;
      }

   }

   private void av() {
      if (myCharz().skillPaint == null && myCharz().arr == null && myCharz().dart == null) {
         if (this.eA > 0) {
            --this.eA;
         } else {
            if (cn && this.charFocus != null && (this.charFocus.statusMe == 15 || this.charFocus.bc)) {
               this.charFocus = null;
            }

            if (GameCanvas.gameTick % 2 != 0 && !this.c(this.charFocus)) {
               byte var1 = 0;
               if (this.nClass != null && (this.nClass.a == 0 || this.nClass.a == 1 || this.nClass.a == 3 || this.nClass.a == 5)) {
                  var1 = 40;
               }

               int[] var2 = new int[]{-1, -1, -1, -1};
               int var3 = GameScr.cmx - 10;
               int var4 = GameScr.cmx + GameCanvas.w + 10;
               int var5 = GameScr.cmy;
               int var6 = GameScr.cmy + GameCanvas.h - GameScr.h + 10;
               if (cn) {
                  if (this.mobFocus != null && this.mobFocus.status != 1 && this.mobFocus.status != 0 && var3 <= this.mobFocus.x && this.mobFocus.x <= var4 && var5 <= this.mobFocus.y && this.mobFocus.y <= var6 || this.npcFocus != null && var3 <= this.npcFocus.cx && this.npcFocus.cx <= var4 && var5 <= this.npcFocus.cy && this.npcFocus.cy <= var6 || this.charFocus != null && var3 <= this.charFocus.cx && this.charFocus.cx <= var4 && var5 <= this.charFocus.cy && this.charFocus.cy <= var6 || this.itemFocus != null && var3 <= this.itemFocus.x && this.itemFocus.x <= var4 && var5 <= this.itemFocus.y && this.itemFocus.y <= var6) {
                     return;
                  }

                  cn = false;
               }

               var3 = myCharz().cx - 80;
               var4 = myCharz().cx + 80;
               var5 = myCharz().cy - 30;
               var6 = myCharz().cy + 30;
               if (this.npcFocus != null && this.npcFocus.template.npcTemplateId == 6) {
                  var3 = myCharz().cx - 20;
                  var4 = myCharz().cx + 20;
                  var5 = myCharz().cy - 10;
                  var6 = myCharz().cy + 10;
               }

               int var7;
               Npc var8;
               int var9;
               int var10;
               int var11;
               if (this.npcFocus == null) {
                  for(var7 = 0; var7 < GameScr.vNpc.size(); ++var7) {
                     if ((var8 = (Npc)GameScr.vNpc.elementAt(var7)).statusMe != 15) {
                        var9 = Math.abs(myCharz().cx - var8.cx);
                        var10 = Math.abs(myCharz().cy - var8.cy);
                        var11 = var9 > var10 ? var9 : var10;
                        var3 = myCharz().cx - 80;
                        var4 = myCharz().cx + 80;
                        var5 = myCharz().cy - 30;
                        var6 = myCharz().cy + 30;
                        if (var8.template.npcTemplateId == 6) {
                           var3 = myCharz().cx - 20;
                           var4 = myCharz().cx + 20;
                           var5 = myCharz().cy - 10;
                           var6 = myCharz().cy + 10;
                        }

                        if (var3 <= var8.cx && var8.cx <= var4 && var5 <= var8.cy && var8.cy <= var6 && (this.npcFocus == null || var11 < var2[1])) {
                           this.npcFocus = var8;
                           var2[1] = var11;
                        }
                     }
                  }
               } else {
                  if (var3 <= this.npcFocus.cx && this.npcFocus.cx <= var4 && var5 <= this.npcFocus.cy && this.npcFocus.cy <= var6) {
                     this.d(1);
                     return;
                  }

                  this.deFocusNPC();

                  for(var7 = 0; var7 < GameScr.vNpc.size(); ++var7) {
                     if ((var8 = (Npc)GameScr.vNpc.elementAt(var7)).statusMe != 15) {
                        var9 = Math.abs(myCharz().cx - var8.cx);
                        var10 = Math.abs(myCharz().cy - var8.cy);
                        var11 = var9 > var10 ? var9 : var10;
                        var3 = myCharz().cx - 80;
                        var4 = myCharz().cx + 80;
                        var5 = myCharz().cy - 30;
                        var6 = myCharz().cy + 30;
                        if (var8.template.npcTemplateId == 6) {
                           var3 = myCharz().cx - 20;
                           var4 = myCharz().cx + 20;
                           var5 = myCharz().cy - 10;
                           var6 = myCharz().cy + 10;
                        }

                        if (var3 <= var8.cx && var8.cx <= var4 && var5 <= var8.cy && var8.cy <= var6 && (this.npcFocus == null || var11 < var2[1])) {
                           this.npcFocus = var8;
                           var2[1] = var11;
                        }
                     }
                  }
               }

               ItemMap var12;
               if (this.itemFocus == null) {
                  for(var7 = 0; var7 < GameScr.vItemMap.size(); ++var7) {
                     var12 = (ItemMap)GameScr.vItemMap.elementAt(var7);
                     var9 = Math.abs(myCharz().cx - var12.x);
                     var10 = Math.abs(myCharz().cy - var12.y);
                     var11 = var9 > var10 ? var9 : var10;
                     if (var9 <= 48 && var10 <= 48 && (this.itemFocus == null || var11 < var2[3])) {
                        if (GameScr.gI().auto != 0) {
                           GameScr.gI();
                           if (GameScr.h() && var12.template.type != 9) {
                              continue;
                           }
                        }

                        this.itemFocus = var12;
                        var2[3] = var11;
                     }
                  }
               } else {
                  if (var3 <= this.itemFocus.x && this.itemFocus.x <= var4 && var5 <= this.itemFocus.y && this.itemFocus.y <= var6) {
                     this.d(3);
                     return;
                  }

                  this.itemFocus = null;

                  for(var7 = 0; var7 < GameScr.vItemMap.size(); ++var7) {
                     var12 = (ItemMap)GameScr.vItemMap.elementAt(var7);
                     var9 = Math.abs(myCharz().cx - var12.x);
                     var10 = Math.abs(myCharz().cy - var12.y);
                     var11 = var9 > var10 ? var9 : var10;
                     if (var3 <= var12.x && var12.x <= var4 && var5 <= var12.y && var12.y <= var6 && (this.itemFocus == null || var11 < var2[3])) {
                        if (GameScr.gI().auto != 0) {
                           GameScr.gI();
                           if (GameScr.h() && var12.template.type != 9) {
                              continue;
                           }
                        }

                        this.itemFocus = var12;
                        var2[3] = var11;
                     }
                  }
               }

               var3 = myCharz().cx - myCharz().aa() - 10;
               var4 = myCharz().cx + myCharz().aa() + 10;
               var5 = myCharz().cy - myCharz().ab() - var1 - 20;
               if ((var6 = myCharz().cy + myCharz().ab() + 20) > myCharz().cy + 30) {
                  var6 = myCharz().cy + 30;
               }

               Mob var13;
               if (this.mobFocus == null) {
                  for(var7 = 0; var7 < GameScr.vMob.size(); ++var7) {
                     var13 = (Mob)GameScr.vMob.elementAt(var7);
                     var9 = Math.abs(myCharz().cx - var13.x);
                     var10 = Math.abs(myCharz().cy - var13.y);
                     var11 = var9 > var10 ? var9 : var10;
                     if (var3 <= var13.x && var13.x <= var4 && var5 <= var13.y && var13.y <= var6 && (this.mobFocus == null || var11 < var2[0])) {
                        this.mobFocus = var13;
                        var2[0] = var11;
                     }
                  }
               } else {
                  if (this.mobFocus.status != 1 && this.mobFocus.status != 0 && var3 <= this.mobFocus.x && this.mobFocus.x <= var4 && var5 <= this.mobFocus.y && this.mobFocus.y <= var6) {
                     this.d(0);
                     return;
                  }

                  this.mobFocus = null;

                  for(var7 = 0; var7 < GameScr.vMob.size(); ++var7) {
                     var13 = (Mob)GameScr.vMob.elementAt(var7);
                     var9 = Math.abs(myCharz().cx - var13.x);
                     var10 = Math.abs(myCharz().cy - var13.y);
                     var11 = var9 > var10 ? var9 : var10;
                     if (var3 <= var13.x && var13.x <= var4 && var5 <= var13.y && var13.y <= var6 && (this.mobFocus == null || var11 < var2[0])) {
                        this.mobFocus = var13;
                        var2[0] = var11;
                     }
                  }
               }

               Char var14;
               if (this.charFocus == null) {
                  for(var7 = 0; var7 < GameScr.vCharInMap.size(); ++var7) {
                     if ((var14 = (Char)GameScr.vCharInMap.elementAt(var7)).statusMe != 15 && !var14.bc && this.co == 0 && this.cp == 0) {
                        var9 = Math.abs(myCharz().cx - var14.cx);
                        var10 = Math.abs(myCharz().cy - var14.cy);
                        var11 = var9 > var10 ? var9 : var10;
                        if (var3 <= var14.cx && var14.cx <= var4 && var5 <= var14.cy && var14.cy <= var6 && (this.charFocus == null || var11 < var2[2])) {
                           this.charFocus = var14;
                           var2[2] = var11;
                        }
                     }
                  }
               } else {
                  if (var3 <= this.charFocus.cx && this.charFocus.cx <= var4 && var5 <= this.charFocus.cy && this.charFocus.cy <= var6 && this.charFocus.statusMe != 15 && !this.charFocus.bc) {
                     this.d(2);
                     return;
                  }

                  this.charFocus = null;

                  for(var7 = 0; var7 < GameScr.vCharInMap.size(); ++var7) {
                     if ((var14 = (Char)GameScr.vCharInMap.elementAt(var7)).statusMe != 15 && !var14.bc && this.co == 0 && this.cp == 0) {
                        var9 = Math.abs(myCharz().cx - var14.cx);
                        var10 = Math.abs(myCharz().cy - var14.cy);
                        var11 = var9 > var10 ? var9 : var10;
                        if (var3 <= var14.cx && var14.cx <= var4 && var5 <= var14.cy && var14.cy <= var6 && (this.charFocus == null || var11 < var2[2])) {
                           this.charFocus = var14;
                           var2[2] = var11;
                        }
                     }
                  }
               }

               var7 = -1;

               for(int var15 = 0; var15 < var2.length; ++var15) {
                  if (var7 == -1) {
                     if (var2[var15] != -1) {
                        var7 = var15;
                     }
                  } else if (var2[var15] < var2[var7] && var2[var15] != -1) {
                     var7 = var15;
                  }
               }

               this.d(var7);
               if (this.me && this.I()) {
                  if (this.mobFocus != null && !this.mobFocus.isMobMe) {
                     this.mobFocus = null;
                  }

                  this.npcFocus = null;
                  this.itemFocus = null;
               }
            }
         }
      } else {
         this.eA = 200;
      }

   }

   private void d(int var1) {
      if (var1 == 0) {
         this.deFocusNPC();
         this.charFocus = null;
         this.itemFocus = null;
      } else if (var1 == 1) {
         this.mobFocus = null;
         this.charFocus = null;
         this.itemFocus = null;
      } else if (var1 == 2) {
         this.mobFocus = null;
         this.deFocusNPC();
         this.itemFocus = null;
      } else if (var1 == 3) {
         this.mobFocus = null;
         this.deFocusNPC();
         this.charFocus = null;
      }

   }

   public static boolean a(Char var0) {
      int var1 = GameScr.cmx;
      int var2 = GameScr.cmx + GameCanvas.w;
      int var3 = GameScr.cmy + 10;
      int var4 = GameScr.cmy + GameScr.e;
      return var0.statusMe != 15 && !var0.bc && var1 <= var0.cx && var0.cx <= var2 && var3 <= var0.cy && var0.cy <= var4;
   }

   public final boolean I() {
      return this.cTypePk == 4 || this.cTypePk == 3;
   }

   public void b(Char var1) {
      if (this.cx < var1.cx) {
         this.cdir = 1;
      } else {
         this.cdir = -1;
      }

      this.eB = var1;
      this.holder = true;
   }

   public void a(Mob var1) {
      if (this.cx < var1.x) {
         this.cdir = 1;
      } else {
         this.cdir = -1;
      }

      this.eC = var1;
      this.holder = true;
   }

   public void findNextFocusByKey() {
      if (myCharz().skillPaint == null && myCharz().arr == null && myCharz().dart == null && myCharz().D() == null || this.focus.size() != 0) {
         this.focus.removeAllElements();
         int var1 = 0;
         int var2 = GameScr.cmx + 10;
         int var3 = GameScr.cmx + GameCanvas.w - 10;
         int var4 = GameScr.cmy + 10;
         int var5 = GameScr.cmy + GameScr.e;

         int var6;
         for(var6 = 0; var6 < GameScr.vCharInMap.size(); ++var6) {
            Char var7;
            if ((var7 = (Char)GameScr.vCharInMap.elementAt(var6)).statusMe != 15 && !var7.bc && var2 <= var7.cx && var7.cx <= var3 && var4 <= var7.cy && var7.cy <= var5 && var7.charID != -114 && (TileMap.mapID != 129 || TileMap.mapID == 129 && myCharz().cy > 264)) {
               this.focus.addElement(var7);
               if (this.charFocus != null && var7.equals(this.charFocus)) {
                  var1 = this.focus.size();
               }
            }
         }

         Mob var9;
         if (this.me && this.I()) {
            Res.outz("co the tan cong nguoi");

            for(var6 = 0; var6 < GameScr.vMob.size(); ++var6) {
               var9 = (Mob)GameScr.vMob.elementAt(var6);
               GameScr.gI();
               if (!GameScr.isMeCanAttackMob(var9)) {
                  Res.outz("khong the tan cong quai");
                  this.mobFocus = null;
               } else {
                  Res.outz("co the tan ong quai");
                  this.focus.addElement(var9);
                  if (this.mobFocus != null) {
                     var1 = this.focus.size();
                  }
               }
            }

            this.npcFocus = null;
            this.itemFocus = null;
            if (this.focus.size() > 0) {
               if (var1 >= this.focus.size()) {
                  var1 = 0;
               }

               this.focusManualTo(this.focus.elementAt(var1));
            } else {
               this.mobFocus = null;
               this.deFocusNPC();
               this.charFocus = null;
               this.itemFocus = null;
               cn = false;
            }
         } else {
            for(var6 = 0; var6 < GameScr.vItemMap.size(); ++var6) {
               ItemMap var8 = (ItemMap)GameScr.vItemMap.elementAt(var6);
               if (var2 <= var8.x && var8.x <= var3 && var4 <= var8.y && var8.y <= var5) {
                  this.focus.addElement(var8);
                  if (this.itemFocus != null && var8.equals(this.itemFocus)) {
                     var1 = this.focus.size();
                  }
               }
            }

            for(var6 = 0; var6 < GameScr.vMob.size(); ++var6) {
               if ((var9 = (Mob)GameScr.vMob.elementAt(var6)).status != 1 && var9.status != 0 && var2 <= var9.x && var9.x <= var3 && var4 <= var9.y && var9.y <= var5) {
                  this.focus.addElement(var9);
                  if (this.mobFocus != null && var9.equals(this.mobFocus)) {
                     var1 = this.focus.size();
                  }
               }
            }

            for(var6 = 0; var6 < GameScr.vNpc.size(); ++var6) {
               Npc var10;
               if ((var10 = (Npc)GameScr.vNpc.elementAt(var6)).statusMe != 15 && var2 <= var10.cx && var10.cx <= var3 && var4 <= var10.cy && var10.cy <= var5) {
                  this.focus.addElement(var10);
                  if (this.npcFocus != null && var10.equals(this.npcFocus)) {
                     var1 = this.focus.size();
                  }
               }
            }

            if (this.focus.size() > 0) {
               if (var1 >= this.focus.size()) {
                  var1 = 0;
               }

               this.focusManualTo(this.focus.elementAt(var1));
            } else {
               this.mobFocus = null;
               this.deFocusNPC();
               this.charFocus = null;
               this.itemFocus = null;
               cn = false;
            }
         }
      }

   }

   private void deFocusNPC() {
      if (this.me && this.npcFocus != null) {
         if (!GameCanvas.menu.showMenu) {
            chatPopup = null;
         }

         this.npcFocus = null;
      }

   }

   private void ax() {
      if (!GameCanvas.lowGraphic) {
         if (TileMap.tileTypeAt(this.cx, this.cy + 1, 1024)) {
            TileMap.b(this.cx, this.cy + 1, 512);
            TileMap.b(this.cx, this.cy - 2, 512);
         }

         if (TileMap.tileTypeAt(this.cx - TileMap.size, this.cy + 1, 512)) {
            TileMap.c(this.cx - TileMap.size, this.cy + 1, 512);
            TileMap.c(this.cx - TileMap.size, this.cy - 2, 512);
         }

         if (TileMap.tileTypeAt(this.cx + TileMap.size, this.cy + 1, 512)) {
            TileMap.c(this.cx + TileMap.size, this.cy + 1, 512);
            TileMap.c(this.cx + TileMap.size, this.cy - 2, 512);
         }
      }

   }

   public void doInjure(int var1, int var2, boolean var3, boolean var4) {
      this.ae = var3;
      this.ad = var4;
      this.cHP -= var1;
      this.cMP -= var2;
      GameScr.gI().bD = true;
      GameScr.gI().bC = 0;
      GameScr.gI().bA = true;
      GameScr.gI().bz = 0;
      if (this.cHP < 0) {
         this.cHP = 0;
      }

      if (this.cMP < 0) {
         this.cMP = 0;
      }

      if (var4 || !var4 && this.cTypePk != 4) {
         String var10000;
         int var10001;
         int var10002;
         byte var10003;
         byte var10004;
         int var10005;
         if (var1 <= 0) {
            if (this.me) {
               var10000 = mResources.miss;
               var10001 = this.cx;
               var10002 = this.cy - this.ch;
               var10003 = 0;
               var10004 = -2;
               var10005 = 7;
            } else {
               var10000 = mResources.miss;
               var10001 = this.cx;
               var10002 = this.cy - this.ch;
               var10003 = 0;
               var10004 = -2;
               var10005 = 4;
            }
         } else {
            var10000 = "-" + var1;
            var10001 = this.cx;
            var10002 = this.cy - this.ch;
            var10003 = 0;
            var10004 = -2;
            var10005 = !var3 ? 0 : 3;
         }

         GameScr.startFlyText(var10000, var10001, var10002, var10003, var10004, var10005);
      }

      if (var1 > 0) {
         this.eh = 6;
      }

      ServerEffect.addServerEffect(80, (Char)this, 1);
      if (this.af) {
         this.af = false;
         isLockKey = false;
         this.a((short)this.xSd, (short)this.ySd);
      }

   }

   public void K() {
      GameScr.gI().bD = true;
      GameScr.gI().bC = 0;
      GameScr.gI().bA = true;
      GameScr.gI().bz = 0;
      this.eh = 6;
      ServerEffect.addServerEffect(8, (Char)this, 1);
      this.dI = true;
      this.dH = 0;
   }

   public void a(short var1, short var2) {
      this.isMonkey = 0;
      this.isWaitMonkey = false;
      if (!this.me || !this.af) {
         if (this.me) {
            this.isLockMove = true;

            for(int var3 = 0; var3 < GameScr.vCharInMap.size(); ++var3) {
               ((Char)GameScr.vCharInMap.elementAt(var3)).bb = -9999;
            }

            if (GameCanvas.panel != null && GameCanvas.panel.CP != null) {
               GameCanvas.panel.CP = null;
            }

            if (GameCanvas.panel2 != null && GameCanvas.panel2.CP != null) {
               GameCanvas.panel2.CP = null;
            }
         }

         this.statusMe = 5;
         this.cp2 = var1;
         this.cp3 = var2;
         this.cp1 = 0;
         this.cHP = 0;
         this.ba = -9999;
         this.bb = -9999;
         if (this.me && this.myskill != null && this.myskill.template.id != 14) {
            this.C();
         }

         this.cTypePk = 0;
      }

   }

   public void b(short var1, short var2) {
      this.co = var1;
      this.cp = var2;
   }

   public void L() {
      this.cHP = this.cHPFull;
      this.cMP = this.cMPFull;
      this.statusMe = 1;
      this.cp1 = this.cp2 = this.cp3 = 0;
      ServerEffect.addServerEffect(109, (Char)this, 2);
      GameScr.gI().center = null;
      GameScr.isHaveSelectSkill = true;
   }

   public final boolean M() {
      if (this.arrItemBag == null) {
         return false;
      } else {
         for(int var1 = 0; var1 < this.arrItemBag.length; ++var1) {
            if (this.arrItemBag[var1] != null && this.arrItemBag[var1].template.type == 6) {
               Service.gI().useItem((byte)0, (byte)1, (byte)-1, this.arrItemBag[var1].template.id);
               return true;
            }
         }

         return false;
      }
   }

   private static boolean ay() {
      return TileMap.mapID == 1 || TileMap.mapID == 27 || TileMap.mapID == 72 || TileMap.mapID == 10 || TileMap.mapID == 17 || TileMap.mapID == 22 || TileMap.mapID == 32 || TileMap.mapID == 38 || TileMap.mapID == 43 || TileMap.mapID == 48;
   }

   public final boolean c(Char var1) {
      if (var1 == null || myCharz().myskill == null || myCharz().myskill.template.type == 2 || myCharz().myskill.template.type == 4 && var1.statusMe != 14 && var1.statusMe != 5) {
         return false;
      } else {
         return (var1.cTypePk == 3 && myCharz().cTypePk == 3 || myCharz().cTypePk == 5 || var1.cTypePk == 5 || myCharz().cTypePk == 1 && var1.cTypePk == 1 || myCharz().cTypePk == 4 && var1.cTypePk == 4 || myCharz().ba >= 0 && myCharz().ba == var1.charID || myCharz().bb >= 0 && myCharz().bb == var1.charID && !ay() || var1.bb >= 0 && var1.bb == myCharz().charID && !ay() || myCharz().cFlag == 8 && var1.cFlag != 0 || myCharz().cFlag != 0 && var1.cFlag == 8 || myCharz().cFlag != var1.cFlag && myCharz().cFlag != 0 && var1.cFlag != 0) && var1.statusMe != 14 && var1.statusMe != 5;
      }
   }

   public static void N() {
      myCharz().taskMaint = null;

      for(int var0 = 0; var0 < myCharz().arrItemBag.length; ++var0) {
         if (myCharz().arrItemBag[var0] != null && myCharz().arrItemBag[var0].template.type == 8) {
            myCharz().arrItemBag[var0] = null;
         }
      }

      Npc.clearEffTask();
   }

   public final int getX() {
      return this.cx;
   }

   public final int getY() {
      return this.cy;
   }

   public final int getH() {
      return 32;
   }

   public final int getW() {
      return 24;
   }

   public void focusManualTo(Object var1) {
      if (var1 instanceof Mob) {
         this.mobFocus = (Mob)var1;
         this.deFocusNPC();
         this.charFocus = null;
         this.itemFocus = null;
      } else if (var1 instanceof Npc) {
         myCharz().mobFocus = null;
         myCharz().deFocusNPC();
         myCharz().npcFocus = (Npc)var1;
         myCharz().charFocus = null;
         myCharz().itemFocus = null;
      } else if (var1 instanceof Char) {
         myCharz().mobFocus = null;
         myCharz().deFocusNPC();
         myCharz().charFocus = (Char)var1;
         myCharz().itemFocus = null;
      } else if (var1 instanceof ItemMap) {
         myCharz().mobFocus = null;
         myCharz().deFocusNPC();
         myCharz().charFocus = null;
         myCharz().itemFocus = (ItemMap)var1;
      }

      cn = true;
   }

   public void stopMoving() {
   }

   public final boolean isInvisible() {
      return false;
   }

   public final boolean O() {
      return this.mobFocus != null || this.charFocus != null && this.c(this.charFocus);
   }

   private void e(int var1) {
      if (!GameCanvas.lowGraphic) {
         if (var1 == 1) {
            EffecMn.addEff(new Effect(19, this.cx - 5, this.cy + 20, 2, 1, -1));
            return;
         }

         if (var1 == 2) {
            if (this.me && this.isMonkey == 1) {
               return;
            }

            if (this.isNhapThe && GameCanvas.gameTick % 5 == 0) {
               EffecMn.addEff(new Effect(22, this.cx - 5, this.cy + 35, 2, 1, -1));
               return;
            }
         } else if (var1 == 3 && this.ySd - this.cy <= 5) {
            EffecMn.addEff(new Effect(19, this.cx - 5, this.ySd + 20, 2, 1, -1));
         }
      }

   }

   public static boolean a(byte var0) {
      boolean var1 = true;

      for(int var2 = 0; var2 < GameScr.H.size(); ++var2) {
         PKFlag var3;
         if ((var3 = (PKFlag)GameScr.H.elementAt(var2)) != null) {
            if (var3.a == var0) {
               return true;
            }

            var1 = false;
         }
      }

      return var1;
   }

   public void P() {
      if (this.holder) {
         this.holder = false;
         this.eB = null;
         this.eC = null;
      } else {
         this.holdEffID = 0;
         this.eB = null;
         this.eC = null;
      }

   }

   public void Q() {
      this.protectEff = false;
      this.dF = null;
   }

   public void R() {
      this.blindEff = false;
   }

   public void S() {
      if (this.holdEffID != 0) {
         this.holdEffID = 0;
      }

      if (this.holder) {
         this.holder = false;
      }

      if (this.protectEff) {
         this.protectEff = false;
      }

      this.dF = null;
      this.eB = null;
      this.eC = null;
      this.blindEff = false;
      this.sleepEff = false;
   }

   public void a(short var1, short var2, byte var3) {
      this.isSetPos = true;
      this.eG = var1;
      this.eH = var2;
      this.eI = var3;
      this.eF = 0;
      if (this.me) {
         if (GameCanvas.panel != null) {
            GameCanvas.panel.hide();
         }

         if (GameCanvas.panel2 != null) {
            GameCanvas.panel2.hide();
         }
      }

   }

   public void T() {
      this.huytSao = false;
   }

   public void U() {
      this.isFusion = false;
      isLockKey = false;
      this.tFusion = 0;
   }

   public void b(byte var1) {
      this.tFusion = 0;
      if ((var1 == 4 || var1 == 5) && this.me) {
         Service.gI().i(var1);
      }

      if (var1 == 0 || var1 == 1) {
         this.isNhapThe = false;
      } else {
         this.isNhapThe = true;
      }

   }

   public void V() {
      this.sleepEff = false;
   }

   public void setPartOld() {
      this.eJ = this.head;
      this.eK = this.body;
      this.eL = this.leg;
      this.eM = this.bag;
   }

   public void a(int var1, int var2, int var3, int var4) {
      if (var1 != -1) {
         this.head = var1;
      }

      if (var2 != -1) {
         this.body = var2;
      }

      if (var3 != -1) {
         this.leg = var3;
      }

      if (var4 != -1) {
         this.bag = var4;
      }

   }

   public void X() {
      if (this.eJ != -1) {
         this.head = this.eJ;
         this.eJ = -1;
      }

      if (this.eK != -1) {
         this.body = this.eK;
         this.eK = -1;
      }

      if (this.eL != -1) {
         this.leg = this.eL;
         this.eL = -1;
      }

      if (this.eM != -1) {
         this.bag = this.eM;
         this.eM = -1;
      }

   }

   private Effect f(int var1) {
      for(int var2 = 0; var2 < this.vEff.size(); ++var2) {
         Effect var3;
         if ((var3 = (Effect)this.vEff.elementAt(var2)).a == var1) {
            return var3;
         }
      }

      return null;
   }

   public void a(Effect var1) {
      this.b((int)0, (int)var1.a);
      this.vEff.addElement(var1);
   }

   public void b(int var1, int var2) {
      if (var1 == -1) {
         this.vEff.removeAllElements();
      } else if (this.f(var2) != null) {
         this.vEff.removeElement(this.f(var2));
      }

   }

   private void h(mGraphics var1) {
      for(int var2 = 0; var2 < this.vEff.size(); ++var2) {
         Effect var3;
         if ((var3 = (Effect)this.vEff.elementAt(var2)).h == 0) {
            boolean var4 = true;
            if (var3.i == 0) {
               if (this.statusMe != 1 && this.statusMe != 6) {
                  var4 = false;
               } else {
                  var4 = true;
               }
            }

            if (var4) {
               var3.a(var1);
            }
         }
      }

   }

   private void i(mGraphics var1) {
      for(int var2 = 0; var2 < this.vEff.size(); ++var2) {
         Effect var3;
         if ((var3 = (Effect)this.vEff.elementAt(var2)).h == 1) {
            boolean var4 = true;
            if (var3.i == 0) {
               if (this.statusMe != 1 && this.statusMe != 6) {
                  var4 = false;
               } else {
                  var4 = true;
               }
            }

            if (var4) {
               var3.a(var1);
            }
         }
      }

   }

   private void az() {
      for(int var1 = 0; var1 < this.vEff.size(); ++var1) {
         ((Effect)this.vEff.elementAt(var1)).a();
      }

   }

   public final int checkLuong() {
      return this.luong + this.luongKhoa;
   }

   private void a(mGraphics var1, int var2, int var3, int var4, int var5) {
      if (this.head == 934 && (this.statusMe == 1 || this.statusMe == 6)) {
         if (eO == null || eO.d == null) {
            Image var7 = mSystem.load("/redeye.png");
            eO = new FrameImage(var7, 14, 10);
            return;
         }

         if (this.eT[this.eP] != -1) {
            byte var6 = 8;
            if (var4 == 2) {
               var6 = -8;
            }

            eO.a(this.eT[this.eP], var2 + var6, var3 + 15, var4, var5, var1);
         }
      }

   }

   private static boolean g(int var0) {
      for(int var1 = 0; var1 < cS.length; ++var1) {
         if (cS[var1][0] == var0) {
            return true;
         }
      }

      return false;
   }

   private void aA() {
      if (g(this.head)) {
         ++this.eU;
         if (this.eU <= 10000) {
            return;
         }
      }

      this.eU = 0;
   }

   private int h(int var1) {
      for(int var2 = 0; var2 < cS.length; ++var2) {
         if (cS[var2][0] == var1) {
            return cS[var2][this.eU / 4 % cS[var2].length];
         }
      }

      return var1;
   }

   private void b(mGraphics var1, int var2, int var3) {
      try {
         if (this.idHat != -1) {
            if (i(var2)) {
               if (this.fb != null) {
                  this.fb.a(GameCanvas.gameTick / 4 % this.fb.c, this.cx + fg[var2][0] * (this.cdir == 1 ? 1 : -1), var3 + fg[var2][1], this.cdir == 1 ? 0 : 2, 33, var1);
               } else {
                  this.fb = mSystem.d(this.fd + this.ff + this.idHat);
               }
            } else if (this.eZ != null) {
               this.eZ.a(GameCanvas.gameTick / 4 % this.eZ.c, this.cx + fg[var2][0] * (this.cdir == 1 ? 1 : -1), var3 + fg[var2][1], this.cdir == 1 ? 0 : 2, 33, var1);
            } else {
               this.eZ = mSystem.d(this.fd + this.idHat);
            }
         }
      } catch (Exception var5) {
      }

   }

   private static boolean i(int var0) {
      return var0 == 2 || var0 == 3 || var0 == 4 || var0 == 5 || var0 == 6 || var0 == 9 || var0 == 10 || var0 == 13 || var0 == 14 || var0 == 15 || var0 == 16 || var0 == 26 || var0 == 27 || var0 == 28 || var0 == 29;
   }

   public void a(short var1) {
      short var2 = -1;
      short var3 = -1;
      if (this.mobFocus != null) {
         var2 = (short)this.mobFocus.x;
         var3 = (short)this.mobFocus.y;
      }

      if (this.charFocus != null && !this.charFocus.isPet && !this.charFocus.isMiniPet) {
         var2 = (short)this.charFocus.cx;
         var3 = (short)this.charFocus.cy;
      }

      Service.gI().a((byte)var1, (byte)this.cdir, var2, var3);
   }

   public void a(short var1, boolean var2, byte var3, byte var4, byte var5, short var6, byte var7) {
      this.cY = true;
      this.fi = GameCanvas.timeNow + 10000L;
      this.fk = var1;
      this.fh = var2;
      this.fj = var3;
      this.cdir = var5;
      this.fo = 0;
      this.fp = 0;
      long var8 = mSystem.currentTimeMillis();
      if (this.me) {
         this.myskill.lastTimeUseThisSkill = var8;
         if (this.myskill.template.manaUseType == 2) {
            this.cMP = 1;
         } else if (this.myskill.template.manaUseType != 1) {
            this.cMP -= this.myskill.manaUse;
         } else {
            this.cMP -= this.myskill.manaUse * this.cMPFull / 100;
         }

         --myCharz().cStamina;
         GameScr.gI().bA = true;
         GameScr.gI().bz = 0;
         if (this.cMP < 0) {
            this.cMP = 0;
         }
      }

      if (var1 == 24) {
         GameScr.a(18, 0, var4, this.Z(), (Point)null, 3, var6, (short)0);
         GameScr.a(21, 0, var4, this.Z(), (Point)null, 1, var6, (short)0);
      } else if (var1 == 25) {
         GameScr.a(19, 0, var4, this.Z(), (Point)null, 3, var6, (short)0);
         GameScr.a(22, 0, var4, this.Z(), (Point)null, 1, var6, (short)0);
      } else if (var1 == 26) {
         GameScr.a(20, 0, var4, this.Z(), (Point)null, 3, var6, (short)0);
         GameScr.a(23, 0, var4, this.Z(), (Point)null, 1, var6, (short)0);
      }

      if (this.fj == 1) {
         if (!this.fh) {
            this.fl = new byte[]{20, 20, 20, 20, 20, 20, 19};
            this.fm = new byte[]{20};
            this.fn = new byte[1];
         } else {
            this.fl = new byte[]{31, 31, 31, 31, 31, 31, 30};
            this.fm = new byte[]{31};
            this.fn = new byte[]{12};
         }
      }

      if (this.fj == 2) {
         if (!this.fh) {
            this.fl = new byte[]{20};
            this.fm = new byte[]{13, 13, 13, 14, 14, 14};
            this.fn = new byte[1];
         } else {
            this.fl = new byte[]{31};
            this.fm = new byte[]{26, 26, 26, 27, 27, 27};
            this.fn = new byte[]{12};
         }
      }

      if (this.fj == 4) {
         if (!this.fh) {
            this.fl = new byte[]{17, 17, 17, 18, 18, 18};
            this.fm = new byte[]{18};
            this.fn = new byte[1];
         } else {
            this.fl = new byte[]{7, 7, 7, 12, 12, 12, 12};
            this.fm = new byte[]{12};
            this.fn = new byte[]{12};
         }
      }

      if (this.fj == 3) {
         if (!this.fh) {
            this.fl = new byte[]{24, 24, 24, 17, 17, 17, 18, 18, 18};
            this.fm = new byte[]{20};
            this.fn = new byte[1];
            return;
         }

         this.fl = new byte[]{23, 23, 23, 7, 7, 7, 12, 12, 12, 12};
         this.fm = new byte[]{31};
         this.fn = new byte[]{12};
      }

   }

   public void a(int var1, short var2, Point var3, short var4, short var5, byte var6, Point[] var7, byte var8) {
      this.fp = var1;
      this.fk = var2;
      this.fo = 0;
      this.fq = var3;
      this.fr = mSystem.currentTimeMillis() + (long)var4;
      if (this.fp == 1) {
         if (this.fk == 24) {
            GameScr.a(18, 1, var6, this, (Point)null, 3, var4, (short)0);
            GameScr.a(24, 0, var6, this, this.fq, 1, var4, var5);
         }

         if (this.fk == 25) {
            GameScr.a(19, 0, var6, this, (Point)null, 3, var4, (short)0);
            GameScr.a(25, 0, var6, this, this.fq, 1, var4, var5);
         }

         if (this.fk == 26) {
            GameScr.a(20, 0, var6, this, (Point)null, 3, var4, (short)0);
            GameScr.a(26, var8, var6, var3.b, var3.c, 1, 0, var4, var7);
         }
      }

   }

   public final Char Z() {
      Char var1;
      (var1 = new Char()).charID = this.charID;
      var1.cx = this.cx;
      var1.cy = this.cy;
      var1.cdir = this.cdir;
      if (this.arrItemBody != null) {
         var1.arrItemBody = new Item[this.arrItemBody.length];

         for(int var2 = 0; var2 < this.arrItemBody.length; ++var2) {
            if (this.arrItemBody[var2] == null) {
               var1.arrItemBody[var2] = null;
            } else {
               Item[] var10000 = var1.arrItemBody;
               Item var3 = this.arrItemBody[var2];
               Item var4;
               (var4 = new Item()).template = var3.template;
               if (var3.options != null) {
                  var4.options = new MyVector("item.options");

                  for(int var5 = 0; var5 < var3.options.size(); ++var5) {
                     ItemOption var6;
                     (var6 = new ItemOption()).optionTemplate = ((ItemOption)var3.options.elementAt(var5)).optionTemplate;
                     var6.param = ((ItemOption)var3.options.elementAt(var5)).param;
                     var4.options.addElement(var6);
                  }
               }

               var4.itemId = var3.itemId;
               var4.playerId = var3.playerId;
               var4.indexUI = var3.indexUI;
               var4.quantity = var3.quantity;
               var4.k = var3.k;
               var4.sys = var3.sys;
               var4.m = var3.m;
               var4.n = var3.n;
               var4.o = var3.o;
               var4.p = var3.p;
               var4.q = var3.q;
               var4.saleCoinLock = var3.saleCoinLock;
               var4.w = var3.w;
               var4.x = var3.x;
               var10000[var2] = var4;
            }
         }
      }

      return var1;
   }

   public final boolean b(int var1) {
      if (this.arrItemBody != null) {
         for(var1 = 0; var1 < this.arrItemBody.length; ++var1) {
            if (this.arrItemBody[var1] != null && this.arrItemBody[var1].template != null && this.arrItemBody[var1].template.id == 1265) {
               return true;
            }
         }
      }

      Res.b("tim kiem id cai trang 1265 ko tim thay");
      return false;
   }

   public String getGender() {
      if (this.cgender == 0) {
         return "TĐ";
      } else {
         return this.cgender == 1 ? "NM" : "XD";
      }
   }

   static {
      mSystem.loadImage("/mainImage/glass0.png");
      mSystem.loadImage("/mainImage/glass1.png");
      CharInfo = new int[][][]{{{0, -13, 34}, {1, -8, 10}, {1, -9, 16}, {1, -9, 45}}, {{0, -13, 35}, {1, -8, 10}, {1, -9, 17}, {1, -9, 46}}, {{1, -10, 33}, {2, -10, 11}, {2, -8, 16}, {1, -12, 49}}, {{1, -10, 32}, {3, -12, 10}, {3, -11, 15}, {1, -13, 47}}, {{1, -10, 34}, {4, -8, 11}, {4, -7, 17}, {1, -12, 47}}, {{1, -10, 34}, {5, -12, 11}, {5, -9, 17}, {1, -13, 49}}, {{1, -10, 33}, {6, -10, 10}, {6, -8, 16}, {1, -12, 47}}, {{0, -9, 36}, {7, -5, 17}, {7, -11, 25}, {1, -8, 49}}, {{0, -7, 35}, {0, -18, 22}, {7, -10, 25}, {1, -7, 48}}, {{1, -11, 35}, {10, -3, 25}, {12, -10, 26}, new int[3]}, {{1, -11, 37}, {11, -3, 25}, {12, -11, 27}, new int[3]}, {{0, -14, 34}, {12, -8, 21}, {9, -7, 31}, new int[3]}, {{0, -12, 35}, {8, -5, 14}, {8, -15, 29}, {1, -9, 49}}, {{1, -9, 34}, {9, -12, 9}, {10, -7, 19}, new int[3]}, {{1, -13, 34}, {9, -12, 9}, {11, -10, 19}, new int[3]}, {{1, -8, 32}, {9, -12, 9}, {2, -6, 15}, new int[3]}, {{1, -8, 32}, {9, -12, 9}, {13, -12, 16}, new int[3]}, {{0, -10, 31}, {9, -12, 9}, {7, -13, 20}, new int[3]}, {{0, -11, 32}, {9, -12, 9}, {8, -15, 26}, new int[3]}, {{0, -9, 33}, {9, -12, 9}, {14, -8, 18}, new int[3]}, {{0, -11, 33}, {9, -12, 9}, {15, -6, 19}, new int[3]}, {{0, -16, 31}, {9, -12, 9}, {9, -8, 28}, new int[3]}, {{0, -14, 34}, {1, -8, 10}, {8, -16, 28}, new int[3]}, {{0, -8, 36}, {7, -5, 17}, {0, -5, 25}, new int[3]}, {{0, -9, 31}, {9, -12, 9}, {0, -6, 20}, new int[3]}, {{2, -9, 36}, {13, -5, 17}, {16, -11, 25}, new int[3]}, {{1, -9, 34}, {8, -5, 13}, {10, -7, 19}, new int[3]}, {{1, -13, 34}, {8, -5, 13}, {11, -10, 19}, new int[3]}, {{1, -8, 32}, {8, -5, 13}, {2, -6, 15}, new int[3]}, {{1, -8, 32}, {8, -5, 13}, {13, -12, 16}, new int[3]}, {{0, -9, 33}, {8, -5, 13}, {14, -8, 18}, new int[3]}, {{0, -11, 33}, {8, -5, 13}, {15, -6, 19}, new int[3]}, {{0, -16, 32}, {8, -5, 13}, {9, -8, 29}, new int[3]}};
      int[] var10000 = new int[]{-2, -6, 22, 21, 19, 22, 10, -2, -2, 5, 19};
      var10000 = new int[]{9, 22, 25, 17, 26, 37, 36, 49, 50, 52, 36};
      String[][] var3 = new String[][]{{"1", "1", "chiêu 1", "0"}, {"2", "2", "chiêu 2", "5"}};
      int[][] var4 = new int[][]{{1, 0, 1, 1000, 40, 1, 0, 20, 0, 0, 0, 0}, {2, 1, 10, 1000, 100, 1, 0, 40, 0, 0, 0, 0}, {2, 2, 11, 800, 100, 1, 0, 45, 0, 0, 0, 0}, {2, 3, 12, 600, 100, 1, 0, 50, 0, 0, 0, 0}, {2, 4, 13, 500, 100, 1, 0, 55, 0, 0, 0, 0}, {3, 1, 14, 500, 100, 1, 0, 60, 0, 0, 0, 0}, {3, 2, 14, 500, 100, 1, 0, 60, 0, 0, 0, 0}, {3, 3, 14, 500, 100, 1, 0, 60, 0, 0, 0, 0}, {3, 4, 14, 500, 100, 1, 0, 60, 0, 0, 0, 0}, {3, 5, 14, 500, 100, 1, 0, 60, 0, 0, 0, 0}};
      cn = false;
      cS = new int[][]{{542, 543}};
      cU = true;
      cV = true;
      fg = new int[][]{{5, -7}, {5, -7}, {5, -8}, {5, -7}, {5, -6}, {5, -8}, {5, -7}, {9, 0}, {11, 1}, {4, 0}, {4, -1}, {4, 8}, {6, 5}, {6, -6}, {2, -5}, {7, -8}, {7, -6}, {8, 0}, {7, 5}, {9, -7}, {7, -3}, {2, 8}, {4, 5}, {10, -5}, {9, -5}, {9, -5}, {6, -6}, {2, -5}, {7, -8}, {7, -6}, {9, -7}, {7, -3}};
   }
}
