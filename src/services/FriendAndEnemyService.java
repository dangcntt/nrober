package services;

import consts.ConstNpc;
import player.Enemy;
import player.Friend;
import player.Player;
import matches.PVPService;
import network.Message;
import server.Client;
import map.service.MapService;
import map.service.NpcService;
import services.Service;
import services.TaskService;
import map.service.ChangeMapService;
import map.Zone;
import utils.Logger;
import utils.Util;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author By beardev
 * 
 */

public class FriendAndEnemyService {

    private static final byte OPEN_LIST = 0;

    private static final byte MAKE_FRIEND = 1;
    private static final byte REMOVE_FRIEND = 2;

    private static final byte REVENGE = 1;
    private static final byte REMOVE_ENEMY = 2;

    private static FriendAndEnemyService i;

    public static FriendAndEnemyService gI() {
        if (i == null) {
            i = new FriendAndEnemyService();
        }
        return i;
    }

    public void controllerFriend(Player player, Message msg) {
        try {
            byte action = msg.reader().readByte();
            switch (action) {
                case OPEN_LIST:
                    openListFriend(player);
                    break;
                case MAKE_FRIEND:
                    makeFriend(player, msg.reader().readInt());
                    break;
                case REMOVE_FRIEND:
                    removeFriend(player, msg.reader().readInt());
                    break;
            }
        } catch (IOException ex) {

        }
    }

    public void controllerEnemy(Player player, Message msg) {
        try {
            byte action = msg.reader().readByte();
            switch (action) {
                case OPEN_LIST:
                    openListEnemy(player);
                    break;
                case REVENGE:
//                    if (true) {
//                        Service.gI().sendThongBao(player, "Không thể thực hiện");
//                        break;
//                    }
                    int id = msg.reader().readInt();
                    boolean flag = false;
                    synchronized (player.enemies) {
                        for (Enemy e : player.enemies) {
                            if (e.id == id) {
                                flag = true;
                                break;
                            }
                        }
                    }
                    if (flag) {
                        PVPService.gI().openSelectRevenge(player, id);
                    } else {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                    }
                    break;
                case REMOVE_ENEMY:
                    removeEnemy(player, msg.reader().readInt());
                    break;
            }
        } catch (IOException ex) {

        }
    }

    private static final int MAX_FRIENDS = 127;
    private static final int MAX_ENEMIES = 127;
    private static final int FREE_FRIEND_LIMIT = 5;
    private static final int MAKE_FRIEND_FEE_GEM = 5;

    private void reloadFriend(Player player) {
        List<Friend> snapshot;
        synchronized (player.friends) {
            snapshot = new ArrayList<>(player.friends);
        }
        for (Friend f : snapshot) {
            Player pl = Client.gI().getPlayer(f.id);
            if (pl == null && f.name != null) {
                pl = Client.gI().getPlayer(f.name);
            }
            if (pl != null) {
                try {
                    f.power = pl.nPoint.power;
                    f.head = pl.getHead();
                    f.body = pl.getBody();
                    f.leg = pl.getLeg();
                    f.bag = (byte) pl.getFlagBag();
                } catch (Exception e) {
                }
                f.online = true;
            } else {
                f.online = false;
            }
        }
    }

    private void reloadEnemy(Player player) {
        List<Enemy> snapshot;
        synchronized (player.enemies) {
            snapshot = new ArrayList<>(player.enemies);
        }
        for (Enemy e : snapshot) {
            Player pl = Client.gI().getPlayer(e.id);
            if (pl == null && e.name != null) {
                pl = Client.gI().getPlayer(e.name);
            }
            if (pl != null) {
                try {
                    e.power = pl.nPoint.power;
                    e.head = pl.getHead();
                    e.body = pl.getBody();
                    e.leg = pl.getLeg();
                    e.bag = (byte) pl.getFlagBag();
                } catch (Exception ex) {
                }
                e.online = true;
            } else {
                e.online = false;
            }
        }
    }

