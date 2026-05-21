package mod.Auto.Modules;

import main.GameCanvas;
import main.GameMidlet;
import mod.Auto.Utils.AutoConfig;
import nro.GameScr;

import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.TextField;

public final class KeyCapCha implements CommandListener {
   public Form text;
   public Command save;
   public Command cancel;
   public TextField ApiUrl;

   public void Setup() {
      this.text = new Form("Cài đặt");
      this.text.append(this.ApiUrl = new TextField("API Captcha", MainMod.API_URL, 500000, 0));
      this.text.addCommand(this.save = new Command("Lưu", 4, 1));
      this.text.addCommand(this.cancel = new Command("Huỷ", 7, 1));
      this.text.setCommandListener(this);
   }

   public final void update() {
      this.Setup();
      Display.getDisplay(GameMidlet.instance).setCurrent(this.text);
   }

   public void commandAction(Command command, Displayable displayable) {
      if (command == this.save) {
         try {
            MainMod.API_URL = this.ApiUrl.getString().trim();
            AutoConfig.saveString("KeyCapCha.ApiUrl", MainMod.API_URL);

            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            GameScr.info1.addInfo("Đã lưu KeyCaptcha", 0);
         } catch (Exception ex) {
            Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
            GameScr.info1.addInfo("Lỗi khi lưu", 0);
         }
      }

      if (command == this.cancel) {
         Display.getDisplay(GameMidlet.instance).setCurrent(GameCanvas.instance);
      }
   }

   static {
      MainMod.API_URL = AutoConfig.loadString("KeyCapCha.ApiUrl", "");
   }
}