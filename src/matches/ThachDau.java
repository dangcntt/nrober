package matches;
import consts.ConstAchievement;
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
        super(TYPE_PVP.THACH_DAU, p1, p2);
        this.goldThachDau = Math.max(0, goldThachDau);
        this.goldReward = ((long) this.goldThachDau * 2L * 90L) / 100L;
    }

    @Override
    public void start() {
        if (this.p1.inventory.gold < this.goldThachDau || this.p2.inventory.gold < this.goldThachDau) {
            Service.gI().sendThongBao(this.p1, "Một trong hai bên không đủ vàng thách đấu");
            Service.gI().sendThongBao(this.p2, "Một trong hai bên không đủ vàng thách đấu");
            this.dispose();
            return;
        }
        this.p1.inventory.gold -= this.goldThachDau;
        this.p2.inventory.gold -= this.goldThachDau;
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
        plWin.inventory.gold = Math.min(Inventory.LIMIT_GOLD, plWin.inventory.gold + this.goldReward);
        Service.gI().sendMoney(plWin);
    }

    @Override
    public void sendResult(Player plLose, TYPE_LOSE_PVP typeLose) {
        if (typeLose == TYPE_LOSE_PVP.RUNS_AWAY) {
            Player plL = Client.gI().getPlayer(plLose.id);
            Player plWin = p1.equals(plLose) ? p2 : p1;
            if (plL == null) {
                Service.gI().sendThongBao(plWin, "Đối thủ rời game, bạn thắng được " + Util.numberToMoney(this.goldReward) + " vàng");
            } else {
                Service.gI().sendThongBao(plWin, "Đối thủ sợ quá bỏ chạy, bạn thắng được " + Util.numberToMoney(this.goldReward) + " vàng");
            }
            Service.gI().sendThongBao(plLose, "Bạn bị xử thua vì đã bỏ chạy");
        } else if (typeLose == TYPE_LOSE_PVP.DEAD) {
            Player plWin = p1.equals(plLose) ? p2 : p1;
            Service.gI().sendThongBao(plWin, "Đối thủ đã kiệt sức, bạn thắng được " + Util.numberToMoney(this.goldReward) + " vàng");
            Service.gI().sendThongBao(plLose, "Bạn đã thua vì đã kiệt sức");
        }
        Service.gI().sendMoney(plLose);
        if (!p1.equals(plLose)) {
            AchievementService.gI().checkDoneTask(p1, ConstAchievement.TRAM_TRAN_TRAM_THANG);
        }
    }

}
