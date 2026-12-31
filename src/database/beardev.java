package database;

import com.google.gson.Gson;
import radar.OptionCard;
import radar.Card;
import data.LocalManager;
import consts.ConstPlayer;
import data.DataGame;
import clan.Clan;
import clan.ClanMember;
import daily_Giftcode.DailyGiftData;
import daily_Giftcode.DailyGiftService;
import item.Item;
import item.ItemTime;
import npc.MabuEgg;
import npc.MagicTree;
import player.Enemy;
import player.Friend;
import player.Fusion;
import player.Pet;
import player.Player;
import skill.Skill;
import task.TaskMain;
import server.Client;
import server.Manager;
import network.MySession;
import player_system.AntiLogin;
import services.ClanService;
import services.IntrinsicService;
import services.ItemService;
import map.service.MapService;
import services.Service;
import services.TaskService;
import utils.Logger;
import utils.SkillUtil;
import utils.TimeUtil;
import java.sql.Timestamp;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import player_system.Template.AchievementQuest;
import utils.Util;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import org.json.simple.JSONValue;
import player_badges.BadgesData;
import services.PlayerService;
import task.BadgesTask;
import task.BadgesTaskService;
import data.LocalResultSet;
import npc.DuaHauEgg;
import player.KOLProgressData;

public class beardev {

    private static void addSafeItemOption(Item item, int optId, int param, String owner) {
        if (item == null || item.itemOptions == null) {
            return;
        }
        player_system.Template.ItemOptionTemplate tpl = ItemService.gI().getItemOptionTemplate(optId);
        if (tpl == null) {
            Logger.warning("Skip unknown item optionId=" + optId + " for player=" + owner + "\n");
            return;
        }
        item.itemOptions.add(new Item.ItemOption(tpl, param));
    }

    private static void fillMissingBadgeItemOptions(Item item) {
        if (item == null || item.template == null || item.template.type != 36
                || (item.itemOptions != null && !item.itemOptions.isEmpty())) {
            return;
        }
        player_badges.BagesTemplate tpl = player_badges.BagesTemplate.fineBadgesbyIdItem(item.template.id);
        if (tpl == null && item.template.part > 0 && Manager.BAGES_TEMPLATES != null) {
            for (player_badges.BagesTemplate bt : Manager.BAGES_TEMPLATES) {
                if (bt != null && bt.idEffect == item.template.part) {
                    tpl = bt;
                    break;
                }
            }
        }
        if (tpl == null || tpl.options == null || tpl.options.isEmpty()) {
            return;
        }
        if (item.itemOptions == null) {
            item.itemOptions = new ArrayList<>();
        }
        for (Item.ItemOption io : tpl.options) {
            if (io != null && io.optionTemplate != null && io.optionTemplate.id != 93) {
                item.itemOptions.add(new Item.ItemOption(io.optionTemplate.id, io.param));
            }
        }
        item.itemOptions.add(new Item.ItemOption(30, 0));
    }

    public static Player login(MySession session, AntiLogin al) {
        Player player = null;
        LocalResultSet rs = null;
        Player plInGame;
        try {
            rs = LocalManager.executeQuery("select * from account where username = ? and password = ?", session.uu, session.pp);
            if (rs.first()) {
                session.userId = rs.getInt("account.id");
                session.isAdmin = rs.getBoolean("is_admin");
                Timestamp tsLogout = rs.getTimestamp("last_time_logout");
                session.lastTimeLogout = tsLogout != null ? tsLogout.getTime() : 0L;
                session.actived = rs.getBoolean("active");
                session.goldBar = rs.getInt("account.thoi_vang");
                session.luotquay = rs.getInt("account.luotquay");
                session.gold = rs.getLong("account.vang");
                session.eventPoint = rs.getInt("account.event_point");
                session.bdPlayer = rs.getDouble("account.bd_player");
                session.vnd = rs.getInt("vnd");
                session.tongnap = rs.getInt("tongnap");
                session.vip = rs.getInt("vip");
                Timestamp tsLogin = rs.getTimestamp("last_time_login");
                long lastTimeLogin = tsLogin != null ? tsLogin.getTime() : 0L;
                int secondsPass1 = (int) ((System.currentTimeMillis() - lastTimeLogin) / 1000);
                long lastTimeLogout = session.lastTimeLogout;
                int secondsPass = (int) ((System.currentTimeMillis() - lastTimeLogout) / 1000);
                Timestamp tsCreate = rs.getTimestamp("create_time");
                long createTime = tsCreate != null ? tsCreate.getTime() : System.currentTimeMillis();
                int deltaTime = (int) ((System.currentTimeMillis() - createTime) / 1000);

                if (rs.getBoolean("ban")) {
                    Service.gI().sendThongBaoOK(session, "Tài khoản này đang bị khóa. Liên hệ Admin để biết thêm thông tin");
                } else if (secondsPass1 < Manager.SECOND_WAIT_LOGIN) {
                    if (secondsPass < secondsPass1) {
                        Service.gI().sendWaitToLogin(session, Manager.SECOND_WAIT_LOGIN - secondsPass);
                        return null;
                    }
                    Service.gI().sendWaitToLogin(session, Manager.SECOND_WAIT_LOGIN - secondsPass1);
                    return null;
                } else if (lastTimeLogin > session.lastTimeLogout
                        && (plInGame = Client.gI().getPlayerByUser(session.userId)) != null) {
                    if (plInGame != null) {
                        Client.gI().kickSession(plInGame.getSession());
                    }
                } else {
                    if (secondsPass < Manager.SECOND_WAIT_LOGIN) {
                        Service.gI().sendWaitToLogin(session, Manager.SECOND_WAIT_LOGIN - secondsPass);
                    } else {
                        rs.dispose();
                        rs = LocalManager.executeQuery("select * from player where account_id = ? limit 1", session.userId);
                        if (!rs.first()) {
                            //-28 -4 version data game
                            DataGame.sendVersionGame(session);
                            //-31 data item background
                            DataGame.sendDataItemBG(session);
                            Service.gI().switchToCreateChar(session);
                        } else {
                            plInGame = Client.gI().getPlayerByUser(session.userId);
                            if (plInGame != null) {
                                Client.gI().kickSession(plInGame.getSession());
                            }
                            if ((player = loadPlayer(rs, false)) != null) {
                                player.isPlayer = true;
                                if (event.EventManager.FEATURE_MENTOR_SYSTEM && player.isPl() && !player.isBot && session.userId > 0) {
                                    try {
                                        services.NewbieMentorService.gI().checkPendingMentorBadge(player);
                                    } catch (Exception ignored) {
                                    }
                                }
                                player.deltaTime = deltaTime;
                                player.point_sukien = rs.getInt("point_sukien");
                                player.point_sukien1 = rs.getInt("point_sukien1");
                                player.point_sukien2 = rs.getInt("point_sukien2");
                                player.thachdauwhis = rs.getInt("thachdauwhis");
                                player.point_maydam = rs.getInt("point_maydam");
                                player.total_damage_maydam = rs.getLong("total_damage_maydam");
                                player.isNewMember = !Util.isTimeDifferenceGreaterThanNDays(createTime, 35);
                                LocalManager.executeUpdate("update account set last_time_login = ?, ip_address = ? where id = ?", new Timestamp(System.currentTimeMillis()), session.ipAddress, session.userId);
                            }
                        }
                    }
                }
                al.reset();
            } else {
                Service.gI().sendThongBaoOK(session, "Thông tin tài khoản hoặc mật khẩu không chính xác");
                Service.gI().sendLoginFail(session, false);
                al.wrong();
            }
        } catch (Exception e) {
            Logger.error(session.uu);
            if (player != null) {
                player.dispose();
                player = null;
            }
            Logger.logException(beardev.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
            }
        }
        return player;
    }

    public static Player loadById(long id) {
        Player player = null;
        LocalResultSet rs = null;
        try {
            rs = LocalManager.executeQuery("select * from player where id = ? limit 1", id);
            if (rs.first() && (player = loadPlayer(rs, true)) != null) {
                player.isOffline = true;
                player.idMark.setLoadedAllDataPlayer(true);
            }
        } catch (Exception e) {
            if (player != null) {
                player.dispose();
                player = null;
            }
            Logger.logException(beardev.class, e);
        } finally {
            if (rs != null) {
                rs.dispose();
            }
        }
        return player;
    }

