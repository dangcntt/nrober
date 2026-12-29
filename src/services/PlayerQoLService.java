package services;

import boss.Boss;
import boss.Boss_Manager.BossManager;
import consts.BossStatus;
import consts.ConstPlayer;
import event.EventManager;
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
import task.SubTaskMain;
import task.TaskMain;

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
            case "huongdan", "lotrinh", "lo trinh", "guide", "tanthu" -> {
                handleHuongDan(player);
                yield true;
            }
            case "dapdo", "phale", "cuonghoa", "giap6" -> {
                handleDapDo(player);
                yield true;
            }
            case "bongtai", "porata", "bt4", "bt5" -> {
                handleBongTai(player);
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

    private void handleHuongDan(Player player) {
        StringBuilder sb = new StringBuilder();
        sb.append("=== LỘ TRÌNH & HƯỚNG DẪN TÂN THỦ ===\n");

        TaskMain tm = player.playerTask != null ? player.playerTask.taskMain : null;
        if (tm != null) {
            String taskName = (tm.name != null && !tm.name.isBlank()) ? tm.name : ("NV #" + tm.id);
            sb.append("• NV hiện tại: #").append(tm.id).append(" — ").append(taskName).append('\n');
            if (tm.subTasks != null && tm.index >= 0 && tm.index < tm.subTasks.size()) {
                SubTaskMain stm = tm.subTasks.get(tm.index);
                if (stm != null && stm.name != null && !stm.name.isBlank()) {
                    sb.append("  -> Bước ").append(tm.index + 1).append('/').append(tm.subTasks.size())
                            .append(": ").append(stm.name);
                    if (stm.maxCount > 0) {
                        sb.append(" (").append(stm.count).append('/').append(stm.maxCount).append(')');
                    }
                    sb.append('\n');
                }
            }
        } else {
            sb.append("• NV hiện tại: Chưa tải dữ liệu nhiệm vụ.\n");
        }

        sb.append("\n[5 chặng phát triển]\n")
                .append("1. NV 0–12 (Tân thủ): Làm quen làng, đậu thần, bái sư Quy Lão/Guru/Vua Vegeta (mốc 600K SM).\n")
                .append("2. NV 13–20 (Bang & Fide): Vào Bang (NV13) → Heo/Bulon → Kuku/MĐĐ/Rambo → Tiểu đội sát thủ (600M SM).\n")
                .append("3. NV 21–28 (Tương Lai): Fide (2B SM) → Android/Cell → Siêu Bọ Hung → Mabư (10 con/mốc).\n")
                .append("4. NV 29–35 (Endgame): Cold/Cooler (20B) → Black Goku (30B) → Broly/Baby/Ngục Tù → Dark King Fu (110B).\n")
                .append("5. Sau NV ").append(EventManager.MAX_ACTIVE_MAIN_TASK)
                .append(": Săn Boss TG/Super, Tháp Vô Tận, Set HD/SKH, Porata & Giáp 6.\n");

        sb.append("\n[Mẹo nhanh]\n")
                .append("• Ông Gohan (nhà TĐ): GiftCode, Hỗ trợ NV 18→19, Mở Thành Viên (từ NV 21 / Fide c3).\n")
                .append("• Bò Mộng (map 47/84): 10 NV phụ/ngày (Dễ→Địa ngục 500K vàng + Bí ngô).\n")
                .append("• Dr. Drief (map 153): 5 NV bang/ngày (+10–50 capsule bang).\n")
                .append("• Tân Thủ 7 Ngày: Nhận đủ cả Điểm danh & Milestone D1–D7 (0 TV, đồ khóa).\n")
                .append("\nXem tiếp: gõ 'dapdo' | 'bongtai' | 'checkset' | 'bosstime' | 'unstuck'.");

        Service.gI().sendThongBaoOK(player, sb.toString());
    }

    private void handleDapDo(Player player) {
        String up10State = EventManager.FEATURE_UPGRADE_PLUS_10 ? "ĐANG MỞ" : "TẠM ĐÓNG";
        String dtsState = EventManager.FEATURE_DAI_THIEN_SU ? "ĐANG MỞ" : "TẠM ĐÓNG";
        String pityState = EventManager.FEATURE_CRAFTING_2_0 ? "BẬT" : "TẮT";

        String sb = "=== CẨM NANG ĐẬP ĐỒ & CƯỜNG HÓA ===\n"
                + "• Pha Lê Hóa 1–9 sao (Bà Hạt Mít map 5):\n"
                + "  Tỉ lệ: 50 / 20 / 10 / 5 / 1 / 0.7 / 0.5 / 0.1 / 0.1% (sao 0→8).\n"
                + "  Vàng: 5M→300M | Ngọc: 1→9 | Ép sao: 10 ngọc/lỗ (100%).\n"
                + "• Cường hóa lỗ 8–9:\n"
                + "  1 Hematite (#1423) + 1 Dùi đục (#1438) + 500M vàng — 50% thật cả lỗ 8 & 9.\n"
                + "• Nâng cấp +0→+10 (Hard Pity: " + pityState + " | +10: " + up10State + "):\n"
                + "  Gốc: 80/50/20/10/7/5/3/2/1.5/1% (+2/+4/+6 không ĐBV rớt -1 cấp).\n"
                + "  Hard Pity: +6→7: 45 | +7→8: 65 | +8→9: 90 (bắt buộc 1 ĐBV #987)\n"
                + "  +9→10: 120 (5 Đá +10 #1960 + 2 ĐBV #987, 500M vàng).\n"
                + "• SKH 5/5 & Chuyển Hóa:\n"
                + "  25 Mảnh HD (#1909) → 1 Rương Chọn SKH (#1910); Pity 12% (soft 11, hard 15).\n"
                + "  Chuyển hóa sang Thần Linh (>=+4): 2B vàng hoặc 5.000 ngọc (xóa SKH & opt 228).\n"
                + "• Thiên Sứ / Đại Thiên Sứ (Whis | ĐTS: " + dtsState + "):\n"
                + "  TS: 1 CT Vip + 999 Mảnh TS + Đá NC + Đá MM + 10M vàng (90%+).\n"
                + "  ĐTS: 1 đồ TS + 999 Mảnh ĐTS (#1955–1959) + 10 TV (100%, +15% gốc, khóa).\n"
                + "• Giáp Cấp 5 → Cấp 6 (Bulma TL):\n"
                + "  3× Giáp C5 (#1869, +50%) + 10.000 ngọc → 50% lên Giáp C6 (#1904).\n"
                + "  Cất túi: +60% SĐ | Mặc luyện: giảm 60% ST. Xịt mất cả 3 giáp + 10K ngọc!";

        Service.gI().sendThongBaoOK(player, sb);
    }

    private void handleBongTai(Player player) {
        int highestTier = 0;
        String foundAt = "";
        boolean has1 = false, has2 = false, has3 = false, has4 = false, has5 = false;

        if (player.inventory != null) {
            if (hasItemInList(player.inventory.itemsBody, 1933)) {
                has5 = true;
                highestTier = 5;
                foundAt = "đang mặc";
            } else if (hasItemInList(player.inventory.itemsBag, 1933)) {
                has5 = true;
                highestTier = 5;
                foundAt = "trong túi";
            }
            if (hasItemInList(player.inventory.itemsBody, 1930)) {
                has4 = true;
                if (highestTier < 4) {
                    highestTier = 4;
                    foundAt = "đang mặc";
                }
            } else if (hasItemInList(player.inventory.itemsBag, 1930)) {
                has4 = true;
                if (highestTier < 4) {
                    highestTier = 4;
                    foundAt = "trong túi";
                }
            }
            if (hasItemInList(player.inventory.itemsBody, 1819)) {
                has3 = true;
                if (highestTier < 3) {
                    highestTier = 3;
                    foundAt = "đang mặc";
                }
            } else if (hasItemInList(player.inventory.itemsBag, 1819)) {
                has3 = true;
                if (highestTier < 3) {
                    highestTier = 3;
                    foundAt = "trong túi";
                }
            }
            if (hasItemInList(player.inventory.itemsBody, 921)) {
                has2 = true;
                if (highestTier < 2) {
                    highestTier = 2;
                    foundAt = "đang mặc";
                }
            } else if (hasItemInList(player.inventory.itemsBag, 921)) {
                has2 = true;
                if (highestTier < 2) {
                    highestTier = 2;
                    foundAt = "trong túi";
                }
            }
            if (hasItemInList(player.inventory.itemsBody, 454)) {
                has1 = true;
                if (highestTier < 1) {
                    highestTier = 1;
                    foundAt = "đang mặc";
                }
            } else if (hasItemInList(player.inventory.itemsBag, 454)) {
                has1 = true;
                if (highestTier < 1) {
                    highestTier = 1;
                    foundAt = "trong túi";
                }
            }
        }

        int m933 = getBagParamSafe(player, 31, 933);
        int m1820 = getBagParamSafe(player, 31, 1820);
        int m1931 = getBagParamSafe(player, 31, 1931);
        int m1934 = getBagParamSafe(player, 31, 1934);
        int hon934 = getBagParamSafe(player, 31, 934);
        int da935 = countBagItemSafe(player, 935);
        int khoa1932 = countBagItemSafe(player, 1932);
        int khoa1935 = countBagItemSafe(player, 1935);
        String bt4State = EventManager.FEATURE_BT4 ? "ĐANG MỞ" : "TẠM ĐÓNG";
        String bt5State = EventManager.FEATURE_BT5 ? "ĐANG MỞ" : "TẠM ĐÓNG";

        StringBuilder sb = new StringBuilder();
        sb.append("=== CẨM NANG BÔNG TAI PORATA (BT1 → BT5) ===\n");
        if (highestTier == 0) {
            sb.append("• Đang sở hữu: Chưa thấy BT1–BT5 trong túi/đang mặc.\n");
        } else {
            int highestId = switch (highestTier) {
                case 5 -> 1933;
                case 4 -> 1930;
                case 3 -> 1819;
                case 2 -> 921;
                default -> 454;
            };
            sb.append("• Cao nhất: BT").append(highestTier).append(" (#").append(highestId)
                    .append(", ").append(foundAt).append(")\n");
            List<String> owned = new ArrayList<>();
            if (has1) owned.add("BT1");
            if (has2) owned.add("BT2");
            if (has3) owned.add("BT3");
            if (has4) owned.add("BT4");
            if (has5) owned.add("BT5");
            if (owned.size() > 1) {
                sb.append("  (Đang giữ: ").append(String.join(", ", owned)).append(")\n");
            }
        }
        sb.append("• Nguyên liệu túi: Hồn#934=").append(hon934)
                .append(" | ĐáXL#935=").append(da935)
                .append(" | KhóaBT4#1932=").append(khoa1932)
                .append(" | KhóaBT5#1935=").append(khoa1935).append('\n');

        sb.append("\n[Bước tiếp theo]\n");
        switch (highestTier) {
            case 0 -> sb.append("→ Kiếm Bông tai Porata cấp 1 (#454) trước (cũng có bản 7 ngày ở Mốc D3 10M SM).\n");
            case 1 -> sb.append("→ BT1→BT2: 9.999 Mảnh #933 (có ").append(m933)
                    .append(") + 200M vàng + 1.000 ngọc | 50% (xịt -99 mảnh).\n");
            case 2 -> sb.append("→ Mở CS BT2: 200 Hồn #934 + 1 Đá #935 + 1.000 ngọc | 45% (1 dòng 5–15%).\n")
                    .append("→ BT2→BT3: 20.000 Mảnh #1820 (có ").append(m1820)
                    .append(") + 200M vàng + 1.000 ngọc | 50% (xịt -200 mảnh).\n");
            case 3 -> sb.append("→ Mở CS BT3: 99 Hồn #934 + 1 Đá #935 + 1.000 ngọc | 30% (2 dòng 5–15%).\n")
                    .append("→ BT3→BT4 [").append(bt4State).append("]: 30.000 Mảnh #1931 (có ").append(m1931)
                    .append(") + 500M vàng + 2.000 ngọc | 40% (xịt -300 mảnh).\n");
            case 4 -> sb.append("→ Mở CS BT4 [").append(bt4State)
                    .append("]: 99 Hồn #934 + 2 Đá #935 + 2.000 ngọc | 35% (2–3 dòng 8–18%, tùy chọn Khóa #1932).\n")
                    .append("→ BT4→BT5 [").append(bt5State).append("]: 40.000 Mảnh #1934 (có ").append(m1934)
                    .append(") + 1B vàng + 3.000 ngọc | 30%.\n");
            default -> sb.append("→ Đã đạt BT5 Bạch Kim Thánh Quang (#1933)! Mở/tẩy CS BT5 [").append(bt5State)
                    .append("]: 99 Hồn #934 + 3 Đá #935 + 3.000 ngọc | 30%.\n")
                    .append("  3–4 dòng 10–22%. Gắn Khóa BT5 (#1935): khóa TOP 2 dòng ưu tiên & giữ đủ số dòng!\n");
        }

        sb.append("\n[Tóm tắt đầy đủ]\n")
                .append("• BT1→BT2: 9.999 #933 + 200M + 1K ngọc (50%) | CS BT2: 200 Hồn + 1 Đá (45%)\n")
                .append("• BT2→BT3: 20.000 #1820 + 200M + 1K ngọc (50%) | CS BT3: 99 Hồn + 1 Đá (30%)\n")
                .append("• BT3→BT4 [").append(bt4State).append("]: 30.000 #1931 + 500M + 2K ngọc (40%) | CS BT4: 99 Hồn + 2 Đá + 2K ngọc (35%, Khóa #1932)\n")
                .append("• BT4→BT5 [").append(bt5State).append("]: 40.000 #1934 + 1B + 3K ngọc (30%) | CS BT5: 99 Hồn + 3 Đá + 3K ngọc (30%, Khóa 2 dòng #1935)\n")
                .append("• Hợp thể đệ: Uub/Beer/Jiren +45% HP/KI +35% SĐ | Black +25% HP/KI +20% SĐ.");

        Service.gI().sendThongBaoOK(player, sb.toString());
    }

    private boolean hasItemInList(List<Item> items, int templateId) {
        if (items == null) {
            return false;
        }
        for (Item item : items) {
            if (item != null && item.isNotNullItem() && item.quantity > 0 && item.template != null && item.template.id == templateId) {
                return true;
            }
        }
        return false;
    }

    private int getBagParamSafe(Player player, int optionId, int itemId) {
        if (player.inventory == null || player.inventory.itemsBag == null) {
            return 0;
        }
        for (Item it : player.inventory.itemsBag) {
            if (it != null && it.isNotNullItem() && it.template != null && it.template.id == itemId && it.itemOptions != null) {
                for (Item.ItemOption io : it.itemOptions) {
                    if (io != null && io.optionTemplate != null && io.optionTemplate.id == optionId) {
                        return io.param;
                    }
                }
            }
        }
        return 0;
    }

    private int countBagItemSafe(Player player, int itemId) {
        if (player.inventory == null || player.inventory.itemsBag == null) {
            return 0;
        }
        int total = 0;
        for (Item it : player.inventory.itemsBag) {
            if (it != null && it.isNotNullItem() && it.template != null && it.template.id == itemId) {
                total += Math.max(0, it.quantity);
            }
        }
        return total;
    }

    private void handleHelpMe(Player player) {
        Service.gI().sendThongBaoOK(player,
                "=== LỆNH TIỆN ÍCH NGƯỜI CHƠI ===\n"
                + "• huongdan (lotrinh, lo trinh, guide, tanthu): Lộ trình NV chính & mẹo tân thủ\n"
                + "• dapdo (phale, cuonghoa, giap6): Cẩm nang PLH, lỗ 8–9, +10, SKH, TS/ĐTS, Giáp 6\n"
                + "• bongtai (porata, bt4): Kiểm tra Porata & công thức lên BT2/BT3/BT4\n"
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
