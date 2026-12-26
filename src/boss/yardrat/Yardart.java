package boss.yardrat;


import boss.Boss;
import boss.BossData;
import consts.BossStatus;
import consts.BossType;
import consts.ConstPlayer;
import item.Item;
import map.ItemMap;
import player.Player;
import services.EffectSkillService;
import services.PlayerService;
import services.Service;
import services.SkillService;
import map.service.ChangeMapService;
import skill.Skill;
import utils.SkillUtil;
import utils.Util;

public abstract class Yardart extends Boss {

    protected int x;
    protected int x2;
    protected int y;
    protected int y2;
    protected int range;
    protected int range2;

    protected long lastTimeMove;
    protected long lastTimeHoiHP;
    protected int timeHoiHP;

    protected int rewardRatio;

    public Yardart(BossType Yardart, int id, BossData... data) throws Exception {
        super(Yardart, id, data);
    }

    @Override
    public void respawn() {
        super.respawn();
        this.init();
    }

    @Override
    public void joinMap() {
        if (zoneFinal != null) {
            joinMapByZone(zoneFinal);
            this.changeStatus(BossStatus.CHAT_S);
            this.wakeupAnotherBossWhenAppear();
            return;
        }
        if (this.zone == null) {
            if (this.parentBoss != null) {
                this.zone = parentBoss.zone;
            } else if (this.lastZone == null) {
                this.zone = getMapJoin();
            } else {
                this.zone = this.lastZone;
            }
        }
        if (this.zone != null) {
            try {
                if (this.currentLevel == 0) {
                    ChangeMapService.gI().changeMap(this, this.zone, x, y);
                    this.wakeupAnotherBossWhenAppear();
                } else {
                    ChangeMapService.gI().changeMap(this, this.zone, this.location.x, this.location.y);
                }
                this.changeStatus(BossStatus.CHAT_S);
            } catch (Exception e) {
                this.changeStatus(BossStatus.REST);
            }
        } else {
            this.changeStatus(BossStatus.RESPAWN);
        }
    }

