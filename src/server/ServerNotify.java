package server;

import player.Player;
import network.Message;
import services.Service;
import utils.Util;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import utils.Functions;

/**
 *
 * @author By beardev
 * 
 */

public class ServerNotify extends Thread {

    private byte[] gk = new byte[]{67, 104, -61, -96, 111, 32, 109, -31, -69, -85,
        110, 103, 32, 98, -31, -70, -95, 110, 32, -60, -111, -61, -93, 32, 116, -31,
        -69, -101, 105, 32, 118, -31, -69, -101, 105, 32, 109, -61, -95, 121, 32,
        99, 104, -31, -69, -89, 32, 71, 105, 114, 108, 107, 117, 110, 55, 53, 46,
        32, 67, 104, -61, -70, 99, 32, 99, -61, -95, 99, 32, 98, -31, -70, -95,
        110, 32, 99, 104, -58, -95, 105, 32, 103, 97, 109, 101, 32, 118, 117,
        105, 32, 118, -31, -70, -69, 46, 46};
    private long lastTimeGK;

    private final Queue<String> notifies;

    private static ServerNotify i;

    private ServerNotify() {
        this.notifies = new ConcurrentLinkedQueue<>();
        this.start();
    }

    public static ServerNotify gI() {
        if (i == null) {
            i = new ServerNotify();
        }
        return i;
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning) {
            try {
                String notifyText;
                while ((notifyText = notifies.poll()) != null) {
                    ThongBao(notifyText);
                }
                if (Util.canDoWithTime(this.lastTimeGK, 500000)) {
                    String periodic = Manager.PERIODIC_NOTIFY_TEXT;
                    if (Manager.PERIODIC_NOTIFY_ENABLED && periodic != null && !periodic.trim().isEmpty()) {
                        ThongBao(periodic.trim());
                    }
                    this.lastTimeGK = System.currentTimeMillis();
                }
            } catch (Exception ignored) {

            }
            try {
                Thread.sleep(1000);
            } catch (InterruptedException ignored) {
            }
        }
    }

    private void ThongBao(String text) {
        Message msg = null;
        try {
            msg = new Message(93);
            msg.writer().writeUTF(Service.sanitizeClientText(text));
            Service.gI().sendMessAllPlayer(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void notify(String text) {
        this.notifies.add(text);
    }

     public void sendNotifyTab(Player player) {
        Message msg = null;
        try {
            List<String> notifyRef = Manager.NOTIFY;
            List<String> snapshot = notifyRef != null ? new ArrayList<>(notifyRef) : new ArrayList<>();
            msg = new Message(50);
            msg.writer().writeByte(10);
            for (int i = 0; i < snapshot.size(); i++) {
                String entry = snapshot.get(i);
                if (entry == null) {
                    continue;
                }
                String[] arr = entry.split("<>", 2);
                if (arr.length < 2) {
                    continue;
                }
                msg.writer().writeShort(i);
                msg.writer().writeUTF(Service.sanitizeClientText(arr[0]));
                msg.writer().writeUTF(Service.sanitizeClientText(arr[1]));
            }
            player.sendMessage(msg);
        } catch (Exception ignored) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }
}
