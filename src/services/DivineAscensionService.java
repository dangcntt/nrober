package services;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import consts.ConstItem;
import consts.ConstNpc;
import consts.ConstPlayer;
import intrinsic.Intrinsic;
import item.Item;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import map.service.NpcService;
import network.Message;
import player.Player;
import server.DBConnecter;
import skill.Skill;
import utils.Logger;
import utils.SkillUtil;
import utils.Util;

/**
 * Chuyển Sinh Thần Cảnh 120 Tỷ tại NPC ở nhà (Ông Gôhan / Ông Moori / Ông Paragus).
 * Cho phép chọn 1 trong 2 nhánh đối lập:
 *   - Thiên Sứ (nclass 3, divinePath=1): Merus / Whis / Vados (part 2172..2176, halo 31944)
 *   - Thần Hủy Diệt (nclass 4, divinePath=2): Beerus / Toppo / Bản Ngã (part 2177..2181, crest 32044)
 *
 * <p>Giữ nguyên {@code player.gender} (0/1/2) để không gãy 133 chỗ BE và 35 chỗ FE Unity.
 * Mọi trạng thái đồng bộ qua {@code cmd 120 sub 9} (State) & {@code sub 10} (VFX).
 */
public class DivineAscensionService {

    private static volatile DivineAscensionService instance;

    public static DivineAscensionService gI() {
        DivineAscensionService local = instance;
        if (local == null) {
            synchronized (DivineAscensionService.class) {
                local = instance;
                if (local == null) {
                    local = new DivineAscensionService();
                    instance = local;
                }
            }
        }
        return local;
    }

    // Chế độ thử nghiệm nội bộ: chỉ Admin thấy menu & sử dụng Chuyển Sinh Thần Cảnh 120 tỷ.
    // Đổi sang false khi sẵn sàng mở công khai cho toàn server.
    public static volatile boolean ADMIN_ONLY = true;

    public boolean canAccess(Player player) {
        return player != null && (!ADMIN_ONLY || player.isAdmin());
    }

    // Mốc sức mạnh & phí Chuyển Sinh Thần Cảnh 120 tỷ (dễ chỉnh 1 chỗ)
    public static final long REQ_POWER = 120_000_000_000L;
    public static final int COST_FIRST_TV = 500;
    public static final int COST_FIRST_GEM = 20000;
    public static final int COST_FIRST_THAN_KHI = 50;
    public static final int COST_FIRST_RELIC = 30;

    public static final int COST_SWITCH_PATH_TV = 250;
    public static final int COST_SWITCH_PATH_GEM = 10000;
    public static final int COST_SWITCH_PATH_THAN_KHI = 15;
    public static final int COST_SWITCH_PATH_RELIC = 15;
    public static final long SWITCH_PATH_CD_MS = 24L * 60L * 60L * 1000L;
    public static final long SWITCH_FORM_CD_MS = 10_000L;
    public static final long TOGGLE_ACTIVE_CD_MS = 30_000L;

    public static final int COST_STAMP_SKH_TV = 100;
    public static final int COST_STAMP_SKH_THAN_KHI = 5;
    public static final int COST_STAMP_SKH_RELIC = 5;

    // Mã option 172 param cho 6 bộ SKH Thần Cảnh (tránh param 1..5 của AscensionService)
    public static final int SKH_DAI_THIEN_SU = 201;
    public static final int SKH_MERUS = 202;
    public static final int SKH_WHIS = 203;
    public static final int SKH_BEERUS = 204;
    public static final int SKH_TOPPO = 205;
    public static final int SKH_ULTRA_EGO = 206;

    // Skill template IDs (slot 7 = KHIEN_NANG_LUONG = 19 dùng chung)
    public static final int[] SKILLS_THIEN_SU = {
        Skill.QUYEN_TRUONG_TRAM,
        Skill.THANH_QUANG_CHUONG,
        Skill.NGUNG_DONG_THOI_GIAN,
        Skill.DAO_NGUOC_THOI_GIAN,
        Skill.BAN_NANG_TU_VE,
        Skill.VONG_HAO_QUANG_PHONG_AN,
        Skill.KHIEN_NANG_LUONG,
        Skill.THAP_NHI_VU_TRU_TRAN,
        Skill.THIEN_PHAT_DAI_THIEN_SU
    };

    public static final int[] SKILLS_THAN_HUY_DIET = {
        Skill.LOAN_VU_MA_TRAO,
        Skill.LIEN_HOAN_DAN_HAKAI,
        Skill.BAO_NO_THAN_HUY_DIET,
        Skill.HO_DEN_TRONG_LUC,
        Skill.MUA_THIEN_THACH_DIET_THE,
        Skill.BUNG_TAY_XOA_SO,
        Skill.KHIEN_NANG_LUONG,
        Skill.THIEN_HA_HUY_DIET_CAU,
        Skill.HAKAI_TUYET_DIET
    };

    public static final String[] FORMS_TS = {"Merus", "Whis Tập Sự", "Vados Tập Sự"};
    public static final String[] FORMS_HD = {"Beerus", "Toppo Hakaishin", "Bản Ngã Tối Thượng"};

