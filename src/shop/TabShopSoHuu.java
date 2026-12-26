package shop;

import item.Item;
import player.Player;
import player_badges.BagesTemplate;
import shop.ItemShop;
import shop.TabShop;
import task.BadgesTaskService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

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
        Set<Integer> ownedEffects = new HashSet<>(BagesTemplate.listEffect(player));
        this.name = tabShop.name + " (" + ownedEffects.size() + ")";

        if (tabShop.itemShops != null) {
            for (ItemShop itemShop : tabShop.itemShops) {
                if (itemShop == null || itemShop.temp == null) {
                    continue;
                }
                if (itemShop.temp.gender == player.gender || itemShop.temp.gender > 2) {
                    if (ownedEffects.contains((int) itemShop.temp.id)) {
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
}
