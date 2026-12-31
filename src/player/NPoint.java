package player;

import radar.Card;
import radar.OptionCard;
import consts.ConstPlayer;
import consts.ConstRatio;
import intrinsic.Intrinsic;
import item.Item;
import item.Item.ItemOption;
import skill.Skill;
import server.Manager;
import services.EffectSkillService;
import services.ItemService;
import map.service.MapService;
import services.PlayerService;
import services.Service;
import services.TaskService;
import utils.Logger;
import utils.SkillUtil;
import utils.Util;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import lombok.Setter;
import mob.Mob;
import player_badges.BagesTemplate;
import static player_badges.BagesTemplate.sendListItemOption;
import utils.TimeUtil;

/**
 *
 * @author By beardev
 *
 */
public class NPoint {

    public static final byte MAX_LIMIT = 12;

    @Setter
    private Player player;
    long timeXinbatoBuff;

    public NPoint(Player player) {
        this.player = player;
        this.tlHp = new ArrayList<>();
        this.tlMp = new ArrayList<>();
        this.tlDef = new ArrayList<>();
        this.tlDame = new ArrayList<>();
        this.tlDameAttMob = new ArrayList<>();
        this.tlTNSM = new ArrayList<>();
        this.tlDameCrit = new ArrayList<>();
    }

    public boolean isCrit;
    public boolean isCrit100;
    public boolean isCritTele;

    private Intrinsic intrinsic;
    private int percentDameIntrinsic;
    public int dameAfter;

    /*-----------------------Chỉ số cơ bản------------------------------------*/
    public byte numAttack;
    public short stamina, maxStamina;

    public byte limitPower;
    public long power;
    public long tiemNang;

    public int hp, hpMax, hpg;
    public int mp, mpMax, mpg;
    public int dame, dameg;
    public int def, defg;
    public int crit, critg, critdragon;
    public byte speed = 8;

    public boolean teleport;

    public boolean khangTDHS;

    /**
     * Chỉ số cộng thêm
     */
    public int hpAdd, mpAdd, dameAdd, defAdd, critAdd, hpHoiAdd, mpHoiAdd;

    /**
     * //+#% sức đánh chí mạng
     */
    public List<Integer> tlDameCrit;
    public int tlSDCM;

    /**
     * Tỉ lệ hp, mp cộng thêm
     */
    public List<Integer> tlHp, tlMp;

    /**
     * Tỉ lệ giáp cộng thêm
     */
    public List<Integer> tlDef;

    /**
     * Tỉ lệ sức đánh/ sức đánh khi đánh quái
     */
    public List<Integer> tlDame, tlDameAttMob;

    /**
     * Lượng hp, mp hồi mỗi 30s, mp hồi cho người khác
     */
    public int hpHoi, mpHoi, mpHoiCute;

    /**
     * Tỉ lệ hp, mp hồi cộng thêm
     */
    public short tlHpHoi, tlMpHoi;

    /**
     * Tỉ lệ hp, mp hồi bản thân và đồng đội cộng thêm
     */
    public short tlHpHoiBanThanVaDongDoi, tlMpHoiBanThanVaDongDoi;

    /**
     * Tỉ lệ hút hp, mp khi đánh, hp khi đánh quái
     */
    public short tlHutHp, tlHutMp, tlHutHpMob;

    /**
     * Tỉ lệ hút hp, mp xung quanh mỗi 5s
     */
    public short tlHutHpMpXQ;

    /**
     * Tỉ lệ phản sát thương
     */
    public short tlPST;

    /**
     * Tỉ lệ tiềm năng sức mạnh
     */
    public List<Integer> tlTNSM;

    /**
     * Tỉ lệ vàng cộng thêm
     */
    public short tlGold;

    /**
     * Tỉ lệ né đòn
     */
    public short tlNeDon;
    public short tlNeDonXinbato;

    public short tlBom;

    public short tlGiap;

    public short tlxgcc;

    public short tlxgc;

    public short tlchinhxac;

    public short tlTNSMPet;
    public short xChuong;

    public short setltdb;
    public short setTinhAn;
    public short setNhatAn;
    public short setNguyetAn;

    /**
     * Tỉ lệ sức đánh đẹp cộng thêm cho bản thân và người xung quanh
     */
    public int tlSexyDame;

    /**
     * Tỉ lệ giảm sức đánh
     */
    public short tlSubSD;

    public int voHieuChuong;

    /*------------------------Effect skin-------------------------------------*/
    public Item trainArmor;
    public boolean wearingTrainArmor;

    public boolean wearingVoHinh;
    public boolean isKhongLanh;
    public boolean islinhthuydanhbac;
    public boolean isTinhAn;
    public boolean isNhatAn;
    public boolean isNguyetAn;
    public boolean isTanHinh;
    public boolean isHoaDa;
    public boolean isLamCham;
    public boolean isDoSPL;
    public boolean isThoBulma;

    public short tlHpGiamODo;

    public boolean isGogeta;

    public int tlSpeed;

    public int levelBT;

    public int tlNeDonBuffXinbato = 0;

    /*-------------------------------------------------------------------------*/
    /**
     * Tính toán mọi chỉ số sau khi có thay đổi
     */
    public void calPoint() {
        if (this.player.pet != null) {
            this.player.pet.nPoint.setPointWhenWearClothes();
        }
        this.setPointWhenWearClothes();
    }

    public int getRealTlNeDon() {
        int total = this.tlNeDon;
        if (tlNeDonBuffXinbato > 0) {
            total += tlNeDonBuffXinbato;
        }
        if (this.player != null && this.player.effectSkill != null && this.player.effectSkill.isUiReflex) {
            total += 25;
            if (this.player.playerIntrinsic != null && this.player.playerIntrinsic.intrinsic != null
                    && this.player.playerIntrinsic.intrinsic.id == 28) {
                total += this.player.playerIntrinsic.intrinsic.param1;
            }
        }
        return Math.min(total, 90);
    }

