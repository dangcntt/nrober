package npc_list;

import database.PlayerDAO;
import database.RewardInboxDAO;
import item.Item;
import item.Item.ItemOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import network.MySession;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.PetService;
import services.Service;
import shop.ShopService;
import utils.Logger;

public class ToriBot extends Npc {

    private static final Set<Long> BUY_VIP_IN_FLIGHT = ConcurrentHashMap.newKeySet();

    public ToriBot(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        int vnd = player.getSession() != null ? player.getSession().vnd : 0;
        long now = System.currentTimeMillis();
        String timeVipStr;
        if (player.timevip > now) {
            long remSec = (player.timevip - now) / 1000L;
            long days = remSec / 86400L;
            long hours = (remSec % 86400L) / 3600L;
            timeVipStr = "Còn " + days + " ngày " + hours + " giờ (X3 TNSM)";
        } else {
            timeVipStr = "Chưa kích hoạt";
        }

        this.createOtherMenu(player, 0,
                "Chào mừng đến với Tori-Bot! (Mở toàn bộ tính năng)\n"
                + "VIP hiện tại: VIP " + player.vip + " | " + timeVipStr + "\n"
                + "Số lượt mua VIP: " + player.vipPurchaseCount + "/4 | Số dư: " + vnd + " VND\n"
                + "Chọn gói nâng cấp VIP hoặc cửa hàng bên dưới:",
                "Vip 1", "Vip 2", "Vip 3", "Vip 4",
                "Shop\nVIP", "Shop\nThiên Sứ", "Shop\nOsin", "Đóng");
    }

    @Override
    public void confirmMenu(Player pl, int select) {
        if (!canOpenNpc(pl)) {
            return;
        }
        int vnd = pl.getSession() != null ? pl.getSession().vnd : 0;
        switch (pl.idMark.getIndexMenu()) {
            case 0 -> {
                switch (select) {
                    case 0 ->
                        createOtherMenu(pl, 1,
                                "Nâng cấp VIP 1 bạn sẽ nhận được:\n"
                                + "200 thỏi vàng, 10 phiếu giảm giá 80%\n"
                                + "X3 Kinh nghiệm trong 30 ngày\n"
                                + "Thú cưỡi ve sầu xên HSD 30 ngày\n"
                                + "Tặng 1 đệ tử, 5 viên đá bảo vệ\n"
                                + "Pet bọ cánh cứng HSD 30 ngày\n"
                                + "Búa hắc hường HSD 30 ngày",
                                "50.000 VND\n[" + vnd + "]",
                                "Đóng");
                    case 1 ->
                        createOtherMenu(pl, 2,
                                "Nâng cấp VIP 2 bạn sẽ nhận được:\n"
                                + "500 thỏi vàng, 10 phiếu giảm giá 80%\n"
                                + "X3 Kinh nghiệm trong 30 ngày\n"
                                + "Thú cưỡi ve sầu xên HSD 30 ngày\n"
                                + "Tặng 1 đệ tử, 10 viên đá bảo vệ\n"
                                + "Pet bọ cánh cứng HSD 30 ngày\n"
                                + "Búa hắc hường HSD 30 ngày\n"
                                + "Cải trang thỏ buma HSD 30 ngày",
                                "100.000 VND\n[" + vnd + "]",
                                "Đóng");
                    case 2 ->
                        createOtherMenu(pl, 3,
                                "Nâng cấp VIP 3 bạn sẽ nhận được:\n"
                                + "700 thỏi vàng, 10 phiếu giảm giá 80%\n"
                                + "X3 Kinh nghiệm trong 30 ngày\n"
                                + "Thú cưỡi ve sầu xên vĩnh viễn\n"
                                + "Tặng 1 đệ tử, 30 viên đá bảo vệ\n"
                                + "Pet bọ cánh cứng vĩnh viễn\n"
                                + "Búa hắc hường vĩnh viễn\n"
                                + "2 viên capsule kích hoạt\n"
                                + "10 thẻ đội trưởng vàng\n"
                                + "Cải trang thỏ buma vĩnh viễn",
                                "150.000 VND\n[" + vnd + "]",
                                "Đóng");
                    case 3 ->
                        createOtherMenu(pl, 4,
                                "Nâng cấp VIP 4 bạn sẽ nhận được:\n"
                                + "1000 thỏi vàng, 10 phiếu giảm giá 80%\n"
                                + "X3 Kinh nghiệm trong 30 ngày\n"
                                + "Cải trang hắc mị vĩnh viễn\n"
                                + "Tặng 1 trứng đệ tử Mabu, 50 viên đá bảo vệ\n"
                                + "Tàu ngầm cam 19 vĩnh viễn\n"
                                + "Pet rồng nhí vĩnh viễn\n"
                                + "Búa sơn tinh vĩnh viễn\n"
                                + "5 viên capsule kích hoạt\n"
                                + "20 thẻ rồng thần",
                                "200.000 VND\n[" + vnd + "]",
                                "Đóng");
                    case 4 ->
                        ShopService.gI().opendShop(pl, "SHOP_VIP", false);
                    case 5 ->
                        ShopService.gI().opendShop(pl, "THIEN_SU", false);
                    case 6 ->
                        ShopService.gI().opendShop(pl, "OSIN", false);
                    default -> {
                    }
                }
            }
            case 1 -> {
                if (select == 0) {
                    BuyVip(pl, 1, 50000);
                }
            }
            case 2 -> {
                if (select == 0) {
                    BuyVip(pl, 2, 100000);
                }
            }
            case 3 -> {
                if (select == 0) {
                    BuyVip(pl, 3, 150000);
                }
            }
            case 4 -> {
                if (select == 0) {
                    BuyVip(pl, 4, 200000);
                }
            }
            default -> {
            }
        }
    }

