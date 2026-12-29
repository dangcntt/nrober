package combine;

import consts.ConstNpc;
import event.EventManager;
import item.Item;
import item.Item.ItemOption;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Util;

/**
 * Nâng cấp Bông tai Porata cấp 3 (1819) -> cấp 4 (1930).
 * Bật/tắt qua cờ live EventManager.FEATURE_BT4.
 */
public class NangCapBongTai4 {

    private static final int GOLD_BONG_TAI = 500_000_000;
    private static final int GEM_BONG_TAI = 2_000;
    private static final int RATIO_BONG_TAI = 40;
    public static final int ITEM_ID_BONG_TAI_C3 = 1819;
    public static final int ITEM_ID_BONG_TAI_C4 = 1930;
    public static final int ITEM_ID_MANH_VO_BT4 = 1931;
    private static final int ITEM_OPTION_ID_CAP = 72;
    private static final int ITEM_OPTION_VALUE_CAP_4 = 4;
    private static final int ITEM_PARAM_INDEX = 31;
    private static final int REQUIRED_MANH_VO_FULL = 30_000;
    private static final int REQUIRED_MANH_VO_FAIL = 300;

    public static void showInfoCombine(Player player) {
        if (!EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT4, player)) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Tính năng Bông tai Porata cấp 4 hiện đang tạm đóng.", "Đóng");
            return;
        }
        if (player.combineNew.itemsCombine.size() == 2) {
            Item bongTai = null;
            Item manhVo = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (item == null || !item.isNotNullItem()) continue;
                if (item.template.id == ITEM_ID_BONG_TAI_C3) bongTai = item;
                else if (item.template.id == ITEM_ID_MANH_VO_BT4) manhVo = item;
            }
            if (bongTai != null && manhVo != null) {
                player.combineNew.goldCombine = GOLD_BONG_TAI;
                player.combineNew.gemCombine = GEM_BONG_TAI;
                player.combineNew.ratioCombine = RATIO_BONG_TAI;

                int currentMvp = InventoryService.gI().getParam(player, ITEM_PARAM_INDEX, ITEM_ID_MANH_VO_BT4);
                String npcSay = "|2|Bông tai Porata [+4]\n\n"
                        + "|2|Tỉ lệ thành công: " + RATIO_BONG_TAI + "%\n";
                if (currentMvp < REQUIRED_MANH_VO_FULL) {
                    npcSay += "|7|Cần " + REQUIRED_MANH_VO_FULL + " " + manhVo.template.name + "\n"
                            + "|2|Cần: " + Util.numberToMoney(GOLD_BONG_TAI) + " vàng\n"
                            + "|2|Cần: " + GEM_BONG_TAI + " ngọc\n"
                            + "|7|Thất bại -" + REQUIRED_MANH_VO_FAIL + " " + manhVo.template.name + "\n"
                            + "Còn thiếu " + (REQUIRED_MANH_VO_FULL - currentMvp) + " " + manhVo.template.name;
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                } else if (player.inventory.gem >= GEM_BONG_TAI && player.inventory.gold >= GOLD_BONG_TAI) {
                    npcSay += "|2|Cần " + REQUIRED_MANH_VO_FULL + " " + manhVo.template.name + "\n"
                            + "|2|Cần: " + GEM_BONG_TAI + " ngọc\n"
                            + "|2|Cần: " + Util.numberToMoney(GOLD_BONG_TAI) + " vàng\n"
                            + "|7|Thất bại -" + REQUIRED_MANH_VO_FAIL + " " + manhVo.template.name;
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                            "Nâng cấp\n" + Util.numberToMoney(GOLD_BONG_TAI) + " vàng\n" + GEM_BONG_TAI + " ngọc", "Từ chối");
                } else {
                    npcSay += "|7|Không đủ vàng hoặc ngọc!\n"
                            + "|2|Cần: " + Util.numberToMoney(GOLD_BONG_TAI) + " vàng & " + GEM_BONG_TAI + " ngọc";
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                }
                return;
            }
        }
        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                "Cần 1 Bông tai Porata cấp 3 (1819) và Mảnh vỡ BT4 (1931)", "Đóng");
    }

    public static void nangCapBongTai(Player player) {
        if (!EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT4, player) || player.combineNew.itemsCombine.size() != 2) {
            return;
        }
        Item bongTai = null;
        Item manhVo = null;
        for (Item item : player.combineNew.itemsCombine) {
            if (item == null || !item.isNotNullItem()) continue;
            if (item.template.id == ITEM_ID_BONG_TAI_C3) bongTai = item;
            else if (item.template.id == ITEM_ID_MANH_VO_BT4) manhVo = item;
        }
        if (bongTai == null || manhVo == null) return;
        int currentMvp = InventoryService.gI().getParam(player, ITEM_PARAM_INDEX, ITEM_ID_MANH_VO_BT4);
        if (currentMvp < REQUIRED_MANH_VO_FULL
                || player.inventory.gold < GOLD_BONG_TAI
                || player.inventory.gem < GEM_BONG_TAI) {
            Service.gI().sendThongBao(player, "Bạn không đủ nguyên liệu hoặc vàng/ngọc để nâng cấp BT4!");
            return;
        }
        if (InventoryService.gI().findItemBag(player, ITEM_ID_BONG_TAI_C4) != null) {
            Service.gI().sendThongBao(player, "Ngươi đã có Bông tai Porata cấp 4 trong hành trang rồi, không thể nâng cấp nữa.");
            return;
        }
        if (InventoryService.gI().getCountEmptyBag(player) < 1) {
            Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
            return;
        }
        if (Util.isTrue(RATIO_BONG_TAI, 100)) {
            boolean isBound = bongTai.getOptionById(30) != null;
            Item bt4 = ItemService.gI().createNewItem((short) ITEM_ID_BONG_TAI_C4, 1);
            bt4.itemOptions.add(new ItemOption(ITEM_OPTION_ID_CAP, ITEM_OPTION_VALUE_CAP_4));
            if (isBound) {
                bt4.itemOptions.add(new ItemOption(30, 0));
            }
            if (!InventoryService.gI().addItemBag(player, bt4)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            player.inventory.gold -= GOLD_BONG_TAI;
            player.inventory.gem -= GEM_BONG_TAI;
            InventoryService.gI().subQuantityItemsBag(player, bongTai, 1);
            InventoryService.gI().subParamItemsBag(player, ITEM_ID_MANH_VO_BT4, ITEM_PARAM_INDEX, REQUIRED_MANH_VO_FULL);
            CombineService.gI().sendEffectSuccessCombine(player);
            Service.gI().sendThongBao(player, "Chúc mừng! Bạn đã nâng cấp thành công Bông tai Porata [+4]!");
        } else {
            player.inventory.gold -= GOLD_BONG_TAI;
            player.inventory.gem -= GEM_BONG_TAI;
            InventoryService.gI().subParamItemsBag(player, ITEM_ID_MANH_VO_BT4, ITEM_PARAM_INDEX, REQUIRED_MANH_VO_FAIL);
            CombineService.gI().sendEffectFailCombine(player);
            Service.gI().sendThongBao(player, "Nâng cấp thất bại! Bị trừ " + REQUIRED_MANH_VO_FAIL + " Mảnh vỡ BT4.");
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        CombineService.gI().reOpenItemCombine(player);
    }
}
