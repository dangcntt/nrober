package nro;

import main.GameCanvas;

public final class Item {
   public ItemOption[] itemOption;
   public ItemTemplate template;
   public MyVector options;
   public int itemId;
   public int playerId;
   public boolean isSelect;
   public int indexUI;
   public int quantity;
   public int i;
   public long j;
   public boolean k;
   public int sys;
   public int m;
   public int n;
   public int o;
   public int p;
   public int q;
   public int saleCoinLock;
   public int s;
   public int t;
   public short u = -1;
   public byte v = -1;
   public int w;
   public boolean x;
   public boolean y = false;
   public String z = "";
   public int compare;
   public byte B;
   public boolean C;
   public int D = -1;
   public int E = -1;
   public int F = -1;
   public int G = -1;
   public String H = "";
   public String info;
   public String content;

   public Item() {
      int[] var10000 = new int[]{0, 0, 0, 0, 600841, 600841, 667658, 667658, 3346944, 3346688, 4199680, 5052928, 3276851, 3932211, 4587571, 5046280, 6684682, 3359744};
      int[][] var3 = new int[][]{{18687, 16869, 15052, 13235, 11161, 9344}, {45824, 39168, 32768, 26112, 19712, 13056}, {16744192, 15037184, 13395456, 11753728, 10046464, 8404992}, {13500671, 12058853, 10682572, 9371827, 7995545, 6684800}, {16711705, 15007767, 13369364, 11730962, 10027023, 8388621}};
      var10000 = new int[]{2, 1, 1, 1, 1, 1};
   }

   public void a() {
      this.compare = GameCanvas.panel.getCompare(this);
   }

   public final boolean isHaveOption(int id) {
      for(int i = 0; i < this.itemOption.length; ++i) {
         ItemOption var2;
         if ((var2 = this.itemOption[i]) != null && var2.optionTemplate.id == id) {
            return true;
         }
      }

      return false;
   }

   public final boolean b() {
      return this.template.type >= 0 && this.template.type < 6 || this.template.type == 32 || this.template.type == 35 || this.template.type == 11 || this.template.type == 23;
   }

   public void a(int var1, int var2, int var3, int var4) {
      this.D = var1;
      this.E = var2;
      this.F = var3;
      this.G = var4;
   }

   public String getFullName() {
      String text = this.template.name;
      int j;
      if (this.itemOption != null) {
         for(j = 0; j < this.itemOption.length; ++j) {
            if (this.itemOption[j].optionTemplate.id == 72) {
               text = text + " [+" + this.itemOption[j].param + "]";
               break;
            }
         }
      }

      if (this.itemOption != null) {
         for(j = 0; j < this.itemOption.length; ++j) {
            String optiongColor;
            if (this.itemOption[j].optionTemplate.name.startsWith("$")) {
               optiongColor = this.itemOption[j].getOptiongColor();
               if (this.itemOption[j].param == 1) {
                  text = text + "\n" + optiongColor;
               }

               if (this.itemOption[j].param == 0) {
                  text = text + "\n" + optiongColor;
               }
            } else {
               optiongColor = this.itemOption[j].getOptionString();
               if (!optiongColor.equals("") && this.itemOption[j].optionTemplate.id != 72) {
                  text = text + "\n" + optiongColor;
               }
            }
         }
      }

      if (this.template.strRequire > 1) {
         text = text + "\n" + mResources.pow_request + ": " + this.template.strRequire;
      }

      return text + "\n" + this.template.description;
   }
}
