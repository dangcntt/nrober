package mod.Auto.Modules;

import main.GameCanvas;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoTimerService;
import mod.UtilsGame.Astar;
import mod.UtilsGame.AstarTele;
import mod.UtilsGame.CollectionsLib.ArrayList;
import mod.UtilsGame.GameUtils;
import mod.UtilsGame.MathUtils;
import mod.UtilsGame.PathUtils;
import mod.UtilsGame.StringUtils;
import mod.UtilsGame.TimeUtils;
import mod.Xmap.XmapController;
import nro.Char;
import nro.ClientInput;
import nro.Command;
import nro.GameScr;
import nro.InfoDlg;
import nro.Item;
import nro.ItemMap;
import nro.Mob;
import nro.MovePoint;
import nro.Npc;
import nro.Res;
import nro.Service;
import nro.Skill;
import nro.TField;
import nro.TileMap;
import nro.Waypoint;

public class AutoTrainNewAccount extends AutoModule {
   private static AutoTrainNewAccount instance;
   public static boolean isEnabled;
   private static boolean _isTanSatInternal;
   public static boolean isPicking;
   public static boolean isHarvestingPean;
   public static boolean isNhanBua;
   private static boolean isTeleT77 = true;
   private static boolean isPKKarinSama;
   private static boolean isPKT77;
   private static long lastTimePickedItem;
   private static long lastTimeEatPean;
   private static long lastTimeAutoPoint;
   private static long lastTimeAutoEquip = 0L;
   private static long lastActionTime = 0L;
   private static long lastTimeEatPeanInBattle = 0L;
   private static long nextActionTime = 0L;
   private static int myMinMP = 15;
   private static int myMinHP = 15;
   private static int minHPMob;
   private static int maxHPMob = Integer.MAX_VALUE;
   private static int minPeans;
   private static int claimGiftState = 0;
   private static Mob targetMob = null;
   private static long timeStartAttackMob = 0L;
   private static int currentAttackingMobId = -1;
   private static long lastMobHP = -1L;
   private static ArrayList ignoredLagMobs = new ArrayList();
   private static long lastTimeAddIgnoredMob = 0L;
   private static int lastMapIdForClearLag = -1;
   private static final int[] AUTO_EQUIP_IDS = new int[]{227, 228, 229};
   private AutoTimerService timerService = new AutoTimerService();

   private AutoTrainNewAccount() {
      super();
   }

   public static AutoTrainNewAccount getInstance() {
      if (instance == null) {
         instance = new AutoTrainNewAccount();
      }

      return instance;
   }

   public static AutoTrainNewAccount gI() {
      return getInstance();
   }

   protected void onInit() {
      this.startAuto();
   }

   protected void onDispose() {
      this.timerService.clear();
   }

   protected void onAutoStart() {
      resetState();
   }

   protected void onAutoStop() {
      this.timerService.clear();
   }

   private static void delay(long milliseconds) {
      nextActionTime = TimeUtils.currentTimeMillis() + milliseconds;
   }

   protected void performAuto() {
      if (isEnabled) {
         try {
            long currentTime = TimeUtils.currentTimeMillis();
            if (currentTime < nextActionTime) {
               return;
            }

            this.timerService.update();
            AstarTele.gI().update();
            if (GameCanvas.gameTick % 100 == 0) {
               clearIgnoredLagMobs();
            }

            if (claimGiftState > 0) {
               return;
            }

            if (Char.myCharz().taskMaint.taskId > 10) {
               GameScr.info1.addInfo("Hoàn thành!", 0);
               isEnabled = false;
               return;
            }

            if (tryClaimWelcomeGift()) {
               return;
            }

            handleDeath();
            preventMobMovement();
            handlePeanHarvesting();
            handleEatPean();
            if ((Char.myCharz().meDead || Char.myCharz().cHP <= 0) && GameCanvas.gameTick % 100 == 0) {
               Service.gI().returnTownFromDead();
            }

            if (TileMap.mapID == Char.myCharz().cgender + 21) {
               handlePeanMap();
            }

            if (!isHarvestingPean && !isPicking && canPerformAction(500L) && Char.myCharz().cHP > 1 && !GameUtils.isBagFull() && Char.myCharz().taskMaint.taskId <= 11) {
               autoNV();
            }

            if (Char.myCharz().taskMaint.taskId > 3 && Char.myCharz().taskMaint.taskId <= 11) {
               autoPoint();
            }

            if (!XmapController.isNavigating() && !isHarvestingPean && Char.myCharz().cHP > 1 && !GameUtils.isBagFull() && Char.myCharz().taskMaint.taskId <= 11 && canFightNV10()) {
               if (getIsTanSat() && !autoPick()) {
                  tanSat();
               }

               if (isPKKarinSama) {
                  pkThanMeo();
               } else if (isPKT77) {
                  pkT77();
               }
            }
         } catch (Exception var3) {
            var3.printStackTrace();
         }
      }
   }

   private static boolean canPerformAction(long delayTime) {
      return TimeUtils.hasElapsed(lastActionTime, delayTime);
   }

