package database;
import data.LocalManager;
import item.Item;
import player.Player;
import utils.Logger;
import utils.TimeUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class HistoryTransactionDAO {

    public static void insert(Player pl1, Player pl2,
            long goldP1, long goldP2, List<Item> itemP1, List<Item> itemP2,
            List<Item> bag1Before, List<Item> bag2Before,
            List<Item> bag1After,
            List<Item> bag2After,
            long gold1Before, long gold2Before, long gold1After, long gold2After) {

        if (pl1 == null || pl2 == null) {
            return;
        }
        String player1 = pl1.name + " (" + pl1.id + ")";
        String player2 = pl2.name + " (" + pl2.id + ")";
        StringBuilder itemPlayer1 = new StringBuilder("Gold: ").append(goldP1).append(", ");
        StringBuilder itemPlayer2 = new StringBuilder("Gold: ").append(goldP2).append(", ");
        Map<Short, Integer> doGD1Qty = new LinkedHashMap<>();
        Map<Short, String> doGD1Name = new LinkedHashMap<>();
        if (itemP1 != null) {
            for (Item item : itemP1) {
                if (item != null && item.isNotNullItem() && item.template != null) {
                    short id = item.template.id;
                    doGD1Name.putIfAbsent(id, item.template.name != null ? item.template.name : "");
                    doGD1Qty.merge(id, item.quantityGD, Integer::sum);
                }
            }
        }
        Map<Short, Integer> doGD2Qty = new LinkedHashMap<>();
        Map<Short, String> doGD2Name = new LinkedHashMap<>();
        if (itemP2 != null) {
            for (Item item : itemP2) {
                if (item != null && item.isNotNullItem() && item.template != null) {
                    short id = item.template.id;
                    doGD2Name.putIfAbsent(id, item.template.name != null ? item.template.name : "");
                    doGD2Qty.merge(id, item.quantityGD, Integer::sum);
                }
            }
        }

        for (Map.Entry<Short, Integer> entry : doGD1Qty.entrySet()) {
            itemPlayer1.append(doGD1Name.get(entry.getKey())).append(" (x").append(entry.getValue()).append("),");
        }
        for (Map.Entry<Short, Integer> entry : doGD2Qty.entrySet()) {
            itemPlayer2.append(doGD2Name.get(entry.getKey())).append(" (x").append(entry.getValue()).append("),");
        }
        StringBuilder beforeTran1 = new StringBuilder();
        StringBuilder beforeTran2 = new StringBuilder();
        if (bag1Before != null) {
            for (Item item : bag1Before) {
                if (item != null && item.isNotNullItem() && item.template != null) {
                    beforeTran1.append(item.template.name != null ? item.template.name : "").append(" (x").append(item.quantity).append("),");
                }
            }
        }
        if (bag2Before != null) {
            for (Item item : bag2Before) {
                if (item != null && item.isNotNullItem() && item.template != null) {
                    beforeTran2.append(item.template.name != null ? item.template.name : "").append(" (x").append(item.quantity).append("),");
                }
            }
        }
        StringBuilder afterTran1 = new StringBuilder();
        StringBuilder afterTran2 = new StringBuilder();
        if (bag1After != null) {
            for (Item item : bag1After) {
                if (item != null && item.isNotNullItem() && item.template != null) {
                    afterTran1.append(item.template.name != null ? item.template.name : "").append(" (x").append(item.quantity).append("),");
                }
            }
        }
        if (bag2After != null) {
            for (Item item : bag2After) {
                if (item != null && item.isNotNullItem() && item.template != null) {
                    afterTran2.append(item.template.name != null ? item.template.name : "").append(" (x").append(item.quantity).append("),");
                }
            }
        }
        try {
            LocalManager.executeUpdate("INSERT INTO history_transaction (player_1, player_2, item_player_1, item_player_2, bag_1_before_tran, bag_2_before_tran, bag_1_after_tran, bag_2_after_tran, time_tran) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", player1, player2, itemPlayer1.toString(), itemPlayer2.toString(), beforeTran1.toString(), beforeTran2.toString(), afterTran1.toString(), afterTran2.toString(), new Timestamp(System.currentTimeMillis()));
        } catch (Exception ex) {
            Logger.logException(HistoryTransactionDAO.class, ex);
        }
    }

    public static void deleteHistory() {
        String cutoff = TimeUtil.getTimeBeforeCurrent(3 * 24 * 60 * 60 * 1000, "yyyy-MM-dd");
        try (Connection con = LocalManager.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM history_transaction WHERE time_tran < ?")) {
            ps.setString(1, cutoff);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(HistoryTransactionDAO.class, e);
        }
    }

}
