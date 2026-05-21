package mod.Auto.Modules;

import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.StringUtils;
import mod.UtilsGame.CollectionsLib.ArrayList;
import nro.*;

import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.TextField;

public class AutoPick extends AutoModule implements IActionListener, IChatable, CommandListener {
   private static AutoPick instance;
   private final AutoTimerService timerService = new AutoTimerService();
   public Form settingsForm;
   public Command saveCommand;
   public Command cancelCommand;
   public TextField inputField;
   private boolean isAutoPick = false;
   private boolean isPickAll = true;
   private boolean isPickByList = false;
   private boolean isOnlyMyItems = false;
   private int pickDistance = 50;
   private ArrayList whiteList = new ArrayList();
   private ArrayList blackList = new ArrayList();
   private boolean isPicking = false;
   private boolean isAutoDrop = false;
   private ArrayList dropList = new ArrayList();
   private long lastTimePickedItem = 0L;
   private long lastTimeDroppedItem = 0L;
   private static final long DROP_INTERVAL_MS = 800L;
   private static final long PICK_INTERVAL_MS = 550L;
   private static final int COUNT_CAP = 64;
   private final int[] pickIds = new int[COUNT_CAP];
   private final byte[] pickCounts = new byte[COUNT_CAP];
   private int pickHead = 0;
   private int formMode = 0;
   private String whiteListString = "";
   private String blackListString = "";
   private String dropListString = "";

   private AutoPick() {
      super();
   }

   public static AutoPick getInstance() {
      if (instance == null) {
         instance = new AutoPick();
      }
      return instance;
   }

   public static AutoPick gI() {
      return getInstance();
   }

