package services;

import database.HistoryEconomyDAO;
import managers.GiftCodeManager;
import player_system.GiftCode;
import item.Item;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import player.Inventory;
import player.Player;
import map.service.NpcService;
import shop.ItemShop;
import shop.Shop;

/**
 *
 * @author By beardev
 * 
 */

public class GiftCodeService {

    private static GiftCodeService instance;

    public static GiftCodeService gI() {
        if (instance == null) {
            instance = new GiftCodeService();
        }
        return instance;
    }

    public void giftCode(Player player, String code) {
        if (player == null || code == null) {
            return;
        }
        GiftCode giftcode;
        boolean expired = false;
        boolean grantAborted = false;
        boolean moneyChanged = false;
        boolean needSendBags = false;
        String textGift = null;
        boolean bagFull = false;
        synchronized (player.inventory) {
            giftcode = GiftCodeManager.gI().checkUseGiftCode(player, code);
            if (giftcode != null) {
                if (giftcode.timeCode()) {
                    expired = true;
                    GiftCodeManager.gI().rollbackUseGiftCode(player, giftcode, code);
                } else {
                    long prevGold = player.inventory.gold;
                    int prevGem = player.inventory.gem;
                    int prevRuby = player.inventory.ruby;
                    List<Item> bagSnap = InventoryService.gI().copyItemsBag(player);
                    try {
                        Set<Integer> keySet = giftcode.detail.keySet();
                        textGift = "|0|Bạn vừa nhận được:\b";
                        for (Integer key : keySet) {
                            int idItem = key;
                            int quantity = giftcode.detail.get(key);
                            if (quantity <= 0) {
                                continue;
                            }

                            switch (idItem) {
                                case -1 -> {
                                    player.inventory.gold = Math.min(player.inventory.gold + (long) quantity, Inventory.LIMIT_GOLD);
                                    moneyChanged = true;
                                    textGift += "|2|" + quantity + " vàng\b";
                                }
                                case -2 -> {
                                    player.inventory.gem = (int) Math.min((long) player.inventory.gem + quantity, 200000000L);
                                    moneyChanged = true;
                                    textGift += "|3|" + quantity + " ngọc\b";
                                }
                                case -3 -> {
                                    player.inventory.ruby = (int) Math.min((long) player.inventory.ruby + quantity, 200000000L);
                                    moneyChanged = true;
                                    textGift += "|4|" + quantity + " ngọc khóa\b";
                                }
                                default -> {
                                    Item itemGift = ItemService.gI().createNewItem((short) idItem, quantity);
                                    if (itemGift != null && itemGift.template != null) {
                                        if (itemGift.template.id == 457) {
                                            itemGift.itemOptions.add(new Item.ItemOption(30, 0));
                                        } else {
                                            itemGift.itemOptions = cloneOptions(giftcode.option.get(key));
                                        }
                                        if (InventoryService.gI().addItemBag(player, itemGift)) {
                                            textGift += "|1|x" + quantity + " " + itemGift.template.name + "\b";
                                        } else {
                                            bagFull = true;
                                            grantAborted = true;
                                            player.inventory.gold = prevGold;
                                            player.inventory.gem = prevGem;
                                            player.inventory.ruby = prevRuby;
                                            player.inventory.itemsBag = bagSnap;
                                            moneyChanged = false;
                                            needSendBags = false;
                                            GiftCodeManager.gI().rollbackUseGiftCode(player, giftcode, code);
                                            break;
                                        }
                                    }
                                }
                            }
                            if (grantAborted) {
                                break;
                            }
                        }
                        if (!grantAborted) {
                            needSendBags = true;
                        }
                    } catch (Exception e) {
                        grantAborted = true;
                        player.inventory.gold = prevGold;
                        player.inventory.gem = prevGem;
                        player.inventory.ruby = prevRuby;
                        player.inventory.itemsBag = bagSnap;
                        moneyChanged = false;
                        needSendBags = false;
                        GiftCodeManager.gI().rollbackUseGiftCode(player, giftcode, code);
                        e.printStackTrace();
                    }
                }
            }
        }
        if (giftcode != null && !expired && !grantAborted) {
            GiftCodeManager.gI().updateGiftCode(giftcode);
            int accId = player.session != null ? player.session.userId : 0;
            String cleanReward = textGift != null
                    ? textGift.replaceAll("\\|\\d+\\|", "").replace("\b", "; ").trim()
                    : "";
            HistoryEconomyDAO.insertAsync(
                    "GIFTCODE_REDEEM",
                    player.id,
                    player.name,
                    accId,
                    0L,
                    code,
                    -1,
                    "Giftcode " + code,
                    1,
                    "FREE",
                    0L,
                    cleanReward
            );
        }
        if (giftcode == null) {
            if (GiftCodeManager.gI().containsCode(code)) {
                return;
            }
            if (event.EventManager.isFeatureEnabledFor(event.EventManager.FEATURE_GIFTCODE_CAMPAIGN, player)) {
                try {
                    GiftCodeCampaignService.RedeemResult res = GiftCodeCampaignService.gI().redeemCode(player, code, "IN_GAME");
                    Service.gI().sendThongBaoOK(player, res.message);
                    return;
                } catch (Exception ignored) {
                }
            }
            Service.gI().sendThongBao(player, "Code không chính xác!");
        } else if (expired) {
            Service.gI().sendThongBao(player, "Code đã hết hạn");
        } else if (grantAborted) {
            if (bagFull) {
                Service.gI().sendThongBao(player, "Hành trang không đủ ô trống để nhận toàn bộ Giftcode!");
            } else {
                Service.gI().sendThongBao(player, "Có lỗi khi nhận thưởng Giftcode, vui lòng thử lại!");
            }
        } else {
            if (moneyChanged) {
                Service.gI().sendMoney(player);
            }
            if (needSendBags) {
                InventoryService.gI().sendItemBags(player);
            }
            NpcService.gI().createTutorial(player, 1139, textGift);
        }
    }

    private ArrayList<Item.ItemOption> cloneOptions(ArrayList<Item.ItemOption> source) {
        ArrayList<Item.ItemOption> cloned = new ArrayList<>();
        if (source != null) {
            for (Item.ItemOption opt : source) {
                if (opt != null && opt.optionTemplate != null) {
                    cloned.add(new Item.ItemOption(opt.optionTemplate.id, opt.param));
                }
            }
        }
        return cloned;
    }

}
