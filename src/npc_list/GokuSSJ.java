package npc_list;

import consts.ConstNpc;
import event.EventManager;
import npc.Npc;
import player.Player;
import map.service.ChangeMapService;
import services.Service;

/**
 *
 * @author By beardev
 * 
 */

public class GokuSSJ extends Npc {

    public GokuSSJ(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            switch (this.mapId) {
                case 0 -> {
                    if (EventManager.FEATURE_NEW_MAPS_193_200) {
                        this.createOtherMenu(player, ConstNpc.BASE_MENU, "Chào " + player.name + ", ngươi muốn đến Võ Đài Siêu Cấp gặp Đại Thiên Sứ không?",
                                "Võ Đài\nSiêu Cấp", "Vũ Trụ 6\n(Map 193)", "Đóng");
                    } else {
                        this.createOtherMenu(player, ConstNpc.BASE_MENU, "Chào " + player.name + ", ngươi muốn đến Võ Đài Siêu Cấp gặp Đại Thiên Sứ không?",
                                "Võ Đài\nSiêu Cấp", "Đóng");
                    }
                }
                case 80 ->
                    this.createOtherMenu(player, ConstNpc.BASE_MENU, "Ta mới hạ Fide, nhưng nó đã kịp đào 1 cái lỗ\nHành tinh này sắp nổ tung rồi\nMau lượn thôi",
                            "Chuồn");
                case 131 ->
                    this.createOtherMenu(player, ConstNpc.BASE_MENU, "Đây là đâu? Xong cmnr", "Bó tay", "Về chỗ cũ");
                default ->
                    super.openBaseMenu(player);
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            switch (player.idMark.getIndexMenu()) {
                case ConstNpc.BASE_MENU -> {
                    if (this.mapId == 131) {
                        if (select == 1) {
                            ChangeMapService.gI().changeMapBySpaceShip(player, 80, -1, 870);
                        }
                    } else if (this.mapId == 80) {
                        if (select == 0) {
                            ChangeMapService.gI().changeMapBySpaceShip(player, 131, -1, 870);
                        }
                    } else if (this.mapId == 0) {
                        if (select == 0) {
                            ChangeMapService.gI().changeMapBySpaceShip(player, 145, -1, 400);
                        } else if (select == 1 && EventManager.FEATURE_NEW_MAPS_193_200) {
                            if (!player.isAdmin() && (player.nPoint == null || player.nPoint.power < 15_000_000_000L)) {
                                Service.gI().sendThongBao(player, "Cần đạt ít nhất 15 Tỷ sức mạnh để tiến vào Lõi Hủy Diệt U6!");
                                return;
                            }
                            ChangeMapService.gI().changeMapBySpaceShip(player, 193, -1, 160);
                        }
                    }
                }
            }
        }
    }
}
