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

public class TaoDaHematite {

    private static final int GOLD_TAO_DA = 50_000_000;  // Vàng cần thiết để tạo đá Hematite
    private static final int RATIO_TAO_DA = 100;  // Tỉ lệ thành công tạo đá Hematite (80%)

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() == 1) {
            Item saoPhaLe = player.combineNew.itemsCombine.get(0);
            if (saoPhaLe.template.id >= 441 && saoPhaLe.template.id <= 447 && saoPhaLe.quantity >= 5) {
                // Nếu có đủ 5 sao pha lê trắng hoặc đen
                player.combineNew.goldCombine = GOLD_TAO_DA;
                player.combineNew.ratioCombine = RATIO_TAO_DA;

                String npcSay = "|2|Tạo đá Hematite từ sao pha lê\n";
                npcSay += "|2|Cần 5 sao pha lê Cấp 1\n";
                npcSay += "|2|Tỉ lệ thành công: " + player.combineNew.ratioCombine + "%\n";
                npcSay += "|2|Cần: " + Util.numberToMoney(player.combineNew.goldCombine) + " vàng\n";
                npcSay += "|7|Thất bại -5 sao pha lê\n";

                // Kiểm tra tài nguyên và đưa ra menu
                if (player.inventory.gold < player.combineNew.goldCombine) {
                    npcSay += "|7|Còn thiếu " + Util.powerToString(player.combineNew.goldCombine - player.inventory.gold) + " vàng\n";
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                } else {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                            "Tạo đá Hematite\n" + Util.numberToMoney(player.combineNew.goldCombine) + " vàng\n", "Từ chối");
                }
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Cần 5 sao pha lê Cấp 1", "Đóng");
            }
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Cần 5 sao pha lê Cấp 1", "Đóng");
        }
    }

    public static void taoDaHematite(Player player) {
        if (player.combineNew.itemsCombine.size() == 1) {
            if (player.inventory.gold < GOLD_TAO_DA) {
                Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống");
                return;
            }

            Item saoPhaLe = player.combineNew.itemsCombine.get(0);

            // Kiểm tra xem có đủ sao pha lê không
            if (saoPhaLe != null && saoPhaLe.isNotNullItem() && saoPhaLe.template.id >= 441 && saoPhaLe.template.id <= 447 && saoPhaLe.quantity >= 5) {
                // Tạo đá Hematite
                if (Util.isTrue(RATIO_TAO_DA, 100)) {
                    Template.ItemTemplate hematiteTemplate = ItemService.gI().getTemplate(1423); // ID của đá Hematite
                    if (hematiteTemplate == null) {
                        Service.gI().sendThongBao(player, "Không tìm thấy vật phẩm Đá Hematite");
                        return;
                    }
                    Item hematite = ItemService.gI().createNewItem((short) 1423, 1);
                    if (hematite == null || hematite.template == null) {
                        Service.gI().sendThongBao(player, "Không tìm thấy vật phẩm Đá Hematite");
                        return;
                    }
                    if (!InventoryService.gI().addItemBag(player, hematite)) {
                        Service.gI().sendThongBao(player, "Hành trang đã đầy");
                        return;
                    }
                    player.inventory.gold -= GOLD_TAO_DA;
                    InventoryService.gI().subQuantityItemsBag(player, saoPhaLe, 5);
                    CombineService.gI().sendEffectSuccessCombine(player);
                } else {
                    player.inventory.gold -= GOLD_TAO_DA;
                    InventoryService.gI().subQuantityItemsBag(player, saoPhaLe, 5);
                    CombineService.gI().sendEffectFailCombine(player);
                }

                InventoryService.gI().sendItemBags(player);
                Service.gI().sendMoney(player);
                CombineService.gI().reOpenItemCombine(player);
            } else {
                Service.gI().sendThongBao(player, "Không đủ sao pha lê để tạo đá Hematite");
            }
        }
    }
}
