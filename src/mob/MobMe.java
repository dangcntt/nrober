package mob;
import map.Zone;
import player.Player;
import skill.Skill;
import utils.SkillUtil;
import services.Service;
import utils.Util;
import network.Message;

public final class MobMe extends Mob {

    private Player player;
    private final long lastTimeSpawn;
    private final int timeSurvive;

    public MobMe(Player player) {
        super();
        Skill skill12 = (player != null && player.playerSkill != null) ? player.playerSkill.getSkillbyId(12) : null;
        if (player == null || skill12 == null) {
            this.player = null;
            this.lastTimeSpawn = System.currentTimeMillis();
            this.timeSurvive = 0;
            return;
        }
        this.player = player;
        this.id = (int) player.id;
        int level = skill12.point;
        this.tempId = SkillUtil.getTempMobMe(level);
        this.point.maxHp = (int) Math.min(SkillUtil.getHPMobMe(player.nPoint.hpMax, level), 2_147_483_647);
        this.point.dame = (int) Math.min(SkillUtil.getHPMobMe(player.nPoint.getDameAttack(false), level), 2_147_483_647);
        this.point.hp = this.point.maxHp;
        this.zone = player.zone;
        this.lastTimeSpawn = System.currentTimeMillis();
        this.timeSurvive = SkillUtil.getTimeSurviveMobMe(level);
        spawn();
    }

    @Override
    public void update() {
        Player p = this.player;
        if (p == null) {
            return;
        }
        if (Util.canDoWithTime(lastTimeSpawn, timeSurvive) && p.setClothes.pikkoroDaimao != 5) {
            this.mobMeDie();
            this.dispose();
        }
    }

    public void attack(Player pl, Mob mob, boolean miss) {
        Player p = this.player;
        if (p == null) {
            return;
        }
        try {
            if (pl != null) {
                int dame = !miss ? this.point.dame : 0;
                if ((pl.nPoint.hp > dame && pl.nPoint.hp > pl.nPoint.hpMax * 0.05) || p.setClothes.pikkoroDaimao == 5) {
                    int dameHit = pl.injured(p, dame, true, true);
                    Message msg = null;
                    try {
                        msg = new Message(-95);
                        msg.writer().writeByte(2);
                        msg.writer().writeInt(this.id);
                        msg.writer().writeInt((int) pl.id);
                        msg.writer().writeInt(dameHit);
                        msg.writer().writeInt(pl.nPoint.hp);
                        Service.gI().sendMessAllPlayerInMap(p, msg);
                    } finally {
                        if (msg != null) {
                            msg.cleanup();
                        }
                    }
                }
            }

            if (mob != null) {
                Message msg = null;
                long tnsm = 0;
                boolean attacked = false;
                try {
                    synchronized (mob) {
                        if (!mob.isDie() && mob.point.gethp() > this.point.dame) {
                            tnsm = mob.getTiemNangForPlayer(p, this.point.dame);
                            msg = new Message(-95);
                            msg.writer().writeByte(3);
                            msg.writer().writeInt(this.id);
                            msg.writer().writeInt((int) mob.id);
                            mob.point.sethp(mob.point.gethp() - this.point.dame);
                            msg.writer().writeInt(mob.point.gethp());
                            msg.writer().writeInt(this.point.dame);
                            attacked = true;
                        }
                    }
                    if (attacked) {
                        Service.gI().sendMessAllPlayerInMap(p, msg);
                        Service.gI().addSMTN(p, (byte) 2, tnsm, true);
                    }
                } finally {
                    if (msg != null) {
                        msg.cleanup();
                    }
                }
            }
        } catch (Exception e) {
        }
    }

    //tạo mobme
    public void spawn() {
        Player p = this.player;
        if (p == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-95);
            msg.writer().writeByte(0);//type
            msg.writer().writeInt((int) p.id);
            msg.writer().writeShort(this.tempId);
            msg.writer().writeInt(this.point.hp);// hp mob
            Service.gI().sendMessAllPlayerInMap(p, msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void goToMap(Zone zone) {
        if (zone != null) {
            this.removeMobInMap();
            this.zone = zone;
        }
    }

    //xóa mobme khỏi map
    private void removeMobInMap() {
        Player p = this.player;
        if (p == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-95);
            msg.writer().writeByte(7);//type
            msg.writer().writeInt((int) p.id);
            Service.gI().sendMessAllPlayerInMap(p, msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void mobMeDie() {
        Player p = this.player;
        if (p == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-95);
            msg.writer().writeByte(6);//type
            msg.writer().writeInt((int) p.id);
            Service.gI().sendMessAllPlayerInMap(p, msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    @Override
    public synchronized void injured(Player plAtt, long damage, boolean dieWhenHpFull) {
        Message msg = null;
        try {
            if (isDie() || this.player == null || plAtt == null) {
                return;
            }
            if (damage < 0) {
                damage = 0;
            }
            int maxDamage = Math.max(1, point.maxHp / 20);
            if (damage > maxDamage) {
                damage = maxDamage;
            }
            point.hp = (int) Math.max(0L, point.hp - damage);
            int skillId = (plAtt.playerSkill != null
                    && plAtt.playerSkill.skillSelect != null
                    && plAtt.playerSkill.skillSelect.template != null)
                    ? plAtt.playerSkill.skillSelect.template.id : 0;
            msg = new Message(-95);
            msg.writer().writeByte(5);//type
            msg.writer().writeInt((int) plAtt.id);
            msg.writer().writeByte(skillId); // id skill
            msg.writer().writeInt(id); //mob id
            msg.writer().writeInt((int) damage);
            msg.writer().writeInt(point.hp);
            Service.gI().sendMessAllPlayerInMap(this.player, msg);
            if (isDie()) {
                mobMeDie();
                dispose();
            }
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public synchronized void dispose() {
        Player p = this.player;
        if (p != null) {
            if (p.mobMe == this) {
                p.mobMe = null;
            }
            this.player = null;
        }
    }
}
