package mod.UI.Panels;

import mod.UI.BaseUI.BasePanel;
import nro.IActionListener;

public class SettingPanel extends BasePanel {
   private static SettingPanel instance;

   private SettingPanel() {
   }

   public static SettingPanel getInstance() {
      if (instance == null) {
         instance = new SettingPanel();
      }

      return instance;
   }

   public SettingPanel create() {
      this.clearItems();
      this.title = "";
      this.listener = null;
      return this;
   }

   public SettingPanel title(String title) {
      this.title = title;
      return this;
   }

   public SettingPanel addAction(String title, String value, int id, Object data) {
      this.addItem(title, value, id, data, true);
      return this;
   }

   public SettingPanel addLabel(String title, String value) {
      this.addItem(title, value, -1, (Object)null, false);
      return this;
   }

   public SettingPanel listener(IActionListener listener) {
      this.setListener(listener);
      return this;
   }

   public void show() {
      setCurrentPanel(this);
      super.show();
   }

   public static void handleSelection(int index) {
      if (getInstance() == getCurrentPanel()) {
         getInstance().onItemSelected(index);
      }

   }
}
