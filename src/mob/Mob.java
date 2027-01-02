package mob;

import services.InventoryService;
import services.Service;
import services.TaskService;
import map.service.ItemMapService;
import consts.ConstMap;
import consts.ConstMob;
import consts.ConstTask;
import item.Item;
import map.ItemMap;
import java.util.List;
import map.Zone;
import player.Location;
import player.Pet;
import player.Player;
import network.Message;
import java.io.IOException;
import server.Maintenance;
import utils.Util;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import consts.ConstTaskBadges;
import event.EventManager;
import services.AchievementService;
import services_dungeon.TrainingService;
import services.ChatGlobalService;
import services.DropRateBalanceService;
import services.ItemService;
import map.service.MapService;
import skill.Skill;
import task.BadgesTaskService;
import utils.TimeUtil;

public class Mob {

    public int id;
    public Zone zone;
    public int tempId;
    public String name;
    public byte level;
    private int mapId;

    public List<Player> temporaryEnemies = new CopyOnWriteArrayList<>();
    public final Map<Long, Long> damageMap = new HashMap<>();

    public MobPoint point;
    public MobEffectSkill effectSkill;
    public Location location;
    public Player lastAttacker;

    public byte pDame;
    public int pTiemNang;
    private long maxTiemNang;

    public long lastTimeDie;
    public int lvMob = 0;
    public int status = 5;
    public int type = 1;

    public long lastTimeAttackPlayer;
    public long timeAttack = 2000;
    public long lastTimePhucHoi = System.currentTimeMillis();
    public long lastTimeSendEffect = System.currentTimeMillis();

    public Mob(Mob mob) {
        this.point = new MobPoint(this);
        this.effectSkill = new MobEffectSkill(this);
        this.location = new Location();
        this.id = mob.id;
        this.tempId = mob.tempId;
        this.level = mob.level;
        this.point.setHpFull(mob.point.getHpFull());
        this.point.sethp(this.point.getHpFull());
        this.location.x = mob.location.x;
        this.location.y = mob.location.y;
        this.pDame = mob.pDame;
        this.pTiemNang = mob.pTiemNang;
        this.type = mob.type;
        this.setTiemNang();
        if (this.tempId == 118) {
            this.type = 1; // loại mob thường
            this.status = 5; // trạng thái đứng rảnh
            this.timeAttack = 1500; // thời gian delay giữa các đòn đánh
        }
    }

    public Mob() {
        this.point = new MobPoint(this);
        this.effectSkill = new MobEffectSkill(this);
        this.location = new Location();
        if (this.tempId == 118) {
            this.type = 1;
            this.status = 5;
            this.timeAttack = 1500;
        }
    }

    public void setTiemNang() {
        this.maxTiemNang = (long) this.point.getHpFull() * (long) (this.pTiemNang + Util.nextInt(-2, 2)) / 100L;
    }

    public boolean isDie() {
        return this.point.gethp() <= 0;
    }

    public void setDie() {
        this.lastTimePhucHoi = System.currentTimeMillis();
        this.lastTimeDie = System.currentTimeMillis();
    }

    public synchronized void addTemporaryEnemies(Player pl) {
        if (pl != null && !temporaryEnemies.contains(pl)) {
            temporaryEnemies.add(pl);
        }
    }

    public void injured(Player plAtt, long damage, boolean dieWhenHpFull) {
        boolean wasAlive = false;
        boolean justDied = false;
        boolean counterAttackLvMob = false;
        boolean counterAttackBoss = false;
        long appliedDamage = 0L;

        synchronized (this) {
            if (!this.isDie()) {
                if (damage < 0) {
                    damage = 0;
                }
                if (damage == 0) {
                    return;
                }
                if (damage >= this.point.hp) {
                    damage = this.point.hp;
                }
                if (!dieWhenHpFull) {
                    if (this.zone != null && this.zone.map != null && this.zone.map.mapId != 164) {
                        if (this.point.hp == this.point.maxHp && damage >= this.point.hp) {
                            damage = this.point.hp - 1;
                        }
                        if ((this.tempId == ConstMob.MOC_NHAN || this.tempId == ConstMob.BU_NHIN_MA_QUAI) && damage > this.point.maxHp / 10) {
                            damage = this.point.maxHp / 10;
                        }
                    }
                }
                if (this.zone != null && this.zone.map != null && MapService.gI().isMapKhiGasHuyDiet(this.zone.map.mapId)) {
                    boolean mob76Die = true;
                    for (Mob mob : this.zone.mobs) {
                        if (!mob.isDie() && mob.tempId == ConstMob.CO_MAY_HUY_DIET) {
                            mob76Die = false;
                            break;
                        }
                    }
                    if (!mob76Die && plAtt != null && plAtt.playerSkill != null && plAtt.playerSkill.skillSelect != null) {
                        switch (plAtt.playerSkill.skillSelect.template.id) {
                            case Skill.LIEN_HOAN, Skill.ANTOMIC, Skill.MASENKO, Skill.KAMEJOKO ->
                                damage = 1;
                        }
                    }
                }
                if (!dieWhenHpFull && !isBigBoss() && (this.zone == null || this.zone.map == null || !MapService.gI().isMapPhoBan(this.zone.map.mapId)) && this.lvMob > 0 && plAtt != null && plAtt.charms != null && plAtt.charms.tdOaiHung < System.currentTimeMillis()) {
                    long baseCap = Math.min(this.point.maxHp, 20_000_000L);
                    damage = (int) Math.max(1L, baseCap / 10L);
                    counterAttackLvMob = true;
                }
                if (plAtt != null && plAtt.isBoss && this.tempId > 0 && Util.isTrue(1, 2) && Util.canDoWithTime(lastTimeAttackPlayer, 2500)) {
                    counterAttackBoss = true;
                    lastTimeAttackPlayer = System.currentTimeMillis();
                }

                damage = Math.min(2_147_483_647L, Math.max(0L, damage));

                this.point.hp -= damage;
                appliedDamage = damage;
                wasAlive = true;
                addTemporaryEnemies(plAtt);
                if (this.isDie()) {
                    justDied = true;
                    this.status = 0;
                    this.setDie();
                    this.temporaryEnemies.clear();
                    if (this.id == 13) {
                        this.zone.isbulon1Alive = false;
                    }
                    if (this.id == 14) {
                        this.zone.isbulon2Alive = false;
                    }
                }
            }
        }

        if (wasAlive) {
            if (counterAttackLvMob || counterAttackBoss) {
                this.mobAttackPlayer(plAtt);
            }
            if (justDied) {
                if (plAtt != null) {
                    this.sendMobDieAffterAttacked(plAtt, (int) appliedDamage);
                    TaskService.gI().checkDoneTaskKillMob(plAtt, this);
                    TaskService.gI().checkDoneSideTaskKillMob(plAtt, this);
                    TaskService.gI().checkDoneClanTaskKillMob(plAtt, this);
                    AchievementService.gI().checkDoneTaskKillMob(plAtt, this);
                }
            } else {
                this.sendMobStillAliveAffterAttacked((int) appliedDamage, plAtt != null ? (plAtt.nPoint != null && plAtt.nPoint.isCrit) : false);
            }
            if (plAtt != null) {
                if (plAtt.isPl() && plAtt.satellite != null && plAtt.satellite.isDefend) {
                    plAtt.satellite.isDefend = false;
                }
                long tn = getTiemNangForPlayer(plAtt, appliedDamage);
                Service.gI().addSMTN(plAtt, (byte) 2, tn, true);
                TrainingService.gI().tangTnsmLuyenTap(plAtt, tn);
                synchronized (plAtt) {
                    plAtt.total_damage_maydam += appliedDamage;
                }
                Service.gI().updatePlayerTotalDamage(plAtt);
            }
            if (this.zone != null && this.zone.map != null && MapService.gI().isMapCadic(this.zone.map.mapId) && plAtt != null && plAtt.inventory != null) {
                boolean hasKilisBuff = plAtt.itemTime != null && plAtt.itemTime.isUseKilis;
                int successRate = hasKilisBuff ? 10 : 1;

                if (Util.isTrue(successRate, 333)) {
                    boolean updated = false;
                    synchronized (plAtt.inventory) {
                        Item item = InventoryService.gI().findItemBag(plAtt, 1795);
                        if (item != null) {
                            Item.ItemOption kilisOption = item.getOptionById(250);
                            if (kilisOption != null) {
                                kilisOption.param += 1;
                                updated = true;
                            } else {
                                item.itemOptions.add(new Item.ItemOption(250, 1));
                                updated = true;
                            }
                        }
                    }
                    if (updated) {
                        InventoryService.gI().sendItemBags(plAtt);
                        Service.gI().sendThongBao(plAtt, "Bạn vừa nhận được 1 chỉ số Kilis!");
                    }
                }
            }
        }
    }

