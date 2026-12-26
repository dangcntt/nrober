package npc_list;

import consts.ConstNpc;
import item.Item;
import npc.Npc;
import player.NPoint;
import player.Player;
import player.SetClothes;
import services.OpenPowerService;
import services.Service;
import utils.Util;

public class QuocVuong extends Npc {

    private static final byte MAX_LIMIT_CUSTOM = 5;

    public QuocVuong(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (canOpenNpc(player)) {
            this.createOtherMenu(player, ConstNpc.BASE_MENU,
                    "Con muốn nâng giới hạn sức mạnh cho bản thân hay đệ tử?",
                    "Bản thân", "Đệ tử", "Từ chối");
        }
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (canOpenNpc(player)) {
            if (player.idMark.isBaseMenu()) {
                switch (select) {

                    case 0 -> {
                        if (player.nPoint.limitPower < MAX_LIMIT_CUSTOM) {
                            int reqTier = OpenPowerService.getRequiredEquipTierForNextLimit(player.nPoint.limitPower);
                            String reqText = reqTier > 0
                                    ? "\nYêu cầu trang bị: Đủ 5 món " + SetClothes.getEquipTierName(reqTier) + " trở lên"
                                    : "";
                            this.createOtherMenu(player, ConstNpc.OPEN_POWER_MYSEFT,
                                    "Ta sẽ truyền năng lượng giúp con mở giới hạn sức mạnh của bản thân lên "
                                    + Util.numberToMoney(player.nPoint.getPowerNextLimit()) + " (mở ngay lập tức)" + reqText,
                                    "Nâng\ngiới hạn\nsức mạnh",
                                    "Nâng ngay\n" + Util.numberToMoney(OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER) + " vàng",
                                    "Đóng");
                        } else {
                            this.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                    "Sức mạnh của con đã đạt tới giới hạn hiện tại, hãy đến gặp Tổ sư Kaio để mở tiếp lên 100 tỷ",
                                    "Đóng");
                        }
                    }

                    case 1 -> {
                        if (player.pet != null) {
                            if (player.pet.nPoint.limitPower < MAX_LIMIT_CUSTOM) {
                                int reqTier = OpenPowerService.getRequiredEquipTierForNextLimit(player.pet.nPoint.limitPower);
                                String reqText = reqTier > 0
                                        ? "\nYêu cầu trang bị: Đủ 5 món " + SetClothes.getEquipTierName(reqTier) + " trở lên"
                                        : "";
                                this.createOtherMenu(player, ConstNpc.OPEN_POWER_PET,
                                        "Ta sẽ truyền năng lượng giúp con mở giới hạn sức mạnh của đệ tử lên "
                                        + Util.numberToMoney(player.pet.nPoint.getPowerNextLimit()) + reqText,
                                        "Nâng ngay\n" + Util.numberToMoney(OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER) + " vàng", "Đóng");
                            } else {
                                this.createOtherMenu(player, ConstNpc.IGNORE_MENU,
                                        "Sức mạnh của đệ con đã đạt tới giới hạn hiện tại, hãy đến gặp Tổ sư Kaio để mở tiếp lên 100 tỷ",
                                        "Đóng");
                            }
                        } else {
                            Service.gI().sendThongBao(player, "Không thể thực hiện");
                        }
                    }
                }
            } else if (player.idMark.getIndexMenu() == ConstNpc.OPEN_POWER_MYSEFT) {
                switch (select) {
                    case 0 -> {
                        if (player.nPoint.limitPower < MAX_LIMIT_CUSTOM) {
                            OpenPowerService.gI().openPowerBasic(player);
                        } else {
                            Service.gI().sendThongBao(player, "Giới hạn sức mạnh của bạn đã đạt tới mức tối đa hiện tại");
                        }
                    }
                    case 1 -> {
                        boolean ok = false;
                        boolean maxReached = false;
                        long missing = 0L;
                        synchronized (player.inventory) {
                            if (player.nPoint.limitPower >= MAX_LIMIT_CUSTOM) {
                                maxReached = true;
                            } else if (player.inventory.gold < OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER) {
                                missing = OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER - player.inventory.gold;
                            } else if (OpenPowerService.gI().openPowerSpeed(player)) {
                                player.inventory.gold -= OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER;
                                ok = true;
                            }
                        }
                        if (maxReached) {
                            Service.gI().sendThongBao(player, "Giới hạn sức mạnh của bạn đã đạt tới mức tối đa hiện tại");
                        } else if (ok) {
                            Service.gI().sendMoney(player);
                        } else if (missing > 0L) {
                            Service.gI().sendThongBao(player,
                                    "Bạn không đủ vàng để mở, còn thiếu "
                                    + Util.numberToMoney(missing) + " vàng");
                        }
                    }
                }
            } else if (player.idMark.getIndexMenu() == ConstNpc.OPEN_POWER_PET) {
                if (select == 0) {
                    if (player.pet == null) {
                        Service.gI().sendThongBao(player, "Bạn chưa có đệ tử!");
                        return;
                    }
                    boolean ok = false;
                    boolean maxReached = false;
                    long missing = 0L;
                    synchronized (player.inventory) {
                        if (player.pet == null) {
                            return;
                        }
                        if (player.pet.nPoint.limitPower >= MAX_LIMIT_CUSTOM) {
                            maxReached = true;
                        } else if (player.inventory.gold < OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER) {
                            missing = OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER - player.inventory.gold;
                        } else if (OpenPowerService.gI().openPowerSpeed(player.pet)) {
                            player.inventory.gold -= OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER;
                            ok = true;
                        }
                    }
                    if (maxReached) {
                        Service.gI().sendThongBao(player, "Giới hạn sức mạnh của đệ tử đã đạt tới mức tối đa hiện tại");
                    } else if (ok) {
                        Service.gI().sendMoney(player);
                    } else if (missing > 0L) {
                        Service.gI().sendThongBao(player,
                                "Bạn không đủ vàng để mở, còn thiếu "
                                + Util.numberToMoney(missing) + " vàng");
                    }
                }
            }
        }
    }
}
