package matches.dai_hoi_vo_thuat;
import matches.giai_dau.The23rdMartialArtCongressManager;
import boss.dai_hoi_vo_thuat.TauPayPay;
import boss.dai_hoi_vo_thuat.PonPut;
import boss.dai_hoi_vo_thuat.Pocolo;
import boss.dai_hoi_vo_thuat.LiuLiu;
import boss.dai_hoi_vo_thuat.ODo;
import boss.dai_hoi_vo_thuat.JackyChun;
import boss.dai_hoi_vo_thuat.ChaPa;
import boss.dai_hoi_vo_thuat.ThienXinHang;
import boss.dai_hoi_vo_thuat.Yamcha;
import boss.dai_hoi_vo_thuat.SoiHecQuyn;
import boss.dai_hoi_vo_thuat.ChanXu;
import boss.dai_hoi_vo_thuat.Xinbato;
import consts.ConstPlayer;
import boss.Boss;
import consts.BossStatus;
import player.Player;
import services.EffectSkillService;
import services.ItemTimeService;
import services.PlayerService;
import services.Service;
import lombok.Getter;
import lombok.Setter;
import map.Zone;
import matches.DHVT;
import utils.Util;

public class The23rdMartialArtCongress {

    @Setter
    @Getter
    private Player player;

    @Setter
    private Boss boss;

    @Setter
    private Player npc;

    @Setter
    private int time;
    @Setter
    private int round;
    @Setter
    private int timeWait;

    public volatile boolean endChallenge;

    @Setter
    @Getter
    private Zone zone;

    private void disposeDHVT(Player p) {
        if (p != null && p.pvp instanceof DHVT dhvt) {
            dhvt.dispose();
        }
    }

    public void update() {
        if (endChallenge) {
            return;
        }
        if (player == null || player.zone == null || !player.zone.equals(zone)) {
            this.endChallenge();
            return;
        }

        if (timeWait > 0) {
            switch (timeWait) {
                case 13:
                    if (round == 4 || round == 6 || round == 8 || round == 10) {
                        Service.gI().releaseCooldownSkill(player);
                    }
                    if (boss != null) {
                        EffectSkillService.gI().startStun(boss, System.currentTimeMillis(), 14000);
                    }
                    EffectSkillService.gI().startStun(player, System.currentTimeMillis(), 14000);
                    ItemTimeService.gI().sendItemTime(player, 3779, 11000 / 1000);
                    player.nPoint.hp = player.nPoint.hpMax;
                    player.nPoint.mp = player.nPoint.mpMax;
                    Service.gI().Send_Info_NV(player);
                    if (boss != null) {
                        Service.gI().sendInfoPlayerEatPea(boss);
                    }
                    break;
                case 11:
                    if (npc != null && boss != null) {
                        PlayerService.gI().playerMove(npc, npc.location.x, 264);
                        Service.gI().chat(npc, "Trận đấu giữa " + player.name + " vs " + boss.name + " sắp diễn ra"); // 7 STUN
                    }
                    break;
                case 7:
                    if (npc != null) {
                        Service.gI().chat(npc, "Xin quý vị khán giả cho 1 tràng pháo tay cổ vũ cho 2 đấu thủ nào"); // 3 STUN
                    }
                    break;
                case 4:
                    if (npc != null) {
                        Service.gI().chat(npc, "Mọi người hãy ổn định chỗ ngồi, trận đấu sẽ bắt đầu sau 3 giây nữa"); // 0 STUN
                    }
                    break;
                case 3:
                    if (npc != null) {
                        Service.gI().chat(npc, "Trận đấu bắt đầu"); // -1 STUN
                    }
                    break;
                case 2:
                    if (npc != null) {
                        PlayerService.gI().playerMove(npc, npc.location.x, 360);
                    }
                    Service.gI().chat(player, "OK");
                    if (boss != null) {
                        Service.gI().chat(boss, "OK");
                    }
                    break;
                case 1:
                    if (boss != null) {
                        The23rdMartialArtCongressService.gI().sendTypePK(player, boss);
                        PlayerService.gI().changeAndSendTypePK(this.player, ConstPlayer.PK_PVP);
                        boss.changeStatus(BossStatus.ACTIVE);
                        new DHVT(player, boss);
                        setTime(181);
                    } else {
                        endChallenge();
                    }
                    break;
            }
            timeWait--;
            return;
        }

        if (time > 0) {
            time--;
            if (player.isDie() || player.lostByDeath) {
                die();
                return;
            }
            if (player.location != null && player.isPKDHVT && !player.isDie() && player.zone != null) {
                if (boss != null && boss.isDie()) {
                    round++;
                    Boss deadBoss = boss;
                    boss = null;
                    deadBoss.leaveMap();
                    disposeDHVT(deadBoss);
                    toTheNextRound();
                    reward();
                }
                if (player.location.y > 264 && !(player.location.x > 150 && player.location.x < 630)) {
                    leave();
                    return;
                }
                if (!player.isPKDHVT) {
                    leave();
                }
            } else {
                if (boss != null) {
                    Boss oldBoss = boss;
                    boss = null;
                    oldBoss.leaveMap();
                    disposeDHVT(oldBoss);
                }
                disposeDHVT(player);
                The23rdMartialArtCongressManager.gI().remove(this);
            }

        } else {
            timeOut();
        }
    }

