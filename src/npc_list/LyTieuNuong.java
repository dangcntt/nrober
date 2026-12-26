package npc_list;

import consts.ConstNpc;
import java.util.ArrayList;
import java.util.List;
import minigame.ChonAiDay_Gem;
import minigame.ChonAiDay_Gold;
import npc.Npc;
import player.Inventory;
import player.Player;
import services.Service;
import services_func.Input;
import utils.Util;
import services_func.MiniGame;

public class LyTieuNuong extends Npc {

    public LyTieuNuong(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (!event.EventManager.MINIGAME_LUCKY) {
                Service.gI().sendThongBao(player, "Mini-game Lý Tiểu Nương hiện đang tạm đóng!");
                return;
            }
            createOtherMenu(player, ConstNpc.BASE_MENU, "Mini game.",
                    "Kéo\nBúa\nBao",
                    "Con số\nmay mắn\nthỏi vàng",
                    "Con số\nmay mắn\nngọc xanh",
                    "Chọn ai đây",
                    "Đóng");
            return;
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        String time;
        synchronized (ChonAiDay_Gold.gI()) {
            long remGold = (ChonAiDay_Gold.gI().lastTimeEnd - System.currentTimeMillis()) / 1000;
            if (remGold < 0) {
                remGold = 0;
            }
            time = remGold + " giây";
        }
        String time3;
        synchronized (ChonAiDay_Gem.gI()) {
            long remGem = (ChonAiDay_Gem.gI().lastTimeEnd - System.currentTimeMillis()) / 1000;
            if (remGem < 0) {
                remGem = 0;
            }
            time3 = remGem + " giây";
        }

        if (canOpenNpc(player)) {
            if (!event.EventManager.MINIGAME_LUCKY) {
                Service.gI().sendThongBao(player, "Mini-game Lý Tiểu Nương hiện đang tạm đóng!");
                return;
            }
            if (this.mapId == 5) {
                if (player.idMark.isBaseMenu()) {
                    switch (select) {
                        case 0: // Kéo, Búa, Bao
                            createOtherMenu(player, ConstNpc.KEO_BUA_BAO, "Hãy chọn mức cược.",
                                    "1 Tỷ vàng",
                                    "5 Tỷ vàng",
                                    "10 Tỷ vàng");
                            break;
                        case 1: // Con số may mắn vàng
                            xửLýLựaChọnMiniGame_Gold(player);
                            break;
                        case 2: // Con số may mắn ngọc xanh
                            xửLýLựaChọnMiniGame_Gem(player);
                            break;
                        case 3: // Chọn ai đây
                            createOtherMenu(player, ConstNpc.CHON_AI_DAY, "Trò chơi Chọn Ai Đây đang được diễn ra, nếu bạn tin tưởng mình đang tràn đầy "
                                    + "may mắn thì có thể tham gia thử", "Thể lệ", "Chọn\nVàng", "Chọn\nngọc xanh");
                            break;
                    }
                } else if (player.idMark.getIndexMenu() == ConstNpc.KEO_BUA_BAO) {
                    long tienCuoc = switch (select) {
                        case 0 -> 1_000_000_000L;
                        case 1 -> 5_000_000_000L;
                        case 2 -> 10_000_000_000L;
                        default -> 0L;
                    };
                    if (tienCuoc <= 0) {
                        return;
                    }
                    boolean ok;
                    synchronized (player.inventory) {
                        if (player.inventory.gold < tienCuoc) {
                            ok = false;
                        } else {
                            player.idMark.tempId = tienCuoc;
                            ok = true;
                        }
                    }
                    if (!ok) {
                        Service.gI().sendThongBao(player, "Bạn không đủ vàng để chơi!");
                        return;
                    }
                    createOtherMenu(player, ConstNpc.OTT, "Bạn muốn ra gì?", "Kéo", "Búa", "Bao", "Hủy");
                } else if (player.idMark.getIndexMenu() == ConstNpc.OTT) {
                    long tienCuoc;
                    synchronized (player.inventory) {
                        tienCuoc = player.idMark.tempId;
                        player.idMark.tempId = 0;
                    }
                    if (select >= 0 && select < 3) {
                        if (tienCuoc <= 0) {
                            Service.gI().sendThongBao(player, "Vui lòng chọn mức cược trước khi chơi!");
                            return;
                        }
                        String[] options = new String[]{"Kéo", "Búa", "Bao"};
                        int machineChoice = (int) (Math.random() * 3);

                        player.idMark.setOtt(select);
                        String playerChoice = options[select];
                        String machineChoiceStr = options[machineChoice];

                        int outcome = 0; // -1: not enough, 0: draw, 1: win, 2: lose
                        long reward = 0L;
                        String result = getResult(playerChoice, machineChoiceStr);
                        synchronized (player.inventory) {
                            if (player.inventory.gold < tienCuoc) {
                                outcome = -1;
                            } else if (result.equals("Hòa")) {
                                outcome = 0;
                            } else if (result.equals("Thắng")) {
                                reward = tienCuoc * 96 / 100;
                                if (reward > 0) {
                                    player.inventory.gold = (reward > Inventory.LIMIT_GOLD - player.inventory.gold)
                                            ? Inventory.LIMIT_GOLD
                                            : player.inventory.gold + reward;
                                }
                                outcome = 1;
                            } else {
                                player.inventory.gold -= tienCuoc;
                                outcome = 2;
                            }
                        }
                        if (outcome == -1) {
                            Service.gI().sendThongBao(player, "Bạn không đủ vàng để chơi!");
                        } else if (outcome == 0) {
                            Service.gI().sendThongBao(player, "Hòa!");
                        } else if (outcome == 1) {
                            Service.gI().sendMoney(player);
                            Service.gI().sendThongBao(player, "Bạn thắng và nhận được " + Util.numberToMoney(reward) + " vàng!");
                        } else {
                            Service.gI().sendMoney(player);
                            Service.gI().sendThongBao(player, "Bạn thua và mất " + Util.numberToMoney(tienCuoc) + " vàng!");
                        }
                    }
                } else if (player.idMark.getIndexMenu() == ConstNpc.CON_SO_MAY_MAN_NGOC_XANH) {
                    xửLýConSoMayManGem(player, select);
                } else if (player.idMark.getIndexMenu() == ConstNpc.CON_SO_MAY_MAN_VANG) {
                    xửLýConSoMayManGold(player, select);
                } else if (player.idMark.getIndexMenu() == ConstNpc.CHON_AI_DAY) {
                    xửLýChonAiDay(player, select, time);
                } else if (player.idMark.getIndexMenu() == ConstNpc.CHON_AI_DAY_VANG) {
                    xửLýChonAiDayVang(player, select, time);
                } else if (player.idMark.getIndexMenu() == ConstNpc.CHON_AI_DAY_NGOC) {
                    xửLýChonAiDayGem(player, select, time3);
                } else if (player.idMark.getIndexMenu() == ConstNpc.UPDATE_CHON_AI_DAY_NGOC) {
                    switch (select) {
                        case 0:
                            createOtherMenu(player, ConstNpc.UPDATE_CHON_AI_DAY_NGOC, "Thời gian từ 8h đến hết 21h59 hằng ngày\n"
                                    + "Mỗi lượt được chọn 10 con số từ 0 đến 99\n"
                                    + "Thời gian mỗi lượt là 5 phút", "Cập nhật", "Đóng");
                            break;
                    }
                }
            }
        }
    }

