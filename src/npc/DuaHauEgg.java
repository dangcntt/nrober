package npc;

import item.Item;
import network.Message;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import utils.Logger;

public class DuaHauEgg {

    private static final long TIME_DONE = 86400000L;
    private Player player;
    public long lastTimeCreate;
    public long timeDone;
    private final short id = 51;
    boolean isPlanted = false;
    public long timeStart;

    public DuaHauEgg(Player player, long lastTimeCreate, long timeDone) {
        this.player = player;
        this.lastTimeCreate = lastTimeCreate;
        this.timeDone = timeDone;
    }

    public static void createDuaHauEgg(Player player) {
        player.DuaHauEgg = new DuaHauEgg(player, System.currentTimeMillis(), TIME_DONE);
    }

    public void sendDuaHauEgg() {
        Message msg;
        try {
            msg = new Message(-122);
            msg.writer().writeShort(this.id);
            msg.writer().writeByte(1);

            short iconId;
            int secondsLeft = getSecondDone();

            if (secondsLeft <= 6 * 60 * 60) {
                iconId = 4672;
            } else if (secondsLeft <= 12 * 60 * 60) {
                iconId = 4671;
            } else if (secondsLeft <= 18 * 60 * 60) {
                iconId = 4670;
            } else {
                iconId = 4669;
            }

            msg.writer().writeShort(iconId);
            msg.writer().writeByte(0);
            msg.writer().writeInt(secondsLeft);
            Service.gI().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
            Logger.logException(DuaHauEgg.class, e);
        }
    }

    public int getSecondDone() {
        int seconds = (int) ((lastTimeCreate + timeDone - System.currentTimeMillis()) / 1000);
        return seconds > 0 ? seconds : 0;
    }

    public void openEgg() {
        try {
            if (this.player == null || this.player.inventory == null) {
                return;
            }
            boolean added = false;
            boolean ready = false;
            synchronized (this.player.inventory) {
                if (getSecondDone() == 0) {
                    ready = true;
                    Item dua = ItemService.gI().createNewItem((short) 569);
                    if (InventoryService.gI().addItemBag(player, dua)) {
                        this.lastTimeCreate = System.currentTimeMillis();
                        this.timeDone = TIME_DONE;
                        added = true;
                    }
                }
            }
            if (!ready) {
                Service.gI().sendThongBao(player, "Dưa hấu chưa chín, vui lòng đợi thêm.");
            } else if (!added) {
                Service.gI().sendThongBao(player, "Hành trang không đủ ô trống để thu hoạch dưa hấu.");
            } else {
                InventoryService.gI().sendItemBags(player);
                Service.gI().sendThongBao(player, "Bạn đã thu hoạch dưa hấu thành công!");
                this.sendDuaHauEgg();
            }
        } catch (Exception e) {
            Logger.logException(DuaHauEgg.class, e);
        }
    }

    public void subTimeDone(int d, int h, int m, int s) {
        this.timeDone -= (d * 86_400_000L) + (h * 3_600_000L) + (m * 60_000L) + (s * 1_000L);
        this.sendDuaHauEgg();
    }

    public void dispose() {
        this.player = null;
    }

    public void plant() {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }
}
