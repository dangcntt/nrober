package mod.Auto.Modules;

import main.GameCanvas;
import mod.Auto.Utils.AutoConfig;
import nro.mFont;
import nro.mGraphics;

public class Cpu {
   public static Cpu instance;
   public int Speed = 70;
   public static boolean isLag = false;
   public int widthRect = 10;

   public static Cpu getInstance() {
      if (instance == null) {
         instance = new Cpu();
      }

      return instance;
   }

   public static Cpu gI() {
      return getInstance();
   }

   public void Click() {
      if (GameCanvas.isPointerHoldIn(160, 0, 30, 20) && GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
         isLag = !isLag;
         this.saveData();
         GameCanvas.clearAllPointerEvent();
      }
   }

   public void FixLag(mGraphics g) {
      if (isLag) {
         mFont.tahoma_7b_red.drawString(g, "CPU", 165, 3, 0, mFont.tahoma_7b_dark);
      } else {
         mFont.tahoma_7b_blue.drawString(g, "CPU", 165, 3, 0, mFont.tahoma_7b_dark);
      }

      if (isLag) {
         mFont.tahoma_7_white.drawString(g, "Đã bật chức năng treo game, giảm CPU", this.widthRect, 80, 0, mFont.tahoma_7);
         mFont.tahoma_7_white.drawString(g, "ấn lần nửa để tắt", this.widthRect, 90, 0, mFont.tahoma_7);
      }
   }

   public static void loadData() {
      try {
         isLag = AutoConfig.loadBool("CpuIsSpeed", false);
      } catch (Exception var1) {
         System.err.println("[Cpu] Load error: " + var1.getMessage());
      }
   }

   private void saveData() {
      AutoConfig.saveBool("CpuIsSpeed", isLag);
   }
}
