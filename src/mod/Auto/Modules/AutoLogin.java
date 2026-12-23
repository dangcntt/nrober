package mod.Auto.Modules;

import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.StringUtils;
import mod.Xmap.XmapController;
import mod.Xmap.XmapUtils;
import nro.*;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.TextField;
import java.util.Calendar;

public class AutoLogin implements IActionListener, CommandListener {
   private static AutoLogin instance;
   public boolean isLogin = false;
   private int step = 0;
   private long lastTimeAttemptLogin = 0;
   private long lastTimeUpdate = 0;
   public long timeWait = 0;
   public boolean doikhu = false;
   public int luukhu = -1;
   public int idmap = -1;
   private int reconnectDelaySec = 10;
   private boolean returnToMain = false;
   private long lastChangeZoneTime = 0;
   private long lastReturnMapTime = 0;
   private static final long ZONE_CHANGE_DELAY = 2000;
   private static final long RETURN_MAP_DELAY = 3000;
   private static final long STEP_DELAY = 750;
   private static final long CONNECT_TIMEOUT = 15000;
   private AutoTimerService timerService = new AutoTimerService();
   public Form text;
   public Command save;
   public Command cancel;
   public TextField OffTimeHourAndMinute;
   public TextField OnTimeHourAndMinute;
   private boolean autoOnOffEnabled = false;
   private String offTime = "3:30";
   private String onTime = "5:00";
   private int offHour = 3;
   private int offMinute = 30;
   private int onHour = 5;
   private int onMinute = 0;
   private boolean hasShutdown = false;
   private boolean hasStarted = false;

   public static AutoLogin getInstance() {
      if (instance == null) {
         instance = new AutoLogin();
      }
      return instance;
   }

   public static AutoLogin gI() {
      return getInstance();
   }

   private AutoLogin() {
      super();
      loadLoginConfig();
      initAutoOnOff();
   }

   private long getReconnectDelayMs() {
      return (long)this.reconnectDelaySec * 1000L;
   }

   private void initAutoOnOff() {
      loadAutoOnOffConfig();

      this.timerService.addTask(new AutoTimerService.Task(10000) {
         protected void execute() {
            if (autoOnOffEnabled) {
               checkAndExecuteSchedule();
            }
         }
      });
   }

   public void showMenu() {
      showMenu(this.returnToMain);
   }

   public void showMenu(boolean fromMain) {
      this.returnToMain = fromMain;
      String returnLabel = this.doikhu ? (XmapUtils.getMapNameById(this.idmap) + " K" + this.luukhu) : "Tắt";
      SettingPanel.getInstance().create()
              .title("Kết nối lại")
              .addAction("Tự kết nối lại", this.isLogin ? "Bật" : "Tắt", 1, null)
              .addAction("Auto về map & khu", returnLabel, 2, null)
              .addAction("Delay kết nối lại", this.reconnectDelaySec + "s", 5, null)
              .addAction("Auto OnOFF", this.autoOnOffEnabled ? "Bật" : "Tắt", 3, null)
              .addAction("Time", "Tắt: " + offTime + " Bật: " + onTime, 4, null)
              .addAction("Quay lại", "", 99, null)
              .listener(this)
              .show();
   }

