package mod.Auto.Modules;

import main.GameCanvas;
import mod.UtilsGame.GameUtils;
import mod.UtilsGame.StringUtils;
import nro.Char;
import nro.ChatPopup;
import nro.GameScr;
import nro.Item;
import nro.ItemMap;
import nro.ItemOption;
import nro.MagicTree;
import nro.Mob;
import nro.Npc;
import nro.Rms;
import nro.SmallImage;
import nro.TileMap;
import nro.mFont;
import nro.mGraphics;

public final class GraphicsReducer {
   private static GraphicsReducer instance;
   private static boolean enabled;

   public static GraphicsReducer gI() {
      if (instance == null) {
         instance = new GraphicsReducer();
      }

      return instance;
   }

   public static void init() {
      enabled = Rms.loadRMSInt("mod_reduceGraphics") == 1;
      if (enabled && !GameCanvas.lowGraphic) {
         GameCanvas.lowGraphic = true;
      }
   }

   public static boolean isOn() {
      return enabled;
   }

   public static void setEnabled(boolean on) {
      if (enabled != on) {
         enabled = on;
         if (on) {
            GameCanvas.lowGraphic = true;
         } else {
            GameCanvas.lowGraphic = Rms.loadRMSInt("lowGraphic") != 0;
         }

         Rms.saveRMSInt("mod_reduceGraphics", on ? 1 : 0);
      }
   }

   public static boolean paintCharSimple(Char character, mGraphics g) {
      if (!enabled) {
         return false;
      } else if (character == null) {
         return true;
      } else if (!character.isPet && !character.isMiniPet) {
         if (character.cHP > 0 && !character.isHide) {
            if (character.cName != null && !StringUtils.isEmpty(character.cName) && !character.cName.equals("Trọng tài") && !character.cName.startsWith("#")) {
               g.setColor(16776960);
               int boxWidth = character.chw + 5;
               int boxHeight = character.chh + 5;
               int x = character.cx - boxWidth / 2;
               int y = character.cy - boxHeight;
               g.drawRect(x - 1, y, boxWidth, boxHeight);
               boolean isMyChar = character == Char.myCharz();
               boolean isBossChar = GameUtils.isBoss(character);
               boolean isFocusedChar = character == Char.myCharz().charFocus;
               int nameWidth;
               byte flagWidth;
               int bracketWidth;
               int totalWidth;
               int startX;
               int flagX;
               int flagY;
               int closeBracketX;
               int nameX;
               if (isMyChar) {
                  if (character.cFlag != 0 && character.cFlag != -1) {
                     nameWidth = mFont.tahoma_7_green.getWidth(character.cName);
                     flagWidth = 12;
                     bracketWidth = mFont.tahoma_7_green.getWidth("[]");
                     totalWidth = bracketWidth + flagWidth + nameWidth + 5;
                     startX = character.cx - totalWidth / 2;
                     mFont.tahoma_7_green.drawString(g, "[", startX, character.cy - (character.chh + 20), 0);
                     flagX = startX + mFont.tahoma_7_green.getWidth("[") + 2;
                     flagY = character.cy - (character.chh + 20);
                     SmallImage.drawSmallImage(g, character.flagImage, flagX, flagY, 0, 0);
                     closeBracketX = flagX + flagWidth + 2;
                     mFont.tahoma_7_green.drawString(g, "]", closeBracketX, character.cy - (character.chh + 20), 0);
                     nameX = closeBracketX + mFont.tahoma_7_green.getWidth("]") + 5;
                     mFont.tahoma_7_green.drawString(g, character.cName, nameX, character.cy - (character.chh + 20), 0);
                  } else {
                     mFont.tahoma_7_green.drawString(g, character.cName, character.cx, character.cy - (character.chh + 20), 2);
                  }
               } else if (isBossChar) {
                  if (character.cFlag != 0 && character.cFlag != -1) {
                     nameWidth = mFont.tahoma_7_red.getWidth(character.cName);
                     flagWidth = 12;
                     bracketWidth = mFont.tahoma_7_red.getWidth("[]");
                     totalWidth = bracketWidth + flagWidth + nameWidth + 5;
                     startX = character.cx - totalWidth / 2;
                     mFont.tahoma_7_red.drawString(g, "[", startX, character.cy - (character.chh + 20), 0);
                     flagX = startX + mFont.tahoma_7_red.getWidth("[") + 2;
                     flagY = character.cy - (character.chh + 20);
                     SmallImage.drawSmallImage(g, character.flagImage, flagX, flagY, 0, 0);
                     closeBracketX = flagX + flagWidth + 2;
                     mFont.tahoma_7_red.drawString(g, "]", closeBracketX, character.cy - (character.chh + 20), 0);
                     nameX = closeBracketX + mFont.tahoma_7_red.getWidth("]") + 5;
                     mFont.tahoma_7_red.drawString(g, character.cName, nameX, character.cy - (character.chh + 20), 0);
                  } else {
                     mFont.tahoma_7_red.drawString(g, character.cName, character.cx, character.cy - (character.chh + 20), 2);
                  }
               } else if (isFocusedChar) {
                  if (character.cFlag != 0 && character.cFlag != -1) {
                     nameWidth = mFont.tahoma_7_red.getWidth(character.cName);
                     flagWidth = 12;
                     bracketWidth = mFont.tahoma_7_red.getWidth("[]");
                     totalWidth = bracketWidth + flagWidth + nameWidth + 5;
                     startX = character.cx - totalWidth / 2;
                     mFont.tahoma_7_red.drawString(g, "[", startX, character.cy - (character.chh + 20), 0);
                     flagX = startX + mFont.tahoma_7_red.getWidth("[") + 2;
                     flagY = character.cy - (character.chh + 20);
                     SmallImage.drawSmallImage(g, character.flagImage, flagX, flagY, 0, 0);
                     closeBracketX = flagX + flagWidth + 2;
                     mFont.tahoma_7_red.drawString(g, "]", closeBracketX, character.cy - (character.chh + 20), 0);
                     nameX = closeBracketX + mFont.tahoma_7_red.getWidth("]") + 5;
                     mFont.tahoma_7_red.drawString(g, character.cName, nameX, character.cy - (character.chh + 20), 0);
                  } else {
                     mFont.tahoma_7_red.drawString(g, character.cName, character.cx, character.cy - (character.chh + 20), 2);
                  }
               } else if (character.cFlag != 0 && character.cFlag != -1) {
                  nameWidth = mFont.tahoma_7_red.getWidth(character.cName);
                  flagWidth = 12;
                  bracketWidth = mFont.tahoma_7_red.getWidth("[]");
                  totalWidth = bracketWidth + flagWidth + nameWidth + 5;
                  startX = character.cx - totalWidth / 2;
                  mFont.tahoma_7_red.drawString(g, "[", startX, character.cy - (character.chh + 20), 0);
                  flagX = startX + mFont.tahoma_7_red.getWidth("[") + 2;
                  flagY = character.cy - (character.chh + 20);
                  SmallImage.drawSmallImage(g, character.flagImage, flagX, flagY, 0, 0);
                  closeBracketX = flagX + flagWidth + 2;
                  mFont.tahoma_7_red.drawString(g, "]", closeBracketX, character.cy - (character.chh + 20), 0);
                  nameX = closeBracketX + mFont.tahoma_7_red.getWidth("]") + 5;
                  mFont.tahoma_7_red.drawString(g, character.cName, nameX, character.cy - (character.chh + 20), 0);
               }

               return true;
            } else {
               return true;
            }
         } else {
            return true;
         }
      } else {
         return true;
      }
   }

