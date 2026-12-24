package nro;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import javax.microedition.lcdui.Image;
import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Modules.AutoBoss;
import mod.Auto.Modules.AutoPets;
import mod.UtilsGame.GameUtils;

public final class Controller implements IMessageHandler {
   private static Controller instance;
   private Message messWait;
   public static boolean isLoadingData = false;
   private float f;
   public static boolean isStopReadMessage;
   public static MyHashTable frameNewBoss = new MyHashTable("frame new boss");

   public static Controller gI() {
      if (instance == null) {
         instance = new Controller();
      }

      return instance;
   }

   public void onConnectOK(boolean var1) {
      Service var5;
      if (var1) {
         System.out.println("connect 1 ok");
         int var6;
         if ((var6 = mSystem.e()) == -1) {
            var6 = ServerListScreen.ipSelect;
         }

         GameMidlet.IP = ServerListScreen.b[var6];
         GameMidlet.PORT = ServerListScreen.e[var6];
         ServerListScreen.t = 2;
         Rms.saveRMSInt("svselect", var6);
         String var7 = GameMidlet.IP + ":" + GameMidlet.PORT;
         Rms.saveRMS("NRIPlink", var7.getBytes());
         Service.gI().setClientType();
         var5 = Service.gI();
      } else {
         var5 = Service.gI();
         if (Rms.loadRMSInt("clienttype") != -1) {
            mSystem.typeClient = Rms.loadRMSInt("clienttype");
         }

         try {
            Res.outz("setType");
            Message var2;
            (var2 = Service.d((byte)2)).writer().writeByte(mSystem.typeClient);
            var2.writer().writeByte(mGraphics.zoomLevel);
            var2.writer().writeBoolean(false);
            var2.writer().writeInt(GameCanvas.w);
            var2.writer().writeInt(GameCanvas.h);
            var2.writer().writeBoolean(TField.g);
            var2.writer().writeBoolean(GameCanvas.isTouch);
            var2.writer().writeUTF(System.getProperty("microedition.platform") + "|2.3.7");
            InputStream var3;
            if ((var3 = var5.getClass().getResourceAsStream("res\\info")) != null) {
               var3.read((byte[])null);
               var2.writer().writeShort(((Object[])null).length);
               var2.writer().write((byte[])null);
               Res.b("write " + ((Object[])null).length + "|2.3.7");
            }

            var5.session = Session_ME.gI2();
            var5.session.sendMessage(var2);
            var5.session = Session_ME.gI();
            var2.cleanup();
         } catch (IOException e) {
            e.printStackTrace();
         }
      }

   }

   public void onConnectionFail(boolean var1) {
      if (!var1) {
         if (GameCanvas.currentScreen == GameCanvas.serverScreen && ServerListScreen.s && !Service.f) {
            ServerListScreen.t = 0;
            GameCanvas.serverScreen.h();
         }

         if (GameCanvas.currentScreen != GameCanvas.loginScr || Service.f) {
            return;
         }
      }

      mSystem.a(var1);
   }

   public void onDisconnected(boolean var1) {
      if (!var1) {
         System.out.println("connect 2 fail");
         if (GameCanvas.currentScreen == GameCanvas.serverScreen && !Service.f) {
            GameCanvas.serverScreen.h();
         }

         if (GameCanvas.currentScreen == GameCanvas.loginScr && !Service.f) {
            mSystem.b(var1);
         }
      } else {
         System.out.println("onDisconnected 1 fail");
         mSystem.b(var1);
      }

   }

   private static void requestItemPlayer(Message msg) {
      try {
         int var1 = msg.reader().readUnsignedByte();
         Item item = GameScr.currentCharViewInfo.arrItemBody[var1];
         item.saleCoinLock = msg.reader().readInt();
         item.sys = msg.reader().readByte();
         item.options = new MyVector("item.options");

         try {
            while(true) {
               item.options.addElement(new ItemOption(msg.reader().readUnsignedByte(), msg.reader().readUnsignedShort()));
            }
         } catch (Exception var4) {
         }
      } catch (Exception var5) {
         var5.printStackTrace();
      }

   }

