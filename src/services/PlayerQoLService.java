package services;

import boss.Boss;
import boss.Boss_Manager.BossManager;
import consts.BossStatus;
import consts.ConstPlayer;
import item.Item;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import map.service.ChangeMapService;
import map.service.MapService;
import player.Player;
import player.SetClothes;
import services_dungeon.ClanWarService;
import services_dungeon.EndlessTowerService;
import services_func.TransactionService;

/**
 * Dịch vụ tiện ích chat QoL cho người chơi (100% tương thích client hiện tại).
 */
public class PlayerQoLService {

    private static final long UNSTUCK_COOLDOWN_MS = 60_000L;
    private static final int MAX_BOSS_LINES = 25;
    private static final int MAX_COOLDOWN_ENTRIES = 4096;

    private static final String[] AURA_NAMES = {
        "Bản Năng Vô Cực",
        "Bản Năng Hủy Diệt",
        "Siêu Xayda Thần Long",
        "Thần Kiếm Băng Giá",
        "Phượng Hoàng Lửa",
        "Lôi Thần Hắc Ám",
        "Long Hồn Ngọc Lục Bảo",
        "Thiên Sứ Thánh Quang",
        "Huyết Ma Chiến Thần",
        "Tinh Tú Vũ Trụ"
    };

    private static PlayerQoLService instance;

    private final Map<Long, Long> unstuckCooldowns = new ConcurrentHashMap<>();

    public static PlayerQoLService gI() {
        if (instance == null) {
            instance = new PlayerQoLService();
        }
        return instance;
    }

    public boolean handleChat(Player player, String rawText) {
        if (player == null || rawText == null) {
            return false;
        }
        String text = rawText.trim().toLowerCase();
        if (text.isEmpty()) {
            return false;
        }
        return switch (text) {
            case "checkset", "set", "kích hoạt", "kich hoat", "skh" -> {
                handleCheckSet(player);
                yield true;
            }
            case "bosstime", "bosslist", "sanboss" -> {
                handleBossTime(player);
                yield true;
            }
            case "unstuck", "ketmap", "kẹt map", "gohome" -> {
                handleUnstuck(player);
                yield true;
            }
            case "helpme", "lenh" -> {
                handleHelpMe(player);
                yield true;
            }
            default -> false;
        };
    }

    private void handleCheckSet(Player player) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== KIỂM TRA SET / SKH & HÀO QUANG ===\n");

        // 0. Trạng thái ưu tiên / ghi đè hào quang
        boolean hideAura = player.hideEquipAura;
        boolean surgeActive = player.combatSurgeActive;
        int customOverride = player.customAuraOverrideId;
        if (hideAura) {
            sb.append("- Trạng thái: Đang ẨN hào quang (gõ 'aura auto' để bật lại)\n");
        } else if (surgeActive) {
            sb.append("- Trạng thái: Huyết Chiến đang hoạt động → ").append(formatAuraBundle(293)).append(" [ƯU TIÊN]\n");
        } else if (customOverride > 0) {
            sb.append("- Trạng thái: Đang dùng hào quang tùy chọn → ").append(formatAuraBundle(customOverride)).append(" [ƯU TIÊN]\n");
        }
        boolean overridden = hideAura || surgeActive || customOverride > 0;

        // 1. Cải Trang VIP (slot 5)
        Item ct = null;
        if (player.inventory != null && player.inventory.itemsBody != null && player.inventory.itemsBody.size() > 5) {
            Item slot5 = player.inventory.itemsBody.get(5);
            if (slot5 != null && slot5.isNotNullItem() && slot5.template != null) {
                ct = slot5;
            }
        }
        int ctAuraId = ct != null ? resolveCostumeAuraId(ct.template.id) : -1;
        if (ctAuraId > 0) {
            String ctTag = overridden ? " [BỊ GHI ĐÈ]" : " [ƯU TIÊN]";
            sb.append("- Cải Trang VIP: ").append(ct.template.name)
                    .append("\n  → ").append(formatAuraBundle(ctAuraId)).append(ctTag).append('\n');
        } else {
            sb.append("- Cải Trang VIP: Không có hào quang riêng\n");
        }

        // 2. Tiến độ các Full Set / SKH (5/5) — theo đúng thứ tự ưu tiên của Service.resolveEquipmentAuraId
        int plus10Count = countBodySetItems(player, ITEM_CHECK_PLUS10);
        int thienSuCount = countBodySetItems(player, ITEM_CHECK_THIEN_SU);
        int huyDietCount = countBodySetItems(player, ITEM_CHECK_HUY_DIET);
        int thanLinhCount = countBodySetItems(player, ITEM_CHECK_THAN_LINH);

