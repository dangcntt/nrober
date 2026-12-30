package services;

import item.Item;
import player.Inventory;
import player.Player;
import utils.Util;

/**
 * Xử lý tập trung toàn bộ vật phẩm thưởng Sprint 6–9 (rương, thẻ XP, vé vòng quay,
 * vé đổi nội tại miễn phí, thẻ mở rộng túi +10, thẻ tự động nhặt 30 ngày, rương chọn SKH 1910, huy hiệu).
 */
public final class SprintItemUseService {

    private static final short ITEM_SHARD_SKH = 1964;
    private static final short ITEM_SHARD_BT4 = 1965;
    private static final short ITEM_STONE_PLUS_10 = 1960;

    private SprintItemUseService() {
    }

    public static boolean tryUseSprintItem(Player pl, Item item) {
        if (pl == null || item == null || item.template == null || pl.isBot || pl.isPet || pl.isBoss) {
            return false;
        }
        int id = item.template.id;
        switch (id) {
            case 1905, 1997 -> {
                BattlePassService.gI().useXpCard(pl, id);
                return true;
            }
            case 1906 -> {
                DailyRetentionService.WheelSpinResult res = DailyRetentionService.gI()
                        .spinWheelWithTicket(pl);
                if (res.success) {
                    Service.gI().sendThongBaoOK(pl,
                            "Vòng Quay Minh Bạch\nTrúng: " + res.rewardLabel
                            + "\nPity: " + res.pityAfter + "/50");
                } else {
                    Service.gI().sendThongBaoOK(pl, res.message);
                }
                return true;
            }
            case 1910 -> {
                ActivitiesHubService.gI().openSelectSkh1910Menu(pl);
                return true;
            }
            case 1936, 1937, 1938, 1961, 1962, 1963 -> {
                ActivitiesHubService.gI().openSkhFullBoxMenu(pl, id);
                return true;
            }
            case 1913, 1979 -> {
                synchronized (pl.inventory) {
                    Item liveTicket = InventoryService.gI().findItemBag(pl, id);
                    if (liveTicket == null || liveTicket.quantity < 1) {
                        Service.gI().sendThongBao(pl, "Bạn không có vé đổi nội tại miễn phí!");
                        return true;
                    }
                    if (IntrinsicService.gI().openFreeByTicket(pl)) {
                        InventoryService.gI().subQuantityItemsBag(pl, liveTicket, 1);
                        InventoryService.gI().sendItemBags(pl);
                    }
                }
                return true;
            }
            case 1987 -> {
                useBagExpandCard(pl, item, 10);
                return true;
            }
            case 1988 -> {
                if (pl.getSession() == null || pl.getSession().userId <= 0) {
                    return true;
                }
                synchronized (pl.inventory) {
                    Item liveCard = InventoryService.gI().findItemBag(pl, 1988);
                    if (liveCard == null || liveCard.quantity < 1) {
                        Service.gI().sendThongBao(pl, "Bạn không có thẻ Tự Động Nhặt!");
                        return true;
                    }
                    VipMilestoneService.gI().grantAutoPickupDays(pl.getSession().userId, 30);
                    InventoryService.gI().subQuantityItemsBag(pl, liveCard, 1);
                    InventoryService.gI().sendItemBags(pl);
                }
                Service.gI().sendThongBaoOK(pl, "Đã kích hoạt Tự Động Nhặt vật phẩm thêm 30 ngày!");
                return true;
            }
            case 1923 -> {
                if (openChest(pl, item, "Rương Tiếp Tế Đệ Tử", 20_000_000L, 50, 0, 0, 0)) {
                    PetEvolutionService.gI().addBondExpAsync(pl, 100);
                }
                return true;
            }
            case 1907 -> {
                openChest(pl, item, "Rương Điểm Danh 7 Ngày", 20_000_000L, 100, 1, 0, 0);
                return true;
            }
            case 1908 -> {
                openChest(pl, item, "Rương Điểm Danh 30 Ngày", 80_000_000L, 350, 3, 0, 0);
                return true;
            }
            case 1921 -> {
                openChest(pl, item, "Hộp Mảnh ĐTS Cuối Tuần", 30_000_000L, 100, 2, 0, 1);
                return true;
            }
            case 1922 -> {
                openChest(pl, item, "Hộp Bí Kíp Chợ Đen", 50_000_000L, 200, 3, 0, 0);
                return true;
            }
            case 1968 -> {
                openChest(pl, item, "Rương Đại Chiến (Đồng)", 20_000_000L, 50, 1, 0, 0);
                return true;
            }
            case 1969 -> {
                openChest(pl, item, "Rương Đại Chiến (Bạc)", 40_000_000L, 120, 2, 0, 0);
                return true;
            }
            case 1970 -> {
                openChest(pl, item, "Rương Đại Chiến (Vàng)", 70_000_000L, 250, 3, 1, 0);
                return true;
            }
            case 1971 -> {
                openChest(pl, item, "Rương Đại Chiến (Huyền Thoại)", 120_000_000L, 500, 5, 2, 0);
                return true;
            }
            case 1972 -> {
                openChest(pl, item, "Hộp Trở Về Chiến Binh", 30_000_000L, 150, 2, 0, 0);
                return true;
            }
            case 1973 -> {
                openChest(pl, item, "Hộp Huyền Thoại Tái Xuất", 80_000_000L, 350, 4, 0, 0);
                return true;
            }
            case 1980 -> {
                openChest(pl, item, "Rương Tân Thủ Ngày 1", 15_000_000L, 100, 0, 0, 0);
                return true;
            }
            case 1981 -> {
                openChest(pl, item, "Rương Tốt Nghiệp 15B", 50_000_000L, 250, 2, 0, 0);
                return true;
            }
            case 1982 -> {
                useMentorToken(pl);
                return true;
            }
            case 1983 -> {
                openChest(pl, item, "Rương Đệ Tử Xuất Sư", 40_000_000L, 200, 2, 0, 0);
                return true;
            }
            case 1984 -> {
                openChest(pl, item, "Rương Hào Quang VIP I", 30_000_000L, 150, 1, 0, 0);
                return true;
            }
            case 1985 -> {
                openChest(pl, item, "Rương Hào Quang VIP II", 60_000_000L, 300, 2, 0, 0);
                return true;
            }
            case 1986 -> {
                openChest(pl, item, "Rương Hào Quang VIP III", 120_000_000L, 600, 4, 0, 0);
                return true;
            }
            case 1989 -> {
                openChest(pl, item, "Hộp GiftCode Chiến Dịch", 25_000_000L, 100, 1, 0, 0);
                return true;
            }
            case 1994 -> {
                openChest(pl, item, "Rương Hộ Chiếu I", 10_000_000L, 50, 1, 0, 0);
                return true;
            }
            case 1995 -> {
                openChest(pl, item, "Rương Hộ Chiếu II", 30_000_000L, 150, 2, 0, 0);
                return true;
            }
            case 1996 -> {
                openChest(pl, item, "Rương Hộ Chiếu VIP", 80_000_000L, 400, 5, 0, 0);
                return true;
            }
            case 1914, 1915, 1916, 1917, 1918, 1919, 1920 -> {
                try {
                    if (CodexService.gI().isEnabled()) {
                        CodexService.gI().onAchievement(pl, id);
                    }
                } catch (Exception ignored) {
                }
                Service.gI().sendThongBaoOK(pl,
                        item.template.name + "\nĐã ghi nhận thành tựu vào Bách Khoa Toàn Thư (Codex)!");
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    public static void grantSelectedSkhThd(Player pl, int slotSelect) {
        if (pl == null || pl.inventory == null || slotSelect < 0 || slotSelect > 4) {
            return;
        }
        Item reward;
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                Service.gI().sendThongBao(pl, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item chest = InventoryService.gI().findItemBag(pl, 1910);
            if (chest == null || chest.quantity < 1) {
                Service.gI().sendThongBao(pl, "Bạn không có Rương Chọn SKH Hủy Diệt (1910)!");
                return;
            }
            int gender = Math.max(0, Math.min(2, pl.gender));
            int pickedId = ItemService.getHuyDietItemId(gender, slotSelect);
            reward = ItemService.gI().createItemSKH(pickedId, 251);
            if (reward == null || reward.template == null) {
                Service.gI().sendThongBao(pl, "Không tạo được trang bị Set Thần Hủy Diệt!");
                return;
            }
            if (!InventoryService.gI().addItemBag(pl, reward)) {
                Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, chest, 1);
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBaoOK(pl, "Nhận thành công " + reward.template.name + " (Set Thần Hủy Diệt)!");
    }

    public static void grantFullStarSkhSetC5C12(Player pl, int boxItemId, int planetGender, int skhOptId, String setLabel) {
        if (pl == null || pl.inventory == null || planetGender < 0 || planetGender > 2) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) < 5) {
                Service.gI().sendThongBaoOK(pl, "Hành trang cần ít nhất 5 ô trống để nhận trọn bộ 5 món!");
                return;
            }
            Item box = InventoryService.gI().findItemBag(pl, boxItemId);
            if (box == null || box.quantity < 1) {
                Service.gI().sendThongBao(pl, "Bạn không có hộp SKH tương ứng trong hành trang!");
                return;
            }
            int[][][] pools = {
                {
                    {136, 137, 138, 139, 230, 231, 232, 233}, // Áo TĐ C5-C12
                    {140, 141, 142, 143, 242, 243, 244, 245}, // Quần TĐ C5-C12
                    {144, 145, 146, 147, 254, 255, 256, 257}, // Găng TĐ C5-C12
                    {148, 149, 150, 151, 266, 267, 268, 269}, // Giày TĐ C5-C12
                    {184, 185, 186, 187, 278, 279, 280, 281}  // Rada C5-C12
                },
                {
                    {152, 153, 154, 155, 234, 235, 236, 237}, // Áo NM C5-C12
                    {156, 157, 158, 159, 246, 247, 248, 249}, // Quần NM C5-C12
                    {160, 161, 162, 163, 258, 259, 260, 261}, // Găng NM C5-C12
                    {164, 165, 166, 167, 270, 271, 272, 273}, // Giày NM C5-C12
                    {184, 185, 186, 187, 278, 279, 280, 281}  // Rada C5-C12
                },
                {
                    {168, 169, 170, 171, 238, 239, 240, 241}, // Áo XD C5-C12
                    {172, 173, 174, 175, 250, 251, 252, 253}, // Quần XD C5-C12
                    {176, 177, 178, 179, 262, 263, 264, 265}, // Găng XD C5-C12
                    {180, 181, 182, 183, 274, 275, 276, 277}, // Giày XD C5-C12
                    {184, 185, 186, 187, 278, 279, 280, 281}  // Rada C5-C12
                }
            };

            int maxStars = combine.CombineService.MAX_STAR_ITEM;
            sb.append("Nhận thành công ").append(setLabel)
                    .append(" (Full ").append(maxStars).append(" sao pha lê):\n");

            java.util.List<Item> rewards = new java.util.ArrayList<>(5);
            for (int slot = 0; slot < 5; slot++) {
                int tierIdx = Util.nextInt(0, 7);
                int pickedId = pools[planetGender][slot][tierIdx];
                Item gear = ItemService.gI().createNewItem((short) pickedId);
                if (gear == null || gear.template == null) {
                    Service.gI().sendThongBao(pl, "Không tạo được đủ 5 trang bị SKH, vui lòng thử lại!");
                    return;
                }
                gear.itemOptions.clear();
                java.util.List<Item.ItemOption> shopOps = ItemService.gI().getListOptionItemShop((short) pickedId);
                if (shopOps == null || shopOps.isEmpty()) {
                    RewardService.gI().initBaseOptionClothes(gear, pickedId, slot, gear.itemOptions);
                    shopOps = new java.util.ArrayList<>(gear.itemOptions);
                    gear.itemOptions.clear();
                }
                int lastPct = 100;
                for (Item.ItemOption op : shopOps) {
                    if (op == null || op.optionTemplate == null) {
                        continue;
                    }
                    int oid = op.optionTemplate.id;
                    int param = op.param;
                    if (oid != 21 && oid != 30 && oid != 72 && oid != 107) {
                        lastPct = Util.nextInt(80, 120);
                        param = Math.max(1, (int) Math.round(param * (lastPct / 100.0)));
                    }
                    gear.itemOptions.add(new Item.ItemOption(oid, param));
                }
                gear.itemOptions.add(new Item.ItemOption(107, maxStars));
                gear.itemOptions.add(new Item.ItemOption(skhOptId, 1));
                for (int subId : ItemService.gI().getOptionIdsBySKH(skhOptId)) {
                    gear.itemOptions.add(new Item.ItemOption(subId, 1));
                }
                rewards.add(gear);
                sb.append("- ").append(gear.template.name)
                        .append(" [C").append(5 + tierIdx).append(" | ")
                        .append(lastPct >= 100 ? "+" : "").append(lastPct - 100).append("% | ")
                        .append(maxStars).append(" sao]\n");
            }
            if (!tryAddItemsWithRollback(pl, rewards)) {
                Service.gI().sendThongBaoOK(pl, "Hành trang không đủ chỗ trống để nhận trọn bộ 5 món!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, box, 1);
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBaoOK(pl, sb.toString());
    }

    private static int upgradeParam10(int base) {
        int p = base;
        for (int i = 0; i < 10; i++) {
            int delta = Math.max(1, (int) ((long) p * 10L / 100L));
            p = Math.min(32767, p + delta);
        }
        return p;
    }

    public static void grantFullStarSkhThanLinhMax(Player pl, int boxItemId, int planetGender, int skhOptId, boolean isHpStar, String setLabel) {
        if (pl == null || pl.inventory == null || planetGender < 0 || planetGender > 2) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) < 5) {
                Service.gI().sendThongBaoOK(pl, "Hành trang cần ít nhất 5 ô trống để nhận trọn bộ 5 món!");
                return;
            }
            Item box = InventoryService.gI().findItemBag(pl, boxItemId);
            if (box == null || box.quantity < 1) {
                Service.gI().sendThongBao(pl, "Bạn không có hộp SKH Thần Linh Max tương ứng trong hành trang!");
                return;
            }
            boolean isHuyDiet = (skhOptId == 251);
            int[][] gearIds = isHuyDiet
                    ? new int[][]{
                        {650, 651, 657, 658, 656}, // TĐ: Hủy Diệt
                        {652, 653, 659, 660, 656}, // NM: Hủy Diệt
                        {654, 655, 661, 662, 656}  // XD: Hủy Diệt
                    }
                    : new int[][]{
                        {555, 556, 562, 563, 561}, // TĐ: Thần Linh
                        {557, 558, 564, 565, 561}, // NM
                        {559, 560, 566, 567, 561}  // XD
                    };
            int[] aoDefMax = isHuyDiet ? new int[]{1320, 1200, 1560} : new int[]{960, 960, 960};
            int[] quanHpMax = isHuyDiet ? new int[]{120, 108, 96} : new int[]{78, 66, 72};
            int[] gangSdMax = isHuyDiet ? new int[]{8400, 7800, 9000} : new int[]{4440, 4200, 4560};
            int[] giayKiMax = isHuyDiet ? new int[]{96, 108, 102} : new int[]{58, 72, 60};
            int regenBase = isHuyDiet ? 32767 : 12000;
            int ringCritBase = isHuyDiet ? 22 : 19;
            int maxStars = combine.CombineService.MAX_STAR_ITEM;
            int starOptId = isHpStar ? 77 : 50;
            int starOptParam = isHpStar ? (maxStars * 5) : (maxStars * 3);

            sb.append("Nhận thành công ").append(setLabel)
                    .append(isHuyDiet ? " (Hủy Diệt +10 +20% MAX, " : " (Thần Linh +10 +20% MAX, ")
                    .append(maxStars).append(" sao ")
                    .append(isHpStar ? "HP" : "SĐ").append("):\n");

            java.util.List<Item> rewards = new java.util.ArrayList<>(5);
            for (int slot = 0; slot < 5; slot++) {
                int pickedId = gearIds[planetGender][slot];
                Item gear = ItemService.gI().createNewItem((short) pickedId);
                if (gear == null || gear.template == null) {
                    Service.gI().sendThongBao(pl, "Không tạo được đủ 5 trang bị SKH Max!");
                    return;
                }
                gear.itemOptions.clear();
                switch (slot) {
                    case 0 -> {
                        gear.itemOptions.add(new Item.ItemOption(47, upgradeParam10(aoDefMax[planetGender])));
                        gear.itemOptions.add(new Item.ItemOption(21, 15));
                    }
                    case 1 -> {
                        gear.itemOptions.add(new Item.ItemOption(22, upgradeParam10(quanHpMax[planetGender])));
                        gear.itemOptions.add(new Item.ItemOption(27, isHuyDiet ? 32767 : upgradeParam10(regenBase)));
                        gear.itemOptions.add(new Item.ItemOption(21, 15));
                    }
                    case 2 -> {
                        gear.itemOptions.add(new Item.ItemOption(0, upgradeParam10(gangSdMax[planetGender])));
                        gear.itemOptions.add(new Item.ItemOption(21, 17));
                    }
                    case 3 -> {
                        gear.itemOptions.add(new Item.ItemOption(23, upgradeParam10(giayKiMax[planetGender])));
                        gear.itemOptions.add(new Item.ItemOption(28, isHuyDiet ? 32767 : upgradeParam10(regenBase)));
                        gear.itemOptions.add(new Item.ItemOption(21, 14));
                    }
                    case 4 -> {
                        gear.itemOptions.add(new Item.ItemOption(14, upgradeParam10(ringCritBase)));
                        gear.itemOptions.add(new Item.ItemOption(21, 18));
                    }
                }
                gear.itemOptions.add(new Item.ItemOption(72, 10));
                gear.itemOptions.add(new Item.ItemOption(starOptId, starOptParam));
                gear.itemOptions.add(new Item.ItemOption(102, maxStars));
                gear.itemOptions.add(new Item.ItemOption(107, maxStars));
                gear.itemOptions.add(new Item.ItemOption(228, maxStars));
                gear.itemOptions.add(new Item.ItemOption(skhOptId, 1));
                for (int subId : ItemService.gI().getOptionIdsBySKH(skhOptId)) {
                    gear.itemOptions.add(new Item.ItemOption(subId, 1));
                }
                gear.itemOptions.add(new Item.ItemOption(30, 0));
                rewards.add(gear);
                sb.append("- ").append(gear.template.name).append(" [+10 | +20% MAX | ").append(maxStars).append(" sao]\n");
            }
            if (!tryAddItemsWithRollback(pl, rewards)) {
                Service.gI().sendThongBaoOK(pl, "Hành trang không đủ chỗ trống để nhận trọn bộ 5 món!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, box, 1);
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBaoOK(pl, sb.toString());
    }

    private static void useBagExpandCard(Player pl, Item card, int addSlots) {
        if (pl == null || pl.inventory == null || pl.inventory.itemsBag == null || card == null || card.template == null) {
            return;
        }
        int actualAdd;
        int newSize;
        synchronized (pl.inventory) {
            Item liveCard = InventoryService.gI().findItemBag(pl, card.template.id);
            if (liveCard == null || liveCard.quantity < 1) {
                Service.gI().sendThongBao(pl, "Bạn không có thẻ mở rộng hành trang!");
                return;
            }
            int cur = pl.inventory.itemsBag.size();
            if (cur >= Inventory.MAX_ITEMS_BAG) {
                Service.gI().sendThongBaoOK(pl, "Hành trang đã đạt tối đa " + Inventory.MAX_ITEMS_BAG + " ô!");
                return;
            }
            actualAdd = Math.min(addSlots, Inventory.MAX_ITEMS_BAG - cur);
            for (int i = 0; i < actualAdd; i++) {
                pl.inventory.itemsBag.add(ItemService.gI().createItemNull());
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveCard, 1);
            newSize = pl.inventory.itemsBag.size();
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBaoOK(pl,
                "Đã mở rộng thêm +" + actualAdd + " ô hành trang! (Hiện tại: " + newSize + "/" + Inventory.MAX_ITEMS_BAG + ")");
    }

    private static boolean openChest(Player pl, Item chest, String label, long gold, int gem, int skhShards, int bt4Shards, int stones) {
        if (pl == null || pl.inventory == null || chest == null || chest.template == null) {
            return false;
        }
        StringBuilder sb = new StringBuilder();
        synchronized (pl.inventory) {
            Item liveChest = InventoryService.gI().findItemBag(pl, chest.template.id);
            if (liveChest == null || liveChest.quantity < 1) {
                Service.gI().sendThongBao(pl, "Bạn không có vật phẩm cần mở!");
                return false;
            }
            java.util.List<Item> rewards = new java.util.ArrayList<>();
            if (bt4Shards > 0 && ItemService.gI().getTemplate(ITEM_SHARD_BT4) != null) {
                Item it = ItemService.gI().createNewItem(ITEM_SHARD_BT4, bt4Shards);
                if (it != null) {
                    rewards.add(it);
                }
            }
            if (stones > 0 && ItemService.gI().getTemplate(ITEM_STONE_PLUS_10) != null) {
                Item it = ItemService.gI().createNewItem(ITEM_STONE_PLUS_10, stones);
                if (it != null) {
                    rewards.add(it);
                }
            }
            int requiredSlots = Math.max(1, rewards.size());
            if (InventoryService.gI().getCountEmptyBag(pl) < requiredSlots) {
                Service.gI().sendThongBao(pl, "Hành trang cần ít nhất " + requiredSlots + " ô trống!");
                return false;
            }
            if (!rewards.isEmpty() && !tryAddItemsWithRollback(pl, rewards)) {
                Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống để nhận vật phẩm trong rương!");
                return false;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveChest, 1);
            long addGold = 0L;
            if (gold > 0) {
                addGold = Math.max(0L, Math.min(Inventory.LIMIT_GOLD - pl.inventory.gold, gold));
                pl.inventory.gold += addGold;
            }
            if (gem > 0) {
                pl.inventory.gem = (int) Math.min((long) pl.inventory.gem + gem, 200_000_000L);
            }
            sb.append("Mở ").append(label).append(" thành công!\n");
            if (gold > 0) {
                sb.append("- Vàng: +").append(Util.numberToMoney(addGold)).append("\n");
            }
            if (gem > 0) {
                sb.append("- Ngọc: +").append(gem).append("\n");
            }
            if (skhShards > 0) {
                sb.append("- Mảnh SKH Thần Hủy Diệt (tích lũy đổi Rương): +").append(skhShards).append("\n");
            }
            if (bt4Shards > 0) {
                sb.append("- Mảnh Bảo Hiểm BT4: +").append(bt4Shards).append("\n");
            }
            if (stones > 0) {
                sb.append("- Đá Nâng Cấp +10: +").append(stones).append("\n");
            }
            InventoryService.gI().sendItemBags(pl);
            Service.gI().sendMoney(pl);
        }
        if (skhShards > 0) {
            try {
                SkhPityService.gI().grantShards(pl.id, "THAN_HUY_DIET", skhShards);
            } catch (Exception ignored) {
            }
        }
        Service.gI().sendThongBaoOK(pl, sb.toString());
        return true;
    }

    private static boolean tryAddItemsWithRollback(Player pl, java.util.List<Item> rewards) {
        java.util.List<Item> bag = pl.inventory.itemsBag;
        int n = bag.size();
        Item[] snapshotRefs = new Item[n];
        int[] snapshotQty = new int[n];
        for (int i = 0; i < n; i++) {
            Item slot = bag.get(i);
            snapshotRefs[i] = slot;
            snapshotQty[i] = slot != null ? slot.quantity : 0;
        }
        for (Item reward : rewards) {
            if (reward == null || reward.template == null) {
                continue;
            }
            if (!InventoryService.gI().addItemBag(pl, reward)) {
                for (int i = 0; i < n; i++) {
                    Item prev = snapshotRefs[i];
                    if (prev != null) {
                        prev.quantity = snapshotQty[i];
                    }
                    bag.set(i, prev);
                }
                return false;
            }
        }
        return true;
    }

    private static void useMentorToken(Player pl) {
        if (pl.zone == null || pl.zone.map == null) {
            Service.gI().sendThongBaoOK(pl, "Chưa thể sử dụng Lệnh Bài Ân Sư lúc này.");
            return;
        }
        if (!event.EventManager.FEATURE_MENTOR_SYSTEM) {
            Service.gI().sendThongBaoOK(pl, "Hệ thống Sư Đồ hiện đang tạm đóng.");
            return;
        }
        if (!NewbieMentorService.tryAcquireMentorOpenCooldown(pl.id)) {
            Service.gI().sendThongBao(pl, "Vui lòng chờ vài giây trước khi mở lại Lệnh Bài Ân Sư.");
            return;
        }
        String status;
        try {
            status = NewbieMentorService.gI().formatMentorStatus(pl);
        } catch (Exception e) {
            status = "Không tải được thông tin Sư Đồ lúc này.";
        }
        if (NewbieMentorService.isRestrictedMentorMap(pl.zone.map.mapId)) {
            Service.gI().sendThongBaoOK(pl,
                    "Lệnh Bài Ân Sư\n" + status + "\n(Hãy về làng/map thường để thao tác bái sư!)");
            return;
        }
        NpcService.gI().createMenuConMeo(pl, ActivitiesHubService.MENU_MENTOR, -1,
                "|2|LỆNH BÀI ÂN SƯ\n|0|" + status,
                "Nhận Đệ Tử\nCùng Khu",
                "Chấp Nhận\nSư Phụ",
                "Nhận Quà\nTuần Sư Đồ",
                "Tốt Nghiệp\nSư Đồ",
                "Quay lại");
    }

}
