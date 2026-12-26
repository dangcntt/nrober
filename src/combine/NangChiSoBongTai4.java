package combine;

import consts.ConstNpc;
import event.EventManager;
import item.Item;
import item.Item.ItemOption;
import player.Player;
import services.InventoryService;
import services.Service;
import utils.Util;

/**
 * Mở / tẩy chỉ số Bông tai Porata cấp 4 (1930) với Khóa Chỉ Số BT4 (1932, tùy chọn).
 * Bật/tắt qua cờ live EventManager.FEATURE_BT4.
 */
public class NangChiSoBongTai4 {

    private static final int GEM_NANG_BT4 = 2_000;
    private static final int RATIO_NANG_CAP = 35;
    private static final int ITEM_PARAM_INDEX = 31;
    public static final int BONG_TAI_C4_ID = 1930;
    private static final int HON_BONG_TAI_ID = 934;
    private static final int DA_XANH_LAM_ID = 935;
    public static final int KHOA_CHI_SO_BT4_ID = 1932;
    private static final int REQUIRED_HON = 99;
    private static final int REQUIRED_DA = 2;
    private static final byte[] UPGRADE_OPTIONS = {77, 80, 81, 103, 50, 94, 5, 14};
    private static final int PARAM_MIN = 8;
    private static final int PARAM_MAX = 18;

    public static void showInfoCombine(Player player) {
        if (!EventManager.FEATURE_BT4) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Tính năng Bông tai Porata cấp 4 hiện đang tạm đóng.", "Đóng");
            return;
        }
        Item bongTai = null, hon = null, da = null, khoa = null;
        for (Item item : player.combineNew.itemsCombine) {
            if (item == null || !item.isNotNullItem()) continue;
            int id = item.template.id;
            if (id == BONG_TAI_C4_ID) bongTai = item;
            else if (id == HON_BONG_TAI_ID) hon = item;
            else if (id == DA_XANH_LAM_ID) da = item;
            else if (id == KHOA_CHI_SO_BT4_ID) khoa = item;
        }
        int sz = player.combineNew.itemsCombine.size();
        if ((sz == 3 || (sz == 4 && khoa != null)) && bongTai != null && hon != null && da != null) {
            player.combineNew.gemCombine = GEM_NANG_BT4;
            player.combineNew.ratioCombine = RATIO_NANG_CAP;
            int currentHon = InventoryService.gI().getParam(player, ITEM_PARAM_INDEX, HON_BONG_TAI_ID);
            String npcSay = "|2|Mở chỉ số Bông tai Porata [+4]\n\n"
                    + "|2|Tỉ lệ thành công: " + RATIO_NANG_CAP + "%\n"
                    + "|2|Cần " + REQUIRED_HON + " " + hon.template.name + " (có " + currentHon + ")\n"
                    + "|2|Cần " + REQUIRED_DA + " " + da.template.name + "\n"
                    + "|2|Cần " + GEM_NANG_BT4 + " ngọc\n"
                    + (khoa != null ? "|1|Đang dùng Khóa Chỉ Số BT4: GIỮ LẠI dòng chỉ số cao nhất!\n"
                                    : "|7|Có thể kèm 1 Khóa Chỉ Số BT4 (1932) để giữ dòng cao nhất.");
            if (da.quantity >= REQUIRED_DA && currentHon >= REQUIRED_HON && player.inventory.gem >= GEM_NANG_BT4) {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                        "Nâng cấp\n" + GEM_NANG_BT4 + " ngọc", "Từ chối");
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
            }
            return;
        }
        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                "Cần 1 Bông tai Porata cấp 4 (1930), x" + REQUIRED_HON + " Hồn BT, x" + REQUIRED_DA + " Đá xanh lam (tùy chọn +1 Khóa Chỉ Số BT4)",
                "Đóng");
    }

    public static void nangChiSoBongTai(Player player) {
        if (!EventManager.FEATURE_BT4) return;
        Item bongTai = null, hon = null, da = null, khoa = null;
        for (Item item : player.combineNew.itemsCombine) {
            if (item == null || !item.isNotNullItem()) continue;
            int id = item.template.id;
            if (id == BONG_TAI_C4_ID) bongTai = item;
            else if (id == HON_BONG_TAI_ID) hon = item;
            else if (id == DA_XANH_LAM_ID) da = item;
            else if (id == KHOA_CHI_SO_BT4_ID) khoa = item;
        }
        int sz = player.combineNew.itemsCombine.size();
        if (!((sz == 3 || (sz == 4 && khoa != null)) && bongTai != null && hon != null && da != null)) return;
        int currentHon = InventoryService.gI().getParam(player, ITEM_PARAM_INDEX, HON_BONG_TAI_ID);
        if (da.quantity < REQUIRED_DA || currentHon < REQUIRED_HON || player.inventory.gem < GEM_NANG_BT4) {
            Service.gI().sendThongBao(player, "Không đủ nguyên liệu hoặc ngọc!");
            return;
        }

        player.inventory.gem -= GEM_NANG_BT4;
        InventoryService.gI().subParamItemsBag(player, HON_BONG_TAI_ID, ITEM_PARAM_INDEX, REQUIRED_HON);
        InventoryService.gI().subQuantityItemsBag(player, da, REQUIRED_DA);
        boolean isBound = false;
        ItemOption lockedOpt = null;
        for (ItemOption op : bongTai.itemOptions) {
            if (op == null || op.optionTemplate == null) continue;
            if (op.optionTemplate.id == 30) {
                isBound = true;
            } else if (khoa != null && op.optionTemplate.id != 72) {
                if (lockedOpt == null || op.param > lockedOpt.param) {
                    lockedOpt = new ItemOption(op.optionTemplate.id, op.param);
                }
            }
        }

        if (Util.isTrue(RATIO_NANG_CAP, 100)) {
            if (khoa != null) {
                InventoryService.gI().subQuantityItemsBag(player, khoa, 1);
            }
            bongTai.itemOptions.clear();
            bongTai.itemOptions.add(new ItemOption(72, 4));
            if (isBound) {
                bongTai.itemOptions.add(new ItemOption(30, 0));
            }
            int totalRolls = Util.isTrue(35, 100) ? 3 : 2;
            if (lockedOpt != null) {
                bongTai.itemOptions.add(lockedOpt);
                totalRolls = Math.max(1, totalRolls - 1);
            }
            for (int i = 0; i < totalRolls; i++) {
                byte opId = UPGRADE_OPTIONS[Util.nextInt(0, UPGRADE_OPTIONS.length - 1)];
                int val = Util.nextInt(PARAM_MIN, PARAM_MAX);
                bongTai.itemOptions.add(new ItemOption(opId, val));
            }
            CombineService.gI().sendEffectSuccessCombine(player);
            Service.gI().sendThongBao(player, "Mở chỉ số Bông tai Porata [+4] thành công!");
        } else {
            CombineService.gI().sendEffectFailCombine(player);
            Service.gI().sendThongBao(player, "Mở chỉ số thất bại!");
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        CombineService.gI().reOpenItemCombine(player);
    }
}
