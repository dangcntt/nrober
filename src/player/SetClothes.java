package player;

import item.Item;
import services.ItemService;

/**
 *
 * @author By beardev
 * 
 */

public class SetClothes {

    private Player player;

    public SetClothes(Player player) {
        this.player = player;
    }

    public byte songoku;
    public byte thienXinHang;
    public byte kirin;
    public byte kaioken;
    public byte thanVuTruKaio;

    public byte ocTieu;
    public byte pikkoroDaimao;
    public byte picolo;
    public byte lienHoan;
    public byte nail;

    public byte kakarot;
    public byte cadic;
    public byte nappa;
    public byte giamSatThuong;
    public byte cadicM;
    public byte gohan;
    public byte thanHuyDiet;

    // 6 Divine SKH sets (encoded on option 172 params 201..206)
    public byte daiThienSu;
    public byte merus;
    public byte whis;
    public byte beerus;
    public byte toppoHakaishin;
    public byte ultraEgo;

    public byte worldcup;
    public byte setDHD;

    public boolean godClothes;
    public boolean isFullPlus10;
    public int ctHaiTac = -1;

    public void setup() {
        setDefault();
        setupSKT();

        this.godClothes = true;
        int plus10Count = 0;
        for (int i = 0; i < 5; i++) {
            if (i >= this.player.inventory.itemsBody.size()) {
                this.godClothes = false;
                break;
            }
            Item item = this.player.inventory.itemsBody.get(i);
            if (item != null && item.isNotNullItem()) {
                if (item.template.id > 567 || item.template.id < 555) {
                    this.godClothes = false;
                }
                if (item.template.type >= 0 && item.template.type <= 4 && item.itemOptions != null) {
                    for (Item.ItemOption io : item.itemOptions) {
                        if (io != null && io.optionTemplate != null && io.optionTemplate.id == 72 && io.param >= 10) {
                            plus10Count++;
                            break;
                        }
                    }
                }
            } else {
                this.godClothes = false;
            }
        }
        this.isFullPlus10 = (plus10Count == 5);
        if (this.player.inventory.itemsBody.size() > 5) {
            Item ct = this.player.inventory.itemsBody.get(5);
            if (ct != null && ct.isNotNullItem()) {
                switch (ct.template.id) {
                    case 618:
                    case 619:
                    case 620:
                    case 621:
                    case 622:
                    case 623:
                    case 624:
                    case 626:
                    case 627:
                        this.ctHaiTac = ct.template.id;
                        break;

                }
            }
        }

    }

    private void setupSKT() {
        for (int i = 0; i < 5; i++) {
            if (i >= this.player.inventory.itemsBody.size()) {
                break;
            }
            Item item = this.player.inventory.itemsBody.get(i);
            if (item == null || item.itemOptions == null) {
                continue;
            }

            boolean isActSet = false;
            for (Item.ItemOption io : item.itemOptions) {
                if (io == null || io.optionTemplate == null) {
                    continue;
                }
                switch (io.optionTemplate.id) {
                    case 129:
                    case 141:
                        isActSet = true;
                        songoku++;
                        break;
                    case 127:
                    case 139:
                        isActSet = true;
                        thienXinHang++;
                        break;
                    case 128:
                    case 140:
                        isActSet = true;
                        kirin++;
                        break;
                    case 131:
                    case 143:
                        isActSet = true;
                        ocTieu++;
                        break;
                    case 132:
                    case 144:
                        isActSet = true;
                        pikkoroDaimao++;
                        break;
                    case 130:
                    case 142:
                        isActSet = true;
                        picolo++;
                        break;
                    case 135:
                    case 138:
                        isActSet = true;
                        nappa++;
                        break;
                    case 133:
                    case 136:
                        isActSet = true;
                        kakarot++;
                        break;
                    case 134:
                    case 137:
                        isActSet = true;
                        cadic++;
                        break;
                    case 21:
                        if (io.param == 80) {
                            setDHD++;
                        }
                        break;
                    case 233:
                    case 234:
                        isActSet = true;
                        gohan++;
                        break;
                    case 251:
                    case 252:
                    case 253:
                    case 254:
                        isActSet = true;
                        thanHuyDiet++;
                        break;
                    case 245:
                    case 246:
                    case 247:
                    case 248:
                        isActSet = true;
                        thanVuTruKaio++;
                        break;
                    case 237:
                    case 238:
                    case 239:
                    case 240:
                        isActSet = true;
                        nail++;
                        break;
                    case 241:
                    case 242:
                    case 243:
                    case 244:
                        isActSet = true;
                        cadicM++;
                        break;
                    case 172:
                        switch (io.param) {
                            case services.DivineAscensionService.SKH_DAI_THIEN_SU -> { isActSet = true; daiThienSu++; }
                            case services.DivineAscensionService.SKH_MERUS -> { isActSet = true; merus++; }
                            case services.DivineAscensionService.SKH_WHIS -> { isActSet = true; whis++; }
                            case services.DivineAscensionService.SKH_BEERUS -> { isActSet = true; beerus++; }
                            case services.DivineAscensionService.SKH_TOPPO -> { isActSet = true; toppoHakaishin++; }
                            case services.DivineAscensionService.SKH_ULTRA_EGO -> { isActSet = true; ultraEgo++; }
                        }
                        break;
                }

                if (isActSet) {
                    break;
                }
            }
        }
    }