   public static boolean paintNpcSimple(Npc npc, mGraphics g) {
      if (!enabled) {
         return false;
      } else if (npc == null) {
         return true;
      } else if (npc.statusMe == 15) {
         return true;
      } else {
         int height = npc.ch;
         if (Char.myCharz().npcFocus == npc && ChatPopup.currChatPopup == null) {
            g.drawRegion(Mob.imgHP, 0, 0, 9, 6, 0, npc.cx, npc.cy - height - 7, 33);
         }

         return true;
      }
   }

   public static boolean paintMobSimple(Mob mob, mGraphics g) {
      if (!enabled) {
         return false;
      } else if (mob.hp > 0 && mob.status != 0 && mob.status != 1) {
         g.setColor(8421504);
         int newWidth = mob.v * 2 / 3;
         int newHeight = mob.w * 2 / 3;
         int x = mob.x - newWidth / 2;
         int y = mob.y - mob.w + (mob.w - newHeight);
         g.drawRect(x - 1, y, newWidth, newHeight);
         boolean isFocusedMob = mob == Char.myCharz().mobFocus;
         String mobName = "Unknown";
         if (Mob.arrMobTemplate != null && mob.templateId >= 0 && mob.templateId < Mob.arrMobTemplate.length && Mob.arrMobTemplate[mob.templateId] != null && Mob.arrMobTemplate[mob.templateId].name != null) {
            mobName = Mob.arrMobTemplate[mob.templateId].name;
         }

         if (isFocusedMob) {
            mFont.tahoma_7_white.drawString(g, mobName, mob.x, mob.y - mob.w - 5, 2);
         } else {
            mFont.tahoma_7_white.drawString(g, mobName, mob.x, mob.y - mob.w - 5, 2);
         }

         return true;
      } else {
         return true;
      }
   }

