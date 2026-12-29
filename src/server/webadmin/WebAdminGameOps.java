package server.webadmin;

import Bot.Bot;
import Bot.BotAttackplayer;
import Bot.BotGiaoDich;
import Bot.BotManager;
import Bot.BotPemQuai;
import Bot.BotSanBoss;
import Bot.NewBot;
import boss.Boss;
import boss.BossID;
import boss.Boss_Manager.AnTromManager;
import boss.Boss_Manager.BossManager;
import boss.Boss_Manager.BrolyManager;
import boss.Boss_Manager.ChristmasEventManager;
import boss.Boss_Manager.FinalBossManager;
import boss.Boss_Manager.GasDestroyManager;
import boss.Boss_Manager.HalloweenEventManager;
import boss.Boss_Manager.HungVuongEventManager;
import boss.Boss_Manager.LunarNewYearEventManager;
import boss.Boss_Manager.OtherBossManager;
import boss.Boss_Manager.RedRibbonHQManager;
import boss.Boss_Manager.SkillSummonedManager;
import boss.Boss_Manager.SnakeWayManager;
import boss.Boss_Manager.TreasureUnderSeaManager;
import boss.Boss_Manager.TrungThuEventManager;
import boss.Boss_Manager.YardartManager;
import clan.Clan;
import clan.ClanMember;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import consts.BossStatus;
import item.Item.ItemOption;
import map.Zone;
import map.service.ChangeMapService;
import map.service.MapService;
import player.Player;
import server.Client;
import server.DBConnecter;
import server.Manager;
import server.ServerManager;
import server.ServerNotify;
import services.ClanService;
import services.ItemService;
import services.ItemTimeService;
import services.PlayerService;
import services.Service;
import shop_ky_gui.ConsignItem;
import shop_ky_gui.ConsignShopManager;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Các phân hệ quản trị chuyên sâu dành riêng cho Ngọc Rồng Online:
 * 1. Quản Lý Boss Live (BossManager & các sub-managers)
 * 2. Hệ Thống Bot Ảo (Bot Up Quái, Bot Săn Boss, Bot Thương Nhân Giao Dịch Siêu Thị, Bot PK)
 * 3. Quản Lý Bang Hội (Clan DB + Manager.CLANS Live)
 * 4. Chợ Ký Gửi & Nhật Ký Giao Dịch (ConsignShopManager + history_transaction)
 * 5. Vận Hành Máy Chủ, Duyệt Nạp Thẻ/Bank, Thông Báo Đầu Game & Giải Đấu Siêu Hạng
 */
public final class WebAdminGameOps {

    private static final String[] NATURAL_BOT_NAMES = {
        "goku2k", "vegetavip", "gohan", "piccolo", "brolyssj", "kakalot", "cadic99",
        "songoku", "krillin", "trunks", "gotenks", "hitman", "jiren", "beerus",
        "zamasu", "vegito", "gogeta", "bardock", "raditz", "nappa", "cellmax",
        "frieza", "cooler", "kingcold", "yamcha", "tenshinhan", "bulma", "chichi",
        "bauvat", "trumkame", "xaydavip", "namecvip", "traidat01", "sanboss24h", "congdong"
    };

    private WebAdminGameOps() {
    }

    private static JsonObject ok(String msg, JsonObject extra, int[] outStatus) {
        JsonObject res = extra != null ? extra : new JsonObject();
        res.addProperty("status", "success");
        res.addProperty("message", msg);
        if (outStatus != null && outStatus.length > 0) outStatus[0] = 200;
        return res;
    }

    private static JsonObject err(int status, String msg, int[] outStatus) {
        JsonObject res = new JsonObject();
        res.addProperty("status", "error");
        res.addProperty("message", msg);
        if (outStatus != null && outStatus.length > 0) outStatus[0] = status;
        return res;
    }

    /**
     * Trả về null nếu action không thuộc nhóm GameOps để WebAdminApiHandler xử lý tiếp.
     */
    public static JsonObject tryExecute(String method, String action, JsonObject in, int adminUserId, String actor, int[] outStatus) {
        if (action == null || action.isEmpty()) {
            return null;
        }
        try {
            switch (action) {
                case "bosses_list":
                    return handleBossesList(in, outStatus);
                case "boss_action":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleBossAction(in, actor, outStatus);

                case "bots_list":
                    return handleBotsList(in, outStatus);
                case "bot_action":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleBotAction(in, actor, outStatus);

                case "clans_list":
                    return handleClansList(in, outStatus);
                case "clan_detail":
                    return handleClanDetail(in, outStatus);
                case "clan_save":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleClanSave(in, actor, outStatus);
                case "clan_member_action":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleClanMemberAction(in, actor, outStatus);
                case "clan_delete":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleClanDelete(in, actor, outStatus);

                case "consign_list":
                    return handleConsignList(in, outStatus);
                case "consign_action":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleConsignAction(in, actor, outStatus);
                case "trade_logs_list":
                    return handleTradeLogsList(in, outStatus);
                case "trade_logs_cleanup":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleTradeLogsCleanup(in, actor, outStatus);

                case "ops_overview":
                    return handleOpsOverview(in, outStatus);
                case "ops_update_rates":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleOpsUpdateRates(in, actor, outStatus);
                case "ops_login_notice_save":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleOpsLoginNoticeSave(in, actor, outStatus);
                case "ops_notify_save":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleOpsNotifySave(in, actor, outStatus);
                case "ops_notify_delete":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleOpsNotifyDelete(in, actor, outStatus);
                case "ops_payment_action":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleOpsPaymentAction(in, actor, outStatus);
                case "ops_super_rank_action":
                    if (!"POST".equals(method)) return err(405, "Phương thức không hợp lệ.", outStatus);
                    return handleOpsSuperRankAction(in, actor, outStatus);

                default:
                    return null;
            }
        } catch (Exception e) {
            return err(500, "Lỗi xử lý GameOps (" + action + "): " + e.getMessage(), outStatus);
        }
    }

    // =========================================================================
    // 1. QUẢN LÝ BOSS LIVE (BOSSES)
    // =========================================================================
    private static Map<String, List<Boss>> collectBossGroups() {
        Map<String, List<Boss>> groups = new LinkedHashMap<>();
        groups.put("Boss Thế Giới", BossManager.gI().getBosses());
        groups.put("Broly", BrolyManager.gI().getBosses());
        groups.put("Boss Cuối / Final", FinalBossManager.gI().getBosses());
        groups.put("Boss Khác", OtherBossManager.gI().getBosses());
        groups.put("Ăn Trộm", AnTromManager.gI().getBosses());
        groups.put("Yardart", YardartManager.gI().getBosses());
        groups.put("Phó Bản BĐKB", TreasureUnderSeaManager.gI().getBosses());
        groups.put("Phó Bản CDRD", SnakeWayManager.gI().getBosses());
        groups.put("Phó Bản Doanh Trại", RedRibbonHQManager.gI().getBosses());
        groups.put("Phó Bản Khí Gas", GasDestroyManager.gI().getBosses());
        groups.put("Sự Kiện Tết", LunarNewYearEventManager.gI().getBosses());
        groups.put("Sự Kiện Trung Thu", TrungThuEventManager.gI().getBosses());
        groups.put("Sự Kiện Halloween", HalloweenEventManager.gI().getBosses());
        groups.put("Sự Kiện Noel", ChristmasEventManager.gI().getBosses());
        groups.put("Sự Kiện Hùng Vương", HungVuongEventManager.gI().getBosses());
        groups.put("Đệ Triệu Hồi", SkillSummonedManager.gI().getBosses());
        return groups;
    }

