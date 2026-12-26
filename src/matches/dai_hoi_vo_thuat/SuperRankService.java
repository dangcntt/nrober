package matches.dai_hoi_vo_thuat;
import consts.ConstSuperRank;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import consts.ConstTaskBadges;
import database.beardev;
import database.SuperRankDAO;
import managers.SuperRankManager;
import matches.dai_hoi_vo_thuat.SuperRank;
import matches.dai_hoi_vo_thuat.SuperRankBuilder;
import map.Map;
import map.Zone;
import network.Message;
import player.Player;
import server.Client;
import map.service.MapService;
import services.Service;
import task.BadgesTaskService;
import utils.Logger;
import utils.TimeUtil;
import utils.Util;

public class SuperRankService {

    private static SuperRankService instance;
    private static final Set<Long> STARTING_CHALLENGES = ConcurrentHashMap.newKeySet();

    public static SuperRankService gI() {
        if (instance == null) {
            instance = new SuperRankService();
        }
        return instance;
    }

    public void competing(Player player, long id) {
        if (player == null || player.zone == null || player.zone.map == null || player.zone.map.mapId != 113 || id == -1) {
            return;
        }
        int menuType = player.idMark.getMenuType();
        Player pl = loadPlayer(id);
        if (pl == null) {
            return;
        }
        if (SuperRankManager.gI().currentlyCompeting(player.id)) {
            Service.gI().sendThongBao(player, ConstSuperRank.TEXT_DANG_THI_DAU);
            return;
        } else if (SuperRankManager.gI().currentlyCompeting(pl.id)) {
            Service.gI().sendThongBao(player, ConstSuperRank.TEXT_DOI_THU_DANG_THI_DAU);
            return;
        } else if (SuperRankManager.gI().awaitingCompetition(player.id)) {
            Service.gI().sendThongBao(player, ConstSuperRank.TEXT_DANG_CHO);
            return;
        } else if (SuperRankManager.gI().awaitingCompetition(pl.id)) {
            Service.gI().sendThongBao(player, ConstSuperRank.TEXT_DOI_THU_CHO_THI_DAU);
            return;
        } else if (player.superRank.rank < pl.superRank.rank) {
            Service.gI().sendThongBao(player, ConstSuperRank.TEXT_DUOI_HANG);
            return;
        } else if (player.superRank.rank == pl.superRank.rank || pl.id == player.id) {
            Service.gI().sendThongBao(player, ConstSuperRank.TEXT_CHINH_MINH);
            return;
        } else if (pl.superRank.rank < 10 && player.superRank.rank - pl.superRank.rank > 2) {
            Service.gI().sendThongBao(player, ConstSuperRank.TEXT_KHONG_THE_THI_DAU_TREN_2_HANG);
            return;
        }
        if (menuType == 0) {
            SuperRankDAO.loadData(player);
            Service.gI().sendThongBao(player, ConstSuperRank.TEXT_TOP_100);
            return;
        }
        if (menuType != 1 && menuType != 2) {
            return;
        }
        Zone targetZone = null;
        if (menuType == 2) {
            targetZone = getZone(113);
            if (targetZone == null) {
                Service.gI().sendThongBao(player, ConstSuperRank.TEXT_CHO_IT_PHUT);
                return;
            }
        }
        if (!STARTING_CHALLENGES.add(player.id)) {
            Service.gI().sendThongBao(player, ConstSuperRank.TEXT_DANG_CHO);
            return;
        }
        boolean usedTicket = false;
        boolean usedGem = false;
        boolean started = false;
        try {
            synchronized (player.inventory) {
                if (SuperRankManager.gI().currentlyCompeting(player.id)) {
                    Service.gI().sendThongBao(player, ConstSuperRank.TEXT_DANG_THI_DAU);
                    return;
                }
                if (SuperRankManager.gI().awaitingCompetition(player.id)) {
                    Service.gI().sendThongBao(player, ConstSuperRank.TEXT_DANG_CHO);
                    return;
                }
                SuperRankDAO.loadData(player);
                if (player.superRank.ticket > 0) {
                    player.superRank.ticket--;
                    usedTicket = true;
                    SuperRankDAO.updatePlayer(player);
                } else if (player.inventory.getGem() >= 3) {
                    player.inventory.subGem(3);
                    usedGem = true;
                    Service.gI().sendMoney(player);
                } else {
                    Service.gI().sendThongBao(player, "Bạn không đủ ngọc, còn thiếu " + (3 - player.inventory.getGem()) + " ngọc nữa");
                    return;
                }
            }
            if (menuType == 1) {
                if (SuperRankManager.gI().SPRCheck(player.zone)) {
                    Service.gI().sendThongBao(player, ConstSuperRank.TEXT_CHO_IT_PHUT);
                    SuperRankManager.gI().addWSPR(player.id, pl.id);
                    started = true;
                } else {
                    SuperRank spr = new SuperRank(player, id, player.zone);
                    if (spr.isCompeting()) {
                        SuperRankManager.gI().addSPR(spr);
                        started = true;
                    }
                }
            } else {
                SuperRank spr = new SuperRank(player, id, targetZone);
                if (spr.isCompeting()) {
                    SuperRankManager.gI().addSPR(spr);
                    started = true;
                }
            }
        } finally {
            if (!started && (usedTicket || usedGem)) {
                synchronized (player.inventory) {
                    if (usedTicket) {
                        player.superRank.ticket++;
                        SuperRankDAO.updatePlayer(player);
                    } else if (usedGem) {
                        player.inventory.gem = (int) Math.min(Integer.MAX_VALUE, (long) player.inventory.gem + 3);
                        Service.gI().sendMoney(player);
                    }
                }
            }
            STARTING_CHALLENGES.remove(player.id);
        }
    }

