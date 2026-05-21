package mod.UI.BaseUI;

import nro.IActionListener;

public interface IPanel {
   void show();

   void hide();

   String getTitle();

   void setListener(IActionListener var1);

   void onItemSelected(int var1);
}
