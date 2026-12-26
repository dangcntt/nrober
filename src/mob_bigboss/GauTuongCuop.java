package mob_bigboss;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import clan.Clan;
import clan.ClanMember;
import mob.Mob;
import network.Message;
import player.Player;
import server.Client;
import services.Service;
import utils.Util;

public class GauTuongCuop extends Mob {

    private long lastAttackTime;
    private final Map<Long, Long> damageMap = new ConcurrentHashMap<>();
    private final AtomicBoolean rewarded = new AtomicBoolean(false);

    public GauTuongCuop(Mob mob) {
        super(mob);
        this.zone = mob.zone;
        this.name = "Gấu Tướng Cướp";
        this.type = 5;
    }

    @Override
    public void update() {
        if (!this.isDie()) {
            if (rewarded.get()) {
                rewarded.set(false);
            }
            this.attack();
        }
    }

    @Override
    public void hoiSinh() {
        super.hoiSinh();
        this.rewarded.set(false);
        this.damageMap.clear();
    }

    @Override
    public void hoiSinhMobPhoBan() {
        super.hoiSinhMobPhoBan();
        this.rewarded.set(false);
        this.damageMap.clear();
    }

    @Override
    public void attack() {
        if (this.zone == null || this.effectSkill == null || this.location == null) {
            return;
        }
        if (!isDie() && !effectSkill.isHaveEffectSkill() && Util.canDoWithTime(lastAttackTime, 300)) {
            List<Player> playersInZone = new ArrayList<>();
            for (Player p : this.zone.getNotBosses()) {
                if (p != null && p.location != null && !p.isDie()) {
                    playersInZone.add(p);
                }
            }
            if (playersInZone.isEmpty()) {
                return;
            }

            int action = Util.nextInt(11, 15);
            List<Player> targets = new ArrayList<>();

            for (Player p : playersInZone) {
                int dist = Util.getDistance(p, this);
                if ((action == 11 && dist < 50)
                        || (action == 12 && dist < 100)
                        || ((action == 13 || action == 14) && dist < 150)
                        || (action == 15 && dist < 200)) {
                    targets.add(p);
                }
            }

            if (targets.isEmpty()) {
                targets.add(playersInZone.get(Util.nextInt(playersInZone.size())));
                action = 10;
            }

            Message msg = null;
            try {
                msg = new Message(102);
                msg.writer().writeByte(action);
                msg.writer().writeByte(this.id);

                if (action == 10 || action == 21) {
                    Player pl = targets.get(0);
                    this.location.x = pl.location.x + Util.nextInt(-10, 10);
                    this.location.y = pl.location.y;
                    msg.writer().writeShort(this.location.x);
                    msg.writer().writeShort(this.location.y);
                } else {
                    msg.writer().writeByte(targets.size());
                    int dir = 0;
                    for (Player pl : targets) {
                        int dame = pl.injured(null, this.getDameAttack(), false, true);
                        msg.writer().writeInt((int) pl.id);
                        msg.writer().writeInt(dame);
                        dir = pl.location.x < this.location.x ? -1 : 1;
                    }
                    msg.writer().writeByte(dir);
                }

                Service.gI().sendMessAllPlayerInMap(this.zone, msg);
                lastAttackTime = System.currentTimeMillis();
            } catch (Exception e) {
                e.printStackTrace();
            } finally {
                if (msg != null) {
                    msg.cleanup();
                }
            }
        }
    }

    @Override
    public void injured(Player plAtt, long damage, boolean dieWhenHpFull) {
        damage = Math.max((long) (damage * 0.05), 1);

        synchronized (this) {
            if (this.isDie() || this.point == null) {
                return;
            }
            long hpBefore = this.point.hp;
            super.injured(plAtt, damage, dieWhenHpFull);
            long hpAfter = Math.max(this.point.hp, 0L);
            long realDamage = Math.max(0L, hpBefore - hpAfter);
            if (plAtt != null && realDamage > 0) {
                damageMap.merge(plAtt.id, realDamage, Long::sum);
            }
        }
    }

