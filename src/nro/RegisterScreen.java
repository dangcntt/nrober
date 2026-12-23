package nro;

import main.GameCanvas;
import main.GameMidlet;

public final class RegisterScreen extends mScreen implements IActionListener {
   private TField tfUser;
   private TField tfNgay;
   private TField tfThang;
   private TField tfNam;
   private TField tfDiachi;
   private TField tfCMND;
   private TField tfNgayCap;
   private TField tfNoiCap;
   private TField tfSodt;
   private static boolean isContinueToLogin = false;
   private int k;
   private int l;
   private int m;
   private boolean n = false;
   private boolean o = false;
   private Command cmdLogin;
   private Command cmdFogetPass;
   private Command cmdRes;
   private Command cmdMenu;
   private Command cmdBackFromRegister;
   private int u;
   private Command cmdOK;
   private int w;
   private int x = 130;
   private int y;
   private int z = -1;
   private boolean A = false;
   private int B = 2;
   private int C = 0;
   private int D = -40;
   private int E = 1;

   public void switchToMe() {
      System.out.println("Res switch");
      SoundMn.gI();
      this.tfUser.isFocus = true;
      this.tfNgay.isFocus = false;
      if (GameCanvas.isTouch) {
         this.tfUser.isFocus = false;
      }

      super.switchToMe();
   }

