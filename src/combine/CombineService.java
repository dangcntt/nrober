package combine;

import consts.ConstNpc;
import item.Item;
import item.Item.ItemOption;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import player.Player;
import network.Message;
import npc.Npc;
import map.service.NpcManager;
import combine.PhanRaTrangBiKichHoat.PhanRaTrangBi;
import database.HistoryCombineDAO;
import services.InventoryService;
import services.Service;
import utils.Util;

/**
 *
 * @author By beardev
 */

public class CombineService {
    
    public static final byte MAX_STAR_ITEM = 9;
    public static final byte MAX_LEVEL_ITEM = 10;
    public static final int DANG_SINH_LE = 8999;
    
    private static final byte OPEN_TAB_COMBINE = 0;
    private static final byte REOPEN_TAB_COMBINE = 1;
    private static final byte COMBINE_SUCCESS = 2;
    private static final byte COMBINE_FAIL = 3;
    private static final byte COMBINE_DRAGON_BALL = 5;
    public static final byte OPEN_ITEM = 6;
    
    public static final int LAM_PHEP_NHAP_DA = 512;
    public static final int EP_SAO_TRANG_BI = 500;
    public static final int PHA_LE_HOA_TRANG_BI = 501;
    public static final int CHUYEN_HOA_TRANG_BI_VANG = 994;
    public static final int CHUYEN_HOA_TRANG_BI_NGOC = 995;
    public static final int PHAN_RA_TRANG_BI_KH = 996;
    public static final int TAI_TAO_CAPSULE_KH = 997;
    public static final int NANG_CAP_SAO_PHA_LE = 100;
    public static final int DANH_BONG_SAO_PHA_LE = 101;
    public static final int CUONG_HOA_LO_SAO_PHA_LE = 102;
    public static final int TAO_DA_HEMATITE = 103;
    
    public static final int GIAM_DINH_SACH = 104;
    public static final int TAY_SACH = 105;
    public static final int NANG_CAP_SACH_TUYET_KY = 106;
    public static final int HOI_PHUC_SACH = 107;
    public static final int PHAN_RA_SACH = 108;
    public static final int DUI_DUC = 109;
    public static final int DA_MAI = 110;
    public static final int NANG_CAP_VAT_PHAM = 510;
    public static final int NANG_CAP_BONG_TAI = 511;
    public static final int NHAP_NGOC_RONG = 513;
    public static final int PHAN_RA_DO_THAN_LINH = 514;
    public static final int CHE_TAO_TRANG_BI_THIEN_SU = 515;
    public static final int NANG_CHI_SO_BONG_TAI = 517;
    public static final int NANG_CAP_BONG_TAI3 = 455;
    public static final int NANG_CHI_SO_BONG_TAI3 = 457;
    public static final int NANG_CAP_BONG_TAI4 = 458;
    public static final int NANG_CHI_SO_BONG_TAI4 = 459;
    public static final int CHE_TAO_TRANG_BI_DAI_THIEN_SU = 460;
    public static final int NANG_CAP_BONG_TAI5 = 461;
    public static final int NANG_CHI_SO_BONG_TAI5 = 462;
    public static final int NANG_GIAP_CAP_6 = 666;
    private static CombineService instance;
    
    public final Npc baHatMit;
    public final Npc whis;
    public final Npc BulmaTuonglai;
    
    private CombineService() {
        this.baHatMit = NpcManager.getNpc(ConstNpc.BA_HAT_MIT);
        this.whis = NpcManager.getNpc(ConstNpc.WHIS);
        this.BulmaTuonglai = NpcManager.getNpc(ConstNpc.BUNMA_TL);
    }
    
    public static CombineService gI() {
        if (instance == null) {
            instance = new CombineService();
        }
        return instance;
    }