    private String getResult(String playerChoice, String machineChoice) {
        if (playerChoice.equals(machineChoice)) {
            return "Hòa";
        } else if (playerChoice.equals("Kéo") && machineChoice.equals("Búa")
                || playerChoice.equals("Búa") && machineChoice.equals("Bao")
                || playerChoice.equals("Bao") && machineChoice.equals("Kéo")) {
            return "Thắng";
        } else {
            return "Thua";
        }
    }

    private void xửLýLựaChọnMiniGame_Gem(Player player) {

        String KQ = String.valueOf(MiniGame.gI().MiniGame_S1_Gem.result);
        String Money = String.valueOf(MiniGame.gI().MiniGame_S1_Gem.rewardAmount);
        String second = String.valueOf(MiniGame.gI().MiniGame_S1_Gem.second);
        String number = MiniGame.gI().MiniGame_S1_Gem.strNumber((int) player.id);

        StringBuilder previousResults = new StringBuilder("Lịch sử: ");
        List<Long> gemHistory = MiniGame.gI().MiniGame_S1_Gem.dataKQ_CSMM;
        List<Long> gemSnapshot = null;
        if (gemHistory != null) {
            synchronized (gemHistory) {
                gemSnapshot = new ArrayList<>(gemHistory);
            }
        }
        if (gemSnapshot != null && !gemSnapshot.isEmpty()) {
            int maxResultsToShow = Math.min(10, gemSnapshot.size());
            for (int i = gemSnapshot.size() - maxResultsToShow; i < gemSnapshot.size(); i++) {
                previousResults.append(gemSnapshot.get(i));
                if (i < gemSnapshot.size() - 1) {
                    previousResults.append(", ");
                }
            }
        } else {
            previousResults.append("Chưa có");
        }

        String npcSay = ""
                + "Kết quả giải trước: " + KQ + "\n"
                + previousResults.toString() + "\n"
                + "Tổng giải thưởng: " + Money + " ngọc\n"
                + "<" + second + ">giây\n"
                + (number != null && !number.isEmpty() ? "Các số bạn chọn: " + number : "Bạn chưa chọn số nào.");
        String[] Menus = {
                "Cập nhật",
                "1 Số\n" + MiniGame.gI().MiniGame_S1_Gem.cost + " ngọc xanh",
                "Ngẫu nhiên\n1 số lẻ\n" + MiniGame.gI().MiniGame_S1_Gem.cost + " ngọc xanh",
                "Ngẫu nhiên\n1 số chẵn\n" + MiniGame.gI().MiniGame_S1_Gem.cost + " ngọc xanh",
                "Hướng\ndẫn\nthêm",
                "Đóng"
        };
        createOtherMenu(player, ConstNpc.CON_SO_MAY_MAN_NGOC_XANH, npcSay, Menus);
        return;
    }

