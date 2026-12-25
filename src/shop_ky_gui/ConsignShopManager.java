package shop_ky_gui;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import data.LocalManager;
import org.json.simple.JSONValue;

/**
 *
 * @author By beardev
 * 
 */

public class ConsignShopManager {

    private static ConsignShopManager instance;

    public static ConsignShopManager gI() {
        if (instance == null) {
            instance = new ConsignShopManager();
        }
        return instance;
    }

    public long lastTimeUpdate;

    public String[] tabName = {"Áo Quần", "Găng Tay", "Phụ Kiện", "Linh tinh", ""};

    public final List<ConsignItem> listItem = Collections.synchronizedList(new ArrayList<>());

    public void save() {
        List<ConsignItem> snapshot;
        synchronized (this.listItem) {
            snapshot = new ArrayList<>(this.listItem);
        }
        final String insertSql = "INSERT INTO `shop_ky_gui` "
                + "(`id`,`player_id`,`tab`,`item_id`,`gold`,`gem`,`quantity`,`itemOption`,`isUpTop`,`isBuy`) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection con = LocalManager.getConnection()) {
            boolean oldAuto = con.getAutoCommit();
            con.setAutoCommit(false);
            try (Statement del = con.createStatement();
                 PreparedStatement ps = con.prepareStatement(insertSql)) {
                del.executeUpdate("DELETE FROM `shop_ky_gui`");
                for (ConsignItem it : snapshot) {
                    if (it == null) {
                        continue;
                    }
                    String optJson = JSONValue.toJSONString(it.options);
                    if (optJson == null || "null".equals(optJson)) {
                        optJson = "[]";
                    }
                    ps.setInt(1, it.id);
                    ps.setInt(2, it.player_sell);
                    ps.setInt(3, it.tab);
                    ps.setShort(4, it.itemId);
                    ps.setInt(5, it.goldSell);
                    ps.setInt(6, it.gemSell);
                    ps.setInt(7, it.quantity);
                    ps.setString(8, optJson);
                    ps.setInt(9, it.isUpTop);
                    ps.setInt(10, it.isBuy ? 1 : 0);
                    ps.addBatch();
                }
                ps.executeBatch();
                con.commit();
            } catch (Exception ex) {
                try {
                    con.rollback();
                } catch (Exception ignored) {
                }
                throw ex;
            } finally {
                try {
                    con.setAutoCommit(oldAuto);
                } catch (Exception ignored) {
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

