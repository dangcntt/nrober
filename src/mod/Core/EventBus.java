package mod.Core;

import mod.UtilsGame.CollectionsLib.HashMap;
import mod.UtilsGame.CollectionsLib.ArrayList;

public class EventBus {
   private HashMap listeners = new HashMap();

   public void subscribe(String event, EventHandler handler) {
      ArrayList list = (ArrayList)this.listeners.get(event);
      if (list == null) {
         list = new ArrayList();
         this.listeners.put(event, list);
      }

      list.add(handler);
   }

   public void unsubscribe(String event, EventHandler handler) {
      ArrayList list = (ArrayList)this.listeners.get(event);
      if (list != null) {
         list.remove(handler);
      }
   }

   public void publish(String event, Object data) {
      ArrayList list = (ArrayList)this.listeners.get(event);
      if (list != null) {
         ArrayList copy = new ArrayList();

         int i;
         for(i = 0; i < list.size(); ++i) {
            copy.add(list.get(i));
         }

         for(i = 0; i < copy.size(); ++i) {
            EventHandler handler = (EventHandler)copy.get(i);

            try {
               handler.handle(data);
            } catch (Exception var7) {
               System.err.println("[EventBus] Error handling event: " + event);
               var7.printStackTrace();
            }
         }
      }
   }

   public void clear(String event) {
      this.listeners.remove(event);
   }

   public void clearAll() {
      this.listeners.clear();
   }

   public interface EventHandler {
      void handle(Object var1);
   }
}