   public void onMessage(Message msg) {
      mSystem.c();
      GameCanvas.debugSession.removeAllElements();

      try {
         byte var2;
         int var3;
         int var6;
         int var224;
         short var229;
         byte var230;
         int var233;
         Char var10000;
         Res.outz("<<<Read cmd= " + msg.command);
         Controller2.readMessage(msg);
         Char char_;
         String[] var4;
         byte var5;
         short var7;
         int var64;
         int var65;
         int var66;
         int var67;
         byte var68;
         byte var69;
         byte var70;
         int var71;
         byte var73;
         int var74;
         short var76;
         Char var91;
         int var92;
         MyVector var94;
         short var110;
         short var114;
         short var123;
         String var124;
         Npc var126;
         int var133;
         int var134;
         byte var228;
         int var231;
         ClanImage var235;
         int var236;
         Member var238;
         String var242;
         byte var302;
         byte var306;
         int var326;
         int var336;
         int var347;
         ItemMap var350;
         Char[] var362;
         byte b31;
         int num57;
         int num113;
         int num114;
         int num61;
         int num62;
         int num128;
         int num129;
         int mobId3;
         int num126;
         int hp2;
         short num137;
         int friendMoneyGD;
         int num36;
         int num38;
         int num39;
         int num81;
         int num105;
         int num106;
         int b10;
         int num15;
         int var140;
         Member var227;
         boolean var301;
         int var317;
         int var319;
         short var78;
         int var366;
         int var358;
         int var130;
         short var344;
         int var349;
         int param4;
         short b49;
         byte b22;
         int num80;
         byte b37;
         String var356;
         String var128;
         String[] var129;
         label6306:
         switch (msg.command) {
            case -112:
               byte b68 = msg.reader().readByte();
               if (b68 == 0) {
                  b31 = msg.reader().readByte();
                  GameScr.findMobInMap(b31).clearBody();
               }

               if (b68 == 1) {
                  b31 = msg.reader().readByte();
                  GameScr.findMobInMap(b31).setBody(msg.reader().readShort());
               }
            case -111:
            case -110:
            case -109:
            case -108:
            case -106:
            case -105:
            case -104:
            case -103:
            case -102:
            case -101:
            case -100:
            case -89:
            case -78:
            case -75:
            case -73:
            case -72:
            case -71:
            case -58:
            case -56:
            case -55:
            case -54:
            case -49:
            case -48:
            case -40:
            case -39:
            case -38:
            case -33:
            case -27:
            case -23:
            case -17:
            case -16:
            case -15:
            case -13:
            case -12:
            case -11:
            case -10:
            case -9:
            case -8:
            case -7:
            case -6:
            case -5:
            case -3:
            case -2:
            case -1:
            case 3:
            case 4:
            case 5:
            case 8:
            case 9:
            case 10:
            case 12:
            case 13:
            case 14:
            case 15:
            case 16:
            case 17:
            case 18:
            case 19:
            case 21:
            case 22:
            case 23:
            case 25:
            case 26:
            case 28:
            case 30:
            case 31:
            case 34:
            case 35:
            case 36:
            case 37:
            case 42:
            case 44:
            case 45:
            case 48:
            case 49:
            case 51:
            case 52:
            case 53:
            case 55:
            case 59:
            case 60:
            case 61:
            case 67:
            case 70:
            case 71:
            case 72:
            case 73:
            case 74:
            case 75:
            case 76:
            case 77:
            case 78:
            case 79:
            case 80:
            case 89:
            case 91:
            case 93:
            case 95:
            case 96:
            case 97:
            case 98:
            case 99:
            case 100:
            case 101:
            case 102:
            case 103:
            case 104:
            case 105:
            case 106:
            case 107:
            case 108:
            case 109:
            case 110:
            case 111:
            default:
               break;
            case -107:
               b31 = msg.reader().readByte();
               if (b31 == 0) {
                  Char.myCharz().havePet = false;
               }

               if (b31 == 1) {
                  Char.myCharz().havePet = true;
               }

               if (b31 == 2) {
                  InfoDlg.hide();
                  Char.myPetz().head = msg.reader().readShort();
                  Char.myPetz().setDefaultPart();
                  int num56 = msg.reader().readUnsignedByte();
                  Res.outz("num body = " + num56);
                  Char.myPetz().arrItemBody = new Item[num56];

                  short num64;
                  for(num57 = 0; num57 < num56; ++num57) {
                     num64 = msg.reader().readShort();
                     Res.outz("template id= " + num64);
                     if (num64 != -1) {
                        Res.outz("1");
                        Char.myPetz().arrItemBody[num57] = new Item();
                        Char.myPetz().arrItemBody[num57].template = ItemTemplates.get(num64);
                        int num59 = Char.myPetz().arrItemBody[num57].template.type;
                        Char.myPetz().arrItemBody[num57].quantity = msg.reader().readInt();
                        Res.outz("3");
                        Char.myPetz().arrItemBody[num57].info = msg.reader().readUTF();
                        Char.myPetz().arrItemBody[num57].content = msg.reader().readUTF();
                        int num60 = msg.reader().readUnsignedByte();
                        Res.outz("option size= " + num60);
                        if (num60 != 0) {
                           Char.myPetz().arrItemBody[num57].itemOption = new ItemOption[num60];

                           for(num61 = 0; num61 < Char.myPetz().arrItemBody[num57].itemOption.length; ++num61) {
                              num62 = msg.reader().readUnsignedByte();
                              param4 = msg.reader().readUnsignedShort();
                              if (num62 != -1) {
                                 Char.myPetz().arrItemBody[num57].itemOption[num61] = new ItemOption(num62, param4);
                              }
                           }
                        }

                        switch (num59) {
                           case 0:
                              Char.myPetz().body = Char.myPetz().arrItemBody[num57].template.part;
                              break;
                           case 1:
                              Char.myPetz().leg = Char.myPetz().arrItemBody[num57].template.part;
                        }
                     }
                  }

                  Char.myPetz().cHP = msg.readInt();
                  Char.myPetz().cHPFull = msg.readInt();
                  Char.myPetz().cMP = msg.readInt();
                  Char.myPetz().cMPFull = msg.readInt();
                  Char.myPetz().cDamFull = msg.readInt();
                  Char.myPetz().cName = msg.reader().readUTF();
                  Char.myPetz().currStrLevel = msg.reader().readUTF();
                  Char.myPetz().cPower = msg.reader().readLong();
                  Char.myPetz().cTiemNang = msg.reader().readLong();
                  Char.myPetz().petStatus = msg.reader().readByte();
                  Char.myPetz().cStamina = msg.reader().readShort();
                  Char.myPetz().cMaxStamina = msg.reader().readShort();
                  Char.myPetz().cCriticalFull = msg.reader().readByte();
                  Char.myPetz().cDefull = msg.reader().readShort();
                  Char.myPetz().arrPetSkill = new Skill[msg.reader().readByte()];
                  Res.outz("SKILLENT = " + Char.myPetz().arrPetSkill);

                  for(num57 = 0; num57 < Char.myPetz().arrPetSkill.length; ++num57) {
                     num64 = msg.reader().readShort();
                     if (num64 != -1) {
                        Char.myPetz().arrPetSkill[num57] = Skills.get(num64);
                     } else {
                        Char.myPetz().arrPetSkill[num57] = new Skill();
                        Char.myPetz().arrPetSkill[num57].template = null;
                        Char.myPetz().arrPetSkill[num57].moreInfo = msg.reader().readUTF();
                     }
                  }
               }
               break;
            case -99:
               InfoDlg.hide();
               num57 = msg.reader().readByte();
               if (num57 == 0) {
                  GameCanvas.panel.vEnemy.removeAllElements();
                  num113 = msg.reader().readUnsignedByte();

                  for(num114 = 0; num114 < num113; ++num114) {
                     Char char9 = new Char();
                     char9.charID = msg.reader().readInt();
                     char9.head = msg.reader().readShort();
                     char9.headICON = msg.reader().readShort();
                     char9.body = msg.reader().readShort();
                     char9.leg = msg.reader().readShort();
                     char9.bag = msg.reader().readShort();
                     char9.cName = msg.reader().readUTF();
                     InfoItem infoItem4 = new InfoItem(msg.reader().readUTF());
                     boolean flag8 = msg.reader().readBoolean();
                     infoItem4.charInfo = char9;
                     infoItem4.isOnline = flag8;
                     Res.outz("isonline = " + flag8);
                     GameCanvas.panel.vEnemy.addElement(infoItem4);
                  }

                  GameCanvas.panel.setTypeEnemy();
                  GameCanvas.panel.show();
               }
               break;
            case -98:
               num113 = msg.reader().readByte();
               GameCanvas.menu.showMenu = false;
               if (num113 == 0) {
                  GameCanvas.startYesNoDlg(msg.reader().readUTF(), new Command(mResources.YES, GameCanvas.instance, 888397, msg.reader().readUTF()), new Command(mResources.NO, GameCanvas.instance, 888396, (Object)null));
               }
               break;
            case -97:
               Char.myCharz().cNangdong = (long)msg.reader().readInt();
               break;
            case -96:
               num114 = msg.reader().readByte();
               GameCanvas.panel.vTop.removeAllElements();
               String topName = msg.reader().readUTF();
               num61 = msg.reader().readByte();

               for(num62 = 0; num62 < num61; ++num62) {
                  param4 = msg.reader().readInt();
                  num128 = msg.reader().readInt();
                  b49 = msg.reader().readShort();
                  short headICON = msg.reader().readShort();
                  short body = msg.reader().readShort();
                  short leg = msg.reader().readShort();
                  String name = msg.reader().readUTF();
                  String info = msg.reader().readUTF();
                  TopInfo topInfo = new TopInfo();
                  topInfo.rank = param4;
                  topInfo.headID = b49;
                  topInfo.headICON = headICON;
                  topInfo.body = body;
                  topInfo.leg = leg;
                  topInfo.name = name;
                  topInfo.info = info;
                  topInfo.info2 = msg.reader().readUTF();
                  topInfo.pId = num128;
                  GameCanvas.panel.vTop.addElement(topInfo);
               }

               GameCanvas.panel.topName = topName;
               GameCanvas.panel.setTypeTop((byte)num114);
               GameCanvas.panel.show();
               break;
            case -95:
               num62 = msg.reader().readByte();
               Res.outz("type= " + num62);
               if (num62 == 0) {
                  num128 = msg.reader().readInt();
                  num129 = msg.reader().readShort();
                  mobId3 = msg.readInt();
                  if (num128 == Char.myCharz().charID) {
                     Char.myCharz().mobMe = new Mob(num128, false, false, false, false, false, num129, 1, mobId3, (byte)0, mobId3, (short)(Char.myCharz().cx + (Char.myCharz().cdir != 1 ? -40 : 40)), (short)Char.myCharz().cy, (byte)4, (byte)0);
                     Char.myCharz().mobMe.isMobMe = true;
                     EffecMn.addEff(new Effect(18, Char.myCharz().mobMe.x, Char.myCharz().mobMe.y, 2, 10, -1));
                     Char.myCharz().tMobMeBorn = 30;
                     GameScr.vMob.addElement(Char.myCharz().mobMe);
                  } else {
                     char_ = GameScr.findCharInMap(num128);
                     Mob mob7;
                     if (char_ != null) {
                        mob7 = new Mob(num128, false, false, false, false, false, num129, 1, mobId3, (byte)0, mobId3, (short)char_.cx, (short)char_.cy, (byte)4, (byte)0);
                        mob7.isMobMe = true;
                        char_.mobMe = mob7;
                        GameScr.vMob.addElement(char_.mobMe);
                     } else {
                        mob7 = GameScr.findMobInMap(num128);
                        if (mob7 == null) {
                           mob7 = new Mob(num128, false, false, false, false, false, num129, 1, mobId3, (byte)0, mobId3, (short)-100, (short)-100, (byte)4, (byte)0);
                           mob7.isMobMe = true;
                           GameScr.vMob.addElement(mob7);
                        }
                     }
                  }
               }

               if (num62 == 1) {
                  num128 = msg.reader().readInt();
                  b49 = msg.reader().readByte();
                  Res.outz("mod attack id= " + num128);
                  if (num128 == Char.myCharz().charID) {
                     if (GameScr.findMobInMap((int)b49) != null) {
                        Char.myCharz().mobMe.attackOtherMob(GameScr.findMobInMap((int)b49));
                     }
                  } else {
                     char_ = GameScr.findCharInMap(num128);
                     if (char_ != null && GameScr.findMobInMap((int)b49) != null) {
                        char_.mobMe.attackOtherMob(GameScr.findMobInMap((int)b49));
                     }
                  }
               }

               Mob mob;
               if (num62 == 2) {
                  num128 = msg.reader().readInt();
                  num129 = msg.reader().readInt();
                  mobId3 = msg.readInt();
                  num126 = msg.readInt();
                  if (num128 == Char.myCharz().charID) {
                     Res.outz("mob dame= " + mobId3);
                     char_ = GameScr.findCharInMap(num129);
                     if (char_ != null) {
                        if (Char.myCharz().mobMe.isBusyAttackSomeOne) {
                           char_.doInjure(mobId3, 0, false, true);
                        } else {
                           Char.myCharz().mobMe.dame = mobId3;
                           Char.myCharz().mobMe.setAttack(char_);
                        }
                     }
                  } else {
                     mob = GameScr.findMobInMap(num128);
                     if (mob != null) {
                        if (num129 == Char.myCharz().charID) {
                           if (mob.isBusyAttackSomeOne) {
                              Char.myCharz().doInjure(mobId3, 0, false, true);
                           } else {
                              mob.dame = mobId3;
                              mob.setAttack(Char.myCharz());
                           }
                        } else {
                           char_ = GameScr.findCharInMap(num129);
                           if (char_ != null) {
                              if (mob.isBusyAttackSomeOne) {
                                 char_.doInjure(mobId3, 0, false, true);
                              } else {
                                 mob.dame = mobId3;
                                 mob.setAttack(char_);
                              }
                           }
                        }
                     }
                  }
               }

               if (num62 == 3) {
                  num128 = msg.reader().readInt();
                  num129 = msg.reader().readInt();
                  mobId3 = msg.readInt();
                  num126 = msg.readInt();
                  char_ = null;
                  char_ = Char.myCharz().charID != num128 ? GameScr.findCharInMap(num128) : Char.myCharz();
                  if (char_ != null) {
                     mob = GameScr.findMobInMap(num129);
                     if (char_.mobMe != null) {
                        char_.mobMe.attackOtherMob(mob);
                     }

                     if (mob != null) {
                        mob.hp = mobId3;
                        mob.updateHp_bar();
                        if (num126 == 0) {
                           mob.x = mob.xFirst;
                           mob.y = mob.yFirst;
                           GameScr.startFlyText(mResources.miss, mob.x, mob.y - mob.h, 0, -2, mFont.MISS);
                        } else {
                           GameScr.startFlyText("-" + num126, mob.x, mob.y - mob.h, 0, -2, mFont.ORANGE);
                        }
                     }
                  }
               }

               if (num62 == 4) {
               }

               if (num62 == 5) {
                  num128 = msg.reader().readInt();
                  b49 = msg.reader().readByte();
                  mobId3 = msg.reader().readInt();
                  num126 = msg.readInt();
                  hp2 = msg.readInt();
                  char_ = null;
                  char_ = num128 != Char.myCharz().charID ? GameScr.findCharInMap(num128) : Char.myCharz();
                  if (char_ == null) {
                     return;
                  }

                  if ((TileMap.tileTypeAtPixel(char_.cx, char_.cy) & 2) == 2) {
                     char_.setSkillPaint(GameScr.sks[b49], 0);
                  } else {
                     char_.setSkillPaint(GameScr.sks[b49], 1);
                  }

                  Mob mob8 = GameScr.findMobInMap(mobId3);
                  if (char_.cx <= mob8.x) {
                     char_.cdir = 1;
                  } else {
                     char_.cdir = -1;
                  }

                  char_.mobFocus = mob8;
                  mob8.hp = hp2;
                  mob8.updateHp_bar();
                  GameCanvas.debug("SA83v2", 2);
                  if (num126 == 0) {
                     mob8.x = mob8.xFirst;
                     mob8.y = mob8.yFirst;
                     GameScr.startFlyText(mResources.miss, mob8.x, mob8.y - mob8.h, 0, -2, mFont.MISS);
                  } else {
                     GameScr.startFlyText("-" + num126, mob8.x, mob8.y - mob8.h, 0, -2, mFont.ORANGE);
                  }
               }

               if (num62 == 6) {
                  num128 = msg.reader().readInt();
                  if (num128 == Char.myCharz().charID) {
                     Char.myCharz().mobMe.startDie();
                  } else {
                     char_ = GameScr.findCharInMap(num128);
                     char_.mobMe.startDie();
                  }
               }

               if (num62 == 7) {
                  num128 = msg.reader().readInt();
                  if (num128 == Char.myCharz().charID) {
                     Char.myCharz().mobMe = null;

                     for(num129 = 0; num129 < GameScr.vMob.size(); ++num129) {
                        if (((Mob)GameScr.vMob.elementAt(num129)).mobId == num128) {
                           GameScr.vMob.removeElementAt(num129);
                        }
                     }
                  } else {
                     char_ = GameScr.findCharInMap(num128);

                     for(num129 = 0; num129 < GameScr.vMob.size(); ++num129) {
                        if (((Mob)GameScr.vMob.elementAt(num129)).mobId == num128) {
                           GameScr.vMob.removeElementAt(num129);
                        }
                     }

                     if (char_ != null) {
                        char_.mobMe = null;
                     }
                  }
               }
               break;
            case -94:
               while(true) {
                  if (msg.reader().available() <= 0) {
                     break label6306;
                  }

                  num129 = msg.reader().readShort();
                  mobId3 = msg.reader().readInt();

                  for(num126 = 0; num126 < Char.myCharz().vSkill.size(); ++num126) {
                     Skill skill = (Skill)Char.myCharz().vSkill.elementAt(num126);
                     if (skill != null && skill.skillId == num129) {
                        if (mobId3 < skill.coolDown) {
                           skill.lastTimeUseThisSkill = mSystem.currentTimeMillis() - (long)(skill.coolDown - mobId3);
                        }

                        Res.outz("1 chieu id= " + skill.template.id + " cooldown= " + mobId3 + " curr cool down= " + skill.coolDown);
                     }
                  }
               }
            case -93:
               num129 = msg.reader().readShort();
               BgItem.newSmallVersion = new byte[num129];

               for(mobId3 = 0; mobId3 < num129; ++mobId3) {
                  BgItem.newSmallVersion[mobId3] = msg.reader().readByte();
               }
            case -92:
               mSystem.typeClient = msg.reader().readByte();
               int prevClientType = Rms.loadRMSInt("clienttype");
               String curResVer = Rms.loadRMSString("ResVersion");
               boolean hasResVer = curResVer != null && !curResVer.equals("");
               if (hasResVer && prevClientType != -1 && prevClientType != mSystem.typeClient) {
                  Rms.clearAll();
                  Rms.saveRMSInt("clienttype", mSystem.typeClient);
                  Rms.saveRMSInt("lastZoomlevel", mGraphics.zoomLevel);
                  GameCanvas.startOK(mResources.plsRestartGame, 8885, (Object)null);
               } else {
                  Rms.saveRMSInt("clienttype", mSystem.typeClient);
                  Rms.saveRMSInt("lastZoomlevel", mGraphics.zoomLevel);
               }
               break;
            case -91:
               mobId3 = msg.reader().readByte();
               GameCanvas.panel.mapNames = new String[mobId3];
               GameCanvas.panel.planetNames = new String[mobId3];

               for(num126 = 0; num126 < mobId3; ++num126) {
                  GameCanvas.panel.mapNames[num126] = msg.reader().readUTF();
                  GameCanvas.panel.planetNames[num126] = msg.reader().readUTF();
               }

               GameCanvas.panel.setTypeMapTrans();
               GameCanvas.panel.show();
               break;
            case -90:
               num126 = msg.reader().readByte();
               hp2 = msg.reader().readInt();
               Res.outz("===> UPDATE_BODY:    type = " + num126);
               char_ = Char.myCharz().charID != hp2 ? GameScr.findCharInMap(hp2) : Char.myCharz();
               if (num126 != -1) {
                  short num135 = msg.reader().readShort();
                  short num136 = msg.reader().readShort();
                  num137 = msg.reader().readShort();
                  b22 = msg.reader().readByte();
                  if (char_ != null) {
                     if (char_.charID == hp2) {
                        char_.isMask = true;
                        char_.isMonkey = b22;
                        if (char_.isMonkey != 0) {
                           char_.isWaitMonkey = false;
                           char_.isLockMove = false;
                        }
                     } else if (char_ != null) {
                        char_.isMask = true;
                        char_.isMonkey = b22;
                     }

                     if (num135 != -1) {
                        char_.head = num135;
                     }

                     if (num136 != -1) {
                        char_.body = num136;
                     }

                     if (num137 != -1) {
                        char_.leg = num137;
                     }
                  }
               }

               if (num126 == -1 && char_ != null) {
                  char_.isMask = false;
                  char_.isMonkey = 0;
               }

               if (char_ == null) {
               }
               break;
            case -88:
               GameCanvas.endDlg();
               GameCanvas.serverScreen.switchToMe();
               break;
            case -87:
               Res.outz("GET UPDATE_DATA " + msg.reader().available() + " bytes");
               msg.reader().mark(100000);
               createData(msg.reader(), true);
               msg.reader().reset();
               byte[] data3 = new byte[msg.reader().available()];
               msg.reader().readFully(data3);
               byte[] data4 = new byte[]{GameScr.vcData};
               Rms.saveRMS("NRdataVersion", data4);
               LoginScr.isUpdateData = false;
               if (GameScr.vsData == GameScr.vcData && GameScr.vsMap == GameScr.vcMap && GameScr.vsSkill == GameScr.vcSkill && GameScr.vsItem == GameScr.vcItem) {
                  Res.outz(GameScr.vsData + "," + GameScr.vsMap + "," + GameScr.vsSkill + "," + GameScr.vsItem);
                  GameScr.gI();
                  GameScr.readDart();
                  GameScr.gI();
                  GameScr.readEfect();
                  GameScr.gI();
                  GameScr.readArrow();
                  GameScr.gI();
                  GameScr.readSkill();
                  Service.gI().clientOk();
                  return;
               }
               break;
            case -86:
               num137 = msg.reader().readByte();
               Res.outz("server gui ve giao dich action = " + num137);
               if (num137 == 0) {
                  friendMoneyGD = msg.reader().readInt();
                  GameScr.gI().giaodich(friendMoneyGD);
               }

               if (num137 == 1) {
                  friendMoneyGD = msg.reader().readInt();
                  Char char5 = GameScr.findCharInMap(friendMoneyGD);
                  if (char5 == null) {
                     return;
                  }

                  GameCanvas.panel.setTypeGiaoDich(char5);
                  GameCanvas.panel.show();
                  Service.gI().getPlayerMenu(friendMoneyGD);
               }

               if (num137 == 2) {
                  b22 = msg.reader().readByte();

                  for(num36 = 0; num36 < GameCanvas.panel.vMyGD.size(); ++num36) {
                     Item item = (Item)GameCanvas.panel.vMyGD.elementAt(num36);
                     if (item.indexUI == b22) {
                        GameCanvas.panel.vMyGD.removeElement(item);
                        break;
                     }
                  }
               }

               if (num137 == 5) {
               }

               if (num137 == 6) {
                  GameCanvas.panel.isFriendLock = true;
                  if (GameCanvas.panel2 != null) {
                     GameCanvas.panel2.isFriendLock = true;
                  }

                  GameCanvas.panel.vFriendGD.removeAllElements();
                  if (GameCanvas.panel2 != null) {
                     GameCanvas.panel2.vFriendGD.removeAllElements();
                  }

                  friendMoneyGD = msg.reader().readInt();
                  byte b23 = msg.reader().readByte();
                  Res.outz("item size = " + b23);
                  int num37 = 0;

                  while(true) {
                     if (num37 >= b23) {
                        if (GameCanvas.panel2 != null) {
                           GameCanvas.panel2.setTabGiaoDich(false);
                           GameCanvas.panel2.friendMoneyGD = friendMoneyGD;
                        } else {
                           GameCanvas.panel.friendMoneyGD = friendMoneyGD;
                           if (GameCanvas.panel.currentTabIndex == 2) {
                              GameCanvas.panel.setTabGiaoDich(false);
                           }
                        }
                        break;
                     }

                     Item item2 = new Item();
                     item2.template = ItemTemplates.get(msg.reader().readShort());
                     item2.quantity = msg.reader().readInt();
                     num38 = msg.reader().readUnsignedByte();
                     if (num38 != 0) {
                        item2.itemOption = new ItemOption[num38];

                        for(num39 = 0; num39 < item2.itemOption.length; ++num39) {
                           num80 = msg.reader().readUnsignedByte();
                           num81 = msg.reader().readUnsignedShort();
                           if (num80 != -1) {
                              item2.itemOption[num39] = new ItemOption(num80, num81);
                              item2.compare = GameCanvas.panel.getCompare(item2);
                           }
                        }
                     }

                     if (GameCanvas.panel2 != null) {
                        GameCanvas.panel2.vFriendGD.addElement(item2);
                     } else {
                        GameCanvas.panel.vFriendGD.addElement(item2);
                     }

                     ++num37;
                  }
               }

               if (num137 == 7) {
                  InfoDlg.hide();
                  if (GameCanvas.panel.isShow) {
                     GameCanvas.panel.hide();
                  }
               }
               break;
            case -85:
               Res.outz("CAP CHAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA");
               friendMoneyGD = msg.reader().readByte();
               if (friendMoneyGD == 0) {
                  num36 = msg.reader().readUnsignedShort();
                  Res.outz("lent =" + num36);
                  byte[] data = new byte[num36];
                  msg.reader().read(data, 0, num36);
                  GameScr.imgCapcha = Image.createImage(data, 0, num36);
                  GameScr.gI().keyInput = "-----";
                  GameScr.gI().strCapcha = msg.reader().readUTF();
                  GameScr.gI().keyCapcha = new int[GameScr.gI().strCapcha.length()];
                  GameScr.gI().mobCapcha = new Mob();
                  GameScr.gI().right = null;
               }

               if (friendMoneyGD == 1) {
                  MobCapcha.isAttack = true;
               }

               if (friendMoneyGD == 2) {
                  MobCapcha.explode = true;
                  GameScr.gI().right = GameScr.gI().cmdFocus;
               }
               break;
            case -84:
               num36 = msg.reader().readUnsignedByte();
               Mob mob5 = null;

               try {
                  mob5 = (Mob)GameScr.vMob.elementAt(num36);
               } catch (Exception var244) {
               }

               if (mob5 != null) {
                  mob5.maxHp = msg.reader().readInt();
               }
               break;
            case -83:
               byte b38 = msg.reader().readByte();
               if (b38 == 0) {
                  num38 = msg.reader().readShort();
                  int bgRID = msg.reader().readShort();
                  num80 = msg.reader().readUnsignedByte();
                  num81 = msg.reader().readInt();
                  String text3 = msg.reader().readUTF();
                  int num94 = msg.reader().readShort();
                  int num95 = msg.reader().readShort();
                  byte b39 = msg.reader().readByte();
                  if (b39 == 1) {
                     GameScr.gI().isRongNamek = true;
                  } else {
                     GameScr.gI().isRongNamek = false;
                  }

                  GameScr.gI().xR = num94;
                  GameScr.gI().yR = num95;
                  Res.outz("xR= " + num94 + " yR= " + num95 + " +++++++++++++++++++++++++++++++++++++++");
                  if (Char.myCharz().charID == num81) {
                     GameCanvas.panel.hideNow();
                     GameScr.gI().activeRongThanEff(true);
                  } else if (TileMap.mapID == num38 && TileMap.zoneID == num80) {
                     GameScr.gI().activeRongThanEff(false);
                  } else if (mGraphics.zoomLevel > 1) {
                     GameScr.gI().doiMauTroi();
                  }

                  GameScr.gI().mapRID = num38;
                  GameScr.gI().zoneRID = num80;
               }

               if (b38 == 1) {
                  Res.outz("map RID = " + GameScr.gI().mapRID + " zone RID= " + GameScr.gI().zoneRID);
                  Res.outz("map ID = " + TileMap.mapID + " zone ID= " + TileMap.zoneID);
                  if (TileMap.mapID == GameScr.gI().mapRID && TileMap.zoneID == GameScr.gI().zoneRID) {
                     GameScr.gI().hideRongThanEff();
                  } else {
                     GameScr.gI().isRongThanXuatHien = false;
                     if (GameScr.gI().isRongNamek) {
                        GameScr.gI().isRongNamek = false;
                     }
                  }
               }

               if (b38 != 2) {
               }
               break;
            case -82:
               num38 = msg.reader().readByte();
               TileMap.tileIndex = new int[num38][][];
               TileMap.tileType = new int[num38][];
               num39 = 0;

               while(true) {
                  if (num39 >= num38) {
                     break label6306;
                  }

                  byte b41 = msg.reader().readByte();
                  TileMap.tileType[num39] = new int[b41];
                  TileMap.tileIndex[num39] = new int[b41][];

                  for(num81 = 0; num81 < b41; ++num81) {
                     TileMap.tileType[num39][num81] = msg.reader().readInt();
                     b37 = msg.reader().readByte();
                     TileMap.tileIndex[num39][num81] = new int[b37];

                     for(num105 = 0; num105 < b37; ++num105) {
                        TileMap.tileIndex[num39][num81][num105] = msg.reader().readByte();
                     }
                  }

                  ++num39;
               }
            case -81:
               num39 = msg.reader().readByte();
               if (num39 == 0) {
                  String src = msg.reader().readUTF();
                  String src2 = msg.reader().readUTF();
                  GameCanvas.panel.setTypeCombine();
                  GameCanvas.panel.combineInfo = mFont.tahoma_7b_blue.splitFontArray(src, Panel.WIDTH_PANEL);
                  GameCanvas.panel.combineTopInfo = mFont.tahoma_7.splitFontArray(src2, Panel.WIDTH_PANEL);
                  GameCanvas.panel.show();
               }

               if (num39 == 1) {
                  GameCanvas.panel.vItemCombine.removeAllElements();
                  num80 = msg.reader().readByte();
                  num81 = 0;

                  while(true) {
                     if (num81 >= num80) {
                        if (GameCanvas.panel.isShow) {
                           GameCanvas.panel.setTabCombine();
                        }
                        break;
                     }

                     b37 = msg.reader().readByte();

                     for(num105 = 0; num105 < Char.myCharz().arrItemBag.length; ++num105) {
                        Item item3 = Char.myCharz().arrItemBag[num105];
                        if (item3 != null && item3.indexUI == b37) {
                           item3.isSelect = true;
                           GameCanvas.panel.vItemCombine.addElement(item3);
                        }
                     }

                     ++num81;
                  }
               }

               if (num39 == 2) {
                  GameCanvas.panel.combineSuccess = 0;
                  GameCanvas.panel.setCombineEff(0);
               }

               if (num39 == 3) {
                  GameCanvas.panel.combineSuccess = 1;
                  GameCanvas.panel.setCombineEff(0);
               }

               if (num39 == 4) {
                  num80 = msg.reader().readShort();
                  GameCanvas.panel.iconID3 = (short)num80;
                  GameCanvas.panel.combineSuccess = 0;
                  GameCanvas.panel.setCombineEff(1);
               }

               if (num39 == 5) {
                  num80 = msg.reader().readShort();
                  GameCanvas.panel.iconID3 = (short)num80;
                  GameCanvas.panel.combineSuccess = 0;
                  GameCanvas.panel.setCombineEff(2);
               }

               if (num39 == 6) {
                  num80 = msg.reader().readShort();
                  short iconID4 = msg.reader().readShort();
                  GameCanvas.panel.combineSuccess = 0;
                  GameCanvas.panel.setCombineEff(3);
                  GameCanvas.panel.iconID1 = (short)num80;
                  GameCanvas.panel.iconID3 = iconID4;
               }

               if (num39 == 7) {
                  num80 = msg.reader().readShort();
                  GameCanvas.panel.iconID3 = (short)num80;
                  GameCanvas.panel.combineSuccess = 0;
                  GameCanvas.panel.setCombineEff(4);
               }

               if (num39 == 8) {
                  GameCanvas.panel.iconID3 = -1;
                  GameCanvas.panel.combineSuccess = 1;
                  GameCanvas.panel.setCombineEff(4);
               }

               num80 = 21;

               try {
                  num80 = msg.reader().readShort();
               } catch (Exception var243) {
               }

               num81 = 0;

               while(true) {
                  if (num81 >= GameScr.vNpc.size()) {
                     break label6306;
                  }

                  Npc npc3 = (Npc)GameScr.vNpc.elementAt(num81);
                  if (npc3.template.npcTemplateId == num80) {
                     GameCanvas.panel.xS = npc3.cx - GameScr.cmx;
                     GameCanvas.panel.yS = npc3.cy - GameScr.cmy;
                     GameCanvas.panel.idNPC = num80;
                     break label6306;
                  }

                  ++num81;
               }
            case -80:
               num81 = msg.reader().readByte();
               InfoDlg.hide();
               if (num81 == 0) {
                  GameCanvas.panel.vFriend.removeAllElements();
                  int num101 = msg.reader().readUnsignedByte();

                  for(num105 = 0; num105 < num101; ++num105) {
                     Char char8 = new Char();
                     char8.charID = msg.reader().readInt();
                     char8.head = msg.reader().readShort();
                     char8.headICON = msg.reader().readShort();
                     char8.body = msg.reader().readShort();
                     char8.leg = msg.reader().readShort();
                     char8.bag = msg.reader().readUnsignedByte();
                     char8.cName = msg.reader().readUTF();
                     boolean isOnline = msg.reader().readBoolean();
                     InfoItem infoItem = new InfoItem(mResources.power + ": " + msg.reader().readUTF());
                     infoItem.charInfo = char8;
                     infoItem.isOnline = isOnline;
                     GameCanvas.panel.vFriend.addElement(infoItem);
                  }

                  GameCanvas.panel.setTypeFriend();
                  GameCanvas.panel.show();
               }

               MyVector vFriend2;
               InfoItem infoItem3;
               if (num81 == 3) {
                  vFriend2 = GameCanvas.panel.vFriend;
                  num105 = msg.reader().readInt();
                  Res.outz("online offline id=" + num105);

                  for(num106 = 0; num106 < vFriend2.size(); ++num106) {
                     infoItem3 = (InfoItem)vFriend2.elementAt(num106);
                     if (infoItem3.charInfo != null && infoItem3.charInfo.charID == num105) {
                        Res.outz("online= " + infoItem3.isOnline);
                        infoItem3.isOnline = msg.reader().readBoolean();
                        break;
                     }
                  }
               }

               if (num81 == 2) {
                  vFriend2 = GameCanvas.panel.vFriend;
                  num105 = msg.reader().readInt();

                  for(num106 = 0; num106 < vFriend2.size(); ++num106) {
                     infoItem3 = (InfoItem)vFriend2.elementAt(num106);
                     if (infoItem3.charInfo != null && infoItem3.charInfo.charID == num105) {
                        vFriend2.removeElement(infoItem3);
                        break;
                     }
                  }

                  if (GameCanvas.panel.isShow) {
                     GameCanvas.panel.setTabFriend();
                  }
               }
               break;
            case -79:
               InfoDlg.hide();
               num106 = msg.reader().readInt();
               Char charMenu = GameCanvas.panel.charMenu;
               if (charMenu == null) {
                  return;
               }

               charMenu.cPower = msg.reader().readLong();
               charMenu.currStrLevel = msg.reader().readUTF();
               break;
            case -77:
               short num89 = msg.reader().readShort();
               SmallImage.newSmallVersion = new byte[num89];
               SmallImage.maxSmall = num89;
               SmallImage.imgNew = new Small[num89];
               b10 = 0;

               while(true) {
                  if (b10 >= num89) {
                     break label6306;
                  }

                  SmallImage.newSmallVersion[b10] = msg.reader().readByte();
                  ++b10;
               }
            case -76:
               b10 = msg.reader().readByte();
               if (b10 == 0) {
                  byte b11 = msg.reader().readByte();
                  if (b11 <= 0) {
                     return;
                  }

                  Char.myCharz().arrArchive = new Archivement[b11];

                  for(int l = 0; l < b11; ++l) {
                     Char.myCharz().arrArchive[l] = new Archivement();
                     Char.myCharz().arrArchive[l].info1 = l + 1 + ". " + msg.reader().readUTF();
                     Char.myCharz().arrArchive[l].info2 = msg.reader().readUTF();
                     Char.myCharz().arrArchive[l].money = msg.reader().readShort();
                     Char.myCharz().arrArchive[l].isFinish = msg.reader().readBoolean();
                     Char.myCharz().arrArchive[l].isRecieve = msg.reader().readBoolean();
                  }

                  GameCanvas.panel.setTypeArchivement();
                  GameCanvas.panel.show();
               } else if (b10 == 1) {
                  num15 = msg.reader().readUnsignedByte();
                  if (Char.myCharz().arrArchive[num15] != null) {
                     Char.myCharz().arrArchive[num15].isRecieve = true;
                  }
               }
               break;
            case -74:
               if (ServerListScreen.stopDownload) {
                  return;
               }

               if ((var2 = msg.reader().readByte()) == 0) {
                  var3 = msg.reader().readInt();
                  if ((var233 = (var242 = Rms.loadRMSString("ResVersion")) != null && var242 != "" ? Integer.parseInt(var242) : -1) != -1 && var233 == var3) {
                     Res.outz("login ngay");
                     SmallImage.loadBigRMS();
                     SplashScr.imgLogo = null;
                     ServerListScreen.loadScreen = true;
                     if (GameCanvas.currentScreen != GameCanvas.loginScr) {
                        GameCanvas.serverScreen.switchToMe();
                     }
                  } else {
                     GameCanvas.serverScreen.show2();
                  }
               }

               if (var2 == 1) {
                  ServerListScreen.demPercent = 0;
                  ServerListScreen.percent = 0;
                  ServerListScreen.bigOk = false;
                  isLoadingData = true;
                  ServerListScreen.nBig = msg.reader().readShort();
                  if (ServerListScreen.nBig < 1) {
                     ServerListScreen.nBig = 1;
                  }
                  Service.gI().getResource((byte)2, (MyVector)null);
               }

               if (var2 == 2) {
                  try {
                     isLoadingData = true;
                     GameCanvas.endDlg();
                     var4 = Res.a(msg.reader().readUTF(), "/", 0);
                     String var262 = "x" + mGraphics.zoomLevel + var4[var4.length - 1];
                     var6 = msg.reader().readInt();
                     if (var6 < 0) {
                        Res.outz("CMD -74 invalid len for " + var262 + ": " + var6);
                     } else {
                        byte[] var265 = new byte[var6];
                        msg.reader().read(var265, 0, var6);
                        Res.outz("path save= " + var262 + " data save lent= " + var265.length + " === " + ServerListScreen.percent + "% " + ServerListScreen.nBig);
                        Rms.saveRMS(var262, var265);
                        ++ServerListScreen.demPercent;
                        if (ServerListScreen.nBig > 0) {
                           int calcPct = ServerListScreen.demPercent * 100 / ServerListScreen.nBig;
                           ServerListScreen.percent = calcPct > 99 ? 99 : calcPct;
                        }
                     }
                     if (mSystem.typeClient != 5) {
                     }
                  } catch (Exception e) {
                     Res.outz("CMD -74 file save failed: " + e.toString());
                  }
               }

               if (var2 == 3) {
                  ServerListScreen.percent = 100;
                  ServerListScreen.bigOk = true;
                  isLoadingData = false;
                  var3 = msg.reader().readInt();
                  Res.outz("last version= " + var3);
                  Rms.saveRMSString("ResVersion", String.valueOf(var3));
                  Service.gI().getResource((byte)3, (MyVector)null);
                  GameCanvas.endDlg();
                  SplashScr.imgLogo = null;
                  SmallImage.loadBigRMS();
                  System.gc();
                  ServerListScreen.loadScreen = true;
                  GameScr.gI().loadGameScr();
                  if (GameCanvas.currentScreen != GameCanvas.loginScr) {
                     GameCanvas.serverScreen.switchToMe();
                  }
               }
               break;
            case -70:
               Res.outz("BIG MESSAGE .......................................");
               GameCanvas.endDlg();
               num15 = msg.reader().readShort();
               String var120 = msg.reader().readUTF();
               Npc var121;
               (var121 = new Npc(-1, 0, 0, 0, 0, 0)).avatar = num15;
               ChatPopup.a(var120, 100000, var121);
               byte var122;
               if ((var122 = msg.reader().readByte()) == 0) {
                  ChatPopup.serverChatPopUp.k = new Command(mResources.CLOSE, ChatPopup.serverChatPopUp, 1001, (Object)null);
                  ChatPopup.serverChatPopUp.k.x = GameCanvas.w / 2 - 35;
                  ChatPopup.serverChatPopUp.k.y = GameCanvas.h - 35;
               }

               if (var122 == 1) {
                  String var353 = msg.reader().readUTF();
                  var124 = msg.reader().readUTF();
                  ChatPopup.serverChatPopUp.k = new Command(var124, ChatPopup.serverChatPopUp, 1000, var353);
                  ChatPopup.serverChatPopUp.k.x = GameCanvas.w / 2 - 75;
                  ChatPopup.serverChatPopUp.k.y = GameCanvas.h - 35;
                  ChatPopup.serverChatPopUp.l = new Command(mResources.CLOSE, ChatPopup.serverChatPopUp, 1001, (Object)null);
                  ChatPopup.serverChatPopUp.l.x = GameCanvas.w / 2 + 11;
                  ChatPopup.serverChatPopUp.l.y = GameCanvas.h - 35;
               }
               break;
            case -69:
               Char.myCharz().cMaxStamina = msg.reader().readShort();
               break;
            case -68:
               Char.myCharz().cStamina = msg.reader().readShort();
               break;
            case -67:
               ++this.f;
               var74 = msg.reader().readInt();

               byte[] var330;
               try {
                  var330 = NinjaUtil.a(msg);
                  if (SmallImage.imgNew != null) {
                     SmallImage.imgNew[var74].img = createImage(var330);
                  }
               } catch (Exception var249) {
                  var330 = null;
                  if (SmallImage.imgNew != null && SmallImage.imgNew[var74] != null) {
                     SmallImage.imgNew[var74].img = Image.createRGBImage(new int[]{-2013265920}, 1, 1, true);
                  }
               }

               if (var330 != null) {
                  Rms.saveRMS(mGraphics.zoomLevel + "Small" + var74, var330);
               }
               break;
            case -66:
               var76 = msg.reader().readShort();
               byte[] var331 = NinjaUtil.a(msg);
               EffectData var332 = Effect.a(var76);
               byte var79;
               if ((var79 = msg.reader().readByte()) == 0) {
                  var332.a(var331);
               } else {
                  var332.a(var331, var79);
               }

               byte[] var80 = NinjaUtil.a(msg);
               var332.a = Image.createImage(var80, 0, var80.length);
               break;
            case -65:
               InfoDlg.hide();
               int num82 = msg.reader().readInt();
               byte b = msg.reader().readByte();
               Res.outz("TELEPORT ..................................................." + b);
               if (b != 0) {
                  if (Char.myCharz().charID == num82) {
                     GameScr.gI().center = null;
                     if (b == 0 || b == 1 || b == 3) {
                        new Teleport(Char.myCharz().cx, Char.myCharz().cy, Char.myCharz().head, Char.myCharz().cdir, 0, true, b != 1 ? b : Char.myCharz().cgender);
                     }
                  } else {
                     Char obj6 = GameScr.findCharInMap(num82);
                     if ((b == 0 || b == 1 || b == 3) && obj6 != null) {
                        obj6.isTeleport1 = true;
                        Teleport teleport2 = new Teleport(obj6.cx, obj6.cy, obj6.head, obj6.cdir, 0, false, b != 1 ? b : obj6.cgender);
                        teleport2.id = num82;
                        teleport2.newChar = obj6;
                        Teleport.addTeleport(teleport2);
                     }

                     if (b == 2) {
                        obj6.hide();
                     }
                  }
               }
               break;
            case -64:
               var3 = msg.reader().readInt();
               var233 = msg.reader().readUnsignedByte();
               Char var237;
               if (var3 == Char.myCharz().charID) {
                  var237 = Char.myCharz();
               } else {
                  var237 = GameScr.findCharInMap(var3);
               }

               if (var237 == null) {
                  return;
               }

               var237.bag = var233;

               for(var231 = 0; var231 < 54; ++var231) {
                  var237.b((int)0, (int)(var231 + 201));
               }

               if (var237.bag >= 201 && var237.bag < 255) {
                  Effect var259;
                  (var259 = new Effect(var237.bag, var237, 2, -1, 10, (byte)1)).b = 5;
                  var237.a(var259);
               }

               Res.outz("cmd:-64 UPDATE BAG PLAER = " + (var237 == null ? "" : var237.cName) + var3 + " BAG ID= " + var233);
               break;
            case -63:
               Res.outz("GET BAG");
               var3 = msg.reader().readUnsignedByte();
               var5 = msg.reader().readByte();
               (var235 = new ClanImage()).ID = var3;
               if (var5 > 0) {
                  var235.idImage = new short[var5];

                  for(var231 = 0; var231 < var5; ++var231) {
                     var235.idImage[var231] = msg.reader().readShort();
                     Res.outz("ID=  " + var3 + " frame= " + var235.idImage[var231]);
                  }

                  ClanImage.idImages.put(String.valueOf(var3), var235);
               }
               break;
            case -62:
               var224 = msg.reader().readUnsignedByte();
               var228 = msg.reader().readByte();
               Res.outz("cmd: -62 CLAN_IMAGE id= " + var224 + " nImage= " + var228);
               if (var228 > 0 && (var235 = ClanImage.getClanImage((short)var224)) != null) {
                  var235.idImage = new short[var228];

                  for(var231 = 0; var231 < var228; ++var231) {
                     var235.idImage[var231] = msg.reader().readShort();
                     if (var235.idImage[var231] > 0) {
                        SmallImage.d.addElement(String.valueOf(var235.idImage[var231]));
                     }
                  }
               }
               break;
            case -61:
               if ((var224 = msg.reader().readInt()) != Char.myCharz().charID) {
                  if (GameScr.findCharInMap(var224) != null) {
                     GameScr.findCharInMap(var224).ah = msg.reader().readInt();
                     if (GameScr.findCharInMap(var224).ah == -2) {
                        GameScr.findCharInMap(var224).cD = true;
                     }
                  }
               } else if (Char.myCharz().clan != null) {
                  Char.myCharz().clan.a = msg.reader().readInt();
               }
               break;
            case -60:
               int var367 = msg.reader().readInt();
               int var138 = -1;
               if (var367 == Char.myCharz().charID) {
                  msg.reader().readByte();
                  msg.reader().readByte();
                  var138 = msg.reader().readInt();
               } else {
                  Char var139;
                  if ((var139 = GameScr.findCharInMap(var367)) == null) {
                     return;
                  }

                  if (var139.currentMovePoint != null) {
                     var139.a((int)var139.cx, (int)var139.cy, (int)10);
                     var139.cx = var139.currentMovePoint.xEnd;
                     var139.cy = var139.currentMovePoint.yEnd;
                  }

                  var140 = msg.reader().readUnsignedByte();
                  if ((TileMap.tileTypeAtPixel(var139.cx, var139.cy) & 2) == 2) {
                     var139.setSkillPaint(GameScr.sks[var140], 0);
                  } else {
                     var139.setSkillPaint(GameScr.sks[var140], 1);
                  }

                  var362 = new Char[msg.reader().readByte()];

                  for(var134 = 0; var134 < var362.length; ++var134) {
                     Char var142;
                     if ((var138 = msg.reader().readInt()) == Char.myCharz().charID) {
                        var142 = Char.myCharz();
                        if (!GameScr.bk && GameScr.isAutoPlay && GameScr.canAutoPlay) {
                           Service.gI().requestChangeZone(-1);
                           GameScr.bk = true;
                        }
                     } else {
                        var142 = GameScr.findCharInMap(var138);
                     }

                     var362[var134] = var142;
                     if (var134 == 0) {
                        if (var139.cx <= var142.cx) {
                           var139.cdir = 1;
                        } else {
                           var139.cdir = -1;
                        }
                     }
                  }

                  if (var134 > 0) {
                     var139.aY = new Char[var134];

                     for(var134 = 0; var134 < var139.aY.length; ++var134) {
                        var139.aY[var134] = var362[var134];
                     }

                     var139.mobFocus = null;
                     var139.charFocus = var139.aY[0];
                  }
               }

               try {
                  if (msg.reader().readByte() == 1) {
                     byte var369 = msg.reader().readByte();
                     boolean var141;
                     int var370;
                     if (var138 == Char.myCharz().charID) {
                        var91 = Char.myCharz();
                        var370 = msg.readInt();
                        var91.af = msg.reader().readBoolean();
                        if (var91.af) {
                           Char.isLockKey = true;
                        }

                        var141 = msg.reader().readBoolean();
                        var91.ae = var141;
                        var91.ad = false;
                        var91.ac = var370;
                        if (var369 == 0) {
                           var91.doInjure(var370, 0, var141, false);
                        }
                     } else {
                        if ((var91 = GameScr.findCharInMap(var138)) == null) {
                           return;
                        }

                        var370 = msg.readInt();
                        var91.af = msg.reader().readBoolean();
                        var141 = msg.reader().readBoolean();
                        var91.ae = var141;
                        var91.ad = false;
                        var91.ac = var370;
                        if (var369 == 0) {
                           var91.doInjure(var370, 0, var141, false);
                        }
                     }
                  }
               } catch (Exception var248) {
               }
               break;
            case -59:
               var228 = msg.reader().readByte();
               GameScr var374 = GameScr.gI();
               var140 = msg.reader().readInt();
               msg.reader().readInt();
               var374.a(var140, msg.reader().readUTF(), var228);
               break;
            case -57:
               var242 = msg.reader().readUTF();
               var224 = msg.reader().readInt();
               var3 = msg.reader().readInt();
               GameScr.gI().a(var242, var224, var3);
               break;
            case -53:
               Res.outz("MY CLAN INFO");
               InfoDlg.hide();
               var224 = msg.reader().readInt();
               Res.outz("clanId= " + var224);
               if (var224 == -1) {
                  Char.myCharz().clan = null;
                  ClanMessage.vMessage.removeAllElements();
                  if (GameCanvas.panel.member != null) {
                     GameCanvas.panel.member.removeAllElements();
                  }

                  if (GameCanvas.panel.myMember != null) {
                     GameCanvas.panel.myMember.removeAllElements();
                  }

                  if (GameCanvas.currentScreen == GameScr.gI()) {
                     GameCanvas.panel.setTabClans();
                  }

                  return;
               }

               GameCanvas.panel.tabIcon = null;
               if (Char.myCharz().clan == null) {
                  Char.myCharz().clan = new Clan();
               }

               Char.myCharz().clan.a = var224;
               Char.myCharz().clan.c = msg.reader().readUTF();
               Char.myCharz().clan.d = msg.reader().readUTF();
               Char.myCharz().clan.b = msg.reader().readUnsignedByte();
               Char.myCharz().clan.f = msg.reader().readUTF();
               Char.myCharz().clan.i = msg.reader().readUTF();
               Char.myCharz().clan.g = msg.reader().readUnsignedByte();
               Char.myCharz().clan.h = msg.reader().readUnsignedByte();
               Char.myCharz().aj = msg.reader().readByte();
               Char.myCharz().clan.k = msg.reader().readInt();
               Char.myCharz().clan.j = msg.reader().readByte();
               GameCanvas.panel.myMember = new MyVector("GameCanvas.panel.myMember ");

               for(var224 = 0; var224 < Char.myCharz().clan.g; ++var224) {
                  (var227 = new Member()).ID = msg.reader().readInt();
                  var227.b = msg.reader().readShort();
                  var227.c = msg.reader().readShort();
                  var227.d = msg.reader().readShort();
                  var227.e = msg.reader().readShort();
                  var227.f = msg.reader().readUTF();
                  var227.g = msg.reader().readByte();
                  var227.h = msg.reader().readUTF();
                  var227.i = msg.reader().readInt();
                  var227.j = msg.reader().readInt();
                  var227.l = msg.reader().readInt();
                  var227.k = msg.reader().readInt();
                  var227.m = NinjaUtil.a(msg.reader().readInt());
                  GameCanvas.panel.myMember.addElement(var227);
               }

               var224 = msg.reader().readUnsignedByte();

               for(var3 = 0; var3 < var224; ++var3) {
                  readClanMsg(msg, -1);
               }

               if (GameCanvas.panel.ak || GameCanvas.panel.am || GameCanvas.panel.isMessage) {
                  GameCanvas.panel.setTabClans();
               }
               break;
            case -52:
               if ((var228 = msg.reader().readByte()) == 0) {
                  (var227 = new Member()).ID = msg.reader().readInt();
                  var227.b = msg.reader().readShort();
                  var227.c = msg.reader().readShort();
                  var227.d = msg.reader().readShort();
                  var227.e = msg.reader().readShort();
                  var227.f = msg.reader().readUTF();
                  var227.g = msg.reader().readByte();
                  var227.h = msg.reader().readUTF();
                  var227.i = msg.reader().readInt();
                  var227.j = msg.reader().readInt();
                  var227.l = msg.reader().readInt();
                  var227.m = NinjaUtil.a(msg.reader().readInt());
                  if (GameCanvas.panel.myMember == null) {
                     GameCanvas.panel.myMember = new MyVector("ameCanvas.panel.myMember");
                  }

                  GameCanvas.panel.myMember.addElement(var227);
                  GameCanvas.panel.initTabClans();
               }

               if (var228 == 1) {
                  GameCanvas.panel.myMember.removeElementAt(msg.reader().readByte());
                  --GameCanvas.panel.currentListLength;
                  GameCanvas.panel.initTabClans();
               }

               if (var228 == 2) {
                  (var227 = new Member()).ID = msg.reader().readInt();
                  var227.b = msg.reader().readShort();
                  var227.c = msg.reader().readShort();
                  var227.d = msg.reader().readShort();
                  var227.e = msg.reader().readShort();
                  var227.f = msg.reader().readUTF();
                  var227.g = msg.reader().readByte();
                  var227.h = msg.reader().readUTF();
                  var227.i = msg.reader().readInt();
                  var227.j = msg.reader().readInt();
                  var227.l = msg.reader().readInt();
                  var227.m = NinjaUtil.a(msg.reader().readInt());

                  for(var3 = 0; var3 < GameCanvas.panel.myMember.size(); ++var3) {
                     if ((var238 = (Member)GameCanvas.panel.myMember.elementAt(var3)).ID == var227.ID) {
                        if (Char.myCharz().charID == var227.ID) {
                           Char.myCharz().aj = var227.g;
                        }

                        GameCanvas.panel.myMember.removeElement(var238);
                        GameCanvas.panel.myMember.insertElementAt(var227, var3);
                        return;
                     }
                  }
               }
               break;
            case -51:
               InfoDlg.hide();
               readClanMsg(msg, 0);
               if (GameCanvas.panel.isMessage && GameCanvas.panel.type == 5) {
                  GameCanvas.panel.initTabClans();
               }
               break;
            case -50:
               InfoDlg.hide();
               GameCanvas.panel.member = new MyVector(".panel.member");
               var2 = msg.reader().readByte();

               for(var3 = 0; var3 < var2; ++var3) {
                  (var238 = new Member()).ID = msg.reader().readInt();
                  var238.b = msg.reader().readShort();
                  var238.c = msg.reader().readShort();
                  var238.d = msg.reader().readShort();
                  var238.e = msg.reader().readShort();
                  var238.f = msg.reader().readUTF();
                  var238.g = msg.reader().readByte();
                  var238.h = msg.reader().readUTF();
                  var238.i = msg.reader().readInt();
                  var238.j = msg.reader().readInt();
                  var238.l = msg.reader().readInt();
                  var238.m = NinjaUtil.a(msg.reader().readInt());
                  GameCanvas.panel.member.addElement(var238);
               }

               GameCanvas.panel.am = true;
               GameCanvas.panel.ak = false;
               GameCanvas.panel.isMessage = false;
               GameCanvas.panel.currentListLength = GameCanvas.panel.member.size() + 2;
               GameCanvas.panel.initTabClans();
               break;
            case -47:
               InfoDlg.hide();
               var228 = msg.reader().readByte();
               Res.outz("clan = " + var228);
               if (var228 == 0) {
                  GameCanvas.panel.an = mResources.dH;
                  GameCanvas.panel.O = null;
               } else {
                  GameCanvas.panel.O = new Clan[var228];
                  Res.outz("clan search lent= " + GameCanvas.panel.O.length);

                  for(var231 = 0; var231 < GameCanvas.panel.O.length; ++var231) {
                     GameCanvas.panel.O[var231] = new Clan();
                     GameCanvas.panel.O[var231].a = msg.reader().readInt();
                     GameCanvas.panel.O[var231].c = msg.reader().readUTF();
                     GameCanvas.panel.O[var231].d = msg.reader().readUTF();
                     GameCanvas.panel.O[var231].b = msg.reader().readUnsignedByte();
                     GameCanvas.panel.O[var231].f = msg.reader().readUTF();
                     GameCanvas.panel.O[var231].i = msg.reader().readUTF();
                     GameCanvas.panel.O[var231].g = msg.reader().readUnsignedByte();
                     GameCanvas.panel.O[var231].h = msg.reader().readUnsignedByte();
                     GameCanvas.panel.O[var231].e = msg.reader().readInt();
                  }
               }

               GameCanvas.panel.ak = true;
               GameCanvas.panel.am = false;
               GameCanvas.panel.isMessage = false;
               if (GameCanvas.panel.ak) {
                  GameCanvas.panel.initTabClans();
               }
               break;
            case -46:
               InfoDlg.hide();
               var230 = msg.reader().readByte();
               Res.outz("cAction= " + var230);
               if (var230 == 1 || var230 == 3) {
                  GameCanvas.endDlg();
                  ClanImage.vClanImage.removeAllElements();
                  var224 = msg.reader().readUnsignedByte();

                  for(var3 = 0; var3 < var224; ++var3) {
                     ClanImage var251;
                     (var251 = new ClanImage()).ID = msg.reader().readUnsignedByte();
                     var251.name = msg.reader().readUTF();
                     var251.xu = msg.reader().readInt();
                     var251.luong = msg.reader().readInt();
                     if (!ClanImage.isExistClanImage(var251.ID)) {
                        ClanImage.getClanImage(var251);
                     } else {
                        ClanImage.getClanImage((short)var251.ID).name = var251.name;
                        ClanImage.getClanImage((short)var251.ID).xu = var251.xu;
                        ClanImage.getClanImage((short)var251.ID).luong = var251.luong;
                     }
                  }

                  if (Char.myCharz().clan != null) {
                     GameCanvas.panel.C();
                  }
               }

               if (var230 == 4) {
                  Char.myCharz().clan.b = msg.reader().readUnsignedByte();
                  Char.myCharz().clan.d = msg.reader().readUTF();
                  Res.outz("change slogan " + Char.myCharz().clan.d);
               }
               break;
            case -45:
               var5 = msg.reader().readByte();
               var6 = msg.reader().readInt();
               var7 = msg.reader().readShort();
               Res.outz(">.SKILL_NOT_FOCUS  skill type= " + var5 + "   player use= " + var6);
               byte var303;
               short var307;
               Char var321;
               if (var5 == 20) {
                  var303 = msg.reader().readByte();
                  var302 = msg.reader().readByte();
                  var307 = msg.reader().readShort();
                  var301 = msg.reader().readByte() != 0;
                  var68 = msg.reader().readByte();
                  var69 = -1;

                  try {
                     var69 = msg.reader().readByte();
                  } catch (Exception var241) {
                  }

                  Res.outz(">.SKILL_NOT_FOCUS  skill playerDir= " + var302);
                  if (Char.myCharz().charID == var6) {
                     var321 = Char.myCharz();
                  } else {
                     var321 = GameScr.findCharInMap(var6);
                  }

                  var321.a(var7, var301, var303, var68, var302, var307, var69);
               }

               if (var5 == 21) {
                  Point var304;
                  (var304 = new Point()).b = msg.reader().readShort();
                  var304.c = msg.reader().readShort();
                  short var305 = msg.reader().readShort();
                  var307 = msg.reader().readShort();
                  var306 = 0;
                  var68 = -1;
                  Point[] var320 = null;
                  if (Char.myCharz().charID == var6) {
                     var321 = Char.myCharz();
                  } else {
                     var321 = GameScr.findCharInMap(var6);
                  }

                  try {
                     var306 = msg.reader().readByte();
                     var320 = new Point[msg.reader().readByte()];

                     for(var326 = 0; var326 < var320.length; ++var326) {
                        var320[var326] = new Point();
                        var320[var326].a = msg.reader().readByte();
                        if (var320[var326].a == 0) {
                           var320[var326].l = msg.reader().readByte();
                        } else {
                           var320[var326].l = msg.reader().readInt();
                        }
                     }
                  } catch (Exception var250) {
                  }

                  try {
                     var68 = msg.reader().readByte();
                  } catch (Exception var240) {
                  }

                  Res.outz(">.SKILL_NOT_FOCUS  skill targetDame= " + var304.b + ":" + var304.c + "    c:" + var321.cx + ":" + var321.cy + "   cdir:" + var321.cdir);
                  var321.a(1, var7, var304, var305, var307, var306, var320, var68);
               }

               if (var5 == 0) {
                  Res.outz("id use= " + var6);
                  Char var325;
                  if (Char.myCharz().charID != var6) {
                     if ((TileMap.tileTypeAtPixel((var325 = GameScr.findCharInMap(var6)).cx, var325.cy) & 2) == 2) {
                        var325.setSkillPaint(GameScr.sks[var7], 0);
                     } else {
                        var325.setSkillPaint(GameScr.sks[var7], 1);
                        var325.bQ = 20;
                     }
                  } else {
                     Char.myCharz();
                     Res.outz("LOAD LAST SKILL");
                  }

                  var303 = msg.reader().readByte();
                  Res.outz("npc size= " + var303);

                  for(var65 = 0; var65 < var303; ++var65) {
                     byte var309 = msg.reader().readByte();
                     var306 = msg.reader().readByte();
                     Res.outz("index= " + var309);
                     if (var7 >= 42 && var7 <= 48) {
                        ((Mob)GameScr.vMob.elementAt(var309)).g = true;
                        ((Mob)GameScr.vMob.elementAt(var309)).h = var306;
                        Mob var372 = (Mob)GameScr.vMob.elementAt(var309);
                        GameScr.vMob.elementAt(var309);
                        var372.i = System.currentTimeMillis();
                     }
                  }

                  var302 = msg.reader().readByte();

                  for(var66 = 0; var66 < var302; ++var66) {
                     var67 = msg.reader().readInt();
                     var68 = msg.reader().readByte();
                     Res.outz("player ID= " + var67 + " my ID= " + Char.myCharz().charID);
                     if (var7 >= 42 && var7 <= 48) {
                        if (var67 == Char.myCharz().charID) {
                           if (!Char.myCharz().isFlyAndCharge && !Char.myCharz().isStandAndCharge) {
                              GameScr.gI().aY = true;
                              Char.myCharz().isFreez = true;
                              Char.myCharz().freezSeconds = var68;
                              var10000 = Char.myCharz();
                              Char.myCharz();
                              var10000.bp = System.currentTimeMillis();
                              Char.myCharz().isLockMove = true;
                           }
                        } else if ((var325 = GameScr.findCharInMap(var67)) != null && !var325.isFlyAndCharge && !var325.isStandAndCharge) {
                           var325.isFreez = true;
                           var325.freezSeconds = var68;
                           GameScr.findCharInMap(var67);
                           var325.bp = System.currentTimeMillis();
                        }
                     }
                  }
               }

               if (var5 == 1 && var6 != Char.myCharz().charID) {
                  GameScr.findCharInMap(var6).isCharge = true;
               }

               if (var5 == 3) {
                  if (var6 == Char.myCharz().charID) {
                     Char.myCharz().isCharge = false;
                     SoundMn.gI();
                     Char.myCharz();
                  } else {
                     GameScr.findCharInMap(var6).isCharge = false;
                  }
               }

               if (var5 == 4) {
                  if (var6 == Char.myCharz().charID) {
                     Char.myCharz().bm = msg.reader().readShort() - 1000;
                     Char.myCharz().bo = System.currentTimeMillis();
                     Res.outz("second= " + Char.myCharz().bm + " last= " + Char.myCharz().bo);
                  } else if (GameScr.findCharInMap(var6) != null) {
                     if ((var64 = GameScr.findCharInMap(var6).cgender) == 0) {
                        GameScr.findCharInMap(var6).b(false);
                     } else if (var64 == 1) {
                        GameScr.findCharInMap(var6).b(true);
                     }

                     GameScr.findCharInMap(var6).skillTemplateId = var7;
                     GameScr.findCharInMap(var6).isUseSkillAfterCharge = true;
                     GameScr.findCharInMap(var6).bm = msg.reader().readShort();
                     GameScr.findCharInMap(var6).bo = System.currentTimeMillis();
                  }
               }

               if (var5 == 5) {
                  if (var6 == Char.myCharz().charID) {
                     Char.myCharz().C();
                  } else if (GameScr.findCharInMap(var6) != null) {
                     GameScr.findCharInMap(var6).C();
                  }
               }

               if (var5 == 6) {
                  if (var6 == Char.myCharz().charID) {
                     Char.myCharz().b(GameScr.sks[var7], 0);
                  } else if (GameScr.findCharInMap(var6) != null) {
                     GameScr.findCharInMap(var6).b(GameScr.sks[var7], 0);
                     SoundMn.gI();
                  }
               }

               if (var5 == 7) {
                  if (var6 == Char.myCharz().charID) {
                     Char.myCharz().bm = msg.reader().readShort();
                     Res.outz("second = " + Char.myCharz().bm);
                     Char.myCharz().bo = System.currentTimeMillis();
                  } else if (GameScr.findCharInMap(var6) != null) {
                     GameScr.findCharInMap(var6).b(true);
                     GameScr.findCharInMap(var6).bm = msg.reader().readShort();
                     GameScr.findCharInMap(var6).bo = System.currentTimeMillis();
                     SoundMn.gI();
                  }
               }

               if (var5 == 8 && var6 != Char.myCharz().charID && GameScr.findCharInMap(var6) != null) {
                  GameScr.findCharInMap(var6).b(GameScr.sks[var7], 0);
               }
               break;
            case -44:
               var301 = false;
               if (GameCanvas.w > 2 * Panel.WIDTH_PANEL) {
                  var301 = true;
               }

               var302 = msg.reader().readByte();
               var66 = msg.reader().readUnsignedByte();
               Char.myCharz().arrItemShop = new Item[var66][];
               GameCanvas.panel.shopTabName = new String[var66 + (!var301 ? 1 : 0)][2];
               if (var302 == 2) {
                  GameCanvas.panel.maxPageShop = new int[var66];
                  GameCanvas.panel.currPageShop = new int[var66];
               }

               if (!var301) {
                  GameCanvas.panel.shopTabName[var66] = mResources.ce;
               }

               for(var67 = 0; var67 < var66; ++var67) {
                  String[] var313 = Res.a(msg.reader().readUTF(), "\n", 0);
                  if (var302 == 2) {
                     GameCanvas.panel.maxPageShop[var67] = msg.reader().readUnsignedByte();
                  }

                  if (var313.length == 2) {
                     GameCanvas.panel.shopTabName[var67] = var313;
                  }

                  if (var313.length == 1) {
                     GameCanvas.panel.shopTabName[var67][0] = var313[0];
                     GameCanvas.panel.shopTabName[var67][1] = "";
                  }

                  var317 = msg.reader().readUnsignedByte();
                  Char.myCharz().arrItemShop[var67] = new Item[var317];

                  for(var319 = 0; var319 < var317; ++var319) {
                     short var327;
                     if ((var327 = msg.reader().readShort()) != -1) {
                        Char.myCharz().arrItemShop[var67][var319] = new Item();
                        Char.myCharz().arrItemShop[var67][var319].template = ItemTemplates.get(var327);
                        Panel.aq = mResources.er;
                        if (var302 == 8) {
                           Char.myCharz().arrItemShop[var67][var319].n = msg.reader().readInt();
                           Char.myCharz().arrItemShop[var67][var319].p = msg.reader().readInt();
                           Char.myCharz().arrItemShop[var67][var319].quantity = msg.reader().readInt();
                        } else if (var302 == 4) {
                           Char.myCharz().arrItemShop[var67][var319].z = msg.reader().readUTF();
                        } else if (var302 == 0) {
                           Char.myCharz().arrItemShop[var67][var319].n = msg.reader().readInt();
                           Char.myCharz().arrItemShop[var67][var319].p = msg.reader().readInt();
                        } else if (var302 == 1) {
                           Char.myCharz().arrItemShop[var67][var319].j = msg.reader().readLong();
                           Panel.aq = mResources.es;
                        } else if (var302 == 2) {
                           Char.myCharz().arrItemShop[var67][var319].itemId = msg.reader().readShort();
                           Char.myCharz().arrItemShop[var67][var319].n = msg.reader().readInt();
                           Char.myCharz().arrItemShop[var67][var319].p = msg.reader().readInt();
                           Char.myCharz().arrItemShop[var67][var319].v = msg.reader().readByte();
                           Char.myCharz().arrItemShop[var67][var319].quantity = msg.reader().readInt();
                           Char.myCharz().arrItemShop[var67][var319].B = msg.reader().readByte();
                        } else if (var302 == 3) {
                           Char.myCharz().arrItemShop[var67][var319].y = true;
                           Char.myCharz().arrItemShop[var67][var319].u = msg.reader().readShort();
                           Char.myCharz().arrItemShop[var67][var319].s = msg.reader().readInt();
                        }

                        if ((var326 = msg.reader().readUnsignedByte()) != 0) {
                           Char.myCharz().arrItemShop[var67][var319].itemOption = new ItemOption[var326];

                           for(int var328 = 0; var328 < Char.myCharz().arrItemShop[var67][var319].itemOption.length; ++var328) {
                              var74 = msg.reader().readUnsignedByte();
                              int var75 = msg.reader().readUnsignedShort();
                              if (var74 != -1) {
                                 Char.myCharz().arrItemShop[var67][var319].itemOption[var328] = new ItemOption(var74, var75);
                                 Char.myCharz().arrItemShop[var67][var319].compare = GameCanvas.panel.getCompare(Char.myCharz().arrItemShop[var67][var319]);
                              }
                           }
                        }

                        var73 = msg.reader().readByte();
                        Char.myCharz().arrItemShop[var67][var319].C = var73 != 0;
                        if (msg.reader().readByte() == 1) {
                           short var329 = msg.reader().readShort();
                           var76 = msg.reader().readShort();
                           short var77 = msg.reader().readShort();
                           var78 = msg.reader().readShort();
                           Char.myCharz().arrItemShop[var67][var319].a(var329, var76, var77, var78);
                        }

                        if (var302 == 2 && GameMidlet.VERSION >= 237) {
                           Char.myCharz().arrItemShop[var67][var319].H = msg.reader().readUTF();
                           Res.b("nguoi ki gui  " + Char.myCharz().arrItemShop[var67][var319].H);
                        }
                     }
                  }
               }

               if (var301) {
                  if (var302 != 2) {
                     (GameCanvas.panel2 = new Panel()).tabName[7] = new String[][]{{""}};
                     GameCanvas.panel2.setTypeBodyOnly();
                     GameCanvas.panel2.show();
                  } else {
                     (GameCanvas.panel2 = new Panel()).d();
                     GameCanvas.panel2.show();
                  }
               }

               GameCanvas.panel.tabName[1] = GameCanvas.panel.shopTabName;
               if (var302 == 2) {
                  String[][] var311 = GameCanvas.panel.tabName[1];
                  if (var301) {
                     GameCanvas.panel.tabName[1] = new String[][]{var311[0], var311[1], var311[2], var311[3]};
                  } else {
                     GameCanvas.panel.tabName[1] = new String[][]{var311[0], var311[1], var311[2], var311[3], var311[4]};
                  }
               }

               GameCanvas.panel.a(var302);
               GameCanvas.panel.show();
               break;
            case -43:
               var228 = msg.reader().readByte();
               var230 = msg.reader().readByte();
               var5 = msg.reader().readByte();
               String var245 = msg.reader().readUTF();
               GameCanvas.panel.a(var228, var245, var230, var5);
               break;
            case -42:
               Char.myCharz().cHPGoc = msg.readInt();
               Char.myCharz().cMPGoc = msg.readInt();
               Char.myCharz().cDamGoc = msg.reader().readInt();
               Char.myCharz().cHPFull = msg.readInt();
               Char.myCharz().cMPFull = msg.readInt();
               Char.myCharz().cHP = msg.readInt();
               Char.myCharz().cMP = msg.readInt();
               Char.myCharz().cspeed = msg.reader().readByte();
               Char.myCharz().hpFrom1000TiemNang = msg.reader().readByte();
               Char.myCharz().mpFrom1000TiemNang = msg.reader().readByte();
               Char.myCharz().damFrom1000TiemNang = msg.reader().readByte();
               Char.myCharz().cDamFull = msg.reader().readInt();
               Char.myCharz().cDefull = msg.reader().readInt();
               Char.myCharz().cCriticalFull = msg.reader().readByte();
               Char.myCharz().cTiemNang = msg.reader().readLong();
               Char.myCharz().cB = msg.reader().readShort();
               Char.myCharz().cDefGoc = msg.reader().readShort();
               Char.myCharz().cCriticalGoc = msg.reader().readByte();
               InfoDlg.hide();
               break;
            case -41:
               var306 = msg.reader().readByte();
               Char.myCharz().bi = new String[var306];
               var317 = 0;

               while(true) {
                  if (var317 >= var306) {
                     break label6306;
                  }

                  String var316 = msg.reader().readUTF();
                  Char.myCharz().bi[var317] = var316;
                  ++var317;
               }
            case -37:
               var2 = msg.reader().readByte();
               Res.outz("cAction= " + var2);
               if (var2 == 0) {
                  Char.myCharz().head = msg.reader().readShort();
                  Char.myCharz().setDefaultPart();
                  var3 = msg.reader().readUnsignedByte();
                  Res.outz("num body = " + var3);
                  Char.myCharz().arrItemBody = new Item[var3];

                  for(var231 = 0; var231 < var3; ++var231) {
                     short var246;
                     if ((var246 = msg.reader().readShort()) != -1) {
                        Char.myCharz().arrItemBody[var231] = new Item();
                        Char.myCharz().arrItemBody[var231].template = ItemTemplates.get(var246);
                        byte var244 = Char.myCharz().arrItemBody[var231].template.type;
                        Char.myCharz().arrItemBody[var231].quantity = msg.reader().readInt();
                        Char.myCharz();
                        msg.reader().readUTF();
                        Char.myCharz();
                        msg.reader().readUTF();
                        if ((var236 = msg.reader().readUnsignedByte()) != 0) {
                           Char.myCharz().arrItemBody[var231].itemOption = new ItemOption[var236];

                           for(var64 = 0; var64 < Char.myCharz().arrItemBody[var231].itemOption.length; ++var64) {
                              var65 = msg.reader().readUnsignedByte();
                              var66 = msg.reader().readUnsignedShort();
                              if (var65 != -1) {
                                 Char.myCharz().arrItemBody[var231].itemOption[var64] = new ItemOption(var65, var66);
                              }
                           }
                        }

                        if (var244 == 0) {
                           Char.myCharz().body = Char.myCharz().arrItemBody[var231].template.part;
                        } else if (var244 == 1) {
                           Char.myCharz().leg = Char.myCharz().arrItemBody[var231].template.part;
                        }
                     }
                  }
               }

               Res.outz("head= " + Char.myCharz().head + " body= " + Char.myCharz().body + " leg= " + Char.myCharz().leg);
               break;
            case -36:
               var228 = msg.reader().readByte();
               Res.outz("cAction= " + var228);
               if (var228 == 0) {
                  var231 = msg.reader().readUnsignedByte();
                  Char.myCharz().arrItemBag = new Item[var231];
                  GameScr.hpPotion = 0;
                  Res.outz("numC=" + var231);

                  for(var233 = 0; var233 < var231; ++var233) {
                     short var239;
                     if ((var239 = msg.reader().readShort()) != -1) {
                        Char.myCharz().arrItemBag[var233] = new Item();
                        Char.myCharz().arrItemBag[var233].template = ItemTemplates.get(var239);
                        Char.myCharz().arrItemBag[var233].quantity = msg.reader().readInt();
                        Char.myCharz();
                        msg.reader().readUTF();
                        Char.myCharz();
                        msg.reader().readUTF();
                        Char.myCharz().arrItemBag[var233].indexUI = var233;
                        if ((var236 = msg.reader().readUnsignedByte()) != 0) {
                           Char.myCharz().arrItemBag[var233].itemOption = new ItemOption[var236];

                           for(var64 = 0; var64 < Char.myCharz().arrItemBag[var233].itemOption.length; ++var64) {
                              var65 = msg.reader().readUnsignedByte();
                              var66 = msg.reader().readUnsignedShort();
                              if (var65 != -1) {
                                 Char.myCharz().arrItemBag[var233].itemOption[var64] = new ItemOption(var65, var66);
                              }
                           }

                           Char.myCharz().arrItemBag[var233].compare = GameCanvas.panel.getCompare(Char.myCharz().arrItemBag[var233]);
                        }

                        Char.myCharz();
                        if (Char.myCharz().arrItemBag[var233].template.type == 6) {
                           GameScr.hpPotion += Char.myCharz().arrItemBag[var233].quantity;
                        }
                     }
                  }
               }

               if (var228 == 2) {
                  var230 = msg.reader().readByte();
                  var233 = msg.reader().readInt();
                  var6 = Char.myCharz().arrItemBag[var230].quantity;
                  Char.myCharz().arrItemBag[var230].quantity = var233;
                  if (Char.myCharz().arrItemBag[var230].quantity < var6 && Char.myCharz().arrItemBag[var230].template.type == 6) {
                     GameScr.hpPotion -= var6 - Char.myCharz().arrItemBag[var230].quantity;
                  }

                  if (Char.myCharz().arrItemBag[var230].quantity == 0) {
                     Char.myCharz().arrItemBag[var230] = null;
                  }
               }
               break;
            case -35:
               var230 = msg.reader().readByte();
               Res.outz("cAction= " + var230);
               if (var230 == 0) {
                  var233 = msg.reader().readUnsignedByte();
                  Char.myCharz().arrItemBox = new Item[var233];
                  GameCanvas.panel.hasUse = 0;

                  for(var6 = 0; var6 < var233; ++var6) {
                     if ((var7 = msg.reader().readShort()) != -1) {
                        Char.myCharz().arrItemBox[var6] = new Item();
                        Char.myCharz().arrItemBox[var6].template = ItemTemplates.get(var7);
                        Char.myCharz().arrItemBox[var6].quantity = msg.reader().readInt();
                        Char.myCharz();
                        msg.reader().readUTF();
                        Char.myCharz();
                        msg.reader().readUTF();
                        if ((var64 = msg.reader().readUnsignedByte()) != 0) {
                           Char.myCharz().arrItemBox[var6].itemOption = new ItemOption[var64];

                           for(var65 = 0; var65 < Char.myCharz().arrItemBox[var6].itemOption.length; ++var65) {
                              var66 = msg.reader().readUnsignedByte();
                              var67 = msg.reader().readUnsignedShort();
                              if (var66 != -1) {
                                 Char.myCharz().arrItemBox[var6].itemOption[var65] = new ItemOption(var66, var67);
                              }
                           }
                        }

                        ++GameCanvas.panel.hasUse;
                     }
                  }
               }

               if (var230 == 1) {
                  boolean var234 = false;

                  try {
                     if (msg.reader().readByte() == 1) {
                        var234 = true;
                     }
                  } catch (Exception var239) {
                  }

                  GameCanvas.panel.m();
                  GameCanvas.panel.ai = var234;
                  GameCanvas.panel.show();
               }

               if (var230 == 2) {
                  var5 = msg.reader().readByte();
                  var6 = msg.reader().readInt();
                  Char.myCharz().arrItemBox[var5].quantity = var6;
                  if (Char.myCharz().arrItemBox[var5].quantity == 0) {
                     Char.myCharz().arrItemBox[var5] = null;
                  }
               }
               break;
            case -34:
               var68 = msg.reader().readByte();
               Res.outz("act= " + var68);
               if (var68 == 0 && GameScr.gI().magicTree != null) {
                  Res.outz("toi duoc day");
                  MagicTree var314;
                  (var314 = GameScr.gI().magicTree).a = msg.reader().readShort();
                  var314.e = msg.reader().readUTF();
                  var314.e = Res.changeString(var314.e);
                  msg.reader().readShort();
                  msg.reader().readShort();
                  msg.reader().readByte();
                  var314.currPeas = msg.reader().readShort();
                  var314.maxPeas = msg.reader().readShort();
                  Res.outz("curr Peas= " + var314.currPeas);
                  msg.reader().readUTF();
                  var314.l = msg.reader().readInt();
                  var70 = msg.reader().readByte();
                  var314.g = new int[var70];
                  var314.h = new int[var70];

                  for(var71 = 0; var71 < var70; ++var71) {
                     var314.g[var71] = msg.reader().readByte();
                     var314.h[var71] = msg.reader().readByte();
                  }

                  var314.isUpdate = msg.reader().readBoolean();
                  var314.m = var314.n = System.currentTimeMillis();
                  GameScr.gI().magicTree.i = true;
               }

               if (var68 == 1) {
                  MyVector var315 = new MyVector("vmenu controle 2");

                  try {
                     while(msg.reader().available() > 0) {
                        String var318 = msg.reader().readUTF();
                        var315.addElement(new Command(var318, GameCanvas.instance, 888392, (Object)null));
                     }
                  } catch (Exception var251) {
                  }

                  GameCanvas.menu.startAt(var315);
               }

               if (var68 == 2) {
                  GameScr.gI().magicTree.c = msg.reader().readShort();
                  Res.outz("Curr pea= " + GameScr.gI().magicTree.c);
                  GameScr.gI().magicTree.l = msg.reader().readInt();
                  GameScr.gI().magicTree.m = GameScr.gI().magicTree.n = System.currentTimeMillis();
                  GameScr.gI().magicTree.i = true;
                  GameScr.gI().magicTree.k = true;
               }
               break;
            case -32:
               var319 = msg.reader().readShort();
               Res.outz("BACK GROUND template id= " + var319);
               int var82 = msg.reader().readInt();
               Image var84 = null;

               byte[] var83;
               try {
                  var83 = new byte[var82];
                  msg.reader().read(var83, 0, var82);
                  var84 = Image.createImage(var83, 0, var82);
                  BgItem.k.put(String.valueOf(var319), var84);
               } catch (Exception e) {
                  var83 = null;
                  BgItem.k.put(String.valueOf(var319), Image.createRGBImage(new int[]{-2013265920}, 1, 1, true));
               }

               if (var83 != null && mGraphics.zoomLevel > 1) {
                  Rms.saveRMS(mGraphics.zoomLevel + "bgItem" + var319, var83);
               }
               break;
            case -31:
               TileMap.u.removeAllElements();
               var78 = msg.reader().readShort();
               Res.outz("nItem= " + var78);
               var133 = 0;

               while(true) {
                  if (var133 >= var78) {
                     break label6306;
                  }

                  BgItem var368;
                  (var368 = new BgItem()).a = var133;
                  var368.c = msg.reader().readShort();
                  var368.h = msg.reader().readByte();
                  var368.f = msg.reader().readShort();
                  var368.g = msg.reader().readShort();
                  byte var365 = msg.reader().readByte();
                  var368.i = new int[var365];
                  var368.j = new int[var365];

                  for(var366 = 0; var366 < var365; ++var366) {
                     var368.i[var133] = msg.reader().readByte();
                     var368.j[var133] = msg.reader().readByte();
                  }

                  TileMap.u.addElement(var368);
                  ++var133;
               }
            case -30:
               this.messageSubCommand(msg);
               break;
            case -29:
               f(msg);
               break;
            case -28:
               this.e(msg);
               break;
            case -26:
               ServerListScreen.t = 2;
               GameCanvas.startOKDlg(msg.reader().readUTF());
               InfoDlg.hide();
               LoginScr.isContinueToLogin = false;
               Char.isLoadingMap = false;
               if (GameCanvas.currentScreen == GameCanvas.loginScr) {
                  GameCanvas.serverScreen.switchToMe();
               }
               break;
            case -25:
               GameScr.info1.addInfo(msg.reader().readUTF(), 0);
               break;
            case -24:
               if (GameCanvas.currentScreen instanceof GameScr) {
                  GameCanvas.ag = mSystem.currentTimeMillis() + 3000L;
               } else {
                  GameCanvas.ag = mSystem.currentTimeMillis() + 30000L;
               }

               Char.isLoadingMap = true;
               Res.outz("GET MAP INFO");
               GameScr.gI().magicTree = null;
               GameCanvas.isLoading = true;
               GameScr.resetAllvector();
               GameCanvas.endDlg();
               TileMap.vGo.removeAllElements();
               PopUp.vPopups.removeAllElements();
               System.gc();
               TileMap.mapID = msg.reader().readUnsignedByte();
               TileMap.planetID = msg.reader().readByte();
               TileMap.tileID = msg.reader().readByte();
               TileMap.bgID = msg.reader().readByte();
               Res.outz("load planet from server: " + TileMap.planetID + "bgType= " + TileMap.bgType + ".............................");
               msg.reader().readByte();
               TileMap.mapName = msg.reader().readUTF();
               TileMap.zoneID = msg.reader().readByte();

               try {
                  TileMap.loadMapFromResource(TileMap.mapID);
               } catch (Exception var247) {
                  Res.outz("load map from server: " + TileMap.mapID);
                  Service.gI().requestMaptemplate(TileMap.mapID);
                  this.messWait = msg;
                  return;
               }

               this.loadInfoMap(msg);

               try {
                  TileMap.isMapDouble = msg.reader().readByte() != 0;
               } catch (Exception e) {
               }

               GameScr.cmx = GameScr.cmtoX;
               GameScr.cmy = GameScr.cmtoY;
               break;
            case -22:
               Char.isLockKey = true;
               Char.ischangingMap = true;
               GameScr.gI();
               GameScr.gI();
               Char.myCharz().mobFocus = null;
               Char.myCharz().npcFocus = null;
               Char.myCharz().charFocus = null;
               Char.myCharz().itemFocus = null;
               Char.myCharz().focus.removeAllElements();
               Char.myCharz().ba = -9999;
               Char.myCharz().bb = -9999;
               GameScr.gI().q();
               GameScr.gI().center = null;
               break;
            case -21:
               var110 = msg.reader().readShort();
               var347 = 0;

               while(true) {
                  if (var347 >= GameScr.vItemMap.size()) {
                     break label6306;
                  }

                  if (((ItemMap)GameScr.vItemMap.elementAt(var347)).itemMapID == var110) {
                     GameScr.vItemMap.removeElementAt(var347);
                     break label6306;
                  }

                  ++var347;
               }
            case -20:
               Char.myCharz().itemFocus = null;
               var110 = msg.reader().readShort();
               var347 = 0;

               while(true) {
                  if (var347 >= GameScr.vItemMap.size()) {
                     break label6306;
                  }

                  if ((var350 = (ItemMap)GameScr.vItemMap.elementAt(var347)).itemMapID == var110) {
                     var350.a(Char.myCharz().cx, Char.myCharz().cy - 10);
                     String var351 = msg.reader().readUTF();
                     var114 = 0;

                     try {
                        var114 = msg.reader().readShort();
                        if (var350.template.type == 9) {
                           var114 = msg.reader().readShort();
                           var10000 = Char.myCharz();
                           var10000.gold += (long)var114;
                           Char.myCharz().xuStr = mSystem.numberTostring(Char.myCharz().gold);
                        } else if (var350.template.type == 10) {
                           var114 = msg.reader().readShort();
                           var10000 = Char.myCharz();
                           var10000.luong += var114;
                           Char.myCharz().luongStr = mSystem.numberTostring((long)Char.myCharz().luong);
                        } else if (var350.template.type == 34) {
                           var114 = msg.reader().readShort();
                           var10000 = Char.myCharz();
                           var10000.luongKhoa += var114;
                           Char.myCharz().luongKhoaStr = mSystem.numberTostring((long)Char.myCharz().luongKhoa);
                        }
                     } catch (Exception e) {
                     }

                     if (var351.equals("")) {
                        if (var350.template.type == 9) {
                           GameScr.startFlyText((var114 < 0 ? "" : "+") + var114, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch, 0, -2, 1);
                           SoundMn.gI();
                        } else if (var350.template.type == 10) {
                           GameScr.startFlyText((var114 < 0 ? "" : "+") + var114, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch, 0, -2, 2);
                           SoundMn.gI();
                        } else if (var350.template.type == 34) {
                           GameScr.startFlyText((var114 < 0 ? "" : "+") + var114, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch, 0, -2, 0);
                           SoundMn.gI();
                        } else {
                           GameScr.info1.addInfo(mResources.bI + " " + (var114 > 0 ? var114 + " " : "") + var350.template.name, 0);
                           SoundMn.gI();
                        }

                        if (var114 > 0 && Char.myCharz().petFollow != null && Char.myCharz().petFollow.a == 4683) {
                           ServerEffect.addServerEffect(55, Char.myCharz().petFollow.i, Char.myCharz().petFollow.e, 1);
                           ServerEffect.addServerEffect(55, Char.myCharz().cx, Char.myCharz().cy, 1);
                        }
                     } else if (var351.length() != 1) {
                        GameScr.info1.addInfo(var351, 0);
                     }
                     break label6306;
                  }

                  ++var347;
               }
            case -19:
               var110 = msg.reader().readShort();
               var91 = GameScr.findCharInMap(msg.reader().readInt());
               var347 = 0;

               while(true) {
                  if (var347 >= GameScr.vItemMap.size()) {
                     break label6306;
                  }

                  if ((var350 = (ItemMap)GameScr.vItemMap.elementAt(var347)).itemMapID == var110) {
                     if (var91 == null) {
                        return;
                     }

                     var350.a(var91.cx, var91.cy - 10);
                     if (var350.x < var91.cx) {
                        var91.cdir = -1;
                     } else if (var350.x > var91.cx) {
                        var91.cdir = 1;
                     }
                     break label6306;
                  }

                  ++var347;
               }
            case -18:
               byte var346 = msg.reader().readByte();
               GameScr.vItemMap.addElement(new ItemMap(msg.reader().readShort(), Char.myCharz().arrItemBag[var346].template.id, Char.myCharz().cx, Char.myCharz().cy, msg.reader().readShort(), msg.reader().readShort()));
               Char.myCharz().arrItemBag[var346] = null;
               break;
            case -14:
               if ((var91 = GameScr.findCharInMap(msg.reader().readInt())) == null) {
                  return;
               }

               GameScr.vItemMap.addElement(new ItemMap(msg.reader().readShort(), msg.reader().readShort(), var91.cx, var91.cy, msg.reader().readShort(), msg.reader().readShort()));
               break;
            case -4:
               if ((var91 = GameScr.findCharInMap(msg.reader().readInt())) == null) {
                  return;
               }

               if ((TileMap.tileTypeAtPixel(var91.cx, var91.cy) & 2) == 2) {
                  var91.setSkillPaint(GameScr.sks[msg.reader().readUnsignedByte()], 0);
               } else {
                  var91.setSkillPaint(GameScr.sks[msg.reader().readUnsignedByte()], 1);
               }

               var91.aX = new Mob[msg.reader().readByte()];

               for(var133 = 0; var133 < var91.aX.length; ++var133) {
                  Mob var364 = (Mob)GameScr.vMob.elementAt(msg.reader().readByte());
                  var91.aX[var133] = var364;
                  if (var133 == 0) {
                     if (var91.cx <= var364.x) {
                        var91.cdir = 1;
                     } else {
                        var91.cdir = -1;
                     }
                  }
               }

               var91.charFocus = null;
               var91.mobFocus = var91.aX[0];
               var362 = new Char[10];
               var134 = 0;

               try {
                  for(var134 = 0; var134 < var362.length; ++var134) {
                     Char var363;
                     if ((var92 = msg.reader().readInt()) == Char.myCharz().charID) {
                        var363 = Char.myCharz();
                     } else {
                        var363 = GameScr.findCharInMap(var92);
                     }

                     var362[var134] = var363;
                     if (var134 == 0) {
                        if (var91.cx <= var363.cx) {
                           var91.cdir = 1;
                        } else {
                           var91.cdir = -1;
                        }
                     }
                  }
               } catch (Exception var255) {
               }

               if (var134 > 0) {
                  var91.aY = new Char[var134];

                  for(var134 = 0; var134 < var91.aY.length; ++var134) {
                     var91.aY[var134] = var362[var134];
                  }

                  var91.charFocus = var91.aY[0];
                  var91.mobFocus = null;
               }
               break;
            case 0:
               c(msg);
               break;
            case 1:
               boolean var226 = msg.reader().readBoolean();
               Res.outz("isRes= " + var226);
               if (!var226) {
                  main.GameCanvas.startOKDlg(msg.reader().readUTF());
               } else {
                  main.GameCanvas.loginScr.isLogin2 = false;
                  Rms.saveRMSString("userAo" + ServerListScreen.ipSelect, "");
                  main.GameCanvas.endDlg();
                  main.GameCanvas.loginScr.doLogin();
               }
               break;
            case 2:
               Char.isLoadingMap = false;
               if (!GameScr.b) {
                  GameScr.gI().a();
               }

               BgItem.a();
               GameCanvas.endDlg();
               CreateCharScr.b = true;
               CreateCharScr.a().switchToMe();
               break;
            case 6:
               Char.myCharz().gold = msg.reader().readLong();
               Char.myCharz().luong = msg.reader().readInt();
               Char.myCharz().luongKhoa = msg.reader().readInt();
               Char.myCharz().xuStr = mSystem.numberTostring(Char.myCharz().gold);
               Char.myCharz().luongStr = mSystem.numberTostring((long)Char.myCharz().luong);
               Char.myCharz().luongKhoaStr = mSystem.numberTostring((long)Char.myCharz().luongKhoa);
               GameCanvas.endDlg();
               break;
            case 7:
               var366 = msg.reader().readByte();
               short var361 = msg.reader().readShort();
               String var131 = msg.reader().readUTF();
               GameCanvas.panel.a((byte)var366, var131, var361);
               break;
            case 11:
               int mobTempId = msg.reader().readUnsignedByte();
               Res.outz("====> 2 NEW DATA TEMPLATE  = " + mobTempId);
               if (Mob.arrMobTemplate == null || mobTempId < 0 || mobTempId >= Mob.arrMobTemplate.length || Mob.arrMobTemplate[mobTempId] == null) {
                  break;
               }
               if ((var70 = msg.reader().readByte()) != 0) {
                  Mob.arrMobTemplate[mobTempId].data.a(NinjaUtil.a(msg), var70);
               } else {
                  Mob.arrMobTemplate[mobTempId].data.a(NinjaUtil.a(msg));
               }

               for(var71 = 0; var71 < GameScr.vMob.size(); ++var71) {
                  Mob var72;
                  if ((var72 = (Mob)GameScr.vMob.elementAt(var71)).templateId == mobTempId) {
                     var72.v = Mob.arrMobTemplate[mobTempId].data.f;
                     var72.w = Mob.arrMobTemplate[mobTempId].data.g;
                  }
               }

               for(var71 = 0; var71 < GameScr.vCharInMap.size(); ++var71) {
                  Char var322;
                  if ((var322 = (Char)GameScr.vCharInMap.elementAt(var71)) != null && var322.mobMe != null && var322.mobMe.templateId == mobTempId) {
                     var322.mobMe.v = Mob.arrMobTemplate[mobTempId].data.f;
                     var322.mobMe.w = Mob.arrMobTemplate[mobTempId].data.g;
                  }
               }

               if (Char.myCharz().mobMe != null && Char.myCharz().mobMe.templateId == mobTempId) {
                  MobTemplate var10001 = Mob.arrMobTemplate[mobTempId];
                  Char.myCharz().mobMe.v = var10001.data.f;
                  var10001 = Mob.arrMobTemplate[mobTempId];
                  Char.myCharz().mobMe.w = var10001.data.g;
               }

               byte[] var323 = NinjaUtil.a(msg);
               Res.outz("mob image lent= " + var323.length);
               Image var324 = Image.createImage(var323, 0, var323.length);
               Mob.arrMobTemplate[mobTempId].data.a = var324;
               var73 = msg.reader().readByte();
               Mob.arrMobTemplate[mobTempId].data.e = var73;
               if (var73 == 1 || var73 == 2) {
                  b(msg, mobTempId);
               }
               break;
            case 20:
               this.i(msg);
               break;
            case 24:
               j(msg);
               break;
            case 27:
               var94 = new MyVector("menu open ui");
               msg.reader().readUTF();
               var2 = msg.reader().readByte();

               for(var336 = 0; var336 < var2; ++var336) {
                  var356 = msg.reader().readUTF();
                  Short var340 = new Short(msg.reader().readShort());
                  var94.addElement(new Command(var356, GameCanvas.instance, 88819, var340));
               }

               GameCanvas.menu.startAt(var94, 3);
               break;
            case 29:
               GameScr.gI().a(msg);
               AutoBoss.gI().isOpeningZonePanel = false;
               AutoPets.gI().isOpeningZonePanel = false;
               break;
            case 32:
               var123 = msg.reader().readShort();
               Res.outz("npc template id= " + var123);

               for(int var355 = 0; var355 < GameScr.vNpc.size(); ++var355) {
                  Npc var127;
                  if ((var127 = (Npc)GameScr.vNpc.elementAt(var355)).template.npcTemplateId == var123 && var127.equals(Char.myCharz().npcFocus)) {
                     var128 = msg.reader().readUTF();
                     var129 = new String[msg.reader().readByte()];

                     for(var130 = 0; var130 < var129.length; ++var130) {
                        var129[var130] = msg.reader().readUTF();
                     }

                     GameScr.gI();
                     GameScr.a(var129, var127);
                     ChatPopup.c(var128, 100000, var127);
                     return;
                  }
               }

               var126 = new Npc(var123, 0, -100, 100, var123, GameScr.info1.charId[Char.myCharz().cgender][2]);
               Res.outz(Char.myCharz().npcFocus != null ? "!null" : "null");
               var356 = msg.reader().readUTF();
               String[] var357 = new String[msg.reader().readByte()];

               for(var358 = 0; var358 < var357.length; ++var358) {
                  var357[var358] = msg.reader().readUTF();
               }

               try {
                  short var359 = msg.reader().readShort();
                  var126.avatar = var359;
               } catch (Exception e) {
               }

               Res.outz(Char.myCharz().npcFocus != null ? "!null" : "null");
               GameScr.gI();
               GameScr.a(var357, var126);
               ChatPopup.c(var356, 100000, var126);
               break;
            case 33:
               InfoDlg.hide();
               GameCanvas.clearKeyHold();
               GameCanvas.clearKeyPressed();
               var94 = new MyVector("vt menu");

               try {
                  while(true) {
                     var128 = msg.reader().readUTF();
                     var94.addElement(new Command(var128, GameCanvas.instance, 88822, (Object)null));
                  }
               } catch (Exception e) {
                  if (Char.myCharz().npcFocus == null) {
                     return;
                  }

                  for(var336 = 0; var336 < Char.myCharz().npcFocus.template.menu.length; ++var336) {
                     var129 = Char.myCharz().npcFocus.template.menu[var336];
                     var94.addElement(new Command(var129[0], GameCanvas.instance, 88820, var129));
                  }

                  GameCanvas.menu.startAt(var94);
                  break;
               }
            case 38:
               InfoDlg.hide();
               var123 = msg.reader().readShort();
               Res.outz("OPEN_UI_SAY ID= " + var123);
               var124 = Res.changeString(msg.reader().readUTF());

               for(var358 = 0; var358 < GameScr.vNpc.size(); ++var358) {
                  var126 = (Npc)GameScr.vNpc.elementAt(var358);
                  Res.outz("npc id= " + var126.template.npcTemplateId);
                  if (var126.template.npcTemplateId == var123) {
                     ChatPopup.b(var124, 100000, var126);
                     GameCanvas.panel.hideNow();
                     return;
                  }
               }

               Npc var354;
               if ((var354 = new Npc(var123, 0, 0, 0, var123, GameScr.info1.charId[Char.myCharz().cgender][2])).template.npcTemplateId == 5) {
                  var354.charID = 5;
               }

               try {
                  var354.avatar = msg.reader().readShort();
               } catch (Exception var234) {
               }

               ChatPopup.b(var124, 100000, var354);
               GameCanvas.panel.hideNow();
               break;
            case 39:
               GameScr.gI().aa = 2;
               GameScr.gI();
               break;
            case 40:
               GameCanvas.taskTick = 150;
               short var101 = msg.reader().readShort();
               var130 = msg.reader().readByte();
               Res.outz("TASK GET index= " + var130);
               String var103 = Res.changeString(msg.reader().readUTF());
               String var104 = Res.changeString(msg.reader().readUTF());
               String[] var105;
               String[] var106 = new String[(var105 = new String[msg.reader().readByte()]).length];
               GameScr.ab = new int[var105.length];
               GameScr.ac = new int[var105.length];
               short[] var107 = new short[var105.length];
               short var108 = -1;

               int var341;
               for(var341 = 0; var341 < var105.length; ++var341) {
                  String var343 = Res.changeString(msg.reader().readUTF());
                  GameScr.ab[var341] = msg.reader().readByte();
                  GameScr.ac[var341] = msg.reader().readShort();
                  String var345 = Res.changeString(msg.reader().readUTF());
                  var107[var341] = -1;
                  if (!var343.equals("")) {
                     var105[var341] = var343;
                     var106[var341] = var345;
                  }
               }

               try {
                  var108 = msg.reader().readShort();

                  for(var341 = 0; var341 < var105.length; ++var341) {
                     var107[var341] = msg.reader().readShort();
                  }
               } catch (Exception var252) {
               }

               Char.myCharz().taskMaint = new Task(var101, (byte)var130, var103, var104, var105, var107, var108, var106);
               if (Char.myCharz().npcFocus != null) {
                  Npc.clearEffTask();
               }

               Char.taskAction(false);
               break;
            case 41:
               GameCanvas.taskTick = 100;
               Res.outz("TASK NEXT");
               ++Char.myCharz().taskMaint.index;
               Char.myCharz().taskMaint.count = 0;
               Npc.clearEffTask();
               Char.taskAction(true);
               break;
            case 43:
               GameCanvas.taskTick = 50;
               Char.myCharz().taskMaint.count = msg.reader().readShort();
               if (Char.myCharz().npcFocus != null) {
                  Npc.clearEffTask();
               }

               try {
                  var110 = msg.reader().readShort();
                  var344 = msg.reader().readShort();
                  Char.myCharz().bA = var110;
                  Char.myCharz().bB = var344;
                  Res.outz("CMD   TASK_UPDATE:43_mapID =    x|y " + var110 + "|" + var344);
                  var349 = 0;

                  while(true) {
                     if (var349 >= TileMap.vGo.size()) {
                        break label6306;
                     }

                     Res.outz("===> " + TileMap.vGo.elementAt(var349));
                     ++var349;
                  }
               } catch (Exception var254) {
                  break;
               }
            case 46:
               Char.isLockKey = false;
               Char.myCharz().setResetPoint(msg.reader().readShort(), msg.reader().readShort());
               break;
            case 47:
               GameScr.gI().q();
               break;
            case 50:
               var344 = msg.reader().readByte();
               Panel.as.removeAllElements();
               var349 = 0;

               while(true) {
                  if (var349 >= var344) {
                     break label6306;
                  }

                  GameInfo var111;
                  (var111 = new GameInfo()).c = msg.reader().readShort();
                  var111.a = msg.reader().readUTF();
                  var111.b = msg.reader().readUTF();
                  Panel.as.addElement(var111);
                  boolean var348 = Rms.loadRMSInt(String.valueOf(var111.c)) != -1;
                  var111.d = var348;
                  ++var349;
               }
            case 54:
               if ((var91 = GameScr.findCharInMap(msg.reader().readInt())) == null) {
                  return;
               }

               int var135 = msg.reader().readUnsignedByte();
               if ((TileMap.tileTypeAtPixel(var91.cx, var91.cy) & 2) == 2) {
                  var91.setSkillPaint(GameScr.sks[var135], 0);
               } else {
                  var91.setSkillPaint(GameScr.sks[var135], 1);
               }

               Mob[] var136 = new Mob[10];
               var134 = 0;

               try {
                  for(var134 = 0; var134 < var136.length; ++var134) {
                     (new StringBuffer("SA769991v4-num")).append(var134).toString();
                     Mob var137 = (Mob)GameScr.vMob.elementAt(msg.reader().readByte());
                     var136[var134] = var137;
                     if (var134 == 0) {
                        if (var91.cx <= var137.x) {
                           var91.cdir = 1;
                        } else {
                           var91.cdir = -1;
                        }
                     }

                     (new StringBuffer("SA769991v5-num")).append(var134).toString();
                  }
               } catch (Exception var253) {
               }

               if (var134 > 0) {
                  var91.aX = new Mob[var134];

                  for(var134 = 0; var134 < var91.aX.length; ++var134) {
                     var91.aX[var134] = var136[var134];
                  }

                  var91.charFocus = null;
                  var91.mobFocus = var91.aX[0];
               }
               break;
            case 56:
               boolean var333;
               int var334;
               byte var335;
               if ((var92 = msg.reader().readInt()) == Char.myCharz().charID) {
                  var333 = false;
                  (var91 = Char.myCharz()).cHP = msg.readInt();
                  if ((var334 = msg.readInt()) != 0) {
                     var91.K();
                  }

                  try {
                     var333 = msg.reader().readBoolean();
                     if ((var335 = msg.reader().readByte()) != -1) {
                        Res.outz("hit eff= " + var335);
                        EffecMn.addEff(new Effect(var335, var91.cx, var91.cy, 3, 1, -1));
                     }
                  } catch (Exception e) {
                  }

                  if (Char.myCharz().cTypePk != 4) {
                     if (var334 == 0) {
                        GameScr.startFlyText(mResources.miss, var91.cx, var91.cy - var91.ch, 0, -3, 7);
                     } else {
                        GameScr.startFlyText("-" + var334, var91.cx, var91.cy - var91.ch, 0, -3, !var333 ? 0 : 3);
                     }
                  }
               } else {
                  if ((var91 = GameScr.findCharInMap(var92)) == null) {
                     return;
                  }

                  var91.cHP = msg.readInt();
                  var333 = false;
                  if ((var334 = msg.readInt()) != 0) {
                     var91.K();
                  }

                  try {
                     var333 = msg.reader().readBoolean();
                     if ((var335 = msg.reader().readByte()) != -1) {
                        Res.outz("hit eff= " + var335);
                        EffecMn.addEff(new Effect(var335, var91.cx, var91.cy, 3, 1, -1));
                     }
                  } catch (Exception var232) {
                  }

                  if (var91.cTypePk != 4) {
                     if (var334 == 0) {
                        GameScr.startFlyText(mResources.miss, var91.cx, var91.cy - var91.ch, 0, -3, 4);
                     } else {
                        GameScr.startFlyText("-" + var334, var91.cx, var91.cy - var91.ch, 0, -3, !var333 ? 5 : 3);
                     }
                  }
               }
               break;
            case 57:
               (var94 = new MyVector("vmenu UI")).addElement(new Command(msg.reader().readUTF(), GameCanvas.instance, 88817, (Object)null));
               GameCanvas.menu.startAt(var94);
               break;
            case 58:
               Char var95;
               if ((var92 = msg.reader().readInt()) == Char.myCharz().charID) {
                  var95 = Char.myCharz();
               } else {
                  var95 = GameScr.findCharInMap(var92);
               }

               var95.aZ = new short[3];
               var95.aZ[0] = 0;
               short var97 = msg.reader().readShort();
               short var98 = msg.reader().readShort();
               var95.aZ[1] = var97;
               var95.aZ[2] = var98;

               try {
                  Char var96;
                  if ((var92 = msg.reader().readInt()) == Char.myCharz().charID) {
                     var96 = Char.myCharz();
                  } else {
                     var96 = GameScr.findCharInMap(var92);
                  }

                  var96.cx = var97;
                  var96.cy = var98;
               } catch (Exception e) {
                  e.printStackTrace();
               }
               break;
            case 62:
               if ((var91 = GameScr.findCharInMap(msg.reader().readInt())) != null) {
                  var91.bb = Char.myCharz().charID;
                  Char.myCharz().npcFocus = null;
                  Char.myCharz().mobFocus = null;
                  Char.myCharz().itemFocus = null;
                  Char.myCharz().charFocus = var91;
                  Char.cn = true;
                  GameScr.info1.addInfo(var91.cName + mResources.bG, 0);
               }
               break;
            case 63:
               Char.myCharz().bb = msg.reader().readInt();
               Char.myCharz().npcFocus = null;
               Char.myCharz().mobFocus = null;
               Char.myCharz().itemFocus = null;
               Char.myCharz().charFocus = GameScr.findCharInMap(Char.myCharz().bb);
               Char.cn = true;
               break;
            case 64:
               var91 = Char.myCharz();

               try {
                  var91 = GameScr.findCharInMap(msg.reader().readInt());
               } catch (Exception e) {
               }

               var91.bb = -9999;
               break;
            case 65:
               var2 = msg.reader().readByte();
               String var225 = msg.reader().readUTF();
               var229 = msg.reader().readShort();
               if (ItemTime.isExistMessage(var2)) {
                  if (var229 != 0) {
                     ItemTime.getMessageById(var2).initTimeText(var2, var225, var229);
                  } else {
                     GameScr.textTime.removeElement(ItemTime.getMessageById(var2));
                  }
               } else {
                  ItemTime var232;
                  (var232 = new ItemTime()).initTimeText(var2, var225, var229);
                  GameScr.textTime.addElement(var232);
               }

               Res.outz("idMessageTime + messageStr + timeMessage:::  " + var2 + "_" + var225 + "_" + var229);
               break;
            case 66:
               this.h(msg);
               break;
            case 68:
               Res.outz("ADD ITEM TO MAP --------------------------------------");
               var110 = msg.reader().readShort();
               short var112 = msg.reader().readShort();
               short var113 = msg.reader().readShort();
               var114 = msg.reader().readShort();
               int var115 = msg.reader().readInt();
               short var116 = 0;
               if (var115 == -2) {
                  var116 = msg.reader().readShort();
               }

               ItemMap var117 = new ItemMap(var115, var110, var112, var113, var114, var116);
               boolean var118 = false;

               for(int var119 = 0; var119 < GameScr.vItemMap.size(); ++var119) {
                  if (((ItemMap)GameScr.vItemMap.elementAt(var119)).itemMapID == var117.itemMapID) {
                     var118 = true;
                     break;
                  }
               }

               if (!var118) {
                  GameScr.vItemMap.addElement(var117);
               }
               break;
            case 69:
               SoundMn.a = msg.reader().readByte() != 0;
               break;
            case 81:
               GameScr.vMob.elementAt(msg.reader().readUnsignedByte());
               msg.reader().readBoolean();
               break;
            case 82:
               ((Mob)GameScr.vMob.elementAt(msg.reader().readUnsignedByte())).isDontMove = msg.reader().readBoolean();
               break;
            case 83:
               if ((var92 = msg.reader().readInt()) == Char.myCharz().charID) {
                  var91 = Char.myCharz();
               } else {
                  var91 = GameScr.findCharInMap(var92);
               }

               if (var91 == null) {
                  return;
               }

               Mob var93 = (Mob)GameScr.vMob.elementAt(msg.reader().readUnsignedByte());
               if (var91.mobMe != null) {
                  var91.mobMe.attackOtherMob(var93);
               }
               break;
            case 84:
               if ((var92 = msg.reader().readInt()) == Char.myCharz().charID) {
                  var91 = Char.myCharz();
               } else if ((var91 = GameScr.findCharInMap(var92)) == null) {
                  return;
               }

               var91.cHP = var91.cHPFull;
               var91.cMP = var91.cMPFull;
               var91.cx = msg.reader().readShort();
               var91.cy = msg.reader().readShort();
               var91.L();
               break;
            case 85:
               GameScr.vMob.elementAt(msg.reader().readUnsignedByte());
               msg.reader().readBoolean();
               break;
            case 86:
               Mob var90;
               (var90 = (Mob)GameScr.vMob.elementAt(msg.reader().readUnsignedByte())).isIce = msg.reader().readBoolean();
               if (!var90.isIce) {
                  ServerEffect.addServerEffect(77, var90.x, var90.y - 9, 1);
               }
               break;
            case 87:
               ((Mob)GameScr.vMob.elementAt(msg.reader().readUnsignedByte())).isWind = msg.reader().readBoolean();
               break;
            case 88:
               String var99 = msg.reader().readUTF();
               new Short(msg.reader().readShort());
               break;
            case 90:
               requestItemPlayer(msg);
               break;
            case 92:
               if (GameCanvas.currentScreen == GameScr.c) {
                  GameCanvas.endDlg();
               }

               String var85 = msg.reader().readUTF();
               String var86 = Res.changeString(msg.reader().readUTF());
               Res.outz("chat text= " + var86);
               String var87 = "";
               Char var88 = null;
               byte var89 = 0;
               if (!var85.equals("")) {
                  (var88 = new Char()).charID = msg.reader().readInt();
                  var88.head = msg.reader().readShort();
                  var88.headICON = msg.reader().readShort();
                  var88.body = msg.reader().readShort();
                  var88.bag = msg.reader().readShort();
                  var88.leg = msg.reader().readShort();
                  var89 = msg.reader().readByte();
                  var88.cName = var85;
               }

               var87 = var87 + var86;
               InfoDlg.hide();
               if (var85.equals("")) {
                  GameScr.info1.addInfo(var87, 0);
               } else {
                  GameScr.info2.a(var87, var88, var89 == 0);
                  if (GameCanvas.panel.isShow && GameCanvas.panel.type == 8) {
                     GameCanvas.panel.x();
                  }
               }
               break;
            case 94:
               GameScr.info1.addInfo(msg.reader().readUTF(), 0);
               break;
            case 112:
               if ((var5 = msg.reader().readByte()) == 0) {
                  Panel.q = msg.reader().readShort();
                  Panel.p = msg.reader().readUTF();
               } else if (var5 == 1) {
                  var2 = msg.reader().readByte();
                  Char.myCharz().infoSpeacialSkill = new String[var2][];
                  Char.myCharz().aL = new short[var2][];
                  GameCanvas.panel.aB = new String[var2][];

                  for(var3 = 0; var3 < var2; ++var3) {
                     GameCanvas.panel.aB[var3] = new String[2];
                     if ((var4 = Res.a(msg.reader().readUTF(), "\n", 0)).length == 2) {
                        GameCanvas.panel.aB[var3] = var4;
                     }

                     if (var4.length == 1) {
                        GameCanvas.panel.aB[var3][0] = var4[0];
                        GameCanvas.panel.aB[var3][1] = "";
                     }

                     var5 = msg.reader().readByte();
                     Char.myCharz().infoSpeacialSkill[var3] = new String[var5];
                     Char.myCharz().aL[var3] = new short[var5];

                     for(var6 = 0; var6 < var5; ++var6) {
                        Char.myCharz().aL[var3][var6] = msg.reader().readShort();
                        Char.myCharz().infoSpeacialSkill[var3][var6] = msg.reader().readUTF();
                     }
                  }

                  GameCanvas.panel.tabName[25] = GameCanvas.panel.aB;
                  GameCanvas.panel.E();
                  GameCanvas.panel.show();
               }
         }

         int var8;
         int var11;
         int var253;
         Mob var269;
         Char var274;
         byte var286;
         int var287;
         Char var295;
         switch (msg.command) {
            case -75:
               var269 = null;

               try {
                  var269 = (Mob)GameScr.vMob.elementAt(msg.reader().readUnsignedByte());
               } catch (Exception e) {
               }

               if (var269 == null) {
                  return;
               } else {
                  var269.levelBoss = msg.reader().readByte();
                  if (var269.levelBoss <= 0) {
                     return;
                  }

                  var269.S = Res.random(0, 3);
                  return;
               }
            case -73:
               var230 = msg.reader().readByte();

               for(var233 = 0; var233 < GameScr.vNpc.size(); ++var233) {
                  Npc var288;
                  if ((var288 = (Npc)GameScr.vNpc.elementAt(var233)).template.npcTemplateId == var230) {
                     if (msg.reader().readByte() == 0) {
                        var288.de = true;
                     } else {
                        var288.de = false;
                     }

                     return;
                  }
               }

               return;
            case -17:
               Char.myCharz().meDead = true;
               Char.myCharz().cPk = msg.reader().readByte();
               Char.myCharz().a(msg.reader().readShort(), msg.reader().readShort());

               try {
                  Char.myCharz().cPower = msg.reader().readLong();
                  Char.myCharz().applyCharLevelPercent();
               } catch (Exception e) {
               }

               Char.myCharz();
               return;
            case -16:
               if (Char.myCharz().co != 0 || Char.myCharz().cp != 0) {
                  Char.myCharz().cx = Char.myCharz().co;
                  Char.myCharz().cy = Char.myCharz().cp;
                  Char.myCharz().co = Char.myCharz().cp = 0;
               }

               Char.myCharz().L();
               Char.myCharz().isLockMove = false;
               Char.myCharz().meDead = false;
               return;
            case -13:
               if ((var253 = msg.reader().readUnsignedByte()) <= GameScr.vMob.size() - 1 && var253 >= 0) {
                  (var269 = (Mob)GameScr.vMob.elementAt(var253)).sys = msg.reader().readByte();
                  var269.levelBoss = msg.reader().readByte();
                  if (var269.levelBoss != 0) {
                     var269.S = Res.random(0, 3);
                  }

                  var269.x = var269.xFirst;
                  var269.y = var269.yFirst;
                  Res.outz("HOI SINH x= " + var269.xFirst + " y= " + var269.yFirst);
                  var269.status = 5;
                  var269.isDisable = false;
                  var269.hp = msg.reader().readInt();
                  var269.maxHp = var269.hp;
                  var269.updateHp_bar();
                  ServerEffect.addServerEffect(60, var269.x, var269.y, 1);
                  return;
               }

               return;
            case -12:
               Res.outz("SERVER SEND MOB DIE");
               var269 = null;

               try {
                  var269 = (Mob)GameScr.vMob.elementAt(msg.reader().readUnsignedByte());
               } catch (Exception e) {
               }

               if (var269 == null || var269.status == 0 || var269.status == 0) {
                  return;
               } else {
                  var269.startDie();

                  try {
                     var11 = msg.readInt();
                     if (msg.reader().readBoolean()) {
                        GameScr.startFlyText("-" + var11, var269.x, var269.y - var269.w, 0, -2, 3);
                     } else {
                        GameScr.startFlyText("-" + var11, var269.x, var269.y - var269.w, 0, -2, 5);
                     }

                     var286 = msg.reader().readByte();

                     for(var287 = 0; var287 < var286; ++var287) {
                        ItemMap var300 = new ItemMap(msg.reader().readShort(), msg.reader().readShort(), var269.x, var269.y, msg.reader().readShort(), msg.reader().readShort());
                        var3 = msg.reader().readInt();
                        var300.playerId = var3;
                        Res.outz("playerid= " + var3 + " my id= " + Char.myCharz().charID);
                        GameScr.vItemMap.addElement(var300);
                        if (Res.g(var300.y - Char.myCharz().cy) < 24 && Res.g(var300.x - Char.myCharz().cx) < 24) {
                           Char.myCharz().charFocus = null;
                        }
                     }

                     return;
                  } catch (Exception var246) {
                     return;
                  }
               }
            case -11:
               var269 = null;

               try {
                  var11 = msg.reader().readUnsignedByte();
                  Res.outz("mob index= " + var11);
                  var269 = (Mob)GameScr.vMob.elementAt(var11);
               } catch (Exception var226) {
               }

               if (var269 == null) {
                  return;
               }

               Char.myCharz().af = false;
               Char.isLockKey = false;
               var11 = msg.readInt();

               int var12;
               try {
                  var12 = msg.readInt();
               } catch (Exception var225) {
                  var12 = 0;
               }

               if (var269.isBusyAttackSomeOne) {
                  Char.myCharz().doInjure(var11, var12, false, true);
               } else {
                  var269.dame = var11;
                  var269.F = var12;
                  var269.setAttack(Char.myCharz());
               }

               return;
            case -10:
               var269 = null;

               try {
                  var269 = (Mob)GameScr.vMob.elementAt(msg.reader().readUnsignedByte());
               } catch (Exception e) {
               }

               if (var269 != null) {
                  if ((var295 = GameScr.findCharInMap(msg.reader().readInt())) == null) {
                     return;
                  }

                  var11 = msg.readInt();
                  var269.dame = var295.cHP - var11;

                  try {
                     var295.cMP = msg.readInt();
                  } catch (Exception var223) {
                  }

                  if (var269.isBusyAttackSomeOne) {
                     var295.doInjure(var269.dame, 0, false, true);
                  } else {
                     var269.setAttack(var295);
                  }

                  return;
               }

               return;
            case -9:
               var269 = null;

               try {
                  var269 = (Mob)GameScr.vMob.elementAt(msg.reader().readUnsignedByte());
               } catch (Exception var222) {
               }

               if (var269 == null) {
                  return;
               } else {
                  var269.hp = msg.readInt();
                  var269.updateHp_bar();
                  if ((var11 = msg.readInt()) == 1) {
                     return;
                  } else {
                     if (var11 > 1) {
                        var269.d();
                     }

                     boolean var292 = msg.reader().readBoolean();
                     if ((var286 = msg.reader().readByte()) != -1) {
                        EffecMn.addEff(new Effect(var286, var269.x, var269.getY(), 3, 1, -1));
                     }

                     if (var292) {
                        GameScr.startFlyText("-" + var11, var269.x, var269.getY() - var269.getH(), 0, -2, 3);
                        return;
                     } else if (var11 == 0) {
                        var269.x = var269.xFirst;
                        var269.y = var269.yFirst;
                        GameScr.startFlyText(mResources.miss, var269.x, var269.getY() - var269.getH(), 0, -2, 4);
                        return;
                     } else {
                        if (var11 <= 1) {
                           return;
                        }

                        GameScr.startFlyText("-" + var11, var269.x, var269.getY() - var269.getH(), 0, -2, 5);
                        return;
                     }
                  }
               }
            case -8:
               if ((var295 = GameScr.findCharInMap(msg.reader().readInt())) == null) {
                  return;
               }

               var295.cPk = msg.reader().readByte();
               var295.b(msg.reader().readShort(), msg.reader().readShort());
               return;
            case -7:
               var8 = msg.reader().readInt();

               for(var253 = 0; var253 < GameScr.vCharInMap.size(); ++var253) {
                  var274 = null;

                  try {
                     var274 = (Char)GameScr.vCharInMap.elementAt(var253);
                  } catch (Exception var221) {
                  }

                  if (var274 == null) {
                     return;
                  }

                  if (var274.charID == var8) {
                     (new StringBuffer("SA8x2y")).append(var253).toString();
                     var274.b(msg.reader().readShort(), msg.reader().readShort(), 0);
                     System.currentTimeMillis();
                     return;
                  }
               }

               return;
            case -6:
               Res.outz("PLAYER REMOVED!!!!!============");
               var8 = msg.reader().readInt();

               for(var253 = 0; var253 < GameScr.vCharInMap.size(); ++var253) {
                  if ((var274 = (Char)GameScr.vCharInMap.elementAt(var253)) != null && var274.charID == var8) {
                     if (!var274.bc && !var274.isTeleport1) {
                        ServerEffect.addServerEffect(60, var274.cx, var274.cy, 1);
                     }

                     if (!var274.isTeleport1) {
                        GameScr.vCharInMap.removeElementAt(var253);
                     }

                     return;
                  }
               }

               return;
            case -5:
               var6 = msg.reader().readInt();
               Object var299;
               if ((var224 = msg.reader().readInt()) != -100) {
                  ((Char)((Char)(var299 = new Char()))).charID = var6;
                  ((Char)var299).ah = var224;
               } else {
                  ((Char)((Char)(var299 = new Mabu()))).charID = var6;
                  ((Char)var299).ah = var224;
               }

               if (((Char)var299).ah == -2) {
                  ((Char)var299).cD = true;
               }

               byte var241;
               if (onMessage((Char)var299, msg)) {
                  var241 = msg.reader().readByte();
                  if (((Char)var299).cy <= 10 && var241 != 0 && var241 != 2) {
                     Teleport var283;
                     (var283 = new Teleport(((Char)var299).cx, ((Char)var299).cy, ((Char)var299).head, ((Char)var299).cdir, 1, false, var241 == 1 ? ((Char)var299).cgender : var241)).id = ((Char)var299).charID;
                     ((Char)var299).isTeleport = true;
                     Teleport.addTeleport(var283);
                  }

                  if (var241 == 2) {
                     ((Char)var299).r();
                  }

                  for(var8 = 0; var8 < GameScr.vMob.size(); ++var8) {
                     Mob var261;
                     if ((var261 = (Mob)GameScr.vMob.elementAt(var8)) != null && var261.isMobMe && var261.mobId == ((Char)var299).charID) {
                        Res.outz("co 1 con quai");
                        ((Char)var299).mobMe = var261;
                        ((Char)var299).mobMe.x = ((Char)var299).cx;
                        ((Char)var299).mobMe.y = ((Char)var299).cy - 40;
                        break;
                     }
                  }

                  GameScr.removeCharInMap(var6);
                  GameScr.vCharInMap.addElement(var299);
                  ((Char)var299).isMonkey = msg.reader().readByte();
                  short var250;
                  if ((var250 = msg.reader().readShort()) != -1) {
                     ((Char)var299).bu = true;
                     if (var250 != 346 && var250 != 347 && var250 != 348) {
                        if (var250 != 349 && var250 != 350 && var250 != 351) {
                           if (var250 == 396) {
                              ((Char)var299).bw = true;
                           } else if (var250 == 532) {
                              ((Char)var299).bx = true;
                           } else if (var250 >= Char.bs) {
                              ((Char)var299).bt = var250;
                           }
                        } else {
                           ((Char)var299).bv = true;
                        }
                     } else {
                        ((Char)var299).bv = false;
                     }
                  } else {
                     ((Char)var299).bu = false;
                  }
               }

               var241 = msg.reader().readByte();
               ((Char)var299).cFlag = var241;
               ((Char)var299).isNhapThe = msg.reader().readByte() == 1;

               try {
                  ((Char)var299).idAuraEff = msg.reader().readShort();
                  ((Char)var299).idEff_Set_Item = (short)msg.reader().readByte();
                  ((Char)var299).idHat = msg.reader().readShort();
               } catch (Exception var220) {
               }

               GameScr.gI();
               GameScr.a(((Char)var299).charID, ((Char)var299).cFlag);
               if (((Char)var299).bag < 201 || ((Char)var299).bag >= 255) {
                  for(var8 = 0; var8 < 54; ++var8) {
                     ((Char)var299).b((int)0, (int)(var8 + 201));
                  }

                  return;
               }

               Effect var294;
               (var294 = new Effect(((Char)var299).bag, (Char)var299, 2, -1, 10, (byte)1)).b = 5;
               ((Char)var299).a(var294);
               return;
            case -3:
               var2 = msg.reader().readByte();
               var3 = msg.reader().readInt();
               if (var2 == 0) {
                  var10000 = Char.myCharz();
                  var10000.cPower += (long)var3;
               }

               if (var2 == 1) {
                  var10000 = Char.myCharz();
                  var10000.cTiemNang += (long)var3;
               }

               if (var2 == 2) {
                  var10000 = Char.myCharz();
                  var10000.cPower += (long)var3;
                  var10000 = Char.myCharz();
                  var10000.cTiemNang += (long)var3;
               }

               Char.myCharz().applyCharLevelPercent();
               if (Char.myCharz().cTypePk == 3) {
                  return;
               } else {
                  GameScr.startFlyText((var3 > 0 ? "+" : "") + var3, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch, 0, -4, 2);
                  if (var3 > 0 && Char.myCharz().petFollow != null && Char.myCharz().petFollow.a == 5002) {
                     ServerEffect.addServerEffect(55, Char.myCharz().petFollow.i, Char.myCharz().petFollow.e, 1);
                     ServerEffect.addServerEffect(55, Char.myCharz().cx, Char.myCharz().cy, 1);
                     return;
                  }

                  return;
               }
            case -2:
               var224 = msg.reader().readInt();
               var10000 = Char.myCharz();
               var10000.au += var224;
               GameScr.startFlyText(var224 > 0 ? "+" + var224 : "" + var224, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch - 10, 0, -2, 1);
               return;
            case -1:
               var233 = msg.reader().readInt();
               var10000 = Char.myCharz();
               var10000.gold += (long)var233;
               Char.myCharz().xuStr = mSystem.numberTostring(Char.myCharz().gold);
               var10000 = Char.myCharz();
               var10000.au -= var233;
               GameScr.startFlyText("+" + var233, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch - 10, 0, -2, 1);
               return;
            case 18:
               var286 = msg.reader().readByte();

               for(var287 = 0; var287 < var286; ++var287) {
                  var224 = msg.reader().readInt();
                  short var297 = msg.reader().readShort();
                  var229 = msg.reader().readShort();
                  var233 = msg.readInt();
                  Char var281;
                  if ((var281 = GameScr.findCharInMap(var224)) != null) {
                     var281.cx = var297;
                     var281.cy = var229;
                     var281.cHP = var233;
                     System.currentTimeMillis();
                  }
               }

               return;
            case 19:
               Char.myCharz();
               msg.reader().readUnsignedShort();
               Char.myCharz();
               msg.reader().readUnsignedShort();
               return;
            case 44:
               var11 = msg.reader().readInt();
               String var285 = msg.reader().readUTF();
               Res.outz("user id= " + var11 + " text= " + var285);
               if (Char.myCharz().charID == var11) {
                  var295 = Char.myCharz();
               } else {
                  var295 = GameScr.findCharInMap(var11);
               }

               if (var295 == null) {
                  return;
               }

               var295.a(var285);
               return;
            case 45:
               var269 = null;

               try {
                  var269 = (Mob)GameScr.vMob.elementAt(msg.reader().readUnsignedByte());
               } catch (Exception var219) {
               }

               if (var269 != null) {
                  var269.hp = msg.reader().readInt();
                  var269.updateHp_bar();
                  GameScr.startFlyText(mResources.miss, var269.x, var269.y - var269.w, 0, -2, 4);
               }

               return;
            case 66:
               Res.outz("ME DIE XP DOWN NOT IMPLEMENT YET!!!!!!!!!!!!!!!!!!!!!!!!!!");
               return;
            case 74:
               var269 = null;

               try {
                  var269 = (Mob)GameScr.vMob.elementAt(msg.reader().readUnsignedByte());
               } catch (Exception var218) {
               }

               if (var269 == null || var269.status == 0 || var269.status == 0) {
                  return;
               } else {
                  var269.status = 0;
                  ServerEffect.addServerEffect(60, var269.x, var269.y, 1);
                  ItemMap var293 = new ItemMap(msg.reader().readShort(), msg.reader().readShort(), var269.x, var269.y, msg.reader().readShort(), msg.reader().readShort());
                  GameScr.vItemMap.addElement(var293);
                  if (Res.g(var293.y - Char.myCharz().cy) >= 24 || Res.g(var293.x - Char.myCharz().cx) >= 24) {
                     return;
                  }

                  Char.myCharz().charFocus = null;
                  return;
               }
            case 95:
               var3 = msg.reader().readInt();
               var10000 = Char.myCharz();
               var10000.gold += (long)var3;
               Char.myCharz().xuStr = mSystem.numberTostring(Char.myCharz().gold);
               GameScr.startFlyText(var3 > 0 ? "+" + var3 : "" + var3, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch - 10, 0, -2, 1);
               return;
            case 96:
               Char.myCharz().be.addElement(new TaskOrder(msg.reader().readByte(), msg.reader().readShort(), msg.reader().readShort(), msg.reader().readUTF(), msg.reader().readUTF(), msg.reader().readByte(), msg.reader().readByte()));
               return;
            case 97:
               var230 = msg.reader().readByte();

               for(var233 = 0; var233 < Char.myCharz().be.size(); ++var233) {
                  TaskOrder var298;
                  if ((var298 = (TaskOrder)Char.myCharz().be.elementAt(var233)).a == var230) {
                     var298.b = msg.reader().readShort();
                     return;
                  }
               }

               return;
            default:
         }
      } catch (Exception var256) {
         (new StringBuffer(String.valueOf(var256.getMessage()))).append(" ").append(var256.toString()).toString();
         var256.printStackTrace();
      } finally {
         if (msg != null) {
            msg.cleanup();
         }

      }
   }

