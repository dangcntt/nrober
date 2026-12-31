package player;

import lombok.Setter;
import mob.Mob;
import services.EffectSkillService;
import services.ItemTimeService;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class EffectSkill {

    @Setter
    private Player player;

    //thái dương hạ san
    public boolean isStun;
    public long lastTimeStartStun;
    public int timeStun;

    //khiên năng lượng
    public boolean isShielding;
    public long lastTimeShieldUp;
    public int timeShield;

    //biến khỉ
    public boolean isMonkey;
    public byte levelMonkey;
    public long lastTimeUpMonkey;
    public int timeMonkey;

    //Bình
    public boolean isBinh;
    public int typeBinh;
    public long lastTimeUpBinh;
    public int timeBinh;
    public Player playerUseMafuba;

    //Hóa đá
    public boolean isStone;
    public long lastTimeStone;
    public int timeStone;

    //Mabu Hold
    public boolean isMabuHold;

    //Làm chậm
    public boolean isLamCham;
    public long lastTimeLamCham;
    public int timeLamCham;

    //Tàn hình
    public boolean isTanHinh;
    public long lastTimeTanHinh;
    public int timeTanHinh;

    //PK Commeson
    public boolean isPKCommeson;
    public long lastTimePKCommeson;
    public int timePKCommeson;

    //PK Sieu Than Thuy
    public boolean isPKSTT;
    public long lastTimePKSTT;
    public int timePKSTT;

    //Chibi
    public boolean isChibi;
    public long lastTimeChibi;
    public int timeChibi;

    //tái tạo năng lượng
    public boolean isCharging;
    public int countCharging;

    //huýt sáo
    public int tiLeHPHuytSao;
    public long lastTimeHuytSao;

    //thôi miên
    public boolean isThoiMien;
    public long lastTimeThoiMien;
    public int timeThoiMien;

    //trói
    public boolean useTroi;
    public boolean anTroi;
    public long lastTimeTroi;
    public int timeTroi;
    public long lastTimeAnTroi;
    public int timeAnTroi;
    public Player plTroi;
    public Player plAnTroi;
    public Mob mobAnTroi;

    //dịch chuyển tức thời
    public boolean isBlindDCTT;
    public long lastTimeBlindDCTT;
    public int timeBlindDCTT;

    //socola
    public boolean isSocola;
    public long lastTimeSocola;
    public int timeSocola;
    public int countPem1hp;

    //halloween
    public boolean isHalloween;
    public long lastTimeHalloween;
    public int timeHalloween;
    public int idOutfitHalloween;

    //Use Mafuba
    public boolean isUseMafuba;
    public long lastTimeUseMafuba;
    public int timeUseMafuba;

    //Use Skill Monkey
    public boolean isUseSkillMonkey;
    public long lastTimeUseSkillMonkey;
    public int timeUseSkillMonkey;

    //Intrinsic
    public boolean isIntrinsic;
    public long lastTimeUseSkill;
    public int skillID;
    public int cooldown;

    //Dame Buff
    public boolean isDameBuff;
    public long lastTimeDameBuff;
    public int timeDameBuff;
    public int tileDameBuff;

    public boolean isBodyChangeTechnique;
    boolean isXinbato;

    // Divine Ascension 120B effects (Thien Su & Than Huy Diet)
    public boolean isUiReflex;
    public long lastTimeUiReflex;
    public int timeUiReflex;

    public boolean isTimeStopped;
    public long lastTimeTimeStop;
    public int timeTimeStop;

    public boolean isAngelSealed;
    public long lastTimeAngelSeal;
    public int timeAngelSeal;

    public boolean isHakaiOverdrive;
    public long lastTimeHakaiOverdrive;
    public int timeHakaiOverdrive;

    public boolean isBlackHoleDebuff;
    public long lastTimeBlackHole;
    public int timeBlackHole;

    public boolean isHakaiStun;
    public long lastTimeHakaiStun;
    public int timeHakaiStun;

    public double getUiChargeSeconds() {
        if (!isUiReflex) {
            return 0.0;
        }
        return Math.min(30.0, Math.max(0.0, (System.currentTimeMillis() - lastTimeUiReflex) / 1000.0));
    }

    public EffectSkill(Player player) {
        this.player = player;
    }

    public void removeSkillEffectWhenDie() {
        if (isMonkey) {
            EffectSkillService.gI().monkeyDown(player);
        }
        if (isUseSkillMonkey) {
            EffectSkillService.gI().finishUseMonkey(player);
        }
        if (isBinh) {
            EffectSkillService.gI().BinhDown(player);
        }
        if (isShielding) {
            EffectSkillService.gI().removeShield(player);
            ItemTimeService.gI().removeItemTime(player, 3784);
        }
        if (useTroi) {
            EffectSkillService.gI().removeUseTroi(this.player);
        }
        if (anTroi) {
            EffectSkillService.gI().removeAnTroi(this.player);
        }
        if (isUseMafuba) {
            isUseMafuba = false;
            if (player != null && player.newSkill != null) {
                player.newSkill.closeSkillSpecial();
            }
        }
        if (isStun) {
            EffectSkillService.gI().removeStun(this.player);
        }
        if (isThoiMien) {
            EffectSkillService.gI().removeThoiMien(this.player);
        }
        if (isBlindDCTT) {
            EffectSkillService.gI().removeBlindDCTT(this.player);
        }
        if (isStone) {
            EffectSkillService.gI().removeStone(this.player);
        }
        if (isLamCham) {
            EffectSkillService.gI().removeLamCham(this.player);
        }
        if (isTanHinh) {
            EffectSkillService.gI().removeTanHinh(this.player);
        }
        if (isMabuHold) {
            EffectSkillService.gI().removeMabuHold(this.player);
        }
        if (isDameBuff) {
            EffectSkillService.gI().removeDameBuff(this.player);
        }
        isUiReflex = false;
        isTimeStopped = false;
        isAngelSealed = false;
        isHakaiOverdrive = false;
        isBlackHoleDebuff = false;
        isHakaiStun = false;
    }

    public void update() {
        if (isMonkey && (Util.canDoWithTime(lastTimeUpMonkey, timeMonkey))) {
            EffectSkillService.gI().monkeyDown(player);
        }
        if (isBinh && (Util.canDoWithTime(lastTimeUpBinh, timeBinh))) {
            EffectSkillService.gI().BinhDown(player);
        }
        if (isShielding && (Util.canDoWithTime(lastTimeShieldUp, timeShield))) {
            EffectSkillService.gI().removeShield(player);
            ItemTimeService.gI().removeItemTime(player, 3784);
        }
        if (useTroi && (Util.canDoWithTime(lastTimeTroi, timeTroi) || isHaveEffectSkill())
                || plAnTroi != null && (plAnTroi.isDie() || plAnTroi.zone != player.zone || plAnTroi.beforeDispose)) {
            EffectSkillService.gI().removeUseTroi(this.player);
        }
        if (anTroi && (Util.canDoWithTime(lastTimeAnTroi, timeAnTroi)
                || (plTroi != null && (plTroi.isDie() || plTroi.zone != player.zone || plTroi.beforeDispose)))) {
            EffectSkillService.gI().removeAnTroi(this.player);
        }
        if (isStun && Util.canDoWithTime(lastTimeStartStun, timeStun)) {
            EffectSkillService.gI().removeStun(this.player);
        }
        if (isThoiMien && (Util.canDoWithTime(lastTimeThoiMien, timeThoiMien))) {
            EffectSkillService.gI().removeThoiMien(this.player);
        }
        if (isBlindDCTT && (Util.canDoWithTime(lastTimeBlindDCTT, timeBlindDCTT))) {
            EffectSkillService.gI().removeBlindDCTT(this.player);
        }
        if (isSocola && (Util.canDoWithTime(lastTimeSocola, timeSocola))) {
            EffectSkillService.gI().removeSocola(this.player);
        }
        if (tiLeHPHuytSao != 0 && Util.canDoWithTime(lastTimeHuytSao, 30000)) {
            EffectSkillService.gI().removeHuytSao(this.player);
        }
        if (isStone && Util.canDoWithTime(lastTimeStone, timeStone)) {
            EffectSkillService.gI().removeStone(this.player);
        }
        if (isLamCham && Util.canDoWithTime(lastTimeLamCham, timeLamCham)) {
            EffectSkillService.gI().removeLamCham(this.player);
        }
        if (isTanHinh && Util.canDoWithTime(lastTimeTanHinh, timeTanHinh)) {
            EffectSkillService.gI().removeTanHinh(this.player);
        }
        if (isPKCommeson && Util.canDoWithTime(lastTimePKCommeson, timePKCommeson)) {
            EffectSkillService.gI().removePKCommeson(this.player);
        }
        if (isPKSTT && Util.canDoWithTime(lastTimePKSTT, timePKSTT)) {
            EffectSkillService.gI().removePKSTT(this.player);
        }
        if (isChibi && Util.canDoWithTime(lastTimeChibi, timeChibi)) {
            EffectSkillService.gI().removeChibi(this.player);
        }
        if (isHalloween && Util.canDoWithTime(lastTimeHalloween, timeHalloween)) {
            EffectSkillService.gI().removeHalloween(this.player);
        }
        if (isUseMafuba && Util.canDoWithTime(lastTimeUseMafuba, timeUseMafuba)) {
            EffectSkillService.gI().finishUseMafuba(player);
        }
        if (isUseSkillMonkey && Util.canDoWithTime(lastTimeUseSkillMonkey, timeUseSkillMonkey)) {
            EffectSkillService.gI().finishUseMonkey(player);
        }
        if (isIntrinsic && Util.canDoWithTime(lastTimeUseSkill, cooldown)) {
            EffectSkillService.gI().releaseCooldownSkillByIntrinsic(player);
        }
        if (isDameBuff && Util.canDoWithTime(lastTimeDameBuff, timeDameBuff)) {
            EffectSkillService.gI().removeDameBuff(this.player);
        }
        if (isUiReflex && Util.canDoWithTime(lastTimeUiReflex, timeUiReflex)) {
            isUiReflex = false;
            if (player.nPoint != null) {
                player.nPoint.calPoint();
            }
            services.DivineAscensionService.gI().broadcastDivineState(player);
        }
        if (isTimeStopped && Util.canDoWithTime(lastTimeTimeStop, timeTimeStop)) {
            isTimeStopped = false;
            services.DivineAscensionService.gI().broadcastDivineState(player);
            if (player.location != null) {
                services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                        player, skill.Skill.NGUNG_DONG_THOI_GIAN, (byte) 1, (int) player.id,
                        player.location.x, player.location.y, 0, services.DivineAscensionService.VFX_FLAG_SHATTER);
            }
        }
        if (isAngelSealed && Util.canDoWithTime(lastTimeAngelSeal, timeAngelSeal)) {
            isAngelSealed = false;
            if (player.nPoint != null) {
                player.nPoint.calPoint();
            }
            services.DivineAscensionService.gI().broadcastDivineState(player);
        }
        if (isHakaiOverdrive && Util.canDoWithTime(lastTimeHakaiOverdrive, timeHakaiOverdrive)) {
            isHakaiOverdrive = false;
            if (player.nPoint != null) {
                player.nPoint.calPoint();
            }
            services.DivineAscensionService.gI().broadcastDivineState(player);
        }
        if (isBlackHoleDebuff && Util.canDoWithTime(lastTimeBlackHole, timeBlackHole)) {
            isBlackHoleDebuff = false;
            if (player.nPoint != null) {
                player.nPoint.calPoint();
            }
        }
        if (isHakaiStun && Util.canDoWithTime(lastTimeHakaiStun, timeHakaiStun)) {
            isHakaiStun = false;
            services.DivineAscensionService.gI().broadcastDivineState(player);
        }
    }

    public boolean isHaveEffectSkill() {
        return (isStun || isBlindDCTT || anTroi || isThoiMien || isStone || isMabuHold || isUseSkillMonkey
                || isTimeStopped || isHakaiStun) && !player.isDie();
    }

    public void dispose() {
        this.player = null;
        this.plAnTroi = null;
        this.plTroi = null;
        this.playerUseMafuba = null;
        this.mobAnTroi = null;
    }
}
