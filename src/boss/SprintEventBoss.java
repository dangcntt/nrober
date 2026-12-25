package boss;

import boss.Boss_Manager.OtherBossManager;
import consts.BossStatus;
import consts.BossType;
import consts.ConstPlayer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import map.Zone;
import map.service.ChangeMapService;
import player.Player;
import services.Service;
import services_dungeon.ClanWarService;
import services_dungeon.EndlessTowerService;
import services_dungeon.GuildBossService;
import services_dungeon.WorldBossCoopService;
import skill.Skill;
import utils.Util;

/**
 * Thực thể Boss chiến đấu vật lý dùng chung cho 4 chế độ Sprint 6–8:
 * - ENDLESS_TOWER: Boss tầng 10..100 (Tháp Vô Tận, map 173).
 * - WORLD_BOSS: Đại Chiến Liên Khu (map 105–110, 9 khiên pha + Hào Quang Tân Thủ).
 * - GUILD_BOSS: Boss Bang Hội 7 Tầng (map Bang / map 153).
 * - CLAN_WAR_GUARDIAN: Hộ Vệ Lãnh Địa Bang Chiến (map 186–188).
 *
 * Đăng ký vào OtherBossManager (BossType.PHOBAN) để tự chạy AI, không bao giờ tự hồi sinh sau khi chết.
 */
public class SprintEventBoss extends Boss {

    public enum Mode {
        ENDLESS_TOWER,
        WORLD_BOSS,
        GUILD_BOSS,
        CLAN_WAR_GUARDIAN
    }

    private static final short[][] OUTFITS = {
        {1659, 1660, 1661, -1, -1, -1},
        {529, 525, 524, -1, -1, -1},
        {1715, 1716, 1717, -1, -1, -1}
    };

    private final Mode mode;
    private final Zone spawnZone;
    private final int spawnX;
    private final int spawnY;
    private final int scaledHp;
    private final int scaledDame;

    // Tower config
    private final int towerDefPct;
    private final int towerDodgePct;
    private final long towerRawHitCap;
    private final AtomicInteger towerShieldHitsLeft;

    // Clan War guardian tracking
    private final int territoryId;
    private final ConcurrentHashMap<Integer, Long> clanDamageMap = new ConcurrentHashMap<>();

    private volatile boolean despawned;

    public SprintEventBoss(
            Mode mode,
            int bossId,
            String displayName,
            Zone zone,
            int hp,
            int dame,
            int towerDefPct,
            int towerDodgePct,
            int towerShieldHits,
            long towerRawHitCap,
            int territoryId) throws Exception {
        super(BossType.PHOBAN, bossId, buildBossData(displayName, zone.map.mapId, hp, dame, mode));
        this.mode = mode;
        this.spawnZone = zone;
        this.zone = zone;
        this.zoneFinal = zone;
        int sx = Math.max(180, zone.map.mapWidth / 2);
        int sy = zone.map.yPhysicInTop(sx, 260);
        this.spawnX = sx;
        this.spawnY = sy > 0 ? sy : 336;
        this.scaledHp = Math.max(10_000, hp);
        this.scaledDame = Math.max(500, dame);
        this.towerDefPct = Math.max(0, Math.min(80, towerDefPct));
        this.towerDodgePct = Math.max(0, Math.min(80, towerDodgePct));
        this.towerShieldHitsLeft = new AtomicInteger(Math.max(0, towerShieldHits));
        this.towerRawHitCap = towerRawHitCap > 0 ? towerRawHitCap : 2_147_483_647L;
        this.territoryId = territoryId;
        this.changeStatus(BossStatus.RESPAWN);
    }

    private static BossData buildBossData(String name, int mapId, int hp, int dame, Mode mode) {
        short[] outfit = switch (mode) {
            case ENDLESS_TOWER -> OUTFITS[1];
            case WORLD_BOSS -> OUTFITS[0];
            case GUILD_BOSS -> OUTFITS[2];
            case CLAN_WAR_GUARDIAN -> OUTFITS[0];
        };
        int safeHp = Math.max(10_000, hp);
        int safeDame = Math.max(500, dame);
        return new BossData(
                name,
                ConstPlayer.XAYDA,
                outfit,
                safeDame,
                new int[]{safeHp},
                new int[]{mapId},
                new int[][]{
                    {Skill.GALICK, 7, 1200},
                    {Skill.KAMEJOKO, 7, 3000},
                    {Skill.LIEN_HOAN, 7, 6000}
                },
                new String[]{"|-1|" + name + " đã xuất hiện!"},
                new String[]{"|-1|Sức mạnh này vẫn chưa đủ đâu!"},
                new String[]{"|-1|Không thể nào..."},
                0
        );
    }

    @Override
    public void initBase() {
        super.initBase();
        this.nPoint.dameg = this.scaledDame;
        this.nPoint.hpg = this.scaledHp;
        this.nPoint.hp = this.scaledHp;
        this.nPoint.calPoint();
    }

    @Override
    public void rest() {
        // Không tự hồi sinh sau khi chết hoặc despawn
    }

    @Override
    public void joinMap() {
        if (this.spawnZone == null || this.despawned) {
            return;
        }
        ChangeMapService.gI().changeMap(this, this.spawnZone, this.spawnX, this.spawnY);
        Service.gI().sendFlagBag(this);
        this.changeStatus(BossStatus.CHAT_S);
    }

