package npc_list;

import consts.ConstNpc;
import npc.Npc;
import player.Player;
import map.service.ChangeMapService;
import utils.Util;

import java.time.LocalTime;
import java.util.Calendar;
import services.Service;
import utils.TimeUtil;

public class Tapion extends Npc {

    public Tapion(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player) && player.idMark.isBaseMenu()) {
            if (mapId == 19) {
                this.createOtherMenu(player, ConstNpc.BASE_MENU, "Ác quỷ truyền thuyết Hirudegarn\nđã thoát khỏi phong ấn ngàn năm\nHãy giúp tôi chế ngự nó\n(Mở cửa lúc 15h và 22h)", "OK", "Từ chối");
            } else if (mapId == 126) {
                this.createOtherMenu(player, ConstNpc.BASE_MENU, "Tôi sẽ đưa bạn về", "OK", "Từ chối");
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player) && player.idMark.isBaseMenu()) {
            switch (select) {
                case 0 -> {
                    if (mapId == 19) {
                        if (!event.EventManager.HIRUDEGARN_EVENT) {
                            Service.gI().sendThongBao(player, "Sự kiện Ác quỷ Hirudegarn hiện đang tạm đóng!");
                            return;
                        }
                        Calendar calendar = Calendar.getInstance();
                        int hour = calendar.get(Calendar.HOUR_OF_DAY);
                        if (hour == 15 || hour == 22) {
                            ChangeMapService.gI().changeMapNonSpaceship(player, 126, 200 + Util.nextInt(-100, 100), 360);
                        } else {
                            Service.gI().sendThongBao(player, "Vui lòng quay lại vào lúc 15h hoặc 22h");
                        }
                    } else if (mapId == 126) {
                        ChangeMapService.gI().changeMapNonSpaceship(player, 19, 1000 + Util.nextInt(-100, 100), 360);
                    }
                }
            }
        }
    }
}