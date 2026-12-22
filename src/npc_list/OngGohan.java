package npc_list;

import consts.ConstNpc;
import consts.ConstTask;
import database.PlayerDAO;
import item.Item;
import map.service.NpcService;
import npc.Npc;
import player.Player;
import services.InventoryService;
import services.ItemService;
import services.PetService;
import services.Service;
import services.TaskService;
import services_func.Input;
import shop.ShopService;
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

                this.createOtherMenu(player, ConstNpc.BASE_MENU,
                        "\n\b|7|Con đang có :" + player.getSession().vnd + " VND\n|0|"
                        + "\nDùng COIN, VND hãy qua NPC NAPPA, QUY LÃO ở đảo Kame nhé!!!"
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
                        if (TaskService.gI().getIdTask(player) >= ConstTask.TASK_18_0 && TaskService.gI().getIdTask(player) < ConstTask.TASK_20_0) {
                            player.playerTask.taskMain.id = 19;
                            player.playerTask.taskMain.index = 0;
                            TaskService.gI().sendNextTaskMain(player);
                            Service.gI().sendThongBao(player, "Bạn đã được hỗ trợ nhiệm vụ thành công");
                        } else {
                            Service.gI().sendThongBao(player, "Chỉ hỗ trợ nhiệm vụ DHVT, Trung úy trắng");
                        }
                        break;
                        case 2:

                        if (player.getSession().actived) {

                            npcChat(player, "Đã mở thành viên!");
                            return;
                        }

                        boolean doneTask
                                = TaskService.gI().getIdTask(player) >= ConstTask.TASK_23_3;

                        boolean enoughCash
                                = player.getSession().vnd >= 10000;

                        if (doneTask || enoughCash) {

                            player.getSession().actived = true;

                            int cost = enoughCash ? 10000 : 0;

                            if (PlayerDAO.MuaThanhVien(player, cost)) {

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
            } 
                    
                    
                    
                }

            }
        }
    