    /**
     * Hiển thị thông tin đập đồ
     *
     * @param player
     * @param index
     */
    public void showInfoCombine(Player player, int[] index) {
        if (player == null || player.combineNew == null || player.inventory == null || player.inventory.itemsBag == null) {
            return;
        }
        player.combineNew.clearItemCombine();
        if (index != null && index.length > 0) {
            Set<Integer> seen = new HashSet<>();
            int bagSize = player.inventory.itemsBag.size();
            for (int i = 0; i < index.length; i++) {
                int idx = index[i];
                if (idx < 0 || idx >= bagSize || !seen.add(idx)) {
                    continue;
                }
                Item it = player.inventory.itemsBag.get(idx);
                if (it != null && it.isNotNullItem()) {
                    player.combineNew.itemsCombine.add(it);
                }
            }
        }
        switch (player.combineNew.typeCombine) {
            case LAM_PHEP_NHAP_DA:
                LamPhepNhapDa.showInfoCombine(player);
                break;
            case EP_SAO_TRANG_BI:
                EpSaoTrangBi.showInfoCombine(player);
                break;
            case PHA_LE_HOA_TRANG_BI:
                PhaLeHoaTrangBi.showInfoCombine(player);
                break;
            case CHUYEN_HOA_TRANG_BI_VANG:
                ChuyenHoaTrangBi_Vang.chuyenHoaTrangBiVang(player);
                break;
            case CHUYEN_HOA_TRANG_BI_NGOC:
                ChuyenHoaTrangBi_Ngoc.chuyenHoaTrangBiNgoc(player);
                break;
            case PHAN_RA_TRANG_BI_KH:
                PhanRaTrangBi.showInfoCombine(player);
                break;
            case TAI_TAO_CAPSULE_KH:
                TaiTaoCapsuleKichHoat.showInfoCombine(player);
                break;
            case NHAP_NGOC_RONG:
                NhapNgocRong.showInfoCombine(player);
                break;
            case NANG_CAP_VAT_PHAM:
                NangCapVatPham.showInfoCombine(player);
                break;
            case NANG_CAP_BONG_TAI:
                NangCapBongTai.showInfoCombine(player);
                break;
            case NANG_CHI_SO_BONG_TAI:
                NangChiSoBongTai.showInfoCombine(player);
                break;
            case NANG_CAP_BONG_TAI3:
                NangCapBongTai3.showInfoCombine(player);
                break;
            case NANG_CHI_SO_BONG_TAI3:
                NangChiSoBongTai3.showInfoCombine(player);
                break;
            case NANG_CAP_BONG_TAI4:
                NangCapBongTai4.showInfoCombine(player);
                break;
            case NANG_CHI_SO_BONG_TAI4:
                NangChiSoBongTai4.showInfoCombine(player);
                break;
            case NANG_CAP_BONG_TAI5:
                NangCapBongTai5.showInfoCombine(player);
                break;
            case NANG_CHI_SO_BONG_TAI5:
                NangChiSoBongTai5.showInfoCombine(player);
                break;
            case CHE_TAO_TRANG_BI_DAI_THIEN_SU:
                CheTaoTrangBiDaiThienSu.showInfoCombine(player);
                break;    
            case NANG_CAP_SAO_PHA_LE:
                NangCapSaoPhaLe.showInfoCombine(player);
                break;
            case DANH_BONG_SAO_PHA_LE:
                DanhBongSaoPhaLe.showInfoCombine(player);
                break;
            case CUONG_HOA_LO_SAO_PHA_LE:
                CuongHoaLoSaoPhaLe.showInfoCombine(player);
                break;
            case TAO_DA_HEMATITE:
                TaoDaHematite.showInfoCombine(player);
                break;
            case GIAM_DINH_SACH:
                GiamDinhSach.showInfoCombine(player);
                break;
            case TAY_SACH:
                TaySach.showInfoCombine(player);
                break;
            case NANG_CAP_SACH_TUYET_KY:
                NangCapSachTuyetKy.showInfoCombine(player);
                break;
            case HOI_PHUC_SACH:
                HoiPhucSach.showInfoCombine(player);
                break;
            case PHAN_RA_SACH:
                PhanRaSach.showInfoCombine(player);
                break;
            case CHE_TAO_TRANG_BI_THIEN_SU:
                CheTaoTrangBiThienSu.showInfoCombine(player);
                break;
            case DUI_DUC:
                CheTaoDuiDuc.showInfoCombine(player);
                break;
            case DA_MAI:
                TaoDaMai.showInfoCombine(player);
                break;
            case NANG_GIAP_CAP_6:
                NangGiapCap6.showInfoCombine(player);
                break;
        }
    }

    private boolean validateItemsInBag(Player player) {
        if (player == null || player.combineNew == null || player.inventory == null || player.inventory.itemsBag == null) {
            return false;
        }
        List<Item> combineItems = player.combineNew.itemsCombine;
        if (combineItems == null) {
            return false;
        }
        Set<Item> seenRefs = Collections.newSetFromMap(new IdentityHashMap<>());
        List<Item> bag = player.inventory.itemsBag;
        for (Item it : combineItems) {
            if (it == null || !it.isNotNullItem() || !seenRefs.add(it)) {
                player.combineNew.clearItemCombine();
                Service.gI().sendThongBao(player, "Vật phẩm không hợp lệ, vui lòng chọn lại!");
                return false;
            }
            boolean inBag = false;
            for (Item bagItem : bag) {
                if (bagItem == it) {
                    inBag = true;
                    break;
                }
            }
            if (!inBag) {
                player.combineNew.clearItemCombine();
                Service.gI().sendThongBao(player, "Vật phẩm trong hành trang đã thay đổi, vui lòng chọn lại!");
                return false;
            }
        }
        return true;
    }

