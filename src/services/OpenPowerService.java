package services;

import player.NPoint;
import player.Pet;
import player.Player;
import player.SetClothes;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class OpenPowerService {

    public static final int COST_SPEED_OPEN_LIMIT_POWER = 50000000;

    private static OpenPowerService i;

    private OpenPowerService() {

    }

    public static OpenPowerService gI() {
        if (i == null) {
            i = new OpenPowerService();
        }
        return i;
    }

    public static int getRequiredEquipTierForNextLimit(byte currentLimitPower) {
        if (currentLimitPower < 4) {
            return 0;
        }
        if (currentLimitPower <= 7) {
            return 1;
        }
        if (currentLimitPower <= 9) {
            return 2;
        }
        return 3;
    }

    public static boolean hasRequiredEquipForNextLimit(Player target) {
        if (target == null || target.nPoint == null) {
            return false;
        }
        int reqTier = getRequiredEquipTierForNextLimit(target.nPoint.limitPower);
        if (reqTier == 0) {
            return true;
        }
        return SetClothes.countEquipAtLeastTier(target, reqTier) >= 5;
    }

    private boolean checkRequiredEquipOrNotify(Player player) {
        if (hasRequiredEquipForNextLimit(player)) {
            return true;
        }
        int reqTier = getRequiredEquipTierForNextLimit(player.nPoint.limitPower);
        int have = SetClothes.countEquipAtLeastTier(player, reqTier);
        Player notifyTarget = player.isPet ? ((Pet) player).master : player;
        if (notifyTarget != null) {
            Service.gI().sendThongBao(notifyTarget,
                    "Để mở giới hạn lên " + Util.numberToMoney(player.nPoint.getPowerNextLimit())
                    + ", " + (player.isPet ? "đệ tử" : "bạn")
                    + " cần mặc đủ 5 món Trang bị " + SetClothes.getEquipTierName(reqTier)
                    + " trở lên (hiện có " + have + "/5)!");
        }
        return false;
    }

    public boolean openPowerBasic(Player player) {
        byte curLimit = player.nPoint.limitPower;
        if (curLimit < NPoint.MAX_LIMIT) {
            if (player.nPoint.canOpenPower()) {
                if (!checkRequiredEquipOrNotify(player)) {
                    return false;
                }
                player.nPoint.limitPower++;
                if (player.nPoint.limitPower > NPoint.MAX_LIMIT) {
                    player.nPoint.limitPower = NPoint.MAX_LIMIT;
                }
                player.itemTime.isOpenPower = false;
                player.itemTime.lastTimeOpenPower = 0;
                if (!player.isPet) {
                    ItemTimeService.gI().sendAllItemTime(player);
                    Service.gI().sendThongBao(player, "Giới hạn sức mạnh của bạn đã được tăng lên 1 bậc");
                } else {
                    Service.gI().sendThongBao(((Pet) player).master, "Giới hạn sức mạnh của đệ tử đã được tăng lên 1 bậc");
                }
                return true;
            } else {
                Service.gI().sendThongBao(player, "Sức mạnh của bạn không đủ để thực hiện");
                return false;
            }
        } else {
            Service.gI().sendThongBao(player, "Sức mạnh của bạn đã đạt tới mức tối đa");
            return false;
        }
    }

    public boolean openPowerSpeed(Player player) {
        if (player.nPoint.limitPower < NPoint.MAX_LIMIT) {
            if (!checkRequiredEquipOrNotify(player)) {
                return false;
            }
            player.nPoint.limitPower++;
            if (!player.isPet) {
                Service.gI().sendThongBao(player, "Giới hạn sức mạnh của bạn đã được tăng lên 1 bậc");
            } else {
                Service.gI().sendThongBao(((Pet) player).master, "Giới hạn sức mạnh của đệ tử đã được tăng lên 1 bậc");
            }
            return true;
        } else {
            if (!player.isPet) {
                Service.gI().sendThongBao(player, "Sức mạnh của bạn đã đạt tới mức tối đa");
            } else {
                Service.gI().sendThongBao(((Pet) player).master, "Sức mạnh của đệ tử đã đạt tới mức tối đa");
            }
            return false;
        }
    }

}