    public static JsonObject collectBossSummary() {
        int total = 0;
        int aliveOnMap = 0;
        int resting = 0;
        if (ServerManager.isRunning) {
            try {
                Set<Integer> seenUids = new LinkedHashSet<>();
                for (List<Boss> list : collectBossGroups().values()) {
                    if (list == null) continue;
                    for (Boss b : new ArrayList<>(list)) {
                        if (b == null || b.data == null || b.data.length == 0) continue;
                        if (!seenUids.add(System.identityHashCode(b))) continue;
                        total++;
                        boolean isOnMap = (b.zone != null && !b.isDie() && b.bossStatus != BossStatus.REST && b.bossStatus != BossStatus.DIE);
                        if (isOnMap) {
                            aliveOnMap++;
                        } else {
                            resting++;
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        JsonObject summary = new JsonObject();
        summary.addProperty("total", total);
        summary.addProperty("alive_on_map", aliveOnMap);
        summary.addProperty("resting", resting);
        summary.addProperty("ratio_reward", (int) BossManager.ratioReward);
        return summary;
    }

    private static Player findOnlinePlayerByTarget(String target) {
        if (target == null) return null;
        String t = target.trim();
        if (t.isEmpty() || Client.gI() == null) return null;
        boolean allDigits = true;
        for (int i = 0; i < t.length(); i++) {
            if (!Character.isDigit(t.charAt(i))) {
                allDigits = false;
                break;
            }
        }
        if (allDigits) {
            try {
                long pid = Long.parseLong(t);
                Player byId = Client.gI().getPlayer(pid);
                if (byId != null) return byId;
                if (pid <= Integer.MAX_VALUE) {
                    Player byIntId = Client.gI().getPlayerByID((int) pid);
                    if (byIntId != null) return byIntId;
                }
            } catch (NumberFormatException ignored) {
            }
        }
        Player exact = Client.gI().getPlayer(t);
        if (exact != null) return exact;
        if (Client.gI().getPlayers() != null) {
            for (Player p : new ArrayList<>(Client.gI().getPlayers())) {
                if (p != null && p.name != null && p.name.equalsIgnoreCase(t)) {
                    return p;
                }
            }
        }
        return null;
    }

    private static Boss findBossByUid(int uid) {
        for (List<Boss> list : collectBossGroups().values()) {
            if (list == null) continue;
            for (Boss b : new ArrayList<>(list)) {
                if (b != null && System.identityHashCode(b) == uid) {
                    return b;
                }
            }
        }
        return null;
    }

    private static String mapNameSafe(int mapId) {
        try {
            if (Manager.MAP_TEMPLATES != null && mapId >= 0 && mapId < Manager.MAP_TEMPLATES.length && Manager.MAP_TEMPLATES[mapId] != null) {
                return Manager.MAP_TEMPLATES[mapId].name;
            }
        } catch (Exception ignored) {
        }
        return "Map #" + mapId;
    }

    private static JsonArray buildSpawnableBossCatalog() {
        int[][] entries = {
            {BossID.BLACK_GOKU, 1}, {BossID.CUMBER, 1}, {BossID.COOLER, 1}, {BossID.GOLDEN_FRIEZA, 1},
            {BossID.SIEU_BO_HUNG, 1}, {BossID.XEN_BO_HUNG, 1}, {BossID.FIDE, 1}, {BossID.BROLY, 1},
            {BossID.SUPER_BOJACK, 1}, {BossID.BOJACK, 1}, {BossID.TIEU_DOI_TRUONG, 1}, {BossID.TIEU_DOI_TRUONG_NM, 1},
            {BossID.KING_KONG, 1}, {BossID.ANDROID_14, 1}, {BossID.DR_KORE, 1}, {BossID.MABU_12H, 1},
            {BossID.SUPERBU, 1}, {BossID.BABY, 1}, {BossID.KUKU, 1}, {BossID.MAP_DAU_DINH, 1}, {BossID.RAMBO, 1},
            {BossID.AN_TROM, 1}, {BossID.SOI_HEC_QUYN1, 1}, {BossID.O_DO1, 1}, {BossID.RONG_NHI, 1},
            {BossID.ONG_GIA_NOEL, 1}, {BossID.SON_TINH, 1}, {BossID.THUY_TINH, 1}, {BossID.LAN_CON, 1}, {BossID.BIMA, 1}
        };
        String[] labels = {
            "Black Goku", "Cumber", "Cooler", "Golden Frieza",
            "Siêu Bọ Hung", "Xên Bọ Hung", "Fide Đại Ca", "Broly",
            "Super Bojack", "Bojack", "Tiểu Đội Trưởng (Xayda)", "Tiểu Đội Trưởng (Namek)",
            "King Kong (Pic/Poc)", "Android 14 (13/15)", "Dr. Korê & Android 19", "Mabư 12h",
            "Super Bư", "Baby Vegeta", "Kuku", "Mập Đầu Đinh", "Rambo",
            "Ăn Trộm", "Sói Hẹc Quyn", "Ở Dơ", "Rồng Nhí",
            "Ông Già Noel (Event)", "Sơn Tinh (Event)", "Thủy Tinh (Event)", "Lân Con (Event)", "Bí Ma Halloween (Event)"
        };
        JsonArray arr = new JsonArray();
        for (int i = 0; i < entries.length; i++) {
            JsonObject o = new JsonObject();
            o.addProperty("boss_id", entries[i][0]);
            o.addProperty("label", labels[i]);
            arr.add(o);
        }
        return arr;
    }

    private static JsonObject handleBossesList(JsonObject in, int[] outStatus) {
        String q = WebAdminCodec.getStr(in, "q", "").trim().toLowerCase();
        String stateFilter = WebAdminCodec.getStr(in, "state", "all").trim().toLowerCase();

        Set<Integer> seenUids = new LinkedHashSet<>();
        JsonArray rows = new JsonArray();
        int total = 0;
        int aliveOnMap = 0;
        int resting = 0;

        for (Map.Entry<String, List<Boss>> entry : collectBossGroups().entrySet()) {
            String groupName = entry.getKey();
            List<Boss> list = entry.getValue();
            if (list == null) continue;
            for (Boss b : new ArrayList<>(list)) {
                if (b == null || b.data == null || b.data.length == 0) continue;
                int uid = System.identityHashCode(b);
                if (!seenUids.add(uid)) continue;

                total++;
                int lvIdx = (b.currentLevel >= 0 && b.currentLevel < b.data.length) ? b.currentLevel : 0;
                String name = b.data[lvIdx].getName() != null ? b.data[lvIdx].getName() : (b.name != null ? b.name : ("Boss #" + b.id));
                short head = b.data[lvIdx].getOutfit() != null && b.data[lvIdx].getOutfit().length > 0 ? b.data[lvIdx].getOutfit()[0] : 0;
                String st = b.bossStatus != null ? b.bossStatus.name() : "REST";
                boolean isOnMap = (b.zone != null && !b.isDie() && b.bossStatus != BossStatus.REST && b.bossStatus != BossStatus.DIE);
                if (isOnMap) {
                    aliveOnMap++;
                } else {
                    resting++;
                }

                if ("alive".equals(stateFilter) && !isOnMap) continue;
                if ("rest".equals(stateFilter) && isOnMap) continue;

                String mapName = b.zone != null && b.zone.map != null ? b.zone.map.mapName : "";
                if (!q.isEmpty()) {
                    String hay = (name + " " + groupName + " " + mapName + " " + b.id).toLowerCase();
                    if (!hay.contains(q)) continue;
                }

                JsonObject row = new JsonObject();
                row.addProperty("uid", uid);
                row.addProperty("boss_id", (int) b.id);
                row.addProperty("group", groupName);
                row.addProperty("name", name);
                row.addProperty("head", (int) head);
                row.addProperty("level", lvIdx + 1);
                row.addProperty("max_level", b.data.length);
                row.addProperty("status", st);
                row.addProperty("is_on_map", isOnMap);
                row.addProperty("hp", b.nPoint != null ? b.nPoint.hp : 0L);
                row.addProperty("hp_max", b.nPoint != null ? b.nPoint.hpMax : 0L);
                row.addProperty("dame", b.nPoint != null ? b.nPoint.dame : 0L);
                row.addProperty("rest_left_sec", b.getRestLeftSeconds());
                row.addProperty("target_name", b.getTargetPlayerName());

                if (b.zone != null && b.zone.map != null) {
                    row.addProperty("map_id", b.zone.map.mapId);
                    row.addProperty("map_name", b.zone.map.mapName);
                    row.addProperty("zone_id", b.zone.zoneId);
                    row.addProperty("x", b.location != null ? b.location.x : 0);
                    row.addProperty("y", b.location != null ? b.location.y : 0);
                    row.addProperty("players_in_zone", b.zone.getNotBosses() != null ? b.zone.getNotBosses().size() : 0);
                } else {
                    row.addProperty("map_id", -1);
                    row.addProperty("map_name", "Chưa xuất hiện");
                    row.addProperty("zone_id", -1);
                    row.addProperty("x", 0);
                    row.addProperty("y", 0);
                    row.addProperty("players_in_zone", 0);
                }

                int[] joinIds = b.data[lvIdx].getMapJoin();
                List<String> defMaps = new ArrayList<>();
                if (joinIds != null) {
                    for (int i = 0; i < Math.min(4, joinIds.length); i++) {
                        defMaps.add(mapNameSafe(joinIds[i]) + " (#" + joinIds[i] + ")");
                    }
                    if (joinIds.length > 4) defMaps.add("+" + (joinIds.length - 4) + " map");
                }
                row.addProperty("default_maps", String.join(", ", defMaps));
                rows.add(row);
            }
        }

        JsonObject stats = new JsonObject();
        stats.addProperty("total", total);
        stats.addProperty("alive_on_map", aliveOnMap);
        stats.addProperty("resting", resting);
        stats.addProperty("ratio_reward", (int) BossManager.ratioReward);
        stats.addProperty("server_running", ServerManager.isRunning);

        JsonObject extra = new JsonObject();
        extra.add("stats", stats);
        extra.add("rows", rows);
        extra.add("spawnable", buildSpawnableBossCatalog());
        return ok("OK", extra, outStatus);
    }

    private static JsonObject handleBossAction(JsonObject in, String actor, int[] outStatus) {
        if (!ServerManager.isRunning) {
            return err(422, "Server Engine chưa khởi chạy hoàn tất.", outStatus);
        }
        String cmd = WebAdminCodec.getStr(in, "cmd", "").trim().toLowerCase();
        switch (cmd) {
            case "respawn": {
                int uid = WebAdminCodec.getInt(in, "uid", 0);
                Boss b = findBossByUid(uid);
                if (b == null) return err(404, "Không tìm thấy Boss trong bộ nhớ.", outStatus);
                String bName = b.data != null && b.data.length > 0 ? b.data[0].getName() : b.name;
                b.forceRespawnNow();
                WebAdminCodec.appendLog(actor, "bosses", "Gọi hồi sinh ngay Boss: " + bName);
                return ok("Đã kích hoạt gọi Boss '" + bName + "' xuất hiện ngay lập tức!", null, outStatus);
            }
            case "respawn_all_rest": {
                int count = 0;
                for (Boss b : new ArrayList<>(BossManager.gI().getBosses())) {
                    if (b != null && (b.bossStatus == BossStatus.REST || b.zone == null)) {
                        b.forceRespawnNow();
                        count++;
                    }
                }
                if (WebAdminCodec.getBool(in, "announce", true) && count > 0) {
                    ServerNotify.gI().notify("ADMIN vừa triệu hồi đồng loạt " + count + " Boss Thế Giới xuất hiện! Các chiến binh hãy sẵn sàng!");
                }
                WebAdminCodec.appendLog(actor, "bosses", "Gọi đồng loạt " + count + " Boss Thế Giới đang chờ");
                return ok("Đã gọi đồng loạt " + count + " Boss Thế Giới ra bản đồ!", null, outStatus);
            }
            case "leave": {
                int uid = WebAdminCodec.getInt(in, "uid", 0);
                Boss b = findBossByUid(uid);
                if (b == null) return err(404, "Không tìm thấy Boss trong bộ nhớ.", outStatus);
                String bName = b.name != null ? b.name : "Boss";
                b.leaveMapNew();
                WebAdminCodec.appendLog(actor, "bosses", "Thu hồi Boss rời map: " + bName);
                return ok("Đã thu hồi Boss '" + bName + "' về trạng thái chờ.", null, outStatus);
            }
            case "heal": {
                int uid = WebAdminCodec.getInt(in, "uid", 0);
                Boss b = findBossByUid(uid);
                if (b == null || b.nPoint == null) return err(404, "Không tìm thấy Boss.", outStatus);
                b.nPoint.hp = b.nPoint.hpMax;
                if (b.zone != null) {
                    PlayerService.gI().sendInfoHpMp(b);
                }
                WebAdminCodec.appendLog(actor, "bosses", "Hồi đầy 100% HP cho Boss: " + b.name);
                return ok("Đã hồi đầy 100% HP cho Boss '" + b.name + "'.", null, outStatus);
            }
            case "teleport": {
                int uid = WebAdminCodec.getInt(in, "uid", 0);
                int mapId = WebAdminCodec.getInt(in, "map_id", -1);
                int zoneId = WebAdminCodec.getInt(in, "zone_id", 0);
                Boss b = findBossByUid(uid);
                if (b == null) return err(404, "Không tìm thấy Boss.", outStatus);
                map.Map targetMap = MapService.gI().getMapById(mapId);
                if (targetMap == null || targetMap.zones == null || targetMap.zones.isEmpty()) {
                    return err(422, "Map ID #" + mapId + " không hợp lệ hoặc không có khu vực.", outStatus);
                }
                int zIdx = Math.max(0, Math.min(targetMap.zones.size() - 1, zoneId));
                Zone z = targetMap.zones.get(zIdx);
                b.teleportToZone(z);
                String bName = b.name != null && !b.name.isEmpty() ? b.name : (b.data[0].getName());
                if (WebAdminCodec.getBool(in, "announce", true)) {
                    ServerNotify.gI().notify("BOSS " + bName + " vừa giáng lâm tại " + targetMap.mapName + " khu " + z.zoneId + "!");
                }
                WebAdminCodec.appendLog(actor, "bosses", "Dịch chuyển Boss " + bName + " tới " + targetMap.mapName + " khu " + z.zoneId);
                return ok("Đã triệu hồi Boss '" + bName + "' tới " + targetMap.mapName + " (Khu " + z.zoneId + ")!", null, outStatus);
            }
            case "spawn":
            case "spawn_new": {
                int bossId = WebAdminCodec.getInt(in, "boss_id", 0);
                int count = Math.max(1, Math.min(10, WebAdminCodec.getInt(in, "count", 1)));
                int mapId = WebAdminCodec.getInt(in, "map_id", -1);
                int zoneId = WebAdminCodec.getInt(in, "zone_id", 0);
                Zone targetZone = null;
                if (mapId >= 0) {
                    map.Map targetMap = MapService.gI().getMapById(mapId);
                    if (targetMap == null || targetMap.zones == null || targetMap.zones.isEmpty()) {
                        return err(422, "Map ID #" + mapId + " không hợp lệ hoặc không có khu vực.", outStatus);
                    }
                    int zIdx = Math.max(0, Math.min(targetMap.zones.size() - 1, zoneId));
                    targetZone = targetMap.zones.get(zIdx);
                }
                int spawned = 0;
                String spawnedName = "Boss #" + bossId;
                for (int i = 0; i < count; i++) {
                    Boss created = BossManager.gI().createBoss(bossId);
                    if (created != null) {
                        if (created.data != null && created.data.length > 0 && created.data[0].getName() != null) {
                            spawnedName = created.data[0].getName();
                        }
                        if (targetZone != null) {
                            created.teleportToZone(targetZone);
                        } else {
                            created.forceRespawnNow();
                        }
                        spawned++;
                    }
                }
                if (spawned == 0) {
                    return err(422, "Không thể khởi tạo Boss ID " + bossId + ".", outStatus);
                }
                String locText = (targetZone != null && targetZone.map != null)
                        ? (" tại " + targetZone.map.mapName + " (Khu " + targetZone.zoneId + ")")
                        : " vào máy chủ";
                WebAdminCodec.appendLog(actor, "bosses", "Triệu hồi thêm " + spawned + "x " + spawnedName + locText);
                return ok("Đã triệu hồi thêm " + spawned + " Boss '" + spawnedName + "'" + locText + "!", null, outStatus);
            }
            case "pull_player": {
                int uid = WebAdminCodec.getInt(in, "uid", 0);
                String playerTarget = WebAdminCodec.getStr(in, "player_target", "").trim();
                boolean pullAll = WebAdminCodec.getBool(in, "pull_all", false) || "all_online".equalsIgnoreCase(playerTarget);

                Boss boss = findBossByUid(uid);
                if (boss == null) {
                    return err(404, "Không tìm thấy Boss trong bộ nhớ.", outStatus);
                }
                boolean bossOnMap = (boss.zone != null && boss.zone.map != null
                        && !boss.isDie()
                        && boss.bossStatus != BossStatus.REST
                        && boss.bossStatus != BossStatus.DIE);
                if (!bossOnMap) {
                    return err(422, "Boss hiện đang nghỉ, chưa xuất hiện trên bản đồ.", outStatus);
                }

                int lvIdx = (boss.data != null && boss.currentLevel >= 0 && boss.currentLevel < boss.data.length) ? boss.currentLevel : 0;
                String bName = (boss.name != null && !boss.name.isEmpty())
                        ? boss.name
                        : ((boss.data != null && boss.data.length > 0 && boss.data[lvIdx].getName() != null)
                                ? boss.data[lvIdx].getName()
                                : ("Boss #" + boss.id));

                Zone targetZone = boss.zone;
                int mapId = targetZone.map.mapId;
                String mapName = targetZone.map.mapName != null ? targetZone.map.mapName : ("Map #" + mapId);
                int zoneId = targetZone.zoneId;
                int mapW = targetZone.map.mapWidth > 200 ? targetZone.map.mapWidth : 800;
                int baseX = (boss.location != null && boss.location.x > 0) ? boss.location.x : 300;
                int baseY = (boss.location != null && boss.location.y > 0) ? boss.location.y : targetZone.map.yPhysicInTop(baseX, 100);

                if (pullAll) {
                    List<Player> snapshot = (Client.gI() != null && Client.gI().getPlayers() != null)
                            ? new ArrayList<>(Client.gI().getPlayers())
                            : new ArrayList<>();
                    int pulled = 0;
                    int skipped = 0;
                    Random rnd = new Random();
                    for (Player p : snapshot) {
                        if (p == null || p.beforeDispose || p.getSession() == null || !p.isPl()
                                || p.zone == null || p.isDie() || p.pvp != null || p.isPKDHVT || p.isMabuHold) {
                            skipped++;
                            continue;
                        }
                        int px = Math.max(60, Math.min(mapW - 60, baseX + (rnd.nextInt(121) - 60)));
                        try {
                            ChangeMapService.gI().changeMap(p, targetZone, px, baseY);
                            if (p.zone == targetZone) {
                                Service.gI().sendThongBao(p, "Admin đã kéo bạn tới Boss " + bName + " tại " + mapName + " (Khu " + zoneId + ")!");
                                pulled++;
                            } else {
                                skipped++;
                            }
                        } catch (Exception ignored) {
                            skipped++;
                        }
                    }
                    JsonObject extra = new JsonObject();
                    extra.addProperty("boss_uid", uid);
                    extra.addProperty("boss_name", bName);
                    extra.addProperty("map_id", mapId);
                    extra.addProperty("map_name", mapName);
                    extra.addProperty("zone_id", zoneId);
                    extra.addProperty("x", baseX);
                    extra.addProperty("y", baseY);
                    extra.addProperty("pull_all", true);
                    extra.addProperty("pulled_count", pulled);
                    extra.addProperty("skipped_count", skipped);
                    WebAdminCodec.appendLog(actor, "bosses", "Kéo toàn bộ người chơi online (" + pulled + " thành công, " + skipped + " bỏ qua) tới Boss " + bName + " tại " + mapName + " khu " + zoneId);
                    String msg = "Đã kéo " + pulled + " người chơi đang online tới Boss '" + bName + "' tại " + mapName + " (Khu " + zoneId + ")"
                            + (skipped > 0 ? " (bỏ qua " + skipped + " người chơi)" : "") + "!";
                    return ok(msg, extra, outStatus);
                }

                if (playerTarget.isEmpty()) {
                    return err(422, "Vui lòng nhập ID hoặc tên nhân vật đang online cần kéo.", outStatus);
                }
                Player targetPlayer = findOnlinePlayerByTarget(playerTarget);
                if (targetPlayer == null || targetPlayer.beforeDispose || targetPlayer.getSession() == null || !targetPlayer.isPl() || targetPlayer.zone == null) {
                    return err(404, "Không tìm thấy nhân vật '" + playerTarget + "' đang online trong game.", outStatus);
                }
                if (targetPlayer.isDie() || targetPlayer.pvp != null || targetPlayer.isPKDHVT || targetPlayer.isMabuHold) {
                    return err(422, "Không thể kéo nhân vật '" + targetPlayer.name + "' lúc này (đang tử vong, PVP, Đại Hội Võ Thuật hoặc bị giữ bởi Mabu).", outStatus);
                }
                ChangeMapService.gI().changeMap(targetPlayer, targetZone, baseX, baseY);
                if (targetPlayer.zone != targetZone) {
                    return err(422, "Không thể kéo nhân vật '" + targetPlayer.name + "' tới " + mapName + " (Khu " + zoneId + ") do chưa đủ điều kiện vào bản đồ hoặc đang giữ Ngọc Rồng Namếc.", outStatus);
                }
                Service.gI().sendThongBao(targetPlayer, "Admin đã kéo bạn tới Boss " + bName + " tại " + mapName + " (Khu " + zoneId + ")!");

                JsonObject extra = new JsonObject();
                extra.addProperty("boss_uid", uid);
                extra.addProperty("boss_name", bName);
                extra.addProperty("map_id", mapId);
                extra.addProperty("map_name", mapName);
                extra.addProperty("zone_id", zoneId);
                extra.addProperty("x", baseX);
                extra.addProperty("y", baseY);
                extra.addProperty("pull_all", false);
                extra.addProperty("pulled_count", 1);
                extra.addProperty("player_id", targetPlayer.id);
                extra.addProperty("player_name", targetPlayer.name);
                WebAdminCodec.appendLog(actor, "bosses", "Kéo người chơi '" + targetPlayer.name + "' (#" + targetPlayer.id + ") tới Boss " + bName + " tại " + mapName + " khu " + zoneId);
                return ok("Đã kéo nhân vật '" + targetPlayer.name + "' tới Boss '" + bName + "' tại " + mapName + " (Khu " + zoneId + ")!", extra, outStatus);
            }
            case "set_ratio": {
                int ratio = Math.max(0, Math.min(100, WebAdminCodec.getInt(in, "ratio_reward", 10)));
                BossManager.ratioReward = (byte) ratio;
                WebAdminCodec.appendLog(actor, "bosses", "Đặt tỉ lệ thưởng Boss ratioReward = " + ratio);
                return ok("Đã cập nhật tỉ lệ rơi thưởng Boss (ratioReward) = " + ratio + "!", null, outStatus);
            }
            default:
                return err(400, "Lệnh Boss không hợp lệ: " + cmd, outStatus);
        }
    }

    // =========================================================================
    // 2. HỆ THỐNG BOT ẢO LIVE (BOTS)
    // =========================================================================
    private static String botTypeLabel(int t) {
        return switch (t) {
            case 0 -> "Up Quái (Train Map)";
            case 1 -> "Thương Nhân (Siêu Thị)";
            case 2 -> "Săn Boss Tự Động";
            case 3 -> "PK Chiến Đấu";
            default -> "Loại " + t;
        };
    }

    private static JsonObject handleBotsList(JsonObject in, int[] outStatus) {
        String q = WebAdminCodec.getStr(in, "q", "").trim().toLowerCase();
        String typeFilter = WebAdminCodec.getStr(in, "bot_type", "").trim();

        List<Bot> snapshot;
        synchronized (BotManager.gI().bot) {
            snapshot = new ArrayList<>(BotManager.gI().bot);
        }
        int total = 0, trainCnt = 0, shopCnt = 0, bossCnt = 0, pkCnt = 0;
        JsonArray rows = new JsonArray();

        for (Bot b : snapshot) {
            if (b == null) continue;
            total++;
            int bt = b.getBotType();
            if (bt == 0) trainCnt++;
            else if (bt == 1) shopCnt++;
            else if (bt == 2) bossCnt++;
            else if (bt == 3) pkCnt++;

            if (!typeFilter.isEmpty() && !typeFilter.equals(String.valueOf(bt))) {
                continue;
            }
            String mapName = (b.zone != null && b.zone.map != null) ? b.zone.map.mapName : "Chưa vào map";
            if (!q.isEmpty()) {
                String hay = ((b.name != null ? b.name : "") + " " + mapName + " " + b.id).toLowerCase();
                if (!hay.contains(q)) continue;
            }

            JsonObject r = new JsonObject();
            r.addProperty("id", b.id);
            r.addProperty("name", b.name != null ? b.name : ("bot" + b.id));
            r.addProperty("head", (int) b.getHead());
            r.addProperty("gender", (int) b.gender);
            r.addProperty("bot_type", bt);
            r.addProperty("bot_type_label", botTypeLabel(bt));
            r.addProperty("power", b.nPoint != null ? b.nPoint.power : 0L);
            r.addProperty("hp", b.nPoint != null ? b.nPoint.hp : 0L);
            r.addProperty("dame", b.nPoint != null ? b.nPoint.dame : 0L);
            if (b.zone != null && b.zone.map != null) {
                r.addProperty("map_id", b.zone.map.mapId);
                r.addProperty("map_name", b.zone.map.mapName);
                r.addProperty("zone_id", b.zone.zoneId);
            } else {
                r.addProperty("map_id", -1);
                r.addProperty("map_name", "Đang chuyển khu");
                r.addProperty("zone_id", -1);
            }
            if (b.shop != null) {
                r.addProperty("trade_info", "Bán #" + b.shop.idItem + " đổi x" + b.shop.slot + " #" + b.shop.idItTd);
            } else {
                r.addProperty("trade_info", "");
            }
            rows.add(r);
        }

        JsonObject stats = new JsonObject();
        stats.addProperty("total", total);
        stats.addProperty("train", trainCnt);
        stats.addProperty("shop", shopCnt);
        stats.addProperty("boss", bossCnt);
        stats.addProperty("pk", pkCnt);

        JsonObject extra = new JsonObject();
        extra.add("stats", stats);
        extra.add("rows", rows);
        return ok("OK", extra, outStatus);
    }

    private static JsonObject handleBotAction(JsonObject in, String actor, int[] outStatus) {
        if (!ServerManager.isRunning) {
            return err(422, "Server Engine chưa khởi chạy hoàn tất.", outStatus);
        }
        String cmd = WebAdminCodec.getStr(in, "cmd", "").trim().toLowerCase();
        switch (cmd) {
            case "spawn": {
                int type = Math.max(0, Math.min(3, WebAdminCodec.getInt(in, "bot_type", 0)));
                int count = Math.max(1, Math.min(100, WebAdminCodec.getInt(in, "count", 5)));
                String prefix = WebAdminCodec.getStr(in, "name_prefix", "").trim();
                long minPow = Math.max(1000L, WebAdminCodec.getLong(in, "min_power", 5_000_000L));
                minPow = Math.min(minPow, Long.MAX_VALUE / 4L);
                long minMaxPow = minPow > Long.MAX_VALUE - 1000L ? Long.MAX_VALUE : minPow + 1000L;
                long maxPow = Math.max(minMaxPow, WebAdminCodec.getLong(in, "max_power", 80_000_000L));
                maxPow = Math.min(maxPow, Long.MAX_VALUE / 2L);
                int targetMapId = WebAdminCodec.getInt(in, "map_id", -1);

                BotGiaoDich tradeTemplate = null;
                if (type == 1) {
                    int sellItem = WebAdminCodec.getInt(in, "sell_item_id", 457);
                    int buyItem = WebAdminCodec.getInt(in, "buy_item_id", 16);
                    int rate = Math.max(1, WebAdminCodec.getInt(in, "trade_rate", 1));
                    tradeTemplate = new BotGiaoDich(sellItem, buyItem, rate);
                }

                NewBot nb = NewBot.gI();
                nb.LoadPart();
                if (nb.MAXPART <= 0) {
                    return err(500, "Không tải được dữ liệu cải trang (Part) cho Bot.", outStatus);
                }

                Random rnd = new Random();
                int created = 0;
                for (int i = 0; i < count; i++) {
                    int gender = rnd.nextInt(3);
                    int partIdx = nb.getIndex(gender);
                    short head = (short) NewBot.PARTBOT[partIdx][0];
                    short leg = (short) NewBot.PARTBOT[partIdx][1];
                    short body = (short) NewBot.PARTBOT[partIdx][2];
                    short flag = Manager.FLAGS_BAGS.isEmpty()
                            ? 0
                            : (short) Manager.FLAGS_BAGS.get(rnd.nextInt(Manager.FLAGS_BAGS.size())).id;

                    String bName;
                    if (!prefix.isEmpty()) {
                        bName = prefix + (rnd.nextInt(8999) + 1000);
                    } else {
                        bName = NATURAL_BOT_NAMES[rnd.nextInt(NATURAL_BOT_NAMES.length)] + (rnd.nextInt(899) + 100);
                    }
                    if (bName.length() > 14) bName = bName.substring(0, 14);

                    BotGiaoDich shopCopy = tradeTemplate != null ? new BotGiaoDich(tradeTemplate) : null;
                    Bot b;
                    if (type == 3) {
                        b = new BotAttackplayer(head, body, leg, type, bName, flag);
                    } else {
                        b = new Bot(head, body, leg, type, bName, shopCopy, flag);
                    }
                    b.mo1 = new BotPemQuai(b);
                    b.boss = new BotSanBoss(b);
                    if (shopCopy != null) {
                        shopCopy.bot = b;
                    }

                    long pow = (maxPow > minPow)
                            ? ThreadLocalRandom.current().nextLong(minPow, maxPow)
                            : minPow;
                    b.gender = (byte) gender;
                    b.nPoint.limitPower = 8;
                    b.nPoint.power = pow;
                    b.nPoint.tiemNang = pow > (Long.MAX_VALUE / 2L) ? Long.MAX_VALUE : (pow * 2L);
                    b.nPoint.dameg = 450_000 + rnd.nextInt(350_000);
                    b.nPoint.dame = b.nPoint.dameg;
                    b.nPoint.mpg = 600_000;
                    b.nPoint.mpMax = 600_000;
                    b.nPoint.mp = 600_000;
                    b.nPoint.hpg = 650_000;
                    b.nPoint.hpMax = 650_000;
                    b.nPoint.hp = 650_000;
                    b.nPoint.maxStamina = 20_000;
                    b.nPoint.stamina = 20_000;
                    b.nPoint.critg = 12;
                    b.nPoint.defg = 50;
                    b.charms.tdThuHut = System.currentTimeMillis() + (30L * 24 * 60 * 60 * 1000L);

                    b.leakSkill();
                    if (targetMapId >= 0) {
                        Zone z = b.getRandomZone(targetMapId);
                        if (z != null) {
                            ChangeMapService.gI().goToMap(b, z);
                            z.load_Me_To_Another(b);
                            b.mo1.lastTimeChanM = System.currentTimeMillis();
                        } else {
                            b.joinMap();
                        }
                    } else {
                        b.joinMap();
                    }

                    for (int s = 0; s < 60; s++) {
                        b.inventory.itemsBag.add(ItemService.gI().createItemNull());
                    }
                    synchronized (BotManager.gI().bot) {
                        BotManager.gI().bot.add(b);
                    }
                    created++;
                }

                String msg = "Đã tạo & thả trực tiếp " + created + " Bot (" + botTypeLabel(type) + ") vào máy chủ!";
                WebAdminCodec.appendLog(actor, "bots", msg);
                return ok(msg, null, outStatus);
            }
            case "teleport": {
                long botId = WebAdminCodec.getLong(in, "id", -1L);
                int mapId = WebAdminCodec.getInt(in, "map_id", -1);
                int zoneId = WebAdminCodec.getInt(in, "zone_id", 0);
                map.Map m = MapService.gI().getMapById(mapId);
                if (m == null || m.zones.isEmpty()) return err(422, "Map ID #" + mapId + " không hợp lệ.", outStatus);
                Zone z = m.zones.get(Math.max(0, Math.min(m.zones.size() - 1, zoneId)));
                List<Bot> snapTeleport;
                synchronized (BotManager.gI().bot) {
                    snapTeleport = new ArrayList<>(BotManager.gI().bot);
                }
                for (Bot b : snapTeleport) {
                    if (b != null && b.id == botId) {
                        ChangeMapService.gI().goToMap(b, z);
                        z.load_Me_To_Another(b);
                        return ok("Đã chuyển Bot '" + b.name + "' sang " + m.mapName + " (Khu " + z.zoneId + ").", null, outStatus);
                    }
                }
                return err(404, "Không tìm thấy Bot #" + botId + ".", outStatus);
            }
            case "remove": {
                long botId = WebAdminCodec.getLong(in, "id", -1L);
                Bot target = null;
                synchronized (BotManager.gI().bot) {
                    for (Bot b : BotManager.gI().bot) {
                        if (b != null && b.id == botId) {
                            target = b;
                            BotManager.gI().bot.remove(b);
                            break;
                        }
                    }
                }
                if (target != null) {
                    try {
                        if (target.zone != null) ChangeMapService.gI().exitMap(target);
                    } catch (Exception ignored) {
                    }
                    WebAdminCodec.appendLog(actor, "bots", "Xóa Bot: " + target.name);
                    return ok("Đã gỡ Bot '" + target.name + "' khỏi bản đồ.", null, outStatus);
                }
                return err(404, "Không tìm thấy Bot #" + botId + ".", outStatus);
            }
            case "clear_all": {
                String filterType = WebAdminCodec.getStr(in, "bot_type", "").trim();
                List<Bot> toRemove = new ArrayList<>();
                synchronized (BotManager.gI().bot) {
                    for (Bot b : new ArrayList<>(BotManager.gI().bot)) {
                        if (b == null) continue;
                        if (!filterType.isEmpty() && !filterType.equals(String.valueOf(b.getBotType()))) continue;
                        BotManager.gI().bot.remove(b);
                        toRemove.add(b);
                    }
                }
                for (Bot b : toRemove) {
                    try {
                        if (b.zone != null) ChangeMapService.gI().exitMap(b);
                    } catch (Exception ignored) {
                    }
                }
                int removed = toRemove.size();
                WebAdminCodec.appendLog(actor, "bots", "Giải tán " + removed + " Bot khỏi máy chủ");
                return ok("Đã giải tán " + removed + " Bot khỏi máy chủ!", null, outStatus);
            }
            default:
                return err(400, "Lệnh Bot không hợp lệ: " + cmd, outStatus);
        }
    }

    // =========================================================================
    // 3. QUẢN LÝ BANG HỘI (CLANS)
    // =========================================================================
    private static Clan findRuntimeClan(int clanId) {
        if (!ServerManager.isRunning || Manager.CLANS == null) return null;
        for (Clan c : new ArrayList<>(Manager.CLANS)) {
            if (c != null && c.id == clanId) return c;
        }
        return null;
    }

    private static JsonArray parseClanMembersRaw(String rawMembers) {
        JsonArray outer = WebAdminCodec.parseArray(rawMembers);
        JsonArray members = new JsonArray();
        for (int i = 0; i < outer.size(); i++) {
            JsonElement el = outer.get(i);
            JsonObject mObj = null;
            if (el.isJsonObject()) {
                mObj = el.getAsJsonObject();
            } else if (el.isJsonPrimitive()) {
                mObj = WebAdminCodec.parseObject(el.getAsString());
            }
            if (mObj == null || !mObj.has("id")) continue;
            int pid = WebAdminCodec.getInt(mObj, "id", 0);
            JsonObject clean = new JsonObject();
            clean.addProperty("id", pid);
            clean.addProperty("name", WebAdminCodec.getStr(mObj, "name", "Player #" + pid));
            clean.addProperty("head", WebAdminCodec.getInt(mObj, "head", 0));
            clean.addProperty("body", WebAdminCodec.getInt(mObj, "body", 0));
            clean.addProperty("leg", WebAdminCodec.getInt(mObj, "leg", 0));
            clean.addProperty("role", WebAdminCodec.getInt(mObj, "role", 2));
            clean.addProperty("power", WebAdminCodec.getLong(mObj, "power", 0L));
            clean.addProperty("donate", WebAdminCodec.getInt(mObj, "donate", 0));
            clean.addProperty("receive_donate", WebAdminCodec.getInt(mObj, "receive_donate", 0));
            clean.addProperty("member_point", WebAdminCodec.getInt(mObj, "member_point", 0));
            clean.addProperty("clan_point", WebAdminCodec.getInt(mObj, "clan_point", 0));
            clean.addProperty("join_time", WebAdminCodec.getLong(mObj, "join_time", 0L));
            clean.addProperty("ask_pea_time", WebAdminCodec.getLong(mObj, "ask_pea_time", 0L));
            clean.addProperty("is_online", ServerManager.isRunning && Client.gI().getPlayerByID(pid) != null);
            members.add(clean);
        }
        return members;
    }

    private static String encodeClanMembersRaw(JsonArray members) {
        JsonArray outer = new JsonArray();
        for (int i = 0; i < members.size(); i++) {
            JsonObject m = members.get(i).getAsJsonObject();
            JsonObject d = new JsonObject();
            d.addProperty("id", WebAdminCodec.getInt(m, "id", 0));
            d.addProperty("name", WebAdminCodec.getStr(m, "name", ""));
            d.addProperty("head", WebAdminCodec.getInt(m, "head", 0));
            d.addProperty("body", WebAdminCodec.getInt(m, "body", 0));
            d.addProperty("leg", WebAdminCodec.getInt(m, "leg", 0));
            d.addProperty("role", WebAdminCodec.getInt(m, "role", 2));
            d.addProperty("donate", WebAdminCodec.getInt(m, "donate", 0));
            d.addProperty("receive_donate", WebAdminCodec.getInt(m, "receive_donate", 0));
            d.addProperty("member_point", WebAdminCodec.getInt(m, "member_point", 0));
            d.addProperty("clan_point", WebAdminCodec.getInt(m, "clan_point", 0));
            d.addProperty("join_time", WebAdminCodec.getLong(m, "join_time", 0L));
            d.addProperty("ask_pea_time", WebAdminCodec.getLong(m, "ask_pea_time", 0L));
            d.addProperty("power", WebAdminCodec.getLong(m, "power", 0L));
            outer.add(WebAdminCodec.GSON.toJson(d));
        }
        return WebAdminCodec.GSON.toJson(outer);
    }

    private static JsonObject handleClansList(JsonObject in, int[] outStatus) throws SQLException {
        String q = WebAdminCodec.getStr(in, "q", "").trim();
        try (Connection con = DBConnecter.getConnectionServer()) {
            JsonArray flags = new JsonArray();
            Map<Integer, JsonObject> flagMap = new HashMap<>();
            try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT id, NAME, icon_id FROM flag_bag ORDER BY id ASC")) {
                while (rs.next()) {
                    JsonObject f = new JsonObject();
                    int fid = rs.getInt("id");
                    f.addProperty("id", fid);
                    f.addProperty("name", rs.getString("NAME"));
                    f.addProperty("icon_id", rs.getInt("icon_id"));
                    flags.add(f);
                    flagMap.put(fid, f);
                }
            }

            String sql = "SELECT id, NAME, NAME_2, slogan, img_id, power_point, max_member, clan_point, LEVEL, members, create_time, thanhTichBDKB FROM clan "
                    + (!q.isEmpty() ? "WHERE NAME LIKE ? OR slogan LIKE ? " : "")
                    + "ORDER BY LEVEL DESC, clan_point DESC, id ASC LIMIT 200";
            JsonArray rows = new JsonArray();
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                if (!q.isEmpty()) {
                    ps.setString(1, "%" + q + "%");
                    ps.setString(2, "%" + q + "%");
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        int cid = rs.getInt("id");
                        int imgId = rs.getInt("img_id");
                        JsonArray members = parseClanMembersRaw(rs.getString("members"));
                        String leaderName = "Chưa rõ";
                        int leaderHead = 0;
                        int onlineCnt = 0;
                        long sumMemberPower = 0L;
                        for (int i = 0; i < members.size(); i++) {
                            JsonObject m = members.get(i).getAsJsonObject();
                            sumMemberPower += WebAdminCodec.getLong(m, "power", 0L);
                            if (WebAdminCodec.getBool(m, "is_online", false)) onlineCnt++;
                            if (WebAdminCodec.getInt(m, "role", 2) == 0) {
                                leaderName = WebAdminCodec.getStr(m, "name", leaderName);
                                leaderHead = WebAdminCodec.getInt(m, "head", 0);
                            }
                        }
                        Clan liveClan = findRuntimeClan(cid);
                        JsonObject r = new JsonObject();
                        r.addProperty("id", cid);
                        r.addProperty("NAME", rs.getString("NAME"));
                        r.addProperty("NAME_2", rs.getString("NAME_2") != null ? rs.getString("NAME_2") : "");
                        r.addProperty("slogan", rs.getString("slogan") != null ? rs.getString("slogan") : "");
                        r.addProperty("img_id", imgId);
                        JsonObject fl = flagMap.get(imgId);
                        r.addProperty("flag_icon_id", fl != null ? WebAdminCodec.getInt(fl, "icon_id", -1) : -1);
                        r.addProperty("flag_name", fl != null ? WebAdminCodec.getStr(fl, "name", "Cờ #" + imgId) : ("Cờ #" + imgId));
                        long dbPower = rs.getLong("power_point");
                        r.addProperty("power_point", dbPower > 0 ? dbPower : sumMemberPower);
                        r.addProperty("max_member", rs.getInt("max_member"));
                        r.addProperty("member_count", liveClan != null ? liveClan.members.size() : members.size());
                        r.addProperty("online_count", liveClan != null ? liveClan.membersInGame.size() : onlineCnt);
                        r.addProperty("clan_point", liveClan != null ? liveClan.capsuleClan : rs.getInt("clan_point"));
                        r.addProperty("LEVEL", liveClan != null ? liveClan.level : rs.getInt("LEVEL"));
                        r.addProperty("leader_name", leaderName);
                        r.addProperty("leader_head", leaderHead);
                        r.addProperty("thanhTichBDKB", rs.getString("thanhTichBDKB"));
                        Timestamp ct = rs.getTimestamp("create_time");
                        r.addProperty("create_time", ct != null ? fmt.format(ct) : "");
                        rows.add(r);
                    }
                }
            }

            JsonObject extra = new JsonObject();
            extra.add("rows", rows);
            extra.add("flags", flags);
            return ok("OK", extra, outStatus);
        }
    }

    private static JsonObject handleClanDetail(JsonObject in, int[] outStatus) throws SQLException {
        int id = WebAdminCodec.getInt(in, "id", -1);
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM clan WHERE id = ? LIMIT 1")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return err(404, "Không tìm thấy Bang hội #" + id + ".", outStatus);
                JsonObject clanObj = new JsonObject();
                clanObj.addProperty("id", rs.getInt("id"));
                clanObj.addProperty("NAME", rs.getString("NAME"));
                clanObj.addProperty("NAME_2", rs.getString("NAME_2") != null ? rs.getString("NAME_2") : "");
                clanObj.addProperty("slogan", rs.getString("slogan") != null ? rs.getString("slogan") : "");
                clanObj.addProperty("img_id", rs.getInt("img_id"));
                clanObj.addProperty("power_point", rs.getLong("power_point"));
                clanObj.addProperty("max_member", rs.getInt("max_member"));
                clanObj.addProperty("clan_point", rs.getInt("clan_point"));
                clanObj.addProperty("LEVEL", rs.getInt("LEVEL"));
                clanObj.addProperty("thanhTichBDKB", rs.getString("thanhTichBDKB"));
                clanObj.add("members", parseClanMembersRaw(rs.getString("members")));

                JsonObject extra = new JsonObject();
                extra.add("clan", clanObj);
                return ok("OK", extra, outStatus);
            }
        }
    }