   private static boolean canFightNV10() {
      if (Char.myCharz().taskMaint.taskId != 10) {
         return true;
      } else {
         return GameScr.hpPotion >= 7 || getIsTanSat();
      }
   }

   private static void markActionPerformed() {
      lastActionTime = TimeUtils.currentTimeMillis();
   }

   private static void safeOpenMenu(int npcId) {
      if (canPerformAction(1000L)) {
         teleportToNpcSafely(npcId);
         delay(500L);
         Service.gI().openMenu(npcId);
         markActionPerformed();
      }
   }

   private static void teleportToNpcSafely(int npcId) {
      try {
         Npc npc = findNpc(npcId);
         if (npc != null) {
            int distance = Res.distance(Char.myCharz().cx, Char.myCharz().cy, npc.cx, npc.cy);
            if (distance > 50) {
               PathUtils.teleportTo(npc.cx, npc.cy - 3);
               delay(200L);
            }
         }
      } catch (Exception var3) {}
   }

   private static Npc findNpc(int npcId) {
      for(int i = 0; i < GameScr.vNpc.size(); ++i) {
         Npc npc = (Npc)GameScr.vNpc.elementAt(i);
         if (npc.template.npcTemplateId == npcId) {
            return npc;
         }
      }

      return null;
   }

   private static void resetState() {
      isPicking = false;
      isHarvestingPean = false;
      targetMob = null;
      currentAttackingMobId = -1;
      timeStartAttackMob = 0L;
      lastMobHP = -1L;
      lastActionTime = 0L;
      lastTimeEatPeanInBattle = 0L;
      isPKKarinSama = false;
      isPKT77 = false;
      isTeleT77 = true;
      nextActionTime = 0L;
   }

   public static boolean getIsTanSat() {
      return _isTanSatInternal;
   }

   public static void setIsTanSat(boolean value) {
      if (value != _isTanSatInternal) {
         _isTanSatInternal = value;
      }
   }

   private static void handleDeath() {
      if ((!Char.myCharz().meDead || Char.myCharz().cHP > 0) && GameCanvas.gameTick % 200 == 0) {
         useItem(396);
         PathUtils.useTDLT();
         autoEquipSpecialItems();
      }
   }

   private static void preventMobMovement() {
      int mobCount = GameScr.vMob.size();

      for(int i = 0; i < mobCount; ++i) {
         Mob mob = (Mob)GameScr.vMob.elementAt(i);
         mob.isDontMove = true;
      }
   }

   private static void handlePeanHarvesting() {
      boolean needHarvest = GameScr.hpPotion <= 0 && (Char.myCharz().cMP < 15 || Char.myCharz().cHP < 15);
      if (needHarvest) {
         if (!isHarvestingPean) {
            isHarvestingPean = true;
         }

         setIsTanSat(false);
         isPKKarinSama = false;
         isPKT77 = false;
         if (TileMap.mapID != Char.myCharz().cgender + 21 && !XmapController.isNavigating()) {
            XmapController.startXmap(Char.myCharz().cgender + 21);
         }
      } else if (isHarvestingPean && GameScr.hpPotion > 0) {
         isHarvestingPean = false;
      }
   }

   private static void handleEatPean() {
      boolean shouldEat = (Char.myCharz().cMP < myMinMP || Char.myCharz().cHP < myMinHP) && !isHarvestingPean && (TileMap.mapID != Char.myCharz().cgender + 21 || Char.myCharz().taskMaint.taskId < 3) && TimeUtils.hasElapsed(lastTimeEatPean, 2000L) && (minPeans <= 0 || GameScr.hpPotion >= minPeans);
      if (shouldEat) {
         lastTimeEatPean = TimeUtils.currentTimeMillis();
         GameScr.gI().doUseHP();
      }
   }

   private static void handlePeanMap() {
      if (!isHarvestingPean && minPeans > 0 && GameScr.hpPotion < minPeans) {
         isHarvestingPean = true;
      }

      if (GameScr.vItemMap.size() > 0) {
         ItemMap itemMap = (ItemMap)GameScr.vItemMap.elementAt(0);
         if (TimeUtils.hasElapsed(lastTimePickedItem, 550L)) {
            lastTimePickedItem = TimeUtils.currentTimeMillis();
            Service.gI().pickItem(itemMap.itemMapID);
         }
      }

      if (minPeans <= 0) {
         if (GameScr.gI().magicTree.currPeas == 0 || Char.myCharz().cgender == 1 && GameScr.hpPotion >= 30 || Char.myCharz().cgender != 1 && GameScr.hpPotion >= 20) {
            isHarvestingPean = false;
         }
      } else if (GameScr.hpPotion >= minPeans) {
         isHarvestingPean = false;
      }

      if (Char.myCharz().taskMaint.taskId >= 2 && GameScr.gI().magicTree.currPeas > 0 && (Char.myCharz().cgender == 1 && GameScr.hpPotion < 30 || Char.myCharz().cgender != 1 && GameScr.hpPotion < 20) && !GameScr.gI().magicTree.isUpdate && GameCanvas.gameTick % 30 == 0) {
         Service.gI().openMenu(4);
         delay(100L);
         Service.gI().confirmMenu((short)4, (byte)0);
         delay(1000L);
      }

      if (Char.myCharz().gold >= 5000L && GameScr.gI().magicTree.maxPeas == 5 && GameScr.gI().magicTree != null && !GameScr.gI().magicTree.isUpdate) {
         Service.gI().openMenu(4);
         delay(100L);
         Service.gI().confirmMenu((short)4, (byte)1);
         delay(100L);
         Service.gI().confirmMenu((short)5, (byte)0);
         isHarvestingPean = false;
         delay(20000L);
      }

      if (GameCanvas.menu.showMenu) {
         GameCanvas.menu.doCloseMenu();
      }
   }

