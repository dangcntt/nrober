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
            case 1961, 1962, 1963 -> {
                ActivitiesHubService.gI().openSkhFullBoxMenu(pl, id);
                return true;
            }
            case 1913, 1979 -> {
                if (IntrinsicService.gI().openFreeByTicket(pl)) {
                    InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                    InventoryService.gI().sendItemBags(pl);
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
                VipMilestoneService.gI().grantAutoPickupDays(pl.getSession().userId, 30);
                InventoryService.gI().subQuantityItemsBag(pl, item, 1);
                InventoryService.gI().sendItemBags(pl);
                Service.gI().sendThongBaoOK(pl, "Đã kích hoạt Tự Động Nhặt vật phẩm thêm 30 ngày!");
                return true;
            }
            case 1923 -> {
                openChest(pl, item, "Rương Tiếp Tế Đệ Tử", 20_000_000L, 50, 0, 0, 0);
                PetEvolutionService.gI().addBondExpAsync(pl, 100);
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
        if (pl == null || slotSelect < 0 || slotSelect > 4) {
            return;
        }
        if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
            Service.gI().sendThongBao(pl, "Hành trang cần ít nhất 1 ô trống!");
            return;
        }
        Item chest = InventoryService.gI().findItemBag(pl, 1910);
        if (chest == null) {
            Service.gI().sendThongBao(pl, "Bạn không có Rương Chọn SKH Hủy Diệt (1910)!");
            return;
        }
        int gender = Math.max(0, Math.min(2, pl.gender));
        int[][][] itemIds = {
            {{0, 3, 33, 34, 136, 137}, {6, 9, 35, 36, 140, 141}, {21, 24, 37, 38, 144, 145}, {27, 30, 39, 40, 148, 149}, {12, 57, 58, 59, 184, 185}},
            {{1, 4, 41, 42, 152, 153}, {7, 10, 43, 44, 156, 157}, {22, 25, 45, 46, 160, 161}, {28, 31, 47, 48, 164, 165}, {12, 57, 58, 59, 184, 185}},
            {{2, 5, 49, 50, 168, 169}, {8, 11, 51, 52, 172, 173}, {23, 26, 53, 54, 176, 177}, {29, 32, 55, 56, 180, 181}, {12, 57, 58, 59, 184, 185}}
        };
        int[] pool = itemIds[gender][slotSelect];
        int pickedId = pool[Util.nextInt(pool.length)];
        Item reward = ItemService.gI().createItemSKH(pickedId, 251);
        if (reward == null) {
            Service.gI().sendThongBao(pl, "Không tạo được trang bị Set Thần Hủy Diệt!");
            return;
        }
        InventoryService.gI().subQuantityItemsBag(pl, chest, 1);
        InventoryService.gI().addItemBag(pl, reward);
        InventoryService.gI().sendItemBags(pl);
        Service.gI().sendThongBaoOK(pl, "Nhận thành công " + reward.template.name + " (Set Thần Hủy Diệt)!");
    }

    public static void grantFullStarSkhSetC5C12(Player pl, int boxItemId, int planetGender, int skhOptId, String setLabel) {
        if (pl == null || planetGender < 0 || planetGender > 2) {
            return;
        }
        if (InventoryService.gI().getCountEmptyBag(pl) < 5) {
            Service.gI().sendThongBaoOK(pl, "Hành trang cần ít nhất 5 ô trống để nhận trọn bộ 5 món!");
            return;
        }
        Item box = InventoryService.gI().findItemBag(pl, boxItemId);
        if (box == null) {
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

        InventoryService.gI().subQuantityItemsBag(pl, box, 1);
        int maxStars = combine.CombineService.MAX_STAR_ITEM;
        StringBuilder sb = new StringBuilder("Nhận thành công ").append(setLabel)
                .append(" (Full ").append(maxStars).append(" sao pha lê):\n");

        for (int slot = 0; slot < 5; slot++) {
            int tierIdx = Util.nextInt(0, 7);
            int pickedId = pools[planetGender][slot][tierIdx];
            Item gear = ItemService.gI().createNewItem((short) pickedId);
            if (gear == null || gear.template == null) {
                continue;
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
            InventoryService.gI().addItemBag(pl, gear);
            sb.append("- ").append(gear.template.name)
                    .append(" [C").append(5 + tierIdx).append(" | ")
                    .append(lastPct >= 100 ? "+" : "").append(lastPct - 100).append("% | ")
                    .append(maxStars).append(" sao]\n");
        }
        InventoryService.gI().sendItemBags(pl);
        Service.gI().sendThongBaoOK(pl, sb.toString());
    }

    private static void useBagExpandCard(Player pl, Item card, int addSlots) {
        if (pl.inventory == null || pl.inventory.itemsBag == null) {
            return;
        }
        int cur = pl.inventory.itemsBag.size();
        if (cur >= Inventory.MAX_ITEMS_BAG) {
            Service.gI().sendThongBaoOK(pl, "Hành trang đã đạt tối đa " + Inventory.MAX_ITEMS_BAG + " ô!");
            return;
        }
        int actualAdd = Math.min(addSlots, Inventory.MAX_ITEMS_BAG - cur);
        for (int i = 0; i < actualAdd; i++) {
            pl.inventory.itemsBag.add(ItemService.gI().createItemNull());
        }
        InventoryService.gI().subQuantityItemsBag(pl, card, 1);
        InventoryService.gI().sendItemBags(pl);
        Service.gI().sendThongBaoOK(pl,
                "Đã mở rộng thêm +" + actualAdd + " ô hành trang! (Hiện tại: " + pl.inventory.itemsBag.size() + "/" + Inventory.MAX_ITEMS_BAG + ")");
    }

    private static void openChest(Player pl, Item chest, String label, long gold, int gem, int skhShards, int bt4Shards, int stones) {
        if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
            Service.gI().sendThongBao(pl, "Hành trang cần ít nhất 1 ô trống!");
            return;
        }
        InventoryService.gI().subQuantityItemsBag(pl, chest, 1);
        if (gold > 0) {
            pl.inventory.gold = Math.min(pl.inventory.gold + gold, 2_000_000_000L);
        }
        if (gem > 0) {
            pl.inventory.gem = (int) Math.min((long) pl.inventory.gem + gem, 200_000_000L);
        }
        StringBuilder sb = new StringBuilder("Mở ").append(label).append(" thành công!\n");
        if (gold > 0) {
            sb.append("- Vàng: +").append(Util.numberToMoney(gold)).append("\n");
        }
        if (gem > 0) {
            sb.append("- Ngọc: +").append(gem).append("\n");
        }
        if (skhShards > 0) {
            try {
                SkhPityService.gI().grantShards(pl.id, "THAN_HUY_DIET", skhShards);
            } catch (Exception ignored) {
            }
            sb.append("- Mảnh SKH Thần Hủy Diệt (tích lũy đổi Rương): +").append(skhShards).append("\n");
        }
        if (bt4Shards > 0) {
            addItemIfTemplateExists(pl, ITEM_SHARD_BT4, bt4Shards);
            sb.append("- Mảnh Bảo Hiểm BT4: +").append(bt4Shards).append("\n");
        }
        if (stones > 0) {
            addItemIfTemplateExists(pl, ITEM_STONE_PLUS_10, stones);
            sb.append("- Đá Nâng Cấp +10: +").append(stones).append("\n");
        }
        InventoryService.gI().sendItemBags(pl);
        Service.gI().sendMoney(pl);
        Service.gI().sendThongBaoOK(pl, sb.toString());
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
        String status;
        try {
            status = NewbieMentorService.gI().formatMentorStatus(pl);
        } catch (Exception e) {
            status = "Không tải được thông tin Sư Đồ lúc này.";
        }
        if (isRestrictedMentorMap(pl.zone.map.mapId)) {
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

    private static boolean isRestrictedMentorMap(int mapId) {
        map.service.MapService ms = map.service.MapService.gI();
        return ms.isMapPhoBan(mapId)
                || ms.isMapBlackBallWar(mapId)
                || ms.isMapMaBu(mapId)
                || ms.isMapMabu2H(mapId)
                || ms.isMapBossFinal(mapId)
                || ms.isMapSieuThanhThuy(mapId)
                || ms.isMapNgucTu(mapId)
                || ms.isMapOffline(mapId)
                || ms.isMapYardart(mapId)
                || ms.isMapCadic(mapId)
                || ms.isMapHuyDiet(mapId)
                || mapId == services_dungeon.EndlessTowerService.MAP_BOSS
                || SeasonalPvpService.isSeasonalPvpMap(mapId)
                || services_dungeon.ClanWarService.isClanWarMap(mapId)
                || mapId == 112
                || mapId == 113
                || mapId == 129;
    }

    private static void addItemIfTemplateExists(Player pl, short itemId, int qty) {
        if (qty <= 0 || ItemService.gI().getTemplate(itemId) == null) {
            return;
        }
        Item it = ItemService.gI().createNewItem(itemId, qty);
        if (it != null) {
            InventoryService.gI().addItemBag(pl, it);
        }
    }
}
