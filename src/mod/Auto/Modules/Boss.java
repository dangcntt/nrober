package mod.Auto.Modules;

import main.GameCanvas;
import mod.UtilsGame.CollectionsLib;
import mod.UtilsGame.PathUtils;
import mod.UtilsGame.StringUtils;
import mod.Xmap.XmapController;
import mod.Xmap.XmapUtils;
import nro.Char;
import nro.GameScr;
import nro.TileMap;
import nro.mFont;
import nro.mGraphics;
import mod.UtilsGame.CollectionsLib.ArrayList;

public class Boss {
   public String NameBoss;
   public String MapName;
   public int MapId;
   public long AppearTime;
   public static ArrayList listBosses = new ArrayList();
   public static ArrayList bossNames = new ArrayList();
   public static boolean isShowBoss = true;

   public Boss(String chatVip) {
      try {
         if (StringUtils.isEmpty(chatVip) || StringUtils.isEmpty(chatVip.trim())) {
            throw new IllegalArgumentException("Chat message cannot be null or empty");
         }

         chatVip = chatVip.trim();
         if (chatVip.startsWith("!")) {
            chatVip = chatVip.substring(1).trim();
         }
         chatVip = StringUtils.replaceAll(chatVip, "BOSS ", "");
         chatVip = StringUtils.replaceAll(chatVip, " vừa xuất hiện tại ", "|");
         chatVip = StringUtils.replaceAll(chatVip, " xuất hiện tại ", "|");
         chatVip = StringUtils.replaceAll(chatVip, " appear at ", "|");
         chatVip = StringUtils.replaceAll(chatVip, " khu vực ", "|");
         chatVip = StringUtils.replaceAll(chatVip, " zone ", "|");
         chatVip = StringUtils.replaceAll(chatVip, " zona ", "|");
         String[] array = StringUtils.split(chatVip, '|');
         if (array.length < 2) {
            throw new IllegalArgumentException("Invalid chat format: " + chatVip);
         }

         this.NameBoss = array[0].trim();
         this.MapName = array[1].trim();
         if (StringUtils.isEmpty(this.NameBoss) || StringUtils.isEmpty(this.MapName)) {
            throw new IllegalArgumentException("Boss name or map name cannot be empty");
         }

         this.MapId = this.GetMapID(this.MapName);
         this.AppearTime = System.currentTimeMillis();
      } catch (Exception var3) {
      }

   }

   public int GetMapID(String mapName) {
      try {
         if (mapName == null || TileMap.mapNames == null) {
            return -1;
         }

         String m = mapName.trim();
         String n = this.NameBoss != null ? this.NameBoss.trim() : "";

         if (m.equalsIgnoreCase("Vách núi Aru")) {
            return 42;
         }
         if (m.equalsIgnoreCase("Vách núi Moori")) {
            return 43;
         }
         if (m.equalsIgnoreCase("Rừng đá")) {
            if (n.indexOf("Rambo") >= 0 || n.indexOf("Kuku") >= 0 || n.indexOf("Mập") >= 0
                    || n.indexOf("Nappa") >= 0 || n.indexOf("Fide") >= 0
                    || n.startsWith("Số ") || n.startsWith("Tiểu đội")) {
               return 77;
            }
            return 36;
         }
         if (m.equalsIgnoreCase("Trạm tàu vũ trụ")) {
            if (n.indexOf("Namek") >= 0 || n.startsWith("Số ") || n.startsWith("Tiểu đội")) {
               return 25;
            }
            return 24;
         }
         if (m.equalsIgnoreCase("Thành phố Santa")) {
            return 126;
         }
         if (m.equalsIgnoreCase("Thánh địa Kaio")) {
            return 50;
         }
         if (m.equalsIgnoreCase("Đại hội võ thuật")) {
            return 52;
         }
         if (m.equalsIgnoreCase("Ngũ Hành Sơn")) {
            return 122;
         }

         for (int i = 0; i < TileMap.mapNames.length; ++i) {
            if (TileMap.mapNames[i] != null && TileMap.mapNames[i].equals(m)) {
               return XmapUtils.indexToMapId(i);
            }
         }
         for (int i = 0; i < TileMap.mapNames.length; ++i) {
            if (TileMap.mapNames[i] != null && TileMap.mapNames[i].equalsIgnoreCase(m)) {
               return XmapUtils.indexToMapId(i);
            }
         }
      } catch (Exception var3) {}

      return -1;
   }

