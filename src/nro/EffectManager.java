package nro;

public final class EffectManager extends MyVector {
   public static EffectManager a = new EffectManager("low");
   public static EffectManager b = new EffectManager("mid");
   public static EffectManager c = new EffectManager("mid2");
   public static EffectManager d = new EffectManager("hi");

   private void c() {
      for(int var1 = this.size() - 1; var1 >= 0; --var1) {
         Effect_End var2;
         if ((var2 = (Effect_End)this.elementAt(var1)) != null) {
            var2.a();
            if (var2.b) {
               this.removeElementAt(var1);
            }
         }
      }

   }

   public static void a() {
      d.c();
      b.c();
      c.c();
      a.c();
   }

   public void a(mGraphics var1) {
      for(int var2 = 0; var2 < this.size(); ++var2) {
         Effect_End var3;
         if ((var3 = (Effect_End)this.elementAt(var2)) != null && !var3.b) {
            ((Effect_End)this.elementAt(var2)).a(var1);
         }
      }

   }

   private void d() {
      for(int var1 = this.size() - 1; var1 >= 0; --var1) {
         Effect_End var2;
         if ((var2 = (Effect_End)this.elementAt(var1)) != null) {
            var2.b = true;
            this.removeElementAt(var1);
         }
      }

   }

   public static void b() {
      d.d();
      a.d();
      b.d();
      c.d();
   }

   public static void a(Effect_End var0) {
      d.addElement(var0);
   }

   public static void b(Effect_End var0) {
      b.addElement(var0);
   }

   public static void c(Effect_End var0) {
      c.addElement(var0);
   }

   public static void d(Effect_End var0) {
      a.addElement(var0);
   }

   private EffectManager(String var1) {
      super(var1);
   }
}
