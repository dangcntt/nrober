package npc_list;

import consts.ConstNpc;
import item.Item;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import map.service.NpcService;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import services_func.Input;
import utils.Util;
import map.*;

/**
 *
 * @author By beardev
 */
public class DuaHau extends Npc {

    public DuaHau(int mapId, int status, int cx, int cy, int tempId, int avatar) {
        super(mapId, status, cx, cy, tempId, avatar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (player.DuaHauEgg == null) {
            Service.gI().sendThongBao(player, "Bạn chưa trồng dưa hấu!");
            return;
        }
        if (player.DuaHauEgg.getSecondDone() <= 0) {
            this.createOtherMenu(player, ConstNpc.CO_THE_THU_HOACH, "Dưa hấu đã chín, bạn có thể thu hoạch!", "Thu hoạch", "Từ chối");
        } else {
            int timeLeft = player.DuaHauEgg.getSecondDone();
            int hours = timeLeft / 3600;
            int minutes = (timeLeft % 3600) / 60;
            int seconds = timeLeft % 60;
            String timeFormatted = String.format("%02d:%02d:%02d", hours, minutes, seconds);
            this.createOtherMenu(player, ConstNpc.CHUA_THE_THU_HOACH,
                    "Dưa hấu đang lớn.\nCòn khoảng " + timeFormatted + " nữa sẽ chín.", "Đóng");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player) || player.DuaHauEgg == null) {
            return;
        }
        switch (player.idMark.getIndexMenu()) {
            case ConstNpc.CO_THE_THU_HOACH:
                if (select == 0) {
                    player.DuaHauEgg.openEgg();
                }
                break;
        }
    }
}
