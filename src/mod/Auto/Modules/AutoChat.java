package mod.Auto.Modules;

import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.StringUtils;
import nro.GameScr;
import nro.IActionListener;
import nro.Service;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.TextField;

public class AutoChat extends AutoModule implements IActionListener, CommandListener {
   private static AutoChat instance;
   private AutoTimerService timerService = new AutoTimerService();
   private AutoTimerService.Task chatTask;
   public Form settingsForm;
   public Command saveCommand;
   public Command cancelCommand;
   public TextField chatContentField;
   public TextField delayField;
   private boolean isEnabled = false;
   private String chatContent = "";
   private int chatDelay = 5000;
   private int currentMessageIndex = 0;
   private String[] messages = new String[0];
   private String lastProcessedContent = "";

   private AutoChat() {
      super();
   }

   public static AutoChat getInstance() {
      if (instance == null) {
         instance = new AutoChat();
      }
      return instance;
   }

   public static AutoChat gI() {
      return getInstance();
   }

   protected void onInit() {
      this.loadConfig();
      this.initializeChatTask();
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

   private void initializeChatTask() {
      if (this.chatTask != null) {
         this.timerService.removeTask(this.chatTask);
      }

      this.chatTask = new AutoTimerService.Task((long) this.chatDelay) {
         protected void execute() {
            if (isEnabled) {
               sendChatMessage();
            }
         }
      };
      this.timerService.addTask(this.chatTask);
   }

   private void parseMessages() {
      if (!this.chatContent.equals(this.lastProcessedContent)) {
         if (!StringUtils.isEmpty(this.chatContent)) {
            this.messages = StringUtils.split(this.chatContent, ';');
            for (int i = 0; i < this.messages.length; i++) {
               this.messages[i] = this.messages[i].trim();
            }
         } else {
            this.messages = new String[0];
         }
         this.lastProcessedContent = this.chatContent;
         this.currentMessageIndex = 0;
      }
   }

   public void showMenu() {
      String statusText = this.isEnabled ? "Bật" : "Tắt";
      String messagesInfo = this.messages.length > 0 ? "[" + this.messages.length + " tin nhắn]" : "[Chưa có]";

      SettingPanel.getInstance().create()
              .title("Chat thường")
              .addAction("Tự động chat", statusText, 1, null)
              .addAction("Tùy chỉnh", messagesInfo, 2, null)
              .addAction("Quay lại", "", 99, null)
              .listener(this)
              .show();
   }

   public void perform(int idAction, Object p) {
      switch (idAction) {
         case 1:
            this.toggleAutoChat();
            break;
         case 2:
            this.openSettingsForm();
            break;
         case 99:
            MainMod.getInstance().ShowMain();
            break;
      }
   }

   private void toggleAutoChat() {
      this.isEnabled = !this.isEnabled;
      if (this.isEnabled) {
         this.parseMessages();
         if (this.messages.length == 0) {
            this.showInfo("Chưa có nội dung chat! Vui lòng tùy chỉnh trước");
            this.isEnabled = false;
         } else {
            this.showInfo("Auto Chat: Bật [" + this.messages.length + " tin nhắn, delay " + this.chatDelay + "ms]");
         }
      } else {
         this.showInfo("Auto Chat: Tắt");
      }

      this.saveConfig();
      this.showMenu();
   }

   public void setupSettingsForm() {
      this.settingsForm = new Form("Tùy chỉnh Auto Chat");
      this.settingsForm.append(this.chatContentField = new TextField("Nội dung chat (Cách nhau ;)", this.chatContent, 500000, 0));
      this.settingsForm.append(this.delayField = new TextField("Delay chat (>= 5000)", String.valueOf(this.chatDelay), 500, 2));
      this.settingsForm.addCommand(this.saveCommand = new Command("Lưu", 4, 1));
      this.settingsForm.addCommand(this.cancelCommand = new Command("Huỷ", 7, 1));
      this.settingsForm.setCommandListener(this);
   }

   private void openSettingsForm() {
      this.setupSettingsForm();
      Display.getDisplay(GameMidlet.instance).setCurrent(this.settingsForm);
   }

   public void commandAction(Command command, Displayable displayable) {
      if (command == this.saveCommand) {
         try {
            String content = this.chatContentField.getString().trim();
            String delayStr = this.delayField.getString().trim();
            int delay = Integer.parseInt(delayStr);

            if (delay < 5000) {
               Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
               GameCanvas.startOKDlg("Delay phải >= 5000ms");
               return;
            }

            this.chatContent = content;
            this.chatDelay = delay;
            this.parseMessages();
            this.initializeChatTask();
            this.saveConfig();

            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            this.showInfo("Đã lưu: " + this.messages.length + " tin nhắn, delay " + this.chatDelay + "ms");
            this.showMenu();

         } catch (NumberFormatException ex) {
            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            GameCanvas.startOKDlg("Lỗi: Delay phải là số >= 5000");
         } catch (Exception ex) {
            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            GameCanvas.startOKDlg("Lỗi khi lưu cài đặt: " + ex.getMessage());
         }
      }

      if (command == this.cancelCommand) {
         Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
         this.showMenu();
      }
   }

   private void sendChatMessage() {
      if (this.messages.length == 0) {
         return;
      }

      this.parseMessages();

      if (this.currentMessageIndex >= this.messages.length) {
         this.currentMessageIndex = 0;
      }

      String message = this.messages[this.currentMessageIndex];
      if (!StringUtils.isEmpty(message)) {
         Service service = Service.gI();
         if (service != null) {
            service.chat(message.trim());
         }
      }

      this.currentMessageIndex++;
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   private void loadConfig() {
      this.isEnabled = AutoConfig.loadBool("autochat.enabled", false);
      this.chatContent = AutoConfig.loadString("autochat.content", "");
      this.chatDelay = AutoConfig.loadInt("autochat.delay", 5000);
      if (this.chatDelay < 5000) {
         this.chatDelay = 5000;
      }
      this.parseMessages();
   }

   private void saveConfig() {
      AutoConfig.saveBool("autochat.enabled", this.isEnabled);
      AutoConfig.saveString("autochat.content", this.chatContent);
      AutoConfig.saveInt("autochat.delay", this.chatDelay);
   }
}