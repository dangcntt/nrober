package services_func;

import item.Item;
import java.io.IOException;
import java.util.ArrayList;
import player.Player;
import network.Message;
import services.RewardService;
import services.Service;
import java.util.List;
import services.InventoryService;
import services.ItemService;

/**
 *
 * @author By beardev
 * 
 */

public class LuckyRound {

    private static final byte MAX_ITEM_IN_BOX = 100;

    public static final byte USING_GEM = 7;
    public static final byte USING_GOLD = 0;
    public static final byte USING_TICKET = 1;

    private static final byte PRICE_GEM = 4;
    private static final int PRICE_GOLD = 250000000;
    private static final int PRICE_TICKET = 1;
    private static final int TICKET = 821;

    private static LuckyRound instance;

    public static LuckyRound gI() {
        if (instance == null) {
            instance = new LuckyRound();
        }
        return instance;
    }

    public void openCrackBallUI(Player pl, byte type) {
        pl.idMark.setTypeLuckyRound(type);
        Message msg = null;
        try {
            msg = new Message(-127);
            msg.writer().writeByte(0);
            msg.writer().writeByte(7);
            for (int i = 0; i < 7; i++) {
                msg.writer().writeShort(419 + i);
            }
            msg.writer().writeByte(type);
            msg.writer().writeInt(type == USING_GEM ? PRICE_GEM : PRICE_GOLD);
            msg.writer().writeShort(-1);
            pl.sendMessage(msg);
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void openCrackBallVipUI(Player pl, byte type) {
        pl.idMark.setTypeLuckyRound(type);
        Message msg = null;
        try {
            msg = new Message(-127);
            msg.writer().writeByte(0);
            msg.writer().writeByte(7);
            for (int i = 0; i < 7; i++) {
                msg.writer().writeShort(419);
            }
            msg.writer().writeByte(type);
            msg.writer().writeInt(type == USING_GEM ? PRICE_GEM : PRICE_GOLD);
            msg.writer().writeShort(-1);
            pl.sendMessage(msg);
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void readOpenBall(Player player, Message msg) {
        if (player == null || player.idMark == null || msg == null) {
            return;
        }
        try {
            msg.reader().readByte();
            byte count = msg.reader().readByte();
            switch (player.idMark.getTypeLuckyRound()) {
                case USING_GEM:
                    openBallByGem(player, count);
                    break;
                case USING_GOLD:
                    openBallByGold(player, count);
                    break;
                case USING_TICKET:
                    openBallByTicket(player, count);
                    break;
            }
        } catch (Exception e) {
            switch (player.idMark.getTypeLuckyRound()) {
                case USING_GEM:
                    openCrackBallVipUI(player, player.idMark.getTypeLuckyRound());
                    break;
                default:
                    openCrackBallUI(player, player.idMark.getTypeLuckyRound());
                    break;
            }
        }
    }

    private void openBallByGem(Player player, byte count) {
        if (player == null || player.inventory == null) {
            return;
        }
        if (count <= 0 || count > MAX_ITEM_IN_BOX) {
            Service.gI().sendThongBao(player, "Số lượng không hợp lệ");
            sendReward(player, new ArrayList<>());
            return;
        }
        long gemNeed = (long) count * PRICE_GEM;
        List<Item> reward = null;
        String error = null;
        synchronized (player.inventory) {
            if (player.inventory.gem < gemNeed) {
                error = "Bạn không đủ ngọc để mở";
            } else if (count + player.inventory.itemsBoxCrackBall.size() <= MAX_ITEM_IN_BOX) {
                player.inventory.gem -= (int) gemNeed;
                reward = RewardService.gI().getListItemLuckyRound(player, count, true);
                addItemToBox(player, reward);
            } else {
                error = "Rương phụ đã đầy";
            }
        }
        if (error != null) {
            Service.gI().sendThongBao(player, error);
            sendReward(player, new ArrayList<>());
        } else {
            sendReward(player, reward);
            Service.gI().sendMoney(player);
        }
    }

    private void openBallByGold(Player player, byte count) {
        if (player == null || player.inventory == null) {
            return;
        }
        if (count <= 0 || count > MAX_ITEM_IN_BOX) {
            Service.gI().sendThongBao(player, "Số lượng không hợp lệ");
            sendReward(player, new ArrayList<>());
            return;
        }
        long goldNeed = (long) count * PRICE_GOLD;
        List<Item> reward = null;
        String error = null;
        synchronized (player.inventory) {
            if (player.inventory.gold < goldNeed) {
                error = "Bạn không đủ vàng để mở";
            } else if (count + player.inventory.itemsBoxCrackBall.size() <= MAX_ITEM_IN_BOX) {
                player.inventory.gold -= goldNeed;
                reward = RewardService.gI().getListItemLuckyRound(player, count, false);
                addItemToBox(player, reward);
            } else {
                error = "Rương phụ đã đầy";
            }
        }
        if (error != null) {
            Service.gI().sendThongBao(player, error);
            sendReward(player, new ArrayList<>());
        } else {
            sendReward(player, reward);
            Service.gI().sendMoney(player);
        }
    }

    private void openBallByTicket(Player player, byte count) {
        if (player == null || player.inventory == null) {
            return;
        }
        if (count <= 0 || count > MAX_ITEM_IN_BOX) {
            Service.gI().sendThongBao(player, "Số lượng không hợp lệ");
            sendReward(player, new ArrayList<>());
            return;
        }
        long ticketNeed = (long) count * PRICE_TICKET;
        List<Item> reward = null;
        String error = null;
        synchronized (player.inventory) {
            Item ticket = InventoryService.gI().findItemBag(player, TICKET);
            if (ticket == null || ticket.quantity < ticketNeed) {
                error = "Bạn không đủ " + ItemService.gI().createNewItem((short) TICKET).template.name + " để quay";
            } else if (count + player.inventory.itemsBoxCrackBall.size() <= MAX_ITEM_IN_BOX) {
                InventoryService.gI().subQuantityItemsBag(player, ticket, (int) ticketNeed);
                reward = RewardService.gI().getListItemLuckyRound(player, count, true);
                addItemToBox(player, reward);
            } else {
                error = "Rương phụ đã đầy";
            }
        }
        if (error != null) {
            Service.gI().sendThongBao(player, error);
            sendReward(player, new ArrayList<>());
        } else {
            InventoryService.gI().sendItemBags(player);
            sendReward(player, reward);
            Service.gI().sendMoney(player);
        }
    }

    private void sendReward(Player player, List<Item> items) {
        if (player == null || items == null) {
            return;
        }
        List<Item> validItems = new ArrayList<>();
        for (Item item : items) {
            if (item != null && item.template != null) {
                validItems.add(item);
            }
        }
        Message msg = null;
        try {
            msg = new Message(-127);
            msg.writer().writeByte(1);
            msg.writer().writeByte(validItems.size());
            for (Item item : validItems) {
                msg.writer().writeShort(item.template.iconID);
            }
            player.sendMessage(msg);
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private void addItemToBox(Player player, List<Item> items) {
        player.inventory.itemsBoxCrackBall.addAll(items);
    }
}
