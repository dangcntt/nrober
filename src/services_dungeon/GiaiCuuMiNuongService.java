package services_dungeon;

import clan.Clan;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import map.Map;
import map.Zone;
import map.phoban.GiaiCuuMiNuong;
import map.service.ChangeMapService;
import map.service.MapService;
import player.Player;
import services.Service;

/**
 * Quản lý mở / vào phó bản Giải cứu Mị Nương và giới hạn lượt ngày.
 */
public class GiaiCuuMiNuongService {

    private static GiaiCuuMiNuongService instance;

    public static GiaiCuuMiNuongService gI() {
        if (instance == null) {
            instance = new GiaiCuuMiNuongService();
        }
        return instance;
    }

    private static class PlayerRunRecord {
        final int clanId;
        final LocalDate date;

        PlayerRunRecord(int clanId, LocalDate date) {
            this.clanId = clanId;
            this.date = date;
        }
    }

    private final ConcurrentHashMap<Integer, GiaiCuuMiNuong> activeSlots = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, LocalDate> clanLastRunDate = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, PlayerRunRecord> playerLastRunRecord = new ConcurrentHashMap<>();

    private GiaiCuuMiNuongService() {
    }

    private boolean canPlayerJoinClanToday(Player pl, int clanId, LocalDate today) {
        if (pl.isAdmin()) {
            return true;
        }
        PlayerRunRecord rec = this.playerLastRunRecord.get(pl.id);
        if (rec == null || !today.equals(rec.date)) {
            return true;
        }
        return rec.clanId == clanId;
    }

    private void markPlayerJoined(Player pl, int clanId, LocalDate today) {
        this.playerLastRunRecord.put(pl.id, new PlayerRunRecord(clanId, today));
    }

