package clan;

import com.mysql.jdbc.log.Log;
import data.LocalManager;
import map.phoban.RedRibbonHQ;
import services.ClanService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import player.Player;
import server.Client;
import services.Service;
import network.Message;
import database.beardev;
import utils.Logger;
import utils.Util;
import java.sql.Connection;
import java.sql.PreparedStatement;
import managers.TopKhiGasHuyDiet;
import map.phoban.BanDoKhoBau;
import map.phoban.SnakeWay;
import map.phoban.DestronGas;
import map.phoban.GiaiCuuMiNuong;
import org.json.simple.JSONArray;
import org.json.simple.JSONObject;
import server.Manager;
import services.TaskService;
import utils.TimeUtil;

public class Clan {

    public static int NEXT_ID = 0;

    public final AtomicInteger clanMessageId = new AtomicInteger(0);
    private final List<ClanMessage> clanMessages;

    public static final byte LEADER = 0;
    public static final byte DEPUTY = 1;
    public static final byte MEMBER = 2;

    public int id;
    public int imgId;
    public String name;
    public String name2;
    public String slogan;
    public int createTime;
    public long powerPoint;
    public byte maxMember;
    public int level;
    public boolean active;
    public int capsuleClan;

    public long lastTimeOpenDoanhTrai;
    public boolean haveGoneDoanhTrai;
    public RedRibbonHQ doanhTrai;
    public Player playerOpenDoanhTrai;

    public final List<ClanMember> members;
    public final List<Player> membersInGame;

    public BanDoKhoBau BanDoKhoBau;
    public long lastTimeOpenBanDoKhoBau;
    public Player playerOpenBanDoKhoBau;
    public long timeOpenBanDoKhoBau;
    public long thoiGianHoanThanhBDKB;
    public int levelDoneBanDoKhoBau;

    public SnakeWay ConDuongRanDoc;
    public long lastTimeOpenConDuongRanDoc;
    public Player playerOpenConDuongRanDoc;
    public long thoiGianHoanThanhCDRD;
    public int levelDoneCDRD;

    public DestronGas KhiGasHuyDiet;
    public long lastTimeOpenKhiGasHuyDiet;
    public Player playerOpenKhiGasHuyDiet;
    public int timesPerDayKGHD;
    public long thoiGianHoanThanhKhiGas;
    public int levelDoneKhiGas;

    public GiaiCuuMiNuong giaiCuuMiNuong;
    public long lastTimeOpenGiaiCuuMiNuong;
    public Player playerOpenGiaiCuuMiNuong;

    public long timeUpdateClan;

    public static synchronized int nextClanId() {
        return NEXT_ID++;
    }

    public Clan() {
        this.id = nextClanId();
        this.name = "";
        this.name2 = "";
        this.slogan = "";
        this.maxMember = 10;
        this.level = 1;
        this.createTime = (int) (System.currentTimeMillis() / 1000);
        this.members = new CopyOnWriteArrayList<>();
        this.membersInGame = new CopyOnWriteArrayList<>();
        this.clanMessages = Collections.synchronizedList(new ArrayList<>());
    }

    public boolean canUpdateClan(Player player) {
        if (Util.canDoWithTime(timeUpdateClan, 60000)) {
            timeUpdateClan = System.currentTimeMillis();
            return true;
        }
        Service.gI().sendThongBao(player, "Vui lòng đợi " + TimeUtil.getTimeLeft(timeUpdateClan, 60) + " nữa");
        return false;
    }

    public ClanMember getLeader() {
        for (ClanMember cm : members) {
            if (cm.role == LEADER) {
                return cm;
            }
        }
        ClanMember cm = new ClanMember();
        cm.name = "Bang chủ";
        return cm;
    }

    public byte getRole(Player player) {
        for (ClanMember cm : members) {
            if (cm.id == player.id) {
                return cm.role;
            }
        }
        return -1;
    }

    public boolean isLeader(Player player) {
        for (ClanMember cm : members) {
            if (cm.id == player.id && cm.role == LEADER) {
                return true;
            }
        }
        return false;
    }

    public boolean isDeputy(Player player) {
        for (ClanMember cm : members) {
            if (cm.id == player.id && cm.role == DEPUTY) {
                return true;
            }
        }
        return false;
    }
//

    public void addSMTNClan(Player plOri, long param) {
        if (plOri == null || plOri.zone == null) {
            return;
        }
        for (Player pl : this.membersInGame) {
            // Kiểm tra các điều kiện
            if (pl != null && !plOri.equals(pl) && pl.zone != null && plOri.zone.equals(pl.zone)) {
                int levelOri = Service.gI().getCurrLevel(plOri); // Cấp độ người khởi xướng
                int levelTarget = Service.gI().getCurrLevel(pl); // Cấp độ mục tiêu
                int levelDiff = Math.abs(levelTarget - levelOri); // Chênh lệch cấp độ
                long tnsm = param / (levelDiff == 0 ? 1 : levelDiff);
                // Thêm SMTN cho người nhận
                Service.gI().addSMTN(pl, (byte) 1, tnsm, false);
            }
        }
    }

