package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;
import mod.Auto.Modules.GraphicsReducer;

public final class ItemMap implements IMapObject {
   public int x;
   public int y;
   private int xEnd;
   private int yEnd;
   private int i;
   private int j;
   public int playerId;
   public int itemMapID;
   public ItemTemplate template;
   private byte status;
   private int rO;
   private int xO;
   private int y0;
   private int angle;
   private int iAngle;
   private int iDot;
   private int[] xArg;
   private int[] yArg;
   private int[] xDot;
   private int[] yDot;
   private int v;
   private int w;
   public static Image imageFlare = mSystem.load("/mainImage/myTexture2dflare.png");
   private static Image myTexture2ditemaura1 = mSystem.load("/mainImage/myTexture2ditemaura1.png");
   private static Image myTexture2ditemaura2 = mSystem.load("/mainImage/myTexture2ditemaura2.png");
   private static Image myTexture2ditemaura3 = mSystem.load("/mainImage/myTexture2ditemaura3.png");

   public ItemMap(short var1, short var2, int var3, int var4, int var5, int var6) {
      this.itemMapID = var1;
      this.template = ItemTemplates.get(var2);
      this.x = var5;
      this.y = var4;
      this.xEnd = var5;
      this.yEnd = var6;
      this.i = var5 - var3 >> 2;
      this.j = 5;
   }

   public ItemMap(int var1, short var2, short var3, int var4, int var5, short var6) {
      this.itemMapID = var2;
      this.template = ItemTemplates.get(var3);
      this.x = this.xEnd = var4;
      this.y = this.yEnd = var5;
      this.status = 1;
      this.playerId = var1;
      if (this.isAuraItem()) {
         this.rO = var6;
         this.xO = this.x;
         this.y0 = this.y;
         this.iDot = 120;
         this.angle = 0;
         if (!GameCanvas.lowGraphic) {
            this.iAngle = 360 / this.iDot;
            this.xArg = new int[this.iDot];
            this.yArg = new int[this.iDot];
            this.xDot = new int[this.iDot];
            this.yDot = new int[this.iDot];
            this.setDotPosition();
         }
      }

   }

   public void a(int var1, int var2) {
      this.xEnd = var1;
      this.yEnd = var2;
      this.i = var1 - this.x >> 2;
      this.j = var2 - this.y >> 2;
      this.status = 2;
   }

   public void a() {
      if (this.status == 2 && this.x == this.xEnd && this.y == this.yEnd) {
         GameScr.vItemMap.removeElement(this);
         if (Char.myCharz().itemFocus != null && Char.myCharz().itemFocus.equals(this)) {
            Char.myCharz().itemFocus = null;
         }
      } else {
         if (this.status <= 0) {
            this.status = (byte)(this.status - 4);
            if (this.status < -12) {
               this.y -= 12;
               this.status = 1;
            }
         } else {
            if (this.i == 0) {
               this.x = this.xEnd;
            }

            if (this.j == 0) {
               this.y = this.yEnd;
            }

            if (this.x != this.xEnd) {
               this.x += this.i;
               if (this.i > 0 && this.x > this.xEnd || this.i < 0 && this.x < this.xEnd) {
                  this.x = this.xEnd;
               }
            }

            if (this.y != this.yEnd) {
               this.y += this.j;
               if (this.j > 0 && this.y > this.yEnd || this.j < 0 && this.y < this.yEnd) {
                  this.y = this.yEnd;
               }
            }
         }

         if (this.isAuraItem()) {
            ++this.v;
            ++this.w;
            if (this.w >= 40) {
               this.w = 0;
            }

            if (this.v >= this.iDot) {
               this.v = 0;
            }

            if (this.v % 10 == 0 && !GameCanvas.lowGraphic) {
               ServerEffect.addServerEffect(114, this.x - 5, this.y - 30, 1);
            }
         }
      }

   }

   public void paint(mGraphics var1) {
      if (!GraphicsReducer.paintItemMapSimple(this, var1)) {
         if (this.isAuraItem()) {
            var1.drawImage(TileMap.x, this.x + 3, this.y, 3);
            if (this.status <= 0) {
               if (this.w < 10) {
                  var1.drawImage(myTexture2ditemaura1, this.x, this.y + this.status + 3, 33);
               } else {
                  var1.drawImage(myTexture2ditemaura2, this.x, this.y + this.status + 3, 33);
               }
            } else if (this.w < 10) {
               var1.drawImage(myTexture2ditemaura1, this.x, this.y + 3, 33);
            } else {
               var1.drawImage(myTexture2ditemaura2, this.x, this.y + 3, 33);
            }

            mGraphics var2 = var1;
            ItemMap var4 = this;
            if (!GameCanvas.lowGraphic) {
               for(int var3 = 0; var3 < var4.yArg.length; ++var3) {
                  if (var4.v == var3) {
                     if (var4.w <= 20) {
                        var2.drawImage(myTexture2ditemaura3, var4.xDot[var3], var4.yDot[var3] + 3, 33);
                     } else {
                        SmallImage.drawSmallImage(var2, var4.template.iconID, var4.xDot[var3], var4.yDot[var3] + 3, 0, 33);
                     }
                  }
               }
            }
         } else if (!this.isAuraItem()) {
            if (GameCanvas.gameTick % 4 == 0) {
               var1.drawImage(imageFlare, this.x, this.y + this.status + 13, 33);
            }

            if (this.status <= 0) {
               SmallImage.drawSmallImage(var1, this.template.iconID, this.x, this.y + this.status + 3, 0, 33);
            } else {
               SmallImage.drawSmallImage(var1, this.template.iconID, this.x, this.y + 3, 0, 33);
            }

            if (Char.myCharz().itemFocus != null && Char.myCharz().itemFocus.equals(this) && this.status != 2) {
               var1.drawRegion(Mob.imgHP, 0, 24, 9, 6, 0, this.x, this.y - 17, 3);
            }
         }

      }
   }

   private boolean isAuraItem() {
      boolean var1;
      if (this.template.type == 22) {
         var1 = true;
      } else {
         var1 = false;
      }

      return var1;
   }

   private void setDotPosition() {
      if (!GameCanvas.lowGraphic) {
         for(int var1 = 0; var1 < this.yArg.length; ++var1) {
            this.yArg[var1] = Res.g(this.rO * Res.a(this.angle) / 1024);
            this.xArg[var1] = Res.g(this.rO * Res.b(this.angle) / 1024);
            if (this.angle < 90) {
               this.xDot[var1] = this.xO + this.xArg[var1];
               this.yDot[var1] = this.y0 - this.yArg[var1];
            } else if (this.angle >= 90 && this.angle < 180) {
               this.xDot[var1] = this.xO - this.xArg[var1];
               this.yDot[var1] = this.y0 - this.yArg[var1];
            } else if (this.angle >= 180 && this.angle < 270) {
               this.xDot[var1] = this.xO - this.xArg[var1];
               this.yDot[var1] = this.y0 + this.yArg[var1];
            } else {
               this.xDot[var1] = this.xO + this.xArg[var1];
               this.yDot[var1] = this.y0 + this.yArg[var1];
            }

            this.angle += this.iAngle;
         }
      }

   }

   public final int getX() {
      return this.x;
   }

   public final int getY() {
      return this.y;
   }

   public final int getH() {
      return 20;
   }

   public final int getW() {
      return 20;
   }

   public void stopMoving() {
   }

   public final boolean isInvisible() {
      return false;
   }
}