    private static Player loadPlayer(LocalResultSet rs, boolean isOffline) throws Exception {
        Player player = null;
        try {
            int plHp = 0;
            int plMp = 0;
            boolean hasDataPoint = false;
            JSONArray dataArray;

            player = new Player();

            //base info
            player.id = rs.getInt("id");
            player.name = rs.getString("name");
            player.head = rs.getShort("head");
            player.gender = rs.getByte("gender");
            if (player.head == -1) {
                switch (player.gender) {
                    case 0 ->
                        player.head = 64;
                    case 1 ->
                        player.head = 9;
                    case 2 ->
                        player.head = 6;
                }
            }
            player.haveTennisSpaceShip = rs.getBoolean("have_tennis_space_ship");

            int clanId = rs.getInt("clan_id");
            if (clanId != -1) {
                try {
                    Clan clan = ClanService.gI().getClanById(clanId);
                    for (ClanMember cm : clan.getMembers()) {
                        if (cm.id == player.id) {
                            if (!isOffline) {
                                clan.addMemberOnline(player);
                            }
                            player.clan = clan;
                            player.clanMember = cm;
                            break;
                        }
                    }
                } catch (Exception e) {
                    player.clan = null;
                }
            }

            //data kim lượng
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_inventory"));
            if (dataArray != null) {
                if (dataArray.size() >= 1 && dataArray.get(0) != null) {
                    player.inventory.gold = Long.parseLong(String.valueOf(dataArray.get(0)));
                }
                if (dataArray.size() >= 2 && dataArray.get(1) != null) {
                    player.inventory.gem = Integer.parseInt(String.valueOf(dataArray.get(1)));
                }
                if (dataArray.size() >= 3 && dataArray.get(2) != null) {
                    player.inventory.ruby = Integer.parseInt(String.valueOf(dataArray.get(2)));
                }
                if (dataArray.size() >= 4 && dataArray.get(3) != null) {
                    player.inventory.coupon = Integer.parseInt(String.valueOf(dataArray.get(3)));
                } else {
                    player.inventory.coupon = 0;
                }
                if (dataArray.size() >= 5 && dataArray.get(4) != null) {
                    player.inventory.event = Integer.parseInt(String.valueOf(dataArray.get(4)));
                } else {
                    player.inventory.event = 0;
                }
                dataArray.clear();
            }

            // data điểm danh
            try {
                Object parsed = JSONValue.parse(rs.getString("checkNhanQua"));
                int luotNhan = 1;
                int capsuleBang = 1;
                LocalDateTime lastCheckIn = null;

                if (parsed instanceof JSONArray arr) {
                    if (arr.size() > 0) {
                        luotNhan = Integer.parseInt(String.valueOf(arr.get(0)));
                    }
                    if (arr.size() > 1) {
                        capsuleBang = Integer.parseInt(String.valueOf(arr.get(1)));
                    }
                    if (arr.size() > 2 && arr.get(2) != null) {
                        lastCheckIn = LocalDateTime.parse(String.valueOf(arr.get(2)));
                    }
                }

                player.event.luotNhanNgocMienPhi = luotNhan;
                player.event.luotNhanCapsuleBang = capsuleBang;
                player.lastCheckIn = lastCheckIn;
            } catch (Exception e) {
                player.event.luotNhanNgocMienPhi = 1;
                player.event.luotNhanCapsuleBang = 1;
                player.lastCheckIn = null;
                System.err.println("Lỗi đọc checkNhanQua: " + e.getMessage());
            }

            //data tọa độ
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("data_location"));
                if (dataArray != null && dataArray.size() >= 3) {
                    int mapId = Integer.parseInt(String.valueOf(dataArray.get(0)));
                    player.location.x = Integer.parseInt(String.valueOf(dataArray.get(1)));
                    player.location.y = Integer.parseInt(String.valueOf(dataArray.get(2)));
                    player.location.lastTimeplayerMove = System.currentTimeMillis();
                    if (mapId == 51 || MapService.gI().isMapDoanhTrai(mapId) || MapService.gI().isMapBlackBallWar(mapId) || MapService.gI().isMapSieuThanhThuy(mapId) || MapService.gI().isMapMabu2H(mapId)) {
                        mapId = player.gender + 21;
                        player.location.x = 300;
                        player.location.y = 336;
                    }
                    if (MapService.gI().isMapMaBu(mapId)) {
                        if (!TimeUtil.isMabuOpen()) {
                            mapId = player.gender + 21;
                            player.location.x = 300;
                            player.location.y = 336;
                        }
                    }
                    if (mapId == 112) {
                        player.location.y = 408;
                    } else if (mapId == 129 || mapId == 113) {
                        player.location.y = 360;
                    }
                    if (mapId == 49) {
                        mapId = 45;
                        player.location.x = 359;
                        player.location.y = 408;
                    }

                    player.zone = MapService.gI().getMapCanJoin(player, mapId, -1);
                }
            } catch (Exception e) {
                Logger.error(e + "\n");
            }
            if (dataArray != null) {
                dataArray.clear();
            }

            //data chỉ số
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_point"));
            if (dataArray != null && dataArray.size() >= 14) {
                player.nPoint.limitPower = Byte.parseByte(String.valueOf(dataArray.get(0)));
                player.nPoint.power = Long.parseLong(String.valueOf(dataArray.get(1)));
                player.nPoint.tiemNang = Long.parseLong(String.valueOf(dataArray.get(2)));
                player.nPoint.stamina = Short.parseShort(String.valueOf(dataArray.get(3)));
                player.nPoint.maxStamina = Short.parseShort(String.valueOf(dataArray.get(4)));
                player.nPoint.hpg = Integer.parseInt(String.valueOf(dataArray.get(5)));
                player.nPoint.mpg = Integer.parseInt(String.valueOf(dataArray.get(6)));
                player.nPoint.dameg = Integer.parseInt(String.valueOf(dataArray.get(7)));
                player.nPoint.defg = Integer.parseInt(String.valueOf(dataArray.get(8)));
                player.nPoint.critg = Byte.parseByte(String.valueOf(dataArray.get(9)));
                player.nPoint.critdragon = Byte.parseByte(String.valueOf(dataArray.get(10)));
                dataArray.get(11); //** Năng động
                plHp = Integer.parseInt(String.valueOf(dataArray.get(12)));
                plMp = Integer.parseInt(String.valueOf(dataArray.get(13)));
                hasDataPoint = true;
                dataArray.clear();
            }

            //data đậu thần
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_magic_tree"));
            if (dataArray != null && dataArray.size() >= 5) {
                byte level = Byte.parseByte(String.valueOf(dataArray.get(0)));
                byte currPea = Byte.parseByte(String.valueOf(dataArray.get(1)));
                boolean isUpgrade = Byte.parseByte(String.valueOf(dataArray.get(2))) == 1;
                long lastTimeHarvest = Long.parseLong(String.valueOf(dataArray.get(3)));
                long lastTimeUpgrade = Long.parseLong(String.valueOf(dataArray.get(4)));
                player.magicTree = new MagicTree(player, level, currPea, lastTimeHarvest, isUpgrade, lastTimeUpgrade);
                dataArray.clear();
            }

            //data phần thưởng sao đen
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_black_ball"));
            if (dataArray != null) {
                JSONArray dataBlackBall;
                for (int i = 0; i < dataArray.size() && i < player.rewardBlackBall.timeOutOfDateReward.length; i++) {
                    dataBlackBall = dataArray.get(i) != null ? (JSONArray) JSONValue.parse(String.valueOf(dataArray.get(i))) : null;
                    if (dataBlackBall == null || dataBlackBall.size() < 3) {
                        continue;
                    }
                    player.rewardBlackBall.timeOutOfDateReward[i] = Long.parseLong(String.valueOf(dataBlackBall.get(0)));
                    player.rewardBlackBall.lastTimeGetReward[i] = Long.parseLong(String.valueOf(dataBlackBall.get(1)));
                    try {
                        player.rewardBlackBall.quantilyBlackBall[i] = dataBlackBall.get(2) != null ? Integer.parseInt(String.valueOf(dataBlackBall.get(2))) : 0;
                    } catch (NumberFormatException e) {
                        player.rewardBlackBall.quantilyBlackBall[i] = player.rewardBlackBall.timeOutOfDateReward[i] != 0 ? 1 : 0;
                    }
                    dataBlackBall.clear();
                }
                dataArray.clear();
            }

            //data body
            dataArray = (JSONArray) JSONValue.parse(rs.getString("items_body"));
            if (dataArray != null) {
                for (int i = 0; i < dataArray.size(); i++) {
                    Item item;
                    JSONArray dataItem = dataArray.get(i) != null ? (JSONArray) JSONValue.parse(dataArray.get(i).toString()) : null;
                    if (dataItem == null || dataItem.size() < 3) {
                        player.inventory.itemsBody.add(ItemService.gI().createItemNull());
                        continue;
                    }
                    short tempId = Short.parseShort(String.valueOf(dataItem.get(0)));
                    if (tempId >= 0 && tempId < Manager.ITEM_TEMPLATES.size()) {
                        item = ItemService.gI().createNewItem(tempId, Integer.parseInt(String.valueOf(dataItem.get(1))));
                        JSONArray options = (JSONArray) JSONValue.parse(String.valueOf(dataItem.get(2)).replaceAll("\"", ""));
                        if (options != null) {
                            for (int j = 0; j < options.size(); j++) {
                                JSONArray opt = options.get(j) != null ? (JSONArray) JSONValue.parse(String.valueOf(options.get(j))) : null;
                                if (opt == null || opt.size() < 2) {
                                    continue;
                                }
                                addSafeItemOption(item, Integer.parseInt(String.valueOf(opt.get(0))),
                                        Integer.parseInt(String.valueOf(opt.get(1))), player.name);
                            }
                        }
                        item.createTime = dataItem.size() > 3 && dataItem.get(3) != null
                                ? Long.parseLong(String.valueOf(dataItem.get(3))) : System.currentTimeMillis();
                        if (ItemService.gI().isOutOfDateTime(item)) {
                            item = ItemService.gI().createItemNull();
                        }
                    } else {
                        if (tempId != -1) {
                            Logger.warning("Skip out-of-range item tempId=" + tempId + " in items_body for player=" + player.name + "\n");
                        }
                        item = ItemService.gI().createItemNull();
                    }
                    player.inventory.itemsBody.add(item);
                }
                dataArray.clear();
            }
            if (player.inventory.itemsBody.size() == 10) {
                player.inventory.itemsBody.add(ItemService.gI().createItemNull());
            }

