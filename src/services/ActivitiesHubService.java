package services;

import database.RewardInboxDAO;
import item.Item;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import map.service.ChangeMapService;
import map.service.NpcService;
import player.Player;
import player_system.Template.ItemTemplate;
import server.ServerManager;
import services_dungeon.ClanWarService;
import services_dungeon.EndlessTowerService;
import services_dungeon.GuildBossService;
import services_dungeon.WorldBossCoopService;
import services_func.Input;
import utils.Util;

/**
 * Trung tâm menu NPC tương tác cho toàn bộ các hoạt động trong bài #131 (Sprint 6–9).
 * Dùng dải Menu ID riêng 9600..9649 qua NpcService.createMenuConMeo để không xê dịch
 * bất kỳ chỉ số menu cũ nào của Santa, Bà Hạt Mít hay Quy Lão Kame (an toàn cho Xmap FE).
 */
public final class ActivitiesHubService {

    public static final int MENU_MAIN_HUB = 9600;

    public static final int MENU_GIFTS_RETENTION = 9610;
    public static final int MENU_NEWBIE_7DAY = 9611;
    public static final int MENU_COMEBACK_VIP = 9612;

    public static final int MENU_BP_MARKET = 9615;
    public static final int MENU_BATTLE_PASS = 9616;
    public static final int MENU_BLACK_MARKET = 9617;

    public static final int MENU_DUNGEONS_BOSS = 9620;
    public static final int MENU_TOWER = 9621;
    public static final int MENU_CLAN_WAR = 9622;
    public static final int MENU_GUILD_BOSS = 9623;
    public static final int MENU_WORLD_BOSS = 9624;

    public static final int MENU_ARENA_FUN = 9625;
    public static final int MENU_TRIVIA = 9626;

    public static final int MENU_ENDGAME = 9630;
    public static final int MENU_ASCENSION = 9631;
    public static final int MENU_CODEX = 9632;
    public static final int MENU_PET2 = 9633;

    public static final int MENU_CRAFT_SKH = 9635;
    public static final int MENU_KAME_ACTIVITIES = 9640;
    public static final int MENU_ASC_WAR = 9641;
    public static final int MENU_ASC_DEF = 9642;
    public static final int MENU_ASC_ECO = 9643;
    public static final int MENU_TRIVIA_EXCHANGE = 9644;
    public static final int MENU_SELECT_SKH_1910 = 9645;
    public static final int MENU_MENTOR = 9646;
    public static final int MENU_SKH_FULL_TD = 9647;
    public static final int MENU_SKH_FULL_NM = 9648;
    public static final int MENU_SKH_FULL_XD = 9649;
    public static final int MENU_SKH_TL_MAX_TD = 9650;
    public static final int MENU_SKH_TL_MAX_NM = 9651;
    public static final int MENU_SKH_TL_MAX_XD = 9652;

    private static volatile ActivitiesHubService instance;

    public static ActivitiesHubService gI() {
        ActivitiesHubService local = instance;
        if (local == null) {
            synchronized (ActivitiesHubService.class) {
                local = instance;
                if (local == null) {
                    local = new ActivitiesHubService();
                    instance = local;
                }
            }
        }
        return local;
    }

    private ActivitiesHubService() {
    }

    // =========================================================================
    // CÁC ĐIỂM VÀO TỪ NPC (Santa, Bà Hạt Mít, Quy Lão Kame)
    // =========================================================================

    private static boolean isBlockedByAdminLock(Player player) {
        return event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY && !player.isAdmin();
    }

    public void openMainHub(Player player) {
        if (!isRealPlayer(player)) {
            return;
        }
        if (isBlockedByAdminLock(player)) {
            Service.gI().sendThongBao(player, "Tính năng mới đang được Admin kiểm tra, sẽ mở sớm!");
            return;
        }
        int pending = getPendingInboxCount(player);
        String msg = "|2|TRUNG TÂM HOẠT ĐỘNG & QUÀ MỚI\n"
                + "|0|Hộp thư đang chờ: " + pending + " phần quà.\n"
                + "Chọn mục anh/chị muốn tham gia:";
        NpcService.gI().createMenuConMeo(player, MENU_MAIN_HUB, -1, msg,
                "Hộp Thư &\nQuà Mỗi Ngày",
                "Hộ Chiếu &\nChợ Đen",
                "Phó Bản &\nBoss Mới",
                "Đấu Trường\n& Giải Trí",
                "Chuyển Sinh,\nĐệ 2.0 & Codex",
                "Đóng");
    }

    public void openCraftingAndSkhMenu(Player player) {
        if (!isRealPlayer(player)) {
            return;
        }
        if (isBlockedByAdminLock(player)) {
            Service.gI().sendThongBao(player, "Tính năng mới đang được Admin kiểm tra, sẽ mở sớm!");
            return;
        }
        Item target = findFirstGearForPhaLe(player);
        String gearName = target != null && target.template != null ? target.template.name : "(Chưa có trang bị trong túi)";
        String pityInfo;
        try {
            pityInfo = SkhPityService.gI().isEnabled()
                    ? SkhPityService.gI().formatStatus(player, "THAN_HUY_DIET")
                    : "Bảo hiểm SKH đang tạm đóng.";
        } catch (Exception e) {
            pityInfo = "Không đọc được thông tin bảo hiểm SKH.";
        }
        String msg = "|2|RÈN ĐỒ NHANH & BẢO HIỂM SKH\n"
                + "|0|Trang bị đầu túi: " + gearName + "\n"
                + pityInfo;
        NpcService.gI().createMenuConMeo(player, MENU_CRAFT_SKH, -1, msg,
                "PLH Nhanh\nx10 Lần",
                "PLH Nhanh\nx50 Lần",
                "PLH Nhanh\nx100 Lần",
                "Đổi 25 Mảnh\nRương SKH",
                "Đóng");
    }

    public void openSkhFullBoxMenu(Player player, int boxItemId) {
        if (!isRealPlayer(player)) {
            return;
        }
        switch (boxItemId) {
            case 1961 -> NpcService.gI().createMenuConMeo(player, MENU_SKH_FULL_TD, -1,
                    "|2|HỘP SKH TRÁI ĐẤT FULL SAO\n|0|Chọn 1 trong 3 Set Kích Hoạt (5 món C5–C12, full sao, ±20% chỉ số shop):",
                    "Set Thiên\nXin Hăng", "Set Kirin", "Set Songoku", "Đóng");
            case 1962 -> NpcService.gI().createMenuConMeo(player, MENU_SKH_FULL_NM, -1,
                    "|2|HỘP SKH NAMEK FULL SAO\n|0|Chọn 1 trong 3 Set Kích Hoạt (5 món C5–C12, full sao, ±20% chỉ số shop):",
                    "Set Picolo", "Set Ốc Tiêu", "Set Pikkoro\nDaimao", "Đóng");
            case 1963 -> NpcService.gI().createMenuConMeo(player, MENU_SKH_FULL_XD, -1,
                    "|2|HỘP SKH XAYDA FULL SAO\n|0|Chọn 1 trong 3 Set Kích Hoạt (5 món C5–C12, full sao, ±20% chỉ số shop):",
                    "Set Kakarot", "Set Ca Đíc", "Set Nappa", "Đóng");
            case 1936 -> NpcService.gI().createMenuConMeo(player, MENU_SKH_TL_MAX_TD, -1,
                    "|2|HỘP SKH THẦN LINH MAX TĐ (+20%, 9 Sao)\n|0|Chọn 1/5 Set (Set Thần Hủy Diệt nhận đồ Hủy Diệt +20% MAX, full 9 sao SĐ):",
                    "Set Songoku", "Set Kirin", "Set Thiên\nXin Hăng", "Set Thần\nKaio", "Set Thần\nHủy Diệt", "Đóng");
            case 1937 -> NpcService.gI().createMenuConMeo(player, MENU_SKH_TL_MAX_NM, -1,
                    "|2|HỘP SKH THẦN LINH MAX NM (+20%, 9 Sao)\n|0|Chọn 1/5 Set (Set Thần Hủy Diệt nhận đồ Hủy Diệt +20% MAX, full 9 sao SĐ):",
                    "Set Ốc Tiêu", "Set Picolo", "Set Pikkoro\nDaimao", "Set Nail", "Set Thần\nHủy Diệt", "Đóng");
            case 1938 -> NpcService.gI().createMenuConMeo(player, MENU_SKH_TL_MAX_XD, -1,
                    "|2|HỘP SKH THẦN LINH MAX XD (+20%, 9 Sao)\n|0|Chọn 1/5 Set (Set Thần Hủy Diệt nhận đồ Hủy Diệt +20% MAX, full 9 sao):",
                    "Set Kakarot\n(Full SĐ)", "Set Ca Đíc\n(Full SĐ)", "Set Cađic M\n(Full SĐ)", "Set Thần HD\n(Full SĐ)", "Set Nappa\n(Full HP)", "Đóng");
            default -> {
            }
        }
    }

