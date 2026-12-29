package npc_list;

import boss.BossID;
import combine.CombineService;
import consts.ConstNpc;
import event.EventManager;
import item.Item;
import java.io.IOException;
import map.service.ChangeMapService;
import network.Message;
import npc.Npc;
import player.NPoint;
import player.Player;
import player.SetClothes;
import player_badges.BadgesData;
import player_badges.BadgesService;
import player_badges.BagesTemplate;
import services.InventoryService;
import server.Manager;
import services.OpenPowerService;
import services.Service;
import services.SkillService;
import services.TaskService;
import services_dungeon.TrainingService;
import shop.ShopService;
import skill.Skill;
import utils.SkillUtil;
import utils.Util;

public class Whis extends Npc {

    private static final int COST_HD = 50_000_000;
    private static final int MENU_OPEN_LIMIT_120B = 7;
    private static final int MENU_BADGE_NGUC_TU = 8;
    private static final int BADGE_ID_KE_PHA_NGUC_TU = 19;
    private static final int FALLBACK_EFFECT_KE_PHA_NGUC_TU = 230;
    private static final int COST_POINT_NGUC_TU = 10;
    private static final int COST_THOI_VANG_NGUC_TU = 10;

    public Whis(int mapId, int status, int cx, int cy, int tempId, int avatar) {
        super(mapId, status, cx, cy, tempId, avatar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
            return;
        }

        switch (this.mapId) {
            case 154 -> {
                java.util.List<String> opts = new java.util.ArrayList<>(java.util.Arrays.asList(
                        "Nói chuyện", "Học\ntuyệt kỹ", "Top 100", "[LV:" + (player.traning.getTop() + 1) + "]",
                        "Mở giới hạn\n110-120 tỷ",
                        "Danh hiệu\nNgục Tù"));
                boolean mapsAdminLocked = EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY
                        || EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY;
                boolean show193 = EventManager.FEATURE_NEW_MAPS_193_200
                        && (!mapsAdminLocked || player.isAdmin());
                boolean show195 = EventManager.FEATURE_MAPS_195_196
                        && (!mapsAdminLocked || player.isAdmin());
                if (show193) {
                    opts.add(mapsAdminLocked
                            ? "Vũ Trụ 6\n(Admin Test)"
                            : "Vũ Trụ 6\n(Map 193)");
                }
                if (show195) {
                    opts.add(mapsAdminLocked
                            ? "Địa Ngục\n(Admin Test)"
                            : "Địa Ngục\n(Map 195)");
                }
                createOtherMenu(player, ConstNpc.BASE_MENU,
                        "Thử đánh với ta xem nào.\nNgươi còn 1 lượt nữa cơ mà.",
                        opts.toArray(new String[0]));
            }
            case 164 ->
                createOtherMenu(player, ConstNpc.BASE_MENU,
                        "Ta có thể giúp gì cho ngươi?", "Quay về", "Từ chối");
            case 48 ->
                createOtherMenu(player, ConstNpc.BASE_MENU, "Coming Soon");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player)) {
            return;
        }

