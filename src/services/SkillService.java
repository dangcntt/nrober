package services;

import consts.ConstPlayer;
import boss.Boss_mini.AnTrom;
import boss.Broly.Broly;
import boss.Broly.SuperBroly;
import boss.dai_hoi_vo_thuat.The23rdMartialArtCongress;
import boss.event_noel.OngGiaNoel;
import boss.event_tet.LanCon;
import boss.sieu_hang.Rival;
import boss.sieu_hang.SuperRank;
import boss.vo_dai_hat_mit.DeathOrAliveArena;
import boss.yardrat.Yardart;
import consts.ConstAchievement;
import intrinsic.Intrinsic;
import mob.Mob;
import mob.MobMe;
import mob_bigboss.GauTuongCuop;
import player.Pet;
import player.Player;
import player.NewSkill;
import network.Message;
import java.io.IOException;
import map.service.MapService;
import utils.Logger;
import utils.SkillUtil;
import utils.Util;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import boss.Boss;
import boss.BossID;
import npc.NonInteractiveNPC;
import services_func.EffectMapService;
import skill.Skill;

/**
 *
 * @author By beardev
 *
 */
public class SkillService {

    private static SkillService instance;

    private static final int MAX_NEW_SKILL_TARGETS = 127;

    private static final ScheduledExecutorService TU_SAT_EXECUTOR =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "TuSat-Scheduler");
                t.setDaemon(true);
                return t;
            });

    private static final AtomicLong TU_SAT_TOKEN_SEQ = new AtomicLong(1L);

    private static final Map<Player, Long> PENDING_TU_SAT = Collections.synchronizedMap(new IdentityHashMap<>());

    public static SkillService gI() {
        if (instance == null) {
            instance = new SkillService();
        }
        return instance;
    }

    public boolean useSkill(Player player, Player plTarget, Mob mobTarget, int status, Message msg) {
        if (plTarget != null && player.clan != null && plTarget.clan != null && player.clan == plTarget.clan
                && plTarget.zone != null && plTarget.zone.map != null
                && MapService.gI().isMapBlackBallWar(plTarget.zone.map.mapId)) {
            Service.gI().chatJustForMe(player, plTarget, "Ê cùng bang mà");
            return false;
        }
        if (plTarget != null && (player.idNRNM != -1 || plTarget.idNRNM != -1) && player.clan != null && plTarget.clan != null && player.clan == plTarget.clan) {
            Service.gI().chatJustForMe(player, plTarget, "Ê cùng bang mà");
            return false;
        }
        if (plTarget != null && !Util.canDoWithTime(plTarget.lastTimeRevived, 1500)) {
            return false;
        }

        byte skillId = -1;
        Short dx = -1;
        Short dy = -1;
        byte dir = -1;
        Short x = -1;
        Short y = -1;
        if (status == 20) {
            try {
                skillId = msg.reader().readByte();
                dx = msg.reader().readShort();
                dy = msg.reader().readShort();
                dir = msg.reader().readByte();
                x = msg.reader().readShort();
                y = msg.reader().readShort();
            } catch (IOException e) {
            }
        }
        if (status == 3) {
            if (player.effectSkill != null && player.effectSkill.isCharging) {
                EffectSkillService.gI().stopCharge(player);
            }
            return true;
        }
        if (status == 2) {
            return player.effectSkill != null && player.effectSkill.isCharging;
        }
        if (status == 20 && skillId != -1) {
            if (player.playerSkill != null && (player.playerSkill.skillSelect == null
                    || player.playerSkill.skillSelect.template == null
                    || player.playerSkill.skillSelect.template.id != skillId)) {
                selectSkill(player, skillId);
            }
            if (player.playerSkill == null || player.playerSkill.skillSelect == null
                    || player.playerSkill.skillSelect.template == null
                    || player.playerSkill.skillSelect.template.id != skillId) {
                return false;
            }
        }
        if (player.playerSkill == null || player.playerSkill.skillSelect == null || player.playerSkill.skillSelect.template == null) {
            if (status == 4 || status == 6 || status == 7) {
                sendPlayerStopChargeSkill(player);
            }
            return false;
        }
        if (player.playerSkill.skillSelect.template.type == 2
                && !(player.effectSkill != null && player.effectSkill.isHaveEffectSkill())
                && canUseSkillWithMana(player) && canUseSkillWithCooldown(player)) {
            useSkillBuffToPlayer(player, plTarget);
            return true;
        }
        if ((player.effectSkill != null && player.effectSkill.isHaveEffectSkill()
                && (player.playerSkill.skillSelect.template.id != Skill.TU_SAT
                && player.playerSkill.skillSelect.template.id != Skill.QUA_CAU_KENH_KHI
                && player.playerSkill.skillSelect.template.id != Skill.MAKANKOSAPPO))
                || (plTarget != null && !canAttackPlayer(player, plTarget))
                || (mobTarget != null && mobTarget.isDie())
                || !canUseSkillWithMana(player) || !canUseSkillWithCooldown(player)) {
            if (status == 4) {
                player.playerSkill.prepareQCKK = false;
                player.playerSkill.prepareLaze = false;
                player.playerSkill.qckkEchoSeen = false;
                player.playerSkill.lazeEchoSeen = false;
                sendPlayerStopChargeSkill(player);
                if (!canUseSkillWithCooldown(player)) {
                    Service.gI().sendTimeSkill(player);
                }
            } else if (status == 7) {
                PENDING_TU_SAT.remove(player);
                player.playerSkill.prepareTuSat = false;
                sendPlayerStopChargeSkill(player);
                if (!canUseSkillWithCooldown(player)) {
                    Service.gI().sendTimeSkill(player);
                }
            } else if (status == 6) {
                sendPlayerStopChargeSkill(player);
                if (!canUseSkillWithCooldown(player)) {
                    Service.gI().sendTimeSkill(player);
                }
            } else if ((plTarget != null && !canAttackPlayer(player, plTarget))
                    || (mobTarget != null && mobTarget.isDie())) {
                if (player.playerSkill.prepareQCKK || player.playerSkill.prepareLaze) {
                    player.playerSkill.prepareQCKK = false;
                    player.playerSkill.prepareLaze = false;
                    player.playerSkill.qckkEchoSeen = false;
                    player.playerSkill.lazeEchoSeen = false;
                    sendPlayerStopChargeSkill(player);
                }
            }
            return false;
        }
        if (player.effectSkill != null && player.effectSkill.isHaveEffectSkill() && player.effectSkill.useTroi) {
            EffectSkillService.gI().removeUseTroi(player);
        }
        if (player.effectSkill != null && player.effectSkill.isCharging) {
            EffectSkillService.gI().stopCharge(player);
        }
        switch (player.playerSkill.skillSelect.template.type) {
            case 1 ->
                useSkillAttack(player, plTarget, mobTarget);
            case 3 ->
                useSkillAlone(player);
            case 4 ->
                useNewSkillNotFocus(player, plTarget, mobTarget, status, skillId, dx, dy, dir, x, y);
            default -> {
                return false;
            }
        }
        return true;
    }

    private void useNewSkillNotFocus(Player player, Player plTarget, Mob mobTarget, int status, byte skillId, Short dx, Short dy, byte dir, Short x, Short y) {
        try {
            if (player.playerSkill == null || player.playerSkill.skillSelect == null || player.playerSkill.skillSelect.template == null || player.newSkill == null || player.location == null) {
                return;
            }
            short serverX = (short) player.location.x;
            short serverY = (short) player.location.y;
            if (status == 20 && dx != null && dy != null && dx > 0 && dy > 0
                    && Math.abs(dx - serverX) <= 150 && Math.abs(dy - serverY) <= 150) {
                serverX = dx;
                serverY = dy;
                player.location.x = serverX;
                player.location.y = serverY;
            }
            byte safeDir = (byte) (dir == -1 ? -1 : 1);
            short targetX = (x != null && x >= 0) ? x : (short) (serverX + safeDir * 400);
            short targetY = (y != null && y >= 0)
                    ? (short) Math.max(80, Math.min(Math.abs((int) y - (int) serverY) + 40, 150))
                    : 120;
            if (skillId == -1 && (plTarget != null || mobTarget != null)) {
                skillId = player.playerSkill.skillSelect.template.id;
                if (plTarget != null && plTarget.location != null) {
                    targetX = (short) plTarget.location.x;
                    targetY = (short) Math.max(60, Math.min(Math.abs(plTarget.location.y - serverY), 150));
                } else if (mobTarget != null && mobTarget.location != null) {
                    targetX = (short) mobTarget.location.x;
                    targetY = (short) Math.max(60, Math.min(Math.abs(mobTarget.location.y - serverY), 150));
                }
                safeDir = (byte) (serverX > targetX ? -1 : 1);
            }
            switch (skillId) {
                case Skill.SUPER_KAME, Skill.LIEN_HOAN_CHUONG, Skill.MA_PHONG_BA -> {
                    player.newSkill.setSkillSpecial(safeDir, serverX, serverY, targetX, targetY);
                    newSkillNotFocus(player, 20);
                    AchievementService.gI().checkDoneTask(player, ConstAchievement.TUYET_KY_THANH_THAO);
                }
            }
            affterUseSkill(player, player.playerSkill.skillSelect.template.id);
        } catch (Exception e) {
        }
    }

    public void updateSkillSpecial(Player player) {
        try {
            if (player.newSkill == null || player.zone == null || player.newSkill.skillSelect == null || player.newSkill.skillSelect.template == null) {
                return;
            }
            if (player.isDie() || (player.effectSkill != null && player.effectSkill.isHaveEffectSkill())) {
                player.newSkill.closeSkillSpecial();
                return;
            }
            if (player.newSkill.skillSelect.template.id == Skill.MA_PHONG_BA) {
                if (Util.canDoWithTime(player.newSkill.lastTimeSkillSpecial, NewSkill.TIME_GONG)) {
                    player.newSkill.lastTimeSkillSpecial = System.currentTimeMillis();
                    player.newSkill.closeSkillSpecial();
                    List<Player> playersMap;
                    if (player.isBoss) {
                        playersMap = player.zone.getNotBosses();
                    } else {
                        playersMap = player.zone.getHumanoids();
                    }

                    List<Player> hitPlayers = new ArrayList<>();
                    for (Player playerMap : playersMap) {
                        if (hitPlayers.size() >= MAX_NEW_SKILL_TARGETS) {
                            break;
                        }
                        if (playerMap == null || playerMap.id == player.id) {
                            continue;
                        }
                        if ((player.newSkill.dir == -1 || player.newSkill.dir == 1) && !playerMap.isDie() && Util.getDistance(player, playerMap) <= 500 && this.canAttackPlayer(player, playerMap)) {
                            hitPlayers.add(playerMap);
                        }
                    }

                    List<Mob> hitMobs = new ArrayList<>();
                    if (!player.isBoss) {
                        for (Mob mobMap : player.zone.mobs) {
                            if (hitPlayers.size() + hitMobs.size() >= MAX_NEW_SKILL_TARGETS) {
                                break;
                            }
                            if (mobMap == null) {
                                continue;
                            }
                            if ((player.newSkill.dir == -1 || player.newSkill.dir == 1) && !mobMap.isDie() && Util.getDistance(player, mobMap) <= 500) {
                                hitMobs.add(mobMap);
                                mobMap.addTemporaryEnemies(player);
                            }
                        }
                    }
                    synchronized (player.newSkill.playersTaget) {
                        player.newSkill.playersTaget.clear();
                        player.newSkill.playersTaget.addAll(hitPlayers);
                    }
                    synchronized (player.newSkill.mobsTaget) {
                        player.newSkill.mobsTaget.clear();
                        player.newSkill.mobsTaget.addAll(hitMobs);
                    }
                    newSkillNotFocus(player, 21);
                    EffectSkillService.gI().startUseMafuba(player, 4000);
                }
            } else {
                if (player.newSkill.stepSkillSpecial == 0 && Util.canDoWithTime(player.newSkill.lastTimeSkillSpecial, NewSkill.TIME_GONG)) {
                    player.newSkill.lastTimeSkillSpecial = System.currentTimeMillis();
                    player.newSkill.stepSkillSpecial = 1;
                    newSkillNotFocus(player, 21);
                } else if (player.newSkill.stepSkillSpecial == 1 && !Util.canDoWithTime(player.newSkill.lastTimeSkillSpecial, NewSkill.TIME_GONG)) {
                    List<Player> playersMap;
                    if (player.isBoss) {
                        playersMap = player.zone.getNotBosses();
                    } else {
                        playersMap = player.zone.getHumanoids();
                    }

                    int originX = player.newSkill._xPlayer;
                    int originY = player.newSkill._yPlayer;
                    int rangeX = Math.max(400, (int) player.newSkill._xObjTaget);
                    int rangeY = Math.max(120, (int) player.newSkill._yObjTaget);
                    Skill specialSkill = player.newSkill.skillSelect;
                    int curPlayerY = player.location != null ? player.location.y : originY;

                    for (Player playerMap : playersMap) {
                        if (playerMap == null || playerMap.id == player.id || playerMap.location == null || playerMap.isDie()) {
                            continue;
                        }
                        int tx = playerMap.location.x;
                        int ty = playerMap.location.y;
                        boolean inX = (player.newSkill.dir == -1)
                                ? (tx <= originX + 60 && (originX - tx) <= rangeX)
                                : (tx >= originX - 60 && (tx - originX) <= rangeX);
                        boolean inY = Math.abs(ty - originY) <= rangeY || Math.abs(ty - curPlayerY) <= rangeY;
                        if (inX && inY && this.canAttackPlayer(player, playerMap)) {
                            this.playerAttackPlayer(player, playerMap, false, specialSkill);
                        }
                    }
                    if (!player.isBoss && player.zone.mobs != null) {
                        for (Mob mobMap : new ArrayList<>(player.zone.mobs)) {
                            if (mobMap == null || mobMap.location == null || mobMap.isDie()) {
                                continue;
                            }
                            int tx = mobMap.location.x;
                            int ty = mobMap.location.y;
                            boolean inX = (player.newSkill.dir == -1)
                                    ? (tx <= originX + 60 && (originX - tx) <= rangeX)
                                    : (tx >= originX - 60 && (tx - originX) <= rangeX);
                            boolean inY = Math.abs(ty - originY) <= rangeY || Math.abs(ty - curPlayerY) <= rangeY;
                            if (inX && inY) {
                                this.playerAttackMob(player, mobMap, false, true, specialSkill);
                            }
                        }
                    }
                } else if (player.newSkill.stepSkillSpecial == 1) {
                    player.newSkill.closeSkillSpecial();
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void sendCurrLevelSpecial(Player player, Skill skill) {
        Message message = null;
        try {
            message = Service.gI().messageSubCommand((byte) 62);
            message.writer().writeShort(skill.skillId);
            message.writer().writeByte(0);
            message.writer().writeShort(skill.currLevel);
            player.sendMessage(message);
        } catch (final IOException ex) {
        } finally {
            if (message != null) {
                message.cleanup();
            }
        }
    }

    // _______________________________NEW_SKILL_NOT_FOCUS_______________________________
    public void newSkillNotFocus(Player player, int status) {
        Message msg = null;
        try {
            NewSkill newSkill = player.newSkill;
            if (newSkill == null || newSkill.skillSelect == null || newSkill.skillSelect.template == null) {
                return;
            }
            msg = new Message(-45);
            msg.writer().writeByte(status);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(newSkill.skillSelect.template.id);
            if (status == 20) {
                byte typeFrame = 4;
                switch (newSkill.skillSelect.template.id) {
                    case Skill.SUPER_KAME ->
                        typeFrame = 1;
                    case Skill.LIEN_HOAN_CHUONG ->
                        typeFrame = 2;
                    case Skill.MA_PHONG_BA ->
                        typeFrame = 3;
                }
                byte dir = newSkill.dir;
                short timeGong = NewSkill.TIME_GONG;
                boolean isFly = false;
                byte typePaint = (newSkill.typePaint == -1) ? -1 : newSkill.getTypePaint();
                byte typeItem = (newSkill.typeItem != 0) ? newSkill.typeItem : newSkill.getTypeItem();
                msg.writer().writeByte(typeFrame);
                msg.writer().writeByte(dir);
                msg.writer().writeShort(timeGong);
                msg.writer().writeByte((byte) (isFly ? 1 : 0));
                msg.writer().writeByte(typePaint);
                msg.writer().writeByte(typeItem);
            } else if (status == 21) {
                short pointX = (short) (newSkill._xPlayer + ((newSkill.dir == -1) ? (-newSkill._xObjTaget) : newSkill._xObjTaget));
                short pointY = (short) newSkill._yPlayer;
                short timeDame = NewSkill.TIME_GONG;
                short rangeDame = newSkill._yObjTaget;
                byte typePaint = (newSkill.typePaint == -1) ? -1 : newSkill.getTypePaint();
                byte typeItem = newSkill.getTypeItem();
                List<Player> validPlayers = new ArrayList<>();
                List<Mob> validMobs = new ArrayList<>();
                synchronized (player.newSkill.playersTaget) {
                    for (Player playerMap : player.newSkill.playersTaget) {
                        if (validPlayers.size() >= MAX_NEW_SKILL_TARGETS) {
                            break;
                        }
                        if (playerMap != null) {
                            validPlayers.add(playerMap);
                        }
                    }
                }
                synchronized (player.newSkill.mobsTaget) {
                    for (Mob mobMap : player.newSkill.mobsTaget) {
                        if (validPlayers.size() + validMobs.size() >= MAX_NEW_SKILL_TARGETS) {
                            break;
                        }
                        if (mobMap != null) {
                            validMobs.add(mobMap);
                        }
                    }
                }
                byte num = (byte) (validPlayers.size() + validMobs.size());
                msg.writer().writeShort(pointX);
                msg.writer().writeShort(pointY);
                msg.writer().writeShort(timeDame);
                msg.writer().writeShort(rangeDame);
                msg.writer().writeByte(typePaint);
                msg.writer().writeByte(num);
                if (num > 0) {
                    for (Player playerMap : validPlayers) {
                        msg.writer().writeByte(1);
                        msg.writer().writeInt((int) playerMap.id);
                    }
                    for (Mob mobMap : validMobs) {
                        msg.writer().writeByte(0);
                        msg.writer().writeByte(mobMap.id);
                    }
                }
                msg.writer().writeByte(typeItem);
            }
            Service.gI().sendMessAllPlayerInMap(player, msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void learSkillSpecial(Player player, byte skillID) {
        Message message = null;
        try {
            Skill curSkill = SkillUtil.createSkill(skillID, 1);
            SkillUtil.setSkill(player, curSkill);
            message = Service.gI().messageSubCommand((byte) 23);
            message.writer().writeShort(curSkill.skillId);
            player.sendMessage(message);
            message.cleanup();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (message != null) {
                message.cleanup();
                message = null;
            }

        }
    }

    public void useSkillAttack(Player player, Player plTarget, Mob mobTarget) {
        if (player == null || player.playerSkill == null || player.playerSkill.skillSelect == null || player.playerSkill.skillSelect.template == null) {
            return;
        }
        if (player.effectSkill != null && player.effectSkill.useTroi) {
            EffectSkillService.gI().removeUseTroi(player);
        }
        if (!player.isBoss) {
            if (player.isPet) {
                if (player.nPoint.stamina > 0) {
                    player.nPoint.numAttack++;
                    boolean haveCharmPet = ((Pet) player).master.charms != null && ((Pet) player).master.charms.tdDeTu > System.currentTimeMillis();
                    if (haveCharmPet ? player.nPoint.numAttack >= 5 : player.nPoint.numAttack >= 2) {
                        player.nPoint.numAttack = 0;
                        player.nPoint.stamina--;
                    }
                } else {
                    ((Pet) player).askPea();
                    return;
                }
            } else {
                if (player.nPoint.stamina > 0) {
                    if (player.charms != null && player.charms.tdDeoDai < System.currentTimeMillis()) {
                        player.nPoint.numAttack++;
                        if (player.nPoint.numAttack == 500) {
                            player.nPoint.numAttack = 0;
                            player.nPoint.stamina--;
                            PlayerService.gI().sendCurrentStamina(player);
                        }
                    }
                } else {
                    if (player.playerSkill.skillSelect.template.id == Skill.QUA_CAU_KENH_KHI
                            || player.playerSkill.skillSelect.template.id == Skill.MAKANKOSAPPO) {
                        player.playerSkill.prepareQCKK = false;
                        player.playerSkill.prepareLaze = false;
                        player.playerSkill.qckkEchoSeen = false;
                        player.playerSkill.lazeEchoSeen = false;
                        sendPlayerStopChargeSkill(player);
                    }
                    Service.gI().sendThongBao(player, "Thể lực đã cạn kiệt, hãy nghỉ ngơi để lấy lại sức");
                    return;
                }
            }
        }
        List<Mob> mobs;
        boolean miss = false;
        if (player.playerSkill.skillSelect.template.id == Skill.KAMEJOKO || player.playerSkill.skillSelect.template.id == Skill.MASENKO || player.playerSkill.skillSelect.template.id == Skill.ANTOMIC) {
            if (!player.isBoss && !player.isBot && !player.isPet) {
            }
        }
        switch (player.playerSkill.skillSelect.template.id) {
            case Skill.KAIOKEN:
                long hpUse = (long) player.nPoint.hpMax * 10L / 100L;
                if (player.setClothes != null) {
                    if (player.setClothes.thanVuTruKaio == 4) {
                        hpUse = (long) player.nPoint.hpMax * 5L / 100L;
                    } else if (player.setClothes.thanVuTruKaio == 5) {
                        hpUse = (long) player.nPoint.hpMax * 3L / 100L;
                    }
                }
                if (player.nPoint.hp <= hpUse) {
                    break;
                } else {
                    Service.gI().sendEffAllPlayer(player, 1027, 1, -1, 20);
                    player.nPoint.setHp(player.nPoint.hp - hpUse);
                    PlayerService.gI().sendInfoHpMpMoney(player);
                    Service.gI().Send_Info_NV(player);
                }
            case Skill.DRAGON:
            case Skill.DEMON:
            case Skill.GALICK:
            case Skill.LIEN_HOAN:
                if (player.zone != null && player.zone.map != null && player.zone.map.mapId != 113 && plTarget != null && Util.getDistance(player, plTarget) > Skill.RANGE_ATTACK_CHIEU_DAM) {
                    miss = true;
                }
                if (mobTarget != null && Util.getDistance(player, mobTarget) > Skill.RANGE_ATTACK_CHIEU_DAM) {
                    miss = true;
                }
            case Skill.KAMEJOKO:
            case Skill.MASENKO:
            case Skill.ANTOMIC:
                if (plTarget != null) {
                    playerAttackPlayer(player, plTarget, miss);
                }
                if (mobTarget != null) {
                    playerAttackMob(player, mobTarget, miss, false);
                }
                if (player.mobMe != null) {
                    player.mobMe.attack(plTarget, mobTarget, miss);
                }
                if (player.playerSkill != null
                        && player.playerSkill.skillSelect != null
                        && player.playerSkill.skillSelect.template != null) {
                    affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                }
                break;
            // ==================== DIVINE ASCENSION 120B (ATTACK SKILLS) ====================
            case Skill.QUYEN_TRUONG_TRAM:
            case Skill.THANH_QUANG_CHUONG:
            case Skill.THIEN_PHAT_DAI_THIEN_SU:
            case Skill.LOAN_VU_MA_TRAO:
            case Skill.LIEN_HOAN_DAN_HAKAI:
                handleDivineAttackSkill(player, plTarget, mobTarget, player.playerSkill.skillSelect.template.id, miss);
                break;
            case Skill.VONG_HAO_QUANG_PHONG_AN:
                handleAngelSeal(player, plTarget, mobTarget);
                break;
            case Skill.THAP_NHI_VU_TRU_TRAN:
                handleTwelveUniverses(player, plTarget, mobTarget);
                break;
            case Skill.HO_DEN_TRONG_LUC:
                handleBlackHole(player, plTarget, mobTarget);
                break;
            case Skill.BUNG_TAY_XOA_SO:
                handleHakaiSnap(player, plTarget, mobTarget);
                break;
            case Skill.THIEN_HA_HUY_DIET_CAU:
            case Skill.HAKAI_TUYET_DIET:
                handleHakaiExecuteSkill(player, plTarget, mobTarget, player.playerSkill.skillSelect.template.id);
                break;
            //******************************************************************
            case Skill.QUA_CAU_KENH_KHI:
                if (player.isBoss || player.isPet || player.isBot) {
                    if (!player.playerSkill.prepareQCKK) {
                        //bắt đầu tụ quả cầu
                        player.playerSkill.prepareQCKK = true;
                        player.playerSkill.lastTimePrepareQCKK = System.currentTimeMillis();
                        sendPlayerPrepareSkill(player, 4000);
                    } else {
                        //ném cầu
                        player.playerSkill.prepareQCKK = false;
                        Set<Mob> qckkMobs = Collections.newSetFromMap(new IdentityHashMap<>());
                        if (plTarget != null) {
                            playerAttackPlayer(player, plTarget, false);
                            if (!player.isBoss && player.zone != null && player.zone.mobs != null) {
                                for (Mob mob : new ArrayList<>(player.zone.mobs)) {
                                    if (mob != null && !mob.isDie()
                                            && Util.getDistance(plTarget, mob) <= SkillUtil.getRangeQCKK(player.playerSkill.skillSelect.point)) {
                                        qckkMobs.add(mob);
                                    }
                                }
                            }
                        }
                        if (mobTarget != null) {
                            if (!player.isBoss) {
                                playerAttackMob(player, mobTarget, false, true);
                                qckkMobs.remove(mobTarget);
                                if (player.zone != null && player.zone.mobs != null) {
                                    for (Mob mob : new ArrayList<>(player.zone.mobs)) {
                                        if (mob != null && !mob.equals(mobTarget) && !mob.isDie()
                                                && Util.getDistance(mob, mobTarget) <= SkillUtil.getRangeQCKK(player.playerSkill.skillSelect.point)) {
                                            qckkMobs.add(mob);
                                        }
                                    }
                                }
                            }
                        }
                        for (Mob mob : qckkMobs) {
                            mob.injured(player, player.nPoint.getDameAttack(true), true);
                        }
                        PlayerService.gI().sendInfoHpMpMoney(player);
                        affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                    }
                } else {
                    boolean hasTarget = (plTarget != null || mobTarget != null);
                    if (!hasTarget) {
                        long elapsedQckk = System.currentTimeMillis() - player.playerSkill.lastTimePrepareQCKK;
                        if (player.playerSkill.prepareQCKK && !player.playerSkill.qckkEchoSeen
                                && elapsedQckk >= 2200L && elapsedQckk <= 6000L) {
                            // Gói echo thứ 2 (-45 status=4) từ setSkillPaint() sau khi tụ xong: giữ nguyên trạng thái chờ gói ném cầu kèm mục tiêu (chỉ bỏ qua 1 lần)
                            player.playerSkill.qckkEchoSeen = true;
                            return;
                        }
                        // Bắt đầu tụ quả cầu (gói #1) hoặc tụ lại sau khi hủy / quá hạn
                        player.playerSkill.prepareQCKK = true;
                        player.playerSkill.qckkEchoSeen = false;
                        player.playerSkill.lastTimePrepareQCKK = System.currentTimeMillis();
                        sendPlayerPrepareSkill(player, 4000);
                        return;
                    } else {
                        if (!player.playerSkill.prepareQCKK) {
                            return;
                        }
                        if (!Util.canDoWithTime(player.playerSkill.lastTimePrepareQCKK, 2200)) {
                            return;
                        }
                        // Ném cầu (gói #3 có mục tiêu)
                        player.playerSkill.prepareQCKK = false;
                        player.playerSkill.qckkEchoSeen = false;
                        Set<Mob> qckkMobs = Collections.newSetFromMap(new IdentityHashMap<>());
                        if (plTarget != null) {
                            playerAttackPlayer(player, plTarget, false);
                            if (player.zone != null && player.zone.mobs != null) {
                                for (Mob mob : new ArrayList<>(player.zone.mobs)) {
                                    if (mob != null && !mob.isDie()
                                            && Util.getDistance(plTarget, mob) <= SkillUtil.getRangeQCKK(player.playerSkill.skillSelect.point)) {
                                        qckkMobs.add(mob);
                                    }
                                }
                            }
                        }
                        if (mobTarget != null) {
                            playerAttackMob(player, mobTarget, false, true);
                            qckkMobs.remove(mobTarget);
                            if (player.zone != null && player.zone.mobs != null) {
                                for (Mob mob : new ArrayList<>(player.zone.mobs)) {
                                    if (mob != null && !mob.equals(mobTarget) && !mob.isDie()
                                            && Util.getDistance(mob, mobTarget) <= SkillUtil.getRangeQCKK(player.playerSkill.skillSelect.point)) {
                                        qckkMobs.add(mob);
                                    }
                                }
                            }
                        }
                        for (Mob mob : qckkMobs) {
                            mob.injured(player, player.nPoint.getDameAttack(true), true);
                        }
                        PlayerService.gI().sendInfoHpMpMoney(player);
                        affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                        sendPlayerStopChargeSkill(player);
                    }
                }
                break;
            case Skill.MAKANKOSAPPO:
                if (player.isBoss || player.isPet || player.isBot) {
                    if (!player.playerSkill.prepareLaze) {
                        //bắt đầu nạp laze
                        player.playerSkill.prepareLaze = true;
                        player.playerSkill.lastTimePrepareLaze = System.currentTimeMillis();
                        sendPlayerPrepareSkill(player, 3000);
                    } else {
                        //bắn laze
                        player.playerSkill.prepareLaze = false;
                        if (plTarget != null) {
                            playerAttackPlayer(player, plTarget, false);
                        }
                        if (mobTarget != null) {
                            playerAttackMob(player, mobTarget, false, true);
                        }
                        affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                    }
                    PlayerService.gI().sendInfoHpMpMoney(player);
                } else {
                    boolean hasTarget = (plTarget != null || mobTarget != null);
                    if (!hasTarget) {
                        long elapsedLaze = System.currentTimeMillis() - player.playerSkill.lastTimePrepareLaze;
                        if (player.playerSkill.prepareLaze && !player.playerSkill.lazeEchoSeen
                                && elapsedLaze >= 1300L && elapsedLaze <= 5000L) {
                            // Gói echo thứ 2 (-45 status=4) từ setSkillPaint() sau khi nạp xong: giữ nguyên trạng thái chờ gói bắn kèm mục tiêu (chỉ bỏ qua 1 lần)
                            player.playerSkill.lazeEchoSeen = true;
                            return;
                        }
                        // Bắt đầu nạp laze (gói #1) hoặc nạp lại sau khi hủy / quá hạn
                        player.playerSkill.prepareLaze = true;
                        player.playerSkill.lazeEchoSeen = false;
                        player.playerSkill.lastTimePrepareLaze = System.currentTimeMillis();
                        sendPlayerPrepareSkill(player, 3000);
                        return;
                    } else {
                        if (!player.playerSkill.prepareLaze) {
                            return;
                        }
                        if (!Util.canDoWithTime(player.playerSkill.lastTimePrepareLaze, 1300)) {
                            return;
                        }
                        // Bắn laze (gói #3 có mục tiêu)
                        player.playerSkill.prepareLaze = false;
                        player.playerSkill.lazeEchoSeen = false;
                        if (plTarget != null) {
                            playerAttackPlayer(player, plTarget, false);
                        }
                        if (mobTarget != null) {
                            playerAttackMob(player, mobTarget, false, true);
                        }
                        affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                        sendPlayerStopChargeSkill(player);
                        PlayerService.gI().sendInfoHpMpMoney(player);
                    }
                }
                break;
            case Skill.SOCOLA:
                EffectSkillService.gI().sendEffectUseSkill(player, Skill.SOCOLA);
                int timeSocola = SkillUtil.getTimeSocola();
                if (plTarget != null) {
                    EffectSkillService.gI().setSocola(plTarget, System.currentTimeMillis(), timeSocola);
                    Service.gI().Send_Caitrang(plTarget);
                    ItemTimeService.gI().sendItemTime(plTarget, 4133, timeSocola / 1000);
                }
                if (mobTarget != null) {
                    EffectSkillService.gI().sendMobToSocola(player, mobTarget, timeSocola);
                }
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.DICH_CHUYEN_TUC_THOI:
                int timeChoangDCTT = SkillUtil.getTimeDCTT(player.playerSkill.skillSelect.point);
                if (plTarget != null) {
                    if (player.isBoss) {
                        Service.gI().chat(player, "Dịch chuyển tức thời");
                    }
                    Service.gI().setPos(player, plTarget.location.x, plTarget.location.y);
                    playerAttackPlayer(player, plTarget, miss);
                    EffectSkillService.gI().setBlindDCTT(plTarget, System.currentTimeMillis(), timeChoangDCTT);
                    EffectSkillService.gI().sendEffectPlayer(player, plTarget, EffectSkillService.TURN_ON_EFFECT, EffectSkillService.BLIND_EFFECT);
                    PlayerService.gI().sendInfoHpMpMoney(plTarget);
                    ItemTimeService.gI().sendItemTime(plTarget, 3779, timeChoangDCTT / 1000);
                }
                if (mobTarget != null) {
                    Service.gI().setPos(player, mobTarget.location.x, mobTarget.location.y);
                    playerAttackMob(player, mobTarget, false, false);
                    mobTarget.effectSkill.setStartBlindDCTT(System.currentTimeMillis(), timeChoangDCTT);
                    EffectSkillService.gI().sendEffectMob(player, mobTarget, EffectSkillService.TURN_ON_EFFECT, EffectSkillService.BLIND_EFFECT);
                }
                player.nPoint.isCrit100 = true;
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.THOI_MIEN:
                EffectSkillService.gI().sendEffectUseSkill(player, Skill.THOI_MIEN);
                int timeSleep = SkillUtil.getTimeThoiMien(player.playerSkill.skillSelect.point);
                if (plTarget != null) {
                    EffectSkillService.gI().setThoiMien(plTarget, System.currentTimeMillis(), timeSleep);
                    EffectSkillService.gI().sendEffectPlayer(player, plTarget, EffectSkillService.TURN_ON_EFFECT, EffectSkillService.SLEEP_EFFECT);
                    ItemTimeService.gI().sendItemTime(plTarget, 3782, timeSleep / 1000);
                }
                if (mobTarget != null) {
                    mobTarget.effectSkill.setThoiMien(System.currentTimeMillis(), timeSleep);
                    EffectSkillService.gI().sendEffectMob(player, mobTarget, EffectSkillService.TURN_ON_EFFECT, EffectSkillService.SLEEP_EFFECT);
                }
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.TROI:
                EffectSkillService.gI().sendEffectUseSkill(player, Skill.TROI);
                int timeHold = SkillUtil.getTimeTroi(player.playerSkill.skillSelect.point);
                if (plTarget instanceof Boss && ((Boss) plTarget).id == BossID.BABY) {
                    timeHold = 5000;
                }
                if (mobTarget instanceof GauTuongCuop) {
                    timeHold = 5000;
                }
                EffectSkillService.gI().removeUseTroi(player);
                EffectSkillService.gI().setUseTroi(player, System.currentTimeMillis(), timeHold);
                if (plTarget != null && plTarget.playerSkill != null && (!plTarget.playerSkill.prepareQCKK && !plTarget.playerSkill.prepareLaze && !plTarget.playerSkill.prepareTuSat)) {
                    player.effectSkill.plAnTroi = plTarget;
                    EffectSkillService.gI().sendEffectPlayer(player, plTarget, EffectSkillService.TURN_ON_EFFECT, EffectSkillService.HOLD_EFFECT);
                    EffectSkillService.gI().setAnTroi(plTarget, player, System.currentTimeMillis(), timeHold);
                }
                if (mobTarget != null) {
                    player.effectSkill.mobAnTroi = mobTarget;
                    EffectSkillService.gI().sendEffectMob(player, mobTarget, EffectSkillService.TURN_ON_EFFECT, EffectSkillService.HOLD_EFFECT);
                    mobTarget.effectSkill.setTroi(System.currentTimeMillis(), timeHold);
                }
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
        }
        if (!player.isBoss) {
            if (player.playerSkill != null && player.playerSkill.skillSelect != null && player.playerSkill.skillSelect.template != null) {
                int skillId = player.playerSkill.skillSelect.template.id;
                switch (skillId) {
                    case Skill.KAMEJOKO:
                    case Skill.MASENKO:
                    case Skill.ANTOMIC:
                    case Skill.DRAGON:
                    case Skill.DEMON:
                    case Skill.GALICK:
                    case Skill.LIEN_HOAN:
                    case Skill.KAIOKEN:
                    case Skill.QUA_CAU_KENH_KHI:
                    case Skill.MAKANKOSAPPO:
                    case Skill.DICH_CHUYEN_TUC_THOI:
                        player.effectSkin.lastTimeAttack = System.currentTimeMillis();
                        break;
                }
                AchievementService.gI().checkDoneTaskUseSkill(player);
                player.doesNotAttack = false;
                player.lastTimePlayerNotAttack = System.currentTimeMillis();
            } else {
            }
        }
    }

    public void useSkillAlone(Player player) {
        if (player == null || player.playerSkill == null || player.playerSkill.skillSelect == null || player.playerSkill.skillSelect.template == null) {
            return;
        }
        List<Mob> mobs;
        List<Player> players;
        switch (player.playerSkill.skillSelect.template.id) {
            case Skill.THAI_DUONG_HA_SAN:
                int timeStun = SkillUtil.getTimeStun(player.playerSkill.skillSelect.point);
                if (player.setClothes != null && player.setClothes.thienXinHang == 5) {
                    timeStun *= 2;
                }
                mobs = new ArrayList<>();
                players = new ArrayList<>();
                if (player.zone != null && player.zone.map != null && !MapService.gI().isMapOffline(player.zone.map.mapId)) {
                    List<Player> playersMap;
                    if (player.isBoss) {
                        playersMap = player.zone.getNotBosses();
                    } else {
                        playersMap = player.zone.getHumanoids();
                    }
                    for (Player pl : playersMap) {
                        if (pl != null && !player.equals(pl) && pl.nPoint != null && !pl.nPoint.khangTDHS) {
                            if (Util.getDistance(player, pl) <= SkillUtil.getRangeStun(player.playerSkill.skillSelect.point)
                                    && canAttackPlayer(player, pl)) {
                                if (player.isPet && ((Pet) player).master.equals(pl)) {
                                    continue;
                                }
                                String[] text = {"Mắt của ta", "Chói mắt quá", "Đui mắt rồi", "Mù mắt rồi"};
                                Service.gI().chat(pl, text[Util.nextInt(text.length)]);
                                EffectSkillService.gI().startStun(pl, System.currentTimeMillis(), timeStun);
                                players.add(pl);
                            }
                        }
                    }
                }
                if (!player.isBoss && player.zone != null && player.zone.mobs != null) {
                    for (Mob mob : new ArrayList<>(player.zone.mobs)) {
                        if (mob != null && Util.getDistance(player, mob) <= SkillUtil.getRangeStun(player.playerSkill.skillSelect.point)) {
                            mob.effectSkill.startStun(System.currentTimeMillis(), timeStun);
                            mobs.add(mob);
                        }
                    }
                }
                EffectSkillService.gI().sendEffectBlindThaiDuongHaSan(player, players, mobs, timeStun);
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.DE_TRUNG:
                EffectSkillService.gI().sendEffectUseSkill(player, Skill.DE_TRUNG);
                if (player.mobMe != null) {
                    player.mobMe.mobMeDie();
                    player.mobMe.dispose();
                    player.mobMe = null;
                }
                player.mobMe = new MobMe(player);
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.BIEN_KHI:
                EffectSkillService.gI().startUseSkillMonkey(player);
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.KHIEN_NANG_LUONG:
                EffectSkillService.gI().setStartShield(player);
                EffectSkillService.gI().sendEffectPlayer(player, player, EffectSkillService.TURN_ON_EFFECT, EffectSkillService.SHIELD_EFFECT);
                ItemTimeService.gI().sendItemTime(player, 3784, player.effectSkill.timeShield / 1000);
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            // ==================== DIVINE ASCENSION 120B (SELF / AOE SKILLS) ====================
            case Skill.NGUNG_DONG_THOI_GIAN:
                handleTimeStop(player);
                break;
            case Skill.DAO_NGUOC_THOI_GIAN:
                handleTimeRewind(player);
                break;
            case Skill.BAN_NANG_TU_VE:
                handleUiReflex(player);
                break;
            case Skill.BAO_NO_THAN_HUY_DIET:
                handleHakaiOverdrive(player);
                break;
            case Skill.MUA_THIEN_THACH_DIET_THE:
                handleMeteorRain(player);
                break;
            case Skill.HUYT_SAO:
                int tileHP = SkillUtil.getPercentHPHuytSao(player.playerSkill.skillSelect.point);
                if (player.zone != null && player.zone.map != null) {
                    if (!MapService.gI().isMapOffline(player.zone.map.mapId)) {
                        if (!player.isBoss) {
                            List<Player> playersMap = player.zone.getHumanoids();
                            for (Player pl : playersMap) {
                                if (pl == null || pl.nPoint == null) {
                                    continue;
                                }
                                if (pl.effectSkill != null && pl.effectSkill.useTroi) {
                                    EffectSkillService.gI().removeUseTroi(pl);
                                }
                                if (!pl.isBoss && pl.gender != ConstPlayer.NAMEC
                                        && player.cFlag == pl.cFlag) {
                                    EffectSkillService.gI().setStartHuytSao(pl, tileHP);
                                    EffectSkillService.gI().sendEffectPlayer(pl, pl, EffectSkillService.TURN_ON_EFFECT, EffectSkillService.HUYT_SAO_EFFECT);
                                    pl.nPoint.calPoint();
                                    pl.nPoint.setHP((long) pl.nPoint.hp + ((long) pl.nPoint.hp * tileHP / 100L));
                                    Service.gI().point(pl);
                                    Service.gI().Send_Info_NV(pl);
                                    ItemTimeService.gI().sendItemTime(pl, 3781, 30);
                                    PlayerService.gI().sendInfoHpMp(pl);
                                } else if (!pl.isBoss && pl.gender == ConstPlayer.NAMEC && player.cFlag == pl.cFlag) {
                                    long hpLoss = (long) pl.nPoint.hpMax * 10L / 100L;
                                    pl.nPoint.setHP((long) pl.nPoint.hp - (hpLoss < pl.nPoint.hp ? hpLoss : 0L));
                                    Service.gI().point(pl);
                                    Service.gI().Send_Info_NV(pl);
                                }
                            }
                        } else {
                            List<Player> playersMap = player.zone.getBosses();
                            for (Player pl : playersMap) {
                                if (pl == null || pl.nPoint == null) {
                                    continue;
                                }
                                if (pl.effectSkill != null && pl.effectSkill.useTroi) {
                                    EffectSkillService.gI().removeUseTroi(pl);
                                }
                                EffectSkillService.gI().setStartHuytSao(pl, tileHP);
                                EffectSkillService.gI().sendEffectPlayer(pl, pl, EffectSkillService.TURN_ON_EFFECT, EffectSkillService.HUYT_SAO_EFFECT);
                                pl.nPoint.calPoint();
                                pl.nPoint.setHP((long) pl.nPoint.hp + ((long) pl.nPoint.hp * tileHP / 100L));
                                Service.gI().point(pl);
                                Service.gI().Send_Info_NV(pl);
                                ItemTimeService.gI().sendItemTime(pl, 3781, 30);
                                PlayerService.gI().sendInfoHpMp(pl);
                            }
                        }
                    } else {
                        EffectSkillService.gI().setStartHuytSao(player, tileHP);
                        EffectSkillService.gI().sendEffectPlayer(player, player, EffectSkillService.TURN_ON_EFFECT, EffectSkillService.HUYT_SAO_EFFECT);
                        player.nPoint.calPoint();
                        player.nPoint.setHP((long) player.nPoint.hp + ((long) player.nPoint.hp * tileHP / 100L));
                        Service.gI().point(player);
                        Service.gI().Send_Info_NV(player);
                        ItemTimeService.gI().sendItemTime(player, 3781, 30);
                        PlayerService.gI().sendInfoHpMp(player);
                    }
                }
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                break;
            case Skill.TAI_TAO_NANG_LUONG:
                EffectSkillService.gI().startCharge(player);
                affterUseSkill(player, player.playerSkill.skillSelect.template.id);
                Service.gI().sendEffAllPlayer(player, 284, 1, -1, -1);
                break;
            case Skill.TU_SAT:
                if (player.isBoss) {
                    player.playerSkill.prepareTuSat = false;
                    PENDING_TU_SAT.remove(player);
                    return;
                }
                if (!player.playerSkill.prepareTuSat) {
                    //gồng tự sát
                    PENDING_TU_SAT.remove(player);
                    player.playerSkill.prepareTuSat = true;
                    player.playerSkill.lastTimePrepareTuSat = System.currentTimeMillis();
                    sendPlayerPrepareBom(player, 2000);
                    if (!player.isBoss && !player.isPet) {
                        scheduleTuSatExplosion(player, player.playerSkill.skillSelect, 2000L);
                    }
                } else {
                    if (!player.isBoss && !player.isPet) {
                        if (!Util.canDoWithTime(player.playerSkill.lastTimePrepareTuSat, 1500)) {
                            return;
                        }
                        PENDING_TU_SAT.remove(player);
                        executeTuSatExplosion(player, player.playerSkill.skillSelect);
                        return;
                    }
                    long elapsed = System.currentTimeMillis() - player.playerSkill.lastTimePrepareTuSat;
                    long delayMs = Math.max(0L, 1500L - elapsed);
                    scheduleTuSatExplosion(player, player.playerSkill.skillSelect, delayMs);
                }
                break;
        }
    }

    private void scheduleTuSatExplosion(Player player, Skill tuSatSkill, long delayMs) {
        final long token = TU_SAT_TOKEN_SEQ.incrementAndGet();
        boolean scheduled = false;
        synchronized (PENDING_TU_SAT) {
            if (!PENDING_TU_SAT.containsKey(player)) {
                PENDING_TU_SAT.put(player, token);
                scheduled = true;
            }
        }
        if (scheduled) {
            try {
                TU_SAT_EXECUTOR.schedule(() -> {
                    try {
                        executeTuSatExplosion(player, tuSatSkill, token);
                    } catch (Exception e) {
                        Logger.logException(SkillService.class, e);
                    } finally {
                        synchronized (PENDING_TU_SAT) {
                            Long cur = PENDING_TU_SAT.get(player);
                            if (cur != null && cur.longValue() == token) {
                                PENDING_TU_SAT.remove(player);
                            }
                        }
                    }
                }, delayMs, TimeUnit.MILLISECONDS);
            } catch (RuntimeException e) {
                synchronized (PENDING_TU_SAT) {
                    Long cur = PENDING_TU_SAT.get(player);
                    if (cur != null && cur.longValue() == token) {
                        PENDING_TU_SAT.remove(player);
                    }
                }
                throw e;
            }
        }
    }

    private void executeTuSatExplosion(Player player, Skill tuSatSkill) {
        executeTuSatExplosion(player, tuSatSkill, null);
    }

    private void executeTuSatExplosion(Player player, Skill tuSatSkill, Long expectedToken) {
        if (player == null || player.playerSkill == null) {
            return;
        }
        if (player.isBoss) {
            player.playerSkill.prepareTuSat = false;
            return;
        }
        if (expectedToken != null) {
            Long cur = PENDING_TU_SAT.get(player);
            if (cur == null || cur.longValue() != expectedToken.longValue()) {
                return;
            }
        }
        if (!player.playerSkill.prepareTuSat) {
            return;
        }
        if (expectedToken != null && (player.isBoss || player.isPet)
                && player.playerSkill.skillSelect != null && tuSatSkill != null
                && player.playerSkill.skillSelect != tuSatSkill) {
            return;
        }
        player.playerSkill.prepareTuSat = false;
        map.Zone zone = player.zone;
        if (player.isDie() || zone == null || zone.map == null || player.nPoint == null) {
            return;
        }
        Skill skillRef = tuSatSkill != null ? tuSatSkill : player.playerSkill.skillSelect;
        if (skillRef == null) {
            return;
        }
        int rangeBom = SkillUtil.getRangeBom(skillRef.point);
        if (player.setClothes != null && player.setClothes.cadicM >= 2) {
            rangeBom = SkillUtil.getRangeBom(skillRef.point) + 200;
        }
        long dame = player.nPoint.hp;
        if (player.setClothes != null) {
            if (player.setClothes.cadicM == 4) {
                dame += (long) player.nPoint.hpMax * 20L / 100L;
            } else if (player.setClothes.cadicM == 5) {
                dame += (long) player.nPoint.hpMax * 50L / 100L;
            }
        }
        if (!player.isBoss) {
            for (Mob mob : new ArrayList<>(zone.mobs)) {
                if (mob != null && !mob.isDie() && Util.getDistance(player, mob) <= rangeBom) { //khoảng cách có tác dụng bom
                    mob.injured(player, dame, true);
                }
            }
        }
        List<Player> playersMap;
        if (player.isBoss) {
            playersMap = new ArrayList<>(zone.getNotBosses());
        } else {
            playersMap = new ArrayList<>(zone.getHumanoids());
        }
        if (!MapService.gI().isMapOffline(zone.map.mapId)) {
            boolean isMonkey = player.effectSkill != null && player.effectSkill.isMonkey;
            boolean isYardartMap = MapService.gI().isMapYardart(zone.map.mapId);
            for (Player pl : playersMap) {
                if (pl != null && !player.equals(pl) && canAttackPlayer(player, pl) && Util.getDistance(player, pl) <= rangeBom) {
                    long targetDame;
                    if (player.isBoss && !pl.isBoss && isBossPercentHpScalingEnabled(player)) {
                        targetDame = calculateBossPercentHpDamage(player, pl, skillRef);
                    } else {
                        targetDame = pl.isBoss ? (isMonkey ? dame / 3L : dame / 2L) : dame;
                    }
                    pl.injured(player, targetDame, isYardartMap, false);
                    PlayerService.gI().sendInfoHpMpMoney(pl);
                    Service.gI().Send_Info_NV(pl);
                }
            }
        }
        if (player.playerSkill.skillSelect != null && player.playerSkill.skillSelect.template != null
                && player.playerSkill.skillSelect.template.id == Skill.TU_SAT) {
            affterUseSkill(player, Skill.TU_SAT);
        } else if (skillRef != null) {
            skillRef.lastTimeUseThisSkill = System.currentTimeMillis() - 1;
            player.nPoint.setMp(0);
            PlayerService.gI().sendInfoHpMpMoney(player);
        }
        if (!player.isBoss && !player.isPet) {
            sendPlayerStopChargeSkill(player);
            player.setDie();
        }
        if (player.effectSkill != null && player.effectSkill.tiLeHPHuytSao != 0) {
            player.effectSkill.tiLeHPHuytSao = 0;
            EffectSkillService.gI().removeHuytSao(player);
        }
    }

    private void useSkillBuffToPlayer(Player player, Player plTarget) {
        Message msg = null;
        if (player == null || player.playerSkill == null || player.playerSkill.skillSelect == null
                || player.playerSkill.skillSelect.template == null || player.zone == null) {
            return;
        }
        if (player.playerSkill.skillSelect.template.id == Skill.TRI_THUONG) {
            List<Player> players = new ArrayList<>();
            int percentTriThuong = SkillUtil.getPercentTriThuong(player.playerSkill.skillSelect.point);
            int point = player.playerSkill.skillSelect.point;
            if (canHsPlayer(player, plTarget)) {
                players.add(plTarget);
                List<Player> playersMap = player.zone.getNotBosses();
                for (Player pl : playersMap) {
                    if (pl != null && !pl.equals(plTarget) && point > 1) {
                        if (canHsPlayer(player, pl) && Util.getDistance(player, pl) <= 300) {
                            players.add(pl);
                        }
                    }
                }
                for (Player pl : players) {
                    try {
                        msg = new Message(-60);
                        msg.writer().writeInt((int) player.id); //id pem
                        msg.writer().writeByte(player.playerSkill.skillSelect.skillId); //skill pem
                        msg.writer().writeByte(1); //số người pem
                        msg.writer().writeInt((int) pl.id); //id ăn pem
                        msg.writer().writeByte(0); //read continue
                        Service.gI().sendMessAllPlayerInMap(pl, msg);
                        boolean isDie = pl.isDie();
                        player.nPoint.setHP((long) player.nPoint.getHP() + ((long) player.nPoint.hpMax * percentTriThuong / 100L));
                        pl.nPoint.setHP((long) pl.nPoint.getHP() + ((long) pl.nPoint.hpMax * percentTriThuong / 100L));
                        pl.nPoint.setMP((long) pl.nPoint.getMP() + ((long) pl.nPoint.mpMax * percentTriThuong / 100L));
                        if (isDie) {
                            AchievementService.gI().checkDoneTask(pl, ConstAchievement.CHAM_SOC_DAC_BIET);
                            Service.gI().chat(pl, "Cảm ơn " + player.name + " đã hồi sinh mình");
                            Service.gI().Send_Info_NV(player);
                            Service.gI().hsChar(pl, pl.nPoint.getHP(), pl.nPoint.getMP());
                            PlayerService.gI().sendInfoHpMpMoney(pl);
                            PlayerService.gI().sendInfoHpMp(player);
                        } else {
                            Service.gI().chat(pl, "Cảm ơn " + player.name + " đã cứu mình");
                            Service.gI().Send_Info_NV(player);
                            PlayerService.gI().sendInfoHpMp(pl);
                            PlayerService.gI().sendInfoHpMp(player);
                        }
                        Service.gI().Send_Info_NV(pl);
                    } catch (Exception e) {
                        e.printStackTrace();
                    } finally {
                        if (msg != null) {
                            msg.cleanup();
                        }
                    }
                }
            }
            affterUseSkill(player, player.playerSkill.skillSelect.template.id);
        }
    }

    private void phanSatThuong(Player plAtt, Player plTarget, long dame) {
        if (plAtt != null && plAtt.nPoint != null && plTarget != null && plTarget.nPoint != null) {
            int percentPST = plTarget.nPoint.tlPST;
            if (percentPST != 0) {
                long rawDamePST = Math.max(0L, dame) * (long) percentPST / 100L;
                int damePST = (int) Math.min((long) Integer.MAX_VALUE, Math.max(0L, rawDamePST));
                Message msg = null;
                try {
                    msg = new Message(56);
                    msg.writer().writeInt((int) plAtt.id);
                    if (damePST >= plAtt.nPoint.hp) {
                        damePST = Math.max(0, plAtt.nPoint.hp - 1);
                    }
                    if (plAtt.isBoss && !(plAtt instanceof Broly || plAtt instanceof SuperBroly)) {
                        if (damePST > plAtt.nPoint.hpMax / 100) {
                            int giamdame = 0;
                            if (plAtt.nPoint.hpMax / 200 > 1) {
                                giamdame = Util.nextInt(plAtt.nPoint.hpMax / 200);
                            }
                            damePST = Math.max(0, plAtt.nPoint.hpMax / 100 - giamdame);
                        }
                    }
                    damePST = plAtt.injured(plAtt, damePST, true, false);
                    msg.writer().writeInt(plAtt.nPoint.hp);
                    msg.writer().writeInt(damePST);
                    msg.writer().writeBoolean(false);
                    msg.writer().writeByte(36);
                    Service.gI().sendMessAllPlayerInMap(plAtt, msg);
                } catch (Exception e) {
                    Logger.logException(SkillService.class, e);
                } finally {
                    if (msg != null) {
                        msg.cleanup();
                    }
                }
            }
        }
    }

    private void hutHPMP(Player player, long dame, Player pl, Mob mob) {
        if (player == null || player.nPoint == null) {
            return;
        }
        int tiLeHutHp = player.nPoint.getTileHutHp(mob != null);
        int tiLeHutMp = player.nPoint.getTiLeHutMp();
        long rawHpHoi = Math.max(0L, dame) * (long) Math.max(0, tiLeHutHp) / 100L;
        long rawMpHoi = Math.max(0L, dame) * (long) Math.max(0, tiLeHutMp) / 100L;
        int hpHoi = (int) Math.min((long) Integer.MAX_VALUE, Math.max(0L, rawHpHoi));
        int mpHoi = (int) Math.min((long) Integer.MAX_VALUE, Math.max(0L, rawMpHoi));
        if (hpHoi > 0 || mpHoi > 0) {
            int x = -1;
            int y = -1;
            if (pl != null) {
                x = pl.location.x;
                y = pl.location.y;
            } else if (mob != null) {
                x = mob.location.x;
                y = mob.location.y;
            }
            EffectMapService.gI().sendEffectMapToAllInMap(player, 37, 3, 1, x, y, -1);
            PlayerService.gI().hoiPhuc(player, hpHoi, mpHoi);
        }
    }

    private boolean isBossPercentHpScalingEnabled(Player boss) {
        if (boss == null || !boss.isBoss || boss.nPoint == null || boss.nPoint.dameg <= 10) {
            return false;
        }
        return !(boss instanceof AnTrom
                || boss instanceof OngGiaNoel
                || boss instanceof LanCon
                || boss instanceof SuperRank
                || boss instanceof The23rdMartialArtCongress
                || boss instanceof DeathOrAliveArena
                || boss instanceof Yardart);
    }

    private long calculateBossPercentHpDamage(Player boss, Player target, Skill usedSkill) {
        long targetHpMax = Math.max(1L, (long) target.nPoint.hpMax);
        long bossHpMax = Math.max(1L, (long) boss.nPoint.hpMax);
        int minPct;
        int maxPct;
        int specialCapPct;
        if (bossHpMax < 20_000_000L) {
            minPct = 4;
            maxPct = 6;
            specialCapPct = 12;
        } else if (bossHpMax < 150_000_000L) {
            minPct = 7;
            maxPct = 10;
            specialCapPct = 18;
        } else if (bossHpMax < 1_000_000_000L) {
            minPct = 10;
            maxPct = 14;
            specialCapPct = 25;
        } else {
            minPct = 15;
            maxPct = 20;
            specialCapPct = 35;
        }
        int pct = Util.nextInt(minPct, maxPct);
        if (usedSkill != null && usedSkill.template != null) {
            int sid = usedSkill.template.id;
            if (sid == Skill.QUA_CAU_KENH_KHI
                    || sid == Skill.MAKANKOSAPPO
                    || sid == Skill.SUPER_KAME
                    || sid == Skill.LIEN_HOAN_CHUONG
                    || sid == Skill.DICH_CHUYEN_TUC_THOI) {
                pct = Math.min(specialCapPct, pct * 3 / 2);
            }
        }
        long dame = Math.max(1L, targetHpMax * (long) pct / 100L);
        int jitter = Util.nextInt(-5, 5);
        dame = Math.max(1L, dame + (dame * jitter / 100L));
        if (target.isPet) {
            dame = Math.max(1L, dame * 70L / 100L);
        }
        return Math.min(2_147_483_647L, Math.max(1L, dame));
    }

    private void playerAttackPlayer(Player plAtt, Player plInjure, boolean miss) {
        playerAttackPlayer(plAtt, plInjure, miss, null);
    }

    private void playerAttackPlayer(Player plAtt, Player plInjure, boolean miss, Skill skillOverride) {
        if (plAtt == null || plInjure == null || plAtt.nPoint == null || plInjure.nPoint == null) {
            return;
        }
        Skill usedSkill = (skillOverride != null) ? skillOverride : (plAtt.playerSkill != null ? plAtt.playerSkill.skillSelect : null);
        if (usedSkill == null) {
            return;
        }
        long dameAttack;
        if (plAtt.isBoss && !plInjure.isBoss && isBossPercentHpScalingEnabled(plAtt)) {
            dameAttack = calculateBossPercentHpDamage(plAtt, plInjure, usedSkill);
            plAtt.nPoint.isCrit = false;
        } else {
            if (plInjure.effectSkill != null && plInjure.effectSkill.anTroi) {
                plAtt.nPoint.isCrit100 = true;
            }
            dameAttack = plAtt.nPoint.getDameAttack(false, skillOverride);
            if (plAtt.isPl() && plAtt.effectSkin != null && plAtt.effectSkin.isXDame) {
                plAtt.effectSkin.isXDame = false;
                if (plInjure.isBoss) {
                    dameAttack /= 3;
                }
            }
            if (plInjure instanceof Yardart && dameAttack >= plInjure.nPoint.hp) {
                dameAttack = Math.max(0L, plInjure.nPoint.hp - 1L);
            }
        }
        int dameHit = plInjure.injured(plAtt, miss ? 0 : dameAttack, false, false);
        int damePST = plInjure.effectSkill != null && plInjure.effectSkill.isShielding && plInjure.idMark != null ? plInjure.idMark.getDamePST() : dameHit;
        phanSatThuong(plAtt, plInjure, miss ? 0 : damePST);
        hutHPMP(plAtt, dameHit, plInjure, null);
        Message msg = null;
        try {
            msg = new Message(-60);
            msg.writer().writeInt((int) plAtt.id); //id pem
            msg.writer().writeByte(usedSkill.skillId); //skill pem
            msg.writer().writeByte(1); //số người pem
            msg.writer().writeInt((int) plInjure.id); //id ăn pem
            msg.writer().writeByte(1); //read continue
            msg.writer().writeByte(0); //type skill
            msg.writer().writeInt(dameHit); //dame ăn
            msg.writer().writeBoolean(plInjure.isDie()); //is die
            msg.writer().writeBoolean(plAtt.nPoint.isCrit); //crit
            Service.gI().sendMessAllPlayerInMap(plAtt, msg);
            Service.gI().reload_HP_NV(plInjure);
            if (plAtt.isPl() && plInjure.isPl() && plAtt.typePk == ConstPlayer.PK_PVP_2 && plInjure.typePk == ConstPlayer.PK_PVP_2) {
                long tnsm = plAtt.nPoint.calSucManhTiemNang(dameHit / 10) / (Math.abs(Service.gI().getCurrLevel(plAtt) - Service.gI().getCurrLevel(plInjure)) + 1);
                Service.gI().addSMTN(plInjure, (byte) 2, tnsm, false);
            }
            if (plInjure.isDie() && !plAtt.isBoss && !plInjure.isBoss && plAtt.fightMabu != null
                    && plInjure.zone != null && plInjure.zone.map != null && MapService.gI().isMapMaBu(plInjure.zone.map.mapId)) {
                plAtt.fightMabu.changePoint((byte) 5);
            }
        } catch (Exception e) {
            Logger.logException(SkillService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private void playerAttackMob(Player plAtt, Mob mob, boolean miss, boolean dieWhenHpFull) {
        playerAttackMob(plAtt, mob, miss, dieWhenHpFull, null);
    }

    private void playerAttackMob(Player plAtt, Mob mob, boolean miss, boolean dieWhenHpFull, Skill skillOverride) {
        if (mob == null || mob.isDie() || plAtt == null || plAtt.nPoint == null || plAtt.playerSkill == null) {
            return;
        }

        long dameHit = plAtt.nPoint.getDameAttack(true, skillOverride);

        if (plAtt.effectSkin != null && plAtt.effectSkin.isXDame) {
            plAtt.effectSkin.isXDame = false;
        }

        if (plAtt.charms != null && plAtt.charms.tdBatTu > System.currentTimeMillis() && plAtt.nPoint.hp <= 1) {
            if (plAtt.nPoint.hp < 1) {
                plAtt.nPoint.hp = 1;
            }
            if (!plAtt.isPet) {
                dameHit = 0;
                Service.gI().sendThongBao(plAtt, "Bạn đang được bùa bất tử bảo vệ không thể tấn công!");
            }
        }

        if (plAtt.charms != null && plAtt.charms.tdManhMe > System.currentTimeMillis()) {
            dameHit += (dameHit * 150 / 100);
        }

        if (plAtt.isPet) {
            Pet pet = (Pet) plAtt;
            if (pet.master != null && pet.master.charms != null && pet.master.charms.tdDeTu > System.currentTimeMillis()) {
                dameHit *= 2;
            }
        }

        if (miss) {
            dameHit = 0;
        }

        dameHit = Math.min(dameHit, 2_147_483_647);

        if (mob.point == null) {
            return;
        }
        long hpBefore = Math.max(0L, (long) mob.point.hp);
        sendPlayerAttackMob(plAtt, mob, skillOverride);
        mob.injured(plAtt, dameHit, dieWhenHpFull);
        long actualDamage = Math.max(0L, hpBefore - Math.max(0L, (long) mob.point.hp));
        hutHPMP(plAtt, actualDamage, null, mob);
    }

    public void sendPlayerPrepareSkill(Player player, int affterMiliseconds) {
        Message msg = null;
        try {
            msg = new Message(-45);
            msg.writer().writeByte(4);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(player.playerSkill.skillSelect.skillId);
            msg.writer().writeShort(affterMiliseconds);
            Service.gI().sendMessAllPlayerInMap(player, msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendPlayerStopChargeSkill(Player player) {
        if (player == null || player.playerSkill == null) {
            return;
        }
        if (player.isBoss) {
            player.playerSkill.prepareTuSat = false;
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-45);
            msg.writer().writeByte(5);
            msg.writer().writeInt((int) player.id);
            short skillId = (player.playerSkill.skillSelect != null) ? player.playerSkill.skillSelect.skillId : -1;
            msg.writer().writeShort(skillId);
            Service.gI().sendMessAllPlayerInMap(player, msg);
        } catch (Exception e) {
            Logger.logException(SkillService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendPlayerPrepareBom(Player player, int affterMiliseconds) {
        Message msg = null;
        try {
            msg = new Message(-45);
            msg.writer().writeByte(7);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeShort(player.playerSkill.skillSelect.skillId);
            msg.writer().writeShort(affterMiliseconds);
            Service.gI().sendMessAllPlayerInMap(player, msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public boolean canUseSkillWithMana(Player player) {
        if (player != null && player.playerSkill != null && player.playerSkill.skillSelect != null && player.playerSkill.skillSelect.template != null) {
            if (player.playerSkill.skillSelect.template.id == Skill.KAIOKEN) {
                long hpUse = (long) player.nPoint.hpMax * 10L / 100L;
                if (player.setClothes != null) {
                    if (player.setClothes.thanVuTruKaio == 4) {
                        hpUse = (long) player.nPoint.hpMax * 5L / 100L;
                    } else if (player.setClothes.thanVuTruKaio == 5) {
                        hpUse = (long) player.nPoint.hpMax * 3L / 100L;
                    }
                }
                if (player.isBoss && player instanceof Rival) {
                    hpUse = 0;
                }
                if (player.nPoint.hp <= hpUse) {
                    return false;
                }
            }
            switch (player.playerSkill.skillSelect.template.manaUseType) {
                case 0 -> {
                    return player.nPoint.mp >= player.playerSkill.skillSelect.manaUse;
                }
                case 1 -> {
                    long mpUse = Math.min((long) Integer.MAX_VALUE, Math.max(0L, (long) player.nPoint.mpMax * player.playerSkill.skillSelect.manaUse / 100L));
                    return player.nPoint.mp >= mpUse;
                }
                case 2 -> {
                    return player.nPoint.mp > 0;
                }
                default -> {
                    return false;
                }
            }
        } else {
            return false;
        }
    }

    public boolean canUseSkillWithCooldown(Player player) {
        if (player == null || player.playerSkill == null || player.playerSkill.skillSelect == null) {
            return false;
        }
        return Util.canDoWithTime(player.playerSkill.skillSelect.lastTimeUseThisSkill,
                Math.max(0, player.playerSkill.skillSelect.coolDown - 50));
    }

    public void affterUseSkill(Player player, int skillId) {
        if (player == null || player.nPoint == null) {
            return;
        }
        Intrinsic intrinsic = player.playerIntrinsic != null ? player.playerIntrinsic.intrinsic : null;
        if (intrinsic != null) {
            switch (skillId) {
                case Skill.DICH_CHUYEN_TUC_THOI -> {
                    if (intrinsic.id == 6) {
                        player.nPoint.dameAfter = intrinsic.param1;
                    }
                }
                case Skill.THOI_MIEN -> {
                    if (intrinsic.id == 7) {
                        player.nPoint.dameAfter = intrinsic.param1;
                    }
                }
                case Skill.SOCOLA -> {
                    if (intrinsic.id == 14) {
                        player.nPoint.dameAfter = intrinsic.param1;
                    }
                }
                case Skill.TROI -> {
                    if (intrinsic.id == 22) {
                        player.nPoint.dameAfter = intrinsic.param1;
                    }
                }
            }
        }
        setMpAffterUseSkill(player);
        setLastTimeUseSkill(player, skillId);
    }

    private void setMpAffterUseSkill(Player player) {
        if (player.playerSkill.skillSelect != null) {
            switch (player.playerSkill.skillSelect.template.manaUseType) {
                case 0 -> {
                    if (player.nPoint.mp >= player.playerSkill.skillSelect.manaUse) {
                        player.nPoint.setMp(player.nPoint.mp - player.playerSkill.skillSelect.manaUse);
                    }
                }
                case 1 -> {
                    int mpUse = (int) Math.min((long) Integer.MAX_VALUE, Math.max(0L, (long) player.nPoint.mpMax * player.playerSkill.skillSelect.manaUse / 100L));
                    if (player.nPoint.mp >= mpUse) {
                        player.nPoint.setMp(player.nPoint.mp - mpUse);
                    }
                }
                case 2 ->
                    player.nPoint.setMp(0);
            }
            PlayerService.gI().sendInfoHpMpMoney(player);
        }
    }

    private void setLastTimeUseSkill(Player player, int skillId) {
        if (player == null || player.playerSkill == null || player.playerSkill.skillSelect == null) {
            return;
        }
        Intrinsic intrinsic = player.playerIntrinsic != null ? player.playerIntrinsic.intrinsic : null;
        int intrinsicId = intrinsic != null ? intrinsic.id : -1;
        int intrinsicParam1 = intrinsic != null ? intrinsic.param1 : 0;
        int subTimeParam = 0;
        switch (skillId) {
            case Skill.TRI_THUONG -> {
                if (intrinsicId == 10) {
                    subTimeParam = intrinsicParam1;
                }
            }
            case Skill.THAI_DUONG_HA_SAN -> {
                if (intrinsicId == 3) {
                    subTimeParam = intrinsicParam1;
                }
            }
            case Skill.QUA_CAU_KENH_KHI -> {
                if (intrinsicId == 4) {
                    subTimeParam = intrinsicParam1;
                }
            }
            case Skill.KHIEN_NANG_LUONG -> {
                if (intrinsicId == 5 || intrinsicId == 15 || intrinsicId == 20) {
                    subTimeParam = intrinsicParam1;
                }
            }
            case Skill.MAKANKOSAPPO -> {
                if (intrinsicId == 11) {
                    subTimeParam = intrinsicParam1;
                }
            }
            case Skill.DE_TRUNG -> {
                if (intrinsicId == 12) {
                    subTimeParam = intrinsicParam1;
                }
            }
            case Skill.TU_SAT -> {
                if (intrinsicId == 19) {
                    subTimeParam = intrinsicParam1;
                }
            }
            case Skill.HUYT_SAO -> {
                if (intrinsicId == 21) {
                    subTimeParam = intrinsicParam1;
                }
            }
            case Skill.MASENKO -> {
                if (intrinsicId == 9) {
                    subTimeParam = intrinsicParam1;
                }
                if (player.setClothes != null) {
                    if (player.setClothes.nail == 4) {
                        subTimeParam = subTimeParam + 20; // Nếu nail = 4, cộng thêm 20
                    }

                    if (player.setClothes.nail == 5) {
                        subTimeParam = subTimeParam + 50; // Nếu nail = 5, cộng thêm 50
                    }
                }
            }
            case Skill.NGUNG_DONG_THOI_GIAN -> {
                if (player.setClothes != null && player.setClothes.whis >= 5) {
                    subTimeParam += 50;
                }
            }
            case Skill.HO_DEN_TRONG_LUC, Skill.BUNG_TAY_XOA_SO -> {
                if (player.setClothes != null && player.setClothes.ultraEgo >= 5) {
                    subTimeParam += 40;
                }
            }
        }
        player.playerSkill.skillSelect.lastTimeUseThisSkill = System.currentTimeMillis() - 1;
        int coolDown = player.playerSkill.skillSelect.coolDown;
        long lastTimeUseSkill = System.currentTimeMillis() - ((long) coolDown * subTimeParam / 100);
        if (subTimeParam != 0) {
            EffectSkillService.gI().setIntrinsic(player, skillId, coolDown, lastTimeUseSkill);
        }
    }

    private boolean canHsPlayer(Player player, Player plTarget) {
        if (plTarget == null) {
            return false;
        }
        if (plTarget.isBoss) {
            return false;
        }
        if (plTarget.typePk == ConstPlayer.PK_ALL) {
            return false;
        }
        if (plTarget.typePk == ConstPlayer.PK_PVP) {
            return false;
        }
        if (player.cFlag != 0) {
            if (plTarget.cFlag != 0 && plTarget.cFlag != player.cFlag) {
                return false;
            }
        } else {
            return plTarget.cFlag == 0;
        }
        return true;
    }

    public boolean canAttackPlayer(Player p1, Player p2) {
        if (p1 == null || p2 == null || p1.isDie() || p2.isDie()) {
            return false;
        }

        return canAttackPlayer2(p1, p2);
    }

    public boolean canAttackPlayer2(Player p1, Player p2) {

        if (p1.isNewPet || p2.isNewPet || (p1 instanceof NonInteractiveNPC) || (p2 instanceof NonInteractiveNPC)) {
            return false;
        }

        if (p1.typePk == ConstPlayer.PK_ALL || p2.typePk == ConstPlayer.PK_ALL) {
            return true;
        }
        if (p1.isPl() && p2.isPl() && (p1.idMark != null && p1.idMark.getKillCharId() == p2.id
                || p2.idMark != null && p2.idMark.getKillCharId() == p1.id)) {
            return true;
        }
        if ((p1.cFlag != 0 && p2.cFlag != 0)
                && (p1.cFlag == 8 || p2.cFlag == 8 || p1.cFlag != p2.cFlag)) {
            return true;
        }
        if (p1.pvp == null || p2.pvp == null) {
            return false;
        }
        return p1.pvp.isInPVP(p2) || p2.pvp.isInPVP(p1);
    }

    private void sendPlayerAttackMob(Player plAtt, Mob mob) {
        sendPlayerAttackMob(plAtt, mob, null);
    }

    private void sendPlayerAttackMob(Player plAtt, Mob mob, Skill skillOverride) {
        Skill usedSkill = (skillOverride != null) ? skillOverride : (plAtt.playerSkill != null ? plAtt.playerSkill.skillSelect : null);
        if (usedSkill == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(54);
            msg.writer().writeInt((int) plAtt.id);
            msg.writer().writeByte(usedSkill.skillId);
            msg.writer().writeByte(mob.id);
            Service.gI().sendMessAllPlayerInMap(plAtt, msg);
        } catch (IOException e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void selectSkill(Player player, int skillId) {
        if (player == null || player.playerSkill == null || player.playerSkill.skills == null) {
            return;
        }
        Skill oldSkill = player.playerSkill.skillSelect;
        for (Skill skill : player.playerSkill.skills) {
            if (skill != null && skill.skillId != -1 && skill.template != null && skill.template.id == skillId) {
                if (oldSkill != null && oldSkill != skill
                        && (player.playerSkill.prepareQCKK || player.playerSkill.prepareLaze)) {
                    player.playerSkill.prepareQCKK = false;
                    player.playerSkill.prepareLaze = false;
                    player.playerSkill.qckkEchoSeen = false;
                    player.playerSkill.lazeEchoSeen = false;
                    sendPlayerStopChargeSkill(player);
                }
                player.playerSkill.skillSelect = skill;
                break;
            }
        }
    }

    // ==================== DIVINE ASCENSION 120B SKILL IMPLEMENTATIONS ====================
    private void handleDivineAttackSkill(Player player, Player plTarget, Mob mobTarget, int skillId, boolean miss) {
        if (plTarget != null) {
            playerAttackPlayer(player, plTarget, miss);
        }
        if (mobTarget != null) {
            playerAttackMob(player, mobTarget, miss, false);
        }
        if (player.mobMe != null) {
            player.mobMe.attack(plTarget, mobTarget, miss);
        }
        int tx = plTarget != null && plTarget.location != null ? plTarget.location.x
                : (mobTarget != null && mobTarget.location != null ? mobTarget.location.x : (player.location != null ? player.location.x : 0));
        int ty = plTarget != null && plTarget.location != null ? plTarget.location.y
                : (mobTarget != null && mobTarget.location != null ? mobTarget.location.y : (player.location != null ? player.location.y : 0));
        byte tType = plTarget != null ? (byte) 1 : (mobTarget != null ? (byte) 2 : (byte) 0);
        int tId = plTarget != null ? (int) plTarget.id : (mobTarget != null ? mobTarget.id : -1);
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(player, skillId, tType, tId, tx, ty, 0, (byte) 0);
        affterUseSkill(player, skillId);
    }

    private void handleAngelSeal(Player player, Player plTarget, Mob mobTarget) {
        int tx = player.location != null ? player.location.x : 0;
        int ty = player.location != null ? player.location.y : 0;
        byte tType = 0;
        int tId = -1;
        if (plTarget != null && canAttackPlayer(player, plTarget)) {
            tType = 1;
            tId = (int) plTarget.id;
            if (plTarget.location != null) {
                tx = plTarget.location.x;
                ty = plTarget.location.y;
            }
            if (plTarget.effectSkill != null) {
                plTarget.effectSkill.isAngelSealed = true;
                plTarget.effectSkill.lastTimeAngelSeal = System.currentTimeMillis();
                plTarget.effectSkill.timeAngelSeal = 8000;
                if (plTarget.nPoint != null) {
                    plTarget.nPoint.calPoint();
                }
                services.DivineAscensionService.gI().broadcastDivineState(plTarget);
            }
            playerAttackPlayer(player, plTarget, false);
        }
        if (mobTarget != null) {
            if (tType == 0) {
                tType = 2;
                tId = mobTarget.id;
                if (mobTarget.location != null) {
                    tx = mobTarget.location.x;
                    ty = mobTarget.location.y;
                }
            }
            playerAttackMob(player, mobTarget, false, false);
        }
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                player, Skill.VONG_HAO_QUANG_PHONG_AN, tType, tId, tx, ty, 80, (byte) 0);
        affterUseSkill(player, Skill.VONG_HAO_QUANG_PHONG_AN);
    }

    private void handleTwelveUniverses(Player player, Player plTarget, Mob mobTarget) {
        double sec = player.effectSkill != null ? player.effectSkill.getUiChargeSeconds() : 0.0;
        int mult100 = (int) Math.round((1.0 + Math.min(2.5, sec * 0.083)) * 100.0);
        int tx = plTarget != null && plTarget.location != null ? plTarget.location.x
                : (mobTarget != null && mobTarget.location != null ? mobTarget.location.x : (player.location != null ? player.location.x : 0));
        int ty = plTarget != null && plTarget.location != null ? plTarget.location.y
                : (mobTarget != null && mobTarget.location != null ? mobTarget.location.y : (player.location != null ? player.location.y : 0));
        byte tType = plTarget != null ? (byte) 1 : (mobTarget != null ? (byte) 2 : (byte) 0);
        int tId = plTarget != null ? (int) plTarget.id : (mobTarget != null ? mobTarget.id : -1);

        if (plTarget != null) {
            playerAttackPlayer(player, plTarget, false);
        }
        if (mobTarget != null) {
            playerAttackMob(player, mobTarget, false, false);
        }
        if (player.effectSkill != null && player.effectSkill.isUiReflex) {
            player.effectSkill.isUiReflex = false;
            if (player.nPoint != null) {
                player.nPoint.calPoint();
            }
            services.DivineAscensionService.gI().broadcastDivineState(player);
        }
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                player, Skill.THAP_NHI_VU_TRU_TRAN, tType, tId, tx, ty, mult100, (byte) (mult100 >= 200 ? 0x01 : 0));
        affterUseSkill(player, Skill.THAP_NHI_VU_TRU_TRAN);
    }

    private void handleTimeStop(Player player) {
        int durMs = 3500;
        if (player.playerIntrinsic != null && player.playerIntrinsic.intrinsic != null && player.playerIntrinsic.intrinsic.id == 29) {
            durMs += player.playerIntrinsic.intrinsic.param1 * 1000;
        }
        long now = System.currentTimeMillis();
        int tx = player.location != null ? player.location.x : 0;
        int ty = player.location != null ? player.location.y : 0;
        int affectedId = -1;
        byte tType = 0;
        if (player.zone != null && !MapService.gI().isMapOffline(player.zone.map.mapId)) {
            for (Player other : new ArrayList<>(player.zone.getHumanoids())) {
                if (other == null || other == player || other.isDie() || !canAttackPlayer(player, other)) {
                    continue;
                }
                if (Util.getDistance(player, other) <= 380 && other.effectSkill != null) {
                    other.effectSkill.isTimeStopped = true;
                    other.effectSkill.lastTimeTimeStop = now;
                    other.effectSkill.timeTimeStop = durMs;
                    services.DivineAscensionService.gI().broadcastDivineState(other);
                    if (affectedId == -1) {
                        affectedId = (int) other.id;
                        tType = 1;
                        if (other.location != null) {
                            tx = other.location.x;
                            ty = other.location.y;
                        }
                    }
                }
            }
            if (player.zone.mobs != null) {
                for (Mob mob : new ArrayList<>(player.zone.mobs)) {
                    if (mob != null && !mob.isDie() && Util.getDistance(player, mob) <= 380 && mob.effectSkill != null) {
                        mob.effectSkill.setStartBlindDCTT(now, durMs);
                    }
                }
            }
        }
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                player, Skill.NGUNG_DONG_THOI_GIAN, tType, affectedId, tx, ty, durMs / 100, (byte) 0);
        affterUseSkill(player, Skill.NGUNG_DONG_THOI_GIAN);
    }

    private void handleTimeRewind(Player player) {
        int pct = 55;
        if (player.playerIntrinsic != null && player.playerIntrinsic.intrinsic != null && player.playerIntrinsic.intrinsic.id == 30) {
            pct += player.playerIntrinsic.intrinsic.param1;
        }
        if (player.setClothes != null && player.setClothes.whis >= 5) {
            pct += 40;
        }
        pct = Math.min(100, pct);
        if (player.effectSkill != null) {
            player.effectSkill.isStun = false;
            player.effectSkill.isTimeStopped = false;
            player.effectSkill.isAngelSealed = false;
            player.effectSkill.isHakaiStun = false;
            player.effectSkill.isLamCham = false;
        }
        if (player.nPoint != null) {
            long hpGain = (long) player.nPoint.hpMax * pct / 100L;
            long mpGain = (long) player.nPoint.mpMax * pct / 100L;
            player.nPoint.setHp(Math.min(player.nPoint.hpMax, player.nPoint.hp + hpGain));
            player.nPoint.setMp(Math.min(player.nPoint.mpMax, player.nPoint.mp + mpGain));
            player.nPoint.calPoint();
            PlayerService.gI().sendInfoHpMpMoney(player);
            Service.gI().Send_Info_NV(player);
        }
        int tx = player.location != null ? player.location.x : 0;
        int ty = player.location != null ? player.location.y : 0;
        services.DivineAscensionService.gI().broadcastDivineState(player);
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                player, Skill.DAO_NGUOC_THOI_GIAN, (byte) 0, -1, tx, ty, pct, (byte) 0);
        affterUseSkill(player, Skill.DAO_NGUOC_THOI_GIAN);
    }

    private void handleUiReflex(Player player) {
        int durMs = 40_000;
        if (player.setClothes != null && player.setClothes.merus >= 5) {
            durMs = 60_000;
        }
        if (player.effectSkill != null) {
            player.effectSkill.isUiReflex = true;
            player.effectSkill.lastTimeUiReflex = System.currentTimeMillis();
            player.effectSkill.timeUiReflex = durMs;
        }
        if (player.nPoint != null) {
            player.nPoint.calPoint();
        }
        int tx = player.location != null ? player.location.x : 0;
        int ty = player.location != null ? player.location.y : 0;
        services.DivineAscensionService.gI().broadcastDivineState(player);
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                player, Skill.BAN_NANG_TU_VE, (byte) 0, -1, tx, ty, durMs / 100, (byte) 0);
        affterUseSkill(player, Skill.BAN_NANG_TU_VE);
    }

    private void handleHakaiOverdrive(Player player) {
        int durMs = 30_000;
        if (player.effectSkill != null) {
            player.effectSkill.isHakaiOverdrive = true;
            player.effectSkill.lastTimeHakaiOverdrive = System.currentTimeMillis();
            player.effectSkill.timeHakaiOverdrive = durMs;
        }
        if (player.nPoint != null) {
            player.nPoint.calPoint();
        }
        int tx = player.location != null ? player.location.x : 0;
        int ty = player.location != null ? player.location.y : 0;
        services.DivineAscensionService.gI().broadcastDivineState(player);
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                player, Skill.BAO_NO_THAN_HUY_DIET, (byte) 0, -1, tx, ty, durMs / 100, (byte) 0);
        affterUseSkill(player, Skill.BAO_NO_THAN_HUY_DIET);
    }

    private void handleBlackHole(Player player, Player plTarget, Mob mobTarget) {
        int tx = plTarget != null && plTarget.location != null ? plTarget.location.x
                : (mobTarget != null && mobTarget.location != null ? mobTarget.location.x : (player.location != null ? player.location.x : 0));
        int ty = plTarget != null && plTarget.location != null ? plTarget.location.y
                : (mobTarget != null && mobTarget.location != null ? mobTarget.location.y : (player.location != null ? player.location.y : 0));
        byte tType = plTarget != null ? (byte) 1 : (mobTarget != null ? (byte) 2 : (byte) 0);
        int tId = plTarget != null ? (int) plTarget.id : (mobTarget != null ? mobTarget.id : -1);
        long now = System.currentTimeMillis();
        if (plTarget != null && canAttackPlayer(player, plTarget)) {
            if (plTarget.effectSkill != null) {
                plTarget.effectSkill.isBlackHoleDebuff = true;
                plTarget.effectSkill.lastTimeBlackHole = now;
                plTarget.effectSkill.timeBlackHole = 7000;
                if (plTarget.nPoint != null) {
                    plTarget.nPoint.calPoint();
                }
            }
            playerAttackPlayer(player, plTarget, false);
        }
        if (mobTarget != null) {
            playerAttackMob(player, mobTarget, false, false);
        }
        if (player.zone != null && player.zone.mobs != null) {
            int extra = 0;
            for (Mob m : new ArrayList<>(player.zone.mobs)) {
                if (m != null && m != mobTarget && !m.isDie() && Util.getDistance(m.location.x, m.location.y, tx, ty) <= 220) {
                    m.injured(player, player.nPoint.getDameAttack(true), false);
                    if (++extra >= 5) {
                        break;
                    }
                }
            }
        }
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                player, Skill.HO_DEN_TRONG_LUC, tType, tId, tx, ty, 70, (byte) 0);
        affterUseSkill(player, Skill.HO_DEN_TRONG_LUC);
    }

    private void handleMeteorRain(Player player) {
        int tx = player.location != null ? player.location.x + 120 : 0;
        int ty = player.location != null ? player.location.y : 0;
        int hits = 0;
        if (player.zone != null && !MapService.gI().isMapOffline(player.zone.map.mapId)) {
            for (Player other : new ArrayList<>(player.zone.getHumanoids())) {
                if (other == null || other == player || other.isDie() || !canAttackPlayer(player, other)) {
                    continue;
                }
                if (Util.getDistance(player, other) <= 420) {
                    playerAttackPlayer(player, other, false);
                    if (hits == 0 && other.location != null) {
                        tx = other.location.x;
                        ty = other.location.y;
                    }
                    if (++hits >= 8) {
                        break;
                    }
                }
            }
            if (player.zone.mobs != null) {
                for (Mob m : new ArrayList<>(player.zone.mobs)) {
                    if (m != null && !m.isDie() && Util.getDistance(player, m) <= 420) {
                        m.injured(player, player.nPoint.getDameAttack(true), false);
                        if (hits == 0 && m.location != null) {
                            tx = m.location.x;
                            ty = m.location.y;
                        }
                        if (++hits >= 8) {
                            break;
                        }
                    }
                }
            }
        }
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                player, Skill.MUA_THIEN_THACH_DIET_THE, (byte) 0, -1, tx, ty, 10, (byte) 0);
        affterUseSkill(player, Skill.MUA_THIEN_THACH_DIET_THE);
    }

    private void handleHakaiSnap(Player player, Player plTarget, Mob mobTarget) {
        if (player.nPoint != null) {
            long cost = (long) player.nPoint.hpMax * 10L / 100L;
            player.nPoint.setHp(Math.max(1L, player.nPoint.hp - cost));
            PlayerService.gI().sendInfoHpMpMoney(player);
            Service.gI().Send_Info_NV(player);
        }
        int tx = plTarget != null && plTarget.location != null ? plTarget.location.x
                : (mobTarget != null && mobTarget.location != null ? mobTarget.location.x : (player.location != null ? player.location.x : 0));
        int ty = plTarget != null && plTarget.location != null ? plTarget.location.y
                : (mobTarget != null && mobTarget.location != null ? mobTarget.location.y : (player.location != null ? player.location.y : 0));
        byte tType = plTarget != null ? (byte) 1 : (mobTarget != null ? (byte) 2 : (byte) 0);
        int tId = plTarget != null ? (int) plTarget.id : (mobTarget != null ? mobTarget.id : -1);
        if (plTarget != null && canAttackPlayer(player, plTarget)) {
            if (plTarget.effectSkill != null) {
                plTarget.effectSkill.isHakaiStun = true;
                plTarget.effectSkill.lastTimeHakaiStun = System.currentTimeMillis();
                plTarget.effectSkill.timeHakaiStun = 2500;
                services.DivineAscensionService.gI().broadcastDivineState(plTarget);
            }
            long trueDmg = player.nPoint != null ? player.nPoint.getDameAttack(false) : 1L;
            plTarget.injured(player, trueDmg, true, false);
        }
        if (mobTarget != null) {
            mobTarget.injured(player, player.nPoint != null ? player.nPoint.getDameAttack(true) : 1L, true);
        }
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                player, Skill.BUNG_TAY_XOA_SO, tType, tId, tx, ty, 25, services.DivineAscensionService.VFX_FLAG_CRIT_EXEC);
        affterUseSkill(player, Skill.BUNG_TAY_XOA_SO);
    }

    private void handleHakaiExecuteSkill(Player player, Player plTarget, Mob mobTarget, int skillId) {
        int tx = plTarget != null && plTarget.location != null ? plTarget.location.x
                : (mobTarget != null && mobTarget.location != null ? mobTarget.location.x : (player.location != null ? player.location.x : 0));
        int ty = plTarget != null && plTarget.location != null ? plTarget.location.y
                : (mobTarget != null && mobTarget.location != null ? mobTarget.location.y : (player.location != null ? player.location.y : 0));
        byte tType = plTarget != null ? (byte) 1 : (mobTarget != null ? (byte) 2 : (byte) 0);
        int tId = plTarget != null ? (int) plTarget.id : (mobTarget != null ? mobTarget.id : -1);
        byte vfxFlags = 0;

        if (plTarget != null && canAttackPlayer(player, plTarget) && player.nPoint != null && plTarget.nPoint != null) {
            long baseDmg = player.nPoint.getDameAttack(false);
            double hpRatio = plTarget.nPoint.hpMax > 0 ? (double) plTarget.nPoint.hp / plTarget.nPoint.hpMax : 1.0;
            if (skillId == Skill.THIEN_HA_HUY_DIET_CAU) {
                double mult = 1.0 + Math.min(1.5, (1.0 - hpRatio) * 1.75);
                baseDmg = (long) Math.min(Integer.MAX_VALUE, baseDmg * mult);
            } else if (skillId == Skill.HAKAI_TUYET_DIET && hpRatio < 0.20) {
                baseDmg = (long) Math.min(Integer.MAX_VALUE, baseDmg * 1.6);
                vfxFlags |= services.DivineAscensionService.VFX_FLAG_CRIT_EXEC;
            }
            if (hpRatio < 0.20) {
                vfxFlags |= services.DivineAscensionService.VFX_FLAG_CRIT_EXEC;
            }
            plTarget.injured(player, baseDmg, true, false);
        }
        if (mobTarget != null && player.nPoint != null) {
            long baseDmg = player.nPoint.getDameAttack(true);
            double hpRatio = mobTarget.point != null && mobTarget.point.maxHp > 0
                    ? (double) mobTarget.point.hp / mobTarget.point.maxHp : 1.0;
            if (skillId == Skill.THIEN_HA_HUY_DIET_CAU) {
                double mult = 1.0 + Math.min(1.5, (1.0 - hpRatio) * 1.75);
                baseDmg = (long) Math.min(Integer.MAX_VALUE, baseDmg * mult);
            } else if (skillId == Skill.HAKAI_TUYET_DIET && hpRatio < 0.20) {
                baseDmg = (long) Math.min(Integer.MAX_VALUE, baseDmg * 1.6);
                vfxFlags |= services.DivineAscensionService.VFX_FLAG_CRIT_EXEC;
            }
            mobTarget.injured(player, baseDmg, true);
        }
        services.DivineAscensionService.gI().broadcastDivineSkillVfx(
                player, skillId, tType, tId, tx, ty, 0, vfxFlags);
        affterUseSkill(player, skillId);
    }
}
