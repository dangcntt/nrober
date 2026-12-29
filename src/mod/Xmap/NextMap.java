package mod.Xmap;

import main.GameCanvas;
import mod.UtilsGame.GameUtils;
import mod.UtilsGame.PathUtils;
import nro.*;

public class NextMap {

   public int MapID;
   public int Npc;
   public int Index;
   public String IndexName;
   public int Index2;
   public int Index3;
   public String Index2Name;
   public String Index3Name;
   public boolean walk;
   public int x;
   public int y;
   private boolean isEntering;
   private long enterDelayStart;
   private Waypoint enterPendingWaypoint;
   private boolean isTeleNpc;
   private long teleNpcStartTime;
   private boolean hasTeleported;
   private long teleportTime;
   private int teleportAttempts;
   private int walkAttempts = 0;
   private long walkDelayStart = 0L;
   private long walkDelay = 300L;
   private int currentConfirmIndex = 0;
   private long lastConfirmTime = 0L;
   private static final long CONFIRM_DELAY = 200L;
   private boolean isConfirming = false;

   public NextMap(int mapID, int npcID, int index, int index2, int index3, boolean walk, int x, int y) {
      this.MapID = mapID;
      this.Npc = npcID;
      this.Index = index;
      this.Index2 = index2;
      this.Index3 = index3;
      this.walk = walk;
      this.x = x;
      this.y = y;
      this.hasTeleported = false;
      this.teleportTime = 0L;
      this.teleportAttempts = 0;
      this.IndexName = null;
      this.Index2Name = null;
      this.Index3Name = null;
      this.currentConfirmIndex = 0;
      this.lastConfirmTime = 0L;
      this.isConfirming = false;
   }

   public NextMap(int mapID, int npcID, String indexName, String index2Name, String index3Name, boolean walk, int x, int y) {
      this.MapID = mapID;
      this.Npc = npcID;
      this.Index = -1;
      this.Index2 = -1;
      this.Index3 = -1;
      this.IndexName = indexName;
      this.Index2Name = index2Name;
      this.Index3Name = index3Name;
      this.walk = walk;
      this.x = x;
      this.y = y;
      this.hasTeleported = false;
      this.teleportTime = 0L;
      this.teleportAttempts = 0;
      this.currentConfirmIndex = 0;
      this.lastConfirmTime = 0L;
      this.isConfirming = false;
   }

   public NextMap(int mapID, int npcID, String indexName, boolean walk, int x, int y) {
      this(mapID, npcID, indexName, null, null, walk, x, y);
   }

   public void GotoMap() {
      if (!walk) {
         if (Index == -1 && Npc == -1) {
            Waypoint wayPoint = GetWayPoint();
            if (wayPoint != null) {
               Enter(wayPoint);
            }
         } else {
            if (Npc == -1 || (Index == -1 && (IndexName == null || IndexName.length() == 0))) {
               return;
            }

            if (!isTeleNpc) {
               GameUtils.teleportToNpc(Npc);
               isTeleNpc = true;
               teleNpcStartTime = System.currentTimeMillis();
               isConfirming = false;
               currentConfirmIndex = 0;
            } else {
               if (System.currentTimeMillis() - teleNpcStartTime < 50L) {
                  return;
               }

               if (!isConfirming) {
                  Service.gI().openMenu(Npc);
                  isConfirming = true;
                  lastConfirmTime = System.currentTimeMillis();
                  return;
               }

               if (System.currentTimeMillis() - lastConfirmTime < CONFIRM_DELAY) {
                  return;
               }

               if (IndexName != null && IndexName.length() > 0) {
                  ConfirmWithDelay();
               } else {
                  boolean flag = Char.myCharz().taskMaint.taskId > 30;
                  int num = Index;
                  if (TileMap.mapID == 19 && MapID == 68 && Char.myCharz().taskMaint.taskId == 23) {
                     num = 0;
                  }
                  if (TileMap.mapID == 19 && MapID == 109 && !flag) {
                     num = 1;
                  }
                  Service.gI().confirmMenu((short) Npc, (byte) num);
                  if (Index2 != -1) {
                     Service.gI().confirmMenu((short) Npc, (byte) Index2);
                     if (Index3 != -1) {
                        Service.gI().confirmMenu((short) Npc, (byte) Index3);
                     }
                  }
                  isTeleNpc = false;
                  isConfirming = false;
               }
            }
         }
      } else if (x != -1 && y != -1) {
         Char.myCharz().currentMovePoint = new MovePoint(x, y);
      }
   }