    public long getTiemNangForPlayer(Player pl, long dame) {
        int levelPlayer = Service.gI().getCurrLevel(pl);
        int levelMob = this.level;
        int checkLevel = Math.abs(levelPlayer - this.level);
        long tiemNang = (long) (dame + (point.getHpFull() * 0.0005));
        switch (this.tempId) {
            case 0:
                tiemNang = 1;
                break;
        }
        if (checkLevel > 5 && levelPlayer > levelMob) {
            tiemNang = 1;
        } else {
            if (checkLevel < 0) {
                checkLevel = Math.abs(levelMob - levelPlayer);
            } else {
                tiemNang /= (int) (checkLevel * 0.5) + 1.25;
            }
        }
        if (tiemNang < 1) {
            tiemNang = 1;
        }
        if (pl.nPoint != null) {
            tiemNang = pl.nPoint.calSucManhTiemNang(tiemNang);
        } else {
            return 0;
        }
        if (pl.zone != null && pl.zone.map != null && (pl.zone.map.mapId == 122 || pl.zone.map.mapId == 123 || pl.zone.map.mapId == 124)) {
            //tiemNang *= 2;
        }
        return tiemNang;
    }

    public void update() {
        if (zone.isGoldenFriezaAlive && TimeUtil.is21H()) {
            if (!isDie()) {
                startDie();
                return;
            }
        }
        if (!this.isDie() && this.tempId == ConstMob.CO_MAY_HUY_DIET && Util.canDoWithTime(lastTimeSendEffect, 1000)) {
            sendEffect(55);
            lastTimeSendEffect = System.currentTimeMillis();
        }

        if (this.isDie() && !Maintenance.isRunning && !isBigBoss()) {
            switch (zone.map.type) {
                case ConstMap.MAP_DOANH_TRAI:
                    if (this.tempId == ConstMob.BULON && this.zone.isTUTAlive && Util.canDoWithTime(lastTimeDie, 10000)) {
                        this.hoiSinh();
                        this.hoiSinhMobPhoBan();
                        if (this.id == 13) {
                            this.zone.isbulon1Alive = true;
                        }
                        if (this.id == 14) {
                            this.zone.isbulon2Alive = true;
                        }
                    }
                    break;
                case ConstMap.MAP_BAN_DO_KHO_BAU:
                    break;
                case ConstMap.MAP_CON_DUONG_RAN_DOC:
                    break;
                case ConstMap.MAP_KHI_GAS_HUY_DIET:
                    break;
                case ConstMap.MAP_TAY_KARIN:
                    break;
                default:
                    if (this.zone != null && this.zone.map != null
                            && services_dungeon.EndlessTowerService.isTowerArenaMap(this.zone.map.mapId)) {
                        break;
                    }
                    if (this.zone.isGoldenFriezaAlive && TimeUtil.is21H()) {
                        return;
                    }
                    if (Util.canDoWithTime(lastTimeDie, 3000)) {
                        this.hoiSinh();
                        this.sendMobHoiSinh();
                    }
                    if (Util.canDoWithTime(lastTimePhucHoi, 30000) && !isDie()) {
                        lastTimePhucHoi = System.currentTimeMillis();
                        int hpMax = this.point.maxHp;
                        if (this.point.hp < hpMax) {
                            hoi_hp(hpMax / 10);
                        } else {
                            this.sendMobHoiSinh();
                        }
                    }
            }
        }

        effectSkill.update();
        attack();
    }

    public boolean isBigBoss() {
        return (this.tempId == ConstMob.HIRUDEGARN || this.tempId == ConstMob.VUA_BACH_TUOC
                || this.tempId == ConstMob.ROBOT_BAO_VE || this.tempId == ConstMob.GAU_TUONG_CUOP
                || this.tempId == ConstMob.VOI_CHIN_NGA || this.tempId == ConstMob.GA_CHIN_CUA
                || this.tempId == ConstMob.NGUA_CHIN_LMAO || this.tempId == ConstMob.MAY_DO_SUC_MANH || this.tempId == ConstMob.PIANO);
    }

