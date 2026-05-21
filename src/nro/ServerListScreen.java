package nro;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import main.GameCanvas;
import main.GameMidlet;

public final class ServerListScreen extends mScreen implements IActionListener {
   public static String[] a;
   public static String[] b;
   public static byte c;
   public static boolean[] d;
   public static short[] e;
   private static int w;
   public static boolean isWait;
   public static byte[] g;
   private Command[] x;
   private static Command cmdDeleteRMS;
   private int z;
   private static String A = "Vũ trụ 1:dragon1.teamobi.com:14445:0,Vũ trụ 2:dragon2.teamobi.com:14445:0,Vũ trụ 3:dragon3.teamobi.com:14445:0,Vũ trụ 4:dragon4.teamobi.com:14445:0,Vũ trụ 5:dragon5.teamobi.com:14445:0,Vũ trụ 6:dragon6.teamobi.com:14445:0,Vũ trụ 7:dragon7.teamobi.com:14445:0,Vũ trụ 8:dragon10.teamobi.com:14446:0,Vũ trụ 9:dragon10.teamobi.com:14447:0,Vũ trụ 10:dragon10.teamobi.com:14445:0,Vũ trụ 11:dragon11.teamobi.com:14445:0,Võ đài liên vũ trụ:dragonwar.teamobi.com:20000:0,Universe 1:dragon.indonaga.com:14445:1,Naga:dragon.indonaga.com:14446:2,0,0";
   private static String B;
   private static String C;
   private static String D;
   private static String E;
   private static String F;
   public static String h;
   public static boolean stopDownload;
   public static String j;
   public static int k;
   public static boolean l;
   private static int G;
   public static int[] m;
   public static int ipSelect;
   private static int H;
   public static boolean bigOk;
   public static int percent;
   public static int nBig;
   public static int demPercent;
   public static boolean s;
   private static Command I;
   public static int t;
   public static boolean loadScreen;
   public static boolean v;

   public ServerListScreen() {
      System.getProperty("com.sonyericsson.imei");
      this.k();
      if (!GameCanvas.isTouch) {
         w = 0;
         this.l();
      }

      GameScr.loadCamera(-1, -1);
      GameScr.cmx = 100;
      GameScr.cmy = 200;
      createDeleteRMS();
      boolean var1 = false;
      if (var1) {
         h = F;
         if (mSystem.typeClient == 1) {
            h = F;
         } else {
            h = E;
         }
      } else {
         h = B;
         if (mSystem.typeClient == 1) {
            h = B;
         } else {
            h = A;
         }
      }

   }

   private void k() {
      String var1;
      label64: {
         this.z = 0;
         if ((var1 = Rms.loadRMSString("acc")) == null) {
            if (Rms.loadRMS("userAo" + ipSelect) == null) {
               break label64;
            }
         } else if (var1.equals("") && Rms.loadRMS("userAo" + ipSelect) == null) {
            break label64;
         }

         this.z = 1;
      }

      this.x = new Command[mGraphics.zoomLevel > 1 ? 3 + this.z : 5 + this.z];
      int var2 = GameCanvas.hh - 15 * this.x.length + 28;

      for(int var3 = 0; var3 < this.x.length; ++var3) {
         switch (var3) {
            case 0:
               this.x[0] = new Command("", this, 3, (Object)null);
               if (var1 == null) {
                  this.x[0].caption = mResources.ge;
                  if (Rms.loadRMS("userAo" + ipSelect) != null) {
                     this.x[0].caption = mResources.r;
                  }
               } else if (var1.equals("")) {
                  this.x[0].caption = mResources.ge;
                  if (Rms.loadRMS("userAo" + ipSelect) != null) {
                     this.x[0].caption = mResources.r;
                  }
               } else {
                  this.x[0].caption = mResources.gf + ": " + var1;
                  if (this.x[0].caption.length() > 23) {
                     this.x[0].caption = this.x[0].caption.substring(0, 23);
                     Command var10000 = this.x[0];
                     var10000.caption = var10000.caption + "...";
                  }
               }
               break;
            case 1:
               if (this.z == 1) {
                  this.x[1] = new Command("", this, 10100, (Object)null);
                  this.x[1].caption = mResources.ge;
               } else {
                  this.x[1] = new Command(mResources.T, this, 7, (Object)null);
               }
               break;
            case 2:
               if (this.z == 1) {
                  this.x[2] = new Command(mResources.T, this, 7, (Object)null);
               } else {
                  this.x[2] = new Command("", this, 17, (Object)null);
               }
               break;
            case 3:
               if (this.z == 1) {
                  this.x[3] = new Command("", this, 17, (Object)null);
               } else {
                  this.x[3] = new Command(mResources.bT, this, 8, (Object)null);
               }
               break;
            case 4:
               if (this.z == 1) {
                  this.x[4] = new Command(mResources.bT, this, 8, (Object)null);
               } else {
                  this.x[4] = new Command("Sửa IP", this, 7000, (Object)null);
               }
               break;
            case 5:
               this.x[5] = new Command("Sửa IP", this, 7000, (Object)null);
         }

         this.x[var3].y = var2;
         this.x[var3].b();
         this.x[var3].x = (GameCanvas.w - this.x[var3].k) / 2;
         var2 += 30;
      }

   }