    public void toTheNextRound() {
        this.boss = null;
        if (player == null) {
            endChallenge();
            return;
        }
        disposeDHVT(player);
        try {
            PlayerService.gI().changeAndSendTypePK(player, ConstPlayer.NON_PK);
            Boss bss = null;
            switch (round) {
                case 0:
                    bss = new SoiHecQuyn(player);
                    break;
                case 1:
                    bss = new ODo(player);
                    break;
                case 2:
                    bss = new Xinbato(player);
                    break;
                case 3:
                    bss = new ChaPa(player);
                    break;
                case 4:
                    bss = new PonPut(player);
                    break;
                case 5:
                    bss = new ChanXu(player);
                    break;
                case 6:
                    bss = new TauPayPay(player);
                    break;
                case 7:
                    bss = new Yamcha(player);
                    break;
                case 8:
                    bss = new JackyChun(player);
                    break;
                case 9:
                    bss = new ThienXinHang(player);
                    break;
                case 10:
                    bss = new LiuLiu(player);
                    break;
                case 11:
                    bss = new Pocolo(player);
                    break;
                case 12:
                    champion();
                    return;
                default:
                    endChallenge();
                    return;
            }
            Service.gI().setPos(player, 335, 264);
            setTimeWait(13);
            setBoss(bss);
        } catch (Exception e) {
            endChallenge();
        }
    }

    public void die() {
        if (player != null) {
            player.lostByDeath = false;
            Service.gI().sendThongBao(player, "Thua rồi");
        }
        if (npc != null && boss != null) {
            Service.gI().chat(npc, boss.name + " đã chiến thắng");
        }
        if (player != null && player.zone != null) {
            endChallenge();
        }
    }

    private void timeOut() {
        if (player != null) {
            Service.gI().sendThongBao(player, "Thua rồi");
        }
        if (npc != null) {
            Service.gI().chat(npc, "Hết thời gian thi đấu");
            if (boss != null) {
                Service.gI().chat(npc, boss.name + " đã chiến thắng");
            }
        }
        endChallenge();
    }

    private void champion() {
        if (player != null) {
            Service.gI().sendThongBao(player, "Chúc mừng " + player.name + " vừa vô địch giải");
        }
        endChallenge();
    }

    public void leave() {
        if (player != null && player.levelWoodChest != 12) {
            setTime(0);
            EffectSkillService.gI().removeStun(player);
            Service.gI().sendThongBao(player, "Thua rồi");
            if (npc != null && boss != null) {
                Service.gI().chat(npc, "Đối thủ đã rơi khỏi võ đài, " + boss.name + " đã chiến thắng");
                Service.gI().chat(npc, boss.name + " đã chiến thắng");
            }
            endChallenge();
        }
    }

    private void reward() {
        if (player != null && player.levelWoodChest < round) {
            player.levelWoodChest = round;
        }
    }

    public synchronized void endChallenge() {
        if (!endChallenge) {
            endChallenge = true;
            reward();
            if (player != null) {
                disposeDHVT(player);
                if (player.zone != null) {
                    player.nPoint.hp = player.nPoint.hpMax;
                    player.nPoint.mp = player.nPoint.mpMax;
                    Service.gI().Send_Info_NV(player);
                }
                PlayerService.gI().changeAndSendTypePK(player, ConstPlayer.NON_PK);
                if (player.zone != null && player.zone.map != null && player.zone.map.mapId == 129) {
                    Service.gI().setPos(player, Util.nextInt(200, 500), 360);
                }
                player.isPKDHVT = false;
                Service.gI().sendPlayerVS(player, null, (byte) 0);
            }
            if (boss != null) {
                Boss oldBoss = boss;
                boss = null;
                oldBoss.leaveMap();
                disposeDHVT(oldBoss);
            }
            zone = null;
            The23rdMartialArtCongressManager.gI().remove(this);
        }
    }
}