    public void attack() {
        Player player = getPlayerCanAttack();
        if (player == null) {
            return;
        }
        boolean canAttack = !isDie()
                && !effectSkill.isHaveEffectSkill()
                && tempId != ConstMob.MOC_NHAN
                && tempId != ConstMob.MAY_DO_SUC_MANH
                && tempId != ConstMob.BU_NHIN_MA_QUAI
                && tempId != ConstMob.CO_MAY_HUY_DIET
                && (!this.isBigBoss())
                && (this.lvMob < 1 || MapService.gI().isMapPhoBan(this.zone.map.mapId))
                && Util.canDoWithTime(lastTimeAttackPlayer, timeAttack);

        if (canAttack) {
            this.mobAttackPlayer(player);
            this.lastTimeAttackPlayer = System.currentTimeMillis();
        }
    }

    public Player getPlayerCanAttack() {
        Player plAttack = getFirstPlayerCanAttack();
        if (plAttack != null) {
            return plAttack;
        }
        int distance = 100;
        try {
            List<Player> players = this.zone.getNotBosses();
            for (Player pl : players) {
                if (!pl.isDie() && !pl.isBoss && !pl.isNewPet && (pl.satellite == null || !pl.satellite.isDefend) && (pl.effectSkin == null || !pl.effectSkin.isVoHinh) && (this.tempId > 18 || (this.tempId > 9 && this.type == 4)) || isBigBoss()) {
                    int dis = Util.getDistance(pl, this);
                    if (dis <= distance || isBigBoss()) {
                        plAttack = pl;
                        distance = dis;
                    }
                }
            }
            this.timeAttack = 2000;
        } catch (Exception e) {
            e.printStackTrace();

        }
        return plAttack;
    }

    private Player getFirstPlayerCanAttack() {
        Player plAtt = null;
        try {
            List<Player> playersMap = zone.getHumanoids();
            int dis = 300;
            if (playersMap != null) {
                for (Player plAttt : playersMap) {
                    if (plAttt == null) {
                        continue;
                    }
                    if (plAttt.isDie() || plAttt.isBoss || (plAttt.satellite != null && plAttt.satellite.isDefend)
                            || (plAttt.effectSkin != null && plAttt.effectSkin.isVoHinh) || !this.temporaryEnemies.contains(plAttt)) {
                        continue;
                    }
                    int d = Util.getDistance(plAttt, this);
                    if (d <= dis) {
                        dis = d;
                        plAtt = plAttt;
                    }
                }
            }
            this.timeAttack = 1000;
        } catch (Exception e) {
        }
        return plAtt;
    }

    private void mobAttackPlayer(Player player) {
        if (player == null || player.nPoint == null) {
            return;
        }

        int dameMob = this.point.getDameAttack();

        if (player.charms != null && player.charms.tdDaTrau > System.currentTimeMillis()) {
            dameMob /= 2;
        }

        if (player.isPet) {
            Pet pet = (Pet) player;
            if (pet.master != null && pet.master.charms != null && pet.master.charms.tdDeTu > System.currentTimeMillis()) {
                dameMob /= 2;
            }
        }

        if (this.lvMob > 0 && !MapService.gI().isMapPhoBan(this.zone.map.mapId)) {
            dameMob = (int) (player.nPoint.hpMax * 0.1);
        }

        if (player.satellite != null && player.satellite.isDefend) {
            dameMob -= dameMob / 5;
        }

        if (player.itemTime != null && player.itemTime.isUseCMS) {
            dameMob = (int) Math.round(dameMob * 0.1);
        }

        if (this.lvMob > 0 && player.charms != null && player.charms.tdOaiHung > System.currentTimeMillis()) {
            // giữ nguyên dameMob
        }

        int dame = player.injured(null, dameMob, false, true);
        this.sendMobAttackMe(player, dame);
        this.sendMobAttackPlayer(player);
        this.phanSatThuong(player, dame);
    }

