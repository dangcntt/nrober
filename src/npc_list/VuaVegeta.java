package npc_list;

import clan.Clan;
import consts.ConstNpc;
import consts.ConstPlayer;
import java.util.ArrayList;
import npc.Npc;
import player.Player;
import services.ItemService;
import map.service.NpcService;
import services.RewardService;
import services.Service;
import shop.ShopService;
import services.TaskService;
import map.service.ChangeMapService;
import services_func.Input;
import services.PlayerService;
import skill.Skill;
import utils.Logger;
import utils.SkillUtil;
import utils.TimeUtil;
import utils.Util;

public class VuaVegeta extends Npc {

    public VuaVegeta(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            if (!TaskService.gI().checkDoneTaskTalkNpc(player, this)) {
                if (player.gender != ConstPlayer.XAYDA) {
                    NpcService.gI().createTutorial(player, tempId, avartar, "Con hãy về hành tinh của mình mà thể hiện");
                    return;
                }
                ArrayList<String> menu = new ArrayList<>();
                menu.add("Nhiệm vụ");
                menu.add("Học\nKỹ năng");

                String[] menus = menu.toArray(String[]::new);
                createOtherMenu(player, ConstNpc.BASE_MENU,
                        "Chào con, ta rất vui khi gặp được con\nCon muốn làm gì nào ?", menus);
            }
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (player.idMark.isBaseMenu()) {
                handleBaseMenu(player, select);
            } else if (player.idMark.getIndexMenu() == 12) {
                handleSkillLearning(player, select);
            } else if (player.idMark.getIndexMenu() == 13) {
                handleCancelSkillLearning(player, select);
            }
        }
    }

    private void handleBaseMenu(Player player, int select) {
        switch (select) {
            case 0 -> {
                if (player.playerTask != null && player.playerTask.taskMain != null
                        && player.playerTask.taskMain.subTasks != null
                        && player.playerTask.taskMain.index >= 0
                        && player.playerTask.taskMain.index < player.playerTask.taskMain.subTasks.size()) {
                    NpcService.gI().createTutorial(player, tempId, avartar, player.playerTask.taskMain.subTasks.get(player.playerTask.taskMain.index).name);
                }
            }
            case 1 ->
                handleSkillLearningMenu(player);
        }
    }

    private void handleSkillLearningMenu(Player player) {
        int finishedSkillItemId = -1;
        int learningSkillItemId = -1;
        long timeLeft = 0;
        synchronized (player.inventory) {
            if (player.LearnSkill.Time != -1) {
                timeLeft = player.LearnSkill.Time - System.currentTimeMillis();
                if (timeLeft <= 0) {
                    finishedSkillItemId = player.LearnSkill.ItemTemplateSkillId;
                    player.LearnSkill.Time = -1;
                    player.LearnSkill.ItemTemplateSkillId = -1;
                    player.LearnSkill.Potential = 0;
                } else {
                    learningSkillItemId = player.LearnSkill.ItemTemplateSkillId;
                }
            }
        }
        if (finishedSkillItemId != -1) {
            learnSkill(player, finishedSkillItemId);
            return;
        }
        if (learningSkillItemId != -1) {
            var ngoc = 5;
            if (timeLeft / 600_000 >= 2) {
                ngoc += timeLeft / 600_000;
            }
            try {
                var itemTpl = ItemService.gI().getTemplate(learningSkillItemId);
                var skillTpl = SkillUtil.findSkillTemplate(SkillUtil.getTempSkillSkillByItemID(learningSkillItemId));
                if (itemTpl == null || itemTpl.name == null || itemTpl.name.isEmpty() || skillTpl == null) {
                    Service.gI().sendThongBao(player, "Thông tin kỹ năng đang học không hợp lệ.");
                    return;
                }
                String[] subName = itemTpl.name.split("");
                byte level = Byte.parseByte(subName[subName.length - 1]);
                createOtherMenu(player, 12,
                        "Con đang học kỹ năng\n" + skillTpl.name
                        + " cấp " + level + "\nThời gian còn lại " + TimeUtil.getTime(timeLeft),
                        "Học Cấp tốc " + ngoc + " ngọc", "Huỷ", "Bỏ qua");
            } catch (Exception e) {
                Logger.log(e.toString());
                Service.gI().sendThongBao(player, "Thông tin kỹ năng đang học không hợp lệ.");
            }
        } else {
            ShopService.gI().opendShop(player, "QUY_LAO", false);
        }
    }

    private void handleSkillLearning(Player player, int select) {
        switch (select) {
            case 0 -> {
                int skillItemId = -1;
                boolean paidGem = false;
                boolean notEnoughGem = false;
                synchronized (player.inventory) {
                    if (player.LearnSkill.Time == -1) {
                        return;
                    }
                    var time = player.LearnSkill.Time - System.currentTimeMillis();
                    if (time <= 0) {
                        skillItemId = player.LearnSkill.ItemTemplateSkillId;
                        player.LearnSkill.Time = -1;
                        player.LearnSkill.ItemTemplateSkillId = -1;
                        player.LearnSkill.Potential = 0;
                    } else {
                        var ngoc = 5;
                        if (time / 600_000 >= 2) {
                            ngoc += time / 600_000;
                        }
                        if (player.inventory.gem < ngoc) {
                            notEnoughGem = true;
                        } else {
                            player.inventory.subGem(ngoc);
                            paidGem = true;
                            skillItemId = player.LearnSkill.ItemTemplateSkillId;
                            player.LearnSkill.Time = -1;
                            player.LearnSkill.ItemTemplateSkillId = -1;
                            player.LearnSkill.Potential = 0;
                        }
                    }
                }
                if (notEnoughGem) {
                    Service.gI().sendThongBao(player, "Bạn không có đủ ngọc");
                    return;
                }
                if (paidGem) {
                    Service.gI().sendMoney(player);
                }
                if (skillItemId != -1) {
                    learnSkill(player, skillItemId);
                }
            }
            case 1 ->
                createOtherMenu(player, 13, "Con có muốn huỷ học kỹ năng này và nhận lại 50% số tiềm năng không ?", "Ok", "Đóng");
        }
    }

    private void handleCancelSkillLearning(Player player, int select) {
        if (select != 0) {
            return;
        }
        long refund = 0L;
        boolean cancelled = false;
        synchronized (player.inventory) {
            if (player.LearnSkill.Time != -1) {
                refund = Math.max(0L, player.LearnSkill.Potential / 2L);
                player.LearnSkill.Time = -1;
                player.LearnSkill.ItemTemplateSkillId = -1;
                player.LearnSkill.Potential = 0;
                if (refund > 0) {
                    player.nPoint.tiemNang += refund;
                }
                cancelled = true;
            }
        }
        if (cancelled) {
            if (refund > 0) {
                Service.gI().point(player);
            }
            Service.gI().sendThongBao(player, "Đã huỷ học kỹ năng và nhận lại " + Util.numberToMoney(refund) + " tiềm năng!");
        }
    }

    private void learnSkill(Player player, int itemTemplateSkillId) {
        try {
            var tpl = ItemService.gI().getTemplate(itemTemplateSkillId);
            if (tpl == null || tpl.name == null || tpl.name.isEmpty()) {
                return;
            }
            String[] subName = tpl.name.split("");
            byte level = Byte.parseByte(subName[subName.length - 1]);
            Skill curSkill = SkillUtil.createSkill(SkillUtil.getTempSkillSkillByItemID(itemTemplateSkillId), level);
            if (curSkill == null) {
                return;
            }
            player.BoughtSkill.add(itemTemplateSkillId);
            SkillUtil.setSkill(player, curSkill);
            var msg = Service.gI().messageSubCommand((byte) 62);
            try {
                msg.writer().writeShort(curSkill.skillId);
                player.sendMessage(msg);
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
            PlayerService.gI().sendInfoHpMpMoney(player);
        } catch (Exception e) {
            Logger.log(e.toString());
        }
    }
}
