package npc_list;

import consts.ConstNpc;
import database.PlayerAuraPrefsDAO;
import item.Item;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import npc.Npc;
import player.Player;
import shop.ShopService;
import services_func.Input;
import services.InventoryService;
import services.Service;

public class Santa extends Npc {

    private static final int MENU_AURA_MAIN = 9710;
    private static final int MENU_AURA_PRESETS_1 = 9711;
    private static final int MENU_AURA_PRESETS_2 = 9712;
    private static final int MENU_AURA_MIX_HUB = 9713;
    private static final int MENU_AURA_MIX_RING_1 = 9714;
    private static final int MENU_AURA_MIX_RING_2 = 9715;
    private static final int MENU_AURA_MIX_BACK_1 = 9716;
    private static final int MENU_AURA_MIX_BACK_2 = 9717;
    private static final int MENU_AURA_MIX_FRONT_1 = 9718;
    private static final int MENU_AURA_MIX_FRONT_2 = 9719;

    private static final int[] AURA_BACK_IDS = {
        285, 286, 287, 288, 289, 290, 291, 292, 293, 294
    };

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

    private static final String[] AURA_BUTTON_NAMES = {
        "Bản Năng\nVô Cực",
        "Bản Năng\nHủy Diệt",
        "Thần Long\nXayda",
        "Thần Kiếm\nBăng Giá",
        "Phượng Hoàng\nLửa",
        "Lôi Thần\nHắc Ám",
        "Long Hồn\nNgọc Bảo",
        "Thiên Sứ\nThánh Quang",
        "Huyết Ma\nChiến Thần",
        "Tinh Tú\nVũ Trụ"
    };

    private static final String OPT_SHOP = "Cửa hàng";
    private static final String OPT_DISCOUNT = "Giảm giá\n80%";
    private static final String OPT_EXPAND = "Mở rộng\nHành trang\nRương đồ";
    private static final String OPT_GIFTCODE = "Nhập mã\nquà tặng";
    private static final String OPT_EXPIRE_SHOP = "Cửa hàng\nHạn sử dụng";
    private static final String OPT_HAIR = "Tiệm\nHớt tóc";
    private static final String OPT_BADGE = "Danh\nhiệu";
    private static final String OPT_AURA_WARDROBE = "Tủ\nHào Quang";
    private static final String OPT_ACTIVITIES = "Hoạt động\n& Quà mới";
    private static final String OPT_ACTIVITIES_ADMIN = "Hoạt động\n(Admin)";

