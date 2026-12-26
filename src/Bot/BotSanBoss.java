package Bot;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import consts.ConstPlayer;
import boss.Boss;
import boss.Boss_Manager.BossManager;
import map.service.ChangeMapService;
import mob.Mob;
import skill.Skill;
import map.service.MapService;
import services.PlayerService;
import services.SkillService;
import utils.Util;

public class BotSanBoss {

    public Bot bot;

    public Boss bossAttack;

    public long lastTimeSkill1;

    public BotSanBoss(Bot b) {
        this.bot = b;
    }

    public void update() {
        this.SanBot();
    }

    public boolean isMap(int mapId) {
        return (MapService.gI().isMapDoanhTrai(mapId) || MapService.gI().isMapBlackBallWar(mapId)
                || MapService.gI().isMapBanDoKhoBau(mapId) || MapService.gI().isMapMaBu(mapId)
                || MapService.gI().isMapConDuongRanDoc(mapId)
                || MapService.gI().isMapKhiGasHuyDiet(mapId)
                || MapService.gI().isMapOffline(mapId)
                || MapService.gI().isMapPhoBan(mapId));
    }

    public void GetBoss(int status) {
        if (this.bot == null) {
            return;
        }
        if (this.bossAttack != null && !this.bossAttack.isDie()) {
            if (this.bossAttack.zone == null || this.bossAttack.zone.map == null
                    || this.isMap(this.bossAttack.zone.map.mapId)) {
                this.bossAttack = null;
            } else if (this.bot.zone != this.bossAttack.zone) {
                if (!this.bossAttack.zone.isFullPlayer()) {
                    ChangeMapService.gI().goToMap(this.bot, this.bossAttack.zone);
                    if (this.bot.zone != null) {
                        this.bot.zone.load_Me_To_Another(this.bot);
                    }
                    if (this.bot.zone != this.bossAttack.zone) {
                        this.bossAttack = null;
                    }
                } else {
                    this.bossAttack = null;
                }
            }
        }
        if (this.bossAttack == null || this.bossAttack.isDie()) {
            List<Boss> bosses = BossManager.gI().getBosses();
            if (bosses == null || bosses.isEmpty()) {
                this.bossAttack = null;
                return;
            }
            this.bossAttack = bosses.get(ThreadLocalRandom.current().nextInt(bosses.size()));

            boolean bosAction = false;
            if (this.bossAttack != null && this.bossAttack.zone != null && this.bossAttack.zone.map != null) {
                bosAction = !this.bossAttack.isDie()
                        && !this.isMap(this.bossAttack.zone.map.mapId)
                        && !this.bossAttack.zone.isFullPlayer()
                        && this.bossAttack.zone.mobs != null
                        && this.bossAttack.zone.mobs.size() >= 1;
            }

            if (bosAction) {
                ChangeMapService.gI().goToMap(this.bot, this.bossAttack.zone);
                if (this.bot.zone != null) {
                    this.bot.zone.load_Me_To_Another(this.bot);
                }
            }

            if (!bosAction && status < 3) {
                this.bossAttack = null;
                this.GetBoss(status + 1);
            } else if (!bosAction) {
                this.bossAttack = null;
            }
        }
    }

    public void GetSkil() {
        if (this.bot == null || this.bot.playerSkill == null || this.bot.playerSkill.skills == null || this.bot.playerSkill.skills.isEmpty()) {
            return;
        }
        List<Skill> skills = this.bot.playerSkill.skills;
        int idx = (skills.size() >= 2 && !Util.isTrue(50, 100)) ? 1 : 0;
        this.bot.playerSkill.skillSelect = skills.get(idx);

        long now = System.currentTimeMillis();
        if (now - this.lastTimeSkill1 >= 50_000L) {
            switch (this.bot.gender) {
                case ConstPlayer.XAYDA:
                    this.bot.useSkill(Skill.BIEN_KHI);
                    break;
                case ConstPlayer.TRAI_DAT:
                    this.bot.useSkill(Skill.QUA_CAU_KENH_KHI);
                    break;
                case ConstPlayer.NAMEC:
                    this.bot.useSkill(Skill.MAKANKOSAPPO);
                    break;
            }
            this.lastTimeSkill1 = now;
        }
    }

    public void SanBot() {
        if (this.bot == null) {
            return;
        }
        this.GetBoss(0);
        this.GetSkil();
        if (this.bossAttack != null && !this.bossAttack.isDie()
                && this.bossAttack.location != null
                && this.bossAttack.zone != null && this.bossAttack.zone.map != null
                && !this.isMap(this.bossAttack.zone.map.mapId)
                && this.bot.zone != null && this.bot.zone == this.bossAttack.zone
                && this.bot.zone.map != null && this.bot.zone.mobs != null
                && this.bot.playerSkill != null && this.bot.playerSkill.skillSelect != null) {
            if (this.bot.UseLastTimeSkill()) {
                int y = 0;
                int x = 0;
                for (Mob m : this.bot.zone.mobs) {
                    if (m != null && m.location != null && y < m.location.y) {
                        y = m.location.y;
                        x = m.location.x;
                    }
                }
                if (this.bot.zone.map.mapId == 72) {
                    y = 312;
                }
                PlayerService.gI().playerMove(this.bot, this.bossAttack.location.x, this.bossAttack.location.y);
                SkillService.gI().useSkill(this.bot, this.bossAttack, null, 0, null);
            }
        }
    }
}