    private void sendMobAttackMe(Player player, int dame) {
        if (!player.isPet && !player.isBot && !player.isNewPet) {
            Message msg;
            try {
                msg = new Message(-11);
                msg.writer().writeByte(this.id);
                msg.writer().writeInt(dame); //dame
                player.sendMessage(msg);
                msg.cleanup();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private void sendMobAttackPlayer(Player player) {
        Message msg;
        try {
            msg = new Message(-10);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeInt(player.nPoint.hp);
            Service.gI().sendMessAnotherNotMeInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void hoiSinh() {
        this.status = 5;
        this.point.hp = this.point.maxHp;
        this.setTiemNang();
    }

    public int lvMob() {
        for (Mob mobMap : this.zone.mobs) {
            if (mobMap.lvMob > 0) {
                return 0;
            }
        }
        this.lvMob = this.tempId > 12 && this.tempId < 34 && !isBigBoss() ? Util.isTrue(0, 10000) ? 1 : 0 : 0;
        this.point.hp = this.lvMob > 0 ? this.point.maxHp <= 20000000 ? this.point.maxHp * 10 : 2000000000 : this.point.maxHp;
        return this.lvMob;
    }

    public void sendMobHoiSinh() {
        Message msg = null;
        try {
            msg = new Message(-13);
            msg.writer().writeByte(this.id);
            msg.writer().writeByte(this.tempId);
            msg.writer().writeByte(lvMob());
            msg.writer().writeInt(this.point.hp);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            this.sendMobMaxHp(this.point.hp);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void hoi_hp(int hp) {
        Message msg = null;
        try {
            int newHp = (int) Math.max(0L, Math.min((long) Integer.MAX_VALUE, (long) this.point.gethp() + (long) hp));
            this.point.sethp(newHp);
            int HP = hp > 0 ? 1 : Math.abs(hp);
            msg = new Message(-9);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt(this.point.gethp());
            msg.writer().writeInt(HP);
            msg.writer().writeBoolean(false);
            msg.writer().writeByte(-1);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    public void sendEffect(int Effect) {
        Message msg = null;
        try {
            msg = new Message(-9);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt(this.point.gethp());
            msg.writer().writeInt(this.point.gethp());
            msg.writer().writeBoolean(false);
            msg.writer().writeByte(Effect);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    private void sendMobDieAffterAttacked(Player plKill, int dameHit) {
        Message msg;
        try {
            msg = new Message(-12);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt(dameHit);
            msg.writer().writeBoolean(plKill.nPoint.isCrit); // crit
            List<ItemMap> items = mobReward(plKill, this.dropItemTask(plKill), msg);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
            hutItem(plKill, items);
            try {
                if (plKill != null && plKill.isPet && ((Pet) plKill).master != null
                        && services.PetEvolutionService.gI().isEnabled()) {
                    services.PetEvolutionService.gI().addBondExpAsync(((Pet) plKill).master, 5);
                }
                if (plKill != null && !plKill.isPet && !plKill.isBot && !plKill.isNewPet) {
                    if (!event.EventManager.FEATURE_NEW_FEATURES_ADMIN_ONLY || plKill.isAdmin()) {
                        if (services.BattlePassService.gI().isEnabled()) {
                            services.BattlePassService.gI().addXpAsync(plKill, services.BattlePassService.SRC_MOB_DAILY, 2, "mob-" + this.tempId);
                        }
                        if (services.DailyRetentionService.gI().isAnyRetentionEnabled() && plKill.getSession() != null) {
                            services.DailyRetentionService.gI().incrementQuestProgressAsync(plKill.getSession().userId, "D_MOB_500", 1);
                        }
                        if (services.CodexService.gI().isEnabled()) {
                            services.CodexService.gI().onMobKill(plKill, this.tempId);
                        }
                        if (event.EventManager.FEATURE_NEWBIE_7DAY) {
                            services.NewbieMentorService.gI().recordActiveAction(plKill);
                        }
                        if (event.EventManager.FEATURE_MENTOR_SYSTEM && plKill.isPl()) {
                            try {
                                services.NewbieMentorService.gI().onMobKillTogether(plKill, this);
                            } catch (Exception ignored) {
                            }
                        }
                        if (services.PetEvolutionService.gI().isEnabled() && plKill.pet != null && plKill.pet.zone == this.zone) {
                            services.PetEvolutionService.gI().addBondExpAsync(plKill, 3);
                        }
                    }
                    if (this.zone != null && this.zone.map != null && services_dungeon.EndlessTowerService.isTowerArenaMap(this.zone.map.mapId)) {
                        boolean allDead = true;
                        for (Mob m : this.zone.mobs) {
                            if (m != null && !m.isDie()) {
                                allDead = false;
                                break;
                            }
                        }
                        if (allDead) {
                            services_dungeon.EndlessTowerService.gI().completeCurrentFloor(plKill);
                            if (services.DailyRetentionService.gI().isAnyRetentionEnabled() && plKill.getSession() != null) {
                                services.DailyRetentionService.gI().incrementQuestProgressAsync(plKill.getSession().userId, "D_DUNGEON_1", 1);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void hutItem(Player player, List<ItemMap> items) {
        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.ONG_THAN_VE_CHAI, 1);

        if (!player.isPet && !player.isBot && !player.isNewPet) {
            boolean autoPick = (player.charms != null && player.charms.tdThuHut > System.currentTimeMillis())
                    || (player.getSession() != null && services.VipMilestoneService.gI().hasAutoPickup(player.getSession().userId));
            if (autoPick) {
                for (ItemMap item : items) {
                    ItemMapService.gI().pickItem(player, item.itemMapId, true);
                }
            }
        } else if (player.isPet) {
            Player master = ((Pet) player).master;
            boolean autoPick = master != null && ((master.charms != null && master.charms.tdThuHut > System.currentTimeMillis())
                    || (master.getSession() != null && services.VipMilestoneService.gI().hasAutoPickup(master.getSession().userId)));
            if (autoPick) {
                for (ItemMap item : items) {
                    ItemMapService.gI().pickItem(master, item.itemMapId, true);
                }
            }
        } else if (player.isBot) {
            if (player.charms != null && player.charms.tdThuHut > System.currentTimeMillis()) {
                for (ItemMap item : items) {
                    ItemMapService.gI().pickItem(player, item.itemMapId, true);
                }
            }
        }
    }

    private List<ItemMap> mobReward(Player player, ItemMap itemTask, Message msg) {
        List<ItemMap> itemReward = new ArrayList<>();
        try {
            itemReward = this.getItemMobReward(player, this.location.x + Util.nextInt(-10, 10),
                    this.zone.map.yPhysicInTop(this.location.x, this.location.y));
            if (itemTask != null) {
                itemReward.add(itemTask);
            }
            msg.writer().writeByte(itemReward.size());
            for (ItemMap itemMap : itemReward) {
                msg.writer().writeShort(itemMap.itemMapId);
                msg.writer().writeShort(itemMap.itemTemplate.id);
                msg.writer().writeShort(itemMap.x);
                msg.writer().writeShort(itemMap.y);
                msg.writer().writeInt((int) itemMap.playerId);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return itemReward;
    }

    private int Ntaivang(Player player, int vang) {
        if (player == null) {
            return vang;
        }
        int phanTram = (player.nPoint != null) ? Math.max(0, player.nPoint.tlGold) : 0;
        if (player.playerIntrinsic != null
                && player.playerIntrinsic.intrinsic != null
                && player.playerIntrinsic.intrinsic.id == 23) {
            phanTram += player.playerIntrinsic.intrinsic.param1;
        }
        if (player.setClothes != null && player.setClothes.gohan == 5) {
            phanTram += 50;
        }
        phanTram = Math.max(0, phanTram);
        return (int) Math.min(2_000_000_000L, (long) vang + (long) vang * phanTram / 100L);
    }

    public List<ItemMap> getItemMobReward(Player player, int x, int yEnd) {
        List<ItemMap> list = new ArrayList<>();
        if (player == null || player.isBoss || player.zone == null || player.zone.map == null) {
            return list;
        }

        if (this.tempId == 0) {
            return list;
        }
        int mapid = player.zone.map.mapId;
        Player rewardOwner = (player.isPet && ((Pet) player).master != null) ? ((Pet) player).master : player;
        //========================Capsul Kì Bí========================
        if (player.itemTime != null && player.itemTime.isUseMayDo
                && (Util.isTrue(20, 100))
                && this.tempId > 57 && this.tempId < 66) {
            list.add(new ItemMap(zone, 380, 1, x, yEnd, player.id));
        }

        //========================TASK========================
        if (player.isPl() && TaskService.gI().getIdTask(player) == ConstTask.TASK_8_1) {
            if (player.gender == 0 && this.tempId == 11 || player.gender == 1 && this.tempId == 12 || player.gender == 2 && this.tempId == 10) {
                list.add(new ItemMap(zone, 20, 1, x, yEnd, player.id));
                TaskService.gI().checkDoneTaskFind7Stars(player);
            }
        }

        //========================Map Bang Hội========================
        if (MapService.gI().isMapUpPorata(mapid)) {
            int dropRate1 = 10;
            int dropRate2 = 5;
            int dropRate3 = 1;

            if (player.itemTime.isUseCoBonLa) {
                dropRate1 += 5;
                dropRate2 += 3;
                dropRate3 += 1;
            }

            if (Util.isTrue(dropRate1, 100)) {
                ItemMap it = new ItemMap(zone, 933, 1, x, yEnd, player.id);
                it.options.add(new Item.ItemOption(31, 1));
                list.add(it);
            } else if (Util.isTrue(dropRate2, 100) && player.itemEvent.canDropManhVo(150)) {
                ItemMap it = new ItemMap(zone, 934, 1, x, yEnd, player.id);
                it.options.add(new Item.ItemOption(31, 1));
                list.add(it);
            } else if (Util.isTrue(dropRate3, 500)) {
                ItemMap it = new ItemMap(zone, 935, 1, x, yEnd, player.id);
                it.options.add(new Item.ItemOption(30, 1));
                list.add(it);
            }
        }
        if (MapService.gI().isMapUpPorata(mapid)
                && InventoryService.gI().findItemBag(player, 921) != null) {

            int dropRate1 = 10;
            int dropRate2 = 5;
            int dropRate3 = 1;

            if (player.itemTime.isUseCoBonLa) {
                dropRate1 += 5;
                dropRate2 += 3;
                dropRate3 += 1;
            }

            if (Util.isTrue(dropRate1, 100)) {
                ItemMap it = new ItemMap(zone, 1820, 1, x, yEnd, player.id);
                it.options.add(new Item.ItemOption(31, 1));
                list.add(it);
            }
        }

        //======================== Vàng Ngọc ========================
        if (MapService.gI().isMap3Planets(mapid)) {
            if (Util.isTrue(1, 20)) {
                int vang = Util.nextInt(500, 3000);
                vang = Ntaivang(rewardOwner, vang);
                if (vang < 1000) {
                    list.add(new ItemMap(zone, 76, vang, x, yEnd, player.id));
                } else if (vang < 2000) {
                    list.add(new ItemMap(zone, 188, vang, x, yEnd, player.id));
                } else {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id));
                }
            }
        }
        if (MapService.gI().isMapNappa(mapid)) {
            if (Util.isTrue(1, 100)) {
                int vang = Util.nextInt(2000, 6000);
                vang = Ntaivang(rewardOwner, vang);
                if (vang < 3000) {
                    list.add(new ItemMap(zone, 188, vang, x, yEnd, player.id));
                } else if (vang < 5000) {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id));
                } else {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id));
                }
            }
        }
        if (MapService.gI().AllMap(mapid)) {
            if (player != null) {
                player.monsterKillCountAutoTrain++;
            }

            if (event.EventManager.FREE_GEM_DAILY_EVENT && player.event != null) {
                boolean grantFreeGem = false;
                synchronized (player.event) {
                    if (player.event.luotNhanNgocMienPhi == 1) {
                        player.event.luotNhanNgocMienPhi = 0;
                        grantFreeGem = true;
                    }
                }
                if (grantFreeGem) {
                    ItemMap item1 = new ItemMap(zone, 77, 1, x, yEnd, player.id);
                    ItemMap item2 = new ItemMap(zone, 77, 1, x + 10, yEnd, player.id);
                    list.add(item1);
                    list.add(item2);
                }
            }
        }
        if (MapService.gI().AllMap(mapid)) {
            if (event.EventManager.VU_LAN_FOOD_EVENT) {
                if (Util.isTrue(5, 100)) {
                    ItemMap it = new ItemMap(zone, 1798, 1, x, yEnd, player.id);
                    list.add(it);
                }
                if (Util.isTrue(5, 100)) {
                    ItemMap it = new ItemMap(zone, 1799, 1, x, yEnd, player.id);
                    list.add(it);
                }
            }
            if (EventManager.TRUNG_THU && Util.isTrue(4, 100)) {
                int[] ttItems = {886, 887, 888, 889, 1312, 1311};
                int dropId = ttItems[Util.nextInt(0, ttItems.length - 1)];
                list.add(new ItemMap(zone, dropId, 1, x, yEnd, player.id));
            }
            if (EventManager.CHRISTMAS && Util.isTrue((mapid >= 105 && mapid <= 107) ? 5 : 2, 100)) {
                int[] noelItems = {1459, 1460, 1461, 1462, 1463};
                int dropId = noelItems[Util.nextInt(0, noelItems.length - 1)];
                list.add(new ItemMap(zone, dropId, 1, x, yEnd, player.id));
            }
            if (EventManager.CHRISTMAS && mapid >= 105 && mapid <= 107 && Util.isTrue(2, 100)) {
                int[] snowmanMats = {1444, 1445, 1446, 1447};
                int dropId = snowmanMats[Util.nextInt(0, snowmanMats.length - 1)];
                list.add(new ItemMap(zone, dropId, 1, x, yEnd, player.id));
            }
            if (EventManager.HALLOWEEN && Util.isTrue(4, 100)) {
                int[] hlItems = {585, 899, 901, 1357};
                int dropId = hlItems[Util.nextInt(0, hlItems.length - 1)];
                list.add(new ItemMap(zone, dropId, 1, x, yEnd, player.id));
            }
            if (EventManager.INTERNATIONAL_WOMANS_DAY && Util.isTrue(4, 100)) {
                int[] wdItems = {1093, 1094, 1095, 1096, 1097};
                int dropId = wdItems[Util.nextInt(0, wdItems.length - 1)];
                list.add(new ItemMap(zone, dropId, 1, x, yEnd, player.id));
            }
            if (EventManager.LUNNAR_NEW_YEAR && Util.isTrue(4, 100)) {
                int[] tetItems = {399, 752, 753, 1575};
                int dropId = tetItems[Util.nextInt(0, tetItems.length - 1)];
                list.add(new ItemMap(zone, dropId, 1, x, yEnd, player.id));
            }
            if (EventManager.HUNG_VUONG && Util.isTrue(5, 100)) {
                int[] hvItems = {1546, 1547, 1545, 1544, 1548, 1549, 1220, 1221, 1222, 1558};
                int dropId = hvItems[Util.nextInt(0, hvItems.length - 1)];
                list.add(new ItemMap(zone, dropId, 1, x, yEnd, player.id));
            }
            if (EventManager.VALENTINE_EVENT && Util.isTrue(5, 100)) {
                int[] valItems = {1505, 1507, 1508};
                int dropId = valItems[Util.nextInt(0, valItems.length - 1)];
                list.add(new ItemMap(zone, dropId, 1, x, yEnd, player.id));
            }
            if (event.EventManager.SUMMER_EVENT && Util.isTrue(5, 100)) {
                ItemMap it = new ItemMap(zone, 1612, 1, x, yEnd, player.id);
                list.add(it);
            }
            if (event.EventManager.isFeatureEnabledFor(event.EventManager.FEATURE_UPGRADE_PLUS_10, player)
                    && (mapid == 145 || mapid == 155 || mapid == 166 || (mapid >= 183 && mapid <= 185) || (mapid >= 193 && mapid <= 200))
                    && Util.isTrue(8, 10000)) {
                list.add(new ItemMap(zone, combine.CombineSystem.ITEM_DA_NANG_CAP_10, 1, x, yEnd, player.id));
            }
            if (event.EventManager.VU_LAN_FOOD_EVENT) {
                if (Util.isTrue(5, 100)) {
                    ItemMap it = new ItemMap(zone, 1800, 1, x, yEnd, player.id);
                    list.add(it);
                }
                if (Util.isTrue(1, 100)) {
                    ItemMap it = new ItemMap(zone, 1801, 1, x, yEnd, player.id);
                    list.add(it);
                }
                if (Util.isTrue(1, 130)) {
                    ItemMap it = new ItemMap(zone, 1802, 1, x, yEnd, player.id);
                    list.add(it);
                }
            }
        }

        if (MapService.gI().isMapCold(mapid)) {
            if (Util.isTrue(30, 100)) {
                int vang = Util.nextInt(150000, 250000);
                vang = Ntaivang(rewardOwner, vang);
                if (vang < 10000) {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id)); // Rơi vàng cấp 189
                } else if (vang < 14000) {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id)); // Rơi vàng cấp 190
                } else {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id)); // Rơi vàng cấp 190
                }
            }
        }
        if (MapService.gI().isMapNgucTu(mapid)) {
            if (Util.isTrue(30, 100)) {
                int vang = Util.nextInt(250000, 350000);
                vang = Ntaivang(rewardOwner, vang);
                if (vang < 10000) {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id)); // Rơi vàng cấp 189
                } else {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id)); // Rơi vàng cấp 190
                }
            }
        }
        if (MapService.gI().isMapTuongLai(mapid)) {
            if (Util.isTrue(15, 100)) {
                int vang = Util.nextInt(80000, 150000);
                vang = Ntaivang(rewardOwner, vang);
                if (vang < 6000) {
                    list.add(new ItemMap(zone, 188, vang, x, yEnd, player.id));
                } else if (vang < 10000) {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id));
                } else {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id));
                }
            }
        }
        if (MapService.gI().isMapPhoBan(mapid)) {
            if (Util.isTrue(1, 100)) {
                int vang = Util.nextInt(80000, 200000);
                vang = Ntaivang(rewardOwner, vang);
                if (player.itemTime.isUseCoBonLa) {
                    vang = (int) (vang * 1.15);
                }
                if (vang < 6000) {
                    list.add(new ItemMap(zone, 188, vang, x, yEnd, player.id));
                } else if (vang < 10000) {
                    list.add(new ItemMap(zone, 189, vang, x, yEnd, player.id));
                } else {
                    list.add(new ItemMap(zone, 190, vang, x, yEnd, player.id));
                }
            }
        }
        if (Util.isTrue(1, 2000)) {
            int ngoc = Util.nextInt(1, 2);
            list.add(new ItemMap(zone, 77, ngoc, x, yEnd, player.id));
        }
        if (MapService.gI().isMapUpSKH(mapid)) {
            int num = (player.itemTime != null && player.itemTime.isUseCoBonLa) ? 115 : 100;
            if (Util.isTrue(num, 6000 * 100)) {
                list.add(new ItemMap(zone, 1634, 1, x, yEnd, player.id));
            }
        }
        if (event.EventManager.KOL_QUEST_EVENT && MapService.gI().isMapDoanhTrai(mapid)) {
            int num = (player.itemTime != null && player.itemTime.isUseCoBonLa) ? 20 * 115 : 20 * 100;
            if (Util.isTrue(num, 100 * 100)) {
                list.add(new ItemMap(zone, 1778, 1, x, yEnd, player.id));
            }
        }
        if (MapService.gI().isMapRiengTu(mapid)) {
            int num = (player.itemTime != null && player.itemTime.isUseCoBonLa) ? 115 : 100;
            if (Util.isTrue(num, 4000 * 100)) {
                list.add(new ItemMap(zone, 1634, 1, x, yEnd, player.id));
            }
        }
        if (MapService.gI().isMapRiengTu(mapid)) {
            // Check rơi đồ kích hoạt
            if (DropRateBalanceService.rollWithLuck(rewardOwner,
                    DropRateBalanceService.SKH_PRIVATE_NUM,
                    DropRateBalanceService.SKH_PRIVATE_DEN)) {
                short itTemp = (short) ItemService.gI().randTempItemKichHoat(player.gender);
                ItemMap it = new ItemMap(zone, itTemp, 1, x, yEnd, player.id);
                List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop(itTemp);
                if (!ops.isEmpty()) {
                    it.options = ops;
                }

                int[] opsrand = ItemService.gI().randOptionItemKichHoat(player.gender);
                for (int opId : opsrand) {
                    if (opId > 0) {
                        it.options.add(new Item.ItemOption(opId, 0));
                    }
                }
                it.options.add(new Item.ItemOption(30, 0));
                list.add(it);

                //  ChatGlobalService.gI().ThongBaoRoiDo(player, player.name + " vừa nhặt được " + it.itemTemplate.name + " sét kích hoạt tại " + this.zone.map.mapName + " khu " + this.zone.zoneId);
            }
        }
        if (MapService.gI().isMapUpSKH(mapid)) {
            // Check rơi đồ kích hoạt
            if (DropRateBalanceService.rollWithLuck(rewardOwner,
                    DropRateBalanceService.SKH_3MAP_NUM,
                    DropRateBalanceService.SKH_3MAP_DEN)) {
                short itTemp = (short) ItemService.gI().randTempItemKichHoat(player.gender);
                ItemMap it = new ItemMap(zone, itTemp, 1, x, yEnd, player.id);
                List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop(itTemp);
                if (!ops.isEmpty()) {
                    it.options = ops;
                }

                int[] opsrand = ItemService.gI().randOptionItemKichHoat(player.gender);
                for (int opId : opsrand) {
                    if (opId > 0) {
                        it.options.add(new Item.ItemOption(opId, 0));
                    }
                }
                it.options.add(new Item.ItemOption(30, 0));
                list.add(it);

                //  ChatGlobalService.gI().ThongBaoRoiDo(player, player.name + " vừa nhặt được " + it.itemTemplate.name + " sét kích hoạt tại " + this.zone.map.mapName + " khu " + this.zone.zoneId);
            }
        }