    @Override
    public synchronized int injured(Player plAtt, long damage, boolean piercing, boolean isMobAttack) {
        if (this.isDie() || this.despawned || damage <= 0) {
            return 0;
        }
        try {
            return switch (this.mode) {
                case WORLD_BOSS -> handleWorldBossHit(plAtt, damage);
                case GUILD_BOSS -> handleGuildBossHit(plAtt, damage, piercing);
                case ENDLESS_TOWER -> handleTowerHit(plAtt, damage, piercing);
                case CLAN_WAR_GUARDIAN -> handleGuardianHit(plAtt, damage, piercing);
            };
        } catch (Exception e) {
            return 0;
        }
    }

    private int handleWorldBossHit(Player plAtt, long rawDamage) {
        boolean hasThd5 = hasFullThanHuyDiet(plAtt);
        long applied = WorldBossCoopService.gI().recordDamage(plAtt, rawDamage, hasThd5);
        int visualHp = WorldBossCoopService.gI().getSyncedBarHp();
        if (!WorldBossCoopService.gI().isActive() || visualHp <= 0) {
            this.nPoint.hp = 0;
            this.setDie(plAtt);
            die(plAtt);
            return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, applied));
        }
        this.nPoint.hp = Math.max(1, Math.min(this.nPoint.hpMax, visualHp));
        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, applied));
    }

    private int handleGuildBossHit(Player plAtt, long rawDamage, boolean piercing) {
        GuildBossService.HitResult hr = GuildBossService.gI().recordHit(plAtt, rawDamage, piercing);
        if (hr.allCleared) {
            this.nPoint.hp = 0;
            this.setDie(plAtt);
            die(plAtt);
            return Math.max(1, hr.appliedDamage);
        }
        if (hr.currentBarHp > 0) {
            this.nPoint.hp = Math.max(1, Math.min(this.nPoint.hpMax, hr.currentBarHp));
        }
        return Math.max(0, hr.appliedDamage);
    }

    private int handleTowerHit(Player plAtt, long rawDamage, boolean piercing) {
        boolean ignoreDodge = plAtt != null && plAtt.setClothes != null && plAtt.setClothes.thanHuyDiet >= 4;
        if (!piercing && !ignoreDodge && towerDodgePct > 0 && Util.isTrue(towerDodgePct, 100)) {
            this.chat("Xí hụt!");
            return 0;
        }
        long dmg = Math.min(towerRawHitCap, Math.max(1L, (long) (rawDamage * (100 - towerDefPct) / 100.0)));
        if (hasFullThanHuyDiet(plAtt)) {
            dmg = Math.min(2_147_483_647L, dmg * 135L / 100L);
        }
        if (towerShieldHitsLeft.get() > 0) {
            long shielded = Math.max(1L, dmg / 4L);
            dmg = applyThanHuyDietShieldBreak(plAtt, dmg, shielded);
            int breakStep = hasFullThanHuyDiet(plAtt) ? 2 : 1;
            int left = towerShieldHitsLeft.addAndGet(-breakStep);
            if (left <= 0) {
                towerShieldHitsLeft.set(0);
                this.chat("Khiên bảo hộ đã vỡ!");
            }
        }
        this.nPoint.subHP(dmg);
        if (isDie()) {
            this.setDie(plAtt);
            die(plAtt);
        }
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, dmg));
    }

    private int handleGuardianHit(Player plAtt, long rawDamage, boolean piercing) {
        int dealt = super.injured(plAtt, rawDamage, piercing, false);
        if (dealt > 0 && plAtt != null && plAtt.clan != null) {
            clanDamageMap.merge(plAtt.clan.id, (long) dealt, Long::sum);
        }
        return dealt;
    }

    @Override
    public void die(Player plKill) {
        if (this.mode == Mode.CLAN_WAR_GUARDIAN) {
            try {
                int topClanId = -1;
                long topDmg = 0L;
                for (Map.Entry<Integer, Long> e : clanDamageMap.entrySet()) {
                    if (e.getValue() > topDmg) {
                        topDmg = e.getValue();
                        topClanId = e.getKey();
                    }
                }
                int lastHitClanId = (plKill != null && plKill.clan != null) ? plKill.clan.id : topClanId;
                if (topClanId > 0 || lastHitClanId > 0) {
                    ClanWarService.gI().recordGuardianDefeated(territoryId,
                            topClanId > 0 ? topClanId : lastHitClanId, lastHitClanId);
                }
            } catch (Exception ignored) {
            }
        } else if (this.mode == Mode.ENDLESS_TOWER && plKill != null && !plKill.isBot) {
            try {
                EndlessTowerService.gI().completeCurrentFloor(plKill);
            } catch (Exception ignored) {
            }
        }
        try {
            reward(plKill);
        } catch (Exception ignored) {
        }
        despawnCleanly();
    }

    public int getHpPercent() {
        if (this.nPoint == null || this.nPoint.hpMax <= 0) {
            return -1;
        }
        return (int) Math.max(0, Math.min(100, (long) this.nPoint.hp * 100L / this.nPoint.hpMax));
    }

    public void despawnCleanly() {
        if (this.despawned) {
            return;
        }
        this.despawned = true;
        try {
            ChangeMapService.gI().exitMap(this);
        } catch (Exception ignored) {
        }
        try {
            OtherBossManager.gI().removeBoss(this);
        } catch (Exception ignored) {
        }
        this.changeStatus(BossStatus.DIE);
    }

    public boolean isDespawned() {
        return despawned;
    }
}
