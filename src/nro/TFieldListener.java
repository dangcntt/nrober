package nro;

import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.TextBox;
import main.GameCanvas;
import main.GameMidlet;

final class TFieldListener implements CommandListener {
   private TField a;
   private final TextBox b;

   TFieldListener(TField var1, TextBox var2) {
      this.a = var1;
      this.b = var2;
   }

   public void commandAction(javax.microedition.lcdui.Command var1, Displayable var2) {
      if (var1.getLabel().equals(mResources.OK)) {
         this.a.setText(this.b.getString());
      }

      TCanvas.setCurrentScreen(GameMidlet.instance);
      GameCanvas.instance.setFullScreenMode(true);
      this.a.h = true;
   }
}
