package nro;

import main.GameCanvas;

public final class SoundMn {
   public static boolean a = false;
   private static SoundMn instance;
   public static float b = 0.5F;
   public static int c = 30;
   public static int d = 31;
   public static int e = 32;
   public static int f = 33;
   public static int g = 34;
   public static int h = 35;
   public static int i = 36;
   public static int j = 37;
   public static int k = 38;

   public static SoundMn gI() {
      if (instance == null) {
         instance = new SoundMn();
      }

      return instance;
   }

   public void b() {
      if (Char.cU) {
         Rms.saveRMSInt("isPaintAura", 0);
         Char.cU = false;
      } else {
         Rms.saveRMSInt("isPaintAura", 1);
         Char.cU = true;
      }

      g();
   }

   public void c() {
      if (!GameCanvas.isTouch) {
         if (GameScr.bU = !GameScr.bU) {
            Rms.saveRMSInt("serverchat", 0);
         } else {
            Rms.saveRMSInt("serverchat", 1);
         }

         g();
      } else {
         if (GameScr.isAnalog == 0) {
            GameScr.isAnalog = 1;
            Rms.saveRMSInt("analog", GameScr.isAnalog);
            GameScr.p();
         } else {
            GameScr.isAnalog = 0;
            Rms.saveRMSInt("analog", GameScr.isAnalog);
            GameScr.p();
         }

         g();
      }

   }

   public void d() {
      if (GameCanvas.lowGraphic) {
         Rms.saveRMSInt("lowGraphic", 0);
         GameCanvas.startOK(mResources.plsRestartGame, 8885, (Object)null);
      } else {
         Rms.saveRMSInt("lowGraphic", 1);
         GameCanvas.startOK(mResources.plsRestartGame, 8885, (Object)null);
      }

      g();
   }

   public void e() {
      if (Char.cV) {
         Rms.saveRMSInt("isPaintAura2", 0);
         Char.cV = false;
      } else {
         Rms.saveRMSInt("isPaintAura2", 1);
         Char.cV = true;
      }

      g();
   }

   public static void f() {
      LoginScr var10000 = GameCanvas.loginScr;
      if (LoginScr.isLogin2 && Char.myCharz().taskMaint != null && Char.myCharz().taskMaint.taskId >= 2) {
         Panel.F = new String[]{mResources.radaCard, mResources.bS, mResources.bR, mResources.bQ, mResources.aF, mResources.bP, mResources.ap, mResources.bT, mResources.T, mResources.I};
         if (Char.myCharz().havePet) {
            Panel.F = new String[]{mResources.radaCard, mResources.bS, mResources.bR, mResources.x, mResources.bQ, mResources.aF, mResources.bP, mResources.ap, mResources.bT, mResources.T, mResources.I};
         }
      } else {
         Panel.F = new String[]{mResources.radaCard, mResources.bS, mResources.bR, mResources.bQ, mResources.aF, mResources.bP, mResources.ap, mResources.bT, mResources.T};
         if (Char.myCharz().havePet) {
            Panel.F = new String[]{mResources.radaCard, mResources.bS, mResources.bR, mResources.x, mResources.bQ, mResources.aF, mResources.bP, mResources.ap, mResources.bT, mResources.T};
         }
      }

      if (a) {
         String[] var0 = new String[Panel.F.length + 1];

         for(int var1 = 0; var1 < Panel.F.length; ++var1) {
            var0[var1] = Panel.F[var1];
         }

         var0[Panel.F.length] = mResources.delacc;
         Panel.F = var0;
      }

   }

   public static void g() {
      String var0 = "[x]   ";
      String var1 = "[  ]   ";
      String var2 = GameScr.isAnalog == 0 ? var1 + mResources.F : var0 + mResources.G;
      if (!GameCanvas.isTouch) {
         var2 = !GameScr.bU ? var1 + mResources.bW : var0 + mResources.bW;
      }

      Panel.G = new String[]{Char.cU ? var1 + mResources.ca : var0 + mResources.ca, Char.cV ? var1 + mResources.cb : var0 + mResources.cb, GameCanvas.ai ? var0 + mResources.fz : var1 + mResources.fz, GameCanvas.lowGraphic ? var0 + mResources.z : var1 + mResources.z, var2};
   }

   public static void h() {
      Session_ME.gI().close();
      GameCanvas.panel.hide();
      GameCanvas.loginScr.endDlg();
      GameCanvas.loginScr.switchToMe();
   }
}