    public void openSelectSkh1910Menu(Player player) {
        if (!isRealPlayer(player)) {
            return;
        }
        NpcService.gI().createMenuConMeo(player, MENU_SELECT_SKH_1910, -1,
                "|2|RƯƠNG CHỌN SKH HỦY DIỆT\n|0|Chọn loại trang bị Hủy Diệt muốn nhận (100% đồ Hủy Diệt + Set Thần Hủy Diệt):",
                "Áo", "Quần", "Găng", "Giày", "Rada", "Đóng");
    }

    public void openKameActivitiesMenu(Player player) {
        if (!isRealPlayer(player)) {
            return;
        }
        if (isBlockedByAdminLock(player)) {
            Service.gI().sendThongBao(player, "Tính năng mới đang được Admin kiểm tra, sẽ mở sớm!");
            return;
        }
        String msg = "|2|HOẠT ĐỘNG ĐẢO KAME\n"
                + "|0|Câu cá nhóm cùng bạn bè (+50% tốc độ), săn kho báu tổ đội 2–5 người hoặc truy cập nhanh các hoạt động mới:";
        NpcService.gI().createMenuConMeo(player, MENU_KAME_ACTIVITIES, -1, msg,
                "Thả Cần\nCâu Cá Nhóm",
                "Giật Cần\nCâu Cá",
                "Mở Kho Báu\nTổ Đội (2-5)",
                "Phó Bản &\nBoss Mới",
                "Hộp Thư &\nQuà Mỗi Ngày",
                "Đóng");
    }

    // =========================================================================
    // CÁC MENU CON
    // =========================================================================

    private void openGiftsAndRetentionMenu(Player player) {
        int pending = getPendingInboxCount(player);
        String msg = "|2|HỘP THƯ & QUÀ MỖI NGÀY\n"
                + "|0|Quà đang chờ trong Hộp Thư: " + pending + " món.\n"
                + "Điểm danh, quay thưởng và nhận quà hằng ngày:";
        NpcService.gI().createMenuConMeo(player, MENU_GIFTS_RETENTION, -1, msg,
                "Nhận Hộp Thư\n(" + pending + ")",
                "Điểm Danh\nHằng Ngày",
                "Vòng Quay\nMay Mắn",
                "Quà Tân Thủ\n7 Ngày",
                "Quà Trở Lại &\nMốc Danh Hiệu",
                "Quay lại");
    }

    private void openNewbieMenu(Player player) {
        String info;
        try {
            NewbieMentorService.gI().ensureProgress(player);
            info = NewbieMentorService.gI().formatNewbieSummary(player);
        } catch (Exception e) {
            info = "Chưa tải được tiến độ Tân Thủ 7 Ngày.";
        }
        NpcService.gI().createMenuConMeo(player, MENU_NEWBIE_7DAY, -1,
                "|2|QUÀ TÂN THỦ 7 NGÀY & SƯ ĐỒ\n|0|" + info,
                "Nhận Quà\nTất Cả Ngày",
                "Hệ Thống\nSư Đồ",
                "Quay lại",
                "Nhận Mốc\nMilestone D1-7");
    }

    private void openMentorMenu(Player player) {
        String role = player.nPoint != null && player.nPoint.power >= 15_000_000_000L
                ? "Đủ điều kiện làm Sư Phụ (>= 15 tỷ SM)"
                : (player.nPoint != null && player.nPoint.power < 1_500_000_000L
                        ? "Có thể nhận Sư Phụ (< 1.5 tỷ SM)"
                        : "Đang giai đoạn tự luyện");
        NpcService.gI().createMenuConMeo(player, MENU_MENTOR, -1,
                "|2|HỆ THỐNG SƯ ĐỒ\n|0|Trạng thái: " + role + "\nCùng luyện chung khu vực nhận +25% EXP!",
                "Nhận Đệ Tử\nCùng Khu",
                "Chấp Nhận\nSư Phụ",
                "Nhận Quà\nTuần Sư Đồ",
                "Tốt Nghiệp\nSư Đồ",
                "Quay lại");
    }

    private void openComebackAndVipMenu(Player player) {
        int tier = 0;
        try {
            tier = ComebackBoostService.gI().getActiveBuffTier(player);
        } catch (Exception ignored) {
        }
        String vipInfo;
        try {
            vipInfo = VipMilestoneService.gI().formatMilestonesSummary(player);
        } catch (Exception e) {
            vipInfo = "Chưa tải được danh sách mốc danh hiệu.";
        }
        String msg = "|2|QUÀ TRỞ LẠI & MỐC DANH HIỆU\n"
                + "|0|Bậc buff trở lại hiện tại: Tier " + tier + "\n"
                + vipInfo;
        NpcService.gI().createMenuConMeo(player, MENU_COMEBACK_VIP, -1, msg,
                "Nhận Quà\nTrở Lại",
                "Nhận Mốc\nDanh Hiệu Kế",
                "Quay lại");
    }

    private void openBpAndMarketMenu(Player player) {
        NpcService.gI().createMenuConMeo(player, MENU_BP_MARKET, -1,
                "|2|HỘ CHIẾU & CHỢ ĐEN CUỐI TUẦN\n|0|Quản lý Hộ Chiếu 30 Ngày, săn hàng giới hạn cuối tuần hoặc nhập mã quà tặng:",
                "Hộ Chiếu\nChiến Binh",
                "Chợ Đen\nCuối Tuần",
                "Nhập Mã\nQuà Tặng",
                "Quay lại");
    }

