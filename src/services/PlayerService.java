package services;

import daily_Giftcode.DailyGiftService;
import data.LocalManager;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Month;
import java.util.Date;
import Bot.BotAttackplayer;
import map.Map;
import map.Zone;
import player.Player;
import network.Message;
import server.Client;
import services.EffectSkillService;
import services.Service;
import services.TaskService;
import map.service.ChangeMapService;
import map.service.MapService;
import server.Client;
import services.EffectSkillService;
import services.Service;
import services.TaskService;
import task.BadgesTaskService;
import utils.Logger;
import utils.Util;

/**
 *
 * @author By beardev
 *
 */
public class PlayerService {

    private static PlayerService i;

    public PlayerService() {
    }

    public static PlayerService gI() {
        if (i == null) {
            i = new PlayerService();
        }
        return i;
    }

    public void sendTNSM(Player player, byte type, long param) {
        if (param > 0) {
            Message msg = null;
            try {
                msg = new Message(-3);
                msg.writer().writeByte(type);
                msg.writer().writeInt((int) Math.min(param, (long) Integer.MAX_VALUE));
                player.sendMessage(msg);
            } catch (Exception e) {
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
    }

    public void sendMessageAllPlayer(Message msg) {
        try {
            for (Player pl : Client.gI().getPlayers()) {
                if (pl != null) {
                    pl.sendMessage(msg);
                }
            }
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendMessageIgnore(Player plIgnore, Message msg) {
        try {
            for (Player pl : Client.gI().getPlayers()) {
                if (pl != null && !pl.equals(plIgnore)) {
                    pl.sendMessage(msg);
                }
            }
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendInfoHp(Player player) {
        Message msg = null;
        try {
            msg = Service.gI().messageSubCommand((byte) 5);
            msg.writer().writeInt(player.nPoint.hp);
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(PlayerService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendInfoMp(Player player) {
        Message msg = null;
        try {
            msg = Service.gI().messageSubCommand((byte) 6);
            msg.writer().writeInt(player.nPoint.mp);
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(PlayerService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendInfoHpMp(Player player) {
        if (player.nPoint == null) {
            return;
        }
        sendInfoHp(player);
        sendInfoMp(player);
    }

    public void hoiPhuc(Player player, long hp, long mp) {
        if (!player.isDie()) {
            player.nPoint.addHp(hp);
            player.nPoint.addMp(mp);
            Service.gI().Send_Info_NV(player);
            if (!player.isPet && !player.isNewPet) {
                PlayerService.gI().sendInfoHpMp(player);
            }
        }
    }

    public void sendInfoHpMpMoney(Player player) {
        if (player == null || !player.isPl()) {
            return;
        }
        network.MySession session = player.getSession();
        if (session == null) {
            return;
        }
        Message msg = null;
        try {
            msg = Service.gI().messageSubCommand((byte) 4);
            if (session.version >= 214) {
                msg.writer().writeLong(player.inventory.gold);
            } else {
                msg.writer().writeInt((int) Math.min(player.inventory.gold, Integer.MAX_VALUE));
            }
            msg.writer().writeInt(player.inventory.gem);//luong
            msg.writer().writeInt(player.nPoint.hp);//chp
            msg.writer().writeInt(player.nPoint.mp);//cmp
            msg.writer().writeInt(player.inventory.ruby);//ruby
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(PlayerService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void playerMove(Player player, int x, int y) {
        if (player.zone == null) {
            return;
        }
        if (!player.isDie()) {
            if (player.effectSkill.isCharging) {
                EffectSkillService.gI().stopCharge(player);
            }
            if (player.effectSkill.useTroi) {
                EffectSkillService.gI().removeUseTroi(player);
            }
            player.location.x = x;
            player.location.y = y;
            player.location.lastTimeplayerMove = System.currentTimeMillis();
            switch (player.zone.map.mapId) {
                case 85:
                case 86:
                case 87:
                case 88:
                case 89:
                case 90:
                case 91:
                    if (!player.isBoss && !player.isPet) {
                        if (x < 24 || x > player.zone.map.mapWidth - 24 || y < 0 || y > player.zone.map.mapHeight - 24) {
                            if (MapService.gI().getWaypointPlayerIn(player) == null) {
                                ChangeMapService.gI().changeMap(player, 21 + player.gender, 0, 200, 336);
                                return;
                            }
                        }
                        int yTop = player.zone.map.yPhysicInTop(player.location.x, player.location.y);
                        if (yTop >= player.zone.map.mapHeight - 24) {
                            ChangeMapService.gI().changeMap(player, 21 + player.gender, 0, 200, 336);
                            return;
                        }
                    }
                    break;
            }
            if (player.pet != null) {
                player.pet.followMaster();
            }
            if (player.newPet != null) {
                player.newPet.followMaster();
            }
            if (player.isPl()) {
                try {
                    int type = player.zone.map.tileMap[player.location.y / 24][player.location.x / 24];
                    player.isFly = type == 0;
                } catch (Exception e) {
                }
                if (player.isFly && player.getMount() == -1) {
                    int mp = player.nPoint.mpg / (100 * (player.effectSkill.isMonkey ? 2 : 1));
                    hoiPhuc(player, 0, -mp);
                }
            }
            MapService.gI().sendPlayerMove(player);
            TaskService.gI().checkDoneTaskGoToMap(player, player.zone);
        }
    }

    public void sendCurrentStamina(Player player) {
        Message msg = null;
        try {
            msg = new Message(-68);
            msg.writer().writeShort(player.nPoint.stamina);
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(PlayerService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void sendMaxStamina(Player player) {
        Message msg = null;
        try {
            msg = new Message(-69);
            msg.writer().writeShort(player.nPoint.maxStamina);
            player.sendMessage(msg);
        } catch (Exception e) {
            Logger.logException(PlayerService.class, e);
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void changeAndSendTypePK(Player player, int type) {
        changeTypePK(player, type);
        sendTypePk(player);
    }

    public void changeTypePK(Player player, int type) {
        player.typePk = (byte) type;
    }

    public void sendTypePk(Player player) {
        Message msg = null;
        try {
            msg = Service.gI().messageSubCommand((byte) 35);
            msg.writer().writeInt((int) player.id);
            msg.writer().writeByte(player.typePk);
            Service.gI().sendMessAllPlayerInMap(player, msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void banPlayer(Player playerBaned) {
        if (playerBaned == null || playerBaned.getSession() == null) {
            return;
        }
        try {
            LocalManager.executeUpdate("UPDATE account SET ban = 1 WHERE id = ? AND username = ?",
                    playerBaned.getSession().userId, playerBaned.getSession().uu);
        } catch (Exception e) {
            Logger.logException(PlayerService.class, e);
        }
        Service.gI().sendThongBao(playerBaned,
                "Tài khoản của bạn đã bị khóa\nGame sẽ mất kết nối sau 5 giây...");
        playerBaned.idMark.setLastTimeBan(System.currentTimeMillis());
        playerBaned.idMark.setBan(true);
    }

    private static final int COST_GOLD_HOI_SINH = 20_000;
    private static final int COST_GEM_HOI_SINH = 1;
    private static final int COST_GOLD_HOI_SINH_NRSD = 50_000;

    public void hoiSinh(Player player) {
        if (player.isDie() && player.zone != null && player.zone.map != null && player.zone.map.mapId != 51) {
            boolean canHs = false;
            if (Util.canDoWithTime(player.lastTimeRevived, 1500)) {
                synchronized (player.inventory) {
                    if (!player.isDie() || !Util.canDoWithTime(player.lastTimeRevived, 1500)) {
                        return;
                    }
                    if (MapService.gI().isMapBlackBallWar(player.zone.map.mapId)) {
                        if (player.inventory.gold >= COST_GOLD_HOI_SINH_NRSD) {
                            player.inventory.gold -= COST_GOLD_HOI_SINH_NRSD;
                            player.lastTimeRevived = System.currentTimeMillis();
                            canHs = true;
                        } else {
                            Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện, còn thiếu "
                                    + Util.numberToMoney(COST_GOLD_HOI_SINH_NRSD - player.inventory.gold) + " vàng");
                            return;
                        }
                    } else {
                        if (player.inventory.gem >= COST_GEM_HOI_SINH) {
                            player.inventory.gem -= COST_GEM_HOI_SINH;
                            player.lastTimeRevived = System.currentTimeMillis();
                            canHs = true;
                        } else {
                            Service.gI().sendThongBao(player, "Không đủ ngọc để thực hiện, còn thiếu "
                                    + Util.numberToMoney(COST_GEM_HOI_SINH - player.inventory.gem) + " ngọc");
                            return;
                        }
                    }
                }
            }
            if (canHs) {
                Service.gI().sendMoney(player);
                Service.gI().hsChar(player, player.nPoint.hpMax, player.nPoint.mpMax);
                player.powerReduced = false;
            }
        }
    }

    public void hoiSinhMaBu(Player player) {
        if (player.isDie() && player.zone != null && Util.canDoWithTime(player.lastTimeRevived, 1500)) {
            boolean canHs = false;
            synchronized (player.inventory) {
                if (!player.isDie() || !Util.canDoWithTime(player.lastTimeRevived, 1500)) {
                    return;
                }
                if (MapService.gI().isMapMaBu(player.zone.map.mapId)) {
                    if (player.inventory.gold >= COST_GOLD_HOI_SINH_NRSD) {
                        player.inventory.gold -= COST_GOLD_HOI_SINH_NRSD;
                        canHs = true;
                    } else {
                        Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện, còn thiếu " + Util.numberToMoney(COST_GOLD_HOI_SINH_NRSD
                                - player.inventory.gold) + " vàng");
                        return;
                    }
                } else {
                    if (player.inventory.gold >= COST_GOLD_HOI_SINH) {
                        player.inventory.gold -= COST_GOLD_HOI_SINH;
                        canHs = true;
                    } else {
                        Service.gI().sendThongBao(player, "Không đủ vàng để thực hiện, còn thiếu " + Util.numberToMoney(COST_GOLD_HOI_SINH
                                - player.inventory.gold) + " vàng");
                        return;
                    }
                }
                if (canHs) {
                    player.lastTimeRevived = System.currentTimeMillis();
                }
            }
            if (canHs) {
                Service.gI().sendMoney(player);
                Service.gI().hsChar(player, player.nPoint.hpMax, player.nPoint.mpMax);
            }
        }
    }

    public void dailyLogin(Player player) {
        if (player == null) {
            return;
        }
        Date now = Date.from(Instant.now());
        if (player.firstTimeLogin == null || Util.compareDay(now, player.firstTimeLogin)) {
            player.firstTimeLogin = now;
            BadgesTaskService.createAndResetTask(player);
            DailyGiftService.addAndReset(player);
            player.event.luotNhanNgocMienPhi = 1;
            player.event.luotNhanCapsuleBang = 1;
            player.lastCheckIn = null;
            // Đã gỡ bỏ logic reset VIP cứng ngày 5/7 hàng năm để tránh xóa nhầm VIP của người chơi nửa cuối năm.
        }
    }
}
