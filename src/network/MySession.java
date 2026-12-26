package network;

import java.net.Socket;

import player.Player;
import server.Controller;
import data.DataGame;
import database.beardev;
import item.Item;
import java.io.IOException;
import network.Message;
import server.Client;
import server.Maintenance;
import server.Manager;
import player_system.AntiLogin;
import services.Service;
import utils.Logger;
import utils.TimeUtil;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

public class MySession extends Session {

    private static final int MAX_ANTILOGIN_ENTRIES = 4096;
    private static final long ANTILOGIN_TTL_MS = 10 * 60_000L;
    private static final Map<String, AntiLoginEntry> ANTILOGIN = new ConcurrentHashMap<>();

    private static final class AntiLoginEntry {
        final AntiLogin antiLogin = new AntiLogin();
        volatile long lastAttemptMs = System.currentTimeMillis();
    }

    private final AtomicBoolean keySent = new AtomicBoolean(false);
    private final AtomicBoolean started = new AtomicBoolean(false);
    public volatile Player player;

    public volatile byte timeWait = 100;
    public boolean sentKey;

    public static final byte[] KEYS = {0};
    public byte curR, curW;

    public String ipAddress;
    public boolean isAdmin;
    public int userId;
    public String uu;
    public String pp;

    public int typeClient;
    public byte zoomLevel;

    public long lastTimeLogout;
    public boolean joinedGame;

    public long lastTimeReadMessage;

    public boolean actived;

    public boolean check;

    public int goldBar;
    public long gold;
    public int eventPoint;
    public List<Item> itemsReward;
    public String dataReward;
    public boolean is_gift_box;
    public double bdPlayer;

    public int version;
    public int vnd;
    public int tongnap;
    public int vip;
    public int luotquay;

    public boolean finishUpdate;

    public MySession(Socket socket) {
        super(socket);
        ipAddress = socket.getInetAddress().getHostAddress();
    }

    @Override
    public void sendKey() throws Exception {
        if (this.keySent.compareAndSet(false, true)) {
            super.sendKey();
        }
        if (this.started.compareAndSet(false, true)) {
            this.startSend();
        }
    }

    public void sendSessionKey() {
        Message msg = new Message(-27);
        try {
            msg.writer().writeByte(KEYS.length);
            msg.writer().writeByte(KEYS[0]);
            for (int i = 1; i < KEYS.length; i++) {
                msg.writer().writeByte(KEYS[i] ^ KEYS[i - 1]);
            }
            this.sendMessage(msg);
            msg.cleanup();
            sentKey = true;
        } catch (IOException e) {
        }
    }

    public void login(String username, String password) {
        long now = System.currentTimeMillis();
        if (ANTILOGIN.size() >= MAX_ANTILOGIN_ENTRIES && !ANTILOGIN.containsKey(this.ipAddress)) {
            long cutoff = now - ANTILOGIN_TTL_MS;
            ANTILOGIN.entrySet().removeIf(e -> {
                AntiLoginEntry entry = e.getValue();
                return entry == null || entry.lastAttemptMs < cutoff;
            });
            if (ANTILOGIN.size() >= MAX_ANTILOGIN_ENTRIES) {
                int targetSize = (MAX_ANTILOGIN_ENTRIES * 3) / 4;
                List<Map.Entry<String, AntiLoginEntry>> snapshot = new ArrayList<>(ANTILOGIN.entrySet());
                snapshot.sort(Comparator.comparingLong(e -> e.getValue() == null ? 0L : e.getValue().lastAttemptMs));
                int toRemove = snapshot.size() - targetSize;
                for (int i = 0; i < toRemove && i < snapshot.size(); i++) {
                    Map.Entry<String, AntiLoginEntry> e = snapshot.get(i);
                    ANTILOGIN.remove(e.getKey(), e.getValue());
                }
            }
        }
        AntiLoginEntry alEntry = ANTILOGIN.computeIfAbsent(this.ipAddress, k -> new AntiLoginEntry());
        alEntry.lastAttemptMs = now;
        AntiLogin al = alEntry.antiLogin;
        if (!al.canLogin()) {
            Service.gI().sendThongBaoOK(this, al.getNotifyCannotLogin());
            return;
        }

        if (Manager.LOCAL) {
            Service.gI().sendThongBaoOK(this, "Server này chỉ để lưu dữ liệu\nVui lòng qua server khác");
            return;
        }
        if (Maintenance.isRunning) {
            Service.gI().sendThongBaoOK(this, "Server đang trong thời gian bảo trì, vui lòng quay lại sau");
            return;
        }
        if (!this.isAdmin && Client.gI().getPlayers().size() >= Manager.MAX_PLAYER) {
            Service.gI().sendThongBaoOK(this, "Máy chủ hiện đang quá tải, "
                    + "cư dân vui lòng di chuyển sang máy chủ khác.");
            return;
        }
        if (this.player == null) {
            Player pl = null;
            try {
                long st = System.currentTimeMillis();
                this.uu = username;
                this.pp = password;
                pl = beardev.login(this, al);
                if (pl != null) {
                    DataGame.sendSmallVersion(this);
                    DataGame.sendBgItemVersion(this);

                    this.timeWait = 0;
                    this.joinedGame = true;
                    pl.nPoint.calPoint();
                    pl.nPoint.setHp(pl.nPoint.hp);
                    pl.nPoint.setMp(pl.nPoint.mp);
                    if (pl.zone != null) {
                        pl.zone.addPlayer(pl);
                    }
                    if (pl.pet != null) {
                        pl.pet.nPoint.calPoint();
                        pl.pet.nPoint.setHp(pl.pet.nPoint.hp);
                        pl.pet.nPoint.setMp(pl.pet.nPoint.mp);
                    }

                    pl.setSession(this);
                    this.player = pl;
                    Client.gI().put(pl);
                    DataGame.sendVersionGame(this);
                    DataGame.sendDataItemBG(this);
                    Controller.gI().sendInfo(this);
                    Logger.warning("[" + TimeUtil.getCurrHour() + ":" + TimeUtil.getCurrMin() + "] - Player Login: " + this.player.name + ": " + (System.currentTimeMillis() - st) + " ms\n");
                    if (this.player.notify != null && !this.player.notify.equals("null") && !this.player.notify.isEmpty() && this.player.notify.length() > 0) {
                        Service.gI().sendThongBao(this.player, this.player.notify);
                        this.player.notify = null;
                    }
                }
            } catch (Exception e) {
                e.printStackTrace();
                if (pl != null) {
                    if (this.player == pl) {
                        this.player = null;
                    }
                    pl.dispose();
                }
            }
        }
    }
}
