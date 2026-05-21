package mod.Auto.Utils;

import mod.UtilsGame.CollectionsLib.ArrayList;
import nro.mSystem;

public class AutoTimerService {
   private ArrayList tasks = new ArrayList();

   public void addTask(Task task) {
      if (task != null) {
         this.tasks.add(task);
      }
   }

   public void removeTask(Task task) {
      this.tasks.remove(task);
   }

   public void clear() {
      this.tasks.clear();
   }

   public void update() {
      long now = mSystem.currentTimeMillis();

      for (int i = 0; i < this.tasks.size(); i++) {
         Task task = (Task) this.tasks.get(i);
         task.update(now);
      }
   }

   public abstract static class Task {
      private long interval;
      private long lastRun;

      public Task(long interval) {
         this.interval = interval;
         this.lastRun = mSystem.currentTimeMillis();
      }

      private void update(long now) {
         if (this.interval == 0L || now - this.lastRun >= this.interval) {
            this.lastRun = now;
            this.execute();
         }
      }

      protected abstract void execute();
   }
}