package npc_list;
import clan.Clan;
import clan.ClanMember;
import consts.ConstNpc;
import map.phoban.DestronGas;
import services_dungeon.DestronGasService;
import npc.Npc;
import static npc.NpcFactory.PLAYERID_OBJECT;
import player.Player;
import map.service.NpcService;
import services.Service;
import services_func.Input;
import utils.TimeUtil;

public class MrPoPo extends Npc {

    public MrPoPo(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (this.mapId == 0) {
                if (player.clan != null) {
                    this.createOtherMenu(player, ConstNpc.BASE_MENU, "Thượng Đế vừa phát hiện ra 1 loại khí đang âm thầm\nhủy diệt mọi mầm sống trên Trái Đất,\nnó được gọi là Destron Gas.\nTa sẽ đưa các cậu đến nơi ấy, các cậu đã sẵn sàng chưa?",
                            "Thông tin\nChi tiết", "Top 100\nBang hội", "Thành tích\nBang", "OK", "Từ chối");
                } else {
                    this.createOtherMenu(player, ConstNpc.BASE_MENU, "Thượng Đế vừa phát hiện ra 1 loại khí đang âm thầm\nhủy diệt mọi mầm sống trên Trái Đất,\nnó được gọi là Destron Gas.\nTa sẽ đưa các cậu đến nơi ấy, các cậu đã sẵn sàng chưa?",
                            "Thông tin\nChi tiết", "Top 100\nBang hội", "OK", "Từ chối");
                }
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (this.mapId == 0) {
                if (player.idMark.isBaseMenu()) {
                    if (player.clan == null) {
                        switch (select) {
                            case 0 ->
                                NpcService.gI().createTutorial(player, tempId, this.avartar, ConstNpc.HUONG_DAN_KHI_GAS_HUY_DIET);
                            case 1 ->
                                Service.gI().showTopClanKhiGas(player);
                            case 2 ->
                                NpcService.gI().createTutorial(player, tempId, this.avartar, "Hãy vào bang hội trước");
                        }
                        return;
                    }
                    switch (select) {
                        case 0 ->
                            NpcService.gI().createTutorial(player, tempId, this.avartar, ConstNpc.HUONG_DAN_KHI_GAS_HUY_DIET);
                        case 1 ->
                            Service.gI().showTopClanKhiGas(player);
                        case 2 ->
                            Service.gI().showMyTopClanKhiGas(player);
                        case 3 -> {
                            Clan clan = player.clan;
                            if (clan != null) {
                                ClanMember cm = clan.getClanMember((int) player.id);
                                if (cm != null) {
                                    if (cm.getNumDateFromJoinTimeToToday() < 2) {
                                        NpcService.gI().createTutorial(player, tempId, this.avartar,
                                                "Gia nhập bang hội trên 2 ngày mới được tham gia");
                                        return;
                                    }
                                    if (player.getSession() == null || !player.getSession().actived) {
                                        Service.gI().sendThongBao(player, "Vui lòng mở thành viên trước");
                                        return;
                                    }
                                    if (clan.KhiGasHuyDiet != null) {
                                        createOtherMenu(player, 2,
                                                "Bang hội của cậu đang tham gia Destron Gas cấp độ " + clan.KhiGasHuyDiet.level + "\n"
                                                + "cậu có muốn đi cùng họ không ? ("
                                                + TimeUtil.convertTimeNow(clan.KhiGasHuyDiet.getLastTimeOpen())
                                                + " trước)", "Đồng ý", "Từ chối");
                                        return;
                                    }
                                    if (!clan.isLeader(player)) {
                                        NpcService.gI().createTutorial(player, tempId, this.avartar, "Chức năng chỉ dành cho bang chủ");
                                        return;
                                    }
                                    if (clan.members.size() < DestronGas.N_PLAYER_CLAN) {
                                        NpcService.gI().createTutorial(player, tempId, this.avartar,
                                                "Bang hội phải có ít nhất 5 thành viên mới có thể tham gia");
                                        return;
                                    }
                                    Input.gI().createFormChooseLevelKGHD(player);
                                }
                            }
                        }
                    }
                } else if (player.idMark.getIndexMenu() == 2) {
                    if (select == 0 && player.clan != null) {
                        Clan clan = player.clan;
                        ClanMember cm = clan.getClanMember((int) player.id);
                        if (cm == null || cm.getNumDateFromJoinTimeToToday() < 2) {
                            NpcService.gI().createTutorial(player, tempId, this.avartar,
                                    "Gia nhập bang hội trên 2 ngày mới được tham gia");
                            return;
                        }
                        if (player.getSession() == null || !player.getSession().actived) {
                            Service.gI().sendThongBao(player, "Vui lòng mở thành viên trước");
                            return;
                        }
                        if (clan.KhiGasHuyDiet == null) {
                            if (!clan.isLeader(player)) {
                                NpcService.gI().createTutorial(player, tempId, this.avartar, "Chức năng chỉ dành cho bang chủ");
                                return;
                            }
                            if (clan.members.size() < DestronGas.N_PLAYER_CLAN) {
                                NpcService.gI().createTutorial(player, tempId, this.avartar,
                                        "Bang hội phải có ít nhất 5 thành viên mới có thể tham gia");
                                return;
                            }
                            Object obj = PLAYERID_OBJECT.get(player.id);
                            if (obj == null) {
                                Service.gI().sendThongBao(player, "Không tìm thấy cấp độ đã chọn, vui lòng chọn lại!");
                                return;
                            }
                            try {
                                DestronGasService.gI().openKhiGasHuyDiet(player, Byte.parseByte(String.valueOf(obj)));
                            } catch (NumberFormatException e) {
                                Service.gI().sendThongBao(player, "Cấp độ không hợp lệ, vui lòng chọn lại!");
                            }
                        } else {
                            DestronGasService.gI().openKhiGasHuyDiet(player, (byte) 0);
                        }
                    }
                }
            }
        }
    }
}
