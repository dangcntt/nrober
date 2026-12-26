package boss_con_duong_ran_doc;


import boss.Boss;
import boss.BossData;
import boss.BossID;
import consts.BossStatus;
import boss.Boss_Manager.SnakeWayManager;
import consts.ConstPlayer;
import static consts.BossType.PHOBANCDRD;
import clan.Clan;
import network.Message;
import java.util.ArrayList;
import java.util.List;
import map.ItemMap;
import map.Zone;
import player.Player;
import services.EffectSkillService;
import map.service.MapService;
import services.PlayerService;
import skill.Skill;
import services.Service;
import map.service.ChangeMapService;
import utils.Util;

public class SAIBAMEN extends Boss {

    private Clan clan;
    private int idboss;
    private long lastTimeAfkWait;
    private volatile Player bomAttacker;

    private static final int[][] FULL_GALICK = new int[][]{{Skill.GALICK, 1}, {Skill.GALICK, 2}, {Skill.GALICK, 3}, {Skill.GALICK, 4}, {Skill.GALICK, 5}, {Skill.GALICK, 6}, {Skill.GALICK, 7}};

    public SAIBAMEN(Zone zone, Clan clan, int id, int dame, int hp) throws Exception {
        super(PHOBANCDRD, BossID.SAIBAMEN - id, new BossData(
                "Số " + id,
                ConstPlayer.XAYDA,
                new short[]{642, 643, 644, -1, -1, -1},
                ((10000 + dame)),
                new int[]{((500000 + hp))},
                new int[]{144},
                (int[][]) Util.addArray(FULL_GALICK),
                new String[]{},
                new String[]{},
                new String[]{},
                60
        ));
        this.zone = zone;
        this.clan = clan;
        this.idboss = id;
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null || this.zone == null || this.zone.map == null) {
            return;
        }
        if (Util.isTrue(100, 100)) {
            ItemMap it = new ItemMap(this.zone, 19, 1, this.location.x, this.zone.map.yPhysicInTop(this.location.x,
                    this.location.y - 24), plKill.id);
            Service.gI().dropItemMap(this.zone, it);
        }
    }

    @Override
    public void afk() {
        if (this.clan == null || this.clan.ConDuongRanDoc == null) {
            this.leaveMap();
            return;
        }
        if (this.idboss == 1) {
            Player pl = getPlayerAttack();
            if (pl == null || pl.isDie()) {
                return;
            }

            if (this.lastTimeAfkWait == 0) {
                this.changeToTypePK();
                this.lastTimeAfkWait = System.currentTimeMillis();
                return;
            }
            if (Util.canDoWithTime(this.lastTimeAfkWait, 1500)) {
                this.lastTimeAfkWait = 0;
                this.changeStatus(BossStatus.ACTIVE);
            }
        } else if (9 - this.clan.ConDuongRanDoc.getNumBossAlive() == this.idboss) {
            this.changeStatus(BossStatus.ACTIVE);
        }
    }

    @Override
    public void joinMap() {
        ChangeMapService.gI().changeMap(this, this.zone, 420 + (this.idboss * 15), 342);
        this.changeStatus(BossStatus.AFK);
    }

    @Override
    public void die(Player plKill) {
        if (plKill != null && !plKill.isBot) {
            reward(plKill);
        }
        this.changeStatus(BossStatus.DIE);
    }

    @Override
    public void leaveMap() {
        ChangeMapService.gI().exitMap(this);
        this.lastZone = null;
        this.lastTimeRest = System.currentTimeMillis();
        this.changeStatus(BossStatus.REST);
        SnakeWayManager.gI().removeBoss(this);
        this.dispose();
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (!piercing && Util.isTrue(this.nPoint.tlNeDon, 1000)) {
                this.chat("Xí hụt");
                return 0;
            }
            damage = Math.max(0L, this.nPoint.subDameInjureWithDeff(damage / 7));
            if (!piercing && effectSkill != null && effectSkill.isShielding) {
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage = damage / 4;
            }
            damage = Math.max(0L, damage);
            this.nPoint.subHP(damage);
            if (isDie()) {
                setBom(plAtt);
            }
            return (int) Math.min((long) Integer.MAX_VALUE, damage);
        } else {
            return 0;
        }
    }

    @Override
    public void update() {
        if (this.playerSkill != null && this.playerSkill.prepareTuSat) {
            if (Util.canDoWithTime(this.playerSkill.lastTimePrepareTuSat, 2500)) {
                detonateBom();
            }
            return;
        }
        super.update();
    }

    @Override
    public synchronized void setBom(Player plAtt) {
        if (this.playerSkill == null || this.playerSkill.prepareTuSat) {
            return;
        }
        if (this.zone != null) {
            for (Player pl : new ArrayList<>(this.zone.getPlayers())) {
                if (pl != null) {
                    Service.gI().sendThongBao(pl, pl.name + " coi chừng đấy!");
                }
            }
        }
        if (plAtt != null) {
            Service.gI().chat(plAtt, "Trời ơi muộn mất rồi");
            EffectSkillService.gI().startStun(plAtt, System.currentTimeMillis(), 3500);
        }
        // gồng tự sát (kích nổ trong update() sau 2500ms, không busy-spin)
        this.bomAttacker = plAtt;
        this.playerSkill.prepareTuSat = true;
        this.playerSkill.lastTimePrepareTuSat = System.currentTimeMillis();
        if (this.zone != null) {
            Message msg = null;
            try {
                msg = new Message(-45);
                msg.writer().writeByte(7);
                msg.writer().writeInt((int) this.id);
                msg.writer().writeShort(104);
                msg.writer().writeShort(2000);
                Service.gI().sendMessAllPlayerInMap(this, msg);
            } catch (Exception e) {
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
        this.nPoint.hp = 0;
        Service.gI().chat(this, "He he he");
    }

    private synchronized void detonateBom() {
        if (this.playerSkill == null || !this.playerSkill.prepareTuSat) {
            return;
        }
        this.playerSkill.prepareTuSat = false;
        Player attacker = this.bomAttacker;
        this.bomAttacker = null;
        Zone currentZone = this.zone;
        setDie(this);
        die(attacker);
        if (currentZone != null && currentZone.map != null && !MapService.gI().isMapOffline(currentZone.map.mapId)) {
            long dame = (long) this.nPoint.hpMax * 100L;
            List<Player> playersMap = new ArrayList<>(currentZone.getNotBosses());
            for (Player pl : playersMap) {
                if (pl != null && !this.equals(pl)) {
                    pl.injured(this, dame, false, false);
                    PlayerService.gI().sendInfoHpMpMoney(pl);
                    Service.gI().Send_Info_NV(pl);
                }
            }
        }
    }
}
