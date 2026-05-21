package nro;

final class Session_ME2 implements Runnable {
   private final String b;
   private int c;
   final Session_ME sessionMe2;

   Session_ME2(Session_ME var1, String var2, int var3) {
      this.sessionMe2 = var1;
      this.b = var2;
      this.c = var3;
   }

   public void run() {
      Session_ME.n = false;
      (new Thread(new NetworkInit(this))).start();
      this.sessionMe2.connecting = true;
      this.sessionMe2.connected = true;

      try {
         int var3 = this.c;
         String var2 = this.b;
         Session_ME.a(this.sessionMe2, new mSocket(var2, var3));
         Session_ME.a(this.sessionMe2, Session_ME.a(this.sessionMe2).b());
         this.sessionMe2.a = Session_ME.a(this.sessionMe2).c();
         this.sessionMe2.sendThread = new Thread(Session_ME.b(this.sessionMe2));
         this.sessionMe2.sendThread.start();
         this.sessionMe2.collectorThread = new Thread(new MessageCollector(this.sessionMe2));
         this.sessionMe2.collectorThread.start();
         this.sessionMe2.l = System.currentTimeMillis();
         Session_ME.a(this.sessionMe2, new Message((byte)-27));
         this.sessionMe2.connecting = false;
         this.sessionMe2.b.onConnectOK(this.sessionMe2.isMainSession);
      } catch (Exception var4) {
         try {
            Thread.sleep(500L);
         } catch (InterruptedException var3) {
         }

         if (!Session_ME.n && this.sessionMe2.b != null) {
            this.sessionMe2.close();
         }
      }

   }
}
