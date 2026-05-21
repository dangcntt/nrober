package nro;

import javax.microedition.lcdui.Image;
import main.GameCanvas;
import mod.Auto.Modules.GraphicsReducer;

public final class MagicTree extends Npc implements IActionListener {
   private static Image di = mSystem.load("/mainImage/myTexture2dhatdau.png");
   public int a;
   public int currPeas;
   public int c;
   public int maxPeas;
   public String e;
   public boolean isUpdate;
   public int[] g;
   public int[] h;
   private PopUp dj = new PopUp("", 0, 0);
   public boolean i;
   public static boolean j = true;
   public boolean k;
   public int l;
   public long m;
   public long n;
   private boolean dk;
   private int dl = 0;

   public MagicTree(int var1, int var2, int var3, int var4, int var5, int var6) {
      super(var1, var2, var3, var4, var5, var6);
      this.dj.command = new Command((String)null, this, 1, (Object)null);
      PopUp.addPopUp(this.dj);
   }

   public void a(mGraphics var1) {
      if (!GraphicsReducer.paintMagicTreeSimple(this, var1)) {
         if (this.a != 0) {
            SmallImage.drawSmallImage(var1, this.a, super.cx, super.cy, 0, StaticObj.c);
            if (Char.myCharz().npcFocus != null && Char.myCharz().npcFocus.equals(this)) {
               var1.drawRegion(Mob.imgHP, 0, 0, 9, 6, 0, super.cx, super.cy - SmallImage.a[this.a][4] - 1, 33);
               if (this.e != null) {
                  mFont.tahoma_7_yellow.drawString(var1, this.e, super.cx, super.cy - SmallImage.a[this.a][4] - 20, 2, mFont.tahoma_7_grey);
               }
            } else if (this.e != null) {
               mFont.tahoma_7_yellow.drawString(var1, this.e, super.cx, super.cy - SmallImage.a[this.a][4] - 17, 2, mFont.tahoma_7_grey);
            }

            try {
               for(int var2 = 0; var2 < this.currPeas; ++var2) {
                  var1.drawImage(di, super.cx + this.g[var2] - SmallImage.a[this.a][3] / 2, super.cy + this.h[var2] - SmallImage.a[this.a][4], 0);
               }
            } catch (Exception var3) {
            }

            if (super.indexEffTask >= 0 && super.effTask != null && super.cTypePk == 0) {
               SmallImage.drawSmallImage(var1, super.effTask.a[super.indexEffTask].c, super.cx + super.effTask.a[super.indexEffTask].a + SmallImage.a[this.a][3] / 2 + 5, super.cy - 15 + super.effTask.a[super.indexEffTask].b, 0, 3);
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

   public void a() {
      this.dj.isPaint = j;
      this.n = System.currentTimeMillis();
      if (this.n - this.m >= 1000L) {
         --this.l;
         this.m = this.n;
         if (this.l < 0) {
            this.l = 0;
         }
      }

      if (!this.isUpdate) {
         if (this.currPeas < this.maxPeas && this.l == 0) {
            this.dk = true;
         }
      } else if (this.l == 0) {
         this.isUpdate = false;
         this.dk = true;
      }

      if (this.dk) {
         ++this.dl;
         if (this.dl == 20) {
            this.dl = 0;
            this.dk = false;
            Service.gI().g((byte)2);
         }
      }

      if (this.i) {
         this.i = false;
         if ((this.l < 0 || this.currPeas >= this.maxPeas) && (this.l < 0 || !this.isUpdate) && !this.k) {
            if (this.currPeas == this.maxPeas && !this.isUpdate) {
               this.dj.a(new String[]{mResources.cI, this.currPeas + "/" + this.maxPeas}, super.cx, super.cy - 20 - SmallImage.a[this.a][4]);
            }
         } else {
            this.dj.a(new String[]{!this.isUpdate ? this.currPeas + "/" + this.maxPeas : mResources.cy, NinjaUtil.b(this.l)}, super.cx, super.cy - 20 - SmallImage.a[this.a][4]);
         }
      }

      if (this.l >= 0 && this.currPeas < this.maxPeas || this.l >= 0 && this.isUpdate) {
         this.dj.says[this.dj.says.length - 1] = NinjaUtil.b(this.l);
      }

      if (this.k) {
         this.dj.isPaint = false;
         ServerEffect.addServerEffect(98, super.cx + this.g[this.currPeas - 1] - SmallImage.a[this.a][3] / 2, super.cy + this.h[this.currPeas - 1] - SmallImage.a[this.a][4], 1);
         --this.currPeas;
         if (GameCanvas.gameTick % 2 == 0) {
            SoundMn.gI();
         }

         if (this.currPeas == this.c) {
            this.dj.isPaint = true;
            this.i = true;
            this.k = false;
         }
      }

      super.a();
   }

   public void perform(int var1, Object var2) {
      if (var1 == 1) {
         Service.gI().e((byte)1);
      }

   }
}