    public void sendMessageClan(ClanMessage cmg) {
        if (cmg == null) {
            return;
        }
        Message msg = null;
        try {
            msg = new Message(-51);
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
                msg.writer().writeUTF(cmg.text);
                msg.writer().writeByte(cmg.color);
            } else if (cmg.type == 1) {
                msg.writer().writeByte(cmg.receiveDonate);
                msg.writer().writeByte(cmg.maxDonate);
                msg.writer().writeByte(cmg.isNewMessage);
            }
            for (Player pl : this.membersInGame) {
                if (pl != null) {
                    pl.sendMessage(msg);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void addClanMessage(ClanMessage cmg) {
        synchronized (this.clanMessages) {
            this.clanMessages.add(0, cmg);
            if (clanMessages.size() > 20) {
                for (int i = clanMessages.size() - 1; i >= 20; i--) {
                    clanMessages.remove(i).dispose();
                }
            }
        }
    }

    public ClanMessage getClanMessage(int clanMessageId) {
        synchronized (this.clanMessages) {
            for (ClanMessage cmg : this.clanMessages) {
                if (cmg.id == clanMessageId) {
                    return cmg;
                }
            }
        }
        return null;
    }

    public List<ClanMessage> getCurrClanMessages() {
        List<ClanMessage> list = new ArrayList<>();
        synchronized (this.clanMessages) {
            int limit = Math.min(20, this.clanMessages.size());
            for (int i = 0; i < limit; i++) {
                list.add(this.clanMessages.get(i));
            }
        }
        return list;
    }

    public void sendMyClanForAllMember() {
        for (Player pl : this.membersInGame) {
            if (pl != null) {
                ClanService.gI().sendMyClan(pl);
            }
        }
    }

    public void sendFlagBagForAllMember() {
        for (Player pl : this.membersInGame) {
            if (pl != null) {
                Service.gI().sendFlagBag(pl);
            }
        }
    }

    public void addMemberOnline(Player player) {
        this.membersInGame.add(player);
    }

    public void removeMemberOnline(ClanMember cm, Player player) {
        if (player != null) {
            this.membersInGame.remove(player);
        }
        if (cm != null) {
            for (Player pl : this.membersInGame) {
                if (pl != null && pl.id == cm.id) {
                    this.membersInGame.remove(pl);
                    break;
                }
            }
        }
    }

    public Player getPlayerOnline(int playerId) {
        for (Player player : this.membersInGame) {
            if (player != null && player.id == playerId) {
                return player;
            }
        }

        Player playeroffline = beardev.loadById(playerId);
        if (playeroffline != null) {
            return playeroffline;
        }

        return null;
    }

    //load db danh sách member
    public void addClanMember(ClanMember cm) {
        this.members.add(cm);
    }

    //thêm vào khi player tạo mới clan or mới vào clan
    public void addClanMember(Player player, byte role) {
        ClanMember cm = new ClanMember(player, this, role);
        this.members.add(cm);
        player.clanMember = cm;
    }

    //xóa khi member rời clan or bị kích
    public void removeClanMember(ClanMember cm) {
        if (cm == null) {
            return;
        }
        synchronized (this) {
            this.members.remove(cm);
            cm.dispose();
        }
    }

    public byte getCurrMembers() {
        return (byte) this.members.size();
    }

    public List<ClanMember> getMembers() {
        return this.members;
    }

    public ClanMember getClanMember(int memberId) {
        for (ClanMember cm : members) {
            if (cm.id == memberId) {
                return cm;
            }
        }
        return null;
    }

    public void reloadClanMember() {
        for (ClanMember cm : this.members) {
            Player pl = Client.gI().getPlayer(cm.id);
            if (pl != null) {
                cm.powerPoint = pl.nPoint.power;
            }
        }
    }

    public void insert() {
        String member;
        String topBanDoKhoBau;
        String thongTinLeader;
        String top;
        synchronized (this) {
            JSONArray dataArray = new JSONArray();
            JSONObject dataObject = new JSONObject();
            for (ClanMember cm : this.members) {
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

            topBanDoKhoBau = "[" + levelDoneBanDoKhoBau + "," + thoiGianHoanThanhBDKB + "]";
            thongTinLeader = buildLeaderJson();
            top = dataArray.toJSONString();
        }

        try (Connection con = LocalManager.getConnection();
             PreparedStatement ps = con.prepareStatement("insert into clan (id, name, name_2, slogan, img_id, power_point, max_member, clan_point, level, members, tops, thanhTichBDKB, thongTinLeader) "
                     + "values (?,?,?,?,?,?,?,?,?,?,?,?,?)")) {
            ps.setInt(1, this.id);
            ps.setString(2, this.name);
            ps.setString(3, this.name2);
            ps.setString(4, this.slogan);
            ps.setInt(5, this.imgId);
            ps.setLong(6, this.powerPoint);
            ps.setByte(7, this.maxMember);
            ps.setInt(8, this.capsuleClan);
            ps.setInt(9, this.level);
            ps.setString(10, member);
            ps.setString(11, top);
            ps.setString(12, topBanDoKhoBau);
            ps.setString(13, thongTinLeader);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(Clan.class, e, "Có lỗi khi insert clan vào db");
        }

    }

    public String buildLeaderJson() {
        ClanMember l = getLeader();
        if (l == null) {
            return "[]";
        }
        JSONArray arr = new JSONArray();
        arr.add(l.id);
        arr.add(l.name);
        arr.add(l.head);
        arr.add(l.body);
        arr.add(l.leg);
        return arr.toJSONString();
    }

    public void update() {
        String member;
        String topBanDoKhoBau;
        String thongTinLeader;
        synchronized (this) {
            JSONArray dataArray = new JSONArray();
            JSONObject dataObject = new JSONObject();
            for (ClanMember cm : this.members) {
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
            topBanDoKhoBau = "[" + levelDoneBanDoKhoBau + "," + thoiGianHoanThanhBDKB + "]";
            thongTinLeader = buildLeaderJson();
            dataArray.clear();
        }

        try (Connection con = LocalManager.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE clan SET slogan = ?, img_id = ?, power_point = ?, max_member = ?, clan_point = ?, "
                     + "level = ?, members = ?, name_2 = ?, thanhTichBDKB = ?, thongTinLeader = ? WHERE id = ? LIMIT 1")) {
            ps.setString(1, this.slogan);
            ps.setInt(2, this.imgId);
            ps.setLong(3, this.powerPoint);
            ps.setByte(4, this.maxMember);
            ps.setInt(5, this.capsuleClan);
            ps.setInt(6, this.level);
            ps.setString(7, member);
            ps.setString(8, this.name2);
            ps.setString(9, topBanDoKhoBau);
            ps.setString(10, thongTinLeader);
            ps.setInt(11, this.id);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(Clan.class, e, "Có lỗi khi update clan vào db");
        }
    }

    public void deleteDB(int id) {
        try (Connection con = LocalManager.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM clan WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (Exception e) {
            Logger.logException(Clan.class, e, "Có lỗi khi delete clan");
        }
    }

    public void updatethanhTichBDKB(int clanId) {
        String topBanDoKhoBau = "[" + levelDoneBanDoKhoBau + "," + thoiGianHoanThanhBDKB + "]";
        try (Connection con = LocalManager.gI().getConnection(); PreparedStatement ps = con.prepareStatement("UPDATE clan SET thanhTichBDKB = ? WHERE id = ? LIMIT 1")) {
            ps.setString(1, topBanDoKhoBau);
            ps.setInt(2, clanId);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String buildThanhTichData(int level, long time) {
        String safeName = this.name == null ? "" : JSONObject.escape(this.name)
                .replace(",", " ")
                .replace("[", "(")
                .replace("]", ")");
        return "[" + safeName + "," + level + "," + time + "," + System.currentTimeMillis() + "]";
    }

    public void updatethanhTichBDKBForLeader() {
        try (Connection con = LocalManager.gI().getConnection(); PreparedStatement ps = con.prepareStatement(
                "UPDATE player SET thanhTichBang = ? WHERE id = ? LIMIT 1")) {

            String data = buildThanhTichData(this.levelDoneBanDoKhoBau, this.thoiGianHoanThanhBDKB);
            ps.setString(1, data);
            ps.setInt(2, this.getLeader().id);
            ps.executeUpdate();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void updatethanhTichKhiGasForLeader() {
        String TopKhiGasHuyDiet = buildThanhTichData(this.levelDoneKhiGas, thoiGianHoanThanhKhiGas);
        try (Connection con = LocalManager.gI().getConnection(); PreparedStatement ps = con.prepareStatement("UPDATE player SET thanhTichKhiGas = ? WHERE id = ? LIMIT 1")) {
            ps.setString(1, TopKhiGasHuyDiet);
            ps.setInt(2, this.getLeader().id);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void updatethanhTichCDRDForLeader() {
        String TopConDuongRanDoc = buildThanhTichData(this.levelDoneCDRD, thoiGianHoanThanhCDRD);
        try (Connection con = LocalManager.gI().getConnection(); PreparedStatement ps = con.prepareStatement("UPDATE player SET thanhTichCDRD = ? WHERE id = ? LIMIT 1")) {
            ps.setString(1, TopConDuongRanDoc);
            ps.setInt(2, this.getLeader().id);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void updateThongTinLeader(int clanId) {
        String thongTinLeader = buildLeaderJson();
        try (Connection con = LocalManager.gI().getConnection(); PreparedStatement ps = con.prepareStatement("UPDATE clan SET thongTinLeader = ? WHERE id = ? LIMIT 1")) {
            ps.setString(1, thongTinLeader);
            ps.setInt(2, clanId);
            ps.executeUpdate();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

}
