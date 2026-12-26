package npc_list;

import utils.Functions;
import clan.Clan;
import clan.ClanMember;
import consts.ConstNpc;
import consts.ConstPlayer;
import consts.ConstTask;
import item.Item;
import item.Item.ItemOption;
import java.util.ArrayList;
import npc.Npc;
import player.Player;
import server.Client;
import services.ClanService;
import services.InventoryService;
import services.ItemService;
import map.service.NpcService;
import services.Service;
import services.TaskService;
import map.service.ChangeMapService;
import services_func.Input;
import utils.TimeUtil;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class DrDrief extends Npc {

    private static final int MENU_RED_RIBBON = 598;

    public DrDrief(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player pl) {
        if (canOpenNpc(pl)) {
            if (this.mapId == 84) {
                this.createOtherMenu(pl, ConstNpc.BASE_MENU,
                        "Tàu Vũ Trụ của ta có thể đưa cậu đến hành tinh khác chỉ trong 3 giây. Cậu muốn đi đâu?",
                        pl.gender == ConstPlayer.TRAI_DAT ? "Đến\nTrái Đất" : pl.gender == ConstPlayer.NAMEC ? "Đến\nNamếc" : "Đến\nXayda");
            } else if (this.mapId == 153) {

                ArrayList<String> menu = new ArrayList<>();
                Clan clan = pl.clan;
                if (clan != null) {
                    if (clan.isLeader(pl)) {
                        menu.add("Chức năng\nbang hội");
                    }
                    menu.add("Nhiệm vụ Bang\n[" + pl.playerTask.clanTask.leftTask + "/" + ConstTask.MAX_CLAN_TASK + "]");
                }
                menu.add("Đảo Kame");
                menu.add("Từ chối");
                String[] menus = menu.toArray(String[]::new);

                this.createOtherMenu(pl, ConstNpc.BASE_MENU, "Tôi có thể giúp gì cho bang hội của bạn ?", menus);
            } else if (!TaskService.gI().checkDoneTaskTalkNpc(pl, this)) {
                if (pl.playerTask != null && pl.playerTask.taskMain != null && pl.playerTask.taskMain.id == 7) {
                    NpcService.gI().createTutorial(pl, this.avartar, "Hãy lên đường cứu đứa bé nhà tôi\nChắc bây giờ nó đang sợ hãi lắm rồi");
                } else {
                    this.createOtherMenu(pl, ConstNpc.BASE_MENU,
                            "Tàu Vũ Trụ của ta có thể đưa cậu đến hành tinh khác chỉ trong 3 giây. Cậu muốn đi đâu?",
                            "Đến\nNamếc", "Đến\nXayda", "Siêu thị", "Đổi quà\nRed Ribbon");
                }
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (this.mapId == 84) {
                ChangeMapService.gI().changeMapBySpaceShip(player, player.gender + 24, -1, -1);
            } else if (this.mapId == 153) {
                OUTER:
                switch (player.idMark.getIndexMenu()) {
                    case ConstNpc.BASE_MENU -> {
                        Clan clan = player.clan;
                        if (clan != null) {
                            if (clan.isLeader(player)) {
                                switch (select) {
                                    case 0 ->
                                        createOtherMenu(player, 1, "Tôi có thể giúp gì cho bang hội của bạn ?", "Đổi tên\ntên bang\nviết tắt", "Chọn ngẫu nhiên tên bang viết tắt", "Nâng cấp Bang hội", "Đóng");
                                    case 1 -> {
                                        if (player.playerTask.clanTask.template != null) {
                                            if (player.playerTask.clanTask.isDone()) {
                                                createOtherMenu(player, ConstNpc.MENU_CLAN_TASK, "Nhiệm vụ đã hoàn thành, hãy nhận " + ((player.playerTask.clanTask.level + 1) * 10) + " capsule bang", "Nhận\nthưởng", "Đóng");
                                                break;
                                            }
                                            createOtherMenu(player, ConstNpc.MENU_CLAN_TASK, "Nhiệm vụ hiện tại: " + player.playerTask.clanTask.getName() + ". Đã hạ được " + player.playerTask.clanTask.count, "OK", "Hủy bỏ\nNhiệm vụ\nnày");
                                        } else {
                                            TaskService.gI().changeClanTask(this, player, (byte) Util.nextInt(5));
                                        }
                                    }
                                    case 2 ->
                                        ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, -1);
                                    default -> {
                                    }
                                }
                            } else {
                                switch (select) {
                                    case 0 -> {
                                        if (player.playerTask.clanTask.template != null) {
                                            if (player.playerTask.clanTask.isDone()) {
                                                createOtherMenu(player, ConstNpc.MENU_CLAN_TASK, "Nhiệm vụ đã hoàn thành, hãy nhận " + ((player.playerTask.clanTask.level + 1) * 10) + " capsule bang", "Nhận\nthưởng", "Đóng");
                                                break;
                                            }
                                            createOtherMenu(player, ConstNpc.MENU_CLAN_TASK, "Nhiệm vụ hiện tại: " + player.playerTask.clanTask.getName() + ". Đã hạ được " + player.playerTask.clanTask.count, "OK", "Hủy bỏ\nNhiệm vụ\nnày");
                                        } else {
                                            TaskService.gI().changeClanTask(this, player, (byte) Util.nextInt(5));
                                        }
                                    }
                                    case 1 ->
                                        ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, -1);
                                    default -> {
                                    }
                                }
                            }
                        } else {
                            if (select == 0) {
                                ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, -1);
                            }
                        }
                    }
                    case 1 -> {
                        Clan clan;
                        switch (select) {
                            case 0 ->
                                Input.gI().createFormBangHoi(player);
                            case 1 -> {
                                clan = player.clan;
                                if (clan != null) {
                                    if (clan.isLeader(player)) {
                                        String tenvt = null;
                                        long waitTimeUpdate = 0L;
                                        synchronized (clan) {
                                            if (Util.canDoWithTime(clan.timeUpdateClan, 60000)) {
                                                clan.timeUpdateClan = System.currentTimeMillis();
                                                tenvt = Functions.generateRandomCharacters(Util.nextInt(2, 4));
                                                clan.name2 = tenvt;
                                            } else {
                                                waitTimeUpdate = clan.timeUpdateClan;
                                            }
                                        }
                                        if (tenvt != null) {
                                            clan.update();
                                            Service.gI().sendThongBao(player, "[" + tenvt + "] OK");
                                        } else {
                                            Service.gI().sendThongBao(player, "Vui lòng đợi " + TimeUtil.getTimeLeft(waitTimeUpdate, 60) + " nữa");
                                        }
                                    }
                                }
                            }
                            case 2 -> {
                                clan = player.clan;
                                if (clan != null) {
                                    int level = clan.level;
                                    if (clan.isLeader(player)) {
                                        if (level >= 10) {
                                            Service.gI().sendThongBao(player, "Đang ở cấp độ cao nhất.");
                                            return;
                                        }
                                        String npcSay = "Cần " + Util.formatNumber(ClanService.gI().capsule(clan)) + " capsule bang [đang có " + Util.formatNumber(clan.capsuleClan) + " capsule bang] để nâng cấp bang hội lên cấp " + (level + 1);
                                        npcSay += "\n+1 tối đa số lượng thành viên";
                                        if (level > 1) {
                                            npcSay += "\n+1 ô trống tối đa rương bang.";
                                        }
                                        npcSay += "\n+Mở bán bùa bang cấp " + (level + 1);
                                        createOtherMenu(player, ConstNpc.MENU_CLAN_UP, npcSay, "Đồng ý", "Từ chối");
                                    }
                                }
                            }
                            default -> {
                            }
                        }
                    }
                    case ConstNpc.MENU_CLAN_UP -> {
                        if (select != 0) {
                            return;
                        }
                        Clan clan = player.clan;
                        if (clan != null) {
                            boolean upgraded = false;
                            int newLevel = 0;
                            int missingCapsule = 0;
                            boolean isMaxLevel = false;
                            ArrayList<ClanMember> notifyMembers = null;
                            synchronized (clan) {
                                if (!clan.isLeader(player)) {
                                    return;
                                }
                                if (clan.level >= 10) {
                                    isMaxLevel = true;
                                } else {
                                    int capsuleCan = ClanService.gI().capsule(clan);
                                    int capsuleBang = clan.capsuleClan;
                                    if (capsuleBang >= capsuleCan) {
                                        clan.capsuleClan -= capsuleCan;
                                        clan.level++;
                                        clan.maxMember++;
                                        newLevel = clan.level;
                                        upgraded = true;
                                        notifyMembers = new ArrayList<>(clan.getMembers());
                                    } else {
                                        missingCapsule = capsuleCan - capsuleBang;
                                    }
                                }
                            }
                            if (isMaxLevel) {
                                Service.gI().sendThongBao(player, "Đang ở cấp độ cao nhất.");
                                return;
                            }
                            if (upgraded) {
                                Service.gI().sendThongBao(player, "Chúc mừng bang hội của bạn đã lên cấp " + newLevel);
                                if (notifyMembers != null) {
                                    for (ClanMember cm : notifyMembers) {
                                        Player pl = Client.gI().getPlayer(cm.id);
                                        if (pl != null) {
                                            ClanService.gI().sendMyClan(pl);
                                        }
                                    }
                                }
                            } else {
                                Service.gI().sendThongBao(player, "Không đủ capsule bang, cần " + Util.formatNumber(missingCapsule) + " capsule bang nữa.");
                            }
                        }
                    }
                    case ConstNpc.MENU_CLAN_TASK -> {
                        if (player.playerTask.clanTask.template != null) {
                            switch (select) {
                                case 0 -> {
                                    if (player.playerTask.clanTask.isDone()) {
                                        TaskService.gI().payClanTask(player);
                                    }
                                }
                                case 1 -> {
                                    if (!player.playerTask.clanTask.isDone()) {
                                        createOtherMenu(player, ConstNpc.MENU_CLAN_TASK_REMOVE, "Bạn có chắc muốn hủy nhiệm vụ này?\nNếu hủy nhiệm vụ bạn sẽ mất 1 lượt nhiệm vụ trong ngày.", "Đồng ý", "Từ chối");
                                    }
                                }
                            }
                        }
                    }
                    case ConstNpc.MENU_CLAN_TASK_REMOVE -> {
                        if (player.playerTask.clanTask.template != null) {
                            if (select == 0 && !player.playerTask.clanTask.isDone()) {
                                TaskService.gI().removeClanTask(player);
                            }
                        }
                    }
                    default -> {
                    }
                }
            } else if (player.idMark.isBaseMenu()) {
                switch (select) {
                    case 0 ->
                        ChangeMapService.gI().changeMapBySpaceShip(player, 25, -1, -1);
                    case 1 ->
                        ChangeMapService.gI().changeMapBySpaceShip(player, 26, -1, -1);
                    case 2 ->
                        ChangeMapService.gI().changeMapBySpaceShip(player, 84, -1, -1);
                    case 3 ->
                        this.createOtherMenu(player, MENU_RED_RIBBON,
                                "Điểm Red Ribbon / Heeters của bạn: " + player.point_sukien1
                                + "\nCải trang Xên nhí & Fide vàng tự tăng +1% HP/KI/SĐ mỗi điểm (tối đa +20%).",
                                "Đổi CT\nXên nhí\n(20 điểm)",
                                "Đổi CT\nFide vàng\n(20 điểm)",
                                "2 Thỏi vàng\n(5 điểm)",
                                "Đóng");
                }
            } else if (player.idMark.getIndexMenu() == MENU_RED_RIBBON) {
                switch (select) {
                    case 0 -> exchangeRedRibbonCostume(player, (short) 1600, "CT Xên nhí", 20);
                    case 1 -> exchangeRedRibbonCostume(player, (short) 629, "CT Fide vàng", 20);
                    case 2 -> {
                        synchronized (player.inventory) {
                            if (player.point_sukien1 < 5) {
                                Service.gI().sendThongBao(player, "Cần ít nhất 5 điểm Red Ribbon!");
                                return;
                            }
                            if (InventoryService.gI().getCountEmptyBag(player) <= 0) {
                                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                                return;
                            }
                            Item tv = ItemService.gI().createNewItem((short) 457, 2);
                            if (!InventoryService.gI().addItemBag(player, tv)) {
                                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                                return;
                            }
                            player.point_sukien1 -= 5;
                        }
                        InventoryService.gI().sendItemBags(player);
                        Service.gI().sendThongBao(player, "Đã đổi 2 Thỏi vàng!");
                    }
                    default -> {
                    }
                }
            }
        }
    }

    private void exchangeRedRibbonCostume(Player player, short itemId, String label, int cost) {
        synchronized (player.inventory) {
            if (player.point_sukien1 < cost) {
                Service.gI().sendThongBao(player, "Cần ít nhất " + cost + " điểm Red Ribbon!");
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(player) <= 0) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                return;
            }
            Item ct = ItemService.gI().createNewItem(itemId);
            ct.itemOptions.add(new ItemOption(50, 20));
            ct.itemOptions.add(new ItemOption(77, 20));
            ct.itemOptions.add(new ItemOption(103, 20));
            if (!InventoryService.gI().addItemBag(player, ct)) {
                Service.gI().sendThongBao(player, "Hành trang đã đầy!");
                return;
            }
            player.point_sukien1 -= cost;
        }
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Đã nhận " + label + " vĩnh viễn!");
    }
}