    private void xửLýLựaChọnMiniGame_Gold(Player player) {

        String KQ = String.valueOf(MiniGame.gI().MiniGame_S1_Gold.result);
        String Money = Util.mumberToBlue(MiniGame.gI().MiniGame_S1_Gold.rewardAmount);
        String second = String.valueOf(MiniGame.gI().MiniGame_S1_Gold.second);
        String number = MiniGame.gI().MiniGame_S1_Gold.strNumber((int) player.id);

        StringBuilder previousResults = new StringBuilder("Lịch sử: ");
        List<Long> goldHistory = MiniGame.gI().MiniGame_S1_Gold.dataKQ_CSMM;
        List<Long> goldSnapshot = null;
        if (goldHistory != null) {
            synchronized (goldHistory) {
                goldSnapshot = new ArrayList<>(goldHistory);
            }
        }
        if (goldSnapshot != null && !goldSnapshot.isEmpty()) {
            int maxResultsToShow = Math.min(10, goldSnapshot.size());
            for (int i = goldSnapshot.size() - maxResultsToShow; i < goldSnapshot.size(); i++) {
                previousResults.append(goldSnapshot.get(i));
                if (i < goldSnapshot.size() - 1) {
                    previousResults.append(", ");
                }
            }
        } else {
            previousResults.append("Chưa có");
        }

        String npcSay = ""
                + "Kết quả giải trước: " + KQ + "\n"
                + previousResults.toString() + "\n"
                + "Tổng giải thưởng: " + Money + " thỏi vàng\n"
                + "<" + second + ">giây\n"
                + (number != null && !number.isEmpty() ? "Các số bạn chọn: " + number : "Bạn chưa chọn số nào.");
        String[] Menus = {
                "Cập nhật",
                "1 Số\n" + MiniGame.gI().MiniGame_S1_Gold.cost + " thỏi vàng", // Sử dụng cost của Gold
                "Ngẫu nhiên\n1 số lẻ\n" + MiniGame.gI().MiniGame_S1_Gold.cost + " thỏi vàng",
                "Ngẫu nhiên\n1 số chẵn\n" + MiniGame.gI().MiniGame_S1_Gold.cost + " thỏi vàng",
                "Hướng\ndẫn\nthêm",
                "Đóng"
        };
        createOtherMenu(player, ConstNpc.CON_SO_MAY_MAN_VANG, npcSay, Menus);
        return;
    }

    private void xửLýConSoMayManGem(Player player, int select) {
        switch (select) {
            case 0: // cập nhật
                xửLýLựaChọnMiniGame_Gem(player);
                break;
            case 1: // chọn 1 số
                Input.gI().createFormConSoMayMan_Gem(player);
                break;
            case 2: // chọn 1 số lẻ
                MiniGame.gI().MiniGame_S1_Gem.ramdom1SoLe(player);
                break;
            case 3: // chọn 1 số chẵn
                MiniGame.gI().MiniGame_S1_Gem.ramdom1SoChan(player);
                break;
            case 4:
                createOtherMenu(player, 1, "Thời gian từ 8h đến hết 21h59 hằng ngày\n"
                        + "Mỗi lượt được chọn 10 con số từ 0 đến 99\n"
                        + "Thời gian mỗi lượt là 5 phút.", "Đồng ý");
                break;
        }
    }