        if (player.idMark.isBaseMenu()) {
            handleBaseMenu(player, select);
        } else {
            switch (player.idMark.getIndexMenu()) {
                case 5 ->
                    handleCheTaoTrangBiThienSu(player, select);
                case ConstNpc.MENU_START_COMBINE -> {
                    if (select == 0 && player.combineNew != null) {
                        int type = player.combineNew.typeCombine;
                        boolean canDaiThienSu = EventManager.FEATURE_DAI_THIEN_SU
                                && (!EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || player.isAdmin());
                        if (type == CombineService.CHE_TAO_TRANG_BI_THIEN_SU
                                || (type == CombineService.CHE_TAO_TRANG_BI_DAI_THIEN_SU && canDaiThienSu)) {
                            CombineService.gI().startCombine(player);
                        }
                    }
                }
                case 6 ->
                    handleHocTuyetKy(player, select);
                case MENU_OPEN_LIMIT_120B ->
                    handleLimitPower120B(player, select);
                case MENU_BADGE_NGUC_TU ->
                    handleBadgeNgucTu(player, select);
            }
        }
    }

    private void handleBaseMenu(Player player, int select) {
        Item biKiepTuyetKy = InventoryService.gI().findItem(player.inventory.itemsBag, 1229);

        switch (select) {
            case 0 -> {
                if (this.mapId == 154) {
                    boolean canDaiThienSu = EventManager.FEATURE_DAI_THIEN_SU
                            && (!EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || player.isAdmin());
                    if (canDaiThienSu) {
                        createOtherMenu(player, 5,
                                "Ta sẽ giúp ngươi chế tạo trang bị Thiên Sứ / Đại Thiên Sứ",
                                "Shop thiên sứ", "Chế tạo", "Chế tạo\nĐại Thiên Sứ", "Từ chối");
                    } else {
                        createOtherMenu(player, 5,
                                "Ta sẽ giúp ngươi chế tạo trang bị thiên sứ",
                                "Shop thiên sứ", "Chế tạo", "Từ chối");
                    }
                } else if (this.mapId == 164) {
                    ChangeMapService.gI().changeMapInYard(player, 154, -1, 758);
                }
            }
            case 1 -> {
                if (this.mapId == 154) {
                    showSkillLearningMenu(player, biKiepTuyetKy);
                }
            }
            case 2 -> {
                if (this.mapId == 154) {
                    Service.gI().showListTop(player, Manager.Topwhis);
                }
            }
            case 3 -> {
                if (this.mapId == 154) {
                    TrainingService.gI().callBoss(player, BossID.WHIS, false);
                }
            }
            case 4 -> {
                if (this.mapId == 154) {
                    openLimitPower120BMenu(player);
                }
            }
            case 5 -> {
                if (this.mapId == 154) {
                    openBadgeNgucTuMenu(player);
                }
            }
            case 6, 7 -> {
                if (this.mapId == 154) {
                    int idx = 6;
                    boolean mapsAdminLocked = EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY
                            || EventManager.FEATURE_NEW_MAPS_ADMIN_ONLY;
                    boolean show193 = EventManager.FEATURE_NEW_MAPS_193_200
                            && (!mapsAdminLocked || player.isAdmin());
                    boolean show195 = EventManager.FEATURE_MAPS_195_196
                            && (!mapsAdminLocked || player.isAdmin());
                    if (show193 && select == idx++) {
                        if (!player.isAdmin() && (player.nPoint == null || player.nPoint.power < 15_000_000_000L)) {
                            Service.gI().sendThongBao(player, "Cần đạt ít nhất 15 Tỷ sức mạnh để tiến vào Lõi Hủy Diệt U6!");
                            return;
                        }
                        ChangeMapService.gI().changeMapBySpaceShip(player, 193, -1, 160);
                        return;
                    }
                    if (show195 && select == idx) {
                        if (!player.isAdmin() && (player.nPoint == null || player.nPoint.power < 15_000_000_000L)) {
                            Service.gI().sendThongBao(player, "Cần đạt ít nhất 15 Tỷ sức mạnh để tiến vào Địa Ngục Dung Nham!");
                            return;
                        }
                        ChangeMapService.gI().changeMapBySpaceShip(player, 195, -1, 160);
                    }
                }
            }
        }
    }

    private void openBadgeNgucTuMenu(Player player) {
        Item thoiVang = InventoryService.gI().findItemBag(player, 457);
        int goldBars = thoiVang != null ? thoiVang.quantity : 0;
        createOtherMenu(player, MENU_BADGE_NGUC_TU,
                "Đổi Danh hiệu Kẻ phá Ngục Tù (30 ngày)\n"
                + "Yêu cầu:\n"
                + "- Điểm Ngục Tù: " + player.point_sukien2 + "/" + COST_POINT_NGUC_TU + "\n"
                + "- Thỏi vàng: " + goldBars + "/" + COST_THOI_VANG_NGUC_TU,
                "Đổi ngay", "Đóng");
    }

    private void handleBadgeNgucTu(Player player, int select) {
        if (select != 0 || player == null || player.inventory == null) {
            return;
        }
        int idEffect = resolveBadgeNgucTuEffect();
        boolean granted = false;
        String errMsg = null;
        synchronized (player.inventory) {
            java.util.List<BadgesData> badges = player.dataBadges;
            if (badges != null) {
                synchronized (badges) {
                    for (BadgesData badge : badges) {
                        if (badge != null && badge.idBadGes == idEffect && badge.timeofUseBadges > System.currentTimeMillis()) {
                            errMsg = "Bạn đã sở hữu danh hiệu Kẻ phá Ngục Tù rồi!";
                            break;
                        }
                    }
                    if (errMsg == null) {
                        if (player.point_sukien2 < COST_POINT_NGUC_TU) {
                            errMsg = "Bạn cần ít nhất " + COST_POINT_NGUC_TU + " điểm Ngục Tù (hiện có: " + player.point_sukien2 + ")!";
                        } else {
                            Item thoiVang = InventoryService.gI().findItemBag(player, 457);
                            if (thoiVang == null || thoiVang.quantity < COST_THOI_VANG_NGUC_TU) {
                                errMsg = "Bạn cần đủ " + COST_THOI_VANG_NGUC_TU + " Thỏi vàng!";
                            } else {
                                player.point_sukien2 -= COST_POINT_NGUC_TU;
                                InventoryService.gI().subQuantityItemsBag(player, thoiVang, COST_THOI_VANG_NGUC_TU);

                                BadgesData existing = null;
                                for (BadgesData badge : badges) {
                                    if (badge != null && badge.idBadGes == idEffect) {
                                        existing = badge;
                                        break;
                                    }
                                }
                                if (existing != null) {
                                    existing.timeofUseBadges = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000L;
                                    BadgesService.turnOnBadges(player, idEffect);
                                } else {
                                    new BadgesData(player, idEffect, 30);
                                }
                                granted = true;
                            }
                        }
                    }
                }
            } else {
                if (player.point_sukien2 < COST_POINT_NGUC_TU) {
                    errMsg = "Bạn cần ít nhất " + COST_POINT_NGUC_TU + " điểm Ngục Tù (hiện có: " + player.point_sukien2 + ")!";
                } else {
                    Item thoiVang = InventoryService.gI().findItemBag(player, 457);
                    if (thoiVang == null || thoiVang.quantity < COST_THOI_VANG_NGUC_TU) {
                        errMsg = "Bạn cần đủ " + COST_THOI_VANG_NGUC_TU + " Thỏi vàng!";
                    } else {
                        player.point_sukien2 -= COST_POINT_NGUC_TU;
                        InventoryService.gI().subQuantityItemsBag(player, thoiVang, COST_THOI_VANG_NGUC_TU);
                        new BadgesData(player, idEffect, 30);
                        granted = true;
                    }
                }
            }
        }
        if (errMsg != null) {
            Service.gI().sendThongBao(player, errMsg);
            return;
        }
        if (granted) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Chúc mừng! Bạn đã nhận được danh hiệu Kẻ phá Ngục Tù (30 ngày)!");
        }
    }

    private int resolveBadgeNgucTuEffect() {
        for (BagesTemplate template : Manager.BAGES_TEMPLATES) {
            if (template.id == BADGE_ID_KE_PHA_NGUC_TU) {
                return template.idEffect;
            }
        }
        return FALLBACK_EFFECT_KE_PHA_NGUC_TU;
    }

    private void openLimitPower120BMenu(Player player) {
        int maxWhis = Math.max(player.traning != null ? player.traning.getTop() : 0, player.thachdauwhis);
        int reqTier = OpenPowerService.getRequiredEquipTierForNextLimit((byte) Math.max(player.nPoint.limitPower, 10));
        String reqText = reqTier > 0
                ? "\nYêu cầu trang bị: Đủ 5 món " + SetClothes.getEquipTierName(reqTier) + " trở lên"
                : "";
        createOtherMenu(player, MENU_OPEN_LIMIT_120B,
                "Ta có thể giúp ngươi mở giới hạn sức mạnh vượt ngưỡng 100 tỷ.\n"
                + "Thành tích Whis cao nhất của con: LV " + maxWhis
                + "\nChi phí mỗi lần mở: " + Util.numberToMoney(OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER) + " vàng"
                + reqText,
                "Mở giới hạn\n110 tỷ (Sư phụ)",
                "Mở giới hạn\n120 tỷ (Sư phụ)",
                "Mở giới hạn\nĐệ tử (100-120 tỷ)",
                "Đóng");
    }

    private void handleLimitPower120B(Player player, int select) {
        int maxWhis = Math.max(player.traning != null ? player.traning.getTop() : 0, player.thachdauwhis);
        switch (select) {
            case 0 ->
                handleUnlockMasterLimit(player, (byte) 10, 20, maxWhis, "110 tỷ");
            case 1 ->
                handleUnlockMasterLimit(player, (byte) 11, 30, maxWhis, "120 tỷ");
            case 2 ->
                handleUnlockPetLimit(player);
        }
    }

    private void handleUnlockMasterLimit(Player player, byte requiredLimit, int requiredWhis, int maxWhis, String label) {
        boolean unlocked = false;
        synchronized (player.inventory) {
            if (player.nPoint.limitPower < requiredLimit) {
                Service.gI().sendThongBao(player, "Bạn cần mở giới hạn " + (requiredLimit == 10 ? "100 tỷ" : "110 tỷ") + " trước!");
                return;
            }
            if (player.nPoint.limitPower > requiredLimit) {
                Service.gI().sendThongBao(player, "Bạn đã mở giới hạn " + label + " rồi!");
                return;
            }
            if (maxWhis < requiredWhis) {
                Service.gI().sendThongBao(player, "Cần đạt thành tích Whis LV " + requiredWhis + " (hiện tại: LV " + maxWhis + ")!");
                return;
            }
            if (player.inventory.gold < OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER) {
                Service.gI().sendThongBao(player, "Bạn không đủ vàng để mở, còn thiếu "
                        + Util.numberToMoney(OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER - player.inventory.gold) + " vàng");
                return;
            }
            if (OpenPowerService.gI().openPowerSpeed(player)) {
                player.inventory.gold -= OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER;
                unlocked = true;
            }
        }
        if (unlocked) {
            Service.gI().sendMoney(player);
        }
    }

    private void handleUnlockPetLimit(Player player) {
        boolean unlocked = false;
        synchronized (player.inventory) {
            if (player.pet == null) {
                Service.gI().sendThongBao(player, "Bạn chưa có đệ tử!");
                return;
            }
            if (player.pet.nPoint.limitPower < 10) {
                Service.gI().sendThongBao(player, "Đệ tử cần đạt giới hạn 100 tỷ (mở tại Tổ sư Kaio) trước!");
                return;
            }
            if (player.pet.nPoint.limitPower >= NPoint.MAX_LIMIT) {
                Service.gI().sendThongBao(player, "Giới hạn sức mạnh của đệ tử đã đạt tối đa 120 tỷ!");
                return;
            }
            if (player.inventory.gold < OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER) {
                Service.gI().sendThongBao(player, "Bạn không đủ vàng để mở, còn thiếu "
                        + Util.numberToMoney(OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER - player.inventory.gold) + " vàng");
                return;
            }
            if (OpenPowerService.gI().openPowerSpeed(player.pet)) {
                player.inventory.gold -= OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER;
                unlocked = true;
            }
        }
        if (unlocked) {
            Service.gI().sendMoney(player);
        }
    }

    private void handleCheTaoTrangBiThienSu(Player player, int select) {
        switch (select) {
            case 0 ->
                ShopService.gI().opendShop(player, "THIEN_SU", false);
            case 1 -> {
                if (!player.setClothes.checkSetDes()) {
                    createOtherMenu(player, ConstNpc.IGNORE_MENU,
                            "Ngươi hãy trang bị đủ 5 món trang bị Hủy Diệt rồi ta nói chuyện tiếp.", "OK");
                } else {
                    CombineService.gI().openTabCombine(player, CombineService.CHE_TAO_TRANG_BI_THIEN_SU);
                }
            }
            case 2 -> {
                if (EventManager.FEATURE_DAI_THIEN_SU
                        && (!EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || player.isAdmin())) {
                    CombineService.gI().openTabCombine(player, CombineService.CHE_TAO_TRANG_BI_DAI_THIEN_SU);
                }
            }
        }
    }

    private void showSkillLearningMenu(Player player, Item biKiep) {
        int skillId = switch (player.gender) {
            case 0 ->
                Skill.SUPER_KAME;
            case 1 ->
                Skill.MA_PHONG_BA;
            default ->
                Skill.LIEN_HOAN_CHUONG;
        };

        Skill currentSkill = SkillUtil.getSkillbyId(player, skillId);
        boolean canLearn = (currentSkill == null || currentSkill.point == 0);

        String skillName = switch (player.gender) {
            case 0 ->
                "Super kamejoko";
            case 1 ->
                "Ma phong ba";
            default ->
                "Ca đíc liên hoàn chưởng";
        };

        int requiredBk = canLearn ? 9999 : 999;
        String message = "|1|Ta sẽ dạy ngươi tuyệt kỹ " + skillName
                + (canLearn ? " 1" : " " + (currentSkill.point + 1));

        if (biKiep != null) {
            message += "\n|7|Bí kíp tuyệt kỹ: " + biKiep.quantity + "/" + requiredBk;
        } else {
            message += "\n|7|Bí kíp tuyệt kỹ: 0/" + requiredBk;
        }

        message += "\n|2|Giá vàng: 10.000.000\n|2|Giá ngọc: 99";
        createOtherMenu(player, 6, message, "Đồng ý", "Từ chối");

    }

    private void handleHocTuyetKy(Player player, int select) {
        if (select != 0) {
            return;
        }

        synchronized (player.inventory) {
            Item sach = InventoryService.gI().findItemBag(player, 1229);
            if (sach == null) {
                return;
            }

            if (player.inventory.gold < 10_000_000 || player.inventory.gem < 99 || player.nPoint.power < 60_000_000_000L) {
                Service.gI().sendThongBao(player, "Bạn không đủ điều kiện học tuyệt kỹ!");
                return;
            }

            int skillId = player.gender == 0 ? Skill.SUPER_KAME : (player.gender == 1 ? Skill.MA_PHONG_BA : Skill.LIEN_HOAN_CHUONG);
            int iconSkill = player.gender == 0 ? 11162 : (player.gender == 1 ? 11194 : 11193);
            Skill currentSkill = SkillUtil.getSkillbyId(player, skillId);

            boolean isNewSkill = (currentSkill == null || currentSkill.point == 0);

            if (isNewSkill) {
                if (sach.quantity >= 9999) {
                    learnNewSkill(player, sach, skillId, iconSkill);
                } else {
                    int missing = 9999 - sach.quantity;
                    Service.gI().sendThongBao(player, "Ngươi còn thiếu " + missing + " bí kíp nữa.\nHãy tìm đủ rồi đến gặp ta.");
                }
            } else {
                if (sach.quantity >= 999) {
                    if (currentSkill.currLevel < 1000) {
                        npcChat(player, "Ngươi chưa luyện skill đến mức thành thạo. Luyện thêm đi.");
                    } else if (currentSkill.point >= 9) {
                        npcChat(player, "Skill của ngươi đã đạt cấp tối đa.");
                    } else {
                        upgradeSkill(player, sach, currentSkill);
                    }
                } else {
                    int missing = 999 - sach.quantity;
                    Service.gI().sendThongBao(player, "Ngươi còn thiếu " + missing + " bí kíp nữa.\nHãy tìm đủ rồi đến gặp ta.");
                }
            }
        }
    }

    private void learnNewSkill(Player player, Item sach, int skillId, int iconSkill) {
        boolean success = Util.isTrue(15, 15);
        String message = success ? "Học skill thành công!" : "Tư chất kém!";
        String npcMessage = success ? "Chúc mừng con nhé!" : "Con cần cố gắng thêm nhé!";
        int usedBk = success ? 9999 : 99;
        if (!success) {
            iconSkill = 15313;
        }

        // Deduct cost BEFORE mutating skill or sending network effect so IOException cannot grant a free skill
        InventoryService.gI().subQuantityItemsBag(player, sach, usedBk);
        player.inventory.gold -= 10_000_000;
        player.inventory.gem -= 99;

        if (success) {
            SkillService.gI().learSkillSpecial(player, (byte) skillId);
        }

        Service.gI().sendMoney(player);
        InventoryService.gI().sendItemBags(player);

        try {
            sendLearnSkillEffect(player, iconSkill, usedBk);
        } catch (IOException e) {
            e.printStackTrace();
        }
        npcChat(player, npcMessage);
        Service.gI().sendThongBao(player, message);
    }

    private void upgradeSkill(Player player, Item sach, Skill currentSkill) {
        boolean success = Util.isTrue(1, 30);
        String message = success ? "Nâng skill thành công!" : "Tư chất kém!";
        String npcMessage = success ? "Chúc mừng con nhé!" : "Con cần cố gắng thêm nhé!";
        int usedBk = success ? 999 : 99;

        // Deduct cost BEFORE mutating skill or sending network effect so IOException cannot grant a free upgrade
        InventoryService.gI().subQuantityItemsBag(player, sach, usedBk);
        player.inventory.gold -= 10_000_000;
        player.inventory.gem -= 99;

        if (success) {
            currentSkill.point++;
        }

        Service.gI().sendMoney(player);
        InventoryService.gI().sendItemBags(player);

        try {
            sendLearnSkillEffect(player, 15313, usedBk);
        } catch (IOException e) {
            e.printStackTrace();
        }
        npcChat(player, npcMessage);
        Service.gI().sendThongBao(player, message);
    }

    private void sendLearnSkillEffect(Player player, int iconSkill, int usedBk) throws IOException {
        Message msg = null;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Skill 9");
            msg.writer().writeUTF("null");
            msg.writer().writeShort(tempId);
            player.sendMessage(msg);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }

        Item biKipItem = InventoryService.gI().findItemBag(player, 1229);
        int bagIndex = biKipItem != null ? InventoryService.gI().getIndexItemBag(player, biKipItem) : -1;
        if (bagIndex >= 0) {
            msg = null;
            try {
                msg = new Message(-81);
                msg.writer().writeByte(1);
                msg.writer().writeByte(1);
                msg.writer().writeByte(bagIndex);
                player.sendMessage(msg);
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }

        msg = null;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(usedBk == 99 ? 8 : 7);
            msg.writer().writeShort(iconSkill);
            player.sendMessage(msg);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
}