        //========================Đồ Sao Khác Vải Thô========================
        if (MapService.gI().isMapUpSKH(mapid)) {
            int num = (player.itemTime != null && player.itemTime.isUseCoBonLa) ? 115 : 100;
            if (Util.isTrue(num, 4000 * 100)) {
                short itTemp = (short) ItemService.gI().randTempItemDoSao(player.gender);
                ItemMap it = new ItemMap(zone, itTemp, 1, x, yEnd, player.id);
                List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop(itTemp);
                if (!ops.isEmpty()) {
                    it.options = ops;
                }

                int randOption = Util.nextInt(100);
                boolean hasOption = false;
                if (randOption < 50) {
                    int randAddOption = Util.nextInt(100);
                    if (randAddOption < 50) {
                        it.options.add(new Item.ItemOption(107, 1));
                        hasOption = true;
                    } else if (randAddOption < 90) {
                        it.options.add(new Item.ItemOption(107, 2));
                        hasOption = true;
                    } else {
                        it.options.add(new Item.ItemOption(107, 3));
                        hasOption = true;
                    }
                }

                if (hasOption) {
                    list.add(it);
                    //  ChatGlobalService.gI().ThongBaoRoiDo(player, "[Hệ Thống] " + player.name + " vừa nhặt được " + it.itemTemplate.name + " Sét Kích Hoạt");
                }
            }
        }

