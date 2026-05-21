package mod.UI.BaseUI;

class PanelItem {
   String title;
   String value;
   int id;
   Object data;
   boolean selectable;

   PanelItem(String title, String value, int id, Object data, boolean selectable) {
      this.title = title;
      this.value = value;
      this.id = id;
      this.data = data;
      this.selectable = selectable;
   }
}
