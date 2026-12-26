package services.shenron;

import services.shenron.SummonDragon;
import network.Message;
import consts.ConstNpc;
import database.RewardInboxDAO;
import database.beardev;
import database.PlayerDAO;
import item.Item;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import map.Zone;
import player.Player;
import server.Client;
import server.DBConnecter;
import server.Maintenance;
import services.InventoryService;
import services.ItemService;
import map.service.NpcService;
import services.Service;
import utils.Logger;
import utils.Util;

/**
 *
 * @author By beardev
 *
 */
public class SummonDragonNamek {

    public static final byte DRAGON_PORUNGA = 1;
    private static SummonDragonNamek instance;

    private static final short ITEM_BOT_MI = 888; // Item 2053 missing in sql/nro_dev_latest.sql -> use existing 888 ("Bột mì")
    public static final byte WISHED = 0;
    public static final byte TIME_UP = 1;
    private volatile boolean isShenronAppear;
    public volatile Player playerSummonShenron;
    private volatile int playerSummonShenronId;
    private volatile Zone mapShenronAppear;
    private int menuShenron;
    private byte select;
    private final Thread update;
    private volatile boolean active;
    public volatile boolean isPlayerDisconnect;
    private volatile long lastTimeShenronWait;
    private final int timeShenronWait = 300000;

    public static SummonDragonNamek gI() {
        if (instance == null) {
            instance = new SummonDragonNamek();
        }
        return instance;
    }