    private void openBattlePassMenu(Player player) {
        BattlePassService bp = BattlePassService.gI();
        BattlePassService.SeasonInfo season = bp.getActiveSeason();
        BattlePassService.ProgressInfo prog = bp.getProgress(player);
        if (season == null || prog == null) {
            Service.gI().sendThongBaoOK(player, "Hộ Chiếu hiện chưa có mùa giải đang mở.");
            return;
        }
        String msg = "|2|HỘ CHIẾU CHIẾN BINH\n"
                + "|0|Mùa: " + season.name + "\n"
                + "Cấp hiện tại: " + prog.level + "/" + season.maxLevel + " (" + prog.xp + " XP)\n"
                + "Trạng thái VIP: " + (prog.vip ? "ĐÃ MỞ" : "Chưa mở");
        NpcService.gI().createMenuConMeo(player, MENU_BATTLE_PASS, -1, msg,
                "Nhận Quà\nNhánh Free",
                "Nhận Quà\nNhánh VIP",
                "Kích Hoạt\nVé VIP",
                "Quay lại");
    }

    private void openBlackMarketMenu(Player player) {
        BlackMarketService bm = BlackMarketService.gI();
        try {
            bm.ensureCycleSeeded(1);
        } catch (Exception ignored) {
        }
        List<BlackMarketService.StockEntry> stocks = bm.getStockList(1);
        StringBuilder sb = new StringBuilder("|2|CHỢ ĐEN CUỐI TUẦN (")
                .append(bm.isOpenNow() ? "ĐANG MỞ" : "MỞ T6 18:00 – CN 23:59").append(")\n|0|");
        int shown = 0;
        for (BlackMarketService.StockEntry e : stocks) {
            if (shown >= 4) {
                break;
            }
            ItemTemplate tpl = ItemService.gI().getTemplate(e.itemId);
            String name = tpl != null ? tpl.name : ("Vật phẩm #" + e.itemId);
            String priceUnit = switch (e.priceType) {
                case 1 -> "Ngọc";
                case 2 -> "Hồng ngọc";
                default -> "Vàng";
            };
            sb.append("Slot ").append(e.slotId).append(": ").append(name)
                    .append(" x").append(e.itemQty)
                    .append(" | Giá: ").append(Util.numberToMoney(e.priceAmount)).append(" ").append(priceUnit)
                    .append(" | Còn: ").append(e.remaining).append("\n");
            shown++;
        }
        if (shown == 0) {
            sb.append("Hiện chưa có vật phẩm nào trong đợt này.\n");
        }
        NpcService.gI().createMenuConMeo(player, MENU_BLACK_MARKET, -1, sb.toString(),
                "Mua Slot 1",
                "Mua Slot 2",
                "Mua Slot 3",
                "Mua Slot 4",
                "Quay lại");
    }

    private void openDungeonsAndBossMenu(Player player) {
        NpcService.gI().createMenuConMeo(player, MENU_DUNGEONS_BOSS, -1,
                "|2|PHÓ BẢN & BOSS MỚI\n|0|Chọn chiến trường anh/chị muốn chinh phục:",
                "Tháp Vô Tận\n100 Tầng",
                "Boss Bang Hội\n7 Tầng",
                "Bang Chiến\n3 Lãnh Địa",
                "Boss Thế Giới\nToàn Server",
                "Quay lại");
    }

    private void openTowerMenu(Player player) {
        EndlessTowerService tower = EndlessTowerService.gI();
        String week = EndlessTowerService.getCurrentWeekKey();
        String info;
        try {
            EndlessTowerService.TowerProgress prog = tower.loadOrCreateProgress(player.id, week);
            int maxSolo = prog != null ? prog.soloMaxFloor : 0;
            int runs = prog != null ? prog.dailyRuns : 0;
            info = "Tuần: " + week + "\n"
                    + "Kỷ lục cá nhân: Tầng " + maxSolo + "/100\n"
                    + "Lượt đã đi hôm nay: " + runs;
        } catch (Exception e) {
            info = "Tuần: " + week;
        }
        NpcService.gI().createMenuConMeo(player, MENU_TOWER, -1,
                "|2|THÁP VÔ TẬN 100 TẦNG\n|0|" + info,
                "Vào Sảnh\nTháp (167)",
                "Leo Tháp\nĐơn",
                "Leo Tháp\nTổ Đội (2-4)",
                "Xem Top\nTuần",
                "Rời Tháp",
                "Quay lại");
    }

    private void openClanWarMenu(Player player) {
        ClanWarService cw = ClanWarService.gI();
        StringBuilder sb = new StringBuilder("|2|BANG CHIẾN 3 LÃNH ĐỊA\n|0|")
                .append("Khung giờ: Thứ 3 / 5 / CN (21:15 – 22:00)\n")
                .append("Đang mở: ").append(ClanWarService.isWarWindowActive() ? "CÓ" : "CHƯA").append("\n");
        try {
            List<ClanWarService.TerritoryInfo> list = cw.listTerritories();
            for (ClanWarService.TerritoryInfo t : list) {
                sb.append("- ").append(t.name).append(" (Map ").append(t.mapId).append(")")
                        .append(t.ownerClanId > 0 ? " | Bang #" + t.ownerClanId : " | Chưa có chủ").append("\n");
            }
        } catch (Exception ignored) {
        }
        NpcService.gI().createMenuConMeo(player, MENU_CLAN_WAR, -1, sb.toString(),
                "Vào Lãnh Địa\n1 (Map 186)",
                "Vào Lãnh Địa\n2 (Map 187)",
                "Vào Lãnh Địa\n3 (Map 188)",
                "Quay lại");
    }

    private void openGuildBossMenu(Player player) {
        String info;
        if (player.clan == null) {
            info = "Anh/chị cần gia nhập Bang Hội để tham gia Boss Bang Hội 7 Tầng.";
        } else {
            try {
                GuildBossService.ClanBossSnapshot snap = GuildBossService.gI()
                        .getStatus(player.clan.id, SeasonalPvpService.currentWeekKey());
                info = "Bang: " + player.clan.name + "\n"
                        + "Tầng hiện tại: " + (snap != null ? snap.stage : 1) + "/7\n"
                        + "Lớp còn lại: " + (snap != null ? snap.phasesLeft : 0) + "\n"
                        + "Tổng sát thương Bang: " + (snap != null ? Util.numberToMoney(snap.totalDmgDealt) : "0");
            } catch (Exception e) {
                info = "Bang: " + player.clan.name;
            }
        }
        NpcService.gI().createMenuConMeo(player, MENU_GUILD_BOSS, -1,
                "|2|BOSS BANG HỘI 7 TẦNG\n|0|" + info,
                "Vào Đánh\nBoss Bang",
                "Nhận Quà\nTuần",
                "Quay lại");
    }

    private void openWorldBossMenu(Player player) {
        String status;
        try {
            status = WorldBossCoopService.gI().formatStatus();
        } catch (Exception e) {
            status = "Boss Thế Giới xuất hiện Thứ 3 / 5 / CN (20:30 – 21:00).";
        }
        if (player.isAdmin()) {
            NpcService.gI().createMenuConMeo(player, MENU_WORLD_BOSS, -1,
                    "|2|BOSS THẾ GIỚI TOÀN SERVER\n|0|" + status,
                    "Bay Tới Map\nBoss (105)",
                    "Khởi Động\nBoss TG (Admin)",
                    "Quay lại");
        } else {
            NpcService.gI().createMenuConMeo(player, MENU_WORLD_BOSS, -1,
                    "|2|BOSS THẾ GIỚI TOÀN SERVER\n|0|" + status,
                    "Bay Tới Map\nBoss (105)",
                    "Quay lại");
        }
    }

