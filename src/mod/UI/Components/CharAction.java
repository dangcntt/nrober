package mod.UI.Components;

import mod.Xmap.XmapController;
import mod.Xmap.XmapUtils;
import nro.Char;
import nro.GameScr;
import nro.IActionListener;
import nro.Item;
import nro.Service;

class CharAction implements IActionListener {
   private int id;
   private String name;

   public CharAction(int id, String name) {
      this.id = id;
      this.name = name;
   }

   public void perform(int idAction, Object p) {
      if (this.name.equals("useCapsule")) {
         this.useCapsule();
      } else if (this.name.equals("usePorata")) {
         this.usePorata();
      } else if (this.name.equals("menuZone")) {
         menuZone();
      } else if (this.name.equals("stop")) {
         this.FinishLoadMap();
      } else if (this.name.equals("loadMapLeft")) {
         clickWaypoint(0);
      } else if (this.name.equals("loadMapRight")) {
         clickWaypoint(1);
      } else if (this.name.equals("loadMapCenter")) {
         clickWaypoint(2);
      }

   }

   private void usePorata() {
      byte index = getIndexItemBag(new short[]{1884, 921, 454});
      if (index == -1) {
         GameScr.info1.addInfo("Không tìm thấy bông tai", 0);
      } else {
         Service.gI().useItem((byte)0, (byte)1, index, (short)-1);
      }

   }

   private void useCapsule() {
      byte index = getIndexItemBag(new short[]{194, 193});
      if (index == -1) {
         GameScr.info1.addInfo("Không tìm thấy capsule", 0);
      } else {
         Service.gI().useItem((byte)0, (byte)1, index, (short)-1);
      }

   }

   private static byte getIndexItemBag(short[] templatesId) {
      Char myChar = Char.myCharz();

      for(byte i = 0; i < myChar.arrItemBag.length; ++i) {
         Item item = myChar.arrItemBag[i];
         if (item != null) {
            for(int j = 0; j < templatesId.length; ++j) {
               short templateId = templatesId[j];
               if (item.template.id == templateId) {
                  return i;
               }
            }
         }
      }

      return -1;
   }

   public static void clickWaypoint(int index) {
      switch (index) {
         case 0:
            XmapUtils.loadMapLeft();
            break;
         case 1:
            XmapUtils.loadMapRight();
            break;
         case 2:
            XmapUtils.loadMapCenter();
      }

   }

   private static void menuZone() {
      Service.gI().openUIZone();
   }

   private void FinishLoadMap() {
      XmapController.finishXmap();
   }
}
