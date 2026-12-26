package event;

import consts.ConstNpc;
import item.Item;
import item.Item.ItemOption;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.Service;
import services.TaskService;
import utils.Util;

public class NoiBanh extends Npc {

    public NoiBanh(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!EventManager.HUNG_VUONG && !EventManager.TRUNG_THU) {
            Service.gI().sendThongBao(player, "Sự kiện Nồi Bánh hiện đang tạm đóng!");
            return;
        }
        createOtherMenu(player, 0, "Xin chào " + player.name + "\nTôi là nồi nấu bánh.\nBạn cần gì?",
                "Tự nấu\nbánh",
                "Từ chối");
    }

    @Override
    public void confirmMenu(Player pl, int select) {
        if (canOpenNpc(pl)) {
            if (!EventManager.HUNG_VUONG && !EventManager.TRUNG_THU) {
                Service.gI().sendThongBao(pl, "Sự kiện Nồi Bánh hiện đang tạm đóng!");
                return;
            }
            switch (pl.idMark.getIndexMenu()) {
                case 0 -> {
                    switch (select) {
                        case 0 -> {
                            if (EventManager.TRUNG_THU) {
                                createOtherMenu(pl, 2, "Chọn loại bánh Trung Thu muốn nấu:",
                                        "Bánh TT\nGà Quay",
                                        "Bánh TT\nHạt Sen",
                                        "Từ chối");
                            } else if (EventManager.HUNG_VUONG) {
                                createOtherMenu(pl, 1, "Chọn loại bánh Hùng Vương muốn nấu:",
                                        "Nấu\nBánh Dầy",
                                        "Nấu\nBánh Chưng",
                                        "Từ chối");
                            }
                        }
                        default -> {
                        }
                    }
                }
                case 1 -> {
                    if (!EventManager.HUNG_VUONG) {
                        return;
                    }
                    switch (select) {
                        case 0 -> cookBanhDay(pl);
                        case 1 -> cookBanhChung(pl);
                        default -> {
                        }
                    }
                }
                case 2 -> {
                    if (!EventManager.TRUNG_THU) {
                        return;
                    }
                    switch (select) {
                        case 0 -> cookBanhTrungThuGaQuay(pl);
                        case 1 -> cookBanhTrungThuHatSen(pl);
                        default -> {
                        }
                    }
                }
            }
        }
    }

    private void cookBanhDay(Player pl) {
        synchronized (pl.inventory) {
            Item comnep = InventoryService.gI().findItemBag(pl, 1546);
            Item botgao = InventoryService.gI().findItemBag(pl, 1547);
            Item muoitieu = InventoryService.gI().findItemBag(pl, 1545);
            Item chalua = InventoryService.gI().findItemBag(pl, 1544);
            if (comnep != null && botgao != null && muoitieu != null && chalua != null
                    && comnep.quantity >= 99 && botgao.quantity >= 10
                    && muoitieu.quantity >= 10 && chalua.quantity >= 1) {
                if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                    Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                    return;
                }
                Item banh_day = ItemService.gI().createNewItem((short) 1542);
                banh_day.itemOptions.add(new ItemOption(93, 30));
                if (!InventoryService.gI().addItemBag(pl, banh_day)) {
                    Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(pl, comnep, 99);
                InventoryService.gI().subQuantityItemsBag(pl, botgao, 10);
                InventoryService.gI().subQuantityItemsBag(pl, muoitieu, 10);
                InventoryService.gI().subQuantityItemsBag(pl, chalua, 1);
                InventoryService.gI().sendItemBags(pl);
                pl.point_sukien += 1;
                server.Manager.isTopSukienChanged = true;
                Service.gI().sendThongBao(pl, "Bạn nhận được Bánh dày (+1 điểm Đua Top)!");
            } else {
                Service.gI().sendThongBao(pl, "Không đủ nguyên liệu");
            }
        }
    }

    private void cookBanhChung(Player pl) {
        synchronized (pl.inventory) {
            Item comnep1 = InventoryService.gI().findItemBag(pl, 1546);
            Item dauxanh = InventoryService.gI().findItemBag(pl, 1548);
            Item thittuoi = InventoryService.gI().findItemBag(pl, 1549);
            if (comnep1 != null && dauxanh != null && thittuoi != null
                    && comnep1.quantity >= 99 && dauxanh.quantity >= 99
                    && thittuoi.quantity >= 99) {
                if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                    Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                    return;
                }
                Item banh_chung = ItemService.gI().createNewItem((short) 1556);
                banh_chung.itemOptions.add(new ItemOption(93, 30));
                if (!InventoryService.gI().addItemBag(pl, banh_chung)) {
                    Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(pl, comnep1, 99);
                InventoryService.gI().subQuantityItemsBag(pl, dauxanh, 99);
                InventoryService.gI().subQuantityItemsBag(pl, thittuoi, 99);
                InventoryService.gI().sendItemBags(pl);
                pl.point_sukien += 1;
                server.Manager.isTopSukienChanged = true;
                Service.gI().sendThongBao(pl, "Bạn nhận được Bánh chưng (+1 điểm Đua Top)!");
            } else {
                Service.gI().sendThongBao(pl, "Không đủ nguyên liệu");
            }
        }
    }

    private void cookBanhTrungThuGaQuay(Player pl) {
        synchronized (pl.inventory) {
            Item botMi = InventoryService.gI().findItemBag(pl, 888);
            Item dauXanhTT = InventoryService.gI().findItemBag(pl, 889);
            Item trungVit = InventoryService.gI().findItemBag(pl, 886);
            Item gaQuay = InventoryService.gI().findItemBag(pl, 887);
            if (botMi != null && dauXanhTT != null && trungVit != null && gaQuay != null
                    && botMi.quantity >= 10 && dauXanhTT.quantity >= 10
                    && trungVit.quantity >= 10 && gaQuay.quantity >= 1) {
                if (InventoryService.gI().getCountEmptyBag(pl) < 2) {
                    Service.gI().sendThongBao(pl, "Hành trang cần ít nhất 2 ô trống!");
                    return;
                }
                Item banhGaQuay = ItemService.gI().createNewItem((short) 890);
                banhGaQuay.itemOptions.add(new ItemOption(93, 30));
                if (!InventoryService.gI().addItemBag(pl, banhGaQuay)) {
                    Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(pl, botMi, 10);
                InventoryService.gI().subQuantityItemsBag(pl, dauXanhTT, 10);
                InventoryService.gI().subQuantityItemsBag(pl, trungVit, 10);
                InventoryService.gI().subQuantityItemsBag(pl, gaQuay, 1);
                String msg = "Bạn nhận được Bánh trung thu Gà quay";
                if (Util.isTrue(20, 100) && InventoryService.gI().getCountEmptyBag(pl) > 0) {
                    Item banhThapCam = ItemService.gI().createNewItem((short) 891);
                    banhThapCam.itemOptions.add(new ItemOption(93, 30));
                    if (InventoryService.gI().addItemBag(pl, banhThapCam)) {
                        msg += " và 1 Bánh trung thu thập cẩm";
                    }
                }
                InventoryService.gI().sendItemBags(pl);
                pl.point_sukien += 1;
                server.Manager.isTopSukienChanged = true;
                Service.gI().sendThongBao(pl, msg + " (+1 điểm Đua Top)!");
            } else {
                Service.gI().sendThongBao(pl, "Cần: 10 Bột mì, 10 Đậu xanh, 10 Trứng vịt muối, 1 Gà quay");
            }
        }
    }

    private void cookBanhTrungThuHatSen(Player pl) {
        synchronized (pl.inventory) {
            Item botMi2 = InventoryService.gI().findItemBag(pl, 888);
            Item dauXanhTT2 = InventoryService.gI().findItemBag(pl, 889);
            Item hatSen = InventoryService.gI().findItemBag(pl, 1312);
            if (botMi2 != null && dauXanhTT2 != null && hatSen != null
                    && botMi2.quantity >= 10 && dauXanhTT2.quantity >= 10
                    && hatSen.quantity >= 10) {
                if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                    Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                    return;
                }
                Item banhHatSen = ItemService.gI().createNewItem((short) 1313);
                banhHatSen.itemOptions.add(new ItemOption(93, 30));
                if (!InventoryService.gI().addItemBag(pl, banhHatSen)) {
                    Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(pl, botMi2, 10);
                InventoryService.gI().subQuantityItemsBag(pl, dauXanhTT2, 10);
                InventoryService.gI().subQuantityItemsBag(pl, hatSen, 10);
                InventoryService.gI().sendItemBags(pl);
                pl.point_sukien += 1;
                server.Manager.isTopSukienChanged = true;
                Service.gI().sendThongBao(pl, "Bạn nhận được Bánh trung thu Hạt sen (+1 điểm Đua Top)!");
            } else {
                Service.gI().sendThongBao(pl, "Cần: 10 Bột mì, 10 Đậu xanh, 10 Hạt sen");
            }
        }
    }
}
