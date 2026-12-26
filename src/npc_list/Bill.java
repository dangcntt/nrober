package npc_list;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import consts.ConstNpc;
import item.Item;
import npc.Npc;
import player.Player;
import services.InventoryService;
import map.service.NpcService;
import services.TaskService;
import map.service.ChangeMapService;
import services.ItemService;
import services.PlayerService;
import services.Service;
import shop.ShopService;

/**
 *
 * @author By beardev
 *
 */
public class Bill extends Npc {

    public Bill(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            TaskService.gI().checkDoneTaskTalkNpc(player, this);
            player.idMark.setIndexMenu(ConstNpc.BASE_MENU);

            if (mapId == 154) {
                createOtherMenu(player, ConstNpc.BASE_MENU,
                        "...",
                        "Về\nthánh địa\nKaio", "Từ chối");
            } else if (event.EventManager.VU_LAN_FOOD_EVENT) {
                createOtherMenu(player, ConstNpc.BASE_MENU,
                        "Chưa tới giờ thi đấu, xem hướng dẫn để biết thêm chi tiết",
                        "Nói\nchuyện", "Hướng\ndẫn\nthêm", "Đổi thức ăn\nlấy phiếu ăn", "Đổi phiếu ăn\nlấy quà", "Từ chối");
            } else {
                createOtherMenu(player, ConstNpc.BASE_MENU,
                        "Chưa tới giờ thi đấu, xem hướng dẫn để biết thêm chi tiết",
                        "Nói\nchuyện", "Hướng\ndẫn\nthêm", "Từ chối");
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player)) {
            return;
        }

        switch (mapId) {
            case 48 -> {
                switch (player.idMark.getIndexMenu()) {
                    case ConstNpc.BASE_MENU -> {
                        switch (select) {
                            case 0 -> {
                                if (InventoryService.gI().canOpenBillShop(player)) {
                                    createOtherMenu(player, 2,
                                            "Đói bụng quá... ngươi mang cho ta 99 phần đồ ăn\n"
                                            + "ta sẽ cho một món đồ Hủy Diệt.\n"
                                            + "Nếu tâm trạng ta vui ngươi có thể nhận trang bị tăng đến 15%",
                                            "OK", "Từ chối");
                                } else {
                                    createOtherMenu(player, 101,
                                            "Ngươi trang bị đủ bộ 5 món trang bị Thần\n"
                                            + "và mang 99 phần đồ ăn tới đây...\n"
                                            + "rồi ta nói chuyện tiếp.",
                                            "OK");
                                }
                            }
                            case 1 ->
                                NpcService.gI().createTutorial(player, tempId, this.avartar, ConstNpc.HUONG_DAN_BILL);
                            case 2 -> {
                                if (!event.EventManager.VU_LAN_FOOD_EVENT) {
                                    return;
                                }
                                createOtherMenu(player, 10, "Ngươi có muốn đổi thức ăn thành phiếu ăn nhanh không?",
                                        "Đồng ý",
                                        "Từ chối");
                                player.idMark.setIndexMenu(10);
                            }
                            case 3 -> {
                                if (!event.EventManager.VU_LAN_FOOD_EVENT) {
                                    return;
                                }
                                ShopService.gI().opendShop(player, "SHOP_SU_KIEN_VL", true);
                            }
                        }
                    }
                    case 2 -> {
                        if (select == 0 && InventoryService.gI().canOpenBillShop(player)) {
                            ShopService.gI().opendShop(player, "BILL", true);
                        }
                    }
                    case 10 -> {
                        if (select == 0) {
                            if (!event.EventManager.VU_LAN_FOOD_EVENT) {
                                Service.gI().sendThongBao(player, "Sự kiện Vu Lan / Thức ăn Thần hiện đang tạm đóng!");
                                return;
                            }
                            doiNhanhItem(player);
                        }
                    }
                }
            }

            case 154 -> {
                if (select == 0) {
                    ChangeMapService.gI().changeMap(player, 50, -1, 318, 336);
                }
            }
        }
    }

    private void doiNhanhItem(Player player) {
        int[] itemIds = {1798, 1799, 1800, 1801, 1802};
        int total1805 = 0;
        synchronized (player.inventory) {
            List<Item> pendingSubItems = new ArrayList<>();
            List<Integer> pendingSubCounts = new ArrayList<>();

            for (int id : itemIds) {
                int count = 0;
                List<Item> itemsToSubtract = new ArrayList<>();

                for (Item item : player.inventory.itemsBag) {
                    if (item != null && item.template != null && item.template.id == id) {
                        count += item.quantity;
                        itemsToSubtract.add(item);
                    }
                }

                int soLanDoi = count / 99;
                int soLuongTru = soLanDoi * 99;

                if (soLanDoi > 0) {
                    total1805 += soLanDoi;
                    int remaining = soLuongTru;
                    for (Item item : itemsToSubtract) {
                        if (remaining <= 0) {
                            break;
                        }
                        int toSub = Math.min(remaining, item.quantity);
                        pendingSubItems.add(item);
                        pendingSubCounts.add(toSub);
                        remaining -= toSub;
                    }
                }
            }

            if (total1805 <= 0) {
                Service.gI().sendThongBao(player, "Bạn không có đủ 99 phần của bất kỳ vật phẩm nào để đổi.");
                return;
            }
            List<Item> backup = new ArrayList<>(player.inventory.itemsBag.size());
            for (Item it : player.inventory.itemsBag) {
                backup.add(it != null && it.isNotNullItem() ? ItemService.gI().copyItem(it) : it);
            }
            Item item1805 = ItemService.gI().createNewItem((short) 1805);
            item1805.quantity = total1805;
            if (!InventoryService.gI().addItemBag(player, item1805)) {
                player.inventory.itemsBag.clear();
                player.inventory.itemsBag.addAll(backup);
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                return;
            }
            for (int i = 0; i < pendingSubItems.size(); i++) {
                InventoryService.gI().subQuantityItemsBag(player, pendingSubItems.get(i), pendingSubCounts.get(i));
            }
            player.point_sukien += total1805 * 2;
            server.Manager.isTopSukienChanged = true;
        }

        PlayerService.gI().sendInfoHpMpMoney(player);
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Bạn đã đổi thành công " + total1805 + " x Phiếu ăn (+" + (total1805 * 2) + " điểm Đua Top)!");
    }

}