   public static void ShowBoss(mGraphics g) {
      if (isShowBoss) {
         try {
            if (listBosses != null) {
               int yPos = 107;
               int rightX = GameCanvas.w - 3;

               for(int i = 0; i < listBosses.size(); ++i) {
                  Boss boss = (Boss)listBosses.get(i);
                  if (GameCanvas.isPointerHoldIn(GameCanvas.w - 21, yPos, 17, 10)) {
                     g.setColor(65280);
                     g.fillRect(GameCanvas.w - 21, yPos, 17, 10);
                  }

                  boss.Paint(g, rightX, yPos, 1);
                  yPos += 10;
               }
            }
         } catch (Exception var5) {}
      }
   }

   public static void updateKey() {
      if (isShowBoss) {
         Char c = Char.myCharz();
         if (c == null) {
            return;
         }

         int yPos = 107;

         for(int i = 0; i < listBosses.size(); ++i) {
            if (GameCanvas.isPointerHoldIn(GameCanvas.w - 21, yPos, 17, 10) && GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
               Boss selectedBoss = (Boss)listBosses.get(i);
               if (selectedBoss != null) {
                  if (selectedBoss.MapId < 0 && selectedBoss.MapName != null) {
                     selectedBoss.MapId = selectedBoss.GetMapID(selectedBoss.MapName);
                  }
                  if (selectedBoss.MapId >= 0 && TileMap.mapID != selectedBoss.MapId) {
                     if (XmapController.isNavigating()) {
                        XmapController.finishXmap();
                     }
                     XmapController.startXmap(selectedBoss.MapId);
                     GameScr.info1.addInfo("Đang đi tới " + selectedBoss.NameBoss + " (" + selectedBoss.MapName + ")", 0);
                  } else if (TileMap.mapID == selectedBoss.MapId) {
                     boolean found = false;
                     if (GameScr.vCharInMap != null) {
                        for (int j = 0; j < GameScr.vCharInMap.size(); ++j) {
                           Object charObj = GameScr.vCharInMap.elementAt(j);
                           if (charObj instanceof Char) {
                              Char ch = (Char)charObj;
                              if (ch.cName != null && ch.cName.equals(selectedBoss.NameBoss)) {
                                 c.npcFocus = null;
                                 c.itemFocus = null;
                                 c.mobFocus = null;
                                 c.charFocus = ch;
                                 PathUtils.teleportTo(ch.cx, ch.cy);
                                 GameScr.info1.addInfo("Đã dịch chuyển tới " + selectedBoss.NameBoss, 0);
                                 found = true;
                                 break;
                              }
                           }
                        }
                     }
                     if (!found) {
                        GameScr.info1.addInfo("Boss không có trong khu hiện tại!", 0);
                     }
                  } else {
                     GameScr.info1.addInfo("Chưa xác định được ID map của " + selectedBoss.NameBoss + "!", 0);
                  }
               }

               Char.myCharz().currentMovePoint = null;
               GameCanvas.clearAllPointerEvent();
               return;
            }

            yPos += 10;
         }
      }
   }

   public void Paint(mGraphics g, int x, int y, int align) {
      if (isShowBoss) {
         try {
            if (g == null) {
               return;
            }

            long elapsedSeconds = (System.currentTimeMillis() - this.AppearTime) / 1000L;
            int num = (int)elapsedSeconds;
            mFont currentFont = mFont.tahoma_7_yellow;
            if (TileMap.mapID == this.MapId) {
               currentFont = mFont.tahoma_7_red;
               if (GameScr.vCharInMap != null) {
                  for(int i = 0; i < GameScr.vCharInMap.size(); ++i) {
                     try {
                        Object charObj = GameScr.vCharInMap.elementAt(i);
                        if (charObj instanceof Char) {
                           Char character = (Char)charObj;
                           if (character.cName != null && character.cName.equals(this.NameBoss)) {
                              currentFont = mFont.tahoma_7_red;
                              break;
                           }
                        }
                     } catch (Exception var12) {}
                  }
               }
            }

            String displayTime;
            if (num < 60) {
               displayTime = num + "s [Go]";
            } else {
               long minutes = elapsedSeconds / 60L;
               displayTime = minutes + "ph [Go]";
            }

            StringBuilder sb = new StringBuilder();
            sb.append(this.NameBoss).append(" - ").append(this.MapName).append(" - ").append(displayTime);
            String displayText = sb.toString();
            if (currentFont != null) {
               currentFont.drawString(g, displayText, x, y, align, mFont.tahoma_7);
            }
         } catch (Exception var13) {}
      }
   }

   public static boolean checkBoss(String name) {
      if (bossNames.size() > 0 && name != null) {
         String lowerName = name.toLowerCase();

         for(int i = 0; i < bossNames.size(); ++i) {
            String bossName = (String)bossNames.get(i);
            if (!StringUtils.isEmpty(bossName) && StringUtils.contains(lowerName, bossName.toLowerCase())) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }
}