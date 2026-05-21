package nro;

public final class Skill {
   public SkillTemplate template;
   public short skillId;
   public int point;
   public long d;
   public int coolDown;
   public long lastTimeUseThisSkill;
   public int dx;
   public int dy;
   public int manaUse;
   public boolean paintCanNotUseSkill = false;
   public short k;
   public String moreInfo;
   public short m;

   public final String a() {
      if (this.coolDown % 1000 == 0) {
         return String.valueOf(this.coolDown / 1000);
      } else {
         int var1 = this.coolDown % 1000;
         return this.coolDown / 1000 + "." + (var1 % 100 == 0 ? var1 / 100 : var1 / 10);
      }
   }
}
