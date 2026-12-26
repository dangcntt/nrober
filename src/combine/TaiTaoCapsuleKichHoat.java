package combine;

import consts.ConstNpc;
import item.Item;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Util;

/**
 *
 * @author beardev
 */
public class TaiTaoCapsuleKichHoat {

    private static final int GOLD_TAI_TAO = 2_000_000_000;
    private static final int RATIO_TAI_TAO = 100;

    private static final int KHOANG_TAI_CHE_ID = 1656;
    private static final int CAPSULE_ID = 1634;

    private static final int REQUIRED_KHOANG = 3;
    private static final int REQUIRED_CAPSULE = 1;

    private static List<Item> getUniqueCombineItems(Player player) {
        List<Item> unique = new ArrayList<>();
        Set<Item> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Item item : player.combineNew.itemsCombine) {
            if (item != null && item.isNotNullItem() && seen.add(item)) {
                unique.add(item);
            }
        }
        return unique;
    }

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.isEmpty()) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cần đặt đủ vật phẩm!", "Đóng");
            return;
        }

        int countKhoang = 0;
        int countVatLieu2 = 0;

        for (Item item : getUniqueCombineItems(player)) {
            if (item.template.id == KHOANG_TAI_CHE_ID) {
                countKhoang += item.quantity;
            } else if (item.template.id == CAPSULE_ID) {
                countVatLieu2 += item.quantity;
            }
        }

        if (countKhoang < REQUIRED_KHOANG || countVatLieu2 < REQUIRED_CAPSULE) {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Thiếu vật phẩm cần thiết!\n"
                    + "- Cần: " + REQUIRED_KHOANG + " Khoáng tái chế\n"
                    + "- Cần: " + REQUIRED_CAPSULE + " Capsule Vỡ", "Đóng");
            return;
        }

        player.combineNew.goldCombine = GOLD_TAI_TAO;
        player.combineNew.ratioCombine = RATIO_TAI_TAO;

        String npcSay = "|2|Tỉ lệ thành công: " + RATIO_TAI_TAO + "%\n"
                + "|2|Cần: " + REQUIRED_KHOANG + " Khoáng tái chế\n"
                + "|2|Cần: " + REQUIRED_CAPSULE + " Capsule Vỡ\n"
                + "|2|Cần: " + Util.numberToMoney(GOLD_TAI_TAO) + " vàng\n";

        if (player.inventory.gold < GOLD_TAI_TAO) {
            npcSay += "|7|Còn thiếu " + Util.powerToString(GOLD_TAI_TAO - player.inventory.gold) + " vàng\n";
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                    "Tái tạo\n" + Util.numberToMoney(GOLD_TAI_TAO) + " vàng", "Từ chối");
        }
    }

    public static void thucHienTaiTao(Player player) {
        if (player.combineNew.itemsCombine.isEmpty()) {
            Service.gI().sendThongBao(player, "Cần đặt đủ vật phẩm!");
            return;
        }

        List<Item> uniqueItems = getUniqueCombineItems(player);
        int countKhoang = 0;
        int countCapsule = 0;

        for (Item item : uniqueItems) {
            if (item.template.id == KHOANG_TAI_CHE_ID) {
                countKhoang += item.quantity;
            } else if (item.template.id == CAPSULE_ID) {
                countCapsule += item.quantity;
            }
        }

        if (countKhoang < REQUIRED_KHOANG || countCapsule < REQUIRED_CAPSULE) {
            Service.gI().sendThongBao(player, "Không đủ vật phẩm cần thiết để tái tạo!");
            return;
        }

        if (player.inventory.gold < GOLD_TAI_TAO) {
            Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện!");
            return;
        }

        if (InventoryService.gI().getCountEmptyBag(player) < 1) {
            Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
            return;
        }

        if (Util.isTrue(RATIO_TAI_TAO, 100)) {
            int itemId = 1655;
            Item newItem = ItemService.gI().createNewItem((short) itemId, 1);
            if (newItem == null || newItem.template == null) {
                Service.gI().sendThongBao(player, "Không tìm thấy vật phẩm kết quả!");
                return;
            }
            boolean anyBound = hasBoundConsumedInput(uniqueItems, KHOANG_TAI_CHE_ID, REQUIRED_KHOANG)
                    || hasBoundConsumedInput(uniqueItems, CAPSULE_ID, REQUIRED_CAPSULE);
            if (anyBound && !hasOption(newItem, 30)) {
                newItem.itemOptions.add(new Item.ItemOption(30, 0));
            }
            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            player.inventory.gold -= GOLD_TAI_TAO;
            removeItem(player, uniqueItems, KHOANG_TAI_CHE_ID, REQUIRED_KHOANG);
            removeItem(player, uniqueItems, CAPSULE_ID, REQUIRED_CAPSULE);

            CombineService.gI().sendEffectSuccessCombine(player);
            Service.gI().sendThongBao(player, "Tái tạo thành công!");
        } else {
            player.inventory.gold -= GOLD_TAI_TAO;
            removeItem(player, uniqueItems, KHOANG_TAI_CHE_ID, REQUIRED_KHOANG);
            removeItem(player, uniqueItems, CAPSULE_ID, REQUIRED_CAPSULE);

            CombineService.gI().sendEffectFailCombine(player);
            Service.gI().sendThongBao(player, "Tái tạo thất bại!");
        }

        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        CombineService.gI().reOpenItemCombine(player);
    }

    private static boolean hasBoundConsumedInput(List<Item> uniqueItems, int itemId, int quantityToConsume) {
        int remaining = quantityToConsume;
        for (Item item : uniqueItems) {
            if (remaining <= 0) {
                break;
            }
            if (item != null && item.template != null && item.template.id == itemId) {
                int take = Math.min(item.quantity, remaining);
                if (take > 0 && hasOption(item, 30)) {
                    return true;
                }
                remaining -= take;
            }
        }
        return false;
    }

    private static boolean hasOption(Item item, int optionId) {
        if (item == null || item.itemOptions == null) {
            return false;
        }
        for (Item.ItemOption option : item.itemOptions) {
            if (option != null && option.optionTemplate != null && option.optionTemplate.id == optionId) {
                return true;
            }
        }
        return false;
    }

    private static void removeItem(Player player, List<Item> uniqueItems, int itemId, int quantityToRemove) {
        for (Item item : uniqueItems) {
            if (item != null && item.template != null && quantityToRemove > 0) {
                if (item.template.id == itemId) {
                    int remove = Math.min(item.quantity, quantityToRemove);
                    InventoryService.gI().subQuantityItemsBag(player, item, remove);
                    quantityToRemove -= remove;
                }
            }
        }
    }

}
