package combine;

import consts.ConstNpc;
import item.Item;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import player_system.Template;
import utils.Util;

/**
 *
 * @author By beardev
 */

public class DanhBongSaoPhaLe {

    private static final int GOLD_NANG_CAP = 100_000_000;
    private static final int RATIO_NANG_CAP = 100;

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {
            Item saoPhaLe = null;
            Item daMai = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (item.template.id >= 1416 && item.template.id <= 1422) {
                    saoPhaLe = item;
                } else if (item.template.id == 1439) {
                    daMai = item;
                }
            }

            if (saoPhaLe != null && daMai != null && saoPhaLe.quantity >= 2) {
                player.combineNew.goldCombine = GOLD_NANG_CAP;
                player.combineNew.ratioCombine = RATIO_NANG_CAP;

                String npcSay = "|2|Nâng cấp Sao Pha Lê từ cấp 2 lên Sao Pha Lê lấp lánh\n";
                npcSay += "|2|Tỉ lệ thành công: " + player.combineNew.ratioCombine + "%\n";
                npcSay += "|2|Cần 1 đá mài\n";
                npcSay += "|2|Cần: " + Util.numberToMoney(player.combineNew.goldCombine) + " vàng\n";
                npcSay += "|7|Thất bại -1 đá mài\n";
                if (player.inventory.gold < player.combineNew.goldCombine) {
                    npcSay += "|7|Còn thiếu " + Util.powerToString(player.combineNew.goldCombine - player.inventory.gold) + " vàng\n";
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                } else {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                            "Nâng cấp\n" + Util.numberToMoney(player.combineNew.goldCombine) + " vàng\n", "Từ chối");
                }
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Cần x2 Sao Pha Lê cấp 2 và 1 đá mài", "Đóng");
            }
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Cần x2 Sao Pha Lê cấp 2 và 1 đá mài", "Đóng");
        }
    }
    
    public static void danhBongSaoPhaLe(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {
            if (player.inventory.gold < GOLD_NANG_CAP) {
                Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống");
                return;
            }

            Item saoPhaLe = null;
            Item daMai = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (item == null || !item.isNotNullItem()) {
                    continue;
                }
                if (item.template.id >= 1416 && item.template.id <= 1422) {
                    saoPhaLe = item;
                } else if (item.template.id == 1439) {
                    daMai = item;
                }
            }

            if (saoPhaLe != null && daMai != null && saoPhaLe.quantity >= 2) {
                if (Util.isTrue(RATIO_NANG_CAP, 100)) {
                    int saoPhaLeLapLanhId = 1426 + (saoPhaLe.template.id - 1416);
                    Template.ItemTemplate newTemplate = ItemService.gI().getTemplate(saoPhaLeLapLanhId);
                    if (newTemplate == null) {
                        Service.gI().sendThongBao(player, "Không tìm thấy vật phẩm Sao Pha Lê lấp lánh");
                        return;
                    }
                    Item newItem = ItemService.gI().createNewItem((short) saoPhaLeLapLanhId, 1);
                    if (newItem == null || newItem.template == null) {
                        Service.gI().sendThongBao(player, "Không tìm thấy vật phẩm Sao Pha Lê lấp lánh");
                        return;
                    }
                    for (Item.ItemOption option : saoPhaLe.itemOptions) {
                        if (option == null || option.optionTemplate == null) {
                            continue;
                        }
                        int oid = option.optionTemplate.id;
                        int newParam = isNonStatCrystalOption(oid)
                                ? option.param
                                : (option.param < Integer.MAX_VALUE ? option.param + 1 : Integer.MAX_VALUE);
                        newItem.itemOptions.add(new Item.ItemOption(oid, newParam));
                    }
                    if (!InventoryService.gI().addItemBag(player, newItem)) {
                        Service.gI().sendThongBao(player, "Hành trang đã đầy");
                        return;
                    }
                    player.inventory.gold -= GOLD_NANG_CAP;
                    InventoryService.gI().subQuantityItemsBag(player, saoPhaLe, 2);
                    CombineService.gI().sendEffectSuccessCombine(player);
                } else {
                    player.inventory.gold -= GOLD_NANG_CAP;
                    CombineService.gI().sendEffectFailCombine(player);
                }

                InventoryService.gI().subQuantityItemsBag(player, daMai, 1);
                InventoryService.gI().sendItemBags(player);
                Service.gI().sendMoney(player);
                CombineService.gI().reOpenItemCombine(player);
            }
        }
    }

    private static boolean isNonStatCrystalOption(int optionId) {
        return optionId == 21
                || optionId == 30
                || optionId == 72
                || optionId == 87
                || optionId == 93
                || optionId == 212
                || optionId == 217
                || optionId == 218
                || optionId == 219;
    }

    private static int saoPhaLeLapLanhId(int saoPhaLeCap1Id) {
        switch (saoPhaLeCap1Id) {
            case 1416:
                return 1426;
            case 1417:
                return 1427;
            case 1418:
                return 1428;
            case 1419:
                return 1429;
            case 1420:
                return 1430;
            case 1421:
                return 1431;
            case 1422:
                return 1432;
            default:
                return -1;
        }
    }
}
