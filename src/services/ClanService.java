package services;

import data.LocalManager;
import java.util.List;
import static clan.Clan.DEPUTY;
import static clan.Clan.LEADER;
import static clan.Clan.MEMBER;
import item.Item;
import consts.ConstNpc;
import player_system.Template.FlagBag;
import clan.Clan;
import clan.ClanMember;
import clan.ClanMessage;
import consts.ConstAchievement;
import player.Inventory;
import player.Player;
import network.Message;
import consts.ConstTask;
import database.beardev;
import database.PlayerDAO;
import server.Client;
import server.Manager;
import map.service.NpcService;
import utils.Logger;
import utils.Util;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import utils.TimeUtil;

/**
 *
 * @author By beardev
 * 
 */

public class ClanService {

    private static final byte REQUEST_FLAGS_CHOOSE_CREATE_CLAN = 1;
    private static final byte ACCEPT_CREATE_CLAN = 2;
    private static final byte REQUEST_FLAGS_CHOOSE_CHANGE_CLAN = 3;
    private static final byte ACCEPT_CHANGE_INFO_CLAN = 4;

    //clan message
    private static final byte CHAT = 0;
    private static final byte ASK_FOR_PEA = 1;
    private static final byte ASK_FOR_JOIN_CLAN = 2;

    //join clan
    private static final byte ACCEPT_ASK_JOIN_CLAN = 0;
    private static final byte CANCEL_ASK_JOIN_CLAN = 1;

    //clan remote
    private static final byte KICK_OUT = -1;
    private static final byte CAT_CHUC = 2;
    private static final byte PHONG_PHO = 1;
    private static final byte PHONG_PC = 0;

    //clan invite
    private static final byte SEND_INVITE_CLAN = 0;
    private static final byte ACCEPT_JOIN_CLAN = 1;
    private static final long INVITE_TIMEOUT_MS = 60_000L;
    private static final int MAX_DEPUTIES = 3;

    // Pending invites: playerId -> (clanId -> expireAtMs)
    private final ConcurrentHashMap<Long, ConcurrentHashMap<Integer, Long>> pendingInvites = new ConcurrentHashMap<>();
    // Atomically reserved normalized clan names during creation
    private static final Set<String> pendingClanNames = ConcurrentHashMap.newKeySet();
    // Atomically reserved creator player IDs during creation
    private static final Set<Long> pendingClanCreators = ConcurrentHashMap.newKeySet();

    private static ClanService instance;

    private ClanService() {
    }

    public static ClanService gI() {
        if (instance == null) {
            instance = new ClanService();
        }
        return instance;
    }

    public Clan getClanById(int id) throws Exception {
        synchronized (Manager.CLANS) {
            return getClanById(0, Manager.getNumClan() - 1, id);
        }
    }

    private Clan getClanById(int l, int r, int id) throws Exception {
        if (l <= r) {
            int m = (l + r) >>> 1;
            Clan clan;
            try {
                clan = Manager.CLANS.get(m);
            } catch (Exception e) {
                throw new Exception("Không tìm thấy clan id: " + id);
            }
            if (clan.id == id) {
                return clan;
            } else if (clan.id > id) {
                r = m - 1;
            } else {
                l = m + 1;
            }
            return getClanById(l, r, id);
        } else {
            throw new Exception("Không tìm thấy clan id: " + id);
        }
    }

    public List<Clan> getClans(String name) {
        List<Clan> listClan = new ArrayList<>();
        String query = name == null ? "" : name;
        synchronized (Manager.CLANS) {
            int size = Manager.CLANS.size();
            if (size <= 20) {
                for (Clan clan : Manager.CLANS) {
                    if (clan != null && clan.name != null && clan.name.contains(query)) {
                        listClan.add(clan);
                    }
                }
            } else {
                int n = Util.nextInt(0, size - 20);
                for (int i = n; i < size; i++) {
                    Clan clan = Manager.CLANS.get(i);
                    if (clan != null && clan.name != null && clan.name.contains(query)) {
                        listClan.add(clan);
                    }
                    if (listClan.size() >= 20) {
                        break;
                    }
                }
            }
        }

        return listClan;
    }

