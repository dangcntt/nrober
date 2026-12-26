package npc_list;

import consts.ConstNpc;
import map.service.ChangeMapService;
import npc.Npc;
import player.NPoint;
import player.Player;
import player.SetClothes;
import services.OpenPowerService;
import services.Service;
import utils.Util;

/**
 *
 * @author By beardev
 * 
 */

public class DaiThienSu extends Npc {

    public DaiThienSu(int mapId, int status, int cx, int cy, int tempId, int avartar) {
        super(mapId, status, cx, cy, tempId, avartar);
    }

    @Override
    public void openBaseMenu(Player player) {
        if (!canOpenNpc(player)) {
            return;
        }
        int maxWhis = Math.max(player.traning != null ? player.traning.getTop() : 0, player.thachdauwhis);
        int reqTier = OpenPowerService.getRequiredEquipTierForNextLimit((byte) Math.max(player.nPoint.limitPower, 10));
        String reqText = reqTier > 0
                ? "\nYêu cầu trang bị: Đủ 5 món " + SetClothes.getEquipTierName(reqTier) + " trở lên"
                : "";
        this.createOtherMenu(player, ConstNpc.BASE_MENU,
                "Ta là Đại Thiên Sứ. Ngươi muốn mở giới hạn sức mạnh vượt ngưỡng 100 tỷ?\n"
                + "Thành tích Whis cao nhất của con: LV " + maxWhis
                + "\nChi phí mỗi lần mở: " + Util.numberToMoney(OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER) + " vàng"
                + reqText,
                "Mở giới hạn\n110 tỷ (Sư phụ)",
                "Mở giới hạn\n120 tỷ (Sư phụ)",
                "Mở giới hạn\nĐệ tử (100-120 tỷ)",
                "Quay về\nHành tinh Bill",
                "Đóng");
    }

    @Override
    public void confirmMenu(Player player, int select) {
        if (!canOpenNpc(player)) {
            return;
        }
        if (!player.idMark.isBaseMenu()) {
            return;
        }
        int maxWhis = Math.max(player.traning != null ? player.traning.getTop() : 0, player.thachdauwhis);
        switch (select) {
            case 0 ->
                handleUnlockMasterLimit(player, (byte) 10, 20, maxWhis, "110 tỷ");
            case 1 ->
                handleUnlockMasterLimit(player, (byte) 11, 30, maxWhis, "120 tỷ");
            case 2 ->
                handleUnlockPetLimit(player);
            case 3 ->
                ChangeMapService.gI().changeMapInYard(player, 154, -1, 758);
        }
    }

    private void handleUnlockMasterLimit(Player player, byte requiredLimit, int requiredWhis, int maxWhis, String label) {
        if (player.nPoint.limitPower < requiredLimit) {
            Service.gI().sendThongBao(player, "Bạn cần mở giới hạn " + (requiredLimit == 10 ? "100 tỷ" : "110 tỷ") + " trước!");
            return;
        }
        if (player.nPoint.limitPower > requiredLimit) {
            Service.gI().sendThongBao(player, "Bạn đã mở giới hạn " + label + " rồi!");
            return;
        }
        if (maxWhis < requiredWhis) {
            Service.gI().sendThongBao(player, "Cần đạt thành tích Whis LV " + requiredWhis + " (hiện tại: LV " + maxWhis + ")!");
            return;
        }
        boolean ok = false;
        long missing = 0L;
        synchronized (player.inventory) {
            if (player.nPoint.limitPower != requiredLimit) {
                return;
            }
            if (player.inventory.gold < OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER) {
                missing = OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER - player.inventory.gold;
            } else if (OpenPowerService.gI().openPowerSpeed(player)) {
                player.inventory.gold -= OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER;
                ok = true;
            }
        }
        if (ok) {
            Service.gI().sendMoney(player);
        } else if (missing > 0L) {
            Service.gI().sendThongBao(player, "Bạn không đủ vàng để mở, còn thiếu "
                    + Util.numberToMoney(missing) + " vàng");
        }
    }

    private void handleUnlockPetLimit(Player player) {
        if (player.pet == null) {
            Service.gI().sendThongBao(player, "Bạn chưa có đệ tử!");
            return;
        }
        if (player.pet.nPoint.limitPower < 10) {
            Service.gI().sendThongBao(player, "Đệ tử cần đạt giới hạn 100 tỷ (mở tại Tổ sư Kaio) trước!");
            return;
        }
        if (player.pet.nPoint.limitPower >= NPoint.MAX_LIMIT) {
            Service.gI().sendThongBao(player, "Giới hạn sức mạnh của đệ tử đã đạt tối đa 120 tỷ!");
            return;
        }
        boolean ok = false;
        long missing = 0L;
        synchronized (player.inventory) {
            if (player.pet == null || player.pet.nPoint.limitPower >= NPoint.MAX_LIMIT) {
                return;
            }
            if (player.inventory.gold < OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER) {
                missing = OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER - player.inventory.gold;
            } else if (OpenPowerService.gI().openPowerSpeed(player.pet)) {
                player.inventory.gold -= OpenPowerService.COST_SPEED_OPEN_LIMIT_POWER;
                ok = true;
            }
        }
        if (ok) {
            Service.gI().sendMoney(player);
        } else if (missing > 0L) {
            Service.gI().sendThongBao(player, "Bạn không đủ vàng để mở, còn thiếu "
                    + Util.numberToMoney(missing) + " vàng");
        }
    }
}
