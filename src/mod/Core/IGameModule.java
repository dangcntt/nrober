package mod.Core;

public interface IGameModule {
   void init();

   void update();

   void dispose();

   boolean isEnabled();

   String getName();
}