    // Bitmask cmd 120 sub 9
    public static final byte FLAG_ACTIVE = 0x01;
    public static final byte FLAG_UI_REFLEX = 0x02;
    public static final byte FLAG_TIME_STOP = 0x04;
    public static final byte FLAG_ANGEL_SEAL = 0x08;
    public static final byte FLAG_HAKAI_OVERDRIVE = 0x10;
    public static final byte FLAG_HAKAI_STUN = 0x20;

    // Bitmask cmd 120 sub 10
    public static final byte VFX_FLAG_CRIT_EXEC = 0x01;
    public static final byte VFX_FLAG_SHATTER = 0x02;

    private volatile boolean columnsEnsured = false;
    private final ConcurrentHashMap<Long, DivineState> cache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Byte> pendingPath = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Long> formCdMap = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, Long> toggleCdMap = new ConcurrentHashMap<>();

    public static class DivineState {
        public byte path;
        public byte form;
        public boolean active = true;
        public String skillsJson;
        public String intrinsicJson;
        public long switchCdUntil;
    }

    private void ensureColumns() {
        if (columnsEnsured) {
            return;
        }
        synchronized (this) {
            if (columnsEnsured) {
                return;
            }
            String[] alters = {
                "ALTER TABLE player_ascension ADD COLUMN divine_path TINYINT NOT NULL DEFAULT 0",
                "ALTER TABLE player_ascension ADD COLUMN divine_form TINYINT NOT NULL DEFAULT 0",
                "ALTER TABLE player_ascension ADD COLUMN divine_active TINYINT NOT NULL DEFAULT 1",
                "ALTER TABLE player_ascension ADD COLUMN divine_skills_json TEXT NULL",
                "ALTER TABLE player_ascension ADD COLUMN divine_intrinsic_json TEXT NULL",
                "ALTER TABLE player_ascension ADD COLUMN divine_switch_cd BIGINT NOT NULL DEFAULT 0"
            };
            try (Connection con = DBConnecter.getConnectionServer()) {
                for (String sql : alters) {
                    try (PreparedStatement ps = con.prepareStatement(sql)) {
                        ps.executeUpdate();
                    } catch (Exception ignored) {
                        // Column already exists or table needs migration script
                    }
                }
            } catch (Exception e) {
                Logger.logException(DivineAscensionService.class, e, "ensureColumns");
            }
            columnsEnsured = true;
        }
    }

    public DivineState getState(long playerId) {
        return cache.computeIfAbsent(playerId, this::loadFromDb);
    }