    private void BuyVip(Player pl, int vipLevel, int cost) {
        MySession session = pl.getSession();
        if (session == null || pl.inventory == null) {
            return;
        }
        if (!BUY_VIP_IN_FLIGHT.add(pl.id)) {
            Service.gI().sendThongBao(pl, "Đang xử lý giao dịch VIP, vui lòng đợi...");
            return;
        }
        int requiredSlots = (vipLevel == 1) ? 6 : (vipLevel == 2) ? 7 : (vipLevel == 3) ? 9 : 10;
        String failMsg = null;
        String alreadyVipMsg = null;
        boolean needPet = false;
        int newPurchaseCount = 0;
        List<Item> failedItems = new ArrayList<>();
        int accountId = session.userId;
        int currentVnd = session.vnd;
        try {
            List<Item> rewards;
            synchronized (pl.inventory) {
                rewards = buildVipRewards(vipLevel);
                boolean rewardsValid = rewards != null && !rewards.isEmpty();
                if (rewardsValid) {
                    for (Item r : rewards) {
                        if (r == null || r.template == null) {
                            rewardsValid = false;
                            break;
                        }
                    }
                }
                if (pl.vipPurchaseCount >= 4) {
                    failMsg = "Bạn đã mua tối đa 4 lượt VIP!";
                } else if (!rewardsValid) {
                    failMsg = "Dữ liệu quà VIP đang bảo trì, vui lòng thử lại sau!";
                } else if (InventoryService.gI().getCountEmptyBag(pl) < requiredSlots) {
                    failMsg = "Hành trang cần ít nhất " + requiredSlots + " ô trống để nhận trọn bộ quà VIP " + vipLevel + "!";
                } else if (currentVnd < cost) {
                    failMsg = "Không đủ tiền (" + (cost / 1000) + "k VND) để mua VIP!";
                }
            }
            if (failMsg != null) {
                Service.gI().sendThongBao(pl, failMsg);
                return;
            }
            if (!PlayerDAO.subvnd(pl, cost)) {
                Service.gI().sendThongBao(pl, "Không đủ tiền hoặc lỗi trừ VND, vui lòng thử lại!");
                return;
            }
            synchronized (pl.inventory) {
                if (pl.vip >= vipLevel) {
                    alreadyVipMsg = "Bạn đã có VIP cấp " + pl.vip + ". Bạn nhận lại trọn bộ phần thưởng gói VIP " + vipLevel + "!";
                }
                if (vipLevel > pl.vip) {
                    pl.vip = (byte) vipLevel;
                }
                pl.vipPurchaseCount++;
                newPurchaseCount = pl.vipPurchaseCount;
                long currentTime = System.currentTimeMillis();
                long time = 30L * 24 * 60 * 60 * 1000;
                if (pl.timevip < currentTime) {
                    pl.timevip = currentTime + time;
                } else {
                    pl.timevip += time;
                }
                if (vipLevel >= 1 && vipLevel <= 3 && pl.pet == null) {
                    needPet = true;
                }
                for (Item reward : rewards) {
                    if (!InventoryService.gI().addItemBag(pl, reward)) {
                        failedItems.add(reward);
                    }
                }
            }
        } finally {
            BUY_VIP_IN_FLIGHT.remove(pl.id);
        }
        if (needPet && pl.pet == null) {
            PetService.gI().createNormalPet(pl);
        }
        InventoryService.gI().sendItemBags(pl);
        if (!failedItems.isEmpty()) {
            int enqueued = 0;
            List<String> stillFailedIds = new ArrayList<>();
            long now = System.currentTimeMillis();
            Integer pid = (pl.id > 0L && pl.id <= Integer.MAX_VALUE) ? (int) pl.id : null;
            for (int i = 0; i < failedItems.size(); i++) {
                Item it = failedItems.get(i);
                if (it == null || it.template == null) {
                    stillFailedIds.add("null");
                    continue;
                }
                StringBuilder optJson = new StringBuilder("[");
                if (it.itemOptions != null) {
                    boolean first = true;
                    for (ItemOption opt : it.itemOptions) {
                        if (opt == null || opt.optionTemplate == null) {
                            continue;
                        }
                        if (!first) {
                            optJson.append(",");
                        }
                        optJson.append("[").append(opt.optionTemplate.id).append(",").append(opt.param).append("]");
                        first = false;
                    }
                }
                optJson.append("]");
                String refKey = "VIP_" + vipLevel + "_" + pl.id + "_" + now + "_" + i;
                boolean ok = accountId > 0 && RewardInboxDAO.enqueueReward(
                        accountId, pid, "VIP_MILESTONE", refKey,
                        "Quà VIP " + vipLevel,
                        it.template.id, Math.max(1, it.quantity),
                        optJson.toString(),
                        0L, 0, 0, 0, null);
                if (ok) {
                    enqueued++;
                } else {
                    stillFailedIds.add(String.valueOf(it.template.id));
                }
            }
            if (!stillFailedIds.isEmpty()) {
                Logger.error("[ToriBot] Failed to add/enqueue VIP " + vipLevel + " items for player " + pl.name + " (id=" + pl.id + "): " + String.join(",", stillFailedIds) + "\n");
                Service.gI().sendThongBao(pl, "Một số vật phẩm VIP chưa thể chuyển vào hành trang/hộp thư, vui lòng liên hệ Admin để được hỗ trợ!");
            } else if (enqueued > 0) {
                Service.gI().sendThongBao(pl, enqueued + " vật phẩm VIP do đầy túi đã được gửi vào Hộp Thư thưởng!");
            }
        }
        if (alreadyVipMsg != null) {
            Service.gI().sendThongBao(pl, alreadyVipMsg);
        }
        Service.gI().sendThongBao(pl, "Mua VIP " + vipLevel + " thành công! Bạn đã mua " + newPurchaseCount + "/4 lượt VIP.");
        openBaseMenu(pl);
    }

