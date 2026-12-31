package shop_ky_gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import consts.ConstNpc;
import database.HistoryEconomyDAO;
import item.Item;
import item.Item.ItemOption;
import map.service.NpcService;
import network.Message;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;

import utils.Logger;

/**
 *
 * @author By beardev
 * 
 */

public class ConsignShopService {

    private static final int MAX_TV_STACK = 999;
    private static final int MAX_CONSIGN_ID = Short.MAX_VALUE;

    private static final class AddedChunk {
        final Item item;
        final int addedQty;

        AddedChunk(Item item, int addedQty) {
            this.item = item;
            this.addedQty = addedQty;
        }
    }

    private static final class ThoiVangDebit {
        static final class Entry {
            final Item itemRef;
            final int slotIndex;
            final short templateId;
            final int qty;
            final List<ItemOption> options;

            Entry(Item itemRef, int slotIndex, short templateId, int qty, List<ItemOption> options) {
                this.itemRef = itemRef;
                this.slotIndex = slotIndex;
                this.templateId = templateId;
                this.qty = qty;
                this.options = options;
            }
        }

        final List<Entry> entries;

        ThoiVangDebit(List<Entry> entries) {
            this.entries = entries;
        }
    }

    private static final class ConsignPacketItem {
        final ConsignItem listing;
        final Item item;

        ConsignPacketItem(ConsignItem listing, Item item) {
            this.listing = listing;
            this.item = item;
        }
    }

    private static ConsignShopService instance;

    public static ConsignShopService gI() {
        if (instance == null) {
            instance = new ConsignShopService();
        }
        return instance;
    }

    private List<ConsignItem> getItemKyGui2(Player pl, byte tab, int to, int max) {
        List<ConsignItem> filtered;
        synchronized (ConsignShopManager.gI().listItem) {
            filtered = ConsignShopManager.gI().listItem.stream()
                    .filter(it -> it != null && it.tab == tab && !it.isBuy)
                    .sorted(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed())
                    .collect(Collectors.toList());
        }

        List<ConsignItem> result = new ArrayList<>();
        int start = Math.max(0, to);
        int end = Math.min(max, filtered.size());
        for (int i = start; i < end; i++) {
            result.add(filtered.get(i));
        }
        return result;
    }

    private List<ConsignItem> getItemKyGui(Player pl, byte tab, byte... max) {
        List<ConsignItem> filtered;
        synchronized (ConsignShopManager.gI().listItem) {
            filtered = ConsignShopManager.gI().listItem.stream()
                    .filter(it -> it != null && it.tab == tab && !it.isBuy && it.player_sell != pl.id)
                    .sorted(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed())
                    .collect(Collectors.toList());
        }

        List<ConsignItem> result = new ArrayList<>();

        if (max.length == 2) {
            int from = Math.max(0, max[0]), to = Math.min(max[1], filtered.size());
            for (int i = from; i < to; i++) {
                result.add(filtered.get(i));
            }
        } else if (max.length == 1) {
            int limit = Math.min(max[0], filtered.size());
            for (int i = 0; i < limit; i++) {
                result.add(filtered.get(i));
            }
        } else {
            return filtered;
        }

        return result;
    }

    private List<ConsignItem> getItemKyGui() {
        synchronized (ConsignShopManager.gI().listItem) {
            return ConsignShopManager.gI().listItem.stream()
                    .filter(it -> it != null && !it.isBuy)
                    .sorted(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed())
                    .collect(Collectors.toList());
        }
    }

    private List<ItemOption> cloneOptions(List<ItemOption> options) {
        List<ItemOption> cloned = new ArrayList<>();
        if (options != null) {
            for (ItemOption opt : options) {
                if (opt != null && opt.optionTemplate != null) {
                    cloned.add(new ItemOption(opt.optionTemplate.id, opt.param));
                }
            }
        }
        return cloned;
    }

