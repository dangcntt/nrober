package shop;

import item.Item;
import player.Player;
import player_badges.BagesTemplate;
import shop.ItemShop;
import shop.TabShop;
import task.BadgesTaskService;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author By beardev
 * 
 */

public class TabShopSoHuu extends TabShop {

    public TabShopSoHuu(TabShop tabShop, Player player) {
        this.itemShops = new ArrayList<>();
        this.shop = tabShop.shop;
        this.id = tabShop.id;
        this.name = tabShop.name + BagesTemplate.listEffect(player).size();

        for (ItemShop itemShop : tabShop.itemShops) {
            if (itemShop.temp.gender == player.gender || itemShop.temp.gender > 2) {
                boolean shouldAdd = false;
                for (Integer i : BagesTemplate.listEffect(player)) {
                    if (itemShop.temp.id == i) {
                        shouldAdd = true;
                        break;
                    }
                }
                if (shouldAdd) {
                    ItemShop cloned = new ItemShop(itemShop);
                    for (Item.ItemOption option : cloned.options) {
                        if (option != null && option.optionTemplate != null && option.optionTemplate.id == 93) {
                            option.param = BadgesTaskService.sendDay(player, BagesTemplate.fineIdEffectbyIdItem(cloned.temp.id));
                            break;
                        }
                    }
                    this.itemShops.add(cloned);
                }
            }
        }
    }
}