            //data bag
            dataArray = (JSONArray) JSONValue.parse(rs.getString("items_bag"));
            if (dataArray != null) {
                for (int i = 0; i < dataArray.size(); i++) {
                    Item item;
                    JSONArray dataItem = dataArray.get(i) != null ? (JSONArray) JSONValue.parse(dataArray.get(i).toString()) : null;
                    if (dataItem == null || dataItem.size() < 3) {
                        player.inventory.itemsBag.add(ItemService.gI().createItemNull());
                        continue;
                    }
                    short tempId = Short.parseShort(String.valueOf(dataItem.get(0)));
                    if (tempId >= 0 && tempId < Manager.ITEM_TEMPLATES.size()) {
                        item = ItemService.gI().createNewItem(tempId, Integer.parseInt(String.valueOf(dataItem.get(1))));
                        JSONArray options = (JSONArray) JSONValue.parse(String.valueOf(dataItem.get(2)).replaceAll("\"", ""));
                        if (options != null) {
                            for (int j = 0; j < options.size(); j++) {
                                JSONArray opt = options.get(j) != null ? (JSONArray) JSONValue.parse(String.valueOf(options.get(j))) : null;
                                if (opt == null || opt.size() < 2) {
                                    continue;
                                }
                                addSafeItemOption(item, Integer.parseInt(String.valueOf(opt.get(0))),
                                        Integer.parseInt(String.valueOf(opt.get(1))), player.name);
                            }
                        }
                        fillMissingBadgeItemOptions(item);
                        item.createTime = dataItem.size() > 3 && dataItem.get(3) != null
                                ? Long.parseLong(String.valueOf(dataItem.get(3))) : System.currentTimeMillis();
                        if (ItemService.gI().isOutOfDateTime(item)) {
                            item = ItemService.gI().createItemNull();
                        }
                    } else {
                        if (tempId != -1) {
                            Logger.warning("Skip out-of-range item tempId=" + tempId + " in items_bag for player=" + player.name + "\n");
                        }
                        item = ItemService.gI().createItemNull();
                    }
                    player.inventory.itemsBag.add(item);
                }
                dataArray.clear();
            }

            //data box
            dataArray = (JSONArray) JSONValue.parse(rs.getString("items_box"));
            if (dataArray != null) {
                for (int i = 0; i < dataArray.size(); i++) {
                    Item item;
                    JSONArray dataItem = dataArray.get(i) != null ? (JSONArray) JSONValue.parse(dataArray.get(i).toString()) : null;
                    if (dataItem == null || dataItem.size() < 3) {
                        player.inventory.itemsBox.add(ItemService.gI().createItemNull());
                        continue;
                    }
                    short tempId = Short.parseShort(String.valueOf(dataItem.get(0)));
                    if (tempId >= 0 && tempId < Manager.ITEM_TEMPLATES.size()) {
                        item = ItemService.gI().createNewItem(tempId, Integer.parseInt(String.valueOf(dataItem.get(1))));
                        JSONArray options = (JSONArray) JSONValue.parse(String.valueOf(dataItem.get(2)).replaceAll("\"", ""));
                        if (options != null) {
                            for (int j = 0; j < options.size(); j++) {
                                JSONArray opt = options.get(j) != null ? (JSONArray) JSONValue.parse(String.valueOf(options.get(j))) : null;
                                if (opt == null || opt.size() < 2) {
                                    continue;
                                }
                                addSafeItemOption(item, Integer.parseInt(String.valueOf(opt.get(0))),
                                        Integer.parseInt(String.valueOf(opt.get(1))), player.name);
                            }
                        }
                        fillMissingBadgeItemOptions(item);
                        item.createTime = dataItem.size() > 3 && dataItem.get(3) != null
                                ? Long.parseLong(String.valueOf(dataItem.get(3))) : System.currentTimeMillis();
                        if (item.template.id == 2132) {
                            SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");

                            try {
                                Date currentDate = new Date(item.createTime);
                                Date startDate = formatter.parse("15/03/2024");
                                Date endDate = formatter.parse("28/03/2024");
                                if (currentDate.compareTo(startDate) >= 0 && currentDate.compareTo(endDate) <= 0) {
                                    System.out.println("Thu hồi cải trang rồng lộn bug.");
                                    item = ItemService.gI().createItemNull();
                                }
                            } catch (ParseException e) {
                            }
                        }
                        if (ItemService.gI().isOutOfDateTime(item)) {
                            item = ItemService.gI().createItemNull();
                        }
                    } else {
                        if (tempId != -1) {
                            Logger.warning("Skip out-of-range item tempId=" + tempId + " in items_box for player=" + player.name + "\n");
                        }
                        item = ItemService.gI().createItemNull();
                    }
                    player.inventory.itemsBox.add(item);
                }
                dataArray.clear();
            }

            //data box lucky round
            dataArray = (JSONArray) JSONValue.parse(rs.getString("items_box_lucky_round"));
            if (dataArray != null) {
                for (int i = 0; i < dataArray.size(); i++) {
                    Item item;
                    JSONArray dataItem = dataArray.get(i) != null ? (JSONArray) JSONValue.parse(dataArray.get(i).toString()) : null;
                    if (dataItem == null || dataItem.size() < 3) {
                        continue;
                    }
                    short tempId = Short.parseShort(String.valueOf(dataItem.get(0)));
                    if (tempId >= 0 && tempId < Manager.ITEM_TEMPLATES.size()) {
                        item = ItemService.gI().createNewItem(tempId, Integer.parseInt(String.valueOf(dataItem.get(1))));
                        JSONArray options = (JSONArray) JSONValue.parse(String.valueOf(dataItem.get(2)).replaceAll("\"", ""));
                        if (options != null) {
                            for (int j = 0; j < options.size(); j++) {
                                JSONArray opt = options.get(j) != null ? (JSONArray) JSONValue.parse(String.valueOf(options.get(j))) : null;
                                if (opt == null || opt.size() < 2) {
                                    continue;
                                }
                                addSafeItemOption(item, Integer.parseInt(String.valueOf(opt.get(0))),
                                        Integer.parseInt(String.valueOf(opt.get(1))), player.name);
                            }
                        }
                        if (dataItem.size() > 3 && dataItem.get(3) != null) {
                            item.createTime = Long.parseLong(String.valueOf(dataItem.get(3)));
                        }
                        player.inventory.itemsBoxCrackBall.add(item);
                    }
                }
                dataArray.clear();
            }

            //data item da ban
            dataArray = (JSONArray) JSONValue.parse(rs.getString("items_daban"));
            if (dataArray != null) {
                for (int i = 0; i < dataArray.size(); i++) {
                    if (dataArray.get(i) == null) {
                        continue;
                    }
                    Item item;
                    JSONArray dataItem = (JSONArray) JSONValue.parse(String.valueOf(dataArray.get(i)));
                    if (dataItem == null || dataItem.size() < 2 || dataItem.get(0) == null || dataItem.get(1) == null) {
                        continue;
                    }
                    short tempId = Short.parseShort(String.valueOf(dataItem.get(0)));
                    if (tempId >= 0 && tempId < Manager.ITEM_TEMPLATES.size()) {
                        item = ItemService.gI().createNewItem(tempId, Integer.parseInt(String.valueOf(dataItem.get(1))));
                        if (dataItem.size() > 2 && dataItem.get(2) != null) {
                            JSONArray options = (JSONArray) JSONValue.parse(String.valueOf(dataItem.get(2)).replaceAll("\"", ""));
                            if (options != null) {
                                for (int j = 0; j < options.size(); j++) {
                                    if (options.get(j) == null) {
                                        continue;
                                    }
                                    JSONArray opt = (JSONArray) JSONValue.parse(String.valueOf(options.get(j)));
                                    if (opt == null || opt.size() < 2 || opt.get(0) == null || opt.get(1) == null) {
                                        continue;
                                    }
                                    addSafeItemOption(item, Integer.parseInt(String.valueOf(opt.get(0))),
                                            Integer.parseInt(String.valueOf(opt.get(1))), player.name);
                                }
                            }
                        }
                        if (dataItem.size() > 3 && dataItem.get(3) != null) {
                            item.createTime = Long.parseLong(String.valueOf(dataItem.get(3)));
                        }
                        if (item.template != null && item.template.id == 2322) {
                            SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");

                            try {
                                Date currentDate = new Date(item.createTime);
                                Date startDate = formatter.parse("06/02/2025");
                                Date endDate = formatter.parse("28/06/2025");
                                if (currentDate.compareTo(startDate) >= 0 && currentDate.compareTo(endDate) <= 0) {
                                    System.out.println("Thu hồi đệ tử dám mặc ván bay.");
                                    item = ItemService.gI().createItemNull();
                                }
                            } catch (ParseException e) {
                            }
                        }
                        if (!ItemService.gI().isOutOfDateTime(item)) {
                            player.inventory.itemsDaBan.add(item);
                        }
                    }
                }
                dataArray.clear();
            }

            //data friends
            dataArray = (JSONArray) JSONValue.parse(rs.getString("friends"));
            if (dataArray != null) {
                for (int i = 0; i < dataArray.size(); i++) {
                    JSONArray dataFE = (JSONArray) JSONValue.parse(String.valueOf(dataArray.get(i)));
                    Friend friend = new Friend();
                    friend.id = Integer.parseInt(String.valueOf(dataFE.get(0)));
                    friend.name = String.valueOf(dataFE.get(1));
                    friend.head = Short.parseShort(String.valueOf(dataFE.get(2)));
                    friend.body = Short.parseShort(String.valueOf(dataFE.get(3)));
                    friend.leg = Short.parseShort(String.valueOf(dataFE.get(4)));
                    friend.bag = Byte.parseByte(String.valueOf(dataFE.get(5)));
                    friend.power = Long.parseLong(String.valueOf(dataFE.get(6)));
                    player.friends.add(friend);
                    dataFE.clear();
                }
                dataArray.clear();
            }