    private void setPointWhenWearClothes() {
        resetPoint();
        if (this.player.rewardBlackBall.timeOutOfDateReward[2] > System.currentTimeMillis()) {
            tlHutHp += RewardBlackBall.R3S_1;
        }
        if (this.player.rewardBlackBall.timeOutOfDateReward[3] > System.currentTimeMillis()) {
            tlPST += RewardBlackBall.R4S_2;
        }
        if (this.player.rewardBlackBall.timeOutOfDateReward[4] > System.currentTimeMillis()) {
            tlDameCrit.add(RewardBlackBall.R5S_1);
            tlSDCM += RewardBlackBall.R5S_1;
        }
        if (this.player.rewardBlackBall.timeOutOfDateReward[6] > System.currentTimeMillis()) {
            tlNeDon += RewardBlackBall.R7S_1;
        }
        // Lấy tất cả option danh hiệu
        List<Item.ItemOption> options = BagesTemplate.sendListItemOption(player);

        for (Item.ItemOption opt : options) {
            if (opt == null || opt.optionTemplate == null) {
                continue;
            }
            if (opt.optionTemplate.id == 108) {
                this.tlNeDon += opt.param;
            } else if (opt.optionTemplate.id == 5) {
                this.tlDameCrit.add(opt.param);
                this.tlSDCM += opt.param;
            } else if (opt.optionTemplate.id == 14) {
                this.critAdd += opt.param;
            }
        }

        Card card = player.Cards.stream().filter(r -> r != null && r.Used == 1).findFirst().orElse(null);
        if (card != null) {
            for (OptionCard io : card.Options) {
                if (io.active == card.Level || (card.Level == -1 && io.active == 0)) {
                    switch (io.id) {
                        case 0: //Tấn công +#
                            this.dameAdd = addClampedStat(this.dameAdd, io.param);
                            break;
                        case 2: //HP, KI+#000
                            this.hpAdd = addClampedStat(this.hpAdd, (long) io.param * 1000L);
                            this.mpAdd = addClampedStat(this.mpAdd, (long) io.param * 1000L);
                            break;
                        case 3:// vô hiệu chưởng
                            this.voHieuChuong += io.param;
                            break;
                        case 5: //+#% sức đánh chí mạng
                            this.tlDameCrit.add(io.param);
                            this.tlSDCM += io.param;
                            break;
                        case 6: //HP+#
                            this.hpAdd = addClampedStat(this.hpAdd, io.param);
                            break;
                        case 7: //KI+#
                            this.mpAdd = addClampedStat(this.mpAdd, io.param);
                            break;
                        case 8: //Hút #% HP, KI xung quanh mỗi 5 giây
                            this.tlHutHpMpXQ += io.param;
                            break;
                        case 14: //Chí mạng+#%
                            this.critAdd += io.param;
                            break;
                        case 16: // Speed
                        case 114:
                        case 148:
                            this.tlSpeed += io.param;
                            break;
                        case 18: //Chinh xac
                            this.tlchinhxac += io.param;
                            break;
                        case 19: //Tấn công+#% khi đánh quái
                            this.tlDameAttMob.add(io.param);
                            break;
                        case 22: //HP+#K
                            this.hpAdd += io.param * 1000;
                            break;
                        case 23: //MP+#K
                            this.mpAdd += io.param * 1000;
                            break;
                        case 27: //+# HP/30s
                            this.hpHoiAdd += io.param;
                            break;
                        case 28: //+# KI/30s
                            this.mpHoiAdd += io.param;
                            break;
                        case 33: //dịch chuyển tức thời
                            this.teleport = true;
                            break;
                        case 34:
                            this.setTinhAn += 1;
                            break;
                        case 35:
                            this.setNguyetAn += 1;
                            break;
                        case 36:
                            this.setNhatAn += 1;
                            break;
                        case 47: //Giáp+#
                            this.defAdd += io.param;
                            break;
                        case 48: //HP/KI+#
                            this.hpAdd += io.param;
                            this.mpAdd += io.param;
                            break;
                        case 49: //Tấn công+#%
                        case 50: //Sức đánh+#%
                            this.tlDame.add(io.param);
                            break;
                        case 77: //HP+#%
                            this.tlHp.add(io.param);
                            break;
                        case 80: //HP+#%/30s
                            this.tlHpHoi += io.param;
                            break;
                        case 81: //MP+#%/30s
                            this.tlMpHoi += io.param;
                            break;
                        case 88: //Cộng #% exp khi đánh quái
                            this.tlTNSM.add(io.param);
                            break;
                        case 94: //Giáp #%
                            this.tlGiap += io.param;
                            break;
                        case 95: //Biến #% tấn công thành HP
                            this.tlHutHp += io.param;
                            break;
                        case 96: //Biến #% tấn công thành MP
                            this.tlHutMp += io.param;
                            break;
                        case 97: //Phản #% sát thương
                            this.tlPST += io.param;
                            break;
                        case 98: //Xuyen giap chuong
                            this.tlxgc += io.param;
                            break;
                        case 99: //Xuyen giap can chien
                            this.tlxgcc += io.param;
                            break;
                        case 100: //+#% vàng từ quái
                            this.tlGold += io.param;
                            break;
                        case 101: //+#% TN,SM
                            this.tlTNSM.add(io.param);
                            break;
                        case 103: //KI +#%
                            this.tlMp.add(io.param);
                            break;
                        case 104: //Biến #% tấn công quái thành HP
                            this.tlHutHpMob += io.param;
                            break;
                        case 105: //Vô hình khi không đánh quái và boss
                            this.wearingVoHinh = true;
                            break;
                        case 106: //Không ảnh hưởng bởi cái lạnh
                            this.isKhongLanh = true;
                            break;
                        case 111:
                        case 108: //#% Né đòn
                            this.tlNeDon += io.param;
                            break;
                        case 109: //Hôi, giảm #% HP
                            this.tlHpGiamODo += io.param;
                            break;
                        case 116: //Kháng thái dương hạ san
                            this.khangTDHS = true;
                            break;
                        case 226:
                        case 117: //Đẹp +#% SĐ cho mình và người xung quanh
                            if (io.param > this.tlSexyDame) {
                                this.tlSexyDame = io.param;
                            }
                            break;
                        case 147: //+#% sức đánh
                            this.tlDame.add(io.param);
                            break;
                        case 156: //Giảm 50% sức đánh, HP, KI và +#% SM, TN, vàng từ quái
                            this.tlSubSD += 50;
                            this.tlTNSM.add(io.param);
                            this.tlGold += io.param;
                            break;
                        case 162: //Cute hồi #% KI/s bản thân và xung quanh
                            this.mpHoiCute += io.param;
                            break;
                        case 173: //Phục hồi #% HP và KI cho đồng đội
                            this.tlHpHoiBanThanVaDongDoi += io.param;
                            this.tlMpHoiBanThanVaDongDoi += io.param;
                            break;
                        case 211:
                            this.setltdb += 1;
                            break;
                        case 153: //% phát nổ sau khi chết
                            this.tlBom += io.param;
                            break;
                    }
                }
            }
        }

        // Bông tai cấp 2
        if (this.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA2) {
            this.player.inventory.itemsBag.stream()
                    .filter(it -> it.isNotNullItem() && it.template.id == 921)
                    .findFirst()
                    .ifPresent(btc2 -> {
                        for (ItemOption io : btc2.itemOptions) {
                            addOption(io);
                            if (io.optionTemplate.id == 72) {
                                this.levelBT = io.param;
                            }
                        }
                    });
        }
        if (this.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA3) {
            this.player.inventory.itemsBag.stream()
                    .filter(it -> it.isNotNullItem() && it.template.id == 1819)
                    .findFirst()
                    .ifPresent(btc3 -> {
                        for (ItemOption io : btc3.itemOptions) {
                            addOption(io);
                            if (io.optionTemplate.id == 72) {
                                this.levelBT = io.param;
                            }
                        }
                    });
        }
        if (this.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA4) {
            this.player.inventory.itemsBag.stream()
                    .filter(it -> it.isNotNullItem() && it.template.id == 1930)
                    .findFirst()
                    .ifPresent(btc4 -> {
                        for (ItemOption io : btc4.itemOptions) {
                            addOption(io);
                            if (io.optionTemplate.id == 72) {
                                this.levelBT = io.param;
                            }
                        }
                    });
        }
        if (this.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA5) {
            this.player.inventory.itemsBag.stream()
                    .filter(it -> it.isNotNullItem() && it.template.id == 1933)
                    .findFirst()
                    .ifPresent(btc5 -> {
                        for (ItemOption io : btc5.itemOptions) {
                            addOption(io);
                            if (io.optionTemplate.id == 72) {
                                this.levelBT = io.param;
                            }
                        }
                    });
        }

        this.player.setClothes.worldcup = 0;
        for (Item item : this.player.inventory.itemsBody) {
            if (item.isNotNullItem()) {
                switch (item.template.id) {
                    case 966:
                    case 982:
                    case 983:
                    case 883:
                    case 904:
                        player.setClothes.worldcup++;
                }
                if (item.template.id >= 592 && item.template.id <= 594) {
                    teleport = true;
                }
                for (ItemOption io : item.itemOptions) {
                    addOption(io);
                }
            }
        }
        setDameTrainArmor();
        applySprintSystemsBonuses();
        setBasePoint();
        setOutfitFusion();
        setSpeed();
    }

    private static int addClampedStat(int current, long delta) {
        long sum = (long) current + delta;
        if (sum > 2_000_000_000L) {
            return 2_000_000_000;
        }
        if (sum < -2_000_000_000L) {
            return -2_000_000_000;
        }
        return (int) sum;
    }

    private void addOption(ItemOption io) {
        switch (io.optionTemplate.id) {
            case 0: //Tấn công +#
                this.dameAdd = addClampedStat(this.dameAdd, io.param);
                break;
            case 2: //HP, KI+#000
                this.hpAdd = addClampedStat(this.hpAdd, (long) io.param * 1000L);
                this.mpAdd = addClampedStat(this.mpAdd, (long) io.param * 1000L);
                break;
            case 3:// vô hiệu chưởng
                this.voHieuChuong += io.param;
                break;
            case 5: //+#% sức đánh chí mạng
                this.tlDameCrit.add(io.param);
                this.tlSDCM += io.param;
                break;
            case 6: //HP+#
                this.hpAdd = addClampedStat(this.hpAdd, io.param);
                break;
            case 7: //KI+#
                this.mpAdd = addClampedStat(this.mpAdd, io.param);
                break;
            case 8: //Hút #% HP, KI xung quanh mỗi 5 giây
                this.tlHutHpMpXQ += io.param;
                break;
            case 14: //Chí mạng+#%
                this.critAdd += io.param;
                break;
            case 16: // Speed
            case 114:
            case 148:
                this.tlSpeed += io.param;
                break;
            case 18: //Chinh xac
                this.tlchinhxac += io.param;
                break;
            case 19: //Tấn công+#% khi đánh quái
                this.tlDameAttMob.add(io.param);
                break;
            case 22: //HP+#K
                this.hpAdd = addClampedStat(this.hpAdd, (long) io.param * 1000L);
                break;
            case 23: //MP+#K
                this.mpAdd = addClampedStat(this.mpAdd, (long) io.param * 1000L);
                break;
            case 24: //Làm chậm
                this.isLamCham = true;
                break;
            case 25: //Tàn hình
                this.isTanHinh = true;
                break;
            case 26: //Hóa đá
                this.isHoaDa = true;
                break;
            case 27: //+# HP/30s
                this.hpHoiAdd += io.param;
                break;
            case 28: //+# KI/30s
                this.mpHoiAdd += io.param;
                break;
            case 33: //dịch chuyển tức thời
                this.teleport = true;
                break;
            case 34:
                this.setTinhAn += 1;
                break;
            case 35:
                this.setNguyetAn += 1;
                break;
            case 36:
                this.setNhatAn += 1;
                break;
            case 47: //Giáp+#
                this.defAdd = addClampedStat(this.defAdd, io.param);
                break;
            case 48: //HP/KI+#
                this.hpAdd = addClampedStat(this.hpAdd, io.param);
                this.mpAdd = addClampedStat(this.mpAdd, io.param);
                break;
            case 49: //Tấn công+#%
            case 50: //Sức đánh+#%
                this.tlDame.add(io.param);
                break;
            case 77: //HP+#%
                this.tlHp.add(io.param);
                break;
            case 80: //HP+#%/30s
                this.tlHpHoi += io.param;
                break;
            case 81: //MP+#%/30s
                this.tlMpHoi += io.param;
                break;
            case 88: //Cộng #% exp khi đánh quái
                this.tlTNSM.add(io.param);
                break;
            case 94: //Giáp #%
                this.tlGiap += io.param;
                break;
            case 95: //Biến #% tấn công thành HP
                this.tlHutHp += io.param;
                break;
            case 96: //Biến #% tấn công thành MP
                this.tlHutMp += io.param;
                break;
            case 97: //Phản #% sát thương
                this.tlPST += io.param;
                break;
            case 98: //Xuyen giap chuong
                this.tlxgc += io.param;
                break;
            case 99: //Xuyen giap can chien
                this.tlxgcc += io.param;
                break;
            case 100: //+#% vàng từ quái
                this.tlGold += io.param;
                break;
            case 101: //+#% TN,SM
                this.tlTNSM.add(io.param);
                break;
            case 103: //KI +#%
                this.tlMp.add(io.param);
                break;
            case 104: //Biến #% tấn công quái thành HP
                this.tlHutHpMob += io.param;
                break;
            case 105: //Vô hình khi không đánh quái và boss
                this.wearingVoHinh = true;
                break;
            case 106: //Không ảnh hưởng bởi cái lạnh
                this.isKhongLanh = true;
                break;
            case 111:
            case 108: //#% Né đòn
                this.tlNeDon += io.param;
                break;
            case 109: //Hôi, giảm #% HP
                this.tlHpGiamODo += io.param;
                break;
            case 110: //Do spl
                this.isDoSPL = true;
                break;
            case 116: //Kháng thái dương hạ san
                this.khangTDHS = true;
                break;
            case 226:
            case 117: //Đẹp +#% SĐ cho mình và người xung quanh
                if (io.param > this.tlSexyDame) {
                    this.tlSexyDame = io.param;
                }
                break;
            case 147: //+#% sức đánh
                this.tlDame.add(io.param);
                break;
            case 156: //Giảm 50% sức đánh, HP, KI và +#% SM, TN, vàng từ quái
                this.tlSubSD += 50;
                this.tlTNSM.add(io.param);
                this.tlGold += io.param;
                break;
            case 162: //Cute hồi #% KI/s bản thân và xung quanh
                this.mpHoiCute += io.param;
                break;
            case 159: // x chưởng
                this.xChuong = (short) io.param;
                break;
            case 160: // TNSM PET;
                this.tlTNSMPet += io.param;
                break;
            case 173: //Phục hồi #% HP và KI cho đồng đội
                this.tlHpHoiBanThanVaDongDoi += io.param;
                this.tlMpHoiBanThanVaDongDoi += io.param;
                break;
            case 211:
                this.setltdb += 1;
                break;
            case 153: //% phát nổ sau khi chết
                this.tlBom += io.param;
                break;
        }
    }

