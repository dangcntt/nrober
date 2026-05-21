package mod.Auto.Modules;

import main.GameCanvas;
import mod.UtilsGame.CollectionsLib;
import mod.UtilsGame.StringUtils;
import mod.Xmap.XmapController;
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

         chatVip = StringUtils.replaceAll(chatVip, "BOSS ", "");
         chatVip = StringUtils.replaceAll(chatVip, " vừa xuất hiện tại ", "|");
         chatVip = StringUtils.replaceAll(chatVip, " appear at ", "|");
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

         for(int i = 0; i < TileMap.mapNames.length; ++i) {
            if (TileMap.mapNames[i] != null && TileMap.mapNames[i].equals(mapName)) {
               return i;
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
               if (!XmapController.isNavigating()) {
                  XmapController.startXmap(selectedBoss.MapId);
               } else {
                  XmapController.finishXmap();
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