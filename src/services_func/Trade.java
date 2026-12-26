package services_func;

import database.HistoryTransactionDAO;
import item.Item;
import player.Inventory;
import player.Player;
import network.Message;
import services.ItemService;
import services.PlayerService;
import services.Service;
import services.InventoryService;
import utils.Logger;
import utils.Util;
import java.util.ArrayList;
import java.util.List;
import Bot.Bot;
import server.Client;
import server.ServerManager;

/**
 *
 * @author By beardev
 * 
 */

public class Trade {

    public static final int TIME_TRADE = 180000;
    public static final int QUANLITY_MAX = 2_000_000_000;
    public static final int MAX_GOLD_TRADE_PER_TIME = 10_000_000;
    public static final int MAX_TRADE_SLOTS = 20;
    public static final int MAX_ITEM_QUANTITY_SPLIT = 9999;

    private Player player1;
    private Player player2;

    private long gold1Before;
    private long gold2Before;
    private List<Item> bag1Before;
    private List<Item> bag2Before;

    private List<Item> itemsBag1;
    private List<Item> itemsBag2;

    private List<Item> itemsTrade1;
    private List<Item> itemsTrade2;
    private int goldTrade1;
    private int goldTrade2;

    public volatile byte accept;
    private boolean locked1;
    private boolean locked2;
    private boolean accept1;
    private boolean accept2;
    private boolean finished;

    private long lastTimeStart;
    private boolean start;
    private volatile boolean registered;

    public Trade(Player pl1, Player pl2) {
        this(pl1, pl2, true);
    }

    Trade(Player pl1, Player pl2, boolean register) {
        this.player1 = pl1;
        this.player2 = pl2;
        if (pl1 != null && pl2 != null && pl1.inventory != null && pl2.inventory != null) {
            Player first = pl1.id <= pl2.id ? pl1 : pl2;
            Player second = first == pl1 ? pl2 : pl1;
            synchronized (first.inventory) {
                synchronized (second.inventory) {
                    this.gold1Before = pl1.inventory.gold;
                    this.gold2Before = pl2.inventory.gold;
                    this.bag1Before = copyBagSnapshot(pl1.inventory.itemsBag);
                    this.bag2Before = copyBagSnapshot(pl2.inventory.itemsBag);
                    this.itemsBag1 = copyBagSnapshot(pl1.inventory.itemsBag);
                    this.itemsBag2 = copyBagSnapshot(pl2.inventory.itemsBag);
                }
            }
        } else {
            this.bag1Before = new ArrayList<>();
            this.bag2Before = new ArrayList<>();
            this.itemsBag1 = new ArrayList<>();
            this.itemsBag2 = new ArrayList<>();
        }
        this.itemsTrade1 = new ArrayList<>();
        this.itemsTrade2 = new ArrayList<>();
        if (register) {
            register();
        }
    }

    boolean register() {
        if (this.player1 == null || this.player2 == null) {
            return false;
        }
        synchronized (TransactionService.PLAYER_TRADE) {
            if (TransactionService.PLAYER_TRADE.containsKey(this.player1)
                    || TransactionService.PLAYER_TRADE.containsKey(this.player2)) {
                return false;
            }
            TransactionService.PLAYER_TRADE.put(this.player1, this);
            TransactionService.PLAYER_TRADE.put(this.player2, this);
            this.registered = true;
            return true;
        }
    }

    public boolean isRegistered() {
        return this.registered;
    }

