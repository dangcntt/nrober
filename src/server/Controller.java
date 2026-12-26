package server;

import services.PlayerService;
import services.IntrinsicService;
import database.SuperRankDAO;
import boss.Boss;
import boss.Boss_Manager.BossManager;
import consts.ConstAchievement;
import services.ClanService;
import services.ChatGlobalService;
import services.SubMenuService;
import services.Service;
import services.FlagBagService;
import services.ItemTimeService;
import services.SkillService;
import map.service.NpcService;
import services.TaskService;
import map.service.ItemMapService;
import services.FriendAndEnemyService;
import data.LocalManager;
import consts.ConstIgnoreName;
import consts.ConstMap;
import utils.Util;
import data.DataGame;
import network.MySession;
import java.io.IOException;
import map.service.ChangeMapService;
import services_func.UseItem;
import services_func.Input;
import consts.ConstNpc;
import consts.ConstTask;
import data.ItemData;
import database.PlayerDAO;
import radar.Card;
import services.RadarService;
import map.service.NpcManager;
import player.Player;
import matches.PVPService;
import services.AchievementService;
import shop.ShopService;
import interfaces.IMessageHandler;
import network.Message;
import interfaces.ISession;
import services_dungeon.BlackBallWarService;
import matches.dai_hoi_vo_thuat.SuperRankService;
import services_dungeon.TrainingService;
import map.service.MapService;
import combine.CombineService;
import services_func.LuckyRound;
import services_func.TransactionService;
import skill.Skill;
import utils.Logger;
import data.LocalResultSet;
import event.EventManager;
import shop_ky_gui.ConsignShopService;

/**
 *
 * @author By beardev
 * 
 */

public class Controller implements IMessageHandler {

    private static final long ERROR_LOG_INTERVAL_MS = 10_000L;
    private static final long RES_CLEANUP_INTERVAL_MS = 120_000L;
    private static final long RES_STALE_SESSION_MS = 600_000L;
    private static final int RES_CLEANUP_SIZE_THRESHOLD = 1024;
    private final java.util.concurrent.ConcurrentHashMap<Integer, Long> lastErrorLogByCmd = new java.util.concurrent.ConcurrentHashMap<>();
    private final java.util.concurrent.ConcurrentHashMap<Long, ResSessionBuckets> resourceBuckets = new java.util.concurrent.ConcurrentHashMap<>();
    private volatile long lastResCleanupMs = System.currentTimeMillis();

    private static final class ResTokenBucket {
        private final double refillPerSec;
        private final double capacity;
        private double tokens;
        private long lastRefillNs;

        ResTokenBucket(double refillPerSec, double capacity, long nowNs) {
            this.refillPerSec = refillPerSec;
            this.capacity = capacity;
            this.tokens = capacity;
            this.lastRefillNs = nowNs;
        }

        synchronized boolean tryConsume(long nowNs) {
            double elapsedSec = Math.max(0.0, (nowNs - lastRefillNs) / 1_000_000_000.0);
            if (elapsedSec > 0.0) {
                tokens = Math.min(capacity, tokens + elapsedSec * refillPerSec);
                lastRefillNs = nowNs;
            }
            if (tokens >= 1.0) {
                tokens -= 1.0;
                return true;
            }
            return false;
        }
    }

    private static final class ResSessionBuckets {
        final java.util.concurrent.ConcurrentHashMap<Integer, ResTokenBucket> buckets = new java.util.concurrent.ConcurrentHashMap<>();
        volatile long lastSeenMs = System.currentTimeMillis();
    }

    private static double[] resourceRuleFor(int cmd, int sub) {
        switch (cmd) {
            case -74: // Resource size / zip download
                return new double[]{1.0, 12.0};
            case -87: // Update data
            case -111: // Image version list
                return new double[]{0.5, 8.0};
            case -67: // Icons (generous for cold-cache initial login sync)
                return new double[]{80.0, 300.0};
            case 66: // Images by name
                return new double[]{50.0, 200.0};
            case -32: // Item background template
                return new double[]{40.0, 150.0};
            case 11: // Mob template
                return new double[]{30.0, 100.0};
            case -28: // messageNotMap resource subs
                if (sub == 6 || sub == 7 || sub == 8) {
                    return new double[]{0.5, 8.0};
                }
                if (sub == 10) {
                    return new double[]{15.0, 50.0};
                }
                return null;
            default:
                return null;
        }
    }

