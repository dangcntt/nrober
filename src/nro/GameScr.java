package nro;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.Calendar;
import java.util.Date;
import java.util.Vector;
import javax.microedition.lcdui.Image;
import main.GameCanvas;
import main.GameMidlet;
import main.GamePad;
import mod.Auto.Modules.Boss;
import mod.Auto.Modules.Cpu;
import mod.Auto.Modules.GraphicsReducer;
import mod.Auto.Modules.MainMod;
import mod.UtilsGame.CollectionsLib;
import mod.UtilsGame.StringUtils;

public final class GameScr extends mScreen implements IChatable {
   private boolean cg;
   private long ch;
   private long ci;
   public static boolean a = false;
   public static boolean b = false;
   public static GameScr c;
   public static int d;
   public static int e;
   public static int f;
   private static int cj;
   private static int ck;
   public static int g;
   private static int cl;
   private static int cm;
   private static int cn;
   public static int h;
   public static int i;
   public static int cmx;
   public static int cmy;
   private static int co;
   private static int cp;
   private static int cq;
   private static int cr;
   public static int cmtoX;
   public static int cmtoY;
   public static int cmxLim;
   private static int cmyLim;
   public static int gssx;
   public static int gssy;
   public static int gssxe;
   public static int gssye;
   public Command cmdFocus;
   public static int hpPotion;
   public static SkillPaint[] sks;
   public static Arrowpaint[] v;
   public static DartInfo[] w;
   public static Rms[] x;
   public static EffectCharPaint[] y;
   public static int z;
   public static MyVector A = new MyVector("vClan");
   public static MyVector B;
   public static MyVector C;
   public static MyVector vCharInMap;
   public static MyVector vItemMap;
   private static MyVector ct;
   public static MyVector vMob;
   public static MyVector vNpc;
   public static MyVector H;
   public static NClass[] nClass;
   private static int cu;
   public static int J;
   private static int cv;
   public SkillOptionTemplate[] K;
   private static Scroll scrInfo;
   private static Scroll scrMain;
   public static int L;
   public static boolean M;
   private static boolean cy;
   private static boolean cz;
   private static boolean cA;
   private static boolean cB;
   private static boolean cC;
   private static boolean cD;
   public static boolean isHaveSelectSkill;
   public static boolean isPaintTask;
   private static boolean cE;
   private static boolean cF;
   private static boolean cG;
   private static boolean cH;
   private static boolean cI;
   private static boolean cJ;
   private static boolean cK;
   private static boolean cL;
   private static boolean cM;
   private static boolean cN;
   private static boolean cO;
   private static boolean cP;
   private static boolean cQ;
   private static boolean cR;
   private static boolean cS;
   private static boolean cT;
   private static boolean cU;
   private static boolean cV;
   private static boolean cW;
   private static boolean cX;
   private static boolean cY;
   private static boolean cZ;
   private static boolean da;
   private static boolean db;
   private static boolean dc;
   private static boolean dd;
   private static boolean de;
   private static boolean df;
   private static boolean dg;
   private static boolean dh;
   public static Char currentCharViewInfo;
   public static long[] Q;
   private int di = 0;
   public int[] zones;
   public int[] S;
   public int[] numPlayer;
   public int[] U;
   public int[] V;
   public int[] W;
   public String[] X;
   public String[] Y;
   public int Z = 0;
   public int aa = 0;
   private int dj = -1;
   private boolean dk;
   public static int[] ab;
   public static int[] ac;
   public static Image ad;
   public static Image ae;
   public static Image af;
   public static Image ag;
   public static Image ah;
   public static Image ai;
   public static Image aj;
   public static byte vcData;
   public static byte vcMap;
   public static byte vcSkill;
   public static byte vcItem;
   public static byte vsData;
   public static byte vsMap;
   public static byte vsSkill;
   public static byte vsItem;
   private static Image dl;
   private static Image dm;
   public static Image imgMenu;
   private static Image dn;
   private static Image _do;
   public static Image imgSkill;
   public static Image imgSkill2;
   private static Image dp;
   private static Image dq;
   private static Image dr;
   private static Image ds;
   private static Image dt;
   private static Image du;
   public static Image imgLbtn;
   public static Image imgLbtnFocus;
   public static Image imgLbtnFocus2;
   public static Image imgLbtn2;
   public static Image az;
   public static Image aA;
   public static byte aB;
   public static InfoMe info1;
   public static InfoMe info2;
   private static Image dv;
   private static Image dw;
   private static Image dx;
   public static Image aE;
   private static Image dy;
   private static Image dz;
   public static Image aF;
   public static Image aG;
   public static Image aH;
   public static Image aI;
   public static Image aJ;
   public Mob mobCapcha;
   public MagicTree magicTree;
   private int dA;
   public static int aM;
   private static GamePad gamePad;
   public static int isAnalog;
   public static Skill[] keySkill;
   public static Skill[] onScreenSkill;
   public Command aQ;
   private static int wSkill;
   public static long deltaTime;
   public boolean aS;
   private boolean dD;
   private int dE;
   private int dF;
   private int dG;
   private int dH;
   private int dI;
   private boolean dJ;
   public long aT;
   boolean aU;
   private boolean dK;
   private int dL;
   private int dM;
   private int dN;
   private int dO;
   public static boolean aV;
   private long dP;
   private long dQ;
   public int auto;
   int aX;
   public boolean aY;
   public boolean aZ;
   private static Image dR;
   public boolean isRongThanXuatHien = false;
   public boolean isRongNamek = false;
   private boolean dS = false;
   private int dT;
   private int dU;
   private int dV;
   private int dW;
   public boolean bc;
   private boolean dX;
   public int bd;
   public int xR;
   public int yR;
   public int mapRID;
   public int zoneRID;
   private static int dY;
   public static boolean isAutoPlay;
   public static boolean canAutoPlay;
   public static boolean bk;
   private int timeSkill;
   private int ea = 0;
   private int eb = -1;
   private Skill ec;
   public String strCapcha;
   private boolean ed;
   private int ee;
   private int ef = -1;
   private static long eg;
   private static long eh;
   private static long ei;
   private static long ej;
   private static int ek;
   private int runArrow = 0;
   public static int isPaintRada;
   public static Image imgNut;
   public static Image imgNutF;
   public int[] keyCapcha;
   public static Image imgCapcha;
   public String keyInput;
   private static int em;
   public static boolean bs;
   public static int bt;
   private static int[] en;
   private static int[] eo;
   public static MyVector textTime;
   private int ep = 0;
   public static Image arrow;
   private static int yTouchBar;
   public static int xC;
   public static int yC;
   public static int xF;
   public static int yF;
   public static int xHP;
   public static int yHP;
   private static int ev;
   private static int ew;
   private static int[] xS;
   private static int[] yS;
   private static int xSkill;
   private static int ySkill;
   public int dMP;
   public int bz;
   public boolean bA;
   public int dHP;
   public int bC;
   public boolean bD;
   private long eB;
   private long eC;
   private int eD;
   public static String[] bE;
   public static int[] bF;
   public static int[] bG;
   private static int[] eE;
   private static int[] eF;
   private static int[] eG;
   public static int[] bH;
   public static int[] bI;
   private static int[] eH;
   private static int[] eI;
   private static int[] eJ;
   private static int[] eK;
   private static int[] eL;
   private static int[] eM;
   private static Image[] eN;
   private static int eO;
   private static long eP;
   private static long eQ;
   private int eR;
   public static int bJ;
   public static int bK;
   public static int bL;
   public static int bM;
   private static int eS;
   private static int eT;
   private static int eU;
   private static int eV;
   private Command eW;
   public static boolean bN;
   public static boolean bO;
   public PopUpYesNo popUpYesNo;
   private static Vector eX;
   public boolean bQ;
   private int[] eY;
   private int[] eZ;
   private int[] fa;
   private int[] fb;
   private int[] fc;
   private int fd;
   private String fe;
   private int ff;
   private int fg;
   private int fh;
   private boolean fi;
   public byte bR;
   public boolean bS;
   public int bT;
   public static boolean bU;
   public static byte bV;
   public static byte isNewMember;
   private String fj;
   private String[] fk;
   public ItemOptionTemplate[] iOptionTemplates;
   private static Image fl;
   public static InfoPhuBan bY;
   private static FrameImage fm;
   private static FrameImage fn;
   private static Image fo;
   private static Image fp;
   private static Image fq;
   private static Image fr;