   public static void doUpdateServer() {
      a(h);
   }

   public static void a(String var0) {
      try {
         m = new int[3];
         String[] var5;
         mResources.a(Byte.parseByte((var5 = Res.a(var0.trim(), ",", 0))[var5.length - 2]));
         a = new String[var5.length - 2];
         b = new String[var5.length - 2];
         e = new short[var5.length - 2];
         g = new byte[var5.length - 2];
         d = new boolean[2];

         for(int var1 = 0; var1 < var5.length - 2; ++var1) {
            String[] var2 = Res.a(var5[var1].trim(), ":", 0);
            a[var1] = var2[0];
            b[var1] = var2[1];
            e[var1] = Short.parseShort(var2[2]);
            g[var1] = Byte.parseByte(var2[3].trim());
            int var10003 = m[g[var1]]++;
         }

         c = Byte.parseByte(var5[var5.length - 1]);
         ByteArrayOutputStream var6 = new ByteArrayOutputStream();
         DataOutputStream var7 = new DataOutputStream(var6);

         try {
            var7.writeByte(mResources.language);
            var7.writeByte(a.length);

            for(int var8 = 0; var8 < a.length; ++var8) {
               var7.writeUTF(a[var8]);
               var7.writeUTF(b[var8]);
               var7.writeShort(e[var8]);
               var7.writeByte(g[var8]);
            }

            c = c;
            var7.writeByte(c);
            Rms.saveRMS("NRlink", var6.toByteArray());
            var7.close();
            SplashScr.e();
         } catch (Exception e) {
            e.printStackTrace();
            return;
         }
      } catch (Exception var6) {
         var6.printStackTrace();
      }

   }

