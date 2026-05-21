package mod.Auto.Modules;

import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.StringUtils;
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
   public int luukhu;
   public int idmap;
   private long lastChangeZoneTime = 0;
   private static final long ZONE_CHANGE_DELAY = 2000;
   private static final long STEP_DELAY = 750;
   private static final long LOGIN_ATTEMPT_DELAY = 30000;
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
      initAutoOnOff();
      dispose();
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
      SettingPanel.getInstance().create()
              .title("Kết nối")
              .addAction("Tự kết nối lại", this.isLogin ? "Bật" : "Tắt", 1, null)
              .addAction("Lưu khu hiện tại", this.doikhu ? "Bật" : "Tắt", 2, null)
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
            this.showInfo("Tự kết nối lại: " + (this.isLogin ? "Bật" : "Tắt"));
            this.showMenu();
            break;
         case 2:
            this.doikhu = !this.doikhu;
            if (this.doikhu) {
               this.idmap = TileMap.mapID;
               this.luukhu = TileMap.zoneID;
            }
            this.showInfo("Lưu khu hiện tại: " + (this.doikhu ? "Bật" : "Tắt"));
            this.showMenu();
            break;
         case 3:
            this.autoOnOffEnabled = !this.autoOnOffEnabled;
            saveAutoOnOffConfig();
            this.showInfo("Auto OnOFF: " + (this.autoOnOffEnabled ? "Bật" : "Tắt"));
            if (this.autoOnOffEnabled) {
               resetDailyFlags();
            }
            this.showMenu();
            break;
         case 4:
            openSetupForm();
            break;
         case 99:
            MainMod.gI().ShowAuto();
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
            timeWait = mSystem.currentTimeMillis() + LOGIN_ATTEMPT_DELAY;
         }
      }
   }

   public void update() {
      this.timerService.update();

      if (this.doikhu) {
         long currentTime = mSystem.currentTimeMillis();
         if (TileMap.zoneID != this.luukhu && TileMap.mapID == this.idmap && currentTime - lastChangeZoneTime >= ZONE_CHANGE_DELAY) {
            Service.gI().requestChangeZone(this.luukhu);
            this.lastChangeZoneTime = currentTime;
         }
      }

      if (!isLogin) {
         return;
      }

      if (GameCanvas.currentScreen instanceof LoginScr) {
         if (timeWait < mSystem.currentTimeMillis() && !Session_ME.gI().isConnected()) {
            LoginS();
            return;
         }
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
         GameCanvas.startOKDlg("Đang thử kết nối lại sau 30s!");
         step = 1;
      }
   }

   private void waitForReconnectDelay() {
      if (GameCanvas.currentScreen instanceof GameScr) {
         step = 0;
         return;
      }

      long timeRemaining = (LOGIN_ATTEMPT_DELAY - (mSystem.currentTimeMillis() - lastTimeAttemptLogin)) / 1000;
      if (timeRemaining > 0) {
         GameCanvas.startOKDlg("Thử kết nối lại sau " + timeRemaining + "s!");
      }

      if (mSystem.currentTimeMillis() - lastTimeAttemptLogin < LOGIN_ATTEMPT_DELAY) {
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
         lastTimeAttemptLogin = mSystem.currentTimeMillis() - LOGIN_ATTEMPT_DELAY + 1500;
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
      saveAutoOnOffConfig();
      this.timerService.clear();
   }
}