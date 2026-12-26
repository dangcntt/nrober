package database;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import data.LocalManager;
import matches.dai_hoi_vo_thuat.SuperRank;
import matches.dai_hoi_vo_thuat.SuperRankBuilder;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import player.Inventory;
import player.Player;
import org.json.simple.parser.JSONParser;
import utils.Logger;
import utils.TimeUtil;
import utils.Util;
import data.LocalResultSet;

public class SuperRankDAO {

    public static List<SuperRankBuilder> getPlayerListInRankRange(int rank, int limit) {

        List<SuperRankBuilder> list = new ArrayList<>();
        LocalResultSet rs = null;
        try {
            rs = LocalManager.executeQuery("SELECT * FROM super_rank WHERE rank <= ? AND rank > 0 ORDER BY rank DESC LIMIT ?", Math.max(rank, 10), limit);
            while (rs.next()) {
                list.add(readData(rs));
            }
        } catch (Exception e) {
            Logger.logException(SuperRankDAO.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
                rs = null;
            }
        }
        try {
            int rand = random(rank);
            if (rand != -1) {
                rs = LocalManager.executeQuery("SELECT * FROM super_rank WHERE rank = ? LIMIT 1", rand);
                if (rs.first()) {
                    list.add(readData(rs));
                }
            }
        } catch (Exception e) {
            Logger.logException(SuperRankDAO.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
            }
        }
        Collections.reverse(list);
        return list;
    }

    public static List<SuperRankBuilder> getPlayerListInRank(int rank, int limit) {
        List<SuperRankBuilder> list = new ArrayList<>();
        LocalResultSet rs = null;
        try {
            rs = LocalManager.executeQuery("SELECT * FROM super_rank WHERE rank > 0 ORDER BY rank ASC LIMIT ?", limit);
            while (rs.next()) {
                list.add(readData(rs));
            }
        } catch (Exception e) {
            Logger.logException(SuperRankDAO.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
                rs = null;
            }
        }
        try {
            if (rank > 100) {
                rs = LocalManager.executeQuery("SELECT * FROM super_rank WHERE rank > ? AND rank < ? ORDER BY rank ASC LIMIT 4", rank - 3, rank + 2);
                while (rs.next()) {
                    list.add(readData(rs));
                }
            }
        } catch (Exception e) {
            Logger.logException(SuperRankDAO.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
            }
        }
        return list;
    }

    public static int random(int rank) {
        if (rank > 10000) {
            return Util.nextInt(6666, 10000);
        } else if (rank > 6666) {
            return Util.nextInt(3333, 6666);
        } else if (rank > 3333) {
            return Util.nextInt(1000, 3333);
        } else if (rank > 1000) {
            return Util.nextInt(666, 1000);
        } else if (rank > 666) {
            return Util.nextInt(333, 666);
        } else if (rank > 333) {
            return Util.nextInt(100, 333);
        }
        return -1;
    }