   public void paint(mGraphics var1) {
      if (!loadScreen) {
         var1.setColor(0);
         var1.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
      } else {
         GameCanvas.paintBackground(var1);
      }

      mFont.tahoma_7_white.drawString(var1, "v2.3.7(" + mGraphics.zoomLevel + ")", GameCanvas.w - 2, 17, 1, mFont.tahoma_7_grey);
      paintDeleteData(var1);
      String var2 = "";
      if (a != null && ipSelect >= 0 && ipSelect < a.length) {
         if (t == 0) {
            (new StringBuffer(String.valueOf(var2))).append(a[ipSelect]).append(" disconnect").toString();
         } else {
            (new StringBuffer(String.valueOf(var2))).append(a[ipSelect]).append(" connected").toString();
         }
      }

      if (s && !loadScreen) {
         mFont.tahoma_7_white.drawString(var1, j, GameCanvas.w - 2, 2, 1, mFont.tahoma_7_grey);
      } else if (mSystem.typeClient == 1 && !GameCanvas.isTouch) {
         mFont.tahoma_7_white.drawString(var1, j, GameCanvas.w - 2, GameCanvas.h - 15, 1, mFont.tahoma_7_grey);
      } else {
         mFont.tahoma_7_white.drawString(var1, j, GameCanvas.w - 2, 2, 1, mFont.tahoma_7_grey);
      }

      if (GameCanvas.currentDialog == null) {
         if (!loadScreen) {
            if (!bigOk) {
               var1.drawImage(LoginScr.j, GameCanvas.hw, GameCanvas.hh - 32, 3);
               if (s) {
                  if (I != null) {
                     I.a(var1);
                  }

                  var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
                  mFont.tahoma_7b_white.drawString(var1, mResources.aC + percent + "%", GameCanvas.w / 2, GameCanvas.hh + 24, 2);
                  GameScr.a(GameScr.ah, GameScr.ai, GameScr.aj, (float)(GameCanvas.w / 2 - 50), (float)(GameCanvas.hh + 45), 100, 100.0F, var1);
                  GameScr.a(GameScr.ae, GameScr.af, GameScr.ag, (float)(GameCanvas.w / 2 - 50), (float)(GameCanvas.hh + 45), 100, (float)percent, var1);
                  return;
               }

               mFont.tahoma_7b_white.drawString(var1, mResources.fZ, GameCanvas.hw, GameCanvas.hh + 24, 2);
               if (I != null) {
                  I.a(var1);
                  return;
               }
            }
         } else {
            int var3;
            if ((var3 = GameCanvas.hh - 15 * this.x.length - 15) < 25) {
               var3 = 25;
            }

            if (LoginScr.j != null) {
               var1.drawImage(LoginScr.j, GameCanvas.hw, var3, 3);
            }

            for(var3 = 0; var3 < this.x.length; ++var3) {
               this.x[var3].a(var1);
            }

            var1.setClip(0, 0, GameCanvas.w, GameCanvas.h);
            if (2 + this.z < this.x.length) {
               if (t == -1) {
                  if (GameCanvas.gameTick % 20 > 10) {
                     var1.drawRegion(GameScr.ad, 0, 14, 7, 7, 0, (GameCanvas.w - mFont.tahoma_7b_dark.getWidth(this.x[2 + this.z].caption) >> 1) - 10, this.x[2 + this.z].y + 10, 0);
                     return;
                  }
               } else {
                  var1.drawRegion(GameScr.ad, 0, t * 7, 7, 7, 0, (GameCanvas.w - mFont.tahoma_7b_dark.getWidth(this.x[2 + this.z].caption) >> 1) - 10, this.x[2 + this.z].y + 9, 0);
               }
            }
         }
      }

   }

   public void update() {
      Command var2;
      if (l) {
         if (++G == 50) {
            short var3;
            var2 = null;
            ServerListScreen var1 = GameCanvas.serverScreen;
            H = 30;
            GameCanvas.startWaitDlg(mResources.aA);
            if (b != null && ipSelect >= 0 && ipSelect < b.length) {
               GameMidlet.IP = b[ipSelect];
            }

            if (e != null && ipSelect >= 0 && ipSelect < e.length) {
               GameMidlet.PORT = e[ipSelect];
            }

            var1.k();
            GameCanvas.a(GameMidlet.IP, (short)GameMidlet.PORT);
         }

         if (G >= 100 && Session_ME.gI().isConnected()) {
            if (GameCanvas.loginScr == null) {
               GameCanvas.loginScr = new LoginScr();
            }

            GameCanvas.loginScr.doLogin();
            Service.gI().finishUpdate();
            l = false;
         }
      }

      if (H > 0) {
         if (--H == 0) {
            GameCanvas.endDlg();
         }

         if (t == 2) {
            H = 0;
            GameCanvas.endDlg();
         }
      }

      if (H <= 0 && v && ++k > 100000) {
         k = 0;
      }

      for(int var4 = 0; var4 < this.x.length; ++var4) {
         try {
            if (var4 == w) {
               this.x[var4].m = true;
            } else {
               this.x[var4].m = false;
            }
         } catch (Exception e) {
         }
      }

      ++GameScr.cmx;
      if (!loadScreen && (bigOk || percent == 100)) {
         I = null;
      }

      super.update();
      if (!Char.isLoadingMap && loadScreen && v && GameCanvas.currentScreen == this && t != 2) {
         if (k < (mSystem.typeClient == 1 ? 2 : 5)) {
            if (H <= 0) {
               H = 30;
               GameCanvas.startWaitDlg(mResources.aA);
               GameCanvas.connect();
               return;
            }
         } else if (!Session_ME.gI().isConnected()) {
            if (H <= 0) {
               Command var5 = new Command(mResources.YES, GameCanvas.serverScreen, 18, (Object)null);
               var2 = new Command(mResources.NO, GameCanvas.serverScreen, 19, (Object)null);
               GameCanvas.startYesNoDlg(mResources.maychutathoacmatsong + "." + mResources.confirmChangeServer, var5, var2);
               H = 30;
               return;
            }
         } else if (H <= 0) {
            k = 0;
         }
      }

   }