   private static void c(Message var0) throws IOException {
      byte var1;
      ChooseCharScr.a = new PlayerData[var1 = var0.reader().readByte()];
      Res.outz("[LEN] sl nguoi choi " + var1);

      for(int var2 = 0; var2 < var1; ++var2) {
         int var3 = var0.reader().readInt();
         String var4 = var0.reader().readUTF();
         short var5 = var0.reader().readShort();
         short var6 = var0.reader().readShort();
         short var7 = var0.reader().readShort();
         long var8 = var0.reader().readLong();
         ChooseCharScr.a[var2] = new PlayerData(var3, var4, var5, var6, var7, var8);
      }

      GameCanvas.H.switchToMe();
      GameCanvas.H.a(var1);
   }

   private static void onMessage(DataInputStream var0) throws IOException {
      GameScr.vcSkill = var0.readByte();
      GameScr.gI().K = new SkillOptionTemplate[var0.readByte()];

      int var1;
      for(var1 = 0; var1 < GameScr.gI().K.length; ++var1) {
         GameScr.gI().K[var1] = new SkillOptionTemplate();
         GameScr.gI();
         GameScr.gI();
         var0.readUTF();
      }

      GameScr.nClass = new NClass[var0.readByte()];

      for(var1 = 0; var1 < GameScr.nClass.length; ++var1) {
         GameScr.nClass[var1] = new NClass();
         GameScr.nClass[var1].a = var1;
         var0.readUTF();
         GameScr.nClass[var1].b = new SkillTemplate[var0.readByte()];

         for(int var2 = 0; var2 < GameScr.nClass[var1].b.length; ++var2) {
            GameScr.nClass[var1].b[var2] = new SkillTemplate();
            GameScr.nClass[var1].b[var2].id = var0.readByte();
            GameScr.nClass[var1].b[var2].name = var0.readUTF();
            GameScr.nClass[var1].b[var2].maxPoint = var0.readByte();
            GameScr.nClass[var1].b[var2].manaUseType = var0.readByte();
            GameScr.nClass[var1].b[var2].type = var0.readByte();
            GameScr.nClass[var1].b[var2].iconId = var0.readShort();
            GameScr.nClass[var1].b[var2].damInfo = var0.readUTF();
            short var3 = 130;
            if (GameCanvas.w == 128 || GameCanvas.h <= 208) {
               var3 = 100;
            }

            GameScr.nClass[var1].b[var2].description = mFont.tahoma_7_green2.splitFontArray(var0.readUTF(), var3);
            GameScr.nClass[var1].b[var2].skills = new Skill[var0.readByte()];

            for(int var4 = 0; var4 < GameScr.nClass[var1].b[var2].skills.length; ++var4) {
               GameScr.nClass[var1].b[var2].skills[var4] = new Skill();
               GameScr.nClass[var1].b[var2].skills[var4].skillId = var0.readShort();
               GameScr.nClass[var1].b[var2].skills[var4].template = GameScr.nClass[var1].b[var2];
               GameScr.nClass[var1].b[var2].skills[var4].point = var0.readByte();
               GameScr.nClass[var1].b[var2].skills[var4].d = var0.readLong();
               GameScr.nClass[var1].b[var2].skills[var4].manaUse = var0.readShort();
               GameScr.nClass[var1].b[var2].skills[var4].coolDown = var0.readInt();
               GameScr.nClass[var1].b[var2].skills[var4].dx = var0.readShort();
               GameScr.nClass[var1].b[var2].skills[var4].dy = var0.readShort();
               var0.readByte();
               GameScr.nClass[var1].b[var2].skills[var4].k = var0.readShort();
               var0.readShort();
               GameScr.nClass[var1].b[var2].skills[var4].moreInfo = var0.readUTF();
               Skills.add(GameScr.nClass[var1].b[var2].skills[var4]);
            }
         }
      }

   }

