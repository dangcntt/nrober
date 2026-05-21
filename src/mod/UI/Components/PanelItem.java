package mod.UI.Components;

import main.GameCanvas;
import mod.Auto.Base.AutoModule;
import mod.Auto.Modules.MainMod;
import mod.Auto.Utils.AutoConfig;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.CollectionsLib.ArrayList;
import mod.UtilsGame.StringUtils;
import mod.UtilsGame.ThreadUtils;
import mod.UtilsGame.TimeUtils;
import nro.*;

public class PanelItem extends AutoModule implements IActionListener, IChatable {

   private static PanelItem instance;

   private ArrayList autoUseItems = new ArrayList();
   private AutoItem pendingItem;
   public ArrayList equipSet1 = new ArrayList();
   public ArrayList equipSet2 = new ArrayList();
   private boolean isEquipping = false;
   private String[] delayPrompt = new String[]{"Nhập delay", "giây"};
   private static final long EQUIP_INTERVAL = 100L;

   public static PanelItem getInstance() {
      if (instance == null) {
         instance = new PanelItem();
      }
      return instance;
   }

   public static PanelItem gI() {
      return getInstance();
   }

   private PanelItem() {
      super();
   }

   protected void onInit() {
      this.loadConfig();
      this.startAuto();
   }

   protected void onDispose() {
      this.saveConfig();
   }

   protected void performAuto() {
      if (GameCanvas.gameTick % 5 == 0) {
         this.processAutoUse();
      }
   }

   protected void onAutoStart() {
   }

   protected void onAutoStop() {
   }

   private void processAutoUse() {
      if (this.autoUseItems.size() <= 0) {
         return;
      }

      for (int i = 0; i < this.autoUseItems.size(); i++) {
         AutoItem item = (AutoItem) this.autoUseItems.get(i);
         if (TimeUtils.hasElapsed(item.lastUseTime, (long) item.delaySeconds * 1000L)) {
            item.lastUseTime = TimeUtils.currentTimeMillis();
            Service.gI().useItem((byte) 0, (byte) 1, (byte) -1, (short) item.templateId);
            break;
         }
      }
   }

   public void onChatFromMe(String text, String to) {
      String input = ChatTextField.gI().tfChat.getText();

      if (StringUtils.isEmpty(input) || StringUtils.isEmpty(text)) {
         this.onCancelChat();
         return;
      }

      if (ChatTextField.gI().strChat.equals(this.delayPrompt[0])) {
         this.handleDelayInput(input);
      }
   }

   public void onCancelChat() {
      ChatTextField tf = ChatTextField.gI();
      tf.strChat = "Chat";
      tf.tfChat.name = "chat";
      tf.tfChat.setText("");
      tf.isShow = false;
      tf.parentScreen = GameScr.gI();
      tf.center = null;
   }

   public void perform(int idAction, Object p) {
      switch (idAction) {
         case 1:
            this.startAutoUseItem((AutoItem) p);
            break;

         case 2:
            this.stopAutoUseItem((Integer) p);
            break;

         case 4:
            this.equipSet1.add(((Item) p).getFullName());
            this.saveConfig();
            break;

         case 5:
            this.equipSet2.add(((Item) p).getFullName());
            this.saveConfig();
            break;

         case 6:
            this.removeFromSet(this.equipSet1, ((Item) p).getFullName());
            this.saveConfig();
            break;

         case 7:
            this.removeFromSet(this.equipSet2, ((Item) p).getFullName());
            this.saveConfig();
            break;

         case 8:
            this.useEquipSet(0);
            this.showMenu();
            break;

         case 9:
            this.useEquipSet(1);
            this.showMenu();
            break;

         case 10:
            this.showSetInfo();
            break;

         case 11:
            this.clearAllSets();
            this.showMenu();
            break;

         case 20:
            MainMod.gI().ShowAuto();
            break;
      }
   }

   private void removeFromSet(ArrayList set, String itemName) {
      for (int i = 0; i < set.size(); i++) {
         String name = (String) set.get(i);
         if (name.equals(itemName)) {
            set.remove(i);
            return;
         }
      }
   }

   private void handleDelayInput(String input) {
      try {
         int delay = Integer.parseInt(input);
         this.pendingItem.delaySeconds = delay;
         this.showInfo("Auto " + this.pendingItem.itemName + ": " + delay + " giây");
         this.autoUseItems.add(this.pendingItem);
      } catch (Exception e) {
         this.showInfo("Delay Không Hợp Lệ, Vui Lòng Nhập Lại!");
      }

      this.resetChatInput();
   }

   private void resetChatInput() {
      ChatTextField tf = ChatTextField.gI();
      tf.strChat = "Chat";
      tf.tfChat.name = "chat";
      tf.isShow = false;
      tf.parentScreen = null;
   }

   public boolean isAutoUsing(int templateId) {
      for (int i = 0; i < this.autoUseItems.size(); i++) {
         AutoItem item = (AutoItem) this.autoUseItems.get(i);
         if (item.templateId == templateId) {
            return true;
         }
      }
      return false;
   }

   private void stopAutoUseItem(int templateId) {
      for (int i = 0; i < this.autoUseItems.size(); i++) {
         AutoItem item = (AutoItem) this.autoUseItems.get(i);
         if (item.templateId == templateId) {
            this.autoUseItems.remove(i);
            this.showInfo("Đã ngưng Auto");
            break;
         }
      }
   }

