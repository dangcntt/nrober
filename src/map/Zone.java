package map;

import consts.ConstTask;
import boss.Boss;
import boss.BossID;
import item.Item;
import mob.Mob;
import npc.Npc;
import map.service.NpcManager;
import player.Player;
import network.Message;
import boss.luyen_tap_tu_dong.TrainingBoss;
import consts.ConstMob;
import map.service.ItemMapService;
import services.ItemService;
import map.service.MapService;
import services.PlayerService;
import services.Service;
import services.TaskService;
import services.InventoryService;
import utils.FileIO;
import utils.Logger;
import utils.Util;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.Getter;
import lombok.Setter;
import Bot.BotAttackplayer;
import mob_bigboss.GauTuongCuop;
import npc.*;
import player.Pet;

public class Zone {

    public static final byte PLAYERS_TIEU_CHUAN_TRONG_MAP = 7;
    public final List<BotAttackplayer> bots = new ArrayList<>();

    public int countItemAppeaerd = 0;

    public Map map;
    public int zoneId;
    public int maxPlayer;
    public int shenronType = -1;

    @Getter
    private final List<Player> nonInteractiveNPCs; //npc
    @Getter
    private final List<Player> humanoids; //player, boss, pet
    @Getter
    private final List<Player> notBosses; //player, pet
    @Getter
    public final List<Player> players; //player
    @Getter
    private final List<Player> bosses; //boss
    private final List<Player> pets; //pet

    public final List<Mob> mobs;
    public final List<ItemMap> items;

    public long lastTimeDropBlackBall;
    public boolean finishBlackBallWar;
    public boolean finishMapMaBu;

    public boolean isbulon1Alive = true;
    public boolean isbulon2Alive = true;
    public boolean isTUTAlive = true;
    public boolean isGoldenFriezaAlive;

    public boolean isCompeting;
    public String rankName1;
    public String rankName2;
    public int rank1;
    public int rank2;

    public List<TrapMap> trapMaps;
    public List<MaBuHold> maBuHolds;

    @Setter
    @Getter
    public Player Npc;
    public int mapId;
    private int nextMobId = 1000;

    public boolean isFullPlayer() {
        return this.players.size() >= this.maxPlayer;
    }

    public void addBot(BotAttackplayer bot) {
        if (bot == null) {
            return;
        }

        synchronized (bots) {
            if (!bots.contains(bot)) {
                bots.add(bot);
                bot.zone = this;
            }
        }

        for (Player player : players) {
            if (player != null && !player.isDie() && player.session != null) {
                Service.gI().sendAppear(bot, player);
            }
        }
    }

    public List<BotAttackplayer> getBots() {
        synchronized (bots) {
            return new ArrayList<>(bots);
        }
    }

    public void removeBot(BotAttackplayer bot) {
        if (bot == null) {
            return;
        }

        synchronized (bots) {
            bots.remove(bot);
        }

        for (Player player : players) {
            if (player != null) {
                Service.gI().sendDisappear(bot, player);
            }
        }
    }

    private void udMob() {
        for (Mob mob : this.mobs) {
            try {
                if (mob != null) {
                    mob.update();
                }
            } catch (Exception e) {
                Logger.logException(Zone.class, e, "Lỗi update mobs");
            }
        }
    }

    private void udNonInteractiveNPC() {
        if (nonInteractiveNPCs.isEmpty()) {
            return;
        }
        try {
            List<Player> npcList = new ArrayList<>(nonInteractiveNPCs);
            for (int i = npcList.size() - 1; i >= 0; i--) {
                Player pl = npcList.get(i);
                if (pl != null && pl.zone != null) {
                    pl.update();
                }
            }
        } catch (Exception e) {
            Logger.logException(Zone.class, e, "Lỗi update non-interactive NPCs");
        }
    }

