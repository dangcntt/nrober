package npc;

import map.service.ChangeMapService;
import services.PetService;
import player.Player;
import utils.Util;
import network.Message;
import services.Service;
import utils.Logger;

public class MabuEgg {

    private static final long DEFAULT_TIME_DONE = 864000000L;

    private Player player;
    public long lastTimeCreate;
    public long timeDone;

    private final short id = 50;

    public MabuEgg(Player player, long lastTimeCreate, long timeDone) {
        this.player = player;
        this.lastTimeCreate = lastTimeCreate;
        this.timeDone = timeDone;
    }

    public static void createMabuEgg(Player player) {
        player.mabuEgg = new MabuEgg(player, System.currentTimeMillis(), DEFAULT_TIME_DONE);
    }

    public void sendMabuEgg() {
        Message msg = null;
        try {
            msg = new Message(-122);
            msg.writer().writeShort(this.id);
            msg.writer().writeByte(1);
            msg.writer().writeShort(4664);
            msg.writer().writeByte(0);
            msg.writer().writeInt(this.getSecondDone());
            this.player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(MabuEgg.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public int getSecondDone() {
        int seconds = (int) ((lastTimeCreate + timeDone - System.currentTimeMillis()) / 1000);
        return seconds > 0 ? seconds : 0;
    }

    public void openEgg(int gender) {
        Player pl;
        synchronized (this) {
            pl = this.player;
            if (pl == null || pl.mabuEgg != this) {
                return;
            }
            if (getSecondDone() != 0) {
                Service.gI().sendThongBao(pl, "Trứng Mabư chưa nở, vui lòng đợi thêm.");
                return;
            }
            if (pl.pet == null) {
                Service.gI().sendThongBao(pl, "Yêu cầu phải có đệ tử");
                return;
            }
            try {
                destroyEgg();
                if (pl.pet == null) {
                    PetService.gI().createMabuPet(pl, gender);
                } else {
                    PetService.gI().changeMabuPet(pl, gender);
                }
                ChangeMapService.gI().changeMapInYard(pl, pl.gender * 7, -1, Util.nextInt(300, 500));
                pl.mabuEgg = null;
            } catch (Exception e) {
                Logger.logException(MabuEgg.class, e);
            }
        }
    }

    public void destroyEgg() {
        Player pl = this.player;
        if (pl == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-117);
            msg.writer().writeByte(101);
            pl.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
        pl.mabuEgg = null;
    }

    public void subTimeDone(int d, int h, int m, int s) {
        this.timeDone -= (d * 86_400_000L) + (h * 3_600_000L) + (m * 60_000L) + (s * 1_000L);
        this.sendMabuEgg();
    }

    public void dispose() {
        this.player = null;
    }
}
