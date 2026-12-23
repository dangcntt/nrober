package nro;

import java.io.IOException;
import main.GameCanvas;
import main.GameMidlet;

final class MessageCollector implements Runnable {
   private Session_ME a;

   MessageCollector(Session_ME var1) {
      this.a = var1;
   }

   public void run() {
      label128:
      while(true) {
         while(true) {
            try {
               if (!this.a.isConnected()) {
                  break label128;
               }

               MessageCollector var1 = this;
               byte var2 = this.a.a.readByte();
               if (this.a.j) {
                  var2 = Session_ME.a(this.a, var2);
               }

               int var3;
               int var5;
               int var6;
               int var7;
               byte[] var11;
               Message var14;
               Session_ME var10000;
               if (var2 != -32 && var2 != -66 && var2 != 11 && var2 != -67 && var2 != -74 && var2 != -87 && var2 != 66) {
                  if (this.a.j) {
                     byte var12 = this.a.a.readByte();
                     byte var13 = this.a.a.readByte();
                     var3 = (Session_ME.a(this.a, var12) & 255) << 8 | Session_ME.a(this.a, var13) & 255;
                  } else {
                     var3 = this.a.a.readUnsignedShort();
                  }

                  var11 = new byte[var3];
                  var5 = 0;
                  var6 = 0;

                  while(var5 != -1 && var6 < var3) {
                     if ((var5 = var1.a.a.read(var11, var6, var3 - var6)) > 0) {
                        var6 += var5;
                        var10000 = var1.a;
                        var10000.i += var6 + 5;
                        var7 = Session_ME.gI().i + Session_ME.gI().h;
                        var1.a.m = var7 / 1024 + "." + var7 % 1024 / 102 + "Kb";
                     }
                  }

                  if (var6 < var3) {
                     break label128;
                  }

                  if (var1.a.j) {
                     for(var7 = 0; var7 < var11.length; ++var7) {
                        var11[var7] = Session_ME.a(var1.a, var11[var7]);
                     }
                  }

                  var14 = new Message(var2, var11);
               } else {
                  var1 = this;
                  var3 = Session_ME.a(this.a, this.a.a.readByte()) + 128;
                  int var4 = Session_ME.a(this.a, this.a.a.readByte()) + 128;
                  var3 += (Session_ME.a(this.a, this.a.a.readByte()) + 128 << 8) + var4 << 8;
                  if (var3 < 0 || var3 > 16777215) {
                     break label128;
                  }

                  var11 = new byte[var3];
                  var5 = 0;
                  var6 = 0;

                  while(var5 != -1 && var6 < var3) {
                     if ((var5 = var1.a.a.read(var11, var6, var3 - var6)) > 0) {
                        var6 += var5;
                        var10000 = var1.a;
                        var10000.i += var6 + 5;
                        var7 = Session_ME.gI().i + Session_ME.gI().h;
                        var1.a.m = var7 / 1024 + "." + var7 % 1024 / 102 + "Kb";
                     }
                  }

                  if (var6 < var3) {
                     break label128;
                  }

                  if (var1.a.j) {
                     for(var7 = 0; var7 < var11.length; ++var7) {
                        var11[var7] = Session_ME.a(var1.a, var11[var7]);
                     }
                  }

                  var14 = new Message(var2, var11);
               }

               Message var10 = var14;
               if (var14 == null) {
                  break label128;
               }

               try {
                  if (var10.command == -27) {
                     this.a(var10);
                  } else {
                     this.a.b.onMessage(var10);
                  }
               } catch (Exception var12) {
                  var12.printStackTrace();
               }
            } catch (Exception var13) {
               break label128;
            }
         }
      }

      if (this.a.connected) {
         if (this.a.b != null) {
            if (System.currentTimeMillis() - this.a.l > 500L) {
               this.a.b.onDisconnected(this.a.isMainSession);
            } else {
               this.a.b.onConnectionFail(this.a.isMainSession);
            }
         }

         if (Session_ME.a(this.a) != null) {
            Session_ME.c(this.a);
         }
      }

   }

   private void a(Message var1) throws IOException {
      byte var2 = var1.reader().readByte();
      this.a.k = new byte[var2];

      int var3;
      for(var3 = 0; var3 < var2; ++var3) {
         this.a.k[var3] = var1.reader().readByte();
      }

      for(var3 = 0; var3 < this.a.k.length - 1; ++var3) {
         byte[] var10000 = this.a.k;
         var10000[var3 + 1] ^= this.a.k[var3];
      }

      this.a.j = true;
      GameMidlet.IP2 = var1.reader().readUTF();
      GameMidlet.PORT2 = var1.reader().readInt();
      GameMidlet.isConnect2 = var1.reader().readByte() != 0;
      System.out.println("is connectt 2= " + GameMidlet.isConnect2);
      if (this.a.isMainSession && GameMidlet.isConnect2) {
         GameCanvas.c();
      }

   }
}
