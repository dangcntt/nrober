package services.shenron;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import item.Item;
import consts.ConstNpc;
import consts.ConstPlayer;
import item.Item.ItemOption;
import map.Zone;
import map.service.NpcService;
import player.Inventory;
import player.Player;
import services.Service;
import utils.Util;
import network.Message;
import services.ItemService;
import services.PlayerService;
import services.InventoryService;
import utils.Logger;
import java.util.List;
import consts.ConstTaskBadges;
import server.Maintenance;
import task.BadgesTaskService;

/**
 *
 * @author By beardev
 *
 */
public class SummonDragon {

    public static final byte WISHED = 0;
    public static final byte TIME_UP = 1;

    public static final byte DRAGON_SHENRON = 0;
    public static final byte DRAGON_PORUNGA = 1;

    public static final short NGOC_RONG_1_SAO = 14;
    public static final short NGOC_RONG_2_SAO = 15;
    public static final short NGOC_RONG_3_SAO = 16;
    public static final short NGOC_RONG_4_SAO = 17;
    public static final short NGOC_RONG_5_SAO = 18;
    public static final short NGOC_RONG_6_SAO = 19;
    public static final short NGOC_RONG_7_SAO = 20;

    public static final String SUMMON_SHENRON_TUTORIAL
            = "Có 3 cách gọi rồng thần. Gọi từ ngọc 1 sao, gọi từ ngọc 2 sao, hoặc gọi từ ngọc 3 sao\n"
            + "Các ngọc 4 sao đến 7 sao không thể gọi rồng thần được\n"
            + "Để gọi rồng 1 sao cần ngọc từ 1 sao đến 7 sao\n"
            + "Để gọi rồng 2 sao cần ngọc từ 2 sao đến 7 sao\n"
            + "Để gọi rồng 3 sao cần ngọc từ 3 sao đến 7 sao\n"
            + "Điều ước rồng 3 sao: +200 ngọc, +2 triệu sức mạnh và tiềm năng, hoặc +20 triệu vàng\n"
            + "Điều ước rồng 2 sao: +2K ngọc, +20 triệu sức mạnh và tiềm năng, hoặc +200 triệu vàng\n"
            + "Điều ước rồng 1 sao: +2 tỷ vàng, +10K ngọc, +200 triệu sức mạnh và tiềm năng, nâng cấp găng/quần (của bạn hoặc đệ tử), +2% chí mạng gốc, thay chiêu 2-3 đệ tử, hoặc cải trang đẹp trai\n"
            + "Ngọc rồng sẽ mất ngay khi gọi rồng dù bạn có ước hay không\n"
            + "Quá 5 phút nếu không ước rồng thần sẽ bay mất";
    public static final String SHENRON_SAY
            = "Ta sẽ ban cho người 1 điều ước, ngươi có 5 phút, hãy suy nghĩ thật kỹ trước khi quyết định";

    public static final String[] SHENRON_1_STAR_WISHES_1
            = new String[]{"Giàu có\n+2 Tỏi\nVàng", "Găng tay\nđang mang\nlên 1 cấp", "Chí mạng\nGốc +2%",
                "Thay\nChiêu 2-3\nĐệ tử", "Điều ước\nkhác"};
    public static final String[] SHENRON_1_STAR_WISHES_2
            = new String[]{"Đẹp trai\nnhất\nVũ trụ", "Giàu có\n+10K\nNgọc", "+200 Tr\nSức mạnh\nvà tiềm\nnăng",
                "Găng tay đệ\nđang mang\nlên 1 cấp",
                "Điều ước\nkhác"};
    public static final String[] SHENRON_1_STAR_WISHES_3
            = new String[]{"Quần\nđang mang\nlên 1 cấp", "Quần đệ\nđang mang\nlên 1 cấp",
                "Điều ước\nkhác"};
    public static final String[] SHENRON_2_STARS_BlackGokuHES
            = new String[]{"Giàu có\n+2K\nNgọc", "+20 Tr\nSức mạnh\nvà tiềm năng", "Giàu có\n+200 Tr\nVàng"};
    public static final String[] SHENRON_3_STARS_BlackGokuHES
            = new String[]{"Giàu có\n+200\nNgọc", "+2 Tr\nSức mạnh\nvà tiềm năng", "Giàu có\n+20 Tr\nVàng"};
    //--------------------------------------------------------------------------
    private static SummonDragon instance;
    private final Map<Long, Byte> pl_dragonStar;
    private long lastTimeShenronAppeared;
    private volatile long lastTimeShenronWait;
    private final int timeResummonShenron = 600000;
    private volatile boolean isShenronAppear;
    private final int timeShenronWait = 300000;

