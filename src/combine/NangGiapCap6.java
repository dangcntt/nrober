package combine;

import consts.ConstNpc;
import item.Item;
import java.util.ArrayList;
import java.util.List;
import player.Player;
import player_system.Template.ItemTemplate;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Util;

public class NangGiapCap6 {

    private static final int GEM_NANG_CAP = 10000;
    private static final int RATIO_NANG_CAP = 50;
    private static final int GIAP_CAP_5_ID = 1869;
    private static final int GIAP_CAP_6_ID = 1904;
    private static final int SO_LUONG_GIAP = 3;

    private static boolean isItemInBag(Player player, Item target) {
        if (target == null) {
            return false;
        }
        for (Item item : player.inventory.itemsBag) {
            if (item == target) {
                return true;
            }
        }
        return false;
    }

    // Lấy danh sách giáp cấp 5 trong hành trang, ưu tiên món được chọn
    private static List<Item> getDanhSachGiap(Player player, Item giapChon) {
        List<Item> danhSach = new ArrayList<>();

        if (giapChon != null
                && giapChon.isNotNullItem()
                && giapChon.template.id == GIAP_CAP_5_ID
                && isItemInBag(player, giapChon)) {
            danhSach.add(giapChon);
        }

        for (Item item : player.inventory.itemsBag) {
            if (item != null
                    && item != giapChon
                    && item.isNotNullItem()
                    && item.template.id == GIAP_CAP_5_ID) {
                danhSach.add(item);
            }
        }

        return danhSach;
    }

    // Tổng số lượng giáp cấp 5 trong danh sách
    private static int getTongSoGiap(List<Item> danhSach) {
        int tong = 0;

        for (Item item : danhSach) {
            tong += item.quantity;
        }

        return tong;
    }