   public static boolean paintMagicTreeSimple(MagicTree tree, mGraphics g) {
      if (!enabled) {
         return false;
      } else if (tree != null && tree.a != 0) {
         int height = SmallImage.a[tree.a][4];
         if (Char.myCharz().npcFocus == tree) {
            g.drawRegion(Mob.imgHP, 0, 0, 9, 6, 0, tree.cx, tree.cy - height - 1, 33);
            if (tree.e != null) {
               mFont.tahoma_7b_white.drawString(g, tree.e, tree.cx, tree.cy - height - 20, mFont.CENTER, mFont.tahoma_7_grey);
            }
         } else if (tree.e != null) {
            mFont.tahoma_7b_white.drawString(g, tree.e, tree.cx, tree.cy - height - 17, mFont.CENTER, mFont.tahoma_7_grey);
         }

         return true;
      } else {
         return true;
      }
   }

   public static boolean paintItemMapSimple(ItemMap item, mGraphics g) {
      if (!enabled) {
         return false;
      } else if (item != null && item.template != null) {
         g.drawImage(TileMap.x, item.x + 3, item.y, 33);
         String idText = String.valueOf(item.template.id);
         mFont.tahoma_7b_white.drawString(g, idText, item.x, item.y - 5, mFont.CENTER, mFont.tahoma_7_grey);
         if (Char.myCharz().itemFocus != null && Char.myCharz().itemFocus == item) {
            g.drawRegion(Mob.imgHP, 0, 24, 9, 6, 0, item.x, item.y - 17, 3);
         }

         return true;
      } else {
         return true;
      }
   }

   public static void paintTilemap(mGraphics g) {
      try {
         if (Char.isLoadingMap) {
            return;
         }

         if (TileMap.maps == null || TileMap.tmw <= 0) {
            return;
         }

         g.setColor(0);
         GameScr.paintBgItem(g, 1);
         int itemMapSize = GameScr.vItemMap.size();

         for(int i = 0; i < itemMapSize; ++i) {
            ((ItemMap)GameScr.vItemMap.elementAt(i)).paint(g);
         }

         int tileSize = TileMap.size;
         int mapLength = TileMap.maps.length;

         int num2;
         int m;
         int mapIndex;
         for(num2 = GameScr.gssx; num2 < GameScr.gssxe; ++num2) {
            for(m = GameScr.gssy; m < GameScr.gssye; ++m) {
               mapIndex = m * TileMap.tmw + num2;
               if (mapIndex >= 0 && mapIndex < mapLength && TileMap.maps[mapIndex] != 0 && (!TileMap.tileTypeAt(num2 * 24, (m + 1) * 24, 2) && !TileMap.tileTypeAt(num2 * 24, (m + 2) * 24, 2) || TileMap.tileTypeAt(num2 * 24, m * 24, 2))) {
                  if (num2 > 0) {
                     g.drawRect(num2 * tileSize, m * tileSize + 8 - 12, 24, 24);
                  } else {
                     g.fillRect(num2 * tileSize, m * 8 - 12, 24, 24);
                  }
               }
            }
         }

         if (GameScr.cmx < 24) {
            for(num2 = GameScr.gssy; num2 < GameScr.gssye; ++num2) {
               m = num2 * TileMap.tmw + 1;
               if (m >= 0 && m < mapLength) {
                  mapIndex = TileMap.maps[m] - 1;
                  if (mapIndex != -1) {
                     TileMap.paintTile(g, mapIndex, 0, num2);
                  }
               }
            }
         }

         if (GameScr.cmx > GameScr.cmxLim) {
            num2 = TileMap.tmw - 2;

            for(m = GameScr.gssy; m < GameScr.gssye; ++m) {
               mapIndex = m * TileMap.tmw + num2;
               if (mapIndex >= 0 && mapIndex < mapLength) {
                  int num3 = TileMap.maps[mapIndex] - 1;
                  if (num3 != -1) {
                     TileMap.paintTile(g, num3, num2 + 1, m);
                  }
               }
            }
         }
      } catch (Exception var9) {
         var9.printStackTrace();
      }

   }

