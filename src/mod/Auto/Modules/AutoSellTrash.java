package mod.Auto.Modules;

import main.GameCanvas;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoTimerService;
import mod.UtilsGame.PathUtils;
import mod.UtilsGame.StringUtils;
import mod.Xmap.XmapController;
import nro.Char;
import nro.Item;
import nro.Panel;
import nro.Service;
import nro.TileMap;

public class AutoSellTrash extends AutoModule {
   private static AutoSellTrash instance;
   private AutoTimerService timerService = new AutoTimerService();
   public boolean isBanDo = false;
   public boolean isCatDo = false;
   private int step;
   private int lastMap;
   private int lastZone;
   private int lastX;
   private int lastY;
   private int lastItemIndex;
   private int retryCount;
   private boolean wasAutoTrainEnabled;
   private boolean wasGobackEnabled;
   private static final int MIN_LEVEL = 10;
   private static final String KEEP_IDS = "521,1523,1524";

   public static AutoSellTrash getInstance() {
      if (instance == null) {
         instance = new AutoSellTrash();
      }
      return instance;
   }

   public static AutoSellTrash gI() {
      return getInstance();
   }

   private AutoSellTrash() {
      super();
   }

   protected void onInit() {
      this.reset();

      this.timerService.addTask(new AutoTimerService.Task(750L) {
         protected void execute() {
            switch (step) {
               case 0:
                  checkStart();
                  break;
               case 1:
                  goHome();
                  break;
               case 2:
                  storeItems();
                  break;
               case 3:
                  goStation();
                  break;
               case 4:
                  sellItems();
                  break;
               case 5:
                  goBack();
                  break;
            }
         }
      });

      this.startAuto();
   }

   protected void onDispose() {
      this.timerService.clear();
   }

   protected void performAuto() {
      this.timerService.update();
   }

   protected void onAutoStart() {}

   protected void onAutoStop() {}

   private void checkStart() {
      boolean shouldStore = this.isCatDo && this.hasVipItems() && !this.isChestFull();
      boolean shouldSell = this.isBanDo && this.isBagFull();

      if (shouldStore || shouldSell) {
         this.lastMap = TileMap.mapID;
         this.lastZone = TileMap.zoneID;
         this.lastX = Char.myCharz().cx;
         this.lastY = Char.myCharz().cy;
         this.pauseOtherModules();

         if (shouldStore) {
            this.step = 1;
         } else {
            this.step = 3;
         }
      }
   }

   private void goHome() {
      Char myChar = Char.myCharz();
      if (myChar != null) {
         int homeMapId = myChar.cgender + 21;
         if (TileMap.mapID != homeMapId) {
            if (!XmapController.isNavigating()) {
               XmapController.startXmap(homeMapId);
            }
         } else {
            this.step = 2;
         }
      }
   }

   private void storeItems() {
      int chestX = this.getChestX();
      short chestY = 336;

      if (this.calculateDistance(Char.myCharz().cx, Char.myCharz().cy, chestX, chestY) > 15) {
         PathUtils.teleportTo(chestX, chestY);
      } else if (GameCanvas.panel != null && GameCanvas.panel.isShow) {
         if (this.isChestFull()) {
            if (this.isBanDo) {
               this.step = 3;
            } else {
               this.step = 5;
            }
         } else {
            for (int i = Char.myCharz().arrItemBag.length - 1; i >= 0; i--) {
               Item item = Char.myCharz().arrItemBag[i];
               if (item != null && this.isVipItem(item)) {
                  Service.gI().getItem((byte) 1, (byte) i);
                  return;
               }
            }

            if (this.isBanDo) {
               this.step = 3;
            } else {
               this.step = 5;
            }
         }
      } else {
         Service.gI().openMenu(3);
      }
   }

   private void goStation() {
      Char myChar = Char.myCharz();
      if (myChar != null) {
         int stationMapId = myChar.cgender + 24;
         if (TileMap.mapID != stationMapId) {
            if (!XmapController.isNavigating()) {
               XmapController.startXmap(stationMapId);
            }
         } else {
            this.step = 4;
         }
      }
   }

   private void sellItems() {
      Panel panel = GameCanvas.panel;
      int shopX = this.getShopX();
      short shopY = 336;

      if (this.calculateDistance(Char.myCharz().cx, Char.myCharz().cy, shopX, shopY) > 15) {
         PathUtils.teleportTo(shopX, shopY);
      } else if (panel != null && panel.isShow) {
         if (GameCanvas.currentDialog != null) {
            if (this.lastItemIndex >= 0) {
               Service.gI().saleItem((byte) 1, (byte) 1, (short) this.lastItemIndex);
            }
            GameCanvas.endDlg();
         } else {
            for (int i = this.lastItemIndex >= 0 ? this.lastItemIndex : Char.myCharz().arrItemBag.length - 1; i >= 0; i--) {
               Item item = Char.myCharz().arrItemBag[i];
               if (item != null && !this.shouldKeepItem(item)) {
                  Service.gI().saleItem((byte) 0, (byte) 1, (short) i);

                  if (i == this.lastItemIndex) {
                     this.retryCount++;
                  } else {
                     this.retryCount = 0;
                  }

                  this.lastItemIndex = this.retryCount >= 5 ? i - 1 : i;
                  return;
               }
            }

            if (GameCanvas.panel != null) {
               GameCanvas.panel.hide();
            }

            this.lastItemIndex = -1;
            this.retryCount = 0;
            this.step = 5;
         }
      } else {
         Service.gI().openMenu(16);
         Service.gI().confirmMenu((short) 16, (byte) 0);
      }
   }