            //data enemies
            dataArray = (JSONArray) JSONValue.parse(rs.getString("enemies"));
            if (dataArray != null) {
                for (int i = 0; i < dataArray.size(); i++) {
                    JSONArray dataFE = (JSONArray) JSONValue.parse(String.valueOf(dataArray.get(i)));
                    Enemy enemy = new Enemy();
                    enemy.id = Integer.parseInt(String.valueOf(dataFE.get(0)));
                    enemy.name = String.valueOf(dataFE.get(1));
                    enemy.head = Short.parseShort(String.valueOf(dataFE.get(2)));
                    enemy.body = Short.parseShort(String.valueOf(dataFE.get(3)));
                    enemy.leg = Short.parseShort(String.valueOf(dataFE.get(4)));
                    enemy.bag = Byte.parseByte(String.valueOf(dataFE.get(5)));
                    enemy.power = Long.parseLong(String.valueOf(dataFE.get(6)));
                    player.enemies.add(enemy);
                    dataFE.clear();
                }
                dataArray.clear();
            }

            //data nội tại
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_intrinsic"));
            byte intrinsicId = Byte.parseByte(String.valueOf(dataArray.get(0)));
            player.playerIntrinsic.intrinsic = IntrinsicService.gI().getIntrinsicById(intrinsicId);
            player.playerIntrinsic.intrinsic.param1 = Short.parseShort(String.valueOf(dataArray.get(1)));
            player.playerIntrinsic.intrinsic.param2 = Short.parseShort(String.valueOf(dataArray.get(2)));
            player.playerIntrinsic.countOpen = Byte.parseByte(String.valueOf(dataArray.get(3)));
            if (dataArray.size() > 4) {
                try {
                    player.effectSkill.isIntrinsic = Boolean.parseBoolean(String.valueOf(dataArray.get(4)));
                    player.effectSkill.skillID = Integer.parseInt(String.valueOf(dataArray.get(5)));
                    player.effectSkill.cooldown = Integer.parseInt(String.valueOf(dataArray.get(6)));
                    player.effectSkill.lastTimeUseSkill = Long.parseLong(String.valueOf(dataArray.get(7)));
                } catch (NumberFormatException e) {
                }
            }
            dataArray.clear();

            //data item time (aligned 1:1 with PlayerDAO.updatePlayer indices [0..31])
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_item_time"));
            long timeBoHuyet = parseItemTimeLong(dataArray, 0);
            long timeBoHuyet2 = parseItemTimeLong(dataArray, 1);
            long timeBoKhi = parseItemTimeLong(dataArray, 2);
            long timeBoKhi2 = parseItemTimeLong(dataArray, 3);
            long timeGiapXen = parseItemTimeLong(dataArray, 4);
            long timeGiapXen2 = parseItemTimeLong(dataArray, 5);
            long timeCuongNo = parseItemTimeLong(dataArray, 6);
            long timeCuongNo2 = parseItemTimeLong(dataArray, 7);
            long timeAnDanh = parseItemTimeLong(dataArray, 8);
            long timeAnDanh2 = parseItemTimeLong(dataArray, 9);
            long timeOpenPower = parseItemTimeLong(dataArray, 10);
            long timeMayDo = parseItemTimeLong(dataArray, 11);
            long timeCoBonLa = parseItemTimeLong(dataArray, 12);
            long timeKhoBauX2 = parseItemTimeLong(dataArray, 13);
            long timeBuaSanta = parseItemTimeLong(dataArray, 14);
            long timeMeal = parseItemTimeLong(dataArray, 15);
            int iconMeal = parseItemTimeInt(dataArray, 16);
            long timeUseTDLT = parseItemTimeLong(dataArray, 17);
            long timeUseCMS = parseItemTimeLong(dataArray, 18);
            long timeUseGTPT = parseItemTimeLong(dataArray, 19);
            long timeUseDK = parseItemTimeLong(dataArray, 20);
            long timeUseRX = parseItemTimeLong(dataArray, 21);
            long timeMeal2 = parseItemTimeLong(dataArray, 22);
            int iconMeal2 = parseItemTimeInt(dataArray, 23);
            // index 24 reserved (0)
            long timeUseNCD = parseItemTimeLong(dataArray, 25);
            long timeNuocMia1 = parseItemTimeLong(dataArray, 26);
            long timeNuocMia2 = parseItemTimeLong(dataArray, 27);
            long timeNuocMia3 = parseItemTimeLong(dataArray, 28);
            long timeKilis = parseItemTimeLong(dataArray, 29);

            long nowItemTime = System.currentTimeMillis();
            player.itemTime.lastTimeBoHuyet = nowItemTime - (ItemTime.TIME_ITEM - timeBoHuyet);
            player.itemTime.lastTimeBoKhi = nowItemTime - (ItemTime.TIME_ITEM - timeBoKhi);
            player.itemTime.lastTimeGiapXen = nowItemTime - (ItemTime.TIME_ITEM - timeGiapXen);
            player.itemTime.lastTimeCuongNo = nowItemTime - (ItemTime.TIME_ITEM - timeCuongNo);
            player.itemTime.lastTimeAnDanh = nowItemTime - (ItemTime.TIME_ITEM - timeAnDanh);
            player.itemTime.lastTimeBoHuyet2 = nowItemTime - (ItemTime.TIME_ITEM - timeBoHuyet2);
            player.itemTime.lastTimeBoKhi2 = nowItemTime - (ItemTime.TIME_ITEM - timeBoKhi2);
            player.itemTime.lastTimeGiapXen2 = nowItemTime - (ItemTime.TIME_ITEM - timeGiapXen2);
            player.itemTime.lastTimeCuongNo2 = nowItemTime - (ItemTime.TIME_ITEM - timeCuongNo2);
            player.itemTime.lastTimeAnDanh2 = nowItemTime - (ItemTime.TIME_ITEM - timeAnDanh2);
            player.itemTime.lastTimeOpenPower = nowItemTime - (ItemTime.TIME_OPEN_POWER - timeOpenPower);
            player.itemTime.lastTimeUseMayDo = nowItemTime - (ItemTime.TIME_MAY_DO - timeMayDo);
            player.itemTime.lastTimeUseCoBonLa = nowItemTime - (ItemTime.TIME_CO_BON_LA - timeCoBonLa);
            player.itemTime.lastTimeUseKhoBauX2 = nowItemTime - (ItemTime.TIME_MAY_DO - timeKhoBauX2);
            player.itemTime.lastTimeBuaSanta = nowItemTime - (ItemTime.TIME_BUA_SANTA - timeBuaSanta);
            player.itemTime.lastTimeEatMeal = nowItemTime - (ItemTime.TIME_EAT_MEAL - timeMeal);
            player.itemTime.timeTDLT = (int) Math.min(Integer.MAX_VALUE, timeUseTDLT * 60L * 1000L);
            player.itemTime.lastTimeUseTDLT = nowItemTime;
            player.itemTime.lastTimeUseCMS = nowItemTime - (ItemTime.TIME_CMS - timeUseCMS);
            player.itemTime.lastTimeUseGTPT = nowItemTime - (ItemTime.TIME_ITEM - timeUseGTPT);
            player.itemTime.lastTimeUseDK = nowItemTime - (ItemTime.TIME_DK - timeUseDK);
            player.itemTime.timeRX = (int) Math.min(Integer.MAX_VALUE, timeUseRX * 60L * 1000L);
            player.itemTime.lastTimeUseRX = nowItemTime;
            player.itemTime.lastTimeEatMeal2 = nowItemTime - (ItemTime.TIME_EAT_MEAL - timeMeal2);
            player.itemTime.lastTimeUseNCD = nowItemTime - (ItemTime.TIME_NCD - timeUseNCD);
            player.itemTime.lastTimeUseNuocMia1 = nowItemTime - (ItemTime.TIME_NUOC_MIA1 - timeNuocMia1);
            player.itemTime.lastTimeUseNuocMia2 = nowItemTime - (ItemTime.TIME_NUOC_MIA2 - timeNuocMia2);
            player.itemTime.lastTimeUseNuocMia3 = nowItemTime - (ItemTime.TIME_NUOC_MIA3 - timeNuocMia3);
            player.itemTime.lastTimeUseKilis = nowItemTime - (ItemTime.TIME_KILIS - timeKilis);

            player.itemTime.iconMeal = iconMeal;
            player.itemTime.isEatMeal = timeMeal > 0;
            player.itemTime.isUseBoHuyet = timeBoHuyet > 0;
            player.itemTime.isUseBoKhi = timeBoKhi > 0;
            player.itemTime.isUseGiapXen = timeGiapXen > 0;
            player.itemTime.isUseCuongNo = timeCuongNo > 0;
            player.itemTime.isUseAnDanh = timeAnDanh > 0;
            player.itemTime.isUseBoHuyet2 = timeBoHuyet2 > 0;
            player.itemTime.isUseBoKhi2 = timeBoKhi2 > 0;
            player.itemTime.isUseGiapXen2 = timeGiapXen2 > 0;
            player.itemTime.isUseCuongNo2 = timeCuongNo2 > 0;
            player.itemTime.isUseAnDanh2 = timeAnDanh2 > 0;
            player.itemTime.isOpenPower = timeOpenPower > 0;
            player.itemTime.isUseMayDo = timeMayDo > 0;
            player.itemTime.isUseCoBonLa = timeCoBonLa > 0;
            player.itemTime.isUseKhoBauX2 = timeKhoBauX2 > 0;
            player.itemTime.isUseBuaSanta = timeBuaSanta > 0;
            player.itemTime.isUseTDLT = timeUseTDLT > 0;
            player.itemTime.isUseCMS = timeUseCMS > 0;
            player.itemTime.isUseGTPT = timeUseGTPT > 0;
            player.itemTime.isUseDK = timeUseDK > 0;
            player.itemTime.isUseRX = timeUseRX > 0;
            player.itemTime.iconMeal2 = iconMeal2;
            player.itemTime.isEatMeal2 = timeMeal2 > 0;
            player.itemTime.isUseNCD = timeUseNCD > 0;
            player.itemTime.isUseKilis = timeKilis > 0;
            player.itemTime.isUseNuocMia1 = timeNuocMia1 > 0;
            player.itemTime.isUseNuocMia2 = timeNuocMia2 > 0;
            player.itemTime.isUseNuocMia3 = timeNuocMia3 > 0;
            if (dataArray != null) {
                dataArray.clear();
            }

