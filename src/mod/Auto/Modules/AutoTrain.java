package mod.Auto.Modules;

import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.TextField;

import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import mod.UI.Panels.SkillPanel;
import mod.UtilsGame.*;
import mod.Xmap.XmapController;
import nro.*;
import mod.UtilsGame.CollectionsLib.HashMap;
import mod.UtilsGame.CollectionsLib.ArrayList;

public class AutoTrain extends AutoModule implements IActionListener, CommandListener {
   private static AutoTrain instance;
   private AutoTimerService timerService = new AutoTimerService();
   public boolean isTrain = false;
   private Mob targetMob;
   public long lastGlobalSkillTime = 0L;
   public boolean isAvoidSuperMob = true;
   public boolean isTrainPets = false;
   public int moveMode = 0;
   public ArrayList listMobIds = new ArrayList();
   private long maxHPMob = 0L;
   private long minHPMob = 0L;
   public boolean isCheckLagMob = true;
   private long timeStartAttackMob = 0L;
   private int currentAttackingMobId = -1;
   private long lastMobHP = -1L;
   private HashMap ignoredLagMobs = new HashMap();
   private long lastTimeAddIgnoredMob = 0L;
   private int lastMapIdForClearLag = -1;
   private long goldStart = 0L;
   public long trainStartTime = 0L;
   public Form hpFilterForm;
   public Command saveHpFilter;
   public Command cancelHpFilter;
   public TextField maxHPField;
   public TextField minHPField;

   private AutoTrain() {
      super();
   }

   public static AutoTrain getInstance() {
      if (instance == null) {
         instance = new AutoTrain();
      }

      return instance;
   }

   public static AutoTrain gI() {
      return getInstance();
   }