    public void getClan(Player player, Message msg) {
        try {
            byte action = msg.reader().readByte();
            switch (action) {
                case REQUEST_FLAGS_CHOOSE_CREATE_CLAN:
                    FlagBagService.gI().sendListFlagClan(player);
                    break;
                case ACCEPT_CREATE_CLAN:
                    byte imgId = msg.reader().readByte();
                    String name = msg.reader().readUTF();
                    createClan(player, imgId, name);
                    break;
                case REQUEST_FLAGS_CHOOSE_CHANGE_CLAN:
                    FlagBagService.gI().sendListFlagClan(player);
                    break;
                case ACCEPT_CHANGE_INFO_CLAN:
                    imgId = msg.reader().readByte();
                    String slogan = msg.reader().readUTF();
                    changeInfoClan(player, imgId, slogan);
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();

        }
    }

    public void clanMessage(Player player, Message msg) {
        try {
            byte type = msg.reader().readByte();
            switch (type) {
                case CHAT:
                    chat(player, msg.reader().readUTF());
                    break;
                case ASK_FOR_PEA:
                    askForPea(player);
                    break;
                case ASK_FOR_JOIN_CLAN:
                    askForJoinClan(player, msg.reader().readInt());
                    break;
            }
        } catch (Exception e) {
        }

    }

    //cho đậu
    public void clanDonate(Player plGive, Message msg) {
        Clan clan = plGive.clan;
        if (clan == null) {
            return;
        }
        try {
            ClanMessage cmg = clan.getClanMessage(msg.reader().readInt());
            if (cmg == null || cmg.type != ASK_FOR_PEA) {
                return;
            }
            if (plGive.id == cmg.playerId) {
                Service.gI().sendThongBao(plGive, "Không thể tự cho đậu chính mình");
                return;
            }
            Player onlineReceiver = Client.gI().getPlayer(cmg.playerId);
            boolean isOfflineReceiver = (onlineReceiver == null);
            Player offlineSnapshot = null;
            Player plReceive;
            if (isOfflineReceiver) {
                offlineSnapshot = beardev.loadById(cmg.playerId);
                Player nowOnline = Client.gI().getPlayer(cmg.playerId);
                if (nowOnline != null) {
                    if (offlineSnapshot != null) {
                        offlineSnapshot.dispose();
                        offlineSnapshot = null;
                    }
                    isOfflineReceiver = false;
                    plReceive = nowOnline;
                } else {
                    plReceive = offlineSnapshot;
                }
            } else {
                plReceive = onlineReceiver;
            }
            if (plReceive == null || plGive.inventory == null || plReceive.inventory == null) {
                if (offlineSnapshot != null) {
                    offlineSnapshot.dispose();
                }
                Service.gI().sendThongBao(plGive, "Người chơi hiện không online");
                return;
            }

            try {
                Object lock1 = plGive.id <= plReceive.id ? plGive.inventory : plReceive.inventory;
                Object lock2 = plGive.id <= plReceive.id ? plReceive.inventory : plGive.inventory;

                Item peaCopy = null;
                short peaTemplateId = -1;
                String peaTemplateName = null;
                List<Item.ItemOption> peaOptionsSnapshot = null;
                boolean donated = false;
                boolean receiverLoggedInMidway = false;
                synchronized (lock1) {
                    synchronized (lock2) {
                        synchronized (cmg) {
                            if (plGive.clan != clan || (!isOfflineReceiver && plReceive.clan != clan)) {
                                return;
                            }
                            if (isOfflineReceiver && Client.gI().getPlayer(cmg.playerId) != null) {
                                receiverLoggedInMidway = true;
                            } else if (cmg.type != ASK_FOR_PEA || cmg.receiveDonate >= cmg.maxDonate) {
                                return;
                            } else if (InventoryService.gI().getCountEmptyBag(plReceive) <= 0) {
                                Service.gI().sendThongBao(plGive, "Hành trang người nhận đã đầy");
                                return;
                            } else {
                                Item pea = null;
                                for (Item item : plGive.inventory.itemsBox) {
                                    if (item != null && item.isNotNullItem() && item.template.type == 6 && item.quantity >= 1) {
                                        pea = item;
                                        break;
                                    }
                                }
                                if (pea == null) {
                                    Service.gI().sendThongBao(plGive, "Không tìm thấy đậu trong rương");
                                    return;
                                }
                                peaTemplateId = pea.template.id;
                                peaTemplateName = pea.template.name;
                                peaOptionsSnapshot = new ArrayList<>();
                                if (pea.itemOptions != null) {
                                    for (Item.ItemOption io : pea.itemOptions) {
                                        if (io != null) {
                                            peaOptionsSnapshot.add(new Item.ItemOption(io));
                                        }
                                    }
                                }
                                peaCopy = ItemService.gI().createNewItem(peaTemplateId, 1);
                                peaCopy.itemOptions = new ArrayList<>();
                                for (Item.ItemOption io : peaOptionsSnapshot) {
                                    peaCopy.itemOptions.add(new Item.ItemOption(io));
                                }
                                if (!InventoryService.gI().addItemBag(plReceive, peaCopy)) {
                                    Service.gI().sendThongBao(plGive, "Hành trang người nhận đã đầy");
                                    return;
                                }
                                InventoryService.gI().subQuantityItem(plGive.inventory.itemsBox, pea, 1);
                                cmg.receiveDonate++;
                                donated = true;
                            }
                        }
                    }
                }

                if (receiverLoggedInMidway) {
                    Service.gI().sendThongBao(plGive, "Người nhận vừa đăng nhập, vui lòng thử lại");
                    return;
                }

                if (donated && peaTemplateId != -1) {
                    boolean deliverySucceeded = true;
                    if (!isOfflineReceiver) {
                        InventoryService.gI().sendItemBags(plReceive);
                        Service.gI().sendThongBao(plReceive, plGive.name + " đã cho bạn " + peaTemplateName);
                    } else {
                        Player lateOnline = Client.gI().getPlayer(cmg.playerId);
                        if (lateOnline == null) {
                            plReceive.notify = plGive.name + " đã cho bạn " + peaTemplateName;
                            PlayerDAO.updatePlayer(plReceive);
                        } else {
                            Item latePea = ItemService.gI().createNewItem(peaTemplateId, 1);
                            latePea.itemOptions = new ArrayList<>();
                            for (Item.ItemOption io : peaOptionsSnapshot) {
                                latePea.itemOptions.add(new Item.ItemOption(io));
                            }
                            boolean deliveredOnline = false;
                            if (lateOnline.inventory != null) {
                                synchronized (lateOnline.inventory) {
                                    deliveredOnline = InventoryService.gI().addItemBag(lateOnline, latePea);
                                }
                            }
                            if (deliveredOnline) {
                                InventoryService.gI().sendItemBags(lateOnline);
                                Service.gI().sendThongBao(lateOnline, plGive.name + " đã cho bạn " + peaTemplateName);
                            } else {
                                Item refundPea = ItemService.gI().createNewItem(peaTemplateId, 1);
                                refundPea.itemOptions = new ArrayList<>();
                                for (Item.ItemOption io : peaOptionsSnapshot) {
                                    refundPea.itemOptions.add(new Item.ItemOption(io));
                                }
                                boolean refundedToBox;
                                boolean refundedToBag = false;
                                synchronized (plGive.inventory) {
                                    refundedToBox = InventoryService.gI().addItemBox(plGive, refundPea);
                                    if (!refundedToBox) {
                                        Item bagRefundPea = ItemService.gI().createNewItem(peaTemplateId, 1);
                                        bagRefundPea.itemOptions = new ArrayList<>();
                                        for (Item.ItemOption io : peaOptionsSnapshot) {
                                            bagRefundPea.itemOptions.add(new Item.ItemOption(io));
                                        }
                                        refundedToBag = InventoryService.gI().addItemBag(plGive, bagRefundPea);
                                    }
                                }
                                synchronized (cmg) {
                                    if (cmg.receiveDonate > 0) {
                                        cmg.receiveDonate--;
                                    }
                                }
                                InventoryService.gI().sendItemBox(plGive);
                                if (refundedToBag) {
                                    InventoryService.gI().sendItemBags(plGive);
                                }
                                clan.sendMessageClan(cmg);
                                if (refundedToBox || refundedToBag) {
                                    Service.gI().sendThongBao(plGive,
                                            "Người nhận vừa đăng nhập và đầy hành trang, đã hoàn lại đậu"
                                                    + (refundedToBag ? " vào hành trang" : ""));
                                } else {
                                    Logger.warning("ClanService.clanDonate: failed to refund pea templateId="
                                            + peaTemplateId + " for giver id=" + plGive.id + " (" + plGive.name + ")");
                                    Service.gI().sendThongBao(plGive,
                                            "Người nhận vừa đăng nhập và đầy hành trang, nhưng không thể tự động hoàn đậu (rương và hành trang đều đầy). Vui lòng kiểm tra lại hoặc liên hệ admin!");
                                }
                                deliverySucceeded = false;
                            }
                        }
                    }
                    if (deliverySucceeded) {
                        synchronized (clan) {
                            ClanMember cmGive = clan.getClanMember((int) plGive.id);
                            if (cmGive != null) {
                                cmGive.donate++;
                            }
                            ClanMember cmReceive = clan.getClanMember(cmg.playerId);
                            if (cmReceive != null) {
                                cmReceive.receiveDonate++;
                            }
                        }
                        InventoryService.gI().sendItemBox(plGive);
                        clan.sendMessageClan(cmg);
                        AchievementService.gI().checkDoneTask(plGive, ConstAchievement.HO_TRO_DONG_DOI);
                    }
                }
            } finally {
                if (offlineSnapshot != null) {
                    offlineSnapshot.dispose();
                }
            }
        } catch (Exception e) {
            Logger.logException(ClanService.class, e, "clanDonate");
        }
    }

    public void joinClan(Player player, Message msg) {
        try {
            int clanMessageId = msg.reader().readInt();
            byte action = msg.reader().readByte();
            switch (action) {
                case ACCEPT_ASK_JOIN_CLAN:
                    acceptAskJoinClan(player, clanMessageId);
                    break;
                case CANCEL_ASK_JOIN_CLAN:
                    cancelAskJoinClan(player, clanMessageId);
                    break;
            }
        } catch (Exception e) {
        }

    }

    public void clanRemote(Player player, Message msg) {
        try {
            int playerId = msg.reader().readInt();
            byte role = msg.reader().readByte();
            switch (role) {
                case CAT_CHUC:
                    catChuc(player, playerId);
                    break;
                case KICK_OUT:
                    kickOut(player, playerId);
                    break;
                case PHONG_PHO:
                    phongPho(player, playerId);
                    break;
                case PHONG_PC:
                    showMenuNhuongPc(player, playerId);
                    break;
            }

        } catch (Exception e) {
        }
    }

    public void clanInvite(Player player, Message msg) {
        try {
            byte action = msg.reader().readByte();
            switch (action) {
                case SEND_INVITE_CLAN:
                    sendInviteClan(player, msg.reader().readInt());
                    break;
                case ACCEPT_JOIN_CLAN:
                    acceptJoinClan(player, msg.reader().readInt());
                    break;
            }
        } catch (Exception e) {
        }

    }

    //--------------------------------------------------------------------------
    /**
     * Mời vào bang
     */
    private void sendInviteClan(Player player, int playerId) {
        Player pl = Client.gI().getPlayer(playerId);
        if (pl != null && player.clan != null && (player.clan.isLeader(player) || player.clan.isDeputy(player))) {
            if (player.clan.getCurrMembers() < player.clan.maxMember) {
                if (TaskService.gI().getIdTask(pl) < ConstTask.TASK_10_0) {
                    Service.gI().sendThongBao(player, pl.name + " chưa thể vào bang lúc này");
                    return;
                }
                if (pl.clan != null) {
                    Service.gI().sendThongBao(player, pl.name + " đang ở trong bang nào đó, không thể mời");
                    return;
                }
                if (pl.idMark.isHoldBlackBall()) {
                    Service.gI().sendThongBao(player, pl.name + " đang giữ ngọc rồng sao đen, không thể mời");
                    return;
                }
                long now = System.currentTimeMillis();
                ConcurrentHashMap<Integer, Long> invites = pendingInvites.computeIfAbsent(pl.id, k -> new ConcurrentHashMap<>());
                invites.entrySet().removeIf(entry -> entry.getValue() < now);
                invites.put(player.clan.id, now + INVITE_TIMEOUT_MS);
                Service.gI().sendThongBao(player, "Đã gửi lời mời đến " + pl.name);
                Message msg;
                try {
                    msg = new Message(-57);
                    msg.writer().writeUTF(player.name + " mời bạn vào bang " + player.clan.name);
                    msg.writer().writeInt(player.clan.id);
                    msg.writer().writeInt(758435); //code
                    pl.sendMessage(msg);
                    msg.cleanup();
                } catch (Exception e) {
                }
            } else {
                Service.gI().sendThongBao(player, "Bang đã đủ thành viên, không thể mời thêm.");
            }
        }
    }

    /**
     * Đồng ý mời vào bang
     */
    private void acceptJoinClan(Player player, int clanId) {
        try {
            ConcurrentHashMap<Integer, Long> invites = pendingInvites.get(player.id);
            Long expireAt = invites != null ? invites.remove(clanId) : null;
            if (invites != null && invites.isEmpty()) {
                pendingInvites.remove(player.id, invites);
            }
            if (expireAt == null || expireAt < System.currentTimeMillis()) {
                Service.gI().sendThongBao(player, "Lời mời vào bang đã hết hạn hoặc không hợp lệ");
                return;
            }
            if (TaskService.gI().getIdTask(player) < ConstTask.TASK_10_0) {
                Service.gI().sendThongBao(player, "Bạn chưa thể vào bang lúc này");
                return;
            }
            if (player.idMark.isHoldBlackBall()) {
                Service.gI().sendThongBao(player, "Bạn đang giữ ngọc rồng sao đen, không thể vào bang lúc này");
                return;
            }
            if (player.clan == null) {
                Clan clan = getClanById(clanId);
                boolean joined = false;
                if (clan != null) {
                    synchronized (clan) {
                        if (player.clan == null && clan.getCurrMembers() < clan.maxMember) {
                            clan.addClanMember(player, Clan.MEMBER);
                            clan.addMemberOnline(player);
                            player.clan = clan;
                            joined = true;
                        }
                    }
                }
                if (joined) {
                    pendingInvites.remove(player.id);
                    clan.sendMyClanForAllMember();
                    this.sendClanId(player);
                    Service.gI().sendFlagBag(player);
                    Service.gI().sendThongBao(player, "Bạn đã gia nhập bang: " + clan.name);
                    ItemTimeService.gI().sendTextDoanhTrai(player);
                    checkDoneTaskJoinClan(clan);
                    clan.update();
                } else {
                    Service.gI().sendThongBao(player, "Bang đã đủ thành viên không thể gia nhập");
                }
            } else {
                pendingInvites.remove(player.id);
                Service.gI().sendThongBao(player, "Không thể thực hiện");
            }
        } catch (Exception ex) {
            Service.gI().sendThongBao(player, ex.getMessage());
        }
    }

    /**
     * Chấp nhận xin vào bang
     */
    private void acceptAskJoinClan(Player player, int clanMessageId) {
        Clan clan = player.clan;
        if (clan != null && clan.isLeader(player)) {
            ClanMessage cmg = clan.getClanMessage(clanMessageId);
            if (cmg == null || cmg.type != ASK_FOR_JOIN_CLAN) {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
                return;
            }
            int plxinvao;
            synchronized (cmg) {
                if (cmg.type != ASK_FOR_JOIN_CLAN) {
                    Service.gI().sendThongBao(player, "Không thể thực hiện");
                    return;
                }
                plxinvao = cmg.playerId;
                cmg.type = 0;
                cmg.role = Clan.LEADER;
                cmg.playerId = (int) player.id;
                cmg.playerName = player.name;
                cmg.isNewMessage = 0;
                cmg.color = ClanMessage.RED;
            }

            Player pl = Client.gI().getPlayer(plxinvao);
            boolean isOnline = (pl != null);
            Player offlineSnapshot = null;
            //lấy info player đã offline
            if (pl == null) {
                offlineSnapshot = beardev.loadById(plxinvao);
                Player nowOnline = Client.gI().getPlayer(plxinvao);
                if (nowOnline != null) {
                    if (offlineSnapshot != null) {
                        offlineSnapshot.dispose();
                        offlineSnapshot = null;
                    }
                    pl = nowOnline;
                    isOnline = true;
                } else {
                    pl = offlineSnapshot;
                }
            }
            if (pl != null) {
                if (isOnline && pl.idMark != null && pl.idMark.isHoldBlackBall()) {
                    synchronized (cmg) {
                        cmg.text = pl.name + " đang mang ngọc rồng sao đen.";
                    }
                    Service.gI().sendThongBao(player, pl.name + " đang mang ngọc rồng sao đen, không thể chấp nhận vào bang");
                    clan.sendMyClanForAllMember();
                    return;
                }
                boolean joined = false;
                boolean alreadyInThisClan = false;
                boolean alreadyInOtherClan = false;
                boolean holdBlackBall = false;
                ClanMember addedMember = null;
                synchronized (clan) {
                    if (!isOnline) {
                        Player recheckOnline = Client.gI().getPlayer(plxinvao);
                        if (recheckOnline != null) {
                            pl = recheckOnline;
                            isOnline = true;
                        }
                    }
                    if (isOnline && pl.idMark != null && pl.idMark.isHoldBlackBall()) {
                        holdBlackBall = true;
                    } else {
                        for (ClanMember cm : clan.members) {
                            if (cm.id == plxinvao) {
                                alreadyInThisClan = true;
                                break;
                            }
                        }
                        if (!alreadyInThisClan) {
                            if (pl.clan != null) {
                                alreadyInOtherClan = true;
                            } else if (clan.getCurrMembers() < clan.maxMember) {
                                clan.addClanMember(pl, Clan.MEMBER);
                                addedMember = clan.getClanMember(plxinvao);
                                if (isOnline) {
                                    clan.addMemberOnline(pl);
                                }
                                pl.clan = clan;
                                joined = true;
                            }
                        }
                    }
                }
                if (joined) {
                    synchronized (cmg) {
                        cmg.text = "Chấp nhận " + pl.name + " vào bang.";
                    }
                    if (isOnline) {
                        this.sendClanId(pl);
                        Service.gI().sendFlagBag(pl);
                        ItemTimeService.gI().sendTextDoanhTrai(pl);
                        Service.gI().sendThongBao(pl, "Bạn đã gia nhập bang: " + clan.name);
                    } else if (pl.isOffline) {
                        Player lateOnline = Client.gI().getPlayer(plxinvao);
                        if (lateOnline == null) {
                            pl.notify = "Bạn đã gia nhập bang: " + clan.name;
                            PlayerDAO.updatePlayer(pl);
                        } else {
                            boolean attachedLate = false;
                            boolean lateHoldBlackBall = false;
                            synchronized (clan) {
                                if (lateOnline.idMark != null && lateOnline.idMark.isHoldBlackBall()) {
                                    lateHoldBlackBall = true;
                                    if (addedMember != null) {
                                        clan.removeClanMember(addedMember);
                                    }
                                } else if (lateOnline.clan == null) {
                                    lateOnline.clan = clan;
                                    lateOnline.clanMember = addedMember != null ? addedMember : clan.getClanMember(plxinvao);
                                    clan.addMemberOnline(lateOnline);
                                    attachedLate = true;
                                } else if (addedMember != null) {
                                    clan.removeClanMember(addedMember);
                                }
                            }
                            if (attachedLate) {
                                this.sendClanId(lateOnline);
                                Service.gI().sendFlagBag(lateOnline);
                                ItemTimeService.gI().sendTextDoanhTrai(lateOnline);
                                Service.gI().sendThongBao(lateOnline, "Bạn đã gia nhập bang: " + clan.name);
                            } else if (lateHoldBlackBall) {
                                synchronized (cmg) {
                                    cmg.text = lateOnline.name + " đang mang ngọc rồng sao đen.";
                                }
                                Service.gI().sendThongBao(player, lateOnline.name + " đang mang ngọc rồng sao đen, không thể chấp nhận vào bang");
                            } else {
                                synchronized (cmg) {
                                    cmg.text = lateOnline.name + " đã vào bang nào khác.";
                                }
                            }
                        }
                    }
                    checkDoneTaskJoinClan(clan);
                    clan.update();
                } else if (holdBlackBall) {
                    synchronized (cmg) {
                        cmg.text = pl.name + " đang mang ngọc rồng sao đen.";
                    }
                    Service.gI().sendThongBao(player, pl.name + " đang mang ngọc rồng sao đen, không thể chấp nhận vào bang");
                } else if (alreadyInThisClan) {
                    synchronized (cmg) {
                        cmg.text = pl.name + " đã ở trong bang.";
                    }
                } else if (alreadyInOtherClan) {
                    synchronized (cmg) {
                        cmg.text = pl.name + " đã vào bang nào khác.";
                    }
                } else {
                    synchronized (cmg) {
                        cmg.text = "Bang đã đủ thành viên.";
                    }
                    Service.gI().sendThongBao(player, "Bang đã đủ thành viên.");
                }
                if (offlineSnapshot != null) {
                    offlineSnapshot.dispose();
                }
            } else {
                synchronized (cmg) {
                    cmg.text = "Không tìm thấy người chơi";
                }
            }
            clan.sendMyClanForAllMember();
        }
    }

    /**
     * Từ chối xin vào bang
     */
    private void cancelAskJoinClan(Player player, int clanMessageId) {
        Clan clan = player.clan;
        if (clan != null && clan.isLeader(player)) {
            ClanMessage cmg = clan.getClanMessage(clanMessageId);
            if (cmg != null && cmg.type == ASK_FOR_JOIN_CLAN) {
                int applicantId;
                String applicantName;
                synchronized (cmg) {
                    if (cmg.type != ASK_FOR_JOIN_CLAN) {
                        return;
                    }
                    applicantId = cmg.playerId;
                    applicantName = cmg.playerName;
                    cmg.type = 0;
                    cmg.role = Clan.LEADER;
                    cmg.playerId = (int) player.id;
                    cmg.playerName = player.name;
                    cmg.isNewMessage = 0;
                    cmg.color = ClanMessage.RED;
                    cmg.text = "Từ chối " + applicantName + " vào bang.";
                }
                Player newMember = Client.gI().getPlayer(applicantId);
                if (newMember != null) {
                    if (newMember.clan != null) {
                        synchronized (cmg) {
                            cmg.text = newMember.name + " đã vào bang nào khác.";
                        }
                    } else {
                        Service.gI().sendThongBao(newMember, "Bạn đã bị từ chối từ bang: " + clan.name);
                    }
                }
                clan.sendMyClanForAllMember();
            }
        }
    }

    /**
     * Xin đậu
     */
    private void askForPea(Player player) {
        Clan clan = player.clan;
        if (clan != null) {
            ClanMember cm = clan.getClanMember((int) player.id);
            if (cm != null) {
                if ((cm.timeAskPea + 1000 * 60 * 5) < System.currentTimeMillis()) {
                    cm.timeAskPea = System.currentTimeMillis();
                    ClanMessage cmg = new ClanMessage(clan);
                    cmg.type = 1;
                    cmg.playerId = cm.id;
                    cmg.playerName = cm.name;
                    cmg.role = cm.role;
                    cmg.receiveDonate = 0;
                    cmg.maxDonate = 5;
                    clan.addClanMessage(cmg);
                    clan.sendMessageClan(cmg);
                } else {
                    Service.gI().sendThongBao(player, "Vui lòng chờ " + TimeUtil.getTimeLeft(cm.timeAskPea, 60 * 5) + " nữa để xin tiếp.");
                }
            }
        }
    }

    /**
     * Xin vào bang
     */
    private void askForJoinClan(Player player, int clanId) {
        try {
            if (TaskService.gI().getIdTask(player) < ConstTask.TASK_10_0) {
                Service.gI().sendThongBao(player, "Bạn chưa thể vào bang lúc này");
                return;
            }
            if (player.clan == null) {
                Clan clan = getClanById(clanId);
                if (clan != null) {
                    boolean isMeInClan = false;
                    boolean asked = false;
                    ClanMessage cmg = null;
                    synchronized (clan) {
                        for (ClanMember cm : clan.members) {
                            if (cm.id == player.id) {
                                isMeInClan = true;
                                break;
                            }
                        }
                        if (!isMeInClan) {
                            for (ClanMessage c : clan.getCurrClanMessages()) {
                                if (c.type == 2 && c.playerId == (int) player.id
                                        && c.role == -1) {
                                    asked = true;
                                    break;
                                }
                            }
                            if (!asked) {
                                cmg = new ClanMessage(clan);
                                cmg.type = 2;
                                cmg.playerId = (int) player.id;
                                cmg.playerName = player.name;
                                cmg.playerPower = player.nPoint != null ? player.nPoint.power : 0;
                                cmg.role = -1;
                                clan.addClanMessage(cmg);
                            }
                        }
                    }
                    if (!isMeInClan) {
                        if (cmg != null) {
                            clan.sendMessageClan(cmg);
                        }
                    } else {
                        Service.gI().sendThongBao(player, "Không thể thực hiện");
                    }
                }
            } else {
                Service.gI().sendThongBao(player, "Không thể thực hiện");
            }
        } catch (Exception ex) {
            Service.gI().sendThongBao(player, ex.getMessage());
        }
    }

    /**
     * Đổi thông tin clan (cờ, khẩu hiệu)
     */
    private void changeInfoClan(Player player, byte imgId, String slogan) {
        if (!slogan.equals("")) {
            changeSlogan(player, slogan);
        } else {
            changeFlag(player, imgId);
        }
    }

    /**
     * Tạo clan mới
     */
    private void createClan(Player player, byte imgId, String name) {
        if (player == null || player.inventory == null || player.clan != null) {
            return;
        }
        if (TaskService.gI().getIdTask(player) < ConstTask.TASK_10_0) {
            Service.gI().sendThongBao(player, "Bạn chưa thể lập bang lúc này");
            return;
        }
        if (name == null) {
            Service.gI().sendThongBao(player, "Tên bang hội không hợp lệ");
            return;
        }
        name = name.trim();
        if (name.isEmpty()) {
            Service.gI().sendThongBao(player, "Tên bang hội không được để trống");
            return;
        }
        if (name.length() > 30) {
            Service.gI().sendThongBao(player, "Tên bang hội không được quá 30 ký tự");
            return;
        }
        String normalizedName = name.toLowerCase(Locale.ROOT);
        if (!pendingClanCreators.add(player.id)) {
            Service.gI().sendThongBao(player, "Bạn đang tạo bang hội, vui lòng chờ giây lát");
            return;
        }
        if (!pendingClanNames.add(normalizedName)) {
            pendingClanCreators.remove(player.id);
            Service.gI().sendThongBao(player, "Tên bang hội đang được tạo, vui lòng thử lại");
            return;
        }
        try {
            synchronized (Manager.CLANS) {
                for (Clan existing : Manager.CLANS) {
                    if (existing != null && existing.name != null && existing.name.equalsIgnoreCase(name)) {
                        Service.gI().sendThongBao(player, "Tên bang hội đã tồn tại");
                        return;
                    }
                }
            }
            FlagBag flagBag = FlagBagService.gI().getFlagBag(imgId);
            if (flagBag == null) {
                return;
            }
            long goldCost = flagBag.gold > 0 ? flagBag.gold : 0;
            int gemCost = flagBag.gem > 0 ? flagBag.gem : 0;
            boolean charged = false;
            long missingGold = 0;
            int missingGem = 0;
            synchronized (player.inventory) {
                if (player.clan != null) {
                    return;
                }
                if (goldCost > 0 && player.inventory.gold < goldCost) {
                    missingGold = goldCost - player.inventory.gold;
                } else if (gemCost > 0 && player.inventory.gem < gemCost) {
                    missingGem = gemCost - player.inventory.gem;
                } else {
                    if (goldCost > 0) {
                        player.inventory.gold -= goldCost;
                    }
                    if (gemCost > 0) {
                        player.inventory.gem -= gemCost;
                    }
                    charged = true;
                }
            }
            if (!charged) {
                if (missingGold > 0) {
                    Service.gI().sendThongBao(player, "Bạn không đủ vàng, còn thiếu "
                            + Util.numberToMoney(missingGold) + " vàng");
                } else if (missingGem > 0) {
                    Service.gI().sendThongBao(player, "Bạn không đủ ngọc, còn thiếu "
                            + missingGem + " ngọc");
                }
                return;
            }

            Clan clan = new Clan();
            clan.imgId = imgId;
            clan.name = name;
            clan.addClanMember(player, Clan.LEADER);
            clan.addMemberOnline(player);

            if (!insertClanRow(clan)) {
                player.clanMember = null;
                synchronized (player.inventory) {
                    if (goldCost > 0) {
                        long refundGold = player.inventory.gold + goldCost;
                        player.inventory.gold = refundGold < 0 || refundGold > Inventory.LIMIT_GOLD ? Inventory.LIMIT_GOLD : refundGold;
                    }
                    if (gemCost > 0) {
                        long refundGem = (long) player.inventory.gem + (long) gemCost;
                        player.inventory.gem = (int) Math.min(Integer.MAX_VALUE, refundGem);
                    }
                }
                PlayerService.gI().sendInfoHpMpMoney(player);
                Service.gI().sendThongBao(player, "Không thể tạo bang lúc này, vui lòng thử lại");
                return;
            }

            synchronized (Manager.CLANS) {
                Manager.addClan(clan);
                Manager.CLANS.sort(Comparator.comparingInt(c -> c.id));
            }
            synchronized (clan) {
                if (player.clan == null) {
                    player.clan = clan;
                }
            }

            PlayerService.gI().sendInfoHpMpMoney(player);
            Service.gI().sendFlagBag(player);
            sendMyClan(player);
            Service.gI().sendThongBao(player, "Chúc mừng bạn đã tạo bang thành công.");
        } finally {
            pendingClanNames.remove(normalizedName);
            pendingClanCreators.remove(player.id);
        }
    }

    private boolean insertClanRow(Clan clan) {
        JSONArray dataArray = new JSONArray();
        JSONObject dataObject = new JSONObject();
        for (ClanMember cm : clan.members) {
            dataObject.put("id", cm.id);
            dataObject.put("name", cm.name);
            dataObject.put("head", cm.head);
            dataObject.put("body", cm.body);
            dataObject.put("leg", cm.leg);
            dataObject.put("role", cm.role);
            dataObject.put("donate", cm.donate);
            dataObject.put("receive_donate", cm.receiveDonate);
            dataObject.put("member_point", cm.memberPoint);
            dataObject.put("clan_point", cm.clanPoint);
            dataObject.put("join_time", cm.joinTime);
            dataObject.put("ask_pea_time", cm.timeAskPea);
            dataObject.put("power", cm.powerPoint);
            dataArray.add(dataObject.toJSONString());
            dataObject.clear();
        }
        String member = dataArray.toJSONString();
        dataArray.clear();
        String topBanDoKhoBau = "[" + clan.levelDoneBanDoKhoBau + "," + clan.thoiGianHoanThanhBDKB + "]";
        String thongTinLeader = clan.buildLeaderJson();
        String top = dataArray.toJSONString();

        try (Connection con = LocalManager.getConnection();
             PreparedStatement ps = con.prepareStatement("insert into clan (id, name, name_2, slogan, img_id, power_point, max_member, clan_point, level, members, tops, thanhTichBDKB, thongTinLeader) "
                     + "values (?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
            ps.setInt(1, clan.id);
            ps.setString(2, clan.name);
            ps.setString(3, clan.name2);
            ps.setString(4, clan.slogan);
            ps.setInt(5, clan.imgId);
            ps.setLong(6, clan.powerPoint);
            ps.setByte(7, clan.maxMember);
            ps.setInt(8, clan.capsuleClan);
            ps.setInt(9, clan.level);
            ps.setString(10, member);
            ps.setString(11, top);
            ps.setString(12, topBanDoKhoBau);
            ps.setString(13, thongTinLeader);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            Logger.logException(ClanService.class, e, "Có lỗi khi insert clan vào db");
            return false;
        }
    }

    //danh sách clan
    public void sendListClan(Player player, String name) {
        Message msg;
        try {
            List<Clan> clans = getClans(name);
            msg = new Message(-47);
            msg.writer().writeByte(clans.size());
            for (Clan clan : clans) {
                msg.writer().writeInt(clan.id);
                msg.writer().writeUTF(clan.name);
                msg.writer().writeUTF(clan.slogan);
                msg.writer().writeByte(clan.imgId);
                msg.writer().writeUTF(String.valueOf(clan.powerPoint));
                ClanMember leader = clan.getLeader();
                msg.writer().writeUTF(leader != null ? leader.name : "");
                msg.writer().writeByte(clan.getCurrMembers());
                msg.writer().writeByte(clan.maxMember);
                msg.writer().writeInt(clan.createTime);
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {

        }
    }

    public void sendListMemberClan(Player player, int clanId) {
        try {
            Clan clan = getClanById(clanId);
            if (clan != null) {
                clan.reloadClanMember();
                Message msg;
                try {
                    msg = new Message(-50);
                    msg.writer().writeByte(clan.getCurrMembers());
                    for (ClanMember cm : clan.getMembers()) {
                        msg.writer().writeInt((int) cm.id);
                        msg.writer().writeShort(cm.head);
                        msg.writer().writeShort(-1);
                        msg.writer().writeShort(cm.leg);
                        msg.writer().writeShort(cm.body);
                        msg.writer().writeUTF(cm.name);
                        msg.writer().writeByte(cm.role);
                        msg.writer().writeUTF(Util.numberToMoney(cm.powerPoint));
                        msg.writer().writeInt(cm.donate);
                        msg.writer().writeInt(cm.receiveDonate);
                        msg.writer().writeInt(cm.clanPoint);
                        msg.writer().writeInt(cm.joinTime);
                    }
                    player.sendMessage(msg);
                    msg.cleanup();
                } catch (Exception e) {
                    Service.gI().sendThongBao(player, e.getMessage());
                }
            }
        } catch (Exception ex) {
            Service.gI().sendThongBao(player, ex.getMessage());

        }
    }

    public void sendMyClan(Player player) {
        Message msg;
        try {
            msg = new Message(-53);
            if (player.clan == null) {
                msg.writer().writeInt(-1);
            } else {
                msg.writer().writeInt(player.clan.id);
                msg.writer().writeUTF(player.clan.name);
                msg.writer().writeUTF(player.clan.slogan);
                msg.writer().writeByte(player.clan.imgId);
                msg.writer().writeUTF(String.valueOf(player.clan.powerPoint));
                ClanMember leader = player.clan.getLeader();
                msg.writer().writeUTF(leader != null ? leader.name : "");
                msg.writer().writeByte(player.clan.getCurrMembers());
                msg.writer().writeByte(player.clan.maxMember);
                msg.writer().writeByte(player.clan.getRole(player));
                msg.writer().writeInt((int) player.clan.capsuleClan);
                msg.writer().writeByte(player.clan.level);
                for (ClanMember cm : player.clan.getMembers()) {
                    Player pl = Client.gI().getPlayer(cm.id);
                    if (pl != null) {
                        cm.powerPoint = pl.nPoint.power;
                    }
                    msg.writer().writeInt(cm.id);
                    msg.writer().writeShort(cm.head);
                    msg.writer().writeShort(-1);
                    msg.writer().writeShort(cm.leg);
                    msg.writer().writeShort(cm.body);
                    msg.writer().writeUTF(cm.name);
                    msg.writer().writeByte(cm.role);
                    msg.writer().writeUTF(Util.numberToMoney(cm.powerPoint));
                    msg.writer().writeInt(cm.donate);
                    msg.writer().writeInt(cm.receiveDonate);
                    msg.writer().writeInt(cm.clanPoint);
                    msg.writer().writeInt(cm.memberPoint);
                    msg.writer().writeInt(cm.joinTime);
                }
                List<ClanMessage> clanMessages = player.clan.getCurrClanMessages();
                msg.writer().writeByte(clanMessages.size());
                for (ClanMessage cmg : clanMessages) {
                    msg.writer().writeByte(cmg.type);
                    msg.writer().writeInt(cmg.id);
                    msg.writer().writeInt(cmg.playerId);
                    if (cmg.type == 2) {
                        msg.writer().writeUTF(cmg.playerName + " (" + Util.numberToMoney(cmg.playerPower) + ")");
                    } else {
                        msg.writer().writeUTF(cmg.playerName);
                    }
                    msg.writer().writeByte(cmg.role);
                    msg.writer().writeInt(cmg.time);
                    if (cmg.type == 0) {
                        String text = cmg.text;
                        msg.writer().writeUTF(text == null ? "" : text);
                        msg.writer().writeByte(cmg.color);
                    } else if (cmg.type == 1) {
                        msg.writer().writeByte(cmg.receiveDonate);
                        msg.writer().writeByte(cmg.maxDonate);
                        msg.writer().writeByte(cmg.isNewMessage);
                    }
                }
            }
            player.sendMessage(msg);
            msg.cleanup();
        } catch (Exception e) {
            Clan c = player != null ? player.clan : null;
            Logger.logException(ClanService.class, e, "Lỗi send my clan " + (c != null ? (c.name + " - " + c.id) : "null"));
        }
    }

    public void sendClanId(Player player) {
        Message msg;
        try {
            msg = new Message(-61);
            msg.writer().writeInt((int) player.id);
            if (player.clan == null) {
                msg.writer().writeInt(-1);
            } else {
                msg.writer().writeInt(player.clan.id);
            }
            Service.gI().sendMessAllPlayerInMap(player, msg);
            msg.cleanup();
        } catch (Exception e) {
        }
    }

    public void showMenuLeaveClan(Player player) {
        NpcService.gI().createMenuConMeo(player, ConstNpc.CONFIRM_LEAVE_CLAN,
                -1, "Bạn có chắc chắn rời bang hội không?", "OK", "Từ chối");

    }

    public void showMenuNhuongPc(Player player, int playerId) {
        if (player.clan != null && player.clan.isLeader(player)) {
            ClanMember cm = player.clan.getClanMember(playerId);
            if (cm != null) {
                NpcService.gI().createMenuConMeo(player, ConstNpc.CONFIRM_NHUONG_PC, -1,
                        "Bạn có đồng ý nhường chức bang chủ cho " + cm.name + " ?", new String[]{"Đồng ý", "Từ chối"}, playerId);
            }
        }
    }

    public void changeSlogan(Player player, String slogan) {
        if (slogan.length() > 250) {
            slogan = slogan.substring(0, 250);
        }
        Clan clan = player.clan;
        if (clan != null && clan.isLeader(player)) {
            clan.slogan = slogan;
            clan.sendMyClanForAllMember();
            clan.update();
        }
    }

    public void changeFlag(Player player, int imgId) {
        if (player == null || player.inventory == null) {
            return;
        }
        Clan clan = player.clan;
        if (clan == null) {
            return;
        }
        FlagBag flagBag = FlagBagService.gI().getFlagBag(imgId);
        if (flagBag == null) {
            return;
        }
        long goldCost = flagBag.gold > 0 ? flagBag.gold : 0;
        int gemCost = flagBag.gem > 0 ? flagBag.gem : 0;
        long missingGold = 0;
        int missingGem = 0;
        boolean changed = false;
        synchronized (clan) {
            synchronized (player.inventory) {
                if (player.clan != clan || !clan.isLeader(player) || imgId == clan.imgId) {
                    return;
                }
                if (goldCost > 0 && player.inventory.gold < goldCost) {
                    missingGold = goldCost - player.inventory.gold;
                } else if (gemCost > 0 && player.inventory.gem < gemCost) {
                    missingGem = gemCost - player.inventory.gem;
                } else {
                    if (goldCost > 0) {
                        player.inventory.gold -= goldCost;
                    }
                    if (gemCost > 0) {
                        player.inventory.gem -= gemCost;
                    }
                    clan.imgId = imgId;
                    changed = true;
                }
            }
        }
        if (missingGold > 0) {
            Service.gI().sendThongBao(player, "Bạn không đủ vàng, còn thiếu "
                    + Util.numberToMoney(missingGold) + " vàng");
            return;
        }
        if (missingGem > 0) {
            Service.gI().sendThongBao(player, "Bạn không đủ ngọc, còn thiếu "
                    + missingGem + " ngọc");
            return;
        }
        if (changed) {
            PlayerService.gI().sendInfoHpMpMoney(player);
            clan.sendFlagBagForAllMember();
            clan.update();
        }
    }

    //Rời khỏi bang
    public void leaveClan(Player player) {
        if (player == null) {
            return;
        }
        Clan clan = player.clan;
        if (clan == null) {
            return;
        }
        boolean isLeader = false;
        ClanMessage cmg = null;
        synchronized (clan) {
            if (player.clan != clan) {
                return;
            }
            ClanMember cm = clan.getClanMember((int) player.id);
            if (cm == null) {
                return;
            }
            if (clan.isLeader(player)) {
                isLeader = true;
            } else {
                cmg = new ClanMessage(clan);
                cmg.type = 0;
                cmg.role = clan.getRole(player);
                cmg.playerId = (int) player.id;
                cmg.playerName = player.name;
                cmg.text = player.name + " đã rời bang.";
                cmg.color = ClanMessage.RED;
                clan.removeClanMember(cm);
                clan.removeMemberOnline(cm, player);
                cm.clan = null;
                player.clan = null;
                player.clanMember = null;
            }
        }
        if (isLeader) {
            Service.gI().sendThongBao(player, "Phải nhường chức bang chủ trước khi rời");
            return;
        }
        if (cmg != null) {
            ClanService.gI().sendMyClan(player);
            ClanService.gI().sendClanId(player);
            Service.gI().sendFlagBag(player);
            ItemTimeService.gI().removeTextDoanhTrai(player);
            clan.sendMyClanForAllMember();
            clan.addClanMessage(cmg);
            clan.sendMessageClan(cmg);
            clan.update();
        }
    }

    //Cắt chức
    public void catChuc(Player player, int memberId) {
        if (player == null) {
            return;
        }
        Clan clan = player.clan;
        if (clan == null) {
            return;
        }
        ClanMessage cmg = null;
        synchronized (clan) {
            if (player.clan != clan || !clan.isLeader(player)) {
                return;
            }
            ClanMember cm = clan.getClanMember(memberId);
            ClanMember leader = clan.getLeader();
            if (cm == null || leader == null || cm.role != DEPUTY) {
                return;
            }
            cmg = new ClanMessage(clan);
            cmg.type = 0;
            cmg.role = leader.role;
            cmg.playerId = leader.id;
            cmg.playerName = leader.name;
            cmg.text = "Cắt chức phó bang của " + cm.name;
            cmg.color = ClanMessage.RED;
            cm.role = MEMBER;
        }
        clan.sendMyClanForAllMember();
        clan.addClanMessage(cmg);
        clan.sendMessageClan(cmg);
        clan.update();
    }

    //Đuổi khỏi bang
    public void kickOut(Player player, int memberId) {
        if (player == null) {
            return;
        }
        Clan clan = player.clan;
        if (clan == null) {
            return;
        }
        if (memberId == player.id) {
            Service.gI().sendThongBao(player, "Không thể tự đuổi chính mình");
            return;
        }
        Player plKicked = Client.gI().getPlayer(memberId);
        ClanMessage cmg = null;
        ClanMember removedCm = null;
        boolean kickedOnline = false;
        synchronized (clan) {
            if (plKicked == null) {
                plKicked = Client.gI().getPlayer(memberId);
            }
            if (player.clan != clan) {
                return;
            }
            ClanMember cm = clan.getClanMember(memberId);
            ClanMember cmKick = clan.getClanMember((int) player.id);
            if (cm == null || cmKick == null || cm.role == LEADER
                    || !(clan.isLeader(player) || (clan.isDeputy(player) && cm.role == MEMBER))) {
                return;
            }
            removedCm = cm;
            cmg = new ClanMessage(clan);
            cmg.type = 0;
            cmg.role = cmKick.role;
            cmg.playerId = cmKick.id;
            cmg.playerName = cmKick.name;
            cmg.text = "Đuổi " + cm.name + " ra khỏi bang.";
            cmg.color = ClanMessage.RED;
            clan.removeClanMember(cm);
            clan.removeMemberOnline(cm, plKicked);
            cm.clan = null;
            if (plKicked != null && plKicked.clan == clan) {
                plKicked.clan = null;
                plKicked.clanMember = null;
                kickedOnline = true;
            }
        }
        if (kickedOnline) {
            ClanService.gI().sendMyClan(plKicked);
            ClanService.gI().sendClanId(plKicked);
            Service.gI().sendFlagBag(plKicked);
            ItemTimeService.gI().removeTextDoanhTrai(plKicked);
        } else if (plKicked == null) {
            Player lateOnline = Client.gI().getPlayer(memberId);
            if (lateOnline == null) {
                removeClanPlayer(memberId);
            } else {
                boolean kickedLate = false;
                synchronized (clan) {
                    if (lateOnline.clan == clan) {
                        clan.removeMemberOnline(removedCm, lateOnline);
                        lateOnline.clan = null;
                        lateOnline.clanMember = null;
                        kickedLate = true;
                    }
                }
                if (kickedLate) {
                    ClanService.gI().sendMyClan(lateOnline);
                    ClanService.gI().sendClanId(lateOnline);
                    Service.gI().sendFlagBag(lateOnline);
                    ItemTimeService.gI().removeTextDoanhTrai(lateOnline);
                }
            }
        }
        clan.sendMyClanForAllMember();
        clan.addClanMessage(cmg);
        clan.sendMessageClan(cmg);
        clan.update();
    }

    private void removeClanPlayer(int plId) {
        PreparedStatement ps = null;
        try (Connection con = LocalManager.getConnection();) {
            ps = con.prepareStatement("update player set clan_id = -1 where id = ?");
            ps.setInt(1, plId);
            ps.executeUpdate();
            ps.close();
        } catch (Exception ex) {
            Logger.logException(ClanService.class, ex, "removeClanPlayer");
        } finally {
            try {
                if (ps != null) {
                    ps.close();
                }
            } catch (Exception e) {
            }
        }
    }

    //Phong phó bang
    public void phongPho(Player player, int memberId) {
        if (player == null) {
            return;
        }
        Clan clan = player.clan;
        if (clan == null) {
            return;
        }
        ClanMessage cmg = null;
        boolean fullDeputies = false;
        boolean invalid = false;
        synchronized (clan) {
            if (player.clan != clan || !clan.isLeader(player)) {
                return;
            }
            ClanMember cm1 = clan.getClanMember(memberId);
            ClanMember cm2 = clan.getClanMember((int) player.id);
            if (cm1 == null || cm2 == null || cm1.role != MEMBER) {
                invalid = true;
            } else {
                int deputyCount = 0;
                for (ClanMember m : clan.members) {
                    if (m != null && m.role == DEPUTY) {
                        deputyCount++;
                    }
                }
                if (deputyCount >= MAX_DEPUTIES) {
                    fullDeputies = true;
                } else {
                    cm1.role = DEPUTY;
                    cmg = new ClanMessage(clan);
                    cmg.type = 0;
                    cmg.role = cm2.role;
                    cmg.playerId = cm2.id;
                    cmg.playerName = cm2.name;
                    cmg.text = "Phong phó bang cho " + cm1.name;
                    cmg.color = ClanMessage.RED;
                }
            }
        }
        if (fullDeputies) {
            Service.gI().sendThongBao(player, "Bang hội đã đủ " + MAX_DEPUTIES + " phó bang");
        } else if (invalid) {
            Service.gI().sendThongBao(player, "Không thể thực hiện");
        } else if (cmg != null) {
            clan.sendMyClanForAllMember();
            clan.addClanMessage(cmg);
            clan.sendMessageClan(cmg);
            clan.update();
        }
    }

    //Phong chủ bang
    public void phongPc(Player player, int memberId) {
        if (player == null) {
            return;
        }
        Clan clan = player.clan;
        if (clan == null) {
            return;
        }
        ClanMessage cmg = null;
        synchronized (clan) {
            if (player.clan != clan || !clan.isLeader(player)) {
                return;
            }
            ClanMember leader = clan.getLeader();
            ClanMember cm = clan.getClanMember(memberId);
            if (leader == null || cm == null || cm.role != DEPUTY || cm.id == leader.id) {
                return;
            }
            cmg = new ClanMessage(clan);
            cmg.type = 0;
            cmg.role = leader.role;
            cmg.playerId = leader.id;
            cmg.playerName = leader.name;
            cmg.text = "Nhường chức bang chủ cho " + cm.name;
            cmg.color = ClanMessage.RED;

            leader.role = MEMBER;
            cm.role = LEADER;
        }
        clan.update();
        clan.sendMyClanForAllMember();
        clan.addClanMessage(cmg);
        clan.sendMessageClan(cmg);
    }

    public void chat(Player player, String text) {
        if (player == null || text == null || text.isEmpty()) {
            return;
        }
        if (text.length() > 250) {
            text = text.substring(0, 250);
        }
        Clan clan = player.clan;
        if (clan != null) {
            ClanMember cm = clan.getClanMember((int) player.id);
            if (cm != null) {
                ClanMessage cmg = new ClanMessage(clan);
                cmg.type = 0;
                cmg.playerId = cm.id;
                cmg.playerName = cm.name;
                cmg.role = cm.role;
                cmg.text = text;
                cmg.color = 0;
                clan.addClanMessage(cmg);
                clan.sendMessageClan(cmg);
            }
        }
    }

    private void checkDoneTaskJoinClan(Clan clan) {
        List<Player> membersSnapshot = null;
        synchronized (clan) {
            if (clan.getMembers().size() >= 2 && clan.membersInGame != null) {
                membersSnapshot = new ArrayList<>(clan.membersInGame);
            }
        }
        if (membersSnapshot != null) {
            for (Player player : membersSnapshot) {
                if (player != null) {
                    TaskService.gI().checkDoneTaskJoinClan(player);
                }
            }
        }
    }

    public void close() {
        List<Clan> snapshot;
        synchronized (Manager.CLANS) {
            snapshot = new ArrayList<>(Manager.CLANS);
        }
        try (Connection con = LocalManager.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE clan SET slogan = ?, img_id = ?, power_point = ?, max_member = ?, clan_point = ?, level = ?, members = ?, name_2 = ?, thanhTichBDKB = ?, thongTinLeader = ? WHERE id = ? LIMIT 1")) {
            for (Clan clan : snapshot) {
                if (clan == null) {
                    continue;
                }
                String slogan;
                int imgId;
                long powerPoint;
                byte maxMember;
                int capsuleClan;
                int level;
                String member;
                String name2;
                String topBanDoKhoBau;
                String thongTinLeader;
                int clanId;
                synchronized (clan) {
                    JSONArray dataArray = new JSONArray();
                    JSONObject dataObject = new JSONObject();
                    for (ClanMember cm : clan.members) {
                        if (cm == null) {
                            continue;
                        }
                        dataObject.put("id", cm.id);
                        dataObject.put("name", cm.name);
                        dataObject.put("head", cm.head);
                        dataObject.put("body", cm.body);
                        dataObject.put("leg", cm.leg);
                        dataObject.put("role", cm.role);
                        dataObject.put("donate", cm.donate);
                        dataObject.put("receive_donate", cm.receiveDonate);
                        dataObject.put("member_point", cm.memberPoint);
                        dataObject.put("clan_point", cm.clanPoint);
                        dataObject.put("join_time", cm.joinTime);
                        dataObject.put("ask_pea_time", cm.timeAskPea);
                        dataObject.put("power", cm.powerPoint);
                        dataArray.add(dataObject.toJSONString());
                        dataObject.clear();
                    }
                    member = dataArray.toJSONString();
                    dataArray.clear();
                    slogan = clan.slogan;
                    imgId = clan.imgId;
                    powerPoint = clan.powerPoint;
                    maxMember = clan.maxMember;
                    capsuleClan = clan.capsuleClan;
                    level = clan.level;
                    name2 = clan.name2;
                    topBanDoKhoBau = "[" + clan.levelDoneBanDoKhoBau + "," + clan.thoiGianHoanThanhBDKB + "]";
                    thongTinLeader = clan.buildLeaderJson();
                    clanId = clan.id;
                }

                ps.setString(1, slogan);
                ps.setInt(2, imgId);
                ps.setLong(3, powerPoint);
                ps.setByte(4, maxMember);
                ps.setInt(5, capsuleClan);
                ps.setInt(6, level);
                ps.setString(7, member);
                ps.setString(8, name2);
                ps.setString(9, topBanDoKhoBau);
                ps.setString(10, thongTinLeader);
                ps.setInt(11, clanId);
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (Exception e) {
            Logger.logException(ClanService.class, e, "Có lỗi khi close/save danh sách clan");
        }
    }

    public int capsule(Clan clan) {
        if (clan != null) {
            switch (clan.level) {
                case 1 -> {
                    return 100;
                }
                case 2 -> {
                    return 300;
                }
                case 3 -> {
                    return 500;
                }
                case 4 -> {
                    return 700;
                }
                case 5 -> {
                    return 900;
                }
                case 6 -> {
                    return 1100;
                }
                case 7 -> {
                    return 1300;
                }
                case 8 -> {
                    return 1500;
                }
                case 9 -> {
                    return 1700;
                }
                case 10 -> {
                    return 1900;
                }
                case 11 -> {
                    return 2100;
                }
            }
        }
        return 999999;
    }

}