   private static void useItem(int templateId) {
      if (canPerformAction(500L)) {
         for(int i = Char.myCharz().arrItemBag.length - 1; i >= 0; --i) {
            Item item = Char.myCharz().arrItemBag[i];
            if (item != null && item.template.id == templateId && GameCanvas.gameTick % 60 == 0) {
               Service.gI().useItem((byte)0, (byte)1, (byte)item.indexUI, (short)-1);
               markActionPerformed();
               break;
            }
         }
      }
   }

   private static void autoEquipSpecialItems() {
      if (System.currentTimeMillis() - lastTimeAutoEquip >= 2000L) {
         try {
            for(int num = Char.myCharz().arrItemBag.length - 1; num >= 0; --num) {
               Item item = Char.myCharz().arrItemBag[num];
               if (item != null) {
                  for(int i = 0; i < AUTO_EQUIP_IDS.length; ++i) {
                     if (item.template.id == AUTO_EQUIP_IDS[i]) {
                        Service.gI().getItem((byte)4, (byte)num);
                        lastTimeAutoEquip = System.currentTimeMillis();
                        return;
                     }
                  }
               }
            }
         } catch (Exception var3) {}
      }
   }

   private static void checkAndHandleLagMob(Mob mob) {
      try {
         if (mob == null) {
            return;
         }

         if (currentAttackingMobId != mob.mobId) {
            currentAttackingMobId = mob.mobId;
            timeStartAttackMob = System.currentTimeMillis();
            lastMobHP = (long)mob.hp;
            return;
         }

         long attackDuration = System.currentTimeMillis() - timeStartAttackMob;
         if (attackDuration > 15000L) {
            if ((double)mob.hp >= (double)lastMobHP * 0.9) {
               ignoredLagMobs.add(new Integer(mob.mobId));
               lastTimeAddIgnoredMob = System.currentTimeMillis();
               Char.myCharz().mobFocus = null;
               targetMob = null;
               currentAttackingMobId = -1;
               timeStartAttackMob = 0L;
               lastMobHP = -1L;
               AstarTele.gI().reset();
            }
         } else {
            lastMobHP = (long)mob.hp;
         }
      } catch (Exception var3) {}
   }

   private static boolean isIgnoredLagMob(Mob mob) {
      for(int i = 0; i < ignoredLagMobs.size(); ++i) {
         Integer val = (Integer)ignoredLagMobs.get(i);
         if (val.intValue() == mob.mobId) {
            return true;
         }
      }

      return false;
   }

   private static void clearIgnoredLagMobs() {
      try {
         if (lastMapIdForClearLag != TileMap.mapID) {
            ignoredLagMobs.clear();
            lastMapIdForClearLag = TileMap.mapID;
            lastTimeAddIgnoredMob = 0L;
            return;
         }

         if (ignoredLagMobs.size() > 0 && TimeUtils.hasElapsed(lastTimeAddIgnoredMob, 30000L)) {
            ignoredLagMobs.clear();
            lastTimeAddIgnoredMob = 0L;
         }
      } catch (Exception var1) {}
   }

   private static boolean tryClaimWelcomeGift() {
      try {
         if (!GameCanvas.menu.showMenu) {
            return false;
         }

         for(int k = 0; k < GameCanvas.menu.menuItems.size(); ++k) {
            Command c = (Command)GameCanvas.menu.menuItems.elementAt(k);
            String cap = c.caption == null ? "" : c.caption.toLowerCase();
            if (StringUtils.contains(cap, "nhận quà")) {
               final int selectedIndex = k;
               (new Thread(new Runnable() {
                  public void run() {
                     try {
                        GameCanvas.menu.menuSelectedItem = selectedIndex;
                        InfoDlg.hide();
                        Thread.sleep(200L);
                        Command command = null;
                        if (GameCanvas.menu.menuSelectedItem >= 0 && (command = (Command)GameCanvas.menu.menuItems.elementAt(GameCanvas.menu.menuSelectedItem)) != null) {
                           command.performAction();
                        }

                        Thread.sleep(1000L);
                        TField tf = new TField();
                        tf.setText("tan thu nro");
                        Service.gI().sendClientInput(new TField[]{tf});
                        Thread.sleep(500L);
                        if (ClientInput.instance != null && ClientInput.instance.left != null) {
                           ClientInput.instance.left.performAction();
                        }

                        GameCanvas.menu.showMenu = false;
                        InfoDlg.hide();
                     } catch (Exception var3) {}
                  }
               })).start();
               return true;
            }
         }
      } catch (Exception var4) {}
      
      return false;
   }

