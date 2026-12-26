package event;

import java.util.ArrayList;
import java.util.List;
import consts.ConstNpc;
import item.Item;
import java.util.Random;
import consts.ConstFont;
import npc.DuaHauEgg;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;

/**
 *
 * @author By beardev
 */
public class VuaHung extends Npc {

    private static final int NGA_VOI = 1220;
    private static final int CUA_GA = 1221;
    private static final int HONG_MAO = 1222;
    private static final int HOP_QUA_THUONG = 1776;
    private static final int HOP_QUA_VIP = 1777;
    private static final int BANH_DAY = 1542;
    private static final int BANH_CHUNG = 1556;
    private static final int DUA_HAU = 569;
    private static final int TEM = 1558;
    private static final int THOI_VANG = 457;
    private static final java.util.Set<Long> nguoiDaTrong = new java.util.HashSet<>();
    private static volatile long lastPhaseIndex = -1L;

    private static synchronized void syncPhase(long phaseIndex) {
        if (phaseIndex != lastPhaseIndex) {
            nguoiDaTrong.clear();
            lastPhaseIndex = phaseIndex;
        }
    }
    private static final long START_TIME = System.currentTimeMillis();
    private static final long THOI_GIAN_TRONG_CAY_MS = 6 * 60 * 60 * 1000;
    private static final int SO_LUONG_TOI_DA = 10;

    private final Random random = new Random();

    public VuaHung(int mapId, int status, int cx, int cy, int tempId, int avatar) {
        super(mapId, status, cx, cy, tempId, avatar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!EventManager.HUNG_VUONG) {
            Service.gI().sendThongBao(player, "Sự kiện Giỗ Tổ Hùng Vương hiện đang tạm đóng!");
            return;
        }
        long now = System.currentTimeMillis();
        long elapsed = now - START_TIME;
        long phaseIndex = elapsed / (60L * 60L * 1000L);
        syncPhase(phaseIndex);
        long phaseStartTime = START_TIME + phaseIndex * (60L * 60L * 1000L);
        long timeInCurrentPhase = now - phaseStartTime;

        boolean isPhaseActive = timeInCurrentPhase < 15 * 60 * 1000;
        boolean isSlotAvailable;
        boolean daTrongTrongPhase;
        synchronized (nguoiDaTrong) {
            isSlotAvailable = nguoiDaTrong.size() < SO_LUONG_TOI_DA;
            daTrongTrongPhase = nguoiDaTrong.contains(player.id);
        }

        String info;
        if (player.DuaHauEgg != null) {
            boolean hetThoiGian = (now - player.DuaHauEgg.timeStart >= THOI_GIAN_TRONG_CAY_MS);
            info = hetThoiGian
                    ? "Cây dưa đã sẵn sàng, ngươi muốn đổi quà chăng?"
                    : "Cây dưa đang lớn, quay lại sau để đổi quà!";
        } else if (isPhaseActive && isSlotAvailable && !daTrongTrongPhase) {
            info = "Ngươi muốn dâng sính lễ hay trồng dưa hấu phiên này?";
        } else {
            info = "Ngươi muốn dâng sính lễ?";
        }

        player.idMark.setIndexMenu(0);
        List<String> options = new ArrayList<>(List.of(
                "Đổi\nDưa hấu",
                "Dâng\nsính lễ",
                "Dâng\nsính lễ\nxịn",
                "Dâng\nbánh dầy",
                "Dâng\nbánh chưng"
        ));
        if (player.DuaHauEgg == null && isPhaseActive && isSlotAvailable && !daTrongTrongPhase) {
            options.add("Trồng\nDưa Hấu");
        }
        createOtherMenu(player, 0, info, options.toArray(new String[0]));
    }