            //data nhiệm vụ
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_task"));
            byte taskId = (dataArray != null && dataArray.size() > 0 && dataArray.get(0) != null)
                    ? Byte.parseByte(String.valueOf(dataArray.get(0))) : 0;
            TaskMain taskMain = TaskService.gI().getTaskMainById(player, taskId);
            if (taskMain != null) {
                taskMain.index = (dataArray != null && dataArray.size() > 1 && dataArray.get(1) != null)
                        ? Byte.parseByte(String.valueOf(dataArray.get(1))) : 0;
                if (taskMain.subTasks != null && !taskMain.subTasks.isEmpty()) {
                    if (taskMain.index < 0 || taskMain.index >= taskMain.subTasks.size()) {
                        taskMain.index = 0;
                    }
                    if (dataArray != null && dataArray.size() > 2 && dataArray.get(2) != null
                            && taskMain.subTasks.get(taskMain.index) != null) {
                        taskMain.subTasks.get(taskMain.index).count = Short.parseShort(String.valueOf(dataArray.get(2)));
                    }
                } else {
                    taskMain.index = 0;
                }
                if (dataArray != null && dataArray.size() > 3 && dataArray.get(3) != null) {
                    taskMain.lastTime = Long.parseLong(String.valueOf(dataArray.get(3)));
                } else {
                    taskMain.lastTime = System.currentTimeMillis();
                }
            }
            player.playerTask.taskMain = taskMain;
            if (dataArray != null) {
                dataArray.clear();
            }

            //data nhiệm vụ hàng ngày
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_side_task"));
            if (dataArray != null && dataArray.size() >= 6 && dataArray.get(1) != null) {
                String format = "dd-MM-yyyy";
                long receivedTime = Long.parseLong(String.valueOf(dataArray.get(1)));
                Date date = new Date(receivedTime);
                if (TimeUtil.formatTime(date, format).equals(TimeUtil.formatTime(new Date(), format))) {
                    player.playerTask.sideTask.template = TaskService.gI().getSideTaskTemplateById(Integer.parseInt(String.valueOf(dataArray.get(0))));
                    player.playerTask.sideTask.count = Integer.parseInt(String.valueOf(dataArray.get(2)));
                    player.playerTask.sideTask.maxCount = Integer.parseInt(String.valueOf(dataArray.get(3)));
                    player.playerTask.sideTask.leftTask = Integer.parseInt(String.valueOf(dataArray.get(4)));
                    player.playerTask.sideTask.level = Integer.parseInt(String.valueOf(dataArray.get(5)));
                    player.playerTask.sideTask.receivedTime = receivedTime;
                }
            }
            if (dataArray != null) {
                dataArray.clear();
            }

            //data trứng bư
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_mabu_egg"));
            if (!dataArray.isEmpty()) {
                player.mabuEgg = new MabuEgg(player, Long.parseLong(String.valueOf(dataArray.get(0))),
                        Long.parseLong(String.valueOf(dataArray.get(1))));
            }
            dataArray.clear();

            //data dua hau
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_duahau_egg"));
            if (!dataArray.isEmpty()) {
                player.DuaHauEgg = new DuaHauEgg(player, Long.parseLong(String.valueOf(dataArray.get(0))),
                        Long.parseLong(String.valueOf(dataArray.get(1))));
            }
            dataArray.clear();

            //data bùa
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_charm"));
            player.charms.tdTriTue = Long.parseLong(String.valueOf(dataArray.get(0)));
            player.charms.tdManhMe = Long.parseLong(String.valueOf(dataArray.get(1)));
            player.charms.tdDaTrau = Long.parseLong(String.valueOf(dataArray.get(2)));
            player.charms.tdOaiHung = Long.parseLong(String.valueOf(dataArray.get(3)));
            player.charms.tdBatTu = Long.parseLong(String.valueOf(dataArray.get(4)));
            player.charms.tdDeoDai = Long.parseLong(String.valueOf(dataArray.get(5)));
            player.charms.tdThuHut = Long.parseLong(String.valueOf(dataArray.get(6)));
            player.charms.tdDeTu = Long.parseLong(String.valueOf(dataArray.get(7)));
            player.charms.tdTriTue3 = Long.parseLong(String.valueOf(dataArray.get(8)));
            player.charms.tdTriTue4 = Long.parseLong(String.valueOf(dataArray.get(9)));
            dataArray.clear();

            //data skill
            dataArray = (JSONArray) JSONValue.parse(rs.getString("skills"));
            if (dataArray != null) {
                for (int i = 0; i < dataArray.size(); i++) {
                    if (dataArray.get(i) == null) {
                        continue;
                    }
                    JSONArray dataSkill = (JSONArray) JSONValue.parse(String.valueOf(dataArray.get(i)));
                    if (dataSkill == null || dataSkill.size() < 3 || dataSkill.get(0) == null || dataSkill.get(1) == null || dataSkill.get(2) == null) {
                        continue;
                    }
                    int tempId = Integer.parseInt(String.valueOf(dataSkill.get(0)));
                    byte point = Byte.parseByte(String.valueOf(dataSkill.get(1)));
                    Skill skill;
                    if (point != 0) {
                        skill = SkillUtil.createSkill(tempId, point);
                    } else {
                        skill = SkillUtil.createSkillLevel0(tempId);
                    }
                    skill.lastTimeUseThisSkill = Long.parseLong(String.valueOf(dataSkill.get(2)));
                    if (dataSkill.size() > 3 && dataSkill.get(3) != null) {
                        skill.currLevel = Short.parseShort(String.valueOf(dataSkill.get(3)));
                    }
                    player.playerSkill.skills.add(skill);
                }
                dataArray.clear();
            }

            //data skill shortcut
            dataArray = (JSONArray) JSONValue.parse(rs.getString("skills_shortcut"));
            if (dataArray != null) {
                for (int i = 0; i < dataArray.size() && i < player.playerSkill.skillShortCut.length; i++) {
                    if (dataArray.get(i) != null) {
                        player.playerSkill.skillShortCut[i] = Byte.parseByte(String.valueOf(dataArray.get(i)));
                    }
                }
                dataArray.clear();
            }

            for (int i : player.playerSkill.skillShortCut) {
                if (player.playerSkill.getSkillbyId(i) != null && player.playerSkill.getSkillbyId(i).damage > 0) {
                    player.playerSkill.skillSelect = player.playerSkill.getSkillbyId(i);
                    break;
                }
            }
            if (player.playerSkill.skillSelect == null) {
                player.playerSkill.skillSelect = player.playerSkill.getSkillbyId(player.gender == ConstPlayer.TRAI_DAT
                        ? Skill.DRAGON : (player.gender == ConstPlayer.NAMEC ? Skill.DEMON : Skill.GALICK));
            }
            dataArray.clear();