    /**
     * Checks both CommandRateLimiter (in case centralized rules exist) and local
     * per-session buckets for unauthenticated resource-download packets (CommandRateLimiter.ruleFor
     * currently returns null for these cmds).
     */
    private boolean allowResourcePacket(MySession session, int cmd, int sub) {
        if (session == null) {
            return false;
        }
        long sessionId = session.getID();
        if (!CommandRateLimiter.gI().allow(sessionId, cmd, sub)) {
            return false;
        }
        double[] rule = resourceRuleFor(cmd, sub);
        if (rule == null) {
            return true;
        }
        long nowMs = System.currentTimeMillis();
        if (resourceBuckets.size() > RES_CLEANUP_SIZE_THRESHOLD && (nowMs - lastResCleanupMs) > RES_CLEANUP_INTERVAL_MS) {
            long cutoff = nowMs - RES_STALE_SESSION_MS;
            resourceBuckets.entrySet().removeIf(e -> e.getValue().lastSeenMs < cutoff);
            lastResCleanupMs = nowMs;
        }
        int bucketKey = (cmd == -28 && sub >= 0) ? (-28000 - (sub & 0xFF)) : cmd;
        ResSessionBuckets sb = resourceBuckets.computeIfAbsent(sessionId, k -> new ResSessionBuckets());
        sb.lastSeenMs = nowMs;
        long nowNs = System.nanoTime();
        ResTokenBucket bucket = sb.buckets.computeIfAbsent(bucketKey, k -> new ResTokenBucket(rule[0], rule[1], nowNs));
        return bucket.tryConsume(nowNs);
    }

    private void logMessageError(int cmd, Player player, Exception e) {
        long now = System.currentTimeMillis();
        boolean[] shouldLog = {false};
        lastErrorLogByCmd.compute(cmd, (k, last) -> {
            if (last == null || now - last >= ERROR_LOG_INTERVAL_MS) {
                shouldLog[0] = true;
                return now;
            }
            return last;
        });
        if (shouldLog[0]) {
            Logger.logException(Controller.class, e);
            Logger.errorln("Lỗi function: 'onMessage'\n");
            Logger.errorln("Lỗi controller message command: " + cmd + (player != null ? (" | player=" + player.name) : "") + "\n");
        }
    }

    private static Controller instance;

    public static Controller gI() {
        if (instance == null) {
            instance = new Controller();
        }
        return instance;
    }

