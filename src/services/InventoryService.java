package services;

import item.Item;
import item.Item.ItemOption;
import npc.MabuEgg;
import player.Inventory;
import player.Pet;
import player.Player;
import network.Message;
import services.ItemService;
import services.Service;
import services_dungeon.NgocRongNamecService;
import map.service.ChangeMapService;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import consts.ConstTaskBadges;
import services_dungeon.BlackBallWarService;
import map.service.ItemMapService;
import task.BadgesTaskService;

/**
 *
 * @author By beardev
 *
 */
public class InventoryService {

    private static InventoryService I;

    public static InventoryService gI() {
        if (InventoryService.I == null) {
            InventoryService.I = new InventoryService();
        }
        return InventoryService.I;
    }

    private void __________________Tìm_kiếm_item_____________________________() {
        //**********************************************************************
    }

    public Item findItem(List<Item> list, int tempId) {
        if (list == null) {
            return null;
        }
        for (Item item : list) {
            if (item != null && item.isNotNullItem() && item.template != null && item.template.id == tempId) {
                return item;
            }
        }
        return null;
    }

    public Item findItemBody(Player player, int tempId) {
        if (player == null || player.inventory == null) {
            return null;
        }
        return this.findItem(player.inventory.itemsBody, tempId);
    }

    public Item findItemBag(Player player, int tempId) {
        if (player == null || player.inventory == null) {
            return null;
        }
        return this.findItem(player.inventory.itemsBag, tempId);
    }

    public Item findItemBox(Player player, int tempId) {
        if (player == null || player.inventory == null) {
            return null;
        }
        return this.findItem(player.inventory.itemsBox, tempId);
    }

    public boolean isExistItem(List<Item> list, int tempId) {
        return this.findItem(list, tempId) != null;
    }

    public boolean isExistItemBody(Player player, int tempId) {
        if (player == null || player.inventory == null) {
            return false;
        }
        return this.isExistItem(player.inventory.itemsBody, tempId);
    }

    public boolean isExistItemBag(Player player, int tempId) {
        if (player == null || player.inventory == null) {
            return false;
        }
        return this.isExistItem(player.inventory.itemsBag, tempId);
    }

    public boolean isExistItemBox(Player player, int tempId) {
        if (player == null || player.inventory == null) {
            return false;
        }
        return this.isExistItem(player.inventory.itemsBox, tempId);
    }

    private void __________________Sao_chép_danh_sách_item__________________() {
        //**********************************************************************
    }

    public List<Item> copyList(List<Item> items) {
        List<Item> list = new ArrayList<>();
        for (Item item : items) {
            list.add(ItemService.gI().copyItem(item));
        }
        return list;
    }

    public List<Item> copyItemsBody(Player player) {
        return copyList(player.inventory.itemsBody);
    }

    public List<Item> copyItemsBag(Player player) {
        return copyList(player.inventory.itemsBag);
    }

    public List<Item> copyItemsBox(Player player) {
        return copyList(player.inventory.itemsBox);
    }

    private void __________________Vứt_bỏ_item______________________________() {
        //**********************************************************************
    }

    public void throwItem(Player player, int where, int index) {
        if (player == null || player.inventory == null) {
            return;
        }
        boolean thrownBody = false;
        boolean thrownBag = false;
        synchronized (player.inventory) {
            if (where == 0) {
                if (index < 0 || index >= player.inventory.itemsBody.size()) {
                    return;
                }
                Item itemThrow = player.inventory.itemsBody.get(index);
                if (itemThrow == null || !itemThrow.isNotNullItem()) {
                    return;
                }
                removeItemBody(player, index);
                thrownBody = true;
            } else if (where == 1) {
                if (index < 0 || index >= player.inventory.itemsBag.size()) {
                    return;
                }
                Item itemThrow = player.inventory.itemsBag.get(index);
                if (itemThrow == null) {
                    return;
                }
                if (itemThrow.template != null && itemThrow.template.id == 570) {
                    Service.gI().sendThongBao(player, "Không thể bỏ vật phẩm này.");
                    return;
                }
                if (itemThrow.template != null && itemThrow.template.id != 457) {
                    removeItemBag(player, index);
                    sortItems(player.inventory.itemsBag);
                    thrownBag = true;
                } else {
                    Service.gI().sendThongBao(player, "Không thể vứt bỏ thỏi vàng này!");
                    return;
                }
            }
        }
        if (thrownBody) {
            sendItemBody(player);
            Service.gI().point(player);
            Service.gI().Send_Caitrang(player);
        } else if (thrownBag) {
            sendItemBags(player);
        }
    }

    private void __________________Xoá_bỏ_item______________________________() {
        //**********************************************************************
    }

    public void removeItem(List<Item> items, int index) {
        Item item = ItemService.gI().createItemNull();
        items.set(index, item);
    }

    public void removeItem(List<Item> items, Item item) {
        if (items == null || item == null) {
            return;
        }
        Item it = ItemService.gI().createItemNull();
        for (int i = 0; i < items.size(); i++) {
            Item cur = items.get(i);
            if (cur != null && cur.equals(item)) {
                items.set(i, it);
                item.dispose();
                break;
            }
        }
    }

    public void removeItemBag(Player player, int index) {
        this.removeItem(player.inventory.itemsBag, index);
    }

    public void removeItemBag(Player player, Item item) {
        this.removeItem(player.inventory.itemsBag, item);
    }

    public void removeItemBody(Player player, int index) {
        this.removeItem(player.inventory.itemsBody, index);
    }

    public void removeItemPetBody(Player player, int index) {
        this.removeItemBody(player.pet, index);
    }

    public void removeItemBox(Player player, int index) {
        this.removeItem(player.inventory.itemsBox, index);
    }

    private void __________________Giảm_số_lượng_item_______________________() {
        //**********************************************************************
    }