   private void goBack() {
      if (TileMap.mapID != this.lastMap) {
         if (!XmapController.isNavigating()) {
            XmapController.startXmap(this.lastMap);
         }
      } else if (TileMap.zoneID != this.lastZone) {
         Service.gI().requestChangeZone(this.lastZone);
      } else if (this.calculateDistance(Char.myCharz().cx, Char.myCharz().cy, this.lastX, this.lastY) > 12) {
         PathUtils.teleportTo(this.lastX, this.lastY);
      } else {
         this.resumeOtherModules();
         this.reset();
      }
   }

   private void reset() {
      this.step = 0;
      this.lastItemIndex = -1;
      this.retryCount = 0;
      this.lastMap = -1;
      this.lastZone = 0;
      this.lastX = 0;
      this.lastY = 0;
   }

   private boolean hasVipItems() {
      if (Char.myCharz().arrItemBag == null) {
         return false;
      }

      for (int i = 0; i < Char.myCharz().arrItemBag.length; i++) {
         Item item = Char.myCharz().arrItemBag[i];
         if (item != null && this.isVipItem(item)) {
            return true;
         }
      }
      return false;
   }

   private boolean isBagFull() {
      if (Char.myCharz().arrItemBag == null) {
         return false;
      }

      int emptySlots = 0;
      for (int i = 0; i < Char.myCharz().arrItemBag.length; i++) {
         if (Char.myCharz().arrItemBag[i] == null) {
            emptySlots++;
         }
      }
      return emptySlots == 0;
   }

   private boolean isChestFull() {
      try {
         if (Char.myCharz().arrItemBox == null) {
            return false;
         }
         if (GameCanvas.panel == null) {
            return false;
         }
         return GameCanvas.panel.hasUse >= Char.myCharz().arrItemBox.length;
      } catch (Exception e) {
         return false;
      }
   }

   private boolean isVipItem(Item item) {
      if (item != null && item.template != null) {
         if (item.template.type > 4) {
            return false;
         }

         if (item.template.level > MIN_LEVEL) {
            return true;
         }

         String itemName = item.template.name.toLowerCase();
         if (StringUtils.contains(itemName, "thần") || StringUtils.contains(itemName, "hủy diệt") || StringUtils.contains(itemName, "thiên sứ")) {
            return true;
         }

         if (item.itemOption != null) {
            for (int k = 0; k < item.itemOption.length; k++) {
               if (item.itemOption[k] != null) {
                  int optionId = item.itemOption[k].optionTemplate.id;
                  String optionName = item.itemOption[k].optionTemplate.name;

                  if ((optionId >= 127 && optionId <= 135) || (optionId >= 34 && optionId <= 36) || optionId == 107) {
                     return true;
                  }

                  if (optionName != null && optionName.startsWith("$")) {
                     return true;
                  }
               }
            }
         }
         return false;
      }
      return false;
   }

   private boolean shouldKeepItem(Item item) {
      if (item != null && item.template != null) {
         if (this.isVipItem(item)) {
            return true;
         }

         if (this.isKeepItemId(item.template.id)) {
            return true;
         }

         byte itemType = item.template.type;
         return itemType == 23 || itemType == 24 || itemType == 11 || itemType == 5 || itemType == 14 || itemType == 12 || itemType == 29 || itemType == 32 || itemType == 27 || itemType == 6;
      }
      return true;
   }

   private boolean isKeepItemId(int itemId) {
      try {
         String[] ids = StringUtils.split(KEEP_IDS, ',');
         for (int i = 0; i < ids.length; i++) {
            if (Integer.parseInt(ids[i].trim()) == itemId) {
               return true;
            }
         }
      } catch (Exception e) {}
      return false;
   }

   private void pauseOtherModules() {
      try {
         this.wasAutoTrainEnabled = AutoTrain.gI().isAutoEnabled();
         if (this.wasAutoTrainEnabled) {
            AutoTrain.gI().stopAuto();
         }
      } catch (Exception e) {}

      try {
         this.wasGobackEnabled = Goback.gI().isAutoEnabled();
         if (this.wasGobackEnabled) {
            Goback.gI().stopAuto();
         }
      } catch (Exception e) {}
   }

   private void resumeOtherModules() {
      try {
         if (this.wasAutoTrainEnabled) {
            AutoTrain.gI().startAuto();
         }
      } catch (Exception e) {}

      try {
         if (this.wasGobackEnabled) {
            Goback.gI().startAuto();
         }
      } catch (Exception e) {}

      this.wasAutoTrainEnabled = false;
      this.wasGobackEnabled = false;
   }

   private int getChestX() {
      if (Char.myCharz().cgender == 0) {
         return 85;
      } else {
         return Char.myCharz().cgender == 2 ? 94 : 638;
      }
   }

   private int getShopX() {
      if (TileMap.mapID == 24) {
         return 389;
      } else {
         return TileMap.mapID == 25 ? 508 : 511;
      }
   }

   private int calculateDistance(int x1, int y1, int x2, int y2) {
      int dx = x1 - x2;
      if (dx < 0) {
         dx = -dx;
      }

      int dy = y1 - y2;
      if (dy < 0) {
         dy = -dy;
      }

      return (int) Math.sqrt((double) (dx * dx + dy * dy));
   }

   public boolean isRunning() {
      return this.step > 0;
   }
}