   private static void createMap(DataInputStream stream) throws IOException {
      GameScr.vcMap = stream.readByte();
      TileMap.mapNames = new String[stream.readUnsignedByte()];

      for(int var1 = 0; var1 < TileMap.mapNames.length; ++var1) {
         TileMap.mapNames[var1] = stream.readUTF();
      }

      Npc.npcTemplates = new NpcTemplate[stream.readUnsignedByte()];

      int b;
      for(b = 0; b < Npc.npcTemplates.length; ++b) {
         Npc.npcTemplates[b] = new NpcTemplate();
         Npc.npcTemplates[b].npcTemplateId = b;
         Npc.npcTemplates[b].name = stream.readUTF();
         Npc.npcTemplates[b].headId = stream.readShort();
         Npc.npcTemplates[b].bodyId = stream.readShort();
         Npc.npcTemplates[b].legId = stream.readShort();
         Npc.npcTemplates[b].menu = new String[stream.readByte()][];

         for(int i = 0; i < Npc.npcTemplates[b].menu.length; ++i) {
            Npc.npcTemplates[b].menu[i] = new String[stream.readByte()];

            for(int a = 0; a < Npc.npcTemplates[b].menu[i].length; ++a) {
               Npc.npcTemplates[b].menu[i][a] = stream.readUTF();
            }
         }
      }

      Mob.arrMobTemplate = new MobTemplate[stream.readUnsignedByte()];

      for(int mIdx = 0; mIdx < Mob.arrMobTemplate.length; ++mIdx) {
         Mob.arrMobTemplate[mIdx] = new MobTemplate();
         Mob.arrMobTemplate[mIdx].type = stream.readByte();
         Mob.arrMobTemplate[mIdx].name = stream.readUTF();
         Mob.arrMobTemplate[mIdx].hp = stream.readInt();
         Mob.arrMobTemplate[mIdx].rangeMove = stream.readByte();
         Mob.arrMobTemplate[mIdx].speed = stream.readByte();
         Mob.arrMobTemplate[mIdx].dartType = stream.readByte();
      }

   }

