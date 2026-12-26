package shop_ky_gui;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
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

    private final Object saveLock = new Object();
    private final AtomicLong saveVersion = new AtomicLong(0L);
    private long lastSavedVersion = 0L;

    private static final class SavedRow {
        final int id;
        final int playerSell;
        final int tab;
        final short itemId;
        final int goldSell;
        final int gemSell;
        final int quantity;
        final String optJson;
        final int isUpTop;
        final int isBuy;

        SavedRow(ConsignItem it) {
            this.id = it.id;
            this.playerSell = it.player_sell;
            this.tab = it.tab;
            this.itemId = it.itemId;
            this.goldSell = it.goldSell;
            this.gemSell = it.gemSell;
            this.quantity = it.quantity;
            String json = JSONValue.toJSONString(it.options);
            this.optJson = (json == null || "null".equals(json)) ? "[]" : json;
            this.isUpTop = it.isUpTop;
            this.isBuy = it.isBuy ? 1 : 0;
        }
    }

    public void save() {
        final List<SavedRow> snapshot;
        final long snapshotVersion;
        synchronized (this) {
            synchronized (this.listItem) {
                snapshot = new ArrayList<>(this.listItem.size());
                for (ConsignItem it : this.listItem) {
                    if (it != null) {
                        snapshot.add(new SavedRow(it));
                    }
                }
            }
            snapshotVersion = this.saveVersion.incrementAndGet();
        }
        final String insertSql = "INSERT INTO `shop_ky_gui` "
                + "(`id`,`player_id`,`tab`,`item_id`,`gold`,`gem`,`quantity`,`itemOption`,`isUpTop`,`isBuy`) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?)";
        synchronized (this.saveLock) {
            if (snapshotVersion <= this.lastSavedVersion) {
                return;
            }
            try (Connection con = LocalManager.getConnection()) {
                boolean oldAuto = con.getAutoCommit();
                con.setAutoCommit(false);
                try (Statement del = con.createStatement();
                     PreparedStatement ps = con.prepareStatement(insertSql)) {
                    del.executeUpdate("DELETE FROM `shop_ky_gui`");
                    for (SavedRow row : snapshot) {
                        ps.setInt(1, row.id);
                        ps.setInt(2, row.playerSell);
                        ps.setInt(3, row.tab);
                        ps.setShort(4, row.itemId);
                        ps.setInt(5, row.goldSell);
                        ps.setInt(6, row.gemSell);
                        ps.setInt(7, row.quantity);
                        ps.setString(8, row.optJson);
                        ps.setInt(9, row.isUpTop);
                        ps.setInt(10, row.isBuy);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                    con.commit();
                    this.lastSavedVersion = snapshotVersion;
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
}

