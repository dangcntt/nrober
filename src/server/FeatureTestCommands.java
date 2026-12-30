package server;

import database.PlayerAuraPrefsDAO;
import database.RewardInboxDAO;
import item.Item;
import java.util.List;
import player.Player;
import services.AscensionService;
import services.BattlePassService;
import services.BlackMarketService;
import services.CodexService;
import services.ComebackBoostService;
import services.CraftingBatchService;
import services.DailyRetentionService;
import services.GiftCodeCampaignService;
import services.NewbieMentorService;
import services.PetEvolutionService;
import services.SeasonalPvpService;
import services.Service;
import services.SkhPityService;
import services.TriviaEventService;
import services.VipMilestoneService;
import services_dungeon.ClanWarService;
import services_dungeon.EndlessTowerService;
import services_dungeon.GuildBossService;
import services_dungeon.WorldBossCoopService;

/**
 * Bộ lệnh chat trong game để kiểm thử trực tiếp toàn bộ tính năng Sprint 6–9.
 * Các lệnh quản trị (xp, start, bi, roll test) tự kiểm tra player.isAdmin().
 */
public final class FeatureTestCommands {

    private FeatureTestCommands() {
    }

    public static boolean handle(Player player, String rawText) {
        if (player == null || rawText == null) {
            return false;
        }
        String text = rawText.trim();
        String lower = text.toLowerCase();
        String[] parts = text.split("\\s+");
        String cmd = parts[0].toLowerCase();

        // Riêng Tủ/lệnh hào quang (aura) luôn mở cho mọi người; các lệnh tính năng mới khác khóa Admin-only
        if (!"aura".equals(cmd) && event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY && !player.isAdmin()) {
            return false;
        }

        try {
            switch (cmd) {
                case "helpnew":
                case "tinhnang":
                    Service.gI().sendThongBaoOK(player,
                            "=== LỆNH TEST TÍNH NĂNG MỚI (S6-S9) ===\n"
                            + "hopthu : Nhận toàn bộ quà Hộp Thư\n"
                            + "thap : Vào sảnh Tháp Vô Tận (167)\n"
                            + "hochieu [xp|vip|nhan lv free/vip]\n"
                            + "diemdanh | vongquay\n"
                            + "skhpity [doi|test]\n"
                            + "sieuhang | bossbang [qua]\n"
                            + "bangchien [0|1|2]\n"
                            + "codex | bosstg [start]\n"
                            + "comeback | dovui [start]\n"
                            + "choden [mua slot]\n"
                            + "chuyensinh [len]\n"
                            + "detu2 [tienhoa|thuctinh]\n"
                            + "tanthu [nhan ngay]\n"
                            + "vip [nhan id]\n"
                            + "code <MA> (thử: code TESTVIP2026)\n"
                            + "plhnhanh [soLan]\n"
                            + "aura [285..294|305..314|mix|auto|off|list] [0|1|2]\n"
                            + "testoxy (Admin): Bật/tắt test ngạt nước Map 197\n"
                            + "oxy <0..100> (Admin): Đặt % Oxy Map 197 để test hiệu ứng\n"
                            + "bi (Admin): Flush & xem sức khỏe BI");
                    return true;

                case "testoxy": {
                    if (!player.isAdmin()) {
                        return false;
                    }
                    player.forceTestOxy = !player.forceTestOxy;
                    player.lastTimeOxyTick = 0L;
                    if (!player.forceTestOxy) {
                        player.oxyLevel = 100;
                        player.clearMap197DrowningEffects();
                    }
                    player.syncMap197OxyHud(true);
                    Service.gI().sendThongBaoOK(player,
                            "Test Oxy Map 197: " + (player.forceTestOxy ? "BẬT" : "TẮT")
                            + "\n- Oxy hiện tại: " + player.oxyLevel + "% (giai đoạn " + player.oxyStage + ")"
                            + "\n- Mốc: >50% bình thường | 26-50% sặc nước (#340) | 1-25% ngạt nặng (#341, chậm, -2% HP) | 0% nguy kịch (-5% HP)");
                    return true;
                }

                case "oxy": {
                    if (!player.isAdmin()) {
                        return false;
                    }
                    if (parts.length < 2) {
                        Service.gI().sendThongBao(player, "Dùng: oxy <0..100> (Oxy hiện tại: " + player.oxyLevel + "%)");
                        return true;
                    }
                    int pct;
                    try {
                        pct = Integer.parseInt(parts[1]);
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Giá trị không hợp lệ. Dùng: oxy <0..100>");
                        return true;
                    }
                    pct = Math.max(0, Math.min(100, pct));
                    player.forceTestOxy = true;
                    player.oxyLevel = pct;
                    player.lastTimeOxyTick = System.currentTimeMillis();
                    player.applyMap197OxyStage();
                    Service.gI().sendThongBao(player, "Đã đặt Oxy = " + pct + "% (Stage " + player.oxyStage + ") để test ngạt nước!");
                    return true;
                }

                case "hopthu": {
                    int accId = player.getSession() == null ? 0 : player.getSession().userId;
                    int pending = RewardInboxDAO.countPending(accId, player.id);
                    int claimed = RewardInboxDAO.claimAllForPlayer(player, 20);
                    Service.gI().sendThongBaoOK(player,
                            "Hộp Thư Thưởng\n- Đang chờ: " + pending + "\n- Đã nhận ngay: " + claimed);
                    return true;
                }

                case "thap":
                    EndlessTowerService.gI().enterLobby(player);
                    return true;

                case "hochieu":
                    handleBattlePass(player, parts);
                    return true;

                case "diemdanh":
                    DailyRetentionService.gI().doCheckin(player);
                    return true;

                case "vongquay": {
                    String key = "cmd-" + player.id + "-" + System.currentTimeMillis();
                    DailyRetentionService.WheelSpinResult res = DailyRetentionService.gI().spinWheel(player, key);
                    Service.gI().sendThongBaoOK(player,
                            "Vòng Quay May Mắn\n"
                            + (res.success ? "Trúng: " + res.rewardLabel + " (Pity: " + res.pityAfter + "/50)" : res.message));
                    return true;
                }

                case "skhpity":
                    handleSkhPity(player, parts);
                    return true;

                case "sieuhang": {
                    String season = SeasonalPvpService.currentSeasonKey();
                    SeasonalPvpService.SeasonStats st = SeasonalPvpService.gI().getOrInitPlayerStats(player);
                    int rank = SeasonalPvpService.gI().getPlayerRank(season, (int) player.id);
                    SeasonalPvpService.RankTier tier = SeasonalPvpService.resolveTier(st.elo, rank);
                    Service.gI().sendThongBaoOK(player,
                            "Siêu Hạng Mùa " + season
                            + "\n- Bậc: " + tier
                            + "\n- ELO: " + st.elo + " (Hạng #" + rank + ")"
                            + "\n- Thắng/Thua: " + st.wins + "/" + st.losses);
                    return true;
                }

                case "bossbang":
                    if (parts.length >= 2 && "qua".equalsIgnoreCase(parts[1])) {
                        GuildBossService.gI().claimWeeklyReward(player);
                    } else if (player.clan != null && parts.length >= 2 && "xem".equalsIgnoreCase(parts[1])) {
                        GuildBossService.ClanBossSnapshot snap = GuildBossService.gI()
                                .getStatus(player.clan.id, SeasonalPvpService.currentWeekKey());
                        Service.gI().sendThongBaoOK(player,
                                "Boss Bang Hội (Tầng " + snap.stage + ")\n- Phase còn: " + snap.phasesLeft
                                + "\n- Tổng ST Bang: " + snap.totalDmgDealt);
                    } else {
                        GuildBossService.gI().startRun(player);
                    }
                    return true;

                case "bangchien": {
                    int tid = 0;
                    if (parts.length >= 2) {
                        tid = Math.max(0, Math.min(2, Integer.parseInt(parts[1])));
                    }
                    if (!ClanWarService.gI().joinTerritory(player, tid)) {
                        Service.gI().sendThongBaoOK(player,
                                "Bang Chiến Lãnh Địa #" + tid
                                + "\n- Đang mở: " + ClanWarService.gI().isWarOpen(tid)
                                + "\n- Khung giờ: " + ClanWarService.isWarWindowActive()
                                + " (Thứ 3/5/CN 21:15-22:00, cần có Bang)");
                    }
                    return true;
                }

                case "codex":
                    CodexService.gI().loadPlayerCache(player);
                    int pts = CodexService.gI().getTotalPoints(player);
                    Service.gI().sendThongBaoOK(player,
                            "Bách Khoa Toàn Thư (Codex)\n- Tổng điểm: " + pts + " điểm");
                    return true;

                case "bosstg":
                    if (parts.length >= 2 && "start".equalsIgnoreCase(parts[1]) && player.isAdmin()) {
                        int n = Math.max(1, Client.gI().getPlayers().size());
                        boolean ok = WorldBossCoopService.gI().startEvent(n);
                        Service.gI().sendThongBaoOK(player, ok
                                ? "Đã khởi động Boss Thế Giới Co-Op (online=" + n + ")!"
                                : "Không khởi động được (kiểm tra đang chạy sẵn hoặc thiếu map).");
                    } else {
                        WorldBossCoopService wb = WorldBossCoopService.gI();
                        Service.gI().sendThongBaoOK(player,
                                "Boss Thế Giới Co-Op\n- Đang mở: " + wb.isActive()
                                + "\n- Thanh máu còn: " + wb.getRemainingBars()
                                + "\n- HP thanh hiện tại: " + wb.getSyncedBarHp()
                                + "\n- Khiên pha: " + wb.isShieldActive());
                    }
                    return true;

                case "comeback":
                    ComebackBoostService.gI().onPlayerLogin(player);
                    Service.gI().sendThongBaoOK(player,
                            "Hỗ Trợ Trở Lại (Comeback)\n- Đang có buff: " + ComebackBoostService.gI().hasActiveBuff(player)
                            + "\n- Bậc buff: Tier " + ComebackBoostService.gI().getActiveBuffTier(player));
                    return true;

                case "dovui":
                    if (parts.length >= 2 && "start".equalsIgnoreCase(parts[1]) && player.isAdmin()) {
                        boolean ok = TriviaEventService.gI().startQuizSession("SOLO");
                        Service.gI().sendThongBaoOK(player, ok ? "Đã mở phiên Đố Vui SOLO!" : "Phiên Đố Vui đang chạy sẵn.");
                    } else {
                        Service.gI().sendThongBaoOK(player,
                                "Đố Vui & Mini-Event\n- Đang diễn ra: " + TriviaEventService.gI().isSessionActive()
                                + "\n- Admin gõ: dovui start");
                    }
                    return true;

                case "choden":
                    handleBlackMarket(player, parts);
                    return true;

                case "chuyensinh":
                    handleAscension(player, parts);
                    return true;

                case "detu2":
                    handlePet2(player, parts);
                    return true;

                case "tanthu":
                    if (parts.length >= 3 && "nhan".equalsIgnoreCase(parts[1])) {
                        int day = Integer.parseInt(parts[2]);
                        NewbieMentorService.ClaimResult cr = NewbieMentorService.gI().claimNewbieReward(player, day, "LOGIN");
                        Service.gI().sendThongBaoOK(player, cr.message);
                    } else {
                        NewbieMentorService.gI().ensureProgress(player);
                        Service.gI().sendThongBaoOK(player, NewbieMentorService.gI().formatNewbieSummary(player));
                    }
                    return true;

                case "vip":
                    if (parts.length >= 3 && "nhan".equalsIgnoreCase(parts[1])) {
                        int mid = Integer.parseInt(parts[2]);
                        VipMilestoneService.ServiceResult vr = VipMilestoneService.gI().claimMilestone(player, mid);
                        Service.gI().sendThongBaoOK(player, vr.message);
                    } else {
                        Service.gI().sendThongBaoOK(player, VipMilestoneService.gI().formatMilestonesSummary(player));
                    }
                    return true;

                case "code":
                    if (parts.length < 2) {
                        Service.gI().sendThongBao(player, "Cú pháp: code <MA_GIFTCODE> (thử: code TESTVIP2026)");
                        return true;
                    }
                    GiftCodeCampaignService.RedeemResult rr = GiftCodeCampaignService.gI()
                            .redeemCode(player, parts[1], "IN_GAME");
                    Service.gI().sendThongBaoOK(player, rr.message);
                    return true;

                case "plhnhanh": {
                    int rolls = parts.length >= 2 ? Integer.parseInt(parts[1]) : 10;
                    Item target = findFirstGearForPhaLe(player);
                    if (target == null) {
                        Service.gI().sendThongBao(player, "Không tìm thấy trang bị (áo/quần/găng/giày/rada) trong túi!");
                        return true;
                    }
                    CraftingBatchService.BatchResult br = CraftingBatchService.gI()
                            .batchPhaLeHoa(player, target, Math.max(1, Math.min(100, rolls)), 7);
                    Service.gI().sendThongBaoOK(player,
                            "Pha Lê Hóa Nhanh (" + target.template.name + ")\n"
                            + br.message + "\n- Lượt: " + br.attempts + " (" + br.startStar + " -> " + br.endStar + " sao)");
                    return true;
                }

                case "aura":
                    handleAura(player, parts);
                    return true;

                case "bi":
                    if (!player.isAdmin()) {
                        return false;
                    }
                    TelemetryBiService.gI().flushAllNow();
                    Service.gI().sendThongBaoOK(player, "Telemetry BI\n" + TelemetryBiService.gI().getHealthStats());
                    return true;

                default:
                    if (lower.equals("feature_help")) {
                        return handle(player, "helpnew");
                    }
                    return false;
            }
        } catch (NumberFormatException nfe) {
            Service.gI().sendThongBao(player, "Sai tham số số! Gõ helpnew để xem cú pháp.");
            return true;
        } catch (Exception ex) {
            Service.gI().sendThongBaoOK(player, "Lỗi test lệnh '" + cmd + "': " + ex.getMessage());
            return true;
        }
    }