   private static void createData(DataInputStream d, boolean isSaveRMS) throws IOException {
      GameScr.vcData = d.readByte();
      if (isSaveRMS) {
         Rms.saveRMS("NR_dart", NinjaUtil.readByteArray(d));
         Rms.saveRMS("NR_arrow", NinjaUtil.readByteArray(d));
         Rms.saveRMS("NR_effect", NinjaUtil.readByteArray(d));
         Rms.saveRMS("NR_image", NinjaUtil.readByteArray(d));
         Rms.saveRMS("NR_part", NinjaUtil.readByteArray(d));
         Rms.saveRMS("NR_skill", NinjaUtil.readByteArray(d));
         Rms.DeleteStorage("NRdata");
      }

   }

   private static Image createImage(byte[] arr) {
      try {
         return Image.createImage(arr, 0, arr.length);
      } catch (Exception var2) {
         return null;
      }
   }

   private static void readClanMsg(Message var0, int var1) {
      try {
         ClanMessage var2 = new ClanMessage();
         byte var3 = var0.reader().readByte();
         var2.type = var3;
         var2.id = var0.reader().readInt();
         var2.playerId = var0.reader().readInt();
         var2.playerName = var0.reader().readUTF();
         var2.h = var0.reader().readByte();
         var2.e = (long)(var0.reader().readInt() + 1000000000);
         Res.outz("type= " + var2.type + " id= " + var2.id + " playID= " + var2.playerId + " time= " + var2.e);
         boolean var4 = false;
         GameScr.aV = false;
         if (var3 == 0) {
            String var6 = var0.reader().readUTF();
            Res.outz("str chat " + var6);
            GameScr.aV = true;
            if (mFont.tahoma_7.getWidth(var6) > Panel.WIDTH_PANEL - 60) {
               var2.f = mFont.tahoma_7.splitFontArray(var6, Panel.WIDTH_PANEL - 10);
            } else {
               var2.f = new String[1];
               var2.f[0] = var6;
            }

            var2.g = var0.reader().readByte();
         } else if (var3 == 1) {
            var2.recieve = var0.reader().readByte();
            var2.maxCap = var0.reader().readByte();
            if (var4 = var0.reader().readByte() == 1) {
               GameScr.aV = true;
            }

            if (var2.playerId != Char.myCharz().charID) {
               if (var2.recieve < var2.maxCap) {
                  var2.k = new String[]{mResources.cF};
               } else {
                  var2.k = null;
               }
            }

            if (GameCanvas.panel.CP != null) {
               GameCanvas.panel.a(var2.recieve, var2.maxCap);
            }
         } else if (var3 == 2 && Char.myCharz().aj == 0) {
            GameScr.aV = true;
            var2.k = new String[]{mResources.bu, mResources.cG};
         }

         if (GameCanvas.currentScreen != GameScr.c) {
            GameScr.aV = false;
         } else if (GameCanvas.panel.isShow && GameCanvas.panel.type == 0 && GameCanvas.panel.currentTabIndex == 3) {
            GameScr.aV = false;
         }

         ClanMessage.a(var2, var1, var4);
      } catch (Exception var6) {
         var6.printStackTrace();
      }

   }