    public void openTabTrade() {
        if (!this.registered || this.player1 == null || this.player2 == null) {
            return;
        }
        player1.idMark.setAcpTrade(true);
        player2.idMark.setAcpTrade(true);
        this.lastTimeStart = System.currentTimeMillis();
        this.start = true;
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(1);
            msg.writer().writeInt((int) player1.id);
            player2.sendMessage(msg);
            msg.cleanup();
            msg = new Message(-86);
            msg.writer().writeByte(1);
            msg.writer().writeInt((int) player2.id);
            player1.sendMessage(msg);
        } catch (Exception ignored) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public synchronized void addItemTrade(Player pl, byte index, int quantity) {
        if (this.finished || this.player1 == null || this.player2 == null) {
            return;
        }
        boolean isP1 = pl.equals(this.player1);
        if ((isP1 && this.locked1) || (!isP1 && this.locked2) || this.accept1 || this.accept2) {
            return;
        }
        if (pl.getSession() != null && pl.getSession().actived) {
            if (index == -1) { // Giao dịch vàng
                boolean invalidGold = false;
                if (pl.inventory == null || quantity > MAX_GOLD_TRADE_PER_TIME || quantity < 0) {
                    invalidGold = true;
                } else {
                    synchronized (pl.inventory) {
                        if (quantity > pl.inventory.gold) {
                            invalidGold = true;
                        }
                    }
                }
                if (invalidGold) {
                    if (isP1) {
                        goldTrade1 = 0;
                    } else {
                        goldTrade2 = 0;
                    }
                    Service.gI().sendThongBao(pl, "Số vàng giao dịch không hợp lệ (tối đa " + MAX_GOLD_TRADE_PER_TIME + ").");
                    sendUpdateGoldTrade(pl); // Cập nhật lại số vàng hiển thị về 0 hoặc giá trị hợp lệ
                    return;
                }
                if (isP1) {
                    goldTrade1 = quantity;
                } else {
                    goldTrade2 = quantity;
                }
            } else { // Giao dịch vật phẩm
                List<Item> bag = isP1 ? itemsBag1 : itemsBag2;
                if (index < 0 || index >= bag.size()) {
                    return;
                }
                Item item = bag.get(index);
                if (item == null || !item.isNotNullItem()) {
                    return;
                }
                if (item.template.id == 570) {
                    Service.gI().sendThongBao(pl, "Không thể giao dịch Rương Gỗ");
                    removeItemTrade(pl, index);
                    return;
                }
                if (quantity > item.quantity || quantity <= 0) {
                    return;
                }
                if (isItemCannotTran(item)) {
                    removeItemTrade(pl, index);
                } else {
                    List<Item> tradeList = isP1 ? itemsTrade1 : itemsTrade2;
                    if (quantity > MAX_ITEM_QUANTITY_SPLIT) {
                        Service.gI().sendThongBao(pl, "Số lượng giao dịch quá lớn (tối đa " + MAX_ITEM_QUANTITY_SPLIT + ").");
                        removeItemTrade2(pl, index);
                        return;
                    }
                    if (quantity > 99) {
                        int n = quantity / 99;
                        int left = quantity % 99;
                        int slotsNeeded = n + (left > 0 ? 1 : 0);
                        if (tradeList.size() + slotsNeeded > MAX_TRADE_SLOTS) {
                            Service.gI().sendThongBao(pl, "Đã vượt quá số ô giao dịch tối đa (" + MAX_TRADE_SLOTS + ").");
                            removeItemTrade2(pl, index);
                            return;
                        }
                        for (int i = 0; i < n; i++) {
                            Item itemTrade = ItemService.gI().copyItem(item);
                            itemTrade.quantity = 99;
                            itemTrade.quantityGD = itemTrade.quantity;
                            InventoryService.gI().subQuantityItem(bag, item, itemTrade.quantity);
                            tradeList.add(itemTrade);
                        }
                        if (left > 0) {
                            Item itemTrade = ItemService.gI().copyItem(item);
                            itemTrade.quantity = left;
                            itemTrade.quantityGD = itemTrade.quantity;
                            InventoryService.gI().subQuantityItem(bag, item, itemTrade.quantity);
                            tradeList.add(itemTrade);
                        }
                    } else {
                        if (tradeList.size() + 1 > MAX_TRADE_SLOTS) {
                            Service.gI().sendThongBao(pl, "Đã vượt quá số ô giao dịch tối đa (" + MAX_TRADE_SLOTS + ").");
                            removeItemTrade2(pl, index);
                            return;
                        }
                        Item itemTrade = ItemService.gI().copyItem(item);
                        itemTrade.quantity = quantity;
                        itemTrade.quantityGD = itemTrade.quantity;
                        InventoryService.gI().subQuantityItem(bag, item, itemTrade.quantity);
                        tradeList.add(itemTrade);
                    }
                }
            }
        } else {
            Service.gI().sendThongBaoFromAdmin(pl,
                    "|5|VUI LÒNG KÍCH HOẠT TÀI KHOẢN TẠI\n|7|Liên Hệ Admin\n|5 ĐỂ MỞ GIAO DỊCH");
            removeItemTrade(pl, index);
        }
    }

