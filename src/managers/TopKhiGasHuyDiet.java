package managers;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import lombok.Getter;
import data.LocalManager;
import item.Item;
import player.Player;
import services.ItemService;
import org.json.simple.JSONArray;
import org.json.simple.JSONValue;

/**
 *
 * @author By beardev
 */
public class TopKhiGasHuyDiet {

    @Getter
    private volatile List<Player> list = new ArrayList<>();
    private static final TopKhiGasHuyDiet INSTANCE = new TopKhiGasHuyDiet();

    public static TopKhiGasHuyDiet getInstance() {
        return INSTANCE;
    }
    private long timeLoad;

    public synchronized void load() {
        long now = System.currentTimeMillis();
        if (now - timeLoad < 5000) {
            return;
        }
        timeLoad = now;

        List<Player> newList = new ArrayList<>();
        try (Connection con = LocalManager.getConnection(); PreparedStatement ps = con.prepareStatement(
                "SELECT *, "
                + "SUBSTRING_INDEX(SUBSTRING_INDEX(thanhTichKhiGas, ',', 1), '[', -1) AS so1, "
                + "CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(thanhTichKhiGas, ',', 2), ',', -1) AS SIGNED) AS so2, "
                + "CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(thanhTichKhiGas, ',', 3), ',', -1) AS SIGNED) AS so3, "
                + "CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(thanhTichKhiGas, ',', 4), ',', -1) AS SIGNED) AS so4 "
                + "FROM player "
                + "WHERE CAST(SUBSTRING_INDEX(SUBSTRING_INDEX(SUBSTRING_INDEX(thanhTichKhiGas, ',', 2), ',', -1), ']', 1) AS SIGNED) > 0 "
                + "ORDER BY so2 DESC, so3 ASC LIMIT 100")) {

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Player player = extractPlayerFromResultSet(rs);
                    newList.add(player);
                }
            }
            this.list = newList;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Player extractPlayerFromResultSet(ResultSet rs) throws SQLException {
        Player player = new Player();

        player.id = rs.getInt("id");
        player.name = rs.getString("name");
        player.head = rs.getShort("head");
        player.gender = rs.getByte("gender");

        player.nameClan = rs.getString("so1");
        player.levelKhiGasDone = rs.getInt("so2");
        player.timeKhiGasDone = rs.getLong("so3");

        player.lastTimeUpdateTopKhiGas = (System.currentTimeMillis() - rs.getLong("so4")) / 1000;

        extractDataPoint(rs.getString("data_point"), player);
        extractItemsBody(rs.getString("items_body"), player);

        return player;
    }

    private void extractDataPoint(String dataPoint, Player player) {
        if (dataPoint == null || dataPoint.isEmpty()) {
            return;
        }
        Object parsed = JSONValue.parse(dataPoint);
        if (parsed instanceof JSONArray dataArray) {
            if (dataArray.size() > 11 && dataArray.get(11) != null) {
                try {
                    player.nPoint.power = Long.parseLong(String.valueOf(dataArray.get(11)));
                } catch (NumberFormatException ignored) {
                }
            }
            dataArray.clear();
        }
    }

    private void extractItemsBody(String itemsBody, Player player) {
        JSONValue jv = new JSONValue();
        Object parsedData = jv.parse(itemsBody);

        if (parsedData instanceof JSONArray) {
            JSONArray dataArray = (JSONArray) parsedData;

            for (Object itemDataObject : dataArray) {
                if (itemDataObject instanceof String) {
                    Item item = createItemFromDataObject((String) itemDataObject);
                    player.inventory.itemsBody.add(item);
                } else {
                }
            }

            dataArray.clear();
        } else {
        }
    }

    private Item createItemFromDataObject(Object itemData) {
        JSONValue jv = new JSONValue();

        try {
            if (itemData instanceof String str) {
                Object parsed = jv.parse(str);
                if (!(parsed instanceof JSONArray)) {
                    return ItemService.gI().createItemNull();
                }
                itemData = parsed;
            }

            if (!(itemData instanceof JSONArray)) {
                return ItemService.gI().createItemNull();
            }

            JSONArray dataItem = (JSONArray) itemData;
            short tempId = Short.parseShort(String.valueOf(dataItem.get(0)));

            if (tempId == -1) {
                return ItemService.gI().createItemNull();
            }

            int quantity = Integer.parseInt(String.valueOf(dataItem.get(1)));
            Item item = ItemService.gI().createNewItem(tempId, quantity);

            Object optionObj = dataItem.get(2);
            if (optionObj instanceof JSONArray optionsArray) {
                for (Object optObj : optionsArray) {
                    if (optObj instanceof JSONArray opt && opt.size() >= 2) {
                        int optionId = Integer.parseInt(String.valueOf(opt.get(0)));
                        int param = Integer.parseInt(String.valueOf(opt.get(1)));
                        item.itemOptions.add(new Item.ItemOption(optionId, param));
                    }
                }
            }

            item.createTime = Long.parseLong(String.valueOf(dataItem.get(3)));

            if (ItemService.gI().isOutOfDateTime(item)) {
                return ItemService.gI().createItemNull();
            }

            return item;
        } catch (Exception e) {
            e.printStackTrace();
            return ItemService.gI().createItemNull();
        }
    }
}
