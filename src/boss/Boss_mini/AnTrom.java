package boss.Boss_mini;

import boss.Boss;
import boss.BossData;
import boss.BossID;
import consts.BossStatus;
import static consts.BossType.ANTROM;
import consts.ConstPlayer;
import consts.ConstTaskBadges;
import map.ItemMap;
import map.Zone;
import player.Player;
import services.EffectSkillService;
import services.Service;
import services.SkillService;
import map.service.ChangeMapService;
import map.service.MapService;
import services.PlayerService;
import skill.Skill;
import task.BadgesTaskService;
import utils.Util;

public class AnTrom extends Boss {

    private long goldAnTrom;
    private long lastTimeAnTrom;
    private long lastTimeJoinMap;
    private static final long timeChangeMap = 1000;

    public AnTrom() throws Exception {
        super(BossID.AN_TROM, new BossData(
                "Ăn Trộm ",
                ConstPlayer.TRAI_DAT,
                new short[]{201, 202, 203, -1, -1, -1},
                1,
                new int[]{100},
                new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 24, 25, 26, 27, 28, 29, 30, 31, 32, 33, 34, 35, 36, 37, 63, 64, 65, 66, 67, 68, 69, 70, 71, 72, 73, 74, 75, 76, 77, 79, 80, 81, 82, 83, 84, 92, 93, 94, 96, 97, 98, 99, 100, 102, 103, 104, 105, 106, 107, 108, 109, 110}, //map join
                new int[][]{
                    {Skill.THAI_DUONG_HA_SAN, 3, 50000}},
                new String[]{}, //text chat 1
                new String[]{}, //text chat 2
                new String[]{}, //text chat 3
                600));

    }

    @Override
    public Zone getMapJoin() {
        int mapId = this.data[this.currentLevel].getMapJoin()[Util.nextInt(0, this.data[this.currentLevel].getMapJoin().length - 1)];
        map.Map map = MapService.gI().getMapById(mapId);
        if (map == null || map.zones == null || map.zones.isEmpty()) {
            return null;
        }
        return map.zones.get(0);
    }

    @Override
    public Player getPlayerAttack() {
        return super.getPlayerAttack();
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            damage = 1;
            this.nPoint.subHP(damage);
            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }
            if (plAtt != null && this.playerSkill != null && this.playerSkill.skills != null && !this.playerSkill.skills.isEmpty()) {
                this.playerSkill.skillSelect = this.playerSkill.skills.get(Util.nextInt(0, this.playerSkill.skills.size() - 1));
                SkillService.gI().useSkill(this, plAtt, null, -1, null);
            }
            return (int) damage;
        } else {
            return 0;
        }
    }

    @Override
    public void attack() {
        if (Util.canDoWithTime(this.lastTimeAttack, 100) && this.typePk == ConstPlayer.PK_ALL) {
            this.lastTimeAttack = System.currentTimeMillis();
            try {
                Player pl = this.getPlayerAttack();
                if (pl == null || pl.isDie() || pl.location == null) {
                    return;
                }

                if (Util.getDistance(this, pl) <= 40) {
                    if (!Util.canDoWithTime(this.lastTimeAnTrom, 500) || goldAnTrom > 10_000_000_000L) {
                        return;
                    }
                    int gold = 0;
                    if (pl.isPl() && pl.inventory != null) {
                        synchronized (pl.inventory) {
                            if (pl.inventory.gold >= 1_000_000_000L) {
                                gold = Util.nextInt(4_000_000, 5_000_000);
                            } else if (pl.inventory.gold >= 2_000_000L) {
                                gold = Util.nextInt(200_000, 1_000_000);
                            } else if (pl.inventory.gold >= 1_000_000L) {
                                gold = Util.nextInt(1000, 2000);
                            }
                            if (gold > 0 && pl.inventory.gold >= gold) {
                                pl.inventory.gold -= gold;
                            } else {
                                gold = 0;
                            }
                        }

                        if (gold > 0) {
                            goldAnTrom += gold;
                            this.chat("Haha đã trộm được " + Util.numberToMoney(goldAnTrom) + " Vàng");
                            Service.gI().stealMoney(pl, -gold);
                            if (this.zone != null) {
                                ItemMap itemMap = new ItemMap(this.zone, 190, gold, (this.location.x + pl.location.x) / 2, this.location.y, this.id);
                                Service.gI().dropItemMap(this.zone, itemMap);
                                Service.gI().sendToAntherMePickItem(this, itemMap.itemMapId);
                                this.zone.removeItemMap(itemMap);
                            }
                            this.lastTimeAnTrom = System.currentTimeMillis();
                        }
                    }
                } else {
                    if (Util.isTrue(1, 2)) {
                        this.moveToPlayer(pl);
                    }
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    @Override
    public void moveTo(int x, int y) {
        byte dir = (byte) (this.location.x - x < 0 ? 1 : -1);
        byte move = (byte) Util.nextInt(30, 40);
        PlayerService.gI().playerMove(this, this.location.x + (dir == 1 ? move : -move), y);
    }

    @Override
    public void die(Player plKill) {
        if (plKill != null && !plKill.isBot) {
            BadgesTaskService.updateCountBagesTask(plKill, ConstTaskBadges.BI_MOC_SACH_TUI, 1);
            this.reward(plKill);
        }
        this.changeStatus(BossStatus.DIE);
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null || plKill.isBot || this.zone == null || this.zone.map == null) {
            return;
        }
        if (goldAnTrom != 0) {
            goldAnTrom = goldAnTrom * 8 / 10;
            for (byte i = 0; i < 5; i++) {
                int x = this.location.x + i * 3;
                int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
                ItemMap gold = new ItemMap(this.zone, 190, (int) (goldAnTrom / 5), x, y, plKill.id);
                Service.gI().dropItemMap(this.zone, gold);
            }
            int x1 = this.location.x + Util.nextInt(-10, 10);
            int y1 = this.zone.map.yPhysicInTop(x1, this.location.y - 24);
            ItemMap item1591 = new ItemMap(this.zone, 1591, 1, x1, y1, plKill.id);
            Service.gI().dropItemMap(this.zone, item1591);
            
            int x2 = this.location.x + Util.nextInt(-10, 10);
            int y2 = this.zone.map.yPhysicInTop(x2, this.location.y - 24);
            ItemMap item1594 = new ItemMap(this.zone, 1594, 1, x2, y2, plKill.id);
            Service.gI().dropItemMap(this.zone, item1594);
            
            if (plKill.event != null) {
                plKill.event.addEventPoint(5);
                Service.gI().sendThongBao(plKill, "+5 Point");
            }
        }
    }

    private long st;

    @Override
    public void active() {
        if (this.typePk == ConstPlayer.NON_PK) {
            this.changeToTypePK();
        }
        this.attack();
        if (Util.canDoWithTime(st, 900000)) {
            this.changeStatus(BossStatus.LEAVE_MAP);
        }
    }

    @Override
    public void joinMap() {
        this.name = "Ăn Trộm " + Util.nextInt(1, 49);
        this.nPoint.hpMax = Util.nextInt(1, 100);
        this.nPoint.hp = this.nPoint.hpMax;
        this.nPoint.dameg = this.nPoint.hpMax / 10;
        goldAnTrom = 0;
        this.joinMap2();
        st = System.currentTimeMillis();
    }

    public void joinMap2() {
        if (this.zone == null) {
            if (this.parentBoss != null) {
                this.zone = parentBoss.zone;
            } else if (this.lastZone == null) {
                this.zone = getMapJoin();
            } else {
                this.zone = this.lastZone;
            }
        }
        if (this.zone != null && this.zone.map != null && this.zone.map.zones != null && !this.zone.map.zones.isEmpty()) {
            try {
                int zoneid = 0;
                this.zone = this.zone.map.zones.get(zoneid);
                ChangeMapService.gI().changeMap(this, this.zone, -1, -1);

                this.changeStatus(BossStatus.CHAT_S);
            } catch (Exception e) {
                this.changeStatus(BossStatus.REST);
            }
        } else {
            this.changeStatus(BossStatus.RESPAWN);
        }
    }

    @Override
    public void leaveMap() {
        ChangeMapService.gI().exitMap(this);
        this.lastZone = null;
        this.lastTimeRest = System.currentTimeMillis();
        this.changeStatus(BossStatus.REST);
    }

}