    private void udItem() {
        if (this.items.isEmpty()) {
            return;
        }
        try {
            for (ItemMap item : this.items) {
                try {
                    if (item != null && item.itemTemplate != null) {
                        item.update();
                    } else if (item != null) {
                        items.remove(item);
                        System.err.println("Remove item " + item.itemMapId);
                    }
                } catch (Exception e) {
                    Logger.logException(Zone.class, e, "Lỗi item");
                }
            }
        } catch (Exception e) {
            Logger.logException(Zone.class, e, "Lỗi update items");
        }

    }

    private long lastEmptyZoneCheckMs;

    public void update() {
        boolean hasActiveEntities = !this.players.isEmpty()
                || !this.bosses.isEmpty()
                || !this.pets.isEmpty()
                || !this.nonInteractiveNPCs.isEmpty();
        if (!hasActiveEntities) {
            if (!this.items.isEmpty()) {
                udItem();
            }
            long now = System.currentTimeMillis();
            if (now - this.lastEmptyZoneCheckMs >= 3000L) {
                this.lastEmptyZoneCheckMs = now;
                for (Mob mob : this.mobs) {
                    try {
                        if (mob != null && mob.isDie()) {
                            mob.update();
                        }
                    } catch (Exception e) {
                        Logger.logException(Zone.class, e, "Lỗi hồi sinh mob khu trống");
                    }
                }
            }
            return;
        }
        udMob();
        udItem();
        udPlayer();
        udNonInteractiveNPC();
    }

    public Zone(Map map, int zoneId, int maxPlayer) {
        this.map = map;
        this.zoneId = zoneId;
        this.maxPlayer = maxPlayer;
        this.nonInteractiveNPCs = new CopyOnWriteArrayList<>();
        this.humanoids = new CopyOnWriteArrayList<>();
        this.notBosses = new CopyOnWriteArrayList<>();
        this.players = new CopyOnWriteArrayList<>();
        this.bosses = new CopyOnWriteArrayList<>();
        this.pets = new CopyOnWriteArrayList<>();
        this.mobs = new CopyOnWriteArrayList<>();
        this.items = new CopyOnWriteArrayList<>();
        this.trapMaps = new ArrayList<>();
        this.maBuHolds = new ArrayList<>();
    }

    public int getNumOfPlayers() {
        return this.players.size();
    }

    public int getNumOfBosses() {
        return this.bosses.size();
    }

    public boolean isBossCanJoin(Boss boss) {
        for (Player b : this.bosses) {
            if (b.id == boss.id) {
                return false;
            }
        }
        return true;
    }

    public void addPlayer(Player player) {
        if (player != null) {
            if (!this.humanoids.contains(player)) {
                this.humanoids.add(player);
            }

            if (player instanceof NonInteractiveNPC && !this.nonInteractiveNPCs.contains(player)) {
                this.nonInteractiveNPCs.add(player);
            }

            if (!player.isBoss && !this.notBosses.contains(player) && !player.isNewPet && !(player instanceof NonInteractiveNPC)) {
                this.notBosses.add(player);
            }

            if (!player.isBoss && !player.isNewPet && !player.isPet && !this.players.contains(player) && !(player instanceof NonInteractiveNPC)) {
                this.players.add(player);
            }

            if (player.isBoss && !this.bosses.contains(player)) {
                this.bosses.add(player);
            }
            if ((player.isPet || player.isNewPet) && !this.pets.contains(player)) {
                this.pets.add(player);
            }

        }
    }

    private void udPlayer() {
        for (Player pl : this.notBosses) {
            try {
                if (pl != null && !pl.isPet && !pl.isBot && !pl.isNewPet) {
                    pl.update();
                }
            } catch (Exception e) {
                Logger.logException(Zone.class, e, "Lỗi update player in zone");
            }
        }
    }