   public RegisterScreen(byte var1) {
      if ((TileMap.bgID = (byte)((int)(System.currentTimeMillis() % 9L))) == 5 || TileMap.bgID == 6) {
         TileMap.bgID = 4;
      }

      GameScr.loadCamera(-1, -1);
      GameScr.cmx = 100;
      GameScr.cmy = 200;
      if (GameCanvas.h > 200) {
         this.m = GameCanvas.hh - 80;
      } else {
         this.m = GameCanvas.hh - 65;
      }

      this.l = -50;
      this.u = GameCanvas.hh - mScreen.ITEM_HEIGHT - 5;
      if (GameCanvas.h <= 160) {
         this.u = 20;
      }

      this.tfSodt = new TField();
      this.tfSodt.setIputType(1);
      this.tfSodt.width = 220;
      this.tfSodt.height = mScreen.ITEM_HEIGHT + 2;
      this.tfSodt.name = "Số điện thoại/ địa chỉ email";
      this.tfSodt.setText("01234567890");
      this.tfUser = new TField();
      this.tfUser.width = 220;
      this.tfUser.height = mScreen.ITEM_HEIGHT + 2;
      this.tfUser.isFocus = true;
      this.tfUser.name = "Họ và tên";
      this.tfUser.setText("Nguyễn Văn A");
      this.tfUser.setIputType(0);
      this.tfNgay = new TField();
      this.tfNgay.setIputType(1);
      this.tfNgay.width = 70;
      this.tfNgay.height = mScreen.ITEM_HEIGHT + 2;
      this.tfNgay.name = "Ngày sinh";
      this.tfNgay.setText("01");
      this.tfThang = new TField();
      this.tfThang.setIputType(1);
      this.tfThang.width = 70;
      this.tfThang.height = mScreen.ITEM_HEIGHT + 2;
      this.tfThang.name = "Tháng sinh";
      this.tfThang.setText("01");
      this.tfNam = new TField();
      this.tfNam.setIputType(1);
      this.tfNam.width = 70;
      this.tfNam.height = mScreen.ITEM_HEIGHT + 2;
      this.tfNam.name = "Năm sinh";
      this.tfNam.setText("1980");
      this.tfDiachi = new TField();
      this.tfDiachi.setIputType(0);
      this.tfDiachi.width = 220;
      this.tfDiachi.height = mScreen.ITEM_HEIGHT + 2;
      this.tfDiachi.name = "Địa chỉ đăng ký thường trú";
      this.tfDiachi.setText("123 đường số 1, Quận 1, TP.HCM");
      this.tfCMND = new TField();
      this.tfCMND.setIputType(1);
      this.tfCMND.width = 220;
      this.tfCMND.height = mScreen.ITEM_HEIGHT + 2;
      this.tfCMND.name = "Số Chứng minh nhân dân hoặc số hộ chiếu";
      this.tfCMND.setText("123456789");
      this.tfNgayCap = new TField();
      this.tfNgayCap.setIputType(1);
      this.tfNgayCap.width = 220;
      this.tfNgayCap.height = mScreen.ITEM_HEIGHT + 2;
      this.tfNgayCap.name = "Ngày cấp";
      this.tfNgayCap.setText("01/01/1990");
      this.tfNoiCap = new TField();
      this.tfNoiCap.setIputType(0);
      this.tfNoiCap.width = 220;
      this.tfNoiCap.height = mScreen.ITEM_HEIGHT + 2;
      this.tfNoiCap.name = "Nơi cấp";
      this.tfNoiCap.setText("TP.HCM");
      this.u += 35;
      this.n = true;
      this.k = 0;
      this.cmdLogin = new Command(GameCanvas.w > 200 ? mResources.aw : mResources.ax, GameCanvas.instance, 888393, (Object)null);
      new Command(mResources.bs, this, 2001, (Object)null);
      this.cmdRes = new Command(mResources.ay, this, 2002, (Object)null);
      this.cmdBackFromRegister = new Command(mResources.bu, this, 10021, (Object)null);
      super.left = this.cmdMenu = new Command(mResources.bh, this, 2003, (Object)null);
      if (GameCanvas.isTouch) {
         this.cmdLogin.x = GameCanvas.w / 2 - 100;
         this.cmdMenu.x = GameCanvas.w / 2 - mScreen.cd - 8;
         if (GameCanvas.h >= 200) {
            this.cmdLogin.y = GameCanvas.h / 2 - 40;
            this.cmdMenu.y = this.x + 110;
         }

         this.cmdBackFromRegister.x = GameCanvas.w / 2 + 3;
         this.cmdBackFromRegister.y = this.x + 110;
         this.cmdRes.x = GameCanvas.w / 2 - 84;
         this.cmdRes.y = this.cmdMenu.y;
      }

      this.y = 170;
      short var3 = 184;
      if (184 >= GameCanvas.w) {
         var3 = 152;
      }

      this.w = GameCanvas.w / 2 - var3 / 2;
      this.x = 5;
      this.tfUser.a = this.w + 10;
      this.tfUser.b = this.x + 20;
      this.cmdOK = new Command(mResources.OK, this, 2008, (Object)null);
      this.cmdOK.x = 260;
      this.cmdOK.y = GameCanvas.h - 60;
      this.cmdFogetPass = new Command("Thoát", this, 1003, (Object)null);
      this.cmdFogetPass.x = 260;
      this.cmdFogetPass.y = GameCanvas.h - 30;
      if (GameCanvas.w < 250) {
         this.cmdOK.x = GameCanvas.w / 2 - 80;
         this.cmdFogetPass.x = GameCanvas.w / 2 + 10;
         this.cmdFogetPass.y = this.cmdOK.y = GameCanvas.h - 25;
      }

      super.center = this.cmdOK;
      super.left = this.cmdFogetPass;
   }