   private static void autoPoint() {
      if (TimeUtils.hasElapsed(lastTimeAutoPoint, 1000L)) {
         lastTimeAutoPoint = TimeUtils.currentTimeMillis();
         if ((Char.myCharz().cHPGoc < 400 || Char.myCharz().cDamGoc >= 40 && Char.myCharz().cHPGoc < 500) && Char.myCharz().cTiemNang > (long)(Char.myCharz().cHPGoc + 1000)) {
            Service.gI().upPotential(0, 1);
         } else if (Char.myCharz().cMPGoc < 300 && Char.myCharz().cDamGoc >= 25 && Char.myCharz().cTiemNang > (long)(Char.myCharz().cMPGoc + 1000)) {
            Service.gI().upPotential(1, 1);
         } else if (Char.myCharz().cDamGoc < 70 && Char.myCharz().cTiemNang > (long)Char.myCharz().cDamGoc * 100L) {
            Service.gI().upPotential(2, 1);
         }

      }
   }

   private static boolean autoPick() {
      if (GameScr.vItemMap.size() == 0) {
         isPicking = false;
         return false;
      } else {
         boolean hasPickableItem = false;

         for(int i = GameScr.vItemMap.size() - 1; i >= 0; --i) {
            ItemMap itemMap = (ItemMap)GameScr.vItemMap.elementAt(i);
            if (itemMap != null) {
               int distance = Res.distance(Char.myCharz().cx, Char.myCharz().cy, itemMap.x, itemMap.y);
               if (itemMap.playerId == Char.myCharz().charID || itemMap.playerId == -1 && distance <= 60 || itemMap.template.id == 74) {
                  hasPickableItem = true;
               }

               if (isTrashItem(itemMap)) {
                  GameScr.vItemMap.removeElementAt(i);
               } else if (TimeUtils.hasElapsed(lastTimePickedItem, 550L)) {
                  if (itemMap.playerId == Char.myCharz().charID) {
                     pickMyItem(itemMap, distance);
                  } else if (itemMap.playerId == -1 && distance <= 60 || itemMap.template.id == 74) {
                     pickNearbyItem(itemMap);
                  }
               }
            }
         }

         if (!hasPickableItem) {
            isPicking = false;
         }

         return hasPickableItem;
      }
   }

   private static boolean isTrashItem(ItemMap itemMap) {
      int id = itemMap.template.id;
      return id >= 828 && id <= 842 || id == 859 || id == 362 || id >= 353 && id <= 360;
   }

   private static void pickMyItem(ItemMap itemMap, int distance) {
      isPicking = true;
      Char.myCharz().mobFocus = null;
      if (distance > 60 && distance < 100) {
         Char.myCharz().currentMovePoint = new MovePoint(itemMap.x, itemMap.y);
      }

      if (distance >= 100) {
         PathUtils.teleportTo(itemMap.x, itemMap.y);
      }

      Service.gI().pickItem(itemMap.itemMapID);
      lastTimePickedItem = TimeUtils.currentTimeMillis();
   }

   private static void pickNearbyItem(ItemMap itemMap) {
      isPicking = true;
      Char.myCharz().mobFocus = null;
      Service.gI().pickItem(itemMap.itemMapID);
      lastTimePickedItem = TimeUtils.currentTimeMillis();
   }

   private static void tanSat() {
      Skill mySkill = Char.myCharz().myskill;
      if (!isPicking && TimeUtils.hasElapsed(mySkill.lastTimeUseThisSkill, (long)mySkill.coolDown + 100L)) {
         Mob mob = closestMob();
         if (mob != null) {
            if (targetMob != mob) {
               targetMob = mob;
               currentAttackingMobId = -1;
               AstarTele.gI().reset();
            }

            int distance = MathUtils.distance(Char.myCharz(), mob);
            if (distance > 50) {
               moveToMob(mob);
            } else {
               if (distance < 50) {
                  attackMob(mob, mySkill);
               }

            }
         }
      }
   }

   private static void moveToMob(Mob mob) {
      if (PathUtils.isUsingTDLT()) {
         PathUtils.teleportTo(mob.x, mob.y);
      } else if (!AstarTele.gI().isMoving()) {
         Astar.Point start = new Astar.Point(Char.myCharz().cx / 24, Char.myCharz().cy / 24);
         Astar.Point goal = new Astar.Point(mob.x / 24, mob.y / 24);
         AstarTele.gI().startMovement(start, goal);
      }

   }

   private static void attackMob(Mob mob, Skill mySkill) {
      checkAndHandleLagMob(mob);
      AstarTele.gI().reset();
      mySkill.lastTimeUseThisSkill = TimeUtils.currentTimeMillis();
      Char.myCharz().mobFocus = mob;
      nro.MyVector myVector = new nro.MyVector("");
      myVector.addElement(mob);
      Service.gI().sendPlayerAttack(myVector, new nro.MyVector(""), -1);
   }