    private static void handleBattlePass(Player player, String[] parts) {
        BattlePassService bp = BattlePassService.gI();
        if (parts.length >= 2 && "xp".equalsIgnoreCase(parts[1]) && player.isAdmin()) {
            boolean ok = bp.addXp(player, "ADMIN_TEST", 500, "adm-" + System.currentTimeMillis());
            Service.gI().sendThongBaoOK(player, ok ? "Đã cộng +500 XP Hộ Chiếu!" : "Chưa cộng được XP (kiểm tra mùa bp_season đang active).");
            return;
        }
        if (parts.length >= 2 && "vip".equalsIgnoreCase(parts[1])) {
            bp.unlockVipWithTicket(player);
            return;
        }
        if (parts.length >= 4 && "nhan".equalsIgnoreCase(parts[1])) {
            int lv = Integer.parseInt(parts[2]);
            bp.claimReward(player, lv, parts[3].toUpperCase());
            return;
        }
        BattlePassService.SeasonInfo season = bp.getActiveSeason();
        BattlePassService.ProgressInfo prog = bp.getProgress(player);
        if (season == null || prog == null) {
            Service.gI().sendThongBaoOK(player, "Hộ Chiếu chưa có mùa đang mở (bp_season.is_active=1).");
            return;
        }
        Service.gI().sendThongBaoOK(player,
                "Hộ Chiếu: " + season.name
                + "\n- Cấp: " + prog.level + "/" + season.maxLevel + " (" + prog.xp + " XP)"
                + "\n- VIP: " + (prog.vip ? "Đã mở" : "Chưa mở")
                + "\n- Lệnh: hochieu vip | hochieu nhan <lv> <free|vip>");
    }