   public void update() {
      this.tfUser.update();
      this.tfNgay.update();
      this.tfThang.update();
      this.tfNam.update();
      this.tfDiachi.update();
      this.tfCMND.update();
      this.tfNoiCap.update();
      this.tfSodt.update();
      this.tfNgayCap.update();

      for(int var1 = 0; var1 < Effect2.vEffect2.size(); ++var1) {
         ((Effect2)Effect2.vEffect2.elementAt(var1)).update();
      }

      if (++GameScr.cmx > GameCanvas.w * 3 + 100) {
         GameScr.cmx = 100;
      }

      if (ChatPopup.currChatPopup == null) {
         if (this.m != this.l) {
            this.l += this.m - this.l >> 1;
         }

         if (this.C >= 0) {
            this.D += this.E * this.C;
            this.C += this.E * this.B;
            if (this.C <= 0) {
               this.E = -this.E;
            }

            if (this.D > 0) {
               this.E = -this.E;
               this.C -= 2 * this.B;
            }
         }

         if (this.z >= 0 && GameCanvas.gameTick % 100 == 0) {
            ++this.z;
            if (this.z >= mResources.aX.length) {
               this.z = 0;
            }

            if (GameCanvas.currentDialog == GameCanvas.msgdlg && GameCanvas.msgdlg.a) {
               GameCanvas.msgdlg.a(mResources.aX[this.z]);
            }
         }

         if (GameCanvas.isTouch) {
            if (this.o) {
               super.center = this.cmdRes;
               super.left = this.cmdBackFromRegister;
            } else {
               super.center = this.cmdOK;
               super.left = this.cmdFogetPass;
            }
         } else if (this.o) {
            super.center = this.cmdRes;
            super.left = this.cmdBackFromRegister;
         } else {
            super.center = this.cmdOK;
            super.left = this.cmdFogetPass;
         }
      }

   }

   public void keyPress(int var1) {
      if (this.tfUser.isFocus) {
         this.tfUser.keyPress(var1);
      } else if (this.tfNgay.isFocus) {
         this.tfNgay.keyPress(var1);
      }

      super.keyPress(var1);
   }

   public void paint(mGraphics var1) {
      GameCanvas.paintBackground(var1);
      if (ChatPopup.currChatPopup == null && ChatPopup.serverChatPopUp == null) {
         if (GameCanvas.currentDialog == null) {
            this.w = 5;
            if (GameCanvas.w < 260) {
               this.w = (GameCanvas.w - 240) / 2;
            }

            this.x = (GameCanvas.h - 233) / 2;
            PopUp.paintPopUp(var1, this.w, this.x, 240, 233, -1, true);
            this.tfSodt.a = this.w + 10;
            this.tfSodt.b = this.x + 15;
            this.tfUser.a = this.tfSodt.a;
            this.tfUser.b = this.tfSodt.b + 30;
            this.tfNgay.a = this.w + 10;
            this.tfNgay.b = this.tfUser.b + 30;
            this.tfThang.a = this.tfNgay.a + 75;
            this.tfThang.b = this.tfNgay.b;
            this.tfNam.a = this.tfThang.a + 75;
            this.tfNam.b = this.tfThang.b;
            this.tfDiachi.a = this.tfUser.a;
            this.tfDiachi.b = this.tfNgay.b + 30;
            this.tfCMND.a = this.tfUser.a;
            this.tfCMND.b = this.tfDiachi.b + 30;
            this.tfNgayCap.a = this.tfUser.a;
            this.tfNgayCap.b = this.tfCMND.b + 30;
            this.tfNoiCap.a = this.tfUser.a;
            this.tfNoiCap.b = this.tfNgayCap.b + 30;
            this.tfUser.paint(var1);
            this.tfNgay.paint(var1);
            this.tfThang.paint(var1);
            this.tfNam.paint(var1);
            this.tfDiachi.paint(var1);
            this.tfCMND.paint(var1);
            this.tfNgayCap.paint(var1);
            this.tfNoiCap.paint(var1);
            this.tfSodt.paint(var1);
            if (GameCanvas.w < 176) {
               mFont.tahoma_7b_green2.drawString(var1, mResources.acc + ":", this.tfUser.a - 35, this.tfUser.b + 7, 0);
               mFont.tahoma_7b_green2.drawString(var1, mResources.pwd + ":", this.tfNgay.a - 35, this.tfNgay.b + 7, 0);
               mFont.tahoma_7b_green2.drawString(var1, mResources.server + ": " + null, GameCanvas.w / 2, this.tfNgay.b + 32, 2);
            }
         }

         String var2 = "2.3.7";
         var1.setColor(GameCanvas.O);
         var1.fillRect(GameCanvas.w - 40, 4, 36, 11);
         mFont.tahoma_7_grey.drawString(var1, var2, GameCanvas.w - 22, 4, 2);
         GameCanvas.a(var1);
         if (GameCanvas.currentDialog == null) {
            if (GameCanvas.w > 250) {
               mFont.tahoma_7b_white.drawString(var1, "Dưới 18 tuổi", 260, 10, 0, mFont.tahoma_7b_dark);
               mFont.tahoma_7b_white.drawString(var1, "chỉ có thể chơi", 260, 25, 0, mFont.tahoma_7b_dark);
               mFont.tahoma_7b_white.drawString(var1, "180p 1 ngày", 260, 40, 0, mFont.tahoma_7b_dark);
            } else {
               mFont.tahoma_7b_white.drawString(var1, "Dưới 18 tuổi chỉ có thể chơi", GameCanvas.w / 2, 5, 2, mFont.tahoma_7b_dark);
               mFont.tahoma_7b_white.drawString(var1, "180p 1 ngày", GameCanvas.w / 2, 15, 2, mFont.tahoma_7b_dark);
            }
         }

         super.paint(var1);
      }

   }