   private void ConfirmWithDelay() {
      long currentTime = System.currentTimeMillis();

      if (currentTime - lastConfirmTime >= 10000L) {
         Service.gI().confirmMenu((short) Npc, (byte) 0);
         GameCanvas.menu.doCloseMenu();
         Char.chatPopup = null;
         resetConfirmState();
         return;
      }

      switch (currentConfirmIndex) {
         case 0:
            if (confirmByNameAndClose(IndexName)) {
               currentConfirmIndex++;
               lastConfirmTime = currentTime;

               if (Index2Name == null || Index2Name.length() == 0) {
                  resetConfirmState();
               }
            }
            break;

         case 1:
            if (Index2Name != null && Index2Name.length() > 0) {
               if (confirmByNameAndClose(Index2Name)) {
                  currentConfirmIndex++;
                  lastConfirmTime = currentTime;

                  if (Index3Name == null || Index3Name.length() == 0) {
                     resetConfirmState();
                  }
               }
            } else {
               resetConfirmState();
            }
            break;

         case 2:
            if (Index3Name != null && Index3Name.length() > 0) {
               confirmByNameAndClose(Index3Name);
            }
            resetConfirmState();
            break;
      }
   }

   private boolean confirmByNameAndClose(String menuName) {
      if (menuName == null || menuName.length() == 0) {
         return false;
      }

      if (GameCanvas.menu == null || GameCanvas.menu.menuItems == null) {
         return false;
      }

      String searchText = toLowerCase(replaceChars(menuName)).trim();

      for (int i = 0; i < GameCanvas.menu.menuItems.size(); i++) {
         try {
            Command cmd = (Command) GameCanvas.menu.menuItems.elementAt(i);

            if (cmd == null || cmd.caption == null) {
               continue;
            }

            String menuText = toLowerCase(replaceChars(cmd.caption)).trim();

            if (menuText.equals(searchText) || menuText.indexOf(searchText) >= 0) {
               Service.gI().confirmMenu((short) Npc, (byte) i);
               GameCanvas.menu.doCloseMenu();
               Char.chatPopup = null;
               return true;
            }
         } catch (Exception e) {
            continue;
         }
      }

      return false;
   }

   private String toLowerCase(String str) {
      if (str == null) return "";
      char[] chars = str.toCharArray();
      for (int i = 0; i < chars.length; i++) {
         if (chars[i] >= 'A' && chars[i] <= 'Z') {
            chars[i] = (char)(chars[i] + 32);
         }
      }
      return new String(chars);
   }

   private String replaceChars(String str) {
      if (str == null) return "";
      StringBuffer sb = new StringBuffer();
      for (int i = 0; i < str.length(); i++) {
         char c = str.charAt(i);
         if (c == '\r') continue;
         if (c == '\n') {
            sb.append(' ');
         } else {
            sb.append(c);
         }
      }
      return sb.toString();
   }

   private void resetConfirmState() {
      currentConfirmIndex = 0;
      lastConfirmTime = 0L;
      isTeleNpc = false;
      isConfirming = false;
   }

   public Waypoint GetWayPoint() {
      String targetName = GetMapName();
      for (int i = 0; i < TileMap.vGo.size(); i++) {
         Waypoint waypoint = (Waypoint) TileMap.vGo.elementAt(i);
         if (waypoint != null && waypoint.popup != null && targetName.equalsIgnoreCase(GetMapName(waypoint.popup))) {
            return waypoint;
         }
      }
      // Pass 2: alias / partial match (e.g., map 197 "Vực Băng & Biển Sâu Ma Giới" vs waypoint "Vực Băng Ma Giới")
      String targetLower = toLowerCase(targetName);
      for (int i = 0; i < TileMap.vGo.size(); i++) {
         Waypoint waypoint = (Waypoint) TileMap.vGo.elementAt(i);
         if (waypoint == null || waypoint.popup == null) {
            continue;
         }
         String popupText = GetMapName(waypoint.popup);
         if (popupText.length() == 0) {
            continue;
         }
         String popupLower = toLowerCase(popupText);
         if (MapID == 197 && (popupLower.indexOf("vực băng") >= 0 || popupLower.indexOf("vuc bang") >= 0)) {
            return waypoint;
         }
         if (popupText.length() >= 4 && targetLower.length() > 0
                 && (targetLower.indexOf(popupLower) >= 0 || popupLower.indexOf(targetLower) >= 0)) {
            return waypoint;
         }
      }
      return null;
   }

   public String GetMapName() {
      return XmapUtils.getMapNameById(MapID);
   }

   public String GetMapName(PopUp popup) {
      StringBuffer sb = new StringBuffer();
      for (int i = 0; i < popup.says.length; i++) {
         sb.append(popup.says[i]);
         sb.append(" ");
      }
      return sb.toString().trim();
   }

