package matches.dai_hoi_vo_thuat;

import consts.ConstNpc;
import consts.ConstTournament;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import matches.giai_dau.WorldMartialArtsTournamentManager;
import npc.Npc;
import player.Inventory;
import player.Player;
import map.service.NpcService;
import services.Service;
import map.service.ChangeMapService;
import utils.TimeUtil;

public class WorldMartialArtsTournamentService extends ConstTournament {

    private static final class RegFee {
        final int tour;
        final int gold;
        final int gem;

        RegFee(int tour, int gold, int gem) {
            this.tour = tour;
            this.gold = gold;
            this.gem = gem;
        }
    }

    private static final Map<Long, RegFee> REG_FEES = new ConcurrentHashMap<>();

    public static void clearRegFees() {
        REG_FEES.clear();
    }

    public static int getTournament() {
        int hours = TimeUtil.getCurrHour();
        switch (hours) {
            case 8, 14, 18 -> {
                return NHI_DONG;
            }
            case 9, 13, 19 -> {
                return SIEU_CAP_1;
            }
            case 10, 15, 20 -> {
                return SIEU_CAP_2;
            }
            case 11, 16, 21 -> {
                return SIEU_CAP_3;
            }
            case 12, 17, 22, 23 -> {
                return NGOAI_HANG;
            }
            default -> {
                return -1;
            }
        }
    }

    public static int getNextTournamentTime() {
        int hours = TimeUtil.getCurrHour() + 1;
        if (hours > 23 || hours < 8) {
            hours = 8;
        }
        return hours;
    }

    public static String sayText() {
        int tour = getTournament();
        return WorldMartialArtsTournamentManager.gI().canReg && tour >= 0 && tour < tournamentNames.length
                ? "Chào mừng bạn đến với đại hội võ thuật\nGiải " + tournamentNames[tour] + " đang có " + WorldMartialArtsTournamentManager.gI().listReg.size() + " người đăng ký thi đấu"
                : "Đã hết hạn đăng ký thi đấu, xin vui lòng chờ đến giải sau vào lúc " + getNextTournamentTime() + "h";
    }

