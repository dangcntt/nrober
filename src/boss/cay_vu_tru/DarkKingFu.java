package boss.cay_vu_tru;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import event.EventManager;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import map.ItemMap;
import player.Player;
import services.Service;
import utils.Util;

public class DarkKingFu extends Boss {

    private long st;
    private int shieldStage;
    private int shieldHitsLeft;
    private long brokenUntil;
    private final Map<Long, Long> damageByPlayer = new ConcurrentHashMap<>();

    public DarkKingFu() throws Exception {
        super(BossID.DARK_KING_FU, false, true, BossesData.DARK_KING_FU);
    }

    @Override
    protected void resetBase() {
        super.resetBase();
        this.shieldStage = 0;
        this.shieldHitsLeft = 0;
        this.brokenUntil = 0;
        this.damageByPlayer.clear();
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie()) {
            return 0;
        }
        long now = System.currentTimeMillis();
        long adjusted = damage;
        if (this.shieldHitsLeft > 0) {
            long shielded = Math.max(1L, damage * 20L / 100L);
            adjusted = Boss.applyThanHuyDietShieldBreak(plAtt, damage, shielded);
            this.shieldHitsLeft = Math.max(0, this.shieldHitsLeft - (Boss.hasFullThanHuyDiet(plAtt) ? 2 : 1));
            if (this.shieldHitsLeft == 0) {
                this.brokenUntil = now + 10_000L;
                if (this.zone != null) {
                    if (plAtt != null) {
                        Service.gI().sendThongBaoFromAdmin(plAtt, "Khiên 3 Hành Tinh đã vỡ! Sát thương x2 trong 10 giây!");
                    }
                    this.chat("Không thể nào! Khiên của ta vỡ rồi!");
                }
            }
        } else if (now < this.brokenUntil) {
            adjusted = Math.min(2_147_483_647L, damage * 2L);
        }

        int dealt = super.injured(plAtt, adjusted, piercing, isMobAttack);
        if (plAtt != null && plAtt.isPl() && dealt > 0) {
            this.damageByPlayer.merge(plAtt.id, (long) dealt, Long::sum);
        }

        if (!this.isDie() && this.nPoint != null && this.nPoint.hpMax > 0) {
            int hpPct = (int) ((long) this.nPoint.hp * 100L / this.nPoint.hpMax);
            if (this.shieldStage == 0 && hpPct <= 75) {
                activateShield(1);
            } else if (this.shieldStage == 1 && hpPct <= 50) {
                activateShield(2);
            } else if (this.shieldStage == 2 && hpPct <= 25) {
                activateShield(3);
            }
        }
        return dealt;
    }

    private void activateShield(int stage) {
        this.shieldStage = stage;
        this.shieldHitsLeft = 30;
        this.brokenUntil = 0;
        this.chat("Khiên Hành Tinh tầng " + stage + "/3! Hãy phá vỡ nếu có thể!");
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || this.zone.map == null) {
            return;
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        long ownerId = plKill != null ? plKill.id : -1;
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, Util.nextInt(2, 3), x, y, ownerId));
        if (EventManager.isFeatureEnabledFor(EventManager.FEATURE_UPGRADE_PLUS_10, plKill) && Util.isTrue(35, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, combine.CombineSystem.ITEM_DA_NANG_CAP_10, Util.nextInt(1, 2), x + 15, y, ownerId));
        }

        long maxHp = this.nPoint != null && this.nPoint.hpMax > 0 ? this.nPoint.hpMax : 1L;
        for (Player p : this.zone.getPlayers()) {
            if (p == null || !p.isPl()) {
                continue;
            }
            long dmg = this.damageByPlayer.getOrDefault(p.id, 0L);
            int bonus = 0;
            if (dmg >= maxHp * 50L / 100L) {
                bonus += 3;
            } else if (dmg >= maxHp * 10L / 100L) {
                bonus += 2;
            }
            if (plKill != null && p.id == plKill.id) {
                bonus += 2;
            }
            if (bonus > 0) {
                p.point_sukien2 += bonus;
                Service.gI().sendThongBao(p, "Hạ Dark King Fu! +" + bonus + " điểm Hủy Diệt (đổi danh hiệu tại Whis)!");
            }
        }
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
    }

    @Override
    public void autoLeaveMap() {
        if (this.zone != null && this.zone.getNumOfPlayers() > 0) {
            st = System.currentTimeMillis();
            return;
        }
        if (Util.canDoWithTime(st, 900_000L)) {
            this.leaveMapNew();
        }
    }
}