    // Trừ đủ 3 giáp cấp 5
    private static void truGiap(Player player, List<Item> danhSach) {
        int conThieu = SO_LUONG_GIAP;

        for (Item item : danhSach) {
            if (conThieu <= 0) {
                break;
            }

            int soLuongTru = Math.min(item.quantity, conThieu);

            InventoryService.gI().subQuantityItemsBag(
                    player, item, soLuongTru
            );

            conThieu -= soLuongTru;
        }
    }

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.isEmpty()) {
            return;
        }

        Item giapChon = player.combineNew.itemsCombine.get(0);

        if (giapChon == null
                || giapChon.template == null
                || giapChon.template.id != GIAP_CAP_5_ID) {
            CombineService.gI().BulmaTuonglai.createOtherMenu(
                    player,
                    ConstNpc.IGNORE_MENU,
                    "Cần chọn Giáp tập luyện cấp 5",
                    "Đóng"
            );
            return;
        }

        List<Item> danhSach = getDanhSachGiap(player, giapChon);

        if (getTongSoGiap(danhSach) < SO_LUONG_GIAP) {
            CombineService.gI().BulmaTuonglai.createOtherMenu(
                    player,
                    ConstNpc.IGNORE_MENU,
                    "Cần đủ 3 Giáp tập luyện cấp 5 trong hành trang",
                    "Đóng"
            );
            return;
        }

        if (InventoryService.gI().getCountEmptyBag(player) < 1) {
            CombineService.gI().BulmaTuonglai.createOtherMenu(
                    player,
                    ConstNpc.IGNORE_MENU,
                    "Hành trang cần ít nhất 1 ô trống",
                    "Đóng"
            );
            return;
        }

        player.combineNew.gemCombine = GEM_NANG_CAP;
        player.combineNew.ratioCombine = RATIO_NANG_CAP;

        String npcSay = "|2|Nâng cấp Giáp tập luyện từ cấp 5 lên cấp 6\n";
        npcSay += "|2|Tỉ lệ thành công: " + RATIO_NANG_CAP + "%\n";
        npcSay += "|2|Cần: 3 Giáp tập luyện cấp 5\n";
        npcSay += "|2|Cần: " + Util.numberToMoney(GEM_NANG_CAP) + " ngọc\n";
        npcSay += "|7|Thất bại mất 3 Giáp cấp 5 và 10.000 ngọc\n";

        if (player.inventory.getGem() < GEM_NANG_CAP) {
            npcSay += "|7|Còn thiếu "
                    + (GEM_NANG_CAP - player.inventory.getGem())
                    + " ngọc xanh\n";

            CombineService.gI().BulmaTuonglai.createOtherMenu(
                    player,
                    ConstNpc.IGNORE_MENU,
                    npcSay,
                    "Đóng"
            );
        } else {
            CombineService.gI().BulmaTuonglai.createOtherMenu(
                    player,
                    ConstNpc.MENU_START_COMBINE,
                    npcSay,
                    "Nâng cấp\n10.000 ngọc\n",
                    "Từ chối"
            );
        }
    }

    public static void nangGiapCap6(Player player) {
        if (player.combineNew.itemsCombine.isEmpty()) {
            Service.gI().sendThongBao(player, "Hãy chọn Giáp tập luyện cấp 5");
            return;
        }

        Item giapChon = player.combineNew.itemsCombine.get(0);

        if (giapChon == null
                || giapChon.template == null
                || giapChon.template.id != GIAP_CAP_5_ID) {
            Service.gI().sendThongBao(player, "Vật phẩm không hợp lệ");
            return;
        }

        if (InventoryService.gI().getCountEmptyBag(player) < 1) {
            Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống");
            return;
        }

        List<Item> danhSach = getDanhSachGiap(player, giapChon);

        if (getTongSoGiap(danhSach) < SO_LUONG_GIAP) {
            Service.gI().sendThongBao(
                    player,
                    "Không đủ 3 Giáp tập luyện cấp 5"
            );
            return;
        }

        if (player.inventory.getGem() < GEM_NANG_CAP) {
            Service.gI().sendThongBao(
                    player,
                    "Không đủ 10.000 ngọc để thực hiện"
            );
            return;
        }

        ItemTemplate newTemplate = ItemService.gI().getTemplate(GIAP_CAP_6_ID);

        if (newTemplate == null) {
            Service.gI().sendThongBao(
                    player,
                    "Không tìm thấy vật phẩm Giáp cấp 6"
            );
            return;
        }

        if (Util.isTrue(RATIO_NANG_CAP, 100)) {
            Item newItem = ItemService.gI().createNewItem((short) GIAP_CAP_6_ID, 1);
            if (newItem == null || newItem.template == null) {
                Service.gI().sendThongBao(player, "Không tìm thấy vật phẩm Giáp cấp 6");
                return;
            }
            newItem.itemOptions.clear();

            boolean anyConsumedBound = false;
            int remaining = SO_LUONG_GIAP;
            for (Item item : danhSach) {
                if (remaining <= 0) {
                    break;
                }
                int take = Math.min(item.quantity, remaining);
                if (take > 0 && item.isHaveOption(30)) {
                    anyConsumedBound = true;
                }
                remaining -= take;
            }

            // Sao chép chỉ số từ giáp được chọn
            for (Item.ItemOption option : giapChon.itemOptions) {
                if (option != null && option.optionTemplate != null) {
                    newItem.itemOptions.add(
                            new Item.ItemOption(
                                    option.optionTemplate.id,
                                    option.param
                            )
                    );
                }
            }

            if (anyConsumedBound && !newItem.isHaveOption(30)) {
                newItem.itemOptions.add(new Item.ItemOption(30, 0));
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống, đã hủy nâng cấp");
                return;
            }

            // Chỉ trừ ngọc và 3 giáp cấp 5 sau khi đã thêm thành công Giáp cấp 6
            player.inventory.subGem(GEM_NANG_CAP);
            truGiap(player, danhSach);

            CombineService.gI().sendEffectSuccessCombine(player);
        } else {
            // Thất bại: trừ ngọc và 3 giáp cấp 5
            player.inventory.subGem(GEM_NANG_CAP);
            truGiap(player, danhSach);

            CombineService.gI().sendEffectFailCombine(player);
        }

        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        CombineService.gI().reOpenItemCombine(player);
    }
}