   public void updateKey() {
      if (!GameCanvas.isTouch) {
         if (this.tfUser.isFocus) {
            super.right = this.tfUser.j;
         } else {
            super.right = this.tfNgay.j;
         }
      }

      if (GameCanvas.keyPressed[2]) {
         --this.k;
         if (this.k < 0) {
            this.k = 1;
         }
      } else if (GameCanvas.keyPressed[8]) {
         ++this.k;
         if (this.k > 1) {
            this.k = 1;
         }
      }

      if (GameCanvas.keyPressed[2] || GameCanvas.keyPressed[8]) {
         GameCanvas.clearKeyPressed();
         if (this.k == 1) {
            this.tfUser.isFocus = false;
            this.tfNgay.isFocus = true;
         } else if (this.k == 0) {
            this.tfUser.isFocus = true;
            this.tfNgay.isFocus = false;
         } else {
            this.tfUser.isFocus = false;
            this.tfNgay.isFocus = false;
         }
      }

      if (GameCanvas.isTouch) {
         if (this.o) {
            super.center = this.cmdRes;
            super.left = this.cmdBackFromRegister;
         } else {
            super.center = this.cmdOK;
            super.left = this.cmdFogetPass;
         }
      } else if (this.o) {
         super.center = this.cmdRes;
         super.left = this.cmdBackFromRegister;
      } else {
         super.center = this.cmdOK;
         super.left = this.cmdFogetPass;
      }

      if (GameCanvas.isPointerJustRelease) {
         if (GameCanvas.isPointerHoldIn(this.tfUser.a, this.tfUser.b, this.tfUser.width, this.tfUser.height)) {
            this.k = 0;
         } else if (GameCanvas.isPointerHoldIn(this.tfNgay.a, this.tfNgay.b, this.tfNgay.width, this.tfNgay.height)) {
            this.k = 1;
         }
      }

      super.updateKey();
      GameCanvas.clearKeyPressed();
   }

