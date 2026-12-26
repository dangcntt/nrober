package npc_list;

import clan.Clan;
import clan.ClanMember;
import consts.ConstMob;
import consts.ConstNpc;
import java.lang.ref.WeakReference;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import map.Zone;
import mob.Mob;
import mob_bigboss.GauTuongCuop;
import npc.Npc;
import player.Player;
import server.Client;
import services.ClanService;
import services.Service;
import services_dungeon.GiaiCuuMiNuongService;
import shop.ShopService;
import utils.Util;

/**
 *
 * @author By beardev
 *
 */
public class GiuMaDauBo extends Npc {

    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final Map<Integer, Long> CLAN_LAST_SPAWN_DAY = new ConcurrentHashMap<>();
    private static final Map<Integer, WeakReference<GauTuongCuop>> CLAN_ACTIVE_BOSS = new ConcurrentHashMap<>();

    public GiuMaDauBo(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            this.createOtherMenu(player, ConstNpc.BASE_MENU, "Ngươi đang muốn tìm mảnh vỡ và mảnh hồn bông tai Porata trong truyền thuyết, ta sẽ đưa ngươi đến đó ?",
                    "Khiêu chiến\nBoss", "Điểm danh\n+1 Capsule\nBang", "OK", "Cửa Hàng\nBang hội", "Giải cứu\nMị Nương", "Từ chối");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player) || !player.idMark.isBaseMenu()) {
            return;
        }
        switch (select) {
            case 0 -> {
                Zone zone = player.zone;
                if (zone == null) {
                    return;
                }

                Clan clan = player.clan;
                if (clan == null) {
                    Service.gI().sendThongBao(player, "Bạn không có trong bang hội!");
                    return;
                }

                long today = LocalDate.now(VN_ZONE).toEpochDay();
                GauTuongCuop gauTuong;
                synchronized (clan) {
                    List<ClanMember> membersSnapshot = new ArrayList<>(clan.members);
                    ClanMember member = membersSnapshot.stream()
                            .filter(m -> m.id == player.id || (m.name != null && m.name.equals(player.name)))
                            .findFirst()
                            .orElse(null);

                    if (member == null || member.role != Clan.LEADER) {
                        Service.gI().sendThongBao(player, "Chỉ bang chủ mới có quyền gọi Gấu Tướng Cướp!");
                        return;
                    }

                    List<Player> inGameSnapshot = new ArrayList<>(clan.membersInGame);
                    long membersInZone = inGameSnapshot.stream()
                            .filter(p -> p != null && p.zone != null && p.zone.equals(zone))
                            .count();

                    if (membersInZone < 3) {
                        Service.gI().sendThongBao(player, "Cần ít nhất 3 thành viên bang hội!");
                        return;
                    }

                    WeakReference<GauTuongCuop> activeRef = CLAN_ACTIVE_BOSS.get(clan.id);
                    GauTuongCuop activeBoss = activeRef != null ? activeRef.get() : null;
                    if (activeBoss != null && !activeBoss.isDie()) {
                        Service.gI().sendThongBao(player, "Bang hội của bạn đang có Gấu Tướng Cướp chưa bị hạ gục!");
                        return;
                    }

                    Long lastDay = CLAN_LAST_SPAWN_DAY.get(clan.id);
                    if (lastDay != null && lastDay == today) {
                        Service.gI().sendThongBao(player, "Bang hội của bạn đã khiêu chiến Gấu Tướng Cướp hôm nay rồi!");
                        return;
                    }

                    // Tạo Gấu Tướng Cướp
                    Mob mobBase = new Mob();
                    mobBase.tempId = ConstMob.GAU_TUONG_CUOP;
                    mobBase.level = 1;
                    mobBase.location = new player.Location();
                    mobBase.location.x = player.location.x + Util.nextInt(-30, 30);
                    mobBase.location.y = player.location.y;
                    mobBase.zone = zone;
                    mobBase.point.setHpFull(2_000_000_000);
                    mobBase.point.sethp(mobBase.point.getHpFull());
                    mobBase.pDame = (byte) 50;
                    mobBase.pTiemNang = 0;
                    mobBase.setTiemNang();
                    gauTuong = new GauTuongCuop(mobBase);
                    CLAN_LAST_SPAWN_DAY.put(clan.id, today);
                    CLAN_ACTIVE_BOSS.put(clan.id, new WeakReference<>(gauTuong));
                }

                synchronized (zone.mobs) {
                    zone.mobs.add(gauTuong);
                }
                for (Player p : zone.getPlayers()) {
                    Service.gI().loadMob(p, gauTuong);
                }
                Service.gI().sendThongBao(player, "Gấu Tướng Cướp đã xuất hiện!");
            }

            case 1 -> {
                Clan clan = player.clan;
                if (clan == null) {
                    Service.gI().sendThongBao(player, "Bạn cần gia nhập bang hội để điểm danh.");
                    return;
                }
                List<ClanMember> notifyMembers = null;
                String failMsg = null;
                synchronized (clan) {
                    synchronized (player.inventory) {
                        if (player.clan != clan) {
                            failMsg = "Bạn cần gia nhập bang hội để điểm danh.";
                        } else if (player.event == null || player.event.luotNhanCapsuleBang == 0) {
                            failMsg = "Bạn đã nhận Capsule Bang hôm nay rồi.";
                        } else {
                            player.event.luotNhanCapsuleBang = 0;
                            player.lastClanCheckIn = System.currentTimeMillis();
                            clan.capsuleClan += 1;
                            notifyMembers = new ArrayList<>(clan.getMembers());
                            for (ClanMember cm : notifyMembers) {
                                if (cm.id == player.id) {
                                    cm.memberPoint += 1;
                                    cm.clanPoint += 1;
                                    break;
                                }
                            }
                        }
                    }
                }
                if (failMsg != null) {
                    Service.gI().sendThongBao(player, failMsg);
                    return;
                }
                Service.gI().sendThongBao(player, "Bạn đã điểm danh và nhận được 1 Capsule Bang.");
                if (notifyMembers != null) {
                    for (ClanMember cm : notifyMembers) {
                        Player pl = Client.gI().getPlayer(cm.id);
                        if (pl != null) {
                            ClanService.gI().sendMyClan(pl);
                        }
                    }
                }
            }

            case 2 -> {
                if (player.nPoint.power < 40_000_000_000L) {
                    Service.gI().sendThongBao(player, "KHÔNG ĐỦ SỨC MẠNH");
                } else {
                    if (player.idMark != null) {
                        player.idMark.setGoToGiuMa(true);
                    }
                    player.type = 5;
                    player.maxTime = 5;
                    Service.gI().Transport(player);
                }
            }
            case 3 -> {
                ShopService.gI().opendShop(player, "SHOP_CLAN", false);
            }
            case 4 -> {
                GiaiCuuMiNuongService.gI().joinOrOpen(player);
            }
            default -> {
            }
        }
    }
}
