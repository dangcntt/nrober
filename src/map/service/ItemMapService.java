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
                if (isNoelBox) {
                    Item tat = InventoryService.gI().findItemBag(player, 649);
                    if (tat == null || tat.quantity < 1) {
                        Service.gI().sendThongBao(player, "Cần có Tất (vớ) Giáng Sinh để nhặt Hộp quà!");
                        return;
                    }
                }
                // Zone.pickItem subtracts 1 x item 649 atomically inside synchronized(itemMap) only on successful pickup.
                player.zone.pickItem(player, itemMapId);
                player.idMark.setLastTimePickItem(System.currentTimeMillis());
            }
        }
    }

    public void removeItemMapAndSendClient(ItemMap itemMap) {
        if (itemMap == null) {
            return;
        }
        sendItemMapDisappear(itemMap);
        removeItemMap(itemMap);
    }

    public void sendItemMapDisappear(ItemMap itemMap) {
        if (itemMap == null || itemMap.zone == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-21);
            msg.writer().writeShort(itemMap.itemMapId);
            Service.gI().sendMessAllPlayerInMap(itemMap.zone, msg);
        } catch (Exception e) {
            Logger.logException(ItemMapService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void removeItemMap(ItemMap itemMap) {
        if (itemMap == null) {
            return;
        }
        if (itemMap.zone != null) {
            itemMap.zone.removeItemMap(itemMap);
        }
        itemMap.dispose();
    }

    public boolean findItemMapByPlayer(Player player, int tempId) {
        if (player == null || player.zone == null || player.zone.items == null) {
            return false;
        }
        for (ItemMap it : player.zone.items) {
            if (it != null && it.itemTemplate != null && it.playerId == player.id && it.itemTemplate.id == tempId) {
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
