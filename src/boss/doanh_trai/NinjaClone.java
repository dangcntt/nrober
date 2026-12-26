package boss.doanh_trai;


import boss.Boss;
import boss.BossData;
import consts.BossStatus;
import consts.ConstPlayer;
import boss.Boss_Manager.RedRibbonHQManager;
import static consts.BossType.PHOBANDT;
import map.ItemMap;
import map.Zone;
import player.Player;
import skill.Skill;
import services.EffectSkillService;
import services.Service;
import map.service.ChangeMapService;
import utils.Util;

public class NinjaClone extends Boss {

    private Boss boss;

    public NinjaClone(Zone zone, Boss boss, int dame, int hp, int id) throws Exception {
        super(PHOBANDT, id, new BossData(
                "Ninja Áo Tím", //name
                ConstPlayer.TRAI_DAT, //gender
                new short[]{123, 124, 125, -1, -1, -1}, //outfit {head, body, leg, bag, aura, eff}
                ((dame)), //dame
                new int[]{((hp))}, //hp
                new int[]{54}, //map join
                new int[][]{
                    {Skill.DEMON, 3, 1}, {Skill.DEMON, 6, 2}, {Skill.DRAGON, 7, 3}, {Skill.DRAGON, 1, 4}, {Skill.GALICK, 5, 5},
                    {Skill.KAMEJOKO, 7, 6}, {Skill.KAMEJOKO, 6, 7}, {Skill.KAMEJOKO, 5, 8}, {Skill.KAMEJOKO, 4, 9}, {Skill.KAMEJOKO, 3, 10}, {Skill.KAMEJOKO, 2, 11}, {Skill.KAMEJOKO, 1, 12},
                    {Skill.ANTOMIC, 1, 13}, {Skill.ANTOMIC, 2, 14}, {Skill.ANTOMIC, 3, 15}, {Skill.ANTOMIC, 4, 16}, {Skill.ANTOMIC, 5, 17}, {Skill.ANTOMIC, 6, 19}, {Skill.ANTOMIC, 7, 20},
                    {Skill.MASENKO, 1, 21}, {Skill.MASENKO, 5, 22}, {Skill.MASENKO, 6, 23},},
                new String[]{}, //text chat 1
                new String[]{"|-1|Ta sẽ xé xác ngươi ra thành trăm mảnh",
                    "|-1|Ha ha ha"}, //text chat 2
                new String[]{}, //text chat 3
                60
        ));
        this.zone = zone;
        this.boss = boss;
    }

    @Override
    public void reward(Player plKill) {
        if (plKill == null || this.zone == null || this.zone.map == null) {
            return;
        }
        if (!plKill.isBot && plKill.event != null) {
            int diem = 5;
            plKill.event.addEventPoint(diem);
            Service.gI().sendThongBao(plKill, "+5 Point");
        }
        if (Util.isTrue(10, 100)) {
            ItemMap it = new ItemMap(this.zone, 17, 1, this.location.x, this.zone.map.yPhysicInTop(this.location.x,
                    this.location.y - 24), plKill.id);
            Service.gI().dropItemMap(this.zone, it);
        }
    }

    @Override
    public void joinMap() {
        if (this.zone == null || this.boss == null || this.boss.location == null) {
            return;
        }
        ChangeMapService.gI().changeMap(this, this.zone,
                this.boss.location.x + Util.nextInt(-200, 200), this.boss.location.y);
        this.changeStatus(BossStatus.CHAT_S);
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (rollDodgeWithThd(plAtt, piercing, 20, 100)) {
                this.chat("Xí hụt");
                return 0;
            }
            if (isNrnmCapped(plAtt)) {
                return 1;
            }
            long scaled = Math.max(0L, damage) / 2L;
            damage = this.nPoint.subDameInjureWithDeff(Math.min(scaled, (long) Integer.MAX_VALUE + Math.max(0L, (long) this.nPoint.def)));
            if (!piercing && effectSkill.isShielding) {
                if (damage > nPoint.hpMax) {
                    EffectSkillService.gI().breakShield(this);
                }
                damage = damage / 2;
            }
            int finalDamage = applyDamageAndLeaderboard(plAtt, damage, -1L);
            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }
            return finalDamage;
        } else {
            return 0;
        }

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
        this.boss = null;
        this.lastTimeRest = System.currentTimeMillis();
        this.changeStatus(BossStatus.REST);
        RedRibbonHQManager.gI().removeBoss(this);
        this.dispose();
    }
}
