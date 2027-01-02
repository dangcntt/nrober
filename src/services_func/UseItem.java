package services_func;

import boss.Boss;
import boss.Boss_mini.SoiHecQuyn;
import services.shenron.SummonDragon;
import combine.CombineService;
import boss.BossID;
import consts.ConstItem;
import radar.Card;
import services.RadarService;
import radar.RadarCard;
import consts.ConstMap;
import item.Item;
import consts.ConstNpc;
import consts.ConstPlayer;
import services.shenron.Shenron_Service;
import item.Item.ItemOption;
import static java.awt.SystemColor.text;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import consts.ConstTaskBadges;
import map.ItemMap;
import map.Zone;
import player.Inventory;
import map.service.NpcService;
import player.Player;
import skill.Skill;
import network.Message;
import map.service.ChangeMapService;
import utils.SkillUtil;
import services.Service;
import utils.Util;
import network.MySession;
import npc.MabuEgg;
import services.ItemService;
import services.ItemTimeService;
import services.PetService;
import services.RewardService;
import services.PlayerService;
import services.TaskService;
import services.InventoryService;
import map.service.MapService;
import services_dungeon.NgocRongNamecService;
import map.service.ItemMapService;
import npc.DuaHauEgg;
import server.Manager;
import static server.Manager.isTopSukienChanged;
import services.ChatGlobalService;
import task.BadgesTaskService;
import utils.Logger;

/**
 *
 * @author By beardev
 *
 */
public class UseItem {

    private static final int ITEM_BOX_TO_BODY_OR_BAG = 0;
    private static final int ITEM_BAG_TO_BOX = 1;
    private static final int ITEM_BODY_TO_BOX = 3;
    private static final int ITEM_BAG_TO_BODY = 4;
    private static final int ITEM_BODY_TO_BAG = 5;
    private static final int ITEM_BAG_TO_PET_BODY = 6;
    private static final int ITEM_BODY_PET_TO_BAG = 7;
    private static final int ITEM_BAG_TO_RUONG = 8;

    private static final byte DO_USE_ITEM = 0;
    private static final byte DO_THROW_ITEM = 1;
    private static final byte ACCEPT_THROW_ITEM = 2;
    private static final byte ACCEPT_USE_ITEM = 3;

    private static UseItem instance;
    private static final Random rand = new Random();

    private UseItem() {

    }

    public static UseItem gI() {
        if (instance == null) {
            instance = new UseItem();
        }
        return instance;
    }

    public void getItem(MySession session, Message msg) {
        Player player = session.player;
        if (player == null) {
            return;
        }
        TransactionService.gI().cancelTrade(player);
        try {
            int type = msg.reader().readByte();
            int index = msg.reader().readByte();
            if (index == -1) {
                return;
            }
            switch (type) {
                case ITEM_BOX_TO_BODY_OR_BAG:
                    InventoryService.gI().itemBoxToBodyOrBag(player, index);
                    TaskService.gI().checkDoneTaskGetItemBox(player);
                    break;
                case ITEM_BAG_TO_BOX:
                    InventoryService.gI().itemBagToBox(player, index);
                    break;
                case ITEM_BODY_TO_BOX:
                    InventoryService.gI().itemBodyToBox(player, index);
                    break;
                case ITEM_BAG_TO_BODY:
                    InventoryService.gI().itemBagToBody(player, index);
                    break;
                case ITEM_BODY_TO_BAG:
                    InventoryService.gI().itemBodyToBag(player, index);
                    break;
                case ITEM_BAG_TO_PET_BODY:
                    InventoryService.gI().itemBagToPetBody(player, index);
                    break;
                case ITEM_BODY_PET_TO_BAG:
                    InventoryService.gI().itemPetBodyToBag(player, index);
                    break;
            }
            if (player.setClothes != null) {
                player.setClothes.setup();
            }
            if (player.pet != null) {
                player.pet.setClothes.setup();
            }
            player.setClanMember();
            Service.gI().sendFlagBag(player);
            Service.gI().point(player);
            Service.gI().sendSpeedPlayer(player, -1);
        } catch (Exception e) {
            Logger.logException(UseItem.class, e);

        }
    }

    public Item finditem(Player player, int iditem) {
        for (Item item : player.inventory.itemsBag) {
            if (item.isNotNullItem() && item.template.id == iditem) {
                return item;
            }
        }
        return null;
    }

