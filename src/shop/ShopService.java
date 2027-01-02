package shop;

import consts.ConstAchievement;
import item.Item;
import player.Inventory;
import player.Player;
import shop.ItemShop;
import shop.Shop;
import shop.TabShop;
import network.Message;
import item.Item.ItemOption;
import java.util.ArrayList;
import server.Manager;
import services.InventoryService;
import utils.Logger;
import utils.Util;
import java.util.List;
import npc.MagicTree;
import player_badges.BadgesData;
import player_badges.BadgesService;
import player_badges.BagesTemplate;
import services.AchievementService;
import services.ItemService;
import services.Service;
import services_func.Input;
import services_func.BuyBackService;
import services_func.UseItem;
import map.service.NpcService;
import task.BadgesTaskService;
import utils.SkillUtil;
import utils.TimeUtil;

/**
 *
 * @author By beardev
 *
 */
public class ShopService {

    public static final long GOLD_PER_THOI_VANG = 37_000_000L;
    public static final long GOLD_PER_THOI_VANG_NRJ = 195_000_000L;

    private static final byte COST_GOLD = 0;
    private static final byte COST_GEM = 1;
    private static final byte COST_RUBY = 3;
    private static final byte COST_COUPON = 4;

    private static final byte NORMAL_SHOP = 0;
    private static final byte SPEC_SHOP = 3;
    private static final byte KINANG_SHOP = 1;

    private static ShopService I;

    public static ShopService gI() {
        if (ShopService.I == null) {
            ShopService.I = new ShopService();
        }
        return ShopService.I;
    }