    @Override
    public void setDie() {
        if (rewarded.compareAndSet(false, true)) {
            if (this.zone != null) {
                Message msg = null;
                try {
                    msg = new Message(-30);
                    msg.writer().writeByte(-1);
                    msg.writer().writeByte(1);
                    msg.writer().writeByte(this.id);
                    Service.gI().sendMessAllPlayerInMap(this.zone, msg);
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    if (msg != null) {
                        msg.cleanup();
                    }
                }
            }

            rewardContributors();

            damageMap.clear();
        }

        super.setDie();
    }

    public int getDameAttack() {
        return 19_999_999;
    }

    private void rewardContributors() {
        if (damageMap.isEmpty()) {
            return;
        }

        Map<Long, Long> damageSnapshot = new HashMap<>(damageMap);
        long totalDamage = damageSnapshot.values().stream().mapToLong(Long::longValue).sum();
        if (totalDamage == 0) {
            return;
        }

        Map<Clan, Integer> clanCapsuleMap = new HashMap<>();
        Map<Player, Integer> playerCapsuleMap = new HashMap<>();
        Map<Player, Clan> playerClanMap = new HashMap<>();

        int totalCapsule = 50;
        int distributedCapsule = 0;

        for (Map.Entry<Long, Long> entry : damageSnapshot.entrySet()) {
            Long playerId = entry.getKey();
            long playerDamage = entry.getValue();
            if (playerId == null) {
                continue;
            }
            Player player = Client.gI().getPlayer(playerId);
            if (player == null) {
                continue;
            }
            Clan clan = player.clan;
            if (clan == null) {
                continue;
            }

            double ratio = (double) playerDamage / totalDamage;
            int capsules = (int) Math.floor(ratio * totalCapsule);

            if (capsules <= 0) {
                capsules = 1;
            }
            playerCapsuleMap.put(player, capsules);
            playerClanMap.put(player, clan);
            clanCapsuleMap.merge(clan, capsules, Integer::sum);
            distributedCapsule += capsules;
        }

        if (distributedCapsule < totalCapsule && !playerCapsuleMap.isEmpty()) {
            Player topPlayer = null;
            long topDamage = -1L;
            for (Player p : playerCapsuleMap.keySet()) {
                long d = damageSnapshot.getOrDefault(p.id, 0L);
                if (d > topDamage) {
                    topDamage = d;
                    topPlayer = p;
                }
            }
            if (topPlayer != null) {
                Clan topClan = playerClanMap.get(topPlayer);
                int remain = totalCapsule - distributedCapsule;
                playerCapsuleMap.merge(topPlayer, remain, Integer::sum);
                if (topClan != null) {
                    clanCapsuleMap.merge(topClan, remain, Integer::sum);
                }
            }
        }

        for (Map.Entry<Player, Integer> entry : playerCapsuleMap.entrySet()) {
            Player player = entry.getKey();
            int capsuleReceived = entry.getValue();
            Clan clan = playerClanMap.get(player);
            if (clan == null) {
                continue;
            }

            player.lastClanCheckIn = System.currentTimeMillis();

            synchronized (clan) {
                for (ClanMember cm : clan.getMembers()) {
                    if (cm.id == player.id) {
                        cm.memberPoint += capsuleReceived;
                        cm.clanPoint += capsuleReceived;
                        break;
                    }
                }
            }

            Service.gI().sendThongBao(player, "Bạn nhận được " + capsuleReceived + " Capsule bang hội từ Gấu Tướng Cướp!");
        }

        for (Map.Entry<Clan, Integer> entry : clanCapsuleMap.entrySet()) {
            Clan clan = entry.getKey();
            synchronized (clan) {
                clan.capsuleClan += entry.getValue();
            }
        }
    }

}
