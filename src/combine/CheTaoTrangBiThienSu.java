
package combine;

import consts.ConstNpc;
import item.Item;
import item.Item.ItemOption;
import java.util.ArrayList;
import java.util.Arrays;
import player.Inventory;
import player.Player;
import services.ItemService;
import services.Service;
import services.InventoryService;
import utils.Util;

/**
 *
 * @author By beardev
 */

public class CheTaoTrangBiThienSu {

    private static final int GOLD_COST = 10_000_000;
    private static final int REQUIRED_MANH_TS = 999;

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() != 4) {
            CombineService.gI().whis.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Cần 1 Công Thức Vip, 999 Mảnh Thiên Sứ, 1 Đá Nâng Cấp và 1 Đá May Mắn", "Đóng");
            return;
        }
        Item mTS = null, daNC = null, daMM = null, ctVip = null;
        for (Item item : player.combineNew.itemsCombine) {
            if (item == null || !item.isNotNullItem()) {
                continue;
            }
            if (item.isManhTS() && item.quantity >= REQUIRED_MANH_TS && mTS == null) {
                mTS = item;
            } else if (item.isDaNangCap1() && daNC == null) {
                daNC = item;
            } else if (item.isDaMayMan() && daMM == null) {
                daMM = item;
            } else if (item.isCongThucVip() && ctVip == null) {
                ctVip = item;
            }
        }
        if (ctVip == null) {
            Service.gI().sendThongBao(player, "Thiếu Công Thức Vip");
            return;
        }
        if (mTS == null) {
            Service.gI().sendThongBao(player, "Thiếu Mảnh Thiên Sứ (cần 999)");
            return;
        }
        if (daNC == null) {
            Service.gI().sendThongBao(player, "Thiếu Đá Nâng Cấp");
            return;
        }
        if (daMM == null) {
            Service.gI().sendThongBao(player, "Thiếu Đá May Mắn");
            return;
        }

        int tilemacdinh = Math.min(100, 90 + Math.max(0, daNC.template.id - 1073));
        player.combineNew.goldCombine = GOLD_COST;
        player.combineNew.ratioCombine = tilemacdinh;

        String npcSay = "|2|Chế tạo Trang bị Thiên Sứ\n"
                + "|2|Tỉ lệ thành công: " + tilemacdinh + "%\n"
                + "|1|Chỉ số tăng thêm: 0% - 15% ngẫu nhiên\n"
                + "|2|Cần: 1 " + ctVip.template.name + "\n"
                + "|2|Cần: " + REQUIRED_MANH_TS + " " + mTS.template.name + "\n"
                + "|2|Cần: 1 " + daNC.template.name + "\n"
                + "|2|Cần: 1 " + daMM.template.name + "\n"
                + "|2|Cần: " + Util.numberToMoney(GOLD_COST) + " vàng\n";

        if (InventoryService.gI().getCountEmptyBag(player) < 1) {
            npcSay += "|7|Hành trang cần ít nhất 1 ô trống";
            CombineService.gI().whis.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
        } else if (player.inventory.gold < GOLD_COST) {
            npcSay += "|7|Còn thiếu " + Util.numberToMoney(GOLD_COST - player.inventory.gold) + " vàng";
            CombineService.gI().whis.createOtherMenu(player, ConstNpc.IGNORE_MENU, npcSay, "Đóng");
        } else {
            CombineService.gI().whis.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                    "Chế tạo\n" + Util.numberToMoney(GOLD_COST) + " vàng", "Từ chối");
        }
    }

    public static void CheTaoTS(Player player) {
        if (player.combineNew.itemsCombine.size() != 4) {
            Service.gI().sendThongBao(player, "Thiếu vật phẩm, vui lòng thêm vào");
            return;
        }
        Item mTS = null, daNC = null, daMM = null, ctVip = null;
        for (Item item : player.combineNew.itemsCombine) {
            if (item == null || !item.isNotNullItem()) {
                continue;
            }
            if (item.isManhTS() && item.quantity >= REQUIRED_MANH_TS && mTS == null) {
                mTS = item;
            } else if (item.isDaNangCap1() && daNC == null) {
                daNC = item;
            } else if (item.isDaMayMan() && daMM == null) {
                daMM = item;
            } else if (item.isCongThucVip() && ctVip == null) {
                ctVip = item;
            }
        }
        if (ctVip == null || mTS == null || daNC == null || daMM == null) {
            Service.gI().sendThongBao(player, "Cần đủ 1 Công Thức Vip, 999 Mảnh Thiên Sứ, 1 Đá Nâng Cấp và 1 Đá May Mắn");
            return;
        }
        if (InventoryService.gI().getCountEmptyBag(player) < 1) {
            Service.gI().sendThongBao(player, "Bạn phải có ít nhất 1 ô trống hành trang");
            return;
        }
        if (player.inventory.gold < GOLD_COST) {
            Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
            return;
        }

        int successRate = Math.min(100, 90 + Math.max(0, daNC.template.id - 1073));
        int tileLucky = 5 + 5 * Math.max(0, daMM.template.id - 1078);

        if (Util.nextInt(0, 100) < successRate) {
            short[][] itemIds = {{1048, 1051, 1054, 1057, 1060}, {1049, 1052, 1055, 1058, 1061}, {1050, 1053, 1056, 1059, 1062}}; // thứ tự td - 0,nm - 1, xd - 2
            int genderIdx = ctVip.template.gender > 2 ? player.gender : ctVip.template.gender;
            Item itemTS = ItemService.gI().DoThienSu(itemIds[genderIdx][mTS.typeIdManh()], ctVip.template.gender);

            int bonusPct = Util.nextInt(0, 15);
            if (bonusPct > 0) {
                for (byte w = 0; w < itemTS.itemOptions.size(); w++) {
                    if (itemTS.itemOptions.get(w).optionTemplate.id != 0 && itemTS.itemOptions.get(w).optionTemplate.id != 20) {
                        itemTS.itemOptions.get(w).param += (itemTS.itemOptions.get(w).param * bonusPct / 100);
                    }
                }
            }
            int rollLucky = Util.nextInt(0, 50);
            if (rollLucky <= tileLucky) {
                int countBonus;
                if (rollLucky >= (tileLucky - 3)) {
                    countBonus = 3;
                } else if (rollLucky >= (tileLucky - 10)) {
                    countBonus = 2;
                } else {
                    countBonus = 1;
                }
                itemTS.itemOptions.add(new ItemOption(15, countBonus));
                ArrayList<Integer> listOptionBonus = new ArrayList<>(Arrays.asList(50, 77, 103, 94, 5));
                for (int j = 0; j < countBonus && !listOptionBonus.isEmpty(); j++) {
                    int idx = Util.nextInt(0, listOptionBonus.size() - 1);
                    itemTS.itemOptions.add(new ItemOption(listOptionBonus.get(idx), Util.nextInt(1, 3)));
                    listOptionBonus.remove(idx);
                }
            }

            if (!InventoryService.gI().addItemBag(player, itemTS)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy");
                return;
            }
            player.inventory.gold -= GOLD_COST;
            InventoryService.gI().subQuantityItemsBag(player, ctVip, 1);
            InventoryService.gI().subQuantityItemsBag(player, mTS, REQUIRED_MANH_TS);
            InventoryService.gI().subQuantityItemsBag(player, daNC, 1);
            InventoryService.gI().subQuantityItemsBag(player, daMM, 1);
            CombineService.gI().sendEffectSuccessCombine(player);
            Service.gI().sendThongBao(player, "Bạn đã nhận được " + itemTS.template.name);
        } else {
            player.inventory.gold -= GOLD_COST;
            InventoryService.gI().subQuantityItemsBag(player, ctVip, 1);
            InventoryService.gI().subQuantityItemsBag(player, mTS, REQUIRED_MANH_TS);
            InventoryService.gI().subQuantityItemsBag(player, daNC, 1);
            InventoryService.gI().subQuantityItemsBag(player, daMM, 1);
            CombineService.gI().sendEffectFailCombine(player);
        }

        InventoryService.gI().sendItemBags(player);
        Service.gI().sendMoney(player);
        player.combineNew.itemsCombine.clear();
        CombineService.gI().reOpenItemCombine(player);
    }
}