    public void removePlayer(Player player) {
        if (this.map != null && this.map.mapId == 197 && player != null && player.isPl()) {
            player.clearMap197DrowningEffects();
            player.lastSentOxyHudActive = false;
            server.ServerManager.sendOxyHud(player, false, player.oxyLevel, 0, (byte) 0);
        }
        this.nonInteractiveNPCs.remove(player);
        this.humanoids.remove(player);
        this.notBosses.remove(player);
        this.players.remove(player);
        this.bosses.remove(player);
        this.pets.remove(player);
    }

    public ItemMap getItemMapByItemMapId(int itemId) {
        for (ItemMap item : this.items) {
            if (item != null && item.itemMapId == itemId) {
                return item;
            }
        }
        return null;
    }

    public ItemMap getItemMapByTempId(int tempId) {
        for (ItemMap item : this.items) {
            if (item != null && item.itemTemplate != null && item.itemTemplate.id == tempId) {
                return item;
            }
        }
        return null;
    }

    public List<ItemMap> getItemMapsForPlayer(Player player) {
        List<ItemMap> list = new ArrayList<>();
        if (player == null) {
            return list;
        }
        for (ItemMap item : items) {
            if (item == null || item.itemTemplate == null) {
                continue;
            }
            if (item.itemTemplate.id == 78) {
                if (TaskService.gI().getIdTask(player) != ConstTask.TASK_3_1) {
                    continue;
                }
            }
            if (item.itemTemplate.id == 74) {
                if (TaskService.gI().getIdTask(player) < ConstTask.TASK_3_0) {
                    continue;
                }
            }
            if (item.itemTemplate.id == 726 && item.playerId != player.id) {
                continue;
            }
            list.add(item);
        }
        return list;
    }

    public Player getPlayerInMap(long idPlayer) {
        for (Player pl : humanoids) {
            if (pl != null && pl.id == idPlayer) {
                return pl;
            }
        }
        return null;
    }

    public Player getPlayerInMapOffline(Player player, long idPlayer) {
        if (player == null) {
            return null;
        }
        for (Player pl : bosses) {
            if (pl != null && pl.id == idPlayer && pl instanceof TrainingBoss
                    && ((TrainingBoss) pl).playerAtt != null
                    && ((TrainingBoss) pl).playerAtt.equals(player)) {
                return pl;
            }
        }
        return null;
    }

