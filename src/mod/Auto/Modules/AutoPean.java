package mod.Auto.Modules;

import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Base.AutoModule;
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

public class AutoPean extends AutoModule implements IActionListener, IChatable, CommandListener {
   private static AutoPean instance;
   private AutoTimerService timerService = new AutoTimerService();
   public Form text;
   public Command save;
   public Command cancel;
   public TextField namesField;
   private boolean isAutoRequestPean = false;
   private boolean isAutoDonatePean = false;
   private boolean isAutoHarvestPean = false;
   private String targetNames = "";
   private String[] targetNameList = new String[0];
   private int minimumHP = 0;
   private int minimumMP = 0;
   private int minimumHPPercent = 0;
   private int minimumMPPercent = 0;
   private static final long REQUEST_PEAN_INTERVAL = 301000L;
   private static final int MIN_PEAN_IN_BOX = 20;
   private static final int MIN_HP_POTION = 10;

   private AutoPean() {
      super();
   }

   public static AutoPean getInstance() {
      if (instance == null) {
         instance = new AutoPean();
      }
      return instance;
   }

   public static AutoPean gI() {
      return getInstance();
   }

   protected void onInit() {
      this.loadConfig();

      this.timerService.addTask(new AutoTimerService.Task(301000) {
         protected void execute() {
            if (isAutoRequestPean) {
               requestPean();
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(1000) {
         protected void execute() {
            if (isAutoDonatePean) {
               donatePean();
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(5000) {
         protected void execute() {
            if (isAutoHarvestPean) {
               harvestPean();
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(1000) {
         protected void execute() {
            Char c = Char.myCharz();
            if (c != null && !c.meDead) {
               autoUsePean();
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

   private void parseTargetNames() {
      if (!StringUtils.isEmpty(this.targetNames)) {
         this.targetNameList = StringUtils.split(this.targetNames, ';');
         for (int i = 0; i < this.targetNameList.length; i++) {
            this.targetNameList[i] = this.targetNameList[i].trim();
         }
      } else {
         this.targetNameList = new String[0];
      }
   }

   public void showMenu() {
      String hpLabel = this.minimumHP > 0 ? NinjaUtil.getMoneys(this.minimumHP) : "Tắt";
      String hpPercentLabel = this.minimumHPPercent > 0 ? this.minimumHPPercent + "%" : "Tắt";
      String mpLabel = this.minimumMP > 0 ? NinjaUtil.getMoneys(this.minimumMP) : "Tắt";
      String mpPercentLabel = this.minimumMPPercent > 0 ? this.minimumMPPercent + "%" : "Tắt";
      String targetLabel = this.targetNameList.length > 0 ? "[" + this.targetNameList.length + " người]" : "[Tất cả]";

      SettingPanel.getInstance().create()
              .title("Auto Đậu Thần")
              .addAction("Xin Đậu", this.isAutoRequestPean ? "Bật" : "Tắt", 1, null)
              .addAction("Cho Đậu", this.isAutoDonatePean ? "Bật" : "Tắt", 2, null)
              .addAction("Tên muốn cho", targetLabel, 8, null)
              .addAction("Thu Đậu", this.isAutoHarvestPean ? "Bật" : "Tắt", 3, null)
              .addAction("HP", hpLabel, 4, null)
              .addAction("% HP", hpPercentLabel, 5, null)
              .addAction("MP", mpLabel, 6, null)
              .addAction("% MP", mpPercentLabel, 7, null)
              .addAction("Quay lại", "", 99, null)
              .listener(this)
              .show();
   }

   public void perform(int idAction, Object p) {
      switch (idAction) {
         case 1:
            this.isAutoRequestPean = !this.isAutoRequestPean;
            this.showInfo("Xin Đậu: " + (this.isAutoRequestPean ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 2:
            this.isAutoDonatePean = !this.isAutoDonatePean;
            this.showInfo("Cho Đậu: " + (this.isAutoDonatePean ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 3:
            this.isAutoHarvestPean = !this.isAutoHarvestPean;
            this.showInfo("Thu Đậu: " + (this.isAutoHarvestPean ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 4:
            this.openChatInput("Nhập HP tối thiểu để dùng đậu", "Min HP");
            break;
         case 5:
            this.openChatInput("Nhập % HP tối thiểu (1-99)", "Min % HP");
            break;
         case 6:
            this.openChatInput("Nhập MP tối thiểu để dùng đậu", "Min MP");
            break;
         case 7:
            this.openChatInput("Nhập % MP tối thiểu (1-99)", "Min % MP");
            break;
         case 8:
            this.openNamesForm();
            break;
         case 99:
            MainMod.getInstance().ShowMain();
            break;
      }
   }

   public void setupNamesForm() {
      this.text = new Form("Tên muốn cho đậu");
      this.text.append(this.namesField = new TextField("Tên (Cách nhau ;)", this.targetNames, 500000, 0));
      this.text.addCommand(this.save = new Command("Lưu", 4, 1));
      this.text.addCommand(this.cancel = new Command("Huỷ", 7, 1));
      this.text.setCommandListener(this);
   }

   private void openNamesForm() {
      this.setupNamesForm();
      Display.getDisplay(GameMidlet.instance).setCurrent(this.text);
   }

   public void commandAction(Command command, Displayable displayable) {
      if (command == this.save) {
         try {
            String input = this.namesField.getString().trim();

            this.targetNames = input;
            this.parseTargetNames();
            this.saveConfig();

            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);

            if (this.targetNameList.length > 0) {
               this.showInfo("Chỉ cho đậu: " + this.targetNameList.length + " người");
            } else {
               this.showInfo("Đã tắt lọc tên - Cho đậu tất cả");
            }

            this.showMenu();

         } catch (Exception ex) {
            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            GameCanvas.startOKDlg("Lỗi khi lưu: " + ex.getMessage());
         }
      }

      if (command == this.cancel) {
         Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
         this.showMenu();
      }
   }

   public void onChatFromMe(String text, String to) {
      String input = ChatTextField.gI().tfChat.getText();
      if (StringUtils.isEmpty(input)) {
         this.onCancelChat();
         return;
      }

      String prompt = ChatTextField.gI().strChat;

      if (prompt.equals("Nhập HP tối thiểu để dùng đậu")) {
         this.handleMinHPInput(input);
      } else if (prompt.equals("Nhập % HP tối thiểu (1-99)")) {
         this.handleMinHPPercentInput(input);
      } else if (prompt.equals("Nhập MP tối thiểu để dùng đậu")) {
         this.handleMinMPInput(input);
      } else if (prompt.equals("Nhập % MP tối thiểu (1-99)")) {
         this.handleMinMPPercentInput(input);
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

   private void requestPean() {
      Service.gI().clanMessage(1, "", -1);
   }

   private void donatePean() {
      if (ClanMessage.vMessage == null) return;
      for (int i = 0; i < ClanMessage.vMessage.size(); i++) {
         ClanMessage msg = (ClanMessage) ClanMessage.vMessage.elementAt(i);
         if (this.isDonatable(msg)) {
            if (this.isTargetPlayer(msg.playerName)) {
               Service.gI().clanDonate(msg.id);
               break;
            }
         }
      }
   }

   private void harvestPean() {
      if (!this.isInHomeMap()) return;

      int peanInBox = this.countPeanInBox();

      if (peanInBox < MIN_PEAN_IN_BOX) {
         this.movePeanFromBagToBox();
      }

      if (this.shouldHarvestFromTree(peanInBox)) {
         this.harvestPeanFromTree();
      }
   }

   private void autoUsePean() {
      Char myChar = Char.myCharz();
      if (myChar == null || myChar.meDead || GameScr.hpPotion <= 0 || myChar.cHP <= 0) {
         return;
      }

      boolean needHP = this.checkNeedHP(myChar);
      boolean needMP = this.checkNeedMP(myChar);

      if (needHP || needMP) {
         GameScr.gI().doUseHP();
      }
   }

   private boolean isDonatable(ClanMessage msg) {
      if (msg == null || msg.playerName == null) return false;
      Char c = Char.myCharz();
      if (c == null || c.cName == null) return false;
      return msg.maxCap != 0 && !msg.playerName.equals(c.cName) && msg.recieve != msg.maxCap;
   }

   private boolean isInHomeMap() {
      int mapId = TileMap.mapID;
      return mapId == 21 || mapId == 22 || mapId == 23;
   }

   private boolean isTargetPlayer(String playerName) {
      if (this.targetNameList.length == 0) {
         return true;
      }

      if (StringUtils.isEmpty(playerName)) {
         return false;
      }

      String targetPlayer = playerName.trim();

      for (int i = 0; i < this.targetNameList.length; i++) {
         String name = this.targetNameList[i];
         if (!StringUtils.isEmpty(name) && name.equalsIgnoreCase(targetPlayer)) {
            return true;
         }
      }
      return false;
   }

   private int countPeanInBox() {
      Char c = Char.myCharz();
      if (c == null || c.arrItemBox == null) return 0;
      int count = 0;
      Item[] box = Char.myCharz().arrItemBox;

      for (int i = 0; i < box.length; i++) {
         if (box[i] != null && box[i].template.type == 6) {
            count += box[i].quantity;
         }
      }
      return count;
   }

   private void movePeanFromBagToBox() {
      Char c = Char.myCharz();
      if (c == null || c.arrItemBag == null) return;
      Item[] bag = Char.myCharz().arrItemBag;

      for (int i = 0; i < bag.length; i++) {
         if (bag[i] != null && bag[i].template.type == 6) {
            Service.gI().getItem((byte) 1, (byte) i);
            break;
         }
      }
   }

   private boolean shouldHarvestFromTree(int peanInBox) {
      if (GameScr.gI().magicTree == null) return false;
      return GameScr.gI().magicTree.currPeas > 0 && (GameScr.hpPotion < MIN_HP_POTION || peanInBox < MIN_PEAN_IN_BOX);
   }

   private void harvestPeanFromTree() {
      Service.gI().openMenu(4);
      Service.gI().confirmMenu((short) 4, (byte) 0);
   }

   private boolean checkNeedHP(Char myChar) {
      if (this.minimumHP > 0 && myChar.cHP <= this.minimumHP) return true;
      if (this.minimumHPPercent > 0 && myChar.cHPFull > 0) {
         int hpPercent = (myChar.cHP * 100) / myChar.cHPFull;
         if (hpPercent <= this.minimumHPPercent) return true;
      }
      return false;
   }

   private boolean checkNeedMP(Char myChar) {
      if (this.minimumMP > 0 && myChar.cMP <= this.minimumMP) return true;
      if (this.minimumMPPercent > 0 && myChar.cMPFull > 0) {
         int mpPercent = (myChar.cMP * 100) / myChar.cMPFull;
         if (mpPercent <= this.minimumMPPercent) return true;
      }
      return false;
   }

   private void handleMinHPInput(String input) {
      try {
         int value = Integer.parseInt(input);
         this.minimumHP = value > 0 ? value : 0;
         this.showInfo("Auto đậu khi HP dưới: " + NinjaUtil.getMoneys(this.minimumHP));
         this.saveConfig();
      } catch (Exception e) {
         this.showInfo("Giá trị không hợp lệ");
      }
      this.onCancelChat();
   }

   private void handleMinHPPercentInput(String input) {
      try {
         int percent = Integer.parseInt(input);
         if (percent > 99) percent = 99;
         if (percent < 0) percent = 0;
         this.minimumHPPercent = percent;
         this.showInfo("Auto đậu khi HP dưới: " + this.minimumHPPercent + "%");
         this.saveConfig();
      } catch (Exception e) {
         this.showInfo("Giá trị không hợp lệ");
      }
      this.onCancelChat();
   }

   private void handleMinMPInput(String input) {
      try {
         int value = Integer.parseInt(input);
         this.minimumMP = value > 0 ? value : 0;
         this.showInfo("Auto đậu khi MP dưới: " + NinjaUtil.getMoneys(this.minimumMP));
         this.saveConfig();
      } catch (Exception e) {
         this.showInfo("Giá trị không hợp lệ");
      }
      this.onCancelChat();
   }

   private void handleMinMPPercentInput(String input) {
      try {
         int percent = Integer.parseInt(input);
         if (percent > 99) percent = 99;
         if (percent < 0) percent = 0;
         this.minimumMPPercent = percent;
         this.showInfo("Auto đậu khi MP dưới: " + this.minimumMPPercent + "%");
         this.saveConfig();
      } catch (Exception e) {
         this.showInfo("Giá trị không hợp lệ");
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

   private void loadConfig() {
      this.isAutoRequestPean = AutoConfig.loadBool("pean.request", false);
      this.isAutoDonatePean = AutoConfig.loadBool("pean.donate", false);
      this.isAutoHarvestPean = AutoConfig.loadBool("pean.harvest", false);
      this.targetNames = AutoConfig.loadString("pean.targetNames", "");
      this.parseTargetNames();
      this.minimumHP = AutoConfig.loadInt("pean.minHP", 0);
      this.minimumMP = AutoConfig.loadInt("pean.minMP", 0);
      this.minimumHPPercent = AutoConfig.loadInt("pean.minHPPercent", 0);
      this.minimumMPPercent = AutoConfig.loadInt("pean.minMPPercent", 0);
   }

   private void saveConfig() {
      AutoConfig.saveBool("pean.request", this.isAutoRequestPean);
      AutoConfig.saveBool("pean.donate", this.isAutoDonatePean);
      AutoConfig.saveBool("pean.harvest", this.isAutoHarvestPean);
      AutoConfig.saveString("pean.targetNames", this.targetNames);
      AutoConfig.saveInt("pean.minHP", this.minimumHP);
      AutoConfig.saveInt("pean.minMP", this.minimumMP);
      AutoConfig.saveInt("pean.minHPPercent", this.minimumHPPercent);
      AutoConfig.saveInt("pean.minMPPercent", this.minimumMPPercent);
   }
}