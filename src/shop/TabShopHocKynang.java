package shop;

import java.util.ArrayList;
import java.util.List;
import item.Item;
import player.Player;
import shop.ItemShop;
import shop.TabShop;

/**
 *
 * @author By beardev
 * 
 */

public class TabShopHocKynang extends TabShop {

    public TabShopHocKynang(TabShop tabShop, Player player) {
        this.itemShops = new ArrayList<>();
        this.shop = tabShop.shop;
        this.id = tabShop.id;
        this.name = tabShop.name;

        if (tabShop.itemShops != null) {
            for (ItemShop itemShop : tabShop.itemShops) {
                if (itemShop == null || itemShop.temp == null) {
                    continue;
                }
                if (itemShop.temp.gender == player.gender || itemShop.temp.gender > 2) {
                    boolean shouldAdd = true;
                    if (player.BoughtSkill != null) {
                        for (Integer i : player.BoughtSkill) {//check xem co ki nang chua
                            if (i != null && itemShop.temp.id == i) {
                                shouldAdd = false;
                                break;
                            }
                        }
                    }
                    if (shouldAdd) {

                        this.itemShops.add(new ItemShop(itemShop));
                    }
                }
            }
        }
    }
}
