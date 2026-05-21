   package mod.Auto.Modules;

   import main.GameCanvas;
   import main.GameMidlet;
   import mod.Auto.Base.AutoModule;
   import mod.Auto.Utils.AutoConfig;
   import mod.Auto.Utils.AutoTimerService;
   import mod.UI.Panels.SettingPanel;
   import mod.UtilsGame.PathUtils;
   import mod.UtilsGame.StringUtils;
   import nro.*;

   import javax.microedition.lcdui.Command;
   import javax.microedition.lcdui.CommandListener;
   import javax.microedition.lcdui.Display;
   import javax.microedition.lcdui.Displayable;
   import javax.microedition.lcdui.Form;
   import javax.microedition.lcdui.TextField;

   public class AutoBoss extends AutoModule implements IActionListener, CommandListener {
      private static AutoBoss instance;
      private AutoTimerService timerService = new AutoTimerService();
      public Form bossFilterForm;
      public Command saveBossFilter;
      public Command cancelBossFilter;
      public TextField bossNameField;
      private boolean isSearchingBoss = false;
      private int searchState = 0;
      private int targetZone = -1;
      private long stateTimer = 0L;
      public int lastMapId = -1;
      public boolean isOpeningZonePanel = false;
      public int maxZoneCount = 0;
      public boolean isAutoFocusBoss = false;
      public boolean isAutoTeleToBoss = false;
      public boolean isAutoAttackBoss = false;
      private String bossNameFilter = "";
      private String[] bossNameList = new String[0];

      private AutoBoss() {
         super();
      }

      public static AutoBoss getInstance() {
         if (instance == null) {
            instance = new AutoBoss();
         }
         return instance;
      }

      public static AutoBoss gI() {
         return getInstance();
      }

      protected void onInit() {
         this.loadConfig();

         this.timerService.addTask(new AutoTimerService.Task(200L) {
            protected void execute() {
               if (isSearchingBoss) {
                  searchBoss();
               }
            }
         });

         this.timerService.addTask(new AutoTimerService.Task(500L) {
            protected void execute() {
               if (isAutoFocusBoss) {
                  focusBoss();
               }
            }
         });

         this.timerService.addTask(new AutoTimerService.Task(200L) {
            protected void execute() {
               if (isAutoTeleToBoss) {
                  teleToBoss();
               }
            }
         });

         this.timerService.addTask(new AutoTimerService.Task(100L) {
            protected void execute() {
               if (isAutoAttackBoss) {
                  attackBoss();
               }
            }
         });

         this.startAuto();
      }

      protected void onDispose() {
         this.stopSearchBoss();
         this.saveConfig();
         this.timerService.clear();
      }

      protected void performAuto() {
         this.timerService.update();
      }

      protected void onAutoStart() {}

      protected void onAutoStop() {}

      private void parseBossNames() {
         if (!StringUtils.isEmpty(this.bossNameFilter)) {
            this.bossNameList = StringUtils.split(this.bossNameFilter, ';');

            for (int i = 0; i < this.bossNameList.length; i++) {
               this.bossNameList[i] = this.bossNameList[i].trim();
            }
         } else {
            this.bossNameList = new String[0];
         }
      }

      public void showMenu() {
         String filterLabel = this.bossNameList.length > 0 ? "[" + this.bossNameList.length + " boss]" : "[Tất cả]";

         SettingPanel.getInstance().create()
                 .title("Auto Boss")
                 .addAction("Dò boss", this.isSearchingBoss ? "Bật" : "Tắt", 1, null)
                 .addAction("Tên boss cần dò", filterLabel, 2, null)
                 .addAction("Auto gim boss", this.isAutoFocusBoss ? "Bật" : "Tắt", 3, null)
                 .addAction("Auto dịch theo boss", this.isAutoTeleToBoss ? "Bật" : "Tắt", 4, null)
                 .addAction("Auto tấn công boss", this.isAutoAttackBoss ? "Bật" : "Tắt", 5, null)
                 .addAction("Quay lại", "", 99, null)
                 .listener(this)
                 .show();
      }

      private void showInfo(String msg) {
         GameScr.info1.addInfo(msg, 0);
      }

      public void perform(int action, Object data) {
         switch (action) {
            case 1:
               this.isSearchingBoss = !this.isSearchingBoss;
               if (!this.isSearchingBoss) {
                  this.stopSearchBoss();
               }
               this.showInfo("Dò boss: " + (this.isSearchingBoss ? "Bật" : "Tắt"));
               this.showMenu();
               break;
            case 2:
               this.openBossFilterForm();
               break;
            case 3:
               this.isAutoFocusBoss = !this.isAutoFocusBoss;
               this.showInfo("Auto gim boss: " + (this.isAutoFocusBoss ? "Bật" : "Tắt"));
               this.showMenu();
               break;
            case 4:
               this.isAutoTeleToBoss = !this.isAutoTeleToBoss;
               this.showInfo("Auto dịch theo boss: " + (this.isAutoTeleToBoss ? "Bật" : "Tắt"));
               this.showMenu();
               break;
            case 5:
               this.isAutoAttackBoss = !this.isAutoAttackBoss;
               if (this.isAutoAttackBoss) {
                  Char.myCharz().mobFocus = null;
                  Char.myCharz().itemFocus = null;
                  Char.myCharz().npcFocus = null;
                  this.isAutoTeleToBoss = true;
                  this.isAutoFocusBoss = true;
               } else {
                  this.isAutoTeleToBoss = false;
               }
               this.showInfo("Auto tấn công boss: " + (this.isAutoAttackBoss ? "Bật" : "Tắt"));
               this.showMenu();
               break;
            case 99:
               MainMod.gI().ShowMain();
               break;
         }
      }

      public void setupBossFilterForm() {
         this.bossFilterForm = new Form("Tùy chỉnh tên Boss");
         this.bossNameField = new TextField("Tên boss (Cách nhau ;)", this.bossNameFilter, 500000, TextField.ANY);
         this.bossFilterForm.append(this.bossNameField);
         this.saveBossFilter = new Command("Lưu", Command.OK, 1);
         this.cancelBossFilter = new Command("Huỷ", Command.CANCEL, 1);
         this.bossFilterForm.addCommand(this.saveBossFilter);
         this.bossFilterForm.addCommand(this.cancelBossFilter);
         this.bossFilterForm.setCommandListener(this);
      }

      private void openBossFilterForm() {
         this.setupBossFilterForm();
         Display.getDisplay(GameMidlet.instance).setCurrent(this.bossFilterForm);
      }

      public void commandAction(Command command, Displayable displayable) {
         if (command == this.saveBossFilter) {
            try {
               String input = this.bossNameField.getString().trim();
               this.bossNameFilter = input;
               this.parseBossNames();
               this.saveConfig();

               Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);

               if (this.bossNameList.length > 0) {
                  this.showInfo("Đã lưu: " + this.bossNameList.length + " tên boss");
               } else {
                  this.showInfo("Đã xóa danh sách - Dò tất cả boss");
               }

               this.showMenu();
            } catch (Exception e) {
               Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
               GameCanvas.startOKDlg("Lỗi khi lưu cài đặt: " + e.getMessage());
            }
         }

         if (command == this.cancelBossFilter) {
            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            this.showMenu();
         }
      }

      public static boolean isBoss(Char ch) {
         if (ch != null && ch.cName != null && !StringUtils.isEmpty(ch.cName) && !ch.isPet && !ch.isMiniPet && ch.cHP > 0) {
            if (!ch.cName.equals("Trọng tài") && !ch.cName.startsWith("Broly") && !ch.cName.startsWith("#") && !ch.cName.startsWith("$")) {
               char firstChar = ch.cName.charAt(0);
               return Character.isUpperCase(firstChar);
            }
         }
         return false;
      }

      private boolean matchBossFilter(Char ch) {
         if (!isBoss(ch)) {
            return false;
         }

         if (this.bossNameList.length == 0) {
            return true;
         }

         for (int i = 0; i < this.bossNameList.length; i++) {
            if (!StringUtils.isEmpty(this.bossNameList[i]) && ch.cName.indexOf(this.bossNameList[i]) >= 0) {
               return true;
            }
         }

         return false;
      }

      private void searchBoss() {
         try {
            Char me = Char.myCharz();
            if (me == null) {
               return;
            }
            if (TileMap.mapID != this.lastMapId) {
               this.lastMapId = TileMap.mapID;
               this.searchState = 0;
            }
            switch (this.searchState) {
               case 0:
                  if (TileMap.mapID != 23 && TileMap.mapID != 21 && TileMap.mapID != 22 && TileMap.mapID != 47 && TileMap.mapID != 48 && TileMap.mapID != 50 && TileMap.mapID != 116) {
                     if (this.hasBossInMap()) {
                        this.showInfo("Đã tìm thấy boss!");
                        this.isSearchingBoss = false;
                     } else {
                        PathUtils.useTDLT();
                        this.targetZone = TileMap.zoneID + 1;
                        this.isOpeningZonePanel = true;
                        Service.gI().openUIZone();
                        this.searchState = -1;
                     }
                  } else {
                     this.isSearchingBoss = false;
                     this.showInfo("Map không thể dò boss!");
                  }
                  break;
               case -1:
                  if (!this.isOpeningZonePanel) {
                     this.maxZoneCount = GameScr.gI().zones != null ? GameScr.gI().zones.length - 1 : 0;
                     this.searchState = 1;
                  }
                  break;
               case 1:
                  if (this.targetZone <= this.maxZoneCount && !Char.myCharz().meDead) {
                     Service.gI().requestChangeZone(this.targetZone);
                     this.stateTimer = mSystem.currentTimeMillis() + 1500L;
                     this.searchState = 2;
                  } else {
                     this.isSearchingBoss = false;
                  }
                  break;
               case 2:
                  if (mSystem.currentTimeMillis() >= this.stateTimer) {
                     if (TileMap.zoneID != this.targetZone) {
                        Service.gI().requestChangeZone(this.targetZone);
                        this.stateTimer = mSystem.currentTimeMillis() + 1500L;
                     } else {
                        this.searchState = 3;
                     }
                  }
                  break;
               case 3:
                  if (this.hasBossInMap()) {
                     this.showInfo("Đã tìm thấy boss!");
                     this.isSearchingBoss = false;
                  } else {
                     long waitTime = 200L;
                     this.stateTimer = mSystem.currentTimeMillis() + waitTime;
                     this.searchState = 4;
                  }
                  break;
               case 4:
                  if (mSystem.currentTimeMillis() >= this.stateTimer) {
                     this.targetZone++;
                     this.searchState = 1;
                  }
                  break;
            }
         } catch (Exception e) {
            this.showInfo("Có lỗi xảy ra!");
            this.isSearchingBoss = false;
         }
      }

      private void focusBoss() {
         Char me = Char.myCharz();
         if (me == null || GameScr.vCharInMap == null) {
            return;
         }

         Char targetBoss = null;
         long lowestHP = Long.MAX_VALUE;

         for (int i = 0; i < GameScr.vCharInMap.size(); i++) {
            Char ch = (Char) GameScr.vCharInMap.elementAt(i);
            if (this.matchBossFilter(ch) && (long) ch.cHP < lowestHP) {
               lowestHP = (long) ch.cHP;
               targetBoss = ch;
            }
         }

         if (targetBoss != null) {
            me.npcFocus = null;
            me.charFocus = targetBoss;
            me.mobFocus = null;
         }
      }

      private void teleToBoss() {
         Char targetBoss = null;
         long lowestHP = Long.MAX_VALUE;

         for (int i = 0; i < GameScr.vCharInMap.size(); i++) {
            Char ch = (Char) GameScr.vCharInMap.elementAt(i);
            if (this.matchBossFilter(ch) && ch.cx > 10 && ch.cx < TileMap.GetMapEndX() - 10 && ch.cy < TileMap.GetMapEndY() - 10 && (long) ch.cHP < lowestHP) {
               lowestHP = (long) ch.cHP;
               targetBoss = ch;
            }
         }

         if (targetBoss != null && !Char.myCharz().meDead) {
            Char.myCharz().charFocus = targetBoss;
            int dx = targetBoss.cx - Char.myCharz().cx;
            int dy = targetBoss.cy - Char.myCharz().cy;
            double distance = Math.sqrt((double) (dx * dx + dy * dy));
            if (distance > 30.0) {
               PathUtils.teleportTo(targetBoss.cx, targetBoss.cy);
            }
         }
      }

      private void attackBoss() {
         Char me = Char.myCharz();
         if (me == null) {
            return;
         }

         Char targetBoss = null;
         long lowestHP = Long.MAX_VALUE;

         for (int i = 0; i < GameScr.vCharInMap.size(); i++) {
            Char ch = (Char) GameScr.vCharInMap.elementAt(i);
            if (this.matchBossFilter(ch) && (long) ch.cHP < lowestHP) {
               lowestHP = (long) ch.cHP;
               targetBoss = ch;
            }
         }

         if (targetBoss != null && !Char.myCharz().meDead) {
            Char.myCharz().charFocus = targetBoss;
            int dx = targetBoss.cx - Char.myCharz().cx;
            int dy = targetBoss.cy - Char.myCharz().cy;
            double distance = Math.sqrt((double) (dx * dx + dy * dy));

            if (distance <= 100.0) {
               try {
                  if (!Char.myCharz().isWaitMonkey) {
                     MyVector targets = new MyVector("");
                     targets.addElement(Char.myCharz().charFocus);
                     Service.gI().sendPlayerAttack(new MyVector(""), targets, 2);
                     Char.myCharz().cMP -= Char.myCharz().myskill.manaUse;
                  }
               } catch (Exception e) {}
            }
         }
      }

      public void stopSearchBoss() {
         this.isSearchingBoss = false;
         this.searchState = 0;
      }

      public boolean hasBossInMap() {
         if (GameScr.vCharInMap == null) {
            return false;
         }

         for (int i = 0; i < GameScr.vCharInMap.size(); i++) {
            Char ch = (Char) GameScr.vCharInMap.elementAt(i);
            if (this.matchBossFilter(ch) && ch.cx < TileMap.GetMapEndX() - 10 && ch.cy < TileMap.GetMapEndY() - 10) {
               return true;
            }
         }

         return false;
      }

      private void loadConfig() {
         this.bossNameFilter = AutoConfig.loadString("autoboss.bossnames", "");
         this.parseBossNames();
      }

      private void saveConfig() {
         AutoConfig.saveString("autoboss.bossnames", this.bossNameFilter);
      }
   }