package npc_list;

import consts.ConstNpc;
import item.Item;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import shop.ShopService;
import utils.Util;

public class OngGiaNoelNpc extends Npc {

    public OngGiaNoelNpc(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (!event.EventManager.CHRISTMAS) {
                Service.gI().sendThongBao(player, "Sự kiện Giáng Sinh hiện đang tạm đóng!");
                return;
            }
            createOtherMenu(player, ConstNpc.BASE_MENU,
                    "Ho ho ho! Giáng Sinh an lành!\nĐiểm Đua Top hiện tại: " + player.point_sukien + " điểm\nCon muốn đổi quà gì từ Ông già Noel?",
                    "Làm\nNgười tuyết",
                    "Làm\nNgười tuyết\nbăng giá",
                    "Đổi quà\nGiáng sinh",
                    "Mua Tất vớ GS\n(10M vàng)",
                    "Đóng");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player) || !player.idMark.isBaseMenu()) {
            return;
        }
        if (!event.EventManager.CHRISTMAS) {
            Service.gI().sendThongBao(player, "Sự kiện Giáng Sinh hiện đang tạm đóng!");
            return;
        }
        switch (select) {
            case 0:
                craftSnowman(player);
                break;
            case 1:
                craftIceSnowman(player);
                break;
            case 2:
                exchangeNoelGift(player);
                break;
            case 3:
                buyChristmasSock(player);
                break;
            default:
                break;
        }
    }

    private void buyChristmasSock(Player player) {
        long cost = 10_000_000L;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            if (player.inventory.gold < cost) {
                Service.gI().sendThongBao(player, "Cần 10.000.000 vàng để mua Tất, vớ giáng sinh!");
                return;
            }
            Item sock = ItemService.gI().createNewItem((short) 649, 1);
            if (!InventoryService.gI().addItemBag(player, sock)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            player.inventory.gold -= cost;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        Service.gI().sendThongBao(player, "Con đã mua 1 Tất, vớ giáng sinh!");
    }

    private void craftSnowman(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item muiCaRot = InventoryService.gI().findItemBag(player, 1444);
            Item tangTuyet = InventoryService.gI().findItemBag(player, 1445);
            Item tayGo = InventoryService.gI().findItemBag(player, 1446);
            Item khanChoang = InventoryService.gI().findItemBag(player, 1447);
            if (muiCaRot == null || muiCaRot.quantity < 10
                    || tangTuyet == null || tangTuyet.quantity < 10
                    || tayGo == null || tayGo.quantity < 10
                    || khanChoang == null || khanChoang.quantity < 10) {
                Service.gI().sendThongBao(player, "Cần 10 Mũi cà rốt, 10 Tảng tuyết, 10 Tay gỗ và 10 Khăn choàng!");
                return;
            }
            Item snowman = ItemService.gI().createNewItem((short) 1448);
            snowman.quantity = 1;
            if (!InventoryService.gI().addItemBag(player, snowman)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, muiCaRot, 10);
            InventoryService.gI().subQuantityItemsBag(player, tangTuyet, 10);
            InventoryService.gI().subQuantityItemsBag(player, tayGo, 10);
            InventoryService.gI().subQuantityItemsBag(player, khanChoang, 10);
            player.point_sukien += 3;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Chúc mừng! Con đã làm thành công Người tuyết (+3 điểm Đua Top).");
    }

    private void craftIceSnowman(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item snowman = InventoryService.gI().findItemBag(player, 1448);
            Item tangTuyet = InventoryService.gI().findItemBag(player, 1445);
            Item tatVo = InventoryService.gI().findItemBag(player, 649);
            if (snowman == null || snowman.quantity < 1
                    || tangTuyet == null || tangTuyet.quantity < 10
                    || tatVo == null || tatVo.quantity < 5) {
                Service.gI().sendThongBao(player, "Cần 1 Người tuyết, 10 Tảng tuyết và 5 Tất, vớ giáng sinh!");
                return;
            }
            Item iceSnowman = ItemService.gI().createNewItem((short) 1449);
            iceSnowman.quantity = 1;
            if (!InventoryService.gI().addItemBag(player, iceSnowman)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, snowman, 1);
            InventoryService.gI().subQuantityItemsBag(player, tangTuyet, 10);
            InventoryService.gI().subQuantityItemsBag(player, tatVo, 5);
            player.point_sukien += 5;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Chúc mừng! Con đã làm thành công Người tuyết băng giá (+5 điểm Đua Top).");
    }

    private void exchangeNoelGift(Player player) {
        String rewardName;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item iceSnowman = InventoryService.gI().findItemBag(player, 1449);
            if (iceSnowman == null || iceSnowman.quantity < 1) {
                Service.gI().sendThongBao(player, "Cần 1 Người tuyết băng giá để đổi quà Giáng Sinh!");
                return;
            }
            int[] rewardPool = {1424, 1436, 1452, 1455, 1456, 1458, 1465, 1466, 648};
            int rewardId = rewardPool[Util.nextInt(0, rewardPool.length - 1)];
            Item reward = ItemService.gI().createNewItem((short) rewardId);
            if (rewardId == 648) {
                reward.quantity = 2;
            } else if (rewardId == 1424 || rewardId == 1436) {
                reward.itemOptions.add(new Item.ItemOption(50, Util.nextInt(18, 26)));
                reward.itemOptions.add(new Item.ItemOption(77, Util.nextInt(18, 26)));
                reward.itemOptions.add(new Item.ItemOption(103, Util.nextInt(18, 26)));
                reward.itemOptions.add(new Item.ItemOption(14, Util.nextInt(5, 10)));
                if (Util.isTrue(90, 100)) {
                    reward.itemOptions.add(new Item.ItemOption(93, Util.nextInt(7, 15)));
                }
            } else {
                reward.itemOptions.add(new Item.ItemOption(50, Util.nextInt(8, 15)));
                reward.itemOptions.add(new Item.ItemOption(77, Util.nextInt(8, 15)));
                reward.itemOptions.add(new Item.ItemOption(103, Util.nextInt(8, 15)));
                if (Util.isTrue(90, 100)) {
                    reward.itemOptions.add(new Item.ItemOption(93, Util.nextInt(3, 7)));
                }
            }
            rewardName = reward.template.name;
            if (!InventoryService.gI().addItemBag(player, reward)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, iceSnowman, 1);
            player.point_sukien += 10;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Ho ho ho! Con nhận được " + rewardName + " (+10 điểm Đua Top)!");
    }
}
