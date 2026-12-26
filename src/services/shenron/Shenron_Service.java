package services.shenron;

import consts.ConstNpc;
import services.shenron.Shenron_Event;
import item.Item;
import player.Player;
import services.ItemService;
import services.ItemService;
import services.Service;
import services.Service;
import map.service.NpcService;
import services.InventoryService;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class Shenron_Service {

    private static Shenron_Service instance;

    public static final short NGOC_RONG_1_SAO = 925;
    public static final short NGOC_RONG_2_SAO = 926;
    public static final short NGOC_RONG_3_SAO = 927;
    public static final short NGOC_RONG_4_SAO = 928;
    public static final short NGOC_RONG_5_SAO = 929;
    public static final short NGOC_RONG_6_SAO = 930;
    public static final short NGOC_RONG_7_SAO = 931;

    public static Shenron_Service gI() {
        if (instance == null) {
            instance = new Shenron_Service();
        }
        return instance;
    }

    public void openMenuSummonShenron(Player pl, int type) {
        if (!event.EventManager.SHENRON_EVENT) {
            Service.gI().sendThongBao(pl, "Sự kiện Triệu hồi Rồng Băng hiện đang tạm đóng!");
            return;
        }
        pl.idMark.setShenronType(type);
        NpcService.gI().createMenuConMeo(pl, ConstNpc.SUMMON_SHENRON_EVENT, -1, "Bạn có muốn gọi Rồng Băng không ?",
                "Đồng ý", "Từ chối");
    }

    public void summonShenron(Player player) {
        if (player == null || player.zone == null || player.inventory == null) {
            return;
        }
        if (!event.EventManager.SHENRON_EVENT) {
            Service.gI().sendThongBao(player, "Sự kiện Triệu hồi Rồng Băng hiện đang tạm đóng!");
            return;
        }
        if (player.zone.map.mapId == 0 || player.zone.map.mapId == 7 || player.zone.map.mapId == 14) {
            Service.gI().sendThongBao(player, "Không thể gọi rồng ở đây");
            return;
        }
        Shenron_Event shenron;
        synchronized (player.inventory) {
            if (!checkShenronBall(player)) {
                return;
            }
            if (player.isShenronAppear || player.shenronEvent != null) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            if (!Util.canDoWithTime(player.lastTimeShenronAppeared, Shenron_Event.timeResummonShenron)) {
                int timeLeft = (int) ((Shenron_Event.timeResummonShenron - (System.currentTimeMillis() - player.lastTimeShenronAppeared)) / 1000);
                Service.gI().sendThongBao(player, "Vui lòng đợi " + (timeLeft < 7200 ? timeLeft + " giây" : timeLeft / 60 + " phút") + " nữa");
                return;
            }
            java.util.List<Item> bagSnap = InventoryService.gI().copyItemsBag(player);
            try {
                for (int i = NGOC_RONG_1_SAO; i <= NGOC_RONG_7_SAO; i++) {
                    Item ball = InventoryService.gI().findItemBag(player, i);
                    if (ball == null || ball.quantity < 1) {
                        player.inventory.itemsBag = bagSnap;
                        Item it = ItemService.gI().createNewItem((short) i);
                        Service.gI().sendThongBao(player, "Bạn còn thiếu 1 viên " + it.template.name);
                        return;
                    }
                    InventoryService.gI().subQuantityItemsBag(player, ball, 1);
                }
            } catch (Exception ex) {
                player.inventory.itemsBag = bagSnap;
                utils.Logger.logException(Shenron_Service.class, ex);
                Service.gI().sendThongBao(player, "Không thể trừ ngọc rồng, vui lòng thử lại!");
                return;
            }
            shenron = new Shenron_Event();
            shenron.setPlayer(player);
            shenron.setZone(player.zone);
            player.shenronEvent = shenron;
            player.isShenronAppear = true;
            Shenron_Manager.gI().add(shenron);
            player.point_sukien += 10;
            server.Manager.isTopSukienChanged = true;
        }
        InventoryService.gI().sendItemBags(player);
        shenron.activeShenron(true, Shenron_Event.DRAGON_EVENT);
        shenron.sendBlackGokuhesShenron();
        Service.gI().sendThongBao(player, "Triệu hồi Rồng Băng thành công (+10 điểm Đua Top)!");
    }

    private boolean checkShenronBall(Player pl) {
        for (int i = NGOC_RONG_1_SAO; i <= NGOC_RONG_7_SAO; i++) {
            if (!InventoryService.gI().isExistItemBag(pl, i)) {
                Item it = ItemService.gI().createNewItem((short) i);
                Service.gI().sendThongBao(pl, "Bạn còn thiếu 1 viên " + it.template.name);
                return false;
            }
        }
        return true;
    }
}