        SetClothes sc = player.setClothes;
        List<String> setLines = new ArrayList<>();
        boolean[] setWinnerClaimed = {overridden || ctAuraId > 0};
        String shadowReason = hideAura ? "ĐANG ẨN" : "BỊ GHI ĐÈ";
        appendSetLine(setLines, "Thần Hủy Diệt", sc != null ? sc.thanHuyDiet : 0, 286, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Set +10", plus10Count, 294, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Thiên Sứ", thienSuCount, 292, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Hủy Diệt", huyDietCount, 290, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Thần Vũ Trụ Kaio", sc != null ? sc.thanVuTruKaio : 0, 285, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Thần Linh", thanLinhCount, 289, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Songoku", sc != null ? sc.songoku : 0, 287, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Kaioken", sc != null ? sc.kaioken : 0, 287, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Kirin", sc != null ? sc.kirin : 0, 287, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "TXH", sc != null ? sc.thienXinHang : 0, 287, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Ốc Tiêu", sc != null ? sc.ocTieu : 0, 291, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Picolo", sc != null ? sc.picolo : 0, 291, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Daimao", sc != null ? sc.pikkoroDaimao : 0, 291, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Nail", sc != null ? sc.nail : 0, 291, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Cadic", sc != null ? sc.cadic : 0, 288, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "CadicM", sc != null ? sc.cadicM : 0, 288, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Kakarot", sc != null ? sc.kakarot : 0, 293, setWinnerClaimed, shadowReason);
        appendSetLine(setLines, "Nappa", sc != null ? sc.nappa : 0, 293, setWinnerClaimed, shadowReason);

        sb.append("\n[Tiến độ Full Set / SKH]\n");
        if (setLines.isEmpty()) {
            sb.append("- Chưa có món thuộc bộ Set / SKH nào.\n");
        } else {
            for (String line : setLines) {
                sb.append(line).append('\n');
            }
        }

