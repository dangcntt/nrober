package nro;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Display;
import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Modules.Cpu;
import mod.Auto.Modules.MainMod;

public abstract class TCanvas extends Canvas implements Runnable {
   public static boolean bRun;
   private static long timefps;
   private static int fps;
   public static int max;

   public static void setCurrentScreen(GameMidlet var0) {
      Display.getDisplay(var0).setCurrent(GameCanvas.instance);
   }

   public TCanvas() {
      this.setFullScreenMode(true);
      int var10000 = super.getWidth();
      int var2 = super.getHeight();
      mGraphics.zoomLevel = 1;
   }

   public final int getNumGridCellsX() {
      int var1;
      return (var1 = super.getWidth()) / mGraphics.zoomLevel + (var1 % mGraphics.zoomLevel == 0 ? 0 : 1);
   }

   public final int getNumGridCellsY() {
      int var1;
      return (var1 = super.getHeight()) / mGraphics.zoomLevel + (var1 % mGraphics.zoomLevel == 0 ? 0 : 1);
   }

   protected void pointerDragged(int var1, int var2) {
      var1 /= mGraphics.zoomLevel;
      var2 /= mGraphics.zoomLevel;
      this.onDrag(var1, var2);
   }

   protected void pointerPressed(int var1, int var2) {
      var1 /= mGraphics.zoomLevel;
      var2 /= mGraphics.zoomLevel;
      this.onPress(var1, var2);
   }

   protected void pointerReleased(int var1, int var2) {
      var1 /= mGraphics.zoomLevel;
      var2 /= mGraphics.zoomLevel;
      this.onRelease(var1, var2);
   }

   protected abstract void onDrag(int var1, int var2);

   protected abstract void onPress(int var1, int var2);

   protected abstract void onRelease(int var1, int var2);

   protected abstract void d();

   public void run() {
      try {
         Thread.sleep(100L);
      } catch (Exception var7) {
      }

      bRun = true;

      while(true) {
         while(bRun) {
            if (fps == 0) {
               timefps = System.currentTimeMillis();
            } else if (System.currentTimeMillis() - timefps > 1000L) {
               max = fps;
               fps = 0;
               timefps = System.currentTimeMillis();
            }

            ++fps;
            long var1 = System.currentTimeMillis();
            this.d();
            this.repaint();
            this.serviceRepaints();
            long var3 = System.currentTimeMillis() - var1;
            long var6;
            if (Cpu.isLag) {
               try {
                  if (var3 < (long)Cpu.gI().Speed) {
                     while(true) {
                        var6 = System.currentTimeMillis();
                        Thread.sleep((long)Cpu.gI().Speed - var3);
                        if (System.currentTimeMillis() - var6 >= (long)Cpu.gI().Speed - var3) {
                           break;
                        }
                     }
                  } else {
                     Thread.sleep(1L);
                  }
               } catch (Exception var9) {
                  var9.printStackTrace();
               }
            } else {
               try {
                  if (var3 < (long)MainMod.gI().GAME_SPEED) {
                     while(true) {
                        var6 = System.currentTimeMillis();
                        Thread.sleep((long)MainMod.gI().GAME_SPEED - var3);
                        if (System.currentTimeMillis() - var6 >= (long)MainMod.gI().GAME_SPEED - var3) {
                           break;
                        }
                     }
                  } else {
                     Thread.sleep(1L);
                  }
               } catch (Exception var8) {
                  var8.printStackTrace();
               }
            }
         }

         return;
      }
   }
}
