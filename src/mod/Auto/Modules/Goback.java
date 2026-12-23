package mod.Auto.Modules;

import main.GameCanvas;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.PathUtils;
import mod.UtilsGame.StringUtils;
import mod.Xmap.XmapController;
import mod.Xmap.XmapUtils;
import nro.*;

public class Goback extends AutoModule implements IActionListener, IChatable {
   private static Goback instance;
   private AutoTimerService timerService = new AutoTimerService();
   private boolean isGoBack;
   private boolean isGobackCoords;
   private boolean hasCustomGoback;
   private int gobackMapID = -1;
   private int gobackZoneID = -1;
   private int gobackX;
   private int gobackY;
   private int customMapID = -1;
   private int customZoneID = 0;
   private int customX;
   private int customY;
   private int minimumMPPercent = 0;
   private boolean returnToMain = false;

   private Goback() {
      super();
   }

   public static Goback getInstance() {
      if (instance == null) {
         instance = new Goback();
      }
      return instance;
   }

   public static Goback gI() {
      return getInstance();
   }

   public boolean isEnabled() {
      return this.isGoBack;
   }

   protected void onInit() {
      this.loadConfig();

      this.timerService.addTask(new AutoTimerService.Task(3000L) {
         protected void execute() {
            if (!isGoBack || !Session_ME.gI().isConnected() || !(GameCanvas.currentScreen instanceof GameScr)) {
               return;
            }

            Char myChar = Char.myCharz();
            if (myChar != null && (myChar.statusMe == 14 || myChar.cHP <= 0)) {
               Service.gI().returnTownFromDead();
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(2000L) {
         protected void execute() {
            if ((!isGoBack && !isGobackCoords) || !Session_ME.gI().isConnected() || !(GameCanvas.currentScreen instanceof GameScr)) {
               return;
            }

            Char myChar = Char.myCharz();
            if (myChar == null || TileMap.mapID < 0 || myChar.meDead || myChar.cHP <= 0
                    || myChar.statusMe == 14 || Char.ischangingMap || Char.isLoadingMap) {
               return;
            }

            if (isLowMP()) {
               handleLowMP(myChar);
               return;
            }

            if (!XmapController.isNavigating()) {
               handleGoback(myChar);
            }
         }
      });

      this.startAuto();
   }

   protected void onDispose() {
      this.saveConfig();
      this.timerService.clear();
   }

   protected void performAuto() {
      this.timerService.update();
   }

   protected void onAutoStart() {}

   protected void onAutoStop() {}

   public boolean isLowMP() {
      if (this.minimumMPPercent <= 0) {
         return false;
      }

      Char myChar = Char.myCharz();
      if (myChar == null || myChar.cMPFull <= 0) {
         return false;
      }

      return myChar.cMP < (myChar.cMPFull * this.minimumMPPercent / 100);
   }

   public void showMenu() {
      showMenu(this.returnToMain);
   }

   public void showMenu(boolean fromMain) {
      this.returnToMain = fromMain;
      String gobackLabel = this.isGoBack ? this.getMapName(this.gobackMapID) : "Tắt";
      String coordLabel = (this.isGoBack && this.isGobackCoords) ? "[" + this.gobackX + "-" + this.gobackY + "]" : "Tắt";
      String customLabel = this.hasCustomGoback ? "[" + this.customMapID + " " + this.customZoneID + " " + this.customX + " " + this.customY + "]" : "Tắt";

      SettingPanel.getInstance().create()
              .title("Goback")
              .addAction("Goback", gobackLabel, 1, null)
              .addAction("Goback tọa độ", coordLabel, 2, null)
              .addAction("Tùy chỉnh", customLabel, 3, null)
              .addAction("Về nhà khi MP dưới", "[" + this.minimumMPPercent + "%]", 4, null)
              .addAction("Quay lại", "", 99, null)
              .listener(this)
              .show();
   }

   private void handleGoback(Char myChar) {
      if (this.gobackMapID < 0) {
         return;
      }

      if (TileMap.mapID != this.gobackMapID) {
         XmapController.startXmap(this.gobackMapID);
         return;
      }

      if (this.gobackZoneID >= 0 && TileMap.zoneID != this.gobackZoneID) {
         Service.gI().requestChangeZone(this.gobackZoneID);
         return;
      }

      if (this.isGobackCoords) {
         if (myChar.cx != this.gobackX || myChar.cy != this.gobackY) {
            PathUtils.teleportTo(this.gobackX, this.gobackY);
         }
      }
   }

   private void handleLowMP(Char myChar) {
      int homeMapId = 21 + myChar.cgender;
      if (TileMap.mapID != homeMapId && !XmapController.isNavigating()) {
         XmapController.startXmap(homeMapId);
      }
   }

   public void perform(int idAction, Object p) {
      switch (idAction) {
         case 1:
            this.toggleGoback();
            break;
         case 2:
            this.toggleGobackCoords();
            break;
         case 3:
            this.toggleCustomGoback();
            break;
         case 4:
            this.openChatInput("Nhập %MP về nhà (0-99)", "%MP");
            break;
         case 99:
            if (this.returnToMain) {
               MainMod.gI().ShowMain();
            } else {
               AutoTrain.gI().showMenu();
            }
            break;
      }
   }

   private void toggleGoback() {
      if (!this.isGoBack) {
         this.isGoBack = true;
         this.setGobackPosition(false);
         String mapName = this.getMapName(this.gobackMapID);
         this.showInfo("Goback: Bật [" + mapName + " - Khu " + this.gobackZoneID + "]");
      } else {
         this.isGoBack = false;
         this.isGobackCoords = false;
         this.showInfo("Goback: Tắt");
      }

      this.saveConfig();
      this.showMenu();
   }

   private void toggleGobackCoords() {
      if (!this.isGobackCoords) {
         this.isGoBack = true;
         this.isGobackCoords = true;
         this.setGobackPosition(true);
         this.showInfo("Goback tọa độ: Bật [" + this.gobackX + "-" + this.gobackY + "]");
      } else {
         this.isGoBack = false;
         this.isGobackCoords = false;
         this.showInfo("Goback tọa độ: Tắt");
      }

      this.saveConfig();
      this.showMenu();
   }

   private void toggleCustomGoback() {
      if (!this.hasCustomGoback) {
         this.openChatInput("Nhập ID Khu X Y (Cách nhau dấu cách)", "ID Khu X Y");
      } else {
         this.hasCustomGoback = false;
         this.customMapID = -1;
         this.customZoneID = 0;
         this.customX = 0;
         this.customY = 0;
         this.showInfo("Đã tắt Custom Goback");
         this.saveConfig();
         this.showMenu();
      }
   }

   private void setGobackPosition(boolean includeCoords) {
      if (this.hasCustomGoback) {
         this.gobackMapID = this.customMapID;
         this.gobackZoneID = this.customZoneID;
         if (includeCoords) {
            this.gobackX = this.customX;
            this.gobackY = this.customY;
         }
      } else {
         this.gobackMapID = TileMap.mapID;
         this.gobackZoneID = TileMap.zoneID;
         if (includeCoords) {
            Char myChar = Char.myCharz();
            if (myChar != null) {
               this.gobackX = myChar.cx;
               this.gobackY = myChar.cy;
            }
         }
      }
   }

   public void onChatFromMe(String text, String to) {
      String input = ChatTextField.gI().tfChat.getText();
      if (StringUtils.isEmpty(input)) {
         this.onCancelChat();
         return;
      }

      String prompt = ChatTextField.gI().strChat;

      if (prompt.equals("Nhập %MP về nhà (0-99)")) {
         this.handleMPInput(input);
      } else if (prompt.equals("Nhập ID Khu X Y (Cách nhau dấu cách)")) {
         this.handleCustomInput(input);
      }
   }

   public void onCancelChat() {
      ChatTextField tf = ChatTextField.gI();
      tf.strChat = "Chat";
      tf.tfChat.name = "chat";
      tf.tfChat.setText("");
      tf.isShow = false;
      tf.parentScreen = GameScr.gI();
      tf.center = null;
      this.showMenu();
      GameCanvas.panel.show();
   }

   private void handleMPInput(String input) {
      try {
         int mp = Integer.parseInt(input);
         this.minimumMPPercent = Math.max(0, Math.min(99, mp));
         this.showInfo("Về nhà khi MP dưới: " + this.minimumMPPercent + "%");
         this.saveConfig();
      } catch (NumberFormatException e) {
         this.showInfo("Giá trị không hợp lệ");
      }
      this.onCancelChat();
   }

   private void handleCustomInput(String input) {
      try {
         String trimmed = input.trim();
         String[] parts = StringUtils.split(trimmed, ' ');

         if (parts.length != 4) {
            this.showInfo("Sai định dạng! Nhập: ID Khu X Y");
            this.onCancelChat();
            return;
         }

         int mapId = Integer.parseInt(parts[0]);
         int zoneId = Integer.parseInt(parts[1]);
         int x = Integer.parseInt(parts[2]);
         int y = Integer.parseInt(parts[3]);

         this.hasCustomGoback = true;
         this.customMapID = mapId;
         this.customZoneID = zoneId;
         this.customX = x;
         this.customY = y;

         this.showInfo("Đã lưu Custom: [ID:" + mapId + " Khu:" + zoneId + " X:" + x + " Y:" + y + "]");
         this.saveConfig();
      } catch (NumberFormatException e) {
         this.showInfo("Giá trị không hợp lệ! Nhập số");
      }
      this.onCancelChat();
   }

   private void openChatInput(String prompt, String name) {
      GameCanvas.panel.hide();
      ChatTextField.gI().strChat = prompt;
      ChatTextField.gI().tfChat.name = name;
      ChatTextField.gI().startChat("");
      ChatTextField.gI().parentScreen = this;
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   private String getMapName(int mapId) {
      if (mapId < 0) {
         return "Chưa chọn";
      }
      return XmapUtils.getMapNameById(mapId);
   }

   private void loadConfig() {
      this.isGoBack = AutoConfig.loadBool("goback.enabled", false);
      this.isGobackCoords = AutoConfig.loadBool("goback.useCoords", false);
      this.hasCustomGoback = AutoConfig.loadBool("goback.hasCustom", false);
      this.gobackMapID = AutoConfig.loadInt("goback.mapID", -1);
      this.gobackZoneID = AutoConfig.loadInt("goback.zoneID", -1);
      this.gobackX = AutoConfig.loadInt("goback.x", 0);
      this.gobackY = AutoConfig.loadInt("goback.y", 0);
      this.customMapID = AutoConfig.loadInt("goback.customMapID", -1);
      this.customZoneID = AutoConfig.loadInt("goback.customZoneID", 0);
      this.customX = AutoConfig.loadInt("goback.customX", 0);
      this.customY = AutoConfig.loadInt("goback.customY", 0);
      this.minimumMPPercent = AutoConfig.loadInt("goback.minMP", 0);
      this.minimumMPPercent = Math.max(0, Math.min(99, this.minimumMPPercent));
   }

   private void saveConfig() {
      AutoConfig.saveBool("goback.enabled", this.isGoBack);
      AutoConfig.saveBool("goback.useCoords", this.isGobackCoords);
      AutoConfig.saveBool("goback.hasCustom", this.hasCustomGoback);
      AutoConfig.saveInt("goback.mapID", this.gobackMapID);
      AutoConfig.saveInt("goback.zoneID", this.gobackZoneID);
      AutoConfig.saveInt("goback.x", this.gobackX);
      AutoConfig.saveInt("goback.y", this.gobackY);
      AutoConfig.saveInt("goback.customMapID", this.customMapID);
      AutoConfig.saveInt("goback.customZoneID", this.customZoneID);
      AutoConfig.saveInt("goback.customX", this.customX);
      AutoConfig.saveInt("goback.customY", this.customY);
      AutoConfig.saveInt("goback.minMP", this.minimumMPPercent);
   }
}