    private DivineState loadFromDb(long playerId) {
        ensureColumns();
        DivineState st = new DivineState();
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT divine_path, divine_form, divine_active, divine_skills_json, divine_intrinsic_json, divine_switch_cd "
                     + "FROM player_ascension WHERE player_id = ?")) {
            ps.setLong(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    st.path = rs.getByte("divine_path");
                    st.form = rs.getByte("divine_form");
                    st.active = rs.getByte("divine_active") != 0;
                    st.skillsJson = rs.getString("divine_skills_json");
                    st.intrinsicJson = rs.getString("divine_intrinsic_json");
                    st.switchCdUntil = rs.getLong("divine_switch_cd");
                }
            }
        } catch (Exception e) {
            Logger.logException(DivineAscensionService.class, e, "loadFromDb pid=" + playerId);
        }
        return st;
    }

    public void onPlayerLogin(Player player) {
        if (player == null || player.isBot || player.isPet || player.isBoss) {
            return;
        }
        if (!canAccess(player)) {
            player.divinePath = ConstPlayer.DIVINE_PATH_NONE;
            player.divineForm = 0;
            player.divineActive = false;
            return;
        }
        DivineState st = getState(player.id);
        player.divinePath = st.path;
        player.divineForm = (byte) Math.max(0, Math.min(2, st.form));
        player.divineActive = st.path > 0 && st.active;
        if (player.divineActive && player.playerSkill != null) {
            ensureDivineSkillsPresent(player);
        }
    }

    public void savePlayer(Player player) {
        if (player == null || player.isBot || player.isPet || player.isBoss || player.divinePath == 0) {
            return;
        }
        ensureColumns();
        DivineState st = getState(player.id);
        st.path = player.divinePath;
        st.form = player.divineForm;
        st.active = player.divineActive;
        // Keep DB row existing even if player never used old CS1-5 table
        String upsert = "INSERT INTO player_ascension (player_id, divine_path, divine_form, divine_active, divine_skills_json, divine_intrinsic_json, divine_switch_cd) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON DUPLICATE KEY UPDATE divine_path=VALUES(divine_path), divine_form=VALUES(divine_form), "
                + "divine_active=VALUES(divine_active), divine_skills_json=VALUES(divine_skills_json), "
                + "divine_intrinsic_json=VALUES(divine_intrinsic_json), divine_switch_cd=VALUES(divine_switch_cd)";
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement(upsert)) {
            ps.setLong(1, player.id);
            ps.setByte(2, st.path);
            ps.setByte(3, st.form);
            ps.setByte(4, (byte) (st.active ? 1 : 0));
            ps.setString(5, st.skillsJson);
            ps.setString(6, st.intrinsicJson);
            ps.setLong(7, st.switchCdUntil);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(DivineAscensionService.class, e, "savePlayer pid=" + player.id);
        }
    }

    public void evictCache(long playerId) {
        cache.remove(playerId);
        pendingPath.remove(playerId);
        formCdMap.remove(playerId);
        toggleCdMap.remove(playerId);
    }

    // ==================== MENU NPC Ở NHÀ ====================
    public void openMainMenu(Player player) {
        if (!canAccess(player) || player.nPoint == null) {
            return;
        }
        if (player.divinePath == ConstPlayer.DIVINE_PATH_NONE) {
            String msg = "Chuyển Sinh Thần Cảnh (120 tỷ sức mạnh)\n"
                    + "Giữ nguyên 100% sức mạnh, vàng ngọc, đồ đạc, đệ tử & nhiệm vụ.\n"
                    + "Chi phí lần đầu: " + COST_FIRST_TV + " Thỏi Vàng, "
                    + Util.numberToMoney(COST_FIRST_GEM) + " Ngọc, "
                    + COST_FIRST_THAN_KHI + " Thần Khí ĐTS\n"
                    + "+ " + COST_FIRST_RELIC + " Mảnh Quyền Trượng TS (nếu chọn Thiên Sứ)\n"
                    + "hoặc " + COST_FIRST_RELIC + " Hỏa Hồn Hủy Diệt (nếu chọn Thần Hủy Diệt).\n\n"
                    + "Hãy chọn 1 trong 2 cảnh giới tối thượng:";
            NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_DIVINE_CHOOSE_PATH, -1, msg,
                    "Thiên Sứ\n(Thời Gian)",
                    "Thần Hủy Diệt\n(Bạo Phát)",
                    "Đóng");
        } else {
            String pathName = getPathName(player.divinePath);
            String formName = getFormName(player.divinePath, player.divineForm);
            String stateStr = player.divineActive ? "Đang bật Thần" : "Hoàn Phàm (Gốc)";
            String toggleBtn = player.divineActive ? "Hoàn Phàm\n(Về Gốc)" : "Bật Dạng\nThần";
            byte otherCode = player.divinePath == ConstPlayer.DIVINE_PATH_THIEN_SU
                    ? ConstPlayer.DIVINE_PATH_THAN_HUY_DIET
                    : ConstPlayer.DIVINE_PATH_THIEN_SU;
            String otherPath = getPathName(otherCode);
            String msg = "Cảnh giới hiện tại: " + pathName + " (" + formName + ")\n"
                    + "Trạng thái: " + stateStr + "\n"
                    + "Đổi nhánh sang " + otherPath + ": " + COST_SWITCH_PATH_TV + " TV + "
                    + Util.numberToMoney(COST_SWITCH_PATH_GEM) + " Ngọc + "
                    + COST_SWITCH_PATH_THAN_KHI + " Thần Khí ĐTS + "
                    + COST_SWITCH_PATH_RELIC + " " + getRelicName(otherCode) + " (CD 24h).\n"
                    + "Khắc Ấn SKH Thần: " + COST_STAMP_SKH_TV + " TV + "
                    + COST_STAMP_SKH_THAN_KHI + " Thần Khí ĐTS + "
                    + COST_STAMP_SKH_RELIC + " " + getRelicName(player.divinePath) + ".";
            NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_DIVINE_MAIN, -1, msg,
                    "Đổi Dạng\nĐầu (3 kiểu)",
                    toggleBtn,
                    "Đổi Nhánh\n" + otherPath,
                    "Khắc Ấn\nSKH Thần",
                    "Đóng");
        }
    }

    public void handleMenu(Player player, int indexMenu, int select) {
        if (!canAccess(player)) {
            return;
        }
        switch (indexMenu) {
            case ConstNpc.MENU_DIVINE_CHOOSE_PATH -> {
                if (select == 0) {
                    pendingPath.put(player.id, ConstPlayer.DIVINE_PATH_THIEN_SU);
                    openFormPicker(player, ConstPlayer.DIVINE_PATH_THIEN_SU);
                } else if (select == 1) {
                    pendingPath.put(player.id, ConstPlayer.DIVINE_PATH_THAN_HUY_DIET);
                    openFormPicker(player, ConstPlayer.DIVINE_PATH_THAN_HUY_DIET);
                }
            }
            case ConstNpc.MENU_DIVINE_CHOOSE_FORM -> {
                if (select < 0 || select > 2) {
                    return;
                }
                byte chosenForm = (byte) select;
                if (player.divinePath == ConstPlayer.DIVINE_PATH_NONE) {
                    byte path = pendingPath.getOrDefault(player.id, ConstPlayer.DIVINE_PATH_THIEN_SU);
                    performFirstAscension(player, path, chosenForm);
                } else {
                    Byte switchTarget = pendingPath.remove(player.id);
                    if (switchTarget != null && switchTarget != player.divinePath) {
                        performSwitchPath(player, switchTarget, chosenForm);
                    } else {
                        performChangeForm(player, chosenForm);
                    }
                }
            }
            case ConstNpc.MENU_DIVINE_MAIN -> {
                switch (select) {
                    case 0 -> openFormPicker(player, player.divinePath);
                    case 1 -> performToggleActive(player);
                    case 2 -> {
                        byte other = player.divinePath == ConstPlayer.DIVINE_PATH_THIEN_SU
                                ? ConstPlayer.DIVINE_PATH_THAN_HUY_DIET
                                : ConstPlayer.DIVINE_PATH_THIEN_SU;
                        NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_DIVINE_CONFIRM_SWITCH_PATH, -1,
                                "Đổi nhánh sang " + getPathName(other) + "?\n"
                                + "Phí: " + COST_SWITCH_PATH_TV + " Thỏi Vàng + "
                                + Util.numberToMoney(COST_SWITCH_PATH_GEM) + " Ngọc + "
                                + COST_SWITCH_PATH_THAN_KHI + " Thần Khí ĐTS + "
                                + COST_SWITCH_PATH_RELIC + " " + getRelicName(other) + " (CD 24h).\n"
                                + "Giữ nguyên 100% sức mạnh, đồ đạc & nhiệm vụ.",
                                "Xác nhận\nđổi nhánh", "Hủy");
                    }
                    case 3 -> openSkhStampMenu(player);
                }
            }
            case ConstNpc.MENU_DIVINE_CONFIRM_SWITCH_PATH -> {
                if (select == 0) {
                    byte other = player.divinePath == ConstPlayer.DIVINE_PATH_THIEN_SU
                            ? ConstPlayer.DIVINE_PATH_THAN_HUY_DIET
                            : ConstPlayer.DIVINE_PATH_THIEN_SU;
                    pendingPath.put(player.id, other);
                    openFormPicker(player, other);
                }
            }
            case ConstNpc.MENU_DIVINE_SKH_CONVERT -> {
                if (select >= 0 && select <= 2) {
                    performStampSkhSet(player, select);
                }
            }
        }
    }

    private void openFormPicker(Player player, byte path) {
        String[] forms = path == ConstPlayer.DIVINE_PATH_THIEN_SU ? FORMS_TS : FORMS_HD;
        NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_DIVINE_CHOOSE_FORM, -1,
                "Chọn diện mạo " + getPathName(path) + ":", forms[0], forms[1], forms[2], "Hủy");
    }

    private void openSkhStampMenu(Player player) {
        String costInfo = "\nPhí: " + COST_STAMP_SKH_TV + " TV + "
                + COST_STAMP_SKH_THAN_KHI + " Thần Khí ĐTS + "
                + COST_STAMP_SKH_RELIC + " " + getRelicName(player.divinePath) + " / lượt (tự chọn 1 bộ):";
        if (player.divinePath == ConstPlayer.DIVINE_PATH_THIEN_SU) {
            NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_DIVINE_SKH_CONVERT, -1,
                    "Khắc Ấn SKH Thiên Sứ lên toàn bộ 5 món đang mặc (Áo/Quần/Găng/Giày/Rađa)" + costInfo,
                    "Set Đại\nThiên Sứ", "Set\nMerus", "Set\nWhis", "Hủy");
        } else {
            NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_DIVINE_SKH_CONVERT, -1,
                    "Khắc Ấn SKH Thần Hủy Diệt lên toàn bộ 5 món đang mặc (Áo/Quần/Găng/Giày/Rađa)" + costInfo,
                    "Set\nBeerus", "Set Toppo\nHakaishin", "Set Bản Ngã\nTối Thượng", "Hủy");
        }
    }

    private void performFirstAscension(Player player, byte path, byte form) {
        if (player.nPoint == null || player.nPoint.power < REQ_POWER) {
            Service.gI().sendThongBao(player, "Cần tối thiểu 120 tỷ sức mạnh để Chuyển Sinh Thần Cảnh!");
            return;
        }
        if (!chargeMaterials(player, COST_FIRST_TV, COST_FIRST_GEM, COST_FIRST_THAN_KHI, getRelicItemId(path), COST_FIRST_RELIC)) {
            return;
        }
        DivineState st = getState(player.id);
        st.skillsJson = serializeCurrentSkills(player);
        st.intrinsicJson = serializeCurrentIntrinsic(player);
        st.path = path;
        st.form = form;
        st.active = true;

        player.divinePath = path;
        player.divineForm = form;
        player.divineActive = true;

        applyDivineSkillSet(player, path);
        resetDivineIntrinsic(player, path);
        refreshPlayerVisualAndStats(player);
        savePlayer(player);
        Service.gI().sendThongBao(player,
                "Chúc mừng! Bạn đã Phi Thăng thành " + getPathName(path) + " (" + getFormName(path, form) + ")!");
    }

    private void performSwitchPath(Player player, byte newPath, byte form) {
        DivineState st = getState(player.id);
        long now = System.currentTimeMillis();
        if (now < st.switchCdUntil) {
            long remMin = Math.max(1L, (st.switchCdUntil - now) / 60_000L);
            Service.gI().sendThongBao(player, "Đang hồi chiêu đổi nhánh, vui lòng đợi thêm " + remMin + " phút!");
            return;
        }
        if (!chargeMaterials(player, COST_SWITCH_PATH_TV, COST_SWITCH_PATH_GEM,
                COST_SWITCH_PATH_THAN_KHI, getRelicItemId(newPath), COST_SWITCH_PATH_RELIC)) {
            return;
        }
        st.path = newPath;
        st.form = form;
        st.active = true;
        st.switchCdUntil = now + SWITCH_PATH_CD_MS;

        player.divinePath = newPath;
        player.divineForm = form;
        player.divineActive = true;

        applyDivineSkillSet(player, newPath);
        resetDivineIntrinsic(player, newPath);
        refreshPlayerVisualAndStats(player);
        savePlayer(player);
        Service.gI().sendThongBao(player,
                "Đã đổi nhánh sang " + getPathName(newPath) + " (" + getFormName(newPath, form) + ")!");
    }

    private void performChangeForm(Player player, byte form) {
        long now = System.currentTimeMillis();
        Long until = formCdMap.get(player.id);
        if (until != null && now < until) {
            Service.gI().sendThongBao(player, "Đợi vài giây trước khi đổi diện mạo tiếp!");
            return;
        }
        formCdMap.put(player.id, now + SWITCH_FORM_CD_MS);
        DivineState st = getState(player.id);
        st.form = form;
        player.divineForm = form;
        refreshPlayerVisualAndStats(player);
        savePlayer(player);
        Service.gI().sendThongBao(player, "Đã đổi diện mạo sang " + getFormName(player.divinePath, form) + "!");
    }

    private void performToggleActive(Player player) {
        long now = System.currentTimeMillis();
        Long until = toggleCdMap.get(player.id);
        if (until != null && now < until) {
            Service.gI().sendThongBao(player, "Đợi " + Math.max(1L, (until - now) / 1000L) + "s để chuyển dạng tiếp!");
            return;
        }
        toggleCdMap.put(player.id, now + TOGGLE_ACTIVE_CD_MS);
        DivineState st = getState(player.id);
        // Swap current skills & intrinsic with backup
        String curSkills = serializeCurrentSkills(player);
        String curIntr = serializeCurrentIntrinsic(player);
        String backupSkills = st.skillsJson;
        String backupIntr = st.intrinsicJson;
        st.skillsJson = curSkills;
        st.intrinsicJson = curIntr;

        boolean nextActive = !player.divineActive;
        st.active = nextActive;
        player.divineActive = nextActive;

        if (backupSkills != null && !backupSkills.isBlank()) {
            restoreSkillsFromJson(player, backupSkills);
        } else if (nextActive) {
            applyDivineSkillSet(player, player.divinePath);
        }
        if (backupIntr != null && !backupIntr.isBlank()) {
            restoreIntrinsicFromJson(player, backupIntr);
        } else if (nextActive) {
            resetDivineIntrinsic(player, player.divinePath);
        }
        refreshPlayerVisualAndStats(player);
        savePlayer(player);
        Service.gI().sendThongBao(player, nextActive ? "Đã kích hoạt Dạng Thần!" : "Đã Hoàn Phàm về hành tinh gốc!");
    }

    private void performStampSkhSet(Player player, int idx) {
        if (player.inventory == null || player.inventory.itemsBody == null || player.inventory.itemsBody.size() < 5) {
            return;
        }
        if (!chargeMaterials(player, COST_STAMP_SKH_TV, 0,
                COST_STAMP_SKH_THAN_KHI, getRelicItemId(player.divinePath), COST_STAMP_SKH_RELIC)) {
            return;
        }
        int param = (player.divinePath == ConstPlayer.DIVINE_PATH_THIEN_SU)
                ? (SKH_DAI_THIEN_SU + idx)
                : (SKH_BEERUS + idx);
        int stamped = 0;
        for (int i = 0; i < 5; i++) {
            Item item = player.inventory.itemsBody.get(i);
            if (item == null || !item.isNotNullItem()) {
                continue;
            }
            item.itemOptions.removeIf(io -> io != null && io.optionTemplate != null
                    && io.optionTemplate.id == 172 && io.param >= 201 && io.param <= 206);
            item.itemOptions.add(new Item.ItemOption(172, param));
            stamped++;
        }
        if (stamped > 0) {
            InventoryService.gI().sendItemBody(player);
            refreshPlayerVisualAndStats(player);
            Service.gI().sendThongBao(player, "Đã khắc ấn " + getSkhSetName(param) + " lên " + stamped + " món trang bị!");
        } else {
            Service.gI().sendThongBao(player, "Bạn cần mặc trang bị ở ô Áo/Quần/Găng/Giày/Rađa!");
        }
    }

    public static byte getEffectiveNClassId(Player pl) {
        if (pl != null && pl.divineActive) {
            if (pl.divinePath == ConstPlayer.DIVINE_PATH_THIEN_SU && server.Manager.NCLASS.size() > 3) {
                return 3;
            }
            if (pl.divinePath == ConstPlayer.DIVINE_PATH_THAN_HUY_DIET && server.Manager.NCLASS.size() > 4) {
                return 4;
            }
        }
        return pl != null ? pl.gender : 0;
    }

    // ==================== SKILL & INTRINSIC HELPERS ====================
    private void syncSkillShortCutToCurrentSkills(Player player) {
        if (player == null || player.playerSkill == null || player.playerSkill.skillShortCut == null) {
            return;
        }
        byte[] sc = player.playerSkill.skillShortCut;
        java.util.Arrays.fill(sc, (byte) -1);
        int idx = 0;
        if (player.playerSkill.skills != null) {
            for (Skill s : player.playerSkill.skills) {
                if (idx >= sc.length) {
                    break;
                }
                if (s != null && s.skillId != -1 && s.template != null) {
                    sc[idx++] = (byte) s.template.id;
                }
            }
        }
    }

    private void ensureDivineSkillsPresent(Player player) {
        if (player == null || player.playerSkill == null || player.playerSkill.skills == null) {
            return;
        }
        int[] expected = getSkillIds(player.divinePath);
        int nClassId = player.divinePath == ConstPlayer.DIVINE_PATH_THIEN_SU ? 3 : 4;
        boolean hasFirst = false;
        for (Skill s : player.playerSkill.skills) {
            if (s != null && s.template != null && s.template.id == expected[0]) {
                hasFirst = true;
                break;
            }
        }
        if (!hasFirst) {
            applyDivineSkillSet(player, player.divinePath);
            return;
        }
        // Normalize shared KHIEN_NANG_LUONG (19) to divine classId so skillId matches client nClass 3/4
        for (int i = 0; i < player.playerSkill.skills.size(); i++) {
            Skill s = player.playerSkill.skills.get(i);
            if (s != null && s.template != null && s.template.id == Skill.KHIEN_NANG_LUONG
                    && s.template.classId != nClassId) {
                int pt = Math.max(1, s.point);
                Skill replacement = SkillUtil.createSkillForClass(nClassId, Skill.KHIEN_NANG_LUONG, pt);
                if (replacement != null) {
                    replacement.lastTimeUseThisSkill = s.lastTimeUseThisSkill;
                    replacement.currLevel = s.currLevel;
                    player.playerSkill.skills.set(i, replacement);
                    if (player.playerSkill.skillSelect == s) {
                        player.playerSkill.skillSelect = replacement;
                    }
                }
            }
        }
        if (player.playerSkill.skillSelect == null && !player.playerSkill.skills.isEmpty()) {
            player.playerSkill.skillSelect = player.playerSkill.skills.get(0);
        }
        if (player.playerSkill.skillShortCut != null && player.playerSkill.skillShortCut.length > 0) {
            byte firstShortcut = player.playerSkill.skillShortCut[0];
            boolean matchesDivine = false;
            for (int tid : expected) {
                if (firstShortcut == (byte) tid) {
                    matchesDivine = true;
                    break;
                }
            }
            if (!matchesDivine) {
                syncSkillShortCutToCurrentSkills(player);
            }
        }
    }

    private void applyDivineSkillSet(Player player, byte path) {
        if (player.playerSkill == null) {
            return;
        }
        int nClassId = path == ConstPlayer.DIVINE_PATH_THIEN_SU ? 3 : 4;
        int[] ids = getSkillIds(path);
        List<Skill> newList = new ArrayList<>();
        for (int tid : ids) {
            Skill sk = SkillUtil.createSkillForClass(nClassId, tid, 1);
            if (sk != null) {
                newList.add(sk);
            }
        }
        if (!newList.isEmpty()) {
            player.playerSkill.skills = newList;
            player.playerSkill.skillSelect = newList.get(0);
            syncSkillShortCutToCurrentSkills(player);
        }
    }

    private void resetDivineIntrinsic(Player player, byte path) {
        if (player.playerIntrinsic == null) {
            return;
        }
        Intrinsic base = IntrinsicService.gI().getIntrinsicById(0);
        if (base != null) {
            player.playerIntrinsic.intrinsic = base;
            IntrinsicService.gI().sendInfoIntrinsic(player);
        }
    }

    private String serializeCurrentSkills(Player player) {
        JsonArray arr = new JsonArray();
        if (player.playerSkill != null && player.playerSkill.skills != null) {
            for (Skill s : player.playerSkill.skills) {
                if (s != null && s.template != null && s.skillId != -1) {
                    JsonObject o = new JsonObject();
                    o.addProperty("tid", s.template.id);
                    o.addProperty("pt", Math.max(1, s.point));
                    arr.add(o);
                }
            }
        }
        return arr.toString();
    }

    private void restoreSkillsFromJson(Player player, String json) {
        try {
            JsonArray arr = new JsonParser().parse(json).getAsJsonArray();
            List<Skill> restored = new ArrayList<>();
            for (JsonElement el : arr) {
                JsonObject o = el.getAsJsonObject();
                Skill sk = SkillUtil.createSkillForClass(player.gender, o.get("tid").getAsInt(), o.get("pt").getAsInt());
                if (sk != null) {
                    restored.add(sk);
                }
            }
            if (!restored.isEmpty()) {
                player.playerSkill.skills = restored;
                player.playerSkill.skillSelect = restored.get(0);
                syncSkillShortCutToCurrentSkills(player);
            }
        } catch (Exception e) {
            Logger.logException(DivineAscensionService.class, e, "restoreSkillsFromJson");
        }
    }

    private String serializeCurrentIntrinsic(Player player) {
        if (player.playerIntrinsic == null || player.playerIntrinsic.intrinsic == null) {
            return "";
        }
        JsonObject o = new JsonObject();
        o.addProperty("id", player.playerIntrinsic.intrinsic.id);
        o.addProperty("p1", player.playerIntrinsic.intrinsic.param1);
        o.addProperty("p2", player.playerIntrinsic.intrinsic.param2);
        return o.toString();
    }

    private void restoreIntrinsicFromJson(Player player, String json) {
        try {
            JsonObject o = new JsonParser().parse(json).getAsJsonObject();
            Intrinsic intr = IntrinsicService.gI().getIntrinsicById(o.get("id").getAsInt());
            if (intr != null) {
                intr.param1 = o.get("p1").getAsShort();
                intr.param2 = o.get("p2").getAsShort();
                player.playerIntrinsic.intrinsic = intr;
                IntrinsicService.gI().sendInfoIntrinsic(player);
            }
        } catch (Exception e) {
            Logger.logException(DivineAscensionService.class, e, "restoreIntrinsicFromJson");
        }
    }

    public static int getRelicItemId(byte path) {
        return path == ConstPlayer.DIVINE_PATH_THIEN_SU
                ? ConstItem.MANH_QUYEN_TRUONG_THIEN_SU
                : ConstItem.HOA_HON_HUY_DIET;
    }

    public static String getRelicName(byte path) {
        return path == ConstPlayer.DIVINE_PATH_THIEN_SU
                ? "Mảnh Quyền Trượng Thiên Sứ"
                : "Hỏa Hồn Hủy Diệt";
    }

    private boolean chargeMaterials(Player player, int tvNeed, int gemNeed, int thanKhiNeed, int relicItemId, int relicNeed) {
        synchronized (player.inventory) {
            if (gemNeed > 0 && player.inventory.gem < gemNeed) {
                Service.gI().sendThongBao(player, "Thiếu " + Util.numberToMoney(gemNeed - player.inventory.gem) + " Ngọc Xanh!");
                return false;
            }
            Item tvItem = tvNeed > 0 ? InventoryService.gI().findItemBag(player, ConstItem.THOI_VANG) : null;
            if (tvNeed > 0 && (tvItem == null || tvItem.quantity < tvNeed)) {
                int have = tvItem == null ? 0 : tvItem.quantity;
                Service.gI().sendThongBao(player, "Thiếu " + (tvNeed - have) + " Thỏi Vàng!");
                return false;
            }
            Item thanKhiItem = thanKhiNeed > 0 ? InventoryService.gI().findItemBag(player, ConstItem.THAN_KHI_DAI_THIEN_SU) : null;
            if (thanKhiNeed > 0 && (thanKhiItem == null || thanKhiItem.quantity < thanKhiNeed)) {
                int have = thanKhiItem == null ? 0 : thanKhiItem.quantity;
                Service.gI().sendThongBao(player, "Thiếu " + (thanKhiNeed - have) + " Thần Khí Đại Thiên Sứ!");
                return false;
            }
            Item relicItem = relicNeed > 0 ? InventoryService.gI().findItemBag(player, relicItemId) : null;
            if (relicNeed > 0 && (relicItem == null || relicItem.quantity < relicNeed)) {
                int have = relicItem == null ? 0 : relicItem.quantity;
                String rName = relicItemId == ConstItem.MANH_QUYEN_TRUONG_THIEN_SU
                        ? "Mảnh Quyền Trượng Thiên Sứ"
                        : "Hỏa Hồn Hủy Diệt";
                Service.gI().sendThongBao(player, "Thiếu " + (relicNeed - have) + " " + rName + "!");
                return false;
            }
            if (gemNeed > 0) {
                player.inventory.gem -= gemNeed;
            }
            if (tvNeed > 0 && tvItem != null) {
                InventoryService.gI().subQuantityItemsBag(player, tvItem, tvNeed);
            }
            if (thanKhiNeed > 0 && thanKhiItem != null) {
                InventoryService.gI().subQuantityItemsBag(player, thanKhiItem, thanKhiNeed);
            }
            if (relicNeed > 0 && relicItem != null) {
                InventoryService.gI().subQuantityItemsBag(player, relicItem, relicNeed);
            }
            InventoryService.gI().sendItemBags(player);
            PlayerService.gI().sendInfoHpMpMoney(player);
            return true;
        }
    }

    private void refreshPlayerVisualAndStats(Player player) {
        if (player.setClothes != null) {
            player.setClothes.setup();
        }
        if (player.nPoint != null) {
            player.nPoint.calPoint();
        }
        Service.gI().point(player);
        Service.gI().player(player);
        if (player.playerSkill != null) {
            player.playerSkill.sendSkillShortCut();
        }
        Service.gI().Send_Caitrang(player);
        Service.gI().Send_Info_NV(player);
        broadcastDivineState(player);
    }

    // ==================== CMD 120 SUB 9 & SUB 10 SYNC ====================
    public byte buildStateFlags(Player player) {
        byte flags = 0;
        if (player.divineActive && player.divinePath > 0) {
            flags |= FLAG_ACTIVE;
        }
        if (player.effectSkill != null) {
            if (player.effectSkill.isUiReflex) {
                flags |= FLAG_UI_REFLEX;
            }
            if (player.effectSkill.isTimeStopped) {
                flags |= FLAG_TIME_STOP;
            }
            if (player.effectSkill.isAngelSealed) {
                flags |= FLAG_ANGEL_SEAL;
            }
            if (player.effectSkill.isHakaiOverdrive) {
                flags |= FLAG_HAKAI_OVERDRIVE;
            }
            if (player.effectSkill.isHakaiStun) {
                flags |= FLAG_HAKAI_STUN;
            }
        }
        return flags;
    }

    public void sendDivineState(Player target, Player viewer) {
        if (target == null || viewer == null || viewer.getSession() == null) {
            return;
        }
        if (ADMIN_ONLY && !canAccess(viewer)) {
            return;
        }
        Message msg = null;
        try {
            byte flags = buildStateFlags(target);
            short uiTenths = target.effectSkill != null ? (short) Math.round(target.effectSkill.getUiChargeSeconds() * 10.0) : 0;
            short durSec = 0;
            long now = System.currentTimeMillis();
            if (target.effectSkill != null) {
                if (target.effectSkill.isUiReflex) {
                    durSec = (short) Math.max(0L, (target.effectSkill.lastTimeUiReflex + target.effectSkill.timeUiReflex - now) / 1000L);
                } else if (target.effectSkill.isHakaiOverdrive) {
                    durSec = (short) Math.max(0L, (target.effectSkill.lastTimeHakaiOverdrive + target.effectSkill.timeHakaiOverdrive - now) / 1000L);
                } else if (target.effectSkill.isTimeStopped) {
                    durSec = (short) Math.max(0L, (target.effectSkill.lastTimeTimeStop + target.effectSkill.timeTimeStop - now) / 1000L);
                }
            }
            msg = new Message(120);
            msg.writer().writeByte(9);
            msg.writer().writeByte(1); // schemaVer
            msg.writer().writeInt((int) target.id);
            msg.writer().writeByte(target.divinePath);
            msg.writer().writeByte(target.divineForm);
            msg.writer().writeByte(flags);
            msg.writer().writeShort(uiTenths);
            msg.writer().writeShort(durSec);
            viewer.sendMessage(msg);
        } catch (Exception ignored) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void broadcastDivineState(Player target) {
        if (target == null || target.zone == null) {
            return;
        }
        try {
            for (Player viewer : target.zone.getPlayers()) {
                if (viewer != null && !viewer.isBot && !viewer.isPet && !viewer.isBoss) {
                    sendDivineState(target, viewer);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void broadcastDivineSkillVfx(Player caster, int skillTemplateId, byte targetType, int targetId,
                                        int tx, int ty, int param1, byte flags) {
        if (caster == null || caster.zone == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(120);
            msg.writer().writeByte(10);
            msg.writer().writeByte(1); // schemaVer
            msg.writer().writeInt((int) caster.id);
            msg.writer().writeShort((short) skillTemplateId);
            msg.writer().writeByte(targetType);
            msg.writer().writeInt(targetId);
            msg.writer().writeShort((short) Math.max(-32768, Math.min(32767, tx)));
            msg.writer().writeShort((short) Math.max(-32768, Math.min(32767, ty)));
            msg.writer().writeShort((short) Math.max(-32768, Math.min(32767, param1)));
            msg.writer().writeByte(flags);
            if (ADMIN_ONLY) {
                for (Player viewer : caster.zone.getPlayers()) {
                    if (viewer != null && !viewer.isBot && !viewer.isPet && !viewer.isBoss && canAccess(viewer)) {
                        viewer.sendMessage(msg);
                    }
                }
            } else {
                Service.gI().sendMessAllPlayerInMap(caster, msg);
            }
        } catch (Exception ignored) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void syncMapOnEnter(Player player) {
        if (player == null || player.zone == null || player.isBot || player.isPet || player.isBoss) {
            return;
        }
        try {
            if (player.divinePath > 0) {
                broadcastDivineState(player);
            }
            for (Player other : player.zone.getPlayers()) {
                if (other != null && other != player && other.divinePath > 0) {
                    sendDivineState(other, player);
                }
            }
        } catch (Exception ignored) {
        }
    }

    public static int[] getSkillIds(byte path) {
        return path == ConstPlayer.DIVINE_PATH_THIEN_SU ? SKILLS_THIEN_SU : SKILLS_THAN_HUY_DIET;
    }

    public static String getPathName(byte path) {
        return path == ConstPlayer.DIVINE_PATH_THIEN_SU ? "Thiên Sứ"
                : path == ConstPlayer.DIVINE_PATH_THAN_HUY_DIET ? "Thần Hủy Diệt" : "Gốc";
    }

    public static String getFormName(byte path, byte form) {
        int idx = Math.max(0, Math.min(2, form));
        return path == ConstPlayer.DIVINE_PATH_THIEN_SU ? FORMS_TS[idx] : FORMS_HD[idx];
    }

    public static String getSkhSetName(int param) {
        return switch (param) {
            case SKH_DAI_THIEN_SU -> "Set Đại Thiên Sứ";
            case SKH_MERUS -> "Set Merus";
            case SKH_WHIS -> "Set Whis";
            case SKH_BEERUS -> "Set Beerus";
            case SKH_TOPPO -> "Set Toppo Hakaishin";
            case SKH_ULTRA_EGO -> "Set Bản Ngã Tối Thượng";
            default -> "SKH Thần Cảnh";
        };
    }

    public static short getDivineHeadPart(byte path, byte form) {
        int idx = Math.max(0, Math.min(2, form));
        return (short) (path == ConstPlayer.DIVINE_PATH_THIEN_SU ? (2172 + idx) : (2177 + idx));
    }

    public static short getDivineBodyPart(byte path) {
        return (short) (path == ConstPlayer.DIVINE_PATH_THIEN_SU ? 2175 : 2180);
    }

    public static short getDivineLegPart(byte path) {
        return (short) (path == ConstPlayer.DIVINE_PATH_THIEN_SU ? 2176 : 2181);
    }
}
