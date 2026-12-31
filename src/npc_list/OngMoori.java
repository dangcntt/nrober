package npc_list;

import map.service.NpcService;
import player.Player;
import services.Service;
import services.TaskService;

public class OngMoori extends OngGohan {

    public OngMoori(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (!TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
                if (services.DivineAscensionService.gI().canAccess(player)) {
                    this.createOtherMenu(player, consts.ConstNpc.BASE_MENU,
                            "Con cố gắng theo Trưởng Lão Guru học thành tài, đừng lo lắng cho ta.",
                            "Chuyển Sinh\nThần Cảnh\n(120 tỷ)", "Đóng");
                } else {
                    NpcService.gI().createTutorial(player, tempId, this.avartar,
                            "Con cố gắng theo Trưởng Lão Guru học thành tài, đừng lo lắng cho ta.");
                }
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (player.idMark.isBaseMenu()) {
                switch (select) {
                    case 0 -> {
                        if (services.DivineAscensionService.gI().canAccess(player)) {
                            services.DivineAscensionService.gI().openMainMenu(player);
                        }
                    }
                }
            }
        }
    }
}
