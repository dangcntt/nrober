package nro;

import main.GameCanvas;
import mod.Auto.Modules.GraphicsReducer;

public class Npc extends Char {
   public NpcTemplate template;
   public static NpcTemplate[] npcTemplates;
   public boolean de;
   private int duaHauIndex;
   private int b;
   public static boolean df;
   private static int c;
   public int[] dg;
   private int d;
   private long e;
   private long f;
   public int dh;

   public Npc(int var1, int var2, int var3, int var4, int var5, int var6) {
      super.isShadown = true;
      super.avatar = var6;
      Res.outz("npc avatar= " + super.avatar);
      super.cx = var3;
      super.cy = var4;
      super.xSd = var3;
      super.ySd = var4;
      super.statusMe = var2;
      if (var1 != -1) {
         this.template = npcTemplates[var5];
      }

      if (var5 == 23 || var5 == 42) {
         super.ch = 45;
      }

      if (var5 == 51) {
         super.isShadown = false;
         this.duaHauIndex = var2;
         Res.outz("duaHau = " + var2);
      }

      if (this.template != null) {
         if (this.template.name == null) {
            this.template.name = "";
         }

         this.template.name = Res.changeString(this.template.name);
      }

   }

   public void a(byte var1, int var2) {
      this.duaHauIndex = var1;
      this.e = this.f = System.currentTimeMillis();
      this.d = var2;
      Res.outz("in ra second= " + this.d);
   }

   public static void clearEffTask() {
      for(int var0 = 0; var0 < GameScr.vNpc.size(); ++var0) {
         Npc var1;
         (var1 = (Npc)GameScr.vNpc.elementAt(var0)).effTask = null;
         var1.indexEffTask = -1;
      }

   }

   public void a() {
      if (this.template.npcTemplateId == 51) {
         this.f = System.currentTimeMillis();
         if (this.f - this.e >= 1000L) {
            --this.d;
            this.e = this.f;
            if (this.d < 0) {
               this.d = 0;
            }
         }
      }

      if (super.isShadown) {
         this.H();
      }

      if (super.effTask == null) {
         label77: {
            byte[] var1 = new byte[]{-1, 9, 9, 10, 10, 11, 11};
            if (Char.myCharz().ctaskId >= 9 && Char.myCharz().ctaskId <= 10 && Char.myCharz().nClass.a > 0 && var1[Char.myCharz().nClass.a] == this.template.npcTemplateId) {
               if (Char.myCharz().taskMaint == null) {
                  super.effTask = GameScr.y[57];
               } else {
                  if (Char.myCharz().taskMaint == null || Char.myCharz().taskMaint.index + 1 != Char.myCharz().taskMaint.subNames.length) {
                     break label77;
                  }

                  super.effTask = GameScr.y[62];
               }
            } else {
               GameScr.gI();
               byte var2 = GameScr.A();
               if (Char.myCharz().taskMaint != null || var2 != this.template.npcTemplateId) {
                  if (Char.myCharz().taskMaint == null || var2 != this.template.npcTemplateId) {
                     break label77;
                  }

                  int var10000 = Char.myCharz().taskMaint.index + 1;
                  int var10001 = Char.myCharz().taskMaint.subNames.length;
                  super.effTask = GameScr.y[98];
               }
            }

            super.indexEffTask = 0;
         }
      }

      super.a();
      if (TileMap.mapID == 51) {
         if (super.cx > Char.myCharz().cx) {
            super.cdir = -1;
         } else {
            super.cdir = 1;
         }

         if (this.template.npcTemplateId % 2 == 0) {
            if (super.as == 1) {
               super.as = 0;
               return;
            }

            super.as = 1;
         }
      }

   }

