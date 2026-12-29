package combine;

import consts.ConstNpc;
import event.EventManager;
import item.Item;
import player.Player;
import services.CraftingBatchService;
import services.InventoryService;
import services.Service;

/**
 * Mở / tẩy chỉ số Bông tai Porata cấp 5 (1933) với Khóa 2 Dòng BT5 (1935, tùy chọn).
 * Bật/tắt qua cờ live EventManager.FEATURE_BT5.
 */
public class NangChiSoBongTai5 {

    private static final int GEM_NANG_BT5 = 3_000;
    private static final int RATIO_NANG_CAP = 30;
    private static final int ITEM_PARAM_INDEX = 31;
    public static final int BONG_TAI_C5_ID = 1933;
    private static final int HON_BONG_TAI_ID = 934;
    private static final int DA_XANH_LAM_ID = 935;
    public static final int KHOA_2_DONG_BT5_ID = 1935;
    private static final int REQUIRED_HON = 99;
    private static final int REQUIRED_DA = 3;

    public static void showInfoCombine(Player player) {
        if (!EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT5, player)) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Tính năng Bông tai Porata cấp 5 hiện đang tạm đóng.", "Đóng");
            return;
        }
        Item bongTai = null, hon = null, da = null, khoa = null;
        for (Item item : player.combineNew.itemsCombine) {
            if (item == null || !item.isNotNullItem()) {
                continue;
            }
            int id = item.template.id;
            if (id == BONG_TAI_C5_ID) {
                bongTai = item;
            } else if (id == HON_BONG_TAI_ID) {
                hon = item;
            } else if (id == DA_XANH_LAM_ID) {
                da = item;
            } else if (id == KHOA_2_DONG_BT5_ID) {
                khoa = item;
            }
        }
        int sz = player.combineNew.itemsCombine.size();
        if ((sz == 3 || (sz == 4 && khoa != null)) && bongTai != null && hon != null && da != null) {
            player.combineNew.gemCombine = GEM_NANG_BT5;
            player.combineNew.ratioCombine = RATIO_NANG_CAP;
            int currentHon = InventoryService.gI().getParam(player, ITEM_PARAM_INDEX, HON_BONG_TAI_ID);
            String npcSay = "|2|Mở chỉ số Bông tai Porata [+5]\n\n"
                    + "|2|Tỉ lệ thành công: " + RATIO_NANG_CAP + "%\n"
                    + "|2|Cần " + REQUIRED_HON + " " + hon.template.name + " (có " + currentHon + ")\n"
                    + "|2|Cần " + REQUIRED_DA + " " + da.template.name + "\n"
                    + "|2|Cần " + GEM_NANG_BT5 + " ngọc\n"
                    + "|1|Mở 3–4 dòng VIP vượt trội (+18–25% HP/KI/SĐ, +15–20% CM)!\n"
                    + (khoa != null ? "|1|Đang dùng Khóa 2 Dòng BT5: GIỮ LẠI 2 dòng ưu tiên cao nhất (chỉ tiêu khi thành công)!"
                                    : "|7|Có thể kèm 1 Khóa 2 Dòng BT5 (1935) để giữ 2 dòng ưu tiên cao nhất.");
            if (da.quantity >= REQUIRED_DA && currentHon >= REQUIRED_HON && player.inventory.gem >= GEM_NANG_BT5) {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                        "Nâng cấp\n" + GEM_NANG_BT5 + " ngọc", "Từ chối");
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
            }
            return;
        }
        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                "Cần 1 Bông tai Porata cấp 5 (1933), x" + REQUIRED_HON + " Hồn BT, x" + REQUIRED_DA + " Đá xanh lam (tùy chọn +1 Khóa 2 Dòng BT5)",
                "Đóng");
    }

    public static void nangChiSoBongTai(Player player) {
        if (!EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT5, player)) {
            return;
        }
        Item bongTai = null, hon = null, da = null, khoa = null;
        for (Item item : player.combineNew.itemsCombine) {
            if (item == null || !item.isNotNullItem()) {
                continue;
            }
            int id = item.template.id;
            if (id == BONG_TAI_C5_ID) {
                bongTai = item;
            } else if (id == HON_BONG_TAI_ID) {
                hon = item;
            } else if (id == DA_XANH_LAM_ID) {
                da = item;
            } else if (id == KHOA_2_DONG_BT5_ID) {
                khoa = item;
            }
        }
        int sz = player.combineNew.itemsCombine.size();
        if (!((sz == 3 || (sz == 4 && khoa != null)) && bongTai != null && hon != null && da != null)) {
            return;
        }
        int currentHon = InventoryService.gI().getParam(player, ITEM_PARAM_INDEX, HON_BONG_TAI_ID);
        if (da.quantity < REQUIRED_DA || currentHon < REQUIRED_HON || player.inventory.gem < GEM_NANG_BT5) {
            Service.gI().sendThongBao(player, "Không đủ nguyên liệu hoặc ngọc!");
            return;
        }

        player.inventory.gem -= GEM_NANG_BT5;
        InventoryService.gI().subParamItemsBag(player, HON_BONG_TAI_ID, ITEM_PARAM_INDEX, REQUIRED_HON);
        InventoryService.gI().subQuantityItemsBag(player, da, REQUIRED_DA);

        boolean success = CraftingBatchService.applyBt5Reroll(bongTai, khoa != null, RATIO_NANG_CAP);
        if (success) {
            if (khoa != null) {
                InventoryService.gI().subQuantityItemsBag(player, khoa, 1);
            }
            CombineService.gI().sendEffectSuccessCombine(player);
            Service.gI().sendThongBao(player, "Mở chỉ số Bông tai Porata [+5] thành công!");
        } else {
            CombineService.gI().sendEffectFailCombine(player);
            Service.gI().sendThongBao(player, "Mở chỉ số thất bại!");
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        CombineService.gI().reOpenItemCombine(player);
    }
}
