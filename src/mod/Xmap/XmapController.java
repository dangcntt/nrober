package mod.Xmap;

import main.GameCanvas;
import mod.Auto.Base.AutoModule;
import mod.Auto.Modules.MainMod;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.CollectionsLib.ArrayList;
import mod.UtilsGame.GameUtils;
import nro.*;

public class XmapController extends AutoModule implements IActionListener {

   private static XmapController instance;
   public static boolean isEatChicken = true;
   public static boolean isUseCapsule = true;
   public static boolean useNormalCapsule = false;
   private static boolean useSpecialCapsule = true;
   public static int DelayXmap = 500;
   public static long DelayUseCapsule = 500L;
   public static boolean isXmaping = false;
   public static int IdMapEnd = -1;
   public static boolean xmapErrr = false;
   public static long delayUpdateXmap = 0;
   private static long lastWaitTime = 0;
   private static long lastErrorTime = 0;
   private static long lastItemUseTime = 0;
   private static boolean isUsingItem = false;
   private static boolean isUsingCapsule = false;
   private static boolean isOpeningPanel = false;
   private static long lastTimeOpenedPanel = 0;
   private static int[] currentMapSelection = null;
   private static int[] currentPlanetMaps = null;
   private static final int ACTION_PLANET_SELECT = 1000;
   private static final int ACTION_MAP_SELECT = 2000;
   private static final int ACTION_BACK_TO_PLANETS = 3000;
   private static final int ACTION_BACK_TO_MAPS = 4000;
   private static final int ACTION_GO_HOME = 5000;
   private static final int ACTION_BACK_TO_MAINMOD = 6000;
   private static boolean findNpc29to27 = false;

   public static XmapController getInstance() {
      if (instance == null) {
         instance = new XmapController();
      }
      return instance;
   }

   public static XmapController gI() {
      return getInstance();
   }

   protected void onInit() {
      XmapData.LoadData();
      this.startAuto();
   }

   protected void onDispose() {
      finishXmap();
   }

   protected void performAuto() {
      if (Char.myCharz().meDead) {
         lastWaitTime = System.currentTimeMillis() + 1000L;
      }

      boolean isPickingChicken = false;
      if (isEatChicken && XmapData.isHomeMap(TileMap.mapID)) {
         isPickingChicken = ChickenPickup();
      }

      if (TileMap.mapID == IdMapEnd) {
         finishXmap();
         return;
      }

      if (!isXmaping) {
         return;
      }

      if (isPickingChicken) {
         return;
      }

      if (System.currentTimeMillis() - lastWaitTime <= 100L) {
         return;
      }

      if (System.currentTimeMillis() - delayUpdateXmap < DelayXmap) {
         return;
      }

      delayUpdateXmap = System.currentTimeMillis();

      boolean shouldProceed = true;
      if (XmapData.isFutureMap(IdMapEnd)) {
         if (Char.myCharz().taskMaint.taskId <= 24) {
            finishXmap();
            return;
         }
         shouldProceed = FutureMapNpcFinding();
      }

      if (shouldProceed) {
         updateXmap(IdMapEnd);
      }
   }

   protected void onAutoStart() {}

   protected void onAutoStop() {
      finishXmap();
   }

   private static boolean ChickenPickup() {
      for (int i = 0; i < GameScr.vItemMap.size(); i++) {
         ItemMap itemMap = (ItemMap) GameScr.vItemMap.elementAt(i);
         if ((itemMap.playerId == Char.myCharz().charID || itemMap.playerId == -1) && itemMap.template.id == 74) {
            Char.myCharz().itemFocus = itemMap;
            if (System.currentTimeMillis() - lastWaitTime > 600L) {
               lastWaitTime = System.currentTimeMillis();
               Service.gI().pickItem(Char.myCharz().itemFocus.itemMapID);
               return true;
            }
         }
      }
      return false;
   }

   private static boolean FutureMapNpcFinding() {
      if (GameScr.findNPCInMap((short) 38) == null) {
         switch (TileMap.mapID) {
            case 27:
               updateXmap(28);
               findNpc29to27 = false;
               return false;
            case 28:
               if (findNpc29to27) {
                  updateXmap(27);
               } else {
                  updateXmap(29);
               }
               return false;
            case 29:
               findNpc29to27 = true;
               updateXmap(28);
               return false;
         }
      } else {
         findNpc29to27 = false;
      }
      return true;
   }

