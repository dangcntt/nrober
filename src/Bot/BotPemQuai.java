package Bot;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import map.ItemMap;
import map.service.ItemMapService;
import mob.Mob;
import services.PlayerService;
import services.*;
import services.SkillService;
import skill.Skill;
import utils.Logger;
import utils.Util;

public class BotPemQuai {

    Mob mAttack;
    public long lastTimeChanM;
    public Bot bot;
    private long nextPickTime = 0;
    private long lastSpecialSkillTime;
    private long lastChatTime = 0;
    private final long chatInterval = 3000;

    public BotPemQuai(Bot b) {
        this.bot = b;
    }

    private static final String[] chatMessages = {
        "|1|Chào mừng đến với vutrunrobear",
        "|2|Server phát triển bởi beardev",
        "|3|Chúc anh em chơi game vui vẻ tại vutrunrobear"
    };

    private void autoChat() {
        if (this.bot == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastChatTime >= chatInterval) {
            String message;

            if (ThreadLocalRandom.current().nextBoolean()) {
                message = chatMessages[ThreadLocalRandom.current().nextInt(chatMessages.length)];
            } else {
                message = this.bot.getChat();
            }

            Service.gI().chat(this.bot, message);
            lastChatTime = now;
        }
    }

    public void update() {
        try {
            autoChat();
        } catch (Exception e) {
            Logger.logException(BotPemQuai.class, e);
        }

        Attack();
        chanGeMap();
        NhatItem();
    }

    public void GetMobAttack() {
        if (this.bot == null || this.bot.zone == null || this.bot.zone.mobs == null || this.bot.zone.mobs.isEmpty()) {
            this.mAttack = null;
            return;
        }
        if (this.mAttack == null || this.mAttack.isDie() || this.mAttack.zone != this.bot.zone) {
            mAttack = this.bot.zone.mobs.get(ThreadLocalRandom.current().nextInt(this.bot.zone.mobs.size()));
        }
    }

    public void Attack() {
        if (this.bot == null || this.bot.zone == null || this.bot.playerSkill == null
                || this.bot.playerSkill.skills == null || this.bot.playerSkill.skills.isEmpty()) {
            return;
        }
        this.GetMobAttack();
        if (this.mAttack == null || this.mAttack.isDie()) {
            return;
        }

        Skill skill = bot.playerSkill.skills.get(ThreadLocalRandom.current().nextInt(bot.playerSkill.skills.size()));
        bot.playerSkill.skillSelect = skill;
        if (bot.playerSkill.skillSelect == null || bot.playerSkill.skillSelect.template == null) {
            return;
        }

        long now = System.currentTimeMillis();
        int skillId = bot.playerSkill.skillSelect.template.id;

        if (skillId == Skill.BIEN_KHI) {
            if (bot.effectSkill != null && now - lastSpecialSkillTime >= 300_000L) {
                EffectSkillService.gI().sendEffectMonkey(bot);
                EffectSkillService.gI().setIsMonkey(bot);
                Service.gI().sendSpeedPlayer(bot, 5);
                Service.gI().Send_Caitrang(bot);
                Service.gI().sendSpeedPlayer(bot, -1);
                PlayerService.gI().sendInfoHpMp(bot);
                Service.gI().point(bot);
                Service.gI().Send_Info_NV(bot);
                Service.gI().sendInfoPlayerEatPea(bot);
                lastSpecialSkillTime = now;
            }
            return;
        }

        if (!this.bot.UseLastTimeSkill()) {
            return;
        }

        if (skillId == Skill.KAMEJOKO || skillId == Skill.MASENKO || skillId == Skill.ANTOMIC) {
            SkillService.gI().useSkillAttack(bot, null, mAttack);
            SkillService.gI().useSkillAlone(bot);
            return;
        }

        if (this.mAttack.location != null) {
            PlayerService.gI().playerMove(this.bot, this.mAttack.location.x, this.mAttack.location.y);
        }
        SkillService.gI().useSkillAttack(bot, null, mAttack);
        SkillService.gI().useSkillAlone(bot);
    }

    public void chanGeMap() {
        if (this.bot == null) {
            return;
        }
        if (this.lastTimeChanM < ((System.currentTimeMillis() - 150000) - ThreadLocalRandom.current().nextInt(150000))) {
            this.bot.joinMap();
        }
    }

    private void NhatItem() {
        if (this.bot == null || this.bot.location == null) {
            return;
        }
        map.Zone z = this.bot.zone;
        if (z == null || z.items == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now < this.nextPickTime) {
            return;
        }

        if (this.bot.charms != null && this.bot.charms.tdThuHut > now) {
            List<ItemMap> itemsToPick = new ArrayList<>();
            List<ItemMap> snapshot;
            synchronized (z) {
                snapshot = new ArrayList<>(z.items);
            }

            long absBotId = Math.abs(this.bot.id);
            for (ItemMap item : snapshot) {
                if (item == null || item.isPickedUp || item.itemTemplate == null || item.itemTemplate.type == 22) {
                    continue;
                }
                int ownerId = Math.abs(item.playerId > 100_000_000 ? 1_000_000_000 - (int) item.playerId : (int) item.playerId);
                if (ownerId != this.bot.id && item.playerId != this.bot.id && item.playerId != absBotId && item.playerId != -1) {
                    continue;
                }
                if (Util.getDistance(this.bot.location.x, this.bot.location.y, item.x, item.y) < 500) {
                    itemsToPick.add(item);
                    if (itemsToPick.size() >= 3) {
                        break;
                    }
                }
            }

            if (itemsToPick.isEmpty()) {
                return;
            }

            this.nextPickTime = now + 500L;

            for (ItemMap item : itemsToPick) {
                try {
                    synchronized (item) {
                        if (item.isPickedUp || item.itemTemplate == null || item.itemTemplate.type == 22) {
                            continue;
                        }
                        int ownerId = Math.abs(item.playerId > 100_000_000 ? 1_000_000_000 - (int) item.playerId : (int) item.playerId);
                        if (ownerId != this.bot.id && item.playerId != this.bot.id && item.playerId != absBotId && item.playerId != -1) {
                            continue;
                        }
                        ItemMapService.gI().pickItem(this.bot, item.itemMapId, true);
                    }
                } catch (Exception e) {
                    Logger.logException(BotPemQuai.class, e);
                }
            }
        }
    }
}