            //notify
            player.notify = rs.getString("notify");
            // data pet
            JSONArray petData = (JSONArray) JSONValue.parse(rs.getString("pet"));
            if (petData != null && petData.size() >= 4) {
                JSONArray petInfoArr = (JSONArray) JSONValue.parse(String.valueOf(petData.get(0)));
                JSONArray petPointArr = (JSONArray) JSONValue.parse(String.valueOf(petData.get(1)));
                JSONArray petBodyArr = (JSONArray) JSONValue.parse(String.valueOf(petData.get(2)));
                JSONArray petSkillArr = (JSONArray) JSONValue.parse(String.valueOf(petData.get(3)));
                if (petInfoArr != null && petInfoArr.size() >= 6 && petPointArr != null && petPointArr.size() >= 12) {
                    dataArray = petInfoArr;
                    Pet pet = new Pet(player);
                    pet.id = -player.id;
                    pet.typePet = Byte.parseByte(String.valueOf(dataArray.get(0)));
                    pet.type = (byte) Integer.parseInt(String.valueOf(dataArray.get(0)));
                    pet.gender = Byte.parseByte(String.valueOf(dataArray.get(1)));
                    pet.name = String.valueOf(dataArray.get(2));
                    player.fusion.typeFusion = Byte.parseByte(String.valueOf(dataArray.get(3)));
                    player.fusion.lastTimeFusion = System.currentTimeMillis()
                            - (Fusion.TIME_FUSION - Integer.parseInt(String.valueOf(dataArray.get(4))));
                    pet.status = Byte.parseByte(String.valueOf(dataArray.get(5)));

                    // data chỉ số
                    dataArray = petPointArr;
                    pet.nPoint.limitPower = Byte.parseByte(String.valueOf(dataArray.get(0)));
                    pet.nPoint.power = Long.parseLong(String.valueOf(dataArray.get(1)));
                    pet.nPoint.tiemNang = Long.parseLong(String.valueOf(dataArray.get(2)));
                    pet.nPoint.stamina = Short.parseShort(String.valueOf(dataArray.get(3)));
                    pet.nPoint.maxStamina = Short.parseShort(String.valueOf(dataArray.get(4)));
                    pet.nPoint.hpg = Integer.parseInt(String.valueOf(dataArray.get(5)));
                    pet.nPoint.mpg = Integer.parseInt(String.valueOf(dataArray.get(6)));
                    pet.nPoint.dameg = Integer.parseInt(String.valueOf(dataArray.get(7)));
                    pet.nPoint.defg = Integer.parseInt(String.valueOf(dataArray.get(8)));
                    pet.nPoint.critg = Integer.parseInt(String.valueOf(dataArray.get(9)));
                    int hp = Integer.parseInt(String.valueOf(dataArray.get(10)));
                    int mp = Integer.parseInt(String.valueOf(dataArray.get(11)));

                    //data body
                    dataArray = petBodyArr;
                    if (dataArray != null) {
                        for (int i = 0; i < dataArray.size(); i++) {
                            if (dataArray.get(i) == null) {
                                continue;
                            }
                            Item item;
                            JSONArray dataItem = (JSONArray) JSONValue.parse(String.valueOf(dataArray.get(i)));
                            if (dataItem == null || dataItem.size() < 2 || dataItem.get(0) == null || dataItem.get(1) == null) {
                                pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
                                continue;
                            }
                            short tempId = Short.parseShort(String.valueOf(dataItem.get(0)));
                            if (tempId != -1) {
                                item = ItemService.gI().createNewItem(tempId, Integer.parseInt(String.valueOf(dataItem.get(1))));
                                if (dataItem.size() > 2 && dataItem.get(2) != null) {
                                    JSONArray options = (JSONArray) JSONValue.parse(String.valueOf(dataItem.get(2)).replaceAll("\"", ""));
                                    if (options != null) {
                                        for (int j = 0; j < options.size(); j++) {
                                            if (options.get(j) == null) {
                                                continue;
                                            }
                                            JSONArray opt = (JSONArray) JSONValue.parse(String.valueOf(options.get(j)));
                                            if (opt == null || opt.size() < 2 || opt.get(0) == null || opt.get(1) == null) {
                                                continue;
                                            }
                                            addSafeItemOption(item, Integer.parseInt(String.valueOf(opt.get(0))),
                                                    Integer.parseInt(String.valueOf(opt.get(1))), player.name + " (pet)");
                                        }
                                    }
                                }
                                if (dataItem.size() > 3 && dataItem.get(3) != null) {
                                    item.createTime = Long.parseLong(String.valueOf(dataItem.get(3)));
                                }
                                if (item.template != null && item.template.id == 2132) {
                                    SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");

                                    try {
                                        Date currentDate = new Date(item.createTime);
                                        Date startDate = formatter.parse("15/03/2024");
                                        Date endDate = formatter.parse("28/03/2024");
                                        if (currentDate.compareTo(startDate) >= 0 && currentDate.compareTo(endDate) <= 0) {
                                            System.out.println("Thu hồi cải trang rồng lộn bug.");
                                            item = ItemService.gI().createItemNull();
                                        }
                                    } catch (ParseException e) {
                                    }
                                }
                                if (ItemService.gI().isOutOfDateTime(item)) {
                                    item = ItemService.gI().createItemNull();
                                }
                            } else {
                                item = ItemService.gI().createItemNull();
                            }
                            pet.inventory.itemsBody.add(item);
                        }
                    }
                    int requiredSize;
                    switch (pet.typePet) {
                        case 2: // Uub
                        case 3: // kid beer
                        case 4: // kid jiren
                            requiredSize = 10;
                            break;
                        case 5: // De Black Goku
                            requiredSize = 9;
                            break;
                        default:
                            requiredSize = 7;
                            break;
                    }
                    while (pet.inventory.itemsBody.size() < requiredSize) {
                        pet.inventory.itemsBody.add(ItemService.gI().createItemNull());
                    }
                    // data skills
                    dataArray = petSkillArr;
                    if (dataArray != null) {
                        for (int i = 0; i < dataArray.size(); i++) {
                            if (dataArray.get(i) == null) {
                                continue;
                            }
                            JSONArray skillTemp = (JSONArray) JSONValue.parse(String.valueOf(dataArray.get(i)));
                            if (skillTemp == null || skillTemp.size() < 2 || skillTemp.get(0) == null || skillTemp.get(1) == null) {
                                continue;
                            }
                            int tempId = Integer.parseInt(String.valueOf(skillTemp.get(0)));
                            byte point = Byte.parseByte(String.valueOf(skillTemp.get(1)));
                            Skill skill;
                            if (point != 0) {
                                skill = SkillUtil.createSkill(tempId, point);
                            } else {
                                skill = SkillUtil.createSkillLevel0(tempId);
                            }
                            if (skillTemp.size() > 2 && skillTemp.get(2) != null) {
                                skill.lastTimeUseThisSkill = Long.parseLong(String.valueOf(skillTemp.get(2)));
                            }
                            if (skillTemp.size() > 3 && skillTemp.get(3) != null) {
                                skill.currLevel = Short.parseShort(String.valueOf(skillTemp.get(3)));
                            }
                            if (skill.template != null) {
                                switch (skill.template.id) {
                                    case Skill.KAMEJOKO, Skill.MASENKO, Skill.ANTOMIC ->
                                        skill.coolDown = 1000;
                                }
                            }
                            pet.playerSkill.skills.add(skill);
                        }
                    }

                    int maxSkillCount = 4;
                    if (pet.typePet == 2 || pet.typePet == 3 || pet.typePet == 4) {
                        maxSkillCount = 6;
                    } else if (pet.typePet == 5) {
                        maxSkillCount = 5;
                    }
                    while (pet.playerSkill.skills.size() < maxSkillCount) {
                        pet.playerSkill.skills.add(SkillUtil.createSkillLevel0(-1));
                    }

                    // Auto-sync base stat floors for existing Đệ Black (type 5) & 3 Endgame Pets (type 2/3/4)
                    if (pet.typePet == 5) {
                        if (pet.nPoint.hpg < 700_000) pet.nPoint.hpg = 700_000;
                        if (pet.nPoint.mpg < 700_000) pet.nPoint.mpg = 700_000;
                        if (pet.nPoint.dameg < 28_000) pet.nPoint.dameg = 28_000;
                        if (pet.nPoint.defg < 1_200) pet.nPoint.defg = 1_200;
                        if (pet.nPoint.critg < 8) pet.nPoint.critg = 8;
                    } else if (pet.typePet == 2 || pet.typePet == 3 || pet.typePet == 4) {
                        if (pet.nPoint.hpg < 1_000_000) pet.nPoint.hpg = 1_000_000;
                        if (pet.nPoint.mpg < 1_000_000) pet.nPoint.mpg = 1_000_000;
                        if (pet.nPoint.dameg < 40_000) pet.nPoint.dameg = 40_000;
                        if (pet.nPoint.defg < 2_200) pet.nPoint.defg = 2_200;
                        if (pet.nPoint.critg < 15) pet.nPoint.critg = 15;
                        if (pet.nPoint.power >= 80_000_000_000L
                                && pet.playerSkill.skills.size() > 5
                                && pet.playerSkill.skills.get(4).skillId != -1
                                && pet.playerSkill.skills.get(5).skillId == -1) {
                            pet.openSkill6();
                        }
                    }

                    pet.nPoint.hp = hp;
                    pet.nPoint.mp = mp;
                    player.pet = pet;
                }
            }

