package mod.Auto.Modules;

import main.GameCanvas;
import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Components.PanelItem;
import mod.UI.Components.SButton;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.GameUtils;
import mod.UtilsGame.Hotkeys;
import mod.UtilsGame.PathUtils;
import mod.Xmap.XmapController;
import mod.Xmap.XmapUtils;
import nro.Char;
import nro.ChatTextField;
import nro.GameScr;
import nro.IActionListener;
import nro.IChatable;
import nro.Item;
import nro.ItemMap;
import nro.Mob;
import nro.MyVector;
import nro.NinjaUtil;
import nro.Service;
import nro.SmallImage;
import nro.SoundMn;
import nro.TileMap;
import nro.mFont;
import nro.mGraphics;
import nro.mSystem;

public class MainMod extends AutoModule implements IActionListener, IChatable {
   private static KeyCapCha setup;
   private static MainMod instance;
   public boolean khoa = false;
   private AutoTimerService timerService = new AutoTimerService();
   public int x = 0;
   public int y = 0;
   private int frameCount = 0;
   private long lastTime = 1000L;
   private int fps = 0;
   private int graphics;
   public int GAME_SPEED = 20;
   public int moveSpeed = 5;
   public boolean isFocus;
   public MyVector listCharsInMap = new MyVector("");
   public boolean isShowCharsInMap = false;
   private boolean isShowSKH = false;
   public boolean isLock = false;
   private Char lockedChar = null;
   private Mob lockedMob = null;
   public int flareTime = 0;
   public boolean ttdt;
   public boolean ttsp;
   public boolean xoaNguoiChoi = false;
   public boolean isKILL;
   public int kill = 500;
   private long lastTuSat = 0L;
   public static String API_URL;
   private static final long TU_SAT_FLAG_DELAY = 1100L;
   private static long startTime = mSystem.currentTimeMillis();

   public static MainMod getInstance() {
      if (instance == null) {
         instance = new MainMod();
      }

      return instance;
   }

   public static MainMod gI() {
      return getInstance();
   }

   private MainMod() {
      setup = new KeyCapCha();
   }