    private boolean isKyGui(Item item) {
        if (item == null || item.template == null) {
            return false;
        }
        switch (item.template.type) {
            case 27:
                switch (item.template.id) {
                    case 921:
                    case 1155:
                    case 1156:
                    case 568:
                        return true;
                }
                return false;
            case 21:
            case 72:
                return true;
        }
        if (item.itemOptions != null) {
            for (int i = 0; i < item.itemOptions.size(); i++) {
                ItemOption opt = item.itemOptions.get(i);
                if (opt != null && opt.optionTemplate != null && opt.optionTemplate.id == 86) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean addThoiVangChunked(Player pl, int totalQty) {
        if (totalQty <= 0) {
            return true;
        }
        List<Item> bag = pl.inventory.itemsBag;
        List<AddedChunk> addedChunks = new ArrayList<>();
        int remaining = totalQty;
        while (remaining > 0) {
            int chunk = Math.min(MAX_TV_STACK, remaining);
            int sizeBefore = bag.size();
            Item[] prevRefs = new Item[sizeBefore];
            int[] prevQtys = new int[sizeBefore];
            for (int i = 0; i < sizeBefore; i++) {
                Item cur = bag.get(i);
                prevRefs[i] = cur;
                prevQtys[i] = cur != null ? cur.quantity : 0;
            }
            Item tv = ItemService.gI().createNewItem((short) 457);
            tv.quantity = chunk;
            boolean added = InventoryService.gI().addItemBag(pl, tv);
            for (int i = 0; i < bag.size(); i++) {
                Item cur = bag.get(i);
                if (cur == null || !cur.isNotNullItem()) {
                    continue;
                }
                if (i >= sizeBefore || cur != prevRefs[i]) {
                    addedChunks.add(new AddedChunk(cur, cur.quantity));
                } else if (cur.quantity > prevQtys[i]) {
                    addedChunks.add(new AddedChunk(cur, cur.quantity - prevQtys[i]));
                }
            }
            if (!added) {
                if (!addedChunks.isEmpty()) {
                    rollbackThoiVang(pl, addedChunks);
                }
                return false;
            }
            remaining -= chunk;
        }
        return true;
    }

    private void rollbackThoiVang(Player pl, List<AddedChunk> addedChunks) {
        for (int i = addedChunks.size() - 1; i >= 0; i--) {
            AddedChunk ac = addedChunks.get(i);
            if (ac.item != null && ac.addedQty > 0) {
                InventoryService.gI().subQuantityItemsBag(pl, ac.item, ac.addedQty);
            }
        }
    }

    private int allocateNextIdLocked() {
        boolean[] used = new boolean[MAX_CONSIGN_ID + 1];
        for (ConsignItem it : ConsignShopManager.gI().listItem) {
            if (it != null && it.id >= 1 && it.id <= MAX_CONSIGN_ID) {
                used[it.id] = true;
            }
        }
        for (int candidate = 1; candidate <= MAX_CONSIGN_ID; candidate++) {
            if (!used[candidate]) {
                return candidate;
            }
        }
        return -1;
    }

    private int nextId() {
        synchronized (ConsignShopManager.gI().listItem) {
            return allocateNextIdLocked();
        }
    }

    private static boolean hasLockedOption(Item item) {
        if (item == null || item.itemOptions == null) {
            return false;
        }
        for (ItemOption opt : item.itemOptions) {
            if (opt != null && opt.optionTemplate != null && opt.optionTemplate.id == 30) {
                return true;
            }
        }
        return false;
    }

    private ThoiVangDebit subThoiVangDebit(Player pl, int quantity) {
        if (pl == null || pl.inventory == null || pl.inventory.itemsBag == null || quantity <= 0) {
            return null;
        }
        List<Item> bag = pl.inventory.itemsBag;
        long totalAvailable = 0L;
        List<Integer> matchedSlots = new ArrayList<>();
        for (int i = 0; i < bag.size(); i++) {
            Item item = bag.get(i);
            if (item != null && item.isNotNullItem() && item.template != null && item.template.id == 457
                    && item.quantity > 0 && !hasLockedOption(item)) {
                totalAvailable += item.quantity;
                matchedSlots.add(i);
                if (totalAvailable >= quantity) {
                    break;
                }
            }
        }
        if (totalAvailable < quantity) {
            return null;
        }
        List<ThoiVangDebit.Entry> entries = new ArrayList<>();
        int remaining = quantity;
        for (int idx : matchedSlots) {
            if (remaining <= 0) {
                break;
            }
            Item item = bag.get(idx);
            if (item == null || !item.isNotNullItem() || item.template == null || item.template.id != 457
                    || item.quantity <= 0 || hasLockedOption(item)) {
                continue;
            }
            int take = Math.min(remaining, item.quantity);
            List<ItemOption> opts = cloneOptions(item.itemOptions);
            short tplId = item.template.id;
            services.InventoryService.gI().subQuantityItemsBag(pl, item, take);
            entries.add(new ThoiVangDebit.Entry(item, idx, tplId, take, opts));
            remaining -= take;
        }
        return new ThoiVangDebit(entries);
    }

    private boolean restoreThoiVangDebit(Player pl, ThoiVangDebit debit) {
        if (debit == null || debit.entries == null || debit.entries.isEmpty()) {
            return true;
        }
        if (pl == null || pl.inventory == null || pl.inventory.itemsBag == null) {
            return false;
        }
        List<Item> bag = pl.inventory.itemsBag;
        boolean allRestored = true;
        for (int i = debit.entries.size() - 1; i >= 0; i--) {
            ThoiVangDebit.Entry entry = debit.entries.get(i);
            if (entry == null || entry.qty <= 0) {
                continue;
            }
            boolean restoredEntry = false;
            if (entry.slotIndex >= 0 && entry.slotIndex < bag.size()) {
                Item slotItem = bag.get(entry.slotIndex);
                if (slotItem == entry.itemRef && slotItem != null && slotItem.isNotNullItem()) {
                    long total = (long) slotItem.quantity + entry.qty;
                    if (total <= Integer.MAX_VALUE) {
                        slotItem.quantity = (int) total;
                        restoredEntry = true;
                    } else {
                        int space = Integer.MAX_VALUE - slotItem.quantity;
                        if (space > 0) {
                            slotItem.quantity = Integer.MAX_VALUE;
                        }
                        int overflow = entry.qty - Math.max(0, space);
                        restoredEntry = overflow <= 0 || addThoiVangChunked(pl, overflow);
                    }
                } else if (slotItem == null || !slotItem.isNotNullItem()) {
                    Item restored = ItemService.gI().createNewItem(entry.templateId, entry.qty);
                    if (restored != null && restored.template != null) {
                        if (restored.itemOptions == null) {
                            restored.itemOptions = new ArrayList<>();
                        } else {
                            restored.itemOptions.clear();
                        }
                        restored.itemOptions.addAll(cloneOptions(entry.options));
                        bag.set(entry.slotIndex, restored);
                        restoredEntry = true;
                    }
                }
            }
            if (!restoredEntry) {
                if (!addThoiVangChunked(pl, entry.qty)) {
                    allRestored = false;
                }
            }
        }
        return allRestored;
    }

    private boolean SubThoiVang(Player pl, int quatity) {
        return subThoiVangDebit(pl, quatity) != null;
    }

    public void buyItem(Player pl, int id) {
        if (pl == null || pl.inventory == null) {
            return;
        }
        boolean needSave = false;
        boolean needRefresh = false;
        boolean needSendBags = false;
        String notify = null;
        synchronized (ConsignShopManager.gI()) {
            synchronized (pl.inventory) {
                if (pl.nPoint == null || pl.nPoint.power < 17000000000L) {
                    notify = "Yêu cầu sức mạnh lớn hơn 17 tỷ";
                    needRefresh = true;
                } else {
                    ConsignItem it = getItemBuy(id);
                    if (it == null || it.isBuy) {
                        notify = "Vật phẩm không tồn tại hoặc đã được bán";
                    } else if (it.player_sell == pl.id) {
                        notify = "Không thể mua vật phẩm bản thân đăng bán";
                        needRefresh = true;
                    } else if (it.goldSell <= 0 && it.gemSell <= 0) {
                        notify = "Giá bán vật phẩm không hợp lệ!";
                    } else if (it.quantity <= 0) {
                        notify = "Số lượng vật phẩm không hợp lệ!";
                    } else if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                        notify = "Hành trang không đủ chỗ trống!";
                    } else {
                        Item item = ItemService.gI().createNewItem(it.itemId);
                        if (item == null || item.template == null) {
                            notify = "Vật phẩm không tồn tại hoặc bị lỗi dữ liệu!";
                        } else {
                            item.quantity = it.quantity;
                            if (item.itemOptions == null) {
                                item.itemOptions = new ArrayList<>();
                            } else {
                                item.itemOptions.clear();
                            }
                            item.itemOptions.addAll(cloneOptions(it.options));
                            boolean isBuy = false;
                            ThoiVangDebit tvDebit = null;
                            if (it.goldSell > 0) {
                                tvDebit = subThoiVangDebit(pl, it.goldSell);
                                if (tvDebit != null) {
                                    isBuy = true;
                                } else {
                                    notify = "Bạn không đủ " + it.goldSell + " Thỏi vàng để mua vật phẩm";
                                }
                            } else if (it.gemSell > 0) {
                                if (pl.inventory.gem >= it.gemSell) {
                                    pl.inventory.subGem(it.gemSell);
                                    isBuy = true;
                                } else {
                                    notify = "Bạn không đủ Ngọc Xanh để mua vật phẩm này!";
                                }
                            }
                            if (isBuy) {
                                boolean added = false;
                                try {
                                    added = InventoryService.gI().addItemBag(pl, item);
                                } catch (Exception ex) {
                                    Logger.logException(ConsignShopService.class, ex);
                                    added = false;
                                }
                                if (added) {
                                    it.isBuy = true;
                                    needSendBags = true;
                                    needSave = true;
                                    needRefresh = true;
                                    notify = "Bạn đã nhận được " + item.template.name;
                                    int accId = pl.session != null ? pl.session.userId : 0;
                                    String cur = it.goldSell > 0 ? "THOI_VANG" : "NGOC";
                                    long amt = it.goldSell > 0 ? it.goldSell : it.gemSell;
                                    HistoryEconomyDAO.insertAsync(
                                            "CONSIGN_BUY",
                                            pl.id,
                                            pl.name,
                                            accId,
                                            it.player_sell,
                                            "#" + it.id,
                                            it.itemId,
                                            item.template.name,
                                            it.quantity,
                                            cur,
                                            amt,
                                            "Mua ký gửi từ người bán #" + it.player_sell
                                    );
                                } else {
                                    // Refund exact deducted thỏi vàng / gem if bag insert unexpectedly fails
                                    if (it.goldSell > 0) {
                                        if (!restoreThoiVangDebit(pl, tvDebit)) {
                                            Logger.error("[ConsignShopService] Failed to refund " + it.goldSell + " TV to player " + pl.id + " for consign item #" + id);
                                            notify = "Giao dịch thất bại và không thể hoàn Thỏi vàng tự động. Vui lòng liên hệ Admin!";
                                        } else {
                                            notify = "Hành trang không đủ chỗ trống!";
                                        }
                                        needSendBags = true;
                                    } else if (it.gemSell > 0) {
                                        pl.inventory.gem = (int) Math.min((long) pl.inventory.gem + it.gemSell, (long) Integer.MAX_VALUE);
                                        notify = "Hành trang không đủ chỗ trống!";
                                    } else {
                                        notify = "Hành trang không đủ chỗ trống!";
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Service.gI().sendMoney(pl);
        if (needSendBags) {
            InventoryService.gI().sendItemBags(pl);
        }
        if (needSave) {
            ConsignShopManager.gI().save();
        }
        if (notify != null) {
            Service.gI().sendThongBao(pl, notify);
        }
        if (needRefresh) {
            openShopKyGui(pl);
        }
    }

    public ConsignItem getItemBuy(int id) {
        for (ConsignItem it : getItemKyGui()) {
            if (it != null && it.id == id) {
                return it;
            }
        }
        return null;
    }

    public ConsignItem getItemBuy(Player pl, int id) {
        synchronized (ConsignShopManager.gI().listItem) {
            for (ConsignItem it : ConsignShopManager.gI().listItem) {
                if (it != null && it.id == id && it.player_sell == pl.id) {
                    return it;
                }
            }
        }
        return null;
    }

    public void openShopKyGui(Player pl, byte index, int page) {
        if (pl == null || pl.getSession() == null) {
            return;
        }
        List<ConsignItem> items = getItemKyGui2(pl, index, 0, Integer.MAX_VALUE);
        int maxPage = items.isEmpty() ? 1 : ((items.size() + 19) / 20);
        int safePage = Math.max(0, page);
        if (safePage >= maxPage) {
            return;
        }
        int from = safePage * 20;
        int to = Math.min(from + 20, items.size());
        List<ConsignPacketItem> itemsSend = new ArrayList<>();
        for (int i = from; i < to && itemsSend.size() < 127; i++) {
            ConsignItem c = items.get(i);
            if (c != null) {
                Item it = ItemService.gI().createNewItem(c.itemId);
                if (it == null || it.template == null) {
                    continue;
                }
                if (it.itemOptions == null) {
                    it.itemOptions = new ArrayList<>();
                } else {
                    it.itemOptions.clear();
                }
                List<ItemOption> clonedOpts = cloneOptions(c.options);
                if (clonedOpts.isEmpty()) {
                    it.itemOptions.add(new ItemOption(73, 0));
                } else {
                    it.itemOptions.addAll(clonedOpts);
                }
                itemsSend.add(new ConsignPacketItem(c, it));
            }
        }
        Message msg = null;
        try {
            int sessionVersion = pl.getSession().version;
            msg = new Message(-100);
            msg.writer().writeByte(index);
            byte tab = (byte) Math.min(127, maxPage);
            msg.writer().writeByte(tab); // max page
            msg.writer().writeByte(Math.min(127, safePage));
            msg.writer().writeByte(itemsSend.size());
            for (int j = 0; j < itemsSend.size(); j++) {
                ConsignPacketItem pair = itemsSend.get(j);
                ConsignItem itk = pair.listing;
                Item it = pair.item;
                msg.writer().writeShort(it.template.id);
                msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, itk.id)));
                msg.writer().writeInt(itk.goldSell);
                msg.writer().writeInt(itk.gemSell);
                msg.writer().writeByte(0); // buy type
                if (sessionVersion >= 222) {
                    msg.writer().writeInt(itk.quantity);
                } else {
                    msg.writer().writeByte(Math.max(0, Math.min(127, itk.quantity)));
                }
                msg.writer().writeByte(itk.player_sell == pl.id ? 1 : 0); // isMe
                List<ItemOption> validOpts = new ArrayList<>();
                for (ItemOption op : it.itemOptions) {
                    if (op != null && op.optionTemplate != null && validOpts.size() < 127) {
                        validOpts.add(op);
                    }
                }
                msg.writer().writeByte(validOpts.size());
                for (int a = 0; a < validOpts.size(); a++) {
                    ItemOption op = validOpts.get(a);
                    msg.writer().writeByte(op.optionTemplate.id);
                    msg.writer().writeShort(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, op.param)));
                }
                msg.writer().writeByte(0);
            }
            pl.sendMessage(msg);
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    public void upItemToTop(Player pl, int id) {
        if (pl == null || pl.idMark == null) {
            return;
        }
        ConsignItem it = getItemBuy(id);
        if (it == null || it.isBuy) {
            Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
            return;
        }
        if (it.player_sell != pl.id) {
            Service.gI().sendThongBao(pl, "Vật phẩm không thuộc quyền sở hữu");
            openShopKyGui(pl);
            return;
        }
        pl.idMark.setIdItemUpTop(id);
        Item tmp = ItemService.gI().createNewItem(it.itemId);
        String name = (tmp != null && tmp.template != null) ? tmp.template.name : "vật phẩm";
        NpcService.gI().createMenuConMeo(pl, ConstNpc.UP_TOP_ITEM, -1, "Bạn có muốn đưa vật phẩm ['" + name + "'] của bản thân lên trang đầu?\nYêu cầu 5 Ngọc Xanh.", "Đồng ý", "Từ Chối");
    }

    public void StartupItemToTop(Player pl) {
        if (pl == null || pl.idMark == null || pl.inventory == null) {
            return;
        }
        boolean needSave = false;
        String notify;
        synchronized (ConsignShopManager.gI()) {
            synchronized (pl.inventory) {
                ConsignItem target = getItemBuy(pl, pl.idMark.getIdItemUpTop());
                if (target == null || target.isBuy) {
                    notify = "Vật phẩm không tồn tại hoặc đã được bán";
                } else if (pl.inventory.gem < 5) {
                    notify = "Bạn cần có ít nhất 5 Ngọc Xanh để đưa vật phẩm lên trang đầu";
                } else {
                    pl.inventory.subGem(5);
                    target.isUpTop = 1;
                    synchronized (ConsignShopManager.gI().listItem) {
                        ConsignShopManager.gI().listItem.sort(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed());
                    }
                    needSave = true;
                    notify = "Đưa vật phẩm lên trang đầu thành công";
                }
            }
        }
        if (needSave) {
            Service.gI().sendMoney(pl);
            ConsignShopManager.gI().save();
            Service.gI().sendThongBao(pl, notify);
            openShopKyGui(pl);
        } else {
            Service.gI().sendThongBao(pl, notify);
        }
    }

    public void claimOrDel(Player pl, byte action, int id) {
        if (pl == null || pl.inventory == null) {
            return;
        }
        boolean needSave = false;
        boolean needSendBags = false;
        boolean needSendMoney = false;
        boolean needRefresh = false;
        String notify = null;
        synchronized (ConsignShopManager.gI()) {
            synchronized (pl.inventory) {
                ConsignItem it = getItemBuy(pl, id);
                switch (action) {
                    case 1: // hủy vật phẩm
                        if (it == null || it.isBuy) {
                            notify = "Vật phẩm không tồn tại hoặc đã được bán";
                        } else if (it.player_sell != pl.id) {
                            notify = "Vật phẩm không thuộc quyền sở hữu";
                            needRefresh = true;
                        } else if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                            notify = "Hành trang không đủ chỗ trống!";
                        } else {
                            Item item = ItemService.gI().createNewItem(it.itemId);
                            if (item == null || item.template == null) {
                                notify = "Vật phẩm không tồn tại hoặc bị lỗi dữ liệu!";
                                break;
                            }
                            item.quantity = it.quantity;
                            if (item.itemOptions == null) {
                                item.itemOptions = new ArrayList<>();
                            }
                            item.itemOptions.addAll(cloneOptions(it.options));
                            boolean removed;
                            synchronized (ConsignShopManager.gI().listItem) {
                                removed = ConsignShopManager.gI().listItem.remove(it);
                            }
                            if (removed) {
                                if (!InventoryService.gI().addItemBag(pl, item)) {
                                    synchronized (ConsignShopManager.gI().listItem) {
                                        ConsignShopManager.gI().listItem.add(it);
                                    }
                                    notify = "Hành trang không đủ chỗ trống!";
                                } else {
                                    needSendBags = true;
                                    needSendMoney = true;
                                    needSave = true;
                                    needRefresh = true;
                                    notify = "Hủy bán vật phẩm thành công";
                                    int accId = pl.session != null ? pl.session.userId : 0;
                                    String cur = it.goldSell > 0 ? "THOI_VANG" : (it.gemSell > 0 ? "NGOC" : "FREE");
                                    long amt = it.goldSell > 0 ? it.goldSell : Math.max(0, it.gemSell);
                                    HistoryEconomyDAO.insertAsync(
                                            "CONSIGN_CANCEL",
                                            pl.id,
                                            pl.name,
                                            accId,
                                            0L,
                                            "#" + it.id,
                                            it.itemId,
                                            item.template.name,
                                            it.quantity,
                                            cur,
                                            amt,
                                            "Hủy đăng bán và nhận lại vật phẩm"
                                    );
                                }
                            }
                        }
                        break;
                    case 2: // nhận tiền
                        if (it == null || !it.isBuy) {
                            notify = "Vật phẩm không tồn tại hoặc chưa được bán";
                        } else if (it.player_sell != pl.id) {
                            notify = "Vật phẩm không thuộc quyền sở hữu";
                            needRefresh = true;
                        } else if (it.goldSell > 0 && InventoryService.gI().getCountEmptyBag(pl) < 1) {
                            notify = "Hành trang không đủ chỗ trống!";
                        } else if (it.goldSell <= 0 && it.gemSell > 0
                                && (long) pl.inventory.gem + Math.max(1L, (long) it.gemSell - ((long) it.gemSell * 10L / 100L)) > Integer.MAX_VALUE) {
                            notify = "Số Ngọc Xanh sau khi nhận vượt quá giới hạn tối đa!";
                        } else {
                            boolean removedSold;
                            synchronized (ConsignShopManager.gI().listItem) {
                                removedSold = ConsignShopManager.gI().listItem.remove(it);
                            }
                            if (removedSold) {
                                if (it.goldSell > 0) {
                                    int netTv = (int) Math.max(1L, (long) it.goldSell - ((long) it.goldSell * 10L / 100L));
                                    if (!addThoiVangChunked(pl, netTv)) {
                                        synchronized (ConsignShopManager.gI().listItem) {
                                            ConsignShopManager.gI().listItem.add(it);
                                        }
                                        notify = "Hành trang không đủ chỗ trống!";
                                    } else {
                                        needSendBags = true;
                                        needSendMoney = true;
                                        needSave = true;
                                        needRefresh = true;
                                        notify = "Bạn đã bán vật phẩm thành công";
                                        int accId = pl.session != null ? pl.session.userId : 0;
                                        HistoryEconomyDAO.insertAsync(
                                                "CONSIGN_CLAIM",
                                                pl.id,
                                                pl.name,
                                                accId,
                                                0L,
                                                "#" + it.id,
                                                it.itemId,
                                                "",
                                                it.quantity,
                                                "THOI_VANG",
                                                netTv,
                                                "Nhận tiền bán ký gửi (giá gốc " + it.goldSell + " TV, sau phí 10%)"
                                        );
                                    }
                                } else if (it.gemSell > 0) {
                                    long netGem = Math.max(1L, (long) it.gemSell - ((long) it.gemSell * 10L / 100L));
                                    pl.inventory.gem = (int) ((long) pl.inventory.gem + netGem);
                                    needSendMoney = true;
                                    needSave = true;
                                    needRefresh = true;
                                    notify = "Bạn đã bán vật phẩm thành công";
                                    int accId = pl.session != null ? pl.session.userId : 0;
                                    HistoryEconomyDAO.insertAsync(
                                            "CONSIGN_CLAIM",
                                            pl.id,
                                            pl.name,
                                            accId,
                                            0L,
                                            "#" + it.id,
                                            it.itemId,
                                            "",
                                            it.quantity,
                                            "NGOC",
                                            netGem,
                                            "Nhận tiền bán ký gửi (giá gốc " + it.gemSell + " Ngọc, sau phí 10%)"
                                    );
                                } else {
                                    needSendMoney = true;
                                    needSave = true;
                                    needRefresh = true;
                                    notify = "Bạn đã bán vật phẩm thành công";
                                }
                            }
                        }
                        break;
                }
            }
        }
        if (needSendBags) {
            InventoryService.gI().sendItemBags(pl);
        }
        if (needSendMoney) {
            Service.gI().sendMoney(pl);
        }
        if (needSave) {
            ConsignShopManager.gI().save();
        }
        if (notify != null) {
            Service.gI().sendThongBao(pl, notify);
        }
        if (needRefresh) {
            openShopKyGui(pl);
        }
    }

    public List<ConsignItem> getItemCanKiGui(Player pl) {
        List<ConsignItem> its = new ArrayList<>();
        if (pl == null || pl.inventory == null) {
            return its;
        }
        synchronized (ConsignShopManager.gI().listItem) {
            ConsignShopManager.gI().listItem.stream().filter((it) -> (it != null && it.player_sell == pl.id)).forEachOrdered((it) -> {
                its.add(it);
            });
        }
        synchronized (pl.inventory) {
            if (pl.inventory.itemsBag != null) {
                for (int i = 0; i < pl.inventory.itemsBag.size(); i++) {
                    Item it = pl.inventory.itemsBag.get(i);
                    if (itemCanConsign(it)) {
                        its.add(new ConsignItem(i, it.template.id, (int) pl.id, (byte) 4, -1, -1, it.quantity, (byte) -1, cloneOptions(it.itemOptions), false));
                    }
                }
            }
        }
        return its;
    }

    public boolean itemCanConsign(Item it) {
        if (it != null && it.template != null) {
            if ((it.itemOptions != null && (it.itemOptions.stream().anyMatch(op -> op != null && op.optionTemplate != null && op.optionTemplate.id == 86)
                    || it.itemOptions.stream().anyMatch(op -> op != null && op.optionTemplate != null && op.optionTemplate.id == 87)))
                    || it.template.type == 14
                    || it.template.type == 15
                    || it.template.type == 6
                    || (it.template.id >= 14 && it.template.id <= 20)) {
                return true;
            }
        }
        return false;
    }

    public int getMaxId() {
        try {
            List<Integer> id = new ArrayList<>();
            synchronized (ConsignShopManager.gI().listItem) {
                ConsignShopManager.gI().listItem.stream().filter((it) -> (it != null)).forEachOrdered((it) -> {
                    id.add(it.id);
                });
            }

            if (id.isEmpty()) {
                return 0;
            }

            return Collections.max(id);
        } catch (Exception e) {
            e.printStackTrace();
            return 0;
        }
    }

    public byte getTabKiGui(Item it) {
        if (it == null || it.template == null) {
            return 3;
        }
        if (it.template.type >= 0 && it.template.type <= 2) {
            return 0;
        } else if ((it.template.type >= 3 && it.template.type <= 4)) {
            return 1;
        } else if (it.template.type == 29) {
            return 2;
        } else {
            return 3;
        }
    }

    public void KiGui(Player pl, int id, int money, byte moneyType, int quantity) {
        if (pl == null || pl.inventory == null) {
            return;
        }
        boolean needSave = false;
        boolean needSendBags = false;
        boolean needSendMoney = false;
        boolean needRefresh = false;
        String notify = null;
        synchronized (ConsignShopManager.gI()) {
            synchronized (pl.inventory) {
                try {
                    if (id < 0 || id >= pl.inventory.itemsBag.size()) {
                        notify = "Ô hành trang không hợp lệ";
                    } else {
                        Item bagItem = pl.inventory.itemsBag.get(id);
                        if (bagItem == null || !bagItem.isNotNullItem() || !itemCanConsign(bagItem)) {
                            notify = "Vật phẩm không thể ký gửi";
                            needRefresh = true;
                        } else {
                            boolean locked = hasLockedOption(bagItem);
                            if (locked) {
                                notify = "Vật phẩm không thể kí gửi";
                                needRefresh = true;
                            } else if (money <= 0 || quantity <= 0 || quantity > 99 || quantity > bagItem.quantity) {
                                notify = "Số lượng hoặc giá bán không hợp lệ (tối đa x99)";
                                needRefresh = true;
                            } else if ((moneyType == 0 && money > 100000) || (moneyType == 1 && money > 1000000) || (moneyType != 0 && moneyType != 1)) {
                                notify = moneyType == 0
                                        ? "không thể ký gửi quá 100000 thỏi vàng"
                                        : (moneyType == 1 ? "không thể ký gửi quá 1000000 ngọc" : "Có lỗi xảy ra");
                                needRefresh = true;
                            } else if (bagItem.template.id == 457 && bagItem.quantity < quantity + 1) {
                                notify = "Bạn cần giữ lại ít nhất 1 thỏi vàng làm phí đăng bán";
                                needRefresh = true;
                            } else if (!pl.inventory.itemsBag.contains(bagItem)) {
                                notify = "Vật phẩm không tồn tại trong hành trang";
                                needRefresh = true;
                            } else {
                                Item it = ItemService.gI().copyItem(bagItem);
                                synchronized (ConsignShopManager.gI().listItem) {
                                    int newId = allocateNextIdLocked();
                                    if (newId < 0) {
                                        notify = "Chợ ký gửi đã đầy, vui lòng thử lại sau";
                                        needRefresh = true;
                                    } else {
                                        ThoiVangDebit feeDebit = subThoiVangDebit(pl, 1);
                                        if (feeDebit == null) {
                                            notify = "Bạn cần có ít nhất 1 thỏi vàng để làm phí đăng bán";
                                        } else if (!pl.inventory.itemsBag.contains(bagItem) || bagItem.quantity < quantity) {
                                            if (!restoreThoiVangDebit(pl, feeDebit)) {
                                                Logger.error("[ConsignShopService] Failed to refund listing fee TV to player " + pl.id);
                                            }
                                            needSendBags = true;
                                            needRefresh = true;
                                            notify = "Số lượng vật phẩm không hợp lệ";
                                        } else {
                                            InventoryService.gI().subQuantityItemsBag(pl, bagItem, quantity);
                                            if (moneyType == 0) {
                                                ConsignShopManager.gI().listItem.add(new ConsignItem(newId, it.template.id, (int) pl.id, getTabKiGui(it), money, -1, quantity, (byte) 0, cloneOptions(it.itemOptions), false));
                                            } else {
                                                ConsignShopManager.gI().listItem.add(new ConsignItem(newId, it.template.id, (int) pl.id, getTabKiGui(it), -1, money, quantity, (byte) 0, cloneOptions(it.itemOptions), false));
                                            }
                                            needSendBags = true;
                                            needSendMoney = true;
                                            needRefresh = true;
                                            needSave = true;
                                            notify = "Đăng bán thành công";
                                            int accId = pl.session != null ? pl.session.userId : 0;
                                            HistoryEconomyDAO.insertAsync(
                                                    "CONSIGN_LIST",
                                                    pl.id,
                                                    pl.name,
                                                    accId,
                                                    0L,
                                                    "#" + newId,
                                                    it.template.id,
                                                    it.template.name,
                                                    quantity,
                                                    moneyType == 0 ? "THOI_VANG" : "NGOC",
                                                    money,
                                                    "Đăng bán ký gửi (phí 1 Thỏi vàng)"
                                            );
                                        }
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        if (needSendBags) {
            InventoryService.gI().sendItemBags(pl);
        }
        if (needRefresh) {
            openShopKyGui(pl);
        }
        if (needSendMoney) {
            Service.gI().sendMoney(pl);
        }
        if (notify != null) {
            Service.gI().sendThongBao(pl, notify);
        }
        if (needSave) {
            ConsignShopManager.gI().save();
        }
    }

    public void openShopKyGui(Player pl) {
        if (pl == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-44);
            msg.writer().writeByte(2);
            msg.writer().writeByte(5);
            for (byte i = 0; i < 5; i++) {
                if (i == 4) {
                    List<ConsignItem> rawItems = getItemCanKiGui(pl);
                    List<ConsignPacketItem> itemsCanKiGui = new ArrayList<>();
                    for (ConsignItem c : rawItems) {
                        if (c != null && itemsCanKiGui.size() < 127) {
                            Item it = ItemService.gI().createNewItem(c.itemId);
                            if (it == null || it.template == null) {
                                continue;
                            }
                            if (it.itemOptions == null) {
                                it.itemOptions = new ArrayList<>();
                            } else {
                                it.itemOptions.clear();
                            }
                            List<ItemOption> clonedOpts = cloneOptions(c.options);
                            if (clonedOpts.isEmpty()) {
                                it.itemOptions.add(new ItemOption(73, 0));
                            } else {
                                it.itemOptions.addAll(clonedOpts);
                            }
                            itemsCanKiGui.add(new ConsignPacketItem(c, it));
                        }
                    }
                    msg.writer().writeUTF(ConsignShopManager.gI().tabName[i]);
                    msg.writer().writeByte(0);
                    msg.writer().writeByte(itemsCanKiGui.size());
                    for (int j = 0; j < itemsCanKiGui.size(); j++) {
                        ConsignPacketItem pair = itemsCanKiGui.get(j);
                        ConsignItem itk = pair.listing;
                        Item it = pair.item;
                        msg.writer().writeShort(it.template.id);
                        msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, itk.id)));
                        msg.writer().writeInt(itk.goldSell);
                        msg.writer().writeInt(itk.gemSell);
                        if (itk.tab == 4 || getItemBuy(pl, itk.id) == null) {
                            msg.writer().writeByte(0); // buy type
                        } else if (itk.isBuy) {
                            msg.writer().writeByte(2);
                        } else {
                            msg.writer().writeByte(1);
                        }
                        msg.writer().writeInt(itk.quantity);
                        msg.writer().writeByte(1); // isMe
                        List<ItemOption> validOpts = new ArrayList<>();
                        for (ItemOption op : it.itemOptions) {
                            if (op != null && op.optionTemplate != null && validOpts.size() < 127) {
                                validOpts.add(op);
                            }
                        }
                        msg.writer().writeByte(validOpts.size());
                        for (int a = 0; a < validOpts.size(); a++) {
                            ItemOption op = validOpts.get(a);
                            msg.writer().writeByte(op.optionTemplate.id);
                            msg.writer().writeShort(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, op.param)));
                        }
                        msg.writer().writeByte(0);
                        msg.writer().writeByte(0);
                    }
                } else {
                    List<ConsignItem> items = getItemKyGui2(pl, i, 0, Integer.MAX_VALUE);
                    int sendCount = Math.min(20, items.size());
                    List<ConsignPacketItem> itemsSend = new ArrayList<>();
                    for (int k = 0; k < sendCount && itemsSend.size() < 127; k++) {
                        ConsignItem c = items.get(k);
                        if (c != null) {
                            Item it = ItemService.gI().createNewItem(c.itemId);
                            if (it == null || it.template == null) {
                                continue;
                            }
                            if (it.itemOptions == null) {
                                it.itemOptions = new ArrayList<>();
                            } else {
                                it.itemOptions.clear();
                            }
                            List<ItemOption> clonedOpts = cloneOptions(c.options);
                            if (clonedOpts.isEmpty()) {
                                it.itemOptions.add(new ItemOption(73, 0));
                            } else {
                                it.itemOptions.addAll(clonedOpts);
                            }
                            itemsSend.add(new ConsignPacketItem(c, it));
                        }
                    }
                    msg.writer().writeUTF(ConsignShopManager.gI().tabName[i]);
                    byte tab = (byte) Math.min(127, items.isEmpty() ? 1 : ((items.size() + 19) / 20));
                    msg.writer().writeByte(tab); // max page
                    msg.writer().writeByte(itemsSend.size());
                    for (int j = 0; j < itemsSend.size(); j++) {
                        ConsignPacketItem pair = itemsSend.get(j);
                        ConsignItem itk = pair.listing;
                        Item it = pair.item;
                        msg.writer().writeShort(it.template.id);
                        msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, itk.id)));
                        msg.writer().writeInt(itk.goldSell);
                        msg.writer().writeInt(itk.gemSell);
                        msg.writer().writeByte(0); // buy type
                        msg.writer().writeInt(itk.quantity);
                        msg.writer().writeByte(itk.player_sell == pl.id ? 1 : 0); // isMe     
                        List<ItemOption> validOpts = new ArrayList<>();
                        for (ItemOption op : it.itemOptions) {
                            if (op != null && op.optionTemplate != null && validOpts.size() < 127) {
                                validOpts.add(op);
                            }
                        }
                        msg.writer().writeByte(validOpts.size());
                        for (int a = 0; a < validOpts.size(); a++) {
                            ItemOption op = validOpts.get(a);
                            msg.writer().writeByte(op.optionTemplate.id);
                            msg.writer().writeShort(Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, op.param)));
                        }
                        msg.writer().writeByte(0);
                        msg.writer().writeByte(0);
                    }
                }
            }
            pl.sendMessage(msg);
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }
}