   private static Mob closestMob() {
      Mob result = null;
      int minDistance = Integer.MAX_VALUE;
      Astar.Point start = new Astar.Point(Char.myCharz().cx / 24, Char.myCharz().cy / 24);

      for(int i = 0; i < GameScr.vMob.size(); ++i) {
         Mob mob = (Mob)GameScr.vMob.elementAt(i);
         if (isMobTargetable(mob)) {
            Astar.Point goal = new Astar.Point(mob.x / 24, mob.y / 24);
            ArrayList path = Astar.findPath(start, goal);
            if (path != null) {
               int pathDistance = path.size();
               if (pathDistance < minDistance) {
                   minDistance = pathDistance;
                   result = mob;
               }
            }
         }
      }

      return result;
   }

   private static boolean isMobTargetable(Mob mob) {
      return mob.status != 0 && mob.status != 1 && mob.hp > 0 && !mob.isMobMe && mob.maxHp <= maxHPMob && mob.maxHp >= minHPMob && !isIgnoredLagMob(mob);
   }

   private static void trainUntilMeStrongEnough(int maxHPmob) {
      myMinHP = 15;
      myMinMP = 15;
      if (isNhanBua && GameCanvas.menu.showMenu && TileMap.mapID == Char.myCharz().cgender + 42) {
         GameCanvas.menu.doCloseMenu();
      }

      if (!isNhanBua) {
         handleBuaCollection();
      } else if (TileMap.mapID != 9 && TileMap.mapID != 3 && TileMap.mapID != 17) {
         if (!XmapController.isNavigating()) {
            navigateToTrainingMap();
         }
      } else {
         maxHPMob = maxHPmob;
         minHPMob = 0;
         setIsTanSat(true);
      }

   }

   private static void handleBuaCollection() {
      if (TileMap.mapID != Char.myCharz().cgender + 42) {
         if (!XmapController.isNavigating()) {
            setIsTanSat(false);
            XmapController.startXmap(Char.myCharz().cgender + 42);
         }
      } else {
         Npc npc = (Npc)GameScr.vNpc.elementAt(0);
         PathUtils.teleportTo(npc.cx);
         if (Res.distance(Char.myCharz().cx, Char.myCharz().cy, npc.cx, npc.cy) <= 50) {
            handleBuaNpc();
         }
      }

   }

   private static void handleBuaNpc() {
      if (!GameCanvas.menu.showMenu) {
         Service.gI().openMenu(21);
      } else {
         Command command = (Command)GameCanvas.menu.menuItems.elementAt(0);
         if (StringUtils.indexOf(command.caption.replace('\n', ' '), "Thưởng Bùa 1h ngẫu nhiên") != -1) {
            Service.gI().confirmMenu((short)21, (byte)0);
         }

         isNhanBua = true;
      }
   }

   private static void navigateToTrainingMap() {
      setIsTanSat(false);
      int targetMap = getTrainingMapByGender();
      XmapController.startXmap(targetMap);
   }

   private static int getTrainingMapByGender() {
      switch (Char.myCharz().cgender) {
         case 0:
            return 3;
         case 1:
            return 9;
         case 2:
            return 17;
         default:
            return 3;
      }
   }

   private static void autoNV() {
      int taskId = Char.myCharz().taskMaint.taskId;
      switch (taskId) {
         case 0:
            autoNV0();
            break;
         case 1:
            autoNV1();
            break;
         case 2:
            autoNV2();
            break;
         case 3:
            autoNV3();
            break;
         case 4:
         case 5:
         case 6:
            autoNV4to6();
            break;
         case 7:
            autoNV7();
            break;
         case 8:
            autoNV8();
            break;
         case 9:
            autoNV9();
            break;
         case 10:
            autoNV10();
      }

   }

   private static void autoNV0() {
      if (TileMap.mapID >= 39 && TileMap.mapID <= 41) {
         Waypoint waypoint = (Waypoint)TileMap.vGo.elementAt(0);
         PathUtils.teleportTo(waypoint.maxX - 20, waypoint.maxY);
      } else if (TileMap.mapID >= 21 && TileMap.mapID <= 23) {
         handleNV0InHomeMap();
      }
   }

   private static void handleNV0InHomeMap() {
      int index = Char.myCharz().taskMaint.index;
      if (index == 2) {
         openNpcByGender();
      } else if (index == 3) {
         getItemByGender();
      } else if (index == 4) {
         openAndConfirmPeanTree();
      } else if (index == 5) {
         closeMenuAndOpenNpc();
      }
   }

   private static void openNpcByGender() {
      int npcId = getNpcIdByGender();
      safeOpenMenu(npcId);
   }

   private static int getNpcIdByGender() {
      switch (Char.myCharz().cgender) {
         case 0:
            return 0;
         case 1:
            return 2;
         case 2:
            return 1;
         default:
            return 0;
      }
   }

   private static void getItemByGender() {
      int gender = Char.myCharz().cgender;
      int targetX = 0;
      int targetY = 336;
      if (gender == 0) {
         targetX = 85;
      } else if (gender == 1) {
         targetX = 638;
      } else if (gender == 2) {
         targetX = 94;
      }

      if (Math.abs(Char.myCharz().cx - targetX) <= 10 && Math.abs(Char.myCharz().cy - targetY) <= 10) {
         Service.gI().getItem((byte)0, (byte)0);
      } else {
         PathUtils.teleportTo(targetX, targetY);
      }

   }

