package services_dungeon;

import consts.ConstNpc;
import consts.ConstPlayer;
import item.Item;
import map.ItemMap;
import map.Zone;
import player.Player;
import server.Client;
import server.ServerManager;
import map.service.ItemMapService;
import map.service.MapService;
import map.service.NpcService;
import services.PlayerService;
import services.Service;
import map.service.ChangeMapService;
import utils.Util;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 *
 * @author By beardev
 * 
 */

public class NgocRongNamecService implements Runnable {

    private static NgocRongNamecService instance;

    public static synchronized NgocRongNamecService gI() {
        if (instance == null) {
            instance = new NgocRongNamecService();
            if (event.EventManager.NGOC_RONG_NAMEC) {
                instance.initNgocRongNamec((byte) 0);
            }
        }
        return instance;
    }

    public synchronized void syncEventState(boolean enabled) {
        if (!enabled) {
            doneDragonNamec();
            removeStoneNrNamec();
            for (int i = 0; i < 7; i++) {
                mapNrNamec[i] = -1;
                nameNrNamec[i] = "";
                zoneNrNamec[i] = -1;
            }
        } else if (mapNrNamec[0] == -1) {
            initNgocRongNamec((byte) 0);
            this.lastTimeReInitNRNM = System.currentTimeMillis();
        }
    }

    public int mapNrNamec[] = {-1, -1, -1, -1, -1, -1, -1};
    public String nameNrNamec[] = {"", "", "", "", "", "", ""};
    public byte zoneNrNamec[] = {-1, -1, -1, -1, -1, -1, -1};
    public String pNrNamec[] = {"", "", "", "", "", "", ""};
    public int idpNrNamec[] = {-1, -1, -1, -1, -1, -1, -1};
    public long timeNrNamec = 0;
    public boolean firstNrNamec = true;
    public long tOpenNrNamec = 0;
    public long lastTimeReinit;
    public boolean isReinit;
    private long lastTimeReInitNRNM = System.currentTimeMillis();

    // 7 8 9 10 11 12 13 25 31 32 33 34 43
    public boolean isMapNRNM(int mapId) {
        return (mapId >= 7 && mapId <= 13) || mapId == 25
                || (mapId >= 31 && mapId <= 34) || mapId == 43;
    }

    public synchronized void initNgocRongNamec(byte type) { //type 0: INIT NGOC RONG, type 1: INIT HOA THACH NGOC RONG
        ArrayList<Integer> listMap = new ArrayList<>();
        listMap.add(7);
        listMap.add(8);
        listMap.add(9);
        listMap.add(10);
        listMap.add(11);
        listMap.add(12);
        listMap.add(13);
        listMap.add(25);
        listMap.add(31);
        listMap.add(32);
        listMap.add(33);
        listMap.add(34);
        listMap.add(43);
        for (byte i = 0; i < (byte) 7; i++) {
            map.Map mapObj = null;
            int mapId = -1;
            while (!listMap.isEmpty()) {
                int index = Util.nextInt(0, listMap.size() - 1);
                mapId = listMap.remove(index);
                map.Map candidate = MapService.gI().getMapById(mapId);
                if (candidate != null && candidate.zones != null && !candidate.zones.isEmpty()) {
                    mapObj = candidate;
                    break;
                }
            }
            if (mapObj == null) {
                continue;
            }
            int idZone = Util.nextInt(0, mapObj.zones.size() - 1);
            mapNrNamec[i] = mapId;
            nameNrNamec[i] = mapObj.mapName;
            zoneNrNamec[i] = (byte) idZone;
            Zone zone = mapObj.zones.get(idZone);
            if (zone == null || zone.map == null) {
                continue;
            }
            int x = zone.map.mapWidth > 200 ? Util.nextInt(100, zone.map.mapWidth - 100) : Math.max(0, zone.map.mapWidth / 2);
            int y = zone.map.yPhysicInTop(x, 100);
            if (type == (byte) 0) {
                ItemMap itemMap = new ItemMap(zone, i + 353, 1, x, y, -1);
                Service.gI().dropItemMap(zone, itemMap);
            } else {
                ItemMap itemMap = new ItemMap(zone, 362, 1, x, y, -1);
                Service.gI().dropItemMap(zone, itemMap);
            }
        }
    }