    public static SuperRankBuilder readData(LocalResultSet rs) throws Exception {

        SuperRankBuilder superRankbuilder = new SuperRankBuilder();

        if (rs != null) {
            superRankbuilder.setId(rs.getLong("player_id"));
            superRankbuilder.setName(rs.getString("name"));
            superRankbuilder.setRank(rs.getInt("rank"));
            superRankbuilder.setLastPKTime(rs.getLong("last_pk_time"));
            superRankbuilder.setLastTimeReward(rs.getLong("last_reward_time"));
            superRankbuilder.setTicket(rs.getInt("ticket"));

            StringBuilder text = new StringBuilder();
            JSONParser parser = new JSONParser();
            JSONObject info;

            try {
                info = (JSONObject) parser.parse(rs.getString("info"));
                if (info != null) {
                    superRankbuilder.setHead(safeLongToInt(info.get("head")));
                    superRankbuilder.setBody(safeLongToInt(info.get("body")));
                    superRankbuilder.setLeg(safeLongToInt(info.get("leg")));
                    text.append("HP: ").append(Util.formatNumber(safeLongToInt(info.get("hp")))).append("\n");
                    text.append("Sức đánh: ").append(Util.formatNumber(safeLongToInt(info.get("dame")))).append("\n");
                    text.append("Giáp: ").append(Util.formatNumber(safeLongToInt(info.get("def")))).append("\n");
                }
            } catch (Exception e) {
                Logger.logException(SuperRankDAO.class, e);
            }

            JSONArray historyList;

            try {
                String rawHistory = rs.getString("history");
                historyList = rawHistory != null ? (JSONArray) parser.parse(rawHistory) : null;
                if (historyList != null) {
                    text.append(rs.getInt("win")).append(":").append(rs.getInt("lose"));
                    for (Object obj : historyList) {
                        if (!(obj instanceof JSONObject)) {
                            continue;
                        }
                        JSONObject history = (JSONObject) obj;
                        Object eventObj = history.get("event");
                        Object tsObj = history.get("timestamp");
                        if (eventObj != null && tsObj instanceof Number) {
                            text.append("\n").append(String.valueOf(eventObj)).append(" ")
                                    .append(TimeUtil.getTimeLeft(((Number) tsObj).longValue()));
                        }
                    }
                } else {
                    text.append("Thắng/Thua: ").append(rs.getInt("win")).append("/").append(rs.getInt("lose"));
                }
            } catch (Exception e) {
                Logger.logException(SuperRankDAO.class, e);
            }

            superRankbuilder.setInfo(text.toString());
        }

        return superRankbuilder;
    }

    public static void updatePlayer(Player player) {
        if (player != null && player.idMark.isLoadedAllDataPlayer()) {
            try {
                JSONArray dataArray = new JSONArray();

                dataArray.add(player.inventory.gold > Inventory.LIMIT_GOLD
                        ? Inventory.LIMIT_GOLD : player.inventory.gold);
                dataArray.add(player.inventory.gem);
                dataArray.add(player.inventory.ruby);
                dataArray.add(player.inventory.coupon);
                dataArray.add(player.inventory.event);
                String inventory = dataArray.toJSONString();
                dataArray.clear();
                updateData(player);
                String query = "UPDATE player SET data_inventory = ? WHERE id = ?";
                LocalManager.executeUpdate(query, inventory, player.id);
            } catch (Exception e) {
                Logger.logException(SuperRankDAO.class, e);
            }
        }
    }

    public static void loadData(Player player) {
        LocalResultSet rs = null;
        try {
            rs = LocalManager.executeQuery("SELECT * FROM super_rank WHERE player_id = ?", player.id);
            if (rs.first()) {
                player.superRank.rank = rs.getInt("rank");
                player.superRank.lastPKTime = rs.getLong("last_pk_time");
                player.superRank.lastRewardTime = rs.getLong("last_reward_time");
                player.superRank.ticket = rs.getInt("ticket");
                player.superRank.win = rs.getInt("win");
                player.superRank.lose = rs.getInt("lose");

                JSONParser parser = new JSONParser();
                String rawHistory = rs.getString("history");
                JSONArray history = rawHistory != null ? (JSONArray) parser.parse(rawHistory) : null;
                if (history != null) {
                    for (Object doc : history) {
                        if (!(doc instanceof JSONObject)) {
                            continue;
                        }
                        JSONObject obj = (JSONObject) doc;
                        Object eventObj = obj.get("event");
                        Object tsObj = obj.get("timestamp");
                        if (eventObj != null && tsObj instanceof Number) {
                            player.superRank.history.add(String.valueOf(eventObj));
                            player.superRank.lastTime.add(((Number) tsObj).longValue());
                        }
                    }
                }
            }

            if (Util.isAfterMidnight(player.superRank.lastPKTime)) {
                if (player.superRank.ticket < 3) {
                    player.superRank.ticket++;
                }
                player.superRank.lastPKTime = System.currentTimeMillis();
            }
        } catch (Exception e) {
            Logger.logException(SuperRankDAO.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
            }
        }
    }