    private void xửLýConSoMayManGold(Player player, int select) {
        switch (select) {
            case 0: // cập nhật
                xửLýLựaChọnMiniGame_Gold(player);
                break;
            case 1: // chọn 1 số
                Input.gI().createFormConSoMayMan_Gold(player);
                break;
            case 2: // chọn 1 số lẻ
                MiniGame.gI().MiniGame_S1_Gold.ramdom1SoLe(player);
                break;
            case 3: // chọn 1 số chẵn
                MiniGame.gI().MiniGame_S1_Gold.ramdom1SoChan(player);
                break;
            case 4:
                createOtherMenu(player, 1, "Thời gian từ 8h đến hết 21h59 hằng ngày\n"
                        + "Mỗi lượt được chọn 10 con số từ 0 đến 99\n"
                        + "Thời gian mỗi lượt là 5 phút.", "Đồng ý");
                break;
        }
    }

    private void xửLýChonAiDay(Player player, int select, String time) {
        switch (select) {
            case 0:
                createOtherMenu(player, ConstNpc.IGNORE_MENU, "Mỗi lượt chơi có 6 giải thưởng\n"
                        + "Được chọn tối đa 10 lần mỗi giải\n"
                        + "Thời gian 1 lượt chọn là 5 phút\n"
                        + "Khi hết giờ, hệ thống sẽ ngẫu nhiên chọn ra 1 người may mắn\n"
                        + "của từng giải và trao thưởng.\n"
                        + "Lưu ý: Nếu tham gia bằng Ngọc Xanh hoặc Hồng ngọc thì người thắng sẽ nhận thưởng là hồng ngọc.", "OK");
                break;
            case 1:
                createOtherMenu(player, ConstNpc.CHON_AI_DAY_VANG, "Tổng giải thường: " + Util.numberToMoney(ChonAiDay_Gold.gI().goldNormar) + " vàng, cơ hội trúng của bạn là: " + player.percentGold(0) + "%\n"
                        + "Tổng giải VIP: " + Util.numberToMoney(ChonAiDay_Gold.gI().goldVip) + " vàng, cơ hội trúng của bạn là: " + player.percentGold(1) + "%\n"
                        + "Thời gian còn lại: " + time, "Cập nhật", "Thường\n1 triệu\nvàng", "VIP\n10 triệu\nvàng", "Đóng");
                break;
            case 2:
                createOtherMenu(player, ConstNpc.CHON_AI_DAY_NGOC, "Tổng giải thường: " + Util.numberToMoney(ChonAiDay_Gem.gI().gemNormar) + " hồng ngọc, cơ hội trúng của bạn là: " + player.percentGem(0) + "%\nTổng giải VIP: " + Util.numberToMoney(ChonAiDay_Gem.gI().gemVip) + " hồng ngọc, cơ hội trúng của bạn là: " + player.percentGem(1) + "%\n Thời gian còn lại: " + time, "Cập nhật", "Thường\n10 ngọc\nxanh", "VIP\n100 ngọc\nxanh", "Đóng");
                break;
        }
    }

    private void xửLýChonAiDayVang(Player player, int select, String time) {
        switch (select) {
            case 0:
                createOtherMenu(player, ConstNpc.CHON_AI_DAY_VANG, "Tổng giải thường: " + Util.numberToMoney(ChonAiDay_Gold.gI().goldNormar) + " vàng, cơ hội trúng của bạn là: " + player.percentGold(0) + "%\nTổng giải VIP: " + Util.numberToMoney(ChonAiDay_Gold.gI().goldVip) + " vàng, cơ hội trúng của bạn là: " + player.percentGold(1) + "%\n Thời gian còn lại: " + time, "Cập nhật", "Thường\n1 triệu\nvàng", "VIP\n10 triệu\nvàng", "Đóng");
                break;
            case 1:
                xửLýThuong1TrieuVang(player);
                break;
            case 2:
                xửLýVIP10TrieuVang(player);
                break;
        }
    }