    @Override
    public void onMessage(ISession s, Message _msg) {
        long st = System.currentTimeMillis();
        if (!(s instanceof MySession) || _msg == null) {
            if (_msg != null) {
                _msg.cleanup();
                _msg.dispose();
            }
            return;
        }
        MySession _session = (MySession) s;
        Player player = null;
        try {
            player = _session.player;
            byte cmd = _msg.command;
            switch (cmd) {
                case -100:
                    if (player == null) {
                        return;
                    }
                    if (TransactionService.gI().check(player)) {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                        return;
                    }
                    if (player.baovetaikhoan) {
                        Service.gI().sendThongBao(player, "Chức năng bảo vệ đã được bật. Bạn vui lòng kiểm tra lại");
                        return;
                    }
                    byte action = _msg.reader().readByte();
                    switch (action) {
                        case 0:
                            short idItem = _msg.reader().readShort();
                            byte moneyType = _msg.reader().readByte();
                            int money = _msg.reader().readInt();
                            int quantity;
                            if (player.getSession() != null && player.getSession().version >= 220) {
                                quantity = _msg.reader().readInt();
                            } else {
                                quantity = _msg.reader().readByte();
                            }
                            if (money < 0) {
                                Service.gI().sendThongBao(player, "Giá không hợp lệ");
                                break;
                            }
                            if (quantity > 0) {
                                ConsignShopService.gI().KiGui(player, idItem, money, moneyType, quantity);
                            }
                            break;
                        case 1:
                        case 2:
                            idItem = _msg.reader().readShort();
                            ConsignShopService.gI().claimOrDel(player, action, idItem);
                            break;
                        case 3:
                            idItem = _msg.reader().readShort();
                            _msg.reader().readByte();
                            _msg.reader().readInt();
                            ConsignShopService.gI().buyItem(player, idItem);
                            break;
                        case 4:
                            moneyType = _msg.reader().readByte();
                            money = _msg.reader().readByte();
                            ConsignShopService.gI().openShopKyGui(player, moneyType, money);
                            break;
                        case 5:
                            idItem = _msg.reader().readShort();
                            ConsignShopService.gI().upItemToTop(player, idItem);
                            break;
                        default:
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                            break;
                    }
                    break;

                case 127:
                    if (player != null) {
                        byte actionRadar = _msg.reader().readByte();
                        switch (actionRadar) {
                            case 0:
                                RadarService.gI().sendRadar(player, player.Cards);
                                break;
                            case 1:
                                short idC = _msg.reader().readShort();
                                Card card = player.Cards.stream().filter(r -> r != null && r.Id == idC).findFirst().orElse(null);
                                if (card != null) {
                                    if (card.Level == 0) {
                                        return;
                                    }
                                    if (card.Used == 0) {
                                        if (player.Cards.stream().anyMatch(c -> c != null && c.Used == 1)) {
                                            Service.gI().sendThongBao(player, "Số thẻ sử dụng đã đạt tối đa");
                                            return;
                                        }
                                        card.Used = 1;
                                    } else {
                                        card.Used = 0;
                                    }
                                    RadarService.gI().Radar1(player, idC, card.Used);
                                    Service.gI().point(player);
                                }
                                break;
                        }
                    }
                    break;
                case -105:
                    if (player != null) {
                        if (player.type == 0 && player.maxTime == 30) {
                            ChangeMapService.gI().changeMapBySpaceShip(player, 102, -1, Util.nextInt(60, 200));
                            if (player.idMark != null) {
                                player.idMark.setGotoFuture(false);
                            }
                        } else if (player.type == 1 && player.maxTime == 5) {
                            if (player.idMark != null && player.idMark.isGoToBDKB()) {
                                ChangeMapService.gI().changeMap(player, MapService.gI().getMapCanJoin(player, 135, -1), 35, 35);
                                player.idMark.setGoToBDKB(false);
                            }
                        } else if (player.type == 2 && player.maxTime == 5) {
                            if (player.zone == null || player.zone.map == null) {
                                break;
                            }
                            if (MapService.gI().isMapHanhTinhThucVat(player.zone.map.mapId)) {
                                ChangeMapService.gI().changeMap(player, 80, -1, -1, 5);
                            } else {
                                ChangeMapService.gI().changeMap(player, 160, -1, -1, 5);
                            }
                        } else if (player.type == 3 && player.maxTime == 5) {
                            if (player.idMark != null && player.idMark.getZoneKhiGasHuyDiet() != null) {
                                ChangeMapService.gI().changeMap(player, player.idMark.getZoneKhiGasHuyDiet(), player.idMark.getXMapKhiGasHuyDiet(), player.idMark.getYMapKhiGasHuyDiet());
                                player.idMark.setZoneKhiGasHuyDiet(null);
                            }
                        } else if (player.type == 4 && player.maxTime == 5) {
                            if (player.idMark != null && player.idMark.isGoToKGHD()) {
                                ChangeMapService.gI().changeMap(player, MapService.gI().getMapCanJoin(player, 149, -1), 100 + (Util.nextInt(-10, 10)), 336);
                                player.idMark.setGoToKGHD(false);
                            }
                        } else if (player.type == 5 && player.maxTime == 5) {
                            if (player.idMark != null && player.idMark.isGoToGiuMa()
                                    && player.nPoint != null
                                    && player.nPoint.power >= 40_000_000_000L) {
                                player.idMark.setGoToGiuMa(false);
                                ChangeMapService.gI().changeMap(player, MapService.gI().getMapCanJoin(player, 156, -1), 100 + (Util.nextInt(-10, 10)), 336);
                                player.type = -1;
                                player.maxTime = -1;
                            }
                        }
                    }
                    break;
                case 42:
//                    //Đăng ký tài khoản nhanh
//                    Service.gI().regisAccount(_session, _msg);
//                    break;
                case -127:
                    if (player != null) {
                        LuckyRound.gI().readOpenBall(player, _msg);
                    }
                    break;
                case -125:
                    if (player != null) {
                        Input.gI().doInput(player, _msg);
                    }
                    break;
                case 112:
                    if (player != null) {
                        IntrinsicService.gI().showMenu(player);
                    }
                    break;
                case -34:
                    if (player != null) {
                        switch (_msg.reader().readByte()) {
                            case 1:
                                player.magicTree.openMenuTree();
                                break;
                            case 2:
                                player.magicTree.loadMagicTree();
                                break;
                        }
                    }
                    break;
                case -99:
                    if (player != null) {
                        FriendAndEnemyService.gI().controllerEnemy(player, _msg);
                    }
                    break;
                case 18:
                    if (player != null) {
                        player.changeMapVIP = true;
                        FriendAndEnemyService.gI().goToPlayerWithYardrat(player, _msg);
                    }
                    break;
                case -72:
                    if (player != null) {
                        FriendAndEnemyService.gI().chatPrivate(player, _msg);
                    }
                    break;
                case -80:
                    if (player != null) {
                        FriendAndEnemyService.gI().controllerFriend(player, _msg);
                    }
                    break;
                case -59:
                    if (player != null) {
                        if (player.baovetaikhoan) {
                            Service.gI().sendThongBao(player, "Chức năng bảo vệ đã được bật. Bạn vui lòng kiểm tra lại");
                            return;
                        }
                        PVPService.gI().controllerThachDau(player, _msg);
                    }
                    break;
                case -86:
                    if (player != null) {
                        TransactionService.gI().controller(player, _msg);
                    }
                    break;
                case -107:
                    if (player != null) {
                        Service.gI().showInfoPet(player);
                    }
                    break;
                case -108:
                    if (player != null && player.pet != null) {
                        player.pet.changeStatus(_msg.reader().readByte());
                    }
                    break;
                case 6: //buy item
                    if (player != null && !Maintenance.isRunning) {
                        if (TransactionService.gI().check(player)) {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                            return;
                        }
                        if (player.baovetaikhoan) {
                            Service.gI().sendThongBao(player, "Chức năng bảo vệ đã được bật. Bạn vui lòng kiểm tra lại");
                            return;
                        }
                        byte typeBuy = _msg.reader().readByte();
                        int tempId = _msg.reader().readShort();
//                        int quantity = 0;
//                        try {
//                            quantity = _msg.reader().readShort();
//                        } catch (Exception e) {
//                        }
                        ShopService.gI().takeItem(player, typeBuy, tempId);
                    }
                    break;
                case 7: //sell item
                    if (player != null && !Maintenance.isRunning) {
                        if (TransactionService.gI().check(player)) {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                            return;
                        }
                        if (player.baovetaikhoan) {
                            Service.gI().sendThongBao(player, "Chức năng bảo vệ đã được bật. Bạn vui lòng kiểm tra lại");
                            return;
                        }
                        action = _msg.reader().readByte();
                        if (action == 0) {
                            ShopService.gI().showConfirmSellItem(player, _msg.reader().readByte(),
                                    _msg.reader().readShort());
                        } else {
                            ShopService.gI().sellItem(player, _msg.reader().readByte(),
                                    _msg.reader().readShort());
                        }
                    }
                    break;
                case 29:
                    if (player != null) {
                        ChangeMapService.gI().openZoneUI(player);
                    }
                    break;
                case 21:
                    if (player != null) {
                        int zoneId = _msg.reader().readByte();
                        ChangeMapService.gI().changeZone(player, zoneId);
                    }
                    break;
                case -71:
                    if (player != null) {
                        if (TransactionService.gI().check(player)) {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                            return;
                        }
                        ChatGlobalService.gI().chat(player, _msg.reader().readUTF());
                    }
                    break;
                case -79:
                    if (player != null) {
                        Service.gI().getPlayerMenu(player, _msg.reader().readInt());
                    }
                    break;
                case -113:
                    if (player != null) {
                        for (int i = 0; i < 10; i++) {
                            try {
                                player.playerSkill.skillShortCut[i] = _msg.reader().readByte();
                            } catch (IOException e) {
                                player.playerSkill.skillShortCut[i] = -1;
                            }
                        }
                        player.playerSkill.sendSkillShortCut();
                    }
                    break;
                case -101:
                    login2(_session, _msg);
                    break;
                case -103:
                    if (player != null) {
                        byte act = _msg.reader().readByte();
                        switch (act) {
                            case 0 ->
                                Service.gI().openFlagUI(player);
                            case 1 ->
                                Service.gI().chooseFlag(player, _msg.reader().readByte());
                        }
                    }
                    break;
                case -7:
                    if (player != null) {
                        if (player.isDie()) {
                            Service.gI().charDie(player);
                            return;
                        }
                        if (player.effectSkill.isHaveEffectSkill()) {
                            return;
                        }
                        int toX = player.location.x;
                        int toY = player.location.y;
                        try {
                            byte b = _msg.reader().readByte();
                            toX = _msg.reader().readShort();
                            try {
                                toY = _msg.reader().readShort();
                            } catch (IOException ex) {
                            }
                            if (player.zone != null && player.zone.map != null
                                    && MapService.gI().isMapBlackBallWar(player.zone.map.mapId)
                                    && Util.getDistance(player.location.x, player.location.y, toX, toY) > 500) {
                                return;
                            }
                            if (b == 1) {
                                AchievementService.gI().checkDoneTaskFly(player, player.location.x - toX);
                            }
                        } catch (IOException e) {
                        }
                        PlayerService.gI().playerMove(player, toX, toY);
                    }
                    break;
                case -74:
                    if (!allowResourcePacket(_session, -74, -1)) {
                        break;
                    }
                    String ip = _session.ipAddress;
                    Logger.warning("Dia chi " + ip + " dang tai du lieu\n");
                    byte type = _msg.reader().readByte();
                    if (type == 1) {
                        DataGame.sendSizeRes(_session);
                    } else if (type == 2) {
                        DataGame.sendRes(_session);
                    }
                    break;
                case -81:
                    if (player != null) {
                        try {
                            _msg.reader().readByte();
                            int len = _msg.reader().readUnsignedByte();
                            if (len > 20) {
                                break;
                            }
                            int[] indexItem = new int[len];
                            for (int i = 0; i < indexItem.length; i++) {
                                indexItem[i] = _msg.reader().readUnsignedByte();
                            }
                            CombineService.gI().showInfoCombine(player, indexItem);
                        } catch (IOException e) {
                        }
                    }
                    break;
                case -87:
                    if (!allowResourcePacket(_session, -87, -1)) {
                        break;
                    }
                    DataGame.updateData(_session);
                    break;
                case -67:
                    if (!allowResourcePacket(_session, -67, -1)) {
                        break;
                    }
                    int id = _msg.reader().readInt();
                    DataGame.sendIcon(_session, id);
                    break;
                case 66:
                    if (!allowResourcePacket(_session, 66, -1)) {
                        break;
                    }
                    DataGame.sendImageByName(_session, _msg.reader().readUTF());
                    break;
                case -66:
                    if (player != null) {
                        int effId = _msg.reader().readShort();
                        int idT = effId;
                        if (player.zone == null || player.zone.map == null) {
                            break;
                        }
                        int shenronType = player.zone.shenronType;
                        if (idT == 25 && shenronType != -1 && player.zone.map.mapId != 0 && player.zone.map.mapId != 7 && player.zone.map.mapId != 14) {
                            idT = shenronType == 1 ? 59 : shenronType == 0 ? 59 : 60;
                        }
                        DataGame.sendEffectTemplate(_session, effId, idT);
                    }
                    break;
                case -62:
                    if (player != null) {
                        FlagBagService.gI().sendIconFlagChoose(player, _msg.reader().readByte());
                    }
                    break;
                case -63:
                    if (player != null) {
                        byte fbid = _msg.reader().readByte();
                        int fbidz = fbid & 0xFF; //Chuyển sang byte không dấu
                        FlagBagService.gI().sendIconEffectFlag(player, fbidz);
                    }
                    break;
                case -32:
                    if (!allowResourcePacket(_session, -32, -1)) {
                        break;
                    }
                    int bgId = _msg.reader().readShort();
                    DataGame.sendItemBGTemplate(_session, bgId);
                    break;
                case 22:
                    if (player != null) {
                        _msg.reader().readByte();
                        NpcManager.getNpc(ConstNpc.DAU_THAN).confirmMenu(player, _msg.reader().readByte());
                    }
                    break;
                case -33:
                case -23:
                    if (player != null) {
                        ChangeMapService.gI().changeMapWaypoint(player);
                        Service.gI().hideWaitDialog(player);
                    }
                    break;
                case -45:
                    if (player != null) {
                        if (TransactionService.gI().check(player)) {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                            return;
                        }
                        byte status = _msg.reader().readByte();
                        SkillService.gI().useSkill(player, null, null, status, _msg);
                    }
                    break;
                case -46:
                    if (player != null) {
                        ClanService.gI().getClan(player, _msg);
                    }
                    break;
                case -51:
                    if (player != null) {
                        ClanService.gI().clanMessage(player, _msg);
                    }
                    break;
                case -54:
                    if (player != null) {
                        ClanService.gI().clanDonate(player, _msg);
                    }
                    break;
                case -49:
                    if (player != null) {
                        ClanService.gI().joinClan(player, _msg);
                    }
                    break;
                case -50:
                    if (player != null) {
                        ClanService.gI().sendListMemberClan(player, _msg.reader().readInt());
                    }
                    break;
                case -56:
                    if (player != null) {
                        ClanService.gI().clanRemote(player, _msg);
                    }
                    break;
                case -47:
                    if (player != null) {
                        ClanService.gI().sendListClan(player, _msg.reader().readUTF());
                    }
                    break;
                case -55:
                    if (player != null) {
                        ClanService.gI().showMenuLeaveClan(player);
                    }
                    break;
                case -57:
                    if (player != null) {
                        ClanService.gI().clanInvite(player, _msg);
                    }
                    break;
                case -40:
                    if (player != null) {
                        if (TransactionService.gI().check(player)) {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                            return;
                        }
                        UseItem.gI().getItem(_session, _msg);
                    }
                    break;
                case -41:
                    Service.gI().sendCaption(_session, _msg.reader().readByte());
                    break;
                case -43:
                    if (player != null) {
                        if (TransactionService.gI().check(player)) {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                            return;
                        }
                        if (player.baovetaikhoan) {
                            Service.gI().sendThongBao(player, "Chức năng bảo vệ đã được bật. Bạn vui lòng kiểm tra lại");
                            return;
                        }
                        UseItem.gI().doItem(player, _msg);
                    }
                    break;
                case -91:
                    if (player != null) {
                        switch (player.idMark.getTypeChangeMap()) {
                            case ConstMap.CHANGE_CAPSULE -> {
                                UseItem.gI().choseMapCapsule(player, _msg.reader().readByte());
                            }
                            case ConstMap.CHANGE_BLACK_BALL -> {
                                BlackBallWarService.gI().changeMap(player, _msg.reader().readByte());
                            }
                        }
                    }
                    break;
                case -39:
                    if (player != null) {
                        ChangeMapService.gI().finishLoadMap(player);
                    }
                    break;
                case 11:
                    if (!allowResourcePacket(_session, 11, -1)) {
                        break;
                    }
                    byte modId = _msg.reader().readByte();
                    DataGame.requestMobTemplate(_session, modId);
                    break;
                case 44:
                    if (player != null) {
                        if (TransactionService.gI().check(player)) {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                            return;
                        }
                        Command.gI().chat(player, _msg.reader().readUTF());
                    }
                    break;
                case 32:
                    if (player != null) {
                        int npcId = _msg.reader().readShort();
                        int select = _msg.reader().readByte();
                        MenuController.gI().doSelectMenu(player, npcId, select);
                    }
                    break;
                case 33:
                    if (player != null) {
                        int npcId = _msg.reader().readShort();
                        MenuController.gI().openMenuNPC(_session, npcId, player);
                    }
                    break;
                case 34:
                    if (player != null) {
                        int selectSkill = _msg.reader().readShort();
                        SkillService.gI().selectSkill(player, selectSkill);
                    }
                    break;
                case 54:
                    if (player != null) {
                        int mobId = _msg.reader().readByte();
                        int masterId = -1;
                        boolean isMobMe = mobId == -1;
                        if (isMobMe) {
                            masterId = _msg.reader().readInt();
                        }
//                        _msg.reader().readByte();
                        Service.gI().attackMob(player, mobId, isMobMe, masterId);
                    }
                    break;
                case -60:
                    if (player != null) {
                        int playerId = _msg.reader().readInt();
//                        _msg.reader().readByte();
                        Service.gI().attackPlayer(player, playerId);
                    }
                    break;
                case -27:
                    _session.sendKey();
                    DataGame.sendVersionRes((ISession) _session);
                    break;
                case -111:
                    if (!allowResourcePacket(_session, -111, -1)) {
                        break;
                    }
                    DataGame.sendDataImageVersion(_session);
                    break;
                case -20:
                    if (player != null && !player.isDie()) {
                        int itemMapId = _msg.reader().readShort();
                        ItemMapService.gI().pickItem(player, itemMapId, false);
                    }
                    break;
                case -28:
                    messageNotMap(_session, _msg);
                    break;
                case -29:
                    messageNotLogin(_session, _msg);
                    break;
                case -30:
                    messageSubCommand(_session, _msg);
                    break;
                case -15: // về nhà
                    if (player != null && player.zone != null && player.zone.map != null) {
                        int mapId = MapService.gI().isMapMaBu(player.zone.map.mapId) ? 114 : player.gender + 21;
                        ChangeMapService.gI().changeMapBySpaceShip(player, mapId, 0, -1);
                    }
                    break;
                case -16: // hồi sinh
                    if (player != null && !player.isPKDHVT) {
                        PlayerService.gI().hoiSinh(player);
                    }
                    break;
                case -104:
                    if (player != null) {
                        Service.gI().mabaove(player, _msg.reader().readInt());
                    }
                    break;
                case -118:
                    if (player != null) {
                        int _id = _msg.reader().readInt();
                        if (player.idMark == null) {
                            break;
                        }
                        int menuType = player.idMark.getMenuType();
                        switch (menuType) {
                            case 0, 1, 2 -> {
                                SuperRankService.gI().competing(player, _id);
                            }
                            default -> {
                                if (player.isAdmin()) {
                                    Boss boss = BossManager.gI().getBoss(_id);
                                    if (boss != null && boss.zone != null) {
                                        ChangeMapService.gI().changeMapYardrat(player, boss.zone, boss.location.x, boss.location.y);
                                    }
                                } else {
                                    Service.gI().sendThongBao(player, "Không thể thực hiện");
                                }
                            }
                        }
                    }
                    break;
                case -38: //finish update
                    if (player != null) {
                        finishUpdate(player);
                    }
                    break;
                case 126: //androidPack2
                    break;
                case -78: //checkMMove
                    _msg.reader().readInt(); // second
                    break;
                case -114: //RequestPean
                    break;
                case 27:
//                    short menuid
                    break;
                case -76:
                    if (player != null) {
                        AchievementService.gI().confirmAchievement(player, _msg.reader().readByte());
                    }
                    break;
                case 120: {
                    if (_msg.reader().available() < 1) {
                        break;
                    }
                    byte sub = _msg.reader().readByte();
                    if (sub == 1) {
                        ServerManager.sendDynamicConfig(_session);
                    } else if (sub == 2) {
                        if (player == null || !player.isAdmin()) {
                            Service.gI().sendThongBaoOK(_session, "Chỉ tài khoản Admin mới có quyền đổi link!");
                            break;
                        }
                        if (_msg.reader().available() < 2) {
                            break;
                        }
                        String newUrl = _msg.reader().readUTF();
                        if (ServerManager.updateLinkWeb(newUrl)) {
                            Service.gI().sendThongBao(player, "Đã cập nhật link web: " + ServerManager.LINK_WEB);
                        } else {
                            Service.gI().sendThongBao(player, "Link không hợp lệ! Ví dụ: https://trathutuoitho.online");
                        }
                    } else if (sub == 3) {
                        if (player != null) {
                            ServerManager.sendActiveBosses(_session);
                        }
                    } else if (EventManager.FEATURE_CMD120_EXT && (sub == 4 || sub == 5 || sub == 6)) {
                        if (CommandRateLimiter.gI().allow(_session.getID(), 120, sub)) {
                            if (sub == 4) {
                                ServerManager.handleCmd120Sub4(_session, player, _msg);
                            } else if (sub == 5) {
                                ServerManager.handleCmd120Sub5(_session, player, _msg);
                            } else if (sub == 6) {
                                ServerManager.handleCmd120Sub6(_session, player, _msg);
                            }
                        }
                    }
                    break;
                }
                default:
                    //Logger.log(Logger.YELLOW, "CMD: " + cmd + "\n");
                    break;
            }
        } catch (Exception e) {
            int errCmd = _msg != null ? _msg.command : -9999;
            logMessageError(errCmd, player, e);
        } finally {
            if (_msg != null) {
                _msg.cleanup();
                _msg.dispose();
            }
            long timeDo = System.currentTimeMillis() - st;
            if (timeDo > 10000) {
                //Logger.warning(_msg.command + " - TimeOut: " + timeDo + " ms\n");
            }
        }
    }