    private static void handleSkhPity(Player player, String[] parts) {
        SkhPityService sp = SkhPityService.gI();
        if (parts.length >= 2 && "doi".equalsIgnoreCase(parts[1])) {
            sp.exchangeShardsForChest(player, "THAN_HUY_DIET");
        } else if (parts.length >= 2 && "test".equalsIgnoreCase(parts[1]) && player.isAdmin()) {
            boolean hit = sp.rollSkhOption251(player, "THAN_HUY_DIET");
            Service.gI().sendThongBaoOK(player,
                    (hit ? "TRÚNG Set Thần Hủy Diệt!\n" : "Trượt (đã tăng Pity)!\n")
                    + sp.formatStatus(player, "THAN_HUY_DIET"));
        } else {
            Service.gI().sendThongBaoOK(player, sp.formatStatus(player, "THAN_HUY_DIET"));
        }
    }

    private static void handleBlackMarket(Player player, String[] parts) {
        BlackMarketService bm = BlackMarketService.gI();
        if (parts.length >= 3 && "mua".equalsIgnoreCase(parts[1])) {
            int slot = Integer.parseInt(parts[2]);
            BlackMarketService.PurchaseResult pr = bm.purchase(player, 1, slot, 1, player.isAdmin());
            Service.gI().sendThongBaoOK(player, pr.message);
            return;
        }
        List<BlackMarketService.StockEntry> stocks = bm.getStockList(1);
        StringBuilder sb = new StringBuilder("Chợ Đen Cuối Tuần (Mở: ")
                .append(bm.isOpenNow() ? "CÓ" : "CHƯA — Admin mua test được").append(")\n");
        for (BlackMarketService.StockEntry e : stocks) {
            sb.append("Slot ").append(e.slotId).append(": Item #").append(e.itemId)
              .append(" x").append(e.itemQty).append(" | Còn ").append(e.remaining)
              .append(" | Giá ").append(e.priceAmount).append(" (loại ").append(e.priceType).append(")\n");
        }
        sb.append("Gõ: choden mua <slot>");
        Service.gI().sendThongBaoOK(player, sb.toString());
    }