    public void pickItem(Player player, int itemMapId) {
        if (player == null || player.isDie() || player.zone != this || player.inventory == null) {
            return;
        }
        ItemMap itemMap = getItemMapByItemMapId(itemMapId);
        if (itemMap != null && !itemMap.isPickedUp) {
            synchronized (itemMap) {
                if (!itemMap.isPickedUp) {
                    if (itemMap.itemTemplate != null) {
                        if (itemMap.itemTemplate.type == 22) {
                            return;
                        }
                        int playerId = Math.abs(itemMap.playerId > 100_000_000 ? 1_000_000_000 - (int) itemMap.playerId : (int) itemMap.playerId);
                        if (playerId == player.id || itemMap.playerId == player.id || itemMap.playerId == -1) {
                            Item item = ItemService.gI().createItemFromItemMap(itemMap);
                            if (item == null || item.template == null) {
                                Service.gI().sendThongBao(player, "Không thể thực hiện");
                                return;
                            }

                            int pickedQty = item.quantity;
                            boolean missingTatVo = false;
                            boolean added;
                            synchronized (player.inventory) {
                                if (item.template.id == 648 && !InventoryService.gI().findItemTatVoGiangSinh(player)) {
                                    missingTatVo = true;
                                    added = false;
                                } else {
                                    added = InventoryService.gI().addItemBag(player, item);
                                    if (added) {
                                        if (itemMap.itemTemplate.id != 74 && itemMap.itemTemplate.id != 78) {
                                            itemMap.isPickedUp = true;
                                        }
                                        if (item.template.id == 648) {
                                            Item tatVo = InventoryService.gI().findItemBag(player, 649);
                                            if (tatVo != null) {
                                                InventoryService.gI().subQuantityItemsBag(player, tatVo, 1);
                                            }
                                        }
                                    }
                                }
                            }

                            if (missingTatVo) {
                                Service.gI().sendThongBao(player, "Cần thêm Tất,vớ giáng sinh");
                                return;
                            }

                            if (added) {
                                int itemType = item.template.type;
                                Message msg = null;
                                try {
                                    msg = new Message(-20);
                                    msg.writer().writeShort(itemMapId);
                                    switch (itemType) {
                                        case 9, 10, 34 -> {
                                            msg.writer().writeUTF(pickedQty > Short.MAX_VALUE ? "Bạn vừa nhận được " + Util.formatNumber(pickedQty) + " " + item.template.name : "");
                                            PlayerService.gI().sendInfoHpMpMoney(player);
                                        }
                                        default -> {
                                            switch (item.template.id) {
                                                case 73 ->
                                                    msg.writer().writeUTF("");
                                                case 74 ->
                                                    msg.writer().writeUTF("Bạn mới vừa ăn " + item.template.name);
                                                case 78 ->
                                                    msg.writer().writeUTF("Wow, một cậu bé dễ thương!");
                                                default -> {
                                                    if (item.template.type >= 0 && item.template.type < 5) {
                                                        msg.writer().writeUTF("Bạn nhận được " + item.template.name);
                                                    }
                                                    InventoryService.gI().sendItemBags(player);
                                                }
                                            }
                                        }
                                    }
                                    msg.writer().writeShort(pickedQty > Short.MAX_VALUE ? 9999 : pickedQty);
                                    player.sendMessage(msg);
                                    Service.gI().sendToAntherMePickItem(player, itemMapId);

                                    if (this.map != null && !(this.map.mapId >= 21 && this.map.mapId <= 23
                                            && itemMap.itemTemplate != null && itemMap.itemTemplate.id == 74
                                            || this.map.mapId >= 42 && this.map.mapId <= 44
                                            && itemMap.itemTemplate != null && itemMap.itemTemplate.id == 78)) {
                                        removeItemMap(itemMap);
                                    }
                                } catch (Exception e) {
                                    Logger.logException(Zone.class, e);
                                } finally {
                                    if (msg != null) {
                                        msg.cleanup();
                                    }
                                }
                            } else {
                                if (!ItemMapService.gI().isBlackBall(item.template.id) && !ItemMapService.gI().isNamecBall(item.template.id) && !ItemMapService.gI().isNamecBallStone(item.template.id)) {
                                    String text = "Hành trang không còn chỗ trống, không thể nhặt thêm";
                                    Service.gI().sendThongBao(player, text);
                                }
                                return;
                            }
                        } else {
                            Service.gI().sendThongBao(player, "Không thể nhặt vật phẩm của người khác");
                            return;
                        }
                        TaskService.gI().checkDoneTaskPickItem(player, itemMap);
                        TaskService.gI().checkDoneSideTaskPickItem(player, itemMap);
                        TaskService.gI().checkDoneClanTaskPickItem(player, itemMap);
                    } else {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                    }
                }
            }
        }
    }

    public synchronized void addItem(ItemMap itemMap) {
        if (itemMap != null && !items.contains(itemMap)) {
            items.add(0, itemMap);
        }
    }

    public synchronized void removeItemMap(ItemMap itemMap) {
        this.items.remove(itemMap);
    }

    public Player getRandomPlayerInMap() {
        List<Player> livePlayers = new ArrayList<>();
        List<Player> liveOthers = new ArrayList<>();

        for (Player pl : this.notBosses) {
            if (pl == null || pl.isDie() || pl.isNewPet || pl.isNewPet1
                    || pl instanceof NonInteractiveNPC
                    || (pl.effectSkin != null && pl.effectSkin.isVoHinh)
                    || pl.maBuHold != null || pl.isMabuHold) {
                continue;
            }
            if (pl.isPl()) {
                livePlayers.add(pl);
            } else {
                liveOthers.add(pl);
            }
        }

        if (!livePlayers.isEmpty()) {
            return livePlayers.get(Util.nextInt(0, livePlayers.size() - 1));
        }
        if (!liveOthers.isEmpty()) {
            return liveOthers.get(Util.nextInt(0, liveOthers.size() - 1));
        }

        return null;
    }