    private final Thread update;
    private volatile boolean active;

    public volatile boolean isPlayerDisconnect;
    public volatile Player playerSummonShenron;
    private volatile int playerSummonShenronId;
    private volatile Zone mapShenronAppear;
    private byte shenronStar;
    private int menuShenron;
    private byte select;

    private SummonDragon() {
        this.pl_dragonStar = new ConcurrentHashMap<>();
        this.update = new Thread(() -> {
            while (active && !Maintenance.isRunning) {
                try {
                    if (isShenronAppear) {
                        Zone mapAppear = mapShenronAppear;
                        if (isPlayerDisconnect && mapAppear != null) {
                            List<Player> players = mapAppear.getPlayers();
                            for (Player plMap : players) {
                                if (plMap != null && plMap.isPl() && plMap.id == playerSummonShenronId) {
                                    playerSummonShenron = plMap;
                                    reSummonShenron();
                                    isPlayerDisconnect = false;
                                    break;
                                }
                            }

                        }
                        if (Util.canDoWithTime(lastTimeShenronWait, timeShenronWait)) {
                            shenronLeave(playerSummonShenron, TIME_UP);
                        }
                    }
                    Thread.sleep(1000);
                } catch (Exception e) {
                    Logger.logException(SummonDragon.class, e);
                }
            }
        });
        this.active();
    }

    private void active() {
        if (!active) {
            active = true;
            this.update.start();
        }
    }

    public static SummonDragon gI() {
        if (instance == null) {
            instance = new SummonDragon();
        }
        return instance;
    }

    public void openMenuSummonShenron(Player pl, byte dragonBallStar) {
        if (pl == null || dragonBallStar < 1 || dragonBallStar > 3) {
            return;
        }
        this.pl_dragonStar.put(pl.id, dragonBallStar);
        NpcService.gI().createMenuConMeo(pl, ConstNpc.SUMMON_SHENRON, -1, "Bạn muốn gọi rồng thần ?",
                "Hướng\ndẫn thêm\n(mới)", "Gọi\nRồng Thần\n" + dragonBallStar + " Sao");
    }

    public void summonShenron(Player pl) {
        if (pl == null || pl.zone == null || pl.inventory == null) {
            return;
        }
        if (pl.zone.map.mapId == 0 || pl.zone.map.mapId == 7 || pl.zone.map.mapId == 14) {
            Byte starObj;
            synchronized (this) {
                starObj = this.pl_dragonStar.get(pl.id);
                if (starObj == null || starObj < 1 || starObj > 3) {
                    return;
                }
                if (!checkShenronBall(pl)) {
                    return;
                }
                if (isShenronAppear) {
                    Service.gI().sendThongBao(pl, "Không thể thực hiện");
                    return;
                }
                if (!Util.canDoWithTime(lastTimeShenronAppeared, timeResummonShenron)) {
                    int timeLeft = (int) ((timeResummonShenron - (System.currentTimeMillis() - lastTimeShenronAppeared)) / 1000);
                    Service.gI().sendThongBao(pl, "Vui lòng đợi " + (timeLeft < 7200 ? timeLeft + " giây" : timeLeft / 60 + " phút") + " nữa");
                    return;
                }
                // Đặt trạng thái trước khi trừ ngọc rồng để chống race gọi 2 lần
                isShenronAppear = true;
                lastTimeShenronWait = System.currentTimeMillis();
                playerSummonShenron = pl;
                playerSummonShenronId = (int) pl.id;
                mapShenronAppear = pl.zone;
                shenronStar = starObj;
            }
            byte dragonStar = starObj;
            int begin = NGOC_RONG_1_SAO;
            switch (dragonStar) {
                case 2:
                    begin = NGOC_RONG_2_SAO;
                    break;
                case 3:
                    begin = NGOC_RONG_3_SAO;
                    break;
            }
            int missingStar = -1;
            synchronized (pl.inventory) {
                for (int i = begin; i <= NGOC_RONG_7_SAO; i++) {
                    Item ball = InventoryService.gI().findItemBag(pl, i);
                    if (ball == null) {
                        missingStar = i - NGOC_RONG_1_SAO + 1;
                        break;
                    }
                }
                if (missingStar < 0) {
                    for (int i = begin; i <= NGOC_RONG_7_SAO; i++) {
                        Item ball = InventoryService.gI().findItemBag(pl, i);
                        if (ball != null) {
                            InventoryService.gI().subQuantityItemsBag(pl, ball, 1);
                        }
                    }
                }
            }
            if (missingStar > 0) {
                synchronized (this) {
                    if (this.playerSummonShenron == pl) {
                        isShenronAppear = false;
                        playerSummonShenron = null;
                        playerSummonShenronId = -1;
                        mapShenronAppear = null;
                    }
                }
                Service.gI().sendThongBao(pl, "Bạn còn thiếu viên ngọc rồng " + missingStar + " sao");
                return;
            }
            InventoryService.gI().sendItemBags(pl);
            sendNotifyShenronAppear();
            activeShenron(pl, true, SummonDragon.DRAGON_SHENRON);
            sendBlackGokuhesShenron(pl);
        } else {
            Service.gI().sendThongBao(pl, "Chỉ được gọi rồng thần ở ngôi làng trước nhà");
        }
    }