    private static void handleAscension(Player player, String[] parts) {
        AscensionService asc = AscensionService.gI();
        if (parts.length >= 2 && "len".equalsIgnoreCase(parts[1])) {
            AscensionService.ActionResult ar = asc.ascend(player);
            Service.gI().sendThongBaoOK(player, ar.message);
            return;
        }
        AscensionService.AscensionState st = asc.getOrLoad(player.id);
        Service.gI().sendThongBaoOK(player,
                "Chuyển Sinh Vũ Trụ\n- Bậc: CS" + st.rebirthLevel
                + "\n- Điểm Thiên Phú: " + st.talentPoints
                + "\n- Lệnh: chuyensinh len");
    }

    private static void handlePet2(Player player, String[] parts) {
        PetEvolutionService p2 = PetEvolutionService.gI();
        if (parts.length >= 2 && "tienhoa".equalsIgnoreCase(parts[1])) {
            PetEvolutionService.ActionResult ar = p2.evolvePet(player);
            Service.gI().sendThongBaoOK(player, ar.message);
            return;
        }
        if (parts.length >= 2 && "thuctinh".equalsIgnoreCase(parts[1])) {
            PetEvolutionService.ActionResult ar = p2.awakenSkill5(player);
            Service.gI().sendThongBaoOK(player, ar.message);
            return;
        }
        PetEvolutionService.PetEvolutionState st = p2.getOrLoad(player.id);
        Service.gI().sendThongBaoOK(player,
                "Đệ Tử Tiến Hóa 2.0\n- Bậc tiến hóa: " + st.evoTier + "/3"
                + "\n- Gắn kết: Lv " + st.bondLevel + " (" + st.bondExp + " EXP)"
                + "\n- Chiêu 5: Lv " + st.awakeLevel + "/5"
                + "\n- Porata 4 fusion: " + PetEvolutionService.isPorata4Fusion(player)
                + "\n- Lệnh: detu2 tienhoa | detu2 thuctinh");
    }