    private void setSpeed() {
        if (player.isPl()) {
            speed = (byte) (8 + 8 * (tlSpeed / 100));
            if (player.oxyChokingSlow && (player.effectSkill == null || !player.effectSkill.isLamCham)) {
                speed = (byte) Math.min(speed, 3);
            }
        }
    }

    private void setOutfitFusion() {
        if (this.player.inventory.itemsBody.size() < 6 || this.player.pet == null || this.player.pet.inventory.itemsBody.size() < 6) {
            return;
        }
        Item skin = this.player.inventory.itemsBody.get(5);
        Item pskin = this.player.pet.inventory.itemsBody.get(5);
        if (skin.isNotNullItem() && pskin.isNotNullItem()) {
            this.isGogeta = skin.template.id == 2133 && pskin.template.id == 2134 || skin.template.id == 2134 && pskin.template.id == 2133;
        } else {
            this.isGogeta = false;
        }
    }

    private void setDameTrainArmor() {
        if (!this.player.isPet && !this.player.isBot && !this.player.isBoss) {
            if (this.player.inventory == null || this.player.inventory.itemsBody == null
                    || this.player.inventory.itemsBody.size() < 7) {
                return;
            }
            try {
                Item gtl = this.player.inventory.itemsBody.get(6);
                if (gtl != null && gtl.isNotNullItem()) {
                    this.wearingTrainArmor = true;
                    this.player.inventory.trainArmor = gtl;
                    this.tlSubSD += ItemService.gI().getPercentTrainArmor(gtl);
                } else {
                    this.wearingTrainArmor = false;
                    // Always scan itemsBag fresh so selling/dropping armor clears its buff immediately
                    // and wearing multiple armors picks the strongest tier (e.g. #1904 60% over #1869 50%).
                    Item best = null;
                    int bestPct = 0;
                    if (this.player.inventory.itemsBag != null) {
                        for (Item item : this.player.inventory.itemsBag) {
                            if (item == null || !item.isNotNullItem() || item.template == null
                                    || item.template.type != 32 || item.itemOptions == null) {
                                continue;
                            }
                            boolean hasTime = false;
                            for (Item.ItemOption io : item.itemOptions) {
                                if (io != null && io.optionTemplate != null && io.optionTemplate.id == 9 && io.param > 0) {
                                    hasTime = true;
                                    break;
                                }
                            }
                            if (hasTime) {
                                int pct = ItemService.gI().getPercentTrainArmor(item);
                                if (best == null || pct > bestPct) {
                                    best = item;
                                    bestPct = pct;
                                }
                            }
                        }
                    }
                    this.player.inventory.trainArmor = best;
                    if (best != null && bestPct > 0) {
                        this.tlDame.add(bestPct);
                    }
                }
            } catch (Exception e) {
                Logger.error("Lỗi get giáp tập luyện " + this.player.name + "\n" + e + "\n");
            }
        }
    }