   private void l() {
      Res.outz("load Screen= " + loadScreen + " select= " + w);
      if (loadScreen) {
         super.center = new Command("", this, this.x[w].e, (Object)null);
      } else {
         super.center = I;
      }

   }

   public static void e() {
   }

   public void updateKey() {
      int var1;
      if (GameCanvas.isTouch) {
         if (cmdDeleteRMS != null && cmdDeleteRMS.isPointerPressInside()) {
            this.perform(14, (Object)null);
            return;
         }

         if (!loadScreen) {
            if (I != null && I.isPointerPressInside()) {
               I.performAction();
            }

            super.updateKey();
            return;
         }

         for(var1 = 0; var1 < this.x.length; ++var1) {
            if (this.x[var1] != null && this.x[var1].isPointerPressInside() && (t != -1 && t != 0 || this.x[var1].caption.indexOf(mResources.server) != -1)) {
               this.x[var1].performAction();
            }
         }
      } else {
         if (mSystem.typeClient == 1 && GameCanvas.keyPressed[13]) {
            GameCanvas.keyPressed[13] = false;
            if (cmdDeleteRMS != null) {
               cmdDeleteRMS.performAction();
            }
         }

         if (loadScreen) {
            if (GameCanvas.keyPressed[8]) {
               var1 = this.x.length - 1;
               GameCanvas.keyPressed[8] = false;
               if (++w > var1) {
                  w = 0;
               }

               this.l();
            }

            if (GameCanvas.keyPressed[2]) {
               var1 = this.x.length - 1;
               GameCanvas.keyPressed[2] = false;
               if (--w < 0) {
                  w = var1;
               }

               this.l();
            }
         }
      }

      super.updateKey();
   }

   public static void loadIP() {
      byte[] var0;
      if ((var0 = Rms.loadRMS("NRlink")) == null) {
         a(h);
      } else {
         ByteArrayInputStream var4 = new ByteArrayInputStream(var0);
         DataInputStream var5 = new DataInputStream(var4);

         try {
            m = new int[3];
            Res.outz(" NRlink = " + var5.available());
            mResources.a(var5.readByte());
            byte var1;
            a = new String[var1 = var5.readByte()];
            b = new String[var1];
            e = new short[var1];
            g = new byte[var1];

            for(int var2 = 0; var2 < var1; ++var2) {
               a[var2] = var5.readUTF();
               b[var2] = var5.readUTF();
               e[var2] = var5.readShort();
               g[var2] = var5.readByte();
               int var10003 = m[g[var2]]++;
            }

            c = var5.readByte();
            var5.close();
            SplashScr.e();
         } catch (IOException var6) {
            var6.printStackTrace();
         }
      }

   }

   public void switchToMe() {
      EffectManager.b();
      GameScr.cmy = 0;
      GameScr.cmx = 0;
      this.k();
      isWait = false;
      GameCanvas.loginScr = null;
      String var1;
      if (((var1 = Rms.loadRMSString("ResVersion")) != null && var1 != "" ? Integer.parseInt(var1) : -1) > 0) {
         loadScreen = true;
         GameCanvas.loadBG(0);
      }

      bigOk = true;
      if (2 + this.z < this.x.length && a != null && ipSelect >= 0 && ipSelect < a.length) {
         this.x[2 + this.z].caption = mResources.server + ": " + a[ipSelect];
      }

      super.center = new Command("", this, this.x[w].e, (Object)null);
      if (1 + this.z < this.x.length) {
         this.x[1 + this.z].caption = mResources.T;
      }

      if (this.x.length == 4 + this.z && 3 + this.z < this.x.length) {
         this.x[3 + this.z].caption = mResources.bT;
      }

      createDeleteRMS();
      Char.isLoadingMap = false;
      mSystem.a();
      super.switchToMe();
   }