    private void sendUpdateGoldTrade(Player pl) {
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(5); // Mã lệnh để cập nhật vàng giao dịch
            if (pl.equals(player1)) {
                msg.writer().writeInt(0); // Đặt vàng về 0
            } else {
                msg.writer().writeInt(0); // Đặt vàng về 0
            }
            pl.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(Trade.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
    
    // Các phương thức khác giữ nguyên
    private void removeItemTrade(Player pl, byte index) {
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(2);
            msg.writer().write(index);
            pl.sendMessage(msg);
            Service.gI().sendThongBao(pl, "Không thể giao dịch vật phẩm này");
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private void removeItemTrade2(Player pl, byte index) {
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(2);
            msg.writer().write(index);
            pl.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private boolean isItemCannotTran(Item item) {
        if (item == null || item.template == null) {
            return true;
        }
        if (item.itemOptions != null) {
            for (Item.ItemOption io : item.itemOptions) {
                if (io != null && io.optionTemplate != null && io.optionTemplate.id == 30) {
                    return true;
                }
            }
        }
        switch (item.template.id) {
            case 454:
            case 921:
                return true;
        }
        switch (item.template.type) {
            case 27: //
                if (item.template.id == 590) {
                    return true;
                } else {
                    return false;
                }
            case 5: //cải trang
            case 6: //đậu thần
            case 7: //sách skill
            case 8: //vật phẩm nhiệm vụ
            case 11: //flag bag
            case 13: //bùa
            case 22: //vệ tinh
            case 23: //ván bay
            case 24: //ván bay vip
            case 28: //cờ
            case 31: //bánh trung thu, bánh tết
            case 32: //giáp tập luyện
                return true;
            default:
                return false;
        }
    }

    public synchronized void cancelTrade() {
        if (this.finished) {
            return;
        }
        this.finished = true;
        String notifiText = "Giao dịch bị hủy bỏ";
        if (player1 != null) {
            Service.gI().sendThongBao(player1, notifiText);
        }
        if (player2 != null) {
            Service.gI().sendThongBao(player2, notifiText);
        }
        closeTab();
        dispose();
    }

    private void closeTab() {
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(7);
            if (player1 != null) {
                player1.sendMessage(msg);
            }
            if (player2 != null) {
                player2.sendMessage(msg);
            }
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public synchronized boolean isFinished() {
        return this.finished;
    }

    public synchronized void dispose() {
        this.finished = true;
        Player p1 = this.player1;
        Player p2 = this.player2;
        if (p1 != null && p1.idMark != null) {
            p1.idMark.setPlayerTradeId(-1);
        }
        if (p2 != null && p2.idMark != null) {
            p2.idMark.setPlayerTradeId(-1);
        }
        synchronized (TransactionService.PLAYER_TRADE) {
            if (p1 != null) {
                TransactionService.PLAYER_TRADE.remove(p1, this);
            }
            if (p2 != null) {
                TransactionService.PLAYER_TRADE.remove(p2, this);
            }
        }
        this.player1 = null;
        this.player2 = null;
        this.bag1Before = null;
        this.bag2Before = null;
        this.itemsBag1 = null;
        this.itemsBag2 = null;
        this.itemsTrade1 = null;
        this.itemsTrade2 = null;
    }

    public void lockTran(Player pl) {
        Bot botToCheck = null;
        List<Item> botItemsSnapshot = null;
        synchronized (this) {
            if (this.finished || pl == null || this.player1 == null || this.player2 == null) {
                return;
            }
            if (pl.equals(this.player1)) {
                this.locked1 = true;
            } else if (pl.equals(this.player2)) {
                this.locked2 = true;
            } else {
                return;
            }
            Message msg = null;
            try {
                msg = new Message(-86);
                msg.writer().writeByte(6);
                if (pl.equals(player1)) {
                    boolean legacyRecipient = player2.getSession() != null && player2.getSession().version < 222;
                    List<Item> validItems = collectValidItems(itemsTrade1);
                    msg.writer().writeInt(goldTrade1);
                    msg.writer().writeByte(validItems.size());
                    for (Item item : validItems) {
                        msg.writer().writeShort(item.template.id);
                        if (legacyRecipient) {
                            msg.writer().writeByte(item.quantity > Byte.MAX_VALUE ? Byte.MAX_VALUE : item.quantity);
                        } else {
                            msg.writer().writeInt(item.quantity);
                        }
                        List<Item.ItemOption> validOpts = collectValidOptions(item.itemOptions);
                        msg.writer().writeByte(validOpts.size());
                        for (Item.ItemOption io : validOpts) {
                            msg.writer().writeByte(io.optionTemplate.id);
                            msg.writer().writeShort(io.param);
                        }
                    }
                    player2.sendMessage(msg);
                } else {
                    boolean legacyRecipient = player1.getSession() != null && player1.getSession().version < 222;
                    List<Item> validItems = collectValidItems(itemsTrade2);
                    msg.writer().writeInt(goldTrade2);
                    msg.writer().writeByte(validItems.size());
                    for (Item item : validItems) {
                        msg.writer().writeShort(item.template.id);
                        if (legacyRecipient) {
                            msg.writer().writeByte(item.quantity > Byte.MAX_VALUE ? Byte.MAX_VALUE : item.quantity);
                        } else {
                            msg.writer().writeInt(item.quantity);
                        }
                        List<Item.ItemOption> validOpts = collectValidOptions(item.itemOptions);
                        msg.writer().writeByte(validOpts.size());
                        for (Item.ItemOption io : validOpts) {
                            msg.writer().writeByte(io.optionTemplate.id);
                            msg.writer().writeShort(io.param);
                        }
                    }
                    player1.sendMessage(msg);
                }
            } catch (Exception e) {
                Logger.logException(Trade.class, e);
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
            Player p1 = this.player1;
            Player p2 = this.player2;
            if (p2 != null && p2.isBot && p2 instanceof Bot && p1 != null && pl.equals(p1)) {
                Bot bot = (Bot) p2;
                if (bot.shop != null) {
                    botToCheck = bot;
                    botItemsSnapshot = itemsTrade1 != null ? new ArrayList<>(itemsTrade1) : new ArrayList<>();
                }
            }
        }
        if (botToCheck != null && botToCheck.shop != null) {
            botToCheck.shop.CheckTraDe(botItemsSnapshot);
        }
    }

    private boolean isTradeValid() {
        if (player1 == null || player2 == null || player1 == player2 || player1.id == player2.id) {
            return false;
        }
        if (player1.beforeDispose || player2.beforeDispose) {
            return false;
        }
        if (player1.inventory == null || player2.inventory == null) {
            return false;
        }
        if (player1.getSession() == null || Client.gI().getPlayer(player1.id) == null) {
            return false;
        }
        if (!player2.isBot && (player2.getSession() == null || Client.gI().getPlayer(player2.id) == null)) {
            return false;
        }
        if (player1.zone == null || player2.zone == null || !player1.zone.equals(player2.zone)) {
            return false;
        }
        if (goldTrade1 < 0 || goldTrade2 < 0) {
            return false;
        }
        if (goldTrade1 > player1.inventory.gold || goldTrade2 > player2.inventory.gold) {
            return false;
        }
        return true;
    }

    public synchronized void acceptTrade(Player pl) {
        if (this.finished || pl == null || this.player1 == null || this.player2 == null) {
            return;
        }
        if (!this.locked1 || !this.locked2) {
            Service.gI().sendThongBao(pl, "Cả hai bên cần khóa giao dịch trước khi đồng ý.");
            return;
        }
        if (pl.equals(this.player1)) {
            if (this.accept1) {
                return;
            }
            this.accept1 = true;
        } else if (pl.equals(this.player2)) {
            if (this.accept2) {
                return;
            }
            this.accept2 = true;
        } else {
            return;
        }
        this.accept = (byte) ((this.accept1 ? 1 : 0) + (this.accept2 ? 1 : 0));
        if (this.accept1 && this.accept2) {
            this.startTrade();
        }
    }

    private synchronized void startTrade() {
        if (this.finished || !this.accept1 || !this.accept2) {
            return;
        }
        if (!this.locked1 || !this.locked2) {
            return;
        }
        Player p1 = this.player1;
        Player p2 = this.player2;
        if (p1 == null || p2 == null || p1 == p2 || p1.id == p2.id
                || p1.inventory == null || p2.inventory == null) {
            cancelTrade();
            return;
        }
        Player first = p1.id <= p2.id ? p1 : p2;
        Player second = first == p1 ? p2 : p1;
        boolean invalid = false;
        boolean bagChanged = false;
        boolean committed = false;
        byte tradeStatus = SUCCESS;
        List<Item> bag1After = null;
        List<Item> bag2After = null;
        List<Item> itemsTrade1Snap = null;
        List<Item> itemsTrade2Snap = null;
        long gold1After = 0;
        long gold2After = 0;

        synchronized (first.inventory) {
            synchronized (second.inventory) {
                if (!isTradeValid()) {
                    invalid = true;
                } else if (!isBagSnapshotEqual(p1.inventory.itemsBag, bag1Before)
                        || !isBagSnapshotEqual(p2.inventory.itemsBag, bag2Before)) {
                    bagChanged = true;
                } else {
                    this.finished = true;
                    if (p1.inventory.gold + goldTrade2 > Inventory.LIMIT_GOLD) {
                        tradeStatus = FAIL_MAX_GOLD_PLAYER1;
                    } else if (p2.inventory.gold + goldTrade1 > Inventory.LIMIT_GOLD) {
                        tradeStatus = FAIL_MAX_GOLD_PLAYER2;
                    } else {
                        itemsTrade1Snap = copyTradeSnapshot(itemsTrade1);
                        itemsTrade2Snap = copyTradeSnapshot(itemsTrade2);
                        for (Item item : itemsTrade1) {
                            if (!p2.isBot) {
                                if (!InventoryService.gI().addItemList(itemsBag2, item)) {
                                    tradeStatus = FAIL_NOT_ENOUGH_BAG_P2;
                                    break;
                                }
                            }
                        }
                        if (tradeStatus == SUCCESS) {
                            for (Item item : itemsTrade2) {
                                if (!p1.isBot) {
                                    if (!InventoryService.gI().addItemList(itemsBag1, item)) {
                                        tradeStatus = FAIL_NOT_ENOUGH_BAG_P1;
                                        break;
                                    }
                                }
                            }
                        }
                        if (tradeStatus == SUCCESS) {
                            p1.inventory.gold = p1.inventory.gold + goldTrade2 - goldTrade1;
                            p2.inventory.gold = p2.inventory.gold + goldTrade1 - goldTrade2;
                            p1.inventory.itemsBag = itemsBag1;
                            p2.inventory.itemsBag = itemsBag2;
                            bag1After = itemsBag1;
                            bag2After = itemsBag2;
                            gold1After = p1.inventory.gold;
                            gold2After = p2.inventory.gold;
                            committed = true;
                        }
                    }
                }
            }
        }

        if (invalid) {
            cancelTrade();
            return;
        }
        if (bagChanged) {
            Service.gI().sendThongBao(p1, "Hành trang đã thay đổi, giao dịch bị hủy.");
            Service.gI().sendThongBao(p2, "Hành trang đã thay đổi, giao dịch bị hủy.");
            cancelTrade();
            return;
        }
        if (committed) {
            InventoryService.gI().sendItemBags(p1);
            InventoryService.gI().sendItemBags(p2);
            PlayerService.gI().sendInfoHpMpMoney(p1);
            PlayerService.gI().sendInfoHpMpMoney(p2);

            HistoryTransactionDAO.insert(p1, p2, goldTrade1, goldTrade2, itemsTrade1Snap, itemsTrade2Snap,
                    bag1Before, bag2Before, bag1After, bag2After,
                    gold1Before, gold2Before, gold1After, gold2After);
        }
        sendNotifyTrade(tradeStatus);
    }

    private static List<Item> collectValidItems(List<Item> items) {
        List<Item> valid = new ArrayList<>();
        if (items != null) {
            for (Item item : items) {
                if (item != null && item.template != null) {
                    valid.add(item);
                }
            }
        }
        return valid;
    }

    private static List<Item.ItemOption> collectValidOptions(List<Item.ItemOption> options) {
        List<Item.ItemOption> valid = new ArrayList<>();
        if (options != null) {
            for (Item.ItemOption io : options) {
                if (io != null && io.optionTemplate != null) {
                    valid.add(io);
                }
            }
        }
        return valid;
    }

    private static Item copyItemWithMeta(Item item) {
        Item copy = new Item();
        copy.itemOptions = new ArrayList<>();
        if (item == null) {
            copy.template = null;
            return copy;
        }
        copy.template = item.template;
        copy.info = item.info;
        copy.content = item.content;
        copy.quantity = item.quantity;
        copy.quantityGD = item.quantityGD;
        copy.createTime = item.createTime;
        if (item.itemOptions != null) {
            for (Item.ItemOption io : item.itemOptions) {
                if (io != null && io.optionTemplate != null) {
                    copy.itemOptions.add(new Item.ItemOption(io.optionTemplate, io.param));
                }
            }
        }
        return copy;
    }

    private static List<Item> copyBagSnapshot(List<Item> bag) {
        List<Item> snap = new ArrayList<>();
        if (bag != null) {
            for (Item item : bag) {
                snap.add(copyItemWithMeta(item));
            }
        }
        return snap;
    }

    private static List<Item> copyTradeSnapshot(List<Item> tradeItems) {
        List<Item> snap = new ArrayList<>();
        if (tradeItems != null) {
            for (Item item : tradeItems) {
                Item copy = copyItemWithMeta(item);
                if (copy.quantityGD <= 0 && copy.quantity > 0) {
                    copy.quantityGD = copy.quantity;
                }
                snap.add(copy);
            }
        }
        return snap;
    }

    private static boolean areItemOptionsEqual(List<Item.ItemOption> optsA, List<Item.ItemOption> optsB) {
        int sizeA = optsA == null ? 0 : optsA.size();
        int sizeB = optsB == null ? 0 : optsB.size();
        if (sizeA != sizeB) {
            return false;
        }
        for (int i = 0; i < sizeA; i++) {
            Item.ItemOption oa = optsA.get(i);
            Item.ItemOption ob = optsB.get(i);
            if (oa == null || ob == null) {
                if (oa != ob) {
                    return false;
                }
                continue;
            }
            if (oa.optionTemplate == null || ob.optionTemplate == null) {
                if (oa.optionTemplate != ob.optionTemplate || oa.param != ob.param) {
                    return false;
                }
                continue;
            }
            if (oa.optionTemplate.id != ob.optionTemplate.id || oa.param != ob.param) {
                return false;
            }
        }
        return true;
    }

    private static boolean isBagSnapshotEqual(List<Item> live, List<Item> snap) {
        if (live == null || snap == null || live.size() != snap.size()) {
            return false;
        }
        for (int i = 0; i < live.size(); i++) {
            Item a = live.get(i);
            Item b = snap.get(i);
            boolean aNull = (a == null || !a.isNotNullItem());
            boolean bNull = (b == null || !b.isNotNullItem());
            if (aNull != bNull) {
                return false;
            }
            if (!aNull && (a.template.id != b.template.id
                    || a.quantity != b.quantity
                    || a.createTime != b.createTime
                    || a.quantityGD != b.quantityGD
                    || !areItemOptionsEqual(a.itemOptions, b.itemOptions))) {
                return false;
            }
        }
        return true;
    }

    private static final byte SUCCESS = 0;
    private static final byte FAIL_MAX_GOLD_PLAYER1 = 1;
    private static final byte FAIL_MAX_GOLD_PLAYER2 = 2;
    private static final byte FAIL_NOT_ENOUGH_BAG_P1 = 3;
    private static final byte FAIL_NOT_ENOUGH_BAG_P2 = 4;
    private static final byte FAIL_ACTVIE = 5;

    private void sendNotifyTrade(byte status) {
        if (player1 != null && player1.idMark != null) {
            player1.idMark.setLastTimeTrade(System.currentTimeMillis());
        }
        if (player2 != null && player2.idMark != null) {
            player2.idMark.setLastTimeTrade(System.currentTimeMillis());
        }
        switch (status) {
            case SUCCESS:
                Service.gI().sendThongBao(player1, "Giao dịch thành công");
                Service.gI().sendThongBao(player2, "Giao dịch thành công");
                break;
            case FAIL_MAX_GOLD_PLAYER1:
                Service.gI().sendThongBao(player1, "Giao dịch thất bại do số lượng vàng sau giao dịch vượt tối đa");
                Service.gI().sendThongBao(player2, "Giao dịch thất bại do số lượng vàng " + player1.name + " sau giao dịch vượt tối đa");
                break;
            case FAIL_MAX_GOLD_PLAYER2:
                Service.gI().sendThongBao(player2, "Giao dịch thất bại do số lượng vàng sau giao dịch vượt tối đa");
                Service.gI().sendThongBao(player1, "Giao dịch thất bại do số lượng vàng " + player2.name + " sau giao dịch vượt tối đa");
                break;
            case FAIL_NOT_ENOUGH_BAG_P1:
                Service.gI().sendThongBao(player1, "Giao dịch thất bại vì " + player1.name + " không đủ chỗ chứa");
                Service.gI().sendThongBao(player2, "Giao dịch thất bại vì " + player1.name + " không đủ chỗ chứa");
                break;
            case FAIL_NOT_ENOUGH_BAG_P2:
                Service.gI().sendThongBao(player1, "Giao dịch thất bại vì " + player2.name + " không đủ chỗ chứa");
                Service.gI().sendThongBao(player2, "Giao dịch thất bại vì " + player2.name + " không đủ chỗ chứa");
                break;
            case FAIL_ACTVIE:
                Service.gI().sendThongBao(player1,
                        "Truy Cập: " + ServerManager.DOMAIN + "\n Để Mở Thành Viên");
                Service.gI().sendThongBao(player2,
                        "Truy Cập: " + ServerManager.DOMAIN + "\n Để Mở Thành Viên");
                break;
        }
    }

    public synchronized void addItemBot(Item it) {
        if (this.finished || it == null || it.template == null || itemsTrade2 == null) {
            return;
        }
        if (it.quantityGD <= 0 && it.quantity > 0) {
            it.quantityGD = it.quantity;
        }
        itemsTrade2.add(it);
    }

    public void update() {
        if (this.start && Util.canDoWithTime(lastTimeStart, TIME_TRADE)) {
            this.cancelTrade();
        }
    }
}