    private SummonDragonNamek() {
        this.update = new Thread(() -> {
            while (active && !Maintenance.isRunning) {
                try {
                    if (isShenronAppear) {
                        Zone mapAppear = mapShenronAppear;
                        if (isPlayerDisconnect && mapAppear != null) {
                            List<Player> players = mapAppear.getPlayers();
                            for (Player plMap : players) {
                                if (plMap != null && plMap.isPl() && plMap.id == playerSummonShenronId) {
                                    playerSummonShenron = plMap;
                                    reSummonShenron();
                                    isPlayerDisconnect = false;
                                    break;
                                }
                            }
                        }
                        if (Util.canDoWithTime(lastTimeShenronWait, timeShenronWait)) {
                            shenronLeave(playerSummonShenron, TIME_UP);
                        }
                    }
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        });
        this.active();
    }

    private void active() {
        if (!active) {
            active = true;
            this.update.start();
        }
    }

    public synchronized void summonNamec(Player pl) {
        if (pl == null || pl.zone == null) {
            return;
        }
        if (isShenronAppear) {
            Service.gI().sendThongBao(pl, "Rồng thần Namek đang xuất hiện, vui lòng chờ");
            return;
        }
        if (pl.zone.map.mapId == 7) {
            playerSummonShenron = pl;
            playerSummonShenronId = (int) pl.id;
            mapShenronAppear = pl.zone;
            isShenronAppear = true;
            lastTimeShenronWait = System.currentTimeMillis();
            sendNotifyShenronNamekAppear();
            activeShenron(pl, true, DRAGON_PORUNGA);
            sendBlackGokuhesNamec(pl);
        } else {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
        }
    }

    private void reSummonShenron() {
        activeShenron(playerSummonShenron, true, DRAGON_PORUNGA);
        sendBlackGokuhesNamec(playerSummonShenron);
    }

    private void activeShenron(Player pl, boolean appear, byte type) {
        Message msg = null;
        try {
            msg = new Message(-83);
            msg.writer().writeByte(appear ? 0 : (byte) 1);
            if (appear) {
                if (pl == null || pl.zone == null) {
                    return;
                }
                msg.writer().writeShort(pl.zone.map.mapId);
                msg.writer().writeShort(pl.zone.map.bgId);
                msg.writer().writeByte(pl.zone.zoneId);
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeUTF("null");
                msg.writer().writeShort(pl.location.x);
                msg.writer().writeShort(pl.location.y);
                msg.writer().writeByte(type);
                isShenronAppear = true;
            }
            Service.gI().sendMessAllPlayer(msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private void sendNotifyShenronNamekAppear() {
        if (playerSummonShenron == null || playerSummonShenron.zone == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-25);
            msg.writer().writeUTF(playerSummonShenron.name + " vừa gọi rồng thần namek tại "
                    + playerSummonShenron.zone.map.mapName + " khu vực " + playerSummonShenron.zone.zoneId);
            Service.gI().sendMessAllPlayerIgnoreMe(playerSummonShenron, msg);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private String serializeItemOptions(Item it) {
        if (it == null || it.itemOptions == null || it.itemOptions.isEmpty()) {
            return null;
        }
        com.google.gson.JsonArray arr = new com.google.gson.JsonArray();
        for (Item.ItemOption opt : it.itemOptions) {
            if (opt != null && opt.optionTemplate != null) {
                com.google.gson.JsonArray pair = new com.google.gson.JsonArray();
                pair.add(opt.optionTemplate.id);
                pair.add(opt.param);
                arr.add(pair);
            }
        }
        return arr.size() > 0 ? arr.toString() : null;
    }

    private int lookupAccountId(int playerId) {
        try (Connection con = DBConnecter.getConnectionServer();
             PreparedStatement ps = con.prepareStatement("SELECT account_id FROM player WHERE id = ? LIMIT 1")) {
            ps.setInt(1, playerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        } catch (Exception e) {
            Logger.error("SummonDragonNamek.lookupAccountId error: " + e.getMessage() + "\n");
        }
        return -1;
    }

    private void enqueueNamekFallback(int playerId, Player p, Item it, String refTag, String reason) {
        if (it == null || it.template == null) {
            return;
        }
        int accountId = (p != null && p.session != null && p.session.userId > 0)
                ? p.session.userId
                : lookupAccountId(playerId);
        if (accountId <= 0) {
            Logger.log("SummonDragonNamek: failed to resolve accountId for player " + playerId + " (" + reason + ")\n");
            return;
        }
        String optsJson = serializeItemOptions(it);
        String refKey = "NAMEK:" + refTag + ":" + playerId;
        boolean ok = RewardInboxDAO.enqueueReward(accountId, playerId, "EVENT", refKey,
                "Quà Rồng Thần Namek", it.template.id, it.quantity, optsJson,
                0L, 0, 0, 0, null);
        if (!ok) {
            Logger.log("SummonDragonNamek: failed to enqueue item " + it.template.id
                    + " to player " + playerId + " (" + reason + ")\n");
        }
    }

    private void grantItemToPlayer(int playerId, Player p, Item it, boolean online, String refTag) {
        if (it == null) {
            return;
        }
        if (online && p != null && p.inventory != null) {
            boolean added;
            synchronized (p.inventory) {
                added = InventoryService.gI().getCountEmptyBag(p) > 0
                        && InventoryService.gI().addItemBag(p, it);
            }
            if (added) {
                InventoryService.gI().sendItemBags(p);
            } else {
                enqueueNamekFallback(playerId, p, it, refTag, "bag_full");
                Service.gI().sendThongBao(p, "Hành trang đã đầy, quà Rồng Thần Namek đã được gửi vào Hộp Thư!");
            }
            return;
        }
        enqueueNamekFallback(playerId, p, it, refTag, "offline");
    }

    public void confirmWish() {
        final Player summoner;
        final int menu;
        final byte selected;
        final List<Integer> memberIds;
        synchronized (this) {
            if (!isShenronAppear || this.playerSummonShenron == null) {
                return;
            }
            summoner = this.playerSummonShenron;
            menu = this.menuShenron;
            selected = this.select;
            if (summoner.clan != null && summoner.clan.members != null) {
                memberIds = new ArrayList<>(summoner.clan.members.size());
                for (clan.ClanMember m : summoner.clan.members) {
                    if (m != null) {
                        memberIds.add(m.id);
                    }
                }
            } else {
                memberIds = null;
            }
            this.isShenronAppear = false;
        }
        final String refTag = String.valueOf(System.currentTimeMillis());
        switch (menu) {
            case ConstNpc.SHOW_SHENRON_NAMEK_CONFIRM:
                try {
                    switch (selected) {
                        case 0:
                            if (memberIds != null) {
                                for (int memberId : memberIds) {
                                    Player p = Client.gI().getPlayer(memberId);
                                    Item it = ItemService.gI().createNewItem((short) 16);
                                    it.quantity = Util.nextInt(1, 20);
                                    grantItemToPlayer(memberId, p, it, p != null, refTag);
                                }
                            } else {
                                Item it = ItemService.gI().createNewItem((short) 16);
                                it.quantity = Util.nextInt(1, 20);
                                grantItemToPlayer((int) summoner.id, summoner, it, true, refTag);
                            }
                            break;
                        case 1:
                            if (memberIds != null) {
                                for (int memberId : memberIds) {
                                    Player p = Client.gI().getPlayer(memberId);
                                    byte[] option = {77, 80, 81, 103, 50, 94, 5};
                                    byte[] option_v2 = {14, 16, 17, 19, 27, 28, 5, 47, 87}; //77 %hp // 80 //81 //103 //50 //94 //5 % sdcm
                                    byte optionid = option[Util.nextInt(0, 6)];
                                    byte param = (byte) Util.nextInt(5, 10);
                                    Item it = ItemService.gI().createNewItem((short) 942);
                                    it.itemOptions.clear();
                                    it.itemOptions.add(new Item.ItemOption(optionid, param));
                                    if (Util.isTrue(20, 100)) {
                                        byte optionid_v2 = option_v2[Util.nextInt(option_v2.length)];
                                        it.itemOptions.add(new Item.ItemOption(optionid_v2, param));
                                    }
                                    it.itemOptions.add(new Item.ItemOption(30, 0));
                                    it.quantity = 1;
                                    grantItemToPlayer(memberId, p, it, p != null, refTag);
                                }
                            } else {
                                byte[] option = {77, 80, 81, 103, 50, 94, 5};
                                byte[] option_v2 = {14, 16, 17, 19, 27, 28, 5, 47, 87}; //77 %hp // 80 //81 //103 //50 //94 //5 % sdcm
                                byte optionid = option[Util.nextInt(0, 6)];
                                byte param = (byte) Util.nextInt(5, 10);
                                Item it = ItemService.gI().createNewItem((short) 942);
                                it.itemOptions.clear();
                                it.itemOptions.add(new Item.ItemOption(optionid, param));
                                if (Util.isTrue(20, 100)) {
                                    byte optionid_v2 = option_v2[Util.nextInt(option_v2.length)];
                                    it.itemOptions.add(new Item.ItemOption(optionid_v2, param));
                                }
                                it.itemOptions.add(new Item.ItemOption(30, 0));
                                it.quantity = 1;
                                grantItemToPlayer((int) summoner.id, summoner, it, true, refTag);
                            }
                            break;
                        case 2:
                            if (memberIds != null) {
                                for (int memberId : memberIds) {
                                    Player p = Client.gI().getPlayer(memberId);
                                    Item it = ItemService.gI().createNewItem(ITEM_BOT_MI);
                                    it.quantity = 99;
                                    grantItemToPlayer(memberId, p, it, p != null, refTag);
                                }
                            } else {
                                Item it = ItemService.gI().createNewItem(ITEM_BOT_MI);
                                it.quantity = 99;
                                grantItemToPlayer((int) summoner.id, summoner, it, true, refTag);
                            }
                            break;
                        default:
                            break;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                break;
        }
        shenronLeave(summoner, WISHED);
    }

    public synchronized void showConfirmShenron(Player pl, int menu, byte select) {
        if (!isShenronAppear || pl == null || pl != this.playerSummonShenron) {
            return;
        }
        this.menuShenron = menu;
        this.select = select;
        String wish = null;
        switch (menu) {
            case ConstNpc.SHOW_SHENRON_NAMEK_CONFIRM:
                switch (select) {
                    case 0:
                        wish = "1-20 viên ngọc rồng 3 sao";
                        break;
                    case 1:
                        wish = "pet hổ sẽ béo";
                        break;
                    case 2:
                        wish = "x99 bột mỳ";
                        break;
                }
                break;
        }
        if (wish == null) {
            sendBlackGokuhesNamec(pl);
            return;
        }
        NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_NAMEK_CONFIRM, "Ngươi có chắc muốn ước?", wish, "Từ chối");
    }

    public void sendBlackGokuhesNamec(Player pl) {
        NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHOW_SHENRON_NAMEK_CONFIRM, "Ta sẽ ban cho cả bang hội ngươi 1 điều ước, ngươi có 5 phút, hãy suy nghĩ thật kỹ trước khi quyết định", "1-20 viên ngọc rồng 3 sao", "pet hổ sẽ béo", "x99 bột mỳ");
    }

    public synchronized void shenronLeave(Player pl, byte type) {
        if (pl != null) {
            if (type == WISHED) {
                //Điều ước Bùa mạnh mẽ cho tất cả trong 7 ngày của các con đã được thực hiện...tạm biệt
                NpcService.gI().createTutorial(pl, 0, "Điều ước của ngươi đã được thực hiện...tạm biệt");
            } else {
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.IGNORE_MENU, "Ta buồn ngủ quá rồi\nHẹn gặp ngươi lần sau, ta đi đây, bái bai");
            }
        }
        activeShenron(pl, false, DRAGON_PORUNGA);
        this.isShenronAppear = false;
        this.menuShenron = -1;
        this.select = -1;
        this.playerSummonShenron = null;
        this.playerSummonShenronId = -1;
        this.mapShenronAppear = null;
    }
}