    private void applySprintSystemsBonuses() {
        if (this.player == null || this.player.isBot || this.player.isBoss) {
            return;
        }
        try {
            if (!this.player.isPet) {
                boolean isPvp = this.player.zone != null && this.player.zone.map != null
                        && services.SeasonalPvpService.isSeasonalPvpMap(this.player.zone.map.mapId);
                if (services.CodexService.gI().isEnabled()) {
                    services.CodexService.gI().applyPassiveBonus(this.player, this, isPvp);
                }
                if (services.AscensionService.gI().isEnabled()) {
                    services.AscensionService.AscensionBonuses ab = services.AscensionService.gI().computeBonuses(this.player.id);
                    if (ab != null) {
                        if (ab.hpPct > 0) {
                            this.tlHp.add(ab.hpPct);
                        }
                        if (ab.critBonus > 0) {
                            this.critAdd += ab.critBonus;
                        }
                        if (ab.critDmgPct > 0) {
                            this.tlDameCrit.add(ab.critDmgPct);
                            this.tlSDCM += ab.critDmgPct;
                        }
                        if (ab.tnsmBonusPct > 0) {
                            this.tlTNSM.add(ab.tnsmBonusPct);
                        }
                        if (ab.tlGoldBonus > 0) {
                            this.tlGold += ab.tlGoldBonus;
                        }
                        if (ab.regenPct > 0) {
                            this.tlHpHoi += ab.regenPct;
                        }
                        if (ab.baseCapBonusPct > 0) {
                            this.tlDame.add(ab.baseCapBonusPct);
                        }
                    }
                }
                if (services_dungeon.WorldBossCoopService.gI().isHeroicAuraActive(this.player)) {
                    this.tlHp.add(services_dungeon.WorldBossCoopService.gI().getHeroicMaxHpBonusPct(this.player));
                }
                int cwExp = services_dungeon.ClanWarService.gI().getTerritoryExpBonusPct(this.player);
                if (cwExp > 0) {
                    this.tlTNSM.add(cwExp);
                }
            } else {
                player.Player master = ((player.Pet) this.player).master;
                if (master != null && services.PetEvolutionService.gI().isEnabled()) {
                    services.PetEvolutionService.PetEvolutionState st = services.PetEvolutionService.gI().getOrLoad(master.id);
                    if (st != null) {
                        int evoPct = st.evoTier > 0 ? services.PetEvolutionService.getEvoSpec(st.evoTier).statBonusPct : 0;
                        int pct = evoPct + st.bondLevel;
                        if (pct > 0) {
                            this.tlHp.add(pct);
                            this.tlMp.add(pct);
                            this.tlDame.add(pct);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    public void setBasePoint() {
        setHpMax();
        setHp();
        setMpMax();
        setMp();
        setDame();
        setDef();
        setCrit();
        setHpHoi();
        setMpHoi();
        setLtdb();
        setThoBulma();
        setTinhNhatNguyetAn();
    }

    private void setLtdb() {
        this.islinhthuydanhbac = this.setltdb >= 5;
    }

    private void setThoBulma() {
        this.isThoBulma = (this.player.inventory != null && this.player.inventory.itemsBody != null
                && this.player.inventory.itemsBody.size() > 5
                && this.player.inventory.itemsBody.get(5) != null
                && this.player.inventory.itemsBody.get(5).isNotNullItem()
                && this.player.inventory.itemsBody.get(5).template != null
                && this.player.inventory.itemsBody.get(5).template.id == 584);
    }

    private void setTinhNhatNguyetAn() {
        this.isTinhAn = this.setTinhAn >= 5;
        this.isNhatAn = this.setNhatAn >= 5;
        this.isNguyetAn = this.setNguyetAn >= 5;
    }

    private void setHpHoi() {
        long hpHoiLong = (long) this.hpMax / 100L;
        hpHoiLong += this.hpHoiAdd;

        if (this.tlHpHoi > 100) {
            this.tlHpHoi = 100;
        } else if (this.tlHpHoi < 0) {
            this.tlHpHoi = 0;
        }

        hpHoiLong += ((long) this.hpMax * this.tlHpHoi / 100L);

        if (this.tlHpHoiBanThanVaDongDoi > 100) {
            this.tlHpHoiBanThanVaDongDoi = 100;
        } else if (this.tlHpHoiBanThanVaDongDoi < 0) {
            this.tlHpHoiBanThanVaDongDoi = 0;
        }

        hpHoiLong += ((long) this.hpMax * this.tlHpHoiBanThanVaDongDoi / 100L);
        this.hpHoi = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, hpHoiLong));
    }

    private void setMpHoi() {
        long mpHoiLong = (long) this.mpMax / 100L;
        mpHoiLong += this.mpHoiAdd;

        if (this.tlMpHoi > 100) {
            this.tlMpHoi = 100;
        } else if (this.tlMpHoi < 0) {
            this.tlMpHoi = 0;
        }

        mpHoiLong += ((long) this.mpMax * this.tlMpHoi / 100L);

        if (this.tlMpHoiBanThanVaDongDoi > 100) {
            this.tlMpHoiBanThanVaDongDoi = 100;
        } else if (this.tlMpHoiBanThanVaDongDoi < 0) {
            this.tlMpHoiBanThanVaDongDoi = 0;
        }

        mpHoiLong += (((long) this.mpMax * this.tlMpHoiBanThanVaDongDoi) / 100L);
        this.mpHoi = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, mpHoiLong));
    }

    private void setHpMax() {
        long hpMax = (long) this.hpg + this.hpAdd;

        if (this.tlHp != null) {
            for (Integer tl : new ArrayList<>(this.tlHp)) {
                if (tl != null) {
                    hpMax += (hpMax * tl / 100L);
                }
            }
        }

        // Xử lý set nappa
        if (this.player.setClothes.nappa == 5) {
            hpMax += (hpMax * 80L / 100L);
        }

        if (this.player.setClothes.cadicM >= 2) {
            hpMax += (hpMax * 20L / 100L);

        }
        // Xử lý set worldcup
        if (this.player.setClothes.worldcup == 2) {
            hpMax += (hpMax * 10 / 100L);
        }

        // Xử lý rồng xương
        if (player.itemTime != null && player.itemTime.isUseRX) {
            hpMax += (hpMax * 10L / 100L);
        }

        // Xử lý set nhật ấn
        if (this.isNhatAn) {
            hpMax += (hpMax * 15L / 100L);
        }

        // Xử lý ngọc rồng đen 2 sao
        if (this.player.rewardBlackBall.timeOutOfDateReward[1] > System.currentTimeMillis()) {
            hpMax += (hpMax * RewardBlackBall.R2S_1 / 100L);
        }

        // Xử lý khỉ
        if (this.player.effectSkill.isMonkey) {
            if (!this.player.isPet || (this.player.isPet && ((Pet) this.player).status != Pet.FUSION)) {
                int percent = SkillUtil.getPercentHpMonkey(player.effectSkill.levelMonkey);
                hpMax += (hpMax * percent / 100L);
            }
        }
        // Xử lý pet mabư
        if (this.player.isPet && ((Pet) this.player).typePet == 1 && ConstPlayer.isPorataFusion(((Pet) this.player).master.fusion.typeFusion)) {
            hpMax += (hpMax * 0 / 100L);
        }

        // Xử lý pet Uub, Kid Beer, Kid Jiren
        if (this.player.isPet && (((Pet) this.player).typePet == 2 || ((Pet) this.player).typePet == 3 || ((Pet) this.player).typePet == 4)
                && ConstPlayer.isPorataFusion(((Pet) this.player).master.fusion.typeFusion)) {
            hpMax += (hpMax * 45L / 100L);
        }
        // Xử lý pet Đệ Black
        if (this.player.isPet && ((Pet) this.player).typePet == 5
                && ConstPlayer.isPorataFusion(((Pet) this.player).master.fusion.typeFusion)) {
            hpMax += (hpMax * 25L / 100L);
        }

        // Xử lý phù
        if (this.player.zone != null && MapService.gI().isMapBlackBallWar(this.player.zone.map.mapId)) {
            hpMax *= this.player.effectSkin.xHPKI;
        }

        // Xử lý thức ăn 2
        if (this.player.itemTime != null && this.player.itemTime.isEatMeal2 && this.player.itemTime.iconMeal2 == 8062) {
            hpMax += (hpMax * 5 / 100L);
        }

        // Xử lý gogeta
        if (this.isGogeta) {
            hpMax += (hpMax * 10 / 100L);
        }

        // Phù map mabu
        if (this.player.isPhuHoMapMabu) {
            hpMax += 1_000_000;
        }

        // Xử lý +hp đệ
        if (this.player.fusion.typeFusion != ConstPlayer.NON_FUSION
                && this.player.pet != null && this.player.pet.nPoint != null) {
            hpMax += this.player.pet.nPoint.hpMax;
            if (this.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA5) {
                hpMax += (hpMax * 15L / 100L);
            }
        }

        // Xử lý bổ huyết
        if (this.player.itemTime != null && this.player.itemTime.isUseBoHuyet && !this.player.itemTime.isUseBoHuyet2) {
            hpMax *= 2;
        }

        if (this.player.itemTime != null && this.player.itemTime.isUseNuocMia3) {
            hpMax += hpMax / 10;  // Tăng 10%
        }

        if (this.player.itemTime != null && this.player.itemTime.isUseNuocMia2) {
            hpMax += hpMax / 10;  // Tăng 10%
        }

        if (this.player.itemTime != null && this.player.itemTime.isUseNuocMia1) {
            hpMax += hpMax / 10;  // Tăng 10%
        }

        // Xử lý item sieu cap
        if (this.player.itemTime != null && this.player.itemTime.isUseBoHuyet2) {
            hpMax *= 2.2;
        }

        // Xử lý huýt sáo
        if (!this.player.isPet || (this.player.isPet && ((Pet) this.player).status != Pet.FUSION)) {
            if (this.player.effectSkill.tiLeHPHuytSao != 0) {
                hpMax += (hpMax * this.player.effectSkill.tiLeHPHuytSao / 100L);
            }
        }

        // Xử lý chibi
        if (this.player.effectSkill != null && this.player.effectSkill.isChibi && this.player.typeChibi == 3) {
            hpMax *= 2;
        }

        // Xử lý map lạnh
        if (this.player.zone != null && MapService.gI().isMapCold(this.player.zone.map) && !this.isKhongLanh) {
            hpMax /= 2;
        }

        // Lấy tất cả option danh hiệu
        List<Item.ItemOption> options = BagesTemplate.sendListItemOption(player);

        for (Item.ItemOption opt : options) {
            if (opt.optionTemplate.id == 77) {
                hpMax += (hpMax * opt.param / 100L);
            }
        }

        // Xử lý full set +10 (áp dụng cho cả sư phụ và đệ tử)
        if (this.player.setClothes != null && this.player.setClothes.isFullPlus10) {
            hpMax += (hpMax * 5L / 100L);
        }

        // Buff Rồng Cereal (+50% HP trong 60 phút)
        if (this.player.isPl() && this.player.lastTimeBuffCereal > 0
                && !Util.canDoWithTime(this.player.lastTimeBuffCereal, 3_600_000L)) {
            hpMax += (hpMax * 50L / 100L);
        }

        // Cải trang Red Ribbon (1600 Xên nhí / 629 Fide vàng) mạnh dần theo point_sukien1 (tối đa +20%)
        if (this.player.isPl() && this.player.inventory != null && this.player.inventory.itemsBody.size() > 5) {
            Item ct = this.player.inventory.itemsBody.get(5);
            if (ct != null && ct.isNotNullItem() && (ct.template.id == 1600 || ct.template.id == 629)) {
                int rrBonus = Math.min(20, Math.max(0, this.player.point_sukien1));
                if (rrBonus > 0) {
                    hpMax += (hpMax * rrBonus / 100L);
                }
            }
        }

        if (hpMax > 2_147_483_647) {
            hpMax = 2_147_483_647;
        } else if (hpMax < 0) {
            hpMax = 0;
        }

        this.hpMax = (int) hpMax;
    }

    private void setHp() {
        this.hp = Math.min(this.hp, this.hpMax);
    }

    private void setMpMax() {
        // Tính toán giới hạn mpMax
        long mpMax = (long) this.mpg + this.mpAdd;

        if (this.tlMp != null) {
            for (Integer tl : new ArrayList<>(this.tlMp)) {
                if (tl != null) {
                    mpMax += (mpMax * tl / 100L);
                }
            }
        }
        if (this.isNguyetAn) {
            mpMax += (mpMax * 15L / 100L);
        }

        // Xử lý ngọc rồng đen 6 sao
        if (this.player.rewardBlackBall.timeOutOfDateReward[5] > System.currentTimeMillis()) {
            mpMax += (mpMax * RewardBlackBall.R6S_1 / 100L);
        }

        // Xử lý set worldcup
        if (this.player.setClothes != null && this.player.setClothes.worldcup == 2) {
            mpMax += (mpMax * 10L / 100L);
        }

        // Xử lý pet mabư
        if (this.player.isPet && ((Pet) this.player).typePet == 1
                && ConstPlayer.isPorataFusion(((Pet) this.player).master.fusion.typeFusion)) {
            mpMax += (mpMax * 0 / 100L);
        }

        // Xử lý pet Uub, Kid Beer, Kid Jiren
        if (this.player.isPet && (((Pet) this.player).typePet == 2 || ((Pet) this.player).typePet == 3 || ((Pet) this.player).typePet == 4)
                && ConstPlayer.isPorataFusion(((Pet) this.player).master.fusion.typeFusion)) {
            mpMax += (mpMax * 45L / 100L);
        }
        // Xử lý pet Đệ Black
        if (this.player.isPet && ((Pet) this.player).typePet == 5
                && ConstPlayer.isPorataFusion(((Pet) this.player).master.fusion.typeFusion)) {
            mpMax += (mpMax * 25L / 100L);
        }

        // Xử lý phù
        if (this.player.zone
                != null && MapService.gI()
                        .isMapBlackBallWar(this.player.zone.map.mapId)) {
            mpMax *= this.player.effectSkin.xHPKI;
        }

        // Xử lý gogeta
        if (this.isGogeta) {
            mpMax += (mpMax * 10 / 100L);
        }

        // Phù map mabu
        if (this.player.isPhuHoMapMabu) {
            mpMax += 1_000_000;
        }

        // Xử lý rồng xương
        if (player.itemTime != null && player.itemTime.isUseRX) {
            mpMax += (mpMax * 10L / 100L);
        }

        // Xử lý hợp thể
        if (this.player.fusion.typeFusion != 0
                && this.player.pet != null && this.player.pet.nPoint != null) {
            mpMax += this.player.pet.nPoint.mpMax;
            if (this.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA5) {
                mpMax += (mpMax * 15L / 100L);
            }
        }

        // Xử lý bổ khí
        if (this.player.itemTime != null && this.player.itemTime.isUseBoKhi && !this.player.itemTime.isUseBoKhi2) {
            mpMax *= 2;
        }

        // Xử lý item sieu cap
        if (this.player.itemTime != null && this.player.itemTime.isUseBoKhi2) {
            mpMax *= 2.2;
        }

        // Lấy tất cả option danh hiệu
        List<Item.ItemOption> options = BagesTemplate.sendListItemOption(player);

        for (Item.ItemOption opt : options) {
            if (opt.optionTemplate.id == 103) {
                mpMax += (mpMax * opt.param / 100L);
            }
        }

        // Xử lý full set +10 (áp dụng cho cả sư phụ và đệ tử)
        if (this.player.setClothes != null && this.player.setClothes.isFullPlus10) {
            mpMax += (mpMax * 5L / 100L);
        }

        // Buff Rồng Cereal (+50% KI trong 60 phút)
        if (this.player.isPl() && this.player.lastTimeBuffCereal > 0
                && !Util.canDoWithTime(this.player.lastTimeBuffCereal, 3_600_000L)) {
            mpMax += (mpMax * 50L / 100L);
        }

        // Cải trang Red Ribbon (1600 Xên nhí / 629 Fide vàng) mạnh dần theo point_sukien1 (tối đa +20%)
        if (this.player.isPl() && this.player.inventory != null && this.player.inventory.itemsBody.size() > 5) {
            Item ct = this.player.inventory.itemsBody.get(5);
            if (ct != null && ct.isNotNullItem() && (ct.template.id == 1600 || ct.template.id == 629)) {
                int rrBonus = Math.min(20, Math.max(0, this.player.point_sukien1));
                if (rrBonus > 0) {
                    mpMax += (mpMax * rrBonus / 100L);
                }
            }
        }

        if (mpMax > 2_147_483_647) {
            mpMax = 2_147_483_647;
        } else if (mpMax < 0) {
            mpMax = 0;
        }

        this.mpMax = (int) mpMax;
    }

    private void setMp() {
        this.mp = Math.min(this.mp, this.mpMax);
    }

    public int getHP() {
        return Math.min(this.hp, this.hpMax);
    }

    public void setHP(long hp) {
        if (hp > 0) {
            this.hp = (int) (hp <= this.hpMax ? hp : this.hpMax);
        } else {
            player.setDie();
        }
    }

    public int getMP() {
        return Math.min(this.mp, this.mpMax);
    }

    public void setMP(long mp) {
        if (mp > 0) {
            this.mp = (int) (mp <= this.mpMax ? mp : this.mpMax);
        } else {
            this.mp = 0;
        }
    }

    private void setDame() {
        long dame = (long) this.dameg + this.dameAdd;

        if (this.tlDame != null) {
            for (Integer tl : new ArrayList<>(this.tlDame)) {
                if (tl != null) {
                    dame += (dame * tl / 100L);
                }
            }
        }
        // Xử lý pet mabư
        if (this.player.isPet && ((Pet) this.player).typePet == 1 && ConstPlayer.isPorataFusion(((Pet) this.player).master.fusion.typeFusion)) {
            dame += (dame * 0 / 100L);
        }

        // Xử lý pet Uub, Kid Beer, Kid Jiren
        if (this.player.isPet && (((Pet) this.player).typePet == 2 || ((Pet) this.player).typePet == 3 || ((Pet) this.player).typePet == 4)
                && ConstPlayer.isPorataFusion(((Pet) this.player).master.fusion.typeFusion)) {
            dame += (dame * 35L / 100L);
        }
        // Xử lý pet Đệ Black
        if (this.player.isPet && ((Pet) this.player).typePet == 5
                && ConstPlayer.isPorataFusion(((Pet) this.player).master.fusion.typeFusion)) {
            dame += (dame * 20L / 100L);
        }

        // Xử lý set tinh ấn
        if (this.isTinhAn) {
            dame += (dame * 15L / 100L);
        }

        // Xử lý thức ăn
        if (!this.player.isPet && this.player.itemTime != null && this.player.itemTime.isEatMeal || this.player.isPet && this.player.itemTime != null && ((Pet) this.player).master.itemTime.isEatMeal) {
            dame += (dame * 10 / 100L);
        }

        // Xử lý thức ăn 2
        if (this.player.itemTime != null && this.player.itemTime.isEatMeal2 && this.player.itemTime.iconMeal2 == 8060) {
            dame += (dame * 5 / 100L);
        }

        if (this.player.setClothes.nail >= 2) {
            this.tlDameCrit.add(10);
            this.tlSDCM += 10;
        }
        if (this.player.setClothes.thanHuyDiet >= 2) {
            boolean inSeasonalPvp = services.SeasonalPvpService.isEnabled()
                    && this.player.zone != null && this.player.zone.map != null
                    && services.SeasonalPvpService.isSeasonalPvpMap(this.player.zone.map.mapId);
            int thdCritBonus = inSeasonalPvp
                    ? services.SeasonalPvpService.getPvpAdjustedThdCritBonusPct(this.player.setClothes.thanHuyDiet)
                    : (this.player.setClothes.thanHuyDiet >= 4 ? 25 : 15);
            if (thdCritBonus > 0) {
                this.tlDameCrit.add(thdCritBonus);
                this.tlSDCM += thdCritBonus;
            }
        }
//        if (this.player.setClothes.gohan == 5) {
//            this.tlGold += 50; // Handled in Mob.Ntaivang to avoid double-counting.
//        }
        // Xử lý thức ăn 2
        if (this.player.itemTime != null && this.player.itemTime.isEatMeal2 && this.player.itemTime.iconMeal2 == 8061) {
            this.tlDameCrit.add(5);
            this.tlSDCM += 5;
        }

        if (this.player.itemTime != null && this.player.itemTime.isUseNuocMia3) {
            this.tlDameCrit.add(10);
            this.tlSDCM += 10;
        }

        // Xử lý cuồng nộ
        if (this.player.itemTime != null && this.player.itemTime.isUseCuongNo && !this.player.itemTime.isUseCuongNo2) {
            dame *= 2;
        }
        if (this.player.itemTime != null && this.player.itemTime.isUseNuocMia3) {
            dame += dame / 10; // tăng 10%
        }
        if (this.player.itemTime != null && this.player.itemTime.isUseCuongNo2) {
            dame *= 2.2;
        }

        // Xử lý ngọc rồng đen 1 sao
        if (this.player.rewardBlackBall.timeOutOfDateReward[0] > System.currentTimeMillis()) {
            dame += (dame * RewardBlackBall.R1S_2 / 100L);
        }

        // Xử lý set worldcup
        if (this.player.setClothes.worldcup == 2) {
            dame += (dame * 10 / 100L);
        }

        // Xử lý gogeta
        if (this.isGogeta) {
            dame += (dame * 10 / 100L);
        }

        // Phù map mabu
        if (this.player.isPhuHoMapMabu) {
            dame += 10_000;
        }

        // Xử lý rồng xương
        if (player.itemTime != null && player.itemTime.isUseRX) {
            dame += (dame * 10L / 100L);
        }

        // Xử lý phù
        if (this.player.zone != null && MapService.gI().isMapBlackBallWar(this.player.zone.map.mapId)) {
            dame *= this.player.effectSkin.xDame;
        }

        // Xử lý hợp thể
        if (this.player.fusion.typeFusion != 0
                && this.player.pet != null && this.player.pet.nPoint != null) {
            dame += this.player.pet.nPoint.dame;
            if (this.player.fusion.typeFusion == ConstPlayer.HOP_THE_PORATA5) {
                dame += (dame * 15L / 100L);
            }
        }

        // Lấy tất cả option danh hiệu
        List<Item.ItemOption> options = BagesTemplate.sendListItemOption(player);

        for (Item.ItemOption opt : options) {
            if (opt.optionTemplate.id == 50) {
                dame += (dame * opt.param / 100L);
            }
        }

        // Xử lý khỉ
        if (this.player.effectSkill.isMonkey) {
            if (!this.player.isPet || (this.player.isPet && ((Pet) this.player).status != Pet.FUSION)) {
                int percent = SkillUtil.getPercentDameMonkey(player.effectSkill.levelMonkey);
                dame += (dame * percent / 100L);
            }
        }
        int totalPercent = 0;
        for (Item.ItemOption opt : options) {
            if (opt.optionTemplate.id == 117) {
                tlSexyDame += opt.param;
            }
        }

        // Sức đánh đẹp
        dame += (dame * tlSexyDame / 100L);

        // Xử lý giảm dame (giữ trần giảm tối đa 90% tránh SĐ về 0 khi cộng dồn nhiều nguồn)
        int clampedSubSD = Math.max(0, Math.min(90, this.tlSubSD));
        dame -= (dame * clampedSubSD / 100L);

        // Xử lý map cold
        if (this.player.zone != null && MapService.gI().isMapCold(this.player.zone.map) && !this.isKhongLanh) {
            dame /= 2;
        }

        // Xử lý full set +10 (áp dụng cho cả sư phụ và đệ tử)
        if (this.player.setClothes != null && this.player.setClothes.isFullPlus10) {
            dame += (dame * 5L / 100L);
        }

        // Buff Rồng Cereal (+50% Sức đánh trong 60 phút)
        if (this.player.isPl() && this.player.lastTimeBuffCereal > 0
                && !Util.canDoWithTime(this.player.lastTimeBuffCereal, 3_600_000L)) {
            dame += (dame * 50L / 100L);
        }

        // Buff Đậu Vàng (+5% Sức đánh trong 10 giây)
        if (this.player.isPl() && this.player.lastTimeBuffGoldenPea > 0
                && !Util.canDoWithTime(this.player.lastTimeBuffGoldenPea, 10_000L)) {
            dame += (dame * 5L / 100L);
        }

        // Cải trang Red Ribbon (1600 Xên nhí / 629 Fide vàng) mạnh dần theo point_sukien1 (tối đa +20%)
        if (this.player.isPl() && this.player.inventory != null && this.player.inventory.itemsBody.size() > 5) {
            Item ct = this.player.inventory.itemsBody.get(5);
            if (ct != null && ct.isNotNullItem() && (ct.template.id == 1600 || ct.template.id == 629)) {
                int rrBonus = Math.min(20, Math.max(0, this.player.point_sukien1));
                if (rrBonus > 0) {
                    dame += (dame * rrBonus / 100L);
                }
            }
        }

        // Divine Ascension 120B active buff/debuff modifiers
        if (this.player.effectSkill != null) {
            if (this.player.effectSkill.isUiReflex) {
                dame += dame * 25L / 100L;
            }
            if (this.player.effectSkill.isHakaiOverdrive) {
                dame += dame * 40L / 100L;
            }
            if (this.player.effectSkill.isAngelSealed) {
                dame -= dame * 20L / 100L;
            }
        }

        if (dame > 2_147_483_647) {
            dame = 2_147_483_647;
        } else if (dame < 0) {
            dame = 0;
        }

        this.dame = (int) dame;
    }

    public void setDame(long dame) {
        if (dame > 0) {
            this.dame = (int) (dame <= this.dame ? dame : this.dame);
        } else {
            this.dame = 0;
        }
    }

    private void setDef() {
        long defVal = (long) this.defg * 4L + this.defAdd;
        if (this.player.itemTime != null && this.player.itemTime.isUseNuocMia3) {
            defVal += defVal * 10L / 100L;
        }
        if (this.player.effectSkill != null) {
            if (this.player.effectSkill.isAngelSealed) {
                defVal -= defVal * 25L / 100L;
            }
            if (this.player.effectSkill.isBlackHoleDebuff) {
                defVal -= defVal * 35L / 100L;
            }
        }
        this.def = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, defVal));
    }