    public synchronized void reInitNgocRongNamec() {
        ArrayList<Integer> listMap = new ArrayList<>();
        listMap.add(7);
        listMap.add(8);
        listMap.add(9);
        listMap.add(10);
        listMap.add(11);
        listMap.add(12);
        listMap.add(13);
        listMap.add(25);
        listMap.add(31);
        listMap.add(32);
        listMap.add(33);
        listMap.add(34);
        listMap.add(43);
        for (byte i = 0; i < (byte) 7; i++) {
            if (pNrNamec[i].equals("")) {
                map.Map mapObj = null;
                int mapId = -1;
                while (!listMap.isEmpty()) {
                    int index = Util.nextInt(0, listMap.size() - 1);
                    mapId = listMap.remove(index);
                    map.Map candidate = MapService.gI().getMapById(mapId);
                    if (candidate != null && candidate.zones != null && !candidate.zones.isEmpty()) {
                        mapObj = candidate;
                        break;
                    }
                }
                if (mapObj == null) {
                    continue;
                }
                int idZone = Util.nextInt(0, mapObj.zones.size() - 1);
                mapNrNamec[i] = mapId;
                nameNrNamec[i] = mapObj.mapName;
                zoneNrNamec[i] = (byte) idZone;
                Zone zone = mapObj.zones.get(idZone);
                if (zone == null || zone.map == null) {
                    continue;
                }
                int x = zone.map.mapWidth > 200 ? Util.nextInt(100, zone.map.mapWidth - 100) : Math.max(0, zone.map.mapWidth / 2);
                int y = zone.map.yPhysicInTop(x, 100);
                if (this.isReinit && this.lastTimeReinit - System.currentTimeMillis() > 0) {
                    ItemMap itemMap = new ItemMap(zone, 362, 1, x, y, -1);
                    Service.gI().dropItemMap(zone, itemMap);
                } else {
                    ItemMap itemMap = new ItemMap(zone, i + 353, 1, x, y, -1);
                    Service.gI().dropItemMap(zone, itemMap);
                }
            }
        }
    }

    public void removeStoneNrNamec() {
        for (byte i = 0; i < (byte) 7; i++) {
            int mapId = mapNrNamec[i];
            int zoneId = zoneNrNamec[i];
            if (mapId < 0 || zoneId < 0) {
                continue;
            }
            map.Map mapObj = MapService.gI().getMapById(mapId);
            if (mapObj == null || mapObj.zones == null || zoneId >= mapObj.zones.size()) {
                continue;
            }
            Zone zone = mapObj.zones.get(zoneId);
            if (zone == null || zone.items == null) {
                continue;
            }
            int idItem = (int) (i + 353);
            int idItem2 = 362;
            List<ItemMap> toRemove = new ArrayList<>();
            for (ItemMap item : zone.items) {
                if (item != null && item.itemTemplate != null
                        && (item.itemTemplate.id == idItem || item.itemTemplate.id == idItem2)) {
                    toRemove.add(item);
                }
            }
            for (ItemMap item : toRemove) {
                if (zone.items.remove(item)) {
                    ItemMapService.gI().removeItemMapAndSendClient(item);
                }
            }
        }
    }

    public void doneDragonNamec() {
        for (int i = 0; i < 7; i++) {
            int holderId = idpNrNamec[i];
            if (holderId != -1) {
                Player p = Client.gI().getPlayer(holderId);
                if (p != null) {
                    p.idNRNM = -1;
                    Service.gI().sendFlagBag(p);
                    PlayerService.gI().changeAndSendTypePK(p, ConstPlayer.NON_PK);
                }
            }
            pNrNamec[i] = "";
            idpNrNamec[i] = -1;
        }
    }

    public void reInitNrNamec(long time) {
        lastTimeReinit = System.currentTimeMillis() + time;
        isReinit = true;
    }

    public boolean isSameMapNrNamec() {
        return (mapNrNamec[0] == 7) && (mapNrNamec[1] == 7) && (mapNrNamec[2] == 7) && (mapNrNamec[3] == 7) && (mapNrNamec[4] == 7) && (mapNrNamec[5] == 7) && (mapNrNamec[6] == 7);
    }