    private void openListFriend(Player player) {
        reloadFriend(player);
        List<Friend> snapshot;
        synchronized (player.friends) {
            snapshot = new ArrayList<>(player.friends);
        }
        int size = Math.min(snapshot.size(), MAX_FRIENDS);
        Message msg = null;
        try {
            msg = new Message(-80);
            msg.writer().writeByte(OPEN_LIST);
            msg.writer().writeByte(size);
            for (int idx = 0; idx < size; idx++) {
                Friend f = snapshot.get(idx);
                msg.writer().writeInt(f.id);
                msg.writer().writeShort(f.head);
                msg.writer().writeShort(-1);
                msg.writer().writeShort(f.body);
                msg.writer().writeShort(f.leg);
                msg.writer().writeByte(f.bag);
                msg.writer().writeUTF(f.name);
                msg.writer().writeBoolean(Client.gI().getPlayer((long) f.id) != null);
                msg.writer().writeUTF(Util.numberToMoney(f.power));
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(FriendAndEnemyService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private void openListEnemy(Player player) {
        reloadEnemy(player);
        List<Enemy> snapshot;
        synchronized (player.enemies) {
            snapshot = new ArrayList<>(player.enemies);
        }
        int size = Math.min(snapshot.size(), MAX_ENEMIES);
        Message msg = null;
        try {
            msg = new Message(-99);
            msg.writer().writeByte(OPEN_LIST);
            msg.writer().writeByte(size);
            for (int idx = 0; idx < size; idx++) {
                Enemy e = snapshot.get(idx);
                msg.writer().writeInt(e.id);
                msg.writer().writeShort(e.head);
                msg.writer().writeShort(-1);
                msg.writer().writeShort(e.body);
                msg.writer().writeShort(e.leg);
                msg.writer().writeShort(e.bag);
                msg.writer().writeUTF(e.name);
                msg.writer().writeUTF(Util.numberToMoney(e.power));
                msg.writer().writeBoolean(Client.gI().getPlayer((long) e.id) != null);
            }
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(FriendAndEnemyService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private void makeFriend(Player player, int playerId) {
        if (player == null || player.friends == null) {
            return;
        }
        if (playerId == player.id) {
            Service.gI().sendThongBao(player, "Không thể kết bạn với chính mình");
            return;
        }
        int friendCount;
        synchronized (player.friends) {
            for (Friend friend : player.friends) {
                if (friend.id == playerId) {
                    Service.gI().sendThongBao(player, "Đã có trong danh sách bạn bè");
                    return;
                }
            }
            friendCount = player.friends.size();
        }
        if (friendCount >= MAX_FRIENDS) {
            Service.gI().sendThongBao(player, "Danh sách bạn bè đã đầy");
            return;
        }
        Player pl = Client.gI().getPlayer(playerId);
        if (pl != null) {
            String npcSay;
            if (friendCount >= FREE_FRIEND_LIMIT) {
                npcSay = "Bạn có muốn kết bạn với " + pl.name + " với phí là " + MAKE_FRIEND_FEE_GEM + " ngọc ?";
            } else {
                npcSay = "Bạn có muốn kết bạn với " + pl.name + " ?";
            }
            NpcService.gI().createMenuConMeo(player, ConstNpc.MAKE_FRIEND, -1, npcSay, new String[]{"Đồng ý", "Từ chối"}, playerId);
        }
    }

    private void removeFriend(Player player, int playerId) {
        Friend removed = null;
        synchronized (player.friends) {
            for (int idx = 0; idx < player.friends.size(); idx++) {
                if (player.friends.get(idx).id == playerId) {
                    removed = player.friends.remove(idx);
                    break;
                }
            }
        }
        if (removed != null) {
            Service.gI().sendThongBao(player, "Đã xóa thành công "
                    + removed.name + " khỏi danh sách bạn");
            Message msg = null;
            try {
                msg = new Message(-80);
                msg.writer().writeByte(REMOVE_FRIEND);
                msg.writer().writeInt(removed.id);
                player.sendMessage(msg);
            } catch (Exception e) {
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
    }

    private void removeEnemy(Player player, int playerId) {
        synchronized (player.enemies) {
            for (int idx = 0; idx < player.enemies.size(); idx++) {
                if (player.enemies.get(idx).id == playerId) {
                    player.enemies.remove(idx);
                    break;
                }
            }
        }
        openListEnemy(player);
    }

    public void chatPrivate(Player player, Message msg) {
        if (player == null || player.idMark == null || msg == null) {
            return;
        }
        if (Util.canDoWithTime(player.idMark.getLastTimeChatPrivate(), 5000)) {
            player.idMark.setLastTimeChatPrivate(System.currentTimeMillis());
            try {
                int playerId = msg.reader().readInt();
                String text = msg.reader().readUTF();
                Player pl = Client.gI().getPlayer(playerId);
                if (pl != null) {
                    Service.gI().chatPrivate(player, pl, text);
                }
            } catch (Exception e) {
            }
        }
    }

    public void acceptMakeFriend(Player player, int playerId) {
        if (player == null || player.friends == null) {
            return;
        }
        if (playerId == player.id) {
            Service.gI().sendThongBao(player, "Không thể kết bạn với chính mình");
            return;
        }
        Player pl = Client.gI().getPlayer(playerId);
        if (pl != null) {
            boolean deductedFee = false;
            synchronized (player.friends) {
                for (Friend f : player.friends) {
                    if (f.id == (int) pl.id) {
                        Service.gI().sendThongBao(player, "Đã có trong danh sách bạn bè");
                        return;
                    }
                }
                if (player.friends.size() >= MAX_FRIENDS) {
                    Service.gI().sendThongBao(player, "Danh sách bạn bè đã đầy");
                    return;
                }
                if (player.friends.size() >= FREE_FRIEND_LIMIT) {
                    synchronized (player.inventory) {
                        if (player.inventory.gem < MAKE_FRIEND_FEE_GEM) {
                            Service.gI().sendThongBao(player, "Không đủ ngọc để kết bạn (cần " + MAKE_FRIEND_FEE_GEM + " ngọc)");
                            return;
                        }
                        player.inventory.subGem(MAKE_FRIEND_FEE_GEM);
                        deductedFee = true;
                    }
                }
                Friend friend = new Friend();
                friend.id = (int) pl.id;
                friend.name = pl.name;
                friend.power = pl.nPoint.power;
                friend.head = pl.getHead();
                friend.body = pl.getBody();
                friend.leg = pl.getLeg();
                friend.bag = (byte) pl.getFlagBag();
                player.friends.add(friend);
            }
            if (deductedFee) {
                Service.gI().sendMoney(player);
            }
            Service.gI().sendThongBao(player, "Kết bạn thành công");
            Service.gI().chatPrivate(player, pl, player.name + " vừa mới kết bạn với " + pl.name);
        } else {
            Service.gI().sendThongBao(player, "Không tìm thấy hoặc đang Offline, vui lòng thử lại sau");
        }
    }

    public void goToPlayerWithYardrat(Player player, Message msg) {
        if (player == null || msg == null) {
            return;
        }
        try {
            int playerId = msg.reader().readInt();
            Player pl = Client.gI().getPlayer(playerId);
            if (pl != null) {
                if (pl.zone == null || pl.zone.map == null || pl.location == null) {
                    Service.gI().sendThongBao(player, "Không thể thực hiện");
                    return;
                }
                if (player.isAdmin() || (player.nPoint != null && player.nPoint.teleport)) {
                    if (pl.itemTime == null || !pl.itemTime.isUseAnDanh || player.isAdmin()) {
                        int mapId = pl.zone.map.mapId;
                        if ((player.isAdmin() || !pl.zone.isFullPlayer())
                                && !MapService.gI().isMapOffline(mapId)
                                && !MapService.gI().isMapBlackBallWar(mapId)
                                && !MapService.gI().isMapPhoBan(mapId)
                                && !MapService.gI().isMapMaBu(mapId)) {
                            Zone targetZone = ChangeMapService.gI().checkMapCanJoin(player, pl.zone);
                            if (targetZone != null) {
                                ChangeMapService.gI().changeMapYardrat(player, targetZone, pl.location.x + Util.nextInt(-5, 5), pl.location.y);
                            } else {
                                Service.gI().sendThongBao(player, "Không thể thực hiện");
                            }
                        } else {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                        }
                    } else {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                    }
                } else {
                    Service.gI().sendThongBao(player, "Yêu cầu trang bị có khả năng dịch chuyển tức thời");
                }
            }
        } catch (IOException ex) {

        }
    }

    public void addEnemy(Player player, Player enemy) {
        if (player == null || enemy == null || player.enemies == null || enemy.id == player.id) {
            return;
        }
        synchronized (player.enemies) {
            for (Enemy ene : player.enemies) {
                if (ene.id == enemy.id) {
                    return;
                }
            }
            if (player.enemies.size() >= MAX_ENEMIES) {
                return;
            }
            Enemy e = new Enemy();
            e.id = (int) enemy.id;
            e.name = enemy.name;
            e.power = enemy.nPoint.power;
            e.head = enemy.getHead();
            e.body = enemy.getBody();
            e.leg = enemy.getLeg();
            e.bag = (byte) enemy.getFlagBag();
            player.enemies.add(e);
        }
    }
}