    private void setCrit() {
        this.crit = this.critg;
        this.crit += this.critAdd;
        this.crit += this.critdragon;
        //biến khỉ
        if (this.player.effectSkill.isMonkey) {
            this.crit = 110;
        }
        if (this.player.itemTime != null && this.player.itemTime.isUseNuocMia2) {
            this.crit += 10;
        }

        if (player.setClothes.thanVuTruKaio >= 2) {
            this.crit += 15;
        }
        if (player.setClothes.thanHuyDiet >= 2) {
            this.crit += 5;
        }
        if (this.player.effectSkill != null && this.player.effectSkill.isHakaiOverdrive) {
            this.crit += 25;
            int ls = 15;
            if (this.player.playerIntrinsic != null && this.player.playerIntrinsic.intrinsic != null
                    && this.player.playerIntrinsic.intrinsic.id == 34) {
                ls += this.player.playerIntrinsic.intrinsic.param1;
            }
            this.tlHutHp = (short) Math.min(100, this.tlHutHp + ls);
        }
    }

    private void resetPoint() {
        this.voHieuChuong = 0;
        this.hpAdd = 0;
        this.mpAdd = 0;
        this.dameAdd = 0;
        this.defAdd = 0;
        this.critAdd = 0;
        this.tlHp.clear();
        this.tlMp.clear();
        this.tlDef.clear();
        this.tlDame.clear();
        this.tlDameCrit.clear();
        this.tlDameAttMob.clear();
        this.tlSDCM = 0;
        this.tlHpHoiBanThanVaDongDoi = 0;
        this.tlMpHoiBanThanVaDongDoi = 0;
        this.hpHoi = 0;
        this.mpHoi = 0;
        this.mpHoiCute = 0;
        this.tlHpHoi = 0;
        this.tlMpHoi = 0;
        this.tlHutHp = 0;
        this.tlHutMp = 0;
        this.tlHutHpMob = 0;
        this.tlHutHpMpXQ = 0;
        this.tlPST = 0;
        this.tlTNSM.clear();
        this.tlDameAttMob.clear();
        this.tlGold = 0;
        this.tlNeDon = 0;
        this.tlNeDonXinbato = 0;
        this.tlBom = 0;
        this.tlGiap = 0;
        this.tlxgcc = 0;
        this.tlxgc = 0;
        this.tlchinhxac = 0;
        this.tlTNSMPet = 0;
        this.xChuong = 0;
        this.setltdb = 0;
        this.setTinhAn = 0;
        this.setNhatAn = 0;
        this.setNguyetAn = 0;
        this.tlSexyDame = 0;
        this.tlSubSD = 0;
        this.tlHpGiamODo = 0;
        this.tlSpeed = 0;
        this.teleport = false;
        this.wearingVoHinh = false;
        this.isKhongLanh = false;
        this.khangTDHS = false;
        this.isTanHinh = false;
        this.isHoaDa = false;
        this.isLamCham = false;
        this.isDoSPL = false;
        this.isThoBulma = false;
    }

