package npc_list;

import consts.ConstNpc;
import event.EventManager;
import item.Item;
import npc.Npc;
import player.Player;
import server.Manager;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Util;

/**
 * NPC Đường Tăng (tempId = 49) phục vụ Sự Kiện Tết Nguyên Đán tại map 0 (Làng Aru) và map 5 (Đảo Kamê).
 * Trên map 78 (Lãnh địa Fize) giữ nguyên thoại mặc định.
 */
public class DuongTangEventNpc extends Npc {

    public DuongTangEventNpc(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (this.mapId != 0 && this.mapId != 5) {
            super.openBaseMenu(player);
            return;
        }
        if (!EventManager.LUNNAR_NEW_YEAR) {
            Service.gI().sendThongBao(player, "Sự kiện Tết Nguyên Đán hiện đang tạm đóng!");
            return;
        }
        createOtherMenu(player, ConstNpc.BASE_MENU,
                "Chúc mừng năm mới! An khang thịnh vượng!\nĐiểm Đua Top hiện tại: " + player.point_sukien + " điểm\nNgươi muốn đổi quà Tết nào?",
                "Đổi Hộp\nQuà Tết (397)",
                "Đổi Hộp Tết\nVIP (398)",
                "Đổi Pháo\nBông VIP (1576)",
                "Xem Điểm\nĐua Top",
                "Đóng");
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player) || !player.idMark.isBaseMenu()) {
            return;
        }
        if (this.mapId != 0 && this.mapId != 5) {
            return;
        }
        if (!EventManager.LUNNAR_NEW_YEAR) {
            Service.gI().sendThongBao(player, "Sự kiện Tết Nguyên Đán hiện đang tạm đóng!");
            return;
        }
        switch (select) {
            case 0 -> exchangeTetBox(player);
            case 1 -> exchangeTetVipBox(player);
            case 2 -> exchangeFireworkVip(player);
            case 3 -> Service.gI().sendThongBao(player, "Điểm Đua Top Sự Kiện Tết của bạn: " + player.point_sukien + " điểm!");
            default -> {
            }
        }
    }

    private void exchangeTetBox(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item thiep = InventoryService.gI().findItemBag(player, 399);
            Item banhTet = InventoryService.gI().findItemBag(player, 752);
            Item banhChung = InventoryService.gI().findItemBag(player, 753);
            if (thiep == null || thiep.quantity < 10
                    || banhTet == null || banhTet.quantity < 5
                    || banhChung == null || banhChung.quantity < 5) {
                Service.gI().sendThongBao(player, "Cần: 10 Thiệp chúc tết, 5 Bánh tét và 5 Bánh chưng!");
                return;
            }
            Item box = ItemService.gI().createNewItem((short) 397, 1);
            if (!InventoryService.gI().addItemBag(player, box)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, thiep, 10);
            InventoryService.gI().subQuantityItemsBag(player, banhTet, 5);
            InventoryService.gI().subQuantityItemsBag(player, banhChung, 5);
            player.point_sukien += 3;
            Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Chúc mừng năm mới! Nhận 1 Hộp quà Tết (+3 điểm Đua Top)!");
    }

    private void exchangeTetVipBox(Player player) {
        long cost = 10_000_000L;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item box = InventoryService.gI().findItemBag(player, 397);
            if (box == null || box.quantity < 3) {
                Service.gI().sendThongBao(player, "Cần 3 Hộp quà Tết để đổi Hộp quà Tết VIP!");
                return;
            }
            if (player.inventory.gold < cost) {
                Service.gI().sendThongBao(player, "Cần 10.000.000 vàng để đổi Hộp quà Tết VIP!");
                return;
            }
            Item vip = ItemService.gI().createNewItem((short) 398, 1);
            if (!InventoryService.gI().addItemBag(player, vip)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, box, 3);
            player.inventory.gold -= cost;
            player.point_sukien += 10;
            Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        Service.gI().sendThongBao(player, "Nhận 1 Hộp quà Tết VIP (+10 điểm Đua Top)!");
    }

    private void exchangeFireworkVip(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item phao = InventoryService.gI().findItemBag(player, 1575);
            if (phao == null || phao.quantity < 10) {
                Service.gI().sendThongBao(player, "Cần 10 Pháo bông để đổi 1 Pháo bông VIP!");
                return;
            }
            Item vipPhao = ItemService.gI().createNewItem((short) 1576, 1);
            if (!InventoryService.gI().addItemBag(player, vipPhao)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, phao, 10);
            player.point_sukien += 5;
            Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Nhận 1 Pháo bông VIP (+5 điểm Đua Top)!");
    }
}
