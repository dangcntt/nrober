package boss.red_ribbon;

import boss.Boss;
import boss.BossID;
import boss.BossesData;
import event.EventManager;
import map.ItemMap;
import player.Player;
import services.Service;
import utils.Util;

public class CellMax extends Boss {

    private static final int AURA_SPAWN = 289;  // Phượng Hoàng Lửa
    private static final int AURA_PHASE2 = 293; // Huyết Ma Chiến Thần

    private long st;
    private boolean phase2AuraTriggered;

    public CellMax() throws Exception {
        super(BossID.CELL_MAX, false, true, BossesData.CELL_MAX);
    }

    private void applyBossAura(int auraId) {
        if (this.zone == null || auraId <= 0) {
            return;
        }
        Service.gI().removeActiveCustomAura(this);
        Service.gI().sendCustomAuraToAll(this, auraId);
    }

    @Override
    protected void resetBase() {
        super.resetBase();
        this.phase2AuraTriggered = false;
        this.activeRingEffId = -1;
        this.activeEquipAuraId = -1;
        this.activeFrontEffId = -1;
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        int dealt = super.injured(plAtt, damage, piercing, isMobAttack);
        if (!this.isDie() && !this.phase2AuraTriggered && this.nPoint != null && this.nPoint.hpMax > 0) {
            if ((long) this.nPoint.hp * 100L <= (long) this.nPoint.hpMax * 50L) {
                this.phase2AuraTriggered = true;
                applyBossAura(AURA_PHASE2);
                this.chat("Lõi năng lượng Cell Max quá tải! Hủy diệt toàn bộ sinh vật!");
            }
        }
        return dealt;
    }

    @Override
    public void reward(Player plKill) {
        if (this.zone == null || plKill == null) {
            return;
        }
        int x = this.location.x;
        int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 457, 2, x, y, plKill.id));
        int[] buffs = {1150, 1151, 1152, 1153};
        Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, buffs[Util.nextInt(0, buffs.length - 1)], 1, x + 15, y, plKill.id));
        if (Util.isTrue(8, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, 1600, 1, x - 15, y, plKill.id));
        }
        if (EventManager.isFeatureEnabledFor(EventManager.FEATURE_UPGRADE_PLUS_10, plKill) && Util.isTrue(20, 100)) {
            Service.gI().dropItemMap(this.zone, new ItemMap(this.zone, combine.CombineSystem.ITEM_DA_NANG_CAP_10, 1, x, y, plKill.id));
        }
        plKill.point_sukien1 += 2;
        Service.gI().sendThongBao(plKill, "Hạ Cell Max! +2 điểm Red Ribbon!");
    }

    @Override
    public void joinMap() {
        super.joinMap();
        st = System.currentTimeMillis();
        if (this.zone != null) {
            applyBossAura(this.phase2AuraTriggered ? AURA_PHASE2 : AURA_SPAWN);
        }
    }

    @Override
    public void die(Player plKill) {
        Service.gI().removeActiveCustomAura(this);
        super.die(plKill);
    }

    @Override
    public void leaveMap() {
        Service.gI().removeActiveCustomAura(this);
        super.leaveMap();
    }

    @Override
    public void leaveMapNew() {
        Service.gI().removeActiveCustomAura(this);
        super.leaveMapNew();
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