    public boolean isSameZoneNrNamec() {
        return (zoneNrNamec[0] == zoneNrNamec[1]) && (zoneNrNamec[2] == zoneNrNamec[0]) && (zoneNrNamec[3] == zoneNrNamec[0]) && (zoneNrNamec[4] == zoneNrNamec[0]) && (zoneNrNamec[5] == zoneNrNamec[0]) && (zoneNrNamec[6] == zoneNrNamec[0]);
    }

    public boolean canCallDragonNamec(Player p) {
        byte count = (byte) 0;
        if (isSameMapNrNamec() && isSameZoneNrNamec()) {
            if (p.clan != null) {
                for (int i = 0; i < idpNrNamec.length; i++) {
                    for (int j = 0; j < p.clan.members.size(); j++) {
                        if (idpNrNamec[i] == p.clan.members.get(j).id) {
                            count++;
                        }
                    }
                }
                if (count == (byte) 7) {
                    return true;
                }
            }
        }
        return false;
    }

    public void teleportToNrNamec(Player p) {
        if (p == null || p.idNRNM != -1) {
            return;
        }
        if (p.idGo < 0 || p.idGo >= mapNrNamec.length || p.idGo >= zoneNrNamec.length || p.idGo >= idpNrNamec.length) {
            return;
        }
        int idMAP = mapNrNamec[p.idGo];
        int idZone = zoneNrNamec[p.idGo];
        if (idMAP < 0) {
            return;
        }
        map.Map map = MapService.gI().getMapById(idMAP);
        if (map == null || map.zones == null || idZone < 0 || idZone >= map.zones.size()) {
            return;
        }
        Zone z = map.zones.get(idZone);
        if (z != null && z.map != null && !z.items.isEmpty()) {
            for (int i = 0; i < z.items.size(); i++) {
                ItemMap it = z.items.get(i);
                if (it != null && it.itemTemplate != null && (it.isNamecBall || it.itemTemplate.id == 362)) {
                    int x = z.map.mapWidth > 200 ? Util.nextInt(100, z.map.mapWidth - 100) : Math.max(0, z.map.mapWidth / 2);
                    ChangeMapService.gI().changeMap(p, z, x, 5);
                    return;
                }
            }
        }
        Player player = Client.gI().getPlayer(idpNrNamec[p.idGo]);
        if (player != null && player.isPl() && player.zone != null && player.zone.map != null) {
            int x = player.zone.map.mapWidth > 200 ? Util.nextInt(100, player.zone.map.mapWidth - 100) : Math.max(0, player.zone.map.mapWidth / 2);
            ChangeMapService.gI().changeMap(p, player.zone, x, 5);
        }
    }

