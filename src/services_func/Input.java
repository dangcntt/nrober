package services_func;

import clan.Clan;
import clan.ClanMember;
import data.LocalManager;
import data.LocalResultSet;
import java.util.Locale;
import shop.ShopService;
import consts.ConstNpc;
import database.PlayerDAO;
import item.Item;
import map.Zone;
import npc.Npc;
import map.service.NpcManager;
import player.Player;
import network.Message;
import interfaces.ISession;
import item.Item.ItemOption;
import server.Client;
import services.Service;
import services.GiftCodeService;
import services.InventoryService;
import services.ItemService;
import map.service.NpcService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import Bot.Bot;
import Bot.BotAttackplayer;
import Bot.BotManager;
import Bot.NewBot;
import Bot.BotGiaoDich;
import consts.ConstTaskBadges;
import player.Inventory;
import server.Manager;
import map.phoban.BanDoKhoBau;
import map.phoban.DestronGas;
import map.phoban.GiaiCuuMiNuong;
import map.phoban.RedRibbonHQ;
import map.phoban.SnakeWay;
import services.ClanService;
import services.ItemTimeService;
import map.service.ChangeMapService;
import services.PlayerService;
import server.ServerLog;
import task.BadgesTaskService;
import utils.Util;

/**
 *
 * @author By beardev
 *
 */
public class Input {

    private static final Map<Integer, Object> PLAYER_ID_OBJECT = new ConcurrentHashMap<>();
    private static final Map<Long, Integer> PLAYER_BANSLL_ITEM = new ConcurrentHashMap<>();

    public static final int CHANGE_PASSWORD = 500;
    public static final int GIFT_CODE = 501;
    public static final int FIND_PLAYER = 502;
    public static final int FIND_PLAYER_NAME = 502992;
    public static final int CHANGE_NAME = 503;
    public static final int CHOOSE_LEVEL_BDKB = 504;
    public static final int NAP_THE = 505;
    public static final int CHANGE_NAME_BY_ITEM = 506;
    public static final int GIVE_IT = 507;
    public static final int GET_IT = 508;
    public static final int DANGKY = 509;
    public static final int TRADE_GOLD = 5100;
    public static final int TRADE_GEM = 5101;
    public static final int CHOOSE_LEVEL_KGHD = 510;
    public static final int CHOOSE_LEVEL_CDRD = 511;
    public static final int DISSOLUTION_CLAN = 513;
    public static final int TANG_NGOC_HONG = 514;
    public static final int SELECT_LUCKYNUMBER = 515;
    public static final byte NUMERIC = 0;
    public static final byte ANY = 1;
    public static final byte NUMBER = 81;
    public static final byte PASSWORD = 2;
    public static final byte MBV = 23;
    public static final byte BANSLL = 24;
    public static final byte BANGHOI = 25;
    public static final int CON_SO_MAY_MAN_NGOC = 26;
    public static final int CON_SO_MAY_MAN_VANG = 27;
    public static final int TRONG_DUA = 28;
    public static final int SEND_ITEM_OP = 29;
    public static final int BOTQUAI = 30;
    public static final int BOTITEM = 31;
    public static final int BOTBOSS = 32;
    public static final int BOTATTACKPLAYER = 33;
    public static final int FIND_PLAYER_GIFT_RUBY = 34;

    private static Input intance;

    private Input() {

    }

    public static Input gI() {
        if (intance == null) {
            intance = new Input();
        }
        return intance;
    }