   public static void updateXmap(int mapID) {
      try {
         if (IdMapEnd == 160 && !isUsingItem) {
            if (!ItemTime.isExistItem(992)) {
               finishXmap();
               return;
            }
            isUsingItem = true;
            lastItemUseTime = System.currentTimeMillis();
            GameUtils.useItem(992);
            return;
         }

         int[] path = XmapPathfinder.findWay(mapID);
         if (path == null) {
            PathError(mapID);
            return;
         }

         if (isUseCapsule && isCapsule(path)) {
            return;
         }

         if (TileMap.mapID != path[0] || Char.ischangingMap || Controller.isStopReadMessage) {
            return;
         }

         if (!checkClanRequirement()) {
            finishXmap();
            return;
         }

         if (!isUsingItem || System.currentTimeMillis() - lastItemUseTime >= 500) {
            if (isUsingItem && TileMap.mapID == 160) {
               isUsingItem = false;
            }
            XmapNavigator.gotoMap(path[1]);
         }
      } catch (Exception e) {}
   }

   private static boolean isCapsule(int[] path) {
      if (!isUsingCapsule && path.length > 4) {
         for (int i = 0; i < Char.myCharz().arrItemBag.length; i++) {
            Item item = Char.myCharz().arrItemBag[i];
            if (item != null) {
               if (useSpecialCapsule && item.template.id == 194) {
                  isUsingCapsule = true;
                  isOpeningPanel = false;
                  lastTimeOpenedPanel = System.currentTimeMillis();
                  GameCanvas.panel.mapNames = null;
                  Service.gI().useItem((byte)0, (byte)1, (byte)-1, item.template.id);
                  return true;
               }

               if (useNormalCapsule && item.template.id == 193 && item.quantity > 1) {
                  isUsingCapsule = true;
                  isOpeningPanel = false;
                  lastTimeOpenedPanel = System.currentTimeMillis();
                  GameCanvas.panel.mapNames = null;
                  Service.gI().useItem((byte)0, (byte)1, (byte)-1, item.template.id);
                  return true;
               }
            }
         }
      }

      if (isUsingCapsule && !isOpeningPanel && System.currentTimeMillis() - lastTimeOpenedPanel < DelayUseCapsule) {
         return true;
      }

      if (isUsingCapsule && !isOpeningPanel && GameCanvas.panel.mapNames == null) {
         isUsingCapsule = false;
         isOpeningPanel = true;
         return true;
      }

      if (isUsingCapsule && !isOpeningPanel) {
         for (int num = path.length - 1; num >= 1; num--) {
            for (int j = 0; j < GameCanvas.panel.mapNames.length; j++) {
               if (GameCanvas.panel.mapNames[j].indexOf(TileMap.mapNames[path[num]]) >= 0) {
                  isOpeningPanel = true;
                  Service.gI().requestMapSelect(j);
                  return true;
               }
            }
         }
         isOpeningPanel = true;
      }

      return false;
   }

   private static boolean checkClanRequirement() {
      if (Char.myCharz().clan == null) {
         boolean requiresClan = false;

         for (int i = 0; i < XmapData.idMapsKhiGas.length; i++) {
            if (IdMapEnd == XmapData.idMapsKhiGas[i]) {
               requiresClan = true;
               break;
            }
         }

         if (!requiresClan) {
            for (int i = 0; i < XmapData.idMapsManhVoBT.length; i++) {
               if (IdMapEnd == XmapData.idMapsManhVoBT[i]) {
                  requiresClan = true;
                  break;
               }
            }
         }

         if (!requiresClan && IdMapEnd >= 53 && IdMapEnd <= 62) {
            requiresClan = true;
         }

         return !requiresClan;
      }
      return true;
   }

   private static void PathError(int mapID) {
      long currentTime = System.currentTimeMillis();
      if (currentTime - lastErrorTime >= 1000L) {
         String errorMessage = XmapPathfinder.getErrorMessage(mapID);
         lastErrorTime = currentTime;
         xmapErrr = true;
      }
   }

   public static void startXmap(int mapID) {
      isXmaping = true;
      IdMapEnd = mapID;
   }

