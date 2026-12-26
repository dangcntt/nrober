package matches;
import consts.ConstAchievement;
import managers.PVPManager;
import matches.PVP;
import matches.TYPE_LOSE_PVP;
import matches.TYPE_PVP;
import services.AchievementService;
import player.Inventory;
import player.Player;
import server.Client;
import services.Service;
import utils.Util;

public class ThachDau extends PVP {

    private int goldThachDau;
    private long goldReward;

    public ThachDau(Player p1, Player p2, int goldThachDau) {
        super(TYPE_PVP.THACH_DAU, p1, p2, false);
        this.goldThachDau = Math.max(0, goldThachDau);
        this.goldReward = ((long) this.goldThachDau * 2L * 90L) / 100L;
        this.start();
        if (this.started) {
            PVPManager.gI().addPVP(this);
        }
    }

    @Override
    public void start() {
        if (this.p1 == null || this.p2 == null) {
            this.dispose();
            return;
        }
        Object lock1 = this.p1.id < this.p2.id ? this.p1.inventory : this.p2.inventory;
        Object lock2 = this.p1.id < this.p2.id ? this.p2.inventory : this.p1.inventory;
        synchronized (lock1) {
            synchronized (lock2) {
                if (this.p1.inventory.gold < this.goldThachDau || this.p2.inventory.gold < this.goldThachDau) {
                    Service.gI().sendThongBao(this.p1, "Một trong hai bên không đủ vàng thách đấu");
                    Service.gI().sendThongBao(this.p2, "Một trong hai bên không đủ vàng thách đấu");
                    this.dispose();
                    return;
                }
                this.p1.inventory.gold -= this.goldThachDau;
                this.p2.inventory.gold -= this.goldThachDau;
            }
        }
        Service.gI().sendMoney(this.p1);
        Service.gI().sendMoney(this.p2);
        super.start();
    }

    @Override
    public void finish() {

    }

    @Override
    public void dispose() {
        super.dispose();
    }

    @Override
    public void update() {
    }

    @Override
    public void reward(Player plWin) {
        if (plWin == null) {
            return;
        }
        synchronized (plWin.inventory) {
            plWin.inventory.gold = Math.min(Inventory.LIMIT_GOLD, plWin.inventory.gold + this.goldReward);
        }
        Service.gI().sendMoney(plWin);
    }

    @Override
    public void sendResult(Player plLose, TYPE_LOSE_PVP typeLose) {
        if (plLose == null || p1 == null || p2 == null) {
            return;
        }
        Player plWin = p1.equals(plLose) ? p2 : p1;
        if (typeLose == TYPE_LOSE_PVP.RUNS_AWAY) {
            Player plL = Client.gI().getPlayer(plLose.id);
            if (plL == null) {
                Service.gI().sendThongBao(plWin, "Đối thủ rời game, bạn thắng được " + Util.numberToMoney(this.goldReward) + " vàng");
            } else {
                Service.gI().sendThongBao(plWin, "Đối thủ sợ quá bỏ chạy, bạn thắng được " + Util.numberToMoney(this.goldReward) + " vàng");
            }
            Service.gI().sendThongBao(plLose, "Bạn bị xử thua vì đã bỏ chạy");
        } else if (typeLose == TYPE_LOSE_PVP.DEAD) {
            Service.gI().sendThongBao(plWin, "Đối thủ đã kiệt sức, bạn thắng được " + Util.numberToMoney(this.goldReward) + " vàng");
            Service.gI().sendThongBao(plLose, "Bạn đã thua vì đã kiệt sức");
        }
        Service.gI().sendMoney(plLose);
        if (plWin != null) {
            AchievementService.gI().checkDoneTask(plWin, ConstAchievement.TRAM_TRAN_TRAM_THANG);
        }
    }

}