    public void doInput(Player player, Message msg) {
        if (player == null || player.idMark == null || msg == null) {
            return;
        }
        try {
            byte count = msg.reader().readByte();
            if (count < 0 || count > 32) {
                return;
            }
            String[] text = new String[count];
            for (int i = 0; i < text.length; i++) {
                text[i] = msg.reader().readUTF();
            }
            switch (player.idMark.getTypeInput()) {
                case BOTITEM -> {
                    if (!player.isAdmin()) {
                        Service.gI().sendThongBao(player, "Không có quyền thực hiện!");
                        break;
                    }
                    if (text.length < 4) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    try {
                        int slot = Math.max(1, Math.min(Integer.parseInt(text[0]), 50));
                        int idBan = Integer.parseInt(text[1]);
                        int idTraoDoi = Integer.parseInt(text[2]);
                        int slot_TraoDoi = Integer.parseInt(text[3]);
                        BotGiaoDich bs = new BotGiaoDich(idBan, idTraoDoi, slot_TraoDoi);
                        new Thread(() -> {
                            NewBot.gI().runBot(1, bs, slot);
                        }).start();
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Số lượng không hợp lệ!");
                    }
                }
                case BOTBOSS -> {
                    if (!player.isAdmin()) {
                        Service.gI().sendThongBao(player, "Không có quyền thực hiện!");
                        break;
                    }
                    if (text.length < 1) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    try {
                        int slot = Math.max(1, Math.min(Integer.parseInt(text[0]), 50));
                        new Thread(() -> {
                            NewBot.gI().runBot(2, null, slot);
                        }).start();
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Số lượng không hợp lệ!");
                    }
                }
                case BOTQUAI -> {
                    if (!player.isAdmin()) {
                        Service.gI().sendThongBao(player, "Không có quyền thực hiện!");
                        break;
                    }
                    if (text.length < 1) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    try {
                        int slot = Math.max(1, Math.min(Integer.parseInt(text[0]), 50));
                        new Thread(() -> {
                            NewBot.gI().runBot(0, null, slot);
                        }).start();
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Số lượng không hợp lệ!");
                    }
                }
                case BOTATTACKPLAYER -> {
                    if (!player.isAdmin()) {
                        Service.gI().sendThongBao(player, "Không có quyền thực hiện!");
                        break;
                    }
                    if (text.length < 1) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    try {
                        int slot = Integer.parseInt(text[0]);
                        int maxBot = Math.min(BotManager.gI().bot.size(), 50);
                        if (slot >= 0 && slot < maxBot) {
                            Bot bot = BotManager.gI().bot.get(slot);
                            if (bot instanceof BotAttackplayer) {
                                // Nếu muốn chạy trong thread riêng (không bắt buộc)
                                new Thread(() -> {
                                    try {
                                        //    ((BotAttackplayer) bot).targetPlayer
                                    } catch (Exception e) {
                                    }
                                }).start();
                            }
                        } else {
                            Service.gI().sendThongBao(player, "Vị trí bot không hợp lệ!");
                        }
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Số lượng không hợp lệ!");
                    }
                }

                case TRADE_GOLD -> {
                    if (text.length < 1) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    int cuantity1;
                    try {
                        cuantity1 = Integer.parseInt(text[0]);
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Số tiền không hợp lệ!");
                        break;
                    }
                    if (player.getSession() == null || !player.getSession().actived) {
                        Service.gI().sendThongBao(player, "Vui lòng kích hoạt tài khoản!");
                        break;
                    }
                    if (cuantity1 < 10000 || cuantity1 > 5_000_000) {
                        Service.gI().sendThongBao(player, "Tối thiểu 10.000Đ và tối đa 5.000.000Đ");
                        break;
                    }
                    if (InventoryService.gI().getCountEmptyBag(player) < 2) {
                        Service.gI().sendThongBao(player, "Hành trang cần ít nhất 2 ô trống!");
                        break;
                    }
                    if (player.getSession().vnd < cuantity1) {
                        Service.gI().sendThongBao(player, "Số dư không đủ, vui lòng nạp thêm");
                    } else {
                        if (!PlayerDAO.subvnd(player, cuantity1)) {
                            Service.gI().sendThongBao(player, "Trừ số dư thất bại, vui lòng thử lại!");
                            break;
                        }
                        int soLuongThoiVang = (cuantity1 / 1000) * 4;
                        int soLuongVe = (cuantity1 / 10000) * 10;
                        boolean success = false;
                        if (player.inventory != null) {
                            synchronized (player.inventory) {
                                if (InventoryService.gI().getCountEmptyBag(player) >= 2) {
                                    List<Item> bagSnap = InventoryService.gI().copyItemsBag(player);
                                    Item item457 = ItemService.gI().createNewItem((short) 457, soLuongThoiVang);
                                    Item item718 = ItemService.gI().createNewItem((short) 718, soLuongVe);
                                    boolean addedGold = InventoryService.gI().addItemBag(player, item457);
                                    boolean addedVe = addedGold && InventoryService.gI().addItemBag(player, item718);
                                    if (addedGold && addedVe) {
                                        success = true;
                                    } else {
                                        player.inventory.itemsBag = bagSnap;
                                    }
                                }
                            }
                        }
                        if (!success) {
                            boolean refunded = refundVnd(player, cuantity1);
                            if (refunded) {
                                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống, đã hoàn lại " + cuantity1 + "Đ!");
                            } else {
                                utils.Logger.log(utils.Logger.RED, "TRADE_GOLD refund failed: player=" + player.name + " id=" + player.id + " vnd=" + cuantity1 + "\n");
                                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ và hoàn tiền tự động thất bại, vui lòng liên hệ Admin!");
                            }
                            break;
                        }
                        InventoryService.gI().sendItemBags(player);
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.DAI_GIA_MOI_NHU, cuantity1);
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.EM_XINH_EM_DEP, cuantity1);

                        int eventPointBonus = (cuantity1 / 10000) * 50;
                        if (player.event != null) {
                            player.event.addEventPoint(eventPointBonus);
                        }

                        Service.gI().sendThongBao(player, "Bạn nhận thêm " + eventPointBonus + " điểm sự kiện!");
                        Service.gI().sendThongBao(player, "Đã đổi thành công. Bạn nhận được " + soLuongThoiVang + " thỏi vàng và " + soLuongVe + " vé tặng ngọc.");
                    }
                }

                case TRADE_GEM -> {
                    if (text.length < 1) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    int quantity;
                    try {
                        quantity = Integer.parseInt(text[0]);
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Số tiền không hợp lệ!");
                        break;
                    }
                    if (player.getSession() == null || !player.getSession().actived) {
                        Service.gI().sendThongBao(player, "Vui lòng kích hoạt tài khoản!");
                        break;
                    }
                    if (quantity < 10000 || quantity > 5_000_000) {
                        Service.gI().sendThongBao(player, "Tối thiểu 10.000Đ và tối đa 5.000.000Đ");
                        break;
                    }
                    if (InventoryService.gI().getCountEmptyBag(player) < 1) {
                        Service.gI().sendThongBao(player, "Hành trang cần ít nhất 1 ô trống!");
                        break;
                    }
                    if (player.getSession().vnd < quantity) {
                        Service.gI().sendThongBao(player, "Số dư không đủ, vui lòng nạp thêm");
                    } else {
                        if (!PlayerDAO.subvnd(player, quantity)) {
                            Service.gI().sendThongBao(player, "Trừ số dư thất bại, vui lòng thử lại!");
                            break;
                        }
                        long gemBonusLong = ((long) quantity / 10000L) * 150L;
                        int gemBonus = (int) Math.min(gemBonusLong, (long) Integer.MAX_VALUE);
                        int soLuongVe = (quantity / 10000) * 3;
                        boolean success = false;
                        if (player.inventory != null) {
                            synchronized (player.inventory) {
                                if (InventoryService.gI().getCountEmptyBag(player) >= 1) {
                                    List<Item> bagSnap = InventoryService.gI().copyItemsBag(player);
                                    Item item718 = ItemService.gI().createNewItem((short) 718, soLuongVe);
                                    if (InventoryService.gI().addItemBag(player, item718)) {
                                        player.inventory.gem = (int) Math.min((long) player.inventory.gem + gemBonus, (long) Integer.MAX_VALUE);
                                        success = true;
                                    } else {
                                        player.inventory.itemsBag = bagSnap;
                                    }
                                }
                            }
                        }
                        if (!success) {
                            boolean refunded = refundVnd(player, quantity);
                            if (refunded) {
                                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống, đã hoàn lại " + quantity + "Đ!");
                            } else {
                                utils.Logger.log(utils.Logger.RED, "TRADE_GEM refund failed: player=" + player.name + " id=" + player.id + " vnd=" + quantity + "\n");
                                Service.gI().sendThongBao(player, "Hành trang không đủ chỗ và hoàn tiền tự động thất bại, vui lòng liên hệ Admin!");
                            }
                            break;
                        }
                        Service.gI().sendMoney(player);
                        InventoryService.gI().sendItemBags(player);

                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.DAI_GIA_MOI_NHU, quantity);
                        BadgesTaskService.updateCountBagesTask(player, ConstTaskBadges.EM_XINH_EM_DEP, quantity);

                        int eventPointBonus = gemBonus;
                        if (player.event != null) {
                            player.event.addEventPoint(eventPointBonus);
                        }

                        Service.gI().sendThongBao(player, "Bạn nhận thêm " + eventPointBonus + " điểm sự kiện!");
                        Service.gI().sendThongBao(player, "Đã nạp thành công. Bạn nhận được " + gemBonus + " ngọc và " + soLuongVe + " vé tặng ngọc.");
                    }
                }

