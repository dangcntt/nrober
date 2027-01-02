package server;

import radar.OptionCard;
import services.RadarService;
import radar.RadarCard;
import data.LocalManager;
import consts.ConstPlayer;
import consts.ConstMap;
import data.DataGame;
import database.ShopDAO;
import player_system.Template.*;
import clan.Clan;
import clan.ClanMember;
import static data.DataGame.MAP_MOUNT_NUM;
import player_system.GiftCode;
import managers.GiftCodeManager;
import intrinsic.Intrinsic;
import item.Item;
import item.Item.ItemOption;
import map.WayPoint;
import npc.Npc;
import npc.NpcFactory;
import shop.Shop;
import skill.NClass;
import skill.Skill;
import task.SideTaskTemplate;
import map.service.MapService;
import utils.Logger;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletionService;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import map.Zone;
import matches.TOP;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;
import npc.NonInteractiveNPC;
import player.Player;
import player_badges.BagesTemplate;
import shop_ky_gui.ConsignItem;
import shop_ky_gui.ConsignShopManager;
import task.BadgesTaskTemplate;
import task.ClanTaskTemplate;
import utils.FileIO;
import utils.Util;
import task.SubTaskMain;
import task.TaskMain;

/**
 *
 * @author By beardev
 *
 */
public final class Manager {

    private static volatile Manager instance;
    public static long timeRealTop = 0;
    public static byte SERVER = 1;
    public static byte SECOND_WAIT_LOGIN = 5;
    public static int MAX_PER_IP = 1000;
    public static int MAX_PLAYER = 2000;
    public static byte RATE_EXP_SERVER = 1;
    public static boolean LOCAL = false;
    public static boolean TEST = false;
    public static boolean DAO_AUTO_UPDATER = false;
    public static MapTemplate[] MAP_TEMPLATES;
    public static final List<map.Map> MAPS = new ArrayList<>();
    private static final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(Runtime.getRuntime().availableProcessors());
    private static final ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
    public static final List<ItemOptionTemplate> ITEM_OPTION_TEMPLATES = new ArrayList<>();
    public static final List<ArrHead2Frames> ARR_HEAD_2_FRAMES = new ArrayList<>();
    public static final Map<String, Byte> IMAGES_BY_NAME = new ConcurrentHashMap<>();
    public static final List<ItemTemplate> ITEM_TEMPLATES = new ArrayList<>();
    public static final List<MobTemplate> MOB_TEMPLATES = new ArrayList<>();
    public static volatile List<NpcTemplate> NPC_TEMPLATES = new CopyOnWriteArrayList<>();
    public static final List<TaskMain> TASKS = new ArrayList<>();
    public static final List<SideTaskTemplate> SIDE_TASKS_TEMPLATE = new ArrayList<>();
    public static final List<ClanTaskTemplate> CLAN_TASKS_TEMPLATE = new ArrayList<>();
    public static final List<AchievementTemplate> ACHIEVEMENT_TEMPLATE = new ArrayList<>();
    public static final List<Intrinsic> INTRINSICS = new ArrayList<>();
    public static final List<Intrinsic> INTRINSIC_TD = new ArrayList<>();
    public static final List<Intrinsic> INTRINSIC_NM = new ArrayList<>();
    public static final List<Intrinsic> INTRINSIC_XD = new ArrayList<>();
    public static final List<Intrinsic> INTRINSIC_TS = new ArrayList<>();
    public static final List<Intrinsic> INTRINSIC_HD = new ArrayList<>();
    public static final List<HeadAvatar> HEAD_AVATARS = new ArrayList<>();
    public static final List<BgItem> BG_ITEMS = new ArrayList<>();
    public static final List<FlagBag> FLAGS_BAGS = new ArrayList<>();
    public static final List<NClass> NCLASS = new ArrayList<>();
    public static final List<Npc> NPCS = new ArrayList<>();
    public static volatile List<Shop> SHOPS = new ArrayList<>();
    public static final List<Clan> CLANS = new CopyOnWriteArrayList<>();
    public static volatile List<String> NOTIFY = new CopyOnWriteArrayList<>();
    public static volatile boolean LOGIN_NOTICE_ENABLED = true;
    public static volatile String LOGIN_NOTICE_TEXT =
            "Chào mừng bạn đến với Trả Thù Tuổi Thơ!\n"
            + "Chúc các chiến binh cày cuốc vui vẻ và săn thật nhiều Boss!\n"
            + "Chi tiết sự kiện xem tại trang chủ trathutuoitho.online.";
    public static volatile boolean PERIODIC_NOTIFY_ENABLED = true;
    public static volatile String PERIODIC_NOTIFY_TEXT = "Chào mừng bạn đến với Trả Thù Tuổi Thơ!";
    public static final List<BadgesTaskTemplate> TASKS_BADGES_TEMPLATE = new ArrayList<>();
    public static final List<BagesTemplate> BAGES_TEMPLATES = new ArrayList<>();
    public static final short[][] trangBiKichHoat = {{0, 6, 21, 27}, {1, 7, 22, 28}, {2, 8, 23, 29}};
    public static volatile List<TOP> Topsukien;
    public static volatile List<TOP> Topsukien1;
    public static volatile List<TOP> Topsukien2 = new ArrayList<>();
    public static volatile List<TOP> Topwhis;
    public static volatile List<TOP> Topmaydam;
    private static final String TOP_FILTER_SQL = " FROM player p LEFT JOIN account a ON a.id = p.account_id WHERE (a.ban IS NULL OR a.ban = 0) AND (a.is_admin IS NULL OR a.is_admin = 0) AND (a.username IS NULL OR LOWER(a.username) NOT IN ('admin','dangcntt1','dangcntt2','dangcntt3')) ";
    public static final String queryTopmaydam = "SELECT p.id AS id, p.point_maydam, p.total_damage_maydam" + TOP_FILTER_SQL + "ORDER BY p.point_maydam DESC LIMIT 100";
    public static final String queryTopsukien1 = "SELECT p.id AS id, p.point_sukien1" + TOP_FILTER_SQL + "ORDER BY p.point_sukien1 DESC LIMIT 100";
    public static final String queryTopsukien2 = "SELECT p.id AS id, p.point_sukien2" + TOP_FILTER_SQL + "ORDER BY p.point_sukien2 DESC LIMIT 100";
    public static final String queryTopwhis = "SELECT p.id AS id, p.thachdauwhis" + TOP_FILTER_SQL + "ORDER BY p.thachdauwhis DESC LIMIT 100";
    public static final String queryTopsukien = "SELECT p.id AS id, p.point_sukien" + TOP_FILTER_SQL + "ORDER BY p.point_sukien DESC LIMIT 100";
    public static volatile boolean isTopMaydamChanged = false;
    public static volatile boolean isTopSukienChanged = false;
    public static volatile boolean isTopSukien1Changed = false;
    public static volatile boolean isTopSukien2Changed = false;
    public static volatile boolean isTopWhisChanged = false;

    public static Manager gI() {
        Manager local = instance;
        if (local == null) {
            synchronized (Manager.class) {
                local = instance;
                if (local == null) {
                    instance = local = new Manager();
                }
            }
        }
        return local;
    }