    /**
     * Bắt đầu đập đồ - điều hướng từng loại đập đồ
     *
     * @param player
     */
    public void startCombine(Player player) {
        if (player == null || player.combineNew == null || player.inventory == null) {
            return;
        }
        synchronized (player.inventory) {
            if (!Util.canDoWithTime(player.combineNew.lastTimeCombine, 500)) {
                return;
            }
            if (!validateItemsInBag(player)) {
                if (player.idMark != null) {
                    player.idMark.setIndexMenu(ConstNpc.IGNORE_MENU);
                }
                player.combineNew.clearParamCombine();
                return;
            }
            player.combineNew.lastTimeCombine = System.currentTimeMillis();
            CombineAuditCtx auditCtx = beginAudit(player, 1);
            try {
                switch (player.combineNew.typeCombine) {
                    case LAM_PHEP_NHAP_DA:
                        LamPhepNhapDa.lamphepnhapda(player);
                        break;
                    case EP_SAO_TRANG_BI:
                        EpSaoTrangBi.epSaoTrangBi(player);
                        break;
                    case PHA_LE_HOA_TRANG_BI:
                        PhaLeHoaTrangBi.phaLeHoa(player);
                        break;
                    case CHUYEN_HOA_TRANG_BI_VANG:
                        ChuyenHoaTrangBi_Vang.thucHienChuyenHoa(player);
                        break;
                    case CHUYEN_HOA_TRANG_BI_NGOC:
                        ChuyenHoaTrangBi_Ngoc.thucHienChuyenHoa(player);
                        break;
                    case PHAN_RA_TRANG_BI_KH:
                        PhanRaTrangBi.ThucHienPhanRa(player);
                        break;
                    case TAI_TAO_CAPSULE_KH:
                        TaiTaoCapsuleKichHoat.thucHienTaiTao(player);
                        break;
                    case NHAP_NGOC_RONG:
                        NhapNgocRong.nhapNgocRong(player);
                        break;
                    case NANG_CAP_VAT_PHAM:
                        NangCapVatPham.nangCapVatPham(player);
                        break;
                    case NANG_CAP_BONG_TAI:
                        NangCapBongTai.nangCapBongTai(player);
                        break;
                    case NANG_CHI_SO_BONG_TAI:
                        NangChiSoBongTai.nangChiSoBongTai(player);
                        break;
                    case NANG_CAP_BONG_TAI3:
                        NangCapBongTai3.nangCapBongTai(player);
                        break;
                    case NANG_CHI_SO_BONG_TAI3:
                        NangChiSoBongTai3.nangChiSoBongTai(player);
                        break;
                    case NANG_CAP_BONG_TAI4:
                        NangCapBongTai4.nangCapBongTai(player);
                        break;
                    case NANG_CHI_SO_BONG_TAI4:
                        NangChiSoBongTai4.nangChiSoBongTai(player);
                        break;
                    case NANG_CAP_BONG_TAI5:
                        NangCapBongTai5.nangCapBongTai(player);
                        break;
                    case NANG_CHI_SO_BONG_TAI5:
                        NangChiSoBongTai5.nangChiSoBongTai(player);
                        break;
                    case CHE_TAO_TRANG_BI_DAI_THIEN_SU:
                        CheTaoTrangBiDaiThienSu.cheTao(player);
                        break;
                    case NANG_CAP_SAO_PHA_LE:
                        NangCapSaoPhaLe.nangCapSaoPhaLe(player);
                        break;
                    case DANH_BONG_SAO_PHA_LE:
                        DanhBongSaoPhaLe.danhBongSaoPhaLe(player);
                        break;
                    case CUONG_HOA_LO_SAO_PHA_LE:
                        CuongHoaLoSaoPhaLe.cuongHoaLoSaoPhaLe(player);
                        break;
                    case TAO_DA_HEMATITE:
                        TaoDaHematite.taoDaHematite(player);
                        break;
                    case GIAM_DINH_SACH:
                        GiamDinhSach.giamDinhSach(player);
                        break;
                    case TAY_SACH:
                        TaySach.taySach(player);
                        break;
                    case NANG_CAP_SACH_TUYET_KY:
                        NangCapSachTuyetKy.nangCapSachTuyetKy(player);
                        break;
                    case HOI_PHUC_SACH:
                        HoiPhucSach.hoiPhucSach(player);
                        break;
                    case PHAN_RA_SACH:
                        PhanRaSach.phanRaSach(player);
                        break;
                    case CHE_TAO_TRANG_BI_THIEN_SU:
                        CheTaoTrangBiThienSu.CheTaoTS(player);
                        break;
                    case DUI_DUC:
                        CheTaoDuiDuc.CheTaoDuiDuc(player);
                        break;
                    case DA_MAI:
                        TaoDaMai.CheTaoDuiDuc(player);
                        break;
                    case NANG_GIAP_CAP_6:
                        NangGiapCap6.nangGiapCap6(player);
                        break;
                }
            } finally {
                finishAudit(player, auditCtx);
            }
            if (player.idMark != null) {
                player.idMark.setIndexMenu(ConstNpc.IGNORE_MENU);
            }
            player.combineNew.clearParamCombine();
            player.combineNew.lastTimeCombine = System.currentTimeMillis();
        }
    }
    
    public void startCombineVip(Player player, int n) {
        if (player == null || player.combineNew == null || player.inventory == null) {
            return;
        }
        synchronized (player.inventory) {
            if (!Util.canDoWithTime(player.combineNew.lastTimeCombine, 500)) {
                return;
            }
            if (!validateItemsInBag(player)) {
                if (player.idMark != null) {
                    player.idMark.setIndexMenu(ConstNpc.IGNORE_MENU);
                }
                player.combineNew.clearParamCombine();
                return;
            }
            player.combineNew.lastTimeCombine = System.currentTimeMillis();
            CombineAuditCtx auditCtx = beginAudit(player, Math.max(1, n));
            try {
                switch (player.combineNew.typeCombine) {
                    case PHA_LE_HOA_TRANG_BI:
                        PhaLeHoaTrangBi.phaLeHoa(player, n);
                        break;
                }
            } finally {
                finishAudit(player, auditCtx);
            }
            if (player.idMark != null) {
                player.idMark.setIndexMenu(ConstNpc.IGNORE_MENU);
            }
            player.combineNew.clearParamCombine();
            player.combineNew.lastTimeCombine = System.currentTimeMillis();
        }
    }