    @Override
    public void confirmMenu(Player pl, int select) {
        if (canOpenNpc(pl)) {
            if (!EventManager.HUNG_VUONG) {
                Service.gI().sendThongBao(pl, "Sự kiện Giỗ Tổ Hùng Vương hiện đang tạm đóng!");
                return;
            }
            switch (pl.idMark.getIndexMenu()) {
                case 0 -> {
                    switch (select) {
                        case 0 ->
                            createOtherMenu(pl, 10, "Muốn đổi ngọc thì mang Dưa Hấu và Tem đến đây?",
                                    "5 ngọc\n1 Quả\n1 tem",
                                    "40 ngọc\n10 Quả\n2 tem",
                                    "120 ngọc\n20 Quả\n3 tem",
                                    "185 ngọc\n25 Quả\n4 tem",
                                    "250 ngọc\n30 Quả\n5 tem");
                        case 1 -> {
                            int q1 = getItemQuantity(pl, NGA_VOI);
                            int q2 = getItemQuantity(pl, CUA_GA);
                            int q3 = getItemQuantity(pl, HONG_MAO);
                            boolean enoughItem = q1 >= 9 && q2 >= 9 && q3 >= 9;
                            boolean enoughGold = pl.inventory.gold >= 1_000_000;

                            StringBuilder sb = new StringBuilder()
                                    .append(ConstFont.BOLD_GREEN).append("Ngươi muốn dâng sính lễ?\n")
                                    .append(formatRequirement("Ngà Voi", q1, 9))
                                    .append(formatRequirement("Cựa Gà", q2, 9))
                                    .append(formatRequirement("Hồng Mao", q3, 9))
                                    .append(ConstFont.BOLD_RED).append("Giá vàng: 1.000.000\n");

                            if (enoughItem && enoughGold) {
                                createOtherMenu(pl, 1, sb.toString(), "Đồng ý", "Từ chối");
                            } else {
                                createOtherMenu(pl, 123, sb.toString(), "Từ chối");
                            }
                        }
                        case 2 -> {
                            int q1 = getItemQuantity(pl, NGA_VOI);
                            int q2 = getItemQuantity(pl, CUA_GA);
                            int q3 = getItemQuantity(pl, HONG_MAO);
                            boolean enoughItem = q1 >= 9 && q2 >= 9 && q3 >= 9;
                            boolean enoughGem = pl.inventory.gem >= 10;

                            StringBuilder sb = new StringBuilder()
                                    .append(ConstFont.BOLD_GREEN).append("Ngươi muốn dâng sính lễ xịn?\n")
                                    .append(formatRequirement("Ngà Voi", q1, 9))
                                    .append(formatRequirement("Cựa Gà", q2, 9))
                                    .append(formatRequirement("Hồng Mao", q3, 9))
                                    .append(ConstFont.BOLD_RED).append("Giá ngọc: 10\n");

                            if (enoughItem && enoughGem) {
                                createOtherMenu(pl, 2, sb.toString(), "Đồng ý", "Từ chối");
                            } else {
                                createOtherMenu(pl, 123, sb.toString(), "Từ chối");
                            }
                        }
                        case 3 -> {
                            int quantity = getItemQuantity(pl, BANH_DAY);
                            StringBuilder sb = new StringBuilder()
                                    .append(ConstFont.BOLD_GREEN).append("Ngươi muốn dâng Bánh Dầy?\n")
                                    .append(formatRequirement("Bánh Dầy", quantity, 1));
                            if (quantity >= 1) {
                                createOtherMenu(pl, 3, sb.toString(), "Đồng ý", "Từ chối");
                            } else {
                                createOtherMenu(pl, 123, sb.toString(), "Từ chối");
                            }
                        }
                        case 4 -> {
                            int quantity = getItemQuantity(pl, BANH_CHUNG);
                            StringBuilder sb = new StringBuilder()
                                    .append(ConstFont.BOLD_GREEN).append("Ngươi muốn dâng Bánh chưng?\n")
                                    .append(formatRequirement("Bánh chưng lang liêu", quantity, 1));
                            if (quantity >= 1) {
                                createOtherMenu(pl, 4, sb.toString(), "Đồng ý", "Từ chối");
                            } else {
                                createOtherMenu(pl, 123, sb.toString(), "Từ chối");
                            }
                        }
                        case 5 -> plantDuaHau(pl);
                    }
                }
                case 100 -> {
                    if (select == 0) {
                        plantDuaHau(pl);
                    }
                }
                case 10 -> {
                    if (select >= 0 && select <= 4) {
                        DoiDuaHau(pl, select);
                    }
                }
                case 1 -> {
                    if (select == 0) {
                        NhanQuaThuong(pl);
                    }
                }
                case 2 -> {
                    if (select == 0) {
                        NhanQuaVip(pl);
                    }
                }
                case 3 -> {
                    if (select == 0) {
                        BanhDay(pl);
                    }
                }
                case 4 -> {
                    if (select == 0) {
                        BanhChung(pl);
                    }
                }
            }
        }
    }

