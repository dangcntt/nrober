package services_func;
import data.LocalManager;
import database.PlayerDAO;
import player.Player;
import network.Message;
import server.Client;
import server.Maintenance;
import services.Service;
import utils.Functions;
import utils.Logger;
import utils.TimeUtil;
import utils.Util;
import java.sql.Connection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import Bot.Bot;
import server.ServerManager;

/**
 *
 * @author By beardev
 * 
 */

public class TransactionService implements Runnable {

    private static final int TIME_DELAY_TRADE = 10000;

    static final Map<Player, Trade> PLAYER_TRADE = new ConcurrentHashMap<>();

    private static final byte SEND_INVITE_TRADE = 0;
    private static final byte ACCEPT_TRADE = 1;
    private static final byte ADD_ITEM_TRADE = 2;
    private static final byte CANCEL_TRADE = 3;
    private static final byte LOCK_TRADE = 5;
    private static final byte ACCEPT = 7;

    private static volatile TransactionService i;

    private TransactionService() {
    }

    public static TransactionService gI() {
        TransactionService local = i;
        if (local == null) {
            synchronized (TransactionService.class) {
                local = i;
                if (local == null) {
                    local = new TransactionService();
                    i = local;
                    Executors.newSingleThreadExecutor(r -> {
                        Thread t = new Thread(r, "TransactionService-Update");
                        t.setDaemon(true);
                        return t;
                    }).submit(local);
                }
            }
        }
        return local;
    }

    public void controller(Player pl, Message msg) {
        try {
            byte action = msg.reader().readByte();
            int playerId = -1;
            Player plMap = null;
            Trade trade = PLAYER_TRADE.get(pl);
            if (pl.baovetaikhoan) {
                Service.gI().sendThongBao(pl, "Chức năng bảo vệ đã được bật. Bạn vui lòng kiểm tra lại");
                return;
            }
            if (action == SEND_INVITE_TRADE && pl.idMark != null) {
                pl.idMark.setTransactionWP(false);
                pl.idMark.setTransactionWVP(false);
            }
            switch (action) {
                case SEND_INVITE_TRADE:
                case ACCEPT_TRADE:
                    if (pl.getSession() == null || !pl.getSession().actived) {
                        Service.gI().sendThongBao(pl,
                                "Truy Cập: " + ServerManager.DOMAIN + "\n Để Mở Thành Viên");
                        return;
                    }
                    if (pl.zone == null || pl.idMark == null) {
                        return;
                    }
                    playerId = msg.reader().readInt();
                    if (playerId == pl.id) {
                        Service.gI().sendThongBao(pl, "Không thể giao dịch với chính mình");
                        return;
                    }
                    plMap = pl.zone.getPlayerInMap(playerId);
                    if (plMap != null && plMap.isPl() && plMap.id != pl.id && plMap != pl) {
                        if (plMap.tradeWVP || plMap.idMark == null) {
                            return;
                        }
                        if (plMap.baovetaikhoan) {
                            Service.gI().sendThongBao(pl, "Đối phương đang bật chức năng bảo vệ tài khoản");
                            return;
                        }
                        if (!plMap.isBot && (plMap.getSession() == null || !plMap.getSession().actived)) {
                            Service.gI().sendThongBao(pl, "Đối phương chưa kích hoạt tài khoản");
                            return;
                        }
                        trade = PLAYER_TRADE.get(pl);
                        if (trade == null) {
                            trade = PLAYER_TRADE.get(plMap);
                        }
                        if (trade == null) {
                            if (action == SEND_INVITE_TRADE) {
                                if (Util.canDoWithTime(pl.idMark.getLastTimeTrade(), TIME_DELAY_TRADE)
                                        && Util.canDoWithTime(plMap.idMark.getLastTimeTrade(), TIME_DELAY_TRADE)) {
                                    if (kickIfLoggedOut(pl, plMap)) {
                                        break;
                                    }
                                    pl.idMark.setLastTimeTrade(System.currentTimeMillis());
                                    pl.idMark.setPlayerTradeId((int) plMap.id);
                                    sendInviteTrade(pl, plMap);
                                } else {
                                    Service.gI().sendThongBao(pl, "Thử lại sau "
                                            + TimeUtil.getTimeLeft(Math.max(pl.idMark.getLastTimeTrade(), plMap.idMark.getLastTimeTrade()), TIME_DELAY_TRADE / 1000));
                                }
                            } else {
                                if (plMap.idMark.getPlayerTradeId() == pl.id) {
                                    if (kickIfLoggedOut(pl, plMap)) {
                                        break;
                                    }
                                    trade = new Trade(pl, plMap, false);
                                    if (trade.register()) {
                                        trade.openTabTrade();
                                    } else {
                                        trade = null;
                                        Service.gI().sendThongBao(pl, "Không thể thực hiện");
                                    }
                                }
                            }

                        } else {
                            Service.gI().sendThongBao(pl, "Không thể thực hiện");
                        }
                    }
                    break;
                case ADD_ITEM_TRADE:
                    if (trade != null) {
                        byte index = msg.reader().readByte();
                        int quantity = msg.reader().readInt();
                        if (quantity < 0) {
                            Service.gI().sendThongBao(pl, "Không thể thực hiện");
                            trade.cancelTrade();
                            break;
                        }
                        if (index != -1 && quantity == 0) {//do
                            quantity = 1;
                        }
                        if (index != -1 && quantity > Trade.QUANLITY_MAX) {
                            Service.gI().sendThongBao(pl, "Đã quá giới hạn giao dịch...");
                            trade.cancelTrade();
                            break;
                        }
                        trade.addItemTrade(pl, index, quantity);
                    }
                    break;
                case CANCEL_TRADE:
                    if (trade != null) {
                        trade.cancelTrade();
                    }
                    break;
                case LOCK_TRADE:
                    if (Maintenance.isRunning) {
                        if (trade != null) {
                            trade.cancelTrade();
                        }
                        break;
                    }
                    if (trade != null) {
                        trade.lockTran(pl);
                    }
                    break;
                case ACCEPT:
                    if (Maintenance.isRunning) {
                        if (trade != null) {
                            trade.cancelTrade();
                        }
                        break;
                    }
                    if (trade != null) {
                        byte acceptState;
                        synchronized (trade) {
                            trade.acceptTrade(pl);
                            acceptState = trade.accept;
                            if (acceptState == 2) {
                                if (!trade.isFinished()) {
                                    trade.cancelTrade();
                                } else {
                                    trade.dispose();
                                }
                            }
                        }
                        if (acceptState == 1) {
                            Service.gI().sendThongBao(pl, "Xin chờ đối phương đồng ý");
                        }
                    }
                    break;
            }
        } catch (Exception e) {
            Logger.logException(this.getClass(), e);
        }
    }

