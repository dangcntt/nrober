package services_func;

import item.Item;
import player.Player;
import services.ItemService;
import shop.ShopService;

/**
 *
 * @author By beardev
 * 
 */

public class BuyBackService {

    private static final byte MAX_ITEM_IN_BOX = 10;

    private static BuyBackService i;

    public static BuyBackService gI() {
        if (i == null) {
            i = new BuyBackService();
        }
        return i;
    }

    public void addItem(Player player, Item item) {
        if (player == null || item == null) {
            return;
        }
        synchronized (player.inventory) {
            if (player.inventory.itemsDaBan.size() + 1 > MAX_ITEM_IN_BOX) {
                player.inventory.itemsDaBan.remove(0);
            }
            Item itemmua = ItemService.gI().copyItem(item);
            player.inventory.itemsDaBan.add(itemmua);
        }
        if (player.idMark != null && "ITEMS_DABAN".equals(player.idMark.getTagNameShop())) {
            ShopService.gI().opendShop(player, "ITEMS_DABAN", true);
        }
    }
}
