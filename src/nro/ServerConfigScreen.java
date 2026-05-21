package nro;

import main.GameCanvas;
import main.GameMidlet;

public final class ServerConfigScreen extends mScreen implements IActionListener {
   private static ServerConfigScreen instance;
   private final TField nameField = new TField();
   private final TField hostField = new TField();
   private final TField portField = new TField();
   private final Command cmdSave;
   private final Command cmdCancel;
   private int focusIndex;
   private int popupX;
   private int popupY;
   private int popupWidth;

   private ServerConfigScreen() {
      this.nameField.setIputType(0);
      this.hostField.setIputType(0);
      this.portField.setIputType(1);
      this.nameField.height = mScreen.ITEM_HEIGHT + 2;
      this.hostField.height = mScreen.ITEM_HEIGHT + 2;
      this.portField.height = mScreen.ITEM_HEIGHT + 2;
      this.nameField.name = mResources.server;
      this.hostField.name = "Host";
      this.portField.name = "Port";
      this.cmdSave = new Command(mResources.OK, this, 7001, (Object)null);
      this.cmdCancel = new Command(mResources.bu, this, 7002, (Object)null);
      super.center = this.cmdSave;
      super.left = this.cmdCancel;
      this.focusIndex = 0;
      this.updateLayout();
   }

   public static ServerConfigScreen gI() {
      if (instance == null) {
         instance = new ServerConfigScreen();
      }

      return instance;
   }

   public void show() {
      this.loadCurrentConfig();
      this.updateLayout();
      this.focusIndex = 0;
      this.setFocus(0);
      super.switchToMe();
   }

   public void switchToMe() {
      this.updateLayout();
      super.switchToMe();
   }

   private void loadCurrentConfig() {
      int index = ServerListScreen.ipSelect;
      String name = "";
      String host = "";
      short port = 14445;
      if (ServerListScreen.a != null && ServerListScreen.b != null && ServerListScreen.e != null && index >= 0 && index < ServerListScreen.a.length) {
         name = ServerListScreen.a[index];
         host = ServerListScreen.b[index];
         port = ServerListScreen.e[index];
      }

      this.nameField.setText(name);
      this.hostField.setText(host);
      this.portField.setText(String.valueOf(port));
   }

   private void updateLayout() {
      this.popupWidth = GameCanvas.w >= 200 ? 180 : 160;
      this.popupX = GameCanvas.w / 2 - this.popupWidth / 2;
      this.popupY = GameCanvas.hh - 70;
      if (GameCanvas.h <= 160) {
         this.popupY = 20;
      }

      int fieldWidth = this.popupWidth - 20;
      int fieldX = this.popupX + 10;
      this.nameField.width = fieldWidth;
      this.hostField.width = fieldWidth;
      this.portField.width = fieldWidth;
      this.nameField.a = fieldX;
      this.nameField.b = this.popupY + 20;
      this.hostField.a = fieldX;
      this.hostField.b = this.nameField.b + 35;
      this.portField.a = fieldX;
      this.portField.b = this.hostField.b + 35;
      this.cmdSave.x = GameCanvas.w / 2 - 84;
      this.cmdSave.y = this.portField.b + 60;
      this.cmdCancel.x = GameCanvas.w / 2 + 3;
      this.cmdCancel.y = this.cmdSave.y;
   }

   public void update() {
      this.nameField.update();
      this.hostField.update();
      this.portField.update();
      super.update();
      ++GameScr.cmx;
   }

   public void paint(mGraphics g) {
      GameCanvas.paintBackground(g);
      PopUp.paintPopUp(g, this.popupX, this.popupY - 10, this.popupWidth, 150, -1, true);
      this.nameField.paint(g);
      this.hostField.paint(g);
      this.portField.paint(g);
      super.paint(g);
   }

