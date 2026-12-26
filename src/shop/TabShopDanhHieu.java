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

public class TabShopDanhHieu extends TabShop {

    public TabShopDanhHieu(TabShop tabShop, Player player) {
        this.itemShops = new ArrayList<>();
        this.shop = tabShop.shop;
        this.id = tabShop.id;
        this.name = tabShop.name;

        Set<Integer> ownedEffects = new HashSet<>(BagesTemplate.listEffect(player));
        if (tabShop.itemShops != null) {
            for (ItemShop itemShop : tabShop.itemShops) {
                if (itemShop == null || itemShop.temp == null) {
                    continue;
                }
                if (itemShop.temp.gender == player.gender || itemShop.temp.gender > 2) {
                    if (!ownedEffects.contains((int) itemShop.temp.id)) {
                        ItemShop cloned = new ItemShop(itemShop);
                        cloned.options.removeIf(opt -> opt != null && opt.optionTemplate != null && opt.optionTemplate.id == 220);
                        int percent = BadgesTaskService.sendPercenBadgesTask(player, BagesTemplate.fineIdEffectbyIdItem(cloned.temp.id));
                        cloned.options.add(new Item.ItemOption(220, percent));

                        this.itemShops.add(cloned);
                    }
                }
            }
        }
    }
}
