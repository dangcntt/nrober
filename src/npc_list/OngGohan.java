package npc_list;

import consts.ConstNpc;
import consts.ConstTask;
import data.LocalManager;
import item.Item;
import java.sql.Connection;
import java.sql.PreparedStatement;
import map.service.NpcService;
import network.MySession;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.PetService;
import services.Service;
import services.TaskService;
import services_func.Input;
import shop.ShopService;
import utils.Logger;
import utils.Util;

public class OngGohan extends Npc {

    public OngGohan(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    int costNapVang = 1;

    int[][] napVang = {{20000, 30}, {50000, 100}, {100000, 375}, {500000, 2500}, {1000000, 6000}, {2000000, 14000}, {5000000, 40000}};

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (!TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
                MySession session = player.getSession();
                if (session == null) {
                    return;
                }
                this.createOtherMenu(player, ConstNpc.BASE_MENU,
                        "\n\b|7|Con đang có :" + session.vnd + " VND\n|0|"
                        + "\nDùng COIN, VND hãy qua QUY LÃO ở đảo Kame nhé!!!"
                        + "\n Con có thể nhận quà nạp mốc, đua top sự kiện tại Quy Lão Kame\n"
                        + "Mở thành viên tại đây\n|1|"
                        + "Lưu ý: Chỉ giao dịch nạp tiền qua duy nhất qua admin key vàng"
                        + "\nmọi rủi ro tự chịu nếu không chấp hành.",
                        "GiftCode",//0
                        "Hỗ trợ\nnhiệm vụ",
                        "Mở Thành Viên");

            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (player.idMark.isBaseMenu()) {
                switch (select) {
                    case 0: // mã quà tặng
                        Input.gI().createFormGiftCode(player);
                        break;
                        case 1:
                        int curTask = TaskService.gI().getIdTask(player);
                        if (curTask >= ConstTask.TASK_18_0 && curTask < ConstTask.TASK_19_0) {
                            player.playerTask.taskMain = TaskService.gI().getTaskMainById(player, 19);
                            player.playerTask.taskMain.index = 0;
                            TaskService.gI().sendTaskMain(player);
                            Service.gI().sendThongBao(player, "Đã hỗ trợ chuyển sang nhiệm vụ 19 (Tìm diệt đệ tử Fide)!");
                        } else {
                            Service.gI().sendThongBao(player, "Chỉ hỗ trợ chuyển nhiệm vụ 18 (lính tay sai Fide) sang nhiệm vụ 19 (Tìm diệt đệ tử Fide).");
                        }
                        break;
                        case 2:
                        MySession session = player.getSession();
                        if (session == null) {
                            return;
                        }
                        synchronized (session) {
                            if (session.actived) {
                                npcChat(player, "Đã mở thành viên!");
                                return;
                            }

                            boolean doneTask = TaskService.gI().getIdTask(player) >= ConstTask.TASK_21_3;
                            boolean enoughCash = session.vnd >= 10000;

                            if (doneTask || enoughCash) {
                                int cost = doneTask ? 0 : 10000;
                                if (activateMembership(player, session, cost)) {
                                    session.actived = true;
                                    InventoryService.gI().sendItemBags(player);
                                    Service.gI().sendMoney(player);
                                    npcChat(player, "Đã mở thành viên thành công!");
                                } else {
                                    npcChat(player, "Mở thành viên thất bại!");
                                }
                            } else {
                                npcChat(player,
                                        "Cần hoàn thành nhiệm vụ Fide cấp 3 hoặc có 10k vnđ để mở thành viên!");
                            }
                        }
                        break;
                    
                }
            }
        }
    }

    private boolean activateMembership(Player player, MySession session, int cost) {
        String sql = cost <= 0
                ? "UPDATE account SET active = 1 WHERE id = ?"
                : "UPDATE account SET vnd = vnd - ?, active = 1 WHERE id = ? AND vnd >= ?";
        try (Connection con = LocalManager.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            if (cost <= 0) {
                ps.setInt(1, session.userId);
            } else {
                ps.setInt(1, cost);
                ps.setInt(2, session.userId);
                ps.setInt(3, cost);
            }
            if (ps.executeUpdate() != 1) {
                return false;
            }
            if (cost > 0) {
                session.vnd = Math.max(0, session.vnd - cost);
            }
            return true;
        } catch (Exception e) {
            Logger.logException(OngGohan.class, e, "Lỗi mở thành viên " + player.name);
            return false;
        }
    }
}
    