    /**
     * Mở tab đập đồ
     *
     * @param player
     * @param type kiểu đập đồ
     */
    public void openTabCombine(Player player, int type) {
        player.combineNew.setTypeCombine(type);
        Message msg = null;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(OPEN_TAB_COMBINE);
            msg.writer().writeUTF(getTextInfoTabCombine(type));
            msg.writer().writeUTF(getTextTopTabCombine(type));
            if (player.idMark.getNpcChose() != null) {
                msg.writer().writeShort(player.idMark.getNpcChose().tempId);
            } else {
                msg.writer().writeShort(-1);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    /**
     * Hiệu ứng mở item
     *
     * @param player
     * @param icon1
     * @param icon2
     */
    public void sendAddItemCombine(Player player, int npcId, Item... items) {
        Message msg = null;
        try {
            List<Integer> validIndices = new ArrayList<>();
            if (items != null) {
                for (Item item : items) {
                    if (item == null || !item.isNotNullItem()) {
                        continue;
                    }
                    int idx = InventoryService.gI().getIndexItemBag(player, item);
                    if (idx >= 0) {
                        validIndices.add(idx);
                    }
                }
            }
            msg = new Message(-81);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("null");
            msg.writer().writeUTF("null");
            msg.writer().writeShort(npcId);
            player.sendMessage(msg);
            msg.cleanup();
            msg = null;
            msg = new Message(-81);
            msg.writer().writeByte(1);
            msg.writer().writeByte(validIndices.size());
            for (int idx : validIndices) {
                msg.writer().writeByte(idx);
            }
            player.sendMessage(msg);
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
    
    public void sendEffectOpenItem(Player player, short icon1, short icon2) {
        markAuditOutcome(player, "SUCCESS");
        Message msg = null;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(OPEN_ITEM);
            msg.writer().writeShort(icon1);
            msg.writer().writeShort(icon2);
            player.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
    
    public void sendEffectCombineItem(Player player, byte type, short icon1, short icon2) {
        if (type == 2 || type == 4 || type == 5 || type == 6 || type == 7) {
            markAuditOutcome(player, "SUCCESS");
        } else if (type == 3 || type == 8) {
            markAuditOutcome(player, "FAIL");
        }
        Message msg = null;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(type);
            switch (type) {
                case 0:
                    msg.writer().writeUTF("");
                    msg.writer().writeUTF("");
                    break;
                case 1:
                    msg.writer().writeByte(0);
                    msg.writer().writeByte(-1);
                    break;
                case 2: // success 0 eff 0
                case 3: // success 1 eff 0
                    break;
                case 4: // success 0 eff 1
                    msg.writer().writeShort(icon1);
                    break;
                case 5: // success 0 eff 2
                    msg.writer().writeShort(icon1);
                    break;
                case 6: // success 0 eff 3
                    msg.writer().writeShort(icon1);
                    msg.writer().writeShort(icon2);
                    break;
                case 7: // success 0 eff 4
                    msg.writer().writeShort(icon1);
                    break;
                case 8: // success 1 eff 4
                    // Lam do ts
                    break;
            }
            msg.writer().writeShort(-1); // id npc
            msg.writer().writeShort(-1); // x
            msg.writer().writeShort(-1); // y
            player.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
    
    private int getTempIdItemC0(int gender, int type) {
        if (type == 4) {
            return 12;
        }
        switch (gender) {
            case 0:
                switch (type) {
                    case 0:
                        return 0;
                    case 1:
                        return 6;
                    case 2:
                        return 21;
                    case 3:
                        return 27;
                }
                break;
            case 1:
                switch (type) {
                    case 0:
                        return 1;
                    case 1:
                        return 7;
                    case 2:
                        return 22;
                    case 3:
                        return 28;
                }
                break;
            case 2:
                switch (type) {
                    case 0:
                        return 2;
                    case 1:
                        return 8;
                    case 2:
                        return 23;
                    case 3:
                        return 29;
                }
                break;
        }
        return -1;
    }
    //Trả về tên đồ c0

    private String getNameItemC0(int gender, int type) {
        if (type == 4) {
            return "Rada cấp 1";
        }
        switch (gender) {
            case 0:
                switch (type) {
                    case 0:
                        return "Áo vải 3 lỗ";
                    case 1:
                        return "Quần vải đen";
                    case 2:
                        return "Găng thun đen";
                    case 3:
                        return "Giầy nhựa";
                }
                break;
            case 1:
                switch (type) {
                    case 0:
                        return "Áo sợi len";
                    case 1:
                        return "Quần sợi len";
                    case 2:
                        return "Găng sợi len";
                    case 3:
                        return "Giầy sợi len";
                }
                break;
            case 2:
                switch (type) {
                    case 0:
                        return "Áo vải thô";
                    case 1:
                        return "Quần vải thô";
                    case 2:
                        return "Găng vải thô";
                    case 3:
                        return "Giầy vải thô";
                }
                break;
        }
        return "";
    }

    /**
     * Hiệu ứng đập đồ thành công
     *
     * @param player
     */
    public boolean CheckSlot(Item trangBi, int starEmpty) {
        if (starEmpty < 8) {
            return true;
        }
        for (ItemOption io : trangBi.itemOptions) {
            if (starEmpty == 8 && io.optionTemplate.id == 228) {
                return io.param >= 8;
            } else if (starEmpty == 9 && io.optionTemplate.id == 228) {
                return io.param >= 9;
            }
        }
        
        return false;
        
    }
    
    public void sendEffSuccessVip(Player player, int iconID) {
        markAuditOutcome(player, "SUCCESS");
        Message msg = null;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(7);
            msg.writer().writeShort(iconID);
            player.sendMessage(msg);
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
    
    public void sendEffectSuccessCombine(Player player) {
        markAuditOutcome(player, "SUCCESS");
        Message msg = null;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(COMBINE_SUCCESS);
            player.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    /**
     * Hiệu ứng đập đồ thất bại
     *
     * @param player
     */
    public void sendEffFailVip(Player player) {
        markAuditOutcome(player, "FAIL");
        Message msg = null;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(8);
            player.sendMessage(msg);
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
    
    public void sendEffectFailCombine(Player player) {
        markAuditOutcome(player, "FAIL");
        Message msg = null;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(COMBINE_FAIL);
            player.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    /**
     * Gửi lại danh sách đồ trong tab combine
     *
     * @param player
     */
    public void reOpenItemCombine(Player player) {
        Message msg = null;
        try {
            List<Integer> validIndices = new ArrayList<>();
            for (Item it : player.combineNew.itemsCombine) {
                if (it == null) {
                    continue;
                }
                for (int j = 0; j < player.inventory.itemsBag.size(); j++) {
                    if (it == player.inventory.itemsBag.get(j)) {
                        validIndices.add(j);
                        break;
                    }
                }
            }
            msg = new Message(-81);
            msg.writer().writeByte(REOPEN_TAB_COMBINE);
            msg.writer().writeByte(validIndices.size());
            for (int idx : validIndices) {
                msg.writer().writeByte(idx);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    /**
     * Hiệu ứng ghép ngọc rồng
     *
     * @param player
     * @param icon
     */
    public void sendEffectCombineDB(Player player, short icon) {
        markAuditOutcome(player, "SUCCESS");
        Message msg = null;
        try {
            msg = new Message(-81);
            msg.writer().writeByte(COMBINE_DRAGON_BALL);
            msg.writer().writeShort(icon);
            player.sendMessage(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
    
    private String getTextTopTabCombine(int type) {
        switch (type) {
            case EP_SAO_TRANG_BI:
                return "Ta sẽ phù phép\ncho trang bị của ngươi\ntrở lên mạnh mẽ";
            case PHA_LE_HOA_TRANG_BI:
                return "Ta sẽ phù phép\ncho trang bị của ngươi\ntrở thành trang bị pha lê";
            case CHUYEN_HOA_TRANG_BI_NGOC:
            case CHUYEN_HOA_TRANG_BI_VANG:
                return "Lưu ý trang bị mới\nphải hơn trang bị gốc\n1 bậc";
            case PHAN_RA_TRANG_BI_KH:
                return "Ta sẽ phù phép\nphân rã thành\nkhoáng tái chế cho ngươi";
            case TAI_TAO_CAPSULE_KH:
                return "Ta sẽ phù phép\ntái tạo thành 1 viên\nCapsule kích hoạt tự chọn";
            case NHAP_NGOC_RONG:
                return "Ta sẽ phù phép\ncho 7 viên Ngọc Rồng\nthành 1 viên Ngọc Rồng cấp cao";
            case NANG_CAP_VAT_PHAM:
                return "Ta sẽ phù phép cho trang bị của ngươi trở lên mạnh mẽ";
            case PHAN_RA_DO_THAN_LINH:
                return "Ta sẽ phân rã \n  trang bị của người thành điểm!";
            case NANG_CAP_BONG_TAI:
                return "Ta sẽ phù phép\ncho bông tai Porata của ngươi\nthành cấp 2";
            case NANG_CHI_SO_BONG_TAI:
                return "Ta sẽ phù phép\ncho bông tai Porata cấp 2 của ngươi\ncó 1 chỉ số ngẫu nhiên";
            case NANG_CAP_BONG_TAI3:
                return "Ta sẽ phù phép\ncho bông tai Porata của ngươi\nthành cấp 3";
            case NANG_CHI_SO_BONG_TAI3:
                return "Ta sẽ phù phép\ncho bông tai Porata cấp 3 của ngươi\ncó 2 chỉ số ngẫu nhiên";
            case NANG_CAP_BONG_TAI4:
                return "Nâng cấp\nBông tai Porata cấp 4";
            case NANG_CHI_SO_BONG_TAI4:
                return "Mở chỉ số\nBông tai Porata cấp 4";
            case NANG_CAP_BONG_TAI5:
                return "Nâng cấp\nBông tai Porata cấp 5";
            case NANG_CHI_SO_BONG_TAI5:
                return "Mở chỉ số\nBông tai Porata cấp 5";
            case CHE_TAO_TRANG_BI_DAI_THIEN_SU:
                return "Chế tạo\nTrang bị Đại Thiên Sứ";    
            case NANG_CAP_SAO_PHA_LE:
                return "Ta sẽ phù phép\nnâng cấp Sao Pha Lê\nthành cấp 2";
            case NANG_GIAP_CAP_6:
                return "Chế tạo giáp luyện tập cấp 6 cần:\n3 Giáp luyện tập cấp 5\n10k ngọc\nTỉ lệ 50%, thất bại sẽ mất hết nguyên liệu";
            case DANH_BONG_SAO_PHA_LE:
                return "Đánh bóng\nSao pha lê cấp 2";
            case CUONG_HOA_LO_SAO_PHA_LE:
                return "Cường hóa\nÔ Sao Pha Lê";
            case TAO_DA_HEMATITE:
                return "Ta sẽ phù phép\ntạo đá hematite";
            case DUI_DUC:
                return "Ta sẽ phù phép\ntạo dùi đục";
            case DA_MAI:
                return "Ta sẽ phù phép\ntạo đá mài";
            case GIAM_DINH_SACH:
                return "Ta sẽ phù phép\ngiám định sách đó cho ngươi";
            case TAY_SACH:
                return "Ta sẽ phù phép\ntẩy sách đó cho ngươi";
            case NANG_CAP_SACH_TUYET_KY:
                return "Ta sẽ phù phép\nnâng cấp Sách Tuyệt Kỹ cho ngươi";
            case HOI_PHUC_SACH:
                return "Ta sẽ phù phép\nphục hồi sách cho ngươi";
            case PHAN_RA_SACH:
                return "Ta sẽ phù phép\nphân rã sách đó cho ngươi";
            case CHE_TAO_TRANG_BI_THIEN_SU:
                return "Chế tạo\ntrang bị thiên sứ";
            case LAM_PHEP_NHAP_DA:
                return "Ta sẽ phù phép\n"
                        + "cho 10 mảnh đá vụn\n"
                        + "trở thành 1 đá nâng cấp";
            default:
                return "";
        }
    }
    
    private String getTextInfoTabCombine(int type) {
        switch (type) {
            case EP_SAO_TRANG_BI:
                return "Chọn trang bị\n(Áo, quần, găng, giày hoặc rađa) có ô đặt sao pha lê\nChọn loại sao pha lê\n"
                        + "Sau đó chọn 'Nâng cấp'";
            case PHA_LE_HOA_TRANG_BI:
                return "Chọn trang bị\n(Áo, quần, găng, giày hoặc rađa)\nSau đó chọn 'Nâng cấp'";
            case PHAN_RA_TRANG_BI_KH:
                return "Vào hành trang\nChọn hay nhiều\nTrang bị kích hoạt cần rã\nSau đó chọn 'Phân rã'";
            case TAI_TAO_CAPSULE_KH:
                return "Vào hành trang\nChọn 3 khoáng tái chế\nChọn 1 Capsule vỡ\nSau đó chọn 'Tái tạo'";
            case CHUYEN_HOA_TRANG_BI_NGOC:
            case CHUYEN_HOA_TRANG_BI_VANG:
                return "Vào hành trang\nChọn trang bị gốc\n(Áo,quần,găng,giày hoặc rada)\ntừ cấp[+4] trở lên\nChọn tiếp trang bị mới\nchưa nâng cấp cần nhập thể\nsau đó chọn 'Nâng cấp'";
            case NHAP_NGOC_RONG:
                return "Vào hành trang\nChọn 7 viên ngọc cùng sao\nSau đó chọn 'Làm phép'";
            case NANG_CAP_VAT_PHAM:
                return "vào hành trang\nChọn trang bị\n(Áo, quần, găng, giày hoặc rađa)\nChọn loại đá để nâng cấp\n"
                        + "Sau đó chọn 'Nâng cấp'";
            case PHAN_RA_DO_THAN_LINH:
                return "vào hành trang\nChọn trang bị\n(Áo, quần, găng, giày hoặc rađa)\nChọn loại đá để phân rã\n"
                        + "Sau đó chọn 'Phân Rã'";
            case CHE_TAO_TRANG_BI_THIEN_SU:
                return "vào hành trang\nChọn 1 công thức Vip\nkèm 1 đá nâng, 1 đá may mắn\n và 999 mảnh thiên sứ\n "
                        + "Ta sẽ cho ra đồ thiên sứ từ 0-15% chỉ số\n"
                        + "Sau đó chọn 'Nâng Cấp'";
            case NANG_CAP_BONG_TAI:
                return "Vào hành trang\nChọn bông tai Porata\nChọn mảnh bông tai để nâng cấp, Số lượng 9999 cái"
                        + "\nSau đó chọn 'Nâng cấp'";
            case NANG_CHI_SO_BONG_TAI:
                return "Vào hành trang\nChọn bông tai Porata\nChọn mảnh hồn porata số lượng 200"
                        + "\ncái và đá xanh lam để nâng cấp.\nSau đó chọn 'Nâng cấp chỉ số'";
            case NANG_CAP_BONG_TAI3:
                return "Vào hành trang\nChọn bông tai Porata cấp 2\nChọn mảnh bông tai để nâng cấp, Số lượng 20000 cái"
                        + "\nSau đó chọn 'Nâng cấp'";
            case NANG_CHI_SO_BONG_TAI3:
                return "Vào hành trang\nChọn bông tai Porata Cấp 3\nChọn mảnh hồn porata số lượng 99"
                        + "\ncái và đá xanh lam để nâng cấp.\nSau đó chọn 'Nâng cấp chỉ số'";
            case NANG_CAP_BONG_TAI4:
                return "Chọn 1 Bông tai Porata cấp 3\nvà Mảnh vỡ BT4 (30.000 mảnh)";
            case NANG_CHI_SO_BONG_TAI4:
                return "Chọn 1 Bông tai Porata cấp 4,\n99 Hồn BT, 2 Đá xanh lam\n(tùy chọn +1 Khóa Chỉ Số BT4)";
            case NANG_CAP_BONG_TAI5:
                return "Chọn 1 Bông tai Porata cấp 4\nvà Mảnh vỡ BT5 (40.000 mảnh)";
            case NANG_CHI_SO_BONG_TAI5:
                return "Chọn 1 Bông tai Porata cấp 5,\n99 Hồn BT, 3 Đá xanh lam\n(tùy chọn +1 Khóa 2 Dòng BT5)";
            case CHE_TAO_TRANG_BI_DAI_THIEN_SU:
                return "Chọn 1 Trang bị Thiên Sứ,\n999 Mảnh ĐTS cùng loại và 10 Thỏi vàng";    
            case NANG_CAP_SAO_PHA_LE:
                return "Vào hành trang\nChọn đá Hematite\nChọn loại sao pha lê (cấp 1)\nSau đó chọn 'Nâng cấp'";
            case NANG_GIAP_CAP_6:
                return "Vào hành trang\nChọn 3 Giáp luyện tập cấp 5\nSau đó chọn 'Nâng cấp'";
            case DANH_BONG_SAO_PHA_LE:
                return "Vào hành trang\nChọn loại sao pha lê cấp 2 có từ 2 viên trở lên\nChọn 1 đá mài\nSau đó chọn 'Đánh bóng'";
            case CUONG_HOA_LO_SAO_PHA_LE:
                return "Vào hành trang\nChọn trang bị có Ô sao thứ 8 trở lên chưa cường hóa\nChọn đá Hematite\nChọn dùi đục\nSau đó chọn 'Cường hóa'";
            case TAO_DA_HEMATITE:
                return "Vào hành trang\nChọn 5 sao pha lê cấp 1 cùng màu\nChọn 'Tạo đá Hematite'";
            case DUI_DUC:
                return "Vào hành trang\nChọn 5 viên đá Hematite\nChọn 'Tạo dùi đục'";
            case DA_MAI:
                return "Vào hành trang\nChọn 5 Dùi Đục\nChọn 'Tạo đá mài'";
            case GIAM_DINH_SACH:
                return "Vào hành trang chọn\n1 sách cần giám định";
            case TAY_SACH:
                return "Vào hành trang chọn\n1 sách cần tẩy";
            case NANG_CAP_SACH_TUYET_KY:
                return "Vào hành trang chọn\nSách Tuyệt Kỹ 1 cần nâng cấp và 10 Kìm bấm giấy";
            case HOI_PHUC_SACH:
                return "Vào hành trang chọn\nCác Sách Tuyệt Kỹ cần phục hồi";
            case PHAN_RA_SACH:
                return "Vào hành trang chọn\n1 sách cần phân rã";
            case LAM_PHEP_NHAP_DA:
                return "Vào hành trang\n"
                        + "Chọn 10 mảnh đá vụn\n"
                        + "Chọn 1 bình nước phép\n"
                        + "(mua tại Uron ở trạm tàu vũ trụ)\n"
                        + "Sau đó chọn 'Làm phép'";
            default:
                return "";
        }
    }

    // ==================== AUDIT LỊCH SỬ ĐẬP ĐỒ ====================
    private static final class CombineAuditCtx {
        final long playerId;
        final int combineType;
        final String combineName;
        final int attempts;
        final int itemId;
        final String itemName;
        final List<Item> trackedItems;
        final String beforeSummary;
        final long goldBefore;
        final int gemBefore;
        final int rubyBefore;
        final float ratioBefore;
        String outcome;

        CombineAuditCtx(long playerId, int combineType, String combineName, int attempts,
                int itemId, String itemName, List<Item> trackedItems, String beforeSummary,
                long goldBefore, int gemBefore, int rubyBefore, float ratioBefore) {
            this.playerId = playerId;
            this.combineType = combineType;
            this.combineName = combineName;
            this.attempts = attempts;
            this.itemId = itemId;
            this.itemName = itemName;
            this.trackedItems = trackedItems;
            this.beforeSummary = beforeSummary;
            this.goldBefore = goldBefore;
            this.gemBefore = gemBefore;
            this.rubyBefore = rubyBefore;
            this.ratioBefore = ratioBefore;
        }
    }

    private static final ThreadLocal<CombineAuditCtx> AUDIT_CTX = new ThreadLocal<>();

    private CombineAuditCtx beginAudit(Player player, int attempts) {
        try {
            if (player == null || !player.isPl() || player.combineNew == null || player.inventory == null) {
                return null;
            }
            int type = player.combineNew.typeCombine;
            List<Item> tracked = player.combineNew.itemsCombine != null
                    ? new ArrayList<>(player.combineNew.itemsCombine)
                    : Collections.emptyList();
            Item primary = pickPrimaryItem(tracked);
            int itemId = (primary != null && primary.template != null) ? primary.template.id : -1;
            String itemName = (primary != null && primary.template != null && primary.template.name != null)
                    ? primary.template.name : "";
            String before = buildItemsSummary(player, tracked, false);
            CombineAuditCtx ctx = new CombineAuditCtx(
                    player.id,
                    type,
                    getCombineDisplayName(type),
                    Math.max(1, attempts),
                    itemId,
                    itemName,
                    tracked,
                    before,
                    player.inventory.gold,
                    player.inventory.gem,
                    player.inventory.ruby,
                    player.combineNew.ratioCombine
            );
            AUDIT_CTX.set(ctx);
            return ctx;
        } catch (Exception e) {
            return null;
        }
    }

    private void markAuditOutcome(Player player, String outcome) {
        if (player == null || outcome == null) {
            return;
        }
        CombineAuditCtx ctx = AUDIT_CTX.get();
        if (ctx != null && ctx.playerId == player.id) {
            if (!"SUCCESS".equals(ctx.outcome)) {
                ctx.outcome = outcome;
            }
        }
    }

    private void finishAudit(Player player, CombineAuditCtx ctx) {
        try {
            if (ctx == null || ctx.outcome == null || player == null || !player.isPl() || player.inventory == null) {
                return;
            }
            long goldSpent = Math.max(0L, ctx.goldBefore - player.inventory.gold);
            int gemSpent = Math.max(0, ctx.gemBefore - player.inventory.gem);
            int rubySpent = Math.max(0, ctx.rubyBefore - player.inventory.ruby);
            float ratio = (player.combineNew != null && player.combineNew.ratioCombine > 0f)
                    ? player.combineNew.ratioCombine
                    : ctx.ratioBefore;
            int accountId = (player.session != null) ? player.session.userId : 0;
            String after = buildItemsSummary(player, ctx.trackedItems, true);
            HistoryCombineDAO.insertAsync(
                    ctx.playerId,
                    player.name != null ? player.name : ("#" + ctx.playerId),
                    accountId,
                    ctx.combineType,
                    ctx.combineName,
                    ctx.outcome,
                    ctx.attempts,
                    ctx.itemId,
                    ctx.itemName,
                    ctx.beforeSummary,
                    after,
                    goldSpent,
                    gemSpent,
                    rubySpent,
                    ratio
            );
        } catch (Exception ignored) {
        } finally {
            AUDIT_CTX.remove();
        }
    }

    private static Item pickPrimaryItem(List<Item> items) {
        if (items == null || items.isEmpty()) {
            return null;
        }
        Item firstValid = null;
        for (Item it : items) {
            if (it == null || !it.isNotNullItem() || it.template == null) {
                continue;
            }
            if (firstValid == null) {
                firstValid = it;
            }
            int t = it.template.type;
            if (t <= 5 || t == 11 || t == 32) {
                return it;
            }
        }
        return firstValid;
    }

    private static String buildItemsSummary(Player player, List<Item> items, boolean checkBagPresence) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (Item it : items) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            boolean inBag = true;
            if (checkBagPresence) {
                inBag = false;
                if (it != null && it.quantity > 0 && player.inventory != null && player.inventory.itemsBag != null) {
                    for (Item bagItem : player.inventory.itemsBag) {
                        if (bagItem == it) {
                            inBag = true;
                            break;
                        }
                    }
                }
            }
            sb.append(formatItemSnapshot(it, inBag));
        }
        return sb.toString();
    }

    private static String formatItemSnapshot(Item it, boolean inBag) {
        if (it == null || !it.isNotNullItem() || it.template == null) {
            return "[Đã tiêu thụ / trống]";
        }
        StringBuilder sb = new StringBuilder();
        String name = it.template.name != null ? it.template.name : ("Item #" + it.template.id);
        sb.append(name).append(" (#").append(it.template.id).append(") x").append(it.quantity);
        if (!inBag) {
            sb.append(" [Không còn trong túi]");
        }
        if (it.itemOptions != null && !it.itemOptions.isEmpty()) {
            List<String> highlights = new ArrayList<>();
            List<String> others = new ArrayList<>();
            for (ItemOption io : it.itemOptions) {
                if (io == null || io.optionTemplate == null) {
                    continue;
                }
                int oid = io.optionTemplate.id;
                if (oid == 72) {
                    highlights.add("+Cấp " + io.param);
                } else if (oid == 107) {
                    highlights.add(io.param + " sao pha lê");
                } else if (oid == 102) {
                    highlights.add(io.param + " sao đã ép");
                } else if (others.size() < 8) {
                    String optStr = io.getOptionString();
                    if (optStr != null && !optStr.isEmpty()) {
                        others.add(optStr);
                    }
                }
            }
            if (!highlights.isEmpty() || !others.isEmpty()) {
                sb.append(" | ");
                List<String> merged = new ArrayList<>(highlights);
                merged.addAll(others);
                sb.append(String.join(", ", merged));
            }
        }
        return sb.toString();
    }

    private static String getCombineDisplayName(int type) {
        switch (type) {
            case LAM_PHEP_NHAP_DA:
                return "Làm phép nhập đá";
            case EP_SAO_TRANG_BI:
                return "Ép sao trang bị";
            case PHA_LE_HOA_TRANG_BI:
                return "Pha lê hóa trang bị";
            case CHUYEN_HOA_TRANG_BI_VANG:
                return "Chuyển hóa trang bị (Vàng)";
            case CHUYEN_HOA_TRANG_BI_NGOC:
                return "Chuyển hóa trang bị (Ngọc)";
            case PHAN_RA_TRANG_BI_KH:
                return "Phân rã trang bị kích hoạt";
            case TAI_TAO_CAPSULE_KH:
                return "Tái tạo Capsule kích hoạt";
            case NANG_CAP_SAO_PHA_LE:
                return "Nâng cấp sao pha lê";
            case DANH_BONG_SAO_PHA_LE:
                return "Đánh bóng sao pha lê";
            case CUONG_HOA_LO_SAO_PHA_LE:
                return "Cường hóa lỗ sao pha lê";
            case TAO_DA_HEMATITE:
                return "Tạo đá Hematite";
            case GIAM_DINH_SACH:
                return "Giám định sách";
            case TAY_SACH:
                return "Tẩy sách";
            case NANG_CAP_SACH_TUYET_KY:
                return "Nâng cấp sách tuyệt kỹ";
            case HOI_PHUC_SACH:
                return "Hồi phục sách";
            case PHAN_RA_SACH:
                return "Phân rã sách";
            case DUI_DUC:
                return "Chế tạo Dùi đục";
            case DA_MAI:
                return "Tạo Đá mài";
            case NANG_CAP_VAT_PHAM:
                return "Nâng cấp vật phẩm";
            case NANG_CAP_BONG_TAI:
                return "Nâng cấp Bông tai cấp 2";
            case NANG_CHI_SO_BONG_TAI:
                return "Mở/Nâng chỉ số Bông tai cấp 2";
            case NANG_CAP_BONG_TAI3:
                return "Nâng cấp Bông tai cấp 3";
            case NANG_CHI_SO_BONG_TAI3:
                return "Mở/Nâng chỉ số Bông tai cấp 3";
            case NANG_CAP_BONG_TAI4:
                return "Nâng cấp Bông tai cấp 4";
            case NANG_CHI_SO_BONG_TAI4:
                return "Mở/Nâng chỉ số Bông tai cấp 4";
            case NANG_CAP_BONG_TAI5:
                return "Nâng cấp Bông tai cấp 5";
            case NANG_CHI_SO_BONG_TAI5:
                return "Mở/Nâng chỉ số Bông tai cấp 5";
            case NHAP_NGOC_RONG:
                return "Nhập Ngọc Rồng";
            case PHAN_RA_DO_THAN_LINH:
                return "Phân rã đồ Thần Linh";
            case CHE_TAO_TRANG_BI_THIEN_SU:
                return "Chế tạo trang bị Thiên Sứ";
            case CHE_TAO_TRANG_BI_DAI_THIEN_SU:
                return "Chế tạo trang bị Đại Thiên Sứ";
            case NANG_GIAP_CAP_6:
                return "Nâng Giáp tập luyện cấp 6";
            default:
                return "Đập đồ #" + type;
        }
    }
}
