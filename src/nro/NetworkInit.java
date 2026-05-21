package nro;

final class NetworkInit implements Runnable {
   private Session_ME2 a;

   NetworkInit(Session_ME2 var1) {
      this.a = var1;
   }

   public void run() {
      try {
         Thread.sleep(20000L);
      } catch (InterruptedException var3) {
      }

      if (this.a.sessionMe2.connecting) {
         try {
            Session_ME.a(this.a.sessionMe2).a();
         } catch (Exception var2) {
         }

         Session_ME.n = true;
         this.a.sessionMe2.connecting = false;
         this.a.sessionMe2.connected = false;
         this.a.sessionMe2.b.onConnectionFail(this.a.sessionMe2.isMainSession);
      }

   }
}