    public void messageNotLogin(MySession session, Message msg) {
        if (msg != null) {
            try {
                byte cmd = msg.reader().readByte();
                switch (cmd) {
                    case 0: {
                        String first = msg.reader().readUTF();
                        String second = msg.reader().readUTF();
                        String username = first;
                        String password = second;
                        // Tương thích cả client gửi kèm loginCode (32 ký tự hex): [loginCode, username, pass, version, type]
                        if (first != null && first.length() == 32 && first.matches("[0-9a-fA-F]{32}")
                                && msg.reader().available() > 0) {
                            String third = msg.reader().readUTF();
                            if (msg.reader().available() > 2) {
                                username = second;
                                password = third;
                            }
                        }
                        session.login(username, password);
                        break;
                    }
                    case 2:
                        Service.gI().setClientType(session, msg);
                        break;
                    default:
                        break;
                }
            } catch (IOException e) {
                session.disconnect();
//                Logger.logException(Controller.class, e);
            }
        }
    }

    public void messageNotMap(MySession _session, Message _msg) {
        if (_session != null && _msg != null) {
            Player player = null;
            try {
                player = _session.player;
                byte cmd = _msg.reader().readByte();
                switch (cmd) {
                    case 2:
                        if (_session.player == null) {
                            createChar(_session, _msg);
                        }
                        break;
                    case 6:
                        if (!allowResourcePacket(_session, -28, 6)) {
                            break;
                        }
                        DataGame.updateMap(_session);
                        break;
                    case 7:
                        if (!allowResourcePacket(_session, -28, 7)) {
                            break;
                        }
                        DataGame.updateSkill(_session);
                        break;
                    case 8:
                        if (!allowResourcePacket(_session, -28, 8)) {
                            break;
                        }
                        ItemData.updateItem(_session);
                        break;
                    case 10:
                        if (!allowResourcePacket(_session, -28, 10)) {
                            break;
                        }
                        DataGame.sendMapTemp(_session, _msg.reader().readUnsignedByte());
                        break;
                    case 13:
                        //client ok
                        if (player != null && player.isPl()) {
                            Service.gI().player(player);
                            Service.gI().Send_Caitrang(player);

                            // -64 my flag bag
                            Service.gI().sendFlagBag(player);

                            // -113 skill shortcut
                            player.playerSkill.sendSkillShortCut();
                            // item time
                            ItemTimeService.gI().sendAllItemTime(player);

                            // send thong bao map tuong lai
                          //  TaskService.gI().sendInfoMapTuongLai(player);

                            // -70 thông báo bigmessage
                            sendThongBaoServer(player);

                            if (TaskService.gI().getIdTask(player) == ConstTask.TASK_0_0) {
                                NpcService.gI().createTutorial(player, -1,
                                        "Chào Mừng " + player.name + " Đến Với: " + ServerManager.NAME + "\n"
                                        + "Nhiệm vụ đầu tiên của bạn là di chuyển\n"
                                        + "Bạn hãy di chuyển nhân vật theo mũi tên chỉ hướng");
                            } else {
                                // -70 thông báo bigmessage
                                //sendThongBaoServer(player);
                            }

                            if (player.inventory != null && player.inventory.itemsBody != null
                                    && player.inventory.itemsBody.size() > 10
                                    && player.inventory.itemsBody.get(10).isNotNullItem()) {
                                Service.gI().sendChibi(player);
                            }
                            if (player.zone != null) {
                                player.zone.mapInfo(player);
                            }
                            if (player.getSession() != null && player.getSession().version >= 220) {
                                for (Skill skill : player.playerSkill.skills) {
                                    if (skill.currLevel <= 0 || skill.template.type != 4) {
                                        continue;
                                    }
                                    SkillService.gI().sendCurrLevelSpecial(player, skill);
                                }
                            }
                            Service.gI().sendTimeSkill(player);
                            TrainingService.gI().tnsmLuyenTapUp(player);
                            player.sendNewPet();
                            if (player.getSession() != null && player.getSession().tongnap > 0) {
                                AchievementService.gI().checkDoneTask(player, ConstAchievement.LAN_DAU_NAP_NGOC);
                            }
                        }
                        break;
                    default:
                        break;
                }
            } catch (IOException e) {
                Logger.logException(Controller.class, e);
            }
        }
    }