    public void joinOrOpen(Player player) {
        if (player == null || player.zone == null) {
            return;
        }
        Clan clan = player.clan;
        if (clan == null) {
            Service.gI().sendThongBao(player, "Bạn cần gia nhập bang hội để tham gia Giải cứu Mị Nương!");
            return;
        }

        LocalDate today = LocalDate.now();

        // Nếu bang hội đang có phó bản mở -> cho vào thẳng map 183
        GiaiCuuMiNuong existing = clan.giaiCuuMiNuong;
        if (existing != null && existing.isOpened) {
            if (!canPlayerJoinClanToday(player, clan.id, today)) {
                Service.gI().sendThongBao(player, "Hôm nay bạn đã tham gia Giải cứu Mị Nương cùng bang hội khác!");
                return;
            }
            Zone targetZone = existing.getMapById(GiaiCuuMiNuong.MAP_THANH_CO_1);
            if (targetZone != null) {
                markPlayerJoined(player, clan.id, today);
                int y = targetZone.map.yPhysicInTop(120, 456);
                ChangeMapService.gI().changeMapYardrat(player, targetZone, 120, y > 0 ? y : 480);
            }
            return;
        }

        GiaiCuuMiNuong dungeon;
        Zone openZone = player.zone;
        List<Player> clanMembersInZone = new ArrayList<>();
        synchronized (clan) {
            if (clan.giaiCuuMiNuong != null && clan.giaiCuuMiNuong.isOpened) {
                GiaiCuuMiNuong existingOpen = clan.giaiCuuMiNuong;
                if (!canPlayerJoinClanToday(player, clan.id, today)) {
                    Service.gI().sendThongBao(player, "Hôm nay bạn đã tham gia Giải cứu Mị Nương cùng bang hội khác!");
                    return;
                }
                Zone targetZone = existingOpen.getMapById(GiaiCuuMiNuong.MAP_THANH_CO_1);
                if (targetZone != null) {
                    markPlayerJoined(player, clan.id, today);
                    int y = targetZone.map.yPhysicInTop(120, 456);
                    ChangeMapService.gI().changeMapYardrat(player, targetZone, 120, y > 0 ? y : 480);
                }
                return;
            }

            // Mở phó bản mới
            DayOfWeek dow = today.getDayOfWeek();
            boolean isWeekend = (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY);
            if (!isWeekend && !player.isAdmin()) {
                Service.gI().sendThongBao(player, "Phó bản Giải cứu Mị Nương chỉ mở vào Thứ 7 và Chủ Nhật!");
                return;
            }

            if (!clan.isLeader(player)) {
                Service.gI().sendThongBao(player, "Chỉ bang chủ mới có quyền mở phó bản Giải cứu Mị Nương!");
                return;
            }

            LocalDate lastClanDate = this.clanLastRunDate.get(clan.id);
            if (today.equals(lastClanDate) && !player.isAdmin()) {
                Service.gI().sendThongBao(player, "Bang hội của bạn đã tham gia Giải cứu Mị Nương hôm nay rồi!");
                return;
            }

            if (!canPlayerJoinClanToday(player, clan.id, today)) {
                Service.gI().sendThongBao(player, "Hôm nay bạn đã tham gia Giải cứu Mị Nương cùng bang hội khác!");
                return;
            }

            for (Player pl : new ArrayList<>(openZone.getPlayers())) {
                if (pl != null && pl.isPl() && pl.clan != null && pl.clan.id == clan.id) {
                    clanMembersInZone.add(pl);
                }
            }
            if (clanMembersInZone.size() < GiaiCuuMiNuong.MIN_MEMBERS_IN_ZONE && !player.isAdmin()) {
                Service.gI().sendThongBao(player, "Cần ít nhất " + GiaiCuuMiNuong.MIN_MEMBERS_IN_ZONE + " thành viên bang hội đứng cùng khu!");
                return;
            }

            if (clan.capsuleClan < GiaiCuuMiNuong.CAPSULE_COST) {
                Service.gI().sendThongBao(player, "Bang hội cần ít nhất " + GiaiCuuMiNuong.CAPSULE_COST + " Capsule Bang để mở phó bản!");
                return;
            }

            dungeon = allocateSlot();
            if (dungeon == null) {
                Service.gI().sendThongBao(player, "Phó bản Giải cứu Mị Nương hiện đã đầy, vui lòng quay lại sau!");
                return;
            }

            clan.capsuleClan -= GiaiCuuMiNuong.CAPSULE_COST;
            clan.update();
            clan.sendMyClanForAllMember();
            this.clanLastRunDate.put(clan.id, today);

            dungeon.open(player, clan);
        }

        Zone entryZone = dungeon.getMapById(GiaiCuuMiNuong.MAP_THANH_CO_1);
        if (entryZone != null) {
            int spawnY = entryZone.map.yPhysicInTop(120, 456);
            int finalY = spawnY > 0 ? spawnY : 480;
            for (Player member : clanMembersInZone) {
                if (!canPlayerJoinClanToday(member, clan.id, today)) {
                    Service.gI().sendThongBao(member, "Hôm nay bạn đã tham gia cùng bang hội khác nên không thể vào!");
                    continue;
                }
                markPlayerJoined(member, clan.id, today);
                ChangeMapService.gI().changeMapYardrat(member, entryZone, 120, finalY);
                Service.gI().sendThongBao(member, "Phó bản Giải cứu Mị Nương đã mở! Hãy tiêu diệt hết quái vật tại Thành cổ 1!");
            }
        }
    }

    private synchronized GiaiCuuMiNuong allocateSlot() {
        Map map183 = MapService.gI().getMapById(GiaiCuuMiNuong.MAP_THANH_CO_1);
        Map map184 = MapService.gI().getMapById(GiaiCuuMiNuong.MAP_THANH_CO_2);
        Map map185 = MapService.gI().getMapById(GiaiCuuMiNuong.MAP_THANH_CO_3);
        if (map183 == null || map184 == null || map185 == null) {
            return null;
        }
        int maxSlots = Math.min(map183.zones.size(), Math.min(map184.zones.size(), map185.zones.size()));
        for (int i = 0; i < maxSlots; i++) {
            if (!this.activeSlots.containsKey(i)) {
                GiaiCuuMiNuong dungeon = new GiaiCuuMiNuong(i, map183.zones.get(i), map184.zones.get(i), map185.zones.get(i));
                this.activeSlots.put(i, dungeon);
                return dungeon;
            }
        }
        return null;
    }

    public void releaseSlot(GiaiCuuMiNuong dungeon) {
        if (dungeon != null) {
            this.activeSlots.remove(dungeon.slotIndex, dungeon);
        }
    }
}