   public void switchToMe2() {
      GameScr.cmy = 0;
      GameScr.cmx = 0;
      this.k();
      isWait = false;
      GameCanvas.loginScr = null;
      String var1;
      if (((var1 = Rms.loadRMSString("ResVersion")) != null && var1 != "" ? Integer.parseInt(var1) : -1) > 0) {
         loadScreen = true;
         GameCanvas.loadBG(0);
      }

      bigOk = true;
      if (2 + this.z < this.x.length && a != null && ipSelect >= 0 && ipSelect < a.length) {
         this.x[2 + this.z].caption = mResources.server + ": " + a[ipSelect];
      }

      super.center = new Command("", this, this.x[w].e, (Object)null);
      if (1 + this.z < this.x.length) {
         this.x[1 + this.z].caption = mResources.T;
      }

      if (this.x.length == 4 + this.z && 3 + this.z < this.x.length) {
         this.x[3 + this.z].caption = mResources.bT;
      }

      super.switchToMe();
   }

   public void h() {
      if (GameCanvas.serverScreen == null) {
         GameCanvas.serverScreen = new ServerListScreen();
      }

      demPercent = 0;
      percent = 0;
      stopDownload = true;
      GameCanvas.serverScreen.show2();
      s = false;
      I.m = true;
      super.center = new Command("", this, 2, (Object)null);
   }

   public void selectServer() {
      H = 30;
      Session_ME.gI().close();
      if (b != null && ipSelect >= 0 && ipSelect < b.length) {
         GameMidlet.IP = b[ipSelect];
      }

      if (e != null && ipSelect >= 0 && ipSelect < e.length) {
         GameMidlet.PORT = e[ipSelect];
      }

      Rms.saveRMSInt("svselect", ipSelect);
      if (g != null && ipSelect >= 0 && ipSelect < g.length && g[ipSelect] != mResources.language) {
         mResources.a(g[ipSelect]);
      }

      if (a != null && ipSelect >= 0 && ipSelect < a.length) {
         LoginScr.serverName = a[ipSelect];
      }

      this.k();
      loadScreen = true;
      k = 0;
      t = -1;
      v = true;
   }