   private static void openAndConfirmPeanTree() {
      GameUtils.teleportToNpc(4);
      delay(100L);
      Service.gI().openMenu(4);
      delay(200L);
      Service.gI().confirmMenu((short)4, (byte)0);
      delay(300L);
   }

   private static void closeMenuAndOpenNpc() {
      if (GameCanvas.menu.showMenu) {
         GameCanvas.menu.doCloseMenu();
      }

      delay(300L);
      openNpcByGender();
   }

   private static void autoNV1() {
      int index = Char.myCharz().taskMaint.index;
      if (index == 0) {
         handleNV1Index0();
      } else if (index == 1) {
         handleNV1Index1();
      }
   }

   private static void handleNV1Index0() {
      Char.myCharz().npcFocus = null;
      if (TileMap.mapID >= 21 && TileMap.mapID <= 23) {
         if (!XmapController.isNavigating()) {
            XmapController.startXmap(Char.myCharz().cgender * 7);
         }
      } else if (TileMap.mapID == Char.myCharz().cgender * 7) {
         setIsTanSat(true);
      }
   }

   private static void handleNV1Index1() {
      setIsTanSat(false);
      clearCharFocus();
      int homeMap = Char.myCharz().cgender + 21;
      if (!XmapController.isNavigating() && TileMap.mapID != homeMap) {
         XmapController.startXmap(homeMap);
      } else if (TileMap.mapID == homeMap) {
         delay(300L);
         openNpcByGender();
      }
   }

   private static void clearCharFocus() {
      Char.myCharz().mobFocus = null;
      Char.myCharz().itemFocus = null;
      Char.myCharz().charFocus = null;
   }

   private static void autoNV2() {
      int index = Char.myCharz().taskMaint.index;
      if (index == 0) {
         handleNV2Index0();
      } else if (index == 1) {
         handleNV2Index1();
      }
   }

   private static void handleNV2Index0() {
      int targetMap = Char.myCharz().cgender * 7 + 1;
      if (TileMap.mapID != targetMap) {
         if (!XmapController.isNavigating()) {
            setIsTanSat(false);
            XmapController.startXmap(targetMap);
         }
      } else if (!getIsTanSat()) {
         setIsTanSat(true);
      }
   }

   private static void handleNV2Index1() {
      Char.myCharz().mobFocus = null;
      setIsTanSat(false);
      int homeMap = Char.myCharz().cgender + 21;
      if (TileMap.mapID != homeMap) {
         if (!XmapController.isNavigating()) {
            XmapController.startXmap(homeMap);
         }
      } else {
         delay(300L);
         openNpcByGender();
      }
   }

   private static void autoNV3() {
      int index = Char.myCharz().taskMaint.index;
      if (index == 0) {
         Service.gI().upPotential(2, 1);
      } else if (index == 1) {
         handleNV3Index1();
      } else if (index == 2) {
         navigateToHomeAndOpenNpc();
      }
   }

   private static void handleNV3Index1() {
      int targetMap = Char.myCharz().cgender + 42;
      if (TileMap.mapID == targetMap) {
         Service.gI().pickItem(-1);
      } else if (!XmapController.isNavigating()) {
         XmapController.startXmap(targetMap);
      }
   }

   private static void navigateToHomeAndOpenNpc() {
      int homeMap = Char.myCharz().cgender + 21;
      if (TileMap.mapID != homeMap) {
         if (!XmapController.isNavigating()) {
            XmapController.startXmap(homeMap);
         }
      } else {
         delay(300L);
         openNpcByGender();
      }
   }

   private static void autoNV4to6() {
      myMinHP = 30;
      myMinMP = 15;
      maxHPMob = 500;
      minHPMob = 499;
      int index = Char.myCharz().taskMaint.index;
      if (index < 3) {
         handleNV4to6Combat();
      } else {
         handleNV4to6Complete();
      }
   }

   private static void handleNV4to6Combat() {
      int mapID = getTargetMapForNV4to6();
      if (TileMap.mapID == mapID) {
         setIsTanSat(true);
      } else {
         setIsTanSat(false);
         if (!XmapController.isNavigating()) {
            XmapController.startXmap(mapID);
         }
      }
   }

   private static int getTargetMapForNV4to6() {
      int index = Char.myCharz().taskMaint.index;
      int gender = Char.myCharz().cgender;
      if (index == 0) {
         return 2 + gender * 7;
      } else if (index == 1) {
         return gender == 0 ? 9 : 2;
      } else if (index == 2) {
         return gender == 2 ? 9 : 16;
      } else {
         return 2 + gender * 7;
      }
   }

   private static void handleNV4to6Complete() {
      setIsTanSat(false);
      maxHPMob = Integer.MAX_VALUE;
      minHPMob = 0;
      navigateToHomeAndOpenNpc();
   }