    private void setDefault() {
        this.songoku = 0;
        this.thienXinHang = 0;
        this.kirin = 0;
        this.kaioken = 0;
        this.ocTieu = 0;
        this.pikkoroDaimao = 0;
        this.picolo = 0;
        this.lienHoan = 0;
        this.kakarot = 0;
        this.cadic = 0;
        this.nappa = 0;
        this.giamSatThuong = 0;
        this.thanVuTruKaio = 0;
        this.nail = 0;
        this.cadicM = 0;
        this.gohan = 0;
        this.thanHuyDiet = 0;
        this.daiThienSu = 0;
        this.merus = 0;
        this.whis = 0;
        this.beerus = 0;
        this.toppoHakaishin = 0;
        this.ultraEgo = 0;
        this.setDHD = 0;
        this.worldcup = 0;
        this.godClothes = false;
        this.isFullPlus10 = false;
        this.ctHaiTac = -1;
    }

    public boolean checkSetGod() {
        if (this.player == null || this.player.isBot || this.player.inventory == null || this.player.inventory.itemsBody == null) {
            return false;
        }
        for (int i = 0; i < 5; i++) {
            if (i >= this.player.inventory.itemsBody.size()) {
                return false;
            }
            Item item = this.player.inventory.itemsBody.get(i);
            if (item != null && item.isNotNullItem()) {
                if (item.template == null || item.template.id < 555 || item.template.id > 567) {
                    return false;
                }
            } else {
                return false;
            }
        }
        return true;
    }

    public boolean checkSetDes() {
        if (this.player == null || this.player.inventory == null || this.player.inventory.itemsBody == null) {
            return false;
        }
        for (int i = 0; i < 5; i++) {
            if (i >= this.player.inventory.itemsBody.size()) {
                return false;
            }
            Item item = this.player.inventory.itemsBody.get(i);
            if (item != null && item.isNotNullItem()) {
                if (item.template == null || item.template.id < 650 || item.template.id > 662) {

                    return false;
                }
            } else {
                return false;
            }
        }
        return true;
    }

    public boolean checkSetThienSu() {
        for (int i = 0; i < 5; i++) {
            if (i >= this.player.inventory.itemsBody.size()) {
                return false;
            }
            Item item = this.player.inventory.itemsBody.get(i);
            if (item == null || !item.isNotNullItem()) {
                return false;
            }
            int id = item.template.id;
            boolean isThienSu = (id >= 1048 && id <= 1062) || (id >= 1940 && id <= 1954);
            if (!isThienSu) {
                return false;
            }
        }
        return true;
    }

    public static int getEquipTier(Item item) {
        if (item == null || !item.isNotNullItem() || item.template == null) {
            return 0;
        }
        int id = item.template.id;
        if (id >= 1940 && id <= 1954) {
            return 4;
        }
        if (id >= 1048 && id <= 1062) {
            return 3;
        }
        if (id >= 650 && id <= 662) {
            return 2;
        }
        if (id >= 555 && id <= 567) {
            return 1;
        }
        return 0;
    }

    public static int countEquipAtLeastTier(Player player, int minTier) {
        if (minTier <= 0 || player == null || player.inventory == null || player.inventory.itemsBody == null) {
            return 0;
        }
        int count = 0;
        int limit = Math.min(5, player.inventory.itemsBody.size());
        for (int i = 0; i < limit; i++) {
            if (getEquipTier(player.inventory.itemsBody.get(i)) >= minTier) {
                count++;
            }
        }
        return count;
    }

    public static String getEquipTierName(int tier) {
        return switch (tier) {
            case 1 -> "Thần Linh";
            case 2 -> "Hủy Diệt";
            case 3 -> "Thiên Sứ";
            case 4 -> "Đại Thiên Sứ";
            default -> "";
        };
    }

    public void dispose() {
        this.player = null;
    }
}
