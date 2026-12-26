package services;

import item.Item;
import player.Player;
import utils.Util;

/**
 * Centralized drop-rate balancing constants and luck scaling helpers.
 *
 * Calibrated around ~10,000 active mob kills/day (150,000 kills over 15 days).
 */
public final class DropRateBalanceService {

    public static final int BASE_TARGET_DAYS = 15;
    public static final int MAX_LUCK_REDUCTION_PCT = 75;

    // 4.2% -> ~420 food/day across 5 types (#663..#667) -> ~1 random type x99/day
    public static final int FOOD_DROP_NUM = 42;
    public static final int FOOD_DROP_DEN = 1000;

    // 3.1% -> ~4,650 shards/15d across 5 types (#1066..#1070) -> ~1 random type x999/15d
    public static final int ANGEL_SHARD_NUM = 31;
    public static final int ANGEL_SHARD_DEN = 1000;

    // 0.012% -> ~18 SKH drops/15d on 3 starter maps -> ~1 full 5/5 set
    public static final int SKH_3MAP_NUM = 12;
    public static final int SKH_3MAP_DEN = 100_000;

    // 0.018% (1.5x bonus on private ticket map 164)
    public static final int SKH_PRIVATE_NUM = 18;
    public static final int SKH_PRIVATE_DEN = 100_000;

    // 0.008% -> ~12 Thần Linh drops/15d at Cold
    public static final int GOD_EQUIP_NUM = 8;
    public static final int GOD_EQUIP_DEN = 100_000;

    // 6.7% -> ~10,050 #1229 in 15d -> enough for 9,999 Tuyệt Kỹ
    public static final int BI_KIEP_NUM = 67;
    public static final int BI_KIEP_DEN = 1000;

    // Boss gear drop curve: 20.0% at <= 20M HP down to 15.0% floor at >= 1.92B HP
    public static final long BOSS_BASE_HP = 20_000_000L;
    public static final long BOSS_HP_STEP_FOR_10_PERMILLE = 380_000_000L;
    public static final int BOSS_GEAR_MAX_PERMILLE = 200;
    public static final int BOSS_GEAR_MIN_PERMILLE = 150;

    private DropRateBalanceService() {
    }

    public static int getTotalLuckPercent(Player player) {
        if (player == null) {
            return 0;
        }
        int total = 0;
        if (player.inventory != null && player.inventory.itemsBody != null) {
            for (Item item : player.inventory.itemsBody) {
                if (item != null && item.itemOptions != null) {
                    for (Item.ItemOption op : item.itemOptions) {
                        if (op != null && op.optionTemplate != null && op.optionTemplate.id == 236 && op.param > 0) {
                            total += op.param;
                        }
                    }
                }
            }
        }
        if (player.itemTime != null && player.itemTime.isUseCoBonLa) {
            total += 15;
        }
        if (player.setClothes != null && player.setClothes.gohan == 5) {
            total += 25;
        }
        return total;
    }

    public static int getEffectiveLuckReductionPercent(Player player) {
        return Math.min(MAX_LUCK_REDUCTION_PCT, Math.max(0, getTotalLuckPercent(player)));
    }

    public static double calcEffectiveTargetDays(double baseDays, int rawLuckPct) {
        int effLuck = Math.min(MAX_LUCK_REDUCTION_PCT, Math.max(0, rawLuckPct));
        return baseDays * (100 - effLuck) / 100.0;
    }

    public static int calcLuckScaledNumerator(int baseNum, int baseDen, int rawLuckPct) {
        if (baseNum <= 0 || baseDen <= 0) {
            return 0;
        }
        int effLuck = Math.min(MAX_LUCK_REDUCTION_PCT, Math.max(0, rawLuckPct));
        long scaled = ((long) baseNum * 100L + (100L - effLuck) / 2L) / (100L - effLuck);
        return (int) Math.max(1L, Math.min(baseDen, scaled));
    }

    public static boolean rollWithLuck(Player player, int baseNum, int baseDen) {
        int scaledNum = calcLuckScaledNumerator(baseNum, baseDen, getTotalLuckPercent(player));
        if (scaledNum <= 0 || baseDen <= 0) {
            return false;
        }
        return Util.isTrue(scaledNum, baseDen);
    }

    public static int calcBossGearDropPermille(long maxHp) {
        if (maxHp <= BOSS_BASE_HP) {
            return BOSS_GEAR_MAX_PERMILLE;
        }
        long drop = ((maxHp - BOSS_BASE_HP) * 10L) / BOSS_HP_STEP_FOR_10_PERMILLE;
        return (int) Math.max(BOSS_GEAR_MIN_PERMILLE, BOSS_GEAR_MAX_PERMILLE - drop);
    }

    public static int calcBossGearDropPermilleWithLuck(long maxHp, int rawLuckPct) {
        int effLuck = Math.min(MAX_LUCK_REDUCTION_PCT, Math.max(0, rawLuckPct));
        return Math.min(250, calcBossGearDropPermille(maxHp) + (effLuck / 5));
    }

    public static boolean rollBossGearDrop(Player plKill, long maxHp) {
        return Util.isTrue(calcBossGearDropPermilleWithLuck(maxHp, getTotalLuckPercent(plKill)), 1000);
    }
}
