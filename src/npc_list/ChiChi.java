package npc_list;

import consts.ConstNpc;
import item.Item;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import npc.Npc;
import player.Player;
import services.InventoryService;
import server.Manager;
import services.Service;
import services_func.Input;
import shop.ShopService;

/**
 *
 * @author By beardev
 *
 */
public class ChiChi extends Npc {

    public ChiChi(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (this.mapId == 5 && event.EventManager.CHRISTMAS) {
                List<String> menu = new ArrayList<>(Arrays.asList(
                        "Top\nNgôi sao\nTinh Tú",
                        "Top\nHộp Diêm\nThống Nhất",
                        "Cửa hàng",
                        "Đóng"));
                createOtherMenu(player, ConstNpc.BASE_MENU,
                        "Bạn muốn hỏi chi?", menu.toArray(new String[0]));
                return;
            }
            List<String> menu = new ArrayList<>(Arrays.asList(
                    "Top\nHộp quà\nthiếu nhi\n2025",
                    "Top\nNước mía",
                    "Top\nKem trái cây",
                    "Cửa hàng",
                    "Đổi Hộp quà\nthiếu nhi\n(10 Mía+5M)",
                    "Đóng"));

            String[] menus = menu.toArray(new String[0]);

            createOtherMenu(player, ConstNpc.BASE_MENU,
                    "Bạn muốn hỏi chi?", menus);
        }

    }

    private void exchangeSummerBox(Player player) {
        if (!event.EventManager.SUMMER_EVENT) {
            Service.gI().sendThongBao(player, "Sự kiện Hè & Thiếu Nhi hiện đang tạm đóng!");
            return;
        }
        long cost = 5_000_000L;
        synchronized (player.inventory) {
            if (services.InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            item.Item khucMia = services.InventoryService.gI().findItemBag(player, 1612);
            if (khucMia == null || khucMia.quantity < 10) {
                Service.gI().sendThongBao(player, "Cần 10 Khúc mía để đổi Hộp quà thiếu nhi!");
                return;
            }
            if (player.inventory.gold < cost) {
                Service.gI().sendThongBao(player, "Cần 5.000.000 vàng để đổi Hộp quà thiếu nhi!");
                return;
            }
            item.Item box = services.ItemService.gI().createNewItem((short) 1608, 1);
            if (!services.InventoryService.gI().addItemBag(player, box)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            services.InventoryService.gI().subQuantityItemsBag(player, khucMia, 10);
            player.inventory.gold -= cost;
            player.point_sukien += 2;
            server.Manager.isTopSukienChanged = true;
        }
        services.InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        Service.gI().sendThongBao(player, "Nhận 1 Hộp quà thiếu nhi (+2 điểm Đua Top)!");
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (this.mapId == 5 && event.EventManager.CHRISTMAS) {
                if (player.idMark.isBaseMenu()) {
                    switch (select) {
                        case 0:
                            createOtherMenu(player, ConstNpc.PHAO_BONG_VIP,
                                    "Sự kiện đua Top Ngôi sao tinh tú nhận quà khủng\n"
                                    + "Kết thúc và trao giải sau: (1 ngày 12 giờ nữa)\n"
                                    + "Hạn chót nhận giải: (8 ngày nữa)\n"
                                    + "Đến gặp Chi Chi để nhận giải nhé\n"
                                    + "Chi tiết xem tại diễn đàn, fanpage.",
                                    "Top 100\nNgôi sao tinh tú",
                                    "Xem điểm",
                                    "Đóng");
                            break;
                        case 1:
                            createOtherMenu(player, ConstNpc.PHAO_BONG,
                                    "Sự kiện đua Top Hộp Diêm thống nhất nhận quà khủng\n"
                                    + "Kết thúc và trao giải sau: (1 ngày 12 giờ nữa)\n"
                                    + "Hạn chót nhận giải: (8 ngày nữa)\n"
                                    + "Đến gặp Chi Chi để nhận giải nhé\n"
                                    + "Chi tiết xem tại diễn đàn, fanpage.",
                                    "Top 100\nHộp Diêm\nthống nhất",
                                    "Xem điểm",
                                    "Đóng");
                            break;
                        case 2:
                            ShopService.gI().opendShop(player, "SHOP_CHI_CHI", false);
                            break;
                    }
                } else if (player.idMark.getIndexMenu() == ConstNpc.PHAO_BONG_VIP) {
                    switch (select) {
                        case 0:
                            Service.gI().showListTop(player, Manager.Topsukien1);
                            break;
                        case 1:
                            Service.gI().sendThongBao(player, "Bạn có " + player.point_sukien1 + " điểm Ngôi sao tinh tú.");
                            break;
                    }
                } else if (player.idMark.getIndexMenu() == ConstNpc.PHAO_BONG) {
                    switch (select) {
                        case 0:
                            Service.gI().showListTop(player, Manager.Topsukien);
                            break;
                        case 1:
                            Service.gI().sendThongBao(player, "Bạn có " + player.point_sukien + " điểm Hộp Diêm thống nhất.");
                            break;
                    }
                }
                return;
            }
            if (this.mapId == 5) {
                if (player.idMark.isBaseMenu()) {
                    switch (select) {
                        case 3:
                            ShopService.gI().opendShop(player, "SHOP_CHI_CHI", false);
                            break;
                        case 4:
                            exchangeSummerBox(player);
                            break;
                        case 0:
                            createOtherMenu(player, ConstNpc.PHAO_BONG_VIP,
                                    "Sự kiện đua top Hộp quà thiếu nhi nhận quà khủng\n Kết thúc và trao giải sau (....)\nHạn chót nhận giải: (15 ngày nữa)\nĐến gặp ChiChi để nhận giải nhé\nChi tiết xem tại diễn đàn, Fanpage",
                                    "Top 100\nHộp quà\nthiếu nhi\n2025",
                                    "Xem điểm",
                                    "Đóng");
                            break;
                        case 1:
                            createOtherMenu(player, ConstNpc.PHAO_BONG,
                                    "Sự kiện đua top Nước mía nhận quà khủng\n Kết thúc và trao giải sau (....)\nHạn chót nhận giải: (15 ngày nữa)\nĐến gặp ChiChi để nhận giải nhé\nChi tiết xem tại diễn đàn, Fanpage",
                                    "Top 100\nNước mía",
                                    "Xem điểm",
                                    "Đóng");
                            break;
                        case 2:
                            createOtherMenu(player, ConstNpc.GOKU_DAY,
                                    "Sự kiện đua top Kem trái cây nhận quà khủng\n Kết thúc và trao giải sau (....)\nHạn chót nhận giải: (15 ngày nữa)\nĐến gặp ChiChi để nhận giải nhé\nChi tiết xem tại diễn đàn, Fanpage",
                                    "Top 100\nKem trái cây",
                                    "Xem điểm",
                                    "Đóng");
                            break;
                    }
                } else if (player.idMark.getIndexMenu() == ConstNpc.PHAO_BONG_VIP) {
                    switch (select) {
                        case 0:
                            Service.gI().showListTop(player, Manager.Topsukien);
                            break;
                        case 1:
                            Service.gI().sendThongBao(player, "Bạn có " + player.point_sukien + " điểm Hộp quà thiếu nhi.");
                            break;
                    }
                } else if (player.idMark.getIndexMenu() == ConstNpc.PHAO_BONG) {
                    switch (select) {
                        case 0:
                            Service.gI().showListTop(player, Manager.Topsukien1);
                            break;
                        case 1:
                            Service.gI().sendThongBao(player, "Bạn có " + player.point_sukien1 + " điểm Nước mía.");
                            break;
                    }
                } else if (player.idMark.getIndexMenu() == ConstNpc.GOKU_DAY) {
                    switch (select) {
                        case 0:
                            Service.gI().showListTop(player, Manager.Topsukien2);
                            break;
                        case 1:
                            Service.gI().sendThongBao(player, "Bạn có " + player.point_sukien2 + " điểm Kem trái cây.");
                            break;
                    }
                }
            }
        }
    }
}