    private static JsonObject handleClanSave(JsonObject in, String actor, int[] outStatus) throws SQLException {
        int id = WebAdminCodec.getInt(in, "id", -1);
        String name = WebAdminCodec.getStr(in, "NAME", "").trim();
        String name2 = WebAdminCodec.getStr(in, "NAME_2", "").trim();
        String slogan = WebAdminCodec.getStr(in, "slogan", "").trim();
        int imgId = WebAdminCodec.getInt(in, "img_id", 0);
        int level = Math.max(1, Math.min(30, WebAdminCodec.getInt(in, "LEVEL", 1)));
        int maxMem = Math.max(10, Math.min(50, WebAdminCodec.getInt(in, "max_member", 10)));
        int clanPoint = Math.max(0, WebAdminCodec.getInt(in, "clan_point", 0));
        long powerPoint = Math.max(0L, WebAdminCodec.getLong(in, "power_point", 0L));

        if (id < 0 || name.isEmpty()) return err(422, "Tên Bang hội không hợp lệ.", outStatus);
        if (name2.length() > 4) name2 = name2.substring(0, 4);

        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(
                     "UPDATE clan SET NAME=?, NAME_2=?, slogan=?, img_id=?, LEVEL=?, max_member=?, clan_point=?, power_point=? WHERE id=? LIMIT 1")) {
            ps.setString(1, name);
            ps.setString(2, name2);
            ps.setString(3, slogan);
            ps.setInt(4, imgId);
            ps.setInt(5, level);
            ps.setInt(6, maxMem);
            ps.setInt(7, clanPoint);
            ps.setLong(8, powerPoint);
            ps.setInt(9, id);
            ps.executeUpdate();
        }

