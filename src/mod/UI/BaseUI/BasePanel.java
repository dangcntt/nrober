package mod.UI.BaseUI;

import main.GameCanvas;
import mod.UtilsGame.CollectionsLib.ArrayList;
import nro.IActionListener;
import nro.mFont;
import nro.mGraphics;

public abstract class BasePanel implements IPanel {
   protected String title = "";
   protected String subtitle = "";
   protected ArrayList items = new ArrayList();
   protected IActionListener listener;
   private static IPanel currentPanel;

   public void show() {
      this.renderToGameCanvas();
   }

   public void hide() {
      this.items.clear();
   }

   public String getTitle() {
      return this.title;
   }

   public void setListener(IActionListener listener) {
      this.listener = listener;
   }

   public void onItemSelected(int index) {
      if (index >= 0 && index < this.items.size()) {
         PanelItem item = (PanelItem) this.items.get(index);
         if (item.selectable && this.listener != null) {
            this.listener.perform(item.id, item.data);
         }
      }
   }

   public static void paint(mGraphics g) {
      g.setClip(GameCanvas.panel.xScroll, GameCanvas.panel.yScroll, GameCanvas.panel.wScroll, GameCanvas.panel.hScroll);
      g.translate(0, -GameCanvas.panel.cmy);

      BasePanel current = (BasePanel) getCurrentPanel();
      if (current != null) {
         for (int i = 0; i < current.items.size(); i++) {
            PanelItem item = (PanelItem) current.items.get(i);
            int x = GameCanvas.panel.xScroll;
            int y = GameCanvas.panel.yScroll + i * 24;
            int w = GameCanvas.panel.wScroll - 1;
            int h = 23;

            if (y - GameCanvas.panel.cmy <= GameCanvas.panel.yScroll + GameCanvas.panel.hScroll &&
                    y - GameCanvas.panel.cmy >= GameCanvas.panel.yScroll - 24) {
               g.setColor(i == GameCanvas.panel.selected ? 16383818 : 15196114);
               g.fillRect(x, y, w, h);
               mFont.tahoma_7b_dark.drawString(g, item.title, x + 5, y + 5, 0);

               if (item.value != null && item.value.length() > 0) {
                  int valueWidth = mFont.tahoma_7b_dark.getWidth(item.value);
                  mFont.tahoma_7b_dark.drawString(g, item.value, x + w - valueWidth - 5, y + 5, 0);
               }
            }
         }

         GameCanvas.panel.paintScrollArrow(g);
      }
   }

   private void renderToGameCanvas() {
      if (GameCanvas.panel.mainTabName == null || GameCanvas.panel.currentTabName == null) {
         GameCanvas.panel.setTypeMain();
      }

      GameCanvas.panel.currentListLength = this.items.size();
      GameCanvas.panel.ITEM_HEIGHT = 24;
      GameCanvas.panel.selected = GameCanvas.isTouch ? -1 : 0;
      GameCanvas.panel.cmyLim = this.items.size() * 24 - GameCanvas.panel.hScroll;

      if (GameCanvas.panel.cmyLim < 0) {
         GameCanvas.panel.cmyLim = 0;
      }

      if (GameCanvas.panel.cmy < 0) {
         GameCanvas.panel.cmy = GameCanvas.panel.cmtoY = 0;
      }

      if (GameCanvas.panel.cmy > GameCanvas.panel.cmyLim) {
         GameCanvas.panel.cmy = GameCanvas.panel.cmtoY = GameCanvas.panel.cmyLim;
      }

      GameCanvas.panel.type = 27;
      GameCanvas.panel.setType(0);
   }

   protected BasePanel addItem(String title, String value, int id, Object data, boolean selectable) {
      this.items.add(new PanelItem(title, value, id, data, selectable));
      return this;
   }

   protected void clearItems() {
      this.items.clear();
   }

   protected static void setCurrentPanel(IPanel panel) {
      currentPanel = panel;
   }

   protected static IPanel getCurrentPanel() {
      return currentPanel;
   }

   public static String getCurrentTitle() {
      BasePanel panel = (BasePanel) currentPanel;
      return panel != null && panel.title.length() > 0 ? panel.title : "Settings";
   }

   public static String getCurrentSubtitle() {
      BasePanel panel = (BasePanel) currentPanel;
      return panel != null ? panel.subtitle : "";
   }
}