    private boolean kickIfLoggedOut(Player pl, Player plMap) {
        boolean checkLogout1 = false;
        boolean checkLogout2 = false;
        try (Connection con = LocalManager.getConnection()) {
            checkLogout1 = PlayerDAO.checkLogout(con, pl);
            if (!plMap.isBot) {
                checkLogout2 = PlayerDAO.checkLogout(con, plMap);
            }
        } catch (Exception e) {
        }
        if (checkLogout1 && pl.getSession() != null) {
            Client.gI().kickSession(pl.getSession());
            return true;
        }
        if (checkLogout2 && plMap.getSession() != null) {
            Client.gI().kickSession(plMap.getSession());
            return true;
        }
        return checkLogout1 || checkLogout2;
    }

    /**
     * Mời giao dịch
     */
    private void sendInviteTrade(Player plInvite, Player plReceive) {
        if(plReceive.isBot && plReceive instanceof Bot && ((Bot) plReceive).shop != null){
              ((Bot) plReceive).shop.activeTraDe(plInvite);
        }
        Message msg = null;
        try {
            msg = new Message(-86);
            msg.writer().writeByte(0);
            msg.writer().writeInt((int) plInvite.id);
            plReceive.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
                msg = null;
            }
        }
    }

    /**
     * Hủy giao dịch
     *
     * @param player
     */
    public void cancelTrade(Player player) {
        Trade trade = PLAYER_TRADE.get(player);
        if (trade != null) {
            trade.cancelTrade();
        }
    }

    public boolean check(Player player) {
        return PLAYER_TRADE.get(player) != null;
    }

    @Override
    public void run() {
        while (!Maintenance.isRunning) {
            try {
                long st = System.currentTimeMillis();
                Set<Map.Entry<Player, Trade>> entrySet = PLAYER_TRADE.entrySet();
                for (Map.Entry<Player, Trade> entry : entrySet) {
                    Trade activeTrade = entry.getValue();
                    if (activeTrade != null) {
                        activeTrade.update();
                    }
                }
                Functions.sleep(Math.max(300 - (System.currentTimeMillis() - st), 10));
            } catch (Exception e) {
            }
        }
    }
}
