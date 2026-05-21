package mod.Auto.Modules;

import main.GameCanvas;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.StringUtils;
import nro.*;

public class AutoSkill extends AutoModule implements IActionListener, IChatable {
   private static AutoSkill instance;
   private final AutoTimerService timerService = new AutoTimerService();
   public boolean isUsePotara;
   public boolean isAutoSendAttack;
   public boolean[] isAutoUseSkills = new boolean[10];
   private long[] timeAutoSkills = new long[10];
   private long[] lastSkillUseTimes = new long[10];
   private boolean autoChangeFocus = false;
   private int indexSkillAuto;
   private boolean isBongtai = false;
   private boolean[] isFrozenSkills = new boolean[10];
   private long lastAutoFocusTime = 0L;
   private long lastPotaraUseTime = 0L;
   private long lastSkillUseBuffer = 0L;
   private long[] lastSendAttackTimes = new long[10];
   private static final long AUTO_FOCUS_INTERVAL = 5000L;
   private static final long POTARA_USE_NORMAL = 2600L;
   private static final long POTARA_USE_MERGED = 11000L;
   private static final long SKILL_USE_BUFFER = 150L;

   private AutoSkill() {
      super();
   }

   public static AutoSkill getInstance() {
      if (instance == null) {
         instance = new AutoSkill();
      }
      return instance;
   }

   public static AutoSkill gI() {
      return getInstance();
   }

