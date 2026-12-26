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
 * NPC Sứ Giả Sự Kiện (tempId = 75, Thỏ Đỏ ChiChi — an toàn < 85 không cần build lại Client).
 * Tự động đổi menu theo sự kiện đang bật: HALLOWEEN, INTERNATIONAL_WOMANS_DAY (8/3 & 20/10), VALENTINE_EVENT.
 */
public class SuKienTongHopNpc extends Npc {

    public SuKienTongHopNpc(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (EventManager.HALLOWEEN) {
            createOtherMenu(player, ConstNpc.BASE_MENU,
                    "Lễ hội Halloween ma quái!\nĐiểm Đua Top của bạn: " + player.point_sukien + " điểm",
                    "Đổi Capsule\nHalloween (818)",
                    "Đổi Hòm\nHalloween VIP (1116)",
                    "Xem Điểm\nĐua Top",
                    "Đóng");
        } else if (EventManager.INTERNATIONAL_WOMANS_DAY) {
            createOtherMenu(player, ConstNpc.BASE_MENU,
                    "Chào mừng lễ 8/3 & 20/10!\nĐiểm Đua Top của bạn: " + player.point_sukien + " điểm",
                    "Ghép Chậu Hoa\nHồng Xanh (1099)",
                    "Đổi 5 Lời\nChúc (1101)",
                    "Đổi 3 Lời Chúc\nVIP (1102)",
                    "Xem Điểm\nĐua Top",
                    "Đóng");
        } else if (EventManager.VALENTINE_EVENT) {
            createOtherMenu(player, ConstNpc.BASE_MENU,
                    "Lễ Tình Nhân Valentine ngọt ngào!\nĐiểm Đua Top của bạn: " + player.point_sukien + " điểm",
                    "Mua Nơ\nTrang Trí (5M)",
                    "Gói Hộp Đựng\nQuà (1506)",
                    "Gói Hộp Quà\nNhẹ Nhàng (1510)",
                    "Gói Hộp Quà\nChỉn Chu (1511)",
                    "Xem Điểm\nĐua Top",
                    "Đóng");
        } else {
            Service.gI().sendThongBao(player, "Hiện không có sự kiện Halloween / 8-3 / Valentine đang diễn ra!");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player) || !player.idMark.isBaseMenu()) {
            return;
        }
        if (EventManager.HALLOWEEN) {
            switch (select) {
                case 0 -> exchangeHalloweenCapsule(player);
                case 1 -> exchangeHalloweenVipBox(player);
                case 2 -> Service.gI().sendThongBao(player, "Điểm Đua Top Halloween của bạn: " + player.point_sukien + " điểm!");
                default -> { }
            }
        } else if (EventManager.INTERNATIONAL_WOMANS_DAY) {
            switch (select) {
                case 0 -> craftBlueRosePot(player);
                case 1 -> exchangeWish(player, false);
                case 2 -> exchangeWish(player, true);
                case 3 -> Service.gI().sendThongBao(player, "Điểm Đua Top 8/3 & 20/10 của bạn: " + player.point_sukien + " điểm!");
                default -> { }
            }
        } else if (EventManager.VALENTINE_EVENT) {
            switch (select) {
                case 0 -> buyRibbon(player);
                case 1 -> craftValentineBox(player);
                case 2 -> craftValentineGift(player, false);
                case 3 -> craftValentineGift(player, true);
                case 4 -> Service.gI().sendThongBao(player, "Điểm Đua Top Valentine của bạn: " + player.point_sukien + " điểm!");
                default -> { }
            }
        }
    }

    // ==================== HALLOWEEN ====================
    private void exchangeHalloweenCapsule(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item biNgo = InventoryService.gI().findItemBag(player, 585);
            Item keoMat = InventoryService.gI().findItemBag(player, 899);
            Item keoTay = InventoryService.gI().findItemBag(player, 901);
            Item keoBi = InventoryService.gI().findItemBag(player, 1357);
            if (biNgo == null || biNgo.quantity < 5
                    || keoMat == null || keoMat.quantity < 5
                    || keoTay == null || keoTay.quantity < 5
                    || keoBi == null || keoBi.quantity < 5) {
                Service.gI().sendThongBao(player, "Cần 5 Bí ngô, 5 Kẹo một mắt, 5 Kẹo bàn tay và 5 Kẹo bí ngô!");
                return;
            }
            Item cap = ItemService.gI().createNewItem((short) 818, 1);
            if (!InventoryService.gI().addItemBag(player, cap)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, biNgo, 5);
            InventoryService.gI().subQuantityItemsBag(player, keoMat, 5);
            InventoryService.gI().subQuantityItemsBag(player, keoTay, 5);
            InventoryService.gI().subQuantityItemsBag(player, keoBi, 5);
            player.point_sukien += 3;
            Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Nhận 1 Capsule Halloween (+3 điểm Đua Top)!");
    }

    private void exchangeHalloweenVipBox(Player player) {
        long cost = 10_000_000L;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item cap = InventoryService.gI().findItemBag(player, 818);
            if (cap == null || cap.quantity < 3) {
                Service.gI().sendThongBao(player, "Cần 3 Capsule Halloween để đổi Hòm Halloween VIP!");
                return;
            }
            if (player.inventory.gold < cost) {
                Service.gI().sendThongBao(player, "Cần 10.000.000 vàng để đổi Hòm Halloween VIP!");
                return;
            }
            Item box = ItemService.gI().createNewItem((short) 1116, 1);
            if (!InventoryService.gI().addItemBag(player, box)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, cap, 3);
            player.inventory.gold -= cost;
            player.point_sukien += 10;
            Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        Service.gI().sendThongBao(player, "Nhận 1 Hòm Halloween VIP (+10 điểm Đua Top)!");
    }

    // ==================== 8/3 & 20/10 ====================
    private void craftBlueRosePot(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item dat = InventoryService.gI().findItemBag(player, 1093);
            Item phan = InventoryService.gI().findItemBag(player, 1094);
            Item hat = InventoryService.gI().findItemBag(player, 1095);
            Item thuoc = InventoryService.gI().findItemBag(player, 1096);
            Item chau = InventoryService.gI().findItemBag(player, 1097);
            if (dat == null || dat.quantity < 3
                    || phan == null || phan.quantity < 3
                    || hat == null || hat.quantity < 3
                    || thuoc == null || thuoc.quantity < 3
                    || chau == null || chau.quantity < 1) {
                Service.gI().sendThongBao(player, "Cần: 3 Đất trồng, 3 Phân bón, 3 Hạt mầm, 3 Thuốc tăng trưởng, 1 Chậu sứ!");
                return;
            }
            Item pot = ItemService.gI().createNewItem((short) 1099, 1);
            if (!InventoryService.gI().addItemBag(player, pot)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, dat, 3);
            InventoryService.gI().subQuantityItemsBag(player, phan, 3);
            InventoryService.gI().subQuantityItemsBag(player, hat, 3);
            InventoryService.gI().subQuantityItemsBag(player, thuoc, 3);
            InventoryService.gI().subQuantityItemsBag(player, chau, 1);
            player.point_sukien += 3;
            Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Trồng thành công 1 Chậu hoa hồng xanh (+3 điểm Đua Top)!");
    }

    private void exchangeWish(Player player, boolean vip) {
        int itemId = vip ? 1102 : 1101;
        int need = vip ? 3 : 5;
        int pts = vip ? 8 : 3;
        int rewardQty;
        String rewardName;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item wish = InventoryService.gI().findItemBag(player, itemId);
            if (wish == null || wish.quantity < need) {
                Service.gI().sendThongBao(player, "Cần " + need + " " + (vip ? "Lời chúc VIP" : "Lời chúc") + " để đổi quà!");
                return;
            }
            Item rw;
            if (vip) {
                int[] pool = {457, 1150, 1151, 1152, 1153, 1099};
                int rid = pool[Util.nextInt(0, pool.length - 1)];
                rw = ItemService.gI().createNewItem((short) rid, rid == 457 ? Util.nextInt(2, 5) : 1);
            } else {
                int[] pool = {457, 381, 382, 383, 384};
                int rid = pool[Util.nextInt(0, pool.length - 1)];
                rw = ItemService.gI().createNewItem((short) rid, rid == 457 ? Util.nextInt(1, 2) : Util.nextInt(1, 3));
            }
            rewardQty = rw.quantity;
            rewardName = rw.template.name;
            if (!InventoryService.gI().addItemBag(player, rw)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, wish, need);
            player.point_sukien += pts;
            Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Nhận " + rewardQty + " " + rewardName + " (+" + pts + " điểm Đua Top)!");
    }

    // ==================== VALENTINE ====================
    private void buyRibbon(Player player) {
        long cost = 5_000_000L;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            if (player.inventory.gold < cost) {
                Service.gI().sendThongBao(player, "Cần 5.000.000 vàng để mua 1 Nơ trang trí!");
                return;
            }
            Item ribbon = ItemService.gI().createNewItem((short) 1509, 1);
            if (!InventoryService.gI().addItemBag(player, ribbon)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            player.inventory.gold -= cost;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        Service.gI().sendThongBao(player, "Đã mua 1 Nơ trang trí!");
    }

    private void craftValentineBox(Player player) {
        long cost = 2_000_000L;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item gm = InventoryService.gI().findItemBag(player, 1505);
            if (gm == null || gm.quantity < 99) {
                Service.gI().sendThongBao(player, "Cần 99 Giấy màu để gói Hộp đựng quà!");
                return;
            }
            if (player.inventory.gold < cost) {
                Service.gI().sendThongBao(player, "Cần 2.000.000 vàng để gói Hộp đựng quà!");
                return;
            }
            Item box = ItemService.gI().createNewItem((short) 1506, 1);
            if (!InventoryService.gI().addItemBag(player, box)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, gm, 99);
            player.inventory.gold -= cost;
            player.point_sukien += 1;
            Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        Service.gI().sendThongBao(player, "Gói thành công 1 Hộp đựng quà (+1 điểm Đua Top)!");
    }

    private void craftValentineGift(Player player, boolean fancy) {
        int pts = fancy ? 4 : 2;
        String giftName;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item hop = InventoryService.gI().findItemBag(player, 1506);
            Item socola = InventoryService.gI().findItemBag(player, 1507);
            Item hoa = InventoryService.gI().findItemBag(player, 1508);
            Item no = InventoryService.gI().findItemBag(player, 1509);
            if (hop == null || hop.quantity < 1 || socola == null || socola.quantity < 5 || hoa == null || hoa.quantity < 30) {
                Service.gI().sendThongBao(player, "Cần: 1 Hộp đựng quà, 5 Socola trái tim, 30 Hoa hồng giấy!");
                return;
            }
            if (fancy && (no == null || no.quantity < 1)) {
                Service.gI().sendThongBao(player, "Gói Hộp quà chỉn chu cần thêm 1 Nơ trang trí!");
                return;
            }
            short rewardId = (short) (fancy ? 1511 : 1510);
            Item gift = ItemService.gI().createNewItem(rewardId, 1);
            giftName = gift.template.name;
            if (!InventoryService.gI().addItemBag(player, gift)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, hop, 1);
            InventoryService.gI().subQuantityItemsBag(player, socola, 5);
            InventoryService.gI().subQuantityItemsBag(player, hoa, 30);
            if (fancy) {
                InventoryService.gI().subQuantityItemsBag(player, no, 1);
            }
            player.point_sukien += pts;
            Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Gói thành công 1 " + giftName + " (+" + pts + " điểm Đua Top)!");
    }
}