   protected void onInit() {
      this.loadConfig();
      GameScr.info1.addInfo("Xin chào!", 0);
      this.timerService.addTask(new AutoTimerService.Task(100L) {
         protected void execute() {
            if (MainMod.this.xoaNguoiChoi) {
               MainMod.this.XoaNguoi();
            }

         }
      });
      this.timerService.addTask(new AutoTimerService.Task(0L) {
         protected void execute() {
            if (MainMod.this.isKILL) {
               MainMod.this.handleTuSat();
            }

         }
      });
      this.timerService.addTask(new AutoTimerService.Task(100L) {
         protected void execute() {
            if (MainMod.this.isShowCharsInMap) {
               MainMod.this.updateCharsList();
            }

         }
      });
      this.timerService.addTask(new AutoTimerService.Task(1000L) {
         protected void execute() {
            if (MainMod.this.isLock) {
               MainMod.this.Focus();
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
      Char c = Char.myCharz();
      if (c != null) {
         this.timerService.update();
         this.updateGlobalMods();
         c.cspeed = this.moveSpeed;
      }
   }

   protected void onAutoStart() {}

   protected void onAutoStop() {}

   private void updateCharsList() {
      if (GameScr.vCharInMap != null) {
         this.listCharsInMap.removeAllElements();

         for(int i = 0; i < GameScr.vCharInMap.size(); ++i) {
            Char character = (Char)GameScr.vCharInMap.elementAt(i);
            if (character.cName != null && !character.cName.equals("") && !character.isPet && !character.isMiniPet && !character.cName.startsWith("#") && !character.cName.startsWith("$") && !character.cName.equals("Trọng tài")) {
               this.listCharsInMap.addElement(character);
            }
         }
      }
   }

   private void handleTuSat() {
      Char c = Char.myCharz();
      if (c != null) {
         long now = System.currentTimeMillis();
         if (c.cFlag == 0) {
            if (now - this.lastTuSat > 1100L) {
               Service.gI().getFlag((byte)1, (byte)8);
               this.lastTuSat = now;
            }

         } else if (c.cHP > 0 && !c.meDead) {
            if (now - this.lastTuSat > (long)this.kill) {
               MyVector v = new MyVector("");
               v.addElement(c);
               Service.gI().sendPlayerAttack(new MyVector(""), v, -1);
               this.lastTuSat = now;
            }
         } else {
            this.isKILL = false;
            GameScr.info1.addInfo("Tự sát đã tự tắt khi kiệt sức!", 0);
         }
      }
   }

   public void updateGlobalMods() {
      this.CalculateFPS();
   }

   public void paint(mGraphics g) {
      try {
         Char c = Char.myCharz();
         if (c == null) {
            return;
         }

         int currentFPS = this.CalculateFPS();
         mFont.tahoma_7_yellow.drawString(g, "" + currentFPS, 0, 0, 0, mFont.tahoma_7);
         Cpu.gI().FixLag(g);
         AutoPick.gI().paint(g);
         int menuButtonX;
         int menuButtonY;
         if (this.isFocus) {
            --this.flareTime;
            if (this.flareTime <= 0) {
               this.isFocus = false;
            }

            menuButtonX = GameCanvas.w - GameScr.imgMenu.getWidth() - 10;
            menuButtonY = GameCanvas.h / 2 + 25;
            g.drawImage(ItemMap.imageFlare, menuButtonX - 10, menuButtonY - 10, 0);
         }

         Boss.ShowBoss(g);
         if (!Cpu.isLag && TileMap.mapID >= 0) {
            String mapInfo = "[" + TileMap.mapID + "] " + XmapUtils.getMapNameById(TileMap.mapID) + " [K" + TileMap.zoneID + "]";
            mFont.tahoma_7b_white.drawString(g, mapInfo, 10, 80, 0, mFont.tahoma_7b_dark);
            long currentTime = mSystem.currentTimeMillis();
            long hours = (currentTime / 1000L / 60L / 60L + 7L) % 24L;
            long minutes = currentTime / 1000L / 60L % 60L;
            String timeNow = String.format("%02d:%02d", hours, minutes);
            long uptimeMinutes = (currentTime - startTime) / 1000L / 60L;
            long upHours = uptimeMinutes / 60L;
            long upMins = uptimeMinutes % 60L;
            String uptime = upHours + "h" + upMins + "m";
            String timeInfo = "Time: " + timeNow + " Up: " + uptime;
            mFont.tahoma_7_white.drawString(g, timeInfo, 10, 90, 0, mFont.tahoma_7);
            long freeMemoryMB = Runtime.getRuntime().freeMemory() / 1024L / 1024L;
            long totalMemoryMB = Runtime.getRuntime().totalMemory() / 1024L / 1024L;
            long usedMemoryMB = totalMemoryMB - freeMemoryMB;
            String positionAndRam = "X: " + c.cx + " - Y: " + c.cy + " Ram: " + usedMemoryMB + "Mb";
            mFont.tahoma_7_white.drawString(g, positionAndRam, 10, 100, 0, mFont.tahoma_7);
         }

         if (this.isShowCharsInMap) {
            this.paintListCharsInMap(g);
         }

         if (this.isLock && (this.lockedChar != null || this.lockedMob != null)) {
            g.setColor(16711680);
            if (this.lockedChar != null) {
               g.drawLine(Char.myCharz().cx - GameScr.cmx, Char.myCharz().cy - GameScr.cmy, this.lockedChar.cx - GameScr.cmx, this.lockedChar.cy - GameScr.cmy);
            } else if (this.lockedMob != null) {
               g.drawLine(Char.myCharz().cx - GameScr.cmx, Char.myCharz().cy - GameScr.cmy, this.lockedMob.x - GameScr.cmx, this.lockedMob.y - GameScr.cmy);
            }
         }

         if (!GameCanvas.menu.showMenu && !ChatTextField.gI().isShow && !GameCanvas.panel.isShow) {
            if (!Char.myCharz().meDead && GameScr.isPaintRada == 1 && Char.myCharz().taskMaint.taskId > 1) {
               SButton.PaintButton(g);
            }

            menuButtonX = GameCanvas.w - GameScr.imgMenu.getWidth();
            menuButtonY = GameCanvas.h - 125;
            g.drawRegion(GameScr.imgMenu, 0, 0, GameScr.imgMenu.getWidth(), GameScr.imgMenu.getHeight(), 2, menuButtonX, menuButtonY, 0);
            boolean isPressed = GameCanvas.isPointerHoldIn(menuButtonX, menuButtonY, GameScr.imgMenu.getWidth(), GameScr.imgMenu.getHeight()) && GameCanvas.isPointerDown;
            if (isPressed) {
               g.drawImage(ItemMap.imageFlare, menuButtonX - 5, menuButtonY, 0);
            }
         }

         Char charFocus = Char.myCharz().charFocus;
         if (charFocus != null && !charFocus.isPet && !charFocus.isMiniPet && charFocus.cName != null && !charFocus.cName.equals("") && !charFocus.cName.startsWith("#") && !charFocus.cName.startsWith("$") && !charFocus.cName.equals("Trọng tài")) {
            this.paintCharInfo(g, charFocus);
         }

         if (this.ttdt || this.ttsp) {
            this.paintPlayerInfo(g);
         }

         if (this.isShowSKH && !this.ttdt && !this.ttsp) {
            this.paintSKHInfo(g);
         }
      } catch (Exception var20) {}
   }

   private void paintPlayerInfo(mGraphics g) {
      int startY = 160;
      int offsetX = 10;
      int lineStep = 10;

      if (this.ttsp) {
         int x = 10;
         paintCharacterInfo(g, Char.myCharz(), "-- SƯ PHỤ --", x + offsetX, startY, lineStep, true);
      }

      if (this.ttdt) {
         if (GameCanvas.gameTick % 15 == 0) {
            Service.gI().petInfo();
         }

         int x = (this.ttsp) ? 125 : 10;
         paintCharacterInfo(g, Char.myPetz(), "-- ĐỆ TỬ --", x + offsetX, startY, lineStep, false);
      }
   }

   private void paintCharacterInfo(mGraphics g, Char player, String title, int x, int startY, int lineStep, boolean showGold) {
      int y = startY;

      mFont.tahoma_7b_red.drawString(g, title, x, y, 0, mFont.tahoma_7b_dark);
      y += lineStep;

      drawInfoLine(g, "SM: " + NinjaUtil.getMoneys(player.cPower), x, y);
      y += lineStep;
      drawInfoLine(g, "TN: " + NinjaUtil.getMoneys(player.cTiemNang), x, y);
      y += lineStep;

      int hpPercent = calculatePercentage(player.cHP, player.cHPFull);
      drawInfoLine(g, "HP: " + NinjaUtil.getMoneys((long)player.cHP) + "(" + hpPercent + "%)", x, y);
      y += lineStep;

      int mpPercent = calculatePercentage(player.cMP, player.cMPFull);
      drawInfoLine(g, "KI: " + NinjaUtil.getMoneys((long)player.cMP) + "(" + mpPercent + "%)", x, y);
      y += lineStep;

      drawInfoLine(g, "SD: " + NinjaUtil.getMoneys((long)player.cDamFull), x, y);
      y += lineStep;

      if (showGold) {
         drawInfoLine(g, "Vàng: " + NinjaUtil.getMoneys(player.gold), x, y);
         y += lineStep;
         if (AutoTrain.gI().isTrain) {
            drawGoldTrainInfo(g, x, y);
         }
      } else {
         drawInfoLine(g, "Giáp: " + NinjaUtil.getMoneys((long)player.cDefull), x, y);
      }
   }

   private void drawInfoLine(mGraphics g, String text, int x, int y) {
      mFont.tahoma_7_white.drawString(g, text, x, y, 0, mFont.tahoma_7);
   }

   private void drawGoldTrainInfo(mGraphics g, int x, int y) {
      long goldEarned = AutoTrain.gI().getGoldEarned();
      long durationMs = AutoTrain.gI().getTrainDuration();
      long goldPerHour = (durationMs > 0) ? (goldEarned * 3600000L) / durationMs : 0;

      String rateText = formatGoldRate(goldPerHour);
      String text = "GoldTrain: +" + NinjaUtil.getMoneys(goldEarned) + "  " + rateText;

      drawInfoLine(g, text, x, y);
   }

   private String formatGoldRate(long goldPerHour) {
      if (goldPerHour >= 1000000) {
         return (goldPerHour / 1000000) + "M/h";
      } else {
         return (goldPerHour / 1000) + "K/h";
      }
   }

   private void paintSKHInfo(mGraphics g) {
      Char c = Char.myCharz();
      if (c != null) {
         if (c.arrItemBag != null && c.arrItemBox != null && c.arrItemBody != null) {
            int startX = 10;
            int startY = 135;
            int lineHeight = 10;
            int[] set1 = new int[5];
            int[] set2 = new int[5];
            int[] set3 = new int[5];
            int[] set4 = new int[5];
            int[] set5 = new int[5];
            demItems(Char.myCharz().arrItemBag, set1, set2, set3, set4, set5);
            demItems(Char.myCharz().arrItemBox, set1, set2, set3, set4, set5);
            demItems(Char.myCharz().arrItemBody, set1, set2, set3, set4, set5);
            mFont.tahoma_7b_red.drawString(g, "-- THÔNG TIN SKH --", startX, startY, 0, mFont.tahoma_7b_dark);
            int currentY = startY + lineHeight + 2;
            if (Char.myCharz().getGender().equals("TĐ")) {
               mFont.tahoma_7_white.drawString(g, "Songoku: [" + set1[0] + ", " + set1[1] + ", " + set1[2] + ", " + set1[3] + ", " + set1[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Kaioken: [" + set2[0] + ", " + set2[1] + ", " + set2[2] + ", " + set2[3] + ", " + set2[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Tenshinhan: [" + set3[0] + ", " + set3[1] + ", " + set3[2] + ", " + set3[3] + ", " + set3[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Gohan: [" + set4[0] + ", " + set4[1] + ", " + set4[2] + ", " + set4[3] + ", " + set4[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Kirin: [" + set5[0] + ", " + set5[1] + ", " + set5[2] + ", " + set5[3] + ", " + set5[4] + "]", startX, currentY, 0, mFont.tahoma_7);
            } else if (Char.myCharz().getGender().equals("XD")) {
               mFont.tahoma_7_white.drawString(g, "Kakalot: [" + set1[0] + ", " + set1[1] + ", " + set1[2] + ", " + set1[3] + ", " + set1[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Ca Đíc: [" + set2[0] + ", " + set2[1] + ", " + set2[2] + ", " + set2[3] + ", " + set2[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Cađic M: [" + set3[0] + ", " + set3[1] + ", " + set3[2] + ", " + set3[3] + ", " + set3[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Gohan: [" + set4[0] + ", " + set4[1] + ", " + set4[2] + ", " + set4[3] + ", " + set4[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Nappa: [" + set5[0] + ", " + set5[1] + ", " + set5[2] + ", " + set5[3] + ", " + set5[4] + "]", startX, currentY, 0, mFont.tahoma_7);
            } else {
               mFont.tahoma_7_white.drawString(g, "Picolo: [" + set1[0] + ", " + set1[1] + ", " + set1[2] + ", " + set1[3] + ", " + set1[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Daimao: [" + set2[0] + ", " + set2[1] + ", " + set2[2] + ", " + set2[3] + ", " + set2[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Ốc tiêu: [" + set3[0] + ", " + set3[1] + ", " + set3[2] + ", " + set3[3] + ", " + set3[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Gohan: [" + set4[0] + ", " + set4[1] + ", " + set4[2] + ", " + set4[3] + ", " + set4[4] + "]", startX, currentY, 0, mFont.tahoma_7);
               currentY += lineHeight;
               mFont.tahoma_7_white.drawString(g, "Nail: [" + set5[0] + ", " + set5[1] + ", " + set5[2] + ", " + set5[3] + ", " + set5[4] + "]", startX, currentY, 0, mFont.tahoma_7);
            }
         }
      }
   }

   private static void demItems(Item[] items, int[] set1, int[] set2, int[] set3, int[] set4, int[] set5) {
      int i;
      Item item2;
      if (Char.myCharz().getGender().equals("TĐ")) {
         for(i = 0; i < items.length; ++i) {
            item2 = items[i];

            try {
               if (item2 != null && item2.itemOption[1] != null && item2.itemOption[2] != null && item2.template.type <= 4) {
                  if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Sôngôku") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Sôngôku")) {
                     if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Thần Vũ Trụ") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Thần Vũ Trụ")) {
                        if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Thên") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Thên")) {
                           if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Gohan") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Gohan")) {
                              if (item2.itemOption[1].optionTemplate.name.startsWith("Set Kirin") || item2.itemOption[2].optionTemplate.name.startsWith("Set Kirin")) {
                                 tangCount(set5, item2);
                              }
                           } else {
                              tangCount(set4, item2);
                           }
                        } else {
                           tangCount(set3, item2);
                        }
                     } else {
                        tangCount(set2, item2);
                     }
                  } else {
                     tangCount(set1, item2);
                  }
               }
            } catch (Exception var11) {}
         }
      } else if (Char.myCharz().getGender().equals("XD")) {
         for(i = 0; i < items.length; ++i) {
            item2 = items[i];

            try {
               if (item2 != null && item2.itemOption[1] != null && item2.itemOption[2] != null && item2.template.type <= 4) {
                  if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Kakarot") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Kakarot")) {
                     if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Ca Đíc") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Ca Đíc")) {
                        if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Cađic M") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Cađic M")) {
                           if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Gohan") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Gohan")) {
                              if (item2.itemOption[1].optionTemplate.name.startsWith("Set Nappa") || item2.itemOption[2].optionTemplate.name.startsWith("Set Nappa")) {
                                 tangCount(set5, item2);
                              }
                           } else {
                              tangCount(set4, item2);
                           }
                        } else {
                           tangCount(set3, item2);
                        }
                     } else {
                        tangCount(set2, item2);
                     }
                  } else {
                     tangCount(set1, item2);
                  }
               }
            } catch (Exception var10) {}
         }
      } else {
         for(i = 0; i < items.length; ++i) {
            item2 = items[i];

            try {
               if (item2 != null && item2.itemOption[1] != null && item2.itemOption[2] != null && item2.template.type <= 4) {
                  if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Picolo") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Picolo")) {
                     if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Pikkoro Daimao") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Pikkoro Daimao")) {
                        if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Ốc tiêu") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Ốc tiêu")) {
                           if (!item2.itemOption[1].optionTemplate.name.startsWith("Set Gohan") && !item2.itemOption[2].optionTemplate.name.startsWith("Set Gohan")) {
                              if (item2.itemOption[1].optionTemplate.name.startsWith("Set Nail chiến binh") || item2.itemOption[2].optionTemplate.name.startsWith("Nail chiến binh")) {
                                 tangCount(set5, item2);
                              }
                           } else {
                              tangCount(set4, item2);
                           }
                        } else {
                           tangCount(set3, item2);
                        }
                     } else {
                        tangCount(set2, item2);
                     }
                  } else {
                     tangCount(set1, item2);
                  }
               }
            } catch (Exception var9) {}
         }
      }
   }

   private static void tangCount(int[] array, Item item) {
      ++array[item.template.type];
   }

   private int calculatePercentage(int current, int max) {
      return max == 0 ? 0 : current * 100 / max;
   }

   public int CalculateFPS() {
      ++this.frameCount;
      long currentTime = mSystem.currentTimeMillis();
      long deltaTime = currentTime - this.lastTime;
      if (deltaTime >= 500L) {
         this.fps = (int)((double)this.frameCount * 1000.0 / (double)deltaTime + 0.5);
         this.frameCount = 0;
         this.lastTime = currentTime;
      }

      return this.fps;
   }

   private void paintCharInfo(mGraphics g, Char ch) {
      if (this.isShowCharsInMap) {
         String hpText = ch.cName + " [" + NinjaUtil.getMoneys((long)ch.cHP) + "/" + NinjaUtil.getMoneys((long)ch.cHPFull) + "]";
         mFont.tahoma_7_red.drawString(g, hpText, GameCanvas.w / 2, 43, 2, mFont.tahoma_7);
         int yPos = 60;
         int lineHeight = 10;
         if (ch.isFreez) {
            mFont.tahoma_7_red.drawString(g, "Bị TDHS: " + ch.freezSeconds + " giây", GameCanvas.w / 2, yPos, 2, mFont.tahoma_7);
            yPos += lineHeight;
         }

         if (ch.statusMe == 3) {
            mFont.tahoma_7_red.drawString(g, "Đang kinh công", GameCanvas.w / 2, yPos, 2, mFont.tahoma_7);
            yPos += lineHeight;
         }

         if (ch.protectEff) {
            mFont.tahoma_7_red.drawString(g, "Đang khiên năng lượng", GameCanvas.w / 2, yPos, 2, mFont.tahoma_7);
            yPos += lineHeight;
         }

         if (ch.isMonkey == 1) {
            mFont.tahoma_7_red.drawString(g, "Đang biến khỉ", GameCanvas.w / 2, yPos, 2, mFont.tahoma_7);
            yPos += lineHeight;
         }

         if (ch.sleepEff) {
            mFont.tahoma_7_red.drawString(g, "Bị thôi miên", GameCanvas.w / 2, yPos, 2, mFont.tahoma_7);
            yPos += lineHeight;
         }

         if (ch.holdEffID != 0) {
            mFont.tahoma_7_red.drawString(g, "Bị trói", GameCanvas.w / 2, yPos, 2, mFont.tahoma_7);
            yPos += lineHeight;
         }

         if (ch.blindEff) {
            mFont.tahoma_7_red.drawString(g, "Bị choáng", GameCanvas.w / 2, yPos, 2, mFont.tahoma_7);
            int var10000 = yPos + lineHeight;
         }

      }
   }

   public void paintPKFlagInText(mGraphics g, Char newchar, int yStart, int index) {
      if (newchar.cFlag != 0 && newchar.cFlag != -1) {
         int flagX = GameCanvas.w - 21;
         SmallImage.drawSmallImage(g, newchar.flagImage, flagX, yStart, 0, 0);
      }
   }

   public boolean keyboard(int keycode) {
      if (GameCanvas.keyAsciiPress == Hotkeys.gI().A) {
         AutoSkill.gI().isAutoSendAttack = !AutoSkill.gI().isAutoSendAttack;
         GameScr.info1.addInfo("Tự Đánh: " + (AutoSkill.gI().isAutoSendAttack ? "Bật" : "Tắt"), 0);
         return true;
      } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().J) {
         XmapUtils.loadMapLeft();
         return true;
      } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().L) {
         XmapUtils.loadMapRight();
         return true;
      } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().K) {
         XmapUtils.loadMapCenter();
         return true;
      } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().X) {
         this.ShowMain();
         GameCanvas.panel.show();
         return true;
      } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().M) {
         Service.gI().openUIZone();
         return true;
      } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().T) {
         GameUtils.useItem(521);
         return true;
      } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().O) {
         GameCanvas.panel.setTypeMain();
         GameCanvas.panel.show();
         return true;
      } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().Z) {
         if (Char.myCharz().cFlag == 0) {
            Service.gI().getFlag((byte)1, (byte)8);
            GameScr.info1.addInfo("Đã gửi yêu cầu bật cờ đen", 0);
         } else {
            Service.gI().getFlag((byte)1, (byte)0);
            GameScr.info1.addInfo("Đã gửi yêu cầu tắt cờ", 0);
         }

         return true;
      } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().I) {
         gI().toggleLock();
         return true;
      } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().G) {
         if (Char.myCharz().charFocus == null) {
            GameScr.info1.addInfo("Vui Lòng Chọn Mục Tiêu!", 0);
         } else {
            Service.gI().giaodich((byte)0, Char.myCharz().charFocus.charID, (byte)-1, -1);
            GameScr.info1.addInfo("Đã Gửi Lời Mời Giao Dịch Đến: " + Char.myCharz().charFocus.cName, 0);
         }

         return true;
      } else {
         byte index;
         if (GameCanvas.keyAsciiPress == Hotkeys.gI().F) {
            index = GameUtils.getIndexItemBag(new short[]{1884, 921, 454});
            if (index == -1) {
               GameScr.info1.addInfo("Không tìm thấy bông tai", 0);
            } else {
               Service.gI().useItem((byte)0, (byte)1, index, (short)-1);
            }

            return true;
         } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().B) {
            Service.gI().friend((byte)0, -1);
            return true;
         } else if (GameCanvas.keyAsciiPress == Hotkeys.gI().C) {
            index = GameUtils.getIndexItemBag(new short[]{194, 193});
            if (index == -1) {
               GameScr.info1.addInfo("Không tìm thấy capsule", 0);
            } else {
               Service.gI().useItem((byte)0, (byte)1, index, (short)-1);
            }

            return true;
         } else {
            return true;
         }
      }
   }

   public void updateKeyTo() {
      if (this.isShowCharsInMap) {
         int yStart = 150;
         int widthRect = 157;
         int heightRect = 9;
         int xPos = GameCanvas.w - widthRect;
         int size = this.listCharsInMap.size();

         for(int i = 0; i < size; ++i) {
            Char selectedChar = (Char)this.listCharsInMap.elementAt(i);
            if (selectedChar != null) {
               if (GameCanvas.isPointerHoldIn(xPos, yStart + 2, widthRect - 5, heightRect)) {
                  Char myChar = Char.myCharz();
                  if (myChar.charFocus != null && myChar.charFocus == selectedChar) {
                     PathUtils.teleportTo(selectedChar.cx, selectedChar.cy);
                     myChar.currentMovePoint = null;
                  } else {
                     myChar.mobFocus = null;
                     myChar.npcFocus = null;
                     myChar.itemFocus = null;
                     myChar.charFocus = selectedChar;
                  }

                  SoundMn.gI();
                  GameCanvas.clearAllPointerEvent();
                  break;
               }

               yStart += heightRect + 2;
            }
         }
      }
   }

   public void paintListCharsInMap(mGraphics g) {
      if (this.isShowCharsInMap) {
         int yStart = 150;
         int heightRect = 9;
         int rightX = GameCanvas.w - 5;
         int size = this.listCharsInMap.size();
         Char myChar = Char.myCharz();
         Char focusChar = myChar.charFocus;
         int myCx = myChar.cx - GameScr.cmx;
         int myCy = myChar.cy - GameScr.cmy;
         boolean isInNRD = GameUtils.isInNRDMap();

         for(int i = 0; i < size; ++i) {
            Char ch = (Char)this.listCharsInMap.elementAt(i);
            if (ch != null && ch.cName != null && !ch.cName.equals("") && !ch.isPet && !ch.isMiniPet && !ch.cName.startsWith("#") && !ch.cName.startsWith("$") && !ch.cName.equals("Trọng tài")) {
               boolean isBoss = GameUtils.isBoss(ch);
               boolean hasFlag = ch.cFlag != 0 && ch.cFlag != -1;
               StringBuffer sb = new StringBuffer();
               sb.append(i + 1).append(". ").append(ch.cName).append(" [").append(NinjaUtil.getMoneys((long)ch.cHP));
               if (!isBoss) {
                  sb.append(" - ").append(ch.getGender());
               }

               if (hasFlag) {
                  sb.append("     ");
               }

               sb.append("]");
               String displayText = sb.toString();
               int chCx = ch.cx - GameScr.cmx;
               int chCy = ch.cy - GameScr.cmy;
               if (focusChar != null && focusChar.cName.equals(ch.cName)) {
                  g.setColor(14155776);
                  g.drawLine(myCx, myCy, chCx, chCy);
                  mFont.tahoma_7_red.drawString(g, displayText, rightX, yStart, 1, mFont.tahoma_7);
                  if (hasFlag) {
                     this.paintPKFlagInText(g, ch, yStart, i);
                  }
               } else if (isBoss) {
                  g.setColor(16383818);
                  g.drawLine(myCx, myCy, chCx, chCy);
                  mFont.tahoma_7_yellow.drawString(g, displayText, rightX, yStart, 1, mFont.tahoma_7);
                  if (hasFlag) {
                     this.paintPKFlagInText(g, ch, yStart, i);
                  }
               } else if (ch.cHPFull > 100000000 && ch.cHP > 0 && isInNRD) {
                  mFont.tahoma_7_red.drawString(g, displayText, rightX, yStart, 1);
                  if (hasFlag) {
                     this.paintPKFlagInText(g, ch, yStart, i);
                  }
               } else {
                  mFont.tahoma_7_white.drawString(g, displayText, rightX, yStart, 1, mFont.tahoma_7);
                  if (hasFlag) {
                     this.paintPKFlagInText(g, ch, yStart, i);
                  }
               }

               yStart += heightRect + 2;
            }
         }
      }
   }

   public void toggleLock() {
      if (!GraphicsReducer.isOn()) {
         if (Char.myCharz().charFocus != null || Char.myCharz().mobFocus != null) {
            this.isLock = !this.isLock;
            if (this.isLock) {
               this.lockedChar = Char.myCharz().charFocus;
               this.lockedMob = Char.myCharz().mobFocus;
               GameScr.info1.addInfo("Khóa mục tiêu: Bật", 0);
            } else {
               this.lockedChar = null;
               this.lockedMob = null;
               Char.myCharz().charFocus = null;
               Char.myCharz().mobFocus = null;
               Char.myCharz().npcFocus = null;
               Char.myCharz().itemFocus = null;
               GameScr.info1.addInfo("Khóa mục tiêu: Tắt", 0);
            }
         }

      }
   }

   private void Focus() {
      if (this.isLock) {
         Char c = Char.myCharz();
         if (c != null) {
            boolean found;
            int i;
            if (this.lockedChar != null) {
               found = false;

               for(i = 0; i < GameScr.vCharInMap.size(); ++i) {
                  Char ch = (Char)GameScr.vCharInMap.elementAt(i);
                  if (ch == this.lockedChar && ch.cHP > 0 && !ch.meDead) {
                     found = true;
                     break;
                  }
               }

               if (found) {
                  Char.myCharz().charFocus = this.lockedChar;
                  Char.myCharz().mobFocus = null;
                  Char.myCharz().npcFocus = null;
                  Char.myCharz().itemFocus = null;
                  return;
               }
            }

            if (this.lockedMob != null) {
               found = false;

               for(i = 0; i < GameScr.vMob.size(); ++i) {
                  Mob mob = (Mob)GameScr.vMob.elementAt(i);
                  if (mob == this.lockedMob && mob.hp > 0) {
                     found = true;
                     break;
                  }
               }

               if (found) {
                  Char.myCharz().mobFocus = this.lockedMob;
                  Char.myCharz().charFocus = null;
                  Char.myCharz().npcFocus = null;
                  Char.myCharz().itemFocus = null;
                  return;
               }
            }

            this.isLock = false;
            this.lockedChar = null;
            this.lockedMob = null;
            GameScr.info1.addInfo("Khóa mục tiêu: Tắt", 0);
         }
      }
   }

   public void onUpdateKeyGameScr() {
      SButton.updateTouchButton();
      int menuButtonX = GameCanvas.w - GameScr.imgMenu.getWidth();
      int menuButtonY = GameCanvas.h - 125;
      if (GameCanvas.isPointerHoldIn(menuButtonX, menuButtonY, GameScr.imgMenu.getWidth(), GameScr.imgMenu.getHeight()) && GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
         this.ShowMain();
         GameCanvas.panel.show();
         GameCanvas.clearAllPointerEvent();
      }
   }

   private void XoaNguoi() {
      if (GameScr.vCharInMap != null) {
         for(int i = GameScr.vCharInMap.size() - 1; i >= 0; --i) {
            Object charObj = GameScr.vCharInMap.elementAt(i);
            if (charObj instanceof Char) {
               Char character = (Char)charObj;
               if (character != null && character != Char.myCharz() && character.charID != Char.myCharz().charID * -1 && character.bag != 31) {
                  boolean shouldRemove = false;
                  if (Boss.bossNames.size() > 0) {
                     shouldRemove = !Boss.checkBoss(character.cName);
                  } else if (character.cTypePk != 5) {
                     shouldRemove = true;
                  }

                  if (shouldRemove) {
                     GameScr.vCharInMap.removeElementAt(i);
                  }
               }
            }
         }
      }
   }

   public void ShowMain() {
      SettingPanel.getInstance().create()
              .title("Main Mod").addAction("Dịch chuyển", "", 1, null)
              .addAction("Boss", "", 2, null)
              .addAction("Kết nối lại", AutoLogin.gI().isLogin ? "Bật" : "Tắt", 11, null)
              .addAction("Goback", Goback.gI().isEnabled() ? "Bật" : "Tắt", 12, null)
              .addAction("Kỹ năng", "", 3, null)
              .addAction("Đậu thần", "", 4, null)
              .addAction("Tự nhặt", "", 5, null)
              .addAction("Tàn sát", "", 6, null)
              .addAction("Chat", "", 7, null)
              .addAction("Tiềm năng", "", 8, null)
              .addAction("Cài đặt", "", 9, null)
              .addAction("Thêm", "", 10, null)
              .listener(this).show();
   }

   public void ShowAuto() {
      SettingPanel.getInstance().create()
              .title("Menu Pro")
              .addAction("Login", "", 20, null)
              .addAction("Up đệ", "", 21, null)
              .addAction("Tự sát", "", 22, null)
              .addAction("Auto item", "", 23, null)
              .addAction("SKH", "", 24, null)
              .addAction("Set đồ", "", 25, null)
              .addAction("Auto newAccount", AutoTrainNewAccount.isEnabled ? "Bật" : "Tắt", 26, null)
              .addAction("Quay lại", "", 300, null).listener(this).show();
   }

   public void ShowSetting() {
      SettingPanel.getInstance().create()
              .title("Setting")
              .addAction("Tốc độ game", "[" + this.GAME_SPEED + "ms]", 30, null)
              .addAction("Tốc độ chạy", "[" + this.moveSpeed + "s]", 31, null)
              .addAction("Delay Xmap", "[" + XmapController.DelayXmap + "ms]", 32, null)
              .addAction("Delay use capsule", "[" + XmapController.DelayUseCapsule + "ms]", 33, null)
              .addAction("Giải Capcha", this.khoa ? "Bật" : "Tắt", 34, null)
              .addAction("Đồ hoạ thấp", GraphicsReducer.isOn() ? "Bật" : "Tắt", 35, null)
              .addAction("Thông tin đệ tử", this.ttdt ? "Bật" : "Tắt", 36, null)
              .addAction("Thông tin sư phụ", this.ttsp ? "Bật" : "Tắt", 37, null)
              .addAction("Thông báo boss", Boss.isShowBoss ? "Bật" : "Tắt", 38, null)
              .addAction("Thông tin player", this.isShowCharsInMap ? "Bật" : "Tắt", 39, null)
              .addAction("Thông tin SKH", this.isShowSKH ? "Bật" : "Tắt", 40, null)
              .addAction("Capsule bay", XmapController.useNormalCapsule ? "Bật" : "Tắt", 41, null)
              .addAction("Ăn đùi gà", XmapController.isEatChicken ? "Bật" : "Tắt", 42, null)
              .addAction("Xoá người", this.xoaNguoiChoi ? "Bật" : "Tắt", 43, null)
              .addAction("Key Capcha", "", 44, null)
              .addAction("Quay lại", "", 99, null)
              .listener(this)
              .show();
   }

   public void perform(int idAction, Object data) {
      switch (idAction) {
         case 1:
            XmapController.openXmapPlanets();
            break;
         case 2:
            AutoBoss.gI().showMenu();
            break;
         case 3:
            AutoSkill.gI().showMenu();
            break;
         case 4:
            AutoPean.gI().showMenu();
            break;
         case 5:
            AutoPick.gI().showMenu();
            break;
         case 6:
            AutoTrain.gI().showMenu();
            break;
         case 7:
            AutoChat.gI().showMenu();
            break;
         case 8:
            AutoPoint.gI().showMenu();
            break;
         case 9:
            this.ShowSetting();
            break;
         case 10:
            this.ShowAuto();
            break;
         case 11:
            AutoLogin.gI().showMenu(true);
            break;
         case 12:
            Goback.gI().showMenu(true);
            break;
         case 20:
            AutoLogin.gI().showMenu(false);
            break;
         case 21:
            AutoPets.gI().showMenu();
            break;
         case 22:
            this.isKILL = true;
            this.showInfo("Tự sát");
            break;
         case 23:
            AutoItem.gI().showMenu();
            break;
         case 24:
            AutoSKHManager.gI().showMenu();
            break;
         case 25:
            PanelItem.gI().showMenu();
            break;
         case 26:
            AutoTrainNewAccount.isEnabled = !AutoTrainNewAccount.isEnabled;
            this.showInfo("Auto newAccount: " + (AutoTrainNewAccount.isEnabled ? "Bật" : "Tắt"));
            this.ShowAuto();
            break;
         case 30:
            this.openChatInput("Nhập tốc độ game (5-100ms)", "Game Speed");
            break;
         case 31:
            this.openChatInput("Nhập tốc độ chạy (1-20)", "Move Speed");
            break;
         case 32:
            this.openChatInput("Nhập delay Xmap (500-3000ms)", "Delay Xmap");
            break;
         case 33:
            this.openChatInput("Nhập delay capsule (500-3000ms)", "Delay Capsule");
            break;
         case 34:
            this.khoa = !this.khoa;
            this.showInfo("Giải Capcha: " + (this.khoa ? "Bật" : "Tắt"));
            this.saveConfig();
            this.ShowSetting();
            break;
         case 35:
            GraphicsReducer.setEnabled(!GraphicsReducer.isOn());
            this.showInfo("Đồ hoạ thấp: " + (GraphicsReducer.isOn() ? "Bật" : "Tắt"));
            this.saveConfig();
            this.ShowSetting();
            break;
         case 36:
            this.ttdt = !this.ttdt;
            this.showInfo("Thông tin đệ tử: " + (this.ttdt ? "Bật" : "Tắt"));
            this.saveConfig();
            this.ShowSetting();
            break;
         case 37:
            this.ttsp = !this.ttsp;
            this.showInfo("Thông tin sư phụ: " + (this.ttsp ? "Bật" : "Tắt"));
            this.saveConfig();
            this.ShowSetting();
            break;
         case 38:
            Boss.isShowBoss = !Boss.isShowBoss;
            this.showInfo("Thông báo boss: " + (Boss.isShowBoss ? "Bật" : "Tắt"));
            this.saveConfig();
            this.ShowSetting();
            break;
         case 39:
            this.isShowCharsInMap = !this.isShowCharsInMap;
            this.showInfo("Thông tin player: " + (this.isShowCharsInMap ? "Bật" : "Tắt"));
            this.saveConfig();
            this.ShowSetting();
            break;
         case 40:
            this.isShowSKH = !this.isShowSKH;
            this.showInfo("Thông tin SKH: " + (this.isShowSKH ? "Bật" : "Tắt"));
            this.saveConfig();
            this.ShowSetting();
            break;
         case 41:
            XmapController.useNormalCapsule = !XmapController.useNormalCapsule;
            this.showInfo("Capsule bay: " + (XmapController.useNormalCapsule ? "Bật" : "Tắt"));
            this.saveConfig();
            this.ShowSetting();
            break;
         case 42:
            XmapController.isEatChicken = !XmapController.isEatChicken;
            this.showInfo("Ăn đùi gà: " + (XmapController.isEatChicken ? "Bật" : "Tắt"));
            this.saveConfig();
            this.ShowSetting();
            break;
         case 43:
            this.xoaNguoiChoi = !this.xoaNguoiChoi;
            this.showInfo("Xoá người: " + (this.xoaNguoiChoi ? "Bật" : "Tắt"));
            this.saveConfig();
            this.ShowSetting();
            break;
         case 44:
            setup.update();
            break;
         case 99:
            this.ShowMain();
            break;
         case 300:
            this.ShowMain();
      }
   }

   public void onChatFromMe(String text, String to) {
      String input = ChatTextField.gI().tfChat.getText();
      if (input != null && !input.equals("") && text != null && !text.equals("")) {
         String prompt = ChatTextField.gI().strChat;
         if (prompt.equals("Nhập tốc độ game (5-100ms)")) {
            this.handleGameSpeedInput(input);
         } else if (prompt.equals("Nhập tốc độ chạy (1-20)")) {
            this.handleMoveSpeedInput(input);
         } else if (prompt.equals("Nhập delay Xmap (500-3000ms)")) {
            this.handleDelayXmapInput(input);
         } else if (prompt.equals("Nhập delay capsule (500-3000ms)")) {
            this.handleDelayCapsuleInput(input);
         }
      } else {
         this.onCancelChat();
      }
   }

   public void onCancelChat() {
      ChatTextField.gI().isShow = false;
      this.ShowSetting();
      GameCanvas.panel.show();
   }

   private void handleGameSpeedInput(String input) {
      try {
         int speed = Integer.parseInt(input);
         if (speed < 5) {
            speed = 5;
         }

         if (speed > 100) {
            speed = 100;
         }

         this.GAME_SPEED = speed;
         this.showInfo("Tốc độ game: " + this.GAME_SPEED + "ms");
         this.saveConfig();
      } catch (NumberFormatException var3) {
         this.showInfo("Giá trị không hợp lệ");
      }

      this.onCancelChat();
   }

   private void handleMoveSpeedInput(String input) {
      try {
         int speed = Integer.parseInt(input);
         if (speed < 1) {
            speed = 1;
         }

         if (speed > 20) {
            speed = 20;
         }

         this.moveSpeed = speed;
         this.showInfo("Tốc độ chạy: " + this.moveSpeed);
         this.saveConfig();
      } catch (NumberFormatException var3) {
         this.showInfo("Giá trị không hợp lệ");
      }

      this.onCancelChat();
   }

   private void handleDelayXmapInput(String input) {
      try {
         int delay = Integer.parseInt(input);
         if (delay < 500) {
            delay = 500;
         }
         if (delay > 3000) {
            delay = 3000;
         }
         XmapController.DelayXmap = delay;
         this.showInfo("Delay Xmap: " + XmapController.DelayXmap + "ms");
         this.saveConfig();
      } catch (NumberFormatException var3) {
         this.showInfo("Giá trị không hợp lệ");
      }
      this.onCancelChat();
   }

   private void handleDelayCapsuleInput(String input) {
      try {
         long delay = Long.parseLong(input);
         if (delay < 500L) {
            delay = 500L;
         }
         if (delay > 5000L) {
            delay = 5000L;
         }
         XmapController.DelayUseCapsule = delay;
         this.showInfo("Delay capsule: " + XmapController.DelayUseCapsule + "ms");
         this.saveConfig();
      } catch (NumberFormatException var4) {
         this.showInfo("Giá trị không hợp lệ");
      }
      this.onCancelChat();
   }

   private void openChatInput(String prompt, String name) {
      GameCanvas.panel.hide();
      ChatTextField.gI().strChat = prompt;
      ChatTextField.gI().tfChat.name = name;
      ChatTextField.gI().startChat("");
      ChatTextField.gI().parentScreen = this;
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   private void loadConfig() {
      this.GAME_SPEED = AutoConfig.loadInt("MainMod.GameSpeed", 20);
      if (this.GAME_SPEED < 5) {
         this.GAME_SPEED = 5;
      }
      if (this.GAME_SPEED > 100) {
         this.GAME_SPEED = 100;
      }

      this.moveSpeed = AutoConfig.loadInt("MainMod.MoveSpeed", 5);
      if (this.moveSpeed < 1) {
         this.moveSpeed = 1;
      }
      if (this.moveSpeed > 20) {
         this.moveSpeed = 20;
      }

      XmapController.DelayXmap = AutoConfig.loadInt("MainMod.DelayXmap", 500);
      if (XmapController.DelayXmap < 500) {
         XmapController.DelayXmap = 500;
      }
      if (XmapController.DelayXmap > 3000) {
         XmapController.DelayXmap = 3000;
      }

      XmapController.DelayUseCapsule = AutoConfig.loadLong("MainMod.DelayUseCapsule", 500L);
      if (XmapController.DelayUseCapsule < 500L) {
         XmapController.DelayUseCapsule = 500L;
      }
      if (XmapController.DelayUseCapsule > 5000L) {
         XmapController.DelayUseCapsule = 5000L;
      }

      this.graphics = AutoConfig.loadInt("MainMod.Graphics", 5);
      if (this.graphics < 1) {
         this.graphics = 1;
      }
      if (this.graphics > 5) {
         this.graphics = 5;
      }

      this.ttdt = AutoConfig.loadBool("MainMod.TTDT", false);
      this.ttsp = AutoConfig.loadBool("MainMod.TTSP", false);
      this.isShowCharsInMap = AutoConfig.loadBool("MainMod.ShowCharsInMap", false);
      this.khoa = AutoConfig.loadBool("MainMod.Khoa", false);
      this.xoaNguoiChoi = AutoConfig.loadBool("MainMod.XoaNguoi", false);
      XmapController.useNormalCapsule = AutoConfig.loadBool("MainMod.UseNormalCapsule", true);
      XmapController.isEatChicken = AutoConfig.loadBool("MainMod.EatChicken", true);
      Boss.isShowBoss = AutoConfig.loadBool("MainMod.ShowBoss", true);
      this.isShowSKH = AutoConfig.loadBool("MainMod.ShowSKH", false);
   }

   private void saveConfig() {
      AutoConfig.saveInt("MainMod.GameSpeed", this.GAME_SPEED);
      AutoConfig.saveInt("MainMod.MoveSpeed", this.moveSpeed);
      AutoConfig.saveInt("MainMod.DelayXmap", XmapController.DelayXmap);
      AutoConfig.saveLong("MainMod.DelayUseCapsule", XmapController.DelayUseCapsule);
      AutoConfig.saveInt("MainMod.Graphics", this.graphics);
      AutoConfig.saveBool("MainMod.TTDT", this.ttdt);
      AutoConfig.saveBool("MainMod.TTSP", this.ttsp);
      AutoConfig.saveBool("MainMod.ShowCharsInMap", this.isShowCharsInMap);
      AutoConfig.saveBool("MainMod.Khoa", this.khoa);
      AutoConfig.saveBool("MainMod.XoaNguoi", this.xoaNguoiChoi);
      AutoConfig.saveBool("MainMod.UseNormalCapsule", XmapController.useNormalCapsule);
      AutoConfig.saveBool("MainMod.EatChicken", XmapController.isEatChicken);
      AutoConfig.saveBool("MainMod.ShowBoss", Boss.isShowBoss);
      AutoConfig.saveBool("MainMod.ShowSKH", this.isShowSKH);
   }
}
