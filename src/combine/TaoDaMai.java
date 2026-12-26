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

public class TaoDaMai {

    private static final int GOLD_TAO_DA = 50_000_000;
    private static final int RATIO_TAO_DA = 100;

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() == 1) {
            Item DuiDuc = player.combineNew.itemsCombine.get(0);
            if (DuiDuc.template.id == 1438 && DuiDuc.quantity >= 5) {
                player.combineNew.goldCombine = GOLD_TAO_DA;
                player.combineNew.ratioCombine = RATIO_TAO_DA;

                String npcSay = "|2|Tạo Đá Mài từ Dùi Đục\n";
                npcSay += "|2|Cần 5 Dùi Đục\n";
                npcSay += "|2|Tỉ lệ thành công: " + player.combineNew.ratioCombine + "%\n";
                npcSay += "|2|Cần: " + Util.numberToMoney(player.combineNew.goldCombine) + " vàng\n";
                npcSay += "|7|Thất bại -5 Dùi Đục\n";
                if (player.inventory.gold < player.combineNew.goldCombine) {
                    npcSay += "|7|Còn thiếu " + Util.powerToString(player.combineNew.goldCombine - player.inventory.gold) + " vàng\n";
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
                } else {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                            "Tạo đá Mài\n" + Util.numberToMoney(player.combineNew.goldCombine) + " vàng\n", "Từ chối");
                }
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Cần 5 Dùi Đục", "Đóng");
            }
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Cần 5 Dùi Đục", "Đóng");
        }
    }

    public static void CheTaoDuiDuc(Player player) {
        if (player.combineNew.itemsCombine.size() == 1) {
            if (player.inventory.gold < GOLD_TAO_DA) {
                Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống");
                return;
            }

            Item DuiDuc = player.combineNew.itemsCombine.get(0);
            if (DuiDuc != null && DuiDuc.isNotNullItem() && DuiDuc.template.id == 1438 && DuiDuc.quantity >= 5) {
                if (Util.isTrue(RATIO_TAO_DA, 100)) {
                    Template.ItemTemplate daMaiTemplate = ItemService.gI().getTemplate(1439);
                    if (daMaiTemplate == null) {
                        Service.gI().sendThongBao(player, "Không tìm thấy vật phẩm Đá Mài");
                        return;
                    }
                    Item DaMai = ItemService.gI().createNewItem((short) 1439, 1);
                    if (DaMai == null || DaMai.template == null) {
                        Service.gI().sendThongBao(player, "Không tìm thấy vật phẩm Đá Mài");
                        return;
                    }
                    if (!InventoryService.gI().addItemBag(player, DaMai)) {
                        Service.gI().sendThongBao(player, "Hành trang đã đầy");
                        return;
                    }
                    player.inventory.gold -= GOLD_TAO_DA;
                    InventoryService.gI().subQuantityItemsBag(player, DuiDuc, 5);
                    CombineService.gI().sendEffectSuccessCombine(player);
                } else {
                    player.inventory.gold -= GOLD_TAO_DA;
                    InventoryService.gI().subQuantityItemsBag(player, DuiDuc, 5);
                    CombineService.gI().sendEffectFailCombine(player);
                }

                InventoryService.gI().sendItemBags(player);
                Service.gI().sendMoney(player);
                CombineService.gI().reOpenItemCombine(player);
            } else {
                Service.gI().sendThongBao(player, "Không đủ Dùi Đục tạo đá Mài");
            }
        }
    }
}
