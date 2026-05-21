package mod.UtilsGame;

import nro.Char;
import nro.Controller;
import nro.GameScr;
import nro.IMapObject;
import nro.Item;
import nro.ItemMap;
import nro.Npc;
import nro.Service;
import nro.Teleport;
import nro.TileMap;

public class GameUtils {
   public static void useItem(int templateId) {
      try {
         Item[] bag = Char.myCharz().arrItemBag;

         for(int i = 0; i < bag.length; ++i) {
            Item item = bag[i];
            if (item != null && item.template.id == templateId) {
               Service.gI().useItem((byte)0, (byte)1, (byte)item.indexUI, (short)-1);
               break;
            }
         }
      } catch (Exception var4) {
         var4.printStackTrace();
      }

   }

   public static void TeleToItem(int templateId) {
      try {
         if (GameScr.vItemMap == null) {
            return;
         }

         for(int i = GameScr.vItemMap.size() - 1; i >= 0; --i) {
            ItemMap itemMap = (ItemMap)GameScr.vItemMap.elementAt(i);
            if (itemMap != null && itemMap.template != null && itemMap.template.id == templateId) {
               PathUtils.teleportTo(itemMap.x, itemMap.y);
               break;
            }
         }
      } catch (Exception var3) {
         var3.printStackTrace();
      }

   }

   public static boolean XoaTauBay(Teleport teleport) {
      if (teleport.isMe) {
         if (teleport.type == 0) {
            Controller.isStopReadMessage = false;
            Char.ischangingMap = true;
            Teleport.vTeleport.removeElement(teleport);
         } else {
            if (Char.myCharz().isTeleport) {
               Char.myCharz().cy = teleport.y = teleport.y2;
            }

            Char.myCharz().isTeleport = false;
         }
      } else {
         Char obj = GameScr.findCharInMap(teleport.id);
         if (obj != null) {
            if (teleport.type == 0) {
               if (teleport.isDown) {
                  teleport.y = teleport.y2;
               }
            } else {
               if (obj.isTeleport) {
                  obj.cy = teleport.y = teleport.y2;
               }

               obj.isTeleport = false;
            }
         }
      }

      Teleport.vTeleport.removeElement(teleport);
      return true;
   }

   public static byte getIndexItemBag(short[] templatesId) {
      Char myChar = Char.myCharz();
      int length = myChar.arrItemBag.length;

      for(byte i = 0; i < length; ++i) {
         Item item = myChar.arrItemBag[i];
         if (item != null) {
            for(int j = 0; j < templatesId.length; ++j) {
               if (item.template.id == templatesId[j]) {
                  return i;
               }
            }
         }
      }

      return -1;
   }

   public static boolean hasItem(int templateId) {
      Item[] bag = Char.myCharz().arrItemBag;

      for(int i = 0; i < bag.length; ++i) {
         Item item = bag[i];
         if (item != null && item.template.id == templateId) {
            return true;
         }
      }

      return false;
   }

   public static boolean isBagFull() {
      Item[] bag = Char.myCharz().arrItemBag;

      for(int i = 0; i < bag.length; ++i) {
         if (bag[i] == null) {
            return false;
         }
      }

      return true;
   }

   public static boolean isBoxFull() {
      Item[] box = Char.myCharz().arrItemBox;

      for(int i = 0; i < box.length; ++i) {
         if (box[i] == null) {
            return false;
         }
      }

      return true;
   }

   public static boolean isBoss(Char ch) {
      if (ch != null && !StringUtils.isEmpty(ch.cName)) {
         if (!ch.isPet && !ch.isMiniPet) {
            String name = ch.cName;
            if (!name.equals("Trọng tài") && !name.startsWith("#") && !name.startsWith("$")) {
               char first = name.charAt(0);
               return Character.isUpperCase(first);
            } else {
               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean isInNRDMap() {
      return TileMap.mapID >= 85 && TileMap.mapID <= 91;
   }

   public static void doubleClickObj(IMapObject obj) {
      GameScr.gI().doDoubleClickToObj(obj);
   }

   public static void fixBlackScreen() {
      Controller.loadCurrMap((byte)0);
      Service.gI().finishLoadMap();
      Char.isLoadingMap = false;
   }

   public static void teleportToNpc(int npcId) {
      try {
         for(int i = 0; i < GameScr.vNpc.size(); ++i) {
            Npc npc = (Npc)GameScr.vNpc.elementAt(i);
            if (npc.template.npcTemplateId == npcId) {
               Char.myCharz().npcFocus = npc;
               PathUtils.teleportTo(npc.cx, npc.cy - 3);
               break;
            }
         }
      } catch (Exception var3) {
         var3.printStackTrace();
      }

   }

   public static int parseInt(String str, int defaultValue) {
      try {
         return Integer.parseInt(str.trim());
      } catch (Exception var3) {
         return defaultValue;
      }
   }
}