    public void messageSubCommand(MySession _session, Message _msg) {
        if (_session != null && _msg != null) {
            Player player = null;
            try {
                player = _session.player;
                byte command = _msg.reader().readByte();
                switch (command) {
                    case 16:
                        byte type = _msg.reader().readByte();
                        short point = _msg.reader().readShort();
                        if (player != null && player.nPoint != null) {
                            player.nPoint.increasePoint(type, point);
                        }
                        break;
                    case 64:
                        int playerId = _msg.reader().readInt();
                        int menuId = _msg.reader().readShort();
                        if (player != null) {
                            SubMenuService.gI().controller(player, playerId, menuId);
                        }
                        break;
                    default:
                        break;
                }
            } catch (IOException e) {
                Logger.logException(Controller.class, e);
            }
        }
    }

    private void sendThongBaoServer(Player player) {
        Service.gI().sendThongBaoFromAdmin(player, "X3 Kinh nghiệm đến hết ngày 11/5."
                + "\nSự kiện Goku Day."
                + "\nĐua TOP nhận quà cực khủng."
                + "\nTích điềm đổi quà."
                + "\nChi tiết xem tại diễn đàn, fanpage.");
    }

    public void createChar(MySession session, Message msg) {
        if (session == null || session.userId <= 0 || session.uu == null || session.pp == null) {
            return;
        }
        if (!Maintenance.isRunning) {
            LocalResultSet rs = null;
            boolean created = false;
            try {
                String name = msg.reader().readUTF();
                int gender = msg.reader().readByte();
                if (gender < 0 || gender > 2) {
                    Service.gI().sendThongBaoOK(session, "Hành tinh không hợp lệ");
                    return;
                }
                int hair = msg.reader().readByte();
                String normName = name == null ? "" : name.trim().toLowerCase(java.util.Locale.ROOT);
                if (normName.length() >= 5 && normName.length() <= 10) {
                    rs = LocalManager.executeQuery("select * from player where name = ?", normName);
                    if (rs.first()) {
                        Service.gI().sendThongBaoOK(session, "Tên nhân vật đã tồn tại");
                    } else {
                        if (Util.haveSpecialCharacter(normName)) {
                            Service.gI().sendThongBaoOK(session, "Tên nhân vật không được chứa ký tự đặc biệt");
                        } else {
                            boolean isNotIgnoreName = true;
                            for (String n : ConstIgnoreName.IGNORE_NAME) {
                                if (normName.equalsIgnoreCase(n)) {
                                    Service.gI().sendThongBaoOK(session, "Tên nhân vật đã tồn tại");
                                    isNotIgnoreName = false;
                                    break;
                                }
                            }
                            if (isNotIgnoreName) {
                                created = PlayerDAO.createNewPlayer(session.userId, normName, (byte) gender, hair);
                            }
                        }
                    }
                } else {
                    Service.gI().sendThongBaoOK(session, "Tên nhân vật chỉ đồng ý các ký tự a-z, 0-9 và chiều dài từ 5 đến 10 ký tự");
                }
            } catch (Exception e) {
                Logger.logException(Controller.class, e);
            } finally {
                if (rs != null) {
                    rs.dispose();
                }
            }
            if (created) {
                session.login(session.uu, session.pp);
            }
        }
    }