        // END
        //========================Đồ Sao 3 Map Đầu========================
        if (((Util.isTrue(50, 50000))) && MapService.gI().isMapUpSKH(mapid)) {
            int baseRate = 50;
            if (player.itemTime.isUseCoBonLa) {
                baseRate = (int) (baseRate * (1 + 0.15));
            }

            int powerReduction = (int) Math.min(player.nPoint.power / 100000, 5) * 20;
            int finalRate = Math.max(baseRate - powerReduction, 0);

            if (finalRate > 0 && Util.nextInt(100) < finalRate) {
                short itTemp = (short) ItemService.gI().randDoSao(player.gender);
                ItemMap it = new ItemMap(zone, itTemp, 1, x, yEnd, player.id);
                List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop(itTemp);
                if (!ops.isEmpty()) {
                    it.options = ops;
                }

                int randOption = Util.nextInt(1, 100);
                boolean hasOption = false;
                if (randOption < 50) {
                    int randAddOption = Util.nextInt(100);
                    if (randAddOption < 60) {
                        it.options.add(new Item.ItemOption(107, 1));
                        hasOption = true;
                    } else if (randAddOption < 90) {
                        it.options.add(new Item.ItemOption(107, 2));
                        hasOption = true;
                    } else {
                        it.options.add(new Item.ItemOption(107, 3));
                        hasOption = true;
                    }
                }
                if (hasOption) {
                    list.add(it);
                    //   ChatGlobalService.gI().ThongBaoRoiDo(player, "[ Hệ Thống ] " + player.name + " vừa nhặt được " + it.itemTemplate.name + " tại " + this.zone.map.mapName + " khu " + this.zone.zoneId);
                }
            }
        }