        sb.append("\nMẹo: Ghé Santa → Tủ Hào Quang để xem, phối & lưu vĩnh viễn!");
        Service.gI().sendThongBaoOK(player, sb.toString());
    }

    private void handleBossTime(Player player) {
        BossManager bm = BossManager.gI();
        List<Boss> list = bm != null ? bm.getBosses() : null;
        boolean isAdmin = player.isAdmin();

        StringBuilder sb = new StringBuilder();
        sb.append("=== BOSS THẾ GIỚI / EXPANSION ===\n");

        if (list == null || list.isEmpty()) {
            sb.append("Hiện chưa có Boss nào đang sống.");
            Service.gI().sendThongBaoOK(player, sb.toString());
            return;
        }

        int shown = 0;
        int extra = 0;
        for (Boss boss : list) {
            if (boss == null || boss.isDie() || boss.zone == null || boss.zone.map == null) {
                continue;
            }
            if (boss.bossStatus == BossStatus.REST
                    || boss.bossStatus == BossStatus.RESPAWN
                    || boss.bossStatus == BossStatus.DIE
                    || boss.bossStatus == BossStatus.LEAVE_MAP) {
                continue;
            }
            int mapId = boss.zone.map.mapId;
            if (isRestrictedMap(mapId)) {
                continue;
            }
            String bossName = boss.name;
            if ((bossName == null || bossName.isBlank()) && boss.data != null && boss.data.length > 0 && boss.data[0] != null) {
                bossName = boss.data[0].getName();
            }
            if (bossName == null || bossName.isBlank()) {
                continue;
            }
            if (shown < MAX_BOSS_LINES) {
                sb.append("- ").append(bossName).append(" | ").append(boss.zone.map.mapName);
                if (isAdmin) {
                    sb.append(" (Khu ").append(boss.zone.zoneId).append(')');
                }
                sb.append('\n');
                shown++;
            } else {
                extra++;
            }
        }

        if (shown == 0) {
            sb.append("Hiện chưa có Boss Thế Giới / Expansion nào đang sống.");
        } else if (extra > 0) {
            sb.append("... và ").append(extra).append(" boss khác đang sống.");
        }
        Service.gI().sendThongBaoOK(player, sb.toString().trim());
    }

    private void handleUnstuck(Player player) {
        if (player.isDie()) {
            Service.gI().sendThongBao(player, "Bạn đang tử vong, không thể dùng lệnh thoát kẹt.");
            return;
        }
        if (TransactionService.gI().check(player)) {
            Service.gI().sendThongBao(player, "Bạn đang giao dịch, vui lòng hoàn tất hoặc hủy giao dịch trước.");
            return;
        }
        if (player.pvp != null
                || player.typePk == ConstPlayer.PK_PVP
                || player.typePk == ConstPlayer.PK_PVP_2
                || player.typePk == ConstPlayer.PK_ALL) {
            Service.gI().sendThongBao(player, "Không thể thoát kẹt khi đang PvP / PK.");
            return;
        }
        if (player.idNRNM != -1 || (player.idMark != null && player.idMark.isHoldBlackBall())) {
            Service.gI().sendThongBao(player, "Không thể thoát kẹt khi đang giữ Ngọc Rồng.");
            return;
        }
        if (player.cFlag != 0) {
            Service.gI().sendThongBao(player, "Không thể thoát kẹt khi đang bật cờ PK.");
            return;
        }
        if (player.effectSkill != null && (player.effectSkill.isMabuHold
                || player.effectSkill.useTroi
                || player.effectSkill.anTroi
                || player.effectSkill.isBlindDCTT
                || player.effectSkill.isStone
                || player.effectSkill.isSocola
                || player.effectSkill.isThoiMien
                || player.effectSkill.isStun)) {
            Service.gI().sendThongBao(player, "Không thể thoát kẹt khi đang bị khống chế.");
            return;
        }
        if (player.zone != null && player.zone.map != null && isRestrictedMap(player.zone.map.mapId)) {
            Service.gI().sendThongBao(player, "Không thể dùng lệnh thoát kẹt trong phó bản / đấu trường / sự kiện PvP.");
            return;
        }

        long now = System.currentTimeMillis();
        if (unstuckCooldowns.size() > MAX_COOLDOWN_ENTRIES) {
            unstuckCooldowns.entrySet().removeIf(e -> now - e.getValue() >= UNSTUCK_COOLDOWN_MS);
        }
        Long lastUse = unstuckCooldowns.get(player.id);
        if (lastUse != null && now - lastUse < UNSTUCK_COOLDOWN_MS) {
            long waitSec = Math.max(1L, (UNSTUCK_COOLDOWN_MS - (now - lastUse) + 999L) / 1000L);
            Service.gI().sendThongBao(player, "Vui lòng chờ " + waitSec + " giây nữa trước khi dùng lại unstuck.");
            return;
        }
        unstuckCooldowns.put(player.id, now);

        int homeMapId;
        String villageName;
        switch (player.gender) {
            case 1 -> {
                homeMapId = 7;
                villageName = "Làng Mori";
            }
            case 2 -> {
                homeMapId = 14;
                villageName = "Làng Kakarot";
            }
            default -> {
                homeMapId = 0;
                villageName = "Làng Aru";
            }
        }
        int savedHp = player.nPoint != null ? player.nPoint.hp : 0;
        int savedMp = player.nPoint != null ? player.nPoint.mp : 0;
        ChangeMapService.gI().changeMapInYard(player, homeMapId, -1, -1);
        if (player.nPoint != null && savedHp > 0) {
            boolean restored = false;
            if (player.nPoint.hp > savedHp) {
                player.nPoint.hp = Math.min(savedHp, player.nPoint.hpMax);
                restored = true;
            }
            if (player.nPoint.mp > savedMp) {
                player.nPoint.mp = Math.min(savedMp, player.nPoint.mpMax);
                restored = true;
            }
            if (restored) {
                PlayerService.gI().sendInfoHpMp(player);
            }
        }
        Service.gI().sendThongBao(player, "Đã đưa bạn về " + villageName + " an toàn!");
    }

    private boolean isRestrictedMap(int mapId) {
        return MapService.gI().isMapPhoBan(mapId)
                || MapService.gI().isMapBlackBallWar(mapId)
                || MapService.gI().isMapMaBu(mapId)
                || MapService.gI().isMapMabu2H(mapId)
                || MapService.gI().isMapBossFinal(mapId)
                || MapService.gI().isMapSieuThanhThuy(mapId)
                || MapService.gI().isMapNgucTu(mapId)
                || MapService.gI().isMapOffline(mapId)
                || MapService.gI().isMapYardart(mapId)
                || MapService.gI().isMapCadic(mapId)
                || MapService.gI().isMapHuyDiet(mapId)
                || mapId == EndlessTowerService.MAP_BOSS
                || SeasonalPvpService.isSeasonalPvpMap(mapId)
                || ClanWarService.isClanWarMap(mapId)
                || mapId == 112
                || mapId == 113
                || mapId == 129;
    }

    private void handleHelpMe(Player player) {
        Service.gI().sendThongBaoOK(player,
                "=== LỆNH TIỆN ÍCH NGƯỜI CHƠI ===\n"
                + "• checkset (set, skh, kích hoạt): Kiểm tra tiến độ Full Set / SKH & hào quang\n"
                + "• bosstime (bosslist, sanboss): Xem Boss Thế Giới / Expansion đang sống\n"
                + "• unstuck (ketmap, kẹt map, gohome): Thoát kẹt về làng (hồi chiêu 60s)\n"
                + "• aura 285..294: Bật nhanh hào quang 3 lớp\n"
                + "• aura mix <vòng> <sau> <trước>: Tự phối hào quang 3 lớp\n"
                + "• aura auto | aura off: Tự động theo đồ / tắt hào quang\n"
                + "• aura pet on|off: Đồng bộ hào quang sang đệ tử\n"
                + "• aura combat on|off: Bật hào quang Huyết Chiến (<30% HP)\n"
                + "• helpme / lenh: Mở bảng hướng dẫn này");
    }

    private static final int ITEM_CHECK_PLUS10 = 1;
    private static final int ITEM_CHECK_THIEN_SU = 2;
    private static final int ITEM_CHECK_HUY_DIET = 3;
    private static final int ITEM_CHECK_THAN_LINH = 4;

    private int countBodySetItems(Player player, int checkType) {
        if (player.inventory == null || player.inventory.itemsBody == null) {
            return 0;
        }
        int count = 0;
        int limit = Math.min(5, player.inventory.itemsBody.size());
        for (int i = 0; i < limit; i++) {
            Item item = player.inventory.itemsBody.get(i);
            if (item == null || !item.isNotNullItem() || item.template == null) {
                continue;
            }
            int id = item.template.id;
            switch (checkType) {
                case ITEM_CHECK_PLUS10 -> {
                    if (item.template.type >= 0 && item.template.type <= 4 && item.itemOptions != null) {
                        for (Item.ItemOption io : item.itemOptions) {
                            if (io != null && io.optionTemplate != null && io.optionTemplate.id == 72 && io.param >= 10) {
                                count++;
                                break;
                            }
                        }
                    }
                }
                case ITEM_CHECK_THIEN_SU -> {
                    if (id >= 1048 && id <= 1062) {
                        count++;
                    }
                }
                case ITEM_CHECK_HUY_DIET -> {
                    if (id >= 650 && id <= 662) {
                        count++;
                    }
                }
                case ITEM_CHECK_THAN_LINH -> {
                    if (id >= 555 && id <= 567) {
                        count++;
                    }
                }
                default -> {
                }
            }
        }
        return count;
    }

    private void appendSetLine(List<String> out, String label, int count, int auraBackId,
            boolean[] winnerClaimed, String shadowReason) {
        if (count <= 0) {
            return;
        }
        int displayCount = Math.min(5, count);
        String auraText = formatAuraBundle(auraBackId);
        if (count >= 5) {
            if (!winnerClaimed[0]) {
                winnerClaimed[0] = true;
                out.add("- " + label + ": " + displayCount + "/5 [MỞ] → " + auraText);
            } else {
                out.add("- " + label + ": " + displayCount + "/5 [ĐỦ - " + shadowReason + "] → " + auraText);
            }
        } else {
            out.add("- " + label + ": " + displayCount + "/5 (5/5 → " + auraText + ")");
        }
    }

    private String formatAuraBundle(int backId) {
        String name = (backId >= 285 && backId <= 294) ? AURA_NAMES[backId - 285] : ("#" + backId);
        return "#" + backId + " " + name + " (vòng #" + (backId + 20) + " / trước #" + (backId + 10) + ")";
    }

    private int resolveCostumeAuraId(int templateId) {
        return switch (templateId) {
            case 1878, 1885 -> 285;
            case 1879, 1886, 1894 -> 286;
            case 1875, 1876, 1882, 1883, 1890, 1891 -> 287;
            case 1877, 1884, 1893 -> 288;
            case 1892 -> 289;
            case 1881, 1889, 1991 -> 290;
            case 1871, 1872, 1873 -> 291;
            case 1888, 1990 -> 292;
            case 1874 -> 293;
            case 1880, 1887 -> 294;
            default -> -1;
        };
    }
}