    public void login2(MySession session, Message msg) {
        Service.gI().sendThongBaoOK(session, "Truy Cập: " + ServerManager.LINK_WEB + "\nĐể Đăng Ký & Tải Game");
    }

    public void sendInfo(MySession session) {
        try {
            Player player = session.player;
            ServerManager.sendDynamicConfig(session);
            ServerManager.sendActiveBosses(session);
            DataGame.sendTileSetInfo(session);
            IntrinsicService.gI().sendInfoIntrinsic(player);
            Service.gI().point(player);
            TaskService.gI().sendTaskMain(player);
            Service.gI().clearMap(player);
            ClanService.gI().sendMyClan(player);
            PlayerService.gI().sendMaxStamina(player);
            PlayerService.gI().sendCurrentStamina(player);
            Service.gI().sendDanhQuaiNhanNgoc(player);
            Service.gI().sendNangDong(player);
            Service.gI().sendHavePet(player);
            Service.gI().sendTopRank(player);
            if (player.superRank != null && player.superRank.rank < 1) {
                player.superRank.rank = SuperRankDAO.getRank((int) player.id);
                player.superRank.lastRewardTime = System.currentTimeMillis();
                SuperRankDAO.insertData(player);
            }
            ServerNotify.gI().sendNotifyTab(player);
            player.setClothes.setup();
            if (player.pet != null) {
                player.pet.setClothes.setup();
            }
            ItemTimeService.gI().sendCanAutoPlay(player);
            player.start();
        } catch (Exception e) {
            Logger.logException(Controller.class, e);
        }
    }

    public void finishUpdate(Player player) {
        if (player.getSession() != null) {
            player.getSession().finishUpdate = true;
        }
    }
}