   public static boolean ShowHPMP(GameScr gameScr, mGraphics g) {
      if (!enabled) {
         return false;
      } else {
         String hpFormatted = StringUtils.formatNumberWithCommas((long)Char.myCharz().cHP);
         mFont.tahoma_7b_white.drawString(g, hpFormatted, 10, 5, 0, mFont.tahoma_7b_dark);
         String mpFormatted = StringUtils.formatNumberWithCommas((long)Char.myCharz().cMP);
         mFont.tahoma_7b_white.drawString(g, mpFormatted, 10, 18, 0, mFont.tahoma_7b_dark);
         return true;
      }
   }

   public static boolean ImgChat1s(GameScr gameScr, mGraphics g) {
      if (!enabled) {
         return false;
      } else {
         int x = Char.myCharz().cmdMenu.x + GameScr.cmx;
         int y = Char.myCharz().cmdMenu.y + GameScr.cmy;
         int size = 20;
         g.setColor(16753920);
         g.drawRect(x - size / 2, y - size / 2, size, size);
         return true;
      }
   }

   public static boolean ImgChat2s(GameScr gameScr, mGraphics g) {
      if (!enabled) {
         return false;
      } else {
         int x = GameScr.xC + 17;
         int y = GameScr.yC + 17;
         int size = 30;
         g.setColor(16753920);
         g.drawRect(x - size / 2, y - size / 2, size, size);
         return true;
      }
   }

   public static boolean ImgSkill(mGraphics g, int x, int y, boolean isActive) {
      return enabled;
   }

   public void paintInfoOption(mGraphics g, Item item, int x, int y) {
      if (this.getLogicOPT(item)) {
         String optionInfo = this.getOptionInfo(item);
         mFont.tahoma_7_blue.drawString(g, optionInfo, x - mFont.tahoma_7_blue.getWidth(optionInfo), y, 0);
      }

   }

   public String getOptionInfo(Item item) {
      if (item != null && this.getLogicOPT(item) && item.template.type != 5 && (item.template.type <= 5 || item.template.type == 32)) {
         ItemOption[] itemOption = item.itemOption;
         String result = "";
         boolean first = true;

         for(int i = 0; i < itemOption.length; ++i) {
            ItemOption itemOption2 = itemOption[i];
            int id = itemOption2.optionTemplate.id;
            int param = itemOption2.param;
            String optionText = "";
            switch (id) {
               case 50:
                  optionText = param + "%SĐ";
                  break;
               case 77:
                  optionText = param + "%HP";
                  break;
               case 80:
                  optionText = param + "%HP/30s";
                  break;
               case 81:
                  optionText = param + "%KI/30s";
                  break;
               case 94:
                  optionText = param + "%AD";
                  break;
               case 95:
                  optionText = param + "%HM";
                  break;
               case 96:
                  optionText = param + "%HK";
                  break;
               case 97:
                  optionText = param + "%PST";
                  break;
               case 100:
                  optionText = param + "%COIN";
                  break;
               case 101:
                  optionText = param + "%EXP";
                  break;
               case 103:
                  optionText = param + "%KI";
            }

            if (!optionText.equals("")) {
               if (!first) {
                  result = result + ", ";
               }

               result = result + optionText;
               first = false;
            }
         }

         return result;
      } else {
         return "";
      }
   }

   private boolean getLogicOPT(Item item) {
      if (item == null) {
         return false;
      } else if (item.itemOption == null) {
         return false;
      } else {
         ItemOption[] itemOption = item.itemOption;
         int i = 0;

         while(i < itemOption.length) {
            switch (itemOption[i].optionTemplate.id) {
               case 50:
               case 77:
                  return true;
               case 51:
               case 52:
               case 53:
               case 54:
               case 55:
               case 56:
               case 57:
               case 58:
               case 59:
               case 60:
               case 61:
               case 62:
               case 63:
               case 64:
               case 65:
               case 66:
               case 67:
               case 68:
               case 69:
               case 70:
               case 71:
               case 72:
               case 73:
               case 74:
               case 75:
               case 76:
               case 82:
               case 83:
               case 84:
               case 85:
               case 86:
               case 87:
               case 88:
               case 89:
               case 90:
               case 91:
               case 92:
               case 93:
               case 98:
               case 99:
               case 102:
               default:
                  ++i;
                  break;
               case 78:
               case 79:
               case 80:
               case 81:
                  return true;
               case 94:
               case 95:
               case 96:
               case 97:
               case 100:
               case 101:
               case 103:
               case 104:
                  return true;
            }
         }

         return false;
      }
   }

   public static String NameItem(Item item) {
      String itemName = "[" + item.template.id + "] " + item.template.name + " ";
      return itemName;
   }
}