    public void subQuantityItemsBag(Player player, Item item, int quantity) {
        if (player == null || player.inventory == null) {
            return;
        }
        subQuantityItem(player.inventory.itemsBag, item, quantity);
    }

    public void subQuantityItemsBody(Player player, Item item, int quantity) {
        if (player == null || player.inventory == null) {
            return;
        }
        subQuantityItem(player.inventory.itemsBody, item, quantity);
    }

    public void subQuantityItemsBox(Player player, Item item, int quantity) {
        if (player == null || player.inventory == null) {
            return;
        }
        subQuantityItem(player.inventory.itemsBox, item, quantity);
    }

    public void subQuantityItem(List<Item> items, Item item, int quantity) {
        if (items != null && item != null && quantity > 0) {
            for (Item it : items) {
                if (it != null && item.equals(it)) {
                    it.quantity -= quantity;
                    if (it.quantity <= 0) {
                        this.removeItem(items, item);
                    }
                    break;
                }
            }
        }
    }

    private void __________________Sắp_xếp_danh_sách_item___________________() {
        //**********************************************************************
    }

    public void sortItems(List<Item> list) {
        for (int i = 0; i < list.size() - 1; i++) {
            Item current = list.get(i);
            if (current == null || !current.isNotNullItem()) {
                int indexSwap = -1;
                for (int j = i + 1; j < list.size(); j++) {
                    Item candidate = list.get(j);
                    if (candidate != null && candidate.isNotNullItem()) {
                        indexSwap = j;
                        break;
                    }
                }
                if (indexSwap != -1) {
                    list.set(i, list.get(indexSwap));
                    list.set(indexSwap, ItemService.gI().createItemNull());
                } else {
                    break;
                }
            }
        }
    }

