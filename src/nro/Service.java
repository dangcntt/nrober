package nro;

import java.io.IOException;
import java.io.InputStream;
import main.GameCanvas;

public final class Service {
   ISession session = Session_ME.gI();
   private static Service instance;
   public static long b;
   public static long c;
   public static long d;
   public static long e;
   public static boolean f;

   public static Service gI() {
      if (instance == null) {
         instance = new Service();
      }

      return instance;
   }

   public void a(int var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)18)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void a(String var1, String var2, String var3, String var4, String var5, String var6, String var7, String var8, String var9) {
      Message var10 = null;

      try {
         (var10 = new Message((byte)42)).writer().writeUTF(var1);
         var10.writer().writeUTF(var2);
         var10.writer().writeUTF(var3);
         var10.writer().writeUTF(var4);
         var10.writer().writeUTF(var5);
         var10.writer().writeUTF(var6);
         var10.writer().writeUTF(var7);
         var10.writer().writeUTF(var8);
         var10.writer().writeUTF(var9);
         this.session.sendMessage(var10);
         return;
      } catch (Exception var15) {
         var15.printStackTrace();
      } finally {
         var10.cleanup();
      }

   }

   public void a(byte var1, MyVector var2) {
      Res.outz("combine");
      Message var8 = null;

      try {
         (var8 = new Message((byte)-81)).writer().writeByte(1);
         var8.writer().writeByte(var2.size());

         for(int var3 = 0; var3 < var2.size(); ++var3) {
            var8.writer().writeByte(((Item)var2.elementAt(var3)).indexUI);
            Res.outz("gui id " + ((Item)var2.elementAt(var3)).indexUI);
         }

         this.session.sendMessage(var8);
         return;
      } catch (Exception e) {
         e.printStackTrace();
      } finally {
         var8.cleanup();
      }

   }

   public void giaodich(byte var1, int var2, byte var3, int var4) {
      Res.outz("giao dich action = " + var1);
      Message var5 = null;

      try {
         (var5 = new Message((byte)-86)).writer().writeByte(var1);
         if (var1 == 0 || var1 == 1) {
            var5.writer().writeInt(var2);
         }

         if (var1 == 2) {
            Res.outz("gui len indxe =" + var3 + " num= " + var4);
            var5.writer().writeByte(var3);
            var5.writer().writeInt(var4);
         }

         if (var1 == 4) {
            var5.writer().writeByte(var3);
         }

         this.session.sendMessage(var5);
         return;
      } catch (Exception var10) {
         var10.printStackTrace();
      } finally {
         var5.cleanup();
      }

   }

   public void sendClientInput(TField[] var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)-125)).writer().writeByte(var1.length);

         for(int var3 = 0; var3 < var1.length; ++var3) {
            var2.writer().writeUTF(var1[var3].getText());
         }

         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void a(byte var1) {
      Message var7 = null;

      try {
         (var7 = new Message((byte)112)).writer().writeByte(0);
         this.session.sendMessage(var7);
         return;
      } catch (Exception e) {
         e.printStackTrace();
      } finally {
         var7.cleanup();
      }

   }

   public void mobCapcha(char var1) {
      Res.outz("cap char c= " + var1);
      Message var2 = null;

      try {
         (var2 = new Message((byte)-85)).writer().writeChar(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void friend(byte var1, int var2) {
      Res.outz("add friend");
      Message var3 = null;

      try {
         (var3 = new Message((byte)-80)).writer().writeByte(var1);
         if (var2 != -1) {
            var3.writer().writeInt(var2);
         }

         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void b(int var1) {
      Res.outz("get ngoc");
      Message var2 = null;

      try {
         (var2 = new Message((byte)-76)).writer().writeByte(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void getPlayerMenu(int var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)-79)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void b(byte var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)-62)).writer().writeByte(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void skill_not_focus(byte var1) {
      Res.outz("Skill not focus so " + var1);
      Message var2 = null;

      try {
         (var2 = new Message((byte)-45)).writer().writeByte(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void clanDonate(int var1) {
      Message var2 = null;

      try {
         Res.outz("CLAN DONATE");
         (var2 = new Message((byte)-54)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void clanMessage(int var1, String var2, int var3) {
      Message var4 = null;

      try {
         Res.outz("CLAN MESSAGE");
         (var4 = new Message((byte)-51)).writer().writeByte(var1);
         if (var1 == 0) {
            var4.writer().writeUTF(var2);
         }

         if (var1 == 2) {
            var4.writer().writeInt(var3);
         }

         this.session.sendMessage(var4);
         return;
      } catch (Exception var9) {
         var9.printStackTrace();
      } finally {
         var4.cleanup();
      }

   }

   public void useItem(byte var1, byte var2, byte var3, short var4) {
      if (Char.myCharz().statusMe != 14) {
         Message var5 = null;

         try {
            (var5 = new Message((byte)-43)).writer().writeByte(var1);
            var5.writer().writeByte(var2);
            var5.writer().writeByte(var3);
            if (var3 == -1) {
               var5.writer().writeShort(var4);
            }

            this.session.sendMessage(var5);
         } catch (Exception var10) {
            var10.printStackTrace();
            return;
         } finally {
            var5.cleanup();
         }

      }
   }

   public void a(int var1, byte var2) {
      Res.outz("JOIN CLAN " + var1);
      Message var3 = null;

      try {
         (var3 = new Message((byte)-49)).writer().writeInt(var1);
         var3.writer().writeByte(var2);
         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void e(int var1) {
      Res.outz("MEMBER CLAN " + var1);
      Message var2 = null;

      try {
         (var2 = new Message((byte)-50)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void a(String var1) {
      Res.outz("send SEARCH CLAN " + var1);
      Message var2 = null;

      try {
         (var2 = new Message((byte)-47)).writer().writeUTF(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void b(int var1, byte var2) {
      Res.outz("REMOTE CLAN id = " + var1 + " role= " + var2);
      Message var3 = null;

      try {
         (var3 = new Message((byte)-56)).writer().writeInt(var1);
         var3.writer().writeByte(var2);
         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void b() {
      Res.outz("LEAVE CLAN");
      Message var1 = null;

      try {
         var1 = new Message((byte)-55);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void a(byte var1, int var2, int var3, int var4) {
      Res.outz("invite action = " + var1 + "layerid= " + var2 + " clanID= " + var3 + " code= " + var4);
      Message var5 = null;

      try {
         (var5 = new Message((byte)-57)).writer().writeByte(var1);
         if (var1 == 0) {
            var5.writer().writeInt(var2);
         }

         if (var1 == 1 || var1 == 2) {
            var5.writer().writeInt(var3);
            var5.writer().writeInt(var4);
         }

         this.session.sendMessage(var5);
         return;
      } catch (Exception var10) {
         var10.printStackTrace();
      } finally {
         var5.cleanup();
      }

   }

   public void a(byte var1, byte var2, String var3) {
      Message var4 = null;

      try {
         (var4 = new Message((byte)-46)).writer().writeByte(var1);
         if (var1 == 2 || var1 == 4) {
            var4.writer().writeByte(var2);
            var4.writer().writeUTF(var3);
            Res.outz("SEND SLOGAN= " + var3);
         }

         this.session.sendMessage(var4);
         return;
      } catch (Exception var9) {
         var9.printStackTrace();
      } finally {
         var4.cleanup();
      }

   }

   public void getItem(byte var1, byte var2) {
      Message var3 = null;

      try {
         (var3 = new Message((byte)-40)).writer().writeByte(var1);
         var3.writer().writeByte(var2);
         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public static Message d(byte var0) throws IOException {
      Message var1;
      (var1 = new Message((byte)-29)).writer().writeByte(var0);
      return var1;
   }

   private static Message j(byte var0) throws IOException {
      Message var1;
      (var1 = new Message((byte)-28)).writer().writeByte(var0);
      return var1;
   }

   public void setClientType() {
      if (Rms.loadRMSInt("clienttype") != -1) {
         mSystem.typeClient = Rms.loadRMSInt("clienttype");
      }

      try {
         Res.outz("setType");
         Message var1;
         (var1 = d((byte)2)).writer().writeByte(mSystem.typeClient);
         var1.writer().writeByte(mGraphics.zoomLevel);
         var1.writer().writeBoolean(false);
         var1.writer().writeInt(GameCanvas.w);
         var1.writer().writeInt(GameCanvas.h);
         var1.writer().writeBoolean(TField.g);
         var1.writer().writeBoolean(GameCanvas.isTouch);
         var1.writer().writeUTF(System.getProperty("microedition.platform") + "|2.3.7");
         InputStream var2;
         if ((var2 = this.getClass().getResourceAsStream("res\\info")) != null) {
            var2.read((byte[])null);
            var1.writer().writeShort(((Object[])null).length);
            var1.writer().write((byte[])null);
            Res.b("write " + ((Object[])null).length + "|2.3.7");
         }

         this.session.sendMessage(var1);
         var1.cleanup();
      } catch (IOException var3) {
         var3.printStackTrace();
      }

   }

   public void sendCheckController() {
      Message var1 = null;

      try {
         var1 = new Message((byte)-120);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
      } finally {
         b = mSystem.currentTimeMillis();
         var1.cleanup();
      }

   }

   public void sendCheckMap() {
      Message var1 = null;

      try {
         var1 = new Message((byte)-121);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
      } finally {
         c = mSystem.currentTimeMillis();
         var1.cleanup();
      }

   }

   public void login(String var1, String var2, String var3, byte var4) {
      Res.outz("Login " + var1 + " " + var2 + " " + var3);

      try {
         Message var5;
         (var5 = d((byte)0)).writer().writeUTF(var1);
         var5.writer().writeUTF(var2);
         var5.writer().writeUTF(var3);
         var5.writer().writeByte(var4);
         var5.writer().writeByte(mResources.language);
         this.session.sendMessage(var5);
         var5.cleanup();
      } catch (IOException var6) {
         var6.printStackTrace();
      }

   }

   public void requestRegister(String var1, String var2, String var3, String var4) {
      Res.outz("Request Register " + var1 + " " + var2 + " " + var4);

      try {
         Message var6;
         (var6 = d((byte)1)).writer().writeUTF(var1);
         var6.writer().writeUTF(var2);
         if (var3 != null && !var3.equals("")) {
            var6.writer().writeUTF(var3);
            var6.writer().writeUTF("a");
         }

         this.session.sendMessage(var6);
         var6.cleanup();
      } catch (IOException var6) {
         var6.printStackTrace();
      }

   }

   public void requestChangeMap() {
      Message var1 = new Message((byte)-23);
      this.session.sendMessage(var1);
      var1.cleanup();
   }

   public void e(byte var1) {
      Message var2 = new Message((byte)-34);

      try {
         var2.writer().writeByte(var1);
         this.session.sendMessage(var2);
         var2.cleanup();
      } catch (Exception var4) {
      }

   }

   public void requestChangeZone(int var1) {
      Message var2 = new Message((byte)21);

      try {
         var2.writer().writeByte(var1);
         this.session.sendMessage(var2);
         var2.cleanup();
      } catch (Exception var4) {
      }

   }

   public void g(int var1) {
      Message var2 = new Message((byte)-78);

      try {
         var2.writer().writeInt(var1);
         this.session.sendMessage(var2);
         var2.cleanup();
      } catch (Exception var4) {
      }

   }

   public void charMove() {
      int var1 = Char.myCharz().cx - Char.myCharz().cxSend;
      int var2 = Char.myCharz().cy - Char.myCharz().cySend;
      if (!Char.ischangingMap && (var1 != 0 || var2 != 0) && !Controller.isStopReadMessage && !Char.myCharz().isTeleport && Char.myCharz().cy > 0 && !Char.myCharz().cN) {
         try {
            Message var4 = new Message((byte)-7);
            Char.myCharz().cxSend = Char.myCharz().cx;
            Char.myCharz().cySend = Char.myCharz().cy;
            Char.myCharz();
            Char.myCharz();
            Char.myCharz();
            Char.myCharz();
            if (TileMap.tileTypeAt(Char.myCharz().cx / TileMap.size, Char.myCharz().cy / TileMap.size) == 0) {
               var4.writer().writeByte(1);
               if (Char.myCharz().ao) {
                  if (!Char.myCharz().bu) {
                     Char var10000 = Char.myCharz();
                     var10000.cMP -= Char.myCharz().cMPGoc / 100 * (Char.myCharz().isMonkey == 1 ? 2 : 1);
                  }

                  if (Char.myCharz().cMP < 0) {
                     Char.myCharz().cMP = 0;
                  }

                  GameScr.gI().bA = true;
                  GameScr.gI().bz = 0;
               }
            } else {
               var4.writer().writeByte(0);
            }

            var4.writer().writeShort(Char.myCharz().cx);
            if (var2 != 0) {
               var4.writer().writeShort(Char.myCharz().cy);
            }

            this.session.sendMessage(var4);
            ++GameScr.L;
            var4.cleanup();
         } catch (Exception var5) {
            var5.printStackTrace();
         }
      }

   }

   public void a(String var1, int var2, int var3) {
      Message var4 = new Message((byte)-28);

      try {
         var4.writer().writeByte(2);
         var4.writer().writeUTF(var1);
         var4.writer().writeByte(var2);
         var4.writer().writeByte(var3);
         Res.outz("name= " + var1 + " gender= " + var2 + " hair=" + var3);
      } catch (Exception var6) {
         var6.printStackTrace();
      }

      this.session.sendMessage(var4);
   }

   public void h(int var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)11)).writer().writeByte(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void saleItem(byte var1, byte var2, short var3) {
      Message var4 = null;

      try {
         (var4 = new Message((byte)7)).writer().writeByte(var1);
         var4.writer().writeByte(var2);
         var4.writer().writeShort(var3);
         this.session.sendMessage(var4);
         return;
      } catch (Exception var9) {
         var9.printStackTrace();
      } finally {
         var4.cleanup();
      }

   }

   public void buyItem(byte var1, int var2, int var3) {
      Message var8 = null;

      try {
         (var8 = new Message((byte)6)).writer().writeByte(var1);
         var8.writer().writeShort(var2);
         this.session.sendMessage(var8);
         return;
      } catch (Exception var9) {
         var9.printStackTrace();
      } finally {
         var8.cleanup();
      }

   }

   public void selectSkill(int var1) {
      Res.outz(Char.myCharz().cName + " SELECT SKILL " + var1);
      Message var2 = null;

      try {
         (var2 = new Message((byte)34)).writer().writeShort(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void a(short var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)-66)).writer().writeShort(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void openUIZone() {
      Message var1 = null;

      try {
         var1 = new Message((byte)29);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void confirmMenu(short var1, byte var2) {
      Res.outz("confirme menu=" + var2 + " npc= " + var1);
      Message var3 = null;

      try {
         (var3 = new Message((byte)32)).writer().writeShort(var1);
         var3.writer().writeByte(var2);
         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void openMenu(int var1) {
      Res.outz("npc id" + var1);
      Message var2 = null;

      try {
         (var2 = new Message((byte)33)).writer().writeShort(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void menu(int var1, int var2, int var3) {
      Message var4 = null;

      try {
         (var4 = new Message((byte)22)).writer().writeByte(var1);
         var4.writer().writeByte(var2);
         var4.writer().writeByte(var3);
         this.session.sendMessage(var4);
         return;
      } catch (Exception var9) {
         var9.printStackTrace();
      } finally {
         var4.cleanup();
      }

   }

   public void b(short var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)27)).writer().writeShort(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void textBoxId(short var1, String var2) {
      Message var3 = null;

      try {
         (var3 = new Message((byte)88)).writer().writeShort(var1);
         var3.writer().writeUTF(var2);
         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void a(Item[] var1) {
      GameCanvas.msgdlg.b();
      Message var2 = null;

      try {
         var2 = new Message((byte)13);

         for(int var3 = 0; var3 < var1.length; ++var3) {
            if (var1[var3] != null) {
               var2.writer().writeByte(var1[var3].indexUI);
            }
         }

         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void k(int var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)37)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void i() {
      Message var1 = null;

      try {
         var1 = new Message((byte)50);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void sendPlayerAttack(MyVector var1, MyVector var2, int var3) {
      try {
         Res.outz("SEND ATTACT vChar=  " + var2.size());
         Message var4 = null;
         if (var3 != 0) {
            Mob var5;
            Char var7;
            if (var1.size() > 0 && var2.size() > 0) {
               if (var3 == 1) {
                  var4 = new Message((byte)-4);
               } else if (var3 == 2) {
                  var4 = new Message((byte)67);
               }

               var4.writer().writeByte(var1.size());

               for(var3 = 0; var3 < var1.size(); ++var3) {
                  var5 = (Mob)var1.elementAt(var3);
                  var4.writer().writeByte(var5.mobId);
               }

               for(var3 = 0; var3 < var2.size(); ++var3) {
                  if ((var7 = (Char)var2.elementAt(var3)) != null) {
                     var4.writer().writeInt(var7.charID);
                  } else {
                     var4.writer().writeInt(-1);
                  }
               }
            } else if (var1.size() > 0) {
               Res.outz("PLAYER ATTACK NPC");
               var4 = new Message((byte)54);

               for(var3 = 0; var3 < var1.size(); ++var3) {
                  if (!(var5 = (Mob)var1.elementAt(var3)).isMobMe) {
                     var4.writer().writeByte(var5.mobId);
                  } else {
                     var4.writer().writeByte(-1);
                     var4.writer().writeInt(var5.mobId);
                  }
               }
            } else if (var2.size() > 0) {
               Res.outz("player attack player ");
               var4 = new Message((byte)-60);

               for(var3 = 0; var3 < var2.size(); ++var3) {
                  var7 = (Char)var2.elementAt(var3);
                  var4.writer().writeInt(var7.charID);
               }
            }

            var4.writer().writeByte((byte)Char.myCharz().cdir);
            if (var4 != null) {
               this.session.sendMessage(var4);
            }
         }
      } catch (Exception var7) {
      }

   }

   public void pickItem(int var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)-20)).writer().writeShort(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void returnTownFromDead() {
      Message var1 = null;

      try {
         var1 = new Message((byte)-15);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void wakeUpFromDead() {
      Message var1 = null;

      try {
         var1 = new Message((byte)-16);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void chat(String var1) {
      Message var2 = null;

      try {
         Res.outz("Send chat " + var1);
         (var2 = new Message((byte)44)).writer().writeUTF(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void l() {
      Message var1 = null;

      try {
         var1 = new Message((byte)-87);
         if (Session_ME.gI2().isConnected() && !Session_ME.gI2().connecting) {
            this.session = Session_ME.gI2();
         } else {
            this.session = Session_ME.gI();
         }

         this.session.sendMessage(var1);
         this.session = Session_ME.gI();
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void m() {
      Message var1 = null;

      try {
         var1 = j((byte)6);
         if (Session_ME.gI2().isConnected() && !Session_ME.gI2().connecting) {
            this.session = Session_ME.gI2();
         } else {
            this.session = Session_ME.gI();
         }

         this.session.sendMessage(var1);
         this.session = Session_ME.gI();
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void n() {
      Message var1 = null;

      try {
         var1 = j((byte)7);
         if (Session_ME.gI2().isConnected() && !Session_ME.gI2().connecting) {
            this.session = Session_ME.gI2();
         } else {
            this.session = Session_ME.gI();
         }

         this.session.sendMessage(var1);
         this.session = Session_ME.gI();
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void o() {
      Message var1 = null;

      try {
         var1 = j((byte)8);
         if (Session_ME.gI2().isConnected() && !Session_ME.gI2().connecting) {
            this.session = Session_ME.gI2();
         } else {
            this.session = Session_ME.gI();
         }

         this.session.sendMessage(var1);
         this.session = Session_ME.gI();
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void clientOk() {
      Message var1 = null;

      try {
         var1 = j((byte)13);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void c(String var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)53)).writer().writeUTF(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void m(int var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)76)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void n(int var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)77)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void a(byte var1, byte var2, int var3) {
      Res.outz("PLAYER VS PLAYER");
      Message var4 = null;

      try {
         (var4 = new Message((byte)-59)).writer().writeByte(var1);
         var4.writer().writeByte(var2);
         var4.writer().writeInt(var3);
         this.session.sendMessage(var4);
         return;
      } catch (Exception var9) {
         var9.printStackTrace();
      } finally {
         var4.cleanup();
      }

   }

   public void requestMaptemplate(int var1) {
      Message var2 = null;

      try {
         (var2 = j((byte)10)).writer().writeByte(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void d(String var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)17)).writer().writeUTF(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void chatPlayer(String var1, int var2) {
      Message var3 = null;

      try {
         (var3 = new Message((byte)-72)).writer().writeInt(var2);
         var3.writer().writeUTF(var1);
         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void chatGlobal(String var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)-71)).writer().writeUTF(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void a(String var1, String var2) {
      Message var3 = null;

      try {
         (var3 = j((byte)16)).writer().writeUTF(var1);
         var3.writer().writeUTF(var2);
         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void b(String var1, int var2) {
      Message var3 = null;

      try {
         (var3 = j((byte)18)).writer().writeInt(var2);
         var3.writer().writeUTF(var1);
         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void p(int var1) {
      GameCanvas.connect();
      Message var2 = null;

      try {
         (var2 = new Message((byte)-67)).writer().writeInt(var1);
         if (Session_ME.gI2().isConnected() && !Session_ME.gI2().connecting) {
            this.session = Session_ME.gI2();
         } else {
            this.session = Session_ME.gI();
         }

         this.session.sendMessage(var2);
         this.session = Session_ME.gI();
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void q(int var1) {
      Message var2 = null;

      try {
         (var2 = j((byte)37)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void r(int var1) {
      Message var2 = null;

      try {
         (var2 = j((byte)41)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void s(int var1) {
      Message var2 = null;

      try {
         (var2 = j((byte)39)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void c(short var1) {
      Res.outz("get image id= " + var1);
      Message var2 = null;

      try {
         (var2 = new Message((byte)-32)).writer().writeShort(var1);
         if (Session_ME.gI2().isConnected() && !Session_ME.gI2().connecting) {
            this.session = Session_ME.gI2();
         } else {
            this.session = Session_ME.gI();
         }

         this.session.sendMessage(var2);
         this.session = Session_ME.gI();
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void getMapOffline() {
      Res.outz("send map offline");
      Message var1 = null;

      try {
         var1 = new Message((byte)-33);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void finishUpdate() {
      Message var1 = null;

      try {
         var1 = new Message((byte)-38);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void t(int var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)-38)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
      } finally {
         var2.cleanup();
      }

   }

   public void finishLoadMap() {
      Res.outz("finishLoadMap");
      Message var1 = null;

      try {
         var1 = new Message((byte)-39);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void f(byte var1) {
      Res.outz("request bag image");
      Message var2 = null;

      try {
         (var2 = new Message((byte)-63)).writer().writeByte(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void f(String var1) {
      Res.outz("Login 2");
      Message var2 = null;

      try {
         (var2 = new Message((byte)-101)).writer().writeUTF(var1);
         var2.writer().writeByte(1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void g(byte var1) {
      Res.outz("request magic tree");
      Message var7 = null;

      try {
         (var7 = new Message((byte)-34)).writer().writeByte(2);
         this.session.sendMessage(var7);
         return;
      } catch (Exception e) {
         e.printStackTrace();
      } finally {
         var7.cleanup();
      }

   }

   public void upPotential(int var1, int var2) {
      Message var3 = null;

      try {
         boolean var4 = true;
         Message var9;
         (var9 = new Message((byte)-30)).writer().writeByte(16);
         var3 = var9;
         var9.writer().writeByte(var1);
         var9.writer().writeShort(var2);
         Res.outz("gửi tăng tiềm năng NUM= " + var2 + " type= " + var1);
         this.session.sendMessage(var9);
         return;
      } catch (Exception var9) {
         var9.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void getResource(byte var1, MyVector var2) {
      Res.outz("request resource action= " + var1);
      Message var7 = null;

      try {
         (var7 = new Message((byte)-74)).writer().writeByte(var1);
         if (Session_ME.gI2().isConnected() && !Session_ME.gI2().connecting) {
            this.session = Session_ME.gI2();
         } else {
            f = true;
            this.session = Session_ME.gI();
         }

         this.session.sendMessage(var7);
         this.session = Session_ME.gI();
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var7.cleanup();
      }

   }

   public void requestMapSelect(int var1) {
      Res.outz("request magic tree");
      Message var2 = null;

      try {
         (var2 = new Message((byte)-91)).writer().writeByte(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void petInfo() {
      Message var1 = null;

      try {
         var1 = new Message((byte)-107);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void a(String var1, byte var2) {
      Message var3 = null;

      try {
         (var3 = new Message((byte)-96)).writer().writeUTF(var1);
         var3.writer().writeByte(var2);
         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void v(int var1) {
      Res.outz("GUI THACH DAUA");
      Message var2 = null;

      try {
         (var2 = new Message((byte)-118)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void b(byte var1, int var2) {
      Res.outz("add friend");
      Message var3 = null;

      try {
         (var3 = new Message((byte)-99)).writer().writeByte(var1);
         if (var1 == 1 || var1 == 2) {
            var3.writer().writeInt(var2);
         }

         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void a(byte var1, int var2, byte var3, int var4, int var5) {
      Message var6 = null;

      try {
         Res.outz("ki gui action= " + var1 + " item id= " + var2);
         (var6 = new Message((byte)-100)).writer().writeByte(var1);
         if (var1 == 0) {
            var6.writer().writeShort(var2);
            var6.writer().writeByte(var3);
            var6.writer().writeInt(var4);
            var6.writer().writeInt(var5);
            Res.outz("ki gui so luong " + var5);
         }

         if (var1 == 1 || var1 == 2) {
            var6.writer().writeShort(var2);
         }

         if (var1 == 3) {
            var6.writer().writeShort(var2);
            var6.writer().writeByte(var3);
            var6.writer().writeInt(var4);
         }

         if (var1 == 4) {
            var6.writer().writeByte(var3);
            var6.writer().writeByte(var4);
            Res.outz("currTab= " + var3 + " page= " + var4);
         }

         if (var1 == 5) {
            var6.writer().writeShort(var2);
         }

         this.session.sendMessage(var6);
         return;
      } catch (Exception var11) {
         var11.printStackTrace();
      } finally {
         var6.cleanup();
      }

   }

   public void getFlag(byte var1, byte var2) {
      Message var3 = null;

      try {
         (var3 = new Message((byte)-103)).writer().writeByte(var1);
         Res.outz("------------service--  " + var1 + "   " + var2);
         if (var1 != 0) {
            var3.writer().writeByte(var2);
         }

         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void w(int var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)-104)).writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void petStatus(byte var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)-108)).writer().writeByte(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void transportNow() {
      Message var1 = null;

      try {
         var1 = new Message((byte)-105);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void i(byte var1) {
      Message var2 = null;

      try {
         Res.outz("FUNSION");
         (var2 = new Message((byte)125)).writer().writeByte(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void a(MyVector var1) {
      Message var2 = null;

      try {
         Res.outz("IMAGE SOURCE size= " + var1.size());
         (var2 = new Message((byte)-111)).writer().writeShort(var1.size());
         if (var1.size() > 0) {
            for(int var3 = 0; var3 < var1.size(); ++var3) {
               Res.outz("gui len str " + ((ImageSource)var1.elementAt(var3)).a);
               var2.writer().writeUTF(((ImageSource)var1.elementAt(var3)).a);
            }
         }

         if (Session_ME.gI2().isConnected() && !Session_ME.gI2().connecting) {
            this.session = Session_ME.gI2();
         } else {
            this.session = Session_ME.gI();
            f = true;
         }

         this.session.sendMessage(var2);
         this.session = Session_ME.gI();
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void a(byte var1, int var2, byte[] var3) {
      Message var8 = null;

      try {
         Res.outz("SERVER DATA");
         (var8 = new Message((byte)-110)).writer().writeByte(1);
         var8.writer().writeInt(var2);
         if (var3 != null) {
            var2 = var3.length;
            var8.writer().writeShort(var2);
            var8.writer().write(var3, 0, var2);
         }

         this.session.sendMessage(var8);
         return;
      } catch (Exception var9) {
         var9.printStackTrace();
      } finally {
         var8.cleanup();
      }

   }

   public void a(byte[] var1) {
      Message var2 = null;

      try {
         var2 = new Message((byte)-113);

         for(int var3 = 0; var3 < GameScr.onScreenSkill.length; ++var3) {
            var2.writer().writeByte(var1[var3]);
         }

         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void v() {
      Message var1 = null;

      try {
         var1 = new Message((byte)-114);
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
         var6.printStackTrace();
      } finally {
         var1.cleanup();
      }

   }

   public void x(int var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)-30)).writer().writeByte(63);
         var2.writer().writeInt(var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void a(int var1, short var2) {
      Message var3 = null;

      try {
         (var3 = new Message((byte)-30)).writer().writeByte(64);
         var3.writer().writeInt(var1);
         var3.writer().writeShort(var2);
         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void g(String var1) {
      Message var2 = null;

      try {
         (var2 = new Message((byte)66)).writer().writeUTF(var1);
         Res.outz(">>>getGetImgByName = " + var1);
         this.session.sendMessage(var2);
         return;
      } catch (Exception var7) {
         var7.printStackTrace();
      } finally {
         var2.cleanup();
      }

   }

   public void c(byte var1, byte var2) {
      Message var3 = new Message((byte)-127);

      try {
         var3.writer().writeByte(var1);
         if (var2 > 0) {
            var3.writer().writeByte(var2);
         }

         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void b(int var1, int var2) {
      Message var3 = new Message((byte)127);

      try {
         var3.writer().writeByte(var1);
         if (var2 != -1) {
            var3.writer().writeShort(var2);
         }

         this.session.sendMessage(var3);
         return;
      } catch (Exception var8) {
         var8.printStackTrace();
      } finally {
         var3.cleanup();
      }

   }

   public void w() {
      Message var1 = new Message((byte)69);

      try {
         this.session.sendMessage(var1);
         return;
      } catch (Exception var6) {
      } finally {
         var1.cleanup();
      }

   }

   public void a(byte var1, byte var2, short var3, short var4) {
      Message var5 = null;

      try {
         (var5 = new Message((byte)-45)).writer().writeByte(20);
         var5.writer().writeByte(var1);
         var5.writer().writeShort(Char.myCharz().cx);
         var5.writer().writeShort(Char.myCharz().cy);
         var5.writer().writeByte(var2);
         var5.writer().writeShort(var3);
         var5.writer().writeShort(var4);
         this.session.sendMessage(var5);
         return;
      } catch (Exception var10) {
      } finally {
         var5.cleanup();
      }

   }
}