    private void xửLýChonAiDayGem(Player player, int select, String time) {
        switch (select) {
            case 0:
                createOtherMenu(player, ConstNpc.CHON_AI_DAY_NGOC, "Tổng giải thường: " + Util.numberToMoney(ChonAiDay_Gem.gI().gemNormar) + " hồng ngọc, cơ hội trúng của bạn là: " + player.percentGem(0) + "%\nTổng giải VIP: " + Util.numberToMoney(ChonAiDay_Gem.gI().gemVip) + " hồng ngọc, cơ hội trúng của bạn là: " + player.percentGem(1) + "%\n Thời gian còn lại: " + time, "Cập nhật", "Thường\n10 ngọc\nxanh", "VIP\n100 ngọc\nxanh", "Đóng");
                break;
            case 1:
                xửLýThuong10NgocXanh(player);
                break;
            case 2:
                xửLýVIP100NgocXanh(player);
                break;
        }
    }

    private void xửLýThuong1TrieuVang(Player player) {
        try {
            if (player == null || player.inventory == null) {
                return;
            }
            boolean placed = false;
            boolean limitReached = false;
            String menuText = null;
            synchronized (ChonAiDay_Gold.gI()) {
                long remain = (ChonAiDay_Gold.gI().lastTimeEnd - System.currentTimeMillis()) / 1000;
                if (remain < 0) {
                    remain = 0;
                }
                String time = remain + " giây";
                synchronized (player.inventory) {
                    if (player.goldNormar >= 10_000_000) {
                        limitReached = true;
                    } else if (player.inventory.gold >= 1_000_000) {
                        player.inventory.gold -= 1_000_000;
                        player.goldNormar += 1_000_000;
                        ChonAiDay_Gold.gI().goldNormar += 1_000_000;
                        ChonAiDay_Gold.gI().addPlayerNormar(player);
                        menuText = "Tổng giải thường: " + Util.numberToMoney(ChonAiDay_Gold.gI().goldNormar) + " vàng, cơ hội trúng của bạn là: " + player.percentGold(0) + "%\nTổng giải VIP: " + Util.numberToMoney(ChonAiDay_Gold.gI().goldVip) + " vàng, cơ hội trúng của bạn là: " + player.percentGold(1) + "%\n Thời gian còn lại: " + time;
                        placed = true;
                    }
                }
            }
            if (placed) {
                Service.gI().sendMoney(player);
                createOtherMenu(player, ConstNpc.CHON_AI_DAY_VANG, menuText, "Cập nhật", "Thường\n1 triệu\nvàng", "VIP\n10 triệu\nvàng", "Đóng");
            } else if (limitReached) {
                Service.gI().sendThongBao(player, "Bạn đã chọn tối đa 10 lần cho giải thường trong lượt này");
            } else {
                Service.gI().sendThongBao(player, "Bạn không đủ vàng");
            }
        } catch (Exception ex) {
        }
    }

    private void xửLýVIP10TrieuVang(Player player) {
        try {
            if (player == null || player.inventory == null) {
                return;
            }
            boolean placed = false;
            boolean limitReached = false;
            String menuText = null;
            synchronized (ChonAiDay_Gold.gI()) {
                long remain = (ChonAiDay_Gold.gI().lastTimeEnd - System.currentTimeMillis()) / 1000;
                if (remain < 0) {
                    remain = 0;
                }
                String time = remain + " giây";
                synchronized (player.inventory) {
                    if (player.goldVIP >= 100_000_000) {
                        limitReached = true;
                    } else if (player.inventory.gold >= 10_000_000) {
                        player.inventory.gold -= 10_000_000;
                        player.goldVIP += 10_000_000;
                        ChonAiDay_Gold.gI().goldVip += 10_000_000;
                        ChonAiDay_Gold.gI().addPlayerVIP(player);
                        menuText = "Tổng giải thường: " + Util.numberToMoney(ChonAiDay_Gold.gI().goldNormar) + " vàng, cơ hội trúng của bạn là: " + player.percentGold(0) + "%\nTổng giải VIP: " + Util.numberToMoney(ChonAiDay_Gold.gI().goldVip) + " vàng, cơ hội trúng của bạn là: " + player.percentGold(1) + "%\n Thời gian còn lại: " + time;
                        placed = true;
                    }
                }
            }
            if (placed) {
                Service.gI().sendMoney(player);
                createOtherMenu(player, ConstNpc.CHON_AI_DAY_VANG, menuText, "Cập nhật", "Thường\n1 triệu\nvàng", "VIP\n10 triệu\nvàng", "Đóng");
            } else if (limitReached) {
                Service.gI().sendThongBao(player, "Bạn đã chọn tối đa 10 lần cho giải VIP trong lượt này");
            } else {
                Service.gI().sendThongBao(player, "Bạn không đủ vàng");
            }
        } catch (Exception ex) {
        }
    }

