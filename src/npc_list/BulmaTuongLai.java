package npc_list;

import combine.CombineService;
import consts.ConstNpc;
import item.Item;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import services.TaskService;
import shop.ShopService;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class BulmaTuongLai extends Npc {

    public BulmaTuongLai(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (this.mapId == 104 || this.mapId == 5) {
                if (!TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
                    this.createOtherMenu(player, ConstNpc.BASE_MENU, "Chào bạn, bạn cần mua gì nào?", "Cửa hàng", "Đóng");
                }
            } else if (this.mapId == 102) {
                if (!TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
                    this.createOtherMenu(player, ConstNpc.BASE_MENU, "Chào bạn, bạn cần mua gì hay nâng cấp giáp?", "Cửa hàng", "Nâng cấp\nGiáp cấp 6", "Đóng");
                }
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (this.mapId == 104 || this.mapId == 5) {
                if (player.idMark.isBaseMenu()) {
                    if (select == 0) {
                        ShopService.gI().opendShop(player, "KARIN", true);
                    }
                }
            } else if (this.mapId == 102) {
                if (player.idMark.isBaseMenu()) {
                    switch (select) {
                        case 0 ->
                            ShopService.gI().opendShop(player, "BUNMA_FUTURE", true);
                        case 1 ->
                            CombineService.gI().openTabCombine(player, CombineService.NANG_GIAP_CAP_6);
                    }
                } else if (player.idMark.getIndexMenu() == ConstNpc.MENU_START_COMBINE) {
                    if (select == 0) {
                        CombineService.gI().startCombine(player);
                    }
                }
            }
        }
    }
}