    public void load_Me_To_Another(Player player) {
        try {
            if (player != null && player.zone != null && this.map != null) {
                if (this.map.mapId == 164) {
                    return;
                }

                if (MapService.gI().isMapOffline(this.map.mapId)) {
                    // Load boss
                    if (player instanceof TrainingBoss || player instanceof NonInteractiveNPC) {
                        for (Player pl : players) {
                            if (pl != null && !player.equals(pl)
                                    && (player instanceof NonInteractiveNPC
                                    || (((TrainingBoss) player).playerAtt != null
                                    && ((TrainingBoss) player).playerAtt.equals(pl)))) {
                                infoPlayer(pl, player);
                            }
                        }
                    }
                } else {
                    for (Player pl : players) {
                        if (pl != null && !player.equals(pl)) {
                            infoPlayer(pl, player);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(MapService.class, e);
        }
    }

    public void load_Another_To_Me(Player player) {
        try {
            if (player == null || this.map == null || this.map.mapId == 164) {
                return;
            }

            if (MapService.gI().isMapOffline(this.map.mapId)) {
                // Load boss
                for (Player pl : this.humanoids) {
                    if (pl != null && (pl instanceof NonInteractiveNPC
                            || (pl instanceof TrainingBoss
                            && ((TrainingBoss) pl).playerAtt != null
                            && ((TrainingBoss) pl).playerAtt.equals(player)))) {
                        infoPlayer(player, pl);
                    }
                }
            } else {
                for (Player pl : this.humanoids) {
                    if (pl != null && !player.equals(pl)) {
                        infoPlayer(player, pl);
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(MapService.class, e);
        }
    }

    public void loadBoss(Boss boss) {
        if (boss == null || this.map == null) {
            return;
        }
        try {
            if (MapService.gI().isMapOffline(this.map.mapId)) {
                //Load boss
                for (Player pl : this.bosses) {
                    if (pl != null && !boss.equals(pl) && !pl.isPl() && !pl.isPet && !pl.isNewPet) {
                        infoPlayer(boss, pl);
                        infoPlayer(pl, boss);
                    }
                }
            } else {
                for (Player pl : this.bosses) {
                    if (pl != null && !boss.equals(pl)) {
                        infoPlayer(boss, pl);
                        infoPlayer(pl, boss);
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(MapService.class, e);
        }
    }

    private void infoPlayer(Player plReceive, Player plInfo) {
        if (plReceive == null || plInfo == null || plInfo.location == null) {
            return;
        }
        Message msg;
        try {
            msg = new Message(-5);
            msg.writer().writeInt((int) plInfo.id);
            if (plInfo.clan != null) {
                msg.writer().writeInt(plInfo.clan.id);
            } else if (plInfo.isBoss && (plInfo.id == BossID.MABU || plInfo.id == BossID.SUPERBU)) {
                msg.writer().writeInt(-100);
            } else if (plInfo.isCopy) {
                msg.writer().writeInt(-2);
            } else {
                msg.writer().writeInt(-1);
            }
            msg.writer().writeByte(Service.gI().getCurrLevel(plInfo));
            msg.writer().writeBoolean(false);
            msg.writer().writeByte(plInfo.typePk);
            msg.writer().writeByte(plInfo.gender);
            msg.writer().writeByte(plInfo.gender);
            msg.writer().writeShort(plInfo.getHead());
            msg.writer().writeUTF(Service.gI().name(plInfo));
            msg.writer().writeInt(plInfo.nPoint != null ? plInfo.nPoint.hp : 0);
            msg.writer().writeInt(plInfo.nPoint != null ? plInfo.nPoint.hpMax : 0);
            msg.writer().writeShort(plInfo.getBody());
            msg.writer().writeShort(plInfo.getLeg());
            int flagbag = plInfo.getFlagBag();
            if (plReceive.isPl() && plReceive.getSession() != null && plReceive.getSession().version >= 220) {
                switch (flagbag) {
                    case 83:
                        flagbag = 205;
                        break;
                }
            }
            msg.writer().writeByte(flagbag); //bag
            msg.writer().writeByte(-1);
            msg.writer().writeShort(plInfo.location.x);
            msg.writer().writeShort(plInfo.location.y);
            msg.writer().writeShort(0); // effbuffhp
            msg.writer().writeShort(0); // effbuffmp

            msg.writer().writeByte(0); // num eff

            //byte templateId, int timeStart, int timeLenght, short param
            msg.writer().writeByte(plInfo.idMark != null ? plInfo.idMark.getIdSpaceShip() : 0);

            msg.writer().writeByte(plInfo.effectSkill != null && plInfo.effectSkill.isMonkey ? 1 : 0);
            msg.writer().writeShort(plInfo.getMount());
            msg.writer().writeByte(plInfo.cFlag);

            msg.writer().writeByte(0);
            msg.writer().writeShort(plInfo.getAura()); //idauraeff
            msg.writer().writeByte(plInfo.getEffFront()); //seteff
            msg.writer().writeShort(plInfo.getHat()); //id hat

            plReceive.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            e.printStackTrace();
        }
        Service.gI().sendFlagPlayerToMe(plReceive, plInfo);
        try {
            if (plInfo.isPl()) {
                if (plInfo.effectSkill != null && plInfo.effectSkill.isChibi) {
                    Service.gI().sendChibiFollowToMe(plReceive, plInfo);
                }
            }
        } catch (Exception e) {
        }

        try {
            if (plInfo.isDie()) {
                msg = new Message(-8);
                msg.writer().writeInt((int) plInfo.id);
                msg.writer().writeByte(0);
                msg.writer().writeShort(plInfo.location.x);
                msg.writer().writeShort(plInfo.location.y);
                plReceive.sendMessage(msg);
                msg.cleanup();
            }
        } catch (Exception e) {

        }
    }

    public void mapInfo(Player pl) {
        Message msg;
        try {
            msg = new Message(-24);
            msg.writer().writeByte(this.map.mapId);
            msg.writer().writeByte(this.map.planetId);
            msg.writer().writeByte(this.map.tileId);
            msg.writer().writeByte(this.map.bgId);
            msg.writer().writeByte(this.map.type);
            msg.writer().writeUTF(this.map.mapName);
            msg.writer().writeByte(this.zoneId);

            msg.writer().writeShort(pl.location.x);
            msg.writer().writeShort(pl.location.y);

            // waypoint
            try {
                List<WayPoint> wayPoints = this.map.wayPoints;
                msg.writer().writeByte(wayPoints.size());
                for (WayPoint wp : wayPoints) {
                    msg.writer().writeShort(wp.minX);
                    msg.writer().writeShort(wp.minY);
                    msg.writer().writeShort(wp.maxX);
                    msg.writer().writeShort(wp.maxY);
                    msg.writer().writeBoolean(wp.isEnter);
                    msg.writer().writeBoolean(wp.isOffline);
                    msg.writer().writeUTF(wp.name);
                }
            } catch (Exception e) {
                msg.writer().writeByte(0);
            }

            // mob
            try {
                List<Mob> mobs = new ArrayList<>();
                for (Mob mob : this.mobs) {
                    if (mob.isBigBoss() && mob.tempId != 70 && mob.isDie()) {
                        continue;
                    }
                    mobs.add(mob);
                }
                msg.writer().writeByte(mobs.size());
                for (Mob mob : mobs) {
                    msg.writer().writeBoolean(false); //is disable
                    msg.writer().writeBoolean(false); //is dont move
                    msg.writer().writeBoolean(false); //is fire
                    msg.writer().writeBoolean(false); //is ice
                    msg.writer().writeBoolean(false); //is wind
                    msg.writer().writeByte(mob.tempId);
                    msg.writer().writeByte(0); // sys
                    msg.writer().writeInt(mob.point.gethp());
                    msg.writer().writeByte(mob.level);
                    msg.writer().writeInt((mob.point.getHpFull()));
                    msg.writer().writeShort(mob.location.x);
                    msg.writer().writeShort(mob.location.y);
                    msg.writer().writeByte(mob.status);
                    msg.writer().writeByte(mob.lvMob);
                    msg.writer().writeBoolean(mob.tempId == ConstMob.GAU_TUONG_CUOP || mob.tempId >= ConstMob.VOI_CHIN_NGA && mob.tempId <= ConstMob.PIANO); //is bigboss
                }
            } catch (Exception e) {
                msg.writer().writeByte(0);
            }

            msg.writer().writeByte(0);

            // npc
            try {
                List<Npc> npcs = NpcManager.getNpcsByMapPlayer(pl);
                msg.writer().writeByte(npcs.size());
                for (Npc npc : npcs) {
                    msg.writer().writeByte(npc.status);
                    msg.writer().writeShort(npc.cx);
                    msg.writer().writeShort(npc.cy);
                    msg.writer().writeByte(npc.tempId);
                    msg.writer().writeShort(npc.avartar);
                }
            } catch (Exception e) {
                msg.writer().writeByte(0);
            }

            // item
            try {
                List<ItemMap> itemsMap = this.getItemMapsForPlayer(pl);
                msg.writer().writeByte(itemsMap.size());
                for (ItemMap it : itemsMap) {
                    msg.writer().writeShort(it.itemMapId);
                    msg.writer().writeShort(it.itemTemplate.id);
                    msg.writer().writeShort(it.x);
                    msg.writer().writeShort(it.y);
                    msg.writer().writeInt((int) it.playerId);
                }
            } catch (Exception e) {
                msg.writer().writeByte(0);
            }

            // bg item
            try {
                java.io.File bgFile = new java.io.File("data/map/item_bg_map_data/" + this.map.mapId);
                if (bgFile.isFile()) {
                    final byte[] bgItem = FileIO.readFile(bgFile.getPath());
                    if (bgItem != null) {
                        msg.writer().write(bgItem);
                    } else {
                        msg.writer().writeShort(0);
                    }
                } else {
                    msg.writer().writeShort(0);
                }
            } catch (Exception e) {
                msg.writer().writeShort(0);
            }

            // eff item
            try {
                java.io.File effFile = new java.io.File("data/map/eff_map/" + this.map.mapId);
                if (effFile.isFile()) {
                    final byte[] effItem = FileIO.readFile(effFile.getPath());
                    if (effItem != null) {
                        msg.writer().write(effItem);
                    } else {
                        msg.writer().writeShort(0);
                    }
                } else {
                    msg.writer().writeShort(0);
                }
            } catch (Exception e) {
                msg.writer().writeShort(0);
            }

            msg.writer().writeByte(this.map.bgType);
            msg.writer().writeByte(pl.idMark.getIdSpaceShip());
            msg.writer().writeByte(this.map.mapId == 148 ? 1 : 0);
            pl.sendMessage(msg);

            msg.cleanup();

        } catch (Exception e) {
            Logger.logException(Service.class, e);
        }
    }

    public TrapMap isInTrap(Player player) {
        if (player == null || player.idMark == null || player.zone == null || player.location == null || this.trapMaps == null) {
            return null;
        }
        for (TrapMap trap : this.trapMaps) {
            if (trap != null
                    && player.location.x >= trap.x && player.location.x <= trap.x + trap.w
                    && player.location.y >= trap.y && player.location.y <= trap.y + trap.h) {
                return trap;
            }
        }
        return null;
    }

    public void sendBigBoss(Player player) {
        for (Mob mob : this.mobs) {
            if (!mob.isDie() && mob.tempId == ConstMob.HIRUDEGARN) {
                if (mob.lvMob >= 1) {
                    Service.gI().sendBigBoss2(player, 6, mob);
                }
                if (mob.lvMob >= 2) {
                    Service.gI().sendBigBoss2(player, 5, mob);
                }
                break;
            }
        }
    }

    public MaBuHold getMaBuHold() {
        Map map128 = MapService.gI().getMapById(128);
        if (map128 == null || map128.zones == null || this.zoneId < 0 || this.zoneId >= map128.zones.size()) {
            return null;
        }
        Zone targetZone = map128.zones.get(this.zoneId);
        if (targetZone == null || targetZone.maBuHolds == null) {
            return null;
        }
        for (MaBuHold hold : targetZone.maBuHolds) {
            if (hold != null && hold.player == null) {
                return hold;
            }
        }
        return null;
    }

    public void setMaBuHold(int slot, int zoneId, Player player) {
        Map map128 = MapService.gI().getMapById(128);
        if (map128 == null || map128.zones == null || zoneId < 0 || zoneId >= map128.zones.size()) {
            return;
        }
        Zone targetZone = map128.zones.get(zoneId);
        if (targetZone == null || targetZone.maBuHolds == null || slot < 0 || slot >= targetZone.maBuHolds.size()) {
            return;
        }
        targetZone.maBuHolds.set(slot, new MaBuHold(slot, player));
    }

    public boolean isKhongCoTrongTaiTrongKhu() {
        boolean kovao = true;
        for (Player pl : players) {
            if (pl == null) {
                continue;
            }
            if (!pl.isPl()) {
                kovao = false;
                break;
            }
            if (pl.zone == null || pl.zone.map == null) {
                continue;
            }
            int mapId = pl.zone.map.mapId;
            if ((mapId >= 21 && mapId <= 23)
                    || mapId == 170
                    || mapId == 153
                    || mapId == 52
                    || mapId == 113
                    || mapId == 129
                    || MapService.gI().isMapDoanhTrai(mapId)
                    || MapService.gI().isMapBlackBallWar(mapId)
                    || MapService.gI().isMapBanDoKhoBau(mapId)
                    || MapService.gI().isMapPhoBan(mapId)
                    || MapService.gI().isMapMaBu(mapId)
                    || MapService.gI().isMapKhiGasHuyDiet(mapId)
                    || MapService.gI().isMapConDuongRanDoc(mapId)
                    || MapService.gI().isMapOffline(mapId)) {
                kovao = false;
            }
        }
        return kovao;
    }

    public Player findNearestPlayer(Pet pet) {
        if (pet == null || pet.location == null) {
            return null;
        }
        Player closest = null;
        int minDistance = Integer.MAX_VALUE;

        for (Player p : this.players) {
            if (p != null && p.location != null && !p.isDie() && !p.equals(pet.master)) {
                int distance = Math.abs(p.location.x - pet.location.x);
                if (distance < minDistance) {
                    minDistance = distance;
                    closest = p;
                }
            }
        }

        return closest;
    }

    public Mob findNearestMob(Pet pet) {
        if (pet == null || pet.location == null) {
            return null;
        }
        Mob closest = null;
        int minDistance = Integer.MAX_VALUE;

        for (Mob m : this.mobs) {
            if (m != null && m.location != null && !m.isDie()) {
                int distance = Math.abs(m.location.x - pet.location.x);
                if (distance < minDistance) {
                    minDistance = distance;
                    closest = m;
                }
            }
        }

        return closest;
    }

}