    public String getDis(Player pl, int id, short temp) {
        try {
            if (pl == null || pl.zone == null || pl.zone.map == null) {
                return (id + 1) + " Sao:Namếc ( ? m)";
            }
            if (id < 0 || id >= mapNrNamec.length || id >= zoneNrNamec.length) {
                return (id + 1) + " Sao:Namếc ( ? m)";
            }
            int idMAP = mapNrNamec[id];
            int idZone = zoneNrNamec[id];
            if (idMAP < 0) {
                return getDisPlayer(pl, id, temp);
            }
            map.Map mapObj = MapService.gI().getMapById(idMAP);
            if (mapObj == null || mapObj.zones == null || idZone < 0 || idZone >= mapObj.zones.size()) {
                return getDisPlayer(pl, id, temp);
            }
            Integer[] sttMap = {7, 8, 9, 10, 11, 12, 13, 25, 31, 32, 33, 34, 43};
            Zone z = mapObj.zones.get(idZone);
            if (z != null && z.map != null && !z.items.isEmpty()) {
                ItemMap it = z.getItemMapByTempId(temp);
                if (it != null && it.zone != null && it.zone.map != null) {
                    if (pl.zone.map.mapId == it.zone.map.mapId) {
                        if (pl.zone.zoneId == it.zone.zoneId) {
                            if ((pl.location.x - it.x) / 10 > 0) {
                                return (id + 1) + " Sao:" + Math.abs((pl.location.x - it.x) / 10) + " m(<-)";
                            } else if ((pl.location.x - it.x) / 10 < 0) {
                                return (id + 1) + " Sao:" + Math.abs((pl.location.x - it.x) / 10) + " m(->)";
                            } else {
                                return (id + 1) + " Sao";
                            }
                        }
                        return (id + 1) + " Sao:đây kv " + it.zone.zoneId;
                    } else {
                        List<Integer> check = Arrays.asList(sttMap);
                        if (check.contains(pl.zone.map.mapId)) {
                            int index = findIndex(pl.zone.map.mapId);
                            int indexMap = findIndex(idMAP);
                            int w = 0;
                            if (index >= 0 && indexMap >= 0) {
                                for (int map : findIndex(index, indexMap)) {
                                    map.Map wm = MapService.gI().getMapById(map);
                                    if (wm != null) {
                                        w += wm.mapWidth;
                                    }
                                }
                            }
                            return (id + 1) + " Sao:" + z.map.mapName + " (" + Math.abs((pl.location.x - it.x - w) / 10) + " m)";
                        } else {
                            return (id + 1) + " Sao:Namếc ( ? m)";
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return getDisPlayer(pl, id, temp);
    }

    public String getDisPlayer(Player pl, int id, short temp) {
        try {
            if (pl == null || pl.zone == null || pl.zone.map == null) {
                return (id + 1) + " Sao:Namếc ( ? m)";
            }
            String nPlayer = pNrNamec[id];
            Integer[] sttMap = {7, 8, 9, 10, 11, 12, 13, 25, 31, 32, 33, 34, 43};
            Player player = Client.gI().getPlayer(idpNrNamec[id]);
            if (player != null && player.isPl() && player.zone != null && player.zone.map != null) {
                int idMAP = player.zone.map.mapId;
                if (pl.zone.map.mapId == player.zone.map.mapId) {
                    if (pl.zone.zoneId == player.zone.zoneId) {
                        if ((pl.location.x - player.location.x) / 10 > 0) {
                            return (id + 1) + " Sao:" + Math.abs((pl.location.x - player.location.x) / 10) + " m(<-)(" + nPlayer + ")";
                        } else if ((pl.location.x - player.location.x) / 10 < 0) {
                            return (id + 1) + " Sao:" + Math.abs((pl.location.x - player.location.x) / 10) + " m(->)(" + nPlayer + ")";
                        } else {
                            return (id + 1) + " Sao(" + nPlayer + ")";
                        }
                    }
                    return (id + 1) + " Sao:đây kv " + player.zone.zoneId + " (" + nPlayer + ")";
                } else {
                    List<Integer> check = Arrays.asList(sttMap);
                    if (check.contains(pl.zone.map.mapId)) {
                        int index = findIndex(pl.zone.map.mapId);
                        int indexMap = findIndex(idMAP);
                        int w = 0;
                        if (index >= 0 && indexMap >= 0) {
                            for (int map : findIndex(index, indexMap)) {
                                map.Map wm = MapService.gI().getMapById(map);
                                if (wm != null) {
                                    w += wm.mapWidth;
                                }
                            }
                        }
                        return (id + 1) + " Sao:" + player.zone.map.mapName + " (" + Math.abs((pl.location.x - player.location.x - w) / 10) + " m)(" + nPlayer + ")";
                    } else {
                        return (id + 1) + " Sao:Namếc ( ? m)";
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        if (isReinit) {
            return getDisStone(pl, id, (short) 362);
        }
        return (id + 1) + " Sao:Namếc ( ? m)";
    }

    public String getDisStone(Player pl, int id, short temp) {
        try {
            if (pl == null || pl.zone == null || pl.zone.map == null) {
                return "Hóa thạch Ngọc Rồng:Namếc ( ? m)";
            }
            if (id < 0 || id >= mapNrNamec.length || id >= zoneNrNamec.length) {
                return "Hóa thạch Ngọc Rồng:Namếc ( ? m)";
            }
            int idMAP = mapNrNamec[id];
            int idZone = zoneNrNamec[id];
            if (idMAP < 0) {
                return "Hóa thạch Ngọc Rồng:Namếc ( ? m)";
            }
            map.Map mapObj = MapService.gI().getMapById(idMAP);
            if (mapObj == null || mapObj.zones == null || idZone < 0 || idZone >= mapObj.zones.size()) {
                return "Hóa thạch Ngọc Rồng:Namếc ( ? m)";
            }
            Integer[] sttMap = {7, 8, 9, 10, 11, 12, 13, 25, 31, 32, 33, 34, 43};
            Zone z = mapObj.zones.get(idZone);
            if (z != null && z.map != null && !z.items.isEmpty()) {
                ItemMap it = z.getItemMapByTempId(temp);
                if (it != null && it.zone != null && it.zone.map != null) {
                    if (pl.zone.map.mapId == it.zone.map.mapId) {
                        if (pl.zone.zoneId == it.zone.zoneId) {
                            if ((pl.location.x - it.x) / 10 > 0) {
                                return "Hóa thạch Ngọc Rồng:" + Math.abs((pl.location.x - it.x) / 10) + " m(<-)";
                            } else if ((pl.location.x - it.x) / 10 < 0) {
                                return "Hóa thạch Ngọc Rồng:" + Math.abs((pl.location.x - it.x) / 10) + " m(->)";
                            } else {
                                return "Hóa thạch Ngọc Rồng";
                            }
                        }
                        return "Hóa thạch Ngọc Rồng:đây kv " + it.zone.zoneId;
                    } else {
                        List<Integer> check = Arrays.asList(sttMap);
                        if (check.contains(pl.zone.map.mapId)) {
                            int index = findIndex(pl.zone.map.mapId);
                            int indexMap = findIndex(idMAP);
                            int w = 0;
                            if (index >= 0 && indexMap >= 0) {
                                for (int map : findIndex(index, indexMap)) {
                                    map.Map wm = MapService.gI().getMapById(map);
                                    if (wm != null) {
                                        w += wm.mapWidth;
                                    }
                                }
                            }
                            return "Hóa thạch Ngọc Rồng:" + z.map.mapName + " (" + Math.abs((pl.location.x - it.x - w) / 10) + " m)";
                        } else {
                            return "Hóa thạch Ngọc Rồng:Namếc ( ? m)";
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "Hóa thạch Ngọc Rồng:Namếc ( ? m)";
    }

    public byte findIndex(int id) {
        Integer[] sttMap = {7, 8, 9, 10, 11, 12, 13, 25, 31, 32, 33, 34, 43};
        for (byte i = 0; i < sttMap.length; i++) {
            if (sttMap[i] == id) {
                return i;
            }
        }
        return -1;
    }

    public List<Integer> findIndex(int start, int stop) {
        List<Integer> a = new ArrayList<>();
        Integer[] sttMap = {7, 8, 9, 10, 11, 12, 13, 25, 31, 32, 33, 34, 43};
        if (start < stop) {
            for (int i = start; i < stop; i++) {
                a.add(sttMap[i]);
            }
        } else {
            for (int i = stop; i < start; i++) {
                a.add(sttMap[i]);
            }
        }
        return a;
    }

    public boolean pickNamekBall(Player player, Item item) {
        if (player == null || item == null || item.template == null) {
            return false;
        }
        if (!event.EventManager.NGOC_RONG_NAMEC) {
            Service.gI().sendThongBao(player, "Sự kiện Ngọc Rồng Namek hiện đang tạm đóng");
            return false;
        }
        try {
            switch (item.template.id) {
                case 362:
                    Service.gI().sendThongBao(player, "Chỉ là cục đá, vác chi cho nặng");
                    return false;
                case 353:
                case 354:
                case 355:
                case 356:
                case 357:
                case 358:
                case 359:
                    int idx = item.template.id - 353;
                    boolean picked = false;
                    boolean notOpen = false;
                    boolean alreadyHolding = false;
                    boolean alreadyTaken = false;
                    synchronized (this) {
                        if (System.currentTimeMillis() < this.tOpenNrNamec) {
                            notOpen = true;
                        } else if (player.idNRNM != -1) {
                            alreadyHolding = true;
                        } else if (player.zone == null || player.zone.map == null) {
                            return false;
                        } else if (this.idpNrNamec[idx] != -1) {
                            alreadyTaken = true;
                        } else {
                            player.idNRNM = item.template.id;
                            this.mapNrNamec[idx] = player.zone.map.mapId;
                            this.nameNrNamec[idx] = player.zone.map.mapName;
                            this.zoneNrNamec[idx] = (byte) player.zone.zoneId;
                            this.pNrNamec[idx] = player.name;
                            this.idpNrNamec[idx] = (int) player.id;
                            player.lastTimePickNRNM = System.currentTimeMillis();
                            picked = true;
                        }
                    }
                    if (picked) {
                        PlayerService.gI().changeAndSendTypePK(player, ConstPlayer.PK_ALL);
                        if (player.pet != null) {
                            PlayerService.gI().changeAndSendTypePK(player.pet, ConstPlayer.PK_ALL);
                        }
                        Service.gI().sendFlagBag(player);
                        return true;
                    }
                    if (notOpen) {
                        Service.gI().sendThongBao(player, "Chỉ là cục đá, vác chi cho nặng");
                    } else if (alreadyHolding) {
                        Service.gI().sendThongBao(player, "Ngọc quá bự, bạn chỉ có thể mang theo 1 viên");
                    } else if (alreadyTaken) {
                        Service.gI().sendThongBao(player, "Viên ngọc này đã có người nhặt");
                    }
                    return false;
            }
            return false;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public void run() {
        while (ServerManager.isRunning) {
            try {
                if (!event.EventManager.NGOC_RONG_NAMEC) {
                    Thread.sleep(2000);
                    continue;
                }
                synchronized (this) {
                    if (this.isReinit && this.lastTimeReinit - System.currentTimeMillis() <= 0) {
                        removeStoneNrNamec();
                        initNgocRongNamec((byte) 0);
                        this.isReinit = false;
                    }
                    if (Util.canDoWithTime(this.lastTimeReInitNRNM, 600000)) {
                        removeStoneNrNamec();
                        reInitNgocRongNamec();
                        this.lastTimeReInitNRNM = System.currentTimeMillis();
                    }
                }

                Thread.sleep(1000);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    public void dropNamekBall(Player pl) {
        if (pl == null || pl.isPet || pl.isBoss) {
            return;
        }
        ItemMap itemToDrop = null;
        Zone dropZone = null;
        boolean dropped = false;
        synchronized (this) {
            if (pl.idNRNM == -1) {
                return;
            }
            if (pl.idNRNM < 353 || pl.idNRNM > 359) {
                pl.idNRNM = -1;
                return;
            }
            int ballId = pl.idNRNM;
            int idx = ballId - 353;
            if (pl.zone != null && pl.zone.map != null && pl.location != null) {
                int x = pl.location.x;
                int y = pl.zone.map.yPhysicInTop(x, 100);
                dropZone = pl.zone;
                itemToDrop = new ItemMap(dropZone, ballId, 1, x, y, -1);
                this.mapNrNamec[idx] = dropZone.map.mapId;
                this.nameNrNamec[idx] = dropZone.map.mapName;
                this.zoneNrNamec[idx] = (byte) dropZone.zoneId;
            } else {
                this.mapNrNamec[idx] = -1;
                this.nameNrNamec[idx] = "";
                this.zoneNrNamec[idx] = -1;
            }
            this.pNrNamec[idx] = "";
            this.idpNrNamec[idx] = -1;
            pl.idNRNM = -1;
            dropped = true;
        }
        if (dropped) {
            if (dropZone != null && itemToDrop != null) {
                Service.gI().dropItemMap(dropZone, itemToDrop);
            }
            PlayerService.gI().changeAndSendTypePK(pl, ConstPlayer.NON_PK);
            if (pl.pet != null) {
                PlayerService.gI().changeAndSendTypePK(pl.pet, ConstPlayer.NON_PK);
            }
            Service.gI().sendFlagBag(pl);
        }
    }

    //Rồng Thần đã xuất hiện, không thể nhặt ngọc được nữa
    public void menuCheckTeleNamekBall(Player pl) {
        String nrnm = "";
        for (int i = 0; i < 7; i++) {
            nrnm += NgocRongNamecService.gI().getDis(pl, i, (short) (353 + i)) + "\n";
        }
        if (pl.idNRNM != -1) {
            NpcService.gI().createMenuConMeo(pl, ConstNpc.CONFIRM_TELE_NAMEC, 2294, nrnm.trim(), "Kết thúc");
            return;
        }
        NpcService.gI().createMenuConMeo(pl, ConstNpc.CONFIRM_TELE_NAMEC, 2294, nrnm.trim(), "Đến ngay\nViên " + (pl.idGo + 1) + " Sao\n50 ngọc", "Kết thúc");
    }
}