    public void addHp(long hp) {
        if (hp > 0) {
            long potentialHp = (long) this.hp + hp;
            if (potentialHp > this.hpMax) {
                this.hp = this.hpMax;
            } else {
                this.hp = (int) Math.min(potentialHp, 2_147_483_647);
            }
        }
    }

    public void addMp(long mp) {
        long potentialMp = this.mp + mp;

        if (potentialMp > this.mpMax) {
            this.mp = this.mpMax;
        } else if (potentialMp < 0) {
            this.mp = 0;
        } else {
            this.mp = (int) potentialMp;
        }
    }

    public void setHp(long hp) {
        if (hp < 0) {
            this.hp = 0;
        } else {
            this.hp = (int) Math.min(hp, 2_147_483_647);
        }
    }

    public void setMp(long mp) {
        if (mp < 0) {
            this.mp = 0;
        } else {
            this.mp = (int) Math.min(mp, 2_147_483_647);
        }
    }

    private void setIsCrit() {
        if (intrinsic != null && intrinsic.id == 25
                && this.getCurrPercentHP() <= intrinsic.param1) {
            isCrit = true;
        } else if (isCrit100) {
            isCrit100 = false;
            isCrit = true;
        } else {
            isCrit = Util.isTrue(this.crit, ConstRatio.PER100);
        }
    }

    public int getDameAttack(boolean isAttackMob) {
        return getDameAttack(isAttackMob, null);
    }

    public int getDameAttack(boolean isAttackMob, Skill skillOverride) {
        setIsCrit();
        long dameAttack = this.dame;
        intrinsic = this.player.playerIntrinsic.intrinsic;
        percentDameIntrinsic = 0;
        int percentDameSkill = 0;
        int percentXDame = 0;
        Skill skillSelect = (skillOverride != null && skillOverride.template != null)
                ? skillOverride
                : player.playerSkill.skillSelect;
        if (skillSelect == null || skillSelect.template == null) {
            return 0;
        }
        if (skillSelect.template.id != Skill.DICH_CHUYEN_TUC_THOI && isCritTele) {
            isCrit = true;
            isCritTele = false;
        }
        switch (skillSelect.template.id) {
            case Skill.DRAGON:
                if (intrinsic.id == 1) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                break;
            case Skill.KAMEJOKO:
                if (intrinsic.id == 2) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.songoku == 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.GALICK:
                if (intrinsic.id == 16) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.kakarot == 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.ANTOMIC:
                if (intrinsic.id == 17) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                break;
            case Skill.TU_SAT:
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.cadicM == 4) {
                    percentXDame = 20;
                } else if (this.player.setClothes.cadicM == 5) {
                    percentXDame = 50;
                }
                break;
            case Skill.DEMON:
                if (intrinsic.id == 8) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                break;
            case Skill.MASENKO:
                if (intrinsic != null && intrinsic.id == 9) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.nail == 5) {
                    percentXDame = 80;
                }
                break;

            case Skill.SUPER_KAME:
            case Skill.LIEN_HOAN_CHUONG:
                percentDameSkill = skillSelect.damage;
                break;

            case Skill.LIEN_HOAN:
                if (intrinsic.id == 13) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.ocTieu == 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.KAIOKEN:
                percentDameSkill = skillSelect.damage;
                if (player.setClothes.thanVuTruKaio == 5) {
                    percentXDame = 30;
                }
                break;
            case Skill.DICH_CHUYEN_TUC_THOI:
                isCrit = true;
                isCritTele = true;
                dameAttack = Util.nextInt((int) (int) Math.min(2_147_483_647L, (dameAttack - (dameAttack / 100 * 5))),
                        (int) (int) Math.min(2_147_483_647L, (dameAttack + (dameAttack / 100 * 5))));
                break;
            case Skill.MAKANKOSAPPO:
                percentDameSkill = skillSelect.damage;
                int dameSkill = (int) Math.min(2_147_483_647L, (long) this.mpMax * percentDameSkill / 100);
                if (this.player.setClothes.picolo == 5) {
                    dameSkill = (int) Math.min(2_147_483_647L, (long) dameSkill * 2L);
                }
                return dameSkill;
            case Skill.QUA_CAU_KENH_KHI:
                long hpmob = 0;
                long hppl = 0;
                if (this.player.zone != null) {
                    for (Mob mob : this.player.zone.mobs) {
                        if (!mob.isDie()
                                && Util.getDistance(this.player, mob) <= SkillUtil.getRangeQCKK(this.player.playerSkill.skillSelect.point)) {
                            hpmob += mob.point.hp;
                        }
                    }

                    for (Player pl : this.player.zone.getHumanoids()) {
                        if (!pl.isDie() && this.player.id != pl.id
                                && Util.getDistance(this.player, pl) <= SkillUtil.getRangeQCKK(this.player.playerSkill.skillSelect.point)) {
                            hppl += pl.nPoint.hp;
                        }
                    }
                }

                long dameqckk = (hpmob * 10 / 100) + (hppl * 10 / 100) + (long) this.dame * 10L;

                if (this.player.setClothes.kirin == 5) {
                    dameqckk *= 2;
                }