   public void perform(int idAction, Object p) {
      switch (idAction) {
         case 1:
            this.isLogin = !this.isLogin;
            saveLoginConfig();
            this.showInfo("Tự kết nối lại: " + (this.isLogin ? "Bật" : "Tắt"));
            this.showMenu(this.returnToMain);
            break;
         case 2:
            this.doikhu = !this.doikhu;
            if (this.doikhu) {
               this.idmap = TileMap.mapID;
               this.luukhu = TileMap.zoneID;
               this.showInfo("Đã lưu: " + XmapUtils.getMapNameById(this.idmap) + " - Khu " + this.luukhu);
            } else {
               this.showInfo("Auto về map & khu: Tắt");
            }
            saveLoginConfig();
            this.showMenu(this.returnToMain);
            break;
         case 3:
            this.autoOnOffEnabled = !this.autoOnOffEnabled;
            saveAutoOnOffConfig();
            this.showInfo("Auto OnOFF: " + (this.autoOnOffEnabled ? "Bật" : "Tắt"));
            if (this.autoOnOffEnabled) {
               resetDailyFlags();
            }
            this.showMenu(this.returnToMain);
            break;
         case 4:
            openSetupForm();
            break;
         case 5:
            if (this.reconnectDelaySec == 5) {
               this.reconnectDelaySec = 10;
            } else if (this.reconnectDelaySec == 10) {
               this.reconnectDelaySec = 15;
            } else if (this.reconnectDelaySec == 15) {
               this.reconnectDelaySec = 30;
            } else {
               this.reconnectDelaySec = 5;
            }
            saveLoginConfig();
            this.showInfo("Delay kết nối lại: " + this.reconnectDelaySec + "s");
            this.showMenu(this.returnToMain);
            break;
         case 99:
            if (this.returnToMain) {
               MainMod.gI().ShowMain();
            } else {
               MainMod.gI().ShowAuto();
            }
            break;
      }
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   public void LoginS() {
      if (isLogin) {
         String username = Rms.loadRMSString("acc");
         String password = Rms.loadRMSString("pass");

         if (!StringUtils.isEmpty(username) && !StringUtils.isEmpty(password)) {
            GameCanvas.serverScreen.selectServer();
            if (!Session_ME.gI().isConnected()) {
               GameCanvas.connect();
            }

            Service.gI().login(username, password, "2.3.7", (byte) (LoginScr.isLogin2 ? 1 : 0));
            timeWait = mSystem.currentTimeMillis() + getReconnectDelayMs();
         }
      }
   }

   public void update() {
      this.timerService.update();

      if (this.doikhu && GameCanvas.currentScreen instanceof GameScr && Session_ME.gI().isConnected()) {
         Char myChar = Char.myCharz();
         if (myChar != null && !myChar.meDead && myChar.cHP > 0 && myChar.statusMe != 14
                 && !Char.ischangingMap && !Char.isLoadingMap) {
            long currentTime = mSystem.currentTimeMillis();
            if (this.idmap >= 0 && TileMap.mapID != this.idmap) {
               if (!XmapController.isNavigating() && currentTime - this.lastReturnMapTime >= RETURN_MAP_DELAY) {
                  XmapController.startXmap(this.idmap);
                  this.lastReturnMapTime = currentTime;
               }
            } else if (this.idmap >= 0 && TileMap.mapID == this.idmap && this.luukhu >= 0
                    && TileMap.zoneID != this.luukhu && currentTime - this.lastChangeZoneTime >= ZONE_CHANGE_DELAY) {
               Service.gI().requestChangeZone(this.luukhu);
               this.lastChangeZoneTime = currentTime;
            }
         }
      }

      if (!isLogin) {
         return;
      }

      if (GameCanvas.currentScreen instanceof LoginScr && !Session_ME.gI().isConnected() && step == 0) {
         lastTimeAttemptLogin = mSystem.currentTimeMillis();
         GameCanvas.serverScreen.switchToMe();
         GameCanvas.startOKDlg("Thử kết nối lại sau " + reconnectDelaySec + "s!");
         step = 1;
         return;
      }

      switch (step) {
         case 0:
         default:
            checkForDisconnected();
            break;
         case 1:
            if (mSystem.currentTimeMillis() - lastTimeUpdate <= STEP_DELAY) {
               return;
            }
            lastTimeUpdate = mSystem.currentTimeMillis();
            waitForReconnectDelay();
            break;
         case 2:
            if (mSystem.currentTimeMillis() - lastTimeUpdate <= STEP_DELAY) {
               return;
            }
            lastTimeUpdate = mSystem.currentTimeMillis();
            initiateConnection();
            break;
         case 3:
            if (mSystem.currentTimeMillis() - lastTimeUpdate <= STEP_DELAY) {
               return;
            }
            lastTimeUpdate = mSystem.currentTimeMillis();
            waitForConnection();
            break;
         case 4:
            if (mSystem.currentTimeMillis() - lastTimeUpdate <= STEP_DELAY) {
               return;
            }
            lastTimeUpdate = mSystem.currentTimeMillis();
            completeLogin();
            break;
      }
   }

   private void checkForDisconnected() {
      if (GameCanvas.currentScreen instanceof LoginScr) {
         return;
      }

      if (GameCanvas.currentScreen instanceof GameScr && Session_ME.gI().isConnected()) {
         return;
      }

      if (!Session_ME.gI().isConnected()) {
         lastTimeAttemptLogin = mSystem.currentTimeMillis();
         GameCanvas.serverScreen.switchToMe();
         GameCanvas.startOKDlg("Đang thử kết nối lại sau " + reconnectDelaySec + "s!");
         step = 1;
      }
   }

   private void waitForReconnectDelay() {
      if (GameCanvas.currentScreen instanceof GameScr) {
         step = 0;
         return;
      }

      long timeRemaining = (getReconnectDelayMs() - (mSystem.currentTimeMillis() - lastTimeAttemptLogin)) / 1000;
      if (timeRemaining > 0) {
         GameCanvas.startOKDlg("Thử kết nối lại sau " + timeRemaining + "s!");
      }

      if (mSystem.currentTimeMillis() - lastTimeAttemptLogin < getReconnectDelayMs()) {
         return;
      }

      step = 2;
      lastTimeAttemptLogin = mSystem.currentTimeMillis();
   }

   private void initiateConnection() {
      if (GameCanvas.currentScreen instanceof GameScr) {
         step = 0;
         return;
      }

      if (GameCanvas.currentScreen instanceof LoginScr) {
         GameCanvas.serverScreen.switchToMe();
      }

      if (Session_ME.gI().isConnected()) {
         Session_ME.gI().close();
         lastTimeAttemptLogin = mSystem.currentTimeMillis() - getReconnectDelayMs() + 1500;
         step = 1;
         return;
      }

      if (Session_ME.gI().connecting) {
         GameCanvas.startOKDlg("Đang kết nối!");
         return;
      }

      if (GameCanvas.loginScr == null) {
         GameCanvas.loginScr = new LoginScr();
      }

      if (ServerListScreen.b == null) {
         ServerListScreen.loadIP();
      }
      if (ServerListScreen.b != null && ServerListScreen.ipSelect >= 0 && ServerListScreen.ipSelect < ServerListScreen.b.length) {
         GameMidlet.IP = ServerListScreen.b[ServerListScreen.ipSelect];
         GameMidlet.PORT = ServerListScreen.e[ServerListScreen.ipSelect];
      }

      GameCanvas.connect();
      lastTimeAttemptLogin = mSystem.currentTimeMillis();
      step = 3;
   }

   private void waitForConnection() {
      if (GameCanvas.currentScreen instanceof GameScr) {
         step = 0;
         return;
      }

      if (Session_ME.gI().isConnected()) {
         GameCanvas.startOKDlg("Kết nối thành công!");
         step = 4;
         return;
      }

      if (mSystem.currentTimeMillis() - lastTimeAttemptLogin > CONNECT_TIMEOUT) {
         GameCanvas.startOKDlg("Hết thời gian chờ kết nối, thử lại...");
         lastTimeAttemptLogin = mSystem.currentTimeMillis();
         step = 1;
         return;
      }

      GameCanvas.startOKDlg("Đang kết nối...");
   }

   private void completeLogin() {
      if (GameCanvas.currentScreen instanceof GameScr) {
         step = 0;
         return;
      }

      if (!Session_ME.gI().isConnected()) {
         GameCanvas.startOKDlg("Mất kết nối thử lại!");
         step = 1;
         lastTimeAttemptLogin = mSystem.currentTimeMillis();
         return;
      }

      Service.gI().setClientType();
      GameCanvas.serverScreen.perform(3, null);

      lastTimeAttemptLogin = mSystem.currentTimeMillis();
      step = 0;
   }

   private void checkAndExecuteSchedule() {
      try {
         Calendar now = Calendar.getInstance();
         int currentHour = now.get(Calendar.HOUR_OF_DAY);
         int currentMinute = now.get(Calendar.MINUTE);

         if (currentHour == offHour && currentMinute == offMinute && !hasShutdown) {
            shutdownGame();
            hasShutdown = true;
            hasStarted = false;
         }

         if (currentHour == onHour && currentMinute == onMinute && !hasStarted) {
            startGame();
            hasStarted = true;
            hasShutdown = false;
         }

         if (currentHour != offHour || currentMinute != offMinute) {
            if (hasShutdown) {
               hasShutdown = false;
            }
         }

         if (currentHour != onHour || currentMinute != onMinute) {
            if (hasStarted) {
               hasStarted = false;
            }
         }

      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   private void shutdownGame() {
      try {
         this.isLogin = false;
         Session_ME.gI().close();
         GameCanvas.instance.resetToLoginScrz();
         GameCanvas.currentScreen = GameCanvas.loginScr;
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   private void startGame() {
      try {
         this.isLogin = true;
      } catch (Exception e) {
         e.printStackTrace();
      }
   }

   private void resetDailyFlags() {
      this.hasShutdown = false;
      this.hasStarted = false;
   }

   public void Setup() {
      this.text = new Form("Cài đặt thời gian");
      this.text.append(this.OffTimeHourAndMinute = new TextField("Tắt game (HH:MM)", this.offTime, 10, TextField.ANY));
      this.text.append(this.OnTimeHourAndMinute = new TextField("Bật game (HH:MM)", this.onTime, 10, TextField.ANY));
      this.text.addCommand(this.save = new Command("Lưu", Command.OK, 1));
      this.text.addCommand(this.cancel = new Command("Huỷ", Command.CANCEL, 1));
      this.text.setCommandListener(this);
   }

   private void openSetupForm() {
      this.Setup();
      Display.getDisplay(GameMidlet.instance).setCurrent(this.text);
   }

   public void commandAction(Command command, Displayable displayable) {
      if (command == this.save) {
         try {
            String newOffTime = this.OffTimeHourAndMinute.getString().trim();
            if (parseTime(newOffTime, true)) {
               this.offTime = newOffTime;
            }

            String newOnTime = this.OnTimeHourAndMinute.getString().trim();
            if (parseTime(newOnTime, false)) {
               this.onTime = newOnTime;
            }

            saveAutoOnOffConfig();
            resetDailyFlags();

            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            this.showInfo("Đã lưu: Tắt " + offTime + " - Bật " + onTime);
            this.showMenu();

         } catch (Exception ex) {
            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            GameScr.info1.addInfo("Lỗi: " + ex.getMessage(), 0);
         }
      }

      if (command == this.cancel) {
         Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
         this.showMenu();
      }
   }

   private boolean parseTime(String timeStr, boolean isOffTime) {
      try {
         String[] parts = StringUtils.split(timeStr, ':');
         if (parts.length != 2) {
            throw new Exception("Định dạng phải là HH:MM");
         }

         int hour = Integer.parseInt(parts[0].trim());
         int minute = Integer.parseInt(parts[1].trim());

         if (hour < 0 || hour > 23 || minute < 0 || minute > 59) {
            throw new Exception("Giờ phải từ 0-23, phút từ 0-59");
         }

         if (isOffTime) {
            this.offHour = hour;
            this.offMinute = minute;
         } else {
            this.onHour = hour;
            this.onMinute = minute;
         }

         return true;

      } catch (Exception e) {
         GameScr.info1.addInfo("Lỗi định dạng thời gian: " + e.getMessage(), 0);
         return false;
      }
   }

   private void loadLoginConfig() {
      this.isLogin = AutoConfig.loadBool("autologin.enabled", false);
      this.doikhu = AutoConfig.loadBool("autologin.doikhu", false);
      this.luukhu = AutoConfig.loadInt("autologin.luukhu", -1);
      this.idmap = AutoConfig.loadInt("autologin.idmap", -1);
      this.reconnectDelaySec = AutoConfig.loadInt("autologin.delaySec", 10);
      if (this.reconnectDelaySec != 5 && this.reconnectDelaySec != 10
              && this.reconnectDelaySec != 15 && this.reconnectDelaySec != 30) {
         this.reconnectDelaySec = 10;
      }
   }

   private void saveLoginConfig() {
      AutoConfig.saveBool("autologin.enabled", this.isLogin);
      AutoConfig.saveBool("autologin.doikhu", this.doikhu);
      AutoConfig.saveInt("autologin.luukhu", this.luukhu);
      AutoConfig.saveInt("autologin.idmap", this.idmap);
      AutoConfig.saveInt("autologin.delaySec", this.reconnectDelaySec);
   }

   private void loadAutoOnOffConfig() {
      this.autoOnOffEnabled = AutoConfig.loadBool("autoonoff.enabled", false);
      this.offTime = AutoConfig.loadString("autoonoff.offtime", "3:30");
      this.onTime = AutoConfig.loadString("autoonoff.ontime", "5:00");

      parseTime(this.offTime, true);
      parseTime(this.onTime, false);
   }

   private void saveAutoOnOffConfig() {
      AutoConfig.saveBool("autoonoff.enabled", this.autoOnOffEnabled);
      AutoConfig.saveString("autoonoff.offtime", this.offTime);
      AutoConfig.saveString("autoonoff.ontime", this.onTime);
   }

   public void dispose() {
      saveLoginConfig();
      saveAutoOnOffConfig();
      this.timerService.clear();
   }
}