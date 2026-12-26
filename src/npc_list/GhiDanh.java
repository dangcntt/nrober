package npc_list;

import consts.ConstNpc;
import item.Item;
import matches.dai_hoi_vo_thuat.The23rdMartialArtCongressService;
import matches.dai_hoi_vo_thuat.WorldMartialArtsTournamentService;
import matches.giai_dau.The23rdMartialArtCongressManager;
import npc.Npc;
import player.Inventory;
import player.Player;
import services.InventoryService;
import services.ItemService;
import map.service.NpcService;
import services.PlayerService;
import services.Service;
import map.service.ChangeMapService;
import server.Manager;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class GhiDanh extends Npc {

    private static final long MAX_GOLD_CHALLENGE = 1_000_000_000L;

    public GhiDanh(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player pl) {
        if (canOpenNpc(pl)) {
            switch (this.mapId) {
                case 42, 43, 44 ->
                    this.createOtherMenu(pl, ConstNpc.MAY_DAM, "Tính điểm máy đấm nào các thí sinh\nMáy đấm đằng kia không phải tôi.",
                            "Top 100\n Trái đất",
                            "Top 100\nNamek",
                            "Top 100\nXayda",
                            "Xem điểm",
                            "Đóng");
                case 52 ->
                    WorldMartialArtsTournamentService.menu(this, pl);
                case 129 -> {
                    if (Util.isAfterMidnight(pl.lastTimePKDHVT23)) {
                        pl.goldChallenge = 50_000;
                        pl.rubyChallenge = 2;
                        pl.levelWoodChest = 0;
                    }
                    long goldchallenge = pl.goldChallenge;
                    long rubychallenge = pl.rubyChallenge;
                    // Hướng dẫn thêm - Hủy\nđăng kí - về dhvt
                    String[] menuselect;
                    if (pl.levelWoodChest == 0) {
                        menuselect = new String[]{"Hướng\ndẫn\nthêm", "Thi đấu\n" + Util.numberToMoney(rubychallenge) + " ngọc", "Thi đấu\n" + Util.numberToMoney(goldchallenge) + " vàng", "Về\nĐại Hội\nVõ Thuật"};
                    } else {
                        menuselect = new String[]{"Hướng\ndẫn\nthêm", "Thi đấu\n" + Util.numberToMoney(rubychallenge) + " ngọc", "Thi đấu\n" + Util.numberToMoney(goldchallenge) + " vàng", "Nhận\nthưởng\nRương Cấp\n" + pl.levelWoodChest, "Về\nĐại Hội\nVõ Thuật"};
                    }
                    this.createOtherMenu(pl, ConstNpc.BASE_MENU, "Đại hội võ thuật lần thứ 23\nDiễn ra bất kể ngày đêm, ngày nghỉ, ngày lễ\nPhần thưởng vô cùng quý giá\nNhanh chóng tham gia nào", menuselect, "Từ chối");
                }
                default ->
                    super.openBaseMenu(pl);
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (this.mapId == 52) {
                WorldMartialArtsTournamentService.confirm(this, player, select);
            } else if (this.mapId == 129) {
                switch (player.idMark.getIndexMenu()) {
                    case ConstNpc.BASE_MENU -> {
                        if (player.levelWoodChest == 0) {
                            switch (select) {
                                case 0 ->
                                    NpcService.gI().createTutorial(player, tempId, this.avartar, ConstNpc.NPC_DHVT23);
                                case 1, 2 ->
                                    handleStartChallenge(player, select == 1);
                                case 3 ->
                                    ChangeMapService.gI().changeMapNonSpaceship(player, 52, player.location.x, 336);
                            }
                        } else {
                            switch (select) {
                                case 0 ->
                                    NpcService.gI().createTutorial(player, tempId, this.avartar, ConstNpc.NPC_DHVT23);
                                case 1, 2 ->
                                    handleStartChallenge(player, select == 1);
                                case 3 ->
                                    this.createOtherMenu(player, 1, "Phần thưởng của bạn đang ở cấp " + player.levelWoodChest + " / 12\n"
                                            + "Mỗi ngày chỉ được nhận thưởng 1 lần\n"
                                            + "bạn có chắc sẽ nhận phần thưởng ngay bây giờ?", "OK", "Từ chối");
                                case 4 ->
                                    ChangeMapService.gI().changeMapNonSpaceship(player, 52, player.location.x, 336);
                            }
                        }
                    }
                    case 1 -> {
                        if (select == 0) {
                            int status = 0; // 0: ok, 1: no chest, 2: full bag, 3: no reward
                            synchronized (player.inventory) {
                                if (!InventoryService.gI().finditemWoodChest(player)) {
                                    status = 1;
                                } else if (player.levelWoodChest <= 0) {
                                    status = 3;
                                } else if (InventoryService.gI().getCountEmptyBag(player) <= 0) {
                                    status = 2;
                                } else {
                                    int chestLevel = player.levelWoodChest;
                                    player.levelWoodChest = 0;
                                    Item it = ItemService.gI().createNewItem((short) 570);
                                    it.itemOptions.add(new Item.ItemOption(72, chestLevel));
                                    it.itemOptions.add(new Item.ItemOption(30, 0));
                                    it.createTime = System.currentTimeMillis();
                                    if (!InventoryService.gI().addItemBag(player, it)) {
                                        player.levelWoodChest = chestLevel;
                                        status = 2;
                                    } else {
                                        player.lastTimeRewardWoodChest = System.currentTimeMillis();
                                    }
                                }
                            }
                            if (status == 0) {
                                InventoryService.gI().sendItemBags(player);
                                NpcService.gI().createMenuConMeo(player, -1, -1, "Bạn nhận được\n|1|Rương Gỗ\n|2|Giấu bên trong nhiều vật phẩm quý giá", "OK");
                            } else if (status == 1) {
                                Service.gI().sendThongBao(player, "Hãy mở rương báu vật trước");
                            } else if (status == 2) {
                                this.npcChat(player, "Hành trang đã đầy, cần một ô trống trong hành trang để nhận vật phẩm");
                            }
                        }
                    }
                }
            } else if (this.mapId == 44 || this.mapId == 43 || this.mapId == 42) {
                switch (player.idMark.getIndexMenu()) {
                    case ConstNpc.MAY_DAM -> {
                        switch (select) {
                            case 0 ->
                                Service.gI().showListTopTraiDat(player, Manager.Topmaydam);
                            case 1 ->
                                Service.gI().showListTopNamek(player, Manager.Topmaydam);
                            case 2 ->
                                Service.gI().showListTopXayda(player, Manager.Topmaydam);
                            case 3 ->
                                Service.gI().sendThongBao(player, "Điểm hiện tại của bạn là: " + player.point_maydam);
                            }
                        }
                    }
                }
            }
        }

    private void handleStartChallenge(Player player, boolean useGem) {
        String failMsg = null;
        long paidAmount = 0L;
        long prevGoldChallenge = 0L;
        long prevRubyChallenge = 0L;
        synchronized (player.inventory) {
            if (player.levelWoodChest == 12) {
                failMsg = "Bạn đã vô địch giải. Vui lòng chờ đến ngày mai";
            } else if (!InventoryService.gI().finditemWoodChest(player)) {
                failMsg = "Hãy mở rương báu vật trước";
            } else if (The23rdMartialArtCongressManager.gI().plCheck(player)) {
                failMsg = "Bạn đang trong danh sách thi đấu rồi!";
            } else {
                prevGoldChallenge = player.goldChallenge;
                prevRubyChallenge = player.rubyChallenge;
                if (useGem) {
                    long rubychallenge = player.rubyChallenge;
                    if (player.inventory.gem < rubychallenge) {
                        failMsg = "Bạn không đủ ngọc, còn thiếu " + Util.numberToMoney(rubychallenge - player.inventory.gem) + " ngọc nữa";
                    } else {
                        player.inventory.gem -= rubychallenge;
                        paidAmount = rubychallenge;
                    }
                } else {
                    long goldchallenge = player.goldChallenge;
                    if (player.inventory.gold < goldchallenge) {
                        failMsg = "Bạn không đủ vàng, còn thiếu " + Util.numberToMoney(goldchallenge - player.inventory.gold) + " vàng nữa";
                    } else {
                        player.inventory.gold -= goldchallenge;
                        paidAmount = goldchallenge;
                    }
                }
                if (failMsg == null) {
                    long nextGold = prevGoldChallenge >= MAX_GOLD_CHALLENGE / 2L
                            ? MAX_GOLD_CHALLENGE
                            : Math.min(MAX_GOLD_CHALLENGE, prevGoldChallenge * 2L);
                    player.goldChallenge = nextGold;
                    player.rubyChallenge = prevRubyChallenge + 2;
                }
            }
        }
        if (failMsg != null) {
            Service.gI().sendThongBao(player, failMsg);
            return;
        }
        if (The23rdMartialArtCongressService.gI().startChallenge(player)) {
            PlayerService.gI().sendInfoHpMpMoney(player);
        } else {
            synchronized (player.inventory) {
                if (useGem) {
                    player.inventory.gem = (int) Math.min(Integer.MAX_VALUE, (long) player.inventory.gem + paidAmount);
                } else {
                    player.inventory.gold = Math.min(Inventory.LIMIT_GOLD, player.inventory.gold + paidAmount);
                }
                player.goldChallenge = prevGoldChallenge;
                player.rubyChallenge = prevRubyChallenge;
            }
            PlayerService.gI().sendInfoHpMpMoney(player);
            Service.gI().sendThongBao(player, "Hiện tại không thể bắt đầu thi đấu, vui lòng thử lại sau!");
        }
    }
}