   public void perform(int var1, Object var2) {
      Res.outz("perform trong ServerListScreen" + var1);
      if (var1 == 1000) {
         GameCanvas.connect();
      }

      if (var1 == 1 || var1 == 4) {
         Session_ME.gI().close();
         v = false;
         k = 0;
         loadScreen = true;
         t = 0;
         s = false;
         Rms.clearAll();
         this.switchToMe();
      }

      if (var1 == 2) {
         stopDownload = false;
         (I = new Command(mResources.ga, this, 4, (Object)null)).x = GameCanvas.w / 2 - mScreen.cd / 2;
         I.y = GameCanvas.hh + 65;
         super.right = null;
         if (!GameCanvas.isTouch) {
            I.x = GameCanvas.w / 2 - mScreen.cd / 2;
            I.y = GameCanvas.h - mScreen.ce - 1;
         }

         super.center = new Command("", this, 4, (Object)null);
         if (!s) {
            Service.gI().getResource((byte)1, (MyVector)null);
            if (!GameCanvas.isTouch) {
               I.m = true;
               super.center = new Command("", this, 4, (Object)null);
            }

            s = true;
         }
      }

      LoginScr var10000;
      boolean var4;
      String var5;
      if (var1 == 3) {
         if (GameCanvas.loginScr == null) {
            GameCanvas.loginScr = new LoginScr();
         }

         GameCanvas.loginScr.switchToMe();
         if (Rms.loadRMSString("acc") == null) {
            var4 = false;
         } else if (Rms.loadRMSString("acc").equals("")) {
            var4 = false;
         } else {
            var4 = true;
         }

         boolean var3;
         if (Rms.loadRMSString("userAo" + ipSelect) == null) {
            var3 = false;
         } else if (Rms.loadRMSString("userAo" + ipSelect).equals("")) {
            var3 = false;
         } else {
            var3 = true;
         }

         if (!var4 && !var3) {
            GameCanvas.connect();
            if ((var5 = Rms.loadRMSString("userAo" + ipSelect)) != null && !var5.equals("")) {
               var10000 = GameCanvas.loginScr;
               LoginScr.isLogin2 = true;
               GameCanvas.connect();
               Service.gI().setClientType();
               Service.gI().login(var5, "", "2.3.7", (byte)1);
            } else {
               Service.gI().f("");
            }
         } else {
            GameCanvas.loginScr.doLogin();
         }

         if (a != null && ipSelect >= 0 && ipSelect < a.length) {
            LoginScr.serverName = a[ipSelect];
         }
      }

      if (var1 == 10100) {
         if (GameCanvas.loginScr == null) {
            GameCanvas.loginScr = new LoginScr();
         }

         GameCanvas.loginScr.switchToMe();
         GameCanvas.connect();
         Service.gI().f("");
         Res.outz("tao user ao");
         GameCanvas.startWaitDlg();
         if (a != null && ipSelect >= 0 && ipSelect < a.length) {
            LoginScr.serverName = a[ipSelect];
         }
      }

      MyVector var8;
      if (var1 == 5) {
         doUpdateServer();
         if (a == null || a.length == 1) {
            return;
         }

         var8 = new MyVector("");

         for(int var7 = 0; var7 < a.length; ++var7) {
            var8.addElement(new Command(a[var7], this, 6, (Object)null));
         }

         GameCanvas.menu.startAt(var8);
         if (!GameCanvas.isTouch) {
            GameCanvas.menu.menuSelectedItem = ipSelect;
         }
      }

      if (var1 == 6) {
         ipSelect = GameCanvas.menu.menuSelectedItem;
         this.selectServer();
      }

      if (var1 == 7) {
         if (GameCanvas.loginScr == null) {
            GameCanvas.loginScr = new LoginScr();
         }

         GameCanvas.loginScr.switchToMe();
      }

      if (var1 == 8) {
         var4 = Rms.loadRMSInt("lowGraphic") == 1;
         (var8 = new MyVector("cau hinh")).addElement(new Command(mResources.z, this, 9, (Object)null));
         var8.addElement(new Command(mResources.A, this, 10, (Object)null));
         GameCanvas.menu.startAt(var8);
         if (var4) {
            GameCanvas.menu.menuSelectedItem = 0;
         } else {
            GameCanvas.menu.menuSelectedItem = 1;
         }
      }

      if (var1 == 9) {
         Rms.saveRMSInt("lowGraphic", 1);
         GameCanvas.startOK(mResources.plsRestartGame, 8885, (Object)null);
      }

      if (var1 == 10) {
         Rms.saveRMSInt("lowGraphic", 0);
         GameCanvas.startOK(mResources.plsRestartGame, 8885, (Object)null);
      }

      if (var1 == 11) {
         if (GameCanvas.loginScr == null) {
            GameCanvas.loginScr = new LoginScr();
         }

         GameCanvas.loginScr.switchToMe();
         if ((var5 = Rms.loadRMSString("userAo" + ipSelect)) != null && !var5.equals("")) {
            var10000 = GameCanvas.loginScr;
            LoginScr.isLogin2 = true;
            GameCanvas.connect();
            Service.gI().setClientType();
            Service.gI().login(var5, "", "2.3.7", (byte)1);
         } else {
            Service.gI().f("");
         }

         Res.outz("tao user ao");
      }

      if (var1 == 12) {
         GameMidlet.instance.exit();
      }

      if (var1 == 13 && (!s || loadScreen)) {
         switch (mSystem.typeClient) {
            case 1:
               mSystem.b();
            case 2:
            case 3:
            case 4:
            case 5:
            case 6:
         }
      }

      if (var1 == 14) {
         Command var9 = new Command(mResources.YES, GameCanvas.serverScreen, 15, (Object)null);
         Command var10 = new Command(mResources.NO, GameCanvas.serverScreen, 16, (Object)null);
         GameCanvas.startYesNoDlg(mResources.gd, var9, var10);
      }

      if (var1 == 15) {
         Rms.clearAll();
         GameCanvas.startOK(mResources.plsRestartGame, 8885, (Object)null);
      }

      if (var1 == 16) {
         InfoDlg.hide();
         GameCanvas.currentDialog = null;
      }

      if (var1 == 17) {
         if (GameCanvas.serverScr == null) {
            GameCanvas.serverScr = new ServerScr();
         }

         GameCanvas.serverScr.switchToMe();
      }

      if (var1 == 18) {
         GameCanvas.endDlg();
         InfoDlg.hide();
         if (GameCanvas.serverScr == null) {
            GameCanvas.serverScr = new ServerScr();
         }

         GameCanvas.serverScr.switchToMe();
      }

      if (var1 == 19) {
         if (mSystem.typeClient == 1) {
            InfoDlg.hide();
            GameCanvas.currentDialog = null;
            return;
         }

         k = 0;
         t = 0;
         v = true;
      }

      if (var1 == 7000) {
         ServerConfigScreen.gI().show();
      }
   }

