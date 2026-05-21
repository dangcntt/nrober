package mod.UI.Components;

import main.GameCanvas;
import mod.Auto.Modules.GraphicsReducer;
import mod.Xmap.XmapController;
import nro.Char;
import nro.GameScr;
import nro.ItemMap;
import nro.SmallImage;
import nro.mFont;
import nro.mGraphics;

public class SButton {
   public int x;
   public int y;
   public String text;
   public int iconID = -1;
   public CharAction action;
   private boolean isFocus;
   private boolean isClick;
   public static boolean _show_buttons = true;
   public static SButton capsule = new SButton("", 1088, new CharAction(0, "useCapsule"));
   public static SButton porata = new SButton("", 7993, new CharAction(1, "usePorata"));
   public static SButton khu = new SButton("Khu", -1, new CharAction(2, "menuZone"));
   public static SButton SuperClick = new SButton("Dừng", -1, new CharAction(3, "stop"));
   public static SButton nextLeft = new SButton("", -1, new CharAction(4, "loadMapLeft"));
   public static SButton nextRight = new SButton("", -1, new CharAction(5, "loadMapRight"));
   public static SButton nextCenter = new SButton("", -1, new CharAction(6, "loadMapCenter"));

   public SButton(String text, int iconID, CharAction action) {
      this.text = text;
      this.iconID = iconID;
      this.action = action;
      this.isClick = false;
   }

   public void Paint(mGraphics g) {
      if (this != nextLeft && this != nextRight && this != nextCenter) {
         if (this == SuperClick) {
            this.paintXmapButton(g);
         } else {
            this.paintNormalButton(g);
         }
      } else {
         this.paintArrowButton(g);
      }

   }

   private void paintArrowButton(mGraphics g) {
      if (GameScr.arrow != null) {
         int w = GameScr.arrow.getWidth();
         int h = GameScr.arrow.getHeight();
         if (this == nextRight) {
            g.drawRegion(GameScr.arrow, 0, 0, w, h, 0, this.x, this.y, 0);
         } else if (this == nextCenter) {
            g.drawRegion(GameScr.arrow, 0, 0, w, h, 5, this.x, this.y, 0);
         } else if (this == nextLeft) {
            g.drawRegion(GameScr.arrow, 0, 0, w, h, 3, this.x, this.y, 0);
         }

         if (this.isClick && ItemMap.imageFlare != null) {
            g.drawImage(ItemMap.imageFlare, this.x - 7, this.y - 5, 0);
         }

      }
   }

   private void paintXmapButton(mGraphics g) {
      if (XmapController.isNavigating()) {
         mFont.tahoma_7b_white.drawString(g, "Đang di chuyển", GameCanvas.w / 2 - 35, GameCanvas.h / 2 - 20, 0, mFont.tahoma_7b_dark);
         g.drawImage(this.isClick ? GameScr.imgLbtn2 : GameScr.imgLbtnFocus2, this.x, this.y, 0);
         if (!this.text.equals("")) {
            int imgW = GameScr.imgLbtnFocus2.getWidth();
            int imgH = GameScr.imgLbtnFocus2.getHeight();
            mFont.tahoma_7b_dark.drawString(g, this.text, this.x + 1 + imgW / 2, this.y + imgH / 2 - 6, 3);
         }
      }

   }

   private void paintNormalButton(mGraphics g) {
      if (GameScr.isAnalog == 0) {
         if (!GraphicsReducer.isOn()) {
            g.drawImage(this.isFocus ? GameScr.imgNutF : GameScr.imgNut, this.x, this.y, 0);
         }

         if (!this.text.equals("")) {
            int imgW = GameScr.imgNut.getWidth();
            int imgH = GameScr.imgNut.getHeight();
            mFont.tahoma_7b_dark.drawString(g, this.text, this.x + 1 + imgW / 2, this.y + imgH / 2 - GameScr.imgNut.getHeight() / 2 + 10, 3);
         }

         if (this.iconID != -1) {
            SmallImage.drawSmallImage(g, this.iconID, this.x + GameScr.imgNut.getWidth() / 2, this.y + GameScr.imgNut.getHeight() / 2, 0, 3);
         }

      }
   }

   public boolean Pressed() {
      this.isFocus = false;
      int width;
      int height;
      if (this != nextLeft && this != nextRight && this != nextCenter) {
         if (this == SuperClick) {
            width = GameScr.imgLbtnFocus2.getWidth();
            height = GameScr.imgLbtnFocus.getHeight();
         } else {
            width = GameScr.imgNut.getWidth();
            height = GameScr.imgNut.getHeight();
         }
      } else {
         if (GameScr.arrow == null) {
            return false;
         }

         width = GameScr.arrow.getWidth() + 10;
         height = GameScr.arrow.getHeight() + 10;
      }

      if (GameCanvas.isPointerHoldIn(this.x - 5, this.y - 5, width, height)) {
         if (GameCanvas.isPointerDown) {
            this.isFocus = true;
            this.isClick = true;
         }

         if (GameCanvas.isPointerClick && GameCanvas.isPointerJustRelease) {
            Char.myCharz().currentMovePoint = null;
            this.isClick = false;
            return true;
         }
      } else {
         this.isClick = false;
      }

      return false;
   }

   public void actionPerform() {
      GameCanvas.clearAllPointerEvent();
      this.action.perform(0, null);
   }

   public static void updateTouchButton() {
      if (SuperClick.Pressed()) {
         SuperClick.actionPerform();
      }

      if (nextLeft.Pressed()) {
         nextLeft.actionPerform();
      }

      if (nextRight.Pressed()) {
         nextRight.actionPerform();
      }

      if (nextCenter.Pressed()) {
         nextCenter.actionPerform();
      }

      if (_show_buttons && !Char.myCharz().meDead && GameScr.isPaintRada == 1 && GameScr.isAnalog == 0) {
         if (capsule.Pressed()) {
            capsule.actionPerform();
         }

         if (porata.Pressed()) {
            porata.actionPerform();
         }

         if (khu.Pressed()) {
            khu.actionPerform();
         }

      }
   }

   public static void PaintButton(mGraphics g) {
      if (_show_buttons) {
         int imgWidth = GameScr.imgNut.getWidth();
         int imgHeight = GameScr.imgNut.getHeight();
         capsule.x = GameScr.xF + 48 - imgWidth;
         capsule.y = GameScr.yF - 2 - imgHeight;
         capsule.Paint(g);
         porata.x = GameScr.xF + 12 - imgWidth;
         porata.y = GameScr.yF + 12 - imgHeight;
         porata.Paint(g);
         khu.x = GameScr.xF - imgWidth;
         khu.y = GameScr.yF + 47 - imgHeight;
         khu.Paint(g);
         SuperClick.x = GameCanvas.w / 2 - 15;
         SuperClick.y = GameCanvas.h / 2 - 5;
         SuperClick.Paint(g);
         nextLeft.x = imgWidth - 22;
         nextLeft.y = imgHeight + 82;
         nextLeft.Paint(g);
         nextCenter.x = imgWidth + 6;
         nextCenter.y = imgHeight + 85;
         nextCenter.Paint(g);
         nextRight.x = imgWidth + 38;
         nextRight.y = imgHeight + 82;
         nextRight.Paint(g);
      }
   }
}