    private void openArenaAndFunMenu(Player player) {
        NpcService.gI().createMenuConMeo(player, MENU_ARENA_FUN, -1,
                "|2|ĐẤU TRƯỜNG & GIẢI TRÍ\n|0|Xem hạng Siêu Hạng mùa giải hoặc tham gia Đố vui, Câu cá, Săn kho báu:",
                "Siêu Hạng\nMùa Giải",
                "Đố Vui &\nVé Học Giả",
                "Câu Cá Nhóm\n(Đảo Kame)",
                "Săn Kho Báu\nTổ Đội",
                "Quay lại");
    }

    private void openTriviaMenu(Player player) {
        boolean active = TriviaEventService.gI().isSessionActive();
        String msg = "|2|ĐỐ VUI & VÉ HỌC GIẢ\n"
                + "|0|Trạng thái phiên Đố Vui: " + (active ? "ĐANG DIỄN RA" : "Chưa mở (T2/4/6 19:30, T7 20:00)") + "\n"
                + "Chọn đáp án khi câu hỏi xuất hiện hoặc đổi Vé Học Giả:";
        NpcService.gI().createMenuConMeo(player, MENU_TRIVIA, -1, msg,
                "Đáp Án A",
                "Đáp Án B",
                "Đáp Án C",
                "Đáp Án D",
                "Đổi Vé\nHọc Giả",
                "Quay lại");
    }

    private void openTriviaExchangeMenu(Player player) {
        NpcService.gI().createMenuConMeo(player, MENU_TRIVIA_EXCHANGE, -1,
                "|2|ĐỔI VÉ HỌC GIẢ VŨ TRỤ\n|0|Chọn gói quà muốn đổi:",
                "5 Vé ->\n10 Xu Codex",
                "10 Vé ->\n1 Vé Nội Tại",
                "3 Vé ->\n30 Ngọc",
                "Quay lại");
    }

    private void openEndgameMenu(Player player) {
        NpcService.gI().createMenuConMeo(player, MENU_ENDGAME, -1,
                "|2|SỨC MẠNH ĐỈNH CAO\n|0|Chọn tính năng muốn nâng cấp",
                "Chuyển Sinh",
                "Tiến Hóa\nĐệ Tử",
                "Bách Khoa\nToàn Thư",
                "Quay lại");
    }

    private static int countItemBag(Player player, int itemId) {
        if (player == null || player.inventory == null || player.inventory.itemsBag == null) {
            return 0;
        }
        int total = 0;
        for (Item item : player.inventory.itemsBag) {
            if (item != null && item.isNotNullItem() && item.template != null && item.template.id == itemId) {
                total += item.quantity;
            }
        }
        return total;
    }

    private void openAscensionMenu(Player player) {
        AscensionService.AscensionState st = AscensionService.gI().getOrLoad(player.id);
        int lv = st != null ? st.rebirthLevel : 0;
        StringBuilder sb = new StringBuilder();
        sb.append("|2|CHUYỂN SINH NHÂN VẬT\n");
        sb.append("|0|Hiện tại: Bậc ").append(lv).append(" trên ").append(AscensionService.MAX_REBIRTH_LEVEL);
        if (lv > 0) {
            AscensionService.TierSpec curSpec = AscensionService.getTierSpec(lv);
            if (curSpec != null) {
                sb.append(" ").append(curSpec.title);
            }
            sb.append("\nHệ đang chọn: ")
                    .append(AscensionService.getPresetDisplayName(AscensionService.detectActivePreset(st)));
            if (curSpec != null) {
                sb.append("\nThưởng bậc: tăng ").append(curSpec.baseCapBonusPct)
                        .append(" phần trăm sức đánh và ").append(curSpec.critBonus)
                        .append(" phần trăm chí mạng");
            }
        }
        sb.append("\n");
        if (lv < AscensionService.MAX_REBIRTH_LEVEL) {
            AscensionService.TierSpec next = AscensionService.getTierSpec(lv + 1);
            long powerB = player.nPoint != null ? player.nPoint.power / 1_000_000_000L : 0L;
            long reqB = AscensionService.REBIRTH_POWER_REQ / 1_000_000_000L;
            int curTv = countItemBag(player, consts.ConstItem.THOI_VANG);
            int curGem = player.inventory != null ? player.inventory.gem : 0;
            int curHon = countItemBag(player, consts.ConstItem.MANH_HON_BONG_TAI);
            if (next != null) {
                sb.append("Lên Bậc ").append(next.level).append(" ").append(next.title).append(" cần\n");
                sb.append("Sức mạnh: ").append(powerB).append(" tỷ trên ").append(reqB)
                        .append(" tỷ (").append(powerB >= reqB ? "Đủ" : "Thiếu").append(")\n");
                sb.append("Thỏi Vàng: ").append(curTv).append(" trên ").append(next.tvCost)
                        .append(" (").append(curTv >= next.tvCost ? "Đủ" : "Thiếu").append(")\n");
                sb.append("Ngọc Xanh: ").append(curGem).append(" trên ").append(next.gemCost)
                        .append(" (").append(curGem >= next.gemCost ? "Đủ" : "Thiếu").append(")\n");
                sb.append("Hồn Bông Tai: ").append(curHon).append(" trên ").append(next.bossMatCost)
                        .append(" (").append(curHon >= next.bossMatCost ? "Đủ" : "Thiếu").append(")\n");
                sb.append("Giữ nguyên toàn bộ sức mạnh, đồ, kỹ năng và đệ tử");
            }
        } else {
            sb.append("Bạn đã đạt cảnh giới cao nhất Bậc 5 Siêu Việt");
        }
        NpcService.gI().createMenuConMeo(player, MENU_ASCENSION, -1, sb.toString(),
                lv < AscensionService.MAX_REBIRTH_LEVEL ? "Đột Phá\nBậc Tiếp" : "Đã Đạt\nTối Đa",
                "Đổi Hệ\nSăn Boss",
                "Đổi Hệ\nTrâu Bò",
                "Đổi Hệ\nCày Cuốc",
                "Quay lại");
    }

    private void openAscBranchMenu(Player player, int menuId, String title, String[] labels) {
        AscensionService.AscensionState st = AscensionService.gI().getOrLoad(player.id);
        int pts = st != null ? st.talentPoints : 0;
        NpcService.gI().createMenuConMeo(player, menuId, -1,
                "|2|" + title + "\n|0|Điểm Thiên Phú còn trống: " + pts + "\nChọn node muốn cộng (+1 điểm):",
                labels);
    }

    private void openCodexMenu(Player player) {
        String summary;
        try {
            CodexService.gI().syncOwnedAssets(player);
            summary = CodexService.gI().formatSummary(player);
        } catch (Exception e) {
            summary = "Tổng điểm Bách Khoa: " + CodexService.gI().getTotalPoints(player);
        }
        NpcService.gI().createMenuConMeo(player, MENU_CODEX, -1,
                "|2|BÁCH KHOA TOÀN THƯ (CODEX)\n|0|" + summary,
                "Nhận Mốc\n50 / 100 / 150",
                "Nhận Mốc\n250 / 400",
                "Quay lại");
    }

