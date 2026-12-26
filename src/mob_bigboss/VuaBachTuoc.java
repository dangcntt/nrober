package mob_bigboss;
import mob.BigBoss;
import mob.Mob;
import network.Message;
import player.Player;
import services.Service;
import utils.Util;

public class VuaBachTuoc extends BigBoss {

    private boolean sentDiePacket;

    public VuaBachTuoc(Mob mob) {
        super(mob);
    }

    @Override
    public void update() {
        super.update();
        if (this.isDie()) {
            if (!sentDiePacket) {
                sentDiePacket = true;
                if (this.zone != null) {
                    Service.gI().sendBigBoss(this.zone, 7, 0, -1, -1);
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
            if (player != null && player.location != null && !player.isDie() && player.location.x > 440 && player.location.x < 950) {
                int dis = Util.getDistance(player, this);
                if (dis <= 100) {
                    action = 3;
                } else if (dis <= 200) {
                    action = 4;
                } else {
                    action = 5;
                    this.location.x = (short) player.location.x;
                }
                int dame = 0;
                if (action == 3 || action == 4) {
                    int dameMob = this.point.getDameAttack();
                    dame = player.injured(null, dameMob, false, true);
                }
                Message msg = null;
                try {
                    msg = new Message(102);
                    msg.writer().writeByte(action);
                    if (action == 3 || action == 4) {
                        msg.writer().writeByte(1); // SIZE PLAYER ATTACK
                        msg.writer().writeInt((int) player.id); // PLAYER ID
                        msg.writer().writeInt(dame); // DAME
                    } else {
                        msg.writer().writeShort(this.location.x);
                    }
                    Service.gI().sendMessAllPlayerInMap(zone, msg);
                } catch (Exception e) {
                } finally {
                    if (msg != null) {
                        msg.cleanup();
                    }
                }
            }
            lastBigBossAttackTime = System.currentTimeMillis();
        }
    }

}