    public static int getRank(long playerId) {
        LocalResultSet rs = null;
        try {
            rs = LocalManager.executeQuery("SELECT rank FROM super_rank WHERE player_id = ?", playerId);
            if (rs.first()) {
                return rs.getInt("rank");
            }
        } catch (Exception e) {
            Logger.logException(SuperRankDAO.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
            }
        }
        return getCurrentHighestRank() + 1;
    }

    public static int getCurrentHighestRank() {
        LocalResultSet rs = null;
        try {
            rs = LocalManager.executeQuery("SELECT rank FROM super_rank ORDER BY rank DESC LIMIT 1");
            if (rs.first()) {
                return rs.getInt("rank");
            }
        } catch (Exception e) {
            Logger.logException(SuperRankDAO.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
            }
        }
        return 0;
    }

    public static void insertData(Player player) {
        JSONArray historyList = new JSONArray();
        for (int i = 0; i < player.superRank.history.size(); i++) {
            JSONObject history = new JSONObject();
            history.put("event", player.superRank.history.get(i));
            long ts = i < player.superRank.lastTime.size() ? player.superRank.lastTime.get(i) : player.superRank.lastPKTime;
            history.put("timestamp", ts);
            historyList.add(history);
        }
        JSONObject info = new JSONObject();
        info.put("head", player.getHead());
        info.put("body", player.getBody());
        info.put("leg", player.getLeg());
        info.put("hp", player.nPoint.hpMax);
        info.put("dame", player.nPoint.dame);
        info.put("def", player.nPoint.def);
        try {
            LocalManager.executeUpdate("INSERT INTO `super_rank` (`player_id`, `rank`, `name`, `info`, `last_pk_time`, `last_reward_time`, `ticket`, `win`, `lose`, `history`)"
                    + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    player.id,
                    player.superRank.rank,
                    player.name,
                    info.toString(),
                    player.superRank.lastPKTime,
                    player.superRank.lastRewardTime,
                    player.superRank.ticket,
                    player.superRank.win,
                    player.superRank.lose,
                    historyList.toString());
            Logger.successln(player.name + ": Data inserted successfully....");
        } catch (Exception e) {
            Logger.logException(SuperRankDAO.class, e);
        }
    }

    public static void updateData(Player player) {
        JSONArray historyList = new JSONArray();
        for (int i = 0; i < player.superRank.history.size(); i++) {
            JSONObject history = new JSONObject();
            history.put("event", player.superRank.history.get(i));
            long ts = i < player.superRank.lastTime.size() ? player.superRank.lastTime.get(i) : player.superRank.lastPKTime;
            history.put("timestamp", ts);
            historyList.add(history);
        }
        JSONObject info = new JSONObject();
        info.put("head", player.getHead());
        info.put("body", player.getBody());
        info.put("leg", player.getLeg());
        info.put("hp", player.nPoint.hpMax);
        info.put("dame", player.nPoint.dame);
        info.put("def", player.nPoint.def);
        try {
            LocalManager.executeUpdate("UPDATE `super_rank` SET `rank` = ?, `name` = ?, `info` = ?,"
                    + "last_pk_time = ?, last_reward_time = ?, `ticket` = ?, `win` = ?, `lose` = ?, `history` = ? WHERE `player_id` = ?",
                    player.superRank.rank,
                    player.name,
                    info.toString(),
                    player.superRank.lastPKTime,
                    player.superRank.lastRewardTime,
                    player.superRank.ticket,
                    player.superRank.win,
                    player.superRank.lose,
                    historyList.toString(),
                    player.id);
            Logger.successln(Logger.GREEN + player.name + ": Data update successfully....");
        } catch (Exception e) {
            Logger.logException(SuperRankDAO.class, e);
        }
    }

    private static int safeLongToInt(Object value) {
        if (!(value instanceof Number)) {
            return 0;
        }
        long val = ((Number) value).longValue();
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0L, val));
    }
}