    private void openPet2Menu(Player player) {
        PetEvolutionService.PetEvolutionState st = PetEvolutionService.gI().getOrLoad(player.id);
        int evo = st != null ? st.evoTier : 0;
        int bondLv = st != null ? st.bondLevel : 1;
        StringBuilder sb = new StringBuilder();
        sb.append("|2|TIẾN HÓA ĐỆ TỬ\n");
        sb.append("|0|Hiện tại: Bậc ").append(evo).append(" trên ").append(PetEvolutionService.MAX_EVO_TIER).append("\n");
        if (evo > 0) {
            PetEvolutionService.EvoTierSpec cur = PetEvolutionService.getEvoSpec(evo);
            int effAwake = PetEvolutionService.getEffectiveAwakeLevel(st);
            sb.append("Đang tăng: ").append(cur != null ? cur.statBonusPct : 0)
                    .append(" phần trăm HP, KI và Sức đánh đệ\n");
            sb.append("Chiêu 5 thức tỉnh tự động: Cấp ").append(effAwake).append("\n");
        }
        sb.append("Gắn kết tự động: Cấp ").append(bondLv).append(" trên ").append(PetEvolutionService.MAX_BOND_LEVEL).append("\n");
        if (evo < PetEvolutionService.MAX_EVO_TIER) {
            PetEvolutionService.EvoTierSpec next = PetEvolutionService.getEvoSpec(evo + 1);
            long petB = (player.pet != null && player.pet.nPoint != null) ? player.pet.nPoint.power / 1_000_000_000L : 0L;
            long reqB = next != null ? next.requiredPetPower / 1_000_000_000L : 0L;
            int curTv = countItemBag(player, consts.ConstItem.THOI_VANG);
            int curGem = player.inventory != null ? player.inventory.gem : 0;
            int curHon = countItemBag(player, consts.ConstItem.MANH_HON_BONG_TAI);
            if (next != null) {
                sb.append("Lên Bậc ").append(next.tier).append(" (thành công tuyệt đối) cần\n");
                sb.append("Sức mạnh đệ: ").append(petB).append(" tỷ trên ").append(reqB)
                        .append(" tỷ (").append(petB >= reqB ? "Đủ" : "Thiếu").append(")\n");
                sb.append("Thỏi Vàng: ").append(curTv).append(" trên ").append(next.tvCost)
                        .append(" (").append(curTv >= next.tvCost ? "Đủ" : "Thiếu").append(")\n");
                sb.append("Ngọc Xanh: ").append(curGem).append(" trên ").append(next.gemCost)
                        .append(" (").append(curGem >= next.gemCost ? "Đủ" : "Thiếu").append(")\n");
                sb.append("Hồn Bông Tai: ").append(curHon).append(" trên ").append(next.honBtCost)
                        .append(" (").append(curHon >= next.honBtCost ? "Đủ" : "Thiếu").append(")");
            }
        } else {
            sb.append("Đệ tử của bạn đã đạt bậc tiến hóa tối đa");
        }
        NpcService.gI().createMenuConMeo(player, MENU_PET2, -1, sb.toString(),
                evo < PetEvolutionService.MAX_EVO_TIER ? "Tiến Hóa\nĐệ Tử" : "Đã Đạt\nTối Đa",
                "Quay lại");
    }

    // =========================================================================
    // XỬ LÝ CHỌN MENU TỪ NpcFactory.createNpcConMeo()
    // =========================================================================