                case SEND_ITEM_OP -> {
                    if (!player.isAdmin()) {
                        Service.gI().sendThongBao(player, "Không đủ quyền hạn!");
                        break;
                    }
                    if (text.length < 5) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    try {
                        int idItemBuff = Integer.parseInt(text[1].trim());
                        int idOptionBuff = Integer.parseInt(text[2].trim());
                        int slOptionBuff = Integer.parseInt(text[3].trim());
                        int slItemBuff = Integer.parseInt(text[4].trim());
                        if (slItemBuff <= 0 || (idItemBuff >= 0 && slItemBuff > 99999)) {
                            Service.gI().sendThongBao(player, "Số lượng không hợp lệ!");
                            break;
                        }
                        Player pBuffItem = Client.gI().getPlayer(text[0]);

                        if (pBuffItem != null && pBuffItem.inventory != null) {
                            String txtBuff = "Buff to player: " + pBuffItem.name + "\b";
                            boolean sendMoney = false;
                            boolean sendBags = false;
                            boolean addFailed = false;
                            boolean invalidItem = false;

                            synchronized (pBuffItem.inventory) {
                                switch (idItemBuff) {
                                    case -1:
                                        pBuffItem.inventory.gold = Math.min(pBuffItem.inventory.gold + (long) slItemBuff, Inventory.LIMIT_GOLD);
                                        txtBuff += slItemBuff + " vàng\b";
                                        sendMoney = true;
                                        break;
                                    case -2:
                                        pBuffItem.inventory.gem = (int) Math.min((long) pBuffItem.inventory.gem + slItemBuff, 2000000000L);
                                        txtBuff += slItemBuff + " ngọc\b";
                                        sendMoney = true;
                                        break;
                                    case -3:
                                        pBuffItem.inventory.ruby = (int) Math.min((long) pBuffItem.inventory.ruby + slItemBuff, 2000000000L);
                                        txtBuff += slItemBuff + " ngọc khóa\b";
                                        sendMoney = true;
                                        break;
                                    default:
                                        Item itemBuffTemplate = ItemService.gI().createNewItem((short) idItemBuff);
                                        if (itemBuffTemplate == null || itemBuffTemplate.template == null) {
                                            invalidItem = true;
                                            break;
                                        }
                                        itemBuffTemplate.itemOptions.add(new ItemOption(idOptionBuff, slOptionBuff));
                                        itemBuffTemplate.quantity = slItemBuff;

                                        if (InventoryService.gI().addItemBag(pBuffItem, itemBuffTemplate)) {
                                            txtBuff += "x" + slItemBuff + " " + itemBuffTemplate.template.name + "\b";
                                            sendBags = true;
                                        } else {
                                            addFailed = true;
                                        }
                                        break;
                                }
                            }
                            if (invalidItem) {
                                Service.gI().sendThongBao(player, "ID vật phẩm không hợp lệ!");
                                return;
                            }
                            if (addFailed) {
                                Service.gI().sendThongBao(player, "Không thể thêm vật phẩm vào hành trang của người chơi");
                                return;
                            }
                            if (sendMoney) {
                                Service.gI().sendMoney(pBuffItem);
                            }
                            if (sendBags) {
                                InventoryService.gI().sendItemBags(pBuffItem);
                            }
                            ServerLog.logAdmin(pBuffItem.name, slItemBuff);

                            NpcService.gI().createTutorial(player, 24, txtBuff);
                            if (player.id != pBuffItem.id) {
                                NpcService.gI().createTutorial(player, 24, txtBuff);
                            }
                        } else {
                            Service.gI().sendThongBao(player, "Player không online");
                        }
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Dữ liệu số không hợp lệ!");
                    }
                    break;
                }
                case CON_SO_MAY_MAN_NGOC -> {
                    if (text.length < 1 || text[0] == null) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    int CSMM2;
                    try {
                        CSMM2 = Integer.parseInt(text[0].trim());
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Số bạn chọn không hợp lệ!");
                        break;
                    }
                    if (CSMM2 >= MiniGame.gI().MiniGame_S1_Gem.min && CSMM2 <= MiniGame.gI().MiniGame_S1_Gem.max && MiniGame.gI().MiniGame_S1_Gem.second > 10) {
                        MiniGame.gI().MiniGame_S1_Gem.newData(player, CSMM2);
                    } else {
                        Service.gI().sendThongBao(player, "Số bạn chọn không hợp lệ hoặc đã hết thời gian đặt cược.");
                    }
                }
                case CON_SO_MAY_MAN_VANG -> {
                    if (text.length < 1 || text[0] == null) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    int CSMM2;
                    try {
                        CSMM2 = Integer.parseInt(text[0].trim());
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Số bạn chọn không hợp lệ!");
                        break;
                    }
                    if (CSMM2 >= MiniGame.gI().MiniGame_S1_Gold.min && CSMM2 <= MiniGame.gI().MiniGame_S1_Gold.max && MiniGame.gI().MiniGame_S1_Gold.second > 10) {
                        MiniGame.gI().MiniGame_S1_Gold.newData(player, CSMM2);
                    } else {
                        Service.gI().sendThongBao(player, "Số bạn chọn không hợp lệ hoặc đã hết thời gian đặt cược.");
                    }
                }
                case GIVE_IT -> {
                    if (!player.isAdmin()) {
                        Service.gI().sendThongBao(player, "Không có quyền thực hiện!");
                        break;
                    }
                    if (text.length < 5) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    try {
                        String name = text[0];
                        int id = Integer.parseInt(text[1]);
                        int op = Integer.parseInt(text[2]);
                        int pr = Integer.parseInt(text[3]);
                        int q = Integer.parseInt(text[4]);
                        if (q <= 0 || q > 99999) {
                            Service.gI().sendThongBao(player, "Số lượng không hợp lệ!");
                            break;
                        }

                        Player target = Client.gI().getPlayer(name);
                        if (target != null && target.inventory != null) {
                            Item item = ItemService.gI().createNewItem(((short) id));
                            if (item == null || item.template == null) {
                                Service.gI().sendThongBao(player, "ID vật phẩm không hợp lệ!");
                                break;
                            }
                            List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop((short) id);
                            if (!ops.isEmpty()) {
                                item.itemOptions = ops;
                            }
                            item.quantity = q;
                            item.itemOptions.add(new Item.ItemOption(op, pr));
                            boolean added;
                            synchronized (target.inventory) {
                                added = InventoryService.gI().addItemBag(target, item);
                            }
                            if (added) {
                                InventoryService.gI().sendItemBags(target);
                                Service.gI().sendThongBao(target, "Nhận " + item.template.name + " từ " + player.name);
                            } else {
                                Service.gI().sendThongBao(player, "Hành trang của người chơi không đủ chỗ trống!");
                            }

                        } else {
                            Service.gI().sendThongBao(player, "Không online");
                        }
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Dữ liệu số không hợp lệ!");
                    }
                }
                case GET_IT -> {
                    if (!player.isAdmin()) {
                        Service.gI().sendThongBao(player, "Không đủ quyền hạn!");
                        break;
                    }
                    if (text.length < 4) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    try {
                        int id = Integer.parseInt(text[0].trim());
                        int op = Integer.parseInt(text[1].trim());
                        int pr = Integer.parseInt(text[2].trim());
                        int q = Integer.parseInt(text[3].trim());
                        if (q <= 0 || q > 99999) {
                            Service.gI().sendThongBao(player, "Số lượng không hợp lệ!");
                            break;
                        }
                        Item item = ItemService.gI().createNewItem(((short) id));
                        if (item == null || item.template == null) {
                            Service.gI().sendThongBao(player, "ID vật phẩm không hợp lệ!");
                            break;
                        }
                        List<Item.ItemOption> ops = ItemService.gI().getListOptionItemShop((short) id);
                        if (!ops.isEmpty()) {
                            item.itemOptions = ops;
                        }
                        item.quantity = q;
                        item.itemOptions.add(new Item.ItemOption(op, pr));
                        boolean added = false;
                        if (player.inventory != null) {
                            synchronized (player.inventory) {
                                added = InventoryService.gI().addItemBag(player, item);
                            }
                        }
                        if (added) {
                            InventoryService.gI().sendItemBags(player);
                            Service.gI().sendThongBao(player, "Nhận " + item.template.name + " !");
                        } else {
                            Service.gI().sendThongBao(player, "Hành trang không đủ chỗ trống!");
                        }
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Dữ liệu số không hợp lệ!");
                    }
                }
                case CHANGE_PASSWORD -> {
                    if (text.length < 3 || text[0] == null || text[1] == null || text[2] == null) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    Service.gI().changePassword(player, text[0], text[1], text[2]);
                }
                case GIFT_CODE -> {
                    if (text.length < 1 || text[0] == null) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    GiftCodeService.gI().giftCode(player, text[0]);
                }
                case FIND_PLAYER -> {
                    if (!player.isAdmin()) {
                        Service.gI().sendThongBao(player, "Không có quyền thực hiện!");
                        break;
                    }
                    if (text.length < 1 || text[0] == null) {
                        break;
                    }
                    Player pl = Client.gI().getPlayer(text[0]);
                    if (pl != null) {
                        NpcService.gI().createMenuConMeo(player, ConstNpc.MENU_FIND_PLAYER, -1, "Ngài muốn..?",
                                new String[]{"Đi tới\n" + pl.name, "Gọi " + pl.name + "\ntới đây", "Đổi tên", "Ban", "Kick"},
                                pl);
                    } else {
                        Service.gI().sendThongBao(player, "Người chơi không tồn tại hoặc đang offline");
                    }
                }
                case FIND_PLAYER_NAME -> {
                    if (text.length < 1 || text[0] == null) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    Player target = Client.gI().getPlayer(text[0]);
                    if (target != null) {
                        player.menuPlayer = target;
                        Input.gI().createForm(player, FIND_PLAYER_GIFT_RUBY, "Nhập số ngọc bạn muốn tặng cho " + target.name,
                                new SubInput("Số ngọc", ANY));
                    } else {
                        Service.gI().sendThongBao(player, "Người chơi không tồn tại hoặc đang offline");
                    }
                }
                case FIND_PLAYER_GIFT_RUBY -> {
                    Player target = player.menuPlayer;
                    if (target != null) {
                        if (target.id == player.id) {
                            Service.gI().sendThongBao(player, "Không thể tự tặng ngọc cho chính mình");
                            return;
                        }
                        if (player.inventory == null || target.inventory == null
                                || Client.gI().getPlayer(target.id) != target || target.beforeDispose) {
                            Service.gI().sendThongBao(player, "Người chơi không hợp lệ hoặc đã offline");
                            return;
                        }
                        if (text.length < 1 || text[0] == null) {
                            Service.gI().sendThongBao(player, "Lỗi định dạng số lượng ngọc xanh");
                            return;
                        }
                        try {
                            int soGem = Integer.parseInt(text[0].trim());
                            if (soGem <= 0 || soGem > 1_000_000) {
                                Service.gI().sendThongBao(player, "Số ngọc xanh không hợp lệ (1 - 1.000.000)");
                                return;
                            }

                            long phi = Math.max(1L, soGem / 10L); // Tính phí 10%
                            long tongGem = (long) soGem + phi;     // Tổng cần trừ (chặn tràn int)

                            Object lock1 = player.id < target.id ? player.inventory : target.inventory;
                            Object lock2 = player.id < target.id ? target.inventory : player.inventory;
                            synchronized (lock1) {
                                synchronized (lock2) {
                                    if (Client.gI().getPlayer(target.id) != target || target.beforeDispose) {
                                        Service.gI().sendThongBao(player, "Người chơi không hợp lệ hoặc đã offline");
                                        return;
                                    }
                                    if ((long) player.inventory.gem < tongGem) {
                                        Service.gI().sendThongBao(player, "Bạn cần " + tongGem + " ngọc xanh để tặng (bao gồm phí 10%)");
                                        return;
                                    }

                                    Item item718 = InventoryService.gI().findItemBag(player, 718);
                                    if (item718 == null || item718.quantity < 1) {
                                        Service.gI().sendThongBao(player, "Bạn cần 1 vé để tặng ngọc xanh");
                                        return;
                                    }

                                    player.inventory.subGem((int) tongGem);
                                    InventoryService.gI().subQuantityItemsBag(player, item718, 1);
                                    target.inventory.gem = (int) Math.min((long) Integer.MAX_VALUE, (long) target.inventory.gem + soGem);
                                }
                            }
                            InventoryService.gI().sendItemBags(player);
                            Service.gI().sendMoney(player);
                            Service.gI().sendMoney(target);

                            Service.gI().sendThongBao(player, "Bạn đã tặng " + soGem + " ngọc xanh cho " + target.name + " (đã trừ phí " + phi + ")");
                            Service.gI().sendThongBao(target, player.name + " vừa tặng bạn " + soGem + " ngọc xanh");
                        } catch (NumberFormatException e) {
                            Service.gI().sendThongBao(player, "Lỗi định dạng số lượng ngọc xanh");
                        }
                    } else {
                        Service.gI().sendThongBao(player, "Người chơi không hợp lệ hoặc đã offline");
                    }
                }
                case CHANGE_NAME -> {
                    if (!player.isAdmin()) {
                        Service.gI().sendThongBao(player, "Bạn không có quyền thực hiện thao tác này");
                        return;
                    }
                    if (text.length < 1 || text[0] == null || !text[0].matches("[a-zA-Z0-9]{5,10}")) {
                        Service.gI().sendThongBao(player, "Tên chỉ gồm a-z, 0-9 và dài 5–10 ký tự");
                        return;
                    }
                    Player plChanged = (Player) PLAYER_ID_OBJECT.get((int) player.id);
                    if (plChanged == null) {
                        return;
                    }
                    boolean exists = false;
                    LocalResultSet rs = null;
                    try {
                        rs = LocalManager.executeQuery("SELECT id FROM player WHERE name = ? LIMIT 1", text[0]);
                        exists = rs != null && rs.first();
                    } finally {
                        if (rs != null) {
                            rs.dispose();
                        }
                    }
                    if (exists) {
                        Service.gI().sendThongBao(player, "Tên nhân vật đã tồn tại");
                    } else {
                        plChanged.name = text[0].toLowerCase(Locale.ROOT);
                        LocalManager.executeUpdate("UPDATE player SET name = ? WHERE id = ?", plChanged.name, plChanged.id);
                        Service.gI().player(plChanged);
                        Service.gI().Send_Caitrang(plChanged);
                        Service.gI().sendFlagBag(plChanged);
                        Zone zone = plChanged.zone;
                        if (zone != null) {
                            ChangeMapService.gI().changeMap(plChanged, zone, plChanged.location.x, plChanged.location.y);
                        }
                        Service.gI().sendThongBao(plChanged, "Chúc mừng bạn đã có cái tên mới đẹp đẽ hơn tên ban đầu");
                        Service.gI().sendThongBao(player, "Đổi tên người chơi thành công");
                    }
                }
                case CHANGE_NAME_BY_ITEM -> {
                    if (player != null && text.length >= 1 && text[0] != null) {
                        boolean exists = false;
                        LocalResultSet rs = null;
                        try {
                            rs = LocalManager.executeQuery("SELECT id FROM player WHERE name = ? LIMIT 1", text[0]);
                            exists = rs != null && rs.first();
                        } finally {
                            if (rs != null) {
                                rs.dispose();
                            }
                        }
                        if (exists) {
                            Service.gI().sendThongBao(player, "Tên nhân vật đã tồn tại");
                            createFormChangeNameByItem(player);
                        } else if (Util.haveSpecialCharacter(text[0])) {
                            Service.gI().sendThongBaoOK(player, "Tên nhân vật không được chứa ký tự đặc biệt");
                        } else if (text[0].length() < 5) {
                            Service.gI().sendThongBaoOK(player, "Tên nhân vật quá ngắn");
                        } else if (text[0].length() > 10) {
                            Service.gI().sendThongBaoOK(player, "Tên nhân vật chỉ đồng ý các ký tự a-z, 0-9 và chiều dài từ 5 đến 10 ký tự");
                        } else {
                            synchronized (player.inventory) {
                                Item theDoiTen = InventoryService.gI().findItem(player.inventory.itemsBag, 2006);
                                if (theDoiTen == null) {
                                    Service.gI().sendThongBao(player, "Không tìm thấy thẻ đổi tên");
                                    return;
                                }
                                InventoryService.gI().subQuantityItemsBag(player, theDoiTen, 1);
                            }
                            InventoryService.gI().sendItemBags(player);
                            String newName = text[0].toLowerCase(Locale.ROOT);
                            int updatedRows = 0;
                            try {
                                updatedRows = LocalManager.executeUpdate("UPDATE player SET name = ? WHERE id = ?", newName, player.id);
                            } catch (Exception e) {
                                utils.Logger.logException(Input.class, e, "Lỗi đổi tên cho " + player.name);
                            }
                            if (updatedRows != 1) {
                                boolean refundedCard;
                                synchronized (player.inventory) {
                                    Item refundCard = ItemService.gI().createNewItem((short) 2006, 1);
                                    refundedCard = InventoryService.gI().addItemBag(player, refundCard);
                                }
                                if (refundedCard) {
                                    InventoryService.gI().sendItemBags(player);
                                    Service.gI().sendThongBao(player, "Đổi tên thất bại, đã hoàn lại thẻ đổi tên!");
                                } else {
                                    utils.Logger.log(utils.Logger.RED, "CHANGE_NAME_BY_ITEM refund card #2006 failed: player=" + player.name + " id=" + player.id + "\n");
                                    Service.gI().sendThongBao(player, "Đổi tên thất bại và hành trang đầy, vui lòng liên hệ Admin để nhận lại thẻ đổi tên!");
                                }
                                break;
                            }
                            player.name = newName;
                            Service.gI().player(player);
                            Service.gI().Send_Caitrang(player);
                            Service.gI().sendFlagBag(player);
                            Zone zone = player.zone;
                            if (zone != null) {
                                ChangeMapService.gI().changeMap(player, zone, player.location.x, player.location.y);
                            }
                            Service.gI().sendThongBao(player, "Chúc mừng bạn đã có cái tên mới đẹp đẽ hơn tên ban đầu");
                        }
                    }
                }
                case CHOOSE_LEVEL_BDKB -> {
                    if (player.zone == null || text.length < 1 || text[0] == null) {
                        break;
                    }
                    int level;
                    try {
                        level = Integer.parseInt(text[0].trim());
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Cấp độ không hợp lệ");
                        break;
                    }
                    if (level >= 1 && level <= 110) {
                        Npc npc = NpcManager.getByIdAndMap(ConstNpc.QUY_LAO_KAME, player.zone.map.mapId);
                        if (npc != null) {
                            npc.createOtherMenu(player, ConstNpc.MENU_ACCEPT_GO_TO_BDKB,
                                    "Con có chắc muốn đến\nhang kho báu cấp độ " + level + " ?",
                                    new String[]{"Đồng ý", "Từ chối"}, level);
                        }
                    } else {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                    }
                }
                case CHOOSE_LEVEL_KGHD -> {
                    if (player.zone == null || text.length < 1 || text[0] == null) {
                        break;
                    }
                    int level;
                    try {
                        level = Integer.parseInt(text[0].trim());
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Cấp độ không hợp lệ");
                        break;
                    }
                    if (level >= 1 && level <= 110) {
                        Npc npc = NpcManager.getByIdAndMap(ConstNpc.MR_POPO, player.zone.map.mapId);
                        if (npc != null) {
                            npc.createOtherMenu(player, 2,
                                    "Cậu có chắc muốn đến\nDestron Gas cấp độ " + level + " ?",
                                    new String[]{"Đồng ý", "Từ chối"}, level);
                        }
                    }
                }
                case CHOOSE_LEVEL_CDRD -> {
                    if (player.zone == null || text.length < 1 || text[0] == null) {
                        break;
                    }
                    int level;
                    try {
                        level = Integer.parseInt(text[0].trim());
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Cấp độ không hợp lệ");
                        break;
                    }
                    if (level >= 1 && level <= 110) {
                        Npc npc = NpcManager.getByIdAndMap(ConstNpc.THAN_VU_TRU, player.zone.map.mapId);
                        if (npc != null) {
                            npc.createOtherMenu(player, 3,
                                    "Con có chắc muốn đến\ncon đường rắn độc cấp độ " + level + " ?",
                                    new String[]{"Đồng ý", "Từ chối"}, level);
                        }
                    }
                }
                case MBV -> {
                    if (text.length < 3 || text[0] == null || text[1] == null || text[2] == null) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    String sMbv = text[0].trim();
                    String sNmbv = text[1].trim();
                    String sRembv = text[2].trim();
                    if (!sMbv.matches("\\d{6}") || !sNmbv.matches("\\d{6}") || !sRembv.matches("\\d{6}")) {
                        Service.gI().sendThongBao(player, "Mã bảo vệ phải gồm đúng 6 chữ số!");
                        break;
                    }
                    int mbv = Integer.parseInt(sMbv);
                    int nmbv = Integer.parseInt(sNmbv);
                    int rembv = Integer.parseInt(sRembv);
                    if (player.mbv == 0) {
                        Service.gI().sendThongBao(player, "Bạn chưa cài mã bảo vệ!");
                    } else if (player.mbv != mbv) {
                        Service.gI().sendThongBao(player, "Mã bảo vệ không đúng");
                    } else if (nmbv != rembv) {
                        Service.gI().sendThongBao(player, "Mã bảo vệ không trùng khớp");
                    } else {
                        player.mbv = nmbv;
                        Service.gI().sendThongBao(player, "Đổi mã bảo vệ thành công!");
                    }
                }
                case BANSLL -> {
                    if (text.length < 1 || text[0] == null) {
                        Service.gI().sendThongBao(player, "Số lượng không hợp lệ");
                        return;
                    }
                    int sltv;
                    try {
                        sltv = Integer.parseInt(text[0].trim());
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Số lượng không hợp lệ");
                        return;
                    }
                    if (sltv <= 0 || sltv > 1000) {
                        Service.gI().sendThongBao(player, "Số lượng trong khoảng 1 tới 1000");
                        return;
                    }
                    Integer selectedItemId = PLAYER_BANSLL_ITEM.remove(player.id);
                    int targetId = (selectedItemId != null && selectedItemId == 1903) ? 1903 : 457;
                    long unitCost = (targetId == 1903) ? ShopService.GOLD_PER_THOI_VANG_NRJ : ShopService.GOLD_PER_THOI_VANG;
                    String label = (targetId == 1903) ? "Thỏi vàng NRJ" : "Thỏi vàng";
                    long cost = (long) sltv * unitCost;
                    synchronized (player.inventory) {
                        Item itemBan = InventoryService.gI().findItemBag(player, targetId);
                        if (itemBan != null) {
                            if (itemBan.quantity < sltv) {
                                Service.gI().sendThongBao(player, "Bạn chỉ có " + itemBan.quantity + " " + label);
                            } else {
                                long maxAddGold = Inventory.LIMIT_GOLD - player.inventory.gold;
                                if (maxAddGold < cost) {
                                    int slban = (int) (Math.max(0L, maxAddGold) / unitCost);
                                    if (slban < 1) {
                                        Service.gI().sendThongBao(player, "Vàng sau khi bán vượt quá giới hạn");
                                    } else if (slban < 2) {
                                        Service.gI().sendThongBao(player, "Bạn chỉ có thể bán 1 " + label);
                                    } else {
                                        Service.gI().sendThongBao(player, "Số lượng trong khoảng 1 tới " + slban);
                                    }
                                } else {
                                    InventoryService.gI().subQuantityItemsBag(player, itemBan, sltv);
                                    InventoryService.gI().sendItemBags(player);
                                    player.inventory.gold += cost;
                                    Service.gI().sendMoney(player);
                                    Service.gI().sendThongBao(player, "Đã bán " + sltv + " " + label + " thu được " + Util.numberToMoney(cost) + " vàng");
                                }
                            }
                        } else {
                            Service.gI().sendThongBao(player, "Bạn không có " + label + " để bán");
                        }
                    }
                }
                case TANG_NGOC_HONG -> {
                    if (text.length < 2 || text[0] == null || text[1] == null) {
                        Service.gI().sendThongBao(player, "Dữ liệu không hợp lệ");
                        return;
                    }
                    Player pl = Client.gI().getPlayer(text[0]);
                    int numruby;
                    try {
                        numruby = Integer.parseInt(text[1].trim());
                    } catch (NumberFormatException e) {
                        Service.gI().sendThongBao(player, "Số lượng hồng ngọc không hợp lệ");
                        return;
                    }
                    if (pl == null || pl.id == player.id || player.inventory == null || pl.inventory == null
                            || Client.gI().getPlayer(pl.id) != pl || pl.beforeDispose) {
                        Service.gI().sendThongBao(player, "Người chơi không tồn tại, offline hoặc không hợp lệ");
                        return;
                    }
                    if (numruby <= 0 || numruby > 1_000_000) {
                        Service.gI().sendThongBao(player, "Không đủ hồng ngọc để tặng hoặc số lượng vượt giới hạn");
                        return;
                    }
                    Object lock1 = player.id < pl.id ? player.inventory : pl.inventory;
                    Object lock2 = player.id < pl.id ? pl.inventory : player.inventory;
                    synchronized (lock1) {
                        synchronized (lock2) {
                            if (Client.gI().getPlayer(pl.id) != pl || pl.beforeDispose) {
                                Service.gI().sendThongBao(player, "Người chơi không tồn tại, offline hoặc không hợp lệ");
                                return;
                            }
                            if (player.inventory.ruby < numruby) {
                                Service.gI().sendThongBao(player, "Không đủ hồng ngọc để tặng hoặc số lượng vượt giới hạn");
                                return;
                            }
                            Item item2002 = InventoryService.gI().findItemBag(player, 2002);
                            if (item2002 == null || item2002.quantity < 1) {
                                Service.gI().sendThongBao(player, "Bạn cần có 1 vật phẩm tặng hồng ngọc (#2002)");
                                return;
                            }
                            player.inventory.subRuby(numruby);
                            pl.inventory.ruby = (int) Math.min((long) Integer.MAX_VALUE, (long) pl.inventory.ruby + numruby);
                            InventoryService.gI().subQuantityItemsBag(player, item2002, 1);
                        }
                    }
                    InventoryService.gI().sendItemBags(player);
                    PlayerService.gI().sendInfoHpMpMoney(player);
                    PlayerService.gI().sendInfoHpMpMoney(pl);
                    Service.gI().sendThongBao(player, "Tặng hồng ngọc thành công");
                    Service.gI().sendThongBao(pl,
                            "Bạn được " + player.name + " tặng " + numruby + " hồng ngọc");
                }
                case BANGHOI -> {
                    if (text.length < 1 || text[0] == null) {
                        Service.gI().sendThongBao(player, "Dữ liệu nhập không hợp lệ!");
                        break;
                    }
                    Clan clan = player.clan;
                    if (clan != null) {
                        ClanMember cm = clan.getClanMember((int) player.id);
                        if (clan.isLeader(player)) {
                            if (clan.canUpdateClan(player)) {
                                String tenvt = text[0];
                                if (!Util.haveSpecialCharacter(tenvt) && tenvt.length() > 1 && tenvt.length() < 5) {
                                    clan.name2 = tenvt;
                                    clan.update();
                                    Service.gI().sendThongBao(player, "[" + tenvt + "] OK");
                                } else {
                                    Service.gI().sendThongBaoOK(player, "Chỉ chấp nhận các ký tự a-z, 0-9 và chiều dài từ 2 đến 4 ký tự");
                                }
                            }
                        }
                    }
                }
                case DISSOLUTION_CLAN -> {
                    if (text.length < 1 || text[0] == null) {
                        break;
                    }
                    String xacNhan = text[0];
                    if (xacNhan.equalsIgnoreCase("OK")) {
                        Clan clan = player.clan;
                        if (clan != null && clan.isLeader(player)) {
                            RedRibbonHQ dt = clan.doanhTrai;
                            BanDoKhoBau bdkb = clan.BanDoKhoBau;
                            SnakeWay cdrd = clan.ConDuongRanDoc;
                            DestronGas kghd = clan.KhiGasHuyDiet;
                            GiaiCuuMiNuong gcmn = clan.giaiCuuMiNuong;
                            if (dt != null) {
                                try {
                                    dt.finish();
                                    dt.dispose();
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                            if (bdkb != null) {
                                try {
                                    bdkb.finish();
                                    bdkb.dispose();
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                            if (cdrd != null) {
                                try {
                                    cdrd.finish();
                                    cdrd.dispose();
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                            if (kghd != null) {
                                try {
                                    kghd.finish();
                                    kghd.dispose();
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                            if (gcmn != null) {
                                try {
                                    gcmn.finish();
                                    gcmn.dispose();
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                            }
                            clan.deleteDB(clan.id);
                            synchronized (Manager.CLANS) {
                                Manager.CLANS.remove(clan);
                            }
                            List<Player> onlineMembers;
                            synchronized (clan) {
                                onlineMembers = new ArrayList<>(clan.membersInGame);
                                clan.membersInGame.clear();
                            }
                            for (Player m : onlineMembers) {
                                if (m != null && m.clan == clan) {
                                    ItemTimeService.gI().removeTextDoanhTrai(m);
                                    ItemTimeService.gI().removeTextBanDoKhoBau(m);
                                    ItemTimeService.gI().removeTextConDuongRanDoc(m);
                                    ItemTimeService.gI().removeTextKhiGasHuyDiet(m);
                                    m.clan = null;
                                    m.clanMember = null;
                                    ClanService.gI().sendMyClan(m);
                                    ClanService.gI().sendClanId(m);
                                    Service.gI().sendThongBao(m, "Bang hội đã giải tán thành công.");
                                }
                            }
                            if (player.clan == clan) {
                                ItemTimeService.gI().removeTextDoanhTrai(player);
                                ItemTimeService.gI().removeTextBanDoKhoBau(player);
                                ItemTimeService.gI().removeTextConDuongRanDoc(player);
                                ItemTimeService.gI().removeTextKhiGasHuyDiet(player);
                                player.clan = null;
                                player.clanMember = null;
                                ClanService.gI().sendMyClan(player);
                                ClanService.gI().sendClanId(player);
                                Service.gI().sendThongBao(player, "Bang hội đã giải tán thành công.");
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
        }
    }

    private static boolean refundVnd(Player player, int num) {
        if (num <= 0 || player == null || player.getSession() == null) {
            return false;
        }
        try (java.sql.Connection con = LocalManager.getConnection();
                java.sql.PreparedStatement ps = con.prepareStatement("UPDATE account SET vnd = vnd + ? WHERE id = ?")) {
            ps.setInt(1, num);
            ps.setInt(2, player.getSession().userId);
            if (ps.executeUpdate() != 1) {
                return false;
            }
            synchronized (player.getSession()) {
                player.getSession().vnd += num;
            }
            return true;
        } catch (Exception e) {
            utils.Logger.logException(Input.class, e, "Lỗi hoàn tiền vnd " + player.name + " (" + num + ")");
            return false;
        }
    }

    public void createForm(Player pl, int typeInput, String title, SubInput... subInputs) {
        if (pl == null || pl.idMark == null) {
            return;
        }
        pl.idMark.setTypeInput(typeInput);
        Message msg = null;
        try {
            msg = new Message(-125);
            msg.writer().writeUTF(title);
            msg.writer().writeByte(subInputs.length);
            for (SubInput si : subInputs) {
                msg.writer().writeUTF(si.name);
                msg.writer().writeByte(si.typeInput);
            }
            pl.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void createForm(ISession session, int typeInput, String title, SubInput... subInputs) {
        Message msg = null;
        try {
            msg = new Message(-125);
            msg.writer().writeUTF(title);
            msg.writer().writeByte(subInputs.length);
            for (SubInput si : subInputs) {
                msg.writer().writeUTF(si.name);
                msg.writer().writeByte(si.typeInput);
            }
            session.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void createFormChangePassword(Player pl) {
        createForm(pl, CHANGE_PASSWORD, "Đổi mật khẩu", new SubInput("Mật khẩu cũ", PASSWORD),
                new SubInput("Mật khẩu mới", PASSWORD),
                new SubInput("Nhập lại mật khẩu mới", PASSWORD));
    }

    public void createFormGiveItem(Player pl) {
        createForm(pl, GIVE_IT, "Tặng vật phẩm", new SubInput("Tên", ANY), new SubInput("Id Item", ANY), new SubInput("ID OPTION", ANY), new SubInput("PARAM", ANY), new SubInput("Số lượng", ANY));
    }

    public void createFormGetItem(Player pl) {
        createForm(pl, GET_IT, "Get vật phẩm", new SubInput("Id Item", ANY), new SubInput("ID OPTION", ANY), new SubInput("PARAM", ANY), new SubInput("Số lượng", ANY));
    }

    public void createFormGiftCode(Player pl) {
        createForm(pl, GIFT_CODE, "Giftcode", new SubInput("Gift-code", ANY));
    }

    public void createFormMBV(Player pl) {
        createForm(pl, MBV, "Đổi Mã Bảo Vệ", new SubInput("Nhập Mã Bảo Vệ Đã Quên", NUMERIC), new SubInput("Nhập Mã Bảo Vệ Mới", NUMERIC), new SubInput("Nhập Lại Mã Bảo Vệ Mới", NUMERIC));
    }

    public void createFormBangHoi(Player pl) {
        createForm(pl, BANGHOI, "Nhập tên viết tắt bang hội", new SubInput("Tên viết tắt từ 2 đến 4 kí tự", ANY));
    }

    public void createFormFindPlayer(Player pl) {
        createForm(pl, FIND_PLAYER, "Tìm kiếm người chơi", new SubInput("Tên người chơi", ANY));
    }

    public void createFormFindPlayer1(Player pl) {
        Input.gI().createForm(pl, FIND_PLAYER_NAME, "Nhập tên người chơi bạn muốn tặng ngọc", new SubInput("Tên người chơi", ANY));

    }

    public void createFormNapThe(Player pl, byte loaiThe) {
        pl.idMark.setLoaiThe(loaiThe);
        createForm(pl, NAP_THE, "Nạp thẻ", new SubInput("Mã thẻ", ANY), new SubInput("Seri", ANY));
    }

    public void createFormTangRuby(Player pl) {
        createForm(pl, TANG_NGOC_HONG, "Tặng ngọc", new SubInput("Tên nhân vật", ANY),
                new SubInput("Số Hồng Ngọc Muốn Tặng", NUMERIC));
    }

    public void createFormTradeGold(Player pl) {
        if (pl.getSession() == null) {
            return;
        }
        createForm(pl, TRADE_GOLD, "Tỉ lệ quy đổi: 10.000 vnđ = 40 Thỏi vàng \n Số dư hiện tại: " + pl.getSession().vnd, new SubInput("Số lượng", NUMERIC));
    }

    public void createFormTradeGem(Player pl) {
        if (pl.getSession() == null) {
            return;
        }
        createForm(pl, TRADE_GEM, "Tỉ lệ quy đổi: 10.000 vnđ = 150 ngọc \n Số dư hiện tại: " + pl.getSession().vnd, new SubInput("Số lượng", NUMERIC));
    }

    public void createFormChangeName(Player pl, Player plChanged) {
        PLAYER_ID_OBJECT.put((int) pl.id, plChanged);
        createForm(pl, CHANGE_NAME, "Đổi tên " + plChanged.name, new SubInput("Tên mới", ANY));
    }

    public void createFormChangeNameByItem(Player pl) {
        createForm(pl, CHANGE_NAME_BY_ITEM, "Đổi tên " + pl.name, new SubInput("Tên mới", ANY));
    }

    public void createFormChooseLevelBDKB(Player pl) {
        createForm(pl, CHOOSE_LEVEL_BDKB, "Hãy chọn cấp độ hang kho báu từ 1-110", new SubInput("Cấp độ", NUMERIC));
    }

    public void createFormChooseLevelCDRD(Player pl) {
        createForm(pl, CHOOSE_LEVEL_CDRD, "Hãy chọn cấp độ từ 1-110", new SubInput("Cấp độ", NUMERIC));
    }

    public void createFormChooseLevelKGHD(Player pl) {
        createForm(pl, CHOOSE_LEVEL_KGHD, "Hãy chọn cấp độ từ 1-110", new SubInput("Cấp độ", NUMERIC));
    }

    public void createFormSenditem1(Player pl) {
        createForm(pl, SEND_ITEM_OP, "SEND Vật Phẩm Option",
                new SubInput("Tên người chơi", ANY),
                new SubInput("ID Trang Bị", NUMERIC),
                new SubInput("ID Option", NUMERIC),
                new SubInput("Param", NUMERIC),
                new SubInput("Số lượng", NUMERIC));
    }

    public void createFormBanSLL(Player pl) {
        createFormBanSLL(pl, 457);
    }

    public void createFormBanSLL(Player pl, int itemId) {
        int targetId = (itemId == 1903) ? 1903 : 457;
        PLAYER_BANSLL_ITEM.put(pl.id, targetId);
        String label = (targetId == 1903) ? "Thỏi vàng NRJ" : "Thỏi vàng";
        createForm(pl, BANSLL, "Bạn muốn bán bao nhiêu [" + label + "] ?", new SubInput("Số lượng", NUMERIC));
    }

    public void createFormGiaiTanBangHoi(Player pl) {
        createForm(pl, DISSOLUTION_CLAN, "Nhập OK để xác nhận giải tán bang hội.", new SubInput("", ANY));
    }

    public void createFormConSoMayMan_Gold(Player pl) {
        createForm(pl, CON_SO_MAY_MAN_VANG, "Hãy chọn 1 số từ 0 đến 99 giá 1.000.000 vàng", new SubInput("Số bạn chọn", NUMERIC));
    }

    public void createFormConSoMayMan_Gem(Player pl) {
        createForm(pl, CON_SO_MAY_MAN_NGOC, "Hãy chọn 1 số từ 0 đến 99 giá 5 ngọc", new SubInput("Số bạn chọn", NUMERIC));
    }

    public void createFormTrongDua(Player player) {
        createForm(player, TRONG_DUA, "Trồng Dưa Hấu", new SubInput("Cần có hạt dưa để trồng", NUMERIC));
    }

    public void createFormBotQuai(Player pl) {
        createForm(pl, BOTQUAI, "Buff Bot Quái",
                new SubInput("số lượng bot", NUMERIC));
    }

    public void createFormBotBoss(Player pl) {
        createForm(pl, BOTBOSS, "Buff Bot Boss",
                new SubInput("số lượng bot", NUMERIC));
    }

    public void createFormBotItem(Player pl) {
        createForm(pl, BOTITEM, "Buff Bot Item",
                new SubInput("số lượng bot", NUMERIC),
                new SubInput("id item cần bán", NUMERIC),
                new SubInput("id item trao đổi", NUMERIC),
                new SubInput("số lượng yêu cầu trao đổi", NUMERIC));
    }

    public void createFormBotAttackPlayer(Player pl) {
        createForm(pl, BOTATTACKPLAYER, "Buff Bot Tấn Công Người",
                new SubInput("số lượng bot", NUMERIC));
    }

    public static class SubInput {

        private String name;
        private byte typeInput;

        public SubInput(String name, byte typeInput) {
            this.name = name;
            this.typeInput = typeInput;
        }
    }

}
