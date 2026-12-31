package boss.luyen_tap_tu_dong;

import boss.BossID;
import consts.BossStatus;
import boss.BossesData;
import static consts.BossType.PHOBAN;
import database.PlayerDAO;
import database.TraningDAO;
import player.Player;
import services.Service;
import map.service.ChangeMapService;
import server.Manager;
import static server.Manager.isTopWhisChanged;
import utils.Util;

public class Whis extends TrainingBoss {

    public Whis(Player player) throws Exception {
        super(PHOBAN, BossID.WHIS, BossesData.WHIS);
        playerAtt = player;
        Service.gI().setPos0(player, 488, 360);
    }

    private long lastJoinMapTime;
    private boolean isTele;
    private boolean isChatS;
    private long level;

    @Override
    public void joinMap() {
        if (playerAtt == null || playerAtt.zone == null || playerAtt.traning == null) {
            this.leaveMap();
            return;
        }
        this.zone = playerAtt.zone;
        this.level = Math.max(1L, (long) playerAtt.traning.getTop() + 1L);
        this.nPoint.hpMax = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, (long) this.nPoint.hpMax * level));
        this.nPoint.hp = this.nPoint.hpMax;
        this.nPoint.dame = (int) Math.max(1L, Math.min(Integer.MAX_VALUE, (long) this.nPoint.dame * level));
        this.name = "Whis [LV:" + level + "]";
        ChangeMapService.gI().changeMap(this, this.zone, 725, 312);
        this.chat("Ta sẽ dạy ngươi vài chiêu");
        this.changeStatus(BossStatus.AFK);
        lastTimeAFK = System.currentTimeMillis();
        lastJoinMapTime = System.currentTimeMillis();
    }

    @Override
    public boolean chatS() {
        if (Util.canDoWithTime(lastTimeChatS, timeChatS)) {
            if (this.doneChatS) {
                return true;
            }
            String[] textS = this.data[this.currentLevel].getTextS();
            int idx = (playerAtt != null && playerAtt.isThachDau && textS.length > 1) ? 1 : 0;
            String textChat = textS[idx];
            int prefix = Integer.parseInt(textChat.substring(1, textChat.lastIndexOf("|")));
            textChat = textChat.substring(textChat.lastIndexOf("|") + 1);
            if (!this.chat(prefix, textChat)) {
                return false;
            }
            this.lastTimeChatS = System.currentTimeMillis();
            this.timeChatS = 2000;
            doneChatS = true;
        }
        return false;
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie()) {
            return 0;
        }
        if (!piercing && Util.isTrue(400, 1000)) {
            this.chat("Xí hụt");
            return 0;
        }
        long div = Math.max(1L, this.level);
        damage /= div;
        damage = Math.max(0L, Math.min(damage, Integer.MAX_VALUE));
        this.nPoint.subHP(damage);
        if (this.nPoint.hp > 0 && this.nPoint.hp < this.nPoint.hpMax / 3) {
            if (Util.canDoWithTime(lastTimeChat, 2000)) {
                String[] text = {"AAAAAAAAA", "ai da"};
                this.chat(text[Util.nextInt(text.length)]);
            }
        }
        if (this.nPoint.hp <= 0) {
            this.setDie(plAtt);
            die(plAtt);
        }
        return (int) damage;
    }

    @Override
    public void die(Player plKill) {
        this.changeStatus(BossStatus.AFK);
        this.chatE();
        this.lastTimeAFK = System.currentTimeMillis();

        if (playerAtt != null && plKill != null) {
            Service.gI().sendPlayerVS(playerAtt, plKill, (byte) 0);
        } else if (playerAtt != null) {
            Service.gI().sendPlayerVS(playerAtt, playerAtt, (byte) 0);
        }

        if (plKill != null && !plKill.isBot) {
            plKill.thachdauwhis++;
            if (!Manager.isTopWhisChanged) {
                Manager.isTopWhisChanged = true;
            }
            Service.gI().sendMoney(plKill);
            PlayerDAO.updatePlayer(plKill);

            if (services.DivineAscensionService.gI().canAccess(plKill)) {
                boolean droppedAny = false;
                if (Util.isTrue(35, 100)) {
                    grantDivineReward(plKill, consts.ConstItem.THAN_KHI_DAI_THIEN_SU, "Thần Khí Đại Thiên Sứ");
                    droppedAny = true;
                }
                if (this.level >= 5 && Util.isTrue(50, 100)) {
                    grantDivineReward(plKill, consts.ConstItem.MANH_QUYEN_TRUONG_THIEN_SU, "Mảnh Quyền Trượng Thiên Sứ");
                    droppedAny = true;
                }
                if (droppedAny) {
                    services.InventoryService.gI().sendItemBags(plKill);
                }
            }

            if (playerAtt != null && playerAtt.traning != null) {
                try {
                    playerAtt.traning.setTop((int) level);
                    playerAtt.traning.setTime((int) (System.currentTimeMillis() - lastJoinMapTime));
                    playerAtt.traning.setLastTime(System.currentTimeMillis());
                    TraningDAO.updatePlayer(playerAtt);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private void grantDivineReward(Player plKill, int itemId, String itemName) {
        item.Item reward = services.ItemService.gI().createNewItem((short) itemId, 1);
        if (services.InventoryService.gI().addItemBag(plKill, reward)) {
            Service.gI().sendThongBao(plKill, "Bạn nhận được 1 " + itemName + " từ Whis!");
        } else if (this.zone != null) {
            int x = this.location.x;
            int y = this.zone.map.yPhysicInTop(x, this.location.y - 24);
            Service.gI().dropItemMap(this.zone, new map.ItemMap(this.zone, itemId, 1, x, y, plKill.id));
            Service.gI().sendThongBao(plKill, "Hành trang đầy! " + itemName + " đã rơi ra đất!");
        }
    }

    @Override
    public boolean chatE() {
        if (Util.canDoWithTime(lastTimeChatE, timeChatE)) {
            if (this.indexChatE == 1) {
                return true;
            }
            String[] text = new String[]{"OK ta chịu thua", "Ta rất tự hào về con", "Tại hôm nay ta...ta hơi bị đau bụng", "Thua thì thua"};
            String t = text[Util.nextInt(text.length)];
            this.chat(t);
            this.lastTimeChatE = System.currentTimeMillis();
            this.timeChatE = t.length() * 100;
            if (this.timeChatE > 2000) {
                this.timeChatE = 2000;
            }
            this.indexChatE = 1;
        }
        return false;
    }

    @Override
    public void afk() {
        if (Util.canDoWithTime(lastJoinMapTime, 50) && !isTele) {
            isTele = true;
            Service.gI().setPos(this, 341, 320);
        } else if (Util.canDoWithTime(lastJoinMapTime, 500) && !isChatS) {
            isChatS = true;
            this.changeStatus(BossStatus.CHAT_S);
        } else if (Util.canDoWithTime(lastTimeAFK, 1000) && isTele && isChatS) {
            this.changeStatus(BossStatus.LEAVE_MAP);
        }
    }
}