   private void startAutoUseItem(AutoItem item) {
      this.pendingItem = item;
      ChatTextField tf = ChatTextField.gI();
      tf.strChat = this.delayPrompt[0];
      tf.tfChat.name = this.delayPrompt[1];
      GameCanvas.panel.isShow = false;
      tf.startChat("");
      tf.parentScreen = this;
   }

   public void useEquipSet(final int setIndex) {
      if (this.isEquipping) {
         this.showInfo("Đang Mặc Đồ!");
         return;
      }

      ThreadUtils.runAsync(new Runnable() {
         public void run() {
            if (setIndex == 0) {
               equipItems(equipSet1);
            } else if (setIndex == 1) {
               equipItems(equipSet2);
            }
         }
      });
   }

   private void equipItems(ArrayList itemSet) {
      if (this.isEquipping) {
         this.showInfo("Đang Mặc Đồ!");
         return;
      }

      this.isEquipping = true;

      try {
         for (int i = Char.myCharz().arrItemBag.length - 1; i >= 0; i--) {
            Item bagItem = Char.myCharz().arrItemBag[i];
            if (bagItem != null && this.isInSet(itemSet, bagItem.getFullName())) {
               Service.gI().getItem((byte) 4, (byte) i);
               ThreadUtils.sleep(EQUIP_INTERVAL);
            }
         }

         this.showInfo("Đã mặc xong!");
      } catch (Exception e) {
         e.printStackTrace();
      }

      this.isEquipping = false;
   }

   private boolean isInSet(ArrayList set, String itemName) {
      for (int i = 0; i < set.size(); i++) {
         String name = (String) set.get(i);
         if (name.equals(itemName)) {
            return true;
         }
      }
      return false;
   }

   private void clearAllSets() {
      this.equipSet1.clear();
      this.equipSet2.clear();
      this.saveConfig();
      this.showInfo("Đã xóa toàn bộ Set");
   }

   public void showMenu() {
      SettingPanel.getInstance().create()
              .title("Menu Set Đồ")
              .addAction("Mặc Set 1", this.getSetLabel(this.equipSet1), 8, null)
              .addAction("Mặc Set 2", this.getSetLabel(this.equipSet2), 9, null)
              .addAction("Xem Set Đồ", "", 10, null)
              .addAction("Xóa Toàn Bộ", "", 11, null)
              .addAction("Quay lại", "", 20, null)
              .listener(this)
              .show();
   }

   private String getSetLabel(ArrayList set) {
      return set.size() == 0 ? "(Trống)" : "(" + set.size() + " món)";
   }

   private void showSetInfo() {
      StringBuilder sb = new StringBuilder();
      sb.append("=== SET 1 ===\n");

      if (this.equipSet1.size() == 0) {
         sb.append("(Trống)\n");
      } else {
         for (int i = 0; i < this.equipSet1.size(); i++) {
            String fullName = (String) this.equipSet1.get(i);
            String[] parts = StringUtils.split(fullName, '\n');
            String itemName = parts[0];
            sb.append("- ").append(itemName).append("\n");
         }
      }

      sb.append("\n=== SET 2 ===\n");

      if (this.equipSet2.size() == 0) {
         sb.append("(Trống)");
      } else {
         for (int i = 0; i < this.equipSet2.size(); i++) {
            String fullName = (String) this.equipSet2.get(i);
            String[] parts = StringUtils.split(fullName, '\n');
            String itemName = parts[0];
            sb.append("- ").append(itemName);
            if (i < this.equipSet2.size() - 1) {
               sb.append("\n");
            }
         }
      }

      GameCanvas.startOKDlg(sb.toString());
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   private void loadConfig() {
      String data1 = AutoConfig.loadString("EquipSet1", "");
      if (!StringUtils.isEmpty(data1)) {
         String[] items = StringUtils.split(data1, '|');
         this.equipSet1.clear();

         for (int i = 0; i < items.length; i++) {
            if (!StringUtils.isEmpty(items[i])) {
               this.equipSet1.add(items[i]);
            }
         }
      }

      String data2 = AutoConfig.loadString("EquipSet2", "");
      if (!StringUtils.isEmpty(data2)) {
         String[] items = StringUtils.split(data2, '|');
         this.equipSet2.clear();

         for (int i = 0; i < items.length; i++) {
            if (!StringUtils.isEmpty(items[i])) {
               this.equipSet2.add(items[i]);
            }
         }
      }
   }

   private void saveConfig() {
      StringBuilder sb1 = new StringBuilder();
      for (int i = 0; i < this.equipSet1.size(); i++) {
         sb1.append((String) this.equipSet1.get(i));
         if (i < this.equipSet1.size() - 1) {
            sb1.append("|");
         }
      }
      AutoConfig.saveString("EquipSet1", sb1.toString());

      StringBuilder sb2 = new StringBuilder();
      for (int i = 0; i < this.equipSet2.size(); i++) {
         sb2.append((String) this.equipSet2.get(i));
         if (i < this.equipSet2.size() - 1) {
            sb2.append("|");
         }
      }
      AutoConfig.saveString("EquipSet2", sb2.toString());
   }

   public static class AutoItem {
      public int templateId;
      public String itemName;
      public int quantity;
      public short bagIndex;
      public boolean isGold;
      public boolean canSell;
      public int delaySeconds;
      public long lastUseTime;

      public AutoItem() {
      }

      public AutoItem(int templateId, String itemName) {
         this.templateId = templateId;
         this.itemName = itemName;
      }

      public AutoItem(int templateId, short bagIndex, boolean isGold, boolean canSell) {
         this.templateId = templateId;
         this.bagIndex = bagIndex;
         this.isGold = isGold;
         this.canSell = canSell;
      }
   }
}