   public static void loadCurrMap(byte var0) {
      Res.outz("is loading map = " + Char.isLoadingMap);
      GameScr.gI().auto = 0;
      GameScr.bk = false;
      CreateCharScr.a = null;
      GameScr.info1.isUpdate = false;
      GameScr.info2.isUpdate = false;
      GameScr.z = 0;
      GameCanvas.panel.isShow = false;
      SoundMn.gI();
      if (!GameScr.b && !CreateCharScr.b) {
         GameScr.gI().a();
      }

      GameScr.loadCamera(var0 == 1 ? Char.myCharz().cx : -1, var0 == 0 ? -1 : 0);
      TileMap.h();
      TileMap.c(TileMap.tileID);
      Res.outz("LOAD GAMESCR 2");
      Char.myCharz().cvx = 0;
      Char.myCharz().statusMe = 4;
      Char.myCharz().currentMovePoint = null;
      Char.myCharz().mobFocus = null;
      Char.myCharz().charFocus = null;
      Char.myCharz().npcFocus = null;
      Char.myCharz().itemFocus = null;
      Char.myCharz().skillPaint = null;
      Char.myCharz().c(false);
      Char.myCharz().skillPaintRandomPaint = null;
      GameCanvas.clearAllPointerEvent();
      if (Char.myCharz().cy >= TileMap.pxh - 100) {
         Char.myCharz().bq = true;
         Char var10000 = Char.myCharz();
         var10000.cx += Res.g(Res.random(0, 80));
         Service.gI().charMove();
      }

      GameScr.gI().loadGameScr();
      GameCanvas.loadBG(TileMap.bgID);
      Char.isLockKey = false;

      for(int var1 = 0; var1 < Char.myCharz().aB.size(); ++var1) {
         Char.myCharz().aB.elementAt(var1);
      }

      GameCanvas.clearKeyHold();
      GameCanvas.clearKeyPressed();
      GameScr.gI().dHP = Char.myCharz().cHP;
      GameScr.gI().dMP = Char.myCharz().cMP;
      Char.ischangingMap = false;
      GameScr.gI().switchToMe();
      if (Char.myCharz().cy <= 10 && var0 != 0 && var0 != 2) {
         Teleport.addTeleport(new Teleport(Char.myCharz().cx, Char.myCharz().cy, Char.myCharz().head, Char.myCharz().cdir, 1, true, var0 == 1 ? Char.myCharz().cgender : var0));
         Char.myCharz().isTeleport = true;
      }

      if (var0 == 2) {
         Char.myCharz().r();
      }

      if (GameScr.gI().isRongThanXuatHien) {
         if (TileMap.mapID == GameScr.gI().mapRID && TileMap.zoneID == GameScr.gI().zoneRID) {
            GameScr.gI().c(GameScr.gI().xR, GameScr.gI().yR);
         }

         if (mGraphics.zoomLevel > 1) {
            GameScr.gI().doiMauTroi();
         }
      }

      InfoDlg.hide();
      InfoDlg.a(TileMap.mapName, mResources.ck + " " + TileMap.zoneID, 30);
      GameCanvas.endDlg();
      GameCanvas.isLoading = false;
      Hint.clickMob();
      Hint.clickNpc();
   }

