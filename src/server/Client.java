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
import java.util.concurrent.Executors;
import services.shenron.SummonDragonNamek;

/**
 *
 * @author By beardev
 * 
 */

public class Client implements Runnable {

    private static Client instance;

    private final Map<Long, Player> players_id = new ConcurrentHashMap<>();
    private final Map<Integer, Player> players_userId = new ConcurrentHashMap<>();
    private final Map<String, Player> players_name = new ConcurrentHashMap<>();
    @Getter
    private final List<Player> players = new CopyOnWriteArrayList<>();

    private Client() {
        Executors.newSingleThreadExecutor().submit(this, "Update Client");
    }

    public static Client gI() {
        if (instance == null) {
            instance = new Client();
        }
        return instance;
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
        try {
            if (!player.isBot && !player.isPet && !player.isBoss) {
                services.ComebackBoostService.gI().onPlayerLogin(player);
                services.CodexService.gI().loadPlayerCache(player);
                services.NewbieMentorService.gI().ensureProgress(player);
                if (session != null) {
                    int pending = database.RewardInboxDAO.countPending(session.userId, player.id);
                    if (pending > 0) {
                        services.Service.gI().sendThongBao(player,
                                "Bạn có " + pending + " phần quà đang chờ trong Hộp Thư (gặp Santa -> Hoạt động & Quà mới)!");
                    }
                }
            }
        } catch (Exception ignored) {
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
        this.players_id.remove(player.id);
        if (player.name != null) {
            this.players_name.remove(player.name);
        }
        MySession session = player.getSession();
        if (session != null) {
            this.players_userId.remove(session.userId);
        }
        this.players.remove(player);
        try {
            if (!player.isBot && !player.isPet && !player.isBoss) {
                services.CodexService.gI().evictPlayerCache(player.id);
                services.AscensionService.gI().evictCache(player.id);
                services.PetEvolutionService.gI().evictCache(player.id);
                services.NewbieMentorService.onPlayerLogout(player.id);
                if (session != null) {
                    services.ComebackBoostService.gI().evictCache(session.userId);
                }
            }
        } catch (Exception ignored) {
        }
        if (!player.beforeDispose) {
            player.beforeDispose = true;
            if (player.zone != null && player.zone.map != null) {
                player.mapIdBeforeLogout = player.zone.map.mapId;
            }
            if (player.idNRNM != -1 && player.zone != null) {
                ItemMap itemMap = new ItemMap(player.zone, player.idNRNM, 1, player.location.x, player.location.y, -1);
                Service.gI().dropItemMap(player.zone, itemMap);
                NgocRongNamecService.gI().pNrNamec[player.idNRNM - 353] = "";
                NgocRongNamecService.gI().idpNrNamec[player.idNRNM - 353] = -1;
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
        Logger.log(Logger.YELLOW, "BEGIN KICK OUT SESSION " + players.size() + "\n");
        List<Player> snapshot = new ArrayList<>(players);
        players.clear();
        for (Player pl : snapshot) {
            if (pl != null && pl.getSession() != null) {
                this.kickSession(pl.getSession());
            }
        }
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
        for (Player player : players) {
            if (player != null && player.id == playerId) {
                return player;
            }
        }
        return null;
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
