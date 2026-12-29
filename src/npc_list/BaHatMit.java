package npc_list;

import consts.ConstNpc;
import item.Item;
import matches.dai_hoi_vo_thuat.DeathOrAliveArena;
import matches.giai_dau.DeathOrAliveArenaManager;
import matches.dai_hoi_vo_thuat.DeathOrAliveArenaService;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.PetService;
import services.Service;
import map.service.ChangeMapService;
import combine.CombineService;
import combine.CheTaoCuonSachCu;
import combine.DoiSachTuyetKy;
import combine.NangCapVatPham;
import consts.ConstDailyGift;
import daily_Giftcode.DailyGiftService;
import event.EventManager;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import shop.ShopService;
import utils.Util;

/**
 *
 * @author By beardev
 *
 */
public class BaHatMit extends Npc {

    private static final int MENU_TIEN_HOA_DE_BLACK = 599;

    public BaHatMit(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            switch (this.mapId) {
                case 5 -> {
                    if (!EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || player.isAdmin()) {
                        this.createOtherMenu(player, ConstNpc.BASE_MENU,
                                "Ngươi tìm ta có việc gì?",
                                "Chức năng\npha lê",
                                "Chuyển hóa\nTrang bị",
                                "Võ đài\nSinh tử",
                                "Phân rã\nTrang bị\nKích hoạt",
                                "Tái tạo\nCapsule\nKích hoạt",
                                "Tiến hóa\nĐệ Black",
                                "Rèn nhanh\n& SKH"
                        );
                    } else {
                        this.createOtherMenu(player, ConstNpc.BASE_MENU,
                                "Ngươi tìm ta có việc gì?",
                                "Chức năng\npha lê",
                                "Chuyển hóa\nTrang bị",
                                "Võ đài\nSinh tử",
                                "Phân rã\nTrang bị\nKích hoạt",
                                "Tái tạo\nCapsule\nKích hoạt",
                                "Tiến hóa\nĐệ Black"
                        );
                    }
                }

                case 112 -> {
                    if (Util.isAfterMidnight(player.lastTimePKVoDaiSinhTu)) {
                        player.haveRewardVDST = false;
                        player.thoiVangVoDaiSinhTu = 0;
                    }
                    if (player.haveRewardVDST) {
                        this.createOtherMenu(player, ConstNpc.BASE_MENU,
                                "Đây là phần thưởng cho con.",
                                "1 vệ tinh\nngẫu nhiên");
                        return;
                    }
                    DeathOrAliveArena vdstBase = player.zone != null ? DeathOrAliveArenaManager.gI().getVDST(player.zone) : null;
                    if (vdstBase != null && vdstBase.getPlayer() != null) {
                        if (vdstBase.getPlayer().equals(player)) {
                            this.createOtherMenu(player, ConstNpc.BASE_MENU,
                                    "Ngươi muốn hủy đăng ký thi đấu võ đài?",
                                    "Top 100", "Đồng ý\n" + player.thoiVangVoDaiSinhTu + " thỏi vàng", "Từ chối", "Về\nđảo rùa");
                            return;
                        }
                        this.createOtherMenu(player, ConstNpc.BASE_MENU,
                                "Ngươi muốn đăng ký thi đấu võ đài?\nnhiều phần thưởng giá trị đang đợi ngươi đó",
                                "Top 100", "Bình chọn", "Đồng ý\n" + player.thoiVangVoDaiSinhTu + " thỏi vàng", "Từ chối", "Về\nđảo rùa");
                        return;
                    }
                    this.createOtherMenu(player, ConstNpc.BASE_MENU,
                            "Ngươi muốn đăng ký thi đấu võ đài?\nnhiều phần thưởng giá trị đang đợi ngươi đó",
                            "Top 100", "Đồng ý\n" + player.thoiVangVoDaiSinhTu + " thỏi vàng", "Từ chối", "Về\nđảo rùa");
                }
                case 174 ->
                    this.createOtherMenu(player, ConstNpc.BASE_MENU,
                            "Ngươi tìm ta có việc gì?",
                            "Quay về", "Từ chối");
                case 181 ->
                    this.createOtherMenu(player, ConstNpc.BASE_MENU,
                            "Ngươi tìm ta có việc gì?",
                            "Quay về", "Từ chối");
                default -> {
                    // Cờ kiểm tra BT
                    final boolean hasBt1or2 = InventoryService.gI().findItem(player, 454) || InventoryService.gI().findItem(player, 921);
                    final boolean hasBt2 = InventoryService.gI().findItemBongTaiCap2(player) || InventoryService.gI().findItem(player, 921);
                    final boolean hasBt3 = InventoryService.gI().findItem(player, 1819); // BT Porata cấp 3

                    // Base menu
                    List<String> menu = new ArrayList<>(Arrays.asList(
                            "Sách\nTuyệt Kỹ",
                            "Cửa hàng\nBùa",
                            "Nâng cấp\nVật phẩm",
                            "Làm phép\nNhập đá",
                            "Nhập\nNgọc Rồng"
                    ));

                    // Nếu có BT1/2 thì chèn mục BT2 đúng slot (để mapping select giữ nguyên)
                    if (hasBt1or2) {
                        menu = new ArrayList<>(Arrays.asList(
                                "Sách\nTuyệt Kỹ",
                                "Cửa hàng\nBùa",
                                "Nâng cấp\nVật phẩm",
                                hasBt2 ? "Mở chỉ số\nBông tai\nPorata cấp\n2" : "Nâng cấp\nBông tai\nPorata",
                                "Làm phép\nNhập đá",
                                "Nhập\nNgọc Rồng"
                        ));
                    }

                    // Thêm mục BT3 ở CUỐI danh sách (case 7 trong handler)
                    if (hasBt2 || hasBt3) {
                        menu.add(hasBt3
                                ? "Mở chỉ số\nBông tai\nPorata cấp\n3"
                                : "Nâng cấp\nBông tai\nPorata cấp\n3");
                    }

                    // Thêm thưởng bùa nếu còn lượt hôm nay (đặt lên đầu để case 0 vẫn là thưởng bùa)
                    if (DailyGiftService.checkDailyGift(player, ConstDailyGift.NHAN_BUA_MIEN_PHI)) {
                        menu.add(0, "Thưởng\nBùa 1h\nngẫu nhiên");
                    }

                    // Thêm mục Tiến hóa Đệ Black ở cuối danh sách (case 8 trong handler)
                    menu.add("Tiến hóa\nĐệ Black");

                    // Thêm mục BT4 & BT5 ở cuối cùng (khi bật cờ FEATURE_BT4 / FEATURE_BT5 và không bị khóa Admin-only)
                    final boolean hasBt4 = InventoryService.gI().findItem(player, 1930);
                    final boolean hasBt5 = InventoryService.gI().findItem(player, 1933);
                    final boolean canUseBt4 = EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT4, player);
                    final boolean canUseBt5 = EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT5, player);
                    if (canUseBt4 && (hasBt3 || hasBt4)) {
                        menu.add(hasBt4
                                ? "Mở chỉ số\nBông tai\nPorata cấp\n4"
                                : "Nâng cấp\nBông tai\nPorata cấp\n4");
                    }
                    if (canUseBt5 && (hasBt4 || hasBt5)) {
                        menu.add(hasBt5
                                ? "Mở chỉ số\nBông tai\nPorata cấp\n5"
                                : "Nâng cấp\nBông tai\nPorata cấp\n5");
                    }

                    this.createOtherMenu(player, ConstNpc.BASE_MENU, "Ngươi tìm ta có việc gì?", menu.toArray(new String[0]));
                }
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            switch (this.mapId) {
                case 5 -> {
                    if (player.idMark.isBaseMenu()) {
                        switch (select) {
                            case 0 ->
                                createOtherMenu(player, 3,
                                        "Ta có thể giúp gì cho ngươi ?",
                                        "Ép sao\ntrang bị",
                                        "Pha lê\nhóa\ntrang bị",
                                        "Nâng cấp\nSao pha lê",
                                        "Đánh bóng\nSao pha lê",
                                        "Cường hóa\nlỗ sao\npha lê",
                                        "Tạo đá\nHematite");
                            case 1 ->
                                createOtherMenu(player, 4,
                                        "Ta có thể giúp gì cho ngươi ?",
                                        "Chuyển hóa\nVàng",
                                        "Chuyển hóa\nNgọc");
                            case 2 ->
                                ChangeMapService.gI().changeMapNonSpaceship(player, 112, 200 + Util.nextInt(-100, 100), 408);
                            case 3 ->
                                CombineService.gI().openTabCombine(player, CombineService.PHAN_RA_TRANG_BI_KH);
                            case 4 ->
                                CombineService.gI().openTabCombine(player, CombineService.TAI_TAO_CAPSULE_KH);
                            case 5 ->
                                openMenuTienHoaDeBlack(player);
                            case 6 -> {
                                if (!EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || player.isAdmin()) {
                                    services.ActivitiesHubService.gI().openCraftingAndSkhMenu(player);
                                }
                            }
                        }
                    } else if (player.idMark.getIndexMenu() == MENU_TIEN_HOA_DE_BLACK) {
                        handleTienHoaDeBlack(player, select);
                    } else if (player.idMark.getIndexMenu() == 3) {
                        switch (select) {
                            case 0:
                                CombineService.gI().openTabCombine(player, CombineService.EP_SAO_TRANG_BI);
                                break;
                            case 1:
                                CombineService.gI().openTabCombine(player, CombineService.PHA_LE_HOA_TRANG_BI);
                                break;
                            case 2:
                                CombineService.gI().openTabCombine(player, CombineService.NANG_CAP_SAO_PHA_LE);
                                break;
                            case 3:
                                CombineService.gI().openTabCombine(player, CombineService.DANH_BONG_SAO_PHA_LE);
                                break;
                            case 4:
                                CombineService.gI().openTabCombine(player, CombineService.CUONG_HOA_LO_SAO_PHA_LE);
                                break;
                            case 5:
                                CombineService.gI().openTabCombine(player, CombineService.TAO_DA_HEMATITE);
                                break;
                        }
                    } else if (player.idMark.getIndexMenu() == 4) {
                        switch (select) {
                            case 0:
                                CombineService.gI().openTabCombine(player, CombineService.CHUYEN_HOA_TRANG_BI_VANG);
                                break;
                            case 1:
                                CombineService.gI().openTabCombine(player, CombineService.CHUYEN_HOA_TRANG_BI_NGOC);
                        }
                    } else if (player.idMark.getIndexMenu() == ConstNpc.MENU_START_COMBINE) {
                        switch (player.combineNew.typeCombine) {
                            case CombineService.EP_SAO_TRANG_BI, CombineService.PHA_LE_HOA_TRANG_BI, CombineService.CHUYEN_HOA_TRANG_BI_VANG, CombineService.CHUYEN_HOA_TRANG_BI_NGOC, CombineService.PHAN_RA_TRANG_BI_KH, CombineService.TAI_TAO_CAPSULE_KH, CombineService.NANG_CAP_SAO_PHA_LE, CombineService.DANH_BONG_SAO_PHA_LE, CombineService.CUONG_HOA_LO_SAO_PHA_LE, CombineService.TAO_DA_HEMATITE -> {
                                switch (select) {
                                    case 0 ->
                                        CombineService.gI().startCombine(player);
                                    case 1 ->
                                        CombineService.gI().startCombineVip(player, 10);
                                    case 2 ->
                                        CombineService.gI().startCombineVip(player, 100);
                                    default -> {
                                    }
                                }
                            }
                        }
                    }
                }
                case 112 -> {
                    if (player.idMark.isBaseMenu()) {
                        if (player.haveRewardVDST) {
                            switch (select) {
                                case 0 -> {
                                    String rewardName = null;
                                    boolean noSpace = false;
                                    synchronized (player.inventory) {
                                        if (!player.haveRewardVDST) {
                                            return;
                                        }
                                        if (InventoryService.gI().getCountEmptyBag(player) > 0) {
                                            Item item = ItemService.gI().createNewItem((short) (Util.nextInt(342, 345)));
                                            item.itemOptions.add(new Item.ItemOption(93, 30));
                                            if (!InventoryService.gI().addItemBag(player, item)) {
                                                noSpace = true;
                                            } else {
                                                player.haveRewardVDST = false;
                                                rewardName = item.template.name;
                                            }
                                        } else {
                                            noSpace = true;
                                        }
                                    }
                                    if (noSpace) {
                                        Service.gI().sendThongBao(player, "Hành trang không còn chỗ trống, không thể nhặt thêm");
                                    } else if (rewardName != null) {
                                        InventoryService.gI().sendItemBags(player);
                                        Service.gI().sendThongBao(player, "Bạn nhận được " + rewardName);
                                    }
                                }
                            }
                            return;
                        }
                        DeathOrAliveArena vdstConfirm = player.zone != null ? DeathOrAliveArenaManager.gI().getVDST(player.zone) : null;
                        if (vdstConfirm != null && vdstConfirm.getPlayer() != null) {
                            if (vdstConfirm.getPlayer().equals(player)) {
                                switch (select) {
                                    case 0 -> {
                                    }
                                    case 1 ->
                                        this.npcChat("Không thể thực hiện");
                                    case 2 -> {
                                    }
                                    case 3 ->
                                        ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, 1156);
                                }
                                return;
                            }
                            switch (select) {
                                case 0 -> {
                                }
                                case 1 ->
                                    this.createOtherMenu(player, ConstNpc.DAT_CUOC_HAT_MIT,
                                            "Phí bình chọn là 1 triệu vàng\nkhi trận đấu kết thúc\n90% tổng tiền bình chọn sẽ chia đều cho phe bình chọn chính xác",
                                            "Bình chọn cho " + vdstConfirm.getPlayer().name + " (" + vdstConfirm.getCuocPlayer() + ")",
                                            "Bình chọn cho hạt mít (" + vdstConfirm.getCuocBaHatMit() + ")");
                                case 2 ->
                                    DeathOrAliveArenaService.gI().startChallenge(player);
                                case 3 -> {
                                }
                                case 4 ->
                                    ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, 1156);
                            }
                            return;
                        }
                        switch (select) {
                            case 0 -> {
                            }
                            case 1 ->
                                DeathOrAliveArenaService.gI().startChallenge(player);
                            case 2 -> {
                            }
                            case 3 ->
                                ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, 1156);
                        }
                    } else if (player.idMark.getIndexMenu() == ConstNpc.DAT_CUOC_HAT_MIT) {
                        DeathOrAliveArena vdst = player.zone != null ? DeathOrAliveArenaManager.gI().getVDST(player.zone) : null;
                        if (vdst != null && !vdst.endChallenge && vdst.getPlayer() != null && !vdst.getPlayer().equals(player)) {
                            if (select == 0 || select == 1) {
                                boolean betSuccess = false;
                                boolean challengeEnded = false;
                                long missingGold = 0L;
                                synchronized (vdst) {
                                    if (vdst.endChallenge || vdst.getPlayer() == null || vdst.getPlayer().equals(player)) {
                                        challengeEnded = true;
                                    } else {
                                        synchronized (player.inventory) {
                                            if (player.inventory.gold >= 1_000_000) {
                                                if (select == 0) {
                                                    player.binhChonPlayer++;
                                                } else {
                                                    player.binhChonHatMit++;
                                                }
                                                player.zoneBinhChon = player.zone;
                                                player.inventory.gold -= 1_000_000;
                                                betSuccess = true;
                                            } else {
                                                missingGold = 1_000_000 - player.inventory.gold;
                                            }
                                        }
                                        if (betSuccess) {
                                            if (select == 0) {
                                                vdst.setCuocPlayer(vdst.getCuocPlayer() + 1);
                                            } else {
                                                vdst.setCuocBaHatMit(vdst.getCuocBaHatMit() + 1);
                                            }
                                            vdst.addBinhChon(player);
                                        }
                                    }
                                }
                                if (betSuccess) {
                                    Service.gI().sendMoney(player);
                                } else if (!challengeEnded) {
                                    Service.gI().sendThongBao(player, "Bạn không đủ vàng, còn thiếu " + Util.numberToMoney(missingGold) + " vàng nữa");
                                }
                            }
                        }
                    }
                }
                case 174 -> {
                    if (player.idMark.isBaseMenu()) {
                        switch (select) {
                            case 0 ->
                                ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, 1156);
                        }
                    }
                }
                case 181 -> {
                    if (player.idMark.isBaseMenu()) {
                        switch (select) {
                            case 0 ->
                                ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, 1156);
                        }
                    }
                }
                case 42, 43, 44, 84 -> {
                    if (player.idMark.isBaseMenu()) {
                        if (!DailyGiftService.checkDailyGift(player, ConstDailyGift.NHAN_BUA_MIEN_PHI)) {
                            select++;
                        }
                        if (!InventoryService.gI().findItem(player, 454) && !InventoryService.gI().findItem(player, 921)) {
                            if (select >= 4) {
                                select++;
                            }
                        }
                        if (!InventoryService.gI().findItemBongTaiCap2(player)
                                && !InventoryService.gI().findItem(player, 921)
                                && !InventoryService.gI().findItem(player, 1819)) {
                            if (select >= 7) {
                                select++;
                            }
                        }
                        switch (select) {
                            case 0:
                                String charmName = null;
                                synchronized (player.inventory) {
                                    if (DailyGiftService.checkDailyGift(player, ConstDailyGift.NHAN_BUA_MIEN_PHI)) {
                                        DailyGiftService.updateDailyGift(player, ConstDailyGift.NHAN_BUA_MIEN_PHI);
                                        int idItem = Util.nextInt(213, 219);
                                        player.charms.addTimeCharms(idItem, 60);
                                        Item bua = ItemService.gI().createNewItem((short) idItem);
                                        charmName = bua.template.name;
                                    }
                                }
                                if (charmName != null) {
                                    Service.gI().sendThongBao(player, "Bạn vừa nhận thưởng " + charmName);
                                } else {
                                    Service.gI().sendThongBao(player, "Hôm nay bạn đã nhận bùa miễn phí rồi!!!");
                                }
                                break;
                            case 1:
                                createOtherMenu(player, ConstNpc.MENU_SACH_TUYET_KY, "Ta có thể giúp gì cho ngươi ?",
                                        "Đóng thành\nSách cũ",
                                        "Đổi Sách\nTuyệt kỹ",
                                        "Giám định\nSách",
                                        "Tẩy\nSách",
                                        "Nâng cấp\nSách\nTuyệt kỹ",
                                        "Hồi phục\nSách",
                                        "Phân rã\nSách");
                                break;
                            case 2:
                                createOtherMenu(player, ConstNpc.MENU_OPTION_SHOP_BUA, "Bùa của ta rất lợi hại, nhìn ngươi yếu đuối thế này, chắc muốn mua bùa để " + "mạnh mẽ à, mua không ta bán cho, xài rồi lại thích cho mà xem.",
                                        "Bùa\n1 giờ",
                                        "Bùa\n8 giờ",
                                        "Bùa\n1 tháng", "Đóng");
                                break;
                            case 3:
                                CombineService.gI().openTabCombine(player, CombineService.NANG_CAP_VAT_PHAM);
                                break;
                            case 4:
                                if (InventoryService.gI().findItemBongTaiCap2(player) || InventoryService.gI().findItem(player, 921)) {
                                    CombineService.gI().openTabCombine(player, CombineService.NANG_CHI_SO_BONG_TAI);
                                } else {
                                    CombineService.gI().openTabCombine(player, CombineService.NANG_CAP_BONG_TAI);
                                }
                                break;
                            case 5:
                                CombineService.gI().openTabCombine(player, CombineService.LAM_PHEP_NHAP_DA);
                                break;
                            case 6:
                                CombineService.gI().openTabCombine(player, CombineService.NHAP_NGOC_RONG);
                                break;
                            case 7: {
                                boolean hasBt3 = InventoryService.gI().findItem(player, 1819);
                                boolean hasBt2 = InventoryService.gI().findItemBongTaiCap2(player) || InventoryService.gI().findItem(player, 921);
                                if (hasBt3) {
                                    // Mở tab "Mở chỉ số BT3"
                                    CombineService.gI().openTabCombine(player, CombineService.NANG_CHI_SO_BONG_TAI3);
                                } else if (hasBt2) {
                                    // Mở tab "Nâng cấp lên BT3"
                                    CombineService.gI().openTabCombine(player, CombineService.NANG_CAP_BONG_TAI3);
                                } else {
                                    Service.gI().sendThongBao(player, "Cần có Bông tai Porata cấp 2 hoặc 3.");
                                }
                                break;
                            }
                            case 8:
                                openMenuTienHoaDeBlack(player);
                                break;
                            case 9: {
                                boolean hasBt3Only = InventoryService.gI().findItem(player, 1819);
                                boolean hasBt4 = InventoryService.gI().findItem(player, 1930);
                                boolean hasBt5 = InventoryService.gI().findItem(player, 1933);
                                boolean canUseBt4 = EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT4, player);
                                boolean canUseBt5 = EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT5, player);
                                boolean showedBt4 = canUseBt4 && (hasBt3Only || hasBt4);
                                if (showedBt4) {
                                    if (hasBt4) {
                                        CombineService.gI().openTabCombine(player, CombineService.NANG_CHI_SO_BONG_TAI4);
                                    } else {
                                        CombineService.gI().openTabCombine(player, CombineService.NANG_CAP_BONG_TAI4);
                                    }
                                } else if (canUseBt5 && (hasBt4 || hasBt5)) {
                                    if (hasBt5) {
                                        CombineService.gI().openTabCombine(player, CombineService.NANG_CHI_SO_BONG_TAI5);
                                    } else {
                                        CombineService.gI().openTabCombine(player, CombineService.NANG_CAP_BONG_TAI5);
                                    }
                                }
                                break;
                            }
                            case 10: {
                                if (EventManager.isFeatureEnabledFor(EventManager.FEATURE_BT5, player)) {
                                    boolean hasBt5 = InventoryService.gI().findItem(player, 1933);
                                    boolean hasBt4Only = InventoryService.gI().findItem(player, 1930);
                                    if (hasBt5) {
                                        CombineService.gI().openTabCombine(player, CombineService.NANG_CHI_SO_BONG_TAI5);
                                    } else if (hasBt4Only) {
                                        CombineService.gI().openTabCombine(player, CombineService.NANG_CAP_BONG_TAI5);
                                    } else {
                                        Service.gI().sendThongBao(player, "Cần có Bông tai Porata cấp 4 hoặc 5.");
                                    }
                                }
                                break;
                            }
                        }
                    } else if (player.idMark.getIndexMenu() == MENU_TIEN_HOA_DE_BLACK) {
                        handleTienHoaDeBlack(player, select);
                    } else if (player.idMark.getIndexMenu() == ConstNpc.MENU_SACH_TUYET_KY) {
                        switch (select) {
                            case 0:
                                CheTaoCuonSachCu.showCombine(player);
                                break;
                            case 1:
                                DoiSachTuyetKy.showCombine(player);
                                break;
                            case 2:
                                CombineService.gI().openTabCombine(player, CombineService.GIAM_DINH_SACH);
                                break;
                            case 3:
                                CombineService.gI().openTabCombine(player, CombineService.TAY_SACH);
                                break;
                            case 4:
                                CombineService.gI().openTabCombine(player, CombineService.NANG_CAP_SACH_TUYET_KY);
                                break;
                            case 5:
                                CombineService.gI().openTabCombine(player, CombineService.HOI_PHUC_SACH);
                                break;
                            case 6:
                                CombineService.gI().openTabCombine(player, CombineService.PHAN_RA_SACH);
                                break;
                        }
                    } else if (player.idMark.getIndexMenu() == ConstNpc.DONG_THANH_SACH_CU) {
                        if (select == 0) {
                            CheTaoCuonSachCu.cheTaoCuonSachCu(player);
                        }
                    } else if (player.idMark.getIndexMenu() == ConstNpc.DOI_SACH_TUYET_KY) {
                        if (select == 0) {
                            DoiSachTuyetKy.doiSachTuyetKy(player, false);
                        } else if (select == 1 && InventoryService.gI().findItemBag(player, 1794) != null) {
                            DoiSachTuyetKy.doiSachTuyetKy(player, true);
                        }
                    } else if (player.idMark.getIndexMenu() == ConstNpc.MENU_OPTION_SHOP_BUA) {
                        switch (select) {
                            case 0 ->
                                ShopService.gI().opendShop(player, "BUA_1H", true);
                            case 1 ->
                                ShopService.gI().opendShop(player, "BUA_8H", true);
                            case 2 ->
                                ShopService.gI().opendShop(player, "BUA_1M", true);
                        }
                    } else if (player.idMark.getIndexMenu() == ConstNpc.MENU_START_COMBINE) {
                        switch (player.combineNew.typeCombine) {
                            case CombineService.NANG_CAP_BONG_TAI4, CombineService.NANG_CHI_SO_BONG_TAI4, CombineService.NANG_CAP_BONG_TAI3, CombineService.NANG_CHI_SO_BONG_TAI3, CombineService.NANG_CAP_BONG_TAI, CombineService.NANG_CHI_SO_BONG_TAI, CombineService.LAM_PHEP_NHAP_DA, CombineService.NHAP_NGOC_RONG, CombineService.GIAM_DINH_SACH, CombineService.TAY_SACH, CombineService.NANG_CAP_SACH_TUYET_KY, CombineService.HOI_PHUC_SACH, CombineService.PHAN_RA_SACH -> {
                                if (select == 0) {
                                    CombineService.gI().startCombine(player);
                                }
                            }
                            case CombineService.NANG_CAP_VAT_PHAM -> {
                                if (select == 0) {
                                    CombineService.gI().startCombine(player);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void openMenuTienHoaDeBlack(Player player) {
        this.createOtherMenu(player, MENU_TIEN_HOA_DE_BLACK,
                "Tiến hóa Đệ Mabư lên Đệ Black Goku (50 tỷ SM):\n"
                + "- Yêu cầu: Đệ Mabư >= 70 tỷ SM, tháo hết đồ đệ tử\n"
                + "- Nguyên liệu: 5 trang bị Thần Linh + 10 Thỏi vàng\n"
                + "Hãy chọn hành tinh cho Đệ Black Goku:",
                "Trái Đất",
                "Namếc",
                "Xayda",
                "Đóng");
    }

    private void handleTienHoaDeBlack(Player player, int select) {
        if (select < 0 || select > 2) {
            return;
        }
        boolean evolved = false;
        synchronized (player.inventory) {
            if (player.pet == null || player.pet.typePet != 1) {
                Service.gI().sendThongBao(player, "Bạn cần có Đệ tử Mabư để tiến hóa!");
                return;
            }
            if (player.pet.nPoint.power < 70_000_000_000L) {
                Service.gI().sendThongBao(player, "Đệ tử Mabư phải đạt ít nhất 70 tỷ sức mạnh!");
                return;
            }
            if (player.pet.inventory != null && player.pet.inventory.itemsBody != null) {
                for (Item item : player.pet.inventory.itemsBody) {
                    if (item != null && item.isNotNullItem()) {
                        Service.gI().sendThongBao(player, "Vui lòng tháo hết trang bị của đệ tử trước!");
                        return;
                    }
                }
            }
            List<Item> tlItems = new ArrayList<>();
            int countTL = 0;
            for (Item item : player.inventory.itemsBag) {
                if (item != null && item.isNotNullItem() && item.isDTL()) {
                    tlItems.add(item);
                    countTL += item.quantity;
                }
            }
            if (countTL < 5) {
                Service.gI().sendThongBao(player, "Bạn cần có ít nhất 5 trang bị Thần Linh trong hành trang!");
                return;
            }
            Item thoiVang = InventoryService.gI().findItemBag(player, 457);
            if (thoiVang == null || !thoiVang.isNotNullItem() || thoiVang.quantity < 10) {
                Service.gI().sendThongBao(player, "Bạn cần có ít nhất 10 Thỏi vàng trong hành trang!");
                return;
            }
            int remainingTL = 5;
            for (Item item : tlItems) {
                if (remainingTL <= 0) {
                    break;
                }
                int take = Math.min(item.quantity, remainingTL);
                InventoryService.gI().subQuantityItemsBag(player, item, take);
                remainingTL -= take;
            }
            InventoryService.gI().subQuantityItemsBag(player, thoiVang, 10);
            PetService.gI().changeBlackPet(player, select, 50_000_000_000L);
            evolved = true;
        }
        if (evolved) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Chúc mừng! Đệ Mabư đã tiến hóa thành Đệ Black Goku (50 tỷ sức mạnh)!");
        }
    }
}
