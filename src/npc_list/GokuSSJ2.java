package npc_list;

import consts.ConstNpc;
import item.Item;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;

/**
 *
 * @author By beardev
 * 
 */

public class GokuSSJ2 extends Npc {

    public GokuSSJ2(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            this.createOtherMenu(player, ConstNpc.BASE_MENU, "Hãy cố gắng luyện tập\nThu thập 9.999 bí kíp để đổi trang phục Yardrat nhé!",
                    "Nhận\nthưởng", "OK");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player) && player.idMark.isBaseMenu()) {
            if (select == 0) {
                boolean claimed = false;
                String failMsg = null;
                synchronized (player.inventory) {
                    int soluong = InventoryService.gI().getParam(player, 31, 590);
                    if (soluong >= 9999) {
                        if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                            failMsg = "Hành trang cần ít nhất 1 ô trống!";
                        } else {
                            Item yardart = ItemService.gI().createNewItem((short) (player.gender + 592));
                            yardart.itemOptions.add(new Item.ItemOption(47, 400));
                            yardart.itemOptions.add(new Item.ItemOption(97, 10));
                            yardart.itemOptions.add(new Item.ItemOption(14, 10));
                            if (!InventoryService.gI().addItemBag(player, yardart)) {
                                failMsg = "Không thể thêm vật phẩm vào hành trang!";
                            } else {
                                InventoryService.gI().subParamItemsBag(player, 590, 31, 9999);
                                claimed = true;
                            }
                        }
                    } else {
                        failMsg = "Bạn còn thiếu " + (9999 - soluong) + " bí kíp nữa!";
                    }
                }
                if (claimed) {
                    InventoryService.gI().sendItemBags(player);
                    Service.gI().sendThongBao(player, "Bạn nhận được võ phục của người Yardrat");
                } else if (failMsg != null) {
                    Service.gI().sendThongBao(player, failMsg);
                }
            }
        }
    }
}
