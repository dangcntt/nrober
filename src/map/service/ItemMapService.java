package map.service;

import event.EventManager;
import item.Item;
import map.ItemMap;
import player.Player;
import network.Message;
import services.InventoryService;
import services.Service;
import utils.Logger;
import utils.Util;

public class ItemMapService {

    private static ItemMapService instance;

    public static ItemMapService gI() {
        if (instance == null) {
            instance = new ItemMapService();
        }
        return instance;
    }

    public void pickItem(Player player, int itemMapId, boolean isThuHut) {
        if (player != null && player.zone != null && player.idMark != null) {
            if (isThuHut || player.isBot || Util.canDoWithTime(player.idMark.getLastTimePickItem(), 1000)) {
                ItemMap target = player.zone.getItemMapByItemMapId(itemMapId);
                boolean isNoelBox = EventManager.CHRISTMAS
                        && target != null
                        && target.itemTemplate != null
                        && target.itemTemplate.id == 648;
                int beforeTatQty = 0;
                if (isNoelBox) {
                    Item tat = InventoryService.gI().findItemBag(player, 649);
                    if (tat == null || tat.quantity < 1) {
                        Service.gI().sendThongBao(player, "Cần có Tất (vớ) Giáng Sinh để nhặt Hộp quà!");
                        return;
                    }
                    beforeTatQty = tat.quantity;
                }
                player.zone.pickItem(player, itemMapId);
                if (isNoelBox && player.zone.getItemMapByItemMapId(itemMapId) == null) {
                    // Zone.pickItem already subtracts 1 x item 649 on pickup; only fallback if it did not.
                    Item tatAfter = InventoryService.gI().findItemBag(player, 649);
                    if (tatAfter != null && tatAfter.quantity >= beforeTatQty) {
                        InventoryService.gI().subQuantityItemsBag(player, tatAfter, 1);
                        InventoryService.gI().sendItemBags(player);
                    }
                }
                player.idMark.setLastTimePickItem(System.currentTimeMillis());
            }
        }
    }

    public void removeItemMapAndSendClient(ItemMap itemMap) {
        sendItemMapDisappear(itemMap);
        removeItemMap(itemMap);
    }

    public void sendItemMapDisappear(ItemMap itemMap) {
        Message msg;
        try {
            msg = new Message(-21);
            msg.writer().writeShort(itemMap.itemMapId);
            Service.gI().sendMessAllPlayerInMap(itemMap.zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(ItemMapService.class, e);
        }
    }

    public void removeItemMap(ItemMap itemMap) {
        itemMap.zone.removeItemMap(itemMap);
        itemMap.dispose();
    }

    public boolean findItemMapByPlayer(Player player, int tempId) {
        for (ItemMap it : player.zone.items) {
            if (it.playerId == player.id && it.itemTemplate.id == tempId) {
                return true;
            }
        }
        return false;
    }

    public boolean isBlackBall(int tempId) {
        return tempId >= 372 && tempId <= 378;
    }

    public boolean isNamecBall(int tempId) {
        return tempId >= 353 && tempId <= 360;
    }

    public boolean isNamecBallStone(int tempId) {
        return tempId == 362;
    }
}
