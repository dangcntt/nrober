package nro;

import main.GameCanvas;

public final class ChatTextField implements IActionListener {
   private static ChatTextField i;
   public TField tfChat;
   public boolean isShow = false;
   public IChatable parentScreen;
   private long lastChatTime = 0L;
   public Command d;
   public Command e;
   public Command center = null;
   private int x;
   private int y;
   private int w;
   private int h;
   public String to;
   public String strChat;

   public void a() {
      this.d = new Command(mResources.OK, this, 8000, (Object)null, 1, GameCanvas.h - mScreen.ce + 1);
      this.e = new Command(mResources.bj, this, 8001, (Object)null, GameCanvas.w - 70, GameCanvas.h - mScreen.ce + 1);
      this.center = null;
      this.w = this.tfChat.width + 28;
      this.h = this.tfChat.height + 26;
      this.x = GameCanvas.w / 2 - this.w / 2;
      this.y = this.tfChat.b - 18;
      if (this.w > 320) {
         this.w = 320;
      }

      this.d.x = this.x;
      this.e.x = this.x + this.w - 68;
      if (GameCanvas.isTouch) {
         TField var10000 = this.tfChat;
         var10000.b -= 5;
         this.y -= 20;
         this.h += 30;
         this.d.x = GameCanvas.w / 2 - 68 - 5;
         this.e.x = GameCanvas.w / 2 + 5;
         this.d.y = GameCanvas.h - 30;
         this.e.y = GameCanvas.h - 30;
      }

   }

   public void keyPressed(int var1) {
      if (this.isShow) {
         this.tfChat.keyPress(var1);
      }

      if (this.tfChat.getText().equals("")) {
         this.e.caption = mResources.CLOSE;
      } else {
         this.e.caption = mResources.bj;
      }

   }

   public static ChatTextField gI() {
      return i == null ? (i = new ChatTextField()) : i;
   }

   public ChatTextField() {
      this.strChat = mResources.bp + " ";
      this.tfChat = new TField();
      this.tfChat.name = mResources.bp;
      this.tfChat.width = GameCanvas.w - 32;
      if (this.tfChat.width > 250) {
         this.tfChat.width = 250;
      }

      this.tfChat.height = mScreen.ITEM_HEIGHT + 2;
      this.tfChat.a = GameCanvas.w / 2 - this.tfChat.width / 2;
      this.tfChat.isFocus = true;
      this.tfChat.b(80);
   }

   public void startChat(int var1, IChatable var2, String var3) {
      this.e.caption = mResources.CLOSE;
      this.to = var3;
      this.tfChat.keyPress(var1);
      if (!this.tfChat.getText().equals("") && GameCanvas.currentDialog == null) {
         this.parentScreen = var2;
         this.isShow = true;
      }

   }

   public void startChat(String var1) {
      this.e.caption = mResources.CLOSE;
      this.to = var1;
      if (GameCanvas.currentDialog == null) {
         this.isShow = true;
         if (GameCanvas.isTouch) {
            this.tfChat.a();
         }
      }

   }

   public void c() {
      if (this.isShow) {
         if (mSystem.typeClient != 5 && mSystem.typeClient != 3) {
            this.tfChat.update();
         }

         if (this.tfChat.h) {
            this.tfChat.h = false;
            this.parentScreen.onChatFromMe(this.tfChat.getText(), this.to);
            this.tfChat.setText("");
            this.e.caption = mResources.CLOSE;
         }
      }

   }

   public void a(mGraphics var1) {
      if (this.isShow && mSystem.typeClient != 5 && mSystem.typeClient != 3) {
         PopUp.paintPopUp(var1, this.x, this.y, this.w, this.h, -1, true);
         mFont.tahoma_7b_green2.drawString(var1, this.strChat + this.to, this.tfChat.a, this.tfChat.b - (GameCanvas.isTouch ? 17 : 12), 0);
         Paint.paintCmdBar(var1, this.d, this.center, this.e);
         this.tfChat.paint(var1);
      }

   }

   public void perform(int var1, Object var2) {
      switch (var1) {
         case 8000:
            Res.outz("perform chat 1");
            if (this.parentScreen != null) {
               long var3;
               if ((var3 = System.currentTimeMillis()) - this.lastChatTime < 1000L) {
                  return;
               }

               this.lastChatTime = var3;
               this.parentScreen.onChatFromMe(this.tfChat.getText(), this.to);
               this.tfChat.setText("");
               this.e.caption = mResources.CLOSE;
               return;
            }
            break;
         case 8001:
            Res.outz("perform chat 2");
            if (this.tfChat.getText().equals("")) {
               this.isShow = false;
               this.parentScreen.onCancelChat();
            }

            this.tfChat.b();
         case 8002:
      }

   }
}