   private void loadInfoMap(Message msg) {
      try {
         Res.outz("123 char= " + Char.myCharz() == null ? "null" : "!null");
         Char.myCharz().cx = Char.myCharz().cxSend = msg.reader().readShort();
         Char.myCharz().cy = Char.myCharz().cySend = msg.reader().readShort();
         Char.myCharz().xSd = Char.myCharz().cx;
         Char.myCharz().ySd = Char.myCharz().cy;
         Res.outz("head= " + Char.myCharz().head + " body= " + Char.myCharz().body + " left= " + Char.myCharz().leg + " x= " + Char.myCharz().cx + " y= " + Char.myCharz().cy + " chung toc= " + Char.myCharz().cgender);
         if (Char.myCharz().cx >= 0 && Char.myCharz().cx <= 100) {
            Char.myCharz().cdir = 1;
         } else if (Char.myCharz().cx >= TileMap.tmw - 100 && Char.myCharz().cx <= TileMap.tmw) {
            Char.myCharz().cdir = -1;
         }

         byte var2 = msg.reader().readByte();
         Res.outz("vGo size= " + var2);
         if (!GameScr.info1.isDone) {
            GameScr.info1.cmx = Char.myCharz().cx - GameScr.cmx;
            GameScr.info1.cmy = Char.myCharz().cy - GameScr.cmy;
         }

         int var3;
         for(var3 = 0; var3 < var2; ++var3) {
            new Waypoint(msg.reader().readShort(), msg.reader().readShort(), msg.reader().readShort(), msg.reader().readShort(), msg.reader().readBoolean(), msg.reader().readBoolean(), msg.reader().readUTF());
         }

         var2 = msg.reader().readByte();
         Mob.newMob.removeAllElements();

         short var21;
         for(var21 = 0; var21 < var2; var21 = (byte)(var21 + 1)) {
            Mob var4 = new Mob(var21, msg.reader().readBoolean(), msg.reader().readBoolean(), msg.reader().readBoolean(), msg.reader().readBoolean(), msg.reader().readBoolean(), msg.reader().readUnsignedByte(), msg.reader().readByte(), msg.reader().readInt(), msg.reader().readByte(), msg.reader().readInt(), msg.reader().readShort(), msg.reader().readShort(), msg.reader().readByte(), msg.reader().readByte());
            var4.xSd = var4.x;
            var4.ySd = var4.y;
            var4.isBoss = msg.reader().readBoolean();
            if (Mob.arrMobTemplate[var4.templateId].type != 0) {
               if (var21 % 3 == 0) {
                  var4.dir = -1;
               } else {
                  var4.dir = 1;
               }

               var4.x += 10 - var21 % 20;
            }

            var4.isMobMe = false;
            BigBoss var5 = null;
            BachTuoc var6 = null;
            BigBoss2 var7 = null;
            NewBoss var8 = null;
            if (var4.templateId == 70) {
               var5 = new BigBoss(var21, (short)var4.x, (short)var4.y, 70, var4.hp, var4.maxHp, var4.sys);
            }

            if (var4.templateId == 71) {
               var6 = new BachTuoc(var21, (short)var4.x, (short)var4.y, 71, var4.hp, var4.maxHp);
            }

            if (var4.templateId == 72) {
               var7 = new BigBoss2(var21, (short)var4.x, (short)var4.y, 72, var4.hp, var4.maxHp);
            }

            if (var4.isBoss) {
               var8 = new NewBoss(var21, (short)var4.x, (short)var4.y, var4.templateId, var4.hp, var4.maxHp);
            }

            if (var8 != null) {
               GameScr.vMob.addElement(var8);
            } else if (var5 != null) {
               GameScr.vMob.addElement(var5);
            } else if (var6 != null) {
               GameScr.vMob.addElement(var6);
            } else if (var7 != null) {
               GameScr.vMob.addElement(var7);
            } else {
               GameScr.vMob.addElement(var4);
            }
         }

         if (Char.myCharz().mobMe != null && GameScr.findMobInMap(Char.myCharz().mobMe.mobId) == null) {
            Char.myCharz().mobMe.getData();
            Char.myCharz().mobMe.x = Char.myCharz().cx;
            Char.myCharz().mobMe.y = Char.myCharz().cy - 40;
            GameScr.vMob.addElement(Char.myCharz().mobMe);
         }

         msg.reader().readByte();
         var2 = msg.reader().readByte();
         Res.outz("NPC size= " + var2);

         short var24;
         short var16;
         short var18;
         for(var3 = 0; var3 < var2; ++var3) {
            var16 = msg.reader().readByte();
            var21 = msg.reader().readShort();
            var24 = msg.reader().readShort();
            var18 = msg.reader().readByte();
            Res.outz("tempalte = " + var18);
            short var34 = msg.reader().readShort();
            Res.outz("1");
            if (var18 != 6) {
               Res.outz("2");
               if (Char.myCharz().taskMaint.taskId < 7 || Char.myCharz().taskMaint.taskId == 7 && Char.myCharz().taskMaint.index <= 1) {
                  if (var18 == 7 || var18 == 8 || var18 == 9) {
                     continue;
                  }

                  Res.outz("3");
               }

               if (Char.myCharz().taskMaint.taskId >= 6 || var18 != 16) {
                  if (var18 == 4) {
                     GameScr.gI().magicTree = new MagicTree(var3, var16, var21, var24, var18, var34);
                     Service.gI().e((byte)2);
                     GameScr.vNpc.addElement(GameScr.gI().magicTree);
                     Res.outz("5");
                  } else {
                     Npc var9 = new Npc(var3, var16, var21, var24 + 3, var18, var34);
                     GameScr.vNpc.addElement(var9);
                     Res.outz("6");
                  }
               }
            }
         }

         var2 = msg.reader().readByte();
         Res.outz("item size = " + var2);

         int var37;
         int var38;
         int var33;
         boolean var19;
         int var25;
         for(var37 = 0; var37 < var2; ++var37) {
            var18 = msg.reader().readShort();
            var16 = msg.reader().readShort();
            var24 = msg.reader().readShort();
            var33 = msg.reader().readShort();
            var38 = msg.reader().readInt();
            var21 = 0;
            if (var38 == -2) {
               var21 = msg.reader().readShort();
            }

            ItemMap var20 = new ItemMap(var38, var18, var16, var24, var33, var21);
            var19 = false;

            for(var25 = 0; var25 < GameScr.vItemMap.size(); ++var25) {
               if (((ItemMap)GameScr.vItemMap.elementAt(var25)).itemMapID == var20.itemMapID) {
                  var19 = true;
                  break;
               }
            }

            if (!var19) {
               GameScr.vItemMap.addElement(var20);
            }
         }

         TileMap.v.removeAllElements();
         if (mGraphics.zoomLevel == 1) {
            BgItem.a();
         }

         BgItem.l.removeAllElements();
         short var39;
         if (GameCanvas.lowGraphic && (!GameCanvas.lowGraphic || !TileMap.a()) && TileMap.mapID != 45 && TileMap.mapID != 46 && TileMap.mapID != 47 && TileMap.mapID != 48) {
            var39 = msg.reader().readShort();

            for(var3 = 0; var3 < var39; ++var3) {
               msg.reader().readShort();
               msg.reader().readShort();
               msg.reader().readShort();
            }

            var18 = msg.reader().readShort();

            for(var33 = 0; var33 < var18; ++var33) {
               msg.reader().readUTF();
               msg.reader().readUTF();
            }
         } else {
            var39 = msg.reader().readShort();

            for(var3 = 0; var3 < var39; ++var3) {
               var16 = msg.reader().readShort();
               var21 = msg.reader().readShort();
               var24 = msg.reader().readShort();
               if (TileMap.a(var16) != null) {
                  BgItem var12 = TileMap.a(var16);
                  BgItem var32;
                  (var32 = new BgItem()).a = var16;
                  var32.c = var12.c;
                  var32.f = var12.f;
                  var32.g = var12.g;
                  var32.d = var21 * TileMap.size;
                  var32.e = var24 * TileMap.size;
                  var32.h = var12.h;
                  if (TileMap.b(var32.a)) {
                     var32.b = var3 % 2 == 0 ? 0 : 2;
                     if (TileMap.mapID == 45) {
                        var32.b = 0;
                     }
                  }

                  if (!BgItem.k.containsKey(String.valueOf(var32.c))) {
                     Image var14;
                     if (mGraphics.zoomLevel == 1) {
                        if ((var14 = mSystem.loadImage("/mapBackGround/" + var32.c + ".png")) == null) {
                           var14 = Image.createRGBImage(new int[]{-2013265920}, 1, 1, true);
                           Session_ME.gI2().isConnected();
                           Service.gI().c(var32.c);
                        }

                        BgItem.k.put(String.valueOf(var32.c), var14);
                     } else {
                        var19 = false;
                        byte[] var17;
                        if ((var17 = Rms.loadRMS(mGraphics.zoomLevel + "bgItem" + var32.c)) != null) {
                           if (BgItem.newSmallVersion != null) {
                              Res.outz("Small  last= " + var17.length % 127 + "new Version= " + BgItem.newSmallVersion[var32.c]);
                              if (var17.length % 127 != BgItem.newSmallVersion[var32.c]) {
                                 var19 = true;
                              }
                           }

                           if (!var19) {
                              if ((var14 = Image.createImage(var17, 0, var17.length)) != null) {
                                 BgItem.k.put(String.valueOf(var32.c), var14);
                              } else {
                                 var19 = true;
                              }
                           }
                        } else {
                           var19 = true;
                        }

                        if (var19) {
                           if ((var14 = mSystem.loadImage("/mapBackGround/" + var32.c + ".png")) == null) {
                              var14 = Image.createRGBImage(new int[]{-2013265920}, 1, 1, true);
                              Service.gI().c(var32.c);
                           }

                           BgItem.k.put(String.valueOf(var32.c), var14);
                        }
                     }

                     BgItem.m.addElement(String.valueOf(var32.c));
                  }

                  if (!BgItem.a(String.valueOf(var32.c))) {
                     BgItem.l.addElement(String.valueOf(var32.c));
                  }

                  TileMap.v.addElement(var32);
               }
            }

            String var30;
            for(var3 = 0; var3 < BgItem.m.size(); ++var3) {
               if (!BgItem.a(var30 = (String)BgItem.m.elementAt(var3))) {
                  BgItem.k.remove(var30);
                  if (BgItem.k.containsKey(var30 + "blend" + 1)) {
                     BgItem.k.remove(var30 + "blend" + 1);
                  }

                  if (BgItem.k.containsKey(var30 + "blend" + 3)) {
                     BgItem.k.remove(var30 + "blend" + 3);
                  }

                  BgItem.m.removeElementAt(var3);
                  --var3;
               }
            }

            BackgroudEffect.d = false;
            BackgroudEffect.e = 0;
            EffecMn.a.removeAllElements();
            BackgroudEffect.a.removeAllElements();
            Effect.l.removeAllElements();
            var18 = msg.reader().readShort();

            for(var33 = 0; var33 < var18; ++var33) {
               var30 = msg.reader().readUTF();
               String var27 = msg.reader().readUTF();
               if (var30.equals("eff")) {
                  if (Panel.graphics <= 0) {
                     String[] var23;
                     var25 = Integer.parseInt((var23 = Res.a(var27, ".", 0))[0]);
                     int var31 = Integer.parseInt(var23[1]);
                     int var35 = Integer.parseInt(var23[2]);
                     var38 = Integer.parseInt(var23[3]);
                     int var10;
                     if (var23.length <= 4) {
                        var37 = -1;
                        var10 = 1;
                     } else {
                        var37 = Integer.parseInt(var23[4]);
                        var10 = Integer.parseInt(var23[5]);
                     }

                     Effect var36 = new Effect(var25, var35, var38, var31, var37, var10);
                     if (var23.length > 6) {
                        var36.b = Integer.parseInt(var23[6]);
                        if (var23.length > 7) {
                           var36.c = Integer.parseInt(var23[7]);
                           var36.d = Integer.parseInt(var23[8]);
                        }
                     }

                     EffecMn.addEff(var36);
                  }
               } else if (var30.equals("beff") && Panel.graphics <= 1) {
                  BackgroudEffect.a(Integer.parseInt(var27));
               }
            }
         }

         TileMap.bgType = msg.reader().readByte();
         loadCurrMap(msg.reader().readByte());
         Char.isLoadingMap = false;
      } catch (Exception var22) {
         GameUtils.fixBlackScreen();
         var22.printStackTrace();
      }

   }

