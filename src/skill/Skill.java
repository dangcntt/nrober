package skill;

import player_system.Template.SkillTemplate;

/**
 *
 * @author By beardev
 * 
 */

public class Skill {

    public static final int RANGE_ATTACK_CHIEU_DAM = 100;
    public static final int RANGE_ATTACK_CHIEU_CHUONG = 300;

    public static final byte DEMON = 2;
    public static final byte MASENKO = 3;
    public static final byte TRI_THUONG = 7;
    public static final byte MAKANKOSAPPO = 11;
    public static final byte DE_TRUNG = 12;
    public static final byte LIEN_HOAN = 17;
    public static final byte SOCOLA = 18;

    public static final byte GALICK = 4;
    public static final byte ANTOMIC = 5;
    public static final byte TAI_TAO_NANG_LUONG = 8;
    public static final byte BIEN_KHI = 13;
    public static final byte TU_SAT = 14;
    public static final byte HUYT_SAO = 21;
    public static final byte TROI = 23;

    public static final byte DRAGON = 0;
    public static final byte KAMEJOKO = 1;
    public static final byte THAI_DUONG_HA_SAN = 6;
    public static final byte KAIOKEN = 9;
    public static final byte QUA_CAU_KENH_KHI = 10;
    public static final byte DICH_CHUYEN_TUC_THOI = 20;
    public static final byte THOI_MIEN = 22;

    public static final byte KHIEN_NANG_LUONG = 19;

    public static final byte SUPER_KAME = 24;
    public static final byte LIEN_HOAN_CHUONG = 25;
    public static final byte MA_PHONG_BA = 26;

    // Thien Su (nclass_id = 3; slot 7 shares KHIEN_NANG_LUONG = 19)
    public static final byte QUYEN_TRUONG_TRAM = 27;
    public static final byte THANH_QUANG_CHUONG = 28;
    public static final byte NGUNG_DONG_THOI_GIAN = 29;
    public static final byte DAO_NGUOC_THOI_GIAN = 30;
    public static final byte BAN_NANG_TU_VE = 31;
    public static final byte VONG_HAO_QUANG_PHONG_AN = 32;
    public static final byte THAP_NHI_VU_TRU_TRAN = 34;
    public static final byte THIEN_PHAT_DAI_THIEN_SU = 35;

    // Than Huy Diet (nclass_id = 4; slot 7 shares KHIEN_NANG_LUONG = 19)
    public static final byte LOAN_VU_MA_TRAO = 36;
    public static final byte LIEN_HOAN_DAN_HAKAI = 37;
    public static final byte BAO_NO_THAN_HUY_DIET = 38;
    public static final byte HO_DEN_TRONG_LUC = 39;
    public static final byte MUA_THIEN_THACH_DIET_THE = 40;
    public static final byte BUNG_TAY_XOA_SO = 41;
    public static final byte THIEN_HA_HUY_DIET_CAU = 43;
    public static final byte HAKAI_TUYET_DIET = 44;

    public SkillTemplate template;

    public short skillId;

    public int point;

    public long powRequire;

    public int coolDown;

    public long lastTimeUseThisSkill;

    public int dx;

    public int dy;

    public int maxFight;

    public int manaUse;

    public short damage;

    public short currLevel;

    public String moreInfo;

    public short price;
    
    public long lastTimeUseThisSkillbot;

    public Skill() {

    }

    public Skill(Skill skill) {
        this.skillId = skill.skillId;
        this.point = skill.point;
        this.powRequire = skill.powRequire;
        this.coolDown = skill.coolDown;
        this.lastTimeUseThisSkill = skill.lastTimeUseThisSkill;
        this.dx = skill.dx;
        this.dy = skill.dy;
        this.maxFight = skill.maxFight;
        this.manaUse = skill.manaUse;
        this.damage = skill.damage;
        this.moreInfo = skill.moreInfo;
        this.price = skill.price;
        this.template = skill.template;
    }

    public void dispose() {
        this.template = null;
    }
}