   public void a() {
      DataInputStream var1 = null;

      try {
         short var2;
         x = new Rms[var2 = (var1 = new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NR_part")))).readShort()];

         for(int var3 = 0; var3 < var2; ++var3) {
            byte var4 = var1.readByte();
            x[var3] = new Rms(var4);

            for(int var13 = 0; var13 < x[var3].a.length; ++var13) {
               x[var3].a[var13] = new PartImage();
               x[var3].a[var13].a = var1.readShort();
               x[var3].a[var13].b = var1.readByte();
               x[var3].a[var13].c = var1.readByte();
            }
         }
      } catch (Exception var14) {
         var14.printStackTrace();
      } finally {
         try {
            var1.close();
         } catch (IOException var13) {
            var13.printStackTrace();
         }

      }

      SmallImage.init();
   }

   public static void a(Image var0, Image var1, Image var2, float var3, float var4, int var5, float var6, mGraphics var7) {
      var5 = var7.getClipX();
      int var8 = var7.getClipY();
      int var9 = var7.e();
      int var10 = var7.f();
      var7.setClip((int)var3, (int)var4, (int)var6, 13);

      for(int var11 = 0; var11 < 4; ++var11) {
         var7.drawImage(var1, var3 + (float)((var11 + 1) * 15), var4, 0);
      }

      var7.drawImage(var0, var3, var4, 0);
      var7.drawImage(var1, var3 + 100.0F - 30.0F, var4, 0);
      var7.drawImage(var2, var3 + 100.0F - 15.0F, var4, 0);
      var7.setClip(var5, var8, var9, var10);
   }

   public static boolean e() {
      return TileMap.mapID >= 53 && TileMap.mapID <= 62;
   }

   public static boolean f() {
      return TileMap.mapID >= 63;
   }

   public void switchToMe() {
      ServerListScreen.isWait = false;
      if (BackgroudEffect.isHaveRain()) {
         SoundMn.gI();
      }

      LoginScr.isContinueToLogin = false;
      Char.isLoadingMap = false;
      if (!a) {
         Service.gI().finishLoadMap();
      }

      if (TileMap.b() && CreateCharScr.b) {
         CreateCharScr.b = false;
         super.right = null;
      }

      info1.isUpdate = true;
      info2.isUpdate = true;
      b = true;
      this.dA = 0;
      a = false;
      super.switchToMe();
   }

   public static void resetAllvector() {
      Teleport.vTeleport.removeAllElements();
      vCharInMap.removeAllElements();
      vItemMap.removeAllElements();
      Effect2.vEffect2.removeAllElements();
      Effect2.vAnimate.removeAllElements();
      Effect2.vEffect2Out.removeAllElements();
      Effect2.vEffectFeet.removeAllElements();
      Effect2.vEffect3.removeAllElements();
      ct.removeAllElements();
      vMob.removeAllElements();
      vNpc.removeAllElements();
      Char.myCharz().bF.removeAllElements();
   }

   public void a(byte[] var1) {
      Res.outz("GET ONSCREENSKILL!");
      onScreenSkill = new Skill[10];
      int var2;
      if (var1 == null) {
         Res.outz("null");
         Res.outz("LOAD DEFAULT ONSCREEN SKILL");

         for(var2 = 0; var2 < onScreenSkill.length && var2 < Char.myCharz().vSkillFight.size(); ++var2) {
            Skill var6 = (Skill)Char.myCharz().vSkillFight.elementAt(var2);
            onScreenSkill[var2] = var6;
         }

         B();
      } else {
         for(var2 = 0; var2 < var1.length; ++var2) {
            for(int var3 = 0; var3 < Char.myCharz().vSkillFight.size(); ++var3) {
               Skill var4;
               if ((var4 = (Skill)Char.myCharz().vSkillFight.elementAt(var3)).template.id == var1[var2]) {
                  onScreenSkill[var2] = var4;
                  break;
               }
            }
         }
      }

   }

   public void b(byte[] var1) {
      Res.outz("GET KEYSKILL!");
      keySkill = new Skill[10];
      int var2;
      if (var1 == null) {
         Res.outz("LOAD DEFAULT KEY SKILL");

         for(var2 = 0; var2 < keySkill.length && var2 < Char.myCharz().vSkillFight.size(); ++var2) {
            Skill var6 = (Skill)Char.myCharz().vSkillFight.elementAt(var2);
            keySkill[var2] = var6;
         }

         C();
      } else {
         for(var2 = 0; var2 < var1.length; ++var2) {
            for(int var3 = 0; var3 < Char.myCharz().vSkillFight.size(); ++var3) {
               Skill var4;
               if ((var4 = (Skill)Char.myCharz().vSkillFight.elementAt(var3)).template.id == var1[var2]) {
                  keySkill[var2] = var4;
                  break;
               }
            }
         }
      }

   }

   public void c(byte[] var1) {
      Res.outz("GET CURRENTSKILL!");
      if (var1 != null && var1.length != 0) {
         for(int var2 = 0; var2 < Char.myCharz().vSkillFight.size(); ++var2) {
            Skill var3;
            if ((var3 = (Skill)Char.myCharz().vSkillFight.elementAt(var2)).template.id == var1[0]) {
               Char.myCharz().myskill = var3;
               break;
            }
         }
      } else if (Char.myCharz().vSkillFight.size() > 0) {
         Char.myCharz().myskill = (Skill)Char.myCharz().vSkillFight.elementAt(0);
      }

      if (Char.myCharz().myskill != null) {
         Service.gI().selectSkill(Char.myCharz().myskill.template.id);
         Char.myCharz();
      }

   }

   protected static void a(SkillTemplate var0) {
      Res.outz("DO SET ONSCREEN SKILL");
      Skill var5 = Char.myCharz().getSkill(var0);
      MyVector var1 = new MyVector("");

      for(int var2 = 0; var2 < (GameCanvas.isTouch ? 10 : 5); ++var2) {
         Object[] var3;
         (var3 = new Object[2])[0] = var5;
         var3[1] = String.valueOf(var2);
         Command var6 = new Command(mResources.cA + (var2 + 1), 11120, var3);
         if (onScreenSkill[var2] != null) {
            var6.a = true;
         }

         var1.addElement(var6);
      }

      GameCanvas.menu.startAt(var1);
   }

   protected static void b(SkillTemplate var0) {
      Res.outz("DO SET KEY SKILL");
      Skill var5 = Char.myCharz().getSkill(var0);
      String[] var1 = TField.g ? mResources.aQ : mResources.aR;
      MyVector var2 = new MyVector("");

      for(int var3 = 0; var3 < (GameCanvas.isTouch ? 10 : 5); ++var3) {
         Object[] var4;
         (var4 = new Object[2])[0] = var5;
         var4[1] = String.valueOf(var3);
         var2.addElement(new Command(var1[var3], 11121, var4));
      }

      GameCanvas.menu.startAt(var2);
   }

   private static void B() {
      byte[] var0 = new byte[onScreenSkill.length];

      for(int var1 = 0; var1 < onScreenSkill.length; ++var1) {
         if (onScreenSkill[var1] == null) {
            var0[var1] = -1;
         } else {
            var0[var1] = onScreenSkill[var1].template.id;
         }
      }

      Service.gI().a(var0);
   }

   private static void C() {
      byte[] var0 = new byte[keySkill.length];

      for(int var1 = 0; var1 < keySkill.length; ++var1) {
         if (keySkill[var1] == null) {
            var0[var1] = -1;
         } else {
            var0[var1] = keySkill[var1].template.id;
         }
      }

      Service.gI().a(var0);
   }

   public static boolean h() {
      for(int var0 = Char.myCharz().arrItemBag.length - 1; var0 >= 0; --var0) {
         if (Char.myCharz().arrItemBag[var0] == null) {
            return false;
         }
      }

      return true;
   }

   public static void a(String[] var0, Npc var1) {
      MyVector var2 = new MyVector("");

      for(int var3 = 0; var3 < var0.length; ++var3) {
         var2.addElement(new Command(var0[var3], 11057, var1));
      }

      GameCanvas.menu.startAt(var2);
   }

   public static void readEfect() {
      DataInputStream var0 = null;

      try {
         short var1;
         y = new EffectCharPaint[var1 = (var0 = new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NR_effect")))).readShort()];

         for(int var2 = 0; var2 < var1; ++var2) {
            y[var2] = new EffectCharPaint();
            var0.readShort();
            y[var2].a = new EffectInfoPaint[var0.readByte()];

            for(int var3 = 0; var3 < y[var2].a.length; ++var3) {
               y[var2].a[var3] = new EffectInfoPaint();
               y[var2].a[var3].c = var0.readShort();
               y[var2].a[var3].a = var0.readByte();
               y[var2].a[var3].b = var0.readByte();
            }
         }

         return;
      } catch (Exception var12) {
         var12.printStackTrace();
      } finally {
         try {
            var0.close();
         } catch (IOException var11) {
            var11.printStackTrace();
         }

      }

   }

   public static void readArrow() {
      DataInputStream var0 = null;

      try {
         short var1;
         v = new Arrowpaint[var1 = (var0 = new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NR_arrow")))).readShort()];

         for(int var2 = 0; var2 < var1; ++var2) {
            v[var2] = new Arrowpaint();
            var0.readShort();
            v[var2].imgId[0] = var0.readShort();
            v[var2].imgId[1] = var0.readShort();
            v[var2].imgId[2] = var0.readShort();
         }

         return;
      } catch (Exception var11) {
         var11.printStackTrace();
      } finally {
         try {
            var0.close();
         } catch (IOException var10) {
            var10.printStackTrace();
         }

      }

   }

   public static void readDart() {
      DataInputStream var0 = null;

      try {
         short var1;
         w = new DartInfo[var1 = (var0 = new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NR_dart")))).readShort()];

         for(int var2 = 0; var2 < var1; ++var2) {
            w[var2] = new DartInfo();
            var0.readShort();
            w[var2].h = var0.readShort();
            w[var2].i = var0.readShort() << 8;
            w[var2].g = var0.readShort();
            short var3 = var0.readShort();
            w[var2].c = new short[var3];

            int var4;
            for(var4 = 0; var4 < var3; ++var4) {
               w[var2].c[var4] = var0.readShort();
            }

            var3 = var0.readShort();
            w[var2].d = new short[var3];

            for(var4 = 0; var4 < var3; ++var4) {
               w[var2].d[var4] = var0.readShort();
            }

            var3 = var0.readShort();
            w[var2].e = new short[var3];

            for(var4 = 0; var4 < var3; ++var4) {
               w[var2].e[var4] = var0.readShort();
            }

            var3 = var0.readShort();
            w[var2].f = new short[var3];

            for(var4 = 0; var4 < var3; ++var4) {
               w[var2].f[var4] = var0.readShort();
            }

            var3 = var0.readShort();
            w[var2].a = new short[var3][];

            short var5;
            int var6;
            for(var4 = 0; var4 < var3; ++var4) {
               var5 = var0.readShort();
               w[var2].a[var4] = new short[var5];

               for(var6 = 0; var6 < var5; ++var6) {
                  w[var2].a[var4][var6] = var0.readShort();
               }
            }

            var3 = var0.readShort();
            w[var2].b = new short[var3][];

            for(var4 = 0; var4 < var3; ++var4) {
               var5 = var0.readShort();
               w[var2].b[var4] = new short[var5];

               for(var6 = 0; var6 < var5; ++var6) {
                  w[var2].b[var4][var6] = var0.readShort();
               }
            }
         }

         return;
      } catch (Exception var15) {
         var15.printStackTrace();
      } finally {
         try {
            var0.close();
         } catch (IOException var14) {
            var14.printStackTrace();
         }

      }

   }

   public static void readSkill() {
      DataInputStream var0 = null;

      try {
         short var1 = (var0 = new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NR_skill")))).readShort();
         sks = new SkillPaint[Skills.skills.size()];

         for(int var2 = 0; var2 < var1; ++var2) {
            short var3;
            if ((var3 = var0.readShort()) == 1111) {
               var3 = (short)(var1 - 1);
            }

            SkillPaint sp = new SkillPaint();
            sp.a = var3;
            sp.b = var0.readShort();
            if (sp.b <= 0) {
               sp.b = 80;
            }

            var0.readByte();
            sp.c = new SkillInfoPaint[var0.readByte()];

            int var4;
            for(var4 = 0; var4 < sp.c.length; ++var4) {
               sp.c[var4] = new SkillInfoPaint();
               sp.c[var4].a = var0.readByte();
               sp.c[var4].b = var0.readShort();
               sp.c[var4].c = var0.readShort();
               sp.c[var4].d = var0.readShort();
               sp.c[var4].e = var0.readShort();
               sp.c[var4].f = var0.readShort();
               sp.c[var4].g = var0.readShort();
               sp.c[var4].h = var0.readShort();
               sp.c[var4].i = var0.readShort();
               sp.c[var4].j = var0.readShort();
               sp.c[var4].k = var0.readShort();
               sp.c[var4].l = var0.readShort();
               sp.c[var4].m = var0.readShort();
            }

            sp.d = new SkillInfoPaint[var0.readByte()];

            for(var4 = 0; var4 < sp.d.length; ++var4) {
               sp.d[var4] = new SkillInfoPaint();
               sp.d[var4].a = var0.readByte();
               sp.d[var4].b = var0.readShort();
               sp.d[var4].c = var0.readShort();
               sp.d[var4].d = var0.readShort();
               sp.d[var4].e = var0.readShort();
               sp.d[var4].f = var0.readShort();
               sp.d[var4].g = var0.readShort();
               sp.d[var4].h = var0.readShort();
               sp.d[var4].i = var0.readShort();
               sp.d[var4].j = var0.readShort();
               sp.d[var4].k = var0.readShort();
               sp.d[var4].l = var0.readShort();
               sp.d[var4].m = var0.readShort();
            }

            if (var3 >= 0 && var3 < 2048) {
               if (sks == null || var3 >= sks.length) {
                  int newLen = Math.max(var3 + 1, (sks == null ? 0 : sks.length) + 16);
                  SkillPaint[] grown = new SkillPaint[newLen];
                  if (sks != null) {
                     System.arraycopy(sks, 0, grown, 0, sks.length);
                  }
                  sks = grown;
               }
               sks[var3] = sp;
            }
         }
      } catch (Exception var13) {
         var13.printStackTrace();
      } finally {
         try {
            var0.close();
         } catch (IOException var12) {
            var12.printStackTrace();
         }

      }

      Res.outz("READ SKILL DONE");
   }

   public static GameScr gI() {
      if (c == null) {
         c = new GameScr();
      }

      return c;
   }

   public static void clearGameScr() {
      c = null;
   }

   public void loadGameScr() {
      if (eN == null) {
         eN = new Image[3];

         for(int var1 = 0; var1 < 3; ++var1) {
            eN[var1] = mSystem.load("/e/sp" + var1 + ".png");
         }
      }

      eI = new int[2];
      eJ = new int[2];
      eK = new int[2];
      eL = new int[2];
      eM = new int[2];
      eK[0] = eK[1] = -1;
      this.eR = 84;
      eQ = 66L;
      eP = 59L;
      eO = 61;
   }

   public GameScr() {
      int[] var10000 = new int[]{-1, -1};
      this.bQ = false;
      this.fj = "";
      new Command("", 11021);
      this.aQ = new Command("  ", 11000);
      this.cmdFocus = new Command("", 11001);
      this.aQ.g = imgMenu;
      this.aQ.k = mGraphics.getImageWidth(this.aQ.g) + 20;
      this.aQ.isPlaySoundButton = false;
      this.cmdFocus.g = dn;
      if (GameCanvas.isTouch) {
         this.aQ.x = 0;
         this.aQ.y = 50;
         this.cmdFocus = null;
      } else {
         this.aQ.x = 0;
         this.aQ.y = e - 30;
         this.cmdFocus.x = d - 32;
         this.cmdFocus.y = e - 32;
      }

      super.right = this.cmdFocus;
      isPaintRada = 1;
      if (GameCanvas.isTouch) {
         isHaveSelectSkill = true;
      }

   }

   public static void loadCamera(int var0, int var1) {
      d = GameCanvas.w;
      h = 39;
      e = GameCanvas.h;
      if ((cn = GameCanvas.h / 6) < 48) {
         cn = 48;
      }

      f = d >> 1;
      cm = e >> 1;
      cl = e - 120;
      g = (e << 1) / 3;
      i = d / 6;
      cj = d / TileMap.size + 2;
      ck = e / TileMap.size + 2;
      if (d % 24 != 0) {
         ++cj;
      }

      cmxLim = (TileMap.tmw - 1) * TileMap.size - d;
      cmyLim = (TileMap.tmh - 1) * TileMap.size - e;
      if (var0 == -1 && var1 == -1) {
         cmx = cmtoX = Char.myCharz().cx - f + i * Char.myCharz().cdir;
         cmy = cmtoY = Char.myCharz().cy - g - 1;
      } else {
         cmx = cmtoX = var0 - cl + i * Char.myCharz().cdir;
         cmy = cmtoY = var1 - g - 1;
      }

      if (cmx < 24) {
         cmtoX = 24;
         cmx = 24;
      }

      if (cmx > cmxLim) {
         cmx = cmtoX = cmxLim;
      }

      if (cmy < 0) {
         cmtoY = 0;
         cmy = 0;
      }

      if (cmy > cmyLim) {
         cmy = cmtoY = cmyLim;
      }

      if ((gssx = cmx / TileMap.size - 1) < 0) {
         gssx = 0;
      }

      gssy = cmy / TileMap.size;
      gssxe = gssx + cj;
      gssye = gssy + ck;
      if (gssy < 0) {
         gssy = 0;
      }

      if (gssye > TileMap.tmh - 1) {
         gssye = TileMap.tmh - 1;
      }

      if ((TileMap.F = gssxe - gssx << 2) > TileMap.tmw) {
         TileMap.F = TileMap.tmw;
      }

      if ((TileMap.G = gssye - gssy << 2) > TileMap.tmh) {
         TileMap.G = TileMap.tmh;
      }

      if ((TileMap.B = (Char.myCharz().cx - 2 * d) / TileMap.size) < 0) {
         TileMap.B = 0;
      }

      if ((TileMap.C = TileMap.B + TileMap.F) > TileMap.tmw) {
         TileMap.C = TileMap.tmw;
      }

      if ((TileMap.D = (Char.myCharz().cy - 2 * e) / TileMap.size) < 0) {
         TileMap.D = 0;
      }

      if ((TileMap.E = TileMap.D + TileMap.G) > TileMap.tmh) {
         TileMap.E = TileMap.tmh;
      }

      ChatTextField.gI().parentScreen = c;
      ChatTextField.gI().tfChat.b = GameCanvas.h - 35 - ChatTextField.gI().tfChat.height;
      ChatTextField.gI().a();
      if (GameCanvas.isTouch) {
         yTouchBar = e - 88;
         xC = d - 40;
         yC = 2;
         if (GameCanvas.w <= 240) {
            xC = d - 35;
            yC = 5;
         }

         xF = d - 55;
         yF = yTouchBar + 35;
         ev = d - 37;
         ew = yTouchBar - 1;
         if (GameCanvas.w >= 450) {
            ew -= 12;
            yHP -= 7;
            xF -= 10;
            yF -= 5;
            ev -= 10;
         }
      }

      p();
      em = GameCanvas.w > 200 ? 40 : 30;
      Panel var10000;
      boolean var10001;
      if (Rms.loadRMSInt("viewchat") == -1) {
         var10000 = GameCanvas.panel;
         var10001 = true;
      } else {
         var10000 = GameCanvas.panel;
         var10001 = Rms.loadRMSInt("viewchat") == 1;
      }

      var10000.at = var10001;
   }

   public static void p() {
      Skill[] var0 = null;
      xS = new int[(var0 = GameCanvas.isTouch ? onScreenSkill : keySkill).length];
      yS = new int[var0.length];
      wSkill = 30;
      if (GameCanvas.w <= 320) {
         ySkill = e - wSkill - 6;
         xSkill = f - var0.length * wSkill / 2 - 25;
      } else {
         wSkill = 40;
         xSkill = 10;
         ySkill = GameCanvas.h - wSkill + 7;
      }

      int var1;
      for(var1 = 0; var1 < xS.length; ++var1) {
         xS[var1] = var1 * wSkill;
         yS[var1] = ySkill;
         if (xS.length > 5 && var1 >= xS.length / 2) {
            xS[var1] = (var1 - xS.length / 2) * wSkill;
            yS[var1] = ySkill - 32;
         }
      }

      xHP = var0.length * wSkill;
      yHP = ySkill;
      if (GameCanvas.isTouch) {
         xSkill = 17;
         ySkill = GameCanvas.h - 40;
         if (gamePad.isSmallGamePad && isAnalog == 1) {
            xHP = var0.length * wSkill;
            yHP = ySkill;
         } else {
            xHP = GameCanvas.w - 45;
            yHP = GameCanvas.h - 45;
         }

         if (isAnalog != 0) {
            ev = xF = GameCanvas.w - 45;
            if (gamePad.d) {
               xSkill = gamePad.a + 20;
               wSkill = 35;
               xHP = xF - 45;
            } else if (gamePad.c) {
               xHP = xF - 45;
            }

            ew = (yF = GameCanvas.h - 45) - 45;
         }

         for(var1 = 0; var1 < xS.length; ++var1) {
            xS[var1] = var1 * wSkill;
            yS[var1] = ySkill;
            if (xS.length > 5 && var1 >= xS.length / 2) {
               xS[var1] = (var1 - xS.length / 2) * wSkill;
               yS[var1] = ySkill - 32;
            }
         }
      }

   }

   public void a(String var1, int var2, int var3) {
      ClanObject var4;
      (var4 = new ClanObject()).b = var3;
      var4.a = var2;
      this.startYesNoPopUp(var1, new Command(mResources.YES, 12002, var4), new Command(mResources.NO, 12003, var4));
   }

   private void E() {
      this.auto = 0;
      GameCanvas.clearKeyHold();
      MyVector var1;
      if (Char.myCharz().charFocus.charID >= 0 && Char.myCharz().charID >= 0 && (var1 = GameCanvas.panel.R).size() <= 0) {
         if (Char.myCharz().taskMaint != null && Char.myCharz().taskMaint.taskId > 1) {
            var1.addElement(new Command(mResources.cO, 11112, Char.myCharz().charFocus));
            var1.addElement(new Command(mResources.dK, 11113, Char.myCharz().charFocus));
         }

         if (Char.myCharz().clan != null && Char.myCharz().aj < 2 && Char.myCharz().charFocus.ah == -1) {
            var1.addElement(new Command(mResources.aL[4], 110391));
         }

         if (Char.myCharz().charFocus.statusMe != 14 && Char.myCharz().charFocus.statusMe != 5) {
            if (Char.myCharz().taskMaint != null && Char.myCharz().taskMaint.taskId >= 14) {
               var1.addElement(new Command(mResources.aL[0], 2003));
            }
         } else {
            Char.myCharz();
         }

         if (Char.myCharz().clan != null && Char.myCharz().clan.a == Char.myCharz().charFocus.ah && Char.myCharz().charFocus.statusMe != 14 && Char.myCharz().taskMaint != null && Char.myCharz().taskMaint.taskId >= 14) {
            var1.addElement(new Command(mResources.aL[1], 2004));
         }

         int var2 = Char.myCharz().nClass.b.length;

         for(int var3 = 0; var3 < var2; ++var3) {
            SkillTemplate var4 = Char.myCharz().nClass.b[var3];
            Skill var5;
            if ((var5 = Char.myCharz().getSkill(var4)) != null && var4.isBuffToPlayer() && var5.point > 0) {
               var1.addElement(new Command(var4.name, 12004, var5));
            }
         }
      }

   }

   public static boolean isMeCanAttackMob(Mob var0) {
      if (var0 == null) {
         return false;
      } else if (Char.myCharz().cTypePk == 5) {
         return true;
      } else if (Char.myCharz().I() && !var0.isMobMe) {
         return false;
      } else if (Char.myCharz().mobMe != null && var0.equals(Char.myCharz().mobMe)) {
         return false;
      } else {
         Char var1;
         if ((var1 = findCharInMap(var0.mobId)) == null) {
            return true;
         } else {
            return var1.cTypePk == 5 ? true : Char.myCharz().c(var1);
         }
      }
   }

   private boolean F() {
      if (Char.myCharz().myskill != null && (Char.myCharz().myskill.template.manaUseType != 1 && Char.myCharz().cMP < Char.myCharz().myskill.manaUse || Char.myCharz().myskill.template.manaUseType == 1 && (long)Char.myCharz().cMP < (long)Char.myCharz().cMPFull * (long)Char.myCharz().myskill.manaUse / 100L)) {
         info1.addInfo(mResources.bH, 0);
         this.auto = 0;
         return false;
      } else if (Char.myCharz().myskill == null || Char.myCharz().myskill.template.maxPoint > 0 && Char.myCharz().myskill.point == 0) {
         GameCanvas.startOKDlg(mResources.aS);
         return false;
      } else {
         return true;
      }
   }

   public void q() {
      GameCanvas.menu.showMenu = false;
      ChatTextField var1;
      (var1 = ChatTextField.gI()).tfChat.setText("");
      var1.isShow = false;
      ChatTextField.gI().center = null;
      this.dk = false;
      this.Z = 0;
      cv = 0;
      cu = 0;
      this.dj = -1;
      J = -1;
      this.Z = this.aa = 0;
      if (Char.myCharz().cHP > 0 && Char.myCharz().statusMe != 14 && Char.myCharz().statusMe != 5) {
         isHaveSelectSkill = true;
      } else {
         if (Char.myCharz().meDead) {
            this.eW = new Command(mResources.aW[0], 11038);
            super.center = this.eW;
            Char.myCharz().cHP = 0;
         }

         isHaveSelectSkill = false;
      }

      Scroll var2;
      (var2 = scrMain).a = 0;
      var2.b = 0;
      var2.c = 0;
      var2.d = 0;
      var2.e = 0;
      var2.f = 0;
      var2.g = 0;
      var2.h = 0;
      var2.k = 0;
      var2.l = 0;
      var2.i = 0;
      var2.j = 0;
   }

   public void keyPress(int var1) {
      super.keyPress(var1);
   }

   public void updateKey() {
      if (!Controller.isStopReadMessage && !Char.myCharz().isTeleport && !Char.myCharz().cY && !InfoDlg.b) {
         int var1;
         MyVector var2;
         int var4;
         int var5;
         int var7;
         int var8;
         char[] var10;
         if (GameCanvas.isTouch && !ChatTextField.gI().isShow && !GameCanvas.menu.showMenu && !this.L()) {
            label1121: {
               MainMod.gI().updateKeyTo();
               Boss.updateKey();
               MainMod.gI().onUpdateKeyGameScr();
               Cpu.gI().Click();
               mScreen.keyTouch = -1;
               if (GameCanvas.f) {
                  label1084: {
                     if (GameCanvas.isPointerHoldIn(0, 0, 60, 50) && GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                        MainMod.gI().toggleLock();
                        if (Char.myCharz().cmdMenu != null) {
                           Char.myCharz().cmdMenu.performAction();
                        }

                        Char.myCharz().currentMovePoint = null;
                        GameCanvas.clearAllPointerEvent();
                        this.ed = true;
                        this.ee = 5;
                        break label1121;
                     }

                     if (!TileMap.d() && GameCanvas.isPointerHoldIn(xC, yC, 34, 34)) {
                        mScreen.keyTouch = 15;
                        GameCanvas.ah = false;
                        this.aS = false;
                        ChatTextField.gI().strChat = mResources.bp;
                        if (GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                           ChatTextField.gI().startChat("");
                           SoundMn.gI();
                           Char.myCharz().currentMovePoint = null;
                           GameCanvas.clearAllPointerEvent();
                           break label1121;
                        }
                     }

                     if (Char.myCharz().cmdMenu != null && GameCanvas.isPointerHoldIn(Char.myCharz().cmdMenu.x - 17, Char.myCharz().cmdMenu.y - 17, 34, 34)) {
                        mScreen.keyTouch = 20;
                        GameCanvas.ah = false;
                        this.aS = false;
                        if (GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                           GameCanvas.clearAllPointerEvent();
                           Char.myCharz().cmdMenu.performAction();
                           break label1121;
                        }
                     }

                     if (isAnalog != 0 && Char.myCharz().statusMe != 14) {
                        if (GameCanvas.isPointerHoldIn(xF, yF, 40, 40)) {
                           mScreen.keyTouch = 5;
                           if (GameCanvas.isPointerJustRelease) {
                              GameCanvas.keyPressed[5] = true;
                              GameCanvas.isPointerJustRelease = false;
                              GameCanvas.ah = false;
                              GameCanvas.isPointerClick = false;
                           }
                        }

                        gamePad.a();
                        if (GameCanvas.isPointerHoldIn(ev, ew, 34, 34)) {
                           mScreen.keyTouch = 13;
                           GameCanvas.ah = false;
                           this.aS = false;
                           if (GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                              Char.myCharz().findNextFocusByKey();
                              GameCanvas.isPointerJustRelease = false;
                              GameCanvas.ah = false;
                              GameCanvas.isPointerClick = false;
                           }
                        }
                     }

                     if (isAnalog == 0) {
                        if (!GameCanvas.isPointerHoldIn(xHP, yHP, 40, 40)) {
                           break label1084;
                        }
                     } else if (!GameCanvas.isPointerHoldIn(xHP, yHP, 34, 34)) {
                        break label1084;
                     }

                     if (Char.myCharz().statusMe != 14 && this.mobCapcha == null) {
                        mScreen.keyTouch = 10;
                        GameCanvas.ah = false;
                        this.aS = false;
                        if (GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                           GameCanvas.keyPressed[10] = true;
                           GameCanvas.isPointerJustRelease = false;
                           GameCanvas.ah = false;
                           GameCanvas.isPointerClick = false;
                        }
                     }
                  }
               }

               if (this.mobCapcha != null) {
                  GameScr var3 = this;
                  if (!this.L()) {
                     for(var4 = 0; var4 < var3.strCapcha.length(); ++var4) {
                        var3.keyCapcha[var4] = -1;
                        if (GameCanvas.f) {
                           var5 = (GameCanvas.w - var3.strCapcha.length() * em) / 2;
                           var8 = var3.strCapcha.length() * em;
                           int var9 = GameCanvas.h - 40;
                           var1 = em;
                           if (GameCanvas.isPointerHoldIn(var5, var9, var8, var1)) {
                              var1 = (GameCanvas.o - var5) / em;
                              if (var4 == var1) {
                                 var3.keyCapcha[var4] = 1;
                              }

                              if (GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease && var4 == var1) {
                                 var10 = var3.keyInput.toCharArray();
                                 var2 = new MyVector("");

                                 for(var5 = 0; var5 < var10.length; ++var5) {
                                    var2.addElement(String.valueOf(var10[var5]));
                                 }

                                 var2.removeElementAt(0);
                                 var2.insertElementAt(String.valueOf(var3.strCapcha.charAt(var4)), var2.size());
                                 var3.keyInput = "";

                                 for(var5 = 0; var5 < var2.size(); ++var5) {
                                    var3.keyInput = var3.keyInput + ((String)var2.elementAt(var5)).toUpperCase();
                                 }

                                 Service.gI().mobCapcha(var3.strCapcha.charAt(var4));
                              }
                           }
                        }
                     }
                  }
               } else if (isHaveSelectSkill) {
                  if (this.isCharging()) {
                     break label1121;
                  }

                  this.ef = -1;
                  boolean var6 = false;
                  if (onScreenSkill.length > 5 && (GameCanvas.isPointerHoldIn(xSkill + xS[0] - wSkill / 2 + 12, yS[0] - wSkill / 2 + 12, 5 * wSkill, wSkill) || GameCanvas.isPointerHoldIn(xSkill + xS[5] - wSkill / 2 + 12, yS[5] - wSkill / 2 + 12, 5 * wSkill, wSkill))) {
                     var6 = true;
                  }

                  if (var6 || GameCanvas.isPointerHoldIn(xSkill + xS[0] - wSkill / 2 + 12, yS[0] - wSkill / 2 + 12, 5 * wSkill, wSkill) || !GameCanvas.f && GameCanvas.isPointerHoldIn(xSkill + xS[0] - wSkill / 2 + 12, yS[0] - wSkill / 2 + 12, wSkill, onScreenSkill.length * wSkill)) {
                     GameCanvas.ah = false;
                     this.aS = false;
                     var7 = (GameCanvas.s - (xSkill + xS[0] - wSkill / 2 + 12)) / wSkill;
                     if (var6 && GameCanvas.t < yS[0]) {
                        var7 += 5;
                     }

                     this.ef = var7;
                     if (GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                        GameCanvas.isPointerJustRelease = false;
                        GameCanvas.ah = false;
                        GameCanvas.isPointerClick = false;
                        this.eb = var7;
                        if (this.eb > onScreenSkill.length - 1) {
                           this.eb = onScreenSkill.length - 1;
                        }

                        Skill var12;
                        if ((var12 = onScreenSkill[this.eb]) != null) {
                           this.doSelectSkill(var12, true);
                        }
                     }
                  }
               }

               if (GameCanvas.isPointerJustRelease) {
                  if (GameCanvas.keyHold[1] || GameCanvas.keyHold[2] || GameCanvas.keyHold[3] || GameCanvas.keyHold[4] || GameCanvas.keyHold[6]) {
                     GameCanvas.isPointerJustRelease = false;
                  }

                  GameCanvas.keyHold[1] = false;
                  GameCanvas.keyHold[2] = false;
                  GameCanvas.keyHold[3] = false;
                  GameCanvas.keyHold[4] = false;
                  GameCanvas.keyHold[6] = false;
               }
            }
         }

         long var17 = System.currentTimeMillis();
         if (GameCanvas.keyPressed[2] || GameCanvas.keyPressed[4] || GameCanvas.keyPressed[6] || GameCanvas.keyPressed[1] || GameCanvas.keyPressed[3]) {
            this.auto = 0;
            isAutoPlay = false;
         }

         if (GameCanvas.keyPressed[5]) {
            if (this.auto == 0) {
               if (var17 - this.dP < 800L && (Char.myCharz().myskill == null || (Char.myCharz().myskill.template.manaUseType == 1 || Char.myCharz().cMP >= Char.myCharz().myskill.manaUse) && (Char.myCharz().myskill.template.manaUseType != 1 || (long)Char.myCharz().cMP >= (long)Char.myCharz().cMPFull * (long)Char.myCharz().myskill.manaUse / 100L)) && Char.myCharz().myskill != null && (Char.myCharz().myskill.template.maxPoint <= 0 || Char.myCharz().myskill.point != 0) && (Char.myCharz().mobFocus != null || Char.myCharz().charFocus != null && Char.myCharz().c(Char.myCharz().charFocus))) {
                  this.auto = 10;
                  GameCanvas.keyPressed[5] = false;
               }
            } else {
               this.auto = 0;
               GameCanvas.keyPressed[4] = GameCanvas.keyPressed[6] = false;
            }

            this.dP = var17;
         }

         label949: {
            if (GameCanvas.gameTick % 5 == 0 && this.auto > 0 && Char.myCharz().currentMovePoint == null) {
               if (Char.myCharz().myskill != null && (Char.myCharz().myskill.template.isUseAlone() || Char.myCharz().myskill.paintCanNotUseSkill)) {
                  break label949;
               }

               if (Char.myCharz().mobFocus != null && Char.myCharz().mobFocus.status != 1 && Char.myCharz().mobFocus.status != 0 && Char.myCharz().charFocus == null || Char.myCharz().charFocus != null && Char.myCharz().c(Char.myCharz().charFocus)) {
                  if (Char.myCharz().myskill.paintCanNotUseSkill) {
                     break label949;
                  }

                  this.a(false, true);
               }
            }

            if (this.auto > 1) {
               --this.auto;
            }
         }

         if (ChatPopup.currChatPopup != null) {
            Command var11 = ChatPopup.currChatPopup.j;
            if ((GameCanvas.keyPressed[5] || mScreen.a(var11)) && var11 != null) {
               GameCanvas.isPointerJustRelease = false;
               GameCanvas.keyPressed[5] = false;
               mScreen.keyTouch = -1;
               if (var11 != null) {
                  var11.performAction();
               }
            }
         } else if (!ChatTextField.gI().isShow) {
            if ((GameCanvas.keyPressed[12] || mScreen.a(GameCanvas.currentScreen.left)) && super.left != null) {
               GameCanvas.isPointerJustRelease = false;
               GameCanvas.isPointerClick = false;
               GameCanvas.keyPressed[12] = false;
               mScreen.keyTouch = -1;
               if (super.left != null) {
                  super.left.performAction();
               }
            }

            if ((GameCanvas.keyPressed[13] || mScreen.a(GameCanvas.currentScreen.right)) && super.right != null) {
               GameCanvas.isPointerJustRelease = false;
               GameCanvas.isPointerClick = false;
               GameCanvas.keyPressed[13] = false;
               mScreen.keyTouch = -1;
               if (super.right != null) {
                  super.right.performAction();
               }
            }

            if ((GameCanvas.keyPressed[5] || mScreen.a(GameCanvas.currentScreen.center)) && super.center != null) {
               GameCanvas.isPointerJustRelease = false;
               GameCanvas.keyPressed[5] = false;
               mScreen.keyTouch = -1;
               if (super.center != null) {
                  super.center.performAction();
               }
            }
         } else {
            if (ChatTextField.gI().d != null && (GameCanvas.keyPressed[12] || mScreen.a(ChatTextField.gI().d)) && ChatTextField.gI().d != null) {
               ChatTextField.gI().d.performAction();
            }

            if (ChatTextField.gI().e != null && (GameCanvas.keyPressed[13] || mScreen.a(ChatTextField.gI().e)) && ChatTextField.gI().e != null) {
               ChatTextField.gI().e.performAction();
            }

            if (ChatTextField.gI().center != null && (GameCanvas.keyPressed[5] || mScreen.a(ChatTextField.gI().center)) && ChatTextField.gI().center != null) {
               ChatTextField.gI().center.performAction();
            }
         }

         if (Char.myCharz().currentMovePoint != null) {
            for(var1 = 0; var1 < GameCanvas.keyPressed.length; ++var1) {
               if (GameCanvas.keyPressed[var1]) {
                  Char.myCharz().currentMovePoint = null;
                  break;
               }
            }
         }

         if (ChatTextField.gI().isShow && GameCanvas.keyAsciiPress != 0) {
            ChatTextField.gI().keyPressed(GameCanvas.keyAsciiPress);
            GameCanvas.keyAsciiPress = 0;
         } else if (!GameCanvas.menu.showMenu && !Char.isLockKey) {
            if (GameCanvas.keyPressed[10]) {
               GameCanvas.keyPressed[10] = false;
               this.doUseHP();
               GameCanvas.clearKeyPressed();
            }

            if (GameCanvas.keyPressed[11] && this.mobCapcha == null) {
               if (this.popUpYesNo != null) {
                  this.popUpYesNo.a.performAction();
               } else if (info2.b.info != null && info2.b.info.charInfo != null) {
                  GameCanvas.panel.l();
                  GameCanvas.panel.show();
               }

               GameCanvas.keyPressed[11] = false;
               GameCanvas.clearKeyPressed();
            }

            if (GameCanvas.keyAsciiPress != 0 && TField.g && GameCanvas.keyAsciiPress == 32) {
               this.doUseHP();
               GameCanvas.keyAsciiPress = 0;
               GameCanvas.clearKeyPressed();
            }

            if (GameCanvas.keyAsciiPress != 0 && this.mobCapcha == null && TField.g && GameCanvas.keyAsciiPress == 121) {
               if (this.popUpYesNo != null) {
                  this.popUpYesNo.a.performAction();
                  GameCanvas.keyAsciiPress = 0;
                  GameCanvas.clearKeyPressed();
               } else if (info2.b.info != null && info2.b.info.charInfo != null) {
                  GameCanvas.panel.l();
                  GameCanvas.panel.show();
                  GameCanvas.keyAsciiPress = 0;
                  GameCanvas.clearKeyPressed();
               }
            }

            boolean var14;
            if (GameCanvas.keyPressed[10] && this.mobCapcha == null) {
               GameCanvas.keyPressed[10] = false;
               var14 = true;
               info2.g = 10;
               GameCanvas.clearKeyPressed();
            }

            int var15;
            if (!gamePad.b() && isAnalog != 1) {
               Char.myCharz().cmtoChar = true;
               if (GameCanvas.ah) {
                  GameCanvas.ah = false;
                  this.aS = true;
                  this.dI = 0;
                  this.dE = this.dG = GameCanvas.o;
                  this.dF = this.dH = GameCanvas.p;
               }

               if (this.aS) {
                  var15 = GameCanvas.o - this.dE;
                  var7 = GameCanvas.p - this.dF;
                  if (!this.dD && (Res.g(GameCanvas.o - this.dG) > 15 || Res.g(GameCanvas.p - this.dH) > 15)) {
                     this.dD = true;
                  }

                  this.dE = GameCanvas.o;
                  this.dF = GameCanvas.p;
                  ++this.dI;
                  if (this.dD) {
                     Char.myCharz().cmtoChar = false;
                     cmx -= var15;
                     cmy -= var7;
                     int var13;
                     if (cmx < 24 && (var13 = (24 - cmx) / 3) != 0) {
                        cmx += var15 - var15 / var13;
                     }

                     if (cmx < 24) {
                        cmx = 24;
                     }

                     if (cmx > cmxLim && (var13 = (cmx - cmxLim) / 3) != 0) {
                        cmx += var15 - var15 / var13;
                     }

                     if (cmx > cmxLim) {
                        cmx = cmxLim;
                     }

                     if (cmy < 0 && (var13 = (0 - cmy) / 3) != 0) {
                        cmy += var7 - var7 / var13;
                     }

                     if (cmy < 0) {
                        cmy = 0;
                     }

                     if (cmy > cmyLim) {
                        cmy = cmyLim;
                     }

                     cmtoX = cmx;
                     cmtoY = cmy;
                  }
               }

               if (this.aS && GameCanvas.isPointerJustRelease) {
                  this.aS = false;
                  this.dD = false;
                  if (Res.g(GameCanvas.o - this.dG) > 15 || Res.g(GameCanvas.p - this.dH) > 15) {
                     GameCanvas.isPointerJustRelease = false;
                  }
               }
            }

            if (!Char.myCharz().isFlyAndCharge && !this.isCharging()) {
               if (this.popUpYesNo != null && this.popUpYesNo.a != null && this.popUpYesNo.a.isPointerPressInside()) {
                  this.popUpYesNo.a.performAction();
               } else {
                  boolean var10000;
                  label838: {
                     if (this.mobCapcha != null) {
                        var15 = (GameCanvas.w - 5 * em) / 2;
                        var4 = 5 * em;
                        var5 = GameCanvas.h - 40;
                        var8 = em;
                        if (GameCanvas.isPointerHoldIn(var15, var5, var4, var8)) {
                           var10000 = true;
                           break label838;
                        }
                     }

                     var10000 = false;
                  }

                  if (!var10000) {
                     var17 = System.currentTimeMillis();
                     if (this.aT != 0L) {
                        this.aT = 0L;
                        GameCanvas.ah = false;
                        if (!this.dJ) {
                           var15 = GameCanvas.o + this.dN;
                           var4 = GameCanvas.p + this.dO;
                           if (!this.g(var15, var4) && !this.f(var15, var4)) {
                              this.h(var15, var4);
                           }

                           GameCanvas.isPointerJustRelease = false;
                           this.cg = true;
                           this.ch = mSystem.currentTimeMillis();
                        }
                     }

                     if (this.cg) {
                        this.ci = mSystem.currentTimeMillis();
                        if (this.ci - this.ch < 300L && GameCanvas.isPointerJustRelease) {
                           label1191: {
                              this.cg = false;
                              var15 = GameCanvas.o + this.dN;
                              var4 = GameCanvas.p + this.dO;
                              Char.myCharz();
                              IMapObject var20;
                              if ((var20 = this.e(var15, var4)) != null) {
                                 if (!(var20 instanceof Mob) || isMeCanAttackMob((Mob)var20)) {
                                    if (this.checkClickToBotton(var20) || !var20.equals(Char.myCharz().npcFocus) && this.mobCapcha != null) {
                                       break label1191;
                                    }

                                    Char var22;
                                    if ((!Char.myCharz().I() || Char.myCharz().charFocus == null || var20.equals(Char.myCharz().charFocus) || var20.equals(Char.myCharz().charFocus.mobMe) || !(var20 instanceof Char) || (var22 = (Char)var20).cTypePk == 5 || var22.I()) && (TileMap.mapID != 51 || !var20.equals(Char.myCharz().npcFocus))) {
                                       this.doDoubleClickToObj(var20);
                                       break label1191;
                                    }
                                 }
                              } else if (this.g(var15, var4) || this.f(var15, var4)) {
                                 break label1191;
                              }

                              this.h(var15, var4);
                           }
                        }
                     }

                     if (GameCanvas.isPointerJustRelease) {
                        boolean var10001;
                        label1164: {
                           var15 = GameCanvas.o + cmx;
                           var4 = GameCanvas.p + cmy;
                           Char.myCharz();
                           IMapObject var18;
                           if ((var18 = this.e(var15, var4)) != null) {
                              Char var21;
                              if (Char.myCharz().I() && Char.myCharz().charFocus != null && !var18.equals(Char.myCharz().charFocus) && !var18.equals(Char.myCharz().charFocus.mobMe) && var18 instanceof Char && (var21 = (Char)var18).cTypePk != 5 && !var21.I()) {
                                 this.h(var15, var4);
                              } else {
                                 if (Char.myCharz().mobFocus == var18 || Char.myCharz().itemFocus == var18) {
                                    this.doDoubleClickToObj(var18);
                                    var10001 = true;
                                    break label1164;
                                 }

                                 if (TileMap.mapID == 51 && var18.equals(Char.myCharz().npcFocus)) {
                                    this.h(var15, var4);
                                 } else {
                                    if (Char.myCharz().skillPaint != null || Char.myCharz().arr != null || Char.myCharz().dart != null || Char.myCharz().D() != null) {
                                       var10001 = false;
                                       break label1164;
                                    }

                                    Char.myCharz().focusManualTo(var18);
                                    var18.stopMoving();
                                 }
                              }
                           }

                           var10001 = false;
                        }

                        this.dJ = var10001;
                        this.aT = var17;
                        this.dN = cmx;
                        this.dO = cmy;
                        GameCanvas.isPointerJustRelease = false;
                     }
                  }
               }
            }

            if (Char.myCharz().cmdMenu != null && Char.myCharz().cmdMenu.isPointerPressInside()) {
               Char.myCharz().cmdMenu.performAction();
            }

            if (Char.myCharz().skillPaint == null) {
               if (Char.myCharz().statusMe == 1) {
                  if (GameCanvas.keyPressed[5]) {
                     GameCanvas.keyPressed[5] = false;
                     this.a(false, false);
                  } else if (GameCanvas.keyHold[2]) {
                     if (!Char.myCharz().isLockMove) {
                        var14 = false;
                        if (Char.myCharz().cx - Char.myCharz().cxSend != 0 || Char.myCharz().cy - Char.myCharz().cySend != 0) {
                           Service.gI().charMove();
                        }

                        Char.myCharz().cvy = -10;
                        Char.myCharz().cvx = 0;
                        Char.myCharz().statusMe = 3;
                        Char.myCharz().cp1 = 0;
                     }
                  } else if (GameCanvas.keyHold[4]) {
                     isAutoPlay = false;
                     Char.myCharz().ar = false;
                     if (Char.myCharz().cdir == 1) {
                        Char.myCharz().cdir = -1;
                     } else if (!Char.myCharz().isLockMove) {
                        if (Char.myCharz().cx - Char.myCharz().cxSend != 0) {
                           Service.gI().charMove();
                        }

                        Char.myCharz().statusMe = 2;
                        Char.myCharz().cvx = -Char.myCharz().cspeed;
                     }

                     Char.myCharz().holder = false;
                  } else if (GameCanvas.keyHold[6]) {
                     isAutoPlay = false;
                     Char.myCharz().ar = false;
                     if (Char.myCharz().cdir == -1) {
                        Char.myCharz().cdir = 1;
                     } else if (!Char.myCharz().isLockMove) {
                        if (Char.myCharz().cx - Char.myCharz().cxSend != 0) {
                           Service.gI().charMove();
                        }

                        Char.myCharz().statusMe = 2;
                        Char.myCharz().cvx = Char.myCharz().cspeed;
                     }

                     Char.myCharz().holder = false;
                  }
               } else if (Char.myCharz().statusMe == 2) {
                  if (GameCanvas.keyPressed[5]) {
                     GameCanvas.keyPressed[5] = false;
                     this.a(false, true);
                  } else if (!GameCanvas.keyHold[2]) {
                     Char var23;
                     int var24;
                     if (GameCanvas.keyHold[4]) {
                        isAutoPlay = false;
                        if (Char.myCharz().cdir == 1) {
                           Char.myCharz().cdir = -1;
                        } else {
                           var23 = Char.myCharz();
                           var24 = -Char.myCharz().cspeed;
                           Char.myCharz();
                           var23.cvx = var24;
                        }
                     } else if (GameCanvas.keyHold[6]) {
                        isAutoPlay = false;
                        if (Char.myCharz().cdir == -1) {
                           Char.myCharz().cdir = 1;
                        } else {
                           var23 = Char.myCharz();
                           var24 = Char.myCharz().cspeed;
                           Char.myCharz();
                           var23.cvx = var24;
                        }
                     }
                  } else {
                     if (Char.myCharz().cx - Char.myCharz().cxSend != 0 || Char.myCharz().cy - Char.myCharz().cySend != 0) {
                        Service.gI().charMove();
                     }

                     Char.myCharz().cvy = -10;
                     Char.myCharz().statusMe = 3;
                     Char.myCharz().cp1 = 0;
                  }
               } else if (Char.myCharz().statusMe == 3) {
                  isAutoPlay = false;
                  if (GameCanvas.keyPressed[5]) {
                     GameCanvas.keyPressed[5] = false;
                     this.a(false, true);
                  }

                  if (!GameCanvas.keyHold[4] && (!GameCanvas.keyHold[1] || this.mobCapcha != null)) {
                     if (GameCanvas.keyHold[6] || GameCanvas.keyHold[3] && this.mobCapcha == null) {
                        if (Char.myCharz().cdir == -1) {
                           Char.myCharz().cdir = 1;
                        } else {
                           Char.myCharz().cvx = Char.myCharz().cspeed;
                        }
                     }
                  } else if (Char.myCharz().cdir == 1) {
                     Char.myCharz().cdir = -1;
                  } else {
                     Char.myCharz().cvx = -Char.myCharz().cspeed;
                  }

                  if ((GameCanvas.keyHold[2] || (GameCanvas.keyHold[1] || GameCanvas.keyHold[3]) && this.mobCapcha == null) && Char.myCharz().ao && Char.myCharz().cMP > 0 && Char.myCharz().cp1 < 8 && Char.myCharz().cvy > -4) {
                     ++Char.myCharz().cp1;
                     Char.myCharz().cvy = -7;
                  }
               } else if (Char.myCharz().statusMe == 4) {
                  if (GameCanvas.keyPressed[5]) {
                     GameCanvas.keyPressed[5] = false;
                     this.a(false, true);
                  }

                  if (GameCanvas.keyHold[2] && Char.myCharz().cMP > 0 && Char.myCharz().ao) {
                     isAutoPlay = false;
                     if ((Char.myCharz().cx - Char.myCharz().cxSend != 0 || Char.myCharz().cy - Char.myCharz().cySend != 0) && (Res.g(Char.myCharz().cx - Char.myCharz().cxSend) > 96 || Res.g(Char.myCharz().cy - Char.myCharz().cySend) > 24)) {
                        Service.gI().charMove();
                     }

                     Char.myCharz().cvy = -10;
                     Char.myCharz().statusMe = 3;
                     Char.myCharz().cp1 = 0;
                  }

                  if (GameCanvas.keyHold[4]) {
                     isAutoPlay = false;
                     if (Char.myCharz().cdir == 1) {
                        Char.myCharz().cdir = -1;
                     } else {
                        ++Char.myCharz().cp1;
                        Char.myCharz().cvx = -Char.myCharz().cspeed;
                        if (Char.myCharz().cp1 > 5 && Char.myCharz().cvy > 6) {
                           Char.myCharz().statusMe = 10;
                           Char.myCharz().cp1 = 0;
                           Char.myCharz().cvy = 0;
                        }
                     }
                  } else if (GameCanvas.keyHold[6]) {
                     isAutoPlay = false;
                     if (Char.myCharz().cdir == -1) {
                        Char.myCharz().cdir = 1;
                     } else {
                        ++Char.myCharz().cp1;
                        Char.myCharz().cvx = Char.myCharz().cspeed;
                        if (Char.myCharz().cp1 > 5 && Char.myCharz().cvy > 6) {
                           Char.myCharz().statusMe = 10;
                           Char.myCharz().cp1 = 0;
                           Char.myCharz().cvy = 0;
                        }
                     }
                  }
               } else if (Char.myCharz().statusMe == 10) {
                  if (GameCanvas.keyPressed[5]) {
                     GameCanvas.keyPressed[5] = false;
                     this.a(false, true);
                  }

                  if (Char.myCharz().ao && Char.myCharz().cMP > 0) {
                     if (!GameCanvas.keyHold[2]) {
                        if (GameCanvas.keyHold[4]) {
                           isAutoPlay = false;
                           if (Char.myCharz().cdir == 1) {
                              Char.myCharz().cdir = -1;
                           } else {
                              Char.myCharz().cvx = -(Char.myCharz().cspeed + 1);
                           }
                        } else if (GameCanvas.keyHold[6]) {
                           if (Char.myCharz().cdir == -1) {
                              Char.myCharz().cdir = 1;
                           } else {
                              Char.myCharz().cvx = Char.myCharz().cspeed + 1;
                           }
                        }
                     } else {
                        isAutoPlay = false;
                        if ((Char.myCharz().cx - Char.myCharz().cxSend != 0 || Char.myCharz().cy - Char.myCharz().cySend != 0) && (Res.g(Char.myCharz().cx - Char.myCharz().cxSend) > 96 || Res.g(Char.myCharz().cy - Char.myCharz().cySend) > 24)) {
                           Service.gI().charMove();
                        }

                        Char.myCharz().cvy = -10;
                        Char.myCharz().statusMe = 3;
                        Char.myCharz().cp1 = 0;
                     }
                  }
               } else if (Char.myCharz().statusMe == 7) {
                  if (GameCanvas.keyPressed[5]) {
                     GameCanvas.keyPressed[5] = false;
                  }

                  if (GameCanvas.keyHold[4]) {
                     isAutoPlay = false;
                     if (Char.myCharz().cdir == 1) {
                        Char.myCharz().cdir = -1;
                     } else {
                        Char.myCharz().cvx = -Char.myCharz().cspeed + 2;
                     }
                  } else if (GameCanvas.keyHold[6]) {
                     isAutoPlay = false;
                     if (Char.myCharz().cdir == -1) {
                        Char.myCharz().cdir = 1;
                     } else {
                        Char.myCharz().cvx = Char.myCharz().cspeed - 2;
                     }
                  }
               }

               if (GameCanvas.keyPressed[8] && GameCanvas.keyAsciiPress != 56) {
                  GameCanvas.keyPressed[8] = false;
                  Char.myCharz().bQ = 0;
               }

               if (GameCanvas.keyPressed[10]) {
                  GameCanvas.keyPressed[10] = false;
                  this.doUseHP();
               }

               if (GameCanvas.keyAsciiPress != 0) {
                  if (this.mobCapcha == null) {
                     if (TField.g) {
                        if (GameCanvas.keyAsciiPress == 113) {
                           if (keySkill[0] != null) {
                              this.doSelectSkill(keySkill[0], true);
                           }
                        } else if (GameCanvas.keyAsciiPress == 119) {
                           if (keySkill[1] != null) {
                              this.doSelectSkill(keySkill[1], true);
                           }
                        } else if (GameCanvas.keyAsciiPress == 101) {
                           if (keySkill[2] != null) {
                              this.doSelectSkill(keySkill[2], true);
                           }
                        } else if (GameCanvas.keyAsciiPress == 114) {
                           if (keySkill[3] != null) {
                              this.doSelectSkill(keySkill[3], true);
                           }
                        } else if (GameCanvas.keyAsciiPress == 116) {
                           if (keySkill[4] != null) {
                              this.doSelectSkill(keySkill[4], true);
                           }
                        } else if (GameCanvas.keyAsciiPress != 50 && GameCanvas.keyAsciiPress != 53) {
                           ChatTextField.gI().startChat(GameCanvas.keyAsciiPress, this, "");
                        }
                     } else if (!GameCanvas.c) {
                        ChatTextField.gI().startChat(GameCanvas.keyAsciiPress, this, "");
                     } else if (GameCanvas.keyAsciiPress == 55) {
                        if (keySkill[0] != null) {
                           this.doSelectSkill(keySkill[0], true);
                        }
                     } else if (GameCanvas.keyAsciiPress == 56) {
                        if (keySkill[1] != null) {
                           this.doSelectSkill(keySkill[1], true);
                        }
                     } else if (GameCanvas.keyAsciiPress == 57) {
                        if (keySkill[2] != null) {
                           this.doSelectSkill(keySkill[2], true);
                        }
                     } else if (GameCanvas.keyAsciiPress == 49) {
                        if (keySkill[3] != null) {
                           this.doSelectSkill(keySkill[3], true);
                        }
                     } else if (GameCanvas.keyAsciiPress == 51) {
                        if (keySkill[4] != null) {
                           this.doSelectSkill(keySkill[4], true);
                        }
                     } else if (GameCanvas.keyAsciiPress == 48) {
                        ChatTextField.gI().startChat("");
                     } else if (!MainMod.gI().keyboard(GameCanvas.keyAsciiPress)) {
                     }
                  } else {
                     var10 = this.keyInput.toCharArray();
                     var2 = new MyVector("");

                     for(var15 = 0; var15 < var10.length; ++var15) {
                        var2.addElement(String.valueOf(var10[var15]));
                     }

                     var2.removeElementAt(0);
                     String var16;
                     if ((var16 = String.valueOf((char)GameCanvas.keyAsciiPress)).equals("") || var16 == null || var16.equals("\n")) {
                        var16 = "-";
                     }

                     var2.insertElementAt(var16, var2.size());
                     this.keyInput = "";

                     for(var1 = 0; var1 < var2.size(); ++var1) {
                        this.keyInput = this.keyInput + ((String)var2.elementAt(var1)).toUpperCase();
                     }

                     Service.gI().mobCapcha((char)GameCanvas.keyAsciiPress);
                  }

                  GameCanvas.keyAsciiPress = 0;
               }

               GameCanvas.clearKeyPressed();
            }
         }
      }

   }

   private IMapObject e(int var1, int var2) {
      IMapObject var3 = null;
      int var4 = 0;
      MyVector[] var5 = new MyVector[]{vMob, vNpc, vItemMap, vCharInMap};

      for(int var6 = 0; var6 < var5.length; ++var6) {
         for(int var7 = 0; var7 < var5[var6].size(); ++var7) {
            IMapObject var8;
            Mob var9;
            if (!(var8 = (IMapObject)var5[var6].elementAt(var7)).isInvisible() && (!(var8 instanceof Mob) || !(var9 = (Mob)var8).isMobMe || !var9.equals(Char.myCharz().mobMe))) {
               int var13 = var8.getX();
               int var10 = var8.getY();
               int var11 = var8.getW();
               int var12 = var8.getH();
               if (a(var1, var2, var13 - var11 / 2 - 30, var10 - var12 - 30, var11 + 60, var12 + 60)) {
                  if (var3 == null) {
                     var3 = var8;
                     var4 = Res.g(var1 - var13) + Res.g(var2 - var10);
                     if (var6 == 1) {
                        return var8;
                     }
                  } else if ((var13 = Res.g(var1 - var13) + Res.g(var2 - var10)) < var4) {
                     var3 = var8;
                     var4 = var13;
                  }
               }
            }
         }
      }

      return var3;
   }

   private static boolean a(int var0, int var1, int var2, int var3, int var4, int var5) {
      return var0 >= var2 && var0 <= var2 + var4 && var1 >= var3 && var1 <= var3 + var5;
   }

   private boolean checkClickToBotton(IMapObject var1) {
      if (var1 == null) {
         return false;
      } else {
         int var3 = var1.getY();
         int var2 = Char.myCharz().cy;
         if (var3 < var2) {
            while(var3 < var2) {
               var2 -= 5;
               if (TileMap.tileTypeAt(Char.myCharz().cx, var2, 8192)) {
                  this.auto = 0;
                  Char.myCharz();
                  Char.myCharz().currentMovePoint = null;
                  return true;
               }
            }
         }

         return false;
      }
   }

   public void doDoubleClickToObj(IMapObject var1) {
      if ((var1.equals(Char.myCharz().npcFocus) || this.mobCapcha == null) && !this.checkClickToBotton(var1)) {
         boolean var2 = false;
         if (var1 != null && this.ep <= 0) {
            this.ep = 10;
            int var4 = var1.getX();
            byte var5;
            if ((var4 = Res.g(Char.myCharz().cx - var4)) <= 80) {
               var5 = 1;
            } else if (var4 > 80 && var4 <= 200) {
               var5 = 2;
            } else if (var4 > 200 && var4 <= 400) {
               var5 = 3;
            } else {
               var5 = 4;
            }

            if (var1.equals(Char.myCharz().mobFocus) || var1.equals(Char.myCharz().charFocus) && Char.myCharz().c(Char.myCharz().charFocus)) {
               ServerEffect.addServerEffect(135, var1.getX(), var1.getY(), var5);
            } else if (var1.equals(Char.myCharz().npcFocus) || var1.equals(Char.myCharz().itemFocus) || var1.equals(Char.myCharz().charFocus)) {
               ServerEffect.addServerEffect(136, var1.getX(), var1.getY(), var5);
            }
         }

         Char.myCharz();
         Char.myCharz().currentMovePoint = null;
         Char.myCharz().cvx = Char.myCharz().cvy = 0;
         var1.stopMoving();
         this.auto = 10;
         this.a(false, true);
         this.dL = var1.getX();
         this.dM = var1.getY();
         this.dK = false;
         this.aU = true;
      }

   }

   private boolean f(int var1, int var2) {
      if (this.equals(info2) && gI().popUpYesNo != null) {
         return false;
      } else {
         if (info2.b.info != null && info2.b.info.charInfo != null) {
            int var3 = Res.g(info2.cmx) + info2.b.g - 40;
            int var4 = Res.g(info2.cmy) + info2.b.h;
            if (a(var1 - cmx, var2 - cmy, var3, var4, 200, info2.b.j)) {
               boolean var5 = true;
               info2.g = 10;
               return true;
            }
         }

         return false;
      }
   }

   private boolean g(int var1, int var2) {
      for(int var3 = 0; var3 < PopUp.vPopups.size(); ++var3) {
         PopUp var4 = (PopUp)PopUp.vPopups.elementAt(var3);
         if (a(var1, var2, var4.cx, var4.cy, var4.cw, var4.ch)) {
            if (var4.cy <= 24 && TileMap.isInAirMap() && Char.myCharz().cTypePk != 0) {
               return false;
            }

            if (var4.isPaint) {
               var4.a(10);
               return true;
            }
         }
      }

      return false;
   }

   private void h(int var1, int var2) {
      if (!gamePad.c()) {
         Char.myCharz();
         if (var1 < TileMap.pxw && var1 > TileMap.pxw - 32) {
            Char.myCharz().currentMovePoint = new MovePoint(TileMap.pxw, var2);
         } else if (var1 < 32 && var1 > 0) {
            Char.myCharz().currentMovePoint = new MovePoint(0, var2);
         } else {
            this.dL = var1;
            this.dM = var2;
            this.dK = false;
            Char.myCharz().bQ = 0;
            var1 = Char.myCharz().ao && Char.myCharz().cMP > 0 ? 0 : 1000;
            if (this.dM <= Char.myCharz().cy || Res.g(this.dL - Char.myCharz().cx) >= 12) {
               for(var2 = 0; var2 < var1 + 60 && this.dM + var2 < TileMap.pxh - 24; var2 += 24) {
                  if (TileMap.tileTypeAt(this.dL, this.dM + var2, 2)) {
                     this.dM = TileMap.e(this.dM + var2);
                     this.dK = true;
                     break;
                  }
               }

               for(var2 = 0; var2 < var1 + 40; var2 += 24) {
                  if (TileMap.tileTypeAt(this.dL, this.dM - var2, 2)) {
                     this.dM = TileMap.e(this.dM - var2);
                     this.dK = true;
                     break;
                  }
               }

               this.aU = true;
               Char.myCharz().bQ = 0;
               if (!this.dK && this.dM < Char.myCharz().cy - 50) {
                  Char.myCharz().bQ = 20;
               }

               this.auto = 0;
               if (Char.myCharz().holder) {
                  Char.myCharz().P();
               }

               Char.myCharz().currentMovePoint = new MovePoint(this.dL, this.dM);
               Char.myCharz().cdir = Char.myCharz().cx - Char.myCharz().currentMovePoint.xEnd > 0 ? -1 : 1;
               Char.myCharz().endMovePointCommand = null;
               isAutoPlay = false;
            }
         }
      }

   }

   public void doUseHP() {
      long var1;
      if (!Char.myCharz().cP && !Char.myCharz().blindEff && Char.myCharz().holdEffID <= 0 && (var1 = System.currentTimeMillis()) - this.dQ >= 10000L) {
         if (!Char.myCharz().M()) {
            info1.addInfo(mResources.aT, 0);
         } else {
            ServerEffect.addServerEffect(11, (Char)Char.myCharz(), 5);
            ServerEffect.addServerEffect(104, (Char)Char.myCharz(), 4);
            this.dQ = var1;
            SoundMn.gI();
         }
      }

   }

   public void b(int var1, int var2) {
      if (!this.dS) {
         SoundMn.gI();
         Res.outz("ACTIVE SUPER POWER");
         this.dS = true;
         this.dT = 0;
         this.dW = 0;
         this.dU = var1 - cmx;
         this.dV = var2 - cmy;
      }

   }

   public void activeRongThanEff(boolean var1) {
      this.bc = true;
      this.aZ = true;
      this.dX = true;
      if (var1) {
         EffecMn.addEff(new Effect(20, Char.myCharz().cx, Char.myCharz().cy - 77, 2, 8, 1));
      }

   }

   public void hideRongThanEff() {
      this.bc = false;
      this.aZ = true;
      this.dX = false;
   }

   public void doiMauTroi() {
      this.isRongThanXuatHien = true;
      this.bd = mGraphics.blendColor(0.4F, 0, GameCanvas.ad[GameCanvas.ad.length - 1]);
   }

   public void c(int var1, int var2) {
      Res.outz("VE RONG THAN O VI TRI x= " + var1 + " y=" + var2);
      this.doiMauTroi();
      EffecMn.addEff(new Effect(this.isRongNamek ? 25 : 17, var1, var2 - 77, 2, -1, 1));
   }

   private void a(boolean var1, boolean var2) {
      if (Char.myCharz().charFocus != null && Char.myCharz().charFocus.cy >= Char.myCharz().cy + 48 && TileMap.tileTypeAt(Char.myCharz().cx, Char.myCharz().cy, 2)) {
         this.auto = 0;
         Char.myCharz().currentMovePoint = null;
         Char.isLockKey = false;
         Char.myCharz().isLockMove = false;
      } else {
         Res.outz("do fire");
         ++dY;
         Waypoint var6 = Char.myCharz().i();
         Waypoint var3 = Char.myCharz().j();
         if (!var2 && var6 != null && (Char.myCharz().mobFocus == null || Char.myCharz().mobFocus != null && Char.myCharz().mobFocus.templateId == 0)) {
            var6.popup.command.performAction();
         } else if (!var2 && var3 != null && (Char.myCharz().mobFocus == null || Char.myCharz().mobFocus != null && Char.myCharz().mobFocus.templateId == 0)) {
            var3.popup.command.performAction();
         } else if ((TileMap.mapID != 51 || Char.myCharz().npcFocus == null) && Char.myCharz().statusMe != 14) {
            Char.myCharz().cvx = Char.myCharz().cvy = 0;
            if (Char.myCharz().w() && Char.myCharz().O()) {
               if (this.F()) {
                  Char.myCharz();
                  Char.myCharz();
                  Char.A();
               }
            } else {
               boolean var10000;
               if (this.checkClickToBotton(Char.myCharz().charFocus)) {
                  var10000 = false;
               } else if (this.checkClickToBotton(Char.myCharz().mobFocus)) {
                  var10000 = false;
               } else if (this.checkClickToBotton(Char.myCharz().npcFocus)) {
                  var10000 = false;
               } else if (ChatTextField.gI().isShow) {
                  var10000 = false;
               } else {
                  label427: {
                     if (!InfoDlg.b) {
                        Char.myCharz();
                        if (!Char.isLockKey) {
                           if (Char.myCharz().myskill != null && Char.myCharz().myskill.template.id == 6 && Char.myCharz().itemFocus != null) {
                              this.H();
                              var10000 = false;
                           } else if (Char.myCharz().myskill != null && Char.myCharz().myskill.template.type == 2 && Char.myCharz().npcFocus == null && Char.myCharz().myskill.template.id != 6) {
                              var10000 = this.F();
                           } else if (Char.myCharz().skillPaint != null || Char.myCharz().mobFocus == null && Char.myCharz().npcFocus == null && Char.myCharz().charFocus == null && Char.myCharz().itemFocus == null) {
                              var10000 = false;
                           } else {
                              int var8;
                              int var9;
                              int var10;
                              boolean var11;
                              byte var12;
                              int var5;
                              if (Char.myCharz().mobFocus != null) {
                                 if (Char.myCharz().mobFocus.isBigBoss() && Char.myCharz().mobFocus.status == 4) {
                                    Char.myCharz().mobFocus = null;
                                    Char.myCharz().currentMovePoint = null;
                                 }

                                 isAutoPlay = true;
                                 if (!isMeCanAttackMob(Char.myCharz().mobFocus)) {
                                    var10000 = false;
                                    break label427;
                                 }

                                 if (this.mobCapcha != null) {
                                    var10000 = false;
                                    break label427;
                                 }

                                 if (Char.myCharz().myskill == null) {
                                    var10000 = false;
                                    break label427;
                                 }

                                 if (Char.myCharz().w()) {
                                    var10000 = false;
                                    break label427;
                                 }

                                 var8 = -1;
                                 var10 = Res.g(Char.myCharz().cx - cmx) * mGraphics.zoomLevel;
                                 if (Char.myCharz().charFocus != null) {
                                    var8 = Res.g(Char.myCharz().cx - Char.myCharz().charFocus.cx) * mGraphics.zoomLevel;
                                 } else if (Char.myCharz().mobFocus != null) {
                                    var8 = Res.g(Char.myCharz().cx - Char.myCharz().mobFocus.x) * mGraphics.zoomLevel;
                                 }

                                 if (Char.myCharz().mobFocus.status == 1 || Char.myCharz().mobFocus.status == 0 || Char.myCharz().myskill.template.type == 4 || var8 == -1 || var8 > var10) {
                                    if (Char.myCharz().myskill.template.type == 4) {
                                       if (Char.myCharz().mobFocus.x < Char.myCharz().cx) {
                                          Char.myCharz().cdir = -1;
                                       } else {
                                          Char.myCharz().cdir = 1;
                                       }

                                       this.doSelectSkill(Char.myCharz().myskill, true);
                                    }

                                    var10000 = false;
                                    break label427;
                                 }

                                 if (!this.F()) {
                                    var10000 = false;
                                    break label427;
                                 }

                                 if (Char.myCharz().cx < Char.myCharz().mobFocus.getX()) {
                                    Char.myCharz().cdir = 1;
                                 } else {
                                    Char.myCharz().cdir = -1;
                                 }

                                 var9 = Math.abs(Char.myCharz().cx - Char.myCharz().mobFocus.getX());
                                 var10 = Math.abs(Char.myCharz().cy - Char.myCharz().mobFocus.getY());
                                 Char.myCharz().cvx = 0;
                                 if (var9 > Char.myCharz().myskill.dx || var10 > Char.myCharz().myskill.dy) {
                                    boolean var13 = false;
                                    if (Char.myCharz().mobFocus instanceof BigBoss || Char.myCharz().mobFocus instanceof BigBoss2) {
                                       var13 = true;
                                    }

                                    var8 = (Char.myCharz().myskill.dx - (var13 ? 50 : 20)) * (Char.myCharz().cx > Char.myCharz().mobFocus.getX() ? 1 : -1);
                                    if (var9 <= Char.myCharz().myskill.dx) {
                                       var8 = 0;
                                    }

                                    Char.myCharz().currentMovePoint = new MovePoint(Char.myCharz().mobFocus.getX() + var8, Char.myCharz().mobFocus.getY());
                                    Char.myCharz().endMovePointCommand = new Command((String)null, (IActionListener)null, 8002, (Object)null);
                                    GameCanvas.clearKeyHold();
                                    GameCanvas.clearKeyPressed();
                                    var10000 = false;
                                    break label427;
                                 }

                                 if (Char.myCharz().myskill.template.id != 20) {
                                    if (var10 > var9 && Res.g(Char.myCharz().cy - Char.myCharz().mobFocus.getY()) > 30 && Char.myCharz().mobFocus.getTemplate().type == 4) {
                                       Char.myCharz().currentMovePoint = new MovePoint(Char.myCharz().cx + Char.myCharz().cdir, Char.myCharz().mobFocus.getY());
                                       Char.myCharz().endMovePointCommand = new Command((String)null, (IActionListener)null, 8002, (Object)null);
                                       GameCanvas.clearKeyHold();
                                       GameCanvas.clearKeyPressed();
                                       var10000 = false;
                                       break label427;
                                    }

                                    var12 = 20;
                                    var2 = false;
                                    if (Char.myCharz().mobFocus instanceof BigBoss || Char.myCharz().mobFocus instanceof BigBoss2) {
                                       var2 = true;
                                    }

                                    if (Char.myCharz().myskill.dx > 100) {
                                       var12 = 60;
                                       if (var9 < 20) {
                                          Char.myCharz().a((int)Char.myCharz().cx, (int)Char.myCharz().cy, (int)10);
                                       }
                                    }

                                    Res.outz("dt= " + var12);
                                    var11 = false;
                                    if ((TileMap.tileTypeAtPixel(Char.myCharz().cx, Char.myCharz().cy + 3) & 2) == 2) {
                                       var5 = Char.myCharz().cx > Char.myCharz().mobFocus.getX() ? 1 : -1;
                                       if ((TileMap.tileTypeAtPixel(Char.myCharz().mobFocus.getX() + var12 * var5, Char.myCharz().cy + 3) & 2) != 2) {
                                          var11 = true;
                                       }
                                    }

                                    if (var9 <= var12 && !var11) {
                                       if (Char.myCharz().cx > Char.myCharz().mobFocus.getX()) {
                                          Char.myCharz().cx = Char.myCharz().mobFocus.getX() + var12 + (var2 ? 30 : 0);
                                          Char.myCharz().cdir = -1;
                                       } else {
                                          Char.myCharz().cx = Char.myCharz().mobFocus.getX() - var12 - (var2 ? 30 : 0);
                                          Char.myCharz().cdir = 1;
                                       }

                                       Service.gI().charMove();
                                    }

                                    GameCanvas.clearKeyHold();
                                    GameCanvas.clearKeyPressed();
                                 }
                              } else {
                                 if (Char.myCharz().npcFocus != null) {
                                    if (Char.myCharz().npcFocus.de) {
                                       var10000 = false;
                                    } else {
                                       if (Char.myCharz().cx < Char.myCharz().npcFocus.cx) {
                                          Char.myCharz().cdir = 1;
                                       } else {
                                          Char.myCharz().cdir = -1;
                                       }

                                       if (Char.myCharz().cx < Char.myCharz().npcFocus.cx) {
                                          Char.myCharz().npcFocus.cdir = -1;
                                       } else {
                                          Char.myCharz().npcFocus.cdir = 1;
                                       }

                                       var8 = Math.abs(Char.myCharz().cx - Char.myCharz().npcFocus.cx);
                                       if (Math.abs(Char.myCharz().cy - Char.myCharz().npcFocus.cy) > 40) {
                                          Char.myCharz().cy = Char.myCharz().npcFocus.cy - 40;
                                       }

                                       if (var8 < 60) {
                                          GameCanvas.clearKeyHold();
                                          GameCanvas.clearKeyPressed();
                                          if (this.di == 0) {
                                             if (Char.myCharz().taskMaint != null && Char.myCharz().taskMaint.taskId == 0) {
                                                if (Char.myCharz().taskMaint.index < 4 && Char.myCharz().npcFocus.template.npcTemplateId == 4) {
                                                   var10000 = false;
                                                   break label427;
                                                }

                                                if (Char.myCharz().taskMaint.index < 3 && Char.myCharz().npcFocus.template.npcTemplateId == 3) {
                                                   var10000 = false;
                                                   break label427;
                                                }
                                             }

                                             this.di = 50;
                                             InfoDlg.a();
                                             Service.gI().charMove();
                                             Service.gI().openMenu(Char.myCharz().npcFocus.template.npcTemplateId);
                                          }
                                       } else {
                                          var9 = (20 + Res.a.nextInt(20)) * (Char.myCharz().cx > Char.myCharz().npcFocus.cx ? 1 : -1);
                                          Char.myCharz().currentMovePoint = new MovePoint(Char.myCharz().npcFocus.cx + var9, Char.myCharz().cy);
                                          Char.myCharz().endMovePointCommand = new Command((String)null, (IActionListener)null, 8002, (Object)null);
                                          GameCanvas.clearKeyHold();
                                          GameCanvas.clearKeyPressed();
                                       }

                                       var10000 = false;
                                    }
                                    break label427;
                                 }

                                 if (Char.myCharz().charFocus != null) {
                                    if (this.mobCapcha != null) {
                                       var10000 = false;
                                       break label427;
                                    }

                                    if (Char.myCharz().cx < Char.myCharz().charFocus.cx) {
                                       Char.myCharz().cdir = 1;
                                    } else {
                                       Char.myCharz().cdir = -1;
                                    }

                                    var8 = Math.abs(Char.myCharz().cx - Char.myCharz().charFocus.cx);
                                    var10 = Math.abs(Char.myCharz().cy - Char.myCharz().charFocus.cy);
                                    if (!Char.myCharz().c(Char.myCharz().charFocus) && !Char.myCharz().y()) {
                                       if (var8 < 60 && var10 < 40) {
                                          Char.myCharz();
                                          this.E();
                                          if (!GameCanvas.isTouch && Char.myCharz().charFocus.charID >= 0 && TileMap.mapID != 51 && TileMap.mapID != 52 && this.popUpYesNo == null) {
                                             GameCanvas.panel.a(Char.myCharz().charFocus);
                                             GameCanvas.panel.show();
                                             Service.gI().getPlayerMenu(Char.myCharz().charFocus.charID);
                                             Service.gI().x(Char.myCharz().charFocus.charID);
                                          }
                                       } else {
                                          var9 = (20 + Res.a.nextInt(20)) * (Char.myCharz().cx > Char.myCharz().charFocus.cx ? 1 : -1);
                                          Char.myCharz().currentMovePoint = new MovePoint(Char.myCharz().charFocus.cx + var9, Char.myCharz().charFocus.cy);
                                          Char.myCharz().endMovePointCommand = new Command((String)null, (IActionListener)null, 8002, (Object)null);
                                          GameCanvas.clearKeyHold();
                                          GameCanvas.clearKeyPressed();
                                       }

                                       var10000 = false;
                                       break label427;
                                    }

                                    if (Char.myCharz().myskill == null) {
                                       var10000 = false;
                                       break label427;
                                    }

                                    if (!this.F()) {
                                       var10000 = false;
                                       break label427;
                                    }

                                    if (Char.myCharz().cx < Char.myCharz().charFocus.cx) {
                                       Char.myCharz().cdir = 1;
                                    } else {
                                       Char.myCharz().cdir = -1;
                                    }

                                    Char.myCharz().cvx = 0;
                                    if (var8 > Char.myCharz().myskill.dx || var10 > Char.myCharz().myskill.dy) {
                                       var9 = (Char.myCharz().myskill.dx - 20) * (Char.myCharz().cx > Char.myCharz().charFocus.cx ? 1 : -1);
                                       if (var8 <= Char.myCharz().myskill.dx) {
                                          var9 = 0;
                                       }

                                       Char.myCharz().currentMovePoint = new MovePoint(Char.myCharz().charFocus.cx + var9, Char.myCharz().charFocus.cy);
                                       Char.myCharz().endMovePointCommand = new Command((String)null, (IActionListener)null, 8002, (Object)null);
                                       GameCanvas.clearKeyHold();
                                       GameCanvas.clearKeyPressed();
                                       var10000 = false;
                                       break label427;
                                    }

                                    if (Char.myCharz().myskill.template.id != 20) {
                                       var12 = 20;
                                       if (Char.myCharz().myskill.dx > 60) {
                                          var12 = 60;
                                          if (var8 < 20) {
                                             Char.myCharz().a((int)Char.myCharz().cx, (int)Char.myCharz().cy, (int)10);
                                          }
                                       }

                                       var11 = false;
                                       if ((TileMap.tileTypeAtPixel(Char.myCharz().cx, Char.myCharz().cy + 3) & 2) == 2) {
                                          var5 = Char.myCharz().cx > Char.myCharz().charFocus.cx ? 1 : -1;
                                          if ((TileMap.tileTypeAtPixel(Char.myCharz().charFocus.cx + var12 * var5, Char.myCharz().cy + 3) & 2) != 2) {
                                             var11 = true;
                                          }
                                       }

                                       if (var8 <= var12 && !var11) {
                                          if (Char.myCharz().cx > Char.myCharz().charFocus.cx) {
                                             Char.myCharz().cx = Char.myCharz().charFocus.cx + var12;
                                             Char.myCharz().cdir = -1;
                                          } else {
                                             Char.myCharz().cx = Char.myCharz().charFocus.cx - var12;
                                             Char.myCharz().cdir = 1;
                                          }

                                          Service.gI().charMove();
                                       }

                                       GameCanvas.clearKeyHold();
                                       GameCanvas.clearKeyPressed();
                                    }
                                 } else if (Char.myCharz().itemFocus != null) {
                                    this.H();
                                    var10000 = false;
                                    break label427;
                                 }
                              }

                              var10000 = true;
                           }
                           break label427;
                        }
                     }

                     var10000 = false;
                  }
               }

               if (var10000) {
                  if (Char.myCharz().z() && Char.myCharz().O()) {
                     if (this.F()) {
                        Char.myCharz();
                        Char.myCharz().B();
                     } else {
                        Char.myCharz().C();
                     }
                  } else {
                     var1 = TileMap.tileTypeAt(Char.myCharz().cx, Char.myCharz().cy, 2);
                     Char.myCharz().setSkillPaint(sks[Char.myCharz().myskill.skillId], var1 ? 0 : 1);
                     if (var1) {
                        Char.myCharz().bQ = 20;
                     }

                     Char.myCharz();
                  }
               }
            }

            if (Char.myCharz().y()) {
               this.auto = 0;
            }
         }
      }

   }

   private void H() {
      if (Char.myCharz().itemFocus != null) {
         if (Char.myCharz().cx < Char.myCharz().itemFocus.x) {
            Char.myCharz().cdir = 1;
         } else {
            Char.myCharz().cdir = -1;
         }

         int var1 = Math.abs(Char.myCharz().cx - Char.myCharz().itemFocus.x);
         int var2 = Math.abs(Char.myCharz().cy - Char.myCharz().itemFocus.y);
         if (var1 <= 40 && var2 < 40) {
            GameCanvas.clearKeyHold();
            GameCanvas.clearKeyPressed();
            if (Char.myCharz().itemFocus.template.id != 673) {
               Service.gI().pickItem(Char.myCharz().itemFocus.itemMapID);
               return;
            }

            Npc var4 = new Npc(5, 0, -100, 100, 5, info1.charId[Char.myCharz().cgender][2]);
            Res.outz(Char.myCharz().npcFocus != null ? "!null" : "null");
            String var5 = mResources.az;
            String[] var3 = new String[]{mResources.YES, mResources.NO};
            Res.outz(Char.myCharz().npcFocus != null ? "!null" : "null");
            var4.dh = 673;
            gI();
            a(var3, var4);
            ChatPopup.a(var5, 100000, var4, 5820);
            return;
         }

         Char.myCharz().currentMovePoint = new MovePoint(Char.myCharz().itemFocus.x, Char.myCharz().itemFocus.y);
         Char.myCharz().endMovePointCommand = new Command((String)null, (IActionListener)null, 8002, (Object)null);
         GameCanvas.clearKeyHold();
         GameCanvas.clearKeyPressed();
      }

   }

   public boolean isCharging() {
      return Char.myCharz().isFlyAndCharge || Char.myCharz().isUseSkillAfterCharge || Char.myCharz().isStandAndCharge || Char.myCharz().isWaitMonkey || this.dS;
   }

   public void doSelectSkill(Skill var1, boolean var2) {
      if (!Char.myCharz().isCreateDark && !this.isCharging() && Char.myCharz().taskMaint.taskId > 1) {
         Char.myCharz().myskill = var1;
         if (this.ec != var1 && this.ec != null) {
            Service.gI().selectSkill(var1.template.id);
            this.q();
            this.ec = var1;
            this.eb = -1;
            gI().auto = 0;
         } else if (Char.myCharz().x()) {
            Res.outz(">>>use skill spec: " + var1.template.id);
            Char.myCharz().a((short)var1.template.id);
            this.q();
            this.ec = var1;
            this.eb = -1;
            gI().auto = 0;
         } else if (Char.myCharz().w()) {
            Res.outz("use skill not focus");
            this.a(var1);
            this.ec = var1;
         } else {
            this.eb = -1;
            if (var1 != null) {
               Res.outz("only select skill");
               if (this.ec != var1) {
                  Service.gI().selectSkill(var1.template.id);
                  this.q();
               }

               if (Char.myCharz().charFocus == null && Char.myCharz().y()) {
                  Res.outz("return o day");
                  return;
               }

               if (Char.myCharz().O()) {
                  this.a(true, true);
               }

               this.ec = var1;
            }
         }
      }

   }

   private void b(Skill var1, boolean var2) {
      if (TileMap.mapID != 112 && TileMap.mapID != 113 || Char.myCharz().cTypePk != 0) {
         if (Char.myCharz().w()) {
            this.a(var1);
         } else {
            this.eb = -1;
            if (var1 != null) {
               Service.gI().selectSkill(var1.template.id);
               this.q();
               Char.myCharz().myskill = var1;
               this.a(var2, true);
            }
         }
      }

   }

   private void a(Skill var1) {
      if ((TileMap.mapID != 112 && TileMap.mapID != 113 || Char.myCharz().cTypePk != 0) && this.F()) {
         this.eb = -1;
         if (var1 != null) {
            Service.gI().selectSkill(var1.template.id);
            this.q();
            Char.myCharz().myskill = var1;
            Char.myCharz();
            Char.A();
            Char.myCharz();
            this.auto = 0;
         }
      }

   }

   public static void sortSkill() {
      for(int var0 = 0; var0 < Char.myCharz().vSkillFight.size() - 1; ++var0) {
         Skill var1 = (Skill)Char.myCharz().vSkillFight.elementAt(var0);

         for(int var2 = var0 + 1; var2 < Char.myCharz().vSkillFight.size(); ++var2) {
            Skill var3;
            if ((var3 = (Skill)Char.myCharz().vSkillFight.elementAt(var2)).template.id < var1.template.id) {
               Skill var4 = var3;
               var3 = var1;
               var1 = var4;
               Char.myCharz().vSkillFight.setElementAt(var4, var0);
               Char.myCharz().vSkillFight.setElementAt(var3, var2);
            }
         }
      }

   }

   public void update() {
      if (GameCanvas.gameTick % 100 == 0 && TileMap.mapID == 137) {
         bt = 30;
      }

      GameScr var1 = this;
      int var9;
      int var10003;
      if (this.ff != 0) {
         if ((ej = System.currentTimeMillis()) - ei > 1000L) {
            ei = System.currentTimeMillis();
            ++ek;
         }

         if (ek > 20) {
            for(var9 = 0; var9 < var1.eY.length; ++var9) {
               var1.eZ[var9] = var1.eY[var9];
            }

            --var1.ff;
            if (var1.ff == 0) {
               var1.fj = "";
               info1.addInfo(var1.fe, 0);
               ek = 0;
            }
         } else if (this.fd > this.eY.length - 1) {
            --this.ff;
            if (this.ff == 0) {
               this.fj = "";
               info1.addInfo(this.fe, 0);
            }
         } else {
            if (this.fd < this.eZ.length) {
               if (this.fa[this.fd] == 15) {
                  if (this.eZ[this.fd] == this.eY[this.fd] - 1) {
                     this.fc[this.fd] = 10;
                  }

                  if (this.eZ[this.fd] == this.eY[this.fd]) {
                     this.fa[this.fd] = -1;
                     ++this.fd;
                  }
               } else if (GameCanvas.gameTick % 5 == 0) {
                  var10003 = this.fa[this.fd]++;
               }
            }

            for(var9 = 0; var9 < var1.eY.length; ++var9) {
               if (var1.fa[var9] != -1) {
                  var10003 = var1.fb[var9]++;
                  if (var1.fb[var9] > var1.fa[var9] + var1.fc[var9]) {
                     var1.fb[var9] = 0;
                     var10003 = var1.eZ[var9]++;
                     if (var1.eZ[var9] >= 10) {
                        var1.eZ[var9] = 0;
                     }
                  }
               }
            }
         }
      }

      ++this.dA;
      if (this.dA == 100) {
         this.dA = 0;
      }

      try {
         if (LoginScr.isContinueToLogin) {
            LoginScr.isContinueToLogin = false;
         }

         if (L == 1) {
            eg = System.currentTimeMillis();
         }

         int var6;
         if (L == 100) {
            L = 0;
            var6 = (int)((eh = System.currentTimeMillis()) - eg) / 1000;
            Service.gI().g(var6);
         }

         if (z > 0 && --z == 0) {
            Controller.isStopReadMessage = false;
         }

         if (!a) {
            if (cmx != cmtoX || cmy != cmtoY) {
               cq = cmtoX - cmx << 2;
               cr = cmtoY - cmy << 2;
               co += cq;
               cmx += co >> 4;
               co &= 15;
               cp += cr;
               cmy += cp >> 4;
               cp &= 15;
               if (cmx < 24) {
                  cmx = 24;
               }

               if (cmx > cmxLim) {
                  cmx = cmxLim;
               }

               if (cmy < 0) {
                  cmy = 0;
               }

               if (cmy > cmyLim) {
                  cmy = cmyLim;
               }
            }

            if ((gssx = cmx / TileMap.size - 1) < 0) {
               gssx = 0;
            }

            gssy = cmy / TileMap.size;
            gssxe = gssx + cj;
            gssye = gssy + ck;
            if (gssy < 0) {
               gssy = 0;
            }

            if (gssye > TileMap.tmh - 1) {
               gssye = TileMap.tmh - 1;
            }

            if ((TileMap.B = (Char.myCharz().cx - 2 * d) / TileMap.size) < 0) {
               TileMap.B = 0;
            }

            if ((TileMap.C = TileMap.B + TileMap.F) > TileMap.tmw) {
               TileMap.B = (TileMap.C = TileMap.tmw) - TileMap.F;
            }

            if ((TileMap.D = (Char.myCharz().cy - 2 * e) / TileMap.size) < 0) {
               TileMap.D = 0;
            }

            if ((TileMap.E = TileMap.D + TileMap.G) > TileMap.tmh) {
               TileMap.D = (TileMap.E = TileMap.tmh) - TileMap.G;
            }

            scrMain.b();
            scrInfo.b();
         }

         ChatTextField.gI().c();

         for(var6 = 0; var6 < vCharInMap.size(); ++var6) {
            ((Char)vCharInMap.elementAt(var6)).a();
         }

         for(var6 = 0; var6 < Teleport.vTeleport.size(); ++var6) {
            ((Teleport)Teleport.vTeleport.elementAt(var6)).a();
         }

         Char.myCharz().a();
         if (Char.myCharz().statusMe == 1 && GameCanvas.gameTick % 100 == 0) {
            System.gc();
         }

         if (this.popUpYesNo != null) {
            this.popUpYesNo.a();
         }

         EffecMn.a();

         for(var6 = 0; var6 < vMob.size(); ++var6) {
            ((Mob)vMob.elementAt(var6)).update();
         }

         for(var6 = 0; var6 < vNpc.size(); ++var6) {
            ((Npc)vNpc.elementAt(var6)).a();
         }

         this.ea = onScreenSkill.length;

         for(var6 = onScreenSkill.length - 1; var6 >= 0; --var6) {
            if (onScreenSkill[var6] != null) {
               this.ea = var6 + 1;
               break;
            }

            --this.ea;
         }

         if (this.ea == 1 && GameCanvas.isTouch) {
            xSkill = -200;
         } else if (xSkill < 0) {
            p();
         }

         GameCanvas.gI().i();

         int[] var10000;
         for(var6 = 0; var6 < 5; ++var6) {
            if (bH[var6] != -1) {
               if (bH[var6] > eE[var6]) {
                  var10003 = eH[var6]++;
                  if (eH[var6] == 25) {
                     eH[var6] = 0;
                     bH[var6] = -1;
                     eE[var6] = 0;
                     eF[var6] = 0;
                     bF[var6] = 0;
                  }
               } else {
                  var10000 = bH;
                  var10000[var6] += Res.g(eG[var6]);
                  var10000 = bF;
                  var10000[var6] += eF[var6];
                  var10000 = bG;
                  var10000[var6] += eG[var6];
               }
            }
         }

         PopUp.b();

         for(var6 = 0; var6 < 2; ++var6) {
            if (eK[var6] != -1) {
               var10003 = eK[var6]++;
               var10000 = eI;
               var10000[var6] += eM[var6] << 2;
               var10003 = eJ[var6]--;
               if (eK[var6] >= 6) {
                  eK[var6] = -1;
               } else {
                  eL[var6] = (eK[var6] >> 1) % 3;
               }
            }
         }

         if (eS != eT) {
            eV = eT - eS << 2;
            eU += eV;
            eS += eU >> 4;
            eU &= 15;
         }

         if (Math.abs(eT - eS) < 15 && eS < 0) {
            eT = 0;
         }

         if (Math.abs(eT - eS) < 15 && eS > 0) {
            eT = 0;
         }

         if (this.ep > 0) {
            --this.ep;
         }

         if (this.aU) {
            this.aU = false;
            IMapObject var13;
            if ((var13 = this.e(this.dL, this.dM)) == null || var13 != null && var13.equals(Char.myCharz().npcFocus) && TileMap.mapID == 51) {
               ServerEffect.addServerEffect(134, this.dL, this.dM + GameCanvas.ac / 2, 3);
            }
         }

         for(var6 = 0; var6 < vItemMap.size(); ++var6) {
            ((ItemMap)vItemMap.elementAt(var6)).a();
         }

         for(var6 = Effect2.vRemoveEff2.size() - 1; var6 >= 0; --var6) {
            Effect2.vEffect2.removeElement(Effect2.vRemoveEff2.elementAt(var6));
            Effect2.vRemoveEff2.removeElementAt(var6);
         }

         for(var6 = 0; var6 < Effect2.vEffect2.size(); ++var6) {
            ((Effect2)Effect2.vEffect2.elementAt(var6)).update();
         }

         for(var6 = 0; var6 < Effect2.vEffect2Out.size(); ++var6) {
            ((Effect2)Effect2.vEffect2Out.elementAt(var6)).update();
         }

         for(var6 = 0; var6 < Effect2.vAnimate.size(); ++var6) {
            ((Effect2)Effect2.vAnimate.elementAt(var6)).update();
         }

         for(var6 = 0; var6 < Effect2.vEffectFeet.size(); ++var6) {
            ((Effect2)Effect2.vEffectFeet.elementAt(var6)).update();
         }

         for(var6 = 0; var6 < Effect2.vEffect3.size(); ++var6) {
            ((Effect2)Effect2.vEffect3.elementAt(var6)).update();
         }

         BackgroudEffect.c();
         info1.update();
         info2.update();
         if (currentCharViewInfo != null && !currentCharViewInfo.equals(Char.myCharz())) {
            currentCharViewInfo.a();
         }

         ++this.runArrow;
         if (this.runArrow > 3) {
            this.runArrow = 0;
         }

         if (this.bD) {
            ++this.bC;
            if (this.bC == 20) {
               this.bC = 0;
               this.bD = false;
            }
         } else if (this.dHP > Char.myCharz().cHP) {
            if ((var9 = this.dHP - Char.myCharz().cHP >> 1) <= 0) {
               var9 = 1;
            }

            this.dHP -= var9;
         } else {
            this.dHP = Char.myCharz().cHP;
         }

         if (this.bA) {
            ++this.bz;
            if (this.bz == 20) {
               this.bz = 0;
               this.bA = false;
            }
         } else if (this.dMP > Char.myCharz().cMP) {
            if ((var9 = this.dMP - Char.myCharz().cMP >> 1) <= 0) {
               var9 = 1;
            }

            this.dMP -= var9;
         } else {
            this.dMP = Char.myCharz().cMP;
         }

         if (this.di > 0) {
            --this.di;
         }

         if (this.u()) {
            while(this.yR - 100 < cmy) {
               --cmy;
            }
         }

         for(var6 = 0; var6 < Char.vItemTime.size(); ++var6) {
            ((ItemTime)Char.vItemTime.elementAt(var6)).update();
         }

         for(var6 = 0; var6 < textTime.size(); ++var6) {
            ((ItemTime) textTime.elementAt(var6)).update();
         }

         if (this.fi) {
            this.fg -= 2;
            if (this.fg < -this.fh) {
               this.fg = GameCanvas.w;
               eX.removeElementAt(0);
               if (eX.size() == 0) {
                  this.bQ = false;
                  this.fi = false;
               } else {
                  this.fh = mFont.tahoma_7b_white.getWidth((String)eX.elementAt(0));
               }
            }
         }
      } catch (Exception var7) {
         var7.printStackTrace();
      }

      if (GameCanvas.gameTick % 4000 == 1000) {
         ImgByName.a(ImgByName.a, 10);
      }

      EffectManager.a();
   }

   public final boolean u() {
      return this.dX;
   }

   private static void d(mGraphics var0) {
      if (!GraphicsReducer.isOn()) {
         int var1;
         for(var1 = 0; var1 < Effect2.vEffect2.size(); ++var1) {
            Effect2 var2;
            if ((var2 = (Effect2)Effect2.vEffect2.elementAt(var1)) != null && !(var2 instanceof ChatPopup)) {
               var2.paint(var0);
            }
         }

         if (!GameCanvas.lowGraphic) {
            for(var1 = 0; var1 < Effect2.vAnimate.size(); ++var1) {
               ((Effect2)Effect2.vAnimate.elementAt(var1)).paint(var0);
            }
         }

         for(var1 = 0; var1 < Effect2.vEffect2Out.size(); ++var1) {
            ((Effect2)Effect2.vEffect2Out.elementAt(var1)).paint(var0);
         }

      }
   }

   public static void paintBgItem(mGraphics var0, int var1) {
      if (!GraphicsReducer.isOn()) {
         int var2;
         for(var2 = 0; var2 < TileMap.v.size(); ++var2) {
            BgItem var3;
            if ((var3 = (BgItem)TileMap.v.elementAt(var2)).c != -1 && var3.h == var1) {
               var3.a(var0);
            }
         }

         if (TileMap.mapID == 48 && var1 == 3 && GameCanvas.P != null && GameCanvas.P[0] != 0) {
            for(var2 = 0; var2 < TileMap.pxw / GameCanvas.P[0] + 1; ++var2) {
               var0.drawImage(GameCanvas.N[0], var2 * GameCanvas.P[0], TileMap.pxh - GameCanvas.Q[0] - 70, 0);
            }
         }

      }
   }

   public static void b(mGraphics var0) {
      if (!GameCanvas.lowGraphic) {
         var0.fillTrans(dR, 0, 0, GameCanvas.w, GameCanvas.h);
      }

   }

   public void paint(mGraphics var1) {
      aM = 0;
      if (bs) {
         if (this.aY || this.aZ && ChatPopup.currChatPopup == null) {
            ++this.aX;
            if ((this.aX >= 30 || this.aX < 0 || GameCanvas.gameTick % 4 != 0) && (this.aX < 30 || this.aX > 50 || GameCanvas.gameTick % 3 != 0) && this.aX > 50) {
            }
         }

         GameCanvas.paintBackground(var1);
         int var3;
         if (mSystem.typeClient == 5) {
            if (fr != null) {
               var1.setColor(16777215);
               var1.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
               var1.drawImage(fr, GameCanvas.w / 2, GameCanvas.h / 2, 3);
            } else {
               var3 = TileMap.bgID % 2 == 0 ? 2 : 1;
               fr = mSystem.load("/bg/bg_ios_" + var3 + ".png");
            }
         }

         if ((this.isRongThanXuatHien || this.bQ) && TileMap.bgID != 3) {
            b(var1);
         }

         if (bt > 0) {
            var1.translate(-cmx + en[bt % en.length], -cmy + eo[bt % eo.length]);
            --bt;
         } else {
            var1.translate(-cmx, -cmy);
         }

         if (this.dS) {
            var3 = GameCanvas.gameTick % 3 == 0 ? 3 : -3;
            var1.translate(var3, 0);
         }

         BackgroudEffect.c(var1);
         EffecMn.a(var1);
         if (!GraphicsReducer.isOn()) {
            TileMap.paintTilemap(var1);
            TileMap.paintOutTilemap(var1);
         }

         int var2;
         Char var17;
         if (!GraphicsReducer.isOn()) {
            for(var2 = 0; var2 < vCharInMap.size(); ++var2) {
               if ((var17 = (Char)vCharInMap.elementAt(var2)).ck && TileMap.mapID == 128) {
                  var17.b(var1, var17.cx, var17.cy, 0);
               }
            }
         }

         if (Char.myCharz().ck && TileMap.mapID == 128) {
            Char.myCharz().b(var1, Char.myCharz().cx, Char.myCharz().cy, 0);
         }

         paintBgItem(var1, 2);
         if (Char.myCharz().cmdMenu != null && GameCanvas.isTouch && !GraphicsReducer.ImgChat1s(this, var1)) {
            if (mScreen.keyTouch == 20) {
               var1.drawImage(dm, Char.myCharz().cmdMenu.x + cmx, Char.myCharz().cmdMenu.y + cmy, 3);
            } else {
               var1.drawImage(dl, Char.myCharz().cmdMenu.x + cmx, Char.myCharz().cmdMenu.y + cmy, 3);
            }
         }

         BackgroudEffect.f(var1);
         EffectManager.a.a(var1);

         for(var2 = 0; var2 < Effect2.vEffectFeet.size(); ++var2) {
            ((Effect2)Effect2.vEffectFeet.elementAt(var2)).paint(var1);
         }

         for(var2 = 0; var2 < Teleport.vTeleport.size(); ++var2) {
            ((Teleport)Teleport.vTeleport.elementAt(var2)).a(var1);
         }

         Npc var18;
         if (!GraphicsReducer.isOn()) {
            for(var2 = 0; var2 < vNpc.size(); ++var2) {
               if ((var18 = (Npc)vNpc.elementAt(var2)).cHP > 0) {
                  var18.c(var1);
               }
            }
         }

         for(var2 = 0; var2 < vNpc.size(); ++var2) {
            ((Npc)vNpc.elementAt(var2)).a(var1);
         }

         var1.translate(0, GameCanvas.ac);
         if (!GraphicsReducer.isOn()) {
            for(var2 = 0; var2 < vCharInMap.size(); ++var2) {
               var17 = null;

               try {
                  var17 = (Char)vCharInMap.elementAt(var2);
               } catch (Exception e) {
               }

               if (var17 != null && (!GameCanvas.panel.isShow || !GameCanvas.panel.isTypeShop()) && var17.isShadown) {
                  var17.c(var1);
               }
            }
         }

         if (!GraphicsReducer.isOn()) {
            Char.myCharz().c(var1);
            EffecMn.b(var1);
         } else {
            GraphicsReducer.paintTilemap(var1);
         }

         for(var2 = 0; var2 < vMob.size(); ++var2) {
            ((Mob)vMob.elementAt(var2)).a(var1);
         }

         for(var2 = 0; var2 < Teleport.vTeleport.size(); ++var2) {
            ((Teleport)Teleport.vTeleport.elementAt(var2)).b(var1);
         }

         for(var2 = 0; var2 < vCharInMap.size(); ++var2) {
            var17 = null;

            try {
               var17 = (Char)vCharInMap.elementAt(var2);
            } catch (Exception e) {
            }

            if (var17 != null && (!GameCanvas.panel.isShow || !GameCanvas.panel.isTypeShop())) {
               var17.a(var1);
            }
         }

         Char.myCharz().a(var1);
         if (Char.myCharz().skillPaint != null && Char.myCharz().D() != null && Char.myCharz().cb < Char.myCharz().D().length) {
            Char.myCharz().d(var1);
            Char.myCharz().b(var1);
         }

         for(var2 = 0; var2 < vCharInMap.size(); ++var2) {
            var17 = null;

            try {
               var17 = (Char)vCharInMap.elementAt(var2);
            } catch (Exception var16) {
            }

            if (var17 != null && (!GameCanvas.panel.isShow || !GameCanvas.panel.isTypeShop()) && var17.skillPaint != null && var17.D() != null && var17.cb < var17.D().length) {
               var17.d(var1);
               var17.b(var1);
            }
         }

         for(var2 = 0; var2 < vItemMap.size(); ++var2) {
            ((ItemMap)vItemMap.elementAt(var2)).paint(var1);
         }

         var1.translate(0, -GameCanvas.ac);
         i(var1);
         d(var1);
         paintBgItem(var1, 3);

         for(var2 = 0; var2 < vNpc.size(); ++var2) {
            ((Npc)vNpc.elementAt(var2)).e(var1);
         }

         EffecMn.c(var1);

         for(var2 = 0; var2 < vNpc.size(); ++var2) {
            if ((var18 = (Npc)vNpc.elementAt(var2)) != null && var18.chatInfo != null) {
               var18.chatInfo.a(var1, var18.cx, var18.cy - var18.ch - GameCanvas.ac, var18.cdir);
            }
         }

         for(var2 = 0; var2 < vCharInMap.size(); ++var2) {
            var17 = null;

            try {
               var17 = (Char)vCharInMap.elementAt(var2);
            } catch (Exception var15) {
            }

            if (var17 != null && var17.chatInfo != null) {
               var17.chatInfo.a(var1, var17.cx, var17.cy - var17.ch, var17.cdir);
            }
         }

         if (Char.myCharz().chatInfo != null) {
            Char.myCharz().chatInfo.a(var1, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch, Char.myCharz().cdir);
         }

         EffectManager.c.a(var1);
         EffectManager.b.a(var1);
         BackgroudEffect.d(var1);
         if (!GraphicsReducer.isOn()) {
            for(var3 = 0; var3 < TileMap.v.size(); ++var3) {
               BgItem var4;
               if ((var4 = (BgItem)TileMap.v.elementAt(var3)).c != -1 && var4.h > 3) {
                  var4.a(var1);
               }
            }
         }

         PopUp.a(var1);
         if (TileMap.mapID == 120) {
            if (this.bR != 100) {
               var3 = this.bR * mGraphics.getImageWidth(dz) / 100;
               var1.drawImage(dz, TileMap.pxw / 2 - mGraphics.getImageWidth(dz) / 2, 220, 0);
               var1.setClip(TileMap.pxw / 2 - mGraphics.getImageWidth(dz) / 2, 220, var3, 10);
               var1.drawImage(dx, TileMap.pxw / 2 - mGraphics.getImageWidth(dz) / 2, 220, 0);
               var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
            }

            if (this.bS) {
               ++this.bT;
               if (GameCanvas.gameTick % 3 == 0) {
                  EffecMn.addEff(new Effect(19, Res.random(TileMap.pxw / 2 - 50, TileMap.pxw / 2 + 50), 340, 2, 1, -1));
               }

               if (GameCanvas.gameTick % 15 == 0) {
                  EffecMn.addEff(new Effect(18, Res.random(TileMap.pxw / 2 - 5, TileMap.pxw / 2 + 5), Res.random(300, 320), 2, 1, -1));
               }

               if (this.bT == 100) {
                  this.b(TileMap.pxw / 2, 300);
               }

               if (this.bT == 110) {
                  this.bT = 0;
                  this.bS = false;
               }
            }
         }

         BackgroudEffect.a(var1);
         boolean var24 = true;

         for(var2 = 0; var2 < BackgroudEffect.a.size(); ++var2) {
            if (((BackgroudEffect)BackgroudEffect.a.elementAt(var2)).b == 0) {
               var24 = false;
               break;
            }
         }

         if (mGraphics.zoomLevel <= 1) {
            var24 = false;
         }

         int var5;
         int var19;
         if (var24 && !this.isRongThanXuatHien) {
            if ((var19 = TileMap.pxw / (mGraphics.getImageWidth(TileMap.A) + 50)) <= 0) {
               var19 = 1;
            }

            if (TileMap.tileID != 28) {
               for(var2 = 0; var2 < var19; ++var2) {
                  var5 = 100 + var2 * (mGraphics.getImageWidth(TileMap.A) + 50) - cmx / 2;
                  var3 = mGraphics.getImageWidth(TileMap.A);
                  if (var5 + var3 >= cmx && var5 <= cmx + GameCanvas.w && -20 + mGraphics.getImageHeight(TileMap.A) >= cmy && -20 <= cmy + GameCanvas.h) {
                     var1.drawImage(TileMap.A, 100 + var2 * (mGraphics.getImageWidth(TileMap.A) + 50) - cmx / 2, -20, 0);
                  }
               }
            }
         }

         mSystem.a(var1);
         f(var1);
         if (!a && isPaintRada == 1 && !GameCanvas.panel.isShow) {
            this.g(var1);
         }

         c(var1);
         j(var1);
         if (!a) {
            var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
            if ((TileMap.mapID == 128 || TileMap.mapID == 127) && bV != 0) {
               var1.setColor(0);
               var1.fillRect(3, 88, 54, 8);
               var1.setColor(16711680);
               var1.setClip(5, 90, bV, 4);
               var1.fillRect(5, 90, 50, 4);
               var1.setClip(0, 0, 3000, 3000);
               mFont.tahoma_7b_white.drawString(var1, "Mabu", 30, 98, 2, mFont.tahoma_7b_dark);
            }

            if (Char.myCharz().isFusion) {
               ++Char.myCharz().tFusion;
               if (GameCanvas.gameTick % 3 == 0) {
                  var1.setColor(16777215);
                  var1.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
               }

               if (Char.myCharz().tFusion >= 100) {
                  Char.myCharz().U();
               }
            }

            for(var2 = 0; var2 < vCharInMap.size(); ++var2) {
               Char var20 = null;

               try {
                  var20 = (Char)vCharInMap.elementAt(var2);
               } catch (Exception var14) {
               }

               if (var20 != null && var20.isFusion && Char.a(var20)) {
                  ++var20.tFusion;
                  if (GameCanvas.gameTick % 3 == 0) {
                     var1.setColor(16777215);
                     var1.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
                  }

                  if (var20.tFusion >= 100) {
                     var20.U();
                  }
               }
            }

            MainMod.gI().paint(var1);
            c(var1);
            this.h(var1);
            c(var1);
            if (GameCanvas.isTouch && GameCanvas.f && !this.L()) {
               c(var1);
               if (!TileMap.d() && !this.x() && !GraphicsReducer.ImgChat2s(this, var1)) {
                  if (mScreen.keyTouch == 15) {
                     var1.drawImage(dm, xC + 17, yC + 17, 3);
                  } else {
                     var1.drawImage(dl, xC + 17, yC + 17, 3);
                  }
               }
            }

            c(var1);
            if (eX.size() != 0 && bU) {
               var1.setClip(0, GameCanvas.h - 13, GameCanvas.w, 15);
               var1.fillRect(0, GameCanvas.h - 13, GameCanvas.w, 15, 0);
               String var25 = (String)eX.elementAt(0);
               mFont.tahoma_7b_yellowSmall.drawString(var1, var25, this.fg, GameCanvas.h - 12, 0);
            }

            if (!GameCanvas.panel.isShow && GameCanvas.currentDialog == null && ChatPopup.currChatPopup == null && ChatPopup.serverChatPopUp == null && GameCanvas.currentScreen.equals(c)) {
               super.paint(var1);
            }

            c(var1);
            var19 = 100 + (Char.vItemTime.size() != 0 ? textTime.size() * 12 : 0);
            if (Char.myCharz().clan != null) {
               var5 = 0;
               int var6 = 0;
               var3 = (GameCanvas.h - 100 - 60) / 12;

               for(var2 = 0; var2 < vCharInMap.size(); ++var2) {
                  Char var7;
                  if ((var7 = (Char)vCharInMap.elementAt(var2)).ah != -1 && var7.ah == Char.myCharz().clan.a) {
                     if (var7.F() && var7.cx < Char.myCharz().cx) {
                        int var8 = var3;
                        if (Char.vItemTime.size() != 0) {
                           var8 = var3 - textTime.size();
                        }

                        if (var5 <= var8) {
                           mFont.tahoma_7_green.drawString(var1, var7.cName, 20, var19 - 12 + var5 * 12, 0, mFont.tahoma_7_grey);
                           var7.a(var1, 10, var19 + var5 * 12 - 5);
                           ++var5;
                        }
                     } else if (var7.F() && var7.cx > Char.myCharz().cx && var6 <= var3) {
                        mFont.tahoma_7_green.drawString(var1, var7.cName, GameCanvas.w - 25, var19 - 12 + var6 * 12, 1, mFont.tahoma_7_grey);
                        var7.a(var1, GameCanvas.w - 15, var19 + var6 * 12 - 5);
                        ++var6;
                     }
                  }
               }
            }

            ChatTextField.gI().a(var1);
            if (aV && !GameCanvas.panel.isShow && GameCanvas.gameTick % 4 == 0) {
               var1.drawImage(ItemMap.imageFlare, this.aQ.x + 15, this.aQ.y + 30, 33);
            }

            if (this.dS) {
               this.dW += 5;
               if (this.dT >= 0) {
                  this.dT += this.dW;
               }

               if (this.dT < 0) {
                  --this.dT;
                  if (this.dT == -20) {
                     this.dS = false;
                     this.dT = 0;
                     this.dW = 0;
                  }
               } else if ((this.dU - this.dT > 0 || this.dT < TileMap.pxw) && this.dT > 0) {
                  var1.setColor(16777215);
                  if (!GameCanvas.lowGraphic && mSystem.typeClient != 3 && mSystem.typeClient != 5) {
                     var1.fillArg(this.dU - this.dT, this.dV - this.dT, 2 * this.dT, 2 * this.dT, 0, 360);
                  } else {
                     var1.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
                  }
               } else {
                  this.dT = -1;
               }
            }

            for(var2 = 0; var2 < Char.vItemTime.size(); ++var2) {
               ItemTime var27 = (ItemTime)Char.vItemTime.elementAt(var2);
               int var10002 = this.aQ.x + 32 + var2 * 24;
               boolean var22 = true;
               SmallImage.drawSmallImage(var1, var27.idIcon, var10002, 55, 0, 3);
               String var21 = var27.c + "'";
               if (var27.c == 0) {
                  var21 = var27.b + "s";
               }

               mFont.tahoma_7b_white.drawString(var1, var21, var10002, 70, 2, mFont.tahoma_7b_dark);
            }

            for(var2 = 0; var2 < textTime.size(); ++var2) {
               ((ItemTime) textTime.elementAt(var2)).paintText(var1, this.aQ.x + (Char.vItemTime.size() != 0 ? 5 : 25), (Char.vItemTime.size() != 0 ? 90 : 45) + var2 * 12);
            }

            this.e(var1);
            if (mResources.language == 1) {
               long var23 = mSystem.currentTimeMillis() - deltaTime;
               mFont var28 = mFont.tahoma_7b_white;
               Calendar var26;
               (var26 = Calendar.getInstance()).setTime(new Date(var23 + 25200000L));
               var19 = var26.get(11);
               var5 = var26.get(12);
               var28.drawString(var1, var19 + "h" + var5 + "m", 10, GameCanvas.h - 65, 0, mFont.tahoma_7b_dark);
            }

            if (!this.fj.equals("")) {
               for(var2 = 0; var2 < this.fk.length; ++var2) {
                  mFont.tahoma_7b_white.drawString(var1, this.fk[var2], 5, 85 + var2 * 18, 0, mFont.tahoma_7b_dark);
               }
            }
         }

         if ((var5 = GameCanvas.hw) > 200) {
            var5 = 200;
         }

         a(var1, 0 + GameCanvas.w / 2, 0, var5);
         EffectManager.d.a(var1);
      }

   }

   private void e(mGraphics var1) {
      if (this.ff != 0) {
         String var2 = "";

         for(int var3 = 0; var3 < this.eY.length; ++var3) {
            var2 = var2 + this.eZ[var3] + " ";
         }

         PopUp.paintPopUp(var1, 20, 45, 95, 35, 16777215, false);
         mFont.tahoma_7b_dark.drawString(var1, mResources.n, 68, 50, 2);
         mFont.tahoma_7b_dark.drawString(var1, var2, 68, 65, 2);
      }

   }

   public static Npc findNPCInMap(short var0) {
      for(int var1 = 0; var1 < vNpc.size(); ++var1) {
         Npc var2;
         if ((var2 = (Npc)vNpc.elementAt(var1)).template.npcTemplateId == var0) {
            return var2;
         }
      }

      return null;
   }

   public static Char findCharInMap(int var0) {
      for(int var1 = 0; var1 < vCharInMap.size(); ++var1) {
         Char var2;
         if ((var2 = (Char)vCharInMap.elementAt(var1)).charID == var0) {
            return var2;
         }
      }

      return null;
   }

   public static Mob findMobInMap(int var0) {
      for(int var1 = 0; var1 < vMob.size(); ++var1) {
         Mob var2;
         if ((var2 = (Mob)vMob.elementAt(var1)).mobId == var0) {
            return var2;
         }
      }

      return null;
   }

   public static Mob findMobInMap(byte var0) {
      return (Mob)vMob.elementAt(var0);
   }

   public static Npc v() {
      for(int var0 = 0; var0 < vNpc.size(); ++var0) {
         Npc var1;
         if ((var1 = (Npc)vNpc.elementAt(var0)).template.npcTemplateId == A()) {
            return var1;
         }
      }

      return null;
   }

   private static void f(mGraphics var0) {
      try {
         byte var1;
         if (ChatPopup.currChatPopup == null && (var1 = A()) != -1) {
            Npc var2 = null;

            int var3;
            for(var3 = 0; var3 < vNpc.size(); ++var3) {
               Npc var4;
               if ((var4 = (Npc)vNpc.elementAt(var3)).template.npcTemplateId == var1) {
                  if (var2 == null) {
                     var2 = var4;
                  } else if (Res.g(var4.cx - Char.myCharz().cx) < Res.g(var2.cx - Char.myCharz().cx)) {
                     var2 = var4;
                  }
               }
            }

            if (var2 != null && var2.statusMe != 15 && (var2.cx <= cmx || var2.cx >= cmx + d || var2.cy <= cmy || var2.cy >= cmy + e) && GameCanvas.gameTick % 10 >= 5) {
               var3 = var2.cx - Char.myCharz().cx;
               int var9 = var2.cy - Char.myCharz().cy;
               int var7 = 0;
               int var8 = 0;
               byte var5 = 0;
               if (var3 > 0 && var9 >= 0) {
                  if (Res.g(var3) >= Res.g(var9)) {
                     var7 = d - 10;
                     var8 = e / 2 + 30;
                     if (GameCanvas.isTouch) {
                        var8 = e / 2 + 10;
                     }

                     var5 = 0;
                  } else {
                     var7 = d / 2;
                     var8 = e - 10;
                     var5 = 5;
                  }
               } else if (var3 >= 0 && var9 < 0) {
                  if (Res.g(var3) >= Res.g(var9)) {
                     var7 = d - 10;
                     var8 = e / 2 + 30;
                     if (GameCanvas.isTouch) {
                        var8 = e / 2 + 10;
                     }

                     var5 = 0;
                  } else {
                     var7 = d / 2;
                     var8 = 10;
                     var5 = 6;
                  }
               }

               if (var3 < 0 && var9 >= 0) {
                  if (Res.g(var3) >= Res.g(var9)) {
                     var7 = 10;
                     var8 = e / 2 + 30;
                     if (GameCanvas.isTouch) {
                        var8 = e / 2 + 10;
                     }

                     var5 = 3;
                  } else {
                     var7 = d / 2;
                     var8 = e - 10;
                     var5 = 5;
                  }
               } else if (var3 <= 0 && var9 < 0) {
                  if (Res.g(var3) >= Res.g(var9)) {
                     var7 = 10;
                     var8 = e / 2 + 30;
                     if (GameCanvas.isTouch) {
                        var8 = e / 2 + 10;
                     }

                     var5 = 3;
                  } else {
                     var7 = d / 2;
                     var8 = 10;
                     var5 = 6;
                  }
               }

               c(var0);
               var0.drawRegion(arrow, 0, 0, 13, 16, var5, var7, var8, StaticObj.f);
            }
         }
      } catch (Exception var8) {
      }

   }

   public static void c(mGraphics var0) {
      var0.translate(-var0.getTranslateX(), -var0.getTranslateY());
      var0.setClip(0, -200, GameCanvas.w, 200 + GameCanvas.h);
   }

   private void a(mGraphics var1, Char var2) {
      int var3 = var2.cHPFull > 0 ? (int)((long)var2.cHP * eQ / (long)var2.cHPFull) : 0;
      int var4 = var2.cMPFull > 0 ? (int)((long)var2.cMP * eP / (long)var2.cMPFull) : 0;
      int var6 = var2.cHPFull > 0 ? (int)((long)this.dHP * eQ / (long)var2.cHPFull) : 0;
      int var5 = var2.cMPFull > 0 ? (int)((long)this.dMP * eP / (long)var2.cMPFull) : 0;
      if (var3 < 0) var3 = 0; else if (var3 > (int)eQ) var3 = (int)eQ;
      if (var6 < 0) var6 = 0; else if (var6 > (int)eQ) var6 = (int)eQ;
      if (var4 < 0) var4 = 0; else if (var4 > (int)eP) var4 = (int)eP;
      if (var5 < 0) var5 = 0; else if (var5 > (int)eP) var5 = (int)eP;
      var1.setClip(GameCanvas.w / 2 + 58 - mGraphics.getImageWidth(dv), 0, 95, 100);
      var1._drawRegion(dv, 0, 0, mGraphics.getImageWidth(dv), mGraphics.getImageHeight(dv), 2, GameCanvas.w / 2 + 60, 0, 24);
      var1.setClip((int)((long)(GameCanvas.w / 2 + 60 - 83) - eQ + eQ - (long)var6), 5, var6, 10);
      var1.drawImage(dz, GameCanvas.w / 2 + 60 - 83, 5, 24);
      var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
      var1.setClip((int)((long)(GameCanvas.w / 2 + 60 - 83) - eQ + eQ - (long)var3), 5, var3, 10);
      var1.drawImage(dx, GameCanvas.w / 2 + 60 - 83, 5, 24);
      var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
      var1.setClip((int)((long)(GameCanvas.w / 2 + 60 - 83) - eP + eQ - (long)var5), 20, var5, 6);
      var1.drawImage(aF, GameCanvas.w / 2 + 60 - 83, 20, 24);
      var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
      var1.setClip((int)((long)(GameCanvas.w / 2 + 60 - 83) - eP + eQ - (long)var4), 20, var4, 6);
      var1.drawImage(aE, GameCanvas.w / 2 + 60 - 83, 20, 24);
      var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
   }

   private void a(mGraphics var1, boolean var2, Char var3) {
      if (var3 != null) {
         int var4;
         int var5;
         int var7;
         if (var3.charID == Char.myCharz().charID) {
            var7 = var3.cHPFull > 0 ? (int)((long)this.dHP * eQ / (long)var3.cHPFull) : 0;
            var4 = var3.cMPFull > 0 ? (int)((long)this.dMP * eP / (long)var3.cMPFull) : 0;
            var5 = var3.cHPFull > 0 ? (int)((long)var3.cHP * eQ / (long)var3.cHPFull) : 0;
         } else {
            var7 = var3.cHPFull > 0 ? (int)((long)var3.cR * eQ / (long)var3.cHPFull) : 0;
            var4 = (int)((long)var3.cQ * eP / 100L);
            var5 = var3.cHPFull > 0 ? (int)((long)var3.cHP * eQ / (long)var3.cHPFull) : 0;
         }
         if (var7 < 0) var7 = 0; else if (var7 > (int)eQ) var7 = (int)eQ;
         if (var5 < 0) var5 = 0; else if (var5 > (int)eQ) var5 = (int)eQ;
         if (var4 < 0) var4 = 0; else if (var4 > (int)eP) var4 = (int)eP;

         if (Char.myCharz().bN > 0) {
            int var6 = Char.myCharz().bL * eO / Char.myCharz().bM;
            var1.drawImage(dw, 58, 29, 0);
            var1.setClip(83, 31, var6, 10);
            var1.drawImage(dy, 83, 31, 0);
            var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
            mFont.tahoma_7_white.drawString(var1, Char.myCharz().bK + ":" + Char.myCharz().bL + "/" + Char.myCharz().bM, 115, 29, 2);
         }

         if (var3.charID != Char.myCharz().charID) {
            var1.setClip(mGraphics.getImageWidth(dv) - 95, 0, 95, 100);
         }

         var1.drawImage(dv, 0, 0, 0);
         var1.setClip(83, 5, var7, 10);
         var1.drawImage(dz, 83, 5, 0);
         var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
         var1.setClip(83, 5, var5, 10);
         var1.drawImage(dx, 83, 5, 0);
         var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
         var1.setClip(83, 20, var4, 6);
         var1.drawImage(aF, 83, 20, 0);
         var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
         var1.setClip(83, 20, var4, 6);
         var1.drawImage(aE, 83, 20, 0);
         var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
         if (Char.myCharz().cMP == 0 && GameCanvas.gameTick % 10 > 5) {
            var1.setClip(83, 20, 2, 6);
            var1.drawImage(aF, 83, 20, 0);
            var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
         }

         String hpFormatted = StringUtils.formatNumberWithCommas((long)Char.myCharz().cHP);
         mFont.tahoma_7_white.drawString(var1, hpFormatted, 87, 5, 0, mFont.tahoma_7);
         String mpFormatted = StringUtils.formatNumberWithCommas((long)Char.myCharz().cMP);
         mFont.tahoma_7_white.drawString(var1, mpFormatted, 87, 18, 0, mFont.tahoma_7);
      }

   }

   public void w() {
      this.eB = this.eC = System.currentTimeMillis();
      this.eD = 180;
   }

   private static Char J() {
      for(int var0 = 0; var0 < vCharInMap.size(); ++var0) {
         Char var1;
         if ((var1 = (Char)vCharInMap.elementAt(var0)).cTypePk != 0) {
            return var1;
         }
      }

      return null;
   }

   private Char K() {
      for(int var1 = 0; var1 < vCharInMap.size(); ++var1) {
         Char var2;
         if ((var2 = (Char)vCharInMap.elementAt(var1)).cTypePk != 0 && var2 != J()) {
            return var2;
         }
      }

      return null;
   }

   public static void removeCharInMap(int var0) {
      for(int var1 = 0; var1 < vCharInMap.size(); ++var1) {
         if (((Char)vCharInMap.elementAt(var1)).charID == var0) {
            vCharInMap.removeElementAt(var1);
            --var1;
         }
      }

   }

   private void g(mGraphics var1) {
      if (!Char.isLoadingMap) {
         c(var1);
         if (GraphicsReducer.ShowHPMP(this, var1)) {
            return;
         }

         if (TileMap.mapID == 130 && J() != null && this.K() != null) {
            var1.translate(GameCanvas.w / 2 - 62, 0);
            this.a(var1, true, J());
            var1.translate(-(GameCanvas.w / 2 - 65), 0);
            this.a(var1, this.K());
            J().b(var1, 137, 25, 0);
            this.K().b(var1, GameCanvas.w - 15 - 122, 25, 2);
         } else if (this.x() && Char.myCharz().charFocus != null) {
            var1.translate(GameCanvas.w / 2 - 62, 0);
            this.a(var1, true, Char.myCharz().charFocus);
            var1.translate(-(GameCanvas.w / 2 - 65), 0);
            this.a(var1, Char.myCharz());
            Char.myCharz().b(var1, 137, 25, 0);
            Char.myCharz().charFocus.b(var1, GameCanvas.w - 15 - 122, 25, 2);
         } else if (M() && GameCanvas.w <= 320) {
            Char var3 = Char.myCharz();
            boolean var2 = true;
            var2 = true;
            var1.drawImage(fq, 1, 1, 0);
            int var5 = fl.getWidth();
            int var6 = fl.getHeight() / 2;
            int var4;
            if ((var4 = var3.cHPFull > 0 ? (int)((long)var3.cHP * (long)var5 / (long)var3.cHPFull) : 0) <= 0) {
               var4 = 1;
            } else if (var4 > var5) {
               var4 = var5;
            }

            var1.drawRegion(fl, 0, var6, var4, var6, 0, 4, 20, 0);
            if ((var4 = var3.cMPFull > 0 ? (int)((long)var3.cMP * (long)var5 / (long)var3.cMPFull) : 0) <= 0) {
               var4 = 1;
            } else if (var4 > var5) {
               var4 = var5;
            }

            var1.drawRegion(fl, 0, 0, var4, var6, 0, 4, 26, 0);
            var4 = 1 + fq.getWidth() / 2 + 1;
            mFont.tahoma_7_green2.drawString(var1, var3.cName, var4, 5, 2);
            if (var3.mobFocus != null) {
               if (var3.mobFocus.getTemplate() != null) {
                  mFont.tahoma_7_green2.drawString(var1, var3.mobFocus.getTemplate().name, var4, 33, 2);
               }
            } else if (var3.npcFocus != null) {
               mFont.tahoma_7_green2.drawString(var1, var3.npcFocus.template.name, var4, 33, 2);
            } else if (var3.charFocus != null) {
               mFont.tahoma_7_green2.drawString(var1, var3.charFocus.cName, var4, 33, 2);
            }
         } else {
            this.a(var1, true, Char.myCharz());
            if (Char.myCharz().i() == null && Char.myCharz().j() == null) {
               int var10003;
               if (Char.myCharz().mobFocus != null) {
                  if (Char.myCharz().mobFocus.getTemplate() != null) {
                     var10003 = this.eR / 2;
                     mFont.tahoma_7_green2.drawString(var1, Char.myCharz().mobFocus.getTemplate().name, var10003, 9, 2);
                  }

                  if (Char.myCharz().mobFocus.templateId != 0) {
                     mFont.tahoma_7_green2.drawString(var1, NinjaUtil.getMoneys((long)Char.myCharz().mobFocus.hp), this.eR / 2, 22, 2);
                  }
               } else if (Char.myCharz().npcFocus != null) {
                  var10003 = this.eR / 2;
                  mFont.tahoma_7_green2.drawString(var1, Char.myCharz().npcFocus.template.name, var10003, 9, 2);
                  if (Char.myCharz().npcFocus.template.npcTemplateId == 4) {
                     mFont.tahoma_7_green2.drawString(var1, gI().magicTree.currPeas + "/" + gI().magicTree.maxPeas, this.eR / 2, 22, 2);
                  }
               } else if (Char.myCharz().charFocus != null) {
                  var10003 = this.eR / 2;
                  mFont.tahoma_7_green2.drawString(var1, Char.myCharz().charFocus.cName, var10003, 9, 2);
                  mFont.tahoma_7_green2.drawString(var1, NinjaUtil.getMoneys((long)Char.myCharz().charFocus.cHP), this.eR / 2, 22, 2);
               } else {
                  var10003 = this.eR / 2;
                  mFont.tahoma_7_green2.drawString(var1, Char.myCharz().cName, var10003, 9, 2);
                  mFont.tahoma_7_green2.drawString(var1, NinjaUtil.getMoneys(Char.myCharz().cPower), this.eR / 2, 22, 2);
               }
            } else {
               mFont.tahoma_7_green2.drawString(var1, mResources.bw, this.eR / 2, 8, 2);
            }
         }

         var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
         if (this.x() && this.eD > 0) {
            this.eB = System.currentTimeMillis();
            if (this.eB - this.eC >= 1000L) {
               this.eC = System.currentTimeMillis();
               --this.eD;
            }

            mFont.tahoma_7b_white.drawString(var1, String.valueOf(this.eD), GameCanvas.w / 2, 13, 2, mFont.tahoma_7b_dark);
         }

         if (this.ed) {
            var1.drawImage(ItemMap.imageFlare, 40, 35, 33);
            --this.ee;
            if (this.ee < 0) {
               this.ee = 0;
               this.ed = false;
            }
         }
      }

   }

   public final boolean x() {
      return TileMap.a() && (Char.myCharz().cTypePk != 0 || TileMap.mapID == 130 && J() != null && this.K() != null);
   }

   public void setCharJump(int cvx) {
      if (Char.myCharz().cx - Char.myCharz().cxSend != 0 || Char.myCharz().cy - Char.myCharz().cySend != 0) {
         Service.gI().charMove();
      }

      Char.myCharz().cvy = -10;
      Char.myCharz().cvx = cvx;
      Char.myCharz().statusMe = 3;
      Char.myCharz().cp1 = 0;
   }

   private void h(mGraphics var1) {
      int var7;
      int var2;
      if (this.mobCapcha != null) {
         mGraphics var24 = var1;
         GameScr var23 = this;
         MobCapcha.a(var1, Char.myCharz().cx, Char.myCharz().cy);
         var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
         if (!GameCanvas.menu.showMenu && !GameCanvas.panel.isShow && ChatPopup.currChatPopup == null && GameCanvas.isTouch) {
            for(var7 = 0; var7 < var23.strCapcha.length(); ++var7) {
               var2 = (GameCanvas.w - var23.strCapcha.length() * em) / 2 + var7 * em + em / 2;
               if (var23.keyCapcha[var7] == -1) {
                  var24.drawImage(imgNut, var2, GameCanvas.h - 25, 3);
                  mFont.tahoma_7b_dark.drawString(var24, String.valueOf(var23.strCapcha.charAt(var7)), var2, GameCanvas.h - 30, 2);
               } else {
                  var24.drawImage(imgNutF, var2, GameCanvas.h - 25, 3);
                  mFont.tahoma_7b_green2.drawString(var24, String.valueOf(var23.strCapcha.charAt(var7)), var2, GameCanvas.h - 30, 2);
               }
            }
         }
      } else if (GameCanvas.currentDialog == null && ChatPopup.currChatPopup == null && !GameCanvas.menu.showMenu && !GameCanvas.panel.isShow && Char.myCharz().taskMaint.taskId != 0 && !ChatTextField.gI().isShow && GameCanvas.currentScreen != MoneyCharge.a) {
         long var4 = mSystem.currentTimeMillis() - this.dQ;
         var2 = 0;
         if (var4 < 10000L) {
            var2 = (int)(var4 * 20L / 10000L);
         }

         if (!GameCanvas.isTouch) {
            if (!GraphicsReducer.ImgSkill(var1, xSkill + xHP - 1, yHP - 1, mScreen.keyTouch == 10)) {
               var1.drawImage(mScreen.keyTouch == 10 ? imgSkill2 : imgSkill, xSkill + xHP - 1, yHP - 1, 0);
            }

            SmallImage.drawSmallImage(var1, 542, xSkill + xHP + 3, yHP + 3, 0, 0);
            mFont.number_gray.drawString(var1, "" + hpPotion, xSkill + xHP + 22, yHP + 15, 1);
            if (var4 < 10000L) {
               var1.setColor(2721889);
               var2 = (int)(var4 * 20L / 10000L);
               var1.fillRect(xSkill + xHP + 3, yHP + 3 + var2, 20, 20 - var2);
            }
         } else if (Char.myCharz().statusMe != 14) {
            if (gamePad.isSmallGamePad) {
               if (isAnalog != 1) {
                  var1.setColor(9670800);
                  var1.fillRect(xHP + 9, yHP + 10, 22, 20);
                  var1.setColor(16777215);
                  var1.fillRect(xHP + 9, yHP + 10 + (var2 != 0 ? 20 - var2 : 0), 22, var2 != 0 ? var2 : 20);

                  if (!GraphicsReducer.isOn()) {
                     var1.drawImage(mScreen.keyTouch == 10 ? dq : dp, xHP, yHP, 0);
                  }

                  mFont.tahoma_7_red.drawString(var1, "" + hpPotion, xHP + 20, yHP + 15, 2);
               } else if (isAnalog == 1) {

                  if (!GraphicsReducer.ImgSkill(var1, xSkill + xHP - 1, yHP - 1, mScreen.keyTouch == 10)) {
                     var1.drawImage(mScreen.keyTouch == 10 ? imgSkill2 : imgSkill, xSkill + xHP - 1, yHP - 1, 0);
                  }

                  SmallImage.drawSmallImage(var1, 542, xSkill + xHP + 3, yHP + 3, 0, 0);
                  mFont.number_gray.drawString(var1, "" + hpPotion, xSkill + xHP + 22, yHP + 13, 1);
                  if (var4 < 10000L) {
                     var1.setColor(2721889);
                     var2 = (int)(var4 * 20L / 10000L);
                     var1.fillRect(xSkill + xHP + 3, yHP + 3 + var2, 20, 20 - var2);
                  }
               }
            } else if (isAnalog != 1) {
               var1.setColor(9670800);
               var1.fillRect(xHP + 9, yHP + 10 - 6, 22, 20);
               var1.setColor(16777215);
               var1.fillRect(xHP + 9, yHP + 10 + (var2 != 0 ? 20 - var2 : 0) - 6, 22, var2 != 0 ? var2 : 20);

               if (!GraphicsReducer.isOn()) {
                  var1.drawImage(mScreen.keyTouch == 10 ? dq : dp, xHP, yHP - 6, 0);
               }

               mFont.tahoma_7_red.drawString(var1, "" + hpPotion, xHP + 20, yHP + 15 - 6, 2);
            } else {
               var1.setColor(9670800);
               var1.fillRect(xHP + 10, yHP + 10 - 6, 20, 18);
               var1.setColor(16777215);
               var1.fillRect(xHP + 10, yHP + 10 + (var2 != 0 ? 20 - var2 : 0) - 6, 20, var2 != 0 ? var2 : 18);
               var1.drawImage(mScreen.keyTouch == 10 ? ds : dr, xHP + 20, yHP + 20 - 6, 3);
               mFont.tahoma_7_red.drawString(var1, "" + hpPotion, xHP + 20, yHP + 15 - 6, 2);
            }
         }

         if (isHaveSelectSkill) {
            Skill[] var19 = GameCanvas.isTouch ? onScreenSkill : keySkill;
            if (!GameCanvas.isTouch) {
               var1.setColor(11152401);
               var1.fillRect(xSkill + xHP + 2, yHP - 10 + 6, 20, 10);
               mFont.tahoma_7_white.drawString(var1, "*", xSkill + xHP + 12, yHP - 8 + 6, 2);
            }

            int var3 = GameCanvas.isTouch ? this.ea : var19.length;

            for(int var20 = 0; var20 < var3; ++var20) {
               if (!GameCanvas.isTouch) {
                  String[] var5 = TField.g ? new String[]{"Q", "W", "E", "R", "T"} : new String[]{"7", "8", "9", "1", "3"};
                  var1.setColor(11152401);
                  var1.fillRect(xSkill + xS[var20] + 2, yS[var20] - 10 + 8, 20, 10);
                  mFont.tahoma_7_white.drawString(var1, var5[var20], xSkill + xS[var20] + 12, yS[var20] - 10 + 6, 2);
               }

               Skill var21;
               if ((var21 = var19[var20]) != Char.myCharz().myskill && !GraphicsReducer.ImgSkill(var1, xSkill + xS[var20] - 1, yS[var20] - 1, false)) {
                  var1.drawImage(imgSkill, xSkill + xS[var20] - 1, yS[var20] - 1, 0);
               }

               if (var21 != null) {
                  if (var21 == Char.myCharz().myskill) {
                     if (!GraphicsReducer.ImgSkill(var1, xSkill + xS[var20] - 1, yS[var20] - 1, true)) {
                        var1.drawImage(imgSkill2, xSkill + xS[var20] - 1, yS[var20] - 1, 0);
                     }

                     if (GameCanvas.isTouch) {
                        var1.drawRegion(Mob.imgHP, 0, 12, 9, 6, 0, xSkill + xS[var20] + 8, yS[var20] - 7, 0);
                     }
                  }

                  int var10001 = xSkill + xS[var20] + 13;
                  var7 = yS[var20] + 13;
                  SmallImage.drawSmallImage(var1, var21.template.iconId, var10001, var7, 0, StaticObj.f);
                  long var17;
                  if ((var17 = System.currentTimeMillis() - var21.lastTimeUseThisSkill) < (long)var21.coolDown) {
                     var1.setColor(2721889);
                     if (var21.paintCanNotUseSkill && GameCanvas.gameTick % 6 > 2) {
                        var1.setColor(876862);
                     }

                     int var22 = (int)(var17 * 20L / (long)var21.coolDown);
                     var1.fillRect(var10001 - 10, var7 - 10 + var22, 20, 20 - var22);
                  } else {
                     var21.paintCanNotUseSkill = false;
                  }

                  if (var20 == this.eb && GameCanvas.gameTick % 10 > 5 || var20 == this.ef) {
                     var1.drawImage(ItemMap.imageFlare, xSkill + xS[var20] + 13, yS[var20] + 14, 3);
                  }

                  float remainingTime = (float)((long)var21.coolDown - var17) / 1000.0F;
                  if (remainingTime > 0.0F) {
                     int timeInt = (int)(remainingTime * 10.0F);
                     String cooldownText = timeInt / 10 + "." + timeInt % 10;
                     mFont.tahoma_7_white.drawString(var1, cooldownText, var10001, var7 - 5, 2, mFont.tahoma_7);
                  }
               }
            }
         }

         if (isAnalog != 0 && Char.myCharz().statusMe != 14) {
            var1.drawImage(mScreen.keyTouch == 5 ? du : dt, xF + 20, yF + 20, 3);
            gamePad.a(var1);
            var1.drawImage(mScreen.keyTouch == 13 ? _do : dn, ev + 20, ew + 20, 3);
         }
      }

   }

   public static void startFlyText(String var0, int var1, int var2, int var3, int var4, int var5) {
      var3 = -1;

      int var6;
      for(var6 = 0; var6 < 5; ++var6) {
         if (bH[var6] == -1) {
            var3 = var6;
            break;
         }
      }

      if (var3 != -1) {
         bI[var3] = var5;
         bE[var3] = var0;
         bF[var3] = var1;
         bG[var3] = var2;
         eF[var3] = 0;
         eG[var3] = var4 < 0 ? -5 : 5;
         bH[var3] = 0;
         eH[var3] = 0;
         eE[var3] = 10;

         for(var6 = 0; var6 < 5; ++var6) {
            if (bH[var6] != -1 && var3 != var6 && eG[var3] < 0 && Res.g(bF[var3] - bF[var6]) <= 20 && eE[var3] == eE[var6]) {
               int[] var10000 = eE;
               var10000[var3] += 10;
            }
         }
      }

   }

   public static final boolean a(int var0, int var1, int var2) {
      int var3 = eK[0] == -1 ? 0 : 1;
      if (eK[var3] != -1) {
         return false;
      } else {
         eK[var3] = 0;
         eM[var3] = var2;
         eI[var3] = var0;
         eJ[var3] = var1;
         return true;
      }
   }

   private static void i(mGraphics var0) {
      for(int var1 = 0; var1 < 2; ++var1) {
         if (eK[var1] != -1) {
            if (eM[var1] == 1) {
               var0.drawImage(eN[eL[var1]], eI[var1], eJ[var1], 3);
            } else {
               var0.drawRegion(eN[eL[var1]], 0, 0, mGraphics.getImageWidth(eN[eL[var1]]), mGraphics.getImageHeight(eN[eL[var1]]), 2, eI[var1], eJ[var1], 3);
            }
         }
      }

   }

   private boolean L() {
      if (!GameCanvas.f && GameCanvas.currentScreen == gI()) {
         return true;
      } else if (!GameCanvas.isTouch) {
         return true;
      } else if (ChatTextField.gI().isShow) {
         return true;
      } else if (InfoDlg.a) {
         return true;
      } else {
         return GameCanvas.currentDialog != null || ChatPopup.currChatPopup != null || GameCanvas.menu.showMenu || GameCanvas.panel.isShow;
      }
   }

   public static void d(int var0, int var1) {
      if (GameCanvas.w == 128 || GameCanvas.h <= 208) {
         var0 = 126;
         var1 = 160;
      }

      bL = var0;
      bM = var1;
      bK = f - var0 / 2;
      bJ = cm - var1 / 2;
      if (GameCanvas.isTouch) {
         if (GameCanvas.h <= 240) {
            bJ -= 10;
         }

         if (GameCanvas.isTouch && !GameCanvas.g && GameCanvas.currentScreen instanceof GameScr) {
            bL = 310;
            bK = d / 2 - bL / 2;
         }
      }

      if (bJ < -10) {
         bJ = -10;
      }

      if (GameCanvas.h > 208 && bJ < 0) {
         bJ = 0;
      }

      if (GameCanvas.h == 208 && bJ < 10) {
         bJ = 10;
      }

   }

   public static void loadImg() {
      TileMap.e();
   }

   public static int z() {
      int var0;
      if (Char.myCharz().taskMaint == null) {
         var0 = -1;
      } else {
         var0 = ac[Char.myCharz().taskMaint.index];
      }

      return var0;
   }

   public static byte A() {
      byte var0 = 0;
      if (Char.myCharz().taskMaint == null) {
         var0 = -1;
      } else {
         int var10001 = ab.length;
         if (Char.myCharz().taskMaint.index <= var10001 - 1) {
            var0 = (byte)ab[Char.myCharz().taskMaint.index];
         }
      }

      return var0;
   }

   public void onChatFromMe(String var1, String var2) {
      ChatTextField.gI().isShow = false;
      if (var2.equals(mResources.chat_player)) {
         if (info2.h != Char.myCharz().charID) {
            Service.gI().chatPlayer(var1, info2.h);
         }
      } else if (!var1.equals("")) {
         if (var1.equals("pingABCD")) {
            Service.gI().sendCheckController();
            Service.gI().sendCheckMap();
            bO = !bO;
         }

         if (var1.equals("icon")) {
            Res.b = !Res.b;
         }

         if (var1.equals("big")) {
            Res.c = !Res.c;
         }

         Service.gI().chat(var1);
      }

   }

   public void onCancelChat() {
   }

   public void a(Message var1) {
      InfoDlg.hide();

      try {
         this.zones = new int[var1.reader().readByte()];
         this.S = new int[this.zones.length];
         this.numPlayer = new int[this.zones.length];
         this.U = new int[this.zones.length];
         this.V = new int[this.zones.length];
         this.X = new String[this.zones.length];
         this.W = new int[this.zones.length];
         this.Y = new String[this.zones.length];

         for(int var2 = 0; var2 < this.zones.length; ++var2) {
            this.zones[var2] = var1.reader().readByte();
            this.S[var2] = var1.reader().readByte();
            this.numPlayer[var2] = var1.reader().readByte();
            this.U[var2] = var1.reader().readByte();
            if (var1.reader().readByte() == 1) {
               this.X[var2] = var1.reader().readUTF();
               this.V[var2] = var1.reader().readInt();
               this.Y[var2] = var1.reader().readUTF();
               this.W[var2] = var1.reader().readInt();
            }
         }
      } catch (Exception var3) {
         var3.printStackTrace();
      }

      GameCanvas.panel.setTypeZone();
      GameCanvas.panel.show();
   }

   private void startYesNoPopUp(String var1, Command var2, Command var3) {
      this.popUpYesNo = new PopUpYesNo();
      this.popUpYesNo.setPopUp(var1, var2, var3);
   }

   public void a(int var1, String var2, byte var3) {
      Char var4;
      if ((var4 = findCharInMap(var1)) != null) {
         if (var3 == 3) {
            this.startYesNoPopUp(var2, new Command(mResources.OK, 2000, var4), new Command(mResources.CLOSE, 2009, var4));
         }

         if (var3 == 4) {
            this.startYesNoPopUp(var2, new Command(mResources.OK, 2005, var4), new Command(mResources.CLOSE, 2009, var4));
         }
      }

   }

   public void giaodich(int var1) {
      Char var2;
      if ((var2 = findCharInMap(var1)) != null) {
         this.startYesNoPopUp(var2.cName + mResources.eB, new Command(mResources.YES, 11114, var2), new Command(mResources.NO, 2009, var2));
      }

   }

   public static void a(int var0, byte var1) {
      if (H.size() == 0) {
         Service.gI().getFlag((byte)2, var1);
         Res.outz("getFlag1");
      } else {
         int var2;
         PKFlag var3;
         if (var0 == Char.myCharz().charID) {
            Res.outz("my cflag: isme");
            Char.myCharz();
            if (Char.a(var1)) {
               Res.outz("my cflag: true");

               for(var2 = 0; var2 < H.size(); ++var2) {
                  if ((var3 = (PKFlag)H.elementAt(var2)) != null && var3.a == var1) {
                     Res.outz("my cflag: cflag==");
                     Char.myCharz().flagImage = var3.b;
                  }
               }

               return;
            }

            Char.myCharz();
            if (!Char.a(var1)) {
               Res.outz("my cflag: false");
               Service.gI().getFlag((byte)2, var1);
               return;
            }
         } else {
            Res.outz("my cflag: not me");
            if (findCharInMap(var0) != null) {
               findCharInMap(var0);
               if (Char.a(var1)) {
                  Res.outz("my cflag: true");

                  for(var2 = 0; var2 < H.size(); ++var2) {
                     if ((var3 = (PKFlag)H.elementAt(var2)) != null && var3.a == var1) {
                        Res.outz("my cflag: cflag==");
                        findCharInMap(var0).flagImage = var3.b;
                     }
                  }

                  return;
               }

               findCharInMap(var0);
               if (!Char.a(var1)) {
                  Res.outz("my cflag: false");
                  Service.gI().getFlag((byte)2, var1);
               }
            }
         }
      }

   }

   public void a(int var1, Object var2) {
      Res.outz("PERFORM WITH ID GameScr = " + var1);
      Skill var4;
      ClanObject var5;
      int var9;
      Char var10;
      switch (var1) {
         case 1:
            GameCanvas.endDlg();
            return;
         case 2:
            GameCanvas.menu.showMenu = false;
            return;
         case 2000:
            this.popUpYesNo = null;
            if ((Char)var2 == null) {
               Service.gI().a((byte)1, (byte)3, -1);
               return;
            }

            Service.gI().a((byte)1, (byte)3, ((Char)var2).charID);
            Service.gI().charMove();
            return;
         case 2001:
            GameCanvas.endDlg();
            return;
         case 2003:
            GameCanvas.endDlg();
            InfoDlg.a();
            Service.gI().a((byte)0, (byte)3, Char.myCharz().charFocus.charID);
            return;
         case 2004:
            GameCanvas.endDlg();
            Service.gI().a((byte)0, (byte)4, Char.myCharz().charFocus.charID);
            return;
         case 2005:
            GameCanvas.endDlg();
            this.popUpYesNo = null;
            if ((Char)var2 == null) {
               Service.gI().a((byte)1, (byte)4, -1);
               return;
            }

            Service.gI().a((byte)1, (byte)4, ((Char)var2).charID);
            return;
         case 2006:
            GameCanvas.endDlg();
            Service.gI().a((byte)2, (byte)4, Char.myCharz().charFocus.charID);
            return;
         case 2007:
            GameCanvas.endDlg();
         case 12006:
            GameMidlet.instance.exit();
            break;
         case 2009:
            this.popUpYesNo = null;
            return;
         case 8002:
            this.a(false, true);
            GameCanvas.clearKeyHold();
            GameCanvas.clearKeyPressed();
            return;
         case 11000:
            GameCanvas.panel.setTypeMain();
            GameCanvas.panel.show();
            return;
         case 11001:
            Char.myCharz().findNextFocusByKey();
            return;
         case 11002:
            GameCanvas.panel.hide();
            return;
         case 11038:
            MyVector var12;
            (var12 = new MyVector("")).addElement(new Command(mResources.aW[1], 110381));
            var12.addElement(new Command(mResources.aW[2], 110382));
            var12.addElement(new Command(mResources.aW[3], 110383));
            GameCanvas.menu.startAt(var12);
            return;
         case 11057:
            Effect2.vEffect2Out.removeAllElements();
            Effect2.vEffect2.removeAllElements();
            Npc var11;
            if ((var11 = (Npc)var2).dh == 0) {
               Service.gI().confirmMenu((short)var11.template.npcTemplateId, (byte)GameCanvas.menu.menuSelectedItem);
               return;
            }

            if (GameCanvas.menu.menuSelectedItem == 0) {
               Service.gI().pickItem(var11.dh);
               return;
            }
            break;
         case 11059:
            Skill var13 = onScreenSkill[this.eb];
            this.b(var13, false);
            super.center = null;
            return;
         case 11067:
            if (TileMap.zoneID != 0) {
               Service.gI().requestChangeZone(0);
               InfoDlg.a();
               return;
            }

            info1.addInfo(mResources.aU, 0);
            return;
         case 11111:
            if (Char.myCharz().charFocus == null) {
               return;
            }

            InfoDlg.a();
            if (GameCanvas.panel.R.size() <= 0) {
               Char.myCharz();
               this.E();
            }

            GameCanvas.panel.a(Char.myCharz().charFocus);
            GameCanvas.panel.show();
            Service.gI().getPlayerMenu(Char.myCharz().charFocus.charID);
            Service.gI().x(Char.myCharz().charFocus.charID);
            return;
         case 11112:
            var10 = (Char)var2;
            Service.gI().friend((byte)1, var10.charID);
            return;
         case 11113:
            if ((var10 = (Char)var2) != null) {
               Service.gI().giaodich((byte)0, var10.charID, (byte)-1, -1);
               return;
            }
            break;
         case 11114:
            this.popUpYesNo = null;
            if ((var10 = (Char)var2) == null) {
               return;
            }

            Service.gI().giaodich((byte)1, var10.charID, (byte)-1, -1);
            return;
         case 11115:
            if (Char.myCharz().charFocus == null) {
               return;
            }

            InfoDlg.a();
            Service.gI().a(Char.myCharz().charFocus.charID, (short)Char.myCharz().charFocus.M);
            return;
         case 11120:
            Object[] var7;
            Skill var8 = (Skill)(var7 = (Object[])((Object[])var2))[0];
            var1 = Integer.parseInt((String)var7[1]);

            for(var9 = 0; var9 < onScreenSkill.length; ++var9) {
               if (onScreenSkill[var9] == var8) {
                  onScreenSkill[var9] = null;
               }
            }

            onScreenSkill[var1] = var8;
            B();
            return;
         case 11121:
            Object[] var3;
            var4 = (Skill)(var3 = (Object[])((Object[])var2))[0];
            int var6 = Integer.parseInt((String)var3[1]);

            for(var9 = 0; var9 < keySkill.length; ++var9) {
               if (keySkill[var9] == var4) {
                  keySkill[var9] = null;
               }
            }

            keySkill[var6] = var4;
            C();
            return;
         case 12000:
            Service.gI().a((byte)1, (byte)-1, (String)((String)null));
            return;
         case 12001:
            GameCanvas.endDlg();
            return;
         case 12002:
            GameCanvas.endDlg();
            var5 = (ClanObject)var2;
            Service.gI().a((byte)1, (int)-1, (int)var5.a, (int)var5.b);
            this.popUpYesNo = null;
            return;
         case 12003:
            var5 = (ClanObject)var2;
            GameCanvas.endDlg();
            Service.gI().a((byte)2, (int)-1, (int)var5.a, (int)var5.b);
            this.popUpYesNo = null;
            return;
         case 12004:
            var4 = (Skill)var2;
            this.b(var4, true);
            Char.myCharz();
            return;
         case 12005:
            if (GameCanvas.serverScr == null) {
               GameCanvas.serverScr = new ServerScr();
            }

            GameCanvas.serverScr.switchToMe();
            GameCanvas.endDlg();
            return;
         case 110001:
            GameCanvas.panel.setTypeMain();
            GameCanvas.panel.show();
            return;
         case 110004:
            GameCanvas.menu.showMenu = false;
            return;
         case 110382:
            Service.gI().returnTownFromDead();
            return;
         case 110383:
            Service.gI().wakeUpFromDead();
            return;
         case 110391:
            Service.gI().a((byte)0, (int)Char.myCharz().charFocus.charID, (int)-1, (int)-1);
            return;
         case 888351:
            Service.gI().petStatus((byte)5);
            GameCanvas.endDlg();
            return;
      }

   }

   public void b(String var1, String var2) {
      var1 = var1;
      this.eY = new int[var1.length()];
      this.eZ = new int[var1.length()];
      this.fa = new int[var1.length()];
      this.fb = new int[var1.length()];
      this.fc = new int[var1.length()];

      for(int var3 = 0; var3 < var1.length(); ++var3) {
         this.eY[var3] = Short.parseShort(var1.substring(var3, var3 + 1));
         this.eZ[var3] = Res.random(0, 11);
         this.fa[var3] = 1;
         this.fc[var3] = 0;
      }

      this.ff = 100;
      this.fd = 0;
      this.fe = var2;
      ei = ej = mSystem.currentTimeMillis();
   }

   public void chatvip(String var1) {
      if (!this.fi) {
         this.fh = mFont.tahoma_7b_yellowSmall.getWidth(var1);
         this.fg = GameCanvas.w;
         this.fi = true;
      }

      if (var1.startsWith("!")) {
         var1 = var1.substring(1, var1.length());
         this.bQ = true;
      }

      if (var1.startsWith("BOSS")) {
         try {
            if (Boss.listBosses == null) {
               Boss.listBosses = new CollectionsLib.ArrayList();
            }

            Boss newBoss = new Boss(var1);
            if (newBoss.NameBoss != null && newBoss.MapId != -1) {
               Boss.listBosses.add(newBoss);

               while(Boss.listBosses.size() > 4) {
                  Boss.listBosses.remove(0);
               }
            }
         } catch (Exception var3) {
            var3.printStackTrace();
         }
      }

      eX.addElement(var1);
   }

   public void b(String var1) {
      this.fj = var1;
      this.fk = mFont.tahoma_7.splitFontArray(this.fj, 500);
   }

   private static boolean M() {
      return TileMap.c() && bY.a == 0;
   }

   private static void a(mGraphics var0, int var1, int var2, int var3) {
      if (bY != null && !a && isPaintRada == 1 && !GameCanvas.panel.isShow && M()) {
         if (var3 < fn.a + (fm.a << 2)) {
            var3 = fn.a + (fm.a << 2);
         }

         if (var1 > GameCanvas.w - var3 / 2) {
            var1 = GameCanvas.w - var3 / 2;
         }

         if (var1 < mGraphics.getImageWidth(fq) + var3 / 2 + 10) {
            var1 = mGraphics.getImageWidth(fq) + var3 / 2 + 10;
         }

         var2 = fm.b;
         int var4 = var2 + 0 + mGraphics.getImageHeight(fp) / 2 + 2;
         int var5 = fn.a;
         int var6 = var3 / 2 - var5 / 2;
         var3 = var1 - var3 / 2;
         int var7 = var1 + var5 / 2;
         int var8;
         int var9 = (var8 = var6 - fm.a) / fm.a;
         if (var8 % fm.a > 0) {
            ++var9;
         }

         for(int var10 = 0; var10 < var9; ++var10) {
            if (var10 < var9 - 1) {
               fm.a(1, var3 + fm.a + var10 * fm.a, 3, 0, 0, var0);
            } else {
               fm.a(1, var3 + var8, 3, 0, 0, var0);
            }

            if (var10 < var9 - 1) {
               fm.a(1, var7 + var10 * fm.a, 3, 0, 0, var0);
            } else {
               fm.a(1, var7 + var8 - fm.a, 3, 0, 0, var0);
            }
         }

         fm.a(0, var3, 3, 2, 0, var0);
         fm.a(0, var7 + var8, 3, 0, 0, var0);
         int var12;
         byte var13;
         byte var11;
         if (bY.c > 0) {
            var13 = 2;
            var11 = 3;
            if (bY.e == 4) {
               var13 = 4;
               var11 = 5;
            }

            if ((var12 = bY.c * var6 / bY.b) < 0) {
               var12 = 0;
            }

            if (var12 > var6) {
               var12 = var6;
            }

            var0.setClip(var3 + var6 - var12, 3, var12, var2);

            for(var12 = 0; var12 < var9; ++var12) {
               if (var12 < var9 - 1) {
                  fm.a(var11, var3 + fm.a + var12 * fm.a, 3, 0, 0, var0);
               } else {
                  fm.a(var11, var3 + var8, 3, 0, 0, var0);
               }
            }

            fm.a(var13, var3, 3, 2, 0, var0);
            GameCanvas.a(var0);
         }

         if (bY.d > 0) {
            var13 = 2;
            var11 = 3;
            if (bY.f == 4) {
               var13 = 4;
               var11 = 5;
            }

            if ((var12 = bY.d * var6 / bY.b) < 0) {
               var12 = 0;
            }

            if (var12 > var6) {
               var12 = var6;
            }

            var0.setClip(var7, 3, var12, var2);

            for(var12 = 0; var12 < var9; ++var12) {
               if (var12 < var9 - 1) {
                  fm.a(var11, var7 + var12 * fm.a, 3, 0, 0, var0);
               } else {
                  fm.a(var11, var7 + var8 - fm.a, 3, 0, 0, var0);
               }
            }

            fm.a(var13, var7 + var8, 3, 0, 0, var0);
            GameCanvas.a(var0);
         }

         fn.a(0, var1 - var5 / 2, 0, 0, 0, var0);
         String var14 = mSystem.a(bY.n, bY.m, true, false);
         mFont.tahoma_7b_yellow.drawString(var0, var14, var1 + 1, 0 + fn.b / 2 - mFont.tahoma_7b_green2.getWidth() / 2, 2);
         Panel.b(bY.e, 1).b(var0, bY.j, var1 - 5, var4 + 5, 1, mFont.tahoma_7b_dark);
         Panel.b(bY.f, 1).b(var0, bY.k, var1 + 5, var4 + 5, 0, mFont.tahoma_7b_dark);
         if (bY.a != 0) {
            int var15 = 0 + var2 / 2 - 2;
            mFont.w.drawString(var0, "" + bY.c, var3 + var6 / 2, var15, 2);
            mFont.w.drawString(var0, "" + bY.d, var7 + var6 / 2, var15, 2);
         }

         var0.drawImage(fo, var1, 0 + fn.b + 2, 3);
         if (bY.a == 0) {
            a(var0, bY.g, bY.h, var1 - 13, bY.i, var1 + 13, var4);
         }
      }

   }

   private static void a(mGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6) {
      if (fp != null) {
         int var7 = mGraphics.getImageHeight(fp) / 2;

         int var8;
         byte var9;
         for(var8 = 0; var8 < var1; ++var8) {
            var9 = 0;
            if (var8 < var2) {
               var9 = 1;
            }

            var0.drawRegion(fp, 0, var9 * var7, mGraphics.getImageWidth(fp), var7, 0, var3 - var8 * (var7 + 1), var6, 3);
         }

         for(var8 = 0; var8 < var1; ++var8) {
            var9 = 0;
            if (var8 < var4) {
               var9 = 1;
            }

            var0.drawRegion(fp, 0, var9 * var7, mGraphics.getImageWidth(fp), var7, 0, var5 + var8 * (var7 + 1), var6, 3);
         }
      }

   }

   public static void a(int var0, int var1, int var2, int var3, int var4, int var5, int var6, short var7, Point[] var8) {
      a(new Effect_End(var0, var1, var2, var3, var4, var5, var6, var7, var8));
   }

   public static void a(int var0, int var1, int var2, Char var3, Point var4, int var5, short var6, short var7) {
      a(new Effect_End(var0, var1, var2, var3.Z(), var4, var5, var6, var7));
   }

   private static void a(Effect_End var0) {
      if (var0.a == 0) {
         EffectManager.a(var0);
      } else if (var0.a == 1) {
         EffectManager.b(var0);
      } else if (var0.a == 2) {
         EffectManager.c(var0);
      } else {
         EffectManager.d(var0);
      }

   }

   private static void j(mGraphics var0) {
      var0.setColor(8421504);
      var0.fillRect(0, GameCanvas.h - 2, GameCanvas.w, 2);
      int var1 = (int)(Char.myCharz().Z * (long)GameCanvas.w / 10000L);
      var0.setColor(16777215);
      var0.fillRect(0, GameCanvas.h - 2, var1, 2);
      var0.setColor(0);
      var1 = GameCanvas.w / 10;

      for(int var2 = 1; var2 < 10; ++var2) {
         var0.fillRect(var2 * var1, GameCanvas.h - 2, 1, 2);
      }

   }

   static {
      new MyVector("vPtMap");
      B = new MyVector("vFriend");
      C = new MyVector("vEnemies");
      vCharInMap = new MyVector("vCharInMap");
      vItemMap = new MyVector("vItemMap");
      ct = new MyVector("vMobAttack");
      new MyVector("vSet");
      vMob = new MyVector("vMob");
      vNpc = new MyVector("vNpc");
      H = new MyVector("vFlag");
      cu = 0;
      J = -1;
      cv = 0;
      scrInfo = new Scroll();
      scrMain = new Scroll();
      new MyVector("vItemUpGrade");
      M = false;
      cy = false;
      cz = false;
      cA = false;
      cB = false;
      cC = false;
      cD = false;
      isHaveSelectSkill = false;
      isPaintTask = false;
      cE = false;
      cF = false;
      cG = false;
      cH = false;
      cI = false;
      cJ = false;
      cK = false;
      cL = false;
      cM = false;
      cN = false;
      cO = false;
      cP = false;
      cQ = false;
      cR = false;
      cS = false;
      cT = false;
      cU = false;
      cV = false;
      cW = false;
      cX = false;
      cY = false;
      cZ = false;
      da = false;
      db = false;
      dc = false;
      dd = false;
      de = false;
      df = false;
      dg = false;
      dh = false;
      ad = mSystem.load("/mainImage/myTexture2dstat.png");
      ae = mSystem.load("/mainImage/myTexture2dlineColor20.png");
      af = mSystem.load("/mainImage/myTexture2dlineColor21.png");
      ag = mSystem.load("/mainImage/myTexture2dlineColor22.png");
      ah = mSystem.load("/mainImage/myTexture2dlineColor00.png");
      ai = mSystem.load("/mainImage/myTexture2dlineColor01.png");
      aj = mSystem.load("/mainImage/myTexture2dlineColor02.png");
      aB = 0;
      info1 = new InfoMe();
      info2 = new InfoMe();
      gamePad = new GamePad();
      isAnalog = 0;
      fm = new FrameImage(mSystem.load("/mainImage/i_pve_bar_0.png"), 6, 15);
      fn = new FrameImage(mSystem.load("/mainImage/i_pve_bar_1.png"), 38, 21);
      fo = mSystem.load("/mainImage/i_vs.png");
      fp = mSystem.load("/mainImage/i_charlife.png");
      fl = mSystem.load("/mainImage/i_hp.png");
      fq = mSystem.load("/mainImage/i_khung.png");
      imgLbtn = mSystem.load("/mainImage/myTexture2dbtnl.png");
      imgLbtnFocus = mSystem.load("/mainImage/myTexture2dbtnlf.png");
      imgLbtnFocus2 = mSystem.load("/mainImage/myTexture2dbtnl2.png");
      imgLbtn2 = mSystem.load("/mainImage/myTexture2dbtnlf2.png");
      dv = mSystem.load("/mainImage/myTexture2dpanel.png");
      dw = mSystem.load("/mainImage/panel2.png");
      dx = mSystem.load("/mainImage/myTexture2dHP.png");
      dy = mSystem.load("/mainImage/SP.png");
      dz = mSystem.load("/mainImage/myTexture2dhpLost.png");
      aF = mSystem.load("/mainImage/myTexture2dmpLost.png");
      aE = mSystem.load("/mainImage/myTexture2dMP.png");
      imgSkill = mSystem.load("/mainImage/myTexture2dskill.png");
      imgSkill2 = mSystem.load("/mainImage/myTexture2dskill2.png");
      imgMenu = mSystem.load("/mainImage/myTexture2dmenu.png");
      dn = mSystem.load("/mainImage/myTexture2dfocus.png");
      aG = mSystem.load("/mainImage/tm-do.png");
      aH = mSystem.load("/mainImage/tm-vang.png");
      aI = mSystem.load("/mainImage/tm-xam.png");
      aJ = mSystem.load("/mainImage/tm-xanh.png");
      if (GameCanvas.isTouch) {
         mSystem.load("/mainImage/myTexture2darrow.png");
         mSystem.load("/mainImage/myTexture2darrow2.png");
         dl = mSystem.load("/mainImage/myTexture2dchat.png");
         dm = mSystem.load("/mainImage/myTexture2dchat2.png");
         _do = mSystem.load("/mainImage/myTexture2dfocus2.png");
         dp = mSystem.load("/mainImage/myTexture2dPea0.png");
         dq = mSystem.load("/mainImage/myTexture2dPea1.png");
         az = mSystem.load("/mainImage/myTexture2danalog1.png");
         aA = mSystem.load("/mainImage/myTexture2danalog2.png");
         dr = mSystem.load("/mainImage/myTexture2dPea2.png");
         ds = mSystem.load("/mainImage/myTexture2dPea3.png");
         dt = mSystem.load("/mainImage/myTexture2dfirebtn0.png");
         du = mSystem.load("/mainImage/myTexture2dfirebtn1.png");
      }

      isAnalog = Rms.loadRMSInt("analog") == 1 ? 1 : 0;
      gamePad = new GamePad();
      byte[] var0 = Rms.loadRMS("NRdataVersion");
      byte[] var1 = Rms.loadRMS("NRmapVersion");
      byte[] var2 = Rms.loadRMS("NRskillVersion");
      byte[] var3 = Rms.loadRMS("NRitemVersion");
      if (var0 != null) {
         vcData = var0[0];
      }

      if (var1 != null) {
         vcMap = var1[0];
      }

      if (var2 != null) {
         vcSkill = var2[0];
      }

      if (var3 != null) {
         vcItem = var3[0];
      }

      keySkill = new Skill[10];
      onScreenSkill = new Skill[10];
      dR = mSystem.load("/bg/trans.png");
      dY = 0;
      imgNut = mSystem.load("/mainImage/myTexture2dnut.png");
      imgNutF = mSystem.load("/mainImage/myTexture2dnutF.png");
      bs = true;
      en = new int[]{1, -1, 1, -1};
      eo = new int[]{1, -1, -1, 1};
      textTime = new MyVector("");
      arrow = mSystem.load("/mainImage/myTexture2darrow3.png");
      bF = new int[5];
      bG = new int[5];
      eF = new int[5];
      eG = new int[5];
      bH = new int[5];
      bE = new String[5];
      eE = new int[5];
      eH = new int[5];
      bI = new int[8];

      for(int var4 = 0; var4 < 5; ++var4) {
         bH[var4] = -1;
      }

      bL = 140;
      bM = 160;
      bN = false;
      bO = false;
      eX = new Vector();
   }
}