    private void plantDuaHau(Player pl) {
        long now = System.currentTimeMillis();
        long elapsed = now - START_TIME;
        long phaseIndex = elapsed / (60L * 60L * 1000L);
        syncPhase(phaseIndex);
        long phaseStartTime = START_TIME + phaseIndex * (60L * 60L * 1000L);
        if (now - phaseStartTime >= 15 * 60 * 1000) {
            Service.gI().sendThongBao(pl, "Đã hết thời gian trồng dưa hấu của phiên này (15 phút đầu giờ)!");
            return;
        }
        if (pl.DuaHauEgg != null) {
            Service.gI().sendThongBao(pl, "Bạn đã có cây dưa hấu nên không thể trồng thêm.");
            return;
        }
        synchronized (nguoiDaTrong) {
            if (nguoiDaTrong.contains(pl.id)) {
                Service.gI().sendThongBao(pl, "Bạn đã trồng cây trong phiên này rồi!");
                return;
            }
            if (nguoiDaTrong.size() >= SO_LUONG_TOI_DA) {
                Service.gI().sendThongBao(pl, "Phiên này đã đủ " + SO_LUONG_TOI_DA + " người trồng dưa hấu!");
                return;
            }
            DuaHauEgg.createDuaHauEgg(pl);
            if (pl.DuaHauEgg != null) {
                pl.DuaHauEgg.sendDuaHauEgg();
                nguoiDaTrong.add(pl.id);
                Service.gI().sendThongBao(pl, "Bạn đã trồng 1 cây Dưa Hấu!");
            }
        }
    }