    public static void menu(Npc npc, Player player) {
        if (WorldMartialArtsTournamentManager.gI().round != 0 && WorldMartialArtsTournamentManager.gI().checkPlayer(player.id)) {
            NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, "Bạn được vào vòng " + (WorldMartialArtsTournamentManager.gI().round + 1) + "\nTrận tiếp theo sắp diễn ra, hãy đợi tại đây");
            return;
        }
        boolean canReg = WorldMartialArtsTournamentManager.gI().canReg;
        int tour = getTournament();
        ArrayList<String> menu = new ArrayList<>();
        menu.add("Thông tin\nChi tiết");
        if (canReg && tour != -1) {
            if (!regCheck(player)) {
                menu.add("Đăng kí");
            } else {
                menu.add("Hủy\nđăng kí");
            }
            menu.add("Giải\nSiêu Hạng");
            menu.add("Đại Hội\nVõ Thuật\nLần thứ\n23");
        } else {
            menu.add("Giải\nSiêu Hạng");
            menu.add("Đại Hội\nVõ Thuật\nLần thứ\n23");
            menu.add("Đóng");
        }
        npc.createOtherMenu(player, ConstNpc.BASE_MENU, sayText(), menu.toArray(String[]::new));
    }

    public static void confirm(Npc npc, Player player, int select) {
        boolean canReg = WorldMartialArtsTournamentManager.gI().canReg;
        int tour = getTournament();

        switch (player.idMark.getIndexMenu()) {
            case ConstNpc.DANGKYDHVT_CONFIRM -> {
                if (select == 0 && canReg && tour != -1) {
                    dangky_huy(npc, player);
                }
            }
            case ConstNpc.BASE_MENU -> {
                switch (select) {
                    case 0 ->
                        NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, ConstNpc.THONG_TIN_DAI_HOI_VO_THUAT);
                    case 1 -> {
                        if (canReg && tour != -1) {
                            if (!regCheck(player)) {
                                ArrayList<String> menu = new ArrayList<>();
                                if (tour == NGOAI_HANG) {
                                    menu.add("Giải\n" + tournamentNames[tour] + "\n(" + tournamentGolds[tour] / 1000 + "k vàng)");
                                } else {
                                    menu.add("Giải\n" + tournamentNames[tour] + "\n(" + tournamentGems[tour] + " ngọc)");
                                }
                                menu.add("Từ chối");
                                npc.createOtherMenu(player, ConstNpc.DANGKYDHVT_CONFIRM, "Hiện đang có giải đấu " + tournamentNames[tour] + " bạn có muốn đăng ký không?", menu.toArray(String[]::new));
                            } else {
                                dangky_huy(npc, player);
                            }
                            break;
                        }
                        ChangeMapService.gI().changeMapNonSpaceship(player, 113, player.location.x, 360);
                    }
                    case 2 -> {
                        if (canReg) {
                            ChangeMapService.gI().changeMapNonSpaceship(player, 113, player.location.x, 360);
                            break;
                        }
                        ChangeMapService.gI().changeMapNonSpaceship(player, 129, player.location.x, 360);
                    }
                    case 3 -> {
                        if (canReg) {
                            ChangeMapService.gI().changeMapNonSpaceship(player, 129, player.location.x, 360);
                            break;
                        }
                    }
                }
            }
        }
    }

    public static boolean regCheck(Player player) {
        return WorldMartialArtsTournamentManager.gI().listReg.contains(player.id);
    }

    public static void dangky_huy(Npc npc, Player player) {
        if (npc == null || player == null || player.inventory == null || player.nPoint == null) {
            return;
        }
        if (WorldMartialArtsTournamentManager.gI().listChamp.contains(player.name)) {
            NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, TEXT_DA_VO_DICH);
            return;
        }
        synchronized (WorldMartialArtsTournamentManager.gI().listReg) {
            if (!WorldMartialArtsTournamentManager.gI().canReg) {
                NpcService.gI().createTutorial(player, npc.tempId, npc.avartar,
                        "Đã hết hạn đăng ký thi đấu, xin vui lòng chờ đến giải sau vào lúc " + getNextTournamentTime() + "h");
                return;
            }
            int tour = getTournament();
            if (!WorldMartialArtsTournamentManager.gI().listReg.contains(player.id)) {
                if (tour < 0 || tour >= tournamentNames.length) {
                    NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, "Hiện chưa tới giờ đăng ký giải đấu");
                    return;
                }
                int gold = tournamentGolds[tour];
                int gem = tournamentGems[tour];

                // Nếu không phải giải Ngoại hạng thì kiểm tra power
                if (tour != NGOAI_HANG) {
                    if (player.nPoint.power < 1500000) {
                        if (tour != NHI_DONG) {
                            NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, ConstTournament.TEXT_CHI_CO_THE_THAM_GIA_GIAI_NHI_DONG);
                            return;
                        }
                    } else if (player.nPoint.power < 15000000) {
                        if (tour != SIEU_CAP_1) {
                            NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, ConstTournament.TEXT_CHI_CO_THE_THAM_GIA_GIAI_SIEU_CAP_1);
                            return;
                        }
                    } else if (player.nPoint.power < 150000000) {
                        if (tour != SIEU_CAP_2) {
                            NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, ConstTournament.TEXT_CHI_CO_THE_THAM_GIA_GIAI_SIEU_CAP_2);
                            return;
                        }
                    } else if (player.nPoint.power < 1500000000) {
                        if (tour != SIEU_CAP_3) {
                            NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, ConstTournament.TEXT_CHI_CO_THE_THAM_GIA_GIAI_SIEU_CAP_3);
                            return;
                        }
                    } else {
                        NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, ConstTournament.TEXT_CHI_CO_THE_THAM_GIA_GIAI_NGOAI_HANG);
                        return;
                    }
                }

                synchronized (player.inventory) {
                    if (player.inventory.gold < gold) {
                        NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, "Bạn không đủ vàng, còn thiếu " + (gold - player.inventory.gold) + " vàng nữa");
                        return;
                    }
                    if (player.inventory.getGem() < gem) {
                        NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, "Bạn không đủ ngọc, còn thiếu " + (gem - player.inventory.getGem()) + " ngọc nữa");
                        return;
                    }
                    player.inventory.gold -= gold;
                    player.inventory.subGem(gem);
                    WorldMartialArtsTournamentManager.gI().listReg.add(player.id);
                    REG_FEES.put(player.id, new RegFee(tour, gold, gem));
                }
                Service.gI().sendMoney(player);
                NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, ConstTournament.TEXT_DANG_KY_THANH_CONG.replaceAll("%1", TimeUtil.getCurrHour() + "").replaceAll("%2", TimeUtil.getCurrHour() + "h" + TimeUtil.getCurrMin()));
            } else {
                // Hủy đăng ký và hoàn lại đúng lệ phí đã đóng
                WorldMartialArtsTournamentManager.gI().listReg.remove(player.id);
                RegFee paid = REG_FEES.remove(player.id);
                if (paid != null) {
                    synchronized (player.inventory) {
                        player.inventory.gold = Math.min(Inventory.LIMIT_GOLD, player.inventory.gold + paid.gold);
                        player.inventory.gem = (int) Math.min((long) Integer.MAX_VALUE, (long) player.inventory.gem + paid.gem);
                    }
                    Service.gI().sendMoney(player);
                }
                NpcService.gI().createTutorial(player, npc.tempId, npc.avartar, ConstTournament.TEXT_HUY_DANG_KY);
            }
        }
    }

}
