package npc_list;

import consts.ConstNpc;
import item.Item;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Util;

public class CayThongNoelNpc extends Npc {

    public CayThongNoelNpc(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (!event.EventManager.CHRISTMAS) {
                Service.gI().sendThongBao(player, "Sự kiện Giáng Sinh hiện đang tạm đóng!");
                return;
            }
            createOtherMenu(player, ConstNpc.BASE_MENU,
                    "Cây thông Noel lung linh sắc màu!\nĐiểm Đua Top hiện tại: " + player.point_sukien + " điểm\nNgươi muốn góp phụ kiện trang trí không?",
                    "Trang trí\n(x1 mỗi loại)",
                    "Trang trí\nSiêu đẹp\n(x10 mỗi loại)",
                    "Đóng");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player) || !player.idMark.isBaseMenu()) {
            return;
        }
        if (!event.EventManager.CHRISTMAS) {
            Service.gI().sendThongBao(player, "Sự kiện Giáng Sinh hiện đang tạm đóng!");
            return;
        }
        switch (select) {
            case 0:
                decorate(player, 1);
                break;
            case 1:
                decorate(player, 10);
                break;
            default:
                break;
        }
    }

    private void decorate(Player player, int amount) {
        int requiredSlots = amount >= 10 ? 3 : 1;
        String notifyMsg;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < requiredSlots) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất " + requiredSlots + " ô trống!");
                return;
            }
            Item chuong = InventoryService.gI().findItemBag(player, 1459);
            Item quaChau = InventoryService.gI().findItemBag(player, 1460);
            Item ngoiSao = InventoryService.gI().findItemBag(player, 1461);
            Item dayKimTuyen = InventoryService.gI().findItemBag(player, 1462);
            Item mocTreo = InventoryService.gI().findItemBag(player, 1463);
            if (chuong == null || chuong.quantity < amount
                    || quaChau == null || quaChau.quantity < amount
                    || ngoiSao == null || ngoiSao.quantity < amount
                    || dayKimTuyen == null || dayKimTuyen.quantity < amount
                    || mocTreo == null || mocTreo.quantity < amount) {
                Service.gI().sendThongBao(player,
                        "Cần " + amount + " mỗi loại: Chuông, Quả châu, Ngôi sao, Dây kim tuyến, Móc treo Noel!");
                return;
            }

            if (amount == 1) {
                int[] pool = {648, 649, 1448, 457};
                int rewardId = pool[Util.nextInt(0, pool.length - 1)];
                Item reward = ItemService.gI().createNewItem((short) rewardId);
                if (rewardId == 649) {
                    reward.quantity = Util.nextInt(2, 3);
                } else if (rewardId == 648 || rewardId == 457) {
                    reward.quantity = Util.nextInt(1, 2);
                } else {
                    reward.quantity = 1;
                }
                int rewardQty = reward.quantity;
                String rewardName = reward.template.name;
                if (!InventoryService.gI().addItemBag(player, reward)) {
                    Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, chuong, amount);
                InventoryService.gI().subQuantityItemsBag(player, quaChau, amount);
                InventoryService.gI().subQuantityItemsBag(player, ngoiSao, amount);
                InventoryService.gI().subQuantityItemsBag(player, dayKimTuyen, amount);
                InventoryService.gI().subQuantityItemsBag(player, mocTreo, amount);
                player.point_sukien += 2;
                server.Manager.isTopSukienChanged = true;
                notifyMsg = "Trang trí thành công! Nhận " + rewardQty + " " + rewardName + " (+2 điểm Đua Top).";
            } else {
                Item iceSnowman = ItemService.gI().createNewItem((short) 1449);
                iceSnowman.quantity = 1;
                Item goldBar = ItemService.gI().createNewItem((short) 457);
                goldBar.quantity = 2;

                int[] rarePool = {1424, 1436, 1452, 1457, 1466};
                int rareId = rarePool[Util.nextInt(0, rarePool.length - 1)];
                Item rare = ItemService.gI().createNewItem((short) rareId);
                if (rareId == 1424 || rareId == 1436) {
                    rare.itemOptions.add(new Item.ItemOption(50, Util.nextInt(20, 28)));
                    rare.itemOptions.add(new Item.ItemOption(77, Util.nextInt(20, 28)));
                    rare.itemOptions.add(new Item.ItemOption(103, Util.nextInt(20, 28)));
                    if (Util.isTrue(90, 100)) {
                        rare.itemOptions.add(new Item.ItemOption(93, Util.nextInt(7, 15)));
                    }
                } else if (rareId == 1457) {
                    rare.itemOptions.add(new Item.ItemOption(50, 10));
                    rare.itemOptions.add(new Item.ItemOption(77, 10));
                    rare.itemOptions.add(new Item.ItemOption(103, 10));
                    if (Util.isTrue(85, 100)) {
                        rare.itemOptions.add(new Item.ItemOption(93, Util.nextInt(7, 15)));
                    }
                } else {
                    rare.itemOptions.add(new Item.ItemOption(50, Util.nextInt(8, 15)));
                    rare.itemOptions.add(new Item.ItemOption(77, Util.nextInt(8, 15)));
                    rare.itemOptions.add(new Item.ItemOption(103, Util.nextInt(8, 15)));
                    if (Util.isTrue(90, 100)) {
                        rare.itemOptions.add(new Item.ItemOption(93, Util.nextInt(3, 7)));
                    }
                }
                String rareName = rare.template.name;

                java.util.List<Item> backup = new java.util.ArrayList<>(player.inventory.itemsBag.size());
                for (Item it : player.inventory.itemsBag) {
                    backup.add(it != null && it.isNotNullItem() ? ItemService.gI().copyItem(it) : it);
                }
                if (!InventoryService.gI().addItemBag(player, iceSnowman)
                        || !InventoryService.gI().addItemBag(player, goldBar)
                        || !InventoryService.gI().addItemBag(player, rare)) {
                    player.inventory.itemsBag.clear();
                    player.inventory.itemsBag.addAll(backup);
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống để nhận quà!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, chuong, amount);
                InventoryService.gI().subQuantityItemsBag(player, quaChau, amount);
                InventoryService.gI().subQuantityItemsBag(player, ngoiSao, amount);
                InventoryService.gI().subQuantityItemsBag(player, dayKimTuyen, amount);
                InventoryService.gI().subQuantityItemsBag(player, mocTreo, amount);
                player.point_sukien += 20;
                server.Manager.isTopSukienChanged = true;
                notifyMsg = "Trang trí siêu đẹp thành công! Nhận Người tuyết băng giá, 2 Thỏi vàng, " + rareName + " (+20 điểm Đua Top)!";
            }
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, notifyMsg);
    }
}
