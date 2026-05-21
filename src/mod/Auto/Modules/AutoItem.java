package mod.Auto.Modules;

import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import nro.Char;
import nro.GameScr;
import nro.IActionListener;
import nro.Item;
import nro.ItemTime;
import nro.Service;

public class AutoItem extends AutoModule implements IActionListener {
   private static AutoItem instance;
   private AutoTimerService timerService = new AutoTimerService();
   private int[] itemID = new int[]{379, 380, 381, 382, 383, 384, 385, 764, 1628, 1635, 664, 663, 667, 666, 665, 880, 882, 881};
   private int[] iconItem = new int[]{2758, 2759, 2754, 2755, 2756, 2757, 2760, 7149, 13540, 13618, 6325, 6324, 6328, 6327, 6326, 8060, 8062, 8061};
   private String[] itemNames = new String[]{"Máy dò", "Mở cskb", "Cuồng nộ", "Bổ huyết", "Bổ khí", "Giáp xên", "Ẩn danh", "Khẩu trang", "Búa x2 đệ", "Cỏ 4 lá", "Xúc xích", "Pudding", "Sushi", "Mì ly", "Kem dâu", "Cua rang me", "Tôm TBCX", "Bạch tuộc nướng"};
   private boolean[] isItemEnabled = new boolean[18];
   private boolean isSaveData = false;

   public static AutoItem getInstance() {
      if (instance == null) {
         instance = new AutoItem();
      }
      return instance;
   }

   public static AutoItem gI() {
      return getInstance();
   }

   private AutoItem() {
      super();
   }

   protected void onInit() {
      for (int i = 0; i < 18; i++) {
         this.isItemEnabled[i] = false;
      }

      this.loadConfig();

      this.timerService.addTask(new AutoTimerService.Task(6000L) {
         protected void execute() {
            Char myChar = Char.myCharz();
            if (myChar != null && myChar.arrItemBag != null && Char.vItemTime != null) {
               for (int i = 0; i < 18; i++) {
                  if (isItemEnabled[i] && !isItemEffectActive(iconItem[i])) {
                     useItem(itemID[i]);
                  }
               }
            }
         }
      });

      this.startAuto();
   }

   protected void onDispose() {
      this.saveConfig();
      this.timerService.clear();
   }

   protected void performAuto() {
      this.timerService.update();
   }

   protected void onAutoStart() {}

   protected void onAutoStop() {}

   public void showMenu() {
      String saveDataStatus = this.isSaveData ? "Bật" : "Tắt";

      SettingPanel.getInstance().create()
              .title("Auto Item")
              .addAction(this.itemNames[0], this.isItemEnabled[0] ? "Bật" : "Tắt", 0, null)
              .addAction(this.itemNames[1], this.isItemEnabled[1] ? "Bật" : "Tắt", 1, null)
              .addAction(this.itemNames[2], this.isItemEnabled[2] ? "Bật" : "Tắt", 2, null)
              .addAction(this.itemNames[3], this.isItemEnabled[3] ? "Bật" : "Tắt", 3, null)
              .addAction(this.itemNames[4], this.isItemEnabled[4] ? "Bật" : "Tắt", 4, null)
              .addAction(this.itemNames[5], this.isItemEnabled[5] ? "Bật" : "Tắt", 5, null)
              .addAction(this.itemNames[6], this.isItemEnabled[6] ? "Bật" : "Tắt", 6, null)
              .addAction(this.itemNames[7], this.isItemEnabled[7] ? "Bật" : "Tắt", 7, null)
              .addAction(this.itemNames[8], this.isItemEnabled[8] ? "Bật" : "Tắt", 8, null)
              .addAction(this.itemNames[9], this.isItemEnabled[9] ? "Bật" : "Tắt", 9, null)
              .addAction(this.itemNames[10], this.isItemEnabled[10] ? "Bật" : "Tắt", 10, null)
              .addAction(this.itemNames[11], this.isItemEnabled[11] ? "Bật" : "Tắt", 11, null)
              .addAction(this.itemNames[12], this.isItemEnabled[12] ? "Bật" : "Tắt", 12, null)
              .addAction(this.itemNames[13], this.isItemEnabled[13] ? "Bật" : "Tắt", 13, null)
              .addAction(this.itemNames[14], this.isItemEnabled[14] ? "Bật" : "Tắt", 14, null)
              .addAction(this.itemNames[15], this.isItemEnabled[15] ? "Bật" : "Tắt", 15, null)
              .addAction(this.itemNames[16], this.isItemEnabled[16] ? "Bật" : "Tắt", 16, null)
              .addAction(this.itemNames[17], this.isItemEnabled[17] ? "Bật" : "Tắt", 17, null)
              .addAction("Lưu cài đặt", saveDataStatus, 20, null)
              .addAction("Quay lại", "", 99, null)
              .listener(this)
              .show();
   }

   public void perform(int action, Object data) {
      if (action >= 0 && action <= 17) {
         this.isItemEnabled[action] = !this.isItemEnabled[action];
         this.showInfo("Auto " + this.itemNames[action] + ": " + (this.isItemEnabled[action] ? "Bật" : "Tắt"));
         this.saveConfig();
         this.showMenu();
      } else if (action == 20) {
         this.isSaveData = !this.isSaveData;
         if (this.isSaveData) {
            this.saveConfig();
            this.showInfo("Lưu cài đặt: Bật");
         } else {
            AutoConfig.saveBool("AutoItem.SaveData", false);
            this.showInfo("Lưu cài đặt: Tắt");
         }
         this.showMenu();
      } else if (action == 99) {
         MainMod.getInstance().ShowAuto();
      }
   }

   private void useItem(int itemId) {
      Char myChar = Char.myCharz();
      if (myChar != null && myChar.arrItemBag != null) {
         Service service = Service.gI();
         if (service != null) {
            for (byte i = 0; i < myChar.arrItemBag.length; i++) {
               Item item = myChar.arrItemBag[i];
               if (item != null && item.template != null && item.template.id == itemId) {
                  service.useItem((byte) 0, (byte) 1, i, (short) -1);
                  break;
               }
            }
         }
      }
   }

   private boolean isItemEffectActive(int iconId) {
      if (Char.vItemTime == null) {
         return false;
      }

      for (int i = 0; i < Char.vItemTime.size(); i++) {
         ItemTime itemTime = (ItemTime) Char.vItemTime.elementAt(i);
         if (itemTime != null && itemTime.idIcon == iconId) {
            return true;
         }
      }

      return false;
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   private void loadConfig() {
      this.isSaveData = AutoConfig.loadBool("AutoItem.SaveData", false);
      if (this.isSaveData) {
         for (int i = 0; i < 18; i++) {
            this.isItemEnabled[i] = AutoConfig.loadBool("AutoItem." + i, false);
         }
      }
   }

   private void saveConfig() {
      if (this.isSaveData) {
         AutoConfig.saveBool("AutoItem.SaveData", true);
         for (int i = 0; i < 18; i++) {
            AutoConfig.saveBool("AutoItem." + i, this.isItemEnabled[i]);
         }
      }
   }
}