    public static void shutdown() {
        scheduler.shutdown();
        executor.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
        try {
            if (!executor.awaitTermination(5, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    public static void loadLoginNoticeFromDb(Connection con) {
        if (con == null) {
            return;
        }
        try (java.sql.Statement st = con.createStatement()) {
            st.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS server_login_notice ("
                    + "id INT PRIMARY KEY DEFAULT 1, "
                    + "enabled TINYINT(1) NOT NULL DEFAULT 1, "
                    + "content TEXT NOT NULL, "
                    + "periodic_enabled TINYINT(1) NOT NULL DEFAULT 1, "
                    + "periodic_text VARCHAR(500) NOT NULL DEFAULT '', "
                    + "updated_by VARCHAR(64) NOT NULL DEFAULT '', "
                    + "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"
                    + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci"
            );
            try (ResultSet rs = st.executeQuery(
                    "SELECT enabled, content, periodic_enabled, periodic_text FROM server_login_notice WHERE id = 1")) {
                if (rs.next()) {
                    LOGIN_NOTICE_ENABLED = rs.getInt("enabled") != 0;
                    String content = rs.getString("content");
                    LOGIN_NOTICE_TEXT = content != null ? content : "";
                    PERIODIC_NOTIFY_ENABLED = rs.getInt("periodic_enabled") != 0;
                    String periodic = rs.getString("periodic_text");
                    PERIODIC_NOTIFY_TEXT = periodic != null ? periodic : "";
                } else {
                    try (PreparedStatement ins = con.prepareStatement(
                            "INSERT IGNORE INTO server_login_notice (id, enabled, content, periodic_enabled, periodic_text, updated_by) "
                            + "VALUES (1, ?, ?, ?, ?, 'system')")) {
                        ins.setInt(1, LOGIN_NOTICE_ENABLED ? 1 : 0);
                        ins.setString(2, LOGIN_NOTICE_TEXT);
                        ins.setInt(3, PERIODIC_NOTIFY_ENABLED ? 1 : 0);
                        ins.setString(4, PERIODIC_NOTIFY_TEXT);
                        ins.executeUpdate();
                    }
                }
            }
        } catch (SQLException e) {
            Logger.logException(Manager.class, e, "loadLoginNoticeFromDb failed");
        }
    }

    private static String safeString(String s) {
        return s == null ? "" : s;
    }

    private static JSONArray parseJsonArray(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        Object parsed = JSONValue.parse(raw);
        return parsed instanceof JSONArray ? (JSONArray) parsed : null;
    }

    private static JSONObject parseJsonObject(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof JSONObject) {
            return (JSONObject) raw;
        }
        Object parsed = JSONValue.parse(String.valueOf(raw));
        return parsed instanceof JSONObject ? (JSONObject) parsed : null;
    }

    public static boolean hasNewTopScores() {
        return isTopMaydamChanged || isTopSukien2Changed || isTopSukienChanged || isTopSukien1Changed || isTopWhisChanged;
    }

    public static void resetTopFlags() {
        isTopMaydamChanged = false;
        isTopSukienChanged = false;
        isTopSukien1Changed = false;
        isTopSukien2Changed = false;
        isTopWhisChanged = false;
    }

    public class MapBgDataManager {

        private static final Map<Integer, byte[]> cacheBgItem = new ConcurrentHashMap<>();

        public static byte[] getBgItem(int mapId) {
            return cacheBgItem.computeIfAbsent(mapId, id -> {
                try {
                    return FileIO.readFile("data/map/item_bg_map_data1/" + id);
                } catch (Exception e) {
                    return null;
                }
            });
        }
    }

    // NOTE: Method name says "11AM", but the schedule check is 08:13. Do not change silently without confirmation.
    public static boolean isExactly11AM() {
        Calendar calendar = Calendar.getInstance();
        int hour = calendar.get(Calendar.HOUR_OF_DAY);
        int minute = calendar.get(Calendar.MINUTE);
        return hour == 8 && minute == 13;
    }

    private Manager() {
        try {
            loadProperties();

        } catch (IOException ex) {
            Logger.logException(Manager.class, ex, "Lỗi load properites");
            System.exit(0);
        }

        this.loadDatabase();
        NpcFactory.createNpcConMeo();
        NpcFactory.createNpcRongThieng();
        this.initMap();
    }

    private void initMap() {
        int[][] tileTyleTop = readTileIndexTileType(ConstMap.TILE_TOP);
        List<Integer> missingTileMaps = new ArrayList<>();
        for (MapTemplate mapTemp : MAP_TEMPLATES) {
            int[][] tileMap = readTileMap(mapTemp.id);
            if (tileMap == null) {
                missingTileMaps.add((int) mapTemp.id);
            }
            int[] tileTop = tileTyleTop[mapTemp.tileId - 1];
            map.Map map = new map.Map(
                    mapTemp.id, mapTemp.name, mapTemp.planetId, mapTemp.tileId,
                    mapTemp.bgId, mapTemp.bgType, mapTemp.type, tileMap, tileTop,
                    mapTemp.zones, mapTemp.maxPlayerPerZone, mapTemp.wayPoints
            );
            MAPS.add(map);
            map.initMob(mapTemp.mobTemp, mapTemp.mobLevel, mapTemp.mobHp, mapTemp.mobX, mapTemp.mobY);
            map.initNpc(mapTemp.npcId, mapTemp.npcX, mapTemp.npcY);
        }
        if (!missingTileMaps.isEmpty()) {
            Logger.warning("[Map] Bo qua " + missingTileMaps.size() + " map thieu tile_map_data: " + missingTileMaps + "\n");
        }
        new NonInteractiveNPC().initNonInteractiveNPC();

        scheduler.scheduleAtFixedRate(() -> {
            try {
                List<Callable<Void>> tasks = new ArrayList<>();
                for (map.Map map : MAPS) {
                    List<Zone> batch = new ArrayList<>();
                    for (Zone zone : map.zones) {
                        batch.add(zone);
                        if (batch.size() >= 10) {
                            List<Zone> finalBatch = new ArrayList<>(batch);
                            tasks.add(() -> {
                                for (Zone z : finalBatch) {
                                    z.update();
                                }
                                return null;
                            });
                            batch.clear();
                        }
                    }
                    if (!batch.isEmpty()) {
                        List<Zone> finalBatch = new ArrayList<>(batch);
                        tasks.add(() -> {
                            for (Zone z : finalBatch) {
                                z.update();
                            }
                            return null;
                        });
                    }
                }

                CompletionService<Void> completionService = new ExecutorCompletionService<>(executor);
                for (Callable<Void> task : tasks) {
                    completionService.submit(task);
                }
                for (int i = 0; i < tasks.size(); i++) {
                    try {
                        completionService.take().get();
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    } catch (Exception ex) {
                        Logger.logException(Manager.class, ex, "Zone update task error");
                    }
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }, 0, 1, TimeUnit.SECONDS);

        Logger.success(Logger.GREEN + "Update maps thread started success!\n");
    }

    private static int expectedPartDetailCount(int type) {
        if (type == 0) {
            return 3;
        }
        if (type == 1) {
            return 17;
        }
        if (type == 2) {
            return 14;
        }
        if (type == 3) {
            return 2;
        }
        return 2;
    }

    private static void writePartsToFile(List<Part> parts) throws IOException {
        try (DataOutputStream dos = new DataOutputStream(new FileOutputStream("data/update_data/part"))) {
            dos.writeShort(parts.size());
            for (Part part : parts) {
                int expected = expectedPartDetailCount(part.type);
                if (part.partDetails.size() < expected) {
                    Logger.log(Logger.YELLOW, "[PART GUARD] part id=" + part.id
                            + " type=" + part.type + " has " + part.partDetails.size()
                            + "/" + expected + " details -> padding with empty icon 2955\n");
                    while (part.partDetails.size() < expected) {
                        part.partDetails.add(new PartDetail((short) 2955, (byte) 0, (byte) 0));
                    }
                } else if (part.partDetails.size() > expected) {
                    Logger.log(Logger.YELLOW, "[PART GUARD] part id=" + part.id
                            + " type=" + part.type + " has " + part.partDetails.size()
                            + "/" + expected + " details -> truncating to " + expected + "\n");
                }
                dos.writeByte(part.type);
                for (int j = 0; j < expected; j++) {
                    PartDetail partDetail = part.partDetails.get(j);
                    dos.writeShort(partDetail.iconId);
                    dos.writeByte(partDetail.dx);
                    dos.writeByte(partDetail.dy);
                }
            }
            dos.flush();
        }
    }

    public static void loadPart() {
        JSONValue jv = new JSONValue();
        JSONArray dataArray = null;
        try (Connection con = LocalManager.getConnection();
                PreparedStatement ps = con.prepareStatement("select * from part");
                ResultSet rs = ps.executeQuery()) {
            //load part
            List<Part> parts = new ArrayList<>();
            while (rs.next()) {
                Part part = new Part();
                part.id = rs.getShort("id");
                part.type = rs.getByte("type");
                String rawData = rs.getString("data");
                dataArray = rawData == null ? null : parseJsonArray(rawData.replaceAll("\\\"", ""));
                if (dataArray != null) {
                    for (int j = 0; j < dataArray.size(); j++) {
                        JSONArray pd = parseJsonArray(String.valueOf(dataArray.get(j)));
                        if (pd == null || pd.size() < 3) {
                            continue;
                        }
                        part.partDetails.add(new PartDetail(Short.parseShort(String.valueOf(pd.get(0))),
                                Byte.parseByte(String.valueOf(pd.get(1))),
                                Byte.parseByte(String.valueOf(pd.get(2)))));
                        pd.clear();
                    }
                    dataArray.clear();
                }
                parts.add(part);
            }
            writePartsToFile(parts);
        } catch (Exception e) {
            System.err.print("\nError at 299\n");
            e.printStackTrace();
        }
    }

    private void loadDatabase() {
        long st = System.currentTimeMillis();
        JSONArray dataArray;
        JSONObject dataObject;
        try (Connection ConnectionDatabase = LocalManager.getConnection()) {
            //load part
            List<Part> parts = new ArrayList<>();
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from part");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Part part = new Part();
                    part.id = rs.getShort("id");
                    part.type = rs.getByte("type");
                    String rawData = rs.getString("data");
                    dataArray = rawData == null ? null : parseJsonArray(rawData.replaceAll("\\\"", ""));
                    if (dataArray != null) {
                        for (int j = 0; j < dataArray.size(); j++) {
                            JSONArray pd = parseJsonArray(String.valueOf(dataArray.get(j)));
                            if (pd == null || pd.size() < 3) {
                                continue;
                            }
                            part.partDetails.add(new PartDetail(Short.parseShort(String.valueOf(pd.get(0))),
                                    Byte.parseByte(String.valueOf(pd.get(1))),
                                    Byte.parseByte(String.valueOf(pd.get(2)))));
                            pd.clear();
                        }
                        dataArray.clear();
                    }
                    parts.add(part);
                }
            }
            writePartsToFile(parts);
            Logger.success(Logger.GREEN + "Successfully loaded part (" + parts.size() + ")\n");

            //load bg item template
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from bg_item_template");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BgItem bgItem = new BgItem();
                    bgItem.id = rs.getInt("id");
                    bgItem.layer = rs.getByte("layer");
                    bgItem.dx = rs.getShort("dx");
                    bgItem.dy = rs.getShort("dy");
                    bgItem.idImage = rs.getShort("image_id");
                    BG_ITEMS.add(bgItem);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded bg item template (" + BG_ITEMS.size() + ")\n");

            //load array head 2 frames
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from array_head_2_frames");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ArrHead2Frames arrHead2Frames = new ArrHead2Frames();
                    dataArray = parseJsonArray(rs.getString("data"));
                    if (dataArray != null) {
                        for (int i = 0; i < dataArray.size(); i++) {
                            Object frame = dataArray.get(i);
                            if (frame != null) {
                                arrHead2Frames.frames.add(Integer.valueOf(frame.toString()));
                            }
                        }
                    }
                    ARR_HEAD_2_FRAMES.add(arrHead2Frames);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded arr head 2 frames (" + ARR_HEAD_2_FRAMES.size() + ")\n");

            //load clan
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from clan");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Clan clan = new Clan();
                    clan.id = rs.getInt("id");
                    clan.name = rs.getString("name");
                    clan.name2 = rs.getString("name_2");
                    clan.slogan = rs.getString("slogan");
                    clan.imgId = rs.getByte("img_id");
                    clan.powerPoint = rs.getLong("power_point");
                    clan.maxMember = rs.getByte("max_member");
                    clan.capsuleClan = rs.getInt("clan_point");
                    clan.level = rs.getByte("level");
                    if (clan.level < 1) {
                        clan.level = 1;
                    }
                    java.sql.Timestamp createTime = rs.getTimestamp("create_time");
                    clan.createTime = createTime != null ? (int) (createTime.getTime() / 1000) : 0;
                    dataArray = parseJsonArray(rs.getString("members"));
                    if (dataArray != null) {
                        for (int i = 0; i < dataArray.size(); i++) {
                            dataObject = parseJsonObject(dataArray.get(i));
                            if (dataObject == null) {
                                continue;
                            }
                            ClanMember cm = new ClanMember();
                            cm.clan = clan;
                            cm.id = Integer.parseInt(String.valueOf(dataObject.get("id")));
                            cm.name = String.valueOf(dataObject.get("name"));
                            cm.head = Short.parseShort(String.valueOf(dataObject.get("head")));
                            cm.body = Short.parseShort(String.valueOf(dataObject.get("body")));
                            cm.leg = Short.parseShort(String.valueOf(dataObject.get("leg")));
                            cm.role = Byte.parseByte(String.valueOf(dataObject.get("role")));
                            cm.donate = Integer.parseInt(String.valueOf(dataObject.get("donate")));
                            cm.receiveDonate = Integer.parseInt(String.valueOf(dataObject.get("receive_donate")));
                            cm.memberPoint = Integer.parseInt(String.valueOf(dataObject.get("member_point")));
                            cm.clanPoint = Integer.parseInt(String.valueOf(dataObject.get("clan_point")));
                            cm.joinTime = Integer.parseInt(String.valueOf(dataObject.get("join_time")));
                            cm.timeAskPea = Long.parseLong(String.valueOf(dataObject.get("ask_pea_time")));
                            try {
                                cm.powerPoint = Long.parseLong(String.valueOf(dataObject.get("power")));
                            } catch (NumberFormatException e) {
                            }
                            clan.addClanMember(cm);
                        }
                    }
                    dataArray = parseJsonArray(rs.getString("thanhTichBDKB"));
                    if (dataArray != null && dataArray.size() >= 2) {
                        clan.levelDoneBanDoKhoBau = Integer.parseInt(String.valueOf(dataArray.get(0)));
                        clan.thoiGianHoanThanhBDKB = Long.parseLong(String.valueOf(dataArray.get(1)));
                    }
                    if (dataArray != null) {
                        dataArray.clear();
                    }
                    CLANS.add(clan);
                }
            }

            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select id from clan order by id desc limit 1");
                    ResultSet rs = ps.executeQuery()) {
                if (rs.first()) {
                    Clan.NEXT_ID = rs.getInt("id") + 1;
                }
            }

            Logger.success(Logger.GREEN + "Successfully loaded clan (" + CLANS.size() + "), clan next id: " + Clan.NEXT_ID + "\n");

            //load skill
            int totalSkillTemplates = 0;
            int totalSkillLevels = 0;
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from skill_template order by nclass_id, slot");
                    ResultSet rs = ps.executeQuery()) {
                byte nClassId = -1;
                NClass nClass = null;
                while (rs.next()) {
                    byte id = rs.getByte("nclass_id");
                    if (id != nClassId) {
                        nClassId = id;
                        nClass = new NClass();
                        nClass.name = id == ConstPlayer.TRAI_DAT ? "Trái Đất"
                                : id == ConstPlayer.NAMEC ? "Namếc"
                                : id == ConstPlayer.XAYDA ? "Xayda"
                                : id == 3 ? "Thiên Sứ"
                                : "Thần Hủy Diệt";
                        nClass.classId = nClassId;
                        NCLASS.add(nClass);
                    }
                    SkillTemplate skillTemplate = new SkillTemplate();
                    skillTemplate.classId = nClassId;
                    skillTemplate.id = rs.getByte("id");
                    skillTemplate.name = rs.getString("name");
                    skillTemplate.maxPoint = rs.getByte("max_point");
                    skillTemplate.manaUseType = rs.getByte("mana_use_type");
                    skillTemplate.type = rs.getByte("type");
                    skillTemplate.iconId = rs.getShort("icon_id");
                    skillTemplate.damInfo = rs.getString("dam_info");
                    nClass.skillTemplatess.add(skillTemplate);
                    totalSkillTemplates++;

                    String rawSkills = rs.getString("skills");
                    String normalizedSkills = rawSkills == null ? null : rawSkills
                            .replace("\\\"", "\"")
                            .replaceAll("\\[\"", "[")
                            .replaceAll("\"\\[", "[")
                            .replaceAll("\"\\]", "]")
                            .replaceAll("\\]\"", "]")
                            .replaceAll("\\}\",\"\\{", "},{");
                    dataArray = normalizedSkills == null ? null : parseJsonArray(normalizedSkills);
                    if (dataArray != null) {
                        for (int j = 0; j < dataArray.size(); j++) {
                            JSONObject dts = parseJsonObject(dataArray.get(j));
                            if (dts == null) {
                                continue;
                            }
                            Skill skill = new Skill();
                            skill.template = skillTemplate;
                            skill.skillId = Short.parseShort(String.valueOf(dts.get("id")));
                            skill.point = Byte.parseByte(String.valueOf(dts.get("point")));
                            skill.powRequire = Long.parseLong(String.valueOf(dts.get("power_require")));
                            skill.manaUse = Integer.parseInt(String.valueOf(dts.get("mana_use")));
                            skill.coolDown = Integer.parseInt(String.valueOf(dts.get("cool_down")));
                            skill.dx = Integer.parseInt(String.valueOf(dts.get("dx")));
                            skill.dy = Integer.parseInt(String.valueOf(dts.get("dy")));
                            skill.maxFight = Integer.parseInt(String.valueOf(dts.get("max_fight")));
                            skill.damage = Short.parseShort(String.valueOf(dts.get("damage")));
                            skill.price = Short.parseShort(String.valueOf(dts.get("price")));
                            skill.moreInfo = String.valueOf(dts.get("info"));
                            skillTemplate.skillss.add(skill);
                            totalSkillLevels++;
                        }
                    }
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded skill (" + NCLASS.size() + " classes, " + totalSkillTemplates + " templates, " + totalSkillLevels + " levels)\n");

            //load head avatar
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from head_avatar");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HeadAvatar headAvatar = new HeadAvatar(rs.getInt("head_id"), rs.getInt("avatar_id"));
                    HEAD_AVATARS.add(headAvatar);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded head avatar (" + HEAD_AVATARS.size() + ")\n");

            //load flag bag
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from flag_bag");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FlagBag flagBag = new FlagBag();
                    flagBag.id = rs.getInt("id");
                    flagBag.name = rs.getString("name");
                    flagBag.gold = rs.getInt("gold");
                    flagBag.gem = rs.getInt("gem");
                    flagBag.iconId = rs.getShort("icon_id");
                    String rawIconData = rs.getString("icon_data");
                    if (rawIconData != null && !rawIconData.isBlank()) {
                        String[] iconData = rawIconData.split(",");
                        flagBag.iconEffect = new short[iconData.length];
                        for (int j = 0; j < iconData.length; j++) {
                            String token = iconData[j].trim();
                            if (!token.isEmpty()) {
                                flagBag.iconEffect[j] = Short.parseShort(token);
                            }
                        }
                    } else {
                        flagBag.iconEffect = new short[0];
                    }
                    FLAGS_BAGS.add(flagBag);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded flag bag (" + FLAGS_BAGS.size() + ")\n");

            //load intrinsic
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from intrinsic");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Intrinsic intrinsic = new Intrinsic();
                    intrinsic.id = rs.getByte("id");
                    intrinsic.name = rs.getString("name");
                    intrinsic.paramFrom1 = rs.getShort("param_from_1");
                    intrinsic.paramTo1 = rs.getShort("param_to_1");
                    intrinsic.paramFrom2 = rs.getShort("param_from_2");
                    intrinsic.paramTo2 = rs.getShort("param_to_2");
                    intrinsic.icon = rs.getShort("icon");
                    intrinsic.gender = rs.getByte("gender");
                    if (intrinsic.id == 0) {
                        INTRINSIC_TD.add(intrinsic);
                        INTRINSIC_NM.add(intrinsic);
                        INTRINSIC_XD.add(intrinsic);
                        INTRINSIC_TS.add(intrinsic);
                        INTRINSIC_HD.add(intrinsic);
                    } else {
                        switch (intrinsic.gender) {
                            case ConstPlayer.TRAI_DAT ->
                                INTRINSIC_TD.add(intrinsic);
                            case ConstPlayer.NAMEC ->
                                INTRINSIC_NM.add(intrinsic);
                            case ConstPlayer.XAYDA ->
                                INTRINSIC_XD.add(intrinsic);
                            case ConstPlayer.INTRINSIC_GENDER_THIEN_SU ->
                                INTRINSIC_TS.add(intrinsic);
                            case ConstPlayer.INTRINSIC_GENDER_THAN_HUY_DIET ->
                                INTRINSIC_HD.add(intrinsic);
                            default -> {
                                INTRINSIC_TD.add(intrinsic);
                                INTRINSIC_NM.add(intrinsic);
                                INTRINSIC_XD.add(intrinsic);
                            }
                        }
                    }
                    INTRINSICS.add(intrinsic);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded intrinsic (" + INTRINSICS.size() + ")\n");

            //load task
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("SELECT id, task_main_template.name, detail, "
                    + "task_sub_template.name AS 'sub_name', max_count, notify, npc_id, map "
                    + "FROM task_main_template JOIN task_sub_template ON task_main_template.id = "
                    + "task_sub_template.task_main_id");
                    ResultSet rs = ps.executeQuery()) {
                int taskId = -1;
                TaskMain task = null;
                while (rs.next()) {
                    int id = rs.getInt("id");
                    if (id != taskId) {
                        taskId = id;
                        task = new TaskMain();
                        task.id = taskId;
                        task.name = rs.getString("name");
                        task.detail = rs.getString("detail");
                        TASKS.add(task);
                    }
                    SubTaskMain subTask = new SubTaskMain();
                    subTask.name = rs.getString("sub_name");
                    subTask.maxCount = rs.getShort("max_count");
                    subTask.notify = rs.getString("notify");
                    subTask.npcId = rs.getByte("npc_id");
                    subTask.mapId = rs.getShort("map");
                    if (task != null) {
                        task.subTasks.add(subTask);
                    }
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded task (" + TASKS.size() + ")\n");

            //load side task
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from side_task_template");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    SideTaskTemplate sideTask = new SideTaskTemplate();
                    sideTask.id = rs.getInt("id");
                    sideTask.name = rs.getString("name");
                    String mcRaw1 = rs.getString("max_count_lv1");
                    String mcRaw2 = rs.getString("max_count_lv2");
                    String mcRaw3 = rs.getString("max_count_lv3");
                    String mcRaw4 = rs.getString("max_count_lv4");
                    String mcRaw5 = rs.getString("max_count_lv5");
                    if (mcRaw1 == null || mcRaw2 == null || mcRaw3 == null || mcRaw4 == null || mcRaw5 == null) {
                        continue;
                    }
                    String[] mc1 = mcRaw1.split("-");
                    String[] mc2 = mcRaw2.split("-");
                    String[] mc3 = mcRaw3.split("-");
                    String[] mc4 = mcRaw4.split("-");
                    String[] mc5 = mcRaw5.split("-");
                    if (mc1.length < 2 || mc2.length < 2 || mc3.length < 2 || mc4.length < 2 || mc5.length < 2) {
                        continue;
                    }
                    sideTask.count[0][0] = Integer.parseInt(mc1[0]);
                    sideTask.count[0][1] = Integer.parseInt(mc1[1]);
                    sideTask.count[1][0] = Integer.parseInt(mc2[0]);
                    sideTask.count[1][1] = Integer.parseInt(mc2[1]);
                    sideTask.count[2][0] = Integer.parseInt(mc3[0]);
                    sideTask.count[2][1] = Integer.parseInt(mc3[1]);
                    sideTask.count[3][0] = Integer.parseInt(mc4[0]);
                    sideTask.count[3][1] = Integer.parseInt(mc4[1]);
                    sideTask.count[4][0] = Integer.parseInt(mc5[0]);
                    sideTask.count[4][1] = Integer.parseInt(mc5[1]);
                    SIDE_TASKS_TEMPLATE.add(sideTask);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded side task (" + SIDE_TASKS_TEMPLATE.size() + ")\n");

            // load task badges
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from task_badges_template");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BadgesTaskTemplate badgesTaskTemplate = new BadgesTaskTemplate();
                    badgesTaskTemplate.id = rs.getInt("id");
                    badgesTaskTemplate.name = rs.getString("NAME");
                    badgesTaskTemplate.count = rs.getInt("maxCount");
                    badgesTaskTemplate.idbadgesReward = rs.getInt("idbadgesReward");
                    TASKS_BADGES_TEMPLATE.add(badgesTaskTemplate);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded task badges (" + TASKS_BADGES_TEMPLATE.size() + ")\n");

            //load clan task
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from clan_task_template");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ClanTaskTemplate clanTask = new ClanTaskTemplate();
                    clanTask.id = rs.getInt("id");
                    clanTask.name = rs.getString("name");
                    String mcRaw1 = rs.getString("max_count_lv1");
                    String mcRaw2 = rs.getString("max_count_lv2");
                    String mcRaw3 = rs.getString("max_count_lv3");
                    String mcRaw4 = rs.getString("max_count_lv4");
                    String mcRaw5 = rs.getString("max_count_lv5");
                    if (mcRaw1 == null || mcRaw2 == null || mcRaw3 == null || mcRaw4 == null || mcRaw5 == null) {
                        continue;
                    }
                    String[] mc1 = mcRaw1.split("-");
                    String[] mc2 = mcRaw2.split("-");
                    String[] mc3 = mcRaw3.split("-");
                    String[] mc4 = mcRaw4.split("-");
                    String[] mc5 = mcRaw5.split("-");
                    if (mc1.length < 2 || mc2.length < 2 || mc3.length < 2 || mc4.length < 2 || mc5.length < 2) {
                        continue;
                    }
                    clanTask.count[0][0] = Integer.parseInt(mc1[0]);
                    clanTask.count[0][1] = Integer.parseInt(mc1[1]);
                    clanTask.count[1][0] = Integer.parseInt(mc2[0]);
                    clanTask.count[1][1] = Integer.parseInt(mc2[1]);
                    clanTask.count[2][0] = Integer.parseInt(mc3[0]);
                    clanTask.count[2][1] = Integer.parseInt(mc3[1]);
                    clanTask.count[3][0] = Integer.parseInt(mc4[0]);
                    clanTask.count[3][1] = Integer.parseInt(mc4[1]);
                    clanTask.count[4][0] = Integer.parseInt(mc5[0]);
                    clanTask.count[4][1] = Integer.parseInt(mc5[1]);
                    CLAN_TASKS_TEMPLATE.add(clanTask);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded clan task (" + CLAN_TASKS_TEMPLATE.size() + ")\n");

            //load achievement template
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from achievement_template");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ACHIEVEMENT_TEMPLATE.add(new AchievementTemplate(rs.getString("info1"), rs.getString("info2"), rs.getInt("money"), rs.getLong("max_count")));
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded achievement (" + ACHIEVEMENT_TEMPLATE.size() + ")\n");

            int batchSize = 750;
            int offset = 0;

            try {
                while (true) {
                    boolean hasRows;
                    try (PreparedStatement ps = ConnectionDatabase.prepareStatement("SELECT * FROM item_template LIMIT ? OFFSET ?")) {
                        ps.setInt(1, batchSize);
                        ps.setInt(2, offset);
                        try (ResultSet rs = ps.executeQuery()) {
                            hasRows = rs.next();
                            if (hasRows) {
                                do {
                                    ItemTemplate itemTemp = new ItemTemplate();
                                    itemTemp.id = rs.getShort("id");
                                    itemTemp.type = rs.getByte("type");
                                    itemTemp.gender = rs.getByte("gender");
                                    itemTemp.name = rs.getString("name");
                                    itemTemp.description = rs.getString("description");
                                    itemTemp.level = rs.getByte("level");
                                    itemTemp.iconID = rs.getShort("icon_id");
                                    itemTemp.part = rs.getShort("part");
                                    itemTemp.isUpToUp = rs.getBoolean("is_up_to_up");
                                    itemTemp.strRequire = rs.getInt("power_require");
                                    itemTemp.gold = rs.getInt("gold");
                                    itemTemp.gem = rs.getInt("gem");
                                    itemTemp.head = rs.getInt("head");
                                    itemTemp.body = rs.getInt("body");
                                    itemTemp.leg = rs.getInt("leg");

                                    ITEM_TEMPLATES.add(itemTemp);
                                } while (rs.next());
                            }
                        }
                    }
                    if (!hasRows) {
                        break;
                    }
                    offset += batchSize;
                }

                Logger.success(Logger.GREEN + "Successfully loaded map item template (" + ITEM_TEMPLATES.size() + " items)\n");

            } catch (SQLException e) {
                Logger.error("Error loading item templates: " + e.getMessage());
            }

            //load item option template
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select id, name from item_option_template");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ItemOptionTemplate optionTemp = new ItemOptionTemplate();
                    optionTemp.id = rs.getInt("id");
                    optionTemp.name = rs.getString("name");
                    ITEM_OPTION_TEMPLATES.add(optionTemp);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded map item option template (" + ITEM_OPTION_TEMPLATES.size() + ")\n");

            //load shop
            SHOPS = ShopDAO.getShops(ConnectionDatabase);
            Logger.success(Logger.GREEN + "Successfully loaded shop (" + SHOPS.size() + ")\n");

            //load notify
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from notify order by id desc");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NOTIFY.add(safeString(rs.getString("name")) + "<>" + safeString(rs.getString("text")));
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded notify (" + NOTIFY.size() + ")\n");
            loadLoginNoticeFromDb(ConnectionDatabase);

            //load image by name
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select name, n_frame from img_by_name");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String imgName = rs.getString("name");
                    if (imgName != null) {
                        IMAGES_BY_NAME.put(imgName, rs.getByte("n_frame"));
                    }
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded images by name (" + IMAGES_BY_NAME.size() + ")\n");

            //Load mount
            for (ItemTemplate item : ITEM_TEMPLATES) {
                if (item.type == 23 && getNFrameImageByName("mount_" + item.part + "_0") != 0) {
                    MAP_MOUNT_NUM.put(item.id, (short) (item.part + 30000));
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded mount (" + MAP_MOUNT_NUM.size() + ")\n");

            //Load item ki gui
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("SELECT * FROM shop_ky_gui");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int i = rs.getInt("id");
                    int idPl = rs.getInt("player_id");
                    byte tab = rs.getByte("tab");
                    short itemId = rs.getShort("item_id");
                    int gold = rs.getInt("gold");
                    int gem = rs.getInt("gem");
                    int quantity = rs.getInt("quantity");
                    byte isUp = rs.getByte("isUpTop");
                    boolean isBuy = rs.getByte("isBuy") == 1;
                    List<Item.ItemOption> op = new ArrayList<>();
                    JSONArray jsa2 = parseJsonArray(rs.getString("itemOption"));
                    if (jsa2 != null) {
                        for (int j = 0; j < jsa2.size(); ++j) {
                            JSONObject jso2 = parseJsonObject(jsa2.get(j));
                            if (jso2 == null || jso2.get("id") == null || jso2.get("param") == null) {
                                continue;
                            }
                            int idOptions = Integer.parseInt(jso2.get("id").toString());
                            int param = Integer.parseInt(jso2.get("param").toString());
                            op.add(new Item.ItemOption(idOptions, param));
                        }
                    }
                    ConsignShopManager.gI().listItem.add(new ConsignItem(i, itemId, idPl, tab, gold, gem, quantity, isUp, op, isBuy));
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded Consign Item (" + ConsignShopManager.gI().listItem.size() + ")\n");

            //load mob template
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from mob_template");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    MobTemplate mobTemp = new MobTemplate();
                    mobTemp.id = rs.getByte("id");
                    mobTemp.type = rs.getByte("type");
                    mobTemp.name = rs.getString("name");
                    mobTemp.hp = rs.getInt("hp");
                    mobTemp.rangeMove = rs.getByte("range_move");
                    mobTemp.speed = rs.getByte("speed");
                    mobTemp.dartType = rs.getByte("dart_type");
                    mobTemp.percentDame = rs.getByte("percent_dame");
                    mobTemp.percentTiemNang = rs.getByte("percent_tiem_nang");
                    MOB_TEMPLATES.add(mobTemp);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded mob template (" + MOB_TEMPLATES.size() + ")\n");

            //load npc template
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from npc_template");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    NpcTemplate npcTemp = new NpcTemplate();
                    npcTemp.id = rs.getByte("id");
                    npcTemp.name = rs.getString("name");
                    npcTemp.head = rs.getShort("head");
                    npcTemp.body = rs.getShort("body");
                    npcTemp.leg = rs.getShort("leg");
                    npcTemp.avatar = rs.getInt("avatar");
                    NPC_TEMPLATES.add(npcTemp);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded npc template (" + NPC_TEMPLATES.size() + ")\n");
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from data_badges");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    BagesTemplate template = new BagesTemplate();
                    template.id = rs.getInt("id");
                    template.idEffect = rs.getInt("idEffect");
                    template.idItem = rs.getInt("idItem");
                    template.NAME = rs.getString("NAME");

                    JSONArray option = parseJsonArray(rs.getString("Options"));
                    if (option != null) {
                        for (int u = 0; u < option.size(); u++) {
                            JSONObject jsonobject = parseJsonObject(option.get(u));
                            if (jsonobject == null || jsonobject.get("id") == null || jsonobject.get("param") == null) {
                                continue;
                            }
                            int optionId = Integer.parseInt(jsonobject.get("id").toString());
                            int param = Integer.parseInt(jsonobject.get("param").toString());
                            template.options.add(new Item.ItemOption(optionId, param));
                        }
                    }
                    BAGES_TEMPLATES.add(template);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded badges template (" + BAGES_TEMPLATES.size() + ")\n");
            //load map template
            int countRow = -1;
            try (PreparedStatement psCount = ConnectionDatabase.prepareStatement("select count(id) from map_template");
                    ResultSet rsCount = psCount.executeQuery()) {
                if (rsCount.first()) {
                    countRow = rsCount.getInt(1);
                }
            }
            if (countRow >= 0) {
                MAP_TEMPLATES = new MapTemplate[countRow];
                try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from map_template");
                        ResultSet rs = ps.executeQuery()) {
                    int i = 0;
                    while (rs.next() && i < MAP_TEMPLATES.length) {
                        MapTemplate mapTemplate = new MapTemplate();
                        int mapId = rs.getInt("id");
                        String mapName = rs.getString("name");
                        mapTemplate.id = mapId;
                        mapTemplate.name = mapName;
                        mapTemplate.type = rs.getByte("type");
                        mapTemplate.planetId = rs.getByte("planet_id");
                        mapTemplate.bgType = rs.getByte("bg_type");
                        mapTemplate.tileId = rs.getByte("tile_id");
                        mapTemplate.bgId = rs.getByte("bg_id");
                        mapTemplate.zones = rs.getByte("zones");
                        mapTemplate.maxPlayerPerZone = rs.getByte("max_player");
                        //load waypoints
                        String rawWaypoints = rs.getString("waypoints");
                        dataArray = rawWaypoints == null ? null : parseJsonArray(rawWaypoints
                                .replaceAll("\\[\"\\[", "[[")
                                .replaceAll("\\]\"\\]", "]]")
                                .replaceAll("\",\"", ",")
                        );
                        if (dataArray != null) {
                            for (int j = 0; j < dataArray.size(); j++) {
                                WayPoint wp = new WayPoint();
                                JSONArray dtwp = parseJsonArray(String.valueOf(dataArray.get(j)));
                                if (dtwp == null || dtwp.size() < 10) {
                                    continue;
                                }
                                wp.name = String.valueOf(dtwp.get(0));
                                wp.minX = Short.parseShort(String.valueOf(dtwp.get(1)));
                                wp.minY = Short.parseShort(String.valueOf(dtwp.get(2)));
                                wp.maxX = Short.parseShort(String.valueOf(dtwp.get(3)));
                                wp.maxY = Short.parseShort(String.valueOf(dtwp.get(4)));
                                wp.isEnter = Byte.parseByte(String.valueOf(dtwp.get(5))) == 1;
                                wp.isOffline = Byte.parseByte(String.valueOf(dtwp.get(6))) == 1;
                                wp.goMap = Short.parseShort(String.valueOf(dtwp.get(7)));
                                wp.goX = Short.parseShort(String.valueOf(dtwp.get(8)));
                                wp.goY = Short.parseShort(String.valueOf(dtwp.get(9)));
                                mapTemplate.wayPoints.add(wp);
                                dtwp.clear();
                            }
                            dataArray.clear();
                        }
                        //load mobs
                        String rawMobs = rs.getString("mobs");
                        dataArray = rawMobs == null ? null : parseJsonArray(rawMobs.replaceAll("\\\"", ""));
                        if (dataArray != null) {
                            int nMobs = dataArray.size();
                            byte[] mobTemp = new byte[nMobs];
                            byte[] mobLevel = new byte[nMobs];
                            int[] mobHp = new int[nMobs];
                            short[] mobX = new short[nMobs];
                            short[] mobY = new short[nMobs];
                            int valid = 0;
                            for (int j = 0; j < nMobs; j++) {
                                JSONArray dtm = parseJsonArray(String.valueOf(dataArray.get(j)));
                                if (dtm == null || dtm.size() < 5) {
                                    continue;
                                }
                                mobTemp[valid] = Byte.parseByte(String.valueOf(dtm.get(0)));
                                mobLevel[valid] = Byte.parseByte(String.valueOf(dtm.get(1)));
                                mobHp[valid] = Integer.parseInt(String.valueOf(dtm.get(2)));
                                mobX[valid] = Short.parseShort(String.valueOf(dtm.get(3)));
                                mobY[valid] = Short.parseShort(String.valueOf(dtm.get(4)));
                                valid++;
                                dtm.clear();
                            }
                            mapTemplate.mobTemp = valid == nMobs ? mobTemp : Arrays.copyOf(mobTemp, valid);
                            mapTemplate.mobLevel = valid == nMobs ? mobLevel : Arrays.copyOf(mobLevel, valid);
                            mapTemplate.mobHp = valid == nMobs ? mobHp : Arrays.copyOf(mobHp, valid);
                            mapTemplate.mobX = valid == nMobs ? mobX : Arrays.copyOf(mobX, valid);
                            mapTemplate.mobY = valid == nMobs ? mobY : Arrays.copyOf(mobY, valid);
                            dataArray.clear();
                        } else {
                            mapTemplate.mobTemp = new byte[0];
                            mapTemplate.mobLevel = new byte[0];
                            mapTemplate.mobHp = new int[0];
                            mapTemplate.mobX = new short[0];
                            mapTemplate.mobY = new short[0];
                        }
                        //load npcs
                        String rawNpcs = rs.getString("npcs");
                        dataArray = rawNpcs == null ? null : parseJsonArray(rawNpcs.replaceAll("\\\"", ""));
                        if (dataArray != null) {
                            int nNpcs = dataArray.size();
                            byte[] npcId = new byte[nNpcs];
                            short[] npcX = new short[nNpcs];
                            short[] npcY = new short[nNpcs];
                            int valid = 0;
                            for (int j = 0; j < nNpcs; j++) {
                                JSONArray dtn = parseJsonArray(String.valueOf(dataArray.get(j)));
                                if (dtn == null || dtn.size() < 3) {
                                    continue;
                                }
                                npcId[valid] = Byte.parseByte(String.valueOf(dtn.get(0)));
                                npcX[valid] = Short.parseShort(String.valueOf(dtn.get(1)));
                                npcY[valid] = Short.parseShort(String.valueOf(dtn.get(2)));
                                valid++;
                                dtn.clear();
                            }
                            mapTemplate.npcId = valid == nNpcs ? npcId : Arrays.copyOf(npcId, valid);
                            mapTemplate.npcX = valid == nNpcs ? npcX : Arrays.copyOf(npcX, valid);
                            mapTemplate.npcY = valid == nNpcs ? npcY : Arrays.copyOf(npcY, valid);
                            dataArray.clear();
                        } else {
                            mapTemplate.npcId = new byte[0];
                            mapTemplate.npcX = new short[0];
                            mapTemplate.npcY = new short[0];
                        }
                        MAP_TEMPLATES[i++] = mapTemplate;
                    }
                }
                Logger.success(Logger.GREEN + "Successfully loaded map template (" + MAP_TEMPLATES.length + ")\n");
            }

            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("select * from radar");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RadarCard rd = new RadarCard();
                    rd.Id = rs.getShort("id");
                    rd.IconId = rs.getShort("iconId");
                    rd.Rank = rs.getByte("rank");
                    rd.Max = rs.getByte("max");
                    rd.Type = rs.getByte("type");
                    rd.Template = rs.getShort("mob_id");
                    rd.Name = rs.getString("name");
                    rd.Info = rs.getString("info");
                    JSONArray arr = parseJsonArray(rs.getString("body"));
                    if (arr != null) {
                        for (int i = 0; i < arr.size(); i++) {
                            JSONObject ob = parseJsonObject(arr.get(i));
                            if (ob != null) {
                                rd.Head = Short.parseShort(ob.get("head").toString());
                                rd.Body = Short.parseShort(ob.get("body").toString());
                                rd.Leg = Short.parseShort(ob.get("leg").toString());
                                rd.Bag = Short.parseShort(ob.get("bag").toString());
                            }
                        }
                    }
                    rd.Options.clear();
                    arr = parseJsonArray(rs.getString("options"));
                    if (arr != null) {
                        for (int i = 0; i < arr.size(); i++) {
                            JSONObject ob = parseJsonObject(arr.get(i));
                            if (ob != null) {
                                rd.Options.add(new OptionCard(Integer.parseInt(ob.get("id").toString()), Short.parseShort(ob.get("param").toString()), Byte.parseByte(ob.get("activeCard").toString())));
                            }
                        }
                    }
                    rd.Require = rs.getShort("require");
                    rd.RequireLevel = rs.getShort("require_level");
                    rd.AuraId = rs.getShort("aura_id");
                    RadarService.gI().RADAR_TEMPLATE.add(rd);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded radar template (" + RadarService.gI().RADAR_TEMPLATE.size() + ")\n");

            //Load giftcode
            try (PreparedStatement ps = ConnectionDatabase.prepareStatement("SELECT * FROM giftcode");
                    ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    GiftCode giftcode = new GiftCode();
                    giftcode.code = rs.getString("code");
                    giftcode.id = rs.getInt("id");
                    giftcode.countLeft = rs.getInt("count_left");
                    if (giftcode.countLeft == -1) {
                        giftcode.countLeft = 999999999;
                    }
                    giftcode.datecreate = rs.getTimestamp("datecreate");
                    giftcode.dateexpired = rs.getTimestamp("expired");
                    JSONArray jar = parseJsonArray(rs.getString("detail"));
                    if (jar != null) {
                        for (int i = 0; i < jar.size(); ++i) {
                            JSONObject jsonObj = parseJsonObject(jar.get(i));
                            if (jsonObj == null || jsonObj.get("id") == null || jsonObj.get("quantity") == null) {
                                continue;
                            }

                            int id = Integer.parseInt(jsonObj.get("id").toString());
                            int quantity = Integer.parseInt(jsonObj.get("quantity").toString());

                            Object rawOpts = jsonObj.get("options");
                            JSONArray option = rawOpts instanceof JSONArray ? (JSONArray) rawOpts : null;
                            ArrayList<ItemOption> optionList = new ArrayList<>();

                            if (option != null) {
                                for (int u = 0; u < option.size(); u++) {
                                    JSONObject jsonobject = parseJsonObject(option.get(u));
                                    if (jsonobject == null || jsonobject.get("id") == null || jsonobject.get("param") == null) {
                                        continue;
                                    }
                                    int optionId = Integer.parseInt(jsonobject.get("id").toString());
                                    int param = Integer.parseInt(jsonobject.get("param").toString());
                                    optionList.add(new Item.ItemOption(optionId, param));
                                }
                            }

                            giftcode.option.put(id, optionList);
                            giftcode.detail.put(id, quantity);
                        }
                    }

                    GiftCodeManager.gI().listGiftCode.add(giftcode);
                }
            }
            Logger.success(Logger.GREEN + "Successfully loaded giftcode (" + GiftCodeManager.gI().listGiftCode.size() + ")\n");

            Topsukien = realTop(queryTopsukien, ConnectionDatabase);
            Logger.success(Logger.GREEN + "Successfully Top Su Kien (" + Topsukien.size() + ")\n");
            Topsukien1 = realTop(queryTopsukien1, ConnectionDatabase);
            Topsukien2 = realTop(queryTopsukien2, ConnectionDatabase);
            Topwhis = realTop(queryTopwhis, ConnectionDatabase);
            Logger.success(Logger.GREEN + "Successfully top Thach Dau Whis (" + Topwhis.size() + ")\n");
            Topmaydam = realTop(queryTopmaydam, ConnectionDatabase);
            Manager.timeRealTop = System.currentTimeMillis();

        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Database loading error");
            System.exit(0);
        }

        DataGame.initAssetVersions();
        Logger.log(Logger.GREEN, "Total database loading time: " + (System.currentTimeMillis() - st) + " (ms)\n");

    }

    public static List<TOP> realTop(String query, Connection con) {
        List<TOP> tops = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(query); ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                TOP top = TOP.builder()
                        .id_player(rs.getInt("id"))
                        .build();

                if (query.equals(Manager.queryTopsukien)) {
                    int point = rs.getInt("point_sukien");
                    top.setInfo1(point + " điểm");
                    top.setInfo2(point + " điểm");

                } else if (query.equals(Manager.queryTopsukien1)) {
                    int point1 = rs.getInt("point_sukien1");
                    top.setInfo1(point1 + " điểm");
                    top.setInfo2(point1 + " điểm");

                } else if (query.equals(Manager.queryTopsukien2)) {
                    int point2 = rs.getInt("point_sukien2");
                    top.setInfo1(point2 + " điểm");
                    top.setInfo2(point2 + " điểm");

                } else if (query.equals(Manager.queryTopwhis)) {
                    int whis = rs.getInt("thachdauwhis");
                    top.setInfo1(whis + " Level");
                    top.setInfo2(whis + " Level");

                } else if (query.equals(Manager.queryTopmaydam)) {
                    int maydam = rs.getInt("point_maydam");
                    long totalDame = rs.getLong("total_damage_maydam");
                    top.setInfo1(maydam + " điểm");
                    top.setInfo2(Util.formatNumber(totalDame) + " sát thương");
                }

                tops.add(top);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

        return tops;
    }

    public void loadProperties() throws IOException {
        Properties properties = new Properties();
        try (FileInputStream fis = new FileInputStream("Config.properties")) {
            properties.load(fis);
        }
        Object value;
        if ((value = properties.get("server.sv")) != null) {
            SERVER = Byte.parseByte(String.valueOf(value));
        }
        if ((value = properties.get("server.name")) != null) {
            String name = String.valueOf(value);
            ServerManager.NAME = name.equals("Local") ? " Local" : name;
        }
        if ((value = properties.get("server.linkweb")) != null) {
            String link = String.valueOf(value).trim();
            if (!link.isEmpty()) {
                ServerManager.LINK_WEB = link;
                ServerManager.DOMAIN = link;
            }
        }
        if ((value = properties.get("server.port")) != null) {
            ServerManager.PORT = Integer.parseInt(String.valueOf(value));
        }
        String linkServer = "";
        if ((value = properties.get("server.ip")) != null) {
            ServerManager.IP = String.valueOf(value);
            linkServer += ServerManager.NAME + ":" + ServerManager.IP + ":" + ServerManager.PORT + ":0,";
        }
        for (int i = 1; i <= 10; i++) {
            value = properties.get("server.sv" + i);
            if (value != null) {
                linkServer += String.valueOf(value) + ":0,";
            }
        }
        DataGame.LINK_IP_PORT = linkServer.isEmpty() ? "" : linkServer.substring(0, linkServer.length() - 1);
        if ((value = properties.get("server.waitlogin")) != null) {
            SECOND_WAIT_LOGIN = Byte.parseByte(String.valueOf(value));
        }
        if ((value = properties.get("server.maxperip")) != null) {
            MAX_PER_IP = Integer.parseInt(String.valueOf(value));
        }
        if ((value = properties.get("server.maxplayer")) != null) {
            MAX_PLAYER = Integer.parseInt(String.valueOf(value));
        }
        if ((value = properties.get("server.expserver")) != null) {
            RATE_EXP_SERVER = Byte.parseByte(String.valueOf(value));
        }
        if ((value = properties.get("server.local")) != null) {
            LOCAL = String.valueOf(value).toLowerCase().equals("true");
        }
        if ((value = properties.get("server.test")) != null) {
            TEST = String.valueOf(value).toLowerCase().equals("true");
        }
        if ((value = properties.get("server.daoautoupdater")) != null) {
            DAO_AUTO_UPDATER = String.valueOf(value).equalsIgnoreCase("true");
        }
    }

    /**
     * @param tileTypeFocus tile type: top, bot, left, right...
     * @return [tileMapId][tileType]
     */
    private int[][] readTileIndexTileType(int tileTypeFocus) {
        int[][] tileIndexTileType = null;
        try (DataInputStream dis = new DataInputStream(new FileInputStream("data/map/tile_set_info"))) {
            int numTileMap = dis.readUnsignedByte();
            tileIndexTileType = new int[numTileMap][];
            for (int i = 0; i < numTileMap; i++) {
                int numTileOfMap = dis.readUnsignedByte();
                for (int j = 0; j < numTileOfMap; j++) {
                    int tileType = dis.readInt();
                    int numIndex = dis.readUnsignedByte();
                    if (tileType == tileTypeFocus) {
                        tileIndexTileType[i] = new int[numIndex];
                    }
                    for (int k = 0; k < numIndex; k++) {
                        int typeIndex = dis.readUnsignedByte();
                        if (tileType == tileTypeFocus) {
                            tileIndexTileType[i][k] = typeIndex;

                        }
                    }
                }
            }
        } catch (IOException e) {
            Logger.logException(MapService.class, e);
        }
        return tileIndexTileType;
    }

    /**
     * @param mapId mapId
     * @return tile map for paint
     */
    private int[][] readTileMap(int mapId) {
        File f = new File("data/map/tile_map_data/" + mapId);
        if (!f.exists()) {
            return null;
        }
        int[][] tileMap = null;
        try {
            try (DataInputStream dis = new DataInputStream(new FileInputStream(f))) {
                int w = dis.readUnsignedByte();
                int h = dis.readUnsignedByte();
                tileMap = new int[h][w];
                for (int[] tm : tileMap) {
                    for (int j = 0; j < tm.length; j++) {
                        tm[j] = dis.readUnsignedByte();
                    }
                }
            }
        } catch (IOException e) {
            Logger.logException(Manager.class, e, "Không thể đọc tile_map_data cho mapId=" + mapId);
        }
        return tileMap;
    }

    public static Clan getClanById(int id) throws Exception {
        for (Clan clan : CLANS) {
            if (clan.id == id) {
                return clan;
            }
        }
        throw new Exception("Không tìm thấy clan id: " + id);
    }

    public static void addClan(Clan clan) {
        CLANS.add(clan);
    }

    public static int getNumClan() {
        return CLANS.size();

    }

    public static MobTemplate getMobTemplateByTemp(int mobTempId) {
        for (MobTemplate mobTemp : MOB_TEMPLATES) {
            if (mobTemp.id == mobTempId) {
                return mobTemp;
            }
        }
        return null;
    }

    public static byte getNFrameImageByName(String name) {
        Object n = IMAGES_BY_NAME.get(name);
        if (n != null) {
            return Byte.parseByte(String.valueOf(n));
        } else {
            return 0;
        }
    }
    public static void reloadShop() {
        try (Connection con = DBConnecter.getConnectionServer()) {
            // load shop
            List<Shop> newShops = ShopDAO.getShops(con);
            if (newShops != null) {
                SHOPS = new ArrayList<>(newShops);
            }
//            PHUC_LOIS = PhucLoiDAO.loadPhucLois(con);
            System.out.println("OPTIMUS LOADSHOP OK (" + SHOPS.size() + ")\n");
        } catch (Exception e) {
            Logger.logException(Manager.class, e, "Reload shop failed, keeping previous shop data");
        }
    }

}