        Clan live = findRuntimeClan(id);
        if (live != null) {
            live.name = name;
            live.name2 = name2;
            live.slogan = slogan;
            live.imgId = imgId;
            live.level = level;
            live.maxMember = (byte) maxMem;
            live.capsuleClan = clanPoint;
            live.powerPoint = powerPoint;
            for (Player p : new ArrayList<>(live.membersInGame)) {
                if (p != null) {
                    Service.gI().sendFlagBag(p);
                }
            }
        }

        WebAdminCodec.appendLog(actor, "clans", "Cập nhật Bang hội #" + id + " (" + name + ", Lv." + level + ", Capsule " + clanPoint + ")");
        return ok("Đã lưu thông tin Bang hội '" + name + "' (& đồng bộ bộ nhớ Server).", null, outStatus);
    }

    private static JsonObject handleClanMemberAction(JsonObject in, String actor, int[] outStatus) throws SQLException {
        int clanId = WebAdminCodec.getInt(in, "clan_id", -1);
        int memberId = WebAdminCodec.getInt(in, "member_id", -1);
        String subCmd = WebAdminCodec.getStr(in, "cmd", "").trim().toLowerCase();
        if (clanId < 0 || memberId <= 0) return err(422, "Thông tin Bang hoặc Thành viên không hợp lệ.", outStatus);

        try (Connection con = DBConnecter.getConnectionServer()) {
            String rawMembers;
            try (PreparedStatement ps = con.prepareStatement("SELECT members FROM clan WHERE id = ? LIMIT 1")) {
                ps.setInt(1, clanId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return err(404, "Không tìm thấy Bang hội #" + clanId + ".", outStatus);
                    rawMembers = rs.getString("members");
                }
            }

            JsonArray members = parseClanMembersRaw(rawMembers);
            Clan live = findRuntimeClan(clanId);

            if ("set_role".equals(subCmd)) {
                int newRole = Math.max(0, Math.min(2, WebAdminCodec.getInt(in, "role", 2)));
                JsonObject leaderObj = null;
                for (int i = 0; i < members.size(); i++) {
                    JsonObject m = members.get(i).getAsJsonObject();
                    int pid = WebAdminCodec.getInt(m, "id", 0);
                    if (newRole == 0 && WebAdminCodec.getInt(m, "role", 2) == 0 && pid != memberId) {
                        m.addProperty("role", 1); // Hạ Bang chủ cũ xuống Phó bang
                    }
                    if (pid == memberId) {
                        m.addProperty("role", newRole);
                    }
                    if (WebAdminCodec.getInt(m, "role", 2) == 0) {
                        leaderObj = m;
                    }
                }
                if (live != null) {
                    synchronized (live) {
                        for (ClanMember cm : live.members) {
                            if (cm == null) continue;
                            if (newRole == 0 && cm.role == 0 && cm.id != memberId) {
                                cm.role = 1;
                                Player prevLeaderPl = Client.gI().getPlayerByID(cm.id);
                                if (prevLeaderPl != null && prevLeaderPl.clan == live && prevLeaderPl.clanMember != null) {
                                    prevLeaderPl.clanMember.role = 1;
                                }
                            }
                            if (cm.id == memberId) {
                                cm.role = (byte) newRole;
                                Player targetPl = Client.gI().getPlayerByID(memberId);
                                if (targetPl != null && targetPl.clan == live && targetPl.clanMember != null) {
                                    targetPl.clanMember.role = (byte) newRole;
                                }
                            }
                        }
                    }
                    live.sendMyClanForAllMember();
                }
                String leaderStr;
                if (leaderObj != null) {
                    JsonArray leaderArr = new JsonArray();
                    leaderArr.add(WebAdminCodec.getInt(leaderObj, "id", 0));
                    leaderArr.add(WebAdminCodec.getStr(leaderObj, "name", ""));
                    leaderArr.add(WebAdminCodec.getInt(leaderObj, "head", 0));
                    leaderArr.add(WebAdminCodec.getInt(leaderObj, "body", 0));
                    leaderArr.add(WebAdminCodec.getInt(leaderObj, "leg", 0));
                    leaderStr = leaderArr.toString();
                } else {
                    leaderStr = "[0,0,0,0,0]";
                }
                try (PreparedStatement up = con.prepareStatement("UPDATE clan SET members = ?, thongTinLeader = ? WHERE id = ? LIMIT 1")) {
                    up.setString(1, encodeClanMembersRaw(members));
                    up.setString(2, leaderStr);
                    up.setInt(3, clanId);
                    up.executeUpdate();
                }
                WebAdminCodec.appendLog(actor, "clans", "Đổi chức vụ thành viên #" + memberId + " trong Bang #" + clanId + " -> role " + newRole);
                return ok("Đã cập nhật chức vụ thành viên #" + memberId + ".", null, outStatus);
            } else if ("kick_member".equals(subCmd)) {
                JsonArray kept = new JsonArray();
                boolean found = false;
                boolean wasLeader = false;
                for (int i = 0; i < members.size(); i++) {
                    JsonObject m = members.get(i).getAsJsonObject();
                    if (WebAdminCodec.getInt(m, "id", 0) == memberId) {
                        found = true;
                        if (WebAdminCodec.getInt(m, "role", 2) == 0) wasLeader = true;
                        continue;
                    }
                    kept.add(m);
                }
                if (!found) {
                    return err(404, "Không tìm thấy thành viên #" + memberId + " trong Bang hội #" + clanId + ".", outStatus);
                }
                int promotedLeaderId = -1;
                String leaderStr = null;
                if (wasLeader) {
                    if (kept.size() > 0) {
                        JsonObject newLeaderObj = kept.get(0).getAsJsonObject();
                        newLeaderObj.addProperty("role", 0);
                        promotedLeaderId = WebAdminCodec.getInt(newLeaderObj, "id", -1);
                        JsonArray leaderArr = new JsonArray();
                        leaderArr.add(WebAdminCodec.getInt(newLeaderObj, "id", 0));
                        leaderArr.add(WebAdminCodec.getStr(newLeaderObj, "name", ""));
                        leaderArr.add(WebAdminCodec.getInt(newLeaderObj, "head", 0));
                        leaderArr.add(WebAdminCodec.getInt(newLeaderObj, "body", 0));
                        leaderArr.add(WebAdminCodec.getInt(newLeaderObj, "leg", 0));
                        leaderStr = leaderArr.toString();
                    } else {
                        leaderStr = "[0,0,0,0,0]";
                    }
                }
                if (wasLeader) {
                    try (PreparedStatement up = con.prepareStatement("UPDATE clan SET members = ?, thongTinLeader = ? WHERE id = ? LIMIT 1");
                         PreparedStatement upPl = con.prepareStatement("UPDATE player SET clan_id = -1 WHERE id = ? AND clan_id = ?")) {
                        up.setString(1, encodeClanMembersRaw(kept));
                        up.setString(2, leaderStr);
                        up.setInt(3, clanId);
                        up.executeUpdate();
                        upPl.setInt(1, memberId);
                        upPl.setInt(2, clanId);
                        upPl.executeUpdate();
                    }
                } else {
                    try (PreparedStatement up = con.prepareStatement("UPDATE clan SET members = ? WHERE id = ? LIMIT 1");
                         PreparedStatement upPl = con.prepareStatement("UPDATE player SET clan_id = -1 WHERE id = ? AND clan_id = ?")) {
                        up.setString(1, encodeClanMembersRaw(kept));
                        up.setInt(2, clanId);
                        up.executeUpdate();
                        upPl.setInt(1, memberId);
                        upPl.setInt(2, clanId);
                        upPl.executeUpdate();
                    }
                }
                if (live != null) {
                    Player kickedPlayer = null;
                    synchronized (live) {
                        live.members.removeIf(cm -> cm != null && cm.id == memberId);
                        if (wasLeader) {
                            boolean leaderAssigned = false;
                            for (ClanMember cm : live.members) {
                                if (cm.role == Clan.LEADER && cm.id != promotedLeaderId) {
                                    cm.role = Clan.MEMBER;
                                }
                                if (promotedLeaderId > 0 && cm.id == promotedLeaderId) {
                                    cm.role = Clan.LEADER;
                                    leaderAssigned = true;
                                }
                            }
                            if (!leaderAssigned && !live.members.isEmpty()) {
                                live.members.get(0).role = Clan.LEADER;
                            }
                            ClanMember liveLeader = live.getLeader();
                            if (liveLeader != null && liveLeader.id > 0) {
                                Player onlLeader = Client.gI().getPlayerByID(liveLeader.id);
                                if (onlLeader != null && onlLeader.clan == live && onlLeader.clanMember != null) {
                                    onlLeader.clanMember.role = Clan.LEADER;
                                }
                            }
                        }
                        Player onl = Client.gI().getPlayerByID(memberId);
                        if (onl != null && onl.clan == live) {
                            live.membersInGame.remove(onl);
                            onl.clan = null;
                            onl.clanMember = null;
                            kickedPlayer = onl;
                        }
                    }
                    if (kickedPlayer != null) {
                        ClanService.gI().sendMyClan(kickedPlayer);
                        ClanService.gI().sendClanId(kickedPlayer);
                        Service.gI().sendFlagBag(kickedPlayer);
                        ItemTimeService.gI().removeTextDoanhTrai(kickedPlayer);
                    }
                    live.sendMyClanForAllMember();
                }
                WebAdminCodec.appendLog(actor, "clans", "Đuổi thành viên #" + memberId + " khỏi Bang #" + clanId);
                return ok("Đã mời thành viên #" + memberId + " rời khỏi Bang hội.", null, outStatus);
            }
            return err(400, "Thao tác thành viên Bang không hợp lệ.", outStatus);
        }
    }

    private static JsonObject handleClanDelete(JsonObject in, String actor, int[] outStatus) throws SQLException {
        int id = WebAdminCodec.getInt(in, "id", -1);
        if (id < 0) return err(422, "ID Bang hội không hợp lệ.", outStatus);

        Clan live = findRuntimeClan(id);
        if (live != null) {
            for (Player p : new ArrayList<>(live.membersInGame)) {
                if (p != null) {
                    p.clan = null;
                    p.clanMember = null;
                    Service.gI().sendFlagBag(p);
                    Service.gI().sendThongBao(p, "Bang hội của bạn đã bị giải tán bởi Admin.");
                }
            }
            Manager.CLANS.remove(live);
        }

        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement p1 = con.prepareStatement("UPDATE player SET clan_id = -1 WHERE clan_id = ?");
             PreparedStatement p2 = con.prepareStatement("DELETE FROM clan WHERE id = ?")) {
            p1.setInt(1, id);
            p1.executeUpdate();
            p2.setInt(1, id);
            p2.executeUpdate();
        }
        WebAdminCodec.appendLog(actor, "clans", "Giải tán Bang hội #" + id);
        return ok("Đã giải tán hoàn toàn Bang hội #" + id + ".", null, outStatus);
    }

    // =========================================================================
    // 4. CHỢ KÝ GỬI & NHẬT KÝ GIAO DỊCH (MARKET & TRADE LOGS)
    // =========================================================================
    private static JsonObject handleConsignList(JsonObject in, int[] outStatus) throws SQLException {
        String q = WebAdminCodec.getStr(in, "q", "").trim().toLowerCase();
        String statusFilter = WebAdminCodec.getStr(in, "state", "all").trim().toLowerCase();

        try (Connection con = DBConnecter.getConnectionServer()) {
            Map<Integer, String> optMap = new HashMap<>();
            try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT id, NAME FROM item_option_template")) {
                while (rs.next()) optMap.put(rs.getInt("id"), rs.getString("NAME"));
            }

            List<JsonObject> rawItems = new ArrayList<>();
            Set<Integer> itemIds = new LinkedHashSet<>();
            Set<Integer> sellerIds = new LinkedHashSet<>();

            if (ServerManager.isRunning && ConsignShopManager.gI().listItem != null && !ConsignShopManager.gI().listItem.isEmpty()) {
                for (ConsignItem ci : new ArrayList<>(ConsignShopManager.gI().listItem)) {
                    if (ci == null) continue;
                    JsonObject o = new JsonObject();
                    o.addProperty("id", ci.id);
                    o.addProperty("player_id", ci.player_sell);
                    o.addProperty("tab", (int) ci.tab);
                    o.addProperty("item_id", (int) ci.itemId);
                    o.addProperty("gold", ci.goldSell);
                    o.addProperty("gem", ci.gemSell);
                    o.addProperty("quantity", ci.quantity);
                    o.addProperty("is_up_top", ci.isUpTop);
                    o.addProperty("is_buy", ci.isBuy ? 1 : 0);
                    JsonArray opts = new JsonArray();
                    if (ci.options != null) {
                        for (ItemOption io : ci.options) {
                            if (io == null) continue;
                            int oid = io.optionTemplate != null ? io.optionTemplate.id : 0;
                            String tpl = optMap.getOrDefault(oid, "Option #" + oid);
                            JsonObject oo = new JsonObject();
                            oo.addProperty("id", oid);
                            oo.addProperty("param", io.param);
                            oo.addProperty("label", WebAdminCodec.formatOptionName(tpl, io.param));
                            opts.add(oo);
                        }
                    }
                    o.add("options", opts);
                    rawItems.add(o);
                    itemIds.add((int) ci.itemId);
                    sellerIds.add(ci.player_sell);
                }
            } else {
                try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT * FROM shop_ky_gui ORDER BY id DESC LIMIT 300")) {
                    while (rs.next()) {
                        JsonObject o = new JsonObject();
                        int iid = rs.getInt("item_id");
                        int pid = rs.getInt("player_id");
                        o.addProperty("id", rs.getInt("id"));
                        o.addProperty("player_id", pid);
                        o.addProperty("tab", rs.getInt("tab"));
                        o.addProperty("item_id", iid);
                        o.addProperty("gold", rs.getInt("gold"));
                        o.addProperty("gem", rs.getInt("gem"));
                        o.addProperty("quantity", rs.getInt("quantity"));
                        o.addProperty("is_up_top", rs.getInt("isUpTop"));
                        o.addProperty("is_buy", rs.getInt("isBuy"));
                        JsonArray rawOpt = WebAdminCodec.parseArray(rs.getString("itemOption"));
                        JsonArray opts = new JsonArray();
                        for (int i = 0; i < rawOpt.size(); i++) {
                            if (!rawOpt.get(i).isJsonObject()) continue;
                            JsonObject ro = rawOpt.get(i).getAsJsonObject();
                            int oid = WebAdminCodec.getInt(ro, "id", 0);
                            int prm = WebAdminCodec.getInt(ro, "param", 0);
                            String tpl = optMap.getOrDefault(oid, "Option #" + oid);
                            JsonObject oo = new JsonObject();
                            oo.addProperty("id", oid);
                            oo.addProperty("param", prm);
                            oo.addProperty("label", WebAdminCodec.formatOptionName(tpl, prm));
                            opts.add(oo);
                        }
                        o.add("options", opts);
                        rawItems.add(o);
                        itemIds.add(iid);
                        sellerIds.add(pid);
                    }
                }
            }

            Map<Integer, String> itemNames = new HashMap<>();
            Map<Integer, Integer> itemIcons = new HashMap<>();
            if (!itemIds.isEmpty()) {
                StringBuilder sb = new StringBuilder("SELECT id, NAME, icon_id FROM item_template WHERE id IN (");
                int idx = 0;
                for (Integer id : itemIds) {
                    if (idx++ > 0) sb.append(',');
                    sb.append(id);
                }
                sb.append(')');
                try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sb.toString())) {
                    while (rs.next()) {
                        itemNames.put(rs.getInt("id"), rs.getString("NAME"));
                        itemIcons.put(rs.getInt("id"), rs.getInt("icon_id"));
                    }
                }
            }

            Map<Integer, String> sellerNames = new HashMap<>();
            Map<Integer, Integer> sellerHeads = new HashMap<>();
            if (!sellerIds.isEmpty()) {
                StringBuilder sb = new StringBuilder("SELECT id, name, head FROM player WHERE id IN (");
                int idx = 0;
                for (Integer id : sellerIds) {
                    if (idx++ > 0) sb.append(',');
                    sb.append(id);
                }
                sb.append(')');
                try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery(sb.toString())) {
                    while (rs.next()) {
                        sellerNames.put(rs.getInt("id"), rs.getString("name"));
                        sellerHeads.put(rs.getInt("id"), rs.getInt("head"));
                    }
                }
            }

            String[] tabLabels = {"Áo Quần", "Găng Tay", "Phụ Kiện", "Linh Tinh", "Khác"};
            int total = 0, sellingCnt = 0, soldCnt = 0, goldCnt = 0, gemCnt = 0;
            JsonArray rows = new JsonArray();

            for (JsonObject o : rawItems) {
                total++;
                int isBuy = WebAdminCodec.getInt(o, "is_buy", 0);
                int gold = WebAdminCodec.getInt(o, "gold", -1);
                int gem = WebAdminCodec.getInt(o, "gem", -1);
                if (isBuy == 1) soldCnt++; else sellingCnt++;
                if (gold > 0) goldCnt++;
                if (gem > 0) gemCnt++;

                if ("selling".equals(statusFilter) && isBuy == 1) continue;
                if ("sold".equals(statusFilter) && isBuy == 0) continue;

                int iid = WebAdminCodec.getInt(o, "item_id", 0);
                int pid = WebAdminCodec.getInt(o, "player_id", 0);
                String iName = itemNames.getOrDefault(iid, "Item #" + iid);
                String sName = sellerNames.getOrDefault(pid, "Player #" + pid);
                int tabIdx = Math.max(0, Math.min(tabLabels.length - 1, WebAdminCodec.getInt(o, "tab", 0)));

                if (!q.isEmpty()) {
                    String hay = (iName + " " + sName + " " + iid + " " + pid).toLowerCase();
                    if (!hay.contains(q)) continue;
                }

                o.addProperty("item_name", iName);
                o.addProperty("icon_id", itemIcons.getOrDefault(iid, -1));
                o.addProperty("seller_name", sName);
                o.addProperty("seller_head", sellerHeads.getOrDefault(pid, 0));
                o.addProperty("tab_label", tabLabels[tabIdx]);
                rows.add(o);
            }

            JsonObject stats = new JsonObject();
            stats.addProperty("total", total);
            stats.addProperty("selling", sellingCnt);
            stats.addProperty("sold", soldCnt);
            stats.addProperty("gold_items", goldCnt);
            stats.addProperty("gem_items", gemCnt);

            JsonObject extra = new JsonObject();
            extra.add("stats", stats);
            extra.add("rows", rows);
            return ok("OK", extra, outStatus);
        }
    }

    private static JsonObject handleConsignAction(JsonObject in, String actor, int[] outStatus) throws SQLException {
        String cmd = WebAdminCodec.getStr(in, "cmd", "").trim().toLowerCase();
        try (Connection con = DBConnecter.getConnectionServer()) {
            switch (cmd) {
                case "delete_item": {
                    int id = WebAdminCodec.getInt(in, "id", -1);
                    if (ServerManager.isRunning && ConsignShopManager.gI().listItem != null) {
                        ConsignShopManager.gI().listItem.removeIf(it -> it != null && it.id == id);
                    }
                    try (PreparedStatement ps = con.prepareStatement("DELETE FROM shop_ky_gui WHERE id = ?")) {
                        ps.setInt(1, id);
                        ps.executeUpdate();
                    }
                    WebAdminCodec.appendLog(actor, "market", "Gỡ vật phẩm ký gửi #" + id + " khỏi Chợ Ký Gửi");
                    return ok("Đã gỡ vật phẩm ký gửi #" + id + " khỏi cả Bộ nhớ & Database.", null, outStatus);
                }
                case "clear_sold": {
                    int removed = 0;
                    if (ServerManager.isRunning && ConsignShopManager.gI().listItem != null) {
                        int before = ConsignShopManager.gI().listItem.size();
                        ConsignShopManager.gI().listItem.removeIf(it -> it != null && it.isBuy);
                        removed = before - ConsignShopManager.gI().listItem.size();
                    }
                    try (PreparedStatement ps = con.prepareStatement("DELETE FROM shop_ky_gui WHERE isBuy = 1")) {
                        int dbDel = ps.executeUpdate();
                        if (removed == 0) removed = dbDel;
                    }
                    WebAdminCodec.appendLog(actor, "market", "Dọn dẹp " + removed + " đơn ký gửi đã bán");
                    return ok("Đã dọn dẹp " + removed + " món ký gửi đã bán.", null, outStatus);
                }
                case "save_snapshot": {
                    if (ServerManager.isRunning) {
                        ConsignShopManager.gI().save();
                    }
                    return ok("Đã lưu đồng bộ danh sách Chợ Ký Gửi từ RAM xuống Database!", null, outStatus);
                }
                default:
                    return err(400, "Thao tác Chợ Ký Gửi không hợp lệ.", outStatus);
            }
        }
    }

    private static JsonObject handleTradeLogsList(JsonObject in, int[] outStatus) throws SQLException {
        String q = WebAdminCodec.getStr(in, "q", "").trim();
        int page = Math.max(1, WebAdminCodec.getInt(in, "page", 1));
        int perPage = 25;
        int offset = (page - 1) * perPage;

        try (Connection con = DBConnecter.getConnectionServer()) {
            String where = !q.isEmpty() ? "WHERE player_1 LIKE ? OR player_2 LIKE ? OR item_player_1 LIKE ? OR item_player_2 LIKE ? " : "";
            long total = 0;
            try (PreparedStatement cps = con.prepareStatement("SELECT COUNT(*) FROM history_transaction " + where)) {
                if (!q.isEmpty()) {
                    String kw = "%" + q + "%";
                    cps.setString(1, kw); cps.setString(2, kw); cps.setString(3, kw); cps.setString(4, kw);
                }
                try (ResultSet rs = cps.executeQuery()) {
                    if (rs.next()) total = rs.getLong(1);
                }
            }

            JsonArray rows = new JsonArray();
            SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT id, player_1, player_2, item_player_1, item_player_2, bag_1_before_tran, bag_2_before_tran, bag_1_after_tran, bag_2_after_tran, time_tran "
                            + "FROM history_transaction " + where + "ORDER BY id DESC LIMIT " + perPage + " OFFSET " + offset)) {
                if (!q.isEmpty()) {
                    String kw = "%" + q + "%";
                    ps.setString(1, kw); ps.setString(2, kw); ps.setString(3, kw); ps.setString(4, kw);
                }
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        JsonObject r = new JsonObject();
                        r.addProperty("id", rs.getInt("id"));
                        r.addProperty("player_1", rs.getString("player_1"));
                        r.addProperty("player_2", rs.getString("player_2"));
                        r.addProperty("item_player_1", rs.getString("item_player_1"));
                        r.addProperty("item_player_2", rs.getString("item_player_2"));
                        r.addProperty("bag_1_before_tran", rs.getString("bag_1_before_tran"));
                        r.addProperty("bag_2_before_tran", rs.getString("bag_2_before_tran"));
                        r.addProperty("bag_1_after_tran", rs.getString("bag_1_after_tran"));
                        r.addProperty("bag_2_after_tran", rs.getString("bag_2_after_tran"));
                        Timestamp t = rs.getTimestamp("time_tran");
                        r.addProperty("time_tran", t != null ? fmt.format(t) : "");
                        rows.add(r);
                    }
                }
            }

            JsonObject extra = new JsonObject();
            extra.add("rows", rows);
            extra.addProperty("total", total);
            extra.addProperty("page", page);
            extra.addProperty("per_page", perPage);
            return ok("OK", extra, outStatus);
        }
    }

    private static JsonObject handleTradeLogsCleanup(JsonObject in, String actor, int[] outStatus) throws SQLException {
        int days = Math.max(0, WebAdminCodec.getInt(in, "days", 7));
        if (days == 0 && !WebAdminCodec.getBool(in, "confirm_wipe_all", false)) {
            return err(422, "Để xóa toàn bộ lịch sử giao dịch (days=0), vui lòng truyền xác nhận confirm_wipe_all=true.", outStatus);
        }
        try (Connection con = DBConnecter.getConnectionServer()) {
            int deleted;
            if (days == 0) {
                try (Statement st = con.createStatement()) {
                    deleted = st.executeUpdate("DELETE FROM history_transaction");
                }
            } else {
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM history_transaction WHERE time_tran < DATE_SUB(NOW(), INTERVAL ? DAY)")) {
                    ps.setInt(1, days);
                    deleted = ps.executeUpdate();
                }
            }
            WebAdminCodec.appendLog(actor, "market", "Dọn " + deleted + " bản ghi lịch sử giao dịch (cũ hơn " + days + " ngày)");
            return ok("Đã dọn dẹp " + deleted + " bản ghi lịch sử giao dịch.", null, outStatus);
        }
    }

    // =========================================================================
    // 5. VẬN HÀNH MÁY CHỦ, DUYỆT NẠP THẺ/BANK & ĐẤU TRƯỜNG SIÊU HẠNG (OPS)
    // =========================================================================
    private static JsonArray rsToSimpleArray(ResultSet rs) throws SQLException {
        JsonArray arr = new JsonArray();
        ResultSetMetaData md = rs.getMetaData();
        int cols = md.getColumnCount();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        while (rs.next()) {
            JsonObject o = new JsonObject();
            for (int i = 1; i <= cols; i++) {
                String lbl = md.getColumnLabel(i);
                int t = md.getColumnType(i);
                Object v = rs.getObject(i);
                if (v == null) o.add(lbl, JsonNull.INSTANCE);
                else if (v instanceof Number) {
                    if (t == Types.DECIMAL || t == Types.DOUBLE || t == Types.FLOAT) o.addProperty(lbl, ((Number) v).doubleValue());
                    else o.addProperty(lbl, ((Number) v).longValue());
                } else if (v instanceof Timestamp) o.addProperty(lbl, fmt.format((Timestamp) v));
                else o.addProperty(lbl, String.valueOf(v));
            }
            arr.add(o);
        }
        return arr;
    }

    private static void reloadManagerNotify(Connection con) throws SQLException {
        List<String> loaded = new ArrayList<>();
        try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT name, text FROM notify ORDER BY id DESC")) {
            while (rs.next()) {
                loaded.add(rs.getString("name") + "<>" + rs.getString("text"));
            }
        }
        Manager.NOTIFY = new CopyOnWriteArrayList<>(loaded);
    }

    private static String maskSecret(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        if (raw.length() <= 4) {
            return "****";
        }
        return "*".repeat(raw.length() - 4) + raw.substring(raw.length() - 4);
    }

    private static JsonObject handleOpsOverview(JsonObject in, int[] outStatus) throws SQLException {
        try (Connection con = DBConnecter.getConnectionServer()) {
            JsonObject rates = new JsonObject();
            rates.addProperty("rate_exp", (int) Manager.RATE_EXP_SERVER);
            rates.addProperty("max_per_ip", Manager.MAX_PER_IP);
            rates.addProperty("max_player", Manager.MAX_PLAYER);
            rates.addProperty("wait_login_sec", (int) Manager.SECOND_WAIT_LOGIN);
            rates.addProperty("test_mode", Manager.TEST);
            rates.addProperty("notify_loaded_count", Manager.NOTIFY != null ? Manager.NOTIFY.size() : 0);

            JsonArray notifies = new JsonArray();
            try (Statement st = con.createStatement(); ResultSet rs = st.executeQuery("SELECT id, name, text FROM notify ORDER BY id DESC LIMIT 50")) {
                notifies = rsToSimpleArray(rs);
            }

            JsonArray cards = new JsonArray();
            long totalCardSuccess = 0L;
            long pendingCards = 0L;
            try (Statement st = con.createStatement()) {
                try (ResultSet rs = st.executeQuery("SELECT COALESCE(SUM(CASE WHEN status = 1 THEN amount ELSE 0 END), 0), COALESCE(SUM(CASE WHEN status = 0 THEN 1 ELSE 0 END), 0) FROM napthe")) {
                    if (rs.next()) {
                        totalCardSuccess = rs.getLong(1);
                        pendingCards = rs.getLong(2);
                    }
                }
                try (ResultSet rs = st.executeQuery("SELECT id, user_nap, telco, serial, code, amount, status, request_id, created_at FROM napthe ORDER BY id DESC LIMIT 80")) {
                    cards = rsToSimpleArray(rs);
                    for (int i = 0; i < cards.size(); i++) {
                        JsonElement el = cards.get(i);
                        if (el != null && el.isJsonObject()) {
                            JsonObject cardObj = el.getAsJsonObject();
                            if (cardObj.has("serial") && !cardObj.get("serial").isJsonNull()) {
                                cardObj.addProperty("serial", maskSecret(cardObj.get("serial").getAsString()));
                            }
                            if (cardObj.has("code") && !cardObj.get("code").isJsonNull()) {
                                cardObj.addProperty("code", maskSecret(cardObj.get("code").getAsString()));
                            }
                        }
                    }
                }
            } catch (SQLException ignored) {
            }

            JsonArray banks = new JsonArray();
            long totalBankSuccess = 0L;
            long pendingBanks = 0L;
            try (Statement st = con.createStatement()) {
                try (ResultSet rs = st.executeQuery("SELECT COALESCE(SUM(CASE WHEN is_credited = 1 THEN amount ELSE 0 END), 0), COALESCE(SUM(CASE WHEN is_credited = 0 THEN 1 ELSE 0 END), 0) FROM bank_transfers")) {
                    if (rs.next()) {
                        totalBankSuccess = rs.getLong(1);
                        pendingBanks = rs.getLong(2);
                    }
                }
                try (ResultSet rs = st.executeQuery("SELECT id, transaction_id, username, amount, description, status, sender_bank_name, is_credited, created_at FROM bank_transfers ORDER BY id DESC LIMIT 80")) {
                    banks = rsToSimpleArray(rs);
                }
            } catch (SQLException ignored) {
            }

            JsonArray superRanks = new JsonArray();
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery(
                         "SELECT sr.id, sr.player_id, sr.name, sr.rank, sr.ticket, sr.win, sr.lose, COALESCE(p.head, 0) AS head "
                                 + "FROM super_rank sr LEFT JOIN player p ON p.id = sr.player_id ORDER BY sr.rank ASC, sr.id ASC LIMIT 80")) {
                superRanks = rsToSimpleArray(rs);
            } catch (SQLException ignored) {
            }

            JsonArray topWhis = new JsonArray();
            try (Statement st = con.createStatement();
                 ResultSet rs = st.executeQuery("SELECT id, name, head, thachdauwhis, point_sukien, point_maydam FROM player ORDER BY thachdauwhis DESC, point_sukien DESC LIMIT 20")) {
                topWhis = rsToSimpleArray(rs);
            } catch (SQLException ignored) {
            }

            JsonObject payStats = new JsonObject();
            payStats.addProperty("total_card_vnd", totalCardSuccess);
            payStats.addProperty("pending_cards", pendingCards);
            payStats.addProperty("total_bank_vnd", totalBankSuccess);
            payStats.addProperty("pending_banks", pendingBanks);

            JsonObject loginNotice = new JsonObject();
            loginNotice.addProperty("enabled", Manager.LOGIN_NOTICE_ENABLED);
            loginNotice.addProperty("content", Manager.LOGIN_NOTICE_TEXT != null ? Manager.LOGIN_NOTICE_TEXT : "");
            loginNotice.addProperty("periodic_enabled", Manager.PERIODIC_NOTIFY_ENABLED);
            loginNotice.addProperty("periodic_text", Manager.PERIODIC_NOTIFY_TEXT != null ? Manager.PERIODIC_NOTIFY_TEXT : "");

            JsonObject extra = new JsonObject();
            extra.add("rates", rates);
            extra.add("login_notice", loginNotice);
            extra.add("notifies", notifies);
            extra.add("pay_stats", payStats);
            extra.add("cards", cards);
            extra.add("banks", banks);
            extra.add("super_ranks", superRanks);
            extra.add("top_events", topWhis);
            return ok("OK", extra, outStatus);
        }
    }

    private static JsonObject handleOpsUpdateRates(JsonObject in, String actor, int[] outStatus) {
        int exp = Math.max(1, Math.min(127, WebAdminCodec.getInt(in, "rate_exp", Manager.RATE_EXP_SERVER)));
        int maxIp = Math.max(1, Math.min(10000, WebAdminCodec.getInt(in, "max_per_ip", Manager.MAX_PER_IP)));
        int maxPl = Math.max(10, Math.min(20000, WebAdminCodec.getInt(in, "max_player", Manager.MAX_PLAYER)));
        int waitSec = Math.max(0, Math.min(60, WebAdminCodec.getInt(in, "wait_login_sec", Manager.SECOND_WAIT_LOGIN)));
        boolean testMode = WebAdminCodec.getBool(in, "test_mode", Manager.TEST);

        Manager.RATE_EXP_SERVER = (byte) exp;
        Manager.MAX_PER_IP = maxIp;
        Manager.MAX_PLAYER = maxPl;
        Manager.SECOND_WAIT_LOGIN = (byte) waitSec;
        Manager.TEST = testMode;

        boolean savedFile = false;
        try {
            java.io.File cfgFile = new java.io.File("Config.properties");
            if (cfgFile.isFile()) {
                java.util.List<String> lines = java.nio.file.Files.readAllLines(cfgFile.toPath(), java.nio.charset.StandardCharsets.UTF_8);
                Map<String, String> updates = new LinkedHashMap<>();
                updates.put("server.expserver", String.valueOf(exp));
                updates.put("server.maxperip", String.valueOf(maxIp));
                updates.put("server.maxplayer", String.valueOf(maxPl));
                updates.put("server.waitlogin", String.valueOf(waitSec));
                updates.put("server.test", String.valueOf(testMode));
                Set<String> seen = new LinkedHashSet<>();
                for (int i = 0; i < lines.size(); i++) {
                    String t = lines.get(i).trim();
                    if (t.isEmpty() || t.startsWith("#") || t.startsWith("!")) continue;
                    int eq = t.indexOf('=');
                    if (eq <= 0) continue;
                    String k = t.substring(0, eq).trim();
                    if (updates.containsKey(k)) {
                        lines.set(i, k + "=" + updates.get(k));
                        seen.add(k);
                    }
                }
                for (Map.Entry<String, String> en : updates.entrySet()) {
                    if (!seen.contains(en.getKey())) {
                        lines.add(en.getKey() + "=" + en.getValue());
                    }
                }
                java.nio.file.Files.write(cfgFile.toPath(), lines, java.nio.charset.StandardCharsets.UTF_8);
                savedFile = true;
            }
        } catch (Exception ignored) {
        }

        if (WebAdminCodec.getBool(in, "announce", false) && ServerManager.isRunning) {
            ServerNotify.gI().notify("THÔNG BÁO: Máy chủ vừa cập nhật tỉ lệ Tiềm Năng & Sức Mạnh toàn server lên x" + exp + "! Chúc các cư dân luyện tập vui vẻ!");
        }

        String msg = "Đã áp dụng ngay Cấu hình Runtime" + (savedFile ? " & lưu Config.properties" : "") + ": EXP x" + exp + ", Max/IP=" + maxIp + ", MaxPlayer=" + maxPl + ", Wait=" + waitSec + "s!";
        WebAdminCodec.appendLog(actor, "operations", msg);
        return ok(msg, null, outStatus);
    }

    private static JsonObject handleOpsLoginNoticeSave(JsonObject in, String actor, int[] outStatus) throws SQLException {
        boolean enabled = WebAdminCodec.getBool(in, "enabled", true);
        String content = WebAdminCodec.getStr(in, "content", "")
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .trim();
        if (content.length() > 2000) {
            content = content.substring(0, 2000);
        }
        boolean periodicEnabled = WebAdminCodec.getBool(in, "periodic_enabled", true);
        String periodicText = WebAdminCodec.getStr(in, "periodic_text", "")
                .replace("\r\n", " ")
                .replace("\r", " ")
                .replace("\n", " ")
                .trim();
        if (periodicText.length() > 500) {
            periodicText = periodicText.substring(0, 500);
        }

        try (Connection con = DBConnecter.getConnectionServer()) {
            Manager.loadLoginNoticeFromDb(con);
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO server_login_notice (id, enabled, content, periodic_enabled, periodic_text, updated_by) "
                    + "VALUES (1, ?, ?, ?, ?, ?) "
                    + "ON DUPLICATE KEY UPDATE "
                    + "enabled = VALUES(enabled), content = VALUES(content), "
                    + "periodic_enabled = VALUES(periodic_enabled), periodic_text = VALUES(periodic_text), "
                    + "updated_by = VALUES(updated_by)")) {
                ps.setInt(1, enabled ? 1 : 0);
                ps.setString(2, content);
                ps.setInt(3, periodicEnabled ? 1 : 0);
                ps.setString(4, periodicText);
                ps.setString(5, actor != null ? actor : "admin");
                ps.executeUpdate();
            }
        }
        Manager.LOGIN_NOTICE_ENABLED = enabled;
        Manager.LOGIN_NOTICE_TEXT = content;
        Manager.PERIODIC_NOTIFY_ENABLED = periodicEnabled;
        Manager.PERIODIC_NOTIFY_TEXT = periodicText;

        JsonObject loginNotice = new JsonObject();
        loginNotice.addProperty("enabled", enabled);
        loginNotice.addProperty("content", content);
        loginNotice.addProperty("periodic_enabled", periodicEnabled);
        loginNotice.addProperty("periodic_text", periodicText);
        JsonObject extra = new JsonObject();
        extra.add("login_notice", loginNotice);
        WebAdminCodec.appendLog(actor, "operations", "Cập nhật Popup đăng nhập & chữ chạy định kỳ (enabled=" + enabled + ")");
        return ok("Đã lưu Popup Thông báo đăng nhập & áp dụng ngay vào RAM Server!", extra, outStatus);
    }

    private static JsonObject handleOpsNotifySave(JsonObject in, String actor, int[] outStatus) throws SQLException {
        int id = WebAdminCodec.getInt(in, "id", 0);
        String name = WebAdminCodec.getStr(in, "name", "").trim();
        String text = WebAdminCodec.getStr(in, "text", "").trim();
        if (name.isEmpty() || text.isEmpty()) return err(422, "Vui lòng nhập tiêu đề và nội dung thông báo.", outStatus);

        try (Connection con = DBConnecter.getConnectionServer()) {
            if (id > 0) {
                try (PreparedStatement ps = con.prepareStatement("UPDATE notify SET name = ?, text = ? WHERE id = ?")) {
                    ps.setString(1, name);
                    ps.setString(2, text);
                    ps.setInt(3, id);
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = con.prepareStatement("INSERT INTO notify (name, text) VALUES (?, ?)")) {
                    ps.setString(1, name);
                    ps.setString(2, text);
                    ps.executeUpdate();
                }
            }
            reloadManagerNotify(con);
        }
        WebAdminCodec.appendLog(actor, "operations", "Lưu bảng Thông báo đầu game: " + name);
        return ok("Đã lưu bảng Thông báo đầu game & nạp trực tiếp vào bộ nhớ Server!", null, outStatus);
    }

    private static JsonObject handleOpsNotifyDelete(JsonObject in, String actor, int[] outStatus) throws SQLException {
        int id = WebAdminCodec.getInt(in, "id", 0);
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement("DELETE FROM notify WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
            reloadManagerNotify(con);
        }
        WebAdminCodec.appendLog(actor, "operations", "Xóa bảng Thông báo đầu game #" + id);
        return ok("Đã xóa Thông báo #" + id + " & đồng bộ bộ nhớ Server.", null, outStatus);
    }

    private static JsonObject handleOpsPaymentAction(JsonObject in, String actor, int[] outStatus) throws SQLException {
        String cmd = WebAdminCodec.getStr(in, "cmd", "").trim().toLowerCase();
        int id = WebAdminCodec.getInt(in, "id", 0);
        int bonusPct = Math.max(0, Math.min(500, WebAdminCodec.getInt(in, "bonus_percent", 0)));

        try (Connection con = DBConnecter.getConnectionServer()) {
            if ("approve_card".equals(cmd)) {
                String username;
                long amount;
                long credit;
                int accId = -1;
                int updatedVnd = 0;
                int updatedTongnap = 0;
                boolean prevAutoCommit = con.getAutoCommit();
                con.setAutoCommit(false);
                try {
                    int status;
                    try (PreparedStatement ps = con.prepareStatement("SELECT user_nap, amount, status FROM napthe WHERE id = ? LIMIT 1 FOR UPDATE")) {
                        ps.setInt(1, id);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                con.rollback();
                                return err(404, "Không tìm thấy đơn thẻ #" + id + ".", outStatus);
                            }
                            username = rs.getString("user_nap");
                            amount = Math.max(0L, rs.getLong("amount"));
                            status = rs.getInt("status");
                        }
                    }
                    if (status != 0) {
                        con.rollback();
                        return err(422, "Chỉ có thể duyệt đơn thẻ #" + id + " ở trạng thái chờ duyệt (status=0).", outStatus);
                    }
                    credit = amount + (amount * (long) bonusPct / 100L);

                    try (PreparedStatement selAcc = con.prepareStatement("SELECT id FROM account WHERE username = ? LIMIT 1 FOR UPDATE")) {
                        selAcc.setString(1, username);
                        try (ResultSet rs = selAcc.executeQuery()) {
                            if (!rs.next()) {
                                con.rollback();
                                return err(404, "Không tìm thấy tài khoản '" + username + "'.", outStatus);
                            }
                            accId = rs.getInt(1);
                        }
                    }
                    try (PreparedStatement upCard = con.prepareStatement("UPDATE napthe SET status = 1 WHERE id = ? AND status = 0")) {
                        upCard.setInt(1, id);
                        if (upCard.executeUpdate() != 1) {
                            con.rollback();
                            return err(409, "Đơn thẻ #" + id + " đã được xử lý trước đó.", outStatus);
                        }
                    }
                    try (PreparedStatement upAcc = con.prepareStatement(
                            "UPDATE account SET vnd = LEAST(2147483647, GREATEST(0, CAST(vnd AS SIGNED) + ?)), "
                                    + "tongnap = LEAST(2147483647, GREATEST(0, CAST(tongnap AS SIGNED) + ?)) "
                                    + "WHERE id = ? LIMIT 1")) {
                        upAcc.setLong(1, credit);
                        upAcc.setLong(2, amount);
                        upAcc.setInt(3, accId);
                        upAcc.executeUpdate();
                    }
                    try (PreparedStatement selBal = con.prepareStatement("SELECT vnd, tongnap FROM account WHERE id = ? LIMIT 1")) {
                        selBal.setInt(1, accId);
                        try (ResultSet rBal = selBal.executeQuery()) {
                            if (rBal.next()) {
                                updatedVnd = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, rBal.getLong("vnd")));
                                updatedTongnap = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, rBal.getLong("tongnap")));
                            }
                        }
                    }
                    con.commit();
                } catch (SQLException | RuntimeException ex) {
                    try {
                        con.rollback();
                    } catch (SQLException ignored) {
                    }
                    throw ex;
                } finally {
                    try {
                        con.setAutoCommit(prevAutoCommit);
                    } catch (SQLException ignored) {
                    }
                }
                if (ServerManager.isRunning && accId > 0) {
                    Player onl = Client.gI().getPlayerByUser(accId);
                    if (onl != null) {
                        network.MySession sess = onl.getSession();
                        if (sess != null) {
                            synchronized (sess) {
                                sess.vnd = updatedVnd;
                                sess.tongnap = updatedTongnap;
                            }
                        }
                        Service.gI().sendThongBao(onl, "Nạp thẻ thành công! Tài khoản được cộng +" + credit + " VNĐ!");
                    }
                }
                WebAdminCodec.appendLog(actor, "operations", "Duyệt thẻ #" + id + " cho '" + username + "' (+" + credit + " VNĐ)");
                return ok("Đã duyệt đơn thẻ #" + id + " & cộng +" + credit + " VNĐ cho '" + username + "'!", null, outStatus);
            }

            if ("reject_card".equals(cmd)) {
                try (PreparedStatement ps = con.prepareStatement("UPDATE napthe SET status = 2 WHERE id = ? AND status = 0")) {
                    ps.setInt(1, id);
                    if (ps.executeUpdate() != 1) {
                        return err(422, "Chỉ có thể từ chối đơn thẻ #" + id + " ở trạng thái chờ duyệt (status=0).", outStatus);
                    }
                }
                WebAdminCodec.appendLog(actor, "operations", "Từ chối đơn thẻ #" + id);
                return ok("Đã đánh dấu từ chối đơn thẻ #" + id + ".", null, outStatus);
            }

            if ("approve_bank".equals(cmd)) {
                String username;
                long amount;
                long credit;
                int accId = -1;
                int updatedVnd = 0;
                int updatedTongnap = 0;
                boolean prevAutoCommit = con.getAutoCommit();
                con.setAutoCommit(false);
                try {
                    int isCredited;
                    try (PreparedStatement ps = con.prepareStatement("SELECT username, amount, is_credited FROM bank_transfers WHERE id = ? LIMIT 1 FOR UPDATE")) {
                        ps.setInt(1, id);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) {
                                con.rollback();
                                return err(404, "Không tìm thấy giao dịch Bank #" + id + ".", outStatus);
                            }
                            username = rs.getString("username");
                            amount = Math.max(0L, Math.round(rs.getDouble("amount")));
                            isCredited = rs.getInt("is_credited");
                        }
                    }
                    if (isCredited != 0) {
                        con.rollback();
                        return err(422, "Chỉ có thể duyệt giao dịch ngân hàng #" + id + " ở trạng thái chờ duyệt (is_credited=0).", outStatus);
                    }
                    credit = amount + (amount * bonusPct / 100L);

                    try (PreparedStatement selAcc = con.prepareStatement("SELECT id FROM account WHERE username = ? LIMIT 1 FOR UPDATE")) {
                        selAcc.setString(1, username);
                        try (ResultSet rs = selAcc.executeQuery()) {
                            if (!rs.next()) {
                                con.rollback();
                                return err(404, "Không tìm thấy tài khoản '" + username + "'.", outStatus);
                            }
                            accId = rs.getInt(1);
                        }
                    }
                    try (PreparedStatement upBank = con.prepareStatement("UPDATE bank_transfers SET is_credited = 1, status = 'COMPLETED' WHERE id = ? AND is_credited = 0")) {
                        upBank.setInt(1, id);
                        if (upBank.executeUpdate() != 1) {
                            con.rollback();
                            return err(409, "Giao dịch Bank #" + id + " đã được xử lý trước đó.", outStatus);
                        }
                    }
                    try (PreparedStatement upAcc = con.prepareStatement(
                            "UPDATE account SET vnd = LEAST(2147483647, GREATEST(0, CAST(vnd AS SIGNED) + ?)), "
                                    + "tongnap = LEAST(2147483647, GREATEST(0, CAST(tongnap AS SIGNED) + ?)) "
                                    + "WHERE id = ? LIMIT 1")) {
                        upAcc.setLong(1, credit);
                        upAcc.setLong(2, amount);
                        upAcc.setInt(3, accId);
                        upAcc.executeUpdate();
                    }
                    try (PreparedStatement selBal = con.prepareStatement("SELECT vnd, tongnap FROM account WHERE id = ? LIMIT 1")) {
                        selBal.setInt(1, accId);
                        try (ResultSet rBal = selBal.executeQuery()) {
                            if (rBal.next()) {
                                updatedVnd = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, rBal.getLong("vnd")));
                                updatedTongnap = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, rBal.getLong("tongnap")));
                            }
                        }
                    }
                    con.commit();
                } catch (SQLException | RuntimeException ex) {
                    try {
                        con.rollback();
                    } catch (SQLException ignored) {
                    }
                    throw ex;
                } finally {
                    try {
                        con.setAutoCommit(prevAutoCommit);
                    } catch (SQLException ignored) {
                    }
                }
                if (ServerManager.isRunning && accId > 0) {
                    Player onl = Client.gI().getPlayerByUser(accId);
                    if (onl != null) {
                        network.MySession sess = onl.getSession();
                        if (sess != null) {
                            synchronized (sess) {
                                sess.vnd = updatedVnd;
                                sess.tongnap = updatedTongnap;
                            }
                        }
                        Service.gI().sendThongBao(onl, "Chuyển khoản thành công! Tài khoản được cộng +" + credit + " VNĐ!");
                    }
                }
                WebAdminCodec.appendLog(actor, "operations", "Duyệt Bank #" + id + " cho '" + username + "' (+" + credit + " VNĐ)");
                return ok("Đã duyệt chuyển khoản #" + id + " & cộng +" + credit + " VNĐ cho '" + username + "'!", null, outStatus);
            }

            if ("reject_bank".equals(cmd)) {
                try (PreparedStatement ps = con.prepareStatement("UPDATE bank_transfers SET status = 'REJECTED', is_credited = 2 WHERE id = ? AND is_credited = 0")) {
                    ps.setInt(1, id);
                    if (ps.executeUpdate() != 1) {
                        return err(422, "Chỉ có thể từ chối giao dịch Bank #" + id + " ở trạng thái chờ duyệt (is_credited=0).", outStatus);
                    }
                }
                WebAdminCodec.appendLog(actor, "operations", "Từ chối giao dịch Bank #" + id);
                return ok("Đã từ chối giao dịch Bank #" + id + ".", null, outStatus);
            }

            return err(400, "Lệnh duyệt thanh toán không hợp lệ.", outStatus);
        }
    }

    private static JsonObject handleOpsSuperRankAction(JsonObject in, String actor, int[] outStatus) throws SQLException {
        String cmd = WebAdminCodec.getStr(in, "cmd", "").trim().toLowerCase();
        try (Connection con = DBConnecter.getConnectionServer()) {
            switch (cmd) {
                case "save": {
                    int id = WebAdminCodec.getInt(in, "id", 0);
                    int rank = Math.max(1, WebAdminCodec.getInt(in, "rank", 1));
                    int ticket = Math.max(0, WebAdminCodec.getInt(in, "ticket", 3));
                    int win = Math.max(0, WebAdminCodec.getInt(in, "win", 0));
                    int lose = Math.max(0, WebAdminCodec.getInt(in, "lose", 0));
                    try (PreparedStatement ps = con.prepareStatement("UPDATE super_rank SET rank=?, ticket=?, win=?, lose=? WHERE id=?")) {
                        ps.setInt(1, rank);
                        ps.setInt(2, ticket);
                        ps.setInt(3, win);
                        ps.setInt(4, lose);
                        ps.setInt(5, id);
                        ps.executeUpdate();
                    }
                    WebAdminCodec.appendLog(actor, "operations", "Cập nhật Siêu Hạng #" + id + " (Hạng " + rank + ", Vé " + ticket + ")");
                    return ok("Đã cập nhật thông tin Siêu Hạng (Hạng #" + rank + ", Vé: " + ticket + ").", null, outStatus);
                }
                case "gift_tickets_all": {
                    int addTickets = Math.max(1, Math.min(50, WebAdminCodec.getInt(in, "tickets", 3)));
                    int updated;
                    try (PreparedStatement ps = con.prepareStatement("UPDATE super_rank SET ticket = ticket + ?")) {
                        ps.setInt(1, addTickets);
                        updated = ps.executeUpdate();
                    }
                    WebAdminCodec.appendLog(actor, "operations", "Tặng +" + addTickets + " vé Siêu Hạng cho toàn bộ " + updated + " đấu sĩ");
                    return ok("Đã tặng thêm +" + addTickets + " vé Siêu Hạng cho toàn bộ " + updated + " nhân vật!", null, outStatus);
                }
                case "delete": {
                    int id = WebAdminCodec.getInt(in, "id", 0);
                    try (PreparedStatement ps = con.prepareStatement("DELETE FROM super_rank WHERE id = ?")) {
                        ps.setInt(1, id);
                        ps.executeUpdate();
                    }
                    WebAdminCodec.appendLog(actor, "operations", "Xóa dòng Siêu Hạng #" + id);
                    return ok("Đã xóa nhân vật khỏi bảng Siêu Hạng.", null, outStatus);
                }
                case "refresh_tops": {
                    Manager.isTopMaydamChanged = true;
                    Manager.isTopSukienChanged = true;
                    Manager.isTopSukien1Changed = true;
                    Manager.isTopSukien2Changed = true;
                    Manager.isTopWhisChanged = true;
                    return ok("Đã kích hoạt cập nhật lại toàn bộ Bảng Xếp Hạng Đua Top trong bộ nhớ Server!", null, outStatus);
                }
                default:
                    return err(400, "Lệnh Siêu Hạng không hợp lệ.", outStatus);
            }
        }
    }
}