   public static void finishXmap() {
      isXmaping = false;
      isUsingCapsule = false;
      isOpeningPanel = false;
      xmapErrr = false;
   }

   public void perform(int idAction, Object p) {
      switch (idAction) {
         case ACTION_BACK_TO_PLANETS:
            openXmapPlanets();
            break;
         case ACTION_BACK_TO_MAPS:
            if (p instanceof int[]) {
               openXmapMaps((int[]) p);
            }
            break;
         case ACTION_GO_HOME:
            goToHome();
            break;
         case ACTION_BACK_TO_MAINMOD:
            MainMod.gI().ShowMain();
            break;
         default:
            if (idAction >= ACTION_PLANET_SELECT && idAction < ACTION_PLANET_SELECT + 100) {
               PlanetSelection(idAction - ACTION_PLANET_SELECT);
            } else if (idAction >= ACTION_MAP_SELECT && idAction < ACTION_MAP_SELECT + 1000) {
               MapSelection(idAction - ACTION_MAP_SELECT);
            }
            break;
      }
   }

   public static void openXmapPlanets() {
      try {
         SettingPanel.getInstance()
                 .create()
                 .title("Auto Map")
                 .listener(gI());

         for (int i = 0; i < XmapData.planetList.size(); i++) {
            XmapData.PlanetEntry entry = (XmapData.PlanetEntry) XmapData.planetList.get(i);
            SettingPanel.getInstance().addAction(entry.name, "", ACTION_PLANET_SELECT + i, entry.maps);
         }

         SettingPanel.getInstance()
                 .addAction("Quay lại", "", ACTION_BACK_TO_MAINMOD, null);
         SettingPanel.getInstance()
                 .show();
      } catch (Exception ignored) {}
   }

   public static void openXmapMaps(int[] mapIDs) {
      if (mapIDs == null) return;

      currentPlanetMaps = mapIDs;
      SettingPanel.getInstance()
              .create()
              .title("Chọn Map")
              .listener(gI());

      ArrayList validMaps = new ArrayList();
      int mapIndex = 0;

      for (int i = 0; i < mapIDs.length; i++) {
         int id = mapIDs[i];
         if ((Char.myCharz().cgender != 0 || (id != 22 && id != 23)) && (Char.myCharz().cgender != 1 || (id != 21 && id != 23)) && (Char.myCharz().cgender != 2 || (id != 21 && id != 22))) {

            String name = (TileMap.mapNames != null && id >= 0 && id < TileMap.mapNames.length && TileMap.mapNames[id] != null) ? TileMap.mapNames[id] : ("Map " + id);

            SettingPanel.getInstance().addAction(name, "", ACTION_MAP_SELECT + mapIndex, new Integer(id));
            validMaps.add(new Integer(id));
            mapIndex++;
         }
      }

      SettingPanel.getInstance().addAction("Quay lại", "", ACTION_BACK_TO_PLANETS, null);

      currentMapSelection = new int[validMaps.size()];
      for (int i = 0; i < validMaps.size(); i++) {
         currentMapSelection[i] = ((Integer)validMaps.get(i)).intValue();
      }

      SettingPanel.getInstance().show();
   }

   public static void PlanetSelection(int selectedIndex) {
      if (selectedIndex >= 0 && selectedIndex < XmapData.planetList.size()) {
         XmapData.PlanetEntry entry = (XmapData.PlanetEntry) XmapData.planetList.get(selectedIndex);
         if (XmapData.isHomeArray(entry.maps)) {
            goToHome();
            GameCanvas.panel.hide();
         } else {
            openXmapMaps(entry.maps);
         }
      }
   }

   public static void MapSelection(int selectedIndex) {
      if (currentMapSelection != null && selectedIndex >= 0 && selectedIndex < currentMapSelection.length) {
         startXmap(currentMapSelection[selectedIndex]);
         GameCanvas.panel.hide();
      }
   }

   public static void goToHome() {
      try {
         int gender = Char.myCharz().cgender;
         int homeMapId = 21 + gender;
         if (TileMap.mapID != homeMapId) {
            startXmap(homeMapId);
         }
      } catch (Exception e) {}
   }

   public static boolean isNavigating() {
      return isXmaping;
   }
}