   protected void onInit() {
      this.loadConfig();

      this.timerService.addTask(new AutoTimerService.Task(100L) {
         protected void execute() {
            autoPickLogic();
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(200L) {
         protected void execute() {
            autoDropLogic();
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

   private void loadConfig() {
      this.isAutoPick = AutoConfig.loadBool("pick.enabled", false);
      this.isPickAll = AutoConfig.loadBool("pick.pickAll", true);
      this.isPickByList = AutoConfig.loadBool("pick.pickByList", false);
      this.isOnlyMyItems = AutoConfig.loadBool("pick.onlyMyItems", false);
      this.pickDistance = AutoConfig.loadInt("pick.distance", 50);
      if (this.pickDistance < 50) {
         this.pickDistance = 50;
      }
      if (this.pickDistance > 500) {
         this.pickDistance = 500;
      }
      this.whiteListString = AutoConfig.loadString("pick.whiteList", "");
      this.parseWhiteList();
      this.blackListString = AutoConfig.loadString("pick.blackList", "");
      this.parseBlackList();
      this.isAutoDrop = AutoConfig.loadBool("pick.autoDrop", false);
      this.dropListString = AutoConfig.loadString("pick.dropList", "");
      this.parseDropList();
   }

   private void parseWhiteList() {
      this.whiteList.clear();
      if (!StringUtils.isEmpty(this.whiteListString)) {
         String[] items = StringUtils.split(this.whiteListString, ';');
         for (int i = 0; i < items.length; i++) {
            try {
               String item = items[i].trim();
               if (!StringUtils.isEmpty(item)) {
                  int id = Integer.parseInt(item);
                  if (!this.containsInt(this.whiteList, id)) {
                     this.whiteList.add(new Integer(id));
                  }
               }
            } catch (Exception e) {}
         }
      }
   }

   private void parseBlackList() {
      this.blackList.clear();
      if (!StringUtils.isEmpty(this.blackListString)) {
         String[] items = StringUtils.split(this.blackListString, ';');
         for (int i = 0; i < items.length; i++) {
            try {
               String item = items[i].trim();
               if (!StringUtils.isEmpty(item)) {
                  int id = Integer.parseInt(item);
                  if (!this.containsInt(this.blackList, id)) {
                     this.blackList.add(new Integer(id));
                  }
               }
            } catch (Exception e) {}
         }
      }
   }

   private void parseDropList() {
      this.dropList.clear();
      if (!StringUtils.isEmpty(this.dropListString)) {
         String[] items = StringUtils.split(this.dropListString, ';');
         for (int i = 0; i < items.length; i++) {
            try {
               String item = items[i].trim();
               if (!StringUtils.isEmpty(item)) {
                  int id = Integer.parseInt(item);
                  if (!this.containsInt(this.dropList, id)) {
                     this.dropList.add(new Integer(id));
                  }
               }
            } catch (Exception e) {}
         }
      }
   }

   private boolean containsInt(ArrayList list, int value) {
      for (int i = 0; i < list.size(); i++) {
         Integer val = (Integer) list.get(i);
         if (val.intValue() == value) {
            return true;
         }
      }
      return false;
   }

   private void saveConfig() {
      AutoConfig.saveBool("pick.enabled", this.isAutoPick);
      AutoConfig.saveBool("pick.pickAll", this.isPickAll);
      AutoConfig.saveBool("pick.pickByList", this.isPickByList);
      AutoConfig.saveBool("pick.onlyMyItems", this.isOnlyMyItems);
      AutoConfig.saveInt("pick.distance", this.pickDistance);
      AutoConfig.saveString("pick.whiteList", this.whiteListString);
      AutoConfig.saveString("pick.blackList", this.blackListString);
      AutoConfig.saveBool("pick.autoDrop", this.isAutoDrop);
      AutoConfig.saveString("pick.dropList", this.dropListString);
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   public void showMenu() {
      String pickMode = this.isPickAll ? "Nhặt tất cả" : (this.isPickByList ? "Theo danh sách" : "Không xác định");
      String whiteListInfo = this.whiteList.size() > 0 ? "[" + this.whiteList.size() + " item]" : "[Trống]";
      String blackListInfo = this.blackList.size() > 0 ? "[" + this.blackList.size() + " item]" : "[Trống]";
      String dropListInfo = this.dropList.size() > 0 ? "[" + this.dropList.size() + " item]" : "[Trống]";

      SettingPanel.getInstance().create()
              .title("Tự động nhặt")
              .addAction("Auto nhặt", this.isAutoPick ? "Bật" : "Tắt", 1, null)
              .addAction("Chế độ", pickMode, 2, null)
              .addAction("Chỉ nhặt đồ của bản thân", this.isOnlyMyItems ? "Bật" : "Tắt", 3, null)
              .addAction("Khoảng cách", "[" + this.pickDistance + "px]", 4, null)
              .addAction("Auto vứt đồ", this.isAutoDrop ? "Bật" : "Tắt", 5, null)
              .addAction("Danh sách nhặt", whiteListInfo, 6, null)
              .addAction("Danh sách không nhặt", blackListInfo, 7, null)
              .addAction("Danh sách vứt", dropListInfo, 8, null)
              .addAction("Quay lại", "", 999, null)
              .listener(this)
              .show();
   }

   public void perform(int idAction, Object p) {
      switch (idAction) {
         case 1:
            this.isAutoPick = !this.isAutoPick;
            this.showInfo("Auto Nhặt: " + (this.isAutoPick ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 2:
            if (this.isPickAll) {
               this.isPickAll = false;
               this.isPickByList = true;
            } else {
               this.isPickAll = true;
               this.isPickByList = false;
            }
            this.showInfo("Chế độ: " + (this.isPickAll ? "Nhặt tất cả" : "Theo danh sách"));
            this.saveConfig();
            this.showMenu();
            break;
         case 3:
            this.isOnlyMyItems = !this.isOnlyMyItems;
            this.showInfo("Chỉ nhặt đồ của bản thân: " + (this.isOnlyMyItems ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 4:
            this.openChatInput("Nhập khoảng cách (50-500)", "Distance");
            break;
         case 5:
            this.isAutoDrop = !this.isAutoDrop;
            this.showInfo("Auto Vứt: " + (this.isAutoDrop ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 6:
            this.openWhiteListForm();
            break;
         case 7:
            this.openBlackListForm();
            break;
         case 8:
            this.openDropListForm();
            break;
         case 999:
            MainMod.getInstance().ShowMain();
            break;
      }
   }

   public void setupWhiteListForm() {
      this.settingsForm = new Form("Danh sách nhặt");
      this.settingsForm.append(this.inputField = new TextField("ID item (Cách nhau ;)", this.whiteListString, 500000, 0));
      this.settingsForm.addCommand(this.saveCommand = new Command("Lưu", 4, 1));
      this.settingsForm.addCommand(this.cancelCommand = new Command("Huỷ", 7, 1));
      this.settingsForm.setCommandListener(this);
   }

   public void setupBlackListForm() {
      this.settingsForm = new Form("Danh sách không nhặt");
      this.settingsForm.append(this.inputField = new TextField("ID item (Cách nhau ;)", this.blackListString, 500000, 0));
      this.settingsForm.addCommand(this.saveCommand = new Command("Lưu", 4, 1));
      this.settingsForm.addCommand(this.cancelCommand = new Command("Huỷ", 7, 1));
      this.settingsForm.setCommandListener(this);
   }

   public void setupDropListForm() {
      this.settingsForm = new Form("Danh sách vứt");
      this.settingsForm.append(this.inputField = new TextField("ID item (Cách nhau ;)", this.dropListString, 500000, 0));
      this.settingsForm.addCommand(this.saveCommand = new Command("Lưu", 4, 1));
      this.settingsForm.addCommand(this.cancelCommand = new Command("Huỷ", 7, 1));
      this.settingsForm.setCommandListener(this);
   }

   private void openWhiteListForm() {
      this.formMode = 1;
      this.setupWhiteListForm();
      Display.getDisplay(GameMidlet.instance).setCurrent(this.settingsForm);
   }

   private void openBlackListForm() {
      this.formMode = 2;
      this.setupBlackListForm();
      Display.getDisplay(GameMidlet.instance).setCurrent(this.settingsForm);
   }

   private void openDropListForm() {
      this.formMode = 3;
      this.setupDropListForm();
      Display.getDisplay(GameMidlet.instance).setCurrent(this.settingsForm);
   }

   private void openChatInput(String prompt, String name) {
      GameCanvas.panel.hide();
      ChatTextField.gI().strChat = prompt;
      ChatTextField.gI().tfChat.name = name;
      ChatTextField.gI().startChat("");
      ChatTextField.gI().parentScreen = this;
   }

   public void onChatFromMe(String text, String to) {
      String input = ChatTextField.gI().tfChat.getText();
      if (StringUtils.isEmpty(input)) {
         this.onCancelChat();
         return;
      }

      String prompt = ChatTextField.gI().tfChat.name;
      if (prompt.equals("Distance")) {
         this.handleDistanceInput(input);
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

   private void handleDistanceInput(String input) {
      try {
         int distance = Integer.parseInt(input.trim());
         if (distance < 50) {
            distance = 50;
         }
         if (distance > 500) {
            distance = 500;
         }
         this.pickDistance = distance;
         this.showInfo("Khoảng cách nhặt: " + this.pickDistance + "px");
         this.saveConfig();
      } catch (NumberFormatException e) {
         this.showInfo("Giá trị không hợp lệ! Nhập số từ 50-500");
      }
      this.onCancelChat();
   }

   public void commandAction(Command command, Displayable displayable) {
      if (command == this.saveCommand) {
         try {
            String input = this.inputField.getString().trim();

            if (this.formMode == 1) {
               this.whiteListString = input;
               this.parseWhiteList();
               this.saveConfig();
               Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
               this.showInfo("Đã lưu danh sách nhặt: " + this.whiteList.size() + " item");
               this.showMenu();
            } else if (this.formMode == 2) {
               this.blackListString = input;
               this.parseBlackList();
               this.saveConfig();
               Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
               this.showInfo("Đã lưu danh sách không nhặt: " + this.blackList.size() + " item");
               this.showMenu();
            } else if (this.formMode == 3) {
               this.dropListString = input;
               this.parseDropList();
               this.saveConfig();
               Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
               this.showInfo("Đã lưu danh sách vứt: " + this.dropList.size() + " item");
               this.showMenu();
            }
         } catch (Exception ex) {
            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            GameCanvas.startOKDlg("Lỗi khi lưu: " + ex.getMessage());
         }
      }

      if (command == this.cancelCommand) {
         Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
         this.showMenu();
      }
   }

   public void paint(mGraphics g) {
      if (this.isAutoPick) {
         Char myChar = Char.myCharz();
         if (myChar != null) {
            g.setColor(-16711936);
            int cx = myChar.cx - GameScr.cmx;
            int cy = myChar.cy - GameScr.cmy;

            for (int angle = 0; angle < 360; angle++) {
               double radian = Math.toRadians((double) angle);
               int x = cx + (int) ((double) this.pickDistance * Math.cos(radian));
               int y = cy + (int) ((double) this.pickDistance * Math.sin(radian));
               g.fillRect(x, y, 1, 1);
            }
         }
      }
   }

   private void autoPickLogic() {
      Char myChar = Char.myCharz();
      if (myChar != null) {
         int gender = myChar.cgender;
         int homeMapId = 21 + gender;

         if (TileMap.mapID == homeMapId) {
            this.isPicking = false;
         } else if (this.isAutoPick && GameScr.vItemMap != null && GameScr.vItemMap.size() != 0) {
            if (this.isBagFull()) {
               this.isPicking = false;
            } else {
               long currentTime = mSystem.currentTimeMillis();
               if (currentTime - this.lastTimePickedItem >= PICK_INTERVAL_MS) {
                  Char me = Char.myCharz();
                  int myId = me.charID;
                  int radius2 = this.pickDistance * this.pickDistance;
                  boolean foundItem = false;

                  for (int i = GameScr.vItemMap.size() - 1; i >= 0; i--) {
                     ItemMap itemMap = (ItemMap) GameScr.vItemMap.elementAt(i);

                     if (itemMap != null && !this.isInBlackList(itemMap.template.id)) {
                        if (itemMap.template.id == 74) {
                           this.pickItem(itemMap);
                           foundItem = true;
                           this.isPicking = true;
                           this.lastTimePickedItem = currentTime;
                           return;
                        }

                        if (this.shouldPickItem(itemMap)) {
                           if (this.isOnlyMyItems) {
                              boolean isMyItem = itemMap.playerId == myId || itemMap.playerId == -1;
                              if (!isMyItem) {
                                 continue;
                              }
                           }

                           if (this.getPickCount(itemMap.itemMapID) < 10) {
                              int dx = me.cx - itemMap.x;
                              int dy = me.cy - itemMap.y;
                              int distance2 = dx * dx + dy * dy;

                              if (distance2 <= radius2) {
                                 foundItem = true;
                                 int distance = (int) Math.sqrt((double) distance2);

                                 if (distance >= 100) {
                                    me.cx = itemMap.x;
                                    Service.gI().charMove();
                                 } else if (distance > 60 && distance < 100) {
                                    me.currentMovePoint = new MovePoint(itemMap.x, itemMap.y);
                                 }

                                 this.pickItem(itemMap);
                                 this.isPicking = true;
                                 this.lastTimePickedItem = currentTime;
                                 return;
                              }
                           }
                        }
                     }
                  }

                  if (!foundItem) {
                     this.isPicking = false;
                  }
               }
            }
         } else {
            this.isPicking = false;
         }
      }
   }

   private void autoDropLogic() {
      if (this.isAutoDrop && this.dropList.size() != 0) {
         long currentTime = mSystem.currentTimeMillis();
         if (currentTime - this.lastTimeDroppedItem >= DROP_INTERVAL_MS) {
            Char myChar = Char.myCharz();
            if (myChar != null && myChar.arrItemBag != null) {
               for (int i = 0; i < myChar.arrItemBag.length; i++) {
                  Item item = myChar.arrItemBag[i];
                  if (item != null && this.isInDropList(item.template.id)) {
                     Service.gI().useItem((byte) 2, (byte) 1, (byte) i, (short) -1);
                     this.lastTimeDroppedItem = currentTime;
                     this.showInfo("Đã vứt: " + item.template.name);
                     return;
                  }
               }
            }
         }
      }
   }

   private boolean isInDropList(int itemId) {
      for (int i = 0; i < this.dropList.size(); i++) {
         Integer val = (Integer) this.dropList.get(i);
         if (val.intValue() == itemId) {
            return true;
         }
      }
      return false;
   }

   private boolean isInBlackList(int itemId) {
      for (int i = 0; i < this.blackList.size(); i++) {
         Integer val = (Integer) this.blackList.get(i);
         if (val.intValue() == itemId) {
            return true;
         }
      }
      return false;
   }

   private boolean isBagFull() {
      Char myChar = Char.myCharz();
      if (myChar != null && myChar.arrItemBag != null) {
         for (int i = 0; i < myChar.arrItemBag.length; i++) {
            if (myChar.arrItemBag[i] == null) {
               return false;
            }
         }
         return true;
      } else {
         return false;
      }
   }

   private void pickItem(ItemMap itemMap) {
      Service service = Service.gI();
      if (service != null) {
         service.pickItem(itemMap.itemMapID);
         this.incrementPickCount(itemMap.itemMapID);
      }
   }

   private int getPickCount(int itemMapId) {
      for (int i = 0; i < COUNT_CAP; i++) {
         if (this.pickIds[i] == itemMapId) {
            return this.pickCounts[i] & 255;
         }
      }
      return 0;
   }

   private void incrementPickCount(int itemMapId) {
      for (int i = 0; i < COUNT_CAP; i++) {
         if (this.pickIds[i] == itemMapId) {
            if (this.pickCounts[i] < 127) {
               this.pickCounts[i]++;
            }
            return;
         }
      }

      this.pickIds[this.pickHead] = itemMapId;
      this.pickCounts[this.pickHead] = 1;
      this.pickHead++;
      if (this.pickHead >= COUNT_CAP) {
         this.pickHead = 0;
      }
   }

   private boolean shouldPickItem(ItemMap itemMap) {
      if (this.isInBlackList(itemMap.template.id)) {
         return false;
      } else if (this.isPickAll) {
         return true;
      } else if (this.isPickByList) {
         for (int i = 0; i < this.whiteList.size(); i++) {
            Integer val = (Integer) this.whiteList.get(i);
            if (val.intValue() == itemMap.template.id) {
               return true;
            }
         }
         return false;
      } else {
         return false;
      }
   }

   public boolean isPicking() {
      return this.isPicking;
   }
}