package npc_list;

import consts.ConstNpc;
import item.Item;
import map.service.ChangeMapService;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.Service;
import services.TaskService;
import utils.Util;

public class GranolaNpc extends Npc {

    private static final int[] CEREAL_MAPS = {108, 109, 110, 152};
    private static final int MENU_GRANOLA = ConstNpc.BASE_MENU;

    public GranolaNpc(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
                return;
            }
            this.createOtherMenu(player, MENU_GRANOLA,
                    "Ta là Granola, chiến binh cuối cùng của tộc Cereal.\nQuân đoàn Heeters đang lẩn trốn ở vùng băng giá!\nBạn cần ta giúp gì?",
                    "Triệu hồi\nRồng Cereal",
                    "Rừng băng\n(Săn Heeters)",
                    "Về Đảo Kamê",
                    "Đóng");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (player.idMark.getIndexMenu() != MENU_GRANOLA) {
            return;
        }
        switch (select) {
            case 0 -> {
                boolean summoned = false;
                synchronized (player.inventory) {
                    Item nr1 = InventoryService.gI().findItemBag(player, 14);
                    Item nr2 = InventoryService.gI().findItemBag(player, 15);
                    if (nr1 != null && nr1.quantity >= 1 && nr2 != null && nr2.quantity >= 1) {
                        InventoryService.gI().subQuantityItemsBag(player, nr1, 1);
                        InventoryService.gI().subQuantityItemsBag(player, nr2, 1);
                        player.lastTimeBuffCereal = System.currentTimeMillis();
                        summoned = true;
                    }
                }
                if (!summoned) {
                    Service.gI().sendThongBao(player, "Cần 1 Ngọc Rồng 1 sao và 1 Ngọc Rồng 2 sao để triệu hồi Rồng Cereal!");
                    return;
                }
                InventoryService.gI().sendItemBags(player);
                player.nPoint.calPoint();
                Service.gI().point(player);
                Service.gI().sendThongBaoAllPlayer("Rồng Thần Cereal ban cho " + player.name + " +50% HP, KI, Sức đánh trong 60 phút!");
            }
            case 1 -> {
                int targetMap = CEREAL_MAPS[Util.nextInt(0, CEREAL_MAPS.length - 1)];
                ChangeMapService.gI().changeMapBySpaceShip(player, targetMap, -1, 350);
            }
            case 2 -> ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, 500);
            default -> {
            }
        }
    }
}