   public static void applyManualServer(String var0, String var1, short var2) {
      if (b != null && e != null && g != null && a != null && var1 != null && var1.length() != 0) {
         if (ipSelect < 0 || ipSelect >= b.length) {
            return;
         }

         if (var0 != null && var0.length() > 0) {
            a[ipSelect] = var0;
         }

         b[ipSelect] = var1;
         e[ipSelect] = var2;
         persistServerList();
      }

   }

   private static void persistServerList() {
      if (a != null && b != null && e != null && g != null) {
         try {
            ByteArrayOutputStream var0 = new ByteArrayOutputStream();
            DataOutputStream var1 = new DataOutputStream(var0);
            var1.writeByte(mResources.language);
            var1.writeByte(a.length);

            for(int var2 = 0; var2 < a.length; ++var2) {
               var1.writeUTF(a[var2]);
               var1.writeUTF(b[var2]);
               var1.writeShort(e[var2]);
               var1.writeByte(g[var2]);
            }

            var1.writeByte(c);
            var1.close();
            Rms.saveRMS("NRlink", var0.toByteArray());
         } catch (Exception var3) {
            var3.printStackTrace();
         }
      }

   }

   public void show2() {
      GameScr.cmx = 0;
      GameScr.cmy = 0;
      this.k();
      loadScreen = false;
      percent = 0;
      bigOk = false;
      s = false;
      demPercent = 0;
      Char.isLoadingMap = false;
      if (!loadScreen) {
         (I = new Command(mResources.gb, this, 2, (Object)null)).m = true;
         I.x = GameCanvas.w / 2 - mScreen.cd / 2;
         I.y = GameCanvas.hh + 45;
         if (I.y > GameCanvas.h - 26) {
            I.y = GameCanvas.h - 26;
         }
      }

      if (!GameCanvas.isTouch) {
         w = 0;
         this.l();
      }

      super.switchToMe();
      this.perform(2, (Object)null);
   }

   public static void paintDeleteData(mGraphics var0) {
      if (cmdDeleteRMS != null) {
         mFont.tahoma_7_white.drawString(var0, mResources.xoadulieu, GameCanvas.w - 2, GameCanvas.h - 15, 1, mFont.tahoma_7_grey);
      }

   }

   public static void createDeleteRMS() {
      cmdDeleteRMS = new Command("", (IActionListener)null, 14, (Object)null);
      cmdDeleteRMS.x = GameCanvas.w - 78;
      cmdDeleteRMS.y = GameCanvas.h - 26;
   }

   static {
      B = A;
      C = "Naga:dragon.indonaga.com:14446:2,2,0";
      D = "Naga:52.74.230.22:14446:2,2,0";
      E = "Universe 1:dragon.indonaga.com:14445:1,1,0";
      F = "Universe 1:52.74.230.22:14445:1,1,0";
      h = B;
      m = new int[3];
      s = false;
      t = -1;
      v = true;
   }
}
