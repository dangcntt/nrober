package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;
import main.GameMidlet;

public final class SplashScr extends mScreen {
   private static int c;
   private boolean d = false;
   private static int e = -1;
   private static int f = -1;
   public static SplashScr a;
   public static Image imgLogo = mSystem.load("/gamelogo.png");

   public SplashScr() {
      a = this;
   }

   public static void loadSplashScr() {
      imgLogo = mSystem.load("/gamelogo.png");
      c = 0;
   }

   public void update() {
      if (c == 30 && !this.d) {
         this.d = true;
         if (Rms.loadRMSInt("serverchat") != -1) {
            GameScr.bU = Rms.loadRMSInt("serverchat") == 0;
         }

         if (Rms.loadRMSInt("isPlaySound") != -1) {
            GameCanvas.ai = Rms.loadRMSInt("isPlaySound") == 1;
         }

         if (GameCanvas.ai) {
            SoundMn.gI();
         }

         SoundMn.gI();
         SoundMn.g();
         if (Rms.loadRMSInt("svselect") == -1) {
            String[] var1;
            mResources.a(Byte.parseByte((var1 = Res.a(ServerListScreen.h.trim(), ",", 0))[var1.length - 2]));
            ServerListScreen.a = new String[var1.length - 2];
            ServerListScreen.b = new String[var1.length - 2];
            ServerListScreen.e = new short[var1.length - 2];
            ServerListScreen.g = new byte[var1.length - 2];
            ServerListScreen.d = new boolean[2];

            for(int var2 = 0; var2 < var1.length - 2; ++var2) {
               String[] var3 = Res.a(var1[var2].trim(), ":", 0);
               ServerListScreen.a[var2] = var3[0];
               ServerListScreen.b[var2] = var3[1];
               ServerListScreen.e[var2] = Short.parseShort(var3[2]);
               ServerListScreen.g[var2] = Byte.parseByte(var3[3].trim());
            }

            GameCanvas.serverScr.switchToMe();
         } else {
            ServerListScreen.loadIP();
         }
      }

      ++c;
      ServerListScreen.e();
      if (c >= 150) {
         Res.outz("cho man hinh nay qa lau");
         if (Session_ME.gI().isConnected()) {
            ServerListScreen.loadScreen = true;
            GameCanvas.serverScreen.switchToMe();
            return;
         }

         mSystem.b(true);
      }

   }

   public static void e() {
      int var0;
      if (Rms.loadRMSInt("svselect") != -1) {
         if ((ServerListScreen.ipSelect = Rms.loadRMSInt("svselect")) > ServerListScreen.a.length - 1) {
            ServerListScreen.ipSelect = ServerListScreen.c;
            if ((var0 = mSystem.e()) == -1) {
               var0 = ServerListScreen.ipSelect;
            }

            Rms.saveRMSInt("svselect", var0);
         }

         GameMidlet.IP = ServerListScreen.b[ServerListScreen.ipSelect];
         GameMidlet.PORT = ServerListScreen.e[ServerListScreen.ipSelect];
         mResources.a(ServerListScreen.g[ServerListScreen.ipSelect]);
         LoginScr.serverName = ServerListScreen.a[ServerListScreen.ipSelect];
         System.out.println("ipselect = " + ServerListScreen.ipSelect + " , " + LoginScr.serverName);
         Res.outz("IP:" + GameMidlet.IP + " , PORT:" + GameMidlet.PORT);
         GameCanvas.connect();
      } else {
         var0 = 0;
         int var1;
         if (mResources.language > 0) {
            for(var1 = 0; var1 < mResources.language; ++var1) {
               var0 += ServerListScreen.m[var1];
            }
         }

         if (ServerListScreen.c == -1) {
            ServerListScreen.ipSelect = var0 + Res.random(0, ServerListScreen.m[mResources.language]);
         } else {
            ServerListScreen.ipSelect = ServerListScreen.c;
         }

         if ((var1 = mSystem.e()) == -1) {
            var1 = ServerListScreen.ipSelect;
         }

         Rms.saveRMSInt("svselect", var1);
         GameMidlet.IP = ServerListScreen.b[var1];
         GameMidlet.PORT = ServerListScreen.e[var1];
         mResources.a(ServerListScreen.g[var1]);
         LoginScr.serverName = ServerListScreen.a[var1];
         GameCanvas.connect();
      }

   }

   public void paint(mGraphics var1) {
      if (imgLogo != null && c < 30) {
         if (mSystem.typeClient == 3 || mSystem.typeClient == 5) {
            var1.setColor(16777215);
            var1.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
         }

         var1.drawImage(imgLogo, GameCanvas.w / 2, GameCanvas.h / 2, 3);
      }

      if (e != -1) {
         var1.setColor(0);
         var1.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
         var1.drawImage(LoginScr.j, GameCanvas.w / 2, GameCanvas.h / 2 - 24, StaticObj.c);
         GameCanvas.a(GameCanvas.hw, GameCanvas.h / 2 + 24, var1);
         mFont.tahoma_7b_white.drawString(var1, mResources.aC + e * 100 / f + "%", GameCanvas.w / 2, GameCanvas.h / 2, 2);
      } else if (c >= 30) {
         var1.setColor(0);
         var1.fillRect(0, 0, GameCanvas.w, GameCanvas.h);
         GameCanvas.a(GameCanvas.hw, GameCanvas.hh, var1);
         ServerListScreen.paintDeleteData(var1);
      }

   }
}
