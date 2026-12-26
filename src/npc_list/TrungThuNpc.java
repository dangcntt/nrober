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

public class TrungThuNpc extends Npc {

    public TrungThuNpc(int mapId, int status, int cx, int cy, int tempId, int avartar) {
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
                    "Chúc mừng Tết Trung Thu!\nĐiểm Đua Top hiện tại: " + player.point_sukien + " điểm\nNgươi muốn đổi quà gì nào?",
                    "Đổi Hộp bánh\nTT đặc biệt",
                    "Đổi\nLồng đèn",
                    "Đổi\nĐuôi khỉ",
                    "Đổi\nQuà VIP",
                    "Đổi 10 Lồng\nđèn treo",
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
                exchangeSpecialCakeBox(player);
                break;
            case 1:
                exchangeLantern(player);
                break;
            case 2:
                exchangeMonkeyTail(player);
                break;
            case 3:
                exchangeVipGift(player);
                break;
            case 4:
                exchangeHangingLantern(player);
                break;
            default:
                break;
        }
    }

    private void exchangeHangingLantern(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item longDen = InventoryService.gI().findItemBag(player, 1311);
            if (longDen == null || longDen.quantity < 10) {
                Service.gI().sendThongBao(player, "Cần 10 Lồng đèn treo để đổi 1 Capsule Trung Thu!");
                return;
            }
            Item capsule = ItemService.gI().createNewItem((short) 737, 1);
            if (!InventoryService.gI().addItemBag(player, capsule)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, longDen, 10);
            player.point_sukien += 2;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Bạn nhận được 1 Capsule Trung Thu (+2 điểm Đua Top)!");
    }

    private void exchangeSpecialCakeBox(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item gaQuay = InventoryService.gI().findItemBag(player, 890);
            Item thapCam = InventoryService.gI().findItemBag(player, 891);
            Item hatSen = InventoryService.gI().findItemBag(player, 1313);
            if (gaQuay == null || gaQuay.quantity < 5
                    || thapCam == null || thapCam.quantity < 5
                    || hatSen == null || hatSen.quantity < 5) {
                Service.gI().sendThongBao(player, "Cần 5 Bánh TT Gà quay, 5 Bánh TT thập cẩm và 5 Bánh TT Hạt sen!");
                return;
            }
            Item box = ItemService.gI().createNewItem((short) 1701);
            box.quantity = 1;
            if (!InventoryService.gI().addItemBag(player, box)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, gaQuay, 5);
            InventoryService.gI().subQuantityItemsBag(player, thapCam, 5);
            InventoryService.gI().subQuantityItemsBag(player, hatSen, 5);
            player.point_sukien += 5;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Bạn nhận được 1 Hộp bánh Trung Thu đặc biệt (+5 điểm Đua Top)!");
    }

    private void exchangeLantern(Player player) {
        String lanternName;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item gaQuay = InventoryService.gI().findItemBag(player, 890);
            Item thapCam = InventoryService.gI().findItemBag(player, 891);
            if (gaQuay == null || gaQuay.quantity < 2 || thapCam == null || thapCam.quantity < 2) {
                Service.gI().sendThongBao(player, "Cần 2 Bánh TT Gà quay và 2 Bánh TT thập cẩm!");
                return;
            }
            int lanternId = Util.nextInt(467, 471);
            Item lantern = ItemService.gI().createNewItem((short) lanternId);
            lantern.itemOptions.add(new Item.ItemOption(50, Util.nextInt(5, 10)));
            lantern.itemOptions.add(new Item.ItemOption(77, Util.nextInt(5, 12)));
            lantern.itemOptions.add(new Item.ItemOption(103, Util.nextInt(5, 12)));
            if (Util.isTrue(90, 100)) {
                lantern.itemOptions.add(new Item.ItemOption(93, 7));
            }
            lanternName = lantern.template.name;
            if (!InventoryService.gI().addItemBag(player, lantern)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, gaQuay, 2);
            InventoryService.gI().subQuantityItemsBag(player, thapCam, 2);
            player.point_sukien += 2;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Bạn nhận được " + lanternName + " (+2 điểm Đua Top)!");
    }

    private void exchangeMonkeyTail(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item duoiKhi = InventoryService.gI().findItemBag(player, 1045);
            if (duoiKhi == null || duoiKhi.quantity < 10) {
                Service.gI().sendThongBao(player, "Cần 10 Đuôi khỉ để đổi Capsule Trung Thu!");
                return;
            }
            Item capsule = ItemService.gI().createNewItem((short) 737);
            capsule.quantity = 1;
            if (!InventoryService.gI().addItemBag(player, capsule)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, duoiKhi, 10);
            player.point_sukien += 2;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Bạn nhận được 1 Capsule Trung Thu (+2 điểm Đua Top)!");
    }

    private void exchangeVipGift(Player player) {
        String rewardName;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item box = InventoryService.gI().findItemBag(player, 1701);
            if (box == null || box.quantity < 3) {
                Service.gI().sendThongBao(player, "Cần 3 Hộp bánh Trung Thu đặc biệt để đổi Quà VIP!");
                return;
            }
            int[] vipPool = {1697, 1700, 1025, 1188, 1202};
            int rewardId = vipPool[Util.nextInt(0, vipPool.length - 1)];
            Item reward = ItemService.gI().createNewItem((short) rewardId);
            if (rewardId == 1697 || rewardId == 1700) {
                reward.itemOptions.add(new Item.ItemOption(50, Util.nextInt(20, 28)));
                reward.itemOptions.add(new Item.ItemOption(77, Util.nextInt(20, 28)));
                reward.itemOptions.add(new Item.ItemOption(103, Util.nextInt(20, 28)));
                reward.itemOptions.add(new Item.ItemOption(14, Util.nextInt(5, 12)));
            } else {
                reward.itemOptions.add(new Item.ItemOption(50, Util.nextInt(10, 16)));
                reward.itemOptions.add(new Item.ItemOption(77, Util.nextInt(10, 16)));
                reward.itemOptions.add(new Item.ItemOption(103, Util.nextInt(10, 16)));
            }
            if (Util.isTrue(85, 100)) {
                reward.itemOptions.add(new Item.ItemOption(93, Util.nextInt(15, 30)));
            }
            rewardName = reward.template.name;
            if (!InventoryService.gI().addItemBag(player, reward)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, box, 3);
            player.point_sukien += 15;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Chúc mừng! Bạn nhận được " + rewardName + " (+15 điểm Đua Top)!");
    }
}