   private static void autoNV7() {
      int index = Char.myCharz().taskMaint.index;
      if (Char.myCharz().cPower > 85000L && index != 0) {
         if (index == 1) {
            handleNV7Combat();
         } else if (index == 2) {
            handleNV7Boss();
         } else if (index == 3) {
            navigateToHomeAndOpenNpc();
         }
      } else {
         trainUntilMeStrongEnough(200);
      }
   }

   private static void handleNV7Combat() {
      if (TileMap.mapID != 3 && TileMap.mapID != 11 && TileMap.mapID != 17) {
         if (!XmapController.isNavigating()) {
            setIsTanSat(false);
            int targetMap = getTrainingMapByGender();
            if (Char.myCharz().cgender == 1) {
               targetMap = 11;
            }

            XmapController.startXmap(targetMap);
         }
      } else {
         myMinHP = 45;
         myMinMP = 15;
         maxHPMob = 600;
         minHPMob = 599;
         setIsTanSat(true);
      }
   }

   private static void handleNV7Boss() {
      setIsTanSat(false);
      maxHPMob = Integer.MAX_VALUE;
      minHPMob = 0;
      int targetMap = Char.myCharz().cgender * 7;
      if (TileMap.mapID == targetMap) {
         safeOpenMenu(Char.myCharz().cgender + 7);
      } else if (!XmapController.isNavigating()) {
         XmapController.startXmap(targetMap);
      }
   }

   private static void autoNV8() {
      int index = Char.myCharz().taskMaint.index;
      if (Char.myCharz().cPower > 140000L && index != 0) {
         if (index == 1) {
            handleNV8Combat();
         } else if (index == 2) {
            navigateToHomeAndOpenNpc();
         } else if (index == 3) {
            navigateToMap47();
         }
      } else {
         trainUntilMeStrongEnough(500);
      }
   }

   private static void handleNV8Combat() {
      myMinHP = 60;
      myMinMP = 15;
      int targetMap = getNV8TargetMap();
      if (!XmapController.isNavigating() && TileMap.mapID != targetMap) {
         XmapController.startXmap(targetMap);
      }

      if (TileMap.mapID == 12 || TileMap.mapID == 18 || TileMap.mapID == 4) {
         maxHPMob = 1000;
         minHPMob = 999;
         setIsTanSat(true);
      }
   }

   private static int getNV8TargetMap() {
      switch (Char.myCharz().cgender) {
         case 0:
            return 12;
         case 1:
            return 18;
         case 2:
            return 4;
         default:
            return 12;
      }
   }

   private static void navigateToMap47() {
      if (TileMap.mapID != 47 && !XmapController.isNavigating()) {
         XmapController.startXmap(47);
      }
   }

   private static void autoNV9() {
      int index = Char.myCharz().taskMaint.index;
      if (index <= 1) {
         handleNV9Index01();
      } else if (index == 2) {
         handleNV9Index2();
      } else if (index == 3) {
         handleNV9Index3();
      }
   }

   private static void handleNV9Index01() {
      if (TileMap.mapID == 47) {
         safeOpenMenu(17);
      } else if (!XmapController.isNavigating()) {
         XmapController.startXmap(47);
      }
   }

   private static void handleNV9Index2() {
      if (TileMap.mapID != 47) {
         if (!XmapController.isNavigating()) {
            XmapController.startXmap(47);
         }
      } else {
         moveToTowerStairs();
      }
   }

   private static void handleNV9Index3() {
      if (TileMap.mapID == 46) {
         handleKarinInteraction();
      } else if (TileMap.mapID == 47) {
         moveToTowerStairs();
      } else if (!XmapController.isNavigating()) {
         XmapController.startXmap(47);
      }
   }

   private static void moveToTowerStairs() {
      if (Math.abs(Char.myCharz().cx - 600) >= 20) {
         PathUtils.teleportTo(600, 336);
      } else if (Char.myCharz().currentMovePoint == null || Char.myCharz().currentMovePoint.xEnd != 600 && Char.myCharz().currentMovePoint.yEnd != 10) {
         Char.myCharz().currentMovePoint = new MovePoint(600, 10);
      }
   }

   private static void handleKarinInteraction() {
      if (GameCanvas.menu.showMenu && GameCanvas.menu.menuItems.size() == 1) {
         Service.gI().confirmMenu((short)18, (byte)0);
         GameCanvas.menu.doCloseMenu();
      } else {
         GameUtils.teleportToNpc(18);
         GameScr.findNPCInMap((short)18);
         delay(300L);
         Service.gI().openMenu(18);
      }
   }

   private static void autoNV10() {
      isPKKarinSama = false;
      isPKT77 = false;
      minPeans = Char.myCharz().taskMaint.index > 1 ? 0 : 7;
      int index = Char.myCharz().taskMaint.index;
      if (index == 0) {
         handleNV10KarinBattle();
      } else if (index == 1) {
         handleNV10T77Battle();
      } else if (index == 2) {
         handleNV10Index2();
      } else if (index == 3) {
         navigateToHomeAndOpenNpc();
      }
   }