    public Santa(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    private List<String> buildBaseMenu(Player player) {
        Item pGG = InventoryService.gI().findItem(player.inventory.itemsBag, 459);
        int soLuong = pGG != null ? pGG.quantity : 0;
        List<String> menu = new ArrayList<>(Arrays.asList(
                OPT_SHOP,
                OPT_EXPAND,
                OPT_GIFTCODE,
                OPT_EXPIRE_SHOP,
                OPT_HAIR,
                OPT_BADGE,
                OPT_AURA_WARDROBE));
        if (soLuong >= 1) {
            menu.add(1, OPT_DISCOUNT);
        }
        if (!event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY) {
            menu.add(OPT_ACTIVITIES);
        } else if (player.isAdmin()) {
            menu.add(OPT_ACTIVITIES_ADMIN);
        }
        return menu;
    }

    private String getAuraName(int backEffId) {
        if (backEffId >= 285 && backEffId <= 294) {
            return AURA_NAMES[backEffId - 285];
        }
        return "Mặc định";
    }

    private String getLayerShortName(int idx) {
        if (idx >= 0 && idx < AURA_NAMES.length) {
            return AURA_NAMES[idx];
        }
        return "Mặc định";
    }

    private String describeCurrentAura(Player player) {
        String extras = "\nHào quang Đệ Tử: " + (player.petAuraSync ? "Đang bật" : "Đang tắt")
                + "\nHuyết Chiến máu thấp: " + (player.dynamicCombatAura ? "Đang bật" : "Đang tắt")
                + (player.combatSurgeActive ? " đang kích hoạt" : "");
        if (player.hideEquipAura) {
            return "Đang ẩn hào quang" + extras;
        }
        int activeBack = player.customAuraOverrideId > 0 ? player.customAuraOverrideId : player.activeEquipAuraId;
        if (activeBack >= 285 && activeBack <= 294) {
            int ringId = player.customRingOverrideId > 0 ? player.customRingOverrideId : (activeBack + 20);
            int frontId = player.customFrontOverrideId > 0 ? player.customFrontOverrideId : (activeBack + 10);
            boolean isFullSameSet = (ringId == activeBack + 20) && (frontId == activeBack + 10);
            String mode = player.customAuraOverrideId > 0 ? "Tùy chọn" : "Tự động";
            if (isFullSameSet) {
                return "Đang dùng: " + getAuraName(activeBack) + " (" + mode + ")" + extras;
            }
            return "Vòng đất: " + getAuraName(ringId - 20)
                    + "\nLửa sau: " + getAuraName(activeBack)
                    + "\nTia sét: " + getAuraName(frontId - 10)
                    + extras;
        }
        if (activeBack > 0) {
            return "Đang bật hiệu ứng đặc biệt" + extras;
        }
        return "Chế độ tự động theo trang bị và hạng Siêu Hạng" + extras;
    }

    private void openAuraMainMenu(Player player) {
        createOtherMenu(player, MENU_AURA_MAIN,
                "Tủ Hào Quang 3 Lớp\nMiễn phí, tự lưu và giữ khi đổi bản đồ\n"
                + describeCurrentAura(player),
                "Chọn Bộ\n1 đến 5",
                "Chọn Bộ\n6 đến 10",
                "Phối Riêng\n3 Lớp",
                "Tự Động\nTrang Bị",
                "Ẩn\nHào Quang",
                "Hào Quang Đệ\n" + (player.petAuraSync ? "Đang Bật" : "Đang Tắt"),
                "Huyết Chiến\n" + (player.dynamicCombatAura ? "Đang Bật" : "Đang Tắt"),
                "Đóng");
    }

    private void openAuraPresetsMenu(Player player, int page) {
        int start = page == 2 ? 5 : 0;
        int menuId = page == 2 ? MENU_AURA_PRESETS_2 : MENU_AURA_PRESETS_1;
        String otherPageLabel = page == 2 ? "Xem Bộ\n1 đến 5" : "Xem Bộ\n6 đến 10";
        String[] buttons = new String[7];
        for (int i = 0; i < 5; i++) {
            int idx = start + i;
            buttons[i] = AURA_BUTTON_NAMES[idx];
        }
        buttons[5] = otherPageLabel;
        buttons[6] = "Quay lại";
        createOtherMenu(player, menuId,
                "Chọn Bộ Hào Quang 3 Lớp trang " + page + "\n"
                + describeCurrentAura(player),
                buttons);
    }

    private void openAuraMixHubMenu(Player player) {
        createOtherMenu(player, MENU_AURA_MIX_HUB,
                "Phối Riêng Từng Lớp Hào Quang\n"
                + describeCurrentAura(player),
                "Vòng\nTrận Pháp",
                "Lửa\nSau Lưng",
                "Tia Sét\nTrước Mặt",
                "Đồng Bộ\n3 Lớp",
                "Quay lại");
    }

    private void openAuraLayerMenu(Player player, int layerType, int page) {
        int start = page == 2 ? 5 : 0;
        int menuId;
        String layerTitle;
        if (layerType == 2) {
            menuId = page == 2 ? MENU_AURA_MIX_RING_2 : MENU_AURA_MIX_RING_1;
            layerTitle = "Vòng Trận Pháp";
        } else if (layerType == 1) {
            menuId = page == 2 ? MENU_AURA_MIX_FRONT_2 : MENU_AURA_MIX_FRONT_1;
            layerTitle = "Tia Sét Trước Mặt";
        } else {
            menuId = page == 2 ? MENU_AURA_MIX_BACK_2 : MENU_AURA_MIX_BACK_1;
            layerTitle = "Lửa Sau Lưng";
        }
        String[] buttons = new String[7];
        for (int i = 0; i < 5; i++) {
            int idx = start + i;
            buttons[i] = AURA_BUTTON_NAMES[idx];
        }
        buttons[5] = page == 2 ? "Trang 1" : "Trang 2";
        buttons[6] = "Quay lại";
        createOtherMenu(player, menuId,
                "Chọn " + layerTitle + " trang " + page + "\n"
                + describeCurrentAura(player),
                buttons);
    }

    private void applyFullAuraPreset(Player player, int backId) {
        if (player.zone == null) {
            Service.gI().sendThongBao(player, "Không thể đổi hào quang lúc này!");
            return;
        }
        player.hideEquipAura = false;
        player.combatSurgeActive = false;
        player.customAuraOverrideId = backId;
        player.customRingOverrideId = -1;
        player.customFrontOverrideId = -1;
        player.auraPrefsDirty = true;
        PlayerAuraPrefsDAO.saveNow(player);
        Service.gI().refreshEquipmentAura(player, true);
        Service.gI().sendThongBao(player,
                "Đã kích hoạt hào quang " + getAuraName(backId) + ".");
    }

    private void ensureBackAuraForMix(Player player) {
        if (player.customAuraOverrideId >= 285 && player.customAuraOverrideId <= 294) {
            return;
        }
        if (player.activeEquipAuraId >= 285 && player.activeEquipAuraId <= 294) {
            player.customAuraOverrideId = player.activeEquipAuraId;
        } else {
            player.customAuraOverrideId = 285;
        }
    }

    private void applyMixLayer(Player player, int layerType, int effId) {
        if (player.zone == null) {
            Service.gI().sendThongBao(player, "Không thể đổi hào quang lúc này!");
            return;
        }
        player.hideEquipAura = false;
        player.combatSurgeActive = false;
        player.auraPrefsDirty = true;
        if (layerType == 2) {
            ensureBackAuraForMix(player);
            player.customRingOverrideId = effId;
            PlayerAuraPrefsDAO.saveNow(player);
            Service.gI().refreshEquipmentAura(player, true);
            Service.gI().sendThongBao(player, "Đã đổi Vòng Trận Pháp sang " + getLayerShortName(effId - 305) + ".");
        } else if (layerType == 1) {
            ensureBackAuraForMix(player);
            player.customFrontOverrideId = effId;
            PlayerAuraPrefsDAO.saveNow(player);
            Service.gI().refreshEquipmentAura(player, true);
            Service.gI().sendThongBao(player, "Đã đổi Tia Sét Trước Mặt sang " + getLayerShortName(effId - 295) + ".");
        } else {
            player.customAuraOverrideId = effId;
            PlayerAuraPrefsDAO.saveNow(player);
            Service.gI().refreshEquipmentAura(player, true);
            Service.gI().sendThongBao(player, "Đã đổi Lửa Sau Lưng sang " + getLayerShortName(effId - 285) + ".");
        }
    }

    private void handleAuraPresetSelection(Player player, int select, int page) {
        int start = page == 2 ? 5 : 0;
        if (select >= 0 && select < 5) {
            int backId = AURA_BACK_IDS[start + select];
            applyFullAuraPreset(player, backId);
            openAuraPresetsMenu(player, page);
        } else if (select == 5) {
            openAuraPresetsMenu(player, page == 2 ? 1 : 2);
        } else if (select == 6) {
            openAuraMainMenu(player);
        }
    }

    private void handleAuraLayerSelection(Player player, int select, int layerType, int page) {
        int start = page == 2 ? 5 : 0;
        int baseId = layerType == 2 ? 305 : (layerType == 1 ? 295 : 285);
        if (select >= 0 && select < 5) {
            applyMixLayer(player, layerType, baseId + start + select);
            openAuraLayerMenu(player, layerType, page);
        } else if (select == 5) {
            openAuraLayerMenu(player, layerType, page == 2 ? 1 : 2);
        } else if (select == 6) {
            openAuraMixHubMenu(player);
        }
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            List<String> menu = buildBaseMenu(player);
            String[] menus = menu.toArray(new String[0]);
            createOtherMenu(player, ConstNpc.BASE_MENU,
                    "Xin chào, ta có một số vật phẩm đặc biệt cậu có muốn xem không?", menus);
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (this.mapId != 5 && this.mapId != 13 && this.mapId != 20) {
            return;
        }
        int menuId = player.idMark.getIndexMenu();
        if (player.idMark.isBaseMenu()) {
            List<String> menu = buildBaseMenu(player);
            if (select < 0 || select >= menu.size()) {
                return;
            }
            switch (menu.get(select)) {
                case OPT_SHOP:
                    ShopService.gI().opendShop(player, "SANTA", false);
                    break;
                case OPT_DISCOUNT:
                    ShopService.gI().opendShop(player, "SANTA_GIAM_GIA_1", false);
                    break;
                case OPT_EXPAND:
                    ShopService.gI().opendShop(player, "SANTA_MO_RONG_HANH_TRANG", false);
                    break;
                case OPT_GIFTCODE:
                    Input.gI().createFormGiftCode(player);
                    break;
                case OPT_EXPIRE_SHOP:
                    ShopService.gI().opendShop(player, "SANTA_HAN_SU_DUNG", false);
                    break;
                case OPT_HAIR:
                    ShopService.gI().opendShop(player, "SANTA_HEAD", false);
                    break;
                case OPT_BADGE:
                    ShopService.gI().opendShop(player, "SANTA_DANH_HIEU", false);
                    break;
                case OPT_AURA_WARDROBE:
                    openAuraMainMenu(player);
                    break;
                case OPT_ACTIVITIES:
                case OPT_ACTIVITIES_ADMIN:
                    if (!event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || player.isAdmin()) {
                        services.ActivitiesHubService.gI().openMainHub(player);
                    }
                    break;
            }
            return;
        }

        switch (menuId) {
            case MENU_AURA_MAIN:
                switch (select) {
                    case 0:
                        openAuraPresetsMenu(player, 1);
                        break;
                    case 1:
                        openAuraPresetsMenu(player, 2);
                        break;
                    case 2:
                        openAuraMixHubMenu(player);
                        break;
                    case 3:
                        if (player.zone == null) {
                            Service.gI().sendThongBao(player, "Không thể đổi hào quang lúc này!");
                            return;
                        }
                        player.customAuraOverrideId = -1;
                        player.customRingOverrideId = -1;
                        player.customFrontOverrideId = -1;
                        player.hideEquipAura = false;
                        player.combatSurgeActive = false;
                        player.auraPrefsDirty = true;
                        PlayerAuraPrefsDAO.saveNow(player);
                        Service.gI().refreshEquipmentAura(player, true);
                        if (player.activeEquipAuraId > 0) {
                            Service.gI().sendThongBao(player,
                                    "Đã bật tự động theo trang bị: " + getAuraName(player.activeEquipAuraId) + ".");
                        } else {
                            Service.gI().sendThongBao(player,
                                    "Đã bật chế độ tự động theo trang bị và hạng Siêu Hạng.");
                        }
                        break;
                    case 4:
                        player.hideEquipAura = true;
                        player.combatSurgeActive = false;
                        player.customAuraOverrideId = -1;
                        player.customRingOverrideId = -1;
                        player.customFrontOverrideId = -1;
                        player.auraPrefsDirty = true;
                        PlayerAuraPrefsDAO.saveNow(player);
                        if (player.zone != null) {
                            Service.gI().removeActiveCustomAura(player);
                        }
                        Service.gI().sendThongBao(player, "Đã ẩn hào quang.");
                        break;
                    case 5:
                        player.petAuraSync = !player.petAuraSync;
                        player.auraPrefsDirty = true;
                        PlayerAuraPrefsDAO.saveNow(player);
                        Service.gI().syncPetAura(player, true);
                        Service.gI().sendThongBao(player,
                                "Đã " + (player.petAuraSync ? "BẬT" : "TẮT") + " đồng bộ hào quang Đệ Tử!");
                        openAuraMainMenu(player);
                        break;
                    case 6:
                        player.dynamicCombatAura = !player.dynamicCombatAura;
                        player.auraPrefsDirty = true;
                        PlayerAuraPrefsDAO.saveNow(player);
                        Service.gI().checkDynamicCombatAura(player);
                        Service.gI().sendThongBao(player,
                                "Đã " + (player.dynamicCombatAura ? "bật" : "tắt") + " hiệu ứng Huyết Chiến khi máu thấp.");
                        openAuraMainMenu(player);
                        break;
                    default:
                        break;
                }
                break;
            case MENU_AURA_PRESETS_1:
                handleAuraPresetSelection(player, select, 1);
                break;
            case MENU_AURA_PRESETS_2:
                handleAuraPresetSelection(player, select, 2);
                break;
            case MENU_AURA_MIX_HUB:
                switch (select) {
                    case 0:
                        openAuraLayerMenu(player, 2, 1);
                        break;
                    case 1:
                        openAuraLayerMenu(player, 0, 1);
                        break;
                    case 2:
                        openAuraLayerMenu(player, 1, 1);
                        break;
                    case 3:
                        if (player.zone == null) {
                            Service.gI().sendThongBao(player, "Không thể đổi hào quang lúc này!");
                            return;
                        }
                        player.customRingOverrideId = -1;
                        player.customFrontOverrideId = -1;
                        player.hideEquipAura = false;
                        player.combatSurgeActive = false;
                        player.auraPrefsDirty = true;
                        PlayerAuraPrefsDAO.saveNow(player);
                        Service.gI().refreshEquipmentAura(player, true);
                        Service.gI().sendThongBao(player, "Đã đồng bộ cả 3 lớp theo Lửa Sau Lưng.");
                        openAuraMixHubMenu(player);
                        break;
                    case 4:
                        openAuraMainMenu(player);
                        break;
                }
                break;
            case MENU_AURA_MIX_RING_1:
                handleAuraLayerSelection(player, select, 2, 1);
                break;
            case MENU_AURA_MIX_RING_2:
                handleAuraLayerSelection(player, select, 2, 2);
                break;
            case MENU_AURA_MIX_BACK_1:
                handleAuraLayerSelection(player, select, 0, 1);
                break;
            case MENU_AURA_MIX_BACK_2:
                handleAuraLayerSelection(player, select, 0, 2);
                break;
            case MENU_AURA_MIX_FRONT_1:
                handleAuraLayerSelection(player, select, 1, 1);
                break;
            case MENU_AURA_MIX_FRONT_2:
                handleAuraLayerSelection(player, select, 1, 2);
                break;
            default:
                break;
        }
    }
}
