package mob;

import utils.Util;

public class MobPoint {

    public final Mob mob;
    public int hp;
    public int maxHp;
    public int dame;

    public MobPoint(Mob mob) {
        this.mob = mob;
    }

    public int getHpFull() {
        return maxHp;
    }

    public void setHpFull(int hp) {
        maxHp = hp;
    }

    public int gethp() {
        return hp;
    }

    public void sethp(int hp) {
        if (hp < 0) {
            this.hp = 0;
        } else {
            this.hp = hp;
        }
    }

    public int getDameAttack() {
        if (this.dame != 0) {
            long dameAttack = (long) this.dame + Util.nextInt(-(this.dame / 100), (this.dame / 100));
            return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, dameAttack));
        }
        long baseDame = (long) this.getHpFull() * Util.nextInt(mob.pDame - 1, mob.pDame + 1) / 100L
                + Util.nextInt(-(mob.level * 10), mob.level * 10);
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, baseDame));
    }
}