    private void reSummonShenron() {
        if (playerSummonShenron != null) {
            activeShenron(playerSummonShenron, true, SummonDragon.DRAGON_SHENRON);
            sendBlackGokuhesShenron(playerSummonShenron);
        }
    }

    private void sendBlackGokuhesShenron(Player pl) {
        if (pl == null) {
            return;
        }
        Byte starObj = pl_dragonStar.get(pl.id);
        byte dragonStar = (starObj != null) ? starObj : this.shenronStar;
        this.shenronStar = dragonStar;
        switch (dragonStar) {
            case 1:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_1_1, SHENRON_SAY, SHENRON_1_STAR_WISHES_1);
                break;
            case 2:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_2, SHENRON_SAY, SHENRON_2_STARS_BlackGokuHES);
                break;
            case 3:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_3, SHENRON_SAY, SHENRON_3_STARS_BlackGokuHES);
                break;
        }
    }

    private void activeShenron(Player pl, boolean appear, byte type) {
        Message msg = null;
        try {
            msg = new Message(-83);
            msg.writer().writeByte(appear ? 0 : (byte) 1);
            if (appear) {
                if (pl == null || pl.zone == null) {
                    return;
                }
                BadgesTaskService.updateCountBagesTask(pl, ConstTaskBadges.TRUM_UOC_RONG, 1);
                msg.writer().writeShort(pl.zone.map.mapId);
                msg.writer().writeShort(pl.zone.map.bgId);
                msg.writer().writeByte(pl.zone.zoneId);
                msg.writer().writeInt((int) pl.id);
                msg.writer().writeUTF("null");
                msg.writer().writeShort(pl.location.x);
                msg.writer().writeShort(pl.location.y);
                msg.writer().writeByte(type);
                lastTimeShenronWait = System.currentTimeMillis();
                isShenronAppear = true;
                pl.idMark.setShenronType(-1);
            }
            Service.gI().sendMessAllPlayer(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private boolean checkShenronBall(Player pl) {
        Byte starObj = this.pl_dragonStar.get(pl.id);
        if (starObj == null || starObj < 1 || starObj > 3) {
            return false;
        }
        byte dragonStar = starObj;
        if (dragonStar == 1) {
            if (!InventoryService.gI().isExistItemBag(pl, NGOC_RONG_2_SAO)) {
                Service.gI().sendThongBao(pl, "Bạn còn thiếu 1 viên ngọc rồng 2 sao");
                return false;
            }
            if (!InventoryService.gI().isExistItemBag(pl, NGOC_RONG_3_SAO)) {
                Service.gI().sendThongBao(pl, "Bạn còn thiếu 1 viên ngọc rồng 3 sao");
                return false;
            }
        } else if (dragonStar == 2) {
            if (!InventoryService.gI().isExistItemBag(pl, NGOC_RONG_3_SAO)) {
                Service.gI().sendThongBao(pl, "Bạn còn thiếu 1 viên ngọc rồng 3 sao");
                return false;
            }
        }
        if (!InventoryService.gI().isExistItemBag(pl, NGOC_RONG_4_SAO)) {
            Service.gI().sendThongBao(pl, "Bạn còn thiếu 1 viên ngọc rồng 4 sao");
            return false;
        }
        if (!InventoryService.gI().isExistItemBag(pl, NGOC_RONG_5_SAO)) {
            Service.gI().sendThongBao(pl, "Bạn còn thiếu 1 viên ngọc rồng 5 sao");
            return false;
        }
        if (!InventoryService.gI().isExistItemBag(pl, NGOC_RONG_6_SAO)) {
            Service.gI().sendThongBao(pl, "Bạn còn thiếu 1 viên ngọc rồng 6 sao");
            return false;
        }
        if (!InventoryService.gI().isExistItemBag(pl, NGOC_RONG_7_SAO)) {
            Service.gI().sendThongBao(pl, "Bạn còn thiếu 1 viên ngọc rồng 7 sao");
            return false;
        }
        return true;
    }

    private void sendNotifyShenronAppear() {
        if (playerSummonShenron == null || playerSummonShenron.zone == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-25);
            msg.writer().writeUTF(playerSummonShenron.name + " vừa gọi rồng thần tại "
                    + playerSummonShenron.zone.map.mapName + " khu vực " + playerSummonShenron.zone.zoneId);
            Service.gI().sendMessAllPlayerIgnoreMe(playerSummonShenron, msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public synchronized void confirmWish() {
        final Player pl = this.playerSummonShenron;
        if (!isShenronAppear || pl == null || pl.inventory == null) {
            return;
        }
        switch (this.menuShenron) {
            case ConstNpc.SHENRON_1_1:
                switch (this.select) {
                    case 0: //+2 tỷ vàng
                        synchronized (pl.inventory) {
                            pl.inventory.gold = Math.min(Inventory.LIMIT_GOLD, pl.inventory.gold + 2_000_000_000L);
                        }
                        PlayerService.gI().sendInfoHpMpMoney(pl);
                        break;
                    case 1: //găng tay đang đeo lên 1 cấp
                        Item item = pl.inventory.itemsBody.get(2);
                        if (item.isNotNullItem()) {
                            int level = 0;
                            for (ItemOption io : item.itemOptions) {
                                if (io.optionTemplate.id == 72) {
                                    level = io.param;
                                    if (level < 7) {
                                        io.param++;
                                    }
                                    break;
                                }
                            }
                            if (level < 7) {
                                if (level == 0) {
                                    item.itemOptions.add(new ItemOption(72, 1));
                                }
                                for (ItemOption io : item.itemOptions) {
                                    if (io.optionTemplate.id == 0) {
                                        io.param += (io.param * 10 / 100);
                                        break;
                                    }
                                }
                                InventoryService.gI().sendItemBody(pl);
                            } else {
                                Service.gI().sendThongBao(pl, "Găng tay của ngươi đã đạt cấp tối đa");
                                reOpenShenronWishes(pl);
                                return;
                            }
                        } else {
                            Service.gI().sendThongBao(pl, "Ngươi hiện tại có đeo găng đâu");
                            reOpenShenronWishes(pl);
                            return;
                        }
                        break;
                    case 2: //chí mạng +2%
                        if (pl.nPoint.critdragon < 9) {
                            pl.nPoint.critdragon += 2;
                        } else {
                            Service.gI().sendThongBao(pl, "Điều ước này đã quá sức với ta, ta sẽ cho ngươi chọn lại");
                            reOpenShenronWishes(pl);
                            return;
                        }
                        break;
                    case 3: //thay chiêu 2-3 đệ tử
                        if (pl.pet != null && pl.pet.playerSkill != null && pl.pet.playerSkill.skills != null
                                && pl.pet.playerSkill.skills.size() > 1) {
                            if (pl.pet.playerSkill.skills.get(1) != null
                                    && pl.pet.playerSkill.skills.get(1).skillId != -1) {
                                pl.pet.openSkill2();
                                if (pl.pet.playerSkill.skills.size() > 2
                                        && pl.pet.playerSkill.skills.get(2) != null
                                        && pl.pet.playerSkill.skills.get(2).skillId != -1) {
                                    pl.pet.openSkill3();
                                }
                            } else {
                                Service.gI().sendThongBao(pl, "Ít nhất đệ tử ngươi phải có chiêu 2 chứ!");
                                reOpenShenronWishes(pl);
                                return;
                            }
                        } else {
                            Service.gI().sendThongBao(pl, "Ngươi làm gì có đệ tử?");
                            reOpenShenronWishes(pl);
                            return;
                        }
                        break;
                }
                break;
            case ConstNpc.SHENRON_1_2:
                switch (this.select) {
                    case 0: //đẹp trai nhất vũ trụ
                        boolean added;
                        synchronized (pl.inventory) {
                            if (InventoryService.gI().getCountEmptyBag(pl) > 0) {
                                byte gender = pl.gender;
                                Item avtVip = ItemService.gI().createNewItem((short) (gender == ConstPlayer.TRAI_DAT ? 227
                                        : gender == ConstPlayer.NAMEC ? 228 : 229));
                                avtVip.itemOptions.add(new ItemOption(97, Util.nextInt(5, 10)));
                                avtVip.itemOptions.add(new ItemOption(77, Util.nextInt(10, 20)));
                                added = InventoryService.gI().addItemBag(pl, avtVip);
                            } else {
                                added = false;
                            }
                        }
                        if (added) {
                            InventoryService.gI().sendItemBags(pl);
                        } else {
                            Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                            reOpenShenronWishes(pl);
                            return;
                        }
                        break;
                    case 1: //+10K ngọc
                        synchronized (pl.inventory) {
                            pl.inventory.gem = (int) Math.min((long) Integer.MAX_VALUE, (long) pl.inventory.gem + 10000);
                        }
                        PlayerService.gI().sendInfoHpMpMoney(pl);
                        break;
                    case 2: //+200 tr smtn
                        if (pl.nPoint.power >= 100_000_000_000L) {
                            Service.gI().sendThongBao(pl, "Sức mạnh đã đạt 100 tỷ, không thể ước thêm sức mạnh!");
                            reOpenShenronWishes(pl);
                            return;
                        }
                        Service.gI().addSMTN(pl, (byte) 2, 200000000, false);
                        break;
                    case 3: //găng tay đệ lên 1 cấp
                        if (pl.pet != null && pl.pet.inventory != null && pl.pet.inventory.itemsBody.size() > 2) {
                            Item item = pl.pet.inventory.itemsBody.get(2);
                            if (item.isNotNullItem()) {
                                int level = 0;
                                for (ItemOption io : item.itemOptions) {
                                    if (io.optionTemplate.id == 72) {
                                        level = io.param;
                                        if (level < 7) {
                                            io.param++;
                                        }
                                        break;
                                    }
                                }
                                if (level < 7) {
                                    if (level == 0) {
                                        item.itemOptions.add(new ItemOption(72, 1));
                                    }
                                    for (ItemOption io : item.itemOptions) {
                                        if (io.optionTemplate.id == 0) {
                                            io.param += (io.param * 10 / 100);
                                            break;
                                        }
                                    }
                                    Service.gI().point(pl);
                                } else {
                                    Service.gI().sendThongBao(pl, "Găng tay của đệ ngươi đã đạt cấp tối đa");
                                    reOpenShenronWishes(pl);
                                    return;
                                }
                            } else {
                                Service.gI().sendThongBao(pl, "Đệ ngươi hiện tại có đeo găng đâu");
                                reOpenShenronWishes(pl);
                                return;
                            }
                        } else {
                            Service.gI().sendThongBao(pl, "Ngươi đâu có đệ tử");
                            reOpenShenronWishes(pl);
                            return;
                        }
                        break;
                }
                break;
            case ConstNpc.SHENRON_1_3:
                switch (this.select) {
                    case 0: //quần đang mang lên 1 cấp
                        Item item = pl.inventory.itemsBody.get(1);
                        if (item.isNotNullItem()) {
                            int level = 0;
                            for (ItemOption io : item.itemOptions) {
                                if (io.optionTemplate.id == 72) {
                                    level = io.param;
                                    if (level < 7) {
                                        io.param++;
                                    }
                                    break;
                                }
                            }
                            if (level < 7) {
                                if (level == 0) {
                                    item.itemOptions.add(new ItemOption(72, 1));
                                }
                                for (ItemOption io : item.itemOptions) {
                                    if (io.optionTemplate.id == 6 || io.optionTemplate.id == 22) {
                                        io.param += Math.max(1, (io.param * 10 / 100));
                                        break;
                                    }
                                }
                                InventoryService.gI().sendItemBody(pl);
                            } else {
                                Service.gI().sendThongBao(pl, "Quần của ngươi đã đạt cấp tối đa");
                                reOpenShenronWishes(pl);
                                return;
                            }
                        } else {
                            Service.gI().sendThongBao(pl, "Ngươi hiện tại có mặc quần đâu");
                            reOpenShenronWishes(pl);
                            return;
                        }
                        break;
                    case 1: //quần đệ đang mang lên 1 cấp
                        if (pl.pet != null && pl.pet.inventory != null && pl.pet.inventory.itemsBody.size() > 1) {
                            Item petPants = pl.pet.inventory.itemsBody.get(1);
                            if (petPants.isNotNullItem()) {
                                int level = 0;
                                for (ItemOption io : petPants.itemOptions) {
                                    if (io.optionTemplate.id == 72) {
                                        level = io.param;
                                        if (level < 7) {
                                            io.param++;
                                        }
                                        break;
                                    }
                                }
                                if (level < 7) {
                                    if (level == 0) {
                                        petPants.itemOptions.add(new ItemOption(72, 1));
                                    }
                                    for (ItemOption io : petPants.itemOptions) {
                                        if (io.optionTemplate.id == 6 || io.optionTemplate.id == 22) {
                                            io.param += Math.max(1, (io.param * 10 / 100));
                                            break;
                                        }
                                    }
                                    Service.gI().point(pl);
                                } else {
                                    Service.gI().sendThongBao(pl, "Quần của đệ ngươi đã đạt cấp tối đa");
                                    reOpenShenronWishes(pl);
                                    return;
                                }
                            } else {
                                Service.gI().sendThongBao(pl, "Đệ ngươi hiện tại có mặc quần đâu");
                                reOpenShenronWishes(pl);
                                return;
                            }
                        } else {
                            Service.gI().sendThongBao(pl, "Ngươi đâu có đệ tử");
                            reOpenShenronWishes(pl);
                            return;
                        }
                        break;
                    default:
                        reOpenShenronWishes(pl);
                        return;
                }
                break;
            case ConstNpc.SHENRON_2:
                switch (this.select) {
                    case 0: //+2K ngọc
                        synchronized (pl.inventory) {
                            pl.inventory.gem = (int) Math.min((long) Integer.MAX_VALUE, (long) pl.inventory.gem + 2000);
                        }
                        PlayerService.gI().sendInfoHpMpMoney(pl);
                        break;
                    case 1: //+20 tr smtn
                        if (pl.nPoint.power >= 100_000_000_000L) {
                            Service.gI().sendThongBao(pl, "Sức mạnh đã đạt 100 tỷ, không thể ước thêm sức mạnh!");
                            reOpenShenronWishes(pl);
                            return;
                        }
                        Service.gI().addSMTN(pl, (byte) 2, 20000000, false);
                        break;
                    case 2: //200 tr vàng
                        synchronized (pl.inventory) {
                            pl.inventory.gold = Math.min(Inventory.LIMIT_GOLD, pl.inventory.gold + 200_000_000L);
                        }
                        PlayerService.gI().sendInfoHpMpMoney(pl);
                        break;
                }
                break;
            case ConstNpc.SHENRON_3:
                switch (this.select) {
                    case 0: //+200 ngọc
                        synchronized (pl.inventory) {
                            pl.inventory.gem = (int) Math.min((long) Integer.MAX_VALUE, (long) pl.inventory.gem + 200);
                        }
                        PlayerService.gI().sendInfoHpMpMoney(pl);
                        break;
                    case 1: //+2 tr smtn
                        if (pl.nPoint.power >= 100_000_000_000L) {
                            Service.gI().sendThongBao(pl, "Sức mạnh đã đạt 100 tỷ, không thể ước thêm sức mạnh!");
                            reOpenShenronWishes(pl);
                            return;
                        }
                        Service.gI().addSMTN(pl, (byte) 2, 2000000, false);
                        break;
                    case 2: //20 tr vàng
                        synchronized (pl.inventory) {
                            pl.inventory.gold = Math.min(Inventory.LIMIT_GOLD, pl.inventory.gold + 20_000_000L);
                        }
                        PlayerService.gI().sendInfoHpMpMoney(pl);
                        break;
                }
                break;
        }
        shenronLeave(pl, WISHED);
    }

    public synchronized void showConfirmShenron(Player pl, int menu, byte select) {
        if (!isShenronAppear || pl == null || pl != this.playerSummonShenron) {
            return;
        }
        this.menuShenron = menu;
        this.select = select;
        String wish = null;
        switch (menu) {
            case ConstNpc.SHENRON_1_1:
                if (select >= 0 && select < SHENRON_1_STAR_WISHES_1.length) {
                    wish = SHENRON_1_STAR_WISHES_1[select];
                } else {
                    Service.gI().sendThongBao(pl, "Lựa chọn không hợp lệ.");
                    return;
                }
                break;
            case ConstNpc.SHENRON_1_2:
                if (select >= 0 && select < SHENRON_1_STAR_WISHES_2.length) {
                    wish = SHENRON_1_STAR_WISHES_2[select];
                } else {
                    Service.gI().sendThongBao(pl, "Lựa chọn không hợp lệ.");
                    return;
                }
                break;
            case ConstNpc.SHENRON_1_3:
                if (select >= 0 && select < SHENRON_1_STAR_WISHES_3.length) {
                    wish = SHENRON_1_STAR_WISHES_3[select];
                } else {
                    Service.gI().sendThongBao(pl, "Lựa chọn không hợp lệ.");
                    return;
                }
                break;
            case ConstNpc.SHENRON_2:
                if (select >= 0 && select < SHENRON_2_STARS_BlackGokuHES.length) {
                    wish = SHENRON_2_STARS_BlackGokuHES[select];
                } else {
                    Service.gI().sendThongBao(pl, "Lựa chọn không hợp lệ.");
                    return;
                }
                break;
            case ConstNpc.SHENRON_3:
                if (select >= 0 && select < SHENRON_3_STARS_BlackGokuHES.length) {
                    wish = SHENRON_3_STARS_BlackGokuHES[select];
                } else {
                    Service.gI().sendThongBao(pl, "Lựa chọn không hợp lệ.");
                    return;
                }
                break;
        }
        NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_CONFIRM, "Ngươi có chắc muốn ước?", wish, "Từ chối");
    }

    public void reOpenShenronWishes(Player pl) {
        switch (menuShenron) {
            case ConstNpc.SHENRON_1_1:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_1_1, SHENRON_SAY, SHENRON_1_STAR_WISHES_1);
                break;
            case ConstNpc.SHENRON_1_2:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_1_2, SHENRON_SAY, SHENRON_1_STAR_WISHES_2);
                break;
            case ConstNpc.SHENRON_1_3:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_1_3, SHENRON_SAY, SHENRON_1_STAR_WISHES_3);
                break;
            case ConstNpc.SHENRON_2:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_2, SHENRON_SAY, SHENRON_2_STARS_BlackGokuHES);
                break;
            case ConstNpc.SHENRON_3:
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.SHENRON_3, SHENRON_SAY, SHENRON_3_STARS_BlackGokuHES);
                break;
        }
    }

    public synchronized void shenronLeave(Player pl, byte type) {
        if (pl != null) {
            if (type == WISHED) {
                NpcService.gI().createTutorial(pl, 0, "Điều ước của ngươi đã trở thành sự thật\nHẹn gặp ngươi lần sau, ta đi ngủ đây, bái bai");
            } else {
                NpcService.gI().createMenuRongThieng(pl, ConstNpc.IGNORE_MENU, "Ta buồn ngủ quá rồi\nHẹn gặp ngươi lần sau, ta đi đây, bái bai");
            }
        }
        activeShenron(pl, false, SummonDragon.DRAGON_SHENRON);
        this.isShenronAppear = false;
        this.menuShenron = -1;
        this.select = -1;
        this.playerSummonShenron = null;
        this.playerSummonShenronId = -1;
        this.shenronStar = -1;
        this.mapShenronAppear = null;
        lastTimeShenronAppeared = System.currentTimeMillis();
    }

}