        //========================Đồ Thần + Thức Ăn========================
        if (MapService.gI().isMapCold(mapid)) {
            if (DropRateBalanceService.rollWithLuck(rewardOwner,
                    DropRateBalanceService.GOD_EQUIP_NUM,
                    DropRateBalanceService.GOD_EQUIP_DEN)) {
                ItemMap it = ItemService.gI().randDoTL(this.zone, 1, x, yEnd, rewardOwner.id);
                list.add(it);
                //   ChatGlobalService.gI().ThongBaoRoiDo(player, "[ Hệ Thống ] " + player.name + " vừa nhặt được " + it.itemTemplate.name + " tại " + this.zone.map.mapName + " khu " + this.zone.zoneId);
            }
        }
        if (player.setClothes != null && player.setClothes.checkSetGod()
                && DropRateBalanceService.rollWithLuck(rewardOwner,
                        DropRateBalanceService.FOOD_DROP_NUM,
                        DropRateBalanceService.FOOD_DROP_DEN)) {
            ItemMap it = new ItemMap(zone, Util.nextInt(663, 667), 1, x, yEnd, player.id);
            list.add(it);
        }

        if (MapService.gI().isMapCold(mapid)) {
            if (Util.isTrue(20, 100)) {
                int rand = Util.nextInt(0, 4);
                ItemMap it = new ItemMap(zone, 220 + rand, 1, x, yEnd, player.id);
                it.options.add(new Item.ItemOption(71 - rand, 0));
                list.add(it);
            }
        }

        if (MapService.gI().isMapDoanhTrai(mapid) && (Util.isTrue(10, 100))) {
            ItemMap it = new ItemMap(zone, 225, 1, x, yEnd, player.id);
            it.options.add(new Item.ItemOption(74, 0));
            list.add(it);
        }

        if (MapService.gI().isMap3Planets(mapid) && (Util.isTrue(10, 100))) {
            ItemMap it = new ItemMap(zone, 225, 1, x, yEnd, player.id);
            it.options.add(new Item.ItemOption(74, 0));
            list.add(it);
        }

        if (MapService.gI().isMap3Planets(mapid) || MapService.gI().isMapNappa(mapid) || MapService.gI().isMapTuongLai(mapid) || MapService.gI().isMapCold(mapid)) {
            int num = (player.itemTime != null && player.itemTime.isUseCoBonLa) ? 1150 : 1000;
            if (Util.isTrue(num, 200 * 100) || (player.isActive() && Util.isTrue(1, 100))) {
                int rand = Util.nextInt(0, 1);
                ItemMap it = new ItemMap(zone, 19 + rand, 1, x, yEnd, player.id);
                list.add(it);
            }
        }
        if (player.setClothes != null && player.setClothes.checkSetDes() && MapService.gI().isMapNgucTu(mapid)) {
            if (DropRateBalanceService.rollWithLuck(rewardOwner,
                    DropRateBalanceService.ANGEL_SHARD_NUM,
                    DropRateBalanceService.ANGEL_SHARD_DEN)) {
                list.add(new ItemMap(zone, Util.nextInt(1066, 1070), 1, x, yEnd, player.id));
            }
        }
        if (MapService.gI().isMapNgucTu(mapid)
                && DropRateBalanceService.rollWithLuck(rewardOwner,
                        DropRateBalanceService.BI_KIEP_NUM,
                        DropRateBalanceService.BI_KIEP_DEN)) {
            list.add(new ItemMap(zone, 1229, 1, x, yEnd, player.id));
        }