    private void NhanQuaThuong(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item ngaVoi = InventoryService.gI().findItemBag(player, NGA_VOI);
            Item cuaGa = InventoryService.gI().findItemBag(player, CUA_GA);
            Item hongMao = InventoryService.gI().findItemBag(player, HONG_MAO);

            if (ngaVoi != null && cuaGa != null && hongMao != null
                    && ngaVoi.quantity >= 9 && cuaGa.quantity >= 9 && hongMao.quantity >= 9
                    && player.inventory.gold >= 1_000_000) {

                Item hopQua = ItemService.gI().createNewItem((short) HOP_QUA_THUONG);
                if (!InventoryService.gI().addItemBag(player, hopQua)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, ngaVoi, 9);
                InventoryService.gI().subQuantityItemsBag(player, cuaGa, 9);
                InventoryService.gI().subQuantityItemsBag(player, hongMao, 9);
                player.inventory.gold -= 1_000_000;
                InventoryService.gI().sendItemBags(player);
                Service.gI().sendMoney(player);

                player.point_sukien += 3;
                server.Manager.isTopSukienChanged = true;

                Service.gI().sendThongBao(player, "Bạn đã nhận được 1 Hộp Quà Thường (+3 điểm Đua Top)!");
            } else {
                Service.gI().sendThongBao(player, "Bạn không đủ nguyên liệu hoặc vàng!");
            }
        }
    }

    private void NhanQuaVip(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item ngaVoi = InventoryService.gI().findItemBag(player, NGA_VOI);
            Item cuaGa = InventoryService.gI().findItemBag(player, CUA_GA);
            Item hongMao = InventoryService.gI().findItemBag(player, HONG_MAO);

            if (ngaVoi != null && cuaGa != null && hongMao != null
                    && ngaVoi.quantity >= 9 && cuaGa.quantity >= 9 && hongMao.quantity >= 9
                    && player.inventory.gem >= 10) {

                Item hopQua = ItemService.gI().createNewItem((short) HOP_QUA_VIP);
                if (!InventoryService.gI().addItemBag(player, hopQua)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, ngaVoi, 9);
                InventoryService.gI().subQuantityItemsBag(player, cuaGa, 9);
                InventoryService.gI().subQuantityItemsBag(player, hongMao, 9);
                player.inventory.gem -= 10;
                InventoryService.gI().sendItemBags(player);
                Service.gI().sendMoney(player);

                player.point_sukien += 8;
                server.Manager.isTopSukienChanged = true;

                Service.gI().sendThongBao(player, "Bạn đã nhận được 1 Hộp Quà VIP (+8 điểm Đua Top)!");
            } else {
                Service.gI().sendThongBao(player, "Bạn không đủ nguyên liệu hoặc ngọc!");
            }
        }
    }

    private void BanhDay(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item banhDay = InventoryService.gI().findItemBag(player, BANH_DAY);
            if (banhDay != null && banhDay.quantity >= 1) {
                int randomItemId = randomBanhDay();
                Item randomItem = ItemService.gI().createNewItem((short) randomItemId);
                if (!InventoryService.gI().addItemBag(player, randomItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, banhDay, 1);
                InventoryService.gI().sendItemBags(player);
                player.point_sukien += 2;
                server.Manager.isTopSukienChanged = true;

                Service.gI().sendThongBao(player, "Bạn đã nhận được một món quà ngẫu nhiên từ Bánh Dầy (+2 điểm Đua Top)!");
            } else {
                Service.gI().sendThongBao(player, "Bạn không đủ Bánh Dầy!");
            }
        }
    }

    private void BanhChung(Player player) {
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item banhChung = InventoryService.gI().findItemBag(player, BANH_CHUNG);
            if (banhChung != null && banhChung.quantity >= 1) {
                int randomItemId = randomBanhChung();
                Item randomItem = ItemService.gI().createNewItem((short) randomItemId);
                if (!InventoryService.gI().addItemBag(player, randomItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, banhChung, 1);
                InventoryService.gI().sendItemBags(player);
                player.point_sukien += 3;
                server.Manager.isTopSukienChanged = true;

                Service.gI().sendThongBao(player, "Bạn đã nhận được một món quà ngẫu nhiên từ Bánh Chưng (+3 điểm Đua Top)!");
            } else {
                Service.gI().sendThongBao(player, "Bạn không đủ Bánh Chưng!");
            }
        }
    }

    private int randomBanhDay() {
        int[] possibleItems = {381, 382, 383, 384, 385, 1635};
        return possibleItems[random.nextInt(possibleItems.length)];
    }

    private int randomBanhChung() {
        int[] possibleItems = {1150, 1151, 1152, 1153, 1635, 1154, 1423, 1438, 1634};
        return possibleItems[random.nextInt(possibleItems.length)];
    }

    private void DoiDuaHau(Player player, int select) {
        int[] gems = {5, 40, 120, 185, 250};
        int[] duahau = {1, 10, 20, 25, 30};
        int[] temNeeded = {1, 2, 3, 4, 5};
        if (select < 0 || select >= gems.length) {
            return;
        }
        synchronized (player.inventory) {
            Item DuaHau = InventoryService.gI().findItemBag(player, DUA_HAU);
            Item tem = InventoryService.gI().findItemBag(player, TEM);

            if (DuaHau != null && tem != null
                    && DuaHau.quantity >= duahau[select]
                    && tem.quantity >= temNeeded[select]) {

                InventoryService.gI().subQuantityItemsBag(player, DuaHau, duahau[select]);
                InventoryService.gI().subQuantityItemsBag(player, tem, temNeeded[select]);
                InventoryService.gI().sendItemBags(player);

                long newGem = (long) player.inventory.gem + gems[select];
                player.inventory.gem = (int) Math.min(Integer.MAX_VALUE, Math.max(0L, newGem));
                int points = duahau[select] * 5;
                player.point_sukien += points;
                server.Manager.isTopSukienChanged = true;
                Service.gI().sendMoney(player);

                Service.gI().sendThongBao(player, "Bạn đã nhận được " + gems[select] + " Ngọc (+" + points + " điểm Đua Top)!");
            } else {
                Service.gI().sendThongBao(player, "Bạn không đủ nguyên liệu để đổi Ngọc!");
            }
        }
    }

    private static int getItemQuantity(Player player, int itemId) {
        Item item = InventoryService.gI().findItemBag(player, itemId);
        return item != null ? item.quantity : 0;
    }

    private static String formatRequirement(String itemName, int currentQuantity, int requiredQuantity) {
        String color = currentQuantity >= requiredQuantity ? ConstFont.BOLD_BLUE : ConstFont.BOLD_RED;
        return String.format("%s%s %d/%d\n", color, itemName, currentQuantity, requiredQuantity);
    }
}