   private static void handleNV10KarinBattle() {
      if (TileMap.mapID == 46) {
         boolean inBattle = checkBossInBattle("Karin");
         if (!inBattle) {
            Service.gI().openMenu(18);
            delay(500L);
            Service.gI().confirmMenu((short)18, (byte)3);
            delay(100L);
            Service.gI().confirmMenu((short)18, (byte)0);
            GameCanvas.menu.doCloseMenu();
            Char.chatPopup = null;
            delay(3000L);
         } else {
            isPKKarinSama = true;
         }
      } else {
         navigateToKarinTower();
      }
   }

   private static void handleNV10T77Battle() {
      if (TileMap.mapID == 46) {
         if (Char.myCharz().currentMovePoint == null || Char.myCharz().currentMovePoint.xEnd != 576 && Char.myCharz().currentMovePoint.yEnd != 552) {
            Char.myCharz().currentMovePoint = new MovePoint(576, 552);
         }

         isTeleT77 = true;
      } else if (TileMap.mapID == 47) {
         if (isTeleT77 && (Char.myCharz().cx != 371 || Char.myCharz().cy != 336)) {
            isTeleT77 = false;
            PathUtils.teleportTo(371, 336);
            delay(500L);
         }

         isPKT77 = true;
      } else {
         isTeleT77 = true;
         if (!XmapController.isNavigating()) {
            XmapController.startXmap(47);
         }
      }
   }

   private static void handleNV10Index2() {
      if (TileMap.mapID == 47) {
         safeOpenMenu(17);
      } else if (!XmapController.isNavigating()) {
         XmapController.startXmap(47);
      }
   }

   private static void navigateToKarinTower() {
      if (TileMap.mapID == 47) {
         moveToTowerStairs();
      } else if (!XmapController.isNavigating()) {
         XmapController.startXmap(47);
      }
   }

   private static boolean checkBossInBattle(String bossName) {
      for(int i = 0; i < GameScr.vCharInMap.size(); ++i) {
         Char ch = (Char)GameScr.vCharInMap.elementAt(i);
         if (bossName.equals(ch.cName) && ch.cTypePk == 3) {
            return true;
         }
      }

      return false;
   }

   private static void pkThanMeo() {
      myMinHP = 200;
      myMinMP = 20;
      Skill mySkill = Char.myCharz().myskill;
      if (!isPicking && TimeUtils.hasElapsed(mySkill.lastTimeUseThisSkill, (long)mySkill.coolDown + 100L)) {
         int i;
         if (Char.myCharz().cHP > 0 && !Char.myCharz().meDead) {
            i = Char.myCharz().cHP * 100 / Char.myCharz().cHPFull;
            if (i <= 60 && GameScr.hpPotion > 0 && TimeUtils.hasElapsed(lastTimeEatPeanInBattle, 2000L)) {
               lastTimeEatPeanInBattle = TimeUtils.currentTimeMillis();
               GameScr.gI().doUseHP();
            }
         }

         for(i = 0; i < GameScr.vCharInMap.size(); ++i) {
            Char ch = (Char)GameScr.vCharInMap.elementAt(i);
            if ("Karin".equals(ch.cName) && ch.cTypePk == 3) {
               GameUtils.doubleClickObj(ch);
               int distance = Res.distance(Char.myCharz().cx, Char.myCharz().cy, ch.cx, ch.cy);
               if (distance <= 50) {
                  mySkill.lastTimeUseThisSkill = TimeUtils.currentTimeMillis();
                  Char.myCharz().charFocus = ch;
                  nro.MyVector myVector = new nro.MyVector("");
                  myVector.addElement(ch);
                  Service.gI().sendPlayerAttack(new nro.MyVector(""), myVector, -1);
               }
               break;
            }
         }
      }
   }

   private static void pkT77() {
      myMinHP = 350;
      myMinMP = 20;
      Skill mySkill = Char.myCharz().myskill;
      if (!isPicking && TimeUtils.hasElapsed(mySkill.lastTimeUseThisSkill, (long)mySkill.coolDown + 100L)) {
         int i;
         if (Char.myCharz().cHP > 0 && !Char.myCharz().meDead) {
            i = Char.myCharz().cHP * 100 / Char.myCharz().cHPFull;
            if (i <= 80 && GameScr.hpPotion > 0 && TimeUtils.hasElapsed(lastTimeEatPeanInBattle, 2000L)) {
               lastTimeEatPeanInBattle = TimeUtils.currentTimeMillis();
               GameScr.gI().doUseHP();
            }
         }

         for(i = 0; i < GameScr.vCharInMap.size(); ++i) {
            Char ch = (Char)GameScr.vCharInMap.elementAt(i);
            if ("Tàu Pảy Pảy".equals(ch.cName) && ch.cTypePk == 3) {
               GameUtils.doubleClickObj(ch);
               int distance = Res.distance(Char.myCharz().cx, Char.myCharz().cy, ch.cx, ch.cy);
               if (distance <= 50) {
                  mySkill.lastTimeUseThisSkill = TimeUtils.currentTimeMillis();
                  Char.myCharz().charFocus = ch;
                  nro.MyVector myVector = new nro.MyVector("");
                  myVector.addElement(ch);
                  Service.gI().sendPlayerAttack(new nro.MyVector(""), myVector, -1);
               }
               break;
            }
         }
      }
   }
}