                dameqckk = dameqckk + (Util.nextInt(-5, 5) * dameqckk / 100);
                if (dameqckk > 2_147_483_647) {
                    dameqckk = 2_147_483_647;
                }
                return (int) dameqckk;
            case Skill.DE_TRUNG:
                if (player.setClothes.pikkoroDaimao == 5) {
                    dameAttack *= 4;
                }
                if (dameAttack > 2_147_483_647) {
                    dameAttack = 2_147_483_647;
                }
                return (int) dameAttack;
            // === Thien Su (nclass 3) ===
            case Skill.QUYEN_TRUONG_TRAM:
                if (intrinsic != null && intrinsic.id == 26) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.merus >= 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.THANH_QUANG_CHUONG:
                if (intrinsic != null && intrinsic.id == 27) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.daiThienSu >= 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.VONG_HAO_QUANG_PHONG_AN:
                percentDameSkill = skillSelect.damage;
                break;
            case Skill.THAP_NHI_VU_TRU_TRAN:
                percentDameSkill = skillSelect.damage;
                if (this.player.effectSkill != null && this.player.effectSkill.isUiReflex) {
                    double sec = this.player.effectSkill.getUiChargeSeconds();
                    percentXDame = (int) Math.min(250, Math.round(sec * 8.3));
                }
                break;
            case Skill.THIEN_PHAT_DAI_THIEN_SU:
                if (intrinsic != null && intrinsic.id == 31) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.daiThienSu >= 5) {
                    percentXDame = 100;
                }
                break;
            // === Than Huy Diet (nclass 4) ===
            case Skill.LOAN_VU_MA_TRAO:
                if (intrinsic != null && intrinsic.id == 32) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.toppoHakaishin >= 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.LIEN_HOAN_DAN_HAKAI:
                if (intrinsic != null && intrinsic.id == 33) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.beerus >= 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.HO_DEN_TRONG_LUC:
                if (intrinsic != null && intrinsic.id == 35) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                break;
            case Skill.MUA_THIEN_THACH_DIET_THE:
                if (intrinsic != null && intrinsic.id == 36) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.toppoHakaishin >= 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.BUNG_TAY_XOA_SO:
                percentDameSkill = skillSelect.damage;
                break;
            case Skill.THIEN_HA_HUY_DIET_CAU:
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.beerus >= 5) {
                    percentXDame = 100;
                }
                break;
            case Skill.HAKAI_TUYET_DIET:
                if (intrinsic != null && intrinsic.id == 37) {
                    percentDameIntrinsic = intrinsic.param1;
                }
                percentDameSkill = skillSelect.damage;
                if (this.player.setClothes.ultraEgo >= 5) {
                    percentXDame = 50;
                }
                break;
        }

        if (intrinsic.id == 18 && this.player.effectSkill.isMonkey) {
            percentDameIntrinsic = intrinsic.param1;
        }

        if (percentDameSkill
                != 0) {
            dameAttack = dameAttack * percentDameSkill / 100;
        }

        dameAttack += (dameAttack * percentDameIntrinsic / 100);
        dameAttack += (dameAttack * dameAfter / 100);
        if (this.player.effectSkill != null && this.player.effectSkill.isDameBuff && tlSexyDame
                == 0) {
            int tiLeDame = this.player.effectSkill.tileDameBuff;
            dameAttack += (dameAttack * tiLeDame / 100L);
        }
        if (isAttackMob) {
            if (this.tlDameAttMob != null) {
                for (Integer tl : new ArrayList<>(this.tlDameAttMob)) {
                    if (tl != null) {
                        dameAttack += (dameAttack * tl / 100L);
                    }
                }
            }
            if (this.player.isPet && ((Pet) this.player).master != null && ((Pet) this.player).master.charms != null
                    && ((Pet) this.player).master.charms.tdDeTu > System.currentTimeMillis()) {
                dameAttack *= 2;
            }
        }

        dameAfter = 0;

        if (isCrit) {
            dameAttack *= 2;
            dameAttack += (dameAttack * tlSDCM / 100);
        }

        dameAttack += ((long) dameAttack * percentXDame / 100);

        long tempDameAttack = (long) (dameAttack / 100L * 5L);
        if (tempDameAttack
                <= 0) {
            tempDameAttack = 1;
        } else if (tempDameAttack > Integer.MAX_VALUE) {
            tempDameAttack = Integer.MAX_VALUE;
        }
        dameAttack += (long) (Util.getOne(
                -1, 1) * Util.nextInt((int) tempDameAttack
                ) + 1);

        if (player.effectSkin != null && player.effectSkin.isXChuong && (skillSelect.template.id == Skill.KAMEJOKO || skillSelect.template.id == Skill.ANTOMIC || skillSelect.template.id == Skill.MASENKO)) {
            dameAttack *= xChuong;
            player.effectSkin.isXDame = true;
            player.effectSkin.isXChuong = false;
            player.effectSkin.lastTimeXChuong = System.currentTimeMillis();
        }

        if (dameAttack > 2_147_483_647) {
            dameAttack = 2_147_483_647;
        } else if (dameAttack < 0) {
            dameAttack = 0;
        }
        return (int) dameAttack;
    }

    public int getCurrPercentHP() {
        if (this.hpMax == 0) {
            return 100;
        }
        return (int) ((long) this.hp * 100 / this.hpMax);
    }

    public int getCurrPercentMP() {
        if (this.mpMax <= 0) {
            return 0;
        }
        return (int) ((long) this.mp * 100 / this.mpMax);
    }

    public void setFullHpMp() {
        this.hp = this.hpMax;
        this.mp = this.mpMax;
    }

    public void subHP(long sub) {
        if (sub <= 0) {
            return;
        }
        if (this.hp <= 0 || sub >= this.hp) {
            this.hp = 0;
            this.setHp(0);
            return;
        }
        this.hp -= (int) sub;
    }

    public void subMP(long sub) {
        long next = (long) this.mp - sub;
        this.mp = (int) Math.max(0L, Math.min(Integer.MAX_VALUE, next));
    }

    public long calSucManhTiemNang(long tiemNang) {
        if (power < getPowerLimit()) {
            if (this.tlTNSM != null) {
                for (Integer tl : new ArrayList<>(this.tlTNSM)) {
                    if (tl != null) {
                        tiemNang += (tiemNang * tl / 100L);
                    }
                }
            }
            long tn = tiemNang;
            if (this.player.charms != null) {
                if (this.player.charms.tdTriTue > System.currentTimeMillis()) {
                    tiemNang += tn;
                }
                if (this.player.charms.tdTriTue3 > System.currentTimeMillis()) {
                    tiemNang += tn * 3;
                }
                if (this.player.charms.tdTriTue4 > System.currentTimeMillis()) {
                    tiemNang += tn * 4;
                }
            }
            if (this.player.timevip > System.currentTimeMillis()) {
                tiemNang += tn * 3;
            }
            if (this.player.effectSkill != null && this.player.effectSkill.isChibi && this.player.typeChibi == 2) {
                tiemNang += tn * 2;
            }
            if (this.player.getSession() != null && this.player.getSession().vip > 0 || this.player.isPet
                    && ((Pet) this.player).master != null && ((Pet) this.player).master.getSession() != null
                    && ((Pet) this.player).master.getSession().vip > 0) {
                tiemNang += tn * 3;
            }
            if (this.player.itemTime != null && this.player.itemTime.isUseDK) {
                tiemNang += tn * 2;
            }
            boolean hasZoneMap = this.player.zone != null && this.player.zone.map != null;
            if (hasZoneMap && player.zone.map.mapId >= 135 && player.zone.map.mapId <= 138) {
                if (this.player.itemTime != null && this.player.itemTime.isUseKhoBauX2) {
                    tiemNang += tn * 2;
                }
            }
            if (this.player.satellite != null && this.player.satellite.isIntelligent) {
                tiemNang += tn / 5;
            }
            if (this.intrinsic != null && this.intrinsic.id == 24) {
                tiemNang += (tiemNang * this.intrinsic.param1 / 100L);
            }
            if (this.power >= 60_000_000_000L) {
                tiemNang -= (tiemNang * 80L / 100L);
            }
            if (this.player.isPet && ((Pet) this.player).master != null) {
                if (((Pet) this.player).master.itemTime != null && ((Pet) this.player).master.itemTime.isUseBuaSanta) {
                    tiemNang += tn * 2;
                }
                if (((Pet) this.player).master.nPoint != null && ((Pet) this.player).master.nPoint.tlTNSMPet > 0) {
                    tiemNang += tn * ((Pet) this.player).master.nPoint.tlTNSMPet / 100L;
                }
            }
            if (hasZoneMap && MapService.gI().isMapNguHanhSon(this.player.zone.map.mapId)) {
                tiemNang *= 1;
            }
            if (hasZoneMap && MapService.gI().AllMap(this.player.zone.map.mapId)) {
                //  tiemNang *= 10; //x x3 tiềm năng toàn server
            }
            if (hasZoneMap && MapService.gI().isMapBanDoKhoBau(this.player.zone.map.mapId)) {
                tiemNang *= 1.5;
            }
            if (this.player.cFlag != 0) {
                if (this.player.cFlag == 8) {
                    tiemNang += ((long) tiemNang * 10 / 100);
                } else {
                    tiemNang += ((long) tiemNang * 5 / 100);
                }
            }
            tiemNang *= Manager.RATE_EXP_SERVER;
            tiemNang = calSubTNSM(tiemNang);
            try {
                if (services.ComebackBoostService.gI().isEnabled()) {
                    tiemNang = services.ComebackBoostService.gI().applyTnsmBoost(this.player, tiemNang);
                }
            } catch (Exception ignored) {
            }
            if (tiemNang <= 0) {
                tiemNang = 1;
            }
        } else {
            tiemNang = 10;
        }
        return tiemNang;
    }

    public long calSubTNSM(long tiemNang) {
        if (power >= 90_000_000_000L) {
            tiemNang /= 100;
        } else if (power >= 80_000_000_000L) {
            tiemNang /= 90;
        } else if (power >= 60_000_000_000L) {
            tiemNang /= 50;
        } else if (power >= 50_000_000_000L) {
            tiemNang /= 40;
        } else if (power >= 40_000_000_000L) {
            tiemNang /= 30;
        }
        return tiemNang;
    }

    public short getTileHutHp(boolean isMob) {
        if (isMob) {
            return (short) (this.tlHutHp + this.tlHutHpMob);
        } else {
            return this.tlHutHp;
        }
    }

    public short getTiLeHutMp() {
        return this.tlHutMp;
    }

    public int subDameInjureWithDeff(long dame) {
        if (dame < 0) {
            return 1;
        }
        long def = this.def;
        if (def > 0) {
            if (dame < def) {
                return 1;
            }
            dame -= def;
        } else if (def < 0) {
            if (dame > Long.MAX_VALUE + def) {
                return Integer.MAX_VALUE;
            }
            dame -= def;
        }
        if (dame > Integer.MAX_VALUE) {
            dame = Integer.MAX_VALUE;
        }
        return (int) dame;
    }

    /*------------------------------------------------------------------------*/
    public boolean canOpenPower() {
        return this.power >= getPowerLimit();
    }

    public long getPowerLimit() {
        switch (limitPower) {
            case 0:
                return 17999999999L;
            case 1:
                return 19999999999L;
            case 2:
                return 24999999999L;
            case 3:
                return 29999999999L;
            case 4:
                return 39999999999L;
            case 5:
                return 50010000000L;
            case 6:
                return 60010000000L;
            case 7:
                return 70010000000L;
            case 8:
                return 80010000000L;
            case 9:
                return 90010000000L;
            case 10:
                return 100_000_000_000L;
            case 11:
                return 110_000_000_000L;
            case 12:
                return 120_000_000_000L;
            default:
                return 0;
        }
    }

    public long getPowerNextLimit() {
        switch (limitPower + 1) {
            case 0:
                return 17999999999L;
            case 1:
                return 19999999999L;
            case 2:
                return 24999999999L;
            case 3:
                return 29999999999L;
            case 4:
                return 39999999999L;
            case 5:
                return 50010000000L;
            case 6:
                return 60010000000L;
            case 7:
                return 70010000000L;
            case 8:
                return 80010000000L;
            case 9:
                return 90010000000L;
            case 10:
                return 100_000_000_000L;
            case 11:
                return 110_000_000_000L;
            case 12:
                return 120_000_000_000L;
            default:
                return 0;
        }
    }

    public int getHpMpLimit() {
        int baseLimit = switch (limitPower) {
            case 0 -> 220000;
            case 1 -> 240000;
            case 2 -> 300000;
            case 3 -> 350000;
            case 4 -> 400000;
            case 5 -> 450000;
            case 6 -> 500000;
            case 7 -> 525000;
            case 8 -> 550000;
            case 9 -> 575000;
            case 10 -> 600_000;
            case 11 -> 650_000;
            case 12 -> 700_000;
            default -> 0;
        };
        if (this.player != null && this.player.isPet) {
            byte tp = ((Pet) this.player).typePet;
            if (tp == 2 || tp == 3 || tp == 4) {
                return Math.max(baseLimit, 1_000_000);
            }
            if (tp == 5) {
                return Math.max(baseLimit, 700_000);
            }
        }
        return baseLimit;
    }

    public int getDameLimit() {
        int baseLimit = switch (limitPower) {
            case 0 -> 11000;
            case 1 -> 12000;
            case 2 -> 15000;
            case 3 -> 18000;
            case 4 -> 20000;
            case 5 -> 22000;
            case 6 -> 24000;
            case 7 -> 24500;
            case 8 -> 25000;
            case 9 -> 26000;
            case 10 -> 26_500;
            case 11 -> 27_000;
            case 12 -> 28_000;
            default -> 0;
        };
        if (this.player != null && this.player.isPet) {
            byte tp = ((Pet) this.player).typePet;
            if (tp == 2 || tp == 3 || tp == 4) {
                return Math.max(baseLimit, 40_000);
            }
            if (tp == 5) {
                return Math.max(baseLimit, 28_000);
            }
        }
        return baseLimit;
    }

    public short getDefLimit() {
        short baseLimit = switch (limitPower) {
            case 0 -> 550;
            case 1 -> 600;
            case 2 -> 700;
            case 3 -> 800;
            case 4 -> 1000;
            case 5 -> 1200;
            case 6 -> 1400;
            case 7 -> 1500;
            case 8 -> 1600;
            case 9 -> 1800;
            case 10 -> 1800;
            case 11 -> 1850;
            case 12 -> 1900;
            default -> 0;
        };
        if (this.player != null && this.player.isPet) {
            byte tp = ((Pet) this.player).typePet;
            if (tp == 2 || tp == 3 || tp == 4) {
                return (short) Math.max(baseLimit, 2_200);
            }
            if (tp == 5) {
                return (short) Math.max(baseLimit, 1_200);
            }
        }
        return baseLimit;
    }

    public byte getCritLimit() {
        switch (limitPower) {
            case 0:
                return 1;
            case 1:
                return 2;
            case 2:
                return 3;
            case 3:
                return 4;
            case 4:
                return 5;
            case 5:
                return 6;
            case 6:
                return 7;
            case 7:
                return 8;
            case 8:
                return 9;
            case 9:
                return 10;
            case 10:
                return 15;
            case 11:
                return 16;
            case 12:
                return 17;
            default:
                return 0;
        }
    }

    public void powerUp(long power) {
        this.power += power;
        TaskService.gI().checkDoneTaskPower(player, this.power);
    }

    public void tiemNangUp(long tiemNang) {
        this.tiemNang += tiemNang;
    }

    public void increasePoint(byte type, short point) {
        if (point <= 0 || point > 1000) {
            return;
        }
        long tiemNangUse;
        if (type == 0) {
            long pointHp = (long) point * 20L;
            tiemNangUse = (long) point * (2L * ((long) this.hpg + 1000L) + pointHp - 20L) / 2L;
            if (tiemNangUse < 0) {
                Service.gI().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
                return;
            }
            if (((long) this.hpg + pointHp) <= getHpMpLimit()) {
                if (doUseTiemNang(tiemNangUse)) {
                    hpg += (int) pointHp;
                }
            } else {
                Service.gI().sendThongBaoOK(player, "Vui lòng mở giới hạn sức mạnh");
                return;
            }
        }
        if (type == 1) {
            long pointMp = (long) point * 20L;
            tiemNangUse = (long) point * (2L * ((long) this.mpg + 1000L) + pointMp - 20L) / 2L;
            if (tiemNangUse < 0) {
                Service.gI().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
                return;
            }
            if (((long) this.mpg + pointMp) <= getHpMpLimit()) {
                if (doUseTiemNang(tiemNangUse)) {
                    mpg += (int) pointMp;
                }
            } else {
                Service.gI().sendThongBaoOK(player, "Vui lòng mở giới hạn sức mạnh");
                return;
            }
        }
        if (type == 2) {
            TaskService.gI().checkDoneTaskNangCS(player);
            long sumDameCost = (long) point * (2L * (long) this.dameg + (long) point - 1L) / 2L;
            if (sumDameCost < 0 || sumDameCost > Long.MAX_VALUE / 100L) {
                Service.gI().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
                return;
            }
            tiemNangUse = sumDameCost * 100L;
            if (((long) this.dameg + point) <= getDameLimit()) {
                if (doUseTiemNang(tiemNangUse)) {
                    dameg += point;
                }
                TaskService.gI().checkDoneTaskNangCS(player);
            } else {
                Service.gI().sendThongBaoOK(player, "Vui lòng mở giới hạn sức mạnh");
                return;
            }
        }
        if (type == 3) {
            if (((long) this.defg + point) <= getDefLimit()) {
                tiemNangUse = 0L;
                for (int i = 0; i < point; i++) {
                    try {
                        long levelCost = Math.multiplyExact((long) this.defg + i + 5L, 100_000L);
                        tiemNangUse = Math.addExact(tiemNangUse, levelCost);
                    } catch (ArithmeticException ex) {
                        Service.gI().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
                        return;
                    }
                }
                if (tiemNangUse < 0) {
                    Service.gI().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
                    return;
                }
                if (doUseTiemNang(tiemNangUse)) {
                    defg += point;
                }
            } else {
                Service.gI().sendThongBaoOK(player, "Vui lòng mở giới hạn sức mạnh");
                return;
            }
        }
        if (type == 4) {
            if (((long) this.critg + point) <= getCritLimit()) {
                long levelCost = 50_000_000L;
                for (int i = 0; i < this.critg; i++) {
                    if (levelCost > Long.MAX_VALUE / 5L) {
                        Service.gI().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
                        return;
                    }
                    levelCost *= 5L;
                }
                tiemNangUse = 0L;
                for (int i = 0; i < point; i++) {
                    try {
                        tiemNangUse = Math.addExact(tiemNangUse, levelCost);
                    } catch (ArithmeticException ex) {
                        Service.gI().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
                        return;
                    }
                    if (i < point - 1) {
                        if (levelCost > Long.MAX_VALUE / 5L) {
                            Service.gI().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
                            return;
                        }
                        levelCost *= 5L;
                    }
                }
                if (tiemNangUse < 0) {
                    Service.gI().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
                    return;
                }
                if (doUseTiemNang(tiemNangUse)) {
                    critg += point;
                }
            } else {
                Service.gI().sendThongBaoOK(player, "Vui lòng mở giới hạn sức mạnh");
                return;
            }
        }
        Service.gI().point(player);
    }

    private boolean doUseTiemNang(long tiemNang) {
        if (tiemNang < 0) {
            return false;
        }
        if (this.tiemNang < tiemNang) {
            Service.gI().sendThongBaoOK(player, "Bạn không đủ tiềm năng");
            return false;
        }
        if (this.tiemNang >= tiemNang && this.tiemNang - tiemNang >= 0) {
            this.tiemNang -= tiemNang;
            TaskService.gI().checkDoneTaskUseTiemNang(player);
            return true;
        }
        return false;
    }

    public long getFullTN() {
        long tnhp = 0, tnki = 0, tnsd = 0, tng = 0, tncm = 0;

        if (hpg > 0) {
            tnhp = (((hpg / 20L) * (50L + (50L + (hpg / 20L) - 1L)) / 2L) * 20L);
        }
        if (mpg > 0) {
            tnki = (((mpg / 20L) * (50L + (50L + (mpg / 20L) - 1L)) / 2L) * 20L);
        }
        if (dameg > 0) {
            tnsd = ((dameg * (dameg - 1L) * 100L) / 2L);
        }
        if (defg > 0) {
            tng = ((defg * (500000L + (500000L + (defg - 1L) * 100000L))) / 2L);
        }
        if (critg > 0) {
            tncm = ((50L * (((long) Math.pow(5L, critg) - 1L)) / (5L - 1L) * 1000000L));
        }
        return tnhp + tnki + tnsd + tng + tncm;
    }

    //--------------------------------------------------------------------------
    private long lastTimeHoiPhuc;
    private long lastTimeHoiStamina;

    public void update() {
        if (player != null && player.effectSkill != null) {
            if (player.effectSkill.isCharging && player.effectSkill.countCharging < 10) {
                if (player.playerSkill == null) {
                    EffectSkillService.gI().stopCharge(player);
                } else {
                    Skill ttnlSkill = SkillUtil.getSkillbyId(player, Skill.TAI_TAO_NANG_LUONG);
                    if (ttnlSkill == null) {
                        ttnlSkill = player.playerSkill.skillSelect;
                    }
                    if (ttnlSkill == null) {
                        EffectSkillService.gI().stopCharge(player);
                    } else {
                        int tiLeHoiPhuc = SkillUtil.getPercentCharge(ttnlSkill.point);
                        if (player.effectSkill.isCharging && !player.isDie() && !player.effectSkill.isHaveEffectSkill()
                                && (hp < hpMax || mp < mpMax)) {
                            long hpRecovered = (long) hpMax * tiLeHoiPhuc / 100L;
                            long mpRecovered = (long) mpMax * tiLeHoiPhuc / 100L;

                            if ((long) hp + hpRecovered > 2_147_483_647L) {
                                hpRecovered = 2_147_483_647L - hp;
                            }
                            if ((long) mp + mpRecovered > 2_147_483_647L) {
                                mpRecovered = 2_147_483_647L - mp;
                            }

                            PlayerService.gI().hoiPhuc(player, hpRecovered, mpRecovered);

                            if (player.effectSkill.countCharging % 3 == 0) {
                                Service.gI().chat(player, "Phục hồi năng lượng " + getCurrPercentHP() + "%");
                            }
                        } else {
                            EffectSkillService.gI().stopCharge(player);
                        }
                        if (++player.effectSkill.countCharging >= 10) {
                            EffectSkillService.gI().stopCharge(player);
                        }
                    }
                }
            }

            if (Util.canDoWithTime(lastTimeHoiPhuc, 30000)) {
                PlayerService.gI().hoiPhuc(this.player, hpHoi, mpHoi);
                this.lastTimeHoiPhuc = System.currentTimeMillis();
            }

            if (Util.canDoWithTime(lastTimeHoiStamina, 60000) && this.stamina < this.maxStamina) {
                this.stamina++;
                this.lastTimeHoiStamina = System.currentTimeMillis();

                if (!this.player.isBoss && !this.player.isPet) {
                    PlayerService.gI().sendCurrentStamina(this.player);
                }
            }
        }
    }

    public void dispose() {
        this.intrinsic = null;
        this.player = null;
        this.tlHp = null;
        this.tlMp = null;
        this.tlDef = null;
        this.tlDame = null;
        this.tlDameAttMob = null;
        this.tlTNSM = null;
    }

    public long calPercent(long param, int percent) {
        return param * percent / 100;
    }

}