    public void opendShop(Player player, String tagName, boolean allGender) {
        if (tagName.equals("ITEMS_LUCKY_ROUND")) {
            openShopType4(player, tagName, player.inventory.itemsBoxCrackBall);
            return;
        } else if (tagName.equals("ITEMS_DABAN")) {
            openShopType8(player, tagName, player.inventory.itemsDaBan);
            return;
        }
        try {
            Shop shop = this.getShop(tagName);
            shop = this.resolveShop(player, shop, allGender);
            for (TabShop tabShop : shop.tabShops) {
                for (ItemShop item : tabShop.itemShops) {
                    switch (item.temp.id) {
                        case 1627:// hành trang
                            if (player.inventory.itemsBag.size() >= 35) {
                                item.cost = ((player.inventory.itemsBag.size() - 35) + 1) * 2;
                            } else {
                                item.cost = 1;
                            }
                            break;
                    }
                }
            }
            switch (shop.typeShop) {
                case KINANG_SHOP:
                    openShopType1(player, shop);
                    break;
                case NORMAL_SHOP:
                    openShopType0(player, shop);
                    break;
                case SPEC_SHOP:
                    openShopType3(player, shop);
                    break;
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            Service.gI().sendThongBao(player, ex.getMessage());
        }
    }

    private Shop getShop(String tagName) throws Exception {
        for (Shop s : Manager.SHOPS) {
            if (s.tagName != null && s.tagName.equals(tagName)) {
                return s;
            }
        }
        throw new Exception("Shop " + tagName + " không tồn tại!");
    }

    private Shop resolveShop(Player player, Shop shop, boolean allGender) {
        if (shop.tagName != null && (shop.tagName.equals("BUA_1H") || shop.tagName.equals("BUA_8H") || shop.tagName.equals("BUA_1M"))) {
            return this.resolveShopBua(player, new Shop(shop));
        }
        return allGender ? new Shop(shop) : new Shop(shop, player);
    }

    private Shop resolveShopBua(Player player, Shop s) {
        for (TabShop tabShop : s.tabShops) {
            for (ItemShop item : tabShop.itemShops) {
                long min = 0;
                switch (item.temp.id) {
                    case 213:
                        long timeTriTue = player.charms.tdTriTue;
                        long current = System.currentTimeMillis();
                        min = (timeTriTue - current) / 60000;

                        break;
                    case 214:
                        min = (player.charms.tdManhMe - System.currentTimeMillis()) / 60000;
                        break;
                    case 215:
                        min = (player.charms.tdDaTrau - System.currentTimeMillis()) / 60000;
                        break;
                    case 216:
                        min = (player.charms.tdOaiHung - System.currentTimeMillis()) / 60000;
                        break;
                    case 217:
                        min = (player.charms.tdBatTu - System.currentTimeMillis()) / 60000;
                        break;
                    case 218:
                        min = (player.charms.tdDeoDai - System.currentTimeMillis()) / 60000;
                        break;
                    case 219:
                        min = (player.charms.tdThuHut - System.currentTimeMillis()) / 60000;
                        break;
                    case 522:
                        min = (player.charms.tdDeTu - System.currentTimeMillis()) / 60000;
                        break;
                    case 671:
                        min = (player.charms.tdTriTue3 - System.currentTimeMillis()) / 60000;
                        break;
                    case 672:
                        min = (player.charms.tdTriTue4 - System.currentTimeMillis()) / 60000;
                        break;
                }
                if (min > 0) {
                    item.options.clear();
                    if (min >= 1440) {
                        item.options.add(new Item.ItemOption(63, (int) min / 1440));
                    } else if (min >= 60) {
                        item.options.add(new Item.ItemOption(64, (int) min / 60));
                    } else {
                        item.options.add(new Item.ItemOption(65, (int) min));
                    }
                }
            }
        }
        return s;
    }

    private void openShopType0(Player player, Shop shop) {
        if (shop != null) {
            player.idMark.setShopOpen(shop);
            player.idMark.setTagNameShop(shop.tagName);
            Message msg = null;
            try {
                msg = new Message(-44);
                msg.writer().writeByte(NORMAL_SHOP);
                int tabCount = Math.min(127, shop.tabShops.size());
                msg.writer().writeByte(tabCount);
                for (int t = 0; t < tabCount; t++) {
                    TabShop tab = shop.tabShops.get(t);
                    msg.writer().writeUTF(tab.name);
                    List<ItemShop> validItems = new ArrayList<>();
                    for (ItemShop itemShop : tab.itemShops) {
                        if (validItems.size() >= 127) {
                            break;
                        }
                        if (itemShop != null && itemShop.temp != null
                                && (itemShop.typeSell == COST_GOLD
                                || itemShop.typeSell == COST_GEM
                                || itemShop.typeSell == COST_RUBY
                                || itemShop.typeSell == COST_COUPON)) {
                            validItems.add(itemShop);
                        }
                    }
                    msg.writer().writeByte(validItems.size());
                    for (ItemShop itemShop : validItems) {
                        msg.writer().writeShort(itemShop.temp.id);
                        if (itemShop.typeSell == COST_GOLD) {
                            msg.writer().writeInt(itemShop.cost);
                            msg.writer().writeInt(0);
                        } else if (itemShop.typeSell == COST_GEM) {
                            msg.writer().writeInt(0);
                            msg.writer().writeInt(itemShop.cost);
                        } else if (itemShop.typeSell == COST_RUBY) {
                            msg.writer().writeInt(0);
                            msg.writer().writeInt(itemShop.cost);
                        } else if (itemShop.typeSell == COST_COUPON) {
                            msg.writer().writeInt(0);
                            msg.writer().writeInt(itemShop.cost);
                        }
                        List<Item.ItemOption> displayOpts = getDisplayShopOptions(itemShop);
                        int optCount = Math.min(127, displayOpts.size());
                        msg.writer().writeByte(optCount);
                        for (int oi = 0; oi < optCount; oi++) {
                            Item.ItemOption option = displayOpts.get(oi);
                            msg.writer().writeByte(option.optionTemplate.id);
                            msg.writer().writeShort(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, option.param)));
                        }
                        msg.writer().writeByte(itemShop.isNew ? 1 : 0);
                        if (itemShop.temp.type == 5 && itemShop.temp.head != -1) {
                            msg.writer().writeByte(1);
                            msg.writer().writeShort(itemShop.temp.head);
                            msg.writer().writeShort(itemShop.temp.body);
                            msg.writer().writeShort(itemShop.temp.leg);
                            msg.writer().writeShort(-1);
                        } else {
                            msg.writer().writeByte(0);
                        }
                    }
                }
                player.sendMessage(msg);
            } catch (Exception e) {
                Logger.logException(ShopService.class, e);
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
    }

    private List<Item.ItemOption> getDisplayShopOptions(ItemShop itemShop) {
        if (itemShop == null) {
            return new ArrayList<>();
        }
        if (itemShop.options != null && !itemShop.options.isEmpty()) {
            return itemShop.options;
        }
        if (itemShop.temp != null && itemShop.temp.type == 36) {
            BagesTemplate tpl = BagesTemplate.fineBadgesbyIdItem(itemShop.temp.id);
            if (tpl != null && tpl.options != null && !tpl.options.isEmpty()) {
                List<Item.ItemOption> filled = new ArrayList<>();
                for (Item.ItemOption io : tpl.options) {
                    if (io != null && io.optionTemplate != null && io.optionTemplate.id != 93) {
                        filled.add(new Item.ItemOption(io.optionTemplate.id, io.param));
                    }
                }
                filled.add(new Item.ItemOption(30, 0));
                return filled;
            }
        }
        return itemShop.options != null ? itemShop.options : new ArrayList<>();
    }

    private void openShopDanhHieu(Player player, Shop shop) {
        if (shop != null) {
            player.idMark.setShopOpen(shop);
            player.idMark.setTagNameShop(shop.tagName);
            Message msg = null;
            try {
                msg = new Message(-44);
                msg.writer().writeByte(NORMAL_SHOP);
                int tabCount = Math.min(127, shop.tabShops.size());
                msg.writer().writeByte(tabCount);
                for (int t = 0; t < tabCount; t++) {
                    TabShop tab = shop.tabShops.get(t);
                    msg.writer().writeUTF(tab.name);
                    List<ItemShop> validItems = new ArrayList<>();
                    for (ItemShop itemShop : tab.itemShops) {
                        if (validItems.size() >= 127) {
                            break;
                        }
                        if (itemShop != null && itemShop.temp != null
                                && (itemShop.typeSell == COST_GOLD
                                || itemShop.typeSell == COST_GEM
                                || itemShop.typeSell == COST_RUBY
                                || itemShop.typeSell == COST_COUPON)) {
                            validItems.add(itemShop);
                        }
                    }
                    msg.writer().writeByte(validItems.size());
                    for (ItemShop itemShop : validItems) {
                        msg.writer().writeShort(itemShop.temp.id);
                        if (itemShop.typeSell == COST_GOLD) {
                            msg.writer().writeInt(itemShop.cost);
                            msg.writer().writeInt(0);
                        } else if (itemShop.typeSell == COST_GEM) {
                            msg.writer().writeInt(0);
                            msg.writer().writeInt(itemShop.cost);
                        } else if (itemShop.typeSell == COST_RUBY) {
                            msg.writer().writeInt(0);
                            msg.writer().writeInt(itemShop.cost);
                        } else if (itemShop.typeSell == COST_COUPON) {
                            msg.writer().writeInt(0);
                            msg.writer().writeInt(itemShop.cost);
                        }
                        List<Item.ItemOption> displayOpts = getDisplayShopOptions(itemShop);
                        int optCount = Math.min(127, displayOpts.size());
                        msg.writer().writeByte(optCount);
                        for (int oi = 0; oi < optCount; oi++) {
                            Item.ItemOption option = displayOpts.get(oi);
                            msg.writer().writeByte(option.optionTemplate.id);
                            msg.writer().writeShort(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, option.param)));
                        }
                        msg.writer().writeByte(itemShop.isNew ? 1 : 0);
                        if (itemShop.temp.type == 5 && itemShop.temp.head != -1) {
                            msg.writer().writeByte(1);
                            msg.writer().writeShort(itemShop.temp.head);
                            msg.writer().writeShort(itemShop.temp.body);
                            msg.writer().writeShort(itemShop.temp.leg);
                            msg.writer().writeShort(-1);
                        } else {
                            msg.writer().writeByte(0);
                        }
                    }

                }
                player.sendMessage(msg);
            } catch (Exception e) {
                Logger.logException(ShopService.class, e);
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
    }

    private void openShopType1(Player player, Shop shop) {
        if (shop != null) {
            player.idMark.setShopOpen(shop);
            player.idMark.setTagNameShop(shop.tagName);
            Message msg = null;
            try {
                msg = new Message(-44);
                msg.writer().writeByte(KINANG_SHOP);
                msg.writer().writeByte(shop.tabShops.size());
                for (TabShop tab : shop.tabShops) {
                    msg.writer().writeUTF(tab.name);
                    msg.writer().writeByte(tab.itemShops.size());
                    for (ItemShop itemShop : tab.itemShops) {
                        msg.writer().writeShort(itemShop.temp.id);
                        byte level = itemShop.getLevelSkill();

                        var skillTemplateId = SkillUtil.getTempSkillSkillByItemID(itemShop.temp.id);
                        var skillTemplate = SkillUtil.findSkillTemplate(skillTemplateId);
                        long costPotential = (skillTemplate != null && skillTemplate.skillss != null && level > 0)
                                ? skillTemplate.skillss.stream()
                                        .filter(s -> s.point == level)
                                        .findFirst()
                                        .map(s -> s.powRequire)
                                        .orElse(0L)
                                : 0L;
                        msg.writer().writeLong(costPotential);

                        msg.writer().writeByte(itemShop.options.size());
                        for (Item.ItemOption option : itemShop.options) {
                            msg.writer().writeByte(option.optionTemplate.id);
                            msg.writer().writeShort(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, option.param)));
                        }
                        msg.writer().writeByte(itemShop.isNew ? 1 : 0);

                        msg.writer().writeByte(0);

                    }
                }
                player.sendMessage(msg);
            } catch (Exception e) {
                Logger.logException(ShopService.class, e);
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
    }

    private void openShopType3(Player player, Shop shop) {
        player.idMark.setShopOpen(shop);
        player.idMark.setTagNameShop(shop.tagName);
        if (shop != null) {
            Message msg = null;
            try {
                msg = new Message(-44);
                msg.writer().writeByte(SPEC_SHOP);
                msg.writer().writeByte(shop.tabShops.size());
                for (TabShop tab : shop.tabShops) {
                    msg.writer().writeUTF(tab.name);
                    msg.writer().writeByte(tab.itemShops.size());
                    for (ItemShop itemShop : tab.itemShops) {
                        msg.writer().writeShort(itemShop.temp.id);
                        msg.writer().writeShort(itemShop.iconSpec);
                        msg.writer().writeInt(itemShop.cost);
                        msg.writer().writeByte(itemShop.options.size());
                        for (Item.ItemOption option : itemShop.options) {
                            msg.writer().writeByte(option.optionTemplate.id);
                            msg.writer().writeShort(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, option.param)));
                        }
                        msg.writer().writeByte(itemShop.isNew ? 1 : 0);
                        if (itemShop.temp.type == 5 && itemShop.temp.head != -1) {
                            msg.writer().writeByte(1);
                            msg.writer().writeShort(itemShop.temp.head);
                            msg.writer().writeShort(itemShop.temp.body);
                            msg.writer().writeShort(itemShop.temp.leg);
                            msg.writer().writeShort(-1);
                        } else {
                            msg.writer().writeByte(0);
                        }
                    }
                }
                player.sendMessage(msg);
            } catch (Exception e) {
                Logger.logException(ShopService.class, e);
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
    }

    private void openShopType4(Player player, String tagName, List<Item> items) {
        if (items == null) {
            return;
        }
        player.idMark.setTagNameShop(tagName);
        Message msg = null;
        try {
            msg = new Message(-44);
            msg.writer().writeByte(4);
            msg.writer().writeByte(1);
            msg.writer().writeUTF("Phần\nthưởng");
            int limit = Math.min(127, items.size());
            msg.writer().writeByte(limit);
            for (int i = 0; i < limit; i++) {
                Item item = items.get(i);
                msg.writer().writeShort(item.template.id);
                msg.writer().writeUTF("|7| LUCKY REWARD");
                msg.writer().writeByte(item.itemOptions.size() + 1);
                for (Item.ItemOption io : item.itemOptions) {
                    msg.writer().writeByte(io.optionTemplate.id);
                    msg.writer().writeShort(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, io.param)));
                }
                //số lượng
                msg.writer().writeByte(31);
                msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, item.quantity)));
                //
                msg.writer().writeByte(1);
                if (item.template.type == 5) {
                    msg.writer().writeByte(1);
                    msg.writer().writeShort(item.template.head);
                    msg.writer().writeShort(item.template.body);
                    msg.writer().writeShort(item.template.leg);
                    msg.writer().writeShort(-1);
                } else {
                    msg.writer().writeByte(0);
                }
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private void openShopType8(Player player, String tagName, List<Item> items) {
        if (items == null) {
            return;
        }
        player.idMark.setTagNameShop(tagName);
        Message msg = null;
        try {
            msg = new Message(-44);
            msg.writer().writeByte(8);
            msg.writer().writeByte(1);
            msg.writer().writeUTF("Mua lại");
            int limit = Math.min(127, items.size());
            msg.writer().writeByte(limit);
            for (int i = 0; i < limit; i++) {
                Item item = items.get(i);
                int giamualaingoc = item.template.gem / 2;
                long halfGold = item.template.gold / 2L;
                int giamualaivang = giamualaingoc == 0 ? (int) Math.min(Integer.MAX_VALUE, halfGold > 0 ? halfGold : (long) item.quantity * 100L) : 0;
                msg.writer().writeShort(item.template.id);
                msg.writer().writeInt(giamualaivang);
                msg.writer().writeInt(giamualaingoc);
                msg.writer().writeInt(item.quantity);
                msg.writer().writeByte(item.itemOptions.size());
                for (Item.ItemOption io : item.itemOptions) {
                    msg.writer().writeByte(io.optionTemplate.id);
                    msg.writer().writeShort(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, io.param)));
                }
                msg.writer().writeByte(0);
                if (item.template.type == 5) {
                    msg.writer().writeByte(1);
                    msg.writer().writeShort(item.template.head);
                    msg.writer().writeShort(item.template.body);
                    msg.writer().writeShort(item.template.leg);
                    msg.writer().writeShort(-1);
                } else {
                    msg.writer().writeByte(0);
                }
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void takeItem(Player player, byte type, int tempId) {
        String tagName = player.idMark.getTagNameShop();
        if (tagName == null || tagName.length() <= 0) {
            return;
        }
        if (tagName.equals("ITEMS_LUCKY_ROUND")) {
            getItemSideBoxLuckyRound(player, player.inventory.itemsBoxCrackBall, type, tempId);
            return;
        } else if (tagName.equals("ITEMS_REWARD")) {
            return;
        } else if (tagName.equals("ITEMS_DABAN")) {
            buyItemDaBan(player, player.inventory.itemsDaBan, type, tempId);
            return;
        } else if (tagName.equals("BILL")) {
            buyItemHD(player, tempId);
            return;
        }

        if (player.idMark.getShopOpen() == null) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        if (tagName.equals("BUA_1H") || tagName.equals("BUA_8H") || tagName.equals("BUA_1M")) {
            buyItemBua(player, tempId);
        } else if (tagName.equals("SANTA_HEAD")) {
            Shop shop = player.idMark.getShopOpen();
            if (shop == null) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            ItemShop is = shop.getItemShop(tempId);
            if (is == null || is.temp == null || is.cost < 0) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            Item itS = ItemService.gI().createNewItem((short) is.temp.id);
            if (itS == null || itS.template == null) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            synchronized (player.inventory) {
                if (is.cost > 0 && !subMoneyByItemShop(player, is)) {
                    return;
                }
                player.head = (short) itS.template.head;
            }
            Service.gI().Send_Caitrang(player);
            Service.gI().point(player);
            Service.gI().sendThongBao(player, "Đổi kiểu tóc thành công");
        } else {
            buyItem(player, tempId);
        }
        Service.gI().sendMoney(player);
    }

    private boolean subMoneyByItemShop(Player player, ItemShop is) {
        if (is == null || is.cost < 0) {
            Service.gI().sendThongBao(player, "Giá vật phẩm không hợp lệ");
            return false;
        }
        int gold = 0;
        int gem = 0;
        int ruby = 0;
        int coupon = 0;
        switch (is.typeSell) {
            case COST_GOLD ->
                gold = is.cost;
            case COST_GEM ->
                gem = is.cost;
            case COST_RUBY ->
                ruby = is.cost;
            case COST_COUPON ->
                coupon = is.cost;
            default -> {
                Service.gI().sendThongBao(player, "Loại tiền tệ không hợp lệ");
                return false;
            }
        }
        if (player.inventory.gold < gold) {
            Service.gI().sendThongBao(player, "Bạn không có đủ vàng");
            return false;
        } else if (player.inventory.gem < gem) {
            Service.gI().sendThongBao(player, "Bạn không có đủ ngọc");
            return false;
        } else if (player.inventory.ruby < ruby) {
            Service.gI().sendThongBao(player, "Bạn không có đủ hồng ngọc");
            return false;
        } else if (player.inventory.coupon < coupon) {
            Service.gI().sendThongBao(player, "Bạn không có đủ điểm");
            return false;
        }
        player.inventory.gold -= gold;
        player.inventory.gem -= gem;
        player.inventory.ruby -= ruby;
        player.inventory.coupon -= coupon;
        return true;
    }

    private boolean subMoneyByItemShopV2(Player player, ItemShop is) {
        if (is == null || is.cost < 0) {
            Service.gI().sendThongBaoOK(player, "Giá vật phẩm không hợp lệ");
            return false;
        }
        int gold = 0;
        int gem = 0;
        int ruby = 0;
        int coupon = 0;
        switch (is.typeSell) {
            case COST_GOLD ->
                gold = is.cost;
            case COST_GEM ->
                gem = is.cost;
            case COST_RUBY ->
                ruby = is.cost;
            case COST_COUPON ->
                coupon = is.cost;
            default -> {
                Service.gI().sendThongBaoOK(player, "Loại tiền tệ không hợp lệ");
                return false;
            }
        }
        if (player.inventory.gold < gold) {
            Service.gI().sendThongBaoOK(player, "Bạn không đủ vàng, còn thiếu " + Util.numberToMoney(gold - player.inventory.gold));
            return false;
        } else if (player.inventory.gem < gem) {
            Service.gI().sendThongBaoOK(player, "Bạn không đủ ngọc, còn thiếu " + Util.numberToMoney(gem - player.inventory.gem));
            return false;
        } else if (player.inventory.ruby < ruby) {
            Service.gI().sendThongBaoOK(player, "Bạn không đủ ngọc, còn thiếu " + Util.numberToMoney(ruby - player.inventory.ruby));
            return false;
        } else if (player.inventory.coupon < coupon) {
            Service.gI().sendThongBaoOK(player, "Bạn không đủ điểm, còn thiếu " + Util.numberToMoney(coupon - player.inventory.coupon));
            return false;
        }
        player.inventory.gold -= gold;
        player.inventory.gem -= gem;
        player.inventory.ruby -= ruby;
        player.inventory.coupon -= coupon;
        Service.gI().sendMoney(player);
        return true;
    }

    private void refundMoneyByItemShop(Player player, ItemShop is) {
        if (is == null || is.cost <= 0) {
            return;
        }
        switch (is.typeSell) {
            case COST_GOLD ->
                player.inventory.gold = Math.min(Inventory.LIMIT_GOLD, player.inventory.gold + is.cost);
            case COST_GEM ->
                player.inventory.gem = (int) Math.min(Integer.MAX_VALUE, (long) player.inventory.gem + is.cost);
            case COST_RUBY ->
                player.inventory.ruby = (int) Math.min(Integer.MAX_VALUE, (long) player.inventory.ruby + is.cost);
            case COST_COUPON ->
                player.inventory.coupon = (int) Math.min(Integer.MAX_VALUE, (long) player.inventory.coupon + is.cost);
        }
        Service.gI().sendMoney(player);
    }

    /**
     * Mua bùa
     *
     * @param player người chơi
     * @param itemTempId id template vật phẩm
     */
    private void buyItemBua(Player player, int itemTempId) {
        Shop shop = player.idMark.getShopOpen();
        if (shop == null) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        ItemShop is = shop.getItemShop(itemTempId);
        if (is == null || is.temp == null) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        synchronized (player.inventory) {
            if (is.temp.type != 13 && InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy");
                return;
            }
            if (!subMoneyByItemShop(player, is)) {
                return;
            }
            Item bua = ItemService.gI().createItemFromItemShop(is);
            if (!InventoryService.gI().addItemBag(player, bua)) {
                refundMoneyByItemShop(player, is);
                Service.gI().sendThongBao(player, "Hành trang đã đầy");
                return;
            }
        }
        InventoryService.gI().sendItemBags(player);
        opendShop(player, shop.tagName, true);
    }

    /**
     * Mua vật phẩm trong cửa hàng
     *
     * @param player người chơi
     * @param itemTempId id template vật phẩm
     */
    private void learnKyNang(Player pl, ItemShop is) {
        if (is == null || is.temp == null || is.temp.name == null || is.temp.name.isEmpty()) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            return;
        }
        if (pl.nPoint.power < is.temp.strRequire) {
            Service.gI().sendThongBao(pl, "Sức mạnh của bạn không đủ");
            return;
        }
        if (pl.nPoint.tiemNang < is.cost) {
            Service.gI().sendThongBao(pl, "Bạn không đủ tiềm năng để học chiêu thức này");
            return;
        }
        var skillRef = SkillUtil.getSkillByItemID(pl, is.temp.id);
        if (skillRef == null || skillRef.template == null) {
            Service.gI().sendThongBao(pl, "Không thể học kỹ năng này");
            return;
        }
        var skillPlayer = pl.playerSkill.getSkillbyId(skillRef.template.id);
        byte level = is.getLevelSkill();
        if (level <= 0) {
            Service.gI().sendThongBao(pl, "Cấp độ kỹ năng không hợp lệ");
            return;
        }
        if (skillPlayer != null) {

            if (skillPlayer.point >= level) {
                Service.gI().sendThongBao(pl, "Bạn đã học kỹ năng này rồi");
                return;

            }
            if (level - skillPlayer.point != 1) {
                Service.gI().sendThongBao(pl, "Bạn chưa thể học kỹ năng này");
                return;
            }
        }
        if (pl.BoughtSkill.contains((int) is.temp.id)) {
            Service.gI().sendThongBao(pl, "Bạn đã học kỹ năng này rồi");
            return;
        }
        ArrayList<String> menu = new ArrayList<>();
        menu.add("Yes");
        menu.add("No");
        String[] menus = menu.toArray(String[]::new);
        long[] time = new long[]{900000, 1800000, 3600000, 86400000, 259200000, 604800000, 1296000000};
        if (level < 1 || level > time.length) {
            Service.gI().sendThongBao(pl, "Cấp độ kỹ năng không hợp lệ");
            return;
        }
        var timeStudy = "";
        var timeLong = time[level - 1];
        switch (level) {
            case 0:
            case 1:
            case 2:
                timeStudy = TimeUtil.convertMillisecondToMinute(timeLong);
                break;
            case 3:
                timeStudy = TimeUtil.convertMillisecondToHour(timeLong);
                break;
            default:
                timeStudy = TimeUtil.convertMillisecondToDay(timeLong);
                break;
        }
        var skillTemplateId = SkillUtil.getTempSkillSkillByItemID(is.temp.id);
        var skillTemplate = SkillUtil.findSkillTemplate(skillTemplateId);
        if (skillTemplate == null || skillTemplate.skillss == null) {
            Service.gI().sendThongBao(pl, "Không tìm thấy thông tin kỹ năng");
            return;
        }

        long potentialLong = skillTemplate.skillss.stream()
                .filter(s -> s.point == level)
                .findFirst()
                .map(s -> s.powRequire)
                .orElse(0L);
        String text = "Con có muốn học kỹ năng " + skillTemplate.name + " cấp " + level + "\nCần " + potentialLong + " điểm tiềm năng và thời gian học là " + timeStudy;
        pl.LearnSkill.ItemTemplateSkillId = is.temp.id;
        pl.LearnSkill.Time = -1;
        pl.LearnSkill.Potential = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, potentialLong));

        NpcService.gI().createMenuConMeo(pl, 671, NpcService.gI().getAvatar(13 + pl.gender), text, menus);
    }

    public void buyItem(Player player, int itemTempId) {
        Shop shop = player.idMark.getShopOpen();
        if (shop == null) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        ItemShop is = shop.getItemShop(itemTempId);
        int[][] listDauThan = {{13, 293}, {60, 294}, {61, 295}, {62, 296}, {63, 297}, {64, 298}, {65, 299}, {352, 596}, {523, 597}};

        if (is == null) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }

        // Đổi bằng phiếu giảm giá
        if (is.tabShop.id == 30) {
            boolean exchanged = false;
            String notify;
            synchronized (player.inventory) {
                if (InventoryService.gI().getCountEmptyBag(player) == 0) {
                    notify = "Hành trang đã đầy";
                } else {
                    Item pGG = InventoryService.gI().findItem(player.inventory.itemsBag, 459);
                    if (pGG != null && pGG.quantity >= 1) {
                        Item item = ItemService.gI().createItemFromItemShop(is);
                        if (!InventoryService.gI().addItemBag(player, item)) {
                            notify = "Hành trang đã đầy";
                        } else {
                            InventoryService.gI().subQuantityItemsBag(player, pGG, 1);
                            exchanged = true;
                            notify = "Đổi thành công " + is.temp.name;
                        }
                    } else {
                        notify = "Bạn không có phiếu giảm giá!";
                    }
                }
            }
            if (exchanged) {
                InventoryService.gI().sendItemBags(player);
            }
            Service.gI().sendThongBao(player, notify);
            return;
        }

        // Đổi danh hiệu
        if (is.tabShop.id == 44) {
            buyDanhHieu(player, is);
            return;
        }

        // Đổi danh hiệu khác
        if (is.tabShop.id == 45) {
            changeDanhHieu(player, is);
            return;
        }

        // Shop chipi (QDDN - iconSpec 14116, điểm sự kiện)
        if (is.tabShop.id == 49) {
            boolean exchanged = false;
            String notify;
            synchronized (player.inventory) {
                if (InventoryService.gI().getCountEmptyBag(player) == 0) {
                    notify = "Hành trang đã đầy";
                } else if (is.cost < 0) {
                    notify = "Giá vật phẩm không hợp lệ!";
                } else if (is.cost > 0 && player.event.getEventPoint() < is.cost) {
                    notify = "Không đủ điểm sự kiện để đổi vật phẩm này!";
                } else {
                    Item item = ItemService.gI().createItemFromItemShop(is);
                    if (Util.isTrue(5, 100)) {
                        item.itemOptions.add(new ItemOption(73, 0)); // HSD vĩnh viễn
                    } else {
                        item.itemOptions.add(new ItemOption(93, Util.nextInt(3, 7))); // HSD 3-7 ngày
                    }
                    if (!InventoryService.gI().addItemBag(player, item)) {
                        notify = "Hành trang đã đầy";
                    } else {
                        if (is.cost > 0) {
                            player.event.subEventPoint(is.cost);
                        }
                        exchanged = true;
                        notify = is.cost > 0
                                ? ("Đã đổi " + is.temp.name + " bằng " + is.cost + " điểm sự kiện.")
                                : ("Nhận thành công " + is.temp.name);
                    }
                }
            }
            if (exchanged) {
                InventoryService.gI().sendItemBags(player);
            }
            Service.gI().sendThongBao(player, notify);
            return;
        }

        // Shop kỹ năng
        if (shop.typeShop == ShopService.KINANG_SHOP) {
            learnKyNang(player, is);
            return;
        }

        // Hành trang đầy
        if (InventoryService.gI().getCountEmptyBag(player) == 0) {
            Service.gI().sendThongBao(player, "Hành trang đã đầy");
            return;
        }

        // Yêu cầu có cải trang Quy Lão Kame
        if (itemTempId == 711 && !InventoryService.gI().findItemSkinQuyLaoKame(player)) {
            Service.gI().sendThongBao(player, "Bạn phải có cải trang thành Quy Lão Kame mới có thể đổi.");
            return;
        }

        // Kiểm tra auto train
        if (itemTempId == 1524 || itemTempId == 1523 || itemTempId == 521) {
            if (!checkAutoTrainPurchase(player, itemTempId)) {
                return;
            }
        }

        // Đổi bằng điểm sự kiện
        if (is.tabShop.id == 59) {
            int eventPointPrice = 0;

            switch (is.temp.id) {
                case 1567:
                case 1731:
                    eventPointPrice = 999;
                    break;
                case 1711:
                    eventPointPrice = 750;
                    break;
                case 1840:
                    eventPointPrice = 99;
                    break;
                case 1713:
                    eventPointPrice = 499;
                    break;
                case 1608:
                    eventPointPrice = 9;
                    break;
                case 1682:
                    eventPointPrice = 499;
                    break;
                case 1698:
                    eventPointPrice = 499;
                    break;
                case 1821:
                    eventPointPrice = 199;
                    break;
                case 1757:
                    eventPointPrice = 99;
                    break;
                case 1592:
                    eventPointPrice = 99;
                    break;
                default:
                    Service.gI().sendThongBao(player, "Vật phẩm này không thể mua bằng điểm sự kiện.");
                    return;
            }

            boolean exchanged = false;
            String notify;
            synchronized (player.inventory) {
                if (InventoryService.gI().getCountEmptyBag(player) == 0) {
                    notify = "Hành trang đã đầy";
                } else if (eventPointPrice <= 0 || player.event.getEventPoint() < eventPointPrice) {
                    notify = "Không đủ điểm sự kiện để mua vật phẩm này!";
                } else {
                    Item item = ItemService.gI().createItemFromItemShop(is);
                    if (!InventoryService.gI().addItemBag(player, item)) {
                        notify = "Hành trang đã đầy";
                    } else {
                        player.event.subEventPoint(eventPointPrice);
                        exchanged = true;
                        notify = "Đã đổi " + is.temp.name + " bằng " + eventPointPrice + " điểm sự kiện.";
                    }
                }
            }
            if (exchanged) {
                InventoryService.gI().sendItemBags(player);
            }
            Service.gI().sendThongBao(player, notify);
            return;
        }
        // Đổi bằng điểm Capsule Bang
        if (is.tabShop.id == 60 || is.tabShop.id == 61 || is.tabShop.id == 62) {
            int capsuleClanPointPrice = 0;

            switch (is.temp.id) {
                case 1794:
                case 1204:
                case 1423:
                case 1438:
                case 1439:
                case 987:
                case 1635:
                    capsuleClanPointPrice = 1;
                    break;
                case 1790:
                    capsuleClanPointPrice = 2;
                    break;
                case 1791:
                    capsuleClanPointPrice = 3;
                    break;
                case 1792:
                    capsuleClanPointPrice = 4;
                    break;
                case 1634:
                    capsuleClanPointPrice = 10;
                    break;
                case 1620:
                case 1748:
                case 1750:
                case 1729:
                case 1727:
                case 1714:
                case 1683:
                case 1682:
                case 1668:
                case 1629:
                case 1630:
                case 1631:
                case 1573:
                case 1550:
                case 1551:
                case 1541:
                case 1563:
                case 1724:
                case 1733:
                case 1734:
                case 1749:
                    capsuleClanPointPrice = 50;
                    break;
                default:
                    capsuleClanPointPrice = -1;
                    break;
            }

            if (capsuleClanPointPrice <= 0) {
                Service.gI().sendThongBao(player, "Vật phẩm này không thể mua bằng điểm Capsule Bang.");
                return;
            }

            clan.Clan clan = player.clan;
            if (clan == null) {
                Service.gI().sendThongBao(player, "Bạn không có trong bang hội!");
                return;
            }

            boolean bought = false;
            boolean bagFull = false;
            Item item = ItemService.gI().createItemFromItemShop(is);
            synchronized (clan) {
                synchronized (player.inventory) {
                    if (player.clan != clan) {
                        Service.gI().sendThongBao(player, "Bạn không có trong bang hội!");
                        return;
                    }
                    if (clan.capsuleClan < capsuleClanPointPrice) {
                        Service.gI().sendThongBao(player, "Bang hội không đủ điểm Capsule Bang để mua vật phẩm này!");
                        return;
                    }
                    if (!InventoryService.gI().addItemBag(player, item)) {
                        bagFull = true;
                    } else {
                        clan.capsuleClan -= capsuleClanPointPrice;
                        bought = true;
                    }
                }
            }
            if (bagFull) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy");
                return;
            }
            if (bought) {
                clan.update();
            }

            InventoryService.gI().sendItemBags(player);

            Service.gI().sendThongBao(player, "Đã đổi " + is.temp.name + " bằng " + capsuleClanPointPrice + " điểm Capsule Bang của bang hội.");
            return;
        }

        // Shop thường / đặc biệt
        boolean bagFull = false;
        boolean bought = false;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) == 0) {
                bagFull = true;
            } else {
                long prevGold = player.inventory.gold;
                int prevGem = player.inventory.gem;
                int prevRuby = player.inventory.ruby;
                int prevCoupon = player.inventory.coupon;
                Item specBagRef = null;
                int specBagIdx = -1;
                short specTemplateId = -1;
                int specQty = 0;
                List<ItemOption> specOptions = null;

                if (shop.typeShop == ShopService.NORMAL_SHOP) {
                    if (!subMoneyByItemShop(player, is)) {
                        return;
                    }
                } else if (shop.typeShop == ShopService.SPEC_SHOP) {
                    short itSpec = ItemService.gI().getItemIdByIcon((short) is.iconSpec);
                    Item itS = ItemService.gI().createNewItem(itSpec);
                    if (itS != null && itS.template != null
                            && itS.template.id != 76 && itS.template.id != 188
                            && itS.template.id != 189 && itS.template.id != 190
                            && itS.template.id != 77) {
                        Item found = InventoryService.gI().findItemBag(player, itSpec);
                        if (found != null && found.isNotNullItem()) {
                            specBagRef = found;
                            specBagIdx = player.inventory.itemsBag.indexOf(found);
                            specTemplateId = found.template.id;
                            specQty = is.cost;
                            specOptions = new ArrayList<>();
                            if (found.itemOptions != null) {
                                for (ItemOption op : found.itemOptions) {
                                    if (op != null && op.optionTemplate != null) {
                                        specOptions.add(new ItemOption(op.optionTemplate.id, op.param));
                                    }
                                }
                            }
                        }
                    }
                    if (!this.subIemByItemShop(player, is)) {
                        return;
                    }
                }

                // Tạo item và xử lý đặc biệt
                Item item = ItemService.gI().createItemFromItemShop(is);
                item = buyMagicPean(player, listDauThan, item);
                if (item.template.id == 1523 || item.template.id == 1524) {
                    item = ItemService.gI().createNewItem((short) 521);
                    for (ItemOption op : is.options) {
                        if (op != null && op.optionTemplate != null) {
                            item.itemOptions.add(new ItemOption(op.optionTemplate.id, op.param));
                        }
                    }
                }
                if (InventoryService.gI().addItemBag(player, item)) {
                    bought = true;
                } else {
                    player.inventory.gold = prevGold;
                    player.inventory.gem = prevGem;
                    player.inventory.ruby = prevRuby;
                    player.inventory.coupon = prevCoupon;
                    if (specBagRef != null && specQty > 0 && specTemplateId >= 0) {
                        if (specBagIdx >= 0 && specBagIdx < player.inventory.itemsBag.size()
                                && player.inventory.itemsBag.get(specBagIdx) == specBagRef
                                && specBagRef.isNotNullItem()) {
                            specBagRef.quantity += specQty;
                        } else if (specBagIdx >= 0 && specBagIdx < player.inventory.itemsBag.size()
                                && (player.inventory.itemsBag.get(specBagIdx) == null
                                || !player.inventory.itemsBag.get(specBagIdx).isNotNullItem())) {
                            Item restored = ItemService.gI().createNewItem(specTemplateId, specQty);
                            if (restored != null) {
                                restored.itemOptions.clear();
                                if (specOptions != null) {
                                    restored.itemOptions.addAll(specOptions);
                                }
                                player.inventory.itemsBag.set(specBagIdx, restored);
                            }
                        } else {
                            Item restored = ItemService.gI().createNewItem(specTemplateId, specQty);
                            if (restored != null) {
                                restored.itemOptions.clear();
                                if (specOptions != null) {
                                    restored.itemOptions.addAll(specOptions);
                                }
                                InventoryService.gI().addItemBag(player, restored);
                            }
                        }
                    }
                    bagFull = true;
                }
            }
        }
        if (bagFull) {
            Service.gI().sendThongBao(player, "Hành trang đã đầy");
            return;
        }
        if (bought) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Mua thành công " + is.temp.name);
            if (itemTempId == 1523 || itemTempId == 1524 || itemTempId == 521) {
                updateAutoTrainPurchase(player, itemTempId);
            }
        }
    }

    private boolean checkAutoTrainPurchase(Player player, int itemTempId) {
        int autoTrainState = player.autoTrainState;
        if (itemTempId == 1524 && autoTrainState != 2) {
            Service.gI().sendThongBao(player, "Bạn cần mua Tự động luyện tập 2 trước!");
            return false;
        } else if (itemTempId == 1523 && autoTrainState != 1) {  // sửa lại thành 'else if'
            Service.gI().sendThongBao(player, "Bạn cần mua Tự động luyện tập 1 trước!");
            return false;
        }

        return true;
    }

    private void updateAutoTrainPurchase(Player player, int itemTempId) {

        if (itemTempId == 1524) {
            player.autoTrainState = 0;

        } // Nếu mua Tự động luyện tập 1 (với ID 521)
        else if (itemTempId == 521) {
            // Nếu player đã có autoTrainState = 2, không thay đổi trạng thái nữa
            if (player.autoTrainState != 2) {
                player.autoTrainState = 1;
            }
        } else if (itemTempId == 1523) {
            player.autoTrainState = 2;
        }
    }

    private void buyDanhHieu(Player pl, ItemShop is) {
        if (is == null || is.temp == null || is.cost < 0) {
            Service.gI().sendThongBao(pl, "Danh hiệu không hợp lệ");
            return;
        }
        int idEffect = BagesTemplate.fineIdEffectbyIdItem(is.temp.id);
        if (idEffect == -1) {
            Service.gI().sendThongBao(pl, "Danh hiệu không hợp lệ");
            return;
        }
        int percent = BadgesTaskService.sendPercenBadgesTask(pl, idEffect);

        if (percent < 100) {
            if ((is.temp.id == 1998 || is.temp.id == 1999)
                    && InventoryService.gI().findItemBag(pl, is.temp.id) != null) {
                Service.gI().sendThongBao(pl,
                        "Hãy bấm Sử dụng trực tiếp [" + is.temp.name + "] trong Hành trang để kích hoạt danh hiệu!");
                return;
            }
            Service.gI().sendThongBao(pl, "Bạn chưa mở khóa danh hiệu này");
            return;
        }

        synchronized (pl.inventory) {
            synchronized (pl.dataBadges) {
                for (BadgesData badge : pl.dataBadges) {
                    if (badge.idBadGes == idEffect) {
                        Service.gI().sendThongBao(pl, "Bạn đã sở hữu danh hiệu này rồi");
                        return;
                    }
                }
                if (is.cost > 0 && !subMoneyByItemShop(pl, is)) {
                    return;
                }
                BadgesData danhHieu = new BadgesData(pl, idEffect, 30);
                pl.dataBadges.add(danhHieu);
            }
        }
        Service.gI().sendMoney(pl);

        BagesTemplate template = BagesTemplate.fineBadgesbyIdItem(is.temp.id);
        String badgeName = template != null ? template.NAME : "không rõ";

        Service.gI().sendThongBao(pl, "Bạn đã nhận được danh hiệu " + badgeName);
    }

    private void changeDanhHieu(Player pl, ItemShop is) {
        if (pl.lastTimeChangeBadges - System.currentTimeMillis() > 0) {
            Service.gI().sendThongBao(pl, "Vui lòng đợi " + (pl.lastTimeChangeBadges - System.currentTimeMillis()) / 1000 + " giây nữa");
            return;
        }
        int idEffect = BagesTemplate.fineIdEffectbyIdItem(is.temp.id);
        if (idEffect == -1) {
            Service.gI().sendThongBao(pl, "Danh hiệu không hợp lệ");
            return;
        }
        if (pl.badges.idBadges == idEffect) {
            Service.gI().sendThongBao(pl, "Danh hiệu đang được sữ dụng, hãy chọn danh hiệu khác");
            pl.lastTimeChangeBadges = System.currentTimeMillis() + 3000;
            return;
        }
        BadgesService.turnOnBadges(pl, idEffect);
        if (pl.badges != null) {
            pl.badges.idBadges = idEffect;
            pl.badges.lastTimeSendBadges = System.currentTimeMillis();
        }
        Service.gI().sendBadgesPlayer(pl, 5, idEffect);
        Service.gI().sendThongBao(pl, "Đã đổi danh hiệu sang " + is.temp.name);
        pl.lastTimeChangeBadges = System.currentTimeMillis() + 3000;
        pl.nPoint.calPoint();
        pl.nPoint.setHp(pl.nPoint.hpMax);
        pl.nPoint.setMp(pl.nPoint.mpMax);
        pl.nPoint.setDame(pl.nPoint.dame);
        Service.gI().point(pl);
        Service.gI().Send_Info_NV(pl);
    }

    private boolean subIemByItemShop(Player pl, ItemShop itemShop) {
        if (itemShop == null || itemShop.cost < 0) {
            Service.gI().sendThongBao(pl, "Giá vật phẩm không hợp lệ");
            return false;
        }
        boolean isBuy = false;
        short itSpec = ItemService.gI().getItemIdByIcon((short) itemShop.iconSpec);
        int buySpec = itemShop.cost;
        Item itS = ItemService.gI().createNewItem(itSpec);
        if (itS == null || itS.template == null) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            return false;
        }
        switch (itS.template.id) {
            case 76:
            case 188:
            case 189:
            case 190:
                if (pl.inventory.gold >= buySpec) {
                    pl.inventory.gold -= buySpec;
                    isBuy = true;
                } else {
                    Service.gI().sendThongBao(pl, "Bạn Không Đủ Vàng Để Mua Vật Phẩm");
                    isBuy = false;
                }
                break;
            case 77:
                if (pl.inventory.gem >= buySpec) {
                    pl.inventory.gem -= buySpec;
                    isBuy = true;
                } else {
                    Service.gI().sendThongBao(pl, "Bạn Không Đủ Ngọc Để Mua Vật Phẩm");
                    isBuy = false;
                }
                break;
            default:
                Item bagItem = InventoryService.gI().findItemBag(pl, itSpec);
                if (bagItem == null || !bagItem.isNotNullItem()) {
                    Service.gI().sendThongBao(pl, "Không tìm thấy " + itS.template.name);
                    isBuy = false;
                } else if (bagItem.quantity < buySpec) {
                    Service.gI().sendThongBao(pl, "Bạn không có đủ " + buySpec + " " + itS.template.name);
                    isBuy = false;
                } else {
                    InventoryService.gI().subQuantityItemsBag(pl, bagItem, buySpec);
                    isBuy = true;
                }
                break;
        }
        return isBuy;
    }

    public void showConfirmSellItem(Player pl, int where, int index) {
        Item item = null;
        List<Item> src = (where == 0) ? pl.inventory.itemsBody : pl.inventory.itemsBag;
        if (where != 0 && pl.getSession().version < 220) {
            index -= (pl.inventory.itemsBody.size() - 7);
        }
        if (index < 0 || index >= src.size()) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            return;
        }
        item = src.get(index);
        if (item != null && item.isNotNullItem()) {
            if (item.template.id == 570) {
                Service.gI().sendThongBao(pl, "Bạn không thể bán vật phẩm này");
                return;
            }
            int quantity = Math.max(0, item.quantity);
            long unitCost;
            if (item.template.id == 457) {
                if (quantity >= 1) {
                    Input.gI().createFormBanSLL(pl, 457);
                    return;
                }
                quantity = 1;
                unitCost = GOLD_PER_THOI_VANG;
            } else if (item.template.id == 1903) {
                if (quantity >= 1) {
                    Input.gI().createFormBanSLL(pl, 1903);
                    return;
                }
                quantity = 1;
                unitCost = GOLD_PER_THOI_VANG_NRJ;
            } else {
                unitCost = Math.max(1L, item.template.gold / 4L);
            }
            long cost = unitCost * quantity;

            String text = "Bạn có muốn bán\nx" + quantity
                    + " " + item.template.name + "\nvới giá là " + Util.numberToMoney(cost) + " vàng?";
            Message msg = null;
            try {
                msg = new Message(7);
                msg.writer().writeByte(where);
                msg.writer().writeShort(index);
                msg.writer().writeUTF(text);
                pl.sendMessage(msg);
            } catch (Exception e) {
            e.printStackTrace();
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
    }

    public void sellItem(Player pl, int where, int index) {
        if (pl.idMark.getShopOpen() == null || pl.idMark.getTagNameShop() == null) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            return;
        }
        synchronized (pl.inventory) {
            List<Item> src = (where == 0) ? pl.inventory.itemsBody : pl.inventory.itemsBag;
            if (where != 0 && pl.getSession().version < 220) {
                index -= (pl.inventory.itemsBody.size() - 7);
            }
            if (index < 0 || index >= src.size()) {
                Service.gI().sendThongBao(pl, "Không thể thực hiện");
                return;
            }
            Item item = src.get(index);
            if (item != null && item.isNotNullItem()) {
                if (item.template.id == 570) {
                    Service.gI().sendThongBao(pl, "Bạn không thể bán vật phẩm này");
                    return;
                }
                boolean hasExpiry = false;
                if (item.itemOptions != null) {
                    for (ItemOption io : item.itemOptions) {
                        if (io != null && io.optionTemplate != null && io.optionTemplate.id == 93 && io.param > 0) {
                            hasExpiry = true;
                            break;
                        }
                    }
                }
                if (hasExpiry) {
                    Service.gI().sendThongBao(pl, "Bạn không thể bán vật phẩm có hạn sử dụng");
                    return;
                }
                int quantity = Math.max(0, item.quantity);
                long unitCost;
                if (item.template.id == 457) {
                    quantity = 1;
                    unitCost = GOLD_PER_THOI_VANG;
                } else if (item.template.id == 1903) {
                    quantity = 1;
                    unitCost = GOLD_PER_THOI_VANG_NRJ;
                } else {
                    unitCost = Math.max(1L, item.template.gold / 4L);
                }
                long cost = unitCost * quantity;

                if (pl.inventory.gold + cost > Inventory.LIMIT_GOLD) {
                    Service.gI().sendThongBao(pl, "Vàng sau khi bán vượt quá giới hạn");
                    return;
                }
                pl.inventory.gold += cost;
                Service.gI().sendMoney(pl);
                Service.gI().sendThongBao(pl, "Đã bán " + item.template.name
                        + " thu được " + Util.numberToMoney(cost) + " vàng");

                //Add vật phẩm đã bán
                if (item.template.id != 457 && item.template.id != 1903) {
                    BuyBackService.gI().addItem(pl, item);
                }
                if (where == 0) {
                    InventoryService.gI().subQuantityItemsBody(pl, item, quantity);
                    InventoryService.gI().sendItemBody(pl);
                    Service.gI().Send_Caitrang(pl);
                } else {
                    InventoryService.gI().subQuantityItemsBag(pl, item, quantity);
                    InventoryService.gI().sendItemBags(pl);
                }
                if ("BUNMA".equals(pl.idMark.getTagNameShop())
                        || "DENDE".equals(pl.idMark.getTagNameShop())
                        || "APPULE".equals(pl.idMark.getTagNameShop())) {
                    AchievementService.gI().checkDoneTask(pl, ConstAchievement.TRUM_NHAT_VE_CHAI);
                }
            } else {
                Service.gI().sendThongBao(pl, "Không thể thực hiện");
            }
        }
    }

    private void getItemSideBoxLuckyRound(Player player, List<Item> items, byte type, int index) {
        if (items == null) {
            return;
        }
        synchronized (player.inventory) {
            if (index < 0 || index >= items.size()) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            Item item = items.get(index);
            switch (type) {
                case 0: //nhận
                    if (item != null && item.isNotNullItem()) {
                        int itemQty = item.quantity;
                        if (InventoryService.gI().getCountEmptyBag(player) != 0 && InventoryService.gI().addItemBag(player, item)) {
                            Service.gI().sendThongBao(player,
                                    "Bạn nhận được " + (item.template.id == 189
                                            ? Util.numberToMoney(itemQty) + " vàng" : item.template.name));
                            items.remove(index);
                            InventoryService.gI().sendItemBags(player);
                        } else {
                            Service.gI().sendThongBao(player, "Hành trang đã đầy");
                        }
                    } else {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                    }
                    break;
                case 1: //xóa
                    items.remove(index);
                    Service.gI().sendThongBao(player, "Xóa vật phẩm thành công");
                    break;
                case 2: //nhận hết
                    for (int i = items.size() - 1; i >= 0; i--) {
                        item = items.get(i);
                        if (item != null && item.isNotNullItem()) {
                            int itemQty = item.quantity;
                            if (InventoryService.gI().addItemBag(player, item)) {
                                Service.gI().sendThongBao(player,
                                        "Bạn nhận được " + (item.template.id == 189
                                                ? Util.numberToMoney(itemQty) + " vàng" : item.template.name));
                                items.remove(i);
                            }
                        }
                    }
                    InventoryService.gI().sendItemBags(player);
                    break;
            }
        }
        openShopType4(player, player.idMark.getTagNameShop(), items);
    }

    private void buyItemDaBan(Player player, List<Item> items, byte type, int index) {
        if (items == null) {
            return;
        }
        synchronized (player.inventory) {
            if (index < 0 || index >= items.size()) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            Item item = items.get(index);
            if (item == null || !item.isNotNullItem() || item.template == null) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(player) == 0) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy");
                return;
            }
            int giamualaingoc = item.template.gem / 2;
            long halfGold = item.template.gold / 2L;
            int giamualaivang = giamualaingoc == 0 ? (int) Math.min(Integer.MAX_VALUE, halfGold > 0 ? halfGold : (long) item.quantity * 100L) : 0;
            if (giamualaivang > 0 && player.inventory.gold < giamualaivang) {
                Service.gI().sendThongBao(player, "Bạn không có đủ vàng!");
                return;
            }
            if (giamualaingoc > 0 && player.inventory.gem < giamualaingoc) {
                Service.gI().sendThongBao(player, "Bạn không có đủ ngọc xanh!");
                return;
            }
            int itemQty = item.quantity;
            if (!InventoryService.gI().addItemBag(player, item)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy");
                return;
            }
            player.inventory.gem -= giamualaingoc;
            player.inventory.gold -= giamualaivang;
            items.remove(index);
            Service.gI().sendMoney(player);
            Service.gI().sendThongBao(player,
                    "Bạn nhận được " + (item.template.id == 189
                            ? Util.numberToMoney(itemQty) + " vàng" : item.template.name));
            InventoryService.gI().sendItemBags(player);
        }
        openShopType8(player, player.idMark.getTagNameShop(), items);
    }

    private void buyItemHD(Player player, int itemTempId) {
        Shop shop = player.idMark.getShopOpen();
        if (shop == null) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        ItemShop is = shop.getItemShop(itemTempId);
        if (is == null || is.temp == null) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        Item item = ItemService.gI().createItemFromItemShop(is);
        if (item == null || item.template == null) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
            return;
        }
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy, không thể chứa thêm.");
                return;
            }
            Item doAn = null;
            if (item.template.level == 14) {
                doAn = player.inventory.itemsBag.stream()
                        .filter(it -> it != null && it.template != null
                                && (it.template.id == 663 || it.template.id == 664 || it.template.id == 665 || it.template.id == 666 || it.template.id == 667)
                                && it.quantity >= 99)
                        .findFirst().orElse(null);
                if (doAn == null) {
                    Service.gI().sendThongBao(player, "Không có đủ thức ăn");
                    return;
                }
            }
            if (player.inventory.itemsBody.stream().limit(6).anyMatch(it -> it != null)) {
                Item dothan = player.inventory.itemsBody.stream()
                        .filter(it -> it != null && it.template != null && it.template.level == 13)
                        .findFirst().orElse(null);
                if (dothan == null) {
                    Service.gI().sendThongBao(player, "Không có đủ set thần");
                    return;
                }
            }
            if (!subMoneyByItemShopV2(player, is)) {
                return;
            }
            short consumedFoodId = -1;
            List<ItemOption> consumedFoodOptions = null;
            if (doAn != null) {
                consumedFoodId = doAn.template.id;
                consumedFoodOptions = new ArrayList<>();
                if (doAn.itemOptions != null) {
                    for (ItemOption op : doAn.itemOptions) {
                        if (op != null && op.optionTemplate != null) {
                            consumedFoodOptions.add(new ItemOption(op.optionTemplate.id, op.param));
                        }
                    }
                }
                InventoryService.gI().subQuantityItemsBag(player, doAn, 99);
            }
            int param = 0;
            if (item.template.level == 14) {
                int random = Util.nextInt(1, 100); // Số ngẫu nhiên từ 1 đến 100

                if (random <= 1) {
                    param = 15; // 1%
                } else if (random <= 15) {
                    param = Util.nextInt(11, 14); // 14% (2-15)
                } else if (random <= 35) {
                    param = Util.nextInt(7, 10); // 20% (16-35)
                } else if (random <= 60) {
                    param = Util.nextInt(4, 6); // 25% (36-55)
                } else {
                    param = Util.nextInt(0, 3); // 40% còn lại
                }
            }

            List<ItemOption> itemoptions = new ArrayList<>();
            if (!item.itemOptions.isEmpty()) {
                for (ItemOption ios : item.itemOptions) {
                    if (item.template.level == 14 && InventoryService.gI().optionCanUpgrade(ios.optionTemplate.id) && param > 0) {
                        int id = ios.optionTemplate.id;
                        int param1 = ios.param + (ios.param * param) / 100;
                        itemoptions.add(new ItemOption(id, param1));
                    } else if (ios.optionTemplate.id != 164) {
                        itemoptions.add(new ItemOption(ios.optionTemplate.id, ios.param));
                    }
                }
            } else {
                itemoptions.add(new ItemOption(73, (short) 0));
            }
            if (itemoptions.stream().noneMatch(op -> op != null && op.optionTemplate != null && op.optionTemplate.id == 30)) {
                itemoptions.add(new ItemOption(30, (short) 0));
            }
            item.itemOptions.clear();
            item.itemOptions.addAll(itemoptions);
            if (!InventoryService.gI().addItemBag(player, item)) {
                refundMoneyByItemShop(player, is);
                if (consumedFoodId != -1) {
                    Item foodRefund = ItemService.gI().createNewItem(consumedFoodId, 99);
                    if (foodRefund != null && consumedFoodOptions != null && !consumedFoodOptions.isEmpty()) {
                        foodRefund.itemOptions.clear();
                        foodRefund.itemOptions.addAll(consumedFoodOptions);
                    }
                    InventoryService.gI().addItemBag(player, foodRefund);
                }
                InventoryService.gI().sendItemBags(player);
                Service.gI().sendThongBao(player, "Hành trang đã đầy, không thể chứa thêm.");
                return;
            }
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Mua thành công " + is.temp.name);
        }
    }

    private Item buyMagicPean(Player player, int[][] listDauThan, Item item) {
        for (int i = 0; i < listDauThan.length; i++) {
            if (item.template.id == listDauThan[i][1]) {
                item = ItemService.gI().createNewItem((short) listDauThan[i][0]);
                int level = player.magicTree != null ? player.magicTree.level : 1;
                int idx = Math.max(0, Math.min(MagicTree.PEA_PARAM.length - 1, level - 1));
                item.itemOptions.add(new Item.ItemOption(idx > 1 ? 2 : 48, MagicTree.PEA_PARAM[idx]));
                item.quantity = 30;
                return item;
            }
        }
        return item;
    }

}
