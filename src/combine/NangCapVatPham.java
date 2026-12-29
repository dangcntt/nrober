package combine;

import consts.ConstNpc;
import item.Item;
import java.util.Objects;
import static combine.CombineService.MAX_LEVEL_ITEM;
import consts.ConstTaskBadges;
import player.Player;
import server.ServerNotify;
import services.ChatGlobalService;
import services.InventoryService;
import services.Service;
import task.BadgesTaskService;
import utils.Util;

/**
 *
 * @author By beardev
 */
public class NangCapVatPham {

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() >= 2 && player.combineNew.itemsCombine.size() < 4) {
            if (player.combineNew.itemsCombine.stream().filter(item -> item.isNotNullItem() && item.template.type < 5).count() < 1) {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Thiếu đồ nâng cấp", "Đóng");
                return;
            }
            if (player.combineNew.itemsCombine.stream().filter(item -> item.isNotNullItem() && item.template.type == 14).count() < 1) {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Thiếu đá nâng cấp", "Đóng");
                return;
            }
            if (player.combineNew.itemsCombine.size() == 3 && player.combineNew.itemsCombine.stream().filter(item -> item.isNotNullItem() && item.template.id == 987).count() < 1) {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Thiếu đồ nâng cấp", "Đóng");
                return;
            }
            Item itemDo = null;
            Item itemDNC = null;
            Item itemDBV = null;
            for (int j = 0; j < player.combineNew.itemsCombine.size(); j++) {
                if (player.combineNew.itemsCombine.get(j).isNotNullItem()) {
                    if (player.combineNew.itemsCombine.size() == 3 && player.combineNew.itemsCombine.get(j).template.id == 987) {
                        itemDBV = player.combineNew.itemsCombine.get(j);
                        continue;
                    }
                    if (player.combineNew.itemsCombine.get(j).template.type < 5) {
                        itemDo = player.combineNew.itemsCombine.get(j);
                    } else {
                        itemDNC = player.combineNew.itemsCombine.get(j);
                    }
                }
            }
            int curLevelCheck = 0;
            if (itemDo != null) {
                for (Item.ItemOption io : itemDo.itemOptions) {
                    if (io != null && io.optionTemplate != null && io.optionTemplate.id == 72) {
                        curLevelCheck = io.param;
                        break;
                    }
                }
            }
            boolean allowPlus10 = event.EventManager.FEATURE_UPGRADE_PLUS_10
                    && (!event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || player.isAdmin());
            if (curLevelCheck >= 9 && !allowPlus10) {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Tính năng nâng cấp +10 (Đá nâng cấp +10) sắp ra mắt trong bản cập nhật tới!\nHiện tại trang bị tối đa là +9.",
                        "Đóng");
                return;
            }
            if (curLevelCheck == 9 && allowPlus10
                    && itemDNC != null && itemDNC.template.id != CombineSystem.ITEM_DA_NANG_CAP_10) {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Nâng cấp từ +9 lên +10 bắt buộc dùng Đá nâng cấp +10 và 2 Đá bảo vệ (987)!",
                        "Đóng");
                return;
            }
            if (CombineSystem.isCoupleItemNangCapCheck(itemDo, itemDNC)) {
                int level = 0;
                for (Item.ItemOption io : itemDo.itemOptions) {
                    if (io != null && io.optionTemplate != null && io.optionTemplate.id == 72) {
                        level = io.param;
                        break;
                    }
                }
                if (level < CombineService.MAX_LEVEL_ITEM) {
                    player.combineNew.goldCombine = CombineSystem.getGoldNangCapDo(level);
                    player.combineNew.ratioCombine = (float) CombineSystem.getTileNangCapDo(level);
                    player.combineNew.countDaNangCap = CombineSystem.getCountDaNangCapDo(level);
                    player.combineNew.countDaBaoVe = (short) CombineSystem.getCountDaBaoVe(level);
                    String npcSay = "|2|Hiện tại " + itemDo.template.name + " (+" + level + ")\n|0|";
                    for (Item.ItemOption io : itemDo.itemOptions) {
                        if (io != null && io.optionTemplate != null && io.optionTemplate.id != 72) {
                            npcSay += io.getOptionString() + "\n";
                        }
                    }
                    String option = null;
                    int param = 0;
                    for (Item.ItemOption io : itemDo.itemOptions) {
                        if (io == null || io.optionTemplate == null) {
                            continue;
                        }
                        if (io.optionTemplate.id == 47
                                || io.optionTemplate.id == 6
                                || io.optionTemplate.id == 0
                                || io.optionTemplate.id == 7
                                || io.optionTemplate.id == 14
                                || io.optionTemplate.id == 22
                                || io.optionTemplate.id == 23) {
                            option = io.optionTemplate.name;
                            param = calcUpgradedParam(io.param);
                            break;
                        }
                    }
                    npcSay += "|2|Sau khi nâng cấp (+" + (level + 1) + ")\n|7|"
                            + (option != null ? option.replaceAll("#", String.valueOf(param)) : "")
                            + "\n|7|Tỉ lệ thành công: " + player.combineNew.ratioCombine + "%\n"
                            + (player.combineNew.countDaNangCap > itemDNC.quantity ? "|7|" : "|1|")
                            + "Cần " + player.combineNew.countDaNangCap + " " + itemDNC.template.name
                            + "\n" + (player.combineNew.goldCombine > player.inventory.gold ? "|7|" : "|1|")
                            + "Cần " + Util.numberToMoney(player.combineNew.goldCombine) + " vàng";

                    String daNPC = player.combineNew.itemsCombine.size() == 3 && itemDBV != null ? String.format("\nCần tốn %s đá bảo vệ", player.combineNew.countDaBaoVe) : "";
                    if (level >= 8) {
                        if (itemDBV == null) {
                            npcSay += "\n|7|Bắt buộc kèm " + player.combineNew.countDaBaoVe + " đá bảo vệ (987) để nâng cấp (+" + (level + 1) + ")";
                        }
                    } else if ((level == 2 || level == 4 || level == 6) && !(player.combineNew.itemsCombine.size() == 3 && itemDBV != null)) {
                        npcSay += "\nNếu thất bại sẽ rớt xuống (+" + (level - 1) + ")";
                    }
                    if (player.combineNew.countDaNangCap > itemDNC.quantity) {
                        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                npcSay, "Còn thiếu\n" + (player.combineNew.countDaNangCap - itemDNC.quantity) + " " + itemDNC.template.name);
                    } else if (player.combineNew.goldCombine > player.inventory.gold) {
                        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                npcSay, "Còn thiếu\n" + Util.numberToMoney((player.combineNew.goldCombine - player.inventory.gold)) + " vàng");
                    } else if (level >= 8 && Objects.isNull(itemDBV)) {
                        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                npcSay, "Cần thêm\n" + player.combineNew.countDaBaoVe + " đá bảo vệ");
                    } else if (player.combineNew.itemsCombine.size() == 3 && Objects.nonNull(itemDBV) && itemDBV.quantity < player.combineNew.countDaBaoVe) {
                        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                npcSay, "Còn thiếu\n" + (player.combineNew.countDaBaoVe - itemDBV.quantity) + " đá bảo vệ");
                    } else {
                        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE,
                                npcSay, "Nâng cấp\n" + Util.numberToMoney(player.combineNew.goldCombine) + " vàng" + daNPC, "Từ chối");
                    }
                } else {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Trang bị của ngươi đã đạt cấp tối đa", "Đóng");
                }
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Hãy chọn 1 trang bị và 1 loại đá nâng cấp", "Đóng");
            }
        } else {
            if (player.combineNew.itemsCombine.size() > 3) {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Cất đi con ta không thèm", "Đóng");
                return;
            }
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU, "Hãy chọn 1 trang bị và 1 loại đá nâng cấp", "Đóng");
        }
    }

    public static void nangCapVatPham(Player player) {
        if (player.combineNew.itemsCombine.size() >= 2 && player.combineNew.itemsCombine.size() < 4) {
            if (player.combineNew.itemsCombine.stream().filter(item -> item.isNotNullItem() && item.template.type < 5).count() != 1) {
                return;
            }
            if (player.combineNew.itemsCombine.stream().filter(item -> item.isNotNullItem() && item.template.type == 14).count() != 1) {
                return;
            }
            if (player.combineNew.itemsCombine.size() == 3 && player.combineNew.itemsCombine.stream().filter(item -> item.isNotNullItem() && item.template.id == 987).count() != 1) {
                return;
            }
            Item itemDo = null;
            Item itemDNC = null;
            Item itemDBV = null;
            for (int j = 0; j < player.combineNew.itemsCombine.size(); j++) {
                if (player.combineNew.itemsCombine.get(j).isNotNullItem()) {
                    if (player.combineNew.itemsCombine.size() == 3 && player.combineNew.itemsCombine.get(j).template.id == 987) {
                        itemDBV = player.combineNew.itemsCombine.get(j);
                        continue;
                    }
                    if (player.combineNew.itemsCombine.get(j).template.type < 5) {
                        itemDo = player.combineNew.itemsCombine.get(j);
                    } else {
                        itemDNC = player.combineNew.itemsCombine.get(j);
                    }
                }
            }
            int curLevelCheck = 0;
            if (itemDo != null) {
                for (Item.ItemOption io : itemDo.itemOptions) {
                    if (io != null && io.optionTemplate != null && io.optionTemplate.id == 72) {
                        curLevelCheck = io.param;
                        break;
                    }
                }
            }
            boolean allowPlus10 = event.EventManager.FEATURE_UPGRADE_PLUS_10
                    && (!event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || player.isAdmin());
            if (curLevelCheck >= 9 && !allowPlus10) {
                Service.gI().sendThongBao(player, "Tính năng nâng cấp +10 chưa mở!");
                return;
            }
            if (itemDo == null || itemDNC == null) {
                return;
            }
            if (CombineSystem.isCoupleItemNangCapCheck(itemDo, itemDNC)) {
                int level = 0;
                Item.ItemOption optionLevel = null;
                for (Item.ItemOption io : itemDo.itemOptions) {
                    if (io != null && io.optionTemplate != null && io.optionTemplate.id == 72) {
                        level = io.param;
                        optionLevel = io;
                        break;
                    }
                }
                if (level == 9 && event.EventManager.FEATURE_UPGRADE_PLUS_10
                        && itemDNC.template.id != CombineSystem.ITEM_DA_NANG_CAP_10) {
                    Service.gI().sendThongBao(player, "Nâng cấp từ +9 lên +10 bắt buộc dùng Đá nâng cấp +10 và 2 Đá bảo vệ!");
                    return;
                }
                if (level < MAX_LEVEL_ITEM) {
                    int countDaNangCap = CombineSystem.getCountDaNangCapDo(level);
                    int gold = CombineSystem.getGoldNangCapDo(level);
                    short countDaBaoVe = (short) CombineSystem.getCountDaBaoVe(level);
                    float ratio = (float) CombineSystem.getTileNangCapDo(level);
                    player.combineNew.countDaNangCap = countDaNangCap;
                    player.combineNew.goldCombine = gold;
                    player.combineNew.countDaBaoVe = countDaBaoVe;
                    player.combineNew.ratioCombine = ratio;

                    if (countDaNangCap <= 0 || gold <= 0) {
                        return;
                    }
                    if (player.inventory.gold < gold) {
                        Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện");
                        return;
                    }
                    if (itemDNC.quantity < countDaNangCap) {
                        return;
                    }
                    if (player.combineNew.itemsCombine.size() == 3) {
                        if (Objects.isNull(itemDBV) || itemDBV.quantity < countDaBaoVe) {
                            return;
                        }
                    }
                    if (level >= 8 && (player.combineNew.itemsCombine.size() != 3 || Objects.isNull(itemDBV) || itemDBV.quantity < countDaBaoVe)) {
                        Service.gI().sendThongBao(player, "Nâng cấp lên +" + (level + 1) + " bắt buộc cần " + countDaBaoVe + " đá bảo vệ!");
                        return;
                    }
                    player.inventory.gold -= gold;
                    Item.ItemOption option = null;
                    Item.ItemOption option2 = null;
                    for (Item.ItemOption io : itemDo.itemOptions) {
                        if (io == null || io.optionTemplate == null) {
                            continue;
                        }
                        int oid = io.optionTemplate.id;
                        if (option == null && (oid == 47
                                || oid == 6
                                || oid == 0
                                || oid == 7
                                || oid == 14
                                || oid == 22
                                || oid == 23)) {
                            option = io;
                        } else if (option2 == null && (oid == 27 || oid == 28)) {
                            option2 = io;
                        }
                        if (option != null && option2 != null) {
                            break;
                        }
                    }
                    boolean upgraded = (event.EventManager.FEATURE_CRAFTING_2_0 && level >= 6 && level <= 9)
                            ? services.CraftingBatchService.gI().rollUpgradeWithPity(player, level)
                            : Util.isTrue(ratio, 100);
                    if (upgraded) {
                        if (option != null) {
                            option.param = calcUpgradedParam(option.param);
                        }
                        if (option2 != null) {
                            option2.param = calcUpgradedParam(option2.param);
                        }
                        if (optionLevel == null) {
                            optionLevel = new Item.ItemOption(72, 1);
                            itemDo.itemOptions.add(optionLevel);
                        } else {
                            optionLevel.param++;
                        }
                        if (optionLevel.param >= 10) {
                            ServerNotify.gI().notify("Chúc mừng " + player.name + " đã nâng cấp thành công " + itemDo.template.name + " lên +10!");
                        }
                        CombineService.gI().sendEffectSuccessCombine(player);
                        CombineService.gI().baHatMit.npcChat(player, "Chúc mừng con nhé");
                        if (level == 7) {
                            BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.THANH_DAP_DO_7, 1);
                        }
                    } else {
                        if ((level == 2 || level == 4 || level == 6) && (player.combineNew.itemsCombine.size() != 3)) {
                            if (option != null) {
                                option.param = calcDowngradedParam(option.param);
                            }
                            if (option2 != null) {
                                option2.param = calcDowngradedParam(option2.param);
                            }
                            if (optionLevel != null && optionLevel.param > 0) {
                                optionLevel.param--;
                            }

                            Item.ItemOption downgradeOption = itemDo.itemOptions.stream()
                                    .filter(io -> io != null && io.optionTemplate != null && io.optionTemplate.id == 209)
                                    .findFirst()
                                    .orElse(null);

                            if (downgradeOption == null) {
                                itemDo.itemOptions.add(new Item.ItemOption(209, 1));
                            } else {
                                downgradeOption.param++;
                            }
                        }
                        CombineService.gI().sendEffectFailCombine(player);
                        String[] failMessages = {
                            "Lần này xui thôi, đập tiếp đi!",
                            "Càng cay, càng phải đập!",
                            "Bình tĩnh, chưa lên thì mai lên!",
                            "Thất bại là mẹ thành công!",
                            "Lại xịt, nhân phẩm đang ngủ à?",
                            "Đập thế này thì phá sản sớm thôi!",
                            "Ai đó gọi thầy độ chưa?"
                        };
                        String msg = failMessages[Util.nextInt(failMessages.length)];
                        CombineService.gI().baHatMit.npcChat(player, msg);
                    }
                    if (player.combineNew.itemsCombine.size() == 3) {
                        InventoryService.gI().subQuantityItemsBag(player, itemDBV, countDaBaoVe);
                    }
                    InventoryService.gI().subQuantityItemsBag(player, itemDNC, countDaNangCap);
                    InventoryService.gI().sendItemBags(player);
                    Service.gI().sendMoney(player);
                    CombineService.gI().reOpenItemCombine(player);
                    player.combineNew.itemsCombine.clear();
                }
            }
        }
    }

    private static int calcUpgradedParam(int currentParam) {
        if (currentParam <= 0) {
            return 1;
        }
        long delta = Math.max(1L, (long) currentParam * 10L / 100L);
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, (long) currentParam + delta));
    }

    private static int calcDowngradedParam(int currentParam) {
        if (currentParam <= 0) {
            return 0;
        }
        long delta = Math.max(1L, (long) currentParam * 11L / 100L);
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, (long) currentParam - delta));
    }

}