   public void perform(int var1, Object var2) {
      switch (var1) {
         case 1000:
            try {
               GameMidlet.instance.platformRequest((String)var2);
            } catch (Exception var8) {
               var8.printStackTrace();
            }

            GameCanvas.endDlg();
            return;
         case 1001:
            GameCanvas.endDlg();
            this.o = false;
            return;
         case 1002:
            return;
         case 1003:
            GameCanvas.serverScreen.switchToMe();
            Session_ME.gI().close();
            return;
         case 1004:
            ServerListScreen.doUpdateServer();
            GameCanvas.serverScreen.switchToMe();
            return;
         case 1005:
            try {
               GameMidlet.instance.platformRequest("https://trathutuoitho.online");
               return;
            } catch (Exception var7) {
               var7.printStackTrace();
               return;
            }
         case 2000:
            return;
         case 2001:
            if (this.n) {
               this.n = false;
               return;
            }

            this.n = true;
            return;
         case 2002:
            RegisterScreen var7 = this;
            if (this.tfUser.getText().equals("")) {
               GameCanvas.startOKDlg(mResources.U);
            } else {
               this.tfUser.getText().toCharArray();
               if (this.tfNgay.getText().equals("")) {
                  GameCanvas.startOKDlg(mResources.V);
               } else {
                  if (this.tfUser.getText().length() >= 5) {
                     String var9 = null;
                     boolean var3;
                     if (mResources.language == 2) {
                        if (this.tfUser.getText().indexOf("@") == -1 || this.tfUser.getText().indexOf(".") == -1) {
                           var9 = mResources.Y;
                        }

                        var3 = false;
                     } else {
                        try {
                           Long.parseLong(var7.tfUser.getText());
                           if (var7.tfUser.getText().length() < 8 || var7.tfUser.getText().length() > 12 || !var7.tfUser.getText().startsWith("0") && !var7.tfUser.getText().startsWith("84")) {
                              var9 = mResources.X;
                           }

                           var3 = true;
                        } catch (Exception e) {
                           if (this.tfUser.getText().indexOf("@") == -1 || this.tfUser.getText().indexOf(".") == -1) {
                              var9 = mResources.Y;
                           }

                           var3 = false;
                        }
                     }

                     if (var9 != null) {
                        GameCanvas.startOKDlg(var9);
                     } else {
                        GameCanvas.msgdlg.setInfo(mResources.ah + (var3 ? mResources.phone + ": " : mResources.email + ": ") + this.tfUser.getText() + "\n" + mResources.password + ": " + this.tfNgay.getText(), new Command(mResources.bt, this, 4000, (Object)null), (Command)null, new Command(mResources.NO, GameCanvas.instance, 8882, (Object)null));
                     }

                     GameCanvas.currentDialog = GameCanvas.msgdlg;
                     return;
                  }

                  GameCanvas.startOKDlg(mResources.W);
               }
            }
            break;
         case 2003:
            MyVector var8;
            (var8 = new MyVector("vMenu Login")).addElement(new Command(mResources.Z, this, 2004, (Object)null));
            var8.addElement(new Command(mResources.aa, this, 1004, (Object)null));
            var8.addElement(new Command(mResources.ab, this, 1003, (Object)null));
            var8.addElement(new Command(mResources.aH, this, 1005, (Object)null));
            if (Rms.loadRMSInt("lowGraphic") == 1) {
               var8.addElement(new Command(mResources.bU, this, 10041, (Object)null));
            } else {
               var8.addElement(new Command(mResources.bV, this, 10042, (Object)null));
            }

            var8.addElement(new Command(mResources.bo, GameCanvas.instance, 8885, (Object)null));
            GameCanvas.menu.startAt(var8);
            return;
         case 2004:
            GameCanvas.endDlg();
            GameCanvas.startOKDlg(mResources.fT);
            this.o = true;
            this.tfNgay.isFocus = false;
            this.tfUser.isFocus = true;
            return;
         case 2008:
            if (this.tfNgay.getText().equals("") || this.tfThang.getText().equals("") || this.tfNam.getText().equals("") || this.tfDiachi.getText().equals("") || this.tfCMND.getText().equals("") || this.tfNgayCap.getText().equals("") || this.tfNoiCap.getText().equals("") || this.tfSodt.getText().equals("") || this.tfUser.getText().equals("")) {
               GameCanvas.startOKDlg("Vui lòng điền đầy đủ thông tin");
               return;
            }

            GameCanvas.startOKDlg(mResources.aA);
            Service.gI().a(this.tfNgay.getText(), this.tfThang.getText(), this.tfNam.getText(), this.tfDiachi.getText(), this.tfCMND.getText(), this.tfNgayCap.getText(), this.tfNoiCap.getText(), this.tfSodt.getText(), this.tfUser.getText());
         case 4000:
         default:
            break;
         case 10021:
            this.o = false;
            this.tfNgay.isFocus = false;
            this.tfUser.isFocus = true;
            super.left = this.cmdMenu;
            return;
         case 10041:
            return;
         case 10042:
            return;
      }

   }

   static {
      int[] var10000 = new int[]{0, 8, 2, 6, 9};
   }
}
