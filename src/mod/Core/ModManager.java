package mod.Core;

import mod.UtilsGame.CollectionsLib.ArrayList;
import mod.UtilsGame.CollectionsLib.HashMap;
import mod.Auto.Modules.AutoBoss;
import mod.Auto.Modules.AutoBuy;
import mod.Auto.Modules.AutoChat;
import mod.Auto.Modules.AutoItem;
import mod.Auto.Modules.AutoPean;
import mod.Auto.Modules.AutoPets;
import mod.Auto.Modules.AutoPick;
import mod.Auto.Modules.AutoSKHManager;
import mod.Auto.Modules.AutoSellTrash;
import mod.Auto.Modules.AutoSkill;
import mod.Auto.Modules.AutoTrain;
import mod.Auto.Modules.AutoTrainNewAccount;
import mod.Auto.Modules.Cpu;
import mod.Auto.Modules.Goback;
import mod.Auto.Modules.GraphicsReducer;
import mod.Auto.Modules.MainMod;
import mod.UI.Components.PanelItem;
import mod.UI.Panels.SkillPanel;
import mod.Xmap.XmapController;

public class ModManager {
   private static ModManager instance;
   private ArrayList modules = new ArrayList();
   private HashMap moduleByClass = new HashMap();
   private HashMap moduleByName = new HashMap();
   private EventBus eventBus = new EventBus();

   private ModManager() {
   }

   public static ModManager getInstance() {
      if (instance == null) {
         instance = new ModManager();
      }

      return instance;
   }

   public static void MainInit() {
      ModManager manager = getInstance();
      manager.register(Goback.gI());
      manager.register(XmapController.gI());
      manager.register(AutoBoss.gI());
      manager.register(AutoChat.gI());
      manager.register(AutoSkill.gI());
      manager.register(AutoTrain.gI());
      manager.register(AutoPets.gI());
      manager.register(AutoPean.gI());
      manager.register(AutoPick.gI());
      manager.register(AutoItem.gI());
      manager.register(PanelItem.gI());
      manager.register(AutoBuy.gI());
      manager.register(AutoSellTrash.gI());
      manager.register(AutoSKHManager.gI());
      manager.register(AutoTrainNewAccount.gI());
      manager.register(MainMod.gI());
      SkillPanel.gI();
      GraphicsReducer.init();
      Cpu.loadData();
   }

   public void register(IGameModule module) {
      try {
         module.init();
         this.modules.add(module);
         this.moduleByClass.put(module.getClass(), module);
         this.moduleByName.put(module.getName(), module);
         this.eventBus.publish("module:registered", module);
      } catch (Exception var3) {
         var3.printStackTrace();
      }
   }

   public void unregister(Class clazz) {
      IGameModule module = (IGameModule)this.moduleByClass.get(clazz);
      if (module != null) {
         module.dispose();
         this.modules.remove(module);
         this.moduleByClass.remove(clazz);
         this.moduleByName.remove(module.getName());
         this.eventBus.publish("module:unregistered", module);
      }
   }

   public void updateAll() {
      for(int i = 0; i < this.modules.size(); ++i) {
         IGameModule m = (IGameModule)this.modules.get(i);

         try {
            if (m.isEnabled()) {
               m.update();
            }
         } catch (Exception var4) {
            System.err.println("[ModManager] Update error: " + m.getName());
            var4.printStackTrace();
         }
      }
   }

   public void disposeAll() {
      ArrayList copy = new ArrayList();

      int i;
      for(i = 0; i < this.modules.size(); ++i) {
         copy.add(this.modules.get(i));
      }

      for(i = 0; i < copy.size(); ++i) {
         IGameModule m = (IGameModule)copy.get(i);

         try {
            m.dispose();
         } catch (Exception var5) {
            System.err.println("[ModManager] Dispose error: " + m.getName());
            var5.printStackTrace();
         }
      }

      this.modules.clear();
      this.moduleByClass.clear();
      this.moduleByName.clear();
   }

   public IGameModule getModule(String name) {
      return (IGameModule)this.moduleByName.get(name);
   }

   public IGameModule getModule(Class clazz) {
      return (IGameModule)this.moduleByClass.get(clazz);
   }

   public ArrayList getAllModules() {
      ArrayList copy = new ArrayList();

      for(int i = 0; i < this.modules.size(); ++i) {
         copy.add(this.modules.get(i));
      }

      return copy;
   }

   public EventBus getEventBus() {
      return this.eventBus;
   }
}