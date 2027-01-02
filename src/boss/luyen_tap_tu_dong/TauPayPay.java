package boss.luyen_tap_tu_dong;

import boss.BossesData;
import consts.ConstPlayer;
import consts.ConstTask;
import network.Message;
import player.Player;
import services.Service;
import services.TaskService;
import utils.Logger;
import utils.Util;

import java.io.IOException;

import boss.BossID;
import boss.Boss_Manager.OtherBossManager;
import consts.BossStatus;
import static consts.BossType.PHOBAN;
import map.service.ChangeMapService;
import map.service.MapService;

public class TauPayPay extends TrainingBoss {

    public TauPayPay(Player player) throws Exception {
        super(PHOBAN, BossID.TAUPAYPAY, BossesData.TAUPAYPAY);
        this.playerAtt = player;
    }

    @Override
    public void joinMap() {
        if (playerAtt != null && playerAtt.zone != null) {
            this.zone = playerAtt.zone;
            ChangeMapService.gI().changeMapBySpaceShip(this, this.zone, 775);
            this.changeStatus(BossStatus.CHAT_S);
        }
    }

//    @Override
//    public void checkPlayerDie(Player pl) {
//        Service.gI().sendPVB(playerAtt, this, ConstPlayer.PK_PVP);
//        TaskService.gI().doneTask(pl, ConstTask.TASK_31_1);
//    }
//
//    @Override
//    public void die(Player plKill) {
//        this.changeStatus(BossStatus.LEAVE_MAP);
//        this.chatE();
//        this.lastTimeAFK = 0;
//        Service.gI().sendPlayerVS(playerAtt, null, (byte) 0);
//        boolean doneTask = TaskService.gI().doneTask(plKill, ConstTask.TASK_31_1);
//    }

    @Override
    public boolean chatS() {
        if (Util.canDoWithTime(lastTimeChatS, timeChatS)) {
            if (this.doneChatS) {
                return true;
            }
            if (playerAtt == null) {
                return false;
            }
            String textChat = this.data[this.currentLevel].getTextS()[playerAtt.isThachDau ? 1 : 0];
            int prefix = Integer.parseInt(textChat.substring(1, textChat.lastIndexOf("|")));
            textChat = textChat.substring(textChat.lastIndexOf("|") + 1);
            if (!this.chat(prefix, textChat)) {
                return false;
            }
            this.moveToPlayer(playerAtt);
            this.lastTimeChatS = System.currentTimeMillis();
            this.timeChatS = 2000;
            doneChatS = true;
        }
        return false;
    }

    @Override
    public void leaveMap() {
        try {
            ChangeMapService.gI().spaceShipArrive(this, (byte) 2, ChangeMapService.DEFAULT_SPACE_SHIP);
            if (playerAtt != null) {
                Message msg = null;
                try {
                    msg = new Message(-6);
                    msg.writer().writeInt((int) this.id);
                    playerAtt.sendMessage(msg);
                } catch (IOException e) {
                    Logger.logException(MapService.class, e);
                } finally {
                    if (msg != null) {
                        msg.cleanup();
                    }
                }
            }
            ChangeMapService.gI().exitMap(this);
        } finally {
            this.zone = null;
            this.lastZone = null;
            this.lastTimeRest = System.currentTimeMillis();
            this.changeStatus(BossStatus.REST);
            OtherBossManager.gI().removeBoss(this);
            this.dispose();
        }
    }

    @Override
    public void buffPea() {
    }

  
    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (!this.isDie()) {
            if (!piercing && Util.isTrue(400, 1000)) {
                this.chat("Xí hụt");
                return 0;
            }

            if (plAtt == null || TaskService.gI().getIdTask(plAtt) != ConstTask.TASK_10_1) {
                return 100;
            }
            damage = this.nPoint.subDameInjureWithDeff(damage);
            this.nPoint.subHP(damage);

            if (this.nPoint.hp > 0 && this.nPoint.hp < this.nPoint.hpMax / 5) {
                if (Util.canDoWithTime(lastTimeChat, 2000)) {
                    String[] text = {"AAAAAAAAA", "ai da"};
                    this.chat(text[Util.nextInt(text.length)]);
                }
            }

            if (isDie()) {
                this.setDie(plAtt);
                die(plAtt);
            }

            return (int) Math.max(0L, Math.min(damage, Integer.MAX_VALUE));
        } else {
            return 0;
        }
    }

    @Override
    public void afk() {
        if (Util.canDoWithTime(lastTimeAFK, 5000)) {
            this.changeStatus(BossStatus.LEAVE_MAP);
        }
    }
}
