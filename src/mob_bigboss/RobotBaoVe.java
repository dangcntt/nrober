package mob_bigboss;
import mob.BigBoss;
import mob.Mob;
import player.Player;
import services.Service;
import utils.Util;

public class RobotBaoVe extends BigBoss {

    private boolean sentDiePacket;

    public RobotBaoVe(Mob mob) {
        super(mob);
    }

    @Override
    public void update() {
        super.update();
        if (this.isDie()) {
            if (!sentDiePacket) {
                sentDiePacket = true;
                if (this.zone != null) {
                    Service.gI().sendBigBoss(this.zone, 6, 0, -1, -1);
                }
            }
        } else {
            sentDiePacket = false;
        }
    }

    @Override
    public void attack() {
        if (this.zone == null || this.effectSkill == null || this.location == null || this.point == null) {
            return;
        }
        Player player = getPlayerCanAttack();
        if (!isDie() && !effectSkill.isHaveEffectSkill() && Util.canDoWithTime(lastBigBossAttackTime, 1000)) {
            if (player != null && player.location != null && !player.isDie()) {
                int dameMob = this.point.getDameAttack();
                int dame = player.injured(null, dameMob, false, true);
                action = 0;
                int dis = Util.getDistance(player, this);
                if (dis <= 100) {
                    action = 0;
                } else if (dis > 100 && dis <= 200) {
                    action = 1;
                } else if (dis > 200) {
                    action = 2;
                }
                this.location.x = (short) player.location.x;
                Service.gI().sendBigBoss(this.zone, action, 1, (int) player.id, dame);
            }
            lastBigBossAttackTime = System.currentTimeMillis();
        }
    }

}