    private List<Item> buildVipRewards(int vipLevel) {
        List<Item> items = new ArrayList<>();
        switch (vipLevel) {
            case 1 -> {
                items.add(ItemService.gI().createNewItem((short) 457, 200));
                items.add(ItemService.gI().createNewItem((short) 459, 10));

                Item mount = ItemService.gI().createNewItem((short) 1252);
                mount.itemOptions.add(new ItemOption(50, 10));
                mount.itemOptions.add(new ItemOption(77, 10));
                mount.itemOptions.add(new ItemOption(103, 10));
                mount.itemOptions.add(new ItemOption(93, 30));
                items.add(mount);

                Item pet = ItemService.gI().createNewItem((short) 1248);
                pet.itemOptions.add(new ItemOption(50, 10));
                pet.itemOptions.add(new ItemOption(77, 10));
                pet.itemOptions.add(new ItemOption(103, 10));
                pet.itemOptions.add(new ItemOption(93, 30));
                items.add(pet);

                Item hammer = ItemService.gI().createNewItem((short) 1254); // Búa hắc hường
                hammer.itemOptions.add(new ItemOption(50, 10));
                hammer.itemOptions.add(new ItemOption(77, 10));
                hammer.itemOptions.add(new ItemOption(103, 10));
                hammer.itemOptions.add(new ItemOption(93, 30));
                items.add(hammer);

                items.add(ItemService.gI().createNewItem((short) 987, 5));
            }
            case 2 -> {
                items.add(ItemService.gI().createNewItem((short) 457, 500));
                items.add(ItemService.gI().createNewItem((short) 459, 10));

                Item mount = ItemService.gI().createNewItem((short) 1252);
                mount.itemOptions.add(new ItemOption(50, 12));
                mount.itemOptions.add(new ItemOption(77, 12));
                mount.itemOptions.add(new ItemOption(103, 12));
                mount.itemOptions.add(new ItemOption(93, 30));
                items.add(mount);

                Item pet = ItemService.gI().createNewItem((short) 1248);
                pet.itemOptions.add(new ItemOption(50, 12));
                pet.itemOptions.add(new ItemOption(77, 12));
                pet.itemOptions.add(new ItemOption(103, 12));
                pet.itemOptions.add(new ItemOption(93, 30));
                items.add(pet);

                Item hammer = ItemService.gI().createNewItem((short) 1254);
                hammer.itemOptions.add(new ItemOption(50, 12));
                hammer.itemOptions.add(new ItemOption(77, 12));
                hammer.itemOptions.add(new ItemOption(103, 12));
                hammer.itemOptions.add(new ItemOption(93, 30));
                items.add(hammer);

                items.add(ItemService.gI().createNewItem((short) 987, 10));

                Item caiTrang = ItemService.gI().createNewItem((short) 584);
                caiTrang.itemOptions.add(new ItemOption(50, 24));
                caiTrang.itemOptions.add(new ItemOption(77, 24));
                caiTrang.itemOptions.add(new ItemOption(117, 15));
                caiTrang.itemOptions.add(new ItemOption(93, 30));
                items.add(caiTrang);
            }
            case 3 -> {
                items.add(ItemService.gI().createNewItem((short) 457, 700));
                items.add(ItemService.gI().createNewItem((short) 459, 10));

                Item mount = ItemService.gI().createNewItem((short) 1252);
                mount.itemOptions.add(new ItemOption(50, 12));
                mount.itemOptions.add(new ItemOption(77, 12));
                mount.itemOptions.add(new ItemOption(103, 12));
                items.add(mount);

                Item pet = ItemService.gI().createNewItem((short) 1248);
                pet.itemOptions.add(new ItemOption(50, 12));
                pet.itemOptions.add(new ItemOption(77, 12));
                pet.itemOptions.add(new ItemOption(103, 12));
                items.add(pet);

                Item hammer = ItemService.gI().createNewItem((short) 1254);
                hammer.itemOptions.add(new ItemOption(50, 12));
                hammer.itemOptions.add(new ItemOption(77, 12));
                hammer.itemOptions.add(new ItemOption(103, 12));
                items.add(hammer);

                items.add(ItemService.gI().createNewItem((short) 987, 30));

                Item caiTrang = ItemService.gI().createNewItem((short) 584);
                caiTrang.itemOptions.add(new ItemOption(50, 24));
                caiTrang.itemOptions.add(new ItemOption(77, 24));
                caiTrang.itemOptions.add(new ItemOption(117, 15));
                items.add(caiTrang);

                Item capsule = ItemService.gI().createNewItem((short) 1655, 2);
                capsule.itemOptions.add(new ItemOption(30, 0));
                items.add(capsule);

                items.add(ItemService.gI().createNewItem((short) 956, 10));
            }
            case 4 -> {
                items.add(ItemService.gI().createNewItem((short) 457, 1000));
                items.add(ItemService.gI().createNewItem((short) 459, 10));
                items.add(ItemService.gI().createNewItem((short) 568, 1));
                items.add(ItemService.gI().createNewItem((short) 987, 50));

                Item submarine = ItemService.gI().createNewItem((short) 1554);
                submarine.itemOptions.add(new ItemOption(50, 15));
                submarine.itemOptions.add(new ItemOption(77, 15));
                submarine.itemOptions.add(new ItemOption(103, 15));
                submarine.itemOptions.add(new ItemOption(14, 10));
                items.add(submarine);

                Item petDragon = ItemService.gI().createNewItem((short) 1771);
                petDragon.itemOptions.add(new ItemOption(50, 18));
                petDragon.itemOptions.add(new ItemOption(77, 18));
                petDragon.itemOptions.add(new ItemOption(5, 18));
                petDragon.itemOptions.add(new ItemOption(14, 10));
                petDragon.itemOptions.add(new ItemOption(236, 15));
                items.add(petDragon);

                Item hammer = ItemService.gI().createNewItem((short) 1772);
                hammer.itemOptions.add(new ItemOption(50, 15));
                hammer.itemOptions.add(new ItemOption(77, 15));
                hammer.itemOptions.add(new ItemOption(103, 15));
                hammer.itemOptions.add(new ItemOption(236, 15));
                items.add(hammer);

                Item caiTrang = ItemService.gI().createNewItem((short) 1557);
                caiTrang.itemOptions.add(new ItemOption(50, 25));
                caiTrang.itemOptions.add(new ItemOption(77, 25));
                caiTrang.itemOptions.add(new ItemOption(117, 25));
                caiTrang.itemOptions.add(new ItemOption(236, 25));
                items.add(caiTrang);

                Item capsule = ItemService.gI().createNewItem((short) 1655, 5);
                capsule.itemOptions.add(new ItemOption(30, 0));
                items.add(capsule);

                items.add(ItemService.gI().createNewItem((short) 1204, 20));
            }
            default -> {
            }
        }
        return items;
    }
}
