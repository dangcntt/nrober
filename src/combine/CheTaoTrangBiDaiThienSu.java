package combine;

import consts.ConstNpc;
import event.EventManager;
import item.Item;
import item.Item.ItemOption;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;

/**
 * Chế tạo 15 món Trang bị Đại Thiên Sứ (1940..1954) từ Trang bị Thiên Sứ (1048..1062)
 * + 999 Mảnh ĐTS cùng loại (1955..1959) + 10 Thỏi vàng (457).
 * Bật/tắt qua cờ live EventManager.FEATURE_DAI_THIEN_SU.
 */
public class CheTaoTrangBiDaiThienSu {

    private static final int REQUIRED_MANH = 999;
    private static final int REQUIRED_GOLD_BAR = 10;

    private static int resolveTargetDtsId(int thienSuId) {
        if (thienSuId >= 1048 && thienSuId <= 1062) {
            return 1940 + (thienSuId - 1048);
        }
        return -1;
    }

    private static int resolveRequiredManhId(int slotType) {
        if (slotType >= 0 && slotType <= 4) {
            return 1955 + slotType;
        }
        return -1;
    }

    public static void showInfoCombine(Player player) {
        if (!EventManager.FEATURE_DAI_THIEN_SU
                || (EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY && !player.isAdmin())) {
            CombineService.gI().whis.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Tính năng Trang bị Đại Thiên Sứ hiện đang tạm đóng.", "Đóng");
            return;
        }
        Item tsItem = null, manh = null, tv = null;
        for (Item it : player.combineNew.itemsCombine) {
            if (it == null || !it.isNotNullItem()) continue;
            int id = it.template.id;
            if (id >= 1048 && id <= 1062) tsItem = it;
            else if (id >= 1955 && id <= 1959) manh = it;
            else if (id == 457) tv = it;
        }
        if (player.combineNew.itemsCombine.size() == 3 && tsItem != null && manh != null && tv != null) {
            int reqManh = resolveRequiredManhId(tsItem.template.type);
            int targetId = resolveTargetDtsId(tsItem.template.id);
            if (reqManh == manh.template.id && targetId > 0) {
                boolean ok = manh.quantity >= REQUIRED_MANH && tv.quantity >= REQUIRED_GOLD_BAR;
                String msg = "|2|Chế tạo Trang bị Đại Thiên Sứ\n\n"
                        + "|1|Nguyên liệu: " + tsItem.template.name + "\n"
                        + "|2|Cần " + REQUIRED_MANH + " " + manh.template.name + " (có " + manh.quantity + ")\n"
                        + "|2|Cần " + REQUIRED_GOLD_BAR + " Thỏi vàng (có " + tv.quantity + ")\n"
                        + "|1|Kết quả: Trang bị ĐTS vượt chỉ số Thiên Sứ +15%!";
                if (ok) {
                    CombineService.gI().whis.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, msg, "Chế tạo", "Từ chối");
                } else {
                    CombineService.gI().whis.createOtherMenu(player, ConstNpc.IGNORE_MENU, msg, "Đóng");
                }
                return;
            }
        }
        CombineService.gI().whis.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                "Cần 1 Trang bị Thiên Sứ, x999 Mảnh ĐTS cùng loại (1955–1959) và x10 Thỏi vàng (457).", "Đóng");
    }

    public static void cheTao(Player player) {
        if (!EventManager.FEATURE_DAI_THIEN_SU
                || (EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY && !player.isAdmin())
                || player.combineNew.itemsCombine.size() != 3) return;
        Item tsItem = null, manh = null, tv = null;
        for (Item it : player.combineNew.itemsCombine) {
            if (it == null || !it.isNotNullItem()) continue;
            int id = it.template.id;
            if (id >= 1048 && id <= 1062) tsItem = it;
            else if (id >= 1955 && id <= 1959) manh = it;
            else if (id == 457) tv = it;
        }
        if (tsItem == null || manh == null || tv == null) return;
        int reqManh = resolveRequiredManhId(tsItem.template.type);
        int targetId = resolveTargetDtsId(tsItem.template.id);
        if (reqManh != manh.template.id || targetId < 0) return;
        if (manh.quantity < REQUIRED_MANH || tv.quantity < REQUIRED_GOLD_BAR) {
            Service.gI().sendThongBao(player, "Bạn chưa đủ 999 Mảnh ĐTS hoặc 10 Thỏi vàng!");
            return;
        }
        if (InventoryService.gI().getCountEmptyBag(player) < 1) {
            Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
            return;
        }
        Item dts = ItemService.gI().createNewItem((short) targetId, 1);
        boolean hasBound = false;
        for (ItemOption op : tsItem.itemOptions) {
            if (op == null || op.optionTemplate == null) continue;
            int oid = op.optionTemplate.id;
            int param = op.param;
            if (oid == 30) {
                hasBound = true;
            }
            if (oid == 47 || oid == 6 || oid == 7 || oid == 0 || oid == 22 || oid == 23 || oid == 14) {
                param = (int) Math.min(Integer.MAX_VALUE, (long) param * 115L / 100L);
            }
            dts.itemOptions.add(new ItemOption(oid, param));
        }
        if (!hasBound) {
            dts.itemOptions.add(new ItemOption(30, 0));
        }
        if (!InventoryService.gI().addItemBag(player, dts)) {
            Service.gI().sendThongBao(player, "Hành trang đã đầy!");
            return;
        }
        InventoryService.gI().subQuantityItemsBag(player, tsItem, 1);
        InventoryService.gI().subQuantityItemsBag(player, manh, REQUIRED_MANH);
        InventoryService.gI().subQuantityItemsBag(player, tv, REQUIRED_GOLD_BAR);
        InventoryService.gI().sendItemBags(player);
        CombineService.gI().sendEffectSuccessCombine(player);
        Service.gI().sendThongBao(player, "Chế tạo thành công " + dts.template.name + "!");
        CombineService.gI().reOpenItemCombine(player);
    }
}