    public Item finditemBongHoa(Player player, int soluong) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (item.template.id == 589) && item.quantity >= soluong) {
                return item;
            }
        }
        return null;
    }

    public void sortItemv2(List<Item> items) {
        int index = 0;
        for (Item item : items) {
            if (item != null && item.isNotNullItem() && item.quantity > 0) {
                items.set(index, item);
                index++;
            }
        }
        for (int i = index; i < items.size(); i++) {
            items.set(i, ItemService.gI().createItemNull());
        }
    }

    private void __________________Thao_tác_tháo_mặc_item___________________() {
        //**********************************************************************
    }

    private Item putItemBag(Player player, Item item) {
        if (player == null || player.inventory == null || player.inventory.itemsBag == null) {
            return item;
        }
        for (int i = 0; i < player.inventory.itemsBag.size(); i++) {
            Item slot = player.inventory.itemsBag.get(i);
            if (slot == null || !slot.isNotNullItem()) {
                player.inventory.itemsBag.set(i, item);
                Item sItem = ItemService.gI().createItemNull();
                return sItem;
            }
        }
        return item;
    }

    private Item putItemBox(Player player, Item item) {
        if (player == null || player.inventory == null || player.inventory.itemsBox == null) {
            return item;
        }
        for (int i = 0; i < player.inventory.itemsBox.size(); i++) {
            Item slot = player.inventory.itemsBox.get(i);
            if (slot == null || !slot.isNotNullItem()) {
                player.inventory.itemsBox.set(i, item);
                Item sItem = ItemService.gI().createItemNull();
                return sItem;
            }
        }
        return item;
    }

    public Item putItemBody(Player player, Item item) {
        if (player == null || player.inventory == null || player.inventory.itemsBody == null
                || player.nPoint == null || item == null || !item.isNotNullItem()) {
            return item;
        }
        Item sItem = item;

        // Kiểm tra các loại item hợp lệ
        switch (item.template.type) {
            case 0, 1, 2, 3, 4, 5, 32, 23, 24, 11, 27, 25 -> {
            }
            default -> {
                Service.gI().sendThongBaoOK(player.isPet ? ((Pet) player).master : player, "Trang bị không phù hợp!1");
                return sItem;
            }
        }

        // Kiểm tra giới tính của vật phẩm
        if (item.template.gender < 3 && item.template.gender != player.gender) {
            Service.gI().sendThongBaoOK(player.isPet ? ((Pet) player).master : player, "Trang bị không phù hợp!");
            return sItem;
        }

        if (item.isItemTemplateToPet() && !player.isPet) {
            Service.gI().sendThongBao(player, "Chỉ sử dụng được cho đệ tử");
            return sItem;
        }

        // Kiểm tra các vật phẩm có ID đặc biệt
        if (item.getId() == 691 || item.getId() == 692 || item.getId() == 693) {
            List<Item> itemsBody = player.inventory.itemsBody;
            if (itemsBody.size() > 5
                    && itemsBody.get(0) != null && itemsBody.get(0).isNotNullItem()
                    && itemsBody.get(5) != null && itemsBody.get(5).isNotNullItem()) {
                Service.gI().sendThongBaoOK(player.isPet ? ((Pet) player).master : player, "Vui lòng cởi áo để có thể sử dụng!");
                return sItem;
            }
        }

        // Kiểm tra yêu cầu sức mạnh
        long powerRequire = item.template.strRequire;
        if (item.itemOptions != null) {
            for (Item.ItemOption io : item.itemOptions) {
                if (io != null && io.optionTemplate != null && io.optionTemplate.id == 21) {
                    powerRequire = io.param * 1000000000L;
                    break;
                }
            }
        }
        if (player.nPoint.power < powerRequire) {
            Service.gI().sendThongBaoOK(player.isPet ? ((Pet) player).master : player, "Sức mạnh không đủ yêu cầu!");
            return sItem;
        }
        handleOption210(item);
        checkOption231(item);
        int index = -1;
        switch (item.template.type) {
            case 0:
            case 1:
            case 2:
            case 3:
            case 4:
            case 5:
                index = item.template.type;
                break;
            case 32:
                index = 6;
                break;
            case 23:
            case 24:
                index = 9;
                break;
            case 11:
                index = player.isPet ? 7 : 8;
                break;
            case 27:
                index = 7;
                break;
            case 25:
                index = player.isPet ? 8 : 10;
                break;
        }
        if (player.isPet && (item.template.type == 11 || item.template.type == 25)) {
            Pet pet = (Pet) player;
            if (pet.typePet != 2 && pet.typePet != 3 && pet.typePet != 4 && pet.typePet != 5) {
                Player recipient = pet.master != null ? pet.master : player;
                Service.gI().sendThongBaoOK(recipient, "Chỉ đệ tử vip mới sử dụng được vật phẩm này!");
                return sItem;
            }
        }

        if (player.isPet && (item.template.type == 23 || item.template.type == 24)) {
            Pet pet = (Pet) player;
            if (pet.typePet != 2 && pet.typePet != 3 && pet.typePet != 4) {
                Player recipient = pet.master != null ? pet.master : player;
                Service.gI().sendThongBaoOK(recipient, "Chỉ 3 đệ tử cao cấp (Uub / Kid Beer / Kid Jiren) mới mặc được ô 10 (Thú cưỡi / Cánh bay)!");
                return sItem;
            }
        }
        if (player.isPet && item.template.type == 27) {
            Player recipient = ((Pet) player).master;
            if (recipient == null) {
                recipient = player;
            }
            Service.gI().sendThongBaoOK(recipient, "Đệ tử không thể sử dụng vật phẩm này!");
            return sItem;
        }

        if (player.isPet) {
            Pet pet = (Pet) player;
            while (pet.inventory.itemsBody.size() <= index) {
                pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
            }
        } else {
            while (player.inventory.itemsBody.size() <= index) {
                player.inventory.itemsBody.add(ItemService.gI().createItemNull());
            }
        }

        sItem = player.inventory.itemsBody.get(index);
        player.inventory.itemsBody.set(index, item);
        return sItem;

    }

    public void itemBagToBody(Player player, int index) {
        if (player == null || player.inventory == null) {
            return;
        }
        boolean moved = false;
        synchronized (player.inventory) {
            if (index < 0 || index >= player.inventory.itemsBag.size()) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            Item item = player.inventory.itemsBag.get(index);
            if (item != null && item.isNotNullItem()) {
                player.inventory.itemsBag.set(index, putItemBody(player, item));
                moved = true;
            }
        }
        if (moved) {
            sendItemBags(player);
            sendItemBody(player);
            Service.gI().point(player);
            Service.gI().Send_Caitrang(player);
            Service.gI().refreshEquipmentAura(player, false);
        }
    }

    public void itemBodyToBag(Player player, int index) {
        if (player == null || player.inventory == null) {
            return;
        }
        boolean moved = false;
        boolean clearPetFollow = false;
        boolean clearNewPet = false;
        synchronized (player.inventory) {
            if (index < 0 || index >= player.inventory.itemsBody.size()) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            Item item = player.inventory.itemsBody.get(index);
            if (item != null && item.isNotNullItem()) {
                if (index == 12) {
                    clearPetFollow = true;
                }
                if (index == 7 && !player.isPet && item.template != null && item.template.type != 25) {
                    clearNewPet = true;
                }
                player.inventory.itemsBody.set(index, putItemBag(player, item));
                moved = true;
            }
        }
        if (moved) {
            if (clearPetFollow) {
                Service.gI().sendPetFollow(player, (short) 0);
            }
            if (clearNewPet && player.newPet != null) {
                ChangeMapService.gI().exitMap(player.newPet);
                player.newPet.dispose();
                player.newPet = null;
            }
            sendItemBags(player);
            sendItemBody(player);
            Service.gI().player(player);
            if (player.zone != null) {
                player.zone.load_Me_To_Another(player);
                player.zone.load_Another_To_Me(player);
            }
            Service.gI().Send_Caitrang(player);
            Service.gI().sendFlagBag(player);
            Service.gI().point(player);
            Service.gI().refreshEquipmentAura(player, false);
        }
    }

    public void itemBagToPetBody(Player player, int index) {
        if (player == null || player.inventory == null) {
            return;
        }
        try {
            boolean moved = false;
            boolean swapped = false;
            synchronized (player.inventory) {
                if (player.pet != null && player.pet.inventory != null && player.pet.nPoint != null && player.pet.nPoint.power >= 1500000) {
                    if (index < 0 || index >= player.inventory.itemsBag.size()) {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                        return;
                    }
                    Item item = player.inventory.itemsBag.get(index);
                    if (item != null && item.isNotNullItem()) {
                        Item itemSwap = putItemBody(player.pet, item);
                        player.inventory.itemsBag.set(index, itemSwap);
                        moved = true;
                        swapped = !itemSwap.equals(item);
                    }
                } else {
                    Service.gI().sendThongBao(player, "Đệ tử phải đạt 1tr5 sức mạnh mới có thể mặc");
                    return;
                }
            }
            if (moved) {
                sendItemBags(player);
                sendItemBody(player);
                if (swapped) {
                    Service.gI().point(player);
                    Service.gI().showInfoPet(player);
                }
                if (player.pet != null) {
                    Service.gI().Send_Caitrang(player.pet);
                }
                Service.gI().Send_Caitrang(player);
            }
        } catch (Exception E) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
        }
    }

    public void itemPetBodyToBag(Player player, int index) {
        if (player == null || player.inventory == null) {
            return;
        }
        boolean moved = false;
        synchronized (player.inventory) {
            if (player.pet == null || player.pet.inventory == null
                    || index < 0 || index >= player.pet.inventory.itemsBody.size()) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            Item item = player.pet.inventory.itemsBody.get(index);
            if (item != null && item.isNotNullItem()) {
                player.pet.inventory.itemsBody.set(index, putItemBag(player, item));
                moved = true;
            }
        }
        if (moved) {
            sendItemBags(player);
            sendItemBody(player);
            Service.gI().point(player);
            if (player.pet != null) {
                Service.gI().Send_Caitrang(player.pet);
            }
            Service.gI().Send_Caitrang(player);
            Service.gI().showInfoPet(player);
        }
    }

    public void itemBoxToBodyOrBag(Player player, int index) {
        if (player == null || player.inventory == null) {
            return;
        }
        boolean equipped = false;
        boolean movedToBag = false;
        synchronized (player.inventory) {
            if (index < 0 || index >= player.inventory.itemsBox.size()) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            Item item = player.inventory.itemsBox.get(index);
            if (item != null && item.isNotNullItem()) {
                boolean done = false;
                if (item.template != null && ((item.template.type >= 0 && item.template.type <= 5) || item.template.type == 32)) {
                    int bodyIndex = item.template.type == 32 ? 6 : item.template.type;
                    if (bodyIndex >= 0 && bodyIndex < player.inventory.itemsBody.size()) {
                        Item itemBody = player.inventory.itemsBody.get(bodyIndex);
                        if (!itemBody.isNotNullItem()) {
                            if (item.template.gender == player.gender || item.template.gender == 3) {
                                long powerRequire = item.template.strRequire;
                                for (Item.ItemOption io : item.itemOptions) {
                                    if (io.optionTemplate != null && io.optionTemplate.id == 21) {
                                        powerRequire = io.param * 1000000000L;
                                        break;
                                    }
                                }
                                if (powerRequire <= player.nPoint.power) {
                                    player.inventory.itemsBody.set(bodyIndex, item);
                                    player.inventory.itemsBox.set(index, itemBody);
                                    done = true;
                                    equipped = true;
                                }
                            }
                        }
                    }
                }
                if (!done) {
                    if (addItemBag(player, item)) {
                        if (item.quantity == 0) {
                            Item sItem = ItemService.gI().createItemNull();
                            player.inventory.itemsBox.set(index, sItem);
                        }
                        movedToBag = true;
                    }
                }
            }
        }
        if (equipped) {
            sendItemBody(player);
            sendItemBox(player);
            Service.gI().point(player);
            Service.gI().Send_Caitrang(player);
        } else if (movedToBag) {
            sendItemBags(player);
            sendItemBox(player);
        }
    }

    public void itemBagToBox(Player player, int index) {
        if (player == null || player.inventory == null) {
            return;
        }
        boolean added = false;
        synchronized (player.inventory) {
            if (index < 0 || index >= player.inventory.itemsBag.size()) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            Item item = player.inventory.itemsBag.get(index);
            if (item != null && item.isNotNullItem()) {
                if (item.template.id == 457) {
                    Service.gI().sendThongBao(player, "Không thể cất vàng vào rương");
                    return;
                }
                if (item.template.type == 13
                        || item.template.type == 9
                        || item.template.type == 10
                        || item.template.type == 34
                        || item.template.id == 453
                        || item.template.id == 74
                        || item.template.id == 517
                        || item.template.id == 518) {
                    Service.gI().sendThongBao(player, "Không thể cất vật phẩm này vào rương");
                    return;
                }

                added = addItemBox(player, item);

                if (added) {
                    if (item.quantity == 0) {
                        Item sItem = ItemService.gI().createItemNull();
                        player.inventory.itemsBag.set(index, sItem);
                    }
                    sortItems(player.inventory.itemsBag);
                }
            }
        }
        if (added) {
            sendItemBags(player);
            sendItemBox(player);
        }
    }

    public void itemBodyToBox(Player player, int index) {
        if (player == null || player.inventory == null) {
            return;
        }
        boolean moved = false;
        boolean clearPetFollow = false;
        boolean clearNewPet = false;
        synchronized (player.inventory) {
            if (index < 0 || index >= player.inventory.itemsBody.size()) {
                return;
            }
            Item item = player.inventory.itemsBody.get(index);
            if (item != null && item.isNotNullItem()) {
                Item remaining = putItemBox(player, item);
                if (remaining != item) {
                    if (index == 12) {
                        clearPetFollow = true;
                    }
                    if (index == 7 && !player.isPet && item.template != null && item.template.type != 25) {
                        clearNewPet = true;
                    }
                    player.inventory.itemsBody.set(index, remaining);
                    sortItems(player.inventory.itemsBox);
                    moved = true;
                }
            }
        }
        if (moved) {
            if (clearPetFollow) {
                Service.gI().sendPetFollow(player, (short) 0);
            }
            if (clearNewPet && player.newPet != null) {
                ChangeMapService.gI().exitMap(player.newPet);
                player.newPet.dispose();
                player.newPet = null;
            }
            sendItemBody(player);
            sendItemBox(player);
            Service.gI().player(player);
            if (player.zone != null) {
                player.zone.load_Me_To_Another(player);
                player.zone.load_Another_To_Me(player);
            }
            Service.gI().Send_Caitrang(player);
            Service.gI().sendFlagBag(player);
            Service.gI().point(player);
            Service.gI().refreshEquipmentAura(player, false);
        }
    }

    private void __________________Gửi_danh_sách_item_cho_người_chơi________() {
        //**********************************************************************
    }

    private void writeItemOptions(Message msg, List<Item.ItemOption> itemOptions) throws Exception {
        if (itemOptions == null || itemOptions.isEmpty()) {
            msg.writer().writeByte(1);
            msg.writer().writeByte(73);
            msg.writer().writeShort(0);
            return;
        }
        int validCount = 0;
        for (int j = 0; j < itemOptions.size(); j++) {
            Item.ItemOption io = itemOptions.get(j);
            if (io != null && io.optionTemplate != null) {
                validCount++;
            }
        }
        if (validCount == 0) {
            msg.writer().writeByte(1);
            msg.writer().writeByte(73);
            msg.writer().writeShort(0);
            return;
        }
        msg.writer().writeByte(validCount);
        for (int j = 0; j < itemOptions.size(); j++) {
            Item.ItemOption io = itemOptions.get(j);
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            if (io.optionTemplate.id == 213) {
                int opId = 213;
                int param = io.param;
                if (param > 1_000_000) {
                    opId = 223;
                    param /= 1_000_000;
                } else if (param > 1000) {
                    opId = 222;
                    param /= 1000;
                }
                msg.writer().writeByte(opId);
                msg.writer().writeShort(param);
            } else {
                msg.writer().writeByte(io.optionTemplate.id);
                msg.writer().writeShort(io.param);
            }
        }
    }

    public void sendItemBags(Player player) {
        if (player == null || player.inventory == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-36);
            synchronized (player.inventory) {
                sortItems(player.inventory.itemsBag);
                msg.writer().writeByte(0);
                msg.writer().writeByte(player.inventory.itemsBag.size());
                for (int i = 0; i < player.inventory.itemsBag.size(); i++) {
                    Item item = player.inventory.itemsBag.get(i);
                    if (item == null || !item.isNotNullItem()) {
                        msg.writer().writeShort(-1);
                        continue;
                    }
                    msg.writer().writeShort(item.template.id);
                    msg.writer().writeInt(item.quantity);
                    msg.writer().writeUTF(item.getInfo());
                    msg.writer().writeUTF(item.getContent());
                    writeItemOptions(msg, item.itemOptions);
                }
            }
            player.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendItemBody(Player player) {
        if (player == null || player.inventory == null) {
            return;
        }
        short head = player.getHead();
        Message msg = null;
        try {
            msg = new Message(-37);
            synchronized (player.inventory) {
                msg.writer().writeByte(0);
                msg.writer().writeShort(head);
                msg.writer().writeByte(player.inventory.itemsBody.size());
                for (Item item : player.inventory.itemsBody) {
                    if (item == null || !item.isNotNullItem()) {
                        msg.writer().writeShort(-1);
                    } else {
                        msg.writer().writeShort(item.template.id);
                        msg.writer().writeInt(item.quantity);
                        msg.writer().writeUTF(item.getInfo());
                        msg.writer().writeUTF(item.getContent());
                        writeItemOptions(msg, item.itemOptions);
                    }
                }
            }
            player.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
        Service.gI().Send_Caitrang(player);
    }

    public void sendItemBox(Player player) {
        if (player == null || player.inventory == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-35);
            synchronized (player.inventory) {
                msg.writer().writeByte(0);
                msg.writer().writeByte(player.inventory.itemsBox.size());
                for (Item it : player.inventory.itemsBox) {
                    boolean valid = it != null && it.isNotNullItem();
                    msg.writer().writeShort(valid ? it.template.id : -1);
                    if (valid) {
                        msg.writer().writeInt(it.quantity);
                        msg.writer().writeUTF(it.getInfo());
                        msg.writer().writeUTF(it.getContent());
                        writeItemOptions(msg, it.itemOptions);
                    }
                }
            }
            player.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
        this.openBox(player);
    }

    public void openBox(Player player) {
        Message msg;
        try {
            msg = new Message(-35);
            msg.writer().writeByte(1);
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    private void __________________Thêm_vật_phẩm_vào_danh_sách______________() {
        //**********************************************************************
    }

    private boolean addItemSpecial(Player player, Item item) {
        //bùa
        if (item.template.type == 13) {
            int min = 0;
            try {
                String tagShopBua = player.idMark.getShopOpen().tagName;
                if (tagShopBua.equals("BUA_1H")) {
                    min = 60;
                } else if (tagShopBua.equals("BUA_8H")) {
                    min = 60 * 8;
                } else if (tagShopBua.equals("BUA_1M")) {
                    min = 60 * 24 * 30;
                }
            } catch (Exception e) {
            }
            player.charms.addTimeCharms(item.template.id, min);
            item.quantity = 0;
            return true;
        }

        switch (item.template.id) {
            case 453: //tàu tennis
                player.haveTennisSpaceShip = true;
                item.quantity = 0;
                return true;
            case 74: //đùi gà nướng
                player.nPoint.setFullHpMp();
                PlayerService.gI().sendInfoHpMp(player);
                item.quantity = 0;
                return true;
        }
        return false;
    }

    public boolean addItemBag(Player player, Item item) {
        if (player == null || player.inventory == null || item == null || item.template == null || item.quantity <= 0) {
            return false;
        }
        //ngọc rồng đen
        if (ItemMapService.gI().isBlackBall(item.template.id)) {
            return BlackBallWarService.gI().pickBlackBall(player, item);
        }

        //ngọc rồng namek
        if (ItemMapService.gI().isNamecBall(item.template.id) || ItemMapService.gI().isNamecBallStone(item.template.id)) {
            return NgocRongNamecService.gI().pickNamekBall(player, item);
        }
        if (addItemSpecial(player, item)) {
            return true;
        }

        //gold, gem, ruby
        switch (item.template.type) {
            case 9:
                long gain = item.quantity;
                if (player.effectSkill != null && player.effectSkill.isChibi && player.typeChibi == 0) {
                    gain *= 2L;
                }
                try {
                    if (services.ComebackBoostService.gI().isEnabled()) {
                        gain += services.ComebackBoostService.gI().applyComebackGoldBonus(player, gain);
                    }
                    int cwGoldPct = services_dungeon.ClanWarService.gI().getTerritoryGoldBonusPct(player);
                    if (cwGoldPct > 0) {
                        gain += (gain * cwGoldPct / 100L);
                    }
                } catch (Exception ignored) {
                }
                if (gain >= 0 && gain <= Inventory.LIMIT_GOLD - player.inventory.gold) {
                    player.inventory.gold += gain;
                    item.quantity = 0;
                    Service.gI().sendMoney(player);
                    return true;
                } else {
                    Service.gI().sendThongBao(player, "Vàng sau khi nhặt quá giới hạn cho phép");
                    return false;
                }
            case 10:
                long gem = (long) player.inventory.gem + (long) item.quantity;
                if (gem > Integer.MAX_VALUE) {
                    gem = Integer.MAX_VALUE;
                }
                player.inventory.gem = (int) gem;
                item.quantity = 0;
                Service.gI().sendMoney(player);
                return true;
            case 34:
                long ruby = (long) player.inventory.ruby + (long) item.quantity;
                if (ruby > Integer.MAX_VALUE) {
                    ruby = Integer.MAX_VALUE;
                }
                player.inventory.ruby = (int) ruby;
                item.quantity = 0;
                Service.gI().sendMoney(player);
                return true;
        }

        //mở rộng hành trang - rương đồ
        if (item.template.id == 517) {
            if (player.inventory.itemsBag.size() < Inventory.MAX_ITEMS_BAG) {
                player.inventory.itemsBag.add(ItemService.gI().createItemNull());
                item.quantity = 0;
                Service.gI().sendThongBaoOK(player, "Hành trang của bạn đã được mở rộng thêm 1 ô");
                return true;
            } else {
                Service.gI().sendThongBaoOK(player, "Hành trang của bạn đã đạt tối đa");
                return false;
            }
        } else if (item.template.id == 518) {
            if (player.inventory.itemsBox.size() < Inventory.MAX_ITEMS_BOX) {
                player.inventory.itemsBox.add(ItemService.gI().createItemNull());
                item.quantity = 0;
                Service.gI().sendThongBaoOK(player, "Rương đồ của bạn đã được mở rộng thêm 1 ô");
                return true;
            } else {
                Service.gI().sendThongBaoOK(player, "Rương đồ của bạn đã đạt tối đa");
                return false;
            }
        }
        boolean added = addItemList(player.inventory.itemsBag, item);
        if (added && item.template != null) {
            // Check item rồng nhí vĩnh viễn
            if (item.template.id >= 1765 && item.template.id <= 1771) {
                boolean check_options = false;
                if (item.itemOptions != null) {
                    for (Item.ItemOption op : item.itemOptions) {
                        if (op != null && op.optionTemplate != null && op.optionTemplate.id == 93) {
                            check_options = true;
                            break;
                        }
                    }
                }
                if (!check_options) {
                    BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.ME_RONG, 1);
                }
            }
            if (item.template.type == 5
                    && !player.isBot && !player.isPet && !player.isBoss) {
                try {
                    if (services.CodexService.gI().isEnabled()) {
                        services.CodexService.gI().onCostumeAcquired(player, item.template.id);
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return added;
    }

    public boolean addItemBox(Player player, Item item) {
        return addItemList(player.inventory.itemsBox, item);
    }

    public boolean addItemList(List<Item> items, Item itemAdd) {
        if (items == null || itemAdd == null || itemAdd.template == null || itemAdd.quantity <= 0) {
            return false;
        }
        if (itemAdd.itemOptions == null) {
            itemAdd.itemOptions = new ArrayList<>();
        }
        if (itemAdd.itemOptions.isEmpty()) {
            itemAdd.itemOptions.add(new Item.ItemOption(73, 0));
        }

        int[] idParam = isItemIncrementalOption(itemAdd);
        if (idParam[0] != -1) {
            for (Item it : items) {
                if (it != null && it.isNotNullItem() && it.template != null && it.template.id == itemAdd.template.id && it.itemOptions != null) {
                    boolean updated = false;
                    for (Item.ItemOption io : it.itemOptions) {
                        if (io != null && io.optionTemplate != null && io.optionTemplate.id == idParam[0]) {
                            long newParam = (long) io.param + ((long) idParam[1] * Math.max(1, itemAdd.quantity));
                            if (newParam > Integer.MAX_VALUE) {
                                newParam = Integer.MAX_VALUE;
                            } else if (newParam < Integer.MIN_VALUE) {
                                newParam = Integer.MIN_VALUE;
                            }
                            io.param = (int) newParam;
                            updated = true;
                            break;
                        }
                    }
                    if (updated) {
                        itemAdd.quantity = 0;
                        return true;
                    }
                }
            }
        }
        if (itemAdd.template.isUpToUp) {
            boolean isHighStack = (itemAdd.template.id >= 1066 && itemAdd.template.id <= 1070)
                    || itemAdd.template.id == 457
                    || itemAdd.template.id == 610
                    || itemAdd.template.type == 14
                    || itemAdd.template.id == 2048
                    || (itemAdd.template.id > 2049 && itemAdd.template.id < 2056)
                    || itemAdd.template.id == 821
                    || itemAdd.template.id == 2075;
            int maxStack = isHighStack ? 100_000_000 : 99999;

            // Dry-run total remaining capacity before mutating any stack
            long remainingCapacity = 0L;
            boolean hasEmptySlot = false;
            for (Item it : items) {
                if (it == null || !it.isNotNullItem()) {
                    hasEmptySlot = true;
                    continue;
                }
                if (it.template == null || it.template.id != itemAdd.template.id
                        || (!checkListsEqual(it.itemOptions, itemAdd.itemOptions) && itemAdd.template.id != 2074 && !itemAdd.isDaNangCap() && !itemAdd.isManhTS())
                        || it.quantity < 0 || it.quantity >= maxStack) {
                    continue;
                }
                remainingCapacity += (long) (maxStack - it.quantity);
            }
            if (!hasEmptySlot && remainingCapacity < (long) itemAdd.quantity) {
                return false;
            }

            for (Item it : items) {
                if (it == null || !it.isNotNullItem() || it.template == null || it.template.id != itemAdd.template.id
                        || (!checkListsEqual(it.itemOptions, itemAdd.itemOptions) && itemAdd.template.id != 2074 && !itemAdd.isDaNangCap() && !itemAdd.isManhTS())
                        || it.quantity < 0 || it.quantity >= maxStack) {
                    continue;
                }

                long total = (long) it.quantity + (long) itemAdd.quantity;
                if (total <= maxStack) {
                    it.quantity = (int) total;
                    itemAdd.quantity = 0;
                    return true;
                } else {
                    int add = maxStack - it.quantity;
                    it.quantity = maxStack;
                    itemAdd.quantity -= add;
                }
            }
        }

        //add item vào ô mới
        if (itemAdd.quantity > 0) {
            for (int i = 0; i < items.size(); i++) {
                Item slot = items.get(i);
                if (slot == null || !slot.isNotNullItem()) {
                    items.set(i, ItemService.gI().copyItem(itemAdd));
                    itemAdd.quantity = 0;
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean checkListsEqual(List<ItemOption> list1, List<ItemOption> list2) {
        if (list1 == null || list2 == null) {
            return list1 == list2;
        }
        if (list1.size() != list2.size()) {
            return false;
        }

        for (int i = 0; i < list1.size(); i++) {
            ItemOption o1 = list1.get(i);
            ItemOption o2 = list2.get(i);
            if (o1 == null || o2 == null || o1.optionTemplate == null || o2.optionTemplate == null) {
                return false;
            }
            if (o1.optionTemplate.id != o2.optionTemplate.id || o1.param != o2.param) {
                return false;
            }
        }

        return true;
    }

    private void __________________Kiểm_tra_điều_kiện_vật_phẩm______________() {
        //**********************************************************************
    }

    /**
     * Kiểm tra vật phẩm có phải là vật phẩm tăng chỉ số option hay không
     *
     * @param item
     * @return id option tăng chỉ số - param
     */
    private int[] isItemIncrementalOption(Item item) {
        if (item == null || item.itemOptions == null) {
            return new int[]{-1, -1};
        }
        for (Item.ItemOption io : item.itemOptions) {
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            switch (io.optionTemplate.id) {
                case 1:
                    return new int[]{io.optionTemplate.id, io.param};
                case 31:
                    return new int[]{io.optionTemplate.id, io.param};
            }
        }
        return new int[]{-1, -1};
    }

    private void __________________Kiểm_tra_danh_sách_còn_chỗ_trống_________() {
        //**********************************************************************
    }

    public byte getCountEmptyBag(Player player) {
        return getCountEmptyListItem(player.inventory.itemsBag);
    }

    public byte getCountEmptyListItem(List<Item> list) {
        if (list == null) {
            return 0;
        }
        byte count = 0;
        for (Item item : list) {
            if (item == null || !item.isNotNullItem()) {
                count++;
            }
        }
        return count;
    }

    public byte getIndexBag(Player pl, Item it) {
        for (byte i = 0; i < pl.inventory.itemsBag.size(); ++i) {
            Item item = pl.inventory.itemsBag.get(i);
            if (item != null && it.equals(item)) {
                return i;
            }
        }
        return -1;
    }

    public boolean finditemWoodChest(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.id == 570) {
                return false;
            }
        }
        for (Item item : player.inventory.itemsBox) {
            if (item.isNotNullItem() && item.template.id == 570) {
                return false;
            }
        }
        return true;
    }

    public int getParam(Player player, int idoption, int itemID) {
        if (player == null || player.inventory == null || player.inventory.itemsBag == null) {
            return 0;
        }
        long fallbackQty = 0L;
        for (Item it : player.inventory.itemsBag) {
            if (it != null && it.isNotNullItem() && it.template != null && it.template.id == itemID) {
                if (it.itemOptions != null) {
                    for (ItemOption iop : it.itemOptions) {
                        if (iop != null && iop.optionTemplate != null && iop.optionTemplate.id == idoption) {
                            return iop.param;
                        }
                    }
                }
                if (idoption == 31 && it.quantity > 0) {
                    fallbackQty += it.quantity;
                }
            }
        }
        if (idoption == 31 && fallbackQty > 0L) {
            return (int) Math.min(Integer.MAX_VALUE, fallbackQty);
        }
        return 0;
    }

    public void subParamItemsBag(Player player, int itemID, int idoption, int param) {
        if (player == null || player.inventory == null || param <= 0) {
            return;
        }
        Item itemRemove = null;
        boolean found = false;
        for (Item it : player.inventory.itemsBag) {
            if (it != null && it.isNotNullItem() && it.template.id == itemID && it.itemOptions != null) {
                for (ItemOption op : it.itemOptions) {
                    if (op != null && op.optionTemplate != null && op.optionTemplate.id == idoption) {
                        op.param -= param;
                        if (op.param <= 0) {
                            itemRemove = it;
                        }
                        found = true;
                        break;
                    }
                }
                if (found) {
                    break;
                }
            }
        }
        if (itemRemove != null) {
            removeItem(player.inventory.itemsBag, itemRemove);
        } else if (!found && idoption == 31) {
            int remaining = param;
            for (int i = 0; i < player.inventory.itemsBag.size() && remaining > 0; i++) {
                Item it = player.inventory.itemsBag.get(i);
                if (it != null && it.isNotNullItem() && it.template != null && it.template.id == itemID && it.quantity > 0) {
                    int take = Math.min(remaining, it.quantity);
                    subQuantityItemsBag(player, it, take);
                    remaining -= take;
                }
            }
        }
    }

    public boolean findItemBongTaiCap2(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.id == 921) {
                return true;
            }
        }
        for (Item item : player.inventory.itemsBox) {
            if (item.isNotNullItem() && item.template.id == 921) {
                return true;
            }
        }
        return false;
    }
    public boolean findItemBongTaiCap3(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.id == 1819) {
                return true;
            }
        }
        for (Item item : player.inventory.itemsBox) {
            if (item.isNotNullItem() && item.template.id == 1819) {
                return true;
            }
        }
        return false;
    }

    public boolean findItemBongTai(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && (item.template.id == 921 || item.template.id == 454)) {
                return true;
            }
        }
        for (Item item : player.inventory.itemsBox) {
            if (item.isNotNullItem() && (item.template.id == 921 || item.template.id == 454)) {
                return true;
            }
        }
        return false;
    }

    public boolean findItemSkinQuyLaoKame(Player player) {
        for (Item item : player.inventory.itemsBody) {
            if (item.isNotNullItem() && item.template.id == 710) {
                return true;
            }
        }
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.id == 710) {
                return true;
            }
        }
        for (Item item : player.inventory.itemsBox) {
            if (item.isNotNullItem() && item.template.id == 710) {
                return true;
            }
        }
        return false;
    }

    public boolean findItemNTK(Player player) {
        if (player.isPl()) {
            for (Item item : player.inventory.itemsBag) {
                if (item.isNotNullItem() && item.template.id == 992) {
                    return true;
                }
            }
            for (Item item : player.inventory.itemsBox) {
                if (item.isNotNullItem() && item.template.id == 992) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean findItemTVC(Player player) {
        if (player.isPl()) {
            for (Item item : player.inventory.itemsBag) {
                if (item.isNotNullItem() && item.template.id == 2077) {
                    return true;
                }
            }
            for (Item item : player.inventory.itemsBox) {
                if (item.isNotNullItem() && item.template.id == 2077) {
                    return true;
                }
            }
        }
        return false;
    }

    public boolean findItemTatVoGiangSinh(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.id == 649) {
                return true;
            }
        }
        return false;
    }

    public boolean findSenzu(Player player) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.type == 6) {
                return true;
            }
        }
        return false;
    }

    public boolean fullSetThan(Player player) {
        if (player == null || player.inventory == null || player.inventory.itemsBody == null
                || player.inventory.itemsBody.size() < 5) {
            return false;
        }
        for (int i = 0; i < 5; i++) {
            Item item = player.inventory.itemsBody.get(i);
            if (item == null || item.template == null || item.template.level != 13) {
                return false;
            }
        }
        return true;
    }

    public boolean x99ThucAn(Player player) {
        Item doAn = player.inventory.itemsBag.stream().filter(it -> it != null && it.template != null && (it.template.id == 663 || it.template.id == 664 || it.template.id == 665 || it.template.id == 666 || it.template.id == 667) && it.quantity >= 99).findFirst().orElse(null);
        return doAn != null;
    }

    public boolean canOpenBillShop(Player player) {
        return fullSetThan(player) && x99ThucAn(player);
    }

    public boolean optionCanUpgrade(int id) {
        return id == 0 || id == 22 || id == 23 || id == 14 || id == 27 || id == 28 || id == 47;
    }

    public int getIndexItem(Player player, List<Item> items, Item item) {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i) == item) {
                return i;
            }
        }
        return -1;
    }

    public int getIndexItemBag(Player player, Item item) {
        return getIndexItem(player, player.inventory.itemsBag, item);
    }

    public int getIndexItemBody(Player player, Item item) {
        return getIndexItem(player, player.inventory.itemsBody, item);
    }

    public int getIndexItemBox(Player player, Item item) {
        return getIndexItem(player, player.inventory.itemsBox, item);
    }

    private void handleOption210(Item item) {
        if (item == null || item.itemOptions == null) {
            return;
        }
        for (int i = 0; i < item.itemOptions.size(); i++) {
            Item.ItemOption io = item.itemOptions.get(i);
            if (io == null || io.optionTemplate == null) {
                continue;
            }
            if (io.optionTemplate.id == 210) {
                int option210Index = i;
                item.itemOptions.remove(i);
                int[] allOptions = {8, 14, 108, 94, 16, 80, 81, 97, 100, 101, 104, 106};
                int numberOfOptionsToAdd = Math.min(Math.max(0, io.param), allOptions.length);
                List<Integer> selectedOptions = new ArrayList<>();
                while (selectedOptions.size() < numberOfOptionsToAdd && selectedOptions.size() < allOptions.length) {
                    int randomIndex = (int) (Math.random() * allOptions.length);
                    int selectedOption = allOptions[randomIndex];
                    if (!selectedOptions.contains(selectedOption)) {
                        selectedOptions.add(selectedOption);
                    }
                }
                List<Item.ItemOption> newOptions = new ArrayList<>();
                for (int option : selectedOptions) {
                    int newParam = 0;
                    if (option == 8 || option == 14 || option == 108 || option == 94) {
                        newParam = 3 + (int) (Math.random() * 3);
                    } else if (option == 16 || option == 80 || option == 81 || option == 97 || option == 100 || option == 101 || option == 104) {
                        newParam = 10 + (int) (Math.random() * 16);
                    } else if (option == 106) {
                        newParam = 0;
                    }
                    newOptions.add(new Item.ItemOption(option, newParam));
                }
                item.itemOptions.addAll(option210Index, newOptions);
                break;
            }
        }
    }

    public boolean findItem(Player player, int id) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.id == id) {
                return true;
            }
        }
        for (Item item : player.inventory.itemsBox) {
            if (item.isNotNullItem() && item.template.id == id) {
                return true;
            }
        }
        return false;
    }

    private void checkOption231(Item item) {
        for (int i = 0; i < item.itemOptions.size(); i++) {
            Item.ItemOption io = item.itemOptions.get(i);
            if (io.optionTemplate.id == 231) {
                item.itemOptions.remove(i);
                double randomValue = Math.random();
                if (randomValue <= 0.99) {
                    int[] validParams = {3, 7, 15, 21};
                    int selectedParam = validParams[(int) (Math.random() * validParams.length)];
                    item.itemOptions.add(new Item.ItemOption(93, selectedParam));
                }
                break;
            }
        }
    }
}