    private void xửLýThuong10NgocXanh(Player player) {
        try {
            if (player == null || player.inventory == null) {
                return;
            }
            boolean placed = false;
            boolean limitReached = false;
            String menuText = null;
            synchronized (ChonAiDay_Gem.gI()) {
                long remain = (ChonAiDay_Gem.gI().lastTimeEnd - System.currentTimeMillis()) / 1000;
                if (remain < 0) {
                    remain = 0;
                }
                String time = remain + " giây";
                synchronized (player.inventory) {
                    if (player.gemNormar >= 100) {
                        limitReached = true;
                    } else if (player.inventory.gem >= 10) {
                        player.inventory.gem -= 10;
                        player.gemNormar += 10;
                        ChonAiDay_Gem.gI().gemNormar += 10;
                        ChonAiDay_Gem.gI().addPlayerNormar(player);
                        menuText = "Tổng giải thường: " + Util.numberToMoney(ChonAiDay_Gem.gI().gemNormar) + " hồng ngọc, cơ hội trúng của bạn là: " + player.percentGem(0) + "%\nTổng giải VIP: " + Util.numberToMoney(ChonAiDay_Gem.gI().gemVip) + " hồng ngọc, cơ hội trúng của bạn là: " + player.percentGem(1) + "%\n Thời gian còn lại: " + time;
                        placed = true;
                    }
                }
            }
            if (placed) {
                Service.gI().sendMoney(player);
                createOtherMenu(player, ConstNpc.CHON_AI_DAY_NGOC, menuText, "Cập nhật", "Thường\n10 ngọc\nxanh", "VIP\n100 ngọc\nxanh", "Đóng");
            } else if (limitReached) {
                Service.gI().sendThongBao(player, "Bạn đã chọn tối đa 10 lần cho giải thường trong lượt này");
            } else {
                Service.gI().sendThongBao(player, "Bạn không đủ ngọc xanh");
            }
        } catch (Exception ex) {
        }
    }

    private void xửLýVIP100NgocXanh(Player player) {
        try {
            if (player == null || player.inventory == null) {
                return;
            }
            boolean placed = false;
            boolean limitReached = false;
            String menuText = null;
            synchronized (ChonAiDay_Gem.gI()) {
                long remain = (ChonAiDay_Gem.gI().lastTimeEnd - System.currentTimeMillis()) / 1000;
                if (remain < 0) {
                    remain = 0;
                }
                String time = remain + " giây";
                synchronized (player.inventory) {
                    if (player.gemVIP >= 1_000) {
                        limitReached = true;
                    } else if (player.inventory.gem >= 100) {
                        player.inventory.gem -= 100;
                        player.gemVIP += 100;
                        ChonAiDay_Gem.gI().gemVip += 100;
                        ChonAiDay_Gem.gI().addPlayerVIP(player);
                        menuText = "Tổng giải thường: " + Util.numberToMoney(ChonAiDay_Gem.gI().gemNormar) + " hồng ngọc, cơ hội trúng của bạn là: " + player.percentGem(0) + "%\nTổng giải VIP: " + Util.numberToMoney(ChonAiDay_Gem.gI().gemVip) + " hồng ngọc, cơ hội trúng của bạn là: " + player.percentGem(1) + "%\n Thời gian còn lại: " + time;
                        placed = true;
                    }
                }
            }
            if (placed) {
                Service.gI().sendMoney(player);
                createOtherMenu(player, ConstNpc.CHON_AI_DAY_NGOC, menuText, "Cập nhật", "Thường\n10 ngọc\nxanh", "VIP\n100 ngọc\nxanh", "Đóng");
            } else if (limitReached) {
                Service.gI().sendThongBao(player, "Bạn đã chọn tối đa 10 lần cho giải VIP trong lượt này");
            } else {
                Service.gI().sendThongBao(player, "Bạn không đủ ngọc xanh");
            }
        } catch (Exception ex) {
        }
    }
}