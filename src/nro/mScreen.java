package nro;

import main.GameCanvas;

public class mScreen {
   public Command left;
   public Command center;
   public Command right;
   public static int ITEM_HEIGHT;
   public static int cd = 68;
   public static int ce = 26;
   public static int keyTouch = -1;

   public void switchToMe() {
      GameCanvas.clearKeyPressed();
      GameCanvas.clearKeyHold();
      GameCanvas.currentScreen = this;
      GameCanvas.instance.setFullScreenMode(true);
   }

   public void keyPress(int var1) {
   }

   public void update() {
   }

   public void updateKey() {
      if (GameCanvas.keyPressed[5] || a(GameCanvas.currentScreen.center)) {
         GameCanvas.keyPressed[5] = false;
         keyTouch = -1;
         GameCanvas.isPointerJustRelease = false;
         if (this.center != null) {
            this.center.performAction();
         }
      }

      if (GameCanvas.keyPressed[12] || a(GameCanvas.currentScreen.left)) {
         GameCanvas.keyPressed[12] = false;
         keyTouch = -1;
         GameCanvas.isPointerJustRelease = false;
         if (ChatTextField.gI().isShow) {
            if (ChatTextField.gI().d != null) {
               ChatTextField.gI().d.performAction();
            }
         } else if (this.left != null) {
            this.left.performAction();
         }
      }

      if (GameCanvas.keyPressed[13] || a(GameCanvas.currentScreen.right)) {
         GameCanvas.keyPressed[13] = false;
         keyTouch = -1;
         GameCanvas.isPointerJustRelease = false;
         if (ChatTextField.gI().isShow) {
            if (ChatTextField.gI().e != null) {
               ChatTextField.gI().e.performAction();
               return;
            }
         } else if (this.right != null) {
            this.right.performAction();
         }
      }

   }

   public static boolean a(Command var0) {
      if (var0 == null) {
         return false;
      } else if (var0.x >= 0 && var0.y != 0) {
         return var0.isPointerPressInside();
      } else {
         if (GameCanvas.currentDialog != null) {
            if (GameCanvas.currentDialog.center != null && GameCanvas.isPointerHoldIn(GameCanvas.w - cd >> 1, GameCanvas.h - ce - 5, cd, ce + 10)) {
               keyTouch = 1;
               if (var0 == GameCanvas.currentDialog.center && GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                  return true;
               }
            }

            if (GameCanvas.currentDialog.left != null && GameCanvas.isPointerHoldIn(0, GameCanvas.h - ce - 5, cd, ce + 10)) {
               keyTouch = 0;
               if (var0 == GameCanvas.currentDialog.left && GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                  return true;
               }
            }

            if (GameCanvas.currentDialog.right != null && GameCanvas.isPointerHoldIn(GameCanvas.w - cd, GameCanvas.h - ce - 5, cd, ce + 10)) {
               keyTouch = 2;
               if ((var0 == GameCanvas.currentDialog.right || var0 == ChatTextField.gI().e) && GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                  return true;
               }
            }
         } else {
            if (var0 == GameCanvas.currentScreen.left && GameCanvas.isPointerHoldIn(0, GameCanvas.h - ce - 5, cd, ce + 10)) {
               keyTouch = 0;
               if (GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                  return true;
               }
            }

            if (var0 == GameCanvas.currentScreen.right && GameCanvas.isPointerHoldIn(GameCanvas.w - cd, GameCanvas.h - ce - 5, cd, ce + 10)) {
               keyTouch = 2;
               if (GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                  return true;
               }
            }

            if ((var0 == GameCanvas.currentScreen.center || ChatPopup.currChatPopup != null) && GameCanvas.isPointerHoldIn(GameCanvas.w - cd >> 1, GameCanvas.h - ce - 5, cd, ce + 10)) {
               keyTouch = 1;
               if (GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public void paint(mGraphics var1) {
      var1.translate(-var1.getTranslateX(), -var1.getTranslateY());
      var1.setClip(0, 0, GameCanvas.w, GameCanvas.h + 1);
      if (!ChatTextField.gI().isShow && GameCanvas.currentDialog == null && !GameCanvas.menu.showMenu) {
         Paint.paintCmdBar(var1, this.left, this.center, this.right);
      }

   }
}