    public void topList(Player player, int type) {
        long st = System.currentTimeMillis();
        player.idMark.setMenuType(type);
        Message msg = null;
        try {
            List<SuperRankBuilder> list = type == 0 ? SuperRankDAO.getPlayerListInRank(player.superRank.rank, 100) : SuperRankDAO.getPlayerListInRankRange(player.superRank.rank, 11);
            msg = new Message(-96);
            msg.writer().writeByte(0);
            msg.writer().writeUTF("Top 100 Cao Thủ");
            msg.writer().writeByte(list.size());
            for (int i = 0; i < list.size(); i++) {
                SuperRankBuilder sb = list.get(i);
                msg.writer().writeInt(sb.getRank());
                msg.writer().writeInt((int) sb.getId());
                msg.writer().writeShort(sb.getHead());
                if (player.getSession() != null && 214 < player.getSession().version) {
                    msg.writer().writeShort(-1);
                }
                msg.writer().writeShort(sb.getBody());
                msg.writer().writeShort(sb.getLeg());
                msg.writer().writeUTF(sb.getName());
                msg.writer().writeUTF(textStatus(sb));
                msg.writer().writeUTF(sb.getInfo());
            }
            player.sendMessage(msg);
            msg.cleanup();
            for (SuperRankBuilder sb : list) {
                sb.dispose();
            }
            list.clear();
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }


    public Player loadPlayer(long id) {
        Player pl = beardev.loadById(id);
        if (pl != null) {
            pl.setClothes.setup();
            if (pl.pet != null) {
                pl.pet.setClothes.setup();
            }
            pl.nPoint.calPoint();
        }
        return pl;
    }

    public Player getPlayer(long id) {
        return Client.gI().getPlayer(id);
    }

    public String textInfo(Player pl) {
        pl.setClothes.setup();
        if (pl.pet != null) {
            pl.pet.setClothes.setup();
        }
        pl.nPoint.calPoint();
        String text = "HP " + Util.formatNumber(pl.nPoint.hpMax) + "\n";
        text += "Sức đánh " + Util.formatNumber(pl.nPoint.dame) + "\n";
        text += "Giáp " + Util.formatNumber(pl.nPoint.def) + "\n";
        text += pl.superRank.win + ":" + pl.superRank.lose;
        return text;
    }

    public String textInfoNew(Player pl) {
        if (pl == null || pl.nPoint == null) {
            return "Không xác định!";
        }
        pl.setClothes.setup();
        if (pl.pet != null) {
            pl.pet.setClothes.setup();
        }
        pl.nPoint.calPoint();
        StringBuilder text = new StringBuilder("HP: " + Util.formatNumber(pl.nPoint.hpMax) + "\n");
        text.append("Sức đánh: ").append(Util.formatNumber(pl.nPoint.dame)).append("\n");
        text.append("Giáp: ").append(Util.formatNumber(pl.nPoint.def)).append("\n");
        if (pl.superRank.history.isEmpty()) {
            text.append("Thắng/Thua: ").append(pl.superRank.win).append("/").append(pl.superRank.lose);
        } else {
            text.append(pl.superRank.win).append(":").append(pl.superRank.lose);
        }
        for (int i = 0; i < pl.superRank.history.size(); i++) {
            String history = pl.superRank.history.get(i);
            long lastTime = pl.superRank.lastTime.get(i);
            text.append("\n").append(history).append(" ").append(TimeUtil.getTimeLeft(lastTime));
        }
        return text.toString();
    }

    public String textStatus(SuperRankBuilder srb) {
        if (SuperRankManager.gI().awaitingCompetition(srb.getId())) {
            return ConstSuperRank.TEXT_DANG_CHO;
        } else if (SuperRankManager.gI().currentlyCompeting(srb.getId())) {
            return SuperRankManager.gI().getCompeting(srb.getId());
        }
        return textReward(srb.getRank());
    }

    public String textReward(int rank) {
        String text = "";
        if (rank == 1) {
            text = "+100 ngọc/ ngày";
        } else if (rank >= 2 && rank <= 10) {
            text = "+20 ngọc/ ngày";
        } else if (rank >= 11 && rank <= 100) {
            text = "+5 ngọc/ ngày";
        } else if (rank >= 101 && rank <= 1000) {
            text = "+1 ngọc/ ngày";
        }
        return text;
    }

    public int reward(int rank) {
        int rw = -1;
        if (rank == 1) {
            rw = 100;
        } else if (rank >= 2 && rank <= 10) {
            rw = 20;
        } else if (rank >= 11 && rank <= 100) {
            rw = 5;
        } else if (rank >= 101 && rank <= 1000) {
            rw = 1;
        }
        return rw;
    }

    public Zone getZone(int mapId) {
        Map map = MapService.gI().getMapById(mapId);
        try {
            if (map != null) {
                int zoneId = 0;
                while (zoneId < map.zones.size()) {
                    Zone zonez = map.zones.get(zoneId);
                    if (!SuperRankManager.gI().SPRCheck(zonez)) {
                        return zonez;
                    }
                    zoneId++;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

}