    private static void handleAura(Player player, String[] parts) {
        if (parts.length < 2 || "list".equalsIgnoreCase(parts[1])) {
            Service.gI().sendThongBaoOK(player,
                    "=== 10 BỘ HÀO QUANG 3 LỚP (285–294 / 295–304 / 305–314) ===\n"
                    + "285: Bản Năng Vô Cực | 286: Bản Năng Hủy Diệt\n"
                    + "287: Siêu Xayda Thần Long | 288: Thần Kiếm Băng Giá\n"
                    + "289: Phượng Hoàng Lửa | 290: Lôi Thần Hắc Ám\n"
                    + "291: Long Hồn Ngọc Lục Bảo | 292: Thiên Sứ Thánh Quang\n"
                    + "293: Huyết Ma Chiến Thần | 294: Tinh Tú Vũ Trụ\n"
                    + "Dùng:\n"
                    + "- aura <285..294> (đủ 3 lớp, giữ khi đổi map)\n"
                    + "- aura <285..294> <0=sau|1=trước|2=vòng>\n"
                    + "- aura <305..314> (test vòng trận pháp)\n"
                    + "- aura mix <vòng 305..314> <sau 285..294> <trước 295..304>\n"
                    + "- aura pet on|off | aura combat on|off | aura save\n"
                    + "- aura auto | aura off");
            return;
        }
        String sub = parts[1];
        if ("save".equalsIgnoreCase(sub)) {
            player.auraPrefsDirty = true;
            PlayerAuraPrefsDAO.saveNow(player);
            Service.gI().sendThongBao(player, "Đã lưu cấu hình hào quang vào DB!");
            return;
        }
        if ("pet".equalsIgnoreCase(sub)) {
            if (parts.length < 3 || (!"on".equalsIgnoreCase(parts[2]) && !"off".equalsIgnoreCase(parts[2]))) {
                Service.gI().sendThongBao(player, "Dùng: aura pet on|off");
                return;
            }
            boolean enable = "on".equalsIgnoreCase(parts[2]);
            player.petAuraSync = enable;
            player.auraPrefsDirty = true;
            PlayerAuraPrefsDAO.saveNow(player);
            Service.gI().syncPetAura(player, true);
            Service.gI().sendThongBao(player, "Đã " + (enable ? "BẬT" : "TẮT") + " đồng bộ hào quang Đệ Tử và lưu DB.");
            return;
        }
        if ("combat".equalsIgnoreCase(sub)) {
            if (parts.length < 3 || (!"on".equalsIgnoreCase(parts[2]) && !"off".equalsIgnoreCase(parts[2]))) {
                Service.gI().sendThongBao(player, "Dùng: aura combat on|off");
                return;
            }
            boolean enable = "on".equalsIgnoreCase(parts[2]);
            player.dynamicCombatAura = enable;
            player.auraPrefsDirty = true;
            PlayerAuraPrefsDAO.saveNow(player);
            Service.gI().checkDynamicCombatAura(player);
            Service.gI().sendThongBao(player, "Đã " + (enable ? "BẬT" : "TẮT") + " Huyết Chiến (<30% HP -> #293) và lưu DB.");
            return;
        }
        if ("off".equalsIgnoreCase(sub) || "tat".equalsIgnoreCase(sub)) {
            player.hideEquipAura = true;
            player.combatSurgeActive = false;
            player.customAuraOverrideId = -1;
            player.customRingOverrideId = -1;
            player.customFrontOverrideId = -1;
            player.auraPrefsDirty = true;
            PlayerAuraPrefsDAO.saveNow(player);
            Service.gI().removeActiveCustomAura(player);
            Service.gI().sendThongBao(player, "Đã tắt hào quang trên nhân vật.");
            return;
        }
        if ("auto".equalsIgnoreCase(sub)) {
            player.customAuraOverrideId = -1;
            player.customRingOverrideId = -1;
            player.customFrontOverrideId = -1;
            player.hideEquipAura = false;
            player.combatSurgeActive = false;
            player.auraPrefsDirty = true;
            PlayerAuraPrefsDAO.saveNow(player);
            Service.gI().refreshEquipmentAura(player, true);
            if (player.activeEquipAuraId > 0) {
                Service.gI().sendThongBao(player, "Đã bật lại hào quang tự động theo trang bị / Top (#" + player.activeEquipAuraId + ").");
            } else {
                Service.gI().sendThongBao(player, "Đã chuyển về chế độ hào quang tự động (hiện chưa đủ điều kiện trang bị / Top 1–3).");
            }
            return;
        }
        if ("mix".equalsIgnoreCase(sub)) {
            if (parts.length < 5) {
                Service.gI().sendThongBao(player, "Dùng: aura mix <vòng 305..314> <sau 285..294> <trước 295..304>");
                return;
            }
            int ringId;
            int backId;
            int frontId;
            try {
                ringId = Integer.parseInt(parts[2]);
                backId = Integer.parseInt(parts[3]);
                frontId = Integer.parseInt(parts[4]);
            } catch (NumberFormatException e) {
                Service.gI().sendThongBao(player, "ID không hợp lệ. Dùng: aura mix <vòng 305..314> <sau 285..294> <trước 295..304>");
                return;
            }
            if (ringId < 305 || ringId > 314 || backId < 285 || backId > 294 || frontId < 295 || frontId > 304) {
                Service.gI().sendThongBao(player, "Giới hạn ID: vòng 305–314, sau 285–294, trước 295–304.");
                return;
            }
            player.customRingOverrideId = ringId;
            player.customAuraOverrideId = backId;
            player.customFrontOverrideId = frontId;
            player.hideEquipAura = false;
            player.combatSurgeActive = false;
            player.auraPrefsDirty = true;
            PlayerAuraPrefsDAO.saveNow(player);
            Service.gI().refreshEquipmentAura(player, true);
            Service.gI().sendThongBao(player,
                    "Đã phối hào quang 3 lớp: vòng #" + ringId + " + sau #" + backId + " + trước #" + frontId
                    + ". Gõ 'aura auto' hoặc 'aura off' để đổi.");
            return;
        }

        int effId;
        try {
            effId = Integer.parseInt(sub);
        } catch (NumberFormatException e) {
            Service.gI().sendThongBao(player, "Lệnh/ID hào quang không hợp lệ. Gõ 'aura list' để xem hướng dẫn.");
            return;
        }

        boolean isNewAura = effId >= 285 && effId <= 294;
        boolean isRingAura = effId >= 305 && effId <= 314;
        boolean isBt5Aura = player.isAdmin() && effId >= 315 && effId <= 317;
        boolean isBt5Ring = player.isAdmin() && effId >= 321 && effId <= 323;
        if (!isNewAura && !isRingAura && !isBt5Aura && !isBt5Ring && !player.isAdmin()) {
            Service.gI().sendThongBao(player, "Người chơi chỉ thử được ID hào quang 285–294 hoặc vòng 305–314.");
            return;
        }
        if (effId < 1) {
            Service.gI().sendThongBao(player, "ID hào quang không hợp lệ.");
            return;
        }

        if ((isRingAura || isBt5Ring) && parts.length < 3) {
            player.customAuraOverrideId = -1;
            player.customRingOverrideId = -1;
            player.customFrontOverrideId = -1;
            player.hideEquipAura = false;
            Service.gI().removeActiveCustomAura(player);
            Service.gI().removeEffAllPlayer(player);
            player.activeRingEffId = effId;
            Service.gI().sendEffAllPlayer(player, effId, 0, -1, 1);
            Service.gI().sendThongBao(player, "Đã bật vòng trận pháp #" + effId + " (layer 0). Gõ 'aura off' để tắt.");
            return;
        }

        if (isBt5Aura && parts.length < 3) {
            player.customAuraOverrideId = -1;
            player.customRingOverrideId = -1;
            player.customFrontOverrideId = -1;
            player.hideEquipAura = false;
            player.combatSurgeActive = false;
            Service.gI().removeActiveCustomAura(player);
            Service.gI().removeEffAllPlayer(player);
            Service.gI().sendCustomAuraToAll(player, effId);
            Service.gI().sendThongBao(player,
                    "Đã preview hào quang BT5 3 lớp #" + effId
                    + " (vòng #" + (effId + 6) + " + sau #" + effId + " + trước #" + (effId + 3)
                    + "). Gõ 'aura auto' hoặc 'aura off' để tắt.");
            return;
        }

        if (isNewAura && parts.length < 3) {
            player.customAuraOverrideId = effId;
            player.customRingOverrideId = -1;
            player.customFrontOverrideId = -1;
            player.hideEquipAura = false;
            player.combatSurgeActive = false;
            player.auraPrefsDirty = true;
            PlayerAuraPrefsDAO.saveNow(player);
            Service.gI().refreshEquipmentAura(player, true);
            Service.gI().sendThongBao(player,
                    "Đã bật hào quang 3 lớp #" + effId
                    + " (vòng #" + (effId + 20) + " + sau #" + effId + " + trước #" + (effId + 10)
                    + "). Gõ 'aura auto' hoặc 'aura off' để đổi.");
            return;
        }

        if (isNewAura) {
            int mode;
            try {
                mode = Integer.parseInt(parts[2]);
            } catch (NumberFormatException e) {
                Service.gI().sendThongBao(player, "Lớp không hợp lệ. Chọn 0=sau, 1=trước, 2=vòng.");
                return;
            }
            if (mode < 0 || mode > 2) {
                Service.gI().sendThongBao(player, "Lớp không hợp lệ. Chọn 0=sau, 1=trước, 2=vòng.");
                return;
            }
            player.customAuraOverrideId = -1;
            player.customRingOverrideId = -1;
            player.customFrontOverrideId = -1;
            player.hideEquipAura = false;
            Service.gI().removeActiveCustomAura(player);
            Service.gI().removeEffAllPlayer(player);
            if (mode == 0) {
                player.activeEquipAuraId = effId;
                Service.gI().sendEffAllPlayer(player, effId, 0, -1, 1);
                Service.gI().sendThongBao(player, "Đã xem lớp sau #" + effId + " (layer 0). Gõ 'aura off' để tắt.");
            } else if (mode == 1) {
                int frontId = effId + 10;
                player.activeFrontEffId = frontId;
                Service.gI().sendEffAllPlayer(player, frontId, 1, -1, 1);
                Service.gI().sendThongBao(player, "Đã xem lớp trước #" + frontId + " (layer 1). Gõ 'aura off' để tắt.");
            } else {
                int ringId = effId + 20;
                player.activeRingEffId = ringId;
                Service.gI().sendEffAllPlayer(player, ringId, 0, -1, 1);
                Service.gI().sendThongBao(player, "Đã xem vòng trận pháp #" + ringId + " (layer 0). Gõ 'aura off' để tắt.");
            }
            return;
        }

        int layer = 0;
        if (parts.length >= 3) {
            try {
                layer = Integer.parseInt(parts[2]) == 1 ? 1 : 0;
            } catch (NumberFormatException e) {
                Service.gI().sendThongBao(player, "Layer không hợp lệ. Chọn 0 hoặc 1.");
                return;
            }
        }
        player.customAuraOverrideId = -1;
        player.customRingOverrideId = -1;
        player.customFrontOverrideId = -1;
        player.hideEquipAura = false;
        Service.gI().removeActiveCustomAura(player);
        Service.gI().removeEffAllPlayer(player);
        if (layer == 1) {
            player.activeFrontEffId = effId;
        } else {
            player.activeEquipAuraId = effId;
        }
        Service.gI().sendEffAllPlayer(player, effId, layer, -1, 1);
        Service.gI().sendThongBao(player, "Đã bật hào quang #" + effId + " (layer " + layer + "). Gõ 'aura off' để tắt.");
    }

    private static Item findFirstGearForPhaLe(Player player) {
        if (player.inventory == null || player.inventory.itemsBag == null) {
            return null;
        }
        for (Item it : player.inventory.itemsBag) {
            if (it != null && it.isNotNullItem() && it.template != null && it.template.type >= 0 && it.template.type <= 4) {
                return it;
            }
        }
        return null;
    }
}