        if ((Util.isTrue(10, 100) && MapService.gI().isMapNguHanhSon(mapid))) {
            list.add(new ItemMap(zone, Util.nextInt(541, 542), 1, x, yEnd, player.id));
        }

        if (this.zone.map.mapId >= 0) {
            int num = (player.itemTime != null && player.itemTime.isUseCoBonLa) ? 115 : 100;
            if (Util.isTrue(num, 100 * 100)) { // nro
                list.add(new ItemMap(zone, Util.nextInt(17, 20), 1, x, this.location.y, player.id));
            }
        }

        if (this.zone.map.mapId >= 0) {
            int num = (player.itemTime != null && player.itemTime.isUseCoBonLa) ? 1150 : 1000;
            if (Util.isTrue(num, 100 * 100)) { // spl
                list.add(new ItemMap(Util.spl(zone, Util.nextInt(441, 447), 1, x, this.location.y, player.id)));
            }
        }

        return list;

    }

    private ItemMap dropItemTask(Player player) {
        ItemMap itemMap = null;
        switch (tempId) {
            case ConstMob.KHUNG_LONG:
            case ConstMob.LON_LOI:
            case ConstMob.QUY_DAT:
                if (TaskService.gI().getIdTask(player) == ConstTask.TASK_2_0) {
                    itemMap = new ItemMap(zone, 73, 1, location.x, location.y, player.id);
                }
                break;
            case ConstMob.THAN_LAN_ME:
            case ConstMob.QUY_BAY_ME:
            case ConstMob.PHI_LONG_ME:
                if (TaskService.gI().getIdTask(player) == ConstTask.TASK_8_1) {
                    if (Util.isTrue(10, 10)) {
                        itemMap = new ItemMap(zone, 20, 1, location.x, location.y, player.id);
                    } else {
                        Service.gI().sendThongBao(player, "Con thằn lằn mẹ này không giữ ngọc, hãy tìm con thằn lằn mẹ khác");
                    }
                }
        }
        if (itemMap != null) {
            return itemMap;
        }
        return null;
    }

    private void sendMobStillAliveAffterAttacked(int dameHit, boolean crit) {
        Message msg;
        try {
            msg = new Message(-9);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt(this.point.gethp());
            msg.writer().writeInt(dameHit);
            msg.writer().writeBoolean(crit); // chí mạng
            msg.writer().writeInt(-1);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void hoiSinhMobPhoBan() {
        this.point.hp = this.point.maxHp;
        this.setTiemNang();
        Message msg;
        try {
            msg = new Message(-13);
            msg.writer().writeByte(this.id);
            msg.writer().writeByte(this.tempId);
            msg.writer().writeByte(this.lvMob); //level mob
            msg.writer().writeInt(this.point.hp);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void hoiSinhMobTayKarin() {
        this.point.hp = this.point.maxHp;
        this.maxTiemNang = 1;
        Message msg;
        try {
            msg = new Message(-13);
            msg.writer().writeByte(this.id);
            msg.writer().writeByte(this.tempId);
            msg.writer().writeByte(this.lvMob); //level mob
            msg.writer().writeInt(this.point.hp);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendSieuQuai(int type) {
        Message msg;
        try {
            msg = new Message(-75);
            msg.writer().writeByte(this.id);
            msg.writer().writeByte(type);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendDisable(boolean bool) {
        Message msg;
        try {
            msg = new Message(81);
            msg.writer().writeByte(this.id);
            msg.writer().writeBoolean(bool);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendDoneMove(boolean bool) {
        Message msg;
        try {
            msg = new Message(82);
            msg.writer().writeByte(this.id);
            msg.writer().writeBoolean(bool);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendFire(boolean bool) {
        Message msg;
        try {
            msg = new Message(85);
            msg.writer().writeByte(this.id);
            msg.writer().writeBoolean(bool);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendIce(boolean bool) {
        Message msg;
        try {
            msg = new Message(86);
            msg.writer().writeByte(this.id);
            msg.writer().writeBoolean(bool);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendWind(boolean bool) {
        Message msg;
        try {
            msg = new Message(87);
            msg.writer().writeByte(this.id);
            msg.writer().writeBoolean(bool);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    public void sendMobMaxHp(int maxHp) {
        Message msg;
        try {
            msg = new Message(87);
            msg.writer().writeByte(this.id);
            msg.writer().writeInt(maxHp);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

    private void phanSatThuong(Player plTarget, long dame) {
        if (plTarget == null || plTarget.nPoint == null || plTarget.inventory == null) {
            return;
        }
        int percentPST = plTarget.nPoint.tlPST;
        if (percentPST != 0) {
            long rawDamePST = Math.max(0L, dame) * (long) Math.max(0, percentPST) / 100L;
            int damePST = (int) Math.min((long) Integer.MAX_VALUE, rawDamePST);
            Message msg;
            try {
                msg = new Message(-9);
                msg.writer().writeByte(this.id);
                if (damePST >= this.point.hp) {
                    damePST = this.point.hp - 1;
                }
                int hpMob = this.point.hp;
                injured(null, damePST, true);
                damePST = hpMob - this.point.hp;
                msg.writer().writeInt(this.point.hp);
                msg.writer().writeInt(damePST);
                msg.writer().writeBoolean(false);
                msg.writer().writeByte(36);
                Service.gI().sendMessAllPlayerInMap(this.zone, msg);
                msg.cleanup();
            } catch (IOException e) {
            }
        }
    }

    public void startDie() {
        Message msg;
        try {
            setDie();
            this.point.hp = -1;
            this.status = 0;
            msg = new Message(-12);
            msg.writer().writeByte(this.id);
            Service.gI().sendMessAllPlayerInMap(this.zone, msg);
            msg.cleanup();
        } catch (IOException e) {
        }
    }

}
