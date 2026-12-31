package server;

import data.LocalManager;
import database.PlayerDAO;
import lombok.Getter;
import map.ItemMap;
import player.Player;
import network.SessionManager;
import interfaces.ISession;
import network.MySession;
import services.Service;
import map.service.ChangeMapService;
import services.shenron.SummonDragon;
import services_func.TransactionService;
import services_dungeon.NgocRongNamecService;
import utils.Functions;
import utils.Logger;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import services.shenron.SummonDragonNamek;

/**
 *
 * @author By beardev
 * 
 */

public class Client implements Runnable {

    private static volatile Client instance;
    private static final ExecutorService LOGIN_HOOK_EXEC = Executors.newFixedThreadPool(2, r -> {
        Thread t = new Thread(r, "client-login-hooks");
        t.setDaemon(true);
        return t;
    });

    private final Map<Long, Player> players_id = new ConcurrentHashMap<>();
    private final Map<Integer, Player> players_userId = new ConcurrentHashMap<>();
    private final Map<String, Player> players_name = new ConcurrentHashMap<>();
    @Getter
    private final List<Player> players = new CopyOnWriteArrayList<>();

    private Client() {
        Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Update Client");
            t.setDaemon(true);
            return t;
        }).submit(this);
    }

    public static Client gI() {
        Client local = instance;
        if (local == null) {
            synchronized (Client.class) {
                local = instance;
                if (local == null) {
                    instance = local = new Client();
                }
            }
        }
        return local;
    }

    public void put(Player player) {
        if (player == null) {
            return;
        }
        players_id.putIfAbsent(player.id, player);
        if (player.name != null) {
            players_name.putIfAbsent(player.name, player);
        }
        MySession session = player.getSession();
        if (session != null) {
            players_userId.putIfAbsent(session.userId, player);
        }
        ((CopyOnWriteArrayList<Player>) this.players).addIfAbsent(player);
        if (!player.isBot && !player.isPet && !player.isBoss) {
            final MySession hookSession = session;
            LOGIN_HOOK_EXEC.submit(() -> {
                try {
                    if (hookSession == null || !hookSession.isConnected()) {
                        return;
                    }
                    services.ComebackBoostService.gI().onPlayerLogin(player);
                    services.CodexService.gI().loadPlayerCache(player);
                    services.NewbieMentorService.gI().ensureProgress(player);
                    int pending = database.RewardInboxDAO.countPending(hookSession.userId, player.id);
                    if (pending > 0 && hookSession.isConnected()) {
                        services.Service.gI().sendThongBao(player,
                                "Bạn có " + pending + " phần quà đang chờ trong Hộp Thư (gặp Santa -> Hoạt động & Quà mới)!");
                    }
                } catch (Exception ignored) {
                }
            });
        }

    }

    private void remove(MySession session) {
        if (session == null) {
            return;
        }
        Player pl;
        boolean shouldLogout;
        synchronized (session) {
            pl = session.player;
            session.player = null;
            shouldLogout = session.joinedGame;
            if (shouldLogout) {
                session.joinedGame = false;
            }
        }
        if (pl != null) {
            this.remove(pl);
            pl.dispose();
        }
        if (shouldLogout) {
            try {
                LocalManager.executeUpdate("update account set last_time_logout = ? where id = ?", new Timestamp(System.currentTimeMillis()), session.userId);
            } catch (Exception e) {
                Logger.logException(Client.class, e);
            }
        }
        ServerManager.gI().disconnect(session);
    }

    private void remove(Player player) {
        if (player == null) {
            return;
        }
        boolean removedFromId = this.players_id.remove(player.id, player);
        if (player.name != null) {
            this.players_name.remove(player.name, player);
        }
        MySession session = player.getSession();
        boolean removedFromUserId = false;
        if (session != null) {
            removedFromUserId = this.players_userId.remove(session.userId, player);
        }
        this.players.remove(player);
        boolean shouldDispose = false;
        synchronized (player) {
            if (!player.beforeDispose) {
                player.beforeDispose = true;
                shouldDispose = true;
            }
        }
        if (!shouldDispose) {
            return;
        }
        try {
            if (!player.isBot && !player.isPet && !player.isBoss) {
                if (removedFromId) {
                    services.CodexService.gI().evictPlayerCache(player.id);
                    services.AscensionService.gI().evictCache(player.id);
                    services.DivineAscensionService.gI().evictCache(player.id);
                    services.PetEvolutionService.gI().evictCache(player.id);
                    services.NewbieMentorService.onPlayerLogout(player.id);
                }
                if (removedFromUserId && session != null) {
                    services.ComebackBoostService.gI().evictCache(session.userId);
                }
            }
        } catch (Exception ignored) {
        }
        if (player.zone != null && player.zone.map != null) {
            player.mapIdBeforeLogout = player.zone.map.mapId;
        }
        int nrnm = player.idNRNM;
        if (nrnm != -1 && player.zone != null) {
            String[] pNrNamec = NgocRongNamecService.gI().pNrNamec;
            int[] idpNrNamec = NgocRongNamecService.gI().idpNrNamec;
            int nrnmIdx = nrnm - 353;
            if (nrnm >= 353 && nrnmIdx < pNrNamec.length && nrnmIdx < idpNrNamec.length) {
                ItemMap itemMap = new ItemMap(player.zone, nrnm, 1, player.location.x, player.location.y, -1);
                Service.gI().dropItemMap(player.zone, itemMap);
                pNrNamec[nrnmIdx] = "";
                idpNrNamec[nrnmIdx] = -1;
            } else {
                Logger.error("Invalid idNRNM " + nrnm + " for player " + player.name + "\n");
            }
            player.idNRNM = -1;
        }
        ChangeMapService.gI().exitMap(player);
        TransactionService.gI().cancelTrade(player);
        if (player.clan != null) {
            player.clan.removeMemberOnline(null, player);
        }
        if (SummonDragon.gI().playerSummonShenron != null
                && SummonDragon.gI().playerSummonShenron.id == player.id) {
            SummonDragon.gI().isPlayerDisconnect = true;
        }
        if (SummonDragonNamek.gI().playerSummonShenron != null
                && SummonDragonNamek.gI().playerSummonShenron.id == player.id) {
            SummonDragonNamek.gI().isPlayerDisconnect = true;
        }
        if (player.shenronEvent != null) {
            player.shenronEvent.isPlayerDisconnect = true;
        }
        if (player.mobMe != null) {
            player.mobMe.mobMeDie();
        }
        if (player.pet != null) {
            if (player.pet.mobMe != null) {
                player.pet.mobMe.mobMeDie();
            }
            ChangeMapService.gI().exitMap(player.pet);
        }
        PlayerDAO.updatePlayer(player);
    }

    public void kickSession(MySession session) {
        if (session != null) {
            this.remove(session);
            session.disconnect();
        }
    }

    public Player getPlayer(long playerId) {
        return this.players_id.get(playerId);
    }

    public Player getPlayerByUser(int userId) {
        return this.players_userId.get(userId);
    }

    public Player getPlayer(String name) {
        return this.players_name.get(name);
    }

    public void close() {
        List<Player> snapshot = new ArrayList<>(players);
        Logger.log(Logger.YELLOW, "BEGIN KICK OUT SESSION " + snapshot.size() + "\n");
        for (Player pl : snapshot) {
            if (pl == null) {
                continue;
            }
            MySession session = pl.getSession();
            boolean sessionOwnsPlayer = session != null && session.player == pl;
            if (session != null) {
                this.kickSession(session);
            }
            if (!sessionOwnsPlayer) {
                this.remove(pl);
                pl.dispose();
            }
        }
        players.clear();
        Logger.success("SUCCESSFUL\n");
    }

    private void update() {
        List<ISession> sessions = SessionManager.gI().getSessions();
        for (ISession s : sessions) {
            MySession session = (MySession) s;
            if (session == null) {
                sessions.remove(s);
                continue;
            }
            if (session.timeWait > 0) {
                session.timeWait--;
                if (session.timeWait == 0) {
                    kickSession(session);
                }
            }
        }
    }

    public Player getPlayerByID(int playerId) {
        return this.players_id.get((long) playerId);
    }

    @Override
    public void run() {
        while (ServerManager.isRunning) {
            long st = System.currentTimeMillis();
            try {
                update();
            } catch (Exception e) {
                e.printStackTrace();
            }
            Functions.sleep(Math.max(1000 - (System.currentTimeMillis() - st), 10));
        }
    }

}
