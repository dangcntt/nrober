package boss.luyen_tap_tu_dong;


import boss.BossID;
import boss.Boss_Manager.OtherBossManager;
import consts.BossStatus;
import boss.BossesData;
import static consts.BossType.PHOBAN;
import services_dungeon.TrainingService;
import player.Player;
import map.Zone;
import map.service.MapService;
import services.Service;
import map.service.ChangeMapService;
import utils.Util;

public class ThuongDe extends TrainingBoss {

    public long lastTimeJoinMap = System.currentTimeMillis();

    public ThuongDe(Player player) throws Exception {
        super(PHOBAN, BossID.THUONG_DE, BossesData.THUONG_DE);
        this.playerAtt = player;
    }

    @Override
    public void joinMap() {
        if (playerAtt != null && playerAtt.zone != null) {
            this.zone = playerAtt.zone;
            ChangeMapService.gI().changeMap(this, this.zone, 408, 436);
            this.changeStatus(BossStatus.CHAT_S);
        } else {
            this.leaveMap();
        }
    }

    @Override
    public boolean chatS() {
        if (playerAtt == null) {
            return true;
        }
        if (Util.canDoWithTime(lastTimeJoinMap, 4000)) {
            if (Util.canDoWithTime(lastTimeChatS, timeChatS)) {
                if (this.doneChatS) {
                    return true;
                }
                String textChat = this.data[this.currentLevel].getTextS()[playerAtt.isThachDau ? 1 : 0];
                int prefix = Integer.parseInt(textChat.substring(1, textChat.lastIndexOf("|")));
                textChat = textChat.substring(textChat.lastIndexOf("|") + 1);
                if (!this.chat(prefix, textChat)) {
                    return false;
                }
                this.lastTimeChatS = System.currentTimeMillis();
                this.timeChatS = 3000;
                doneChatS = true;
            }
        }
        return false;
    }

    @Override
    public void afk() {
        if (Util.canDoWithTime(lastTimeAFK, 5000)) {
            this.changeStatus(BossStatus.LEAVE_MAP);
            if (!isPlayerDie && playerAtt != null) {
                ChangeMapService.gI().changeMap(playerAtt, MapService.gI().getMapCanJoin(playerAtt, 45, 0), 354, 408);
            }
        }
    }

    @Override
    public void leaveMap() {
        try {
            Zone prevZone = this.zone;
            Player npc = prevZone != null ? TrainingService.gI().getNonInteractiveNPC(prevZone, (int) this.id) : null;
            if (npc != null && prevZone != null) {
                if (this.nPoint != null) {
                    this.nPoint.hp = this.nPoint.hpMax;
                    Service.gI().Send_Info_NV(this);
                }
                if (npc.location != null) {
                    this.goToPlayer(npc, false);
                }
                ChangeMapService.gI().exitMap(this);
            } else {
                ChangeMapService.gI().exitMap(this);
                if (playerAtt != null) {
                    TrainingService.gI().luyenTapEnd(playerAtt, (int) this.id);
                }
            }
        } finally {
            this.zone = null;
            this.lastZone = null;
            this.lastTimeRest = System.currentTimeMillis();
            this.changeStatus(BossStatus.REST);
            OtherBossManager.gI().removeBoss(this);
            this.dispose();
        }
    }
}
