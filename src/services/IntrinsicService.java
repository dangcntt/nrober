package services;

import consts.ConstNpc;
import intrinsic.Intrinsic;
import player.Player;
import server.Manager;
import network.Message;
import map.service.NpcService;
import services.Service;
import utils.Util;
import java.util.List;
import item.Item;
import server.Manager;

/**
 *
 * @author By beardev
 *
 */
public class IntrinsicService {

    private static IntrinsicService I;
    private static final int[] COST_OPEN = {10, 20, 40, 80, 160, 320, 640, 1280};

    public static IntrinsicService gI() {
        if (IntrinsicService.I == null) {
            IntrinsicService.I = new IntrinsicService();
        }
        return IntrinsicService.I;
    }

    public List<Intrinsic> getIntrinsics(byte playerGender) {
        switch (playerGender) {
            case 0:
                return Manager.INTRINSIC_TD;
            case 1:
                return Manager.INTRINSIC_NM;
            case 4:
                return Manager.INTRINSIC_TS;
            case 5:
                return Manager.INTRINSIC_HD;
            default:
                return Manager.INTRINSIC_XD;
        }
    }

    public List<Intrinsic> getIntrinsicsForPlayer(Player player) {
        if (player != null && player.divineActive) {
            if (player.divinePath == consts.ConstPlayer.DIVINE_PATH_THIEN_SU && Manager.INTRINSIC_TS.size() > 1) {
                return Manager.INTRINSIC_TS;
            }
            if (player.divinePath == consts.ConstPlayer.DIVINE_PATH_THAN_HUY_DIET && Manager.INTRINSIC_HD.size() > 1) {
                return Manager.INTRINSIC_HD;
            }
        }
        return getIntrinsics(player != null ? player.gender : 0);
    }

    public Intrinsic getIntrinsicById(int id) {
        for (Intrinsic intrinsic : Manager.INTRINSICS) {
            if (intrinsic.id == id) {
                return new Intrinsic(intrinsic);
            }
        }
        return null;
    }