   protected void onInit() {
      this.loadConfig();

      this.timerService.addTask(new AutoTimerService.Task(5000) {
         protected void execute() {
            Char c = Char.myCharz();
            if (c != null && c.cStamina <= 5) {
               useGrape();
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(5000) {
         protected void execute() {
            clearIgnoredLagMobs();
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(0) {
         protected void execute() {
            if (isTrain && !XmapController.isNavigating() && !AutoPick.gI().isPicking()) {
               findAndAttack();
            }

            MyVector vMob = GameScr.vMob;
            if (vMob == null) return;
            for (int i = vMob.size() - 1; i >= 0; i--) {
               Mob mob = (Mob) vMob.elementAt(i);
               if (mob != null) {
                  mob.isDontMove = true;
               }
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(100) {
         protected void execute() {
            if (isTrain && !XmapController.isNavigating() && !AutoPick.gI().isPicking()) {
               useSkillId(SkillPanel.gI().enabledSkills);
            }
         }
      });

      this.timerService.addTask(new AutoTimerService.Task(5000) {
         protected void execute() {
            if (isTrainPets && Char.myPetz() != null && Char.myPetz().cPower > 0 && Char.myPetz().petStatus != 2) {
               Service.gI().petStatus((byte) 2);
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
      Goback.gI().update();
      Char player = Char.myCharz();
      if (player != null) {
         if (this.isTrain && !XmapController.isNavigating()) {
            if (!AutoPick.gI().isPicking()) {
               AstarMove.gI().update();
               AstarTele.gI().update();
               if (Cpu.isLag) {
                  this.useSkillId(SkillPanel.gI().enabledSkills);
               }

               this.timerService.update();
            }
         }
      }
   }

   protected void onAutoStart() {}

   protected void onAutoStop() {}

   private void loadConfig() {
      this.isAvoidSuperMob = AutoConfig.loadBool("train.avoidSuperMob", true);
      this.moveMode = AutoConfig.loadInt("train.moveMode", 0);
      this.isTrainPets = AutoConfig.loadBool("train.trainPets", false);
      this.isCheckLagMob = AutoConfig.loadBool("train.checkLagMob", true);
      this.maxHPMob = AutoConfig.loadLong("train.maxHPMob", 0L);
      this.minHPMob = AutoConfig.loadLong("train.minHPMob", 0L);
   }

   private void saveConfig() {
      AutoConfig.saveBool("train.avoidSuperMob", this.isAvoidSuperMob);
      AutoConfig.saveInt("train.moveMode", this.moveMode);
      AutoConfig.saveBool("train.trainPets", this.isTrainPets);
      AutoConfig.saveBool("train.checkLagMob", this.isCheckLagMob);
      AutoConfig.saveLong("train.maxHPMob", this.maxHPMob);
      AutoConfig.saveLong("train.minHPMob", this.minHPMob);
   }

   private void showInfo(String message) {
      GameScr.info1.addInfo(message, 0);
   }

   private void checkAndHandleLagMob(Mob mob) {
      try {
         if (mob == null || this.isTrainPets || !this.isCheckLagMob) {
            return;
         }

         if (this.currentAttackingMobId != mob.mobId) {
            this.currentAttackingMobId = mob.mobId;
            this.timeStartAttackMob = mSystem.currentTimeMillis();
            this.lastMobHP = mob.hp;
            return;
         }

         long attackDuration = mSystem.currentTimeMillis() - this.timeStartAttackMob;
         if (attackDuration > 15000L) {
            if ((double)mob.hp >= (double)this.lastMobHP * 0.9) {
               this.ignoredLagMobs.put(new Integer(mob.mobId), new Boolean(true));
               this.lastTimeAddIgnoredMob = mSystem.currentTimeMillis();
               Char.myCharz().mobFocus = null;
               this.targetMob = null;
               this.currentAttackingMobId = -1;
               this.timeStartAttackMob = 0L;
               this.lastMobHP = -1L;
               AstarMove.gI().reset();
               AstarTele.gI().reset();
            }
         } else {
            this.lastMobHP = mob.hp;
         }
      } catch (Exception var5) {
      }

   }

   private boolean isIgnoredLagMob(Mob mob) {
      return this.ignoredLagMobs.containsKey(new Integer(mob.mobId));
   }

   private void clearIgnoredLagMobs() {
      try {
         if (this.lastMapIdForClearLag != TileMap.mapID) {
            this.ignoredLagMobs.clear();
            this.lastMapIdForClearLag = TileMap.mapID;
            this.lastTimeAddIgnoredMob = 0L;
            return;
         }

         if (this.ignoredLagMobs.size() > 0 && mSystem.currentTimeMillis() - this.lastTimeAddIgnoredMob > 30000L) {
            this.ignoredLagMobs.clear();
            this.lastTimeAddIgnoredMob = 0L;
         }
      } catch (Exception var2) {}
   }

   public long getGoldEarned() {
      try {
         Char player = Char.myCharz();
         if (player != null && this.isTrain && this.goldStart > 0L) {
            return player.gold - this.goldStart;
         }
      } catch (Exception var2) {}
      return 0L;
   }

   public long getTrainDuration() {
      return this.isTrain && this.trainStartTime > 0L ? mSystem.currentTimeMillis() - this.trainStartTime : 0L;
   }

   private Mob getClosestMob() {
      Mob result = null;
      int minDistance = Integer.MAX_VALUE;

      for(int i = 0; i < GameScr.vMob.size(); ++i) {
         Mob mob = (Mob)GameScr.vMob.elementAt(i);
         if (this.isValidMob(mob)) {
            if ((this.moveMode == 0 || this.moveMode == 2) && !PathUtils.isUsingTDLT()) {
               Astar.Point start = new Astar.Point(Char.myCharz().cx / 24, Char.myCharz().cy / 24);
               Astar.Point goal = new Astar.Point(mob.x / 24, mob.y / 24);
               ArrayList path = Astar.findPath(start, goal);
               if (path != null && path.size() < minDistance) {
                  minDistance = path.size();
                  result = mob;
               }
            } else {
               int distance = MathUtils.distance(Char.myCharz(), mob);
               if (distance < minDistance) {
                  minDistance = distance;
                  result = mob;
               }
            }
         }
      }

      return result;
   }

   private boolean isValidMob(Mob mob) {
      if (mob != null && mob.hp > 0 && !mob.isMobMe && mob.status > 1) {
         if (this.isIgnoredLagMob(mob)) {
            return false;
         } else if (this.listMobIds.size() > 0 && !this.listMobIds.contains(new Integer(mob.templateId))) {
            return false;
         } else if (this.isAvoidSuperMob && !PathUtils.isUsingTDLT() && mob.checkIsBoss()) {
            return false;
         } else if (this.maxHPMob <= 0L || (long)mob.maxHp <= this.maxHPMob && (long)mob.maxHp >= this.minHPMob) {
            return this.minHPMob <= 0L || (long)mob.hp > this.minHPMob;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void attack() {
      if (this.targetMob != null && !this.isTrainPets) {
         Char player = Char.myCharz();
         if (player != null) {
            this.checkAndHandleLagMob(this.targetMob);
            Char.myCharz().mobFocus = this.targetMob;
            if (this.moveMode == 2) {
               GameUtils.doubleClickObj(this.targetMob);
            } else {
               Skill skill = Char.myCharz().myskill;
               if (skill != null) {
                  long now = mSystem.currentTimeMillis();
                  if (now - skill.lastTimeUseThisSkill < (long)skill.coolDown + 100L) {
                     return;
                  }

                  skill.lastTimeUseThisSkill = now;
               }
               MyVector targets = new MyVector("");
               targets.addElement(this.targetMob);
               Service.gI().sendPlayerAttack(targets, new MyVector(""), -1);
            }
         }
      }
   }

   private void turnOnAutoTrain() {
      if (this.listMobIds.size() == 0) {
         this.showInfo("Tàn Sát Tất Cả Đã Bật!");
      } else {
         this.showInfo("Tàn Sát Danh Sách Đã Bật!");
      }

      this.goldStart = Char.myCharz().gold;
      this.trainStartTime = mSystem.currentTimeMillis();
      this.isTrain = true;
   }

   private void findAndAttack() {
      if (!Char.myCharz().isWaitMonkey) {
         if (!Char.myCharz().meDead) {
            Mob newTarget = this.getClosestMob();
            if (this.targetMob != newTarget) {
               this.targetMob = newTarget;
               AstarMove.gI().reset();
               AstarTele.gI().reset();
            }

            if (this.targetMob != null) {
               int distance = MathUtils.distance(Char.myCharz(), this.targetMob);
               if (distance <= 50) {
                  AstarMove.gI().reset();
                  AstarTele.gI().reset();
                  this.attack();
               } else {
                  if (PathUtils.isUsingTDLT()) {
                     PathUtils.teleportTo(this.targetMob.x, this.targetMob.y);
                  } else {
                     Astar.Point start;
                     Astar.Point goal;
                     if (this.moveMode == 0) {
                        if (!AstarTele.gI().isMoving()) {
                           start = new Astar.Point(Char.myCharz().cx / 24, Char.myCharz().cy / 24);
                           goal = new Astar.Point(this.targetMob.x / 24, this.targetMob.y / 24);
                           AstarTele.gI().startMovement(start, goal);
                        }
                     } else if (this.moveMode == 1) {
                        PathUtils.teleportTo(this.targetMob.x, this.targetMob.y);
                     } else if (this.moveMode == 2 && !AstarMove.gI().isMoving()) {
                        start = new Astar.Point(Char.myCharz().cx / 24, Char.myCharz().cy / 24);
                        goal = new Astar.Point(this.targetMob.x / 24, this.targetMob.y / 24);
                        AstarMove.gI().startMovement(start, goal);
                     }
                  }
               }
            }
         }
      }
   }

   public void setupHPFilter() {
      this.hpFilterForm = new Form("Lọc HP Quái");
      String maxHPStr = this.maxHPMob > 0L ? String.valueOf(this.maxHPMob) : "";
      this.maxHPField = new TextField("HP Tối Đa:", maxHPStr, 500000000, 2);
      String minHPStr = this.minHPMob > 0L ? String.valueOf(this.minHPMob) : "";
      this.minHPField = new TextField("HP Tối Thiểu:", minHPStr, 500000000, 2);
      this.hpFilterForm.append(this.maxHPField);
      this.hpFilterForm.append(this.minHPField);
      this.saveHpFilter = new Command("Lưu", 4, 1);
      this.cancelHpFilter = new Command("Huỷ", 3, 1);
      this.hpFilterForm.addCommand(this.saveHpFilter);
      this.hpFilterForm.addCommand(this.cancelHpFilter);
      this.hpFilterForm.setCommandListener(this);
   }

   private void openHPFilterForm() {
      this.setupHPFilter();
      Display.getDisplay(GameMidlet.instance).setCurrent(this.hpFilterForm);
   }

   public void commandAction(Command command, Displayable displayable) {
      if (command == this.saveHpFilter) {
         try {
            String maxHPStr = this.maxHPField.getString().trim();
            String minHPStr = this.minHPField.getString().trim();
            long value;
            if (StringUtils.isEmpty(maxHPStr)) {
               this.maxHPMob = 0L;
            } else {
               value = Long.parseLong(maxHPStr);
               if (value < 0L) {
                  GameScr.info1.addInfo("HP tối đa phải >= 0", 0);
                  return;
               }

               this.maxHPMob = value;
            }

            if (StringUtils.isEmpty(minHPStr)) {
               this.minHPMob = 0L;
            } else {
               value = Long.parseLong(minHPStr);
               if (value < 0L) {
                  GameScr.info1.addInfo("HP tối thiểu phải >= 0", 0);
                  return;
               }

               this.minHPMob = value;
            }

            if (this.maxHPMob > 0L && this.minHPMob > 0L && this.minHPMob > this.maxHPMob) {
               GameScr.info1.addInfo("HP tối thiểu không được lớn hơn HP tối đa", 0);
               return;
            }

            this.saveConfig();
            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            if (this.maxHPMob <= 0L && this.minHPMob <= 0L) {
               this.showInfo("Đã tắt lọc HP");
            } else {
               this.showInfo("Đã lưu: HP " + this.minHPMob + " - " + this.maxHPMob);
            }

            this.showMenu();
         } catch (NumberFormatException var7) {
            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            GameScr.info1.addInfo("Lỗi: Nhập số không hợp lệ", 0);
         } catch (Exception var8) {
            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            GameScr.info1.addInfo("Lỗi: " + var8.getMessage(), 0);
         }
      }

      if (command == this.cancelHpFilter) {
         Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
         this.showMenu();
      }
   }

   public void showMenu() {
      ArrayList uniqueMobs = new ArrayList();
      SettingPanel menu = SettingPanel.getInstance().create().title("Auto Train");
      if (this.isTrain) {
         menu.addAction("Tắt Tàn Sát", "", 5, null);
      }

      for(int i = 0; i < GameScr.vMob.size(); ++i) {
         Mob mob = (Mob)GameScr.vMob.elementAt(i);
         if (!mob.isMobMe) {
            boolean exists = false;

            for(int j = 0; j < uniqueMobs.size(); ++j) {
               Mob m = (Mob)uniqueMobs.get(j);
               if (mob.templateId == m.templateId) {
                  exists = true;
                  break;
               }
            }

            if (!exists) {
               uniqueMobs.add(mob);
               menu.addAction("Tàn Sát " + mob.getTemplate().name, "", 1, new Integer(mob.templateId));
            }
         }
      }

      menu.addAction("Tàn Sát Tất Cả", "", 2, null);
      menu.addAction("Né Siêu Quái", this.isAvoidSuperMob ? "Bật" : "Tắt", 3, null);
      String moveText = this.moveMode == 0 ? "Di Chuyển Thông Minh" : (this.moveMode == 1 ? "Dịch Chuyển Vào Quái" : "Đi Bộ Thông Minh");
      menu.addAction(moveText, "", 6, null);
      menu.addAction("Đệ Tử Tàn Sát", this.isTrainPets ? "Bật" : "Tắt", 7, null);
      menu.addAction("Cài Đặt Skill", "", 8, null);
      menu.addAction("Đổi mục tiêu khi LAG", this.isCheckLagMob ? "Bật" : "Tắt", 9, null);
      String hpFilterText = this.maxHPMob <= 0L && this.minHPMob <= 0L ? "Tắt" : this.minHPMob + " - " + this.maxHPMob;
      menu.addAction("Lọc HP Quái", hpFilterText, 10, null);
      menu.addAction("Goback", "", 11, null);
      menu.addAction("Quay lại", "", 12, null);
      menu.listener(this);
      menu.show();
   }

   public void perform(int idAction, Object p) {
      switch (idAction) {
         case 1:
            int mobTemplateId = (Integer)p;
            this.listMobIds.clear();
            this.listMobIds.add(new Integer(mobTemplateId));
            this.turnOnAutoTrain();
            this.showMenu();
            break;
         case 2:
            this.listMobIds.clear();
            for(int i = 0; i < GameScr.vMob.size(); ++i) {
               Mob mob = (Mob)GameScr.vMob.elementAt(i);
               if (!mob.isMobMe && !this.listMobIds.contains(new Integer(mob.templateId))) {
                  this.listMobIds.add(new Integer(mob.templateId));
               }
            }
            this.turnOnAutoTrain();
            this.showMenu();
            break;
         case 3:
            this.isAvoidSuperMob = !this.isAvoidSuperMob;
            this.saveConfig();
            this.showInfo("Né Siêu Quái: " + (this.isAvoidSuperMob ? "Bật" : "Tắt"));
            this.showMenu();
         case 4:
         default:
            break;
         case 5:
            this.isTrain = false;
            this.listMobIds.clear();
            this.targetMob = null;
            Char.myCharz().mobFocus = null;
            AstarMove.gI().reset();
            AstarTele.gI().reset();
            this.showInfo("Đã Tắt Tàn Sát!");
            this.showMenu();
            break;
         case 6:
            this.moveMode = (this.moveMode + 1) % 3;
            this.saveConfig();
            String modeText = this.moveMode == 0 ? "Di Chuyển Thông Minh" : (this.moveMode == 1 ? "Dịch Chuyển" : "Đi Bộ Thông Minh");
            this.showInfo(modeText + " Đã Bật!");
            this.showMenu();
            break;
         case 7:
            this.isTrainPets = !this.isTrainPets;
            if (this.isTrainPets && !AutoPets.gI().autoPet) {
               AutoPets.gI().autoPet = true;
            }
            this.saveConfig();
            this.showInfo("Đệ Tử Tàn Sát: " + (this.isTrainPets ? "Bật" : "Tắt"));
            this.showMenu();
            break;
         case 8:
            SkillPanel.gI().showMenu();
            break;
         case 9:
            this.isCheckLagMob = !this.isCheckLagMob;
            this.saveConfig();
            this.showInfo("Đổi mục tiêu khi LAG: " + (this.isCheckLagMob ? "Bật" : "Tắt"));
            this.showMenu();
            break;
         case 10:
            this.openHPFilterForm();
            break;
         case 11:
            Goback.gI().showMenu();
            break;
         case 12:
            MainMod.gI().ShowMain();
            break;
      }
   }

   public Skill findSkillById(int skillId) {
      if (GameScr.keySkill == null) {
         return null;
      } else {
         for(int i = 0; i < GameScr.keySkill.length; ++i) {
            Skill skill = GameScr.keySkill[i];
            if (skill != null && skill.template != null && skill.template.id == skillId) {
               return skill;
            }
         }

         return null;
      }
   }

   private boolean isMeHasEnoughMP(Skill skillToUse) {
      if (skillToUse.template.manaUseType == 2) {
         return true;
      } else if (skillToUse.template.manaUseType != 1) {
         return (long)Char.myCharz().cMP >= (long)skillToUse.manaUse;
      } else {
         return (long)Char.myCharz().cMP >= (long)skillToUse.manaUse * (long)Char.myCharz().cMPFull / 100L;
      }
   }

   public void useSkillId(ArrayList skillIds) {
      for(int k = 0; k < skillIds.size(); ++k) {
         int skillId = (Integer)skillIds.get(k);
         Skill skill = this.findSkillById(skillId);
         if (skill != null) {
            if (Char.myCharz().isCharge || Char.myCharz().isWaitMonkey) {
               break;
            }

            long now = mSystem.currentTimeMillis();
            if (now - this.lastGlobalSkillTime < 500L) {
               break;
            }
            if (now - skill.lastTimeUseThisSkill >= (long)skill.coolDown && this.isMeHasEnoughMP(skill) && skill.template.type != 1) {
               if (skill.template.isBuffToPlayer() && skill.template.id == 7) {
                  this.BuffHS();
                  return;
               }

               if (skill.template.isUseAlone()) {
                  GameScr.gI().doSelectSkill(skill, true);
                  GameScr.gI().doSelectSkill(skill, true);
                  switch (skill.template.id) {
                     case 8:
                        Service.gI().selectSkill((int)8);
                        Service.gI().skill_not_focus((byte)1);
                        break;
                     case 12:
                        Service.gI().selectSkill((int)12);
                        Service.gI().skill_not_focus((byte)8);
                        break;
                     case 13:
                        Service.gI().selectSkill((int)13);
                        Service.gI().skill_not_focus((byte)6);
                        break;
                     case 19:
                        Service.gI().selectSkill((int)19);
                        Service.gI().skill_not_focus((byte)9);
                  }

                  skill.lastTimeUseThisSkill = now;
                  this.lastGlobalSkillTime = now;
               }
            }

            if (Char.myCharz().cgender == 1 && GameScr.keySkill[5] != null && skill.template.id == 2) {
               break;
            }

            if (Char.myCharz().myskill != skill && skill.template.type == 1) {
               Service.gI().selectSkill((byte)skill.template.id);
               Char.myCharz().myskill = skill;
               break;
            }
         }
      }
   }

   public void useGrape() {
      Char player = Char.myCharz();
      if (player != null && player.arrItemBag != null) {
         Item[] arrItemBag = Char.myCharz().arrItemBag;
         int bagLength = arrItemBag.length;

         int i;
         Item item;
         for(i = 0; i < bagLength; ++i) {
            item = arrItemBag[i];
            if (item != null && item.template.id == 212) {
               Service.gI().useItem((byte)0, (byte)1, (byte)((byte)item.indexUI), (short)-1);
               return;
            }
         }

         for(i = 0; i < bagLength; ++i) {
            item = arrItemBag[i];
            if (item != null && item.template.id == 211) {
               Service.gI().useItem((byte)0, (byte)1, (byte)((byte)item.indexUI), (short)-1);
               break;
            }
         }
      }
   }

   private void BuffHS() {
      if (Char.myCharz().cgender == 1) {
         byte currentSkillId = Char.myCharz().myskill.template.id;
         SkillTemplate skillTemplate = new SkillTemplate();
         skillTemplate.id = 7;
         Skill skill = Char.myCharz().getSkill(skillTemplate);
         long now = mSystem.currentTimeMillis();
         if (now - skill.lastTimeUseThisSkill >= (long)skill.coolDown) {
            Service.gI().selectSkill(skillTemplate.id);
            MyVector targets = new MyVector("");
            targets.addElement(Char.myCharz());
            Service.gI().sendPlayerAttack(new MyVector(), targets, -1);
            skill.lastTimeUseThisSkill = now;
            Service.gI().selectSkill(currentSkillId);
         }
      }
   }
}