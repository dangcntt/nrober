package shop_ky_gui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import consts.ConstNpc;
import item.Item;
import item.Item.ItemOption;
import map.service.NpcService;
import network.Message;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;

/**
 *
 * @author By beardev
 * 
 */

public class ConsignShopService {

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
        for (int i = 0; i < item.itemOptions.size(); i++) {
            if (item.itemOptions.get(i).optionTemplate.id == 86) {
                return true;
            }
        }
        return false;
    }

    private boolean SubThoiVang(Player pl, int quatity) {
        for (Item item : pl.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.id == 457 && item.quantity >= quatity) {
                services.InventoryService.gI().subQuantityItemsBag(pl, item, quatity);
                return true;
            }
        }
        return false;
    }

    public void buyItem(Player pl, int id) {
        synchronized (ConsignShopManager.gI()) {
            if (pl.nPoint.power < 17000000000L) {
                Service.gI().sendThongBao(pl, "Yêu cầu sức mạnh lớn hơn 17 tỷ");
                openShopKyGui(pl);
                return;
            }
            ConsignItem it = getItemBuy(id);
            if (it == null || it.isBuy) {
                Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
                return;
            }
            if (it.player_sell == pl.id) {
                Service.gI().sendThongBao(pl, "Không thể mua vật phẩm bản thân đăng bán");
                openShopKyGui(pl);
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                return;
            }
            boolean isBuy = false;
            if (it.goldSell > 0) {
                if (SubThoiVang(pl, it.goldSell)) {
                    isBuy = true;
                } else {
                    Service.gI().sendThongBao(pl, "Bạn không đủ " + it.goldSell + " Thỏi vàng để mua vật phẩm");
                    isBuy = false;
                }
            } else if (it.gemSell > 0) {
                if (pl.inventory.gem >= it.gemSell) {
                    pl.inventory.subGem(it.gemSell);
                    isBuy = true;
                } else {
                    Service.gI().sendThongBao(pl, "Bạn không đủ Ngọc Xanh để mua vật phẩm này!");
                    isBuy = false;
                }
            }
            Service.gI().sendMoney(pl);
            if (isBuy) {
                Item item = ItemService.gI().createNewItem(it.itemId);
                item.quantity = it.quantity;
                item.itemOptions.clear();
                item.itemOptions.addAll(cloneOptions(it.options));
                if (InventoryService.gI().addItemBag(pl, item)) {
                    it.isBuy = true;
                    InventoryService.gI().sendItemBags(pl);
                    Service.gI().sendThongBao(pl, "Bạn đã nhận được " + item.template.name);
                    ConsignShopManager.gI().save();
                    openShopKyGui(pl);
                } else {
                    // Refund if bag insert unexpectedly fails
                    if (it.goldSell > 0) {
                        Item refundTv = ItemService.gI().createNewItem((short) 457);
                        refundTv.quantity = it.goldSell;
                        InventoryService.gI().addItemBag(pl, refundTv);
                        InventoryService.gI().sendItemBags(pl);
                    } else if (it.gemSell > 0) {
                        pl.inventory.gem = (int) Math.min((long) pl.inventory.gem + it.gemSell, (long) Integer.MAX_VALUE);
                        Service.gI().sendMoney(pl);
                    }
                    Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                }
            }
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
        List<ConsignItem> items = getItemKyGui(pl, index);
        int maxPage = items.isEmpty() ? 1 : ((items.size() + 19) / 20);
        int safePage = Math.max(0, page);
        if (safePage >= maxPage) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-100);
            msg.writer().writeByte(index);
            List<ConsignItem> itemsSend = getItemKyGui2(pl, index, safePage * 20, safePage * 20 + 20);
            byte tab = (byte) Math.min(127, maxPage);
            msg.writer().writeByte(tab); // max page
            msg.writer().writeByte(safePage);
            msg.writer().writeByte(itemsSend.size());
            for (int j = 0; j < itemsSend.size(); j++) {
                ConsignItem itk = itemsSend.get(j);
                Item it = ItemService.gI().createNewItem(itk.itemId);
                it.itemOptions.clear();
                if (itk.options.isEmpty()) {
                    it.itemOptions.add(new ItemOption(73, 0));
                } else {
                    for (ItemOption op : itk.options) {
                        if (op != null && op.optionTemplate != null) {
                            it.itemOptions.add(new ItemOption(op.optionTemplate.id, op.param));
                        }
                    }
                }
                msg.writer().writeShort(it.template.id);
                msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, itk.id)));
                msg.writer().writeInt(itk.goldSell);
                msg.writer().writeInt(itk.gemSell);
                msg.writer().writeByte(0); // buy type
                if (pl.getSession().version >= 222) {
                    msg.writer().writeInt(itk.quantity);
                } else {
                    msg.writer().writeByte(itk.quantity);
                }
                msg.writer().writeByte(itk.player_sell == pl.id ? 1 : 0); // isMe
                msg.writer().writeByte(it.itemOptions.size());
                for (int a = 0; a < it.itemOptions.size(); a++) {
                    msg.writer().writeByte(it.itemOptions.get(a).optionTemplate.id);
                    msg.writer().writeShort(it.itemOptions.get(a).param);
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
        NpcService.gI().createMenuConMeo(pl, ConstNpc.UP_TOP_ITEM, -1, "Bạn có muốn đưa vật phẩm ['" + ItemService.gI().createNewItem(it.itemId).template.name + "'] của bản thân lên trang đầu?\nYêu cầu 5 Ngọc Xanh.", "Đồng ý", "Từ Chối");
    }

    public void StartupItemToTop(Player pl) {
        synchronized (ConsignShopManager.gI()) {
            ConsignItem target = getItemBuy(pl, pl.idMark.getIdItemUpTop());
            if (target == null || target.isBuy) {
                Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
                return;
            }
            if (pl.inventory.gem < 5) {
                Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 5 Ngọc Xanh để đưa vật phẩm lên trang đầu");
                return;
            }
            pl.inventory.subGem(5);
            Service.gI().sendMoney(pl);
            target.isUpTop = 1;
            Service.gI().sendThongBao(pl, "Đưa vật phẩm lên trang đầu thành công");

            synchronized (ConsignShopManager.gI().listItem) {
                ConsignShopManager.gI().listItem.sort(Comparator.comparingInt((ConsignItem it) -> it.isUpTop).reversed());
            }

            ConsignShopManager.gI().save();
            openShopKyGui(pl);
        }
    }

    public void claimOrDel(Player pl, byte action, int id) {
        synchronized (ConsignShopManager.gI()) {
            ConsignItem it = getItemBuy(pl, id);
            switch (action) {
                case 1: // hủy vật phẩm
                    if (it == null || it.isBuy) {
                        Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc đã được bán");
                        return;
                    }
                    if (it.player_sell != pl.id) {
                        Service.gI().sendThongBao(pl, "Vật phẩm không thuộc quyền sở hữu");
                        openShopKyGui(pl);
                        return;
                    }
                    if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                        Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                        return;
                    }
                    Item item = ItemService.gI().createNewItem(it.itemId);
                    item.quantity = it.quantity;
                    for (ItemOption op : it.options) {
                        if (op != null && op.optionTemplate != null) {
                            item.itemOptions.add(new ItemOption(op.optionTemplate.id, op.param));
                        }
                    }
                    boolean removed;
                    synchronized (ConsignShopManager.gI().listItem) {
                        removed = ConsignShopManager.gI().listItem.remove(it);
                    }
                    if (removed) {
                        InventoryService.gI().addItemBag(pl, item);
                        InventoryService.gI().sendItemBags(pl);
                        Service.gI().sendMoney(pl);
                        ConsignShopManager.gI().save();
                        Service.gI().sendThongBao(pl, "Hủy bán vật phẩm thành công");
                        openShopKyGui(pl);
                    }
                    break;
                case 2: // nhận tiền
                    if (it == null || !it.isBuy) {
                        Service.gI().sendThongBao(pl, "Vật phẩm không tồn tại hoặc chưa được bán");
                        return;
                    }
                    if (it.player_sell != pl.id) {
                        Service.gI().sendThongBao(pl, "Vật phẩm không thuộc quyền sở hữu");
                        openShopKyGui(pl);
                        return;
                    }
                    if (it.goldSell > 0 && InventoryService.gI().getCountEmptyBag(pl) < 1) {
                        Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                        return;
                    }
                    boolean removedSold;
                    synchronized (ConsignShopManager.gI().listItem) {
                        removedSold = ConsignShopManager.gI().listItem.remove(it);
                    }
                    if (removedSold) {
                        if (it.goldSell > 0) {
                            int netTv = (int) Math.max(1L, (long) it.goldSell - ((long) it.goldSell * 10L / 100L));
                            Item tvAdd = ItemService.gI().createNewItem((short) 457);
                            tvAdd.quantity = netTv;
                            if (!InventoryService.gI().addItemBag(pl, tvAdd)) {
                                synchronized (ConsignShopManager.gI().listItem) {
                                    ConsignShopManager.gI().listItem.add(it);
                                }
                                Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                                return;
                            }
                            InventoryService.gI().sendItemBags(pl);
                        } else if (it.gemSell > 0) {
                            long netGem = Math.max(1L, (long) it.gemSell - ((long) it.gemSell * 10L / 100L));
                            pl.inventory.gem = (int) Math.min((long) pl.inventory.gem + netGem, (long) Integer.MAX_VALUE);
                        }
                        Service.gI().sendMoney(pl);
                        ConsignShopManager.gI().save();
                        Service.gI().sendThongBao(pl, "Bạn đã bán vật phẩm thành công");
                        openShopKyGui(pl);
                    }
                    break;
            }
        }
    }

    public List<ConsignItem> getItemCanKiGui(Player pl) {
        List<ConsignItem> its = new ArrayList<>();
        synchronized (ConsignShopManager.gI().listItem) {
            ConsignShopManager.gI().listItem.stream().filter((it) -> (it != null && it.player_sell == pl.id)).forEachOrdered((it) -> {
                its.add(it);
            });
        }
        pl.inventory.itemsBag.stream().filter((it) -> (itemCanConsign(it))).forEachOrdered((it) -> {
            its.add(new ConsignItem(InventoryService.gI().getIndexBag(pl, it), it.template.id, (int) pl.id, (byte) 4, -1, -1, it.quantity, (byte) -1, it.itemOptions, false));
        });
        return its;
    }

    public boolean itemCanConsign(Item it) {
        if (it != null && it.template != null) {
            if (it.itemOptions.stream().anyMatch(op -> op.optionTemplate.id == 86)
                    || it.itemOptions.stream().anyMatch(op -> op.optionTemplate.id == 87)
                    || it.template.type == 14
                    || it.template.type == 15
                    || it.template.type == 6
                    || it.template.id >= 14 && it.template.id <= 20) {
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
        synchronized (ConsignShopManager.gI()) {
            try {
                if (id < 0 || id >= pl.inventory.itemsBag.size()) {
                    Service.gI().sendThongBao(pl, "Ô hành trang không hợp lệ");
                    return;
                }
                Item bagItem = pl.inventory.itemsBag.get(id);
                if (bagItem == null || !bagItem.isNotNullItem() || !itemCanConsign(bagItem)) {
                    Service.gI().sendThongBao(pl, "Vật phẩm không thể ký gửi");
                    openShopKyGui(pl);
                    return;
                }
                for (Item.ItemOption opt : bagItem.itemOptions) {
                    if (opt != null && opt.optionTemplate != null && opt.optionTemplate.id == 30) {
                        Service.gI().sendThongBao(pl, "Vật phẩm không thể kí gửi");
                        openShopKyGui(pl);
                        return;
                    }
                }
                if (money <= 0 || quantity <= 0 || quantity > 99 || quantity > bagItem.quantity) {
                    Service.gI().sendThongBao(pl, "Số lượng hoặc giá bán không hợp lệ (tối đa x99)");
                    openShopKyGui(pl);
                    return;
                }
                if ((moneyType == 0 && money > 100000) || (moneyType == 1 && money > 1000000) || (moneyType != 0 && moneyType != 1)) {
                    Service.gI().sendThongBao(pl, moneyType == 0
                            ? "không thể ký gửi quá 100000 thỏi vàng"
                            : (moneyType == 1 ? "không thể ký gửi quá 1000000 ngọc" : "Có lỗi xảy ra"));
                    openShopKyGui(pl);
                    return;
                }
                if (bagItem.template.id == 457 && bagItem.quantity < quantity + 1) {
                    Service.gI().sendThongBao(pl, "Bạn cần giữ lại ít nhất 1 thỏi vàng làm phí đăng bán");
                    openShopKyGui(pl);
                    return;
                }
                Item it = ItemService.gI().copyItem(bagItem);
                if (!SubThoiVang(pl, 1)) {
                    Service.gI().sendThongBao(pl, "Bạn cần có ít nhất 1 thỏi vàng để làm phí đăng bán");
                    return;
                }
                if (bagItem.quantity < quantity) {
                    Item refund = ItemService.gI().createNewItem((short) 457);
                    refund.quantity = 1;
                    InventoryService.gI().addItemBag(pl, refund);
                    InventoryService.gI().sendItemBags(pl);
                    Service.gI().sendThongBao(pl, "Số lượng vật phẩm không hợp lệ");
                    openShopKyGui(pl);
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(pl, bagItem, quantity);
                if (moneyType == 0) {
                    ConsignShopManager.gI().listItem.add(new ConsignItem(getMaxId() + 1, it.template.id, (int) pl.id, getTabKiGui(it), money, -1, quantity, (byte) 0, cloneOptions(it.itemOptions), false));
                } else {
                    ConsignShopManager.gI().listItem.add(new ConsignItem(getMaxId() + 1, it.template.id, (int) pl.id, getTabKiGui(it), -1, money, quantity, (byte) 0, cloneOptions(it.itemOptions), false));
                }
                InventoryService.gI().sendItemBags(pl);
                openShopKyGui(pl);
                Service.gI().sendMoney(pl);
                Service.gI().sendThongBao(pl, "Đăng bán thành công");
                ConsignShopManager.gI().save();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void openShopKyGui(Player pl) {
        Message msg = null;
        try {
            msg = new Message(-44);
            msg.writer().writeByte(2);
            msg.writer().writeByte(5);
            for (byte i = 0; i < 5; i++) {
                if (i == 4) {
                    List<ConsignItem> itemsCanKiGui = getItemCanKiGui(pl);
                    msg.writer().writeUTF(ConsignShopManager.gI().tabName[i]);
                    msg.writer().writeByte(0);
                    msg.writer().writeByte(itemsCanKiGui.size());
                    for (int j = 0; j < itemsCanKiGui.size(); j++) {
                        ConsignItem itk = itemsCanKiGui.get(j);
                        if (itk == null) {
                            continue;
                        }
                        Item it = ItemService.gI().createNewItem(itk.itemId);
                        it.itemOptions.clear();
                        if (itk.options.isEmpty()) {
                            it.itemOptions.add(new ItemOption(73, 0));
                        } else {
                            it.itemOptions.addAll(itk.options);
                        }
                        msg.writer().writeShort(it.template.id);
                        msg.writer().writeShort(itk.id);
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
                        msg.writer().writeByte(it.itemOptions.size());
                        for (int a = 0; a < it.itemOptions.size(); a++) {
                            msg.writer().writeByte(it.itemOptions.get(a).optionTemplate.id);
                            msg.writer().writeShort(it.itemOptions.get(a).param);
                        }
                        msg.writer().writeByte(0);
                        msg.writer().writeByte(0);
                    }
                } else {
                    List<ConsignItem> items = getItemKyGui(pl, i);
                    List<ConsignItem> itemsSend = getItemKyGui2(pl, i, 0, 20);
                    msg.writer().writeUTF(ConsignShopManager.gI().tabName[i]);
                    byte tab = (byte) Math.min(127, items.isEmpty() ? 1 : ((items.size() + 19) / 20));
                    msg.writer().writeByte(tab); // max page
                    msg.writer().writeByte(itemsSend.size());
                    for (int j = 0; j < itemsSend.size(); j++) {
                        ConsignItem itk = itemsSend.get(j);
                        Item it = ItemService.gI().createNewItem(itk.itemId);
                        it.itemOptions.clear();
                        if (itk.options.isEmpty()) {
                            it.itemOptions.add(new ItemOption(73, 0));
                        } else {
                            for (ItemOption op : itk.options) {
                                if (op != null && op.optionTemplate != null) {
                                    it.itemOptions.add(new ItemOption(op.optionTemplate.id, op.param));
                                }
                            }
                        }
                        msg.writer().writeShort(it.template.id);
                        msg.writer().writeShort(Math.max(0, Math.min(Short.MAX_VALUE, itk.id)));
                        msg.writer().writeInt(itk.goldSell);
                        msg.writer().writeInt(itk.gemSell);
                        msg.writer().writeByte(0); // buy type
                        msg.writer().writeInt(itk.quantity);
                        msg.writer().writeByte(itk.player_sell == pl.id ? 1 : 0); // isMe     
                        msg.writer().writeByte(it.itemOptions.size());
                        for (int a = 0; a < it.itemOptions.size(); a++) {
                            msg.writer().writeByte(it.itemOptions.get(a).optionTemplate.id);
                            msg.writer().writeShort(it.itemOptions.get(a).param);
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