   public void a(mGraphics var1) {
      if (!GraphicsReducer.paintNpcSimple(this, var1)) {
         if (!Char.isLoadingMap && !this.de && this.G() && super.statusMe != 15) {
            if (super.cTypePk != 0) {
               super.a(var1);
            } else if (this.template != null) {
               if (this.template.npcTemplateId != 4 && this.template.npcTemplateId != 51 && this.template.npcTemplateId != 50) {
                  var1.drawImage(TileMap.x, super.cx, super.cy, 3);
               }

               if (this.template.npcTemplateId == 3) {
                  SmallImage.drawSmallImage(var1, 265, super.cx, super.cy, 0, 33);
                  if (Char.myCharz().npcFocus != null && Char.myCharz().npcFocus.equals(this) && ChatPopup.currChatPopup == null) {
                     var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 0, super.cx, super.cy - super.ch + 4, 33);
                  }

                  this.b = 60;
               } else if (this.template.npcTemplateId != 4) {
                  int var2;
                  if (this.template.npcTemplateId != 50 && this.template.npcTemplateId != 51) {
                     if (this.template.npcTemplateId == 6) {
                        SmallImage.drawSmallImage(var1, 545, super.cx, super.cy + 5, 0, 33);
                        if (Char.myCharz().npcFocus != null && Char.myCharz().npcFocus.equals(this) && ChatPopup.currChatPopup == null) {
                           var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 0, super.cx, super.cy - super.ch - 9, 33);
                        }

                        mFont.tahoma_7b_white.drawString(var1, String.valueOf(TileMap.zoneID), super.cx, super.cy - super.ch + 19 - mFont.tahoma_7.getWidth(), 2);
                     } else {
                        var2 = this.template.headId;
                        int var3 = this.template.legId;
                        int var4 = this.template.bodyId;
                        Rms var7 = GameScr.x[var2];
                        Rms var5 = GameScr.x[var3];
                        Rms var8 = GameScr.x[var4];
                        if (super.cdir == 1) {
                           SmallImage.drawSmallImage(var1, var7.a[Char.CharInfo[super.as][0][0]].a, super.cx + Char.CharInfo[super.as][0][1] + var7.a[Char.CharInfo[super.as][0][0]].b, super.cy - Char.CharInfo[super.as][0][2] + var7.a[Char.CharInfo[super.as][0][0]].c, 0, 0);
                           SmallImage.drawSmallImage(var1, var5.a[Char.CharInfo[super.as][1][0]].a, super.cx + Char.CharInfo[super.as][1][1] + var5.a[Char.CharInfo[super.as][1][0]].b, super.cy - Char.CharInfo[super.as][1][2] + var5.a[Char.CharInfo[super.as][1][0]].c, 0, 0);
                           SmallImage.drawSmallImage(var1, var8.a[Char.CharInfo[super.as][2][0]].a, super.cx + Char.CharInfo[super.as][2][1] + var8.a[Char.CharInfo[super.as][2][0]].b, super.cy - Char.CharInfo[super.as][2][2] + var8.a[Char.CharInfo[super.as][2][0]].c, 0, 0);
                        } else {
                           SmallImage.drawSmallImage(var1, var7.a[Char.CharInfo[super.as][0][0]].a, super.cx - Char.CharInfo[super.as][0][1] - var7.a[Char.CharInfo[super.as][0][0]].b, super.cy - Char.CharInfo[super.as][0][2] + var7.a[Char.CharInfo[super.as][0][0]].c, 2, 24);
                           SmallImage.drawSmallImage(var1, var5.a[Char.CharInfo[super.as][1][0]].a, super.cx - Char.CharInfo[super.as][1][1] - var5.a[Char.CharInfo[super.as][1][0]].b, super.cy - Char.CharInfo[super.as][1][2] + var5.a[Char.CharInfo[super.as][1][0]].c, 2, 24);
                           SmallImage.drawSmallImage(var1, var8.a[Char.CharInfo[super.as][2][0]].a, super.cx - Char.CharInfo[super.as][2][1] - var8.a[Char.CharInfo[super.as][2][0]].b, super.cy - Char.CharInfo[super.as][2][2] + var8.a[Char.CharInfo[super.as][2][0]].c, 2, 24);
                        }

                        if (TileMap.mapID != 51) {
                           byte var9 = 15;
                           if (this.template.npcTemplateId == 47) {
                              var9 = 47;
                           }

                           if (Char.myCharz().npcFocus != null && Char.myCharz().npcFocus.equals(this) && ChatPopup.currChatPopup == null) {
                              byte var6 = 0;
                              byte var10 = 0;
                              if (Char.myCharz().npcFocus.template.npcTemplateId == 28 || Char.myCharz().npcFocus.template.npcTemplateId == 41) {
                                 var6 = 3;
                                 var10 = -12;
                              }

                              var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 0, super.cx + var6, super.cy - super.ch - (var9 - 8) + var10, 33);
                           }
                        }

                        this.b = 65;
                     }
                  } else if (this.dg != null) {
                     if (this.template.npcTemplateId == 50 && df) {
                        ++c;
                        if (GameCanvas.gameTick % 3 == 0) {
                           EffecMn.addEff(new Effect(19, super.cx + Res.random(-50, 50), super.cy, 2, 1, -1));
                        }

                        if (GameCanvas.gameTick % 15 == 0) {
                           EffecMn.addEff(new Effect(18, super.cx + Res.random(-5, 5), super.cy + Res.random(-90, 0), 2, 1, -1));
                        }

                        if (c == 100) {
                           GameScr.gI().b(super.cx, super.cy);
                        }

                        if (c == 110) {
                           df = false;
                           this.template.npcTemplateId = 4;
                        }
                     }

                     var2 = 0;
                     if (SmallImage.imgNew[this.dg[this.duaHauIndex]] != null && SmallImage.imgNew[this.dg[this.duaHauIndex]].img != null) {
                        var2 = mGraphics.getImageHeight(SmallImage.imgNew[this.dg[this.duaHauIndex]].img);
                     }

                     SmallImage.drawSmallImage(var1, this.dg[this.duaHauIndex], super.cx + Res.random(-1, 1), super.cy, 0, 33);
                     if (Char.myCharz().npcFocus != null && Char.myCharz().npcFocus.equals(this)) {
                        if (ChatPopup.currChatPopup == null) {
                           var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 0, super.cx, super.cy - super.ch - 9 + 16 - var2, 33);
                        }

                        mFont.tahoma_7b_white.drawString(var1, NinjaUtil.b(this.d), super.cx, super.cy - super.ch - 16 - mFont.tahoma_7.getWidth() - 20 - var2 + 16, 2, mFont.tahoma_7b_dark);
                     } else {
                        mFont.tahoma_7b_white.drawString(var1, NinjaUtil.b(this.d), super.cx, super.cy - super.ch - 8 - mFont.tahoma_7.getWidth() - 20 - var2 + 16, 2, mFont.tahoma_7b_dark);
                     }
                  }
               }

