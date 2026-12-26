package services_dungeon;

import map.phoban.BanDoKhoBau;
import item.Item;
import java.util.ArrayList;
import java.util.List;
import map.Zone;
import player.Player;
import services.InventoryService;
import services.Service;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class TreasureUnderSeaService {

    private static TreasureUnderSeaService instance;

    public static TreasureUnderSeaService gI() {
        if (instance == null) {
            instance = new TreasureUnderSeaService();
        }
        return instance;
    }

    public List<BanDoKhoBau> banDoKhoBaus;

    private TreasureUnderSeaService() {
        this.banDoKhoBaus = new ArrayList<>();
        for (int i = 0; i < BanDoKhoBau.AVAILABLE; i++) {
            this.banDoKhoBaus.add(new BanDoKhoBau(i));
        }
    }

    public void addMapBanDoKhoBau(int id, Zone zone) {
        this.banDoKhoBaus.get(id).getZones().add(zone);
    }

    public void openBanDoKhoBau(Player player, byte level) {
        if (level >= 1 && level <= 110) {
            if (player.clan != null) {
                synchronized (player.clan) {
                    if (player.clan.BanDoKhoBau != null) {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                        return;
                    }
                    Item item = InventoryService.gI().findItemBag(player, 611);
                    if (item != null && item.quantity > 0) {
                        BanDoKhoBau banDoKhoBau = null;
                        for (BanDoKhoBau bdkb : this.banDoKhoBaus) {
                            if (!bdkb.isOpened) {
                                banDoKhoBau = bdkb;
                                break;
                            }
                        }
                        if (banDoKhoBau != null) {
                            boolean isNewDay = Util.isAfterMidnight(player.lastTimeJoinBDKB);
                            if (!isNewDay && player.timesPerDayBDKB >= 3) {
                                Service.gI().sendThongBao(player, "Bạn đã vào hang kho báu 3 lần trong hôm nay, hẹn gặp lại ngày mai");
                                return;
                            }

                            banDoKhoBau.openBanDoKhoBau(player, player.clan, level);
                            if (player.clan.BanDoKhoBau != null) {
                                InventoryService.gI().subQuantityItemsBag(player, item, 1);
                                InventoryService.gI().sendItemBags(player);
                                player.timesPerDayBDKB = isNewDay ? 1 : player.timesPerDayBDKB + 1;
                                player.lastTimeJoinBDKB = player.clan.lastTimeOpenBanDoKhoBau;
                            }
                        } else {
                            Service.gI().sendThongBao(player, "Hang kho báu đã đầy, hãy quay lại sau 30 phút");
                        }
                    } else {
                        Service.gI().sendThongBao(player, "Không tìm thấy bản đồ kho báu");
                    }
                }
            } else {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
            }
        }
    }
}