   public void updateKey() {
      if (GameCanvas.isTouch) {
         if (this.cmdSave.isPointerPressInside()) {
            this.cmdSave.performAction();
            return;
         }

         if (this.cmdCancel.isPointerPressInside()) {
            this.cmdCancel.performAction();
            return;
         }

         if (GameCanvas.isPointerJustRelease) {
            if (GameCanvas.isPointerHoldIn(this.nameField.a, this.nameField.b, this.nameField.width, this.nameField.height)) {
               this.setFocus(0);
               GameCanvas.isPointerJustRelease = false;
            } else if (GameCanvas.isPointerHoldIn(this.hostField.a, this.hostField.b, this.hostField.width, this.hostField.height)) {
               this.setFocus(1);
               GameCanvas.isPointerJustRelease = false;
            } else if (GameCanvas.isPointerHoldIn(this.portField.a, this.portField.b, this.portField.width, this.portField.height)) {
               this.setFocus(2);
               GameCanvas.isPointerJustRelease = false;
            }
         }
      }

      if (GameCanvas.keyPressed[2]) {
         GameCanvas.keyPressed[2] = false;
         this.changeFocus(-1);
      } else if (GameCanvas.keyPressed[8]) {
         GameCanvas.keyPressed[8] = false;
         this.changeFocus(1);
      }

      super.updateKey();
   }

   private void changeFocus(int delta) {
      int newFocus = this.focusIndex + delta;
      if (newFocus < 0) {
         newFocus = 2;
      } else if (newFocus > 2) {
         newFocus = 0;
      }

      this.setFocus(newFocus);
   }

   private void setFocus(int index) {
      this.focusIndex = index;
      this.nameField.isFocus = index == 0;
      this.hostField.isFocus = index == 1;
      this.portField.isFocus = index == 2;
   }

   public void keyPress(int keyCode) {
      if (this.nameField.isFocus) {
         this.nameField.keyPress(keyCode);
      } else if (this.hostField.isFocus) {
         this.hostField.keyPress(keyCode);
      } else if (this.portField.isFocus) {
         this.portField.keyPress(keyCode);
      }

      super.keyPress(keyCode);
   }

   public void perform(int action, Object data) {
      if (action == 7002) {
         GameCanvas.serverScreen.switchToMe();
      } else {
         if (action == 7001) {
            this.saveConfig();
         }

      }
   }

   private void saveConfig() {
      int index = ServerListScreen.ipSelect;
      String name = this.trim(this.nameField.getText());
      String host = this.trim(this.hostField.getText());
      String portText = this.trim(this.portField.getText());

      if (host.length() == 0) {
         GameCanvas.startOKDlg(mResources.maychutathoacmatsong);
         return;
      }

      short fallbackPort = 14445;
      if (ServerListScreen.e != null && index >= 0 && index < ServerListScreen.e.length) {
         fallbackPort = ServerListScreen.e[index];
      }

      short port = this.parsePort(portText, fallbackPort);
      if (port <= 0) {
         GameCanvas.startOKDlg(mResources.maychutathoacmatsong);
         return;
      }

      if (name.length() == 0 && ServerListScreen.a != null && index >= 0 && index < ServerListScreen.a.length) {
         name = ServerListScreen.a[index];
      }

      ServerListScreen.applyManualServer(name, host, port);
      GameMidlet.IP = host;
      GameMidlet.PORT = port;
      LoginScr.serverName = name;

      if (index >= 0) {
         Rms.saveRMSInt("svselect", index);
      }
      GameCanvas.endDlg();
      GameMidlet.instance.exit();
   }

   private String trim(String value) {
      return value == null ? "" : value.trim();
   }

   private short parsePort(String value, short fallback) {
      if (value != null && value.length() != 0) {
         try {
            int parsed = Integer.parseInt(value);
            if (parsed > 0 && parsed <= 65535) {
               return (short)parsed;
            }
         } catch (Exception var4) {
            var4.printStackTrace();
         }

         return fallback;
      } else {
         return fallback;
      }
   }
}