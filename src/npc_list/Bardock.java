package npc_list;

import consts.ConstNpc;
import map.service.ChangeMapService;
import npc.Npc;
import player.Player;
import services.PlayerService;
import services.Service;
import services.TaskService;
import utils.Util;

/**
 *
 * @author By beardev
 *
 */
public class Bardock extends Npc {

    private static final int MAX_GOLDEN_PEAS = 25;
    private static final long REGEN_INTERVAL_MS = 900_000L; // 15 phút / 1 hạt
    private static final int[] TREE_MAPS = {161, 162, 163};

    public Bardock(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    private void refreshGoldenPeas(Player player) {
        if (player == null || player.inventory == null) {
            return;
        }
        synchronized (player.inventory) {
            long now = System.currentTimeMillis();
            if (player.lastTimeGoldenPea <= 0) {
                player.lastTimeGoldenPea = now;
                return;
            }
            long elapsed = now - player.lastTimeGoldenPea;
            if (elapsed >= REGEN_INTERVAL_MS && player.goldenPeaCount < MAX_GOLDEN_PEAS) {
                int gained = (int) (elapsed / REGEN_INTERVAL_MS);
                player.goldenPeaCount = Math.min(MAX_GOLDEN_PEAS, player.goldenPeaCount + gained);
                player.lastTimeGoldenPea = now - (elapsed % REGEN_INTERVAL_MS);
            }
        }
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (!TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
                refreshGoldenPeas(player);
                this.createOtherMenu(player, ConstNpc.BASE_MENU,
                        "Cây Đậu Vàng hồi 1 hạt mỗi 15 phút (tối đa " + MAX_GOLDEN_PEAS + " hạt).\nHiện có: "
                        + player.goldenPeaCount + "/" + MAX_GOLDEN_PEAS + " hạt Đậu Vàng.\nBạn muốn làm gì?",
                        "Thu hoạch\nĐậu Vàng\n[" + player.goldenPeaCount + "/" + MAX_GOLDEN_PEAS + "]",
                        "Ăn Đậu Vàng\n(+50% HP/KI,\n+5% SĐ 10s)",
                        "Rừng Nguyên Thủy\n(Janemba / Fu)",
                        "Về Đảo Kamê",
                        "Đóng");
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (player.idMark.isBaseMenu()) {
                refreshGoldenPeas(player);
                switch (select) {
                    case 0 -> Service.gI().sendThongBao(player, "Bạn đang có " + player.goldenPeaCount + "/" + MAX_GOLDEN_PEAS + " hạt Đậu Vàng (hồi 1 hạt mỗi 15 phút).");
                    case 1 -> {
                        if (player == null || player.inventory == null) {
                            return;
                        }
                        boolean ate = false;
                        synchronized (player.inventory) {
                            refreshGoldenPeas(player);
                            if (player.goldenPeaCount > 0) {
                                player.goldenPeaCount -= 1;
                                ate = true;
                            }
                        }
                        if (!ate) {
                            Service.gI().sendThongBao(player, "Đã hết hạt Đậu Vàng! Hãy quay lại sau 15 phút.");
                            return;
                        }
                        long healHp = (long) player.nPoint.hpMax * 50L / 100L;
                        long healMp = (long) player.nPoint.mpMax * 50L / 100L;
                        player.nPoint.setHp(Math.min((long) player.nPoint.hpMax, player.nPoint.hp + healHp));
                        player.nPoint.setMp(Math.min((long) player.nPoint.mpMax, player.nPoint.mp + healMp));
                        player.lastTimeBuffGoldenPea = System.currentTimeMillis();
                        player.nPoint.calPoint();
                        PlayerService.gI().sendInfoHpMp(player);
                        Service.gI().point(player);
                        Service.gI().sendThongBao(player, "Đã ăn Đậu Vàng! Hồi 50% HP/KI và +5% Sức đánh trong 10 giây.");
                    }
                    case 2 -> {
                        int targetMap = TREE_MAPS[Util.nextInt(0, TREE_MAPS.length - 1)];
                        ChangeMapService.gI().changeMapBySpaceShip(player, targetMap, -1, 350);
                    }
                    case 3 -> ChangeMapService.gI().changeMapBySpaceShip(player, 5, -1, 500);
                    default -> {
                    }
                }
            }
        }
    }
}
