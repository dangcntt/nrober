package mod.Auto.Modules;

import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.StringUtils;
import mod.Xmap.XmapController;
import nro.*;

public class AutoPets extends AutoModule implements IActionListener, IChatable {
   private static AutoPets instance;
   private final AutoTimerService timerService = new AutoTimerService();
   public boolean autoPet = false;
   private boolean autoKok = false;
   private boolean isPetAsking = false;
   private boolean healingPower = false;
   private boolean autoFlag = false;
   private boolean neBoss = false;
   private boolean autoReviveGems = false;
   public boolean isOpeningZonePanel = false;
   private long lastCoDen = 0;
   private long lastHealTime = 0;
   private int changeZoneState = 0;
   private long changeZoneTimer = 0;
   private int targetZone = -1;
   private boolean isChangingZone = false;
   private int hpPet = 0;
   private int mpPet = 0;
   private long smPet = 0;
   private String textPet = "sao sư phụ không đánh đi?";

   public static AutoPets getInstance() {
      if (instance == null) {
         instance = new AutoPets();
      }
      return instance;
   }

   public static AutoPets gI() {
      return getInstance();
   }

   private AutoPets() {
      super();
   }

   protected void onInit() {

      this.loadConfig();

      this.timerService.addTask(new AutoTimerService.Task(1000) {
         protected void execute() {
            if (hpPet <= 0 || mpPet <= 0) return;
            if (GameScr.hpPotion <= 0) return;

            Char pet = Char.myPetz();
            if (pet == null || pet.cHP <= 0) return;

            int hpPercent = pet.cHP * 100 / pet.cHPFull;
            int mpPercent = pet.cMP * 100 / pet.cMPFull;

            if (hpPercent <= hpPet || mpPercent <= mpPet) {
               GameScr.gI().doUseHP();
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(500) {
         protected void execute() {
            if (smPet > 0 && Char.myPetz() != null && Char.myPetz().cPower >= smPet) {
               GameMidlet.instance.exit();
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(20) {
         protected void execute() {
            if (autoKok) {
               AutoKok();
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(100) {
         protected void execute() {
            if (isPetAsking) {
               PetAttack();
               isPetAsking = false;
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(1000) {
         protected void execute() {
            if (checkBoss() && neBoss && !isChangingZone) {
               startChangeZone();
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(150) {
         protected void execute() {
            if (!healingPower) return;

            Char me = Char.myCharz();
            if (me == null || me.meDead) return;

            try {
               Skill heal = (Skill) me.vSkillFight.elementAt(2);
               long now = mSystem.currentTimeMillis();

               if (now - lastHealTime >= heal.coolDown) {
                  Service.gI().selectSkill(7);
                  SelectMe(me);
                  lastHealTime = now;

                  if (me.myskill != null) {
                     Service.gI().selectSkill(me.myskill.template.id);
                  }
               }
            } catch (Exception e) {
               showInfo("Không tìm thấy kỹ năng trị thương!");
               healingPower = false;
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
      this.revive();
      this.AutoFlag();
      this.AutoChangeWhenBoss();
      this.timerService.update();
   }

   protected void onAutoStart() {}

   protected void onAutoStop() {
      this.stopAll();
   }

   private void AutoFlag() {
      if (!this.autoFlag) return;

      long now = mSystem.currentTimeMillis();
      if (now - this.lastCoDen < 1000) return;
      this.lastCoDen = now;
      Char c = Char.myCharz();
      if (c == null) return;
      boolean hasCoDen = checkCoDen();
      if (!hasCoDen && Char.myCharz().cFlag == 0) {
         Service.gI().getFlag((byte) 1, (byte) 8);
      } else if (hasCoDen && Char.myCharz().cFlag == 8) {
         Service.gI().getFlag((byte) 1, (byte) 0);
      }
   }

   private boolean checkCoDen() {
      if (GameScr.vCharInMap == null) return false;
      for (int i = 0; i < GameScr.vCharInMap.size(); i++) {
         Char c = (Char) GameScr.vCharInMap.elementAt(i);
         if (c.cFlag != 0 && c.charID > 0) {
            return true;
         }
      }
      return false;
   }

   public void addInfo(String text, Char flag) {
      if (text == null || flag == null) return;
      if (!text.toLowerCase().equals(this.textPet)) return;
      if (!this.autoPet) return;
      if (flag.charID != Char.myCharz().charID * -1) return;
      this.isPetAsking = true;
   }

   private void PetAttack() {
      try {
         if (Char.myCharz() == null || Char.myCharz().cHP <= 0) {
            return;
         }

         Skill firstSkill = this.findFirstAttackSkill();
         if (firstSkill == null) return;

         Service.gI().selectSkill(firstSkill.template.id);

         Mob closestMob = this.findClosestMob();
         if (closestMob != null) {
            Char.myCharz().focusManualTo(closestMob);
            Char.myCharz().myskill = firstSkill;

            MyVector targetMobs = new MyVector("");
            targetMobs.addElement(closestMob);
            Service.gI().sendPlayerAttack(targetMobs, new MyVector(""), 1);
         }
      } catch (Exception e) {}
   }

   private Skill findFirstAttackSkill() {
      for (int i = 0; i < GameScr.keySkill.length; i++) {
         Skill skill = GameScr.keySkill[i];
         if (skill != null && skill.template.type == 1) {
            return skill;
         }
      }
      return null;
   }

   private Mob findClosestMob() {
      Mob closestMob = null;
      int minDistance = 2147483647;

      Char c = Char.myCharz();
      if (c == null) return null;

      for (int i = 0; i < GameScr.vMob.size(); i++) {
         Mob mob = (Mob) GameScr.vMob.elementAt(i);
         if (this.isValidMob(mob)) {
            int dx = Char.myCharz().cx - mob.x;
            int dy = Char.myCharz().cy - mob.y;
            if (dx < 0) dx = -dx;
            if (dy < 0) dy = -dy;
            int distance = dx + dy;
            if (distance < minDistance) {
               minDistance = distance;
               closestMob = mob;
            }
         }
      }
      return closestMob;
   }

   private boolean isValidMob(Mob mob) {
      return mob != null && mob.hp > 0 && !mob.isMobMe && mob.status > 1;
   }

   private void AutoKok() {
      if (!this.autoKok || Char.myCharz() == null || XmapController.isNavigating()) return;

      if (GameCanvas.gameTick % 60 == 0) {
         --Char.myCharz().cy;
         Service.gI().charMove();
      }

      if (GameCanvas.gameTick % 60 == 30) {
         ++Char.myCharz().cy;
         Service.gI().charMove();
      }
   }

   public void SelectMe(Char player) {
      try {
         MyVector myVector = new MyVector("");
         myVector.addElement(player);
         Service.gI().sendPlayerAttack(new MyVector(""), myVector, -1);
      } catch (Exception e) {}
   }

   private void AutoChangeWhenBoss() {
      if (!this.isChangingZone) return;

      try {
         switch (this.changeZoneState) {
            case 0:
               this.isOpeningZonePanel = true;
               Service.gI().openUIZone();
               this.changeZoneTimer = mSystem.currentTimeMillis() + 1000;
               this.changeZoneState = 1;
               break;
            case 1:
               if (mSystem.currentTimeMillis() >= this.changeZoneTimer) {
                  if (!this.isOpeningZonePanel && GameScr.gI().zones != null) {
                     this.targetZone = this.getNextZone();

                     if (this.targetZone != -1) {
                        this.showInfo("Đang chuyển sang khu " + this.targetZone + "...");
                        this.changeZoneState = 2;
                     } else {
                        this.showInfo("Không tìm thấy khu phù hợp!");
                        this.stopChangeZone();
                     }
                  }
               }
               break;
            case 2:
               Service.gI().requestChangeZone(this.targetZone);
               this.changeZoneTimer = mSystem.currentTimeMillis() + 1500;
               this.changeZoneState = 3;
               break;
            case 3:
               if (mSystem.currentTimeMillis() >= this.changeZoneTimer) {
                  if (TileMap.zoneID == this.targetZone) {
                     this.showInfo("Đã chuyển sang khu " + this.targetZone + " thành công!");
                     this.stopChangeZone();
                  } else {
                     Service.gI().requestChangeZone(this.targetZone);
                     this.changeZoneTimer = mSystem.currentTimeMillis() + 1500;
                  }
               }
               break;
         }
      } catch (Exception e) {
         this.showInfo("Lỗi khi đổi khu!");
         this.stopChangeZone();
      }
   }

   private void startChangeZone() {
      if (checkBoss()) {
         this.isChangingZone = true;
         this.changeZoneState = 0;
         this.targetZone = -1;
         this.showInfo("Phát hiện boss! Chuẩn bị đổi khu...");
      }
   }

   private void stopChangeZone() {
      this.isChangingZone = false;
      this.changeZoneState = 0;
      this.targetZone = -1;
   }

   private int getNextZone() {
      try {
         if (GameScr.gI().zones == null || GameScr.gI().zones.length == 0) {
            return -1;
         }
         int currentZoneID = TileMap.zoneID;
         int[] zones = GameScr.gI().zones;

         int currentIndex = -1;
         for (int i = 0; i < zones.length; i++) {
            if (zones[i] == currentZoneID) {
               currentIndex = i;
               break;
            }
         }

         if (currentIndex == -1) {
            return zones[0];
         }

         int nextIndex = currentIndex + 1;
         if (nextIndex >= zones.length) {
            nextIndex = 0;
         }

         return zones[nextIndex];
      } catch (Exception e) {
         e.printStackTrace();
      }
      return -1;
   }

   private boolean checkBoss() {
      for (int i = 0; i < GameScr.vCharInMap.size(); i++) {
         Char obj = (Char) GameScr.vCharInMap.elementAt(i);
         if (this.isBoss(obj)) {
            return true;
         }
      }
      return false;
   }

   private boolean isBoss(Char c) {
      if (c == null || c.cName == null || c.cName.equals("")) return false;
      if (c.isPet || c.isMiniPet) return false;
      if (c.cName.equals("Trọng tài")) return false;
      if (c.cName.startsWith("#") || c.cName.startsWith("$")) return false;
      if (c.cHP <= 0) return false;
      if (c.cx >= TileMap.GetMapEndX() - 10) return false;
      if (c.cy >= TileMap.GetMapEndY() - 10) return false;
      return Character.isUpperCase(c.cName.charAt(0));
   }

   private void revive() {
      if (this.autoReviveGems) {
         Char c = Char.myCharz();
         if (c == null) return;
         if (Char.myCharz().luong + Char.myCharz().luongKhoa > 0 && Char.myCharz().meDead && Char.myCharz().cHP <= 0 && GameCanvas.gameTick % 20 == 0) {
            Service.gI().wakeUpFromDead();
            Char.myCharz().meDead = false;
            Char.myCharz().statusMe = 1;
            Char.myCharz().cHP = Char.myCharz().cHPFull;
            Char.myCharz().cMP = Char.myCharz().cMPFull;
            Char.myCharz().cp1 = 0;
            Char.myCharz().cp2 = 0;
            Char.myCharz().cp3 = 0;
            ServerEffect.addServerEffect(109, Char.myCharz(), 2);
            GameScr.gI().center = null;
            GameScr.isHaveSelectSkill = true;
         }
      }
   }

   public void showMenu() {
      String hpPetStatus = this.hpPet > 0 ? "[" + this.hpPet + "%]" : "Tắt";
      String mpPetStatus = this.mpPet > 0 ? "[" + this.mpPet + "%]" : "Tắt";
      String smPetStatus = this.smPet > 0 ? "[" + this.smPet + "]" : "Tắt";

      SettingPanel.getInstance().create()
              .title("Auto Pet")
              .addAction("Pet attack", this.autoPet ? "Bật" : "Tắt", 1, null)
              .addAction("Auto Kok", this.autoKok ? "Bật" : "Tắt", 2, null)
              .addAction("Trị thương", this.healingPower ? "Bật" : "Tắt", 3, null)
              .addAction("Auto cờ đen", this.autoFlag ? "Bật" : "Tắt", 4, null)
              .addAction("Né boss", this.neBoss ? "Bật" : "Tắt", 5, null)
              .addAction("Dùng đậu đệ còn HP", hpPetStatus, 6, null)
              .addAction("Dùng đậu đệ còn MP", mpPetStatus, 7, null)
              .addAction("Thoát khi SM đệ", smPetStatus, 8, null)
              .addAction("Tự động hồi sinh ngọc", this.autoReviveGems ? "Bật" : "Tắt", 9, null)
              .addAction("Quay lại", "", 99, null)
              .listener(this)
              .show();
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   public void perform(int id, Object p) {
      switch (id) {
         case 1:
            this.autoPet = !this.autoPet;
            this.showInfo("Pet tự đánh: " + (this.autoPet ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 2:
            this.autoKok = !this.autoKok;
            this.showInfo("Auto Kok: " + (this.autoKok ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 3:
            this.healingPower = !this.healingPower;
            this.showInfo("Trị thương: " + (this.healingPower ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 4:
            this.autoFlag = !this.autoFlag;
            this.showInfo("Auto cờ đen: " + (this.autoFlag ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 5:
            this.neBoss = !this.neBoss;
            this.showInfo("Né boss: " + (this.neBoss ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 6:
            this.openChatInput("Nhập % HP pet (0-100)", "HP Pet");
            break;
         case 7:
            this.openChatInput("Nhập % MP pet (0-100)", "MP Pet");
            break;
         case 8:
            this.openChatInput("Nhập sức mạnh tự thoát", "SM Pet");
            break;
         case 9:
            this.autoReviveGems = !this.autoReviveGems;
            this.showInfo("Tự động hồi sinh ngọc: " + (this.autoReviveGems ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 99:
            MainMod.getInstance().ShowAuto();
            break;
      }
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
      if (input == null || StringUtils.isEmpty(input)) {
         this.onCancelChat();
         return;
      }

      String prompt = ChatTextField.gI().strChat;

      if (prompt.equals("Nhập % HP pet (0-100)")) {
         this.handleHPInput(input);
      } else if (prompt.equals("Nhập % MP pet (0-100)")) {
         this.handleMPInput(input);
      } else if (prompt.equals("Nhập sức mạnh tự thoát")) {
         this.handleSMInput(input);
      }
   }

   private void handleHPInput(String input) {
      try {
         int hp = Integer.parseInt(input);
         this.hpPet = this.clampPercent(hp);
         this.showInfo("HP đệ dùng đậu: " + this.hpPet + "%");
         this.saveConfig();
      } catch (Exception e) {
         this.showInfo("Giá trị không hợp lệ!");
      }
      this.onCancelChat();
   }

   private void handleMPInput(String input) {
      try {
         int mp = Integer.parseInt(input);
         this.mpPet = this.clampPercent(mp);
         this.showInfo("MP đệ dùng đậu: " + this.mpPet + "%");
         this.saveConfig();
      } catch (Exception e) {
         this.showInfo("Giá trị không hợp lệ!");
      }
      this.onCancelChat();
   }

   private void handleSMInput(String input) {
      try {
         long sm = Long.parseLong(input);
         if (sm < 0) sm = 0;
         this.smPet = sm;
         this.showInfo("SM tự thoát: " + this.smPet);
         this.saveConfig();
      } catch (Exception e) {
         this.showInfo("Giá trị không hợp lệ!");
      }
      this.onCancelChat();
   }

   private int clampPercent(int value) {
      if (value < 0) return 0;
      if (value > 100) return 100;
      return value;
   }

   public void onCancelChat() {
      ChatTextField tf = ChatTextField.gI();
      tf.strChat = "Chat";
      tf.tfChat.name = "chat";
      tf.tfChat.setIputType(0);
      tf.tfChat.setText("");
      tf.isShow = false;
      tf.parentScreen = GameScr.gI();
      tf.center = null;
      this.showMenu();
      GameCanvas.panel.show();
   }

   private void stopAll() {
      this.autoPet = false;
      this.autoKok = false;
      this.healingPower = false;
      this.autoFlag = false;
      this.neBoss = false;
      this.autoReviveGems = false;
      this.stopChangeZone();
   }

   private void loadConfig() {
      this.autoPet = AutoConfig.loadBool("pet.autoAttack", false);
      this.autoKok = AutoConfig.loadBool("pet.kok", false);
      this.healingPower = AutoConfig.loadBool("pet.heal", false);
      this.autoFlag = AutoConfig.loadBool("pet.flag", false);
      this.neBoss = AutoConfig.loadBool("pet.neBoss", false);
      this.autoReviveGems = AutoConfig.loadBool("pet.reviveGems", false);
      this.hpPet = AutoConfig.loadInt("pet.hp", 0);
      this.mpPet = AutoConfig.loadInt("pet.mp", 0);
      this.smPet = AutoConfig.loadLong("pet.sm", 0);
      this.hpPet = this.clampPercent(this.hpPet);
      this.mpPet = this.clampPercent(this.mpPet);
      if (this.smPet < 0) this.smPet = 0;
   }

   private void saveConfig() {
      AutoConfig.saveBool("pet.autoAttack", this.autoPet);
      AutoConfig.saveBool("pet.kok", this.autoKok);
      AutoConfig.saveBool("pet.heal", this.healingPower);
      AutoConfig.saveBool("pet.flag", this.autoFlag);
      AutoConfig.saveBool("pet.neBoss", this.neBoss);
      AutoConfig.saveBool("pet.reviveGems", this.autoReviveGems);
      AutoConfig.saveInt("pet.hp", this.hpPet);
      AutoConfig.saveInt("pet.mp", this.mpPet);
      AutoConfig.saveLong("pet.sm", this.smPet);
   }
}