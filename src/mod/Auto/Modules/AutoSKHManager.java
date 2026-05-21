package mod.Auto.Modules;

import mod.Auto.Base.AutoModule;
import mod.Auto.Utils.AutoConfig;
import mod.Auto.Utils.AutoTimerService;
import mod.UI.Panels.SettingPanel;
import mod.UtilsGame.PathUtils;
import nro.GameScr;
import nro.IActionListener;

public class AutoSKHManager extends AutoModule implements IActionListener {
   private static AutoSKHManager instance;
   private AutoTimerService timerService = new AutoTimerService();

   public boolean isUseItem = false;

   public static AutoSKHManager getInstance() {
      if (instance == null) {
         instance = new AutoSKHManager();
      }
      return instance;
   }

   public static AutoSKHManager gI() {
      return getInstance();
   }

   private AutoSKHManager() {
      super();
   }

   protected void onInit() {
      this.loadConfig();

      this.timerService.addTask(new AutoTimerService.Task(1000L) {
         protected void execute() {
            if (AutoSellTrash.gI().isRunning() || AutoBuy.gI().isRunning()) {
               return;
            }

            if (isUseItem) {
               PathUtils.useTDLT();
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
      SettingPanel.getInstance().create()
              .title("Auto SKH")
              .addAction("Tự bán đồ rác", AutoSellTrash.gI().isBanDo ? "Bật" : "Tắt", 1, null)
              .addAction("Tự cất đồ VIP", AutoSellTrash.gI().isCatDo ? "Bật" : "Tắt", 2, null)
              .addAction("Tự mua TDLT", AutoBuy.gI().isBuyItem ? "Bật" : "Tắt", 3, null)
              .addAction("Tự dùng TDLT", this.isUseItem ? "Bật" : "Tắt", 4, null)
              .addAction("Quay lại", "", 99, null)
              .listener(this)
              .show();
   }

   public void perform(int idAction, Object data) {
      switch (idAction) {
         case 1:
            AutoSellTrash.gI().isBanDo = !AutoSellTrash.gI().isBanDo;
            this.showInfo("Tự bán đồ: " + (AutoSellTrash.gI().isBanDo ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;

         case 2:
            AutoSellTrash.gI().isCatDo = !AutoSellTrash.gI().isCatDo;
            this.showInfo("Tự cất đồ: " + (AutoSellTrash.gI().isCatDo ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;

         case 3:
            AutoBuy.gI().isBuyItem = !AutoBuy.gI().isBuyItem;
            this.showInfo("Tự mua TDLT: " + (AutoBuy.gI().isBuyItem ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;

         case 4:
            this.isUseItem = !this.isUseItem;
            this.showInfo("Tự dùng TDLT: " + (this.isUseItem ? "Bật" : "Tắt"));
            this.saveConfig();
            this.showMenu();
            break;

         case 99:
            MainMod.gI().ShowAuto();
            break;
      }
   }

   private void showInfo(String msg) {
      GameScr.info1.addInfo(msg, 0);
   }

   private void loadConfig() {
      AutoSellTrash.gI().isBanDo = AutoConfig.loadBool("SKH.BanDo", false);
      AutoSellTrash.gI().isCatDo = AutoConfig.loadBool("SKH.CatDo", false);
      AutoBuy.gI().isBuyItem = AutoConfig.loadBool("SKH.BuyTDLT", false);
      this.isUseItem = AutoConfig.loadBool("SKH.UseItem", false);
   }

   private void saveConfig() {
      AutoConfig.saveBool("SKH.BanDo", AutoSellTrash.gI().isBanDo);
      AutoConfig.saveBool("SKH.CatDo", AutoSellTrash.gI().isCatDo);
      AutoConfig.saveBool("SKH.BuyTDLT", AutoBuy.gI().isBuyItem);
      AutoConfig.saveBool("SKH.UseItem", this.isUseItem);
   }
}