package combine;

import consts.ConstNpc;
import item.Item;
import item.Item.ItemOption;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Util;

/**
 *
 * @author By beardev
 */
public class EpSaoTrangBi {

    public static void showInfoCombine(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {
            Item trangBi = null;
            Item daPhaLe = null;
            for (Item item : player.combineNew.itemsCombine) {
                if (CombineSystem.isTrangBiPhaLeHoa(item)) {
                    trangBi = item;
                } else if (CombineSystem.isDaPhaLe(item)) {
                    daPhaLe = item;
                }
            }
            int star = 0;
            int starEmpty = 0;
            if (trangBi != null && daPhaLe != null) {
                for (ItemOption io : trangBi.itemOptions) {
                    if (io == null || io.optionTemplate == null) {
                        continue;
                    }
                    if (io.optionTemplate.id == 102) {
                        star = io.param;
                    } else if (io.optionTemplate.id == 107) {
                        starEmpty = io.param;
                    }
                }

                if (starEmpty <= 9) {
                    if (star >= 7 && starEmpty >= 8 && !CombineService.gI().CheckSlot(trangBi, star + 1)) {
                        CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                "Cần cường hóa lỗ sao pha lê này trước", "Đóng");
                        return;
                    }

                    player.combineNew.gemCombine = CombineSystem.getGemEpSao(star);
                    String npcSay = trangBi.template.name + "\n|2|";
                    for (ItemOption io : trangBi.itemOptions) {
                        if (io.optionTemplate.id != 102) {
                            npcSay += io.getOptionString() + "\n";
                        }
                    }

                    if (daPhaLe.template.type == 30) {
                        for (ItemOption io : daPhaLe.itemOptions) {
                            npcSay += "|7|" + io.getOptionString() + "\n";
                        }
                    } else {
                        int optionId = CombineSystem.getOptionDaPhaLe(daPhaLe);
                        var optTemplate = optionId >= 0 ? ItemService.gI().getItemOptionTemplate(optionId) : null;
                        if (optTemplate == null) {
                            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                    "Đá pha lê không hợp lệ", "Đóng");
                            return;
                        }
                        npcSay += "|7|" + optTemplate.name
                                .replaceAll("#", CombineSystem.getParamDaPhaLe(daPhaLe) + "") + "\n";
                    }
                    npcSay += "|1|Cần " + Util.numberToMoney(player.combineNew.gemCombine) + " ngọc";
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.MENU_START_COMBINE, npcSay,
                            "Nâng cấp\ncần " + player.combineNew.gemCombine + " ngọc");
                } else {
                    CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Cần 1 trang bị có lỗ sao pha lê và 1 loại đá pha lê để ép vào, và lỗ sao tối đa là 9", "Đóng");
                }
            } else {
                CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                        "Cần 1 trang bị có lỗ sao pha lê và 1 loại đá pha lê để ép vào", "Đóng");
            }
        } else {
            CombineService.gI().baHatMit.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                    "Cần 1 trang bị có lỗ sao pha lê và 1 loại đá pha lê để ép vào", "Đóng");
        }
    }

    public static void epSaoTrangBi(Player player) {
        if (player.combineNew.itemsCombine.size() == 2) {
            Item trangBi = null;
            Item daPhaLe = null;

            for (Item item : player.combineNew.itemsCombine) {
                if (item == null || !item.isNotNullItem()) {
                    continue;
                }
                if (CombineSystem.isTrangBiPhaLeHoa(item)) {
                    trangBi = item;
                } else if (CombineSystem.isDaPhaLe(item)) {
                    daPhaLe = item;
                }
            }

            if (trangBi == null || daPhaLe == null) {
                return;
            }

            int star = 0;
            int starEmpty = 0;
            ItemOption optionStar = null;

            for (ItemOption io : trangBi.itemOptions) {
                if (io == null || io.optionTemplate == null) {
                    continue;
                }
                if (io.optionTemplate.id == 102) {
                    star = io.param;
                    optionStar = io;
                } else if (io.optionTemplate.id == 107) {
                    starEmpty = io.param;
                }
            }

            if (starEmpty > 9) {
                Service.gI().sendThongBao(player, "Lỗ sao pha lê tối đa là 9");
                return;
            }

            if (star >= starEmpty) {
                Service.gI().sendThongBao(player, "Không thể ép sao cao hơn lỗ");
                return;
            }

            if (star >= 7 && starEmpty >= 8 && !CombineService.gI().CheckSlot(trangBi, star + 1)) {
                Service.gI().sendThongBao(player, "Cần cường hóa lỗ sao pha lê này trước");
                return;
            }

            int gem = CombineSystem.getGemEpSao(star);
            if (gem <= 0) {
                return;
            }
            if (player.inventory.gem < gem) {
                Service.gI().sendThongBao(player, "Không đủ ngọc để thực hiện");
                return;
            }

            int optionId = CombineSystem.getOptionDaPhaLe(daPhaLe);
            int param = CombineSystem.getParamDaPhaLe(daPhaLe);
            if (optionId < 0 || param < 0) {
                Service.gI().sendThongBao(player, "Đá pha lê không hợp lệ");
                return;
            }

            player.inventory.subGem(gem);
            int currentSlot = star + 1;
            boolean shouldSplitOption;

            if (currentSlot == 8 || currentSlot == 9) {
                shouldSplitOption = true;
            } else {
                shouldSplitOption = false;
            }

            if (shouldSplitOption) {
                trangBi.itemOptions.add(new ItemOption(optionId, param));
            } else {
                boolean merged = false;
                for (ItemOption io : trangBi.itemOptions) {
                    if (io != null && io.optionTemplate != null && io.optionTemplate.id == optionId) {
                        io.param = (int) Math.min(Integer.MAX_VALUE, (long) io.param + param);
                        merged = true;
                        break;
                    }
                }
                if (!merged) {
                    trangBi.itemOptions.add(new ItemOption(optionId, param));
                }
            }

            if (daPhaLe.isHaveOption(30) && !trangBi.isHaveOption(30)) {
                trangBi.itemOptions.add(new ItemOption(30, 0));
            }

            if (optionStar != null) {
                optionStar.param += 1;
            } else {
                trangBi.itemOptions.add(new ItemOption(102, 1));
            }

            InventoryService.gI().subQuantityItemsBag(player, daPhaLe, 1);
            CombineService.gI().sendEffectSuccessCombine(player);
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendMoney(player);
            CombineService.gI().reOpenItemCombine(player);
            player.combineNew.itemsCombine.clear();
        }
    }

}