    public void doItem(Player player, Message _msg) {
        TransactionService.gI().cancelTrade(player);
        Message msg = null;
        byte type;
        try {
            type = _msg.reader().readByte();
            int where = _msg.reader().readByte();
            int index = _msg.reader().readByte();
            switch (type) {
                case DO_USE_ITEM -> {
                    if (player != null && player.inventory != null) {
                        if (index != -1) {
                            if (where == 2 && player.inventory.itemsBox != null
                                    && index >= 0 && index < player.inventory.itemsBox.size()) {
                                Item boxItem = player.inventory.itemsBox.get(index);
                                if (boxItem != null && boxItem.isNotNullItem()
                                        && boxItem.template != null && boxItem.template.type == 36) {
                                    UseItem.gI().useDanhHieuItem(player, boxItem, true);
                                    return;
                                }
                            }
                            if (index < 0 || index >= player.inventory.itemsBag.size()) {
                                return;
                            }
                            Item item = player.inventory.itemsBag.get(index);
                            if (item != null && item.isNotNullItem()) {
                                if (item.template.type == 7) {
                                    msg = new Message(-43);
                                    msg.writer().writeByte(type);
                                    msg.writer().writeByte(where);
                                    msg.writer().writeByte(index);
                                    msg.writer().writeUTF("Bạn chắc chắn học " + player.inventory.itemsBag.get(index).template.name + "?");
                                    player.sendMessage(msg);
                                } else if (item.template.id == 570) {
                                    if (!Util.isAfterMidnight(player.lastTimeRewardWoodChest)) {
                                        Service.gI().sendThongBao(player, "Hãy chờ đến ngày mai");
                                        return;
                                    }
                                    msg = new Message(-43);
                                    msg.writer().writeByte(type);
                                    msg.writer().writeByte(where);
                                    msg.writer().writeByte(index);
                                    msg.writer().writeUTF("Bạn chắc muốn mở\n" + player.inventory.itemsBag.get(index).template.name + " ?");
                                    player.sendMessage(msg);
                                } else if (item.template.type == 22) {
                                    if (player.zone == null) {
                                        return;
                                    }
                                    if (player.zone.items.stream().filter(it -> it != null && it.itemTemplate.type == 22).count() > 2) {
                                        Service.gI().sendThongBaoOK(player, "Mỗi map chỉ đặt được 3 Vệ Tinh");
                                        return;
                                    }
                                    msg = new Message(-43);
                                    msg.writer().writeByte(type);
                                    msg.writer().writeByte(where);
                                    msg.writer().writeByte(index);
                                    msg.writer().writeUTF("Bạn chắc muốn dùng\n" + player.inventory.itemsBag.get(index).template.name + " ?");
                                    player.sendMessage(msg);
                                } else {
                                    UseItem.gI().useItem(player, item, index);
                                }
                            }
                        } else {
                            int iditem = _msg.reader().readShort();
                            Item item = finditem(player, iditem);
                            if (item != null && item.isNotNullItem()) {
                                UseItem.gI().useItem(player, item, index);
                            }
                        }
                    }
                }
                case DO_THROW_ITEM -> {
                    if (player == null || player.zone == null || player.zone.map == null) {
                        return;
                    }
                    if (!(player.zone.map.mapId == 21 || player.zone.map.mapId == 22 || player.zone.map.mapId == 23)) {
                        Item item = null;
                        if (index < 0) {
                            return;
                        }
                        if (where == 0) {
                            if (index >= player.inventory.itemsBody.size()) {
                                return;
                            }
                            item = player.inventory.itemsBody.get(index);
                        } else {
                            if (index >= player.inventory.itemsBag.size()) {
                                return;
                            }
                            item = player.inventory.itemsBag.get(index);
                        }

                        if (item == null || !item.isNotNullItem()) {
                            return;
                        }
                        if (item.template.id == 570) {
                            Service.gI().sendThongBao(player, "Không thể bỏ vật phẩm này.");
                            return;
                        }
                        msg = new Message(-43);
                        msg.writer().writeByte(type);
                        msg.writer().writeByte(where);
                        msg.writer().writeByte(index);
                        msg.writer().writeUTF("Bạn chắc chắn muốn vứt " + item.template.name + "?");
                        player.sendMessage(msg);
                    } else {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                    }
                }
                case ACCEPT_THROW_ITEM -> {
                    InventoryService.gI().throwItem(player, where, index);
                    Service.gI().point(player);
                    InventoryService.gI().sendItemBags(player);
                }
                case ACCEPT_USE_ITEM -> {
                    if (player != null && player.inventory != null && index >= 0 && index < player.inventory.itemsBag.size()) {
                        Item acceptItem = player.inventory.itemsBag.get(index);
                        if (acceptItem != null && acceptItem.isNotNullItem()) {
                            UseItem.gI().useItem(player, acceptItem, index);
                        }
                    }
                }
            }
        } catch (Exception e) {
            Logger.logException(UseItem.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    private boolean kiemTraCaiTrangDe(Player nguoiMac, Item item) {
        if (item == null || item.template == null || nguoiMac == null) {
            return false;
        }
        if ((item.template.id == 1381 || item.template.id == 1436)
                && !nguoiMac.isPet) {
            Service.gI().sendThongBao(nguoiMac,
                    "Cải trang này chỉ dành cho đệ!");
            return false;
        }
        return true;
    }

    private void useItem(Player pl, Item item, int indexBag) {
        if (item != null && item.isNotNullItem()) {

            if (item.template.id == 570) {
                if (!Util.isAfterMidnight(pl.lastTimeRewardWoodChest)) {
                    Service.gI().sendThongBao(pl, "Hãy chờ đến ngày mai");
                } else {
                    openRuongGo(pl);
                }
                return;
            }
            if (item.template.strRequire <= pl.nPoint.power) {
                switch (item.template.type) {
                    case 33: //card
                        UseCard(pl, item);
                        break;
                    case 7: //sách học, nâng skill
                        learnSkill(pl, item);
                        break;
                    case 6: //đậu thần
                        this.eatPea(pl);
                        break;
                    case 12: //ngọc rồng các loại
                        controllerCallRongThan(pl, item);
                        break;
                    case 23: //thú cưỡi mới
                    case 24: //thú cưỡi cũ
                        InventoryService.gI().itemBagToBody(pl, indexBag);
                        break;
                    case 11: //item bag
                        InventoryService.gI().itemBagToBody(pl, indexBag);
                        Service.gI().sendFlagBag(pl);
                        if (item.template.id == 1100) {
                            useChauHoaAnThit(pl);
                        }
                        break;
                    case 25: {
                        InventoryService.gI().itemBagToBody(pl, indexBag);
                        break;
                    }
                    case 36: // danh hiệu (trả thù tuổi thơ, siêu cấp...)
                        useDanhHieuItem(pl, item);
                        break;
                    default:
                        if (services.SprintItemUseService.tryUseSprintItem(pl, item)) {
                            return;
                        }
                        switch (item.template.id) {
                            case 992: // Nhan thoi khong
                                pl.type = 2;
                                pl.maxTime = 5;
                                Service.gI().Transport(pl);
                                break;
                            case 361: {
                                if (pl.zone == null || pl.idMark == null) {
                                    Service.gI().sendThongBao(pl, "Không thể thực hiện lúc này");
                                    break;
                                }
                                boolean hasItem;
                                synchronized (pl.inventory) {
                                    Item liveItem = InventoryService.gI().findItemBag(pl, 361);
                                    hasItem = liveItem != null && liveItem.quantity >= 1;
                                }
                                if (!hasItem) {
                                    break;
                                }
                                boolean opened = false;
                                try {
                                    pl.idGo = (short) Util.nextInt(0, 6);
                                    NgocRongNamecService.gI().menuCheckTeleNamekBall(pl);
                                    opened = pl.idMark.getIndexMenu() == ConstNpc.CONFIRM_TELE_NAMEC;
                                } catch (Exception e) {
                                    Logger.logException(UseItem.class, e);
                                }
                                if (opened) {
                                    synchronized (pl.inventory) {
                                        Item liveItem = InventoryService.gI().findItemBag(pl, 361);
                                        if (liveItem != null && liveItem.quantity >= 1) {
                                            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                                            InventoryService.gI().sendItemBags(pl);
                                        }
                                    }
                                }
                                break;
                            }
                            case 892:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 882, 883, 884);
                                Service.gI().point(pl);
                                break;
                            case 893:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 885, 886, 887);
                                Service.gI().point(pl);
                                break;
                            case 908:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 891, 892, 893);
                                Service.gI().point(pl);
                                break;
                            case 909:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 894, 895, 896);
                                Service.gI().point(pl);
                                break;
                            case 910:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 897, 898, 899);
                                Service.gI().point(pl);
                                break;
                            case 916:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 925, 926, 927);
                                Service.gI().point(pl);
                                break;
                            case 917:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 928, 929, 930);
                                Service.gI().point(pl);
                                break;
                            case 918:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 931, 932, 933);
                                Service.gI().point(pl);
                                break;
                            case 919:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 934, 935, 936);
                                Service.gI().point(pl);
                                break;
                            case 936:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 718, 719, 720);
                                Service.gI().point(pl);
                                break;
                            case 942:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 966, 967, 968);
                                Service.gI().point(pl);
                                break;
                            case 943:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 969, 970, 971);
                                Service.gI().point(pl);
                                break;
                            case 944:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 972, 973, 974);
                                Service.gI().point(pl);
                                break;
                            case 967:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1050, 1051, 1052);
                                Service.gI().point(pl);
                                break;
                            case 1008:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1074, 1075, 1076);
                                Service.gI().point(pl);
                                break;
                            case 1039:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1089, 1090, 1091);
                                Service.gI().point(pl);
                                break;
                            case 1040:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1092, 1093, 1094);
                                Service.gI().point(pl);
                                break;
                            case 1046:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, -1, -1, -1);
                                Service.gI().point(pl);
                                break;
                            case 1107:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1155, 1156, 1157);
                                Service.gI().point(pl);
                                break;
                            case 1114:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1158, 1159, 1160);
                                Service.gI().point(pl);
                                break;
                            case 1188:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1183, 1184, 1185);
                                Service.gI().point(pl);
                                break;
                            case 1202:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1201, 1202, 1203);
                                Service.gI().point(pl);
                                break;
                            case 1203:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1201, 1202, 1203);
                                Service.gI().point(pl);
                                break;
                            case 1207:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1077, 1078, 1079);
                                Service.gI().point(pl);
                                break;
                            case 1224:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1227, 1228, 1229);
                                Service.gI().point(pl);
                                break;
                            case 1225:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1233, 1234, 1235);
                                Service.gI().point(pl);
                                break;
                            case 1226:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1230, 1231, 1232);
                                Service.gI().point(pl);
                                break;
                            case 1243:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1245, 1246, 1247);
                                Service.gI().point(pl);
                                break;
                            case 1244:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1248, 1249, 1250);
                                Service.gI().point(pl);
                                break;
                            case 1256:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1267, 1268, 1269);
                                Service.gI().point(pl);
                                break;
                            case 1318:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1299, 1300, 1301);
                                Service.gI().point(pl);
                                break;
                            case 1347:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1302, 1303, 1304);
                                Service.gI().point(pl);
                                break;
                            case 1414:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1341, 1342, 1343);
                                Service.gI().point(pl);
                                break;
                            case 1435:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1347, 1348, 1349);
                                Service.gI().point(pl);
                                break;
                            case 1452:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1365, 1366, 1367);
                                Service.gI().point(pl);
                                break;
                            case 1458:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1368, 1369, 1370);
                                Service.gI().point(pl);
                                break;
                            case 1482:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1398, 1399, 1400);
                                Service.gI().point(pl);
                                break;
                            case 1497:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1401, 1402, 1403);
                                Service.gI().point(pl);
                                break;
                            case 1550:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1428, 1429, 1430);
                                Service.gI().point(pl);
                                break;
                            case 1551:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1425, 1426, 1427);
                                Service.gI().point(pl);
                                break;
                            case 1564:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1437, 1438, 1439);
                                Service.gI().point(pl);
                                break;
                            case 1568:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1443, 1444, 1445);
                                Service.gI().point(pl);
                                break;
                            case 1573:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1446, 1447, 1448);
                                Service.gI().point(pl);
                                break;
                            case 1596:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1473, 1474, 1475);
                                Service.gI().point(pl);
                                break;
                            case 1597:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1473, 1474, 1475);
                                Service.gI().point(pl);
                                break;
                            case 1611:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1488, 1494, 1495);
                                Service.gI().point(pl);
                                break;
                            case 1620:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1496, 1497, 1498);
                                Service.gI().point(pl);
                                break;
                            case 1621:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1496, 1497, 1498);
                                Service.gI().point(pl);
                                break;
                            case 1622:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1488, 1489, 1490);
                                Service.gI().point(pl);
                                break;
                            case 1629:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1505, 1506, 1507);
                                Service.gI().point(pl);
                                break;
                            case 1630:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1508, 1509, 1510);
                                Service.gI().point(pl);
                                break;
                            case 1631:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1513, 1516, 1517);
                                Service.gI().point(pl);
                                break;
                            case 1633:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1523, 1524, 1525);
                                Service.gI().point(pl);
                                break;
                            case 1654:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1526, 1529, 1530);
                                Service.gI().point(pl);
                                break;
                            case 1668:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1550, 1551, 1552);
                                Service.gI().point(pl);
                                break;
                            case 1682:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1558, 1559, 1560);
                                Service.gI().point(pl);
                                break;
                            case 1683:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1561, 1562, 1563);
                                Service.gI().point(pl);
                                break;
                            case 1686:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1572, 1573, 1574);
                                Service.gI().point(pl);
                                break;
                            case 1750:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1464, 1465, 1466);
                                Service.gI().point(pl);
                                break;
                            case 1765:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1662, 1663, 1664);
                                Service.gI().point(pl);
                                break;
                            case 1789:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1724, 1725, 1726);
                                Service.gI().point(pl);
                                break;
                            case 1727:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1616, 1617, 1618);
                                Service.gI().point(pl);
                                break;
                            case 1729:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1621, 1622, 1623);
                                Service.gI().point(pl);
                                break;
                            case 1766:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1665, 1666, 1667);
                                Service.gI().point(pl);
                                break;
                            case 1767:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1668, 1669, 1670);
                                Service.gI().point(pl);
                                break;
                            case 1768:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1671, 1672, 1673);
                                Service.gI().point(pl);
                                break;
                            case 1769:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1674, 1675, 1676);
                                Service.gI().point(pl);
                                break;
                            case 1770:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1677, 1678, 1679);
                                Service.gI().point(pl);
                                break;
                            case 1771:
                                InventoryService.gI().itemBagToBody(pl, indexBag);
                                PetService.Pet2(pl, 1680, 1681, 1682);
                                Service.gI().point(pl);
                                break;
                            case 1655: // capule kich hoat
                                UseItem.gI().CapsuleKichHoat(pl, item);
                                break;
                            case 1787: // capule kich hoat
                                UseItem.gI().MapRiengTu(pl, item);
                                break;
                            case 718: // vé tặng ngọc
                                UseItem.gI().VeTangNgoc(pl, item);
                                break;
                            case 1575: // pháo bômg
                                UseItem.gI().PhaoBong(pl, item);
                                break;
                            case 1576: // pháo bômg
                                UseItem.gI().PhaoBongVip(pl, item);
                                break;
                            case 1609: // kem trai cay
                                UseItem.gI().KemTraiCay(pl, item);
                                break;
                            case 1608:
                                UseItem.gI().QuaThieuNhi(pl, item);
                                break;
                            case 1822: // rada ngọc rồng
                                UseItem.gI().RadaNgocRong(pl, item.template.id);
                                break;
                            case 1823: // rada ngọc rồng vip
                                UseItem.gI().RadaNgocRongVip(pl, item.template.id);
                                break;
                            case 1569: // kho báu hải tặc
                                UseItem.gI().KhoBauHaiTac(pl, item.template.id);
                                break;
                            case 1798:
                            case 1801:
                            case 1799:
                            case 1800:
                            case 1802:
                                UseItem.gI().ThucAnChoThan(pl, item);
                                break;
                            case 1652: // Sử dụng item Loa Thế Giới
                               try {
                                UseItem.gI().LoaTheGioi(pl, item);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                            break;
                            case 1776:
                                UseItem.gI().OpenHopQuaThuong(pl, item.template.id);
                                break;
                            case 1777:
                                UseItem.gI().OpenHopQuaVip(pl, item.template.id);
                                break;
                            case 1592:
                                UseItem.gI().OpenHopQuaGokuDay(pl, item.template.id);
                                break;
                            case 1594:
                            case 1591:
                                UseItem.gI().OpenHopQuaGokuDayVangNgoc(pl, item.template.id);
                                break;
                            case 1840:
                                UseItem.gI().OpenHopQuaGokuDayVip(pl, item.template.id);
                                break;
                            case 1757:
                                UseItem.gI().OpenHopQuaCadic(pl, item.template.id);
                                break;
                            case 1896:
                                UseItem.gI().OpenHopQuaGGTSUPERDayVip(pl, item.template.id);
                                break;
                            case 1897:
                                UseItem.gI().OpenHopQuaGGTXENODayVip(pl, item.template.id);
                                break;
                            case 1898:
                                UseItem.gI().OpenHopQuaVGTCCDayVip(pl, item.template.id);
                                break;
                            case 1899:
                                UseItem.gI().OpenHopQuaNgoiSaoTinhTu(pl, item.template.id);
                                break;
                            case 1901:
                                UseItem.gI().OpenCapsulecaitrangVIP(pl, item.template.id);
                                break;
                            case 1453:
                                UseItem.gI().OpenRuongSPLVIP(pl, item.template.id);
                                break;
                            case 1173:
                                UseItem.gI().OpenRuongMTS(pl, item.template.id);
                                break;
                            case 1902:
                                UseItem.gI().OpenHopThienSu(pl, item.template.id);
                                break;
                            case 1821:
                                UseItem.gI().OpenTrungRongNhi(pl, item.template.id);
                                break;
                            case 1635: // co bon la
                                UseItem.gI().useItemTime(pl, item);
                                break;
                            case 1505:
                                if (!event.EventManager.VALENTINE_EVENT) {
                                    Service.gI().sendThongBao(pl, "Sự kiện Valentine hiện đang tạm đóng!");
                                    break;
                                }
                                Item gm = null;
                                if (item.isNotNullItem()) {
                                    if (item.isGiayMau()) {
                                        gm = item;
                                    }
                                }
                                NpcService.gI().createMenuConMeo(pl, ConstNpc.event3, -1,
                                        "|1|Gói Hộp đựng quà\n"
                                        + "|2|Giấy màu " + (gm != null ? gm.quantity : 0) + "/99\n"
                                        + "|2|Giá vàng 2.000.000",
                                        "Đồng ý", "Đóng");

                                break;
                            case 1506:
                            case 1507:
                            case 1508:
                            case 1509:
                                if (!event.EventManager.VALENTINE_EVENT) {
                                    Service.gI().sendThongBao(pl, "Sự kiện Valentine hiện đang tạm đóng!");
                                    break;
                                }
                                NpcService.gI().createMenuConMeo(pl, ConstNpc.event3_1, -1,
                                        "Bạn muốn gói loại nào",
                                        "Gói Hộp quà nhẹ nhàng", "Gói Hộp quà chỉnh chu", "Từ chối");
                                break;
                            case 211: //nho tím
                            case 212: //nho xanh
                                eatGrapes(pl, item);
                                break;
                            case 460:
                                XuongCho(pl, item);
                                break;
                            case 962:
                                C5(pl, item);
                                break;
                            case 963:
                                C7(pl, item);
                                break;
                            case 342:
                            case 343:
                            case 344:
                            case 345: {
                                if (pl.zone == null || pl.inventory == null || item == null || item.template == null) {
                                    Service.gI().sendThongBao(pl, "Không thể thực hiện lúc này");
                                    break;
                                }
                                boolean mapFull = false;
                                synchronized (pl.inventory) {
                                    Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
                                    if (liveItem == null || liveItem.quantity < 1) {
                                        break;
                                    }
                                    if (pl.zone.items != null && pl.zone.items.stream().filter(it -> it != null && it.itemTemplate != null && it.itemTemplate.type == 22).count() < 3) {
                                        Service.gI().dropSatellite(pl, liveItem, pl.zone, pl.location.x, pl.location.y);
                                        InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                                    } else {
                                        mapFull = true;
                                    }
                                }
                                if (mapFull) {
                                    Service.gI().sendThongBaoOK(pl, "Mỗi map chỉ đặt được 3 Vệ Tinh");
                                }
                                break;
                            }
                            case 380: //cskb
                                openCSKB(pl, item);
                                break;
                            case 1614:
                            case 1615:
                            case 1616:
                            case 381: //cuồng nộ
                            case 382: //bổ huyết
                            case 383: //bổ khí
                            case 384: //giáp xên
                            case 385: //ẩn danh
                            case 379: //máy dò capsule
                            case 638: //commeson                           
                            case 579:
                            case 1045: //đuôi khỉ
                            case 663: //bánh pudding
                            case 664: //xúc xíc
                            case 665: //kem dâu
                            case 666: //mì ly
                            case 667: //sushi
                            case 764: //Khau Trang
                            case 1150:
                            case 1151:
                            case 1152:
                            case 1153:
                            case 1154:
                            case 1233:
                            case 1532:
                            case 1628:

                                useItemTime(pl, item);
                                break;
                            case 880:
                            case 881:
                            case 882:
                                if (pl.itemTime.isEatMeal2) {
                                    Service.gI().sendThongBao(pl, "Chỉ được sử dụng 1 cái");
                                    break;
                                }
                                useItemTime(pl, item);
                                break;
                            case 521: //tdlt
                                useTDLT(pl, item);
                                break;
                            case 454: //bông tai
                                UseItem.gI().usePorata(pl);
                                break;
                            case 921: //bông tai
                                UseItem.gI().usePorata2(pl);
                                break;
                                case 1819: //bông tai
                                UseItem.gI().usePorata3(pl);
                                break;
                            case 1930: //bông tai cấp 4
                                UseItem.gI().usePorata4(pl);
                                break;
                            case 1933: //bông tai cấp 5
                                UseItem.gI().usePorata5(pl);
                                break;
                            case 193: { //gói 10 viên capsule
                                if (pl.zone == null || pl.idMark == null || pl.idNRNM != -1) {
                                    Service.gI().sendThongBao(pl, pl.idNRNM != -1 ? "Không thể mang ngọc rồng này lên Phi thuyền" : "Không thể thực hiện lúc này");
                                    break;
                                }
                                boolean hasItem;
                                synchronized (pl.inventory) {
                                    Item liveItem = InventoryService.gI().findItemBag(pl, 193);
                                    hasItem = liveItem != null && liveItem.quantity >= 1;
                                }
                                if (!hasItem) {
                                    break;
                                }
                                boolean opened = false;
                                try {
                                    openCapsuleUI(pl);
                                    opened = pl.mapCapsule != null && !pl.mapCapsule.isEmpty();
                                } catch (Exception e) {
                                    Logger.logException(UseItem.class, e);
                                }
                                if (opened) {
                                    synchronized (pl.inventory) {
                                        Item liveItem = InventoryService.gI().findItemBag(pl, 193);
                                        if (liveItem != null && liveItem.quantity >= 1) {
                                            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                                            InventoryService.gI().sendItemBags(pl);
                                        }
                                    }
                                }
                                break;
                            }
                            case 194: //capsule đặc biệt
                                openCapsuleUI(pl);
                                break;
                            case 401: //đổi đệ tử
                                changePet(pl, item);
                                break;
                            case 402: //sách nâng chiêu 1 đệ tử
                            case 403: //sách nâng chiêu 2 đệ tử
                            case 404: //sách nâng chiêu 3 đệ tử
                            case 759: //sách nâng chiêu 4 đệ tử
                                upSkillPet(pl, item);
                                break;
                            case 726:
                                UseItem.gI().ItemManhGiay(pl, item);
                                break;
                            case 727:
                            case 728:
                                UseItem.gI().ItemSieuThanThuy(pl, item);
                                break;
                            case 1775:
                                UseItem.gI().OpenHopThanlinh(pl, item.template.id);
                                break;
                            case 648:
                                UseItem.gI().NoelItemBox(pl, item);
                                break;
                            case 1895:
                                UseItem.gI().openTuiNgocRongBang(pl, item);
                                break;
                            case 1993:
                                UseItem.gI().useBinhOxyMaGioi(pl, item);
                                break;
                            case 1701:
                                UseItem.gI().openHopBanhTrungThuDacBiet(pl, item);
                                break;
                            case 737:
                                UseItem.gI().openCapsuleTrungThu(pl, item);
                                break;
                            case 1747:
                                UseItem.gI().openHopQuaBlackFriday(pl, item);
                                break;
                            case 1099:
                                UseItem.gI().useChauHoaHongXanh(pl, item);
                                break;
                            case 533:
                                UseItem.gI().useKeoGiangSinh(pl, item);
                                break;
                            case 397:
                                UseItem.gI().openEventRewardBox(pl, item, "TET_NORMAL");
                                break;
                            case 398:
                                UseItem.gI().openEventRewardBox(pl, item, "TET_VIP");
                                break;
                            case 818:
                                UseItem.gI().openEventRewardBox(pl, item, "HW_NORMAL");
                                break;
                            case 1116:
                                UseItem.gI().openEventRewardBox(pl, item, "HW_VIP");
                                break;
                            case 1510:
                                UseItem.gI().openEventRewardBox(pl, item, "VAL_NORMAL");
                                break;
                            case 1511:
                                UseItem.gI().openEventRewardBox(pl, item, "VAL_VIP");
                                break;
                            case 1171:
                                UseItem.gI().ChuLunBox(pl, item);
                                break;
                            case 1560:
                                if (InventoryService.gI().findItem(pl.inventory.itemsBag, 1561) != null) {
                                    UseItem.gI().RuongNgocRong(pl, item);
                                } else {
                                    Service.gI().sendThongBao(pl, "Bạn không có chía khoá vàng!");
                                }
                                break;

                            case 1170:
                                UseItem.gI().BlackGokuItemBoxEventNoel(pl, item);
                                break;
                            case 736:
                                ItemService.gI().OpenItem736(pl, item);
                                break;
                            case 987:
                                Service.gI().sendThongBao(pl, "Bảo vệ trang bị không bị rớt cấp"); //đá bảo vệ
                                break;
                            case 568: { //quả trứng
                                if (pl.inventory == null) {
                                    break;
                                }
                                boolean created = false;
                                boolean alreadyHas = false;
                                synchronized (pl.inventory) {
                                    Item liveItem = InventoryService.gI().findItemBag(pl, 568);
                                    if (liveItem == null || liveItem.quantity < 1) {
                                        break;
                                    }
                                    if (pl.mabuEgg == null) {
                                        MabuEgg.createMabuEgg(pl);
                                        InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                                        created = true;
                                    } else {
                                        alreadyHas = true;
                                    }
                                }
                                if (created) {
                                    if (pl.zone != null && pl.zone.map != null && pl.zone.map.mapId == (21 + pl.gender)) {
                                        if (pl.mabuEgg != null) {
                                            pl.mabuEgg.sendMabuEgg();
                                        }
                                    }
                                } else if (alreadyHas) {
                                    Service.gI().sendThongBao(pl, "Bạn đã có quả trứng nên không thể sử dụng");
                                }
                                break;
                            }
                            case 2006:
                                Input.gI().createFormChangeNameByItem(pl);
                                break;
                            case 1758: {
                                Player player = pl;
                                synchronized (pl.inventory) {
                                    Item liveBook = InventoryService.gI().findItemBag(pl, 1758);
                                    if (liveBook == null || liveBook.quantity < 1) {
                                        return;
                                    }
                                    if (player.pet == null) {
                                        Service.gI().sendThongBao(player, "Ngươi làm gì có đệ tử?");
                                        return;
                                    }
                                    if (player.pet.playerSkill == null || player.pet.playerSkill.skills == null
                                            || player.pet.playerSkill.skills.size() <= 1
                                            || player.pet.playerSkill.skills.get(1).skillId == -1) {
                                        Service.gI().sendThongBao(player, "Ít nhất đệ tử ngươi phải có chiêu 2 chứ!");
                                        return;
                                    }
                                    player.pet.openSkill2();
                                    InventoryService.gI().subQuantityItemsBag(pl, liveBook, 1);
                                }
                            }
                            break;
                            case 1759: {
                                Player player = pl;
                                synchronized (pl.inventory) {
                                    Item liveBook = InventoryService.gI().findItemBag(pl, 1759);
                                    if (liveBook == null || liveBook.quantity < 1) {
                                        return;
                                    }
                                    if (player.pet == null) {
                                        Service.gI().sendThongBao(player, "Ngươi làm gì có đệ tử?");
                                        return;
                                    }
                                    if (player.pet.playerSkill == null || player.pet.playerSkill.skills == null
                                            || player.pet.playerSkill.skills.size() <= 2
                                            || player.pet.playerSkill.skills.get(2).skillId == -1) {
                                        Service.gI().sendThongBao(player, "Ít nhất đệ tử ngươi phải có chiêu 3 chứ!");
                                        return;
                                    }
                                    player.pet.openSkill3();
                                    InventoryService.gI().subQuantityItemsBag(pl, liveBook, 1);
                                }
                            }
                            break;
                            case 1774: // đệ tử Black Goku
                                usePetBlackGoku(pl, item);
                                break;
                            case 1795: //đổi đệ tử
                                changePetRamdom(pl, item);
                                break;
                            case 1760: {
                                Player player = pl;
                                synchronized (pl.inventory) {
                                    Item liveBook = InventoryService.gI().findItemBag(pl, 1760);
                                    if (liveBook == null || liveBook.quantity < 1) {
                                        return;
                                    }
                                    if (player.pet == null) {
                                        Service.gI().sendThongBao(player, "Ngươi làm gì có đệ tử?");
                                        return;
                                    }
                                    if (player.pet.playerSkill == null || player.pet.playerSkill.skills == null
                                            || player.pet.playerSkill.skills.size() <= 3
                                            || player.pet.playerSkill.skills.get(3).skillId == -1) {
                                        Service.gI().sendThongBao(player, "Ít nhất đệ tử ngươi phải có chiêu 4 chứ!");
                                        return;
                                    }
                                    player.pet.openSkill4();
                                    InventoryService.gI().subQuantityItemsBag(pl, liveBook, 1);
                                }
                            }
                            break;
                        }
                        break;
                }
                TaskService.gI().checkDoneTaskUseItem(pl, item);
                InventoryService.gI().sendItemBags(pl);
            } else {
                Service.gI().sendThongBaoOK(pl, "Sức mạnh không đủ yêu cầu");
            }
        }
    }

    public void openRuongGo(Player player) {
        if (player == null || player.inventory == null) {
            return;
        }
        synchronized (player.inventory) {
            Item ruongGo = InventoryService.gI().findItemBag(player, 570);
            if (ruongGo == null || ruongGo.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có Rương Gỗ!");
                return;
            }
            int level = InventoryService.gI().getParam(player, 72, 570);
            int requiredSlots = calculateRequiredEmptySlots(level);
            if (InventoryService.gI().getCountEmptyBag(player) < requiredSlots) {
                Service.gI().sendThongBao(player, "Cần ít nhất " + (requiredSlots - InventoryService.gI().getCountEmptyBag(player)) + " ô trống trong hành trang");
                return;
            }
            player.itemsWoodChest.clear();
            if (level == 0) {
                Item item = ItemService.gI().createNewItem((short) 190);
                item.quantity = 1;
                if (!InventoryService.gI().addItemBag(player, item)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, ruongGo, 1);
                BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.GO_DAU_TRE, 1);
                BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.GO_DAU_TRE1, 1);
                BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.GO_DAU_TRE2, 1);
                InventoryService.gI().sendItemBags(player);

                Service.gI().sendThongBao(player, "reward");
                return;
            }
            int baseGoldAmount = 100 * level;
            int randomFactor = Util.nextInt(-15, 15);
            int goldAmount = baseGoldAmount + (baseGoldAmount * randomFactor / 100);

            Item itemGold = ItemService.gI().createNewItem((short) 190);
            itemGold.quantity = goldAmount * 1000;
            player.itemsWoodChest.add(itemGold);
            if (level >= 9) {
                int quantity = 100 + (level - 9) * 20;
                Item item77 = ItemService.gI().createNewItem((short) 77);
                item77.quantity = quantity;
                player.itemsWoodChest.add(item77);
            }

            // Phần thưởng đồ tại rương
            int clothesCount = 1;
            if (level >= 5 && level <= 8) {
                clothesCount = 2;  // Nếu cấp độ từ 5 đến 8, thưởng 2 món đồ
            } else if (level >= 10 && level <= 12) {
                clothesCount = 3;  // Nếu cấp độ từ 10 đến 12, thưởng 3 món đồ
            }

            // Tạo đồ thưởng (clothes) và thêm vào phần thưởng
            for (int i = 0; i < clothesCount; i++) {
                int randItemId = randClothes(level);  // Lấy ID ngẫu nhiên của món đồ
                Item rewardItem = ItemService.gI().createNewItem((short) randItemId);
                List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop((short) randItemId);
                if (ops != null && !ops.isEmpty()) {
                    for (Item.ItemOption op : ops) {
                        if (op != null && op.optionTemplate != null) {
                            rewardItem.itemOptions.add(new Item.ItemOption(op.optionTemplate.id, op.param));
                        }
                    }
                }
                rewardItem.quantity = 1;  // Số lượng món đồ là 1
                player.itemsWoodChest.add(rewardItem);  // Thêm món đồ vào phần thưởng
            }

            // Phần thưởng item ngẫu nhiên (từ rewardItems)
            int[] rewardItems = {17, 18, 19, 20, 380, 381, 382, 383, 384, 385, 1229};
            int rewardCount = 2;  // Số lượng item mặc định

            // Thay đổi số lượng phần thưởng tùy theo cấp độ
            if (level >= 5 && level <= 8) {
                rewardCount = 3;  // Nếu cấp độ từ 5 đến 8, thưởng 3 item ngẫu nhiên
            } else if (level >= 10 && level <= 12) {
                rewardCount = 4;  // Nếu cấp độ từ 10 đến 12, thưởng 4 item ngẫu nhiên
            }

            // Thêm item ngẫu nhiên vào phần thưởng
            Set<Integer> selectedItems = new HashSet<>();
            while (selectedItems.size() < rewardCount) {
                int randItemId = rewardItems[Util.nextInt(0, rewardItems.length - 1)];
                if (!selectedItems.contains(randItemId)) {
                    selectedItems.add(randItemId);
                    Item rewardItem = ItemService.gI().createNewItem((short) randItemId);
                    rewardItem.quantity = Util.nextInt(1, level);  // Số lượng item phụ thuộc vào cấp độ
                    player.itemsWoodChest.add(rewardItem);  // Thêm item vào phần thưởng
                }
            }

            // Phần thưởng sao pha lê (nâng cấp)
            int saoPhaLeCount = (level > 9) ? 2 : 1;  // Nếu cấp độ > 9, thêm 2 sao phá lệ
            for (int i = 0; i < saoPhaLeCount; i++) {
                int rand = Util.nextInt(0, 6);
                Item level1 = ItemService.gI().createNewItem((short) (441 + rand));
                level1.itemOptions.add(new Item.ItemOption(95 + rand, (rand == 3 || rand == 4) ? 3 : 5));
                level1.quantity = Util.nextInt(1, 3);  // Số lượng sao phá lệ
                player.itemsWoodChest.add(level1);  // Thêm sao phá lệ vào phần thưởng
            }
            int dncCount = (level > 9) ? 2 : 1;
            for (int i = 0; i < dncCount; i++) {
                int rand = Util.nextInt(0, 4);
                Item dnc = ItemService.gI().createNewItem((short) (220 + rand));
                dnc.itemOptions.add(new Item.ItemOption(71 - rand, 0));
                dnc.quantity = Util.nextInt(1, level * 2);  // Số lượng đá nâng cấp phụ thuộc vào cấp độ
                player.itemsWoodChest.add(dnc);  // Thêm đá nâng cấp vào phần thưởng
            }

            // Snapshot hành trang để rollback nếu addItemBag thất bại giữa chừng
            List<Item> bag = player.inventory.itemsBag;
            int n = bag.size();
            Item[] snapshotRefs = new Item[n];
            int[] snapshotQty = new int[n];
            for (int s = 0; s < n; s++) {
                Item slot = bag.get(s);
                snapshotRefs[s] = slot;
                snapshotQty[s] = slot != null ? slot.quantity : 0;
            }
            for (Item it : player.itemsWoodChest) {
                if (!InventoryService.gI().addItemBag(player, it)) {
                    for (int s = 0; s < n; s++) {
                        Item prev = snapshotRefs[s];
                        if (prev != null) {
                            prev.quantity = snapshotQty[s];
                        }
                        bag.set(s, prev);
                    }
                    player.itemsWoodChest.clear();
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống để mở rương gỗ!");
                    return;
                }
            }

            // Chỉ trừ rương gỗ và cộng badge sau khi thêm phần thưởng thành công
            InventoryService.gI().subQuantityItemsBag(player, ruongGo, 1);
            BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.GO_DAU_TRE, 1);
            BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.GO_DAU_TRE1, 1);
            BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.GO_DAU_TRE2, 1);
            InventoryService.gI().sendItemBags(player);

            // Cập nhật chỉ số rương gỗ
            player.indexWoodChest = player.itemsWoodChest.size() - 1;
            int i = player.indexWoodChest;
            if (i < 0) {
                return;
            }
            Item itemWoodChest = player.itemsWoodChest.get(i);
            player.indexWoodChest--;
            String info = "|1|" + itemWoodChest.template.name;
            if (itemWoodChest.quantity > 1) {
                info += " (x" + itemWoodChest.quantity + ")";
            }

            String info2 = "\n|2|";
            if (!itemWoodChest.itemOptions.isEmpty()) {
                for (Item.ItemOption io : itemWoodChest.itemOptions) {
                    if (io.optionTemplate.id != 102 && io.optionTemplate.id != 73) {
                        info2 += io.getOptionString() + "\n";
                    }
                }
            }
            info = (info2.length() > "\n|2|".length() ? (info + info2).trim() : info.trim()) + "\n|0|" + itemWoodChest.template.description;
            NpcService.gI().createMenuConMeo(player, ConstNpc.RUONG_GO, -1, "Bạn nhận được\n"
                        + info.trim(), "OK" + (i > 0 ? " [" + i + "]" : ""));
        }
    }

    public int calculateRequiredEmptySlots(int level) {
        // Khởi tạo số ô trống cần thiết
        int requiredSlots = 0;

        // Tính số lượng vàng
        int baseGoldAmount = 100 * level;
        int randomFactor = Util.nextInt(-15, 15);
        int goldAmount = baseGoldAmount + (baseGoldAmount * randomFactor / 100);

        // Vàng có ID 190, không tính vào số ô trống yêu cầu
        if (goldAmount > 0) {
            requiredSlots++;
        }

        // Tính phần thưởng quần áo
        int clothesCount = 1;
        if (level >= 5 && level <= 8) {
            clothesCount = 2;
        } else if (level >= 10 && level <= 12) {
            clothesCount = 3;
        }
        // Đếm số phần thưởng quần áo
        requiredSlots += clothesCount;

        // Tính phần thưởng item hỗ trợ
        int[] rewardItems = {17, 18, 19, 20, 380, 381, 382, 383, 384, 385, 1229};
        int rewardCount = 2;

        if (level >= 5 && level <= 8) {
            rewardCount = 3;
        } else if (level >= 10 && level <= 12) {
            rewardCount = 4;
        }
        // Đếm phần thưởng item hỗ trợ
        requiredSlots += rewardCount;

        // Tính sao pha lê (Số lượng 2 nếu level > 9)
        int saoPhaLeCount = (level > 9) ? 2 : 1;
        requiredSlots += saoPhaLeCount;

        // Tính đá nâng cấp (Số lượng 2 nếu level > 9)
        int dncCount = (level > 9) ? 2 : 1;
        requiredSlots += dncCount;

        // Trả về tổng số ô trống cần thiết
        return requiredSlots;
    }
    
    public void RadaNgocRong(Player player, int itemUseiD) {
        boolean opened = false;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) > 0) {
                Item itemused = InventoryService.gI().findItemBag(player, 1822);

                if (itemused == null || itemused.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                    return;
                }

                int[] itemIds = {1579, 1580, 1581, 1582, 1583, 1584, 1585};
                int randomIndex = (int) (Math.random() * itemIds.length);
                short randomItemId = (short) itemIds[randomIndex];

                Item newItem = ItemService.gI().createNewItem(randomItemId);
                RewardService.gI().initChiSoItem(newItem);

                int dame = randomInRange(10, 17);
                int hp = randomInRange(10, 17);
                int ki = randomInRange(10, 17);
                int khongthegiaodich = randomInRange(0, 0);

                newItem.itemOptions.add(new ItemOption(50, dame));
                newItem.itemOptions.add(new ItemOption(77, hp));
                newItem.itemOptions.add(new ItemOption(103, ki));
                newItem.itemOptions.add(new ItemOption(30, khongthegiaodich));

                int randomOption = (int) (Math.random() * 100);
                newItem.itemOptions.add(new ItemOption(93, randomOption < 0.5 ? 0 : 15));

                if (!InventoryService.gI().addItemBag(player, newItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
                opened = true;
            }
        }
        if (opened) {
            PlayerService.gI().sendInfoHpMpMoney(player);
            InventoryService.gI().sendItemBags(player);
        }
    }
    
    public void RadaNgocRongVip(Player player, int itemUseiD) {
        boolean opened = false;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) > 0) {
                Item itemused = InventoryService.gI().findItemBag(player, 1823);

                if (itemused == null || itemused.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                    return;
                }

                int[] itemIds = {1586, 1809, 1810, 1811, 1812, 1813, 1814};
                int randomIndex = (int) (Math.random() * itemIds.length);
                short randomItemId = (short) itemIds[randomIndex];

                Item newItem = ItemService.gI().createNewItem(randomItemId);
                RewardService.gI().initChiSoItem(newItem);

                int dame = randomInRange(10, 20);
                int hp = randomInRange(10, 20);
                int ki = randomInRange(10, 20);
                int khongthegiaodich = randomInRange(0, 0);

                newItem.itemOptions.add(new ItemOption(50, dame));
                newItem.itemOptions.add(new ItemOption(77, hp));
                newItem.itemOptions.add(new ItemOption(103, ki));
                newItem.itemOptions.add(new ItemOption(210, 3));
                newItem.itemOptions.add(new ItemOption(30, khongthegiaodich));

                int randomOption = (int) (Math.random() * 100);
                newItem.itemOptions.add(new ItemOption(93, randomOption < 0.5 ? 0 : 15));

                if (!InventoryService.gI().addItemBag(player, newItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
                opened = true;
            }
        }
        if (opened) {
            PlayerService.gI().sendInfoHpMpMoney(player);
            InventoryService.gI().sendItemBags(player);
        }
    }
    
    public void KhoBauHaiTac(Player player, int itemUseiD) {
        boolean opened = false;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) > 0) {
                Item itemused = InventoryService.gI().findItemBag(player, 1569);

                if (itemused == null || itemused.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                    return;
                }

                int[] itemIds = {618, 619, 620, 621, 622, 623, 624, 625,626};
                int randomIndex = (int) (Math.random() * itemIds.length);
                short randomItemId = (short) itemIds[randomIndex];

                Item newItem = ItemService.gI().createNewItem(randomItemId);
                RewardService.gI().initChiSoItem(newItem);

                int dame = randomInRange(10, 15);
                int hp = randomInRange(10, 15);
                int ki = randomInRange(10, 15);
                int khongthegiaodich = randomInRange(0, 0);

                newItem.itemOptions.add(new ItemOption(50, dame));
                newItem.itemOptions.add(new ItemOption(77, hp));
                newItem.itemOptions.add(new ItemOption(103, ki));
                newItem.itemOptions.add(new ItemOption(210, 2));
                newItem.itemOptions.add(new ItemOption(30, khongthegiaodich));

                int randomOption = (int) (Math.random() * 100);
                newItem.itemOptions.add(new ItemOption(93, randomOption < 0.5 ? 0 : 15));

                if (!InventoryService.gI().addItemBag(player, newItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
                opened = true;
            }
        }
        if (opened) {
            PlayerService.gI().sendInfoHpMpMoney(player);
            InventoryService.gI().sendItemBags(player);
        }
    }

    private int randClothes(int level) {
        int result = level - Util.nextInt(2, 4);
        if (result < 1) {
            result = 1;
        }
        return ConstItem.LIST_ITEM_CLOTHES[Util.nextInt(0, 2)][Util.nextInt(0, 4)][result];
    }

    private void changePet(Player player, Item item) {
        if (player == null || player.inventory == null || item == null || item.template == null) {
            return;
        }
        boolean changed = false;
        String error = null;
        synchronized (player.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(player, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            if (player.pet != null) {
                if (!isPetBodyEmpty(player)) {
                    error = "Vui lòng tháo hết trang bị của đệ tử trước!";
                } else {
                    int gender = player.pet.gender + 1;
                    if (gender > 2) {
                        gender = 0;
                    }
                    PetService.gI().changeNormalPet(player, gender);
                    InventoryService.gI().subQuantityItemsBag(player, liveItem, 1);
                    changed = true;
                }
            } else {
                error = "Không thể thực hiện";
            }
        }
        if (changed) {
            InventoryService.gI().sendItemBags(player);
        } else if (error != null) {
            Service.gI().sendThongBao(player, error);
        }
    }

    private boolean isPetBodyEmpty(Player player) {
        if (player.pet == null || player.pet.inventory == null || player.pet.inventory.itemsBody == null) {
            return true;
        }
        for (Item it : player.pet.inventory.itemsBody) {
            if (it != null && it.isNotNullItem()) {
                return false;
            }
        }
        return true;
    }

    private void usePetBlackGoku(Player player, Item item) {
        if (player == null || player.inventory == null || item == null || item.template == null) {
            return;
        }
        boolean changed = false;
        String error = null;
        synchronized (player.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(player, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            if (player.pet == null) {
                PetService.gI().createBlackPet(player);
                InventoryService.gI().subQuantityItemsBag(player, liveItem, 1);
                changed = true;
            } else if (!isPetBodyEmpty(player)) {
                error = "Vui lòng tháo hết trang bị của đệ tử trước!";
            } else {
                PetService.gI().changeBlackPet(player);
                InventoryService.gI().subQuantityItemsBag(player, liveItem, 1);
                changed = true;
            }
        }
        if (changed) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Bạn đã nhận được Đệ tử Black Goku!");
        } else if (error != null) {
            Service.gI().sendThongBao(player, error);
        }
    }

    private void changePetRamdom(Player player, Item item) {
        if (player == null || player.inventory == null || player.inventory.itemsBag == null
                || item == null || item.template == null) {
            return;
        }
        if (item.template.id != 1795) {
            Service.gI().sendThongBao(player, "Vật phẩm không hợp lệ!");
            return;
        }
        boolean changed = false;
        String error = null;
        synchronized (player.inventory) {
            if (!player.inventory.itemsBag.contains(item) || item.quantity < 1 || item.template.id != 1795) {
                return;
            }
            if (!item.hasOption(250, 3000)) {
                error = "Cần ít nhất 3000 sức mạnh Kilis để mở!";
            } else if (player.pet == null) {
                error = "Bạn chưa có đệ tử!";
            } else if (!isPetBodyEmpty(player)) {
                error = "Vui lòng tháo hết trang bị của đệ tử trước!";
            } else {
                if (player.pet.typePet == 2 || player.pet.typePet == 3 || player.pet.typePet == 4) {
                    error = "Đệ tử của bạn đã là đệ tử cao cấp (Uub / Kid Beer / Kid Jiren)!";
                } else if (player.pet.typePet != 5) {
                    error = "Bạn phải tiến hóa lên Đệ Black Goku trước (tại Bà Hạt Mít từ Đệ Mabư >= 70 tỷ SM) rồi mới có thể lên Uub / Kid Beer / Kid Jiren!";
                } else {
                    int[] petTypes = {2, 3, 4};
                    int randomType = petTypes[rand.nextInt(petTypes.length)];
                    switch (randomType) {
                        case 2:
                            PetService.gI().changeUubPet(player);
                            break;
                        case 3:
                            PetService.gI().changeKidBeerPet(player);
                            break;
                        case 4:
                            PetService.gI().changeJirenPet(player);
                            break;
                    }
                    InventoryService.gI().subQuantityItemsBag(player, item, 1);
                    changed = true;
                }
            }
        }
        if (changed) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Bạn đã nhận được đệ tử mới!");
        } else if (error != null) {
            Service.gI().sendThongBao(player, error);
        }
    }

    private void eatGrapes(Player pl, Item item) {
        if (pl == null || pl.inventory == null || pl.nPoint == null || item == null || item.template == null) {
            return;
        }
        if (pl.nPoint.maxStamina <= 0) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện lúc này");
            return;
        }
        boolean consumed = false;
        String notify = null;
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int percentCurrentStatima = pl.nPoint.stamina * 100 / pl.nPoint.maxStamina;
            if (percentCurrentStatima > 50) {
                notify = "Thể lực vẫn còn trên 50%";
            } else if (liveItem.template.id == 211) {
                pl.nPoint.stamina = pl.nPoint.maxStamina;
                InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                consumed = true;
                notify = "Thể lực của bạn đã được hồi phục 100%";
            } else if (liveItem.template.id == 212) {
                pl.nPoint.stamina += (pl.nPoint.maxStamina * 20 / 100);
                InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                consumed = true;
                notify = "Thể lực của bạn đã được hồi phục 20%";
            }
        }
        if (notify != null) {
            Service.gI().sendThongBao(pl, notify);
        }
        if (consumed) {
            InventoryService.gI().sendItemBags(pl);
            PlayerService.gI().sendCurrentStamina(pl);
        }
    }

    private void PhaoBong(Player pl, Item item) {
        if (pl == null || pl.inventory == null) {
            return;
        }
        synchronized (pl.inventory) {
            Item removeItem = InventoryService.gI().findItemBag(pl, 1575);
            if (removeItem == null || removeItem.quantity < 1) {
                Service.gI().sendThongBao(pl, "Bạn không có pháo bông để đốt!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, removeItem, 1);
            BadgesTaskService.updateCountBagesTask(pl, ConstTaskBadges.XSMAX, 1);
            int[][] gold = {{5000, 20000}};
            long addGold = Math.max(0L, Math.min(Inventory.LIMIT_GOLD - pl.inventory.gold, Util.nextInt(gold[0][0], gold[0][1])));
            pl.inventory.gold += addGold;
            pl.point_sukien += 1;
            Manager.isTopSukienChanged = true;
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().LogicEffect(pl, 62, 1, -1, 1, 1, 15000);
        Service.gI().LogicEffect(pl, 63, 1, -1, 1, 1, 5000);
        Service.gI().LogicEffect(pl, 64, 1, -1, 1, 1, 5000);
        Service.gI().LogicEffect(pl, 65, 1, -1, 1, 1, 5000);
        PlayerService.gI().sendInfoHpMpMoney(pl);
        Service.gI().sendThongBao(pl, "Đốt Pháo bông rực rỡ (+1 điểm Đua Top)!");
    }

    private void PhaoBongVip(Player pl, Item item) {
        if (pl == null || pl.inventory == null) {
            return;
        }
        synchronized (pl.inventory) {
            Item removeItem = InventoryService.gI().findItemBag(pl, 1576);
            if (removeItem == null || removeItem.quantity < 1) {
                Service.gI().sendThongBao(pl, "Bạn không có pháo bông VIP để đốt!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, removeItem, 1);
            BadgesTaskService.updateCountBagesTask(pl, ConstTaskBadges.XSMAX, 1);
            int[][] gold = {{500000, 2000000}};
            long addGold = Math.max(0L, Math.min(Inventory.LIMIT_GOLD - pl.inventory.gold, Util.nextInt(gold[0][0], gold[0][1])));
            pl.inventory.gold += addGold;
            pl.point_sukien += 3;
            Manager.isTopSukienChanged = true;
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().LogicEffect(pl, 62, 1, -1, 1, 1, 15000);
        Service.gI().LogicEffect(pl, 63, 1, -1, 1, 1, 5000);
        Service.gI().LogicEffect(pl, 64, 1, -1, 1, 1, 5000);
        Service.gI().LogicEffect(pl, 65, 1, -1, 1, 1, 5000);
        PlayerService.gI().sendInfoHpMpMoney(pl);
        Service.gI().sendThongBao(pl, "Đốt Pháo bông VIP rực rỡ (+3 điểm Đua Top)!");
    }

    private void KemTraiCay(Player player, Item item) {
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item itemused = InventoryService.gI().findItemBag(player, 1609);
            if (itemused == null || itemused.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                return;
            }

            int[] itemIds = {1804};
            int randomIndex = (int) (Math.random() * itemIds.length);
            short randomItemId = (short) itemIds[randomIndex];

            newItem = ItemService.gI().createNewItem(randomItemId);
            RewardService.gI().initChiSoItem(newItem);

            int dame = randomInRange(20, 28);
            int hp = randomInRange(20, 30);
            int ki = randomInRange(20, 30);
            int khongthegiaodich = randomInRange(0, 0);

            newItem.itemOptions.add(new ItemOption(50, dame));
            newItem.itemOptions.add(new ItemOption(77, hp));
            newItem.itemOptions.add(new ItemOption(103, ki));
            newItem.itemOptions.add(new ItemOption(30, khongthegiaodich));

            if (Util.isTrue(90, 100)) {
                newItem.itemOptions.add(new ItemOption(93, 15));
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
        }
        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.XSMAX, 1);

        player.point_sukien2 += 1;
        if (!Manager.isTopSukien2Changed) {
            Manager.isTopSukien2Changed = true;
        }
        player.point_sukien += 2;
        Manager.isTopSukienChanged = true;

        PlayerService.gI().sendInfoHpMpMoney(player);
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Bạn nhận được " + newItem.template.name + " (+2 điểm Đua Top)!");
    }

    private void QuaThieuNhi(Player player, Item item) {
        Item newItem = null;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) > 0) {
                Item itemused = InventoryService.gI().findItemBag(player, 1608);
                if (itemused == null || itemused.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                    return;
                }

                int[] itemIds = {1807, 1599, 1600, 1601, 1602};
                int randomIndex = (int) (Math.random() * itemIds.length);
                short randomItemId = (short) itemIds[randomIndex];

                newItem = ItemService.gI().createNewItem(randomItemId);
                if (newItem == null) {
                    Service.gI().sendThongBao(player, "Không thể tạo vật phẩm. Liên hệ admin.");
                    return;
                }

                RewardService.gI().initChiSoItem(newItem);

                int dame = randomInRange(20, 25);
                int hp = randomInRange(20, 25);
                int ki = randomInRange(20, 25);
                int khongthegiaodich = 0;

                newItem.itemOptions.add(new ItemOption(50, dame));
                newItem.itemOptions.add(new ItemOption(77, hp));
                newItem.itemOptions.add(new ItemOption(103, ki));
                newItem.itemOptions.add(new ItemOption(210, 4));
                newItem.itemOptions.add(new ItemOption(30, khongthegiaodich));
                if (Math.random() >= 0.5) {
                    newItem.itemOptions.add(new ItemOption(93, 15));
                }

                if (!InventoryService.gI().addItemBag(player, newItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
            }
        }
        if (newItem != null) {
            BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.XSMAX, 1);

            player.point_sukien += 1;
            Manager.isTopSukienChanged = true;

            PlayerService.gI().sendInfoHpMpMoney(player);
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Bạn nhận được " + newItem.template.name + " (+1 điểm Đua Top)!");
        } else {
            Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
        }
    }

    private void ThucAnChoThan(Player player, Item item) {
        if (!event.EventManager.VU_LAN_FOOD_EVENT) {
            Service.gI().sendThongBao(player, "Sự kiện Vu Lan / Thức ăn Thần hiện đang tạm đóng!");
            return;
        }
        if (player == null || player.inventory == null || item == null || item.template == null) {
            return;
        }
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1 && InventoryService.gI().findItemBag(player, 1805) == null) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                return;
            }
            Item itemUsed = InventoryService.gI().findItemBag(player, item.template.id);
            if (itemUsed == null || itemUsed.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                return;
            }
            int id = itemUsed.template.id;
            if ((id == 1798 || id == 1799 || id == 1800 || id == 1801 || id == 1802) && itemUsed.quantity >= 99) {
                newItem = ItemService.gI().createNewItem((short) 1805);
                if (newItem == null || newItem.template == null) {
                    Service.gI().sendThongBao(player, "Không thể tạo vật phẩm thưởng!");
                    return;
                }
                if (!InventoryService.gI().addItemBag(player, newItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, itemUsed, 99);
                player.point_sukien += 2;
                Manager.isTopSukienChanged = true;
                InventoryService.gI().sendItemBags(player);
            } else {
                Service.gI().sendThongBao(player, "Số lượng vật phẩm không đủ hoặc không đúng loại!");
                return;
            }
        }
        PlayerService.gI().sendInfoHpMpMoney(player);
        Service.gI().sendThongBao(player, "Bạn đã nhận được 1 " + newItem.template.name + " (+2 điểm Đua Top)!");
    }

    private void openCSKB(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        short[] icon = null;
        boolean gotGold = false;
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            short[] temp = {76, 188, 189, 190, 381, 382, 383, 384, 385};
            int[][] gold = {{5000, 20000}};
            byte index = (byte) Util.nextInt(0, temp.length - 1);
            icon = new short[2];
            icon[0] = liveItem.template.iconID;
            if (index <= 3) {
                pl.inventory.gold += Util.nextInt(gold[0][0], gold[0][1]);
                if (pl.inventory.gold > Inventory.LIMIT_GOLD) {
                    pl.inventory.gold = Inventory.LIMIT_GOLD;
                }
                gotGold = true;
                icon[1] = 930;
            } else {
                Item it = ItemService.gI().createNewItem(temp[index]);
                it.itemOptions.add(new ItemOption(73, 0));
                if (!InventoryService.gI().addItemBag(pl, it)) {
                    Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                    return;
                }
                icon[1] = it.template.iconID;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
        }
        if (gotGold) {
            PlayerService.gI().sendInfoHpMpMoney(pl);
        }
        InventoryService.gI().sendItemBags(pl);
        CombineService.gI().sendEffectOpenItem(pl, icon[0], icon[1]);
    }

    private void useItemTime(Player pl, Item item) {
        if (pl == null || pl.inventory == null || pl.itemTime == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            switch (liveItem.template.id) {
                case 379: // máy dò capsule
                    pl.itemTime.lastTimeUseMayDo = System.currentTimeMillis();
                    pl.itemTime.isUseMayDo = true;
                    break;
                case 1635: // co bon la
                    pl.itemTime.lastTimeUseCoBonLa = System.currentTimeMillis();
                    pl.itemTime.isUseCoBonLa = true;
                    break;
                case 1614: // nuoc mia 1
                    if (pl.itemTime.isUseNuocMia2 || pl.itemTime.isUseNuocMia3) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeUseNuocMia1 = System.currentTimeMillis();
                    pl.itemTime.isUseNuocMia1 = true;
                    break;
                case 1615: // nuoc mia 1
                    if (pl.itemTime.isUseNuocMia1 || pl.itemTime.isUseNuocMia3) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeUseNuocMia2 = System.currentTimeMillis();
                    pl.itemTime.isUseNuocMia2 = true;
                    break;
                case 1616: // nuoc mia 1
                    if (pl.itemTime.isUseNuocMia1 || pl.itemTime.isUseNuocMia2) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeUseNuocMia3 = System.currentTimeMillis();
                    pl.itemTime.isUseNuocMia3 = true;
                    break;
                case 381: // cuồng nộ
                    if (pl.itemTime.isUseCuongNo2) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeCuongNo = System.currentTimeMillis();
                    pl.itemTime.isUseCuongNo = true;
                    break;
                case 382: //bổ huyết
                    if (pl.itemTime.isUseBoHuyet2) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeBoHuyet = System.currentTimeMillis();
                    pl.itemTime.isUseBoHuyet = true;
                    break;
                case 383: //bổ khí
                    if (pl.itemTime.isUseBoKhi2) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeBoKhi = System.currentTimeMillis();
                    pl.itemTime.isUseBoKhi = true;
                    break;
                case 384: //giáp xên
                    if (pl.itemTime.isUseGiapXen2) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeGiapXen = System.currentTimeMillis();
                    pl.itemTime.isUseGiapXen = true;
                    break;
                case 385: // ẩn danh
                    pl.itemTime.lastTimeAnDanh = System.currentTimeMillis();
                    pl.itemTime.isUseAnDanh = true;
                    break;
                case 764: // Khau trang
                    pl.itemTime.lastTimeKhauTrang = System.currentTimeMillis();
                    pl.itemTime.isUseKhauTrang = true;
                    break;
                case 1150: // cuồng nộ 2
                    if (pl.itemTime.isUseCuongNo) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeCuongNo2 = System.currentTimeMillis();
                    pl.itemTime.isUseCuongNo2 = true;
                    break;
                case 1151: // bổ khí 2
                    if (pl.itemTime.isUseBoKhi) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeBoKhi2 = System.currentTimeMillis();
                    pl.itemTime.isUseBoKhi2 = true;
                    break;
                case 1152: // bổ huyết 2
                    if (pl.itemTime.isUseBoHuyet) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeBoHuyet2 = System.currentTimeMillis();
                    pl.itemTime.isUseBoHuyet2 = true;
                    break;
                case 1153: // giáp xên 2
                    if (pl.itemTime.isUseGiapXen) {
                        Service.gI().sendThongBao(pl, "Chỉ có thể sự dụng cùng lúc 1 vật phẩm bổ trợ cùng loại");
                        return;
                    }
                    pl.itemTime.lastTimeGiapXen2 = System.currentTimeMillis();
                    pl.itemTime.isUseGiapXen2 = true;
                    break;
                case 1154: // an danh
                    pl.itemTime.lastTimeAnDanh2 = System.currentTimeMillis();
                    pl.itemTime.isUseAnDanh2 = true;
                    break;
                case 638: //Commeson
                    pl.itemTime.lastTimeUseCMS = System.currentTimeMillis();
                    pl.itemTime.isUseCMS = true;
                    break;
                case 1233: //Nồi cơm điện
                    pl.itemTime.lastTimeUseNCD = System.currentTimeMillis();
                    pl.itemTime.isUseNCD = true;
                    break;
                case 579:
                case 1045: // Đuôi khỉ
                    pl.itemTime.lastTimeUseDK = System.currentTimeMillis();
                    pl.itemTime.isUseDK = true;
                    break;
                case 663: //bánh pudding
                case 664: //xúc xíc
                case 665: //kem dâu
                case 666: //mì ly
                case 667: //sushi
                    pl.itemTime.lastTimeEatMeal = System.currentTimeMillis();
                    pl.itemTime.isEatMeal = true;
                    ItemTimeService.gI().removeItemTime(pl, pl.itemTime.iconMeal);
                    pl.itemTime.iconMeal = liveItem.template.iconID;
                    break;
                case 880:
                case 881:
                case 882:
                    pl.itemTime.lastTimeEatMeal2 = System.currentTimeMillis();
                    pl.itemTime.isEatMeal2 = true;
                    ItemTimeService.gI().removeItemTime(pl, pl.itemTime.iconMeal2);
                    pl.itemTime.iconMeal2 = liveItem.template.iconID;
                    break;
                case 1532: //máy dò đồ
                    pl.itemTime.lastTimeUseKhoBauX2 = System.currentTimeMillis();
                    pl.itemTime.isUseKhoBauX2 = true;
                    break;
                case 1628: //máy dò đồ
                    long currentTime = System.currentTimeMillis();
                    if (pl.itemTime.isUseBuaSanta) {
                        pl.itemTime.lastTimeBuaSanta += 1_800_000; // 30p
                    } else {
                        pl.itemTime.lastTimeBuaSanta = currentTime;
                        pl.itemTime.isUseBuaSanta = true;
                    }
                    break;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().point(pl);
        ItemTimeService.gI().sendAllItemTime(pl);
    }

    private void controllerCallRongThan(Player pl, Item item) {
        int tempId = item.template.id;
        if (tempId >= SummonDragon.NGOC_RONG_1_SAO && tempId <= SummonDragon.NGOC_RONG_7_SAO) {
            switch (tempId) {
                case SummonDragon.NGOC_RONG_1_SAO:
                case SummonDragon.NGOC_RONG_2_SAO:
                case SummonDragon.NGOC_RONG_3_SAO:
                    SummonDragon.gI().openMenuSummonShenron(pl, (byte) (tempId - 13));
                    break;
                default:
                    NpcService.gI().createMenuConMeo(pl, ConstNpc.TUTORIAL_SUMMON_DRAGON,
                            -1, "Bạn chỉ có thể gọi rồng từ ngọc 3 sao, 2 sao, 1 sao", "Hướng\ndẫn thêm\n(mới)", "OK");
                    break;
            }
        } else if (tempId >= Shenron_Service.NGOC_RONG_1_SAO && tempId <= Shenron_Service.NGOC_RONG_7_SAO) {
            Shenron_Service.gI().openMenuSummonShenron(pl, 0);
        }
    }

    private void learnSkill(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        Message msg;
        try {
            synchronized (pl.inventory) {
                Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
                if (liveItem == null || liveItem.quantity < 1 || liveItem.template == null) {
                    return;
                }
                if (liveItem.template.gender == pl.gender || liveItem.template.gender == 3) {
                    String[] subName = liveItem.template.name.split("");
                    byte level = Byte.parseByte(subName[subName.length - 1]);
                    Skill curSkill = SkillUtil.getSkillByItemID(pl, liveItem.template.id);
                    if (curSkill == null) {
                        Service.gI().sendThongBao(pl, "Không thể thực hiện");
                        return;
                    }
                    if (curSkill.point == 7) {
                        Service.gI().sendThongBao(pl, "Kỹ năng đã đạt tối đa!");
                    } else {
                        if (curSkill.point == 0) {
                            if (level == 1) {//Hoc skill moi
                                Skill newSkill = SkillUtil.createSkill(SkillUtil.getTempSkillSkillByItemID(liveItem.template.id), level);
                                if (newSkill == null) {
                                    Service.gI().sendThongBao(pl, "Không thể thực hiện");
                                    return;
                                }
                                curSkill = newSkill;
                                SkillUtil.setSkill(pl, curSkill);
                                InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                                msg = Service.gI().messageSubCommand((byte) 23);
                                msg.writer().writeShort(curSkill.skillId);
                                pl.sendMessage(msg);
                                msg.cleanup();
                            } else { // neu chua hoc ma hoc lv cao
                                Skill skillNeed = SkillUtil.createSkill(SkillUtil.getTempSkillSkillByItemID(liveItem.template.id), level);
                                if (skillNeed == null || skillNeed.template == null) {
                                    Service.gI().sendThongBao(pl, "Không thể thực hiện");
                                    return;
                                }
                                Service.gI().sendThongBao(pl, "Vui lòng học " + skillNeed.template.name + " cấp " + skillNeed.point + " trước!");
                            }
                        } else {
                            if (curSkill.point + 1 == level) {
                                Skill newSkill = SkillUtil.createSkill(SkillUtil.getTempSkillSkillByItemID(liveItem.template.id), level);
                                if (newSkill == null) {
                                    Service.gI().sendThongBao(pl, "Không thể thực hiện");
                                    return;
                                }
                                curSkill = newSkill;
                                pl.BoughtSkill.add((int) liveItem.template.id);
                                //System.out.println(curSkill.template.name + " - " + curSkill.point);
                                SkillUtil.setSkill(pl, curSkill);
                                InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                                msg = Service.gI().messageSubCommand((byte) 62);
                                msg.writer().writeShort(curSkill.skillId);
                                pl.sendMessage(msg);
                                msg.cleanup();
                            } else {
                                String curName = curSkill.template != null ? curSkill.template.name : "kỹ năng";
                                Service.gI().sendThongBao(pl, "Vui lòng học " + curName + " cấp " + (curSkill.point + 1) + " trước!");
                            }
                        }
                        InventoryService.gI().sendItemBags(pl);
                    }
                } else {
                    Service.gI().sendThongBao(pl, "Không thể thực hiện");
                }
            }
        } catch (Exception e) {
            Logger.logException(UseItem.class, e);
        }
    }

    private void useTDLT(Player pl, Item item) {
        if (pl.itemTime.isUseTDLT) {
            ItemTimeService.gI().turnOffTDLT(pl, item);
        } else {
            ItemTimeService.gI().turnOnTDLT(pl, item);
        }
    }

    private void usePorata2(Player pl) {
        if (pl.pet == null || pl.fusion.typeFusion == 4) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
        } else {
            if (pl.fusion.typeFusion == ConstPlayer.NON_FUSION) {
                pl.pet.fusion2(true);
            } else {
                pl.pet.unFusion();
            }
        }
    }
    private void usePorata3(Player pl) {
        if (pl.pet == null || pl.fusion.typeFusion == 4) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
        } else {
            if (pl.fusion.typeFusion == ConstPlayer.NON_FUSION) {
                pl.pet.fusion3(true);
            } else {
                pl.pet.unFusion();
            }
        }
    }

    private static final java.util.concurrent.ScheduledExecutorService USEITEM_SCHED =
            java.util.concurrent.Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "UseItem-Delay-Sched");
                t.setDaemon(true);
                return t;
            });

    private void usePorata4(Player pl) {
        if (pl == null) {
            return;
        }
        if (!event.EventManager.isFeatureEnabledFor(event.EventManager.FEATURE_BT4, pl)) {
            Service.gI().sendThongBao(pl, "Tính năng Bông tai Porata cấp 4 đang tạm đóng.");
            return;
        }
        if (pl.pet == null || pl.fusion == null || pl.fusion.typeFusion == ConstPlayer.LUONG_LONG_NHAT_THE) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            return;
        }
        if (pl.fusion.typeFusion == ConstPlayer.NON_FUSION) {
            pl.pet.fusion4(true);
        } else {
            pl.pet.unFusion();
        }
    }

    private void usePorata5(Player pl) {
        if (pl == null) {
            return;
        }
        if (!event.EventManager.isFeatureEnabledFor(event.EventManager.FEATURE_BT5, pl)) {
            Service.gI().sendThongBao(pl, "Tính năng Bông tai Porata cấp 5 đang tạm đóng.");
            return;
        }
        if (pl.pet == null || pl.fusion == null || pl.fusion.typeFusion == ConstPlayer.LUONG_LONG_NHAT_THE) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            return;
        }
        if (pl.fusion.typeFusion == ConstPlayer.NON_FUSION) {
            pl.pet.fusion5(true);
        } else {
            pl.pet.unFusion();
        }
    }

    public void useBinhOxyMaGioi(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            pl.oxyLevel = 100;
            pl.oxyBuffUntil = System.currentTimeMillis() + 300_000L;
            pl.clearMap197DrowningEffects();
            pl.syncMap197OxyHud(true);
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBao(pl, "Đã dùng Bình Oxy Ma Giới — miễn nhiễm mất Oxy trong 5 phút!");
    }

    private void usePorata(Player pl) {
        if (pl.pet == null || pl.fusion.typeFusion == 4) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
        } else {
            if (pl.fusion.typeFusion == ConstPlayer.NON_FUSION) {
                pl.pet.fusion(true);
            } else {
                pl.pet.unFusion();
            }
        }
    }

    private void openCapsuleUI(Player pl) {
        pl.idMark.setTypeChangeMap(ConstMap.CHANGE_CAPSULE);
        ChangeMapService.gI().openChangeMapTab(pl);
    }

    public void choseMapCapsule(Player pl, int index) {
        if (pl == null || pl.mapCapsule == null) {
            if (pl != null) {
                Service.gI().sendThongBao(pl, "Không thể thực hiện");
                Service.gI().hideWaitDialog(pl);
            }
            return;
        }

        if (pl.idNRNM != -1) {
            Service.gI().sendThongBao(pl, "Không thể mang ngọc rồng này lên Phi thuyền");
            Service.gI().hideWaitDialog(pl);
            return;
        }

        int zoneId = -1;
        if (index > pl.mapCapsule.size() - 1 || index < 0) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            Service.gI().hideWaitDialog(pl);
            return;
        }
        Zone zoneChose = pl.mapCapsule.get(index);
        if (zoneChose == null || zoneChose.map == null) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
            Service.gI().hideWaitDialog(pl);
            return;
        }
        //Kiểm tra số lượng người trong khu

        if (zoneChose.getNumOfPlayers() > 25
                || MapService.gI().isMapDoanhTrai(zoneChose.map.mapId)
                || MapService.gI().isMapMaBu(zoneChose.map.mapId)
                || MapService.gI().isMapHuyDiet(zoneChose.map.mapId)) {
            Service.gI().sendThongBao(pl, "Hiện tại không thể vào được khu!");
            return;
        }
        if (index != 0 || zoneChose.map.mapId == 21
                || zoneChose.map.mapId == 22
                || zoneChose.map.mapId == 23) {
            pl.mapBeforeCapsule = pl.zone;
        } else {
            zoneId = pl.mapBeforeCapsule != null ? pl.mapBeforeCapsule.zoneId : -1;
            pl.mapBeforeCapsule = null;
        }
        pl.changeMapVIP = true;
        ChangeMapService.gI().changeMapBySpaceShip(pl, zoneChose.map.mapId, zoneId, -1);
    }

    public void eatPea(Player player) {
        if (player == null || player.inventory == null || player.inventory.itemsBag == null || player.nPoint == null) {
            return;
        }
        if (!Util.canDoWithTime(player.lastTimeEatPea, 1000)) {
            return;
        }
        if (!services.SeasonalPvpService.tryConsumePvpPeaCooldown(player)) {
            return;
        }
        boolean ate = false;
        boolean fedPet = false;
        synchronized (player.inventory) {
            Item pea = null;
            for (Item item : player.inventory.itemsBag) {
                if (item != null && item.isNotNullItem() && item.template != null && item.template.type == 6 && item.quantity >= 1) {
                    pea = item;
                    break;
                }
            }
            if (pea != null) {
                player.lastTimeEatPea = System.currentTimeMillis();
                int hpKiHoiPhuc = 0;
                int lvPea = 1;
                if (pea.template.name != null && pea.template.name.length() > 13) {
                    try {
                        lvPea = Integer.parseInt(pea.template.name.substring(13).trim());
                    } catch (NumberFormatException ignored) {
                        lvPea = 1;
                    }
                }
                if (pea.itemOptions != null) {
                    for (Item.ItemOption io : pea.itemOptions) {
                        if (io == null || io.optionTemplate == null) {
                            continue;
                        }
                        if (io.optionTemplate.id == 2) {
                            hpKiHoiPhuc = io.param * 1000;
                            break;
                        }
                        if (io.optionTemplate.id == 48) {
                            hpKiHoiPhuc = io.param;
                            break;
                        }
                    }
                }
                player.nPoint.setHp((long) player.nPoint.hp + hpKiHoiPhuc);
                player.nPoint.setMp((long) player.nPoint.mp + hpKiHoiPhuc);
                if (player.pet != null && player.pet.nPoint != null && player.zone != null && player.zone.equals(player.pet.zone) && !player.pet.isDie()) {
                    int statima = 100 * lvPea;
                    player.pet.nPoint.stamina += statima;
                    if (player.pet.nPoint.stamina > player.pet.nPoint.maxStamina) {
                        player.pet.nPoint.stamina = player.pet.nPoint.maxStamina;
                    }
                    player.pet.nPoint.setHp((long) player.pet.nPoint.hp + hpKiHoiPhuc);
                    player.pet.nPoint.setMp((long) player.pet.nPoint.mp + hpKiHoiPhuc);
                    fedPet = true;
                }
                InventoryService.gI().subQuantityItemsBag(player, pea, 1);
                ate = true;
            }
        }
        if (ate) {
            PlayerService.gI().sendInfoHpMp(player);
            Service.gI().sendInfoPlayerEatPea(player);
            if (fedPet && player.pet != null) {
                Service.gI().sendInfoPlayerEatPea(player.pet);
                Service.gI().chatJustForMe(player, player.pet, "Cám ơn sư phụ");
            }
            InventoryService.gI().sendItemBags(player);
        }
    }

    private void upSkillPet(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        boolean upgraded = false;
        boolean noPet = false;
        synchronized (pl.inventory) {
            if (pl.pet == null || pl.pet.playerSkill == null) {
                noPet = true;
            } else {
                Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
                if (liveItem == null || liveItem.quantity < 1) {
                    return;
                }
                try {
                    switch (liveItem.template.id) {
                        case 402: //skill 1
                            upgraded = SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 0);
                            break;
                        case 403: //skill 2
                            upgraded = SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 1);
                            break;
                        case 404: //skill 3
                            upgraded = SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 2);
                            break;
                        case 759: //skill 4
                            upgraded = SkillUtil.upSkillPet(pl.pet.playerSkill.skills, 3);
                            break;
                    }
                    if (upgraded) {
                        InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                    }
                } catch (Exception e) {
                    upgraded = false;
                }
            }
        }
        if (noPet) {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
        } else if (upgraded) {
            Service.gI().chatJustForMe(pl, pl.pet, "Cám ơn sư phụ");
            InventoryService.gI().sendItemBags(pl);
        } else {
            Service.gI().sendThongBao(pl, "Không thể thực hiện");
        }
    }

    public void OpenHopThanlinh(Player player, int itemUseiD) {
        if (InventoryService.gI().getCountEmptyBag(player) > 0) {
            Item itemused = InventoryService.gI().findItemBag(player, itemUseiD);

            int[][] itemsByGenderAndType = {
                {555, 556, 562, 563, 561},
                {557, 558, 564, 565, 561},
                {559, 560, 566, 567, 561}
            };

            List<Item> allPreInitializedItems = new ArrayList<>();

            for (int genderIndex = 0; genderIndex < itemsByGenderAndType.length; genderIndex++) {
                short aoId = (short) itemsByGenderAndType[genderIndex][0];
                short quanId = (short) itemsByGenderAndType[genderIndex][1];
                short gangId = (short) itemsByGenderAndType[genderIndex][2];
                short giayId = (short) itemsByGenderAndType[genderIndex][3];
                short nhanId = (short) itemsByGenderAndType[genderIndex][4];

                Item aotl = ItemService.gI().createNewItem(aoId);
                RewardService.gI().initChiSoItem(aotl);
                aotl.itemOptions.add(new ItemOption(30, 1));
                allPreInitializedItems.add(aotl);

                Item wTl = ItemService.gI().createNewItem(quanId);
                RewardService.gI().initChiSoItem(wTl);
                wTl.itemOptions.add(new ItemOption(30, 1));
                allPreInitializedItems.add(wTl);

                Item gTl = ItemService.gI().createNewItem(gangId);
                RewardService.gI().initChiSoItem(gTl);
                gTl.itemOptions.add(new ItemOption(30, 1));
                allPreInitializedItems.add(gTl);

                Item jayTl = ItemService.gI().createNewItem(giayId);
                RewardService.gI().initChiSoItem(jayTl);
                jayTl.itemOptions.add(new ItemOption(30, 1));
                allPreInitializedItems.add(jayTl);

                Item RdTl = ItemService.gI().createNewItem(nhanId);
                RewardService.gI().initChiSoItem(RdTl);
                RdTl.itemOptions.add(new ItemOption(30, 1));
                allPreInitializedItems.add(RdTl);
            }

            Random random = new Random();
            Item chosenItem = allPreInitializedItems.get(random.nextInt(allPreInitializedItems.size()));
            boolean opened = false;
            synchronized (player.inventory) {
                if (InventoryService.gI().getCountEmptyBag(player) <= 0) {
                    Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 1 ô trống hành trang");
                    return;
                }
                Item liveItem = InventoryService.gI().findItemBag(player, itemUseiD);
                if (liveItem == null || liveItem.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                    return;
                }
                if (!InventoryService.gI().addItemBag(player, chosenItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, liveItem, 1);
                opened = true;
            }
            if (opened) {
                InventoryService.gI().sendItemBags(player);
                Service.gI().sendThongBao(player, "Bạn vừa nhận được 1 " + chosenItem.template.name + " Thần linh!");
            }
        } else {
            Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 1 ô trống hành trang");
        }
    }

    public void OpenHopQuaThuong(Player player, int itemUseiD) {
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item itemused = InventoryService.gI().findItemBag(player, itemUseiD);
            if (itemused == null || itemused.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                return;
            }

            int[] itemIds = {1772, 1773};
            int randomIndex = (int) (Math.random() * itemIds.length);
            short randomItemId = (short) itemIds[randomIndex];

            newItem = ItemService.gI().createNewItem(randomItemId);
            RewardService.gI().initChiSoItem(newItem);

            newItem.itemOptions.add(new ItemOption(50, 10));
            newItem.itemOptions.add(new ItemOption(77, 10));
            newItem.itemOptions.add(new ItemOption(103, 10));
            newItem.itemOptions.add(new ItemOption(14, 10));

            if (!Util.isTrue(5, 100)) {
                newItem.itemOptions.add(new ItemOption(93, 7));
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
        }
        player.point_sukien += 2;
        Manager.isTopSukienChanged = true;
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Bạn đã nhận được " + newItem.template.name + " (+2 điểm Đua Top)!");
    }

    public void OpenTrungRongNhi(Player player, int itemUseiD) {
        boolean opened = false;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) > 4) {
                Item itemused = InventoryService.gI().findItemBag(player, itemUseiD);

                if (itemused == null || itemused.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                    return;
                }

                int[] itemIds = {1765, 1766, 1767, 1768, 1769, 1770, 1771};
                int randomIndex = (int) (Math.random() * itemIds.length);
                short randomItemId = (short) itemIds[randomIndex];

                Item newItem = ItemService.gI().createNewItem(randomItemId);
                RewardService.gI().initChiSoItem(newItem);

                int hp = randomInRange(10, 18);
                int ki = randomInRange(5, 10);
                int damage = randomInRange(5, 10);
                int hsd = randomInRange(0, 1);

                newItem.itemOptions.add(new ItemOption(50, hp));
                newItem.itemOptions.add(new ItemOption(5, ki));
                newItem.itemOptions.add(new ItemOption(14, damage));
                newItem.itemOptions.add(new ItemOption(30, hsd));

                int randomOption = (int) (Math.random() * 100);
                newItem.itemOptions.add(new ItemOption(93, randomOption < 0.5 ? 0 : 15));

                if (!InventoryService.gI().addItemBag(player, newItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
                opened = true;
            }
        }
        if (opened) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Bạn đã nhận được vật phẩm ngẫu nhiên!");
        } else {
            Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 5 ô trống trong hành trang.");
        }
    }

    private int randomInRange(int min, int max) {
        return min + (int) (Math.random() * (max - min + 1));
    }

    public void OpenHopQuaVip(Player player, int itemUseiD) {
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item itemused = InventoryService.gI().findItemBag(player, itemUseiD);
            if (itemused == null || itemused.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                return;
            }

            int[] itemIds = {1761, 1731, 1732};
            int randomIndex = (int) (Math.random() * itemIds.length);
            short randomItemId = (short) itemIds[randomIndex];

            newItem = ItemService.gI().createNewItem(randomItemId);
            RewardService.gI().initChiSoItem(newItem);

            newItem.itemOptions.add(new ItemOption(50, 25));
            newItem.itemOptions.add(new ItemOption(77, 25));
            newItem.itemOptions.add(new ItemOption(103, 25));
            newItem.itemOptions.add(new ItemOption(236, 10));

            if (!Util.isTrue(10, 100)) {
                newItem.itemOptions.add(new ItemOption(93, 15));
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
        }
        player.point_sukien += 5;
        Manager.isTopSukienChanged = true;
        InventoryService.gI().sendItemBags(player);
        Service.gI().sendThongBao(player, "Bạn đã nhận được " + newItem.template.name + " (+5 điểm Đua Top)!");
    }

    public void OpenHopQuaGokuDay(Player player, int itemUseiD) {
        boolean opened = false;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) > 1) {
                Item itemused = InventoryService.gI().findItemBag(player, itemUseiD);
                if (itemused == null || itemused.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                    return;
                }

                int[] itemIds = {1588, 1589, 1595, 1587, 1593, 1590};
                int randomIndex = (int) (Math.random() * itemIds.length);
                short randomItemId = (short) itemIds[randomIndex];

                Item newItem = ItemService.gI().createNewItem(randomItemId);
                RewardService.gI().initChiSoItem(newItem);

                newItem.itemOptions.add(new ItemOption(50, 25));   // HP
                newItem.itemOptions.add(new ItemOption(77, 25));   // KI
                newItem.itemOptions.add(new ItemOption(103, 25)); // Sức đánh
                newItem.itemOptions.add(new ItemOption(210, 4));  // May mắn

                int randomOption = (int) (Math.random() * 100);
                if (randomOption >= 0.5) {
                    newItem.itemOptions.add(new ItemOption(93, 3));
                }

                if (!InventoryService.gI().addItemBag(player, newItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
                opened = true;
            }
        }
        if (opened) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Bạn đã nhận được item ngẫu nhiên");
        } else {
            Service.gI().sendThongBao(player, "Yêu cầu có 5 ô trống trong hành trang.");
        }
    }

    public void OpenHopQuaGokuDayVangNgoc(Player player, int itemUseiD) {
        boolean opened = false;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) > 1) {
                Item itemused = InventoryService.gI().findItemBag(player, itemUseiD);
                if (itemused == null || itemused.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                    return;
                }

                int[] itemIds = {1588, 1589, 1595, 1587, 1593, 1590};
                int randomIndex = (int) (Math.random() * itemIds.length);
                short randomItemId = (short) itemIds[randomIndex];

                Item newItem = ItemService.gI().createNewItem(randomItemId);
                RewardService.gI().initChiSoItem(newItem);

                newItem.itemOptions.add(new ItemOption(50, 20));   // HP
                newItem.itemOptions.add(new ItemOption(77, 20));   // KI
                newItem.itemOptions.add(new ItemOption(103, 20)); // Sức đánh
                newItem.itemOptions.add(new ItemOption(210, 2));  // May mắn

                int randomOption = (int) (Math.random() * 100);
                if (randomOption >= 0.5) {
                    newItem.itemOptions.add(new ItemOption(93, 3));
                }

                if (!InventoryService.gI().addItemBag(player, newItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
                opened = true;
            }
        }
        if (opened) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Bạn đã nhận được item ngẫu nhiên");
        } else {
            Service.gI().sendThongBao(player, "Yêu cầu có 5 ô trống trong hành trang.");
        }
    }

    public void OpenHopQuaGokuDayVip(Player player, int itemUseId) {
        Item newItem = null;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) >= 5) {
                Item itemUsed = InventoryService.gI().findItemBag(player, itemUseId);

                if (itemUsed == null || itemUsed.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần sử dụng.");
                    return;
                }

                int[] itemIds = {1588, 1589, 1595, 1587, 1593, 1590};
                int randomIndex = Util.nextInt(0, itemIds.length - 1);
                short randomItemId = (short) itemIds[randomIndex];

                newItem = ItemService.gI().createNewItem(randomItemId);
                RewardService.gI().initChiSoItem(newItem);

                // Thêm các option cố định
                newItem.itemOptions.add(new ItemOption(50, 27));   // HP
                newItem.itemOptions.add(new ItemOption(77, 27));   // KI
                newItem.itemOptions.add(new ItemOption(103, 27));  // Sức đánh
                newItem.itemOptions.add(new ItemOption(210, 4));   // Chỉ số ẩn

                // 10% vĩnh viễn (không gắn option 93), 90% có hạn sử dụng 3 ngày
                if (!Util.isTrue(10, 100)) {
                    newItem.itemOptions.add(new ItemOption(93, 3));
                }

                // Thêm vào túi và cập nhật
                if (!InventoryService.gI().addItemBag(player, newItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, itemUsed, 1);
            }
        }
        if (newItem != null) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Bạn đã nhận được " + newItem.template.name + "!");
        } else {
            Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 5 ô trống trong hành trang.");
        }
    }

    public void OpenHopQuaCadic(Player player, int itemUseiD) {
        boolean opened = false;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) > 1) {
                Item itemused = InventoryService.gI().findItemBag(player, itemUseiD);
                if (itemused == null || itemused.quantity < 1) {
                    Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần dùng!");
                    return;
                }

                int[] itemIds = {1741, 1742, 1743, 1744, 1745, 1746};
                int randomIndex = (int) (Math.random() * itemIds.length);
                short randomItemId = (short) itemIds[randomIndex];

                Item newItem = ItemService.gI().createNewItem(randomItemId);
                RewardService.gI().initChiSoItem(newItem);

                newItem.itemOptions.add(new ItemOption(50, 27));   // HP
                newItem.itemOptions.add(new ItemOption(77, 27));   // KI
                newItem.itemOptions.add(new ItemOption(103, 27)); // Sức đánh
                newItem.itemOptions.add(new ItemOption(210, 4));  // May mắn

                int randomOption = (int) (Math.random() * 100);
                if (randomOption >= 0.5) {
                    newItem.itemOptions.add(new ItemOption(93, 3));
                }

                if (!InventoryService.gI().addItemBag(player, newItem)) {
                    Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                    return;
                }
                InventoryService.gI().subQuantityItemsBag(player, itemused, 1);
                opened = true;
            }
        }
        if (opened) {
            InventoryService.gI().sendItemBags(player);
            Service.gI().sendThongBao(player, "Bạn đã nhận được item ngẫu nhiên");
        } else {
            Service.gI().sendThongBao(player, "Yêu cầu có 5 ô trống trong hành trang.");
        }
    }

    public void OpenHopQuaGGTSUPERDayVip(Player player, int itemUseId) {
        if (player == null || player.inventory == null) {
            return;
        }
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 1 ô trống trong hành trang.");
                return;
            }
            Item itemUsed = InventoryService.gI().findItemBag(player, itemUseId);
            if (itemUsed == null || itemUsed.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần sử dụng.");
                return;
            }

            int[] itemIds = {1874, 1875, 1876, 1877, 1878, 1879, 1880};
            int randomIndex = Util.nextInt(0, itemIds.length - 1);
            short randomItemId = (short) itemIds[randomIndex];

            newItem = ItemService.gI().createNewItem(randomItemId);
            if (newItem == null || newItem.template == null) {
                Service.gI().sendThongBao(player, "Không thể tạo vật phẩm thưởng.");
                return;
            }
            RewardService.gI().initChiSoItem(newItem);

            switch (randomItemId) {
                case 1874:
                    newItem.itemOptions.add(new ItemOption(50, 24));
                    newItem.itemOptions.add(new ItemOption(77, 24));
                    newItem.itemOptions.add(new ItemOption(103, 24));
                    newItem.itemOptions.add(new ItemOption(210, 1));
                    break;
                case 1875:
                    newItem.itemOptions.add(new ItemOption(50, 25));
                    newItem.itemOptions.add(new ItemOption(77, 25));
                    newItem.itemOptions.add(new ItemOption(103, 25));
                    newItem.itemOptions.add(new ItemOption(210, 1));
                    break;
                case 1876:
                    newItem.itemOptions.add(new ItemOption(50, 26));
                    newItem.itemOptions.add(new ItemOption(77, 26));
                    newItem.itemOptions.add(new ItemOption(103, 26));
                    newItem.itemOptions.add(new ItemOption(210, 2));
                    break;
                case 1877:
                    newItem.itemOptions.add(new ItemOption(50, 27));
                    newItem.itemOptions.add(new ItemOption(77, 27));
                    newItem.itemOptions.add(new ItemOption(103, 27));
                    newItem.itemOptions.add(new ItemOption(210, 3));
                    break;
                case 1878:
                    newItem.itemOptions.add(new ItemOption(50, 28));
                    newItem.itemOptions.add(new ItemOption(77, 28));
                    newItem.itemOptions.add(new ItemOption(103, 28));
                    newItem.itemOptions.add(new ItemOption(210, 4));
                    break;
                case 1879:
                    newItem.itemOptions.add(new ItemOption(50, 29));
                    newItem.itemOptions.add(new ItemOption(77, 29));
                    newItem.itemOptions.add(new ItemOption(103, 29));
                    newItem.itemOptions.add(new ItemOption(210, 5));
                    break;
                case 1880:
                    newItem.itemOptions.add(new ItemOption(50, 30));
                    newItem.itemOptions.add(new ItemOption(77, 30));
                    newItem.itemOptions.add(new ItemOption(103, 30));
                    newItem.itemOptions.add(new ItemOption(210, 5));
                    break;
            }

            int randomOption = Util.nextInt(1, 100);
            if (randomOption <= 50) {
                newItem.itemOptions.add(new ItemOption(93, 1));
            } else {
                newItem.itemOptions.add(new ItemOption(93, 30));
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống.");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemUsed, 1);
            InventoryService.gI().sendItemBags(player);
        }
        Service.gI().sendThongBao(player,
                "Bạn đã nhận được " + newItem.template.name + "!");
    }

    public void OpenHopQuaGGTXENODayVip(Player player, int itemUseId) {
        if (player == null || player.inventory == null) {
            return;
        }
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 1 ô trống trong hành trang.");
                return;
            }
            Item itemUsed = InventoryService.gI().findItemBag(player, itemUseId);
            if (itemUsed == null || itemUsed.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần sử dụng.");
                return;
            }

            int[] itemIds = {1881, 1882, 1883, 1884, 1885, 1886, 1887};
            int randomIndex = Util.nextInt(0, itemIds.length - 1);
            short randomItemId = (short) itemIds[randomIndex];

            newItem = ItemService.gI().createNewItem(randomItemId);
            if (newItem == null || newItem.template == null) {
                Service.gI().sendThongBao(player, "Không thể tạo vật phẩm thưởng.");
                return;
            }
            RewardService.gI().initChiSoItem(newItem);

            switch (randomItemId) {
                case 1881:
                    newItem.itemOptions.add(new ItemOption(50, 24));
                    newItem.itemOptions.add(new ItemOption(77, 24));
                    newItem.itemOptions.add(new ItemOption(103, 24));
                    newItem.itemOptions.add(new ItemOption(210, 1));
                    break;
                case 1882:
                    newItem.itemOptions.add(new ItemOption(50, 25));
                    newItem.itemOptions.add(new ItemOption(77, 25));
                    newItem.itemOptions.add(new ItemOption(103, 25));
                    newItem.itemOptions.add(new ItemOption(210, 1));
                    break;
                case 1883:
                    newItem.itemOptions.add(new ItemOption(50, 26));
                    newItem.itemOptions.add(new ItemOption(77, 26));
                    newItem.itemOptions.add(new ItemOption(103, 26));
                    newItem.itemOptions.add(new ItemOption(210, 2));
                    break;
                case 1884:
                    newItem.itemOptions.add(new ItemOption(50, 27));
                    newItem.itemOptions.add(new ItemOption(77, 27));
                    newItem.itemOptions.add(new ItemOption(103, 27));
                    newItem.itemOptions.add(new ItemOption(210, 3));
                    break;
                case 1885:
                    newItem.itemOptions.add(new ItemOption(50, 28));
                    newItem.itemOptions.add(new ItemOption(77, 28));
                    newItem.itemOptions.add(new ItemOption(103, 28));
                    newItem.itemOptions.add(new ItemOption(210, 4));
                    break;
                case 1886:
                    newItem.itemOptions.add(new ItemOption(50, 29));
                    newItem.itemOptions.add(new ItemOption(77, 29));
                    newItem.itemOptions.add(new ItemOption(103, 29));
                    newItem.itemOptions.add(new ItemOption(210, 5));
                    break;
                case 1887:
                    newItem.itemOptions.add(new ItemOption(50, 30));
                    newItem.itemOptions.add(new ItemOption(77, 30));
                    newItem.itemOptions.add(new ItemOption(103, 30));
                    newItem.itemOptions.add(new ItemOption(210, 5));
                    break;
            }

            int randomOption = Util.nextInt(1, 100);
            if (randomOption <= 50) {
                newItem.itemOptions.add(new ItemOption(93, 1));
            } else {
                newItem.itemOptions.add(new ItemOption(93, 30));
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống.");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemUsed, 1);
            InventoryService.gI().sendItemBags(player);
        }
        Service.gI().sendThongBao(player,
                "Bạn đã nhận được " + newItem.template.name + "!");
    }

    public void OpenHopQuaVGTCCDayVip(Player player, int itemUseId) {
        if (player == null || player.inventory == null) {
            return;
        }
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 1 ô trống trong hành trang.");
                return;
            }
            Item itemUsed = InventoryService.gI().findItemBag(player, itemUseId);
            if (itemUsed == null || itemUsed.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần sử dụng.");
                return;
            }

            int[] itemIds = {1889, 1890, 1891, 1892, 1893, 1894};
            int randomIndex = Util.nextInt(0, itemIds.length - 1);
            short randomItemId = (short) itemIds[randomIndex];

            newItem = ItemService.gI().createNewItem(randomItemId);
            if (newItem == null || newItem.template == null) {
                Service.gI().sendThongBao(player, "Không thể tạo vật phẩm thưởng.");
                return;
            }
            RewardService.gI().initChiSoItem(newItem);

            switch (randomItemId) {
                case 1889:
                    newItem.itemOptions.add(new ItemOption(50, 24));
                    newItem.itemOptions.add(new ItemOption(77, 24));
                    newItem.itemOptions.add(new ItemOption(103, 24));
                    newItem.itemOptions.add(new ItemOption(210, 1));
                    break;
                case 1890:
                    newItem.itemOptions.add(new ItemOption(50, 25));
                    newItem.itemOptions.add(new ItemOption(77, 25));
                    newItem.itemOptions.add(new ItemOption(103, 25));
                    newItem.itemOptions.add(new ItemOption(210, 1));
                    break;
                case 1891:
                    newItem.itemOptions.add(new ItemOption(50, 26));
                    newItem.itemOptions.add(new ItemOption(77, 26));
                    newItem.itemOptions.add(new ItemOption(103, 26));
                    newItem.itemOptions.add(new ItemOption(210, 2));
                    break;
                case 1892:
                    newItem.itemOptions.add(new ItemOption(50, 27));
                    newItem.itemOptions.add(new ItemOption(77, 27));
                    newItem.itemOptions.add(new ItemOption(103, 27));
                    newItem.itemOptions.add(new ItemOption(210, 3));
                    break;
                case 1893:
                    newItem.itemOptions.add(new ItemOption(50, 28));
                    newItem.itemOptions.add(new ItemOption(77, 28));
                    newItem.itemOptions.add(new ItemOption(103, 28));
                    newItem.itemOptions.add(new ItemOption(210, 4));
                    break;
                case 1894:
                    newItem.itemOptions.add(new ItemOption(50, 29));
                    newItem.itemOptions.add(new ItemOption(77, 29));
                    newItem.itemOptions.add(new ItemOption(103, 29));
                    newItem.itemOptions.add(new ItemOption(210, 5));
                    break;
            }

            int randomOption = Util.nextInt(1, 100);
            if (randomOption <= 50) {
                newItem.itemOptions.add(new ItemOption(93, 1));
            } else {
                newItem.itemOptions.add(new ItemOption(93, 30));
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống.");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemUsed, 1);
            InventoryService.gI().sendItemBags(player);
        }
        Service.gI().sendThongBao(player,
                "Bạn đã nhận được " + newItem.template.name + "!");
    }

    public void OpenCapsulecaitrangVIP(Player player, int itemUseId) {
        if (player == null || player.inventory == null) {
            return;
        }
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 1 ô trống trong hành trang.");
                return;
            }
            Item itemUsed = InventoryService.gI().findItemBag(player, itemUseId);
            if (itemUsed == null || itemUsed.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần sử dụng.");
                return;
            }

            int[] itemIds = {1858, 1859, 1779, 860, 1309, 1567, 1201, 1684};
            int randomIndex = Util.nextInt(0, itemIds.length - 1);
            short randomItemId = (short) itemIds[randomIndex];

            newItem = ItemService.gI().createNewItem(randomItemId);
            if (newItem == null || newItem.template == null) {
                Service.gI().sendThongBao(player, "Không thể tạo vật phẩm thưởng.");
                return;
            }
            RewardService.gI().initChiSoItem(newItem);

            switch (randomItemId) {
                case 1858:
                    newItem.itemOptions.add(new ItemOption(95, 14));
                    newItem.itemOptions.add(new ItemOption(236, 100));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1859:
                    newItem.itemOptions.add(new ItemOption(50, 24));
                    newItem.itemOptions.add(new ItemOption(77, 23));
                    newItem.itemOptions.add(new ItemOption(103, 29));
                    newItem.itemOptions.add(new ItemOption(117, 21));
                    newItem.itemOptions.add(new ItemOption(14, 7));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1779:
                    newItem.itemOptions.add(new ItemOption(50, 24));
                    newItem.itemOptions.add(new ItemOption(77, 23));
                    newItem.itemOptions.add(new ItemOption(108, 23));
                    newItem.itemOptions.add(new ItemOption(5, 12));
                    newItem.itemOptions.add(new ItemOption(95, 10));
                    newItem.itemOptions.add(new ItemOption(160, 30));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 860:
                    newItem.itemOptions.add(new ItemOption(50, 24));
                    newItem.itemOptions.add(new ItemOption(117, 20));
                    newItem.itemOptions.add(new ItemOption(114, 25));
                    newItem.itemOptions.add(new ItemOption(77, 24));
                    newItem.itemOptions.add(new ItemOption(154, 0));
                    break;
                case 1309:
                    newItem.itemOptions.add(new ItemOption(50, 24));
                    newItem.itemOptions.add(new ItemOption(77, 24));
                    newItem.itemOptions.add(new ItemOption(103, 24));
                    newItem.itemOptions.add(new ItemOption(117, 19));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1567:
                    newItem.itemOptions.add(new ItemOption(50, 23));
                    newItem.itemOptions.add(new ItemOption(77, 20));
                    newItem.itemOptions.add(new ItemOption(103, 20));
                    newItem.itemOptions.add(new ItemOption(5, 20));
                    newItem.itemOptions.add(new ItemOption(27, 5));
                    newItem.itemOptions.add(new ItemOption(117, 17));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1201:
                    newItem.itemOptions.add(new ItemOption(50, 25));
                    newItem.itemOptions.add(new ItemOption(77, 20));
                    newItem.itemOptions.add(new ItemOption(103, 20));
                    newItem.itemOptions.add(new ItemOption(101, 150));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1684:
                    newItem.itemOptions.add(new ItemOption(50, 25));
                    newItem.itemOptions.add(new ItemOption(14, 10));
                    newItem.itemOptions.add(new ItemOption(95, 20));
                    newItem.itemOptions.add(new ItemOption(117, 15));
                    newItem.itemOptions.add(new ItemOption(100, 20));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống.");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemUsed, 1);
            InventoryService.gI().sendItemBags(player);
        }
        Service.gI().sendThongBao(player,
                "Bạn đã nhận được " + newItem.template.name + "!");
        ChatGlobalService.gI().ThongBaoRoiDo(player,
                player.name + " vừa mở được " + newItem.template.name + " vĩnh viễn!");
    }

    public void OpenHopQuaNgoiSaoTinhTu(Player player, int itemUseId) {
        if (player == null || player.inventory == null) {
            return;
        }
        Item newItem;
        short randomItemId;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 1 ô trống trong hành trang.");
                return;
            }
            Item itemUsed = InventoryService.gI().findItemBag(player, itemUseId);
            if (itemUsed == null || itemUsed.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần sử dụng.");
                return;
            }

            if (Util.nextInt(1, 100) <= 10) {
                randomItemId = 1901; // 10% ra viên 1901
            } else {
                int[] itemIds = {1852, 1749, 1751, 1452, 1383, 1381, 1385, 1436, 1453, 1902, 987, 1173};
                randomItemId = (short) itemIds[Util.nextInt(0, itemIds.length - 1)];
            }

            newItem = ItemService.gI().createNewItem(randomItemId);
            if (newItem == null || newItem.template == null) {
                Service.gI().sendThongBao(player, "Không thể tạo vật phẩm thưởng.");
                return;
            }

            if (randomItemId != 1901) {
                RewardService.gI().initChiSoItem(newItem);
            }

            switch (randomItemId) {
                case 1852:
                    newItem.itemOptions.add(new ItemOption(50, 24));
                    newItem.itemOptions.add(new ItemOption(77, 24));
                    newItem.itemOptions.add(new ItemOption(103, 24));
                    newItem.itemOptions.add(new ItemOption(117, 18));
                    newItem.itemOptions.add(new ItemOption(106, 0));
                    newItem.itemOptions.add(new ItemOption(154, 0));
                    if (Util.nextInt(1, 100) <= 99) {
                        newItem.itemOptions.add(new ItemOption(93, Util.nextInt(1, 15)));
                    }
                    break;
                case 1749:
                    newItem.itemOptions.add(new ItemOption(77, 20));
                    newItem.itemOptions.add(new ItemOption(6, Util.nextInt(5000, 30000)));
                    if (Util.nextInt(1, 100) <= 99) {
                        newItem.itemOptions.add(new ItemOption(93, Util.nextInt(1, 15)));
                    }
                    break;
                case 1751:
                    newItem.itemOptions.add(new ItemOption(50, 30));
                    newItem.itemOptions.add(new ItemOption(0, Util.nextInt(5000, 25000)));
                    if (Util.nextInt(1, 100) <= 99) {
                        newItem.itemOptions.add(new ItemOption(93, Util.nextInt(1, 15)));
                    }
                    break;
                case 1452:
                    newItem.itemOptions.add(new ItemOption(103, 40));
                    newItem.itemOptions.add(new ItemOption(7, Util.nextInt(5000, 30000)));
                    if (Util.nextInt(1, 100) <= 99) {
                        newItem.itemOptions.add(new ItemOption(93, Util.nextInt(1, 15)));
                    }
                    break;
                case 1383:
                    newItem.itemOptions.add(new ItemOption(50, 22));
                    newItem.itemOptions.add(new ItemOption(77, 23));
                    newItem.itemOptions.add(new ItemOption(103, 22));
                    newItem.itemOptions.add(new ItemOption(97, 10));
                    newItem.itemOptions.add(new ItemOption(108, 10));
                    newItem.itemOptions.add(new ItemOption(160, 25));
                    if (Util.nextInt(1, 100) <= 70) {
                        newItem.itemOptions.add(new ItemOption(93, Util.nextInt(1, 15)));
                    }
                    break;
                case 1381:
                    newItem.itemOptions.add(new ItemOption(50, 24));
                    newItem.itemOptions.add(new ItemOption(77, 25));
                    newItem.itemOptions.add(new ItemOption(103, 25));
                    newItem.itemOptions.add(new ItemOption(106, 0));
                    newItem.itemOptions.add(new ItemOption(95, 30));
                    if (Util.nextInt(1, 100) <= 95) {
                        newItem.itemOptions.add(new ItemOption(93, Util.nextInt(1, 15)));
                    }
                    break;
                case 1385:
                    newItem.itemOptions.add(new ItemOption(50, 24));
                    newItem.itemOptions.add(new ItemOption(77, 23));
                    newItem.itemOptions.add(new ItemOption(103, 23));
                    newItem.itemOptions.add(new ItemOption(101, 25));
                    if (Util.nextInt(1, 100) <= 70) {
                        newItem.itemOptions.add(new ItemOption(93, Util.nextInt(1, 15)));
                    }
                    break;
                case 1436:
                    newItem.itemOptions.add(new ItemOption(50, Util.nextInt(15, 25)));
                    newItem.itemOptions.add(new ItemOption(77, Util.nextInt(15, 30)));
                    newItem.itemOptions.add(new ItemOption(103, Util.nextInt(15, 30)));
                    newItem.itemOptions.add(new ItemOption(0, Util.nextInt(1000, 10000)));
                    newItem.itemOptions.add(new ItemOption(106, 0));
                    if (Util.nextInt(1, 100) <= 99) {
                        newItem.itemOptions.add(new ItemOption(93, Util.nextInt(1, 15)));
                    }
                    break;
                case 1453:
                case 987:
                case 1902:
                case 1173:
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống.");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemUsed, 1);
            player.point_sukien1 += 2;
            server.Manager.isTopSukien1Changed = true;
            InventoryService.gI().sendItemBags(player);
        }

        Service.gI().sendThongBao(player,
                "Bạn đã nhận được " + newItem.template.name + "!");

        boolean NoHSD = false;
        for (Item.ItemOption opt : newItem.itemOptions) {
            if (opt.optionTemplate != null && (opt.optionTemplate.id == 93 || opt.optionTemplate.id == 30)) {
                NoHSD = true;
                break;
            }
        }
        // Chỉ thông báo toàn server khi không có option 93/30 và không phải capsule tiêu hao 1901
        if (!NoHSD && randomItemId != 1901) {
            ChatGlobalService.gI().ThongBaoRoiDo(player,
                    player.name + " vừa mở được "
                    + newItem.template.name + " vĩnh viễn!");
        }
    }

    public void OpenRuongSPLVIP(Player player, int itemUseId) {
        if (player == null || player.inventory == null) {
            return;
        }
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 1 ô trống trong hành trang.");
                return;
            }
            Item itemUsed = InventoryService.gI().findItemBag(player, itemUseId);
            if (itemUsed == null || itemUsed.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần sử dụng.");
                return;
            }

            int[] itemIds = {1416, 1417, 1418, 1419, 1420, 1421, 1422};
            int randomIndex = Util.nextInt(0, itemIds.length - 1);
            short randomItemId = (short) itemIds[randomIndex];

            newItem = ItemService.gI().createNewItem(randomItemId);
            if (newItem == null || newItem.template == null) {
                Service.gI().sendThongBao(player, "Không thể tạo vật phẩm thưởng.");
                return;
            }
            RewardService.gI().initChiSoItem(newItem);
            switch (randomItemId) {
                case 1416:
                    newItem.itemOptions.add(new ItemOption(95, Util.nextInt(5, 10)));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1417:
                    newItem.itemOptions.add(new ItemOption(96, Util.nextInt(5, 10)));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1418:
                    newItem.itemOptions.add(new ItemOption(97, Util.nextInt(5, 10)));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1419:
                    newItem.itemOptions.add(new ItemOption(98, Util.nextInt(5, 10)));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1420:
                    newItem.itemOptions.add(new ItemOption(99, Util.nextInt(5, 10)));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1421:
                    newItem.itemOptions.add(new ItemOption(100, Util.nextInt(5, 10)));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
                case 1422:
                    newItem.itemOptions.add(new ItemOption(101, Util.nextInt(5, 10)));
                    newItem.itemOptions.add(new ItemOption(30, 0));
                    break;
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống.");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemUsed, 1);
            InventoryService.gI().sendItemBags(player);
        }
        Service.gI().sendThongBao(player,
                "Bạn đã nhận được " + newItem.template.name + "!");
    }

    public void OpenRuongMTS(Player player, int itemUseId) {
        if (player == null || player.inventory == null) {
            return;
        }
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 1 ô trống trong hành trang.");
                return;
            }
            Item itemUsed = InventoryService.gI().findItemBag(player, itemUseId);
            if (itemUsed == null || itemUsed.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần sử dụng.");
                return;
            }

            int[] itemIds = {1066, 1067, 1068, 1069, 1070};
            short randomItemId = (short) itemIds[Util.nextInt(0, itemIds.length - 1)];

            newItem = ItemService.gI().createNewItem(randomItemId);
            if (newItem == null || newItem.template == null) {
                Service.gI().sendThongBao(player, "Không thể tạo vật phẩm thưởng.");
                return;
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống.");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemUsed, 1);
            InventoryService.gI().sendItemBags(player);
        }
        Service.gI().sendThongBao(player,
                "Bạn đã nhận được " + newItem.template.name + "!");
    }

    public void OpenHopThienSu(Player player, int itemUseId) {
        if (player == null || player.inventory == null) {
            return;
        }
        Item newItem;
        synchronized (player.inventory) {
            if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                Service.gI().sendThongBao(player, "Yêu cầu có ít nhất 1 ô trống trong hành trang.");
                return;
            }
            Item itemUsed = InventoryService.gI().findItemBag(player, itemUseId);
            if (itemUsed == null || itemUsed.quantity < 1) {
                Service.gI().sendThongBao(player, "Bạn không có vật phẩm cần sử dụng.");
                return;
            }

            int[] itemIds = {1071, 1072, 1073, 1074, 1075, 1076, 1077, 1078, 1079, 1080, 1081, 1082, 1083, 1084, 1085, 1086};
            short randomItemId = (short) itemIds[Util.nextInt(0, itemIds.length - 1)];

            newItem = ItemService.gI().createNewItem(randomItemId);
            if (newItem == null || newItem.template == null) {
                Service.gI().sendThongBao(player, "Không thể tạo vật phẩm thưởng.");
                return;
            }

            if (!InventoryService.gI().addItemBag(player, newItem)) {
                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống.");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(player, itemUsed, 1);
            InventoryService.gI().sendItemBags(player);
        }
        Service.gI().sendThongBao(player,
                "Bạn đã nhận được " + newItem.template.name + "!");
    }

    private void ItemManhGiay(Player pl, Item item) {
        if (pl.winSTT && !Util.isAfterMidnight(pl.lastTimeWinSTT)) {
            Service.gI().sendThongBao(pl, "Hãy gặp thần mèo Karin để sử dụng");
            return;
        } else if (pl.winSTT && Util.isAfterMidnight(pl.lastTimeWinSTT)) {
            pl.winSTT = false;
            pl.callBossPocolo = false;
            pl.zoneSieuThanhThuy = null;
        }
        NpcService.gI().createMenuConMeo(pl, item.template.id, 564, "Đây chính là dấu hiệu riêng của...\nĐại Ma Vương Pôcôlô\nĐó là một tên quỷ dữ đội lốt người, một kẻ đại gian ác\ncó sức mạnh vô địch và lòng tham không đáy...\nĐối phó với hắn không phải dễ\nCon có chắc chắn muốn tìm hắn không?", "Đồng ý", "Từ chối");
    }

    private void XuongCho(Player pl, Item item) {
        if (pl == null || pl.zone == null || pl.zone.map == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        if (pl.isDie()) {
            return;
        }
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                Service.gI().sendThongBao(pl, "Bạn không có Xương chó!");
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống.");
                return;
            }
        }
        List<Player> bosses = pl.zone.getBosses();
        Boss soihecQuyn = null;
        boolean alreadyFull = false;

        synchronized (bosses) {
            for (Player bossPlayer : bosses) {
                if (bossPlayer != null && bossPlayer.id == BossID.SOI_HEC_QUYN1 && !pl.isDie()) {
                    Boss candidate = (Boss) bossPlayer;
                    if (((SoiHecQuyn) candidate).KiemTraNhatXuong()) {
                        alreadyFull = true;
                        continue;
                    }
                    soihecQuyn = candidate;
                    ((SoiHecQuyn) soihecQuyn).NhatXuong();
                    break;
                }
            }
        }

        if (soihecQuyn == null) {
            Service.gI().sendThongBao(pl, alreadyFull ? "Sói đã no rồi" : "Không tìm thấy Sói hẹc quyn");
            return;
        }

        Item reward;
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                Service.gI().sendThongBao(pl, "Bạn không có Xương chó!");
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống.");
                return;
            }
            if (Util.nextInt(4) < 3) { // 75% cơ hội
                int rand = Util.nextInt(0, 6); // Random từ 0 đến 6
                short idItem = (short) (rand + 441); // Item 441 + rand
                reward = ItemService.gI().createNewItem(idItem);
                if (reward == null || reward.template == null) {
                    Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng.");
                    return;
                }
                reward.itemOptions.add(new Item.ItemOption(95 + rand, (rand == 3 || rand == 4) ? 3 : 5));
            } else {
                short idItem = 459; // Item 459
                reward = ItemService.gI().createNewItem(idItem);
                if (reward == null || reward.template == null) {
                    Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng.");
                    return;
                }
                reward.itemOptions.add(new Item.ItemOption(112, 80));
                reward.itemOptions.add(new Item.ItemOption(93, 90));
                reward.itemOptions.add(new Item.ItemOption(20, Util.nextInt(10000)));
            }
            if (!InventoryService.gI().addItemBag(pl, reward)) {
                Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống.");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            InventoryService.gI().sendItemBags(pl);
        }

        Service.gI().sendThongBao(pl, "Bạn vừa nhận được " + reward.template.name);
        Service.gI().chat(soihecQuyn, "Ê, Cục xương ngon quá");
        BadgesTaskService.updateCountBagesTask(pl, ConstTaskBadges.KE_THAO_TUNG_SOI, 1);

        int x = pl.location.x;
        if (x >= 0 && x < pl.zone.map.mapWidth) {
            int y = pl.zone.map.yPhysicInTop(x, pl.location.y - 24);
            ItemMap itemMap = new ItemMap(pl.zone, 460, 1, x, y, pl.id);
            itemMap.isPickedUp = true;
            itemMap.createTime -= 23000;
            Service.gI().dropItemMap(pl.zone, itemMap);
            final ItemMap itemMapFinal = itemMap;
            final Boss soiFinal = soihecQuyn;
            USEITEM_SCHED.schedule(() -> {
                try {
                    ItemMapService.gI().removeItemMapAndSendClient(itemMapFinal);
                    ((SoiHecQuyn) soiFinal).leaveMapNew();
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }, 5000, java.util.concurrent.TimeUnit.MILLISECONDS);
        }
    }

    public void openHopBanhTrungThuDacBiet(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        Item reward;
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int[] pool = {1697, 1700, 1025, 1188, 1202, Util.nextInt(467, 471), 457, Util.nextInt(1150, 1153)};
            int rewardId = pool[Util.nextInt(0, pool.length - 1)];
            reward = ItemService.gI().createNewItem((short) rewardId);
            if (reward == null || reward.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }
            if (rewardId == 457) {
                reward.quantity = Util.nextInt(2, 5);
            } else if (rewardId >= 1150 && rewardId <= 1153) {
                reward.quantity = Util.nextInt(1, 2);
            } else if (rewardId == 1697 || rewardId == 1700) {
                reward.itemOptions.add(new ItemOption(50, Util.nextInt(18, 26)));
                reward.itemOptions.add(new ItemOption(77, Util.nextInt(18, 26)));
                reward.itemOptions.add(new ItemOption(103, Util.nextInt(18, 26)));
                reward.itemOptions.add(new ItemOption(14, Util.nextInt(5, 10)));
                if (Util.isTrue(85, 100)) {
                    reward.itemOptions.add(new ItemOption(93, Util.nextInt(7, 30)));
                }
            } else {
                reward.itemOptions.add(new ItemOption(50, Util.nextInt(8, 15)));
                reward.itemOptions.add(new ItemOption(77, Util.nextInt(8, 15)));
                reward.itemOptions.add(new ItemOption(103, Util.nextInt(8, 15)));
                if (Util.isTrue(85, 100)) {
                    reward.itemOptions.add(new ItemOption(93, Util.nextInt(7, 15)));
                }
            }
            if (!InventoryService.gI().addItemBag(pl, reward)) {
                Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            pl.point_sukien += 3;
            Manager.isTopSukienChanged = true;
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBao(pl, "Bạn nhận được " + reward.quantity + " " + reward.template.name + " (+3 điểm Đua Top)!");
    }

    public void openCapsuleTrungThu(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        Item reward;
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int[] pool = {890, 891, 1313, 462, Util.nextInt(467, 471), 892, 893, 1304, 457};
            int rewardId = pool[Util.nextInt(0, pool.length - 1)];
            reward = ItemService.gI().createNewItem((short) rewardId);
            if (reward == null || reward.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }
            if (rewardId == 462) {
                reward.quantity = Util.nextInt(3, 5);
            } else if (rewardId == 457) {
                reward.quantity = Util.nextInt(1, 2);
            } else if (rewardId == 890 || rewardId == 891 || rewardId == 1313) {
                reward.quantity = Util.nextInt(1, 3);
            } else if (rewardId >= 467 && rewardId <= 471) {
                reward.itemOptions.add(new ItemOption(50, Util.nextInt(5, 10)));
                reward.itemOptions.add(new ItemOption(77, Util.nextInt(5, 12)));
                reward.itemOptions.add(new ItemOption(103, Util.nextInt(5, 12)));
                reward.itemOptions.add(new ItemOption(93, Util.nextInt(3, 7)));
            }
            if (!InventoryService.gI().addItemBag(pl, reward)) {
                Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            pl.point_sukien += 1;
            Manager.isTopSukienChanged = true;
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBao(pl, "Bạn nhận được " + reward.quantity + " " + reward.template.name + " (+1 điểm Đua Top)!");
    }

    public void openHopQuaBlackFriday(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        Item reward;
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int[] pool = {1746, 1748, 1749, 1456, 1457, 674, 457, Util.nextInt(1150, 1153), Util.nextInt(1066, 1070)};
            int rewardId = pool[Util.nextInt(0, pool.length - 1)];
            reward = ItemService.gI().createNewItem((short) rewardId);
            if (reward == null || reward.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }
            if (rewardId == 457) {
                reward.quantity = Util.nextInt(2, 5);
            } else if (rewardId == 674) {
                reward.quantity = 3;
            } else if (rewardId >= 1066 && rewardId <= 1070) {
                reward.quantity = Util.nextInt(2, 5);
            } else if (rewardId >= 1150 && rewardId <= 1153) {
                reward.quantity = Util.nextInt(1, 3);
            } else if (rewardId == 1746) {
                reward.itemOptions.add(new ItemOption(50, Util.nextInt(22, 30)));
                reward.itemOptions.add(new ItemOption(77, Util.nextInt(22, 30)));
                reward.itemOptions.add(new ItemOption(103, Util.nextInt(22, 30)));
                reward.itemOptions.add(new ItemOption(14, Util.nextInt(5, 12)));
                if (Util.isTrue(90, 100)) {
                    reward.itemOptions.add(new ItemOption(93, Util.nextInt(7, 30)));
                }
            } else {
                reward.itemOptions.add(new ItemOption(50, Util.nextInt(10, 18)));
                reward.itemOptions.add(new ItemOption(77, Util.nextInt(10, 18)));
                reward.itemOptions.add(new ItemOption(103, Util.nextInt(10, 18)));
                if (Util.isTrue(90, 100)) {
                    reward.itemOptions.add(new ItemOption(93, Util.nextInt(7, 15)));
                }
            }
            if (!InventoryService.gI().addItemBag(pl, reward)) {
                Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBao(pl, "Bạn nhận được " + reward.quantity + " " + reward.template.name + "!");
    }

    public void useChauHoaHongXanh(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        Item reward;
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int[] pool = {1101, 1102, 1100, 457, Util.nextInt(381, 384), Util.nextInt(1150, 1153), Util.nextInt(441, 447)};
            int rewardId = pool[Util.nextInt(0, pool.length - 1)];
            reward = ItemService.gI().createNewItem((short) rewardId);
            if (reward == null || reward.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }
            if (rewardId == 1101 || (rewardId >= 381 && rewardId <= 384) || (rewardId >= 441 && rewardId <= 447)) {
                reward.quantity = 2;
                if (rewardId >= 441 && rewardId <= 443) {
                    reward.itemOptions.add(new ItemOption(rewardId - 346, 5));
                } else if (rewardId >= 444 && rewardId <= 445) {
                    reward.itemOptions.add(new ItemOption(rewardId - 346, 3));
                } else if (rewardId >= 446 && rewardId <= 447) {
                    reward.itemOptions.add(new ItemOption(rewardId - 346, 5));
                }
            } else if (rewardId == 457) {
                reward.quantity = Util.nextInt(1, 3);
            } else if (rewardId == 1100) {
                reward.itemOptions.add(new ItemOption(50, Util.nextInt(5, 10)));
                reward.itemOptions.add(new ItemOption(77, Util.nextInt(5, 10)));
                reward.itemOptions.add(new ItemOption(103, Util.nextInt(5, 10)));
                reward.itemOptions.add(new ItemOption(93, Util.nextInt(3, 7)));
            }
            if (!InventoryService.gI().addItemBag(pl, reward)) {
                Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            pl.point_sukien += 2;
            Manager.isTopSukienChanged = true;
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBao(pl, "Bạn đã mở Chậu hoa hồng xanh và nhận được " + reward.quantity + " " + reward.template.name + " (+2 điểm Đua Top)!");
    }

    public void useChauHoaAnThit(Player pl) {
        if (pl == null || pl.zone == null) {
            return;
        }
        int bitten = 0;
        List<Player> playersInZone = new ArrayList<>(pl.zone.players);
        for (Player other : playersInZone) {
            if (other != null && other.isPl() && !other.isDie() && other.id != pl.id && other.nPoint != null) {
                long dmg = Math.max(1L, other.nPoint.hpMax / 20L);
                if (other.nPoint.hp > 1) {
                    long actualDmg = Math.min(dmg, other.nPoint.hp - 1);
                    other.nPoint.subHP(actualDmg);
                    PlayerService.gI().sendInfoHp(other);
                    Service.gI().sendThongBao(other, "Bạn bị Chậu hoa ăn thịt của " + pl.name + " cắn mất 5% HP!");
                    bitten++;
                }
            }
        }
        Service.gI().sendThongBao(pl, bitten > 0
                ? "Chậu hoa ăn thịt đã cắn " + bitten + " người xung quanh!"
                : "Bạn đã trang bị Chậu hoa ăn thịt!");
    }

    public void NoelItemBox(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(pl) > 0) {
                int spl = Util.nextInt(441, 445);
                int dnc = Util.nextInt(381, 384);
                int nr = Util.nextInt(17, 20);
                int nrBang = Util.nextInt(925, 931);
                int mts = Util.nextInt(1066, 1070);

                if (Util.isTrue(5, 90)) {
                    int ruby = Util.nextInt(10, 20);
                    pl.inventory.gem = (int) Math.min((long) Integer.MAX_VALUE, (long) pl.inventory.gem + ruby);
                    PlayerService.gI().sendInfoHpMpMoney(pl);
                    InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                    InventoryService.gI().sendItemBags(pl);
                    pl.point_sukien += 2;
                    Manager.isTopSukienChanged = true;
                    Service.gI().sendThongBao(pl, "Bạn nhận được " + ruby + " Ngọc (+2 điểm Đua Top)!");
                } else {
                    int[] temp = {spl, dnc, nr, nrBang, mts, 533, 380};
                    byte index = (byte) Util.nextInt(0, temp.length - 1);
                    Item it = ItemService.gI().createNewItem((short) temp[index]);
                    /*
                    # Item Vặt
                     */
                    if (temp[index] >= 441 && temp[index] <= 443) {// sao pha le
                        it.itemOptions.add(new ItemOption(temp[index] - 346, 5));
                        it.quantity = Util.nextInt(1, 5);
                    } else if (temp[index] >= 444 && temp[index] <= 445) {
                        it.itemOptions.add(new ItemOption(temp[index] - 346, 3));
                        it.quantity = Util.nextInt(1, 5);
                    } else if (temp[index] >= 381 && temp[index] <= 384) { // da nang cap
                        it.quantity = Util.nextInt(1, 5);
                    } else if (temp[index] >= 1066 && temp[index] <= 1070) { // manh thien su
                        it.quantity = Util.nextInt(1, 5);
                    } else {
                        it.itemOptions.add(new ItemOption(73, 0));
                    }
                    if (!InventoryService.gI().addItemBag(pl, it)) {
                        Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                        return;
                    }
                    InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                    InventoryService.gI().sendItemBags(pl);
                    pl.point_sukien += 2;
                    Manager.isTopSukienChanged = true;
                    Service.gI().sendThongBao(pl, "Bạn nhận được " + it.quantity + " " + it.template.name + " (+2 điểm Đua Top)!");
                }
            } else {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
            }
        }
    }

    public void openTuiNgocRongBang(Player pl, Item item) {
        if (pl == null || pl.inventory == null || pl.inventory.itemsBag == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(pl) < 7) {
                Service.gI().sendThongBao(pl, "Hành trang cần ít nhất 7 ô trống để mở Túi Ngọc Rồng Băng!");
                return;
            }
            List<Item> bagSnap = InventoryService.gI().copyItemsBag(pl);
            boolean allAdded = true;
            for (int id = 925; id <= 931; id++) {
                Item nr = ItemService.gI().createNewItem((short) id, 1);
                if (nr == null || nr.template == null || !InventoryService.gI().addItemBag(pl, nr)) {
                    allAdded = false;
                    break;
                }
            }
            if (!allAdded) {
                pl.inventory.itemsBag = bagSnap;
                Service.gI().sendThongBao(pl, "Hành trang không đủ chỗ trống để nhận trọn bộ 7 viên Ngọc Rồng Băng!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            InventoryService.gI().sendItemBags(pl);
            Service.gI().sendThongBao(pl, "Bạn đã mở Túi Ngọc Rồng Băng và nhận trọn bộ 7 viên (1 sao - 7 sao)!");
        }
    }

    public void useKeoGiangSinh(Player pl, Item item) {
        if (pl == null || pl.inventory == null || pl.nPoint == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            int gem = Util.nextInt(1, 5);
            pl.inventory.gem = (int) Math.min((long) Integer.MAX_VALUE, (long) pl.inventory.gem + gem);
            pl.nPoint.setHp(pl.nPoint.hpMax);
            pl.nPoint.setMp(pl.nPoint.mpMax);
            pl.point_sukien += 1;
            Manager.isTopSukienChanged = true;
            PlayerService.gI().sendInfoHpMpMoney(pl);
            InventoryService.gI().sendItemBags(pl);
            Service.gI().sendThongBao(pl, "Ăn Kẹo Giáng Sinh: hồi đầy HP/KI, +" + gem + " ngọc (+1 điểm Đua Top)!");
        }
    }

    public void openEventRewardBox(Player pl, Item item, String mode) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        Item reward;
        int pts;
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) < 1) {
                Service.gI().sendThongBao(pl, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            boolean isVip = mode.endsWith("_VIP");
            int[] pool;
            switch (mode) {
                case "TET_NORMAL":
                    pool = new int[]{457, 381, 382, 383, 384, 734, 920, 1575};
                    pts = 2;
                    break;
                case "TET_VIP":
                    pool = new int[]{457, 674, 1150, 1151, 1152, 1153, 849, 733};
                    pts = 5;
                    break;
                case "HW_NORMAL":
                    pool = new int[]{457, 381, 382, 383, 384, 585, 704, 705};
                    pts = 2;
                    break;
                case "HW_VIP":
                    pool = new int[]{457, 674, 1150, 1151, 1152, 1153, 743, 1746};
                    pts = 5;
                    break;
                case "VAL_NORMAL":
                    pool = new int[]{457, 381, 382, 383, 384, 441, 442, 443};
                    pts = 3;
                    break;
                default: // VAL_VIP
                    pool = new int[]{457, 674, 1150, 1151, 1152, 1153, 1456, 1025};
                    pts = 6;
                    break;
            }
            int rid = pool[Util.nextInt(0, pool.length - 1)];
            reward = ItemService.gI().createNewItem((short) rid);
            if (reward == null || reward.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng!");
                return;
            }
            if (rid == 457) {
                reward.quantity = isVip ? Util.nextInt(2, 5) : Util.nextInt(1, 2);
            } else if (rid == 674) {
                reward.quantity = isVip ? 3 : 1;
            } else if (rid >= 381 && rid <= 384) {
                reward.quantity = Util.nextInt(1, 3);
            } else if (rid >= 1150 && rid <= 1153) {
                reward.quantity = Util.nextInt(1, 2);
            } else if (rid >= 441 && rid <= 443) {
                reward.itemOptions.add(new ItemOption(rid - 346, 5));
                reward.quantity = Util.nextInt(1, 2);
            } else if (rid == 734 || rid == 920 || rid == 849 || rid == 733 || rid == 743 || rid == 1746 || rid == 1456 || rid == 1025) {
                int stat = isVip ? Util.nextInt(18, 28) : Util.nextInt(10, 16);
                reward.itemOptions.add(new ItemOption(50, stat));
                reward.itemOptions.add(new ItemOption(77, stat));
                reward.itemOptions.add(new ItemOption(103, stat));
                if (!Util.isTrue(isVip ? 10 : 5, 100)) {
                    reward.itemOptions.add(new ItemOption(93, Util.nextInt(7, 30)));
                }
            }
            if (!InventoryService.gI().addItemBag(pl, reward)) {
                Service.gI().sendThongBao(pl, "Hành trang cần ít nhất 1 ô trống!");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            pl.point_sukien += pts;
            Manager.isTopSukienChanged = true;
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBao(pl, "Bạn nhận được " + reward.quantity + " " + reward.template.name + " (+" + pts + " điểm Đua Top)!");
    }

    public void HopQuaChinhChu(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int tst = Util.nextInt(637, 642);
            int itc1 = Util.nextInt(1150, 1154);

            int[] temp = {tst, itc1};
            byte index = (byte) Util.nextInt(0, temp.length - 1);
            short[] icon = new short[2];
            icon[0] = liveItem.template.iconID;
            Item it = ItemService.gI().createNewItem((short) temp[index]);
            if (it == null || it.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }

            /*
               # Item Cải Trang
             */
            if (temp[index] == 1503 || temp[index] == 1504) { //oy tiu nun
                it.itemOptions.add(new ItemOption(50, Util.nextInt(19, 25)));
                it.itemOptions.add(new ItemOption(77, Util.nextInt(18, 25)));
                it.itemOptions.add(new ItemOption(103, Util.nextInt(17, 25)));
                it.itemOptions.add(new ItemOption(47, Util.nextInt(13, 12)));
                it.itemOptions.add(new ItemOption(106, 0));
                it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 7)));

            } else if (temp[index] == 681) { // tuan loc
                it.itemOptions.add(new ItemOption(50, Util.nextInt(19, 25)));
                it.itemOptions.add(new ItemOption(77, Util.nextInt(18, 25)));
                it.itemOptions.add(new ItemOption(103, Util.nextInt(17, 25)));
                it.itemOptions.add(new ItemOption(47, Util.nextInt(13, 12)));
                it.itemOptions.add(new ItemOption(106, 0));
                it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 7)));
            }
            if (!InventoryService.gI().addItemBag(pl, it)) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            icon[1] = it.template.iconID;
            InventoryService.gI().sendItemBags(pl);
        }
    }

    public void HopQuaNheNhang(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int tst = Util.nextInt(381, 385);
            int itc1 = Util.nextInt(628, 636);

            int[] temp = {tst, itc1};
            byte index = (byte) Util.nextInt(0, temp.length - 1);
            short[] icon = new short[2];
            icon[0] = liveItem.template.iconID;
            Item it = ItemService.gI().createNewItem((short) temp[index]);
            if (it == null || it.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }

            /*
               # Item Cải Trang
             */
            if (temp[index] == 1503 || temp[index] == 1504) { //oy tiu nun
                it.itemOptions.add(new ItemOption(50, Util.nextInt(19, 25)));
                it.itemOptions.add(new ItemOption(77, Util.nextInt(18, 25)));
                it.itemOptions.add(new ItemOption(103, Util.nextInt(17, 25)));
                it.itemOptions.add(new ItemOption(47, Util.nextInt(13, 12)));
                it.itemOptions.add(new ItemOption(106, 0));
                it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 7)));

            } else if (temp[index] == 681) { // tuan loc
                it.itemOptions.add(new ItemOption(50, Util.nextInt(19, 25)));
                it.itemOptions.add(new ItemOption(77, Util.nextInt(18, 25)));
                it.itemOptions.add(new ItemOption(103, Util.nextInt(17, 25)));
                it.itemOptions.add(new ItemOption(47, Util.nextInt(13, 12)));
                it.itemOptions.add(new ItemOption(106, 0));
                it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 7)));
            }
            if (!InventoryService.gI().addItemBag(pl, it)) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
            icon[1] = it.template.iconID;
            InventoryService.gI().sendItemBags(pl);
        }
    }

    public void BlackGokuItemBoxEventNoel(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int hanhtinh = pl.gender;
            int[] caitrangdietquy = {1087, 1088, 1089, 1090, 1091}; // cải trang diệt wỹ

            int itemBlackGoku = Util.nextInt(0, 3) == 0 ? 746
                    : // 1/3%
                    Util.nextInt(0, 3) == 1 ? (hanhtinh == 0 ? 1155 : hanhtinh == 1 ? 1157 : 1156)
                    : // Cải trang Noel
                    Util.nextInt(0, 3) == 2 ? (hanhtinh == 0 ? 1018 : hanhtinh == 1 ? 1019 : 1020)
                    : // Cải trang Broly
                    caitrangdietquy[Util.nextInt(0, caitrangdietquy.length - 1)]; // Cải Trang Diệt Wỹ

            Item it = ItemService.gI().createNewItem((short) itemBlackGoku);
            if (it == null || it.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }
            if (itemBlackGoku == 746) { // Xe trượt tuyết
                if (Util.isTrue(1, 100)) { // 1% ra HSD vĩnh viễn
                    it.itemOptions.add(new ItemOption(73, 0)); // Option 73 với giá trị 0: HSD vĩnh viễn
                } else {
                    it.itemOptions.add(new ItemOption(93, Util.nextInt(7, 30))); // 99% ra HSD 7-30 ngày
                }
            } else if (itemBlackGoku == 1155 || itemBlackGoku == 1156 || itemBlackGoku == 1157
                    || itemBlackGoku == 1018 || itemBlackGoku == 1019 || itemBlackGoku == 1020) { // Cải trang Noel hoặc Broly
                it.itemOptions.add(new ItemOption(50, 23));
                it.itemOptions.add(new ItemOption(77, 23));
                it.itemOptions.add(new ItemOption(103, 23));
                if (Util.isTrue(95, 100)) {
                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 3))); // 90% ra option 93
                } else {
                    it.itemOptions.add(new ItemOption(73, 0)); // 10% ra option 73
                }
            } else if (itemBlackGoku >= 1087 && itemBlackGoku <= 1191) { // Diệt Quỷ
                it.itemOptions.add(new ItemOption(50, 22));
                it.itemOptions.add(new ItemOption(77, 21));
                it.itemOptions.add(new ItemOption(103, 21));
                if (Util.isTrue(95, 100)) {
                    it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 3))); // 90% ra HSD (1-3 ngày)
                } else {
                    it.itemOptions.add(new ItemOption(73, 0)); // 5% không ra HSD
                }
            }

            if (!InventoryService.gI().addItemBag(pl, it)) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1); // Trừ 1 Item Box
            InventoryService.gI().sendItemBags(pl); // send
        }
    }

    public void C5(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int[] itemList = {1087, 1088, 1089, 1090, 1091};

            int itemBlackGoku = itemList[Util.nextInt(0, itemList.length - 1)];
            Item it = ItemService.gI().createNewItem((short) itemBlackGoku);
            if (it == null || it.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }
            it.itemOptions.add(new ItemOption(50, Util.nextInt(1, 16))); //
            it.itemOptions.add(new ItemOption(77, Util.nextInt(1, 17))); // 
            it.itemOptions.add(new ItemOption(103, Util.nextInt(1, 15))); // 
            it.itemOptions.add(new ItemOption(95, Util.nextInt(1, 5))); //
            it.itemOptions.add(new ItemOption(96, Util.nextInt(1, 5))); // 

            int[] options = {94, 97, 108};
            int randomOption = options[Util.nextInt(0, options.length - 1)];
            it.itemOptions.add(new ItemOption(randomOption, Util.nextInt(3, 5)));
            if (Util.isTrue(98, 100)) {
                it.itemOptions.add(new ItemOption(93, 5));
            }
            if (!InventoryService.gI().addItemBag(pl, it)) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1); // Trừ 1 Item Box
            InventoryService.gI().sendItemBags(pl); // Gửi cập nhật túi đồ
        }
    }

    public void C7(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int[] itemList = {1087, 1088, 1089, 1090, 1091};

            int itemBlackGoku = itemList[Util.nextInt(0, itemList.length - 1)];
            Item it = ItemService.gI().createNewItem((short) itemBlackGoku);
            if (it == null || it.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }
            it.itemOptions.add(new ItemOption(50, Util.nextInt(1, 16))); //
            it.itemOptions.add(new ItemOption(77, Util.nextInt(1, 17))); // 
            it.itemOptions.add(new ItemOption(103, Util.nextInt(1, 15))); // 
            it.itemOptions.add(new ItemOption(95, Util.nextInt(1, 5))); //
            it.itemOptions.add(new ItemOption(96, Util.nextInt(1, 5))); // 

            int[] options = {94, 97, 108};
            int randomOption = options[Util.nextInt(0, options.length - 1)];
            it.itemOptions.add(new ItemOption(randomOption, Util.nextInt(3, 5)));
            if (Util.isTrue(100, 100)) {
                it.itemOptions.add(new ItemOption(93, 7));
            }
            if (!InventoryService.gI().addItemBag(pl, it)) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1); // Trừ 1 Item Box
            InventoryService.gI().sendItemBags(pl); // Gửi cập nhật túi đồ
        }
    }

    public void ChuLunBox(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            // Mảng vật phẩm không giới hạn hành tinh
            int[] itemList = {1158, 1159, 1160, 1161, 1162, 1163, 1164};

            // Chọn ngẫu nhiên một vật phẩm từ danh sách itemList
            int itemBlackGoku = itemList[Util.nextInt(0, itemList.length - 1)];

            // Tạo vật phẩm mới
            Item it = ItemService.gI().createNewItem((short) itemBlackGoku);
            if (it == null || it.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }

            // Thêm các item options cố định
            it.itemOptions.add(new ItemOption(50, 11)); // Option 50 = 11
            it.itemOptions.add(new ItemOption(77, 13)); // Option 77 = 13
            it.itemOptions.add(new ItemOption(103, 13)); // Option 103 = 13        

            int[] options = {94, 97, 108}; // Mảng chứa các option
            int randomOption = options[Util.nextInt(0, options.length - 1)]; // Chọn ngẫu nhiên một option từ mảng
            it.itemOptions.add(new ItemOption(randomOption, Util.nextInt(3, 5))); // Thêm option ngẫu nhiên
            if (Util.isTrue(98, 100)) {
                it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 3))); // 90% ra HSD (1-3 ngày)
            } else {
                it.itemOptions.add(new ItemOption(73, 0)); // 5% không ra HSD
            }
            if (!InventoryService.gI().addItemBag(pl, it)) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1); // Trừ 1 Item Box
            InventoryService.gI().sendItemBags(pl); // Gửi cập nhật túi đồ
        }
    }

    public void NonNoelDo(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            int hanhtinh = pl.gender;

            // Chỉ giữ lại cải trang Noel
            int itemBlackGoku = (hanhtinh == 0 ? 387 : hanhtinh == 1 ? 390 : 393);

            // Tạo vật phẩm
            Item it = ItemService.gI().createNewItem((short) itemBlackGoku);
            if (it == null || it.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }
            it.itemOptions.add(new ItemOption(50, Util.nextInt(10, 20)));
            it.itemOptions.add(new ItemOption(80, Util.nextInt(30, 50)));
            it.itemOptions.add(new ItemOption(103, Util.nextInt(10, 20)));
            it.itemOptions.add(new ItemOption(106, 1));

            // 95% ra HSD 1-3 ngày, 5% ra vĩnh viễn
            if (Util.isTrue(95, 100)) {
                it.itemOptions.add(new ItemOption(93, Util.nextInt(1, 3))); // 95% ra option 93
            } else {
                it.itemOptions.add(new ItemOption(73, 0)); // 5% ra option 73
            }
            if (!InventoryService.gI().addItemBag(pl, it)) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1); // Trừ 1 Item Box
            InventoryService.gI().sendItemBags(pl); // send
        }
    }

    private void CapsuleKichHoat(Player pl, Item item) {
        NpcService.gI().createMenuConMeo(pl, item.template.id, -1, "Hãy chọn một món quà", "Áo", "Quần", "Găng", "Giày", "Rada");
    }

    private void MapRiengTu(Player pl, Item item) {
        ChangeMapService.gI().changeMapBySpaceShip(pl, 164, -1, 870);
    }

    private void VeTangNgoc(Player pl, Item item) {
        NpcService.gI().createMenuConMeo(pl, 900, -1, "Nhập tên người chơi mà bạn muốn tặng ngọc", "Tặng", "Từ chối");
    }

    public void LoaTheGioi(Player pl, Item item) {
        NpcService.gI().createMenuConMeo(pl, 901, -1, "Nhập Nội Dung Muốn Chát", "Ok", "Từ chối");
    }

    public void TuiVang(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            if (InventoryService.gI().getCountEmptyBag(pl) > 0) {
                int itemBlackGoku = 190;
                Item it = ItemService.gI().createNewItem((short) itemBlackGoku);
                int randomValue = Util.nextInt(3, 333);
                it.itemOptions.add(new ItemOption(1, randomValue));
                if (!InventoryService.gI().addItemBag(pl, it)) {
                    Service.gI().sendThongBao(pl, "Hành trang đã đầy");
                    return;
                }
                pl.inventory.gold = Math.min(Inventory.LIMIT_GOLD, pl.inventory.gold + Util.nextInt(100000, 10000000));
                InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                InventoryService.gI().sendItemBags(pl);
                Service.gI().sendMoney(pl);
                Service.gI().sendThongBao(pl, "Happy");
            } else {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
            }
        }
    }

    private void ItemSieuThanThuy(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        long tnsm = 5_000_000;
        int n = 0;
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            switch (liveItem.template.id) {
                case 727:
                    n = 2;
                    break;
                case 728:
                    n = 10;
                    break;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
        }
        InventoryService.gI().sendItemBags(pl);
        if (Util.isTrue(90, 100)) {
            Service.gI().sendThongBao(pl, "Bạn đã bị chết vì độc của thuốc tăng lực siêu thần thủy.");
            pl.setDie();
        } else {
            for (int i = 0; i < n; i++) {
                Service.gI().addSMTN(pl, (byte) 2, tnsm, true);
            }
        }
    }

    public void UseCard(Player pl, Item item) {
        if (pl == null || pl.inventory == null || pl.Cards == null || item == null || item.template == null) {
            return;
        }
        RadarCard radarTemplate = RadarService.gI().RADAR_TEMPLATE.stream().filter(c -> c.Id == item.template.id).findFirst().orElse(null);
        if (radarTemplate == null) {
            return;
        }
        boolean consumed = false;
        boolean leveledUp = false;
        short notifyCardId = 0;
        byte notifyAmount = 0;
        byte notifyMaxAmount = 0;
        byte notifyLevel = 0;
        String error = null;
        synchronized (pl.inventory) {
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            if (radarTemplate.Require != -1) {
                RadarCard radarRequireTemplate = RadarService.gI().RADAR_TEMPLATE.stream().filter(r -> r.Id == radarTemplate.Require).findFirst().orElse(null);
                if (radarRequireTemplate == null) {
                    return;
                }
                Card cardRequire = pl.Cards.stream().filter(r -> r.Id == radarRequireTemplate.Id).findFirst().orElse(null);
                if (cardRequire == null || cardRequire.Level < radarTemplate.RequireLevel) {
                    error = "Bạn cần sưu tầm " + radarRequireTemplate.Name + " ở cấp độ " + radarTemplate.RequireLevel + " mới có thể sử dụng thẻ này";
                }
            }
            if (error == null) {
                Card card = pl.Cards.stream().filter(r -> r.Id == liveItem.template.id).findFirst().orElse(null);
                if (card == null) {
                    Card newCard = new Card(liveItem.template.id, (byte) 1, radarTemplate.Max, (byte) -1, radarTemplate.Options);
                    pl.Cards.add(newCard);
                    notifyCardId = newCard.Id;
                    notifyAmount = newCard.Amount;
                    notifyMaxAmount = newCard.MaxAmount;
                    notifyLevel = newCard.Level;
                    InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                    consumed = true;
                } else if (card.Level >= 2) {
                    error = "Thẻ này đã đạt cấp tối đa";
                } else {
                    card.Amount++;
                    if (card.Amount >= card.MaxAmount) {
                        card.Amount = 0;
                        if (card.Level == -1) {
                            card.Level = 1;
                        } else {
                            card.Level++;
                        }
                        leveledUp = true;
                    }
                    notifyCardId = card.Id;
                    notifyAmount = card.Amount;
                    notifyMaxAmount = card.MaxAmount;
                    notifyLevel = card.Level;
                    InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1);
                    consumed = true;
                }
            }
        }
        if (error != null) {
            Service.gI().sendThongBao(pl, error);
            return;
        }
        if (consumed) {
            if (leveledUp) {
                Service.gI().point(pl);
                try {
                    if (services.CodexService.gI().isEnabled()) {
                        services.CodexService.gI().onRadarCardUpdated(pl, notifyCardId, notifyLevel);
                    }
                } catch (Exception ignored) {
                }
            }
            RadarService.gI().RadarSetAmount(pl, notifyCardId, notifyAmount, notifyMaxAmount);
            RadarService.gI().RadarSetLevel(pl, notifyCardId, notifyLevel);
            InventoryService.gI().sendItemBags(pl);
        }
    }

    private void RuongNgocRong(Player pl, Item item) {
        if (pl == null || pl.inventory == null || item == null || item.template == null) {
            return;
        }
        Item it;
        synchronized (pl.inventory) {
            if (InventoryService.gI().getCountEmptyBag(pl) <= 0) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            Item liveItem = InventoryService.gI().findItemBag(pl, item.template.id);
            if (liveItem == null || liveItem.quantity < 1) {
                return;
            }
            // Kiểm tra nếu người chơi có item 1561 (chìa khóa)
            Item item1561 = InventoryService.gI().findItem(pl.inventory.itemsBag, 1561);
            if (item1561 == null || item1561.quantity < 1) {
                Service.gI().sendThongBao(pl, "Bạn không có chìa khoá vàng");
                return;
            }

            // Số ngẫu nhiên từ 0 đến 100 để quyết định tỷ lệ
            int random = Util.nextInt(0, 100);
            int itemBlackGoku;

            // 85% xuất hiện item 20, 19, 18, 17
            if (random < 85) {
                int[] itemList = {20, 19, 18, 17};  // Các item có tỉ lệ xuất hiện 85%
                itemBlackGoku = itemList[Util.nextInt(0, itemList.length - 1)];
            } // 10% xuất hiện item 16
            else if (random < 95) {
                itemBlackGoku = 16;  // Item 16 có tỉ lệ 10%
            } // 5% xuất hiện item 14 hoặc 15
            else {
                itemBlackGoku = Util.nextInt(14, 15);  // Item 14 hoặc 15 có tỉ lệ 5%
            }

            // Tạo vật phẩm mới từ ID đã chọn
            it = ItemService.gI().createNewItem((short) itemBlackGoku);
            if (it == null || it.template == null) {
                Service.gI().sendThongBao(pl, "Không thể tạo vật phẩm thưởng");
                return;
            }
            if (!InventoryService.gI().addItemBag(pl, it)) {
                Service.gI().sendThongBao(pl, "Hàng trang đã đầy");
                return;
            }
            InventoryService.gI().subQuantityItemsBag(pl, liveItem, 1); // Trừ 1 Item Box
            InventoryService.gI().subQuantityItemsBag(pl, item1561, 1); // Trừ 1 chìa khoá vàng
            InventoryService.gI().sendItemBags(pl); // Gửi cập nhật túi đồ
        }
        Service.gI().sendThongBao(pl, "Bạn vừa nhận được " + it.template.name);
    }

    public void useDanhHieuItem(Player pl, Item item) {
        useDanhHieuItem(pl, item, false, 3650);
    }

    public void useDanhHieuItem(Player pl, Item item, boolean fromBox) {
        useDanhHieuItem(pl, item, fromBox, 3650);
    }

    public void useDanhHieuItem(Player pl, Item item, boolean fromBox, int defaultDays) {
        if (pl == null || item == null || item.template == null) {
            return;
        }
        player_badges.BagesTemplate tpl = player_badges.BagesTemplate.fineBadgesbyIdItem(item.template.id);
        if (tpl == null && item.template.part > 0 && Manager.BAGES_TEMPLATES != null) {
            for (player_badges.BagesTemplate bt : Manager.BAGES_TEMPLATES) {
                if (bt != null && bt.idEffect == item.template.part) {
                    tpl = bt;
                    break;
                }
            }
        }
        if (tpl == null) {
            Service.gI().sendThongBao(pl, "Danh hiệu không hợp lệ");
            return;
        }
        int days = defaultDays > 0 ? defaultDays : 3650; // Vĩnh viễn (~10 năm) nếu không có option hạn ngày #93
        if (item.itemOptions != null) {
            for (ItemOption io : item.itemOptions) {
                if (io != null && io.optionTemplate != null && io.optionTemplate.id == 93 && io.param > 0) {
                    days = io.param;
                    break;
                }
            }
        }
        long addMs = (long) days * 86_400_000L;
        long now = System.currentTimeMillis();
        if (pl.dataBadges == null) {
            synchronized (pl) {
                if (pl.dataBadges == null) {
                    pl.dataBadges = new ArrayList<>();
                }
            }
        }
        boolean found = false;
        synchronized (pl.dataBadges) {
            for (player_badges.BadgesData bd : pl.dataBadges) {
                if (bd != null && bd.idBadGes == tpl.idEffect) {
                    long baseTime = Math.max(now, bd.timeofUseBadges);
                    long cap = Long.MAX_VALUE / 2;
                    bd.timeofUseBadges = (baseTime > cap - addMs) ? cap : (baseTime + addMs);
                    found = true;
                    break;
                }
            }
        }
        if (!found) {
            // BadgesData constructor tự động thêm vào pl.dataBadges và set autoEquip=true
            new player_badges.BadgesData(pl, tpl.idEffect, days, true);
        }
        player_badges.BadgesService.turnOnBadges(pl, tpl.idEffect);
        if (pl.badges != null) {
            pl.badges.idBadges = tpl.idEffect;
            pl.badges.lastTimeSendBadges = now;
        }
        Service.gI().sendBadgesPlayer(pl, 5, tpl.idEffect);
        if (pl.nPoint != null) {
            pl.nPoint.calPoint();
            Service.gI().point(pl);
        }
        Service.gI().Send_Info_NV(pl);
        synchronized (pl.inventory) {
            if (fromBox) {
                InventoryService.gI().subQuantityItemsBox(pl, item, 1);
            } else {
                InventoryService.gI().subQuantityItemsBag(pl, item, 1);
            }
        }
        if (fromBox) {
            InventoryService.gI().sendItemBox(pl);
        } else {
            InventoryService.gI().sendItemBags(pl);
        }
        Service.gI().sendThongBao(pl, "Đã kích hoạt danh hiệu [" + tpl.NAME + "]!");
    }

}