               if (super.indexEffTask >= 0 && super.effTask != null && super.cTypePk == 0) {
                  SmallImage.drawSmallImage(var1, super.effTask.a[super.indexEffTask].c, super.cx + super.effTask.a[super.indexEffTask].a, super.cy + super.effTask.a[super.indexEffTask].b - this.b, 0, 3);
                  if (GameCanvas.gameTick % 2 == 0) {
                     ++super.indexEffTask;
                     if (super.indexEffTask >= super.effTask.a.length) {
                        super.indexEffTask = 0;
                     }
                  }
               }
            }
         }

      }
   }

   public void e(mGraphics var1) {
      if (!Char.isLoadingMap && !this.de && this.G() && super.statusMe != 15 && this.template != null) {
         if (this.template.npcTemplateId == 3) {
            if (Char.myCharz().npcFocus != null && Char.myCharz().npcFocus.equals(this)) {
               mFont.tahoma_7_yellow.drawString(var1, this.template.name, super.cx, super.cy - super.ch - mFont.tahoma_7.getWidth() - 5, 2, mFont.tahoma_7_grey);
            } else {
               mFont.tahoma_7_yellow.drawString(var1, this.template.name, super.cx, super.cy - super.ch - 3 - mFont.tahoma_7.getWidth(), 2, mFont.tahoma_7_grey);
            }

            this.b = 60;
         } else if (this.template.npcTemplateId != 4) {
            if (this.template.npcTemplateId != 50 && this.template.npcTemplateId != 51) {
               if (this.template.npcTemplateId == 6) {
                  if (Char.myCharz().npcFocus != null && Char.myCharz().npcFocus.equals(this)) {
                     mFont.tahoma_7_yellow.drawString(var1, this.template.name, super.cx, super.cy - super.ch - mFont.tahoma_7.getWidth() - 16, 2, mFont.tahoma_7_grey);
                     return;
                  }

                  mFont.tahoma_7_yellow.drawString(var1, this.template.name, super.cx, super.cy - super.ch - 8 - mFont.tahoma_7.getWidth(), 2, mFont.tahoma_7_grey);
                  return;
               }

               if (TileMap.mapID != 51) {
                  byte var5 = 15;
                  if (this.template.npcTemplateId == 47) {
                     var5 = 47;
                  }

                  byte var3;
                  byte var4;
                  if (Char.myCharz().npcFocus != null && Char.myCharz().npcFocus.equals(this)) {
                     if (TileMap.mapID != 113) {
                        var3 = 0;
                        var4 = 0;
                        if (Char.myCharz().npcFocus.template.npcTemplateId == 28 || Char.myCharz().npcFocus.template.npcTemplateId == 41) {
                           var3 = 3;
                           var4 = -12;
                        }

                        mFont.tahoma_7_yellow.drawString(var1, this.template.name, super.cx + var3, super.cy - super.ch - mFont.tahoma_7.getWidth() - var5 + var4, 2, mFont.tahoma_7_grey);
                     }
                  } else {
                     var5 = 8;
                     if (this.template.npcTemplateId == 47) {
                        var5 = 40;
                     }

                     if (TileMap.mapID != 113) {
                        var3 = 0;
                        var4 = 0;
                        if (this.template.npcTemplateId == 28 || this.template.npcTemplateId == 41) {
                           var3 = 3;
                           var4 = -12;
                        }

                        mFont.tahoma_7_yellow.drawString(var1, this.template.name, super.cx + var3, super.cy - super.ch - var5 - mFont.tahoma_7.getWidth() + var4, 2, mFont.tahoma_7_grey);
                     }
                  }
               }

               this.b = 65;
            } else if (this.dg != null) {
               int var2 = 0;
               if (SmallImage.imgNew[this.dg[this.duaHauIndex]] != null && SmallImage.imgNew[this.dg[this.duaHauIndex]].img != null) {
                  var2 = mGraphics.getImageHeight(SmallImage.imgNew[this.dg[this.duaHauIndex]].img);
               }

               if (Char.myCharz().npcFocus != null && Char.myCharz().npcFocus.equals(this)) {
                  mFont.tahoma_7_yellow.drawString(var1, this.template.name, super.cx, super.cy - super.ch - mFont.tahoma_7.getWidth() - var2, 2, mFont.tahoma_7_grey);
                  return;
               }

               mFont.tahoma_7_yellow.drawString(var1, this.template.name, super.cx, super.cy - super.ch - 8 - mFont.tahoma_7.getWidth() - var2 + 16, 2, mFont.tahoma_7_grey);
               return;
            }
         }
      }

   }

   public void hide() {
      super.statusMe = 15;
      Char.chatPopup = null;
   }

   static {
      int[] var10000 = new int[]{1, -1, 1, -1};
      var10000 = new int[]{1, -1, -1, 1};
   }
}
