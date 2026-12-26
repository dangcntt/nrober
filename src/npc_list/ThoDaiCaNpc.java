package npc_list;

import consts.ConstNpc;
import item.Item;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Util;

public class ThoDaiCaNpc extends Npc {

    public ThoDaiCaNpc(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (!event.EventManager.TRUNG_THU) {
                Service.gI().sendThongBao(player, "Sự kiện Trung Thu hiện đang tạm đóng!");
                return;
            }
            createOtherMenu(player, ConstNpc.BASE_MENU,
                    "Ta là Thỏ Đại Ca! Ngươi mang củ cà rốt đến đổi quà cho ta chứ?",
                    "Đổi\n10 Củ cà rốt",
                    "Đổi Thỏ\nlấy Hộp bánh",
                    "Đóng");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player) || !player.idMark.isBaseMenu()) {
            return;
        }
        if (!event.EventManager.TRUNG_THU) {
            Service.gI().sendThongBao(player, "Sự kiện Trung Thu hiện đang tạm đóng!");
            return;
        }
        switch (select) {
            case 0:
                exchangeCarrots(player);
                break;
            case 1:
                exchangeRabbits(player);
                break;
            default:
                break;
        }
    }

    private void exchangeCarrots(Player player) {
        int rewardQty;
        String rewardName;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item caRot = InventoryService.gI().findItemBag(player, 462);
            if (caRot == null || caRot.quantity < 10) {
                Service.gI().sendThongBao(player, "Cần 10 Củ cà rốt để đổi quà tại Thỏ Đại Ca!");
                return;
            }
            int[] pool = {890, 891, 1313, 737, 892, 893, Util.nextInt(467, 471)};
            int rewardId = pool[Util.nextInt(0, pool.length - 1)];
            Item reward = ItemService.gI().createNewItem((short) rewardId);
            if (rewardId == 890 || rewardId == 891 || rewardId == 1313) {
                reward.quantity = 2;
            } else if (rewardId >= 467 && rewardId <= 471) {
                reward.itemOptions.add(new Item.ItemOption(50, Util.nextInt(5, 8)));
                reward.itemOptions.add(new Item.ItemOption(77, Util.nextInt(5, 10)));
                reward.itemOptions.add(new Item.ItemOption(103, Util.nextInt(5, 10)));
                reward.itemOptions.add(new Item.ItemOption(93, 7));
            } else {
                reward.quantity = 1;
            }
            rewardQty = reward.quantity;
            rewardName = reward.template.name;
            if (!InventoryService.gI().addItemBag(player, reward)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, caRot, 10);
            player.point_sukien += 2;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Bạn nhận được " + rewardQty + " " + rewardName + " (+2 điểm Đua Top)!");
    }

    private void exchangeRabbits(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item thoXam = InventoryService.gI().findItemBag(player, 892);
            Item thoTrang = InventoryService.gI().findItemBag(player, 893);
            if (thoXam == null || thoXam.quantity < 1 || thoTrang == null || thoTrang.quantity < 1) {
                Service.gI().sendThongBao(player, "Cần 1 Thỏ xám và 1 Thỏ trắng!");
                return;
            }
            Item box = ItemService.gI().createNewItem((short) 1701);
            box.quantity = 1;
            if (!InventoryService.gI().addItemBag(player, box)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, thoXam, 1);
            InventoryService.gI().subQuantityItemsBag(player, thoTrang, 1);
            player.point_sukien += 5;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Bạn nhận được 1 Hộp bánh Trung Thu đặc biệt (+5 điểm Đua Top)!");
    }
}
