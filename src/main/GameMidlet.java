package main;

import javax.microedition.midlet.MIDlet;

import nro.Controller;
import nro.Session_ME;
import nro.SplashScr;
import nro.TCanvas;

public class GameMidlet extends MIDlet {
   public static String IP = "163.227.231.243";
   public static int PORT = 14445;
   public static String IP2;
   public static int PORT2;
   public static int VERSION = 237;
   private static GameCanvas gameCanvas;
   public static GameMidlet instance;
   private static boolean isStartGame;
   public static boolean isConnect2;

   public GameMidlet() {
      instance = this;
   }

   public static void main(String[] args) {
      System.out.println("Trả Thù Tuổi Thơ!");
   }

   protected void destroyApp(boolean arg0) {
   }

   protected void pauseApp() {
   }

   public void startApp() {
      if (!isStartGame) {
         gameCanvas = new GameCanvas();
         (new Thread(gameCanvas)).start();
         Session_ME.gI().setHandler(Controller.gI());
         Session_ME.gI2().setHandler(Controller.gI());
         Session_ME.gI2().isMainSession = false;
         SplashScr.loadSplashScr();
         GameCanvas.currentScreen = new SplashScr();
         TCanvas.setCurrentScreen(instance);
         isStartGame = true;
      }

   }

   public void exit() {
      TCanvas.bRun = false;
      System.gc();
      this.notifyDestroyed();
   }
}