   private void e(Message var1) {
      try {
         int var22;
         byte[] var24;
         switch (var1.reader().readByte()) {
            case 4:
               GameCanvas.loginScr.savePass();
               GameScr.isAutoPlay = false;
               GameScr.canAutoPlay = false;
               LoginScr.d = true;
               LoginScr.isUpdateData = true;
               LoginScr.f = true;
               LoginScr.g = true;
               LoginScr.h = true;
               GameScr.vsData = var1.reader().readByte();
               GameScr.vsMap = var1.reader().readByte();
               GameScr.vsSkill = var1.reader().readByte();
               GameScr.vsItem = var1.reader().readByte();
               var1.reader().readByte();
               LoginScr var10000 = GameCanvas.loginScr;
               if (LoginScr.isLogin2) {
                  Rms.saveRMSString("acc", "");
                  Rms.saveRMSString("pass", "");
               } else {
                  Rms.saveRMSString("userAo" + ServerListScreen.ipSelect, "");
               }

               Res.outz("****** DATA VERSION: Server " + GameScr.vsData + " Client " + GameScr.vcData);
               Res.outz("****** MAP VERSION: Server " + GameScr.vsMap + " Client " + GameScr.vcMap);
               Res.outz("****** SKILL VERSION: Server " + GameScr.vsSkill + " Client " + GameScr.vcSkill);
               Res.outz("****** ITEM VERSION: Server " + GameScr.vsItem + " Client " + GameScr.vcItem);
               if (GameScr.vsData != GameScr.vcData) {
                  Res.outz("send update data");
                  GameScr.b = false;
                  Service.gI().l();
               } else {
                  try {
                     LoginScr.isUpdateData = false;
                  } catch (Exception var23) {
                     var23.printStackTrace();
                     GameScr.vcData = -1;
                     Service.gI().l();
                  }
               }

               if (GameScr.vsMap != GameScr.vcMap) {
                  GameScr.b = false;
                  Service.gI().m();
               } else {
                  try {
                     if (!GameScr.b) {
                        createMap(new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NRmap"))));
                     }

                     LoginScr.f = false;
                  } catch (Exception e) {
                     GameScr.vcMap = -1;
                     Service.gI().m();
                  }
               }

               if (GameScr.vsSkill != GameScr.vcSkill) {
                  GameScr.b = false;
                  Service.gI().n();
               } else {
                  try {
                     if (!GameScr.b) {
                        onMessage(new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NRskill"))));
                     }

                     LoginScr.g = false;
                  } catch (Exception var21) {
                     GameScr.vcSkill = -1;
                     Service.gI().n();
                  }
               }

               if (GameScr.vsItem != GameScr.vcItem) {
                  GameScr.b = false;
                  Service.gI().o();
               } else {
                  try {
                     DataInputStream var26 = new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NRitem0")));
                     this.b(var26, false);
                     var26 = new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NRitem1")));
                     this.b(var26, false);
                     var26 = new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NRitem2")));
                     this.b(var26, false);
                     var26 = new DataInputStream(new ByteArrayInputStream(Rms.loadRMS("NRitem100")));
                     this.b(var26, false);
                     LoginScr.h = false;
                  } catch (Exception var20) {
                     GameScr.vcItem = -1;
                     Service.gI().o();
                  }
               }

               if (GameScr.vsData == GameScr.vcData && GameScr.vsMap == GameScr.vcMap && GameScr.vsSkill == GameScr.vcSkill && GameScr.vsItem == GameScr.vcItem) {
                  if (!GameScr.b) {
                     GameScr.gI();
                     GameScr.readDart();
                     GameScr.gI();
                     GameScr.readEfect();
                     GameScr.gI();
                     GameScr.readArrow();
                     GameScr.gI();
                     GameScr.readSkill();
                  }

                  Service.gI().clientOk();
               }

               byte var27 = var1.reader().readByte();
               Res.outz("CAPTION LENT= " + var27);
               GameScr.Q = new long[var27];

               for(var22 = 0; var22 < GameScr.Q.length; ++var22) {
                  GameScr.Q[var22] = var1.reader().readLong();
               }

               return;
            case 5:
            case 9:
            case 11:
            case 12:
            case 13:
            case 14:
            case 15:
            case 19:
            case 21:
            case 22:
            case 23:
            case 24:
            case 25:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            default:
               return;
            case 6:
               Res.outz("GET UPDATE_MAP " + var1.reader().available() + " bytes");
               var1.reader().mark(100000);
               createMap(var1.reader());
               var1.reader().reset();
               var24 = new byte[var1.reader().available()];
               var1.reader().readFully(var24);
               Rms.saveRMS("NRmap", var24);
               var24 = new byte[]{GameScr.vcMap};
               Rms.saveRMS("NRmapVersion", var24);
               LoginScr.f = false;
               if (GameScr.vsData != GameScr.vcData || GameScr.vsMap != GameScr.vcMap || GameScr.vsSkill != GameScr.vcSkill || GameScr.vsItem != GameScr.vcItem) {
                  return;
               }

               GameScr.gI();
               GameScr.readDart();
               GameScr.gI();
               GameScr.readEfect();
               GameScr.gI();
               GameScr.readArrow();
               GameScr.gI();
               GameScr.readSkill();
               Service.gI().clientOk();
               return;
            case 7:
               Res.outz("GET UPDATE_SKILL " + var1.reader().available() + " bytes");
               var1.reader().mark(100000);
               onMessage(var1.reader());
               var1.reader().reset();
               var24 = new byte[var1.reader().available()];
               var1.reader().readFully(var24);
               Rms.saveRMS("NRskill", var24);
               var24 = new byte[]{GameScr.vcSkill};
               Rms.saveRMS("NRskillVersion", var24);
               LoginScr.g = false;
               if (GameScr.vsData != GameScr.vcData || GameScr.vsMap != GameScr.vcMap || GameScr.vsSkill != GameScr.vcSkill || GameScr.vsItem != GameScr.vcItem) {
                  return;
               }

               GameScr.gI();
               GameScr.readDart();
               GameScr.gI();
               GameScr.readEfect();
               GameScr.gI();
               GameScr.readArrow();
               GameScr.gI();
               GameScr.readSkill();
               Service.gI().clientOk();
               return;
            case 8:
               Res.outz("GET UPDATE_ITEM " + var1.reader().available() + " bytes");
               DataInputStream var25 = var1.reader();
               Controller var23 = this;

               try {
                  var23.b(var25, true);
               } catch (Exception var19) {
                  var19.printStackTrace();
               }

               return;
            case 10:
               try {
                  Char.isLoadingMap = true;
                  Res.outz("REQUEST MAP TEMPLATE");
                  GameCanvas.isLoading = true;
                  TileMap.maps = null;
                  TileMap.types = null;
                  System.gc();
                  TileMap.tmw = var1.reader().readByte();
                  TileMap.tmh = var1.reader().readByte();
                  TileMap.maps = new int[TileMap.tmw * TileMap.tmh];
                  Res.outz("Cmd.REQUEST_MAPTEMPLATE=10  w|H= " + TileMap.tmw + "|" + TileMap.tmh + "\n Dien Tich = " + TileMap.tmw * TileMap.tmh);

                  for(var22 = 0; var22 < TileMap.maps.length; ++var22) {
                     int var3;
                     if ((var3 = var1.reader().readByte()) < 0) {
                        var3 += 256;
                     }

                     TileMap.maps[var22] = (char)var3;
                  }

                  TileMap.types = new int[TileMap.maps.length];
                  var1 = this.messWait;
                  this.loadInfoMap(var1);

                  try {
                     TileMap.isMapDouble = var1.reader().readByte() != 0;
                  } catch (Exception var18) {
                  }
               } catch (Exception e) {
                  e.printStackTrace();
               }

               var1.cleanup();
               this.messWait.cleanup();
               var1 = this.messWait = null;
               GameScr.gI().switchToMe();
               return;
            case 16:
               MoneyCharge.gI().switchToMe();
               return;
            case 17:
               Char.myCharz();
               Char.N();
               return;
            case 18:
               GameCanvas.isLoading = false;
               GameCanvas.endDlg();
               new Integer(var1.reader().readInt());
               return;
            case 20:
               Char.myCharz().cPk = var1.reader().readByte();
               GameScr.info1.addInfo(mResources.bF + " " + Char.myCharz().cPk, 0);
               return;
            case 35:
               GameCanvas.endDlg();
               GameScr.gI().q();
               GameScr.info1.addInfo(var1.reader().readUTF(), 0);
               return;
            case 36:
               GameScr.aB = var1.reader().readByte();
               Res.outz("load Me Active: " + GameScr.aB);
         }
      } catch (Exception var25) {
      } finally {
         if (var1 != null) {
            var1.cleanup();
         }

      }
   }

   private static void f(Message var0) {
      try {
         switch (var0.reader().readByte()) {
            case 2:
               String var1 = var0.reader().readUTF();
               if (Rms.loadRMSInt("AdminLink") != 1) {
                  int var10000 = mSystem.typeClient;
                  boolean var10001 = true;
                  ServerListScreen.h = var1;
                  ServerListScreen.a(var1);

                  try {
                     Panel.ac = var0.reader().readByte() == 1;
                     byte var8 = var0.reader().readByte();
                     Rms.saveRMSInt("AdminLink", var8);
                  } catch (Exception var9) {
                  }

                  return;
               }

               return;
            default:
         }
      } catch (Exception var10) {
         var10.printStackTrace();
      } finally {
         if (var0 != null) {
            var0.cleanup();
         }

      }
   }

   private void messageSubCommand(Message msg) {
      try {
         byte b = msg.reader().readByte();
         Res.outz("sub: " + b);
         int var4;
         int var33;
         byte var37;
         int var41;
         byte var42;
         Char var44;
         int var45;
         int var49;
         short var52;
         switch (b) {
            case 0:
               RadarScr.list = new MyVector("");
               Teleport.vTeleport.removeAllElements();
               GameScr.vCharInMap.removeAllElements();
               GameScr.vItemMap.removeAllElements();
               Char.vItemTime.removeAllElements();
               GameScr.loadImg();
               GameScr.currentCharViewInfo = Char.myCharz();
               Char.myCharz().charID = msg.reader().readInt();
               Char.myCharz().ctaskId = msg.reader().readByte();
               Char.myCharz().cgender = msg.reader().readByte();
               Char.myCharz().head = msg.reader().readShort();
               Res.outz("Char head = " + Char.myCharz().head + "+++++++++++++++++++++++++++++++++");
               Char.myCharz().cName = msg.reader().readUTF();
               Char.myCharz().cPk = msg.reader().readByte();
               Char.myCharz().cTypePk = msg.reader().readByte();
               Char.myCharz().cPower = msg.reader().readLong();
               Char.myCharz().applyCharLevelPercent();
               Char.myCharz().eff5BuffHp = msg.reader().readShort();
               Char.myCharz().eff5BuffMp = msg.reader().readShort();
               Char.myCharz().nClass = GameScr.nClass[msg.reader().readByte()];
               Char.myCharz().vSkill.removeAllElements();
               Char.myCharz().vSkillFight.removeAllElements();
               GameScr.gI().dHP = Char.myCharz().cHP;
               GameScr.gI().dMP = Char.myCharz().cMP;
               var42 = msg.reader().readByte();

               for(var37 = 0; var37 < var42; ++var37) {
                  onMessage(Skills.get(msg.reader().readShort()));
               }

               GameScr.gI();
               GameScr.sortSkill();
               GameScr.gI();
               Char.myCharz().gold = msg.reader().readLong();
               Char.myCharz().luongKhoa = msg.reader().readInt();
               Char.myCharz().luong = msg.reader().readInt();
               Char.myCharz().xuStr = mSystem.numberTostring(Char.myCharz().gold);
               Char.myCharz().luongStr = mSystem.numberTostring((long)Char.myCharz().luong);
               Char.myCharz().luongKhoaStr = mSystem.numberTostring((long)Char.myCharz().luongKhoa);
               Char.myCharz().arrItemBody = new Item[msg.reader().readByte()];

               try {
                  Char.myCharz().setDefaultPart();

                  for(var4 = 0; var4 < Char.myCharz().arrItemBody.length; ++var4) {
                     if ((var52 = msg.reader().readShort()) != -1) {
                        ItemTemplate var46;
                        byte var50 = (var46 = ItemTemplates.get(var52)).type;
                        Char.myCharz().arrItemBody[var4] = new Item();
                        Char.myCharz().arrItemBody[var4].template = var46;
                        Char.myCharz().arrItemBody[var4].quantity = msg.reader().readInt();
                        Char.myCharz();
                        msg.reader().readUTF();
                        Char.myCharz();
                        msg.reader().readUTF();
                        var41 = msg.reader().readUnsignedByte();
                        Res.outz("option size= " + var41);
                        if (var41 != 0) {
                           Char.myCharz().arrItemBody[var4].itemOption = new ItemOption[var41];

                           for(var33 = 0; var33 < Char.myCharz().arrItemBody[var4].itemOption.length; ++var33) {
                              int var47 = msg.reader().readUnsignedByte();
                              var41 = msg.reader().readUnsignedShort();
                              if (var47 != -1) {
                                 Char.myCharz().arrItemBody[var4].itemOption[var33] = new ItemOption(var47, var41);
                              }
                           }
                        }

                        if (var50 == 0) {
                           Res.outz("toi day =======================================" + Char.myCharz().body);
                           Char.myCharz().body = Char.myCharz().arrItemBody[var4].template.part;
                        } else if (var50 == 1) {
                           Char.myCharz().leg = Char.myCharz().arrItemBody[var4].template.part;
                           Res.outz("toi day =======================================" + Char.myCharz().leg);
                        }
                     }
                  }
               } catch (Exception var47) {
                  var47.printStackTrace();
               }

               Char.myCharz().arrItemBag = new Item[msg.reader().readByte()];
               GameScr.hpPotion = 0;

               for(var4 = 0; var4 < Char.myCharz().arrItemBag.length; ++var4) {
                  if ((var52 = msg.reader().readShort()) != -1) {
                     Char.myCharz().arrItemBag[var4] = new Item();
                     Char.myCharz().arrItemBag[var4].template = ItemTemplates.get(var52);
                     Char.myCharz().arrItemBag[var4].quantity = msg.reader().readInt();
                     Char.myCharz();
                     msg.reader().readUTF();
                     Char.myCharz();
                     msg.reader().readUTF();
                     Char.myCharz().arrItemBag[var4].indexUI = var4;
                     byte var48;
                     if ((var48 = msg.reader().readByte()) != 0) {
                        Char.myCharz().arrItemBag[var4].itemOption = new ItemOption[var48];

                        for(var49 = 0; var49 < Char.myCharz().arrItemBag[var4].itemOption.length; ++var49) {
                           var41 = msg.reader().readUnsignedByte();
                           var33 = msg.reader().readUnsignedShort();
                           if (var41 != -1) {
                              Char.myCharz().arrItemBag[var4].itemOption[var49] = new ItemOption(var41, var33);
                              Char.myCharz().arrItemBag[var4].a();
                           }
                        }
                     }

                     if (Char.myCharz().arrItemBag[var4].template.type == 6) {
                        GameScr.hpPotion += Char.myCharz().arrItemBag[var4].quantity;
                     }
                  }
               }

               Char.myCharz().arrItemBox = new Item[msg.reader().readByte()];
               GameCanvas.panel.hasUse = 0;

               for(var4 = 0; var4 < Char.myCharz().arrItemBox.length; ++var4) {
                  if ((var52 = msg.reader().readShort()) != -1) {
                     Char.myCharz().arrItemBox[var4] = new Item();
                     Char.myCharz().arrItemBox[var4].template = ItemTemplates.get(var52);
                     Char.myCharz().arrItemBox[var4].quantity = msg.reader().readInt();
                     Char.myCharz();
                     msg.reader().readUTF();
                     Char.myCharz();
                     msg.reader().readUTF();
                     Char.myCharz().arrItemBox[var4].itemOption = new ItemOption[msg.reader().readByte()];

                     for(var45 = 0; var45 < Char.myCharz().arrItemBox[var4].itemOption.length; ++var45) {
                        var49 = msg.reader().readUnsignedByte();
                        var41 = msg.reader().readUnsignedShort();
                        if (var49 != -1) {
                           Char.myCharz().arrItemBox[var4].itemOption[var45] = new ItemOption(var49, var41);
                           Char.myCharz().arrItemBox[var4].a();
                        }
                     }

                     ++GameCanvas.panel.hasUse;
                  }
               }

               Char.myCharz().statusMe = 4;
               Rms.loadRMSInt(Char.myCharz().cName + "vci");
               Char.idHead = new short[var52 = msg.reader().readShort()];
               Char.idAvatar = new short[var52];

               for(var45 = 0; var45 < var52; ++var45) {
                  Char.idHead[var45] = msg.reader().readShort();
                  Char.idAvatar[var45] = msg.reader().readShort();
               }

               GameScr.info1.charId[Char.myCharz().cgender][0] = msg.reader().readShort();
               GameScr.info1.charId[Char.myCharz().cgender][1] = msg.reader().readShort();
               GameScr.info1.charId[Char.myCharz().cgender][2] = msg.reader().readShort();
               Char.myCharz().isNhapThe = msg.reader().readByte() == 1;
               GameScr.deltaTime = mSystem.currentTimeMillis() - (long)msg.reader().readInt() * 1000L;
               GameScr.isNewMember = msg.reader().readByte();
               Res.outz("delta time= " + GameScr.deltaTime);
               Service var53 = Service.gI();
               var42 = (byte)Char.myCharz().cgender;
               Service var43 = var53;
               Message var51 = null;

               try {
                  (var51 = new Message((byte)-41)).writer().writeByte(var42);
                  var43.session.sendMessage(var51);
               } catch (Exception e) {
                  e.printStackTrace();
               } finally {
                  var51.cleanup();
               }

               var43 = Service.gI();

               try {
                  Char.myCharz().idAuraEff = msg.reader().readShort();
                  Char.myCharz().idEff_Set_Item = (short)msg.reader().readByte();
                  Char.myCharz().idHat = msg.reader().readShort();
               } catch (Exception e) {
               }
               break;
            case 1:
               Char.myCharz().nClass = GameScr.nClass[msg.reader().readByte()];
               Char.myCharz().cTiemNang = msg.reader().readLong();
               Char.myCharz().vSkill.removeAllElements();
               Char.myCharz().vSkillFight.removeAllElements();
               Char.myCharz().myskill = null;
               return;
            case 2:
               if (Char.myCharz().statusMe != 14 && Char.myCharz().statusMe != 5) {
                  Char.myCharz().cHP = Char.myCharz().cHPFull;
                  Char.myCharz().cMP = Char.myCharz().cMPFull;
               }

               Char.myCharz().vSkill.removeAllElements();
               Char.myCharz().vSkillFight.removeAllElements();
               var42 = msg.reader().readByte();

               for(var37 = 0; var37 < var42; ++var37) {
                  var52 = msg.reader().readShort();
                  Res.outz("skidd id my  char= " + var52);
                  onMessage(Skills.get(var52));
               }

               GameScr.gI();
               GameScr.sortSkill();
               return;
            case 3:
            case 16:
            case 17:
            case 18:
            case 20:
            case 21:
            case 22:
            case 24:
            case 25:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            case 36:
            case 37:
            case 38:
            case 39:
            case 40:
            case 41:
            case 42:
            case 43:
            case 44:
            case 45:
            case 46:
            case 47:
            case 48:
            case 49:
            case 50:
            case 51:
            case 52:
            case 53:
            case 54:
            case 55:
            case 56:
            case 57:
            case 58:
            case 59:
            case 60:
            default:
               return;
            case 4:
               Char.myCharz().gold = msg.reader().readLong();
               Char.myCharz().luong = msg.reader().readInt();
               Char.myCharz().cHP = msg.readInt();
               Char.myCharz().cMP = msg.readInt();
               Char.myCharz().luongKhoa = msg.reader().readInt();
               Char.myCharz().xuStr = mSystem.numberTostring(Char.myCharz().gold);
               Char.myCharz().luongStr = mSystem.numberTostring((long)Char.myCharz().luong);
               Char.myCharz().luongKhoaStr = mSystem.numberTostring((long)Char.myCharz().luongKhoa);
               return;
            case 5:
               var45 = Char.myCharz().cHP;
               Char.myCharz().cHP = msg.readInt();
               Res.outz("hpgoc  =" + Char.myCharz().cHPGoc + " hp full= " + Char.myCharz().cHPFull);
               if (Char.myCharz().cHP > var45 && Char.myCharz().cTypePk != 4) {
                  GameScr.startFlyText("+" + (Char.myCharz().cHP - var45) + " " + mResources.eU, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch - 20, 0, -1, 9);
                  SoundMn.gI();
                  if (Char.myCharz().petFollow != null && Char.myCharz().petFollow.a == 5003) {
                     MonsterDart.addMonsterDart(Char.myCharz().petFollow.i + (Char.myCharz().petFollow.b == 1 ? 10 : -10), Char.myCharz().petFollow.e + 10, true, -1, -1, Char.myCharz(), 29);
                  }
               }

               if (Char.myCharz().cHP < var45) {
                  GameScr.startFlyText("-" + (var45 - Char.myCharz().cHP) + " " + mResources.eU, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch - 20, 0, -1, 9);
               }

               Res.outz("curr HP= " + Char.myCharz().cHP);
               GameScr.gI().dHP = Char.myCharz().cHP;
               return;
            case 6:
               var49 = Char.myCharz().cMP;
               Char.myCharz().cMP = msg.readInt();
               if (Char.myCharz().cMP > var49) {
                  GameScr.startFlyText("+" + (Char.myCharz().cMP - var49) + " " + mResources.eV, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch - 23, 0, -2, 10);
                  SoundMn.gI();
                  if (Char.myCharz().petFollow != null && Char.myCharz().petFollow.a == 5001) {
                     MonsterDart.addMonsterDart(Char.myCharz().petFollow.i + (Char.myCharz().petFollow.b == 1 ? 10 : -10), Char.myCharz().petFollow.e + 10, true, -1, -1, Char.myCharz(), 29);
                  }
               }

               if (Char.myCharz().cMP < var49) {
                  GameScr.startFlyText("-" + (var49 - Char.myCharz().cMP) + " " + mResources.eV, Char.myCharz().cx, Char.myCharz().cy - Char.myCharz().ch - 23, 0, -2, 10);
               }

               Res.outz("curr MP= " + Char.myCharz().cMP);
               GameScr.gI().dMP = Char.myCharz().cMP;
               return;
            case 7:
               if ((var44 = GameScr.findCharInMap(msg.reader().readInt())) == null) {
                  return;
               }

               var44.ah = msg.reader().readInt();
               if (var44.ah == -2) {
                  var44.cD = true;
               }

               onMessage(var44, msg);

               try {
                  var44.idAuraEff = msg.reader().readShort();
                  var44.idEff_Set_Item = (short)msg.reader().readByte();
                  var44.idHat = msg.reader().readShort();
                  if (var44.bag >= 201) {
                     Effect var36;
                     (var36 = new Effect(var44.bag, var44, 2, -1, 10, (byte)1)).b = 5;
                     var44.a(var36);
                  } else {
                     var44.b((int)0, (int)201);
                  }

                  return;
               } catch (Exception var46) {
                  return;
               }
            case 8:
               Char _char = GameScr.findCharInMap(msg.reader().readInt());
               if (_char != null) {
                  _char.cspeed = msg.reader().readInt();
               }

               return;
            case 9:
               if ((var44 = GameScr.findCharInMap(msg.reader().readInt())) != null) {
                  var44.cHP = msg.readInt();
                  var44.cHPFull = msg.readInt();
                  return;
               }

               return;
            case 10:
               if ((var44 = GameScr.findCharInMap(msg.reader().readInt())) != null) {
                  var44.cHP = msg.readInt();
                  var44.cHPFull = msg.readInt();
                  var44.eff5BuffHp = msg.reader().readShort();
                  var44.eff5BuffMp = msg.reader().readShort();
                  var44.bY = msg.reader().readShort();
                  if (var44.bY == -1) {
                     var44.setDefaultWeapon();
                  }

                  return;
               }

               return;
            case 11:
               if ((var44 = GameScr.findCharInMap(msg.reader().readInt())) == null) {
                  return;
               }

               var44.cHP = msg.readInt();
               var44.cHPFull = msg.readInt();
               var44.eff5BuffHp = msg.reader().readShort();
               var44.eff5BuffMp = msg.reader().readShort();
               var44.body = msg.reader().readShort();
               if (var44.body == -1) {
                  var44.setDefaultBody();
               }

               return;
            case 12:
               if ((var44 = GameScr.findCharInMap(msg.reader().readInt())) == null) {
                  return;
               }

               var44.cHP = msg.readInt();
               var44.cHPFull = msg.readInt();
               var44.eff5BuffHp = msg.reader().readShort();
               var44.eff5BuffMp = msg.reader().readShort();
               var44.leg = msg.reader().readShort();
               if (var44.leg == -1) {
                  var44.setDefaultLeg();
               }

               return;
            case 13:
               if ((var33 = msg.reader().readInt()) == Char.myCharz().charID) {
                  var44 = Char.myCharz();
               } else {
                  var44 = GameScr.findCharInMap(var33);
               }

               if (var44 == null) {
                  return;
               }

               var44.cHP = msg.readInt();
               var44.cHPFull = msg.readInt();
               var44.eff5BuffHp = msg.reader().readShort();
               var44.eff5BuffMp = msg.reader().readShort();
               return;
            case 14:
               if ((var44 = GameScr.findCharInMap(msg.reader().readInt())) != null) {
                  var44.cHP = msg.readInt();
                  if ((var42 = msg.reader().readByte()) == 1) {
                     ServerEffect.addServerEffect(11, (Char)var44, 5);
                     ServerEffect.addServerEffect(104, (Char)var44, 4);
                  }

                  if (var42 == 2) {
                     var44.K();
                  }

                  try {
                     var44.cHPFull = msg.readInt();
                  } catch (Exception e) {
                  }

                  return;
               }

               return;
            case 15:
               if ((var44 = GameScr.findCharInMap(msg.reader().readInt())) == null) {
                  return;
               }

               var44.cHP = msg.readInt();
               var44.cHPFull = msg.readInt();
               var44.cx = msg.reader().readShort();
               var44.cy = msg.reader().readShort();
               var44.statusMe = 1;
               var44.cp3 = 0;
               ServerEffect.addServerEffect(109, (Char)var44, 2);
               return;
            case 19:
               Char.myCharz().h();
               return;
            case 23:
               short var35;
               Skill var39;
               onMessage(var39 = Skills.get(var35 = msg.reader().readShort()));
               if (var35 != 0 && var35 != 14 && var35 != 28) {
                  GameScr.info1.addInfo(mResources.bJ + " " + var39.template.name, 0);
               }

               return;
            case 35:
               var41 = msg.reader().readInt();
               Res.outz("CID = " + var41);
               if (TileMap.mapID == 130) {
                  GameScr.gI().w();
               }

               if (var41 == Char.myCharz().charID) {
                  Char.myCharz().cTypePk = msg.reader().readByte();
                  if (GameScr.gI().x() && Char.myCharz().cTypePk != 0) {
                     GameScr.gI().w();
                  }

                  Res.outz("type pk= " + Char.myCharz().cTypePk);
                  Char.myCharz().npcFocus = null;
                  GameScr.gI();
                  if (!GameScr.isMeCanAttackMob(Char.myCharz().mobFocus)) {
                     Char.myCharz().mobFocus = null;
                  }

                  Char.myCharz().itemFocus = null;
               } else if ((var44 = GameScr.findCharInMap(var41)) != null) {
                  Res.outz("type pk= " + var44.cTypePk);
                  var44.cTypePk = msg.reader().readByte();
                  if (var44.I()) {
                     Char.myCharz().charFocus = var44;
                  }
               }

               var33 = 0;

               while(true) {
                  if (var33 < GameScr.vCharInMap.size()) {
                     Char var38;
                     if ((var38 = GameScr.findCharInMap(var33)) == null || var38.cTypePk == 0 || var38.cTypePk != Char.myCharz().cTypePk) {
                        ++var33;
                        continue;
                     }

                     if (!Char.myCharz().mobFocus.isMobMe) {
                        Char.myCharz().mobFocus = null;
                     }

                     Char.myCharz().npcFocus = null;
                     Char.myCharz().itemFocus = null;
                  }

                  Res.outz("update type pk= ");
                  return;
               }
            case 61:
               String var32 = msg.reader().readUTF();
               byte[] var34 = new byte[msg.reader().readInt()];
               msg.reader().read(var34);
               if (var34.length == 0) {
                  var34 = null;
               }

               if (var32.equals("KSkill")) {
                  GameScr.gI().b(var34);
                  return;
               }

               if (var32.equals("OSkill")) {
                  GameScr.gI().a(var34);
                  return;
               }

               if (!var32.equals("CSkill")) {
                  return;
               }

               GameScr.gI().c(var34);
               return;
            case 62:
               Res.outz("ME UPDATE SKILL");
               readUpdateSkill(msg);
               return;
            case 63:
               if ((b = msg.reader().readByte()) <= 0) {
                  return;
               }

               GameCanvas.panel.vPlayerMenu_id.removeAllElements();
               InfoDlg.a();
               MyVector var3 = GameCanvas.panel.R;

               for(var4 = 0; var4 < b; ++var4) {
                  String var5 = msg.reader().readUTF();
                  String var6 = msg.reader().readUTF();
                  short var7 = msg.reader().readShort();
                  GameCanvas.panel.vPlayerMenu_id.addElement(String.valueOf(var7));
                  Char.myCharz().charFocus.M = var7;
                  Command var40;
                  (var40 = new Command(var5, 11115, Char.myCharz().charFocus)).o = var6;
                  var3.addElement(var40);
               }

               InfoDlg.hide();
               GameCanvas.panel.g();
               return;
         }
      } catch (Exception var48) {
         var48.printStackTrace();
         return;
      } finally {
         if (msg != null) {
            msg.cleanup();
         }

      }

   }

   private static void onMessage(Skill skill) {
      if (Char.myCharz().myskill == null) {
         Char.myCharz().myskill = skill;
      } else if (skill.template.equals(Char.myCharz().myskill.template)) {
         Char.myCharz().myskill = skill;
      }

      Char.myCharz().vSkill.addElement(skill);
      if ((skill.template.type == 1 || skill.template.type == 4 || skill.template.type == 2 || skill.template.type == 3) && (skill.template.maxPoint == 0 || skill.template.maxPoint > 0 && skill.point > 0)) {
         if (skill.template.id == Char.myCharz().skillTemplateId) {
            Service.gI().selectSkill(Char.myCharz().skillTemplateId);
         }

         Char.myCharz().vSkillFight.addElement(skill);
      }

   }

   private static boolean onMessage(Char var0, Message var1) {
      try {
         var0.S = var1.reader().readByte();
         var0.bc = var1.reader().readBoolean();
         var0.cTypePk = var1.reader().readByte();
         Res.outz("ADD TYPE PK= " + var0.cTypePk + " to player " + var0.charID);
         var0.nClass = GameScr.nClass[var1.reader().readByte()];
         var0.cgender = var1.reader().readByte();
         var0.head = var1.reader().readShort();
         var0.cName = var1.reader().readUTF();
         var0.cHP = var1.readInt();
         var0.cR = var0.cHP;
         if (var0.cHP == 0) {
            var0.statusMe = 14;
         }

         var0.cHPFull = var1.readInt();
         if (var0.cy >= TileMap.pxh - 100) {
            var0.bq = true;
         }

         var0.body = var1.reader().readShort();
         var0.leg = var1.reader().readShort();
         var0.bag = var1.reader().readUnsignedByte();
         Res.outz(" body= " + var0.body + " leg= " + var0.leg + " bag=" + var0.bag + "BAG ==" + var0.bag + "*********************************");
         var0.isShadown = true;
         var1.reader().readByte();
         if (var0.bY == -1) {
            var0.setDefaultWeapon();
         }

         if (var0.body == -1) {
            var0.setDefaultBody();
         }

         if (var0.leg == -1) {
            var0.setDefaultLeg();
         }

         Res.outz("1");
         var0.cx = var1.reader().readShort();
         var0.cy = var1.reader().readShort();
         var0.xSd = var0.cx;
         var0.ySd = var0.cy;
         var0.eff5BuffHp = var1.reader().readShort();
         var0.eff5BuffMp = var1.reader().readShort();
         byte var2 = var1.reader().readByte();

         for(int var3 = 0; var3 < var2; ++var3) {
            EffectChar var4 = new EffectChar(var1.reader().readByte(), var1.reader().readInt(), var1.reader().readInt(), var1.reader().readShort());
            var0.aB.addElement(var4);
         }

         Res.outz("Controller readCharInfo body: body|leg|bag " + var0.body + var0.leg + var0.bag);
         return true;
      } catch (Exception var5) {
         var5.printStackTrace();
         return false;
      }
   }

   private void h(Message var1) {
      try {
         String var2 = var1.reader().readUTF();
         byte var3 = var1.reader().readByte();
         byte[] var6;
         Image var4 = createImage(var6 = NinjaUtil.a(var1));
         ImgByName.a(var2, var4, var3);
         if (var6 != null) {
            ImgByName.a(var2, var3, var6);
            return;
         }
      } catch (Exception var6) {
         var6.printStackTrace();
      }

   }

   private void b(DataInputStream var1, boolean var2) {
      try {
         var1.mark(100000);
         GameScr.vcItem = var1.readByte();
         byte var3;
         byte[] var8;
         if ((var3 = var1.readByte()) == 0) {
            GameScr.gI().iOptionTemplates = new ItemOptionTemplate[var1.readUnsignedByte()];

            for(int var7 = 0; var7 < GameScr.gI().iOptionTemplates.length; ++var7) {
               GameScr.gI().iOptionTemplates[var7] = new ItemOptionTemplate();
               GameScr.gI().iOptionTemplates[var7].id = var7;
               GameScr.gI().iOptionTemplates[var7].name = var1.readUTF();
               GameScr.gI();
               var1.readByte();
            }

            if (var2) {
               var1.reset();
               var8 = new byte[var1.available()];
               var1.readFully(var8);
               Rms.saveRMS("NRitem0", var8);
               return;
            }
         } else {
            short var9;
            if (var3 == 1) {
               ItemTemplates.itemTemplate.clear();
               var9 = var1.readShort();

               for(int var4 = 0; var4 < var9; ++var4) {
                  ItemTemplates.add(new ItemTemplate((short)var4, var1.readByte(), var1.readByte(), var1.readUTF(), var1.readUTF(), var1.readByte(), var1.readInt(), var1.readShort(), var1.readShort(), var1.readBoolean()));
               }

               if (var2) {
                  var1.reset();
                  byte[] var10 = new byte[var1.available()];
                  var1.readFully(var10);
                  Rms.saveRMS("NRitem1", var10);
                  return;
               }
            } else if (var3 == 2) {
               var9 = var1.readShort();
               short var11 = var1.readShort();

               for(int var5 = var9; var5 < var11; ++var5) {
                  ItemTemplates.add(new ItemTemplate((short)var5, var1.readByte(), var1.readByte(), var1.readUTF(), var1.readUTF(), var1.readByte(), var1.readInt(), var1.readShort(), var1.readShort(), var1.readBoolean()));
               }

               if (var2) {
                  var1.reset();
                  byte[] var12 = new byte[var1.available()];
                  var1.readFully(var12);
                  Rms.saveRMS("NRitem2", var12);
                  var8 = new byte[]{GameScr.vcItem};
                  Rms.saveRMS("NRitemVersion", var8);
                  LoginScr.h = false;
                  if (GameScr.vsData == GameScr.vcData && GameScr.vsMap == GameScr.vcMap && GameScr.vsSkill == GameScr.vcSkill && GameScr.vsItem == GameScr.vcItem) {
                     GameScr.gI();
                     GameScr.readDart();
                     GameScr.gI();
                     GameScr.readEfect();
                     GameScr.gI();
                     GameScr.readArrow();
                     GameScr.gI();
                     GameScr.readSkill();
                     Service.gI().clientOk();
                     return;
                  }
               }
            } else if (var3 == 100) {
               Char.cS = c(var1);
               if (var2) {
                  var1.reset();
                  var8 = new byte[var1.available()];
                  var1.readFully(var8);
                  Rms.saveRMS("NRitem100", var8);
                  return;
               }
            }
         }
      } catch (Exception var8) {
         var8.printStackTrace();
      }

   }

   private static void b(Message var0, int var1) {
      try {
         byte var2;
         int[][] var3 = new int[var2 = var0.reader().readByte()][];

         for(int var4 = 0; var4 < var2; ++var4) {
            byte var5 = var0.reader().readByte();
            var3[var4] = new int[var5];

            for(int var6 = 0; var6 < var5; ++var6) {
               var3[var4][var6] = var0.reader().readByte();
            }
         }

         frameNewBoss.put(String.valueOf(var1), var3);
      } catch (Exception var7) {
         var7.printStackTrace();
      }

   }

   private static int[][] c(DataInputStream var0) {
      int[][] var1 = new int[][]{{542, 543}};

      try {
         var1 = new int[var0.readShort()][];

         for(int var2 = 0; var2 < var1.length; ++var2) {
            byte var3 = var0.readByte();
            var1[var2] = new int[var3];

            for(int var4 = 0; var4 < var3; ++var4) {
               var1[var2][var4] = var0.readShort();
            }
         }
      } catch (Exception var5) {
         var5.printStackTrace();
      }

      return var1;
   }

   private void i(Message var1) {
      try {
         byte var2;
         if ((var2 = var1.reader().readByte()) == 0) {
            var2 = var2;
            var1 = var1;

            try {
               byte var3;
               short var13;
               int var4;
               if ((var3 = var1.reader().readByte()) == 0) {
                  var13 = var1.reader().readShort();
                  String var16 = var1.reader().readUTF();
                  String var5 = var1.reader().readUTF();
                  var4 = var1.reader().readInt();
                  short var7 = var1.reader().readShort();
                  byte var11 = var1.reader().readByte();
                  (GameScr.bY = new InfoPhuBan(var2, var13, var16, var5, var4, var7)).g = var11;
                  GameScr.bY.a(var2, 0, 0);
                  return;
               }

               InfoPhuBan var10;
               if (var3 == 1) {
                  int var12 = var1.reader().readInt();
                  var4 = var1.reader().readInt();
                  if (GameScr.bY != null) {
                     (var10 = GameScr.bY).a = var2;
                     var10.c = var12;
                     var10.d = var4;
                     return;
                  }
               } else {
                  byte var14;
                  if (var3 == 2) {
                     var3 = var1.reader().readByte();
                     var14 = 0;
                     if (var3 == 1) {
                        var14 = 1;
                     } else if (var3 == 2) {
                        var14 = 2;
                     }

                     GameScr.bY = null;
                     GameScr.a(var14, -1, 0, GameCanvas.hw, GameCanvas.hh, 0, 0, (short)-1, (Point[])null);
                     return;
                  }

                  if (var3 == 5) {
                     var13 = var1.reader().readShort();
                     if (GameScr.bY != null) {
                        (var10 = GameScr.bY).a = var2;
                        var10.m = var13;
                        var10.n = GameCanvas.timeNow;
                        return;
                     }
                  } else if (var3 == 4) {
                     var3 = var1.reader().readByte();
                     var14 = var1.reader().readByte();
                     if (GameScr.bY != null) {
                        GameScr.bY.a(var2, var3, var14);
                        return;
                     }
                  }
               }
            } catch (Exception var10) {
            }

            return;
         }
      } catch (Exception var11) {
      }

   }

   private static void j(Message var0) {
      try {
         byte var1;
         short var6;
         if ((var1 = var0.reader().readByte()) == 0) {
            var6 = var0.reader().readShort();
            Char.myCharz().idHat = var6;
            SoundMn.gI();
            SoundMn.g();
            return;
         }

         if (var1 == 2) {
            int var7 = var0.reader().readInt();
            byte var2 = var0.reader().readByte();
            short var4 = var0.reader().readShort();
            String var8 = var4 + "," + var2;
            ImgByName.getImagePath("banner_" + var4, ImgByName.a);
            GameCanvas.T.put(String.valueOf(var7), var8);
            return;
         }

         if (var1 == 3) {
            SmallImage.createImage(var6 = var0.reader().readShort());
            BackgroudEffect.c = var6;
            return;
         }

         if (var1 == 4) {
            String var5 = var0.reader().readUTF();
            GameCanvas.U.addElement(var5);
            return;
         }
      } catch (Exception var7) {
      }

   }

   private static void readUpdateSkill(Message msg) {
      try {
         short var1 = msg.reader().readShort();
         byte var2 = -1;

         try {
            var2 = msg.reader().readByte();
         } catch (Exception var7) {
         }

         Skill var3;
         int var10;
         short var7;
         if (var2 == 0) {
            var7 = msg.reader().readShort();

            for(var10 = 0; var10 < Char.myCharz().vSkill.size(); ++var10) {
               if ((var3 = (Skill)Char.myCharz().vSkill.elementAt(var10)).skillId == var1) {
                  var3.m = var7;
                  return;
               }
            }

            return;
         }

         if (var2 == 1) {
            var7 = msg.reader().readByte();

            for(var10 = 0; var10 < Char.myCharz().vSkill.size(); ++var10) {
               if ((var3 = (Skill)Char.myCharz().vSkill.elementAt(var10)).skillId == var1) {
                  for(int var9 = 0; var9 < 20; ++var9) {
                     ImgByName.getImagePath("Skills_" + var3.template.id + "_" + var7 + "_" + var9, ImgByName.a);
                  }

                  return;
               }
            }

            return;
         }

         if (var2 == -1) {
            Skill var6 = Skills.get(var1);

            for(var10 = 0; var10 < Char.myCharz().vSkill.size(); ++var10) {
               if (((Skill)Char.myCharz().vSkill.elementAt(var10)).template.id == var6.template.id) {
                  Char.myCharz().vSkill.setElementAt(var6, var10);
                  break;
               }
            }

            for(var10 = 0; var10 < Char.myCharz().vSkillFight.size(); ++var10) {
               if (((Skill)Char.myCharz().vSkillFight.elementAt(var10)).template.id == var6.template.id) {
                  Char.myCharz().vSkillFight.setElementAt(var6, var10);
                  break;
               }
            }

            for(var10 = 0; var10 < GameScr.onScreenSkill.length; ++var10) {
               if (GameScr.onScreenSkill[var10] != null && GameScr.onScreenSkill[var10].template.id == var6.template.id) {
                  GameScr.onScreenSkill[var10] = var6;
                  break;
               }
            }

            for(var10 = 0; var10 < GameScr.keySkill.length; ++var10) {
               if (GameScr.keySkill[var10] != null && GameScr.keySkill[var10].template.id == var6.template.id) {
                  GameScr.keySkill[var10] = var6;
                  break;
               }
            }

            if (Char.myCharz().myskill.template.id == var6.template.id) {
               Char.myCharz().myskill = var6;
            }

            GameScr.info1.addInfo(mResources.eC + var6.template.name + mResources.eD + var6.point, 0);
            return;
         }
      } catch (Exception var8) {
      }

   }
}