    protected void init() {
        rewardRatio = 5;
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null || plKill.isBot || plKill.location == null || this.zone == null) {
            return;
        }
        if (Util.isTrue(1, rewardRatio)) {
            ItemMap it = new ItemMap(zone, 590, 1, plKill.location.x + (Util.nextInt(-10, 10)), plKill.location.y, plKill.id);
            it.options.clear();
            it.options.add(new Item.ItemOption(31, 1));
            Service.gI().dropItemMap(this.zone, it);
        }
    }

    @Override
    protected int getRangeCanAttackWithSkillSelect() {
        if (this.playerSkill == null || this.playerSkill.skillSelect == null || this.playerSkill.skillSelect.template == null) {
            return 300;
        }
        return switch (this.playerSkill.skillSelect.template.id) {
            case Skill.DRAGON, Skill.DEMON, Skill.GALICK, Skill.LIEN_HOAN, Skill.KAIOKEN ->
                50;
            case Skill.KAMEJOKO, Skill.MASENKO, Skill.ANTOMIC ->
                300;
            case Skill.DICH_CHUYEN_TUC_THOI ->
                400;
            default ->
                300;
        };
    }

    @Override
    public void attack() {
        if (Util.canDoWithTime(this.lastTimeAttack, 100) && this.typePk == ConstPlayer.PK_ALL) {
            this.lastTimeAttack = System.currentTimeMillis();
            try {
                if (Util.canDoWithTime(this.lastTimeHoiHP, timeHoiHP)) {
                    if (Util.isTrue(1, 2)) {
                        long regen = (long) this.nPoint.hpMax * Util.nextInt(1, 5) / 100L;
                        this.nPoint.hp = (int) Math.min((long) this.nPoint.hpMax, (long) this.nPoint.hp + regen);
                    }
                    this.lastTimeHoiHP = System.currentTimeMillis();
                }
                Player pl = getPlayerAttack();

                if (pl != null && !pl.isDie() && pl.location != null && pl.nPoint != null && ((Math.abs(pl.location.x - x) < range && Math.abs(pl.location.y - y) < range) || (Math.abs(pl.location.x - x2) < range && Math.abs(pl.location.y - y2) < range) || Util.isTrue(4, 5)) && Util.getDistance(pl, this) < range2) {
                    if (this.playerSkill.skills == null || this.playerSkill.skills.isEmpty()) {
                        return;
                    }
                    this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));
                    if (Util.getDistance(this, pl) <= this.getRangeCanAttackWithSkillSelect()) {
                        if (Util.getDistance(this, pl) < 50) {
                            if (SkillUtil.isUseSkillChuong(this)) {
                                for (int i = 0; i < 16; i++) {
                                    this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));
                                    if (!SkillUtil.isUseSkillChuong(this)) {
                                        break;
                                    }
                                }
                            }
                        }
                        if (SkillUtil.isUseSkillDam(this)) {
                            if (Util.getDistance(this, pl) < 50) {
                                this.moveTo(pl.location.x, pl.location.y);
                            } else {
                                if (Util.isTrue(1, 5)) {
                                    boolean foundChuong = false;
                                    for (int i = 0; i < 16; i++) {
                                        this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));
                                        if (SkillUtil.isUseSkillChuong(this)) {
                                            foundChuong = true;
                                            break;
                                        }
                                    }
                                    if (foundChuong) {
                                        int dir = pl.location.x > this.location.x ? 1 : -1;
                                        this.moveTo(pl.location.x + (dir * Util.nextInt(100, 150)), pl.location.y);
                                    }
                                }
                            }
                        } else if (SkillUtil.isUseSkillChuong(this)) {
                            if (Util.isTrue(1, 5)) {
                                int dir = pl.location.x > this.location.x ? 1 : -1;
                                this.moveTo(pl.location.x + (dir * Util.nextInt(100, 150)), pl.location.y);
                            }
                        }
                    } else {
                        if (Util.isTrue(3, 4)) {
                            for (int i = 0; i < 16 && !SkillUtil.isUseSkillChuong(this); i++) {
                                this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));
                            }
                            if (Util.getDistance(this, pl) <= this.getRangeCanAttackWithSkillSelect()) {
                                if (Util.isTrue(1, 5)) {
                                    int dir = pl.location.x > this.location.x ? 1 : -1;
                                    this.moveTo(pl.location.x + (dir * Util.nextInt(100, 150)), pl.location.y);
                                }
                            }
                        } else {
                            moveToPlayer(pl);
                        }
                    }
                    long rawDame = (long) pl.nPoint.hpMax * Util.nextInt(1, 3) / 100L / Util.nextInt(10, 30);
                    this.nPoint.dame = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, rawDame));
                    if (this.playerSkill.skillSelect != null && this.playerSkill.skillSelect.template != null
                            && this.playerSkill.skillSelect.template.id == Skill.DICH_CHUYEN_TUC_THOI) {
                        if (Util.isTrue(3, 4)) {
                            this.playerSkill.skillSelect = this.playerSkill.skills.get(0);
                        } else {
                            long rawTeleDame = (long) pl.nPoint.hpMax * Util.nextInt(5, 10) / 100L;
                            this.nPoint.dame = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, rawTeleDame));
                        }
                    }
                    SkillService.gI().useSkill(this, pl, null, -1, null);
                    checkPlayerDie(pl);
                    return;
                }

                if (Util.canDoWithTime(lastTimeMove, 1500)) {
                    if (this.location.x < x) {
                        Service.gI().setPos(this, x2, y2);
                    } else if (this.location.x > x2) {
                        Service.gI().setPos(this, x, y);
                    } else if (Util.isTrue(1, 2)) {
                        PlayerService.gI().playerMove(this, x2, y2);
                    } else {
                        PlayerService.gI().playerMove(this, x, y);
                    }
                    lastTimeMove = System.currentTimeMillis();
                }

                if (Util.isTrue(1, 10)) {
                    this.nPoint.hp = this.nPoint.hpMax;
                }
            } catch (Exception ex) {
            }
        }
    }

    @Override
    public void moveToPlayer(Player pl) {
        if (pl != null && pl.location != null) {
            moveTo(pl.location.x, pl.location.y);
        }
    }

    @Override
    public void moveTo(int x, int y) {
        byte dir = (byte) (this.location.x - x < 0 ? 1 : -1);
        byte move = (byte) Util.nextInt(10, 15);
        int xMove = x + (dir == 1 ? move : -move);
        if (this.zone == null || this.zone.map == null) {
            return;
        }
        int yMove = this.zone.map.yPhysicInTop(xMove, 100);
        PlayerService.gI().playerMove(this, xMove, yMove);
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (!piercing && Util.isTrue(10, 100)) {
                this.chat("Xí hụt");
                return 0;
            }
            if (!piercing && effectSkill.isShielding) {
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage = damage / 1;
            }

            int maxHit = Math.max(1, this.nPoint.hpMax / 100);
            if (!piercing && damage > maxHit) {
                damage = maxHit;
            }
            damage = Math.max(0L, Math.min(damage, Integer.MAX_VALUE));
            if (this.nPoint.hp > damage) {
                this.nPoint.subHP(damage);
            } else {
                Service.gI().hsChar(this, this.nPoint.hpMax, this.nPoint.mpMax);
                this.nPoint.hp = this.nPoint.hpMax;
                this.nPoint.mp = this.nPoint.mpMax;
                if (Util.isTrue(1, 10)) {
                    Service.gI().Send_Info_NV(this);
                }
                if (plAtt != null && !plAtt.isBot) {
                    reward(plAtt);
                }
            }
            return (int) Math.max(0L, Math.min(damage, Integer.MAX_VALUE));
        } else {
            return 0;
        }
    }
//
//    @Override
//    public void afk() {
//        Service.gI().hsChar(this, this.nPoint.hpMax, this.nPoint.mpMax);
//        this.changeStatus(BossStatus.CHAT_S);
//        this.nPoint.hp = 1;
//    }

}