   public void Enter(Waypoint waypoint) {
      if (!isEntering) {
         isEntering = true;
         enterDelayStart = System.currentTimeMillis();
         enterPendingWaypoint = waypoint;
         hasTeleported = false;
         teleportTime = 0L;
         teleportAttempts = 0;
         walkAttempts = 0;
         walkDelayStart = 0L;
      } else {
         if (System.currentTimeMillis() - enterDelayStart < 50L || (hasTeleported && System.currentTimeMillis() - teleportTime < 50L)) {
            return;
         }

         if (TileMap.mapID == 166 && MapID == 155) {
            XmapNavigator.loadMapLeft();
            ResetEnterState();
            return;
         }

         int num = (waypoint.maxX < 60) ? 15 : ((waypoint.minX <= TileMap.pxw - 60) ? ((waypoint.minX + waypoint.maxX) / 2) : (TileMap.pxw - 15));
         int maxY = waypoint.maxY;

         if (num == -1 || maxY == -1) {
            ResetEnterState();
            return;
         }

         int num2 = Math.abs(Char.myCharz().cx - num);
         int num3 = Math.abs(Char.myCharz().cy - maxY);
         boolean flag = waypoint.maxX >= 60 && waypoint.minX <= TileMap.pxw - 60;
         int num4 = num;
         int yEnd = maxY;
         int num5 = flag ? num : (num + ((Char.myCharz().cx < num) ? (-20) : 20));
         int num6 = maxY;

         Char.myCharz().cdir = (Char.myCharz().cx < num) ? 1 : (-1);

         if (num2 > 30 || num3 > 30) {
            Teleport(num5, num6);
         } else if (!flag) {
            if (Char.myCharz().currentMovePoint == null && System.currentTimeMillis() - walkDelayStart >= walkDelay) {
               Char.myCharz().currentMovePoint = new MovePoint(
                       num4 - ((Char.myCharz().cx < num) ? (-15) : 15), yEnd);
               walkAttempts++;
            }

            if (walkAttempts >= 5 && Char.myCharz().currentMovePoint == null) {
               ControlCharacter(Char.myCharz().cdir, true);
               walkAttempts = 0;
               walkDelayStart = System.currentTimeMillis();
            }

            if (Char.myCharz().currentMovePoint == null) {
               walkDelayStart = System.currentTimeMillis();
            }
         } else if (Char.myCharz().currentMovePoint == null) {
            if (waypoint.isOffline) {
               Service.gI().getMapOffline();
            } else {
               Service.gI().requestChangeMap();
            }
            ResetEnterState();
         }
      }
   }

   private void ControlCharacter(int dir, boolean isJump) {
      if (isJump) {
         if (!Char.myCharz().isLockMove) {
            switch (dir) {
               case 0:
                  GameScr.gI().setCharJump(0);
                  break;
               case -1:
                  Char.myCharz().cdir = -1;
                  GameScr.gI().setCharJump(-4);
                  break;
               case 1:
                  Char.myCharz().cdir = 1;
                  GameScr.gI().setCharJump(4);
                  break;
            }
         }
         return;
      }

      switch (dir) {
         case -1:
            if (Char.myCharz().cdir == 1) {
               Char.myCharz().cdir = -1;
            }
            if (!Char.myCharz().isLockMove) {
               if (Char.myCharz().cx - Char.myCharz().cxSend != 0) {
                  Service.gI().charMove();
               }
               Char.myCharz().statusMe = 2;
               Char.myCharz().cvx = -Char.myCharz().cspeed;
            }
            Char.myCharz().holder = false;
            break;
         case 1:
            if (Char.myCharz().cdir == -1) {
               Char.myCharz().cdir = 1;
            }
            if (!Char.myCharz().isLockMove) {
               if (Char.myCharz().cx - Char.myCharz().cxSend != 0) {
                  Service.gI().charMove();
               }
               Char.myCharz().statusMe = 2;
               Char.myCharz().cvx = Char.myCharz().cspeed;
            }
            Char.myCharz().holder = false;
            break;
      }
   }

   private void Teleport(int x, int y) {
      PathUtils.teleportTo(x, y);
      hasTeleported = true;
      teleportTime = System.currentTimeMillis();
      enterDelayStart = teleportTime;
      teleportAttempts++;
   }

   private void ResetEnterState() {
      isEntering = false;
      enterPendingWaypoint = null;
      hasTeleported = false;
      teleportTime = 0L;
      teleportAttempts = 0;
      currentConfirmIndex = 0;
      lastConfirmTime = 0L;
      isConfirming = false;
   }
}