    public boolean handleMenuConMeo(Player player, int indexMenu, int select) {
        if (!isRealPlayer(player) || indexMenu < 9600 || indexMenu > 9652) {
            return false;
        }
        boolean isBagBoxMenu = indexMenu == MENU_SELECT_SKH_1910
                || indexMenu == MENU_SKH_FULL_TD
                || indexMenu == MENU_SKH_FULL_NM
                || indexMenu == MENU_SKH_FULL_XD
                || indexMenu == MENU_SKH_TL_MAX_TD
                || indexMenu == MENU_SKH_TL_MAX_NM
                || indexMenu == MENU_SKH_TL_MAX_XD;
        if (!isBagBoxMenu && isBlockedByAdminLock(player)) {
            Service.gI().sendThongBao(player, "Tính năng mới đang được Admin kiểm tra, sẽ mở sớm!");
            return true;
        }
        try {
            switch (indexMenu) {
                case MENU_MAIN_HUB -> {
                    switch (select) {
                        case 0 -> openGiftsAndRetentionMenu(player);
                        case 1 -> openBpAndMarketMenu(player);
                        case 2 -> openDungeonsAndBossMenu(player);
                        case 3 -> openArenaAndFunMenu(player);
                        case 4 -> openEndgameMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_GIFTS_RETENTION -> {
                    switch (select) {
                        case 0 -> claimInboxAndNotify(player);
                        case 1 -> DailyRetentionService.gI().doCheckin(player);
                        case 2 -> {
                            DailyRetentionService.WheelSpinResult res = DailyRetentionService.gI()
                                    .spinWheel(player, "npc-" + player.id + "-" + System.currentTimeMillis());
                            Service.gI().sendThongBaoOK(player, res.success
                                    ? "Vòng Quay May Mắn\nTrúng: " + res.rewardLabel + " (Pity: " + res.pityAfter + "/50)"
                                    : res.message);
                        }
                        case 3 -> openNewbieMenu(player);
                        case 4 -> openComebackAndVipMenu(player);
                        case 5 -> openMainHub(player);
                        default -> {
                        }
                    }
                }
                case MENU_NEWBIE_7DAY -> {
                    switch (select) {
                        case 0 -> {
                            int okCount = 0;
                            String lastMsg = "Chưa có ngày nào đủ điều kiện nhận.";
                            for (int d = 1; d <= 7; d++) {
                                NewbieMentorService.ClaimResult cr = NewbieMentorService.gI().claimNewbieReward(player, d, "LOGIN");
                                if (cr.ok) {
                                    okCount++;
                                } else {
                                    lastMsg = cr.message;
                                }
                            }
                            Service.gI().sendThongBaoOK(player, okCount > 0
                                    ? "Đã nhận thành công " + okCount + " mốc Quà Tân Thủ!"
                                    : lastMsg);
                        }
                        case 1 -> openMentorMenu(player);
                        case 2 -> openGiftsAndRetentionMenu(player);
                        case 3 -> {
                            int okCount = 0;
                            String lastMsg = "Chưa có milestone nào đủ điều kiện nhận.";
                            for (int d = 1; d <= 7; d++) {
                                NewbieMentorService.ClaimResult cr = NewbieMentorService.gI().claimNewbieReward(player, d, "MILESTONE");
                                if (cr.ok) {
                                    okCount++;
                                } else {
                                    lastMsg = cr.message;
                                }
                            }
                            Service.gI().sendThongBaoOK(player, okCount > 0
                                    ? "Đã nhận thành công " + okCount + " mốc Milestone Tân Thủ!"
                                    : lastMsg);
                        }
                        default -> {
                        }
                    }
                }
                case MENU_MENTOR -> {
                    if ((select == 0 || select == 1) && (player.zone == null || player.zone.map == null
                            || NewbieMentorService.isRestrictedMentorMap(player.zone.map.mapId))) {
                        Service.gI().sendThongBaoOK(player, "Hãy về làng/map thường để thao tác bái sư!");
                        return true;
                    }
                    switch (select) {
                        case 0 -> {
                            if (player.nPoint == null || player.nPoint.power < 15_000_000_000L) {
                                Service.gI().sendThongBaoOK(player, "Cần đạt từ 15 tỷ Sức mạnh trở lên để nhận Đệ tử!");
                                return true;
                            }
                            Player target = null;
                            if (player.zone != null && player.zone.players != null) {
                                for (Player p : player.zone.players) {
                                    if (isRealPlayer(p) && p.id != player.id && p.nPoint != null
                                            && p.nPoint.power < 1_500_000_000L) {
                                        target = p;
                                        break;
                                    }
                                }
                            }
                            if (target == null) {
                                Service.gI().sendThongBaoOK(player, "Không tìm thấy tân thủ (< 1.5 tỷ SM) nào đang đứng cùng khu vực!");
                                return true;
                            }
                            NewbieMentorService.ClaimResult cr = NewbieMentorService.gI()
                                    .requestMentorship(player, target, "in-game-" + player.id, "in-game-" + target.id);
                            Service.gI().sendThongBaoOK(player, cr.message);
                        }
                        case 1 -> {
                            NewbieMentorService.ClaimResult ac = NewbieMentorService.gI().acceptLatestPendingMentorship(player);
                            Service.gI().sendThongBaoOK(player, ac.message);
                        }
                        case 2 -> {
                            NewbieMentorService.ClaimResult wc = NewbieMentorService.gI().claimAllWeeklyQuests(player);
                            Service.gI().sendThongBaoOK(player, wc.message);
                        }
                        case 3 -> {
                            NewbieMentorService.ClaimResult gr = NewbieMentorService.gI().graduateApprentice(player);
                            Service.gI().sendThongBaoOK(player, gr.message);
                        }
                        case 4 -> openNewbieMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_COMEBACK_VIP -> {
                    switch (select) {
                        case 0 -> {
                            boolean ok = ComebackBoostService.gI().claimMissionBundle(player);
                            Service.gI().sendThongBaoOK(player, ok
                                    ? "Đã nhận gói Quà Chiến Binh Trở Lại (kiểm tra Hộp Thư)!"
                                    : "Chưa đủ điều kiện nhận gói Quà Trở Lại.");
                        }
                        case 1 -> {
                            List<VipMilestoneService.MilestoneConfig> list = VipMilestoneService.gI().getMilestonesCached();
                            boolean claimed = false;
                            String msg = "Chưa có mốc danh hiệu mới đủ điều kiện nhận.";
                            if (list != null) {
                                for (VipMilestoneService.MilestoneConfig mc : list) {
                                    VipMilestoneService.ServiceResult vr = VipMilestoneService.gI().claimMilestone(player, mc.milestoneId);
                                    if (vr.ok) {
                                        claimed = true;
                                        msg = vr.message;
                                        break;
                                    } else {
                                        msg = vr.message;
                                    }
                                }
                            }
                            Service.gI().sendThongBaoOK(player, claimed ? msg : msg);
                        }
                        case 2 -> openGiftsAndRetentionMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_BP_MARKET -> {
                    switch (select) {
                        case 0 -> openBattlePassMenu(player);
                        case 1 -> openBlackMarketMenu(player);
                        case 2 -> Input.gI().createFormGiftCode(player);
                        case 3 -> openMainHub(player);
                        default -> {
                        }
                    }
                }
                case MENU_BATTLE_PASS -> {
                    switch (select) {
                        case 0 -> claimAllBattlePassTrack(player, BattlePassService.TRACK_FREE);
                        case 1 -> claimAllBattlePassTrack(player, BattlePassService.TRACK_VIP);
                        case 2 -> BattlePassService.gI().unlockVipWithTicket(player);
                        case 3 -> openBpAndMarketMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_BLACK_MARKET -> {
                    if (select >= 0 && select <= 3) {
                        int slotId = select + 1;
                        BlackMarketService.PurchaseResult pr = BlackMarketService.gI()
                                .purchase(player, 1, slotId, 1, player.isAdmin());
                        Service.gI().sendThongBaoOK(player, pr.message);
                    } else if (select == 4) {
                        openBpAndMarketMenu(player);
                    }
                }
                case MENU_DUNGEONS_BOSS -> {
                    switch (select) {
                        case 0 -> openTowerMenu(player);
                        case 1 -> openGuildBossMenu(player);
                        case 2 -> openClanWarMenu(player);
                        case 3 -> openWorldBossMenu(player);
                        case 4 -> openMainHub(player);
                        default -> {
                        }
                    }
                }
                case MENU_TOWER -> {
                    EndlessTowerService tower = EndlessTowerService.gI();
                    switch (select) {
                        case 0 -> tower.enterLobby(player);
                        case 1 -> {
                            String week = EndlessTowerService.getCurrentWeekKey();
                            EndlessTowerService.TowerProgress prog = tower.loadOrCreateProgress(player.id, week);
                            int startFloor = prog != null ? EndlessTowerService.getCheckpointStartFloor(prog.soloMaxFloor) : 1;
                            tower.startRun(player, Collections.singletonList(player), startFloor);
                        }
                        case 2 -> {
                            List<Player> party = new ArrayList<>();
                            party.add(player);
                            if (player.zone != null && player.zone.players != null) {
                                for (Player p : player.zone.players) {
                                    if (isRealPlayer(p) && p.id != player.id && party.size() < 4) {
                                        party.add(p);
                                    }
                                }
                            }
                            if (party.size() < 2) {
                                Service.gI().sendThongBaoOK(player, "Cần ít nhất 2 người chơi đứng cùng khu để đi Tháp Tổ Đội!");
                                return true;
                            }
                            String week = EndlessTowerService.getCurrentWeekKey();
                            EndlessTowerService.TowerProgress prog = tower.loadOrCreateProgress(player.id, week);
                            int startFloor = prog != null ? EndlessTowerService.getCheckpointStartFloor(prog.partyMaxFloor) : 1;
                            tower.startRun(player, party, startFloor);
                        }
                        case 3 -> showTowerTop(player);
                        case 4 -> tower.leaveTower(player, "Người chơi chủ động rời Tháp.");
                        case 5 -> openDungeonsAndBossMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_CLAN_WAR -> {
                    if (select >= 0 && select <= 2) {
                        if (!ClanWarService.gI().joinTerritory(player, select)) {
                            Service.gI().sendThongBaoOK(player,
                                    "Chưa thể vào Bang Chiến Lãnh Địa " + (select + 1)
                                    + ".\nKhung giờ: Thứ 3 / 5 / CN (21:15 – 22:00) và cần có Bang Hội.");
                        }
                    } else if (select == 3) {
                        openDungeonsAndBossMenu(player);
                    }
                }
                case MENU_GUILD_BOSS -> {
                    switch (select) {
                        case 0 -> GuildBossService.gI().startRun(player);
                        case 1 -> GuildBossService.gI().claimWeeklyReward(player);
                        case 2 -> openDungeonsAndBossMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_WORLD_BOSS -> {
                    if (select == 0) {
                        ChangeMapService.gI().changeMapBySpaceShip(player, 105, -1, 300);
                    } else if (select == 1 && player.isAdmin()) {
                        int n = Math.max(1, server.Client.gI().getPlayers().size());
                        boolean ok = WorldBossCoopService.gI().startEvent(n);
                        Service.gI().sendThongBaoOK(player, ok
                                ? "Đã khởi động Boss Thế Giới Co-Op (online=" + n + ")!"
                                : "Không khởi động được (đang chạy sẵn hoặc thiếu cấu hình map).");
                    } else {
                        openDungeonsAndBossMenu(player);
                    }
                }
                case MENU_ARENA_FUN -> {
                    switch (select) {
                        case 0 -> showSeasonalPvpSummary(player);
                        case 1 -> openTriviaMenu(player);
                        case 2 -> openKameActivitiesMenu(player);
                        case 3 -> openPartyTreasureChest(player);
                        case 4 -> openMainHub(player);
                        default -> {
                        }
                    }
                }
                case MENU_TRIVIA -> {
                    if (select >= 0 && select <= 3) {
                        boolean ok = TriviaEventService.gI().submitAnswer(player, select);
                        if (!ok) {
                            Service.gI().sendThongBao(player, "Chưa có câu hỏi đang mở hoặc bạn đã trả lời rồi.");
                        }
                    } else if (select == 4) {
                        openTriviaExchangeMenu(player);
                    } else if (select == 5) {
                        openArenaAndFunMenu(player);
                    }
                }
                case MENU_TRIVIA_EXCHANGE -> {
                    switch (select) {
                        case 0 -> TriviaEventService.gI().exchangeScholarTickets(player, 1);
                        case 1 -> TriviaEventService.gI().exchangeScholarTickets(player, 2);
                        case 2 -> TriviaEventService.gI().exchangeScholarTickets(player, 3);
                        case 3 -> openTriviaMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_SELECT_SKH_1910 -> {
                    if (select >= 0 && select <= 4) {
                        SprintItemUseService.grantSelectedSkhThd(player, select);
                    }
                }
                case MENU_SKH_FULL_TD -> {
                    switch (select) {
                        case 0 -> SprintItemUseService.grantFullStarSkhSetC5C12(player, 1961, 0, 127, "Set Thiên Xin Hăng");
                        case 1 -> SprintItemUseService.grantFullStarSkhSetC5C12(player, 1961, 0, 128, "Set Kirin");
                        case 2 -> SprintItemUseService.grantFullStarSkhSetC5C12(player, 1961, 0, 129, "Set Songoku");
                        default -> {
                        }
                    }
                }
                case MENU_SKH_FULL_NM -> {
                    switch (select) {
                        case 0 -> SprintItemUseService.grantFullStarSkhSetC5C12(player, 1962, 1, 130, "Set Picolo");
                        case 1 -> SprintItemUseService.grantFullStarSkhSetC5C12(player, 1962, 1, 131, "Set Ốc Tiêu");
                        case 2 -> SprintItemUseService.grantFullStarSkhSetC5C12(player, 1962, 1, 132, "Set Pikkoro Daimao");
                        default -> {
                        }
                    }
                }
                case MENU_SKH_FULL_XD -> {
                    switch (select) {
                        case 0 -> SprintItemUseService.grantFullStarSkhSetC5C12(player, 1963, 2, 133, "Set Kakarot");
                        case 1 -> SprintItemUseService.grantFullStarSkhSetC5C12(player, 1963, 2, 134, "Set Ca Đíc");
                        case 2 -> SprintItemUseService.grantFullStarSkhSetC5C12(player, 1963, 2, 135, "Set Nappa");
                        default -> {
                        }
                    }
                }
                case MENU_SKH_TL_MAX_TD -> {
                    switch (select) {
                        case 0 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1936, 0, 129, false, "Set Songoku");
                        case 1 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1936, 0, 128, false, "Set Kirin");
                        case 2 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1936, 0, 127, false, "Set Thên Xin Hăng");
                        case 3 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1936, 0, 245, false, "Set Thần Vũ Trụ Kaio");
                        case 4 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1936, 0, 251, false, "Set Thần Hủy Diệt");
                        default -> {
                        }
                    }
                }
                case MENU_SKH_TL_MAX_NM -> {
                    switch (select) {
                        case 0 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1937, 1, 131, false, "Set Ốc Tiêu");
                        case 1 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1937, 1, 130, false, "Set Picolo");
                        case 2 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1937, 1, 132, false, "Set Pikkoro Daimao");
                        case 3 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1937, 1, 237, false, "Set Nail");
                        case 4 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1937, 1, 251, false, "Set Thần Hủy Diệt");
                        default -> {
                        }
                    }
                }
                case MENU_SKH_TL_MAX_XD -> {
                    switch (select) {
                        case 0 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1938, 2, 133, false, "Set Kakarot [Full SĐ]");
                        case 1 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1938, 2, 134, false, "Set Ca Đíc [Full SĐ]");
                        case 2 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1938, 2, 241, false, "Set Cađic M [Full SĐ]");
                        case 3 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1938, 2, 251, false, "Set Thần Hủy Diệt [Full SĐ]");
                        case 4 -> SprintItemUseService.grantFullStarSkhThanLinhMax(player, 1938, 2, 135, true, "Set Nappa [Full HP]");
                        default -> {
                        }
                    }
                }
                case MENU_ENDGAME -> {
                    switch (select) {
                        case 0 -> openAscensionMenu(player);
                        case 1 -> openPet2Menu(player);
                        case 2 -> openCodexMenu(player);
                        case 3 -> openMainHub(player);
                        default -> {
                        }
                    }
                }
                case MENU_ASCENSION -> {
                    AscensionService asc = AscensionService.gI();
                    switch (select) {
                        case 0 -> Service.gI().sendThongBaoOK(player, asc.ascend(player).message);
                        case 1 -> {
                            asc.applyPresetBuild(player, AscensionService.PRESET_WAR);
                            openAscensionMenu(player);
                        }
                        case 2 -> {
                            asc.applyPresetBuild(player, AscensionService.PRESET_DEF);
                            openAscensionMenu(player);
                        }
                        case 3 -> {
                            asc.applyPresetBuild(player, AscensionService.PRESET_ECO);
                            openAscensionMenu(player);
                        }
                        case 4 -> openEndgameMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_ASC_WAR -> {
                    AscensionService asc = AscensionService.gI();
                    switch (select) {
                        case 0 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_WAR_BOSS_DMG, 1).message);
                        case 1 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_WAR_ARMOR_PEN, 1).message);
                        case 2 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_WAR_CRIT_DMG, 1).message);
                        case 3 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_WAR_EXEC_T4, 1).message);
                        case 4 -> openAscensionMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_ASC_DEF -> {
                    AscensionService asc = AscensionService.gI();
                    switch (select) {
                        case 0 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_DEF_HP_PCT, 1).message);
                        case 1 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_DEF_DMG_RED, 1).message);
                        case 2 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_DEF_REGEN_PCT, 1).message);
                        case 3 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_DEF_CHEAT_DEATH_T4, 1).message);
                        case 4 -> openAscensionMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_ASC_ECO -> {
                    AscensionService asc = AscensionService.gI();
                    switch (select) {
                        case 0 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_ECO_TLGOLD, 1).message);
                        case 1 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_ECO_TNSM, 1).message);
                        case 2 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_ECO_OXY_SAVE, 1).message);
                        case 3 -> Service.gI().sendThongBaoOK(player, asc.allocateTalent(player, AscensionService.TALENT_ECO_BEAN_SAVE_T4, 1).message);
                        case 4 -> openAscensionMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_CODEX -> {
                    switch (select) {
                        case 0 -> claimCodexMilestones(player, new int[]{50, 100, 150});
                        case 1 -> claimCodexMilestones(player, new int[]{250, 400});
                        case 2 -> openEndgameMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_PET2 -> {
                    PetEvolutionService p2 = PetEvolutionService.gI();
                    switch (select) {
                        case 0 -> Service.gI().sendThongBaoOK(player, p2.evolvePet(player).message);
                        case 1 -> openEndgameMenu(player);
                        default -> {
                        }
                    }
                }
                case MENU_CRAFT_SKH -> {
                    switch (select) {
                        case 0 -> runBatchPhaLe(player, 10);
                        case 1 -> runBatchPhaLe(player, 50);
                        case 2 -> runBatchPhaLe(player, 100);
                        case 3 -> SkhPityService.gI().exchangeShardsForChest(player, "THAN_HUY_DIET");
                        default -> {
                        }
                    }
                }
                case MENU_KAME_ACTIVITIES -> {
                    switch (select) {
                        case 0 -> TriviaEventService.gI().startFishingCast(player);
                        case 1 -> TriviaEventService.gI().confirmFishingReel(player);
                        case 2 -> openPartyTreasureChest(player);
                        case 3 -> openDungeonsAndBossMenu(player);
                        case 4 -> openGiftsAndRetentionMenu(player);
                        default -> {
                        }
                    }
                }
                default -> {
                    return false;
                }
            }
            return true;
        } catch (Exception ex) {
            Service.gI().sendThongBaoOK(player, "Không thể thực hiện thao tác: " + ex.getMessage());
            return true;
        }
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private void claimInboxAndNotify(Player player) {
        int accId = player.getSession() == null ? 0 : player.getSession().userId;
        int before = RewardInboxDAO.countPending(accId, player.id);
        int claimed = RewardInboxDAO.claimAllForPlayer(player, 20);
        int remain = Math.max(0, before - claimed);
        Service.gI().sendThongBaoOK(player,
                "Hộp Thư Thưởng\n- Đã nhận ngay: " + claimed + " phần quà\n- Còn chờ: " + remain + " phần quà");
        try {
            BattlePassService.ProgressInfo prog = BattlePassService.gI().getProgress(player);
            int bpLv = prog != null ? prog.level : 0;
            int bpXp = prog != null ? (int) Math.min(Integer.MAX_VALUE, prog.xp) : 0;
            boolean vip = prog != null && prog.vip;
            ServerManager.sendBpQuestNotice(player, (byte) 1, remain, 0, 0, bpLv, bpXp, 1000, vip,
                    "Hộp Thư Thưởng", "Đã nhận " + claimed + " quà (còn " + remain + ")", 0);
        } catch (Exception ignored) {
        }
    }

    private void claimAllBattlePassTrack(Player player, String track) {
        BattlePassService bp = BattlePassService.gI();
        BattlePassService.ProgressInfo prog = bp.getProgress(player);
        if (prog == null) {
            Service.gI().sendThongBaoOK(player, "Chưa tải được tiến độ Hộ Chiếu.");
            return;
        }
        int claimed = 0;
        for (int lv = 1; lv <= prog.level; lv++) {
            if (bp.claimReward(player, lv, track)) {
                claimed++;
            }
        }
        Service.gI().sendThongBaoOK(player, claimed > 0
                ? "Đã nhận " + claimed + " mốc thưởng Hộ Chiếu (" + track + ")!"
                : "Chưa có mốc thưởng mới để nhận ở nhánh " + track + ".");
    }

    private void showTowerTop(Player player) {
        List<EndlessTowerService.TowerRankEntry> top = EndlessTowerService.gI().getWeeklyTop(1, 10);
        StringBuilder sb = new StringBuilder("TOP 10 THÁP VÔ TẬN TUẦN NÀY\n");
        if (top.isEmpty()) {
            sb.append("Chưa có ai ghi danh tuần này. Hãy là người đầu tiên!");
        } else {
            for (EndlessTowerService.TowerRankEntry e : top) {
                sb.append("#").append(e.rank).append(" ID:").append(e.playerId)
                        .append(" — Tầng ").append(e.floor)
                        .append(" (").append(e.clearMs / 1000).append("s)\n");
            }
        }
        Service.gI().sendThongBaoOK(player, sb.toString());
    }

    private void showSeasonalPvpSummary(Player player) {
        String season = SeasonalPvpService.currentSeasonKey();
        SeasonalPvpService.SeasonStats st = SeasonalPvpService.gI().getOrInitPlayerStats(player);
        if (st == null) {
            Service.gI().sendThongBaoOK(player, "Siêu Hạng Mùa Giải hiện chưa mở.");
            return;
        }
        int rank = SeasonalPvpService.gI().getPlayerRank(season, (int) player.id);
        SeasonalPvpService.RankTier tier = SeasonalPvpService.resolveTier(st.elo, rank);
        StringBuilder sb = new StringBuilder("SIÊU HẠNG MÙA ").append(season)
                .append("\n- Bậc: ").append(tier)
                .append("\n- ELO: ").append(st.elo).append(" (Hạng #").append(rank).append(")")
                .append("\n- Thắng/Thua: ").append(st.wins).append("/").append(st.losses)
                .append("\n\n--- TOP 5 MÙA GIẢI ---\n");
        List<SeasonalPvpService.LeaderboardEntry> top = SeasonalPvpService.gI().getTopLeaderboard(season, 5);
        for (SeasonalPvpService.LeaderboardEntry e : top) {
            sb.append("#").append(e.rank).append(" ID:").append(e.playerId)
                    .append(" — ").append(e.elo).append(" ELO (").append(e.tier).append(")\n");
        }
        Service.gI().sendThongBaoOK(player, sb.toString());
    }

    private void claimCodexMilestones(Player player, int[] milestones) {
        int okCount = 0;
        for (int m : milestones) {
            if (CodexService.gI().claimMilestone(player, m)) {
                okCount++;
            }
        }
        Service.gI().sendThongBaoOK(player, okCount > 0
                ? "Đã nhận " + okCount + " mốc thưởng Bách Khoa Toàn Thư (kiểm tra Hộp Thư)!"
                : "Chưa đủ điểm nhận các mốc này hoặc đã nhận rồi.");
    }

    private void runBatchPhaLe(Player player, int rolls) {
        Item target = findFirstGearForPhaLe(player);
        if (target == null) {
            Service.gI().sendThongBao(player, "Không tìm thấy trang bị (áo/quần/găng/giày/rada) trong túi!");
            return;
        }
        CraftingBatchService.BatchResult br = CraftingBatchService.gI()
                .batchPhaLeHoa(player, target, rolls, 7);
        Service.gI().sendThongBaoOK(player,
                "Pha Lê Hóa Nhanh (" + target.template.name + ")\n"
                + br.message + "\n- Lượt: " + br.attempts + " (" + br.startStar + " -> " + br.endStar + " sao)");
    }

    private void openPartyTreasureChest(Player player) {
        List<Player> party = new ArrayList<>();
        if (player.zone != null && player.zone.players != null) {
            for (Player p : player.zone.players) {
                if (isRealPlayer(p) && party.size() < 5) {
                    party.add(p);
                }
            }
        }
        if (party.isEmpty()) {
            party.add(player);
        }
        TriviaEventService.gI().openCoopTreasureChest(player, party);
    }

    private int getPendingInboxCount(Player player) {
        try {
            int accId = player.getSession() == null ? 0 : player.getSession().userId;
            return RewardInboxDAO.countPending(accId, player.id);
        } catch (Exception e) {
            return 0;
        }
    }

    private static boolean isRealPlayer(Player player) {
        return player != null && !player.isPet && !player.isBot && !player.isBoss && !player.isNewPet;
    }

    private static Item findFirstGearForPhaLe(Player player) {
        if (player.inventory == null || player.inventory.itemsBag == null) {
            return null;
        }
        for (Item it : player.inventory.itemsBag) {
            if (it != null && it.isNotNullItem() && it.template != null
                    && it.template.type >= 0 && it.template.type <= 4) {
                return it;
            }
        }
        return null;
    }
}