   protected void onInit() {
      this.loadConfig();

      this.timerService.addTask(new AutoTimerService.Task(100) {
         protected void execute() {
            autoFocus();
            applyFrozenSkills();
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(1000) {
         protected void execute() {
            autoPotara();
            usePotara();
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(0) {
         protected void execute() {
            if (isAutoSendAttack) {
               autoSendAttack();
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
      if (!Char.myCharz().meDead) {
         for (int i = 0; i < GameScr.keySkill.length; i++) {
            if (isAutoUseSkills[i]) {
               autoUseSkill(i);
            }
         }
      }
   }

   protected void onAutoStart() {}

   protected void onAutoStop() {}

   private void loadConfig() {
      this.isUsePotara = AutoConfig.loadBool("skill.usePotara", false);
      this.autoChangeFocus = AutoConfig.loadBool("skill.autoChangeFocus", false);
      this.isBongtai = AutoConfig.loadBool("skill.bongtai", false);
      for (int i = 0; i < 10; i++) {
         this.isAutoUseSkills[i] = AutoConfig.loadBool("skill.useSkill" + i, false);
         this.timeAutoSkills[i] = AutoConfig.loadInt("skill.timeSkill" + i, 500);
         this.isFrozenSkills[i] = AutoConfig.loadBool("skill.frozen" + i, false);
      }
   }

   private void saveConfig() {
      AutoConfig.saveBool("skill.usePotara", this.isUsePotara);
      AutoConfig.saveBool("skill.autoChangeFocus", this.autoChangeFocus);
      AutoConfig.saveBool("skill.bongtai", this.isBongtai);
      for (int i = 0; i < 10; i++) {
         AutoConfig.saveBool("skill.useSkill" + i, this.isAutoUseSkills[i]);
         AutoConfig.saveInt("skill.timeSkill" + i, (int) this.timeAutoSkills[i]);
         AutoConfig.saveBool("skill.frozen" + i, this.isFrozenSkills[i]);
      }
   }

   private void applyFrozenSkills() {
      for (int i = 0; i < GameScr.keySkill.length; i++) {
         if (this.isFrozenSkills[i] && GameScr.keySkill[i] != null) {
            GameScr.keySkill[i].coolDown = 0;
            GameScr.keySkill[i].manaUse = 0;
         }
      }
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   private void usePotara() {
      if (this.isUsePotara && !Char.myCharz().isNhapThe) {
         for (int i = 0; i < Char.myCharz().arrItemBag.length; i++) {
            Item item = Char.myCharz().arrItemBag[i];
            if (item != null && (item.template.id == 454 || item.template.id == 921 || item.template.id == 1884)) {
               Service.gI().useItem((byte) 0, (byte) 1, (byte) item.indexUI, (short) -1);
               break;
            }
         }
      }
   }

   private void autoFocus() {
      if (this.autoChangeFocus) {
         long now = mSystem.currentTimeMillis();
         if (now - this.lastAutoFocusTime >= AUTO_FOCUS_INTERVAL) {
            this.lastAutoFocusTime = now;
            Char.myCharz().findNextFocusByKey();
         }
      }
   }

   public int existPotara() {
      short result = -1;
      Item[] arrItemBag = Char.myCharz().arrItemBag;

      for (int i = 0; i < arrItemBag.length; i++) {
         Item item = arrItemBag[i];
         if (item != null) {
            short id = item.template.id;
            if (id == 1884) {
               return 1884;
            }
            if ((id == 454 || id == 921) && id > result) {
               result = id;
            }
         }
      }
      return result;
   }

   private void autoPotara() {
      if (this.isBongtai) {
         if (!Char.myCharz().meDead && this.existPotara() != -1) {
            long now = mSystem.currentTimeMillis();
            long waitTime = Char.myCharz().isNhapThe ? POTARA_USE_MERGED : POTARA_USE_NORMAL;
            if (now - this.lastPotaraUseTime >= waitTime) {
               this.lastPotaraUseTime = now;
               int indexUI = this.findItemBag(this.existPotara()).indexUI;
               Service.gI().useItem((byte) 0, (byte) 1, (byte) indexUI, (short) -1);
               Char.myCharz().isNhapThe = !Char.myCharz().isNhapThe;
            }
         } else {
            this.isBongtai = false;
         }
      }
   }

   public Item findItemBag(int id) {
      for (int i = 0; i < Char.myCharz().arrItemBag.length; i++) {
         if (Char.myCharz().arrItemBag[i] != null && Char.myCharz().arrItemBag[i].template.id == id) {
            return Char.myCharz().arrItemBag[i];
         }
      }
      return null;
   }

   public void onChatFromMe(String text, String to) {
      String input = ChatTextField.gI().tfChat.getText();
      if (input != null && !StringUtils.isEmpty(input) && text != null && !StringUtils.isEmpty(text)) {
         if (ChatTextField.gI().strChat.equals("Nhập delay (100-10000ms)")) {
            this.handleDelayInput(input);
         }
      } else {
         ChatTextField.gI().isShow = false;
      }
   }

   private void handleDelayInput(String input) {
      try {
         long num = Long.parseLong(input);
         if (num < 100L) {
            num = 100L;
         }
         if (num > 10000L) {
            num = 10000L;
         }
         this.timeAutoSkills[this.indexSkillAuto] = num;
         this.isAutoUseSkills[this.indexSkillAuto] = true;
         this.showInfo("Auto " + this.getSkillName(this.indexSkillAuto) + ": " + num + "ms");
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

   public void perform(int idAction, Object p) {
      switch (idAction) {
         case 1:
            this.isAutoSendAttack = !this.isAutoSendAttack;
            this.showInfo("Tự đánh: " + (this.isAutoSendAttack ? "Bật" : "Tắt"));
            this.showMenu();
            break;
         case 2:
            this.showMenuAllSkills();
            break;
         case 3:
            this.showMenuAutoSkill(((Integer) p).intValue());
            break;
         case 4:
            int skillIdx = ((Integer) p).intValue();
            this.isAutoUseSkills[skillIdx] = !this.isAutoUseSkills[skillIdx];
            if (this.isAutoUseSkills[skillIdx] && this.timeAutoSkills[skillIdx] <= 0L) {
               this.timeAutoSkills[skillIdx] = 500L;
            }
            this.showInfo("Auto " + this.getSkillName(skillIdx) + ": " + (this.isAutoUseSkills[skillIdx] ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenuAutoSkill(skillIdx);
            break;
         case 5:
            this.openChatInput("Nhập delay (100-10000ms)", "Delay");
            this.indexSkillAuto = ((Integer) p).intValue();
            break;
         case 6:
            int idx = ((Integer) p).intValue();
            this.isFrozenSkills[idx] = !this.isFrozenSkills[idx];
            if (this.isFrozenSkills[idx] && GameScr.keySkill[idx] != null) {
               GameScr.keySkill[idx].coolDown = 0;
               GameScr.keySkill[idx].manaUse = 0;
               this.showInfo("Đóng băng " + this.getSkillName(idx) + ": Bật");
            } else {
               this.showInfo("Đóng băng " + this.getSkillName(idx) + ": Tắt");
            }
            this.saveConfig();
            this.showMenuAutoSkill(idx);
            break;
         case 7:
            this.autoChangeFocus = !this.autoChangeFocus;
            this.showInfo("Tự đổi mục tiêu: " + (this.autoChangeFocus ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 8:
            this.isBongtai = !this.isBongtai;
            this.showInfo("Dùng bông tai: " + (this.isBongtai ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;
         case 9:
            if (!this.isBongtai) {
               this.isUsePotara = !this.isUsePotara;
               this.showInfo("Tự hợp thể: " + (this.isUsePotara ? "Bật" : "Tắt"));
               this.saveConfig();
            } else {
               this.showInfo("Hãy tắt dùng bông tai");
            }
            this.showMenu();
            break;
         case 99:
            this.showMenuAllSkills();
            break;
         case 200:
            MainMod.gI().ShowMain();
            break;
         case 999:
            this.showMenu();
            break;
      }
   }

   public void showMenu() {
      SettingPanel.getInstance().create()
              .title("Auto Skill")
              .addAction("Tự đánh", this.isAutoSendAttack ? "Bật" : "Tắt", 1, null)
              .addAction(GameScr.keySkill.length + " kỹ năng", "", 2, null)
              .addAction("Tự đổi mục tiêu", this.autoChangeFocus ? "Bật" : "Tắt", 7, null)
              .addAction("Dùng Potara", this.isBongtai ? "Bật" : "Tắt", 8, null)
              .addAction("Tự hợp thể", this.isUsePotara ? "Bật" : "Tắt", 9, null)
              .addAction("Quay lại", "", 200, null)
              .listener(this)
              .show();
   }

   private void showMenuAllSkills() {
      SettingPanel panel = SettingPanel.getInstance().create()
              .title("Chọn kỹ năng");

      for (int i = 0; i < GameScr.keySkill.length; i++) {
         String skillName = this.getSkillName(i);
         panel.addAction(skillName + " [" + (i + 1) + "]", "", 3, new Integer(i));
      }

      panel.addAction("Quay lại", "", 999, null)
              .listener(this)
              .show();
   }

   private void showMenuAutoSkill(int skillIndex) {
      String autoStatus = this.isAutoUseSkills[skillIndex] ? ("Bật [" + this.timeAutoSkills[skillIndex] + "ms]") : "Tắt";
      String frozenStatus = this.isFrozenSkills[skillIndex] ? "Bật" : "Tắt";

      SettingPanel.getInstance().create()
              .title(this.getSkillName(skillIndex))
              .addAction("Sử dụng", autoStatus, 4, new Integer(skillIndex))
              .addAction("Nhập delay", "", 5, new Integer(skillIndex))
              .addAction("Đóng băng skill", frozenStatus, 6, new Integer(skillIndex))
              .addAction("Quay lại", "", 99, null)
              .listener(this)
              .show();
   }

   private String getSkillName(int index) {
      if (index >= 0 && index < GameScr.keySkill.length) {
         return GameScr.keySkill[index] != null ? GameScr.keySkill[index].template.name : "Trống";
      } else {
         return "Trống";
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
      this.showMenuAutoSkill(this.indexSkillAuto);
      GameCanvas.panel.show();
   }

   public void autoSendAttack() {
      Char me = Char.myCharz();
      if (me != null && !me.meDead && me.cHP > 0 && me.statusMe != 14 && me.statusMe != 5) {
         Skill skill = me.myskill;
         if (skill != null && skill.template != null && skill.template.type != 3 && skill.template.id != 10 && skill.template.id != 11 && (!skill.paintCanNotUseSkill || GameCanvas.panel.isShow)) {
            int skillIndex = this.getMySkillIndex();
            long coolDown = this.getCoolDown(skill);
            long now = mSystem.currentTimeMillis();
            if (now - this.lastSendAttackTimes[skillIndex] >= coolDown) {
               if (GameScr.isMeCanAttackMob(me.mobFocus)) {
                  this.lastSendAttackTimes[skillIndex] = now;
                  this.sendAttackToMobFocus();
                  skill.lastTimeUseThisSkill = now;
               } else if (me.charFocus != null && this.isMeCanAttackChar(me.charFocus) && (double) Math.abs(me.charFocus.cx - me.cx) < (double) me.myskill.dx * 1.7) {
                  this.lastSendAttackTimes[skillIndex] = now;
                  this.sendAttackToCharFocus();
                  skill.lastTimeUseThisSkill = now;
               }
            }
         }
      }
   }

   private void autoUseSkill(int skillIndex) {
      if (TileMap.mapID == 21 || TileMap.mapID == 22 || TileMap.mapID == 23) {
         return;
      }
      if (skillIndex >= GameScr.keySkill.length) {
         skillIndex = GameScr.keySkill.length - 1;
      }
      if (skillIndex < 0) {
         skillIndex = 0;
      }
      if (GameScr.keySkill[skillIndex] == null || GameScr.keySkill[skillIndex].paintCanNotUseSkill) {
         return;
      }
      if (GameScr.keySkill[skillIndex].coolDown == 0 && this.timeAutoSkills[skillIndex] <= 0) {
         this.timeAutoSkills[skillIndex] = 500L;
      } else if (this.isMeHasEnoughMP(GameScr.keySkill[skillIndex]) && !GameScr.gI().isCharging()) {
         long now = mSystem.currentTimeMillis();
         if (now - this.lastSkillUseBuffer < SKILL_USE_BUFFER) {
            return;
         }
         if (this.timeAutoSkills[skillIndex] == -1L && GameCanvas.gameTick % 20 == 0) {
            GameScr.gI().doSelectSkill(GameScr.keySkill[skillIndex], true);
            this.lastSkillUseTimes[skillIndex] = 0L;
         } else if (now - this.lastSkillUseTimes[skillIndex] >= this.timeAutoSkills[skillIndex]) {
            this.lastSkillUseTimes[skillIndex] = now;
            this.lastSkillUseBuffer = now;
            GameScr.gI().doSelectSkill(GameScr.keySkill[skillIndex], true);
         }
      }
   }

   public boolean isMeCanAttackChar(Char ch) {
      if (TileMap.mapID == 113) {
         if (ch != null && Char.myCharz().myskill != null) {
            return ch.cTypePk == 5 || ch.cTypePk == 3;
         }
         return false;
      }
      if (ch != null && Char.myCharz().myskill != null) {
         if (ch.statusMe == 14 || ch.statusMe == 5 || Char.myCharz().myskill.template.type == 2 || ((Char.myCharz().cFlag != 8 || ch.cFlag == 0) && (Char.myCharz().cFlag == 0 || ch.cFlag != 8) && (Char.myCharz().cFlag == ch.cFlag || Char.myCharz().cFlag == 0 || ch.cFlag == 0) && (ch.cTypePk != 3 || Char.myCharz().cTypePk != 3) && Char.myCharz().cTypePk != 5 && ch.cTypePk != 5 && (Char.myCharz().cTypePk != 1 || ch.cTypePk != 1) && (Char.myCharz().cTypePk != 4 || ch.cTypePk != 4))) {
            if (Char.myCharz().myskill.template.type == 2) {
               return ch.cTypePk != 5;
            }
            return false;
         }
         return true;
      }
      return false;
   }

   private boolean isMeHasEnoughMP(Skill skillToUse) {
      if (skillToUse.template.manaUseType == 2) {
         return true;
      }
      if (skillToUse.template.manaUseType != 1) {
         return Char.myCharz().cMP >= skillToUse.manaUse;
      }
      return Char.myCharz().cMP >= skillToUse.manaUse * Char.myCharz().cMPFull / 100;
   }

   private void sendAttackToCharFocus() {
      try {
         MyVector targets = new MyVector("");
         targets.addElement(Char.myCharz().charFocus);
         Service.gI().sendPlayerAttack(new MyVector(""), targets, 2);
      } catch (Exception var2) {}
   }

   private void sendAttackToMobFocus() {
      try {
         MyVector targets = new MyVector("");
         targets.addElement(Char.myCharz().mobFocus);
         Service.gI().sendPlayerAttack(targets, new MyVector(""), 1);
      } catch (Exception var2) {}
   }

   private long getCoolDown(Skill skill) {
      byte id = skill.template.id;
      return id != 20 && id != 22 && id != 7 && id != 18 && id != 23 ? (long) skill.coolDown + 100L : (long) skill.coolDown + 500L;
   }

   private int getMySkillIndex() {
      for (int i = 0; i < GameScr.keySkill.length; i++) {
         if (GameScr.keySkill[i] == Char.myCharz().myskill) {
            return i;
         }
      }
      return 0;
   }
}