            //Data bảo vệ tài khoản
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("baovetaikhoan"));
                player.mbv = Integer.parseInt(dataArray.get(0).toString());
                player.baovetaikhoan = Boolean.parseBoolean(dataArray.get(1).toString());
                player.mbvtime = Long.parseLong(dataArray.get(2).toString());
            } catch (Exception e) {
                player.mbv = 0;
                player.baovetaikhoan = false;
                player.mbvtime = System.currentTimeMillis();
            }

            // data rada card
            dataArray = (JSONArray) JSONValue.parse(rs.getString("data_card"));
            if (dataArray != null) {
                for (int i = 0; i < dataArray.size(); i++) {
                    if (!(dataArray.get(i) instanceof JSONObject obj)) {
                        continue;
                    }
                    if (obj.get("id") == null || obj.get("amount") == null || obj.get("max") == null
                            || obj.get("level") == null || obj.get("used") == null) {
                        continue;
                    }
                    JSONArray optArr = obj.get("option") != null
                            ? (JSONArray) JSONValue.parse(String.valueOf(obj.get("option"))) : null;
                    player.Cards.add(new Card(Short.parseShort(obj.get("id").toString()),
                            Byte.parseByte(obj.get("amount").toString()),
                            Byte.parseByte(obj.get("max").toString()),
                            Byte.parseByte(obj.get("level").toString()),
                            loadOptionCard(optArr),
                            Byte.parseByte(obj.get("used").toString())));
                }
                dataArray.clear();
            }

            //data PK Commeson
            player.lastPkCommesonTime = rs.getLong("lasttimepkcommeson");

            //Data BDKB
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("bandokhobau"));
                player.timesPerDayBDKB = Integer.parseInt(dataArray.get(0).toString());
                player.lastTimeJoinBDKB = Long.parseLong(dataArray.get(1).toString());
            } catch (Exception e) {
                player.timesPerDayBDKB = 0;
                player.lastTimeJoinBDKB = System.currentTimeMillis();
            }

            //Data doanh trại
            player.lastTimeJoinDT = rs.getLong("doanhtrai");

            //Data CDRD
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("conduongrandoc"));
                if (dataArray != null && dataArray.size() >= 3) {
                    player.joinCDRD = Boolean.parseBoolean(dataArray.get(0).toString());
                    player.lastTimeJoinCDRD = Long.parseLong(dataArray.get(1).toString());
                    player.talkToThuongDe = Boolean.parseBoolean(dataArray.get(2).toString());
                    player.talkToThanMeo = dataArray.size() > 3 && Boolean.parseBoolean(dataArray.get(3).toString());
                } else {
                    player.joinCDRD = false;
                    player.lastTimeJoinCDRD = 0;
                    player.talkToThuongDe = false;
                    player.talkToThanMeo = false;
                }
                if (player.clan == null || player.clan.ConDuongRanDoc == null || player.lastTimeJoinCDRD != player.clan.lastTimeOpenConDuongRanDoc) {
                    player.joinCDRD = false;
                    player.talkToThuongDe = false;
                    player.talkToThanMeo = false;
                }
            } catch (Exception e) {
                player.joinCDRD = false;
                player.lastTimeJoinCDRD = 0;
                player.talkToThuongDe = false;
                player.talkToThanMeo = false;
            }

            // Sư phụ không tấn công
            try {
                player.doesNotAttack = rs.getBoolean("masterDoesNotAttack");
                player.lastTimePlayerNotAttack = System.currentTimeMillis();
            } catch (Exception e) {
                player.doesNotAttack = false;
                player.lastTimePlayerNotAttack = System.currentTimeMillis();
            }

            //data Nhận Thỏi Vàng
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("nhanthoivang"));
                player.danhanthoivang = Boolean.parseBoolean(dataArray.get(0).toString());
                player.lastRewardGoldBarTime = Long.parseLong(dataArray.get(1).toString());
            } catch (Exception e) {
                player.danhanthoivang = false;
                player.lastRewardGoldBarTime = 0;
            }

            //data Rương gỗ
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("ruonggo"));
                player.levelWoodChest = Integer.parseInt(dataArray.get(0).toString());
                player.goldChallenge = Long.parseLong(dataArray.get(1).toString());
                player.rubyChallenge = Long.parseLong(dataArray.get(2).toString());
                player.lastTimeRewardWoodChest = Long.parseLong(dataArray.get(3).toString());
                player.lastTimePKDHVT23 = Long.parseLong(dataArray.get(4).toString());
            } catch (Exception e) {
                player.levelWoodChest = 0;
                player.goldChallenge = 50000000;
                player.rubyChallenge = 100;
                player.lastTimeRewardWoodChest = System.currentTimeMillis();
                player.lastTimePKDHVT23 = 0;
            }

            //data Siêu Thần Thủy
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("sieuthanthuy"));
                player.winSTT = Boolean.parseBoolean(dataArray.get(0).toString());
                player.lastTimeWinSTT = Long.parseLong(dataArray.get(1).toString());
                player.callBossPocolo = Boolean.parseBoolean(dataArray.get(2).toString());
            } catch (Exception e) {
            }

            //data Võ đài sinh tử
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("vodaisinhtu"));
                player.haveRewardVDST = Boolean.parseBoolean(dataArray.get(0).toString());
                player.thoiVangVoDaiSinhTu = Integer.parseInt(dataArray.get(1).toString());
                player.lastTimePKVoDaiSinhTu = Long.parseLong(dataArray.get(2).toString());
                player.timePKVDST = Long.parseLong(dataArray.get(3).toString());
            } catch (Exception e) {
            }

            //Thời gian gọi rồng
            player.lastTimeShenronAppeared = rs.getLong("rongxuong");

            int evPoint = rs.getInt("event_point");
            player.event.setEventPoint(evPoint);

            //data item event
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("data_item_event"));
                player.itemEvent.remainingTVGSCount = parseItemTimeInt(dataArray, 0);
                player.itemEvent.lastTVGSTime = parseItemTimeLong(dataArray, 1);
                player.itemEvent.remainingHHCount = parseItemTimeInt(dataArray, 2);
                player.itemEvent.lastHHTime = parseItemTimeLong(dataArray, 3);
                player.itemEvent.remainingBNCount = parseItemTimeInt(dataArray, 4);
                player.itemEvent.lastBNTime = parseItemTimeLong(dataArray, 5);
                player.itemEvent.remainingBanhQuyCount = parseItemTimeInt(dataArray, 6);
                player.itemEvent.lastItemBanhQuy = parseItemTimeLong(dataArray, 7);
                player.itemEvent.remainingKeoNguoiTuyetCount = parseItemTimeInt(dataArray, 8);
                player.itemEvent.lastItemKeoNguoiTuyet = parseItemTimeLong(dataArray, 9);
                player.itemEvent.remainingCaTuyetCount = parseItemTimeInt(dataArray, 10);
                player.itemEvent.lastItemCaTuyet = parseItemTimeLong(dataArray, 11);
                player.itemEvent.remainingChuongDongCount = parseItemTimeInt(dataArray, 12);
                player.itemEvent.lastItemChuongDong = parseItemTimeLong(dataArray, 13);
                player.itemEvent.remainingKeoDuongCount = parseItemTimeInt(dataArray, 14);
                player.itemEvent.lastItemKeoDuong = parseItemTimeLong(dataArray, 15);
            } catch (Exception e) {
                player.itemEvent.remainingTVGSCount = 0;
                player.itemEvent.lastTVGSTime = 0;
                player.itemEvent.remainingHHCount = 0;
                player.itemEvent.lastHHTime = 0;
                player.itemEvent.remainingBNCount = 0;
                player.itemEvent.lastBNTime = 0;
                player.itemEvent.remainingBanhQuyCount = 0;
                player.itemEvent.lastItemBanhQuy = 0;
                player.itemEvent.remainingCaTuyetCount = 0;
                player.itemEvent.lastItemCaTuyet = 0;
                player.itemEvent.remainingChuongDongCount = 0;
                player.itemEvent.lastItemChuongDong = 0;
                player.itemEvent.remainingKeoDuongCount = 0;
                player.itemEvent.lastItemKeoDuong = 0;
                player.itemEvent.remainingKeoNguoiTuyetCount = 0;
                player.itemEvent.lastItemKeoNguoiTuyet = 0;
            }
            //data luyện tập
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("data_luyentap"));
                player.levelLuyenTap = Integer.parseInt(dataArray.get(0).toString());
                player.dangKyTapTuDong = Boolean.parseBoolean(dataArray.get(1).toString());
                player.mapIdDangTapTuDong = Integer.parseInt(dataArray.get(2).toString());
                player.tnsmLuyenTap = Integer.parseInt(dataArray.get(3).toString());
                player.lastTimeOffline = Long.parseLong(dataArray.get(4).toString());
                if (dataArray.size() > 5) {
                    player.traning.setTop(Integer.parseInt(dataArray.get(5).toString()));
                    player.traning.setTime(Integer.parseInt(dataArray.get(6).toString()));
                    player.traning.setLastTime(Long.parseLong(dataArray.get(7).toString()));
                    player.traning.setLastTop(Integer.parseInt(dataArray.get(8).toString()));
                    player.traning.setLastRewardTime(Long.parseLong(dataArray.get(9).toString()));
                }
            } catch (Exception e) {
                player.levelLuyenTap = 0;
                player.dangKyTapTuDong = false;
                player.mapIdDangTapTuDong = -1;
                player.tnsmLuyenTap = 0;
                player.lastTimeOffline = System.currentTimeMillis();
            }

            //data nhiệm vụ bang hàng ngày
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("data_clan_task"));
                if (dataArray != null && dataArray.size() >= 6 && dataArray.get(1) != null) {
                    String format = "dd-MM-yyyy";
                    long receivedTime = Long.parseLong(String.valueOf(dataArray.get(1)));
                    Date date = new Date(receivedTime);
                    if (TimeUtil.formatTime(date, format).equals(TimeUtil.formatTime(new Date(), format))) {
                        player.playerTask.clanTask.template = TaskService.gI().getClanTaskTemplateById(Integer.parseInt(String.valueOf(dataArray.get(0))));
                        player.playerTask.clanTask.count = Integer.parseInt(String.valueOf(dataArray.get(2)));
                        player.playerTask.clanTask.maxCount = Integer.parseInt(String.valueOf(dataArray.get(3)));
                        player.playerTask.clanTask.leftTask = Integer.parseInt(String.valueOf(dataArray.get(4)));
                        player.playerTask.clanTask.level = Integer.parseInt(String.valueOf(dataArray.get(5)));
                        player.playerTask.clanTask.receivedTime = receivedTime;
                    }
                }
            } catch (Exception e) {
            }

            // data vip
            String dataVipString = rs.getString("data_vip");
            dataArray = null;

            try {
                if (dataVipString != null && !dataVipString.isEmpty()) {
                    dataArray = (JSONArray) JSONValue.parse(dataVipString);
                }
                if (dataArray == null) {
                    player.timesPerDayCuuSat = 0;
                    player.lastTimeCuuSat = 0L;
                    player.nhanDeTuNangVIP = false;
                    player.nhanVangNangVIP = false;
                    player.nhanSKHVIP = false;
                    player.vip = 0;
                    player.timevip = 0L;
                    player.vipPurchaseCount = 0;
                    //   System.err.println("DEBUG: data_vip is null or empty, initializing with default values for player " + player.name);
                } else {
                    player.timesPerDayCuuSat = Integer.parseInt(String.valueOf(dataArray.get(0)));
                    player.lastTimeCuuSat = Long.parseLong(String.valueOf(dataArray.get(1)));
                    player.nhanDeTuNangVIP = Boolean.parseBoolean(String.valueOf(dataArray.get(2)));
                    player.nhanVangNangVIP = Boolean.parseBoolean(String.valueOf(dataArray.get(3)));
                    if (dataArray.size() > 7) {
                        player.nhanSKHVIP = Boolean.parseBoolean(String.valueOf(dataArray.get(4)));
                        player.vip = Byte.parseByte(dataArray.get(5).toString());
                        player.timevip = Long.parseLong(String.valueOf(dataArray.get(6)).toString());
                        player.vipPurchaseCount = Integer.parseInt(String.valueOf(dataArray.get(7)));
                    } else {
                        //   System.err.println("DEBUG: data_vip for player " + player.name + " is old format (size " + dataArray.size() + "), initializing new fields with default values.");
                        player.nhanSKHVIP = false;
                        player.vipPurchaseCount = 0;
                    }
                }

            } catch (Exception e) {
                //  System.err.println("Lỗi khi đọc data_vip cho player " + player.name + ": " + e.getMessage());
                player.timesPerDayCuuSat = 0;
                player.lastTimeCuuSat = 0L;
                player.nhanDeTuNangVIP = false;
                player.nhanVangNangVIP = false;
                player.nhanSKHVIP = false;
                player.vip = 0;
                player.timevip = 0L;
                player.vipPurchaseCount = 0;
            }

            try {
                String rawDataEvent = rs.getString("data_event");
                dataArray = (rawDataEvent != null && !rawDataEvent.isEmpty())
                        ? (JSONArray) JSONValue.parse(rawDataEvent) : null;

                if (dataArray != null && dataArray.size() >= 10) {
                    player.eventPointType1 = Integer.parseInt(String.valueOf(dataArray.get(0)));
                    player.eventPointType2 = Integer.parseInt(String.valueOf(dataArray.get(1)));
                    player.eventPointType3 = Integer.parseInt(String.valueOf(dataArray.get(2)));
                    player.eventPointType4 = Integer.parseInt(String.valueOf(dataArray.get(3)));
                    player.eventPointType5 = Integer.parseInt(String.valueOf(dataArray.get(4)));
                    player.eventPointType6 = Integer.parseInt(String.valueOf(dataArray.get(5)));

                    // Gán giá trị cho các biến boolean kiểm tra phần thưởng
                    player.checkDailyReward = Boolean.parseBoolean(String.valueOf(dataArray.get(6)));
                    player.checkTopReward1 = Boolean.parseBoolean(String.valueOf(dataArray.get(7)));
                    player.checkTopReward2 = Boolean.parseBoolean(String.valueOf(dataArray.get(8)));
                    player.checkTopReward3 = Boolean.parseBoolean(String.valueOf(dataArray.get(9)));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
            try {
                String rawLearnSkill = rs.getString("LearnSkill");
                dataArray = (rawLearnSkill != null && !rawLearnSkill.isEmpty())
                        ? (JSONArray) JSONValue.parse(rawLearnSkill) : null;
                if (dataArray != null && dataArray.size() >= 3) {
                    player.LearnSkill.Time = Long.parseLong(String.valueOf(dataArray.get(0)));
                    player.LearnSkill.ItemTemplateSkillId = Short.parseShort(String.valueOf(dataArray.get(1)));
                    player.LearnSkill.Potential = Integer.parseInt(String.valueOf(dataArray.get(2)));
                }
            } catch (Exception e) {
            }
            //data super rank
            SuperRankDAO.loadData(player);

            if (Util.isAfterMidnight(player.superRank.lastPKTime)) {
                if (player.superRank.ticket < 3) {
                    player.superRank.ticket++;
                }
                player.superRank.lastPKTime = System.currentTimeMillis();
            }

            //data achievement
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("data_achievement"));
                for (int i = 0; i < Manager.ACHIEVEMENT_TEMPLATE.size(); i++) {
                    AchievementQuest aq;
                    if (i < dataArray.size()) {
                        JSONArray data = (JSONArray) JSONValue.parse(dataArray.get(i).toString());
                        aq = new AchievementQuest(Long.parseLong(data.get(0).toString()), Boolean.parseBoolean(data.get(1).toString()));
                    } else {
                        aq = new AchievementQuest(0, false);
                    }
                    player.achievement.add(aq);
                }
                dataArray.clear();
            } catch (Exception e) {
            }

            //Giftcode
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("giftcode"));
                for (Object code : dataArray) {
                    player.giftCode.add((String) code);
                }
                dataArray.clear();
            } catch (Exception e) {
            }
            try {
                player.firstTimeLogin = rs.getTimestamp("firstTimeLogin");
            } catch (Exception e) {
            }
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("BoughtSkill"));
                for (Object idSkill : dataArray) {
                    player.BoughtSkill.add(((Long) idSkill).intValue());
                }
                dataArray.clear();
            } catch (Exception e) {
                Logger.log(e.toString());
            }
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("dataBadges"));

                for (int i = 0; i < dataArray.size(); i++) {
                    JSONObject obj = (JSONObject) dataArray.get(i);

                    int idBadges = Integer.parseInt(obj.get("idBadGes").toString());
                    long timeOfUseBadges = Long.parseLong(obj.get("timeofUseBadges").toString());
                    boolean isUse = Boolean.parseBoolean(String.valueOf(obj.get("isUse")));

                    player.dataBadges.add(new BadgesData(idBadges, timeOfUseBadges, isUse));
                }
                dataArray.clear();
            } catch (Exception ex) {
            }

            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("dataTaskBadges"));

                for (int i = 0; i < dataArray.size(); i++) {
                    JSONObject obj = (JSONObject) dataArray.get(i);

                    BadgesTask data = new BadgesTask();
                    data.id = Integer.parseInt(obj.get("id").toString());
                    data.count = Integer.parseInt(obj.get("count").toString());
                    data.countMax = Integer.parseInt(obj.get("countMax").toString());
                    data.idBadgesReward = Integer.parseInt(obj.get("idBadgesReward").toString());
                    player.dataTaskBadges.add(data);
                }
                dataArray.clear();
            } catch (Exception ex) {
                BadgesTaskService.createAndResetTask(player);
            }
            try {
                dataArray = (JSONArray) JSONValue.parse(rs.getString("dailyGift"));
                if (dataArray.size() < 2) {
                    DailyGiftService.addAndReset(player);
                } else {
                    for (int i = 0; i < dataArray.size(); i++) {
                        JSONObject obj = (JSONObject) dataArray.get(i);
                        DailyGiftData data = new DailyGiftData();
                        data.id = Byte.parseByte(obj.get("id").toString());
                        data.daNhan = Boolean.parseBoolean(obj.get("daNhan").toString());
                        player.dailyGiftData.add(data);
                    }
                }
                dataArray.clear();
            } catch (Exception ex) {
                DailyGiftService.addAndReset(player);
            }
            // Data KOL
            try {
                String kolJson = rs.getString("nhiem_vu_kol");
                if (kolJson != null && !kolJson.isEmpty()) {
                    KOLProgressData kolData = new Gson().fromJson(kolJson, KOLProgressData.class);
                    if (kolData != null) {
                        player.kolQuestStage = kolData.kolQuestStage;
                        player.kolVIPQuestStage = kolData.kolVIPQuestStage;
                        player.destronGas70CompletionCount = kolData.destronGas70CompletionCount;
                        player.martialArtsTournamentWins = kolData.martialArtsTournamentWins;
                        player.dailySuperHardQuestCompletionCount = kolData.dailySuperHardQuestCompletionCount;
                        player.bossBabyDefeatParticipationCount = kolData.bossBabyDefeatParticipationCount;
                        player.monsterKillCountAutoTrain = (int) kolData.monsterKillCountAutoTrain;
                    } else {
                        throw new Exception("kolData null");
                    }
                }
            } catch (Exception e) {
                System.err.println("Lỗi khi đọc dữ liệu KOL từ database cho player: " + e.getMessage());
                e.printStackTrace();
                player.kolQuestStage = 1;
                player.kolVIPQuestStage = 1;
                player.destronGas70CompletionCount = 0;
                player.martialArtsTournamentWins = 0;
                player.dailySuperHardQuestCompletionCount = 0;
                player.bossBabyDefeatParticipationCount = 0;
                player.monsterKillCountAutoTrain = 0;
            }

            PlayerService.gI().dailyLogin(player);// RESET DATA KHI QUA 12H ĐÊM
            PlayerAuraPrefsDAO.load(player);
            services.DivineAscensionService.gI().onPlayerLogin(player);
            if (player.getSession() != null && player.getSession().actived && player.getSession().vnd < 0) {
                player.getSession().actived = false;
                player.getSession().vnd = 0;
            }
            player.nPoint.hp = hasDataPoint ? plHp : Math.max(1, player.nPoint.hpg);
            player.nPoint.mp = hasDataPoint ? plMp : Math.max(0, player.nPoint.mpg);
            player.idMark.setLoadedAllDataPlayer(true);
        } catch (Exception e) {
            if (player != null) {
                player.dispose();
                player = null;
            }
            e.printStackTrace();
        }
        return player;
    }

    private static long parseItemTimeLong(JSONArray arr, int index) {
        if (arr == null || arr.size() <= index || arr.get(index) == null) {
            return 0L;
        }
        return Math.max(0L, Long.parseLong(String.valueOf(arr.get(index))));
    }

    private static int parseItemTimeInt(JSONArray arr, int index) {
        if (arr == null || arr.size() <= index || arr.get(index) == null) {
            return 0;
        }
        return Integer.parseInt(String.valueOf(arr.get(index)));
    }

    public static List<OptionCard> loadOptionCard(JSONArray json) {
        List<OptionCard> ops = new ArrayList<>();
        if (json == null) {
            return ops;
        }
        try {
            for (Object o : json) {
                if (o instanceof JSONObject ob && ob.get("id") != null && ob.get("param") != null && ob.get("active") != null) {
                    ops.add(new OptionCard(Integer.parseInt(ob.get("id").toString()), Integer.parseInt(ob.get("param").toString()), Byte.parseByte(ob.get("active").toString())));
                }
            }
        } catch (NumberFormatException e) {
        }
        return ops;
    }
}
