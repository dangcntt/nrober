package mod.Auto.Modules;

import main.GameCanvas;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoTimerService;
import mod.UtilsGame.PathUtils;
import mod.Xmap.XmapController;
import nro.Char;
import nro.Item;
import nro.ItemTime;
import nro.Panel;
import nro.Service;
import nro.TileMap;

public class AutoBuy extends AutoModule {
   private static AutoBuy instance;
   private AutoTimerService timerService = new AutoTimerService();
   public boolean isBuyItem = false;
   private int step;
   private int pendingItemId;
   private int retryCount;
   private int lastTickTried;
   private int lastMapId;
   private int lastZoneId;
   private int lastX;
   private int lastY;
   private boolean savedTrainState;
   private boolean savedGobackState;
   private static final short ICON_TDLT = 4387;
   private static final int VENDOR_MAP = 5;
   private static final int VENDOR_NPC = 39;
   private static final int VENDOR_MENU_INDEX = 0;
   private static final int RETRY_MAX = 6;
   private static final int RETRY_DELAY_TICKS = 30;

   private AutoBuy() {
      super();
   }

   public static AutoBuy getInstance() {
      if (instance == null) {
         instance = new AutoBuy();
      }
      return instance;
   }

   public static AutoBuy gI() {
      return getInstance();
   }

   protected void onInit() {
      this.reset();

      this.timerService.addTask(new AutoTimerService.Task(700L) {
         protected void execute() {
            switch (step) {
               case 0:
                  checkStart();
                  break;
               case 1:
                  navigateToVendor();
                  break;
               case 2:
                  buyItem();
                  break;
               case 3:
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
      int needId = this.getNeededItemId();
      if (needId > 0) {
         this.lastMapId = TileMap.mapID;
         this.lastZoneId = TileMap.zoneID;
         this.lastX = Char.myCharz().cx;
         this.lastY = Char.myCharz().cy;
         this.pause();
         this.pendingItemId = needId;
         this.retryCount = 0;
         this.step = 1;
      }
   }

   private void navigateToVendor() {
      if (TileMap.mapID != VENDOR_MAP) {
         if (!XmapController.isNavigating()) {
            XmapController.startXmap(VENDOR_MAP);
         }
      } else {
         this.step = 2;
      }
   }

   private void buyItem() {
      if (this.pendingItemId <= 0) {
         this.step = 3;
         return;
      }

      if (!this.shouldBuy(this.pendingItemId)) {
         this.step = 3;
         return;
      }

      if (GameCanvas.gameTick - this.lastTickTried < RETRY_DELAY_TICKS) {
         return;
      }

      Panel panel = GameCanvas.panel;
      if (panel == null || !panel.isShow) {
         Service.gI().openMenu(VENDOR_NPC);
         if (VENDOR_MENU_INDEX >= 0) {
            Service.gI().confirmMenu((short) VENDOR_NPC, (byte) VENDOR_MENU_INDEX);
         }
      }

      Service.gI().buyItem((byte) 1, this.pendingItemId, 1);
      this.lastTickTried = GameCanvas.gameTick;
      this.retryCount++;

      if (this.retryCount >= RETRY_MAX) {
         this.step = 3;
      }
   }

   private void goBack() {
      if (TileMap.mapID != this.lastMapId) {
         if (!XmapController.isNavigating()) {
            XmapController.startXmap(this.lastMapId);
         }
         return;
      }

      if (TileMap.zoneID != this.lastZoneId) {
         Service.gI().requestChangeZone(this.lastZoneId);
         return;
      }

      if (this.distance(Char.myCharz().cx, Char.myCharz().cy, this.lastX, this.lastY) > 12) {
         PathUtils.teleportTo(this.lastX, this.lastY);
         return;
      }

      this.resume();
      this.reset();
   }

   private void reset() {
      this.step = 0;
      this.pendingItemId = -1;
      this.retryCount = 0;
      this.lastTickTried = -99999;
      this.lastMapId = -1;
      this.lastZoneId = 0;
      this.lastX = 0;
      this.lastY = 0;
   }

   private void pause() {
      try {
         this.savedTrainState = AutoTrain.gI().isAutoEnabled();
         if (this.savedTrainState) {
            AutoTrain.gI().stopAuto();
         }
      } catch (Exception e) {}

      try {
         this.savedGobackState = Goback.gI().isAutoEnabled();
         if (this.savedGobackState) {
            Goback.gI().stopAuto();
         }
      } catch (Exception e) {}
   }

   private void resume() {
      try {
         if (this.savedTrainState) {
            AutoTrain.gI().startAuto();
         }
      } catch (Exception e) {}

      try {
         if (this.savedGobackState) {
            Goback.gI().startAuto();
         }
      } catch (Exception e) {}

      this.savedTrainState = false;
      this.savedGobackState = false;
   }

   private int getNeededItemId() {
      if (!this.isBuyItem) {
         return -1;
      }

      Char c = Char.myCharz();
      if (c == null) {
         return -1;
      }

      if (this.getTdltRemainingTime() > 0) {
         return -1;
      }
      if (ItemTime.isExistItem(ICON_TDLT)) {
         return -1;
      }

      boolean hasItem521 = this.hasItemInBag(521);

      if (!hasItem521) {
         return 521;
      }

      int luong = c.checkLuong();
      if (luong >= 22) {
         return 1524;
      }
      if (luong >= 9) {
         return 1523;
      }
      if (luong >= 1) {
         return 521;
      }
      return -1;
   }

   private boolean hasItemInBag(int itemId) {
      try {
         Item[] bag = Char.myCharz().arrItemBag;
         if (bag == null) {
            return false;
         }

         for (int i = 0; i < bag.length; i++) {
            Item it = bag[i];
            if (it != null && it.template != null && it.template.id == itemId) {
               return true;
            }
         }
      } catch (Exception e) {}

      return false;
   }

   private boolean shouldBuy(int itemId) {

      if (itemId != 521 && itemId != 1523 && itemId != 1524) {
         return false;
      }

      return this.getTdltRemainingTime() <= 0 && !ItemTime.isExistItem(ICON_TDLT);
   }

   private int getTdltRemainingTime() {
      try {
         Item[] bag = Char.myCharz().arrItemBag;
         if (bag == null) {
            return 0;
         }

         for (int i = 0; i < bag.length; i++) {
            Item it = bag[i];
            if (it != null && it.template != null && it.template.id == 521) {
               if (it.itemOption != null && it.itemOption.length > 0 && it.itemOption[0] != null) {
                  return it.itemOption[0].param;
               }
               return 0;
            }
         }
      } catch (Exception e) {}

      return 0;
   }

   private int distance(int x1, int y1, int x2, int y2) {
      int dx = x1 - x2;
      if (dx < 0) {
         dx = -dx;
      }
      int dy = y1 - y2;
      if (dy < 0) {
         dy = -dy;
      }
      return dx == 0 && dy == 0 ? 0 : (int) Math.sqrt((double) (dx * dx + dy * dy));
   }

   public boolean isRunning() {
      return this.step > 0;
   }
}