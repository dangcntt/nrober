package Bot;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import item.Item;
import map.Zone;
import map.service.ChangeMapService;
import player.Player;
import services.PlayerService;
import services.ChatGlobalService;
import services.ItemService;
import services.Service;
import services_func.Trade;
import services_func.TransactionService;

public class BotGiaoDich {
   public int idItem;
   public int idItTd;
   public int slot;
   
   private long lastimeChat;
   private long lastimeChatTrain;
   private Trade trade;
   
   public Bot bot;
   private Player pl;
   
   public BotGiaoDich(int item , int traodoi , int slot){
        this.idItem = item;
        this.idItTd = traodoi;
        this.slot = slot;
   }
   
   public BotGiaoDich(BotGiaoDich shop){
        this.idItem = shop.idItem;
        this.idItTd = shop.idItTd;
        this.slot = shop.slot;
   }
   
   public void update(){
       if (this.bot == null) {
           return;
       }
       synchronized (this) {
           if (this.trade != null && !TransactionService.gI().check(this.bot)) {
               this.trade = null;
               this.pl = null;
           }
       }
       this.mapL();
       this.chat();
   }
   
   public String getChat(){
        if (this.bot == null || this.bot.zone == null || this.bot.zone.map == null) {
            return null;
        }
        Item it = ItemService.gI().createNewItem((short) this.idItem);
        Item it1 = ItemService.gI().createNewItem((short) this.idItTd);
        if (it == null || it.template == null || it1 == null || it1.template == null) {
            return null;
        }
        String text = String.format("p %s ja x%d %s/1 %s k%d", it.template.name , this.slot , it1.template.name , this.bot.zone.map.mapName , this.bot.zone.zoneId);
        return text;
   }
   
   public void chat(){
       if (this.bot == null || this.bot.zone == null || this.bot.zone.map == null) {
           return;
       }
       long now = System.currentTimeMillis();
       boolean dueGlobal = this.lastimeChat < (now - ((100 + ThreadLocalRandom.current().nextInt(100)) * 1000L));
       boolean dueLocal = this.lastimeChatTrain < (now - ((5 + ThreadLocalRandom.current().nextInt(5)) * 1000L));
       if (!dueGlobal && !dueLocal) {
           return;
       }
       String msg = this.getChat();
       if (msg == null || msg.isEmpty()) {
           return;
       }
       if (dueGlobal){
           ChatGlobalService.gI().chat1(this.bot , msg);
           this.lastimeChat = now;
       }
       if (dueLocal){
           Service.gI().chat(this.bot , msg);
           this.lastimeChatTrain = now;
       }
   }
   
   
   public synchronized void activeTraDe(Player pl){
      if (pl == null || this.bot == null) {
          return;
      }
      if (this.trade != null) {
          if (TransactionService.gI().check(this.bot)) {
              Service.gI().sendThongBao(pl, "Bot đang giao dịch với người khác, vui lòng thử lại sau");
              return;
          }
          this.trade = null;
          this.pl = null;
      }
      Trade newTrade = new Trade(pl , this.bot);
      if (!newTrade.isRegistered()) {
          Service.gI().sendThongBao(pl, "Không thể mở giao dịch lúc này, vui lòng thử lại sau");
          return;
      }
      this.trade = newTrade;
      this.pl = pl;
      this.trade.openTabTrade();
   }
  
   public synchronized void CheckTraDe(List<Item> item){
    if (this.trade == null) {
        return;
    }
    if (this.slot <= 0 || item == null) {
        this.trade.cancelTrade();
        this.trade = null;
        this.pl = null;
        return;
    }
    int slot1 = item.stream()
    .filter(it -> it != null && it.template != null && it.template.id == this.idItTd && it.quantity > 0)
    .mapToInt(it -> it.quantity)
    .sum();
    boolean check = slot1 >= this.slot;
     if (check){
         active(slot1);
     } else {
         this.trade.cancelTrade();
         this.trade = null;
         this.pl = null;
     }
   }
   
   public synchronized void active(int sl){
       if (this.trade == null || this.bot == null) {
           return;
       }
       if (this.slot <= 0 || sl < this.slot) {
           this.trade.cancelTrade();
           this.trade = null;
           this.pl = null;
           return;
       }
       int sl1 = Math.max(0, sl / this.slot);
       if (sl1 <= 0) {
           this.trade.cancelTrade();
           this.trade = null;
           this.pl = null;
           return;
       }
       Item it = ItemService.gI().createNewItem((short) this.idItem , sl1);
       if (it == null || it.template == null) {
           this.trade.cancelTrade();
           this.trade = null;
           this.pl = null;
           return;
       }
       this.trade.addItemBot(it);
       this.trade.lockTran(this.bot);
       this.trade.acceptTrade(this.bot);
       this.trade = null;
       this.pl = null;
   }
   
   public void mapL(){
      if (this.bot == null) {
          return;
      }
      if(this.bot.zone == null || this.bot.zone.map == null || this.bot.zone.map.mapId != 84){
          Zone zone = this.bot.getRandomZone(84);
          if(zone != null){
              ChangeMapService.gI().goToMap(this.bot, zone);
              if (this.bot.zone != null) {
                  this.bot.zone.load_Me_To_Another(this.bot);
              }
              PlayerService.gI().playerMove(this.bot, 81 + ThreadLocalRandom.current().nextInt(716), 336);
          }
      }
   }
}