    public void sendInfoIntrinsic(Player player) {
        Message msg = null;
        try {
            msg = new Message(112);
            msg.writer().writeByte(0);
            msg.writer().writeShort(player.playerIntrinsic.intrinsic.icon);
            msg.writer().writeUTF(player.playerIntrinsic.intrinsic.getName());
            player.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void showAllIntrinsic(Player player) {
        List<Intrinsic> listIntrinsic = getIntrinsicsForPlayer(player);
        Message msg = null;
        try {
            msg = new Message(112);
            msg.writer().writeByte(1);
            msg.writer().writeByte(1); //count tab
            msg.writer().writeUTF("Nội tại");
            msg.writer().writeByte(listIntrinsic.size() - 1);
            for (int i = 1; i < listIntrinsic.size(); i++) {
                msg.writer().writeShort(listIntrinsic.get(i).icon);
                msg.writer().writeUTF(listIntrinsic.get(i).getDescription());
            }
            player.sendMessage(msg);
        } catch (Exception e) {
        } finally {
            if (msg != null) {
                msg.cleanup();
            }
        }
    }

    public void showMenu(Player player) {
        NpcService.gI().createMenuConMeo(player, ConstNpc.INTRINSIC, -1,
                "Nội tại là một kỹ năng bị động hỗ trợ đặc biệt\nBạn có muốn mở hoặc thay đổi nội tại không?",
                "Xem\ntất cả\nNội Tại", "Mở\nNội Tại", "Mở VIP", "Từ chối");
    }

    public void showConfirmOpen(Player player) {
        int idx = Math.max(0, Math.min(player.playerIntrinsic.countOpen, COST_OPEN.length - 1));
        NpcService.gI().createMenuConMeo(player, ConstNpc.CONFIRM_OPEN_INTRINSIC, -1, "Bạn muốn đổi Nội Tại khác\nvới giá là "
                + COST_OPEN[idx] + " Tr vàng ?", "Mở\nNội Tại", "Từ chối");
    }

    public void showConfirmOpenVip(Player player) {
        NpcService.gI().createMenuConMeo(player, ConstNpc.CONFIRM_OPEN_INTRINSIC_VIP, -1,
                "Bạn có muốn mở Nội Tại\nvới giá là 100 ngọc và\ntái lập giá vàng quay lại ban đầu không?", "Mở\nNội VIP", "Từ chối");
    }

    private void changeIntrinsic(Player player) {
        List<Intrinsic> listIntrinsic = getIntrinsicsForPlayer(player);
        player.playerIntrinsic.intrinsic = new Intrinsic(listIntrinsic.get(Util.nextInt(1, listIntrinsic.size() - 1)));
        player.playerIntrinsic.intrinsic.param1 = (short) Util.nextInt(player.playerIntrinsic.intrinsic.paramFrom1, player.playerIntrinsic.intrinsic.paramTo1);
        player.playerIntrinsic.intrinsic.param2 = (short) Util.nextInt(player.playerIntrinsic.intrinsic.paramFrom2, player.playerIntrinsic.intrinsic.paramTo2);
        String name = player.playerIntrinsic.intrinsic.getName();
        int index = name.indexOf(" [");

        if (index != -1) {
            Service.gI().sendThongBao(player, "Bạn nhận được Nội tại:\n" + name.substring(0, index));
        } else {
            Service.gI().sendThongBao(player, "Bạn nhận được Nội tại:\n" + name);
        }

        sendInfoIntrinsic(player);
    }

    public void doinoitai(Player player) {
        List<Intrinsic> listIntrinsic = getIntrinsicsForPlayer(player);
        player.playerIntrinsic.intrinsic = new Intrinsic(listIntrinsic.get(Util.nextInt(1, listIntrinsic.size() - 1)));
        player.playerIntrinsic.intrinsic.param1 = (short) Util.nextInt(player.playerIntrinsic.intrinsic.paramFrom1, player.playerIntrinsic.intrinsic.paramTo1);
        player.playerIntrinsic.intrinsic.param2 = (short) Util.nextInt(player.playerIntrinsic.intrinsic.paramFrom2, player.playerIntrinsic.intrinsic.paramTo2);
        String name = player.playerIntrinsic.intrinsic.getName();
        int index = name.indexOf(" [");
        Service.gI().sendThongBao(player, "Bạn nhận được Nội tại:\n" + (index != -1 ? name.substring(0, index) : name));
        sendInfoIntrinsic(player);
    }

    public void open(Player player) {
        if (player.nPoint.power >= 10000000000L) {
            int idx = Math.max(0, Math.min(player.playerIntrinsic.countOpen, COST_OPEN.length - 1));
            long goldRequire = COST_OPEN[idx] * 1_000_000L;
            synchronized (player.inventory) {
                if (player.inventory.gold >= goldRequire) {
                    player.inventory.gold -= goldRequire;
                    PlayerService.gI().sendInfoHpMpMoney(player);
                    changeIntrinsic(player);
                    if (player.playerIntrinsic.countOpen < COST_OPEN.length - 1) {
                        player.playerIntrinsic.countOpen++;
                    }
                } else {
                    Service.gI().sendThongBao(player, "Bạn không đủ vàng, còn thiếu "
                            + Util.numberToMoney(goldRequire - player.inventory.gold) + " vàng nữa");
                }
            }
        } else {
            Service.gI().sendThongBao(player, "Yêu cầu sức mạnh tối thiểu 10 tỷ");
        }
    }

    public boolean openFreeByTicket(Player player) {
        if (player == null || player.playerIntrinsic == null) {
            return false;
        }
        if (player.nPoint.power < 10_000_000_000L) {
            Service.gI().sendThongBao(player, "Yêu cầu sức mạnh tối thiểu 10 tỷ để đổi Nội Tại!");
            return false;
        }
        changeIntrinsic(player);
        return true;
    }

    public void openVip(Player player) {
        if (player == null || player.nPoint == null || player.inventory == null || player.playerIntrinsic == null) {
            return;
        }
        if (player.nPoint.power >= 10000000000L) {
            int gemRequire = 100;
            synchronized (player.inventory) {
                if (player.inventory.gem >= gemRequire) {
                    player.inventory.gem -= gemRequire;
                    PlayerService.gI().sendInfoHpMpMoney(player);
                    changeIntrinsic(player);
                    player.playerIntrinsic.countOpen = 0;
                } else {
                    Service.gI().sendThongBao(player, "Bạn không có đủ ngọc, còn thiếu "
                            + (gemRequire - player.inventory.gem) + " ngọc nữa");
                }
            }
        } else {
            Service.gI().sendThongBao(player, "Yêu cầu sức mạnh tối thiểu 10 tỷ");
        }
    }

}
